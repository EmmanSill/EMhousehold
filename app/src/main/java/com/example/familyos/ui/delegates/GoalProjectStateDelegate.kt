package com.example.familyos.ui.delegates

import android.app.Application
import android.net.Uri
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.domain.AiGoalPlannerEngine
import com.example.familyos.domain.GoalProjectCoverMediaPipeline
import com.example.familyos.domain.GoalProjectEngine
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.ChecklistCategory
import com.example.familyos.model.ChecklistItem
import com.example.familyos.model.ChecklistLinkTargetType
import com.example.familyos.model.ChecklistLinkedSpace
import com.example.familyos.model.ChecklistRecurrence
import com.example.familyos.model.ChecklistSection
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GoalAiPlanDraft
import com.example.familyos.model.GoalAiUiState
import com.example.familyos.model.GoalCoverArtStyle
import com.example.familyos.model.GoalCoverTargetType
import com.example.familyos.model.GoalMilestone
import com.example.familyos.model.GoalProject
import com.example.familyos.model.GoalProjectCoverUiState
import com.example.familyos.model.GoalStatus
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdGoal
import com.example.familyos.model.ProjectExpenseEntry
import com.example.familyos.model.ProjectStatus
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.ResolvedGoalProjectCover
import com.example.familyos.model.TaskPriority
import com.example.familyos.model.TaskStatus
import com.example.familyos.model.TaskSubItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/**
 * State delegate managing Household Goals, Goal Projects, Project Tasks, AI Goal Planning,
 * AI Cover Artwork & Vision Board media, Budget/Expense tracking, Privacy Cascading, and
 * deep bidirectional Checklist integration.
 */
class GoalProjectStateDelegate(
  private val application: Application,
  private val repository: MealPlanningRepository,
  private val scope: CoroutineScope,
  private val familyMembersProvider: () -> List<FamilyMember>,
  private val activeMemberProvider: () -> FamilyMember?,
  private val signedInUidProvider: () -> String,
  private val currencySymbolProvider: () -> String,
  private val onSaveChecklist: (HouseholdChecklist) -> Unit,
  private val onLogActivity: (ActivityCategory, ActivityAction, String, String) -> Unit,
  private val onNotifySync: () -> Unit,
  private val onStatusBanner: (String) -> Unit,
  private val onAwardPoints: (memberId: String, memberName: String, title: String, points: Int) -> Unit = { _, _, _, _ -> }
) {

  val householdGoals: StateFlow<List<HouseholdGoal>> = repository.householdGoals
    .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val goalProjects: StateFlow<List<GoalProject>> = repository.goalProjects
    .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val projectTasks: StateFlow<List<ProjectTask>> = repository.projectTasks
    .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _aiState = MutableStateFlow<GoalAiUiState>(GoalAiUiState.Idle)
  val aiState: StateFlow<GoalAiUiState> = _aiState.asStateFlow()

  private val _workflowCelebration = MutableStateFlow<com.example.familyos.model.WorkflowCelebrationBanner?>(null)
  val workflowCelebration: StateFlow<com.example.familyos.model.WorkflowCelebrationBanner?> = _workflowCelebration.asStateFlow()

  private val _deepLinkTarget = MutableStateFlow<com.example.familyos.model.GoalsHubDeepLinkTarget?>(null)
  val deepLinkTarget: StateFlow<com.example.familyos.model.GoalsHubDeepLinkTarget?> = _deepLinkTarget.asStateFlow()

  private val _coverStates = MutableStateFlow<Map<String, GoalProjectCoverUiState>>(
    GoalProjectCoverMediaPipeline.loadAllCachedCovers(application).mapValues { (_, cover) ->
      GoalProjectCoverUiState.Ready(cover)
    }
  )
  val coverStates: StateFlow<Map<String, GoalProjectCoverUiState>> = _coverStates.asStateFlow()

  private val activeCoverJobs = mutableMapOf<String, Job>()
  private var batchMissingCoverJob: Job? = null

  private fun actorUid(): String = signedInUidProvider().trim()
  private fun actorMember(): FamilyMember? = activeMemberProvider()

  fun dismissWorkflowCelebration() {
    _workflowCelebration.value = null
  }

  fun setDeepLinkTarget(target: com.example.familyos.model.GoalsHubDeepLinkTarget?) {
    _deepLinkTarget.value = target
  }

  fun consumeDeepLinkTarget() {
    _deepLinkTarget.value = null
  }

  private fun currentCoverForKey(targetKey: String): ResolvedGoalProjectCover? {
    return when (val st = _coverStates.value[targetKey]) {
      is GoalProjectCoverUiState.Ready -> st.cover
      is GoalProjectCoverUiState.Loading -> st.previousCover
      is GoalProjectCoverUiState.Error -> st.previousCover
      else -> GoalProjectCoverMediaPipeline.getCachedCover(application, targetKey)
    }
  }

  fun generateGoalCoverArtwork(
    goal: HouseholdGoal,
    style: GoalCoverArtStyle = GoalCoverArtStyle.EDITORIAL_ILLUSTRATION,
    customHint: String = "",
    forceRegenerate: Boolean = true
  ) {
    val targetKey = GoalProjectCoverMediaPipeline.targetKeyForGoal(goal.id)
    val existing = currentCoverForKey(targetKey)
    if (!forceRegenerate && existing != null) {
      _coverStates.update { it + (targetKey to GoalProjectCoverUiState.Ready(existing)) }
      return
    }
    if (!forceRegenerate && _coverStates.value[targetKey] is GoalProjectCoverUiState.Loading) return

    activeCoverJobs[targetKey]?.cancel()
    val effectiveStyle = if (style == GoalCoverArtStyle.UPLOADED_PHOTO) GoalCoverArtStyle.EDITORIAL_ILLUSTRATION else style
    _coverStates.update {
      it + (targetKey to GoalProjectCoverUiState.Loading(targetKey, effectiveStyle, existing))
    }
    activeCoverJobs[targetKey] = scope.launch {
      val result = GoalProjectCoverMediaPipeline.generateGoalCover(
        context = application,
        goal = goal,
        style = effectiveStyle,
        customHint = customHint
      )
      result.fold(
        onSuccess = { saved ->
          _coverStates.update { it + (targetKey to GoalProjectCoverUiState.Ready(saved)) }
        },
        onFailure = { err ->
          _coverStates.update {
            it + (targetKey to GoalProjectCoverUiState.Error(
              targetKey = targetKey,
              message = err.message ?: "Failed to generate artwork for \"${goal.title}\".",
              previousCover = existing
            ))
          }
        }
      )
    }
  }

  fun generateProjectCoverArtwork(
    project: GoalProject,
    style: GoalCoverArtStyle = GoalCoverArtStyle.EDITORIAL_ILLUSTRATION,
    customHint: String = "",
    forceRegenerate: Boolean = true
  ) {
    val targetKey = GoalProjectCoverMediaPipeline.targetKeyForProject(project.id)
    val existing = currentCoverForKey(targetKey)
    if (!forceRegenerate && existing != null) {
      _coverStates.update { it + (targetKey to GoalProjectCoverUiState.Ready(existing)) }
      return
    }
    if (!forceRegenerate && _coverStates.value[targetKey] is GoalProjectCoverUiState.Loading) return

    activeCoverJobs[targetKey]?.cancel()
    val effectiveStyle = if (style == GoalCoverArtStyle.UPLOADED_PHOTO) GoalCoverArtStyle.EDITORIAL_ILLUSTRATION else style
    val parentGoalTitle = householdGoals.value.firstOrNull { it.id == project.goalId }?.title.orEmpty()
    val projTasks = projectTasks.value.filter { it.projectId == project.id }
    _coverStates.update {
      it + (targetKey to GoalProjectCoverUiState.Loading(targetKey, effectiveStyle, existing))
    }
    activeCoverJobs[targetKey] = scope.launch {
      val result = GoalProjectCoverMediaPipeline.generateProjectCover(
        context = application,
        project = project,
        parentGoalTitle = parentGoalTitle,
        tasks = projTasks,
        style = effectiveStyle,
        customHint = customHint
      )
      result.fold(
        onSuccess = { saved ->
          _coverStates.update { it + (targetKey to GoalProjectCoverUiState.Ready(saved)) }
        },
        onFailure = { err ->
          _coverStates.update {
            it + (targetKey to GoalProjectCoverUiState.Error(
              targetKey = targetKey,
              message = err.message ?: "Failed to generate artwork for \"${project.title}\".",
              previousCover = existing
            ))
          }
        }
      )
    }
  }

  fun importCustomCoverPhoto(
    targetType: GoalCoverTargetType,
    targetId: String,
    title: String,
    photoUri: Uri
  ) {
    val targetKey = when (targetType) {
      GoalCoverTargetType.GOAL -> GoalProjectCoverMediaPipeline.targetKeyForGoal(targetId)
      GoalCoverTargetType.PROJECT -> GoalProjectCoverMediaPipeline.targetKeyForProject(targetId)
    }
    val existing = currentCoverForKey(targetKey)
    activeCoverJobs[targetKey]?.cancel()
    _coverStates.update {
      it + (targetKey to GoalProjectCoverUiState.Loading(targetKey, GoalCoverArtStyle.UPLOADED_PHOTO, existing))
    }
    activeCoverJobs[targetKey] = scope.launch {
      val result = GoalProjectCoverMediaPipeline.importPickedPhotoAsCover(
        context = application,
        sourceUri = photoUri,
        targetType = targetType,
        targetId = targetId,
        title = title
      )
      result.fold(
        onSuccess = { saved ->
          _coverStates.update { it + (targetKey to GoalProjectCoverUiState.Ready(saved)) }
          onStatusBanner("Updated cover photo for \"$title\".")
        },
        onFailure = { err ->
          _coverStates.update {
            it + (targetKey to GoalProjectCoverUiState.Error(
              targetKey = targetKey,
              message = err.message ?: "Could not save selected photo.",
              previousCover = existing
            ))
          }
        }
      )
    }
  }

  fun removeCoverArtwork(targetType: GoalCoverTargetType, targetId: String) {
    val targetKey = when (targetType) {
      GoalCoverTargetType.GOAL -> GoalProjectCoverMediaPipeline.targetKeyForGoal(targetId)
      GoalCoverTargetType.PROJECT -> GoalProjectCoverMediaPipeline.targetKeyForProject(targetId)
    }
    activeCoverJobs[targetKey]?.cancel()
    GoalProjectCoverMediaPipeline.removeCover(application, targetKey)
    _coverStates.update { it - targetKey }
    onStatusBanner("Cover artwork removed.")
  }

  fun generateMissingCoversForVisibleItems(
    goals: List<HouseholdGoal>,
    projects: List<GoalProject>,
    style: GoalCoverArtStyle = GoalCoverArtStyle.EDITORIAL_ILLUSTRATION
  ) {
    val missingGoals = goals.filter { g ->
      val key = GoalProjectCoverMediaPipeline.targetKeyForGoal(g.id)
      val st = _coverStates.value[key]
      st !is GoalProjectCoverUiState.Ready && st !is GoalProjectCoverUiState.Loading
    }
    val missingProjects = projects.filter { p ->
      val key = GoalProjectCoverMediaPipeline.targetKeyForProject(p.id)
      val st = _coverStates.value[key]
      st !is GoalProjectCoverUiState.Ready && st !is GoalProjectCoverUiState.Loading
    }
    if (missingGoals.isEmpty() && missingProjects.isEmpty()) {
      onStatusBanner("All visible goals and projects already have cover artwork.")
      return
    }
    batchMissingCoverJob?.cancel()
    onStatusBanner("Generating AI artwork for ${missingGoals.size + missingProjects.size} goals & projects...")
    batchMissingCoverJob = scope.launch {
      missingGoals.forEach { goal ->
        val key = GoalProjectCoverMediaPipeline.targetKeyForGoal(goal.id)
        _coverStates.update { it + (key to GoalProjectCoverUiState.Loading(key, style, null)) }
        val res = GoalProjectCoverMediaPipeline.generateGoalCover(application, goal, style)
        res.fold(
          onSuccess = { saved -> _coverStates.update { it + (key to GoalProjectCoverUiState.Ready(saved)) } },
          onFailure = { err ->
            _coverStates.update {
              it + (key to GoalProjectCoverUiState.Error(key, err.message ?: "Artwork generation failed.", null))
            }
          }
        )
      }
      missingProjects.forEach { proj ->
        val key = GoalProjectCoverMediaPipeline.targetKeyForProject(proj.id)
        val parentTitle = householdGoals.value.firstOrNull { it.id == proj.goalId }?.title.orEmpty()
        val pTasks = projectTasks.value.filter { it.projectId == proj.id }
        _coverStates.update { it + (key to GoalProjectCoverUiState.Loading(key, style, null)) }
        val res = GoalProjectCoverMediaPipeline.generateProjectCover(application, proj, parentTitle, pTasks, style)
        res.fold(
          onSuccess = { saved -> _coverStates.update { it + (key to GoalProjectCoverUiState.Ready(saved)) } },
          onFailure = { err ->
            _coverStates.update {
              it + (key to GoalProjectCoverUiState.Error(key, err.message ?: "Artwork generation failed.", null))
            }
          }
        )
      }
    }
  }

  private suspend fun evaluateAndPersistCascade(
    completedChecklistId: String? = null,
    completedTaskId: String? = null,
    completedMilestoneGoalId: String? = null,
    completedMilestoneTitle: String? = null,
    overrideGoals: List<HouseholdGoal>? = null,
    overrideProjects: List<GoalProject>? = null,
    overrideTasks: List<ProjectTask>? = null,
    overrideChecklist: HouseholdChecklist? = null
  ) {
    val currentChecklists = repository.getCurrentChecklistsSnapshot().associateBy { it.id }.toMutableMap()
    if (overrideChecklist != null) {
      currentChecklists[overrideChecklist.id] = overrideChecklist
    }
    val cascade = GoalProjectEngine.evaluateTwoWayCompletionAndUnlockCascade(
      completedChecklistId = completedChecklistId,
      completedTaskId = completedTaskId,
      completedMilestoneGoalId = completedMilestoneGoalId,
      completedMilestoneTitle = completedMilestoneTitle,
      goals = overrideGoals ?: householdGoals.value,
      projects = overrideProjects ?: goalProjects.value,
      tasks = overrideTasks ?: projectTasks.value,
      checklistsById = currentChecklists
    )
    if (!cascade.hasAnyChanges && cascade.celebrationHeadline.isBlank()) return

    cascade.updatedTasks.forEach { repository.saveProjectTask(it) }
    cascade.updatedProjects.forEach { repository.saveGoalProject(it) }
    cascade.updatedGoals.forEach { repository.saveHouseholdGoal(it) }

    val member = actorMember()
    val recipientId = member?.id.orEmpty()
    val recipientName = member?.name.orEmpty().ifBlank { "Family Member" }
    if (cascade.pointsToAward > 0) {
      onAwardPoints(
        recipientId,
        recipientName,
        cascade.celebrationHeadline.ifBlank { "Goal & Project Milestone" },
        cascade.pointsToAward
      )
    }
    if (cascade.celebrationHeadline.isNotBlank()) {
      _workflowCelebration.value = com.example.familyos.model.WorkflowCelebrationBanner(
        headline = cascade.celebrationHeadline,
        subtitle = cascade.celebrationSubtitle,
        awardedPoints = cascade.pointsToAward,
        recipientMemberName = recipientName,
        unlockedTaskTitles = cascade.unlockedTaskTitles,
        autoCompletedTaskTitles = cascade.autoCompletedTaskTitles,
        autoCompletedProjectTitle = cascade.autoCompletedProjectTitle,
        autoCompletedGoalTitle = cascade.autoCompletedGoalTitle
      )
      onStatusBanner(cascade.celebrationHeadline)
    }
  }

  fun onLinkedChecklistCompleted(completedChecklist: HouseholdChecklist) {
    scope.launch {
      evaluateAndPersistCascade(
        completedChecklistId = completedChecklist.id,
        overrideChecklist = completedChecklist
      )
      onNotifySync()
    }
  }

  fun saveGoal(goal: HouseholdGoal) {
    val cleanTitle = goal.title.trim()
    if (cleanTitle.isBlank()) return
    val member = actorMember()
    val uid = actorUid()
    val isNew = householdGoals.value.none { it.id == goal.id }
    val normalized = goal.copy(
      title = cleanTitle,
      ownerMemberId = goal.ownerMemberId.ifBlank { member?.id.orEmpty() },
      ownerMemberName = goal.ownerMemberName.ifBlank { member?.name.orEmpty() },
      ownerUid = goal.ownerUid.ifBlank { uid },
      updatedAtMillis = System.currentTimeMillis()
    )
    scope.launch {
      repository.saveHouseholdGoal(normalized)
      // Cascade privacy downward if Goal is private
      if (normalized.privateItem) {
        val (updatedProjects, updatedTasks) = GoalProjectEngine.cascadeGoalPrivacy(
          goal = normalized,
          projects = goalProjects.value,
          tasks = projectTasks.value
        )
        updatedProjects.forEach { repository.saveGoalProject(it) }
        updatedTasks.forEach { repository.saveProjectTask(it) }
      }
      if (!normalized.privateItem) {
        onLogActivity(
          ActivityCategory.GOALS,
          if (isNew) ActivityAction.ADDED else ActivityAction.UPDATED,
          "${if (isNew) "Created" else "Updated"} goal \"${normalized.title}\"",
          "familyos://goals"
        )
      }
      onNotifySync()
      onStatusBanner(if (isNew) "Goal \"${normalized.title}\" created — painting cover artwork..." else "Goal saved.")
      if (isNew) {
        generateGoalCoverArtwork(normalized, forceRegenerate = false)
      }
    }
  }

  fun deleteGoal(goalId: String) {
    val target = householdGoals.value.firstOrNull { it.id == goalId } ?: return
    scope.launch {
      // Detach child projects cleanly (keep them as standalone rather than silently destroying work)
      goalProjects.value.filter { it.goalId == goalId }.forEach { proj ->
        repository.saveGoalProject(proj.copy(goalId = "", updatedAtMillis = System.currentTimeMillis()))
      }
      repository.deleteHouseholdGoal(goalId)
      val coverKey = GoalProjectCoverMediaPipeline.targetKeyForGoal(goalId)
      activeCoverJobs[coverKey]?.cancel()
      GoalProjectCoverMediaPipeline.removeCover(application, coverKey)
      _coverStates.update { it - coverKey }
      if (!target.privateItem) {
        onLogActivity(ActivityCategory.GOALS, ActivityAction.DELETED, "Deleted goal \"${target.title}\"", "familyos://goals")
      }
      onNotifySync()
      onStatusBanner("Goal removed.")
    }
  }

  fun toggleGoalPin(goalId: String) {
    val target = householdGoals.value.firstOrNull { it.id == goalId } ?: return
    saveGoal(target.copy(pinned = !target.pinned))
  }

  fun toggleGoalMilestone(goalId: String, milestoneId: String) {
    val goal = householdGoals.value.firstOrNull { it.id == goalId } ?: return
    val now = System.currentTimeMillis()
    val updatedMilestones = goal.milestones.map { ms ->
      if (ms.id == milestoneId) {
        val next = !ms.completed
        ms.copy(completed = next, completedAtMillis = if (next) now else 0L)
      } else ms
    }
    val toggledTitle = goal.milestones.firstOrNull { it.id == milestoneId }?.title.orEmpty()
    val nowDone = updatedMilestones.firstOrNull { it.id == milestoneId }?.completed == true
    val updated = goal.copy(milestones = updatedMilestones, updatedAtMillis = now)
    val nextGoals = householdGoals.value.map { if (it.id == goalId) updated else it }
    scope.launch {
      repository.saveHouseholdGoal(updated)
      if (nowDone) {
        evaluateAndPersistCascade(
          completedMilestoneGoalId = goalId,
          completedMilestoneTitle = toggledTitle,
          overrideGoals = nextGoals
        )
      }
      if (!updated.privateItem && nowDone && toggledTitle.isNotBlank()) {
        onLogActivity(ActivityCategory.GOALS, ActivityAction.COMPLETED, "Reached milestone \"$toggledTitle\" on ${updated.title}", "familyos://goals")
      }
      onNotifySync()
    }
  }

  fun addGoalMilestone(goalId: String, title: String, targetDateEpochDay: Long? = null) {
    val clean = title.trim()
    if (clean.isBlank()) return
    val goal = householdGoals.value.firstOrNull { it.id == goalId } ?: return
    val ms = GoalMilestone(title = clean, targetDateEpochDay = targetDateEpochDay)
    saveGoal(goal.copy(milestones = goal.milestones + ms))
  }

  fun saveProject(project: GoalProject) {
    val cleanTitle = project.title.trim()
    if (cleanTitle.isBlank()) return
    val member = actorMember()
    val uid = actorUid()
    val parentGoal = householdGoals.value.firstOrNull { it.id == project.goalId }
    val enforcePrivate = project.privateItem || parentGoal?.privateItem == true
    val isNew = goalProjects.value.none { it.id == project.id }
    val normalized = project.copy(
      title = cleanTitle,
      leadMemberId = project.leadMemberId.ifBlank { member?.id.orEmpty() },
      leadMemberName = project.leadMemberName.ifBlank { member?.name.orEmpty() },
      ownerUid = project.ownerUid.ifBlank { parentGoal?.ownerUid?.ifBlank { uid } ?: uid },
      privateItem = enforcePrivate,
      updatedAtMillis = System.currentTimeMillis()
    )
    scope.launch {
      repository.saveGoalProject(normalized)
      if (enforcePrivate) {
        projectTasks.value.filter { it.projectId == normalized.id && !it.privateItem }.forEach { t ->
          repository.saveProjectTask(t.copy(privateItem = true, ownerUid = normalized.ownerUid))
        }
      }
      if (!normalized.privateItem) {
        onLogActivity(
          ActivityCategory.GOALS,
          if (isNew) ActivityAction.ADDED else ActivityAction.UPDATED,
          "${if (isNew) "Started" else "Updated"} project \"${normalized.title}\"",
          "familyos://goals"
        )
      }
      onNotifySync()
      onStatusBanner(if (isNew) "Project \"${normalized.title}\" created — painting cover artwork..." else "Project saved.")
      if (isNew) {
        generateProjectCoverArtwork(normalized, forceRegenerate = false)
      }
    }
  }

  fun deleteProject(projectId: String) {
    val target = goalProjects.value.firstOrNull { it.id == projectId } ?: return
    scope.launch {
      repository.deleteGoalProject(projectId)
      val coverKey = GoalProjectCoverMediaPipeline.targetKeyForProject(projectId)
      activeCoverJobs[coverKey]?.cancel()
      GoalProjectCoverMediaPipeline.removeCover(application, coverKey)
      _coverStates.update { it - coverKey }
      if (!target.privateItem) {
        onLogActivity(ActivityCategory.GOALS, ActivityAction.DELETED, "Removed project \"${target.title}\"", "familyos://goals")
      }
      onNotifySync()
      onStatusBanner("Project deleted.")
    }
  }

  fun addProjectExpense(projectId: String, expense: ProjectExpenseEntry) {
    val proj = goalProjects.value.firstOrNull { it.id == projectId } ?: return
    val cleanTitle = expense.title.trim()
    if (cleanTitle.isBlank() || expense.amount <= 0.0) return
    val normalized = expense.copy(
      title = cleanTitle,
      dateEpochDay = expense.dateEpochDay.takeIf { it > 0L } ?: LocalDate.now().toEpochDay(),
      paidByMemberName = expense.paidByMemberName.ifBlank { actorMember()?.name.orEmpty() }
    )
    saveProject(proj.copy(expenses = proj.expenses + normalized))
  }

  fun deleteProjectExpense(projectId: String, expenseId: String) {
    val proj = goalProjects.value.firstOrNull { it.id == projectId } ?: return
    saveProject(proj.copy(expenses = proj.expenses.filterNot { it.id == expenseId }))
  }

  fun saveTask(task: ProjectTask): Boolean {
    val cleanTitle = task.title.trim()
    if (cleanTitle.isBlank()) return false
    val allTasks = projectTasks.value
    // Enforce acyclic dependency validation
    val validDeps = task.dependsOnTaskIds.filter { depId ->
      depId != task.id && !GoalProjectEngine.wouldCreateDependencyCycle(task.id, depId, allTasks)
    }.distinct()
    val parentProj = goalProjects.value.firstOrNull { it.id == task.projectId }
    val uid = actorUid()
    val enforcePrivate = task.privateItem || parentProj?.privateItem == true
    val now = System.currentTimeMillis()
    val normalized = task.copy(
      title = cleanTitle,
      goalId = task.goalId.ifBlank { parentProj?.goalId.orEmpty() },
      dependsOnTaskIds = validDeps,
      ownerUid = task.ownerUid.ifBlank { parentProj?.ownerUid?.ifBlank { uid } ?: uid },
      privateItem = enforcePrivate,
      completedAtMillis = if (task.isDone) task.completedAtMillis.takeIf { it > 0L } ?: now else 0L,
      updatedAtMillis = now
    )
    scope.launch {
      repository.saveProjectTask(normalized)
      onNotifySync()
    }
    return true
  }

  fun quickAddTask(projectId: String, title: String, priority: TaskPriority = TaskPriority.MEDIUM) {
    val clean = title.trim()
    if (clean.isBlank()) return
    val proj = goalProjects.value.firstOrNull { it.id == projectId } ?: return
    val member = actorMember()
    val nextOrder = (projectTasks.value.filter { it.projectId == projectId }.maxOfOrNull { it.sortOrder } ?: -1) + 1
    saveTask(
      ProjectTask(
        projectId = projectId,
        goalId = proj.goalId,
        title = clean,
        status = TaskStatus.TODO,
        priority = priority,
        assignedMemberId = member?.id.orEmpty(),
        assignedMemberName = member?.name.orEmpty(),
        sortOrder = nextOrder,
        ownerUid = proj.ownerUid.ifBlank { actorUid() },
        privateItem = proj.privateItem
      )
    )
  }

  fun deleteTask(taskId: String) {
    scope.launch {
      // Remove any dangling dependency references to this deleted task
      projectTasks.value.filter { taskId in it.dependsOnTaskIds }.forEach { dependent ->
        repository.saveProjectTask(
          dependent.copy(
            dependsOnTaskIds = dependent.dependsOnTaskIds.filterNot { it == taskId },
            updatedAtMillis = System.currentTimeMillis()
          )
        )
      }
      repository.deleteProjectTask(taskId)
      onNotifySync()
    }
  }

  fun moveTaskStatus(taskId: String, targetStatus: TaskStatus, ignoreBlockers: Boolean = false) {
    val task = projectTasks.value.firstOrNull { it.id == taskId } ?: return
    if (targetStatus == TaskStatus.DONE && !ignoreBlockers) {
      val blockers = GoalProjectEngine.incompleteBlockingDependencies(task, projectTasks.value)
      if (blockers.isNotEmpty()) {
        val blockerTitle = projectTasks.value.firstOrNull { it.id == blockers.first() }?.title ?: "another task"
        onStatusBanner("Blocked by \"$blockerTitle\" — complete it first or open task to clear dependency.")
        return
      }
    }
    val now = System.currentTimeMillis()
    val updated = task.copy(
      status = targetStatus,
      completedAtMillis = if (targetStatus == TaskStatus.DONE) now else 0L,
      updatedAtMillis = now
    )
    val nextTasks = projectTasks.value.map { if (it.id == taskId) updated else it }
    scope.launch {
      repository.saveProjectTask(updated)
      if (targetStatus == TaskStatus.DONE) {
        evaluateAndPersistCascade(
          completedTaskId = taskId,
          overrideTasks = nextTasks
        )
      }
      if (!updated.privateItem && targetStatus == TaskStatus.DONE) {
        onLogActivity(ActivityCategory.GOALS, ActivityAction.COMPLETED, "Completed task \"${updated.title}\"", "familyos://goals")
      }
      onNotifySync()
    }
  }

  fun toggleTaskDone(taskId: String) {
    val task = projectTasks.value.firstOrNull { it.id == taskId } ?: return
    moveTaskStatus(taskId, if (task.isDone) TaskStatus.TODO else TaskStatus.DONE)
  }

  fun toggleTaskSubItem(taskId: String, subItemId: String) {
    val task = projectTasks.value.firstOrNull { it.id == taskId } ?: return
    val updatedSubs = task.subTasks.map { sub ->
      if (sub.id == subItemId) sub.copy(completed = !sub.completed) else sub
    }
    val allSubsNowComplete = updatedSubs.isNotEmpty() && updatedSubs.all { it.completed }
    val nextTask = task.copy(subTasks = updatedSubs)
    saveTask(nextTask)
    if (allSubsNowComplete && !task.isDone && task.linkedChecklistIds.isEmpty()) {
      moveTaskStatus(taskId, TaskStatus.DONE)
    }
  }

  // =========================================================================
  // CHECKLIST SYSTEM DEEP INTEGRATION
  // =========================================================================

  fun toggleChecklistAttachment(
    targetType: ChecklistLinkTargetType,
    targetId: String,
    checklistId: String
  ) {
    when (targetType) {
      ChecklistLinkTargetType.GOAL -> {
        val goal = householdGoals.value.firstOrNull { it.id == targetId } ?: return
        val nextIds = if (checklistId in goal.linkedChecklistIds) {
          goal.linkedChecklistIds - checklistId
        } else {
          (goal.linkedChecklistIds + checklistId).distinct()
        }
        saveGoal(goal.copy(linkedChecklistIds = nextIds))
      }
      ChecklistLinkTargetType.PROJECT -> {
        val proj = goalProjects.value.firstOrNull { it.id == targetId } ?: return
        val nextIds = if (checklistId in proj.linkedChecklistIds) {
          proj.linkedChecklistIds - checklistId
        } else {
          (proj.linkedChecklistIds + checklistId).distinct()
        }
        saveProject(proj.copy(linkedChecklistIds = nextIds))
      }
      ChecklistLinkTargetType.TASK -> {
        val task = projectTasks.value.firstOrNull { it.id == targetId } ?: return
        val nextIds = if (checklistId in task.linkedChecklistIds) {
          task.linkedChecklistIds - checklistId
        } else {
          (task.linkedChecklistIds + checklistId).distinct()
        }
        saveTask(task.copy(linkedChecklistIds = nextIds))
      }
    }
  }

  fun createAndAttachChecklist(
    targetType: ChecklistLinkTargetType,
    targetId: String,
    title: String,
    recurrence: ChecklistRecurrence,
    itemTitles: List<String>,
    privateItem: Boolean
  ) {
    val cleanTitle = title.trim()
    if (cleanTitle.isBlank()) return
    val member = actorMember()
    val uid = actorUid()
    val secId = "sec_goal_chk"
    val items = itemTitles.map { it.trim() }.filter { it.isNotBlank() }.mapIndexed { idx, label ->
      ChecklistItem(sectionId = secId, title = label, sortOrder = idx)
    }
    val newChecklist = HouseholdChecklist(
      id = "chk_${UUID.randomUUID().toString().take(10)}",
      title = cleanTitle,
      description = "Connected to ${targetType.label}",
      category = if (recurrence != ChecklistRecurrence.ONE_TIME) ChecklistCategory.ROUTINE else ChecklistCategory.PERSONAL_GOAL,
      linkedSpace = ChecklistLinkedSpace.GOALS_PROJECTS,
      privateItem = privateItem,
      ownerMemberId = member?.id.orEmpty(),
      ownerMemberName = member?.name.orEmpty(),
      ownerUid = uid,
      createdByMemberId = member?.id.orEmpty(),
      createdByName = member?.name.orEmpty(),
      recurrence = recurrence,
      gamificationEnabled = recurrence != ChecklistRecurrence.ONE_TIME,
      pointsReward = if (recurrence != ChecklistRecurrence.ONE_TIME) 20 else 15,
      sections = listOf(ChecklistSection(id = secId, title = cleanTitle)),
      items = items,
      updatedAtMillis = System.currentTimeMillis()
    )
    onSaveChecklist(newChecklist)
    toggleChecklistAttachment(targetType, targetId, newChecklist.id)
    onStatusBanner("Created and linked checklist \"$cleanTitle\".")
  }

  /**
   * One-tap converter: Converts any ProjectTask (with its subtasks) into a linked HouseholdChecklist.
   */
  fun convertTaskToChecklist(taskId: String): HouseholdChecklist? {
    val task = projectTasks.value.firstOrNull { it.id == taskId } ?: return null
    val proj = goalProjects.value.firstOrNull { it.id == task.projectId }
    val member = actorMember()
    val uid = actorUid()
    val (checklist, updatedTask) = GoalProjectEngine.convertTaskToChecklist(
      task = task,
      projectTitle = proj?.title.orEmpty(),
      ownerMemberId = member?.id.orEmpty(),
      ownerMemberName = member?.name.orEmpty(),
      ownerUid = uid
    )
    onSaveChecklist(checklist)
    saveTask(updatedTask)
    onStatusBanner("Converted task \"${task.title}\" into a linked Checklist!")
    return checklist
  }

  /**
   * One-tap converter: Imports items from a HouseholdChecklist into an existing GoalProject as ProjectTasks.
   */
  fun importChecklistIntoProjectTasks(checklist: HouseholdChecklist, projectId: String) {
    val project = goalProjects.value.firstOrNull { it.id == projectId } ?: return
    val existingTasks = projectTasks.value.filter { it.projectId == projectId }
    val (updatedProject, newTasks) = GoalProjectEngine.importChecklistIntoProjectTasks(
      checklist = checklist,
      project = project,
      existingProjectTasks = existingTasks
    )
    scope.launch {
      repository.saveGoalProject(updatedProject)
      newTasks.forEach { repository.saveProjectTask(it) }
      if (!updatedProject.privateItem) {
        onLogActivity(
          ActivityCategory.GOALS,
          ActivityAction.UPDATED,
          "Imported ${newTasks.size} tasks from checklist \"${checklist.title}\" into \"${project.title}\"",
          "familyos://goals"
        )
      }
      onNotifySync()
      onStatusBanner("Imported ${newTasks.size} tasks from \"${checklist.title}\" into \"${project.title}\"!")
    }
  }

  /**
   * One-tap converter: Promotes any HouseholdChecklist into a GoalProject + ProjectTasks.
   */
  fun promoteChecklistToProject(
    checklist: HouseholdChecklist,
    targetGoalId: String = "",
    targetGrowthGoalId: String = ""
  ): String {
    val member = actorMember()
    val uid = actorUid()
    val parentGoal = householdGoals.value.firstOrNull { it.id == targetGoalId }
    val enforcePrivate = checklist.privateItem || parentGoal?.privateItem == true
    val (project, tasks) = GoalProjectEngine.promoteChecklistToProject(
      checklist = checklist,
      goalId = targetGoalId,
      linkedGrowthGoalId = targetGrowthGoalId,
      leadMemberId = member?.id.orEmpty(),
      leadMemberName = member?.name.orEmpty(),
      ownerUid = uid,
      privateItem = enforcePrivate
    )
    scope.launch {
      repository.saveGoalProject(project)
      tasks.forEach { repository.saveProjectTask(it) }
      if (!project.privateItem) {
        onLogActivity(
          ActivityCategory.GOALS,
          ActivityAction.ADDED,
          "Promoted checklist \"${checklist.title}\" to project with ${tasks.size} tasks",
          "familyos://goals"
        )
      }
      onNotifySync()
      onStatusBanner("Promoted \"${checklist.title}\" to Project with ${tasks.size} tasks!")
      generateProjectCoverArtwork(project, forceRegenerate = false)
    }
    return project.id
  }

  /**
   * One-tap converter: Exports a GoalProject + its tasks into a linked HouseholdChecklist (or template).
   */
  fun exportProjectAsChecklist(projectId: String, asTemplate: Boolean = false): String? {
    val project = goalProjects.value.firstOrNull { it.id == projectId } ?: return null
    val projTasks = projectTasks.value.filter { it.projectId == projectId }
    val member = actorMember()
    val uid = actorUid()
    val checklist = GoalProjectEngine.exportProjectAsChecklist(
      project = project,
      projectTasks = projTasks,
      asTemplate = asTemplate,
      ownerMemberId = member?.id.orEmpty(),
      ownerMemberName = member?.name.orEmpty(),
      ownerUid = uid
    )
    onSaveChecklist(checklist)
    if (!asTemplate) {
      saveProject(project.copy(linkedChecklistIds = (project.linkedChecklistIds + checklist.id).distinct()))
    }
    onStatusBanner(
      if (asTemplate) "Saved \"${project.title}\" as a reusable Checklist Template!"
      else "Exported \"${project.title}\" to Checklists Hub and linked it!"
    )
    return checklist.id
  }

  fun launchGoalBlueprint(blueprint: GoalProjectEngine.GoalBlueprintTemplate, privateItem: Boolean = false) {
    val member = actorMember()
    val uid = actorUid()
    val today = LocalDate.now().toEpochDay()
    val now = System.currentTimeMillis()
    val goalId = "goal_${UUID.randomUUID().toString().take(10)}"
    val projectId = "proj_${UUID.randomUUID().toString().take(10)}"
    val habitSecId = "sec_habit_${blueprint.id}"

    val habitChecklist = HouseholdChecklist(
      id = "chk_${UUID.randomUUID().toString().take(10)}",
      title = blueprint.habitChecklistTitle,
      description = "Habit checklist for goal \"${blueprint.title}\"",
      category = ChecklistCategory.ROUTINE,
      linkedSpace = ChecklistLinkedSpace.GOALS_PROJECTS,
      privateItem = privateItem,
      ownerMemberId = member?.id.orEmpty(),
      ownerMemberName = member?.name.orEmpty(),
      ownerUid = uid,
      createdByMemberId = member?.id.orEmpty(),
      createdByName = member?.name.orEmpty(),
      recurrence = ChecklistRecurrence.WEEKLY,
      gamificationEnabled = true,
      pointsReward = 20,
      sections = listOf(ChecklistSection(id = habitSecId, title = "Habit Steps")),
      items = blueprint.habitItems.mapIndexed { idx, label ->
        ChecklistItem(sectionId = habitSecId, title = label, sortOrder = idx)
      },
      updatedAtMillis = now
    )

    val goal = HouseholdGoal(
      id = goalId,
      title = blueprint.title,
      description = blueprint.subtitle,
      category = blueprint.category,
      status = GoalStatus.ACTIVE,
      targetDateEpochDay = today + 60L,
      ownerMemberId = member?.id.orEmpty(),
      ownerMemberName = member?.name.orEmpty(),
      ownerUid = uid,
      privateItem = privateItem,
      milestones = blueprint.milestones.mapIndexed { idx, label ->
        GoalMilestone(title = label, targetDateEpochDay = today + ((idx + 1) * 20L))
      },
      linkedChecklistIds = listOf(habitChecklist.id),
      updatedAtMillis = now
    )

    val project = GoalProject(
      id = projectId,
      goalId = goalId,
      title = blueprint.projectTitle,
      description = blueprint.subtitle,
      status = ProjectStatus.ACTIVE,
      priority = TaskPriority.HIGH,
      startDateEpochDay = today,
      targetDateEpochDay = today + 55L,
      leadMemberId = member?.id.orEmpty(),
      leadMemberName = member?.name.orEmpty(),
      ownerUid = uid,
      privateItem = privateItem,
      budgetAllocated = blueprint.suggestedBudget,
      updatedAtMillis = now
    )

    val tasks = blueprint.tasks.mapIndexed { idx, (label, priority) ->
      ProjectTask(
        projectId = projectId,
        goalId = goalId,
        title = label,
        status = TaskStatus.TODO,
        priority = priority,
        assignedMemberId = member?.id.orEmpty(),
        assignedMemberName = member?.name.orEmpty(),
        dueDateEpochDay = today + ((idx + 1) * 10L),
        sortOrder = idx,
        ownerUid = uid,
        privateItem = privateItem,
        updatedAtMillis = now
      )
    }

    onSaveChecklist(habitChecklist)
    scope.launch {
      repository.saveHouseholdGoal(goal)
      repository.saveGoalProject(project)
      tasks.forEach { repository.saveProjectTask(it) }
      if (!privateItem) {
        onLogActivity(ActivityCategory.GOALS, ActivityAction.ADDED, "Launched goal blueprint \"${goal.title}\"", "familyos://goals")
      }
      onNotifySync()
      onStatusBanner("Launched \"${goal.title}\" with project, tasks & habit checklist!")
      generateGoalCoverArtwork(goal, forceRegenerate = false)
      generateProjectCoverArtwork(project, forceRegenerate = false)
    }
  }

  // =========================================================================
  // GEMINI AI GOAL & PROJECT PLANNER
  // =========================================================================

  fun generateGoalPlanWithAi(
    prompt: String,
    targetBudget: Double?,
    targetDateEpochDay: Long?,
    privateItem: Boolean
  ) {
    val member = actorMember()
    val uid = actorUid()
    val names = familyMembersProvider().map { it.name }.filter { it.isNotBlank() }
    scope.launch {
      _aiState.value = GoalAiUiState.Loading("Architecting goal, projects, tasks & checklists with Gemini...")
      try {
        val result = AiGoalPlannerEngine.generateGoalPlan(
          userPrompt = prompt,
          targetBudget = targetBudget,
          targetDateEpochDay = targetDateEpochDay,
          currencySymbol = currencySymbolProvider(),
          householdMemberNames = names,
          ownerMemberId = member?.id.orEmpty(),
          ownerMemberName = member?.name.orEmpty(),
          ownerUid = uid,
          privateItem = privateItem
        )
        result.fold(
          onSuccess = { draft -> _aiState.value = GoalAiUiState.DraftReady(draft) },
          onFailure = { err -> _aiState.value = GoalAiUiState.Error(err.message ?: "AI goal planner failed.") }
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _aiState.value = GoalAiUiState.Error(e.localizedMessage ?: "AI goal planner failed.")
      }
    }
  }

  fun acceptAiGoalPlanDraft(draft: GoalAiPlanDraft, includeChecklists: Boolean = true) {
    val goalToSave = if (includeChecklists) draft.goal else draft.goal.copy(linkedChecklistIds = emptyList())
    val projectsToSave = if (includeChecklists) draft.projects else draft.projects.map { it.copy(linkedChecklistIds = emptyList()) }
    if (includeChecklists) {
      draft.suggestedChecklists.forEach { onSaveChecklist(it) }
    }
    scope.launch {
      repository.saveHouseholdGoal(goalToSave)
      projectsToSave.forEach { repository.saveGoalProject(it) }
      draft.tasks.forEach { repository.saveProjectTask(it) }
      if (!goalToSave.privateItem) {
        onLogActivity(
          ActivityCategory.GOALS,
          ActivityAction.ADDED,
          "Created AI Goal Plan \"${goalToSave.title}\" (${projectsToSave.size} projects, ${draft.tasks.size} tasks)",
          "familyos://goals"
        )
      }
      onNotifySync()
      _aiState.value = GoalAiUiState.Idle
      onStatusBanner("Saved \"${goalToSave.title}\" with ${projectsToSave.size} projects — painting cover artwork!")
      generateGoalCoverArtwork(goalToSave, forceRegenerate = false)
      projectsToSave.firstOrNull()?.let { primaryProject ->
        generateProjectCoverArtwork(primaryProject, forceRegenerate = false)
      }
    }
  }

  fun resetAiState() {
    _aiState.value = GoalAiUiState.Idle
  }
}
