package com.example.familyos.domain

import com.example.familyos.model.ChecklistCategory
import com.example.familyos.model.ChecklistItem
import com.example.familyos.model.ChecklistRecurrence
import com.example.familyos.model.ChecklistSection
import com.example.familyos.model.DrillCadence
import com.example.familyos.model.DrillScheduleRule
import com.example.familyos.model.DrillSessionLog
import com.example.familyos.model.EmergencyCategory
import com.example.familyos.model.EmergencyDrillStep
import com.example.familyos.model.EmergencyFlashcard
import com.example.familyos.model.EmergencyKitBucket
import com.example.familyos.model.EmergencyQuizQuestion
import com.example.familyos.model.EmergencyReadinessSnapshot
import com.example.familyos.model.EmergencyRoleAssignment
import com.example.familyos.model.EmergencyScenario
import com.example.familyos.model.EmergencySupplyItem
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FlashcardRating
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HomeSafetyProfile
import com.example.familyos.model.HomeSafetySpot
import com.example.familyos.model.HomeSafetySpotType
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdReadinessSummary
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.MasteryTier
import com.example.familyos.model.MemberMedicalCard
import com.example.familyos.model.MemberReadinessSummary
import com.example.familyos.model.MemberScenarioMastery
import com.example.familyos.model.QuizAttemptRecord
import com.example.familyos.model.SupplyStatus
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Core domain engine for Family Emergency Readiness & Muscle-Memory Training:
 * - Pre-seeded multi-hazard emergency playbooks, flashcards, quizzes, Go-Bag supplies, and Home Blueprint
 * - Spaced-repetition mastery calculation with freshness decay
 * - Supply expiry detection & Shopping List restock builder
 * - Drill schedule & surprise drill window computation
 * - Bidirectional Emergency Checklist generator
 */
object EmergencyReadinessEngine {

  private const val DAY_MS = 24L * 60L * 60L * 1000L
  private const val EXPIRY_WARNING_DAYS = 30L

  fun createStarterSnapshot(
    members: List<FamilyMember> = emptyList(),
    nowMillis: Long = System.currentTimeMillis()
  ): EmergencyReadinessSnapshot {
    val scenarios = seedStarterScenarios(members, nowMillis)
    val flashcards = seedStarterFlashcards(nowMillis)
    val quizzes = seedStarterQuizQuestions()
    val schedules = seedStarterSchedules(scenarios, nowMillis)
    val supplies = seedStarterSupplies()
    val homeProfile = seedStarterHomeProfile()
    val medicalCards = members.map { m ->
      MemberMedicalCard(
        memberId = m.id,
        memberName = m.name,
        role = m.role
      )
    }
    return EmergencyReadinessSnapshot(
      scenarios = scenarios,
      drillLogs = emptyList(),
      flashcards = flashcards,
      quizQuestions = quizzes,
      quizAttempts = emptyList(),
      scheduleRules = schedules,
      supplies = supplies,
      homeProfile = homeProfile,
      medicalCards = medicalCards,
      autoPushSuppliesToShopping = true,
      updatedAtMillis = nowMillis
    )
  }

  fun resolveSupplyStatus(
    item: EmergencySupplyItem,
    today: LocalDate = LocalDate.now()
  ): SupplyStatus {
    if (item.quantityPacked <= 0) return SupplyStatus.MISSING
    if (item.expiryDateIso.isNotBlank()) {
      val parsed = runCatching { LocalDate.parse(item.expiryDateIso.trim()) }.getOrNull()
      if (parsed != null) {
        val daysLeft = ChronoUnit.DAYS.between(today, parsed)
        if (daysLeft < 0) return SupplyStatus.EXPIRED
        if (daysLeft <= EXPIRY_WARNING_DAYS) return SupplyStatus.EXPIRING_SOON
      }
    }
    if (item.quantityPacked < item.quantityTarget) return SupplyStatus.LOW
    return SupplyStatus.READY
  }

  fun daysUntilExpiry(item: EmergencySupplyItem, today: LocalDate = LocalDate.now()): Long? {
    if (item.expiryDateIso.isBlank()) return null
    val parsed = runCatching { LocalDate.parse(item.expiryDateIso.trim()) }.getOrNull() ?: return null
    return ChronoUnit.DAYS.between(today, parsed)
  }

  fun applyFlashcardRating(
    card: EmergencyFlashcard,
    rating: FlashcardRating,
    memberId: String,
    nowMillis: Long = System.currentTimeMillis()
  ): EmergencyFlashcard {
    val nextConfidence = when (rating) {
      FlashcardRating.STILL_LEARNING -> 0
      FlashcardRating.GOT_IT -> (card.confidenceLevel + 1).coerceAtMost(2)
      FlashcardRating.INSTANT_REFLEX -> 2
    }
    val multiplier = when (rating) {
      FlashcardRating.STILL_LEARNING -> 1L
      FlashcardRating.GOT_IT -> (card.reviewCount + 1).coerceAtMost(3).toLong()
      FlashcardRating.INSTANT_REFLEX -> (card.reviewCount + 1).coerceAtMost(4).toLong()
    }
    val nextReview = nowMillis + rating.nextIntervalHours * 3600_000L * multiplier.coerceAtMost(2L)
    return card.copy(
      confidenceLevel = nextConfidence,
      reviewCount = card.reviewCount + 1,
      lastReviewedByMemberId = memberId,
      nextReviewAtMillis = nextReview
    )
  }

  fun computeMemberScenarioMastery(
    member: FamilyMember,
    scenario: EmergencyScenario,
    snapshot: EmergencyReadinessSnapshot,
    nowMillis: Long = System.currentTimeMillis()
  ): MemberScenarioMastery {
    val memberDrills = snapshot.drillLogs.filter {
      it.scenarioId == scenario.id &&
        (it.participantIds.isEmpty() || member.id in it.participantIds)
    }.sortedByDescending { it.completedAtMillis }

    val memberQuizzes = snapshot.quizAttempts.filter {
      it.scenarioId == scenario.id && (it.memberId == member.id || it.memberId.isBlank())
    }
    val quizCorrect = memberQuizzes.sumOf { it.correctCount }
    val quizTotal = memberQuizzes.sumOf { it.totalCount }

    val scenarioCards = snapshot.flashcards.filter { it.scenarioId == scenario.id }
    val reflexCards = scenarioCards.count { it.confidenceLevel >= 2 }
    val knownCards = scenarioCards.count { it.confidenceLevel >= 1 }

    // Drill practice carries the heaviest weight (up to 60 pts) for true muscle memory
    val drillPoints = (memberDrills.size * 22).coerceAtMost(60)
    // Speed bonus if member hit target time (up to 10 pts)
    val bestElapsed = memberDrills.minOfOrNull { it.elapsedSeconds }
    val speedBonus = if (bestElapsed != null && bestElapsed <= scenario.targetDurationSeconds) 10 else if (memberDrills.isNotEmpty()) 5 else 0
    // Quiz accuracy (up to 20 pts)
    val quizPoints = if (quizTotal > 0) ((quizCorrect.toDouble() / quizTotal.toDouble()) * 20.0).roundToInt() else 0
    // Flashcard reflex (up to 10 pts)
    val cardPoints = if (scenarioCards.isNotEmpty()) {
      (((reflexCards * 1.0) + ((knownCards - reflexCards).coerceAtLeast(0) * 0.5)) / scenarioCards.size * 10.0).roundToInt().coerceAtMost(10)
    } else 0

    val rawScore = (drillPoints + speedBonus + quizPoints + cardPoints).coerceIn(0, 100)
    val lastPracticed = maxOf(
      memberDrills.firstOrNull()?.completedAtMillis ?: 0L,
      memberQuizzes.maxOfOrNull { it.completedAtMillis } ?: 0L
    )

    // Gentle freshness decay so muscle memory stays sharp
    val daysSince = if (lastPracticed > 0L) ((nowMillis - lastPracticed) / DAY_MS).coerceAtLeast(0L) else 999L
    val decayedScore = when {
      lastPracticed == 0L -> rawScore
      daysSince > 90L -> (rawScore * 0.65).roundToInt()
      daysSince > 45L -> (rawScore * 0.85).roundToInt()
      else -> rawScore
    }.coerceIn(0, 100)

    val needsRefresh = memberDrills.isEmpty() || daysSince > 45L
    return MemberScenarioMastery(
      memberId = member.id,
      memberName = member.name,
      scenarioId = scenario.id,
      scenarioTitle = scenario.title,
      drillCount = memberDrills.size,
      quizCorrect = quizCorrect,
      quizTotal = quizTotal,
      flashcardReflexCount = reflexCards,
      lastPracticedAtMillis = lastPracticed,
      bestElapsedSeconds = bestElapsed,
      streakCount = memberDrills.size.coerceAtMost(12),
      computedScore = decayedScore,
      tier = MasteryTier.forScore(decayedScore),
      needsRefresh = needsRefresh
    )
  }

  fun computeMemberSummaries(
    members: List<FamilyMember>,
    snapshot: EmergencyReadinessSnapshot,
    nowMillis: Long = System.currentTimeMillis()
  ): List<MemberReadinessSummary> {
    val activeMembers = members.ifEmpty {
      listOf(FamilyMember(id = "household_default", name = "Household", role = "Parent"))
    }
    return activeMembers.map { member ->
      val scores = snapshot.scenarios.map { sc ->
        computeMemberScenarioMastery(member, sc, snapshot, nowMillis)
      }
      val avg = if (scores.isEmpty()) 0 else scores.map { it.computedScore }.average().roundToInt()
      val mastered = scores.count { it.tier == MasteryTier.MUSCLE_MEMORY || it.tier == MasteryTier.CONFIDENT }
      val totalDrills = snapshot.drillLogs.count {
        it.participantIds.isEmpty() || member.id in it.participantIds
      }
      MemberReadinessSummary(
        memberId = member.id,
        memberName = member.name,
        role = member.role,
        overallMasteryScore = avg,
        tier = MasteryTier.forScore(avg),
        masteredScenarioCount = mastered,
        totalScenarioCount = snapshot.scenarios.size,
        totalDrillsCompleted = totalDrills,
        streakCount = computeFamilyStreak(snapshot.drillLogs, nowMillis)
      )
    }.sortedByDescending { it.overallMasteryScore }
  }

  fun computeFamilyStreak(
    logs: List<DrillSessionLog>,
    nowMillis: Long = System.currentTimeMillis()
  ): Int {
    if (logs.isEmpty()) return 0
    val recentSorted = logs.sortedByDescending { it.completedAtMillis }
    // Count consecutive active drill weeks/sessions within 21-day gaps
    var streak = 0
    var anchor = nowMillis
    for (log in recentSorted) {
      val gapDays = ((anchor - log.completedAtMillis) / DAY_MS).coerceAtLeast(0L)
      if (gapDays <= 21L) {
        streak++
        anchor = log.completedAtMillis
      } else {
        break
      }
    }
    return streak
  }

  fun computeReadinessSummary(
    snapshot: EmergencyReadinessSnapshot,
    members: List<FamilyMember>,
    nowMillis: Long = System.currentTimeMillis(),
    today: LocalDate = LocalDate.now()
  ): HouseholdReadinessSummary {
    val memberSummaries = computeMemberSummaries(members, snapshot, nowMillis)
    val drillMuscleScore = if (memberSummaries.isEmpty()) 0
    else memberSummaries.map { it.overallMasteryScore }.average().roundToInt()

    val totalSupplies = snapshot.supplies.size
    val readySupplies = snapshot.supplies.count { resolveSupplyStatus(it, today) == SupplyStatus.READY }
    val missingOrExpiredCount = snapshot.supplies.count { resolveSupplyStatus(it, today).needsRestock }
    val supplyKitScore = if (totalSupplies == 0) 0 else ((readySupplies.toDouble() / totalSupplies) * 100.0).roundToInt()

    val filledSpots = snapshot.homeProfile.spots.count { it.locationDescription.isNotBlank() }
    val targetSpots = snapshot.homeProfile.spots.size.coerceAtLeast(5)
    val addressBonus = if (snapshot.homeProfile.homeAddress.isNotBlank()) 15 else 0
    val outOfAreaBonus = if (snapshot.homeProfile.outOfAreaContactPhone.isNotBlank()) 10 else 0
    val medCardFilled = snapshot.medicalCards.count {
      it.allergies.isNotBlank() || it.bloodType.isNotBlank() || it.primaryDoctorPhone.isNotBlank()
    }
    val medTarget = members.size.coerceAtLeast(1)
    val spotsPart = ((filledSpots.toDouble() / targetSpots) * 55.0).roundToInt().coerceAtMost(55)
    val medPart = ((medCardFilled.toDouble() / medTarget) * 20.0).roundToInt().coerceAtMost(20)
    val homePlanScore = (spotsPart + medPart + addressBonus + outOfAreaBonus).coerceIn(0, 100)

    val overall = ((drillMuscleScore * 0.45) + (supplyKitScore * 0.30) + (homePlanScore * 0.25)).roundToInt().coerceIn(0, 100)
    val overdueDrillsCount = snapshot.scheduleRules.count { rule ->
      rule.notificationsEnabled && rule.nextScheduledAtMillis > 0L && rule.nextScheduledAtMillis < nowMillis
    }
    val dueFlashcardsCount = snapshot.flashcards.count { it.nextReviewAtMillis <= nowMillis }
    val nextRule = snapshot.scheduleRules
      .filter { it.nextScheduledAtMillis > 0L }
      .minByOrNull { it.nextScheduledAtMillis }

    val urgentAlert = when {
      missingOrExpiredCount > 0 -> "$missingOrExpiredCount kit item${if (missingOrExpiredCount == 1) "" else "s"} missing or expiring soon"
      overdueDrillsCount > 0 -> "$overdueDrillsCount scheduled drill${if (overdueDrillsCount == 1) "" else "s"} overdue for practice"
      snapshot.drillLogs.isEmpty() -> "Run your first 2-minute Fire or First-Aid drill to start muscle memory"
      dueFlashcardsCount > 0 -> "$dueFlashcardsCount safety flashcard${if (dueFlashcardsCount == 1) "" else "s"} ready for a 60s reflex check"
      else -> "Household readiness is active — keep practicing monthly!"
    }

    return HouseholdReadinessSummary(
      overallScore = overall,
      drillMuscleScore = drillMuscleScore,
      supplyKitScore = supplyKitScore,
      homePlanScore = homePlanScore,
      readinessTier = MasteryTier.forScore(overall),
      familyStreak = computeFamilyStreak(snapshot.drillLogs, nowMillis),
      totalDrillsRun = snapshot.drillLogs.size,
      overdueDrillsCount = overdueDrillsCount,
      missingOrExpiredSuppliesCount = missingOrExpiredCount,
      dueFlashcardsCount = dueFlashcardsCount,
      nextScheduledRule = nextRule,
      urgentAlertText = urgentAlert
    )
  }

  fun computeNextScheduledMillis(
    cadence: DrillCadence,
    preferredDayOfWeek: Int,
    preferredHour: Int,
    preferredMinute: Int,
    fromNowMillis: Long = System.currentTimeMillis()
  ): Long {
    val zone = ZoneId.systemDefault()
    val nowDt = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(fromNowMillis), zone)
    val dow = DayOfWeek.of(preferredDayOfWeek.coerceIn(1, 7))
    var candidate = nowDt.with(TemporalAdjusters.nextOrSame(dow))
      .withHour(preferredHour.coerceIn(0, 23))
      .withMinute(preferredMinute.coerceIn(0, 59))
      .withSecond(0)
      .withNano(0)
    if (!candidate.isAfter(nowDt)) {
      candidate = candidate.plusDays(cadence.intervalDays.toLong().coerceAtLeast(1L))
    }
    return candidate.atZone(zone).toInstant().toEpochMilli()
  }

  fun buildRestockGroceryItem(
    supply: EmergencySupplyItem,
    addedByMemberName: String = "Safety Hub"
  ): GroceryItem {
    val neededQty = (supply.quantityTarget - supply.quantityPacked).coerceAtLeast(1)
    val reason = when (resolveSupplyStatus(supply)) {
      SupplyStatus.EXPIRED -> "Expired (${supply.expiryDateIso}) • ${supply.bucket.shortLabel}"
      SupplyStatus.EXPIRING_SOON -> "Expiring soon (${supply.expiryDateIso}) • ${supply.bucket.shortLabel}"
      SupplyStatus.MISSING -> "Missing from ${supply.bucket.displayName}"
      else -> "Restock ${supply.bucket.displayName}"
    }
    return GroceryItem(
      id = "emerg_supply_${supply.id}_${System.currentTimeMillis() % 100000}",
      name = "${supply.name} (${supply.bucket.shortLabel})",
      category = InventoryCategory.OTHER,
      quantity = neededQty.toDouble(),
      unit = supply.unit.ifBlank { "pcs" },
      isPurchased = false,
      isManual = true,
      storageLocationName = reason,
      addedByMemberName = addedByMemberName
    )
  }

  fun buildLinkedEmergencyChecklist(
    scenario: EmergencyScenario,
    ownerUid: String = "",
    createdByName: String = "Safety Hub"
  ): HouseholdChecklist {
    val stepsSecId = "sec_steps_${scenario.id.take(12)}"
    val kitSecId = "sec_kit_${scenario.id.take(12)}"
    val stepItems = scenario.steps.sortedBy { it.orderIndex }.mapIndexed { idx, step ->
      ChecklistItem(
        id = UUID.randomUUID().toString(),
        sectionId = stepsSecId,
        title = "${idx + 1}. ${step.title}",
        notes = step.actionInstruction,
        checked = false,
        sortOrder = idx
      )
    }
    val kitItems = scenario.requiredKitTags.mapIndexed { idx, tag ->
      ChecklistItem(
        id = UUID.randomUUID().toString(),
        sectionId = kitSecId,
        title = "Grab & verify: $tag",
        notes = "Required gear for ${scenario.title}",
        checked = false,
        sortOrder = stepItems.size + idx
      )
    }
    val sections = buildList {
      add(
        ChecklistSection(
          id = stepsSecId,
          title = "Action Steps (${scenario.targetDurationSeconds}s target)"
        )
      )
      if (kitItems.isNotEmpty()) {
        add(
          ChecklistSection(
            id = kitSecId,
            title = "Essential Supplies"
          )
        )
      }
    }
    return HouseholdChecklist(
      id = scenario.linkedChecklistId.ifBlank { "emerg_chk_${scenario.id}" },
      title = "Emergency: ${scenario.title}",
      description = "${scenario.summary} • Linked to Safety & Readiness Hub.",
      category = ChecklistCategory.EMERGENCY,
      recurrence = ChecklistRecurrence.MONTHLY,
      sections = sections,
      items = stepItems + kitItems,
      gamificationEnabled = true,
      pointsReward = 30,
      ownerUid = ownerUid,
      createdByName = createdByName
    )
  }

  // ---------------------------------------------------------------------------
  // Starter Pre-Seeded Content (All 5 Core Emergency Pillars)
  // ---------------------------------------------------------------------------

  private fun seedStarterScenarios(
    members: List<FamilyMember>,
    nowMillis: Long
  ): List<EmergencyScenario> {
    val adult1 = members.firstOrNull {
      it.role.contains("Parent", true) || it.role.contains("Adult", true) || it.role.contains("Admin", true)
    } ?: members.firstOrNull()
    val adult2 = members.drop(1).firstOrNull {
      it.role.contains("Parent", true) || it.role.contains("Adult", true)
    } ?: adult1
    val kid1 = members.firstOrNull {
      it.role.contains("Child", true) || it.role.contains("Kid", true) || it.role.contains("Teen", true)
    }

    fun assignRole(tag: String, title: String, kidDesc: String, isKid: Boolean): EmergencyRoleAssignment {
      val picked = if (isKid) kid1 ?: adult2 else if (tag == "SUPPORT") adult2 else adult1
      return EmergencyRoleAssignment(
        roleTag = tag,
        roleTitle = title,
        kidFriendlyDescription = kidDesc,
        assignedMemberId = picked?.id.orEmpty(),
        assignedMemberName = picked?.name.orEmpty(),
        isKidRole = isKid
      )
    }

    return listOf(
      // 1. House Fire, Smoke & Evacuation
      EmergencyScenario(
        id = "sc_fire_evac",
        category = EmergencyCategory.FIRE_EVACUATION,
        title = "House Fire & 2-Minute Escape",
        subtitle = "Nighttime smoke alarm & fast family rally",
        summary = "Practice reacting within 5 seconds of a smoke alarm, checking doors with the back of your hand, staying low under smoke, and completing a headcount outside.",
        targetDurationSeconds = 120,
        difficultyLabel = "Critical Core",
        requiredKitTags = listOf("Flashlight", "Slip-on Shoes by Bed", "Phone / Keys"),
        keyRules = listOf(
          "GET OUT, STAY OUT — never go back inside for toys, phones, or pets.",
          "Feel closed doors with the back of your hand before opening; if hot, use the backup window exit.",
          "Crawl low below smoke where air is cooler and cleaner.",
          "Call emergency services only AFTER reaching the outside meeting spot."
        ),
        steps = listOf(
          EmergencyDrillStep(
            id = "fire_1", orderIndex = 0,
            title = "Yell 'FIRE! GET OUT!' & Wake Everyone",
            actionInstruction = "Shout loudly so every room hears, slip on bedside shoes, and grab a flashlight if within arm's reach.",
            spokenPrompt = "Step one! Shout Fire, get out, right now. Wake everyone up and grab only what is next to your bed.",
            kidCue = "Shout loud like a superhero and get out of bed fast!",
            targetSeconds = 15, assignedRoleTag = "LEAD",
            criticalWarning = "Do not hide in closets or under beds."
          ),
          EmergencyDrillStep(
            id = "fire_2", orderIndex = 1,
            title = "Back-of-Hand Door Heat Check",
            actionInstruction = "Touch the door knob and upper panel with the BACK of your hand. If hot or smoke seeps under, keep it shut and switch to your backup exit.",
            spokenPrompt = "Step two! Check your bedroom door with the back of your hand. Is it cool? Open slowly. If hot, use your second exit.",
            kidCue = "Tap the door with the back of your hand — cool means go, hot means window!",
            targetSeconds = 20, assignedRoleTag = "ALL",
            criticalWarning = "Always use the back of your hand so a hot handle won't lock your grip."
          ),
          EmergencyDrillStep(
            id = "fire_3", orderIndex = 2,
            title = "Stay Low & Exit Quickly",
            actionInstruction = "Drop below waist height to avoid smoke, close doors behind you to slow flames, and move directly to the nearest clear exit.",
            spokenPrompt = "Step three! Get low and go! Crawl or crouch under smoke and head straight out your exit door.",
            kidCue = "Crawl low like a tiger under the smoke and go straight outside!",
            targetSeconds = 35, assignedRoleTag = "ALL"
          ),
          EmergencyDrillStep(
            id = "fire_4", orderIndex = 3,
            title = "Gather at Outside Meeting Spot",
            actionInstruction = "Walk immediately to the family's near meeting spot away from the house and driveway.",
            spokenPrompt = "Step four! Meet at your family's outside meeting spot. Stay together and do not walk back toward the house.",
            kidCue = "Run straight to the family meeting spot and raise your hand!",
            targetSeconds = 25, assignedRoleTag = "KID_HELPER"
          ),
          EmergencyDrillStep(
            id = "fire_5", orderIndex = 4,
            title = "Headcount & Call Emergency Services",
            actionInstruction = "Count every person aloud, dial local emergency services from outside, and recite the street address clearly.",
            spokenPrompt = "Step five! Count every family member aloud. Practice saying your street address clearly for emergency dispatch.",
            kidCue = "Count everyone with your fingers and practice saying your home address!",
            targetSeconds = 25, assignedRoleTag = "LEAD"
          )
        ),
        roleAssignments = listOf(
          assignRole("LEAD", "Escape Captain", "Leads headcount & calls emergency services from outside", false),
          assignRole("SUPPORT", "Child & Room Sweep Helper", "Assists youngest children or elders out the nearest exit", false),
          assignRole("KID_HELPER", "Meeting Spot Scout", "Goes straight to the meeting spot and waves so everyone finds it", true)
        ),
        updatedAtMillis = nowMillis
      ),

      // 2. Medical Crisis, Choking & CPR
      EmergencyScenario(
        id = "sc_medical_choking_cpr",
        category = EmergencyCategory.MEDICAL_FIRST_AID,
        title = "Choking, CPR & Medical Crisis",
        subtitle = "First 90 seconds of airway & emergency response",
        summary = "Drill calm medical triage: recognize silent choking vs. coughing, call emergency services on speakerphone, assign a door greeter for paramedics, and rehearse rescue rhythm.",
        targetDurationSeconds = 95,
        difficultyLabel = "Life-Saving",
        requiredKitTags = listOf("First-Aid Kit", "Family Medical Cards", "EpiPen / Inhaler if prescribed"),
        keyRules = listOf(
          "Educational preparedness drill — ALWAYS dial local emergency services immediately in a real medical emergency.",
          "If a person can cough loudly, encourage coughing. If silent or unable to breathe, act immediately.",
          "Put the phone on SPEAKERPHONE so both hands stay free while listening to the dispatcher.",
          "Unlock the front door and turn on porch lights so paramedics find you fast."
        ),
        steps = listOf(
          EmergencyDrillStep(
            id = "med_1", orderIndex = 0,
            title = "Check Scene & Ask 'Are You Choking?'",
            actionInstruction = "Verify the area is safe. Tap shoulder firmly and ask loudly if they can speak or cough.",
            spokenPrompt = "Step one! Check the scene is safe, tap their shoulder, and ask clearly: Are you okay? Can you speak or cough?",
            kidCue = "Find a grown-up right away and never panic!",
            targetSeconds = 15, assignedRoleTag = "LEAD",
            criticalWarning = "Never perform real abdominal thrusts or chest compressions on a healthy family member during practice—use a pillow or mime the motion."
          ),
          EmergencyDrillStep(
            id = "med_2", orderIndex = 1,
            title = "Call 911 on Speakerphone & Unlock Door",
            actionInstruction = "Assign a specific person by name to call emergency services on speakerphone, recite your address, and unlock the front door.",
            spokenPrompt = "Step two! Point to a helper by name: Call emergency services on speakerphone and unlock the front door for paramedics.",
            kidCue = "Unlock the front door or turn on the porch light if a grown-up asks you!",
            targetSeconds = 20, assignedRoleTag = "KID_HELPER"
          ),
          EmergencyDrillStep(
            id = "med_3", orderIndex = 2,
            title = "Grab First-Aid Kit & Medical Card",
            actionInstruction = "Retrieve the household First-Aid Kit and the person's Medical & Allergy Card (medications, allergies, doctor).",
            spokenPrompt = "Step three! Grab the First-Aid Kit and open the family medical card so allergies and medications are ready.",
            kidCue = "Bring the red First-Aid bag to the grown-up!",
            targetSeconds = 20, assignedRoleTag = "SUPPORT"
          ),
          EmergencyDrillStep(
            id = "med_4", orderIndex = 3,
            title = "Practice Rescue Position & Rhythm (On Pillow)",
            actionInstruction = "Rehearse 5 back blows / abdominal thrust hand placement (or 100–120 BPM hands-only CPR rhythm on a cushion) while following dispatcher guidance.",
            spokenPrompt = "Step four! Practice hand placement on a cushion—never on a real person—at a steady beat of two pushes per second.",
            kidCue = "Stay clear of the helper's arms and watch for the ambulance outside!",
            targetSeconds = 25, assignedRoleTag = "LEAD"
          ),
          EmergencyDrillStep(
            id = "med_5", orderIndex = 4,
            title = "Wave Paramedics Inside & Hand Over Info",
            actionInstruction = "Guide responders directly to the patient and share symptoms, time started, allergies, and medications.",
            spokenPrompt = "Step five! Practice greeting paramedics at the door and clearly sharing what happened and any allergies.",
            kidCue = "Wave at the ambulance from the porch so they spot your house fast!",
            targetSeconds = 15, assignedRoleTag = "KID_HELPER"
          )
        ),
        roleAssignments = listOf(
          assignRole("LEAD", "First Responder Lead", "Assesses responsiveness & follows dispatcher instructions", false),
          assignRole("SUPPORT", "Kit & Medical Card Runner", "Fetches First-Aid kit, EpiPen/meds & allergy card", false),
          assignRole("KID_HELPER", "Porch Light & Greeter", "Turns on front light and helps wave in responders safely", true)
        ),
        updatedAtMillis = nowMillis
      ),

      // 3. Severe Weather, Earthquake & Power Outage
      EmergencyScenario(
        id = "sc_weather_outage",
        category = EmergencyCategory.WEATHER_OUTAGE,
        title = "Earthquake, Storm & Power Outage",
        subtitle = "Drop-Cover-Hold, interior shelter & blackout setup",
        summary = "Build instant reflex for shaking or tornado warnings, move away from windows, verify utilities safely after the threat passes, and activate the Power Outage Bin.",
        targetDurationSeconds = 110,
        difficultyLabel = "Essential",
        requiredKitTags = listOf("Power Outage Bin", "Flashlights & Lantern", "Battery Radio", "Bottled Water"),
        keyRules = listOf(
          "Earthquake: DROP to hands & knees, COVER head/neck under sturdy table, HOLD ON until shaking stops.",
          "Severe Storm / Tornado: Move immediately to the lowest interior room away from windows.",
          "Power Outage: Keep fridge/freezer doors CLOSED and never run generators or grills indoors.",
          "Only shut off gas if you smell rotten eggs or hear hissing."
        ),
        steps = listOf(
          EmergencyDrillStep(
            id = "wx_1", orderIndex = 0,
            title = "Drop, Cover & Hold (or Move to Safe Room)",
            actionInstruction = "Drop low away from glass and heavy shelves, cover your head and neck, and move to your designated interior safe room for storm alerts.",
            spokenPrompt = "Step one! Drop, cover your head and neck, and hold on—or move briskly to your interior safe room away from windows.",
            kidCue = "Turtle shell! Drop down, cover your head, and stay away from windows!",
            targetSeconds = 25, assignedRoleTag = "ALL"
          ),
          EmergencyDrillStep(
            id = "wx_2", orderIndex = 1,
            title = "Account for Everyone & Slip On Sturdy Shoes",
            actionInstruction = "Check every member for injuries and put on closed-toe shoes in case of broken glass or debris.",
            spokenPrompt = "Step two! Call out everyone's name and put on closed-toe shoes to protect feet from glass.",
            kidCue = "Call out 'I'm safe!' and put on your sneakers!",
            targetSeconds = 20, assignedRoleTag = "ALL"
          ),
          EmergencyDrillStep(
            id = "wx_3", orderIndex = 2,
            title = "Deploy Lanterns & Outage Bin (No Candles)",
            actionInstruction = "Retrieve LED flashlights, battery bank, drinking water, and weather radio. Avoid open-flame candles in case of gas leaks.",
            spokenPrompt = "Step three! Grab the Power Outage Bin and turn on battery lanterns. Never light candles until gas lines are confirmed safe.",
            kidCue = "Turn on your kid flashlight and hand out glow sticks!",
            targetSeconds = 25, assignedRoleTag = "KID_HELPER"
          ),
          EmergencyDrillStep(
            id = "wx_4", orderIndex = 3,
            title = "Check Smells/Utilities & Locate Shutoffs",
            actionInstruction = "Sniff for gas odor, inspect electrical panel and water shutoff location, and unplug sensitive electronics.",
            spokenPrompt = "Step four! Check for any gas smell or sparks, confirm where the water and breaker shutoffs are, and unplug big appliances.",
            kidCue = "Tell a grown-up right away if you smell rotten eggs or see water leaking!",
            targetSeconds = 20, assignedRoleTag = "LEAD"
          ),
          EmergencyDrillStep(
            id = "wx_5", orderIndex = 4,
            title = "Send One Short Check-In Text",
            actionInstruction = "Text your out-of-area emergency contact ('All safe at home')—texts get through when voice calls jam—and switch phones to Low Power Mode.",
            spokenPrompt = "Step five! Switch phones to low power mode and send one short text to your out-of-area family contact.",
            kidCue = "Stay calm together in the safe room and keep tablets charged!",
            targetSeconds = 20, assignedRoleTag = "SUPPORT"
          )
        ),
        roleAssignments = listOf(
          assignRole("LEAD", "Utility & Shelter Captain", "Checks home safety, gas smell & weather alerts", false),
          assignRole("SUPPORT", "Comms & Water Lead", "Handles out-of-area check-in text & drinking water", false),
          assignRole("KID_HELPER", "Light & Comfort Buddy", "Hands out flashlights, blankets & keeps pets calm", true)
        ),
        updatedAtMillis = nowMillis
      ),

      // 4. Home Intrusion, Lockdown & Missing Child
      EmergencyScenario(
        id = "sc_intrusion_lockdown",
        category = EmergencyCategory.INTRUSION_LOCKDOWN,
        title = "Safety Lockdown & Missing Child",
        subtitle = "Quiet safe-room protocol & instant 60-second child search",
        summary = "Practice two critical family security drills: (A) quiet safe-room lockdown with phones silenced, and (B) immediate high-risk spot check + emergency call if a child goes missing.",
        targetDurationSeconds = 100,
        difficultyLabel = "High Priority",
        requiredKitTags = listOf("Charged Phone", "Door Lock / Wedge", "Recent Child Photo on Phone"),
        keyRules = listOf(
          "Code Word: Agree on a calm family safety word that signals 'move to the safe room quietly right now'.",
          "Missing Child Rule #1: Check water hazards, cars/trunks, closets, and appliances FIRST (within 60 seconds), then call 911 immediately.",
          "Never confront an intruder—lock, barricade, silence devices, and stay on the line with dispatch."
        ),
        steps = listOf(
          EmergencyDrillStep(
            id = "sec_1", orderIndex = 0,
            title = "Use Family Code Word & Move Silently",
            actionInstruction = "Speak the family safety code word calmly. Gather everyone into the lockable interior safe room or exit away from danger.",
            spokenPrompt = "Step one! Practice hearing the family safety word and moving quickly and silently to your designated safe room.",
            kidCue = "Play 'quiet ninja' — zero talking, follow the grown-up fast!",
            targetSeconds = 20, assignedRoleTag = "ALL"
          ),
          EmergencyDrillStep(
            id = "sec_2", orderIndex = 1,
            title = "Lock, Barricade & Silence All Phones",
            actionInstruction = "Lock the door, place a heavy object or wedge against it, turn off room lights, and switch every phone/tablet to silent.",
            spokenPrompt = "Step two! Lock the door, turn off lights, silence all screens and ringers, and stay low away from windows.",
            kidCue = "Sit quietly behind the bed or sofa and keep voices whispered!",
            targetSeconds = 20, assignedRoleTag = "LEAD"
          ),
          EmergencyDrillStep(
            id = "sec_3", orderIndex = 2,
            title = "Call or Text Emergency Services Quietly",
            actionInstruction = "Contact emergency services, state your address, number of people inside, and stay hidden until uniformed officers confirm all-clear.",
            spokenPrompt = "Step three! Practice whispering your home address clearly so dispatch knows exactly where your family is.",
            kidCue = "Stay still and quiet until a parent says the safe all-clear word!",
            targetSeconds = 20, assignedRoleTag = "LEAD"
          ),
          EmergencyDrillStep(
            id = "sec_4", orderIndex = 3,
            title = "Missing Child: 60-Second High-Risk Sweep",
            actionInstruction = "If a child is unaccounted for, split immediately to check pools/tubs, parked cars/trunks, closets, and under beds before searching outside.",
            spokenPrompt = "Step four! Missing child drill: Check high-risk hiding spots first—water, cars, closets, and tight spaces—in sixty seconds.",
            kidCue = "Never hide inside car trunks, washers, or closed chests during hide-and-seek!",
            targetSeconds = 25, assignedRoleTag = "SUPPORT"
          ),
          EmergencyDrillStep(
            id = "sec_5", orderIndex = 4,
            title = "Call 911 & Share Outfit + Photo",
            actionInstruction = "Do not wait—call emergency services immediately with the child's exact outfit description and most recent photo ready.",
            spokenPrompt = "Step five! Verify you can describe what each child is wearing today and pull up a recent photo immediately.",
            kidCue = "Practice saying your full name and your parent's phone number out loud!",
            targetSeconds = 15, assignedRoleTag = "ALL"
          )
        ),
        roleAssignments = listOf(
          assignRole("LEAD", "Safe-Room & Dispatch Lead", "Locks door, silences phones & contacts authorities", false),
          assignRole("SUPPORT", "High-Risk Sweep Partner", "Executes immediate indoor/car/yard check if a child is missing", false),
          assignRole("KID_HELPER", "Quiet Ninja & Recall Star", "Practices silent listening & reciting parent's name/number", true)
        ),
        updatedAtMillis = nowMillis
      ),

      // 5. Travel, Car Breakdown & Getting Lost Away From Home
      EmergencyScenario(
        id = "sc_travel_lost",
        category = EmergencyCategory.TRAVEL_LOST,
        title = "Car Breakdown & Lost Away From Home",
        subtitle = "Roadside safety & kid 'Freeze & Find a Helper' reflex",
        summary = "Train kids exactly what to do if separated at a mall, park, or airport—and drill safe roadside car breakdown habits so everyone stays visible and out of traffic.",
        targetDurationSeconds = 95,
        difficultyLabel = "Everyday Essential",
        requiredKitTags = listOf("Car Emergency Kit", "Reflective Triangles / Vest", "Jumper Pack", "Water & Blanket"),
        keyRules = listOf(
          "Lost Child Rule: FREEZE in place, SHOUT parent's real first & last name, and ask a uniformed worker or a parent with kids for help.",
          "Roadside Breakdown: Pull completely off the lane, hazard lights ON, exit only on the non-traffic side, stay behind the guardrail.",
          "Never leave with a stranger who says 'Your mom sent me' unless they know your family secret password."
        ),
        steps = listOf(
          EmergencyDrillStep(
            id = "trv_1", orderIndex = 0,
            title = "Kid Separation: FREEZE & Look Around",
            actionInstruction = "If separated in a crowded place, stop walking immediately so parents can retrace their steps to find you.",
            spokenPrompt = "Step one! If you can't see your parent at a store or park, FREEZE right where you are—do not wander to the parking lot!",
            kidCue = "Plant your feet like a tree! Never walk into a parking lot alone!",
            targetSeconds = 15, assignedRoleTag = "KID_HELPER"
          ),
          EmergencyDrillStep(
            id = "trv_2", orderIndex = 1,
            title = "Find a 'Safe Helper' & Recite Info",
            actionInstruction = "Look for a store employee with a name badge, security officer, or a parent with children. Recite your parent's real name and phone number.",
            spokenPrompt = "Step two! Practice saying your parent's real first and last name and phone number clearly to a store helper.",
            kidCue = "Say: 'I am lost. Please call my parent at...' — practice saying the number now!",
            targetSeconds = 25, assignedRoleTag = "KID_HELPER"
          ),
          EmergencyDrillStep(
            id = "trv_3", orderIndex = 2,
            title = "Car Breakdown: Pull Off & Hazards ON",
            actionInstruction = "Steer smoothly onto the right shoulder as far from traffic as possible, engage parking brake, and turn on hazard flashers immediately.",
            spokenPrompt = "Step three! Roadside drill: Turn on hazard flashers immediately, pull far off the road, and keep seatbelts on until checking traffic.",
            kidCue = "Stay buckled in your seat until a grown-up tells you which door is safe!",
            targetSeconds = 20, assignedRoleTag = "LEAD"
          ),
          EmergencyDrillStep(
            id = "trv_4", orderIndex = 3,
            title = "Exit Away From Traffic & Move Behind Guardrail",
            actionInstruction = "Everyone exits ONLY through the passenger-side doors away from moving cars and stands well behind the guardrail.",
            spokenPrompt = "Step four! Always exit on the side away from traffic and wait safely behind the guardrail—never stand behind the bumper.",
            kidCue = "Climb out the grassy side away from cars and hold hands!",
            targetSeconds = 20, assignedRoleTag = "ALL"
          ),
          EmergencyDrillStep(
            id = "trv_5", orderIndex = 4,
            title = "Set Visibility & Share Exact Milepost/GPS",
            actionInstruction = "Place reflective triangle if safe, grab water/blanket from the Car Kit, and call roadside assistance or 911 with highway/milepost info.",
            spokenPrompt = "Step five! Grab the Car Emergency Kit, check your highway exit or mile marker, and call for roadside help.",
            kidCue = "Stay back from the road and put on a warm jacket or vest!",
            targetSeconds = 15, assignedRoleTag = "SUPPORT"
          )
        ),
        roleAssignments = listOf(
          assignRole("LEAD", "Driver & Traffic Safety Lead", "Activates hazards, assesses traffic & directs safe exit side", false),
          assignRole("SUPPORT", "Car Kit & Location Lead", "Pulls jackets/water from trunk & shares GPS location", false),
          assignRole("KID_HELPER", "Freeze & Phone-Number Pro", "Masters 'Freeze + Safe Helper' & recites parent's phone number", true)
        ),
        updatedAtMillis = nowMillis
      )
    )
  }

  private fun seedStarterFlashcards(nowMillis: Long): List<EmergencyFlashcard> = listOf(
    EmergencyFlashcard(
      id = "fc_1", scenarioId = "sc_fire_evac", category = EmergencyCategory.FIRE_EVACUATION,
      prompt = "The smoke alarm goes off at night and your bedroom door is closed. How should you test the door before opening it?",
      answer = "Touch the upper door and knob with the BACK of your hand. If it is hot or smoke enters underneath, keep it closed and use your backup window exit.",
      kidHint = "Use the back of your hand—like a gentle knuckle tap!",
      nextReviewAtMillis = nowMillis
    ),
    EmergencyFlashcard(
      id = "fc_2", scenarioId = "sc_fire_evac", category = EmergencyCategory.FIRE_EVACUATION,
      prompt = "You escaped a house fire and realize your favorite backpack or pet is still inside. What do you do?",
      answer = "STAY OUTSIDE at the meeting spot. Never re-enter a burning building—tell firefighters immediately when they arrive.",
      kidHint = "Get out, stay out! Firefighters have the special gear.",
      nextReviewAtMillis = nowMillis
    ),
    EmergencyFlashcard(
      id = "fc_3", scenarioId = "sc_fire_evac", category = EmergencyCategory.FIRE_EVACUATION,
      prompt = "Why do we crawl low during a house fire?",
      answer = "Hot toxic smoke and gases rise toward the ceiling. Cleaner, cooler air stays near the floor.",
      kidHint = "Crawl low like a tiger to breathe the clean floor air!",
      nextReviewAtMillis = nowMillis
    ),
    EmergencyFlashcard(
      id = "fc_4", scenarioId = "sc_medical_choking_cpr", category = EmergencyCategory.MEDICAL_FIRST_AID,
      prompt = "Someone at the dinner table is coughing loudly and forcefully. Should you hit their back right away?",
      answer = "No—strong coughing means air is still moving. Stay beside them and encourage coughing. Act immediately if they turn silent, clutch their throat, or cannot breathe.",
      kidHint = "Loud cough = encourage coughing. Silent = get help fast!",
      nextReviewAtMillis = nowMillis
    ),
    EmergencyFlashcard(
      id = "fc_5", scenarioId = "sc_medical_choking_cpr", category = EmergencyCategory.MEDICAL_FIRST_AID,
      prompt = "Why should you put your phone on SPEAKERPHONE when calling emergency services during a medical crisis?",
      answer = "Speakerphone keeps both hands free to render first aid while the dispatcher coaches you step-by-step.",
      kidHint = "Hands-free lets grown-ups help and listen at the same time!",
      nextReviewAtMillis = nowMillis
    ),
    EmergencyFlashcard(
      id = "fc_6", scenarioId = "sc_medical_choking_cpr", category = EmergencyCategory.MEDICAL_FIRST_AID,
      prompt = "What simple house task can a child or helper do right after 911 is called?",
      answer = "Unlock the front door, turn on the outside porch light, and secure pets so paramedics can walk straight in.",
      kidHint = "Porch light ON + front door unlocked = faster paramedics!",
      nextReviewAtMillis = nowMillis
    ),
    EmergencyFlashcard(
      id = "fc_7", scenarioId = "sc_weather_outage", category = EmergencyCategory.WEATHER_OUTAGE,
      prompt = "You smell rotten eggs near the stove after an earthquake or storm. What must you NOT touch?",
      answer = "Do NOT flip light switches, light matches/candles, or use appliances (sparks can ignite gas). Leave immediately and call emergency services from outside.",
      kidHint = "Rotten egg smell = no switches, no candles, walk outside!",
      nextReviewAtMillis = nowMillis
    ),
    EmergencyFlashcard(
      id = "fc_8", scenarioId = "sc_weather_outage", category = EmergencyCategory.WEATHER_OUTAGE,
      prompt = "What are the 3 magic words when an earthquake starts indoors?",
      answer = "DROP (to hands and knees), COVER (head and neck under a sturdy table away from glass), HOLD ON until shaking stops.",
      kidHint = "Drop, Cover, Hold On — like a turtle in a shell!",
      nextReviewAtMillis = nowMillis
    ),
    EmergencyFlashcard(
      id = "fc_9", scenarioId = "sc_weather_outage", category = EmergencyCategory.WEATHER_OUTAGE,
      prompt = "During a power outage or disaster, why is a short TEXT message better than calling family?",
      answer = "Text messages use tiny bandwidth and queue automatically when cell networks are overloaded, while also saving phone battery.",
      kidHint = "Short text saves battery and gets through busy lines!",
      nextReviewAtMillis = nowMillis
    ),
    EmergencyFlashcard(
      id = "fc_10", scenarioId = "sc_intrusion_lockdown", category = EmergencyCategory.INTRUSION_LOCKDOWN,
      prompt = "If a young child suddenly goes missing at home, what spots must adults check in the FIRST 60 seconds?",
      answer = "High-risk hazards first: pools/tubs/water, parked cars & trunks, appliances, closets, and under beds—then call 911 immediately.",
      kidHint = "Never hide inside car trunks or washing machines!",
      nextReviewAtMillis = nowMillis
    ),
    EmergencyFlashcard(
      id = "fc_11", scenarioId = "sc_intrusion_lockdown", category = EmergencyCategory.INTRUSION_LOCKDOWN,
      prompt = "During a home safety lockdown, what 3 steps make your safe room harder to detect?",
      answer = "Lock & barricade the door, turn OFF lights, and switch every phone/tablet to complete SILENT mode.",
      kidHint = "Locked door, lights off, silent mode!",
      nextReviewAtMillis = nowMillis
    ),
    EmergencyFlashcard(
      id = "fc_12", scenarioId = "sc_travel_lost", category = EmergencyCategory.TRAVEL_LOST,
      prompt = "You get separated from your parent at a busy store or park. What is the VERY FIRST thing to do?",
      answer = "FREEZE in place (never walk into the parking lot), shout your parent's real name, and ask a uniformed store worker or a parent with kids for help.",
      kidHint = "Freeze like a tree + find a worker with a name badge!",
      nextReviewAtMillis = nowMillis
    ),
    EmergencyFlashcard(
      id = "fc_13", scenarioId = "sc_travel_lost", category = EmergencyCategory.TRAVEL_LOST,
      prompt = "Your family car breaks down on a busy highway. Which side of the car should everyone exit from?",
      answer = "ONLY the side away from moving traffic (usually the passenger/grassy side), then wait together behind the guardrail.",
      kidHint = "Exit on the grassy side, never the car-traffic side!",
      nextReviewAtMillis = nowMillis
    ),
    EmergencyFlashcard(
      id = "fc_14", scenarioId = "sc_travel_lost", category = EmergencyCategory.TRAVEL_LOST,
      prompt = "A stranger at school pickup says 'Your parent asked me to drive you home.' What do you do?",
      answer = "Ask for the family secret password. If they don't know it, say NO loudly, back away, and go straight to a teacher or front office.",
      kidHint = "No secret password = NO ride! Go straight to a teacher.",
      nextReviewAtMillis = nowMillis
    )
  )

  private fun seedStarterQuizQuestions(): List<EmergencyQuizQuestion> = listOf(
    EmergencyQuizQuestion(
      id = "qz_1", scenarioId = "sc_fire_evac", category = EmergencyCategory.FIRE_EVACUATION,
      question = "You hear the smoke alarm and your bedroom door feels HOT to the back of your hand. What should you do?",
      options = listOf(
        "Open it quickly and run down the hall",
        "Keep it closed, seal gaps if needed, and use your backup exit",
        "Hide in the closet until firefighters arrive",
        "Look for your phone charger first"
      ),
      correctIndex = 1,
      explanation = "A hot door means active fire or superheated smoke is right outside. Keep the door closed to block smoke and use your secondary exit."
    ),
    EmergencyQuizQuestion(
      id = "qz_2", scenarioId = "sc_fire_evac", category = EmergencyCategory.FIRE_EVACUATION,
      question = "When should you dial emergency services during a house fire?",
      options = listOf(
        "Before getting out of bed",
        "While searching for shoes in the hallway",
        "Once everyone is safely outside at the family meeting spot",
        "After trying to pack suitcases"
      ),
      correctIndex = 2,
      explanation = "Every second counts inside a burning home. Evacuate immediately first, then call from outside."
    ),
    EmergencyQuizQuestion(
      id = "qz_3", scenarioId = "sc_medical_choking_cpr", category = EmergencyCategory.MEDICAL_FIRST_AID,
      question = "Which sign means a choking person needs IMMEDIATE help (not just encouragement to cough)?",
      options = listOf(
        "They are coughing loudly",
        "They can still shout 'I'm okay'",
        "They are silent, cannot breathe/speak, or clutching their throat",
        "They are asking for water"
      ),
      correctIndex = 2,
      explanation = "Silent choking indicates a complete airway blockage requiring immediate emergency action and calling 911."
    ),
    EmergencyQuizQuestion(
      id = "qz_4", scenarioId = "sc_medical_choking_cpr", category = EmergencyCategory.MEDICAL_FIRST_AID,
      question = "What is the recommended hands-only CPR compression rhythm (beats per minute)?",
      options = listOf(
        "40–50 beats per minute",
        "100–120 beats per minute (about 2 per second)",
        "200 beats per minute",
        "1 push every 5 seconds"
      ),
      correctIndex = 1,
      explanation = "Push hard and fast in the center of the chest at 100–120 beats per minute (matching the beat of 'Stayin' Alive')."
    ),
    EmergencyQuizQuestion(
      id = "qz_5", scenarioId = "sc_weather_outage", category = EmergencyCategory.WEATHER_OUTAGE,
      question = "During a blackout, why should you use battery LED lanterns instead of candles?",
      options = listOf(
        "Candles are too bright",
        "Open flames can ignite hidden gas leaks or tip over",
        "Lanterns heat up the room",
        "Candles drain phone batteries"
      ),
      correctIndex = 1,
      explanation = "After storms or quakes, unnoticed gas leaks can cause an explosion if exposed to candle flames, and unattended candles cause house fires."
    ),
    EmergencyQuizQuestion(
      id = "qz_6", scenarioId = "sc_weather_outage", category = EmergencyCategory.WEATHER_OUTAGE,
      question = "Where is the safest place inside your home during a severe tornado warning?",
      options = listOf(
        "Next to a large living room window to watch the sky",
        "In the garage inside a parked car",
        "An interior lowest-floor room or hallway away from windows",
        "On the top floor balcony"
      ),
      correctIndex = 2,
      explanation = "Put as many walls as possible between yourself and flying glass or debris on the lowest interior level."
    ),
    EmergencyQuizQuestion(
      id = "qz_7", scenarioId = "sc_intrusion_lockdown", category = EmergencyCategory.INTRUSION_LOCKDOWN,
      question = "If a small child goes missing at home, what is the FIRST priority?",
      options = listOf(
        "Wait 15 minutes to see if they come back",
        "Check high-risk hazards (water, cars, closets) in 60 seconds and call 911 immediately",
        "Post on social media before searching",
        "Drive around the block alone"
      ),
      correctIndex = 1,
      explanation = "Immediate 60-second checks of water, cars, and tight hiding spots followed by an immediate 911 call save lives."
    ),
    EmergencyQuizQuestion(
      id = "qz_8", scenarioId = "sc_intrusion_lockdown", category = EmergencyCategory.INTRUSION_LOCKDOWN,
      question = "When sheltering in a safe room during a lockdown, what should you do with phones and tablets?",
      options = listOf(
        "Turn volume to maximum",
        "Switch all devices to silent/vibrate-off and dim screens",
        "Play music to stay calm",
        "Leave them in another room"
      ),
      correctIndex = 1,
      explanation = "Silencing ringers and dimming screens keeps your location concealed while still letting one parent quietly reach emergency services."
    ),
    EmergencyQuizQuestion(
      id = "qz_9", scenarioId = "sc_travel_lost", category = EmergencyCategory.TRAVEL_LOST,
      question = "If a child gets separated from parents at a big grocery store, who is the BEST person to ask for help?",
      options = listOf(
        "Walk out to the parking lot to look for the family car",
        "A uniformed store employee/cashier or a parent with kids",
        "Anyone who offers candy near the exit",
        "Hide behind a shelf and stay silent forever"
      ),
      correctIndex = 1,
      explanation = "Uniformed employees and parents with kids are statistically the safest helpers, and staying inside prevents parking lot danger."
    ),
    EmergencyQuizQuestion(
      id = "qz_10", scenarioId = "sc_travel_lost", category = EmergencyCategory.TRAVEL_LOST,
      question = "After pulling off the highway during a car breakdown, where should passengers wait?",
      options = listOf(
        "Standing directly behind the open trunk",
        "Sitting on the traffic-side bumper",
        "Exiting away from traffic and waiting behind the guardrail",
        "Walking down the highway lane"
      ),
      correctIndex = 2,
      explanation = "Secondary collisions on highway shoulders are dangerous. Exit away from traffic and move behind a barrier whenever possible."
    )
  )

  private fun seedStarterSchedules(
    scenarios: List<EmergencyScenario>,
    nowMillis: Long
  ): List<DrillScheduleRule> {
    return listOf(
      DrillScheduleRule(
        id = "sched_fire",
        scenarioId = "sc_fire_evac",
        scenarioTitle = scenarios.firstOrNull { it.id == "sc_fire_evac" }?.title ?: "House Fire & 2-Minute Escape",
        cadence = DrillCadence.MONTHLY,
        preferredDayOfWeek = 6,
        preferredHour = 10,
        preferredMinute = 0,
        surpriseEnabled = true,
        surpriseWindowStartHour = 10,
        surpriseWindowEndHour = 16,
        nextScheduledAtMillis = computeNextScheduledMillis(DrillCadence.MONTHLY, 6, 10, 0, nowMillis),
        notificationsEnabled = true
      ),
      DrillScheduleRule(
        id = "sched_med",
        scenarioId = "sc_medical_choking_cpr",
        scenarioTitle = scenarios.firstOrNull { it.id == "sc_medical_choking_cpr" }?.title ?: "Choking, CPR & Medical Crisis",
        cadence = DrillCadence.QUARTERLY,
        preferredDayOfWeek = 7,
        preferredHour = 11,
        preferredMinute = 0,
        surpriseEnabled = false,
        nextScheduledAtMillis = computeNextScheduledMillis(DrillCadence.QUARTERLY, 7, 11, 0, nowMillis),
        notificationsEnabled = true
      ),
      DrillScheduleRule(
        id = "sched_weather",
        scenarioId = "sc_weather_outage",
        scenarioTitle = scenarios.firstOrNull { it.id == "sc_weather_outage" }?.title ?: "Earthquake, Storm & Power Outage",
        cadence = DrillCadence.QUARTERLY,
        preferredDayOfWeek = 6,
        preferredHour = 14,
        preferredMinute = 0,
        surpriseEnabled = true,
        surpriseWindowStartHour = 11,
        surpriseWindowEndHour = 17,
        nextScheduledAtMillis = computeNextScheduledMillis(DrillCadence.QUARTERLY, 6, 14, 0, nowMillis),
        notificationsEnabled = true
      )
    )
  }

  private fun seedStarterSupplies(): List<EmergencySupplyItem> {
    val soonExpiry = LocalDate.now().plusDays(18).toString()
    val futureExpiry = LocalDate.now().plusMonths(10).toString()
    val longExpiry = LocalDate.now().plusMonths(18).toString()
    return listOf(
      EmergencySupplyItem(
        id = "sup_water", bucket = EmergencyKitBucket.GO_BAG,
        name = "Drinking Water (1 Gal / Person / Day)", quantityTarget = 6, quantityPacked = 4,
        unit = "gal", expiryDateIso = soonExpiry, locationNote = "Hallway closet bottom shelf", isEssential = true
      ),
      EmergencySupplyItem(
        id = "sup_docs", bucket = EmergencyKitBucket.GO_BAG,
        name = "Waterproof Document Pouch (IDs & Insurance Copies)", quantityTarget = 1, quantityPacked = 1,
        unit = "pouch", locationNote = "Go-Bag front zip", isEssential = true
      ),
      EmergencySupplyItem(
        id = "sup_cash", bucket = EmergencyKitBucket.GO_BAG,
        name = "Emergency Small Bills Cash", quantityTarget = 1, quantityPacked = 0,
        unit = "envelope", locationNote = "Go-Bag inner pocket", isEssential = true
      ),
      EmergencySupplyItem(
        id = "sup_bandages", bucket = EmergencyKitBucket.FIRST_AID,
        name = "Assorted Sterile Bandages & Gauze Pads", quantityTarget = 2, quantityPacked = 2,
        unit = "boxes", expiryDateIso = longExpiry, locationNote = "Kitchen utility cabinet", isEssential = true
      ),
      EmergencySupplyItem(
        id = "sup_antiseptic", bucket = EmergencyKitBucket.FIRST_AID,
        name = "Antiseptic Wipes & Antibiotic Ointment", quantityTarget = 2, quantityPacked = 1,
        unit = "packs", expiryDateIso = soonExpiry, locationNote = "First-Aid Red Bag", isEssential = true
      ),
      EmergencySupplyItem(
        id = "sup_meds", bucket = EmergencyKitBucket.FIRST_AID,
        name = "Pain Reliever, Antihistamine & Fever Meds", quantityTarget = 2, quantityPacked = 2,
        unit = "bottles", expiryDateIso = futureExpiry, locationNote = "First-Aid Red Bag", isEssential = true
      ),
      EmergencySupplyItem(
        id = "sup_flashlight", bucket = EmergencyKitBucket.POWER_OUTAGE,
        name = "LED Flashlights + Spare AA/AAA Batteries", quantityTarget = 3, quantityPacked = 3,
        unit = "sets", expiryDateIso = longExpiry, locationNote = "Outage bin + master bedroom", isEssential = true
      ),
      EmergencySupplyItem(
        id = "sup_powerbank", bucket = EmergencyKitBucket.POWER_OUTAGE,
        name = "20,000mAh Charged Power Bank & Cables", quantityTarget = 1, quantityPacked = 1,
        unit = "pack", locationNote = "Entryway charging drawer", isEssential = true
      ),
      EmergencySupplyItem(
        id = "sup_car_jumper", bucket = EmergencyKitBucket.CAR_KIT,
        name = "Jump Starter, Reflective Triangles & Warm Blanket", quantityTarget = 1, quantityPacked = 1,
        unit = "kit", locationNote = "Car trunk side compartment", isEssential = true
      ),
      EmergencySupplyItem(
        id = "sup_kid_snacks", bucket = EmergencyKitBucket.PET_KID_KIT,
        name = "Non-Perishable Kid Snacks & Comfort Toy", quantityTarget = 4, quantityPacked = 2,
        unit = "packs", expiryDateIso = futureExpiry, locationNote = "Kids Go-Bag pouch", isEssential = false
      )
    )
  }

  private fun seedStarterHomeProfile(): HomeSafetyProfile = HomeSafetyProfile(
    emergencyNumber = "911",
    poisonControlNumber = "1-800-222-1222",
    spots = listOf(
      HomeSafetySpot(
        id = "spot_water", type = HomeSafetySpotType.WATER_SHUTOFF,
        label = "Main Water Valve",
        locationDescription = "",
        instructions = "Turn handle clockwise (or 90° perpendicular to pipe) to stop flooding."
      ),
      HomeSafetySpot(
        id = "spot_gas", type = HomeSafetySpotType.GAS_SHUTOFF,
        label = "Main Gas Shutoff",
        locationDescription = "",
        instructions = "Only shut off if you smell gas or hear hissing. Use wrench to turn valve 90° across pipe."
      ),
      HomeSafetySpot(
        id = "spot_breaker", type = HomeSafetySpotType.BREAKER_PANEL,
        label = "Electrical Breaker Box",
        locationDescription = "",
        instructions = "Switch individual circuits OFF first, then flip the MAIN breaker OFF."
      ),
      HomeSafetySpot(
        id = "spot_extinguisher", type = HomeSafetySpotType.FIRE_EXTINGUISHER,
        label = "Kitchen ABC Fire Extinguisher",
        locationDescription = "",
        instructions = "Remember PASS: Pull pin, Aim at base of fire, Squeeze lever, Sweep side to side."
      ),
      HomeSafetySpot(
        id = "spot_exit_primary", type = HomeSafetySpotType.PRIMARY_EXIT,
        label = "Primary Exit (Front / Main Door)",
        locationDescription = "",
        instructions = "Keep hallway clear of shoes and bags at all times."
      ),
      HomeSafetySpot(
        id = "spot_exit_secondary", type = HomeSafetySpotType.SECONDARY_EXIT,
        label = "Backup Exit (Back Door / Escape Window)",
        locationDescription = "",
        instructions = "Practice unlatching screen or placing escape ladder."
      ),
      HomeSafetySpot(
        id = "spot_meet_near", type = HomeSafetySpotType.MEETING_SPOT_NEAR,
        label = "Outside Meeting Spot (Mailbox / Big Tree)",
        locationDescription = "",
        instructions = "Everyone gathers here immediately after evacuating so we can count heads."
      ),
      HomeSafetySpot(
        id = "spot_meet_far", type = HomeSafetySpotType.MEETING_SPOT_FAR,
        label = "Backup Neighborhood Spot",
        locationDescription = "",
        instructions = "Use if our street is blocked (e.g., school parking lot or neighbor's house)."
      )
    )
  )
}
