package com.example.familyos.domain

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract
import com.example.familyos.model.CalendarConflictWarning
import com.example.familyos.model.CalendarSyncModulePreferences
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.DeviceCalendarAccount
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.ImportedDeviceCalendarEvent
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.familyos.model.ReminderSettings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Two-Way Android & Google Calendar Sync Manager.
 * - Discovers writable device calendars for the Target Calendar Picker.
 * - Pushes selected FamilyOS modules with duplicate-preventing [FamilyOS-Sync:...] tags (updates in place).
 * - Imports upcoming external device calendar events (excluding FamilyOS-originated events).
 * - Detects schedule overlaps between device calendar events and FamilyOS events/meals.
 */
object TwoWayCalendarSyncManager {

  const val SYNC_TAG_PREFIX = "[FamilyOS-Sync:"

  data class MultiModuleSyncReport(
    val calendarDisplayName: String,
    val createdCount: Int,
    val updatedCount: Int,
    val importedDeviceEventCount: Int,
    val usedPermissionlessFallback: Boolean,
    val message: String
  )

  fun buildSyncTag(moduleKey: String, itemId: String): String {
    val cleanModule = moduleKey.trim().lowercase(Locale.US)
    val cleanId = itemId.trim().replace("]", "")
    return "$SYNC_TAG_PREFIX$cleanModule:$cleanId]"
  }

  fun isFamilyOsOriginatedDescription(description: String?): Boolean {
    if (description.isNullOrBlank()) return false
    return description.contains(SYNC_TAG_PREFIX) ||
      description.contains("familyos://") ||
      description.contains("Open FamilyOS")
  }

  fun queryWritableDeviceCalendars(context: Context): List<DeviceCalendarAccount> {
    if (!FamilyNotificationHelper.hasCalendarPermission(context)) return emptyList()
    val result = mutableListOf<DeviceCalendarAccount>()
    val projection = arrayOf(
      CalendarContract.Calendars._ID,
      CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
      CalendarContract.Calendars.ACCOUNT_NAME,
      CalendarContract.Calendars.ACCOUNT_TYPE,
      CalendarContract.Calendars.CALENDAR_COLOR,
      CalendarContract.Calendars.IS_PRIMARY
    )
    val selection = "${CalendarContract.Calendars.VISIBLE} = 1 AND ${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ?"
    val selectionArgs = arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString())

    runCatching {
      context.contentResolver.query(
        CalendarContract.Calendars.CONTENT_URI,
        projection,
        selection,
        selectionArgs,
        null
      )?.use { cursor ->
        while (cursor.moveToNext()) {
          val id = cursor.getLong(0)
          val displayName = cursor.getString(1).orEmpty().ifBlank { "Device Calendar" }
          val accountName = cursor.getString(2).orEmpty()
          val accountType = cursor.getString(3).orEmpty()
          val color = cursor.getInt(4)
          val isPrimary = cursor.getInt(5) == 1
          result.add(
            DeviceCalendarAccount(
              calendarId = id,
              displayName = displayName,
              accountName = accountName,
              accountType = accountType,
              colorInt = color,
              isPrimary = isPrimary
            )
          )
        }
      }
    }
    return result.sortedWith(
      compareByDescending<DeviceCalendarAccount> {
        it.displayName.contains("family", ignoreCase = true)
      }.thenByDescending { it.isPrimary }.thenBy { it.displayName.lowercase(Locale.US) }
    )
  }

  private fun findExistingSyncedEventId(
    context: Context,
    calendarId: Long,
    syncTag: String
  ): Long? {
    return runCatching {
      val projection = arrayOf(CalendarContract.Events._ID)
      val selection = "${CalendarContract.Events.CALENDAR_ID} = ? AND ${CalendarContract.Events.DESCRIPTION} LIKE ? AND ${CalendarContract.Events.DELETED} != 1"
      val args = arrayOf(calendarId.toString(), "%$syncTag%")
      context.contentResolver.query(
        CalendarContract.Events.CONTENT_URI,
        projection,
        selection,
        args,
        null
      )?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getLong(0) else null
      }
    }.getOrNull()
  }

  private fun upsertDeviceCalendarEvent(
    context: Context,
    calendarId: Long,
    syncTag: String,
    title: String,
    description: String,
    location: String,
    startMillis: Long,
    endMillis: Long,
    allDay: Boolean,
    reminderMinutes: Int?
  ): Boolean { // returns true if inserted, false if updated
    val taggedDescription = if (description.contains(syncTag)) {
      description
    } else {
      "$description\n\n$syncTag"
    }
    val values = ContentValues().apply {
      put(CalendarContract.Events.CALENDAR_ID, calendarId)
      put(CalendarContract.Events.TITLE, title)
      put(CalendarContract.Events.DESCRIPTION, taggedDescription)
      put(CalendarContract.Events.EVENT_LOCATION, location)
      put(CalendarContract.Events.DTSTART, startMillis)
      put(CalendarContract.Events.DTEND, endMillis.coerceAtLeast(startMillis + 15 * 60_000L))
      put(CalendarContract.Events.ALL_DAY, if (allDay) 1 else 0)
      put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
    }

    val existingId = findExistingSyncedEventId(context, calendarId, syncTag)
    if (existingId != null) {
      val updateUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, existingId)
      context.contentResolver.update(updateUri, values, null, null)
      return false
    } else {
      val insertedUri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
      val newEventId = insertedUri?.lastPathSegment?.toLongOrNull()
      if (newEventId != null && reminderMinutes != null && reminderMinutes > 0) {
        val reminderValues = ContentValues().apply {
          put(CalendarContract.Reminders.EVENT_ID, newEventId)
          put(CalendarContract.Reminders.MINUTES, reminderMinutes.coerceIn(5, 240))
          put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
        }
        runCatching { context.contentResolver.insert(CalendarContract.Reminders.CONTENT_URI, reminderValues) }
      }
      return true
    }
  }

  fun pushSelectedModulesToDeviceCalendar(
    context: Context,
    syncPrefs: CalendarSyncModulePreferences,
    calendarEvents: List<FamilyCalendarEvent>,
    plannedMeals: List<PlannedMeal>,
    recipesMap: Map<String, Recipe>,
    familyMembers: List<FamilyMember>,
    upcomingRelationships: List<UpcomingRelationshipDate>,
    maintenanceTasks: List<MaintenanceTask>,
    chores: List<HouseholdChore>,
    groceryItems: List<GroceryItem>,
    reminderSettings: ReminderSettings
  ): MultiModuleSyncReport {
    if (!FamilyNotificationHelper.hasCalendarPermission(context)) {
      return MultiModuleSyncReport(
        calendarDisplayName = "Permission Required",
        createdCount = 0,
        updatedCount = 0,
        importedDeviceEventCount = 0,
        usedPermissionlessFallback = true,
        message = "Grant Calendar permission for two-way sync, or export an .ics schedule file instead."
      )
    }

    val calendars = queryWritableDeviceCalendars(context)
    val targetCalendar = calendars.firstOrNull { it.calendarId == syncPrefs.selectedCalendarId }
      ?: calendars.firstOrNull()
      ?: return MultiModuleSyncReport(
        calendarDisplayName = "No Writable Calendar",
        createdCount = 0,
        updatedCount = 0,
        importedDeviceEventCount = 0,
        usedPermissionlessFallback = true,
        message = "No writable Android/Google Calendar account found on this device. Export .ics instead."
      )

    var created = 0
    var updated = 0

    runCatching {
      // 1. Family Calendar Events
      if (syncPrefs.syncFamilyEvents) {
        calendarEvents.forEach { ev ->
          val (startMillis, endMillis) = GoogleCalendarConnector.calculateEventEpochRange(ev)
          val wasCreated = upsertDeviceCalendarEvent(
            context = context,
            calendarId = targetCalendar.calendarId,
            syncTag = buildSyncTag("event", ev.id),
            title = ev.title,
            description = GoogleCalendarConnector.buildFamilyEventCalendarDescription(ev),
            location = ev.locationOrNote.ifBlank { "FamilyOS Household" },
            startMillis = startMillis,
            endMillis = endMillis,
            allDay = ev.allDay,
            reminderMinutes = if (ev.allDay) null else reminderSettings.calendarEventLeadMinutes
          )
          if (wasCreated) created++ else updated++
        }
      }

      // 2. Planned Meals
      if (syncPrefs.syncPlannedMeals) {
        plannedMeals.forEach { meal ->
          val recipe = meal.recipeId?.let { recipesMap[it] }
          val cook = familyMembers.firstOrNull { it.id == meal.assignedMemberId }?.name
          val timing = GoogleCalendarConnector.calculateMealTiming(meal, recipe, reminderSettings.defaultMealLeadMinutes)
          val title = meal.customTitle.ifBlank { recipe?.title ?: "Family Meal" }
          val desc = buildString {
            appendLine("FamilyOS ${meal.mealType.displayName}: $title")
            appendLine("Prep: ${timing.prepStartTimeFormatted} • Serving: ${timing.servingTimeFormatted}")
            if (!cook.isNullOrBlank()) appendLine("Assigned Cook: $cook")
            appendLine("Open Recipe: ${GoogleCalendarConnector.buildMealCookbookDeepLink(recipe)}")
          }
          val wasCreated = upsertDeviceCalendarEvent(
            context = context,
            calendarId = targetCalendar.calendarId,
            syncTag = buildSyncTag("meal", meal.id),
            title = "${meal.mealType.displayName}: $title",
            description = desc,
            location = "Home Kitchen",
            startMillis = timing.prepStartEpochMillis,
            endMillis = timing.servingEpochMillis,
            allDay = false,
            reminderMinutes = timing.leadMinutes
          )
          if (wasCreated) created++ else updated++
        }
      }

      // 3. Relationships Birthdays & Anniversaries
      if (syncPrefs.syncRelationships) {
        upcomingRelationships.take(25).forEach { rel ->
          val cal = Calendar.getInstance()
          val parts = rel.nextOccurrenceDateString.split("-")
          if (parts.size == 3) {
            cal.set(parts[0].toIntOrNull() ?: 2026, (parts[1].toIntOrNull() ?: 1) - 1, parts[2].toIntOrNull() ?: 1, 9, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val startMillis = cal.timeInMillis
            val wasCreated = upsertDeviceCalendarEvent(
              context = context,
              calendarId = targetCalendar.calendarId,
              syncTag = buildSyncTag("rel", rel.id),
              title = rel.title,
              description = "FamilyOS ${rel.milestoneType.displayName} for ${rel.personName}. ${rel.notes}\nOpen FamilyOS: familyos://relationships",
              location = "",
              startMillis = startMillis,
              endMillis = startMillis + 60 * 60_000L,
              allDay = false,
              reminderMinutes = 60
            )
            if (wasCreated) created++ else updated++
          }
        }
      }

      // 4. Home Maintenance Tasks
      if (syncPrefs.syncHomeMaintenance) {
        maintenanceTasks
          .filter { it.status != MaintenanceTaskStatus.COMPLETED && it.dueDateString.isNotBlank() }
          .take(20)
          .forEach { task ->
            val startMillis = NotificationEngine.computeMaintenanceDueEpochMillis(task)
            val wasCreated = upsertDeviceCalendarEvent(
              context = context,
              calendarId = targetCalendar.calendarId,
              syncTag = buildSyncTag("maint", task.id),
              title = "Home Care: ${task.title}",
              description = "${task.systemCategory.displayName} • ${task.assignedMemberName.ifBlank { "Household" }}\n${task.notes}\nOpen FamilyOS: familyos://maintenance",
              location = "Home",
              startMillis = startMillis,
              endMillis = startMillis + 45 * 60_000L,
              allDay = false,
              reminderMinutes = 30
            )
            if (wasCreated) created++ else updated++
          }
      }

      // 5. Pending Chores (optional)
      if (syncPrefs.syncChores) {
        chores
          .filter { !it.isDeleted && it.status == ChoreStatus.PENDING }
          .take(15)
          .forEach { chore ->
            val startMillis = NotificationEngine.computeChoreDueEpochMillis(chore)
            val wasCreated = upsertDeviceCalendarEvent(
              context = context,
              calendarId = targetCalendar.calendarId,
              syncTag = buildSyncTag("chore", chore.id),
              title = "Chore: ${chore.title}",
              description = "${chore.zone.displayName} • +${chore.points} pts • ${chore.assigneesDisplayLabel}\nOpen FamilyOS: familyos://chores",
              location = "Home",
              startMillis = startMillis,
              endMillis = startMillis + 30 * 60_000L,
              allDay = false,
              reminderMinutes = 15
            )
            if (wasCreated) created++ else updated++
          }
      }

      // 6. Grocery Trip (optional)
      if (syncPrefs.syncGroceryTrip) {
        val unpurchased = groceryItems.filter { !it.isPurchased }
        if (unpurchased.isNotEmpty()) {
          val startMillis = GoogleCalendarConnector.computeNextGroceryTripEpochMillis(
            reminderSettings.groceryTripDay,
            reminderSettings.groceryTripTime
          )
          val wasCreated = upsertDeviceCalendarEvent(
            context = context,
            calendarId = targetCalendar.calendarId,
            syncTag = buildSyncTag("grocery", "next_trip"),
            title = "FamilyOS Grocery Trip (${unpurchased.size} items)",
            description = unpurchased.take(10).joinToString("\n") { "- ${it.name}" } + "\nOpen FamilyOS: familyos://grocery",
            location = "Grocery Store",
            startMillis = startMillis,
            endMillis = startMillis + 60 * 60_000L,
            allDay = false,
            reminderMinutes = 30
          )
          if (wasCreated) created++ else updated++
        }
      }
    }

    val imported = if (syncPrefs.twoWayImportEnabled) {
      importUpcomingDeviceEvents(
        context = context,
        selectedCalendarId = targetCalendar.calendarId,
        windowDays = syncPrefs.importWindowDays
      ).size
    } else 0

    val summaryText = buildString {
      append("Synced to ${targetCalendar.displayName}: ")
      append("$created added, $updated updated")
      if (syncPrefs.twoWayImportEnabled) {
        append(", $imported external event(s) loaded")
      }
      append(".")
    }

    return MultiModuleSyncReport(
      calendarDisplayName = targetCalendar.displayName,
      createdCount = created,
      updatedCount = updated,
      importedDeviceEventCount = imported,
      usedPermissionlessFallback = false,
      message = summaryText
    )
  }

  /**
   * Two-Way Read: Queries upcoming external events from Android CalendarContract.Instances,
   * excluding events already pushed by FamilyOS so there are zero duplicate echoes.
   */
  fun importUpcomingDeviceEvents(
    context: Context,
    selectedCalendarId: Long = -1L,
    windowDays: Int = 30,
    nowMillis: Long = System.currentTimeMillis()
  ): List<ImportedDeviceCalendarEvent> {
    if (!FamilyNotificationHelper.hasCalendarPermission(context)) return emptyList()

    val calendarsById = queryWritableDeviceCalendars(context).associateBy { it.calendarId }
    val endMillis = nowMillis + windowDays.coerceIn(7, 90).toLong() * 24L * 3_600_000L

    val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
    ContentUris.appendId(builder, nowMillis - 12L * 3_600_000L)
    ContentUris.appendId(builder, endMillis)

    val projection = arrayOf(
      CalendarContract.Instances.EVENT_ID,
      CalendarContract.Instances.CALENDAR_ID,
      CalendarContract.Instances.TITLE,
      CalendarContract.Instances.BEGIN,
      CalendarContract.Instances.END,
      CalendarContract.Instances.ALL_DAY,
      CalendarContract.Instances.EVENT_LOCATION,
      CalendarContract.Instances.DESCRIPTION,
      CalendarContract.Instances.DISPLAY_COLOR
    )

    val selection = if (selectedCalendarId > 0L) {
      "${CalendarContract.Instances.CALENDAR_ID} = ?"
    } else null
    val selectionArgs = if (selectedCalendarId > 0L) {
      arrayOf(selectedCalendarId.toString())
    } else null

    val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val timeFmt = SimpleDateFormat("HH:mm", Locale.US)
    val imported = mutableListOf<ImportedDeviceCalendarEvent>()

    runCatching {
      context.contentResolver.query(
        builder.build(),
        projection,
        selection,
        selectionArgs,
        "${CalendarContract.Instances.BEGIN} ASC"
      )?.use { cursor ->
        while (cursor.moveToNext() && imported.size < 60) {
          val eventId = cursor.getLong(0)
          val calId = cursor.getLong(1)
          val title = cursor.getString(2).orEmpty().trim()
          val begin = cursor.getLong(3)
          val end = cursor.getLong(4)
          val allDay = cursor.getInt(5) == 1
          val location = cursor.getString(6).orEmpty().trim()
          val description = cursor.getString(7).orEmpty()
          val color = cursor.getInt(8)

          if (title.isBlank()) continue
          if (isFamilyOsOriginatedDescription(description)) continue

          val calName = calendarsById[calId]?.displayName ?: "Device Calendar"
          imported.add(
            ImportedDeviceCalendarEvent(
              deviceEventId = eventId,
              calendarId = calId,
              calendarDisplayName = calName,
              title = title,
              dateString = dateFmt.format(Date(begin)),
              startTime = if (allDay) "00:00" else timeFmt.format(Date(begin)),
              endTime = if (allDay) "23:59" else timeFmt.format(Date(end)),
              allDay = allDay,
              location = location,
              description = description.take(240),
              startEpochMillis = begin,
              endEpochMillis = end.coerceAtLeast(begin + 30 * 60_000L),
              colorInt = color
            )
          )
        }
      }
    }
    return imported
  }

  /**
   * Pure JVM overlap detector identifying time conflicts between external device events
   * and FamilyOS calendar events or timed dinner/meal prep slots.
   */
  fun detectScheduleConflicts(
    deviceEvents: List<ImportedDeviceCalendarEvent>,
    familyEvents: List<FamilyCalendarEvent>,
    plannedMeals: List<PlannedMeal>,
    recipesMap: Map<String, Recipe> = emptyMap()
  ): List<CalendarConflictWarning> {
    val conflicts = mutableListOf<CalendarConflictWarning>()

    deviceEvents.filter { !it.allDay }.forEach { ext ->
      // Check against timed FamilyCalendarEvents on the same date
      familyEvents
        .filter { !it.allDay && it.dateString == ext.dateString }
        .forEach { fam ->
          val (famStart, famEnd) = GoogleCalendarConnector.calculateEventEpochRange(fam)
          if (ext.startEpochMillis < famEnd && ext.endEpochMillis > famStart) {
            conflicts.add(
              CalendarConflictWarning(
                dateString = ext.dateString,
                deviceEventTitle = ext.title,
                familyItemTitle = fam.title,
                timeWindowLabel = "${ext.startTime}–${ext.endTime} overlaps ${fam.startTime}–${fam.endTime}"
              )
            )
          }
        }

      // Check against PlannedMeal prep-to-serving windows on the same date
      plannedMeals
        .filter { it.dateString == ext.dateString }
        .forEach { meal ->
          val recipe = meal.recipeId?.let { recipesMap[it] }
          val timing = GoogleCalendarConnector.calculateMealTiming(meal, recipe)
          if (ext.startEpochMillis < timing.servingEpochMillis && ext.endEpochMillis > timing.prepStartEpochMillis) {
            val mealName = meal.customTitle.ifBlank { recipe?.title ?: meal.mealType.displayName }
            conflicts.add(
              CalendarConflictWarning(
                dateString = ext.dateString,
                deviceEventTitle = ext.title,
                familyItemTitle = "${meal.mealType.displayName}: $mealName",
                timeWindowLabel = "${ext.startTime}–${ext.endTime} overlaps meal prep (${timing.prepStartTimeFormatted}–${timing.servingTimeFormatted})"
              )
            )
          }
        }
    }

    return conflicts.distinctBy { "${it.dateString}|${it.deviceEventTitle}|${it.familyItemTitle}" }
  }
}
