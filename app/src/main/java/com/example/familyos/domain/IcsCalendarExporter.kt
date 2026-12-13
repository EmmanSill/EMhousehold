package com.example.familyos.domain

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.familyos.model.CalendarSyncModulePreferences
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.MilestoneType
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.familyos.model.ReminderSettings
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Pure JVM RFC 5545 (.ics) calendar exporter + Android FileProvider sharing helper.
 * Generates portable iCalendar files compatible with Google Calendar, Apple Calendar, and Outlook.
 */
object IcsCalendarExporter {

  data class IcsExportResult(
    val icsContent: String,
    val eventCount: Int,
    val suggestedFileName: String
  )

  fun escapeIcsText(raw: String): String {
    return raw
      .replace("\\", "\\\\")
      .replace("\r\n", "\\n")
      .replace("\n", "\\n")
      .replace(",", "\\,")
      .replace(";", "\\;")
  }

  /**
   * Folds lines longer than 75 chars per RFC 5545 Section 3.1.
   */
  fun foldLine(line: String): String {
    if (line.length <= 75) return line
    val sb = StringBuilder()
    var index = 0
    var limit = 75
    while (index < line.length) {
      val end = (index + limit).coerceAtMost(line.length)
      if (index > 0) sb.append("\r\n ")
      sb.append(line.substring(index, end))
      index = end
      limit = 74
    }
    return sb.toString()
  }

  private fun formatUtcTimestamp(epochMillis: Long): String {
    val fmt = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(Date(epochMillis))
  }

  private fun formatIsoDateBasic(isoDate: String): String? {
    val clean = isoDate.trim()
    val parts = clean.split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    return String.format(Locale.US, "%04d%02d%02d", y, m, d)
  }

  private fun nextIsoDateBasic(isoDate: String): String? {
    val parts = isoDate.trim().split("-")
    if (parts.size != 3) return null
    val cal = Calendar.getInstance()
    cal.set(parts[0].toIntOrNull() ?: return null, (parts[1].toIntOrNull() ?: return null) - 1, parts[2].toIntOrNull() ?: return null)
    cal.add(Calendar.DAY_OF_YEAR, 1)
    return SimpleDateFormat("yyyyMMdd", Locale.US).format(cal.time)
  }

  private fun appendEventBlock(
    sb: StringBuilder,
    uid: String,
    dtStampUtc: String,
    summary: String,
    description: String,
    location: String = "",
    allDayStartBasic: String? = null,
    allDayEndBasic: String? = null,
    startEpochMillis: Long? = null,
    endEpochMillis: Long? = null,
    rrule: String? = null,
    alarmLeadMinutes: Int? = 30
  ) {
    sb.append("BEGIN:VEVENT\r\n")
    sb.append(foldLine("UID:$uid@familyos.app")).append("\r\n")
    sb.append("DTSTAMP:$dtStampUtc\r\n")
    if (allDayStartBasic != null && allDayEndBasic != null) {
      sb.append("DTSTART;VALUE=DATE:$allDayStartBasic\r\n")
      sb.append("DTEND;VALUE=DATE:$allDayEndBasic\r\n")
    } else if (startEpochMillis != null && endEpochMillis != null) {
      sb.append("DTSTART:${formatUtcTimestamp(startEpochMillis)}\r\n")
      sb.append("DTEND:${formatUtcTimestamp(endEpochMillis)}\r\n")
    }
    sb.append(foldLine("SUMMARY:${escapeIcsText(summary)}")).append("\r\n")
    if (description.isNotBlank()) {
      sb.append(foldLine("DESCRIPTION:${escapeIcsText(description)}")).append("\r\n")
    }
    if (location.isNotBlank()) {
      sb.append(foldLine("LOCATION:${escapeIcsText(location)}")).append("\r\n")
    }
    if (!rrule.isNullOrBlank()) {
      sb.append("RRULE:$rrule\r\n")
    }
    if (alarmLeadMinutes != null && alarmLeadMinutes > 0) {
      sb.append("BEGIN:VALARM\r\n")
      sb.append("TRIGGER:-PT${alarmLeadMinutes}M\r\n")
      sb.append("ACTION:DISPLAY\r\n")
      sb.append(foldLine("DESCRIPTION:${escapeIcsText(summary)}")).append("\r\n")
      sb.append("END:VALARM\r\n")
    }
    sb.append("END:VEVENT\r\n")
  }

  fun exportSingleCalendarEvent(
    event: FamilyCalendarEvent,
    leadMinutes: Int = 30,
    nowMillis: Long = System.currentTimeMillis()
  ): IcsExportResult {
    val dtStamp = formatUtcTimestamp(nowMillis)
    val sb = StringBuilder()
    sb.append("BEGIN:VCALENDAR\r\n")
    sb.append("VERSION:2.0\r\n")
    sb.append("PRODID:-//FamilyOS//Household Calendar//EN\r\n")
    sb.append("CALSCALE:GREGORIAN\r\n")
    sb.append("METHOD:PUBLISH\r\n")

    val (startMillis, endMillis) = GoogleCalendarConnector.calculateEventEpochRange(event)
    val basicStart = if (event.allDay) formatIsoDateBasic(event.dateString) else null
    val basicEnd = if (event.allDay) nextIsoDateBasic(event.dateString) else null
    appendEventBlock(
      sb = sb,
      uid = "event-${event.id}",
      dtStampUtc = dtStamp,
      summary = event.title,
      description = GoogleCalendarConnector.buildFamilyEventCalendarDescription(event),
      location = event.locationOrNote,
      allDayStartBasic = basicStart,
      allDayEndBasic = basicEnd,
      startEpochMillis = if (basicStart == null) startMillis else null,
      endEpochMillis = if (basicStart == null) endMillis else null,
      alarmLeadMinutes = if (event.allDay) null else leadMinutes
    )
    sb.append("END:VCALENDAR\r\n")
    val safeSlug = event.title.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').take(32).ifBlank { "event" }
    return IcsExportResult(
      icsContent = sb.toString(),
      eventCount = 1,
      suggestedFileName = "familyos_${safeSlug}.ics"
    )
  }

  fun exportHouseholdSchedule(
    householdName: String,
    windowDays: Int,
    syncPrefs: CalendarSyncModulePreferences,
    calendarEvents: List<FamilyCalendarEvent>,
    plannedMeals: List<PlannedMeal>,
    recipesMap: Map<String, Recipe>,
    upcomingRelationships: List<UpcomingRelationshipDate>,
    maintenanceTasks: List<MaintenanceTask>,
    chores: List<HouseholdChore>,
    groceryItems: List<GroceryItem>,
    reminderSettings: ReminderSettings,
    nowMillis: Long = System.currentTimeMillis()
  ): IcsExportResult {
    val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val todayStr = dateFmt.format(Date(nowMillis))
    val endCal = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      add(Calendar.DAY_OF_YEAR, windowDays.coerceIn(1, 90))
    }
    val endStr = dateFmt.format(endCal.time)
    val dtStamp = formatUtcTimestamp(nowMillis)

    val sb = StringBuilder()
    sb.append("BEGIN:VCALENDAR\r\n")
    sb.append("VERSION:2.0\r\n")
    sb.append("PRODID:-//FamilyOS//Household Schedule//EN\r\n")
    sb.append("CALSCALE:GREGORIAN\r\n")
    sb.append("METHOD:PUBLISH\r\n")
    sb.append(foldLine("X-WR-CALNAME:${escapeIcsText("${householdName.ifBlank { "FamilyOS" }} Schedule")}")).append("\r\n")

    var count = 0

    // 1. Family Calendar Events
    if (syncPrefs.syncFamilyEvents) {
      calendarEvents
        .filter { it.dateString in todayStr..endStr }
        .forEach { event ->
          val (startMillis, endMillis) = GoogleCalendarConnector.calculateEventEpochRange(event)
          val basicStart = if (event.allDay) formatIsoDateBasic(event.dateString) else null
          val basicEnd = if (event.allDay) nextIsoDateBasic(event.dateString) else null
          appendEventBlock(
            sb = sb,
            uid = "event-${event.id}",
            dtStampUtc = dtStamp,
            summary = event.title,
            description = GoogleCalendarConnector.buildFamilyEventCalendarDescription(event),
            location = event.locationOrNote,
            allDayStartBasic = basicStart,
            allDayEndBasic = basicEnd,
            startEpochMillis = if (basicStart == null) startMillis else null,
            endEpochMillis = if (basicStart == null) endMillis else null,
            alarmLeadMinutes = if (event.allDay) null else reminderSettings.calendarEventLeadMinutes
          )
          count++
        }
    }

    // 2. Planned Meals
    if (syncPrefs.syncPlannedMeals) {
      plannedMeals
        .filter { it.dateString in todayStr..endStr }
        .forEach { meal ->
          val recipe = meal.recipeId?.let { recipesMap[it] }
          val timing = GoogleCalendarConnector.calculateMealTiming(meal, recipe, reminderSettings.defaultMealLeadMinutes)
          val mealTitle = meal.customTitle.ifBlank { recipe?.title ?: "Family Meal" }
          val desc = buildString {
            appendLine("FamilyOS ${meal.mealType.displayName}: $mealTitle")
            appendLine("Prep starts at ${timing.prepStartTimeFormatted}, serving at ${timing.servingTimeFormatted}")
            appendLine("Open Recipe: ${GoogleCalendarConnector.buildMealCookbookDeepLink(recipe)}")
          }
          appendEventBlock(
            sb = sb,
            uid = "meal-${meal.id}",
            dtStampUtc = dtStamp,
            summary = "${meal.mealType.displayName}: $mealTitle",
            description = desc,
            location = "Home Kitchen",
            startEpochMillis = timing.prepStartEpochMillis,
            endEpochMillis = timing.servingEpochMillis.coerceAtLeast(timing.prepStartEpochMillis + 30 * 60_000L),
            alarmLeadMinutes = timing.leadMinutes
          )
          count++
        }
    }

    // 3. Relationships Birthdays, Anniversaries & Milestones
    if (syncPrefs.syncRelationships) {
      upcomingRelationships
        .filter { it.daysUntil in 0..windowDays.coerceIn(1, 90) }
        .forEach { upcoming ->
          val basicStart = formatIsoDateBasic(upcoming.nextOccurrenceDateString)
          val basicEnd = nextIsoDateBasic(upcoming.nextOccurrenceDateString)
          if (basicStart != null && basicEnd != null) {
            val isAnnual = upcoming.milestoneType == MilestoneType.BIRTHDAY ||
              upcoming.milestoneType == MilestoneType.ANNIVERSARY ||
              upcoming.milestoneType == MilestoneType.FAMILY_TRADITION ||
              upcoming.milestoneType == MilestoneType.MEMORIAL
            appendEventBlock(
              sb = sb,
              uid = "rel-${upcoming.id}",
              dtStampUtc = dtStamp,
              summary = upcoming.title,
              description = "FamilyOS ${upcoming.milestoneType.displayName} for ${upcoming.personName}. ${upcoming.notes}",
              allDayStartBasic = basicStart,
              allDayEndBasic = basicEnd,
              rrule = if (isAnnual) "FREQ=YEARLY" else null,
              alarmLeadMinutes = null
            )
            count++
          }
        }
    }

    // 4. Home Maintenance Due Dates
    if (syncPrefs.syncHomeMaintenance) {
      maintenanceTasks
        .filter { it.status != MaintenanceTaskStatus.COMPLETED && it.dueDateString in todayStr..endStr }
        .forEach { task ->
          val startMillis = NotificationEngine.computeMaintenanceDueEpochMillis(task)
          appendEventBlock(
            sb = sb,
            uid = "maint-${task.id}",
            dtStampUtc = dtStamp,
            summary = "Home Care: ${task.title}",
            description = "${task.systemCategory.displayName} • ${task.assignedMemberName.ifBlank { "Household" }}\n${task.notes}",
            location = "Home",
            startEpochMillis = startMillis,
            endEpochMillis = startMillis + 45 * 60_000L,
            alarmLeadMinutes = 30
          )
          count++
        }
    }

    // 5. Pending Chores (optional)
    if (syncPrefs.syncChores) {
      chores
        .filter { !it.isDeleted && it.status == ChoreStatus.PENDING && it.dueDateString in todayStr..endStr }
        .forEach { chore ->
          val dueMillis = NotificationEngine.computeChoreDueEpochMillis(chore)
          appendEventBlock(
            sb = sb,
            uid = "chore-${chore.id}",
            dtStampUtc = dtStamp,
            summary = "Chore: ${chore.title}",
            description = "${chore.zone.displayName} • +${chore.points} pts • ${chore.assigneesDisplayLabel}",
            startEpochMillis = dueMillis,
            endEpochMillis = dueMillis + 30 * 60_000L,
            alarmLeadMinutes = 15
          )
          count++
        }
    }

    // 6. Scheduled Grocery Trip (optional)
    if (syncPrefs.syncGroceryTrip) {
      val unpurchased = groceryItems.filter { !it.isPurchased }
      if (unpurchased.isNotEmpty()) {
        val tripMillis = GoogleCalendarConnector.computeNextGroceryTripEpochMillis(
          reminderSettings.groceryTripDay,
          reminderSettings.groceryTripTime
        )
        appendEventBlock(
          sb = sb,
          uid = "grocery-trip-$todayStr",
          dtStampUtc = dtStamp,
          summary = "FamilyOS Grocery Trip (${unpurchased.size} items)",
          description = unpurchased.take(12).joinToString("\n") { "- ${it.name} (${UnitConverter.formatQuantity(it.quantity)} ${it.unit})" },
          location = "Grocery Store",
          startEpochMillis = tripMillis,
          endEpochMillis = tripMillis + 60 * 60_000L,
          alarmLeadMinutes = 30
        )
        count++
      }
    }

    sb.append("END:VCALENDAR\r\n")
    return IcsExportResult(
      icsContent = sb.toString(),
      eventCount = count,
      suggestedFileName = "familyos_schedule_${windowDays}d_${todayStr}.ics"
    )
  }

  fun writeIcsToCacheUri(
    context: Context,
    exportResult: IcsExportResult
  ): Result<Uri> = runCatching {
    val dir = File(context.cacheDir, "shared_calendar").apply { mkdirs() }
    val file = File(dir, exportResult.suggestedFileName)
    file.writeText(exportResult.icsContent, Charsets.UTF_8)
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
  }

  fun shareIcsFile(
    context: Context,
    exportResult: IcsExportResult
  ): Result<String> = runCatching {
    val uri = writeIcsToCacheUri(context, exportResult).getOrThrow()
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "text/calendar"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, "FamilyOS Calendar Schedule (${exportResult.eventCount} items)")
      putExtra(
        Intent.EXTRA_TEXT,
        "Attached is our FamilyOS calendar file (${exportResult.eventCount} scheduled item(s)). Open to import into Google Calendar, Apple Calendar, or Outlook."
      )
      clipData = ClipData.newUri(context.contentResolver, "FamilyOS Calendar", uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(shareIntent, "Share Calendar (.ics)").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(chooser)
    "Ready to share ${exportResult.eventCount} event(s) as .ics"
  }
}
