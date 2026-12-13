package com.example.familyos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.familyos.model.ChecklistApprovalStatus
import com.example.familyos.model.ChecklistCategory
import com.example.familyos.model.ChecklistJsonCodec
import com.example.familyos.model.ChecklistLinkedSpace
import com.example.familyos.model.ChecklistRecurrence
import com.example.familyos.model.ChecklistRunLog
import com.example.familyos.model.HouseholdChecklist

@Entity(
  tableName = "checklists",
  indices = [
    Index(value = ["category"]),
    Index(value = ["isTemplate"]),
    Index(value = ["archived"]),
    Index(value = ["updatedAtMillis"])
  ]
)
data class HouseholdChecklistEntity(
  @PrimaryKey val id: String,
  val title: String,
  val description: String = "",
  val category: String = ChecklistCategory.CUSTOM.name,
  val linkedSpace: String = ChecklistLinkedSpace.NONE.name,
  val pinned: Boolean = false,
  val isTemplate: Boolean = false,
  val archived: Boolean = false,
  val privateItem: Boolean = false,
  val ownerMemberId: String = "",
  val ownerMemberName: String = "",
  val ownerUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = "",
  val recurrence: String = ChecklistRecurrence.ONE_TIME.name,
  val resetDaysCsv: String = "",
  val resetTime: String = "06:00",
  val lastResetCycleKey: String = "",
  val gamificationEnabled: Boolean = false,
  val pointsReward: Int = 15,
  val streakCount: Int = 0,
  val bestStreakCount: Int = 0,
  val lastCompletedDateString: String = "",
  val requiresApproval: Boolean = false,
  val approvalStatus: String = ChecklistApprovalStatus.NONE.name,
  val approvedByName: String = "",
  val approvalNote: String = "",
  val sectionsJson: String = "[]",
  val itemsJson: String = "[]",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "checklist_runs",
  indices = [
    Index(value = ["checklistId"]),
    Index(value = ["timestampMillis"])
  ]
)
data class ChecklistRunLogEntity(
  @PrimaryKey val id: String,
  val checklistId: String,
  val checklistTitle: String,
  val category: String = ChecklistCategory.CUSTOM.name,
  val cycleKey: String = "",
  val completedItemCount: Int = 0,
  val totalItemCount: Int = 0,
  val completionPercent: Int = 0,
  val completedByMemberId: String = "",
  val completedByMemberName: String = "",
  val pointsAwarded: Int = 0,
  val approvalStatus: String = ChecklistApprovalStatus.NONE.name,
  val approvedByName: String = "",
  val notes: String = "",
  val privateItem: Boolean = false,
  val ownerUid: String = "",
  val timestampMillis: Long = System.currentTimeMillis()
)

fun HouseholdChecklistEntity.toDomain(): HouseholdChecklist = HouseholdChecklist(
  id = id,
  title = title,
  description = description,
  category = ChecklistCategory.fromNameOrDefault(category),
  linkedSpace = ChecklistLinkedSpace.fromNameOrDefault(linkedSpace),
  pinned = pinned,
  isTemplate = isTemplate,
  archived = archived,
  privateItem = privateItem,
  ownerMemberId = ownerMemberId,
  ownerMemberName = ownerMemberName,
  ownerUid = ownerUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName,
  recurrence = ChecklistRecurrence.fromNameOrDefault(recurrence),
  resetDaysOfWeek = ChecklistJsonCodec.decodeIntList(resetDaysCsv),
  resetTime = resetTime.ifBlank { "06:00" },
  lastResetCycleKey = lastResetCycleKey,
  gamificationEnabled = gamificationEnabled,
  pointsReward = pointsReward.coerceIn(1, 5000),
  streakCount = streakCount.coerceAtLeast(0),
  bestStreakCount = bestStreakCount.coerceAtLeast(0),
  lastCompletedDateString = lastCompletedDateString,
  requiresApproval = requiresApproval,
  approvalStatus = ChecklistApprovalStatus.fromNameOrDefault(approvalStatus),
  approvedByName = approvedByName,
  approvalNote = approvalNote,
  sections = ChecklistJsonCodec.decodeSections(sectionsJson),
  items = ChecklistJsonCodec.decodeItems(itemsJson),
  updatedAtMillis = updatedAtMillis
)

fun HouseholdChecklist.toEntity(): HouseholdChecklistEntity = HouseholdChecklistEntity(
  id = id,
  title = title,
  description = description,
  category = category.name,
  linkedSpace = linkedSpace.name,
  pinned = pinned,
  isTemplate = isTemplate,
  archived = archived,
  privateItem = privateItem,
  ownerMemberId = ownerMemberId,
  ownerMemberName = ownerMemberName,
  ownerUid = ownerUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName,
  recurrence = recurrence.name,
  resetDaysCsv = ChecklistJsonCodec.encodeIntList(resetDaysOfWeek),
  resetTime = resetTime,
  lastResetCycleKey = lastResetCycleKey,
  gamificationEnabled = gamificationEnabled,
  pointsReward = pointsReward,
  streakCount = streakCount,
  bestStreakCount = bestStreakCount,
  lastCompletedDateString = lastCompletedDateString,
  requiresApproval = requiresApproval,
  approvalStatus = approvalStatus.name,
  approvedByName = approvedByName,
  approvalNote = approvalNote,
  sectionsJson = ChecklistJsonCodec.encodeSections(sections),
  itemsJson = ChecklistJsonCodec.encodeItems(items),
  updatedAtMillis = updatedAtMillis
)

fun ChecklistRunLogEntity.toDomain(): ChecklistRunLog = ChecklistRunLog(
  id = id,
  checklistId = checklistId,
  checklistTitle = checklistTitle,
  category = ChecklistCategory.fromNameOrDefault(category),
  cycleKey = cycleKey,
  completedItemCount = completedItemCount,
  totalItemCount = totalItemCount,
  completionPercent = completionPercent,
  completedByMemberId = completedByMemberId,
  completedByMemberName = completedByMemberName,
  pointsAwarded = pointsAwarded,
  approvalStatus = ChecklistApprovalStatus.fromNameOrDefault(approvalStatus),
  approvedByName = approvedByName,
  notes = notes,
  privateItem = privateItem,
  ownerUid = ownerUid,
  timestampMillis = timestampMillis
)

fun ChecklistRunLog.toEntity(): ChecklistRunLogEntity = ChecklistRunLogEntity(
  id = id,
  checklistId = checklistId,
  checklistTitle = checklistTitle,
  category = category.name,
  cycleKey = cycleKey,
  completedItemCount = completedItemCount,
  totalItemCount = totalItemCount,
  completionPercent = completionPercent,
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
