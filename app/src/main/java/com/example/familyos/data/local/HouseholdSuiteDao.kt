package com.example.familyos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HouseholdSuiteDao {
  // Home Maintenance Tasks
  @Query("SELECT * FROM maintenance_tasks ORDER BY dueDateString ASC, title ASC")
  fun observeMaintenanceTasks(): Flow<List<MaintenanceTaskEntity>>

  @Query("SELECT * FROM maintenance_tasks")
  suspend fun getAllMaintenanceTasksOnce(): List<MaintenanceTaskEntity>

  @Query("SELECT COUNT(*) FROM maintenance_tasks")
  suspend fun getMaintenanceTaskCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMaintenanceTask(entity: MaintenanceTaskEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMaintenanceTasks(entities: List<MaintenanceTaskEntity>)

  @Query("DELETE FROM maintenance_tasks WHERE id = :id")
  suspend fun deleteMaintenanceTask(id: String)

  @Query("DELETE FROM maintenance_tasks")
  suspend fun clearMaintenanceTasks()

  // Maintenance Service & Repairs Log
  @Query("SELECT * FROM maintenance_service_logs ORDER BY serviceDateString DESC, title ASC")
  fun observeMaintenanceServiceLogs(): Flow<List<MaintenanceServiceLogEntity>>

  @Query("SELECT * FROM maintenance_service_logs")
  suspend fun getAllMaintenanceServiceLogsOnce(): List<MaintenanceServiceLogEntity>

  @Query("SELECT COUNT(*) FROM maintenance_service_logs")
  suspend fun getMaintenanceServiceLogCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMaintenanceServiceLog(entity: MaintenanceServiceLogEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMaintenanceServiceLogs(entities: List<MaintenanceServiceLogEntity>)

  @Query("DELETE FROM maintenance_service_logs WHERE id = :id")
  suspend fun deleteMaintenanceServiceLog(id: String)

  @Query("DELETE FROM maintenance_service_logs")
  suspend fun clearMaintenanceServiceLogs()

  // Household Notes
  @Query("SELECT * FROM household_notes ORDER BY pinned DESC, completed ASC, timestampMillis DESC")
  fun observeHouseholdNotes(): Flow<List<HouseholdNoteEntity>>

  @Query("SELECT * FROM household_notes")
  suspend fun getAllHouseholdNotesOnce(): List<HouseholdNoteEntity>

  @Query("SELECT COUNT(*) FROM household_notes")
  suspend fun getHouseholdNoteCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHouseholdNote(entity: HouseholdNoteEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHouseholdNotes(entities: List<HouseholdNoteEntity>)

  @Query("DELETE FROM household_notes WHERE id = :id")
  suspend fun deleteHouseholdNote(id: String)

  @Query("DELETE FROM household_notes")
  suspend fun clearHouseholdNotes()

  // Family Calendar Events
  @Query("SELECT * FROM family_calendar_events ORDER BY dateString ASC, startTime ASC")
  fun observeCalendarEvents(): Flow<List<FamilyCalendarEventEntity>>

  @Query("SELECT * FROM family_calendar_events")
  suspend fun getAllCalendarEventsOnce(): List<FamilyCalendarEventEntity>

  @Query("SELECT COUNT(*) FROM family_calendar_events")
  suspend fun getCalendarEventCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCalendarEvent(entity: FamilyCalendarEventEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCalendarEvents(entities: List<FamilyCalendarEventEntity>)

  @Query("DELETE FROM family_calendar_events WHERE id = :id")
  suspend fun deleteCalendarEvent(id: String)

  @Query("DELETE FROM family_calendar_events")
  suspend fun clearCalendarEvents()

  // Local Household Accounts
  @Query("SELECT * FROM local_accounts ORDER BY createdAtMillis ASC")
  fun observeLocalAccounts(): Flow<List<LocalAccountEntity>>

  @Query("SELECT * FROM local_accounts ORDER BY createdAtMillis ASC")
  suspend fun getAllLocalAccountsOnce(): List<LocalAccountEntity>

  @Query("SELECT * FROM local_accounts WHERE id = :id LIMIT 1")
  suspend fun getLocalAccountById(id: String): LocalAccountEntity?

  @Query("SELECT * FROM local_accounts WHERE usernameNormalized = :usernameNormalized LIMIT 1")
  suspend fun getLocalAccountByUsername(usernameNormalized: String): LocalAccountEntity?

  @Query("SELECT COUNT(*) FROM local_accounts")
  suspend fun getLocalAccountCount(): Int

  @Query("SELECT COUNT(*) FROM local_accounts WHERE isAdmin = 1")
  suspend fun getLocalAdminCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLocalAccount(entity: LocalAccountEntity)

  @Query("UPDATE local_accounts SET lastSignedInMillis = :timestampMillis WHERE id = :id")
  suspend fun updateLocalAccountLastSignedIn(id: String, timestampMillis: Long)

  @Query("UPDATE local_accounts SET avatarPhotoUri = :avatarPhotoUri WHERE id = :id")
  suspend fun updateLocalAccountAvatar(id: String, avatarPhotoUri: String)

  @Query("DELETE FROM local_accounts WHERE id = :id")
  suspend fun deleteLocalAccount(id: String)

  @Query("DELETE FROM local_accounts")
  suspend fun clearLocalAccounts()

  // Household Activity Feed Events (Local + Cached Cloud)
  @Query("SELECT * FROM household_activity_events ORDER BY timestampMillis DESC LIMIT 120")
  fun observeActivityEvents(): Flow<List<HouseholdActivityEventEntity>>

  @Query("SELECT * FROM household_activity_events ORDER BY timestampMillis DESC LIMIT 120")
  suspend fun getAllActivityEventsOnce(): List<HouseholdActivityEventEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertActivityEvent(entity: HouseholdActivityEventEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertActivityEvents(entities: List<HouseholdActivityEventEntity>)

  @Query(
    """
    DELETE FROM household_activity_events
    WHERE id NOT IN (
      SELECT id FROM household_activity_events ORDER BY timestampMillis DESC LIMIT :keepCount
    )
    """
  )
  suspend fun trimActivityEvents(keepCount: Int = 120)

  @Query("DELETE FROM household_activity_events")
  suspend fun clearAllActivityEvents()
}
