package com.example.familyos.data.repository

import androidx.room.withTransaction
import com.example.familyos.data.local.InventoryMovementEntity
import com.example.familyos.data.local.toEntity
import com.example.familyos.domain.ChoreEngine
import com.example.familyos.domain.GroceryCalculator
import com.example.familyos.domain.RecipeMediaPipeline
import com.example.familyos.domain.UnitConverter
import com.example.familyos.domain.WardrobeBodyCareEngine
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.ChoreSupplyItem
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodWasteRecord
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.Recipe
import com.example.familyos.model.StorageLocation
import com.example.familyos.model.WardrobeItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Kitchen, Grocery, Chores, Wardrobe/BodyCare complex multi-table transactions and
 * cloud reconciliation helpers for [MealPlanningRepository].
 */
internal suspend fun <E> MealPlanningRepository.reconcileCloudEntitySnapshot(
  entityType: String,
  cloudEntities: List<E>,
  loadExisting: suspend () -> List<E>,
  clearAll: suspend () -> Unit,
  insertAll: suspend (List<E>) -> Unit,
  idSelector: (E) -> String
): Boolean = withContext(Dispatchers.IO) {
  val existingEntities = loadExisting().sortedBy(idSelector)
  val mergedEntities = mergeCloudWithPendingLocal(
    entityType = entityType,
    cloudEntities = cloudEntities,
    localEntities = existingEntities,
    idSelector = idSelector
  )
  if (existingEntities == mergedEntities) return@withContext false
  database.withTransaction {
    clearAll()
    if (mergedEntities.isNotEmpty()) {
      insertAll(mergedEntities)
    }
  }
  true
}

internal suspend fun MealPlanningRepository.performApplyCloudRecipesSnapshot(
  cloudRecipes: List<Recipe>
): Boolean = withContext(Dispatchers.IO) {
  val existingEntities = recipeDao.getAllRecipesRaw().sortedBy { it.id }
  val existingById = existingEntities.associateBy { it.id }
  val materializedCloudEntities = cloudRecipes.map { incoming ->
    val local = existingById[incoming.id]
    val enriched = if (
      local != null &&
      incoming.photoUri.isBlank() &&
      local.photoUri.startsWith("file://") &&
      local.syncedPhotoData == incoming.syncedPhotoData &&
      incoming.syncedPhotoData.isNotBlank()
    ) {
      incoming.copy(
        photoUri = local.photoUri,
        photoFileName = local.photoFileName.ifBlank { incoming.photoFileName }
      )
    } else if (appContext != null && incoming.syncedPhotoData.isNotBlank()) {
      RecipeMediaPipeline.materializeSyncedPhotoIfNeeded(appContext, incoming)
    } else {
      incoming
    }
    enriched.toEntity()
  }
  val mergedEntities = mergeCloudWithPendingLocal(
    entityType = "RECIPE",
    cloudEntities = materializedCloudEntities,
    localEntities = existingEntities,
    idSelector = { it.id }
  )
  if (existingEntities == mergedEntities) return@withContext false
  database.withTransaction {
    recipeDao.deleteAllRecipes()
    if (mergedEntities.isNotEmpty()) {
      recipeDao.insertRecipes(mergedEntities)
    }
  }
  true
}

internal suspend fun MealPlanningRepository.performApplyCloudMemberProfilesSnapshot(
  cloudProfiles: List<FamilyMember>
): Boolean = withContext(Dispatchers.IO) {
  if (cloudProfiles.isEmpty()) return@withContext false
  val existingEntities = familyMemberDao.getAllMembers().first().sortedBy { it.id }
  val existingAvatarById = existingEntities.associate { it.id to it.avatarPhotoUri }
  val mergedEntities = mergeCloudWithPendingLocal(
    entityType = "FAMILY_MEMBER",
    cloudEntities = cloudProfiles.map { cloud ->
      val fallbackAvatar = existingAvatarById[cloud.id].orEmpty()
      cloud.copy(avatarPhotoUri = cloud.avatarPhotoUri.ifBlank { fallbackAvatar }).toEntity()
    },
    localEntities = existingEntities,
    idSelector = { it.id }
  )
  if (existingEntities == mergedEntities) return@withContext false
  database.withTransaction {
    familyMemberDao.deleteAllMembers()
    familyMemberDao.insertMembers(mergedEntities)
  }
  true
}

internal suspend fun MealPlanningRepository.performSeedStarterWardrobeAndBodyCareIfEmpty(
  members: List<FamilyMember>,
  creatorUid: String
) = withContext(Dispatchers.IO) {
  database.withTransaction {
    if (wardrobeBodyCareDao.getAllWardrobeItemsOnce().isEmpty()) {
      wardrobeBodyCareDao.insertWardrobeItems(
        WardrobeBodyCareEngine.starterWardrobeItems(members)
          .map { it.copy(ownerUid = creatorUid).toEntity() }
      )
    }
    if (wardrobeBodyCareDao.getAllOutfitPlansOnce().isEmpty()) {
      wardrobeBodyCareDao.insertOutfitPlans(
        WardrobeBodyCareEngine.starterOutfits(members)
          .map { it.copy(ownerUid = creatorUid).toEntity() }
      )
    }
    if (wardrobeBodyCareDao.getAllWardrobeCapsulesOnce().isEmpty()) {
      wardrobeBodyCareDao.insertWardrobeCapsules(
        WardrobeBodyCareEngine.starterCapsules(members)
          .map { it.copy(ownerUid = creatorUid).toEntity() }
      )
    }
    if (wardrobeBodyCareDao.getAllBodyCareRoutinesOnce().isEmpty()) {
      wardrobeBodyCareDao.insertBodyCareRoutines(
        WardrobeBodyCareEngine.starterBodyCareRoutines(members)
          .map { it.copy(ownerUid = creatorUid).toEntity() }
      )
    }
    if (wardrobeBodyCareDao.getAllBodyCareProductsOnce().isEmpty()) {
      wardrobeBodyCareDao.insertBodyCareProducts(
        WardrobeBodyCareEngine.starterBodyCareProducts(members)
          .map { it.copy(ownerUid = creatorUid).toEntity() }
      )
    }
  }
}

internal suspend fun MealPlanningRepository.performSaveWardrobeItem(item: WardrobeItem) = withContext(Dispatchers.IO) {
  database.withTransaction {
    val existing = wardrobeBodyCareDao.getAllWardrobeItemsOnce().firstOrNull { it.id == item.id }
    wardrobeBodyCareDao.insertWardrobeItem(item.toEntity())
    if (existing == null || existing.wearCountSinceWash != item.wearCountSinceWash || existing.status != item.status.name) {
      val delta = if (existing == null) 1.0 else (existing.wearCountSinceWash - item.wearCountSinceWash).toDouble()
      inventoryDao.insertMovement(
        InventoryMovementEntity(
          id = "mov_${UUID.randomUUID()}",
          itemId = item.id,
          itemName = item.name,
          changeAmount = if (delta == 0.0) -1.0 else delta,
          unit = "wears",
          reason = if (existing == null) {
            "Added to Wardrobe Closet (${item.category.displayName})"
          } else {
            "Wardrobe status: ${item.status.displayName} (${item.wearCountSinceWash}/${item.maxWearsBeforeWash} wears)"
          },
          timestampMillis = System.currentTimeMillis(),
          performedByMemberName = item.ownerMemberName.ifBlank { "Household Member" }
        )
      )
    }
    enqueueLocalSyncMutation(
      entityType = "WARDROBE_ITEM",
      entityId = item.id,
      operationType = "UPSERT",
      payloadJson = buildSyncPayloadJson("id" to item.id, "name" to item.name, "status" to item.status.name)
    )
  }
}

internal suspend fun MealPlanningRepository.performSaveBodyCareProduct(product: BodyCareProduct) = withContext(Dispatchers.IO) {
  database.withTransaction {
    val existing = wardrobeBodyCareDao.getAllBodyCareProductsOnce().firstOrNull { it.id == product.id }
    val prevPct = existing?.let { runCatching { com.example.familyos.model.StockLevel.valueOf(it.stockLevel).percentFilled }.getOrDefault(100) } ?: 0
    val nextPct = product.stockLevel.percentFilled
    val deltaPct = (nextPct - prevPct).toDouble()
    wardrobeBodyCareDao.insertBodyCareProduct(product.toEntity())
    if (existing == null || existing.stockLevel != product.stockLevel.name) {
      inventoryDao.insertMovement(
        InventoryMovementEntity(
          id = "mov_${UUID.randomUUID()}",
          itemId = product.id,
          itemName = product.name,
          changeAmount = if (existing == null) nextPct.toDouble() else if (deltaPct != 0.0) deltaPct else -10.0,
          unit = "%",
          reason = if (existing == null) {
            "Added to Body Care Shelf (${product.category.displayName})"
          } else {
            "Body Care shelf stock: ${product.stockLevel.displayName}"
          },
          timestampMillis = System.currentTimeMillis(),
          performedByMemberName = product.ownerMemberName.ifBlank { "Household Member" }
        )
      )
    }
    enqueueLocalSyncMutation(
      entityType = "BODY_PRODUCT",
      entityId = product.id,
      operationType = "UPSERT",
      payloadJson = buildSyncPayloadJson("id" to product.id, "name" to product.name, "stockLevel" to product.stockLevel.name)
    )
  }
}

internal suspend fun MealPlanningRepository.performSaveChoreSupply(supply: ChoreSupplyItem) = withContext(Dispatchers.IO) {
  database.withTransaction {
    val existing = choreDao.getAllSuppliesOnce().firstOrNull { it.id == supply.id }
    val delta = if (existing != null) supply.quantity - existing.quantity else supply.quantity
    choreDao.insertSupply(supply.toEntity())
    if (existing == null || kotlin.math.abs(delta) > 0.0001 || existing.stockLevel != supply.stockLevel.name) {
      inventoryDao.insertMovement(
        InventoryMovementEntity(
          id = "mov_${UUID.randomUUID()}",
          itemId = supply.id,
          itemName = supply.name,
          changeAmount = if (kotlin.math.abs(delta) > 0.0001) delta else if (supply.stockLevel.name == "FULL") 1.0 else -1.0,
          unit = supply.unit,
          reason = if (existing == null) {
            "Added to Chores Supplies (${supply.storageLocation})"
          } else {
            "Chores Supply stock: ${supply.stockLevel.displayName}"
          },
          timestampMillis = System.currentTimeMillis(),
          performedByMemberName = "Household Member"
        )
      )
    }
    enqueueLocalSyncMutation(
      entityType = "CHORE_SUPPLY",
      entityId = supply.id,
      operationType = "UPSERT",
      payloadJson = buildSyncPayloadJson("id" to supply.id, "name" to supply.name, "stockLevel" to supply.stockLevel.name)
    )
  }
}

internal suspend fun MealPlanningRepository.performMarkMealServedAndDeductInventory(
  meal: PlannedMeal,
  recipe: Recipe?
) = withContext(Dispatchers.IO) {
  updateMealPrepStatus(meal.id, PrepStatus.SERVED)
  if (recipe == null) return@withContext

  val servingRatio = if (recipe.servings > 0) meal.servings.toDouble() / recipe.servings else 1.0
  val currentInventory = inventoryDao.getAllInventory().first()
  val cookName = meal.cookedByMemberName.ifBlank { "Household Member" }

  for (ing in recipe.ingredients) {
    val requiredAmount = ing.amount * servingRatio
    val matchingInv = currentInventory.find {
      it.name.contains(ing.name, ignoreCase = true) || ing.name.contains(it.name, ignoreCase = true)
    }

    if (matchingInv != null) {
      val convertedDeduction = UnitConverter.convert(requiredAmount, ing.unit, matchingInv.unit) ?: requiredAmount
      val newQuantity = (matchingInv.quantity - convertedDeduction).coerceAtLeast(0.0)
      val actualDeducted = (matchingInv.quantity - newQuantity).coerceAtLeast(0.0)

      inventoryDao.updateItem(matchingInv.copy(quantity = newQuantity, updatedByMemberName = cookName))
      if (actualDeducted > 0.0001) {
        inventoryDao.insertMovement(
          InventoryMovementEntity(
            id = "mov_${UUID.randomUUID()}",
            itemId = matchingInv.id,
            itemName = matchingInv.name,
            changeAmount = -actualDeducted,
            unit = matchingInv.unit,
            reason = "Cooked meal: ${meal.customTitle.ifBlank { recipe.title }}",
            timestampMillis = System.currentTimeMillis(),
            performedByMemberName = cookName
          )
        )
      }
    }
  }
}

internal suspend fun MealPlanningRepository.performSaveInventoryItem(item: InventoryItem) = withContext(Dispatchers.IO) {
  val existing = inventoryDao.getItemById(item.id)
  val delta = if (existing != null) item.quantity - existing.quantity else item.quantity
  val movementReason = when {
    existing == null -> "Added to inventory"
    delta > 0.0001 -> "Inventory restocked (+${UnitConverter.formatQuantity(delta)} ${item.unit})"
    delta < -0.0001 -> "Stock used / adjusted (${UnitConverter.formatQuantity(delta)} ${item.unit})"
    else -> "Inventory metadata updated"
  }
  inventoryDao.insertItem(item.toEntity())
  if (existing == null || kotlin.math.abs(delta) > 0.0001) {
    inventoryDao.insertMovement(
      InventoryMovementEntity(
        id = "mov_${UUID.randomUUID()}",
        itemId = item.id,
        itemName = item.name,
        changeAmount = delta,
        unit = item.unit,
        reason = movementReason,
        timestampMillis = System.currentTimeMillis(),
        performedByMemberName = item.updatedByMemberName.ifBlank { "Household Member" }
      )
    )
  }
  enqueueLocalSyncMutation(
    entityType = "INVENTORY_ITEM",
    entityId = item.id,
    operationType = "UPSERT",
    payloadJson = buildSyncPayloadJson("id" to item.id, "name" to item.name, "quantity" to item.quantity, "unit" to item.unit)
  )
}

internal suspend fun MealPlanningRepository.performDeleteInventoryItem(id: String) = withContext(Dispatchers.IO) {
  val item = inventoryDao.getItemById(id)
  if (item != null) {
    inventoryDao.deleteItem(id)
    inventoryDao.insertMovement(
      InventoryMovementEntity(
        id = "mov_${UUID.randomUUID()}",
        itemId = id,
        itemName = item.name,
        changeAmount = -item.quantity,
        unit = item.unit,
        reason = "Removed from inventory",
        timestampMillis = System.currentTimeMillis()
      )
    )
    enqueueLocalSyncMutation(
      entityType = "INVENTORY_ITEM",
      entityId = id,
      operationType = "DELETE",
      payloadJson = buildSyncPayloadJson("id" to id)
    )
  }
}

internal suspend fun MealPlanningRepository.performCompleteGroceryTripAndRestock(
  checkoutAllItems: Boolean = false,
  buyerName: String = "Household Member"
): List<GroceryItem> = withContext(Dispatchers.IO) {
  val items = groceryDao.getAllGroceryItems().first().map { it.toModel() }
  val itemsToCheckout = if (checkoutAllItems) {
    items
  } else {
    val checked = items.filter { it.isPurchased }
    checked.ifEmpty { items }
  }
  if (itemsToCheckout.isEmpty()) return@withContext emptyList()

  val currentInventory = inventoryDao.getAllInventory().first().map { it.toModel() }.toMutableList()

  for (purchasedItem in itemsToCheckout) {
    val existingIndex = currentInventory.indexOfFirst {
      it.name.equals(purchasedItem.name, ignoreCase = true) ||
        it.name.contains(purchasedItem.name, ignoreCase = true) ||
        purchasedItem.name.contains(it.name, ignoreCase = true)
    }

    if (existingIndex >= 0) {
      val existingMatch = currentInventory[existingIndex]
      val converted = UnitConverter.convert(purchasedItem.quantity, purchasedItem.unit, existingMatch.unit)
      val addedAmount = (converted ?: purchasedItem.quantity).coerceAtLeast(0.1)
      val updated = existingMatch.copy(
        quantity = existingMatch.quantity + addedAmount,
        updatedByMemberName = buyerName
      )
      currentInventory[existingIndex] = updated
      inventoryDao.updateItem(updated.toEntity())
      inventoryDao.insertMovement(
        InventoryMovementEntity(
          id = "mov_${UUID.randomUUID()}",
          itemId = existingMatch.id,
          itemName = existingMatch.name,
          changeAmount = addedAmount,
          unit = existingMatch.unit,
          reason = "Restocked from grocery checkout ($buyerName)",
          timestampMillis = System.currentTimeMillis(),
          performedByMemberName = buyerName
        )
      )
    } else {
      val resolvedLocation = StorageLocation.entries.find {
        purchasedItem.storageLocationName.contains(it.displayName, ignoreCase = true) ||
          purchasedItem.storageLocationName.contains(it.name, ignoreCase = true)
      } ?: when (purchasedItem.category) {
        InventoryCategory.PRODUCE,
        InventoryCategory.DAIRY,
        InventoryCategory.MEAT_SEAFOOD -> StorageLocation.REFRIGERATOR
        InventoryCategory.FROZEN -> StorageLocation.FREEZER
        InventoryCategory.SPICES_CONDIMENTS -> StorageLocation.SPICE_RACK
        else -> StorageLocation.PANTRY
      }

      val newInv = InventoryItem(
        id = "inv_${UUID.randomUUID()}",
        name = purchasedItem.name,
        category = purchasedItem.category,
        location = resolvedLocation,
        quantity = purchasedItem.quantity.coerceAtLeast(1.0),
        unit = purchasedItem.unit,
        minStockLevel = purchasedItem.minStockSnapshot.coerceAtLeast(1.0),
        priceCents = purchasedItem.actualCostCents.takeIf { it > 0 } ?: purchasedItem.estimatedCostCents,
        itemPhotoUri = purchasedItem.itemPhotoUri,
        updatedByMemberName = buyerName
      )
      currentInventory.add(newInv)
      inventoryDao.insertItem(newInv.toEntity())
      inventoryDao.insertMovement(
        InventoryMovementEntity(
          id = "mov_${UUID.randomUUID()}",
          itemId = newInv.id,
          itemName = newInv.name,
          changeAmount = newInv.quantity,
          unit = newInv.unit,
          reason = "New purchase from grocery checkout ($buyerName)",
          timestampMillis = System.currentTimeMillis(),
          performedByMemberName = buyerName
        )
      )
    }

    groceryDao.deleteItem(purchasedItem.id)
  }

  itemsToCheckout
}

internal suspend fun MealPlanningRepository.performLogFoodWaste(
  record: FoodWasteRecord,
  deductInventoryItemId: String? = null
) = withContext(Dispatchers.IO) {
  wasteDao.insertRecord(record.toEntity())
  enqueueLocalSyncMutation(
    entityType = "FOOD_WASTE",
    entityId = record.id,
    operationType = "UPSERT",
    payloadJson = buildSyncPayloadJson("id" to record.id, "itemName" to record.itemName)
  )
  if (deductInventoryItemId != null) {
    val item = inventoryDao.getItemById(deductInventoryItemId)
    if (item != null) {
      val convertedWaste = UnitConverter.convert(record.quantity, record.unit, item.unit) ?: record.quantity
      val remainingQty = (item.quantity - convertedWaste).coerceAtLeast(0.0)
      val actualDeducted = (item.quantity - remainingQty).coerceAtLeast(0.0)
      if (remainingQty <= 0.001) {
        inventoryDao.deleteItem(deductInventoryItemId)
        enqueueLocalSyncMutation(
          entityType = "INVENTORY_ITEM",
          entityId = deductInventoryItemId,
          operationType = "DELETE",
          payloadJson = buildSyncPayloadJson("id" to deductInventoryItemId)
        )
      } else {
        inventoryDao.updateItem(item.copy(quantity = remainingQty))
        enqueueLocalSyncMutation(
          entityType = "INVENTORY_ITEM",
          entityId = deductInventoryItemId,
          operationType = "UPSERT",
          payloadJson = buildSyncPayloadJson("id" to deductInventoryItemId, "quantity" to remainingQty)
        )
      }
      val movId = "mov_${UUID.randomUUID()}"
      inventoryDao.insertMovement(
        InventoryMovementEntity(
          id = movId,
          itemId = deductInventoryItemId,
          itemName = item.name,
          changeAmount = -actualDeducted.coerceAtLeast(record.quantity),
          unit = item.unit,
          reason = "Discarded / Waste logged: ${record.reason}",
          timestampMillis = System.currentTimeMillis()
        )
      )
      enqueueLocalSyncMutation(
        entityType = "INVENTORY_MOVEMENT",
        entityId = movId,
        operationType = "UPSERT",
        payloadJson = buildSyncPayloadJson("id" to movId)
      )
    }
  }
}

internal suspend fun MealPlanningRepository.performGenerateGroceryListFromMealPlan(
  includeLowStockInventory: Boolean = true,
  addedByMemberName: String = "Household Member"
) = withContext(Dispatchers.IO) {
  val meals = plannedMealDao.getAllPlannedMeals().first().map { it.toModel() }
  val recipes = recipeDao.getAllRecipes().first().map { it.toModel() }.associateBy { it.id }
  val inventory = inventoryDao.getAllInventory().first().map { it.toModel() }
  val existingGroceries = groceryDao.getAllGroceryItems().first().map { it.toModel() }

  val calculated = GroceryCalculator.generateGroceryList(
    meals = meals,
    recipesMap = recipes,
    inventory = inventory,
    existingGroceryItems = existingGroceries,
    includeLowStockInventory = includeLowStockInventory,
    addedByMemberName = addedByMemberName
  )

  groceryDao.insertItems(calculated.map { it.toEntity() })
}
