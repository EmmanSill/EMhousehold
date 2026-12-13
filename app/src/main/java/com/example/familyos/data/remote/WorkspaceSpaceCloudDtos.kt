package com.example.familyos.data.remote

import androidx.annotation.Keep
import com.example.familyos.data.local.JsonHelper
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.BodyCareCategory
import com.example.familyos.model.BodyCareLog
import com.example.familyos.model.BodyCarePeriod
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.BodyCareSkinFeel
import com.example.familyos.model.CapsuleType
import com.example.familyos.model.ChoreActivityLog
import com.example.familyos.model.ChoreAssignmentMode
import com.example.familyos.model.ChoreLogEntryType
import com.example.familyos.model.ChoreRecurrence
import com.example.familyos.model.ChoreReward
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.ChoreSupplyCategory
import com.example.familyos.model.ChoreSupplyItem
import com.example.familyos.model.ChoreTimeBlock
import com.example.familyos.model.ChoreZone
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.HouseholdActivityEvent
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.OutfitCanvasMode
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.SpaceWorkspace
import com.example.familyos.model.StockLevel
import com.example.familyos.model.WardrobeCapsule
import com.example.familyos.model.WardrobeCategory
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WardrobeSeason
import com.example.familyos.model.WishlistGoalPillar
import com.example.familyos.model.WishlistItem
import com.example.familyos.model.WishlistPriority
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudHouseholdActivity(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val actorName: String = "Household Member",
  val entityCategory: String = ActivityCategory.HOUSEHOLD.name,
  val actionType: String = ActivityAction.UPDATED.name,
  val summary: String = "",
  val deepLinkUri: String = "familyos://sync",
  val timestampMillis: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): HouseholdActivityEvent {
    val resolvedCategory = ActivityCategory.entries.firstOrNull { it.name == entityCategory }
      ?: ActivityCategory.HOUSEHOLD
    val resolvedAction = ActivityAction.entries.firstOrNull { it.name == actionType }
      ?: ActivityAction.UPDATED
    val resolvedTimestamp = if (timestampMillis > 0L) {
      timestampMillis
    } else {
      createdAt?.toDate()?.time ?: System.currentTimeMillis()
    }
    return HouseholdActivityEvent(
      id = id,
      userId = userId,
      householdId = householdId,
      actorName = actorName.ifBlank { "Household Member" },
      entityCategory = resolvedCategory,
      actionType = resolvedAction,
      summary = summary,
      deepLinkUri = deepLinkUri.ifBlank { resolvedCategory.defaultDeepLink },
      timestampMillis = resolvedTimestamp
    )
  }
}

@Keep
@IgnoreExtraProperties
data class CloudHouseholdChore(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val title: String = "",
  val description: String = "",
  val zone: String = ChoreZone.KITCHEN.name,
  val recurrence: String = ChoreRecurrence.DAILY.name,
  val assignmentMode: String = ChoreAssignmentMode.SMART_ROTATION.name,
  val assignedMemberId: String = "",
  val assignedMemberName: String = "",
  val assignedMemberIds: List<String> = emptyList(),
  val assignedMemberNames: List<String> = emptyList(),
  val rotationMemberIds: List<String> = emptyList(),
  val rotationIndex: Int = 0,
  val points: Int = 15,
  val dueDateString: String = "",
  val dueTime: String = "19:30",
  val reminderEnabled: Boolean = true,
  val requiresApproval: Boolean = false,
  val status: String = ChoreStatus.PENDING.name,
  val linkedMealId: String = "",
  val linkedMealTitle: String = "",
  val completedByMemberId: String = "",
  val completedByMemberName: String = "",
  val completedAtMillis: Long = 0L,
  val approvalNote: String = "",
  val streakBonusEligible: Boolean = true,
  val timeBlock: String = ChoreTimeBlock.EVENING.name,
  val estimatedDurationMinutes: Int = 15,
  val checklistJson: String = "[]",
  val attachmentsJson: String = "[]",
  val requiredSupplyIds: List<String> = emptyList(),
  val referencePhotoUri: String = "",
  val beforePhotoUri: String = "",
  val afterPhotoUri: String = "",
  val requirePhotoProof: Boolean = false,
  val scheduledDaysOfWeek: List<String> = emptyList(),
  val deleted: Boolean = false,
  val deletedAtMillis: Long = 0L,
  val deletedByMemberName: String = "",
  val lastAwardedLogIds: List<String> = emptyList(),
  val lastCompletionDueDate: String = "",
  val lastCompletionAssignedMemberId: String = "",
  val lastCompletionAssignedMemberName: String = "",
  val lastCompletionRotationIndex: Int = 0,
  val lastCompletionChecklistJson: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): HouseholdChore = HouseholdChore(
    id = id,
    title = title,
    description = description,
    zone = runCatching { ChoreZone.valueOf(zone) }.getOrDefault(ChoreZone.KITCHEN),
    recurrence = runCatching { ChoreRecurrence.valueOf(recurrence) }.getOrDefault(ChoreRecurrence.DAILY),
    assignmentMode = runCatching { ChoreAssignmentMode.valueOf(assignmentMode) }.getOrDefault(ChoreAssignmentMode.SMART_ROTATION),
    assignedMemberId = assignedMemberId.ifBlank { null },
    assignedMemberName = assignedMemberName,
    assignedMemberIds = assignedMemberIds,
    assignedMemberNames = assignedMemberNames,
    rotationMemberIds = rotationMemberIds,
    rotationIndex = rotationIndex,
    points = points,
    dueDateString = dueDateString,
    dueTime = dueTime,
    reminderEnabled = reminderEnabled,
    requiresApproval = requiresApproval,
    status = runCatching { ChoreStatus.valueOf(status) }.getOrDefault(ChoreStatus.PENDING),
    linkedMealId = linkedMealId.ifBlank { null },
    linkedMealTitle = linkedMealTitle,
    completedByMemberId = completedByMemberId,
    completedByMemberName = completedByMemberName,
    completedAtMillis = completedAtMillis,
    approvalNote = approvalNote,
    streakBonusEligible = streakBonusEligible,
    timeBlock = runCatching { ChoreTimeBlock.valueOf(timeBlock) }.getOrDefault(ChoreTimeBlock.EVENING),
    estimatedDurationMinutes = estimatedDurationMinutes.coerceAtLeast(1),
    checklist = JsonHelper.jsonToChoreChecklist(checklistJson),
    attachments = JsonHelper.jsonToChoreAttachments(attachmentsJson),
    requiredSupplyIds = requiredSupplyIds,
    referencePhotoUri = referencePhotoUri,
    beforePhotoUri = beforePhotoUri,
    afterPhotoUri = afterPhotoUri,
    requirePhotoProof = requirePhotoProof,
    scheduledDaysOfWeek = scheduledDaysOfWeek,
    isDeleted = deleted,
    deletedAtMillis = deletedAtMillis,
    deletedByMemberName = deletedByMemberName,
    lastAwardedLogIds = lastAwardedLogIds,
    lastCompletionDueDate = lastCompletionDueDate,
    lastCompletionAssignedMemberId = lastCompletionAssignedMemberId,
    lastCompletionAssignedMemberName = lastCompletionAssignedMemberName,
    lastCompletionRotationIndex = lastCompletionRotationIndex,
    lastCompletionChecklistJson = lastCompletionChecklistJson,
    createdByUid = userId,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

@Keep
@IgnoreExtraProperties
data class CloudChoreSupplyItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val name: String = "",
  val category: String = ChoreSupplyCategory.SURFACE_CLEANERS.name,
  val storageLocation: String = "Under Kitchen Sink",
  val stockLevel: String = StockLevel.FULL.name,
  val quantity: Double = 1.0,
  val unit: String = "bottles",
  val minQuantity: Double = 1.0,
  val estimatedCostCents: Long = 499L,
  val photoUri: String = "",
  val notes: String = "",
  val updatedByMemberName: String = "Family",
  val createdByMemberId: String = "",
  val createdByName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): ChoreSupplyItem = ChoreSupplyItem(
    id = id,
    name = name,
    category = runCatching { ChoreSupplyCategory.valueOf(category) }.getOrDefault(ChoreSupplyCategory.SURFACE_CLEANERS),
    storageLocation = storageLocation.ifBlank { "Under Kitchen Sink" },
    stockLevel = runCatching { StockLevel.valueOf(stockLevel) }.getOrDefault(StockLevel.FULL),
    quantity = quantity.coerceAtLeast(0.0),
    unit = unit.ifBlank { "bottles" },
    minQuantity = minQuantity.coerceAtLeast(0.0),
    estimatedCostCents = estimatedCostCents.toInt().coerceAtLeast(0),
    photoUri = photoUri,
    notes = notes,
    updatedByMemberName = updatedByMemberName.ifBlank { "Family" },
    createdByUid = userId,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

@Keep
@IgnoreExtraProperties
data class CloudChoreReward(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val title: String = "",
  val description: String = "",
  val pointCost: Int = 100,
  val iconKey: String = "star",
  val available: Boolean = true,
  val createdByName: String = "",
  val createdByMemberId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): ChoreReward = ChoreReward(
    id = id,
    title = title,
    description = description,
    pointCost = pointCost,
    iconKey = iconKey.ifBlank { "star" },
    isAvailable = available,
    createdByName = createdByName,
    createdByUid = userId,
    createdByMemberId = createdByMemberId
  )
}

@Keep
@IgnoreExtraProperties
data class CloudChoreLog(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val choreId: String = "",
  val rewardId: String = "",
  val memberId: String = "",
  val memberName: String = "",
  val entryType: String = ChoreLogEntryType.CHORE_COMPLETED.name,
  val title: String = "",
  val pointsDelta: Int = 0,
  val dateString: String = "",
  val timestampMillis: Long = 0L,
  val approvedByName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): ChoreActivityLog = ChoreActivityLog(
    id = id,
    choreId = choreId,
    rewardId = rewardId,
    memberId = memberId,
    memberName = memberName,
    entryType = runCatching { ChoreLogEntryType.valueOf(entryType) }.getOrDefault(ChoreLogEntryType.CHORE_COMPLETED),
    title = title,
    pointsDelta = pointsDelta,
    dateString = dateString,
    timestampMillis = if (timestampMillis > 0L) timestampMillis else (createdAt?.toDate()?.time ?: System.currentTimeMillis()),
    approvedByName = approvedByName
  )
}

@Keep
@IgnoreExtraProperties
data class CloudWardrobeItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val visibleToUids: List<String> = emptyList(),
  val name: String = "",
  val category: String = WardrobeCategory.TOPS.name,
  val season: String = WardrobeSeason.ALL_SEASON.name,
  val color: String = "",
  val size: String = "",
  val brand: String = "",
  val fabricCareNotes: String = "",
  val ownerMemberId: String = "",
  val ownerMemberName: String = "Household",
  val ownerUid: String = "",
  val wearCountSinceWash: Long = 0L,
  val totalWearCount: Long = 0L,
  val maxWearsBeforeWash: Long = 2L,
  val status: String = GarmentStatus.CLEAN.name,
  val privateItem: Boolean = false,
  val favorite: Boolean = false,
  val notes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): WardrobeItem {
    val rich = JsonHelper.decodeWardrobeItemRich(notes)
    return WardrobeItem(
      id = id,
      name = name,
      category = runCatching { WardrobeCategory.valueOf(category) }.getOrDefault(WardrobeCategory.TOPS),
      season = runCatching { WardrobeSeason.valueOf(season) }.getOrDefault(WardrobeSeason.ALL_SEASON),
      color = color,
      size = size,
      brand = brand,
      fabricCareNotes = fabricCareNotes,
      ownerMemberId = ownerMemberId,
      ownerMemberName = ownerMemberName.ifBlank { "Household" },
      ownerUid = ownerUid.ifBlank { userId },
      wearCountSinceWash = wearCountSinceWash.toInt().coerceAtLeast(0),
      totalWearCount = totalWearCount.toInt().coerceAtLeast(0),
      maxWearsBeforeWash = maxWearsBeforeWash.toInt().coerceAtLeast(1),
      status = runCatching { GarmentStatus.valueOf(status) }.getOrDefault(GarmentStatus.CLEAN),
      isPrivate = privateItem,
      isFavorite = favorite,
      notes = rich.notes,
      photoUri = rich.photoUri,
      cutoutPhotoUri = rich.cutoutPhotoUri,
      cutoutThreshold = rich.cutoutThreshold.coerceIn(10, 95),
      featherEdges = rich.featherEdges,
      createdByUid = userId.ifBlank { ownerUid },
      createdByMemberId = ownerMemberId,
      createdByName = ownerMemberName.ifBlank { "Household" }
    )
  }
}

@Keep
@IgnoreExtraProperties
data class CloudOutfitPlan(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val visibleToUids: List<String> = emptyList(),
  val dateString: String = "",
  val memberId: String = "",
  val memberName: String = "Household",
  val ownerUid: String = "",
  val title: String = "",
  val occasion: String = "Daily",
  val weatherTag: String = "Mild",
  val itemIds: List<String> = emptyList(),
  val wornCompleted: Boolean = false,
  val privateItem: Boolean = false,
  val notes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): OutfitPlan {
    val rich = JsonHelper.decodeOutfitPlanRich(notes)
    return OutfitPlan(
      id = id,
      dateString = dateString,
      memberId = memberId,
      memberName = memberName.ifBlank { "Household" },
      ownerUid = ownerUid.ifBlank { userId },
      title = title,
      occasion = occasion,
      weatherTag = weatherTag,
      itemIds = itemIds,
      isWornCompleted = wornCompleted,
      isPrivate = privateItem,
      notes = rich.notes,
      season = runCatching { WardrobeSeason.valueOf(rich.season) }.getOrDefault(WardrobeSeason.ALL_SEASON),
      canvasMode = runCatching { OutfitCanvasMode.valueOf(rich.canvasMode) }.getOrDefault(OutfitCanvasMode.HEAD_TO_TOE_SLOTS),
      canvasPlacements = rich.canvasPlacements,
      colorHarmonyNote = rich.colorHarmonyNote,
      aiStylistRationale = rich.aiStylistRationale,
      createdByUid = userId.ifBlank { ownerUid },
      createdByMemberId = memberId,
      createdByName = memberName.ifBlank { "Household" }
    )
  }
}

@Keep
@IgnoreExtraProperties
data class CloudWardrobeCapsule(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val visibleToUids: List<String> = emptyList(),
  val title: String = "",
  val capsuleType: String = CapsuleType.TRIP_PACKING.name,
  val memberId: String = "",
  val memberName: String = "Household",
  val ownerUid: String = "",
  val startDate: String = "",
  val endDate: String = "",
  val itemIds: List<String> = emptyList(),
  val packedItemIds: List<String> = emptyList(),
  val extraChecklist: List<String> = emptyList(),
  val completedChecklist: List<String> = emptyList(),
  val privateItem: Boolean = false,
  val notes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): WardrobeCapsule = WardrobeCapsule(
    id = id,
    title = title,
    capsuleType = runCatching { CapsuleType.valueOf(capsuleType) }.getOrDefault(CapsuleType.TRIP_PACKING),
    memberId = memberId,
    memberName = memberName.ifBlank { "Household" },
    ownerUid = ownerUid.ifBlank { userId },
    startDate = startDate,
    endDate = endDate,
    itemIds = itemIds,
    packedItemIds = packedItemIds,
    extraChecklist = extraChecklist,
    completedChecklist = completedChecklist,
    isPrivate = privateItem,
    notes = notes,
    createdByUid = userId.ifBlank { ownerUid },
    createdByMemberId = memberId,
    createdByName = memberName.ifBlank { "Household" }
  )
}

@Keep
@IgnoreExtraProperties
data class CloudBodyCareRoutine(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val visibleToUids: List<String> = emptyList(),
  val title: String = "",
  val period: String = BodyCarePeriod.MORNING.name,
  val category: String = BodyCareCategory.SKINCARE.name,
  val memberId: String = "",
  val memberName: String = "Household",
  val ownerUid: String = "",
  val daysOfWeek: List<String> = emptyList(),
  val steps: List<String> = emptyList(),
  val reminderTime: String = "07:30",
  val reminderEnabled: Boolean = true,
  val streakDays: Long = 0L,
  val lastCompletedDate: String = "",
  val privateItem: Boolean = false,
  val notes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): BodyCareRoutine {
    val rich = JsonHelper.decodeBodyCareRoutineNotesRich(notes, steps)
    return BodyCareRoutine(
      id = id,
      title = title,
      period = runCatching { BodyCarePeriod.valueOf(period) }.getOrDefault(BodyCarePeriod.MORNING),
      category = runCatching { BodyCareCategory.valueOf(category) }.getOrDefault(BodyCareCategory.SKINCARE),
      memberId = memberId,
      memberName = memberName.ifBlank { "Household" },
      ownerUid = ownerUid.ifBlank { userId },
      daysOfWeek = daysOfWeek,
      steps = rich.steps.ifEmpty { steps },
      reminderTime = reminderTime.ifBlank { "07:30" },
      reminderEnabled = reminderEnabled,
      streakDays = streakDays.toInt().coerceAtLeast(0),
      lastCompletedDate = lastCompletedDate,
      isPrivate = privateItem,
      notes = rich.notes,
      stepItems = rich.stepItems,
      attachments = rich.attachments,
      referencePhotoUri = rich.referencePhotoUri,
      estimatedDurationMinutes = rich.estimatedDurationMinutes.coerceAtLeast(1),
      skinCyclingTag = rich.skinCyclingTag,
      createdByUid = userId.ifBlank { ownerUid },
      createdByMemberId = memberId,
      createdByName = memberName.ifBlank { "Household" }
    )
  }
}

@Keep
@IgnoreExtraProperties
data class CloudBodyCareProduct(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val visibleToUids: List<String> = emptyList(),
  val name: String = "",
  val brand: String = "",
  val category: String = BodyCareCategory.SKINCARE.name,
  val stockLevel: String = StockLevel.FULL.name,
  val ownerMemberId: String = "",
  val ownerMemberName: String = "Shared Bath",
  val ownerUid: String = "",
  val openedDate: String = "",
  val paoMonths: Long = 12L,
  val expiryDate: String = "",
  val routinePeriodTag: String = "AM & PM",
  val estimatedCostCents: Long = 0L,
  val privateItem: Boolean = false,
  val notes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): BodyCareProduct {
    val rich = JsonHelper.decodeBodyCareProductRich(notes)
    return BodyCareProduct(
      id = id,
      name = name,
      brand = brand,
      category = runCatching { BodyCareCategory.valueOf(category) }.getOrDefault(BodyCareCategory.SKINCARE),
      stockLevel = runCatching { StockLevel.valueOf(stockLevel) }.getOrDefault(StockLevel.FULL),
      ownerMemberId = ownerMemberId,
      ownerMemberName = ownerMemberName.ifBlank { "Shared Bath" },
      ownerUid = ownerUid.ifBlank { userId },
      openedDate = openedDate,
      paoMonths = paoMonths.toInt().coerceAtLeast(0),
      expiryDate = expiryDate,
      routinePeriodTag = routinePeriodTag,
      estimatedCostCents = estimatedCostCents.toInt().coerceAtLeast(0),
      isPrivate = privateItem,
      notes = rich.notes,
      referencePhotoUri = rich.referencePhotoUri,
      activeIngredients = rich.activeIngredients,
      conflictWarning = rich.conflictWarning,
      attachments = rich.attachments,
      createdByUid = userId.ifBlank { ownerUid },
      createdByMemberId = ownerMemberId,
      createdByName = ownerMemberName.ifBlank { "Shared Bath" }
    )
  }
}

@Keep
@IgnoreExtraProperties
data class CloudBodyCareLog(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val visibleToUids: List<String> = emptyList(),
  val routineId: String = "",
  val routineTitle: String = "",
  val period: String = BodyCarePeriod.MORNING.name,
  val memberId: String = "",
  val memberName: String = "Household",
  val ownerUid: String = "",
  val dateString: String = "",
  val timestampMillis: Long = 0L,
  val privateItem: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): BodyCareLog {
    val rich = JsonHelper.decodeBodyCareLogRich(routineTitle)
    return BodyCareLog(
      id = id,
      routineId = routineId,
      routineTitle = rich.routineTitle.ifBlank { routineTitle },
      period = runCatching { BodyCarePeriod.valueOf(period) }.getOrDefault(BodyCarePeriod.MORNING),
      memberId = memberId,
      memberName = memberName.ifBlank { "Household" },
      ownerUid = ownerUid.ifBlank { userId },
      dateString = dateString,
      timestampMillis = if (timestampMillis > 0L) timestampMillis else (createdAt?.toDate()?.time ?: System.currentTimeMillis()),
      isPrivate = privateItem,
      beforePhotoUri = rich.beforePhotoUri,
      afterPhotoUri = rich.afterPhotoUri,
      skinFeel = runCatching { BodyCareSkinFeel.valueOf(rich.skinFeel) }.getOrDefault(BodyCareSkinFeel.CALM_HYDRATED),
      diaryNotes = rich.diaryNotes,
      completedStepsCount = rich.completedStepsCount,
      totalStepsCount = rich.totalStepsCount,
      createdByUid = userId.ifBlank { ownerUid },
      createdByMemberId = memberId,
      createdByName = memberName.ifBlank { "Household" }
    )
  }
}

@Keep
@IgnoreExtraProperties
data class CloudWishlistItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val visibleToUids: List<String> = emptyList(),
  val space: String = SpaceWorkspace.KITCHEN.name,
  val title: String = "",
  val categoryTag: String = "General",
  val goalPillars: List<String> = listOf(WishlistGoalPillar.ORGANIZATION.name),
  val priority: String = WishlistPriority.HIGH_IMPACT.name,
  val estimatedCostCents: Long = 0L,
  val rationale: String = "",
  val notes: String = "",
  val aiSuggested: Boolean = false,
  val purchased: Boolean = false,
  val purchasedAtMillis: Long = 0L,
  val privateItem: Boolean = false,
  val ownerMemberId: String = "",
  val ownerMemberName: String = "",
  val ownerUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): WishlistItem {
    val parsedPillars = goalPillars.mapNotNull { WishlistGoalPillar.fromWireValue(it) }
      .distinct()
      .ifEmpty { listOf(WishlistGoalPillar.ORGANIZATION) }
    val now = System.currentTimeMillis()
    val effectiveUid = userId.ifBlank { ownerUid }
    return WishlistItem(
      id = id,
      space = runCatching { SpaceWorkspace.valueOf(space) }.getOrDefault(SpaceWorkspace.KITCHEN),
      title = title,
      categoryTag = categoryTag.ifBlank { "General" },
      goalPillars = parsedPillars,
      priority = WishlistPriority.fromWireValue(priority),
      estimatedCostCents = estimatedCostCents.toInt().coerceAtLeast(0),
      rationale = rationale,
      notes = notes,
      aiSuggested = aiSuggested,
      purchased = purchased,
      purchasedAtMillis = purchasedAtMillis.coerceAtLeast(0L),
      isPrivate = privateItem,
      ownerMemberId = ownerMemberId,
      ownerMemberName = ownerMemberName,
      ownerUid = ownerUid.ifBlank { userId },
      createdByUid = effectiveUid,
      createdByMemberId = createdByMemberId.ifBlank { ownerMemberId },
      createdByName = createdByName.ifBlank { ownerMemberName },
      createdAtMillis = createdAt?.toDate()?.time ?: now,
      updatedAtMillis = updatedAt?.toDate()?.time ?: now
    )
  }
}

@Keep
@IgnoreExtraProperties
data class CloudHouseholdPermissions(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val adminUids: List<String> = emptyList(),
  val policyJson: String = "{}",
  val memberPolicies: Map<String, Map<String, Any>> = emptyMap(),
  val lastResetEpochMillis: Long = 0L,
  val lastResetSpaces: List<String> = emptyList(),
  val lastResetByName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): com.example.familyos.model.HouseholdPermissionsPolicy {
    val base = com.example.familyos.model.GovernancePolicySerializer.fromJson(policyJson)
    return base.copy(
      adminUids = adminUids.ifEmpty { base.adminUids }.distinct(),
      lastResetEpochMillis = maxOf(lastResetEpochMillis, base.lastResetEpochMillis),
      lastResetSpaces = lastResetSpaces.ifEmpty { base.lastResetSpaces },
      lastResetByName = lastResetByName.ifBlank { base.lastResetByName },
      appBranding = base.appBranding.sanitized()
    )
  }
}

@Keep
@IgnoreExtraProperties
data class CloudAdminAuditLog(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val actionName: String = "ROLE_UPDATED",
  val categoryName: String = "ACCESS_ROLES",
  val actorName: String = "Household Admin",
  val actorRoleBadge: String = "ADMIN",
  val targetLabel: String = "",
  val summary: String = "",
  val timestampMillis: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): com.example.familyos.model.AdminAuditLogEntry {
    val action = com.example.familyos.model.AdminAuditAction.entries
      .firstOrNull { it.name == actionName }
      ?: com.example.familyos.model.AdminAuditAction.ROLE_UPDATED
    val category = com.example.familyos.model.AdminAuditCategory.entries
      .firstOrNull { it.name == categoryName }
      ?: action.defaultCategory
    return com.example.familyos.model.AdminAuditLogEntry(
      id = id,
      action = action,
      category = category,
      actorUid = userId,
      actorName = actorName.ifBlank { "Household Admin" },
      actorRoleBadge = actorRoleBadge.ifBlank { "ADMIN" },
      targetLabel = targetLabel,
      summary = summary,
      timestampMillis = timestampMillis.takeIf { it > 0L } ?: (createdAt?.toDate()?.time ?: System.currentTimeMillis())
    )
  }
}

object AdminAuditCloudPayloadMapper {
  fun createPayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    entry: com.example.familyos.model.AdminAuditLogEntry
  ): Map<String, Any> = mapOf(
    "userId" to uid,
    "householdId" to householdId,
    "memberUids" to memberUids,
    "actionName" to entry.action.name,
    "categoryName" to entry.category.name,
    "actorName" to entry.actorName.trim().take(80).ifBlank { "Household Admin" },
    "actorRoleBadge" to entry.actorRoleBadge.trim().take(40).ifBlank { "ADMIN" },
    "targetLabel" to entry.targetLabel.trim().take(120),
    "summary" to entry.summary.trim().take(280).ifBlank { entry.action.displayName },
    "timestampMillis" to entry.timestampMillis.coerceAtLeast(0L),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
  )
}
