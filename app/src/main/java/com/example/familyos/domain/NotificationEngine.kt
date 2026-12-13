package com.example.familyos.domain

import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.DeviceNotificationPreferences
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.NotificationSpaceKey
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.ProductExpiryState
import com.example.familyos.model.Recipe
import com.example.familyos.model.ReminderCategory
import com.example.familyos.model.ReminderSettings
import com.example.familyos.model.CreditCardAccount
import com.example.familyos.model.RecurringExpense
import com.example.familyos.model.ScheduledFinanceReminder
import com.example.familyos.model.ScheduledReminderItem
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.HouseholdRoutine
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.RelationshipMilestone
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.WardrobeItem
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface DeliveryDecision {
  data object DeliverNow : DeliveryDecision
  data class DeferUntil(val targetEpochMillis: Long, val reason: String) : DeliveryDecision
}

/**
 * Pure JVM evaluator for Quiet Hours windows (both overnight spans like 22:00 -> 07:00
 * and daytime spans like 13:00 -> 15:00), urgent alert bypass, and wake-time deferral.
 */
object QuietHoursEvaluator {

  fun parseHourMinute(timeStr: String, defaultHour: Int, defaultMinute: Int): Pair<Int, Int> {
    val parts = timeStr.trim().split(":")
    val hour = parts.getOrNull(0)?.trim()?.toIntOrNull()?.coerceIn(0, 23) ?: defaultHour
    val minute = parts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceIn(0, 59) ?: defaultMinute
    return hour to minute
  }

  fun isTimeInQuietHours(
    hour: Int,
    minute: Int,
    startStr: String,
    endStr: String
  ): Boolean {
    val (startH, startM) = parseHourMinute(startStr, 22, 0)
    val (endH, endM) = parseHourMinute(endStr, 7, 0)
    val currentTotal = hour.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59)
    val startTotal = startH * 60 + startM
    val endTotal = endH * 60 + endM
    if (startTotal == endTotal) return false
    return if (startTotal < endTotal) {
      // Same-day window (e.g., 13:00 -> 15:00)
      currentTotal in startTotal until endTotal
    } else {
      // Overnight window (e.g., 22:00 -> 07:00)
      currentTotal >= startTotal || currentTotal < endTotal
    }
  }

  fun isEpochInQuietHours(
    epochMillis: Long,
    prefs: DeviceNotificationPreferences
  ): Boolean {
    if (!prefs.quietHoursEnabled) return false
    val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
    return isTimeInQuietHours(
      hour = cal.get(Calendar.HOUR_OF_DAY),
      minute = cal.get(Calendar.MINUTE),
      startStr = prefs.quietHoursStart,
      endStr = prefs.quietHoursEnd
    )
  }

  fun computeQuietHoursEndEpochMillis(
    nowMillis: Long,
    endStr: String
  ): Long {
    val (endH, endM) = parseHourMinute(endStr, 7, 0)
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, endH)
      set(Calendar.MINUTE, endM)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    if (cal.timeInMillis <= nowMillis + 60_000L) {
      cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return cal.timeInMillis
  }

  fun evaluateDelivery(
    nowMillis: Long,
    prefs: DeviceNotificationPreferences,
    isUrgent: Boolean
  ): DeliveryDecision {
    if (!prefs.quietHoursEnabled) return DeliveryDecision.DeliverNow
    if (isUrgent && prefs.allowUrgentDuringQuietHours) return DeliveryDecision.DeliverNow
    if (!isEpochInQuietHours(nowMillis, prefs)) return DeliveryDecision.DeliverNow

    val resumeAt = computeQuietHoursEndEpochMillis(nowMillis, prefs.quietHoursEnd)
    return DeliveryDecision.DeferUntil(
      targetEpochMillis = resumeAt,
      reason = "Quiet Hours (${prefs.quietHoursStart}–${prefs.quietHoursEnd})"
    )
  }

  fun evaluateDeliveryForSpace(
    nowMillis: Long,
    prefs: DeviceNotificationPreferences,
    spaceKey: NotificationSpaceKey,
    isUrgent: Boolean
  ): DeliveryDecision {
    if (!prefs.quietHoursEnabled) return DeliveryDecision.DeliverNow
    val isFinanceSpace = spaceKey == NotificationSpaceKey.FINANCE ||
      spaceKey == NotificationSpaceKey.FINANCE_FORESIGHT ||
      spaceKey == NotificationSpaceKey.HOME_BANK
    val urgentAllowed = if (isFinanceSpace) {
      prefs.allowFinanceUrgentDuringQuietHours
    } else {
      prefs.allowUrgentDuringQuietHours
    }
    if (isUrgent && urgentAllowed) return DeliveryDecision.DeliverNow
    if (!isEpochInQuietHours(nowMillis, prefs)) return DeliveryDecision.DeliverNow

    val resumeAt = computeQuietHoursEndEpochMillis(nowMillis, prefs.quietHoursEnd)
    return DeliveryDecision.DeferUntil(
      targetEpochMillis = resumeAt,
      reason = "Quiet Hours (${prefs.quietHoursStart}–${prefs.quietHoursEnd})"
    )
  }
}

/**
 * Pure JVM scope filter controlling which household spaces and member tasks
 * fire alerts on the current device.
 */
object ScopeFilter {

  fun isSpaceEnabledOnDevice(
    space: NotificationSpaceKey,
    prefs: DeviceNotificationPreferences
  ): Boolean = when (space) {
    NotificationSpaceKey.KITCHEN -> prefs.kitchenAlertsEnabled
    NotificationSpaceKey.CALENDAR -> prefs.calendarAlertsEnabled
    NotificationSpaceKey.CHORES -> prefs.choreAlertsEnabled
    NotificationSpaceKey.MAINTENANCE -> prefs.maintenanceAlertsEnabled
    NotificationSpaceKey.WARDROBE -> prefs.wardrobeAlertsEnabled
    NotificationSpaceKey.BODY_CARE -> prefs.bodyCareAlertsEnabled
    NotificationSpaceKey.RELATIONSHIPS -> prefs.relationshipAlertsEnabled
    NotificationSpaceKey.BUDGET -> prefs.budgetAlertsEnabled
    NotificationSpaceKey.FINANCE -> prefs.financeBillsAlertsEnabled
    NotificationSpaceKey.FINANCE_FORESIGHT -> prefs.financeForesightAlertsEnabled
    NotificationSpaceKey.HOME_BANK -> prefs.homeBankAlertsEnabled
    NotificationSpaceKey.DAILY_BRIEFING -> prefs.dailyBriefingAlertsEnabled
    NotificationSpaceKey.HOUSEHOLD_SYNC -> prefs.householdUpdatesEnabled
    NotificationSpaceKey.LIBRARY_GROWTH -> prefs.libraryGrowthAlertsEnabled
  }

  fun shouldNotifyChore(
    chore: HouseholdChore,
    prefs: DeviceNotificationPreferences
  ): Boolean {
    if (chore.isDeleted) return false
    if (!prefs.choreAlertsEnabled) return false
    if (!prefs.myTasksOnlyOnDevice) return true
    val activeMemberId = prefs.activeFilterMemberId.trim()
    val activeMemberName = prefs.activeFilterMemberName.trim()
    if (activeMemberId.isBlank() && activeMemberName.isBlank()) return true

    // Open household chores with no specific assignee remain visible unless assigned elsewhere
    val assignees = chore.effectiveAssignedMemberIds
    val assigneeNames = chore.effectiveAssignedMemberNames
    if (assignees.isEmpty() && assigneeNames.isEmpty()) return true

    if (activeMemberId.isNotBlank() && ChoreEngine.isMemberAssignedToChore(chore, activeMemberId)) {
      return true
    }
    if (activeMemberName.isNotBlank() &&
      assigneeNames.any { it.equals(activeMemberName, ignoreCase = true) }
    ) {
      return true
    }
    return false
  }

  fun shouldNotifyBodyRoutine(
    routine: BodyCareRoutine,
    prefs: DeviceNotificationPreferences
  ): Boolean {
    if (!prefs.bodyCareAlertsEnabled) return false
    if (!prefs.myTasksOnlyOnDevice) return true
    val activeMemberId = prefs.activeFilterMemberId.trim()
    val activeMemberName = prefs.activeFilterMemberName.trim()
    if (activeMemberId.isBlank() && activeMemberName.isBlank()) return true
    if (routine.memberId.isBlank() && routine.memberName.isBlank()) return true
    if (activeMemberId.isNotBlank() && routine.memberId.equals(activeMemberId, ignoreCase = true)) {
      return true
    }
    if (activeMemberName.isNotBlank() && routine.memberName.equals(activeMemberName, ignoreCase = true)) {
      return true
    }
    return false
  }

  fun shouldNotifyMeal(
    meal: PlannedMeal,
    prefs: DeviceNotificationPreferences
  ): Boolean {
    if (!prefs.kitchenAlertsEnabled) return false
    if (!prefs.myTasksOnlyOnDevice) return true
    val activeMemberId = prefs.activeFilterMemberId.trim()
    if (activeMemberId.isBlank()) return true
    val assignedCook = meal.assignedMemberId.orEmpty().trim()
    if (assignedCook.isBlank()) return true
    return assignedCook.equals(activeMemberId, ignoreCase = true)
  }

  fun shouldNotifyCalendarEvent(
    event: FamilyCalendarEvent,
    prefs: DeviceNotificationPreferences
  ): Boolean {
    if (!prefs.calendarAlertsEnabled) return false
    if (!prefs.myTasksOnlyOnDevice) return true
    val activeMemberId = prefs.activeFilterMemberId.trim()
    val activeMemberName = prefs.activeFilterMemberName.trim()
    if (activeMemberId.isBlank() && activeMemberName.isBlank()) return true
    if (event.memberIds.isEmpty() && event.memberNames.isEmpty()) return true
    if (activeMemberId.isNotBlank() && event.memberIds.any { it.equals(activeMemberId, ignoreCase = true) }) {
      return true
    }
    if (activeMemberName.isNotBlank() && event.memberNames.any { it.equals(activeMemberName, ignoreCase = true) }) {
      return true
    }
    return false
  }

  fun shouldNotifyMaintenanceTask(
    task: MaintenanceTask,
    prefs: DeviceNotificationPreferences
  ): Boolean {
    if (task.status == MaintenanceTaskStatus.COMPLETED) return false
    if (!prefs.maintenanceAlertsEnabled) return false
    if (!prefs.myTasksOnlyOnDevice) return true
    val activeMemberId = prefs.activeFilterMemberId.trim()
    val activeMemberName = prefs.activeFilterMemberName.trim()
    if (activeMemberId.isBlank() && activeMemberName.isBlank()) return true
    if (task.assignedMemberId.isBlank() && task.assignedMemberName.isBlank()) return true
    if (activeMemberId.isNotBlank() && task.assignedMemberId.equals(activeMemberId, ignoreCase = true)) {
      return true
    }
    if (activeMemberName.isNotBlank() && task.assignedMemberName.equals(activeMemberName, ignoreCase = true)) {
      return true
    }
    return false
  }

  fun shouldNotifyHouseholdRoutine(
    routine: HouseholdRoutine,
    prefs: DeviceNotificationPreferences
  ): Boolean {
    if (routine.isTemplate || routine.archived || routine.isAllStepsComplete) return false
    if (!prefs.dailyBriefingAlertsEnabled && !prefs.choreAlertsEnabled) return false
    if (!prefs.myTasksOnlyOnDevice) return true
    val activeMemberId = prefs.activeFilterMemberId.trim()
    val activeMemberName = prefs.activeFilterMemberName.trim()
    if (activeMemberId.isBlank() && activeMemberName.isBlank()) return true
    if (routine.assignedMemberIds.isEmpty() && routine.assignedMemberNames.isEmpty()) return true
    if (activeMemberId.isNotBlank() && routine.assignedMemberIds.any { it.equals(activeMemberId, ignoreCase = true) }) {
      return true
    }
    if (activeMemberName.isNotBlank() && routine.assignedMemberNames.any { it.equals(activeMemberName, ignoreCase = true) }) {
      return true
    }
    return false
  }
}

/**
 * Pure JVM engine building the unified upcoming reminders queue across all household spaces
 * and mapping channels to space keys and display metadata.
 */
object NotificationEngine {

  fun spaceKeyForChannel(channelId: String): NotificationSpaceKey = when (channelId) {
    FamilyNotificationHelper.CHANNEL_MEAL_PREP,
    FamilyNotificationHelper.CHANNEL_EXPIRY_ALERTS,
    FamilyNotificationHelper.CHANNEL_GROCERY_TRIPS -> NotificationSpaceKey.KITCHEN
    FamilyNotificationHelper.CHANNEL_CALENDAR_EVENTS -> NotificationSpaceKey.CALENDAR
    FamilyNotificationHelper.CHANNEL_CHORE_REMINDERS -> NotificationSpaceKey.CHORES
    FamilyNotificationHelper.CHANNEL_HOME_MAINTENANCE -> NotificationSpaceKey.MAINTENANCE
    FamilyNotificationHelper.CHANNEL_WARDROBE_REMINDERS -> NotificationSpaceKey.WARDROBE
    FamilyNotificationHelper.CHANNEL_BODY_CARE_REMINDERS -> NotificationSpaceKey.BODY_CARE
    FamilyNotificationHelper.CHANNEL_RELATIONSHIP_CARE -> NotificationSpaceKey.RELATIONSHIPS
    FamilyNotificationHelper.CHANNEL_BUDGET_ALERTS -> NotificationSpaceKey.BUDGET
    FamilyNotificationHelper.CHANNEL_FINANCE_BILLS -> NotificationSpaceKey.FINANCE
    FamilyNotificationHelper.CHANNEL_FINANCE_FORESIGHT_URGENT -> NotificationSpaceKey.FINANCE_FORESIGHT
    FamilyNotificationHelper.CHANNEL_HOME_BANK_APPROVALS -> NotificationSpaceKey.HOME_BANK
    FamilyNotificationHelper.CHANNEL_DAILY_BRIEFING -> NotificationSpaceKey.DAILY_BRIEFING
    else -> NotificationSpaceKey.HOUSEHOLD_SYNC
  }

  fun formatSnoozeLabel(minutes: Int): String = when {
    minutes >= 60 && minutes % 60 == 0 -> "${minutes / 60}h"
    else -> "${minutes}m"
  }

  fun computeChoreDueEpochMillis(chore: HouseholdChore): Long {
    val cal = Calendar.getInstance()
    try {
      val dateParts = chore.dueDateString.split("-")
      if (dateParts.size == 3) {
        cal.set(Calendar.YEAR, dateParts[0].toInt())
        cal.set(Calendar.MONTH, dateParts[1].toInt() - 1)
        cal.set(Calendar.DAY_OF_MONTH, dateParts[2].toInt())
      }
    } catch (_: Exception) {}
    val (hour, minute) = QuietHoursEvaluator.parseHourMinute(chore.dueTime, 19, 30)
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
  }

  fun computeNextBodyRoutineEpochMillis(
    routine: BodyCareRoutine,
    nowMillis: Long = System.currentTimeMillis()
  ): Long {
    val (hour, minute) = QuietHoursEvaluator.parseHourMinute(routine.reminderTime, 8, 0)
    for (dayOffset in 0..7) {
      val candidate = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, dayOffset)
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
      val dayCode = when (candidate.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> "MON"
        Calendar.TUESDAY -> "TUE"
        Calendar.WEDNESDAY -> "WED"
        Calendar.THURSDAY -> "THU"
        Calendar.FRIDAY -> "FRI"
        Calendar.SATURDAY -> "SAT"
        else -> "SUN"
      }
      if (WardrobeBodyCareEngine.isRoutineScheduledForDayCode(routine, dayCode) &&
        candidate.timeInMillis > nowMillis + 10_000L
      ) {
        return candidate.timeInMillis
      }
    }
    return nowMillis + 24L * 60L * 60L * 1000L
  }

  fun computeMaintenanceDueEpochMillis(task: MaintenanceTask): Long {
    val cal = Calendar.getInstance()
    try {
      val dateParts = task.dueDateString.split("-")
      if (dateParts.size == 3) {
        cal.set(Calendar.YEAR, dateParts[0].toInt())
        cal.set(Calendar.MONTH, dateParts[1].toInt() - 1)
        cal.set(Calendar.DAY_OF_MONTH, dateParts[2].toInt())
      }
    } catch (_: Exception) {}
    cal.set(Calendar.HOUR_OF_DAY, 9)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
  }

  fun computeNextDailyTimeEpochMillis(
    timeStr: String,
    nowMillis: Long = System.currentTimeMillis()
  ): Long {
    val (hour, minute) = QuietHoursEvaluator.parseHourMinute(timeStr, 7, 30)
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    if (cal.timeInMillis <= nowMillis + 15_000L) {
      cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return cal.timeInMillis
  }

  fun computeNextWeeklyTimeEpochMillis(
    dayName: String,
    timeStr: String,
    nowMillis: Long = System.currentTimeMillis()
  ): Long {
    val targetDow = when (dayName.lowercase(Locale.US).take(3)) {
      "sun" -> Calendar.SUNDAY
      "mon" -> Calendar.MONDAY
      "tue" -> Calendar.TUESDAY
      "wed" -> Calendar.WEDNESDAY
      "thu" -> Calendar.THURSDAY
      "fri" -> Calendar.FRIDAY
      else -> Calendar.SATURDAY
    }
    val (hour, minute) = QuietHoursEvaluator.parseHourMinute(timeStr, 18, 0)
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    var guard = 0
    while ((cal.get(Calendar.DAY_OF_WEEK) != targetDow || cal.timeInMillis <= nowMillis + 15_000L) && guard < 8) {
      cal.add(Calendar.DAY_OF_YEAR, 1)
      guard++
    }
    return cal.timeInMillis
  }

  fun computeNextHouseholdRoutineEpochMillis(
    routine: HouseholdRoutine,
    nowMillis: Long = System.currentTimeMillis()
  ): Long {
    val (hour, minute) = QuietHoursEvaluator.parseHourMinute(routine.scheduledTime, 7, 30)
    val startDate = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    for (offset in 0L..7L) {
      val date = startDate.plusDays(offset)
      if (!RoutineEngine.isScheduledForDate(routine, date)) continue
      val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, date.year)
        set(Calendar.MONTH, date.monthValue - 1)
        set(Calendar.DAY_OF_MONTH, date.dayOfMonth)
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
      if (cal.timeInMillis >= nowMillis - 30 * 60_000L) {
        return cal.timeInMillis
      }
    }
    return computeNextDailyTimeEpochMillis(routine.scheduledTime, nowMillis)
  }

  fun buildDailyBriefingSummaryText(
    todayDateStr: String,
    plannedMeals: List<PlannedMeal>,
    recipesMap: Map<String, Recipe>,
    calendarEvents: List<FamilyCalendarEvent>,
    chores: List<HouseholdChore>,
    maintenanceTasks: List<MaintenanceTask>,
    upcomingRelationshipsCount: Int = 0,
    financeDueSoonBillsCount: Int = 0,
    pendingHomeBankTransfersCount: Int = 0,
    foresightCriticalWarningsCount: Int = 0
  ): String {
    val todayEvents = calendarEvents.filter { it.dateString == todayDateStr }
    val todayMeals = plannedMeals.filter { it.dateString == todayDateStr }
    val pendingChores = chores.filter { !it.isDeleted && it.status == ChoreStatus.PENDING && it.dueDateString <= todayDateStr }
    val dueMaint = maintenanceTasks.filter { it.status != MaintenanceTaskStatus.COMPLETED && it.dueDateString <= todayDateStr }
    val parts = mutableListOf<String>()
    if (todayEvents.isNotEmpty()) parts.add("${todayEvents.size} calendar event(s)")
    if (todayMeals.isNotEmpty()) {
      val dinner = todayMeals.firstOrNull { it.mealType.name == "DINNER" } ?: todayMeals.first()
      val dinnerName = dinner.customTitle.ifBlank { dinner.recipeId?.let { recipesMap[it]?.title } ?: "Meal" }
      parts.add("${todayMeals.size} meal(s) incl. $dinnerName")
    }
    if (pendingChores.isNotEmpty()) parts.add("${pendingChores.size} chore(s)")
    if (dueMaint.isNotEmpty()) parts.add("${dueMaint.size} home upkeep task(s)")
    if (upcomingRelationshipsCount > 0) parts.add("$upcomingRelationshipsCount family date(s) soon")
    if (financeDueSoonBillsCount > 0) parts.add("$financeDueSoonBillsCount bill(s) due soon")
    if (pendingHomeBankTransfersCount > 0) parts.add("$pendingHomeBankTransfersCount Home Bank approval(s)")
    if (foresightCriticalWarningsCount > 0) parts.add("$foresightCriticalWarningsCount foresight alert(s)")
    return if (parts.isEmpty()) {
      "A calm day ahead — tap to review today's FamilyOS schedule."
    } else {
      "Today: ${parts.joinToString(" • ")}."
    }
  }

  fun buildUnifiedUpcomingQueue(
    plannedMeals: List<PlannedMeal>,
    recipesMap: Map<String, Recipe>,
    inventory: List<InventoryItem>,
    groceryItems: List<GroceryItem>,
    chores: List<HouseholdChore>,
    wardrobeItems: List<WardrobeItem>,
    bodyCareRoutines: List<BodyCareRoutine>,
    bodyCareProducts: List<BodyCareProduct>,
    reminderSettings: ReminderSettings,
    devicePrefs: DeviceNotificationPreferences,
    bodyCareExpiryWarningDays: Int = 30,
    nowMillis: Long = System.currentTimeMillis(),
    relationshipPeople: List<RelationshipPerson> = emptyList(),
    relationshipMilestones: List<RelationshipMilestone> = emptyList(),
    externalContacts: List<ExternalContact> = emptyList(),
    annualGiftBudgetCents: Int = 120000,
    currencySymbol: String = "$",
    calendarEvents: List<FamilyCalendarEvent> = emptyList(),
    maintenanceTasks: List<MaintenanceTask> = emptyList(),
    foodBudget: FoodBudget? = null,
    weeklyFoodSpendCents: Int = 0,
    annualGiftSpendCents: Int = 0,
    householdRoutines: List<HouseholdRoutine> = emptyList(),
    financeExpenses: List<RecurringExpense> = emptyList(),
    financeCreditCards: List<CreditCardAccount> = emptyList(),
    financeReminders: List<ScheduledFinanceReminder> = emptyList(),
    pendingHomeBankTransfers: List<com.example.familyos.model.HomeBankTransferRequest> = emptyList(),
    foresightWarnings: List<com.example.familyos.finance.domain.ForesightWarningItem> = emptyList()
  ): List<ScheduledReminderItem> {
    val queue = mutableListOf<ScheduledReminderItem>()
    val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val timeFmt = SimpleDateFormat("HH:mm", Locale.US)
    val todayStr = dateFmt.format(Date(nowMillis))

    // 1. Kitchen: Meal Prep & Cooking
    if (reminderSettings.mealRemindersEnabled && devicePrefs.kitchenAlertsEnabled) {
      plannedMeals
        .filter { it.reminderEnabled && ScopeFilter.shouldNotifyMeal(it, devicePrefs) }
        .forEach { meal ->
          val recipe = meal.recipeId?.let { recipesMap[it] }
          val timing = GoogleCalendarConnector.calculateMealTiming(
            meal = meal,
            recipe = recipe,
            fallbackLeadMinutes = reminderSettings.defaultMealLeadMinutes
          )
          val mealTitle = meal.customTitle.ifBlank { recipe?.title ?: "Family Meal" }
          queue.add(
            ScheduledReminderItem(
              id = "rem_meal_${meal.id}",
              category = ReminderCategory.MEAL_PREP,
              title = "${meal.mealType.displayName}: $mealTitle",
              subtitle = "Serving ${timing.servingTimeFormatted} • Prep starts ${timing.prepStartTimeFormatted} (${timing.totalPrepAndCookMinutes}m)",
              triggerTimeLabel = "${meal.dateString} at ${timing.reminderTimeFormatted} (${timing.leadMinutes}m lead)",
              triggerEpochMillis = timing.reminderEpochMillis,
              leadMinutes = timing.leadMinutes,
              mealId = meal.id,
              recipeId = meal.recipeId,
              isSyncedToCalendar = meal.syncedToGoogleCalendar,
              deepLinkUri = GoogleCalendarConnector.buildMealCookbookDeepLink(recipe),
              usesExactAlarm = true,
              spaceKey = NotificationSpaceKey.KITCHEN
            )
          )
        }
    }

    // 2. Kitchen: Expiring Pantry & Fridge Items
    if (reminderSettings.expiryAlertsEnabled && devicePrefs.kitchenAlertsEnabled) {
      val expiring = GoogleCalendarConnector.findExpiringInventoryItems(
        inventory = inventory,
        warningHours = reminderSettings.expiryWarningHours
      )
      expiring.forEach { item ->
        queue.add(
          ScheduledReminderItem(
            id = "rem_exp_${item.id}",
            category = ReminderCategory.EXPIRING_INGREDIENT,
            title = "Expires Soon: ${item.name}",
            subtitle = "${UnitConverter.formatQuantity(item.quantity)} ${item.unit} in ${item.location.displayName} • Expires ${item.expirationDate}",
            triggerTimeLabel = "Digest window • ${reminderSettings.expiryWarningHours}h lead",
            triggerEpochMillis = nowMillis + 5 * 60_000L,
            leadMinutes = reminderSettings.expiryWarningHours * 60,
            inventoryItemId = item.id,
            deepLinkUri = "familyos://inventory",
            usesExactAlarm = false,
            spaceKey = NotificationSpaceKey.KITCHEN
          )
        )
      }
    }

    // 3. Kitchen: Scheduled Grocery Shopping Run
    if (reminderSettings.groceryRemindersEnabled && devicePrefs.kitchenAlertsEnabled) {
      val unpurchased = groceryItems.filter { !it.isPurchased }
      if (unpurchased.isNotEmpty()) {
        val tripMillis = GoogleCalendarConnector.computeNextGroceryTripEpochMillis(
          reminderSettings.groceryTripDay,
          reminderSettings.groceryTripTime
        )
        val estTotal = UnitConverter.formatPrice(unpurchased.sumOf { it.estimatedCostCents })
        queue.add(
          ScheduledReminderItem(
            id = "rem_grocery_trip",
            category = ReminderCategory.GROCERY_TRIP,
            title = "Grocery Trip (${unpurchased.size} items)",
            subtitle = "Est. $estTotal • ${unpurchased.take(3).joinToString { it.name }}",
            triggerTimeLabel = "${reminderSettings.groceryTripDay} at ${reminderSettings.groceryTripTime}",
            triggerEpochMillis = tripMillis,
            leadMinutes = 60,
            deepLinkUri = "familyos://grocery",
            usesExactAlarm = false,
            spaceKey = NotificationSpaceKey.KITCHEN
          )
        )
      }
    }

    // 4. Chores: Active Pending Chores (excludes soft-deleted & respects My Tasks Only)
    if (reminderSettings.choreRemindersEnabled && devicePrefs.choreAlertsEnabled) {
      chores
        .filter {
          !it.isDeleted &&
            it.reminderEnabled &&
            it.status == ChoreStatus.PENDING &&
            ScopeFilter.shouldNotifyChore(it, devicePrefs)
        }
        .forEach { chore ->
          val dueMillis = computeChoreDueEpochMillis(chore)
          val assignees = chore.assigneesDisplayLabel.ifBlank { "Anyone in household" }
          queue.add(
            ScheduledReminderItem(
              id = "rem_chore_${chore.id}",
              category = ReminderCategory.CHORE_DUE,
              title = chore.title,
              subtitle = "${chore.zone.displayName} • +${chore.points} pts • $assignees",
              triggerTimeLabel = "${chore.dueDateString} at ${chore.dueTime}",
              triggerEpochMillis = dueMillis,
              leadMinutes = 0,
              choreId = chore.id,
              assigneeSummary = assignees,
              deepLinkUri = "familyos://chores",
              usesExactAlarm = true,
              spaceKey = NotificationSpaceKey.CHORES
            )
          )
        }
    }

    // 5. Wardrobe: Wash Basket Digest
    if (reminderSettings.wardrobeWashRemindersEnabled && devicePrefs.wardrobeAlertsEnabled) {
      val washBasket = wardrobeItems.filter { it.status == GarmentStatus.IN_WASH }
      if (washBasket.isNotEmpty()) {
        queue.add(
          ScheduledReminderItem(
            id = "rem_wardrobe_wash",
            category = ReminderCategory.WARDROBE_WASH,
            title = "Laundry Basket (${washBasket.size} garments)",
            subtitle = "Waiting to wash: ${washBasket.take(3).joinToString { it.name }}",
            triggerTimeLabel = "Daily digest • Wardrobe Wash Queue",
            triggerEpochMillis = nowMillis + 15 * 60_000L,
            leadMinutes = 0,
            deepLinkUri = "familyos://wardrobe",
            usesExactAlarm = false,
            spaceKey = NotificationSpaceKey.WARDROBE
          )
        )
      }
    }

    // 6. Body Care: Routines & Product Expiry Alerts
    if (reminderSettings.bodyCareRemindersEnabled && devicePrefs.bodyCareAlertsEnabled) {
      bodyCareRoutines
        .filter { it.reminderEnabled && ScopeFilter.shouldNotifyBodyRoutine(it, devicePrefs) }
        .forEach { routine ->
          val nextMillis = computeNextBodyRoutineEpochMillis(routine, nowMillis)
          val nextDateLabel = dateFmt.format(Date(nextMillis))
          val nextTimeLabel = timeFmt.format(Date(nextMillis))
          val ownerLabel = routine.memberName.ifBlank { "Family" }
          queue.add(
            ScheduledReminderItem(
              id = "rem_body_routine_${routine.id}",
              category = ReminderCategory.BODY_CARE_ROUTINE,
              title = "${routine.period.displayName}: ${routine.title}",
              subtitle = "$ownerLabel • ${routine.category.displayName} • ${routine.steps.size} steps",
              triggerTimeLabel = "$nextDateLabel at $nextTimeLabel",
              triggerEpochMillis = nextMillis,
              leadMinutes = 0,
              routineId = routine.id,
              assigneeSummary = ownerLabel,
              deepLinkUri = "familyos://bodycare",
              usesExactAlarm = true,
              spaceKey = NotificationSpaceKey.BODY_CARE
            )
          )
        }

      val flaggedProducts = bodyCareProducts.filter {
        WardrobeBodyCareEngine.assessProductExpiry(it, todayStr, bodyCareExpiryWarningDays).state !=
          ProductExpiryState.FRESH
      }
      if (flaggedProducts.isNotEmpty()) {
        queue.add(
          ScheduledReminderItem(
            id = "rem_body_expiry",
            category = ReminderCategory.BODY_CARE_ROUTINE,
            title = "${flaggedProducts.size} Body Care Product(s) Expiring",
            subtitle = flaggedProducts.take(3).joinToString { it.name },
            triggerTimeLabel = "PAO Shelf Check • ${bodyCareExpiryWarningDays}d window",
            triggerEpochMillis = nowMillis + 20 * 60_000L,
            leadMinutes = 0,
            deepLinkUri = "familyos://bodycare",
            usesExactAlarm = false,
            spaceKey = NotificationSpaceKey.BODY_CARE
          )
        )
      }
    }

    // 7. Family Calendar Events (Exact lead-time reminders)
    if (reminderSettings.calendarEventRemindersEnabled && devicePrefs.calendarAlertsEnabled) {
      val leadMins = reminderSettings.calendarEventLeadMinutes.coerceIn(5, 180)
      calendarEvents
        .filter { ScopeFilter.shouldNotifyCalendarEvent(it, devicePrefs) }
        .forEach { event ->
          val (startMillis, _) = GoogleCalendarConnector.calculateEventEpochRange(event)
          val triggerMillis = if (event.allDay) {
            Calendar.getInstance().apply {
              timeInMillis = startMillis
              set(Calendar.HOUR_OF_DAY, 8)
              set(Calendar.MINUTE, 30)
            }.timeInMillis
          } else {
            startMillis - leadMins * 60_000L
          }
          if (triggerMillis >= nowMillis - 12L * 3_600_000L) {
            val membersText = if (event.memberNames.isNotEmpty()) {
              event.memberNames.joinToString(", ")
            } else {
              "Household"
            }
            val locationSuffix = if (event.locationOrNote.isNotBlank()) " • ${event.locationOrNote}" else ""
            queue.add(
              ScheduledReminderItem(
                id = "rem_cal_${event.id}",
                category = ReminderCategory.CALENDAR_EVENT,
                title = event.title,
                subtitle = "${event.eventCategory.displayName} • $membersText$locationSuffix",
                triggerTimeLabel = if (event.allDay) {
                  "${event.dateString} • All-Day (08:30 alert)"
                } else {
                  "${event.dateString} at ${event.startTime} (${leadMins}m lead)"
                },
                triggerEpochMillis = triggerMillis,
                leadMinutes = if (event.allDay) 0 else leadMins,
                calendarEventId = event.id,
                assigneeSummary = membersText,
                deepLinkUri = "familyos://calendar",
                usesExactAlarm = true,
                spaceKey = NotificationSpaceKey.CALENDAR
              )
            )
          }
        }
    }

    // 8. Home Maintenance & Seasonal Care
    if (reminderSettings.maintenanceRemindersEnabled && devicePrefs.maintenanceAlertsEnabled) {
      val horizonCal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, 14)
      }
      val horizonStr = dateFmt.format(horizonCal.time)
      maintenanceTasks
        .filter {
          it.status != MaintenanceTaskStatus.COMPLETED &&
            it.dueDateString.isNotBlank() &&
            it.dueDateString <= horizonStr &&
            ScopeFilter.shouldNotifyMaintenanceTask(it, devicePrefs)
        }
        .forEach { task ->
          val isOverdue = task.dueDateString < todayStr || task.status == MaintenanceTaskStatus.OVERDUE
          val dueMillis = computeMaintenanceDueEpochMillis(task)
          val assignee = task.assignedMemberName.ifBlank { "Home Upkeep" }
          queue.add(
            ScheduledReminderItem(
              id = "rem_maint_${task.id}",
              category = ReminderCategory.HOME_MAINTENANCE,
              title = if (isOverdue) "Overdue: ${task.title}" else task.title,
              subtitle = "${task.systemCategory.displayName} • $assignee${if (task.notes.isNotBlank()) " • ${task.notes.take(40)}" else ""}",
              triggerTimeLabel = if (isOverdue) "Overdue since ${task.dueDateString}" else "Due ${task.dueDateString} at 09:00",
              triggerEpochMillis = dueMillis,
              leadMinutes = 0,
              maintenanceTaskId = task.id,
              assigneeSummary = assignee,
              deepLinkUri = "familyos://maintenance",
              usesExactAlarm = !isOverdue,
              spaceKey = NotificationSpaceKey.MAINTENANCE
            )
          )
        }
    }

    // 9. Relationships: Upcoming Birthdays, Anniversaries, Milestones & Overdue Check-Ins
    if (reminderSettings.relationshipRemindersEnabled &&
      devicePrefs.relationshipAlertsEnabled &&
      (relationshipPeople.isNotEmpty() || relationshipMilestones.isNotEmpty() || externalContacts.isNotEmpty())
    ) {
      val leadWindowDays = reminderSettings.relationshipLeadDays.coerceIn(3, 60)
      val upcomingDates = RelationshipEngine.computeUpcomingDates(
        people = relationshipPeople,
        milestones = relationshipMilestones,
        windowDays = leadWindowDays,
        nowMillis = nowMillis,
        annualGiftBudgetCents = annualGiftBudgetCents,
        externalContacts = externalContacts
      )
      upcomingDates.forEach { upcoming ->
        val triggerCal = Calendar.getInstance().apply {
          timeInMillis = nowMillis
          add(Calendar.DAY_OF_YEAR, upcoming.daysUntil)
          set(Calendar.HOUR_OF_DAY, 9)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        val whenLabel = when (upcoming.daysUntil) {
          0 -> "Today"
          1 -> "Tomorrow"
          else -> "In ${upcoming.daysUntil} days (${upcoming.nextOccurrenceDateString})"
        }
        val yearsLabel = RelationshipEngine.formatMilestoneYearsLabel(
          upcoming.milestoneType,
          upcoming.yearsCount
        )
        val yearsSuffix = if (yearsLabel.isNotBlank()) " • $yearsLabel" else ""
        val baseTitle = if (upcoming.title.contains(upcoming.milestoneType.displayName, ignoreCase = true)) {
          upcoming.title
        } else {
          "${upcoming.milestoneType.displayName}: ${upcoming.title}"
        }
        val giftHint = if (upcoming.includeGift && upcoming.perGiftAmountCents > 0) {
          " • Gift ${CareOutreachHelper.formatGiftAmount(upcoming.perGiftAmountCents, currencySymbol)}"
        } else ""
        val channelHint = " via ${upcoming.preferredCareChannel.shortLabel}"
        val baseSubtitle = upcoming.notes.ifBlank {
          "Care for ${upcoming.personName.ifBlank { "family" }}$channelHint"
        }
        queue.add(
          ScheduledReminderItem(
            id = "rem_rel_date_${upcoming.id}",
            category = ReminderCategory.RELATIONSHIP_DATE,
            title = "$baseTitle$yearsSuffix",
            subtitle = "$baseSubtitle$giftHint",
            triggerTimeLabel = whenLabel,
            triggerEpochMillis = triggerCal.timeInMillis,
            leadMinutes = 0,
            deepLinkUri = "familyos://relationships",
            usesExactAlarm = upcoming.daysUntil <= 1,
            spaceKey = NotificationSpaceKey.RELATIONSHIPS
          )
        )
      }

      val overdueCheckIns = RelationshipEngine.computeOverdueCheckIns(
        people = relationshipPeople,
        externalContacts = externalContacts,
        nowMillis = nowMillis
      )
      if (overdueCheckIns.isNotEmpty()) {
        val topNames = overdueCheckIns.take(3).joinToString { it.displayName }
        queue.add(
          ScheduledReminderItem(
            id = "rem_rel_overdue_checkins",
            category = ReminderCategory.RELATIONSHIP_DATE,
            title = "${overdueCheckIns.size} Relationship Check-In(s) Overdue",
            subtitle = "Reconnect with $topNames",
            triggerTimeLabel = "Relationships Hub • Overdue Check-Ins",
            triggerEpochMillis = nowMillis + 25 * 60_000L,
            leadMinutes = 0,
            deepLinkUri = "familyos://relationships",
            usesExactAlarm = false,
            spaceKey = NotificationSpaceKey.RELATIONSHIPS
          )
        )
      }
    }

    // 10. Household & Gift Budget Warnings
    if (reminderSettings.budgetAlertsEnabled && devicePrefs.budgetAlertsEnabled && foodBudget != null) {
      val thresholdPct = reminderSettings.budgetAlertThresholdPercent.coerceIn(50, 100)
      if (foodBudget.weeklyBudgetCents > 0 && weeklyFoodSpendCents > 0) {
        val usedPct = ((weeklyFoodSpendCents * 100.0) / foodBudget.weeklyBudgetCents).toInt()
        if (usedPct >= thresholdPct) {
          queue.add(
            ScheduledReminderItem(
              id = "rem_budget_food_weekly",
              category = ReminderCategory.BUDGET_WARNING,
              title = "Weekly Food Budget at $usedPct%",
              subtitle = "${CareOutreachHelper.formatGiftAmount(weeklyFoodSpendCents, currencySymbol)} of ${CareOutreachHelper.formatGiftAmount(foodBudget.weeklyBudgetCents, currencySymbol)} weekly target",
              triggerTimeLabel = "Budget Alert • ${thresholdPct}% threshold",
              triggerEpochMillis = nowMillis + 10 * 60_000L,
              leadMinutes = 0,
              deepLinkUri = "familyos://budget",
              usesExactAlarm = false,
              spaceKey = NotificationSpaceKey.BUDGET
            )
          )
        }
      }
      if (foodBudget.annualGiftBudgetCents > 0 && annualGiftSpendCents > 0) {
        val giftPct = ((annualGiftSpendCents * 100.0) / foodBudget.annualGiftBudgetCents).toInt()
        if (giftPct >= thresholdPct) {
          queue.add(
            ScheduledReminderItem(
              id = "rem_budget_gifts_annual",
              category = ReminderCategory.BUDGET_WARNING,
              title = "Annual Gift Budget at $giftPct%",
              subtitle = "${CareOutreachHelper.formatGiftAmount(annualGiftSpendCents, currencySymbol)} of ${CareOutreachHelper.formatGiftAmount(foodBudget.annualGiftBudgetCents, currencySymbol)} planned",
              triggerTimeLabel = "Gift Budget • ${thresholdPct}% threshold",
              triggerEpochMillis = nowMillis + 12 * 60_000L,
              leadMinutes = 0,
              deepLinkUri = "familyos://relationships",
              usesExactAlarm = false,
              spaceKey = NotificationSpaceKey.BUDGET
            )
          )
        }
      }
    }

    // 11. Daily Morning & Evening Briefings + Weekly Email Digest Reminder
    if (devicePrefs.dailyBriefingAlertsEnabled) {
      if (devicePrefs.morningBriefingEnabled) {
        val nextMorning = computeNextDailyTimeEpochMillis(devicePrefs.morningBriefingTime, nowMillis)
        val briefingText = buildDailyBriefingSummaryText(
          todayDateStr = todayStr,
          plannedMeals = plannedMeals,
          recipesMap = recipesMap,
          calendarEvents = calendarEvents,
          chores = chores,
          maintenanceTasks = maintenanceTasks
        )
        queue.add(
          ScheduledReminderItem(
            id = "rem_daily_briefing_morning",
            category = ReminderCategory.DAILY_BRIEFING,
            title = "Morning Household Briefing",
            subtitle = briefingText,
            triggerTimeLabel = "Daily at ${devicePrefs.morningBriefingTime}",
            triggerEpochMillis = nextMorning,
            leadMinutes = 0,
            deepLinkUri = "familyos://today",
            usesExactAlarm = true,
            spaceKey = NotificationSpaceKey.DAILY_BRIEFING
          )
        )
      }
      if (devicePrefs.eveningBriefingEnabled) {
        val nextEvening = computeNextDailyTimeEpochMillis(devicePrefs.eveningBriefingTime, nowMillis)
        queue.add(
          ScheduledReminderItem(
            id = "rem_daily_briefing_evening",
            category = ReminderCategory.DAILY_BRIEFING,
            title = "Evening Tomorrow-Prep Digest",
            subtitle = "Review tomorrow's meals, calendar events & morning routines",
            triggerTimeLabel = "Daily at ${devicePrefs.eveningBriefingTime}",
            triggerEpochMillis = nextEvening,
            leadMinutes = 0,
            deepLinkUri = "familyos://calendar",
            usesExactAlarm = true,
            spaceKey = NotificationSpaceKey.DAILY_BRIEFING
          )
        )
      }
      if (devicePrefs.weeklyEmailReminderEnabled) {
        val nextWeeklyEmail = computeNextWeeklyTimeEpochMillis(
          devicePrefs.weeklyEmailReminderDay,
          devicePrefs.weeklyEmailReminderTime,
          nowMillis
        )
        queue.add(
          ScheduledReminderItem(
            id = "rem_weekly_email_prompt",
            category = ReminderCategory.DAILY_BRIEFING,
            title = "Send Weekly Family Briefing Email",
            subtitle = "Tap to open pre-filled weekly digest with PDF & .ics attachments",
            triggerTimeLabel = "${devicePrefs.weeklyEmailReminderDay} at ${devicePrefs.weeklyEmailReminderTime}",
            triggerEpochMillis = nextWeeklyEmail,
            leadMinutes = 0,
            deepLinkUri = "familyos://reminders",
            usesExactAlarm = false,
            spaceKey = NotificationSpaceKey.DAILY_BRIEFING
          )
        )
      }
    }

    // 12. Cross-System Household Routines
    householdRoutines
      .filter { ScopeFilter.shouldNotifyHouseholdRoutine(it, devicePrefs) }
      .forEach { routine ->
        val triggerMillis = computeNextHouseholdRoutineEpochMillis(routine, nowMillis)
        val remainingSteps = (routine.totalStepCount - routine.completedStepCount).coerceAtLeast(0)
        val assignees = if (routine.assignedMemberNames.isNotEmpty()) {
          routine.assignedMemberNames.joinToString(", ")
        } else {
          "Household"
        }
        queue.add(
          ScheduledReminderItem(
            id = "rem_household_routine_${routine.id}",
            category = ReminderCategory.DAILY_BRIEFING,
            title = "${routine.timeBlock.shortLabel} Routine: ${routine.title}",
            subtitle = "$assignees • $remainingSteps step(s) left (~${routine.totalEstimatedMinutes}m)",
            triggerTimeLabel = "${routine.recurrence.shortLabel} at ${routine.scheduledTime}",
            triggerEpochMillis = triggerMillis,
            leadMinutes = 0,
            routineId = routine.id,
            assigneeSummary = assignees,
            deepLinkUri = "familyos://routines",
            usesExactAlarm = true,
            spaceKey = NotificationSpaceKey.DAILY_BRIEFING
          )
        )
      }

    // 13. EM Finance: Unpaid Recurring Bills, Credit Card Due Dates & Scheduled Finance Reminders
    if (devicePrefs.financeBillsAlertsEnabled) {
      val todayCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
      val curYear = todayCal.get(Calendar.YEAR)
      val curMonth = todayCal.get(Calendar.MONTH)
      val curDay = todayCal.get(Calendar.DAY_OF_MONTH)

      fun nextMonthlyDueMillis(dueDay: Int): Pair<Long, String> {
        val c = Calendar.getInstance().apply {
          set(Calendar.YEAR, curYear)
          set(Calendar.MONTH, curMonth)
          val clamped = dueDay.coerceIn(1, getActualMaximum(Calendar.DAY_OF_MONTH))
          set(Calendar.DAY_OF_MONTH, clamped)
          set(Calendar.HOUR_OF_DAY, 9)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
          if (clamped < curDay) {
            add(Calendar.MONTH, 1)
            set(Calendar.DAY_OF_MONTH, dueDay.coerceIn(1, getActualMaximum(Calendar.DAY_OF_MONTH)))
          }
        }
        return c.timeInMillis to dateFmt.format(c.time)
      }

      financeExpenses
        .filter { !it.paidThisMonth && it.amountCents > 0L }
        .forEach { bill ->
          val (dueMillis, dueIso) = nextMonthlyDueMillis(bill.dueDayOfMonth)
          val amt = FinanceCalculationEngine.formatCurrencyCents(bill.amountCents)
          queue.add(
            ScheduledReminderItem(
              id = "rem_finance_bill_${bill.id}",
              category = ReminderCategory.FINANCE_BILL,
              title = "Bill Due: ${bill.name} ($amt)",
              subtitle = "${bill.category.label}${if (bill.isAutoPay) " • AutoPay" else " • Manual Pay"}",
              triggerTimeLabel = "$dueIso at 09:00",
              triggerEpochMillis = dueMillis,
              leadMinutes = devicePrefs.billDueLeadDays * 24 * 60,
              deepLinkUri = "familyos://finance_bills",
              usesExactAlarm = false,
              spaceKey = NotificationSpaceKey.FINANCE
            )
          )
        }

      financeCreditCards
        .filter { it.statementBalanceCents > 0L }
        .forEach { card ->
          val (dueMillis, dueIso) = nextMonthlyDueMillis(card.dueDayOfMonth)
          val bal = FinanceCalculationEngine.formatCurrencyCents(card.statementBalanceCents)
          queue.add(
            ScheduledReminderItem(
              id = "rem_finance_card_${card.id}",
              category = ReminderCategory.FINANCE_BILL,
              title = "Card Payment Due: ${card.nickname} ($bal)",
              subtitle = "${card.issuer.ifBlank { "Credit Card" }} • ${card.aprPercent}% APR",
              triggerTimeLabel = "$dueIso at 09:00",
              triggerEpochMillis = dueMillis,
              leadMinutes = devicePrefs.billDueLeadDays * 24 * 60,
              deepLinkUri = "familyos://finance_bills",
              usesExactAlarm = false,
              spaceKey = NotificationSpaceKey.FINANCE
            )
          )
        }

      financeReminders
        .filter { it.isEnabled && !it.completedThisMonth && it.dueDateEpochMillis >= nowMillis - 24 * 60 * 60_000L }
        .forEach { rem ->
          val whenLabel = SimpleDateFormat("yyyy-MM-dd 'at' HH:mm", Locale.US).format(Date(rem.dueDateEpochMillis))
          val amountPart = rem.amountCents?.takeIf { it > 0L }?.let {
            " • ${FinanceCalculationEngine.formatCurrencyCents(it)}"
          }.orEmpty()
          queue.add(
            ScheduledReminderItem(
              id = "rem_finance_custom_${rem.id}",
              category = ReminderCategory.FINANCE_BILL,
              title = rem.title,
              subtitle = "${rem.reminderType.label}$amountPart",
              triggerTimeLabel = whenLabel,
              triggerEpochMillis = rem.dueDateEpochMillis,
              leadMinutes = 0,
              deepLinkUri = "familyos://finance",
              usesExactAlarm = true,
              spaceKey = NotificationSpaceKey.FINANCE
            )
          )
        }
    }

    // 14. Home Bank Pending Transfer Approvals
    if (devicePrefs.homeBankAlertsEnabled) {
      pendingHomeBankTransfers
        .filter { it.status == com.example.familyos.model.TransferRequestStatus.PENDING_REAL_ACTION }
        .forEach { req ->
          val amt = FinanceCalculationEngine.formatCurrencyCents(req.amountCents)
          queue.add(
            ScheduledReminderItem(
              id = "rem_homebank_transfer_${req.id}",
              category = ReminderCategory.HOME_BANK_APPROVAL,
              title = "Approve Home Bank Transfer: ${req.requesterName} ($amt)",
              subtitle = req.title.ifBlank { req.requestType.label },
              triggerTimeLabel = "Awaiting parent approval",
              triggerEpochMillis = nowMillis + 5 * 60_000L,
              leadMinutes = 0,
              deepLinkUri = "familyos://finance_homebank",
              usesExactAlarm = false,
              spaceKey = NotificationSpaceKey.HOME_BANK
            )
          )
        }
    }

    // 15. Finance Foresight Early Warnings
    if (devicePrefs.financeForesightAlertsEnabled) {
      foresightWarnings.take(4).forEachIndexed { idx, warning ->
        queue.add(
          ScheduledReminderItem(
            id = "rem_foresight_${warning.id}",
            category = ReminderCategory.FINANCE_FORESIGHT,
            title = warning.title,
            subtitle = warning.detail,
            triggerTimeLabel = warning.dateLabel,
            triggerEpochMillis = warning.projectedDateEpochMillis.coerceAtLeast(nowMillis + (idx + 1) * 60_000L),
            leadMinutes = 0,
            deepLinkUri = warning.deepLinkUri,
            usesExactAlarm = false,
            spaceKey = NotificationSpaceKey.FINANCE_FORESIGHT
          )
        )
      }
    }

    return queue.sortedBy { it.triggerEpochMillis }
  }
}
