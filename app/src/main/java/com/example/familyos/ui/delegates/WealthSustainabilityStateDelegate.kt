package com.example.familyos.ui.delegates

import android.app.Application
import com.example.familyos.data.repository.WealthSustainabilityRepository
import com.example.familyos.domain.AiWealthCoachEngine
import com.example.familyos.domain.CashFlowSummary
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.domain.WealthPrintableRenderer
import com.example.familyos.domain.WealthSustainabilityEngine
import com.example.familyos.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * State delegate managing the Family Wealth, Financial Mastery & Sustainability Academy.
 * Combines offline-first + Firestore-synced workspace data with live Finance Hub cashflow,
 * milestones, Home Bank kid jars, and Food Waste logs.
 */
class WealthSustainabilityStateDelegate(
  private val application: Application,
  private val scope: CoroutineScope,
  private val familyMembersFlow: StateFlow<List<FamilyMember>>,
  private val cashFlowSummaryFlow: StateFlow<CashFlowSummary>,
  private val coupleMilestonesFlow: StateFlow<List<CoupleMilestone>>,
  private val foodWasteRecordsFlow: StateFlow<List<FoodWasteRecord>>,
  private val activeMemberProvider: () -> FamilyMember?,
  private val currentHouseholdIdProvider: () -> String,
  private val coMemberUidsProvider: () -> List<String>,
  private val onAwardPoints: (memberId: String, memberName: String, title: String, points: Int) -> Unit,
  private val onStatusBanner: (String) -> Unit
) {

  private val repo = WealthSustainabilityRepository(application)

  private val _snapshot = MutableStateFlow(repo.loadLocalSnapshot(familyMembersFlow.value))
  val snapshot: StateFlow<WealthSustainabilitySnapshot> = _snapshot.asStateFlow()

  private val _activeSection = MutableStateFlow(WealthWorkspaceSection.DASHBOARD)
  val activeSection: StateFlow<WealthWorkspaceSection> = _activeSection.asStateFlow()

  private val _selectedAgeTier = MutableStateFlow(WealthAgeTier.ALL_FAMILY)
  val selectedAgeTier: StateFlow<WealthAgeTier> = _selectedAgeTier.asStateFlow()

  private val _aiCoachState = MutableStateFlow<WealthAiCoachUiState>(WealthAiCoachUiState.Idle)
  val aiCoachState: StateFlow<WealthAiCoachUiState> = _aiCoachState.asStateFlow()

  private val _printUiState = MutableStateFlow<WealthPrintUiState>(WealthPrintUiState.Idle)
  val printUiState: StateFlow<WealthPrintUiState> = _printUiState.asStateFlow()

  private var cloudObserveJob: Job? = null
  private var observedHouseholdId: String = ""
  private var aiCoachJob: Job? = null

  val netWorthReport: StateFlow<HouseholdNetWorthReport> = combine(
    cashFlowSummaryFlow,
    _snapshot,
    coupleMilestonesFlow
  ) { summary, snap, milestones ->
    WealthSustainabilityEngine.computeNetWorthReport(summary, snap, milestones)
  }.stateIn(
    scope = scope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = WealthSustainabilityEngine.computeNetWorthReport(
      cashFlowSummaryFlow.value,
      _snapshot.value,
      coupleMilestonesFlow.value
    )
  )

  val ecoSavingsSummary: StateFlow<EcoSavingsSummary> = combine(
    _snapshot,
    foodWasteRecordsFlow
  ) { snap, waste ->
    WealthSustainabilityEngine.computeEcoSavingsSummary(snap, waste)
  }.stateIn(
    scope = scope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = WealthSustainabilityEngine.computeEcoSavingsSummary(
      _snapshot.value,
      foodWasteRecordsFlow.value
    )
  )

  val masteryOverview: StateFlow<WealthMasteryOverview> = combine(_snapshot) { arr ->
    WealthSustainabilityEngine.computeMasteryOverview(arr[0])
  }.stateIn(
    scope = scope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = WealthSustainabilityEngine.computeMasteryOverview(_snapshot.value)
  )

  val allLessons: StateFlow<List<WealthLessonModule>> = combine(_snapshot) { arr ->
    WealthSustainabilityEngine.allLessons(arr[0])
  }.stateIn(
    scope = scope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = WealthSustainabilityEngine.allLessons(_snapshot.value)
  )

  fun selectSection(section: WealthWorkspaceSection) {
    _activeSection.value = section
  }

  fun selectAgeTier(tier: WealthAgeTier) {
    _selectedAgeTier.value = tier
  }

  fun attachCloudSync(householdId: String) {
    if (householdId.isBlank() || householdId == observedHouseholdId) return
    observedHouseholdId = householdId
    cloudObserveJob?.cancel()
    cloudObserveJob = scope.launch {
      repo.observeCloudSnapshot(householdId).collect { remote ->
        if (remote != null && remote.updatedAtMillis > _snapshot.value.updatedAtMillis) {
          _snapshot.value = remote
          repo.saveLocalSnapshot(remote)
        }
      }
    }
  }

  fun syncHouseholdRoster(members: List<FamilyMember>) {
    if (members.isEmpty()) return
    val current = _snapshot.value
    val existingProgressById = current.memberProgress.associateBy { it.memberId }
    val updatedProgress = members.map { m ->
      existingProgressById[m.id]?.copy(memberName = m.name)
        ?: MemberWealthProgress(memberId = m.id, memberName = m.name)
    }

    val existingKidProfilesById = current.kidJarProfiles.associateBy { it.memberId }
    val kidCandidates = members.filter {
      it.role.contains("Kid", true) || it.role.contains("Child", true) || it.role.contains("Teen", true)
    }.ifEmpty { members.take(1) }

    val updatedKids = kidCandidates.map { m ->
      existingKidProfilesById[m.id]?.copy(memberName = m.name)
        ?: KidFourJarProfile(memberId = m.id, memberName = m.name)
    }

    if (updatedProgress != current.memberProgress || updatedKids != current.kidJarProfiles) {
      mutateSnapshot {
        it.copy(
          memberProgress = updatedProgress,
          kidJarProfiles = updatedKids
        )
      }
    }
  }

  private fun mutateSnapshot(transform: (WealthSustainabilitySnapshot) -> WealthSustainabilitySnapshot) {
    val next = transform(_snapshot.value).copy(updatedAtMillis = System.currentTimeMillis())
    _snapshot.value = next
    scope.launch {
      repo.saveLocalSnapshot(next)
      val hid = currentHouseholdIdProvider()
      if (hid.isNotBlank()) {
        repo.pushCloudSnapshot(hid, coMemberUidsProvider(), next)
      }
    }
  }

  // =========================================================================
  // ASSETS, LIABILITIES, SINKING FUNDS & ECO-HABITS CRUD
  // =========================================================================

  fun saveAsset(item: WealthAssetItem) {
    val enriched = item.copy(
      id = item.id.ifBlank { "ast_${UUID.randomUUID().toString().take(8)}" },
      name = item.name.trim(),
      updatedAtMillis = System.currentTimeMillis()
    )
    if (enriched.name.isBlank()) return
    mutateSnapshot { snap ->
      val list = snap.assets.filterNot { it.id == enriched.id } + enriched
      snap.copy(assets = list.sortedByDescending { it.currentValueCents })
    }
    onStatusBanner("Saved asset '${enriched.name}'.")
  }

  fun deleteAsset(assetId: String) {
    mutateSnapshot { snap -> snap.copy(assets = snap.assets.filterNot { it.id == assetId }) }
    onStatusBanner("Removed asset.")
  }

  fun saveLiability(item: WealthLiabilityItem) {
    val enriched = item.copy(
      id = item.id.ifBlank { "liab_${UUID.randomUUID().toString().take(8)}" },
      name = item.name.trim(),
      updatedAtMillis = System.currentTimeMillis()
    )
    if (enriched.name.isBlank()) return
    mutateSnapshot { snap ->
      val list = snap.liabilities.filterNot { it.id == enriched.id } + enriched
      snap.copy(liabilities = list.sortedByDescending { it.aprPercent })
    }
    onStatusBanner("Saved liability '${enriched.name}'.")
  }

  fun deleteLiability(liabilityId: String) {
    mutateSnapshot { snap -> snap.copy(liabilities = snap.liabilities.filterNot { it.id == liabilityId }) }
    onStatusBanner("Removed liability.")
  }

  fun saveSinkingFund(fund: WealthSinkingFund) {
    val enriched = fund.copy(
      id = fund.id.ifBlank { "sf_${UUID.randomUUID().toString().take(8)}" },
      title = fund.title.trim(),
      updatedAtMillis = System.currentTimeMillis()
    )
    if (enriched.title.isBlank()) return
    mutateSnapshot { snap ->
      val list = snap.sinkingFunds.filterNot { it.id == enriched.id } + enriched
      snap.copy(sinkingFunds = list)
    }
    onStatusBanner("Saved sinking fund '${enriched.title}'.")
  }

  fun contributeToSinkingFund(fundId: String, amountCents: Long) {
    if (amountCents <= 0L) return
    mutateSnapshot { snap ->
      snap.copy(
        sinkingFunds = snap.sinkingFunds.map { sf ->
          if (sf.id == fundId) sf.copy(savedAmountCents = sf.savedAmountCents + amountCents, updatedAtMillis = System.currentTimeMillis())
          else sf
        }
      )
    }
    onStatusBanner("Added contribution to sinking fund!")
  }

  fun deleteSinkingFund(fundId: String) {
    mutateSnapshot { snap -> snap.copy(sinkingFunds = snap.sinkingFunds.filterNot { it.id == fundId }) }
    onStatusBanner("Removed sinking fund.")
  }

  fun saveEcoEntry(entry: EcoSavingsEntry) {
    val enriched = entry.copy(
      id = entry.id.ifBlank { "eco_${UUID.randomUUID().toString().take(8)}" },
      title = entry.title.trim(),
      updatedAtMillis = System.currentTimeMillis()
    )
    if (enriched.title.isBlank()) return
    mutateSnapshot { snap ->
      val list = snap.ecoEntries.filterNot { it.id == enriched.id } + enriched
      snap.copy(ecoEntries = list)
    }
    onStatusBanner("Saved eco-habit '${enriched.title}'.")
  }

  fun toggleEcoEntryActive(entryId: String) {
    mutateSnapshot { snap ->
      snap.copy(
        ecoEntries = snap.ecoEntries.map { e ->
          if (e.id == entryId) e.copy(isActiveHabit = !e.isActiveHabit, updatedAtMillis = System.currentTimeMillis())
          else e
        }
      )
    }
  }

  fun deleteEcoEntry(entryId: String) {
    mutateSnapshot { snap -> snap.copy(ecoEntries = snap.ecoEntries.filterNot { it.id == entryId }) }
    onStatusBanner("Removed eco-living habit.")
  }

  // =========================================================================
  // ACADEMY LESSONS, QUIZZES & MEMBER MASTERY
  // =========================================================================

  fun completeLessonQuiz(lesson: WealthLessonModule, correctCount: Int, totalCount: Int) {
    val member = activeMemberProvider()
    val memberId = member?.id?.ifBlank { "family_default" } ?: "family_default"
    val memberName = member?.name?.ifBlank { "Family Member" } ?: "Family Member"
    val scorePct = if (totalCount > 0) ((correctCount.toDouble() / totalCount.toDouble()) * 100.0).toInt().coerceIn(0, 100) else 100
    val xpEarned = 40 + (scorePct / 2)

    mutateSnapshot { snap ->
      val existing = snap.memberProgress.firstOrNull { it.memberId == memberId }
        ?: MemberWealthProgress(memberId = memberId, memberName = memberName)
      val nextCompleted = (existing.completedLessonIds + lesson.id).distinct()
      val prevBest = existing.quizBestScores[lesson.id] ?: 0
      val nextScores = existing.quizBestScores + (lesson.id to maxOf(prevBest, scorePct))
      val updated = existing.copy(
        memberName = memberName,
        completedLessonIds = nextCompleted,
        quizBestScores = nextScores,
        xpPoints = existing.xpPoints + xpEarned,
        streakCount = existing.streakCount + 1,
        lastActivityMillis = System.currentTimeMillis()
      )
      val others = snap.memberProgress.filterNot { it.memberId == memberId }
      snap.copy(memberProgress = others + updated)
    }

    onAwardPoints(memberId, memberName, "Wealth Academy: ${lesson.title}", 25)
    onStatusBanner("Mastered '${lesson.title}' ($scorePct%)! +$xpEarned Wealth XP.")
  }

  fun deleteCustomAiLesson(lessonId: String) {
    mutateSnapshot { snap ->
      snap.copy(customAiLessons = snap.customAiLessons.filterNot { it.id == lessonId })
    }
    onStatusBanner("Removed custom AI lesson.")
  }

  // =========================================================================
  // KID 4-JAR PROFILE, CHALLENGES & MONTHLY MONEY COUNCIL
  // =========================================================================

  fun saveKidFourJarProfile(profile: KidFourJarProfile) {
    mutateSnapshot { snap ->
      val others = snap.kidJarProfiles.filterNot { it.memberId == profile.memberId }
      snap.copy(kidJarProfiles = others + profile)
    }
    onStatusBanner("Updated ${profile.memberName}'s 4-Jar split & match rules.")
  }

  fun toggleKidChallengeComplete(challengeId: String, memberId: String, memberName: String) {
    var justCompleted = false
    var challengeTitle = ""
    var rewardPts = 0
    mutateSnapshot { snap ->
      val updatedChallenges = snap.kidChallenges.map { ch ->
        if (ch.id != challengeId) ch
        else {
          challengeTitle = ch.title
          rewardPts = ch.rewardPoints
          val already = memberId in ch.completedMemberIds
          justCompleted = !already
          val nextIds = if (already) ch.completedMemberIds - memberId else ch.completedMemberIds + memberId
          ch.copy(completedMemberIds = nextIds)
        }
      }
      val existingProg = snap.memberProgress.firstOrNull { it.memberId == memberId }
        ?: MemberWealthProgress(memberId = memberId, memberName = memberName)
      val nextProg = if (justCompleted) {
        existingProg.copy(
          memberName = memberName,
          completedChallengeIds = (existingProg.completedChallengeIds + challengeId).distinct(),
          xpPoints = existingProg.xpPoints + rewardPts,
          lastActivityMillis = System.currentTimeMillis()
        )
      } else {
        existingProg.copy(
          completedChallengeIds = existingProg.completedChallengeIds - challengeId
        )
      }
      snap.copy(
        kidChallenges = updatedChallenges,
        memberProgress = snap.memberProgress.filterNot { it.memberId == memberId } + nextProg
      )
    }
    if (justCompleted && challengeTitle.isNotBlank()) {
      onAwardPoints(memberId, memberName, "4-Jar Challenge: $challengeTitle", rewardPts)
      onStatusBanner("$memberName completed '$challengeTitle' (+$rewardPts pts)!")
    }
  }

  fun recordMoneyCouncil(
    gratitudeWins: String,
    nextMonthFocus: String,
    ecoCommitment: String,
    kidsHighlight: String,
    participants: List<String>
  ) {
    val nw = netWorthReport.value
    val eco = ecoSavingsSummary.value
    val log = MoneyCouncilLog(
      id = "mc_${UUID.randomUUID().toString().take(8)}",
      monthKey = FinanceCalculationEngine.currentMonthKey(),
      completedAtMillis = System.currentTimeMillis(),
      netWorthSnapshotCents = nw.netWorthCents,
      runwayMonthsSnapshot = nw.emergencyRunwayMonths,
      ecoAnnualSavingsCents = eco.annualizedEcoHabitSavingsCents,
      gratitudeWins = gratitudeWins.trim(),
      nextMonthFocus = nextMonthFocus.trim(),
      ecoCommitment = ecoCommitment.trim(),
      kidsHighlight = kidsHighlight.trim(),
      participants = participants.ifEmpty { familyMembersFlow.value.map { it.name } }
    )
    mutateSnapshot { snap ->
      snap.copy(moneyCouncilLogs = listOf(log) + snap.moneyCouncilLogs)
    }
    onStatusBanner("Logged ${log.monthKey} Family Money Council! +100 Family Mastery XP.")
  }

  fun updateFamilyLegacy(statement: String, givingPercentGoal: Int) {
    mutateSnapshot { snap ->
      snap.copy(
        familyLegacyStatement = statement.trim().ifBlank { snap.familyLegacyStatement },
        givingPercentGoal = givingPercentGoal.coerceIn(0, 50)
      )
    }
    onStatusBanner("Updated Family Legacy Statement & Giving Goal.")
  }

  // =========================================================================
  // AI FAMILY WEALTH COACH & PRINTABLE ARTWORK
  // =========================================================================

  fun generateAiWealthCoachPlan(prompt: String, ageTier: WealthAgeTier) {
    aiCoachJob?.cancel()
    _aiCoachState.value = WealthAiCoachUiState.Loading("Crafting a tailored family lesson & plan...")
    aiCoachJob = scope.launch {
      val result = AiWealthCoachEngine.generateCustomPlan(
        userPrompt = prompt,
        preferredAgeTier = ageTier,
        netWorthReport = netWorthReport.value,
        ecoSummary = ecoSavingsSummary.value,
        householdSize = familyMembersFlow.value.size.coerceAtLeast(1)
      )
      result.onSuccess { bundle ->
        _aiCoachState.value = WealthAiCoachUiState.Preview(
          lesson = bundle.lesson,
          suggestedSinkingFund = bundle.suggestedSinkingFund,
          suggestedEcoHabit = bundle.suggestedEcoHabit,
          coachAdviceSummary = bundle.coachAdviceSummary
        )
      }.onFailure { err ->
        if (err is CancellationException) throw err
        _aiCoachState.value = WealthAiCoachUiState.Error(
          err.message ?: "Unable to reach AI Family Wealth Coach right now."
        )
      }
    }
  }

  fun savePreviewedAiCoachPlan(includeTrackers: Boolean = true) {
    val preview = _aiCoachState.value as? WealthAiCoachUiState.Preview ?: return
    mutateSnapshot { snap ->
      val nextLessons = listOf(preview.lesson) + snap.customAiLessons.filterNot { it.id == preview.lesson.id }
      val nextSinking = if (includeTrackers && preview.suggestedSinkingFund != null) {
        snap.sinkingFunds + preview.suggestedSinkingFund
      } else snap.sinkingFunds
      val nextEco = if (includeTrackers && preview.suggestedEcoHabit != null) {
        snap.ecoEntries + preview.suggestedEcoHabit
      } else snap.ecoEntries
      snap.copy(
        customAiLessons = nextLessons,
        sinkingFunds = nextSinking,
        ecoEntries = nextEco
      )
    }
    _aiCoachState.value = WealthAiCoachUiState.Idle
    onStatusBanner("Saved '${preview.lesson.title}' to Family Wealth Academy!")
  }

  fun clearAiCoachState() {
    aiCoachJob?.cancel()
    _aiCoachState.value = WealthAiCoachUiState.Idle
  }

  fun generatePrintableArtwork(sheetType: WealthPrintSheetType) {
    _printUiState.value = WealthPrintUiState.GeneratingArt(sheetType)
    scope.launch {
      val result = WealthPrintableRenderer.generateEditorialHeaderArt(application, sheetType)
      result.onSuccess { path ->
        mutateSnapshot { snap ->
          when (sheetType) {
            WealthPrintSheetType.FAMILY_WEALTH_ROADMAP -> snap.copy(roadmapIllustrationPath = path)
            WealthPrintSheetType.KID_FOUR_JAR_CHART -> snap.copy(kidChartIllustrationPath = path)
          }
        }
        _printUiState.value = WealthPrintUiState.Idle
        onStatusBanner("Generated warm editorial artwork for ${sheetType.title}!")
      }.onFailure { err ->
        if (err is CancellationException) throw err
        _printUiState.value = WealthPrintUiState.Error(err.message ?: "Could not generate illustration.")
      }
    }
  }

  fun onCleared() {
    cloudObserveJob?.cancel()
    aiCoachJob?.cancel()
  }
}
