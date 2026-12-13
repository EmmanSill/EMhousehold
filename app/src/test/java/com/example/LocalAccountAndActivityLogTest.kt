package com.example

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.domain.LocalPasswordHasher
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.AuthSessionState
import com.example.familyos.model.HouseholdActivityEvent
import com.example.familyos.model.MaintenanceHealthStatus
import com.example.familyos.model.MaintenanceServiceLog
import com.example.familyos.model.MaintenanceSystemCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalAccountAndActivityLogTest {

  private lateinit var context: Context
  private lateinit var database: AppDatabase
  private lateinit var repository: MealPlanningRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    database = AppDatabase.createInMemoryDatabase(context)
    repository = MealPlanningRepository(database)
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun localPasswordHasher_createsUniqueSaltedPbkdf2HashesAndVerifiesCorrectly() {
    val hashA = LocalPasswordHasher.createSaltedHash("KitchenPass123!")
    val hashB = LocalPasswordHasher.createSaltedHash("KitchenPass123!")

    assertNotEquals(hashA.saltHex, hashB.saltHex)
    assertNotEquals(hashA.hashHex, hashB.hashHex)
    assertTrue(LocalPasswordHasher.verifyPassword("KitchenPass123!", hashA.saltHex, hashA.hashHex))
    assertFalse(LocalPasswordHasher.verifyPassword("WrongPass!", hashA.saltHex, hashA.hashHex))
    assertFalse(LocalPasswordHasher.verifyPassword("KitchenPass123!", "badhex", hashA.hashHex))
  }

  @Test
  fun localPasswordHasher_validatesRegistrationInputsStrictly() {
    assertTrue(
      LocalPasswordHasher.validateRegistration(
        displayName = " ",
        username = "maya_k",
        password = "secret123",
        confirmPassword = "secret123"
      ).isFailure
    )
    assertTrue(
      LocalPasswordHasher.validateRegistration(
        displayName = "Maya",
        username = "ab",
        password = "secret123",
        confirmPassword = "secret123"
      ).isFailure
    )
    assertTrue(
      LocalPasswordHasher.validateRegistration(
        displayName = "Maya",
        username = "maya@invalid",
        password = "secret123",
        confirmPassword = "secret123"
      ).isFailure
    )
    assertTrue(
      LocalPasswordHasher.validateRegistration(
        displayName = "Maya",
        username = "maya_k",
        password = "123",
        confirmPassword = "123"
      ).isFailure
    )
    assertTrue(
      LocalPasswordHasher.validateRegistration(
        displayName = "Maya",
        username = "maya_k",
        password = "secret123",
        confirmPassword = "different"
      ).isFailure
    )
    val ok = LocalPasswordHasher.validateRegistration(
      displayName = "Maya",
      username = "  Maya_Kitchen ",
      password = "secret123",
      confirmPassword = "secret123"
    )
    assertTrue(ok.isSuccess)
    assertEquals("maya_kitchen", ok.getOrNull())
  }

  @Test
  fun localAccountRepository_enforcesAdminPrivilegeClampDuplicateCheckAndAuth() = runBlocking {
    val first = repository.createLocalAccount(
      displayName = "Sarah Admin",
      username = "Sarah_Home",
      password = "password123",
      confirmPassword = "password123",
      role = "Parent",
      requestedAdmin = true,
      allowAdminGrant = false // First account on device still allowed as initial Admin if requested
    ).getOrThrow()
    assertTrue(first.isAdmin)
    assertEquals("Sarah_Home", first.username)

    // Duplicate username in different case is rejected
    val dup = repository.createLocalAccount(
      displayName = "Sarah Two",
      username = "sarah_home",
      password = "password123",
      confirmPassword = "password123",
      role = "Member",
      requestedAdmin = false,
      allowAdminGrant = false
    )
    assertTrue(dup.isFailure)

    // Second account with allowAdminGrant = false cannot escalate to Admin even if requestedAdmin = true
    val second = repository.createLocalAccount(
      displayName = "Alex Kid",
      username = "alex_kid",
      password = "kidpassword",
      confirmPassword = "kidpassword",
      role = "Teen",
      requestedAdmin = true,
      allowAdminGrant = false
    ).getOrThrow()
    assertFalse(second.isAdmin)

    // Auth succeeds with case-insensitive username + right password, fails with wrong password
    val authed = repository.authenticateLocalAccount("ALEX_KID", "kidpassword")
    assertTrue(authed.isSuccess)
    assertEquals(second.id, authed.getOrNull()?.id)

    val badAuth = repository.authenticateLocalAccount("alex_kid", "wrongpass")
    assertTrue(badAuth.isFailure)

    val session = AuthSessionState.LocalAccountSignedIn(
      accountId = second.id,
      username = second.username,
      displayName = second.displayName,
      role = second.role,
      isAdmin = second.isAdmin,
      linkedMemberId = second.linkedMemberId
    )
    assertEquals(second.username, session.username)
    assertFalse(session.isAdmin)
  }

  @Test
  fun activityEvents_recordAndClearLocalLogPreservesRecipes() = runBlocking {
    repository.initializeSeedDataIfNeeded()
    val recipeCountBefore = repository.allRecipes.first().size
    assertTrue(recipeCountBefore > 0)

    repository.recordLocalActivityEvent(
      HouseholdActivityEvent(
        id = "act_1",
        userId = "loc_1",
        householdId = "hh_1",
        actorName = "Maya",
        entityCategory = ActivityCategory.MEAL,
        actionType = ActivityAction.ADDED,
        summary = "Planned Taco Tuesday",
        deepLinkUri = ActivityCategory.MEAL.defaultDeepLink,
        timestampMillis = 1_764_300_000_000L
      )
    )
    repository.recordLocalActivityEvent(
      HouseholdActivityEvent(
        id = "act_2",
        userId = "loc_1",
        householdId = "hh_1",
        actorName = "Maya",
        entityCategory = ActivityCategory.CHORE,
        actionType = ActivityAction.COMPLETED,
        summary = "Finished dishes",
        deepLinkUri = ActivityCategory.CHORE.defaultDeepLink,
        timestampMillis = 1_764_300_100_000L
      )
    )

    val recorded = repository.allLocalActivityEvents.first()
    assertEquals(2, recorded.size)
    assertEquals("act_2", recorded.first().id)

    repository.clearAllLocalActivityEvents()
    assertTrue(repository.allLocalActivityEvents.first().isEmpty())
    assertEquals(recipeCountBefore, repository.allRecipes.first().size)
  }

  @Test
  fun databaseMigration15To16_createsLocalAccountsAndActivityEventTablesCleanly() {
    val dbFile = context.getDatabasePath("migration_15_16_test.db")
    if (dbFile.exists()) dbFile.delete()

    val config = SupportSQLiteOpenHelper.Configuration.builder(context)
      .name(dbFile.name)
      .callback(object : SupportSQLiteOpenHelper.Callback(15) {
        override fun onCreate(db: SupportSQLiteDatabase) {
          // Minimal pre-v16 table stub to confirm non-destructive migration
          db.execSQL("CREATE TABLE IF NOT EXISTS dummy_v15 (id TEXT NOT NULL PRIMARY KEY)")
        }

        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
      })
      .build()

    val helper = FrameworkSQLiteOpenHelperFactory().create(config)
    val db = helper.writableDatabase
    AppDatabase.MIGRATION_15_16.migrate(db)

    db.query(
      "SELECT name FROM sqlite_master WHERE type='table' AND name IN ('local_accounts', 'household_activity_events')"
    ).use { cursor ->
      val tables = mutableListOf<String>()
      while (cursor.moveToNext()) {
        tables.add(cursor.getString(0))
      }
      assertEquals(2, tables.size)
      assertNotNull(tables.firstOrNull { it == "local_accounts" })
      assertNotNull(tables.firstOrNull { it == "household_activity_events" })
    }
    db.close()
    helper.close()
    dbFile.delete()
  }

  @Test
  fun localAccountRepository_persistsAndUpdatesAvatarPhotoUriAcrossAccountAndMember() = runBlocking {
    val initialPhotoUri = "file:///data/user/0/com.example/files/profile_avatars/avatar_1001.jpg"
    val created = repository.createLocalAccount(
      displayName = "Maya Chef",
      username = "maya_chef",
      password = "password123",
      confirmPassword = "password123",
      role = "Parent",
      requestedAdmin = true,
      allowAdminGrant = true,
      avatarPhotoUri = initialPhotoUri
    ).getOrThrow()

    assertEquals(initialPhotoUri, created.avatarPhotoUri)

    val members = repository.allMembers.first()
    val linkedMember = members.firstOrNull { it.id == created.linkedMemberId }
    assertNotNull(linkedMember)
    assertEquals(initialPhotoUri, linkedMember?.avatarPhotoUri)

    // Update profile picture anytime later
    val updatedPhotoUri = "file:///data/user/0/com.example/files/profile_avatars/avatar_2002.jpg"
    val updated = repository.updateLocalAccountAvatar(created.id, updatedPhotoUri).getOrThrow()
    assertEquals(updatedPhotoUri, updated.avatarPhotoUri)

    val authed = repository.authenticateLocalAccount("maya_chef", "password123").getOrThrow()
    assertEquals(updatedPhotoUri, authed.avatarPhotoUri)

    val updatedMember = repository.allMembers.first().firstOrNull { it.id == created.linkedMemberId }
    assertEquals(updatedPhotoUri, updatedMember?.avatarPhotoUri)

    // Remove custom profile photo -> resets cleanly to blank
    val cleared = repository.updateLocalAccountAvatar(created.id, "").getOrThrow()
    assertEquals("", cleared.avatarPhotoUri)
    val clearedMember = repository.allMembers.first().firstOrNull { it.id == created.linkedMemberId }
    assertEquals("", clearedMember?.avatarPhotoUri)
  }

  @Test
  fun databaseMigration16To17_addsAvatarPhotoUriColumnsCleanly() {
    val dbFile = context.getDatabasePath("migration_16_17_test.db")
    if (dbFile.exists()) dbFile.delete()

    val config = SupportSQLiteOpenHelper.Configuration.builder(context)
      .name(dbFile.name)
      .callback(object : SupportSQLiteOpenHelper.Callback(16) {
        override fun onCreate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `family_members` (
              `id` TEXT NOT NULL,
              `name` TEXT NOT NULL,
              `role` TEXT NOT NULL,
              `avatarColorHex` TEXT NOT NULL,
              `portionMultiplier` REAL NOT NULL,
              `allergiesJson` TEXT NOT NULL,
              `dietaryRestrictionsJson` TEXT NOT NULL,
              `dislikesJson` TEXT NOT NULL,
              `favoriteFoodsJson` TEXT NOT NULL,
              `linkedUid` TEXT NOT NULL DEFAULT '',
              PRIMARY KEY(`id`)
            )
            """.trimIndent()
          )
          AppDatabase.MIGRATION_15_16.migrate(db)
        }

        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
      })
      .build()

    val helper = FrameworkSQLiteOpenHelperFactory().create(config)
    val db = helper.writableDatabase
    AppDatabase.MIGRATION_16_17.migrate(db)

    db.query("PRAGMA table_info(`local_accounts`)").use { cursor ->
      val columns = mutableListOf<String>()
      val nameIndex = cursor.getColumnIndex("name")
      while (cursor.moveToNext()) {
        columns.add(cursor.getString(nameIndex))
      }
      assertTrue(columns.contains("avatarPhotoUri"))
    }

    db.query("PRAGMA table_info(`family_members`)").use { cursor ->
      val columns = mutableListOf<String>()
      val nameIndex = cursor.getColumnIndex("name")
      while (cursor.moveToNext()) {
        columns.add(cursor.getString(nameIndex))
      }
      assertTrue(columns.contains("avatarPhotoUri"))
    }

    db.close()
    helper.close()
    dbFile.delete()
  }

  @Test
  fun databaseMigration17To18_addsExternalWorkerTrackingColumnsCleanly() {
    val dbFile = context.getDatabasePath("migration_17_18_test.db")
    if (dbFile.exists()) dbFile.delete()

    val config = SupportSQLiteOpenHelper.Configuration.builder(context)
      .name(dbFile.name)
      .callback(object : SupportSQLiteOpenHelper.Callback(17) {
        override fun onCreate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `maintenance_service_logs` (
              `id` TEXT NOT NULL,
              `taskId` TEXT NOT NULL,
              `systemCategory` TEXT NOT NULL,
              `title` TEXT NOT NULL,
              `serviceDateString` TEXT NOT NULL,
              `itemCount` INTEGER NOT NULL,
              `costCents` INTEGER NOT NULL,
              `providerOrNotes` TEXT NOT NULL,
              `healthStatus` TEXT NOT NULL,
              `performedByMemberName` TEXT NOT NULL,
              PRIMARY KEY(`id`)
            )
            """.trimIndent()
          )
        }

        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
      })
      .build()

    val helper = FrameworkSQLiteOpenHelperFactory().create(config)
    val db = helper.writableDatabase
    AppDatabase.MIGRATION_17_18.migrate(db)

    db.query("PRAGMA table_info(`maintenance_service_logs`)").use { cursor ->
      val columns = mutableListOf<String>()
      val nameIndex = cursor.getColumnIndex("name")
      while (cursor.moveToNext()) {
        columns.add(cursor.getString(nameIndex))
      }
      assertTrue(columns.contains("isExternalWorkerVisit"))
      assertTrue(columns.contains("workerName"))
      assertTrue(columns.contains("companyName"))
      assertTrue(columns.contains("visitType"))
      assertTrue(columns.contains("problemReported"))
      assertTrue(columns.contains("isProblemSolved"))
      assertTrue(columns.contains("promisedCallbackDateString"))
    }

    db.close()
    helper.close()
    dbFile.delete()
  }

  @Test
  fun repository_persistsAndUpdatesExternalWorkerVisitsWithCallbacks() = runBlocking {
    repository.initializeSeedDataIfNeeded()
    val initialLogs = repository.allMaintenanceServiceLogs.first()
    assertTrue(initialLogs.isNotEmpty())

    // Verify seed includes rich external worker records
    val hvacVisit = initialLogs.firstOrNull { it.id == "mlog_hvac_1" }
    assertNotNull(hvacVisit)
    assertTrue(hvacVisit!!.isExternalWorkerVisit)
    assertEquals("Marcus Vance", hvacVisit.workerName)
    assertEquals("Apex Comfort HVAC", hvacVisit.companyName)
    assertEquals("Routine Check", hvacVisit.visitType)
    assertTrue(hvacVisit.isProblemSolved)

    val plumbingVisit = initialLogs.firstOrNull { it.id == "mlog_plumb_1" }
    assertNotNull(plumbingVisit)
    assertTrue(plumbingVisit!!.isExternalWorkerVisit)
    assertEquals("Devon Brooks", plumbingVisit.workerName)
    assertEquals("Metro Rooter & Plumbing", plumbingVisit.companyName)
    assertEquals("Repair", plumbingVisit.visitType)
    assertFalse(plumbingVisit.isProblemSolved)
    assertTrue(plumbingVisit.promisedCallbackDateString.isNotBlank())

    // Save a new external mechanic visit
    val newVisit = MaintenanceServiceLog(
      id = "mlog_electric_99",
      systemCategory = MaintenanceSystemCategory.APPLIANCES,
      title = "Circuit Breaker Tripping Diagnostic",
      serviceDateString = "2026-11-28",
      costCents = 18500,
      isExternalWorkerVisit = true,
      workerName = "Liam Keller",
      companyName = "VoltWorks Electric",
      visitType = "Repair",
      problemReported = "Master bedroom circuit trips when space heater runs",
      isProblemSolved = false,
      promisedCallbackDateString = "2026-12-01"
    )
    repository.saveMaintenanceServiceLog(newVisit)

    val savedLogs = repository.allMaintenanceServiceLogs.first()
    val retrieved = savedLogs.firstOrNull { it.id == "mlog_electric_99" }
    assertNotNull(retrieved)
    assertEquals("Liam Keller", retrieved?.workerName)
    assertEquals("VoltWorks Electric", retrieved?.companyName)
    assertEquals("Repair", retrieved?.visitType)
    assertFalse(retrieved?.isProblemSolved ?: true)
    assertEquals("2026-12-01", retrieved?.promisedCallbackDateString)

    // Mark problem solved and clear callback promise
    val updated = retrieved!!.copy(
      isProblemSolved = true,
      promisedCallbackDateString = "",
      healthStatus = MaintenanceHealthStatus.GOOD
    )
    repository.saveMaintenanceServiceLog(updated)

    val finalLogs = repository.allMaintenanceServiceLogs.first()
    val finalRetrieved = finalLogs.firstOrNull { it.id == "mlog_electric_99" }
    assertNotNull(finalRetrieved)
    assertTrue(finalRetrieved?.isProblemSolved ?: false)
    assertEquals("", finalRetrieved?.promisedCallbackDateString)
  }
}
