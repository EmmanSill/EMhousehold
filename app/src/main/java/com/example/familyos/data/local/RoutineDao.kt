package com.example.familyos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {
  @Query("SELECT * FROM household_routines ORDER BY pinned DESC, scheduledTime ASC, updatedAtMillis DESC")
  fun observeAllRoutines(): Flow<List<HouseholdRoutineEntity>>

  @Query("SELECT * FROM household_routines ORDER BY pinned DESC, scheduledTime ASC, updatedAtMillis DESC")
  suspend fun getAllRoutinesOnce(): List<HouseholdRoutineEntity>

  @Query("SELECT * FROM household_routines WHERE id = :id LIMIT 1")
  suspend fun getRoutineById(id: String): HouseholdRoutineEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRoutine(entity: HouseholdRoutineEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRoutines(entities: List<HouseholdRoutineEntity>)

  @Query("DELETE FROM household_routines WHERE id = :id")
  suspend fun deleteRoutineById(id: String)

  @Query("DELETE FROM household_routines")
  suspend fun clearAllRoutines()

  @Query("SELECT * FROM routine_runs ORDER BY timestampMillis DESC LIMIT 300")
  fun observeAllRuns(): Flow<List<RoutineRunLogEntity>>

  @Query("SELECT * FROM routine_runs ORDER BY timestampMillis DESC")
  suspend fun getAllRunsOnce(): List<RoutineRunLogEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRun(entity: RoutineRunLogEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRuns(entities: List<RoutineRunLogEntity>)

  @Query("DELETE FROM routine_runs WHERE id = :id")
  suspend fun deleteRunById(id: String)

  @Query("DELETE FROM routine_runs WHERE routineId = :routineId")
  suspend fun deleteRunsForRoutine(routineId: String)

  @Query("DELETE FROM routine_runs")
  suspend fun clearAllRuns()
}
