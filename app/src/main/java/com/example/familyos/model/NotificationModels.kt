package com.example.familyos.model

import java.util.UUID

/**
 * Household space categories used for Android notification channel groups,
 * shade bundling, per-space device mutes, and Notification Center filtering.
 */
enum class NotificationSpaceKey(val displayName: String, val shortLabel: String) {
  KITCHEN("Kitchen & Meals", "Kitchen"),
  CALENDAR("Family Calendar", "Calendar"),
  CHORES("Household Chores", "Chores"),
  MAINTENANCE("Home Maintenance", "Maintenance"),
  WARDROBE("Wardrobe & Laundry", "Wardrobe"),
  BODY_CARE("Body Care Rituals", "Body Care"),
  LIBRARY_GROWTH("Library & Study", "Library"),
  RELATIONSHIPS("Relationships & Care", "Relationships"),
  BUDGET("Household & Gift Budget", "Budget"),
  FINANCE("Finance & Bills", "Finance"),
  FINANCE_FORESIGHT("Finance Foresight", "Foresight"),
  HOME_BANK("Home Bank Jars", "Home Bank"),
  DAILY_BRIEFING("Daily & Weekly Briefings", "Briefings"),
  HOUSEHOLD_SYNC("Household Live Updates", "Household")
}

/**
 * Underlying domain object represented by a delivered or deferred notification.
 * Enables direct notification shade actions (Mark Done, Mark Paid, Approve Transfer, Snooze, Open).
 */
enum class NotificationEntityType(val displayName: String) {
  MEAL("Meal"),
  CHORE("Chore"),
  BODY_ROUTINE("Body Routine"),
  INVENTORY("Pantry Item"),
  GROCERY("Grocery Trip"),
  WARDROBE("Wardrobe"),
  CALENDAR_EVENT("Calendar Event"),
  MAINTENANCE_TASK("Home Maintenance"),
  RELATIONSHIP_MILESTONE("Relationship Milestone"),
  STUDY_SESSION("Study Session"),
  LIBRARY_BOOK("Library Book"),
  BUDGET_ALERT("Budget Warning"),
  FINANCE_BILL("Recurring Bill"),
  FINANCE_CARD("Credit Card"),
  FINANCE_FORESIGHT("Finance Foresight"),
  HOME_BANK_TRANSFER("Home Bank Transfer"),
  DAILY_BRIEFING("Daily Briefing"),
  EMAIL_DIGEST("Weekly Email Digest"),
  ACTIVITY("Household Update"),
  TEST("Test Alert")
}

/**
 * Lifecycle state of an entry in the local Notification Center inbox.
 */
enum class NotificationActionStatus(val displayName: String) {
  DELIVERED("Delivered"),
  DEFERRED_QUIET_HOURS("Quiet Hours"),
  SNOOZED("Snoozed"),
  COMPLETED_FROM_SHADE("Done"),
  DISMISSED("Dismissed")
}

/**
 * Device-local notification inbox record persisted in Room (`notification_records`).
 */
data class NotificationInboxRecord(
  val id: String = "notif_${UUID.randomUUID()}",
  val androidNotificationId: Int,
  val channelId: String,
  val spaceKey: NotificationSpaceKey,
  val title: String,
  val body: String,
  val deepLinkUri: String,
  val entityType: NotificationEntityType = NotificationEntityType.ACTIVITY,
  val entityId: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
  val isRead: Boolean = false,
  val actionStatus: NotificationActionStatus = NotificationActionStatus.DELIVERED,
  val snoozedUntilMillis: Long = 0L,
  val isUrgent: Boolean = false
)

/**
 * Device-local notification preferences persisted in DataStore so quiet hours,
 * "My Tasks Only" filtering, briefing schedule, per-space mutes, and Finance Foresight
 * custom alert thresholds stay personal to this phone.
 */
data class DeviceNotificationPreferences(
  val quietHoursEnabled: Boolean = true,
  val quietHoursStart: String = "22:00",
  val quietHoursEnd: String = "07:00",
  val allowUrgentDuringQuietHours: Boolean = true,
  val allowFinanceUrgentDuringQuietHours: Boolean = true,
  val myTasksOnlyOnDevice: Boolean = false,
  val activeFilterMemberId: String = "",
  val activeFilterMemberName: String = "",
  val defaultSnoozeMinutes: Int = 15,
  val kitchenAlertsEnabled: Boolean = true,
  val calendarAlertsEnabled: Boolean = true,
  val choreAlertsEnabled: Boolean = true,
  val maintenanceAlertsEnabled: Boolean = true,
  val wardrobeAlertsEnabled: Boolean = true,
  val bodyCareAlertsEnabled: Boolean = true,
  val libraryGrowthAlertsEnabled: Boolean = true,
  val relationshipAlertsEnabled: Boolean = true,
  val budgetAlertsEnabled: Boolean = true,
  val financeBillsAlertsEnabled: Boolean = true,
  val financeForesightAlertsEnabled: Boolean = true,
  val homeBankAlertsEnabled: Boolean = true,
  val dailyBriefingAlertsEnabled: Boolean = true,
  val householdUpdatesEnabled: Boolean = true,
  val morningBriefingEnabled: Boolean = false,
  val morningBriefingTime: String = "07:30",
  val eveningBriefingEnabled: Boolean = false,
  val eveningBriefingTime: String = "19:30",
  val includeFinancePulseInBriefing: Boolean = true,
  val weeklyEmailReminderEnabled: Boolean = false,
  val weeklyEmailReminderDay: String = "Sunday",
  val weeklyEmailReminderTime: String = "18:00",
  val lowCashFloorThresholdCents: Long = 50_000L,
  val creditUtilizationAlertPercent: Int = 30,
  val emergencyRunwayAlertMonths: Float = 3.0f,
  val billSpikeMultiplier: Float = 1.5f,
  val billDueLeadDays: Int = 3
)

/**
 * Live status of a single Android NotificationChannel queried from NotificationManager.
 */
data class NotificationChannelStatusInfo(
  val channelId: String,
  val groupId: String,
  val spaceKey: NotificationSpaceKey,
  val title: String,
  val description: String,
  val isEnabledInOs: Boolean,
  val importanceLabel: String
)

/**
 * Aggregated health snapshot of Android notification permissions, exact alarm capability,
 * Quiet Hours state, and per-channel OS status.
 */
data class NotificationSystemHealth(
  val hasNotificationPermission: Boolean,
  val areSystemNotificationsEnabled: Boolean,
  val canScheduleExactAlarms: Boolean,
  val isCurrentlyInQuietHours: Boolean,
  val quietHoursWindowLabel: String,
  val channels: List<NotificationChannelStatusInfo>,
  val armedAlarmsSummary: String = ""
)
