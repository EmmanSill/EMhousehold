package com.example.familyos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.familyos.model.CalendarEventCategory
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.HouseholdNote
import com.example.familyos.model.MaintenanceHealthStatus
import com.example.familyos.model.MaintenanceScheduleType
import com.example.familyos.model.MaintenanceServiceLog
import com.example.familyos.model.MaintenanceSystemCategory
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus

@Entity(
  tableName = "maintenance_tasks",
  indices = [
    Index(value = ["dueDateString"]),
    Index(value = ["status"]),
    Index(value = ["systemCategory"])
  ]
)
data class MaintenanceTaskEntity(
  @PrimaryKey val id: String,
  val title: String,
  val systemCategory: String,
  val scheduleType: String,
  val dueDateString: String,
  val status: String,
  val assignedMemberId: String,
  val assignedMemberName: String,
  val estimatedCostCents: Int,
  val notes: String,
  val checklistPinned: Boolean,
  val completedAtMillis: Long,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(
  tableName = "maintenance_service_logs",
  indices = [
    Index(value = ["systemCategory"]),
    Index(value = ["serviceDateString"])
  ]
)
data class MaintenanceServiceLogEntity(
  @PrimaryKey val id: String,
  val taskId: String,
  val systemCategory: String,
  val title: String,
  val serviceDateString: String,
  val itemCount: Int,
  val costCents: Int,
  val providerOrNotes: String,
  val healthStatus: String,
  val performedByMemberName: String,
  val isExternalWorkerVisit: Boolean = false,
  val workerName: String = "",
  val companyName: String = "",
  val visitType: String = "Repair",
  val problemReported: String = "",
  val isProblemSolved: Boolean = true,
  val promisedCallbackDateString: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(
  tableName = "household_notes",
  indices = [
    Index(value = ["timestampMillis"]),
    Index(value = ["pinned"])
  ]
)
data class HouseholdNoteEntity(
  @PrimaryKey val id: String,
  val title: String,
  val body: String,
  val dueLabel: String,
  val pinned: Boolean,
  val completed: Boolean,
  val authorMemberName: String,
  val timestampMillis: Long,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(
  tableName = "family_calendar_events",
  indices = [
    Index(value = ["dateString"]),
    Index(value = ["eventCategory"])
  ]
)
data class FamilyCalendarEventEntity(
  @PrimaryKey val id: String,
  val title: String,
  val dateString: String,
  val startTime: String,
  val endTime: String,
  val allDay: Boolean,
  val eventCategory: String,
  val memberIdsJson: String,
  val memberNamesJson: String,
  val locationOrNote: String,
  val weatherTag: String,
  val colorKey: String,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

fun MaintenanceTaskEntity.toModel(): MaintenanceTask = MaintenanceTask(
  id = id,
  title = title,
  systemCategory = MaintenanceSystemCategory.entries.firstOrNull { it.name == systemCategory }
    ?: MaintenanceSystemCategory.GENERAL,
  scheduleType = MaintenanceScheduleType.entries.firstOrNull { it.name == scheduleType }
    ?: MaintenanceScheduleType.SEASONAL,
  dueDateString = dueDateString,
  status = MaintenanceTaskStatus.entries.firstOrNull { it.name == status }
    ?: MaintenanceTaskStatus.SCHEDULED,
  assignedMemberId = assignedMemberId,
  assignedMemberName = assignedMemberName,
  estimatedCostCents = estimatedCostCents,
  notes = notes,
  checklistPinned = checklistPinned,
  completedAtMillis = completedAtMillis,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun MaintenanceTask.toEntity(): MaintenanceTaskEntity = MaintenanceTaskEntity(
  id = id,
  title = title,
  systemCategory = systemCategory.name,
  scheduleType = scheduleType.name,
  dueDateString = dueDateString,
  status = status.name,
  assignedMemberId = assignedMemberId,
  assignedMemberName = assignedMemberName,
  estimatedCostCents = estimatedCostCents,
  notes = notes,
  checklistPinned = checklistPinned,
  completedAtMillis = completedAtMillis,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun MaintenanceServiceLogEntity.toModel(): MaintenanceServiceLog = MaintenanceServiceLog(
  id = id,
  taskId = taskId,
  systemCategory = MaintenanceSystemCategory.entries.firstOrNull { it.name == systemCategory }
    ?: MaintenanceSystemCategory.GENERAL,
  title = title,
  serviceDateString = serviceDateString,
  itemCount = itemCount,
  costCents = costCents,
  providerOrNotes = providerOrNotes,
  healthStatus = MaintenanceHealthStatus.entries.firstOrNull { it.name == healthStatus }
    ?: MaintenanceHealthStatus.GOOD,
  performedByMemberName = performedByMemberName,
  isExternalWorkerVisit = isExternalWorkerVisit,
  workerName = workerName,
  companyName = companyName,
  visitType = visitType,
  problemReported = problemReported,
  isProblemSolved = isProblemSolved,
  promisedCallbackDateString = promisedCallbackDateString,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun MaintenanceServiceLog.toEntity(): MaintenanceServiceLogEntity = MaintenanceServiceLogEntity(
  id = id,
  taskId = taskId,
  systemCategory = systemCategory.name,
  title = title,
  serviceDateString = serviceDateString,
  itemCount = itemCount,
  costCents = costCents,
  providerOrNotes = providerOrNotes,
  healthStatus = healthStatus.name,
  performedByMemberName = performedByMemberName,
  isExternalWorkerVisit = isExternalWorkerVisit,
  workerName = workerName,
  companyName = companyName,
  visitType = visitType,
  problemReported = problemReported,
  isProblemSolved = isProblemSolved,
  promisedCallbackDateString = promisedCallbackDateString,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun HouseholdNoteEntity.toModel(): HouseholdNote = HouseholdNote(
  id = id,
  title = title,
  body = body,
  dueLabel = dueLabel,
  pinned = pinned,
  completed = completed,
  authorMemberName = authorMemberName,
  timestampMillis = timestampMillis,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun HouseholdNote.toEntity(): HouseholdNoteEntity = HouseholdNoteEntity(
  id = id,
  title = title,
  body = body,
  dueLabel = dueLabel,
  pinned = pinned,
  completed = completed,
  authorMemberName = authorMemberName,
  timestampMillis = timestampMillis,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun FamilyCalendarEventEntity.toModel(): FamilyCalendarEvent = FamilyCalendarEvent(
  id = id,
  title = title,
  dateString = dateString,
  startTime = startTime,
  endTime = endTime,
  allDay = allDay,
  eventCategory = CalendarEventCategory.entries.firstOrNull { it.name == eventCategory }
    ?: CalendarEventCategory.FAMILY,
  memberIds = JsonHelper.jsonToStringList(memberIdsJson),
  memberNames = JsonHelper.jsonToStringList(memberNamesJson),
  locationOrNote = locationOrNote,
  weatherTag = weatherTag,
  colorKey = colorKey,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun FamilyCalendarEvent.toEntity(): FamilyCalendarEventEntity = FamilyCalendarEventEntity(
  id = id,
  title = title,
  dateString = dateString,
  startTime = startTime,
  endTime = endTime,
  allDay = allDay,
  eventCategory = eventCategory.name,
  memberIdsJson = JsonHelper.stringListToJson(memberIds),
  memberNamesJson = JsonHelper.stringListToJson(memberNames),
  locationOrNote = locationOrNote,
  weatherTag = weatherTag,
  colorKey = colorKey,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

@Entity(
  tableName = "local_accounts",
  indices = [
    Index(value = ["usernameNormalized"], unique = true)
  ]
)
data class LocalAccountEntity(
  @PrimaryKey val id: String,
  val usernameNormalized: String,
  val usernameDisplay: String,
  val displayName: String,
  val role: String,
  val isAdmin: Boolean,
  val linkedMemberId: String,
  val passwordSaltHex: String,
  val passwordHashHex: String,
  val createdAtMillis: Long,
  val lastSignedInMillis: Long,
  val avatarPhotoUri: String = ""
)

@Entity(
  tableName = "household_activity_events",
  indices = [
    Index(value = ["timestampMillis"])
  ]
)
data class HouseholdActivityEventEntity(
  @PrimaryKey val id: String,
  val userId: String,
  val householdId: String,
  val actorName: String,
  val entityCategory: String,
  val actionType: String,
  val summary: String,
  val deepLinkUri: String,
  val timestampMillis: Long
)

fun LocalAccountEntity.toSummary(): com.example.familyos.domain.LocalAccountSummary =
  com.example.familyos.domain.LocalAccountSummary(
    id = id,
    username = usernameDisplay,
    displayName = displayName,
    role = role,
    isAdmin = isAdmin,
    linkedMemberId = linkedMemberId,
    createdAtMillis = createdAtMillis,
    lastSignedInMillis = lastSignedInMillis,
    avatarPhotoUri = avatarPhotoUri
  )

fun HouseholdActivityEventEntity.toModel(): com.example.familyos.model.HouseholdActivityEvent =
  com.example.familyos.model.HouseholdActivityEvent(
    id = id,
    userId = userId,
    householdId = householdId,
    actorName = actorName,
    entityCategory = com.example.familyos.model.ActivityCategory.entries.firstOrNull {
      it.name == entityCategory
    } ?: com.example.familyos.model.ActivityCategory.HOUSEHOLD,
    actionType = com.example.familyos.model.ActivityAction.entries.firstOrNull {
      it.name == actionType
    } ?: com.example.familyos.model.ActivityAction.UPDATED,
    summary = summary,
    deepLinkUri = deepLinkUri,
    timestampMillis = timestampMillis
  )

fun com.example.familyos.model.HouseholdActivityEvent.toEntity(): HouseholdActivityEventEntity =
  HouseholdActivityEventEntity(
    id = id,
    userId = userId,
    householdId = householdId,
    actorName = actorName,
    entityCategory = entityCategory.name,
    actionType = actionType.name,
    summary = summary,
    deepLinkUri = deepLinkUri,
    timestampMillis = timestampMillis
  )

