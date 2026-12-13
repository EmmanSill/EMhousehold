package com.example.familyos.model

import org.json.JSONArray
import org.json.JSONObject

/**
 * Built-in smart household email templates for the Email Composer.
 */
enum class EmailTemplateType(
  val displayName: String,
  val shortLabel: String,
  val subtitle: String,
  val defaultPdfPresetId: String,
  val defaultIcsWindowDays: Int
) {
  WEEKLY_FAMILY_BRIEFING(
    displayName = "Weekly Family Briefing",
    shortLabel = "Weekly Plan",
    subtitle = "Calendar, meals, chores, birthdays & home care",
    defaultPdfPresetId = "weekly_fridge_pack",
    defaultIcsWindowDays = 7
  ),
  TODAY_SNAPSHOT(
    displayName = "Today's Snapshot",
    shortLabel = "Today",
    subtitle = "Today's schedule, dinner prep & priority tasks",
    defaultPdfPresetId = "kitchen_prep_bundle",
    defaultIcsWindowDays = 1
  ),
  GROCERY_RESTOCK(
    displayName = "Grocery & Pantry Restock",
    shortLabel = "Groceries",
    subtitle = "Aisle shopping list, budget estimate & expiring items",
    defaultPdfPresetId = "grocery_run_sheet",
    defaultIcsWindowDays = 7
  ),
  HOME_MAINTENANCE_REQUEST(
    displayName = "Home Maintenance & Vendor",
    shortLabel = "Maintenance",
    subtitle = "Due and overdue upkeep checklist for partner or vendor",
    defaultPdfPresetId = "home_care_pack",
    defaultIcsWindowDays = 30
  ),
  RELATIONSHIPS_CARE(
    displayName = "Relationships & Celebrations",
    shortLabel = "Celebrations",
    subtitle = "Upcoming birthdays, anniversaries & gift budget summary",
    defaultPdfPresetId = "relationships_care_pack",
    defaultIcsWindowDays = 30
  ),
  CAREGIVER_HANDOVER(
    displayName = "Caregiver & Babysitter Handover",
    shortLabel = "Caregiver",
    subtitle = "Schedule, meal plan, routines & emergency contacts",
    defaultPdfPresetId = "caregiver_handover_pack",
    defaultIcsWindowDays = 3
  )
}

/**
 * Reusable household recipient preset saved locally in DataStore.
 */
data class EmailRecipientPreset(
  val id: String,
  val label: String,
  val emailsCsv: String,
  val roleTag: String = "Family"
) {
  val emailList: List<String>
    get() = emailsCsv
      .split(",", ";", "\n")
      .map { it.trim() }
      .filter { it.contains("@") && it.contains(".") }
      .distinct()
}

/**
 * Pre-rendered smart email draft returned by [com.example.familyos.domain.HouseholdEmailComposerEngine].
 */
data class EmailDraftPreview(
  val template: EmailTemplateType,
  val subject: String,
  val body: String,
  val highlightsCount: Int,
  val suggestedPdfSheetIds: List<String>,
  val suggestedIcsWindowDays: Int
)

/**
 * Writable or readable Android/Google Calendar account discovered via CalendarContract.
 */
data class DeviceCalendarAccount(
  val calendarId: Long,
  val displayName: String,
  val accountName: String,
  val accountType: String = "",
  val colorInt: Int = 0xFF4A66F5.toInt(),
  val isPrimary: Boolean = false
)

/**
 * External calendar event read from the device's Android/Google Calendar provider.
 */
data class ImportedDeviceCalendarEvent(
  val deviceEventId: Long,
  val calendarId: Long,
  val calendarDisplayName: String,
  val title: String,
  val dateString: String,
  val startTime: String,
  val endTime: String,
  val allDay: Boolean,
  val location: String = "",
  val description: String = "",
  val startEpochMillis: Long,
  val endEpochMillis: Long,
  val colorInt: Int = 0xFF4A66F5.toInt()
)

/**
 * Detected time overlap between an external device calendar event and a FamilyOS schedule item.
 */
data class CalendarConflictWarning(
  val dateString: String,
  val deviceEventTitle: String,
  val familyItemTitle: String,
  val timeWindowLabel: String
)

/**
 * Per-device two-way Calendar sync configuration persisted in DataStore.
 */
data class CalendarSyncModulePreferences(
  val selectedCalendarId: Long = -1L,
  val selectedCalendarName: String = "",
  val syncFamilyEvents: Boolean = true,
  val syncPlannedMeals: Boolean = true,
  val syncRelationships: Boolean = true,
  val syncHomeMaintenance: Boolean = true,
  val syncChores: Boolean = false,
  val syncGroceryTrip: Boolean = false,
  val twoWayImportEnabled: Boolean = true,
  val importWindowDays: Int = 30,
  val lastSyncedAtMillis: Long = 0L,
  val lastImportedCount: Int = 0
)

/**
 * Pure JVM JSON serializer for [EmailRecipientPreset] lists stored in DataStore.
 */
object EmailRecipientPresetSerializer {
  fun defaultPresets(): List<EmailRecipientPreset> = listOf(
    EmailRecipientPreset(id = "preset_family", label = "Family Group", emailsCsv = "", roleTag = "Family"),
    EmailRecipientPreset(id = "preset_partner", label = "Partner", emailsCsv = "", roleTag = "Partner"),
    EmailRecipientPreset(id = "preset_caregiver", label = "Caregiver", emailsCsv = "", roleTag = "Caregiver"),
    EmailRecipientPreset(id = "preset_extended", label = "Extended Family", emailsCsv = "", roleTag = "Extended")
  )

  fun toJson(presets: List<EmailRecipientPreset>): String {
    val arr = JSONArray()
    presets.forEach { preset ->
      arr.put(
        JSONObject().apply {
          put("id", preset.id)
          put("label", preset.label)
          put("emailsCsv", preset.emailsCsv)
          put("roleTag", preset.roleTag)
        }
      )
    }
    return arr.toString()
  }

  fun fromJson(raw: String): List<EmailRecipientPreset> {
    if (raw.isBlank()) return defaultPresets()
    return runCatching {
      val arr = JSONArray(raw)
      val out = mutableListOf<EmailRecipientPreset>()
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val id = obj.optString("id").ifBlank { "preset_$i" }
        val label = obj.optString("label").ifBlank { "Group ${i + 1}" }
        out.add(
          EmailRecipientPreset(
            id = id,
            label = label,
            emailsCsv = obj.optString("emailsCsv"),
            roleTag = obj.optString("roleTag", "Family")
          )
        )
      }
      if (out.isEmpty()) defaultPresets() else out
    }.getOrElse { defaultPresets() }
  }
}
