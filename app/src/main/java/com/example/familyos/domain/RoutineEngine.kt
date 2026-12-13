package com.example.familyos.domain

import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdRoutine
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.PersonalGrowthGoal
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.Recipe
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.RoutineApprovalStatus
import com.example.familyos.model.RoutineLiveStepStatus
import com.example.familyos.model.RoutineRecurrence
import com.example.familyos.model.RoutineRunLog
import com.example.familyos.model.RoutineStep
import com.example.familyos.model.RoutineTargetSpace
import com.example.familyos.model.RoutineTimeBlock
import com.example.familyos.model.StudyArea
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale
import java.util.UUID

data class RoutineTransitionResult(
  val routine: HouseholdRoutine,
  val runLog: RoutineRunLog? = null,
  val pointsAwarded: Int = 0,
  val newlyCompleted: Boolean = false
)

object RoutineEngine {

  fun currentCycleKey(
    recurrence: RoutineRecurrence,
    nowDate: LocalDate = LocalDate.now()
  ): String = when (recurrence) {
    RoutineRecurrence.DAILY,
    RoutineRecurrence.WEEKDAYS,
    RoutineRecurrence.WEEKENDS,
    RoutineRecurrence.CUSTOM_DAYS -> nowDate.toString()
    RoutineRecurrence.WEEKLY -> {
      val wf = WeekFields.ISO
      val week = nowDate.get(wf.weekOfWeekBasedYear())
      val weekYear = nowDate.get(wf.weekBasedYear())
      String.format(Locale.US, "%04d-W%02d", weekYear, week)
    }
    RoutineRecurrence.MONTHLY -> String.format(Locale.US, "%04d-%02d", nowDate.year, nowDate.monthValue)
    RoutineRecurrence.SEASONAL -> {
      val season = when (nowDate.monthValue) {
        3, 4, 5 -> "SPRING"
        6, 7, 8 -> "SUMMER"
        9, 10, 11 -> "AUTUMN"
        else -> "WINTER"
      }
      "${nowDate.year}-$season"
    }
  }

  fun isScheduledForDate(
    routine: HouseholdRoutine,
    date: LocalDate = LocalDate.now()
  ): Boolean {
    if (routine.archived || routine.isTemplate) return false
    val dow = date.dayOfWeek.value // 1=Mon .. 7=Sun
    return when (routine.recurrence) {
      RoutineRecurrence.DAILY -> true
      RoutineRecurrence.WEEKDAYS -> dow in 1..5
      RoutineRecurrence.WEEKENDS -> dow in 6..7
      RoutineRecurrence.CUSTOM_DAYS,
      RoutineRecurrence.WEEKLY -> routine.daysOfWeek.isEmpty() || dow in routine.daysOfWeek
      RoutineRecurrence.MONTHLY,
      RoutineRecurrence.SEASONAL -> true
    }
  }

  fun shouldAutoReset(
    routine: HouseholdRoutine,
    nowDate: LocalDate = LocalDate.now()
  ): Boolean {
    if (routine.isTemplate || routine.archived) return false
    val targetCycle = currentCycleKey(routine.recurrence, nowDate)
    if (routine.lastResetCycleKey.isBlank()) return false
    if (routine.lastResetCycleKey == targetCycle) return false
    return when (routine.recurrence) {
      RoutineRecurrence.WEEKDAYS -> nowDate.dayOfWeek.value in 1..5
      RoutineRecurrence.WEEKENDS -> nowDate.dayOfWeek.value in 6..7
      RoutineRecurrence.CUSTOM_DAYS -> routine.daysOfWeek.isEmpty() || nowDate.dayOfWeek.value in routine.daysOfWeek
      RoutineRecurrence.WEEKLY,
      RoutineRecurrence.DAILY,
      RoutineRecurrence.MONTHLY,
      RoutineRecurrence.SEASONAL -> true
    }
  }

  fun resetRoutineForCycle(
    routine: HouseholdRoutine,
    newCycleKey: String = currentCycleKey(routine.recurrence),
    actorMemberId: String = "",
    actorName: String = "Auto-Reset",
    reasonNote: String = "Cycle reset",
    nowMillis: Long = System.currentTimeMillis()
  ): RoutineTransitionResult {
    val archivedRun = if (routine.completedStepCount > 0) {
      val pct = if (routine.totalStepCount == 0) 0 else ((routine.completedStepCount * 100f) / routine.totalStepCount).toInt()
      RoutineRunLog(
        routineId = routine.id,
        routineTitle = routine.title,
        timeBlock = routine.timeBlock,
        cycleKey = routine.lastResetCycleKey.ifBlank { newCycleKey },
        completedStepCount = routine.completedStepCount,
        totalStepCount = routine.totalStepCount,
        completionPercent = pct,
        completedByMemberId = actorMemberId,
        completedByMemberName = actorName,
        pointsAwarded = 0,
        approvalStatus = routine.approvalStatus,
        approvedByName = routine.approvedByName,
        notes = reasonNote,
        privateItem = routine.privateItem,
        ownerUid = routine.ownerUid,
        timestampMillis = nowMillis
      )
    } else {
      null
    }

    val clearedSteps = routine.steps.map { step ->
      step.copy(
        checked = false,
        checkedByMemberId = "",
        checkedByMemberName = "",
        checkedAtMillis = 0L
      )
    }

    val reset = routine.copy(
      steps = clearedSteps,
      lastResetCycleKey = newCycleKey,
      approvalStatus = RoutineApprovalStatus.NONE,
      approvedByName = "",
      approvalNote = "",
      updatedAtMillis = nowMillis
    )
    return RoutineTransitionResult(routine = reset, runLog = archivedRun)
  }

  fun toggleStep(
    routine: HouseholdRoutine,
    stepId: String,
    actorMemberId: String,
    actorName: String,
    durationSecondsSpent: Int = 0,
    nowDate: LocalDate = LocalDate.now(),
    nowMillis: Long = System.currentTimeMillis()
  ): RoutineTransitionResult {
    val wasComplete = routine.isAllStepsComplete
    val updatedSteps = routine.steps.map { step ->
      if (step.id != stepId) {
        step
      } else {
        val nextChecked = !step.checked
        step.copy(
          checked = nextChecked,
          checkedByMemberId = if (nextChecked) actorMemberId else "",
          checkedByMemberName = if (nextChecked) actorName else "",
          checkedAtMillis = if (nextChecked) nowMillis else 0L
        )
      }
    }
    return finalizeAfterStepMutation(
      original = routine,
      updatedSteps = updatedSteps,
      wasComplete = wasComplete,
      durationSecondsSpent = durationSecondsSpent,
      actorMemberId = actorMemberId,
      actorName = actorName,
      nowDate = nowDate,
      nowMillis = nowMillis
    )
  }

  fun setStepChecked(
    routine: HouseholdRoutine,
    stepId: String,
    checked: Boolean,
    actorMemberId: String,
    actorName: String,
    durationSecondsSpent: Int = 0,
    nowDate: LocalDate = LocalDate.now(),
    nowMillis: Long = System.currentTimeMillis()
  ): RoutineTransitionResult {
    val wasComplete = routine.isAllStepsComplete
    val updatedSteps = routine.steps.map { step ->
      if (step.id != stepId) {
        step
      } else {
        step.copy(
          checked = checked,
          checkedByMemberId = if (checked) actorMemberId else "",
          checkedByMemberName = if (checked) actorName else "",
          checkedAtMillis = if (checked) nowMillis else 0L
        )
      }
    }
    return finalizeAfterStepMutation(
      original = routine,
      updatedSteps = updatedSteps,
      wasComplete = wasComplete,
      durationSecondsSpent = durationSecondsSpent,
      actorMemberId = actorMemberId,
      actorName = actorName,
      nowDate = nowDate,
      nowMillis = nowMillis
    )
  }

  fun completeRoutineSession(
    routine: HouseholdRoutine,
    durationSecondsSpent: Int,
    actorMemberId: String,
    actorName: String,
    notes: String = "",
    nowDate: LocalDate = LocalDate.now(),
    nowMillis: Long = System.currentTimeMillis()
  ): RoutineTransitionResult {
    val wasComplete = routine.isAllStepsComplete
    val completedSteps = routine.steps.map { step ->
      if (step.checked) {
        step
      } else {
        step.copy(
          checked = true,
          checkedByMemberId = actorMemberId,
          checkedByMemberName = actorName,
          checkedAtMillis = nowMillis
        )
      }
    }
    return finalizeAfterStepMutation(
      original = routine,
      updatedSteps = completedSteps,
      wasComplete = wasComplete,
      durationSecondsSpent = durationSecondsSpent,
      actorMemberId = actorMemberId,
      actorName = actorName,
      notes = notes,
      forceEmitRunIfMissing = true,
      nowDate = nowDate,
      nowMillis = nowMillis
    )
  }

  private fun finalizeAfterStepMutation(
    original: HouseholdRoutine,
    updatedSteps: List<RoutineStep>,
    wasComplete: Boolean,
    durationSecondsSpent: Int,
    actorMemberId: String,
    actorName: String,
    notes: String = "",
    forceEmitRunIfMissing: Boolean = false,
    nowDate: LocalDate,
    nowMillis: Long
  ): RoutineTransitionResult {
    val cycleKey = currentCycleKey(original.recurrence, nowDate)
    val base = original.copy(
      steps = updatedSteps,
      lastResetCycleKey = original.lastResetCycleKey.ifBlank { cycleKey },
      updatedAtMillis = nowMillis
    )
    val nowComplete = base.isAllStepsComplete
    if ((!wasComplete || forceEmitRunIfMissing) && nowComplete) {
      val todayStr = nowDate.toString()
      if (base.requiresApproval) {
        val pending = base.copy(
          approvalStatus = RoutineApprovalStatus.AWAITING_APPROVAL,
          approvalNote = ""
        )
        return RoutineTransitionResult(routine = pending, newlyCompleted = true)
      }
      val alreadyAwardedToday = base.lastCompletedDateString == todayStr
      val nextStreak = if (alreadyAwardedToday) {
        base.streakCount.coerceAtLeast(1)
      } else {
        base.streakCount + 1
      }
      val nextBest = maxOf(base.bestStreakCount, nextStreak)
      val pts = if (base.gamificationEnabled && !alreadyAwardedToday) base.pointsReward else 0
      val completed = base.copy(
        streakCount = nextStreak,
        bestStreakCount = nextBest,
        lastCompletedDateString = todayStr,
        approvalStatus = RoutineApprovalStatus.APPROVED
      )
      val log = RoutineRunLog(
        routineId = completed.id,
        routineTitle = completed.title,
        timeBlock = completed.timeBlock,
        cycleKey = cycleKey,
        completedStepCount = completed.completedStepCount,
        totalStepCount = completed.totalStepCount,
        completionPercent = 100,
        durationSecondsSpent = durationSecondsSpent.coerceAtLeast(0),
        completedByMemberId = actorMemberId,
        completedByMemberName = actorName,
        pointsAwarded = pts,
        approvalStatus = RoutineApprovalStatus.APPROVED,
        notes = notes.ifBlank {
          if (pts > 0) "Routine completed (+$pts pts)" else "Routine completed"
        },
        privateItem = completed.privateItem,
        ownerUid = completed.ownerUid,
        timestampMillis = nowMillis
      )
      return RoutineTransitionResult(
        routine = completed,
        runLog = log,
        pointsAwarded = pts,
        newlyCompleted = true
      )
    }

    val adjusted = if (!nowComplete && base.approvalStatus != RoutineApprovalStatus.NONE) {
      base.copy(approvalStatus = RoutineApprovalStatus.NONE)
    } else {
      base
    }
    return RoutineTransitionResult(routine = adjusted)
  }

  fun approveRoutine(
    routine: HouseholdRoutine,
    approverName: String,
    approvalNote: String = "Great routine flow!",
    completedByMemberId: String = "",
    completedByMemberName: String = "",
    durationSecondsSpent: Int = 0,
    nowDate: LocalDate = LocalDate.now(),
    nowMillis: Long = System.currentTimeMillis()
  ): RoutineTransitionResult {
    val todayStr = nowDate.toString()
    val cycleKey = currentCycleKey(routine.recurrence, nowDate)
    val alreadyAwardedToday = routine.lastCompletedDateString == todayStr &&
      routine.approvalStatus == RoutineApprovalStatus.APPROVED
    val nextStreak = if (alreadyAwardedToday) {
      routine.streakCount.coerceAtLeast(1)
    } else {
      routine.streakCount + 1
    }
    val nextBest = maxOf(routine.bestStreakCount, nextStreak)
    val pts = if (routine.gamificationEnabled && !alreadyAwardedToday) routine.pointsReward else 0
    val updated = routine.copy(
      streakCount = nextStreak,
      bestStreakCount = nextBest,
      lastCompletedDateString = todayStr,
      approvalStatus = RoutineApprovalStatus.APPROVED,
      approvedByName = approverName,
      approvalNote = approvalNote.trim(),
      updatedAtMillis = nowMillis
    )
    val log = RoutineRunLog(
      routineId = updated.id,
      routineTitle = updated.title,
      timeBlock = updated.timeBlock,
      cycleKey = cycleKey,
      completedStepCount = updated.completedStepCount,
      totalStepCount = updated.totalStepCount,
      completionPercent = (updated.progressFraction * 100).toInt().coerceIn(0, 100),
      durationSecondsSpent = durationSecondsSpent.coerceAtLeast(0),
      completedByMemberId = completedByMemberId.ifBlank {
        updated.assignedMemberIds.firstOrNull().orEmpty().ifBlank { updated.ownerMemberId }
      },
      completedByMemberName = completedByMemberName.ifBlank {
        updated.assignedMemberNames.firstOrNull().orEmpty().ifBlank { updated.ownerMemberName.ifBlank { "Family Member" } }
      },
      pointsAwarded = pts,
      approvalStatus = RoutineApprovalStatus.APPROVED,
      approvedByName = approverName,
      notes = approvalNote.trim().ifBlank { "Signed off by $approverName" },
      privateItem = updated.privateItem,
      ownerUid = updated.ownerUid,
      timestampMillis = nowMillis
    )
    return RoutineTransitionResult(
      routine = updated,
      runLog = log,
      pointsAwarded = pts,
      newlyCompleted = true
    )
  }

  fun requestRevision(
    routine: HouseholdRoutine,
    approverName: String,
    revisionNote: String,
    nowMillis: Long = System.currentTimeMillis()
  ): HouseholdRoutine = routine.copy(
    approvalStatus = RoutineApprovalStatus.NEEDS_REVISION,
    approvedByName = approverName,
    approvalNote = revisionNote.trim().ifBlank { "Please complete any missed steps and resubmit." },
    updatedAtMillis = nowMillis
  )

  fun instantiateFromTemplate(
    template: HouseholdRoutine,
    customTitle: String? = null,
    assignedMemberIds: List<String> = template.assignedMemberIds,
    assignedMemberNames: List<String> = template.assignedMemberNames,
    ownerMemberId: String = "",
    ownerMemberName: String = "",
    ownerUid: String = "",
    privateItem: Boolean = template.privateItem,
    nowDate: LocalDate = LocalDate.now(),
    nowMillis: Long = System.currentTimeMillis()
  ): HouseholdRoutine {
    val cleanSteps = template.steps.mapIndexed { idx, step ->
      step.copy(
        id = "rstep_${UUID.randomUUID().toString().take(8)}",
        checked = false,
        checkedByMemberId = "",
        checkedByMemberName = "",
        checkedAtMillis = 0L,
        sortOrder = idx
      )
    }
    return template.copy(
      id = "rtn_${UUID.randomUUID().toString().take(10)}",
      title = customTitle?.trim()?.takeIf { it.isNotBlank() } ?: template.title,
      assignedMemberIds = assignedMemberIds,
      assignedMemberNames = assignedMemberNames,
      lastResetCycleKey = currentCycleKey(template.recurrence, nowDate),
      steps = cleanSteps,
      approvalStatus = RoutineApprovalStatus.NONE,
      approvedByName = "",
      approvalNote = "",
      streakCount = 0,
      bestStreakCount = 0,
      lastCompletedDateString = "",
      pinned = false,
      isTemplate = false,
      archived = false,
      privateItem = privateItem,
      ownerMemberId = ownerMemberId,
      ownerMemberName = ownerMemberName,
      ownerUid = ownerUid,
      createdByMemberId = ownerMemberId,
      createdByName = ownerMemberName,
      updatedAtMillis = nowMillis
    )
  }

  fun resolveStepLiveStatus(
    step: RoutineStep,
    todayDateStr: String = LocalDate.now().toString(),
    todayEpochDay: Long = LocalDate.now().toEpochDay(),
    plannedMeals: List<PlannedMeal> = emptyList(),
    recipesById: Map<String, Recipe> = emptyMap(),
    inventory: List<InventoryItem> = emptyList(),
    groceryItems: List<GroceryItem> = emptyList(),
    chores: List<HouseholdChore> = emptyList(),
    maintenanceTasks: List<MaintenanceTask> = emptyList(),
    bodyCareRoutines: List<BodyCareRoutine> = emptyList(),
    outfitPlans: List<OutfitPlan> = emptyList(),
    studyAreas: List<StudyArea> = emptyList(),
    growthGoals: List<PersonalGrowthGoal> = emptyList(),
    projectTasks: List<ProjectTask> = emptyList(),
    checklists: List<HouseholdChecklist> = emptyList(),
    relationshipPeople: List<RelationshipPerson> = emptyList(),
    calendarEvents: List<FamilyCalendarEvent> = emptyList()
  ): RoutineLiveStepStatus = when (step.targetSpace) {
    RoutineTargetSpace.GENERAL -> RoutineLiveStepStatus(
      targetSpace = RoutineTargetSpace.GENERAL,
      linkedTargetExists = true,
      isLinkedEntityLiveCompleted = step.checked,
      liveSummary = "${step.estimatedMinutesRounded}m timed habit step",
      actionLabel = "Focus Timer"
    )

    RoutineTargetSpace.KITCHEN_MEAL_PREP -> {
      val meal = plannedMeals.firstOrNull { it.id == step.targetEntityId }
        ?: plannedMeals.firstOrNull { it.dateString == todayDateStr }
      if (meal != null) {
        val label = meal.customTitle.ifBlank { meal.recipeId?.let { recipesById[it]?.title } ?: meal.mealType.displayName }
        val done = meal.prepStatus == PrepStatus.READY || meal.prepStatus == PrepStatus.SERVED
        RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.KITCHEN_MEAL_PREP,
          linkedTargetExists = true,
          isLinkedEntityLiveCompleted = done,
          liveSummary = "$label • ${meal.prepStatus.displayName}",
          actionLabel = "Open Kitchen"
        )
      } else {
        RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.KITCHEN_MEAL_PREP,
          linkedTargetExists = plannedMeals.isNotEmpty(),
          isLinkedEntityLiveCompleted = false,
          liveSummary = step.targetLabelSnapshot.ifBlank { "Check today's meal plan" },
          actionLabel = "Open Kitchen"
        )
      }
    }

    RoutineTargetSpace.KITCHEN_PANTRY_CHECK -> {
      val lowCount = inventory.count { it.needsRestock }
      RoutineLiveStepStatus(
        targetSpace = RoutineTargetSpace.KITCHEN_PANTRY_CHECK,
        linkedTargetExists = inventory.isNotEmpty(),
        isLinkedEntityLiveCompleted = inventory.isNotEmpty() && lowCount == 0,
        liveSummary = if (lowCount > 0) "$lowCount pantry item(s) low/out" else "Pantry stock healthy",
        actionLabel = "Check Pantry"
      )
    }

    RoutineTargetSpace.SHOPPING_PREP -> {
      val pendingCount = groceryItems.count { !it.isPurchased }
      RoutineLiveStepStatus(
        targetSpace = RoutineTargetSpace.SHOPPING_PREP,
        linkedTargetExists = groceryItems.isNotEmpty(),
        isLinkedEntityLiveCompleted = groceryItems.isNotEmpty() && pendingCount == 0,
        liveSummary = if (pendingCount > 0) "$pendingCount item(s) on list" else "Shopping list clear",
        actionLabel = "Open List"
      )
    }

    RoutineTargetSpace.CHORE -> {
      val activeChores = chores.filter { !it.isDeleted }
      val linked = activeChores.firstOrNull { it.id == step.targetEntityId }
      if (linked != null) {
        val done = linked.status == ChoreStatus.COMPLETED || linked.status == ChoreStatus.AWAITING_APPROVAL
        RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.CHORE,
          linkedTargetExists = true,
          isLinkedEntityLiveCompleted = done,
          liveSummary = "${linked.title} • ${linked.status.displayName}",
          actionLabel = if (done) "Open Chores" else "Complete Chore"
        )
      } else {
        val pending = activeChores.count { it.status == ChoreStatus.PENDING }
        RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.CHORE,
          linkedTargetExists = activeChores.isNotEmpty(),
          isLinkedEntityLiveCompleted = activeChores.isNotEmpty() && pending == 0,
          liveSummary = "$pending pending chore(s) today",
          actionLabel = "Open Chores"
        )
      }
    }

    RoutineTargetSpace.HOME_MAINTENANCE -> {
      val linked = maintenanceTasks.firstOrNull { it.id == step.targetEntityId }
      if (linked != null) {
        val done = linked.status == MaintenanceTaskStatus.COMPLETED
        RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.HOME_MAINTENANCE,
          linkedTargetExists = true,
          isLinkedEntityLiveCompleted = done,
          liveSummary = "${linked.title} • ${linked.status.displayName}",
          actionLabel = "Open Maint."
        )
      } else {
        val due = maintenanceTasks.count { it.status != MaintenanceTaskStatus.COMPLETED }
        RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.HOME_MAINTENANCE,
          linkedTargetExists = maintenanceTasks.isNotEmpty(),
          isLinkedEntityLiveCompleted = maintenanceTasks.isNotEmpty() && due == 0,
          liveSummary = "$due active upkeep check(s)",
          actionLabel = "Open Maint."
        )
      }
    }

    RoutineTargetSpace.BODY_CARE_RITUAL -> {
      val linked = bodyCareRoutines.firstOrNull { it.id == step.targetEntityId }
        ?: bodyCareRoutines.firstOrNull()
      if (linked != null) {
        val doneToday = linked.lastCompletedDate == todayDateStr
        RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.BODY_CARE_RITUAL,
          linkedTargetExists = true,
          isLinkedEntityLiveCompleted = doneToday,
          liveSummary = "${linked.title} • ${if (doneToday) "Logged today" else "${linked.steps.size} steps"}",
          actionLabel = if (doneToday) "Open Body Care" else "Log Ritual"
        )
      } else {
        RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.BODY_CARE_RITUAL,
          linkedTargetExists = false,
          isLinkedEntityLiveCompleted = step.checked,
          liveSummary = step.targetLabelSnapshot.ifBlank { "Skincare & hygiene block" },
          actionLabel = "Open Body Care"
        )
      }
    }

    RoutineTargetSpace.WARDROBE_OUTFIT -> {
      val linked = outfitPlans.firstOrNull { it.id == step.targetEntityId }
        ?: outfitPlans.firstOrNull { it.dateString == todayDateStr }
      if (linked != null) {
        RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.WARDROBE_OUTFIT,
          linkedTargetExists = true,
          isLinkedEntityLiveCompleted = linked.isWornCompleted,
          liveSummary = "${linked.title} (${linked.occasion})",
          actionLabel = "Open Wardrobe"
        )
      } else {
        RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.WARDROBE_OUTFIT,
          linkedTargetExists = false,
          isLinkedEntityLiveCompleted = step.checked,
          liveSummary = step.targetLabelSnapshot.ifBlank { "Pick tomorrow's/today's outfit" },
          actionLabel = "Open Wardrobe"
        )
      }
    }

    RoutineTargetSpace.LIBRARY_STUDY -> {
      val linkedGoal = growthGoals.firstOrNull { it.id == step.targetEntityId }
      val linkedArea = studyAreas.firstOrNull { it.id == step.targetEntityId }
      when {
        linkedGoal != null -> RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.LIBRARY_STUDY,
          linkedTargetExists = true,
          isLinkedEntityLiveCompleted = linkedGoal.lastCompletedEpochDay == todayEpochDay,
          liveSummary = "${linkedGoal.title} • ${linkedGoal.streakDays}d streak",
          actionLabel = "Open Library"
        )
        linkedArea != null -> RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.LIBRARY_STUDY,
          linkedTargetExists = true,
          isLinkedEntityLiveCompleted = linkedArea.readinessScore >= 90,
          liveSummary = "${linkedArea.name} • ${linkedArea.readinessScore}% ready",
          actionLabel = "Open Library"
        )
        else -> RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.LIBRARY_STUDY,
          linkedTargetExists = studyAreas.isNotEmpty() || growthGoals.isNotEmpty(),
          isLinkedEntityLiveCompleted = step.checked,
          liveSummary = step.targetLabelSnapshot.ifBlank { "Reading & focus study block" },
          actionLabel = "Open Library"
        )
      }
    }

    RoutineTargetSpace.GOAL_PROJECT_TASK -> {
      val linkedTask = projectTasks.firstOrNull { it.id == step.targetEntityId }
      if (linkedTask != null) {
        RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.GOAL_PROJECT_TASK,
          linkedTargetExists = true,
          isLinkedEntityLiveCompleted = linkedTask.isDone,
          liveSummary = "${linkedTask.title} • ${linkedTask.status.displayName}",
          actionLabel = if (linkedTask.isDone) "Open Goals" else "Complete Task"
        )
      } else {
        val openTasks = projectTasks.count { !it.isDone }
        RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.GOAL_PROJECT_TASK,
          linkedTargetExists = projectTasks.isNotEmpty(),
          isLinkedEntityLiveCompleted = projectTasks.isNotEmpty() && openTasks == 0,
          liveSummary = "$openTasks active project task(s)",
          actionLabel = "Open Goals"
        )
      }
    }

    RoutineTargetSpace.CHECKLIST -> {
      val linked = checklists.firstOrNull { it.id == step.targetEntityId && !it.archived && !it.isTemplate }
      if (linked != null) {
        RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.CHECKLIST,
          linkedTargetExists = true,
          isLinkedEntityLiveCompleted = linked.isAllComplete,
          liveSummary = "${linked.title} (${linked.completedItemCount}/${linked.totalItemCount})",
          actionLabel = "Open Checklist"
        )
      } else {
        val openLists = checklists.count { !it.isTemplate && !it.archived && !it.isAllComplete }
        RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.CHECKLIST,
          linkedTargetExists = checklists.isNotEmpty(),
          isLinkedEntityLiveCompleted = openLists == 0 && checklists.isNotEmpty(),
          liveSummary = "$openLists open checklist(s)",
          actionLabel = "Open Checklists"
        )
      }
    }

    RoutineTargetSpace.RELATIONSHIP_CHECKIN -> {
      val linked = relationshipPeople.firstOrNull { it.id == step.targetEntityId && !it.isDeleted }
      if (linked != null) {
        val contactedRecently = System.currentTimeMillis() - linked.lastContactedAt < 24L * 3_600_000L
        RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.RELATIONSHIP_CHECKIN,
          linkedTargetExists = true,
          isLinkedEntityLiveCompleted = contactedRecently,
          liveSummary = "Check in with ${linked.displayName}",
          actionLabel = "Open Care"
        )
      } else {
        RoutineLiveStepStatus(
          targetSpace = RoutineTargetSpace.RELATIONSHIP_CHECKIN,
          linkedTargetExists = relationshipPeople.isNotEmpty(),
          isLinkedEntityLiveCompleted = step.checked,
          liveSummary = step.targetLabelSnapshot.ifBlank { "Family connection & care check-in" },
          actionLabel = "Open Care"
        )
      }
    }

    RoutineTargetSpace.CALENDAR_EVENT -> {
      val todayEvents = calendarEvents.filter { it.dateString == todayDateStr }
      RoutineLiveStepStatus(
        targetSpace = RoutineTargetSpace.CALENDAR_EVENT,
        linkedTargetExists = todayEvents.isNotEmpty(),
        isLinkedEntityLiveCompleted = step.checked,
        liveSummary = if (todayEvents.isNotEmpty()) {
          "${todayEvents.size} event(s) today incl. ${todayEvents.first().title}"
        } else {
          "No calendar events today"
        },
        actionLabel = "Open Calendar"
      )
    }
  }

  fun builtInBlueprints(): List<HouseholdRoutine> = listOf(
    HouseholdRoutine(
      id = "rtn_tpl_morning_launch",
      title = "Weekday Morning Household Launch",
      description = "Coordinated wake-up sequence uniting Body Care AM ritual, Outfit check, Kitchen breakfast prep, and backpack checklist.",
      timeBlock = RoutineTimeBlock.MORNING,
      scheduledTime = "07:00",
      recurrence = RoutineRecurrence.WEEKDAYS,
      daysOfWeek = listOf(1, 2, 3, 4, 5),
      gamificationEnabled = true,
      pointsReward = 25,
      requiresApproval = true,
      isTemplate = true,
      steps = listOf(
        RoutineStep(
          id = "step_tpl_m1",
          title = "Morning Skincare & Teeth Ritual",
          notes = "Complete AM cleanser, moisturizer & SPF routine.",
          estimatedSeconds = 300,
          targetSpace = RoutineTargetSpace.BODY_CARE_RITUAL,
          targetLabelSnapshot = "AM Body Care",
          sortOrder = 0
        ),
        RoutineStep(
          id = "step_tpl_m2",
          title = "Dress in Today's Weather Outfit",
          notes = "Confirm weather tag & shoes laid out in Wardrobe.",
          estimatedSeconds = 240,
          targetSpace = RoutineTargetSpace.WARDROBE_OUTFIT,
          targetLabelSnapshot = "Today's Outfit Plan",
          sortOrder = 1
        ),
        RoutineStep(
          id = "step_tpl_m3",
          title = "Serve Breakfast & Pack Lunches",
          notes = "Follow Kitchen meal plan and fill water bottles.",
          estimatedSeconds = 600,
          targetSpace = RoutineTargetSpace.KITCHEN_MEAL_PREP,
          targetLabelSnapshot = "Morning Kitchen Flow",
          sortOrder = 2
        ),
        RoutineStep(
          id = "step_tpl_m4",
          title = "15-Minute Bedroom & Entry Reset",
          notes = "Make beds, clear shoes and backpacks by the door.",
          estimatedSeconds = 300,
          targetSpace = RoutineTargetSpace.CHORE,
          targetLabelSnapshot = "Quick Morning Tidy",
          sortOrder = 3
        ),
        RoutineStep(
          id = "step_tpl_m5",
          title = "Final Departure Door Check",
          notes = "Verify keys, homework folders & calendar departures.",
          estimatedSeconds = 180,
          targetSpace = RoutineTargetSpace.CALENDAR_EVENT,
          targetLabelSnapshot = "Today's Schedule",
          sortOrder = 4
        )
      )
    ),
    HouseholdRoutine(
      id = "rtn_tpl_afterschool_focus",
      title = "After-School, Study & Chore Flow",
      description = "Smooth afternoon transition combining snack & pantry check, Library focus session, and daily household chores.",
      timeBlock = RoutineTimeBlock.AFTERNOON,
      scheduledTime = "15:45",
      recurrence = RoutineRecurrence.WEEKDAYS,
      daysOfWeek = listOf(1, 2, 3, 4, 5),
      gamificationEnabled = true,
      pointsReward = 30,
      requiresApproval = false,
      isTemplate = true,
      steps = listOf(
        RoutineStep(
          id = "step_tpl_a1",
          title = "Unpack Lunchbox & Log Fridge Snack",
          notes = "Keep pantry quantities updated as snacks are taken.",
          estimatedSeconds = 300,
          targetSpace = RoutineTargetSpace.KITCHEN_PANTRY_CHECK,
          targetLabelSnapshot = "Snack & Pantry Check",
          sortOrder = 0
        ),
        RoutineStep(
          id = "step_tpl_a2",
          title = "30-Minute Deep Study Block",
          notes = "Set desk lamps, silence phones, and log pages/minutes.",
          estimatedSeconds = 1800,
          targetSpace = RoutineTargetSpace.LIBRARY_STUDY,
          targetLabelSnapshot = "Home Study Area",
          sortOrder = 1
        ),
        RoutineStep(
          id = "step_tpl_a3",
          title = "Complete Daily Zone Chore",
          notes = "Take care of assigned kitchen or living room chore.",
          estimatedSeconds = 600,
          targetSpace = RoutineTargetSpace.CHORE,
          targetLabelSnapshot = "Daily Household Chore",
          sortOrder = 2
        ),
        RoutineStep(
          id = "step_tpl_a4",
          title = "Advance Active Project Task",
          notes = "Move one household or personal project step to Done.",
          estimatedSeconds = 600,
          targetSpace = RoutineTargetSpace.GOAL_PROJECT_TASK,
          targetLabelSnapshot = "Goals & Projects",
          sortOrder = 3
        )
      )
    ),
    HouseholdRoutine(
      id = "rtn_tpl_dinner_kitchen_close",
      title = "Dinner Service & Kitchen Close-Down",
      description = "Prep dinner on schedule, review low pantry stock for groceries, and close the kitchen sparkling clean.",
      timeBlock = RoutineTimeBlock.EVENING,
      scheduledTime = "18:00",
      recurrence = RoutineRecurrence.DAILY,
      gamificationEnabled = true,
      pointsReward = 25,
      requiresApproval = false,
      isTemplate = true,
      steps = listOf(
        RoutineStep(
          id = "step_tpl_d1",
          title = "Cook Dinner From Meal Plan",
          notes = "Pull recipe ingredients and serve on time.",
          estimatedSeconds = 1800,
          targetSpace = RoutineTargetSpace.KITCHEN_MEAL_PREP,
          targetLabelSnapshot = "Tonight's Dinner",
          sortOrder = 0
        ),
        RoutineStep(
          id = "step_tpl_d2",
          title = "Load Dishwasher & Wipe Counters",
          notes = "Run dishwasher & reset island for tomorrow morning.",
          estimatedSeconds = 600,
          targetSpace = RoutineTargetSpace.CHORE,
          targetLabelSnapshot = "Kitchen Reset",
          sortOrder = 1
        ),
        RoutineStep(
          id = "step_tpl_d3",
          title = "Update Shopping List for Staples",
          notes = "Flag finished milk, eggs, or produce immediately.",
          estimatedSeconds = 180,
          targetSpace = RoutineTargetSpace.SHOPPING_PREP,
          targetLabelSnapshot = "Grocery Replenishment",
          sortOrder = 2
        )
      )
    ),
    HouseholdRoutine(
      id = "rtn_tpl_evening_winddown",
      title = "Evening Wind-Down & Tomorrow Prep",
      description = "Calm 25-minute close to the day connecting Relationship gratitude, tomorrow's Outfit, and PM Body Care.",
      timeBlock = RoutineTimeBlock.EVENING,
      scheduledTime = "20:45",
      recurrence = RoutineRecurrence.DAILY,
      gamificationEnabled = true,
      pointsReward = 20,
      requiresApproval = false,
      isTemplate = true,
      steps = listOf(
        RoutineStep(
          id = "step_tpl_e1",
          title = "Review Tomorrow's Calendar & Reminders",
          notes = "Check first departure time and any appointments.",
          estimatedSeconds = 180,
          targetSpace = RoutineTargetSpace.CALENDAR_EVENT,
          targetLabelSnapshot = "Tomorrow's Events",
          sortOrder = 0
        ),
        RoutineStep(
          id = "step_tpl_e2",
          title = "Lay Out Tomorrow's Outfit",
          notes = "Match weather & schedule in Wardrobe Hub.",
          estimatedSeconds = 240,
          targetSpace = RoutineTargetSpace.WARDROBE_OUTFIT,
          targetLabelSnapshot = "Tomorrow Outfit",
          sortOrder = 1
        ),
        RoutineStep(
          id = "step_tpl_e3",
          title = "Evening Family Check-In / Gratitude",
          notes = "Send a quick message to loved ones or log family moment.",
          estimatedSeconds = 300,
          targetSpace = RoutineTargetSpace.RELATIONSHIP_CHECKIN,
          targetLabelSnapshot = "Family Care Moment",
          sortOrder = 2
        ),
        RoutineStep(
          id = "step_tpl_e4",
          title = "PM Body Care & Digital Sunset",
          notes = "Evening skincare ritual, stretch, and lights dimmed.",
          estimatedSeconds = 480,
          targetSpace = RoutineTargetSpace.BODY_CARE_RITUAL,
          targetLabelSnapshot = "PM Body Care",
          sortOrder = 3
        )
      )
    ),
    HouseholdRoutine(
      id = "rtn_tpl_sunday_reset",
      title = "Sunday Whole-Home & Week Reset",
      description = "Orchestrates weekly Pantry check, Home Maintenance inspection, Checklists Hub reset, and Goal milestones.",
      timeBlock = RoutineTimeBlock.WEEKEND_SEASONAL,
      scheduledTime = "09:30",
      recurrence = RoutineRecurrence.WEEKLY,
      daysOfWeek = listOf(7),
      gamificationEnabled = true,
      pointsReward = 50,
      requiresApproval = false,
      isTemplate = true,
      steps = listOf(
        RoutineStep(
          id = "step_tpl_s1",
          title = "Fridge Purge & Grocery Plan",
          notes = "Log any spoilage and lock next week's shopping list.",
          estimatedSeconds = 600,
          targetSpace = RoutineTargetSpace.KITCHEN_PANTRY_CHECK,
          targetLabelSnapshot = "Fridge & Pantry Audit",
          sortOrder = 0
        ),
        RoutineStep(
          id = "step_tpl_s2",
          title = "Inspect Weekly Home Maintenance",
          notes = "Check HVAC/filters, plants, and upcoming repairs.",
          estimatedSeconds = 600,
          targetSpace = RoutineTargetSpace.HOME_MAINTENANCE,
          targetLabelSnapshot = "Home Maintenance",
          sortOrder = 1
        ),
        RoutineStep(
          id = "step_tpl_s3",
          title = "Run Sunday Reset Checklist",
          notes = "Walk through backpacks, laundry, and entry zone.",
          estimatedSeconds = 900,
          targetSpace = RoutineTargetSpace.CHECKLIST,
          targetLabelSnapshot = "Sunday Reset Checklist",
          sortOrder = 2
        ),
        RoutineStep(
          id = "step_tpl_s4",
          title = "Weekly Family Goal & Milestone Review",
          notes = "Celebrate completed tasks and assign next week's priorities.",
          estimatedSeconds = 600,
          targetSpace = RoutineTargetSpace.GOAL_PROJECT_TASK,
          targetLabelSnapshot = "Goals & Projects",
          sortOrder = 3
        )
      )
    )
  )

  fun starterRoutines(
    members: List<FamilyMember> = emptyList(),
    ownerMemberId: String = "",
    ownerMemberName: String = "Family",
    ownerUid: String = "",
    nowDate: LocalDate = LocalDate.now()
  ): List<HouseholdRoutine> {
    val templates = builtInBlueprints()
    val memberIds = members.take(2).map { it.id }
    val memberNames = members.take(2).map { it.name }

    val morning = instantiateFromTemplate(
      template = templates[0],
      assignedMemberIds = memberIds,
      assignedMemberNames = memberNames,
      ownerMemberId = ownerMemberId,
      ownerMemberName = ownerMemberName,
      ownerUid = ownerUid,
      nowDate = nowDate
    ).copy(id = "rtn_starter_morning", pinned = true)

    val dinnerClose = instantiateFromTemplate(
      template = templates[2],
      assignedMemberIds = memberIds,
      assignedMemberNames = memberNames,
      ownerMemberId = ownerMemberId,
      ownerMemberName = ownerMemberName,
      ownerUid = ownerUid,
      nowDate = nowDate
    ).copy(id = "rtn_starter_dinner_close", pinned = true)

    val evening = instantiateFromTemplate(
      template = templates[3],
      assignedMemberIds = memberIds,
      assignedMemberNames = memberNames,
      ownerMemberId = ownerMemberId,
      ownerMemberName = ownerMemberName,
      ownerUid = ownerUid,
      nowDate = nowDate
    ).copy(id = "rtn_starter_evening", pinned = false)

    return listOf(morning, dinnerClose, evening)
  }
}
