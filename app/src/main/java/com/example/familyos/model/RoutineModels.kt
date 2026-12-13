package com.example.familyos.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class RoutineTimeBlock(
  val displayName: String,
  val shortLabel: String,
  val defaultStartTime: String,
  val windowHint: String
) {
  MORNING(
    displayName = "Morning Block",
    shortLabel = "Morning",
    defaultStartTime = "07:15",
    windowHint = "05:00 – 11:59"
  ),
  AFTERNOON(
    displayName = "Afternoon Block",
    shortLabel = "Afternoon",
    defaultStartTime = "15:30",
    windowHint = "12:00 – 16:59"
  ),
  EVENING(
    displayName = "Evening Block",
    shortLabel = "Evening",
    defaultStartTime = "20:00",
    windowHint = "17:00 – 23:59"
  ),
  WEEKEND_SEASONAL(
    displayName = "Weekend & Seasonal",
    shortLabel = "Reset",
    defaultStartTime = "09:30",
    windowHint = "Weekend / Monthly"
  ),
  ANYTIME(
    displayName = "Anytime Flow",
    shortLabel = "Anytime",
    defaultStartTime = "10:00",
    windowHint = "Flexible window"
  );

  companion object {
    fun fromNameOrDefault(raw: String?): RoutineTimeBlock =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: MORNING

    fun forHourOfDay(hour24: Int): RoutineTimeBlock = when {
      hour24 in 5..11 -> MORNING
      hour24 in 12..16 -> AFTERNOON
      else -> EVENING
    }
  }
}

enum class RoutineRecurrence(
  val displayName: String,
  val shortLabel: String
) {
  DAILY("Every Day", "Daily"),
  WEEKDAYS("Weekdays (Mon–Fri)", "Weekdays"),
  WEEKENDS("Weekends (Sat–Sun)", "Weekends"),
  WEEKLY("Weekly", "Weekly"),
  MONTHLY("Monthly", "Monthly"),
  SEASONAL("Seasonal Reset", "Seasonal"),
  CUSTOM_DAYS("Custom Days", "Custom");

  companion object {
    fun fromNameOrDefault(raw: String?): RoutineRecurrence =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: DAILY
  }
}

enum class RoutineApprovalStatus(val displayName: String) {
  NONE("Standard"),
  AWAITING_APPROVAL("Awaiting Sign-Off"),
  APPROVED("Approved"),
  NEEDS_REVISION("Needs Redo");

  companion object {
    fun fromNameOrDefault(raw: String?): RoutineApprovalStatus =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NONE
  }
}

/**
 * Typed system bindings allowing any RoutineStep to orchestrate every FamilyOS module
 * seamlessly from inside Routines Hub or the step-by-step Focus Runner.
 */
enum class RoutineTargetSpace(
  val displayName: String,
  val shortBadge: String,
  val deepLinkUri: String
) {
  GENERAL("Timed Habit Step", "Routine", "familyos://routines"),
  KITCHEN_MEAL_PREP("Kitchen Meal Prep", "Kitchen", "familyos://today"),
  KITCHEN_PANTRY_CHECK("Pantry & Fridge Check", "Pantry", "familyos://inventory"),
  SHOPPING_PREP("Shopping List Review", "Shopping", "familyos://grocery"),
  CHORE("Tasks & Chores", "Chore", "familyos://chores"),
  HOME_MAINTENANCE("Home Maintenance", "Maint.", "familyos://maintenance"),
  BODY_CARE_RITUAL("Body Care Ritual", "Body Care", "familyos://bodycare"),
  WARDROBE_OUTFIT("Wardrobe & Outfits", "Wardrobe", "familyos://wardrobe"),
  LIBRARY_STUDY("Library & Study", "Study", "familyos://library"),
  GOAL_PROJECT_TASK("Goals & Projects", "Goal/Task", "familyos://goals"),
  CHECKLIST("Checklists Hub", "Checklist", "familyos://checklists"),
  RELATIONSHIP_CHECKIN("Relationships & Care", "Care", "familyos://relationships"),
  CALENDAR_EVENT("Calendar & Notes", "Calendar", "familyos://calendar");

  companion object {
    fun fromNameOrDefault(raw: String?): RoutineTargetSpace =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: GENERAL
  }
}

data class RoutineStep(
  val id: String = "rstep_${UUID.randomUUID().toString().take(8)}",
  val title: String,
  val notes: String = "",
  val estimatedSeconds: Int = 180,
  val targetSpace: RoutineTargetSpace = RoutineTargetSpace.GENERAL,
  val targetEntityId: String = "",
  val targetLabelSnapshot: String = "",
  val checked: Boolean = false,
  val checkedByMemberId: String = "",
  val checkedByMemberName: String = "",
  val checkedAtMillis: Long = 0L,
  val sortOrder: Int = 0
) {
  val estimatedMinutesRounded: Int
    get() = ((estimatedSeconds.coerceAtLeast(30) + 59) / 60).coerceAtLeast(1)
}

data class HouseholdRoutine(
  val id: String = "rtn_${UUID.randomUUID().toString().take(10)}",
  val title: String,
  val description: String = "",
  val timeBlock: RoutineTimeBlock = RoutineTimeBlock.MORNING,
  val scheduledTime: String = "07:15",
  val recurrence: RoutineRecurrence = RoutineRecurrence.DAILY,
  val daysOfWeek: List<Int> = emptyList(), // ISO DayOfWeek integers 1=Mon .. 7=Sun
  val lastResetCycleKey: String = "",
  val assignedMemberIds: List<String> = emptyList(),
  val assignedMemberNames: List<String> = emptyList(),
  val steps: List<RoutineStep> = emptyList(),
  val gamificationEnabled: Boolean = false,
  val pointsReward: Int = 20,
  val requiresApproval: Boolean = false,
  val approvalStatus: RoutineApprovalStatus = RoutineApprovalStatus.NONE,
  val approvedByName: String = "",
  val approvalNote: String = "",
  val streakCount: Int = 0,
  val bestStreakCount: Int = 0,
  val lastCompletedDateString: String = "",
  val pinned: Boolean = false,
  val isTemplate: Boolean = false,
  val archived: Boolean = false,
  val privateItem: Boolean = false,
  val ownerMemberId: String = "",
  val ownerMemberName: String = "",
  val ownerUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
) {
  val totalStepCount: Int get() = steps.size
  val completedStepCount: Int get() = steps.count { it.checked }
  val isAllStepsComplete: Boolean get() = totalStepCount > 0 && completedStepCount == totalStepCount
  val progressFraction: Float
    get() = if (totalStepCount == 0) 0f else completedStepCount.toFloat() / totalStepCount.toFloat()

  val totalEstimatedSeconds: Int
    get() = steps.sumOf { it.estimatedSeconds.coerceAtLeast(30) }

  val totalEstimatedMinutes: Int
    get() = if (steps.isEmpty()) 0 else ((totalEstimatedSeconds + 59) / 60).coerceAtLeast(1)

  val linkedSpaces: List<RoutineTargetSpace>
    get() = steps.map { it.targetSpace }.distinct()

  fun isVisibleTo(currentUid: String?, activeMemberId: String?): Boolean {
    if (!privateItem) return true
    if (!currentUid.isNullOrBlank() && ownerUid.isNotBlank()) return ownerUid == currentUid
    if (!activeMemberId.isNullOrBlank() && ownerMemberId.isNotBlank()) return ownerMemberId == activeMemberId
    return ownerUid.isBlank()
  }
}

data class RoutineRunLog(
  val id: String = "rrun_${UUID.randomUUID().toString().take(10)}",
  val routineId: String,
  val routineTitle: String,
  val timeBlock: RoutineTimeBlock = RoutineTimeBlock.MORNING,
  val cycleKey: String = "",
  val completedStepCount: Int = 0,
  val totalStepCount: Int = 0,
  val completionPercent: Int = 0,
  val durationSecondsSpent: Int = 0,
  val completedByMemberId: String = "",
  val completedByMemberName: String = "",
  val pointsAwarded: Int = 0,
  val approvalStatus: RoutineApprovalStatus = RoutineApprovalStatus.NONE,
  val approvedByName: String = "",
  val notes: String = "",
  val privateItem: Boolean = false,
  val ownerUid: String = "",
  val timestampMillis: Long = System.currentTimeMillis()
)

data class RoutineLiveStepStatus(
  val targetSpace: RoutineTargetSpace,
  val linkedTargetExists: Boolean,
  val isLinkedEntityLiveCompleted: Boolean,
  val liveSummary: String,
  val actionLabel: String
)

data class RoutineFocusRunnerState(
  val routineId: String,
  val stepIndex: Int = 0,
  val remainingSeconds: Int = 180,
  val isRunning: Boolean = false,
  val totalElapsedSeconds: Int = 0,
  val completedSession: Boolean = false
)

sealed interface RoutineAiUiState {
  data object Idle : RoutineAiUiState
  data class Loading(val statusText: String = "Designing your cross-system routine...") : RoutineAiUiState
  data class Preview(val routine: HouseholdRoutine, val promptUsed: String) : RoutineAiUiState
  data class Error(val message: String) : RoutineAiUiState
}

object RoutineJsonCodec {
  fun encodeIntList(values: List<Int>): String =
    values.filter { it in 1..7 }.distinct().sorted().joinToString(",")

  fun decodeIntList(csv: String?): List<Int> =
    csv.orEmpty()
      .split(',')
      .mapNotNull { it.trim().toIntOrNull() }
      .filter { it in 1..7 }
      .distinct()
      .sorted()

  fun encodeStringList(values: List<String>): String = JSONArray().apply {
    values.forEach { put(it) }
  }.toString()

  fun decodeStringList(json: String?): List<String> = runCatching {
    val arr = JSONArray(json.orEmpty().ifBlank { "[]" })
    (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).takeIf { it.isNotBlank() } }
  }.getOrDefault(emptyList())

  fun encodeSteps(steps: List<RoutineStep>): String = JSONArray().apply {
    steps.forEachIndexed { idx, step ->
      put(
        JSONObject().apply {
          put("id", step.id)
          put("title", step.title)
          put("notes", step.notes)
          put("estimatedSeconds", step.estimatedSeconds)
          put("targetSpace", step.targetSpace.name)
          put("targetEntityId", step.targetEntityId)
          put("targetLabelSnapshot", step.targetLabelSnapshot)
          put("checked", step.checked)
          put("checkedByMemberId", step.checkedByMemberId)
          put("checkedByMemberName", step.checkedByMemberName)
          put("checkedAtMillis", step.checkedAtMillis)
          put("sortOrder", idx)
        }
      )
    }
  }.toString()

  fun decodeSteps(json: String?): List<RoutineStep> = runCatching {
    val arr = JSONArray(json.orEmpty().ifBlank { "[]" })
    (0 until arr.length()).mapNotNull { idx ->
      val o = arr.optJSONObject(idx) ?: return@mapNotNull null
      val title = o.optString("title").trim()
      if (title.isBlank()) return@mapNotNull null
      RoutineStep(
        id = o.optString("id").ifBlank { "rstep_${idx}_${title.hashCode()}" },
        title = title,
        notes = o.optString("notes"),
        estimatedSeconds = o.optInt("estimatedSeconds", 180).coerceIn(30, 7200),
        targetSpace = RoutineTargetSpace.fromNameOrDefault(o.optString("targetSpace")),
        targetEntityId = o.optString("targetEntityId"),
        targetLabelSnapshot = o.optString("targetLabelSnapshot"),
        checked = o.optBoolean("checked", false),
        checkedByMemberId = o.optString("checkedByMemberId"),
        checkedByMemberName = o.optString("checkedByMemberName"),
        checkedAtMillis = o.optLong("checkedAtMillis", 0L),
        sortOrder = o.optInt("sortOrder", idx)
      )
    }.sortedBy { it.sortOrder }
  }.getOrDefault(emptyList())
}
