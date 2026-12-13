package com.example.familyos.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ChecklistCategory(
  val displayName: String,
  val shortLabel: String,
  val iconKey: String
) {
  ROUTINE("Daily & Weekly Routines", "Routine", "routine"),
  TRAVEL_PACKING("Travel & Packing", "Travel", "travel"),
  HOME_OPS("Home & Cleaning", "Home", "home"),
  EVENT_PARTY("Events & Hosting", "Event", "event"),
  EMERGENCY("Safety & Emergency", "Safety", "safety"),
  SHOPPING_ERRANDS("Errands & Prep", "Errands", "errands"),
  PERSONAL_GOAL("Personal & Focus", "Personal", "personal"),
  CUSTOM("Custom Checklist", "Custom", "custom");

  companion object {
    fun fromNameOrDefault(raw: String?): ChecklistCategory =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: CUSTOM
  }
}

enum class ChecklistRecurrence(
  val displayName: String,
  val shortLabel: String
) {
  ONE_TIME("One-Time", "One-Time"),
  DAILY("Resets Daily", "Daily"),
  WEEKDAYS("Resets Weekdays", "Weekdays"),
  WEEKLY("Resets Weekly", "Weekly"),
  MONTHLY("Resets Monthly", "Monthly"),
  SEASONAL("Resets Seasonally", "Seasonal");

  companion object {
    fun fromNameOrDefault(raw: String?): ChecklistRecurrence =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: ONE_TIME
  }
}

enum class ChecklistApprovalStatus(val displayName: String) {
  NONE("Standard"),
  AWAITING_APPROVAL("Awaiting Sign-Off"),
  APPROVED("Approved"),
  NEEDS_REVISION("Needs Redo");

  companion object {
    fun fromNameOrDefault(raw: String?): ChecklistApprovalStatus =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NONE
  }
}

enum class ChecklistLinkedSpace(val displayName: String) {
  NONE("All Household"),
  KITCHEN("Kitchen & Meals"),
  CHORES("Household Chores"),
  WARDROBE("Family Wardrobe"),
  BODY_CARE("Body Care"),
  LIBRARY_GROWTH("Library & Growth"),
  GOALS_PROJECTS("Goals & Projects");

  companion object {
    fun fromNameOrDefault(raw: String?): ChecklistLinkedSpace =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NONE
  }
}

data class ChecklistSubItem(
  val id: String = "sub_${UUID.randomUUID().toString().take(8)}",
  val title: String,
  val checked: Boolean = false
)

data class ChecklistSection(
  val id: String = "sec_${UUID.randomUUID().toString().take(8)}",
  val title: String,
  val collapsed: Boolean = false
)

data class ChecklistItem(
  val id: String = "chk_item_${UUID.randomUUID().toString().take(8)}",
  val sectionId: String = "sec_default",
  val title: String,
  val notes: String = "",
  val checked: Boolean = false,
  val checkedByMemberId: String = "",
  val checkedByMemberName: String = "",
  val checkedAtMillis: Long = 0L,
  val assignedMemberId: String = "",
  val assignedMemberName: String = "",
  val dueTime: String = "",
  val requirePhotoProof: Boolean = false,
  val photoProofUri: String = "",
  val subItems: List<ChecklistSubItem> = emptyList(),
  val sortOrder: Int = 0
) {
  val completedSubItemCount: Int get() = subItems.count { it.checked }
  val hasSubItems: Boolean get() = subItems.isNotEmpty()
  val isMissingRequiredPhoto: Boolean get() = requirePhotoProof && photoProofUri.isBlank()
}

data class HouseholdChecklist(
  val id: String = "chk_${UUID.randomUUID().toString().take(10)}",
  val title: String,
  val description: String = "",
  val category: ChecklistCategory = ChecklistCategory.CUSTOM,
  val linkedSpace: ChecklistLinkedSpace = ChecklistLinkedSpace.NONE,
  val pinned: Boolean = false,
  val isTemplate: Boolean = false,
  val archived: Boolean = false,
  val privateItem: Boolean = false,
  val ownerMemberId: String = "",
  val ownerMemberName: String = "",
  val ownerUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = "",
  val recurrence: ChecklistRecurrence = ChecklistRecurrence.ONE_TIME,
  val resetDaysOfWeek: List<Int> = emptyList(), // 1 = Mon .. 7 = Sun
  val resetTime: String = "06:00",
  val lastResetCycleKey: String = "",
  val gamificationEnabled: Boolean = false,
  val pointsReward: Int = 15,
  val streakCount: Int = 0,
  val bestStreakCount: Int = 0,
  val lastCompletedDateString: String = "",
  val requiresApproval: Boolean = false,
  val approvalStatus: ChecklistApprovalStatus = ChecklistApprovalStatus.NONE,
  val approvedByName: String = "",
  val approvalNote: String = "",
  val sections: List<ChecklistSection> = listOf(ChecklistSection(id = "sec_default", title = "Checklist Items")),
  val items: List<ChecklistItem> = emptyList(),
  val updatedAtMillis: Long = System.currentTimeMillis()
) {
  val totalItemCount: Int get() = items.size
  val completedItemCount: Int get() = items.count { it.checked }
  val progressFraction: Float
    get() = if (items.isEmpty()) 0f else (completedItemCount.toFloat() / items.size.toFloat()).coerceIn(0f, 1f)
  val completionPercent: Int get() = (progressFraction * 100f).toInt()
  val isAllComplete: Boolean get() = items.isNotEmpty() && items.all { it.checked }
  val hasAnyChecked: Boolean get() = items.any { it.checked || it.subItems.any { sub -> sub.checked } }
  val missingRequiredPhotoCount: Int get() = items.count { it.requirePhotoProof && it.photoProofUri.isBlank() }

  fun isVisibleTo(currentUid: String?, currentMemberId: String?): Boolean {
    if (!privateItem) return true
    val cleanUid = currentUid.orEmpty().trim()
    val cleanMember = currentMemberId.orEmpty().trim()
    if (ownerUid.isNotBlank() && cleanUid.isNotBlank()) return ownerUid == cleanUid
    if (ownerMemberId.isNotBlank() && cleanMember.isNotBlank()) return ownerMemberId == cleanMember
    return ownerUid.isBlank() && ownerMemberId.isBlank()
  }
}

data class ChecklistRunLog(
  val id: String = "chk_run_${UUID.randomUUID().toString().take(10)}",
  val checklistId: String,
  val checklistTitle: String,
  val category: ChecklistCategory = ChecklistCategory.CUSTOM,
  val cycleKey: String = "",
  val completedItemCount: Int = 0,
  val totalItemCount: Int = 0,
  val completionPercent: Int = 0,
  val completedByMemberId: String = "",
  val completedByMemberName: String = "",
  val pointsAwarded: Int = 0,
  val approvalStatus: ChecklistApprovalStatus = ChecklistApprovalStatus.NONE,
  val approvedByName: String = "",
  val notes: String = "",
  val privateItem: Boolean = false,
  val ownerUid: String = "",
  val timestampMillis: Long = System.currentTimeMillis()
)

sealed interface ChecklistAiUiState {
  data object Idle : ChecklistAiUiState
  data class Loading(val statusMessage: String = "Drafting structured checklist...") : ChecklistAiUiState
  data class DraftReady(
    val draft: HouseholdChecklist,
    val sourceSummary: String
  ) : ChecklistAiUiState
  data class Error(val message: String) : ChecklistAiUiState
}

sealed interface ChecklistPosterUiState {
  data object Idle : ChecklistPosterUiState
  data class Generating(
    val checklistId: String,
    val statusMessage: String = "Illustrating friendly animated storyboard (may take 30–60s)..."
  ) : ChecklistPosterUiState
  data class Ready(
    val checklistId: String,
    val illustrationUri: String,
    val generatedAtMillis: Long = System.currentTimeMillis()
  ) : ChecklistPosterUiState
  data class Error(
    val checklistId: String,
    val message: String
  ) : ChecklistPosterUiState
}

data class ChecklistPosterOptions(
  val inkMode: PrintInkMode = PrintInkMode.COLOR,
  val paperSize: PrintPaperSize = PrintPaperSize.A4,
  val includeRewardStarTracker: Boolean = true,
  val includeQrCode: Boolean = true
)

enum class UnifiedSpaceChecklistSource(val displayLabel: String) {
  CHORE_SOP("Chores"),
  BODY_CARE_ROUTINE("Body Care"),
  GROCERY_SHOPPING("Groceries"),
  HOME_MAINTENANCE("Maintenance"),
  WARDROBE_CAPSULE("Wardrobe"),
  LIBRARY_STUDY_AREA("Library & Study"),
  GOAL_PROJECT_TASKS("Goals & Projects")
}

data class UnifiedSpaceChecklistStep(
  val id: String,
  val label: String,
  val checked: Boolean,
  val subtitle: String = "",
  val badge: String = ""
)

data class UnifiedSpaceChecklistCard(
  val id: String,
  val source: UnifiedSpaceChecklistSource,
  val sourceEntityId: String,
  val title: String,
  val subtitle: String,
  val spaceLabel: String,
  val doneCount: Int,
  val totalCount: Int,
  val steps: List<UnifiedSpaceChecklistStep>,
  val assigneeName: String = ""
) {
  val progressFraction: Float
    get() = if (totalCount <= 0) 0f else (doneCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
  val isComplete: Boolean get() = totalCount > 0 && doneCount >= totalCount
}

object ChecklistJsonCodec {
  fun encodeSections(sections: List<ChecklistSection>): String {
    val arr = JSONArray()
    sections.forEach { sec ->
      arr.put(
        JSONObject().apply {
          put("id", sec.id)
          put("title", sec.title)
          put("collapsed", sec.collapsed)
        }
      )
    }
    return arr.toString()
  }

  fun decodeSections(raw: String?): List<ChecklistSection> {
    if (raw.isNullOrBlank()) return listOf(ChecklistSection(id = "sec_default", title = "Checklist Items"))
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val id = obj.optString("id").ifBlank { "sec_$i" }
          val title = obj.optString("title").ifBlank { "Section ${i + 1}" }
          add(ChecklistSection(id = id, title = title, collapsed = obj.optBoolean("collapsed", false)))
        }
      }.ifEmpty { listOf(ChecklistSection(id = "sec_default", title = "Checklist Items")) }
    }.getOrElse { listOf(ChecklistSection(id = "sec_default", title = "Checklist Items")) }
  }

  fun encodeItems(items: List<ChecklistItem>): String {
    val arr = JSONArray()
    items.forEachIndexed { index, item ->
      val subArr = JSONArray()
      item.subItems.forEach { sub ->
        subArr.put(
          JSONObject().apply {
            put("id", sub.id)
            put("title", sub.title)
            put("checked", sub.checked)
          }
        )
      }
      arr.put(
        JSONObject().apply {
          put("id", item.id)
          put("sectionId", item.sectionId)
          put("title", item.title)
          put("notes", item.notes)
          put("checked", item.checked)
          put("checkedByMemberId", item.checkedByMemberId)
          put("checkedByMemberName", item.checkedByMemberName)
          put("checkedAtMillis", item.checkedAtMillis)
          put("assignedMemberId", item.assignedMemberId)
          put("assignedMemberName", item.assignedMemberName)
          put("dueTime", item.dueTime)
          put("requirePhotoProof", item.requirePhotoProof)
          put("photoProofUri", item.photoProofUri)
          put("subItems", subArr)
          put("sortOrder", index)
        }
      )
    }
    return arr.toString()
  }

  fun decodeItems(raw: String?): List<ChecklistItem> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val subArr = obj.optJSONArray("subItems")
          val subs = buildList {
            if (subArr != null) {
              for (j in 0 until subArr.length()) {
                val subObj = subArr.optJSONObject(j) ?: continue
                val subTitle = subObj.optString("title").trim()
                if (subTitle.isNotBlank()) {
                  add(
                    ChecklistSubItem(
                      id = subObj.optString("id").ifBlank { "sub_${i}_$j" },
                      title = subTitle,
                      checked = subObj.optBoolean("checked", false)
                    )
                  )
                }
              }
            }
          }
          val itemTitle = obj.optString("title").trim()
          if (itemTitle.isNotBlank()) {
            add(
              ChecklistItem(
                id = obj.optString("id").ifBlank { "chk_item_$i" },
                sectionId = obj.optString("sectionId").ifBlank { "sec_default" },
                title = itemTitle,
                notes = obj.optString("notes"),
                checked = obj.optBoolean("checked", false),
                checkedByMemberId = obj.optString("checkedByMemberId"),
                checkedByMemberName = obj.optString("checkedByMemberName"),
                checkedAtMillis = obj.optLong("checkedAtMillis", 0L),
                assignedMemberId = obj.optString("assignedMemberId"),
                assignedMemberName = obj.optString("assignedMemberName"),
                dueTime = obj.optString("dueTime"),
                requirePhotoProof = obj.optBoolean("requirePhotoProof", false),
                photoProofUri = obj.optString("photoProofUri"),
                subItems = subs,
                sortOrder = obj.optInt("sortOrder", i)
              )
            )
          }
        }
      }.sortedBy { it.sortOrder }
    }.getOrElse { emptyList() }
  }

  fun encodeIntList(values: List<Int>): String = values.distinct().sorted().joinToString(",")

  fun decodeIntList(raw: String?): List<Int> =
    raw.orEmpty().split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.distinct().sorted()
}
