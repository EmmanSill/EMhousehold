package com.example.familyos.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class GoalCategory(
  val displayName: String,
  val shortLabel: String
) {
  FAMILY_HOME("Family & Home", "Home"),
  FINANCE("Finance & Savings", "Finance"),
  HEALTH_WELLNESS("Health & Wellness", "Wellness"),
  CAREER_LEARNING("Career & Learning", "Learning"),
  TRAVEL_EXPERIENCE("Travel & Adventure", "Travel"),
  PERSONAL_GROWTH("Personal Growth", "Growth"),
  COMMUNITY("Community & Care", "Community"),
  CUSTOM("Custom Goal", "Custom");

  companion object {
    fun fromNameOrDefault(raw: String?): GoalCategory =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: CUSTOM
  }
}

enum class GoalStatus(val displayName: String) {
  PLANNING("Planning"),
  ACTIVE("Active"),
  ON_TRACK("On Track"),
  AT_RISK("At Risk"),
  PAUSED("Paused"),
  COMPLETED("Completed");

  companion object {
    fun fromNameOrDefault(raw: String?): GoalStatus =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: ACTIVE
  }
}

enum class ProjectStatus(val displayName: String) {
  PLANNING("Planning"),
  ACTIVE("Active"),
  ON_HOLD("On Hold"),
  COMPLETED("Completed"),
  ARCHIVED("Archived");

  companion object {
    fun fromNameOrDefault(raw: String?): ProjectStatus =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: ACTIVE
  }
}

enum class TaskStatus(val displayName: String, val shortLabel: String) {
  TODO("To Do", "To Do"),
  IN_PROGRESS("In Progress", "Doing"),
  BLOCKED("Blocked", "Blocked"),
  DONE("Done", "Done");

  companion object {
    fun fromNameOrDefault(raw: String?): TaskStatus =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: TODO
  }
}

enum class TaskPriority(val displayName: String, val sortWeight: Int) {
  URGENT("Urgent", 0),
  HIGH("High", 1),
  MEDIUM("Medium", 2),
  LOW("Low", 3);

  companion object {
    fun fromNameOrDefault(raw: String?): TaskPriority =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: MEDIUM
  }
}

data class GoalMilestone(
  val id: String = "ms_${UUID.randomUUID().toString().take(8)}",
  val title: String,
  val targetDateEpochDay: Long? = null,
  val completed: Boolean = false,
  val completedAtMillis: Long = 0L
)

data class HouseholdGoal(
  val id: String = "goal_${UUID.randomUUID().toString().take(10)}",
  val title: String,
  val description: String = "",
  val category: GoalCategory = GoalCategory.FAMILY_HOME,
  val status: GoalStatus = GoalStatus.ACTIVE,
  val targetDateEpochDay: Long? = null,
  val ownerMemberId: String = "",
  val ownerMemberName: String = "",
  val ownerUid: String = "",
  val privateItem: Boolean = false,
  val pinned: Boolean = false,
  val archived: Boolean = false,
  val milestones: List<GoalMilestone> = emptyList(),
  val linkedChecklistIds: List<String> = emptyList(),
  val linkedGrowthGoalId: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
) {
  fun isVisibleTo(currentUid: String?, currentMemberId: String?): Boolean {
    if (!privateItem) return true
    val cleanUid = currentUid.orEmpty().trim()
    val cleanMember = currentMemberId.orEmpty().trim()
    if (ownerUid.isNotBlank() && cleanUid.isNotBlank()) return ownerUid == cleanUid
    if (ownerMemberId.isNotBlank() && cleanMember.isNotBlank()) return ownerMemberId == cleanMember
    return ownerUid.isBlank() && ownerMemberId.isBlank()
  }
}

data class ProjectExpenseEntry(
  val id: String = "pexp_${UUID.randomUUID().toString().take(8)}",
  val title: String,
  val amount: Double,
  val category: String = "Supplies",
  val dateEpochDay: Long = 0L,
  val paidByMemberName: String = "",
  val notes: String = ""
)

data class GoalProject(
  val id: String = "proj_${UUID.randomUUID().toString().take(10)}",
  val goalId: String = "",
  val linkedGrowthGoalId: String = "",
  val title: String,
  val description: String = "",
  val status: ProjectStatus = ProjectStatus.ACTIVE,
  val priority: TaskPriority = TaskPriority.MEDIUM,
  val startDateEpochDay: Long? = null,
  val targetDateEpochDay: Long? = null,
  val leadMemberId: String = "",
  val leadMemberName: String = "",
  val ownerUid: String = "",
  val privateItem: Boolean = false,
  val budgetAllocated: Double = 0.0,
  val expenses: List<ProjectExpenseEntry> = emptyList(),
  val linkedChecklistIds: List<String> = emptyList(),
  val updatedAtMillis: Long = System.currentTimeMillis()
) {
  val totalSpent: Double get() = expenses.sumOf { it.amount.coerceAtLeast(0.0) }
  val remainingBudget: Double get() = budgetAllocated - totalSpent
  val budgetUtilizationFraction: Float
    get() = if (budgetAllocated <= 0.0) 0f else (totalSpent / budgetAllocated).toFloat().coerceAtLeast(0f)
  val isOverBudget: Boolean get() = budgetAllocated > 0.0 && totalSpent > budgetAllocated

  fun isVisibleTo(currentUid: String?, currentMemberId: String?): Boolean {
    if (!privateItem) return true
    val cleanUid = currentUid.orEmpty().trim()
    val cleanMember = currentMemberId.orEmpty().trim()
    if (ownerUid.isNotBlank() && cleanUid.isNotBlank()) return ownerUid == cleanUid
    if (leadMemberId.isNotBlank() && cleanMember.isNotBlank()) return leadMemberId == cleanMember
    return ownerUid.isBlank() && leadMemberId.isBlank()
  }
}

data class TaskSubItem(
  val id: String = "tsub_${UUID.randomUUID().toString().take(8)}",
  val title: String,
  val completed: Boolean = false
)

data class ProjectTask(
  val id: String = "ptask_${UUID.randomUUID().toString().take(10)}",
  val projectId: String,
  val goalId: String = "",
  val milestoneId: String = "",
  val title: String,
  val notes: String = "",
  val status: TaskStatus = TaskStatus.TODO,
  val priority: TaskPriority = TaskPriority.MEDIUM,
  val assignedMemberId: String = "",
  val assignedMemberName: String = "",
  val dueDateEpochDay: Long? = null,
  val estimatedMinutes: Int = 30,
  val dependsOnTaskIds: List<String> = emptyList(),
  val subTasks: List<TaskSubItem> = emptyList(),
  val linkedChecklistIds: List<String> = emptyList(),
  val sortOrder: Int = 0,
  val ownerUid: String = "",
  val privateItem: Boolean = false,
  val completedAtMillis: Long = 0L,
  val updatedAtMillis: Long = System.currentTimeMillis()
) {
  val isDone: Boolean get() = status == TaskStatus.DONE
  val completedSubTasksCount: Int get() = subTasks.count { it.completed }

  fun isVisibleTo(currentUid: String?, currentMemberId: String?): Boolean {
    if (!privateItem) return true
    val cleanUid = currentUid.orEmpty().trim()
    val cleanMember = currentMemberId.orEmpty().trim()
    if (ownerUid.isNotBlank() && cleanUid.isNotBlank()) return ownerUid == cleanUid
    if (assignedMemberId.isNotBlank() && cleanMember.isNotBlank()) return assignedMemberId == cleanMember
    return ownerUid.isBlank() && assignedMemberId.isBlank()
  }
}

data class TaskRollupMetrics(
  val taskId: String,
  val progressFraction: Float,
  val completionPercent: Int,
  val attachedChecklistCount: Int,
  val attachedChecklistDoneItems: Int,
  val attachedChecklistTotalItems: Int,
  val incompleteBlockingDependencyIds: List<String>
) {
  val isBlockedByDependencies: Boolean get() = incompleteBlockingDependencyIds.isNotEmpty()
}

data class ProjectRollupMetrics(
  val projectId: String,
  val progressFraction: Float,
  val completionPercent: Int,
  val doneTasksCount: Int,
  val totalTasksCount: Int,
  val blockedTasksCount: Int,
  val linkedChecklistCount: Int,
  val budgetAllocated: Double,
  val totalSpent: Double,
  val isOverBudget: Boolean
)

data class GoalRollupMetrics(
  val goalId: String,
  val progressFraction: Float,
  val completionPercent: Int,
  val completedMilestonesCount: Int,
  val totalMilestonesCount: Int,
  val projectCount: Int,
  val completedProjectCount: Int,
  val openTasksCount: Int,
  val totalTasksCount: Int,
  val linkedChecklistCount: Int,
  val linkedHabitChecklistsCount: Int,
  val bestHabitStreak: Int,
  val totalBudgetAllocated: Double,
  val totalBudgetSpent: Double
)

enum class ChecklistLinkTargetType(val label: String) {
  GOAL("Goal"),
  PROJECT("Project"),
  TASK("Task")
}

data class ChecklistLinkReference(
  val checklistId: String,
  val targetType: ChecklistLinkTargetType,
  val targetId: String,
  val targetTitle: String
)

data class GoalAiPlanDraft(
  val goal: HouseholdGoal,
  val projects: List<GoalProject>,
  val tasks: List<ProjectTask>,
  val suggestedChecklists: List<HouseholdChecklist>,
  val sourceSummary: String = ""
)

sealed interface GoalAiUiState {
  data object Idle : GoalAiUiState
  data class Loading(val statusMessage: String = "Architecting goal, projects, tasks & checklists...") : GoalAiUiState
  data class DraftReady(val draft: GoalAiPlanDraft) : GoalAiUiState
  data class Error(val message: String) : GoalAiUiState
}

data class WorkflowCelebrationBanner(
  val id: String = "cel_${UUID.randomUUID().toString().take(8)}",
  val headline: String,
  val subtitle: String,
  val awardedPoints: Int = 0,
  val recipientMemberName: String = "",
  val unlockedTaskTitles: List<String> = emptyList(),
  val autoCompletedTaskTitles: List<String> = emptyList(),
  val autoCompletedProjectTitle: String = "",
  val autoCompletedGoalTitle: String = "",
  val createdAtMillis: Long = System.currentTimeMillis()
)

data class WorkflowCascadeResult(
  val updatedTasks: List<ProjectTask> = emptyList(),
  val updatedProjects: List<GoalProject> = emptyList(),
  val updatedGoals: List<HouseholdGoal> = emptyList(),
  val autoCompletedTaskTitles: List<String> = emptyList(),
  val unlockedTaskTitles: List<String> = emptyList(),
  val autoCompletedProjectTitle: String = "",
  val autoCompletedGoalTitle: String = "",
  val pointsToAward: Int = 0,
  val celebrationHeadline: String = "",
  val celebrationSubtitle: String = ""
) {
  val hasAnyChanges: Boolean
    get() = updatedTasks.isNotEmpty() || updatedProjects.isNotEmpty() || updatedGoals.isNotEmpty() || pointsToAward > 0
}

enum class TodayFocusItemType(val label: String) {
  TASK("Project Task"),
  MILESTONE("Goal Milestone"),
  CHECKLIST("Linked Checklist")
}

data class TodayFocusWorkflowItem(
  val id: String,
  val itemType: TodayFocusItemType,
  val title: String,
  val subtitle: String,
  val parentGoalId: String = "",
  val parentGoalTitle: String = "",
  val parentProjectId: String = "",
  val parentProjectTitle: String = "",
  val taskId: String = "",
  val milestoneId: String = "",
  val checklistId: String = "",
  val isDone: Boolean = false,
  val isOverdue: Boolean = false,
  val isDueToday: Boolean = false,
  val priority: TaskPriority = TaskPriority.MEDIUM,
  val progressPercent: Int = 0,
  val assignedMemberName: String = "",
  val linkedChecklistCount: Int = 0,
  val dueEpochDay: Long? = null
)

data class GoalsHubDeepLinkTarget(
  val goalId: String? = null,
  val projectId: String? = null,
  val taskId: String? = null,
  val requestedAtMillis: Long = System.currentTimeMillis()
)

enum class GoalCoverArtStyle(
  val displayName: String,
  val shortLabel: String,
  val description: String,
  val isAiStyle: Boolean = true
) {
  EDITORIAL_ILLUSTRATION(
    displayName = "Warm Editorial Illustration",
    shortLabel = "Editorial",
    description = "Inspiring sunlit magazine-style artwork"
  ),
  PHOTOREALISTIC_VISION(
    displayName = "Photorealistic Vision Board",
    shortLabel = "Vision Photo",
    description = "Golden-hour lifestyle photography"
  ),
  ANIMATED_STORYBOOK(
    displayName = "Animated Family Storybook",
    shortLabel = "Storybook",
    description = "Cozy 3D animated illustration"
  ),
  PASTEL_WATERCOLOR(
    displayName = "Minimalist Pastel Watercolor",
    shortLabel = "Watercolor",
    description = "Serene hand-painted watercolor washes"
  ),
  UPLOADED_PHOTO(
    displayName = "Personal Photo",
    shortLabel = "My Photo",
    description = "Uploaded from your photo gallery",
    isAiStyle = false
  );

  companion object {
    val aiStyles: List<GoalCoverArtStyle>
      get() = entries.filter { it.isAiStyle }

    fun fromNameOrDefault(raw: String?): GoalCoverArtStyle =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: EDITORIAL_ILLUSTRATION
  }
}

enum class GoalCoverTargetType(val label: String) {
  GOAL("Goal"),
  PROJECT("Project")
}

data class ResolvedGoalProjectCover(
  val targetKey: String,
  val targetType: GoalCoverTargetType,
  val targetId: String,
  val imageUri: String,
  val fileName: String,
  val style: GoalCoverArtStyle = GoalCoverArtStyle.EDITORIAL_ILLUSTRATION,
  val customPromptHint: String = "",
  val generatedAtMillis: Long = System.currentTimeMillis()
)

sealed interface GoalProjectCoverUiState {
  data object Idle : GoalProjectCoverUiState
  data class Loading(
    val targetKey: String,
    val style: GoalCoverArtStyle,
    val previousCover: ResolvedGoalProjectCover? = null
  ) : GoalProjectCoverUiState

  data class Ready(val cover: ResolvedGoalProjectCover) : GoalProjectCoverUiState

  data class Error(
    val targetKey: String,
    val message: String,
    val previousCover: ResolvedGoalProjectCover? = null
  ) : GoalProjectCoverUiState
}

object GoalProjectJsonCodec {
  fun encodeStringList(values: List<String>): String {
    val arr = JSONArray()
    values.filter { it.isNotBlank() }.distinct().forEach { arr.put(it) }
    return arr.toString()
  }

  fun decodeStringList(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val s = arr.optString(i).trim()
          if (s.isNotBlank()) add(s)
        }
      }.distinct()
    }.getOrDefault(emptyList())
  }

  fun encodeMilestones(milestones: List<GoalMilestone>): String {
    val arr = JSONArray()
    milestones.forEach { m ->
      arr.put(
        JSONObject().apply {
          put("id", m.id)
          put("title", m.title)
          if (m.targetDateEpochDay != null) put("targetDateEpochDay", m.targetDateEpochDay)
          put("completed", m.completed)
          put("completedAtMillis", m.completedAtMillis)
        }
      )
    }
    return arr.toString()
  }

  fun decodeMilestones(raw: String?): List<GoalMilestone> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val title = obj.optString("title").trim()
          if (title.isBlank()) continue
          val targetDay = if (obj.has("targetDateEpochDay") && !obj.isNull("targetDateEpochDay")) {
            obj.optLong("targetDateEpochDay")
          } else null
          add(
            GoalMilestone(
              id = obj.optString("id").ifBlank { "ms_$i" },
              title = title,
              targetDateEpochDay = targetDay,
              completed = obj.optBoolean("completed", false),
              completedAtMillis = obj.optLong("completedAtMillis", 0L)
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  fun encodeExpenses(expenses: List<ProjectExpenseEntry>): String {
    val arr = JSONArray()
    expenses.forEach { e ->
      arr.put(
        JSONObject().apply {
          put("id", e.id)
          put("title", e.title)
          put("amount", e.amount)
          put("category", e.category)
          put("dateEpochDay", e.dateEpochDay)
          put("paidByMemberName", e.paidByMemberName)
          put("notes", e.notes)
        }
      )
    }
    return arr.toString()
  }

  fun decodeExpenses(raw: String?): List<ProjectExpenseEntry> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val title = obj.optString("title").trim()
          if (title.isBlank()) continue
          add(
            ProjectExpenseEntry(
              id = obj.optString("id").ifBlank { "pexp_$i" },
              title = title,
              amount = obj.optDouble("amount", 0.0).coerceAtLeast(0.0),
              category = obj.optString("category", "Supplies").ifBlank { "Supplies" },
              dateEpochDay = obj.optLong("dateEpochDay", 0L),
              paidByMemberName = obj.optString("paidByMemberName", ""),
              notes = obj.optString("notes", "")
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  fun encodeSubTasks(subTasks: List<TaskSubItem>): String {
    val arr = JSONArray()
    subTasks.forEach { s ->
      arr.put(
        JSONObject().apply {
          put("id", s.id)
          put("title", s.title)
          put("completed", s.completed)
        }
      )
    }
    return arr.toString()
  }

  fun decodeSubTasks(raw: String?): List<TaskSubItem> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val title = obj.optString("title").trim()
          if (title.isBlank()) continue
          add(
            TaskSubItem(
              id = obj.optString("id").ifBlank { "tsub_$i" },
              title = title,
              completed = obj.optBoolean("completed", false)
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }
}
