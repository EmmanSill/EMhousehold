package com.example.familyos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "recipes",
  indices = [
    Index(value = ["category"]),
    Index(value = ["isFavorite"]),
    Index(value = ["isArchived"])
  ]
)
data class RecipeEntity(
  @PrimaryKey val id: String,
  val title: String,
  val description: String,
  val category: String,
  val prepTimeMinutes: Int,
  val cookTimeMinutes: Int,
  val servings: Int,
  val difficulty: String,
  val estimatedCostCents: Int,
  val instructionsJson: String,
  val ingredientsJson: String,
  val calories: Int,
  val proteinGrams: Int,
  val carbsGrams: Int,
  val fatGrams: Int,
  val fiberGrams: Int,
  val sodiumMg: Int,
  val tagsJson: String,
  val isFavorite: Boolean,
  val isArchived: Boolean,
  val notes: String,
  val cardStyleJson: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = "",
  val photoUri: String = "",
  val photoFileName: String = "",
  val photoSource: String = "",
  val syncedPhotoData: String = ""
)

@Entity(
  tableName = "planned_meals",
  indices = [
    Index(value = ["dateString"]),
    Index(value = ["recipeId"]),
    Index(value = ["assignedMemberId"]),
    Index(value = ["dateString", "mealType"])
  ]
)
data class PlannedMealEntity(
  @PrimaryKey val id: String,
  val dateString: String,
  val mealType: String,
  val recipeId: String?,
  val customTitle: String,
  val servings: Int,
  val assignedMemberId: String?,
  val prepStatus: String,
  val servingTime: String,
  val notes: String,
  val reminderLeadMinutes: Int = 30,
  val reminderEnabled: Boolean = true,
  val syncedToGoogleCalendar: Boolean = false,
  val cardStyleOverride: String = "",
  val cookedByMemberName: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(tableName = "family_members")
data class FamilyMemberEntity(
  @PrimaryKey val id: String,
  val name: String,
  val role: String,
  val avatarColorHex: String,
  val portionMultiplier: Double,
  val allergiesJson: String,
  val dietaryRestrictionsJson: String,
  val dislikesJson: String,
  val favoriteFoodsJson: String,
  val linkedUid: String = "",
  val avatarPhotoUri: String = ""
)

@Entity(tableName = "inventory_items")
data class InventoryItemEntity(
  @PrimaryKey val id: String,
  val name: String,
  val category: String,
  val location: String,
  val quantity: Double,
  val unit: String,
  val minStockLevel: Double,
  val purchaseDate: String,
  val expirationDate: String,
  val priceCents: Int,
  val barcode: String,
  val isLeftover: Boolean,
  val subLocation: String = "",
  val itemPhotoUri: String = "",
  val locationPhotoUri: String = "",
  val notes: String = "",
  val updatedByMemberName: String = "Household Member",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(tableName = "inventory_movements")
data class InventoryMovementEntity(
  @PrimaryKey val id: String,
  val itemId: String,
  val itemName: String,
  val changeAmount: Double,
  val unit: String,
  val reason: String,
  val timestampMillis: Long,
  val performedByMemberName: String = "Household Member"
)

@Entity(tableName = "grocery_items")
data class GroceryItemEntity(
  @PrimaryKey val id: String,
  val name: String,
  val category: String,
  val quantity: Double,
  val unit: String,
  val estimatedCostCents: Int,
  val actualCostCents: Int,
  val isPurchased: Boolean,
  val isManual: Boolean,
  val sourceMealId: String?,
  val assignedMemberId: String?,
  val assignedMemberName: String = "",
  val addedByMemberName: String = "Household Member",
  val purchasedByMemberName: String = "",
  val restockReason: String = "MANUAL",
  val currentStockSnapshot: Double = 0.0,
  val minStockSnapshot: Double = 1.0,
  val storageLocationName: String = "",
  val itemPhotoUri: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(tableName = "food_waste_records")
data class FoodWasteEntity(
  @PrimaryKey val id: String,
  val itemName: String,
  val quantity: Double,
  val unit: String,
  val reason: String,
  val estimatedLossCents: Int,
  val timestampMillis: Long,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(
  tableName = "sync_queue",
  indices = [
    Index(value = ["entity_type", "entity_id"])
  ]
)
data class SyncQueueEntity(
  @PrimaryKey
  @androidx.room.ColumnInfo(name = "idempotency_key")
  val idempotencyKey: String,
  @androidx.room.ColumnInfo(name = "entity_type")
  val entityType: String,
  @androidx.room.ColumnInfo(name = "entity_id")
  val entityId: String,
  @androidx.room.ColumnInfo(name = "operation_type")
  val operationType: String,
  @androidx.room.ColumnInfo(name = "payload_json")
  val payloadJson: String,
  @androidx.room.ColumnInfo(name = "retry_state")
  val retryState: String = "PENDING",
  @androidx.room.ColumnInfo(name = "attempt_count")
  val attemptCount: Int = 0,
  @androidx.room.ColumnInfo(name = "last_error")
  val lastError: String? = null,
  @androidx.room.ColumnInfo(name = "created_at_millis")
  val createdAtMillis: Long = System.currentTimeMillis(),
  @androidx.room.ColumnInfo(name = "updated_at_millis")
  val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "household_chores",
  indices = [
    Index(value = ["dueDateString"]),
    Index(value = ["status"]),
    Index(value = ["linkedMealId"]),
    Index(value = ["isDeleted"])
  ]
)
data class HouseholdChoreEntity(
  @PrimaryKey val id: String,
  val title: String,
  val description: String = "",
  val zone: String = "KITCHEN",
  val recurrence: String = "DAILY",
  val assignmentMode: String = "SMART_ROTATION",
  val assignedMemberId: String? = null,
  val assignedMemberName: String = "",
  val assignedMemberIdsJson: String = "[]",
  val assignedMemberNamesJson: String = "[]",
  val rotationMemberIdsJson: String = "[]",
  val rotationIndex: Int = 0,
  val points: Int = 15,
  val dueDateString: String,
  val dueTime: String = "19:30",
  val reminderEnabled: Boolean = true,
  val requiresApproval: Boolean = false,
  val status: String = "PENDING",
  val linkedMealId: String? = null,
  val linkedMealTitle: String = "",
  val completedByMemberId: String = "",
  val completedByMemberName: String = "",
  val completedAtMillis: Long = 0L,
  val approvalNote: String = "",
  val streakBonusEligible: Boolean = true,
  val timeBlock: String = "EVENING",
  val estimatedDurationMinutes: Int = 15,
  val checklistJson: String = "[]",
  val attachmentsJson: String = "[]",
  val requiredSupplyIdsJson: String = "[]",
  val referencePhotoUri: String = "",
  val beforePhotoUri: String = "",
  val afterPhotoUri: String = "",
  val requirePhotoProof: Boolean = false,
  val scheduledDaysOfWeekJson: String = "[]",
  val isDeleted: Boolean = false,
  val deletedAtMillis: Long = 0L,
  val deletedByMemberName: String = "",
  val lastAwardedLogIdsJson: String = "[]",
  val lastCompletionDueDate: String = "",
  val lastCompletionAssignedMemberId: String = "",
  val lastCompletionAssignedMemberName: String = "",
  val lastCompletionRotationIndex: Int = 0,
  val lastCompletionChecklistJson: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(
  tableName = "chore_supplies",
  indices = [
    Index(value = ["category"]),
    Index(value = ["stockLevel"])
  ]
)
data class ChoreSupplyEntity(
  @PrimaryKey val id: String,
  val name: String,
  val category: String = "SURFACE_CLEANERS",
  val storageLocation: String = "Under Kitchen Sink",
  val stockLevel: String = "FULL",
  val quantity: Double = 1.0,
  val unit: String = "bottles",
  val minQuantity: Double = 1.0,
  val estimatedCostCents: Int = 499,
  val photoUri: String = "",
  val notes: String = "",
  val updatedByMemberName: String = "Family",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(tableName = "chore_rewards")
data class ChoreRewardEntity(
  @PrimaryKey val id: String,
  val title: String,
  val description: String = "",
  val pointCost: Int = 100,
  val iconKey: String = "star",
  val isAvailable: Boolean = true,
  val createdByName: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = ""
)

@Entity(
  tableName = "chore_activity_logs",
  indices = [
    Index(value = ["choreId"]),
    Index(value = ["memberId"]),
    Index(value = ["timestampMillis"])
  ]
)
data class ChoreActivityLogEntity(
  @PrimaryKey val id: String,
  val choreId: String = "",
  val rewardId: String = "",
  val memberId: String,
  val memberName: String,
  val entryType: String,
  val title: String,
  val pointsDelta: Int,
  val dateString: String,
  val timestampMillis: Long,
  val approvedByName: String = ""
)

@Entity(
  tableName = "notification_records",
  indices = [
    Index(value = ["createdAtMillis"]),
    Index(value = ["spaceKey"]),
    Index(value = ["isRead"])
  ]
)
data class NotificationRecordEntity(
  @PrimaryKey val id: String,
  val androidNotificationId: Int,
  val channelId: String,
  val spaceKey: String,
  val title: String,
  val body: String,
  val deepLinkUri: String,
  val entityType: String = "ACTIVITY",
  val entityId: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
  val isRead: Boolean = false,
  val actionStatus: String = "DELIVERED",
  val snoozedUntilMillis: Long = 0L,
  val isUrgent: Boolean = false
)

@Entity(
  tableName = "wishlist_items",
  indices = [
    Index(value = ["space"]),
    Index(value = ["purchased"]),
    Index(value = ["updatedAtMillis"]),
    Index(value = ["space", "isPrivate"])
  ]
)
data class WishlistItemEntity(
  @PrimaryKey val id: String,
  val space: String,
  val title: String,
  val categoryTag: String = "General",
  val goalPillarsCsv: String = "ORGANIZATION",
  val priority: String = "HIGH_IMPACT",
  val estimatedCostCents: Int = 0,
  val rationale: String = "",
  val notes: String = "",
  val aiSuggested: Boolean = false,
  val purchased: Boolean = false,
  val purchasedAtMillis: Long = 0L,
  val isPrivate: Boolean = false,
  val ownerMemberId: String = "",
  val ownerMemberName: String = "",
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis()
)





