package com.example.familyos.domain

import com.example.familyos.model.ChecklistCategory
import com.example.familyos.model.ChecklistItem
import com.example.familyos.model.ChecklistLinkReference
import com.example.familyos.model.ChecklistLinkTargetType
import com.example.familyos.model.ChecklistLinkedSpace
import com.example.familyos.model.ChecklistRecurrence
import com.example.familyos.model.ChecklistSection
import com.example.familyos.model.ChecklistSubItem
import com.example.familyos.model.GoalCategory
import com.example.familyos.model.GoalMilestone
import com.example.familyos.model.GoalProject
import com.example.familyos.model.GoalRollupMetrics
import com.example.familyos.model.GoalStatus
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdGoal
import com.example.familyos.model.PersonalGrowthGoal
import com.example.familyos.model.ProjectRollupMetrics
import com.example.familyos.model.ProjectStatus
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.TaskPriority
import com.example.familyos.model.TaskRollupMetrics
import com.example.familyos.model.TaskStatus
import com.example.familyos.model.TaskSubItem
import com.example.familyos.model.UnifiedSpaceChecklistCard
import com.example.familyos.model.UnifiedSpaceChecklistSource
import com.example.familyos.model.UnifiedSpaceChecklistStep
import java.time.LocalDate
import java.util.UUID

/**
 * Pure domain engine powering bottom-up progress rollup (Checklist -> Task -> Project -> Goal),
 * acyclic task dependency validation, project/goal budget aggregation, live Checklists Hub
 * All-Spaces federation, privacy cascading, and one-tap Checklist <-> Project conversion.
 */
object GoalProjectEngine {

  /**
   * Returns true if making [taskId] depend on [candidateDependencyId] would introduce a cycle
   * in the task dependency graph (including self-dependency).
   */
  fun wouldCreateDependencyCycle(
    taskId: String,
    candidateDependencyId: String,
    allTasks: List<ProjectTask>
  ): Boolean {
    if (taskId.isBlank() || candidateDependencyId.isBlank()) return false
    if (taskId == candidateDependencyId) return true
    val byId = allTasks.associateBy { it.id }
    val visited = mutableSetOf<String>()
    val queue = ArrayDeque<String>()
    queue.add(candidateDependencyId)
    while (queue.isNotEmpty()) {
      val current = queue.removeFirst()
      if (current == taskId) return true
      if (!visited.add(current)) continue
      val nextDeps = byId[current]?.dependsOnTaskIds.orEmpty()
      nextDeps.forEach { dep ->
        if (dep !in visited) queue.add(dep)
      }
    }
    return false
  }

  /**
   * Returns IDs of dependencies for [task] that are not yet [TaskStatus.DONE].
   */
  fun incompleteBlockingDependencies(
    task: ProjectTask,
    allTasks: List<ProjectTask>
  ): List<String> {
    if (task.dependsOnTaskIds.isEmpty()) return emptyList()
    val byId = allTasks.associateBy { it.id }
    return task.dependsOnTaskIds.filter { depId ->
      val dep = byId[depId]
      dep != null && !dep.isDone
    }
  }

  /**
   * Computes rolled-up progress for a single [ProjectTask] combining its own status,
   * subtasks, and any attached [HouseholdChecklist]s.
   */
  fun computeTaskRollup(
    task: ProjectTask,
    allTasks: List<ProjectTask>,
    checklistsById: Map<String, HouseholdChecklist>
  ): TaskRollupMetrics {
    val linkedLists = task.linkedChecklistIds.mapNotNull { checklistsById[it] }
    val checklistDone = linkedLists.sumOf { it.completedItemCount }
    val checklistTotal = linkedLists.sumOf { it.totalItemCount }
    val blockers = incompleteBlockingDependencies(task, allTasks)

    val progress = when {
      task.isDone -> 1f
      else -> {
        val parts = mutableListOf<Float>()
        if (task.subTasks.isNotEmpty()) {
          parts += task.completedSubTasksCount.toFloat() / task.subTasks.size.toFloat()
        }
        if (checklistTotal > 0) {
          parts += checklistDone.toFloat() / checklistTotal.toFloat()
        }
        when {
          parts.isNotEmpty() -> (parts.sum() / parts.size.toFloat()).coerceIn(0f, 0.99f)
          task.status == TaskStatus.IN_PROGRESS -> 0.4f
          else -> 0f
        }
      }
    }

    return TaskRollupMetrics(
      taskId = task.id,
      progressFraction = progress,
      completionPercent = (progress * 100f).toInt().coerceIn(0, 100),
      attachedChecklistCount = linkedLists.size,
      attachedChecklistDoneItems = checklistDone,
      attachedChecklistTotalItems = checklistTotal,
      incompleteBlockingDependencyIds = blockers
    )
  }

  /**
   * Computes rolled-up progress and budget utilization for a [GoalProject] combining
   * all its tasks (including task-level checklists/subtasks) plus project-attached checklists.
   */
  fun computeProjectRollup(
    project: GoalProject,
    allTasks: List<ProjectTask>,
    checklistsById: Map<String, HouseholdChecklist>
  ): ProjectRollupMetrics {
    val projectTasks = allTasks.filter { it.projectId == project.id }
    val taskRollups = projectTasks.map { computeTaskRollup(it, allTasks, checklistsById) }
    val linkedLists = project.linkedChecklistIds.mapNotNull { checklistsById[it] }

    val progressComponents = mutableListOf<Float>()
    taskRollups.forEach { progressComponents += it.progressFraction }
    linkedLists.forEach { list ->
      if (list.totalItemCount > 0) {
        progressComponents += list.progressFraction
      }
    }

    val progress = when {
      project.status == ProjectStatus.COMPLETED -> 1f
      progressComponents.isNotEmpty() -> (progressComponents.sum() / progressComponents.size.toFloat()).coerceIn(0f, 1f)
      else -> 0f
    }

    val doneCount = projectTasks.count { it.isDone }
    val blockedCount = projectTasks.count { task ->
      task.status == TaskStatus.BLOCKED ||
        incompleteBlockingDependencies(task, allTasks).isNotEmpty()
    }

    return ProjectRollupMetrics(
      projectId = project.id,
      progressFraction = progress,
      completionPercent = (progress * 100f).toInt().coerceIn(0, 100),
      doneTasksCount = doneCount,
      totalTasksCount = projectTasks.size,
      blockedTasksCount = blockedCount,
      linkedChecklistCount = linkedLists.size,
      budgetAllocated = project.budgetAllocated,
      totalSpent = project.totalSpent,
      isOverBudget = project.isOverBudget
    )
  }

  /**
   * Computes rolled-up progress, habit consistency streaks, and total budget for a [HouseholdGoal]
   * across its milestones, child projects, and attached habit/action checklists.
   */
  fun computeGoalRollup(
    goal: HouseholdGoal,
    allProjects: List<GoalProject>,
    allTasks: List<ProjectTask>,
    checklistsById: Map<String, HouseholdChecklist>
  ): GoalRollupMetrics {
    val childProjects = allProjects.filter { it.goalId == goal.id }
    val projectRollups = childProjects.map { computeProjectRollup(it, allTasks, checklistsById) }
    val linkedLists = goal.linkedChecklistIds.mapNotNull { checklistsById[it] }
    val habitLists = linkedLists.filter { it.recurrence != ChecklistRecurrence.ONE_TIME }

    val components = mutableListOf<Float>()
    if (goal.milestones.isNotEmpty()) {
      components += goal.milestones.count { it.completed }.toFloat() / goal.milestones.size.toFloat()
    }
    projectRollups.forEach { components += it.progressFraction }
    linkedLists.forEach { list ->
      if (list.totalItemCount > 0) {
        components += list.progressFraction
      }
    }

    val progress = when {
      goal.status == GoalStatus.COMPLETED -> 1f
      components.isNotEmpty() -> (components.sum() / components.size.toFloat()).coerceIn(0f, 1f)
      else -> 0f
    }

    val totalTasks = projectRollups.sumOf { it.totalTasksCount }
    val doneTasks = projectRollups.sumOf { it.doneTasksCount }

    return GoalRollupMetrics(
      goalId = goal.id,
      progressFraction = progress,
      completionPercent = (progress * 100f).toInt().coerceIn(0, 100),
      completedMilestonesCount = goal.milestones.count { it.completed },
      totalMilestonesCount = goal.milestones.size,
      projectCount = childProjects.size,
      completedProjectCount = childProjects.count { it.status == ProjectStatus.COMPLETED },
      openTasksCount = (totalTasks - doneTasks).coerceAtLeast(0),
      totalTasksCount = totalTasks,
      linkedChecklistCount = linkedLists.size,
      linkedHabitChecklistsCount = habitLists.size,
      bestHabitStreak = habitLists.maxOfOrNull { it.streakCount } ?: 0,
      totalBudgetAllocated = childProjects.sumOf { it.budgetAllocated },
      totalBudgetSpent = childProjects.sumOf { it.totalSpent }
    )
  }

  /**
   * Computes rollup for a unified [PersonalGrowthGoal] including any attached [GoalProject]s.
   */
  fun computeGrowthGoalRollup(
    growthGoal: PersonalGrowthGoal,
    allProjects: List<GoalProject>,
    allTasks: List<ProjectTask>,
    checklistsById: Map<String, HouseholdChecklist>
  ): GoalRollupMetrics {
    val linkedProjects = allProjects.filter { it.linkedGrowthGoalId == growthGoal.id }
    val projectRollups = linkedProjects.map { computeProjectRollup(it, allTasks, checklistsById) }

    val components = mutableListOf<Float>()
    components += growthGoal.milestoneProgressFraction
    projectRollups.forEach { components += it.progressFraction }
    val progress = if (components.isEmpty()) 0f else (components.sum() / components.size.toFloat()).coerceIn(0f, 1f)
    val totalTasks = projectRollups.sumOf { it.totalTasksCount }
    val doneTasks = projectRollups.sumOf { it.doneTasksCount }

    return GoalRollupMetrics(
      goalId = growthGoal.id,
      progressFraction = progress,
      completionPercent = (progress * 100f).toInt().coerceIn(0, 100),
      completedMilestonesCount = growthGoal.completedMilestonesCount,
      totalMilestonesCount = growthGoal.milestones.size,
      projectCount = linkedProjects.size,
      completedProjectCount = linkedProjects.count { it.status == ProjectStatus.COMPLETED },
      openTasksCount = (totalTasks - doneTasks).coerceAtLeast(0),
      totalTasksCount = totalTasks,
      linkedChecklistCount = 0,
      linkedHabitChecklistsCount = 0,
      bestHabitStreak = growthGoal.streakDays,
      totalBudgetAllocated = linkedProjects.sumOf { it.budgetAllocated },
      totalBudgetSpent = linkedProjects.sumOf { it.totalSpent }
    )
  }

  /**
   * Resolves reverse links from a [HouseholdChecklist] back to all Goals, Projects, and Tasks
   * that reference it, enabling live "Linked to: ..." chips in Checklists Hub.
   */
  fun buildChecklistLinkReferences(
    checklistId: String,
    goals: List<HouseholdGoal>,
    projects: List<GoalProject>,
    tasks: List<ProjectTask>
  ): List<ChecklistLinkReference> = buildList {
    goals.filter { checklistId in it.linkedChecklistIds }.forEach { g ->
      add(ChecklistLinkReference(checklistId, ChecklistLinkTargetType.GOAL, g.id, g.title))
    }
    projects.filter { checklistId in it.linkedChecklistIds }.forEach { p ->
      add(ChecklistLinkReference(checklistId, ChecklistLinkTargetType.PROJECT, p.id, p.title))
    }
    tasks.filter { checklistId in it.linkedChecklistIds }.forEach { t ->
      add(ChecklistLinkReference(checklistId, ChecklistLinkTargetType.TASK, t.id, t.title))
    }
  }

  /**
   * Builds live [UnifiedSpaceChecklistCard] entries for the Checklists Hub "All Spaces" tab
   * so active Project tasks and Goal milestones can be checked off bidirectionally from Checklists Hub.
   */
  fun buildUnifiedSpaceChecklistCards(
    goals: List<HouseholdGoal>,
    projects: List<GoalProject>,
    tasks: List<ProjectTask>,
    currentUid: String?,
    currentMemberId: String?
  ): List<UnifiedSpaceChecklistCard> {
    val visibleGoals = goals.filter { !it.archived && it.isVisibleTo(currentUid, currentMemberId) }
    val goalsById = visibleGoals.associateBy { it.id }
    val visibleProjects = projects.filter {
      it.status != ProjectStatus.ARCHIVED && it.isVisibleTo(currentUid, currentMemberId)
    }
    val visibleTasks = tasks.filter { it.isVisibleTo(currentUid, currentMemberId) }

    val cards = mutableListOf<UnifiedSpaceChecklistCard>()

    visibleProjects.forEach { proj ->
      val projTasks = visibleTasks
        .filter { it.projectId == proj.id }
        .sortedWith(compareBy<ProjectTask> { it.isDone }.thenBy { it.priority.sortWeight }.thenBy { it.sortOrder })
      if (projTasks.isEmpty()) return@forEach
      val parentGoalTitle = goalsById[proj.goalId]?.title
      cards += UnifiedSpaceChecklistCard(
        id = "space_proj_${proj.id}",
        source = UnifiedSpaceChecklistSource.GOAL_PROJECT_TASKS,
        sourceEntityId = "PROJECT:${proj.id}",
        title = proj.title,
        subtitle = buildString {
          if (!parentGoalTitle.isNullOrBlank()) append("Goal: $parentGoalTitle • ")
          append("${projTasks.count { it.isDone }}/${projTasks.size} tasks")
        },
        spaceLabel = UnifiedSpaceChecklistSource.GOAL_PROJECT_TASKS.displayLabel,
        doneCount = projTasks.count { it.isDone },
        totalCount = projTasks.size,
        steps = projTasks.map { task ->
          UnifiedSpaceChecklistStep(
            id = "TASK:${task.id}",
            label = task.title,
            checked = task.isDone,
            subtitle = task.assignedMemberName.ifBlank { task.status.displayName },
            badge = task.priority.displayName
          )
        },
        assigneeName = proj.leadMemberName
      )
    }

    visibleGoals.filter { it.milestones.isNotEmpty() }.forEach { goal ->
      cards += UnifiedSpaceChecklistCard(
        id = "space_goal_ms_${goal.id}",
        source = UnifiedSpaceChecklistSource.GOAL_PROJECT_TASKS,
        sourceEntityId = "GOAL:${goal.id}",
        title = "${goal.title} — Milestones",
        subtitle = "${goal.category.shortLabel} • ${goal.milestones.count { it.completed }}/${goal.milestones.size} milestones",
        spaceLabel = UnifiedSpaceChecklistSource.GOAL_PROJECT_TASKS.displayLabel,
        doneCount = goal.milestones.count { it.completed },
        totalCount = goal.milestones.size,
        steps = goal.milestones.map { ms ->
          UnifiedSpaceChecklistStep(
            id = "MILESTONE:${ms.id}",
            label = ms.title,
            checked = ms.completed,
            subtitle = ms.targetDateEpochDay?.let { "Target ${LocalDate.ofEpochDay(it)}" } ?: "",
            badge = "Milestone"
          )
        },
        assigneeName = goal.ownerMemberName
      )
    }

    return cards
  }

  /**
   * One-tap converter: Promotes any [HouseholdChecklist] into a structured [GoalProject]
   * with [ProjectTask]s carrying over assignees, notes, sub-items, and keeping the checklist linked.
   */
  fun promoteChecklistToProject(
    checklist: HouseholdChecklist,
    goalId: String = "",
    linkedGrowthGoalId: String = "",
    leadMemberId: String = "",
    leadMemberName: String = "",
    ownerUid: String = "",
    privateItem: Boolean = checklist.privateItem
  ): Pair<GoalProject, List<ProjectTask>> {
    val now = System.currentTimeMillis()
    val projectId = "proj_${UUID.randomUUID().toString().take(10)}"
    val sectionsById = checklist.sections.associateBy { it.id }

    val project = GoalProject(
      id = projectId,
      goalId = goalId,
      linkedGrowthGoalId = linkedGrowthGoalId,
      title = checklist.title.ifBlank { "Project from Checklist" },
      description = checklist.description.ifBlank { "Promoted from checklist \"${checklist.title}\"" },
      status = if (checklist.isAllComplete) ProjectStatus.COMPLETED else ProjectStatus.ACTIVE,
      priority = TaskPriority.MEDIUM,
      startDateEpochDay = LocalDate.now().toEpochDay(),
      leadMemberId = leadMemberId.ifBlank { checklist.ownerMemberId },
      leadMemberName = leadMemberName.ifBlank { checklist.ownerMemberName },
      ownerUid = ownerUid.ifBlank { checklist.ownerUid },
      privateItem = privateItem,
      linkedChecklistIds = listOf(checklist.id),
      updatedAtMillis = now
    )

    val tasks = checklist.items.sortedBy { it.sortOrder }.mapIndexed { idx, item ->
      val secTitle = sectionsById[item.sectionId]?.title.orEmpty()
      val notesCombined = buildString {
        if (secTitle.isNotBlank() && secTitle != "Checklist Items") append("[$secTitle] ")
        if (item.notes.isNotBlank()) append(item.notes)
      }.trim()
      ProjectTask(
        id = "ptask_${UUID.randomUUID().toString().take(10)}",
        projectId = projectId,
        goalId = goalId,
        title = item.title,
        notes = notesCombined,
        status = if (item.checked) TaskStatus.DONE else TaskStatus.TODO,
        priority = TaskPriority.MEDIUM,
        assignedMemberId = item.assignedMemberId,
        assignedMemberName = item.assignedMemberName,
        subTasks = item.subItems.map { sub ->
          TaskSubItem(
            id = "tsub_${UUID.randomUUID().toString().take(8)}",
            title = sub.title,
            completed = sub.checked
          )
        },
        sortOrder = idx,
        ownerUid = project.ownerUid,
        privateItem = project.privateItem,
        completedAtMillis = if (item.checked) now else 0L,
        updatedAtMillis = now
      )
    }

    return project to tasks
  }

  /**
   * One-tap converter: Exports a [GoalProject] and its [ProjectTask]s into a reusable
   * [HouseholdChecklist] (active or template), preserving assignees, subtasks, and notes.
   */
  fun exportProjectAsChecklist(
    project: GoalProject,
    projectTasks: List<ProjectTask>,
    asTemplate: Boolean = false,
    ownerMemberId: String = "",
    ownerMemberName: String = "",
    ownerUid: String = ""
  ): HouseholdChecklist {
    val now = System.currentTimeMillis()
    val groupedByStatus = listOf(
      TaskStatus.TODO to "To Do",
      TaskStatus.IN_PROGRESS to "In Progress",
      TaskStatus.BLOCKED to "Blocked / Waiting",
      TaskStatus.DONE to "Completed"
    )
    val sections = mutableListOf<ChecklistSection>()
    val items = mutableListOf<ChecklistItem>()
    var sortIdx = 0

    groupedByStatus.forEach { (status, label) ->
      val matching = projectTasks.filter { it.status == status }.sortedBy { it.sortOrder }
      if (matching.isEmpty()) return@forEach
      val secId = "sec_${status.name.lowercase()}"
      sections += ChecklistSection(id = secId, title = label)
      matching.forEach { task ->
        items += ChecklistItem(
          id = "chk_item_${UUID.randomUUID().toString().take(8)}",
          sectionId = secId,
          title = task.title,
          notes = task.notes,
          checked = !asTemplate && task.isDone,
          assignedMemberId = task.assignedMemberId,
          assignedMemberName = task.assignedMemberName,
          subItems = task.subTasks.map { sub ->
            ChecklistSubItem(
              id = "sub_${UUID.randomUUID().toString().take(8)}",
              title = sub.title,
              checked = !asTemplate && sub.completed
            )
          },
          sortOrder = sortIdx++
        )
      }
    }

    if (sections.isEmpty()) {
      sections += ChecklistSection(id = "sec_default", title = "Project Steps")
    }

    return HouseholdChecklist(
      id = "chk_${UUID.randomUUID().toString().take(10)}",
      title = if (asTemplate) "${project.title} (Template)" else "${project.title} Checklist",
      description = project.description.ifBlank { "Exported from project \"${project.title}\"" },
      category = ChecklistCategory.PERSONAL_GOAL,
      linkedSpace = ChecklistLinkedSpace.GOALS_PROJECTS,
      isTemplate = asTemplate,
      privateItem = project.privateItem,
      ownerMemberId = ownerMemberId.ifBlank { project.leadMemberId },
      ownerMemberName = ownerMemberName.ifBlank { project.leadMemberName },
      ownerUid = ownerUid.ifBlank { project.ownerUid },
      createdByMemberId = ownerMemberId.ifBlank { project.leadMemberId },
      createdByName = ownerMemberName.ifBlank { project.leadMemberName },
      recurrence = ChecklistRecurrence.ONE_TIME,
      sections = sections,
      items = items,
      updatedAtMillis = now
    )
  }

  /**
   * Cascades privacy flag & ownerUid when a Goal is toggled to Private so child projects/tasks
   * never leak private goal work into shared views.
   */
  fun cascadeGoalPrivacy(
    goal: HouseholdGoal,
    projects: List<GoalProject>,
    tasks: List<ProjectTask>
  ): Pair<List<GoalProject>, List<ProjectTask>> {
    if (!goal.privateItem) return emptyList<GoalProject>() to emptyList()
    val now = System.currentTimeMillis()
    val childProjects = projects.filter { it.goalId == goal.id && !it.privateItem }.map { proj ->
      proj.copy(privateItem = true, ownerUid = goal.ownerUid.ifBlank { proj.ownerUid }, updatedAtMillis = now)
    }
    val childProjectIds = projects.filter { it.goalId == goal.id }.map { it.id }.toSet()
    val childTasks = tasks.filter {
      (it.goalId == goal.id || it.projectId in childProjectIds) && !it.privateItem
    }.map { task ->
      task.copy(privateItem = true, ownerUid = goal.ownerUid.ifBlank { task.ownerUid }, updatedAtMillis = now)
    }
    return childProjects to childTasks
  }

  /**
   * One-tap converter: Converts a [ProjectTask] (and its subtasks/notes) into a linked [HouseholdChecklist]
   * and returns the new checklist along with the updated task referencing it.
   */
  fun convertTaskToChecklist(
    task: ProjectTask,
    projectTitle: String = "",
    ownerMemberId: String = "",
    ownerMemberName: String = "",
    ownerUid: String = ""
  ): Pair<HouseholdChecklist, ProjectTask> {
    val now = System.currentTimeMillis()
    val checklistId = "chk_${UUID.randomUUID().toString().take(10)}"
    val secId = "sec_task_steps"
    val items = if (task.subTasks.isNotEmpty()) {
      task.subTasks.mapIndexed { idx, sub ->
        ChecklistItem(
          id = "chk_item_${UUID.randomUUID().toString().take(8)}",
          sectionId = secId,
          title = sub.title,
          checked = sub.completed,
          assignedMemberId = task.assignedMemberId,
          assignedMemberName = task.assignedMemberName,
          sortOrder = idx
        )
      }
    } else {
      val noteLines = task.notes.lines().map { it.trim().removePrefix("-").removePrefix("•").trim() }.filter { it.isNotBlank() }
      val seedSteps = if (noteLines.size >= 2) {
        noteLines
      } else {
        listOf(
          "Prepare supplies & workspace for: ${task.title}",
          "Complete core action: ${task.title}",
          "Review & verify completion"
        )
      }
      seedSteps.mapIndexed { idx, stepTitle ->
        ChecklistItem(
          id = "chk_item_${UUID.randomUUID().toString().take(8)}",
          sectionId = secId,
          title = stepTitle,
          checked = task.isDone,
          assignedMemberId = task.assignedMemberId,
          assignedMemberName = task.assignedMemberName,
          sortOrder = idx
        )
      }
    }

    val checklist = HouseholdChecklist(
      id = checklistId,
      title = task.title,
      description = buildString {
        if (projectTitle.isNotBlank()) append("Task checklist for project \"$projectTitle\"")
        if (task.notes.isNotBlank()) {
          if (isNotEmpty()) append(" • ")
          append(task.notes.take(120))
        }
      },
      category = ChecklistCategory.PERSONAL_GOAL,
      linkedSpace = ChecklistLinkedSpace.GOALS_PROJECTS,
      privateItem = task.privateItem,
      ownerMemberId = ownerMemberId.ifBlank { task.assignedMemberId },
      ownerMemberName = ownerMemberName.ifBlank { task.assignedMemberName },
      ownerUid = ownerUid.ifBlank { task.ownerUid },
      createdByMemberId = ownerMemberId.ifBlank { task.assignedMemberId },
      createdByName = ownerMemberName.ifBlank { task.assignedMemberName },
      recurrence = ChecklistRecurrence.ONE_TIME,
      gamificationEnabled = true,
      pointsReward = 15,
      sections = listOf(ChecklistSection(id = secId, title = "Action Steps")),
      items = items,
      updatedAtMillis = now
    )

    val updatedTask = task.copy(
      linkedChecklistIds = (task.linkedChecklistIds + checklistId).distinct(),
      updatedAtMillis = now
    )
    return checklist to updatedTask
  }

  /**
   * One-tap converter: Imports items from an existing [HouseholdChecklist] directly as [ProjectTask]s
   * inside an existing [GoalProject] and links the checklist to the project.
   */
  fun importChecklistIntoProjectTasks(
    checklist: HouseholdChecklist,
    project: GoalProject,
    existingProjectTasks: List<ProjectTask>
  ): Pair<GoalProject, List<ProjectTask>> {
    val now = System.currentTimeMillis()
    val existingTitles = existingProjectTasks.map { it.title.trim().lowercase() }.toSet()
    val startOrder = (existingProjectTasks.maxOfOrNull { it.sortOrder } ?: -1) + 1
    val sectionsById = checklist.sections.associateBy { it.id }

    val newTasks = checklist.items
      .sortedBy { it.sortOrder }
      .filter { it.title.trim().lowercase() !in existingTitles }
      .mapIndexed { idx, item ->
        val secTitle = sectionsById[item.sectionId]?.title.orEmpty()
        val notesCombined = buildString {
          if (secTitle.isNotBlank() && secTitle != "Checklist Items") append("[$secTitle] ")
          if (item.notes.isNotBlank()) append(item.notes)
        }.trim()
        ProjectTask(
          id = "ptask_${UUID.randomUUID().toString().take(10)}",
          projectId = project.id,
          goalId = project.goalId,
          title = item.title,
          notes = notesCombined,
          status = if (item.checked) TaskStatus.DONE else TaskStatus.TODO,
          priority = project.priority,
          assignedMemberId = item.assignedMemberId.ifBlank { project.leadMemberId },
          assignedMemberName = item.assignedMemberName.ifBlank { project.leadMemberName },
          subTasks = item.subItems.map { sub ->
            TaskSubItem(
              id = "tsub_${UUID.randomUUID().toString().take(8)}",
              title = sub.title,
              completed = sub.checked
            )
          },
          sortOrder = startOrder + idx,
          ownerUid = project.ownerUid,
          privateItem = project.privateItem,
          completedAtMillis = if (item.checked) now else 0L,
          updatedAtMillis = now
        )
      }

    val updatedProject = project.copy(
      linkedChecklistIds = (project.linkedChecklistIds + checklist.id).distinct(),
      updatedAtMillis = now
    )
    return updatedProject to newTasks
  }

  /**
   * Evaluates two-way completion rollup and automatic downstream dependency unlocking:
   * 1. When a linked checklist reaches 100% completion, marks linked tasks DONE (if subtasks are also done).
   * 2. When any task becomes DONE, unlocks downstream tasks whose dependencies are now all DONE (`BLOCKED -> TODO`).
   * 3. Auto-completes parent GoalProjects and HouseholdGoals when 100% of their child items are complete.
   * 4. Calculates family reward points and celebration banner metadata.
   */
  fun evaluateTwoWayCompletionAndUnlockCascade(
    completedChecklistId: String? = null,
    completedTaskId: String? = null,
    completedMilestoneGoalId: String? = null,
    completedMilestoneTitle: String? = null,
    goals: List<HouseholdGoal>,
    projects: List<GoalProject>,
    tasks: List<ProjectTask>,
    checklistsById: Map<String, HouseholdChecklist>
  ): com.example.familyos.model.WorkflowCascadeResult {
    val now = System.currentTimeMillis()
    val mutableTasksById = tasks.associateBy { it.id }.toMutableMap()
    val updatedTaskIds = mutableSetOf<String>()
    val autoCompletedTaskTitles = mutableListOf<String>()
    val unlockedTaskTitles = mutableListOf<String>()
    val newlyDoneTaskIds = mutableSetOf<String>()

    if (!completedTaskId.isNullOrBlank()) {
      val t = mutableTasksById[completedTaskId]
      if (t != null && t.isDone) {
        newlyDoneTaskIds += t.id
      }
    }

    // 1. Check if a completed checklist auto-completes any attached ProjectTask
    if (!completedChecklistId.isNullOrBlank()) {
      val triggerChecklist = checklistsById[completedChecklistId]
      if (triggerChecklist != null && triggerChecklist.isAllComplete) {
        mutableTasksById.values.filter { completedChecklistId in it.linkedChecklistIds && !it.isDone }.forEach { task ->
          val allAttachedChecklistsDone = task.linkedChecklistIds
            .mapNotNull { checklistsById[it] }
            .all { it.isAllComplete }
          val allSubtasksDone = task.subTasks.all { it.completed }
          val hasNoBlockers = incompleteBlockingDependencies(task, mutableTasksById.values.toList()).isEmpty()
          if (allAttachedChecklistsDone && allSubtasksDone && hasNoBlockers) {
            val doneTask = task.copy(
              status = TaskStatus.DONE,
              completedAtMillis = now,
              updatedAtMillis = now
            )
            mutableTasksById[task.id] = doneTask
            updatedTaskIds += task.id
            newlyDoneTaskIds += task.id
            autoCompletedTaskTitles += task.title
          }
        }
      }
    }

    // 2. Auto-unlock downstream dependent tasks that were waiting on newly completed tasks
    if (newlyDoneTaskIds.isNotEmpty()) {
      val currentTaskSnapshot = mutableTasksById.values.toList()
      mutableTasksById.values.forEach { candidate ->
        if (!candidate.isDone && candidate.dependsOnTaskIds.any { it in newlyDoneTaskIds }) {
          val remainingBlockers = incompleteBlockingDependencies(candidate, currentTaskSnapshot)
          if (remainingBlockers.isEmpty()) {
            if (candidate.status == TaskStatus.BLOCKED) {
              val unlocked = candidate.copy(
                status = TaskStatus.TODO,
                updatedAtMillis = now
              )
              mutableTasksById[candidate.id] = unlocked
              updatedTaskIds += candidate.id
            }
            unlockedTaskTitles += candidate.title
          }
        }
      }
    }

    val currentAllTasks = mutableTasksById.values.toList()

    // 3. Evaluate Project auto-completion
    val mutableProjectsById = projects.associateBy { it.id }.toMutableMap()
    val updatedProjectIds = mutableSetOf<String>()
    var autoCompletedProjectTitle = ""

    mutableProjectsById.values.forEach { proj ->
      if (proj.status == ProjectStatus.ACTIVE || proj.status == ProjectStatus.PLANNING) {
        val projTasks = currentAllTasks.filter { it.projectId == proj.id }
        val projLists = proj.linkedChecklistIds.mapNotNull { checklistsById[it] }
        val hasWork = projTasks.isNotEmpty() || projLists.isNotEmpty()
        val allTasksDone = projTasks.all { it.isDone }
        val allListsDone = projLists.all { it.isAllComplete }
        if (hasWork && allTasksDone && allListsDone) {
          val completedProj = proj.copy(
            status = ProjectStatus.COMPLETED,
            updatedAtMillis = now
          )
          mutableProjectsById[proj.id] = completedProj
          updatedProjectIds += proj.id
          if (autoCompletedProjectTitle.isBlank()) {
            autoCompletedProjectTitle = proj.title
          }
        }
      }
    }

    val currentAllProjects = mutableProjectsById.values.toList()

    // 4. Evaluate Goal auto-completion
    val mutableGoalsById = goals.associateBy { it.id }.toMutableMap()
    val updatedGoalIds = mutableSetOf<String>()
    var autoCompletedGoalTitle = ""

    mutableGoalsById.values.forEach { goal ->
      if (goal.status != GoalStatus.COMPLETED && !goal.archived) {
        val childProjects = currentAllProjects.filter { it.goalId == goal.id }
        val oneTimeLists = goal.linkedChecklistIds
          .mapNotNull { checklistsById[it] }
          .filter { it.recurrence == ChecklistRecurrence.ONE_TIME }
        val hasItems = goal.milestones.isNotEmpty() || childProjects.isNotEmpty() || oneTimeLists.isNotEmpty()
        val allMilestonesDone = goal.milestones.all { it.completed }
        val allProjectsDone = childProjects.all { it.status == ProjectStatus.COMPLETED }
        val allOneTimeListsDone = oneTimeLists.all { it.isAllComplete }
        if (hasItems && allMilestonesDone && allProjectsDone && allOneTimeListsDone) {
          val completedGoal = goal.copy(
            status = GoalStatus.COMPLETED,
            updatedAtMillis = now
          )
          mutableGoalsById[goal.id] = completedGoal
          updatedGoalIds += goal.id
          if (autoCompletedGoalTitle.isBlank()) {
            autoCompletedGoalTitle = goal.title
          }
        }
      }
    }

    // 5. Calculate reward points & celebration banner copy
    var points = 0
    if (!completedMilestoneTitle.isNullOrBlank()) points += 25
    if (autoCompletedTaskTitles.isNotEmpty()) points += 15 * autoCompletedTaskTitles.size
    if (autoCompletedProjectTitle.isNotBlank()) points += 50
    if (autoCompletedGoalTitle.isNotBlank()) points += 100

    val headline = when {
      autoCompletedGoalTitle.isNotEmpty() -> "Goal Accomplished: $autoCompletedGoalTitle!"
      autoCompletedProjectTitle.isNotEmpty() -> "Project Completed: $autoCompletedProjectTitle!"
      !completedMilestoneTitle.isNullOrBlank() -> "Milestone Reached: $completedMilestoneTitle!"
      autoCompletedTaskTitles.isNotEmpty() -> "Checklist Sync Completed Task: ${autoCompletedTaskTitles.first()}!"
      unlockedTaskTitles.isNotEmpty() -> "Unlocked Next Task: ${unlockedTaskTitles.first()}!"
      else -> ""
    }

    val subtitleParts = mutableListOf<String>()
    if (autoCompletedTaskTitles.isNotEmpty()) {
      subtitleParts += "Auto-completed task: ${autoCompletedTaskTitles.joinToString(", ")}"
    }
    if (unlockedTaskTitles.isNotEmpty()) {
      subtitleParts += "Unlocked ready task: ${unlockedTaskTitles.joinToString(", ")}"
    }
    if (autoCompletedProjectTitle.isNotBlank()) {
      subtitleParts += "Project \"$autoCompletedProjectTitle\" is 100% complete"
    }
    if (autoCompletedGoalTitle.isNotBlank()) {
      subtitleParts += "Goal \"$autoCompletedGoalTitle\" reached 100%"
    }
    if (points > 0) {
      subtitleParts += "+$points Family Reward Points credited!"
    }

    return com.example.familyos.model.WorkflowCascadeResult(
      updatedTasks = updatedTaskIds.mapNotNull { mutableTasksById[it] },
      updatedProjects = updatedProjectIds.mapNotNull { mutableProjectsById[it] },
      updatedGoals = updatedGoalIds.mapNotNull { mutableGoalsById[it] },
      autoCompletedTaskTitles = autoCompletedTaskTitles,
      unlockedTaskTitles = unlockedTaskTitles,
      autoCompletedProjectTitle = autoCompletedProjectTitle,
      autoCompletedGoalTitle = autoCompletedGoalTitle,
      pointsToAward = points,
      celebrationHeadline = headline,
      celebrationSubtitle = subtitleParts.joinToString(" • ")
    )
  }

  /**
   * Builds the Smart Today Focus Queue combining unblocked due/in-progress ProjectTasks,
   * upcoming/due GoalMilestones, and active linked HouseholdChecklists into one daily queue.
   */
  fun buildSmartTodayFocusQueue(
    goals: List<HouseholdGoal>,
    projects: List<GoalProject>,
    tasks: List<ProjectTask>,
    checklistsById: Map<String, HouseholdChecklist>,
    todayEpochDay: Long = LocalDate.now().toEpochDay()
  ): List<com.example.familyos.model.TodayFocusWorkflowItem> {
    val goalsById = goals.associateBy { it.id }
    val projectsById = projects.associateBy { it.id }
    val items = mutableListOf<com.example.familyos.model.TodayFocusWorkflowItem>()

    // 1. Unblocked open tasks (overdue, due within 3 days, IN_PROGRESS, or HIGH/URGENT priority)
    tasks.filter { !it.isDone }.forEach { task ->
      val blockers = incompleteBlockingDependencies(task, tasks)
      if (blockers.isNotEmpty()) return@forEach
      val due = task.dueDateEpochDay
      val isOverdue = due != null && due < todayEpochDay
      val isDueToday = due != null && due == todayEpochDay
      val isDueSoon = due != null && due <= todayEpochDay + 3L
      val isActionableNow = isOverdue || isDueToday || isDueSoon ||
        task.status == TaskStatus.IN_PROGRESS ||
        task.priority == TaskPriority.URGENT ||
        task.priority == TaskPriority.HIGH

      if (isActionableNow) {
        val proj = projectsById[task.projectId]
        val goal = goalsById[task.goalId.ifBlank { proj?.goalId.orEmpty() }]
        val rollup = computeTaskRollup(task, tasks, checklistsById)
        items += com.example.familyos.model.TodayFocusWorkflowItem(
          id = "focus_task_${task.id}",
          itemType = com.example.familyos.model.TodayFocusItemType.TASK,
          title = task.title,
          subtitle = buildString {
            if (proj != null) append("Project: ${proj.title}")
            if (goal != null) {
              if (isNotEmpty()) append(" • ")
              append("Goal: ${goal.title}")
            }
            if (isOverdue) append(" • Overdue")
            else if (isDueToday) append(" • Due Today")
          },
          parentGoalId = goal?.id.orEmpty(),
          parentGoalTitle = goal?.title.orEmpty(),
          parentProjectId = proj?.id.orEmpty(),
          parentProjectTitle = proj?.title.orEmpty(),
          taskId = task.id,
          isDone = false,
          isOverdue = isOverdue,
          isDueToday = isDueToday,
          priority = task.priority,
          progressPercent = rollup.completionPercent,
          assignedMemberName = task.assignedMemberName,
          linkedChecklistCount = rollup.attachedChecklistCount,
          dueEpochDay = due
        )
      }
    }

    // 2. Upcoming or due Goal Milestones
    goals.filter { !it.archived && it.status != GoalStatus.COMPLETED }.forEach { goal ->
      val nextMilestones = goal.milestones.filter { !it.completed }.sortedBy { it.targetDateEpochDay ?: Long.MAX_VALUE }
      nextMilestones.take(2).forEach { ms ->
        val due = ms.targetDateEpochDay
        val isOverdue = due != null && due < todayEpochDay
        val isDueToday = due != null && due == todayEpochDay
        items += com.example.familyos.model.TodayFocusWorkflowItem(
          id = "focus_ms_${goal.id}_${ms.id}",
          itemType = com.example.familyos.model.TodayFocusItemType.MILESTONE,
          title = ms.title,
          subtitle = "Milestone for Goal: ${goal.title}" +
            when {
              isOverdue -> " • Overdue"
              isDueToday -> " • Due Today"
              due != null -> " • Target ${LocalDate.ofEpochDay(due)}"
              else -> ""
            },
          parentGoalId = goal.id,
          parentGoalTitle = goal.title,
          milestoneId = ms.id,
          isDone = false,
          isOverdue = isOverdue,
          isDueToday = isDueToday,
          priority = if (isOverdue || isDueToday) TaskPriority.HIGH else TaskPriority.MEDIUM,
          progressPercent = 0,
          assignedMemberName = goal.ownerMemberName,
          dueEpochDay = due
        )
      }
    }

    // 3. Active linked Checklists (attached to any Goal, Project, or Task and not yet 100% complete)
    val linkedIds = buildSet {
      goals.forEach { addAll(it.linkedChecklistIds) }
      projects.forEach { addAll(it.linkedChecklistIds) }
      tasks.forEach { addAll(it.linkedChecklistIds) }
    }
    linkedIds.mapNotNull { checklistsById[it] }
      .filter { !it.isTemplate && !it.archived && !it.isAllComplete }
      .forEach { chk ->
        val refs = buildChecklistLinkReferences(chk.id, goals, projects, tasks)
        val firstRef = refs.firstOrNull()
        items += com.example.familyos.model.TodayFocusWorkflowItem(
          id = "focus_chk_${chk.id}",
          itemType = com.example.familyos.model.TodayFocusItemType.CHECKLIST,
          title = chk.title,
          subtitle = buildString {
            append("${chk.completedItemCount}/${chk.totalItemCount} steps (${chk.recurrence.shortLabel})")
            if (firstRef != null) {
              append(" • Linked ${firstRef.targetType.label}: ${firstRef.targetTitle}")
            }
          },
          parentGoalId = refs.firstOrNull { it.targetType == ChecklistLinkTargetType.GOAL }?.targetId.orEmpty(),
          parentProjectId = refs.firstOrNull { it.targetType == ChecklistLinkTargetType.PROJECT }?.targetId.orEmpty(),
          taskId = refs.firstOrNull { it.targetType == ChecklistLinkTargetType.TASK }?.targetId.orEmpty(),
          checklistId = chk.id,
          isDone = chk.isAllComplete,
          isDueToday = chk.recurrence == ChecklistRecurrence.DAILY,
          priority = if (chk.recurrence == ChecklistRecurrence.DAILY) TaskPriority.HIGH else TaskPriority.MEDIUM,
          progressPercent = chk.completionPercent,
          assignedMemberName = chk.ownerMemberName,
          linkedChecklistCount = 1
        )
      }

    return items.sortedWith(
      compareByDescending<com.example.familyos.model.TodayFocusWorkflowItem> { it.isOverdue }
        .thenByDescending { it.isDueToday }
        .thenBy { it.priority.sortWeight }
        .thenBy { it.dueEpochDay ?: Long.MAX_VALUE }
    )
  }

  /**
   * Built-in starter goal + project + task blueprints for the Templates & AI tab.
   */
  data class GoalBlueprintTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: GoalCategory,
    val suggestedBudget: Double,
    val milestones: List<String>,
    val projectTitle: String,
    val tasks: List<Pair<String, TaskPriority>>,
    val habitChecklistTitle: String,
    val habitItems: List<String>
  )

  fun builtInGoalBlueprints(): List<GoalBlueprintTemplate> = listOf(
    GoalBlueprintTemplate(
      id = "bp_family_vacation",
      title = "Family Summer Vacation",
      subtitle = "Plan travel, bookings, budget, and packing with zero last-minute rush",
      category = GoalCategory.TRAVEL_EXPERIENCE,
      suggestedBudget = 2500.0,
      milestones = listOf("Destination & dates locked", "Flights & lodging booked", "Itinerary & packing complete"),
      projectTitle = "Trip Booking & Preparation",
      tasks = listOf(
        "Compare destinations & set trip budget" to TaskPriority.HIGH,
        "Book flights and family lodging" to TaskPriority.URGENT,
        "Reserve car rental & key activities" to TaskPriority.MEDIUM,
        "Confirm passports, travel insurance & pet sitter" to TaskPriority.HIGH
      ),
      habitChecklistTitle = "Weekly Vacation Savings Check-in",
      habitItems = listOf("Transfer weekly travel fund", "Review deals or price drops", "Update trip itinerary notes")
    ),
    GoalBlueprintTemplate(
      id = "bp_home_refresh",
      title = "Home Room Refresh & Organization",
      subtitle = "Declutter, repair, and upgrade a key family room on budget",
      category = GoalCategory.FAMILY_HOME,
      suggestedBudget = 1200.0,
      milestones = listOf("Room cleared & measured", "Supplies & paint purchased", "Room finished & organized"),
      projectTitle = "Room Makeover Execution",
      tasks = listOf(
        "Measure space & list needed furniture/supplies" to TaskPriority.HIGH,
        "Declutter, donate unused items & deep clean" to TaskPriority.HIGH,
        "Buy paint, hardware & storage bins" to TaskPriority.MEDIUM,
        "Paint walls, assemble furniture & style shelves" to TaskPriority.MEDIUM
      ),
      habitChecklistTitle = "15-Minute Evening Declutter Reset",
      habitItems = listOf("Clear surfaces & donate box", "Put tools & supplies away", "Snap quick progress photo")
    ),
    GoalBlueprintTemplate(
      id = "bp_emergency_fund",
      title = "6-Month Family Emergency Fund",
      subtitle = "Build financial peace of mind with automated milestones and spending audits",
      category = GoalCategory.FINANCE,
      suggestedBudget = 5000.0,
      milestones = listOf("First $1,000 saved", "Subscriptions & bills audited", "Full target reached"),
      projectTitle = "Household Savings Sprint",
      tasks = listOf(
        "Calculate 6-month essential household expenses" to TaskPriority.URGENT,
        "Audit recurring subscriptions & cancel unused plans" to TaskPriority.HIGH,
        "Set up automatic payday transfer to high-yield savings" to TaskPriority.HIGH,
        "Plan 2 weeks of pantry-first budget meals" to TaskPriority.MEDIUM
      ),
      habitChecklistTitle = "Weekly Money & Budget Pulse",
      habitItems = listOf("Log week's expenses", "Check grocery & utility variance", "Confirm savings auto-transfer")
    ),
    GoalBlueprintTemplate(
      id = "bp_school_year",
      title = "Smooth School Year Launch",
      subtitle = "Coordinate supplies, study spaces, schedules, and healthy routines",
      category = GoalCategory.CAREER_LEARNING,
      suggestedBudget = 450.0,
      milestones = listOf("Supplies & uniforms ready", "Study desk & quiet schedule set", "First two weeks running smoothly"),
      projectTitle = "Back-to-School Prep",
      tasks = listOf(
        "Review school supply lists & medical/permission forms" to TaskPriority.URGENT,
        "Organize backpacks, lunch boxes & study desk" to TaskPriority.HIGH,
        "Sync school calendar, carpools & sports practices" to TaskPriority.HIGH,
        "Prep 5 easy weekday breakfast & lunch ideas" to TaskPriority.MEDIUM
      ),
      habitChecklistTitle = "Weekday Evening School Launch",
      habitItems = listOf("Pack homework & signed forms", "Prep water bottle & lunchbox", "Lay out next-day outfit")
    )
  )
}
