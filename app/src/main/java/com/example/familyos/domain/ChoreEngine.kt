package com.example.familyos.domain

import com.example.familyos.model.ChoreActivityLog
import com.example.familyos.model.ChoreAssignmentMode
import com.example.familyos.model.ChoreAttachmentFile
import com.example.familyos.model.ChoreChecklistItem
import com.example.familyos.model.ChoreFileCategory
import com.example.familyos.model.ChoreLogEntryType
import com.example.familyos.model.ChoreRecurrence
import com.example.familyos.model.ChoreReward
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.ChoreSupplyCategory
import com.example.familyos.model.ChoreSupplyItem
import com.example.familyos.model.ChoreTemplate
import com.example.familyos.model.ChoreTimeBlock
import com.example.familyos.model.ChoreZone
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.GroceryRestockReason
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.MealType
import com.example.familyos.model.MemberChoreStats
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.familyos.data.local.JsonHelper
import com.example.familyos.model.StockLevel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class ChoreCompletionResult(
  val updatedChore: HouseholdChore,
  val activityLog: ChoreActivityLog?,
  val rotatedToNextMember: Boolean,
  val message: String,
  val activityLogs: List<ChoreActivityLog> = listOfNotNull(activityLog)
)

data class ChoreUndoResult(
  val updatedChore: HouseholdChore,
  val removedLogIds: List<String>,
  val message: String
)

data class NextRotationAssignment(
  val memberId: String?,
  val memberName: String,
  val nextRotationIndex: Int,
  val effectivePoolIds: List<String>
)

/**
 * Pure, deterministic business logic engine for FamilyOS Household Chores:
 * - Smart round-robin rotation across family member pools
 * - Parent approval workflow & point ledger transitions (with Before/After proof photos)
 * - Interactive multi-step checklists, time blocks, and 7-day calendar scheduling
 * - Dedicated Cleaning Supplies stock inventory linked with the Kitchen Shopping List
 * - Attached Instruction Manuals, Warranty PDFs, and SOP guides
 * - Consecutive-day streak & family leaderboard calculations
 * - Deterministic meal-linked kitchen chore generation (Set Table, Dishes, Wipe Counters)
 */
object ChoreEngine {

  val ALL_WEEKDAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

  fun todayIsoDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  fun currentTime24h(): String = SimpleDateFormat("HH:mm", Locale.US).format(Date())

  fun dayOfWeekShortForIsoDate(isoDate: String): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    val parsed = runCatching { fmt.parse(isoDate) }.getOrNull()
    if (parsed != null) cal.time = parsed
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
      Calendar.MONDAY -> "Mon"
      Calendar.TUESDAY -> "Tue"
      Calendar.WEDNESDAY -> "Wed"
      Calendar.THURSDAY -> "Thu"
      Calendar.FRIDAY -> "Fri"
      Calendar.SATURDAY -> "Sat"
      else -> "Sun"
    }
  }

  fun inferTimeBlockFromTime(dueTime24h: String): ChoreTimeBlock {
    val hour = dueTime24h.substringBefore(":").trim().toIntOrNull() ?: return ChoreTimeBlock.EVENING
    return when {
      hour < 12 -> ChoreTimeBlock.MORNING
      hour < 17 -> ChoreTimeBlock.AFTERNOON
      else -> ChoreTimeBlock.EVENING
    }
  }

  fun isParentOrCreatorRole(role: String): Boolean {
    val normalized = role.trim().lowercase(Locale.US)
    return normalized.contains("parent") ||
      normalized.contains("creator") ||
      normalized.contains("mom") ||
      normalized.contains("dad") ||
      normalized.contains("partner") ||
      normalized.contains("guardian") ||
      normalized.contains("admin") ||
      normalized.contains("adult")
  }

  fun addDaysToIsoDate(isoDate: String, daysToAdd: Int): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    val parsed = runCatching { fmt.parse(isoDate) }.getOrNull()
    if (parsed != null) cal.time = parsed
    cal.add(Calendar.DAY_OF_YEAR, daysToAdd)
    return fmt.format(cal.time)
  }

  fun computeNextDueDate(currentDueDate: String, recurrence: ChoreRecurrence, todayDate: String = todayIsoDate()): String {
    val baseDate = if (currentDueDate >= todayDate) currentDueDate else todayDate
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    val parsed = runCatching { fmt.parse(baseDate) }.getOrNull()
    if (parsed != null) cal.time = parsed

    return when (recurrence) {
      ChoreRecurrence.DAILY -> {
        cal.add(Calendar.DAY_OF_YEAR, 1)
        fmt.format(cal.time)
      }
      ChoreRecurrence.WEEKDAYS -> {
        do {
          cal.add(Calendar.DAY_OF_YEAR, 1)
          val dow = cal.get(Calendar.DAY_OF_WEEK)
        } while (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY)
        fmt.format(cal.time)
      }
      ChoreRecurrence.WEEKLY -> {
        cal.add(Calendar.DAY_OF_YEAR, 7)
        fmt.format(cal.time)
      }
      ChoreRecurrence.ONCE, ChoreRecurrence.MEAL_LINKED -> currentDueDate
    }
  }

  /**
   * Toggles a single sub-task step in a chore's checklist without completing the entire chore.
   */
  fun toggleChecklistStep(chore: HouseholdChore, stepId: String): HouseholdChore {
    val updatedList = chore.checklist.map { step ->
      if (step.id == stepId) step.copy(isCompleted = !step.isCompleted) else step
    }
    return chore.copy(checklist = updatedList)
  }

  /**
   * Returns (completedStepsCount, totalStepsCount) for a chore's checklist.
   */
  fun checklistProgress(chore: HouseholdChore): Pair<Int, Int> {
    if (chore.checklist.isEmpty()) return 0 to 0
    return chore.checklist.count { it.isCompleted } to chore.checklist.size
  }

  /**
   * Returns true if a cleaning supply item is running low or empty and needs restock.
   */
  fun supplyNeedsRestock(supply: ChoreSupplyItem): Boolean {
    return supply.stockLevel == StockLevel.LOW ||
      supply.stockLevel == StockLevel.EMPTY ||
      (supply.minQuantity > 0.0 && supply.quantity <= supply.minQuantity && supply.stockLevel != StockLevel.FULL)
  }

  /**
   * Cycles a cleaning supply's stock level (FULL -> HALF -> LOW -> EMPTY -> FULL) and adjusts quantity.
   */
  fun cycleSupplyStockLevel(supply: ChoreSupplyItem, updatedByName: String = supply.updatedByMemberName): ChoreSupplyItem {
    val nextLevel = when (supply.stockLevel) {
      StockLevel.FULL -> StockLevel.HALF
      StockLevel.HALF -> StockLevel.LOW
      StockLevel.LOW -> StockLevel.EMPTY
      StockLevel.EMPTY -> StockLevel.FULL
    }
    val nextQty = when (nextLevel) {
      StockLevel.FULL -> maxOf(supply.minQuantity * 2.0, 2.0)
      StockLevel.HALF -> maxOf(supply.minQuantity, 1.0)
      StockLevel.LOW -> (supply.minQuantity * 0.5).coerceAtLeast(0.5)
      StockLevel.EMPTY -> 0.0
    }
    return supply.copy(
      stockLevel = nextLevel,
      quantity = nextQty,
      updatedByMemberName = updatedByName
    )
  }

  /**
   * Converts a low/empty [ChoreSupplyItem] into a deterministic [GroceryItem] on the Kitchen Shopping List.
   */
  fun buildSupplyRestockGroceryItem(
    supply: ChoreSupplyItem,
    addedByName: String = "Family"
  ): GroceryItem {
    val restockQty = maxOf(supply.minQuantity, 1.0)
    val restockReason = if (supply.stockLevel == StockLevel.EMPTY || supply.quantity <= 0.0) {
      GroceryRestockReason.OUT_OF_STOCK
    } else {
      GroceryRestockReason.LOW_STOCK
    }
    return GroceryItem(
      id = "groc_supply_${supply.id}",
      name = "${supply.name} (Chores Supply)",
      category = InventoryCategory.OTHER,
      quantity = restockQty,
      unit = supply.unit.ifBlank { "pack" },
      estimatedCostCents = supply.estimatedCostCents.coerceAtLeast(250),
      isPurchased = false,
      isManual = true,
      addedByMemberName = addedByName.ifBlank { "Family" },
      restockReason = restockReason,
      currentStockSnapshot = supply.quantity,
      minStockSnapshot = supply.minQuantity,
      storageLocationName = supply.storageLocation.ifBlank { "Cleaning Closet" },
      itemPhotoUri = supply.photoUri
    )
  }

  /**
   * Returns the deduplicated list of assigned member IDs for a chore, seamlessly supporting both
   * new multi-member `assignedMemberIds` and legacy single `assignedMemberId`.
   */
  fun effectiveAssigneeIds(chore: HouseholdChore): List<String> {
    return if (chore.assignmentMode == ChoreAssignmentMode.ASSIGNED_MEMBER) {
      val multi = chore.assignedMemberIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
      if (multi.isNotEmpty()) multi else listOfNotNull(chore.assignedMemberId?.trim()?.takeIf { it.isNotBlank() })
    } else {
      listOfNotNull(chore.assignedMemberId?.trim()?.takeIf { it.isNotBlank() })
    }
  }

  /**
   * Resolves human-readable assignee display names for a chore using current family profiles
   * with fallback to stored snapshot names.
   */
  fun effectiveAssigneeNames(
    chore: HouseholdChore,
    members: List<FamilyMember> = emptyList()
  ): List<String> {
    val ids = effectiveAssigneeIds(chore)
    if (ids.isNotEmpty()) {
      val byId = members.associateBy { it.id }
      val resolved = ids.mapIndexedNotNull { idx, id ->
        byId[id]?.name?.takeIf { it.isNotBlank() }
          ?: chore.assignedMemberNames.getOrNull(idx)?.takeIf { it.isNotBlank() }
          ?: if (id == chore.assignedMemberId) chore.assignedMemberName.takeIf { it.isNotBlank() } else null
      }.distinct()
      if (resolved.isNotEmpty()) return resolved
    }
    val explicitNames = chore.assignedMemberNames.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    if (explicitNames.isNotEmpty()) return explicitNames
    return listOfNotNull(chore.assignedMemberName.trim().takeIf { it.isNotBlank() })
  }

  /**
   * Formats a compact label for single or multi-member chore assignees (e.g. "Sarah", "Sarah & Leo", "Sarah, Mark +2").
   */
  fun formatAssigneeSummary(
    chore: HouseholdChore,
    members: List<FamilyMember> = emptyList()
  ): String {
    val names = effectiveAssigneeNames(chore, members)
    return when (names.size) {
      0 -> ""
      1 -> names[0]
      2 -> "${names[0]} & ${names[1]}"
      else -> "${names[0]}, ${names[1]} +${names.size - 2}"
    }
  }

  /**
   * Returns true if the given household member is assigned to this chore (either as sole assignee
   * or as part of a multi-member assignment group).
   */
  fun isMemberAssignedToChore(
    chore: HouseholdChore,
    memberId: String,
    memberName: String = ""
  ): Boolean {
    if (memberId.isNotBlank() && memberId in effectiveAssigneeIds(chore)) return true
    if (memberId.isNotBlank() && chore.assignedMemberId == memberId) return true
    if (memberName.isNotBlank()) {
      if (chore.assignedMemberNames.any { it.equals(memberName, ignoreCase = true) }) return true
      if (chore.assignedMemberName.equals(memberName, ignoreCase = true)) return true
    }
    return false
  }

  /**
   * Normalizes multi-member and primary legacy assignment fields so UI, PDFs, notifications, and cloud sync stay in sync.
   */
  fun normalizeChoreAssignments(
    chore: HouseholdChore,
    members: List<FamilyMember>
  ): HouseholdChore {
    if (chore.assignmentMode != ChoreAssignmentMode.ASSIGNED_MEMBER) {
      return chore.copy(
        assignedMemberIds = emptyList(),
        assignedMemberNames = emptyList()
      )
    }
    val byId = members.associateBy { it.id }
    val cleanIds = effectiveAssigneeIds(chore)
    val cleanNames = cleanIds.mapIndexed { idx, id ->
      byId[id]?.name?.takeIf { it.isNotBlank() }
        ?: chore.assignedMemberNames.getOrNull(idx)?.takeIf { it.isNotBlank() }
        ?: if (id == chore.assignedMemberId) chore.assignedMemberName else ""
    }.filter { it.isNotBlank() }
    val summary = when (cleanNames.size) {
      0 -> chore.assignedMemberName
      1 -> cleanNames[0]
      2 -> "${cleanNames[0]} & ${cleanNames[1]}"
      else -> "${cleanNames[0]}, ${cleanNames[1]} +${cleanNames.size - 2}"
    }
    return chore.copy(
      assignedMemberId = cleanIds.firstOrNull(),
      assignedMemberName = summary,
      assignedMemberIds = cleanIds,
      assignedMemberNames = cleanNames
    )
  }

  /**
   * Soft-deletes a chore into the Trash Bin while preserving all fields for instant recovery.
   */
  fun softDeleteChore(
    chore: HouseholdChore,
    deletedByMemberName: String,
    nowMillis: Long = System.currentTimeMillis()
  ): HouseholdChore {
    return chore.copy(
      isDeleted = true,
      deletedAtMillis = nowMillis,
      deletedByMemberName = deletedByMemberName.trim().ifBlank { "Family Member" }
    )
  }

  /**
   * Restores a soft-deleted chore from the Trash Bin back to active tasks.
   */
  fun restoreDeletedChore(chore: HouseholdChore): HouseholdChore {
    return chore.copy(
      isDeleted = false,
      deletedAtMillis = 0L,
      deletedByMemberName = ""
    )
  }

  /**
   * Returns true if the chore has a reversible completion or approval submission that can be undone.
   */
  fun canUndoChoreCompletion(
    chore: HouseholdChore,
    todayDate: String = todayIsoDate()
  ): Boolean {
    if (chore.isDeleted) return false
    if (chore.status == ChoreStatus.COMPLETED || chore.status == ChoreStatus.AWAITING_APPROVAL) {
      return true
    }
    val isRecurring = chore.recurrence == ChoreRecurrence.DAILY ||
      chore.recurrence == ChoreRecurrence.WEEKDAYS ||
      chore.recurrence == ChoreRecurrence.WEEKLY
    return isRecurring &&
      chore.completedAtMillis > 0L &&
      chore.lastCompletionDueDate.isNotBlank() &&
      (chore.lastCompletionDueDate == todayDate || chore.dueDateString > todayDate)
  }

  /**
   * Filters chores scheduled for a given ISO date (`yyyy-MM-dd`) taking into account both exact due date
   * and recurring weekday schedules (`scheduledDaysOfWeek` / `DAILY` / `WEEKDAYS`).
   */
  fun choresScheduledForDay(
    chores: List<HouseholdChore>,
    isoDate: String
  ): List<HouseholdChore> {
    val dayShort = dayOfWeekShortForIsoDate(isoDate)
    val isWeekday = dayShort in listOf("Mon", "Tue", "Wed", "Thu", "Fri")
    return chores.filter { chore ->
      !chore.isDeleted && when {
        chore.dueDateString == isoDate -> true
        chore.status == ChoreStatus.COMPLETED && chore.dueDateString != isoDate -> false
        chore.scheduledDaysOfWeek.isNotEmpty() && dayShort in chore.scheduledDaysOfWeek -> true
        chore.recurrence == ChoreRecurrence.DAILY -> true
        chore.recurrence == ChoreRecurrence.WEEKDAYS && isWeekday -> true
        chore.recurrence == ChoreRecurrence.WEEKLY && dayOfWeekShortForIsoDate(chore.dueDateString) == dayShort -> true
        else -> false
      }
    }.sortedWith(
      compareBy<HouseholdChore> { it.timeBlock.ordinal }
        .thenBy { it.dueTime }
        .thenBy { it.title }
    )
  }

  /**
   * Groups a list of chores by [ChoreTimeBlock] in canonical order (MORNING, AFTERNOON, EVENING, ANYTIME).
   */
  fun groupChoresByTimeBlock(chores: List<HouseholdChore>): Map<ChoreTimeBlock, List<HouseholdChore>> {
    return ChoreTimeBlock.entries.associateWith { block ->
      chores.filter { !it.isDeleted && it.timeBlock == block }
        .sortedWith(compareBy<HouseholdChore> { it.dueTime }.thenBy { it.title })
    }.filterValues { it.isNotEmpty() }
  }

  /**
   * Computes total estimated workload minutes per family member for a specific ISO date.
   */
  fun computeMemberDailyMinutes(
    chores: List<HouseholdChore>,
    members: List<FamilyMember>,
    isoDate: String
  ): Map<String, Int> {
    val scheduled = choresScheduledForDay(chores, isoDate)
    return members.associate { member ->
      val mins = scheduled
        .filter { isMemberAssignedToChore(it, member.id, member.name) }
        .sumOf { it.estimatedDurationMinutes.coerceAtLeast(5) }
      member.id to mins
    }
  }

  fun effectiveRotationPool(chore: HouseholdChore, members: List<FamilyMember>): List<FamilyMember> {
    if (members.isEmpty()) return emptyList()
    val byId = members.associateBy { it.id }
    val explicit = chore.rotationMemberIds.mapNotNull { byId[it] }
    return explicit.ifEmpty { members }
  }

  /**
   * Resolves the next assignee in a smart rotation pool without duplicating work on the same person
   * whenever >= 2 family members are in the pool.
   */
  fun resolveNextRotationMember(
    chore: HouseholdChore,
    members: List<FamilyMember>
  ): NextRotationAssignment {
    val pool = effectiveRotationPool(chore, members)
    if (pool.isEmpty()) {
      return NextRotationAssignment(
        memberId = chore.assignedMemberId,
        memberName = chore.assignedMemberName,
        nextRotationIndex = 0,
        effectivePoolIds = emptyList()
      )
    }

    val poolIds = pool.map { it.id }
    val currentIdx = pool.indexOfFirst { it.id == chore.assignedMemberId }
      .takeIf { it >= 0 }
      ?: (chore.rotationIndex.coerceAtLeast(0) % pool.size)
    val nextIdx = (currentIdx + 1) % pool.size
    val nextMember = pool[nextIdx]

    return NextRotationAssignment(
      memberId = nextMember.id,
      memberName = nextMember.name,
      nextRotationIndex = nextIdx,
      effectivePoolIds = poolIds
    )
  }

  /**
   * Peeks who is "Up Next" in a smart rotation chore without mutating state.
   */
  fun peekUpNextMember(chore: HouseholdChore, members: List<FamilyMember>): FamilyMember? {
    if (chore.assignmentMode != ChoreAssignmentMode.SMART_ROTATION) return null
    val pool = effectiveRotationPool(chore, members)
    if (pool.size <= 1) return pool.firstOrNull()
    val currentIdx = pool.indexOfFirst { it.id == chore.assignedMemberId }
      .takeIf { it >= 0 }
      ?: (chore.rotationIndex.coerceAtLeast(0) % pool.size)
    return pool[(currentIdx + 1) % pool.size]
  }

  /**
   * Transitions a chore when a household member marks it done.
   * - Preserves checklist progress snapshot for reversible Undo Checkoff.
   * - If `requiresApproval` is enabled and the actor is NOT a parent/creator, moves chore to
   *   `AWAITING_APPROVAL` (preserving `beforePhotoUri` and `afterPhotoUri` for parent inspection).
   * - Otherwise awards points via `ChoreActivityLog` entries (crediting all assignees on multi-member
   *   chores), and for recurring chores advances the due date (and rotates assignee if in `SMART_ROTATION`).
   */
  fun completeChoreTransition(
    chore: HouseholdChore,
    actorMember: FamilyMember?,
    isActorParentOrCreator: Boolean,
    members: List<FamilyMember>,
    nowMillis: Long = System.currentTimeMillis(),
    todayDate: String = todayIsoDate()
  ): ChoreCompletionResult {
    val actorId = actorMember?.id ?: chore.assignedMemberId ?: "mem_unknown"
    val actorName = actorMember?.name?.ifBlank { "Family Member" }
      ?: chore.assignedMemberName.ifBlank { "Family Member" }
    val completedChecklist = chore.checklist.map { it.copy(isCompleted = true) }
    val preservedChecklist = if (chore.checklist.any { it.isCompleted }) chore.checklist else completedChecklist
    val checklistSnapshotJson = if (chore.checklist.isNotEmpty()) {
      JsonHelper.choreChecklistToJson(preservedChecklist)
    } else {
      ""
    }

    if (chore.requiresApproval && !isActorParentOrCreator) {
      val awaiting = chore.copy(
        status = ChoreStatus.AWAITING_APPROVAL,
        completedByMemberId = actorId,
        completedByMemberName = actorName,
        completedAtMillis = nowMillis,
        approvalNote = "",
        checklist = completedChecklist,
        lastAwardedLogIds = emptyList(),
        lastCompletionDueDate = chore.dueDateString,
        lastCompletionAssignedMemberId = chore.assignedMemberId.orEmpty(),
        lastCompletionAssignedMemberName = chore.assignedMemberName,
        lastCompletionRotationIndex = chore.rotationIndex,
        lastCompletionChecklistJson = checklistSnapshotJson
      )
      return ChoreCompletionResult(
        updatedChore = awaiting,
        activityLog = null,
        rotatedToNextMember = false,
        message = "Submitted '${chore.title}' for parent approval.",
        activityLogs = emptyList()
      )
    }

    return finalizeChoreCompletionAndAward(
      chore = chore.copy(
        checklist = completedChecklist,
        lastCompletionChecklistJson = checklistSnapshotJson
      ),
      earnerId = actorId,
      earnerName = actorName,
      approverName = if (chore.requiresApproval) actorName else "",
      entryType = if (chore.requiresApproval) ChoreLogEntryType.CHORE_APPROVED else ChoreLogEntryType.CHORE_COMPLETED,
      members = members,
      nowMillis = nowMillis,
      todayDate = todayDate
    )
  }

  /**
   * Parent approves a chore currently in `AWAITING_APPROVAL`, awarding points to the submitter
   * (or all assignees for multi-member chores) and advancing/rotating recurring chores.
   */
  fun approveChoreTransition(
    chore: HouseholdChore,
    approverName: String,
    members: List<FamilyMember>,
    nowMillis: Long = System.currentTimeMillis(),
    todayDate: String = todayIsoDate()
  ): ChoreCompletionResult {
    val earnerId = chore.completedByMemberId.ifBlank { chore.assignedMemberId ?: "mem_unknown" }
    val earnerName = chore.completedByMemberName.ifBlank {
      chore.assignedMemberName.ifBlank { "Family Member" }
    }
    return finalizeChoreCompletionAndAward(
      chore = chore,
      earnerId = earnerId,
      earnerName = earnerName,
      approverName = approverName.ifBlank { "Parent" },
      entryType = ChoreLogEntryType.CHORE_APPROVED,
      members = members,
      nowMillis = nowMillis,
      todayDate = todayDate
    )
  }

  /**
   * Parent sends an awaiting chore back to PENDING with optional coaching feedback.
   */
  fun rejectChoreTransition(chore: HouseholdChore, feedbackNote: String): HouseholdChore {
    return chore.copy(
      status = ChoreStatus.PENDING,
      approvalNote = feedbackNote.trim().ifBlank { "Needs a quick second pass" },
      completedAtMillis = 0L
    )
  }

  /**
   * Reopens a completed, awaiting-approval, or recently-rolled-over recurring chore, returning the
   * exact awarded `ChoreActivityLog` IDs to remove so points and streaks revert cleanly while
   * keeping all checked checklist steps intact.
   */
  fun undoChoreCompletionTransition(
    chore: HouseholdChore,
    members: List<FamilyMember> = emptyList()
  ): ChoreUndoResult {
    val restoredChecklist = JsonHelper.jsonToChoreChecklist(chore.lastCompletionChecklistJson)
      .takeIf { it.isNotEmpty() }
      ?: chore.checklist

    if (chore.status == ChoreStatus.AWAITING_APPROVAL) {
      val reopened = chore.copy(
        status = ChoreStatus.PENDING,
        completedByMemberId = "",
        completedByMemberName = "",
        completedAtMillis = 0L,
        approvalNote = "",
        checklist = restoredChecklist,
        lastAwardedLogIds = emptyList(),
        lastCompletionDueDate = "",
        lastCompletionAssignedMemberId = "",
        lastCompletionAssignedMemberName = "",
        lastCompletionRotationIndex = 0,
        lastCompletionChecklistJson = ""
      )
      return ChoreUndoResult(
        updatedChore = reopened,
        removedLogIds = emptyList(),
        message = "Reopened '${chore.title}' and kept checklist steps."
      )
    }

    val isRecurring = chore.recurrence == ChoreRecurrence.DAILY ||
      chore.recurrence == ChoreRecurrence.WEEKDAYS ||
      chore.recurrence == ChoreRecurrence.WEEKLY

    val removedIds = chore.lastAwardedLogIds.filter { it.isNotBlank() }.distinct()
    val restoredDueDate = if (isRecurring && chore.lastCompletionDueDate.isNotBlank()) {
      chore.lastCompletionDueDate
    } else {
      chore.dueDateString
    }

    val byId = members.associateBy { it.id }
    val restoredAssignedId = if (isRecurring && chore.assignmentMode == ChoreAssignmentMode.SMART_ROTATION &&
      chore.lastCompletionAssignedMemberId.isNotBlank()
    ) {
      chore.lastCompletionAssignedMemberId
    } else {
      chore.assignedMemberId
    }
    val restoredAssignedName = if (isRecurring && chore.assignmentMode == ChoreAssignmentMode.SMART_ROTATION &&
      chore.lastCompletionAssignedMemberName.isNotBlank()
    ) {
      byId[restoredAssignedId]?.name ?: chore.lastCompletionAssignedMemberName
    } else {
      chore.assignedMemberName
    }
    val restoredRotationIndex = if (isRecurring && chore.assignmentMode == ChoreAssignmentMode.SMART_ROTATION) {
      chore.lastCompletionRotationIndex
    } else {
      chore.rotationIndex
    }

    val reopened = chore.copy(
      status = ChoreStatus.PENDING,
      dueDateString = restoredDueDate,
      assignedMemberId = restoredAssignedId,
      assignedMemberName = restoredAssignedName,
      rotationIndex = restoredRotationIndex,
      completedByMemberId = "",
      completedByMemberName = "",
      completedAtMillis = 0L,
      approvalNote = "",
      checklist = restoredChecklist,
      lastAwardedLogIds = emptyList(),
      lastCompletionDueDate = "",
      lastCompletionAssignedMemberId = "",
      lastCompletionAssignedMemberName = "",
      lastCompletionRotationIndex = 0,
      lastCompletionChecklistJson = ""
    )

    val pointsNotice = if (removedIds.isNotEmpty()) {
      " & reverted points"
    } else {
      ""
    }
    return ChoreUndoResult(
      updatedChore = reopened,
      removedLogIds = removedIds,
      message = "Reopened '${chore.title}'$pointsNotice (checklist kept)."
    )
  }

  private fun resolveCreditRecipients(
    chore: HouseholdChore,
    earnerId: String,
    earnerName: String,
    members: List<FamilyMember>
  ): List<Pair<String, String>> {
    if (chore.assignmentMode == ChoreAssignmentMode.ASSIGNED_MEMBER) {
      val assigneeIds = effectiveAssigneeIds(chore)
      if (assigneeIds.size >= 2) {
        val byId = members.associateBy { it.id }
        return assigneeIds.mapIndexed { idx, id ->
          val resolvedName = byId[id]?.name?.takeIf { it.isNotBlank() }
            ?: chore.assignedMemberNames.getOrNull(idx)?.takeIf { it.isNotBlank() }
            ?: "Family Member"
          id to resolvedName
        }
      }
    }
    return listOf(earnerId to earnerName)
  }

  private fun finalizeChoreCompletionAndAward(
    chore: HouseholdChore,
    earnerId: String,
    earnerName: String,
    approverName: String,
    entryType: ChoreLogEntryType,
    members: List<FamilyMember>,
    nowMillis: Long,
    todayDate: String
  ): ChoreCompletionResult {
    val pointsAwarded = chore.points.coerceAtLeast(1)
    val recipients = resolveCreditRecipients(chore, earnerId, earnerName, members)
    val logs = recipients.mapIndexed { index, (recipientId, recipientName) ->
      ChoreActivityLog(
        id = "clog_${UUID.randomUUID()}",
        choreId = chore.id,
        rewardId = "",
        memberId = recipientId,
        memberName = recipientName,
        entryType = entryType,
        title = chore.title,
        pointsDelta = pointsAwarded,
        dateString = todayDate,
        timestampMillis = nowMillis + index,
        approvedByName = approverName
      )
    }
    val awardedLogIds = logs.map { it.id }
    val primaryLog = logs.firstOrNull()
    val creditLabel = when (recipients.size) {
      0 -> earnerName
      1 -> recipients[0].second
      2 -> "${recipients[0].second} & ${recipients[1].second} each"
      else -> "${recipients[0].second}, ${recipients[1].second} +${recipients.size - 2} each"
    }
    val preservedChecklistJson = chore.lastCompletionChecklistJson.ifBlank {
      if (chore.checklist.isNotEmpty()) {
        JsonHelper.choreChecklistToJson(chore.checklist.map { it.copy(isCompleted = true) })
      } else {
        ""
      }
    }

    val isRecurring = chore.recurrence == ChoreRecurrence.DAILY ||
      chore.recurrence == ChoreRecurrence.WEEKDAYS ||
      chore.recurrence == ChoreRecurrence.WEEKLY

    if (!isRecurring) {
      val doneChore = chore.copy(
        status = ChoreStatus.COMPLETED,
        completedByMemberId = earnerId,
        completedByMemberName = earnerName,
        completedAtMillis = nowMillis,
        approvalNote = "",
        checklist = chore.checklist.map { it.copy(isCompleted = true) },
        lastAwardedLogIds = awardedLogIds,
        lastCompletionDueDate = chore.dueDateString,
        lastCompletionAssignedMemberId = chore.assignedMemberId.orEmpty(),
        lastCompletionAssignedMemberName = chore.assignedMemberName,
        lastCompletionRotationIndex = chore.rotationIndex,
        lastCompletionChecklistJson = preservedChecklistJson
      )
      return ChoreCompletionResult(
        updatedChore = doneChore,
        activityLog = primaryLog,
        rotatedToNextMember = false,
        message = "$creditLabel earned +$pointsAwarded pts for '${chore.title}'!",
        activityLogs = logs
      )
    }

    val nextDue = computeNextDueDate(chore.dueDateString, chore.recurrence, todayDate)
    val resetChecklist = chore.checklist.map { it.copy(isCompleted = false) }
    if (chore.assignmentMode == ChoreAssignmentMode.SMART_ROTATION) {
      val nextRotation = resolveNextRotationMember(chore, members)
      val rotatedChore = chore.copy(
        status = ChoreStatus.PENDING,
        dueDateString = nextDue,
        assignedMemberId = nextRotation.memberId,
        assignedMemberName = nextRotation.memberName,
        rotationMemberIds = nextRotation.effectivePoolIds,
        rotationIndex = nextRotation.nextRotationIndex,
        completedByMemberId = earnerId,
        completedByMemberName = earnerName,
        completedAtMillis = nowMillis,
        approvalNote = "",
        checklist = resetChecklist,
        beforePhotoUri = "",
        afterPhotoUri = "",
        lastAwardedLogIds = awardedLogIds,
        lastCompletionDueDate = chore.dueDateString,
        lastCompletionAssignedMemberId = chore.assignedMemberId.orEmpty(),
        lastCompletionAssignedMemberName = chore.assignedMemberName,
        lastCompletionRotationIndex = chore.rotationIndex,
        lastCompletionChecklistJson = preservedChecklistJson
      )
      val nextLabel = nextRotation.memberName.ifBlank { "next member" }
      return ChoreCompletionResult(
        updatedChore = rotatedChore,
        activityLog = primaryLog,
        rotatedToNextMember = true,
        message = "$creditLabel earned +$pointsAwarded pts! Rotated to $nextLabel for $nextDue.",
        activityLogs = logs
      )
    }

    val rescheduledChore = chore.copy(
      status = ChoreStatus.PENDING,
      dueDateString = nextDue,
      assignedMemberId = if (chore.assignmentMode == ChoreAssignmentMode.OPEN_CLAIM) null else chore.assignedMemberId,
      assignedMemberName = if (chore.assignmentMode == ChoreAssignmentMode.OPEN_CLAIM) "" else chore.assignedMemberName,
      completedByMemberId = earnerId,
      completedByMemberName = earnerName,
      completedAtMillis = nowMillis,
      approvalNote = "",
      checklist = resetChecklist,
      beforePhotoUri = "",
      afterPhotoUri = "",
      lastAwardedLogIds = awardedLogIds,
      lastCompletionDueDate = chore.dueDateString,
      lastCompletionAssignedMemberId = chore.assignedMemberId.orEmpty(),
      lastCompletionAssignedMemberName = chore.assignedMemberName,
      lastCompletionRotationIndex = chore.rotationIndex,
      lastCompletionChecklistJson = preservedChecklistJson
    )
    return ChoreCompletionResult(
      updatedChore = rescheduledChore,
      activityLog = primaryLog,
      rotatedToNextMember = false,
      message = "$creditLabel earned +$pointsAwarded pts! Next due $nextDue.",
      activityLogs = logs
    )
  }

  /**
   * Computes points balance, weekly points, consecutive-day streak, and pending load per member.
   */
  fun computeMemberStats(
    members: List<FamilyMember>,
    chores: List<HouseholdChore>,
    logs: List<ChoreActivityLog>,
    todayDate: String = todayIsoDate()
  ): List<MemberChoreStats> {
    val activeChores = chores.filter { !it.isDeleted }
    val weekCutoffDate = addDaysToIsoDate(todayDate, -6)
    return members.map { member ->
      val memberLogs = logs.filter {
        it.memberId == member.id || (it.memberId.isBlank() && it.memberName.equals(member.name, ignoreCase = true))
      }
      val totalEarned = memberLogs.filter { it.pointsDelta > 0 }.sumOf { it.pointsDelta }
      val totalSpent = memberLogs.filter { it.pointsDelta < 0 }.sumOf { -it.pointsDelta }
      val available = (totalEarned - totalSpent).coerceAtLeast(0)
      val weeklyPoints = memberLogs
        .filter { it.pointsDelta > 0 && it.dateString >= weekCutoffDate }
        .sumOf { it.pointsDelta }
      val completedLogs = memberLogs.filter {
        it.entryType == ChoreLogEntryType.CHORE_COMPLETED || it.entryType == ChoreLogEntryType.CHORE_APPROVED
      }
      val streak = computeConsecutiveDayStreak(completedLogs.map { it.dateString }.toSet(), todayDate)
      val pendingAssigned = activeChores.count {
        it.status == ChoreStatus.PENDING &&
          isMemberAssignedToChore(it, member.id, member.name) &&
          it.dueDateString <= todayDate
      }
      val awaitingApproval = activeChores.count {
        it.status == ChoreStatus.AWAITING_APPROVAL &&
          (it.completedByMemberId == member.id || isMemberAssignedToChore(it, member.id, member.name))
      }

      MemberChoreStats(
        member = member,
        availablePoints = available,
        weeklyPoints = weeklyPoints,
        totalEarnedPoints = totalEarned,
        currentStreakDays = streak,
        completedCount = completedLogs.size,
        pendingAssignedCount = pendingAssigned,
        awaitingApprovalCount = awaitingApproval
      )
    }.sortedWith(
      compareByDescending<MemberChoreStats> { it.weeklyPoints }
        .thenByDescending { it.availablePoints }
        .thenByDescending { it.currentStreakDays }
        .thenBy { it.member.name }
    )
  }

  /**
   * Calculates consecutive days with >= 1 completed/approved chore ending today or yesterday
   * (so a streak stays alive during the day before today's first chore is checked off).
   */
  fun computeConsecutiveDayStreak(completedDates: Set<String>, todayDate: String = todayIsoDate()): Int {
    if (completedDates.isEmpty()) return 0
    val yesterday = addDaysToIsoDate(todayDate, -1)
    var cursor = when {
      todayDate in completedDates -> todayDate
      yesterday in completedDates -> yesterday
      else -> return 0
    }
    var streak = 0
    while (cursor in completedDates) {
      streak++
      cursor = addDaysToIsoDate(cursor, -1)
    }
    return streak
  }

  fun canRedeemReward(stats: MemberChoreStats?, reward: ChoreReward): Boolean {
    return stats != null && reward.isAvailable && reward.pointCost > 0 && stats.availablePoints >= reward.pointCost
  }

  fun isChoreOverdue(
    chore: HouseholdChore,
    todayDate: String = todayIsoDate(),
    nowTime24h: String = currentTime24h()
  ): Boolean {
    if (chore.isDeleted || chore.status != ChoreStatus.PENDING) return false
    if (chore.dueDateString < todayDate) return true
    if (chore.dueDateString == todayDate && chore.dueTime.isNotBlank() && chore.dueTime < nowTime24h) {
      return true
    }
    return false
  }

  /**
   * Shifts HH:mm time by a signed minute offset while clamping within the same day (06:00..23:30).
   */
  fun shiftTime24h(time24h: String, deltaMinutes: Int): String {
    val parts = time24h.split(":")
    val hour = parts.getOrNull(0)?.trim()?.toIntOrNull()?.coerceIn(0, 23) ?: 18
    val min = parts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceIn(0, 59) ?: 30
    val total = (hour * 60 + min + deltaMinutes).coerceIn(6 * 60, 23 * 60 + 30)
    return String.format(Locale.US, "%02d:%02d", total / 60, total % 60)
  }

  /**
   * Deterministically generates Meal-Linked Kitchen Chores for upcoming planned dinners (today..+6 days)
   * without duplicating existing meal chores:
   * 1. Set the Table (15 min before serving)
   * 2. Wash Dishes / Load Dishwasher (45 min after serving)
   * 3. Wipe Counters & Pack Leftovers (60 min after serving)
   *
   * Assigns fairly round-robin across household members (excluding the meal's assigned cook when possible
   * so the person who cooked doesn't also get stuck with all cleanup!).
   */
  fun generateMealLinkedChores(
    plannedMeals: List<PlannedMeal>,
    recipesMap: Map<String, Recipe>,
    members: List<FamilyMember>,
    existingChores: List<HouseholdChore>,
    todayDate: String = todayIsoDate()
  ): List<HouseholdChore> {
    val horizonEnd = addDaysToIsoDate(todayDate, 6)
    val existingIds = existingChores.map { it.id }.toSet()
    val poolIds = members.map { it.id }

    val targetMeals = plannedMeals
      .filter { it.dateString in todayDate..horizonEnd }
      .filter { it.mealType == MealType.DINNER || it.mealType == MealType.LUNCH }
      .sortedWith(compareBy<PlannedMeal> { it.dateString }.thenBy { it.servingTime })

    val created = mutableListOf<HouseholdChore>()
    var rrCursor = existingChores.size

    for (meal in targetMeals) {
      if (meal.mealType == MealType.LUNCH &&
        targetMeals.any { it.dateString == meal.dateString && it.mealType == MealType.DINNER }
      ) {
        continue
      }

      val recipeTitle = meal.recipeId?.let { recipesMap[it]?.title }
      val mealTitle = meal.customTitle.ifBlank { recipeTitle ?: meal.mealType.displayName }

      val helpers = if (members.size > 1 && !meal.assignedMemberId.isNullOrBlank()) {
        members.filter { it.id != meal.assignedMemberId }.ifEmpty { members }
      } else {
        members
      }

      data class MealDutySpec(
        val id: String,
        val title: String,
        val zone: ChoreZone,
        val dueTime: String,
        val points: Int,
        val durationMin: Int,
        val supplyIds: List<String>,
        val checklist: List<ChoreChecklistItem>
      )

      val duties = listOf(
        MealDutySpec(
          id = "mealchore_${meal.id}_table",
          title = "Set Table for $mealTitle",
          zone = ChoreZone.DINING,
          dueTime = shiftTime24h(meal.servingTime, -15),
          points = 10,
          durationMin = 10,
          supplyIds = listOf("supply_microfiber_cloths"),
          checklist = listOf(
            ChoreChecklistItem("step_${meal.id}_t1", "Wipe dining table surface", false, false, 3),
            ChoreChecklistItem("step_${meal.id}_t2", "Set plates, utensils, and napkins", false, false, 4),
            ChoreChecklistItem("step_${meal.id}_t3", "Fill water pitcher & glasses", false, false, 3)
          )
        ),
        MealDutySpec(
          id = "mealchore_${meal.id}_dishes",
          title = "Dishes & Dishwasher ($mealTitle)",
          zone = ChoreZone.KITCHEN,
          dueTime = shiftTime24h(meal.servingTime, 45),
          points = 20,
          durationMin = 20,
          supplyIds = listOf("supply_dishwasher_pods", "supply_stainless_polish"),
          checklist = listOf(
            ChoreChecklistItem("step_${meal.id}_d1", "Scrape & load plates and bowls into dishwasher", false, false, 8),
            ChoreChecklistItem("step_${meal.id}_d2", "Hand-wash pots, pans, and chef knives", false, false, 8),
            ChoreChecklistItem("step_${meal.id}_d3", "Add dishwasher pod & start Eco wash cycle", false, true, 4)
          )
        ),
        MealDutySpec(
          id = "mealchore_${meal.id}_wipe",
          title = "Wipe Counters & Pack Leftovers",
          zone = ChoreZone.KITCHEN,
          dueTime = shiftTime24h(meal.servingTime, 60),
          points = 15,
          durationMin = 15,
          supplyIds = listOf("supply_citrus_spray", "supply_microfiber_cloths"),
          checklist = listOf(
            ChoreChecklistItem("step_${meal.id}_w1", "Pack cooled leftovers into labeled glass containers", false, false, 6),
            ChoreChecklistItem("step_${meal.id}_w2", "Spray & wipe stove top and prep counters", false, true, 5),
            ChoreChecklistItem("step_${meal.id}_w3", "Empty sink strainer & hang fresh dish towel", false, false, 4)
          )
        )
      )

      for (spec in duties) {
        if (spec.id in existingIds) continue
        val assignee = helpers.takeIf { it.isNotEmpty() }?.let { it[rrCursor % it.size] }
        val rotIdx = if (assignee != null) poolIds.indexOf(assignee.id).coerceAtLeast(0) else 0
        rrCursor++

        created.add(
          HouseholdChore(
            id = spec.id,
            title = spec.title,
            description = "Auto-linked to ${meal.mealType.displayName}: $mealTitle (${meal.dateString} at ${meal.servingTime})",
            zone = spec.zone,
            recurrence = ChoreRecurrence.MEAL_LINKED,
            assignmentMode = ChoreAssignmentMode.SMART_ROTATION,
            assignedMemberId = assignee?.id,
            assignedMemberName = assignee?.name.orEmpty(),
            rotationMemberIds = poolIds,
            rotationIndex = rotIdx,
            points = spec.points,
            dueDateString = meal.dateString,
            dueTime = spec.dueTime,
            reminderEnabled = true,
            requiresApproval = assignee != null && !isParentOrCreatorRole(assignee.role),
            status = ChoreStatus.PENDING,
            linkedMealId = meal.id,
            linkedMealTitle = mealTitle,
            timeBlock = inferTimeBlockFromTime(spec.dueTime),
            estimatedDurationMinutes = spec.durationMin,
            checklist = spec.checklist,
            requiredSupplyIds = spec.supplyIds,
            scheduledDaysOfWeek = listOf(dayOfWeekShortForIsoDate(meal.dateString))
          )
        )
      }
    }

    return created
  }

  val quickTemplates: List<ChoreTemplate> = listOf(
    ChoreTemplate(
      title = "Set the Dinner Table",
      description = "Plates, napkins, silverware, and water glasses before dinner.",
      zone = ChoreZone.DINING,
      recurrence = ChoreRecurrence.DAILY,
      assignmentMode = ChoreAssignmentMode.SMART_ROTATION,
      points = 10,
      dueTime = "18:15",
      requiresApproval = false,
      timeBlock = ChoreTimeBlock.EVENING,
      estimatedDurationMinutes = 10,
      requiredSupplyIds = listOf("supply_microfiber_cloths"),
      checklist = listOf(
        ChoreChecklistItem("tpl_table_1", "Clear & wipe dining table surface", false, false, 3),
        ChoreChecklistItem("tpl_table_2", "Place plates, silverware, and folded napkins", false, false, 4),
        ChoreChecklistItem("tpl_table_3", "Pour chilled water pitcher & glasses", false, false, 3)
      )
    ),
    ChoreTemplate(
      title = "Load & Run Dishwasher",
      description = "Rinse plates, load racks neatly, and start evening wash cycle.",
      zone = ChoreZone.KITCHEN,
      recurrence = ChoreRecurrence.DAILY,
      assignmentMode = ChoreAssignmentMode.SMART_ROTATION,
      points = 20,
      dueTime = "20:00",
      requiresApproval = false,
      timeBlock = ChoreTimeBlock.EVENING,
      estimatedDurationMinutes = 15,
      requiredSupplyIds = listOf("supply_dishwasher_pods", "supply_stainless_polish"),
      checklist = listOf(
        ChoreChecklistItem("tpl_dish_1", "Scrape dishes and load bottom & top racks", false, false, 6),
        ChoreChecklistItem("tpl_dish_2", "Check spinning spray arms are unobstructed", false, false, 3),
        ChoreChecklistItem("tpl_dish_3", "Load 1 dishwasher pod & start Auto/Eco cycle", false, true, 3),
        ChoreChecklistItem("tpl_dish_4", "Wipe sink basin and stainless faucet", false, false, 3)
      ),
      attachments = listOf(
        ChoreAttachmentFile(
          id = "att_tpl_bosch_manual",
          title = "Bosch 800 Series Dishwasher Care & Rack SOP",
          category = ChoreFileCategory.INSTRUCTION_MANUAL,
          applianceModel = "Bosch SHP78CM5N",
          warrantyExpiryDate = "2028-04-15",
          sopNotes = "Place plastics on top rack only. Clean bottom mesh filter every Sunday."
        )
      )
    ),
    ChoreTemplate(
      title = "Take Out Trash & Recycling",
      description = "Empty kitchen trash and sort recycling bins to the curb.",
      zone = ChoreZone.OUTDOOR,
      recurrence = ChoreRecurrence.WEEKLY,
      assignmentMode = ChoreAssignmentMode.SMART_ROTATION,
      points = 25,
      dueTime = "19:00",
      requiresApproval = false,
      timeBlock = ChoreTimeBlock.EVENING,
      estimatedDurationMinutes = 15,
      requiredSupplyIds = listOf("supply_trash_bags", "supply_citrus_spray"),
      checklist = listOf(
        ChoreChecklistItem("tpl_trash_1", "Tie up kitchen & bathroom trash liners", false, false, 5),
        ChoreChecklistItem("tpl_trash_2", "Flatten cardboard boxes & sort recycling", false, false, 5),
        ChoreChecklistItem("tpl_trash_3", "Insert fresh drawstring liner & wipe bin lid", false, false, 5)
      ),
      scheduledDaysOfWeek = listOf("Tue", "Fri")
    ),
    ChoreTemplate(
      title = "Tidy Living Room & Pillows",
      description = "Put away blankets, toys, remotes, and reset coffee table.",
      zone = ChoreZone.LIVING_ROOM,
      recurrence = ChoreRecurrence.DAILY,
      assignmentMode = ChoreAssignmentMode.SMART_ROTATION,
      points = 15,
      dueTime = "20:30",
      requiresApproval = true,
      timeBlock = ChoreTimeBlock.EVENING,
      estimatedDurationMinutes = 10,
      requiredSupplyIds = listOf("supply_microfiber_cloths"),
      requirePhotoProof = true,
      checklist = listOf(
        ChoreChecklistItem("tpl_liv_1", "Fold throw blankets & fluff sofa cushions", false, false, 4),
        ChoreChecklistItem("tpl_liv_2", "Return books, controllers, and remotes to tray", false, false, 3),
        ChoreChecklistItem("tpl_liv_3", "Quick microfiber dust of coffee table", false, true, 3)
      )
    ),
    ChoreTemplate(
      title = "Fold & Put Away Laundry",
      description = "Fold clean basket and deliver stacks to each bedroom.",
      zone = ChoreZone.LAUNDRY,
      recurrence = ChoreRecurrence.WEEKLY,
      assignmentMode = ChoreAssignmentMode.OPEN_CLAIM,
      points = 30,
      dueTime = "16:30",
      requiresApproval = true,
      timeBlock = ChoreTimeBlock.AFTERNOON,
      estimatedDurationMinutes = 25,
      requiredSupplyIds = listOf("supply_laundry_detergent"),
      checklist = listOf(
        ChoreChecklistItem("tpl_laun_1", "Clean dryer lint trap before unloading", false, false, 3),
        ChoreChecklistItem("tpl_laun_2", "Sort & fold garments by family member", false, false, 14),
        ChoreChecklistItem("tpl_laun_3", "Deliver folded stacks to bedroom closets", false, true, 8)
      ),
      scheduledDaysOfWeek = listOf("Wed", "Sat")
    ),
    ChoreTemplate(
      title = "Feed Pets & Fresh Water",
      description = "Evening kibble scoop and refill fresh water bowl.",
      zone = ChoreZone.PETS,
      recurrence = ChoreRecurrence.DAILY,
      assignmentMode = ChoreAssignmentMode.SMART_ROTATION,
      points = 10,
      dueTime = "17:30",
      requiresApproval = false,
      timeBlock = ChoreTimeBlock.EVENING,
      estimatedDurationMinutes = 10,
      checklist = listOf(
        ChoreChecklistItem("tpl_pet_1", "Rinse water bowl & refill with filtered water", false, false, 4),
        ChoreChecklistItem("tpl_pet_2", "Measure level scoop of kibble", false, false, 3),
        ChoreChecklistItem("tpl_pet_3", "Wipe feeding mat clean", false, false, 3)
      )
    ),
    ChoreTemplate(
      title = "Wipe Bathroom Sink & Mirror",
      description = "Quick wipe of faucet, counter, and fresh hand towel.",
      zone = ChoreZone.BATHROOM,
      recurrence = ChoreRecurrence.WEEKLY,
      assignmentMode = ChoreAssignmentMode.SMART_ROTATION,
      points = 20,
      dueTime = "10:30",
      requiresApproval = true,
      timeBlock = ChoreTimeBlock.MORNING,
      estimatedDurationMinutes = 15,
      requiredSupplyIds = listOf("supply_glass_cleaner", "supply_microfiber_cloths", "supply_citrus_spray"),
      requirePhotoProof = true,
      checklist = listOf(
        ChoreChecklistItem("tpl_bath_1", "Spray & polish mirror streak-free", false, false, 5),
        ChoreChecklistItem("tpl_bath_2", "Scrub sink bowl, faucet, and vanity counter", false, true, 6),
        ChoreChecklistItem("tpl_bath_3", "Hang fresh hand towel & empty small bin", false, false, 4)
      ),
      scheduledDaysOfWeek = listOf("Sat")
    ),
    ChoreTemplate(
      title = "Make Bed & Clear Desk",
      description = "Morning bedroom reset before school or work.",
      zone = ChoreZone.BEDROOMS,
      recurrence = ChoreRecurrence.WEEKDAYS,
      assignmentMode = ChoreAssignmentMode.ASSIGNED_MEMBER,
      points = 10,
      dueTime = "08:15",
      requiresApproval = true,
      timeBlock = ChoreTimeBlock.MORNING,
      estimatedDurationMinutes = 10,
      requirePhotoProof = true,
      checklist = listOf(
        ChoreChecklistItem("tpl_bed_1", "Pull up duvet & arrange pillows neatly", false, true, 4),
        ChoreChecklistItem("tpl_bed_2", "Place worn clothes in hamper", false, false, 3),
        ChoreChecklistItem("tpl_bed_3", "Clear study desk of cups & papers", false, false, 3)
      ),
      scheduledDaysOfWeek = listOf("Mon", "Tue", "Wed", "Thu", "Fri")
    )
  )

  fun starterSupplies(): List<ChoreSupplyItem> = listOf(
    ChoreSupplyItem(
      id = "supply_dishwasher_pods",
      name = "Enzyme Dishwasher Pods",
      category = ChoreSupplyCategory.DISH_KITCHEN,
      storageLocation = "Under Kitchen Sink",
      stockLevel = StockLevel.LOW,
      quantity = 6.0,
      unit = "pods",
      minQuantity = 10.0,
      estimatedCostCents = 1199,
      notes = "1 pod per evening cycle; restock tub when under 10 pods.",
      updatedByMemberName = "Household Member"
    ),
    ChoreSupplyItem(
      id = "supply_citrus_spray",
      name = "Botanical Citrus Multi-Surface Spray",
      category = ChoreSupplyCategory.SURFACE_CLEANERS,
      storageLocation = "Under Kitchen Sink",
      stockLevel = StockLevel.FULL,
      quantity = 2.0,
      unit = "bottles",
      minQuantity = 1.0,
      estimatedCostCents = 549,
      notes = "Safe for granite, quartz, and sealed wood dining tables.",
      updatedByMemberName = "Household Member"
    ),
    ChoreSupplyItem(
      id = "supply_microfiber_cloths",
      name = "Color-Coded Microfiber Cloths",
      category = ChoreSupplyCategory.FLOOR_TOOLS,
      storageLocation = "Utility Pantry Shelf 2",
      stockLevel = StockLevel.FULL,
      quantity = 12.0,
      unit = "cloths",
      minQuantity = 4.0,
      estimatedCostCents = 899,
      notes = "Green = Kitchen, Blue = Glass & Mirrors, Yellow = Bath.",
      updatedByMemberName = "Household Member"
    ),
    ChoreSupplyItem(
      id = "supply_glass_cleaner",
      name = "Ammonia-Free Glass & Mirror Mist",
      category = ChoreSupplyCategory.BATH_SANITIZING,
      storageLocation = "Hallway Linen Closet",
      stockLevel = StockLevel.LOW,
      quantity = 0.5,
      unit = "bottles",
      minQuantity = 1.0,
      estimatedCostCents = 479,
      notes = "Running low in upstairs bathroom caddy.",
      updatedByMemberName = "Household Member"
    ),
    ChoreSupplyItem(
      id = "supply_laundry_detergent",
      name = "Free & Clear HE Laundry Detergent",
      category = ChoreSupplyCategory.LAUNDRY_CARE,
      storageLocation = "Laundry Cabinet",
      stockLevel = StockLevel.HALF,
      quantity = 1.0,
      unit = "jug",
      minQuantity = 1.0,
      estimatedCostCents = 1499,
      notes = "Use line 2 for normal loads; cold wash gentle cycle.",
      updatedByMemberName = "Household Member"
    ),
    ChoreSupplyItem(
      id = "supply_trash_bags",
      name = "13-Gallon Drawstring Kitchen Liners",
      category = ChoreSupplyCategory.TRASH_BAGS_PAPER,
      storageLocation = "Under Kitchen Sink",
      stockLevel = StockLevel.FULL,
      quantity = 35.0,
      unit = "bags",
      minQuantity = 10.0,
      estimatedCostCents = 1049,
      notes = "Tear-resistant tall kitchen bags.",
      updatedByMemberName = "Household Member"
    ),
    ChoreSupplyItem(
      id = "supply_stainless_polish",
      name = "Stainless Steel & Appliance Polish",
      category = ChoreSupplyCategory.APPLIANCE_CARE,
      storageLocation = "Under Kitchen Sink",
      stockLevel = StockLevel.HALF,
      quantity = 1.0,
      unit = "can",
      minQuantity = 1.0,
      estimatedCostCents = 699,
      notes = "Buff in direction of metal grain on fridge & dishwasher door.",
      updatedByMemberName = "Household Member"
    )
  )

  fun starterChores(members: List<FamilyMember>, todayDate: String = todayIsoDate()): List<HouseholdChore> {
    val poolIds = members.map { it.id }
    fun memberAt(idx: Int): FamilyMember? = members.takeIf { it.isNotEmpty() }?.let { it[idx % it.size] }
    val m0 = memberAt(0)
    val m1 = memberAt(1)
    val m2 = memberAt(2)
    val m3 = memberAt(3)

    return listOf(
      HouseholdChore(
        id = "chore_starter_dishes",
        title = "Load Dishwasher & Wipe Sink",
        description = "Clear kitchen sink, load racks neatly, and run the evening dishwasher cycle.",
        zone = ChoreZone.KITCHEN,
        recurrence = ChoreRecurrence.DAILY,
        assignmentMode = ChoreAssignmentMode.SMART_ROTATION,
        assignedMemberId = m0?.id,
        assignedMemberName = m0?.name.orEmpty(),
        rotationMemberIds = poolIds,
        rotationIndex = 0,
        points = 20,
        dueDateString = todayDate,
        dueTime = "20:00",
        reminderEnabled = true,
        requiresApproval = false,
        timeBlock = ChoreTimeBlock.EVENING,
        estimatedDurationMinutes = 15,
        requiredSupplyIds = listOf("supply_dishwasher_pods", "supply_stainless_polish"),
        scheduledDaysOfWeek = ALL_WEEKDAYS,
        checklist = listOf(
          ChoreChecklistItem("chk_dishes_1", "Scrape food scraps & load bottom plate rack", true, false, 5),
          ChoreChecklistItem("chk_dishes_2", "Load glasses & bowls on top rack", false, false, 4),
          ChoreChecklistItem("chk_dishes_3", "Insert 1 enzyme pod & start Eco cycle", false, true, 3),
          ChoreChecklistItem("chk_dishes_4", "Wipe stainless sink basin & faucet dry", false, false, 3)
        ),
        attachments = listOf(
          ChoreAttachmentFile(
            id = "doc_bosch_dishwasher_manual",
            title = "Bosch 800 Dishwasher Loading & Filter Manual",
            category = ChoreFileCategory.INSTRUCTION_MANUAL,
            fileUri = "https://www.bosch-home.com/us/owner-support/ manuals/SHP78CM5N.pdf",
            mimeType = "application/pdf",
            applianceModel = "Bosch 800 Series SHP78CM5N",
            warrantyExpiryDate = "2028-05-15",
            sopNotes = "1. Never block upper spray arm with tall cutting boards.\n2. Rinse coarsemesh filter under warm tap every Sunday.\n3. Use Rinse Aid setting 3 for spot-free glassware."
          ),
          ChoreAttachmentFile(
            id = "doc_bosch_warranty",
            title = "Kitchen Appliance 3-Year Protection Plan",
            category = ChoreFileCategory.WARRANTY_PDF,
            fileUri = "familyos://docs/warranty_bosch_800.pdf",
            mimeType = "application/pdf",
            applianceModel = "Bosch SHP78CM5N • Serial #FD03110482",
            warrantyExpiryDate = "2028-05-15",
            sopNotes = "Covered parts & labor through May 2028. Service hotline: 1-800-944-2904."
          )
        )
      ),
      HouseholdChore(
        id = "chore_starter_table",
        title = "Set Dinner Table & Water Pitcher",
        description = "Set places for everyone 15 minutes before dinner.",
        zone = ChoreZone.DINING,
        recurrence = ChoreRecurrence.DAILY,
        assignmentMode = ChoreAssignmentMode.SMART_ROTATION,
        assignedMemberId = m1?.id,
        assignedMemberName = m1?.name.orEmpty(),
        rotationMemberIds = poolIds,
        rotationIndex = if (members.size > 1) 1 else 0,
        points = 10,
        dueDateString = todayDate,
        dueTime = "18:15",
        reminderEnabled = true,
        requiresApproval = m1 != null && !isParentOrCreatorRole(m1.role),
        timeBlock = ChoreTimeBlock.EVENING,
        estimatedDurationMinutes = 10,
        requiredSupplyIds = listOf("supply_citrus_spray", "supply_microfiber_cloths"),
        scheduledDaysOfWeek = ALL_WEEKDAYS,
        checklist = listOf(
          ChoreChecklistItem("chk_table_1", "Mist dining table with citrus spray & wipe dry", true, false, 3),
          ChoreChecklistItem("chk_table_2", "Set placemats, forks, knives, and cloth napkins", false, false, 4),
          ChoreChecklistItem("chk_table_3", "Bring chilled water pitcher & glasses to center", false, false, 3)
        ),
        attachments = listOf(
          ChoreAttachmentFile(
            id = "doc_table_sop",
            title = "Family Dinner Table Setup SOP Guide",
            category = ChoreFileCategory.SOP_GUIDE,
            applianceModel = "Walnut Dining Table",
            sopNotes = "Use coasters under chilled pitchers to protect the walnut oil finish. Forks on left, knife blade facing plate on right."
          )
        )
      ),
      HouseholdChore(
        id = "chore_starter_living",
        title = "10-Minute Living Room Reset",
        description = "Fold throw blankets, clear cups, and tidy cushions.",
        zone = ChoreZone.LIVING_ROOM,
        recurrence = ChoreRecurrence.DAILY,
        assignmentMode = ChoreAssignmentMode.SMART_ROTATION,
        assignedMemberId = m2?.id,
        assignedMemberName = m2?.name.orEmpty(),
        rotationMemberIds = poolIds,
        rotationIndex = if (members.size > 2) 2 else 0,
        points = 15,
        dueDateString = todayDate,
        dueTime = "20:30",
        reminderEnabled = true,
        requiresApproval = m2 != null && !isParentOrCreatorRole(m2.role),
        timeBlock = ChoreTimeBlock.EVENING,
        estimatedDurationMinutes = 10,
        requiredSupplyIds = listOf("supply_microfiber_cloths"),
        requirePhotoProof = true,
        scheduledDaysOfWeek = ALL_WEEKDAYS,
        checklist = listOf(
          ChoreChecklistItem("chk_liv_1", "Return mugs & snack bowls to kitchen sink", false, false, 3),
          ChoreChecklistItem("chk_liv_2", "Fold knit blankets into woven basket", false, false, 4),
          ChoreChecklistItem("chk_liv_3", "Align sofa pillows & clear coffee table", false, true, 3)
        )
      ),
      HouseholdChore(
        id = "chore_starter_morning_bath",
        title = "Morning Bathroom Mirror & Counter Refresh",
        description = "Quick streak-free mirror wipe and fresh hand towel after morning rush.",
        zone = ChoreZone.BATHROOM,
        recurrence = ChoreRecurrence.WEEKDAYS,
        assignmentMode = ChoreAssignmentMode.SMART_ROTATION,
        assignedMemberId = m0?.id,
        assignedMemberName = m0?.name.orEmpty(),
        rotationMemberIds = poolIds,
        rotationIndex = 0,
        points = 15,
        dueDateString = todayDate,
        dueTime = "08:45",
        reminderEnabled = true,
        requiresApproval = false,
        timeBlock = ChoreTimeBlock.MORNING,
        estimatedDurationMinutes = 10,
        requiredSupplyIds = listOf("supply_glass_cleaner", "supply_microfiber_cloths"),
        scheduledDaysOfWeek = listOf("Mon", "Tue", "Wed", "Thu", "Fri"),
        checklist = listOf(
          ChoreChecklistItem("chk_bath_1", "Mist vanity mirror & buff with blue microfiber cloth", false, false, 4),
          ChoreChecklistItem("chk_bath_2", "Wipe toothpaste splashes around sink faucet", false, false, 3),
          ChoreChecklistItem("chk_bath_3", "Check hand soap pump & straighten towel bar", false, false, 3)
        )
      ),
      HouseholdChore(
        id = "chore_starter_trash",
        title = "Take Out Trash & Recycling",
        description = "Empty kitchen bin and bring recycling outside.",
        zone = ChoreZone.OUTDOOR,
        recurrence = ChoreRecurrence.WEEKLY,
        assignmentMode = ChoreAssignmentMode.OPEN_CLAIM,
        assignedMemberId = null,
        assignedMemberName = "",
        rotationMemberIds = poolIds,
        rotationIndex = 0,
        points = 25,
        dueDateString = addDaysToIsoDate(todayDate, 1),
        dueTime = "19:00",
        reminderEnabled = true,
        requiresApproval = false,
        timeBlock = ChoreTimeBlock.EVENING,
        estimatedDurationMinutes = 15,
        requiredSupplyIds = listOf("supply_trash_bags", "supply_citrus_spray"),
        scheduledDaysOfWeek = listOf("Tue", "Fri"),
        checklist = listOf(
          ChoreChecklistItem("chk_trash_1", "Tie up 13-gal kitchen bag & carry to outdoor bin", false, false, 5),
          ChoreChecklistItem("chk_trash_2", "Empty paper/plastic recycling into blue cart", false, false, 5),
          ChoreChecklistItem("chk_trash_3", "Sanitize bin rim & fit fresh drawstring bag", false, false, 5)
        )
      ),
      HouseholdChore(
        id = "chore_starter_laundry",
        title = "Sort & Fold Family Laundry",
        description = "Fold clean towels and clothes and drop off by bedrooms.",
        zone = ChoreZone.LAUNDRY,
        recurrence = ChoreRecurrence.WEEKLY,
        assignmentMode = ChoreAssignmentMode.SMART_ROTATION,
        assignedMemberId = m3?.id,
        assignedMemberName = m3?.name.orEmpty(),
        rotationMemberIds = poolIds,
        rotationIndex = if (members.size > 3) 3 else 0,
        points = 30,
        dueDateString = addDaysToIsoDate(todayDate, 2),
        dueTime = "16:00",
        reminderEnabled = true,
        requiresApproval = false,
        timeBlock = ChoreTimeBlock.AFTERNOON,
        estimatedDurationMinutes = 25,
        requiredSupplyIds = listOf("supply_laundry_detergent"),
        scheduledDaysOfWeek = listOf("Wed", "Sat"),
        checklist = listOf(
          ChoreChecklistItem("chk_laun_1", "Clear dryer lint screen & check drum pockets", false, false, 4),
          ChoreChecklistItem("chk_laun_2", "Fold bath towels into thirds & stack in linen closet", false, false, 10),
          ChoreChecklistItem("chk_laun_3", "Sort family garments into bedroom baskets", false, true, 11)
        ),
        attachments = listOf(
          ChoreAttachmentFile(
            id = "doc_washer_manual",
            title = "LG WashTower Steam Cycle & Drum Clean Guide",
            category = ChoreFileCategory.INSTRUCTION_MANUAL,
            fileUri = "https://www.lg.com/us/support/manuals/WKEX200HBA.pdf",
            mimeType = "application/pdf",
            applianceModel = "LG WashTower WKEX200HBA",
            warrantyExpiryDate = "2029-01-20",
            sopNotes = "Use HE detergent only (1 tbsp max). Leave washer door ajar 30 mins after cycle to keep gasket dry."
          )
        )
      )
    )
  }

  fun starterRewards(creatorName: String = "Family"): List<ChoreReward> = listOf(
    ChoreReward(
      id = "reward_movie_pick",
      title = "Pick Friday Family Movie",
      description = "Choose the movie and snack flavor for family movie night.",
      pointCost = 60,
      iconKey = "movie",
      isAvailable = true,
      createdByName = creatorName
    ),
    ChoreReward(
      id = "reward_dinner_pick",
      title = "Choose Sunday Dinner Menu",
      description = "Pick any favorite meal from the Cookbook or takeout night.",
      pointCost = 100,
      iconKey = "dinner",
      isAvailable = true,
      createdByName = creatorName
    ),
    ChoreReward(
      id = "reward_chore_pass",
      title = "1-Day Kitchen Duty Pass",
      description = "Swap or skip one evening cleanup chore of your choice.",
      pointCost = 80,
      iconKey = "pass",
      isAvailable = true,
      createdByName = creatorName
    ),
    ChoreReward(
      id = "reward_treat_run",
      title = "Ice Cream or Bakery Treat",
      description = "Redeem for a weekend ice cream or bakery stop.",
      pointCost = 120,
      iconKey = "treat",
      isAvailable = true,
      createdByName = creatorName
    )
  )
}
