package com.example.familyos.data.remote

import androidx.annotation.Keep
import com.example.familyos.model.AppSettings
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.FoodWasteRecord
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.InventoryMovement
import com.example.familyos.model.MealBoardCardStyle
import com.example.familyos.model.MealType
import com.example.familyos.model.MeasurementSystemPreference
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.RecipeIngredient
import com.example.familyos.model.ReminderSettings
import com.example.familyos.model.StorageLocation
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudRecipeIngredient(
  val name: String = "",
  val amount: Double = 1.0,
  val unit: String = "",
  val notes: String = ""
) {
  fun toDomainModel(): RecipeIngredient = RecipeIngredient(
    name = name,
    amount = amount,
    unit = unit,
    notes = notes
  )
}

@Keep
@IgnoreExtraProperties
data class CloudHouseholdRecipe(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val title: String = "",
  val description: String = "",
  val category: String = RecipeCategory.DINNER.name,
  val prepTimeMinutes: Long = 10L,
  val cookTimeMinutes: Long = 20L,
  val servings: Long = 4L,
  val difficulty: String = "Medium",
  val estimatedCostCents: Long = 0L,
  val instructions: List<String> = emptyList(),
  val ingredients: List<CloudRecipeIngredient> = emptyList(),
  val calories: Long = 0L,
  val proteinGrams: Long = 0L,
  val carbsGrams: Long = 0L,
  val fatGrams: Long = 0L,
  val fiberGrams: Long = 0L,
  val sodiumMg: Long = 0L,
  val tags: List<String> = emptyList(),
  val favorite: Boolean = false,
  val archived: Boolean = false,
  val notes: String = "",
  val cardStyleSerialized: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = "",
  val photoUri: String = "",
  val photoFileName: String = "",
  val photoSource: String = "",
  val syncedPhotoData: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): Recipe {
    val resolvedCategory = RecipeCategory.entries.firstOrNull { it.name == category } ?: RecipeCategory.DINNER
    return Recipe(
      id = id,
      title = title,
      description = description,
      category = resolvedCategory,
      prepTimeMinutes = prepTimeMinutes.toInt().coerceAtLeast(0),
      cookTimeMinutes = cookTimeMinutes.toInt().coerceAtLeast(0),
      servings = servings.toInt().coerceAtLeast(1),
      difficulty = difficulty.ifBlank { "Medium" },
      estimatedCostCents = estimatedCostCents.toInt().coerceAtLeast(0),
      instructions = instructions,
      ingredients = ingredients.map { it.toDomainModel() },
      calories = calories.toInt().coerceAtLeast(0),
      proteinGrams = proteinGrams.toInt().coerceAtLeast(0),
      carbsGrams = carbsGrams.toInt().coerceAtLeast(0),
      fatGrams = fatGrams.toInt().coerceAtLeast(0),
      fiberGrams = fiberGrams.toInt().coerceAtLeast(0),
      sodiumMg = sodiumMg.toInt().coerceAtLeast(0),
      tags = tags,
      isFavorite = favorite,
      isArchived = archived,
      notes = notes,
      cardStyle = MealBoardCardStyle.deserialize(cardStyleSerialized),
      createdByUid = userId,
      createdByMemberId = createdByMemberId,
      createdByName = createdByName,
      photoUri = photoUri,
      photoFileName = photoFileName,
      photoSource = photoSource,
      syncedPhotoData = syncedPhotoData
    )
  }
}

@Keep
@IgnoreExtraProperties
data class CloudHouseholdMeal(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val dateString: String = "",
  val mealType: String = MealType.DINNER.name,
  val recipeId: String = "",
  val customTitle: String = "",
  val servings: Long = 4L,
  val assignedMemberId: String = "",
  val prepStatus: String = PrepStatus.NOT_STARTED.name,
  val servingTime: String = "18:30",
  val notes: String = "",
  val reminderLeadMinutes: Long = 30L,
  val reminderEnabled: Boolean = true,
  val syncedToCalendar: Boolean = false,
  val cardStyleOverride: String = "",
  val cookedByMemberName: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): PlannedMeal {
    val resolvedMealType = MealType.entries.firstOrNull { it.name == mealType } ?: MealType.DINNER
    val resolvedStatus = PrepStatus.entries.firstOrNull { it.name == prepStatus } ?: PrepStatus.NOT_STARTED
    return PlannedMeal(
      id = id,
      dateString = dateString,
      mealType = resolvedMealType,
      recipeId = recipeId.ifBlank { null },
      customTitle = customTitle,
      servings = servings.toInt().coerceAtLeast(1),
      assignedMemberId = assignedMemberId.ifBlank { null },
      prepStatus = resolvedStatus,
      servingTime = servingTime.ifBlank { "18:30" },
      notes = notes,
      reminderLeadMinutes = reminderLeadMinutes.toInt().coerceAtLeast(0),
      reminderEnabled = reminderEnabled,
      syncedToGoogleCalendar = syncedToCalendar,
      cardStyleOverride = cardStyleOverride,
      cookedByMemberName = cookedByMemberName,
      createdByUid = userId,
      createdByMemberId = createdByMemberId,
      createdByName = createdByName
    )
  }
}

@Keep
@IgnoreExtraProperties
data class CloudHouseholdInventory(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val name: String = "",
  val category: String = InventoryCategory.PANTRY.name,
  val location: String = StorageLocation.PANTRY.name,
  val quantity: Double = 0.0,
  val unit: String = "items",
  val minStockLevel: Double = 1.0,
  val purchaseDate: String = "",
  val expirationDate: String = "",
  val priceCents: Long = 0L,
  val barcode: String = "",
  val leftover: Boolean = false,
  val subLocation: String = "",
  val itemPhotoUri: String = "",
  val locationPhotoUri: String = "",
  val notes: String = "",
  val updatedByMemberName: String = "Family",
  val createdByMemberId: String = "",
  val createdByName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): InventoryItem {
    val resolvedCategory = InventoryCategory.entries.firstOrNull { it.name == category } ?: InventoryCategory.PANTRY
    val resolvedLocation = StorageLocation.entries.firstOrNull { it.name == location } ?: StorageLocation.PANTRY
    return InventoryItem(
      id = id,
      name = name,
      category = resolvedCategory,
      location = resolvedLocation,
      quantity = quantity.coerceAtLeast(0.0),
      unit = unit.ifBlank { "items" },
      minStockLevel = minStockLevel.coerceAtLeast(0.0),
      purchaseDate = purchaseDate,
      expirationDate = expirationDate,
      priceCents = priceCents.toInt().coerceAtLeast(0),
      barcode = barcode,
      isLeftover = leftover,
      subLocation = subLocation,
      itemPhotoUri = itemPhotoUri,
      locationPhotoUri = locationPhotoUri,
      notes = notes,
      updatedByMemberName = updatedByMemberName,
      createdByUid = userId,
      createdByMemberId = createdByMemberId,
      createdByName = createdByName
    )
  }
}

@Keep
@IgnoreExtraProperties
data class CloudHouseholdMovement(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val itemId: String = "",
  val itemName: String = "",
  val changeAmount: Double = 0.0,
  val unit: String = "items",
  val reason: String = "",
  val timestampMillis: Long = 0L,
  val performedByMemberName: String = "Family",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): InventoryMovement = InventoryMovement(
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

@Keep
@IgnoreExtraProperties
data class CloudHouseholdWaste(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val itemName: String = "",
  val quantity: Double = 0.0,
  val unit: String = "items",
  val reason: String = "Expired",
  val estimatedLossCents: Long = 0L,
  val timestampMillis: Long = 0L,
  val createdByMemberId: String = "",
  val createdByName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): FoodWasteRecord = FoodWasteRecord(
    id = id,
    itemName = itemName,
    quantity = quantity.coerceAtLeast(0.0),
    unit = unit,
    reason = reason,
    estimatedLossCents = estimatedLossCents.toInt().coerceAtLeast(0),
    timestampMillis = timestampMillis,
    createdByUid = userId,
    createdByMemberId = createdByMemberId,
    createdByName = createdByName
  )
}

@Keep
@IgnoreExtraProperties
data class CloudHouseholdMemberProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val name: String = "",
  val role: String = "Family Member",
  val avatarColorHex: String = "#10B981",
  val portionMultiplier: Double = 1.0,
  val allergies: List<String> = emptyList(),
  val dietaryRestrictions: List<String> = emptyList(),
  val dislikes: List<String> = emptyList(),
  val favoriteFoods: List<String> = emptyList(),
  val linkedUid: String = "",
  val avatarPhotoUri: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): FamilyMember = FamilyMember(
    id = id,
    name = name,
    role = role,
    avatarColorHex = avatarColorHex.ifBlank { "#10B981" },
    portionMultiplier = portionMultiplier.coerceIn(0.1, 10.0),
    allergies = allergies,
    dietaryRestrictions = dietaryRestrictions,
    dislikes = dislikes,
    favoriteFoods = favoriteFoods,
    linkedUid = linkedUid,
    avatarPhotoUri = avatarPhotoUri.trim().take(800)
  )
}

@Keep
@IgnoreExtraProperties
data class CloudHouseholdWorkspaceSettings(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val measurementSystem: String = MeasurementSystemPreference.IMPERIAL.name,
  val autoConvertUnits: Boolean = true,
  val currencySymbol: String = "$",
  val defaultMinStockLevel: Double = 1.0,
  val defaultCardStyleSerialized: String = "",
  val defaultInventoryPrintGroupedByLocation: Boolean = false,
  val defaultShoppingPrintScope: Long = 0L,
  val includePricesOnPrintedPdfs: Boolean = true,
  val includePhotosOnPrintedPdfs: Boolean = true,
  val weeklyBudgetCents: Long = 17500L,
  val monthlyBudgetCents: Long = 75000L,
  val mealRemindersEnabled: Boolean = true,
  val expiryAlertsEnabled: Boolean = true,
  val groceryRemindersEnabled: Boolean = true,
  val breakfastDefaultTime: String = "08:00",
  val lunchDefaultTime: String = "12:30",
  val dinnerDefaultTime: String = "18:30",
  val snackDefaultTime: String = "15:30",
  val defaultMealLeadMinutes: Long = 30L,
  val expiryWarningHours: Long = 48L,
  val groceryTripDay: String = "Saturday",
  val groceryTripTime: String = "10:00",
  val autoSyncMealsToGoogleCalendar: Boolean = false,
  val defaultChoresRequireApproval: Boolean = false,
  val autoGenerateMealChores: Boolean = true,
  val choreStreakBonusEnabled: Boolean = true,
  val defaultMaxWearsBeforeWash: Long = 2L,
  val autoCreateLaundryChoreFromWashQueue: Boolean = true,
  val bodyCareExpiryWarningDays: Long = 30L,
  val autoSuggestBodyCareRefills: Boolean = true,
  val choreRemindersEnabled: Boolean = true,
  val choreDailyDigestTime: String = "19:30",
  val wardrobeWashRemindersEnabled: Boolean = true,
  val bodyCareRemindersEnabled: Boolean = true,
  val bodyCareDefaultMorningTime: String = "07:30",
  val bodyCareDefaultEveningTime: String = "21:15",
  val annualGiftBudgetCents: Long = 120000L,
  val relationshipRemindersEnabled: Boolean = true,
  val relationshipLeadDays: Long = 7L,
  val calendarEventRemindersEnabled: Boolean = true,
  val calendarEventLeadMinutes: Long = 30L,
  val maintenanceRemindersEnabled: Boolean = true,
  val budgetAlertsEnabled: Boolean = true,
  val budgetAlertThresholdPercent: Long = 80L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun applyToAppSettings(current: AppSettings): AppSettings {
    val resolvedMeasurement = MeasurementSystemPreference.entries
      .firstOrNull { it.name == measurementSystem } ?: current.measurementSystem
    return current.copy(
      measurementSystem = resolvedMeasurement,
      autoConvertUnits = autoConvertUnits,
      currencySymbol = currencySymbol.ifBlank { "$" },
      defaultMinStockLevel = defaultMinStockLevel.coerceAtLeast(0.0),
      defaultCardStyle = MealBoardCardStyle.deserialize(defaultCardStyleSerialized),
      defaultInventoryPrintGroupedByLocation = defaultInventoryPrintGroupedByLocation,
      defaultShoppingPrintScope = defaultShoppingPrintScope.toInt().coerceIn(0, 10),
      includePricesOnPrintedPdfs = includePricesOnPrintedPdfs,
      includePhotosOnPrintedPdfs = includePhotosOnPrintedPdfs,
      defaultChoresRequireApproval = defaultChoresRequireApproval,
      autoGenerateMealChores = autoGenerateMealChores,
      choreStreakBonusEnabled = choreStreakBonusEnabled,
      defaultMaxWearsBeforeWash = defaultMaxWearsBeforeWash.toInt().coerceIn(1, 20),
      autoCreateLaundryChoreFromWashQueue = autoCreateLaundryChoreFromWashQueue,
      bodyCareExpiryWarningDays = bodyCareExpiryWarningDays.toInt().coerceIn(7, 90),
      autoSuggestBodyCareRefills = autoSuggestBodyCareRefills
    )
  }

  fun toFoodBudget(): FoodBudget = FoodBudget(
    weeklyBudgetCents = weeklyBudgetCents.toInt().coerceAtLeast(0),
    monthlyBudgetCents = monthlyBudgetCents.toInt().coerceAtLeast(0),
    annualGiftBudgetCents = annualGiftBudgetCents.toInt().coerceAtLeast(0),
    currencySymbol = currencySymbol.ifBlank { "$" }
  )

  fun toReminderSettings(): ReminderSettings = ReminderSettings(
    mealRemindersEnabled = mealRemindersEnabled,
    expiryAlertsEnabled = expiryAlertsEnabled,
    groceryRemindersEnabled = groceryRemindersEnabled,
    breakfastDefaultTime = breakfastDefaultTime.ifBlank { "08:00" },
    lunchDefaultTime = lunchDefaultTime.ifBlank { "12:30" },
    dinnerDefaultTime = dinnerDefaultTime.ifBlank { "18:30" },
    snackDefaultTime = snackDefaultTime.ifBlank { "15:30" },
    defaultMealLeadMinutes = defaultMealLeadMinutes.toInt().coerceIn(0, 1440),
    expiryWarningHours = expiryWarningHours.toInt().coerceIn(0, 720),
    groceryTripDay = groceryTripDay.ifBlank { "Saturday" },
    groceryTripTime = groceryTripTime.ifBlank { "10:00" },
    autoSyncMealsToGoogleCalendar = autoSyncMealsToGoogleCalendar,
    calendarEventRemindersEnabled = calendarEventRemindersEnabled,
    calendarEventLeadMinutes = calendarEventLeadMinutes.toInt().coerceIn(0, 1440),
    choreRemindersEnabled = choreRemindersEnabled,
    choreDailyDigestTime = choreDailyDigestTime.ifBlank { "19:30" },
    maintenanceRemindersEnabled = maintenanceRemindersEnabled,
    wardrobeWashRemindersEnabled = wardrobeWashRemindersEnabled,
    bodyCareRemindersEnabled = bodyCareRemindersEnabled,
    bodyCareDefaultMorningTime = bodyCareDefaultMorningTime.ifBlank { "07:30" },
    bodyCareDefaultEveningTime = bodyCareDefaultEveningTime.ifBlank { "21:15" },
    relationshipRemindersEnabled = relationshipRemindersEnabled,
    relationshipLeadDays = relationshipLeadDays.toInt().coerceIn(0, 90),
    budgetAlertsEnabled = budgetAlertsEnabled,
    budgetAlertThresholdPercent = budgetAlertThresholdPercent.toInt().coerceIn(10, 100)
  )
}


