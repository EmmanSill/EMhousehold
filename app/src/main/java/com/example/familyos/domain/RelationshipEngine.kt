package com.example.familyos.domain

import com.example.familyos.model.CareChannel
import com.example.familyos.model.CheckInFrequency
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.GiftStatus
import com.example.familyos.model.MilestoneType
import com.example.familyos.model.RelationshipCategory
import com.example.familyos.model.RelationshipLink
import com.example.familyos.model.RelationshipMilestone
import com.example.familyos.model.RelationshipPerson
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

data class UpcomingRelationshipDate(
  val id: String,
  val title: String,
  val personId: String,
  val personName: String,
  val milestoneType: MilestoneType,
  val originalDateString: String,
  val nextOccurrenceDateString: String,
  val daysUntil: Int,
  val yearsCount: Int? = null,
  val notes: String = "",
  val preferredCareChannel: CareChannel = CareChannel.WHATSAPP,
  val recommendedActions: List<CareChannel> = emptyList(),
  val includeGift: Boolean = true,
  val giftStatus: GiftStatus = GiftStatus.NONE,
  val personGiftPercent: Double = 0.0,
  val personYearlyGiftsCount: Int = 1,
  val personAnnualGiftCents: Int = 0,
  val perGiftAmountCents: Int = 0,
  val giftIdeas: String = "",
  val phone: String = "",
  val whatsappNumber: String = "",
  val email: String = "",
  val instagramHandle: String = "",
  val isExternalContact: Boolean = false,
  val milestoneId: String? = null
)

data class PersonGiftAllocation(
  val targetId: String,
  val isExternalContact: Boolean,
  val displayName: String,
  val category: RelationshipCategory,
  val avatarColorHex: String,
  val giftEligible: Boolean,
  val sharePercent: Double,
  val yearlyGiftsCount: Int,
  val annualGiftAllowanceCents: Int,
  val perGiftAmountCents: Int,
  val giftIdeas: String,
  val giftStatus: GiftStatus
)

data class GiftBudgetPlan(
  val annualBudgetCents: Int,
  val totalAllocatedPercent: Double,
  val unallocatedPercent: Double,
  val totalGiftsThisYear: Int,
  val totalAllocatedCents: Int,
  val unallocatedCents: Int,
  val isBalancedExact: Boolean,
  val isOverAllocated: Boolean,
  val allocations: List<PersonGiftAllocation>
)

data class OverdueCheckInAlert(
  val id: String,
  val targetId: String,
  val isExternalContact: Boolean,
  val displayName: String,
  val roleOrCategoryLabel: String,
  val frequency: CheckInFrequency,
  val daysSinceLastContact: Int,
  val daysOverdue: Int,
  val lastContactedAt: Long,
  val phone: String = ""
)

data class ResolvedRelationshipLink(
  val link: RelationshipLink,
  val otherPersonId: String,
  val otherPersonName: String,
  val displayRelation: String,
  val isOutgoing: Boolean
)

data class FamilyTreeNode(
  val person: RelationshipPerson,
  val computedGeneration: Int,
  val generationLabel: String,
  val connections: List<ResolvedRelationshipLink>
)

data class GenerationGroup(
  val generationIndex: Int,
  val label: String,
  val nodes: List<FamilyTreeNode>
)

data class RelationshipHealthSummary(
  val totalPeople: Int,
  val immediateCount: Int,
  val extendedCount: Int,
  val externalContactCount: Int,
  val emergencyContactCount: Int,
  val overdueCount: Int,
  val upcomingDatesCount: Int,
  val averageBondHealth: Double
)

object RelationshipEngine {

  private const val MILLIS_PER_DAY = 86_400_000L

  /**
   * Validates and normalizes an ISO calendar date (`YYYY-MM-DD`, also tolerating single-digit
   * month/day like `2026-6-5` -> `2026-06-05`). Rejects impossible calendar dates such as
   * `2026-02-31` or non-leap `2025-02-29` as well as non-ISO formats.
   */
  fun normalizeAndValidateIsoDate(input: String): String? {
    val clean = input.trim()
    if (clean.isBlank()) return null
    val parts = clean.split("-")
    if (parts.size != 3) return null
    if (parts[0].length != 4 || parts[1].length !in 1..2 || parts[2].length !in 1..2) return null
    val y = parts[0].toIntOrNull()?.takeIf { it in 1900..2100 } ?: return null
    val m = parts[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
    val d = parts[2].toIntOrNull()?.takeIf { it in 1..31 } ?: return null
    val normalized = String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    val utc = TimeZone.getTimeZone("UTC")
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      isLenient = false
      timeZone = utc
    }
    val parsed = runCatching { fmt.parse(normalized) }.getOrNull() ?: return null
    return if (fmt.format(parsed) == normalized) normalized else null
  }

  /**
   * Formats a human-friendly milestone counter (e.g. `"Turns 62"` for birthdays, `"12th yr"` for anniversaries).
   */
  fun formatMilestoneYearsLabel(milestoneType: MilestoneType, yearsCount: Int?): String {
    val count = yearsCount?.takeIf { it > 0 } ?: return ""
    return when (milestoneType) {
      MilestoneType.BIRTHDAY -> "Turns $count"
      else -> "${ordinalNumber(count)} yr"
    }
  }

  private fun ordinalNumber(n: Int): String {
    val mod100 = n % 100
    val suffix = if (mod100 in 11..13) {
      "th"
    } else {
      when (n % 10) {
        1 -> "st"
        2 -> "nd"
        3 -> "rd"
        else -> "th"
      }
    }
    return "$n$suffix"
  }

  private fun parseYmd(dateString: String): Triple<Int, Int, Int>? {
    val normalized = normalizeAndValidateIsoDate(dateString) ?: return null
    val parts = normalized.split("-")
    return Triple(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
  }

  private fun localTodayIsoDate(epochMillis: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(Date(epochMillis))
  }

  private fun utcCalendarForYmd(year: Int, month: Int, day: Int): Calendar {
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      clear()
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, 1)
      val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
      set(Calendar.DAY_OF_MONTH, day.coerceAtMost(maxDay))
    }
  }

  private fun computeNextOccurrence(
    dateString: String,
    isRecurringYearly: Boolean,
    todayIso: String
  ): Pair<String, Int?>? {
    val (origYear, month, day) = parseYmd(dateString) ?: return null
    val (todayYear, _, _) = parseYmd(todayIso) ?: return null
    val utcFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }

    if (!isRecurringYearly) {
      val targetIso = utcFmt.format(utcCalendarForYmd(origYear, month, day).time)
      return targetIso to null
    }

    val thisYearIso = utcFmt.format(utcCalendarForYmd(todayYear, month, day).time)
    val diffThisYear = UnitConverter.daysBetweenDates(todayIso, thisYearIso) ?: return null

    val targetYear: Int
    val targetIso: String
    if (diffThisYear < 0) {
      targetYear = todayYear + 1
      targetIso = utcFmt.format(utcCalendarForYmd(targetYear, month, day).time)
    } else {
      targetYear = todayYear
      targetIso = thisYearIso
    }

    val years = (targetYear - origYear).takeIf { origYear > 1900 && it > 0 }
    return targetIso to years
  }

  /**
   * Computes how many gift-worthy occasions a `RelationshipPerson` has this year
   * (birthday + anniversary + distinct gift-included milestones), or returns their
   * explicit `giftsPerYearOverride` when > 0.
   */
  fun resolveYearlyGiftsCountForPerson(
    person: RelationshipPerson,
    milestones: List<RelationshipMilestone>
  ): Int {
    if (person.giftsPerYearOverride > 0) {
      return person.giftsPerYearOverride.coerceIn(1, 50)
    }
    if (!person.giftEligible) return 0
    val keys = mutableSetOf<String>()
    normalizeAndValidateIsoDate(person.birthDateString)?.let { bday ->
      keys.add("${MilestoneType.BIRTHDAY.name}|${bday.takeLast(5)}")
    }
    normalizeAndValidateIsoDate(person.anniversaryDateString)?.let { anniv ->
      keys.add("${MilestoneType.ANNIVERSARY.name}|${anniv.takeLast(5)}")
    }
    milestones
      .filter { !it.isDeleted && it.personId == person.id && it.includeGift }
      .forEach { milestone ->
        val norm = normalizeAndValidateIsoDate(milestone.dateString)
        if (norm != null &&
          (milestone.milestoneType == MilestoneType.BIRTHDAY || milestone.milestoneType == MilestoneType.ANNIVERSARY)
        ) {
          keys.add("${milestone.milestoneType.name}|${norm.takeLast(5)}")
        } else {
          keys.add("mile|${milestone.id}")
        }
      }
    return keys.size.coerceAtLeast(1)
  }

  fun resolveYearlyGiftsCountForContact(contact: ExternalContact): Int {
    if (contact.giftsPerYearOverride > 0) return contact.giftsPerYearOverride.coerceIn(1, 50)
    return if (contact.giftEligible) 1 else 0
  }

  /**
   * Computes the household's Annual Gift Budget plan:
   * - Yearly Allowance = round(annualBudgetCents * (sharePercent / 100.0))
   * - Per-Gift Amount = round(yearlyAllowance / yearlyGiftsCount)
   */
  fun computeGiftBudgetPlan(
    annualGiftBudgetCents: Int,
    people: List<RelationshipPerson>,
    milestones: List<RelationshipMilestone>,
    externalContacts: List<ExternalContact> = emptyList()
  ): GiftBudgetPlan {
    val cleanBudget = annualGiftBudgetCents.coerceAtLeast(0)
    val activePeople = people.filter { !it.isDeleted }
    val activeContacts = externalContacts.filter { !it.isDeleted && (it.giftEligible || it.giftAllocationPercent > 0.0) }

    val allocations = mutableListOf<PersonGiftAllocation>()

    activePeople.forEach { person ->
      val share = if (person.giftEligible) person.giftAllocationPercent.coerceIn(0.0, 100.0) else 0.0
      val giftsCount = if (person.giftEligible) resolveYearlyGiftsCountForPerson(person, milestones) else 0
      val annualAllowance = if (person.giftEligible && share > 0.0) {
        (cleanBudget * (share / 100.0)).roundToInt().coerceAtLeast(0)
      } else 0
      val perGift = if (giftsCount > 0 && annualAllowance > 0) {
        (annualAllowance.toDouble() / giftsCount.toDouble()).roundToInt().coerceAtLeast(0)
      } else 0

      allocations.add(
        PersonGiftAllocation(
          targetId = person.id,
          isExternalContact = false,
          displayName = person.displayName,
          category = person.category,
          avatarColorHex = person.avatarColorHex,
          giftEligible = person.giftEligible,
          sharePercent = (share * 10.0).roundToInt() / 10.0,
          yearlyGiftsCount = giftsCount,
          annualGiftAllowanceCents = annualAllowance,
          perGiftAmountCents = perGift,
          giftIdeas = person.giftIdeas,
          giftStatus = person.giftStatus
        )
      )
    }

    activeContacts.forEach { contact ->
      val share = if (contact.giftEligible) contact.giftAllocationPercent.coerceIn(0.0, 100.0) else 0.0
      val giftsCount = if (contact.giftEligible) resolveYearlyGiftsCountForContact(contact) else 0
      val annualAllowance = if (contact.giftEligible && share > 0.0) {
        (cleanBudget * (share / 100.0)).roundToInt().coerceAtLeast(0)
      } else 0
      val perGift = if (giftsCount > 0 && annualAllowance > 0) {
        (annualAllowance.toDouble() / giftsCount.toDouble()).roundToInt().coerceAtLeast(0)
      } else 0

      allocations.add(
        PersonGiftAllocation(
          targetId = contact.id,
          isExternalContact = true,
          displayName = contact.fullName,
          category = contact.category,
          avatarColorHex = "#0EA5E9",
          giftEligible = contact.giftEligible,
          sharePercent = (share * 10.0).roundToInt() / 10.0,
          yearlyGiftsCount = giftsCount,
          annualGiftAllowanceCents = annualAllowance,
          perGiftAmountCents = perGift,
          giftIdeas = contact.giftIdeas,
          giftStatus = contact.giftStatus
        )
      )
    }

    val rawTotalPercent = allocations.filter { it.giftEligible }.sumOf { it.sharePercent }
    val totalPercentRounded = (rawTotalPercent * 10.0).roundToInt() / 10.0
    val unallocatedPercent = ((100.0 - totalPercentRounded) * 10.0).roundToInt() / 10.0
    val totalAllocatedCents = allocations.sumOf { it.annualGiftAllowanceCents }
    val totalGifts = allocations.filter { it.giftEligible && it.sharePercent > 0.0 }.sumOf { it.yearlyGiftsCount }

    return GiftBudgetPlan(
      annualBudgetCents = cleanBudget,
      totalAllocatedPercent = totalPercentRounded,
      unallocatedPercent = unallocatedPercent,
      totalGiftsThisYear = totalGifts,
      totalAllocatedCents = totalAllocatedCents,
      unallocatedCents = cleanBudget - totalAllocatedCents,
      isBalancedExact = abs(totalPercentRounded - 100.0) < 0.05,
      isOverAllocated = totalPercentRounded > 100.05,
      allocations = allocations.sortedWith(
        compareByDescending<PersonGiftAllocation> { it.giftEligible }
          .thenByDescending { it.sharePercent }
          .thenBy { it.displayName }
      )
    )
  }

  /**
   * Scales all eligible recipients' gift percentages proportionally so the total equals
   * an exact 100.0% (1000 tenths of a percent) without floating-point drift.
   * If all existing shares are 0%, falls back to an equal split.
   */
  fun autoBalanceGiftPercentages(
    people: List<RelationshipPerson>,
    externalContacts: List<ExternalContact>
  ): Pair<List<RelationshipPerson>, List<ExternalContact>> {
    val activeEligiblePeople = people.filter { !it.isDeleted && it.giftEligible }
    val activeEligibleContacts = externalContacts.filter { !it.isDeleted && it.giftEligible }
    val totalEligible = activeEligiblePeople.size + activeEligibleContacts.size
    if (totalEligible == 0) return people to externalContacts

    data class Slot(val id: String, val isExternal: Boolean, val current: Double)
    val slots = buildList {
      activeEligiblePeople.forEach { add(Slot(it.id, false, it.giftAllocationPercent.coerceAtLeast(0.0))) }
      activeEligibleContacts.forEach { add(Slot(it.id, true, it.giftAllocationPercent.coerceAtLeast(0.0))) }
    }
    val currentSum = slots.sumOf { it.current }
    if (currentSum <= 0.001) {
      return splitGiftPercentagesEqually(people, externalContacts)
    }

    val exactTenths = slots.map { it to (it.current / currentSum) * 1000.0 }
    val baseTenths = IntArray(exactTenths.size) { idx -> exactTenths[idx].second.toInt() }
    var remainder = 1000 - baseTenths.sum()
    val sortedIndices = exactTenths.indices.sortedByDescending { idx ->
      exactTenths[idx].second - baseTenths[idx]
    }
    var cursor = 0
    while (remainder > 0 && sortedIndices.isNotEmpty()) {
      baseTenths[sortedIndices[cursor % sortedIndices.size]] += 1
      remainder -= 1
      cursor += 1
    }
    while (remainder < 0 && sortedIndices.isNotEmpty()) {
      val idx = sortedIndices[sortedIndices.size - 1 - (cursor % sortedIndices.size)]
      if (baseTenths[idx] > 0) {
        baseTenths[idx] -= 1
        remainder += 1
      }
      cursor += 1
      if (cursor > sortedIndices.size * 4) break
    }

    val updatedMap = HashMap<String, Double>(slots.size)
    slots.forEachIndexed { idx, slot ->
      updatedMap["${slot.isExternal}|${slot.id}"] = baseTenths[idx] / 10.0
    }

    val updatedPeople = people.map { p ->
      if (!p.isDeleted && p.giftEligible) {
        val nextPct = updatedMap["false|${p.id}"] ?: p.giftAllocationPercent
        p.copy(giftAllocationPercent = nextPct)
      } else if (!p.isDeleted && !p.giftEligible && p.giftAllocationPercent != 0.0) {
        p.copy(giftAllocationPercent = 0.0)
      } else p
    }
    val updatedContacts = externalContacts.map { c ->
      if (!c.isDeleted && c.giftEligible) {
        val nextPct = updatedMap["true|${c.id}"] ?: c.giftAllocationPercent
        c.copy(giftAllocationPercent = nextPct)
      } else if (!c.isDeleted && !c.giftEligible && c.giftAllocationPercent != 0.0) {
        c.copy(giftAllocationPercent = 0.0)
      } else c
    }
    return updatedPeople to updatedContacts
  }

  /**
   * Splits 100.0% equally across all active gift-eligible recipients using integer tenths
   * so the total always equals 100.0%.
   */
  fun splitGiftPercentagesEqually(
    people: List<RelationshipPerson>,
    externalContacts: List<ExternalContact>
  ): Pair<List<RelationshipPerson>, List<ExternalContact>> {
    val activeEligiblePeople = people.filter { !it.isDeleted && it.giftEligible }
    val activeEligibleContacts = externalContacts.filter { !it.isDeleted && it.giftEligible }
    val totalEligible = activeEligiblePeople.size + activeEligibleContacts.size
    if (totalEligible == 0) return people to externalContacts

    val base = 1000 / totalEligible
    val remainder = 1000 % totalEligible
    val keys = buildList {
      activeEligiblePeople.forEach { add("false|${it.id}") }
      activeEligibleContacts.forEach { add("true|${it.id}") }
    }
    val pctByKey = HashMap<String, Double>(keys.size)
    keys.forEachIndexed { index, key ->
      val tenths = base + if (index < remainder) 1 else 0
      pctByKey[key] = tenths / 10.0
    }

    val updatedPeople = people.map { p ->
      if (!p.isDeleted && p.giftEligible) {
        p.copy(giftAllocationPercent = pctByKey["false|${p.id}"] ?: 0.0)
      } else if (!p.isDeleted && !p.giftEligible && p.giftAllocationPercent != 0.0) {
        p.copy(giftAllocationPercent = 0.0)
      } else p
    }
    val updatedContacts = externalContacts.map { c ->
      if (!c.isDeleted && c.giftEligible) {
        c.copy(giftAllocationPercent = pctByKey["true|${c.id}"] ?: 0.0)
      } else if (!c.isDeleted && !c.giftEligible && c.giftAllocationPercent != 0.0) {
        c.copy(giftAllocationPercent = 0.0)
      } else c
    }
    return updatedPeople to updatedContacts
  }

  fun recommendCareActions(
    preferred: CareChannel,
    phone: String,
    whatsappNumber: String,
    email: String,
    instagramHandle: String,
    includeGift: Boolean
  ): List<CareChannel> {
    val ordered = linkedSetOf<CareChannel>()
    when (preferred) {
      CareChannel.WHATSAPP, CareChannel.EMAIL, CareChannel.INSTAGRAM, CareChannel.CALL -> ordered.add(preferred)
      CareChannel.GIFT, CareChannel.GIFT_AND_MESSAGE -> {
        if (whatsappNumber.isNotBlank() || phone.isNotBlank()) ordered.add(CareChannel.WHATSAPP)
        if (email.isNotBlank()) ordered.add(CareChannel.EMAIL)
        if (instagramHandle.isNotBlank()) ordered.add(CareChannel.INSTAGRAM)
      }
      CareChannel.NONE -> Unit
    }
    if (whatsappNumber.isNotBlank() || phone.isNotBlank()) ordered.add(CareChannel.WHATSAPP)
    if (email.isNotBlank()) ordered.add(CareChannel.EMAIL)
    if (instagramHandle.isNotBlank()) ordered.add(CareChannel.INSTAGRAM)
    if (phone.isNotBlank()) ordered.add(CareChannel.CALL)
    // Always keep the 4 direct messaging/call channels reachable so user can compose & supply handle if blank
    ordered.add(CareChannel.WHATSAPP)
    ordered.add(CareChannel.EMAIL)
    ordered.add(CareChannel.INSTAGRAM)
    ordered.add(CareChannel.CALL)
    if (includeGift) ordered.add(CareChannel.GIFT)
    return ordered.toList()
  }

  fun computeUpcomingDates(
    people: List<RelationshipPerson>,
    milestones: List<RelationshipMilestone>,
    windowDays: Int = 45,
    nowMillis: Long = System.currentTimeMillis(),
    annualGiftBudgetCents: Int = 120000,
    externalContacts: List<ExternalContact> = emptyList()
  ): List<UpcomingRelationshipDate> {
    val todayIso = localTodayIsoDate(nowMillis)
    val results = mutableListOf<UpcomingRelationshipDate>()
    val seenMilestoneKeys = mutableSetOf<String>()
    val peopleById = people.filter { !it.isDeleted }.associateBy { it.id }
    val giftPlan = computeGiftBudgetPlan(
      annualGiftBudgetCents = annualGiftBudgetCents,
      people = people,
      milestones = milestones,
      externalContacts = externalContacts
    )
    val allocationById = giftPlan.allocations.associateBy { it.targetId }

    // 1. Explicit milestones first so rich custom titles take precedence over auto-derived ones
    milestones
      .filter { !it.isDeleted && it.dateString.isNotBlank() }
      .forEach { milestone ->
        val occurrence = computeNextOccurrence(milestone.dateString, milestone.isRecurringYearly, todayIso)
          ?: return@forEach
        val (nextStr, years) = occurrence
        val diffDays = UnitConverter.daysBetweenDates(todayIso, nextStr) ?: return@forEach
        if (diffDays in 0..windowDays) {
          val dedupeKey = "${milestone.personId}|${milestone.milestoneType.name}|${nextStr.takeLast(5)}"
          seenMilestoneKeys.add(dedupeKey)
          val person = peopleById[milestone.personId]
          val alloc = allocationById[milestone.personId]
          val pref = when {
            milestone.careActionType != CareChannel.NONE &&
              milestone.careActionType != CareChannel.GIFT &&
              milestone.careActionType != CareChannel.GIFT_AND_MESSAGE -> milestone.careActionType
            person != null -> person.preferredCareChannel
            else -> CareChannel.WHATSAPP
          }
          val allowGift = milestone.includeGift && (alloc?.giftEligible != false)
          val whatsapp = person?.whatsappNumber.orEmpty().ifBlank { person?.phone.orEmpty() }
          val phone = person?.phone.orEmpty()
          val email = person?.email.orEmpty()
          val ig = person?.instagramHandle.orEmpty()
          results.add(
            UpcomingRelationshipDate(
              id = milestone.id,
              title = milestone.title,
              personId = milestone.personId,
              personName = milestone.personName.ifBlank { person?.displayName.orEmpty() },
              milestoneType = milestone.milestoneType,
              originalDateString = milestone.dateString,
              nextOccurrenceDateString = nextStr,
              daysUntil = diffDays,
              yearsCount = years,
              notes = milestone.notes,
              preferredCareChannel = pref,
              recommendedActions = recommendCareActions(pref, phone, whatsapp, email, ig, allowGift),
              includeGift = allowGift,
              giftStatus = if (milestone.giftStatus != GiftStatus.NONE) milestone.giftStatus else (person?.giftStatus ?: GiftStatus.NONE),
              personGiftPercent = alloc?.sharePercent ?: 0.0,
              personYearlyGiftsCount = alloc?.yearlyGiftsCount ?: 1,
              personAnnualGiftCents = alloc?.annualGiftAllowanceCents ?: 0,
              perGiftAmountCents = if (allowGift) (alloc?.perGiftAmountCents ?: 0) else 0,
              giftIdeas = person?.giftIdeas.orEmpty(),
              phone = phone,
              whatsappNumber = whatsapp,
              email = email,
              instagramHandle = ig,
              isExternalContact = false,
              milestoneId = milestone.id
            )
          )
        }
      }

    // 2. Birthdays & Anniversaries stored directly on RelationshipPerson records
    // Track exact original YYYY-MM-DD for immediate-family shared couple anniversaries only
    val seenImmediateCoupleAnniversaryDates = mutableSetOf<String>()
    people
      .filter { !it.isDeleted }
      .forEach { person ->
        val alloc = allocationById[person.id]
        val whatsapp = person.whatsappNumber.ifBlank { person.phone }
        val allowGift = person.giftEligible

        if (person.birthDateString.isNotBlank()) {
          val occurrence = computeNextOccurrence(person.birthDateString, true, todayIso)
          if (occurrence != null) {
            val (nextStr, age) = occurrence
            val diffDays = UnitConverter.daysBetweenDates(todayIso, nextStr)
            if (diffDays != null && diffDays in 0..windowDays) {
              val dedupeKey = "${person.id}|${MilestoneType.BIRTHDAY.name}|${nextStr.takeLast(5)}"
              if (dedupeKey !in seenMilestoneKeys) {
                seenMilestoneKeys.add(dedupeKey)
                results.add(
                  UpcomingRelationshipDate(
                    id = "bday_${person.id}",
                    title = "${person.displayName}'s Birthday",
                    personId = person.id,
                    personName = person.displayName,
                    milestoneType = MilestoneType.BIRTHDAY,
                    originalDateString = person.birthDateString,
                    nextOccurrenceDateString = nextStr,
                    daysUntil = diffDays,
                    yearsCount = age,
                    notes = person.preferencesNotes,
                    preferredCareChannel = person.preferredCareChannel,
                    recommendedActions = recommendCareActions(
                      person.preferredCareChannel,
                      person.phone,
                      whatsapp,
                      person.email,
                      person.instagramHandle,
                      allowGift
                    ),
                    includeGift = allowGift,
                    giftStatus = person.giftStatus,
                    personGiftPercent = alloc?.sharePercent ?: 0.0,
                    personYearlyGiftsCount = alloc?.yearlyGiftsCount ?: 1,
                    personAnnualGiftCents = alloc?.annualGiftAllowanceCents ?: 0,
                    perGiftAmountCents = if (allowGift) (alloc?.perGiftAmountCents ?: 0) else 0,
                    giftIdeas = person.giftIdeas,
                    phone = person.phone,
                    whatsappNumber = whatsapp,
                    email = person.email,
                    instagramHandle = person.instagramHandle,
                    isExternalContact = false,
                    milestoneId = null
                  )
                )
              }
            }
          }
        }

        if (person.anniversaryDateString.isNotBlank()) {
          val occurrence = computeNextOccurrence(person.anniversaryDateString, true, todayIso)
          if (occurrence != null) {
            val (nextStr, years) = occurrence
            val diffDays = UnitConverter.daysBetweenDates(todayIso, nextStr)
            if (diffDays != null && diffDays in 0..windowDays) {
              val mmDd = nextStr.takeLast(5)
              val normalizedOrig = normalizeAndValidateIsoDate(person.anniversaryDateString) ?: person.anniversaryDateString.trim()
              val dedupeKey = "${person.id}|${MilestoneType.ANNIVERSARY.name}|$mmDd"
              val hasMatchingExplicitMilestone = results.any { existing ->
                existing.milestoneType == MilestoneType.ANNIVERSARY &&
                  existing.nextOccurrenceDateString == nextStr &&
                  (existing.personId == person.id ||
                    existing.personId.isBlank() ||
                    existing.personName.contains(person.displayName, ignoreCase = true))
              }
              val isDuplicateImmediateCoupleDate =
                person.category == RelationshipCategory.IMMEDIATE_FAMILY &&
                  normalizedOrig in seenImmediateCoupleAnniversaryDates

              if (dedupeKey !in seenMilestoneKeys && !hasMatchingExplicitMilestone && !isDuplicateImmediateCoupleDate) {
                if (person.category == RelationshipCategory.IMMEDIATE_FAMILY) {
                  seenImmediateCoupleAnniversaryDates.add(normalizedOrig)
                }
                seenMilestoneKeys.add(dedupeKey)
                results.add(
                  UpcomingRelationshipDate(
                    id = "anniv_${person.id}",
                    title = "${person.displayName}'s Anniversary",
                    personId = person.id,
                    personName = person.displayName,
                    milestoneType = MilestoneType.ANNIVERSARY,
                    originalDateString = normalizedOrig,
                    nextOccurrenceDateString = nextStr,
                    daysUntil = diffDays,
                    yearsCount = years,
                    notes = person.sharedNotes,
                    preferredCareChannel = person.preferredCareChannel,
                    recommendedActions = recommendCareActions(
                      person.preferredCareChannel,
                      person.phone,
                      whatsapp,
                      person.email,
                      person.instagramHandle,
                      allowGift
                    ),
                    includeGift = allowGift,
                    giftStatus = person.giftStatus,
                    personGiftPercent = alloc?.sharePercent ?: 0.0,
                    personYearlyGiftsCount = alloc?.yearlyGiftsCount ?: 1,
                    personAnnualGiftCents = alloc?.annualGiftAllowanceCents ?: 0,
                    perGiftAmountCents = if (allowGift) (alloc?.perGiftAmountCents ?: 0) else 0,
                    giftIdeas = person.giftIdeas,
                    phone = person.phone,
                    whatsappNumber = whatsapp,
                    email = person.email,
                    instagramHandle = person.instagramHandle,
                    isExternalContact = false,
                    milestoneId = null
                  )
                )
              }
            }
          }
        }
      }

    return results.sortedWith(compareBy<UpcomingRelationshipDate> { it.daysUntil }.thenBy { it.title })
  }

  fun computeOverdueCheckIns(
    people: List<RelationshipPerson>,
    externalContacts: List<ExternalContact>,
    nowMillis: Long = System.currentTimeMillis()
  ): List<OverdueCheckInAlert> {
    val alerts = mutableListOf<OverdueCheckInAlert>()

    people
      .filter { !it.isDeleted && it.checkInFrequency != CheckInFrequency.AS_NEEDED && it.checkInFrequency.intervalDays > 0 }
      .forEach { person ->
        val referenceMillis = if (person.lastContactedAt > 0L) person.lastContactedAt else person.createdAt
        if (referenceMillis <= 0L) return@forEach
        val daysSince = ((nowMillis - referenceMillis).coerceAtLeast(0L) / MILLIS_PER_DAY).toInt()
        val overdueDays = daysSince - person.checkInFrequency.intervalDays
        if (overdueDays > 0) {
          alerts.add(
            OverdueCheckInAlert(
              id = "overdue_person_${person.id}",
              targetId = person.id,
              isExternalContact = false,
              displayName = person.displayName,
              roleOrCategoryLabel = person.roleOrTitle.ifBlank { person.category.displayName },
              frequency = person.checkInFrequency,
              daysSinceLastContact = daysSince,
              daysOverdue = overdueDays,
              lastContactedAt = person.lastContactedAt,
              phone = person.phone
            )
          )
        }
      }

    externalContacts
      .filter { !it.isDeleted && it.checkInFrequency != CheckInFrequency.AS_NEEDED && it.checkInFrequency.intervalDays > 0 }
      .forEach { contact ->
        val referenceMillis = if (contact.lastContactedAt > 0L) contact.lastContactedAt else contact.createdAt
        if (referenceMillis <= 0L) return@forEach
        val daysSince = ((nowMillis - referenceMillis).coerceAtLeast(0L) / MILLIS_PER_DAY).toInt()
        val overdueDays = daysSince - contact.checkInFrequency.intervalDays
        if (overdueDays > 0) {
          alerts.add(
            OverdueCheckInAlert(
              id = "overdue_ext_${contact.id}",
              targetId = contact.id,
              isExternalContact = true,
              displayName = contact.fullName,
              roleOrCategoryLabel = contact.roleOrSpecialty.ifBlank { contact.organization.ifBlank { contact.category.displayName } },
              frequency = contact.checkInFrequency,
              daysSinceLastContact = daysSince,
              daysOverdue = overdueDays,
              lastContactedAt = contact.lastContactedAt,
              phone = contact.phone
            )
          )
        }
      }

    return alerts.sortedWith(compareByDescending<OverdueCheckInAlert> { it.daysOverdue }.thenBy { it.displayName })
  }

  fun generationLabel(generationIndex: Int): String = when {
    generationIndex <= -2 -> "Great-Grandparents & Ancestors"
    generationIndex == -1 -> "Grandparents & Elders"
    generationIndex == 0 -> "Core Household, Partners & Siblings"
    generationIndex == 1 -> "Children, Nieces & Cousins"
    else -> "Grandchildren & Next Generation"
  }

  /**
   * Builds a generational family tree graph using BFS traversal across `RelationshipLink`s.
   * Respects `generationOffset` seeds on immediate household members while inferring relative
   * generation tiers from `PARENT`, `CHILD`, `GRANDPARENT`, `SIBLING`, and `SPOUSE` edges.
   */
  fun buildFamilyTreeByGeneration(
    people: List<RelationshipPerson>,
    links: List<RelationshipLink>
  ): List<GenerationGroup> {
    val activePeople = people.filter { !it.isDeleted }
    if (activePeople.isEmpty()) return emptyList()

    val activeLinks = links.filter { !it.isDeleted }
    val linkedPersonIds = activeLinks.flatMap { listOf(it.sourceId, it.targetId) }.toSet()

    val familyMembers = activePeople.filter {
      it.category == RelationshipCategory.IMMEDIATE_FAMILY ||
        it.category == RelationshipCategory.EXTENDED_FAMILY ||
        it.id in linkedPersonIds
    }
    if (familyMembers.isEmpty()) return emptyList()

    val peopleById = familyMembers.associateBy { it.id }

    // Build bidirectional adjacency list: (neighborId, deltaFromCurrentToNeighbor)
    // Link semantics: sourceId --(relationType)--> targetId means "source is relationType of target".
    // Example: Eleanor --(PARENT)--> Sarah means Eleanor is parent of Sarah, so target is +1 generation below source.
    val adjacency = mutableMapOf<String, MutableList<Pair<String, Int>>>()
    val connectionsByPerson = mutableMapOf<String, MutableList<ResolvedRelationshipLink>>()

    for (link in activeLinks) {
      val source = peopleById[link.sourceId] ?: continue
      val target = peopleById[link.targetId] ?: continue

      // If source is PARENT (-1) of target, target's generation = source's generation - (-1) = source + 1
      val sourceToTargetDelta = -link.relationType.generationDelta
      val targetToSourceDelta = link.relationType.generationDelta

      adjacency.getOrPut(source.id) { mutableListOf() }.add(target.id to sourceToTargetDelta)
      adjacency.getOrPut(target.id) { mutableListOf() }.add(source.id to targetToSourceDelta)

      val outgoingLabel = link.customLabel.ifBlank { link.relationType.displayName }
      val incomingLabel = link.relationType.inverseType().displayName

      connectionsByPerson.getOrPut(source.id) { mutableListOf() }.add(
        ResolvedRelationshipLink(
          link = link,
          otherPersonId = target.id,
          otherPersonName = target.displayName,
          displayRelation = "$outgoingLabel of ${target.displayName}",
          isOutgoing = true
        )
      )
      connectionsByPerson.getOrPut(target.id) { mutableListOf() }.add(
        ResolvedRelationshipLink(
          link = link,
          otherPersonId = source.id,
          otherPersonName = source.displayName,
          displayRelation = "$incomingLabel of ${source.displayName}",
          isOutgoing = false
        )
      )
    }

    val computedGeneration = mutableMapOf<String, Int>()
    val roots = familyMembers
      .sortedWith(
        compareBy<RelationshipPerson> { if (it.category == RelationshipCategory.IMMEDIATE_FAMILY) 0 else 1 }
          .thenBy { kotlin.math.abs(it.generationOffset) }
          .thenBy { it.fullName }
      )

    for (root in roots) {
      if (root.id in computedGeneration) continue
      val queue = ArrayDeque<String>()
      computedGeneration[root.id] = root.generationOffset
      queue.add(root.id)

      while (queue.isNotEmpty()) {
        val currentId = queue.removeFirst()
        val currentGen = computedGeneration[currentId] ?: 0
        for ((neighborId, delta) in adjacency[currentId].orEmpty()) {
          if (neighborId !in computedGeneration) {
            computedGeneration[neighborId] = currentGen + delta
            queue.add(neighborId)
          }
        }
      }
    }

    val nodes = familyMembers.map { person ->
      val gen = computedGeneration[person.id] ?: person.generationOffset
      FamilyTreeNode(
        person = person,
        computedGeneration = gen,
        generationLabel = generationLabel(gen),
        connections = connectionsByPerson[person.id].orEmpty()
          .sortedBy { it.otherPersonName }
      )
    }

    return nodes
      .groupBy { it.computedGeneration }
      .toSortedMap()
      .map { (genIndex, genNodes) ->
        GenerationGroup(
          generationIndex = genIndex,
          label = generationLabel(genIndex),
          nodes = genNodes.sortedWith(
            compareBy<FamilyTreeNode> { if (it.person.category == RelationshipCategory.IMMEDIATE_FAMILY) 0 else 1 }
              .thenBy { it.person.fullName }
          )
        )
      }
  }

  fun filterPeople(
    people: List<RelationshipPerson>,
    query: String,
    categoryFilter: RelationshipCategory? = null,
    tagFilter: String? = null
  ): List<RelationshipPerson> {
    val q = query.trim().lowercase(Locale.US)
    val tagQ = tagFilter?.trim()?.lowercase(Locale.US).orEmpty()
    return people
      .filter { !it.isDeleted }
      .filter { person ->
        if (categoryFilter != null && person.category != categoryFilter) return@filter false
        if (tagQ.isNotBlank() && person.tags.none { it.equals(tagQ, ignoreCase = true) }) return@filter false
        if (q.isBlank()) return@filter true
        person.fullName.lowercase(Locale.US).contains(q) ||
          person.nickname.lowercase(Locale.US).contains(q) ||
          person.roleOrTitle.lowercase(Locale.US).contains(q) ||
          person.preferencesNotes.lowercase(Locale.US).contains(q) ||
          person.sharedNotes.lowercase(Locale.US).contains(q) ||
          person.tags.any { it.lowercase(Locale.US).contains(q) }
      }
      .sortedWith(
        compareBy<RelationshipPerson> { it.category.ordinal }
          .thenBy { it.generationOffset }
          .thenBy { it.fullName }
      )
  }

  fun filterExternalContacts(
    contacts: List<ExternalContact>,
    query: String,
    categoryFilter: RelationshipCategory? = null,
    tagFilter: String? = null,
    emergencyOnly: Boolean = false
  ): List<ExternalContact> {
    val q = query.trim().lowercase(Locale.US)
    val tagQ = tagFilter?.trim()?.lowercase(Locale.US).orEmpty()
    return contacts
      .filter { !it.isDeleted }
      .filter { contact ->
        if (emergencyOnly && !contact.isEmergencyContact) return@filter false
        if (categoryFilter != null && contact.category != categoryFilter) return@filter false
        if (tagQ.isNotBlank() && contact.tags.none { it.equals(tagQ, ignoreCase = true) }) return@filter false
        if (q.isBlank()) return@filter true
        contact.fullName.lowercase(Locale.US).contains(q) ||
          contact.organization.lowercase(Locale.US).contains(q) ||
          contact.roleOrSpecialty.lowercase(Locale.US).contains(q) ||
          contact.phone.lowercase(Locale.US).contains(q) ||
          contact.email.lowercase(Locale.US).contains(q) ||
          contact.notes.lowercase(Locale.US).contains(q) ||
          contact.tags.any { it.lowercase(Locale.US).contains(q) }
      }
      .sortedWith(
        compareByDescending<ExternalContact> { it.isEmergencyContact }
          .thenBy { it.fullName }
      )
  }

  fun extractPeopleTags(people: List<RelationshipPerson>): List<String> {
    return people
      .filter { !it.isDeleted }
      .flatMap { it.tags }
      .map { it.trim() }
      .filter { it.isNotBlank() }
      .distinctBy { it.lowercase(Locale.US) }
      .sorted()
  }

  fun extractExternalContactTags(externalContacts: List<ExternalContact>): List<String> {
    return externalContacts
      .filter { !it.isDeleted }
      .flatMap { it.tags }
      .map { it.trim() }
      .filter { it.isNotBlank() }
      .distinctBy { it.lowercase(Locale.US) }
      .sorted()
  }

  fun extractAllTags(
    people: List<RelationshipPerson>,
    externalContacts: List<ExternalContact>
  ): List<String> {
    return (extractPeopleTags(people) + extractExternalContactTags(externalContacts))
      .distinctBy { it.lowercase(Locale.US) }
      .sorted()
  }

  fun computeHealthSummary(
    people: List<RelationshipPerson>,
    milestones: List<RelationshipMilestone>,
    externalContacts: List<ExternalContact>,
    nowMillis: Long = System.currentTimeMillis(),
    upcomingWindowDays: Int = 60
  ): RelationshipHealthSummary {
    val activePeople = people.filter { !it.isDeleted }
    val activeContacts = externalContacts.filter { !it.isDeleted }
    val overdue = computeOverdueCheckIns(activePeople, activeContacts, nowMillis)
    val upcoming = computeUpcomingDates(
      people = activePeople,
      milestones = milestones,
      windowDays = upcomingWindowDays,
      nowMillis = nowMillis
    )
    val avgHealth = if (activePeople.isEmpty()) 0.0 else activePeople.map { it.healthScore }.average()
    return RelationshipHealthSummary(
      totalPeople = activePeople.size,
      immediateCount = activePeople.count { it.category == RelationshipCategory.IMMEDIATE_FAMILY },
      extendedCount = activePeople.count { it.category == RelationshipCategory.EXTENDED_FAMILY },
      externalContactCount = activeContacts.size,
      emergencyContactCount = activeContacts.count { it.isEmergencyContact },
      overdueCount = overdue.size,
      upcomingDatesCount = upcoming.size,
      averageBondHealth = avgHealth
    )
  }

  fun formatDaysAgoLabel(lastContactedAt: Long, nowMillis: Long = System.currentTimeMillis()): String {
    if (lastContactedAt <= 0L) return "Not logged yet"
    val days = ((nowMillis - lastContactedAt).coerceAtLeast(0L) / MILLIS_PER_DAY).toInt()
    return when {
      days == 0 -> "Today"
      days == 1 -> "Yesterday"
      days < 30 -> "$days days ago"
      days < 60 -> "1 month ago"
      else -> "${days / 30} months ago"
    }
  }
}
