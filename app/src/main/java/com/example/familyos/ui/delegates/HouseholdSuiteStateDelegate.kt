package com.example.familyos.ui.delegates

import com.example.familyos.data.remote.HouseholdWorkspaceSyncRepository
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.HouseholdNote
import com.example.familyos.model.MaintenanceServiceLog
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Modular state-holder delegate for the Household Suite domains:
 * Home Maintenance tasks, service logs & external worker visits, household notes,
 * and family calendar events.
 */
class HouseholdSuiteStateDelegate(
  private val scope: CoroutineScope,
  private val repository: MealPlanningRepository,
  private val workspaceSyncRepo: HouseholdWorkspaceSyncRepository,
  private val currentActorAttribution: () -> Triple<String, String, String>,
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

  val maintenanceTasks: StateFlow<List<MaintenanceTask>> =
    repository.allMaintenanceTasks
      .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val maintenanceServiceLogs: StateFlow<List<MaintenanceServiceLog>> =
    repository.allMaintenanceServiceLogs
      .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val householdNotes: StateFlow<List<HouseholdNote>> =
    repository.allHouseholdNotes
      .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val calendarEvents: StateFlow<List<FamilyCalendarEvent>> =
    repository.allCalendarEvents
      .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  fun saveMaintenanceTask(task: MaintenanceTask) {
    val (uid, memberId, actorName) = currentActorAttribution()
    val enriched = task.copy(
      createdByUid = task.createdByUid.ifBlank { uid },
      createdByMemberId = task.createdByMemberId.ifBlank { memberId },
      createdByName = task.createdByName.ifBlank { actorName }
    )
    scope.launch {
      repository.saveMaintenanceTask(enriched)
      launchCloudSync(
        listOf("MAINTENANCE_TASK" to enriched.id),
        ActivityCategory.HOUSEHOLD,
        ActivityAction.UPDATED,
        "Saved maintenance task '${enriched.title}'",
        "familyos://today"
      ) { hid, uids ->
        workspaceSyncRepo.upsertMaintenanceTask(hid, enriched, uids).getOrThrow()
      }
      showBanner("Saved '${enriched.title}' to Home Maintenance.")
    }
  }

  fun toggleMaintenanceTaskComplete(task: MaintenanceTask) {
    val isNowDone = task.status != MaintenanceTaskStatus.COMPLETED
    val updated = task.copy(
      status = if (isNowDone) MaintenanceTaskStatus.COMPLETED else MaintenanceTaskStatus.SCHEDULED,
      completedAtMillis = if (isNowDone) System.currentTimeMillis() else 0L
    )
    scope.launch {
      repository.saveMaintenanceTask(updated)
      launchCloudSync(
        listOf("MAINTENANCE_TASK" to updated.id),
        ActivityCategory.HOUSEHOLD,
        if (isNowDone) ActivityAction.COMPLETED else ActivityAction.UPDATED,
        if (isNowDone) "Completed maintenance '${updated.title}'" else "Reopened '${updated.title}'",
        "familyos://today"
      ) { hid, uids ->
        workspaceSyncRepo.upsertMaintenanceTask(hid, updated, uids).getOrThrow()
      }
      showBanner(if (isNowDone) "Completed '${updated.title}'." else "Reopened '${updated.title}'.")
    }
  }

  fun deleteMaintenanceTask(taskId: String) {
    scope.launch {
      repository.deleteMaintenanceTask(taskId)
      launchCloudSync(
        listOf("MAINTENANCE_TASK" to taskId),
        ActivityCategory.HOUSEHOLD,
        ActivityAction.DELETED,
        "Removed a home maintenance task",
        "familyos://today"
      ) { hid, _ ->
        workspaceSyncRepo.deleteMaintenanceTask(hid, taskId).getOrThrow()
      }
      showBanner("Maintenance task removed.")
    }
  }

  fun saveMaintenanceServiceLog(log: MaintenanceServiceLog) {
    val (uid, memberId, actorName) = currentActorAttribution()
    val enriched = log.copy(
      performedByMemberName = log.performedByMemberName.ifBlank { actorName },
      createdByUid = log.createdByUid.ifBlank { uid },
      createdByMemberId = log.createdByMemberId.ifBlank { memberId },
      createdByName = log.createdByName.ifBlank { actorName }
    )
    scope.launch {
      repository.saveMaintenanceServiceLog(enriched)
      launchCloudSync(
        listOf("MAINTENANCE_SERVICE_LOG" to enriched.id),
        ActivityCategory.HOUSEHOLD,
        ActivityAction.ADDED,
        "Logged ${enriched.systemCategory.shortLabel} service '${enriched.title}'",
        "familyos://today"
      ) { hid, uids ->
        workspaceSyncRepo.upsertMaintenanceServiceLog(hid, enriched, uids).getOrThrow()
      }
      showBanner("Logged service record '${enriched.title}'.")
    }
  }

  fun deleteMaintenanceServiceLog(logId: String) {
    scope.launch {
      repository.deleteMaintenanceServiceLog(logId)
      launchCloudSync(
        listOf("MAINTENANCE_SERVICE_LOG" to logId),
        ActivityCategory.HOUSEHOLD,
        ActivityAction.DELETED,
        "Deleted a service log entry",
        "familyos://today"
      ) { hid, _ ->
        workspaceSyncRepo.deleteMaintenanceServiceLog(hid, logId).getOrThrow()
      }
      showBanner("Service log deleted.")
    }
  }

  fun saveHouseholdNote(note: HouseholdNote) {
    val (uid, memberId, actorName) = currentActorAttribution()
    val enriched = note.copy(
      authorMemberName = note.authorMemberName.ifBlank { actorName },
      createdByUid = note.createdByUid.ifBlank { uid },
      createdByMemberId = note.createdByMemberId.ifBlank { memberId },
      createdByName = note.createdByName.ifBlank { actorName }
    )
    scope.launch {
      repository.saveHouseholdNote(enriched)
      launchCloudSync(
        listOf("HOUSEHOLD_NOTE" to enriched.id),
        ActivityCategory.HOUSEHOLD,
        ActivityAction.ADDED,
        "Posted household note '${enriched.title}'",
        "familyos://today"
      ) { hid, uids ->
        workspaceSyncRepo.upsertHouseholdNote(hid, enriched, uids).getOrThrow()
      }
      showBanner("Saved note '${enriched.title}'.")
    }
  }

  fun toggleHouseholdNoteComplete(note: HouseholdNote) {
    val updated = note.copy(completed = !note.completed)
    scope.launch {
      repository.saveHouseholdNote(updated)
      launchCloudSync(
        listOf("HOUSEHOLD_NOTE" to updated.id),
        null,
        ActivityAction.UPDATED,
        null,
        null
      ) { hid, uids ->
        workspaceSyncRepo.upsertHouseholdNote(hid, updated, uids).getOrThrow()
      }
    }
  }

  fun deleteHouseholdNote(noteId: String) {
    scope.launch {
      repository.deleteHouseholdNote(noteId)
      launchCloudSync(
        listOf("HOUSEHOLD_NOTE" to noteId),
        null,
        ActivityAction.DELETED,
        null,
        null
      ) { hid, _ ->
        workspaceSyncRepo.deleteHouseholdNote(hid, noteId).getOrThrow()
      }
      showBanner("Household note removed.")
    }
  }

  fun saveCalendarEvent(event: FamilyCalendarEvent) {
    val (uid, memberId, actorName) = currentActorAttribution()
    val enriched = event.copy(
      createdByUid = event.createdByUid.ifBlank { uid },
      createdByMemberId = event.createdByMemberId.ifBlank { memberId },
      createdByName = event.createdByName.ifBlank { actorName }
    )
    scope.launch {
      repository.saveCalendarEvent(enriched)
      launchCloudSync(
        listOf("CALENDAR_EVENT" to enriched.id),
        ActivityCategory.HOUSEHOLD,
        ActivityAction.ADDED,
        "Scheduled '${enriched.title}' on ${enriched.dateString}",
        "familyos://reminders"
      ) { hid, uids ->
        workspaceSyncRepo.upsertCalendarEvent(hid, enriched, uids).getOrThrow()
      }
      showBanner("Scheduled '${enriched.title}'.")
    }
  }

  fun deleteCalendarEvent(eventId: String) {
    scope.launch {
      repository.deleteCalendarEvent(eventId)
      launchCloudSync(
        listOf("CALENDAR_EVENT" to eventId),
        ActivityCategory.HOUSEHOLD,
        ActivityAction.DELETED,
        "Removed a family calendar event",
        "familyos://reminders"
      ) { hid, _ ->
        workspaceSyncRepo.deleteCalendarEvent(hid, eventId).getOrThrow()
      }
      showBanner("Calendar event removed.")
    }
  }
}
