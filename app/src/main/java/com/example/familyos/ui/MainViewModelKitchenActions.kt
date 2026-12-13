package com.example.familyos.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.example.familyos.domain.AiMealRecommendation
import com.example.familyos.domain.AllergySentinel
import com.example.familyos.domain.FamilyNotificationHelper
import com.example.familyos.domain.GoogleCalendarConnector
import com.example.familyos.domain.ImportedRecipeResult
import com.example.familyos.domain.RecipeCardPrinter
import com.example.familyos.domain.RecipeImportEngine
import com.example.familyos.domain.RecipeMediaPipeline
import com.example.familyos.domain.ScannedQrTargetType
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.AdminAuditAction
import com.example.familyos.model.AuthSessionState
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodWasteRecord
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.MealType
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeImportSource
import com.example.familyos.model.SpaceWorkspace
import com.example.familyos.ui.delegates.FinanceHubTab
import com.example.familyos.widget.WidgetUpdateDispatcher
import com.google.firebase.Firebase
import java.io.ByteArrayOutputStream
import java.util.Calendar
import java.util.Date
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun MainViewModel.performStartCooking(recipe: Recipe, meal: PlannedMeal?) {
  _selectedRecipe.value = recipe
  _activeCookingMeal.value = meal
  _cookingTimers.value = listOf(
    CookingTimerState("Main Timer", recipe.cookTimeMinutes * 60, recipe.cookTimeMinutes * 60, false),
    CookingTimerState("Prep / Rest", recipe.prepTimeMinutes * 60, recipe.prepTimeMinutes * 60, false)
  )
  _activeSubScreen.value = SubScreen.COOKING_MODE
  if (meal != null) {
    viewModelScope.launch {
      repository.updateMealPrepStatus(meal.id, PrepStatus.COOKING)
      launchCloudSync { hid, uids ->
        repository.getPlannedMealById(meal.id)?.let { updatedMeal ->
          cloudWorkspaceSyncRepo.upsertMeal(hid, updatedMeal, uids)
        }
      }
    }
  }
}

internal fun MainViewModel.performToggleCookingTimer(index: Int) {
  val current = _cookingTimers.value.toMutableList()
  if (index in current.indices) {
    val timer = current[index]
    current[index] = timer.copy(isRunning = !timer.isRunning)
    _cookingTimers.value = current
    ensureTimerLoop()
  }
}

internal fun MainViewModel.performResetCookingTimer(index: Int) {
  val current = _cookingTimers.value.toMutableList()
  if (index in current.indices) {
    val timer = current[index]
    current[index] = timer.copy(remainingSeconds = timer.initialSeconds, isRunning = false)
    _cookingTimers.value = current
  }
}

internal fun MainViewModel.performEnsureTimerLoop() {
  if (timerJob?.isActive == true) return
  timerJob = viewModelScope.launch {
    while (true) {
      delay(1000)
      val current = _cookingTimers.value
      val hasActive = current.any { it.isRunning && it.remainingSeconds > 0 }
      if (!hasActive) break

      _cookingTimers.value = current.map { timer ->
        if (timer.isRunning && timer.remainingSeconds > 0) {
          timer.copy(remainingSeconds = timer.remainingSeconds - 1)
        } else {
          timer
        }
      }
    }
  }
}

internal fun MainViewModel.performFinishCookingAndServe(meal: PlannedMeal?, recipe: Recipe) {
  if (meal == null) {
    if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return
  } else {
    if (!requireSpaceCheckOff(GovernanceSpace.KITCHEN)) return
  }
  viewModelScope.launch {
    val (uid, memId, cookName) = currentActorAttribution()
    val isMealOwnerOrAdmin = meal == null || isCurrentActorOwnerOrAdmin(
      meal.createdByUid,
      meal.createdByMemberId,
      meal.createdByName
    )
    val targetMeal = if (meal == null) {
      PlannedMeal(
        id = "meal_${UUID.randomUUID()}",
        dateString = dateFormat.format(Date()),
        mealType = MealType.DINNER,
        recipeId = recipe.id,
        customTitle = recipe.title,
        servings = recipe.servings,
        prepStatus = PrepStatus.SERVED,
        cookedByMemberName = cookName,
        createdByUid = uid,
        createdByMemberId = memId,
        createdByName = cookName
      )
    } else {
      meal.copy(cookedByMemberName = cookName, prepStatus = PrepStatus.SERVED)
    }
    repository.savePlannedMeal(targetMeal)
    val prevInventoryById = repository.getCurrentInventorySnapshot().associateBy { it.id }
    repository.markMealServedAndDeductInventory(targetMeal, recipe)
    val updatedInventory = repository.getCurrentInventorySnapshot()
    launchCloudSync(
      clearQueueEntities = listOf("PLANNED_MEAL" to targetMeal.id),
      activityCategory = ActivityCategory.MEAL,
      activityAction = ActivityAction.COMPLETED,
      activitySummary = "Cooked & served ${recipe.title}",
      activityDeepLink = "familyos://cookbook/${recipe.id}"
    ) { hid, uids ->
      val servedMeal = repository.getPlannedMealById(targetMeal.id) ?: targetMeal.copy(prepStatus = PrepStatus.SERVED)
      if (isMealOwnerOrAdmin) {
        cloudWorkspaceSyncRepo.upsertMeal(hid, servedMeal, uids).getOrThrow()
      } else {
        cloudWorkspaceSyncRepo.updateMealPrepStatusPartial(hid, servedMeal.id, PrepStatus.SERVED, cookName).getOrThrow()
      }
      updatedInventory.forEach { inv ->
        val prev = prevInventoryById[inv.id]
        if (prev == null || prev.quantity != inv.quantity) {
          if (isCurrentActorOwnerOrAdmin(inv.createdByUid, inv.createdByMemberId, inv.createdByName)) {
            cloudWorkspaceSyncRepo.upsertInventory(hid, inv, uids)
          } else {
            cloudWorkspaceSyncRepo.updateInventoryQuantityPartial(hid, inv.id, inv.quantity, cookName)
          }
          repository.clearQueuedOperationsForEntity("INVENTORY_ITEM", inv.id)
        }
      }
      repository.getCurrentMovementsSnapshot().take(recipe.ingredients.size + 2).forEach { mov ->
        cloudWorkspaceSyncRepo.upsertMovement(hid, mov, uids)
      }
    }
    if (_autoGenerateMealChoresEnabled.value && actorGovernance.value.canCreate(GovernanceSpace.CHORES)) {
      syncMealLinkedChoresNowInternal(silent = true)
    }
    WidgetUpdateDispatcher.refreshAll(getApplication())
    showBanner("Meal cooked by $cookName! Ingredients deducted from inventory.")
    closeSubScreen()
  }
}

internal fun MainViewModel.performSavePlannedMeal(meal: PlannedMeal) {
  viewModelScope.launch {
    val existing = repository.getPlannedMealById(meal.id)
    if (existing == null) {
      if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return@launch
    } else {
      if (!requireSpaceEdit(GovernanceSpace.KITCHEN, existing.createdByUid, existing.createdByMemberId, existing.createdByName)) {
        return@launch
      }
    }
    val (uid, memId, name) = currentActorAttribution()
    val normalized = if (existing == null) {
      meal.copy(
        createdByUid = meal.createdByUid.ifBlank { uid },
        createdByMemberId = meal.createdByMemberId.ifBlank { memId },
        createdByName = meal.createdByName.ifBlank { name }
      )
    } else {
      meal.copy(
        createdByUid = existing.createdByUid.ifBlank { meal.createdByUid.ifBlank { uid } },
        createdByMemberId = existing.createdByMemberId.ifBlank { meal.createdByMemberId.ifBlank { memId } },
        createdByName = existing.createdByName.ifBlank { meal.createdByName.ifBlank { name } }
      )
    }

    val recipe = normalized.recipeId?.let { id -> recipes.value.find { it.id == id } }
    var hasAllergyAlert = false
    if (recipe != null) {
      val conflict = AllergySentinel.checkRecipe(recipe, familyMembers.value)
      if (conflict.hasConflict) {
        hasAllergyAlert = true
        showBanner("⚠️ Allergy Alert: ${conflict.conflictingMemberNames.joinToString()} cannot eat this (${conflict.allergensFound.joinToString()})")
      }
    }
    repository.savePlannedMeal(normalized)
    val mealTitle = normalized.customTitle.ifBlank { recipe?.title ?: normalized.mealType.displayName }
    val mealDeepLink = if (!normalized.recipeId.isNullOrBlank()) "familyos://cookbook/${normalized.recipeId}" else "familyos://calendar"
    launchCloudSync(
      clearQueueEntities = listOf("PLANNED_MEAL" to normalized.id),
      activityCategory = ActivityCategory.MEAL,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Planned $mealTitle for ${normalized.dateString}",
      activityDeepLink = mealDeepLink
    ) { hid, uids ->
      cloudWorkspaceSyncRepo.upsertMeal(hid, normalized, uids).getOrThrow()
    }
    if (normalized.reminderEnabled && _reminderSettings.value.mealRemindersEnabled) {
      FamilyNotificationHelper.scheduleMealAlarm(
        getApplication(),
        normalized,
        recipe,
        _reminderSettings.value.defaultMealLeadMinutes
      )
    }
    if (_autoGenerateMealChoresEnabled.value && actorGovernance.value.canCreate(GovernanceSpace.CHORES)) {
      syncMealLinkedChoresNowInternal(silent = true)
    }
    WidgetUpdateDispatcher.refreshAll(getApplication())
    if (!isDeviceOnline.value) {
      _syncStatus.value = "Offline Mode (Saved in Local Room)"
      if (!hasAllergyAlert) {
        showBanner("Meal plan saved offline in local Room database (${normalized.reminderLeadMinutes}m prep reminder armed).")
      }
    } else {
      if (!hasAllergyAlert) {
        showBanner("Planned meal saved & synced across devices (${normalized.reminderLeadMinutes}m prep reminder armed).")
      }
    }
  }
}

internal fun MainViewModel.performDeletePlannedMeal(id: String) {
  viewModelScope.launch {
    val existing = repository.getPlannedMealById(id) ?: return@launch
    if (!requireSpaceDelete(GovernanceSpace.KITCHEN, existing.createdByUid, existing.createdByMemberId, existing.createdByName)) {
      return@launch
    }
    val label = existing.customTitle.ifBlank { existing.mealType.displayName }
    repository.deletePlannedMeal(id)
    launchCloudSync(
      clearQueueEntities = listOf("PLANNED_MEAL" to id),
      activityCategory = ActivityCategory.MEAL,
      activityAction = ActivityAction.DELETED,
      activitySummary = "Removed $label from Meal Calendar",
      activityDeepLink = "familyos://calendar"
    ) { hid, _ ->
      cloudWorkspaceSyncRepo.deleteMeal(hid, id).getOrThrow()
    }
    FamilyNotificationHelper.cancelMealAlarm(getApplication(), id)
    WidgetUpdateDispatcher.refreshAll(getApplication())
    if (!isDeviceOnline.value) {
      _syncStatus.value = "Offline Mode (Saved in Local Room)"
      showBanner("Meal removed from local Room plan. Will sync when online.")
    } else {
      showBanner("Meal removed from plan.")
    }
  }
}

internal fun MainViewModel.performUpdateMealPrepStatus(mealId: String, status: PrepStatus) {
  if (!requireSpaceCheckOff(GovernanceSpace.KITCHEN)) return
  viewModelScope.launch {
    val existing = repository.getPlannedMealById(mealId)
    val actorName = getActivePersonName()
    repository.updateMealPrepStatus(mealId, status)
    val updatedMeal = repository.getPlannedMealById(mealId)
    val mealLabel = updatedMeal?.customTitle?.ifBlank { updatedMeal.mealType.displayName } ?: "meal"
    val canFullUpsert = existing == null || isCurrentActorOwnerOrAdmin(
      existing.createdByUid,
      existing.createdByMemberId,
      existing.createdByName
    )
    launchCloudSync(
      clearQueueEntities = listOf("PLANNED_MEAL" to mealId),
      activityCategory = ActivityCategory.MEAL,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Marked $mealLabel as ${status.displayName}",
      activityDeepLink = updatedMeal?.recipeId?.let { "familyos://cookbook/$it" } ?: "familyos://calendar"
    ) { hid, uids ->
      val updated = repository.getPlannedMealById(mealId) ?: return@launchCloudSync
      if (canFullUpsert) {
        cloudWorkspaceSyncRepo.upsertMeal(hid, updated, uids).getOrThrow()
      } else {
        cloudWorkspaceSyncRepo.updateMealPrepStatusPartial(hid, mealId, status, actorName).getOrThrow()
      }
    }
    WidgetUpdateDispatcher.refreshAll(getApplication())
  }
}

internal fun MainViewModel.performSwapMeals(mealA: PlannedMeal, mealB: PlannedMeal) {
  if (!requireSpaceEdit(GovernanceSpace.KITCHEN, mealA.createdByUid, mealA.createdByMemberId, mealA.createdByName)) return
  if (!requireSpaceEdit(GovernanceSpace.KITCHEN, mealB.createdByUid, mealB.createdByMemberId, mealB.createdByName)) return
  viewModelScope.launch {
    repository.swapPlannedMeals(mealA, mealB)
    launchCloudSync(
      clearQueueEntities = listOf("PLANNED_MEAL" to mealA.id, "PLANNED_MEAL" to mealB.id),
      activityCategory = ActivityCategory.MEAL,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Swapped meals between ${mealA.dateString} and ${mealB.dateString}",
      activityDeepLink = "familyos://calendar"
    ) { hid, uids ->
      repository.getPlannedMealById(mealA.id)?.let { cloudWorkspaceSyncRepo.upsertMeal(hid, it, uids).getOrThrow() }
      repository.getPlannedMealById(mealB.id)?.let { cloudWorkspaceSyncRepo.upsertMeal(hid, it, uids).getOrThrow() }
    }
    rearmAllAlarmsInternal()
    WidgetUpdateDispatcher.refreshAll(getApplication())
    if (!isDeviceOnline.value) {
      _syncStatus.value = "Offline Mode (Saved in Local Room)"
      showBanner("Meals swapped offline in local Room database.")
    } else {
      showBanner("Meals swapped successfully.")
    }
  }
}

internal fun MainViewModel.performSaveRecipe(recipe: Recipe) {
  viewModelScope.launch {
    val existing = repository.getRecipeById(recipe.id)
    if (existing == null) {
      if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return@launch
    } else {
      if (!requireSpaceEdit(GovernanceSpace.KITCHEN, existing.createdByUid, existing.createdByMemberId, existing.createdByName)) {
        return@launch
      }
    }
    val (uid, memId, name) = currentActorAttribution()
    val normalized = if (existing == null) {
      recipe.copy(
        createdByUid = recipe.createdByUid.ifBlank { uid },
        createdByMemberId = recipe.createdByMemberId.ifBlank { memId },
        createdByName = recipe.createdByName.ifBlank { name }
      )
    } else {
      recipe.copy(
        createdByUid = existing.createdByUid.ifBlank { recipe.createdByUid.ifBlank { uid } },
        createdByMemberId = existing.createdByMemberId.ifBlank { recipe.createdByMemberId.ifBlank { memId } },
        createdByName = existing.createdByName.ifBlank { recipe.createdByName.ifBlank { name } }
      )
    }
    repository.saveRecipe(normalized)
    val currentExtraction = _importExtractionState.value
    if (currentExtraction is RecipeImportExtractionUiState.SuccessSingle &&
      currentExtraction.result.recipe.id == normalized.id
    ) {
      _importExtractionState.value = currentExtraction.copy(
        result = currentExtraction.result.copy(recipe = normalized),
        savedToCookbook = true
      )
    }
    if (_selectedRecipe.value?.id == normalized.id) {
      _selectedRecipe.value = normalized
    }
    launchCloudSync(
      clearQueueEntities = listOf("RECIPE" to normalized.id),
      activityCategory = ActivityCategory.RECIPE,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Saved recipe \"${normalized.title}\" to Cookbook",
      activityDeepLink = "familyos://cookbook/${normalized.id}"
    ) { hid, uids ->
      cloudWorkspaceSyncRepo.upsertRecipe(hid, normalized, uids).getOrThrow()
    }
    WidgetUpdateDispatcher.refreshAll(getApplication())
    if (!isDeviceOnline.value) {
      _syncStatus.value = "Offline Mode (Saved in Local Room)"
      showBanner("Recipe saved offline in local Room database. Will sync when online.")
    } else {
      _syncStatus.value = if (_householdInviteCode.value.isNotBlank()) {
        "Live Sync Active (${_householdInviteCode.value})"
      } else {
        "Live Sync Active"
      }
      showBanner("Recipe saved & synced across devices.")
    }
  }
}

internal fun MainViewModel.performDeleteRecipe(id: String) {
  viewModelScope.launch {
    val existing = repository.getRecipeById(id) ?: recipes.value.firstOrNull { it.id == id }
    if (existing != null &&
      !requireSpaceDelete(GovernanceSpace.KITCHEN, existing.createdByUid, existing.createdByMemberId, existing.createdByName)
    ) {
      return@launch
    }
    val existingTitle = existing?.title ?: "a recipe"
    repository.deleteRecipe(id)
    launchCloudSync(
      clearQueueEntities = listOf("RECIPE" to id),
      activityCategory = ActivityCategory.RECIPE,
      activityAction = ActivityAction.DELETED,
      activitySummary = "Removed \"$existingTitle\" from Cookbook",
      activityDeepLink = "familyos://cookbook"
    ) { hid, _ ->
      cloudWorkspaceSyncRepo.deleteRecipe(hid, id).getOrThrow()
    }
    WidgetUpdateDispatcher.refreshAll(getApplication())
    showBanner("Recipe deleted.")
  }
}

internal fun MainViewModel.performToggleFavorite(recipeId: String) {
  viewModelScope.launch {
    val existing = repository.getRecipeById(recipeId) ?: recipes.value.firstOrNull { it.id == recipeId }
    if (existing != null &&
      !requireSpaceEdit(GovernanceSpace.KITCHEN, existing.createdByUid, existing.createdByMemberId, existing.createdByName)
    ) {
      return@launch
    }
    repository.toggleFavorite(recipeId)
    val updated = repository.getRecipeById(recipeId)
    launchCloudSync(
      clearQueueEntities = listOf("RECIPE" to recipeId),
      activityCategory = ActivityCategory.RECIPE,
      activityAction = ActivityAction.UPDATED,
      activitySummary = if (updated?.isFavorite == true) {
        "Starred \"${updated.title}\" in Cookbook"
      } else {
        "Updated favorite on \"${updated?.title ?: "recipe"}\""
      },
      activityDeepLink = "familyos://cookbook/$recipeId"
    ) { hid, uids ->
      repository.getRecipeById(recipeId)?.let { latest ->
        cloudWorkspaceSyncRepo.upsertRecipe(hid, latest, uids).getOrThrow()
      }
    }
  }
}

internal fun MainViewModel.performSaveInventoryItem(item: InventoryItem) {
  viewModelScope.launch {
    val existing = repository.getCurrentInventorySnapshot().firstOrNull { it.id == item.id }
    val (uid, memId, name) = currentActorAttribution()
    val canFullEdit = existing == null || actorGovernance.value.canEdit(
      GovernanceSpace.KITCHEN,
      existing.createdByUid,
      existing.createdByMemberId,
      existing.createdByName
    )
    val isStockAdjustOnly = existing != null &&
      existing.copy(quantity = item.quantity, updatedByMemberName = item.updatedByMemberName) == item

    if (existing == null) {
      if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return@launch
    } else if (!canFullEdit) {
      if (!isStockAdjustOnly) {
        requireSpaceEdit(GovernanceSpace.KITCHEN, existing.createdByUid, existing.createdByMemberId, existing.createdByName)
        return@launch
      }
      if (!requireSpaceCheckOff(GovernanceSpace.KITCHEN)) return@launch
    }

    val normalized = if (existing == null) {
      item.copy(
        updatedByMemberName = item.updatedByMemberName.ifBlank { name },
        createdByUid = item.createdByUid.ifBlank { uid },
        createdByMemberId = item.createdByMemberId.ifBlank { memId },
        createdByName = item.createdByName.ifBlank { name }
      )
    } else {
      item.copy(
        updatedByMemberName = item.updatedByMemberName.ifBlank { name },
        createdByUid = existing.createdByUid.ifBlank { item.createdByUid.ifBlank { uid } },
        createdByMemberId = existing.createdByMemberId.ifBlank { item.createdByMemberId.ifBlank { memId } },
        createdByName = existing.createdByName.ifBlank { item.createdByName.ifBlank { name } }
      )
    }
    repository.saveInventoryItem(normalized)
    val canCreateGrocery = actorGovernance.value.canCreate(GovernanceSpace.KITCHEN)
    val restockedToGrocery = normalized.needsRestock && canCreateGrocery
    if (restockedToGrocery) {
      repository.syncLowAndOutOfStockToGroceryList(addedByMemberName = name)
      WidgetUpdateDispatcher.refreshAll(getApplication())
      showBanner("Updated '${normalized.name}' (${if (normalized.isOutOfStock) "RAN OUT 0" else "LOW STOCK"}) & added to Shopping List!")
    } else {
      showBanner("Inventory item updated.")
    }
    launchCloudSync(
      clearQueueEntities = listOf("INVENTORY_ITEM" to normalized.id),
      activityCategory = ActivityCategory.INVENTORY,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Updated pantry stock for ${normalized.name} (${normalized.quantity} ${normalized.unit})",
      activityDeepLink = "familyos://inventory"
    ) { hid, uids ->
      if (existing == null || isCurrentActorOwnerOrAdmin(existing.createdByUid, existing.createdByMemberId, existing.createdByName)) {
        cloudWorkspaceSyncRepo.upsertInventory(hid, normalized, uids).getOrThrow()
      } else {
        cloudWorkspaceSyncRepo.updateInventoryQuantityPartial(
          hid,
          normalized.id,
          normalized.quantity,
          normalized.updatedByMemberName
        ).getOrThrow()
      }
      repository.getCurrentMovementsSnapshot().firstOrNull()?.let { latestMov ->
        cloudWorkspaceSyncRepo.upsertMovement(hid, latestMov, uids)
        repository.clearQueuedOperationsForEntity("INVENTORY_MOVEMENT", latestMov.id)
      }
      if (restockedToGrocery) {
        val groceries = repository.getCurrentGroceriesSnapshot()
        cloudHouseholdRepo.syncGroceriesSnapshotToCloud(
          items = groceries,
          householdId = hid,
          coMemberUids = uids,
          deleteMissingRemote = false
        ).getOrThrow()
        groceries.forEach { repository.clearQueuedOperationsForEntity("GROCERY_ITEM", it.id) }
      }
    }
  }
}

internal fun MainViewModel.performDeleteInventoryItem(id: String) {
  viewModelScope.launch {
    val existing = repository.getCurrentInventorySnapshot().firstOrNull { it.id == id }
    if (existing != null &&
      !requireSpaceDelete(GovernanceSpace.KITCHEN, existing.createdByUid, existing.createdByMemberId, existing.createdByName)
    ) {
      return@launch
    }
    val itemName = existing?.name ?: "pantry item"
    repository.deleteInventoryItem(id)
    launchCloudSync(
      clearQueueEntities = listOf("INVENTORY_ITEM" to id),
      activityCategory = ActivityCategory.INVENTORY,
      activityAction = ActivityAction.DELETED,
      activitySummary = "Removed $itemName from Kitchen Pantry",
      activityDeepLink = "familyos://inventory"
    ) { hid, uids ->
      cloudWorkspaceSyncRepo.deleteInventory(hid, id).getOrThrow()
      repository.getCurrentMovementsSnapshot().firstOrNull()?.let { latestMov ->
        cloudWorkspaceSyncRepo.upsertMovement(hid, latestMov, uids)
        repository.clearQueuedOperationsForEntity("INVENTORY_MOVEMENT", latestMov.id)
      }
    }
    showBanner("Item removed from inventory.")
  }
}

internal fun MainViewModel.performSaveGroceryItem(item: GroceryItem) {
  viewModelScope.launch {
    val existing = repository.getCurrentGroceriesSnapshot().firstOrNull { it.id == item.id }
    if (existing == null) {
      if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return@launch
    } else {
      if (!requireSpaceEdit(GovernanceSpace.KITCHEN, existing.createdByUid, existing.createdByMemberId, existing.createdByName)) {
        return@launch
      }
    }
    val (uid, memId, name) = currentActorAttribution()
    val enriched = if (existing == null) {
      item.copy(
        addedByMemberName = item.addedByMemberName.ifBlank { name },
        createdByUid = item.createdByUid.ifBlank { uid },
        createdByMemberId = item.createdByMemberId.ifBlank { memId },
        createdByName = item.createdByName.ifBlank { name }
      )
    } else {
      item.copy(
        addedByMemberName = item.addedByMemberName.ifBlank { name },
        createdByUid = existing.createdByUid.ifBlank { item.createdByUid.ifBlank { uid } },
        createdByMemberId = existing.createdByMemberId.ifBlank { item.createdByMemberId.ifBlank { memId } },
        createdByName = existing.createdByName.ifBlank { item.createdByName.ifBlank { name } }
      )
    }
    repository.saveGroceryItem(enriched)
    WidgetUpdateDispatcher.refreshAll(getApplication())
    launchCloudSync(
      clearQueueEntities = listOf("GROCERY_ITEM" to enriched.id),
      activityCategory = ActivityCategory.GROCERY,
      activityAction = ActivityAction.ADDED,
      activitySummary = "Added ${enriched.name} to Shopping List",
      activityDeepLink = "familyos://grocery"
    ) { hid, uids ->
      cloudHouseholdRepo.createGroceryItem(
        item = enriched,
        householdId = hid,
        coMemberUids = uids
      ).getOrThrow()
    }
  }
}

internal fun MainViewModel.performToggleGroceryPurchased(itemId: String) {
  if (!requireSpaceCheckOff(GovernanceSpace.KITCHEN)) return
  viewModelScope.launch {
    val existing = repository.getCurrentGroceriesSnapshot().firstOrNull { it.id == itemId }
    val buyerName = getActivePersonName()
    val updated = repository.toggleGroceryPurchased(itemId, purchasedByMemberName = buyerName)
    WidgetUpdateDispatcher.refreshAll(getApplication())
    if (updated != null) {
      val isOwnerOrAdmin = existing == null || isCurrentActorOwnerOrAdmin(
        existing.createdByUid,
        existing.createdByMemberId,
        existing.createdByName
      )
      launchCloudSync(
        clearQueueEntities = listOf("GROCERY_ITEM" to updated.id),
        activityCategory = ActivityCategory.GROCERY,
        activityAction = if (updated.isPurchased) ActivityAction.COMPLETED else ActivityAction.UPDATED,
        activitySummary = if (updated.isPurchased) {
          "Checked off ${updated.name} on Shopping List"
        } else {
          "Unchecked ${updated.name} on Shopping List"
        },
        activityDeepLink = "familyos://grocery"
      ) { hid, uids ->
        if (isOwnerOrAdmin) {
          cloudHouseholdRepo.createGroceryItem(
            item = updated,
            householdId = hid,
            coMemberUids = uids
          ).getOrThrow()
        } else {
          cloudHouseholdRepo.updateGroceryPurchasedStatus(
            itemId = updated.id,
            isPurchased = updated.isPurchased,
            purchasedByMemberName = updated.purchasedByMemberName
          ).getOrThrow()
        }
      }
    }
  }
}

internal fun MainViewModel.performMarkAllGroceryItemsPurchased(purchased: Boolean) {
  if (!requireSpaceCheckOff(GovernanceSpace.KITCHEN)) return
  viewModelScope.launch {
    val buyerName = getActivePersonName()
    val updatedItems = repository.setAllGroceryItemsPurchased(
      purchased = purchased,
      purchasedByMemberName = buyerName
    )
    WidgetUpdateDispatcher.refreshAll(getApplication())
    showBanner(
      if (purchased) "Marked all ${updatedItems.size} items as bought by $buyerName! Ready to Checkout."
      else "Unchecked all shopping list items."
    )
    val ownedItems = updatedItems.filter {
      isCurrentActorOwnerOrAdmin(it.createdByUid, it.createdByMemberId, it.createdByName)
    }
    val nonOwnedItems = updatedItems.filterNot {
      isCurrentActorOwnerOrAdmin(it.createdByUid, it.createdByMemberId, it.createdByName)
    }
    launchCloudSync(
      clearQueueEntities = updatedItems.map { "GROCERY_ITEM" to it.id },
      activityCategory = ActivityCategory.GROCERY,
      activityAction = if (purchased) ActivityAction.COMPLETED else ActivityAction.UPDATED,
      activitySummary = if (purchased) {
        "Marked all ${updatedItems.size} shopping items as bought"
      } else {
        "Unchecked shopping list items"
      },
      activityDeepLink = "familyos://grocery"
    ) { hid, uids ->
      if (ownedItems.isNotEmpty()) {
        cloudHouseholdRepo.syncGroceriesSnapshotToCloud(
          items = ownedItems,
          householdId = hid,
          coMemberUids = uids,
          deleteMissingRemote = false
        ).getOrThrow()
      }
      nonOwnedItems.forEach { item ->
        cloudHouseholdRepo.updateGroceryPurchasedStatus(
          itemId = item.id,
          isPurchased = item.isPurchased,
          purchasedByMemberName = item.purchasedByMemberName
        ).getOrThrow()
      }
    }
  }
}

internal fun MainViewModel.performAssignGroceryItemToMember(itemId: String, member: FamilyMember?) {
  viewModelScope.launch {
    val existing = repository.getCurrentGroceriesSnapshot().firstOrNull { it.id == itemId }
    if (existing != null &&
      !requireSpaceEdit(GovernanceSpace.KITCHEN, existing.createdByUid, existing.createdByMemberId, existing.createdByName)
    ) {
      return@launch
    }
    repository.assignGroceryItemMember(itemId, member?.id, member?.name ?: "")
    val updatedItem = repository.getCurrentGroceriesSnapshot().firstOrNull { it.id == itemId }
    launchCloudSync(
      clearQueueEntities = listOf("GROCERY_ITEM" to itemId),
      activityCategory = ActivityCategory.GROCERY,
      activityAction = ActivityAction.UPDATED,
      activitySummary = if (member != null) {
        "Assigned ${updatedItem?.name ?: "grocery item"} to ${member.name}"
      } else {
        "Cleared shopper assignment on ${updatedItem?.name ?: "grocery item"}"
      },
      activityDeepLink = "familyos://grocery"
    ) { hid, uids ->
      updatedItem?.let { updated ->
        cloudHouseholdRepo.createGroceryItem(
          item = updated,
          householdId = hid,
          coMemberUids = uids
        ).getOrThrow()
      }
    }
    showBanner(
      if (member != null) "Assigned item to ${member.name}!"
      else "Cleared shopper assignment."
    )
  }
}

internal fun MainViewModel.performAssignGroceryAisleToMember(
  category: InventoryCategory,
  member: FamilyMember?
) {
  viewModelScope.launch {
    val editableItems = repository.getCurrentGroceriesSnapshot()
      .filter {
        it.category == category &&
          actorGovernance.value.canEdit(GovernanceSpace.KITCHEN, it.createdByUid, it.createdByMemberId, it.createdByName)
      }
    if (editableItems.isEmpty()) {
      showBanner("🔒 Only permitted members or an Admin can assign shopping items.")
      return@launch
    }
    editableItems.forEach { item ->
      repository.assignGroceryItemMember(item.id, member?.id, member?.name ?: "")
    }
    val aisleItems = repository.getCurrentGroceriesSnapshot()
      .filter { it.id in editableItems.map { e -> e.id }.toSet() }
    launchCloudSync(
      clearQueueEntities = aisleItems.map { "GROCERY_ITEM" to it.id },
      activityCategory = ActivityCategory.GROCERY,
      activityAction = ActivityAction.UPDATED,
      activitySummary = if (member != null) {
        "Assigned ${category.displayName} aisle to ${member.name}"
      } else {
        "Cleared ${category.displayName} aisle assignment"
      },
      activityDeepLink = "familyos://grocery"
    ) { hid, uids ->
      cloudHouseholdRepo.syncGroceriesSnapshotToCloud(
        items = aisleItems,
        householdId = hid,
        coMemberUids = uids,
        deleteMissingRemote = false
      ).getOrThrow()
    }
    showBanner(
      if (member != null) "Assigned ${aisleItems.size} ${category.displayName} item(s) to ${member.name}!"
      else "Cleared ${category.displayName} shopper assignment."
    )
  }
}

internal fun MainViewModel.performDeleteGroceryItem(id: String) {
  viewModelScope.launch {
    val existing = repository.getCurrentGroceriesSnapshot().firstOrNull { it.id == id }
    if (existing != null &&
      !requireSpaceDelete(GovernanceSpace.KITCHEN, existing.createdByUid, existing.createdByMemberId, existing.createdByName)
    ) {
      return@launch
    }
    val itemName = existing?.name ?: "item"
    repository.deleteGroceryItem(id)
    WidgetUpdateDispatcher.refreshAll(getApplication())
    launchCloudSync(
      clearQueueEntities = listOf("GROCERY_ITEM" to id),
      activityCategory = ActivityCategory.GROCERY,
      activityAction = ActivityAction.DELETED,
      activitySummary = "Removed $itemName from Shopping List",
      activityDeepLink = "familyos://grocery"
    ) { _, _ ->
      cloudHouseholdRepo.deleteGroceryItem(id).getOrThrow()
    }
  }
}

internal fun MainViewModel.performGenerateGroceryListFromPlan() {
  if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return
  viewModelScope.launch {
    val activePerson = getActivePersonName()
    repository.generateGroceryListFromMealPlan(
      includeLowStockInventory = true,
      addedByMemberName = activePerson
    )
    WidgetUpdateDispatcher.refreshAll(getApplication())
    val snapshot = repository.getCurrentGroceriesSnapshot()
    val writableSnapshot = snapshot.filter {
      isCurrentActorOwnerOrAdmin(it.createdByUid, it.createdByMemberId, it.createdByName)
    }
    launchCloudSync(
      clearQueueEntities = writableSnapshot.map { "GROCERY_ITEM" to it.id },
      activityCategory = ActivityCategory.GROCERY,
      activityAction = ActivityAction.SYNCED,
      activitySummary = "Updated Shopping List from Meal Plan (${snapshot.size} items)",
      activityDeepLink = "familyos://grocery"
    ) { hid, uids ->
      cloudHouseholdRepo.syncGroceriesSnapshotToCloud(
        items = writableSnapshot,
        householdId = hid,
        coMemberUids = uids,
        deleteMissingRemote = false
      ).getOrThrow()
    }
    showBanner("Shopping list synced with Meal Plan + Running-Low & Out-of-Stock items!")
  }
}

internal fun MainViewModel.performSyncLowStockOnlyToGroceryList() {
  if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return
  viewModelScope.launch {
    val activePerson = getActivePersonName()
    val count = repository.syncLowAndOutOfStockToGroceryList(addedByMemberName = activePerson)
    WidgetUpdateDispatcher.refreshAll(getApplication())
    val snapshot = repository.getCurrentGroceriesSnapshot()
    val writableSnapshot = snapshot.filter {
      isCurrentActorOwnerOrAdmin(it.createdByUid, it.createdByMemberId, it.createdByName)
    }
    launchCloudSync(
      clearQueueEntities = writableSnapshot.map { "GROCERY_ITEM" to it.id },
      activityCategory = ActivityCategory.GROCERY,
      activityAction = ActivityAction.ADDED,
      activitySummary = "Added $count low-stock pantry item(s) to Shopping List",
      activityDeepLink = "familyos://grocery"
    ) { hid, uids ->
      cloudHouseholdRepo.syncGroceriesSnapshotToCloud(
        items = writableSnapshot,
        householdId = hid,
        coMemberUids = uids,
        deleteMissingRemote = false
      ).getOrThrow()
    }
    showBanner("Added $count running-low & out-of-stock inventory items to Shopping List!")
  }
}

internal fun MainViewModel.performCompleteShoppingTrip(checkoutAllItems: Boolean) {
  if (!requireSpaceCheckOff(GovernanceSpace.KITCHEN)) return
  viewModelScope.launch {
    val buyer = getActivePersonName()
    val prevInvMap = repository.getCurrentInventorySnapshot().associateBy { it.id }
    val checkedOutItems = repository.completeGroceryTripAndRestock(
      checkoutAllItems = checkoutAllItems,
      buyerName = buyer
    )
    WidgetUpdateDispatcher.refreshAll(getApplication())
    if (checkedOutItems.isNotEmpty()) {
      val deletableIds = checkedOutItems.filter {
        isCurrentActorOwnerOrAdmin(it.createdByUid, it.createdByMemberId, it.createdByName)
      }.map { it.id }
      val updatedInv = repository.getCurrentInventorySnapshot()
      showBanner("Checkout complete! Restocked ${checkedOutItems.size} item(s) bought by $buyer into Kitchen Inventory.")
      launchCloudSync(
        clearQueueEntities = deletableIds.map { "GROCERY_ITEM" to it },
        activityCategory = ActivityCategory.GROCERY,
        activityAction = ActivityAction.COMPLETED,
        activitySummary = "Checked out & restocked ${checkedOutItems.size} item(s) into Pantry",
        activityDeepLink = "familyos://inventory"
      ) { hid, uids ->
        deletableIds.forEach { gid ->
          cloudHouseholdRepo.deleteGroceryItem(gid).getOrThrow()
        }
        updatedInv.forEach { inv ->
          val prev = prevInvMap[inv.id]
          if (prev == null || prev.quantity != inv.quantity) {
            if (isCurrentActorOwnerOrAdmin(inv.createdByUid, inv.createdByMemberId, inv.createdByName)) {
              cloudWorkspaceSyncRepo.upsertInventory(hid, inv, uids)
            } else {
              cloudWorkspaceSyncRepo.updateInventoryQuantityPartial(hid, inv.id, inv.quantity, buyer)
            }
            repository.clearQueuedOperationsForEntity("INVENTORY_ITEM", inv.id)
          }
        }
        repository.getCurrentMovementsSnapshot().take(checkedOutItems.size + 2).forEach { mov ->
          cloudWorkspaceSyncRepo.upsertMovement(hid, mov, uids)
        }
      }
    } else {
      showBanner("Shopping list is empty — nothing to checkout.")
    }
  }
}

internal fun MainViewModel.performClearPurchasedGroceries() {
  viewModelScope.launch {
    val purchased = repository.getCurrentGroceriesSnapshot().filter { it.isPurchased }
    val deletable = purchased.filter {
      isCurrentActorOwnerOrAdmin(it.createdByUid, it.createdByMemberId, it.createdByName)
    }
    if (purchased.isNotEmpty() && deletable.isEmpty()) {
      showBanner("🔒 Only the creator or an Admin can clear another member's purchased items.")
      return@launch
    }
    deletable.forEach { repository.deleteGroceryItem(it.id) }
    val deletedIds = deletable.map { it.id }
    WidgetUpdateDispatcher.refreshAll(getApplication())
    showBanner("Cleared ${deletedIds.size} purchased item(s) from Shopping List.")
    launchCloudSync(
      clearQueueEntities = deletedIds.map { "GROCERY_ITEM" to it },
      activityCategory = ActivityCategory.GROCERY,
      activityAction = ActivityAction.DELETED,
      activitySummary = "Cleared ${deletedIds.size} purchased item(s) from Shopping List",
      activityDeepLink = "familyos://grocery"
    ) { _, _ ->
      deletedIds.forEach { id ->
        cloudHouseholdRepo.deleteGroceryItem(id).getOrThrow()
      }
    }
  }
}

internal fun MainViewModel.performLogFoodWaste(record: FoodWasteRecord, deductInventoryItemId: String?) {
  if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return
  viewModelScope.launch {
    val (uid, memId, name) = currentActorAttribution()
    val normalized = record.copy(
      createdByUid = record.createdByUid.ifBlank { uid },
      createdByMemberId = record.createdByMemberId.ifBlank { memId },
      createdByName = record.createdByName.ifBlank { name }
    )
    val prevInv = deductInventoryItemId?.let { id ->
      repository.getCurrentInventorySnapshot().firstOrNull { it.id == id }
    }
    repository.logFoodWaste(normalized, deductInventoryItemId)
    val clearEntities = buildList {
      add("FOOD_WASTE" to normalized.id)
      if (deductInventoryItemId != null) add("INVENTORY_ITEM" to deductInventoryItemId)
    }
    launchCloudSync(
      clearQueueEntities = clearEntities,
      activityCategory = ActivityCategory.WASTE,
      activityAction = ActivityAction.ADDED,
      activitySummary = "Logged food waste for ${normalized.itemName}",
      activityDeepLink = "familyos://sync"
    ) { hid, uids ->
      cloudWorkspaceSyncRepo.upsertWaste(hid, normalized, uids).getOrThrow()
      if (deductInventoryItemId != null) {
        val remaining = repository.getCurrentInventorySnapshot().firstOrNull { it.id == deductInventoryItemId }
        if (remaining != null) {
          if (isCurrentActorOwnerOrAdmin(remaining.createdByUid, remaining.createdByMemberId, remaining.createdByName)) {
            cloudWorkspaceSyncRepo.upsertInventory(hid, remaining, uids).getOrThrow()
          } else {
            cloudWorkspaceSyncRepo.updateInventoryQuantityPartial(hid, remaining.id, remaining.quantity, name).getOrThrow()
          }
        } else if (prevInv != null && isCurrentActorOwnerOrAdmin(prevInv.createdByUid, prevInv.createdByMemberId, prevInv.createdByName)) {
          cloudWorkspaceSyncRepo.deleteInventory(hid, deductInventoryItemId).getOrThrow()
        } else if (prevInv != null) {
          cloudWorkspaceSyncRepo.updateInventoryQuantityPartial(hid, prevInv.id, 0.0, name).getOrThrow()
        }
        repository.getCurrentMovementsSnapshot().firstOrNull()?.let { latestMov ->
          cloudWorkspaceSyncRepo.upsertMovement(hid, latestMov, uids)
        }
      }
    }
    showBanner("Food waste recorded with estimated financial loss.")
  }
}

internal fun MainViewModel.performSaveFamilyMember(member: FamilyMember) {
  val gov = actorGovernance.value
  val isSelf = member.id == _activePersonId.value ||
    (member.linkedUid.isNotBlank() && member.linkedUid == gov.actorUid)
  if (!gov.isAdmin && !isSelf) {
    showBanner("🔒 Only an Admin or that member can edit another family member's profile.")
    return
  }
  viewModelScope.launch {
    repository.saveFamilyMember(member)
    launchCloudSync(
      clearQueueEntities = listOf("FAMILY_MEMBER" to member.id),
      activityCategory = ActivityCategory.PROFILE,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Updated family profile for ${member.name}",
      activityDeepLink = "familyos://sync"
    ) { hid, uids ->
      cloudWorkspaceSyncRepo.upsertProfile(hid, member, uids).getOrThrow()
    }
    showBanner("Updated dietary preferences for ${member.name}.")
  }
}

internal fun MainViewModel.performDeleteFamilyMember(id: String) {
  viewModelScope.launch {
    val access = _householdAccessState.value
    val target = familyMembers.value.find { it.id == id }
    if (access is HouseholdAccessState.ApprovedMember) {
      if (!access.isCreator) {
        showBanner("Only the Founding Creator can remove family members from the cloud roster.")
        return@launch
      }
      val uid = Firebase.authOrNull()?.currentUser?.uid
      if (uid != null && id == primaryMemberIdForUid(uid)) {
        showBanner("The household creator cannot be removed.")
        return@launch
      }
      val matchingCloudUid = target?.linkedUid?.takeIf { it.isNotBlank() }
        ?: _approvedMemberUids.value.firstOrNull { primaryMemberIdForUid(it) == id }
      if (matchingCloudUid != null && target != null) {
        cloudHouseholdRepo.removeApprovedMember(access.householdId, matchingCloudUid, target.name)
      }
    } else if (!actorGovernance.value.isAdmin) {
      showBanner("🔒 Only an Admin can remove family members.")
      return@launch
    }
    repository.deleteFamilyMember(id)
    launchCloudSync(
      clearQueueEntities = listOf("FAMILY_MEMBER" to id),
      activityCategory = ActivityCategory.PROFILE,
      activityAction = ActivityAction.DELETED,
      activitySummary = "Removed ${target?.name ?: "family member"} from household",
      activityDeepLink = "familyos://sync"
    ) { hid, _ ->
      cloudWorkspaceSyncRepo.deleteProfile(hid, id).getOrThrow()
    }
    if (_activePersonId.value == id) {
      val remaining = repository.getCurrentMembersSnapshot()
      val fallbackId = remaining.firstOrNull()?.id ?: _creatorAuthority.value.creatorMemberId
      _activePersonId.value = fallbackId
      val uid = (_authSessionState.value as? AuthSessionState.SignedIn)?.uid
      persistActivePersonId(uid, fallbackId)
    }
    recordAdminAuditLog(
      action = AdminAuditAction.MEMBER_REMOVED,
      targetLabel = target?.name ?: "Member",
      summary = "Removed ${target?.name ?: "family member"} from ${_householdName.value}"
    )
    showBanner("Family member removed.")
  }
}

internal fun MainViewModel.performApproveAiMealRecommendation(rec: AiMealRecommendation) {
  if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return
  viewModelScope.launch {
    val (uid, memId, name) = currentActorAttribution()
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, rec.dayOffset)
    val targetDate = dateFormat.format(cal.time)

    val plannedMeal = PlannedMeal(
      id = "ai_rec_${UUID.randomUUID()}",
      dateString = targetDate,
      mealType = rec.mealType,
      recipeId = rec.recipe.id,
      customTitle = rec.recipe.title,
      servings = rec.recipe.servings,
      prepStatus = PrepStatus.NOT_STARTED,
      notes = "AI Approved: ${rec.reasoning}",
      createdByUid = uid,
      createdByMemberId = memId,
      createdByName = name
    )
    repository.savePlannedMeal(plannedMeal)
    launchCloudSync { hid, uids -> cloudWorkspaceSyncRepo.upsertMeal(hid, plannedMeal, uids) }
    if (plannedMeal.reminderEnabled && _reminderSettings.value.mealRemindersEnabled) {
      FamilyNotificationHelper.scheduleMealAlarm(
        getApplication(),
        plannedMeal,
        rec.recipe,
        _reminderSettings.value.defaultMealLeadMinutes
      )
    }
    WidgetUpdateDispatcher.refreshAll(getApplication())
    showBanner("Added '${rec.recipe.title}' to $targetDate!")
  }
}

internal fun MainViewModel.performExtractRecipesFromPdfUri(pdfUri: Uri) {
  importExtractionJob?.cancel()
  importExtractionJob = viewModelScope.launch {
    val resolver = getApplication<Application>().contentResolver
    val displayName = runCatching {
      resolver.query(pdfUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) cursor.getString(idx) else null
        } else null
      }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "recipe.pdf"

    _importExtractionState.value = RecipeImportExtractionUiState.Loading(
      sourceLabel = "Gemini AI PDF Extractor",
      detailText = "Scanning '$displayName' to detect recipes, ingredients & instructions..."
    )

    try {
      val pdfBytes = withContext(Dispatchers.IO) {
        resolver.openInputStream(pdfUri)?.use { stream ->
          val buffer = ByteArrayOutputStream()
          val chunk = ByteArray(16 * 1024)
          var total = 0
          while (true) {
            val read = stream.read(chunk)
            if (read <= 0) break
            total += read
            if (total > RecipeImportEngine.MAX_INLINE_PDF_BYTES) {
              throw IllegalArgumentException(
                "PDF '$displayName' exceeds the 20 MB limit. Please split it into a smaller file."
              )
            }
            buffer.write(chunk, 0, read)
          }
          buffer.toByteArray()
        } ?: throw IllegalStateException("Could not open '$displayName'. Please choose the PDF again.")
      }

      val extracted = RecipeImportEngine.extractRecipesFromPdf(
        pdfBytes = pdfBytes,
        fileName = displayName,
        defaultCardStyle = _appSettings.value.defaultCardStyle,
        familyMembers = familyMembers.value,
        context = getApplication(),
        onProgress = { stepMsg ->
          _importExtractionState.value = RecipeImportExtractionUiState.Loading(
            sourceLabel = "Gemini AI PDF Extractor",
            detailText = stepMsg
          )
        }
      )

      if (extracted.recipes.size == 1) {
        val single = extracted.recipes.first()
        _importExtractionState.value = RecipeImportExtractionUiState.SuccessSingle(
          result = ImportedRecipeResult(
            recipe = single,
            source = RecipeImportSource.PDF_DOCUMENT,
            sourceReference = displayName,
            statusNote = extracted.statusNote,
            photoWarning = extracted.photoWarning
          )
        )
      } else {
        _importExtractionState.value = RecipeImportExtractionUiState.SuccessMultiple(
          recipes = extracted.recipes,
          documentSummary = extracted.documentSummary,
          fileName = extracted.fileName,
          statusNote = extracted.statusNote,
          photoWarning = extracted.photoWarning
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e("MainViewModel", "PDF recipe extraction failed for $displayName", e)
      _importExtractionState.value = RecipeImportExtractionUiState.Error(
        message = e.message ?: e.localizedMessage ?: "Failed to extract recipes from PDF. Please tap Retry.",
        retryAction = RecipeImportRetryAction.PDF,
        lastPdfUri = pdfUri,
        lastPdfFileName = displayName
      )
    }
  }
}

internal fun MainViewModel.performImportFromSamsungFoodInput(rawInput: String) {
  val cleanInput = rawInput.trim()
  if (cleanInput.isBlank()) {
    _importExtractionState.value = RecipeImportExtractionUiState.Error(
      message = "Paste a Samsung Food link, Share Sheet text, or recipe notes first.",
      retryAction = RecipeImportRetryAction.SAMSUNG_FOOD,
      lastSamsungFoodInput = cleanInput
    )
    return
  }

  importExtractionJob?.cancel()
  importExtractionJob = viewModelScope.launch {
    _importExtractionState.value = RecipeImportExtractionUiState.Loading(
      sourceLabel = "Samsung Food Importer",
      detailText = "Extracting ingredients, steps & dish photo from Samsung Food..."
    )
    try {
      val result = RecipeImportEngine.importFromSamsungFood(
        rawInput = cleanInput,
        defaultCardStyle = _appSettings.value.defaultCardStyle,
        context = getApplication(),
        onProgress = { stepMsg ->
          _importExtractionState.value = RecipeImportExtractionUiState.Loading(
            sourceLabel = "Samsung Food Importer",
            detailText = stepMsg
          )
        }
      )
      _importExtractionState.value = RecipeImportExtractionUiState.SuccessSingle(result = result)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e("MainViewModel", "Samsung Food import failed", e)
      _importExtractionState.value = RecipeImportExtractionUiState.Error(
        message = e.message ?: e.localizedMessage ?: "Could not import from Samsung Food. Tap Retry.",
        retryAction = RecipeImportRetryAction.SAMSUNG_FOOD,
        lastSamsungFoodInput = cleanInput
      )
    }
  }
}

internal fun MainViewModel.performGenerateExactAiPhotoForRecipe(recipe: Recipe) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Recipe Photo generation is disabled for your profile.")
    return
  }
  if (!requireSpaceEdit(GovernanceSpace.KITCHEN, recipe.createdByUid, recipe.createdByMemberId, recipe.createdByName)) return
  if (_recipePhotoUpdatingIds.value.contains(recipe.id)) return
  viewModelScope.launch {
    _recipePhotoUpdatingIds.value = _recipePhotoUpdatingIds.value + recipe.id
    try {
      val result = RecipeMediaPipeline.generateExactDishPhoto(
        context = getApplication(),
        recipeTitle = recipe.title,
        description = recipe.description,
        ingredients = recipe.ingredients,
        category = recipe.category,
        recipeId = recipe.id
      )
      val resolved = result.getOrNull()
      if (resolved != null) {
        val updated = RecipeMediaPipeline.applyResolvedPhoto(recipe, resolved)
        repository.saveRecipe(updated)
        if (_selectedRecipe.value?.id == updated.id) {
          _selectedRecipe.value = updated
        }
        launchCloudSync(
          clearQueueEntities = listOf("RECIPE" to updated.id),
          activityCategory = ActivityCategory.RECIPE,
          activityAction = ActivityAction.UPDATED,
          activitySummary = "Generated exact AI dish photo (${resolved.photoFileName}) for \"${updated.title}\"",
          activityDeepLink = "familyos://cookbook/${updated.id}"
        ) { hid, uids ->
          cloudWorkspaceSyncRepo.upsertRecipe(hid, updated, uids).getOrThrow()
        }
        WidgetUpdateDispatcher.refreshAll(getApplication())
        showBanner("Saved exact dish photo '${resolved.photoFileName}' & synced with family.")
      } else {
        showBanner(
          result.exceptionOrNull()?.message
            ?: "Could not generate exact AI dish photo for '${recipe.title}'. Tap Retry."
        )
      }
    } finally {
      _recipePhotoUpdatingIds.value = _recipePhotoUpdatingIds.value - recipe.id
    }
  }
}

internal fun MainViewModel.performUpdateRecipePhotoFromPickerUri(recipe: Recipe, imageUri: Uri) {
  if (!requireSpaceEdit(GovernanceSpace.KITCHEN, recipe.createdByUid, recipe.createdByMemberId, recipe.createdByName)) return
  if (_recipePhotoUpdatingIds.value.contains(recipe.id)) return
  viewModelScope.launch {
    _recipePhotoUpdatingIds.value = _recipePhotoUpdatingIds.value + recipe.id
    try {
      val result = RecipeMediaPipeline.saveFromContentUri(
        context = getApplication(),
        sourceUri = imageUri,
        recipeTitle = recipe.title,
        recipeId = recipe.id
      )
      val resolved = result.getOrNull()
      if (resolved != null) {
        val updated = RecipeMediaPipeline.applyResolvedPhoto(recipe, resolved)
        repository.saveRecipe(updated)
        if (_selectedRecipe.value?.id == updated.id) {
          _selectedRecipe.value = updated
        }
        launchCloudSync(
          clearQueueEntities = listOf("RECIPE" to updated.id),
          activityCategory = ActivityCategory.RECIPE,
          activityAction = ActivityAction.UPDATED,
          activitySummary = "Updated recipe photo (${resolved.photoFileName}) for \"${updated.title}\"",
          activityDeepLink = "familyos://cookbook/${updated.id}"
        ) { hid, uids ->
          cloudWorkspaceSyncRepo.upsertRecipe(hid, updated, uids).getOrThrow()
        }
        WidgetUpdateDispatcher.refreshAll(getApplication())
        showBanner("Saved photo as '${resolved.photoFileName}' & synced with family.")
      } else {
        showBanner(
          result.exceptionOrNull()?.message ?: "Could not save selected recipe photo."
        )
      }
    } finally {
      _recipePhotoUpdatingIds.value = _recipePhotoUpdatingIds.value - recipe.id
    }
  }
}

internal fun MainViewModel.performSaveAllExtractedRecipes(extractedRecipes: List<Recipe>) {
  if (extractedRecipes.isEmpty()) return
  if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return
  viewModelScope.launch {
    val (uid, memId, name) = currentActorAttribution()
    val normalizedList = extractedRecipes.map { rec ->
      rec.copy(
        createdByUid = rec.createdByUid.ifBlank { uid },
        createdByMemberId = rec.createdByMemberId.ifBlank { memId },
        createdByName = rec.createdByName.ifBlank { name }
      )
    }
    normalizedList.forEach { rec -> repository.saveRecipe(rec) }
    launchCloudSync(
      clearQueueEntities = normalizedList.map { "RECIPE" to it.id },
      activityCategory = ActivityCategory.RECIPE,
      activityAction = ActivityAction.ADDED,
      activitySummary = "Imported ${normalizedList.size} recipe(s) to Cookbook",
      activityDeepLink = "familyos://cookbook"
    ) { hid, uids ->
      normalizedList.forEach { rec ->
        cloudWorkspaceSyncRepo.upsertRecipe(hid, rec, uids).getOrThrow()
      }
    }
    WidgetUpdateDispatcher.refreshAll(getApplication())
    showBanner("Saved ${normalizedList.size} recipes to your Cookbook!")
  }
}

internal fun MainViewModel.performHandleScannedQrPayload(payload: String) {
  viewModelScope.launch {
    val trimmed = payload.trim()
    val cookbookRecipeId = GoogleCalendarConnector.extractCookbookRecipeId(trimmed)
    if (cookbookRecipeId != null) {
      if (cookbookRecipeId.isBlank()) {
        openCookbookTab("Opened Cookbook")
        return@launch
      }
      val resolvedFromMemory = recipes.value.firstOrNull {
        it.id.equals(cookbookRecipeId, ignoreCase = true)
      }
      val resolvedRecipe = resolvedFromMemory
        ?: repository.getRecipeById(cookbookRecipeId)
        ?: repository.getCurrentRecipesSnapshot().firstOrNull {
          it.id.equals(cookbookRecipeId, ignoreCase = true)
        }
      if (resolvedRecipe != null) {
        openRecipeInCookbook(
          recipe = resolvedRecipe,
          bannerText = "Opened ${resolvedRecipe.title} in Cookbook"
        )
      } else {
        openCookbookTab("Recipe not found — opened Cookbook to browse or search")
      }
      return@launch
    }

    when {
      trimmed.startsWith("familyos://sync", ignoreCase = true) -> {
        _activeSubScreen.value = SubScreen.SYNC_CENTER; return@launch
      }
      trimmed.startsWith("familyos://chores", ignoreCase = true) -> {
        enterSpace(SpaceWorkspace.CHORES, 0); return@launch
      }
      trimmed.startsWith("familyos://wardrobe", ignoreCase = true) -> {
        enterSpace(SpaceWorkspace.WARDROBE, 0); return@launch
      }
      trimmed.startsWith("familyos://bodycare", ignoreCase = true) -> {
        enterSpace(SpaceWorkspace.BODY_CARE, 0); return@launch
      }
      trimmed.startsWith("familyos://health", ignoreCase = true) -> {
        openHealthMedicineHub(); return@launch
      }
      trimmed.startsWith("familyos://join", ignoreCase = true) -> {
        val parsedUri = runCatching { android.net.Uri.parse(trimmed) }.getOrNull()
        val rawCode = parsedUri?.getQueryParameter("code")
          ?.takeIf { it.isNotBlank() }
          ?: trimmed.substringAfter("familyos://join/", "").substringBefore("?").trim()
        val cleanCode = rawCode.uppercase(java.util.Locale.US).filter { it.isLetterOrDigit() }.take(12)
        if (cleanCode.isNotBlank()) {
          supabaseWebDelegate.setPendingJoinInviteCode(cleanCode)
          showBanner("Invite code $cleanCode loaded — sign in and tap Join Household!")
        } else {
          showBanner("Opened Family Invite & Sync Hub")
        }
        _activeSubScreen.value = SubScreen.LAPTOP_DESKTOP_HUB
        return@launch
      }
      trimmed.startsWith("familyos://laptop", ignoreCase = true) -> {
        _activeSubScreen.value = SubScreen.LAPTOP_DESKTOP_HUB
        showBanner("Opened Laptop & Web Companion Hub")
        return@launch
      }
      trimmed.startsWith("familyos://emergency_drill", ignoreCase = true) -> {
        val scenarioId = trimmed.substringAfter("familyos://emergency_drill/", "").trim()
        _activeSubScreen.value = SubScreen.EMERGENCY_READINESS
        if (scenarioId.isNotBlank()) {
          startEmergencyLiveDrill(scenarioId = scenarioId, isSurprise = true, voice = true)
        }
        return@launch
      }
      trimmed.startsWith("familyos://reminders", ignoreCase = true) -> {
        _activeSubScreen.value = SubScreen.REMINDERS_CALENDAR
        showBanner("Opened Google Calendar & Smart App Notifications Hub")
        return@launch
      }
      trimmed.startsWith("familyos://inventory", ignoreCase = true) -> {
        enterSpace(SpaceWorkspace.KITCHEN, 3)
        _requestedKitchenSubTab.value = 0
        showBanner("Opened Kitchen Inventory")
        return@launch
      }
      trimmed.startsWith("familyos://grocery", ignoreCase = true) -> {
        enterSpace(SpaceWorkspace.KITCHEN, 3)
        _requestedKitchenSubTab.value = 1
        showBanner("Opened Smart Grocery List")
        return@launch
      }
      trimmed.startsWith("familyos://calendar", ignoreCase = true) -> {
        enterSpace(SpaceWorkspace.KITCHEN, 1); return@launch
      }
      trimmed.startsWith("familyos://today", ignoreCase = true) -> {
        enterSpace(SpaceWorkspace.KITCHEN, 0); return@launch
      }
      trimmed.startsWith("familyos://relationships", ignoreCase = true) -> {
        _activeSubScreen.value = SubScreen.RELATIONSHIPS; return@launch
      }
      trimmed.startsWith("familyos://budget", ignoreCase = true) -> {
        _activeSubScreen.value = SubScreen.BUDGET; return@launch
      }
      trimmed.startsWith("familyos://profiles", ignoreCase = true) -> {
        _activeSubScreen.value = SubScreen.FAMILY_PROFILES; return@launch
      }
      trimmed.startsWith("familyos://maintenance", ignoreCase = true) -> {
        _activeSubScreen.value = SubScreen.HOME_MAINTENANCE; return@launch
      }
      trimmed.startsWith("familyos://settings", ignoreCase = true) -> {
        _activeSubScreen.value = SubScreen.SETTINGS; return@launch
      }
      trimmed.startsWith("familyos://print", ignoreCase = true) -> {
        _activeSubScreen.value = SubScreen.PRINT_CENTER; return@launch
      }
      trimmed.startsWith("familyos://checklists", ignoreCase = true) -> {
        _activeSubScreen.value = SubScreen.CHECKLISTS; return@launch
      }
      trimmed.startsWith("familyos://goals", ignoreCase = true) -> {
        _activeSubScreen.value = SubScreen.GOALS_PROJECTS; return@launch
      }
      trimmed.startsWith("familyos://routines", ignoreCase = true) -> {
        _activeSubScreen.value = SubScreen.ROUTINES; return@launch
      }
      trimmed.startsWith("familyos://finance_bills", ignoreCase = true) -> {
        openFinanceHub(FinanceHubTab.BILLS_CARDS)
        return@launch
      }
      trimmed.startsWith("familyos://finance_homebank", ignoreCase = true) ||
        trimmed.startsWith("familyos://homebank", ignoreCase = true) -> {
        openFinanceHub(FinanceHubTab.HOME_BANK)
        return@launch
      }
      trimmed.startsWith("familyos://finance_goals", ignoreCase = true) -> {
        openFinanceHub(FinanceHubTab.GOALS)
        return@launch
      }
      trimmed.startsWith("familyos://finance_foresight", ignoreCase = true) -> {
        openFinanceHub(FinanceHubTab.FORESIGHT)
        return@launch
      }
      trimmed.startsWith("familyos://finance_forecast", ignoreCase = true) -> {
        openFinanceHub(FinanceHubTab.BUDGET_FORECAST)
        return@launch
      }
      trimmed.startsWith("familyos://finance_cashflow", ignoreCase = true) -> {
        openFinanceHub(FinanceHubTab.CASH_FLOW)
        return@launch
      }
      trimmed.startsWith("familyos://finance", ignoreCase = true) -> {
        openFinanceHub(FinanceHubTab.OVERVIEW)
        return@launch
      }
      trimmed.startsWith("familyos://library", ignoreCase = true) -> {
        enterSpace(SpaceWorkspace.LIBRARY_GROWTH, 0); return@launch
      }
      trimmed.startsWith("familyos://emergency", ignoreCase = true) -> {
        _activeSubScreen.value = SubScreen.EMERGENCY_READINESS; return@launch
      }
      trimmed.startsWith("familyos://guide", ignoreCase = true) -> {
        _activeSubScreen.value = SubScreen.FAMILY_GUIDE; return@launch
      }
      trimmed.startsWith("familyos://wishlist", ignoreCase = true) -> {
        _activeSubScreen.value = SubScreen.SPACE_WISHLIST; return@launch
      }
      trimmed.startsWith("familyos://importer", ignoreCase = true) -> {
        enterSpace(SpaceWorkspace.KITCHEN, 0)
        _requestedImporterFromDeepLink.value = true
        return@launch
      }
    }

    val currentList = recipes.value.ifEmpty { repository.getCurrentRecipesSnapshot() }
    val parsed = RecipeCardPrinter.parseQrPayload(payload, currentList)
    if (parsed != null) {
      val (resolvedRecipeRaw, targetType) = parsed
      val existsLocally = currentList.any { it.id == resolvedRecipeRaw.id }
      val resolvedRecipe = if (!existsLocally) {
        if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return@launch
        val (uid, memId, name) = currentActorAttribution()
        val stamped = resolvedRecipeRaw.copy(
          createdByUid = resolvedRecipeRaw.createdByUid.ifBlank { uid },
          createdByMemberId = resolvedRecipeRaw.createdByMemberId.ifBlank { memId },
          createdByName = resolvedRecipeRaw.createdByName.ifBlank { name }
        )
        repository.saveRecipe(stamped)
        launchCloudSync(
          clearQueueEntities = listOf("RECIPE" to stamped.id),
          activityCategory = ActivityCategory.RECIPE,
          activityAction = ActivityAction.ADDED,
          activitySummary = "Imported recipe \"${stamped.title}\" via QR",
          activityDeepLink = "familyos://cookbook/${stamped.id}"
        ) { hid, uids ->
          cloudWorkspaceSyncRepo.upsertRecipe(hid, stamped, uids).getOrThrow()
        }
        _syncStatus.value = if (isDeviceOnline.value) {
          "Live Sync Active (${_householdInviteCode.value})"
        } else {
          "Offline Mode (Saved in Local Room)"
        }
        stamped
      } else {
        resolvedRecipeRaw
      }
      if (targetType == ScannedQrTargetType.COOKING_INSTRUCTIONS) {
        startCooking(resolvedRecipe, null)
        showBanner("Instructions QR connected: Showing step-by-step instructions & measurements for ${resolvedRecipe.title}")
      } else {
        openRecipeInCookbook(
          recipe = resolvedRecipe,
          bannerText = "Recipe QR connected: Opened ${resolvedRecipe.title} from Cookbook"
        )
      }
    } else {
      val importedResult = RecipeImportEngine.importFromQrPayload(
        qrPayload = trimmed,
        existingRecipes = currentList,
        defaultCardStyle = _appSettings.value.defaultCardStyle
      )
      if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return@launch
      val (uid, memId, name) = currentActorAttribution()
      val stamped = importedResult.recipe.copy(
        createdByUid = importedResult.recipe.createdByUid.ifBlank { uid },
        createdByMemberId = importedResult.recipe.createdByMemberId.ifBlank { memId },
        createdByName = importedResult.recipe.createdByName.ifBlank { name }
      )
      repository.saveRecipe(stamped)
      launchCloudSync(
        clearQueueEntities = listOf("RECIPE" to stamped.id),
        activityCategory = ActivityCategory.RECIPE,
        activityAction = ActivityAction.ADDED,
        activitySummary = "Imported \"${stamped.title}\" to Cookbook",
        activityDeepLink = "familyos://cookbook/${stamped.id}"
      ) { hid, uids ->
        cloudWorkspaceSyncRepo.upsertRecipe(hid, stamped, uids).getOrThrow()
      }
      openRecipeInCookbook(
        recipe = stamped,
        bannerText = "Imported '${stamped.title}' from QR Code & synced across devices!"
      )
    }
  }
}
