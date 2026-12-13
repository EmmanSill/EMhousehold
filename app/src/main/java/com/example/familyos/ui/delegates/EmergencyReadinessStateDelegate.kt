package com.example.familyos.ui.delegates

import android.app.Application
import android.net.Uri
import com.example.familyos.data.repository.EmergencyReadinessRepository
import com.example.familyos.domain.AiEmergencyScenarioEngine
import com.example.familyos.domain.EmergencyPosterRenderer
import com.example.familyos.domain.EmergencyReadinessEngine
import com.example.familyos.domain.EmergencyVoiceCoach
import com.example.familyos.domain.FamilyNotificationHelper
import com.example.familyos.domain.NationalSafetyAiService
import com.example.familyos.domain.NationalSafetyAndRightsCatalog
import com.example.familyos.model.ActiveLiveDrillState
import com.example.familyos.model.CivicRightsScenarioGuide
import com.example.familyos.model.CivicRightsScenarioType
import com.example.familyos.model.DrillScheduleRule
import com.example.familyos.model.DrillSessionLog
import com.example.familyos.model.EmergencyAiUiState
import com.example.familyos.model.EmergencyPosterUiState
import com.example.familyos.model.EmergencyReadinessSnapshot
import com.example.familyos.model.NationalEmergencyContact
import com.example.familyos.model.NationalSafetyAiUiState
import com.example.familyos.model.EmergencyRoleAssignment
import com.example.familyos.model.EmergencyScenario
import com.example.familyos.model.EmergencySupplyItem
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FlashcardRating
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HomeSafetyProfile
import com.example.familyos.model.HomeSafetySpot
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdReadinessSummary
import com.example.familyos.model.MemberMedicalCard
import com.example.familyos.model.MemberReadinessSummary
import com.example.familyos.model.NotificationEntityType
import com.example.familyos.model.NotificationSpaceKey
import com.example.familyos.model.QuizAttemptRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * State delegate orchestrating the Family Emergency Readiness & Muscle-Memory Training Hub:
 * - Offline-first persistence + household Firestore workspace sync
 * - Live timed drill runner with countdowns & offline Text-to-Speech spoken coaching
 * - Spaced-repetition flashcards, quizzes & member mastery calculation
 * - Go-Bag / First-Aid expiry tracking & Shopping List restock bridge
 * - Home Safety Blueprint (shutoffs, exits, meeting spots + zero-permission Photo Picker)
 * - Family Medical / Allergy Cards
 * - Recurring & Surprise Drill Android alarm scheduling
 * - AI Custom Scenario Architect & Illustrated Wall Poster Studio
 */
class EmergencyReadinessStateDelegate(
  private val application: Application,
  private val scope: CoroutineScope,
  private val familyMembersFlow: StateFlow<List<FamilyMember>>,
  private val activeMemberProvider: () -> FamilyMember?,
  private val signedInUidProvider: () -> String,
  private val currentHouseholdIdProvider: () -> String,
  private val coMemberUidsProvider: () -> List<String>,
  private val onSaveGroceryItem: (GroceryItem) -> Unit,
  private val onSaveChecklist: (HouseholdChecklist) -> Unit,
  private val onAwardPoints: (memberId: String, memberName: String, title: String, points: Int) -> Unit,
  private val onStatusBanner: (String) -> Unit
) {

  private val repository = EmergencyReadinessRepository(application)
  private var voiceCoach: EmergencyVoiceCoach? = null
  private var drillTickerJob: Job? = null
  private var cloudObserveJob: Job? = null
  private var observedHouseholdId: String = ""

  private val _snapshot = MutableStateFlow(
    ensureNationalDefaults(repository.loadLocalSnapshot(familyMembersFlow.value))
  )
  val snapshot: StateFlow<EmergencyReadinessSnapshot> = _snapshot.asStateFlow()

  val readinessSummary: StateFlow<HouseholdReadinessSummary> = combine(
    _snapshot,
    familyMembersFlow
  ) { snap, members ->
    EmergencyReadinessEngine.computeReadinessSummary(snap, members)
  }.stateIn(
    scope = scope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = EmergencyReadinessEngine.computeReadinessSummary(_snapshot.value, familyMembersFlow.value)
  )

  val memberSummaries: StateFlow<List<MemberReadinessSummary>> = combine(
    _snapshot,
    familyMembersFlow
  ) { snap, members ->
    EmergencyReadinessEngine.computeMemberSummaries(members, snap)
  }.stateIn(
    scope = scope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList()
  )

  private val _activeDrill = MutableStateFlow<ActiveLiveDrillState?>(null)
  val activeDrill: StateFlow<ActiveLiveDrillState?> = _activeDrill.asStateFlow()

  private val _aiState = MutableStateFlow<EmergencyAiUiState>(EmergencyAiUiState.Idle)
  val aiState: StateFlow<EmergencyAiUiState> = _aiState.asStateFlow()

  private val _nationalSafetyAiState = MutableStateFlow<NationalSafetyAiUiState>(NationalSafetyAiUiState.Idle)
  val nationalSafetyAiState: StateFlow<NationalSafetyAiUiState> = _nationalSafetyAiState.asStateFlow()

  private val _posterUiState = MutableStateFlow<EmergencyPosterUiState>(EmergencyPosterUiState.Idle)
  val posterUiState: StateFlow<EmergencyPosterUiState> = _posterUiState.asStateFlow()

  private fun ensureNationalDefaults(snap: EmergencyReadinessSnapshot): EmergencyReadinessSnapshot {
    val code = snap.selectedCountryCode.ifBlank { "US" }.uppercase()
    val preset = NationalSafetyAndRightsCatalog.findPreset(code)
    val countryName = snap.selectedCountryName.ifBlank { preset.name }
    val contacts = snap.nationalEmergencyContacts.ifEmpty {
      snap.savedCountryContacts[code].orEmpty().ifEmpty {
        NationalSafetyAndRightsCatalog.contactsForCountry(code)
      }
    }
    val guides = snap.civicRightsGuides.ifEmpty {
      NationalSafetyAndRightsCatalog.rightsGuidesForCountry(code, countryName)
    }
    return snap.copy(
      selectedCountryCode = code,
      selectedCountryName = countryName,
      nationalEmergencyContacts = contacts,
      civicRightsGuides = guides
    )
  }

  private fun ensureVoiceCoach(): EmergencyVoiceCoach {
    return voiceCoach ?: EmergencyVoiceCoach(application).also { voiceCoach = it }
  }

  fun syncHouseholdRoster(members: List<FamilyMember>) {
    if (members.isEmpty()) return
    val current = _snapshot.value
    val existingIds = current.medicalCards.map { it.memberId }.toSet()
    val missingCards = members.filter { it.id !in existingIds }.map { m ->
      MemberMedicalCard(memberId = m.id, memberName = m.name, role = m.role)
    }
    if (missingCards.isNotEmpty()) {
      mutateSnapshot(pushCloud = false) { snap ->
        snap.copy(medicalCards = snap.medicalCards + missingCards)
      }
    }
  }

  fun attachCloudSync(householdId: String) {
    if (householdId.isBlank() || householdId == observedHouseholdId) return
    observedHouseholdId = householdId
    cloudObserveJob?.cancel()
    cloudObserveJob = scope.launch {
      repository.observeCloudSnapshot(householdId).collect { remote ->
        if (remote != null && remote.updatedAtMillis > _snapshot.value.updatedAtMillis && remote.scenarios.isNotEmpty()) {
          val normalized = ensureNationalDefaults(remote)
          _snapshot.value = normalized
          repository.saveLocalSnapshot(normalized)
        }
      }
    }
  }

  fun detachCloudSync() {
    observedHouseholdId = ""
    cloudObserveJob?.cancel()
    cloudObserveJob = null
  }

  private fun mutateSnapshot(
    pushCloud: Boolean = true,
    transform: (EmergencyReadinessSnapshot) -> EmergencyReadinessSnapshot
  ) {
    val updated = transform(_snapshot.value).copy(updatedAtMillis = System.currentTimeMillis())
    _snapshot.value = updated
    scope.launch {
      repository.saveLocalSnapshot(updated)
      if (pushCloud) {
        val hid = currentHouseholdIdProvider()
        if (hid.isNotBlank()) {
          repository.pushCloudSnapshot(hid, coMemberUidsProvider(), updated)
        }
      }
    }
  }

  // ---------------------------------------------------------------------------
  // Live Timed Drill Runner + Offline Voice Coach
  // ---------------------------------------------------------------------------

  fun startLiveDrill(
    scenarioId: String,
    participatingMemberIds: Set<String> = emptySet(),
    isSurpriseDrill: Boolean = false,
    kidFocusMode: Boolean = false,
    voiceEnabled: Boolean = true
  ) {
    val scenario = _snapshot.value.scenarios.firstOrNull { it.id == scenarioId } ?: return
    val orderedSteps = scenario.steps.sortedBy { it.orderIndex }
    if (orderedSteps.isEmpty()) return

    val defaultParticipants = participatingMemberIds.ifEmpty {
      familyMembersFlow.value.map { it.id }.toSet()
    }
    val firstStep = orderedSteps.first()
    _activeDrill.value = ActiveLiveDrillState(
      scenario = scenario.copy(steps = orderedSteps),
      currentStepIndex = 0,
      stepRemainingSeconds = firstStep.targetSeconds.coerceAtLeast(10),
      totalElapsedSeconds = 0,
      isRunning = true,
      voiceCoachEnabled = voiceEnabled,
      kidFocusMode = kidFocusMode,
      isSurpriseDrill = isSurpriseDrill,
      participatingMemberIds = defaultParticipants,
      completedStepIds = emptySet(),
      isFinished = false
    )

    if (voiceEnabled) {
      val intro = if (isSurpriseDrill) {
        "Practice drill! This is a practice drill, not a real emergency. ${scenario.title}. "
      } else {
        "Starting ${scenario.title}. "
      }
      val prompt = if (kidFocusMode && firstStep.kidCue.isNotBlank()) firstStep.kidCue else firstStep.spokenPrompt
      ensureVoiceCoach().speak(intro + prompt, calmKidPace = kidFocusMode)
    }
    startDrillTicker()
  }

  private fun startDrillTicker() {
    drillTickerJob?.cancel()
    drillTickerJob = scope.launch {
      while (isActive) {
        delay(1000L)
        val cur = _activeDrill.value ?: break
        if (cur.isFinished) break
        if (!cur.isRunning) continue
        val nextRemaining = (cur.stepRemainingSeconds - 1).coerceAtLeast(0)
        _activeDrill.value = cur.copy(
          stepRemainingSeconds = nextRemaining,
          totalElapsedSeconds = cur.totalElapsedSeconds + 1
        )
        if (nextRemaining == 5 && cur.voiceCoachEnabled) {
          ensureVoiceCoach().speak("Five seconds left on this step.", calmKidPace = cur.kidFocusMode)
        }
      }
    }
  }

  fun toggleDrillPause() {
    val cur = _activeDrill.value ?: return
    if (cur.isFinished) return
    val nextRunning = !cur.isRunning
    _activeDrill.value = cur.copy(isRunning = nextRunning)
    if (!nextRunning) {
      voiceCoach?.stop()
    }
  }

  fun toggleDrillVoiceCoach() {
    val cur = _activeDrill.value ?: return
    val nextVoice = !cur.voiceCoachEnabled
    _activeDrill.value = cur.copy(voiceCoachEnabled = nextVoice)
    if (!nextVoice) {
      voiceCoach?.stop()
    } else {
      repeatCurrentStepVoice()
    }
  }

  fun toggleDrillKidMode() {
    val cur = _activeDrill.value ?: return
    val nextKid = !cur.kidFocusMode
    _activeDrill.value = cur.copy(kidFocusMode = nextKid)
    if (cur.voiceCoachEnabled && !cur.isFinished) {
      val step = cur.scenario.steps.getOrNull(cur.currentStepIndex) ?: return
      val prompt = if (nextKid && step.kidCue.isNotBlank()) step.kidCue else step.spokenPrompt
      ensureVoiceCoach().speak(prompt, calmKidPace = nextKid)
    }
  }

  fun repeatCurrentStepVoice() {
    val cur = _activeDrill.value ?: return
    val step = cur.scenario.steps.getOrNull(cur.currentStepIndex) ?: return
    val prompt = if (cur.kidFocusMode && step.kidCue.isNotBlank()) step.kidCue else step.spokenPrompt
    ensureVoiceCoach().speak(prompt, calmKidPace = cur.kidFocusMode)
  }

  fun completeCurrentDrillStep() {
    val cur = _activeDrill.value ?: return
    if (cur.isFinished) return
    val steps = cur.scenario.steps
    val currentStep = steps.getOrNull(cur.currentStepIndex) ?: return
    val updatedCompleted = cur.completedStepIds + currentStep.id
    val nextIndex = cur.currentStepIndex + 1

    if (nextIndex >= steps.size) {
      finishLiveDrill(cur.copy(completedStepIds = updatedCompleted))
    } else {
      val nextStep = steps[nextIndex]
      _activeDrill.value = cur.copy(
        currentStepIndex = nextIndex,
        stepRemainingSeconds = nextStep.targetSeconds.coerceAtLeast(10),
        completedStepIds = updatedCompleted
      )
      if (cur.voiceCoachEnabled) {
        val text = if (cur.kidFocusMode && nextStep.kidCue.isNotBlank()) nextStep.kidCue else nextStep.spokenPrompt
        ensureVoiceCoach().speak(text, calmKidPace = cur.kidFocusMode)
      }
    }
  }

  fun previousDrillStep() {
    val cur = _activeDrill.value ?: return
    if (cur.currentStepIndex <= 0 || cur.isFinished) return
    val prevIndex = cur.currentStepIndex - 1
    val prevStep = cur.scenario.steps[prevIndex]
    _activeDrill.value = cur.copy(
      currentStepIndex = prevIndex,
      stepRemainingSeconds = prevStep.targetSeconds.coerceAtLeast(10)
    )
    if (cur.voiceCoachEnabled) {
      val text = if (cur.kidFocusMode && prevStep.kidCue.isNotBlank()) prevStep.kidCue else prevStep.spokenPrompt
      ensureVoiceCoach().speak(text, calmKidPace = cur.kidFocusMode)
    }
  }

  private fun finishLiveDrill(cur: ActiveLiveDrillState) {
    drillTickerJob?.cancel()
    val allMembers = familyMembersFlow.value
    val participants = allMembers.filter { it.id in cur.participatingMemberIds }
    val participantIds = participants.map { it.id }
    val participantNames = participants.map { it.name }
    val beatTarget = cur.totalElapsedSeconds <= cur.scenario.targetDurationSeconds
    val basePoints = if (cur.isSurpriseDrill) 45 else 30
    val bonus = if (beatTarget) 15 else 0
    val totalPoints = basePoints + bonus

    val log = DrillSessionLog(
      id = UUID.randomUUID().toString(),
      scenarioId = cur.scenario.id,
      scenarioTitle = cur.scenario.title,
      category = cur.scenario.category,
      completedAtMillis = System.currentTimeMillis(),
      elapsedSeconds = cur.totalElapsedSeconds,
      targetSeconds = cur.scenario.targetDurationSeconds,
      stepsCompleted = cur.completedStepIds.size,
      totalSteps = cur.scenario.steps.size,
      participantIds = participantIds,
      participantNames = participantNames,
      wasSurpriseDrill = cur.isSurpriseDrill,
      pointsAwarded = totalPoints
    )

    mutateSnapshot { snap ->
      val updatedSchedules = snap.scheduleRules.map { rule ->
        if (rule.scenarioId == cur.scenario.id) {
          rule.copy(
            nextScheduledAtMillis = EmergencyReadinessEngine.computeNextScheduledMillis(
              cadence = rule.cadence,
              preferredDayOfWeek = rule.preferredDayOfWeek,
              preferredHour = rule.preferredHour,
              preferredMinute = rule.preferredMinute
            )
          )
        } else rule
      }
      snap.copy(
        drillLogs = listOf(log) + snap.drillLogs.take(120),
        scheduleRules = updatedSchedules
      )
    }

    // Award FamilyOS Chore/Readiness points to participating members
    val awardees = participants.ifEmpty { listOfNotNull(activeMemberProvider()) }
    awardees.forEach { member ->
      onAwardPoints(
        member.id,
        member.name,
        "Emergency Drill: ${cur.scenario.title}",
        totalPoints
      )
    }

    val summary = if (beatTarget) {
      "Outstanding! Completed in ${cur.totalElapsedSeconds}s (under the ${cur.scenario.targetDurationSeconds}s goal) • +$totalPoints pts awarded."
    } else {
      "Great rehearsal! Completed in ${cur.totalElapsedSeconds}s • +$totalPoints pts awarded. Muscle memory gets faster every drill!"
    }

    _activeDrill.value = cur.copy(
      isRunning = false,
      isFinished = true,
      completionPointsAwarded = totalPoints,
      completionSummaryText = summary
    )

    if (cur.voiceCoachEnabled) {
      ensureVoiceCoach().speak(
        "Drill complete! Great job staying calm and practicing together. Everyone earned $totalPoints readiness points.",
        calmKidPace = cur.kidFocusMode
      )
    }
  }

  fun dismissActiveDrill() {
    drillTickerJob?.cancel()
    voiceCoach?.stop()
    _activeDrill.value = null
  }

  fun triggerRandomSurpriseDrill() {
    val scenarios = _snapshot.value.scenarios
    if (scenarios.isEmpty()) return
    val picked = scenarios.random()
    startLiveDrill(
      scenarioId = picked.id,
      isSurpriseDrill = true,
      voiceEnabled = true
    )
  }

  // ---------------------------------------------------------------------------
  // Scenarios, Role Assignments & AI Custom Scenarios
  // ---------------------------------------------------------------------------

  fun updateScenarioRoles(scenarioId: String, roles: List<EmergencyRoleAssignment>) {
    mutateSnapshot { snap ->
      snap.copy(
        scenarios = snap.scenarios.map { sc ->
          if (sc.id == scenarioId) sc.copy(roleAssignments = roles, updatedAtMillis = System.currentTimeMillis())
          else sc
        }
      )
    }
    onStatusBanner("Family drill roles updated.")
  }

  fun deleteCustomScenario(scenarioId: String) {
    mutateSnapshot { snap ->
      snap.copy(
        scenarios = snap.scenarios.filterNot { it.id == scenarioId && it.isCustomAi },
        flashcards = snap.flashcards.filterNot { it.scenarioId == scenarioId },
        quizQuestions = snap.quizQuestions.filterNot { it.scenarioId == scenarioId },
        scheduleRules = snap.scheduleRules.filterNot { it.scenarioId == scenarioId }
      )
    }
    onStatusBanner("Custom scenario removed.")
  }

  fun generateAiCustomScenario(prompt: String) {
    val clean = prompt.trim()
    if (clean.isBlank()) {
      _aiState.value = EmergencyAiUiState.Error("Please describe the scenario you want to train for.", "")
      return
    }
    _aiState.value = EmergencyAiUiState.Loading(clean)
    scope.launch {
      val result = AiEmergencyScenarioEngine.generateCustomScenario(
        userPrompt = clean,
        members = familyMembersFlow.value,
        emergencyNumber = _snapshot.value.homeProfile.emergencyNumber.ifBlank { "911" }
      )
      result.fold(
        onSuccess = { bundle ->
          _aiState.value = EmergencyAiUiState.Preview(
            scenario = bundle.scenario,
            flashcards = bundle.flashcards,
            quizQuestions = bundle.quizQuestions,
            suggestedSupplies = bundle.suggestedSupplies
          )
        },
        onFailure = { err ->
          _aiState.value = EmergencyAiUiState.Error(
            message = err.message ?: "Unable to build custom scenario right now.",
            lastPrompt = clean
          )
        }
      )
    }
  }

  fun savePreviewedAiScenario(includeSuggestedSupplies: Boolean = true) {
    val preview = _aiState.value as? EmergencyAiUiState.Preview ?: return
    mutateSnapshot { snap ->
      val existingSupplyNames = snap.supplies.map { it.name.lowercase() }.toSet()
      val newSupplies = if (includeSuggestedSupplies) {
        preview.suggestedSupplies.filter { it.name.lowercase() !in existingSupplyNames }
      } else emptyList()
      snap.copy(
        scenarios = listOf(preview.scenario) + snap.scenarios,
        flashcards = preview.flashcards + snap.flashcards,
        quizQuestions = preview.quizQuestions + snap.quizQuestions,
        supplies = snap.supplies + newSupplies
      )
    }
    _aiState.value = EmergencyAiUiState.Idle
    onStatusBanner("Added \"${preview.scenario.title}\" with flashcards & quiz to Safety Hub.")
  }

  fun clearAiScenarioState() {
    _aiState.value = EmergencyAiUiState.Idle
  }

  // ---------------------------------------------------------------------------
  // Flashcards & Quizzes
  // ---------------------------------------------------------------------------

  fun rateFlashcard(cardId: String, rating: FlashcardRating) {
    val actorId = activeMemberProvider()?.id.orEmpty()
    mutateSnapshot { snap ->
      snap.copy(
        flashcards = snap.flashcards.map { card ->
          if (card.id == cardId) {
            EmergencyReadinessEngine.applyFlashcardRating(card, rating, actorId)
          } else card
        }
      )
    }
  }

  fun recordQuizAttempt(scenarioId: String, correctCount: Int, totalCount: Int) {
    if (totalCount <= 0) return
    val actor = activeMemberProvider()
    val record = QuizAttemptRecord(
      id = UUID.randomUUID().toString(),
      memberId = actor?.id.orEmpty(),
      memberName = actor?.name.orEmpty(),
      scenarioId = scenarioId,
      correctCount = correctCount,
      totalCount = totalCount,
      completedAtMillis = System.currentTimeMillis()
    )
    mutateSnapshot { snap ->
      snap.copy(quizAttempts = listOf(record) + snap.quizAttempts.take(200))
    }
    val pts = (correctCount * 5).coerceAtLeast(5)
    if (actor != null) {
      onAwardPoints(actor.id, actor.name, "Emergency Readiness Quiz ($correctCount/$totalCount)", pts)
    }
    onStatusBanner("Quiz logged: $correctCount/$totalCount correct (+$pts pts)!")
  }

  // ---------------------------------------------------------------------------
  // Go-Bags, First-Aid Supplies & Shopping List Bridge
  // ---------------------------------------------------------------------------

  fun saveSupplyItem(item: EmergencySupplyItem) {
    var autoPushed = false
    val status = EmergencyReadinessEngine.resolveSupplyStatus(item)
    val shouldAutoPush = _snapshot.value.autoPushSuppliesToShopping && status.needsRestock && !item.pushedToShoppingList
    val finalItem = if (shouldAutoPush) {
      val actorName = activeMemberProvider()?.name ?: "Safety Hub"
      onSaveGroceryItem(EmergencyReadinessEngine.buildRestockGroceryItem(item, actorName))
      autoPushed = true
      item.copy(pushedToShoppingList = true)
    } else item

    mutateSnapshot { snap ->
      val exists = snap.supplies.any { it.id == finalItem.id }
      val next = if (exists) {
        snap.supplies.map { if (it.id == finalItem.id) finalItem else it }
      } else {
        listOf(finalItem) + snap.supplies
      }
      snap.copy(supplies = next)
    }
    if (autoPushed) {
      onStatusBanner("Saved \"${item.name}\" & auto-added to Shopping List.")
    } else {
      onStatusBanner("Saved \"${item.name}\" to ${item.bucket.shortLabel}.")
    }
  }

  fun deleteSupplyItem(supplyId: String) {
    mutateSnapshot { snap ->
      snap.copy(supplies = snap.supplies.filterNot { it.id == supplyId })
    }
  }

  fun updateSupplyQuantity(supplyId: String, newPackedQty: Int) {
    val existing = _snapshot.value.supplies.firstOrNull { it.id == supplyId } ?: return
    val clamped = newPackedQty.coerceAtLeast(0)
    val updated = existing.copy(
      quantityPacked = clamped,
      pushedToShoppingList = if (clamped >= existing.quantityTarget) false else existing.pushedToShoppingList
    )
    saveSupplyItem(updated)
  }

  fun pushSupplyToShoppingList(supplyId: String) {
    val item = _snapshot.value.supplies.firstOrNull { it.id == supplyId } ?: return
    val actorName = activeMemberProvider()?.name ?: "Safety Hub"
    onSaveGroceryItem(EmergencyReadinessEngine.buildRestockGroceryItem(item, actorName))
    mutateSnapshot { snap ->
      snap.copy(
        supplies = snap.supplies.map {
          if (it.id == supplyId) it.copy(pushedToShoppingList = true) else it
        }
      )
    }
    onStatusBanner("Sent \"${item.name}\" to Shopping List.")
  }

  fun pushAllNeededSuppliesToShoppingList() {
    val actorName = activeMemberProvider()?.name ?: "Safety Hub"
    val needed = _snapshot.value.supplies.filter {
      EmergencyReadinessEngine.resolveSupplyStatus(it).needsRestock && !it.pushedToShoppingList
    }
    if (needed.isEmpty()) {
      onStatusBanner("All missing or expiring items are already on your Shopping List.")
      return
    }
    needed.forEach { sup ->
      onSaveGroceryItem(EmergencyReadinessEngine.buildRestockGroceryItem(sup, actorName))
    }
    val pushedIds = needed.map { it.id }.toSet()
    mutateSnapshot { snap ->
      snap.copy(
        supplies = snap.supplies.map {
          if (it.id in pushedIds) it.copy(pushedToShoppingList = true) else it
        }
      )
    }
    onStatusBanner("Pushed ${needed.size} emergency kit item${if (needed.size == 1) "" else "s"} to Shopping List.")
  }

  fun toggleAutoPushSuppliesToShopping(enabled: Boolean) {
    mutateSnapshot { snap -> snap.copy(autoPushSuppliesToShopping = enabled) }
  }

  // ---------------------------------------------------------------------------
  // Home Safety Blueprint & Medical / Allergy Cards
  // ---------------------------------------------------------------------------

  fun saveHomeProfile(profile: HomeSafetyProfile) {
    mutateSnapshot { snap -> snap.copy(homeProfile = profile) }
    onStatusBanner("Home safety profile saved offline & queued for sync.")
  }

  fun saveHomeSpot(spot: HomeSafetySpot) {
    mutateSnapshot { snap ->
      val spots = snap.homeProfile.spots
      val exists = spots.any { it.id == spot.id }
      val next = if (exists) spots.map { if (it.id == spot.id) spot else it } else spots + spot
      snap.copy(homeProfile = snap.homeProfile.copy(spots = next))
    }
    onStatusBanner("Saved \"${spot.label}\" to Home Safety Map.")
  }

  fun deleteHomeSpot(spotId: String) {
    mutateSnapshot { snap ->
      snap.copy(homeProfile = snap.homeProfile.copy(spots = snap.homeProfile.spots.filterNot { it.id == spotId }))
    }
  }

  fun attachPhotoToHomeSpot(spotId: String, uri: Uri) {
    scope.launch {
      val result = repository.importSpotPhoto(spotId, uri)
      result.fold(
        onSuccess = { path ->
          mutateSnapshot { snap ->
            val nextSpots = snap.homeProfile.spots.map { spot ->
              if (spot.id == spotId) spot.copy(photoPath = path, verifiedAtMillis = System.currentTimeMillis())
              else spot
            }
            snap.copy(homeProfile = snap.homeProfile.copy(spots = nextSpots))
          }
          onStatusBanner("Attached offline reference photo to Home Map.")
        },
        onFailure = { err ->
          onStatusBanner(err.message ?: "Could not attach photo.")
        }
      )
    }
  }

  fun saveMedicalCard(card: MemberMedicalCard) {
    mutateSnapshot { snap ->
      val exists = snap.medicalCards.any { it.memberId == card.memberId }
      val next = if (exists) {
        snap.medicalCards.map { if (it.memberId == card.memberId) card else it }
      } else {
        snap.medicalCards + card
      }
      snap.copy(medicalCards = next)
    }
    onStatusBanner("Saved medical & allergy card for ${card.memberName}.")
  }

  // ---------------------------------------------------------------------------
  // Drill Scheduling & Android Notification Alarms
  // ---------------------------------------------------------------------------

  fun saveScheduleRule(rule: DrillScheduleRule) {
    val computedNext = EmergencyReadinessEngine.computeNextScheduledMillis(
      cadence = rule.cadence,
      preferredDayOfWeek = rule.preferredDayOfWeek,
      preferredHour = rule.preferredHour,
      preferredMinute = rule.preferredMinute
    )
    val finalRule = rule.copy(nextScheduledAtMillis = computedNext)
    mutateSnapshot { snap ->
      val exists = snap.scheduleRules.any { it.id == finalRule.id }
      val next = if (exists) {
        snap.scheduleRules.map { if (it.id == finalRule.id) finalRule else it }
      } else {
        snap.scheduleRules + finalRule
      }
      snap.copy(scheduleRules = next)
    }
    if (finalRule.notificationsEnabled) {
      armDrillAlarm(finalRule)
    }
    onStatusBanner("Scheduled ${finalRule.cadence.displayName.lowercase()} drill for \"${finalRule.scenarioTitle}\".")
  }

  fun deleteScheduleRule(ruleId: String) {
    mutateSnapshot { snap ->
      snap.copy(scheduleRules = snap.scheduleRules.filterNot { it.id == ruleId })
    }
  }

  private fun armDrillAlarm(rule: DrillScheduleRule) {
    val title = if (rule.surpriseEnabled) {
      "Practice Drill — Not a Real Emergency!"
    } else {
      "Family Safety Drill Time: ${rule.scenarioTitle}"
    }
    val body = if (rule.surpriseEnabled) {
      "Surprise rehearsal for \"${rule.scenarioTitle}\"! Tap to launch the live timer & voice coach."
    } else {
      "Build muscle memory in 2 minutes! Tap to start \"${rule.scenarioTitle}\" together."
    }
    runCatching {
      FamilyNotificationHelper.scheduleSnoozeAlarm(
        context = application,
        triggerAtMillis = rule.nextScheduledAtMillis,
        notificationId = ("emerg_drill_${rule.id}").hashCode(),
        channelId = FamilyNotificationHelper.CHANNEL_CALENDAR_EVENTS,
        title = title,
        body = body,
        deepLinkUri = "familyos://emergency_drill/${rule.scenarioId}",
        entityType = NotificationEntityType.CALENDAR_EVENT,
        entityId = rule.scenarioId,
        spaceKey = NotificationSpaceKey.CALENDAR,
        isUrgent = rule.surpriseEnabled,
        supportsMarkDone = false,
        snoozeMinutes = 15
      )
    }
  }

  // ---------------------------------------------------------------------------
  // Checklists Bridge & Illustrated Wall Poster AI Generator
  // ---------------------------------------------------------------------------

  fun createLinkedEmergencyChecklist(scenarioId: String) {
    val scenario = _snapshot.value.scenarios.firstOrNull { it.id == scenarioId } ?: return
    val checklist = EmergencyReadinessEngine.buildLinkedEmergencyChecklist(
      scenario = scenario,
      ownerUid = signedInUidProvider(),
      createdByName = activeMemberProvider()?.name ?: "Safety Hub"
    )
    onSaveChecklist(checklist)
    mutateSnapshot { snap ->
      snap.copy(
        scenarios = snap.scenarios.map {
          if (it.id == scenarioId) it.copy(linkedChecklistId = checklist.id) else it
        }
      )
    }
    onStatusBanner("Synced \"${checklist.title}\" to Checklists Hub.")
  }

  fun generatePosterIllustration(scenarioId: String) {
    val scenario = _snapshot.value.scenarios.firstOrNull { it.id == scenarioId } ?: return
    _posterUiState.value = EmergencyPosterUiState.GeneratingArt(scenarioId)
    scope.launch {
      val result = EmergencyPosterRenderer.generateSafetyIllustration(application, scenario)
      result.fold(
        onSuccess = { path ->
          mutateSnapshot { snap ->
            snap.copy(
              scenarios = snap.scenarios.map {
                if (it.id == scenarioId) it.copy(posterImagePath = path, updatedAtMillis = System.currentTimeMillis())
                else it
              }
            )
          }
          _posterUiState.value = EmergencyPosterUiState.Ready(scenarioId, path)
          onStatusBanner("Generated illustrated safety artwork for \"${scenario.title}\"!")
        },
        onFailure = { err ->
          _posterUiState.value = EmergencyPosterUiState.Error(
            scenarioId = scenarioId,
            message = err.message ?: "Unable to generate artwork."
          )
        }
      )
    }
  }

  // ---------------------------------------------------------------------------
  // Global National Emergency Contacts, Speed Dial & Know-Your-Rights Playbook
  // ---------------------------------------------------------------------------

  private fun resolvePrimaryEmergencyNumber(
    contacts: List<NationalEmergencyContact>,
    fallback: String
  ): String {
    return contacts.firstOrNull {
      !it.isCustom && it.category == com.example.familyos.model.EmergencyHotlineCategory.POLICE_EMERGENCY
    }?.number?.takeIf { it.isNotBlank() }
      ?: contacts.firstOrNull { it.isPinnedToSpeedDial }?.number?.takeIf { it.isNotBlank() }
      ?: fallback
  }

  fun selectNationalCountry(countryCode: String) {
    val preset = NationalSafetyAndRightsCatalog.findPreset(countryCode)
    val normalizedCode = preset.code.uppercase()
    val currentSnap = _snapshot.value
    val currentCode = currentSnap.selectedCountryCode.ifBlank { "US" }.uppercase()
    val updatedSavedMap = if (currentSnap.nationalEmergencyContacts.isNotEmpty()) {
      currentSnap.savedCountryContacts + (currentCode to currentSnap.nationalEmergencyContacts)
    } else {
      currentSnap.savedCountryContacts
    }

    val savedForTarget = updatedSavedMap[normalizedCode].orEmpty()
    val customContacts = currentSnap.nationalEmergencyContacts.filter { it.isCustom }
    val nextContacts = if (savedForTarget.isNotEmpty()) {
      val savedIds = savedForTarget.map { it.id }.toSet()
      val missingCustom = customContacts.filter { it.id !in savedIds }
      savedForTarget + missingCustom
    } else {
      NationalSafetyAndRightsCatalog.contactsForCountry(preset.code) + customContacts
    }
    val primaryNum = resolvePrimaryEmergencyNumber(nextContacts, preset.primaryEmergencyNumber)
    val rightsGuides = NationalSafetyAndRightsCatalog.rightsGuidesForCountry(preset.code, preset.name)

    mutateSnapshot { snap ->
      snap.copy(
        selectedCountryCode = normalizedCode,
        selectedCountryName = preset.name,
        homeProfile = snap.homeProfile.copy(emergencyNumber = primaryNum),
        nationalEmergencyContacts = nextContacts,
        savedCountryContacts = updatedSavedMap + (normalizedCode to nextContacts),
        civicRightsGuides = rightsGuides
      )
    }
    onStatusBanner("Switched to ${preset.name} emergency numbers (#$primaryNum) & Know-Your-Rights guides.")
  }

  fun lookupCountryHotlinesWithAi(countryQuery: String) {
    val query = countryQuery.trim()
    if (query.isBlank()) {
      onStatusBanner("Enter a country name first.")
      return
    }
    _nationalSafetyAiState.value = NationalSafetyAiUiState.LoadingCountry(query)
    scope.launch {
      val result = NationalSafetyAiService.lookupCountryHotlines(query)
      result.fold(
        onSuccess = { found ->
          val currentSnap = _snapshot.value
          val currentCode = currentSnap.selectedCountryCode.ifBlank { "US" }.uppercase()
          val targetCode = found.countryCode.ifBlank { "INTL" }.uppercase()
          val customContacts = currentSnap.nationalEmergencyContacts.filter { it.isCustom }
          val merged = found.contacts + customContacts
          val baseRights = NationalSafetyAndRightsCatalog.rightsGuidesForCountry(targetCode, found.countryName)
          mutateSnapshot { snap ->
            val updatedSaved = snap.savedCountryContacts +
              (currentCode to snap.nationalEmergencyContacts) +
              (targetCode to merged)
            snap.copy(
              selectedCountryCode = targetCode,
              selectedCountryName = found.countryName,
              homeProfile = snap.homeProfile.copy(emergencyNumber = found.primaryEmergencyNumber),
              nationalEmergencyContacts = merged,
              savedCountryContacts = updatedSaved,
              civicRightsGuides = baseRights
            )
          }
          _nationalSafetyAiState.value = NationalSafetyAiUiState.Idle
          onStatusBanner("Loaded ${found.contacts.size} emergency contacts for ${found.countryName}.")
        },
        onFailure = { err ->
          _nationalSafetyAiState.value = NationalSafetyAiUiState.Error(
            err.message ?: "Unable to look up $query emergency numbers right now."
          )
        }
      )
    }
  }

  fun toggleSpeedDialPin(contactId: String) {
    val current = _snapshot.value.nationalEmergencyContacts
    val target = current.firstOrNull { it.id == contactId } ?: return
    val pinnedCount = current.count { it.isPinnedToSpeedDial }
    if (!target.isPinnedToSpeedDial && pinnedCount >= 6) {
      onStatusBanner("Speed Dial holds up to 6 pinned numbers. Unpin one first.")
      return
    }
    val nextPinned = !target.isPinnedToSpeedDial
    mutateSnapshot { snap ->
      val code = snap.selectedCountryCode.ifBlank { "US" }.uppercase()
      val nextList = snap.nationalEmergencyContacts.map {
        if (it.id == contactId) it.copy(isPinnedToSpeedDial = nextPinned) else it
      }
      snap.copy(
        nationalEmergencyContacts = nextList,
        savedCountryContacts = snap.savedCountryContacts + (code to nextList)
      )
    }
    onStatusBanner(
      if (nextPinned) "Pinned ${target.label} (${target.number}) to Speed Dial."
      else "Removed ${target.label} from Speed Dial."
    )
  }

  fun saveNationalContact(contact: NationalEmergencyContact) {
    val cleanLabel = contact.label.trim()
    val cleanNumber = contact.number.trim()
    if (cleanLabel.isBlank() || cleanNumber.isBlank()) {
      onStatusBanner("Please enter both a contact name and phone number.")
      return
    }
    val currentSnap = _snapshot.value
    val code = currentSnap.selectedCountryCode.ifBlank { "US" }.uppercase()
    val existing = currentSnap.nationalEmergencyContacts.firstOrNull { it.id == contact.id }
    val isBuiltInEdit = existing != null && !existing.isCustom

    val saved = contact.copy(
      label = cleanLabel,
      number = cleanNumber,
      countryCode = code,
      description = contact.description.trim().ifBlank { existing?.description ?: "Custom household emergency contact" },
      availabilityNote = contact.availabilityNote.trim().ifBlank { existing?.availabilityNote ?: "Custom Contact" },
      isCustom = if (existing != null) existing.isCustom else true,
      isUserEdited = if (isBuiltInEdit) true else contact.isUserEdited
    )

    mutateSnapshot { snap ->
      val exists = snap.nationalEmergencyContacts.any { it.id == saved.id }
      val next = if (exists) {
        snap.nationalEmergencyContacts.map { if (it.id == saved.id) saved else it }
      } else {
        snap.nationalEmergencyContacts + saved
      }
      val primaryBuiltInId = next.firstOrNull {
        !it.isCustom && it.category == com.example.familyos.model.EmergencyHotlineCategory.POLICE_EMERGENCY
      }?.id
      val nextProfile = if (
        saved.id == primaryBuiltInId ||
        (existing != null && existing.number == snap.homeProfile.emergencyNumber)
      ) {
        snap.homeProfile.copy(emergencyNumber = saved.number)
      } else {
        snap.homeProfile
      }
      snap.copy(
        homeProfile = nextProfile,
        nationalEmergencyContacts = next,
        savedCountryContacts = snap.savedCountryContacts + (code to next)
      )
    }
    onStatusBanner("Saved ${saved.label} (${saved.number}).")
  }

  fun restoreNationalContactToDefault(contactId: String) {
    val snap = _snapshot.value
    val code = snap.selectedCountryCode.ifBlank { "US" }.uppercase()
    val presetContacts = NationalSafetyAndRightsCatalog.contactsForCountry(code)
    val defaultContact = presetContacts.firstOrNull { it.id == contactId } ?: return

    mutateSnapshot { current ->
      val next = current.nationalEmergencyContacts.map {
        if (it.id == contactId) defaultContact.copy(isUserEdited = false) else it
      }
      val preset = NationalSafetyAndRightsCatalog.findPreset(code)
      val primaryNum = resolvePrimaryEmergencyNumber(next, preset.primaryEmergencyNumber)
      current.copy(
        homeProfile = current.homeProfile.copy(emergencyNumber = primaryNum),
        nationalEmergencyContacts = next,
        savedCountryContacts = current.savedCountryContacts + (code to next)
      )
    }
    onStatusBanner("Restored ${defaultContact.label} (${defaultContact.number}) to default.")
  }

  fun resetActiveCountryContactsToDefaults() {
    val snap = _snapshot.value
    val code = snap.selectedCountryCode.ifBlank { "US" }.uppercase()
    val preset = NationalSafetyAndRightsCatalog.findPreset(code)
    val customContacts = snap.nationalEmergencyContacts.filter { it.isCustom }
    val restored = NationalSafetyAndRightsCatalog.contactsForCountry(preset.code) + customContacts

    mutateSnapshot { current ->
      current.copy(
        homeProfile = current.homeProfile.copy(emergencyNumber = preset.primaryEmergencyNumber),
        nationalEmergencyContacts = restored,
        savedCountryContacts = current.savedCountryContacts - code
      )
    }
    onStatusBanner("Reset ${snap.selectedCountryName} emergency numbers to official defaults.")
  }

  fun deleteNationalContact(contactId: String) {
    mutateSnapshot { snap ->
      val code = snap.selectedCountryCode.ifBlank { "US" }.uppercase()
      val next = snap.nationalEmergencyContacts.filterNot { it.id == contactId }
      snap.copy(
        nationalEmergencyContacts = next,
        savedCountryContacts = snap.savedCountryContacts + (code to next)
      )
    }
    onStatusBanner("Removed custom emergency contact.")
  }

  fun tailorRightsGuideWithAi(scenarioType: CivicRightsScenarioType) {
    val snap = _snapshot.value
    val existing = snap.civicRightsGuides.firstOrNull { it.scenarioType == scenarioType }
    _nationalSafetyAiState.value = NationalSafetyAiUiState.LoadingRights(scenarioType, snap.selectedCountryName)
    scope.launch {
      val result = NationalSafetyAiService.tailorRightsGuide(
        countryCode = snap.selectedCountryCode,
        countryName = snap.selectedCountryName,
        scenarioType = scenarioType,
        existingGuide = existing
      )
      result.fold(
        onSuccess = { tailored ->
          mutateSnapshot { current ->
            val exists = current.civicRightsGuides.any { it.scenarioType == scenarioType }
            val updatedList = if (exists) {
              current.civicRightsGuides.map { if (it.scenarioType == scenarioType) tailored else it }
            } else {
              current.civicRightsGuides + tailored
            }
            current.copy(civicRightsGuides = updatedList)
          }
          _nationalSafetyAiState.value = NationalSafetyAiUiState.Idle
          onStatusBanner("Tailored ${scenarioType.shortTitle} guide for ${snap.selectedCountryName}.")
        },
        onFailure = { err ->
          _nationalSafetyAiState.value = NationalSafetyAiUiState.Error(
            err.message ?: "Could not tailor guide right now."
          )
        }
      )
    }
  }

  fun savePersonalLegalContact(name: String, phone: String) {
    mutateSnapshot { snap ->
      snap.copy(
        personalLegalContactName = name.trim(),
        personalLegalContactPhone = phone.trim()
      )
    }
    onStatusBanner("Saved personal attorney / legal contact for wallet cards & posters.")
  }

  fun saveRightsPersonalNote(scenarioType: CivicRightsScenarioType, note: String) {
    mutateSnapshot { snap ->
      val guides = snap.civicRightsGuides.ifEmpty {
        NationalSafetyAndRightsCatalog.rightsGuidesForCountry(snap.selectedCountryCode, snap.selectedCountryName)
      }
      snap.copy(
        civicRightsGuides = guides.map {
          if (it.scenarioType == scenarioType) it.copy(personalAttorneyNote = note.trim()) else it
        }
      )
    }
    onStatusBanner("Saved personal note on ${scenarioType.shortTitle} card.")
  }

  fun clearNationalSafetyAiState() {
    _nationalSafetyAiState.value = NationalSafetyAiUiState.Idle
  }

  fun speakCalmRightsScript(scriptText: String) {
    if (scriptText.isBlank()) return
    ensureVoiceCoach().speak(scriptText.replace("\"", ""), calmKidPace = true)
  }

  fun onCleared() {
    drillTickerJob?.cancel()
    cloudObserveJob?.cancel()
    voiceCoach?.release()
    voiceCoach = null
  }
}
