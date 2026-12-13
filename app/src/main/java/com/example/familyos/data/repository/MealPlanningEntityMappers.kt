package com.example.familyos.data.repository

import com.example.familyos.data.local.ChoreActivityLogEntity
import com.example.familyos.data.local.ChoreRewardEntity
import com.example.familyos.data.local.ChoreSupplyEntity
import com.example.familyos.data.local.FamilyMemberEntity
import com.example.familyos.data.local.FoodWasteEntity
import com.example.familyos.data.local.GroceryItemEntity
import com.example.familyos.data.local.HouseholdChoreEntity
import com.example.familyos.data.local.InventoryItemEntity
import com.example.familyos.data.local.InventoryMovementEntity
import com.example.familyos.data.local.JsonHelper
import com.example.familyos.data.local.NotificationRecordEntity
import com.example.familyos.data.local.PlannedMealEntity
import com.example.familyos.data.local.RecipeEntity
import com.example.familyos.data.local.WishlistItemEntity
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
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodWasteRecord
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.GroceryRestockReason
import com.example.familyos.model.StorageLocation
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.InventoryMovement
import com.example.familyos.model.MealBoardCardStyle
import com.example.familyos.model.MealType
import com.example.familyos.model.NotificationActionStatus
import com.example.familyos.model.NotificationEntityType
import com.example.familyos.model.NotificationInboxRecord
import com.example.familyos.model.NotificationSpaceKey
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.SpaceWorkspace
import com.example.familyos.model.StockLevel
import com.example.familyos.model.WishlistGoalPillar
import com.example.familyos.model.WishlistItem
import com.example.familyos.model.WishlistPriority

internal fun RecipeEntity.toModel(): Recipe {
  return Recipe(
    id = id,
    title = title,
    description = description,
    category = try { RecipeCategory.valueOf(category) } catch (_: Exception) { RecipeCategory.DINNER },
    prepTimeMinutes = prepTimeMinutes,
    cookTimeMinutes = cookTimeMinutes,
    servings = servings,
    difficulty = difficulty,
    estimatedCostCents = estimatedCostCents,
    instructions = JsonHelper.jsonToStringList(instructionsJson),
    ingredients = JsonHelper.jsonToIngredients(ingredientsJson),
    calories = calories,
    proteinGrams = proteinGrams,
    carbsGrams = carbsGrams,
    fatGrams = fatGrams,
    fiberGrams = fiberGrams,
    sodiumMg = sodiumMg,
    tags = JsonHelper.jsonToStringList(tagsJson),
    isFavorite = isFavorite,
    isArchived = isArchived,
    notes = notes,
    cardStyle = MealBoardCardStyle.deserialize(cardStyleJson),
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName,
    photoUri = photoUri,
    photoFileName = photoFileName,
    photoSource = photoSource,
    syncedPhotoData = syncedPhotoData
  )
}

internal fun Recipe.toEntity(): RecipeEntity {
  return RecipeEntity(
    id = id,
    title = title,
    description = description,
    category = category.name,
    prepTimeMinutes = prepTimeMinutes,
    cookTimeMinutes = cookTimeMinutes,
    servings = servings,
    difficulty = difficulty,
    estimatedCostCents = estimatedCostCents,
    instructionsJson = JsonHelper.stringListToJson(instructions),
    ingredientsJson = JsonHelper.ingredientsToJson(ingredients),
    calories = calories,
    proteinGrams = proteinGrams,
    carbsGrams = carbsGrams,
    fatGrams = fatGrams,
    fiberGrams = fiberGrams,
    sodiumMg = sodiumMg,
    tagsJson = JsonHelper.stringListToJson(tags),
    isFavorite = isFavorite,
    isArchived = isArchived,
    notes = notes,
    cardStyleJson = cardStyle.serialize(),
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName,
    photoUri = photoUri,
    photoFileName = photoFileName,
    photoSource = photoSource,
    syncedPhotoData = syncedPhotoData
  )
}

internal fun PlannedMealEntity.toModel(): PlannedMeal {
  return PlannedMeal(
    id = id,
    dateString = dateString,
    mealType = try { MealType.valueOf(mealType) } catch (_: Exception) { MealType.DINNER },
    recipeId = recipeId,
    customTitle = customTitle,
    servings = servings,
    assignedMemberId = assignedMemberId,
    prepStatus = try { PrepStatus.valueOf(prepStatus) } catch (_: Exception) { PrepStatus.NOT_STARTED },
    servingTime = servingTime,
    notes = notes,
    reminderLeadMinutes = reminderLeadMinutes,
    reminderEnabled = reminderEnabled,
    syncedToGoogleCalendar = syncedToGoogleCalendar,
    cardStyleOverride = cardStyleOverride,
    cookedByMemberName = cookedByMemberName,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

internal fun PlannedMeal.toEntity(): PlannedMealEntity {
  return PlannedMealEntity(
    id = id,
    dateString = dateString,
    mealType = mealType.name,
    recipeId = recipeId,
    customTitle = customTitle,
    servings = servings,
    assignedMemberId = assignedMemberId,
    prepStatus = prepStatus.name,
    servingTime = servingTime,
    notes = notes,
    reminderLeadMinutes = reminderLeadMinutes,
    reminderEnabled = reminderEnabled,
    syncedToGoogleCalendar = syncedToGoogleCalendar,
    cardStyleOverride = cardStyleOverride,
    cookedByMemberName = cookedByMemberName,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

internal fun InventoryItemEntity.toModel(): InventoryItem {
  return InventoryItem(
    id = id,
    name = name,
    category = try { InventoryCategory.valueOf(category) } catch (_: Exception) { InventoryCategory.PANTRY },
    location = try { StorageLocation.valueOf(location) } catch (_: Exception) { StorageLocation.PANTRY },
    quantity = quantity,
    unit = unit,
    minStockLevel = minStockLevel,
    purchaseDate = purchaseDate,
    expirationDate = expirationDate,
    priceCents = priceCents,
    barcode = barcode,
    isLeftover = isLeftover,
    subLocation = subLocation,
    itemPhotoUri = itemPhotoUri,
    locationPhotoUri = locationPhotoUri,
    notes = notes,
    updatedByMemberName = updatedByMemberName,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

internal fun InventoryItem.toEntity(): InventoryItemEntity {
  return InventoryItemEntity(
    id = id,
    name = name,
    category = category.name,
    location = location.name,
    quantity = quantity,
    unit = unit,
    minStockLevel = minStockLevel,
    purchaseDate = purchaseDate,
    expirationDate = expirationDate,
    priceCents = priceCents,
    barcode = barcode,
    isLeftover = isLeftover,
    subLocation = subLocation,
    itemPhotoUri = itemPhotoUri,
    locationPhotoUri = locationPhotoUri,
    notes = notes,
    updatedByMemberName = updatedByMemberName,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

internal fun InventoryMovementEntity.toModel(): InventoryMovement {
  return InventoryMovement(
    id = id,
    itemId = itemId,
    itemName = itemName,
    changeAmount = changeAmount,
    unit = unit,
    reason = reason,
    timestampMillis = timestampMillis,
    performedByMemberName = performedByMemberName
  )
}

internal fun InventoryMovement.toEntity(): InventoryMovementEntity {
  return InventoryMovementEntity(
    id = id,
    itemId = itemId,
    itemName = itemName,
    changeAmount = changeAmount,
    unit = unit,
    reason = reason,
    timestampMillis = timestampMillis,
    performedByMemberName = performedByMemberName
  )
}

internal fun GroceryItemEntity.toModel(): GroceryItem {
  val reason = try {
    GroceryRestockReason.valueOf(restockReason)
  } catch (_: Exception) {
    GroceryRestockReason.MANUAL
  }
  return GroceryItem(
    id = id,
    name = name,
    category = try { InventoryCategory.valueOf(category) } catch (_: Exception) { InventoryCategory.PANTRY },
    quantity = quantity,
    unit = unit,
    estimatedCostCents = estimatedCostCents,
    actualCostCents = actualCostCents,
    isPurchased = isPurchased,
    isManual = isManual,
    sourceMealId = sourceMealId,
    assignedMemberId = assignedMemberId,
    assignedMemberName = assignedMemberName,
    addedByMemberName = addedByMemberName,
    purchasedByMemberName = purchasedByMemberName,
    restockReason = reason,
    currentStockSnapshot = currentStockSnapshot,
    minStockSnapshot = minStockSnapshot,
    storageLocationName = storageLocationName,
    itemPhotoUri = itemPhotoUri,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

internal fun GroceryItem.toEntity(): GroceryItemEntity {
  return GroceryItemEntity(
    id = id,
    name = name,
    category = category.name,
    quantity = quantity,
    unit = unit,
    estimatedCostCents = estimatedCostCents,
    actualCostCents = actualCostCents,
    isPurchased = isPurchased,
    isManual = isManual,
    sourceMealId = sourceMealId,
    assignedMemberId = assignedMemberId,
    assignedMemberName = assignedMemberName,
    addedByMemberName = addedByMemberName,
    purchasedByMemberName = purchasedByMemberName,
    restockReason = restockReason.name,
    currentStockSnapshot = currentStockSnapshot,
    minStockSnapshot = minStockSnapshot,
    storageLocationName = storageLocationName,
    itemPhotoUri = itemPhotoUri,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

internal fun FamilyMemberEntity.toModel(): FamilyMember {
  return FamilyMember(
    id = id,
    name = name,
    role = role,
    avatarColorHex = avatarColorHex,
    portionMultiplier = portionMultiplier,
    allergies = JsonHelper.jsonToStringList(allergiesJson),
    dietaryRestrictions = JsonHelper.jsonToStringList(dietaryRestrictionsJson),
    dislikes = JsonHelper.jsonToStringList(dislikesJson),
    favoriteFoods = JsonHelper.jsonToStringList(favoriteFoodsJson),
    linkedUid = linkedUid,
    avatarPhotoUri = avatarPhotoUri
  )
}

internal fun FamilyMember.toEntity(): FamilyMemberEntity {
  return FamilyMemberEntity(
    id = id,
    name = name,
    role = role,
    avatarColorHex = avatarColorHex,
    portionMultiplier = portionMultiplier,
    allergiesJson = JsonHelper.stringListToJson(allergies),
    dietaryRestrictionsJson = JsonHelper.stringListToJson(dietaryRestrictions),
    dislikesJson = JsonHelper.stringListToJson(dislikes),
    favoriteFoodsJson = JsonHelper.stringListToJson(favoriteFoods),
    linkedUid = linkedUid,
    avatarPhotoUri = avatarPhotoUri
  )
}

internal fun FoodWasteEntity.toModel(): FoodWasteRecord {
  return FoodWasteRecord(
    id = id,
    itemName = itemName,
    quantity = quantity,
    unit = unit,
    reason = reason,
    estimatedLossCents = estimatedLossCents,
    timestampMillis = timestampMillis,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

internal fun FoodWasteRecord.toEntity(): FoodWasteEntity {
  return FoodWasteEntity(
    id = id,
    itemName = itemName,
    quantity = quantity,
    unit = unit,
    reason = reason,
    estimatedLossCents = estimatedLossCents,
    timestampMillis = timestampMillis,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

internal fun HouseholdChoreEntity.toModel(): HouseholdChore {
  return HouseholdChore(
    id = id,
    title = title,
    description = description,
    zone = runCatching { ChoreZone.valueOf(zone) }.getOrDefault(ChoreZone.KITCHEN),
    recurrence = runCatching { ChoreRecurrence.valueOf(recurrence) }.getOrDefault(ChoreRecurrence.DAILY),
    assignmentMode = runCatching { ChoreAssignmentMode.valueOf(assignmentMode) }.getOrDefault(ChoreAssignmentMode.SMART_ROTATION),
    assignedMemberId = assignedMemberId,
    assignedMemberName = assignedMemberName,
    assignedMemberIds = JsonHelper.jsonToStringList(assignedMemberIdsJson),
    assignedMemberNames = JsonHelper.jsonToStringList(assignedMemberNamesJson),
    rotationMemberIds = JsonHelper.jsonToStringList(rotationMemberIdsJson),
    rotationIndex = rotationIndex,
    points = points,
    dueDateString = dueDateString,
    dueTime = dueTime,
    reminderEnabled = reminderEnabled,
    requiresApproval = requiresApproval,
    status = runCatching { ChoreStatus.valueOf(status) }.getOrDefault(ChoreStatus.PENDING),
    linkedMealId = linkedMealId,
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
    requiredSupplyIds = JsonHelper.jsonToStringList(requiredSupplyIdsJson),
    referencePhotoUri = referencePhotoUri,
    beforePhotoUri = beforePhotoUri,
    afterPhotoUri = afterPhotoUri,
    requirePhotoProof = requirePhotoProof,
    scheduledDaysOfWeek = JsonHelper.jsonToStringList(scheduledDaysOfWeekJson),
    isDeleted = isDeleted,
    deletedAtMillis = deletedAtMillis,
    deletedByMemberName = deletedByMemberName,
    lastAwardedLogIds = JsonHelper.jsonToStringList(lastAwardedLogIdsJson),
    lastCompletionDueDate = lastCompletionDueDate,
    lastCompletionAssignedMemberId = lastCompletionAssignedMemberId,
    lastCompletionAssignedMemberName = lastCompletionAssignedMemberName,
    lastCompletionRotationIndex = lastCompletionRotationIndex,
    lastCompletionChecklistJson = lastCompletionChecklistJson,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

internal fun HouseholdChore.toEntity(): HouseholdChoreEntity {
  return HouseholdChoreEntity(
    id = id,
    title = title,
    description = description,
    zone = zone.name,
    recurrence = recurrence.name,
    assignmentMode = assignmentMode.name,
    assignedMemberId = assignedMemberId,
    assignedMemberName = assignedMemberName,
    assignedMemberIdsJson = JsonHelper.stringListToJson(assignedMemberIds),
    assignedMemberNamesJson = JsonHelper.stringListToJson(assignedMemberNames),
    rotationMemberIdsJson = JsonHelper.stringListToJson(rotationMemberIds),
    rotationIndex = rotationIndex,
    points = points,
    dueDateString = dueDateString,
    dueTime = dueTime,
    reminderEnabled = reminderEnabled,
    requiresApproval = requiresApproval,
    status = status.name,
    linkedMealId = linkedMealId,
    linkedMealTitle = linkedMealTitle,
    completedByMemberId = completedByMemberId,
    completedByMemberName = completedByMemberName,
    completedAtMillis = completedAtMillis,
    approvalNote = approvalNote,
    streakBonusEligible = streakBonusEligible,
    timeBlock = timeBlock.name,
    estimatedDurationMinutes = estimatedDurationMinutes.coerceAtLeast(1),
    checklistJson = JsonHelper.choreChecklistToJson(checklist),
    attachmentsJson = JsonHelper.choreAttachmentsToJson(attachments),
    requiredSupplyIdsJson = JsonHelper.stringListToJson(requiredSupplyIds),
    referencePhotoUri = referencePhotoUri,
    beforePhotoUri = beforePhotoUri,
    afterPhotoUri = afterPhotoUri,
    requirePhotoProof = requirePhotoProof,
    scheduledDaysOfWeekJson = JsonHelper.stringListToJson(scheduledDaysOfWeek),
    isDeleted = isDeleted,
    deletedAtMillis = deletedAtMillis,
    deletedByMemberName = deletedByMemberName,
    lastAwardedLogIdsJson = JsonHelper.stringListToJson(lastAwardedLogIds),
    lastCompletionDueDate = lastCompletionDueDate,
    lastCompletionAssignedMemberId = lastCompletionAssignedMemberId,
    lastCompletionAssignedMemberName = lastCompletionAssignedMemberName,
    lastCompletionRotationIndex = lastCompletionRotationIndex,
    lastCompletionChecklistJson = lastCompletionChecklistJson,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

internal fun ChoreSupplyEntity.toModel(): ChoreSupplyItem {
  return ChoreSupplyItem(
    id = id,
    name = name,
    category = runCatching { ChoreSupplyCategory.valueOf(category) }.getOrDefault(ChoreSupplyCategory.SURFACE_CLEANERS),
    storageLocation = storageLocation,
    stockLevel = runCatching { StockLevel.valueOf(stockLevel) }.getOrDefault(StockLevel.FULL),
    quantity = quantity,
    unit = unit,
    minQuantity = minQuantity,
    estimatedCostCents = estimatedCostCents,
    photoUri = photoUri,
    notes = notes,
    updatedByMemberName = updatedByMemberName,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

internal fun ChoreSupplyItem.toEntity(): ChoreSupplyEntity {
  return ChoreSupplyEntity(
    id = id,
    name = name,
    category = category.name,
    storageLocation = storageLocation,
    stockLevel = stockLevel.name,
    quantity = quantity,
    unit = unit,
    minQuantity = minQuantity,
    estimatedCostCents = estimatedCostCents,
    photoUri = photoUri,
    notes = notes,
    updatedByMemberName = updatedByMemberName,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

internal fun ChoreRewardEntity.toModel(): ChoreReward {
  return ChoreReward(
    id = id,
    title = title,
    description = description,
    pointCost = pointCost,
    iconKey = iconKey,
    isAvailable = isAvailable,
    createdByName = createdByName,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId
  )
}

internal fun ChoreReward.toEntity(): ChoreRewardEntity {
  return ChoreRewardEntity(
    id = id,
    title = title,
    description = description,
    pointCost = pointCost,
    iconKey = iconKey,
    isAvailable = isAvailable,
    createdByName = createdByName,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId
  )
}

internal fun ChoreActivityLogEntity.toModel(): ChoreActivityLog {
  return ChoreActivityLog(
    id = id,
    choreId = choreId,
    rewardId = rewardId,
    memberId = memberId,
    memberName = memberName,
    entryType = runCatching { ChoreLogEntryType.valueOf(entryType) }.getOrDefault(ChoreLogEntryType.CHORE_COMPLETED),
    title = title,
    pointsDelta = pointsDelta,
    dateString = dateString,
    timestampMillis = timestampMillis,
    approvedByName = approvedByName
  )
}

internal fun ChoreActivityLog.toEntity(): ChoreActivityLogEntity {
  return ChoreActivityLogEntity(
    id = id,
    choreId = choreId,
    rewardId = rewardId,
    memberId = memberId,
    memberName = memberName,
    entryType = entryType.name,
    title = title,
    pointsDelta = pointsDelta,
    dateString = dateString,
    timestampMillis = timestampMillis,
    approvedByName = approvedByName
  )
}

internal fun NotificationRecordEntity.toModel(): NotificationInboxRecord {
  return NotificationInboxRecord(
    id = id,
    androidNotificationId = androidNotificationId,
    channelId = channelId,
    spaceKey = runCatching { NotificationSpaceKey.valueOf(spaceKey) }
      .getOrDefault(NotificationSpaceKey.HOUSEHOLD_SYNC),
    title = title,
    body = body,
    deepLinkUri = deepLinkUri,
    entityType = runCatching { NotificationEntityType.valueOf(entityType) }
      .getOrDefault(NotificationEntityType.ACTIVITY),
    entityId = entityId,
    createdAtMillis = createdAtMillis,
    isRead = isRead,
    actionStatus = runCatching { NotificationActionStatus.valueOf(actionStatus) }
      .getOrDefault(NotificationActionStatus.DELIVERED),
    snoozedUntilMillis = snoozedUntilMillis,
    isUrgent = isUrgent
  )
}

internal fun NotificationInboxRecord.toEntity(): NotificationRecordEntity {
  return NotificationRecordEntity(
    id = id,
    androidNotificationId = androidNotificationId,
    channelId = channelId,
    spaceKey = spaceKey.name,
    title = title,
    body = body,
    deepLinkUri = deepLinkUri,
    entityType = entityType.name,
    entityId = entityId,
    createdAtMillis = createdAtMillis,
    isRead = isRead,
    actionStatus = actionStatus.name,
    snoozedUntilMillis = snoozedUntilMillis,
    isUrgent = isUrgent
  )
}

internal fun WishlistItemEntity.toModel(): WishlistItem {
  val parsedPillars = goalPillarsCsv
    .split(",")
    .mapNotNull { WishlistGoalPillar.fromWireValue(it) }
    .distinct()
    .ifEmpty { listOf(WishlistGoalPillar.ORGANIZATION) }
  return WishlistItem(
    id = id,
    space = SpaceWorkspace.entries.firstOrNull { it.name == space }
      ?: SpaceWorkspace.KITCHEN,
    title = title,
    categoryTag = categoryTag.ifBlank { "General" },
    goalPillars = parsedPillars,
    priority = WishlistPriority.fromWireValue(priority),
    estimatedCostCents = estimatedCostCents.coerceAtLeast(0),
    rationale = rationale,
    notes = notes,
    aiSuggested = aiSuggested,
    purchased = purchased,
    purchasedAtMillis = purchasedAtMillis.coerceAtLeast(0L),
    isPrivate = isPrivate,
    ownerMemberId = ownerMemberId,
    ownerMemberName = ownerMemberName,
    ownerUid = ownerUid,
    createdByUid = createdByUid,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
  )
}

internal fun WishlistItem.toEntity(): WishlistItemEntity {
  val pillarsCsv = goalPillars
    .distinct()
    .ifEmpty { listOf(WishlistGoalPillar.ORGANIZATION) }
    .joinToString(",") { it.name }
  return WishlistItemEntity(
    id = id,
    space = space.name,
    title = title.trim().take(140),
    categoryTag = categoryTag.trim().take(60).ifBlank { "General" },
    goalPillarsCsv = pillarsCsv,
    priority = priority.name,
    estimatedCostCents = estimatedCostCents.coerceAtLeast(0),
    rationale = rationale.trim().take(600),
    notes = notes.trim().take(600),
    aiSuggested = aiSuggested,
    purchased = purchased,
    purchasedAtMillis = purchasedAtMillis.coerceAtLeast(0L),
    isPrivate = isPrivate,
    ownerMemberId = ownerMemberId,
    ownerMemberName = ownerMemberName,
    ownerUid = ownerUid,
    createdByUid = effectiveCreatedByUid,
    createdByMemberId = effectiveCreatedByMemberId,
    createdByName = effectiveCreatedByName,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
  )
}
