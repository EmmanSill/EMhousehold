package com.example.familyos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.familyos.model.BodyCareCategory
import com.example.familyos.model.BodyCareLog
import com.example.familyos.model.BodyCarePeriod
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.CapsuleType
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.StockLevel
import com.example.familyos.model.WardrobeCapsule
import com.example.familyos.model.WardrobeCategory
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WardrobeSeason

@Entity(
  tableName = "wardrobe_items",
  indices = [
    Index(value = ["category"]),
    Index(value = ["status"]),
    Index(value = ["ownerMemberId"])
  ]
)
data class WardrobeItemEntity(
  @PrimaryKey val id: String,
  val name: String,
  val category: String = "TOPS",
  val season: String = "ALL_SEASON",
  val color: String = "",
  val size: String = "",
  val brand: String = "",
  val fabricCareNotes: String = "",
  val ownerMemberId: String = "",
  val ownerMemberName: String = "Household",
  val ownerUid: String = "",
  val wearCountSinceWash: Int = 0,
  val totalWearCount: Int = 0,
  val maxWearsBeforeWash: Int = 2,
  val status: String = "CLEAN",
  val isPrivate: Boolean = false,
  val isFavorite: Boolean = false,
  val notes: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(
  tableName = "wardrobe_outfits",
  indices = [
    Index(value = ["dateString"]),
    Index(value = ["memberId"])
  ]
)
data class OutfitPlanEntity(
  @PrimaryKey val id: String,
  val dateString: String,
  val memberId: String = "",
  val memberName: String = "Household",
  val ownerUid: String = "",
  val title: String,
  val occasion: String = "Daily",
  val weatherTag: String = "Mild",
  val itemIdsJson: String = "[]",
  val isWornCompleted: Boolean = false,
  val isPrivate: Boolean = false,
  val notes: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(
  tableName = "wardrobe_capsules",
  indices = [
    Index(value = ["capsuleType"]),
    Index(value = ["memberId"])
  ]
)
data class WardrobeCapsuleEntity(
  @PrimaryKey val id: String,
  val title: String,
  val capsuleType: String = "TRIP_PACKING",
  val memberId: String = "",
  val memberName: String = "Household",
  val ownerUid: String = "",
  val startDate: String = "",
  val endDate: String = "",
  val itemIdsJson: String = "[]",
  val packedItemIdsJson: String = "[]",
  val extraChecklistJson: String = "[]",
  val completedChecklistJson: String = "[]",
  val isPrivate: Boolean = false,
  val notes: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(
  tableName = "body_care_routines",
  indices = [
    Index(value = ["period"]),
    Index(value = ["memberId"])
  ]
)
data class BodyCareRoutineEntity(
  @PrimaryKey val id: String,
  val title: String,
  val period: String = "MORNING",
  val category: String = "SKINCARE",
  val memberId: String = "",
  val memberName: String = "Household",
  val ownerUid: String = "",
  val daysOfWeekJson: String = "[]",
  val stepsJson: String = "[]",
  val reminderTime: String = "07:30",
  val reminderEnabled: Boolean = true,
  val streakDays: Int = 0,
  val lastCompletedDate: String = "",
  val isPrivate: Boolean = false,
  val notes: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(
  tableName = "body_care_products",
  indices = [
    Index(value = ["category"]),
    Index(value = ["stockLevel"])
  ]
)
data class BodyCareProductEntity(
  @PrimaryKey val id: String,
  val name: String,
  val brand: String = "",
  val category: String = "SKINCARE",
  val stockLevel: String = "FULL",
  val ownerMemberId: String = "",
  val ownerMemberName: String = "Shared Bath",
  val ownerUid: String = "",
  val openedDate: String = "",
  val paoMonths: Int = 12,
  val expiryDate: String = "",
  val routinePeriodTag: String = "AM & PM",
  val estimatedCostCents: Int = 0,
  val isPrivate: Boolean = false,
  val notes: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(
  tableName = "body_care_logs",
  indices = [
    Index(value = ["routineId"]),
    Index(value = ["dateString"]),
    Index(value = ["timestampMillis"])
  ]
)
data class BodyCareLogEntity(
  @PrimaryKey val id: String,
  val routineId: String,
  val routineTitle: String,
  val period: String = "MORNING",
  val memberId: String = "",
  val memberName: String = "Household",
  val ownerUid: String = "",
  val dateString: String,
  val timestampMillis: Long = 0L,
  val isPrivate: Boolean = false,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

fun WardrobeItemEntity.toModel(): WardrobeItem {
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
    ownerMemberName = ownerMemberName,
    ownerUid = ownerUid,
    wearCountSinceWash = wearCountSinceWash,
    totalWearCount = totalWearCount,
    maxWearsBeforeWash = maxWearsBeforeWash,
    status = runCatching { GarmentStatus.valueOf(status) }.getOrDefault(GarmentStatus.CLEAN),
    isPrivate = isPrivate,
    isFavorite = isFavorite,
    notes = rich.notes,
    photoUri = rich.photoUri,
    cutoutPhotoUri = rich.cutoutPhotoUri,
    cutoutThreshold = rich.cutoutThreshold,
    featherEdges = rich.featherEdges,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

fun WardrobeItem.toEntity(): WardrobeItemEntity {
  val encodedNotes = JsonHelper.encodeWardrobeItemRich(
    WardrobeItemRichPayload(
      notes = notes,
      photoUri = photoUri,
      cutoutPhotoUri = cutoutPhotoUri,
      cutoutThreshold = cutoutThreshold,
      featherEdges = featherEdges
    )
  )
  return WardrobeItemEntity(
    id = id,
    name = name,
    category = category.name,
    season = season.name,
    color = color,
    size = size,
    brand = brand,
    fabricCareNotes = fabricCareNotes,
    ownerMemberId = ownerMemberId,
    ownerMemberName = ownerMemberName,
    ownerUid = ownerUid,
    wearCountSinceWash = wearCountSinceWash,
    totalWearCount = totalWearCount,
    maxWearsBeforeWash = maxWearsBeforeWash,
    status = status.name,
    isPrivate = isPrivate,
    isFavorite = isFavorite,
    notes = encodedNotes,
    createdByUid = effectiveCreatedByUid,
    createdByMemberId = effectiveCreatedByMemberId,
    createdByName = effectiveCreatedByName
  )
}

fun OutfitPlanEntity.toModel(): OutfitPlan {
  val rich = JsonHelper.decodeOutfitPlanRich(notes)
  val resolvedSeason = runCatching { WardrobeSeason.valueOf(rich.season) }.getOrDefault(WardrobeSeason.ALL_SEASON)
  val resolvedMode = runCatching {
    com.example.familyos.model.OutfitCanvasMode.valueOf(rich.canvasMode)
  }.getOrDefault(com.example.familyos.model.OutfitCanvasMode.HEAD_TO_TOE_SLOTS)
  val parsedItemIds = JsonHelper.jsonToStringList(itemIdsJson)
  val finalItemIds = if (parsedItemIds.isNotEmpty()) {
    parsedItemIds
  } else {
    rich.canvasPlacements.map { it.itemId }.distinct()
  }
  return OutfitPlan(
    id = id,
    dateString = dateString,
    memberId = memberId,
    memberName = memberName,
    ownerUid = ownerUid,
    title = title,
    occasion = occasion,
    weatherTag = weatherTag,
    itemIds = finalItemIds,
    isWornCompleted = isWornCompleted,
    isPrivate = isPrivate,
    notes = rich.notes,
    season = resolvedSeason,
    canvasMode = resolvedMode,
    canvasPlacements = rich.canvasPlacements,
    colorHarmonyNote = rich.colorHarmonyNote,
    aiStylistRationale = rich.aiStylistRationale,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

fun OutfitPlan.toEntity(): OutfitPlanEntity {
  val normalizedIds = if (itemIds.isNotEmpty()) {
    itemIds
  } else {
    canvasPlacements.map { it.itemId }.distinct()
  }
  val encodedNotes = JsonHelper.encodeOutfitPlanRich(
    OutfitPlanRichPayload(
      notes = notes,
      season = season.name,
      canvasMode = canvasMode.name,
      canvasPlacements = canvasPlacements,
      colorHarmonyNote = colorHarmonyNote,
      aiStylistRationale = aiStylistRationale
    )
  )
  return OutfitPlanEntity(
    id = id,
    dateString = dateString,
    memberId = memberId,
    memberName = memberName,
    ownerUid = ownerUid,
    title = title,
    occasion = occasion,
    weatherTag = weatherTag,
    itemIdsJson = JsonHelper.stringListToJson(normalizedIds),
    isWornCompleted = isWornCompleted,
    isPrivate = isPrivate,
    notes = encodedNotes,
    createdByUid = effectiveCreatedByUid,
    createdByMemberId = effectiveCreatedByMemberId,
    createdByName = effectiveCreatedByName
  )
}

fun WardrobeCapsuleEntity.toModel(): WardrobeCapsule = WardrobeCapsule(
  id = id,
  title = title,
  capsuleType = runCatching { CapsuleType.valueOf(capsuleType) }.getOrDefault(CapsuleType.TRIP_PACKING),
  memberId = memberId,
  memberName = memberName,
  ownerUid = ownerUid,
  startDate = startDate,
  endDate = endDate,
  itemIds = JsonHelper.jsonToStringList(itemIdsJson),
  packedItemIds = JsonHelper.jsonToStringList(packedItemIdsJson),
  extraChecklist = JsonHelper.jsonToStringList(extraChecklistJson),
  completedChecklist = JsonHelper.jsonToStringList(completedChecklistJson),
  isPrivate = isPrivate,
  notes = notes,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun WardrobeCapsule.toEntity(): WardrobeCapsuleEntity = WardrobeCapsuleEntity(
  id = id,
  title = title,
  capsuleType = capsuleType.name,
  memberId = memberId,
  memberName = memberName,
  ownerUid = ownerUid,
  startDate = startDate,
  endDate = endDate,
  itemIdsJson = JsonHelper.stringListToJson(itemIds),
  packedItemIdsJson = JsonHelper.stringListToJson(packedItemIds),
  extraChecklistJson = JsonHelper.stringListToJson(extraChecklist),
  completedChecklistJson = JsonHelper.stringListToJson(completedChecklist),
  isPrivate = isPrivate,
  notes = notes,
  createdByUid = effectiveCreatedByUid,
  createdByMemberId = effectiveCreatedByMemberId,
  createdByName = effectiveCreatedByName
)

fun BodyCareRoutineEntity.toModel(): BodyCareRoutine {
  val rich = JsonHelper.decodeBodyCareRoutineRich(stepsJson)
  val resolvedSteps = if (rich.steps.isNotEmpty()) {
    rich.steps
  } else {
    rich.stepItems.map { it.title }
  }
  return BodyCareRoutine(
    id = id,
    title = title,
    period = runCatching { BodyCarePeriod.valueOf(period) }.getOrDefault(BodyCarePeriod.MORNING),
    category = runCatching { BodyCareCategory.valueOf(category) }.getOrDefault(BodyCareCategory.SKINCARE),
    memberId = memberId,
    memberName = memberName,
    ownerUid = ownerUid,
    daysOfWeek = JsonHelper.jsonToStringList(daysOfWeekJson),
    steps = resolvedSteps,
    stepItems = rich.stepItems,
    attachments = rich.attachments,
    referencePhotoUri = rich.referencePhotoUri,
    estimatedDurationMinutes = rich.estimatedDurationMinutes.coerceAtLeast(1),
    skinCyclingTag = rich.skinCyclingTag,
    reminderTime = reminderTime,
    reminderEnabled = reminderEnabled,
    streakDays = streakDays,
    lastCompletedDate = lastCompletedDate,
    isPrivate = isPrivate,
    notes = notes,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

fun BodyCareRoutine.toEntity(): BodyCareRoutineEntity {
  val normalizedStepItems = resolvedStepItems
  val normalizedSteps = if (steps.isNotEmpty()) steps else normalizedStepItems.map { it.title }
  val richJson = JsonHelper.encodeBodyCareRoutineRich(
    BodyCareRoutineRichPayload(
      steps = normalizedSteps,
      stepItems = normalizedStepItems,
      attachments = attachments,
      referencePhotoUri = referencePhotoUri,
      estimatedDurationMinutes = estimatedDurationMinutes.coerceAtLeast(1),
      skinCyclingTag = skinCyclingTag
    )
  )
  return BodyCareRoutineEntity(
    id = id,
    title = title,
    period = period.name,
    category = category.name,
    memberId = memberId,
    memberName = memberName,
    ownerUid = ownerUid,
    daysOfWeekJson = JsonHelper.stringListToJson(daysOfWeek),
    stepsJson = richJson,
    reminderTime = reminderTime,
    reminderEnabled = reminderEnabled,
    streakDays = streakDays,
    lastCompletedDate = lastCompletedDate,
    isPrivate = isPrivate,
    notes = notes,
    createdByUid = effectiveCreatedByUid,
    createdByMemberId = effectiveCreatedByMemberId,
    createdByName = effectiveCreatedByName
  )
}

fun BodyCareProductEntity.toModel(): BodyCareProduct {
  val rich = JsonHelper.decodeBodyCareProductRich(notes)
  return BodyCareProduct(
    id = id,
    name = name,
    brand = brand,
    category = runCatching { BodyCareCategory.valueOf(category) }.getOrDefault(BodyCareCategory.SKINCARE),
    stockLevel = runCatching { StockLevel.valueOf(stockLevel) }.getOrDefault(StockLevel.FULL),
    ownerMemberId = ownerMemberId,
    ownerMemberName = ownerMemberName,
    ownerUid = ownerUid,
    openedDate = openedDate,
    paoMonths = paoMonths,
    expiryDate = expiryDate,
    routinePeriodTag = routinePeriodTag,
    estimatedCostCents = estimatedCostCents,
    isPrivate = isPrivate,
    notes = rich.notes,
    referencePhotoUri = rich.referencePhotoUri,
    activeIngredients = rich.activeIngredients,
    conflictWarning = rich.conflictWarning,
    attachments = rich.attachments,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

fun BodyCareProduct.toEntity(): BodyCareProductEntity {
  val encodedNotes = JsonHelper.encodeBodyCareProductRich(
    BodyCareProductRichPayload(
      notes = notes,
      referencePhotoUri = referencePhotoUri,
      activeIngredients = activeIngredients,
      conflictWarning = conflictWarning,
      attachments = attachments
    )
  )
  return BodyCareProductEntity(
    id = id,
    name = name,
    brand = brand,
    category = category.name,
    stockLevel = stockLevel.name,
    ownerMemberId = ownerMemberId,
    ownerMemberName = ownerMemberName,
    ownerUid = ownerUid,
    openedDate = openedDate,
    paoMonths = paoMonths,
    expiryDate = expiryDate,
    routinePeriodTag = routinePeriodTag,
    estimatedCostCents = estimatedCostCents,
    isPrivate = isPrivate,
    notes = encodedNotes,
    createdByUid = effectiveCreatedByUid,
    createdByMemberId = effectiveCreatedByMemberId,
    createdByName = effectiveCreatedByName
  )
}

fun BodyCareLogEntity.toModel(): BodyCareLog {
  val rich = JsonHelper.decodeBodyCareLogRich(routineTitle)
  val parsedSkinFeel = runCatching {
    com.example.familyos.model.BodyCareSkinFeel.valueOf(rich.skinFeel)
  }.getOrDefault(com.example.familyos.model.BodyCareSkinFeel.CALM_HYDRATED)
  return BodyCareLog(
    id = id,
    routineId = routineId,
    routineTitle = rich.routineTitle,
    period = runCatching { BodyCarePeriod.valueOf(period) }.getOrDefault(BodyCarePeriod.MORNING),
    memberId = memberId,
    memberName = memberName,
    ownerUid = ownerUid,
    dateString = dateString,
    timestampMillis = timestampMillis,
    isPrivate = isPrivate,
    beforePhotoUri = rich.beforePhotoUri,
    afterPhotoUri = rich.afterPhotoUri,
    skinFeel = parsedSkinFeel,
    diaryNotes = rich.diaryNotes,
    completedStepsCount = rich.completedStepsCount,
    totalStepsCount = rich.totalStepsCount,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

fun BodyCareLog.toEntity(): BodyCareLogEntity {
  val encodedTitle = JsonHelper.encodeBodyCareLogRich(
    BodyCareLogRichPayload(
      routineTitle = routineTitle,
      beforePhotoUri = beforePhotoUri,
      afterPhotoUri = afterPhotoUri,
      skinFeel = skinFeel.name,
      diaryNotes = diaryNotes,
      completedStepsCount = completedStepsCount,
      totalStepsCount = totalStepsCount
    )
  )
  return BodyCareLogEntity(
    id = id,
    routineId = routineId,
    routineTitle = encodedTitle,
    period = period.name,
    memberId = memberId,
    memberName = memberName,
    ownerUid = ownerUid,
    dateString = dateString,
    timestampMillis = timestampMillis,
    isPrivate = isPrivate,
    createdByUid = effectiveCreatedByUid,
    createdByMemberId = effectiveCreatedByMemberId,
    createdByName = effectiveCreatedByName
  )
}
