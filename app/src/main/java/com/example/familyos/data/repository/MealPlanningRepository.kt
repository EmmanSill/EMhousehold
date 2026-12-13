package com.example.familyos.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.familyos.data.local.AdminAuditLogEntity
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.local.DatabaseHealthAuditor
import com.example.familyos.data.local.DatabaseHealthReport
import com.example.familyos.data.local.DatabaseRepairSummary
import com.example.familyos.data.local.HouseholdActivityEventEntity
import com.example.familyos.data.local.HouseholdBackupSnapshot
import com.example.familyos.data.local.SyncQueueEntity
import com.example.familyos.data.local.toDomain
import com.example.familyos.data.local.toEntity
import com.example.familyos.data.local.toModel
import com.example.familyos.domain.ChecklistEngine
import com.example.familyos.domain.ChoreEngine
import com.example.familyos.domain.GroceryCalculator
import com.example.familyos.domain.LocalAccountSummary
import com.example.familyos.domain.RoutineEngine
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.AdminAuditLogEntry
import com.example.familyos.model.BodyCareLog
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.ChecklistRunLog
import com.example.familyos.model.ChoreActivityLog
import com.example.familyos.model.ChoreReward
import com.example.familyos.model.ChoreSupplyItem
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodWasteRecord
import com.example.familyos.model.GoalProject
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdActivityEvent
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdGoal
import com.example.familyos.model.HouseholdNote
import com.example.familyos.model.HouseholdRoutine
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.InventoryMovement
import com.example.familyos.model.LibraryBook
import com.example.familyos.model.MaintenanceServiceLog
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MealBoardCardStyle
import com.example.familyos.model.NotificationActionStatus
import com.example.familyos.model.NotificationInboxRecord
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.PersonalGrowthGoal
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.RelationshipInteractionLog
import com.example.familyos.model.RelationshipLink
import com.example.familyos.model.RelationshipMilestone
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.RelationshipSyncStatus
import com.example.familyos.model.ResettableSpace
import com.example.familyos.model.RoutineRunLog
import com.example.familyos.model.StudyArea
import com.example.familyos.model.StudyReflectionNote
import com.example.familyos.model.StudySessionLog
import com.example.familyos.model.SyncQueueDeduplicator
import com.example.familyos.model.WardrobeCapsule
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WishlistItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

class MealPlanningRepository(
  internal val database: AppDatabase,
  internal val appContext: Context? = null
) {

  constructor(context: Context) : this(AppDatabase.getDatabase(context), context.applicationContext)

  internal val recipeDao = database.recipeDao()
  internal val plannedMealDao = database.plannedMealDao()
  internal val familyMemberDao = database.familyMemberDao()
  internal val inventoryDao = database.inventoryDao()
  internal val groceryDao = database.groceryDao()
  internal val wasteDao = database.wasteDao()
  internal val syncQueueDao = database.syncQueueDao()
  internal val choreDao = database.choreDao()
  internal val wardrobeBodyCareDao = database.wardrobeBodyCareDao()
  internal val notificationRecordDao = database.notificationRecordDao()
  internal val wishlistDao = database.wishlistDao()
  internal val householdSuiteDao = database.householdSuiteDao()
  internal val relationshipDao = database.relationshipDao()
  internal val libraryGrowthDao = database.libraryGrowthDao()
  internal val adminAuditDao = database.adminAuditDao()
  internal val checklistDao = database.checklistDao()
  internal val goalProjectDao = database.goalProjectDao()
  internal val routineDao = database.routineDao()
  internal val financeDao = database.financeDao()
  internal val initMutex = Mutex()

  internal fun buildSyncPayloadJson(vararg fields: Pair<String, Any?>): String {
    val obj = JSONObject()
    for ((key, value) in fields) {
      if (value != null) {
        obj.put(key, value)
      }
    }
    return obj.toString()
  }

  internal suspend fun enqueueLocalSyncMutation(
    entityType: String,
    entityId: String,
    operationType: String,
    payloadJson: String
  ) {
    val key = "${entityType.lowercase(Locale.US)}_${entityId}_${operationType.lowercase(Locale.US)}_${UUID.randomUUID()}"
    syncQueueDao.insertSyncOperation(
      SyncQueueEntity(
        idempotencyKey = key,
        entityType = entityType,
        entityId = entityId,
        operationType = operationType,
        payloadJson = payloadJson,
        retryState = "PENDING",
        attemptCount = 0,
        lastError = null
      )
    )
  }

  suspend fun auditDatabaseHealth(context: Context): DatabaseHealthReport =
    DatabaseHealthAuditor.audit(context, database)

  suspend fun runDatabaseIntegrityRepair(
    context: Context,
    resetFailedSync: Boolean = true
  ): DatabaseRepairSummary =
    DatabaseHealthAuditor.repairIntegrity(
      context = context,
      db = database,
      resetFailedSync = resetFailedSync
    )

  suspend fun resetAndReplayStuckSyncOps(): Int = withContext(Dispatchers.IO) {
    val allOps = syncQueueDao.observeAllSyncOperations().first()
    val stuckCount = allOps.count { it.retryState == "FAILED" || it.attemptCount >= 5 }
    syncQueueDao.resetFailedOperationsToPending()
    stuckCount
  }

  suspend fun enqueueWorkspaceSettingsSync() = withContext(Dispatchers.IO) {
    enqueueLocalSyncMutation(
      entityType = "WORKSPACE_SETTINGS",
      entityId = "settings",
      operationType = "UPSERT",
      payloadJson = buildSyncPayloadJson("id" to "settings")
    )
  }

  suspend fun enqueuePermissionsPolicySync() = withContext(Dispatchers.IO) {
    enqueueLocalSyncMutation(
      entityType = "PERMISSIONS_POLICY",
      entityId = "permissions",
      operationType = "UPSERT",
      payloadJson = buildSyncPayloadJson("id" to "permissions")
    )
  }

  suspend fun clearQueuedOperationsForEntity(entityType: String, entityId: String) = withContext(Dispatchers.IO) {
    syncQueueDao.deleteByEntity(entityType, entityId)
  }

  suspend fun resetFailedSyncOperations() = withContext(Dispatchers.IO) {
    syncQueueDao.resetFailedOperationsToPending()
  }

  suspend fun clearAllQueuedSyncOperations() = withContext(Dispatchers.IO) {
    syncQueueDao.clearAllSyncOperations()
  }

  /**
   * Non-destructive last-edit-wins merge helper:
   * Protects any local entities with unsynced outbound operations in `sync_queue`
   * so stale cloud snapshots never overwrite or resurrect offline edits.
   */
  internal suspend fun <T> mergeCloudWithPendingLocal(
    entityType: String,
    cloudEntities: List<T>,
    localEntities: List<T>,
    idSelector: (T) -> String
  ): List<T> {
    val pendingOps = syncQueueDao.getOperationsForEntityType(entityType)
    if (pendingOps.isEmpty()) return cloudEntities.sortedBy(idSelector)

    val latestOpById = SyncQueueDeduplicator
      .deduplicateChronologically(pendingOps)
      .associate { it.effectiveOperation.entityId to it.effectiveOperation.operationType.uppercase() }

    val localById = localEntities.associateBy(idSelector)
    val merged = LinkedHashMap<String, T>()

    for (cloudItem in cloudEntities) {
      val id = idSelector(cloudItem)
      when (latestOpById[id]) {
        "DELETE" -> Unit
        "UPSERT" -> merged[id] = localById[id] ?: cloudItem
        else -> merged[id] = cloudItem
      }
    }

    for ((entityId, opType) in latestOpById) {
      if (opType != "DELETE" && entityId !in merged) {
        localById[entityId]?.let { merged[entityId] = it }
      }
    }

    return merged.values.sortedBy(idSelector)
  }

  // --- Reactive Room Streams ---

  val allRecipes: Flow<List<Recipe>> = recipeDao.getAllRecipes().map { list -> list.map { it.toModel() } }
  val allPlannedMeals: Flow<List<PlannedMeal>> = plannedMealDao.getAllPlannedMeals().map { list -> list.map { it.toModel() } }
  val allInventory: Flow<List<InventoryItem>> = inventoryDao.getAllInventory().map { list -> list.map { it.toModel() } }
  val allGroceryItems: Flow<List<GroceryItem>> = groceryDao.getAllGroceryItems().map { list -> list.map { it.toModel() } }
  val allMembers: Flow<List<FamilyMember>> = familyMemberDao.getAllMembers().map { list -> list.map { it.toModel() } }
  val allWasteRecords: Flow<List<FoodWasteRecord>> = wasteDao.getAllWasteRecords().map { list -> list.map { it.toModel() } }
  val allMovements: Flow<List<InventoryMovement>> = inventoryDao.getAllMovements().map { list -> list.map { it.toModel() } }
  val allChores: Flow<List<HouseholdChore>> = choreDao.getAllChores().map { list -> list.map { it.toModel() } }
  val allChoreRewards: Flow<List<ChoreReward>> = choreDao.getAllRewards().map { list -> list.map { it.toModel() } }
  val allChoreLogs: Flow<List<ChoreActivityLog>> = choreDao.getAllLogs().map { list -> list.map { it.toModel() } }
  val allChoreSupplies: Flow<List<ChoreSupplyItem>> = choreDao.getAllSupplies().map { list -> list.map { it.toModel() } }
  val allWardrobeItems: Flow<List<WardrobeItem>> = wardrobeBodyCareDao.getAllWardrobeItems().map { list -> list.map { it.toModel() } }
  val allOutfitPlans: Flow<List<OutfitPlan>> = wardrobeBodyCareDao.getAllOutfitPlans().map { list -> list.map { it.toModel() } }
  val allWardrobeCapsules: Flow<List<WardrobeCapsule>> = wardrobeBodyCareDao.getAllWardrobeCapsules().map { list -> list.map { it.toModel() } }
  val allBodyCareRoutines: Flow<List<BodyCareRoutine>> = wardrobeBodyCareDao.getAllBodyCareRoutines().map { list -> list.map { it.toModel() } }
  val allBodyCareProducts: Flow<List<BodyCareProduct>> = wardrobeBodyCareDao.getAllBodyCareProducts().map { list -> list.map { it.toModel() } }
  val allBodyCareLogs: Flow<List<BodyCareLog>> = wardrobeBodyCareDao.getAllBodyCareLogs().map { list -> list.map { it.toModel() } }
  val allLibraryBooks: Flow<List<LibraryBook>> = libraryGrowthDao.getAllLibraryBooks().map { list -> list.map { it.toModel() } }
  val allStudyAreas: Flow<List<StudyArea>> = libraryGrowthDao.getAllStudyAreas().map { list -> list.map { it.toModel() } }
  val allGrowthGoals: Flow<List<PersonalGrowthGoal>> = libraryGrowthDao.getAllGrowthGoals().map { list -> list.map { it.toModel() } }
  val allStudySessions: Flow<List<StudySessionLog>> = libraryGrowthDao.getAllStudySessions().map { list -> list.map { it.toModel() } }
  val allStudyNotes: Flow<List<StudyReflectionNote>> = libraryGrowthDao.getAllStudyNotes().map { list -> list.map { it.toModel() } }
  val allNotificationRecords: Flow<List<NotificationInboxRecord>> = notificationRecordDao.observeAllRecords().map { list -> list.map { it.toModel() } }
  val unreadNotificationCount: Flow<Int> = notificationRecordDao.observeUnreadCount()
  val allWishlistItems: Flow<List<WishlistItem>> = wishlistDao.observeAllWishlistItems().map { list -> list.map { it.toModel() } }
  val allMaintenanceTasks: Flow<List<MaintenanceTask>> = householdSuiteDao.observeMaintenanceTasks().map { list -> list.map { it.toModel() } }
  val allMaintenanceServiceLogs: Flow<List<MaintenanceServiceLog>> = householdSuiteDao.observeMaintenanceServiceLogs().map { list -> list.map { it.toModel() } }
  val allHouseholdNotes: Flow<List<HouseholdNote>> = householdSuiteDao.observeHouseholdNotes().map { list -> list.map { it.toModel() } }
  val allCalendarEvents: Flow<List<FamilyCalendarEvent>> = householdSuiteDao.observeCalendarEvents().map { list -> list.map { it.toModel() } }
  val allRelationshipPeople: Flow<List<RelationshipPerson>> = relationshipDao.observeActivePeople().map { list -> list.map { it.toModel() } }
  val allRelationshipLinks: Flow<List<RelationshipLink>> = relationshipDao.observeActiveLinks().map { list -> list.map { it.toModel() } }
  val allRelationshipInteractions: Flow<List<RelationshipInteractionLog>> = relationshipDao.observeActiveInteractions().map { list -> list.map { it.toModel() } }
  val allRelationshipMilestones: Flow<List<RelationshipMilestone>> = relationshipDao.observeActiveMilestones().map { list -> list.map { it.toModel() } }
  val allExternalContacts: Flow<List<ExternalContact>> = relationshipDao.observeActiveExternalContacts().map { list -> list.map { it.toModel() } }
  val allLocalAccounts: Flow<List<LocalAccountSummary>> = householdSuiteDao.observeLocalAccounts().map { list -> list.map { it.toSummary() } }
  val allLocalActivityEvents: Flow<List<HouseholdActivityEvent>> = householdSuiteDao.observeActivityEvents().map { list ->
    list.map {
      HouseholdActivityEvent(
        id = it.id,
        userId = it.userId,
        householdId = it.householdId,
        actorName = it.actorName,
        entityCategory = ActivityCategory.entries.firstOrNull { cat -> cat.name == it.entityCategory } ?: ActivityCategory.HOUSEHOLD,
        actionType = ActivityAction.entries.firstOrNull { act -> act.name == it.actionType } ?: ActivityAction.UPDATED,
        summary = it.summary,
        deepLinkUri = it.deepLinkUri,
        timestampMillis = it.timestampMillis
      )
    }
  }
  val adminAuditLogs: Flow<List<AdminAuditLogEntry>> = adminAuditDao.observeAuditLogs().map { rows -> rows.map { it.toDomainModel() } }
  val checklists: Flow<List<HouseholdChecklist>> = checklistDao.observeAllChecklists().map { rows -> rows.map { it.toDomain() } }
  val checklistRuns: Flow<List<ChecklistRunLog>> = checklistDao.observeAllRuns().map { rows -> rows.map { it.toDomain() } }
  val householdGoals: Flow<List<HouseholdGoal>> = goalProjectDao.observeAllGoals().map { rows -> rows.map { it.toDomain() } }
  val goalProjects: Flow<List<GoalProject>> = goalProjectDao.observeAllProjects().map { rows -> rows.map { it.toDomain() } }
  val projectTasks: Flow<List<ProjectTask>> = goalProjectDao.observeAllTasks().map { rows -> rows.map { it.toDomain() } }
  val routines: Flow<List<HouseholdRoutine>> = routineDao.observeAllRoutines().map { rows -> rows.map { it.toDomain() } }
  val routineRuns: Flow<List<RoutineRunLog>> = routineDao.observeAllRuns().map { rows -> rows.map { it.toDomain() } }

  val offlineRecipeCount: Flow<Int> = recipeDao.observeRecipeCount()
  val offlinePlannedMealCount: Flow<Int> = plannedMealDao.observePlannedMealCount()
  val allSyncOperations: Flow<List<SyncQueueEntity>> = syncQueueDao.observeAllSyncOperations()
  val pendingOfflineSyncCount: Flow<Int> = syncQueueDao.observePendingSyncCount()

  fun observeRecipesByCategory(category: RecipeCategory): Flow<List<Recipe>> =
    recipeDao.getRecipesByCategory(category.name).map { list -> list.map { it.toModel() } }

  fun observeFavoriteRecipes(): Flow<List<Recipe>> =
    recipeDao.getFavoriteRecipes().map { list -> list.map { it.toModel() } }

  fun searchOfflineRecipes(query: String): Flow<List<Recipe>> =
    recipeDao.searchRecipes(query.trim()).map { list -> list.map { it.toModel() } }

  fun observeMealsForDate(dateString: String): Flow<List<PlannedMeal>> =
    plannedMealDao.getMealsForDate(dateString).map { list -> list.map { it.toModel() } }

  fun observeMealsForDateRange(startDate: String, endDate: String): Flow<List<PlannedMeal>> =
    plannedMealDao.getMealsForDateRange(startDate, endDate).map { list -> list.map { it.toModel() } }

  suspend fun getRecipeById(id: String): Recipe? = withContext(Dispatchers.IO) { recipeDao.getRecipeById(id)?.toModel() }
  suspend fun getPlannedMealById(id: String): PlannedMeal? = withContext(Dispatchers.IO) { plannedMealDao.getMealById(id)?.toModel() }
  suspend fun getChoreById(id: String): HouseholdChore? = withContext(Dispatchers.IO) { choreDao.getChoreById(id)?.toModel() }

  // --- Seeding, Backup, Reset & Wipe ---

  suspend fun initializeSeedDataIfNeeded() = performInitializeSeedDataIfNeeded()
  suspend fun restoreStarterSeedData() = performRestoreStarterSeedData()
  suspend fun applyDefaultCardStyleToAllRecipes(style: MealBoardCardStyle): List<Recipe> = performApplyDefaultCardStyleToAllRecipes(style)
  suspend fun clearMovementHistory() = withContext(Dispatchers.IO) { inventoryDao.clearAllMovements() }
  suspend fun wipeAllUserData() = performWipeAllUserData()
  suspend fun wipeSpacesData(spaces: Set<ResettableSpace>, wipeMemberProfiles: Boolean = false) = performWipeSpacesData(spaces, wipeMemberProfiles)
  suspend fun restoreFromBackupSnapshot(snapshot: HouseholdBackupSnapshot) = performRestoreFromBackupSnapshot(snapshot)
  suspend fun resetAllFamilyDataToCleanDefault(signedInPrimaryMember: FamilyMember? = null) = performResetAllFamilyDataToCleanDefault(signedInPrimaryMember)

  // --- Snapshot Getters ---

  suspend fun getCurrentRecipesSnapshot(): List<Recipe> = withContext(Dispatchers.IO) { recipeDao.getAllRecipesRaw().map { it.toModel() } }
  suspend fun getCurrentPlannedMealsSnapshot(): List<PlannedMeal> = withContext(Dispatchers.IO) { plannedMealDao.getAllPlannedMeals().first().map { it.toModel() } }
  suspend fun getCurrentInventorySnapshot(): List<InventoryItem> = withContext(Dispatchers.IO) { inventoryDao.getAllInventory().first().map { it.toModel() } }
  suspend fun getCurrentMovementsSnapshot(): List<InventoryMovement> = withContext(Dispatchers.IO) { inventoryDao.getAllMovements().first().map { it.toModel() } }
  suspend fun getCurrentGroceriesSnapshot(): List<GroceryItem> = withContext(Dispatchers.IO) { groceryDao.getAllGroceryItems().first().map { it.toModel() } }
  suspend fun getCurrentWasteSnapshot(): List<FoodWasteRecord> = withContext(Dispatchers.IO) { wasteDao.getAllWasteRecords().first().map { it.toModel() } }
  suspend fun getCurrentChoresSnapshot(): List<HouseholdChore> = withContext(Dispatchers.IO) { choreDao.getAllChoresOnce().map { it.toModel() } }
  suspend fun getCurrentChoreRewardsSnapshot(): List<ChoreReward> = withContext(Dispatchers.IO) { choreDao.getAllRewardsOnce().map { it.toModel() } }
  suspend fun getCurrentChoreLogsSnapshot(): List<ChoreActivityLog> = withContext(Dispatchers.IO) { choreDao.getAllLogsOnce().map { it.toModel() } }
  suspend fun getCurrentChoreSuppliesSnapshot(): List<ChoreSupplyItem> = withContext(Dispatchers.IO) { choreDao.getAllSuppliesOnce().map { it.toModel() } }
  suspend fun getCurrentWardrobeItemsSnapshot(): List<WardrobeItem> = withContext(Dispatchers.IO) { wardrobeBodyCareDao.getAllWardrobeItemsOnce().map { it.toModel() } }
  suspend fun getCurrentOutfitPlansSnapshot(): List<OutfitPlan> = withContext(Dispatchers.IO) { wardrobeBodyCareDao.getAllOutfitPlansOnce().map { it.toModel() } }
  suspend fun getCurrentWardrobeCapsulesSnapshot(): List<WardrobeCapsule> = withContext(Dispatchers.IO) { wardrobeBodyCareDao.getAllWardrobeCapsulesOnce().map { it.toModel() } }
  suspend fun getCurrentBodyCareRoutinesSnapshot(): List<BodyCareRoutine> = withContext(Dispatchers.IO) { wardrobeBodyCareDao.getAllBodyCareRoutinesOnce().map { it.toModel() } }
  suspend fun getCurrentBodyCareProductsSnapshot(): List<BodyCareProduct> = withContext(Dispatchers.IO) { wardrobeBodyCareDao.getAllBodyCareProductsOnce().map { it.toModel() } }
  suspend fun getCurrentBodyCareLogsSnapshot(): List<BodyCareLog> = withContext(Dispatchers.IO) { wardrobeBodyCareDao.getAllBodyCareLogsOnce().map { it.toModel() } }
  suspend fun getCurrentMembersSnapshot(): List<FamilyMember> = withContext(Dispatchers.IO) { familyMemberDao.getAllMembers().first().map { it.toModel() } }
  suspend fun getCurrentWishlistItemsSnapshot(): List<WishlistItem> = withContext(Dispatchers.IO) { wishlistDao.getAllWishlistItemsOnce().map { it.toModel() } }
  suspend fun getCurrentMaintenanceTasksSnapshot(): List<MaintenanceTask> = withContext(Dispatchers.IO) { householdSuiteDao.getAllMaintenanceTasksOnce().map { it.toModel() } }
  suspend fun getCurrentMaintenanceServiceLogsSnapshot(): List<MaintenanceServiceLog> = withContext(Dispatchers.IO) { householdSuiteDao.getAllMaintenanceServiceLogsOnce().map { it.toModel() } }
  suspend fun getCurrentHouseholdNotesSnapshot(): List<HouseholdNote> = withContext(Dispatchers.IO) { householdSuiteDao.getAllHouseholdNotesOnce().map { it.toModel() } }
  suspend fun getCurrentCalendarEventsSnapshot(): List<FamilyCalendarEvent> = withContext(Dispatchers.IO) { householdSuiteDao.getAllCalendarEventsOnce().map { it.toModel() } }
  suspend fun getCurrentRelationshipPeopleSnapshot(): List<RelationshipPerson> = withContext(Dispatchers.IO) { relationshipDao.getAllPeopleRawOnce().map { it.toModel() } }
  suspend fun getCurrentRelationshipLinksSnapshot(): List<RelationshipLink> = withContext(Dispatchers.IO) { relationshipDao.getAllLinksRawOnce().map { it.toModel() } }
  suspend fun getCurrentRelationshipInteractionsSnapshot(): List<RelationshipInteractionLog> = withContext(Dispatchers.IO) { relationshipDao.getAllInteractionsRawOnce().map { it.toModel() } }
  suspend fun getCurrentRelationshipMilestonesSnapshot(): List<RelationshipMilestone> = withContext(Dispatchers.IO) { relationshipDao.getAllMilestonesRawOnce().map { it.toModel() } }
  suspend fun getCurrentExternalContactsSnapshot(): List<ExternalContact> = withContext(Dispatchers.IO) { relationshipDao.getAllExternalContactsRawOnce().map { it.toModel() } }
  suspend fun getCurrentLibraryBooksSnapshot(): List<LibraryBook> = withContext(Dispatchers.IO) { libraryGrowthDao.getAllLibraryBooksOnce().map { it.toModel() } }
  suspend fun getCurrentStudyAreasSnapshot(): List<StudyArea> = withContext(Dispatchers.IO) { libraryGrowthDao.getAllStudyAreasOnce().map { it.toModel() } }
  suspend fun getCurrentGrowthGoalsSnapshot(): List<PersonalGrowthGoal> = withContext(Dispatchers.IO) { libraryGrowthDao.getAllGrowthGoalsOnce().map { it.toModel() } }
  suspend fun getCurrentStudySessionsSnapshot(): List<StudySessionLog> = withContext(Dispatchers.IO) { libraryGrowthDao.getAllStudySessionsOnce().map { it.toModel() } }
  suspend fun getCurrentStudyNotesSnapshot(): List<StudyReflectionNote> = withContext(Dispatchers.IO) { libraryGrowthDao.getAllStudyNotesOnce().map { it.toModel() } }
  suspend fun getCurrentChecklistsSnapshot(): List<HouseholdChecklist> = withContext(Dispatchers.IO) { checklistDao.getAllChecklistsOnce().map { it.toDomain() } }
  suspend fun getCurrentChecklistRunsSnapshot(): List<ChecklistRunLog> = withContext(Dispatchers.IO) { checklistDao.getAllRunsOnce().map { it.toDomain() } }
  suspend fun getCurrentGoalsSnapshot(): List<HouseholdGoal> = withContext(Dispatchers.IO) { goalProjectDao.getAllGoalsOnce().map { it.toDomain() } }
  suspend fun getCurrentGoalProjectsSnapshot(): List<GoalProject> = withContext(Dispatchers.IO) { goalProjectDao.getAllProjectsOnce().map { it.toDomain() } }
  suspend fun getCurrentProjectTasksSnapshot(): List<ProjectTask> = withContext(Dispatchers.IO) { goalProjectDao.getAllTasksOnce().map { it.toDomain() } }
  suspend fun getCurrentRoutinesSnapshot(): List<HouseholdRoutine> = withContext(Dispatchers.IO) { routineDao.getAllRoutinesOnce().map { it.toDomain() } }
  suspend fun getCurrentRoutineRunsSnapshot(): List<RoutineRunLog> = withContext(Dispatchers.IO) { routineDao.getAllRunsOnce().map { it.toDomain() } }

  // --- Cloud Snapshot Reconciliation ---

  suspend fun applyCloudRecipesSnapshot(cloudRecipes: List<Recipe>): Boolean = performApplyCloudRecipesSnapshot(cloudRecipes)
  suspend fun applyCloudMemberProfilesSnapshot(cloudProfiles: List<FamilyMember>): Boolean = performApplyCloudMemberProfilesSnapshot(cloudProfiles)

  suspend fun applyCloudMealsSnapshot(cloudMeals: List<PlannedMeal>): Boolean =
    reconcileCloudEntitySnapshot("PLANNED_MEAL", cloudMeals.map { it.toEntity() }, { plannedMealDao.getAllPlannedMeals().first() }, { plannedMealDao.deleteAllMeals() }, { plannedMealDao.insertMeals(it) }, { it.id })

  suspend fun applyCloudInventorySnapshot(cloudItems: List<InventoryItem>): Boolean =
    reconcileCloudEntitySnapshot("INVENTORY_ITEM", cloudItems.map { it.toEntity() }, { inventoryDao.getAllInventory().first() }, { inventoryDao.deleteAllInventory() }, { inventoryDao.insertItems(it) }, { it.id })

  suspend fun applyCloudMovementsSnapshot(cloudMovements: List<InventoryMovement>): Boolean =
    reconcileCloudEntitySnapshot("INVENTORY_MOVEMENT", cloudMovements.map { it.toEntity() }, { inventoryDao.getAllMovements().first() }, { inventoryDao.clearAllMovements() }, { inventoryDao.insertMovements(it) }, { it.id })

  suspend fun applyCloudGroceriesSnapshot(cloudGroceries: List<GroceryItem>): Boolean =
    reconcileCloudEntitySnapshot("GROCERY_ITEM", cloudGroceries.map { it.toEntity() }, { groceryDao.getAllGroceryItems().first() }, { groceryDao.deleteAllGroceries() }, { groceryDao.insertItems(it) }, { it.id })

  suspend fun applyCloudWasteSnapshot(cloudWaste: List<FoodWasteRecord>): Boolean =
    reconcileCloudEntitySnapshot("FOOD_WASTE", cloudWaste.map { it.toEntity() }, { wasteDao.getAllWasteRecords().first() }, { wasteDao.deleteAllWasteRecords() }, { wasteDao.insertRecords(it) }, { it.id })

  suspend fun applyCloudChoresSnapshot(cloudChores: List<HouseholdChore>): Boolean =
    reconcileCloudEntitySnapshot("HOUSEHOLD_CHORE", cloudChores.map { it.toEntity() }, { choreDao.getAllChoresOnce() }, { choreDao.deleteAllChores() }, { choreDao.insertChores(it) }, { it.id })

  suspend fun applyCloudChoreRewardsSnapshot(cloudRewards: List<ChoreReward>): Boolean =
    reconcileCloudEntitySnapshot("CHORE_REWARD", cloudRewards.map { it.toEntity() }, { choreDao.getAllRewardsOnce() }, { choreDao.deleteAllRewards() }, { choreDao.insertRewards(it) }, { it.id })

  suspend fun applyCloudChoreLogsSnapshot(cloudLogs: List<ChoreActivityLog>): Boolean =
    reconcileCloudEntitySnapshot("CHORE_LOG", cloudLogs.map { it.toEntity() }, { choreDao.getAllLogsOnce() }, { choreDao.deleteAllLogs() }, { choreDao.insertLogs(it) }, { it.id })

  suspend fun applyCloudChoreSuppliesSnapshot(cloudSupplies: List<ChoreSupplyItem>): Boolean =
    reconcileCloudEntitySnapshot("CHORE_SUPPLY", cloudSupplies.map { it.toEntity() }, { choreDao.getAllSuppliesOnce() }, { choreDao.deleteAllSupplies() }, { choreDao.insertSupplies(it) }, { it.id })

  suspend fun applyCloudWardrobeItemsSnapshot(cloudItems: List<WardrobeItem>): Boolean =
    reconcileCloudEntitySnapshot("WARDROBE_ITEM", cloudItems.map { it.toEntity() }, { wardrobeBodyCareDao.getAllWardrobeItemsOnce() }, { wardrobeBodyCareDao.deleteAllWardrobeItems() }, { wardrobeBodyCareDao.insertWardrobeItems(it) }, { it.id })

  suspend fun applyCloudOutfitPlansSnapshot(cloudOutfits: List<OutfitPlan>): Boolean =
    reconcileCloudEntitySnapshot("WARDROBE_OUTFIT", cloudOutfits.map { it.toEntity() }, { wardrobeBodyCareDao.getAllOutfitPlansOnce() }, { wardrobeBodyCareDao.deleteAllOutfitPlans() }, { wardrobeBodyCareDao.insertOutfitPlans(it) }, { it.id })

  suspend fun applyCloudWardrobeCapsulesSnapshot(cloudCapsules: List<WardrobeCapsule>): Boolean =
    reconcileCloudEntitySnapshot("WARDROBE_CAPSULE", cloudCapsules.map { it.toEntity() }, { wardrobeBodyCareDao.getAllWardrobeCapsulesOnce() }, { wardrobeBodyCareDao.deleteAllWardrobeCapsules() }, { wardrobeBodyCareDao.insertWardrobeCapsules(it) }, { it.id })

  suspend fun applyCloudBodyCareRoutinesSnapshot(cloudRoutines: List<BodyCareRoutine>): Boolean =
    reconcileCloudEntitySnapshot("BODY_ROUTINE", cloudRoutines.map { it.toEntity() }, { wardrobeBodyCareDao.getAllBodyCareRoutinesOnce() }, { wardrobeBodyCareDao.deleteAllBodyCareRoutines() }, { wardrobeBodyCareDao.insertBodyCareRoutines(it) }, { it.id })

  suspend fun applyCloudBodyCareProductsSnapshot(cloudProducts: List<BodyCareProduct>): Boolean =
    reconcileCloudEntitySnapshot("BODY_PRODUCT", cloudProducts.map { it.toEntity() }, { wardrobeBodyCareDao.getAllBodyCareProductsOnce() }, { wardrobeBodyCareDao.deleteAllBodyCareProducts() }, { wardrobeBodyCareDao.insertBodyCareProducts(it) }, { it.id })

  suspend fun applyCloudBodyCareLogsSnapshot(cloudLogs: List<BodyCareLog>): Boolean =
    reconcileCloudEntitySnapshot("BODY_LOG", cloudLogs.map { it.toEntity() }, { wardrobeBodyCareDao.getAllBodyCareLogsOnce() }, { wardrobeBodyCareDao.deleteAllBodyCareLogs() }, { wardrobeBodyCareDao.insertBodyCareLogs(it) }, { it.id })

  suspend fun applyCloudWishlistItemsSnapshot(cloudItems: List<WishlistItem>): Boolean =
    reconcileCloudEntitySnapshot("WISHLIST_ITEM", cloudItems.map { it.toEntity() }, { wishlistDao.getAllWishlistItemsOnce() }, { wishlistDao.deleteAllWishlistItems() }, { wishlistDao.insertWishlistItems(it) }, { it.id })

  suspend fun applyCloudMaintenanceTasksSnapshot(cloudItems: List<MaintenanceTask>): Boolean =
    reconcileCloudEntitySnapshot("MAINTENANCE_TASK", cloudItems.map { it.toEntity() }, { householdSuiteDao.getAllMaintenanceTasksOnce() }, { householdSuiteDao.clearMaintenanceTasks() }, { householdSuiteDao.upsertMaintenanceTasks(it) }, { it.id })

  suspend fun applyCloudMaintenanceServiceLogsSnapshot(cloudItems: List<MaintenanceServiceLog>): Boolean =
    reconcileCloudEntitySnapshot("MAINTENANCE_SERVICE_LOG", cloudItems.map { it.toEntity() }, { householdSuiteDao.getAllMaintenanceServiceLogsOnce() }, { householdSuiteDao.clearMaintenanceServiceLogs() }, { householdSuiteDao.upsertMaintenanceServiceLogs(it) }, { it.id })

  suspend fun applyCloudHouseholdNotesSnapshot(cloudItems: List<HouseholdNote>): Boolean =
    reconcileCloudEntitySnapshot("HOUSEHOLD_NOTE", cloudItems.map { it.toEntity() }, { householdSuiteDao.getAllHouseholdNotesOnce() }, { householdSuiteDao.clearHouseholdNotes() }, { householdSuiteDao.upsertHouseholdNotes(it) }, { it.id })

  suspend fun applyCloudCalendarEventsSnapshot(cloudItems: List<FamilyCalendarEvent>): Boolean =
    reconcileCloudEntitySnapshot("CALENDAR_EVENT", cloudItems.map { it.toEntity() }, { householdSuiteDao.getAllCalendarEventsOnce() }, { householdSuiteDao.clearCalendarEvents() }, { householdSuiteDao.upsertCalendarEvents(it) }, { it.id })

  suspend fun applyCloudRelationshipPeopleSnapshot(cloudItems: List<RelationshipPerson>): Boolean =
    reconcileCloudEntitySnapshot("RELATIONSHIP_PERSON", cloudItems.map { it.copy(syncStatus = RelationshipSyncStatus.SYNCED).toEntity() }, { relationshipDao.getAllPeopleRawOnce() }, { relationshipDao.clearPeople() }, { relationshipDao.upsertPeople(it) }, { it.id })

  suspend fun applyCloudRelationshipLinksSnapshot(cloudItems: List<RelationshipLink>): Boolean =
    reconcileCloudEntitySnapshot("RELATIONSHIP_LINK", cloudItems.map { it.copy(syncStatus = RelationshipSyncStatus.SYNCED).toEntity() }, { relationshipDao.getAllLinksRawOnce() }, { relationshipDao.clearLinks() }, { relationshipDao.upsertLinks(it) }, { it.id })

  suspend fun applyCloudRelationshipInteractionsSnapshot(cloudItems: List<RelationshipInteractionLog>): Boolean =
    reconcileCloudEntitySnapshot("RELATIONSHIP_INTERACTION", cloudItems.map { it.copy(syncStatus = RelationshipSyncStatus.SYNCED).toEntity() }, { relationshipDao.getAllInteractionsRawOnce() }, { relationshipDao.clearInteractions() }, { relationshipDao.upsertInteractions(it) }, { it.id })

  suspend fun applyCloudRelationshipMilestonesSnapshot(cloudItems: List<RelationshipMilestone>): Boolean =
    reconcileCloudEntitySnapshot("RELATIONSHIP_MILESTONE", cloudItems.map { it.copy(syncStatus = RelationshipSyncStatus.SYNCED).toEntity() }, { relationshipDao.getAllMilestonesRawOnce() }, { relationshipDao.clearMilestones() }, { relationshipDao.upsertMilestones(it) }, { it.id })

  suspend fun applyCloudExternalContactsSnapshot(cloudItems: List<ExternalContact>): Boolean =
    reconcileCloudEntitySnapshot("EXTERNAL_CONTACT", cloudItems.map { it.copy(syncStatus = RelationshipSyncStatus.SYNCED).toEntity() }, { relationshipDao.getAllExternalContactsRawOnce() }, { relationshipDao.clearExternalContacts() }, { relationshipDao.upsertExternalContacts(it) }, { it.id })

  suspend fun applyCloudLibraryBooksSnapshot(cloudBooks: List<LibraryBook>): Boolean =
    reconcileCloudEntitySnapshot("LIBRARY_BOOK", cloudBooks.map { it.toEntity() }, { libraryGrowthDao.getAllLibraryBooksOnce() }, { libraryGrowthDao.deleteAllLibraryBooks() }, { libraryGrowthDao.insertLibraryBooks(it) }, { it.id })

  suspend fun applyCloudStudyAreasSnapshot(cloudAreas: List<StudyArea>): Boolean =
    reconcileCloudEntitySnapshot("STUDY_AREA", cloudAreas.map { it.toEntity() }, { libraryGrowthDao.getAllStudyAreasOnce() }, { libraryGrowthDao.deleteAllStudyAreas() }, { libraryGrowthDao.insertStudyAreas(it) }, { it.id })

  suspend fun applyCloudGrowthGoalsSnapshot(cloudGoals: List<PersonalGrowthGoal>): Boolean =
    reconcileCloudEntitySnapshot("GROWTH_GOAL", cloudGoals.map { it.toEntity() }, { libraryGrowthDao.getAllGrowthGoalsOnce() }, { libraryGrowthDao.deleteAllGrowthGoals() }, { libraryGrowthDao.insertGrowthGoals(it) }, { it.id })

  suspend fun applyCloudStudySessionsSnapshot(cloudSessions: List<StudySessionLog>): Boolean =
    reconcileCloudEntitySnapshot("STUDY_SESSION", cloudSessions.map { it.toEntity() }, { libraryGrowthDao.getAllStudySessionsOnce() }, { libraryGrowthDao.deleteAllStudySessions() }, { libraryGrowthDao.insertStudySessions(it) }, { it.id })

  suspend fun applyCloudStudyNotesSnapshot(cloudNotes: List<StudyReflectionNote>): Boolean =
    reconcileCloudEntitySnapshot("STUDY_NOTE", cloudNotes.map { it.toEntity() }, { libraryGrowthDao.getAllStudyNotesOnce() }, { libraryGrowthDao.deleteAllStudyNotes() }, { libraryGrowthDao.insertStudyNotes(it) }, { it.id })

  suspend fun applyCloudChecklistsSnapshot(cloudChecklists: List<HouseholdChecklist>): Boolean =
    reconcileCloudEntitySnapshot("CHECKLIST", cloudChecklists.map { it.toEntity() }, { checklistDao.getAllChecklistsOnce() }, { checklistDao.clearAllChecklists() }, { checklistDao.upsertChecklists(it) }, { it.id })

  suspend fun applyCloudChecklistRunsSnapshot(cloudRuns: List<ChecklistRunLog>): Boolean =
    reconcileCloudEntitySnapshot("CHECKLIST_RUN", cloudRuns.map { it.toEntity() }, { checklistDao.getAllRunsOnce() }, { checklistDao.clearAllRuns() }, { checklistDao.upsertRuns(it) }, { it.id })

  suspend fun applyCloudGoalsSnapshot(cloudGoals: List<HouseholdGoal>): Boolean =
    reconcileCloudEntitySnapshot("HOUSEHOLD_GOAL", cloudGoals.map { it.toEntity() }, { goalProjectDao.getAllGoalsOnce() }, { goalProjectDao.clearAllGoals() }, { goalProjectDao.upsertGoals(it) }, { it.id })

  suspend fun applyCloudGoalProjectsSnapshot(cloudProjects: List<GoalProject>): Boolean =
    reconcileCloudEntitySnapshot("GOAL_PROJECT", cloudProjects.map { it.toEntity() }, { goalProjectDao.getAllProjectsOnce() }, { goalProjectDao.clearAllProjects() }, { goalProjectDao.upsertProjects(it) }, { it.id })

  suspend fun applyCloudProjectTasksSnapshot(cloudTasks: List<ProjectTask>): Boolean =
    reconcileCloudEntitySnapshot("PROJECT_TASK", cloudTasks.map { it.toEntity() }, { goalProjectDao.getAllTasksOnce() }, { goalProjectDao.clearAllTasks() }, { goalProjectDao.upsertTasks(it) }, { it.id })

  suspend fun applyCloudRoutinesSnapshot(cloudRoutines: List<HouseholdRoutine>): Boolean =
    reconcileCloudEntitySnapshot("HOUSEHOLD_ROUTINE", cloudRoutines.map { it.toEntity() }, { routineDao.getAllRoutinesOnce() }, { routineDao.clearAllRoutines() }, { routineDao.upsertRoutines(it) }, { it.id })

  suspend fun applyCloudRoutineRunsSnapshot(cloudRuns: List<RoutineRunLog>): Boolean =
    reconcileCloudEntitySnapshot("ROUTINE_RUN", cloudRuns.map { it.toEntity() }, { routineDao.getAllRunsOnce() }, { routineDao.clearAllRuns() }, { routineDao.upsertRuns(it) }, { it.id })

  suspend fun applyCloudAdminAuditLogsSnapshot(cloudLogs: List<AdminAuditLogEntry>): Boolean = withContext(Dispatchers.IO) {
    val existing = adminAuditDao.getAuditLogsOnce()
    val mergedById = LinkedHashMap<String, AdminAuditLogEntity>()
    existing.forEach { mergedById[it.id] = it }
    cloudLogs.forEach { mergedById[it.id] = it.toEntity() }
    val merged = mergedById.values.sortedByDescending { it.timestampMillis }.take(250)
    if (existing.sortedByDescending { it.timestampMillis } == merged) return@withContext false
    database.withTransaction {
      adminAuditDao.clearAllAuditLogs()
      if (merged.isNotEmpty()) adminAuditDao.insertAuditLogs(merged)
    }
    true
  }

  // --- Chores, Rewards & Supplies ---

  suspend fun seedStarterChoresAndRewardsIfEmpty(
    members: List<FamilyMember>,
    creatorName: String
  ): Pair<List<HouseholdChore>, List<ChoreReward>> = withContext(Dispatchers.IO) {
    val seededChores = mutableListOf<HouseholdChore>()
    val seededRewards = mutableListOf<ChoreReward>()
    database.withTransaction {
      if (choreDao.getAllChoresOnce().isEmpty()) {
        val starters = ChoreEngine.starterChores(members)
        choreDao.insertChores(starters.map { it.toEntity() })
        seededChores.addAll(starters)
      }
      if (choreDao.getAllRewardsOnce().isEmpty()) {
        val rewards = ChoreEngine.starterRewards(creatorName)
        choreDao.insertRewards(rewards.map { it.toEntity() })
        seededRewards.addAll(rewards)
      }
      if (choreDao.getAllSuppliesOnce().isEmpty()) {
        choreDao.insertSupplies(ChoreEngine.starterSupplies().map { it.toEntity() })
      }
    }
    seededChores to seededRewards
  }

  suspend fun saveChore(chore: HouseholdChore) = withContext(Dispatchers.IO) {
    database.withTransaction {
      choreDao.insertChore(chore.toEntity())
      enqueueLocalSyncMutation("HOUSEHOLD_CHORE", chore.id, "UPSERT", buildSyncPayloadJson("id" to chore.id, "title" to chore.title, "status" to chore.status.name))
    }
  }

  suspend fun saveChores(chores: List<HouseholdChore>) = withContext(Dispatchers.IO) {
    if (chores.isEmpty()) return@withContext
    database.withTransaction {
      choreDao.insertChores(chores.map { it.toEntity() })
      for (chore in chores) {
        enqueueLocalSyncMutation("HOUSEHOLD_CHORE", chore.id, "UPSERT", buildSyncPayloadJson("id" to chore.id, "title" to chore.title, "status" to chore.status.name))
      }
    }
  }

  suspend fun deleteChore(choreId: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      choreDao.deleteChore(choreId)
      enqueueLocalSyncMutation("HOUSEHOLD_CHORE", choreId, "DELETE", buildSyncPayloadJson("id" to choreId))
    }
  }

  suspend fun saveChoreReward(reward: ChoreReward) = withContext(Dispatchers.IO) {
    database.withTransaction {
      choreDao.insertReward(reward.toEntity())
      enqueueLocalSyncMutation("CHORE_REWARD", reward.id, "UPSERT", buildSyncPayloadJson("id" to reward.id, "title" to reward.title, "pointCost" to reward.pointCost))
    }
  }

  suspend fun deleteChoreReward(rewardId: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      choreDao.deleteReward(rewardId)
      enqueueLocalSyncMutation("CHORE_REWARD", rewardId, "DELETE", buildSyncPayloadJson("id" to rewardId))
    }
  }

  suspend fun deleteChoresByIds(choreIds: List<String>) = withContext(Dispatchers.IO) {
    if (choreIds.isEmpty()) return@withContext
    database.withTransaction {
      choreIds.distinct().forEach { id ->
        choreDao.deleteChore(id)
        enqueueLocalSyncMutation("HOUSEHOLD_CHORE", id, "DELETE", buildSyncPayloadJson("id" to id))
      }
    }
  }

  suspend fun addChoreLog(log: ChoreActivityLog) = withContext(Dispatchers.IO) {
    database.withTransaction {
      choreDao.insertLog(log.toEntity())
      enqueueLocalSyncMutation("CHORE_LOG", log.id, "UPSERT", buildSyncPayloadJson("id" to log.id, "memberId" to log.memberId, "pointsDelta" to log.pointsDelta))
    }
  }

  suspend fun addChoreLogs(logs: List<ChoreActivityLog>) = withContext(Dispatchers.IO) {
    if (logs.isEmpty()) return@withContext
    database.withTransaction {
      choreDao.insertLogs(logs.map { it.toEntity() })
      for (log in logs) {
        enqueueLocalSyncMutation("CHORE_LOG", log.id, "UPSERT", buildSyncPayloadJson("id" to log.id, "memberId" to log.memberId, "pointsDelta" to log.pointsDelta))
      }
    }
  }

  suspend fun deleteChoreLogsByIds(logIds: List<String>) = withContext(Dispatchers.IO) {
    val cleanIds = logIds.filter { it.isNotBlank() }.distinct()
    if (cleanIds.isEmpty()) return@withContext
    database.withTransaction {
      choreDao.deleteLogsByIds(cleanIds)
      for (logId in cleanIds) {
        enqueueLocalSyncMutation("CHORE_LOG", logId, "DELETE", buildSyncPayloadJson("id" to logId))
      }
    }
  }

  suspend fun saveChoreSupply(supply: ChoreSupplyItem) = performSaveChoreSupply(supply)

  suspend fun saveChoreSupplies(supplies: List<ChoreSupplyItem>) = withContext(Dispatchers.IO) {
    if (supplies.isEmpty()) return@withContext
    database.withTransaction {
      choreDao.insertSupplies(supplies.map { it.toEntity() })
      for (supply in supplies) {
        enqueueLocalSyncMutation("CHORE_SUPPLY", supply.id, "UPSERT", buildSyncPayloadJson("id" to supply.id, "name" to supply.name, "stockLevel" to supply.stockLevel.name))
      }
    }
  }

  suspend fun deleteChoreSupply(supplyId: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      choreDao.deleteSupply(supplyId)
      enqueueLocalSyncMutation("CHORE_SUPPLY", supplyId, "DELETE", buildSyncPayloadJson("id" to supplyId))
    }
  }

  // --- Wardrobe & Body Care ---

  suspend fun seedStarterWardrobeAndBodyCareIfEmpty(members: List<FamilyMember>, creatorUid: String) =
    performSeedStarterWardrobeAndBodyCareIfEmpty(members, creatorUid)

  suspend fun saveWardrobeItem(item: WardrobeItem) = performSaveWardrobeItem(item)

  suspend fun saveWardrobeItems(items: List<WardrobeItem>) = withContext(Dispatchers.IO) {
    if (items.isEmpty()) return@withContext
    database.withTransaction {
      wardrobeBodyCareDao.insertWardrobeItems(items.map { it.toEntity() })
      for (item in items) {
        enqueueLocalSyncMutation("WARDROBE_ITEM", item.id, "UPSERT", buildSyncPayloadJson("id" to item.id, "name" to item.name, "status" to item.status.name))
      }
    }
  }

  suspend fun deleteWardrobeItem(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      wardrobeBodyCareDao.deleteWardrobeItem(id)
      enqueueLocalSyncMutation("WARDROBE_ITEM", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  suspend fun saveOutfitPlan(outfit: OutfitPlan) = withContext(Dispatchers.IO) {
    database.withTransaction {
      wardrobeBodyCareDao.insertOutfitPlan(outfit.toEntity())
      enqueueLocalSyncMutation("WARDROBE_OUTFIT", outfit.id, "UPSERT", buildSyncPayloadJson("id" to outfit.id, "title" to outfit.title, "dateString" to outfit.dateString))
    }
  }

  suspend fun deleteOutfitPlan(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      wardrobeBodyCareDao.deleteOutfitPlan(id)
      enqueueLocalSyncMutation("WARDROBE_OUTFIT", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  suspend fun saveWardrobeCapsule(capsule: WardrobeCapsule) = withContext(Dispatchers.IO) {
    database.withTransaction {
      wardrobeBodyCareDao.insertWardrobeCapsule(capsule.toEntity())
      enqueueLocalSyncMutation("WARDROBE_CAPSULE", capsule.id, "UPSERT", buildSyncPayloadJson("id" to capsule.id, "title" to capsule.title))
    }
  }

  suspend fun deleteWardrobeCapsule(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      wardrobeBodyCareDao.deleteWardrobeCapsule(id)
      enqueueLocalSyncMutation("WARDROBE_CAPSULE", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  suspend fun saveBodyCareRoutine(routine: BodyCareRoutine) = withContext(Dispatchers.IO) {
    database.withTransaction {
      wardrobeBodyCareDao.insertBodyCareRoutine(routine.toEntity())
      enqueueLocalSyncMutation("BODY_ROUTINE", routine.id, "UPSERT", buildSyncPayloadJson("id" to routine.id, "title" to routine.title, "streakDays" to routine.streakDays))
    }
  }

  suspend fun deleteBodyCareRoutine(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      wardrobeBodyCareDao.deleteBodyCareRoutine(id)
      enqueueLocalSyncMutation("BODY_ROUTINE", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  suspend fun saveBodyCareProduct(product: BodyCareProduct) = performSaveBodyCareProduct(product)

  suspend fun deleteBodyCareProduct(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      wardrobeBodyCareDao.deleteBodyCareProduct(id)
      enqueueLocalSyncMutation("BODY_PRODUCT", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  suspend fun addBodyCareLog(log: BodyCareLog) = withContext(Dispatchers.IO) {
    database.withTransaction {
      wardrobeBodyCareDao.insertBodyCareLog(log.toEntity())
      enqueueLocalSyncMutation("BODY_LOG", log.id, "UPSERT", buildSyncPayloadJson("id" to log.id, "routineId" to log.routineId, "dateString" to log.dateString))
    }
  }

  suspend fun deleteBodyCareLog(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      wardrobeBodyCareDao.deleteBodyCareLog(id)
      enqueueLocalSyncMutation("BODY_LOG", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  // --- Meals, Recipes, Inventory, Groceries & Waste ---

  suspend fun savePlannedMeal(meal: PlannedMeal) = withContext(Dispatchers.IO) {
    database.withTransaction {
      plannedMealDao.insertMeal(meal.toEntity())
      enqueueLocalSyncMutation("PLANNED_MEAL", meal.id, "UPSERT", buildSyncPayloadJson("id" to meal.id, "dateString" to meal.dateString, "mealType" to meal.mealType.name, "recipeId" to meal.recipeId.orEmpty(), "servings" to meal.servings, "prepStatus" to meal.prepStatus.name))
    }
  }

  suspend fun swapPlannedMeals(mealA: PlannedMeal, mealB: PlannedMeal) = withContext(Dispatchers.IO) {
    val updatedA = mealA.copy(dateString = mealB.dateString, mealType = mealB.mealType)
    val updatedB = mealB.copy(dateString = mealA.dateString, mealType = mealA.mealType)
    database.withTransaction {
      plannedMealDao.insertMeals(listOf(updatedA.toEntity(), updatedB.toEntity()))
      enqueueLocalSyncMutation("PLANNED_MEAL", updatedA.id, "UPSERT", buildSyncPayloadJson("id" to updatedA.id, "dateString" to updatedA.dateString, "mealType" to updatedA.mealType.name, "recipeId" to updatedA.recipeId.orEmpty(), "servings" to updatedA.servings))
      enqueueLocalSyncMutation("PLANNED_MEAL", updatedB.id, "UPSERT", buildSyncPayloadJson("id" to updatedB.id, "dateString" to updatedB.dateString, "mealType" to updatedB.mealType.name, "recipeId" to updatedB.recipeId.orEmpty(), "servings" to updatedB.servings))
    }
  }

  suspend fun deletePlannedMeal(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      plannedMealDao.deleteMeal(id)
      enqueueLocalSyncMutation("PLANNED_MEAL", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  suspend fun updateMealPrepStatus(mealId: String, status: PrepStatus) = withContext(Dispatchers.IO) {
    database.withTransaction {
      val match = plannedMealDao.getMealById(mealId)
      if (match != null) {
        plannedMealDao.updateMeal(match.copy(prepStatus = status.name))
        enqueueLocalSyncMutation("PLANNED_MEAL", mealId, "UPSERT", buildSyncPayloadJson("id" to mealId, "prepStatus" to status.name))
      }
    }
  }

  suspend fun markMealServedAndDeductInventory(meal: PlannedMeal, recipe: Recipe?) =
    performMarkMealServedAndDeductInventory(meal, recipe)

  suspend fun saveRecipe(recipe: Recipe) = withContext(Dispatchers.IO) {
    database.withTransaction {
      recipeDao.insertRecipe(recipe.toEntity())
      enqueueLocalSyncMutation("RECIPE", recipe.id, "UPSERT", buildSyncPayloadJson("id" to recipe.id, "title" to recipe.title, "category" to recipe.category.name))
    }
  }

  suspend fun deleteRecipe(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      recipeDao.deleteRecipe(id)
      enqueueLocalSyncMutation("RECIPE", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  suspend fun toggleFavorite(recipeId: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      val current = recipeDao.getRecipeById(recipeId)
      if (current != null) {
        val toggled = !current.isFavorite
        recipeDao.updateRecipe(current.copy(isFavorite = toggled))
        enqueueLocalSyncMutation("RECIPE", recipeId, "UPSERT", buildSyncPayloadJson("id" to recipeId, "isFavorite" to toggled))
      }
    }
  }

  suspend fun saveInventoryItem(item: InventoryItem) = performSaveInventoryItem(item)
  suspend fun deleteInventoryItem(id: String) = performDeleteInventoryItem(id)

  suspend fun saveGroceryItem(item: GroceryItem) = withContext(Dispatchers.IO) {
    groceryDao.insertItem(item.toEntity())
    enqueueLocalSyncMutation("GROCERY_ITEM", item.id, "UPSERT", buildSyncPayloadJson("id" to item.id, "name" to item.name, "quantity" to item.quantity, "isPurchased" to item.isPurchased))
  }

  suspend fun toggleGroceryPurchased(itemId: String, purchasedByMemberName: String = "Household Member"): GroceryItem? = withContext(Dispatchers.IO) {
    val items = groceryDao.getAllGroceryItems().first()
    val match = items.find { it.id == itemId } ?: return@withContext null
    val nextPurchased = !match.isPurchased
    val updatedEntity = match.copy(isPurchased = nextPurchased, purchasedByMemberName = if (nextPurchased) purchasedByMemberName else "")
    groceryDao.updateItem(updatedEntity)
    enqueueLocalSyncMutation("GROCERY_ITEM", updatedEntity.id, "UPSERT", buildSyncPayloadJson("id" to updatedEntity.id, "isPurchased" to nextPurchased))
    updatedEntity.toModel()
  }

  suspend fun setAllGroceryItemsPurchased(purchased: Boolean, purchasedByMemberName: String = "Household Member"): List<GroceryItem> = withContext(Dispatchers.IO) {
    groceryDao.getAllGroceryItems().first().map { entity ->
      val updated = entity.copy(isPurchased = purchased, purchasedByMemberName = if (purchased) purchasedByMemberName else "")
      groceryDao.updateItem(updated)
      enqueueLocalSyncMutation("GROCERY_ITEM", updated.id, "UPSERT", buildSyncPayloadJson("id" to updated.id, "isPurchased" to purchased))
      updated.toModel()
    }
  }

  suspend fun assignGroceryItemMember(itemId: String, memberId: String?, memberName: String) = withContext(Dispatchers.IO) {
    val match = groceryDao.getAllGroceryItems().first().find { it.id == itemId } ?: return@withContext
    groceryDao.updateItem(match.copy(assignedMemberId = memberId, assignedMemberName = memberName))
    enqueueLocalSyncMutation("GROCERY_ITEM", match.id, "UPSERT", buildSyncPayloadJson("id" to match.id, "assignedMemberName" to memberName))
  }

  suspend fun assignGroceryCategoryMember(category: InventoryCategory, memberId: String?, memberName: String) = withContext(Dispatchers.IO) {
    groceryDao.getAllGroceryItems().first().filter { it.category == category.name }.forEach { item ->
      groceryDao.updateItem(item.copy(assignedMemberId = memberId, assignedMemberName = memberName))
      enqueueLocalSyncMutation("GROCERY_ITEM", item.id, "UPSERT", buildSyncPayloadJson("id" to item.id, "assignedMemberName" to memberName))
    }
  }

  suspend fun deleteGroceryItem(id: String) = withContext(Dispatchers.IO) {
    groceryDao.deleteItem(id)
    enqueueLocalSyncMutation("GROCERY_ITEM", id, "DELETE", buildSyncPayloadJson("id" to id))
  }

  suspend fun clearPurchasedGroceryItems(): List<String> = withContext(Dispatchers.IO) {
    val purchasedIds = groceryDao.getAllGroceryItems().first().filter { it.isPurchased }.map { it.id }
    groceryDao.deletePurchased()
    purchasedIds.forEach { id -> enqueueLocalSyncMutation("GROCERY_ITEM", id, "DELETE", buildSyncPayloadJson("id" to id)) }
    purchasedIds
  }

  suspend fun generateGroceryListFromMealPlan(includeLowStockInventory: Boolean = true, addedByMemberName: String = "Household Member") =
    performGenerateGroceryListFromMealPlan(includeLowStockInventory, addedByMemberName)

  suspend fun syncLowAndOutOfStockToGroceryList(addedByMemberName: String = "Household Member"): Int = withContext(Dispatchers.IO) {
    val inventory = inventoryDao.getAllInventory().first().map { it.toModel() }
    val lowItems = GroceryCalculator.buildLowAndOutOfStockGroceryItems(inventory = inventory, addedByMemberName = addedByMemberName)
    if (lowItems.isNotEmpty()) groceryDao.insertItems(lowItems.map { it.toEntity() })
    lowItems.size
  }

  suspend fun completeGroceryTripAndRestock(checkoutAllItems: Boolean = false, buyerName: String = "Household Member"): List<GroceryItem> =
    performCompleteGroceryTripAndRestock(checkoutAllItems, buyerName)

  suspend fun logFoodWaste(record: FoodWasteRecord, deductInventoryItemId: String? = null) =
    performLogFoodWaste(record, deductInventoryItemId)

  // --- Family Members ---

  fun isOnlySampleMembers(members: List<FamilyMember>): Boolean {
    if (members.isEmpty()) return true
    val sampleIds = setOf("mem_1", "mem_2", "mem_3", "mem_4")
    val sampleNames = setOf("Sarah", "Mark", "Chloe", "Leo")
    return members.all { it.id in sampleIds && it.name in sampleNames }
  }

  suspend fun replaceSampleMembersWithRealRoster(
    primaryMember: FamilyMember,
    additionalMembers: List<FamilyMember> = emptyList()
  ) = withContext(Dispatchers.IO) {
    val roster = (listOf(primaryMember) + additionalMembers).distinctBy { it.id }
    database.withTransaction {
      familyMemberDao.deleteAllMembers()
      familyMemberDao.insertMembers(roster.map { it.toEntity() })
      rewriteSampleAttributionsInTransaction(ownerId = primaryMember.id, ownerName = primaryMember.name)
    }
  }

  suspend fun saveFamilyMembersBatch(members: List<FamilyMember>) = withContext(Dispatchers.IO) {
    if (members.isEmpty()) return@withContext
    database.withTransaction { familyMemberDao.insertMembers(members.map { it.toEntity() }) }
  }

  suspend fun saveFamilyMember(member: FamilyMember) = withContext(Dispatchers.IO) {
    familyMemberDao.insertMember(member.toEntity())
    enqueueLocalSyncMutation("FAMILY_MEMBER", member.id, "UPSERT", buildSyncPayloadJson("id" to member.id, "name" to member.name))
  }

  suspend fun deleteFamilyMember(id: String) = withContext(Dispatchers.IO) {
    familyMemberDao.deleteMember(id)
    enqueueLocalSyncMutation("FAMILY_MEMBER", id, "DELETE", buildSyncPayloadJson("id" to id))
  }

  // --- Notification Center Inbox ---

  suspend fun insertNotificationRecord(record: NotificationInboxRecord) = withContext(Dispatchers.IO) {
    notificationRecordDao.insertRecord(record.toEntity())
    notificationRecordDao.trimToLatest(150)
  }

  suspend fun getNotificationRecordById(id: String): NotificationInboxRecord? = withContext(Dispatchers.IO) { notificationRecordDao.getRecordById(id)?.toModel() }
  suspend fun getLatestNotificationByAndroidId(androidNotificationId: Int): NotificationInboxRecord? = withContext(Dispatchers.IO) { notificationRecordDao.getLatestByAndroidNotificationId(androidNotificationId)?.toModel() }
  suspend fun markNotificationRead(id: String) = withContext(Dispatchers.IO) { notificationRecordDao.markRead(id) }
  suspend fun markAllNotificationsRead() = withContext(Dispatchers.IO) { notificationRecordDao.markAllRead() }

  suspend fun updateNotificationActionStatus(
    id: String,
    status: NotificationActionStatus,
    snoozedUntilMillis: Long = 0L,
    markRead: Boolean = true
  ) = withContext(Dispatchers.IO) {
    notificationRecordDao.updateActionStatus(id = id, status = status.name, snoozedUntilMillis = snoozedUntilMillis, markRead = if (markRead) 1 else 0)
  }

  suspend fun deleteNotificationRecord(id: String) = withContext(Dispatchers.IO) { notificationRecordDao.deleteRecord(id) }
  suspend fun deleteReadNotifications() = withContext(Dispatchers.IO) { notificationRecordDao.deleteReadRecords() }
  suspend fun clearAllNotifications() = withContext(Dispatchers.IO) { notificationRecordDao.clearAll() }

  // --- Wishlists, Maintenance, Notes, Calendar ---

  suspend fun saveWishlistItem(item: WishlistItem) = withContext(Dispatchers.IO) {
    database.withTransaction {
      wishlistDao.insertWishlistItem(item.toEntity())
      enqueueLocalSyncMutation("WISHLIST_ITEM", item.id, "UPSERT", buildSyncPayloadJson("id" to item.id, "space" to item.space.name))
    }
  }

  suspend fun deleteWishlistItem(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      wishlistDao.deleteWishlistItem(id)
      enqueueLocalSyncMutation("WISHLIST_ITEM", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  suspend fun saveMaintenanceTask(task: MaintenanceTask) = withContext(Dispatchers.IO) {
    database.withTransaction {
      householdSuiteDao.upsertMaintenanceTask(task.toEntity())
      enqueueLocalSyncMutation("MAINTENANCE_TASK", task.id, "UPSERT", buildSyncPayloadJson("id" to task.id))
    }
  }

  suspend fun deleteMaintenanceTask(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      householdSuiteDao.deleteMaintenanceTask(id)
      enqueueLocalSyncMutation("MAINTENANCE_TASK", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  suspend fun saveMaintenanceServiceLog(log: MaintenanceServiceLog) = withContext(Dispatchers.IO) {
    database.withTransaction {
      householdSuiteDao.upsertMaintenanceServiceLog(log.toEntity())
      enqueueLocalSyncMutation("MAINTENANCE_SERVICE_LOG", log.id, "UPSERT", buildSyncPayloadJson("id" to log.id))
    }
  }

  suspend fun deleteMaintenanceServiceLog(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      householdSuiteDao.deleteMaintenanceServiceLog(id)
      enqueueLocalSyncMutation("MAINTENANCE_SERVICE_LOG", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  suspend fun saveHouseholdNote(note: HouseholdNote) = withContext(Dispatchers.IO) {
    database.withTransaction {
      householdSuiteDao.upsertHouseholdNote(note.toEntity())
      enqueueLocalSyncMutation("HOUSEHOLD_NOTE", note.id, "UPSERT", buildSyncPayloadJson("id" to note.id))
    }
  }

  suspend fun deleteHouseholdNote(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      householdSuiteDao.deleteHouseholdNote(id)
      enqueueLocalSyncMutation("HOUSEHOLD_NOTE", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  suspend fun saveCalendarEvent(event: FamilyCalendarEvent) = withContext(Dispatchers.IO) {
    database.withTransaction {
      householdSuiteDao.upsertCalendarEvent(event.toEntity())
      enqueueLocalSyncMutation("CALENDAR_EVENT", event.id, "UPSERT", buildSyncPayloadJson("id" to event.id))
    }
  }

  suspend fun deleteCalendarEvent(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      householdSuiteDao.deleteCalendarEvent(id)
      enqueueLocalSyncMutation("CALENDAR_EVENT", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  // --- Relationships ---

  suspend fun getRelationshipPersonById(id: String): RelationshipPerson? = withContext(Dispatchers.IO) { relationshipDao.getPersonById(id)?.toModel() }
  suspend fun getExternalContactById(id: String): ExternalContact? = withContext(Dispatchers.IO) { relationshipDao.getExternalContactById(id)?.toModel() }

  suspend fun saveRelationshipPerson(person: RelationshipPerson) = withContext(Dispatchers.IO) {
    val updated = person.copy(updatedAt = System.currentTimeMillis(), syncStatus = RelationshipSyncStatus.PENDING_SYNC)
    database.withTransaction {
      relationshipDao.upsertPerson(updated.toEntity())
      enqueueLocalSyncMutation("RELATIONSHIP_PERSON", updated.id, "UPSERT", buildSyncPayloadJson("id" to updated.id))
    }
  }

  suspend fun saveRelationshipPeopleAndContacts(people: List<RelationshipPerson>, contacts: List<ExternalContact>) =
    performSaveRelationshipPeopleAndContacts(people, contacts)

  suspend fun softDeleteRelationshipPerson(id: String): List<String> = performSoftDeleteRelationshipPerson(id)

  suspend fun saveRelationshipLink(link: RelationshipLink) = withContext(Dispatchers.IO) {
    val updated = link.copy(updatedAt = System.currentTimeMillis(), syncStatus = RelationshipSyncStatus.PENDING_SYNC)
    database.withTransaction {
      relationshipDao.upsertLink(updated.toEntity())
      enqueueLocalSyncMutation("RELATIONSHIP_LINK", updated.id, "UPSERT", buildSyncPayloadJson("id" to updated.id))
    }
  }

  suspend fun softDeleteRelationshipLink(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      relationshipDao.softDeleteLink(id = id, updatedAt = System.currentTimeMillis(), syncStatus = RelationshipSyncStatus.PENDING_SYNC.name)
      enqueueLocalSyncMutation("RELATIONSHIP_LINK", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  suspend fun saveRelationshipInteraction(log: RelationshipInteractionLog) = performSaveRelationshipInteraction(log)

  suspend fun softDeleteRelationshipInteraction(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      relationshipDao.softDeleteInteraction(id = id, updatedAt = System.currentTimeMillis(), syncStatus = RelationshipSyncStatus.PENDING_SYNC.name)
      enqueueLocalSyncMutation("RELATIONSHIP_INTERACTION", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  suspend fun saveRelationshipMilestone(milestone: RelationshipMilestone) = withContext(Dispatchers.IO) {
    val updated = milestone.copy(updatedAt = System.currentTimeMillis(), syncStatus = RelationshipSyncStatus.PENDING_SYNC)
    database.withTransaction {
      relationshipDao.upsertMilestone(updated.toEntity())
      enqueueLocalSyncMutation("RELATIONSHIP_MILESTONE", updated.id, "UPSERT", buildSyncPayloadJson("id" to updated.id))
    }
  }

  suspend fun softDeleteRelationshipMilestone(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      relationshipDao.softDeleteMilestone(id = id, updatedAt = System.currentTimeMillis(), syncStatus = RelationshipSyncStatus.PENDING_SYNC.name)
      enqueueLocalSyncMutation("RELATIONSHIP_MILESTONE", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  suspend fun saveExternalContact(contact: ExternalContact) = withContext(Dispatchers.IO) {
    val updated = contact.copy(updatedAt = System.currentTimeMillis(), syncStatus = RelationshipSyncStatus.PENDING_SYNC)
    database.withTransaction {
      relationshipDao.upsertExternalContact(updated.toEntity())
      enqueueLocalSyncMutation("EXTERNAL_CONTACT", updated.id, "UPSERT", buildSyncPayloadJson("id" to updated.id))
    }
  }

  suspend fun softDeleteExternalContact(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      relationshipDao.softDeleteExternalContact(id = id, updatedAt = System.currentTimeMillis(), syncStatus = RelationshipSyncStatus.PENDING_SYNC.name)
      enqueueLocalSyncMutation("EXTERNAL_CONTACT", id, "DELETE", buildSyncPayloadJson("id" to id))
    }
  }

  // --- Local Auth & Activity Events ---

  suspend fun getLocalAccountById(accountId: String): LocalAccountSummary? = withContext(Dispatchers.IO) {
    householdSuiteDao.getLocalAccountById(accountId)?.toSummary()
  }

  suspend fun getAllLocalAccountsOnce(): List<LocalAccountSummary> = withContext(Dispatchers.IO) {
    householdSuiteDao.getAllLocalAccountsOnce().map { it.toSummary() }
  }

  suspend fun createLocalAccount(
    displayName: String,
    username: String,
    password: String,
    confirmPassword: String,
    role: String = "Member",
    requestedAdmin: Boolean = false,
    allowAdminGrant: Boolean = false,
    avatarPhotoUri: String = ""
  ): Result<LocalAccountSummary> = performCreateLocalAccount(displayName, username, password, confirmPassword, role, requestedAdmin, allowAdminGrant, avatarPhotoUri)

  suspend fun authenticateLocalAccount(username: String, password: String): Result<LocalAccountSummary> =
    performAuthenticateLocalAccount(username, password)

  suspend fun updateLocalAccountAvatar(accountId: String, avatarPhotoUri: String): Result<LocalAccountSummary> =
    performUpdateLocalAccountAvatar(accountId, avatarPhotoUri)

  suspend fun updateFamilyMemberAvatar(memberId: String, avatarPhotoUri: String) = withContext(Dispatchers.IO) {
    val cleanUri = avatarPhotoUri.trim()
    if (memberId.isBlank()) return@withContext
    database.withTransaction {
      familyMemberDao.updateMemberAvatar(memberId, cleanUri)
      householdSuiteDao.getAllLocalAccountsOnce().filter { it.linkedMemberId == memberId }.forEach { acct ->
        householdSuiteDao.updateLocalAccountAvatar(acct.id, cleanUri)
      }
    }
  }

  suspend fun deleteLocalAccount(accountId: String) = withContext(Dispatchers.IO) { householdSuiteDao.deleteLocalAccount(accountId) }

  suspend fun recordLocalActivityEvent(event: HouseholdActivityEvent) = withContext(Dispatchers.IO) {
    database.withTransaction {
      householdSuiteDao.upsertActivityEvent(
        HouseholdActivityEventEntity(
          id = event.id,
          userId = event.userId,
          householdId = event.householdId,
          actorName = event.actorName,
          entityCategory = event.entityCategory.name,
          actionType = event.actionType.name,
          summary = event.summary,
          deepLinkUri = event.deepLinkUri,
          timestampMillis = event.timestampMillis
        )
      )
      householdSuiteDao.trimActivityEvents(120)
    }
  }

  suspend fun clearAllLocalActivityEvents() = withContext(Dispatchers.IO) { householdSuiteDao.clearAllActivityEvents() }

  // --- Home Library, Study Areas & Personal Growth ---

  suspend fun getLibraryBookById(id: String): LibraryBook? = withContext(Dispatchers.IO) { libraryGrowthDao.getLibraryBookById(id)?.toModel() }
  suspend fun getStudyAreaById(id: String): StudyArea? = withContext(Dispatchers.IO) { libraryGrowthDao.getStudyAreaById(id)?.toModel() }
  suspend fun getGrowthGoalById(id: String): PersonalGrowthGoal? = withContext(Dispatchers.IO) { libraryGrowthDao.getGrowthGoalById(id)?.toModel() }
  suspend fun getStudySessionById(id: String): StudySessionLog? = withContext(Dispatchers.IO) { libraryGrowthDao.getStudySessionById(id)?.toModel() }
  suspend fun getStudyNoteById(id: String): StudyReflectionNote? = withContext(Dispatchers.IO) { libraryGrowthDao.getStudyNoteById(id)?.toModel() }

  suspend fun saveLibraryBook(book: LibraryBook) = withContext(Dispatchers.IO) {
    val updated = book.copy(updatedAtEpochMillis = System.currentTimeMillis())
    database.withTransaction {
      libraryGrowthDao.insertLibraryBook(updated.toEntity())
      enqueueLocalSyncMutation("LIBRARY_BOOK", updated.id, "UPSERT", buildSyncPayloadJson("id" to updated.id, "title" to updated.title))
    }
  }

  suspend fun deleteLibraryBook(bookId: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      libraryGrowthDao.deleteLibraryBookById(bookId)
      enqueueLocalSyncMutation("LIBRARY_BOOK", bookId, "DELETE", buildSyncPayloadJson("id" to bookId))
    }
  }

  suspend fun saveStudyArea(area: StudyArea) = withContext(Dispatchers.IO) {
    val updated = area.copy(updatedAtEpochMillis = System.currentTimeMillis())
    database.withTransaction {
      libraryGrowthDao.insertStudyArea(updated.toEntity())
      enqueueLocalSyncMutation("STUDY_AREA", updated.id, "UPSERT", buildSyncPayloadJson("id" to updated.id, "name" to updated.name))
    }
  }

  suspend fun deleteStudyArea(areaId: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      libraryGrowthDao.deleteStudyAreaById(areaId)
      enqueueLocalSyncMutation("STUDY_AREA", areaId, "DELETE", buildSyncPayloadJson("id" to areaId))
    }
  }

  suspend fun saveGrowthGoal(goal: PersonalGrowthGoal) = withContext(Dispatchers.IO) {
    val updated = goal.copy(updatedAtEpochMillis = System.currentTimeMillis())
    database.withTransaction {
      libraryGrowthDao.insertGrowthGoal(updated.toEntity())
      enqueueLocalSyncMutation("GROWTH_GOAL", updated.id, "UPSERT", buildSyncPayloadJson("id" to updated.id, "title" to updated.title))
    }
  }

  suspend fun deleteGrowthGoal(goalId: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      libraryGrowthDao.deleteGrowthGoalById(goalId)
      enqueueLocalSyncMutation("GROWTH_GOAL", goalId, "DELETE", buildSyncPayloadJson("id" to goalId))
    }
  }

  suspend fun saveStudySession(session: StudySessionLog) = withContext(Dispatchers.IO) {
    val updated = session.copy(updatedAtEpochMillis = System.currentTimeMillis())
    database.withTransaction {
      libraryGrowthDao.insertStudySession(updated.toEntity())
      enqueueLocalSyncMutation("STUDY_SESSION", updated.id, "UPSERT", buildSyncPayloadJson("id" to updated.id, "title" to updated.title))
    }
  }

  suspend fun deleteStudySession(sessionId: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      libraryGrowthDao.deleteStudySessionById(sessionId)
      enqueueLocalSyncMutation("STUDY_SESSION", sessionId, "DELETE", buildSyncPayloadJson("id" to sessionId))
    }
  }

  suspend fun saveStudyNote(note: StudyReflectionNote) = withContext(Dispatchers.IO) {
    val updated = note.copy(updatedAtEpochMillis = System.currentTimeMillis())
    database.withTransaction {
      libraryGrowthDao.insertStudyNote(updated.toEntity())
      enqueueLocalSyncMutation("STUDY_NOTE", updated.id, "UPSERT", buildSyncPayloadJson("id" to updated.id, "title" to updated.title))
    }
  }

  suspend fun deleteStudyNote(noteId: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      libraryGrowthDao.deleteStudyNoteById(noteId)
      enqueueLocalSyncMutation("STUDY_NOTE", noteId, "DELETE", buildSyncPayloadJson("id" to noteId))
    }
  }

  // --- Admin Governance Audit Logs ---

  suspend fun saveAdminAuditLog(entry: AdminAuditLogEntry) = withContext(Dispatchers.IO) {
    adminAuditDao.insertAuditLog(entry.toEntity())
  }

  suspend fun clearLocalAdminAuditLogs() = withContext(Dispatchers.IO) { adminAuditDao.clearAllAuditLogs() }

  // --- Unified Checklists, Goals/Projects & Routines ---

  suspend fun seedStarterChecklistsIfEmpty(
    ownerMemberId: String = "",
    ownerMemberName: String = "Family",
    ownerUid: String = ""
  ) = withContext(Dispatchers.IO) {
    if (checklistDao.getAllChecklistsOnce().isEmpty()) {
      val starters = ChecklistEngine.starterChecklists(ownerMemberId, ownerMemberName, ownerUid)
      checklistDao.upsertChecklists(starters.map { it.toEntity() })
    }
  }

  suspend fun saveChecklist(checklist: HouseholdChecklist) = withContext(Dispatchers.IO) {
    val updated = checklist.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      checklistDao.upsertChecklist(updated.toEntity())
      enqueueLocalSyncMutation("CHECKLIST", updated.id, "UPSERT", buildSyncPayloadJson("id" to updated.id, "title" to updated.title))
    }
  }

  suspend fun deleteChecklist(checklistId: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      checklistDao.deleteChecklistById(checklistId)
      enqueueLocalSyncMutation("CHECKLIST", checklistId, "DELETE", buildSyncPayloadJson("id" to checklistId))
    }
  }

  suspend fun saveChecklistRun(run: ChecklistRunLog) = withContext(Dispatchers.IO) {
    database.withTransaction {
      checklistDao.upsertRun(run.toEntity())
      enqueueLocalSyncMutation("CHECKLIST_RUN", run.id, "UPSERT", buildSyncPayloadJson("id" to run.id, "checklistId" to run.checklistId))
    }
  }

  suspend fun clearAllChecklistsAndRuns() = withContext(Dispatchers.IO) {
    database.withTransaction {
      checklistDao.clearAllChecklists()
      checklistDao.clearAllRuns()
    }
  }

  suspend fun saveHouseholdGoal(goal: HouseholdGoal) = withContext(Dispatchers.IO) {
    val updated = goal.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      goalProjectDao.upsertGoal(updated.toEntity())
      enqueueLocalSyncMutation("HOUSEHOLD_GOAL", updated.id, "UPSERT", buildSyncPayloadJson("id" to updated.id, "title" to updated.title))
    }
  }

  suspend fun deleteHouseholdGoal(goalId: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      goalProjectDao.deleteGoalById(goalId)
      enqueueLocalSyncMutation("HOUSEHOLD_GOAL", goalId, "DELETE", buildSyncPayloadJson("id" to goalId))
    }
  }

  suspend fun saveGoalProject(project: GoalProject) = withContext(Dispatchers.IO) {
    val updated = project.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      goalProjectDao.upsertProject(updated.toEntity())
      enqueueLocalSyncMutation("GOAL_PROJECT", updated.id, "UPSERT", buildSyncPayloadJson("id" to updated.id, "title" to updated.title))
    }
  }

  suspend fun deleteGoalProject(projectId: String) = withContext(Dispatchers.IO) {
    val childTasks = goalProjectDao.getAllTasksOnce().filter { it.projectId == projectId }
    database.withTransaction {
      childTasks.forEach { task ->
        goalProjectDao.deleteTaskById(task.id)
        enqueueLocalSyncMutation("PROJECT_TASK", task.id, "DELETE", buildSyncPayloadJson("id" to task.id))
      }
      goalProjectDao.deleteProjectById(projectId)
      enqueueLocalSyncMutation("GOAL_PROJECT", projectId, "DELETE", buildSyncPayloadJson("id" to projectId))
    }
  }

  suspend fun saveProjectTask(task: ProjectTask) = withContext(Dispatchers.IO) {
    val updated = task.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      goalProjectDao.upsertTask(updated.toEntity())
      enqueueLocalSyncMutation("PROJECT_TASK", updated.id, "UPSERT", buildSyncPayloadJson("id" to updated.id, "projectId" to updated.projectId))
    }
  }

  suspend fun deleteProjectTask(taskId: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      goalProjectDao.deleteTaskById(taskId)
      enqueueLocalSyncMutation("PROJECT_TASK", taskId, "DELETE", buildSyncPayloadJson("id" to taskId))
    }
  }

  suspend fun clearAllGoalsProjectsAndTasks() = withContext(Dispatchers.IO) {
    database.withTransaction {
      goalProjectDao.clearAllTasks()
      goalProjectDao.clearAllProjects()
      goalProjectDao.clearAllGoals()
    }
  }

  suspend fun seedStarterRoutinesIfEmpty(
    members: List<FamilyMember> = emptyList(),
    ownerMemberId: String = "",
    ownerMemberName: String = "Family",
    ownerUid: String = ""
  ) = withContext(Dispatchers.IO) {
    if (routineDao.getAllRoutinesOnce().isEmpty()) {
      val starters = RoutineEngine.starterRoutines(members, ownerMemberId, ownerMemberName, ownerUid)
      routineDao.upsertRoutines(starters.map { it.toEntity() })
    }
  }

  suspend fun saveRoutine(routine: HouseholdRoutine) = withContext(Dispatchers.IO) {
    val updated = routine.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      routineDao.upsertRoutine(updated.toEntity())
      enqueueLocalSyncMutation("HOUSEHOLD_ROUTINE", updated.id, "UPSERT", buildSyncPayloadJson("id" to updated.id, "title" to updated.title))
    }
  }

  suspend fun deleteRoutine(routineId: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      routineDao.deleteRoutineById(routineId)
      enqueueLocalSyncMutation("HOUSEHOLD_ROUTINE", routineId, "DELETE", buildSyncPayloadJson("id" to routineId))
    }
  }

  suspend fun saveRoutineRun(run: RoutineRunLog) = withContext(Dispatchers.IO) {
    database.withTransaction {
      routineDao.upsertRun(run.toEntity())
      enqueueLocalSyncMutation("ROUTINE_RUN", run.id, "UPSERT", buildSyncPayloadJson("id" to run.id, "routineId" to run.routineId))
    }
  }

  suspend fun clearAllRoutinesAndRuns() = withContext(Dispatchers.IO) {
    database.withTransaction {
      routineDao.clearAllRoutines()
      routineDao.clearAllRuns()
    }
  }
}
