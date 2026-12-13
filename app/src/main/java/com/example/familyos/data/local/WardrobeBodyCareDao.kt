package com.example.familyos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WardrobeBodyCareDao {
  // Wardrobe Items
  @Query("SELECT * FROM wardrobe_items ORDER BY isFavorite DESC, name ASC")
  fun getAllWardrobeItems(): Flow<List<WardrobeItemEntity>>

  @Query("SELECT * FROM wardrobe_items ORDER BY name ASC")
  suspend fun getAllWardrobeItemsOnce(): List<WardrobeItemEntity>

  @Query("SELECT * FROM wardrobe_items WHERE id = :id LIMIT 1")
  suspend fun getWardrobeItemById(id: String): WardrobeItemEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWardrobeItem(item: WardrobeItemEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWardrobeItems(items: List<WardrobeItemEntity>)

  @Query("DELETE FROM wardrobe_items WHERE id = :id")
  suspend fun deleteWardrobeItem(id: String)

  @Query("DELETE FROM wardrobe_items")
  suspend fun deleteAllWardrobeItems()

  // Outfit Plans
  @Query("SELECT * FROM wardrobe_outfits ORDER BY dateString ASC, title ASC")
  fun getAllOutfitPlans(): Flow<List<OutfitPlanEntity>>

  @Query("SELECT * FROM wardrobe_outfits ORDER BY dateString ASC")
  suspend fun getAllOutfitPlansOnce(): List<OutfitPlanEntity>

  @Query("SELECT * FROM wardrobe_outfits WHERE id = :id LIMIT 1")
  suspend fun getOutfitPlanById(id: String): OutfitPlanEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertOutfitPlan(plan: OutfitPlanEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertOutfitPlans(plans: List<OutfitPlanEntity>)

  @Query("DELETE FROM wardrobe_outfits WHERE id = :id")
  suspend fun deleteOutfitPlan(id: String)

  @Query("DELETE FROM wardrobe_outfits")
  suspend fun deleteAllOutfitPlans()

  // Capsules & Packing Lists
  @Query("SELECT * FROM wardrobe_capsules ORDER BY startDate ASC, title ASC")
  fun getAllWardrobeCapsules(): Flow<List<WardrobeCapsuleEntity>>

  @Query("SELECT * FROM wardrobe_capsules ORDER BY title ASC")
  suspend fun getAllWardrobeCapsulesOnce(): List<WardrobeCapsuleEntity>

  @Query("SELECT * FROM wardrobe_capsules WHERE id = :id LIMIT 1")
  suspend fun getWardrobeCapsuleById(id: String): WardrobeCapsuleEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWardrobeCapsule(capsule: WardrobeCapsuleEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWardrobeCapsules(capsules: List<WardrobeCapsuleEntity>)

  @Query("DELETE FROM wardrobe_capsules WHERE id = :id")
  suspend fun deleteWardrobeCapsule(id: String)

  @Query("DELETE FROM wardrobe_capsules")
  suspend fun deleteAllWardrobeCapsules()

  // Body Care Routines
  @Query("SELECT * FROM body_care_routines ORDER BY period ASC, reminderTime ASC, title ASC")
  fun getAllBodyCareRoutines(): Flow<List<BodyCareRoutineEntity>>

  @Query("SELECT * FROM body_care_routines ORDER BY title ASC")
  suspend fun getAllBodyCareRoutinesOnce(): List<BodyCareRoutineEntity>

  @Query("SELECT * FROM body_care_routines WHERE id = :id LIMIT 1")
  suspend fun getBodyCareRoutineById(id: String): BodyCareRoutineEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBodyCareRoutine(routine: BodyCareRoutineEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBodyCareRoutines(routines: List<BodyCareRoutineEntity>)

  @Query("DELETE FROM body_care_routines WHERE id = :id")
  suspend fun deleteBodyCareRoutine(id: String)

  @Query("DELETE FROM body_care_routines")
  suspend fun deleteAllBodyCareRoutines()

  // Body Care Products
  @Query("SELECT * FROM body_care_products ORDER BY name ASC")
  fun getAllBodyCareProducts(): Flow<List<BodyCareProductEntity>>

  @Query("SELECT * FROM body_care_products ORDER BY name ASC")
  suspend fun getAllBodyCareProductsOnce(): List<BodyCareProductEntity>

  @Query("SELECT * FROM body_care_products WHERE id = :id LIMIT 1")
  suspend fun getBodyCareProductById(id: String): BodyCareProductEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBodyCareProduct(product: BodyCareProductEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBodyCareProducts(products: List<BodyCareProductEntity>)

  @Query("DELETE FROM body_care_products WHERE id = :id")
  suspend fun deleteBodyCareProduct(id: String)

  @Query("DELETE FROM body_care_products")
  suspend fun deleteAllBodyCareProducts()

  // Body Care Logs
  @Query("SELECT * FROM body_care_logs ORDER BY timestampMillis DESC LIMIT 200")
  fun getAllBodyCareLogs(): Flow<List<BodyCareLogEntity>>

  @Query("SELECT * FROM body_care_logs ORDER BY timestampMillis DESC LIMIT 200")
  suspend fun getAllBodyCareLogsOnce(): List<BodyCareLogEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBodyCareLog(log: BodyCareLogEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBodyCareLogs(logs: List<BodyCareLogEntity>)

  @Query("DELETE FROM body_care_logs WHERE id = :id")
  suspend fun deleteBodyCareLog(id: String)

  @Query("DELETE FROM body_care_logs")
  suspend fun deleteAllBodyCareLogs()
}
