package com.example.familyos.data.remote

import com.example.familyos.data.local.BodyCareLogRichPayload
import com.example.familyos.data.local.BodyCareProductRichPayload
import com.example.familyos.data.local.BodyCareRoutineRichPayload
import com.example.familyos.data.local.JsonHelper
import com.example.familyos.data.local.OutfitPlanRichPayload
import com.example.familyos.data.local.WardrobeItemRichPayload
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.AppSettings
import com.example.familyos.model.BodyCareLog
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.ChoreActivityLog
import com.example.familyos.model.ChoreReward
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.ChoreSupplyItem
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.FoodWasteRecord
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdNote
import com.example.familyos.model.HouseholdPermissionsPolicy
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.InventoryMovement
import com.example.familyos.model.MaintenanceServiceLog
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.Recipe
import com.example.familyos.model.ReminderSettings
import com.example.familyos.model.StockLevel
import com.example.familyos.model.WardrobeCapsule
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WishlistGoalPillar
import com.example.familyos.model.WishlistItem
import com.example.familyos.model.GovernancePolicySerializer
import com.google.firebase.firestore.FieldValue

internal object CloudPayloadMapper {

  fun recipeMutableFields(recipe: Recipe, memberUids: List<String>): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "title" to recipe.title.trim().take(160).ifBlank { "Untitled Recipe" },
    "description" to recipe.description.take(1000),
    "category" to recipe.category.name,
    "prepTimeMinutes" to recipe.prepTimeMinutes.coerceIn(0, 10000).toLong(),
    "cookTimeMinutes" to recipe.cookTimeMinutes.coerceIn(0, 10000).toLong(),
    "servings" to recipe.servings.coerceIn(1, 200).toLong(),
    "difficulty" to recipe.difficulty.trim().take(40).ifBlank { "Medium" },
    "estimatedCostCents" to recipe.estimatedCostCents.coerceAtLeast(0).toLong(),
    "instructions" to recipe.instructions.take(100).map { it.take(1000) },
    "ingredients" to recipe.ingredients.take(100).map { ing ->
      mapOf(
        "name" to ing.name.take(120),
        "amount" to ing.amount.coerceAtLeast(0.0),
        "unit" to ing.unit.take(40),
        "notes" to ing.notes.take(200)
      )
    },
    "calories" to recipe.calories.coerceAtLeast(0).toLong(),
    "proteinGrams" to recipe.proteinGrams.coerceAtLeast(0).toLong(),
    "carbsGrams" to recipe.carbsGrams.coerceAtLeast(0).toLong(),
    "fatGrams" to recipe.fatGrams.coerceAtLeast(0).toLong(),
    "fiberGrams" to recipe.fiberGrams.coerceAtLeast(0).toLong(),
    "sodiumMg" to recipe.sodiumMg.coerceAtLeast(0).toLong(),
    "tags" to recipe.tags.take(30).map { it.take(60) },
    "favorite" to recipe.isFavorite,
    "archived" to recipe.isArchived,
    "notes" to recipe.notes.take(2000),
    "cardStyleSerialized" to recipe.cardStyle.serialize().take(500),
    "createdByMemberId" to recipe.createdByMemberId.trim().take(128),
    "createdByName" to recipe.createdByName.trim().take(80),
    // Only sync portable remote URLs in photoUri; device-local files travel via syncedPhotoData + photoFileName.
    "photoUri" to recipe.photoUri.trim().let { uri ->
      if (uri.startsWith("https://", ignoreCase = true) || uri.startsWith("http://", ignoreCase = true)) {
        uri.take(2000)
      } else {
        ""
      }
    },
    "photoFileName" to recipe.photoFileName.trim().take(120),
    "photoSource" to recipe.photoSource.trim().take(40),
    "syncedPhotoData" to recipe.syncedPhotoData.trim().take(195000),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun recipeCreatePayload(uid: String, householdId: String, memberUids: List<String>, recipe: Recipe): Map<String, Any> =
    recipeMutableFields(recipe, memberUids) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )

  fun mealMutableFields(meal: PlannedMeal, memberUids: List<String>): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "dateString" to meal.dateString.trim().take(20).ifBlank { "1970-01-01" },
    "mealType" to meal.mealType.name,
    "recipeId" to (meal.recipeId ?: "").take(128),
    "customTitle" to meal.customTitle.take(160),
    "servings" to meal.servings.coerceIn(1, 200).toLong(),
    "assignedMemberId" to (meal.assignedMemberId ?: "").take(128),
    "prepStatus" to meal.prepStatus.name,
    "servingTime" to meal.servingTime.take(20),
    "notes" to meal.notes.take(1000),
    "reminderLeadMinutes" to meal.reminderLeadMinutes.coerceIn(0, 1440).toLong(),
    "reminderEnabled" to meal.reminderEnabled,
    "syncedToCalendar" to meal.syncedToGoogleCalendar,
    "cardStyleOverride" to meal.cardStyleOverride.take(500),
    "cookedByMemberName" to meal.cookedByMemberName.take(80),
    "createdByMemberId" to meal.createdByMemberId.trim().take(128),
    "createdByName" to meal.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun mealCreatePayload(uid: String, householdId: String, memberUids: List<String>, meal: PlannedMeal): Map<String, Any> =
    mealMutableFields(meal, memberUids) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )

  fun mealCheckOffFields(prepStatus: PrepStatus, cookedByMemberName: String): Map<String, Any> = mapOf(
    "prepStatus" to prepStatus.name,
    "cookedByMemberName" to cookedByMemberName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun inventoryMutableFields(item: InventoryItem, memberUids: List<String>): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "name" to item.name.trim().take(140).ifBlank { "Ingredient" },
    "category" to item.category.name,
    "location" to item.location.name,
    "quantity" to item.quantity.coerceAtLeast(0.0),
    "unit" to item.unit.trim().take(40).ifBlank { "items" },
    "minStockLevel" to item.minStockLevel.coerceAtLeast(0.0),
    "purchaseDate" to item.purchaseDate.take(30),
    "expirationDate" to item.expirationDate.take(30),
    "priceCents" to item.priceCents.coerceAtLeast(0).toLong(),
    "barcode" to item.barcode.take(80),
    "leftover" to item.isLeftover,
    "subLocation" to item.subLocation.take(120),
    "itemPhotoUri" to item.itemPhotoUri.take(500),
    "locationPhotoUri" to item.locationPhotoUri.take(500),
    "notes" to item.notes.take(1000),
    "updatedByMemberName" to item.updatedByMemberName.take(80),
    "createdByMemberId" to item.createdByMemberId.trim().take(128),
    "createdByName" to item.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun inventoryCreatePayload(uid: String, householdId: String, memberUids: List<String>, item: InventoryItem): Map<String, Any> =
    inventoryMutableFields(item, memberUids) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )

  fun inventoryCheckOffFields(quantity: Double, updatedByMemberName: String): Map<String, Any> = mapOf(
    "quantity" to quantity.coerceAtLeast(0.0),
    "updatedByMemberName" to updatedByMemberName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun movementCreatePayload(uid: String, householdId: String, memberUids: List<String>, movement: InventoryMovement): Map<String, Any> = mapOf(
    "userId" to uid,
    "householdId" to householdId,
    "memberUids" to memberUids,
    "itemId" to movement.itemId.take(128).ifBlank { "inv_unknown" },
    "itemName" to movement.itemName.trim().take(140).ifBlank { "Item" },
    "changeAmount" to movement.changeAmount,
    "unit" to movement.unit.trim().take(40).ifBlank { "items" },
    "reason" to movement.reason.trim().take(200).ifBlank { "Updated" },
    "timestampMillis" to movement.timestampMillis.coerceAtLeast(0L),
    "performedByMemberName" to movement.performedByMemberName.take(80),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun wasteMutableFields(record: FoodWasteRecord, memberUids: List<String>): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "itemName" to record.itemName.trim().take(140).ifBlank { "Food Item" },
    "quantity" to record.quantity.coerceAtLeast(0.0),
    "unit" to record.unit.trim().take(40).ifBlank { "items" },
    "reason" to record.reason.trim().take(100).ifBlank { "Expired" },
    "estimatedLossCents" to record.estimatedLossCents.coerceAtLeast(0).toLong(),
    "timestampMillis" to record.timestampMillis.coerceAtLeast(0L),
    "createdByMemberId" to record.createdByMemberId.trim().take(128),
    "createdByName" to record.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun wasteCreatePayload(uid: String, householdId: String, memberUids: List<String>, record: FoodWasteRecord): Map<String, Any> =
    wasteMutableFields(record, memberUids) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )

  fun profileMutableFields(member: FamilyMember, memberUids: List<String>): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "name" to member.name.trim().take(80).ifBlank { "Family Member" },
    "role" to member.role.trim().take(60).ifBlank { "Family Member" },
    "avatarColorHex" to member.avatarColorHex.trim().take(20).ifBlank { "#10B981" },
    "portionMultiplier" to member.portionMultiplier.coerceIn(0.1, 10.0),
    "allergies" to member.allergies.take(30).map { it.take(60) },
    "dietaryRestrictions" to member.dietaryRestrictions.take(30).map { it.take(60) },
    "dislikes" to member.dislikes.take(30).map { it.take(60) },
    "favoriteFoods" to member.favoriteFoods.take(30).map { it.take(60) },
    "linkedUid" to member.linkedUid.trim().take(128),
    "avatarPhotoUri" to member.avatarPhotoUri.trim().take(800),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun profileCreatePayload(uid: String, householdId: String, memberUids: List<String>, member: FamilyMember): Map<String, Any> =
    profileMutableFields(member, memberUids) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )

  fun workspaceSettingsMutableFields(
    appSettings: AppSettings,
    foodBudget: FoodBudget,
    reminderSettings: ReminderSettings,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "measurementSystem" to appSettings.measurementSystem.name,
    "autoConvertUnits" to appSettings.autoConvertUnits,
    "currencySymbol" to foodBudget.currencySymbol.ifBlank { appSettings.currencySymbol }.take(10).ifBlank { "$" },
    "defaultMinStockLevel" to appSettings.defaultMinStockLevel.coerceAtLeast(0.0),
    "defaultCardStyleSerialized" to appSettings.defaultCardStyle.serialize().take(500),
    "defaultInventoryPrintGroupedByLocation" to appSettings.defaultInventoryPrintGroupedByLocation,
    "defaultShoppingPrintScope" to appSettings.defaultShoppingPrintScope.coerceIn(0, 10).toLong(),
    "includePricesOnPrintedPdfs" to appSettings.includePricesOnPrintedPdfs,
    "includePhotosOnPrintedPdfs" to appSettings.includePhotosOnPrintedPdfs,
    "weeklyBudgetCents" to foodBudget.weeklyBudgetCents.coerceAtLeast(0).toLong(),
    "monthlyBudgetCents" to foodBudget.monthlyBudgetCents.coerceAtLeast(0).toLong(),
    "mealRemindersEnabled" to reminderSettings.mealRemindersEnabled,
    "expiryAlertsEnabled" to reminderSettings.expiryAlertsEnabled,
    "groceryRemindersEnabled" to reminderSettings.groceryRemindersEnabled,
    "breakfastDefaultTime" to reminderSettings.breakfastDefaultTime.take(20).ifBlank { "08:00" },
    "lunchDefaultTime" to reminderSettings.lunchDefaultTime.take(20).ifBlank { "12:30" },
    "dinnerDefaultTime" to reminderSettings.dinnerDefaultTime.take(20).ifBlank { "18:30" },
    "snackDefaultTime" to reminderSettings.snackDefaultTime.take(20).ifBlank { "15:30" },
    "defaultMealLeadMinutes" to reminderSettings.defaultMealLeadMinutes.coerceIn(0, 1440).toLong(),
    "expiryWarningHours" to reminderSettings.expiryWarningHours.coerceIn(0, 720).toLong(),
    "groceryTripDay" to reminderSettings.groceryTripDay.take(30).ifBlank { "Saturday" },
    "groceryTripTime" to reminderSettings.groceryTripTime.take(20).ifBlank { "10:00" },
    "autoSyncMealsToGoogleCalendar" to reminderSettings.autoSyncMealsToGoogleCalendar,
    "defaultChoresRequireApproval" to appSettings.defaultChoresRequireApproval,
    "autoGenerateMealChores" to appSettings.autoGenerateMealChores,
    "choreStreakBonusEnabled" to appSettings.choreStreakBonusEnabled,
    "defaultMaxWearsBeforeWash" to appSettings.defaultMaxWearsBeforeWash.coerceIn(1, 20).toLong(),
    "autoCreateLaundryChoreFromWashQueue" to appSettings.autoCreateLaundryChoreFromWashQueue,
    "bodyCareExpiryWarningDays" to appSettings.bodyCareExpiryWarningDays.coerceIn(7, 90).toLong(),
    "autoSuggestBodyCareRefills" to appSettings.autoSuggestBodyCareRefills,
    "choreRemindersEnabled" to reminderSettings.choreRemindersEnabled,
    "choreDailyDigestTime" to reminderSettings.choreDailyDigestTime.take(20).ifBlank { "19:30" },
    "wardrobeWashRemindersEnabled" to reminderSettings.wardrobeWashRemindersEnabled,
    "bodyCareRemindersEnabled" to reminderSettings.bodyCareRemindersEnabled,
    "bodyCareDefaultMorningTime" to reminderSettings.bodyCareDefaultMorningTime.take(20).ifBlank { "07:30" },
    "bodyCareDefaultEveningTime" to reminderSettings.bodyCareDefaultEveningTime.take(20).ifBlank { "21:15" },
    "annualGiftBudgetCents" to foodBudget.annualGiftBudgetCents.coerceIn(0, 100_000_000).toLong(),
    "relationshipRemindersEnabled" to reminderSettings.relationshipRemindersEnabled,
    "relationshipLeadDays" to reminderSettings.relationshipLeadDays.coerceIn(0, 90).toLong(),
    "calendarEventRemindersEnabled" to reminderSettings.calendarEventRemindersEnabled,
    "calendarEventLeadMinutes" to reminderSettings.calendarEventLeadMinutes.coerceIn(0, 1440).toLong(),
    "maintenanceRemindersEnabled" to reminderSettings.maintenanceRemindersEnabled,
    "budgetAlertsEnabled" to reminderSettings.budgetAlertsEnabled,
    "budgetAlertThresholdPercent" to reminderSettings.budgetAlertThresholdPercent.coerceIn(10, 100).toLong(),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun workspaceSettingsCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    appSettings: AppSettings,
    foodBudget: FoodBudget,
    reminderSettings: ReminderSettings
  ): Map<String, Any> =
    workspaceSettingsMutableFields(appSettings, foodBudget, reminderSettings, memberUids) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )

  fun activityCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    actorName: String,
    category: ActivityCategory,
    action: ActivityAction,
    summary: String,
    deepLinkUri: String,
    timestampMillis: Long = System.currentTimeMillis()
  ): Map<String, Any> = mapOf(
    "userId" to uid,
    "householdId" to householdId,
    "memberUids" to memberUids,
    "actorName" to actorName.trim().take(60).ifBlank { "Household Member" },
    "entityCategory" to category.name,
    "actionType" to action.name,
    "summary" to summary.trim().take(240).ifBlank { "Updated household data" },
    "deepLinkUri" to deepLinkUri.trim().take(160),
    "timestampMillis" to timestampMillis.coerceAtLeast(0L),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun choreMutableFields(chore: HouseholdChore, memberUids: List<String>): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "title" to chore.title.trim().take(140).ifBlank { "Household Chore" },
    "description" to chore.description.trim().take(600),
    "zone" to chore.zone.name,
    "recurrence" to chore.recurrence.name,
    "assignmentMode" to chore.assignmentMode.name,
    "assignedMemberId" to chore.assignedMemberId.orEmpty().take(128),
    "assignedMemberName" to chore.assignedMemberName.trim().take(80),
    "assignedMemberIds" to chore.assignedMemberIds.take(20).map { it.take(128) },
    "assignedMemberNames" to chore.assignedMemberNames.take(20).map { it.trim().take(80) },
    "rotationMemberIds" to chore.rotationMemberIds.take(20).map { it.take(128) },
    "rotationIndex" to chore.rotationIndex.coerceIn(0, 1000).toLong(),
    "points" to chore.points.coerceIn(1, 5000).toLong(),
    "dueDateString" to chore.dueDateString.trim().take(20).ifBlank { "2026-01-01" },
    "dueTime" to chore.dueTime.trim().take(20),
    "reminderEnabled" to chore.reminderEnabled,
    "requiresApproval" to chore.requiresApproval,
    "status" to chore.status.name,
    "linkedMealId" to chore.linkedMealId.orEmpty().take(128),
    "linkedMealTitle" to chore.linkedMealTitle.trim().take(140),
    "completedByMemberId" to chore.completedByMemberId.trim().take(128),
    "completedByMemberName" to chore.completedByMemberName.trim().take(80),
    "completedAtMillis" to chore.completedAtMillis.coerceAtLeast(0L),
    "approvalNote" to chore.approvalNote.trim().take(240),
    "streakBonusEligible" to chore.streakBonusEligible,
    "timeBlock" to chore.timeBlock.name,
    "estimatedDurationMinutes" to chore.estimatedDurationMinutes.coerceIn(1, 600).toLong(),
    "checklistJson" to JsonHelper.choreChecklistToJson(chore.checklist.take(30)).take(4000),
    "attachmentsJson" to JsonHelper.choreAttachmentsToJson(chore.attachments.take(15)).take(4000),
    "requiredSupplyIds" to chore.requiredSupplyIds.take(20).map { it.take(128) },
    "referencePhotoUri" to chore.referencePhotoUri.trim().take(600),
    "beforePhotoUri" to chore.beforePhotoUri.trim().take(600),
    "afterPhotoUri" to chore.afterPhotoUri.trim().take(600),
    "requirePhotoProof" to chore.requirePhotoProof,
    "scheduledDaysOfWeek" to chore.scheduledDaysOfWeek.take(7).map { it.trim().take(10) },
    "deleted" to chore.isDeleted,
    "deletedAtMillis" to chore.deletedAtMillis.coerceAtLeast(0L),
    "deletedByMemberName" to chore.deletedByMemberName.trim().take(80),
    "lastAwardedLogIds" to chore.lastAwardedLogIds.take(20).map { it.take(128) },
    "lastCompletionDueDate" to chore.lastCompletionDueDate.trim().take(20),
    "lastCompletionAssignedMemberId" to chore.lastCompletionAssignedMemberId.trim().take(128),
    "lastCompletionAssignedMemberName" to chore.lastCompletionAssignedMemberName.trim().take(80),
    "lastCompletionRotationIndex" to chore.lastCompletionRotationIndex.coerceIn(0, 1000).toLong(),
    "lastCompletionChecklistJson" to chore.lastCompletionChecklistJson.take(4000),
    "createdByMemberId" to chore.createdByMemberId.trim().take(128),
    "createdByName" to chore.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun choreCreatePayload(uid: String, householdId: String, memberUids: List<String>, chore: HouseholdChore): Map<String, Any> =
    choreMutableFields(chore, memberUids) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )

  fun choreCheckOffFields(chore: HouseholdChore): Map<String, Any> = mapOf(
    "status" to chore.status.name,
    "assignedMemberId" to chore.assignedMemberId.orEmpty().take(128),
    "assignedMemberName" to chore.assignedMemberName.trim().take(80),
    "assignedMemberIds" to chore.assignedMemberIds.take(20).map { it.take(128) },
    "assignedMemberNames" to chore.assignedMemberNames.take(20).map { it.trim().take(80) },
    "rotationIndex" to chore.rotationIndex.coerceIn(0, 1000).toLong(),
    "dueDateString" to chore.dueDateString.trim().take(20).ifBlank { "2026-01-01" },
    "completedByMemberId" to chore.completedByMemberId.trim().take(128),
    "completedByMemberName" to chore.completedByMemberName.trim().take(80),
    "completedAtMillis" to chore.completedAtMillis.coerceAtLeast(0L),
    "checklistJson" to JsonHelper.choreChecklistToJson(chore.checklist.take(30)).take(4000),
    "beforePhotoUri" to chore.beforePhotoUri.trim().take(600),
    "afterPhotoUri" to chore.afterPhotoUri.trim().take(600),
    "lastAwardedLogIds" to chore.lastAwardedLogIds.take(20).map { it.take(128) },
    "lastCompletionDueDate" to chore.lastCompletionDueDate.trim().take(20),
    "lastCompletionAssignedMemberId" to chore.lastCompletionAssignedMemberId.trim().take(128),
    "lastCompletionAssignedMemberName" to chore.lastCompletionAssignedMemberName.trim().take(80),
    "lastCompletionRotationIndex" to chore.lastCompletionRotationIndex.coerceIn(0, 1000).toLong(),
    "lastCompletionChecklistJson" to chore.lastCompletionChecklistJson.take(4000),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun choreApprovalFields(status: ChoreStatus, approvalNote: String): Map<String, Any> = mapOf(
    "status" to status.name,
    "approvalNote" to approvalNote.trim().take(240),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun choreRewardMutableFields(reward: ChoreReward, memberUids: List<String>): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "title" to reward.title.trim().take(120).ifBlank { "Family Reward" },
    "description" to reward.description.trim().take(400),
    "pointCost" to reward.pointCost.coerceIn(1, 100000).toLong(),
    "iconKey" to reward.iconKey.trim().take(40).ifBlank { "star" },
    "available" to reward.isAvailable,
    "createdByName" to reward.createdByName.trim().take(80),
    "createdByMemberId" to reward.createdByMemberId.trim().take(128),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun choreRewardCreatePayload(uid: String, householdId: String, memberUids: List<String>, reward: ChoreReward): Map<String, Any> =
    choreRewardMutableFields(reward, memberUids) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )

  fun choreLogCreatePayload(uid: String, householdId: String, memberUids: List<String>, log: ChoreActivityLog): Map<String, Any> = mapOf(
    "userId" to uid,
    "householdId" to householdId,
    "memberUids" to memberUids,
    "choreId" to log.choreId.trim().take(128),
    "rewardId" to log.rewardId.trim().take(128),
    "memberId" to log.memberId.trim().take(128).ifBlank { "mem_unknown" },
    "memberName" to log.memberName.trim().take(80).ifBlank { "Family Member" },
    "entryType" to log.entryType.name,
    "title" to log.title.trim().take(160).ifBlank { "Chore Activity" },
    "pointsDelta" to log.pointsDelta.coerceIn(-100000, 100000).toLong(),
    "dateString" to log.dateString.trim().take(20).ifBlank { "2026-01-01" },
    "timestampMillis" to log.timestampMillis.coerceAtLeast(0L),
    "approvedByName" to log.approvedByName.trim().take(80),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun choreSupplyMutableFields(supply: ChoreSupplyItem, memberUids: List<String>): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "name" to supply.name.trim().take(140).ifBlank { "Cleaning Supply" },
    "category" to supply.category.name,
    "storageLocation" to supply.storageLocation.trim().take(80),
    "stockLevel" to supply.stockLevel.name,
    "quantity" to supply.quantity.coerceIn(0.0, 10000.0),
    "unit" to supply.unit.trim().take(30).ifBlank { "pack" },
    "minQuantity" to supply.minQuantity.coerceIn(0.0, 10000.0),
    "estimatedCostCents" to supply.estimatedCostCents.coerceIn(0, 1000000).toLong(),
    "photoUri" to supply.photoUri.trim().take(600),
    "notes" to supply.notes.trim().take(600),
    "updatedByMemberName" to supply.updatedByMemberName.trim().take(80),
    "createdByMemberId" to supply.createdByMemberId.trim().take(128),
    "createdByName" to supply.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun choreSupplyCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    supply: ChoreSupplyItem
  ): Map<String, Any> =
    choreSupplyMutableFields(supply, memberUids) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )

  fun choreSupplyCheckOffFields(
    stockLevel: StockLevel,
    quantity: Double,
    updatedByMemberName: String
  ): Map<String, Any> = mapOf(
    "stockLevel" to stockLevel.name,
    "quantity" to quantity.coerceIn(0.0, 10000.0),
    "updatedByMemberName" to updatedByMemberName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  private fun resolveVisibleToUids(
    isPrivate: Boolean,
    ownerUid: String,
    memberUids: List<String>
  ): List<String> {
    val cleanOwner = ownerUid.trim()
    return if (isPrivate) {
      listOf(cleanOwner)
    } else {
      memberUids
    }
  }

  fun wardrobeItemMutableFields(
    item: WardrobeItem,
    ownerUid: String,
    memberUids: List<String>
  ): Map<String, Any> {
    val encodedNotes = JsonHelper.encodeWardrobeItemRich(
      WardrobeItemRichPayload(
        notes = item.notes.trim().take(1000),
        photoUri = item.photoUri.trim().take(800),
        cutoutPhotoUri = item.cutoutPhotoUri.trim().take(800),
        cutoutThreshold = item.cutoutThreshold.coerceIn(10, 95),
        featherEdges = item.featherEdges
      )
    )
    val safeNotes = if (encodedNotes.length <= 8000) encodedNotes else item.notes.trim().take(1000)
    return mapOf(
      "memberUids" to memberUids,
      "visibleToUids" to resolveVisibleToUids(item.isPrivate, ownerUid, memberUids),
      "name" to item.name.trim().take(120).ifBlank { "Garment" },
      "category" to item.category.name,
      "season" to item.season.name,
      "color" to item.color.trim().take(40),
      "size" to item.size.trim().take(30),
      "brand" to item.brand.trim().take(80),
      "fabricCareNotes" to item.fabricCareNotes.trim().take(240),
      "ownerMemberId" to item.ownerMemberId.trim().take(128),
      "ownerMemberName" to item.ownerMemberName.trim().take(80),
      "ownerUid" to ownerUid.trim().take(128),
      "wearCountSinceWash" to item.wearCountSinceWash.coerceIn(0, 10000).toLong(),
      "totalWearCount" to item.totalWearCount.coerceIn(0, 100000).toLong(),
      "maxWearsBeforeWash" to item.maxWearsBeforeWash.coerceIn(1, 500).toLong(),
      "status" to item.status.name,
      "privateItem" to item.isPrivate,
      "favorite" to item.isFavorite,
      "notes" to safeNotes,
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun wardrobeItemCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    item: WardrobeItem
  ): Map<String, Any> =
    wardrobeItemMutableFields(item, uid, memberUids) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )

  fun outfitPlanMutableFields(
    outfit: OutfitPlan,
    ownerUid: String,
    memberUids: List<String>
  ): Map<String, Any> {
    val encodedNotes = JsonHelper.encodeOutfitPlanRich(
      OutfitPlanRichPayload(
        notes = outfit.notes.trim().take(1000),
        season = outfit.season.name,
        canvasMode = outfit.canvasMode.name,
        canvasPlacements = outfit.canvasPlacements.take(30),
        colorHarmonyNote = outfit.colorHarmonyNote.trim().take(240),
        aiStylistRationale = outfit.aiStylistRationale.trim().take(800)
      )
    )
    val safeNotes = if (encodedNotes.length <= 8000) encodedNotes else outfit.notes.trim().take(1000)
    return mapOf(
      "memberUids" to memberUids,
      "visibleToUids" to resolveVisibleToUids(outfit.isPrivate, ownerUid, memberUids),
      "dateString" to outfit.dateString.trim().take(20).ifBlank { "2026-01-01" },
      "memberId" to outfit.memberId.trim().take(128),
      "memberName" to outfit.memberName.trim().take(80),
      "ownerUid" to ownerUid.trim().take(128),
      "title" to outfit.title.trim().take(140).ifBlank { "Planned Outfit" },
      "occasion" to outfit.occasion.trim().take(60),
      "weatherTag" to outfit.weatherTag.trim().take(40),
      "itemIds" to outfit.itemIds.take(30).map { it.take(128) },
      "wornCompleted" to outfit.isWornCompleted,
      "privateItem" to outfit.isPrivate,
      "notes" to safeNotes,
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun outfitPlanCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    outfit: OutfitPlan
  ): Map<String, Any> =
    outfitPlanMutableFields(outfit, uid, memberUids) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )

  fun wardrobeCapsuleMutableFields(
    capsule: WardrobeCapsule,
    ownerUid: String,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "visibleToUids" to resolveVisibleToUids(capsule.isPrivate, ownerUid, memberUids),
    "title" to capsule.title.trim().take(140).ifBlank { "Wardrobe Capsule" },
    "capsuleType" to capsule.capsuleType.name,
    "memberId" to capsule.memberId.trim().take(128),
    "memberName" to capsule.memberName.trim().take(80),
    "ownerUid" to ownerUid.trim().take(128),
    "startDate" to capsule.startDate.trim().take(20),
    "endDate" to capsule.endDate.trim().take(20),
    "itemIds" to capsule.itemIds.take(60).map { it.take(128) },
    "packedItemIds" to capsule.packedItemIds.take(60).map { it.take(128) },
    "extraChecklist" to capsule.extraChecklist.take(40).map { it.take(140) },
    "completedChecklist" to capsule.completedChecklist.take(40).map { it.take(140) },
    "privateItem" to capsule.isPrivate,
    "notes" to capsule.notes.trim().take(1000),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun wardrobeCapsuleCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    capsule: WardrobeCapsule
  ): Map<String, Any> =
    wardrobeCapsuleMutableFields(capsule, uid, memberUids) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )

  fun bodyCareRoutineMutableFields(
    routine: BodyCareRoutine,
    ownerUid: String,
    memberUids: List<String>
  ): Map<String, Any> {
    val encodedNotes = JsonHelper.encodeBodyCareRoutineRich(
      BodyCareRoutineRichPayload(
        notes = routine.notes.trim().take(1000),
        steps = routine.steps.take(30).map { it.take(180) },
        stepItems = routine.resolvedStepItems.take(30),
        attachments = routine.attachments.take(12),
        referencePhotoUri = routine.referencePhotoUri.trim().take(800),
        estimatedDurationMinutes = routine.estimatedDurationMinutes.coerceIn(1, 240),
        skinCyclingTag = routine.skinCyclingTag.trim().take(80)
      )
    )
    val safeNotes = if (encodedNotes.length <= 8000) encodedNotes else routine.notes.trim().take(1000)
    return mapOf(
      "memberUids" to memberUids,
      "visibleToUids" to resolveVisibleToUids(routine.isPrivate, ownerUid, memberUids),
      "title" to routine.title.trim().take(140).ifBlank { "Care Routine" },
      "period" to routine.period.name,
      "category" to routine.category.name,
      "memberId" to routine.memberId.trim().take(128),
      "memberName" to routine.memberName.trim().take(80),
      "ownerUid" to ownerUid.trim().take(128),
      "daysOfWeek" to routine.daysOfWeek.take(7).map { it.trim().take(10) },
      "steps" to routine.steps.take(30).map { it.take(180) },
      "reminderTime" to routine.reminderTime.trim().take(20).ifBlank { "07:30" },
      "reminderEnabled" to routine.reminderEnabled,
      "streakDays" to routine.streakDays.coerceIn(0, 10000).toLong(),
      "lastCompletedDate" to routine.lastCompletedDate.trim().take(20),
      "privateItem" to routine.isPrivate,
      "notes" to safeNotes,
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun bodyCareRoutineCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    routine: BodyCareRoutine
  ): Map<String, Any> =
    bodyCareRoutineMutableFields(routine, uid, memberUids) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )

  fun bodyCareProductMutableFields(
    product: BodyCareProduct,
    ownerUid: String,
    memberUids: List<String>
  ): Map<String, Any> {
    val encodedNotes = JsonHelper.encodeBodyCareProductRich(
      BodyCareProductRichPayload(
        notes = product.notes.trim().take(1000),
        referencePhotoUri = product.referencePhotoUri.trim().take(800),
        activeIngredients = product.activeIngredients.trim().take(400),
        conflictWarning = product.conflictWarning.trim().take(400),
        attachments = product.attachments.take(12)
      )
    )
    val safeNotes = if (encodedNotes.length <= 8000) encodedNotes else product.notes.trim().take(1000)
    return mapOf(
      "memberUids" to memberUids,
      "visibleToUids" to resolveVisibleToUids(product.isPrivate, ownerUid, memberUids),
      "name" to product.name.trim().take(140).ifBlank { "Care Product" },
      "brand" to product.brand.trim().take(80),
      "category" to product.category.name,
      "stockLevel" to product.stockLevel.name,
      "ownerMemberId" to product.ownerMemberId.trim().take(128),
      "ownerMemberName" to product.ownerMemberName.trim().take(80),
      "ownerUid" to ownerUid.trim().take(128),
      "openedDate" to product.openedDate.trim().take(20),
      "paoMonths" to product.paoMonths.coerceIn(0, 120).toLong(),
      "expiryDate" to product.expiryDate.trim().take(20),
      "routinePeriodTag" to product.routinePeriodTag.trim().take(40),
      "estimatedCostCents" to product.estimatedCostCents.coerceAtLeast(0).toLong(),
      "privateItem" to product.isPrivate,
      "notes" to safeNotes,
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun bodyCareProductCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    product: BodyCareProduct
  ): Map<String, Any> =
    bodyCareProductMutableFields(product, uid, memberUids) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )

  fun bodyCareLogCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    log: BodyCareLog
  ): Map<String, Any> {
    val cleanTitle = log.routineTitle.trim().take(140).ifBlank { "Body Care Routine" }
    val encodedTitle = JsonHelper.encodeBodyCareLogRich(
      BodyCareLogRichPayload(
        routineTitle = cleanTitle,
        beforePhotoUri = log.beforePhotoUri.trim().take(800),
        afterPhotoUri = log.afterPhotoUri.trim().take(800),
        skinFeel = log.skinFeel.name,
        diaryNotes = log.diaryNotes.trim().take(1000),
        completedStepsCount = log.completedStepsCount.coerceIn(0, 50),
        totalStepsCount = log.totalStepsCount.coerceIn(0, 50)
      )
    )
    val safeTitle = if (encodedTitle.length <= 4000) encodedTitle else cleanTitle
    return mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "memberUids" to memberUids,
      "visibleToUids" to resolveVisibleToUids(log.isPrivate, uid, memberUids),
      "routineId" to log.routineId.trim().take(128).ifBlank { "routine" },
      "routineTitle" to safeTitle,
      "period" to log.period.name,
      "memberId" to log.memberId.trim().take(128),
      "memberName" to log.memberName.trim().take(80),
      "ownerUid" to uid.trim().take(128),
      "dateString" to log.dateString.trim().take(20).ifBlank { "2026-01-01" },
      "timestampMillis" to log.timestampMillis.coerceAtLeast(0L),
      "privateItem" to log.isPrivate,
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun wishlistItemMutableFields(
    item: WishlistItem,
    ownerUid: String,
    memberUids: List<String>
  ): Map<String, Any> {
    val cleanPillars = item.goalPillars
      .map { it.name }
      .distinct()
      .take(4)
      .ifEmpty { listOf(WishlistGoalPillar.ORGANIZATION.name) }
    val safeOwnerUid = ownerUid.trim().take(128).ifBlank { memberUids.firstOrNull().orEmpty() }
    return mapOf(
      "memberUids" to memberUids,
      "visibleToUids" to resolveVisibleToUids(item.isPrivate, safeOwnerUid, memberUids),
      "space" to item.space.name,
      "title" to item.title.trim().take(140).ifBlank { "Wishlist Item" },
      "categoryTag" to item.categoryTag.trim().take(60).ifBlank { "General" },
      "goalPillars" to cleanPillars,
      "priority" to item.priority.name,
      "estimatedCostCents" to item.estimatedCostCents.coerceIn(0, 10_000_000).toLong(),
      "rationale" to item.rationale.trim().take(600),
      "notes" to item.notes.trim().take(600),
      "aiSuggested" to item.aiSuggested,
      "purchased" to item.purchased,
      "purchasedAtMillis" to item.purchasedAtMillis.coerceAtLeast(0L),
      "privateItem" to item.isPrivate,
      "ownerMemberId" to item.ownerMemberId.trim().take(128),
      "ownerMemberName" to item.ownerMemberName.trim().take(80),
      "ownerUid" to safeOwnerUid,
      "createdByMemberId" to item.effectiveCreatedByMemberId.trim().take(128),
      "createdByName" to item.effectiveCreatedByName.trim().take(80),
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun wishlistItemCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    item: WishlistItem
  ): Map<String, Any> =
    wishlistItemMutableFields(item, uid, memberUids) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )

  fun wardrobeItemCheckOffFields(
    wearCountSinceWash: Int,
    totalWearCount: Int,
    status: GarmentStatus
  ): Map<String, Any> = mapOf(
    "wearCountSinceWash" to wearCountSinceWash.coerceIn(0, 10000).toLong(),
    "totalWearCount" to totalWearCount.coerceIn(0, 100000).toLong(),
    "status" to status.name,
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun outfitPlanCheckOffFields(wornCompleted: Boolean): Map<String, Any> = mapOf(
    "wornCompleted" to wornCompleted,
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun wardrobeCapsuleCheckOffFields(
    packedItemIds: List<String>,
    completedChecklist: List<String>
  ): Map<String, Any> = mapOf(
    "packedItemIds" to packedItemIds.take(60).map { it.take(128) },
    "completedChecklist" to completedChecklist.take(40).map { it.take(140) },
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun bodyCareRoutineCheckOffFields(routine: BodyCareRoutine): Map<String, Any> {
    val encodedNotes = JsonHelper.encodeBodyCareRoutineRich(
      BodyCareRoutineRichPayload(
        notes = routine.notes.trim().take(1000),
        steps = routine.steps.take(30).map { it.take(180) },
        stepItems = routine.resolvedStepItems.take(30),
        attachments = routine.attachments.take(12),
        referencePhotoUri = routine.referencePhotoUri.trim().take(800),
        estimatedDurationMinutes = routine.estimatedDurationMinutes.coerceIn(1, 240),
        skinCyclingTag = routine.skinCyclingTag.trim().take(80)
      )
    )
    val safeNotes = if (encodedNotes.length <= 8000) encodedNotes else routine.notes.trim().take(1000)
    return mapOf(
      "streakDays" to routine.streakDays.coerceIn(0, 10000).toLong(),
      "lastCompletedDate" to routine.lastCompletedDate.trim().take(20),
      "notes" to safeNotes,
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun bodyCareProductCheckOffFields(stockLevel: StockLevel): Map<String, Any> = mapOf(
    "stockLevel" to stockLevel.name,
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun wishlistPurchasedCheckOffFields(purchased: Boolean, purchasedAtMillis: Long): Map<String, Any> = mapOf(
    "purchased" to purchased,
    "purchasedAtMillis" to purchasedAtMillis.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun maintenanceTaskMutableFields(
    task: MaintenanceTask,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "title" to task.title.trim().take(140).ifBlank { "Maintenance Task" },
    "systemCategory" to task.systemCategory.name,
    "scheduleType" to task.scheduleType.name,
    "dueDateString" to task.dueDateString.trim().take(20),
    "status" to task.status.name,
    "assignedMemberId" to task.assignedMemberId.trim().take(128),
    "assignedMemberName" to task.assignedMemberName.trim().take(80),
    "estimatedCostCents" to task.estimatedCostCents.coerceIn(0, 10_000_000).toLong(),
    "notes" to task.notes.trim().take(800),
    "checklistPinned" to task.checklistPinned,
    "completedAtMillis" to task.completedAtMillis.coerceAtLeast(0L),
    "createdByMemberId" to task.createdByMemberId.trim().take(128),
    "createdByName" to task.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  private fun normalizeMaintenanceVisitType(raw: String): String {
    val trimmed = raw.trim()
    return when {
      trimmed.equals("ROUTINE_CHECK", ignoreCase = true) ||
        trimmed.equals("Routine Check", ignoreCase = true) ||
        trimmed.contains("routine", ignoreCase = true) -> "Routine Check"
      else -> "Repair"
    }
  }

  fun maintenanceServiceLogMutableFields(
    log: MaintenanceServiceLog,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "taskId" to log.taskId.trim().take(128),
    "systemCategory" to log.systemCategory.name,
    "title" to log.title.trim().take(140).ifBlank { "Service Record" },
    "serviceDateString" to log.serviceDateString.trim().take(20),
    "itemCount" to log.itemCount.coerceIn(1, 500).toLong(),
    "costCents" to log.costCents.coerceIn(0, 100_000_000).toLong(),
    "providerOrNotes" to log.providerOrNotes.trim().take(800),
    "healthStatus" to log.healthStatus.name,
    "performedByMemberName" to log.performedByMemberName.trim().take(80),
    "isExternalWorkerVisit" to log.isExternalWorkerVisit,
    "workerName" to log.workerName.trim().take(80),
    "companyName" to log.companyName.trim().take(100),
    "visitType" to normalizeMaintenanceVisitType(log.visitType),
    "problemReported" to log.problemReported.trim().take(400),
    "isProblemSolved" to log.isProblemSolved,
    "promisedCallbackDateString" to log.promisedCallbackDateString.trim().take(20),
    "createdByMemberId" to log.createdByMemberId.trim().take(128),
    "createdByName" to log.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun householdNoteMutableFields(
    note: HouseholdNote,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "title" to note.title.trim().take(140).ifBlank { "Household Note" },
    "body" to note.body.trim().take(600),
    "dueLabel" to note.dueLabel.trim().take(60),
    "pinned" to note.pinned,
    "completed" to note.completed,
    "authorMemberName" to note.authorMemberName.trim().take(80),
    "timestampMillis" to note.timestampMillis.coerceAtLeast(0L),
    "createdByMemberId" to note.createdByMemberId.trim().take(128),
    "createdByName" to note.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun calendarEventMutableFields(
    event: FamilyCalendarEvent,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "title" to event.title.trim().take(140).ifBlank { "Family Event" },
    "dateString" to event.dateString.trim().take(20),
    "startTime" to event.startTime.trim().take(12).ifBlank { "09:00" },
    "endTime" to event.endTime.trim().take(12).ifBlank { "10:00" },
    "allDay" to event.allDay,
    "eventCategory" to event.eventCategory.name,
    "memberIds" to event.memberIds.take(15).map { it.take(128) },
    "memberNames" to event.memberNames.take(15).map { it.take(80) },
    "locationOrNote" to event.locationOrNote.trim().take(400),
    "weatherTag" to event.weatherTag.trim().take(40),
    "colorKey" to event.colorKey.trim().take(30).ifBlank { "indigo" },
    "createdByMemberId" to event.createdByMemberId.trim().take(128),
    "createdByName" to event.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun permissionsMutableFields(
    policy: HouseholdPermissionsPolicy,
    adminUids: List<String>,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "adminUids" to adminUids.filter { it.isNotBlank() }.distinct().take(10),
    "policyJson" to GovernancePolicySerializer.toBoundedCloudJson(policy, 62000),
    "memberPolicies" to policy.toCloudMemberPoliciesMap(),
    "lastResetEpochMillis" to policy.lastResetEpochMillis.coerceAtLeast(0L),
    "lastResetSpaces" to policy.lastResetSpaces.take(10).map { it.take(30) },
    "lastResetByName" to policy.lastResetByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun permissionsCreatePayload(
    uid: String,
    householdId: String,
    policy: HouseholdPermissionsPolicy,
    adminUids: List<String>,
    memberUids: List<String>
  ): Map<String, Any> =
    permissionsMutableFields(policy, adminUids, memberUids) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )
}
