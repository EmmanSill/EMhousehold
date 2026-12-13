package com.example.familyos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.familyos.model.HouseholdRoutine
import com.example.familyos.model.RoutineApprovalStatus
import com.example.familyos.model.RoutineJsonCodec
import com.example.familyos.model.RoutineRecurrence
import com.example.familyos.model.RoutineRunLog
import com.example.familyos.model.RoutineTimeBlock

@Entity(
  tableName = "household_routines",
  indices = [
    Index(value = ["timeBlock"]),
    Index(value = ["isTemplate"]),
    Index(value = ["archived"]),
    Index(value = ["updatedAtMillis"])
  ]
)
data class HouseholdRoutineEntity(
  @PrimaryKey val id: String,
  val title: String,
  val description: String = "",
  val timeBlock: String = RoutineTimeBlock.MORNING.name,
  val scheduledTime: String = "07:15",
  val recurrence: String = RoutineRecurrence.DAILY.name,
  val daysOfWeekCsv: String = "",
  val lastResetCycleKey: String = "",
  val assignedMemberIdsJson: String = "[]",
  val assignedMemberNamesJson: String = "[]",
  val stepsJson: String = "[]",
  val gamificationEnabled: Boolean = false,
  val pointsReward: Int = 20,
  val requiresApproval: Boolean = false,
  val approvalStatus: String = RoutineApprovalStatus.NONE.name,
  val approvedByName: String = "",
  val approvalNote: String = "",
  val streakCount: Int = 0,
  val bestStreakCount: Int = 0,
  val lastCompletedDateString: String = "",
  val pinned: Boolean = false,
  val isTemplate: Boolean = false,
  val archived: Boolean = false,
  val privateItem: Boolean = false,
  val ownerMemberId: String = "",
  val ownerMemberName: String = "",
  val ownerUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "routine_runs",
  indices = [
    Index(value = ["routineId"]),
    Index(value = ["timestampMillis"])
  ]
)
data class RoutineRunLogEntity(
  @PrimaryKey val id: String,
  val routineId: String,
  val routineTitle: String,
  val timeBlock: String = RoutineTimeBlock.MORNING.name,
  val cycleKey: String = "",
  val completedStepCount: Int = 0,
  val totalStepCount: Int = 0,
  val completionPercent: Int = 0,
  val durationSecondsSpent: Int = 0,
  val completedByMemberId: String = "",
  val completedByMemberName: String = "",
  val pointsAwarded: Int = 0,
  val approvalStatus: String = RoutineApprovalStatus.NONE.name,
  val approvedByName: String = "",
  val notes: String = "",
  val privateItem: Boolean = false,
  val ownerUid: String = "",
  val timestampMillis: Long = System.currentTimeMillis()
)

fun HouseholdRoutineEntity.toDomain(): HouseholdRoutine = HouseholdRoutine(
  id = id,
  title = title,
  description = description,
  timeBlock = RoutineTimeBlock.fromNameOrDefault(timeBlock),
  scheduledTime = scheduledTime.ifBlank { "07:15" },
  recurrence = RoutineRecurrence.fromNameOrDefault(recurrence),
  daysOfWeek = RoutineJsonCodec.decodeIntList(daysOfWeekCsv),
  lastResetCycleKey = lastResetCycleKey,
  assignedMemberIds = RoutineJsonCodec.decodeStringList(assignedMemberIdsJson),
  assignedMemberNames = RoutineJsonCodec.decodeStringList(assignedMemberNamesJson),
  steps = RoutineJsonCodec.decodeSteps(stepsJson),
  gamificationEnabled = gamificationEnabled,
  pointsReward = pointsReward.coerceIn(1, 5000),
  requiresApproval = requiresApproval,
  approvalStatus = RoutineApprovalStatus.fromNameOrDefault(approvalStatus),
  approvedByName = approvedByName,
  approvalNote = approvalNote,
  streakCount = streakCount.coerceAtLeast(0),
  bestStreakCount = bestStreakCount.coerceAtLeast(0),
  lastCompletedDateString = lastCompletedDateString,
  pinned = pinned,
  isTemplate = isTemplate,
  archived = archived,
  privateItem = privateItem,
  ownerMemberId = ownerMemberId,
  ownerMemberName = ownerMemberName,
  ownerUid = ownerUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName,
  updatedAtMillis = updatedAtMillis
)

fun HouseholdRoutine.toEntity(): HouseholdRoutineEntity = HouseholdRoutineEntity(
  id = id,
  title = title,
  description = description,
  timeBlock = timeBlock.name,
  scheduledTime = scheduledTime,
  recurrence = recurrence.name,
  daysOfWeekCsv = RoutineJsonCodec.encodeIntList(daysOfWeek),
  lastResetCycleKey = lastResetCycleKey,
  assignedMemberIdsJson = RoutineJsonCodec.encodeStringList(assignedMemberIds),
  assignedMemberNamesJson = RoutineJsonCodec.encodeStringList(assignedMemberNames),
  stepsJson = RoutineJsonCodec.encodeSteps(steps),
  gamificationEnabled = gamificationEnabled,
  pointsReward = pointsReward,
  requiresApproval = requiresApproval,
  approvalStatus = approvalStatus.name,
  approvedByName = approvedByName,
  approvalNote = approvalNote,
  streakCount = streakCount,
  bestStreakCount = bestStreakCount,
  lastCompletedDateString = lastCompletedDateString,
  pinned = pinned,
  isTemplate = isTemplate,
  archived = archived,
  privateItem = privateItem,
  ownerMemberId = ownerMemberId,
  ownerMemberName = ownerMemberName,
  ownerUid = ownerUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName,
  updatedAtMillis = updatedAtMillis
)

fun RoutineRunLogEntity.toDomain(): RoutineRunLog = RoutineRunLog(
  id = id,
  routineId = routineId,
  routineTitle = routineTitle,
  timeBlock = RoutineTimeBlock.fromNameOrDefault(timeBlock),
  cycleKey = cycleKey,
  completedStepCount = completedStepCount,
  totalStepCount = totalStepCount,
  completionPercent = completionPercent,
  durationSecondsSpent = durationSecondsSpent,
  completedByMemberId = completedByMemberId,
  completedByMemberName = completedByMemberName,
  pointsAwarded = pointsAwarded,
  approvalStatus = RoutineApprovalStatus.fromNameOrDefault(approvalStatus),
  approvedByName = approvedByName,
  notes = notes,
  privateItem = privateItem,
  ownerUid = ownerUid,
  timestampMillis = timestampMillis
)

fun RoutineRunLog.toEntity(): RoutineRunLogEntity = RoutineRunLogEntity(
  id = id,
  routineId = routineId,
  routineTitle = routineTitle,
  timeBlock = timeBlock.name,
  cycleKey = cycleKey,
  completedStepCount = completedStepCount,
  totalStepCount = totalStepCount,
  completionPercent = completionPercent,
  durationSecondsSpent = durationSecondsSpent,
  completedByMemberId = completedByMemberId,
  completedByMemberName = completedByMemberName,
  pointsAwarded = pointsAwarded,
  approvalStatus = approvalStatus.name,
  approvedByName = approvedByName,
  notes = notes,
  privateItem = privateItem,
  ownerUid = ownerUid,
  timestampMillis = timestampMillis
)
