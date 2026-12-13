package com.example.familyos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.familyos.model.GoalCategory
import com.example.familyos.model.GoalProject
import com.example.familyos.model.GoalProjectJsonCodec
import com.example.familyos.model.GoalStatus
import com.example.familyos.model.HouseholdGoal
import com.example.familyos.model.ProjectStatus
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.TaskPriority
import com.example.familyos.model.TaskStatus

@Entity(
  tableName = "household_goals",
  indices = [
    Index(value = ["category"]),
    Index(value = ["status"]),
    Index(value = ["archived"]),
    Index(value = ["updatedAtMillis"])
  ]
)
data class HouseholdGoalEntity(
  @PrimaryKey val id: String,
  val title: String,
  val description: String = "",
  val category: String = GoalCategory.FAMILY_HOME.name,
  val status: String = GoalStatus.ACTIVE.name,
  val targetDateEpochDay: Long? = null,
  val ownerMemberId: String = "",
  val ownerMemberName: String = "",
  val ownerUid: String = "",
  val privateItem: Boolean = false,
  val pinned: Boolean = false,
  val archived: Boolean = false,
  val milestonesJson: String = "[]",
  val linkedChecklistIdsJson: String = "[]",
  val linkedGrowthGoalId: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "goal_projects",
  indices = [
    Index(value = ["goalId"]),
    Index(value = ["linkedGrowthGoalId"]),
    Index(value = ["status"]),
    Index(value = ["updatedAtMillis"])
  ]
)
data class GoalProjectEntity(
  @PrimaryKey val id: String,
  val goalId: String = "",
  val linkedGrowthGoalId: String = "",
  val title: String,
  val description: String = "",
  val status: String = ProjectStatus.ACTIVE.name,
  val priority: String = TaskPriority.MEDIUM.name,
  val startDateEpochDay: Long? = null,
  val targetDateEpochDay: Long? = null,
  val leadMemberId: String = "",
  val leadMemberName: String = "",
  val ownerUid: String = "",
  val privateItem: Boolean = false,
  val budgetAllocated: Double = 0.0,
  val expensesJson: String = "[]",
  val linkedChecklistIdsJson: String = "[]",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "project_tasks",
  indices = [
    Index(value = ["projectId"]),
    Index(value = ["goalId"]),
    Index(value = ["status"]),
    Index(value = ["dueDateEpochDay"]),
    Index(value = ["updatedAtMillis"])
  ]
)
data class ProjectTaskEntity(
  @PrimaryKey val id: String,
  val projectId: String,
  val goalId: String = "",
  val milestoneId: String = "",
  val title: String,
  val notes: String = "",
  val status: String = TaskStatus.TODO.name,
  val priority: String = TaskPriority.MEDIUM.name,
  val assignedMemberId: String = "",
  val assignedMemberName: String = "",
  val dueDateEpochDay: Long? = null,
  val estimatedMinutes: Int = 30,
  val dependsOnTaskIdsJson: String = "[]",
  val subTasksJson: String = "[]",
  val linkedChecklistIdsJson: String = "[]",
  val sortOrder: Int = 0,
  val ownerUid: String = "",
  val privateItem: Boolean = false,
  val completedAtMillis: Long = 0L,
  val updatedAtMillis: Long = System.currentTimeMillis()
)

fun HouseholdGoalEntity.toDomain(): HouseholdGoal = HouseholdGoal(
  id = id,
  title = title,
  description = description,
  category = GoalCategory.fromNameOrDefault(category),
  status = GoalStatus.fromNameOrDefault(status),
  targetDateEpochDay = targetDateEpochDay,
  ownerMemberId = ownerMemberId,
  ownerMemberName = ownerMemberName,
  ownerUid = ownerUid,
  privateItem = privateItem,
  pinned = pinned,
  archived = archived,
  milestones = GoalProjectJsonCodec.decodeMilestones(milestonesJson),
  linkedChecklistIds = GoalProjectJsonCodec.decodeStringList(linkedChecklistIdsJson),
  linkedGrowthGoalId = linkedGrowthGoalId,
  updatedAtMillis = updatedAtMillis
)

fun HouseholdGoal.toEntity(): HouseholdGoalEntity = HouseholdGoalEntity(
  id = id,
  title = title,
  description = description,
  category = category.name,
  status = status.name,
  targetDateEpochDay = targetDateEpochDay,
  ownerMemberId = ownerMemberId,
  ownerMemberName = ownerMemberName,
  ownerUid = ownerUid,
  privateItem = privateItem,
  pinned = pinned,
  archived = archived,
  milestonesJson = GoalProjectJsonCodec.encodeMilestones(milestones),
  linkedChecklistIdsJson = GoalProjectJsonCodec.encodeStringList(linkedChecklistIds),
  linkedGrowthGoalId = linkedGrowthGoalId,
  updatedAtMillis = updatedAtMillis
)

fun GoalProjectEntity.toDomain(): GoalProject = GoalProject(
  id = id,
  goalId = goalId,
  linkedGrowthGoalId = linkedGrowthGoalId,
  title = title,
  description = description,
  status = ProjectStatus.fromNameOrDefault(status),
  priority = TaskPriority.fromNameOrDefault(priority),
  startDateEpochDay = startDateEpochDay,
  targetDateEpochDay = targetDateEpochDay,
  leadMemberId = leadMemberId,
  leadMemberName = leadMemberName,
  ownerUid = ownerUid,
  privateItem = privateItem,
  budgetAllocated = budgetAllocated.coerceAtLeast(0.0),
  expenses = GoalProjectJsonCodec.decodeExpenses(expensesJson),
  linkedChecklistIds = GoalProjectJsonCodec.decodeStringList(linkedChecklistIdsJson),
  updatedAtMillis = updatedAtMillis
)

fun GoalProject.toEntity(): GoalProjectEntity = GoalProjectEntity(
  id = id,
  goalId = goalId,
  linkedGrowthGoalId = linkedGrowthGoalId,
  title = title,
  description = description,
  status = status.name,
  priority = priority.name,
  startDateEpochDay = startDateEpochDay,
  targetDateEpochDay = targetDateEpochDay,
  leadMemberId = leadMemberId,
  leadMemberName = leadMemberName,
  ownerUid = ownerUid,
  privateItem = privateItem,
  budgetAllocated = budgetAllocated.coerceAtLeast(0.0),
  expensesJson = GoalProjectJsonCodec.encodeExpenses(expenses),
  linkedChecklistIdsJson = GoalProjectJsonCodec.encodeStringList(linkedChecklistIds),
  updatedAtMillis = updatedAtMillis
)

fun ProjectTaskEntity.toDomain(): ProjectTask = ProjectTask(
  id = id,
  projectId = projectId,
  goalId = goalId,
  milestoneId = milestoneId,
  title = title,
  notes = notes,
  status = TaskStatus.fromNameOrDefault(status),
  priority = TaskPriority.fromNameOrDefault(priority),
  assignedMemberId = assignedMemberId,
  assignedMemberName = assignedMemberName,
  dueDateEpochDay = dueDateEpochDay,
  estimatedMinutes = estimatedMinutes.coerceAtLeast(0),
  dependsOnTaskIds = GoalProjectJsonCodec.decodeStringList(dependsOnTaskIdsJson),
  subTasks = GoalProjectJsonCodec.decodeSubTasks(subTasksJson),
  linkedChecklistIds = GoalProjectJsonCodec.decodeStringList(linkedChecklistIdsJson),
  sortOrder = sortOrder,
  ownerUid = ownerUid,
  privateItem = privateItem,
  completedAtMillis = completedAtMillis,
  updatedAtMillis = updatedAtMillis
)

fun ProjectTask.toEntity(): ProjectTaskEntity = ProjectTaskEntity(
  id = id,
  projectId = projectId,
  goalId = goalId,
  milestoneId = milestoneId,
  title = title,
  notes = notes,
  status = status.name,
  priority = priority.name,
  assignedMemberId = assignedMemberId,
  assignedMemberName = assignedMemberName,
  dueDateEpochDay = dueDateEpochDay,
  estimatedMinutes = estimatedMinutes.coerceAtLeast(0),
  dependsOnTaskIdsJson = GoalProjectJsonCodec.encodeStringList(dependsOnTaskIds),
  subTasksJson = GoalProjectJsonCodec.encodeSubTasks(subTasks),
  linkedChecklistIdsJson = GoalProjectJsonCodec.encodeStringList(linkedChecklistIds),
  sortOrder = sortOrder,
  ownerUid = ownerUid,
  privateItem = privateItem,
  completedAtMillis = completedAtMillis,
  updatedAtMillis = updatedAtMillis
)
