package com.example.familyos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {
  @Query("SELECT * FROM recipes ORDER BY title ASC")
  suspend fun getAllRecipesRaw(): List<RecipeEntity>

  @Query("SELECT * FROM recipes WHERE isArchived = 0 ORDER BY title ASC")
  fun getAllRecipes(): Flow<List<RecipeEntity>>

  @Query("SELECT * FROM recipes WHERE isArchived = 0 AND category = :category ORDER BY title ASC")
  fun getRecipesByCategory(category: String): Flow<List<RecipeEntity>>

  @Query("SELECT * FROM recipes WHERE isArchived = 0 AND isFavorite = 1 ORDER BY title ASC")
  fun getFavoriteRecipes(): Flow<List<RecipeEntity>>

  @Query(
    """
    SELECT * FROM recipes
    WHERE isArchived = 0
      AND (title LIKE '%' || :query || '%'
        OR description LIKE '%' || :query || '%'
        OR ingredientsJson LIKE '%' || :query || '%'
        OR tagsJson LIKE '%' || :query || '%')
    ORDER BY title ASC
    """
  )
  fun searchRecipes(query: String): Flow<List<RecipeEntity>>

  @Query("SELECT * FROM recipes WHERE id = :id LIMIT 1")
  suspend fun getRecipeById(id: String): RecipeEntity?

  @Query("SELECT COUNT(*) FROM recipes WHERE isArchived = 0")
  suspend fun getRecipeCount(): Int

  @Query("SELECT COUNT(*) FROM recipes WHERE isArchived = 0")
  fun observeRecipeCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecipe(recipe: RecipeEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecipes(recipes: List<RecipeEntity>)

  @Update
  suspend fun updateRecipe(recipe: RecipeEntity)

  @Query("DELETE FROM recipes WHERE id = :id")
  suspend fun deleteRecipe(id: String)

  @Query("DELETE FROM recipes")
  suspend fun deleteAllRecipes()
}

@Dao
interface PlannedMealDao {
  @Query("SELECT * FROM planned_meals ORDER BY dateString ASC, mealType ASC")
  fun getAllPlannedMeals(): Flow<List<PlannedMealEntity>>

  @Query("SELECT * FROM planned_meals WHERE dateString = :dateString ORDER BY mealType ASC")
  fun getMealsForDate(dateString: String): Flow<List<PlannedMealEntity>>

  @Query(
    """
    SELECT * FROM planned_meals
    WHERE dateString BETWEEN :startDate AND :endDate
    ORDER BY dateString ASC, mealType ASC
    """
  )
  fun getMealsForDateRange(startDate: String, endDate: String): Flow<List<PlannedMealEntity>>

  @Query("SELECT * FROM planned_meals WHERE recipeId = :recipeId ORDER BY dateString ASC")
  fun getMealsByRecipeId(recipeId: String): Flow<List<PlannedMealEntity>>

  @Query("SELECT * FROM planned_meals WHERE id = :id LIMIT 1")
  suspend fun getMealById(id: String): PlannedMealEntity?

  @Query("SELECT COUNT(*) FROM planned_meals")
  suspend fun getPlannedMealCount(): Int

  @Query("SELECT COUNT(*) FROM planned_meals")
  fun observePlannedMealCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMeal(meal: PlannedMealEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMeals(meals: List<PlannedMealEntity>)

  @Update
  suspend fun updateMeal(meal: PlannedMealEntity)

  @Query("DELETE FROM planned_meals WHERE id = :id")
  suspend fun deleteMeal(id: String)

  @Query("DELETE FROM planned_meals")
  suspend fun deleteAllMeals()
}

@Dao
interface InventoryDao {
  @Query("SELECT * FROM inventory_items ORDER BY expirationDate ASC, name ASC")
  fun getAllInventory(): Flow<List<InventoryItemEntity>>

  @Query("SELECT * FROM inventory_items WHERE id = :id")
  suspend fun getItemById(id: String): InventoryItemEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertItem(item: InventoryItemEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertItems(items: List<InventoryItemEntity>)

  @Update
  suspend fun updateItem(item: InventoryItemEntity)

  @Query("DELETE FROM inventory_items WHERE id = :id")
  suspend fun deleteItem(id: String)

  @Query("DELETE FROM inventory_items")
  suspend fun deleteAllInventory()

  @Query("SELECT * FROM inventory_movements ORDER BY timestampMillis DESC LIMIT 100")
  fun getAllMovements(): Flow<List<InventoryMovementEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMovement(movement: InventoryMovementEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMovements(movements: List<InventoryMovementEntity>)

  @Query("DELETE FROM inventory_movements")
  suspend fun clearAllMovements()
}

@Dao
interface GroceryDao {
  @Query("SELECT * FROM grocery_items ORDER BY isPurchased ASC, category ASC, name ASC")
  fun getAllGroceryItems(): Flow<List<GroceryItemEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertItem(item: GroceryItemEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertItems(items: List<GroceryItemEntity>)

  @Update
  suspend fun updateItem(item: GroceryItemEntity)

  @Query("DELETE FROM grocery_items WHERE id = :id")
  suspend fun deleteItem(id: String)

  @Query("DELETE FROM grocery_items WHERE isPurchased = 1")
  suspend fun deletePurchased()

  @Query("DELETE FROM grocery_items WHERE isManual = 0 AND isPurchased = 0")
  suspend fun clearUnpurchasedAutoItems()

  @Query("DELETE FROM grocery_items")
  suspend fun deleteAllGroceries()
}

@Dao
interface FamilyMemberDao {
  @Query("SELECT * FROM family_members ORDER BY name ASC")
  fun getAllMembers(): Flow<List<FamilyMemberEntity>>

  @Query("SELECT * FROM family_members WHERE id = :id LIMIT 1")
  suspend fun getMemberById(id: String): FamilyMemberEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMember(member: FamilyMemberEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMembers(members: List<FamilyMemberEntity>)

  @Update
  suspend fun updateMember(member: FamilyMemberEntity)

  @Query("UPDATE family_members SET avatarPhotoUri = :avatarPhotoUri WHERE id = :id")
  suspend fun updateMemberAvatar(id: String, avatarPhotoUri: String)

  @Query("DELETE FROM family_members WHERE id = :id")
  suspend fun deleteMember(id: String)

  @Query("DELETE FROM family_members")
  suspend fun deleteAllMembers()
}

@Dao
interface WasteDao {
  @Query("SELECT * FROM food_waste_records ORDER BY timestampMillis DESC")
  fun getAllWasteRecords(): Flow<List<FoodWasteEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecord(record: FoodWasteEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecords(records: List<FoodWasteEntity>)

  @Query("DELETE FROM food_waste_records")
  suspend fun deleteAllWasteRecords()
}

@Dao
interface SyncQueueDao {
  @Query("SELECT * FROM sync_queue WHERE retry_state = 'PENDING' OR attempt_count < 5 ORDER BY created_at_millis ASC")
  suspend fun getPendingSyncOperations(): List<SyncQueueEntity>

  @Query("SELECT * FROM sync_queue ORDER BY created_at_millis DESC")
  fun observeAllSyncOperations(): Flow<List<SyncQueueEntity>>

  @Query("SELECT COUNT(*) FROM sync_queue WHERE retry_state = 'PENDING' OR attempt_count < 5")
  fun observePendingSyncCount(): Flow<Int>

  @Query("SELECT * FROM sync_queue WHERE idempotency_key = :idempotencyKey LIMIT 1")
  suspend fun getByIdempotencyKey(idempotencyKey: String): SyncQueueEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSyncOperation(operation: SyncQueueEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSyncOperations(operations: List<SyncQueueEntity>)

  @Query("SELECT * FROM sync_queue ORDER BY created_at_millis ASC")
  suspend fun getAllSyncOperationsOnce(): List<SyncQueueEntity>

  @Query("SELECT * FROM sync_queue WHERE entity_type = :entityType ORDER BY created_at_millis ASC")
  suspend fun getOperationsForEntityType(entityType: String): List<SyncQueueEntity>

  @Query("DELETE FROM sync_queue WHERE idempotency_key = :idempotencyKey")
  suspend fun deleteByIdempotencyKey(idempotencyKey: String)

  @Query("DELETE FROM sync_queue WHERE entity_type = :entityType AND entity_id = :entityId")
  suspend fun deleteByEntity(entityType: String, entityId: String)

  @Query(
    """
    UPDATE sync_queue
    SET attempt_count = 0,
        retry_state = 'PENDING',
        last_error = NULL,
        updated_at_millis = :updatedAtMillis
    WHERE retry_state = 'FAILED' OR attempt_count >= 5
    """
  )
  suspend fun resetFailedOperationsToPending(
    updatedAtMillis: Long = System.currentTimeMillis()
  )

  @Query(
    """
    UPDATE sync_queue
    SET attempt_count = attempt_count + 1,
        retry_state = CASE WHEN attempt_count + 1 >= 5 THEN 'FAILED' ELSE 'RETRYING' END,
        last_error = :lastError,
        updated_at_millis = :updatedAtMillis
    WHERE idempotency_key = :idempotencyKey
    """
  )
  suspend fun incrementAttemptAndSetError(
    idempotencyKey: String,
    lastError: String,
    updatedAtMillis: Long = System.currentTimeMillis()
  )

  @Query("DELETE FROM sync_queue WHERE entity_type IN (:entityTypes)")
  suspend fun deleteByEntityTypes(entityTypes: List<String>)

  @Query("DELETE FROM sync_queue")
  suspend fun clearAllSyncOperations()
}

@Dao
interface ChoreDao {
  @Query("SELECT * FROM household_chores ORDER BY dueDateString ASC, dueTime ASC, title ASC")
  fun getAllChores(): Flow<List<HouseholdChoreEntity>>

  @Query("SELECT * FROM household_chores ORDER BY dueDateString ASC, dueTime ASC, title ASC")
  suspend fun getAllChoresOnce(): List<HouseholdChoreEntity>

  @Query("SELECT * FROM household_chores WHERE id = :id LIMIT 1")
  suspend fun getChoreById(id: String): HouseholdChoreEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertChore(chore: HouseholdChoreEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertChores(chores: List<HouseholdChoreEntity>)

  @Update
  suspend fun updateChore(chore: HouseholdChoreEntity)

  @Query("DELETE FROM household_chores WHERE id = :id")
  suspend fun deleteChore(id: String)

  @Query("DELETE FROM household_chores WHERE isDeleted = 1")
  suspend fun deleteAllTrashedChores()

  @Query("DELETE FROM household_chores")
  suspend fun deleteAllChores()

  @Query("SELECT * FROM chore_rewards ORDER BY pointCost ASC, title ASC")
  fun getAllRewards(): Flow<List<ChoreRewardEntity>>

  @Query("SELECT * FROM chore_rewards ORDER BY pointCost ASC, title ASC")
  suspend fun getAllRewardsOnce(): List<ChoreRewardEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertReward(reward: ChoreRewardEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRewards(rewards: List<ChoreRewardEntity>)

  @Query("DELETE FROM chore_rewards WHERE id = :id")
  suspend fun deleteReward(id: String)

  @Query("DELETE FROM chore_rewards")
  suspend fun deleteAllRewards()

  @Query("SELECT * FROM chore_activity_logs ORDER BY timestampMillis DESC LIMIT 200")
  fun getAllLogs(): Flow<List<ChoreActivityLogEntity>>

  @Query("SELECT * FROM chore_activity_logs ORDER BY timestampMillis DESC LIMIT 200")
  suspend fun getAllLogsOnce(): List<ChoreActivityLogEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLog(log: ChoreActivityLogEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLogs(logs: List<ChoreActivityLogEntity>)

  @Query("DELETE FROM chore_activity_logs WHERE id IN (:ids)")
  suspend fun deleteLogsByIds(ids: List<String>)

  @Query("DELETE FROM chore_activity_logs")
  suspend fun deleteAllLogs()

  @Query("SELECT * FROM chore_supplies ORDER BY category ASC, name ASC")
  fun getAllSupplies(): Flow<List<ChoreSupplyEntity>>

  @Query("SELECT * FROM chore_supplies ORDER BY category ASC, name ASC")
  suspend fun getAllSuppliesOnce(): List<ChoreSupplyEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSupply(supply: ChoreSupplyEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSupplies(supplies: List<ChoreSupplyEntity>)

  @Query("DELETE FROM chore_supplies WHERE id = :id")
  suspend fun deleteSupply(id: String)

  @Query("DELETE FROM chore_supplies")
  suspend fun deleteAllSupplies()
}

@Dao
interface NotificationRecordDao {
  @Query("SELECT * FROM notification_records ORDER BY createdAtMillis DESC LIMIT 150")
  fun observeAllRecords(): Flow<List<NotificationRecordEntity>>

  @Query("SELECT COUNT(*) FROM notification_records WHERE isRead = 0")
  fun observeUnreadCount(): Flow<Int>

  @Query("SELECT * FROM notification_records WHERE id = :id LIMIT 1")
  suspend fun getRecordById(id: String): NotificationRecordEntity?

  @Query("SELECT * FROM notification_records WHERE androidNotificationId = :androidNotificationId ORDER BY createdAtMillis DESC LIMIT 1")
  suspend fun getLatestByAndroidNotificationId(androidNotificationId: Int): NotificationRecordEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecord(record: NotificationRecordEntity)

  @Query("UPDATE notification_records SET isRead = 1 WHERE id = :id")
  suspend fun markRead(id: String)

  @Query("UPDATE notification_records SET isRead = 1 WHERE isRead = 0")
  suspend fun markAllRead()

  @Query(
    """
    UPDATE notification_records
    SET actionStatus = :status,
        snoozedUntilMillis = :snoozedUntilMillis,
        isRead = CASE WHEN :markRead = 1 THEN 1 ELSE isRead END
    WHERE id = :id
    """
  )
  suspend fun updateActionStatus(
    id: String,
    status: String,
    snoozedUntilMillis: Long = 0L,
    markRead: Int = 1
  )

  @Query("DELETE FROM notification_records WHERE id = :id")
  suspend fun deleteRecord(id: String)

  @Query("DELETE FROM notification_records WHERE isRead = 1")
  suspend fun deleteReadRecords()

  @Query("DELETE FROM notification_records")
  suspend fun clearAll()

  @Query(
    """
    DELETE FROM notification_records
    WHERE id NOT IN (
      SELECT id FROM notification_records ORDER BY createdAtMillis DESC LIMIT :keepCount
    )
    """
  )
  suspend fun trimToLatest(keepCount: Int = 150)
}

@Dao
interface WishlistDao {
  @Query("SELECT * FROM wishlist_items ORDER BY purchased ASC, updatedAtMillis DESC")
  fun observeAllWishlistItems(): Flow<List<WishlistItemEntity>>

  @Query("SELECT * FROM wishlist_items ORDER BY purchased ASC, updatedAtMillis DESC")
  suspend fun getAllWishlistItemsOnce(): List<WishlistItemEntity>

  @Query("SELECT * FROM wishlist_items WHERE id = :id LIMIT 1")
  suspend fun getWishlistItemById(id: String): WishlistItemEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWishlistItem(item: WishlistItemEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWishlistItems(items: List<WishlistItemEntity>)

  @Query("DELETE FROM wishlist_items WHERE id = :id")
  suspend fun deleteWishlistItem(id: String)

  @Query("DELETE FROM wishlist_items")
  suspend fun deleteAllWishlistItems()
}





