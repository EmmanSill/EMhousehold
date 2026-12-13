package com.example.familyos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChecklistDao {
  @Query("SELECT * FROM checklists ORDER BY pinned DESC, updatedAtMillis DESC")
  fun observeAllChecklists(): Flow<List<HouseholdChecklistEntity>>

  @Query("SELECT * FROM checklists ORDER BY pinned DESC, updatedAtMillis DESC")
  suspend fun getAllChecklistsOnce(): List<HouseholdChecklistEntity>

  @Query("SELECT * FROM checklists WHERE id = :id LIMIT 1")
  suspend fun getChecklistById(id: String): HouseholdChecklistEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertChecklist(entity: HouseholdChecklistEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertChecklists(entities: List<HouseholdChecklistEntity>)

  @Query("DELETE FROM checklists WHERE id = :id")
  suspend fun deleteChecklistById(id: String)

  @Query("DELETE FROM checklists")
  suspend fun clearAllChecklists()

  @Query("SELECT * FROM checklist_runs ORDER BY timestampMillis DESC LIMIT 300")
  fun observeAllRuns(): Flow<List<ChecklistRunLogEntity>>

  @Query("SELECT * FROM checklist_runs ORDER BY timestampMillis DESC")
  suspend fun getAllRunsOnce(): List<ChecklistRunLogEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRun(entity: ChecklistRunLogEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRuns(entities: List<ChecklistRunLogEntity>)

  @Query("DELETE FROM checklist_runs WHERE id = :id")
  suspend fun deleteRunById(id: String)

  @Query("DELETE FROM checklist_runs WHERE checklistId = :checklistId")
  suspend fun deleteRunsForChecklist(checklistId: String)

  @Query("DELETE FROM checklist_runs")
  suspend fun clearAllRuns()
}
