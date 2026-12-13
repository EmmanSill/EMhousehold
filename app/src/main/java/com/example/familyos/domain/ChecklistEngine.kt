package com.example.familyos.domain

import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.ChecklistApprovalStatus
import com.example.familyos.model.ChecklistCategory
import com.example.familyos.model.ChecklistItem
import com.example.familyos.model.ChecklistLinkedSpace
import com.example.familyos.model.ChecklistRecurrence
import com.example.familyos.model.ChecklistRunLog
import com.example.familyos.model.ChecklistSection
import com.example.familyos.model.ChecklistSubItem
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.StudyArea
import com.example.familyos.model.UnifiedSpaceChecklistCard
import com.example.familyos.model.UnifiedSpaceChecklistSource
import com.example.familyos.model.UnifiedSpaceChecklistStep
import com.example.familyos.model.WardrobeCapsule
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale
import java.util.UUID

data class ChecklistTransitionResult(
  val checklist: HouseholdChecklist,
  val runLog: ChecklistRunLog? = null,
  val pointsAwarded: Int = 0,
  val newlyCompleted: Boolean = false
)

object ChecklistEngine {

  fun currentCycleKey(
    recurrence: ChecklistRecurrence,
    nowDate: LocalDate = LocalDate.now()
  ): String = when (recurrence) {
    ChecklistRecurrence.ONE_TIME -> "ONCE"
    ChecklistRecurrence.DAILY,
    ChecklistRecurrence.WEEKDAYS -> nowDate.toString()
    ChecklistRecurrence.WEEKLY -> {
      val wf = WeekFields.ISO
      val week = nowDate.get(wf.weekOfWeekBasedYear())
      val weekYear = nowDate.get(wf.weekBasedYear())
      String.format(Locale.US, "%04d-W%02d", weekYear, week)
    }
    ChecklistRecurrence.MONTHLY -> String.format(Locale.US, "%04d-%02d", nowDate.year, nowDate.monthValue)
    ChecklistRecurrence.SEASONAL -> {
      val season = when (nowDate.monthValue) {
        3, 4, 5 -> "SPRING"
        6, 7, 8 -> "SUMMER"
        9, 10, 11 -> "AUTUMN"
        else -> "WINTER"
      }
      "${nowDate.year}-$season"
    }
  }

  fun shouldAutoReset(
    checklist: HouseholdChecklist,
    nowDate: LocalDate = LocalDate.now()
  ): Boolean {
    if (checklist.isTemplate || checklist.archived) return false
    if (checklist.recurrence == ChecklistRecurrence.ONE_TIME) return false
    val targetCycle = currentCycleKey(checklist.recurrence, nowDate)
    if (checklist.lastResetCycleKey.isBlank()) return false
    if (checklist.lastResetCycleKey == targetCycle) return false

    if (checklist.recurrence == ChecklistRecurrence.WEEKDAYS) {
      val dow = nowDate.dayOfWeek.value // 1..7
      if (dow > 5) return false
    }
    if (checklist.recurrence == ChecklistRecurrence.WEEKLY && checklist.resetDaysOfWeek.isNotEmpty()) {
      // Allow reset if we crossed into a new ISO week (so missed days still reset cleanly)
      return true
    }
    return true
  }

  fun resetChecklistForCycle(
    checklist: HouseholdChecklist,
    newCycleKey: String = currentCycleKey(checklist.recurrence),
    actorMemberId: String = "",
    actorName: String = "Auto-Reset",
    reasonNote: String = "Cycle reset",
    nowMillis: Long = System.currentTimeMillis()
  ): ChecklistTransitionResult {
    val archivedRun = if (checklist.hasAnyChecked) {
      ChecklistRunLog(
        checklistId = checklist.id,
        checklistTitle = checklist.title,
        category = checklist.category,
        cycleKey = checklist.lastResetCycleKey.ifBlank { newCycleKey },
        completedItemCount = checklist.completedItemCount,
        totalItemCount = checklist.totalItemCount,
        completionPercent = checklist.completionPercent,
        completedByMemberId = actorMemberId,
        completedByMemberName = actorName,
        pointsAwarded = 0,
        approvalStatus = checklist.approvalStatus,
        approvedByName = checklist.approvedByName,
        notes = reasonNote,
        privateItem = checklist.privateItem,
        ownerUid = checklist.ownerUid,
        timestampMillis = nowMillis
      )
    } else {
      null
    }

    val clearedItems = checklist.items.map { item ->
      item.copy(
        checked = false,
        checkedByMemberId = "",
        checkedByMemberName = "",
        checkedAtMillis = 0L,
        photoProofUri = "",
        subItems = item.subItems.map { it.copy(checked = false) }
      )
    }

    val resetList = checklist.copy(
      items = clearedItems,
      lastResetCycleKey = newCycleKey,
      approvalStatus = ChecklistApprovalStatus.NONE,
      approvedByName = "",
      approvalNote = "",
      updatedAtMillis = nowMillis
    )
    return ChecklistTransitionResult(checklist = resetList, runLog = archivedRun)
  }

  fun toggleItem(
    checklist: HouseholdChecklist,
    itemId: String,
    actorMemberId: String,
    actorName: String,
    nowDate: LocalDate = LocalDate.now(),
    nowMillis: Long = System.currentTimeMillis()
  ): ChecklistTransitionResult {
    val wasComplete = checklist.isAllComplete
    val updatedItems = checklist.items.map { item ->
      if (item.id != itemId) {
        item
      } else {
        val nextChecked = !item.checked
        item.copy(
          checked = nextChecked,
          checkedByMemberId = if (nextChecked) actorMemberId else "",
          checkedByMemberName = if (nextChecked) actorName else "",
          checkedAtMillis = if (nextChecked) nowMillis else 0L,
          subItems = item.subItems.map { it.copy(checked = nextChecked) }
        )
      }
    }
    return finalizeAfterItemMutation(
      original = checklist,
      updatedItems = updatedItems,
      wasComplete = wasComplete,
      actorMemberId = actorMemberId,
      actorName = actorName,
      nowDate = nowDate,
      nowMillis = nowMillis
    )
  }

  fun toggleSubItem(
    checklist: HouseholdChecklist,
    itemId: String,
    subItemId: String,
    actorMemberId: String,
    actorName: String,
    nowDate: LocalDate = LocalDate.now(),
    nowMillis: Long = System.currentTimeMillis()
  ): ChecklistTransitionResult {
    val wasComplete = checklist.isAllComplete
    val updatedItems = checklist.items.map { item ->
      if (item.id != itemId) {
        item
      } else {
        val nextSubs = item.subItems.map { sub ->
          if (sub.id == subItemId) sub.copy(checked = !sub.checked) else sub
        }
        val allSubsDone = nextSubs.isNotEmpty() && nextSubs.all { it.checked }
        item.copy(
          subItems = nextSubs,
          checked = allSubsDone,
          checkedByMemberId = if (allSubsDone) actorMemberId else "",
          checkedByMemberName = if (allSubsDone) actorName else "",
          checkedAtMillis = if (allSubsDone) nowMillis else 0L
        )
      }
    }
    return finalizeAfterItemMutation(
      original = checklist,
      updatedItems = updatedItems,
      wasComplete = wasComplete,
      actorMemberId = actorMemberId,
      actorName = actorName,
      nowDate = nowDate,
      nowMillis = nowMillis
    )
  }

  private fun finalizeAfterItemMutation(
    original: HouseholdChecklist,
    updatedItems: List<ChecklistItem>,
    wasComplete: Boolean,
    actorMemberId: String,
    actorName: String,
    nowDate: LocalDate,
    nowMillis: Long
  ): ChecklistTransitionResult {
    val cycleKey = currentCycleKey(original.recurrence, nowDate)
    val base = original.copy(
      items = updatedItems,
      lastResetCycleKey = original.lastResetCycleKey.ifBlank { cycleKey },
      updatedAtMillis = nowMillis
    )
    val nowComplete = base.isAllComplete
    if (!wasComplete && nowComplete) {
      val todayStr = nowDate.toString()
      if (base.requiresApproval) {
        val pending = base.copy(
          approvalStatus = ChecklistApprovalStatus.AWAITING_APPROVAL,
          approvalNote = ""
        )
        return ChecklistTransitionResult(checklist = pending, newlyCompleted = true)
      } else {
        val alreadyAwardedToday = base.lastCompletedDateString == todayStr
        val nextStreak = if (base.gamificationEnabled) {
          if (alreadyAwardedToday) base.streakCount.coerceAtLeast(1) else base.streakCount + 1
        } else {
          base.streakCount
        }
        val nextBest = maxOf(base.bestStreakCount, nextStreak)
        val pts = if (base.gamificationEnabled && !alreadyAwardedToday) base.pointsReward else 0
        val completed = base.copy(
          streakCount = nextStreak,
          bestStreakCount = nextBest,
          lastCompletedDateString = todayStr,
          approvalStatus = ChecklistApprovalStatus.APPROVED
        )
        val log = ChecklistRunLog(
          checklistId = completed.id,
          checklistTitle = completed.title,
          category = completed.category,
          cycleKey = cycleKey,
          completedItemCount = completed.completedItemCount,
          totalItemCount = completed.totalItemCount,
          completionPercent = 100,
          completedByMemberId = actorMemberId,
          completedByMemberName = actorName,
          pointsAwarded = pts,
          approvalStatus = ChecklistApprovalStatus.APPROVED,
          notes = if (pts > 0) "Completed (+$pts pts)" else "Completed",
          privateItem = completed.privateItem,
          ownerUid = completed.ownerUid,
          timestampMillis = nowMillis
        )
        return ChecklistTransitionResult(
          checklist = completed,
          runLog = log,
          pointsAwarded = pts,
          newlyCompleted = true
        )
      }
    }

    // If user unchecked something on a previously approved/pending list, clear approval status
    val adjusted = if (!nowComplete && base.approvalStatus != ChecklistApprovalStatus.NONE) {
      base.copy(approvalStatus = ChecklistApprovalStatus.NONE)
    } else {
      base
    }
    return ChecklistTransitionResult(checklist = adjusted)
  }

  fun submitForApproval(
    checklist: HouseholdChecklist,
    nowMillis: Long = System.currentTimeMillis()
  ): HouseholdChecklist = checklist.copy(
    approvalStatus = ChecklistApprovalStatus.AWAITING_APPROVAL,
    approvalNote = "",
    updatedAtMillis = nowMillis
  )

  fun approveChecklist(
    checklist: HouseholdChecklist,
    approverName: String,
    approvalNote: String = "Great work!",
    completedByMemberId: String = "",
    completedByMemberName: String = "",
    nowDate: LocalDate = LocalDate.now(),
    nowMillis: Long = System.currentTimeMillis()
  ): ChecklistTransitionResult {
    val todayStr = nowDate.toString()
    val cycleKey = currentCycleKey(checklist.recurrence, nowDate)
    val alreadyAwardedToday = checklist.lastCompletedDateString == todayStr &&
      checklist.approvalStatus == ChecklistApprovalStatus.APPROVED
    val nextStreak = if (checklist.gamificationEnabled) {
      if (alreadyAwardedToday) checklist.streakCount.coerceAtLeast(1) else checklist.streakCount + 1
    } else {
      checklist.streakCount
    }
    val nextBest = maxOf(checklist.bestStreakCount, nextStreak)
    val pts = if (checklist.gamificationEnabled && !alreadyAwardedToday) checklist.pointsReward else 0
    val updated = checklist.copy(
      streakCount = nextStreak,
      bestStreakCount = nextBest,
      lastCompletedDateString = todayStr,
      approvalStatus = ChecklistApprovalStatus.APPROVED,
      approvedByName = approverName,
      approvalNote = approvalNote.trim(),
      updatedAtMillis = nowMillis
    )
    val log = ChecklistRunLog(
      checklistId = updated.id,
      checklistTitle = updated.title,
      category = updated.category,
      cycleKey = cycleKey,
      completedItemCount = updated.completedItemCount,
      totalItemCount = updated.totalItemCount,
      completionPercent = updated.completionPercent,
      completedByMemberId = completedByMemberId.ifBlank { updated.ownerMemberId },
      completedByMemberName = completedByMemberName.ifBlank { updated.ownerMemberName.ifBlank { "Family Member" } },
      pointsAwarded = pts,
      approvalStatus = ChecklistApprovalStatus.APPROVED,
      approvedByName = approverName,
      notes = approvalNote.trim().ifBlank { "Signed off by $approverName" },
      privateItem = updated.privateItem,
      ownerUid = updated.ownerUid,
      timestampMillis = nowMillis
    )
    return ChecklistTransitionResult(checklist = updated, runLog = log, pointsAwarded = pts, newlyCompleted = true)
  }

  fun requestRevision(
    checklist: HouseholdChecklist,
    approverName: String,
    revisionNote: String,
    nowMillis: Long = System.currentTimeMillis()
  ): HouseholdChecklist = checklist.copy(
    approvalStatus = ChecklistApprovalStatus.NEEDS_REVISION,
    approvedByName = approverName,
    approvalNote = revisionNote.trim().ifBlank { "Please double-check the items and resubmit." },
    updatedAtMillis = nowMillis
  )

  fun instantiateFromTemplate(
    template: HouseholdChecklist,
    customTitle: String? = null,
    ownerMemberId: String = "",
    ownerMemberName: String = "",
    ownerUid: String = "",
    privateItem: Boolean = template.privateItem,
    nowDate: LocalDate = LocalDate.now(),
    nowMillis: Long = System.currentTimeMillis()
  ): HouseholdChecklist {
    val sectionIdMap = template.sections.associate { it.id to "sec_${UUID.randomUUID().toString().take(8)}" }
    val newSections = template.sections.map { sec ->
      sec.copy(id = sectionIdMap[sec.id] ?: "sec_default", collapsed = false)
    }.ifEmpty { listOf(ChecklistSection(id = "sec_default", title = "Checklist Items")) }

    val fallbackSectionId = newSections.firstOrNull()?.id ?: "sec_default"
    val newItems = template.items.mapIndexed { idx, item ->
      item.copy(
        id = "chk_item_${UUID.randomUUID().toString().take(8)}",
        sectionId = sectionIdMap[item.sectionId] ?: fallbackSectionId,
        checked = false,
        checkedByMemberId = "",
        checkedByMemberName = "",
        checkedAtMillis = 0L,
        photoProofUri = "",
        subItems = item.subItems.map { sub ->
          sub.copy(id = "sub_${UUID.randomUUID().toString().take(8)}", checked = false)
        },
        sortOrder = idx
      )
    }
    return template.copy(
      id = "chk_${UUID.randomUUID().toString().take(10)}",
      title = customTitle?.trim()?.takeIf { it.isNotBlank() } ?: template.title,
      isTemplate = false,
      archived = false,
      pinned = false,
      privateItem = privateItem,
      ownerMemberId = ownerMemberId,
      ownerMemberName = ownerMemberName,
      ownerUid = ownerUid,
      createdByMemberId = ownerMemberId,
      createdByName = ownerMemberName,
      lastResetCycleKey = currentCycleKey(template.recurrence, nowDate),
      streakCount = 0,
      bestStreakCount = 0,
      lastCompletedDateString = "",
      approvalStatus = ChecklistApprovalStatus.NONE,
      approvedByName = "",
      approvalNote = "",
      sections = newSections,
      items = newItems,
      updatedAtMillis = nowMillis
    )
  }

  fun saveAsTemplate(
    source: HouseholdChecklist,
    templateTitle: String = "${source.title} Template",
    nowMillis: Long = System.currentTimeMillis()
  ): HouseholdChecklist = instantiateFromTemplate(
    template = source,
    customTitle = templateTitle,
    ownerMemberId = source.ownerMemberId,
    ownerMemberName = source.ownerMemberName,
    ownerUid = source.ownerUid,
    privateItem = source.privateItem,
    nowMillis = nowMillis
  ).copy(
    id = "tpl_${UUID.randomUUID().toString().take(10)}",
    isTemplate = true,
    pinned = false
  )

  fun buildUnifiedSpaceFeed(
    chores: List<HouseholdChore>,
    routines: List<BodyCareRoutine>,
    groceries: List<GroceryItem>,
    maintenanceTasks: List<MaintenanceTask>,
    capsules: List<WardrobeCapsule>,
    studyAreas: List<StudyArea>
  ): List<UnifiedSpaceChecklistCard> {
    val cards = mutableListOf<UnifiedSpaceChecklistCard>()

    // 1. Active Chores with SOP Checklists
    chores
      .filter { !it.isDeleted && it.checklist.isNotEmpty() }
      .forEach { chore ->
        val steps = chore.checklist.map { step ->
          UnifiedSpaceChecklistStep(
            id = step.id,
            label = step.title,
            checked = step.isCompleted,
            badge = if (step.requiresPhoto) "Photo" else ""
          )
        }
        cards += UnifiedSpaceChecklistCard(
          id = "space_chore_${chore.id}",
          source = UnifiedSpaceChecklistSource.CHORE_SOP,
          sourceEntityId = chore.id,
          title = chore.title,
          subtitle = "${chore.zone.displayName} • ${chore.points} pts",
          spaceLabel = "Chores",
          doneCount = steps.count { it.checked },
          totalCount = steps.size,
          steps = steps,
          assigneeName = chore.assignedMemberName
        )
      }

    // 2. Body Care Routines with Interactive Steps
    routines
      .filter { it.steps.isNotEmpty() || it.stepItems.isNotEmpty() }
      .forEach { routine ->
        val detailed = routine.resolvedStepItems
        val steps = detailed.mapIndexed { idx, step ->
          UnifiedSpaceChecklistStep(
            id = step.id.ifBlank { idx.toString() },
            label = step.title,
            checked = step.isCompleted,
            subtitle = if (step.waitSeconds > 0) "${step.waitSeconds}s timer" else ""
          )
        }
        cards += UnifiedSpaceChecklistCard(
          id = "space_bodycare_${routine.id}",
          source = UnifiedSpaceChecklistSource.BODY_CARE_ROUTINE,
          sourceEntityId = routine.id,
          title = routine.title,
          subtitle = "${routine.period.displayName} • ${routine.streakDays}d streak",
          spaceLabel = "Body Care",
          doneCount = steps.count { it.checked },
          totalCount = steps.size,
          steps = steps,
          assigneeName = routine.memberName
        )
      }

    // 3. Kitchen Grocery Shopping Checklist (aggregated active list)
    if (groceries.isNotEmpty()) {
      val steps = groceries.map { item ->
        val qtyStr = if (item.quantity % 1.0 == 0.0) item.quantity.toInt().toString() else String.format(Locale.US, "%.1f", item.quantity)
        UnifiedSpaceChecklistStep(
          id = item.id,
          label = "${item.name} ($qtyStr ${item.unit})",
          checked = item.isPurchased,
          subtitle = item.category.displayName,
          badge = item.assignedMemberName
        )
      }
      cards += UnifiedSpaceChecklistCard(
        id = "space_groceries_active",
        source = UnifiedSpaceChecklistSource.GROCERY_SHOPPING,
        sourceEntityId = "groceries",
        title = "Household Shopping Checklist",
        subtitle = "${steps.count { !it.checked }} items left to pick up",
        spaceLabel = "Kitchen",
        doneCount = steps.count { it.checked },
        totalCount = steps.size,
        steps = steps
      )
    }

    // 4. Home Maintenance Checklist (pinned or open tasks)
    val maintItems = maintenanceTasks.filter { it.checklistPinned || it.status != MaintenanceTaskStatus.COMPLETED }
    if (maintItems.isNotEmpty()) {
      val steps = maintItems.map { task ->
        UnifiedSpaceChecklistStep(
          id = task.id,
          label = task.title,
          checked = task.status == MaintenanceTaskStatus.COMPLETED,
          subtitle = task.dueDateString.ifBlank { task.scheduleType.displayName },
          badge = task.assignedMemberName
        )
      }
      cards += UnifiedSpaceChecklistCard(
        id = "space_maintenance_active",
        source = UnifiedSpaceChecklistSource.HOME_MAINTENANCE,
        sourceEntityId = "maintenance",
        title = "Home Maintenance Checklist",
        subtitle = "${steps.count { !it.checked }} scheduled home checks",
        spaceLabel = "Maintenance",
        doneCount = steps.count { it.checked },
        totalCount = steps.size,
        steps = steps
      )
    }

    // 5. Wardrobe Capsules & Trip Packing Lists
    capsules
      .filter { it.extraChecklist.isNotEmpty() || it.itemIds.isNotEmpty() }
      .forEach { capsule ->
        val steps = capsule.extraChecklist.map { entry ->
          UnifiedSpaceChecklistStep(
            id = entry,
            label = entry,
            checked = entry in capsule.completedChecklist
          )
        }
        if (steps.isNotEmpty()) {
          cards += UnifiedSpaceChecklistCard(
            id = "space_capsule_${capsule.id}",
            source = UnifiedSpaceChecklistSource.WARDROBE_CAPSULE,
            sourceEntityId = capsule.id,
            title = capsule.title,
            subtitle = "${capsule.capsuleType.displayName} • ${capsule.startDate.ifBlank { "Active" }}",
            spaceLabel = "Wardrobe",
            doneCount = steps.count { it.checked },
            totalCount = steps.size,
            steps = steps,
            assigneeName = capsule.memberName
          )
        }
      }

    // 6. Library Study Area Readiness Checklists
    studyAreas
      .filter { it.equipmentChecklist.isNotEmpty() }
      .forEach { area ->
        val steps = area.equipmentChecklist.map { eq ->
          UnifiedSpaceChecklistStep(
            id = eq.id,
            label = eq.label,
            checked = eq.isReady
          )
        }
        cards += UnifiedSpaceChecklistCard(
          id = "space_study_${area.id}",
          source = UnifiedSpaceChecklistSource.LIBRARY_STUDY_AREA,
          sourceEntityId = area.id,
          title = "${area.name} Readiness",
          subtitle = area.roomLocation.ifBlank { "Study space equipment check" },
          spaceLabel = "Library",
          doneCount = steps.count { it.checked },
          totalCount = steps.size,
          steps = steps
        )
      }

    return cards.sortedWith(compareBy<UnifiedSpaceChecklistCard> { it.isComplete }.thenByDescending { it.totalCount - it.doneCount })
  }

  fun builtInTemplates(): List<HouseholdChecklist> = listOf(
    HouseholdChecklist(
      id = "tpl_builtin_morning_launch",
      title = "School & Work Morning Launch",
      description = "Smooth, stress-free weekday departure routine with optional parent sign-off and streak points.",
      category = ChecklistCategory.ROUTINE,
      linkedSpace = ChecklistLinkedSpace.CHORES,
      isTemplate = true,
      recurrence = ChecklistRecurrence.WEEKDAYS,
      resetTime = "06:00",
      gamificationEnabled = true,
      pointsReward = 20,
      requiresApproval = true,
      sections = listOf(
        ChecklistSection("sec_m1", "Get Ready"),
        ChecklistSection("sec_m2", "Bags & Door Check")
      ),
      items = listOf(
        ChecklistItem("t_m1", "sec_m1", "Make bed & tidy bedroom floor", dueTime = "07:10", requirePhotoProof = true, sortOrder = 0),
        ChecklistItem("t_m2", "sec_m1", "Brush teeth, wash face & comb hair", dueTime = "07:20", sortOrder = 1),
        ChecklistItem("t_m3", "sec_m1", "Eat breakfast & clear dish to sink", dueTime = "07:35", sortOrder = 2),
        ChecklistItem(
          id = "t_m4",
          sectionId = "sec_m2",
          title = "Pack school/work bag",
          dueTime = "07:45",
          subItems = listOf(
            ChecklistSubItem("sub_m4_1", "Homework folder & charger"),
            ChecklistSubItem("sub_m4_2", "Refilled water bottle & lunchbox"),
            ChecklistSubItem("sub_m4_3", "Weather-appropriate jacket")
          ),
          sortOrder = 3
        ),
        ChecklistItem("t_m5", "sec_m2", "Keys, shoes & lights off before locking up", dueTime = "07:55", sortOrder = 4)
      )
    ),
    HouseholdChecklist(
      id = "tpl_builtin_weekend_trip",
      title = "Weekend Family Trip Packing",
      description = "Everything needed for a 2–3 day road trip or cabin getaway without leaving chargers behind.",
      category = ChecklistCategory.TRAVEL_PACKING,
      linkedSpace = ChecklistLinkedSpace.WARDROBE,
      isTemplate = true,
      recurrence = ChecklistRecurrence.ONE_TIME,
      sections = listOf(
        ChecklistSection("sec_tr1", "Documents & Tech"),
        ChecklistSection("sec_tr2", "Clothing & Toiletries"),
        ChecklistSection("sec_tr3", "Home Lockup Before Leaving")
      ),
      items = listOf(
        ChecklistItem("t_tr1", "sec_tr1", "IDs, driver's license, insurance & booking confirmations", sortOrder = 0),
        ChecklistItem(
          id = "t_tr2",
          sectionId = "sec_tr1",
          title = "Tech & charging pouch",
          subItems = listOf(
            ChecklistSubItem("sub_tr2_1", "Phone cables & USB-C wall brick"),
            ChecklistSubItem("sub_tr2_2", "Power bank charged to 100%"),
            ChecklistSubItem("sub_tr2_3", "Headphones & car mount")
          ),
          sortOrder = 1
        ),
        ChecklistItem("t_tr3", "sec_tr2", "3 days of outfits + sleepwear + extra socks", sortOrder = 2),
        ChecklistItem("t_tr4", "sec_tr2", "Toiletry bag, sunscreen & daily medications", sortOrder = 3),
        ChecklistItem("t_tr5", "sec_tr3", "Take out trash, adjust thermostat & lock back doors", sortOrder = 4)
      )
    ),
    HouseholdChecklist(
      id = "tpl_builtin_international_flight",
      title = "International Flight & Travel Prep",
      description = "Passports, boarding passes, adapters, and carry-on essentials for stress-free airport days.",
      category = ChecklistCategory.TRAVEL_PACKING,
      linkedSpace = ChecklistLinkedSpace.NONE,
      isTemplate = true,
      recurrence = ChecklistRecurrence.ONE_TIME,
      sections = listOf(
        ChecklistSection("sec_if1", "Passports & Compliance"),
        ChecklistSection("sec_if2", "Carry-On Essentials")
      ),
      items = listOf(
        ChecklistItem("t_if1", "sec_if1", "Passports (6+ months validity) & visas/ETAs", sortOrder = 0),
        ChecklistItem("t_if2", "sec_if1", "Airline check-in & offline boarding passes", sortOrder = 1),
        ChecklistItem("t_if3", "sec_if1", "Travel insurance & bank travel notice", sortOrder = 2),
        ChecklistItem("t_if4", "sec_if2", "Universal power adapter & 3-1-1 liquids pouch", sortOrder = 3),
        ChecklistItem("t_if5", "sec_if2", "Medications, eye mask, pen & spare outfit in carry-on", sortOrder = 4)
      )
    ),
    HouseholdChecklist(
      id = "tpl_builtin_moving_day",
      title = "Moving Day Master Checklist",
      description = "Coordinate utilities, fragile boxes, keys, and final walkthrough so nothing is missed.",
      category = ChecklistCategory.HOME_OPS,
      linkedSpace = ChecklistLinkedSpace.NONE,
      isTemplate = true,
      recurrence = ChecklistRecurrence.ONE_TIME,
      sections = listOf(
        ChecklistSection("sec_mv1", "Utilities & Admin"),
        ChecklistSection("sec_mv2", "First-Night Essentials Box"),
        ChecklistSection("sec_mv3", "Final Walkthrough")
      ),
      items = listOf(
        ChecklistItem("t_mv1", "sec_mv1", "Transfer electricity, gas, water & internet", sortOrder = 0),
        ChecklistItem("t_mv2", "sec_mv1", "Submit postal mail forwarding & update bank address", sortOrder = 1),
        ChecklistItem(
          id = "t_mv3",
          sectionId = "sec_mv2",
          title = "Pack First-Night Open-First Box",
          subItems = listOf(
            ChecklistSubItem("sub_mv3_1", "Bed linens, towels & toilet paper"),
            ChecklistSubItem("sub_mv3_2", "Box cutter, tape, paper plates & kettle"),
            ChecklistSubItem("sub_mv3_3", "Phone chargers & basic toolkit")
          ),
          sortOrder = 2
        ),
        ChecklistItem("t_mv4", "sec_mv3", "Photograph empty rooms & meter readings", requirePhotoProof = true, sortOrder = 3),
        ChecklistItem("t_mv5", "sec_mv3", "Check every closet, attic, dishwasher & hand over keys", sortOrder = 4)
      )
    ),
    HouseholdChecklist(
      id = "tpl_builtin_emergency_kit",
      title = "Home Emergency & Go-Bag Audit",
      description = "Seasonal safety inspection of water, first-aid supplies, flashlights, and backup documents.",
      category = ChecklistCategory.EMERGENCY,
      linkedSpace = ChecklistLinkedSpace.NONE,
      isTemplate = true,
      recurrence = ChecklistRecurrence.SEASONAL,
      sections = listOf(
        ChecklistSection("sec_em1", "Water, Food & Power"),
        ChecklistSection("sec_em2", "Medical & Documents")
      ),
      items = listOf(
        ChecklistItem("t_em1", "sec_em1", "3-day potable water supply (1 gallon/person/day)", sortOrder = 0),
        ChecklistItem("t_em2", "sec_em1", "Non-perishable food & manual can opener", sortOrder = 1),
        ChecklistItem("t_em3", "sec_em1", "Test flashlights, spare batteries & portable power station", sortOrder = 2),
        ChecklistItem("t_em4", "sec_em2", "Refresh first-aid kit & 7-day backup medications", sortOrder = 3),
        ChecklistItem("t_em5", "sec_em2", "Waterproof pouch with ID copies, cash & emergency contacts", sortOrder = 4)
      )
    ),
    HouseholdChecklist(
      id = "tpl_builtin_dinner_party",
      title = "Dinner Party & Guest Hosting",
      description = "Countdown from day-before prep to guest arrival so hosts enjoy the evening too.",
      category = ChecklistCategory.EVENT_PARTY,
      linkedSpace = ChecklistLinkedSpace.KITCHEN,
      isTemplate = true,
      recurrence = ChecklistRecurrence.ONE_TIME,
      sections = listOf(
        ChecklistSection("sec_dp1", "Day Before"),
        ChecklistSection("sec_dp2", "2 Hours Before Guests Arrive")
      ),
      items = listOf(
        ChecklistItem("t_dp1", "sec_dp1", "Confirm dietary restrictions & allergies with guests", sortOrder = 0),
        ChecklistItem("t_dp2", "sec_dp1", "Chill beverages, prep sauces & chill dessert", sortOrder = 1),
        ChecklistItem("t_dp3", "sec_dp2", "Set dining table, napkins, candles & serving spoons", sortOrder = 2),
        ChecklistItem("t_dp4", "sec_dp2", "Empty dishwasher & trash bin for easy cleanup", sortOrder = 3),
        ChecklistItem("t_dp5", "sec_dp2", "Refresh guest bathroom hand towel & queue playlist", sortOrder = 4)
      )
    ),
    HouseholdChecklist(
      id = "tpl_builtin_sunday_reset",
      title = "Sunday Family Home Reset",
      description = "Weekly 45-minute household sprint to start Monday calm, stocked, and organized.",
      category = ChecklistCategory.HOME_OPS,
      linkedSpace = ChecklistLinkedSpace.CHORES,
      isTemplate = true,
      recurrence = ChecklistRecurrence.WEEKLY,
      resetDaysOfWeek = listOf(7),
      resetTime = "09:00",
      gamificationEnabled = true,
      pointsReward = 35,
      requiresApproval = false,
      sections = listOf(
        ChecklistSection("sec_sr1", "Kitchen & Fridge"),
        ChecklistSection("sec_sr2", "Living Spaces & Week Ahead")
      ),
      items = listOf(
        ChecklistItem("t_sr1", "sec_sr1", "Clear expired fridge items & wipe shelves", sortOrder = 0),
        ChecklistItem("t_sr2", "sec_sr1", "Finalize next week's Meal Calendar & Grocery List", sortOrder = 1),
        ChecklistItem("t_sr3", "sec_sr2", "Fold & put away remaining laundry loads", sortOrder = 2),
        ChecklistItem("t_sr4", "sec_sr2", "Clear entry drop-zone, backpacks & charging station", sortOrder = 3),
        ChecklistItem("t_sr5", "sec_sr2", "Review Family Calendar events & carpool times", sortOrder = 4)
      )
    ),
    HouseholdChecklist(
      id = "tpl_builtin_seasonal_home",
      title = "Seasonal Home Turnover Check",
      description = "Quarterly inspection for HVAC filters, detectors, gutters, and seasonal wardrobe swap.",
      category = ChecklistCategory.HOME_OPS,
      linkedSpace = ChecklistLinkedSpace.NONE,
      isTemplate = true,
      recurrence = ChecklistRecurrence.SEASONAL,
      sections = listOf(
        ChecklistSection("sec_sh1", "Home Systems"),
        ChecklistSection("sec_sh2", "Closets & Pantry")
      ),
      items = listOf(
        ChecklistItem("t_sh1", "sec_sh1", "Replace HVAC air filters & test smoke/CO alarms", sortOrder = 0),
        ChecklistItem("t_sh2", "sec_sh1", "Inspect exterior faucets, gutters & window seals", sortOrder = 1),
        ChecklistItem("t_sh3", "sec_sh2", "Rotate seasonal coats, shoes & bedding", sortOrder = 2),
        ChecklistItem("t_sh4", "sec_sh2", "Donate outgrown clothes & refresh pantry staples", sortOrder = 3)
      )
    )
  )

  fun starterChecklists(
    ownerMemberId: String = "",
    ownerMemberName: String = "Family",
    ownerUid: String = "",
    nowDate: LocalDate = LocalDate.now()
  ): List<HouseholdChecklist> {
    val templates = builtInTemplates()
    val morning = instantiateFromTemplate(
      template = templates[0],
      ownerMemberId = ownerMemberId,
      ownerMemberName = ownerMemberName,
      ownerUid = ownerUid,
      nowDate = nowDate
    ).copy(id = "chk_starter_morning", pinned = true)

    val sundayReset = instantiateFromTemplate(
      template = templates[6],
      ownerMemberId = ownerMemberId,
      ownerMemberName = ownerMemberName,
      ownerUid = ownerUid,
      nowDate = nowDate
    ).copy(id = "chk_starter_sunday_reset", pinned = true)

    val weekendTrip = instantiateFromTemplate(
      template = templates[1],
      ownerMemberId = ownerMemberId,
      ownerMemberName = ownerMemberName,
      ownerUid = ownerUid,
      nowDate = nowDate
    ).copy(id = "chk_starter_weekend_trip", pinned = false)

    return listOf(morning, sundayReset, weekendTrip)
  }
}
