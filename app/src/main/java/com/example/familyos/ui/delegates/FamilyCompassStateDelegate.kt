package com.example.familyos.ui.delegates

import android.app.Application
import com.example.familyos.data.repository.FamilyCompassRepository
import com.example.familyos.domain.AiFamilyCompassEngine
import com.example.familyos.domain.FamilyCompassEngine
import com.example.familyos.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CompassAiUiState(
  val isGenerating: Boolean = false,
  val latestPlan: AiCompassPlan? = null,
  val errorMessage: String? = null
)

/**
 * State-holder delegate for FamilyOS Compass (Guided Discovery, Focus Mode & Positive Habits).
 * Persists offline-first and syncs automatically to `/households/{householdId}/workspace/adoptionGuide`.
 */
class FamilyCompassStateDelegate(
  private val application: Application,
  private val scope: CoroutineScope,
  private val familyMembersFlow: StateFlow<List<FamilyMember>>,
  private val permissionsPolicyFlow: StateFlow<HouseholdPermissionsPolicy>,
  private val telemetryProvider: () -> LiveHouseholdAdoptionTelemetry,
  private val activeMemberProvider: () -> FamilyMember?,
  private val currentHouseholdIdProvider: () -> String,
  private val coMemberUidsProvider: () -> List<String>,
  private val onAwardPoints: (memberId: String, memberName: String, title: String, points: Int) -> Unit,
  private val onStatusBanner: (String) -> Unit
) {

  private val repository = FamilyCompassRepository(application)

  private val _snapshot = MutableStateFlow(repository.loadLocalSnapshot(familyMembersFlow.value))
  val snapshot: StateFlow<FamilyCompassSnapshot> = _snapshot.asStateFlow()

  private val _activeLens = MutableStateFlow(CompassLens.TODAY_ROADMAP)
  val activeLens: StateFlow<CompassLens> = _activeLens.asStateFlow()

  private val _selectedMemberId = MutableStateFlow(activeMemberProvider()?.id.orEmpty())
  val selectedMemberId: StateFlow<String> = _selectedMemberId.asStateFlow()

  private val _selectedRoleTrack = MutableStateFlow(CompassRoleTrack.PARENTS_ADMINS)
  val selectedRoleTrack: StateFlow<CompassRoleTrack> = _selectedRoleTrack.asStateFlow()

  private val _telemetry = MutableStateFlow(LiveHouseholdAdoptionTelemetry())
  val telemetry: StateFlow<LiveHouseholdAdoptionTelemetry> = _telemetry.asStateFlow()

  private val _aiState = MutableStateFlow(CompassAiUiState())
  val aiState: StateFlow<CompassAiUiState> = _aiState.asStateFlow()

  private val _celebrationBanner = MutableStateFlow<CompassCelebrationBanner?>(null)
  val celebrationBanner: StateFlow<CompassCelebrationBanner?> = _celebrationBanner.asStateFlow()

  private var cloudObserveJob: Job? = null
  private var aiJob: Job? = null
  private var observedHouseholdId: String = ""

  val focusVisibleSpaces: StateFlow<Set<GovernanceSpace>> = _snapshot
    .map { it.focusMode.resolveVisibleSpaces() }
    .stateIn(scope, SharingStarted.WhileSubscribed(5000), _snapshot.value.focusMode.resolveVisibleSpaces())

  val overviewSummary: StateFlow<CompassOverviewSummary> = combine(
    _snapshot,
    _telemetry,
    _selectedMemberId,
    permissionsPolicyFlow
  ) { snap, tel, memberId, policy ->
    FamilyCompassEngine.computeOverviewSummary(
      snapshot = snap,
      telemetry = tel,
      activeMemberId = memberId,
      quietHours = policy.quietHours
    )
  }.stateIn(
    scope,
    SharingStarted.WhileSubscribed(5000),
    FamilyCompassEngine.computeOverviewSummary(
      snapshot = _snapshot.value,
      telemetry = _telemetry.value,
      activeMemberId = _selectedMemberId.value,
      quietHours = permissionsPolicyFlow.value.quietHours
    )
  )

  val smartNextBestAction: StateFlow<SmartNextBestAction> = combine(
    _snapshot,
    _telemetry,
    _selectedMemberId
  ) { snap, tel, memberId ->
    val prog = snap.memberProgress.firstOrNull { it.memberId == memberId }
      ?: snap.memberProgress.firstOrNull()
    FamilyCompassEngine.computeSmartNextBestAction(
      telemetry = tel,
      progress = prog,
      visibleSpaces = snap.focusMode.resolveVisibleSpaces()
    )
  }.stateIn(
    scope,
    SharingStarted.WhileSubscribed(5000),
    FamilyCompassEngine.computeSmartNextBestAction(
      telemetry = _telemetry.value,
      progress = _snapshot.value.memberProgress.firstOrNull(),
      visibleSpaces = _snapshot.value.focusMode.resolveVisibleSpaces()
    )
  )

  val weeklySpotlight: StateFlow<WeeklyFeatureSpotlight> = _telemetry
    .map { tel -> FamilyCompassEngine.computeWeeklySpotlight(tel) }
    .stateIn(
      scope,
      SharingStarted.WhileSubscribed(5000),
      FamilyCompassEngine.computeWeeklySpotlight(_telemetry.value)
    )

  val completedRoadmapDays: StateFlow<Set<Int>> = combine(_snapshot, _telemetry) { snap, tel ->
    FamilyCompassEngine.computeCompletedRoadmapDays(snap, tel)
  }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptySet())

  val unlockedBadgeIds: StateFlow<Set<String>> = combine(
    _snapshot,
    _telemetry,
    _selectedMemberId
  ) { snap, tel, memberId ->
    val prog = snap.memberProgress.firstOrNull { it.memberId == memberId }
      ?: snap.memberProgress.firstOrNull()
    FamilyCompassEngine.evaluateUnlockedBadgeIds(snap, tel, prog)
  }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptySet())

  val dismissedTipKeys: StateFlow<Set<String>> = combine(_snapshot, _selectedMemberId) { snap, memberId ->
    val prog = snap.memberProgress.firstOrNull { it.memberId == memberId }
      ?: snap.memberProgress.firstOrNull()
    prog?.dismissedTipKeys.orEmpty().toSet()
  }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptySet())

  fun refreshTelemetry() {
    val latest = runCatching { telemetryProvider() }.getOrDefault(LiveHouseholdAdoptionTelemetry())
    _telemetry.value = latest
  }

  fun syncHouseholdRoster(members: List<FamilyMember>) {
    refreshTelemetry()
    if (members.isEmpty()) return
    if (_selectedMemberId.value.isBlank() || members.none { it.id == _selectedMemberId.value }) {
      val fallback = activeMemberProvider() ?: members.first()
      _selectedMemberId.value = fallback.id
      _selectedRoleTrack.value = CompassRoleTrack.inferFromRole(fallback.role)
    }
    val existingIds = _snapshot.value.memberProgress.map { it.memberId }.toSet()
    val missing = members.filter { it.id !in existingIds }
    if (missing.isNotEmpty()) {
      mutateSnapshot(syncCloud = false) { current ->
        current.copy(
          memberProgress = current.memberProgress + missing.map { m ->
            CompassMemberProgress(
              memberId = m.id,
              memberName = m.name,
              preferredRoleTrack = CompassRoleTrack.inferFromRole(m.role)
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

  fun selectLens(lens: CompassLens) {
    refreshTelemetry()
    _activeLens.value = lens
  }

  fun selectMember(memberId: String) {
    _selectedMemberId.value = memberId
    val member = familyMembersFlow.value.firstOrNull { it.id == memberId }
    val saved = _snapshot.value.memberProgress.firstOrNull { it.memberId == memberId }
    _selectedRoleTrack.value = saved?.preferredRoleTrack
      ?: member?.let { CompassRoleTrack.inferFromRole(it.role) }
      ?: CompassRoleTrack.PARENTS_ADMINS
  }

  fun selectRoleTrack(track: CompassRoleTrack) {
    _selectedRoleTrack.value = track
    val (memberId, memberName) = currentActor()
    mutateSnapshot { current ->
      current.copy(
        memberProgress = upsertMemberProgress(current.memberProgress, memberId, memberName) { p ->
          p.copy(preferredRoleTrack = track)
        }
      )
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

  private fun upsertMemberProgress(
    list: List<CompassMemberProgress>,
    memberId: String,
    memberName: String,
    transform: (CompassMemberProgress) -> CompassMemberProgress
  ): List<CompassMemberProgress> {
    val idx = list.indexOfFirst { it.memberId == memberId }
    return if (idx >= 0) {
      list.toMutableList().also { it[idx] = transform(it[idx].copy(memberName = memberName)) }
    } else {
      list + transform(
        CompassMemberProgress(
          memberId = memberId,
          memberName = memberName,
          preferredRoleTrack = _selectedRoleTrack.value
        )
      )
    }
  }

  private fun mutateSnapshot(
    syncCloud: Boolean = true,
    transform: (FamilyCompassSnapshot) -> FamilyCompassSnapshot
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

  // ---- ROADMAP, ROLE STEPS & DAILY HABIT QUEST ----
  fun completeRoadmapDay(step: CompassRoadmapStep) {
    val (memberId, memberName) = currentActor()
    val beforeBadges = unlockedBadgeIds.value
    mutateSnapshot { current ->
      current.copy(
        memberProgress = upsertMemberProgress(current.memberProgress, memberId, memberName) { p ->
          val days = (p.completedRoadmapDays + step.dayNumber).distinct().sorted()
          p.copy(
            completedRoadmapDays = days,
            compassXp = p.compassXp + step.pointsReward
          )
        }
      )
    }
    refreshTelemetry()
    onAwardPoints(memberId, memberName, "FamilyOS Day ${step.dayNumber}: ${step.title}", step.pointsReward)
    triggerCelebrationIfNeeded(
      defaultTitle = "Day ${step.dayNumber} Complete!",
      defaultSubtitle = "$memberName unlocked '${step.title}' (+${step.pointsReward} pts).",
      points = step.pointsReward,
      previousBadges = beforeBadges
    )
  }

  fun completeRoleStep(step: RoleStarterStep) {
    val (memberId, memberName) = currentActor()
    mutateSnapshot { current ->
      current.copy(
        memberProgress = upsertMemberProgress(current.memberProgress, memberId, memberName) { p ->
          p.copy(
            completedRoleStepIds = (p.completedRoleStepIds + step.id).distinct(),
            compassXp = p.compassXp + step.pointsReward
          )
        }
      )
    }
    onAwardPoints(memberId, memberName, "Starter Path: ${step.title}", step.pointsReward)
    _celebrationBanner.value = CompassCelebrationBanner(
      title = "Starter Step Done!",
      subtitle = "$memberName completed '${step.title}' (${step.roleTrack.shortLabel} Path).",
      pointsAwarded = step.pointsReward
    )
  }

  fun completeDailyHabitQuest() {
    val (memberId, memberName) = currentActor()
    val today = todayEpochDay()
    val beforeBadges = unlockedBadgeIds.value
    val existingProg = _snapshot.value.memberProgress.firstOrNull { it.memberId == memberId }
    if (existingProg?.lastDailyQuestEpochDay == today) {
      onStatusBanner("Today's 2-minute FamilyOS habit quest is already complete!")
      return
    }
    val nextStreak = when (existingProg?.lastDailyQuestEpochDay) {
      today - 1L -> (existingProg.dailyQuestStreakDays) + 1
      else -> 1
    }
    val (qTitle, _, _) = FamilyCompassEngine.dailyHabitQuestForToday()
    mutateSnapshot { current ->
      current.copy(
        memberProgress = upsertMemberProgress(current.memberProgress, memberId, memberName) { p ->
          p.copy(
            dailyQuestStreakDays = nextStreak,
            lastDailyQuestEpochDay = today,
            totalDailyQuestsCompleted = p.totalDailyQuestsCompleted + 1,
            compassXp = p.compassXp + 20
          )
        }
      )
    }
    refreshTelemetry()
    onAwardPoints(memberId, memberName, "Daily 2-Min Quest: $qTitle", 20)
    triggerCelebrationIfNeeded(
      defaultTitle = "$nextStreak-Day Habit Streak!",
      defaultSubtitle = "Amazing consistency, $memberName! Tomorrow brings a fresh 2-minute win.",
      points = 20,
      previousBadges = beforeBadges
    )
  }

  private fun triggerCelebrationIfNeeded(
    defaultTitle: String,
    defaultSubtitle: String,
    points: Int,
    previousBadges: Set<String>
  ) {
    val nowProg = _snapshot.value.memberProgress.firstOrNull { it.memberId == _selectedMemberId.value }
    val afterBadges = FamilyCompassEngine.evaluateUnlockedBadgeIds(_snapshot.value, _telemetry.value, nowProg)
    val newlyUnlocked = (afterBadges - previousBadges).firstOrNull()
    val badge = newlyUnlocked?.let { id -> FamilyCompassEngine.allBadges().firstOrNull { it.id == id } }
    _celebrationBanner.value = if (badge != null) {
      CompassCelebrationBanner(
        title = "Badge Unlocked: ${badge.title}!",
        subtitle = badge.description,
        pointsAwarded = points + badge.pointsBonus
      )
    } else {
      CompassCelebrationBanner(
        title = defaultTitle,
        subtitle = defaultSubtitle,
        pointsAwarded = points
      )
    }
  }

  fun dismissCelebration() {
    _celebrationBanner.value = null
  }

  // ---- FOCUS MODE (ANTI-OVERWHELM SPACE FILTER) ----
  fun applyFocusPreset(preset: FocusModePreset) {
    val targetSpaces = preset.defaultSpaces
    mutateSnapshot { current ->
      current.copy(
        focusMode = FocusModeConfig(
          preset = preset,
          customVisibleSpaceNames = targetSpaces.map { it.name }
        )
      )
    }
    val msg = when (preset) {
      FocusModePreset.CALM_START -> "Calm Start active — showing 4 core daily spaces."
      FocusModePreset.GROWING_RHYTHM -> "Growing Rhythm active — showing 8 key spaces."
      FocusModePreset.FULL_FAMILYOS -> "Full FamilyOS active — all 12 household spaces visible."
      FocusModePreset.CUSTOM -> "Custom Focus Mode saved."
    }
    onStatusBanner(msg)
  }

  fun toggleFocusSpace(space: GovernanceSpace, visible: Boolean) {
    val currentSet = _snapshot.value.focusMode.resolveVisibleSpaces().toMutableSet()
    if (visible) {
      currentSet.add(space)
    } else {
      if (currentSet.size <= 2) {
        onStatusBanner("Keep at least 2 core spaces visible in Focus Mode.")
        return
      }
      currentSet.remove(space)
    }
    val matchedPreset = when (currentSet) {
      FocusModePreset.CALM_START.defaultSpaces -> FocusModePreset.CALM_START
      FocusModePreset.GROWING_RHYTHM.defaultSpaces -> FocusModePreset.GROWING_RHYTHM
      GovernanceSpace.entries.toSet() -> FocusModePreset.FULL_FAMILYOS
      else -> FocusModePreset.CUSTOM
    }
    mutateSnapshot { current ->
      current.copy(
        focusMode = FocusModeConfig(
          preset = matchedPreset,
          customVisibleSpaceNames = currentSet.map { it.name }
        )
      )
    }
  }

  fun ensureSpaceVisibleForLaunch(space: GovernanceSpace?) {
    if (space == null) return
    val visible = _snapshot.value.focusMode.resolveVisibleSpaces()
    if (space !in visible) {
      toggleFocusSpace(space, true)
      onStatusBanner("Unlocked ${space.shortLabel} in Focus Mode for you.")
    }
  }

  // ---- GENTLE ROUTINE NUDGES ----
  fun updateNudgeConfig(transform: (GentleNudgeConfig) -> GentleNudgeConfig) {
    mutateSnapshot { current ->
      current.copy(nudgeConfig = transform(current.nudgeConfig))
    }
    onStatusBanner("Gentle nudge preferences saved.")
  }

  // ---- CONTEXTUAL IN-SPACE QUICK-START TIPS ----
  fun dismissSpaceTip(tipKey: String) {
    val (memberId, memberName) = currentActor()
    mutateSnapshot { current ->
      current.copy(
        memberProgress = upsertMemberProgress(current.memberProgress, memberId, memberName) { p ->
          p.copy(dismissedTipKeys = (p.dismissedTipKeys + tipKey).distinct())
        }
      )
    }
  }

  fun resetAllSpaceTips() {
    val (memberId, memberName) = currentActor()
    mutateSnapshot { current ->
      current.copy(
        memberProgress = upsertMemberProgress(current.memberProgress, memberId, memberName) { p ->
          p.copy(dismissedTipKeys = emptyList())
        }
      )
    }
    onStatusBanner("In-space quick-start tips restored.")
  }

  // ---- OPTIONAL AI FAMILYOS COMPANION ----
  fun askAiCompanion(painPoint: String) {
    val clean = painPoint.trim()
    if (clean.isBlank()) {
      onStatusBanner("Describe a daily challenge or pick a quick starter chip.")
      return
    }
    _aiState.value = CompassAiUiState(isGenerating = true)
    aiJob?.cancel()
    aiJob = scope.launch {
      val result = AiFamilyCompassEngine.buildActionPlan(
        painPoint = clean,
        roleTrack = _selectedRoleTrack.value,
        activeSpacesCount = overviewSummary.value.activeSpacesCount
      )
      result.fold(
        onSuccess = { plan ->
          _aiState.value = CompassAiUiState(isGenerating = false, latestPlan = plan)
          mutateSnapshot { current ->
            current.copy(recentAiPlans = (listOf(plan) + current.recentAiPlans).take(10))
          }
        },
        onFailure = { err ->
          _aiState.value = CompassAiUiState(
            isGenerating = false,
            errorMessage = err.message ?: "Could not reach AI Companion right now."
          )
        }
      )
    }
  }

  fun clearAiPlan() {
    _aiState.value = CompassAiUiState()
  }

  fun onCleared() {
    cloudObserveJob?.cancel()
    aiJob?.cancel()
  }
}
