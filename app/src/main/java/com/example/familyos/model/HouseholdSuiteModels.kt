package com.example.familyos.model

import java.util.UUID

enum class MaintenanceSystemCategory(
  val displayName: String,
  val shortLabel: String,
  val colorHex: Long
) {
  HVAC("HVAC & Air", "HVAC", 0xFF4A66F5),
  PLUMBING("Plumbing & Water", "Plumbing", 0xFF0EA5E9),
  ROOF_GUTTERS("Roof & Gutters", "Roof", 0xFF8B5CF6),
  APPLIANCES("Appliances", "Appliances", 0xFF10B981),
  SAFETY("Safety & Detectors", "Safety", 0xFFEF4444),
  YARD_SEASONAL("Yard & Seasonal", "Seasonal", 0xFFF59E0B),
  GENERAL("General Upkeep", "General", 0xFF6366F1)
}

enum class MaintenanceScheduleType(val displayName: String) {
  TODAY("Today"),
  WEEKLY("Weekly"),
  SEASONAL("Seasonal"),
  ONE_TIME("One-Time")
}

enum class MaintenanceTaskStatus(val displayName: String) {
  SCHEDULED("Scheduled"),
  DUE_SOON("Due Soon"),
  OVERDUE("Overdue"),
  COMPLETED("Completed")
}

enum class MaintenanceHealthStatus(val displayName: String) {
  GOOD("Good"),
  DUE_SOON("Due Soon"),
  NEEDS_ATTENTION("Attention")
}

data class MaintenanceTask(
  val id: String = "maint_${UUID.randomUUID()}",
  val title: String,
  val systemCategory: MaintenanceSystemCategory = MaintenanceSystemCategory.GENERAL,
  val scheduleType: MaintenanceScheduleType = MaintenanceScheduleType.SEASONAL,
  val dueDateString: String,
  val status: MaintenanceTaskStatus = MaintenanceTaskStatus.SCHEDULED,
  val assignedMemberId: String = "",
  val assignedMemberName: String = "",
  val estimatedCostCents: Int = 0,
  val notes: String = "",
  val checklistPinned: Boolean = false,
  val completedAtMillis: Long = 0L,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

data class MaintenanceServiceLog(
  val id: String = "mlog_${UUID.randomUUID()}",
  val taskId: String = "",
  val systemCategory: MaintenanceSystemCategory = MaintenanceSystemCategory.HVAC,
  val title: String,
  val serviceDateString: String,
  val itemCount: Int = 1,
  val costCents: Int = 0,
  val providerOrNotes: String = "",
  val healthStatus: MaintenanceHealthStatus = MaintenanceHealthStatus.GOOD,
  val performedByMemberName: String = "",
  val isExternalWorkerVisit: Boolean = false,
  val workerName: String = "",
  val companyName: String = "",
  val visitType: String = "Repair", // "Repair" vs "Routine Check"
  val problemReported: String = "",
  val isProblemSolved: Boolean = true,
  val promisedCallbackDateString: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

data class HouseholdNote(
  val id: String = "hnote_${UUID.randomUUID()}",
  val title: String,
  val body: String = "",
  val dueLabel: String = "",
  val pinned: Boolean = false,
  val completed: Boolean = false,
  val authorMemberName: String = "",
  val timestampMillis: Long = System.currentTimeMillis(),
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

enum class CalendarEventCategory(val displayName: String, val defaultColorKey: String) {
  FAMILY("Family Event", "indigo"),
  APPOINTMENT("Appointment", "rose"),
  TASK("Household Task", "emerald"),
  REMINDER("Reminder", "amber")
}

data class FamilyCalendarEvent(
  val id: String = "cal_${UUID.randomUUID()}",
  val title: String,
  val dateString: String,
  val startTime: String = "09:00",
  val endTime: String = "10:00",
  val allDay: Boolean = false,
  val eventCategory: CalendarEventCategory = CalendarEventCategory.FAMILY,
  val memberIds: List<String> = emptyList(),
  val memberNames: List<String> = emptyList(),
  val locationOrNote: String = "",
  val weatherTag: String = "",
  val colorKey: String = "indigo",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)
