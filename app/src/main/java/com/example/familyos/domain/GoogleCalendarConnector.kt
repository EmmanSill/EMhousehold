package com.example.familyos.domain

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.familyos.model.ReminderCategory
import com.example.familyos.model.ReminderSettings
import com.example.familyos.model.ScheduledReminderItem
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class MealReminderTiming(
  val servingTimeFormatted: String,
  val prepStartTimeFormatted: String,
  val reminderTimeFormatted: String,
  val totalPrepAndCookMinutes: Int,
  val leadMinutes: Int,
  val reminderEpochMillis: Long,
  val prepStartEpochMillis: Long,
  val servingEpochMillis: Long
)

data class CalendarSyncSummary(
  val syncedCount: Int,
  val calendarDisplayName: String,
  val usedFallbackIntent: Boolean,
  val message: String,
  val syncedEventCount: Int = 0,
  val syncedMealCount: Int = 0
)

object GoogleCalendarConnector {

  fun calculateEventEpochRange(event: FamilyCalendarEvent): Pair<Long, Long> {
    val startCal = Calendar.getInstance()
    val endCal = Calendar.getInstance()
    try {
      val dateParts = event.dateString.split("-")
      if (dateParts.size == 3) {
        val y = dateParts[0].toInt()
        val m = dateParts[1].toInt() - 1
        val d = dateParts[2].toInt()
        startCal.set(Calendar.YEAR, y)
        startCal.set(Calendar.MONTH, m)
        startCal.set(Calendar.DAY_OF_MONTH, d)
        endCal.set(Calendar.YEAR, y)
        endCal.set(Calendar.MONTH, m)
        endCal.set(Calendar.DAY_OF_MONTH, d)
      }
    } catch (_: Exception) {}

    if (event.allDay) {
      startCal.set(Calendar.HOUR_OF_DAY, 0)
      startCal.set(Calendar.MINUTE, 0)
      startCal.set(Calendar.SECOND, 0)
      startCal.set(Calendar.MILLISECOND, 0)
      endCal.timeInMillis = startCal.timeInMillis
      endCal.add(Calendar.DAY_OF_YEAR, 1)
      return startCal.timeInMillis to endCal.timeInMillis
    }

    val startParts = event.startTime.split(":")
    val sHour = startParts.getOrNull(0)?.trim()?.toIntOrNull()?.coerceIn(0, 23) ?: 9
    val sMin = startParts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    startCal.set(Calendar.HOUR_OF_DAY, sHour)
    startCal.set(Calendar.MINUTE, sMin)
    startCal.set(Calendar.SECOND, 0)
    startCal.set(Calendar.MILLISECOND, 0)

    val endParts = event.endTime.split(":")
    val eHour = endParts.getOrNull(0)?.trim()?.toIntOrNull()?.coerceIn(0, 23) ?: (sHour + 1).coerceAtMost(23)
    val eMin = endParts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceIn(0, 59) ?: sMin
    endCal.set(Calendar.HOUR_OF_DAY, eHour)
    endCal.set(Calendar.MINUTE, eMin)
    endCal.set(Calendar.SECOND, 0)
    endCal.set(Calendar.MILLISECOND, 0)

    val startMillis = startCal.timeInMillis
    val rawEndMillis = endCal.timeInMillis
    val endMillis = if (rawEndMillis > startMillis) rawEndMillis else startMillis + 60 * 60_000L
    return startMillis to endMillis
  }

  fun buildFamilyEventCalendarDescription(event: FamilyCalendarEvent): String {
    return buildString {
      appendLine("FamilyOS ${event.eventCategory.displayName}: ${event.title}")
      if (event.allDay) {
        appendLine("• Schedule: All-Day Event (${event.dateString})")
      } else {
        appendLine("• Schedule: ${event.dateString} from ${event.startTime} to ${event.endTime}")
      }
      if (event.memberNames.isNotEmpty()) {
        appendLine("• Family Members: ${event.memberNames.joinToString(", ")}")
      }
      if (event.locationOrNote.isNotBlank()) {
        appendLine("• Location / Notes: ${event.locationOrNote}")
      }
      if (event.weatherTag.isNotBlank()) {
        appendLine("• Weather Note: ${event.weatherTag}")
      }
      appendLine()
      appendLine("Open FamilyOS Calendar: familyos://calendar")
    }
  }

  fun launchGoogleCalendarEventIntent(
    context: Context,
    event: FamilyCalendarEvent
  ) {
    val (startMillis, endMillis) = calculateEventEpochRange(event)
    val eventTitle = "📅 ${event.title}"
    val description = buildFamilyEventCalendarDescription(event)
    val location = event.locationOrNote.ifBlank { "FamilyOS Household" }

    val insertIntent = Intent(Intent.ACTION_INSERT).apply {
      data = CalendarContract.Events.CONTENT_URI
      putExtra(CalendarContract.Events.TITLE, eventTitle)
      putExtra(CalendarContract.Events.DESCRIPTION, description)
      putExtra(CalendarContract.Events.EVENT_LOCATION, location)
      putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
      putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
      putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, event.allDay)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    try {
      context.startActivity(insertIntent)
    } catch (_: Exception) {
      launchGoogleCalendarWebFallback(
        context = context,
        title = eventTitle,
        description = description,
        startEpochMillis = startMillis,
        endEpochMillis = endMillis
      )
    }
  }

  /**
   * Opens Google Calendar / Android Calendar composer for an upcoming family birthday,
   * anniversary, or milestone from the Relationships Hub.
   */
  fun launchGoogleCalendarRelationshipMilestoneIntent(
    context: Context,
    upcoming: UpcomingRelationshipDate
  ) {
    val startCal = Calendar.getInstance()
    try {
      val parts = upcoming.nextOccurrenceDateString.split("-")
      if (parts.size == 3) {
        startCal.set(Calendar.YEAR, parts[0].toInt())
        startCal.set(Calendar.MONTH, parts[1].toInt() - 1)
        startCal.set(Calendar.DAY_OF_MONTH, parts[2].toInt())
      }
    } catch (_: Exception) {}
    startCal.set(Calendar.HOUR_OF_DAY, 9)
    startCal.set(Calendar.MINUTE, 0)
    startCal.set(Calendar.SECOND, 0)
    startCal.set(Calendar.MILLISECOND, 0)
    val startMillis = startCal.timeInMillis
    val endMillis = startMillis + 60 * 60_000L

    val eventTitle = "💛 ${upcoming.title}"
    val description = buildString {
      appendLine("FamilyOS Relationship ${upcoming.milestoneType.displayName}")
      if (upcoming.personName.isNotBlank()) appendLine("• Person: ${upcoming.personName}")
      val yearsLabel = RelationshipEngine.formatMilestoneYearsLabel(upcoming.milestoneType, upcoming.yearsCount)
      if (yearsLabel.isNotBlank()) appendLine("• Milestone: $yearsLabel")
      if (upcoming.notes.isNotBlank()) appendLine("• Notes: ${upcoming.notes}")
      appendLine()
      appendLine("Open FamilyOS Relationships: familyos://relationships")
    }

    val insertIntent = Intent(Intent.ACTION_INSERT).apply {
      data = CalendarContract.Events.CONTENT_URI
      putExtra(CalendarContract.Events.TITLE, eventTitle)
      putExtra(CalendarContract.Events.DESCRIPTION, description)
      putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
      putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
      context.startActivity(insertIntent)
    } catch (_: Exception) {
      launchGoogleCalendarWebFallback(context, eventTitle, description, startMillis, endMillis)
    }
  }

  fun calculateMealTiming(
    meal: PlannedMeal,
    recipe: Recipe?,
    fallbackLeadMinutes: Int = 30
  ): MealReminderTiming {
    val leadMins = if (meal.reminderLeadMinutes > 0) meal.reminderLeadMinutes else fallbackLeadMinutes
    val prepAndCookMins = if (recipe != null) {
      (recipe.prepTimeMinutes + recipe.cookTimeMinutes).coerceAtLeast(10)
    } else {
      30
    }

    val cal = Calendar.getInstance()
    try {
      val dateParts = meal.dateString.split("-")
      if (dateParts.size == 3) {
        cal.set(Calendar.YEAR, dateParts[0].toInt())
        cal.set(Calendar.MONTH, dateParts[1].toInt() - 1)
        cal.set(Calendar.DAY_OF_MONTH, dateParts[2].toInt())
      }
    } catch (_: Exception) {}

    val timeParts = meal.servingTime.split(":")
    val hour = timeParts.getOrNull(0)?.trim()?.toIntOrNull()?.coerceIn(0, 23) ?: 18
    val minute = timeParts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceIn(0, 59) ?: 30
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)

    val servingEpoch = cal.timeInMillis
    val prepStartEpoch = servingEpoch - prepAndCookMins * 60_000L
    val reminderEpoch = prepStartEpoch - leadMins * 60_000L

    val timeFmt = SimpleDateFormat("HH:mm", Locale.US)
    val servingFormatted = timeFmt.format(Date(servingEpoch))
    val prepStartFormatted = timeFmt.format(Date(prepStartEpoch))
    val reminderFormatted = timeFmt.format(Date(reminderEpoch))

    return MealReminderTiming(
      servingTimeFormatted = servingFormatted,
      prepStartTimeFormatted = prepStartFormatted,
      reminderTimeFormatted = reminderFormatted,
      totalPrepAndCookMinutes = prepAndCookMins,
      leadMinutes = leadMins,
      reminderEpochMillis = reminderEpoch,
      prepStartEpochMillis = prepStartEpoch,
      servingEpochMillis = servingEpoch
    )
  }

  fun buildMealCookbookDeepLink(recipe: Recipe?): String {
    return if (recipe != null && recipe.id.isNotBlank()) {
      "familyos://cookbook/${recipe.id}"
    } else {
      "familyos://cookbook"
    }
  }

  /**
   * Parses a `familyos://cookbook` or `familyos://cookbook/{recipeId}` URI.
   * Returns null if the URI is not a Cookbook deep link.
   * Returns an empty string if it points to the main Cookbook library without a specific recipe ID.
   */
  fun extractCookbookRecipeId(uriString: String): String? {
    val clean = uriString.trim()
    if (!clean.startsWith("familyos://cookbook", ignoreCase = true)) return null
    val afterHost = clean.substring("familyos://cookbook".length)
    val pathOnly = afterHost.substringBefore("?").substringBefore("#").trim('/')
    return pathOnly
  }

  fun buildMealCalendarDescription(
    meal: PlannedMeal,
    recipe: Recipe?,
    assignedCookName: String?
  ): String {
    val timing = calculateMealTiming(meal, recipe)
    val mealTitle = meal.customTitle.ifBlank { recipe?.title ?: "Family Meal" }
    val cookbookLink = buildMealCookbookDeepLink(recipe)
    return buildString {
      appendLine("FamilyOS Scheduled ${meal.mealType.displayName}: $mealTitle")
      appendLine("• Serving Time: ${timing.servingTimeFormatted} (${meal.servings} servings)")
      appendLine("• Prep & Cooking Start: ${timing.prepStartTimeFormatted} (${timing.totalPrepAndCookMinutes} min total)")
      appendLine("• Custom Reminder Lead Time: ${timing.leadMinutes} min before prep (${timing.reminderTimeFormatted})")
      if (!assignedCookName.isNullOrBlank()) {
        appendLine("• Assigned Cook: $assignedCookName")
      }
      if (recipe != null) {
        appendLine()
        appendLine("Ingredients (${meal.servings} servings):")
        val ratio = if (recipe.servings > 0) meal.servings.toDouble() / recipe.servings else 1.0
        recipe.ingredients.forEach { ing ->
          val scaled = UnitConverter.formatQuantity(ing.amount * ratio)
          appendLine("  - ${ing.name}: $scaled ${ing.unit}")
        }
        appendLine()
        appendLine("Open Recipe in FamilyOS Cookbook:")
        appendLine(cookbookLink)
      } else {
        appendLine()
        appendLine("Open FamilyOS Cookbook:")
        appendLine(cookbookLink)
      }
    }
  }

  /**
   * Launches Google Calendar (or the device's Calendar app via CalendarContract.Events)
   * pre-populated with the meal's prep start time, serving time, ingredient measurements,
   * and custom reminder lead time.
   */
  fun launchGoogleCalendarMealIntent(
    context: Context,
    meal: PlannedMeal,
    recipe: Recipe?,
    assignedCookName: String? = null
  ) {
    val timing = calculateMealTiming(meal, recipe)
    val mealTitle = meal.customTitle.ifBlank { recipe?.title ?: "Family Meal" }
    val eventTitle = "🍽️ ${meal.mealType.displayName}: $mealTitle"
    val description = buildMealCalendarDescription(meal, recipe, assignedCookName)

    val insertIntent = Intent(Intent.ACTION_INSERT).apply {
      data = CalendarContract.Events.CONTENT_URI
      putExtra(CalendarContract.Events.TITLE, eventTitle)
      putExtra(CalendarContract.Events.DESCRIPTION, description)
      putExtra(CalendarContract.Events.EVENT_LOCATION, "FamilyOS Kitchen")
      putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, timing.prepStartEpochMillis)
      putExtra(CalendarContract.EXTRA_EVENT_END_TIME, timing.servingEpochMillis + 30 * 60_000L)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    try {
      context.startActivity(insertIntent)
    } catch (_: Exception) {
      launchGoogleCalendarWebFallback(
        context = context,
        title = eventTitle,
        description = description,
        startEpochMillis = timing.prepStartEpochMillis,
        endEpochMillis = timing.servingEpochMillis + 30 * 60_000L
      )
    }
  }

  /**
   * Syncs both Family Calendar Events and Planned Meals directly into the user's primary Android /
   * Google Calendar provider when READ_CALENDAR and WRITE_CALENDAR permissions are granted, or
   * falls back cleanly to the Google Calendar quick-add composer intent.
   */
  fun syncHouseholdScheduleToAndroidCalendar(
    context: Context,
    calendarEvents: List<FamilyCalendarEvent>,
    meals: List<PlannedMeal>,
    recipesMap: Map<String, Recipe>,
    familyMembers: List<FamilyMember>
  ): CalendarSyncSummary {
    if (calendarEvents.isEmpty() && meals.isEmpty()) {
      return CalendarSyncSummary(
        syncedCount = 0,
        calendarDisplayName = "Google Calendar",
        usedFallbackIntent = false,
        message = "No scheduled family events or meals found to sync."
      )
    }

    val hasRead = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.READ_CALENDAR
    ) == PackageManager.PERMISSION_GRANTED
    val hasWrite = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.WRITE_CALENDAR
    ) == PackageManager.PERMISSION_GRANTED

    if (hasRead && hasWrite) {
      try {
        val projection = arrayOf(
          CalendarContract.Calendars._ID,
          CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
          CalendarContract.Calendars.ACCOUNT_NAME
        )
        var calendarId: Long? = null
        var calendarName = "Google Calendar"

        context.contentResolver.query(
          CalendarContract.Calendars.CONTENT_URI,
          projection,
          "${CalendarContract.Calendars.VISIBLE} = 1",
          null,
          null
        )?.use { cursor ->
          if (cursor.moveToFirst()) {
            calendarId = cursor.getLong(0)
            calendarName = cursor.getString(1) ?: cursor.getString(2) ?: "Google Calendar"
          }
        }

        if (calendarId != null) {
          var insertedEventCount = 0
          var insertedMealCount = 0
          val tzId = TimeZone.getDefault().id

          for (event in calendarEvents) {
            val (startMillis, endMillis) = calculateEventEpochRange(event)
            val eventValues = ContentValues().apply {
              put(CalendarContract.Events.DTSTART, startMillis)
              put(CalendarContract.Events.DTEND, endMillis)
              put(CalendarContract.Events.ALL_DAY, if (event.allDay) 1 else 0)
              put(CalendarContract.Events.TITLE, "📅 ${event.title}")
              put(CalendarContract.Events.DESCRIPTION, buildFamilyEventCalendarDescription(event))
              put(CalendarContract.Events.CALENDAR_ID, calendarId)
              put(CalendarContract.Events.EVENT_TIMEZONE, if (event.allDay) "UTC" else tzId)
              put(CalendarContract.Events.EVENT_LOCATION, event.locationOrNote.ifBlank { "FamilyOS Household" })
              put(CalendarContract.Events.HAS_ALARM, 1)
            }
            val eventUri = context.contentResolver.insert(
              CalendarContract.Events.CONTENT_URI,
              eventValues
            )
            val eventId = eventUri?.lastPathSegment?.toLongOrNull()
            if (eventId != null) {
              val reminderValues = ContentValues().apply {
                put(CalendarContract.Reminders.EVENT_ID, eventId)
                put(CalendarContract.Reminders.MINUTES, 30)
                put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
              }
              context.contentResolver.insert(
                CalendarContract.Reminders.CONTENT_URI,
                reminderValues
              )
              insertedEventCount++
            }
          }

          for (meal in meals) {
            val recipe = meal.recipeId?.let { recipesMap[it] }
            val cookName = familyMembers.find { it.id == meal.assignedMemberId }?.name
              ?: meal.cookedByMemberName.takeIf { it.isNotBlank() }
            val timing = calculateMealTiming(meal, recipe)
            val mealTitle = meal.customTitle.ifBlank { recipe?.title ?: "Family Meal" }

            val eventValues = ContentValues().apply {
              put(CalendarContract.Events.DTSTART, timing.prepStartEpochMillis)
              put(CalendarContract.Events.DTEND, timing.servingEpochMillis + 30 * 60_000L)
              put(CalendarContract.Events.TITLE, "🍽️ ${meal.mealType.displayName}: $mealTitle")
              put(
                CalendarContract.Events.DESCRIPTION,
                buildMealCalendarDescription(meal, recipe, cookName)
              )
              put(CalendarContract.Events.CALENDAR_ID, calendarId)
              put(CalendarContract.Events.EVENT_TIMEZONE, tzId)
              put(CalendarContract.Events.EVENT_LOCATION, "FamilyOS Kitchen")
              put(CalendarContract.Events.HAS_ALARM, 1)
            }

            val eventUri = context.contentResolver.insert(
              CalendarContract.Events.CONTENT_URI,
              eventValues
            )
            val eventId = eventUri?.lastPathSegment?.toLongOrNull()
            if (eventId != null) {
              val reminderValues = ContentValues().apply {
                put(CalendarContract.Reminders.EVENT_ID, eventId)
                put(CalendarContract.Reminders.MINUTES, timing.leadMinutes)
                put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
              }
              context.contentResolver.insert(
                CalendarContract.Reminders.CONTENT_URI,
                reminderValues
              )
              insertedMealCount++
            }
          }

          val totalInserted = insertedEventCount + insertedMealCount
          if (totalInserted > 0) {
            val summaryMsg = when {
              insertedEventCount > 0 && insertedMealCount > 0 ->
                "Synced $insertedEventCount family event(s) and $insertedMealCount meal(s) directly to $calendarName!"
              insertedEventCount > 0 ->
                "Synced $insertedEventCount family event(s) directly to $calendarName!"
              else ->
                "Synced $insertedMealCount meal reminder(s) directly to $calendarName!"
            }
            return CalendarSyncSummary(
              syncedCount = totalInserted,
              calendarDisplayName = calendarName,
              usedFallbackIntent = false,
              message = summaryMsg,
              syncedEventCount = insertedEventCount,
              syncedMealCount = insertedMealCount
            )
          }
        }
      } catch (_: Exception) {
        // Fall through to Google Calendar quick-add intent
      }
    }

    // Fallback: Open Google Calendar quick-add composer for the first event or meal
    if (calendarEvents.isNotEmpty()) {
      val firstEvent = calendarEvents.first()
      launchGoogleCalendarEventIntent(context, firstEvent)
      return CalendarSyncSummary(
        syncedCount = 1,
        calendarDisplayName = "Google Calendar Composer",
        usedFallbackIntent = true,
        message = "Opened Google Calendar composer for '${firstEvent.title}'.",
        syncedEventCount = 1,
        syncedMealCount = 0
      )
    }

    val firstMeal = meals.firstOrNull() ?: return CalendarSyncSummary(
      syncedCount = 0,
      calendarDisplayName = "Google Calendar",
      usedFallbackIntent = false,
      message = "No scheduled family events or meals found to sync."
    )
    val firstRecipe = firstMeal.recipeId?.let { recipesMap[it] }
    val firstCook = familyMembers.find { it.id == firstMeal.assignedMemberId }?.name
    launchGoogleCalendarMealIntent(context, firstMeal, firstRecipe, firstCook)
    return CalendarSyncSummary(
      syncedCount = 1,
      calendarDisplayName = "Google Calendar Composer",
      usedFallbackIntent = true,
      message = "Opened Google Calendar reminder composer for ${firstMeal.customTitle.ifBlank { firstRecipe?.title ?: "Meal" }}.",
      syncedEventCount = 0,
      syncedMealCount = 1
    )
  }

  /**
   * Syncs planned meals directly into the user's primary Android / Google Calendar provider
   * when READ_CALENDAR and WRITE_CALENDAR permissions are granted, and attaches a CalendarContract.Reminders
   * alert for each meal's custom lead time.
   */
  fun syncMealsToAndroidCalendar(
    context: Context,
    meals: List<PlannedMeal>,
    recipesMap: Map<String, Recipe>,
    familyMembers: List<FamilyMember>
  ): CalendarSyncSummary = syncHouseholdScheduleToAndroidCalendar(
    context = context,
    calendarEvents = emptyList(),
    meals = meals,
    recipesMap = recipesMap,
    familyMembers = familyMembers
  )

  /**
   * Opens Google Calendar with an Expiring Ingredients Rescue Reminder event.
   */
  fun launchGoogleCalendarExpiryIntent(
    context: Context,
    expiringItems: List<InventoryItem>
  ) {
    val title = "⚠️ FamilyOS: Use ${expiringItems.size} Expiring Kitchen Ingredient(s)"
    val description = buildString {
      appendLine("Expiring Pantry & Refrigerator Items in FamilyOS:")
      expiringItems.forEach { item ->
        appendLine("• ${item.name} (${UnitConverter.formatQuantity(item.quantity)} ${item.unit}) — ${item.location.displayName}, expires ${item.expirationDate}")
      }
      appendLine()
      appendLine("Open Kitchen Inventory: familyos://inventory")
    }
    val startMillis = System.currentTimeMillis() + 30 * 60_000L
    val endMillis = startMillis + 45 * 60_000L

    val intent = Intent(Intent.ACTION_INSERT).apply {
      data = CalendarContract.Events.CONTENT_URI
      putExtra(CalendarContract.Events.TITLE, title)
      putExtra(CalendarContract.Events.DESCRIPTION, description)
      putExtra(CalendarContract.Events.EVENT_LOCATION, "FamilyOS Kitchen & Fridge")
      putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
      putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    try {
      context.startActivity(intent)
    } catch (_: Exception) {
      launchGoogleCalendarWebFallback(context, title, description, startMillis, endMillis)
    }
  }

  /**
   * Opens Google Calendar with a Scheduled Smart Grocery Shopping Trip reminder event.
   */
  fun launchGoogleCalendarGroceryIntent(
    context: Context,
    groceryItems: List<GroceryItem>,
    settings: ReminderSettings
  ) {
    val unpurchased = groceryItems.filter { !it.isPurchased }
    val estTotal = UnitConverter.formatPrice(unpurchased.sumOf { it.estimatedCostCents })
    val title = "🛒 FamilyOS Grocery Trip (${unpurchased.size} items • Est. $estTotal)"
    val description = buildString {
      appendLine("Scheduled FamilyOS Grocery Shopping Reminder (${settings.groceryTripDay} at ${settings.groceryTripTime})")
      appendLine("Estimated Basket Total: $estTotal")
      appendLine()
      appendLine("Shopping Checklist:")
      unpurchased.forEach { item ->
        appendLine("  [ ] ${item.name} — ${UnitConverter.formatQuantity(item.quantity)} ${item.unit} (${item.category.displayName})")
      }
      appendLine()
      appendLine("Open Smart Grocery List: familyos://grocery")
    }

    val startMillis = computeNextGroceryTripEpochMillis(settings.groceryTripDay, settings.groceryTripTime)
    val endMillis = startMillis + 60 * 60_000L

    val intent = Intent(Intent.ACTION_INSERT).apply {
      data = CalendarContract.Events.CONTENT_URI
      putExtra(CalendarContract.Events.TITLE, title)
      putExtra(CalendarContract.Events.DESCRIPTION, description)
      putExtra(CalendarContract.Events.EVENT_LOCATION, "Grocery Store")
      putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
      putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    try {
      context.startActivity(intent)
    } catch (_: Exception) {
      launchGoogleCalendarWebFallback(context, title, description, startMillis, endMillis)
    }
  }

  fun computeNextGroceryTripEpochMillis(dayName: String, timeStr: String): Long {
    val targetDayOfWeek = when (dayName.lowercase(Locale.US).take(3)) {
      "sun" -> Calendar.SUNDAY
      "mon" -> Calendar.MONDAY
      "tue" -> Calendar.TUESDAY
      "wed" -> Calendar.WEDNESDAY
      "thu" -> Calendar.THURSDAY
      "fri" -> Calendar.FRIDAY
      else -> Calendar.SATURDAY
    }
    val parts = timeStr.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 10
    val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0

    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)

    var daysAdded = 0
    while (cal.get(Calendar.DAY_OF_WEEK) != targetDayOfWeek && daysAdded < 7) {
      cal.add(Calendar.DAY_OF_YEAR, 1)
      daysAdded++
    }
    return cal.timeInMillis
  }

  fun findExpiringInventoryItems(
    inventory: List<InventoryItem>,
    warningHours: Int = 48
  ): List<InventoryItem> {
    val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    cal.add(Calendar.HOUR_OF_DAY, warningHours.coerceAtLeast(24))
    val cutoffDateStr = dateFmt.format(cal.time)
    return inventory.filter { item ->
      item.expirationDate.isNotBlank() && item.expirationDate <= cutoffDateStr
    }.sortedBy { it.expirationDate }
  }

  fun buildUpcomingRemindersQueue(
    plannedMeals: List<PlannedMeal>,
    recipesMap: Map<String, Recipe>,
    inventory: List<InventoryItem>,
    groceryItems: List<GroceryItem>,
    settings: ReminderSettings
  ): List<ScheduledReminderItem> {
    val queue = mutableListOf<ScheduledReminderItem>()

    // 1. Meal Prep & Cooking Start Reminders
    if (settings.mealRemindersEnabled) {
      plannedMeals
        .filter { it.reminderEnabled }
        .sortedWith(compareBy<PlannedMeal> { it.dateString }.thenBy { it.servingTime })
        .forEach { meal ->
          val recipe = meal.recipeId?.let { recipesMap[it] }
          val timing = calculateMealTiming(meal, recipe, settings.defaultMealLeadMinutes)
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
              isSyncedToCalendar = meal.syncedToGoogleCalendar
            )
          )
        }
    }

    // 2. Expiring Pantry or Fridge Ingredients
    if (settings.expiryAlertsEnabled) {
      val expiring = findExpiringInventoryItems(inventory, settings.expiryWarningHours)
      expiring.forEach { item ->
        queue.add(
          ScheduledReminderItem(
            id = "rem_exp_${item.id}",
            category = ReminderCategory.EXPIRING_INGREDIENT,
            title = "Expires Soon: ${item.name}",
            subtitle = "${UnitConverter.formatQuantity(item.quantity)} ${item.unit} in ${item.location.displayName} • Expires ${item.expirationDate}",
            triggerTimeLabel = "Alert Window: ${settings.expiryWarningHours}h before expiry",
            triggerEpochMillis = System.currentTimeMillis() + 5 * 60_000L,
            leadMinutes = settings.expiryWarningHours * 60,
            inventoryItemId = item.id,
            isSyncedToCalendar = false
          )
        )
      }
    }

    // 3. Scheduled Grocery Shopping Trip Alert
    if (settings.groceryRemindersEnabled) {
      val unpurchased = groceryItems.filter { !it.isPurchased }
      if (unpurchased.isNotEmpty()) {
        val tripMillis = computeNextGroceryTripEpochMillis(settings.groceryTripDay, settings.groceryTripTime)
        val estTotal = UnitConverter.formatPrice(unpurchased.sumOf { it.estimatedCostCents })
        queue.add(
          ScheduledReminderItem(
            id = "rem_grocery_trip",
            category = ReminderCategory.GROCERY_TRIP,
            title = "Smart Grocery Trip (${unpurchased.size} unpurchased items)",
            subtitle = "Est. Basket: $estTotal • Top items: ${unpurchased.take(3).joinToString { it.name }}",
            triggerTimeLabel = "${settings.groceryTripDay} at ${settings.groceryTripTime}",
            triggerEpochMillis = tripMillis,
            leadMinutes = 60,
            isSyncedToCalendar = false
          )
        )
      }
    }

    return queue
  }

  private fun launchGoogleCalendarWebFallback(
    context: Context,
    title: String,
    description: String,
    startEpochMillis: Long,
    endEpochMillis: Long
  ) {
    try {
      val utcFmt = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
      }
      val datesParam = "${utcFmt.format(Date(startEpochMillis))}/${utcFmt.format(Date(endEpochMillis))}"
      val encodedTitle = URLEncoder.encode(title, "UTF-8")
      val encodedDesc = URLEncoder.encode(description, "UTF-8")
      val url = "https://calendar.google.com/calendar/render?action=TEMPLATE&text=$encodedTitle&details=$encodedDesc&dates=$datesParam"
      val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(webIntent)
    } catch (_: Exception) {}
  }
}
