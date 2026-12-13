package com.example.familyos.domain

import com.example.familyos.model.BodyCareAttachment
import com.example.familyos.model.BodyCareCategory
import com.example.familyos.model.BodyCareDocumentType
import com.example.familyos.model.BodyCareLog
import com.example.familyos.model.BodyCarePeriod
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.BodyCareSkinFeel
import com.example.familyos.model.BodyCareStepItem
import com.example.familyos.model.CapsuleType
import com.example.familyos.model.ChoreAssignmentMode
import com.example.familyos.model.ChoreRecurrence
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.ChoreZone
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.GroceryRestockReason
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.OutfitCanvasMode
import com.example.familyos.model.OutfitCanvasPlacement
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.OutfitSlotRole
import com.example.familyos.model.ProductExpiryState
import com.example.familyos.model.StockLevel
import com.example.familyos.model.WardrobeCapsule
import com.example.familyos.model.WardrobeCategory
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WardrobeSeason
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

data class OutfitWornResult(
  val updatedOutfit: OutfitPlan,
  val updatedItems: List<WardrobeItem>,
  val movedToWashCount: Int
)

data class SeasonalEssentialRequirement(
  val category: WardrobeCategory,
  val label: String,
  val recommendedCount: Int,
  val estimatedCostCents: Int = 3200
)

data class SeasonalCategoryReadiness(
  val requirement: SeasonalEssentialRequirement,
  val matchingItems: List<WardrobeItem>,
  val cleanReadyCount: Int,
  val totalOwnedCount: Int
) {
  val isSatisfied: Boolean
    get() = totalOwnedCount >= requirement.recommendedCount && cleanReadyCount > 0

  val missingCount: Int
    get() = (requirement.recommendedCount - totalOwnedCount).coerceAtLeast(0)
}

data class SeasonalReadinessReport(
  val season: WardrobeSeason,
  val memberName: String,
  val categories: List<SeasonalCategoryReadiness>,
  val readinessPercent: Int,
  val missingRequirements: List<SeasonalCategoryReadiness>
)

data class BodyCareExpiryAssessment(
  val effectiveExpiryDate: String,
  val state: ProductExpiryState,
  val daysRemaining: Int?
)

data class RoutineCompletionResult(
  val updatedRoutine: BodyCareRoutine,
  val log: BodyCareLog,
  val message: String
)

/**
 * Pure deterministic engine for Family Wardrobe and Body Care spaces:
 * - Privacy visibility resolution (`visibleToUids` alignment with Firestore rules)
 * - Garment wear tracking & automatic wash-load escalation + Laundry Chore bridge
 * - Body Care PAO / expiry date calculations, streak updates & Shopping List refill bridge
 * - Starter workspace seed data
 */
object WardrobeBodyCareEngine {

  fun todayIsoDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  fun addDaysToIsoDate(isoDate: String, daysToAdd: Int): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    val parsed = runCatching { fmt.parse(isoDate) }.getOrNull()
    if (parsed != null) cal.time = parsed
    cal.add(Calendar.DAY_OF_YEAR, daysToAdd)
    return fmt.format(cal.time)
  }

  fun addMonthsToIsoDate(isoDate: String, monthsToAdd: Int): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    val parsed = runCatching { fmt.parse(isoDate) }.getOrNull() ?: return ""
    cal.time = parsed
    cal.add(Calendar.MONTH, monthsToAdd)
    return fmt.format(cal.time)
  }

  fun isVisibleToUser(
    isPrivate: Boolean,
    ownerUid: String,
    currentUserUid: String?
  ): Boolean {
    if (!isPrivate) return true
    if (ownerUid.isBlank()) return true
    if (currentUserUid.isNullOrBlank()) return false
    return ownerUid == currentUserUid
  }

  fun resolveVisibleToUids(
    isPrivate: Boolean,
    ownerUid: String,
    householdMemberUids: List<String>
  ): List<String> {
    val cleanOwner = ownerUid.trim()
    return if (isPrivate) {
      listOfNotNull(cleanOwner.takeIf { it.isNotBlank() })
    } else {
      (listOf(cleanOwner) + householdMemberUids)
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
        .take(10)
    }
  }

  fun markOutfitWorn(
    outfit: OutfitPlan,
    closetItems: List<WardrobeItem>
  ): OutfitWornResult {
    val itemIdsSet = outfit.itemIds.toSet()
    val updatedItems = mutableListOf<WardrobeItem>()
    var movedToWash = 0

    for (item in closetItems) {
      if (item.id in itemIdsSet) {
        val nextWears = item.wearCountSinceWash + 1
        val threshold = item.maxWearsBeforeWash.coerceAtLeast(1)
        val nextStatus = when {
          item.status == GarmentStatus.NEEDS_REPAIR -> GarmentStatus.NEEDS_REPAIR
          nextWears >= threshold -> {
            movedToWash++
            GarmentStatus.IN_WASH
          }
          else -> GarmentStatus.WORN
        }
        updatedItems.add(
          item.copy(
            wearCountSinceWash = nextWears,
            totalWearCount = item.totalWearCount + 1,
            status = nextStatus
          )
        )
      }
    }

    return OutfitWornResult(
      updatedOutfit = outfit.copy(isWornCompleted = true),
      updatedItems = updatedItems,
      movedToWashCount = movedToWash
    )
  }

  fun resetItemsToClean(items: List<WardrobeItem>): List<WardrobeItem> {
    return items.map { item ->
      item.copy(
        status = GarmentStatus.CLEAN,
        wearCountSinceWash = 0
      )
    }
  }

  fun buildLaundryChoreFromWashItems(
    washItems: List<WardrobeItem>,
    members: List<FamilyMember>,
    todayDate: String = todayIsoDate()
  ): HouseholdChore {
    val poolIds = members.map { it.id }
    val firstMember = members.firstOrNull()
    val previewNames = washItems.take(4).joinToString(", ") { it.name }
    val suffix = if (washItems.size > 4) " +${washItems.size - 4} more" else ""
    return HouseholdChore(
      id = "chore_wardrobe_wash_${todayDate.replace("-", "")}",
      title = "Wash Wardrobe Load (${washItems.size} items)",
      description = "Garments from Wardrobe: $previewNames$suffix",
      zone = ChoreZone.LAUNDRY,
      recurrence = ChoreRecurrence.ONCE,
      assignmentMode = if (poolIds.size > 1) ChoreAssignmentMode.SMART_ROTATION else ChoreAssignmentMode.OPEN_CLAIM,
      assignedMemberId = firstMember?.id,
      assignedMemberName = firstMember?.name.orEmpty(),
      rotationMemberIds = poolIds,
      rotationIndex = 0,
      points = 25,
      dueDateString = todayDate,
      dueTime = "18:00",
      reminderEnabled = true,
      requiresApproval = false,
      status = ChoreStatus.PENDING
    )
  }

  fun seasonalRequirementsFor(season: WardrobeSeason): List<SeasonalEssentialRequirement> {
    return when (season) {
      WardrobeSeason.SPRING -> listOf(
        SeasonalEssentialRequirement(WardrobeCategory.TOPS, "Breathable Spring Shirts & Tops", 2, 2800),
        SeasonalEssentialRequirement(WardrobeCategory.CAPS, "Light Sun / Rain Cap", 1, 2200),
        SeasonalEssentialRequirement(WardrobeCategory.SCARFS, "Lightweight Cotton / Silk Scarf", 1, 2400),
        SeasonalEssentialRequirement(WardrobeCategory.BOTTOMS, "Everyday Chinos or Denim Pants", 1, 4500),
        SeasonalEssentialRequirement(WardrobeCategory.DRESSES_SUITS, "Spring Midi Dress or Smart Set", 1, 5200),
        SeasonalEssentialRequirement(WardrobeCategory.OUTERWEAR, "Light Trench or Knit Layer", 1, 5800),
        SeasonalEssentialRequirement(WardrobeCategory.SHOES, "Weather-Ready Spring Sneakers / Loafers", 1, 6400)
      )
      WardrobeSeason.SUMMER -> listOf(
        SeasonalEssentialRequirement(WardrobeCategory.TOPS, "Linen & Cotton Summer Tops", 2, 2600),
        SeasonalEssentialRequirement(WardrobeCategory.CAPS, "UV Sun Cap or Brimmed Hat", 1, 2200),
        SeasonalEssentialRequirement(WardrobeCategory.SCARFS, "Airy Linen Sun Wrap / Neck Scarf", 1, 2000),
        SeasonalEssentialRequirement(WardrobeCategory.BOTTOMS, "Lightweight Summer Pants / Shorts", 1, 3800),
        SeasonalEssentialRequirement(WardrobeCategory.DRESSES_SUITS, "Breezy Summer Sundress / Linen Suit", 1, 4800),
        SeasonalEssentialRequirement(WardrobeCategory.SHOES, "Breathable Summer Shoes / Sandals", 1, 5400)
      )
      WardrobeSeason.AUTUMN -> listOf(
        SeasonalEssentialRequirement(WardrobeCategory.TOPS, "Layered Long-Sleeve Shirts & Tops", 2, 3200),
        SeasonalEssentialRequirement(WardrobeCategory.CAPS, "Wool / Corduroy Autumn Cap", 1, 2400),
        SeasonalEssentialRequirement(WardrobeCategory.SCARFS, "Woven Autumn Neck Scarf", 1, 2800),
        SeasonalEssentialRequirement(WardrobeCategory.BOTTOMS, "Tailored Denim or Trousers", 1, 4800),
        SeasonalEssentialRequirement(WardrobeCategory.DRESSES_SUITS, "Knit Dress or Smart Layer Set", 1, 5600),
        SeasonalEssentialRequirement(WardrobeCategory.OUTERWEAR, "Merino Knit or Jacket", 1, 6500),
        SeasonalEssentialRequirement(WardrobeCategory.SHOES, "Closed-Toe Boots or Trainers", 1, 6800)
      )
      WardrobeSeason.WINTER -> listOf(
        SeasonalEssentialRequirement(WardrobeCategory.TOPS, "Thermal & Base Layer Tops", 2, 3400),
        SeasonalEssentialRequirement(WardrobeCategory.CAPS, "Warm Knit Beanie / Winter Cap", 1, 2400),
        SeasonalEssentialRequirement(WardrobeCategory.SCARFS, "Cashmere / Wool Winter Scarf", 1, 3600),
        SeasonalEssentialRequirement(WardrobeCategory.BOTTOMS, "Lined or Heavyweight Winter Pants", 1, 5200),
        SeasonalEssentialRequirement(WardrobeCategory.DRESSES_SUITS, "Winter Occasion Dress / Suit", 1, 6400),
        SeasonalEssentialRequirement(WardrobeCategory.OUTERWEAR, "Insulated Coat or Fleece Layer", 1, 8800),
        SeasonalEssentialRequirement(WardrobeCategory.SHOES, "Weatherproof Winter Boots / Shoes", 1, 7800)
      )
      WardrobeSeason.ALL_SEASON -> listOf(
        SeasonalEssentialRequirement(WardrobeCategory.TOPS, "Core Everyday Clothes & Tops", 2, 2800),
        SeasonalEssentialRequirement(WardrobeCategory.CAPS, "All-Season Cap / Hat", 1, 2200),
        SeasonalEssentialRequirement(WardrobeCategory.SCARFS, "Versatile Neck Scarf", 1, 2500),
        SeasonalEssentialRequirement(WardrobeCategory.BOTTOMS, "Core Pants & Denim", 1, 4500),
        SeasonalEssentialRequirement(WardrobeCategory.DRESSES_SUITS, "Versatile Dress or Smart Outfit", 1, 5400),
        SeasonalEssentialRequirement(WardrobeCategory.OUTERWEAR, "Layering Cardigan / Jacket", 1, 5800),
        SeasonalEssentialRequirement(WardrobeCategory.SHOES, "Everyday Walking Shoes", 1, 6200)
      )
    }
  }

  fun itemMatchesSeason(item: WardrobeItem, targetSeason: WardrobeSeason): Boolean {
    if (targetSeason == WardrobeSeason.ALL_SEASON) return true
    return item.season == targetSeason || item.season == WardrobeSeason.ALL_SEASON
  }

  fun evaluateSeasonalReadiness(
    items: List<WardrobeItem>,
    season: WardrobeSeason,
    memberIdFilter: String? = null,
    memberName: String = "Household"
  ): SeasonalReadinessReport {
    val memberItems = items.filter { item ->
      memberIdFilter.isNullOrBlank() ||
        item.ownerMemberId.isBlank() ||
        item.ownerMemberId == memberIdFilter
    }
    val requirements = seasonalRequirementsFor(season)
    val categories = requirements.map { req ->
      val matching = memberItems.filter { item ->
        item.category == req.category && itemMatchesSeason(item, season)
      }
      val cleanCount = matching.count { it.isWearableNow }
      SeasonalCategoryReadiness(
        requirement = req,
        matchingItems = matching,
        cleanReadyCount = cleanCount,
        totalOwnedCount = matching.size
      )
    }
    val satisfiedCount = categories.count { it.isSatisfied }
    val percent = if (categories.isEmpty()) 100 else ((satisfiedCount * 100f) / categories.size).toInt()
    return SeasonalReadinessReport(
      season = season,
      memberName = memberName,
      categories = categories,
      readinessPercent = percent.coerceIn(0, 100),
      missingRequirements = categories.filter { !it.isSatisfied }
    )
  }

  fun buildMissingSeasonalEssentialGroceryItem(
    season: WardrobeSeason,
    requirement: SeasonalEssentialRequirement,
    memberId: String = "",
    memberName: String = "Household",
    addedByMemberName: String = "Family"
  ): GroceryItem {
    val seasonSlug = season.name.lowercase(Locale.US)
    val catSlug = requirement.category.name.lowercase(Locale.US)
    val memberSlug = memberId.ifBlank { "shared" }
    return GroceryItem(
      id = "groc_wardrobe_season_${seasonSlug}_${catSlug}_$memberSlug",
      name = "${season.displayName}: ${requirement.label}",
      category = InventoryCategory.OTHER,
      quantity = 1.0,
      unit = "piece",
      estimatedCostCents = requirement.estimatedCostCents,
      actualCostCents = 0,
      isPurchased = false,
      isManual = true,
      sourceMealId = null,
      assignedMemberId = memberId.takeIf { it.isNotBlank() },
      assignedMemberName = memberName,
      addedByMemberName = addedByMemberName.ifBlank { "Family" },
      restockReason = GroceryRestockReason.MANUAL,
      currentStockSnapshot = 0.0,
      minStockSnapshot = requirement.recommendedCount.toDouble(),
      storageLocationName = "Wardrobe • ${season.displayName} (${requirement.category.displayName})"
    )
  }

  fun computeEffectiveExpiryDate(product: BodyCareProduct): String {
    if (product.expiryDate.isNotBlank()) return product.expiryDate.trim()
    if (product.openedDate.isNotBlank() && product.paoMonths > 0) {
      return addMonthsToIsoDate(product.openedDate.trim(), product.paoMonths)
    }
    return ""
  }

  fun assessProductExpiry(
    product: BodyCareProduct,
    todayDate: String = todayIsoDate(),
    warningDays: Int = 30
  ): BodyCareExpiryAssessment {
    val effective = computeEffectiveExpiryDate(product)
    if (effective.isBlank()) {
      return BodyCareExpiryAssessment(
        effectiveExpiryDate = "",
        state = ProductExpiryState.FRESH,
        daysRemaining = null
      )
    }
    val diffDays = UnitConverter.daysBetweenDates(todayDate, effective)
      ?: return BodyCareExpiryAssessment(effective, ProductExpiryState.FRESH, null)
    val state = when {
      diffDays < 0 -> ProductExpiryState.EXPIRED
      diffDays <= warningDays.coerceIn(7, 90) -> ProductExpiryState.EXPIRING_SOON
      else -> ProductExpiryState.FRESH
    }
    return BodyCareExpiryAssessment(
      effectiveExpiryDate = effective,
      state = state,
      daysRemaining = diffDays
    )
  }

  fun productNeedsRefill(
    product: BodyCareProduct,
    todayDate: String = todayIsoDate(),
    warningDays: Int = 30
  ): Boolean {
    if (product.stockLevel == StockLevel.LOW || product.stockLevel == StockLevel.EMPTY) return true
    val assessment = assessProductExpiry(product, todayDate, warningDays)
    return assessment.state != ProductExpiryState.FRESH
  }

  fun buildRefillGroceryItem(
    product: BodyCareProduct,
    addedByMemberName: String
  ): GroceryItem {
    val labelName = buildString {
      if (product.brand.isNotBlank()) {
        append(product.brand.trim())
        append(" ")
      }
      append(product.name.trim())
    }
    val reason = if (product.stockLevel == StockLevel.EMPTY) {
      GroceryRestockReason.OUT_OF_STOCK
    } else {
      GroceryRestockReason.LOW_STOCK
    }
    return GroceryItem(
      id = "groc_body_${product.id}",
      name = labelName,
      category = InventoryCategory.OTHER,
      quantity = 1.0,
      unit = "bottle",
      estimatedCostCents = product.estimatedCostCents.coerceAtLeast(0),
      actualCostCents = 0,
      isPurchased = false,
      isManual = true,
      sourceMealId = null,
      assignedMemberId = product.ownerMemberId.takeIf { it.isNotBlank() },
      assignedMemberName = product.ownerMemberName.takeIf { it.isNotBlank() }.orEmpty(),
      addedByMemberName = addedByMemberName.ifBlank { "Family" },
      restockReason = reason,
      currentStockSnapshot = if (product.stockLevel == StockLevel.EMPTY) 0.0 else 0.25,
      minStockSnapshot = 1.0,
      storageLocationName = "Body Care • ${product.category.displayName}"
    )
  }

  fun isRoutineScheduledForDayCode(routine: BodyCareRoutine, dayCode: String): Boolean {
    if (routine.daysOfWeek.isEmpty()) return true
    return routine.daysOfWeek.any { it.equals(dayCode, ignoreCase = true) }
  }

  fun routinesScheduledForDayCode(
    routines: List<BodyCareRoutine>,
    dayCode: String,
    memberIdFilter: String? = null
  ): List<BodyCareRoutine> {
    return routines.filter { routine ->
      val dayMatch = isRoutineScheduledForDayCode(routine, dayCode)
      val memberMatch = memberIdFilter.isNullOrBlank() ||
        routine.memberId.isBlank() ||
        routine.memberId == memberIdFilter
      dayMatch && memberMatch
    }.sortedWith(
      compareBy<BodyCareRoutine> { it.period.ordinal }.thenBy { it.reminderTime }
    )
  }

  fun groupRoutinesByPeriod(
    routines: List<BodyCareRoutine>
  ): Map<BodyCarePeriod, List<BodyCareRoutine>> {
    return BodyCarePeriod.entries.associateWith { period ->
      routines.filter { it.period == period }.sortedBy { it.reminderTime }
    }
  }

  fun computeMemberDailyRitualMinutes(
    routines: List<BodyCareRoutine>,
    members: List<FamilyMember>,
    dayCode: String
  ): Map<String, Int> {
    val scheduled = routines.filter { isRoutineScheduledForDayCode(it, dayCode) }
    val result = linkedMapOf<String, Int>()
    for (member in members) {
      val minutes = scheduled
        .filter { it.memberId == member.id || it.memberId.isBlank() }
        .sumOf { it.estimatedDurationMinutes.coerceAtLeast(3) }
      result[member.name] = minutes
    }
    return result
  }

  fun toggleRoutineStep(
    routine: BodyCareRoutine,
    stepId: String
  ): BodyCareRoutine {
    val currentItems = routine.resolvedStepItems
    val updatedItems = currentItems.map { item ->
      if (item.id == stepId) item.copy(isCompleted = !item.isCompleted) else item
    }
    return routine.copy(
      stepItems = updatedItems,
      steps = updatedItems.map { it.title }
    )
  }

  fun todayDayCode(): String {
    return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
      Calendar.MONDAY -> "MON"
      Calendar.TUESDAY -> "TUE"
      Calendar.WEDNESDAY -> "WED"
      Calendar.THURSDAY -> "THU"
      Calendar.FRIDAY -> "FRI"
      Calendar.SATURDAY -> "SAT"
      else -> "SUN"
    }
  }

  fun completeRoutineTransition(
    routine: BodyCareRoutine,
    actorMemberId: String,
    actorMemberName: String,
    ownerUid: String,
    todayDate: String = todayIsoDate(),
    nowMillis: Long = System.currentTimeMillis(),
    beforePhotoUri: String = "",
    afterPhotoUri: String = "",
    skinFeel: BodyCareSkinFeel = BodyCareSkinFeel.CALM_HYDRATED,
    diaryNotes: String = ""
  ): RoutineCompletionResult {
    val yesterday = addDaysToIsoDate(todayDate, -1)
    val nextStreak = when (routine.lastCompletedDate) {
      todayDate -> routine.streakDays.coerceAtLeast(1)
      yesterday -> routine.streakDays + 1
      else -> 1
    }
    val resolvedSteps = routine.resolvedStepItems
    val totalSteps = resolvedSteps.size
    val checkedSteps = resolvedSteps.count { it.isCompleted }.let {
      if (it == 0 && totalSteps > 0) totalSteps else it
    }
    val completedStepItems = resolvedSteps.map { it.copy(isCompleted = true) }
    val updatedRoutine = routine.copy(
      streakDays = nextStreak,
      lastCompletedDate = todayDate,
      stepItems = completedStepItems,
      steps = completedStepItems.map { it.title }
    )
    val log = BodyCareLog(
      id = "blog_${UUID.randomUUID()}",
      routineId = routine.id,
      routineTitle = routine.title,
      period = routine.period,
      memberId = actorMemberId.ifBlank { routine.memberId },
      memberName = actorMemberName.ifBlank { routine.memberName },
      ownerUid = ownerUid.ifBlank { routine.ownerUid },
      dateString = todayDate,
      timestampMillis = nowMillis,
      isPrivate = routine.isPrivate,
      beforePhotoUri = beforePhotoUri,
      afterPhotoUri = afterPhotoUri,
      skinFeel = skinFeel,
      diaryNotes = diaryNotes,
      completedStepsCount = checkedSteps,
      totalStepsCount = totalSteps
    )
    val streakNote = if (nextStreak >= 2) " (${nextStreak}-day streak)" else ""
    return RoutineCompletionResult(
      updatedRoutine = updatedRoutine,
      log = log,
      message = "Completed '${routine.title}'$streakNote."
    )
  }

  fun starterWardrobeItems(members: List<FamilyMember>): List<WardrobeItem> {
    val first = members.getOrNull(0)
    val second = members.getOrNull(1) ?: first
    val third = members.getOrNull(2) ?: first
    return listOf(
      WardrobeItem(
        id = "w_item_1",
        name = "Organic Linen Button-Down",
        category = WardrobeCategory.TOPS,
        season = WardrobeSeason.ALL_SEASON,
        color = "Ivory",
        size = "M",
        fabricCareNotes = "Cold gentle wash, hang dry",
        ownerMemberId = first?.id ?: "",
        ownerMemberName = first?.name ?: "Household Member",
        wearCountSinceWash = 0,
        totalWearCount = 9,
        maxWearsBeforeWash = 2,
        status = GarmentStatus.CLEAN,
        isFavorite = true
      ),
      WardrobeItem(
        id = "w_item_2",
        name = "Relaxed Indigo Denim",
        category = WardrobeCategory.BOTTOMS,
        season = WardrobeSeason.ALL_SEASON,
        color = "Indigo",
        size = "30",
        fabricCareNotes = "Wash inside out cold",
        ownerMemberId = first?.id ?: "",
        ownerMemberName = first?.name ?: "Household Member",
        wearCountSinceWash = 1,
        totalWearCount = 14,
        maxWearsBeforeWash = 4,
        status = GarmentStatus.WORN
      ),
      WardrobeItem(
        id = "w_item_3",
        name = "Merino Wool Crewneck",
        category = WardrobeCategory.OUTERWEAR,
        season = WardrobeSeason.AUTUMN,
        color = "Forest Sage",
        size = "L",
        fabricCareNotes = "Wool cycle, dry flat",
        ownerMemberId = second?.id ?: "",
        ownerMemberName = second?.name ?: "Household Member",
        wearCountSinceWash = 0,
        totalWearCount = 6,
        maxWearsBeforeWash = 5,
        status = GarmentStatus.CLEAN,
        isFavorite = true
      ),
      WardrobeItem(
        id = "w_item_4",
        name = "Everyday Canvas Trainers",
        category = WardrobeCategory.SHOES,
        season = WardrobeSeason.ALL_SEASON,
        color = "Oatmeal",
        size = "9",
        fabricCareNotes = "Spot clean canvas",
        ownerMemberId = third?.id ?: "",
        ownerMemberName = third?.name ?: "Household Member",
        wearCountSinceWash = 2,
        totalWearCount = 21,
        maxWearsBeforeWash = 10,
        status = GarmentStatus.CLEAN
      ),
      WardrobeItem(
        id = "w_item_5",
        name = "Soft Fleece Track Hoodie",
        category = WardrobeCategory.ACTIVEWEAR,
        season = WardrobeSeason.WINTER,
        color = "Ochre",
        size = "S",
        fabricCareNotes = "Tumble dry low",
        ownerMemberId = third?.id ?: "",
        ownerMemberName = third?.name ?: "Household Member",
        wearCountSinceWash = 1,
        totalWearCount = 8,
        maxWearsBeforeWash = 1,
        status = GarmentStatus.IN_WASH
      ),
      WardrobeItem(
        id = "w_item_6",
        name = "Heritage Cotton Sun Cap",
        category = WardrobeCategory.CAPS,
        season = WardrobeSeason.ALL_SEASON,
        color = "Camel",
        size = "One Size",
        fabricCareNotes = "Hand wash cold, air dry on form",
        ownerMemberId = first?.id ?: "",
        ownerMemberName = first?.name ?: "Household Member",
        wearCountSinceWash = 0,
        totalWearCount = 5,
        maxWearsBeforeWash = 6,
        status = GarmentStatus.CLEAN,
        isFavorite = true
      ),
      WardrobeItem(
        id = "w_item_7",
        name = "Cashmere Plaid Winter Scarf",
        category = WardrobeCategory.SCARFS,
        season = WardrobeSeason.WINTER,
        color = "Terracotta",
        size = "180cm",
        fabricCareNotes = "Cool wool hand wash, lay flat",
        ownerMemberId = second?.id ?: "",
        ownerMemberName = second?.name ?: "Household Member",
        wearCountSinceWash = 0,
        totalWearCount = 4,
        maxWearsBeforeWash = 8,
        status = GarmentStatus.CLEAN,
        isFavorite = true
      ),
      WardrobeItem(
        id = "w_item_8",
        name = "Botanical Midi Wrap Dress",
        category = WardrobeCategory.DRESSES_SUITS,
        season = WardrobeSeason.SPRING,
        color = "Forest Sage",
        size = "M",
        fabricCareNotes = "Delicate bag wash, steam warm",
        ownerMemberId = first?.id ?: "",
        ownerMemberName = first?.name ?: "Household Member",
        wearCountSinceWash = 0,
        totalWearCount = 3,
        maxWearsBeforeWash = 2,
        status = GarmentStatus.CLEAN,
        isFavorite = true
      )
    )
  }

  fun starterOutfits(
    members: List<FamilyMember>,
    todayDate: String = todayIsoDate()
  ): List<OutfitPlan> {
    val first = members.getOrNull(0)
    val second = members.getOrNull(1) ?: first
    return listOf(
      OutfitPlan(
        id = "w_outfit_1",
        dateString = todayDate,
        memberId = first?.id ?: "",
        memberName = first?.name ?: "Household Member",
        title = "Crisp Market Linen & Cap",
        occasion = "Daily Casual",
        weatherTag = "Warm & Sunny",
        itemIds = listOf("w_item_6", "w_item_1", "w_item_2", "w_item_4"),
        notes = "Comfortable morning errands look with sun cap",
        season = WardrobeSeason.SPRING,
        canvasMode = OutfitCanvasMode.HEAD_TO_TOE_SLOTS,
        canvasPlacements = listOf(
          OutfitCanvasPlacement("w_item_6", OutfitSlotRole.HEAD_CAP, 0.50f, 0.11f, 0.85f, 0f, 4),
          OutfitCanvasPlacement("w_item_1", OutfitSlotRole.UPPER_TOP, 0.50f, 0.36f, 1.0f, 0f, 2),
          OutfitCanvasPlacement("w_item_2", OutfitSlotRole.LOWER_PANTS, 0.50f, 0.64f, 1.0f, 0f, 1),
          OutfitCanvasPlacement("w_item_4", OutfitSlotRole.FEET_SHOES, 0.50f, 0.88f, 0.90f, 0f, 3)
        ),
        colorHarmonyNote = "Warm Neutral & Indigo Classic (96% Harmony)",
        aiStylistRationale = "Balances breathable ivory linen with indigo denim, camel sun cap, and oatmeal canvas trainers."
      ),
      OutfitPlan(
        id = "w_outfit_2",
        dateString = addDaysToIsoDate(todayDate, 1),
        memberId = second?.id ?: "",
        memberName = second?.name ?: "Household Member",
        title = "Evening Merino & Cashmere Scarf",
        occasion = "Dinner / Event",
        weatherTag = "Cool & Crisp",
        itemIds = listOf("w_item_7", "w_item_3", "w_item_2", "w_item_4"),
        notes = "Warm knit and scarf layers for Friday evening",
        season = WardrobeSeason.AUTUMN,
        canvasMode = OutfitCanvasMode.FREEFORM_COLLAGE,
        canvasPlacements = listOf(
          OutfitCanvasPlacement("w_item_7", OutfitSlotRole.NECK_SCARF, 0.52f, 0.22f, 0.95f, -4f, 4),
          OutfitCanvasPlacement("w_item_3", OutfitSlotRole.OUTER_LAYER, 0.48f, 0.42f, 1.05f, 2f, 3),
          OutfitCanvasPlacement("w_item_2", OutfitSlotRole.LOWER_PANTS, 0.50f, 0.68f, 1.0f, 0f, 1),
          OutfitCanvasPlacement("w_item_4", OutfitSlotRole.FEET_SHOES, 0.52f, 0.88f, 0.90f, 3f, 2)
        ),
        colorHarmonyNote = "Earth Botanical & Terracotta Contrast (94% Harmony)",
        aiStylistRationale = "Complementary forest sage merino knit paired with terracotta cashmere scarf and indigo denim."
      )
    )
  }

  fun starterCapsules(
    members: List<FamilyMember>,
    todayDate: String = todayIsoDate()
  ): List<WardrobeCapsule> {
    val first = members.firstOrNull()
    return listOf(
      WardrobeCapsule(
        id = "w_cap_1",
        title = "Weekend Family Getaway",
        capsuleType = CapsuleType.TRIP_PACKING,
        memberId = first?.id ?: "",
        memberName = first?.name ?: "Family",
        startDate = addDaysToIsoDate(todayDate, 3),
        endDate = addDaysToIsoDate(todayDate, 5),
        itemIds = listOf("w_item_1", "w_item_2", "w_item_3", "w_item_4"),
        packedItemIds = listOf("w_item_1"),
        extraChecklist = listOf("Travel toiletry pouch", "Phone charger", "Sunglasses"),
        completedChecklist = listOf("Phone charger"),
        notes = "Light carry-on mix-and-match essentials"
      )
    )
  }

  fun starterBodyCareRoutines(members: List<FamilyMember>): List<BodyCareRoutine> {
    val first = members.getOrNull(0)
    val third = members.getOrNull(2) ?: first
    val amSteps = listOf(
      BodyCareStepItem(
        id = "b_rout_am_1_s1",
        title = "Gentle amino cleanser massage",
        linkedProductId = "b_prod_3",
        linkedProductName = "Oat & Chamomile Body Wash",
        waitSeconds = 30,
        ingredientNote = "Lukewarm water only; pat damp"
      ),
      BodyCareStepItem(
        id = "b_rout_am_1_s2",
        title = "Vitamin C & peptide antioxidant serum",
        waitSeconds = 60,
        ingredientNote = "15% L-Ascorbic Acid + Ferulic boost"
      ),
      BodyCareStepItem(
        id = "b_rout_am_1_s3",
        title = "Ceramide barrier moisturizer lock",
        linkedProductId = "b_prod_2",
        linkedProductName = "Barrier Ceramide Cream",
        waitSeconds = 120,
        ingredientNote = "Let absorb 2m before mineral SPF"
      ),
      BodyCareStepItem(
        id = "b_rout_am_1_s4",
        title = "Broad-spectrum Mineral SPF 50+ two-finger rule",
        linkedProductId = "b_prod_1",
        linkedProductName = "Mineral Daily Fluid SPF 50",
        waitSeconds = 60,
        ingredientNote = "Zinc Oxide 18% — face, neck & ears"
      )
    )
    val pmSteps = listOf(
      BodyCareStepItem(
        id = "b_rout_pm_1_s1",
        title = "Oil-to-milk double cleanse (dissolve SPF)",
        waitSeconds = 45,
        ingredientNote = "Emulsify with warm water"
      ),
      BodyCareStepItem(
        id = "b_rout_pm_1_s2",
        title = "Soothing panthenol & hyaluronic essence",
        waitSeconds = 30,
        ingredientNote = "Apply on damp skin"
      ),
      BodyCareStepItem(
        id = "b_rout_pm_1_s3",
        title = "Niacinamide & Ceramide recovery seal",
        linkedProductId = "b_prod_2",
        linkedProductName = "Barrier Ceramide Cream",
        waitSeconds = 60,
        ingredientNote = "Ceramides NP/AP/EOP + 4% Niacinamide"
      )
    )
    val wkSteps = listOf(
      BodyCareStepItem(
        id = "b_rout_wk_1_s1",
        title = "Rosemary & jojoba scalp pre-wash massage",
        waitSeconds = 300,
        ingredientNote = "Stimulate circulation for 5 minutes"
      ),
      BodyCareStepItem(
        id = "b_rout_wk_1_s2",
        title = "Clarifying wash & Deep Repair Hair Mask wrap",
        linkedProductId = "b_prod_4",
        linkedProductName = "Deep Repair Hair Mask",
        waitSeconds = 600,
        ingredientNote = "Hydrolyzed keratin + argan — 10m warm towel"
      ),
      BodyCareStepItem(
        id = "b_rout_wk_1_s3",
        title = "Oat & Chamomile wash + dry brush body butter",
        linkedProductId = "b_prod_3",
        linkedProductName = "Oat & Chamomile Body Wash",
        waitSeconds = 60,
        ingredientNote = "Colloidal oatmeal soothing finish"
      )
    )
    return listOf(
      BodyCareRoutine(
        id = "b_rout_am_1",
        title = "Morning Hydration & SPF",
        period = BodyCarePeriod.MORNING,
        category = BodyCareCategory.SKINCARE,
        memberId = first?.id ?: "",
        memberName = first?.name ?: "Household Member",
        steps = amSteps.map { it.title },
        stepItems = amSteps,
        attachments = listOf(
          BodyCareAttachment(
            id = "b_att_am_1",
            title = "Dr. Lin Morning Barrier & UV Protocol",
            type = BodyCareDocumentType.DERM_NOTE,
            sourceOrDoctor = "Dr. Elena Lin, MD Dermatology",
            conflictWarning = "Wait 2 full minutes before layering mineral Zinc SPF over damp moisturizer to prevent pilling.",
            summaryNotes = "1. Cleanse gently without stripping lipids.\n2. Apply Vitamin C on dry skin.\n3. Seal with Ceramide cream.\n4. Finish with 2-finger length of Mineral SPF 50."
          ),
          BodyCareAttachment(
            id = "b_att_am_2",
            title = "Active Ingredient Layering & pH Chart",
            type = BodyCareDocumentType.INGREDIENT_GUIDE,
            sourceOrDoctor = "Clinical Skincare Reference",
            conflictWarning = "Do not mix Copper Peptides or Benzoyl Peroxide directly with pure L-Ascorbic Acid (Vitamin C).",
            summaryNotes = "Water-based serums first (lowest pH to neutral), followed by emulsions, barrier creams, and mineral UV filters."
          )
        ),
        estimatedDurationMinutes = 7,
        skinCyclingTag = "Daily Antioxidant + SPF",
        reminderTime = "07:30",
        reminderEnabled = true,
        streakDays = 4,
        notes = "Wait 2 minutes between moisturizer and sunscreen"
      ),
      BodyCareRoutine(
        id = "b_rout_pm_1",
        title = "Evening Wind-Down Repair",
        period = BodyCarePeriod.EVENING,
        category = BodyCareCategory.SKINCARE,
        memberId = first?.id ?: "",
        memberName = first?.name ?: "Household Member",
        steps = pmSteps.map { it.title },
        stepItems = pmSteps,
        attachments = listOf(
          BodyCareAttachment(
            id = "b_att_pm_1",
            title = "4-Night Skin Cycling & Barrier Recovery SOP",
            type = BodyCareDocumentType.ROUTINE_SOP_PDF,
            sourceOrDoctor = "Dr. Elena Lin, MD Dermatology",
            conflictWarning = "Never layer Retinoids on the same evening as AHA/BHA exfoliating acids. Nights 3 & 4 are strictly Ceramide barrier recovery.",
            summaryNotes = "Night 1: Gentle Exfoliation • Night 2: Retinoid Pea-Size • Nights 3 & 4: Ceramide & Panthenol Microbiome Recovery."
          )
        ),
        estimatedDurationMinutes = 9,
        skinCyclingTag = "Cycle Nights 3-4: Barrier Recovery",
        reminderTime = "21:15",
        reminderEnabled = true,
        streakDays = 3,
        notes = "Focus on lipid barrier repair and calm hydration"
      ),
      BodyCareRoutine(
        id = "b_rout_wk_1",
        title = "Sunday Scalp & Body Reset",
        period = BodyCarePeriod.WEEKLY,
        category = BodyCareCategory.HAIRCARE,
        memberId = third?.id ?: "",
        memberName = third?.name ?: "Household Member",
        daysOfWeek = listOf("SUN"),
        steps = wkSteps.map { it.title },
        stepItems = wkSteps,
        attachments = listOf(
          BodyCareAttachment(
            id = "b_att_wk_1",
            title = "Essential Oil Dilution & Scalp Patch-Test Card",
            type = BodyCareDocumentType.PATCH_TEST_CARD,
            sourceOrDoctor = "Holistic Trichology Guide",
            conflictWarning = "Always dilute rosemary essential oil to <= 2% in jojoba carrier oil; patch-test behind ear 24h prior.",
            summaryNotes = "Pre-wash oil protects hair shaft from hygral fatigue; follow with 10-minute keratin mask on mid-lengths to ends."
          )
        ),
        estimatedDurationMinutes = 20,
        skinCyclingTag = "Weekly Hair & Body Spa",
        reminderTime = "18:30",
        reminderEnabled = true,
        streakDays = 2
      )
    )
  }

  fun starterBodyCareProducts(
    members: List<FamilyMember>,
    todayDate: String = todayIsoDate()
  ): List<BodyCareProduct> {
    val first = members.firstOrNull()
    return listOf(
      BodyCareProduct(
        id = "b_prod_1",
        name = "Mineral Daily Fluid SPF 50",
        brand = "Botanica Lab",
        category = BodyCareCategory.SUN_CARE,
        stockLevel = StockLevel.LOW,
        ownerMemberId = first?.id ?: "",
        ownerMemberName = "Shared Bath",
        openedDate = addMonthsToIsoDate(todayDate, -5),
        paoMonths = 6,
        routinePeriodTag = "Morning AM",
        estimatedCostCents = 2400,
        notes = "Used daily by whole family",
        activeIngredients = "Non-Nano Zinc Oxide 18%, Ectoin, Bisabolol",
        conflictWarning = "Allow underneath moisturizer to set 2 min to prevent mineral pilling.",
        attachments = listOf(
          BodyCareAttachment(
            id = "b_prod_att_1",
            title = "UV Filter & PAO Stability Sheet",
            type = BodyCareDocumentType.PATCH_TEST_CARD,
            sourceOrDoctor = "Botanica Lab Clinical",
            conflictWarning = "Discard 6 months after opening or if exposed to direct heat > 38°C.",
            summaryNotes = "Broad-spectrum UVA/UVB PA++++ mineral fluid safe for sensitive and pediatric skin."
          )
        )
      ),
      BodyCareProduct(
        id = "b_prod_2",
        name = "Barrier Ceramide Cream",
        brand = "Pure Oasis",
        category = BodyCareCategory.SKINCARE,
        stockLevel = StockLevel.HALF,
        ownerMemberId = first?.id ?: "",
        ownerMemberName = first?.name ?: "Household Member",
        openedDate = addMonthsToIsoDate(todayDate, -2),
        paoMonths = 12,
        routinePeriodTag = "AM & PM",
        estimatedCostCents = 1900,
        activeIngredients = "Ceramides NP/AP/EOP (3:1:1), 4% Niacinamide, Squalane",
        conflictWarning = "Compatible with all actives; ideal buffer before or after retinoids."
      ),
      BodyCareProduct(
        id = "b_prod_3",
        name = "Oat & Chamomile Body Wash",
        brand = "Meadow",
        category = BodyCareCategory.BODY_BATH,
        stockLevel = StockLevel.FULL,
        ownerMemberId = "",
        ownerMemberName = "Shared Bath",
        openedDate = addMonthsToIsoDate(todayDate, -1),
        paoMonths = 12,
        routinePeriodTag = "Shower",
        estimatedCostCents = 1400,
        activeIngredients = "Colloidal Oatmeal 2%, Chamomile Bisabolol, Glycerin",
        conflictWarning = "Sulfate-free pH 5.5 — safe for eczema-prone skin."
      ),
      BodyCareProduct(
        id = "b_prod_4",
        name = "Deep Repair Hair Mask",
        brand = "Atelier Hair",
        category = BodyCareCategory.HAIRCARE,
        stockLevel = StockLevel.LOW,
        ownerMemberId = first?.id ?: "",
        ownerMemberName = first?.name ?: "Household Member",
        openedDate = addMonthsToIsoDate(todayDate, -11),
        paoMonths = 12,
        routinePeriodTag = "Weekly",
        estimatedCostCents = 2200,
        notes = "Expiring within a month",
        activeIngredients = "Hydrolyzed Keratin Peptides, Cold-Pressed Argan, Panthenol B5",
        conflictWarning = "Limit protein mask to 1x weekly to avoid brittle protein overload."
      )
    )
  }
}
