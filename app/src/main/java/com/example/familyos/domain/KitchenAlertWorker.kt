package com.example.familyos.domain

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.local.SettingsStorageManager
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.ProductExpiryState
import com.example.familyos.widget.WidgetUpdateDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager task evaluating expiring pantry items, scheduled grocery runs,
 * chores, wardrobe wash queues, and body care alerts while respecting Quiet Hours,
 * per-space device mutes, My Tasks Only filters, and soft-deleted chore exclusion.
 */
class KitchenAlertWorker(
  appContext: Context,
  params: WorkerParameters
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    return runCatching {
      val context = applicationContext
      FamilyNotificationHelper.ensureNotificationChannels(context)

      val settingsStorage = SettingsStorageManager(context)
      val bundle = settingsStorage.getCurrentBundle()
      val reminderSettings = bundle.reminderSettings
      val appSettings = bundle.appSettings
      val devicePrefs = bundle.deviceNotificationPrefs

      val repo = MealPlanningRepository(AppDatabase.getDatabase(context))
      val meals = repo.allPlannedMeals.first()
      val recipes = repo.allRecipes.first().associateBy { it.id }
      val inventory = repo.allInventory.first()
      val groceries = repo.allGroceryItems.first()
      val chores = repo.allChores.first().filter { !it.isDeleted }
      val wardrobeItems = repo.allWardrobeItems.first()
      val bodyRoutines = repo.allBodyCareRoutines.first()
      val bodyProducts = repo.allBodyCareProducts.first()
      val calendarEvents = repo.getCurrentCalendarEventsSnapshot()
      val maintenanceTasks = repo.getCurrentMaintenanceTasksSnapshot()
      val relPeople = repo.allRelationshipPeople.first()
      val relMilestones = repo.allRelationshipMilestones.first()
      val extContacts = repo.allExternalContacts.first()
      val foodBudget = bundle.foodBudget
      val currencySymbol = foodBudget.currencySymbol.ifBlank { appSettings.currencySymbol }

      val nowMillis = System.currentTimeMillis()
      val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
      val upcomingRel = RelationshipEngine.computeUpcomingDates(
        people = relPeople,
        milestones = relMilestones,
        windowDays = reminderSettings.relationshipLeadDays.coerceIn(3, 60),
        nowMillis = nowMillis,
        annualGiftBudgetCents = foodBudget.annualGiftBudgetCents,
        externalContacts = extContacts
      )

      // Re-arm all exact/fallback alarms across all 7 household reminder spaces
      FamilyNotificationHelper.rearmAllMealAlarms(
        context = context,
        meals = meals,
        recipesMap = recipes,
        settings = reminderSettings,
        devicePrefs = devicePrefs
      )
      FamilyNotificationHelper.rearmAllCalendarEventAlarms(
        context = context,
        events = calendarEvents,
        settings = reminderSettings,
        devicePrefs = devicePrefs
      )
      FamilyNotificationHelper.rearmAllChoreAlarms(
        context = context,
        chores = chores,
        enabled = reminderSettings.choreRemindersEnabled,
        devicePrefs = devicePrefs
      )
      FamilyNotificationHelper.rearmAllMaintenanceAlarms(
        context = context,
        tasks = maintenanceTasks,
        enabled = reminderSettings.maintenanceRemindersEnabled,
        devicePrefs = devicePrefs
      )
      FamilyNotificationHelper.rearmAllBodyRoutineAlarms(
        context = context,
        routines = bodyRoutines,
        enabled = reminderSettings.bodyCareRemindersEnabled,
        devicePrefs = devicePrefs
      )
      FamilyNotificationHelper.rearmAllRelationshipAlarms(
        context = context,
        people = relPeople,
        milestones = relMilestones,
        externalContacts = extContacts,
        settings = reminderSettings,
        devicePrefs = devicePrefs,
        annualGiftBudgetCents = foodBudget.annualGiftBudgetCents,
        currencySymbol = currencySymbol
      )
      val morningSummary = NotificationEngine.buildDailyBriefingSummaryText(
        todayDateStr = todayStr,
        plannedMeals = meals,
        recipesMap = recipes,
        calendarEvents = calendarEvents,
        chores = chores,
        maintenanceTasks = maintenanceTasks,
        upcomingRelationshipsCount = upcomingRel.size
      )
      FamilyNotificationHelper.rearmDailyBriefingAlarms(
        context = context,
        devicePrefs = devicePrefs,
        morningSummaryBody = morningSummary
      )

      // Refresh Home Screen Widget
      WidgetUpdateDispatcher.refreshAll(context)

      // Post daily digests at most once per day (skip non-urgent digests during Quiet Hours)
      val inQuietHours = QuietHoursEvaluator.isEpochInQuietHours(nowMillis, devicePrefs)
      val allowUrgent = !inQuietHours || devicePrefs.allowUrgentDuringQuietHours

      val lastDigestDate = settingsStorage.getLastDailyDigestDate()
      if (lastDigestDate != todayStr && FamilyNotificationHelper.hasNotificationPermission(context)) {
        var sentAnyDigest = false

        if (reminderSettings.expiryAlertsEnabled && devicePrefs.kitchenAlertsEnabled && allowUrgent) {
          val expiring = GoogleCalendarConnector.findExpiringInventoryItems(
            inventory = inventory,
            warningHours = reminderSettings.expiryWarningHours
          )
          if (expiring.isNotEmpty() &&
            FamilyNotificationHelper.postExpiringIngredientsNotification(context, expiring)
          ) {
            sentAnyDigest = true
          }
        }

        if (reminderSettings.groceryRemindersEnabled && devicePrefs.kitchenAlertsEnabled && !inQuietHours) {
          val unpurchased = groceries.filter { !it.isPurchased }
          val todayDayName = Calendar.getInstance().getDisplayName(
            Calendar.DAY_OF_WEEK,
            Calendar.LONG,
            Locale.US
          ) ?: ""
          if (unpurchased.isNotEmpty() &&
            todayDayName.equals(reminderSettings.groceryTripDay, ignoreCase = true)
          ) {
            if (FamilyNotificationHelper.postGroceryTripNotification(context, groceries, reminderSettings)) {
              sentAnyDigest = true
            }
          }
        }

        if (reminderSettings.choreRemindersEnabled && devicePrefs.choreAlertsEnabled) {
          val scopedChores = chores.filter { ScopeFilter.shouldNotifyChore(it, devicePrefs) }
          val nowTime = ChoreEngine.currentTime24h()
          val overdueChores = scopedChores.filter { ChoreEngine.isChoreOverdue(it, todayStr, nowTime) }
          val dueTodayChores = scopedChores.filter {
            it.status == ChoreStatus.PENDING && it.dueDateString == todayStr
          }
          val shouldSend = (overdueChores.isNotEmpty() && allowUrgent) ||
            (dueTodayChores.isNotEmpty() && !inQuietHours)
          if (shouldSend &&
            FamilyNotificationHelper.postOverdueChoresDigestNotification(context, overdueChores, dueTodayChores)
          ) {
            sentAnyDigest = true
          }
        }

        if (reminderSettings.maintenanceRemindersEnabled && devicePrefs.maintenanceAlertsEnabled) {
          val scopedMaint = maintenanceTasks.filter { ScopeFilter.shouldNotifyMaintenanceTask(it, devicePrefs) }
          val overdueMaint = scopedMaint.filter {
            it.dueDateString < todayStr || it.status == com.example.familyos.model.MaintenanceTaskStatus.OVERDUE
          }
          val dueTodayMaint = scopedMaint.filter { it.dueDateString == todayStr && it !in overdueMaint }
          val shouldSend = (overdueMaint.isNotEmpty() && allowUrgent) || (dueTodayMaint.isNotEmpty() && !inQuietHours)
          if (shouldSend &&
            FamilyNotificationHelper.postMaintenanceDigestNotification(context, overdueMaint, dueTodayMaint)
          ) {
            sentAnyDigest = true
          }
        }

        if (reminderSettings.wardrobeWashRemindersEnabled && devicePrefs.wardrobeAlertsEnabled && !inQuietHours) {
          val washBasket = wardrobeItems.filter { it.status == GarmentStatus.IN_WASH }
          if (washBasket.isNotEmpty() &&
            FamilyNotificationHelper.postWardrobeWashDigestNotification(context, washBasket)
          ) {
            sentAnyDigest = true
          }
        }

        if (reminderSettings.bodyCareRemindersEnabled && devicePrefs.bodyCareAlertsEnabled && !inQuietHours) {
          val warningDays = appSettings.bodyCareExpiryWarningDays
          val expiringBodyProducts = bodyProducts.filter {
            WardrobeBodyCareEngine.assessProductExpiry(it, todayStr, warningDays).state !=
              ProductExpiryState.FRESH
          }
          if (expiringBodyProducts.isNotEmpty() &&
            FamilyNotificationHelper.postBodyCareExpiryDigestNotification(
              context = context,
              products = expiringBodyProducts,
              warningDays = warningDays
            )
          ) {
            sentAnyDigest = true
          }
        }

        if (reminderSettings.relationshipRemindersEnabled && devicePrefs.relationshipAlertsEnabled && !inQuietHours) {
          val soonRel = upcomingRel.filter { it.daysUntil <= 3 }
          val overdueCheckIns = RelationshipEngine.computeOverdueCheckIns(
            people = relPeople,
            externalContacts = extContacts,
            nowMillis = nowMillis
          )
          if ((soonRel.isNotEmpty() || overdueCheckIns.isNotEmpty()) &&
            FamilyNotificationHelper.postRelationshipDigestNotification(context, soonRel, overdueCheckIns.size)
          ) {
            sentAnyDigest = true
          }
        }

        if (reminderSettings.budgetAlertsEnabled && devicePrefs.budgetAlertsEnabled && !inQuietHours) {
          val thresholdPct = reminderSettings.budgetAlertThresholdPercent.coerceIn(50, 100)
          val estimatedWeeklyFoodCents = groceries.sumOf { it.estimatedCostCents }
          if (foodBudget.weeklyBudgetCents > 0 && estimatedWeeklyFoodCents > 0) {
            val pct = ((estimatedWeeklyFoodCents * 100.0) / foodBudget.weeklyBudgetCents).toInt()
            if (pct >= thresholdPct &&
              FamilyNotificationHelper.postBudgetAlertNotification(
                context = context,
                title = "Weekly Food Budget at $pct%",
                body = "${CareOutreachHelper.formatGiftAmount(estimatedWeeklyFoodCents, currencySymbol)} of ${CareOutreachHelper.formatGiftAmount(foodBudget.weeklyBudgetCents, currencySymbol)} weekly target.",
                deepLinkUri = "familyos://budget"
              )
            ) {
              sentAnyDigest = true
            }
          }
        }

        if (sentAnyDigest) {
          settingsStorage.setLastDailyDigestDate(todayStr)
        }
      }

      Result.success()
    }.getOrElse {
      Result.retry()
    }
  }

  companion object {
    const val UNIQUE_PERIODIC_WORK_NAME = "familyos_kitchen_alert_periodic"

    fun enqueuePeriodic(context: Context) {
      val request = PeriodicWorkRequestBuilder<KitchenAlertWorker>(
        repeatInterval = 12,
        repeatIntervalTimeUnit = TimeUnit.HOURS
      ).build()

      runCatching {
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
          UNIQUE_PERIODIC_WORK_NAME,
          ExistingPeriodicWorkPolicy.KEEP,
          request
        )
      }
    }
  }
}

/**
 * Re-arms exact/fallback reminder alarms across all household spaces, reschedules WorkManager alerts,
 * and refreshes the Home Screen Widget after reboot, time/timezone changes, app updates,
 * or exact-alarm permission changes.
 */
class BootCompletedAlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val supportedActions = setOf(
      Intent.ACTION_BOOT_COMPLETED,
      "android.intent.action.QUICKBOOT_POWERON",
      Intent.ACTION_TIME_CHANGED,
      Intent.ACTION_TIMEZONE_CHANGED,
      Intent.ACTION_MY_PACKAGE_REPLACED,
      AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
    )
    if (action !in supportedActions) {
      return
    }

    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        FamilyNotificationHelper.ensureNotificationChannels(context)
        val settingsStorage = SettingsStorageManager(context)
        val bundle = settingsStorage.getCurrentBundle()
        val reminderSettings = bundle.reminderSettings
        val devicePrefs = bundle.deviceNotificationPrefs
        val repo = MealPlanningRepository(AppDatabase.getDatabase(context))
        val meals = repo.allPlannedMeals.first()
        val recipes = repo.allRecipes.first().associateBy { it.id }
        val chores = repo.allChores.first().filter { !it.isDeleted }
        val bodyRoutines = repo.allBodyCareRoutines.first()
        val calendarEvents = repo.getCurrentCalendarEventsSnapshot()
        val maintenanceTasks = repo.getCurrentMaintenanceTasksSnapshot()
        val relPeople = repo.allRelationshipPeople.first()
        val relMilestones = repo.allRelationshipMilestones.first()
        val extContacts = repo.allExternalContacts.first()
        val currencySymbol = bundle.foodBudget.currencySymbol.ifBlank { bundle.appSettings.currencySymbol }

        FamilyNotificationHelper.rearmAllMealAlarms(
          context = context,
          meals = meals,
          recipesMap = recipes,
          settings = reminderSettings,
          devicePrefs = devicePrefs
        )
        FamilyNotificationHelper.rearmAllCalendarEventAlarms(
          context = context,
          events = calendarEvents,
          settings = reminderSettings,
          devicePrefs = devicePrefs
        )
        FamilyNotificationHelper.rearmAllChoreAlarms(
          context = context,
          chores = chores,
          enabled = reminderSettings.choreRemindersEnabled,
          devicePrefs = devicePrefs
        )
        FamilyNotificationHelper.rearmAllMaintenanceAlarms(
          context = context,
          tasks = maintenanceTasks,
          enabled = reminderSettings.maintenanceRemindersEnabled,
          devicePrefs = devicePrefs
        )
        FamilyNotificationHelper.rearmAllBodyRoutineAlarms(
          context = context,
          routines = bodyRoutines,
          enabled = reminderSettings.bodyCareRemindersEnabled,
          devicePrefs = devicePrefs
        )
        FamilyNotificationHelper.rearmAllRelationshipAlarms(
          context = context,
          people = relPeople,
          milestones = relMilestones,
          externalContacts = extContacts,
          settings = reminderSettings,
          devicePrefs = devicePrefs,
          annualGiftBudgetCents = bundle.foodBudget.annualGiftBudgetCents,
          currencySymbol = currencySymbol
        )
        FamilyNotificationHelper.rearmDailyBriefingAlarms(
          context = context,
          devicePrefs = devicePrefs
        )
        KitchenAlertWorker.enqueuePeriodic(context)
        WidgetUpdateDispatcher.refreshAll(context)
      } catch (_: Exception) {
      } finally {
        pendingResult.finish()
      }
    }
  }
}
