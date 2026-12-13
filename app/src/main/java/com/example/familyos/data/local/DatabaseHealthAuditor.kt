package com.example.familyos.data.local

import android.content.Context
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class DatabaseHealthReport(
  val schemaVersion: Int = 28,
  val journalMode: String = "wal",
  val quickCheckOk: Boolean = true,
  val quickCheckMessage: String = "ok",
  val databaseFileName: String = AppDatabase.DATABASE_NAME,
  val dbFileBytes: Long = 0L,
  val walFileBytes: Long = 0L,
  val shmFileBytes: Long = 0L,
  val legacyFilePresent: Boolean = false,
  val legacyFileBytes: Long = 0L,
  val migrationStatus: String = "ALREADY_UNIFIED",
  val migrationTimestampMillis: Long = 0L,
  val migrationMessage: String = "",
  val totalRows: Int = 0,
  val tableCounts: Map<String, Int> = emptyMap(),
  val orphanPlannedMealRecipes: Int = 0,
  val orphanPlannedMealMembers: Int = 0,
  val orphanChoreLogs: Int = 0,
  val orphanRelationshipLinks: Int = 0,
  val orphanRelationshipMilestones: Int = 0,
  val orphanMaintenanceLogs: Int = 0,
  val malformedJsonRows: Int = 0,
  val pendingSyncOps: Int = 0,
  val failedSyncOps: Int = 0,
  val legacyPlaceholderRecords: Int = 0,
  val auditedAtMillis: Long = System.currentTimeMillis()
) {
  val totalOrphanReferences: Int
    get() = orphanPlannedMealRecipes +
      orphanPlannedMealMembers +
      orphanChoreLogs +
      orphanRelationshipLinks +
      orphanRelationshipMilestones +
      orphanMaintenanceLogs

  val totalStorageBytes: Long
    get() = dbFileBytes + walFileBytes + shmFileBytes

  val issueCount: Int
    get() = (if (quickCheckOk) 0 else 1) +
      (if (legacyFilePresent) 1 else 0) +
      totalOrphanReferences +
      malformedJsonRows +
      failedSyncOps +
      legacyPlaceholderRecords

  val isHealthy: Boolean
    get() = issueCount == 0
}

data class DatabaseRepairSummary(
  val clearedOrphanRecipeRefs: Int = 0,
  val clearedOrphanMemberRefs: Int = 0,
  val normalizedOrphanChoreLogRefs: Int = 0,
  val prunedOrphanRelationshipLinks: Int = 0,
  val clearedOrphanMilestonePersonRefs: Int = 0,
  val clearedOrphanMaintenanceTaskRefs: Int = 0,
  val normalizedMalformedJsonRows: Int = 0,
  val normalizedPlaceholderAttributions: Int = 0,
  val prunedInvalidSyncOps: Int = 0,
  val resetFailedSyncOps: Int = 0,
  val walCheckpointed: Boolean = false,
  val summaryMessage: String = "No integrity repairs required."
) {
  val totalRepairs: Int
    get() = clearedOrphanRecipeRefs +
      clearedOrphanMemberRefs +
      normalizedOrphanChoreLogRefs +
      prunedOrphanRelationshipLinks +
      clearedOrphanMilestonePersonRefs +
      clearedOrphanMaintenanceTaskRefs +
      normalizedMalformedJsonRows +
      normalizedPlaceholderAttributions +
      prunedInvalidSyncOps +
      resetFailedSyncOps
}

object DatabaseHealthAuditor {

  private val allTables = listOf(
    "recipes",
    "planned_meals",
    "family_members",
    "inventory_items",
    "inventory_movements",
    "grocery_items",
    "food_waste_records",
    "sync_queue",
    "household_chores",
    "chore_supplies",
    "chore_rewards",
    "chore_activity_logs",
    "wardrobe_items",
    "wardrobe_outfits",
    "wardrobe_capsules",
    "body_care_routines",
    "body_care_products",
    "body_care_logs",
    "notification_records",
    "wishlist_items",
    "maintenance_tasks",
    "maintenance_service_logs",
    "household_notes",
    "family_calendar_events",
    "local_accounts",
    "household_activity_events",
    "relationship_people",
    "relationship_links",
    "relationship_interaction_logs",
    "relationship_milestones",
    "external_contacts",
    "library_books",
    "study_areas",
    "growth_goals",
    "study_sessions",
    "study_notes",
    "checklists",
    "checklist_runs",
    "household_goals",
    "goal_projects",
    "project_tasks",
    "household_routines",
    "routine_runs",
    "finance_profiles",
    "money_locations",
    "recurring_deposits",
    "account_transactions",
    "recurring_expenses",
    "credit_cards",
    "finance_milestones",
    "finance_wishlist_items",
    "goal_installments",
    "finance_reminders",
    "monthly_check_ins",
    "home_bank_accounts",
    "home_bank_transfer_requests",
    "home_bank_transactions",
    "home_bank_rules",
    "finance_access_members",
    "finance_governance_rules"
  )

  private val jsonArrayColumnsByTable: Map<String, List<String>> = mapOf(
    "recipes" to listOf("instructionsJson", "ingredientsJson", "tagsJson"),
    "family_members" to listOf("allergiesJson", "dietaryRestrictionsJson", "dislikesJson", "favoriteFoodsJson"),
    "household_chores" to listOf(
      "assignedMemberIdsJson",
      "assignedMemberNamesJson",
      "rotationMemberIdsJson",
      "checklistJson",
      "attachmentsJson",
      "requiredSupplyIdsJson",
      "scheduledDaysOfWeekJson",
      "lastAwardedLogIdsJson"
    ),
    "wardrobe_outfits" to listOf("itemIdsJson"),
    "wardrobe_capsules" to listOf("itemIdsJson", "packedItemIdsJson", "extraChecklistJson", "completedChecklistJson"),
    "body_care_routines" to listOf("daysOfWeekJson", "stepsJson"),
    "family_calendar_events" to listOf("memberIdsJson", "memberNamesJson"),
    "relationship_people" to listOf("tagsJson"),
    "external_contacts" to listOf("tagsJson"),
    "library_books" to listOf("tagsJson", "visibleToUidsJson"),
    "study_areas" to listOf("equipmentChecklistJson"),
    "growth_goals" to listOf("milestonesJson", "visibleToUidsJson"),
    "study_sessions" to listOf("visibleToUidsJson"),
    "study_notes" to listOf("tagsJson", "visibleToUidsJson"),
    "checklists" to listOf("sectionsJson", "itemsJson"),
    "household_goals" to listOf("milestonesJson", "linkedChecklistIdsJson"),
    "goal_projects" to listOf("expensesJson", "linkedChecklistIdsJson"),
    "project_tasks" to listOf("dependsOnTaskIdsJson", "subTasksJson", "linkedChecklistIdsJson"),
    "household_routines" to listOf("assignedMemberIdsJson", "assignedMemberNamesJson", "stepsJson"),
    "finance_governance_rules" to listOf("merchantRulesJson")
  )

  private val sampleMemberIds = setOf("mem_1", "mem_2", "mem_3", "mem_4")
  private val sampleMemberNames = setOf("Sarah", "Mark", "Chloe", "Leo")

  suspend fun audit(context: Context, db: AppDatabase): DatabaseHealthReport = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    val dbFile = appCtx.getDatabasePath(AppDatabase.DATABASE_NAME)
    val walFile = File("${dbFile.path}-wal")
    val shmFile = File("${dbFile.path}-shm")
    val legacyFile = appCtx.getDatabasePath(AppDatabase.LEGACY_DATABASE_NAME)
    val telemetry = AppDatabase.readLegacyMigrationTelemetry(appCtx)

    val sqlite = db.openHelper.readableDatabase
    val schemaVersion = queryIntPragma(sqlite, "PRAGMA user_version")
    val journalMode = queryStringPragma(sqlite, "PRAGMA journal_mode").ifBlank { "unknown" }
    val quickCheck = queryStringPragma(sqlite, "PRAGMA quick_check").ifBlank { "error" }
    val quickCheckOk = quickCheck.equals("ok", ignoreCase = true)

    val existingTables = queryExistingTableNames(sqlite)
    val counts = LinkedHashMap<String, Int>()
    for (table in allTables) {
      if (table in existingTables) {
        counts[table] = queryCount(sqlite, "SELECT COUNT(*) FROM `$table`")
      }
    }

    val orphanRecipes = if ("planned_meals" in existingTables && "recipes" in existingTables) {
      queryCount(
        sqlite,
        "SELECT COUNT(*) FROM planned_meals WHERE recipeId IS NOT NULL AND recipeId != '' AND recipeId NOT IN (SELECT id FROM recipes)"
      )
    } else 0

    val orphanMembers = if ("planned_meals" in existingTables && "family_members" in existingTables) {
      queryCount(
        sqlite,
        "SELECT COUNT(*) FROM planned_meals WHERE assignedMemberId IS NOT NULL AND assignedMemberId != '' AND assignedMemberId NOT IN (SELECT id FROM family_members)"
      )
    } else 0

    val orphanChoreLogs = if ("chore_activity_logs" in existingTables && "household_chores" in existingTables) {
      queryCount(
        sqlite,
        "SELECT COUNT(*) FROM chore_activity_logs WHERE choreId != '' AND choreId NOT IN (SELECT id FROM household_chores)"
      )
    } else 0

    val orphanRelLinks = if ("relationship_links" in existingTables && "relationship_people" in existingTables) {
      queryCount(
        sqlite,
        "SELECT COUNT(*) FROM relationship_links WHERE sourceId NOT IN (SELECT id FROM relationship_people) OR targetId NOT IN (SELECT id FROM relationship_people)"
      )
    } else 0

    val orphanRelMilestones = if ("relationship_milestones" in existingTables && "relationship_people" in existingTables) {
      queryCount(
        sqlite,
        "SELECT COUNT(*) FROM relationship_milestones WHERE personId != '' AND personId NOT IN (SELECT id FROM relationship_people)"
      )
    } else 0

    val orphanMaintLogs = if ("maintenance_service_logs" in existingTables && "maintenance_tasks" in existingTables) {
      queryCount(
        sqlite,
        "SELECT COUNT(*) FROM maintenance_service_logs WHERE taskId != '' AND taskId NOT IN (SELECT id FROM maintenance_tasks)"
      )
    } else 0

    var malformedJson = countMalformedJsonArrayRows(sqlite, existingTables)
    if ("sync_queue" in existingTables) {
      malformedJson += countMalformedSyncQueueRows(sqlite)
    }

    val pendingSync = if ("sync_queue" in existingTables) {
      queryCount(sqlite, "SELECT COUNT(*) FROM sync_queue WHERE retry_state != 'FAILED' AND attempt_count < 5")
    } else 0

    val failedSync = if ("sync_queue" in existingTables) {
      queryCount(sqlite, "SELECT COUNT(*) FROM sync_queue WHERE retry_state = 'FAILED' OR attempt_count >= 5")
    } else 0

    val legacyPlaceholders = countStalePlaceholderRecords(sqlite, existingTables)

    DatabaseHealthReport(
      schemaVersion = schemaVersion,
      journalMode = journalMode,
      quickCheckOk = quickCheckOk,
      quickCheckMessage = quickCheck,
      databaseFileName = AppDatabase.DATABASE_NAME,
      dbFileBytes = if (dbFile.exists()) dbFile.length() else 0L,
      walFileBytes = if (walFile.exists()) walFile.length() else 0L,
      shmFileBytes = if (shmFile.exists()) shmFile.length() else 0L,
      legacyFilePresent = legacyFile.exists() && legacyFile.length() > 0L,
      legacyFileBytes = if (legacyFile.exists()) legacyFile.length() else 0L,
      migrationStatus = telemetry.status,
      migrationTimestampMillis = telemetry.timestampMillis,
      migrationMessage = telemetry.message,
      totalRows = counts.values.sum(),
      tableCounts = counts,
      orphanPlannedMealRecipes = orphanRecipes,
      orphanPlannedMealMembers = orphanMembers,
      orphanChoreLogs = orphanChoreLogs,
      orphanRelationshipLinks = orphanRelLinks,
      orphanRelationshipMilestones = orphanRelMilestones,
      orphanMaintenanceLogs = orphanMaintLogs,
      malformedJsonRows = malformedJson,
      pendingSyncOps = pendingSync,
      failedSyncOps = failedSync,
      legacyPlaceholderRecords = legacyPlaceholders,
      auditedAtMillis = System.currentTimeMillis()
    )
  }

  suspend fun repairIntegrity(
    context: Context,
    db: AppDatabase,
    resetFailedSync: Boolean = true
  ): DatabaseRepairSummary = withContext(Dispatchers.IO) {
    AppDatabase.migrateLegacyDatabaseFilesIfNeeded(context)

    var clearedRecipeRefs = 0
    var clearedMemberRefs = 0
    var normalizedChoreLogs = 0
    var prunedRelLinks = 0
    var clearedMilestoneRefs = 0
    var clearedMaintRefs = 0
    var repairedJsonRows = 0
    var normalizedPlaceholders = 0
    var prunedSyncOps = 0
    var resetSyncOps = 0

    db.withTransaction {
      val sqlite = db.openHelper.writableDatabase
      val existingTables = queryExistingTableNames(sqlite)

      if ("planned_meals" in existingTables && "recipes" in existingTables) {
        clearedRecipeRefs = queryCount(
          sqlite,
          "SELECT COUNT(*) FROM planned_meals WHERE recipeId IS NOT NULL AND recipeId != '' AND recipeId NOT IN (SELECT id FROM recipes)"
        )
        if (clearedRecipeRefs > 0) {
          sqlite.execSQL(
            "UPDATE planned_meals SET recipeId = NULL WHERE recipeId IS NOT NULL AND recipeId != '' AND recipeId NOT IN (SELECT id FROM recipes)"
          )
        }
      }

      if ("planned_meals" in existingTables && "family_members" in existingTables) {
        clearedMemberRefs = queryCount(
          sqlite,
          "SELECT COUNT(*) FROM planned_meals WHERE assignedMemberId IS NOT NULL AND assignedMemberId != '' AND assignedMemberId NOT IN (SELECT id FROM family_members)"
        )
        if (clearedMemberRefs > 0) {
          sqlite.execSQL(
            "UPDATE planned_meals SET assignedMemberId = NULL WHERE assignedMemberId IS NOT NULL AND assignedMemberId != '' AND assignedMemberId NOT IN (SELECT id FROM family_members)"
          )
        }
      }

      if ("chore_activity_logs" in existingTables && "household_chores" in existingTables) {
        normalizedChoreLogs = queryCount(
          sqlite,
          "SELECT COUNT(*) FROM chore_activity_logs WHERE choreId != '' AND choreId NOT IN (SELECT id FROM household_chores)"
        )
        if (normalizedChoreLogs > 0) {
          sqlite.execSQL(
            "UPDATE chore_activity_logs SET choreId = '' WHERE choreId != '' AND choreId NOT IN (SELECT id FROM household_chores)"
          )
        }
      }

      if ("relationship_links" in existingTables && "relationship_people" in existingTables) {
        prunedRelLinks = queryCount(
          sqlite,
          "SELECT COUNT(*) FROM relationship_links WHERE sourceId NOT IN (SELECT id FROM relationship_people) OR targetId NOT IN (SELECT id FROM relationship_people)"
        )
        if (prunedRelLinks > 0) {
          sqlite.execSQL(
            "DELETE FROM relationship_links WHERE sourceId NOT IN (SELECT id FROM relationship_people) OR targetId NOT IN (SELECT id FROM relationship_people)"
          )
        }
      }

      if ("relationship_milestones" in existingTables && "relationship_people" in existingTables) {
        clearedMilestoneRefs = queryCount(
          sqlite,
          "SELECT COUNT(*) FROM relationship_milestones WHERE personId != '' AND personId NOT IN (SELECT id FROM relationship_people)"
        )
        if (clearedMilestoneRefs > 0) {
          sqlite.execSQL(
            "UPDATE relationship_milestones SET personId = '' WHERE personId != '' AND personId NOT IN (SELECT id FROM relationship_people)"
          )
        }
      }

      if ("maintenance_service_logs" in existingTables && "maintenance_tasks" in existingTables) {
        clearedMaintRefs = queryCount(
          sqlite,
          "SELECT COUNT(*) FROM maintenance_service_logs WHERE taskId != '' AND taskId NOT IN (SELECT id FROM maintenance_tasks)"
        )
        if (clearedMaintRefs > 0) {
          sqlite.execSQL(
            "UPDATE maintenance_service_logs SET taskId = '' WHERE taskId != '' AND taskId NOT IN (SELECT id FROM maintenance_tasks)"
          )
        }
      }

      repairedJsonRows = repairMalformedJsonArrayRows(sqlite, existingTables)
      normalizedPlaceholders = repairStalePlaceholderRecords(sqlite, existingTables)

      if ("sync_queue" in existingTables) {
        val invalidKeys = findInvalidSyncQueueKeys(sqlite)
        prunedSyncOps = invalidKeys.size
        invalidKeys.forEach { key ->
          sqlite.execSQL("DELETE FROM sync_queue WHERE idempotency_key = ?", arrayOf(key))
        }
        if (resetFailedSync) {
          resetSyncOps = queryCount(
            sqlite,
            "SELECT COUNT(*) FROM sync_queue WHERE retry_state = 'FAILED' OR attempt_count >= 5"
          )
          if (resetSyncOps > 0) {
            sqlite.execSQL(
              "UPDATE sync_queue SET attempt_count = 0, retry_state = 'PENDING', last_error = NULL, updated_at_millis = ? WHERE retry_state = 'FAILED' OR attempt_count >= 5",
              arrayOf(System.currentTimeMillis())
            )
          }
        }
      }
    }

    val checkpointed = runCatching {
      val sqlite = db.openHelper.writableDatabase
      sqlite.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
      true
    }.getOrDefault(false)

    val summary = DatabaseRepairSummary(
      clearedOrphanRecipeRefs = clearedRecipeRefs,
      clearedOrphanMemberRefs = clearedMemberRefs,
      normalizedOrphanChoreLogRefs = normalizedChoreLogs,
      prunedOrphanRelationshipLinks = prunedRelLinks,
      clearedOrphanMilestonePersonRefs = clearedMilestoneRefs,
      clearedOrphanMaintenanceTaskRefs = clearedMaintRefs,
      normalizedMalformedJsonRows = repairedJsonRows,
      normalizedPlaceholderAttributions = normalizedPlaceholders,
      prunedInvalidSyncOps = prunedSyncOps,
      resetFailedSyncOps = resetSyncOps,
      walCheckpointed = checkpointed
    )

    val total = summary.totalRepairs
    val msg = if (total == 0) {
      "Integrity scan completed: database is healthy (0 issues)."
    } else {
      "Repaired $total database issue(s) safely without losing user records."
    }
    summary.copy(summaryMessage = msg)
  }

  private fun queryExistingTableNames(db: SupportSQLiteDatabase): Set<String> {
    val result = HashSet<String>()
    db.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
      while (cursor.moveToNext()) {
        val name = cursor.getString(0)
        if (!name.isNullOrBlank()) result.add(name)
      }
    }
    return result
  }

  private fun queryIntPragma(db: SupportSQLiteDatabase, sql: String): Int {
    return runCatching {
      db.query(sql).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
    }.getOrDefault(0)
  }

  private fun queryStringPragma(db: SupportSQLiteDatabase, sql: String): String {
    return runCatching {
      db.query(sql).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else "" }
    }.getOrDefault("")
  }

  private fun queryCount(db: SupportSQLiteDatabase, sql: String): Int {
    return runCatching {
      db.query(sql).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
    }.getOrDefault(0)
  }

  private fun isValidJsonArray(raw: String?): Boolean {
    if (raw.isNullOrBlank()) return false
    return runCatching {
      JSONArray(raw.trim())
      true
    }.getOrDefault(false)
  }

  private fun isValidJsonObject(raw: String?): Boolean {
    if (raw.isNullOrBlank()) return false
    return runCatching {
      JSONObject(raw.trim())
      true
    }.getOrDefault(false)
  }

  private fun countMalformedJsonArrayRows(
    db: SupportSQLiteDatabase,
    existingTables: Set<String>
  ): Int {
    var count = 0
    for ((table, cols) in jsonArrayColumnsByTable) {
      if (table !in existingTables) continue
      val selectCols = (listOf("id") + cols).joinToString(", ") { "`$it`" }
      db.query("SELECT $selectCols FROM `$table`").use { cursor ->
        while (cursor.moveToNext()) {
          for (i in 1..cols.size) {
            if (!isValidJsonArray(cursor.getString(i))) {
              count++
            }
          }
        }
      }
    }
    return count
  }

  private fun repairMalformedJsonArrayRows(
    db: SupportSQLiteDatabase,
    existingTables: Set<String>
  ): Int {
    var fixed = 0
    for ((table, cols) in jsonArrayColumnsByTable) {
      if (table !in existingTables) continue
      val selectCols = (listOf("id") + cols).joinToString(", ") { "`$it`" }
      val updates = mutableListOf<Triple<String, String, String>>()
      db.query("SELECT $selectCols FROM `$table`").use { cursor ->
        while (cursor.moveToNext()) {
          val rowId = cursor.getString(0) ?: continue
          for ((idx, col) in cols.withIndex()) {
            if (!isValidJsonArray(cursor.getString(idx + 1))) {
              updates.add(Triple(rowId, col, "[]"))
            }
          }
        }
      }
      for ((rowId, col, replacement) in updates) {
        db.execSQL("UPDATE `$table` SET `$col` = ? WHERE id = ?", arrayOf(replacement, rowId))
        fixed++
      }
    }
    return fixed
  }

  private fun countMalformedSyncQueueRows(db: SupportSQLiteDatabase): Int {
    var count = 0
    db.query("SELECT entity_type, entity_id, payload_json FROM sync_queue").use { cursor ->
      while (cursor.moveToNext()) {
        val type = cursor.getString(0).orEmpty()
        val id = cursor.getString(1).orEmpty()
        val payload = cursor.getString(2).orEmpty()
        if (type.isBlank() || id.isBlank() || !isValidJsonObject(payload)) {
          count++
        }
      }
    }
    return count
  }

  private fun findInvalidSyncQueueKeys(db: SupportSQLiteDatabase): List<String> {
    val badKeys = mutableListOf<String>()
    db.query("SELECT idempotency_key, entity_type, entity_id, payload_json FROM sync_queue").use { cursor ->
      while (cursor.moveToNext()) {
        val key = cursor.getString(0) ?: continue
        val type = cursor.getString(1).orEmpty()
        val id = cursor.getString(2).orEmpty()
        val payload = cursor.getString(3).orEmpty()
        if (type.isBlank() || id.isBlank() || !isValidJsonObject(payload)) {
          badKeys.add(key)
        }
      }
    }
    return badKeys
  }

  private data class RosterAttributionTarget(
    val hasNonSampleRoster: Boolean,
    val sarahIsRealMember: Boolean,
    val fallbackMemberId: String,
    val fallbackMemberName: String
  )

  private fun inspectRosterTarget(
    db: SupportSQLiteDatabase,
    existingTables: Set<String>
  ): RosterAttributionTarget? {
    if ("family_members" !in existingTables) return null
    val members = mutableListOf<Pair<String, String>>()
    db.query("SELECT id, name FROM family_members ORDER BY rowid ASC").use { cursor ->
      while (cursor.moveToNext()) {
        members.add(cursor.getString(0).orEmpty() to cursor.getString(1).orEmpty())
      }
    }
    if (members.isEmpty()) return null
    val onlySample = members.all { (id, name) -> id in sampleMemberIds && name in sampleMemberNames }
    val realMember = members.firstOrNull { (id, name) -> id !in sampleMemberIds || name !in sampleMemberNames }
    val sarahIsReal = members.any { (id, name) ->
      id !in sampleMemberIds && name.equals("Sarah", ignoreCase = true)
    }
    return RosterAttributionTarget(
      hasNonSampleRoster = !onlySample,
      sarahIsRealMember = sarahIsReal,
      fallbackMemberId = realMember?.first ?: members.first().first,
      fallbackMemberName = (realMember?.second ?: members.first().second).ifBlank { "Household Member" }
    )
  }

  private fun countStalePlaceholderRecords(
    db: SupportSQLiteDatabase,
    existingTables: Set<String>
  ): Int {
    val target = inspectRosterTarget(db, existingTables) ?: return 0
    if (!target.hasNonSampleRoster || target.sarahIsRealMember) return 0
    var count = 0
    if ("inventory_items" in existingTables) {
      count += queryCount(db, "SELECT COUNT(*) FROM inventory_items WHERE updatedByMemberName = 'Sarah'")
    }
    if ("inventory_movements" in existingTables) {
      count += queryCount(db, "SELECT COUNT(*) FROM inventory_movements WHERE performedByMemberName = 'Sarah'")
    }
    if ("grocery_items" in existingTables) {
      count += queryCount(
        db,
        "SELECT COUNT(*) FROM grocery_items WHERE addedByMemberName = 'Sarah' OR assignedMemberName = 'Sarah' OR purchasedByMemberName = 'Sarah'"
      )
    }
    return count
  }

  private fun repairStalePlaceholderRecords(
    db: SupportSQLiteDatabase,
    existingTables: Set<String>
  ): Int {
    val target = inspectRosterTarget(db, existingTables) ?: return 0
    if (!target.hasNonSampleRoster || target.sarahIsRealMember) return 0
    val safeName = target.fallbackMemberName
    var updated = 0
    if ("inventory_items" in existingTables) {
      val n = queryCount(db, "SELECT COUNT(*) FROM inventory_items WHERE updatedByMemberName = 'Sarah'")
      if (n > 0) {
        db.execSQL("UPDATE inventory_items SET updatedByMemberName = ? WHERE updatedByMemberName = 'Sarah'", arrayOf(safeName))
        updated += n
      }
    }
    if ("inventory_movements" in existingTables) {
      val n = queryCount(db, "SELECT COUNT(*) FROM inventory_movements WHERE performedByMemberName = 'Sarah'")
      if (n > 0) {
        db.execSQL("UPDATE inventory_movements SET performedByMemberName = ? WHERE performedByMemberName = 'Sarah'", arrayOf(safeName))
        updated += n
      }
    }
    if ("grocery_items" in existingTables) {
      val n = queryCount(
        db,
        "SELECT COUNT(*) FROM grocery_items WHERE addedByMemberName = 'Sarah' OR assignedMemberName = 'Sarah' OR purchasedByMemberName = 'Sarah'"
      )
      if (n > 0) {
        db.execSQL("UPDATE grocery_items SET addedByMemberName = ? WHERE addedByMemberName = 'Sarah'", arrayOf(safeName))
        db.execSQL("UPDATE grocery_items SET assignedMemberName = ? WHERE assignedMemberName = 'Sarah'", arrayOf(safeName))
        db.execSQL("UPDATE grocery_items SET purchasedByMemberName = ? WHERE purchasedByMemberName = 'Sarah'", arrayOf(safeName))
        updated += n
      }
    }
    return updated
  }
}
