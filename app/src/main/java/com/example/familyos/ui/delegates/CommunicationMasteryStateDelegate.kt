package com.example.familyos.ui.delegates

import android.app.Application
import com.example.familyos.data.repository.CommunicationMasteryRepository
import com.example.familyos.domain.AiCommunicationCoachEngine
import com.example.familyos.domain.CommunicationMasteryEngine
import com.example.familyos.domain.CommunicationPrintableRenderer
import com.example.familyos.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class RoleplayUiState(
  val activeScenarioTitle: String = "",
  val activeCounterpartRole: String = "",
  val activeAgeTier: CommunicationAgeTier = CommunicationAgeTier.LEADERS_ADULTS,
  val activeCoachingGoal: String = "",
  val turns: List<RoleplayTurn> = emptyList(),
  val streamingCounterpartText: String = "",
  val isSendingTurn: Boolean = false,
  val isGrading: Boolean = false,
  val latestRubric: RoleplayRubricScore? = null,
  val errorMessage: String? = null
)

data class RewriterUiState(
  val isRewriting: Boolean = false,
  val lastDraft: String = "",
  val lastGoal: String = "",
  val variations: List<RewriteVariation> = emptyList(),
  val errorMessage: String? = null
)

data class CustomLessonUiState(
  val isGenerating: Boolean = false,
  val previewLesson: CommunicationLessonModule? = null,
  val errorMessage: String? = null
)

data class CommPrintUiState(
  val generatingSheet: CommunicationPrintSheetType? = null,
  val statusMessage: String? = null
)

/**
 * State-holder delegate for the Family Communication, Ethical Leadership & Social Psychology Mastery system.
 * Persists offline-first and syncs automatically to `/households/{householdId}/workspace/communicationMastery`.
 */
class CommunicationMasteryStateDelegate(
  private val application: Application,
  private val scope: CoroutineScope,
  private val familyMembersFlow: StateFlow<List<FamilyMember>>,
  private val activeMemberProvider: () -> FamilyMember?,
  private val currentHouseholdIdProvider: () -> String,
  private val coMemberUidsProvider: () -> List<String>,
  private val onLogRelationshipCheckIn: (targetId: String, displayName: String, isExternal: Boolean, summary: String) -> Unit,
  private val onAwardPoints: (memberId: String, memberName: String, title: String, points: Int) -> Unit,
  private val onStatusBanner: (String) -> Unit
) {

  private val repository = CommunicationMasteryRepository(application)

  private val _snapshot = MutableStateFlow(repository.loadLocalSnapshot(familyMembersFlow.value))
  val snapshot: StateFlow<CommunicationMasterySnapshot> = _snapshot.asStateFlow()

  private val _activeSection = MutableStateFlow(CommunicationWorkspaceSection.STUDIO)
  val activeSection: StateFlow<CommunicationWorkspaceSection> = _activeSection.asStateFlow()

  private val _selectedMemberId = MutableStateFlow(activeMemberProvider()?.id.orEmpty())
  val selectedMemberId: StateFlow<String> = _selectedMemberId.asStateFlow()

  private val _selectedAgeTier = MutableStateFlow(CommunicationAgeTier.LEADERS_ADULTS)
  val selectedAgeTier: StateFlow<CommunicationAgeTier> = _selectedAgeTier.asStateFlow()

  private val _roleplayState = MutableStateFlow(RoleplayUiState())
  val roleplayState: StateFlow<RoleplayUiState> = _roleplayState.asStateFlow()

  private val _rewriterState = MutableStateFlow(RewriterUiState())
  val rewriterState: StateFlow<RewriterUiState> = _rewriterState.asStateFlow()

  private val _customLessonState = MutableStateFlow(CustomLessonUiState())
  val customLessonState: StateFlow<CustomLessonUiState> = _customLessonState.asStateFlow()

  private val _isPolishingPlan = MutableStateFlow(false)
  val isPolishingPlan: StateFlow<Boolean> = _isPolishingPlan.asStateFlow()

  private val _printUiState = MutableStateFlow(CommPrintUiState())
  val printUiState: StateFlow<CommPrintUiState> = _printUiState.asStateFlow()

  private var cloudObserveJob: Job? = null
  private var aiJob: Job? = null
  private var observedHouseholdId: String = ""

  val allLessons: StateFlow<List<CommunicationLessonModule>> = _snapshot
    .map { snap -> CommunicationMasteryEngine.builtInLessons() + snap.customAiLessons }
    .stateIn(scope, SharingStarted.WhileSubscribed(5000), CommunicationMasteryEngine.builtInLessons())

  val masteryOverview: StateFlow<CommunicationMasteryOverview> = _snapshot
    .map { snap ->
      CommunicationMasteryEngine.computeMasteryOverview(
        snapshot = snap,
        allLessonsCount = CommunicationMasteryEngine.builtInLessons().size + snap.customAiLessons.size,
        allPsychCount = CommunicationMasteryEngine.builtInPsychologyDeck().size
      )
    }
    .stateIn(
      scope,
      SharingStarted.WhileSubscribed(5000),
      CommunicationMasteryEngine.computeMasteryOverview(_snapshot.value)
    )

  fun syncHouseholdRoster(members: List<FamilyMember>) {
    if (members.isEmpty()) return
    if (_selectedMemberId.value.isBlank() || members.none { it.id == _selectedMemberId.value }) {
      val fallback = activeMemberProvider() ?: members.first()
      _selectedMemberId.value = fallback.id
      _selectedAgeTier.value = CommunicationMasteryEngine.inferAgeTierFromRole(fallback.role)
    }
    val existingIds = _snapshot.value.memberProgress.map { it.memberId }.toSet()
    val missing = members.filter { it.id !in existingIds }
    if (missing.isNotEmpty()) {
      mutateSnapshot(syncCloud = false) { current ->
        current.copy(
          memberProgress = current.memberProgress + missing.map { m ->
            MemberCommunicationProgress(
              memberId = m.id,
              memberName = m.name,
              preferredAgeTier = CommunicationMasteryEngine.inferAgeTierFromRole(m.role)
            )
          }
        )
      }
    }
  }

  fun attachCloudSync(householdId: String) {
    if (householdId.isBlank() || householdId == observedHouseholdId) return
    observedHouseholdId = householdId
    cloudObserveJob?.cancel()
    cloudObserveJob = scope.launch {
      repository.observeCloudSnapshot(householdId).collectLatest { remote ->
        if (remote != null && remote.updatedAtMillis > _snapshot.value.updatedAtMillis) {
          _snapshot.value = remote
          repository.saveLocalSnapshot(remote)
        }
      }
    }
  }

  fun selectSection(section: CommunicationWorkspaceSection) {
    _activeSection.value = section
  }

  fun selectMember(memberId: String) {
    _selectedMemberId.value = memberId
    val member = familyMembersFlow.value.firstOrNull { it.id == memberId }
    val savedProgress = _snapshot.value.memberProgress.firstOrNull { it.memberId == memberId }
    _selectedAgeTier.value = savedProgress?.preferredAgeTier
      ?: member?.let { CommunicationMasteryEngine.inferAgeTierFromRole(it.role) }
      ?: CommunicationAgeTier.LEADERS_ADULTS
  }

  fun selectAgeTier(tier: CommunicationAgeTier) {
    _selectedAgeTier.value = tier
    val (memberId, memberName) = currentActor()
    if (memberId.isNotBlank()) {
      mutateSnapshot { current ->
        current.copy(
          memberProgress = upsertMemberProgress(current.memberProgress, memberId, memberName) { p ->
            p.copy(preferredAgeTier = tier)
          }
        )
      }
    }
  }

  private fun currentActor(): Pair<String, String> {
    val members = familyMembersFlow.value
    val chosen = members.firstOrNull { it.id == _selectedMemberId.value }
      ?: activeMemberProvider()
      ?: members.firstOrNull()
    return (chosen?.id ?: "family_default") to (chosen?.name ?: "Family Member")
  }

  private fun todayEpochDay(): Long = System.currentTimeMillis() / 86_400_000L

  private fun updateStreak(progress: MemberCommunicationProgress, todayDay: Long): MemberCommunicationProgress {
    val nextStreak = when {
      progress.lastPracticeEpochDay == todayDay -> progress.streakDays.coerceAtLeast(1)
      progress.lastPracticeEpochDay == todayDay - 1L -> progress.streakDays + 1
      else -> 1
    }
    return progress.copy(streakDays = nextStreak, lastPracticeEpochDay = todayDay)
  }

  private fun upsertMemberProgress(
    list: List<MemberCommunicationProgress>,
    memberId: String,
    memberName: String,
    transform: (MemberCommunicationProgress) -> MemberCommunicationProgress
  ): List<MemberCommunicationProgress> {
    val idx = list.indexOfFirst { it.memberId == memberId }
    return if (idx >= 0) {
      list.toMutableList().also { it[idx] = transform(it[idx].copy(memberName = memberName)) }
    } else {
      list + transform(
        MemberCommunicationProgress(
          memberId = memberId,
          memberName = memberName,
          preferredAgeTier = _selectedAgeTier.value
        )
      )
    }
  }

  private fun mutateSnapshot(
    syncCloud: Boolean = true,
    transform: (CommunicationMasterySnapshot) -> CommunicationMasterySnapshot
  ) {
    val updated = transform(_snapshot.value).copy(updatedAtMillis = System.currentTimeMillis())
    _snapshot.value = updated
    scope.launch {
      repository.saveLocalSnapshot(updated)
      if (syncCloud) {
        val hid = currentHouseholdIdProvider()
        if (hid.isNotBlank()) {
          repository.pushCloudSnapshot(hid, coMemberUidsProvider(), updated)
        }
      }
    }
  }

  // ---- DAILY ARTICULATION DRILL ----
  fun completeArticulationDrill(drill: ArticulationDrill, selfRating: Int) {
    val (memberId, memberName) = currentActor()
    val xpGain = 25 + (selfRating.coerceIn(1, 5) * 3)
    val today = todayEpochDay()
    mutateSnapshot { current ->
      current.copy(
        memberProgress = upsertMemberProgress(current.memberProgress, memberId, memberName) { p ->
          val updatedIds = (p.completedDrillIds + drill.id).distinct()
          updateStreak(p, today).copy(
            completedDrillIds = updatedIds,
            xpPoints = p.xpPoints + xpGain
          )
        }
      )
    }
    onAwardPoints(memberId, memberName, "Articulation Drill: ${drill.title}", 15)
    onStatusBanner("Drill logged! +$xpGain Eloquence XP for $memberName.")
  }

  // ---- ACADEMY LESSONS & QUIZZES ----
  fun completeLessonQuiz(lesson: CommunicationLessonModule, correctCount: Int, totalCount: Int) {
    val (memberId, memberName) = currentActor()
    val pct = if (totalCount > 0) ((correctCount * 100) / totalCount).coerceIn(0, 100) else 100
    val xpGain = 35 + (pct / 5)
    val today = todayEpochDay()
    mutateSnapshot { current ->
      current.copy(
        memberProgress = upsertMemberProgress(current.memberProgress, memberId, memberName) { p ->
          val prevBest = p.quizBestScores[lesson.id] ?: 0
          updateStreak(p, today).copy(
            completedLessonIds = (p.completedLessonIds + lesson.id).distinct(),
            quizBestScores = p.quizBestScores + (lesson.id to maxOf(prevBest, pct)),
            xpPoints = p.xpPoints + xpGain
          )
        }
      )
    }
    onAwardPoints(memberId, memberName, "Mastery Lesson: ${lesson.title}", 20)
    onStatusBanner("Lesson mastered ($pct%)! +$xpGain Eloquence XP for $memberName.")
  }

  fun deleteCustomAiLesson(lessonId: String) {
    mutateSnapshot { current ->
      current.copy(customAiLessons = current.customAiLessons.filterNot { it.id == lessonId })
    }
    onStatusBanner("Custom lesson removed.")
  }

  // ---- ETHICAL PSYCHOLOGY TECHNIQUE DECK ----
  fun acceptPsychologyChallenge(card: PsychologyTechniqueCard) {
    val (memberId, memberName) = currentActor()
    mutateSnapshot { current ->
      current.copy(
        memberProgress = upsertMemberProgress(current.memberProgress, memberId, memberName) { p ->
          p.copy(acceptedPsychCardIds = (p.acceptedPsychCardIds + card.id).distinct())
        }
      )
    }
    onStatusBanner("24-hour micro-challenge accepted: ${card.title}")
  }

  fun completePsychologyChallenge(card: PsychologyTechniqueCard, reflectionNote: String) {
    val (memberId, memberName) = currentActor()
    val today = todayEpochDay()
    mutateSnapshot { current ->
      current.copy(
        memberProgress = upsertMemberProgress(current.memberProgress, memberId, memberName) { p ->
          val notes = if (reflectionNote.isNotBlank()) p.psychReflections + (card.id to reflectionNote.trim()) else p.psychReflections
          updateStreak(p, today).copy(
            acceptedPsychCardIds = (p.acceptedPsychCardIds + card.id).distinct(),
            masteredPsychCardIds = (p.masteredPsychCardIds + card.id).distinct(),
            psychReflections = notes,
            xpPoints = p.xpPoints + 45
          )
        }
      )
    }
    onAwardPoints(memberId, memberName, "Psychology Mastery: ${card.title}", 20)
    onStatusBanner("${card.title} mastered! +45 Eloquence XP for $memberName.")
  }

  // ---- INTERACTIVE AI ROLEPLAY COACH ----
  fun startRoleplayPreset(preset: RoleplayScenarioPreset) {
    aiJob?.cancel()
    _roleplayState.value = RoleplayUiState(
      activeScenarioTitle = preset.title,
      activeCounterpartRole = preset.counterpartRole,
      activeAgeTier = preset.ageTier,
      activeCoachingGoal = preset.coachingGoal,
      turns = listOf(
        RoleplayTurn(
          isUser = false,
          text = preset.openingCounterpartLine
        )
      )
    )
  }

  fun startCustomRoleplay(
    scenarioTitle: String,
    counterpartRole: String,
    openingLine: String,
    coachingGoal: String
  ) {
    aiJob?.cancel()
    val cleanTitle = scenarioTitle.trim().ifBlank { "Custom Practice Conversation" }
    val cleanRole = counterpartRole.trim().ifBlank { "Conversation Partner" }
    val cleanOpening = openingLine.trim().ifBlank {
      "Thanks for making time to talk—what's on your mind?"
    }
    _roleplayState.value = RoleplayUiState(
      activeScenarioTitle = cleanTitle,
      activeCounterpartRole = cleanRole,
      activeAgeTier = _selectedAgeTier.value,
      activeCoachingGoal = coachingGoal.trim().ifBlank { "Practice calm clarity, empathy, and ethical influence." },
      turns = listOf(RoleplayTurn(isUser = false, text = cleanOpening))
    )
  }

  fun sendRoleplayTurn(userMessage: String) {
    val clean = userMessage.trim()
    val state = _roleplayState.value
    if (clean.isBlank() || state.activeScenarioTitle.isBlank() || state.isSendingTurn) return

    val updatedTurns = state.turns + RoleplayTurn(isUser = true, text = clean)
    _roleplayState.value = state.copy(
      turns = updatedTurns,
      streamingCounterpartText = "",
      isSendingTurn = true,
      errorMessage = null
    )

    aiJob?.cancel()
    aiJob = scope.launch {
      val result = AiCommunicationCoachEngine.streamRoleplayCounterpartReply(
        scenarioTitle = state.activeScenarioTitle,
        counterpartRole = state.activeCounterpartRole,
        ageTier = state.activeAgeTier,
        coachingGoal = state.activeCoachingGoal,
        transcript = updatedTurns,
        onPartialText = { partial ->
          _roleplayState.value = _roleplayState.value.copy(streamingCounterpartText = partial)
        }
      )
      result.fold(
        onSuccess = { reply ->
          _roleplayState.value = _roleplayState.value.copy(
            turns = _roleplayState.value.turns + RoleplayTurn(isUser = false, text = reply),
            streamingCounterpartText = "",
            isSendingTurn = false
          )
        },
        onFailure = { err ->
          _roleplayState.value = _roleplayState.value.copy(
            streamingCounterpartText = "",
            isSendingTurn = false,
            errorMessage = err.message ?: "Could not reach AI roleplay partner."
          )
        }
      )
    }
  }

  fun gradeActiveRoleplay() {
    val state = _roleplayState.value
    if (state.turns.count { it.isUser } == 0 || state.isGrading) {
      onStatusBanner("Reply at least once in the conversation before requesting coaching feedback.")
      return
    }
    _roleplayState.value = state.copy(isGrading = true, errorMessage = null)
    aiJob?.cancel()
    aiJob = scope.launch {
      val result = AiCommunicationCoachEngine.evaluateRoleplaySession(
        scenarioTitle = state.activeScenarioTitle,
        counterpartRole = state.activeCounterpartRole,
        ageTier = state.activeAgeTier,
        coachingGoal = state.activeCoachingGoal,
        transcript = state.turns
      )
      result.fold(
        onSuccess = { rubric ->
          _roleplayState.value = _roleplayState.value.copy(isGrading = false, latestRubric = rubric)
          val (memberId, memberName) = currentActor()
          val today = todayEpochDay()
          val record = RoleplaySessionRecord(
            scenarioTitle = state.activeScenarioTitle,
            counterpartRole = state.activeCounterpartRole,
            memberId = memberId,
            memberName = memberName,
            overallScore = rubric.overallScore,
            summaryFeedback = rubric.summaryFeedback
          )
          mutateSnapshot { current ->
            current.copy(
              roleplayHistory = (listOf(record) + current.roleplayHistory).take(25),
              memberProgress = upsertMemberProgress(current.memberProgress, memberId, memberName) { p ->
                updateStreak(p, today).copy(
                  roleplaySessionsCompleted = p.roleplaySessionsCompleted + 1,
                  xpPoints = p.xpPoints + 50
                )
              }
            )
          }
          onAwardPoints(memberId, memberName, "AI Roleplay: ${state.activeScenarioTitle}", 25)
          onStatusBanner("Roleplay scored ${rubric.overallScore}/100! +50 Eloquence XP.")
        },
        onFailure = { err ->
          _roleplayState.value = _roleplayState.value.copy(
            isGrading = false,
            errorMessage = err.message ?: "Could not evaluate session."
          )
        }
      )
    }
  }

  fun resetRoleplaySession() {
    aiJob?.cancel()
    _roleplayState.value = RoleplayUiState()
  }

  // ---- 4-TONE MESSAGE & SPEECH CLARITY REWRITER ----
  fun rewriteDraft(draftText: String, goalLabel: String, audienceContext: String) {
    val clean = draftText.trim()
    if (clean.isBlank()) {
      onStatusBanner("Paste or type a message or speech draft first.")
      return
    }
    _rewriterState.value = RewriterUiState(
      isRewriting = true,
      lastDraft = clean,
      lastGoal = goalLabel
    )
    aiJob?.cancel()
    aiJob = scope.launch {
      val result = AiCommunicationCoachEngine.rewriteMessageOrSpeech(clean, goalLabel, audienceContext)
      result.fold(
        onSuccess = { variations ->
          _rewriterState.value = _rewriterState.value.copy(
            isRewriting = false,
            variations = variations,
            errorMessage = null
          )
        },
        onFailure = { err ->
          _rewriterState.value = _rewriterState.value.copy(
            isRewriting = false,
            errorMessage = err.message ?: "Could not rewrite draft right now."
          )
        }
      )
    }
  }

  fun saveFavoriteRewrite(variation: RewriteVariation) {
    val state = _rewriterState.value
    val saved = SavedPhraseRewrite(
      originalDraft = state.lastDraft,
      goalLabel = state.lastGoal,
      chosenTone = variation.tone,
      rewrittenText = variation.rewrittenText,
      psychologyNote = variation.psychologyNote
    )
    mutateSnapshot { current ->
      current.copy(savedRewrites = (listOf(saved) + current.savedRewrites).take(30))
    }
    onStatusBanner("Saved '${variation.tone.label}' phrasing to your family phrase bank.")
  }

  fun deleteSavedRewrite(id: String) {
    mutateSnapshot { current ->
      current.copy(savedRewrites = current.savedRewrites.filterNot { it.id == id })
    }
  }

  // ---- CUSTOM AI LESSON GENERATOR ----
  fun generateCustomLesson(topicRequest: String, ageTier: CommunicationAgeTier) {
    val clean = topicRequest.trim()
    if (clean.isBlank()) {
      onStatusBanner("Enter a topic or communication goal for the AI coach.")
      return
    }
    _customLessonState.value = CustomLessonUiState(isGenerating = true)
    aiJob?.cancel()
    aiJob = scope.launch {
      val result = AiCommunicationCoachEngine.generateCustomLesson(clean, ageTier)
      result.fold(
        onSuccess = { lesson ->
          _customLessonState.value = CustomLessonUiState(isGenerating = false, previewLesson = lesson)
        },
        onFailure = { err ->
          _customLessonState.value = CustomLessonUiState(
            isGenerating = false,
            errorMessage = err.message ?: "Could not generate lesson."
          )
        }
      )
    }
  }

  fun savePreviewedCustomLesson() {
    val lesson = _customLessonState.value.previewLesson ?: return
    mutateSnapshot { current ->
      current.copy(customAiLessons = listOf(lesson) + current.customAiLessons)
    }
    _customLessonState.value = CustomLessonUiState()
    onStatusBanner("Added '${lesson.title}' to your Academy!")
  }

  fun clearCustomLessonPreview() {
    _customLessonState.value = CustomLessonUiState()
  }

  // ---- TOUGH-CONVERSATION PLANNER (LINKED TO RELATIONSHIPS CONTACTS) ----
  fun saveToughConversationPlan(plan: ToughConversationPlan) {
    val clean = plan.copy(
      id = plan.id.ifBlank { "talk_${UUID.randomUUID().toString().take(8)}" },
      updatedAtMillis = System.currentTimeMillis()
    )
    mutateSnapshot { current ->
      val idx = current.toughPlans.indexOfFirst { it.id == clean.id }
      val next = if (idx >= 0) {
        current.toughPlans.toMutableList().also { it[idx] = clean }
      } else {
        listOf(clean) + current.toughPlans
      }
      current.copy(toughPlans = next)
    }
    onStatusBanner("Saved tough-talk plan for ${clean.contactName.ifBlank { "conversation" }}.")
  }

  fun deleteToughConversationPlan(planId: String) {
    mutateSnapshot { current ->
      current.copy(toughPlans = current.toughPlans.filterNot { it.id == planId })
    }
    onStatusBanner("Conversation plan removed.")
  }

  fun completeToughConversationPlan(
    plan: ToughConversationPlan,
    outcomeReflection: String,
    alsoLogRelationshipCheckIn: Boolean
  ) {
    val (memberId, memberName) = currentActor()
    val today = todayEpochDay()
    val updatedPlan = plan.copy(
      isCompleted = true,
      completedAtMillis = System.currentTimeMillis(),
      outcomeReflection = outcomeReflection.trim(),
      updatedAtMillis = System.currentTimeMillis()
    )
    mutateSnapshot { current ->
      current.copy(
        toughPlans = current.toughPlans.map { if (it.id == plan.id) updatedPlan else it },
        memberProgress = upsertMemberProgress(current.memberProgress, memberId, memberName) { p ->
          updateStreak(p, today).copy(xpPoints = p.xpPoints + 60)
        }
      )
    }
    if (alsoLogRelationshipCheckIn && plan.contactId.isNotBlank() && plan.contactSource != "CUSTOM") {
      val isExternal = plan.contactSource == "EXTERNAL"
      val summary = buildString {
        append("Diplomatic Talk: ${plan.goalTitle}")
        if (outcomeReflection.isNotBlank()) append(" — ${outcomeReflection.trim()}")
      }
      onLogRelationshipCheckIn(plan.contactId, plan.contactName, isExternal, summary)
    }
    onAwardPoints(memberId, memberName, "Tough Talk Completed: ${plan.goalTitle}", 30)
    onStatusBanner("Tough talk completed! +60 Eloquence XP${if (alsoLogRelationshipCheckIn && plan.contactId.isNotBlank()) " & logged in Relationships." else "."}")
  }

  fun polishToughPlanWithAi(
    contactLabel: String,
    relationshipContext: String,
    goalTitle: String,
    existingNotes: String,
    onResult: (ToughConversationPlan) -> Unit
  ) {
    if (goalTitle.isBlank()) {
      onStatusBanner("Enter a goal for this conversation first.")
      return
    }
    _isPolishingPlan.value = true
    aiJob?.cancel()
    aiJob = scope.launch {
      val result = AiCommunicationCoachEngine.polishToughConversationPlan(
        contactLabel = contactLabel.ifBlank { "Someone important" },
        relationshipContext = relationshipContext,
        goalTitle = goalTitle,
        existingNotes = existingNotes
      )
      _isPolishingPlan.value = false
      result.fold(
        onSuccess = { polished ->
          onResult(polished)
          onStatusBanner("AI drafted a calm, ethical 5-step script—review and personalize.")
        },
        onFailure = { err ->
          onStatusBanner(err.message ?: "Could not polish script right now.")
        }
      )
    }
  }

  // ---- FAMILY TABLE-TALK & MOTTO ----
  fun recordTableTalkRound(prompt: TableTalkPromptCard, participantsSummary: String, highlightNote: String) {
    val (memberId, memberName) = currentActor()
    val today = todayEpochDay()
    val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
    val entry = TableTalkHistoryEntry(
      promptTitle = prompt.title,
      mode = prompt.mode,
      participantsSummary = participantsSummary.trim().ifBlank { "Whole Family" },
      highlightNote = highlightNote.trim(),
      dateString = dateStr
    )
    mutateSnapshot { current ->
      current.copy(
        tableTalkHistory = (listOf(entry) + current.tableTalkHistory).take(30),
        memberProgress = upsertMemberProgress(current.memberProgress, memberId, memberName) { p ->
          updateStreak(p, today).copy(
            tableTalkRoundsCompleted = p.tableTalkRoundsCompleted + 1,
            xpPoints = p.xpPoints + 30
          )
        }
      )
    }
    onAwardPoints(memberId, memberName, "Family Table-Talk: ${prompt.title}", 15)
    onStatusBanner("Family Table-Talk round logged! +30 Eloquence XP.")
  }

  fun updateFamilyCommunicationMotto(motto: String) {
    val clean = motto.trim()
    if (clean.isBlank()) return
    mutateSnapshot { current -> current.copy(familyCommunicationMotto = clean) }
    onStatusBanner("Family communication motto updated.")
  }

  // ---- PRINTABLE GUIDES EDITORIAL ARTWORK ----
  fun generatePrintableArtwork(sheetType: CommunicationPrintSheetType) {
    if (_printUiState.value.generatingSheet != null) return
    _printUiState.value = CommPrintUiState(
      generatingSheet = sheetType,
      statusMessage = "Painting editorial header artwork for ${sheetType.title}..."
    )
    scope.launch {
      val result = CommunicationPrintableRenderer.generateEditorialHeaderArt(application, sheetType)
      result.fold(
        onSuccess = { path ->
          mutateSnapshot { current ->
            current.copy(printArtPaths = current.printArtPaths + (sheetType.name to path))
          }
          _printUiState.value = CommPrintUiState(
            generatingSheet = null,
            statusMessage = "Editorial artwork ready for ${sheetType.title}!"
          )
          onStatusBanner("Artwork added to ${sheetType.title} — ready to Print or Share PDF.")
        },
        onFailure = { err ->
          _printUiState.value = CommPrintUiState(
            generatingSheet = null,
            statusMessage = err.message
          )
          onStatusBanner(err.message ?: "Artwork generation failed.")
        }
      )
    }
  }

  fun onCleared() {
    cloudObserveJob?.cancel()
    aiJob?.cancel()
  }
}
