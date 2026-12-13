package com.example.familyos.data.local

import android.content.Context
import android.net.Uri
import com.example.familyos.model.AppSettings
import com.example.familyos.model.BodyCareLog
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.ChoreActivityLog
import com.example.familyos.model.ChoreReward
import com.example.familyos.model.ChoreSupplyItem
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.FoodWasteRecord
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdNote
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.InventoryMovement
import com.example.familyos.model.MaintenanceServiceLog
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.familyos.model.RelationshipInteractionLog
import com.example.familyos.model.RelationshipLink
import com.example.familyos.model.RelationshipMilestone
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.ReminderSettings
import com.example.familyos.model.WardrobeCapsule
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WishlistItem
import com.example.familyos.domain.suspendRunCatching
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DeviceStorageSummary(
  val databaseBytes: Long = 0L,
  val preferencesBytes: Long = 0L,
  val cacheBytes: Long = 0L,
  val photosBytes: Long = 0L,
  val lastBackupTimestampMillis: Long = 0L
) {
  val totalBytes: Long
    get() = databaseBytes + preferencesBytes + cacheBytes + photosBytes
}

data class HouseholdBackupSnapshot(
  val formatVersion: Int = 2,
  val exportedAtMillis: Long = System.currentTimeMillis(),
  val householdName: String = "FamilyOS Home",
  val appSettings: AppSettings = AppSettings(),
  val reminderSettings: ReminderSettings = ReminderSettings(),
  val foodBudget: FoodBudget = FoodBudget(),
  val recipes: List<Recipe> = emptyList(),
  val plannedMeals: List<PlannedMeal> = emptyList(),
  val familyMembers: List<FamilyMember> = emptyList(),
  val inventory: List<InventoryItem> = emptyList(),
  val inventoryMovements: List<InventoryMovement> = emptyList(),
  val groceryItems: List<GroceryItem> = emptyList(),
  val wasteRecords: List<FoodWasteRecord> = emptyList(),
  val wardrobeItems: List<WardrobeItem> = emptyList(),
  val outfitPlans: List<OutfitPlan> = emptyList(),
  val wardrobeCapsules: List<WardrobeCapsule> = emptyList(),
  val bodyCareRoutines: List<BodyCareRoutine> = emptyList(),
  val bodyCareProducts: List<BodyCareProduct> = emptyList(),
  val bodyCareLogs: List<BodyCareLog> = emptyList(),
  val chores: List<HouseholdChore> = emptyList(),
  val choreSupplies: List<ChoreSupplyItem> = emptyList(),
  val choreRewards: List<ChoreReward> = emptyList(),
  val choreActivityLogs: List<ChoreActivityLog> = emptyList(),
  val relationshipPeople: List<RelationshipPerson> = emptyList(),
  val relationshipLinks: List<RelationshipLink> = emptyList(),
  val relationshipInteractions: List<RelationshipInteractionLog> = emptyList(),
  val relationshipMilestones: List<RelationshipMilestone> = emptyList(),
  val externalContacts: List<ExternalContact> = emptyList(),
  val maintenanceTasks: List<MaintenanceTask> = emptyList(),
  val maintenanceServiceLogs: List<MaintenanceServiceLog> = emptyList(),
  val householdNotes: List<HouseholdNote> = emptyList(),
  val calendarEvents: List<FamilyCalendarEvent> = emptyList(),
  val wishlistItems: List<WishlistItem> = emptyList(),
  val libraryBooks: List<com.example.familyos.model.LibraryBook> = emptyList(),
  val studyAreas: List<com.example.familyos.model.StudyArea> = emptyList(),
  val growthGoals: List<com.example.familyos.model.PersonalGrowthGoal> = emptyList(),
  val studySessions: List<com.example.familyos.model.StudySessionLog> = emptyList(),
  val studyNotes: List<com.example.familyos.model.StudyReflectionNote> = emptyList(),
  val checklists: List<com.example.familyos.model.HouseholdChecklist> = emptyList(),
  val checklistRuns: List<com.example.familyos.model.ChecklistRunLog> = emptyList(),
  val householdGoals: List<com.example.familyos.model.HouseholdGoal> = emptyList(),
  val goalProjects: List<com.example.familyos.model.GoalProject> = emptyList(),
  val projectTasks: List<com.example.familyos.model.ProjectTask> = emptyList(),
  val routines: List<com.example.familyos.model.HouseholdRoutine> = emptyList(),
  val routineRuns: List<com.example.familyos.model.RoutineRunLog> = emptyList(),
  val financeProfiles: List<com.example.familyos.model.FinancialProfile> = emptyList(),
  val financeMoneyLocations: List<com.example.familyos.model.MoneyLocation> = emptyList(),
  val financeRecurringDeposits: List<com.example.familyos.model.RecurringDeposit> = emptyList(),
  val financeAccountTransactions: List<com.example.familyos.model.AccountTransaction> = emptyList(),
  val financeRecurringExpenses: List<com.example.familyos.model.RecurringExpense> = emptyList(),
  val financeCreditCards: List<com.example.familyos.model.CreditCardAccount> = emptyList(),
  val financeMilestones: List<com.example.familyos.model.CoupleMilestone> = emptyList(),
  val financeWishlistItems: List<com.example.familyos.model.FinanceWishlistItem> = emptyList(),
  val financeGoalInstallments: List<com.example.familyos.model.GoalInstallment> = emptyList(),
  val financeReminders: List<com.example.familyos.model.ScheduledFinanceReminder> = emptyList(),
  val financeMonthlyCheckIns: List<com.example.familyos.model.MonthlyCheckIn> = emptyList(),
  val homeBankAccounts: List<com.example.familyos.model.HomeBankAccount> = emptyList(),
  val homeBankTransferRequests: List<com.example.familyos.model.HomeBankTransferRequest> = emptyList(),
  val homeBankTransactions: List<com.example.familyos.model.HomeBankTransaction> = emptyList(),
  val homeBankRules: List<com.example.familyos.model.HomeBankRule> = emptyList(),
  val financeAccessMembers: List<com.example.familyos.model.FinanceAccessMember> = emptyList(),
  val financeGovernanceRules: com.example.familyos.model.FinanceGovernanceRules? = null
)

object StorageBackupManager {

  private val moshi: Moshi by lazy {
    Moshi.Builder()
      .addLast(KotlinJsonAdapterFactory())
      .build()
  }

  private val backupAdapter by lazy {
    moshi.adapter(HouseholdBackupSnapshot::class.java).indent("  ")
  }

  fun serializeSnapshot(snapshot: HouseholdBackupSnapshot): String {
    return backupAdapter.toJson(snapshot)
  }

  fun deserializeSnapshot(json: String): HouseholdBackupSnapshot? {
    return runCatching {
      backupAdapter.fromJson(json)
    }.getOrNull()
  }

  fun suggestedBackupFilename(householdName: String): String {
    val sanitized = householdName.lowercase(Locale.US)
      .replace(Regex("[^a-z0-9]+"), "_")
      .trim('_')
      .ifBlank { "familyos_household" }
    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    return "${sanitized}_backup_$stamp.json"
  }

  fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1.0) return "$bytes B"
    val mb = kb / 1024.0
    if (mb < 1.0) return String.format(Locale.US, "%.1f KB", kb)
    val gb = mb / 1024.0
    if (gb < 1.0) return String.format(Locale.US, "%.2f MB", mb)
    return String.format(Locale.US, "%.2f GB", gb)
  }

  fun formatBackupTimestamp(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return "Never exported yet"
    val fmt = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.US)
    return fmt.format(Date(timestampMillis))
  }

  suspend fun auditDeviceStorage(
    context: Context,
    lastBackupTimestampMillis: Long = 0L
  ): DeviceStorageSummary = withContext(Dispatchers.IO) {
    val dbFile = context.getDatabasePath(AppDatabase.DATABASE_NAME)
    val dbWal = File("${dbFile.path}-wal")
    val dbShm = File("${dbFile.path}-shm")
    val databaseBytes = listOf(dbFile, dbWal, dbShm)
      .filter { it.exists() }
      .sumOf { it.length() }

    val datastoreDir = File(context.filesDir, "datastore")
    val sharedPrefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
    val preferencesBytes = directorySizeBytes(datastoreDir) + directorySizeBytes(sharedPrefsDir)

    val cacheBytes = directorySizeBytes(context.cacheDir) +
      directorySizeBytes(context.codeCacheDir) +
      (context.externalCacheDir?.let { directorySizeBytes(it) } ?: 0L)

    val photosDir = File(context.filesDir, "inventory_photos")
    val otherFilesBytes = context.filesDir.listFiles()
      ?.filter { it.name != "datastore" && it.name != "inventory_photos" }
      ?.sumOf { if (it.isDirectory) directorySizeBytes(it) else it.length() }
      ?: 0L
    val photosBytes = directorySizeBytes(photosDir) + otherFilesBytes

    DeviceStorageSummary(
      databaseBytes = databaseBytes,
      preferencesBytes = preferencesBytes,
      cacheBytes = cacheBytes,
      photosBytes = photosBytes,
      lastBackupTimestampMillis = lastBackupTimestampMillis
    )
  }

  suspend fun clearAppCache(
    context: Context,
    lastBackupTimestampMillis: Long = 0L
  ): Pair<Long, DeviceStorageSummary> = withContext(Dispatchers.IO) {
    val beforeSummary = auditDeviceStorage(context, lastBackupTimestampMillis)
    deleteChildrenRecursively(context.cacheDir)
    deleteChildrenRecursively(context.codeCacheDir)
    context.externalCacheDir?.let { deleteChildrenRecursively(it) }
    val afterSummary = auditDeviceStorage(context, lastBackupTimestampMillis)
    val reclaimed = (beforeSummary.cacheBytes - afterSummary.cacheBytes).coerceAtLeast(0L)
    reclaimed to afterSummary
  }

  suspend fun writeBackupToUri(
    context: Context,
    uri: Uri,
    snapshot: HouseholdBackupSnapshot
  ): Result<String> = withContext(Dispatchers.IO) {
    suspendRunCatching {
      val json = serializeSnapshot(snapshot)
      context.contentResolver.openOutputStream(uri)?.use { stream ->
        stream.write(json.toByteArray(Charsets.UTF_8))
        stream.flush()
      } ?: throw IllegalStateException("Unable to open destination file stream.")
      json
    }
  }

  suspend fun readBackupFromUri(
    context: Context,
    uri: Uri
  ): Result<HouseholdBackupSnapshot> = withContext(Dispatchers.IO) {
    suspendRunCatching {
      val json = context.contentResolver.openInputStream(uri)?.use { stream ->
        stream.bufferedReader(Charsets.UTF_8).readText()
      } ?: throw IllegalStateException("Unable to read selected backup file.")
      deserializeSnapshot(json)
        ?: throw IllegalArgumentException("Selected file is not a valid FamilyOS backup JSON.")
    }
  }

  private fun directorySizeBytes(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    if (dir.isFile) return dir.length()
    var total = 0L
    dir.listFiles()?.forEach { child ->
      total += if (child.isDirectory) directorySizeBytes(child) else child.length()
    }
    return total
  }

  private fun deleteChildrenRecursively(dir: File?) {
    if (dir == null || !dir.exists()) return
    dir.listFiles()?.forEach { child ->
      if (child.isDirectory) {
        deleteChildrenRecursively(child)
      }
      runCatching { child.delete() }
    }
  }
}
