package com.example.familyos.domain

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.ProductExpiryState
import com.example.familyos.model.Recipe
import com.example.familyos.model.ReminderSettings
import com.example.familyos.model.WardrobeItem
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object FamilyNotificationHelper {
  // 9 Notification Channel Groups (Android 8.0+)
  const val GROUP_KITCHEN = "familyos_group_kitchen"
  const val GROUP_CALENDAR = "familyos_group_calendar"
  const val GROUP_CHORES = "familyos_group_chores"
  const val GROUP_WARDROBE_BODY_CARE = "familyos_group_wardrobe_bodycare"
  const val GROUP_RELATIONSHIPS = "familyos_group_relationships"
  const val GROUP_BUDGET = "familyos_group_budget"
  const val GROUP_FINANCE = "familyos_group_finance"
  const val GROUP_BRIEFINGS = "familyos_group_briefings"
  const val GROUP_HOUSEHOLD_SYNC = "familyos_group_household_sync"

  // 15 Dedicated Notification Channels
  const val CHANNEL_MEAL_PREP = "familyos_meal_prep_alerts"
  const val CHANNEL_EXPIRY_ALERTS = "familyos_expiry_alerts"
  const val CHANNEL_GROCERY_TRIPS = "familyos_grocery_alerts"
  const val CHANNEL_CALENDAR_EVENTS = "familyos_calendar_event_alerts"
  const val CHANNEL_CHORE_REMINDERS = "familyos_chore_reminders"
  const val CHANNEL_HOME_MAINTENANCE = "familyos_home_maintenance_alerts"
  const val CHANNEL_WARDROBE_REMINDERS = "familyos_wardrobe_reminders"
  const val CHANNEL_BODY_CARE_REMINDERS = "familyos_body_care_reminders"
  const val CHANNEL_RELATIONSHIP_CARE = "familyos_relationship_care_alerts"
  const val CHANNEL_BUDGET_ALERTS = "familyos_budget_alerts"
  const val CHANNEL_FINANCE_BILLS = "familyos_finance_bills_alerts"
  const val CHANNEL_FINANCE_FORESIGHT_URGENT = "familyos_finance_foresight_urgent"
  const val CHANNEL_HOME_BANK_APPROVALS = "familyos_home_bank_approvals"
  const val CHANNEL_DAILY_BRIEFING = "familyos_daily_briefing_alerts"
  const val CHANNEL_HOUSEHOLD_UPDATES = "familyos_household_updates"

  // Shade Group Keys & Summary IDs
  private const val SHADE_GROUP_KITCHEN = "com.example.familyos.SHADE_KITCHEN"
  private const val SHADE_GROUP_CALENDAR = "com.example.familyos.SHADE_CALENDAR"
  private const val SHADE_GROUP_CHORES = "com.example.familyos.SHADE_CHORES"
  private const val SHADE_GROUP_MAINTENANCE = "com.example.familyos.SHADE_MAINTENANCE"
  private const val SHADE_GROUP_WARDROBE = "com.example.familyos.SHADE_WARDROBE"
  private const val SHADE_GROUP_BODY_CARE = "com.example.familyos.SHADE_BODY_CARE"
  private const val SHADE_GROUP_RELATIONSHIPS = "com.example.familyos.SHADE_RELATIONSHIPS"
  private const val SHADE_GROUP_BUDGET = "com.example.familyos.SHADE_BUDGET"
  private const val SHADE_GROUP_FINANCE = "com.example.familyos.SHADE_FINANCE"
  private const val SHADE_GROUP_FORESIGHT = "com.example.familyos.SHADE_FORESIGHT"
  private const val SHADE_GROUP_HOME_BANK = "com.example.familyos.SHADE_HOME_BANK"
  private const val SHADE_GROUP_BRIEFING = "com.example.familyos.SHADE_BRIEFING"
  private const val SHADE_GROUP_HOUSEHOLD = "com.example.familyos.SHADE_HOUSEHOLD"

  private const val SUMMARY_ID_KITCHEN = 9101
  private const val SUMMARY_ID_CHORES = 9102
  private const val SUMMARY_ID_WARDROBE = 9103
  private const val SUMMARY_ID_BODY_CARE = 9104
  private const val SUMMARY_ID_HOUSEHOLD = 9105
  private const val SUMMARY_ID_CALENDAR = 9106
  private const val SUMMARY_ID_MAINTENANCE = 9107
  private const val SUMMARY_ID_RELATIONSHIPS = 9108
  private const val SUMMARY_ID_BUDGET = 9109
  private const val SUMMARY_ID_BRIEFING = 9110
  private const val SUMMARY_ID_FINANCE = 9111
  private const val SUMMARY_ID_FORESIGHT = 9112
  private const val SUMMARY_ID_HOME_BANK = 9113

  // Intent Extras
  const val EXTRA_NOTIFICATION_TITLE = "extra_notification_title"
  const val EXTRA_NOTIFICATION_BODY = "extra_notification_body"
  const val EXTRA_NOTIFICATION_CHANNEL = "extra_notification_channel"
  const val EXTRA_DEEP_LINK_URI = "extra_deep_link_uri"
  const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
  const val EXTRA_ENTITY_TYPE = "extra_entity_type"
  const val EXTRA_ENTITY_ID = "extra_entity_id"
  const val EXTRA_SPACE_KEY = "extra_space_key"
  const val EXTRA_IS_URGENT = "extra_is_urgent"
  const val EXTRA_SUPPORTS_MARK_DONE = "extra_supports_mark_done"
  const val EXTRA_RECORD_ID = "extra_record_id"
  const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"

  data class ChannelSpec(
    val id: String,
    val groupId: String,
    val spaceKey: com.example.familyos.model.NotificationSpaceKey,
    val title: String,
    val description: String,
    val defaultImportance: Int
  )

  fun channelSpecs(): List<ChannelSpec> = listOf(
    ChannelSpec(
      id = CHANNEL_MEAL_PREP,
      groupId = GROUP_KITCHEN,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.KITCHEN,
      title = "Meal Prep & Cooking Reminders",
      description = "Exact-time alerts before scheduled meal prep and cooking start times",
      defaultImportance = NotificationManager.IMPORTANCE_HIGH
    ),
    ChannelSpec(
      id = CHANNEL_EXPIRY_ALERTS,
      groupId = GROUP_KITCHEN,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.KITCHEN,
      title = "Expiring Pantry & Fridge Alerts",
      description = "Urgent reminders to cook expiring refrigerator and pantry ingredients",
      defaultImportance = NotificationManager.IMPORTANCE_HIGH
    ),
    ChannelSpec(
      id = CHANNEL_GROCERY_TRIPS,
      groupId = GROUP_KITCHEN,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.KITCHEN,
      title = "Scheduled Grocery Trip Alerts",
      description = "Reminders for upcoming household grocery shopping runs",
      defaultImportance = NotificationManager.IMPORTANCE_DEFAULT
    ),
    ChannelSpec(
      id = CHANNEL_CALENDAR_EVENTS,
      groupId = GROUP_CALENDAR,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.CALENDAR,
      title = "Family Calendar Events",
      description = "Exact lead-time alerts for family appointments, school events, and shared plans",
      defaultImportance = NotificationManager.IMPORTANCE_HIGH
    ),
    ChannelSpec(
      id = CHANNEL_CHORE_REMINDERS,
      groupId = GROUP_CHORES,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.CHORES,
      title = "Household Chore Reminders",
      description = "Exact-time chore due alerts, multi-member tasks, and overdue digests",
      defaultImportance = NotificationManager.IMPORTANCE_HIGH
    ),
    ChannelSpec(
      id = CHANNEL_HOME_MAINTENANCE,
      groupId = GROUP_CHORES,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.MAINTENANCE,
      title = "Home Maintenance & Upkeep",
      description = "Due-today and overdue home care, seasonal inspections, and safety reminders",
      defaultImportance = NotificationManager.IMPORTANCE_HIGH
    ),
    ChannelSpec(
      id = CHANNEL_WARDROBE_REMINDERS,
      groupId = GROUP_WARDROBE_BODY_CARE,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.WARDROBE,
      title = "Wardrobe & Laundry Alerts",
      description = "Wash basket reminders and outfit care alerts",
      defaultImportance = NotificationManager.IMPORTANCE_DEFAULT
    ),
    ChannelSpec(
      id = CHANNEL_BODY_CARE_REMINDERS,
      groupId = GROUP_WARDROBE_BODY_CARE,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.BODY_CARE,
      title = "Body Care & Self-Care Reminders",
      description = "AM/PM/Weekly body care routine alerts and product PAO expiry warnings",
      defaultImportance = NotificationManager.IMPORTANCE_HIGH
    ),
    ChannelSpec(
      id = CHANNEL_RELATIONSHIP_CARE,
      groupId = GROUP_RELATIONSHIPS,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.RELATIONSHIPS,
      title = "Relationships, Birthdays & Check-Ins",
      description = "Upcoming family birthdays, anniversaries, gift prep, and overdue check-ins",
      defaultImportance = NotificationManager.IMPORTANCE_HIGH
    ),
    ChannelSpec(
      id = CHANNEL_BUDGET_ALERTS,
      groupId = GROUP_BUDGET,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.BUDGET,
      title = "Household & Gift Budget Alerts",
      description = "Threshold warnings when weekly food or annual gift budgets near their limit",
      defaultImportance = NotificationManager.IMPORTANCE_DEFAULT
    ),
    ChannelSpec(
      id = CHANNEL_FINANCE_BILLS,
      groupId = GROUP_FINANCE,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.FINANCE,
      title = "Finance Bills & Credit Cards",
      description = "Upcoming recurring bill due dates, credit card statements, and quick Mark Paid actions",
      defaultImportance = NotificationManager.IMPORTANCE_DEFAULT
    ),
    ChannelSpec(
      id = CHANNEL_FINANCE_FORESIGHT_URGENT,
      groupId = GROUP_FINANCE,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.FINANCE_FORESIGHT,
      title = "Finance Foresight & Cash Crunch",
      description = "High-priority early warnings for projected cash crunches, bill spikes, and low emergency runway",
      defaultImportance = NotificationManager.IMPORTANCE_HIGH
    ),
    ChannelSpec(
      id = CHANNEL_HOME_BANK_APPROVALS,
      groupId = GROUP_FINANCE,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.HOME_BANK,
      title = "Home Bank Approvals & Jars",
      description = "Family pocket-money transfer requests, jar approvals, and treasury backing alerts",
      defaultImportance = NotificationManager.IMPORTANCE_HIGH
    ),
    ChannelSpec(
      id = CHANNEL_DAILY_BRIEFING,
      groupId = GROUP_BRIEFINGS,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.DAILY_BRIEFING,
      title = "Daily & Weekly Briefings",
      description = "Morning household briefings, evening prep recaps, and weekly email prompts",
      defaultImportance = NotificationManager.IMPORTANCE_DEFAULT
    ),
    ChannelSpec(
      id = CHANNEL_HOUSEHOLD_UPDATES,
      groupId = GROUP_HOUSEHOLD_SYNC,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.HOUSEHOLD_SYNC,
      title = "Household Live Updates",
      description = "Instant alerts when another family member updates meals, chores, wardrobe, or body care",
      defaultImportance = NotificationManager.IMPORTANCE_DEFAULT
    )
  )

  fun ensureNotificationChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

      val groups = listOf(
        android.app.NotificationChannelGroup(GROUP_KITCHEN, "Kitchen & Meal Planning"),
        android.app.NotificationChannelGroup(GROUP_CALENDAR, "Family Calendar"),
        android.app.NotificationChannelGroup(GROUP_CHORES, "Household Chores & Home Care"),
        android.app.NotificationChannelGroup(GROUP_WARDROBE_BODY_CARE, "Wardrobe & Body Care"),
        android.app.NotificationChannelGroup(GROUP_RELATIONSHIPS, "Relationships & Celebrations"),
        android.app.NotificationChannelGroup(GROUP_BUDGET, "Household Budgets"),
        android.app.NotificationChannelGroup(GROUP_FINANCE, "Finance, Foresight & Home Bank"),
        android.app.NotificationChannelGroup(GROUP_BRIEFINGS, "Daily & Weekly Briefings"),
        android.app.NotificationChannelGroup(GROUP_HOUSEHOLD_SYNC, "Household Live Sync")
      )
      manager.createNotificationChannelGroups(groups)

      val channels = channelSpecs().map { spec ->
        NotificationChannel(spec.id, spec.title, spec.defaultImportance).apply {
          description = spec.description
          group = spec.groupId
          if (spec.defaultImportance >= NotificationManager.IMPORTANCE_HIGH) {
            enableVibration(true)
          }
        }
      }
      manager.createNotificationChannels(channels)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
  }

  fun hasCalendarPermission(context: Context): Boolean {
    val r = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.READ_CALENDAR
    ) == PackageManager.PERMISSION_GRANTED
    val w = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.WRITE_CALENDAR
    ) == PackageManager.PERMISSION_GRANTED
    return r && w
  }

  fun areSystemNotificationsEnabled(context: Context): Boolean {
    return NotificationManagerCompat.from(context).areNotificationsEnabled() && hasNotificationPermission(context)
  }

  fun canScheduleExactAlarms(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
      runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
    } else {
      true
    }
  }

  fun openExactAlarmSettings(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val intent = Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      val launched = runCatching {
        context.startActivity(intent)
        true
      }.getOrDefault(false)
      if (launched) return true
    }
    return openAppSystemInfoSettings(context)
  }

  fun isChannelEnabled(context: Context, channelId: String): Boolean {
    if (!areSystemNotificationsEnabled(context)) return false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return true
      ensureNotificationChannels(context)
      val channel = manager.getNotificationChannel(channelId)
      if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) {
        return false
      }
    }
    return true
  }

  fun inspectSystemHealth(
    context: Context,
    devicePrefs: com.example.familyos.model.DeviceNotificationPreferences
  ): com.example.familyos.model.NotificationSystemHealth {
    ensureNotificationChannels(context)
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    val sysEnabled = areSystemNotificationsEnabled(context)
    val channelStatuses = channelSpecs().map { spec ->
      val importance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        manager?.getNotificationChannel(spec.id)?.importance ?: spec.defaultImportance
      } else {
        spec.defaultImportance
      }
      val enabled = sysEnabled && importance != NotificationManager.IMPORTANCE_NONE
      val importanceLabel = when (importance) {
        NotificationManager.IMPORTANCE_NONE -> "Muted in OS"
        NotificationManager.IMPORTANCE_MIN -> "Silent"
        NotificationManager.IMPORTANCE_LOW -> "Low"
        NotificationManager.IMPORTANCE_DEFAULT -> "Default"
        NotificationManager.IMPORTANCE_HIGH -> "High Priority"
        else -> "Active"
      }
      com.example.familyos.model.NotificationChannelStatusInfo(
        channelId = spec.id,
        groupId = spec.groupId,
        spaceKey = spec.spaceKey,
        title = spec.title,
        description = spec.description,
        isEnabledInOs = enabled,
        importanceLabel = importanceLabel
      )
    }
    val inQuietHours = QuietHoursEvaluator.isEpochInQuietHours(System.currentTimeMillis(), devicePrefs)
    val windowLabel = if (devicePrefs.quietHoursEnabled) {
      "${devicePrefs.quietHoursStart} – ${devicePrefs.quietHoursEnd}"
    } else {
      "Off"
    }
    return com.example.familyos.model.NotificationSystemHealth(
      hasNotificationPermission = hasNotificationPermission(context),
      areSystemNotificationsEnabled = sysEnabled,
      canScheduleExactAlarms = canScheduleExactAlarms(context),
      isCurrentlyInQuietHours = inQuietHours,
      quietHoursWindowLabel = windowLabel,
      channels = channelStatuses
    )
  }

  fun openAppNotificationSettings(context: Context): Boolean {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    } else {
      Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    }
    return runCatching {
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }

  fun openChannelNotificationSettings(context: Context, channelId: String): Boolean {
    ensureNotificationChannels(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val intent = Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
        putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
        putExtra(android.provider.Settings.EXTRA_CHANNEL_ID, channelId)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      val launched = runCatching {
        context.startActivity(intent)
        true
      }.getOrDefault(false)
      if (launched) return true
    }
    return openAppNotificationSettings(context)
  }

  fun openAppSystemInfoSettings(context: Context): Boolean {
    val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
      data = Uri.fromParts("package", context.packageName, null)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }

  fun scheduleExactOrFallbackAlarm(
    context: Context,
    triggerAtMillis: Long,
    pendingIntent: PendingIntent
  ): Boolean {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
    val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 5_000L)
    return runCatching {
      if (canScheduleExactAlarms(context)) {
        alarmManager.setExactAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          safeTrigger,
          pendingIntent
        )
        true
      } else {
        alarmManager.setAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          safeTrigger,
          pendingIntent
        )
        false
      }
    }.getOrElse {
      runCatching {
        alarmManager.setAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          safeTrigger,
          pendingIntent
        )
      }
      false
    }
  }

  fun cancelMealAlarm(context: Context, mealId: String) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, ReminderBroadcastReceiver::class.java)
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      mealId.hashCode(),
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    ) ?: return
    runCatching {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }

  fun rearmAllMealAlarms(
    context: Context,
    meals: List<PlannedMeal>,
    recipesMap: Map<String, Recipe>,
    settings: ReminderSettings,
    devicePrefs: com.example.familyos.model.DeviceNotificationPreferences =
      com.example.familyos.model.DeviceNotificationPreferences()
  ): Int {
    ensureNotificationChannels(context)
    var armedCount = 0
    val nowMillis = System.currentTimeMillis()
    for (meal in meals) {
      if (!settings.mealRemindersEnabled ||
        !meal.reminderEnabled ||
        !ScopeFilter.shouldNotifyMeal(meal, devicePrefs)
      ) {
        cancelMealAlarm(context, meal.id)
        continue
      }
      val recipe = meal.recipeId?.let { recipesMap[it] }
      val timing = GoogleCalendarConnector.calculateMealTiming(meal, recipe, settings.defaultMealLeadMinutes)
      if (timing.reminderEpochMillis > nowMillis - 60_000L) {
        scheduleMealAlarm(context, meal, recipe, settings.defaultMealLeadMinutes, devicePrefs.defaultSnoozeMinutes)
        armedCount++
      } else {
        cancelMealAlarm(context, meal.id)
      }
    }
    return armedCount
  }

  fun postMealPrepNotification(
    context: Context,
    meal: PlannedMeal,
    recipe: Recipe?,
    snoozeMinutes: Int = 15
  ): Boolean {
    val timing = GoogleCalendarConnector.calculateMealTiming(meal, recipe)
    val mealTitle = meal.customTitle.ifBlank { recipe?.title ?: "Scheduled Meal" }
    val title = "Prep Reminder: $mealTitle (${meal.mealType.displayName})"
    val body = "Serving at ${timing.servingTimeFormatted} • Prep starts at ${timing.prepStartTimeFormatted} (${timing.leadMinutes}m lead time)."
    val deepLink = GoogleCalendarConnector.buildMealCookbookDeepLink(recipe)

    return dispatchSystemNotification(
      context = context,
      channelId = CHANNEL_MEAL_PREP,
      notificationId = meal.id.hashCode(),
      title = title,
      body = body,
      deepLinkUri = deepLink,
      entityType = com.example.familyos.model.NotificationEntityType.MEAL,
      entityId = meal.id,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.KITCHEN,
      isUrgent = false,
      supportsMarkDone = true,
      snoozeMinutes = snoozeMinutes
    )
  }

  fun postExpiringIngredientsNotification(
    context: Context,
    expiringItems: List<InventoryItem>
  ): Boolean {
    if (expiringItems.isEmpty()) return false
    val names = expiringItems.take(4).joinToString(", ") { "${it.name} (${it.expirationDate})" }
    val title = "${expiringItems.size} Kitchen Ingredient(s) Expiring Soon"
    val body = "Use before spoilage: $names. Tap to view Kitchen Inventory & rescue meals."
    return dispatchSystemNotification(
      context = context,
      channelId = CHANNEL_EXPIRY_ALERTS,
      notificationId = 2002,
      title = title,
      body = body,
      deepLinkUri = "familyos://inventory",
      entityType = com.example.familyos.model.NotificationEntityType.INVENTORY,
      entityId = expiringItems.firstOrNull()?.id.orEmpty(),
      spaceKey = com.example.familyos.model.NotificationSpaceKey.KITCHEN,
      isUrgent = true,
      supportsMarkDone = false
    )
  }

  fun postGroceryTripNotification(
    context: Context,
    groceryItems: List<GroceryItem>,
    settings: ReminderSettings
  ): Boolean {
    val unpurchased = groceryItems.filter { !it.isPurchased }
    val estTotal = UnitConverter.formatPrice(unpurchased.sumOf { it.estimatedCostCents })
    val topItems = unpurchased.take(4).joinToString(", ") { it.name }
    val title = "Grocery Trip Reminder (${unpurchased.size} items • $estTotal)"
    val body = if (unpurchased.isNotEmpty()) {
      "Scheduled ${settings.groceryTripDay} ${settings.groceryTripTime} run: $topItems."
    } else {
      "Scheduled ${settings.groceryTripDay} ${settings.groceryTripTime} grocery check-in."
    }
    return dispatchSystemNotification(
      context = context,
      channelId = CHANNEL_GROCERY_TRIPS,
      notificationId = 3003,
      title = title,
      body = body,
      deepLinkUri = "familyos://grocery",
      entityType = com.example.familyos.model.NotificationEntityType.GROCERY,
      entityId = "grocery_trip",
      spaceKey = com.example.familyos.model.NotificationSpaceKey.KITCHEN,
      isUrgent = false,
      supportsMarkDone = false
    )
  }

  fun postHouseholdUpdateNotification(
    context: Context,
    event: com.example.familyos.model.HouseholdActivityEvent,
    devicePrefs: com.example.familyos.model.DeviceNotificationPreferences =
      com.example.familyos.model.DeviceNotificationPreferences()
  ): Boolean {
    if (!devicePrefs.householdUpdatesEnabled) return false
    val title = "${event.actorName} • ${event.entityCategory.displayName}"
    val body = event.summary
    val notifId = 4000 + (event.id.hashCode() and 0x7FFF)
    val deepLink = event.deepLinkUri.ifBlank { "familyos://sync" }

    val decision = QuietHoursEvaluator.evaluateDelivery(
      nowMillis = System.currentTimeMillis(),
      prefs = devicePrefs,
      isUrgent = false
    )
    if (decision is DeliveryDecision.DeferUntil) {
      persistNotificationRecordAsync(
        context = context,
        record = com.example.familyos.model.NotificationInboxRecord(
          androidNotificationId = notifId,
          channelId = CHANNEL_HOUSEHOLD_UPDATES,
          spaceKey = com.example.familyos.model.NotificationSpaceKey.HOUSEHOLD_SYNC,
          title = title,
          body = body,
          deepLinkUri = deepLink,
          entityType = com.example.familyos.model.NotificationEntityType.ACTIVITY,
          entityId = event.id,
          actionStatus = com.example.familyos.model.NotificationActionStatus.DEFERRED_QUIET_HOURS,
          snoozedUntilMillis = decision.targetEpochMillis
        )
      )
      return false
    }

    return dispatchSystemNotification(
      context = context,
      channelId = CHANNEL_HOUSEHOLD_UPDATES,
      notificationId = notifId,
      title = title,
      body = body,
      deepLinkUri = deepLink,
      entityType = com.example.familyos.model.NotificationEntityType.ACTIVITY,
      entityId = event.id,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.HOUSEHOLD_SYNC,
      isUrgent = false,
      supportsMarkDone = false
    )
  }

  fun scheduleMealAlarm(
    context: Context,
    meal: PlannedMeal,
    recipe: Recipe?,
    fallbackLeadMinutes: Int = 30,
    snoozeMinutes: Int = 15
  ) {
    ensureNotificationChannels(context)
    val timing = GoogleCalendarConnector.calculateMealTiming(meal, recipe, fallbackLeadMinutes)
    val mealTitle = meal.customTitle.ifBlank { recipe?.title ?: "Scheduled Meal" }
    val title = "Time to Prep: $mealTitle (${meal.mealType.displayName})"
    val body = "Serving at ${timing.servingTimeFormatted} (${timing.leadMinutes}m lead reminder)."
    val deepLink = GoogleCalendarConnector.buildMealCookbookDeepLink(recipe)

    val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
      putExtra(EXTRA_NOTIFICATION_TITLE, title)
      putExtra(EXTRA_NOTIFICATION_BODY, body)
      putExtra(EXTRA_NOTIFICATION_CHANNEL, CHANNEL_MEAL_PREP)
      putExtra(EXTRA_DEEP_LINK_URI, deepLink)
      putExtra(EXTRA_NOTIFICATION_ID, meal.id.hashCode())
      putExtra(EXTRA_ENTITY_TYPE, com.example.familyos.model.NotificationEntityType.MEAL.name)
      putExtra(EXTRA_ENTITY_ID, meal.id)
      putExtra(EXTRA_SPACE_KEY, com.example.familyos.model.NotificationSpaceKey.KITCHEN.name)
      putExtra(EXTRA_IS_URGENT, false)
      putExtra(EXTRA_SUPPORTS_MARK_DONE, true)
      putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
    }

    val pendingIntent = PendingIntent.getBroadcast(
      context,
      meal.id.hashCode(),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val triggerAt = if (timing.reminderEpochMillis > System.currentTimeMillis()) {
      timing.reminderEpochMillis
    } else {
      System.currentTimeMillis() + 60_000L
    }
    scheduleExactOrFallbackAlarm(context, triggerAt, pendingIntent)
  }

  fun cancelChoreAlarm(context: Context, choreId: String) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, ReminderBroadcastReceiver::class.java)
    val reqCode = ("chore_" + choreId).hashCode()
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      reqCode,
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    ) ?: return
    runCatching {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }

  fun scheduleChoreAlarm(
    context: Context,
    chore: HouseholdChore,
    snoozeMinutes: Int = 15
  ) {
    ensureNotificationChannels(context)
    if (chore.isDeleted ||
      !chore.reminderEnabled ||
      chore.status != com.example.familyos.model.ChoreStatus.PENDING
    ) {
      cancelChoreAlarm(context, chore.id)
      return
    }
    val triggerAt = NotificationEngine.computeChoreDueEpochMillis(chore)
    if (triggerAt <= System.currentTimeMillis() - 60_000L) {
      return
    }
    val assignee = chore.assigneesDisplayLabel.ifBlank { "Anyone in household" }
    val title = "Chore Due: ${chore.title}"
    val body = "Assigned to $assignee • ${chore.zone.displayName} • +${chore.points} pts."
    val reqCode = ("chore_" + chore.id).hashCode()

    val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
      putExtra(EXTRA_NOTIFICATION_TITLE, title)
      putExtra(EXTRA_NOTIFICATION_BODY, body)
      putExtra(EXTRA_NOTIFICATION_CHANNEL, CHANNEL_CHORE_REMINDERS)
      putExtra(EXTRA_DEEP_LINK_URI, "familyos://chores")
      putExtra(EXTRA_NOTIFICATION_ID, reqCode)
      putExtra(EXTRA_ENTITY_TYPE, com.example.familyos.model.NotificationEntityType.CHORE.name)
      putExtra(EXTRA_ENTITY_ID, chore.id)
      putExtra(EXTRA_SPACE_KEY, com.example.familyos.model.NotificationSpaceKey.CHORES.name)
      putExtra(EXTRA_IS_URGENT, false)
      putExtra(EXTRA_SUPPORTS_MARK_DONE, true)
      putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      reqCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    scheduleExactOrFallbackAlarm(
      context = context,
      triggerAtMillis = triggerAt.coerceAtLeast(System.currentTimeMillis() + 30_000L),
      pendingIntent = pendingIntent
    )
  }

  fun rearmAllChoreAlarms(
    context: Context,
    chores: List<HouseholdChore>,
    enabled: Boolean = true,
    devicePrefs: com.example.familyos.model.DeviceNotificationPreferences =
      com.example.familyos.model.DeviceNotificationPreferences()
  ): Int {
    ensureNotificationChannels(context)
    var armed = 0
    val now = System.currentTimeMillis()
    for (chore in chores) {
      if (enabled &&
        !chore.isDeleted &&
        chore.reminderEnabled &&
        chore.status == com.example.familyos.model.ChoreStatus.PENDING &&
        ScopeFilter.shouldNotifyChore(chore, devicePrefs) &&
        NotificationEngine.computeChoreDueEpochMillis(chore) > now - 60_000L
      ) {
        scheduleChoreAlarm(context, chore, devicePrefs.defaultSnoozeMinutes)
        armed++
      } else {
        cancelChoreAlarm(context, chore.id)
      }
    }
    return armed
  }

  fun postOverdueChoresDigestNotification(
    context: Context,
    overdueChores: List<HouseholdChore>,
    dueTodayChores: List<HouseholdChore>
  ): Boolean {
    val activeOverdue = overdueChores.filter { !it.isDeleted }
    val activeDue = dueTodayChores.filter { !it.isDeleted }
    if (activeOverdue.isEmpty() && activeDue.isEmpty()) return false
    val title = when {
      activeOverdue.isNotEmpty() -> "${activeOverdue.size} Overdue Household Chore(s)"
      else -> "${activeDue.size} Family Chore(s) Due Today"
    }
    val previewList = (activeOverdue + activeDue).distinctBy { it.id }.take(3)
    val summary = previewList.joinToString(", ") {
      val who = it.assigneesDisplayLabel.ifBlank { "Open" }
      "${it.title} ($who)"
    }
    val singleTarget = if (previewList.size == 1) previewList.first() else null
    return dispatchSystemNotification(
      context = context,
      channelId = CHANNEL_CHORE_REMINDERS,
      notificationId = 5005,
      title = title,
      body = "$summary. Tap to open Household Chores & earn points.",
      deepLinkUri = "familyos://chores",
      entityType = com.example.familyos.model.NotificationEntityType.CHORE,
      entityId = singleTarget?.id.orEmpty(),
      spaceKey = com.example.familyos.model.NotificationSpaceKey.CHORES,
      isUrgent = activeOverdue.isNotEmpty(),
      supportsMarkDone = singleTarget != null
    )
  }

  fun cancelBodyRoutineAlarm(context: Context, routineId: String) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, ReminderBroadcastReceiver::class.java)
    val reqCode = ("body_routine_" + routineId).hashCode()
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      reqCode,
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    ) ?: return
    runCatching {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }

  fun scheduleBodyRoutineAlarm(
    context: Context,
    routine: BodyCareRoutine,
    snoozeMinutes: Int = 15
  ) {
    ensureNotificationChannels(context)
    if (!routine.reminderEnabled) {
      cancelBodyRoutineAlarm(context, routine.id)
      return
    }
    val triggerAt = NotificationEngine.computeNextBodyRoutineEpochMillis(routine)
    val personLabel = routine.memberName.ifBlank { "Family" }
    val title = "${routine.period.displayName} Body Care: ${routine.title}"
    val stepPreview = routine.steps.firstOrNull()?.let { "First step: $it" } ?: "Tap to log your routine"
    val body = "$personLabel • ${routine.category.displayName} • $stepPreview"
    val reqCode = ("body_routine_" + routine.id).hashCode()

    val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
      putExtra(EXTRA_NOTIFICATION_TITLE, title)
      putExtra(EXTRA_NOTIFICATION_BODY, body)
      putExtra(EXTRA_NOTIFICATION_CHANNEL, CHANNEL_BODY_CARE_REMINDERS)
      putExtra(EXTRA_DEEP_LINK_URI, "familyos://bodycare")
      putExtra(EXTRA_NOTIFICATION_ID, reqCode)
      putExtra(EXTRA_ENTITY_TYPE, com.example.familyos.model.NotificationEntityType.BODY_ROUTINE.name)
      putExtra(EXTRA_ENTITY_ID, routine.id)
      putExtra(EXTRA_SPACE_KEY, com.example.familyos.model.NotificationSpaceKey.BODY_CARE.name)
      putExtra(EXTRA_IS_URGENT, false)
      putExtra(EXTRA_SUPPORTS_MARK_DONE, true)
      putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      reqCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    scheduleExactOrFallbackAlarm(
      context = context,
      triggerAtMillis = triggerAt.coerceAtLeast(System.currentTimeMillis() + 30_000L),
      pendingIntent = pendingIntent
    )
  }

  fun scheduleMedicationReminderAlarm(
    context: Context,
    scheduleId: String,
    memberName: String,
    medicationName: String,
    dosage: String,
    timeHHmm: String,
    enabled: Boolean
  ) {
    ensureNotificationChannels(context)
    val reqCode = ("med_reminder_${scheduleId}_$timeHHmm").hashCode()
    if (!enabled) {
      cancelMedicationReminderAlarm(context, scheduleId, timeHHmm)
      return
    }
    val parts = timeHHmm.trim().split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
    val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0

    val cal = java.util.Calendar.getInstance().apply {
      set(java.util.Calendar.HOUR_OF_DAY, hour)
      set(java.util.Calendar.MINUTE, minute)
      set(java.util.Calendar.SECOND, 0)
      set(java.util.Calendar.MILLISECOND, 0)
      if (timeInMillis <= System.currentTimeMillis() + 15_000L) {
        add(java.util.Calendar.DAY_OF_YEAR, 1)
      }
    }

    val who = memberName.ifBlank { "Family Member" }
    val doseLabel = dosage.ifBlank { "scheduled dose" }
    val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
      putExtra(EXTRA_NOTIFICATION_TITLE, "Medication Reminder: $medicationName")
      putExtra(EXTRA_NOTIFICATION_BODY, "$who • Take $doseLabel ($timeHHmm)")
      putExtra(EXTRA_NOTIFICATION_CHANNEL, CHANNEL_BODY_CARE_REMINDERS)
      putExtra(EXTRA_DEEP_LINK_URI, "familyos://health")
      putExtra(EXTRA_NOTIFICATION_ID, reqCode)
      putExtra(EXTRA_ENTITY_TYPE, com.example.familyos.model.NotificationEntityType.BODY_ROUTINE.name)
      putExtra(EXTRA_ENTITY_ID, scheduleId)
      putExtra(EXTRA_SPACE_KEY, com.example.familyos.model.NotificationSpaceKey.BODY_CARE.name)
      putExtra(EXTRA_IS_URGENT, false)
      putExtra(EXTRA_SUPPORTS_MARK_DONE, true)
      putExtra(EXTRA_SNOOZE_MINUTES, 15)
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      reqCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    scheduleExactOrFallbackAlarm(
      context = context,
      triggerAtMillis = cal.timeInMillis,
      pendingIntent = pendingIntent
    )
  }

  fun cancelMedicationReminderAlarm(
    context: Context,
    scheduleId: String,
    timeHHmm: String
  ) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val reqCode = ("med_reminder_${scheduleId}_$timeHHmm").hashCode()
    val intent = Intent(context, ReminderBroadcastReceiver::class.java)
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      reqCode,
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    ) ?: return
    runCatching {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }

  fun rearmAllBodyRoutineAlarms(
    context: Context,
    routines: List<BodyCareRoutine>,
    enabled: Boolean = true,
    devicePrefs: com.example.familyos.model.DeviceNotificationPreferences =
      com.example.familyos.model.DeviceNotificationPreferences()
  ): Int {
    ensureNotificationChannels(context)
    var armed = 0
    for (routine in routines) {
      if (enabled &&
        routine.reminderEnabled &&
        ScopeFilter.shouldNotifyBodyRoutine(routine, devicePrefs)
      ) {
        scheduleBodyRoutineAlarm(context, routine, devicePrefs.defaultSnoozeMinutes)
        armed++
      } else {
        cancelBodyRoutineAlarm(context, routine.id)
      }
    }
    return armed
  }

  fun postBodyCareExpiryDigestNotification(
    context: Context,
    products: List<BodyCareProduct>,
    warningDays: Int = 30
  ): Boolean {
    val today = WardrobeBodyCareEngine.todayIsoDate()
    val flagged = products.map { product ->
      product to WardrobeBodyCareEngine.assessProductExpiry(product, today, warningDays)
    }.filter { (_, assessment) ->
      assessment.state != ProductExpiryState.FRESH
    }
    if (flagged.isEmpty()) return false
    val expiredCount = flagged.count { it.second.state == ProductExpiryState.EXPIRED }
    val title = if (expiredCount > 0) {
      "$expiredCount Expired & ${flagged.size - expiredCount} Expiring Body Care Products"
    } else {
      "${flagged.size} Body Care Product(s) Approaching PAO Expiry"
    }
    val summary = flagged.take(3).joinToString(", ") { (product, assessment) ->
      val daysText = assessment.daysRemaining?.let {
        if (it < 0) "expired" else "${it}d left"
      } ?: "check"
      "${product.name} ($daysText)"
    }
    return dispatchSystemNotification(
      context = context,
      channelId = CHANNEL_BODY_CARE_REMINDERS,
      notificationId = 5006,
      title = title,
      body = "$summary. Tap to inspect shelf & queue refills.",
      deepLinkUri = "familyos://bodycare",
      entityType = com.example.familyos.model.NotificationEntityType.BODY_ROUTINE,
      entityId = "",
      spaceKey = com.example.familyos.model.NotificationSpaceKey.BODY_CARE,
      isUrgent = expiredCount > 0,
      supportsMarkDone = false
    )
  }

  fun postWardrobeWashDigestNotification(
    context: Context,
    washItems: List<WardrobeItem>
  ): Boolean {
    if (washItems.isEmpty()) return false
    val preview = washItems.take(3).joinToString(", ") { it.name }
    val title = "${washItems.size} Garment(s) Waiting in Wash Basket"
    val body = "Ready for laundry: $preview. Tap to view Wardrobe Wash Queue or assign a laundry chore."
    return dispatchSystemNotification(
      context = context,
      channelId = CHANNEL_WARDROBE_REMINDERS,
      notificationId = 5007,
      title = title,
      body = body,
      deepLinkUri = "familyos://wardrobe",
      entityType = com.example.familyos.model.NotificationEntityType.WARDROBE,
      entityId = washItems.firstOrNull()?.id.orEmpty(),
      spaceKey = com.example.familyos.model.NotificationSpaceKey.WARDROBE,
      isUrgent = false,
      supportsMarkDone = false
    )
  }

  fun cancelCalendarEventAlarm(context: Context, eventId: String) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, ReminderBroadcastReceiver::class.java)
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      ("cal_event_$eventId").hashCode(),
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    ) ?: return
    runCatching {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }

  fun scheduleCalendarEventAlarm(
    context: Context,
    event: FamilyCalendarEvent,
    leadMinutes: Int = 30,
    snoozeMinutes: Int = 15
  ): Boolean {
    ensureNotificationChannels(context)
    val (startMillis, _) = GoogleCalendarConnector.calculateEventEpochRange(event)
    val triggerAt = if (event.allDay) {
      Calendar.getInstance().apply {
        timeInMillis = startMillis
        set(Calendar.HOUR_OF_DAY, 8)
        set(Calendar.MINUTE, 30)
      }.timeInMillis
    } else {
      startMillis - leadMinutes.coerceIn(5, 180) * 60_000L
    }
    if (triggerAt <= System.currentTimeMillis() - 60_000L) return false
    val reqCode = ("cal_event_${event.id}").hashCode()
    val membersLabel = if (event.memberNames.isNotEmpty()) " • ${event.memberNames.joinToString(", ")}" else ""
    val locLabel = if (event.locationOrNote.isNotBlank()) " • ${event.locationOrNote}" else ""
    val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
      putExtra(EXTRA_NOTIFICATION_TITLE, "Upcoming: ${event.title}")
      putExtra(
        EXTRA_NOTIFICATION_BODY,
        if (event.allDay) {
          "All-day ${event.eventCategory.displayName}$membersLabel$locLabel"
        } else {
          "Starts at ${event.startTime}$membersLabel$locLabel"
        }
      )
      putExtra(EXTRA_NOTIFICATION_CHANNEL, CHANNEL_CALENDAR_EVENTS)
      putExtra(EXTRA_DEEP_LINK_URI, "familyos://calendar")
      putExtra(EXTRA_NOTIFICATION_ID, reqCode)
      putExtra(EXTRA_ENTITY_TYPE, com.example.familyos.model.NotificationEntityType.CALENDAR_EVENT.name)
      putExtra(EXTRA_ENTITY_ID, event.id)
      putExtra(EXTRA_SPACE_KEY, com.example.familyos.model.NotificationSpaceKey.CALENDAR.name)
      putExtra(EXTRA_IS_URGENT, false)
      putExtra(EXTRA_SUPPORTS_MARK_DONE, false)
      putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      reqCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    return scheduleExactOrFallbackAlarm(context, triggerAt, pendingIntent)
  }

  fun rearmAllCalendarEventAlarms(
    context: Context,
    events: List<FamilyCalendarEvent>,
    settings: ReminderSettings,
    devicePrefs: com.example.familyos.model.DeviceNotificationPreferences =
      com.example.familyos.model.DeviceNotificationPreferences()
  ): Int {
    ensureNotificationChannels(context)
    var armed = 0
    for (event in events) {
      if (settings.calendarEventRemindersEnabled &&
        ScopeFilter.shouldNotifyCalendarEvent(event, devicePrefs)
      ) {
        if (scheduleCalendarEventAlarm(
            context = context,
            event = event,
            leadMinutes = settings.calendarEventLeadMinutes,
            snoozeMinutes = devicePrefs.defaultSnoozeMinutes
          )
        ) {
          armed++
        }
      } else {
        cancelCalendarEventAlarm(context, event.id)
      }
    }
    return armed
  }

  fun cancelMaintenanceAlarm(context: Context, taskId: String) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, ReminderBroadcastReceiver::class.java)
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      ("maint_task_$taskId").hashCode(),
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    ) ?: return
    runCatching {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }

  fun scheduleMaintenanceAlarm(
    context: Context,
    task: com.example.familyos.model.MaintenanceTask,
    snoozeMinutes: Int = 15
  ): Boolean {
    ensureNotificationChannels(context)
    val triggerAt = NotificationEngine.computeMaintenanceDueEpochMillis(task)
    if (triggerAt <= System.currentTimeMillis() - 60_000L) return false
    val reqCode = ("maint_task_${task.id}").hashCode()
    val assignee = task.assignedMemberName.ifBlank { "Home Upkeep" }
    val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
      putExtra(EXTRA_NOTIFICATION_TITLE, "Home Care Due: ${task.title}")
      putExtra(
        EXTRA_NOTIFICATION_BODY,
        "${task.systemCategory.displayName} • $assignee${if (task.notes.isNotBlank()) " • ${task.notes.take(80)}" else ""}"
      )
      putExtra(EXTRA_NOTIFICATION_CHANNEL, CHANNEL_HOME_MAINTENANCE)
      putExtra(EXTRA_DEEP_LINK_URI, "familyos://maintenance")
      putExtra(EXTRA_NOTIFICATION_ID, reqCode)
      putExtra(EXTRA_ENTITY_TYPE, com.example.familyos.model.NotificationEntityType.MAINTENANCE_TASK.name)
      putExtra(EXTRA_ENTITY_ID, task.id)
      putExtra(EXTRA_SPACE_KEY, com.example.familyos.model.NotificationSpaceKey.MAINTENANCE.name)
      putExtra(EXTRA_IS_URGENT, task.status == com.example.familyos.model.MaintenanceTaskStatus.OVERDUE)
      putExtra(EXTRA_SUPPORTS_MARK_DONE, true)
      putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      reqCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    return scheduleExactOrFallbackAlarm(context, triggerAt, pendingIntent)
  }

  fun rearmAllMaintenanceAlarms(
    context: Context,
    tasks: List<com.example.familyos.model.MaintenanceTask>,
    enabled: Boolean = true,
    devicePrefs: com.example.familyos.model.DeviceNotificationPreferences =
      com.example.familyos.model.DeviceNotificationPreferences()
  ): Int {
    ensureNotificationChannels(context)
    var armed = 0
    for (task in tasks) {
      if (enabled && ScopeFilter.shouldNotifyMaintenanceTask(task, devicePrefs)) {
        if (scheduleMaintenanceAlarm(context, task, devicePrefs.defaultSnoozeMinutes)) {
          armed++
        }
      } else {
        cancelMaintenanceAlarm(context, task.id)
      }
    }
    return armed
  }

  fun rearmAllRelationshipAlarms(
    context: Context,
    people: List<com.example.familyos.model.RelationshipPerson>,
    milestones: List<com.example.familyos.model.RelationshipMilestone>,
    externalContacts: List<com.example.familyos.model.ExternalContact>,
    settings: ReminderSettings,
    devicePrefs: com.example.familyos.model.DeviceNotificationPreferences =
      com.example.familyos.model.DeviceNotificationPreferences(),
    annualGiftBudgetCents: Int = 120000,
    currencySymbol: String = "$"
  ): Int {
    ensureNotificationChannels(context)
    if (!settings.relationshipRemindersEnabled || !devicePrefs.relationshipAlertsEnabled) return 0
    val nowMillis = System.currentTimeMillis()
    val upcoming = RelationshipEngine.computeUpcomingDates(
      people = people,
      milestones = milestones,
      windowDays = settings.relationshipLeadDays.coerceIn(3, 60),
      nowMillis = nowMillis,
      annualGiftBudgetCents = annualGiftBudgetCents,
      externalContacts = externalContacts
    )
    var armed = 0
    upcoming.take(15).forEach { date ->
      val triggerCal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, date.daysUntil)
        set(Calendar.HOUR_OF_DAY, 9)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
      if (triggerCal.timeInMillis > nowMillis + 10_000L) {
        val reqCode = ("rel_milestone_${date.id}").hashCode()
        val giftText = if (date.includeGift && date.perGiftAmountCents > 0) {
          " • Gift ${CareOutreachHelper.formatGiftAmount(date.perGiftAmountCents, currencySymbol)}"
        } else ""
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
          putExtra(EXTRA_NOTIFICATION_TITLE, "Celebration: ${date.title}")
          putExtra(
            EXTRA_NOTIFICATION_BODY,
            "Reach out to ${date.personName.ifBlank { "family" }} via ${date.preferredCareChannel.shortLabel}$giftText"
          )
          putExtra(EXTRA_NOTIFICATION_CHANNEL, CHANNEL_RELATIONSHIP_CARE)
          putExtra(EXTRA_DEEP_LINK_URI, "familyos://relationships")
          putExtra(EXTRA_NOTIFICATION_ID, reqCode)
          putExtra(EXTRA_ENTITY_TYPE, com.example.familyos.model.NotificationEntityType.RELATIONSHIP_MILESTONE.name)
          putExtra(EXTRA_ENTITY_ID, date.id)
          putExtra(EXTRA_SPACE_KEY, com.example.familyos.model.NotificationSpaceKey.RELATIONSHIPS.name)
          putExtra(EXTRA_IS_URGENT, date.daysUntil == 0)
          putExtra(EXTRA_SUPPORTS_MARK_DONE, false)
          putExtra(EXTRA_SNOOZE_MINUTES, devicePrefs.defaultSnoozeMinutes)
        }
        val pi = PendingIntent.getBroadcast(
          context,
          reqCode,
          intent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrFallbackAlarm(context, triggerCal.timeInMillis, pi)
        armed++
      }
    }
    return armed
  }

  fun cancelFixedAlarm(context: Context, reqCode: Int) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, ReminderBroadcastReceiver::class.java)
    val pi = PendingIntent.getBroadcast(
      context,
      reqCode,
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    ) ?: return
    runCatching {
      alarmManager.cancel(pi)
      pi.cancel()
    }
  }

  fun rearmDailyBriefingAlarms(
    context: Context,
    devicePrefs: com.example.familyos.model.DeviceNotificationPreferences,
    morningSummaryBody: String = "Tap to open Today's FamilyOS schedule, meals, chores, and reminders.",
    eveningSummaryBody: String = "Preview tomorrow's calendar, dinner prep, and morning routines."
  ): Int {
    ensureNotificationChannels(context)
    val morningReq = "briefing_morning".hashCode()
    val eveningReq = "briefing_evening".hashCode()
    val weeklyEmailReq = "briefing_weekly_email".hashCode()
    var armed = 0

    if (devicePrefs.dailyBriefingAlertsEnabled && devicePrefs.morningBriefingEnabled) {
      val triggerAt = NotificationEngine.computeNextDailyTimeEpochMillis(devicePrefs.morningBriefingTime)
      val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
        putExtra(EXTRA_NOTIFICATION_TITLE, "Good Morning • FamilyOS Briefing")
        putExtra(EXTRA_NOTIFICATION_BODY, morningSummaryBody)
        putExtra(EXTRA_NOTIFICATION_CHANNEL, CHANNEL_DAILY_BRIEFING)
        putExtra(EXTRA_DEEP_LINK_URI, "familyos://today")
        putExtra(EXTRA_NOTIFICATION_ID, morningReq)
        putExtra(EXTRA_ENTITY_TYPE, com.example.familyos.model.NotificationEntityType.DAILY_BRIEFING.name)
        putExtra(EXTRA_ENTITY_ID, "morning")
        putExtra(EXTRA_SPACE_KEY, com.example.familyos.model.NotificationSpaceKey.DAILY_BRIEFING.name)
        putExtra(EXTRA_IS_URGENT, false)
        putExtra(EXTRA_SUPPORTS_MARK_DONE, false)
        putExtra(EXTRA_SNOOZE_MINUTES, devicePrefs.defaultSnoozeMinutes)
      }
      val pi = PendingIntent.getBroadcast(context, morningReq, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
      scheduleExactOrFallbackAlarm(context, triggerAt, pi)
      armed++
    } else {
      cancelFixedAlarm(context, morningReq)
    }

    if (devicePrefs.dailyBriefingAlertsEnabled && devicePrefs.eveningBriefingEnabled) {
      val triggerAt = NotificationEngine.computeNextDailyTimeEpochMillis(devicePrefs.eveningBriefingTime)
      val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
        putExtra(EXTRA_NOTIFICATION_TITLE, "Evening Prep • Tomorrow in FamilyOS")
        putExtra(EXTRA_NOTIFICATION_BODY, eveningSummaryBody)
        putExtra(EXTRA_NOTIFICATION_CHANNEL, CHANNEL_DAILY_BRIEFING)
        putExtra(EXTRA_DEEP_LINK_URI, "familyos://calendar")
        putExtra(EXTRA_NOTIFICATION_ID, eveningReq)
        putExtra(EXTRA_ENTITY_TYPE, com.example.familyos.model.NotificationEntityType.DAILY_BRIEFING.name)
        putExtra(EXTRA_ENTITY_ID, "evening")
        putExtra(EXTRA_SPACE_KEY, com.example.familyos.model.NotificationSpaceKey.DAILY_BRIEFING.name)
        putExtra(EXTRA_IS_URGENT, false)
        putExtra(EXTRA_SUPPORTS_MARK_DONE, false)
        putExtra(EXTRA_SNOOZE_MINUTES, devicePrefs.defaultSnoozeMinutes)
      }
      val pi = PendingIntent.getBroadcast(context, eveningReq, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
      scheduleExactOrFallbackAlarm(context, triggerAt, pi)
      armed++
    } else {
      cancelFixedAlarm(context, eveningReq)
    }

    if (devicePrefs.dailyBriefingAlertsEnabled && devicePrefs.weeklyEmailReminderEnabled) {
      val triggerAt = NotificationEngine.computeNextWeeklyTimeEpochMillis(
        devicePrefs.weeklyEmailReminderDay,
        devicePrefs.weeklyEmailReminderTime
      )
      val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
        putExtra(EXTRA_NOTIFICATION_TITLE, "Weekly Family Briefing Email Ready")
        putExtra(EXTRA_NOTIFICATION_BODY, "Tap to review and send this week's household email with PDF & .ics attachments.")
        putExtra(EXTRA_NOTIFICATION_CHANNEL, CHANNEL_DAILY_BRIEFING)
        putExtra(EXTRA_DEEP_LINK_URI, "familyos://reminders")
        putExtra(EXTRA_NOTIFICATION_ID, weeklyEmailReq)
        putExtra(EXTRA_ENTITY_TYPE, com.example.familyos.model.NotificationEntityType.EMAIL_DIGEST.name)
        putExtra(EXTRA_ENTITY_ID, "weekly_email")
        putExtra(EXTRA_SPACE_KEY, com.example.familyos.model.NotificationSpaceKey.DAILY_BRIEFING.name)
        putExtra(EXTRA_IS_URGENT, false)
        putExtra(EXTRA_SUPPORTS_MARK_DONE, false)
        putExtra(EXTRA_SNOOZE_MINUTES, devicePrefs.defaultSnoozeMinutes)
      }
      val pi = PendingIntent.getBroadcast(context, weeklyEmailReq, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
      scheduleExactOrFallbackAlarm(context, triggerAt, pi)
      armed++
    } else {
      cancelFixedAlarm(context, weeklyEmailReq)
    }

    return armed
  }

  fun postMaintenanceDigestNotification(
    context: Context,
    overdueTasks: List<com.example.familyos.model.MaintenanceTask>,
    dueSoonTasks: List<com.example.familyos.model.MaintenanceTask>
  ): Boolean {
    if (overdueTasks.isEmpty() && dueSoonTasks.isEmpty()) return false
    val title = when {
      overdueTasks.isNotEmpty() && dueSoonTasks.isNotEmpty() ->
        "${overdueTasks.size} Overdue & ${dueSoonTasks.size} Due Home Maintenance Tasks"
      overdueTasks.isNotEmpty() ->
        "${overdueTasks.size} Overdue Home Maintenance Task(s)"
      else ->
        "${dueSoonTasks.size} Home Maintenance Task(s) Due Soon"
    }
    val top = (overdueTasks + dueSoonTasks).take(3).joinToString(", ") { it.title }
    return dispatchSystemNotification(
      context = context,
      channelId = CHANNEL_HOME_MAINTENANCE,
      notificationId = 5008,
      title = title,
      body = "Home care checklist: $top. Tap to log or complete.",
      deepLinkUri = "familyos://maintenance",
      entityType = com.example.familyos.model.NotificationEntityType.MAINTENANCE_TASK,
      entityId = (overdueTasks.firstOrNull() ?: dueSoonTasks.firstOrNull())?.id.orEmpty(),
      spaceKey = com.example.familyos.model.NotificationSpaceKey.MAINTENANCE,
      isUrgent = overdueTasks.isNotEmpty(),
      supportsMarkDone = (overdueTasks.size + dueSoonTasks.size) == 1
    )
  }

  fun postRelationshipDigestNotification(
    context: Context,
    upcomingDates: List<UpcomingRelationshipDate>,
    overdueCheckInsCount: Int
  ): Boolean {
    if (upcomingDates.isEmpty() && overdueCheckInsCount <= 0) return false
    val first = upcomingDates.firstOrNull()
    val title = when {
      first != null && first.daysUntil == 0 -> "Today: ${first.title}"
      first != null && first.daysUntil == 1 -> "Tomorrow: ${first.title}"
      upcomingDates.isNotEmpty() -> "${upcomingDates.size} Upcoming Family Celebration(s)"
      else -> "$overdueCheckInsCount Relationship Check-In(s) Overdue"
    }
    val body = buildString {
      if (upcomingDates.isNotEmpty()) {
        append(upcomingDates.take(3).joinToString(" • ") { "${it.title} (${if (it.daysUntil == 0) "today" else "in ${it.daysUntil}d"})" })
      }
      if (overdueCheckInsCount > 0) {
        if (isNotEmpty()) append(" • ")
        append("$overdueCheckInsCount check-in(s) overdue")
      }
    }
    return dispatchSystemNotification(
      context = context,
      channelId = CHANNEL_RELATIONSHIP_CARE,
      notificationId = 5009,
      title = title,
      body = body,
      deepLinkUri = "familyos://relationships",
      entityType = com.example.familyos.model.NotificationEntityType.RELATIONSHIP_MILESTONE,
      entityId = first?.id.orEmpty(),
      spaceKey = com.example.familyos.model.NotificationSpaceKey.RELATIONSHIPS,
      isUrgent = first?.daysUntil == 0,
      supportsMarkDone = false
    )
  }

  fun postBudgetAlertNotification(
    context: Context,
    title: String,
    body: String,
    deepLinkUri: String = "familyos://budget"
  ): Boolean {
    return dispatchSystemNotification(
      context = context,
      channelId = CHANNEL_BUDGET_ALERTS,
      notificationId = 5010,
      title = title,
      body = body,
      deepLinkUri = deepLinkUri,
      entityType = com.example.familyos.model.NotificationEntityType.BUDGET_ALERT,
      entityId = "",
      spaceKey = com.example.familyos.model.NotificationSpaceKey.BUDGET,
      isUrgent = false,
      supportsMarkDone = false
    )
  }

  fun scheduleSnoozeAlarm(
    context: Context,
    triggerAtMillis: Long,
    notificationId: Int,
    channelId: String,
    title: String,
    body: String,
    deepLinkUri: String,
    entityType: com.example.familyos.model.NotificationEntityType,
    entityId: String,
    spaceKey: com.example.familyos.model.NotificationSpaceKey,
    isUrgent: Boolean,
    supportsMarkDone: Boolean,
    snoozeMinutes: Int,
    recordId: String = ""
  ) {
    ensureNotificationChannels(context)
    val reqCode = ("snooze_${notificationId}_${entityId}").hashCode()
    val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
      putExtra(EXTRA_NOTIFICATION_TITLE, title)
      putExtra(EXTRA_NOTIFICATION_BODY, body)
      putExtra(EXTRA_NOTIFICATION_CHANNEL, channelId)
      putExtra(EXTRA_DEEP_LINK_URI, deepLinkUri)
      putExtra(EXTRA_NOTIFICATION_ID, notificationId)
      putExtra(EXTRA_ENTITY_TYPE, entityType.name)
      putExtra(EXTRA_ENTITY_ID, entityId)
      putExtra(EXTRA_SPACE_KEY, spaceKey.name)
      putExtra(EXTRA_IS_URGENT, isUrgent)
      putExtra(EXTRA_SUPPORTS_MARK_DONE, supportsMarkDone)
      putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
      putExtra(EXTRA_RECORD_ID, recordId)
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      reqCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    scheduleExactOrFallbackAlarm(context, triggerAtMillis, pendingIntent)
  }

  fun postFinanceBillNotification(
    context: Context,
    title: String,
    body: String,
    billId: String = "",
    deepLinkUri: String = "familyos://finance_bills",
    isUrgent: Boolean = false,
    snoozeMinutes: Int = 60
  ): Boolean {
    val notifId = if (billId.isNotBlank()) ("fin_bill_$billId").hashCode() else 5201
    return dispatchSystemNotification(
      context = context,
      channelId = CHANNEL_FINANCE_BILLS,
      notificationId = notifId,
      title = title,
      body = body,
      deepLinkUri = deepLinkUri,
      entityType = com.example.familyos.model.NotificationEntityType.FINANCE_BILL,
      entityId = billId,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.FINANCE,
      isUrgent = isUrgent,
      supportsMarkDone = billId.isNotBlank(),
      snoozeMinutes = snoozeMinutes
    )
  }

  fun postFinanceForesightWarningNotification(
    context: Context,
    warningId: String,
    title: String,
    body: String,
    isCritical: Boolean = true,
    snoozeMinutes: Int = 60
  ): Boolean {
    val notifId = ("fin_foresight_$warningId").hashCode()
    return dispatchSystemNotification(
      context = context,
      channelId = CHANNEL_FINANCE_FORESIGHT_URGENT,
      notificationId = notifId,
      title = title,
      body = body,
      deepLinkUri = "familyos://finance_foresight",
      entityType = com.example.familyos.model.NotificationEntityType.FINANCE_FORESIGHT,
      entityId = warningId,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.FINANCE_FORESIGHT,
      isUrgent = isCritical,
      supportsMarkDone = false,
      snoozeMinutes = snoozeMinutes
    )
  }

  fun postHomeBankTransferApprovalNotification(
    context: Context,
    transferRequestId: String,
    title: String,
    body: String,
    snoozeMinutes: Int = 30
  ): Boolean {
    val notifId = ("hb_transfer_$transferRequestId").hashCode()
    return dispatchSystemNotification(
      context = context,
      channelId = CHANNEL_HOME_BANK_APPROVALS,
      notificationId = notifId,
      title = title,
      body = body,
      deepLinkUri = "familyos://finance_homebank",
      entityType = com.example.familyos.model.NotificationEntityType.HOME_BANK_TRANSFER,
      entityId = transferRequestId,
      spaceKey = com.example.familyos.model.NotificationSpaceKey.HOME_BANK,
      isUrgent = true,
      supportsMarkDone = transferRequestId.isNotBlank(),
      snoozeMinutes = snoozeMinutes
    )
  }

  private fun shadeGroupForSpace(spaceKey: com.example.familyos.model.NotificationSpaceKey): Pair<String, Int> =
    when (spaceKey) {
      com.example.familyos.model.NotificationSpaceKey.KITCHEN -> SHADE_GROUP_KITCHEN to SUMMARY_ID_KITCHEN
      com.example.familyos.model.NotificationSpaceKey.CALENDAR -> SHADE_GROUP_CALENDAR to SUMMARY_ID_CALENDAR
      com.example.familyos.model.NotificationSpaceKey.CHORES -> SHADE_GROUP_CHORES to SUMMARY_ID_CHORES
      com.example.familyos.model.NotificationSpaceKey.MAINTENANCE -> SHADE_GROUP_MAINTENANCE to SUMMARY_ID_MAINTENANCE
      com.example.familyos.model.NotificationSpaceKey.WARDROBE -> SHADE_GROUP_WARDROBE to SUMMARY_ID_WARDROBE
      com.example.familyos.model.NotificationSpaceKey.BODY_CARE -> SHADE_GROUP_BODY_CARE to SUMMARY_ID_BODY_CARE
      com.example.familyos.model.NotificationSpaceKey.RELATIONSHIPS -> SHADE_GROUP_RELATIONSHIPS to SUMMARY_ID_RELATIONSHIPS
      com.example.familyos.model.NotificationSpaceKey.BUDGET -> SHADE_GROUP_BUDGET to SUMMARY_ID_BUDGET
      com.example.familyos.model.NotificationSpaceKey.FINANCE -> SHADE_GROUP_FINANCE to SUMMARY_ID_FINANCE
      com.example.familyos.model.NotificationSpaceKey.FINANCE_FORESIGHT -> SHADE_GROUP_FORESIGHT to SUMMARY_ID_FORESIGHT
      com.example.familyos.model.NotificationSpaceKey.HOME_BANK -> SHADE_GROUP_HOME_BANK to SUMMARY_ID_HOME_BANK
      com.example.familyos.model.NotificationSpaceKey.DAILY_BRIEFING -> SHADE_GROUP_BRIEFING to SUMMARY_ID_BRIEFING
      com.example.familyos.model.NotificationSpaceKey.HOUSEHOLD_SYNC -> SHADE_GROUP_HOUSEHOLD to SUMMARY_ID_HOUSEHOLD
      com.example.familyos.model.NotificationSpaceKey.LIBRARY_GROWTH -> SHADE_GROUP_HOUSEHOLD to SUMMARY_ID_HOUSEHOLD
    }

  private fun persistNotificationRecordAsync(
    context: Context,
    record: com.example.familyos.model.NotificationInboxRecord
  ) {
    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
      runCatching {
        val repo = com.example.familyos.data.repository.MealPlanningRepository(
          com.example.familyos.data.local.AppDatabase.getDatabase(context.applicationContext)
        )
        repo.insertNotificationRecord(record)
      }
    }
  }

  fun dispatchSystemNotification(
    context: Context,
    channelId: String,
    notificationId: Int,
    title: String,
    body: String,
    deepLinkUri: String,
    entityType: com.example.familyos.model.NotificationEntityType =
      com.example.familyos.model.NotificationEntityType.ACTIVITY,
    entityId: String = "",
    spaceKey: com.example.familyos.model.NotificationSpaceKey = NotificationEngine.spaceKeyForChannel(channelId),
    isUrgent: Boolean = false,
    supportsMarkDone: Boolean = false,
    snoozeMinutes: Int = 15,
    recordId: String = "notif_${java.util.UUID.randomUUID()}",
    persistToInbox: Boolean = true
  ): Boolean {
    ensureNotificationChannels(context)

    if (persistToInbox) {
      persistNotificationRecordAsync(
        context = context,
        record = com.example.familyos.model.NotificationInboxRecord(
          id = recordId,
          androidNotificationId = notificationId,
          channelId = channelId,
          spaceKey = spaceKey,
          title = title,
          body = body,
          deepLinkUri = deepLinkUri,
          entityType = entityType,
          entityId = entityId,
          isUrgent = isUrgent,
          actionStatus = com.example.familyos.model.NotificationActionStatus.DELIVERED
        )
      )
    }

    if (!hasNotificationPermission(context)) {
      return false
    }

    val tapIntent = Intent(context, MainActivity::class.java).apply {
      action = Intent.ACTION_VIEW
      data = Uri.parse(deepLinkUri)
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentPendingIntent = PendingIntent.getActivity(
      context,
      notificationId,
      tapIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val (shadeGroupKey, summaryId) = shadeGroupForSpace(spaceKey)
    val builder = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(com.example.R.drawable.ic_notification_sanctuary)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setCategory(
        if (isUrgent) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER
      )
      .setPriority(
        if (isUrgent) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT
      )
      .setGroup(shadeGroupKey)
      .setAutoCancel(true)
      .setContentIntent(contentPendingIntent)

    // Action 1: Direct contextual completion action in notification shade
    if (supportsMarkDone && entityId.isNotBlank()) {
      val primaryActionLabel = when (entityType) {
        com.example.familyos.model.NotificationEntityType.FINANCE_BILL -> "Mark Paid"
        com.example.familyos.model.NotificationEntityType.HOME_BANK_TRANSFER -> "Approve"
        else -> "Mark Done"
      }
      val doneIntent = Intent(context, NotificationActionReceiver::class.java).apply {
        action = NotificationActionReceiver.ACTION_MARK_DONE
        putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        putExtra(EXTRA_ENTITY_TYPE, entityType.name)
        putExtra(EXTRA_ENTITY_ID, entityId)
        putExtra(EXTRA_RECORD_ID, recordId)
        putExtra(EXTRA_NOTIFICATION_TITLE, title)
      }
      val donePending = PendingIntent.getBroadcast(
        context,
        ("done_${notificationId}_$recordId").hashCode(),
        doneIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )
      builder.addAction(
        android.R.drawable.checkbox_on_background,
        primaryActionLabel,
        donePending
      )
    }

    // Action 2: Direct "Snooze" in notification shade
    val effectiveSnooze = snoozeMinutes.coerceIn(5, 180)
    val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
      action = NotificationActionReceiver.ACTION_SNOOZE
      putExtra(EXTRA_NOTIFICATION_ID, notificationId)
      putExtra(EXTRA_NOTIFICATION_CHANNEL, channelId)
      putExtra(EXTRA_NOTIFICATION_TITLE, title)
      putExtra(EXTRA_NOTIFICATION_BODY, body)
      putExtra(EXTRA_DEEP_LINK_URI, deepLinkUri)
      putExtra(EXTRA_ENTITY_TYPE, entityType.name)
      putExtra(EXTRA_ENTITY_ID, entityId)
      putExtra(EXTRA_SPACE_KEY, spaceKey.name)
      putExtra(EXTRA_IS_URGENT, isUrgent)
      putExtra(EXTRA_SUPPORTS_MARK_DONE, supportsMarkDone)
      putExtra(EXTRA_SNOOZE_MINUTES, effectiveSnooze)
      putExtra(EXTRA_RECORD_ID, recordId)
    }
    val snoozePending = PendingIntent.getBroadcast(
      context,
      ("snooze_act_${notificationId}_$recordId").hashCode(),
      snoozeIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    builder.addAction(
      android.R.drawable.ic_lock_idle_alarm,
      "Snooze ${NotificationEngine.formatSnoozeLabel(effectiveSnooze)}",
      snoozePending
    )

    // Action 3: Direct contextual "Open" jump action
    val openLabel = when (entityType) {
      com.example.familyos.model.NotificationEntityType.FINANCE_FORESIGHT -> "Open Foresight"
      else -> "Open"
    }
    builder.addAction(
      android.R.drawable.ic_menu_view,
      openLabel,
      contentPendingIntent
    )

    val summaryNotification = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(com.example.R.drawable.ic_notification_sanctuary)
      .setContentTitle("${spaceKey.displayName} Alerts")
      .setContentText(title)
      .setGroup(shadeGroupKey)
      .setGroupSummary(true)
      .setAutoCancel(true)
      .setContentIntent(contentPendingIntent)
      .build()

    return try {
      val nm = NotificationManagerCompat.from(context)
      nm.notify(notificationId, builder.build())
      nm.notify(summaryId, summaryNotification)
      true
    } catch (_: SecurityException) {
      false
    }
  }
}

class ReminderBroadcastReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val pendingResult = goAsync()
    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
      try {
        val title = intent.getStringExtra(FamilyNotificationHelper.EXTRA_NOTIFICATION_TITLE)
          ?: "FamilyOS Reminder"
        val body = intent.getStringExtra(FamilyNotificationHelper.EXTRA_NOTIFICATION_BODY)
          ?: "You have an upcoming household reminder."
        val channel = intent.getStringExtra(FamilyNotificationHelper.EXTRA_NOTIFICATION_CHANNEL)
          ?: FamilyNotificationHelper.CHANNEL_MEAL_PREP
        val defaultDeepLink = when (channel) {
          FamilyNotificationHelper.CHANNEL_MEAL_PREP -> "familyos://cookbook"
          FamilyNotificationHelper.CHANNEL_CALENDAR_EVENTS -> "familyos://calendar"
          FamilyNotificationHelper.CHANNEL_CHORE_REMINDERS -> "familyos://chores"
          FamilyNotificationHelper.CHANNEL_HOME_MAINTENANCE -> "familyos://maintenance"
          FamilyNotificationHelper.CHANNEL_WARDROBE_REMINDERS -> "familyos://wardrobe"
          FamilyNotificationHelper.CHANNEL_BODY_CARE_REMINDERS -> "familyos://bodycare"
          FamilyNotificationHelper.CHANNEL_RELATIONSHIP_CARE -> "familyos://relationships"
          FamilyNotificationHelper.CHANNEL_BUDGET_ALERTS -> "familyos://budget"
          FamilyNotificationHelper.CHANNEL_FINANCE_BILLS -> "familyos://finance_bills"
          FamilyNotificationHelper.CHANNEL_FINANCE_FORESIGHT_URGENT -> "familyos://finance_foresight"
          FamilyNotificationHelper.CHANNEL_HOME_BANK_APPROVALS -> "familyos://finance_homebank"
          FamilyNotificationHelper.CHANNEL_DAILY_BRIEFING -> "familyos://today"
          else -> "familyos://reminders"
        }
        val deepLink = intent.getStringExtra(FamilyNotificationHelper.EXTRA_DEEP_LINK_URI) ?: defaultDeepLink
        val notifId = intent.getIntExtra(FamilyNotificationHelper.EXTRA_NOTIFICATION_ID, 1001)
        val entityType = intent.getStringExtra(FamilyNotificationHelper.EXTRA_ENTITY_TYPE)?.let { raw ->
          runCatching { com.example.familyos.model.NotificationEntityType.valueOf(raw) }.getOrNull()
        } ?: com.example.familyos.model.NotificationEntityType.ACTIVITY
        val entityId = intent.getStringExtra(FamilyNotificationHelper.EXTRA_ENTITY_ID).orEmpty()
        val spaceKey = intent.getStringExtra(FamilyNotificationHelper.EXTRA_SPACE_KEY)?.let { raw ->
          runCatching { com.example.familyos.model.NotificationSpaceKey.valueOf(raw) }.getOrNull()
        } ?: NotificationEngine.spaceKeyForChannel(channel)
        val isUrgent = intent.getBooleanExtra(FamilyNotificationHelper.EXTRA_IS_URGENT, false)
        val supportsMarkDone = intent.getBooleanExtra(FamilyNotificationHelper.EXTRA_SUPPORTS_MARK_DONE, false)
        val existingRecordId = intent.getStringExtra(FamilyNotificationHelper.EXTRA_RECORD_ID).orEmpty()

        val settingsStorage = com.example.familyos.data.local.SettingsStorageManager(context)
        val devicePrefs = settingsStorage.getCurrentBundle().deviceNotificationPrefs
        val snoozeMinutes = intent.getIntExtra(
          FamilyNotificationHelper.EXTRA_SNOOZE_MINUTES,
          devicePrefs.defaultSnoozeMinutes
        )

        // 1. Respect per-space device mute
        if (!ScopeFilter.isSpaceEnabledOnDevice(spaceKey, devicePrefs)) {
          return@launch
        }

        // 2. Skip stale / soft-deleted / already-completed tasks
        val db = com.example.familyos.data.local.AppDatabase.getDatabase(context.applicationContext)
        val repo = com.example.familyos.data.repository.MealPlanningRepository(db)
        if (entityType == com.example.familyos.model.NotificationEntityType.CHORE && entityId.isNotBlank()) {
          val latestChore = repo.getChoreById(entityId)
          if (latestChore != null &&
            (latestChore.isDeleted ||
              latestChore.status != com.example.familyos.model.ChoreStatus.PENDING ||
              !ScopeFilter.shouldNotifyChore(latestChore, devicePrefs))
          ) {
            return@launch
          }
        } else if (entityType == com.example.familyos.model.NotificationEntityType.MEAL && entityId.isNotBlank()) {
          val latestMeal = repo.getPlannedMealById(entityId)
          if (latestMeal != null &&
            (latestMeal.prepStatus == com.example.familyos.model.PrepStatus.SERVED ||
              !ScopeFilter.shouldNotifyMeal(latestMeal, devicePrefs))
          ) {
            return@launch
          }
        } else if (entityType == com.example.familyos.model.NotificationEntityType.MAINTENANCE_TASK && entityId.isNotBlank()) {
          val latestTask = repo.getCurrentMaintenanceTasksSnapshot().firstOrNull { it.id == entityId }
          if (latestTask != null &&
            (latestTask.status == com.example.familyos.model.MaintenanceTaskStatus.COMPLETED ||
              !ScopeFilter.shouldNotifyMaintenanceTask(latestTask, devicePrefs))
          ) {
            return@launch
          }
        } else if (entityType == com.example.familyos.model.NotificationEntityType.FINANCE_BILL && entityId.isNotBlank()) {
          val financeRepo = com.example.familyos.data.repository.FinanceRepository(db)
          val bill = financeRepo.getRecurringExpensesSnapshot().firstOrNull { it.id == entityId }
          if (bill != null && bill.paidThisMonth) {
            return@launch
          }
        } else if (entityType == com.example.familyos.model.NotificationEntityType.HOME_BANK_TRANSFER && entityId.isNotBlank()) {
          val financeRepo = com.example.familyos.data.repository.FinanceRepository(db)
          val req = financeRepo.getHomeBankTransferRequestsSnapshot().firstOrNull { it.id == entityId }
          if (req != null && req.status != com.example.familyos.model.TransferRequestStatus.PENDING_REAL_ACTION) {
            return@launch
          }
        }

        val recordId = existingRecordId.ifBlank { "notif_${java.util.UUID.randomUUID()}" }

        // 3. Quiet Hours evaluation & automatic deferral until quiet hours end
        val decision = QuietHoursEvaluator.evaluateDeliveryForSpace(
          nowMillis = System.currentTimeMillis(),
          prefs = devicePrefs,
          spaceKey = spaceKey,
          isUrgent = isUrgent
        )
        if (decision is DeliveryDecision.DeferUntil) {
          FamilyNotificationHelper.scheduleSnoozeAlarm(
            context = context,
            triggerAtMillis = decision.targetEpochMillis,
            notificationId = notifId,
            channelId = channel,
            title = title,
            body = body,
            deepLinkUri = deepLink,
            entityType = entityType,
            entityId = entityId,
            spaceKey = spaceKey,
            isUrgent = isUrgent,
            supportsMarkDone = supportsMarkDone,
            snoozeMinutes = snoozeMinutes,
            recordId = recordId
          )
          repo.insertNotificationRecord(
            com.example.familyos.model.NotificationInboxRecord(
              id = recordId,
              androidNotificationId = notifId,
              channelId = channel,
              spaceKey = spaceKey,
              title = title,
              body = "$body (Held for ${decision.reason})",
              deepLinkUri = deepLink,
              entityType = entityType,
              entityId = entityId,
              isRead = false,
              actionStatus = com.example.familyos.model.NotificationActionStatus.DEFERRED_QUIET_HOURS,
              snoozedUntilMillis = decision.targetEpochMillis,
              isUrgent = isUrgent
            )
          )
          return@launch
        }

        // 4. Deliver rich grouped Android notification with shade actions & save to Inbox
        FamilyNotificationHelper.dispatchSystemNotification(
          context = context,
          channelId = channel,
          notificationId = notifId,
          title = title,
          body = body,
          deepLinkUri = deepLink,
          entityType = entityType,
          entityId = entityId,
          spaceKey = spaceKey,
          isUrgent = isUrgent,
          supportsMarkDone = supportsMarkDone,
          snoozeMinutes = snoozeMinutes,
          recordId = recordId,
          persistToInbox = true
        )
      } catch (_: Exception) {
      } finally {
        pendingResult.finish()
      }
    }
  }
}
