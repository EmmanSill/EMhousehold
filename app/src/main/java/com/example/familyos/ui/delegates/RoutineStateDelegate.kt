package com.example.familyos.ui.delegates

import com.example.familyos.data.remote.HouseholdWorkspaceSyncRepository
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.domain.AiRoutineArchitectEngine
import com.example.familyos.domain.RoutineEngine
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.AuthSessionState
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdRoutine
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.PersonalGrowthGoal
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.Recipe
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.RoutineAiUiState
import com.example.familyos.model.RoutineApprovalStatus
import com.example.familyos.model.RoutineFocusRunnerState
import com.example.familyos.model.RoutineLiveStepStatus
import com.example.familyos.model.RoutineRunLog
import com.example.familyos.model.RoutineStep
import com.example.familyos.model.RoutineTargetSpace
import com.example.familyos.model.RoutineTimeBlock
import com.example.familyos.model.StudyArea
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * State-holder delegate for the FamilyOS Cross-System Routine Orchestrator.
 * Coordinates recurring reset cycles, Focus Runner step countdown timers, live
 * cross-space entity resolution across 13 modules, Gemini AI Routine Architect,
 * parent approval & ChoreActivityLog points attribution, and cloud sync.
 */
class RoutineStateDelegate(
  private val scope: CoroutineScope,
  private val repository: MealPlanningRepository,
  private val workspaceSyncRepo: HouseholdWorkspaceSyncRepository,
  private val authSessionState: StateFlow<AuthSessionState>,
  private val activePersonId: StateFlow<String>,
  private val familyMembers: StateFlow<List<FamilyMember>>,
  private val recipes: StateFlow<List<Recipe>>,
  private val plannedMeals: StateFlow<List<PlannedMeal>>,
  private val inventory: StateFlow<List<InventoryItem>>,
  private val groceryItems: StateFlow<List<GroceryItem>>,
  private val chores: StateFlow<List<HouseholdChore>>,
  private val maintenanceTasks: StateFlow<List<MaintenanceTask>>,
  private val bodyCareRoutines: StateFlow<List<BodyCareRoutine>>,
  private val outfitPlans: StateFlow<List<OutfitPlan>>,
  private val studyAreas: StateFlow<List<StudyArea>>,
  private val growthGoals: StateFlow<List<PersonalGrowthGoal>>,
  private val projectTasks: StateFlow<List<ProjectTask>>,
  private val checklists: StateFlow<List<HouseholdChecklist>>,
  private val relationshipPeople: StateFlow<List<RelationshipPerson>>,
  private val calendarEvents: StateFlow<List<FamilyCalendarEvent>>,
  private val currentActorAttribution: () -> Triple<String, String, String>,
  private val onAwardRoutinePoints: (memberId: String, memberName: String, routineTitle: String, points: Int) -> Unit,
  private val onQuickCompleteChore: (HouseholdChore) -> Unit,
  private val onQuickCompleteBodyCare: (BodyCareRoutine) -> Unit,
  private val onQuickCompleteProjectTask: (String) -> Unit,
  private val onNavigateDeepLink: (String) -> Unit,
  private val showBanner: (String) -> Unit,
  private val launchCloudSync: (
    clearQueueEntities: List<Pair<String, String>>,
    activityCategory: ActivityCategory?,
    activityAction: ActivityAction,
    activitySummary: String?,
    activityDeepLink: String?,
    block: suspend (householdId: String, memberUids: List<String>) -> Unit
  ) -> Unit
) {

  val routines: StateFlow<List<HouseholdRoutine>> =
    combine(repository.routines, activePersonId, authSessionState) { list, memberId, auth ->
      val uid = (auth as? AuthSessionState.SignedIn)?.uid.orEmpty()
      list.filter { it.isVisibleTo(uid, memberId) }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val routineRuns: StateFlow<List<RoutineRunLog>> =
    combine(repository.routineRuns, authSessionState) { runs, auth ->
      val uid = (auth as? AuthSessionState.SignedIn)?.uid.orEmpty()
      runs.filter { !it.privateItem || it.ownerUid.isBlank() || it.ownerUid == uid }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _focusRunnerState = MutableStateFlow<RoutineFocusRunnerState?>(null)
  val focusRunnerState: StateFlow<RoutineFocusRunnerState?> = _focusRunnerState.asStateFlow()

  private val _aiState = MutableStateFlow<RoutineAiUiState>(RoutineAiUiState.Idle)
  val aiState: StateFlow<RoutineAiUiState> = _aiState.asStateFlow()

  private val _focusedPrintRoutineId = MutableStateFlow<String?>(null)
  val focusedPrintRoutineId: StateFlow<String?> = _focusedPrintRoutineId.asStateFlow()

  private var runnerTimerJob: Job? = null
  private var aiGenerationJob: Job? = null

  fun setFocusedPrintRoutineId(routineId: String?) {
    _focusedPrintRoutineId.value = routineId
  }

  fun evaluateAutoResets() {
    scope.launch {
      val stored = repository.getCurrentRoutinesSnapshot()
      val (_, memberId, actorName) = currentActorAttribution()
      var resetCount = 0
      stored.forEach { routine ->
        if (RoutineEngine.shouldAutoReset(routine)) {
          val transition = RoutineEngine.resetRoutineForCycle(
            routine = routine,
            actorMemberId = memberId,
            actorName = actorName,
            reasonNote = "Automatic cycle reset"
          )
          repository.saveRoutine(transition.routine)
          transition.runLog?.let { archivedRun ->
            repository.saveRoutineRun(archivedRun)
            syncRun(archivedRun)
          }
          syncRoutine(transition.routine, recordActivity = false)
          resetCount++
        }
      }
      if (resetCount > 0) {
        showBanner("Reset $resetCount recurring ${if (resetCount == 1) "routine" else "routines"} for today's cycle.")
      }
    }
  }

  fun saveRoutine(routine: HouseholdRoutine) {
    val (uid, memberId, actorName) = currentActorAttribution()
    val normalizedSteps = routine.steps.mapIndexed { idx, s -> s.copy(sortOrder = idx) }
    val enriched = routine.copy(
      steps = normalizedSteps,
      ownerUid = routine.ownerUid.ifBlank { uid },
      ownerMemberId = routine.ownerMemberId.ifBlank { memberId },
      ownerMemberName = routine.ownerMemberName.ifBlank { actorName },
      createdByMemberId = routine.createdByMemberId.ifBlank { memberId },
      createdByName = routine.createdByName.ifBlank { actorName },
      lastResetCycleKey = routine.lastResetCycleKey.ifBlank {
        RoutineEngine.currentCycleKey(routine.recurrence)
      },
      updatedAtMillis = System.currentTimeMillis()
    )
    scope.launch {
      repository.saveRoutine(enriched)
      syncRoutine(
        routine = enriched,
        recordActivity = true,
        action = ActivityAction.UPDATED,
        summary = "Saved routine '${enriched.title}'"
      )
      showBanner("Saved routine '${enriched.title}'.")
    }
  }

  fun deleteRoutine(routineId: String) {
    scope.launch {
      val existing = repository.getCurrentRoutinesSnapshot().firstOrNull { it.id == routineId }
      if (_focusRunnerState.value?.routineId == routineId) {
        dismissFocusRunner()
      }
      repository.deleteRoutine(routineId)
      launchCloudSync(
        listOf("HOUSEHOLD_ROUTINE" to routineId),
        ActivityCategory.ROUTINES,
        ActivityAction.DELETED,
        "Deleted routine '${existing?.title ?: "Routine"}'",
        "familyos://routines"
      ) { hid, _ ->
        workspaceSyncRepo.deleteRoutine(hid, routineId).getOrThrow()
      }
      showBanner("Deleted routine.")
    }
  }

  fun togglePin(routine: HouseholdRoutine) {
    val updated = routine.copy(pinned = !routine.pinned, updatedAtMillis = System.currentTimeMillis())
    scope.launch {
      repository.saveRoutine(updated)
      syncRoutine(updated, recordActivity = false)
    }
  }

  fun toggleStep(routineId: String, stepId: String, durationSecondsSpent: Int = 0) {
    val (uid, memberId, actorName) = currentActorAttribution()
    scope.launch {
      val current = repository.getCurrentRoutinesSnapshot().firstOrNull { it.id == routineId } ?: return@launch
      val transition = RoutineEngine.toggleStep(
        routine = current,
        stepId = stepId,
        actorMemberId = memberId,
        actorName = actorName,
        durationSecondsSpent = durationSecondsSpent
      )
      val enriched = transition.routine.copy(ownerUid = transition.routine.ownerUid.ifBlank { uid })
      repository.saveRoutine(enriched)
      syncRoutine(
        routine = enriched,
        recordActivity = transition.newlyCompleted,
        action = if (transition.newlyCompleted) ActivityAction.COMPLETED else ActivityAction.UPDATED,
        summary = if (transition.newlyCompleted) {
          "Completed routine '${enriched.title}'"
        } else {
          "Updated '${enriched.title}'"
        }
      )
      transition.runLog?.let { run ->
        val enrichedRun = run.copy(ownerUid = run.ownerUid.ifBlank { uid })
        repository.saveRoutineRun(enrichedRun)
        syncRun(enrichedRun)
      }
      if (transition.pointsAwarded > 0) {
        onAwardRoutinePoints(memberId, actorName, enriched.title, transition.pointsAwarded)
        showBanner("Routine complete! +${transition.pointsAwarded} pts awarded to $actorName.")
      } else if (transition.newlyCompleted && enriched.approvalStatus == RoutineApprovalStatus.AWAITING_APPROVAL) {
        showBanner("All steps done! '${enriched.title}' awaiting parent sign-off.")
      } else if (transition.newlyCompleted) {
        showBanner("Completed '${enriched.title}'! Streak: ${enriched.streakCount}d.")
      }
    }
  }

  fun resetRoutine(routineId: String) {
    val (uid, memberId, actorName) = currentActorAttribution()
    scope.launch {
      val current = repository.getCurrentRoutinesSnapshot().firstOrNull { it.id == routineId } ?: return@launch
      val transition = RoutineEngine.resetRoutineForCycle(
        routine = current,
        actorMemberId = memberId,
        actorName = actorName,
        reasonNote = "Manual reset by $actorName"
      )
      val reset = transition.routine.copy(ownerUid = transition.routine.ownerUid.ifBlank { uid })
      repository.saveRoutine(reset)
      syncRoutine(reset, recordActivity = false)
      transition.runLog?.let { run ->
        val enrichedRun = run.copy(ownerUid = run.ownerUid.ifBlank { uid })
        repository.saveRoutineRun(enrichedRun)
        syncRun(enrichedRun)
      }
      showBanner("Reset steps for '${reset.title}'.")
    }
  }

  fun launchTemplate(template: HouseholdRoutine) {
    val (uid, memberId, actorName) = currentActorAttribution()
    val instance = RoutineEngine.instantiateFromTemplate(
      template = template,
      ownerMemberId = memberId,
      ownerMemberName = actorName,
      ownerUid = uid,
      privateItem = template.privateItem
    )
    scope.launch {
      repository.saveRoutine(instance)
      syncRoutine(
        routine = instance,
        recordActivity = true,
        action = ActivityAction.ADDED,
        summary = "Added routine '${instance.title}'"
      )
      showBanner("Added '${instance.title}' to Routines Hub.")
    }
  }

  fun saveAsTemplate(routine: HouseholdRoutine) {
    val (uid, memberId, actorName) = currentActorAttribution()
    val blueprint = routine.copy(
      id = "rtn_tpl_${System.currentTimeMillis()}",
      isTemplate = true,
      streakCount = 0,
      bestStreakCount = 0,
      lastCompletedDateString = "",
      approvalStatus = RoutineApprovalStatus.NONE,
      approvedByName = "",
      approvalNote = "",
      steps = routine.steps.map {
        it.copy(checked = false, checkedByMemberId = "", checkedByMemberName = "", checkedAtMillis = 0L)
      },
      ownerUid = routine.ownerUid.ifBlank { uid },
      ownerMemberId = routine.ownerMemberId.ifBlank { memberId },
      ownerMemberName = routine.ownerMemberName.ifBlank { actorName },
      updatedAtMillis = System.currentTimeMillis()
    )
    scope.launch {
      repository.saveRoutine(blueprint)
      syncRoutine(blueprint, recordActivity = false)
      showBanner("Saved '${blueprint.title}' as reusable blueprint.")
    }
  }

  fun approveRoutine(routineId: String, note: String) {
    val (uid, memberId, approverName) = currentActorAttribution()
    scope.launch {
      val current = repository.getCurrentRoutinesSnapshot().firstOrNull { it.id == routineId } ?: return@launch
      val completedById = current.steps.lastOrNull { it.checkedByMemberId.isNotBlank() }?.checkedByMemberId
        ?: current.assignedMemberIds.firstOrNull().orEmpty().ifBlank { current.ownerMemberId.ifBlank { memberId } }
      val completedByName = current.steps.lastOrNull { it.checkedByMemberName.isNotBlank() }?.checkedByMemberName
        ?: current.assignedMemberNames.firstOrNull().orEmpty().ifBlank { current.ownerMemberName.ifBlank { approverName } }
      val transition = RoutineEngine.approveRoutine(
        routine = current,
        approverName = approverName,
        approvalNote = note,
        completedByMemberId = completedById,
        completedByMemberName = completedByName
      )
      val enriched = transition.routine.copy(ownerUid = transition.routine.ownerUid.ifBlank { uid })
      repository.saveRoutine(enriched)
      syncRoutine(
        routine = enriched,
        recordActivity = true,
        action = ActivityAction.COMPLETED,
        summary = "Approved routine '${enriched.title}'"
      )
      transition.runLog?.let { run ->
        val enrichedRun = run.copy(ownerUid = run.ownerUid.ifBlank { uid })
        repository.saveRoutineRun(enrichedRun)
        syncRun(enrichedRun)
      }
      if (transition.pointsAwarded > 0) {
        onAwardRoutinePoints(completedById, completedByName, enriched.title, transition.pointsAwarded)
        showBanner("Signed off! +${transition.pointsAwarded} pts awarded to $completedByName.")
      } else {
        showBanner("Approved '${enriched.title}'!")
      }
    }
  }

  fun requestRevision(routineId: String, note: String) {
    val (_, _, approverName) = currentActorAttribution()
    scope.launch {
      val current = repository.getCurrentRoutinesSnapshot().firstOrNull { it.id == routineId } ?: return@launch
      val updated = RoutineEngine.requestRevision(current, approverName, note)
      repository.saveRoutine(updated)
      syncRoutine(
        routine = updated,
        recordActivity = true,
        action = ActivityAction.UPDATED,
        summary = "Requested routine redo on '${updated.title}'"
      )
      showBanner("Sent '${updated.title}' back for quick touch-ups.")
    }
  }

  // ---------------------------------------------------------------------------
  // Focus Runner Controls
  // ---------------------------------------------------------------------------

  fun startFocusRunner(routineId: String, initialStepIndex: Int? = null) {
    val routine = routines.value.firstOrNull { it.id == routineId } ?: return
    val steps = routine.steps.sortedBy { it.sortOrder }
    if (steps.isEmpty()) {
      showBanner("Add at least one step before starting the Focus Runner.")
      return
    }
    val startIdx = (initialStepIndex ?: steps.indexOfFirst { !it.checked }.takeIf { it >= 0 } ?: 0)
      .coerceIn(0, steps.lastIndex)
    val initialSeconds = steps[startIdx].estimatedSeconds.coerceIn(30, 7200)
    _focusRunnerState.value = RoutineFocusRunnerState(
      routineId = routineId,
      stepIndex = startIdx,
      remainingSeconds = initialSeconds,
      isRunning = true,
      totalElapsedSeconds = 0,
      completedSession = false
    )
    restartRunnerTicker()
  }

  fun dismissFocusRunner() {
    runnerTimerJob?.cancel()
    runnerTimerJob = null
    _focusRunnerState.value = null
  }

  fun toggleRunnerPlayPause() {
    val curr = _focusRunnerState.value ?: return
    if (curr.completedSession) return
    val nextRunning = !curr.isRunning
    _focusRunnerState.value = curr.copy(isRunning = nextRunning)
    if (nextRunning) restartRunnerTicker() else {
      runnerTimerJob?.cancel()
      runnerTimerJob = null
    }
  }

  fun addRunnerMinute() {
    val curr = _focusRunnerState.value ?: return
    _focusRunnerState.value = curr.copy(remainingSeconds = (curr.remainingSeconds + 60).coerceAtMost(7200))
  }

  fun resetRunnerStepTimer() {
    val curr = _focusRunnerState.value ?: return
    val routine = routines.value.firstOrNull { it.id == curr.routineId } ?: return
    val steps = routine.steps.sortedBy { it.sortOrder }
    val step = steps.getOrNull(curr.stepIndex) ?: return
    _focusRunnerState.value = curr.copy(remainingSeconds = step.estimatedSeconds.coerceIn(30, 7200))
  }

  fun selectRunnerStep(stepIndex: Int) {
    val curr = _focusRunnerState.value ?: return
    val routine = routines.value.firstOrNull { it.id == curr.routineId } ?: return
    val steps = routine.steps.sortedBy { it.sortOrder }
    if (steps.isEmpty()) return
    val targetIdx = stepIndex.coerceIn(0, steps.lastIndex)
    _focusRunnerState.value = curr.copy(
      stepIndex = targetIdx,
      remainingSeconds = steps[targetIdx].estimatedSeconds.coerceIn(30, 7200),
      completedSession = false
    )
  }

  fun completeRunnerCurrentStepAndAdvance() {
    val curr = _focusRunnerState.value ?: return
    val routine = routines.value.firstOrNull { it.id == curr.routineId } ?: return
    val steps = routine.steps.sortedBy { it.sortOrder }
    val currentStep = steps.getOrNull(curr.stepIndex) ?: return

    val (uid, memberId, actorName) = currentActorAttribution()
    scope.launch {
      val latest = repository.getCurrentRoutinesSnapshot().firstOrNull { it.id == routine.id } ?: routine
      val transition = RoutineEngine.setStepChecked(
        routine = latest,
        stepId = currentStep.id,
        checked = true,
        actorMemberId = memberId,
        actorName = actorName,
        durationSecondsSpent = curr.totalElapsedSeconds
      )
      val enriched = transition.routine.copy(ownerUid = transition.routine.ownerUid.ifBlank { uid })
      repository.saveRoutine(enriched)
      syncRoutine(
        routine = enriched,
        recordActivity = transition.newlyCompleted,
        action = if (transition.newlyCompleted) ActivityAction.COMPLETED else ActivityAction.UPDATED,
        summary = if (transition.newlyCompleted) "Completed routine '${enriched.title}'" else null
      )
      transition.runLog?.let { run ->
        val enrichedRun = run.copy(ownerUid = run.ownerUid.ifBlank { uid })
        repository.saveRoutineRun(enrichedRun)
        syncRun(enrichedRun)
      }
      if (transition.pointsAwarded > 0) {
        onAwardRoutinePoints(memberId, actorName, enriched.title, transition.pointsAwarded)
      }

      val latestRunner = _focusRunnerState.value ?: curr
      val nextIndex = latestRunner.stepIndex + 1
      if (nextIndex < steps.size) {
        val nextStep = steps[nextIndex]
        _focusRunnerState.value = latestRunner.copy(
          stepIndex = nextIndex,
          remainingSeconds = nextStep.estimatedSeconds.coerceIn(30, 7200),
          completedSession = false
        )
      } else {
        runnerTimerJob?.cancel()
        runnerTimerJob = null
        _focusRunnerState.value = latestRunner.copy(
          isRunning = false,
          completedSession = true
        )
      }
    }
  }

  fun finishRunnerSession(notes: String = "") {
    val curr = _focusRunnerState.value ?: return
    val (uid, memberId, actorName) = currentActorAttribution()
    scope.launch {
      val latest = repository.getCurrentRoutinesSnapshot().firstOrNull { it.id == curr.routineId } ?: return@launch
      val transition = RoutineEngine.completeRoutineSession(
        routine = latest,
        durationSecondsSpent = curr.totalElapsedSeconds,
        actorMemberId = memberId,
        actorName = actorName,
        notes = notes
      )
      val enriched = transition.routine.copy(ownerUid = transition.routine.ownerUid.ifBlank { uid })
      repository.saveRoutine(enriched)
      syncRoutine(
        routine = enriched,
        recordActivity = true,
        action = ActivityAction.COMPLETED,
        summary = "Finished routine '${enriched.title}'"
      )
      transition.runLog?.let { run ->
        val enrichedRun = run.copy(ownerUid = run.ownerUid.ifBlank { uid })
        repository.saveRoutineRun(enrichedRun)
        syncRun(enrichedRun)
      }
      if (transition.pointsAwarded > 0) {
        onAwardRoutinePoints(memberId, actorName, enriched.title, transition.pointsAwarded)
        showBanner("Finished '${enriched.title}'! +${transition.pointsAwarded} pts!")
      } else {
        showBanner("Completed '${enriched.title}'!")
      }
      runnerTimerJob?.cancel()
      runnerTimerJob = null
      val latestRunner = _focusRunnerState.value ?: curr
      _focusRunnerState.value = latestRunner.copy(isRunning = false, completedSession = true)
    }
  }

  private fun restartRunnerTicker() {
    runnerTimerJob?.cancel()
    runnerTimerJob = scope.launch {
      while (isActive) {
        delay(1000L)
        val curr = _focusRunnerState.value ?: break
        if (!curr.isRunning || curr.completedSession) break
        val nextRem = (curr.remainingSeconds - 1).coerceAtLeast(0)
        _focusRunnerState.value = curr.copy(
          remainingSeconds = nextRem,
          totalElapsedSeconds = curr.totalElapsedSeconds + 1,
          isRunning = nextRem > 0
        )
        if (nextRem == 0) break
      }
    }
  }

  // ---------------------------------------------------------------------------
  // Cross-System Live Status & Direct Execution
  // ---------------------------------------------------------------------------

  fun resolveStepStatus(step: RoutineStep): RoutineLiveStepStatus = RoutineEngine.resolveStepLiveStatus(
    step = step,
    todayDateStr = LocalDate.now().toString(),
    todayEpochDay = LocalDate.now().toEpochDay(),
    plannedMeals = plannedMeals.value,
    recipesById = recipes.value.associateBy { it.id },
    inventory = inventory.value,
    groceryItems = groceryItems.value,
    chores = chores.value,
    maintenanceTasks = maintenanceTasks.value,
    bodyCareRoutines = bodyCareRoutines.value,
    outfitPlans = outfitPlans.value,
    studyAreas = studyAreas.value,
    growthGoals = growthGoals.value,
    projectTasks = projectTasks.value,
    checklists = checklists.value,
    relationshipPeople = relationshipPeople.value,
    calendarEvents = calendarEvents.value
  )

  fun triggerLinkedSpaceAction(step: RoutineStep) {
    when (step.targetSpace) {
      RoutineTargetSpace.CHORE -> {
        val target = chores.value.firstOrNull { !it.isDeleted && it.id == step.targetEntityId }
        if (target != null && target.status == ChoreStatus.PENDING) {
          onQuickCompleteChore(target)
          return
        }
      }
      RoutineTargetSpace.BODY_CARE_RITUAL -> {
        val target = bodyCareRoutines.value.firstOrNull { it.id == step.targetEntityId }
        val today = LocalDate.now().toString()
        if (target != null && target.lastCompletedDate != today) {
          onQuickCompleteBodyCare(target)
          return
        }
      }
      RoutineTargetSpace.GOAL_PROJECT_TASK -> {
        val target = projectTasks.value.firstOrNull { it.id == step.targetEntityId }
        if (target != null && !target.isDone) {
          onQuickCompleteProjectTask(target.id)
          return
        }
      }
      else -> Unit
    }
    if (step.targetSpace != RoutineTargetSpace.GENERAL) {
      onNavigateDeepLink(step.targetSpace.deepLinkUri)
    }
  }

  // ---------------------------------------------------------------------------
  // Gemini AI Routine Architect
  // ---------------------------------------------------------------------------

  fun generateWithAi(
    prompt: String,
    preferredBlock: RoutineTimeBlock?,
    privateItem: Boolean
  ) {
    aiGenerationJob?.cancel()
    val (uid, memberId, actorName) = currentActorAttribution()
    val memberNames = familyMembers.value.map { it.name }.filter { it.isNotBlank() }
    _aiState.value = RoutineAiUiState.Loading("Architecting cross-system FamilyOS routine…")
    aiGenerationJob = scope.launch {
      val result = AiRoutineArchitectEngine.generateRoutineDraft(
        userPrompt = prompt,
        preferredBlock = preferredBlock,
        householdMemberNames = memberNames,
        ownerMemberId = memberId,
        ownerMemberName = actorName,
        ownerUid = uid,
        privateItem = privateItem
      )
      result.fold(
        onSuccess = { draft ->
          _aiState.value = RoutineAiUiState.Preview(routine = draft, promptUsed = prompt)
        },
        onFailure = { err ->
          _aiState.value = RoutineAiUiState.Error(
            err.localizedMessage?.takeIf { it.isNotBlank() }
              ?: "Could not design routine right now. Check your connection and try again."
          )
        }
      )
    }
  }

  fun acceptAiDraft(draft: HouseholdRoutine) {
    saveRoutine(draft)
    _aiState.value = RoutineAiUiState.Idle
  }

  fun resetAiState() {
    aiGenerationJob?.cancel()
    _aiState.value = RoutineAiUiState.Idle
  }

  private fun syncRoutine(
    routine: HouseholdRoutine,
    recordActivity: Boolean = false,
    action: ActivityAction = ActivityAction.UPDATED,
    summary: String? = null
  ) {
    launchCloudSync(
      listOf("HOUSEHOLD_ROUTINE" to routine.id),
      if (recordActivity && !routine.privateItem) ActivityCategory.ROUTINES else null,
      action,
      summary,
      "familyos://routines"
    ) { hid, uids ->
      workspaceSyncRepo.upsertRoutine(hid, routine, uids).getOrThrow()
    }
  }

  private fun syncRun(run: RoutineRunLog) {
    launchCloudSync(
      listOf("ROUTINE_RUN" to run.id),
      null,
      ActivityAction.COMPLETED,
      null,
      null
    ) { hid, uids ->
      workspaceSyncRepo.upsertRoutineRun(hid, run, uids).getOrThrow()
    }
  }
}
