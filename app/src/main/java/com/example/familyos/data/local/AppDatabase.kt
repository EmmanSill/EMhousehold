package com.example.familyos.data.local

import android.content.Context
import androidx.annotation.VisibleForTesting
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File

/**
 * Primary offline-first Room SQLite database for FamilyOS.
 *
 * Persists local recipes (`recipes`), meal plan entries (`planned_meals`), family profiles,
 * kitchen inventory, inventory movements, shopping lists, waste logs, and offline sync queue
 * entries so every core feature works seamlessly with zero internet connectivity.
 */
@Database(
  entities = [
    RecipeEntity::class,
    PlannedMealEntity::class,
    FamilyMemberEntity::class,
    InventoryItemEntity::class,
    InventoryMovementEntity::class,
    GroceryItemEntity::class,
    FoodWasteEntity::class,
    SyncQueueEntity::class,
    HouseholdChoreEntity::class,
    ChoreSupplyEntity::class,
    ChoreRewardEntity::class,
    ChoreActivityLogEntity::class,
    WardrobeItemEntity::class,
    OutfitPlanEntity::class,
    WardrobeCapsuleEntity::class,
    BodyCareRoutineEntity::class,
    BodyCareProductEntity::class,
    BodyCareLogEntity::class,
    NotificationRecordEntity::class,
    WishlistItemEntity::class,
    MaintenanceTaskEntity::class,
    MaintenanceServiceLogEntity::class,
    HouseholdNoteEntity::class,
    FamilyCalendarEventEntity::class,
    LocalAccountEntity::class,
    HouseholdActivityEventEntity::class,
    RelationshipPersonEntity::class,
    RelationshipLinkEntity::class,
    RelationshipInteractionLogEntity::class,
    RelationshipMilestoneEntity::class,
    ExternalContactEntity::class,
    LibraryBookEntity::class,
    StudyAreaEntity::class,
    PersonalGrowthGoalEntity::class,
    StudySessionLogEntity::class,
    StudyReflectionNoteEntity::class,
    AdminAuditLogEntity::class,
    HouseholdChecklistEntity::class,
    ChecklistRunLogEntity::class,
    HouseholdGoalEntity::class,
    GoalProjectEntity::class,
    ProjectTaskEntity::class,
    HouseholdRoutineEntity::class,
    RoutineRunLogEntity::class,
    FinancialProfileEntity::class,
    MoneyLocationEntity::class,
    RecurringDepositEntity::class,
    AccountTransactionEntity::class,
    RecurringExpenseEntity::class,
    CreditCardEntity::class,
    CoupleMilestoneEntity::class,
    FinanceWishlistItemEntity::class,
    GoalInstallmentEntity::class,
    ScheduledFinanceReminderEntity::class,
    MonthlyCheckInEntity::class,
    HomeBankAccountEntity::class,
    HomeBankTransferRequestEntity::class,
    HomeBankTransactionEntity::class,
    HomeBankRuleEntity::class,
    FinanceAccessMemberEntity::class,
    FinanceGovernanceRulesEntity::class
  ],
  version = 28,
  exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun recipeDao(): RecipeDao
  abstract fun plannedMealDao(): PlannedMealDao
  abstract fun familyMemberDao(): FamilyMemberDao
  abstract fun inventoryDao(): InventoryDao
  abstract fun groceryDao(): GroceryDao
  abstract fun wasteDao(): WasteDao
  abstract fun syncQueueDao(): SyncQueueDao
  abstract fun choreDao(): ChoreDao
  abstract fun wardrobeBodyCareDao(): WardrobeBodyCareDao
  abstract fun notificationRecordDao(): NotificationRecordDao
  abstract fun wishlistDao(): WishlistDao
  abstract fun householdSuiteDao(): HouseholdSuiteDao
  abstract fun relationshipDao(): RelationshipDao
  abstract fun libraryGrowthDao(): LibraryGrowthDao
  abstract fun adminAuditDao(): AdminAuditDao
  abstract fun checklistDao(): ChecklistDao
  abstract fun goalProjectDao(): GoalProjectDao
  abstract fun routineDao(): RoutineDao
  abstract fun financeDao(): FinanceDao

  companion object {
    const val LEGACY_DATABASE_NAME = "familyos_meal_database.db"
    const val DATABASE_NAME = "familyos_database.db"
    const val PREFS_DB_HEALTH = "familyos_db_health_prefs"

    data class LegacyMigrationTelemetry(
      val status: String = "ALREADY_UNIFIED",
      val timestampMillis: Long = 0L,
      val legacyBytes: Long = 0L,
      val migratedBytes: Long = 0L,
      val message: String = "Unified database active"
    )

    fun readLegacyMigrationTelemetry(context: Context): LegacyMigrationTelemetry {
      val prefs = context.applicationContext.getSharedPreferences(PREFS_DB_HEALTH, Context.MODE_PRIVATE)
      return LegacyMigrationTelemetry(
        status = prefs.getString("migration_status", "ALREADY_UNIFIED").orEmpty().ifBlank { "ALREADY_UNIFIED" },
        timestampMillis = prefs.getLong("migration_timestamp_millis", 0L),
        legacyBytes = prefs.getLong("migration_legacy_bytes", 0L),
        migratedBytes = prefs.getLong("migration_migrated_bytes", 0L),
        message = prefs.getString("migration_message", "Unified database active").orEmpty()
      )
    }

    @VisibleForTesting
    fun migrateLegacyDatabaseFilesIfNeeded(context: Context) {
      val appCtx = context.applicationContext
      val prefs = appCtx.getSharedPreferences(PREFS_DB_HEALTH, Context.MODE_PRIVATE)
      val legacyDb = appCtx.getDatabasePath(LEGACY_DATABASE_NAME)
      val targetDb = appCtx.getDatabasePath(DATABASE_NAME)
      targetDb.parentFile?.mkdirs()

      val existingStatus = prefs.getString("migration_status", "").orEmpty()
      val targetExists = targetDb.exists() && targetDb.length() > 0L
      val legacyExists = legacyDb.exists() && legacyDb.length() > 0L

      if (targetExists) {
        if (existingStatus.isBlank()) {
          prefs.edit()
            .putString("migration_status", "ALREADY_UNIFIED")
            .putLong("migration_timestamp_millis", System.currentTimeMillis())
            .putLong("migration_legacy_bytes", 0L)
            .putLong("migration_migrated_bytes", targetDb.length())
            .putString("migration_message", "Unified database file ready (${targetDb.name}).")
            .apply()
        }
        return
      }

      if (!legacyExists) {
        if (existingStatus.isBlank()) {
          prefs.edit()
            .putString("migration_status", "FRESH_INSTALL")
            .putLong("migration_timestamp_millis", System.currentTimeMillis())
            .putLong("migration_legacy_bytes", 0L)
            .putLong("migration_migrated_bytes", 0L)
            .putString("migration_message", "Initialized fresh unified database (${targetDb.name}).")
            .apply()
        }
        return
      }

      val suffixes = listOf("", "-wal", "-shm")
      val copiedTargets = mutableListOf<File>()
      try {
        var totalLegacyBytes = 0L
        var totalMigratedBytes = 0L
        for (suffix in suffixes) {
          val src = File("${legacyDb.path}$suffix")
          if (!src.exists()) continue
          val dst = File("${targetDb.path}$suffix")
          val srcLen = src.length()
          src.inputStream().use { input ->
            dst.outputStream().use { output ->
              input.copyTo(output)
              output.flush()
            }
          }
          if (dst.length() != srcLen) {
            throw IllegalStateException("Copied byte count mismatch for ${src.name} ($srcLen != ${dst.length()})")
          }
          copiedTargets.add(dst)
          totalLegacyBytes += srcLen
          totalMigratedBytes += dst.length()
        }
        for (suffix in suffixes) {
          val src = File("${legacyDb.path}$suffix")
          if (src.exists()) {
            src.delete()
          }
        }
        prefs.edit()
          .putString("migration_status", "MIGRATED_FROM_LEGACY")
          .putLong("migration_timestamp_millis", System.currentTimeMillis())
          .putLong("migration_legacy_bytes", totalLegacyBytes)
          .putLong("migration_migrated_bytes", totalMigratedBytes)
          .putString("migration_message", "Safely migrated ${targetDb.name} from legacy store ($totalMigratedBytes bytes verified).")
          .apply()
      } catch (e: Exception) {
        copiedTargets.forEach { file -> runCatching { file.delete() } }
        prefs.edit()
          .putString("migration_status", "FAILED")
          .putLong("migration_timestamp_millis", System.currentTimeMillis())
          .putLong("migration_legacy_bytes", legacyDb.length())
          .putLong("migration_migrated_bytes", 0L)
          .putString("migration_message", "Legacy migration failed safely (legacy preserved): ${e.message ?: "unknown I/O error"}")
          .apply()
      }
    }

    /**
     * Non-destructive migration from v6 -> v7 adding SQLite indices on `recipes` and
     * `planned_meals` to accelerate offline filtering and calendar date queries without
     * wiping any user-saved recipes or meal plans.
     */
    val MIGRATION_6_7: Migration = object : Migration(6, 7) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recipes_category` ON `recipes` (`category`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recipes_isFavorite` ON `recipes` (`isFavorite`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recipes_isArchived` ON `recipes` (`isArchived`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_meals_dateString` ON `planned_meals` (`dateString`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_meals_recipeId` ON `planned_meals` (`recipeId`)")
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_planned_meals_dateString_mealType` ON `planned_meals` (`dateString`, `mealType`)"
        )
      }
    }

    /**
     * Non-destructive migration from v7 -> v8 creating the Household Chores, Rewards Store,
     * and Chore Activity Points Ledger tables without losing any existing user records.
     */
    val MIGRATION_7_8: Migration = object : Migration(7, 8) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `household_chores` (
            `id` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `description` TEXT NOT NULL,
            `zone` TEXT NOT NULL,
            `recurrence` TEXT NOT NULL,
            `assignmentMode` TEXT NOT NULL,
            `assignedMemberId` TEXT,
            `assignedMemberName` TEXT NOT NULL,
            `rotationMemberIdsJson` TEXT NOT NULL,
            `rotationIndex` INTEGER NOT NULL,
            `points` INTEGER NOT NULL,
            `dueDateString` TEXT NOT NULL,
            `dueTime` TEXT NOT NULL,
            `reminderEnabled` INTEGER NOT NULL,
            `requiresApproval` INTEGER NOT NULL,
            `status` TEXT NOT NULL,
            `linkedMealId` TEXT,
            `linkedMealTitle` TEXT NOT NULL,
            `completedByMemberId` TEXT NOT NULL,
            `completedByMemberName` TEXT NOT NULL,
            `completedAtMillis` INTEGER NOT NULL,
            `approvalNote` TEXT NOT NULL,
            `streakBonusEligible` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_household_chores_dueDateString` ON `household_chores` (`dueDateString`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_household_chores_status` ON `household_chores` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_household_chores_linkedMealId` ON `household_chores` (`linkedMealId`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `chore_rewards` (
            `id` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `description` TEXT NOT NULL,
            `pointCost` INTEGER NOT NULL,
            `iconKey` TEXT NOT NULL,
            `isAvailable` INTEGER NOT NULL,
            `createdByName` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `chore_activity_logs` (
            `id` TEXT NOT NULL,
            `choreId` TEXT NOT NULL,
            `rewardId` TEXT NOT NULL,
            `memberId` TEXT NOT NULL,
            `memberName` TEXT NOT NULL,
            `entryType` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `pointsDelta` INTEGER NOT NULL,
            `dateString` TEXT NOT NULL,
            `timestampMillis` INTEGER NOT NULL,
            `approvedByName` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_chore_activity_logs_memberId` ON `chore_activity_logs` (`memberId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_chore_activity_logs_timestampMillis` ON `chore_activity_logs` (`timestampMillis`)")
      }
    }

    /**
     * Non-destructive migration from v8 -> v9 creating Wardrobe and Body Care tables.
     */
    val MIGRATION_8_9: Migration = object : Migration(8, 9) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `wardrobe_items` (
            `id` TEXT NOT NULL,
            `name` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `season` TEXT NOT NULL,
            `color` TEXT NOT NULL,
            `size` TEXT NOT NULL,
            `brand` TEXT NOT NULL,
            `fabricCareNotes` TEXT NOT NULL,
            `ownerMemberId` TEXT NOT NULL,
            `ownerMemberName` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `wearCountSinceWash` INTEGER NOT NULL,
            `totalWearCount` INTEGER NOT NULL,
            `maxWearsBeforeWash` INTEGER NOT NULL,
            `status` TEXT NOT NULL,
            `isPrivate` INTEGER NOT NULL,
            `isFavorite` INTEGER NOT NULL,
            `notes` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_wardrobe_items_category` ON `wardrobe_items` (`category`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_wardrobe_items_status` ON `wardrobe_items` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_wardrobe_items_ownerMemberId` ON `wardrobe_items` (`ownerMemberId`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `wardrobe_outfits` (
            `id` TEXT NOT NULL,
            `dateString` TEXT NOT NULL,
            `memberId` TEXT NOT NULL,
            `memberName` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `occasion` TEXT NOT NULL,
            `weatherTag` TEXT NOT NULL,
            `itemIdsJson` TEXT NOT NULL,
            `isWornCompleted` INTEGER NOT NULL,
            `isPrivate` INTEGER NOT NULL,
            `notes` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_wardrobe_outfits_dateString` ON `wardrobe_outfits` (`dateString`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_wardrobe_outfits_memberId` ON `wardrobe_outfits` (`memberId`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `wardrobe_capsules` (
            `id` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `capsuleType` TEXT NOT NULL,
            `memberId` TEXT NOT NULL,
            `memberName` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `startDate` TEXT NOT NULL,
            `endDate` TEXT NOT NULL,
            `itemIdsJson` TEXT NOT NULL,
            `packedItemIdsJson` TEXT NOT NULL,
            `extraChecklistJson` TEXT NOT NULL,
            `completedChecklistJson` TEXT NOT NULL,
            `isPrivate` INTEGER NOT NULL,
            `notes` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_wardrobe_capsules_capsuleType` ON `wardrobe_capsules` (`capsuleType`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_wardrobe_capsules_memberId` ON `wardrobe_capsules` (`memberId`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `body_care_routines` (
            `id` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `period` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `memberId` TEXT NOT NULL,
            `memberName` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `daysOfWeekJson` TEXT NOT NULL,
            `stepsJson` TEXT NOT NULL,
            `reminderTime` TEXT NOT NULL,
            `reminderEnabled` INTEGER NOT NULL,
            `streakDays` INTEGER NOT NULL,
            `lastCompletedDate` TEXT NOT NULL,
            `isPrivate` INTEGER NOT NULL,
            `notes` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_body_care_routines_period` ON `body_care_routines` (`period`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_body_care_routines_memberId` ON `body_care_routines` (`memberId`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `body_care_products` (
            `id` TEXT NOT NULL,
            `name` TEXT NOT NULL,
            `brand` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `stockLevel` TEXT NOT NULL,
            `ownerMemberId` TEXT NOT NULL,
            `ownerMemberName` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `openedDate` TEXT NOT NULL,
            `paoMonths` INTEGER NOT NULL,
            `expiryDate` TEXT NOT NULL,
            `routinePeriodTag` TEXT NOT NULL,
            `estimatedCostCents` INTEGER NOT NULL,
            `isPrivate` INTEGER NOT NULL,
            `notes` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_body_care_products_category` ON `body_care_products` (`category`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_body_care_products_stockLevel` ON `body_care_products` (`stockLevel`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `body_care_logs` (
            `id` TEXT NOT NULL,
            `routineId` TEXT NOT NULL,
            `routineTitle` TEXT NOT NULL,
            `period` TEXT NOT NULL,
            `memberId` TEXT NOT NULL,
            `memberName` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `dateString` TEXT NOT NULL,
            `timestampMillis` INTEGER NOT NULL,
            `isPrivate` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_body_care_logs_routineId` ON `body_care_logs` (`routineId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_body_care_logs_dateString` ON `body_care_logs` (`dateString`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_body_care_logs_timestampMillis` ON `body_care_logs` (`timestampMillis`)")
      }
    }

    /**
     * Non-destructive migration from v9 -> v10 extending `household_chores` with checklists,
     * attachments, required supply links, reference/proof photos, and time blocks, plus
     * creating the dedicated `chore_supplies` inventory table.
     */
    val MIGRATION_9_10: Migration = object : Migration(9, 10) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `timeBlock` TEXT NOT NULL DEFAULT 'EVENING'")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `estimatedDurationMinutes` INTEGER NOT NULL DEFAULT 15")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `checklistJson` TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `attachmentsJson` TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `requiredSupplyIdsJson` TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `referencePhotoUri` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `beforePhotoUri` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `afterPhotoUri` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `requirePhotoProof` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `scheduledDaysOfWeekJson` TEXT NOT NULL DEFAULT '[]'")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `chore_supplies` (
            `id` TEXT NOT NULL,
            `name` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `storageLocation` TEXT NOT NULL,
            `stockLevel` TEXT NOT NULL,
            `quantity` REAL NOT NULL,
            `unit` TEXT NOT NULL,
            `minQuantity` REAL NOT NULL,
            `estimatedCostCents` INTEGER NOT NULL,
            `photoUri` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `updatedByMemberName` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_chore_supplies_category` ON `chore_supplies` (`category`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_chore_supplies_stockLevel` ON `chore_supplies` (`stockLevel`)")
      }
    }

    /**
     * Non-destructive migration from v10 -> v11 adding multi-member chore assignments,
     * persistent soft-delete trash metadata, and completion undo snapshots on `household_chores`.
     */
    val MIGRATION_10_11: Migration = object : Migration(10, 11) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `assignedMemberIdsJson` TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `assignedMemberNamesJson` TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `deletedAtMillis` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `deletedByMemberName` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `lastAwardedLogIdsJson` TEXT NOT NULL DEFAULT '[]'")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `lastCompletionDueDate` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `lastCompletionAssignedMemberId` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `lastCompletionAssignedMemberName` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `lastCompletionRotationIndex` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `household_chores` ADD COLUMN `lastCompletionChecklistJson` TEXT NOT NULL DEFAULT ''")
      }
    }

    /**
     * Non-destructive migration from v11 -> v12 adding the device-local `notification_records`
     * table backing the rebuilt Notification Center inbox, snooze tracking, and shade action audit.
     */
    val MIGRATION_11_12: Migration = object : Migration(11, 12) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `notification_records` (
            `id` TEXT NOT NULL,
            `androidNotificationId` INTEGER NOT NULL,
            `channelId` TEXT NOT NULL,
            `spaceKey` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `body` TEXT NOT NULL,
            `deepLinkUri` TEXT NOT NULL,
            `entityType` TEXT NOT NULL,
            `entityId` TEXT NOT NULL,
            `createdAtMillis` INTEGER NOT NULL,
            `isRead` INTEGER NOT NULL,
            `actionStatus` TEXT NOT NULL,
            `snoozedUntilMillis` INTEGER NOT NULL,
            `isUrgent` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_records_createdAtMillis` ON `notification_records` (`createdAtMillis`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_records_spaceKey` ON `notification_records` (`spaceKey`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_records_isRead` ON `notification_records` (`isRead`)")
      }
    }

    /**
     * Non-destructive migration from v12 -> v13 adding the `wishlist_items` table supporting
     * AI-suggested and custom wishlists across Kitchen, Chores, Wardrobe, and Body Care.
     */
    val MIGRATION_12_13: Migration = object : Migration(12, 13) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `wishlist_items` (
            `id` TEXT NOT NULL,
            `space` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `categoryTag` TEXT NOT NULL,
            `goalPillarsCsv` TEXT NOT NULL,
            `priority` TEXT NOT NULL,
            `estimatedCostCents` INTEGER NOT NULL,
            `rationale` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `aiSuggested` INTEGER NOT NULL,
            `purchased` INTEGER NOT NULL,
            `purchasedAtMillis` INTEGER NOT NULL,
            `isPrivate` INTEGER NOT NULL,
            `ownerMemberId` TEXT NOT NULL,
            `ownerMemberName` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `createdAtMillis` INTEGER NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_wishlist_items_space` ON `wishlist_items` (`space`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_wishlist_items_purchased` ON `wishlist_items` (`purchased`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_wishlist_items_updatedAtMillis` ON `wishlist_items` (`updatedAtMillis`)")
      }
    }

    /**
     * Non-destructive migration from v13 -> v14 adding creator attribution (`createdByUid`,
     * `createdByMemberId`, `createdByName`) across all space entities and `linkedUid` on
     * `family_members` to support Admin + Creator ownership locks and granular permissions.
     */
    val MIGRATION_13_14: Migration = object : Migration(13, 14) {
      override fun migrate(db: SupportSQLiteDatabase) {
        val attributedTables = listOf(
          "recipes",
          "planned_meals",
          "inventory_items",
          "grocery_items",
          "food_waste_records",
          "household_chores",
          "chore_supplies",
          "wardrobe_items",
          "wardrobe_outfits",
          "wardrobe_capsules",
          "body_care_routines",
          "body_care_products",
          "body_care_logs",
          "wishlist_items"
        )
        for (table in attributedTables) {
          db.execSQL("ALTER TABLE `$table` ADD COLUMN `createdByUid` TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE `$table` ADD COLUMN `createdByMemberId` TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE `$table` ADD COLUMN `createdByName` TEXT NOT NULL DEFAULT ''")
        }
        db.execSQL("ALTER TABLE `chore_rewards` ADD COLUMN `createdByUid` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `chore_rewards` ADD COLUMN `createdByMemberId` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `family_members` ADD COLUMN `linkedUid` TEXT NOT NULL DEFAULT ''")
      }
    }

    /**
     * Non-destructive migration from v14 -> v15 adding Home Maintenance Tracker tasks &
     * service logs, shared Household Notes, and Family Calendar Events without touching
     * any existing household records.
     */
    val MIGRATION_14_15: Migration = object : Migration(14, 15) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `maintenance_tasks` (
            `id` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `systemCategory` TEXT NOT NULL,
            `scheduleType` TEXT NOT NULL,
            `dueDateString` TEXT NOT NULL,
            `status` TEXT NOT NULL,
            `assignedMemberId` TEXT NOT NULL,
            `assignedMemberName` TEXT NOT NULL,
            `estimatedCostCents` INTEGER NOT NULL,
            `notes` TEXT NOT NULL,
            `checklistPinned` INTEGER NOT NULL,
            `completedAtMillis` INTEGER NOT NULL,
            `createdByUid` TEXT NOT NULL DEFAULT '',
            `createdByMemberId` TEXT NOT NULL DEFAULT '',
            `createdByName` TEXT NOT NULL DEFAULT '',
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_maintenance_tasks_dueDateString` ON `maintenance_tasks` (`dueDateString`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_maintenance_tasks_status` ON `maintenance_tasks` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_maintenance_tasks_systemCategory` ON `maintenance_tasks` (`systemCategory`)")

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
            `createdByUid` TEXT NOT NULL DEFAULT '',
            `createdByMemberId` TEXT NOT NULL DEFAULT '',
            `createdByName` TEXT NOT NULL DEFAULT '',
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_maintenance_service_logs_systemCategory` ON `maintenance_service_logs` (`systemCategory`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_maintenance_service_logs_serviceDateString` ON `maintenance_service_logs` (`serviceDateString`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `household_notes` (
            `id` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `body` TEXT NOT NULL,
            `dueLabel` TEXT NOT NULL,
            `pinned` INTEGER NOT NULL,
            `completed` INTEGER NOT NULL,
            `authorMemberName` TEXT NOT NULL,
            `timestampMillis` INTEGER NOT NULL,
            `createdByUid` TEXT NOT NULL DEFAULT '',
            `createdByMemberId` TEXT NOT NULL DEFAULT '',
            `createdByName` TEXT NOT NULL DEFAULT '',
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_household_notes_timestampMillis` ON `household_notes` (`timestampMillis`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_household_notes_pinned` ON `household_notes` (`pinned`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `family_calendar_events` (
            `id` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `dateString` TEXT NOT NULL,
            `startTime` TEXT NOT NULL,
            `endTime` TEXT NOT NULL,
            `allDay` INTEGER NOT NULL,
            `eventCategory` TEXT NOT NULL,
            `memberIdsJson` TEXT NOT NULL,
            `memberNamesJson` TEXT NOT NULL,
            `locationOrNote` TEXT NOT NULL,
            `weatherTag` TEXT NOT NULL,
            `colorKey` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL DEFAULT '',
            `createdByMemberId` TEXT NOT NULL DEFAULT '',
            `createdByName` TEXT NOT NULL DEFAULT '',
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_family_calendar_events_dateString` ON `family_calendar_events` (`dateString`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_family_calendar_events_eventCategory` ON `family_calendar_events` (`eventCategory`)")
      }
    }

    /**
     * Non-destructive migration from v15 -> v16 adding local username/password accounts
     * (`local_accounts`) and persisted household activity feed events (`household_activity_events`).
     */
    val MIGRATION_15_16: Migration = object : Migration(15, 16) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `local_accounts` (
            `id` TEXT NOT NULL,
            `usernameNormalized` TEXT NOT NULL,
            `usernameDisplay` TEXT NOT NULL,
            `displayName` TEXT NOT NULL,
            `role` TEXT NOT NULL,
            `isAdmin` INTEGER NOT NULL,
            `linkedMemberId` TEXT NOT NULL,
            `passwordSaltHex` TEXT NOT NULL,
            `passwordHashHex` TEXT NOT NULL,
            `createdAtMillis` INTEGER NOT NULL,
            `lastSignedInMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_local_accounts_usernameNormalized` ON `local_accounts` (`usernameNormalized`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `household_activity_events` (
            `id` TEXT NOT NULL,
            `userId` TEXT NOT NULL,
            `householdId` TEXT NOT NULL,
            `actorName` TEXT NOT NULL,
            `entityCategory` TEXT NOT NULL,
            `actionType` TEXT NOT NULL,
            `summary` TEXT NOT NULL,
            `deepLinkUri` TEXT NOT NULL,
            `timestampMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_household_activity_events_timestampMillis` ON `household_activity_events` (`timestampMillis`)")
      }
    }

    /**
     * Non-destructive migration from v16 -> v17 adding `avatarPhotoUri` on `local_accounts`
     * and `family_members` so custom uploaded profile photos and Google account avatars persist offline.
     */
    val MIGRATION_16_17: Migration = object : Migration(16, 17) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `local_accounts` ADD COLUMN `avatarPhotoUri` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `family_members` ADD COLUMN `avatarPhotoUri` TEXT NOT NULL DEFAULT ''")
      }
    }

    /**
     * Non-destructive migration from v17 -> v18 adding external worker and mechanic tracking
     * columns to `maintenance_service_logs`.
     */
    val MIGRATION_17_18: Migration = object : Migration(17, 18) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `maintenance_service_logs` ADD COLUMN `isExternalWorkerVisit` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `maintenance_service_logs` ADD COLUMN `workerName` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `maintenance_service_logs` ADD COLUMN `companyName` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `maintenance_service_logs` ADD COLUMN `visitType` TEXT NOT NULL DEFAULT 'Repair'")
        db.execSQL("ALTER TABLE `maintenance_service_logs` ADD COLUMN `problemReported` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `maintenance_service_logs` ADD COLUMN `isProblemSolved` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE `maintenance_service_logs` ADD COLUMN `promisedCallbackDateString` TEXT NOT NULL DEFAULT ''")
      }
    }

    /**
     * Non-destructive migration from v18 -> v19 creating the Relationship System tables:
     * `relationship_people`, `relationship_links`, `relationship_interaction_logs`,
     * `relationship_milestones`, and `external_contacts`.
     */
    val MIGRATION_18_19: Migration = object : Migration(18, 19) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `relationship_people` (
            `id` TEXT NOT NULL,
            `householdId` TEXT NOT NULL,
            `linkedFamilyMemberId` TEXT NOT NULL,
            `fullName` TEXT NOT NULL,
            `nickname` TEXT NOT NULL,
            `roleOrTitle` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `generationOffset` INTEGER NOT NULL,
            `birthDateString` TEXT NOT NULL,
            `anniversaryDateString` TEXT NOT NULL,
            `loveLanguage` TEXT NOT NULL,
            `preferencesNotes` TEXT NOT NULL,
            `sharedNotes` TEXT NOT NULL,
            `privateNotes` TEXT NOT NULL,
            `isPrivate` INTEGER NOT NULL,
            `avatarColorHex` TEXT NOT NULL,
            `phone` TEXT NOT NULL,
            `email` TEXT NOT NULL,
            `address` TEXT NOT NULL,
            `tagsJson` TEXT NOT NULL,
            `checkInFrequency` TEXT NOT NULL,
            `lastContactedAt` INTEGER NOT NULL,
            `healthScore` INTEGER NOT NULL,
            `createdAt` INTEGER NOT NULL,
            `updatedAt` INTEGER NOT NULL,
            `isDeleted` INTEGER NOT NULL,
            `syncStatus` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `createdByMemberId` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_people_householdId` ON `relationship_people` (`householdId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_people_category` ON `relationship_people` (`category`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_people_isDeleted` ON `relationship_people` (`isDeleted`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_people_lastContactedAt` ON `relationship_people` (`lastContactedAt`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `relationship_links` (
            `id` TEXT NOT NULL,
            `householdId` TEXT NOT NULL,
            `sourceId` TEXT NOT NULL,
            `targetId` TEXT NOT NULL,
            `relationType` TEXT NOT NULL,
            `customLabel` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `createdAt` INTEGER NOT NULL,
            `updatedAt` INTEGER NOT NULL,
            `isDeleted` INTEGER NOT NULL,
            `syncStatus` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `createdByMemberId` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_links_householdId` ON `relationship_links` (`householdId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_links_sourceId` ON `relationship_links` (`sourceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_links_targetId` ON `relationship_links` (`targetId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_links_isDeleted` ON `relationship_links` (`isDeleted`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `relationship_interaction_logs` (
            `id` TEXT NOT NULL,
            `householdId` TEXT NOT NULL,
            `personId` TEXT NOT NULL,
            `externalContactId` TEXT NOT NULL,
            `personName` TEXT NOT NULL,
            `channel` TEXT NOT NULL,
            `summary` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `moodRating` INTEGER NOT NULL,
            `interactionTimestamp` INTEGER NOT NULL,
            `followUpDateString` TEXT NOT NULL,
            `isPrivate` INTEGER NOT NULL,
            `createdAt` INTEGER NOT NULL,
            `updatedAt` INTEGER NOT NULL,
            `isDeleted` INTEGER NOT NULL,
            `syncStatus` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `createdByMemberId` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_interaction_logs_householdId` ON `relationship_interaction_logs` (`householdId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_interaction_logs_personId` ON `relationship_interaction_logs` (`personId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_interaction_logs_externalContactId` ON `relationship_interaction_logs` (`externalContactId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_interaction_logs_interactionTimestamp` ON `relationship_interaction_logs` (`interactionTimestamp`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_interaction_logs_isDeleted` ON `relationship_interaction_logs` (`isDeleted`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `relationship_milestones` (
            `id` TEXT NOT NULL,
            `householdId` TEXT NOT NULL,
            `personId` TEXT NOT NULL,
            `personName` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `milestoneType` TEXT NOT NULL,
            `dateString` TEXT NOT NULL,
            `isRecurringYearly` INTEGER NOT NULL,
            `reminderDaysBefore` INTEGER NOT NULL,
            `notes` TEXT NOT NULL,
            `isPrivate` INTEGER NOT NULL,
            `createdAt` INTEGER NOT NULL,
            `updatedAt` INTEGER NOT NULL,
            `isDeleted` INTEGER NOT NULL,
            `syncStatus` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `createdByMemberId` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_milestones_householdId` ON `relationship_milestones` (`householdId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_milestones_personId` ON `relationship_milestones` (`personId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_milestones_dateString` ON `relationship_milestones` (`dateString`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_relationship_milestones_isDeleted` ON `relationship_milestones` (`isDeleted`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `external_contacts` (
            `id` TEXT NOT NULL,
            `householdId` TEXT NOT NULL,
            `fullName` TEXT NOT NULL,
            `organization` TEXT NOT NULL,
            `roleOrSpecialty` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `phone` TEXT NOT NULL,
            `email` TEXT NOT NULL,
            `address` TEXT NOT NULL,
            `isEmergencyContact` INTEGER NOT NULL,
            `tagsJson` TEXT NOT NULL,
            `checkInFrequency` TEXT NOT NULL,
            `lastContactedAt` INTEGER NOT NULL,
            `nextFollowUpDateString` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `isPrivate` INTEGER NOT NULL,
            `createdAt` INTEGER NOT NULL,
            `updatedAt` INTEGER NOT NULL,
            `isDeleted` INTEGER NOT NULL,
            `syncStatus` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `createdByMemberId` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_external_contacts_householdId` ON `external_contacts` (`householdId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_external_contacts_category` ON `external_contacts` (`category`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_external_contacts_isEmergencyContact` ON `external_contacts` (`isEmergencyContact`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_external_contacts_isDeleted` ON `external_contacts` (`isDeleted`)")
      }
    }

    /**
     * Non-destructive migration from v19 -> v20 adding Care Outreach channels (WhatsApp/Instagram)
     * and Annual Gift Budget allocation columns to `relationship_people`,
     * `relationship_milestones`, and `external_contacts`.
     */
    val MIGRATION_19_20: Migration = object : Migration(19, 20) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `relationship_people` ADD COLUMN `whatsappNumber` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `relationship_people` ADD COLUMN `instagramHandle` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `relationship_people` ADD COLUMN `preferredCareChannel` TEXT NOT NULL DEFAULT 'WHATSAPP'")
        db.execSQL("ALTER TABLE `relationship_people` ADD COLUMN `giftEligible` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE `relationship_people` ADD COLUMN `giftAllocationPercent` REAL NOT NULL DEFAULT 0.0")
        db.execSQL("ALTER TABLE `relationship_people` ADD COLUMN `giftsPerYearOverride` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `relationship_people` ADD COLUMN `giftIdeas` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `relationship_people` ADD COLUMN `giftStatus` TEXT NOT NULL DEFAULT 'NONE'")

        db.execSQL("ALTER TABLE `relationship_milestones` ADD COLUMN `careActionType` TEXT NOT NULL DEFAULT 'GIFT_AND_MESSAGE'")
        db.execSQL("ALTER TABLE `relationship_milestones` ADD COLUMN `includeGift` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE `relationship_milestones` ADD COLUMN `giftStatus` TEXT NOT NULL DEFAULT 'NONE'")

        db.execSQL("ALTER TABLE `external_contacts` ADD COLUMN `whatsappNumber` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `external_contacts` ADD COLUMN `instagramHandle` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `external_contacts` ADD COLUMN `preferredCareChannel` TEXT NOT NULL DEFAULT 'CALL'")
        db.execSQL("ALTER TABLE `external_contacts` ADD COLUMN `giftEligible` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `external_contacts` ADD COLUMN `giftAllocationPercent` REAL NOT NULL DEFAULT 0.0")
        db.execSQL("ALTER TABLE `external_contacts` ADD COLUMN `giftsPerYearOverride` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `external_contacts` ADD COLUMN `giftIdeas` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `external_contacts` ADD COLUMN `giftStatus` TEXT NOT NULL DEFAULT 'NONE'")
      }
    }

    /**
     * Non-destructive migration from v20 -> v21 adding missing query and sync-queue
     * performance indices across `planned_meals`, `sync_queue`, `household_chores`,
     * `chore_activity_logs`, and `wishlist_items`.
     */
    val MIGRATION_20_21: Migration = object : Migration(20, 21) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_meals_assignedMemberId` ON `planned_meals` (`assignedMemberId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_queue_entity_type_entity_id` ON `sync_queue` (`entity_type`, `entity_id`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_household_chores_isDeleted` ON `household_chores` (`isDeleted`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_chore_activity_logs_choreId` ON `chore_activity_logs` (`choreId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_wishlist_items_space_isPrivate` ON `wishlist_items` (`space`, `isPrivate`)")
      }
    }

    /**
     * Non-destructive migration from v21 -> v22 creating the Home Library, Study Areas,
     * Personal Growth Goals, Study Sessions, and Study Reflection Notes tables and indices.
     */
    val MIGRATION_21_22: Migration = object : Migration(21, 22) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `library_books` (
            `id` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `author` TEXT NOT NULL,
            `isbn` TEXT NOT NULL,
            `categoryName` TEXT NOT NULL,
            `formatName` TEXT NOT NULL,
            `shelfLocation` TEXT NOT NULL,
            `studyAreaId` TEXT NOT NULL,
            `totalPages` INTEGER NOT NULL,
            `currentPage` INTEGER NOT NULL,
            `readingStatus` TEXT NOT NULL,
            `ownerMemberId` TEXT NOT NULL,
            `currentReaderMemberId` TEXT NOT NULL,
            `borrowerName` TEXT NOT NULL,
            `borrowedDateEpochDay` INTEGER,
            `dueDateEpochDay` INTEGER,
            `rating` INTEGER NOT NULL,
            `keyTakeaway` TEXT NOT NULL,
            `tagsJson` TEXT NOT NULL,
            `isFavorite` INTEGER NOT NULL,
            `isPrivate` INTEGER NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `visibleToUidsJson` TEXT NOT NULL,
            `updatedAtEpochMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_library_books_readingStatus` ON `library_books` (`readingStatus`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_library_books_ownerMemberId` ON `library_books` (`ownerMemberId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_library_books_currentReaderMemberId` ON `library_books` (`currentReaderMemberId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_library_books_studyAreaId` ON `library_books` (`studyAreaId`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `study_areas` (
            `id` TEXT NOT NULL,
            `name` TEXT NOT NULL,
            `roomLocation` TEXT NOT NULL,
            `environmentTypeName` TEXT NOT NULL,
            `status` TEXT NOT NULL,
            `capacity` INTEGER NOT NULL,
            `noiseLevelLabel` TEXT NOT NULL,
            `lightingProfile` TEXT NOT NULL,
            `equipmentChecklistJson` TEXT NOT NULL,
            `assignedMemberId` TEXT NOT NULL,
            `currentSessionTopic` TEXT NOT NULL,
            `quietHoursSchedule` TEXT NOT NULL,
            `nextScheduledBlockEpochMillis` INTEGER,
            `readinessScore` INTEGER NOT NULL,
            `notes` TEXT NOT NULL,
            `updatedAtEpochMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_areas_status` ON `study_areas` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_areas_assignedMemberId` ON `study_areas` (`assignedMemberId`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `growth_goals` (
            `id` TEXT NOT NULL,
            `memberId` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `pillarName` TEXT NOT NULL,
            `status` TEXT NOT NULL,
            `targetSkillOrOutcome` TEXT NOT NULL,
            `linkedBookId` TEXT NOT NULL,
            `preferredStudyAreaId` TEXT NOT NULL,
            `habitPrompt` TEXT NOT NULL,
            `habitCadenceName` TEXT NOT NULL,
            `targetMinutesPerWeek` INTEGER NOT NULL,
            `loggedMinutesThisWeek` INTEGER NOT NULL,
            `totalLoggedMinutes` INTEGER NOT NULL,
            `streakDays` INTEGER NOT NULL,
            `lastCompletedEpochDay` INTEGER,
            `targetDateEpochDay` INTEGER,
            `rewardPointsOnCompletion` INTEGER NOT NULL,
            `milestonesJson` TEXT NOT NULL,
            `reflectionSummary` TEXT NOT NULL,
            `isPrivate` INTEGER NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `visibleToUidsJson` TEXT NOT NULL,
            `updatedAtEpochMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_growth_goals_memberId` ON `growth_goals` (`memberId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_growth_goals_status` ON `growth_goals` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_growth_goals_linkedBookId` ON `growth_goals` (`linkedBookId`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `study_sessions` (
            `id` TEXT NOT NULL,
            `memberId` TEXT NOT NULL,
            `studyAreaId` TEXT NOT NULL,
            `bookId` TEXT NOT NULL,
            `growthGoalId` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `durationMinutes` INTEGER NOT NULL,
            `pagesRead` INTEGER NOT NULL,
            `focusRating` INTEGER NOT NULL,
            `pointsAwarded` INTEGER NOT NULL,
            `sessionEpochDay` INTEGER NOT NULL,
            `startTimeLabel` TEXT NOT NULL,
            `takeawayNote` TEXT NOT NULL,
            `isPrivate` INTEGER NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `visibleToUidsJson` TEXT NOT NULL,
            `updatedAtEpochMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_sessions_memberId` ON `study_sessions` (`memberId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_sessions_studyAreaId` ON `study_sessions` (`studyAreaId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_sessions_bookId` ON `study_sessions` (`bookId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_sessions_growthGoalId` ON `study_sessions` (`growthGoalId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_sessions_sessionEpochDay` ON `study_sessions` (`sessionEpochDay`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `study_notes` (
            `id` TEXT NOT NULL,
            `memberId` TEXT NOT NULL,
            `bookId` TEXT NOT NULL,
            `growthGoalId` TEXT NOT NULL,
            `noteTypeName` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `quoteOrHighlight` TEXT NOT NULL,
            `pageReference` TEXT NOT NULL,
            `reflectionBody` TEXT NOT NULL,
            `actionItem` TEXT NOT NULL,
            `tagsJson` TEXT NOT NULL,
            `isPinned` INTEGER NOT NULL,
            `isPrivate` INTEGER NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `visibleToUidsJson` TEXT NOT NULL,
            `createdAtEpochDay` INTEGER NOT NULL,
            `updatedAtEpochMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_notes_memberId` ON `study_notes` (`memberId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_notes_bookId` ON `study_notes` (`bookId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_notes_growthGoalId` ON `study_notes` (`growthGoalId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_notes_createdAtEpochDay` ON `study_notes` (`createdAtEpochDay`)")
      }
    }

    val MIGRATION_22_23 = object : Migration(22, 23) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `admin_audit_logs` (
            `id` TEXT NOT NULL,
            `actionName` TEXT NOT NULL,
            `categoryName` TEXT NOT NULL,
            `actorUid` TEXT NOT NULL,
            `actorName` TEXT NOT NULL,
            `actorRoleBadge` TEXT NOT NULL,
            `targetLabel` TEXT NOT NULL,
            `summary` TEXT NOT NULL,
            `timestampMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_admin_audit_logs_timestampMillis` ON `admin_audit_logs` (`timestampMillis`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_admin_audit_logs_categoryName` ON `admin_audit_logs` (`categoryName`)")
      }
    }

    val MIGRATION_23_24 = object : Migration(23, 24) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `recipes` ADD COLUMN `photoUri` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `recipes` ADD COLUMN `photoFileName` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `recipes` ADD COLUMN `photoSource` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `recipes` ADD COLUMN `syncedPhotoData` TEXT NOT NULL DEFAULT ''")
      }
    }

    val MIGRATION_24_25 = object : Migration(24, 25) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `checklists` (
            `id` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `description` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `linkedSpace` TEXT NOT NULL,
            `pinned` INTEGER NOT NULL,
            `isTemplate` INTEGER NOT NULL,
            `archived` INTEGER NOT NULL,
            `privateItem` INTEGER NOT NULL,
            `ownerMemberId` TEXT NOT NULL,
            `ownerMemberName` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `createdByMemberId` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            `recurrence` TEXT NOT NULL,
            `resetDaysCsv` TEXT NOT NULL,
            `resetTime` TEXT NOT NULL,
            `lastResetCycleKey` TEXT NOT NULL,
            `gamificationEnabled` INTEGER NOT NULL,
            `pointsReward` INTEGER NOT NULL,
            `streakCount` INTEGER NOT NULL,
            `bestStreakCount` INTEGER NOT NULL,
            `lastCompletedDateString` TEXT NOT NULL,
            `requiresApproval` INTEGER NOT NULL,
            `approvalStatus` TEXT NOT NULL,
            `approvedByName` TEXT NOT NULL,
            `approvalNote` TEXT NOT NULL,
            `sectionsJson` TEXT NOT NULL,
            `itemsJson` TEXT NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_checklists_category` ON `checklists` (`category`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_checklists_isTemplate` ON `checklists` (`isTemplate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_checklists_archived` ON `checklists` (`archived`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_checklists_updatedAtMillis` ON `checklists` (`updatedAtMillis`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `checklist_runs` (
            `id` TEXT NOT NULL,
            `checklistId` TEXT NOT NULL,
            `checklistTitle` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `cycleKey` TEXT NOT NULL,
            `completedItemCount` INTEGER NOT NULL,
            `totalItemCount` INTEGER NOT NULL,
            `completionPercent` INTEGER NOT NULL,
            `completedByMemberId` TEXT NOT NULL,
            `completedByMemberName` TEXT NOT NULL,
            `pointsAwarded` INTEGER NOT NULL,
            `approvalStatus` TEXT NOT NULL,
            `approvedByName` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `privateItem` INTEGER NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `timestampMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_checklist_runs_checklistId` ON `checklist_runs` (`checklistId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_checklist_runs_timestampMillis` ON `checklist_runs` (`timestampMillis`)")
      }
    }

    /**
     * Non-destructive migration from v25 -> v26 creating the `household_goals`, `goal_projects`,
     * and `project_tasks` tables and indices for the unified Goals, Projects & Tasks Hub.
     */
    val MIGRATION_25_26: Migration = object : Migration(25, 26) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `household_goals` (
            `id` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `description` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `status` TEXT NOT NULL,
            `targetDateEpochDay` INTEGER,
            `ownerMemberId` TEXT NOT NULL,
            `ownerMemberName` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `privateItem` INTEGER NOT NULL,
            `pinned` INTEGER NOT NULL,
            `archived` INTEGER NOT NULL,
            `milestonesJson` TEXT NOT NULL,
            `linkedChecklistIdsJson` TEXT NOT NULL,
            `linkedGrowthGoalId` TEXT NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_household_goals_category` ON `household_goals` (`category`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_household_goals_status` ON `household_goals` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_household_goals_archived` ON `household_goals` (`archived`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_household_goals_updatedAtMillis` ON `household_goals` (`updatedAtMillis`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `goal_projects` (
            `id` TEXT NOT NULL,
            `goalId` TEXT NOT NULL,
            `linkedGrowthGoalId` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `description` TEXT NOT NULL,
            `status` TEXT NOT NULL,
            `priority` TEXT NOT NULL,
            `startDateEpochDay` INTEGER,
            `targetDateEpochDay` INTEGER,
            `leadMemberId` TEXT NOT NULL,
            `leadMemberName` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `privateItem` INTEGER NOT NULL,
            `budgetAllocated` REAL NOT NULL,
            `expensesJson` TEXT NOT NULL,
            `linkedChecklistIdsJson` TEXT NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_projects_goalId` ON `goal_projects` (`goalId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_projects_linkedGrowthGoalId` ON `goal_projects` (`linkedGrowthGoalId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_projects_status` ON `goal_projects` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_projects_updatedAtMillis` ON `goal_projects` (`updatedAtMillis`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `project_tasks` (
            `id` TEXT NOT NULL,
            `projectId` TEXT NOT NULL,
            `goalId` TEXT NOT NULL,
            `milestoneId` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `status` TEXT NOT NULL,
            `priority` TEXT NOT NULL,
            `assignedMemberId` TEXT NOT NULL,
            `assignedMemberName` TEXT NOT NULL,
            `dueDateEpochDay` INTEGER,
            `estimatedMinutes` INTEGER NOT NULL,
            `dependsOnTaskIdsJson` TEXT NOT NULL,
            `subTasksJson` TEXT NOT NULL,
            `linkedChecklistIdsJson` TEXT NOT NULL,
            `sortOrder` INTEGER NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `privateItem` INTEGER NOT NULL,
            `completedAtMillis` INTEGER NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_tasks_projectId` ON `project_tasks` (`projectId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_tasks_goalId` ON `project_tasks` (`goalId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_tasks_status` ON `project_tasks` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_tasks_dueDateEpochDay` ON `project_tasks` (`dueDateEpochDay`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_tasks_updatedAtMillis` ON `project_tasks` (`updatedAtMillis`)")
      }
    }

    /**
     * Non-destructive migration from v26 -> v27 creating `household_routines` and `routine_runs`
     * tables and indices for the cross-system Household Routines Hub & Focus Runner.
     */
    val MIGRATION_26_27: Migration = object : Migration(26, 27) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `household_routines` (
            `id` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `description` TEXT NOT NULL,
            `timeBlock` TEXT NOT NULL,
            `scheduledTime` TEXT NOT NULL,
            `recurrence` TEXT NOT NULL,
            `daysOfWeekCsv` TEXT NOT NULL,
            `lastResetCycleKey` TEXT NOT NULL,
            `assignedMemberIdsJson` TEXT NOT NULL,
            `assignedMemberNamesJson` TEXT NOT NULL,
            `stepsJson` TEXT NOT NULL,
            `gamificationEnabled` INTEGER NOT NULL,
            `pointsReward` INTEGER NOT NULL,
            `requiresApproval` INTEGER NOT NULL,
            `approvalStatus` TEXT NOT NULL,
            `approvedByName` TEXT NOT NULL,
            `approvalNote` TEXT NOT NULL,
            `streakCount` INTEGER NOT NULL,
            `bestStreakCount` INTEGER NOT NULL,
            `lastCompletedDateString` TEXT NOT NULL,
            `pinned` INTEGER NOT NULL,
            `isTemplate` INTEGER NOT NULL,
            `archived` INTEGER NOT NULL,
            `privateItem` INTEGER NOT NULL,
            `ownerMemberId` TEXT NOT NULL,
            `ownerMemberName` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `createdByMemberId` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_household_routines_timeBlock` ON `household_routines` (`timeBlock`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_household_routines_isTemplate` ON `household_routines` (`isTemplate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_household_routines_archived` ON `household_routines` (`archived`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_household_routines_updatedAtMillis` ON `household_routines` (`updatedAtMillis`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `routine_runs` (
            `id` TEXT NOT NULL,
            `routineId` TEXT NOT NULL,
            `routineTitle` TEXT NOT NULL,
            `timeBlock` TEXT NOT NULL,
            `cycleKey` TEXT NOT NULL,
            `completedStepCount` INTEGER NOT NULL,
            `totalStepCount` INTEGER NOT NULL,
            `completionPercent` INTEGER NOT NULL,
            `durationSecondsSpent` INTEGER NOT NULL,
            `completedByMemberId` TEXT NOT NULL,
            `completedByMemberName` TEXT NOT NULL,
            `pointsAwarded` INTEGER NOT NULL,
            `approvalStatus` TEXT NOT NULL,
            `approvedByName` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `privateItem` INTEGER NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `timestampMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_routine_runs_routineId` ON `routine_runs` (`routineId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_routine_runs_timestampMillis` ON `routine_runs` (`timestampMillis`)")
      }
    }

    val MIGRATION_27_28: Migration = object : Migration(27, 28) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `finance_profiles` (
            `id` TEXT NOT NULL,
            `userId` TEXT NOT NULL,
            `scope` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `displayName` TEXT NOT NULL,
            `householdType` TEXT NOT NULL,
            `accountMode` TEXT NOT NULL,
            `monthlyIncomeCents` INTEGER NOT NULL,
            `incomeIncludesPartner` INTEGER NOT NULL,
            `partnerName` TEXT NOT NULL,
            `partnerMonthlyIncomeCents` INTEGER NOT NULL,
            `cashReserveCents` INTEGER NOT NULL,
            `savingsReserveCents` INTEGER NOT NULL,
            `emergencyTargetMonths` INTEGER NOT NULL,
            `payDayOfMonth` INTEGER NOT NULL,
            `checkInDayOfMonth` INTEGER NOT NULL,
            `coupleCheckInNotes` TEXT NOT NULL,
            `currencyCode` TEXT NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_profiles_scope` ON `finance_profiles` (`scope`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `money_locations` (
            `id` TEXT NOT NULL,
            `userId` TEXT NOT NULL,
            `scope` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            `name` TEXT NOT NULL,
            `type` TEXT NOT NULL,
            `institutionName` TEXT NOT NULL,
            `last4Digits` TEXT NOT NULL,
            `balanceCents` INTEGER NOT NULL,
            `linkedAccountId` TEXT NOT NULL,
            `annualYieldPercent` REAL NOT NULL,
            `storageLocationNote` TEXT NOT NULL,
            `ownerMemberId` TEXT NOT NULL,
            `ownerLabel` TEXT NOT NULL,
            `countsTowardHomeBankBacking` INTEGER NOT NULL,
            `lastVerifiedAtMillis` INTEGER NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_money_locations_scope` ON `money_locations` (`scope`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_money_locations_type` ON `money_locations` (`type`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `recurring_deposits` (
            `id` TEXT NOT NULL,
            `userId` TEXT NOT NULL,
            `scope` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `targetAccountId` TEXT NOT NULL,
            `amountCents` INTEGER NOT NULL,
            `frequency` TEXT NOT NULL,
            `nextPayDayOfMonth` INTEGER NOT NULL,
            `nextPayDateMillis` INTEGER,
            `ownerLabel` TEXT NOT NULL,
            `isVariable` INTEGER NOT NULL,
            `expectedAmountCents` INTEGER NOT NULL,
            `isEnabled` INTEGER NOT NULL,
            `lastPostedAtMillis` INTEGER,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_deposits_scope` ON `recurring_deposits` (`scope`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_deposits_targetAccountId` ON `recurring_deposits` (`targetAccountId`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `account_transactions` (
            `id` TEXT NOT NULL,
            `userId` TEXT NOT NULL,
            `scope` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            `accountId` TEXT NOT NULL,
            `counterpartyAccountId` TEXT,
            `creditCardId` TEXT,
            `direction` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `amountCents` INTEGER NOT NULL,
            `note` TEXT NOT NULL,
            `linkedEntityId` TEXT,
            `receiptImageUri` TEXT NOT NULL,
            `timestampMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_account_transactions_scope` ON `account_transactions` (`scope`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_account_transactions_accountId` ON `account_transactions` (`accountId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_account_transactions_timestampMillis` ON `account_transactions` (`timestampMillis`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `recurring_expenses` (
            `id` TEXT NOT NULL,
            `userId` TEXT NOT NULL,
            `scope` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            `name` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `ownershipScope` TEXT NOT NULL,
            `amountCents` INTEGER NOT NULL,
            `dueDayOfMonth` INTEGER NOT NULL,
            `isAutoPay` INTEGER NOT NULL,
            `isSubscription` INTEGER NOT NULL,
            `paidThisMonth` INTEGER NOT NULL,
            `lastPaidDateIso` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_expenses_scope` ON `recurring_expenses` (`scope`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_expenses_dueDayOfMonth` ON `recurring_expenses` (`dueDayOfMonth`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `credit_cards` (
            `id` TEXT NOT NULL,
            `userId` TEXT NOT NULL,
            `scope` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            `nickname` TEXT NOT NULL,
            `issuer` TEXT NOT NULL,
            `statementBalanceCents` INTEGER NOT NULL,
            `creditLimitCents` INTEGER NOT NULL,
            `aprPercent` REAL NOT NULL,
            `minimumPaymentCents` INTEGER NOT NULL,
            `plannedMonthlyPaymentCents` INTEGER NOT NULL,
            `dueDayOfMonth` INTEGER NOT NULL,
            `autopayEnabled` INTEGER NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_credit_cards_scope` ON `credit_cards` (`scope`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `finance_milestones` (
            `id` TEXT NOT NULL,
            `userId` TEXT NOT NULL,
            `scope` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            `type` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `targetAmountCents` INTEGER NOT NULL,
            `savedSoFarCents` INTEGER NOT NULL,
            `monthlyContributionCents` INTEGER NOT NULL,
            `expectedAnnualReturnPercent` REAL NOT NULL,
            `targetDateEpochMillis` INTEGER,
            `priorityRank` INTEGER NOT NULL,
            `visionImageUri` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_milestones_scope` ON `finance_milestones` (`scope`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_milestones_priorityRank` ON `finance_milestones` (`priorityRank`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `finance_wishlist_items` (
            `id` TEXT NOT NULL,
            `userId` TEXT NOT NULL,
            `scope` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `priceCents` INTEGER NOT NULL,
            `savedForGoalCents` INTEGER NOT NULL,
            `durationType` TEXT NOT NULL,
            `monthlyInstallmentCents` INTEGER NOT NULL,
            `priority` TEXT NOT NULL,
            `priorityRank` INTEGER NOT NULL,
            `isSavingsGoal` INTEGER NOT NULL,
            `purchased` INTEGER NOT NULL,
            `targetDateIso` TEXT NOT NULL,
            `coolingOffDays` INTEGER NOT NULL,
            `linkedFamilyWishlistId` TEXT NOT NULL,
            `visionImageUri` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_wishlist_items_scope` ON `finance_wishlist_items` (`scope`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_wishlist_items_priorityRank` ON `finance_wishlist_items` (`priorityRank`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `goal_installments` (
            `id` TEXT NOT NULL,
            `userId` TEXT NOT NULL,
            `scope` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            `parentGoalId` TEXT NOT NULL,
            `parentGoalType` TEXT NOT NULL,
            `monthNumber` INTEGER NOT NULL,
            `amountCents` INTEGER NOT NULL,
            `paid` INTEGER NOT NULL,
            `dueDateEpochMillis` INTEGER,
            `paidDateIso` TEXT NOT NULL,
            `note` TEXT NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_installments_parentGoalId` ON `goal_installments` (`parentGoalId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_installments_scope` ON `goal_installments` (`scope`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `finance_reminders` (
            `id` TEXT NOT NULL,
            `userId` TEXT NOT NULL,
            `scope` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `reminderType` TEXT NOT NULL,
            `dueDateEpochMillis` INTEGER NOT NULL,
            `repeatMonthly` INTEGER NOT NULL,
            `amountCents` INTEGER,
            `linkedEntityId` TEXT,
            `completedThisMonth` INTEGER NOT NULL,
            `isEnabled` INTEGER NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_reminders_scope` ON `finance_reminders` (`scope`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_reminders_dueDateEpochMillis` ON `finance_reminders` (`dueDateEpochMillis`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `monthly_check_ins` (
            `id` TEXT NOT NULL,
            `userId` TEXT NOT NULL,
            `scope` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            `monthKey` TEXT NOT NULL,
            `cashSnapshotCents` INTEGER NOT NULL,
            `totalBillsPaidCents` INTEGER NOT NULL,
            `totalDebtBalanceCents` INTEGER NOT NULL,
            `totalSavingsCents` INTEGER NOT NULL,
            `grocerySpendSnapshotCents` INTEGER NOT NULL,
            `incomeWasConsistent` INTEGER NOT NULL,
            `stressScore` INTEGER NOT NULL,
            `highlights` TEXT NOT NULL,
            `nextMonthFocus` TEXT NOT NULL,
            `timestampMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_monthly_check_ins_scope` ON `monthly_check_ins` (`scope`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_monthly_check_ins_timestampMillis` ON `monthly_check_ins` (`timestampMillis`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `home_bank_accounts` (
            `id` TEXT NOT NULL,
            `ownerMemberId` TEXT NOT NULL,
            `ownerUid` TEXT NOT NULL,
            `ownerName` TEXT NOT NULL,
            `accountType` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `balanceCents` INTEGER NOT NULL,
            `pendingHoldCents` INTEGER NOT NULL,
            `targetCents` INTEGER,
            `interestApyPercent` REAL NOT NULL,
            `isLocked` INTEGER NOT NULL,
            `colorHex` TEXT NOT NULL,
            `notes` TEXT NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_home_bank_accounts_ownerMemberId` ON `home_bank_accounts` (`ownerMemberId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_home_bank_accounts_accountType` ON `home_bank_accounts` (`accountType`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `home_bank_transfer_requests` (
            `id` TEXT NOT NULL,
            `requesterMemberId` TEXT NOT NULL,
            `requesterUid` TEXT NOT NULL,
            `requesterName` TEXT NOT NULL,
            `sourceAccountId` TEXT NOT NULL,
            `destinationAccountId` TEXT,
            `requestType` TEXT NOT NULL,
            `amountCents` INTEGER NOT NULL,
            `title` TEXT NOT NULL,
            `note` TEXT NOT NULL,
            `status` TEXT NOT NULL,
            `payoutMethod` TEXT NOT NULL,
            `reviewedByUid` TEXT,
            `reviewedByName` TEXT,
            `reviewedAtMillis` INTEGER,
            `settledAtMillis` INTEGER,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_home_bank_transfer_requests_status` ON `home_bank_transfer_requests` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_home_bank_transfer_requests_sourceAccountId` ON `home_bank_transfer_requests` (`sourceAccountId`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `home_bank_transactions` (
            `id` TEXT NOT NULL,
            `accountId` TEXT NOT NULL,
            `memberUid` TEXT NOT NULL,
            `memberName` TEXT NOT NULL,
            `direction` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `amountCents` INTEGER NOT NULL,
            `runningBalanceCents` INTEGER NOT NULL,
            `counterpartyAccountId` TEXT,
            `relatedTransferRequestId` TEXT,
            `note` TEXT NOT NULL,
            `createdByUid` TEXT NOT NULL,
            `createdByName` TEXT NOT NULL,
            `createdAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_home_bank_transactions_accountId` ON `home_bank_transactions` (`accountId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_home_bank_transactions_createdAtMillis` ON `home_bank_transactions` (`createdAtMillis`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `home_bank_rules` (
            `id` TEXT NOT NULL,
            `targetMemberId` TEXT NOT NULL,
            `targetMemberName` TEXT NOT NULL,
            `ruleType` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `frequency` TEXT NOT NULL,
            `amountCents` INTEGER NOT NULL,
            `spendPercent` INTEGER NOT NULL,
            `savePercent` INTEGER NOT NULL,
            `givePercent` INTEGER NOT NULL,
            `apyPercent` REAL NOT NULL,
            `monthlyInterestCapCents` INTEGER NOT NULL,
            `autoApproveUnderCents` INTEGER NOT NULL,
            `centsPerChorePoint` INTEGER NOT NULL,
            `lastRunMonthKey` TEXT NOT NULL,
            `isEnabled` INTEGER NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_home_bank_rules_targetMemberId` ON `home_bank_rules` (`targetMemberId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_home_bank_rules_ruleType` ON `home_bank_rules` (`ruleType`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `finance_access_members` (
            `id` TEXT NOT NULL,
            `memberUid` TEXT NOT NULL,
            `familyMemberId` TEXT NOT NULL,
            `displayName` TEXT NOT NULL,
            `email` TEXT NOT NULL,
            `role` TEXT NOT NULL,
            `categoryLabel` TEXT NOT NULL,
            `status` TEXT NOT NULL,
            `isHouseholdCreator` INTEGER NOT NULL,
            `customOverrides` INTEGER NOT NULL,
            `canViewHouseholdOverview` INTEGER NOT NULL,
            `canViewBudgetAndBills` INTEGER NOT NULL,
            `canEditBudgetAndBills` INTEGER NOT NULL,
            `canViewMilestonesAndWishlist` INTEGER NOT NULL,
            `canEditMilestonesAndWishlist` INTEGER NOT NULL,
            `canViewAccountsAndCashFlow` INTEGER NOT NULL,
            `canEditAccountsAndCashFlow` INTEGER NOT NULL,
            `canManageHomeBank` INTEGER NOT NULL,
            `canApproveTransfers` INTEGER NOT NULL,
            `canManageFamilyAndRoles` INTEGER NOT NULL,
            `canUseAiAdvisor` INTEGER NOT NULL,
            `hideHouseholdBankBalances` INTEGER NOT NULL,
            `lockSaveAndGiveJars` INTEGER NOT NULL,
            `maxTransferRequestCents` INTEGER NOT NULL,
            `allowancePaused` INTEGER NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_access_members_memberUid` ON `finance_access_members` (`memberUid`)")

        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `finance_governance_rules` (
            `id` TEXT NOT NULL,
            `householdDailySpendLimitCents` INTEGER NOT NULL,
            `singleTransactionAlertCents` INTEGER NOT NULL,
            `parentApprovalAboveCents` INTEGER NOT NULL,
            `lockHomeBankInterest` INTEGER NOT NULL,
            `homeBankInterestMonthlyCapCents` INTEGER NOT NULL,
            `homeBankTreasuryFloorCents` INTEGER NOT NULL,
            `allowAiAdvisor` INTEGER NOT NULL,
            `allowPushNotifications` INTEGER NOT NULL,
            `merchantRulesJson` TEXT NOT NULL,
            `updatedAtMillis` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
      }
    }

    @Volatile
    private var INSTANCE: AppDatabase? = null

    fun getDatabase(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE?.let { return@synchronized it }
        migrateLegacyDatabaseFilesIfNeeded(context)
        val instance = Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          DATABASE_NAME
        )
          .addMigrations(
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_13_14,
            MIGRATION_14_15,
            MIGRATION_15_16,
            MIGRATION_16_17,
            MIGRATION_17_18,
            MIGRATION_18_19,
            MIGRATION_19_20,
            MIGRATION_20_21,
            MIGRATION_21_22,
            MIGRATION_22_23,
            MIGRATION_23_24,
            MIGRATION_24_25,
            MIGRATION_25_26,
            MIGRATION_26_27,
            MIGRATION_27_28
          )
          .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
          .build()
        INSTANCE = instance
        instance
      }
    }

    /**
     * Creates an isolated in-memory Room database for Robolectric / JVM offline persistence tests.
     */
    @VisibleForTesting
    fun createInMemoryDatabase(context: Context): AppDatabase {
      return Room.inMemoryDatabaseBuilder(
        context.applicationContext,
        AppDatabase::class.java
      )
        .allowMainThreadQueries()
        .build()
    }
  }
}
