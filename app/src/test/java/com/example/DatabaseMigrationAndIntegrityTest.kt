package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.local.ChoreActivityLogEntity
import com.example.familyos.data.local.HouseholdBackupSnapshot
import com.example.familyos.data.local.InventoryDao
import com.example.familyos.data.local.InventoryItemEntity
import com.example.familyos.data.local.InventoryMovementEntity
import com.example.familyos.data.local.OutfitPlanEntity
import com.example.familyos.data.local.PlannedMealEntity
import com.example.familyos.data.local.SyncQueueEntity
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.model.CalendarEventCategory
import com.example.familyos.model.ChoreLogEntryType
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdNote
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.InventoryMovement
import com.example.familyos.model.MaintenanceHealthStatus
import com.example.familyos.model.MaintenanceScheduleType
import com.example.familyos.model.MaintenanceServiceLog
import com.example.familyos.model.MaintenanceSystemCategory
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.MealType
import com.example.familyos.model.MilestoneType
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.RelationshipCategory
import com.example.familyos.model.RelationshipMilestone
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.ResettableSpace
import com.example.familyos.model.StorageLocation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseMigrationAndIntegrityTest {

  @Test
  fun legacyDatabaseMigration_copiesDbWalShmAndRecordsTelemetry() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = context.getSharedPreferences(AppDatabase.PREFS_DB_HEALTH, Context.MODE_PRIVATE)
    prefs.edit().clear().commit()

    val targetDb = context.getDatabasePath(AppDatabase.DATABASE_NAME)
    val legacyDb = context.getDatabasePath(AppDatabase.LEGACY_DATABASE_NAME)
    listOf("", "-wal", "-shm").forEach { suffix ->
      File("${targetDb.path}$suffix").delete()
      File("${legacyDb.path}$suffix").delete()
    }

    targetDb.parentFile?.mkdirs()
    val dbBytes = "SQLite format 3\u0000legacy_payload".toByteArray()
    val walBytes = "wal_checkpoint_bytes".toByteArray()
    val shmBytes = "shm_header".toByteArray()
    legacyDb.writeBytes(dbBytes)
    File("${legacyDb.path}-wal").writeBytes(walBytes)
    File("${legacyDb.path}-shm").writeBytes(shmBytes)

    try {
      AppDatabase.migrateLegacyDatabaseFilesIfNeeded(context)

      assertTrue(targetDb.exists())
      assertEquals(dbBytes.size.toLong(), targetDb.length())
      assertTrue(File("${targetDb.path}-wal").exists())
      assertEquals(walBytes.size.toLong(), File("${targetDb.path}-wal").length())
      assertTrue(File("${targetDb.path}-shm").exists())
      assertEquals(shmBytes.size.toLong(), File("${targetDb.path}-shm").length())

      assertFalse(legacyDb.exists())
      assertFalse(File("${legacyDb.path}-wal").exists())
      assertFalse(File("${legacyDb.path}-shm").exists())

      val telemetry = AppDatabase.readLegacyMigrationTelemetry(context)
      assertEquals("MIGRATED_FROM_LEGACY", telemetry.status)
      assertEquals((dbBytes.size + walBytes.size + shmBytes.size).toLong(), telemetry.migratedBytes)
    } finally {
      listOf("", "-wal", "-shm").forEach { suffix ->
        File("${targetDb.path}$suffix").delete()
        File("${legacyDb.path}$suffix").delete()
      }
      prefs.edit().clear().commit()
    }
  }

  @Test
  fun migration20To21_createsAllFivePerformanceIndicesWithoutDroppingRows() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbFile = context.getDatabasePath("test_mig_20_21.db")
    dbFile.parentFile?.mkdirs()
    dbFile.delete()

    val preSqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
    try {
      preSqlite.execSQL(
        "CREATE TABLE planned_meals (id TEXT NOT NULL PRIMARY KEY, dateString TEXT NOT NULL, mealType TEXT NOT NULL, assignedMemberId TEXT)"
      )
      preSqlite.execSQL(
        "CREATE TABLE sync_queue (idempotency_key TEXT NOT NULL PRIMARY KEY, entity_type TEXT NOT NULL, entity_id TEXT NOT NULL)"
      )
      preSqlite.execSQL(
        "CREATE TABLE household_chores (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, isDeleted INTEGER NOT NULL)"
      )
      preSqlite.execSQL(
        "CREATE TABLE chore_activity_logs (id TEXT NOT NULL PRIMARY KEY, choreId TEXT NOT NULL, pointsDelta INTEGER NOT NULL)"
      )
      preSqlite.execSQL(
        "CREATE TABLE wishlist_items (id TEXT NOT NULL PRIMARY KEY, space TEXT NOT NULL, isPrivate INTEGER NOT NULL)"
      )
      preSqlite.execSQL("INSERT INTO planned_meals VALUES ('meal_keep', '2026-12-02', 'DINNER', 'mem_1')")
      preSqlite.version = 20
    } finally {
      preSqlite.close()
    }

    val openHelper: SupportSQLiteOpenHelper = FrameworkSQLiteOpenHelperFactory().create(
      SupportSQLiteOpenHelper.Configuration.builder(context)
        .name(dbFile.absolutePath)
        .callback(object : SupportSQLiteOpenHelper.Callback(21) {
          override fun onCreate(db: SupportSQLiteDatabase) = Unit
          override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
            AppDatabase.MIGRATION_20_21.migrate(db)
          }
        })
        .build()
    )
    try {
      val migrated = openHelper.writableDatabase
      assertTrue(tableHasIndex(migrated, "planned_meals", "index_planned_meals_assignedMemberId"))
      assertTrue(tableHasIndex(migrated, "sync_queue", "index_sync_queue_entity_type_entity_id"))
      assertTrue(tableHasIndex(migrated, "household_chores", "index_household_chores_isDeleted"))
      assertTrue(tableHasIndex(migrated, "chore_activity_logs", "index_chore_activity_logs_choreId"))
      assertTrue(tableHasIndex(migrated, "wishlist_items", "index_wishlist_items_space_isPrivate"))

      migrated.query("SELECT id FROM planned_meals WHERE id = 'meal_keep'").use { cursor ->
        assertTrue(cursor.moveToFirst())
        assertEquals("meal_keep", cursor.getString(0))
      }
    } finally {
      openHelper.close()
      dbFile.delete()
    }
  }

  @Test
  fun syncQueuePayloads_properlyEscapeQuotesNewlinesAndBackslashes() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = AppDatabase.createInMemoryDatabase(context)
    val repo = MealPlanningRepository(db)
    try {
      repo.saveRecipe(
        Recipe(
          id = "rec_\"special\"_\\n",
          title = "Nonna's \"Sunday\" Sauce\nLine 2 \\ Extra",
          description = "Slow-simmered tomato basil sauce",
          category = RecipeCategory.DINNER,
          prepTimeMinutes = 15,
          cookTimeMinutes = 45,
          servings = 4
        )
      )
      repo.saveMaintenanceTask(
        MaintenanceTask(
          id = "maint_escape_1",
          title = "Check \"HVAC\"\tFilter\\Unit",
          systemCategory = MaintenanceSystemCategory.HVAC,
          scheduleType = MaintenanceScheduleType.WEEKLY,
          dueDateString = "2026-12-05",
          status = MaintenanceTaskStatus.SCHEDULED
        )
      )
      repo.saveRelationshipPerson(
        RelationshipPerson(
          id = "rper_escape_1",
          fullName = "Uncle \"Bob\"\nO'Connor",
          category = RelationshipCategory.EXTENDED_FAMILY
        )
      )

      val queued = db.syncQueueDao().observeAllSyncOperations().first()
      assertTrue(queued.size >= 3)
      queued.forEach { op ->
        val parsed = JSONObject(op.payloadJson)
        assertTrue(parsed.length() > 0)
      }
    } finally {
      db.close()
    }
  }

  @Test
  fun databaseHealthAuditor_scansAndRepairsOrphansJsonAndPlaceholdersWhileKeepingChoreLedger() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = AppDatabase.createInMemoryDatabase(context)
    val repo = MealPlanningRepository(db)
    try {
      repo.saveFamilyMember(
        FamilyMember(id = "mem_alex", name = "Alex", role = "Parent")
      )
      // Placeholder attribution on real household roster
      repo.saveInventoryItem(
        InventoryItem(
          id = "inv_legacy_attr",
          name = "Olive Oil",
          category = InventoryCategory.PANTRY,
          location = StorageLocation.PANTRY,
          quantity = 1.0,
          unit = "bottle",
          updatedByMemberName = "Sarah"
        )
      )
      // Orphan recipe & member ref on planned meal
      db.plannedMealDao().insertMeal(
        PlannedMealEntity(
          id = "meal_orphan",
          dateString = "2026-12-03",
          mealType = MealType.DINNER.name,
          recipeId = "missing_rec_999",
          customTitle = "Ghost Dinner",
          servings = 2,
          assignedMemberId = "missing_mem_999",
          prepStatus = PrepStatus.NOT_STARTED.name,
          servingTime = "18:30",
          notes = ""
        )
      )
      // Orphan chore log whose points MUST remain preserved
      db.choreDao().insertLog(
        ChoreActivityLogEntity(
          id = "clog_keep_points",
          choreId = "deleted_chore_xyz",
          rewardId = "",
          memberId = "mem_alex",
          memberName = "Alex",
          entryType = ChoreLogEntryType.CHORE_COMPLETED.name,
          title = "Swept Patio",
          pointsDelta = 50,
          dateString = "2026-12-02",
          timestampMillis = 1764230450000L
        )
      )
      // Malformed JSON column
      db.wardrobeBodyCareDao().insertOutfitPlan(
        OutfitPlanEntity(
          id = "outfit_bad_json",
          dateString = "2026-12-03",
          memberId = "mem_alex",
          memberName = "Alex",
          title = "Winter Layers",
          itemIdsJson = "not-valid-json["
        )
      )
      // Corrupted failed sync op
      db.syncQueueDao().insertSyncOperation(
        SyncQueueEntity(
          idempotencyKey = "RECIPE:bad_sync",
          entityType = "RECIPE",
          entityId = "bad_sync",
          operationType = "UPSERT",
          payloadJson = "{broken-json",
          retryState = "FAILED",
          attemptCount = 5,
          createdAtMillis = 1764230400000L
        )
      )

      val initialReport = repo.auditDatabaseHealth(context)
      assertFalse(initialReport.isHealthy)
      assertEquals(1, initialReport.orphanPlannedMealRecipes)
      assertEquals(1, initialReport.orphanPlannedMealMembers)
      assertEquals(1, initialReport.orphanChoreLogs)
      assertTrue(initialReport.malformedJsonRows >= 2)
      assertEquals(1, initialReport.failedSyncOps)
      assertTrue(initialReport.legacyPlaceholderRecords >= 1)

      val repairSummary = repo.runDatabaseIntegrityRepair(context, resetFailedSync = true)
      assertEquals(1, repairSummary.clearedOrphanRecipeRefs)
      assertEquals(1, repairSummary.clearedOrphanMemberRefs)
      assertEquals(1, repairSummary.normalizedOrphanChoreLogRefs)
      assertTrue(repairSummary.normalizedMalformedJsonRows >= 1)
      assertEquals(1, repairSummary.prunedInvalidSyncOps)
      assertTrue(repairSummary.normalizedPlaceholderAttributions >= 1)

      // Chore points ledger row must be preserved with cleared choreId
      val logsAfter = repo.getCurrentChoreLogsSnapshot()
      assertEquals(1, logsAfter.size)
      assertEquals(50, logsAfter.first().pointsDelta)
      assertEquals("", logsAfter.first().choreId)

      // Placeholder name normalized to active roster member
      val invAfter = repo.getCurrentInventorySnapshot().first { it.id == "inv_legacy_attr" }
      assertEquals("Alex", invAfter.updatedByMemberName)

      val postReport = repo.auditDatabaseHealth(context)
      assertTrue(postReport.isHealthy)
      assertEquals(0, postReport.issueCount)
    } finally {
      db.close()
    }
  }

  @Test
  fun wipeSpacesData_clearsRelationshipsHomeMaintenanceAndCalendarNotesSpaces() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = AppDatabase.createInMemoryDatabase(context)
    val repo = MealPlanningRepository(db)
    try {
      repo.saveFamilyMember(FamilyMember(id = "mem_creator", name = "Alex", role = "Parent"))
      repo.saveRecipe(
        Recipe(
          id = "rec_keep",
          title = "Keep Soup",
          description = "Warm vegetable broth",
          category = RecipeCategory.LUNCH,
          prepTimeMinutes = 10,
          cookTimeMinutes = 25,
          servings = 4
        )
      )
      repo.saveRelationshipPerson(RelationshipPerson(id = "rper_1", fullName = "Nana Rose"))
      repo.saveRelationshipMilestone(
        RelationshipMilestone(
          id = "rmil_1",
          personId = "rper_1",
          personName = "Nana Rose",
          title = "Birthday",
          milestoneType = MilestoneType.BIRTHDAY,
          dateString = "2026-06-15"
        )
      )
      repo.saveExternalContact(ExternalContact(id = "ext_1", fullName = "Dr. Patel"))
      repo.saveMaintenanceTask(
        MaintenanceTask(
          id = "maint_1",
          title = "Flush Water Heater",
          systemCategory = MaintenanceSystemCategory.PLUMBING,
          scheduleType = MaintenanceScheduleType.SEASONAL,
          dueDateString = "2026-12-10"
        )
      )
      repo.saveMaintenanceServiceLog(
        MaintenanceServiceLog(
          id = "mlog_1",
          taskId = "maint_1",
          systemCategory = MaintenanceSystemCategory.PLUMBING,
          title = "Anode Rod Check",
          serviceDateString = "2026-12-01",
          healthStatus = MaintenanceHealthStatus.GOOD
        )
      )
      repo.saveHouseholdNote(HouseholdNote(id = "hnote_1", title = "Recycle Tuesday"))
      repo.saveCalendarEvent(
        FamilyCalendarEvent(
          id = "cal_1",
          title = "School Concert",
          dateString = "2026-12-15",
          eventCategory = CalendarEventCategory.FAMILY
        )
      )

      repo.wipeSpacesData(
        spaces = setOf(
          ResettableSpace.RELATIONSHIPS,
          ResettableSpace.HOME_MAINTENANCE,
          ResettableSpace.FAMILY_CALENDAR_NOTES
        ),
        wipeMemberProfiles = false
      )

      assertTrue(repo.getCurrentRelationshipPeopleSnapshot().isEmpty())
      assertTrue(repo.getCurrentRelationshipMilestonesSnapshot().isEmpty())
      assertTrue(repo.getCurrentExternalContactsSnapshot().isEmpty())
      assertTrue(repo.getCurrentMaintenanceTasksSnapshot().isEmpty())
      assertTrue(repo.getCurrentMaintenanceServiceLogsSnapshot().isEmpty())
      assertTrue(repo.getCurrentHouseholdNotesSnapshot().isEmpty())
      assertTrue(repo.getCurrentCalendarEventsSnapshot().isEmpty())

      assertEquals(1, repo.getCurrentRecipesSnapshot().size)
      assertEquals(1, repo.getCurrentMembersSnapshot().size)
    } finally {
      db.close()
    }
  }

  @Test
  fun restoreFromBackupSnapshot_restoresInventoryMovementsAndClearsStaleSyncQueue() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = AppDatabase.createInMemoryDatabase(context)
    val repo = MealPlanningRepository(db)
    try {
      db.syncQueueDao().insertSyncOperation(
        SyncQueueEntity(
          idempotencyKey = "RECIPE:stale_1",
          entityType = "RECIPE",
          entityId = "stale_1",
          operationType = "UPSERT",
          payloadJson = """{"id":"stale_1"}""",
          createdAtMillis = 1764230400000L
        )
      )
      val restoredMovement = InventoryMovement(
        id = "mov_restored_1",
        itemId = "inv_1",
        itemName = "Whole Milk",
        changeAmount = 2.0,
        unit = "liters",
        reason = "Restocked",
        timestampMillis = 1764230500000L,
        performedByMemberName = "Alex"
      )
      val snapshot = HouseholdBackupSnapshot(
        householdName = "Rivera Hearth",
        inventoryMovements = listOf(restoredMovement),
        familyMembers = listOf(FamilyMember(id = "mem_1", name = "Alex", role = "Parent"))
      )

      repo.restoreFromBackupSnapshot(snapshot)

      val movements = repo.getCurrentMovementsSnapshot()
      assertEquals(1, movements.size)
      assertEquals("mov_restored_1", movements.first().id)
      assertEquals("Whole Milk", movements.first().itemName)
      assertTrue(db.syncQueueDao().observeAllSyncOperations().first().isEmpty())
    } finally {
      db.close()
    }
  }

  @Test
  fun migration21To22_createsLibraryAndGrowthTablesAndIndices() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbFile = context.getDatabasePath("test_mig_21_22.db")
    dbFile.parentFile?.mkdirs()
    dbFile.delete()

    val preSqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
    try {
      preSqlite.execSQL(
        "CREATE TABLE planned_meals (id TEXT NOT NULL PRIMARY KEY, dateString TEXT NOT NULL)"
      )
      preSqlite.version = 21
    } finally {
      preSqlite.close()
    }

    val openHelper: SupportSQLiteOpenHelper = FrameworkSQLiteOpenHelperFactory().create(
      SupportSQLiteOpenHelper.Configuration.builder(context)
        .name(dbFile.absolutePath)
        .callback(object : SupportSQLiteOpenHelper.Callback(22) {
          override fun onCreate(db: SupportSQLiteDatabase) = Unit
          override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
            AppDatabase.MIGRATION_21_22.migrate(db)
          }
        })
        .build()
    )
    try {
      val migrated = openHelper.writableDatabase
      assertTrue(tableHasIndex(migrated, "library_books", "index_library_books_readingStatus"))
      assertTrue(tableHasIndex(migrated, "study_areas", "index_study_areas_status"))
      assertTrue(tableHasIndex(migrated, "growth_goals", "index_growth_goals_memberId"))
      assertTrue(tableHasIndex(migrated, "study_sessions", "index_study_sessions_sessionEpochDay"))
      assertTrue(tableHasIndex(migrated, "study_notes", "index_study_notes_memberId"))
    } finally {
      openHelper.close()
      dbFile.delete()
    }
  }

  @Test
  fun libraryGrowthEngine_enforcesPrivacyAndAwardsFocusSessionPoints() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = AppDatabase.createInMemoryDatabase(context)
    val repo = MealPlanningRepository(db)
    try {
      val report = repo.auditDatabaseHealth(context)
      assertEquals(28, report.schemaVersion)

      val sharedBook = com.example.familyos.model.LibraryBook(
        id = "book_shared_1",
        title = "Shared Family Encyclopedia",
        totalPages = 300,
        currentPage = 100,
        isPrivate = false
      )
      val privateGoal = com.example.familyos.model.PersonalGrowthGoal(
        id = "goal_private_1",
        memberId = "mem_1",
        title = "Private Leadership Journal",
        isPrivate = true,
        createdByUid = "uid_alice",
        visibleToUids = listOf("uid_alice")
      )
      val visibleToAlice = com.example.familyos.domain.LibraryGrowthEngine.filterVisibleGoals(
        goals = listOf(privateGoal),
        activeMemberId = "mem_1",
        actorUid = "uid_alice"
      )
      val visibleToBob = com.example.familyos.domain.LibraryGrowthEngine.filterVisibleGoals(
        goals = listOf(privateGoal),
        activeMemberId = "mem_2",
        actorUid = "uid_bob"
      )
      assertEquals(1, visibleToAlice.size)
      assertTrue(visibleToBob.isEmpty())

      val completion = com.example.familyos.domain.LibraryGrowthEngine.completeFocusSession(
        memberId = "mem_1",
        memberName = "Alice",
        preset = com.example.familyos.model.FocusPreset.DEEP_WORK_50,
        customDurationMinutes = 50,
        sessionTitle = "Morning Deep Work",
        pagesRead = 25,
        takeawayNote = "Finished chapter 4",
        isPrivate = false,
        studyArea = null,
        linkedBook = sharedBook,
        linkedGoal = privateGoal,
        todayEpochDay = 20425L,
        actorUid = "uid_alice"
      )
      assertEquals(125, completion.updatedBook?.currentPage)
      assertTrue(completion.sessionLog.pointsAwarded > 0)
      assertEquals(ChoreLogEntryType.BONUS_POINTS, completion.pointsLedgerEntry.entryType)
      assertEquals(completion.sessionLog.pointsAwarded, completion.pointsLedgerEntry.pointsDelta)
    } finally {
      db.close()
    }
  }

  @Test
  fun migration22To23_createsAdminAuditLogsTableAndGovernancePolicyRoundTrips() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbFile = context.getDatabasePath("test_mig_22_23.db")
    dbFile.parentFile?.mkdirs()
    dbFile.delete()

    val preSqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
    try {
      preSqlite.execSQL("CREATE TABLE planned_meals (id TEXT NOT NULL PRIMARY KEY, dateString TEXT NOT NULL)")
      preSqlite.version = 22
    } finally {
      preSqlite.close()
    }

    val openHelper: SupportSQLiteOpenHelper = FrameworkSQLiteOpenHelperFactory().create(
      SupportSQLiteOpenHelper.Configuration.builder(context)
        .name(dbFile.absolutePath)
        .callback(object : SupportSQLiteOpenHelper.Callback(23) {
          override fun onCreate(db: SupportSQLiteDatabase) = Unit
          override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
            AppDatabase.MIGRATION_22_23.migrate(db)
          }
        })
        .build()
    )
    try {
      val migrated = openHelper.writableDatabase
      assertTrue(tableHasIndex(migrated, "admin_audit_logs", "index_admin_audit_logs_timestampMillis"))
      assertTrue(tableHasIndex(migrated, "admin_audit_logs", "index_admin_audit_logs_categoryName"))
    } finally {
      openHelper.close()
      dbFile.delete()
    }

    // Verify repository audit persistence & 6-space governance policy serialization
    val db = AppDatabase.createInMemoryDatabase(context)
    val repo = MealPlanningRepository(db)
    try {
      val auditEntry = com.example.familyos.model.AdminAuditLogEntry(
        id = "audit_test_1",
        action = com.example.familyos.model.AdminAuditAction.INVITE_LOCK_TOGGLED,
        category = com.example.familyos.model.AdminAuditCategory.MEMBERS,
        actorUid = "uid_creator",
        actorName = "Alex",
        actorRoleBadge = "CREATOR ADMIN",
        targetLabel = "Invites Paused",
        summary = "Paused new joins for Rivera Hearth",
        timestampMillis = 1764230600000L
      )
      repo.saveAdminAuditLog(auditEntry)
      val savedLogs = repo.adminAuditLogs.first()
      assertEquals(1, savedLogs.size)
      assertEquals("audit_test_1", savedLogs.first().id)

      val memberProfile = com.example.familyos.model.MemberPermissionProfile.fromPreset(
        preset = com.example.familyos.model.HouseholdRolePreset.TEEN,
        memberId = "mem_teen",
        memberUid = "uid_teen",
        displayName = "Maya"
      )
      val policy = com.example.familyos.model.HouseholdPermissionsPolicy(
        profilesByMemberId = mapOf("mem_teen" to memberProfile),
        enabledSpaces = listOf(
          com.example.familyos.model.GovernanceSpace.KITCHEN,
          com.example.familyos.model.GovernanceSpace.LIBRARY_GROWTH
        ),
        quietHours = com.example.familyos.model.HouseholdQuietHoursConfig(
          enabled = true,
          startTime = "21:30",
          endTime = "06:30",
          allowUrgentOnly = true
        ),
        houseRules = listOf(
          com.example.familyos.model.HouseholdRule(
            id = "rule_1",
            title = "Quiet study after 8 PM",
            description = "Use headphones in the study nook",
            category = com.example.familyos.model.HouseRuleCategory.STUDY_QUIET,
            pinned = true
          )
        ),
        invitesLocked = true
      )
      val roundTrip = com.example.familyos.model.GovernancePolicySerializer.fromJson(
        com.example.familyos.model.GovernancePolicySerializer.toBoundedCloudJson(policy)
      )
      assertTrue(roundTrip.invitesLocked)
      assertEquals(2, roundTrip.effectiveEnabledSpaces().size)
      assertTrue(roundTrip.quietHours.enabled)
      assertEquals(1, roundTrip.houseRules.size)
      val cloudMap = roundTrip.toCloudMemberPoliciesMap()
      assertEquals(true, cloudMap["uid_teen"]?.get("libraryGrowthCreate"))
    } finally {
      db.close()
    }
  }

  @Test
  fun migration23To24_addsExactRecipePhotoColumnsWithoutDroppingRecipes() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbFile = context.getDatabasePath("test_mig_23_24.db")
    dbFile.parentFile?.mkdirs()
    dbFile.delete()

    val preSqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
    try {
      preSqlite.execSQL(
        "CREATE TABLE recipes (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, description TEXT NOT NULL)"
      )
      preSqlite.execSQL("INSERT INTO recipes VALUES ('rec_keep_24', 'Lemon Garlic Salmon', 'Bright herb salmon')")
      preSqlite.version = 23
    } finally {
      preSqlite.close()
    }

    val openHelper: SupportSQLiteOpenHelper = FrameworkSQLiteOpenHelperFactory().create(
      SupportSQLiteOpenHelper.Configuration.builder(context)
        .name(dbFile.absolutePath)
        .callback(object : SupportSQLiteOpenHelper.Callback(24) {
          override fun onCreate(db: SupportSQLiteDatabase) = Unit
          override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
            AppDatabase.MIGRATION_23_24.migrate(db)
          }
        })
        .build()
    )
    try {
      val migrated = openHelper.writableDatabase
      migrated.query("SELECT id, photoUri, photoFileName, photoSource, syncedPhotoData FROM recipes WHERE id = 'rec_keep_24'").use { cursor ->
        assertTrue(cursor.moveToFirst())
        assertEquals("rec_keep_24", cursor.getString(0))
        assertEquals("", cursor.getString(1))
        assertEquals("", cursor.getString(2))
        assertEquals("", cursor.getString(3))
        assertEquals("", cursor.getString(4))
      }
    } finally {
      openHelper.close()
      dbFile.delete()
    }

    val db = AppDatabase.createInMemoryDatabase(context)
    val repo = MealPlanningRepository(db, context)
    try {
      repo.saveRecipe(
        Recipe(
          id = "rec_exact_photo",
          title = "Creamy Tuscan Salmon",
          description = "Pan-seared salmon in garlic parmesan cream sauce",
          category = RecipeCategory.DINNER,
          prepTimeMinutes = 10,
          cookTimeMinutes = 20,
          servings = 4,
          photoUri = "file:///storage/creamy_tuscan_salmon.jpg",
          photoFileName = "creamy_tuscan_salmon.jpg",
          photoSource = "PDF_CROP",
          syncedPhotoData = "data:image/jpeg;base64,/9j/4AAQ"
        )
      )
      val saved = repo.getCurrentRecipesSnapshot().first { it.id == "rec_exact_photo" }
      assertEquals("file:///storage/creamy_tuscan_salmon.jpg", saved.photoUri)
      assertEquals("creamy_tuscan_salmon.jpg", saved.photoFileName)
      assertEquals("PDF_CROP", saved.photoSource)
      assertEquals("data:image/jpeg;base64,/9j/4AAQ", saved.syncedPhotoData)
    } finally {
      db.close()
    }
  }

  @Test
  fun wipeAllUserData_clearsChecklistsRunsGoalsProjectsTasksAndAdminAuditLogs() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = AppDatabase.createInMemoryDatabase(context)
    val repo = MealPlanningRepository(db, context)
    try {
      repo.saveChecklist(
        com.example.familyos.model.HouseholdChecklist(
          id = "chk_wipe_1",
          title = "Morning Launch",
          sections = listOf(com.example.familyos.model.ChecklistSection(id = "s1", title = "Steps")),
          items = listOf(com.example.familyos.model.ChecklistItem(id = "i1", sectionId = "s1", title = "Brush teeth"))
        )
      )
      repo.saveChecklistRun(
        com.example.familyos.model.ChecklistRunLog(
          id = "run_wipe_1",
          checklistId = "chk_wipe_1",
          checklistTitle = "Morning Launch",
          cycleKey = "2026-12-05",
          completedItemCount = 1,
          totalItemCount = 1,
          completionPercent = 100
        )
      )
      repo.saveHouseholdGoal(
        com.example.familyos.model.HouseholdGoal(id = "goal_wipe_1", title = "Backyard Oasis")
      )
      repo.saveGoalProject(
        com.example.familyos.model.GoalProject(id = "proj_wipe_1", goalId = "goal_wipe_1", title = "Patio Lights")
      )
      repo.saveProjectTask(
        com.example.familyos.model.ProjectTask(
          id = "task_wipe_1",
          projectId = "proj_wipe_1",
          goalId = "goal_wipe_1",
          title = "Mount hooks"
        )
      )
      repo.saveAdminAuditLog(
        com.example.familyos.model.AdminAuditLogEntry(
          id = "audit_wipe_1",
          action = com.example.familyos.model.AdminAuditAction.INVITE_LOCK_TOGGLED,
          category = com.example.familyos.model.AdminAuditCategory.MEMBERS,
          actorUid = "uid_1",
          actorName = "Alex",
          actorRoleBadge = "ADMIN",
          targetLabel = "Invites",
          summary = "Test audit entry",
          timestampMillis = 1764230600000L
        )
      )

      repo.saveRoutine(
        com.example.familyos.model.HouseholdRoutine(
          id = "rtn_wipe_1",
          title = "Morning Launch",
          steps = listOf(com.example.familyos.model.RoutineStep(id = "rs1", title = "Brew coffee"))
        )
      )
      repo.saveRoutineRun(
        com.example.familyos.model.RoutineRunLog(
          id = "rrun_wipe_1",
          routineId = "rtn_wipe_1",
          routineTitle = "Morning Launch",
          cycleKey = "2026-12-05",
          completedStepCount = 1,
          totalStepCount = 1,
          completionPercent = 100
        )
      )

      repo.wipeAllUserData()

      assertTrue(repo.getCurrentChecklistsSnapshot().isEmpty())
      assertTrue(repo.getCurrentChecklistRunsSnapshot().isEmpty())
      assertTrue(repo.getCurrentGoalsSnapshot().isEmpty())
      assertTrue(repo.getCurrentGoalProjectsSnapshot().isEmpty())
      assertTrue(repo.getCurrentProjectTasksSnapshot().isEmpty())
      assertTrue(repo.getCurrentRoutinesSnapshot().isEmpty())
      assertTrue(repo.getCurrentRoutineRunsSnapshot().isEmpty())
      assertTrue(repo.adminAuditLogs.first().isEmpty())
    } finally {
      db.close()
    }
  }

  @Test
  fun resetAllFamilyData_clearsChecklistsGoalsProjectsTasks_andWipeSpacesClearsChecklistSyncOps() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = AppDatabase.createInMemoryDatabase(context)
    val repo = MealPlanningRepository(db, context)
    try {
      repo.saveChecklist(
        com.example.familyos.model.HouseholdChecklist(
          id = "chk_reset_custom",
          title = "Custom Packing List",
          sections = listOf(com.example.familyos.model.ChecklistSection(id = "s1", title = "Bag")),
          items = listOf(com.example.familyos.model.ChecklistItem(id = "i1", sectionId = "s1", title = "Passport"))
        )
      )
      repo.saveChecklistRun(
        com.example.familyos.model.ChecklistRunLog(
          id = "run_reset_custom",
          checklistId = "chk_reset_custom",
          checklistTitle = "Custom Packing List",
          cycleKey = "2026-12-05"
        )
      )
      repo.saveHouseholdGoal(
        com.example.familyos.model.HouseholdGoal(id = "goal_reset_custom", title = "Custom Reset Goal")
      )
      repo.saveGoalProject(
        com.example.familyos.model.GoalProject(id = "proj_reset_custom", goalId = "goal_reset_custom", title = "Custom Project")
      )
      repo.saveProjectTask(
        com.example.familyos.model.ProjectTask(
          id = "task_reset_custom",
          projectId = "proj_reset_custom",
          goalId = "goal_reset_custom",
          title = "Custom Task"
        )
      )
      repo.saveRoutine(
        com.example.familyos.model.HouseholdRoutine(
          id = "rtn_reset_custom",
          title = "Custom Routine",
          steps = listOf(com.example.familyos.model.RoutineStep(id = "rs1", title = "Step 1"))
        )
      )
      repo.saveRoutineRun(
        com.example.familyos.model.RoutineRunLog(
          id = "rrun_reset_custom",
          routineId = "rtn_reset_custom",
          routineTitle = "Custom Routine",
          cycleKey = "2026-12-05"
        )
      )

      // Enqueue CHECKLIST sync op and verify FAMILY_CALENDAR_NOTES space wipe clears it
      db.syncQueueDao().insertSyncOperation(
        SyncQueueEntity(
          idempotencyKey = "CHECKLIST:chk_reset_custom",
          entityType = "CHECKLIST",
          entityId = "chk_reset_custom",
          operationType = "UPSERT",
          payloadJson = """{"id":"chk_reset_custom"}""",
          createdAtMillis = 1764230400000L
        )
      )
      repo.wipeSpacesData(setOf(ResettableSpace.FAMILY_CALENDAR_NOTES), wipeMemberProfiles = false)
      assertTrue(
        db.syncQueueDao().observeAllSyncOperations().first().none { it.entityType == "CHECKLIST" }
      )

      // Re-insert and verify resetAllFamilyDataToCleanDefault clears goals/projects/tasks/checklists/routines
      repo.saveChecklist(
        com.example.familyos.model.HouseholdChecklist(
          id = "chk_reset_custom_2",
          title = "Another Custom List"
        )
      )
      repo.saveChecklistRun(
        com.example.familyos.model.ChecklistRunLog(
          id = "run_reset_custom_2",
          checklistId = "chk_reset_custom_2",
          checklistTitle = "Another Custom List",
          cycleKey = "2026-12-05"
        )
      )
      repo.saveHouseholdGoal(com.example.familyos.model.HouseholdGoal(id = "goal_reset_2", title = "Second Goal"))
      repo.saveGoalProject(com.example.familyos.model.GoalProject(id = "proj_reset_2", goalId = "goal_reset_2", title = "Second Project"))
      repo.saveProjectTask(com.example.familyos.model.ProjectTask(id = "task_reset_2", projectId = "proj_reset_2", goalId = "goal_reset_2", title = "Second Task"))

      repo.resetAllFamilyDataToCleanDefault()

      assertTrue(repo.getCurrentChecklistsSnapshot().isEmpty())
      assertTrue(repo.getCurrentChecklistRunsSnapshot().isEmpty())
      assertTrue(repo.getCurrentGoalsSnapshot().isEmpty())
      assertTrue(repo.getCurrentGoalProjectsSnapshot().isEmpty())
      assertTrue(repo.getCurrentProjectTasksSnapshot().isEmpty())
      assertTrue(repo.getCurrentRoutinesSnapshot().isEmpty())
      assertTrue(repo.getCurrentRoutineRunsSnapshot().isEmpty())
    } finally {
      db.close()
    }
  }

  private fun tableHasIndex(db: SupportSQLiteDatabase, table: String, indexName: String): Boolean {
    db.query("PRAGMA index_list(`$table`)").use { cursor ->
      val nameCol = cursor.getColumnIndex("name")
      while (cursor.moveToNext()) {
        if (nameCol >= 0 && cursor.getString(nameCol) == indexName) {
          return true
        }
      }
    }
    return false
  }
}
