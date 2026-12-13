package com.example.familyos.data.sync

import android.content.Context
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.local.SettingsStorageManager
import com.example.familyos.data.local.SyncQueueDao
import com.example.familyos.data.remote.SupabaseChoresSuiteDomainPayload
import com.example.familyos.data.remote.SupabaseCloudClient
import com.example.familyos.data.remote.SupabaseFinanceDomainPayload
import com.example.familyos.data.remote.SupabaseKitchenDomainPayload
import com.example.familyos.data.remote.SupabaseLifestyleDomainPayload
import com.example.familyos.data.remote.SupabaseMediaSyncManager
import com.example.familyos.data.remote.SupabaseProductivityDomainPayload
import com.example.familyos.data.remote.SupabaseSessionStore
import com.example.familyos.data.remote.SupabaseWorkspaceCodec
import com.example.familyos.data.repository.FinanceRepository
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SupabasePullSummary(
  val pulledCount: Int,
  val domainsUpdated: List<String> = emptyList(),
  val errorMessage: String? = null
)

/**
 * Primary direct Supabase PostgreSQL database synchronization engine.
 *
 * Replaces legacy Firebase Firestore sync by:
 * 1) Draining Room's offline `sync_queue` outbox directly into Supabase's 34 normalized tables
 *    (upserts & real deletes) plus lossless `household_workspaces` domain mirrors.
 * 2) Supporting full bidirectional hydration from Supabase back into Room without creating
 *    echo outbox writes.
 * 3) Supporting targeted low-latency table/domain pulls triggered by [SupabaseRealtimeManager].
 */
class SupabaseSyncEngine(private val appContext: Context) {

  private val database: AppDatabase by lazy { AppDatabase.getDatabase(appContext) }
  private val syncQueueDao: SyncQueueDao by lazy { database.syncQueueDao() }
  private val localRepo: MealPlanningRepository by lazy { MealPlanningRepository(database) }
  private val financeRepo: FinanceRepository by lazy { FinanceRepository(database) }
  private val settingsStorage: SettingsStorageManager by lazy { SettingsStorageManager(appContext) }
  private val sessionStore: SupabaseSessionStore by lazy { SupabaseSessionStore.getInstance(appContext) }
  private val client: SupabaseCloudClient by lazy { SupabaseCloudClient() }
  private val mediaSyncManager: SupabaseMediaSyncManager by lazy { SupabaseMediaSyncManager.getInstance(appContext) }

  fun readLastSyncedAtMillis(): Long = sessionStore.currentSnapshot().lastSyncedAtMillis

  fun recordLastSyncedNow(): Long = sessionStore.recordLastSyncedNow()

  /**
   * Drains all pending operations in Room's `sync_queue` directly to Supabase PostgreSQL.
   * Deduplicates superseded mutations per `(entityType, entityId)` so the latest edit wins.
   */
  suspend fun drainQueueToSupabase(
    explicitHouseholdId: String? = null
  ): SyncResultSummary = syncMutex.withLock {
    withContext(Dispatchers.IO) {
      if (!client.isConfigured()) {
        return@withContext SyncResultSummary(
          queueCleared = false,
          shouldRetry = false,
          errorMessage = "Supabase credentials not configured in AI Studio Secrets."
        )
      }
      val session = sessionStore.currentSnapshot()
      val householdId = explicitHouseholdId?.takeIf { it.isNotBlank() } ?: session.householdId
      if (!session.isSignedIn || householdId.isBlank()) {
        return@withContext SyncResultSummary(
          queueCleared = true,
          shouldRetry = false,
          pushedCount = 0
        )
      }
      val token = sessionStore.ensureValidAccessToken(client)
      if (token.isNullOrBlank()) {
        return@withContext SyncResultSummary(
          queueCleared = false,
          shouldRetry = true,
          errorMessage = "Supabase session expired — please sign in again."
        )
      }

      val pendingOperations = syncQueueDao.getPendingSyncOperations()
      if (pendingOperations.isEmpty()) {
        recordLastSyncedNow()
        return@withContext SyncResultSummary(
          queueCleared = true,
          shouldRetry = false,
          pushedCount = 0
        )
      }

      val snap = loadLocalSnapshot()
      val deduplicated = SyncQueueDeduplicator.deduplicateChronologically(pendingOperations)
      val acknowledgedKeys = mutableListOf<String>()
      val unacknowledgedKeys = mutableListOf<String>()
      val dirtyDomains = linkedSetOf<String>()
      var lastError: String? = null

      for (item in deduplicated) {
        val op = item.effectiveOperation
        val type = op.entityType.uppercase(Locale.US)
        val action = op.operationType.uppercase(Locale.US)

        val result = try {
          replayOperationToSupabase(
            token = token,
            householdId = householdId,
            userId = session.userId,
            isAdmin = session.isAdmin,
            type = type,
            action = action,
            entityId = op.entityId,
            snap = snap,
            dirtyDomains = dirtyDomains
          )
        } catch (ce: CancellationException) {
          throw ce
        } catch (e: Exception) {
          Result.failure(e)
        }

        if (result.isSuccess) {
          for (key in item.coveredIdempotencyKeys) {
            syncQueueDao.deleteByIdempotencyKey(key)
            acknowledgedKeys.add(key)
          }
        } else {
          val errText = result.exceptionOrNull()?.localizedMessage ?: "Supabase sync write failed"
          lastError = errText
          for (key in item.coveredIdempotencyKeys) {
            syncQueueDao.incrementAttemptAndSetError(
              idempotencyKey = key,
              lastError = errText.take(240)
            )
            unacknowledgedKeys.add(key)
          }
        }
      }

      // Mirror each touched domain snapshot losslessly into `household_workspaces`
      for (domainKey in dirtyDomains) {
        runCatching {
          pushDomainMirror(token, householdId, session.userId, domainKey, snap)
        }.onFailure { err ->
          if (lastError == null) lastError = err.localizedMessage
        }
      }

      if (acknowledgedKeys.isNotEmpty() || unacknowledgedKeys.isEmpty()) {
        recordLastSyncedNow()
      }

      val cleared = unacknowledgedKeys.isEmpty()
      SyncResultSummary(
        queueCleared = cleared,
        shouldRetry = !cleared,
        pushedCount = deduplicated.size,
        acknowledgedKeys = acknowledgedKeys,
        unacknowledgedKeys = unacknowledgedKeys,
        errorMessage = lastError
      )
    }
  }

  /**
   * Pushes all Room domains losslessly into `household_workspaces` mirrors (used during Full Resync).
   */
  suspend fun pushAllDomainMirrors(
    token: String,
    householdId: String,
    userId: String
  ): Result<Int> = withContext(Dispatchers.IO) {
    runCatching {
      val snap = loadLocalSnapshot()
      val domains = listOf(
        SupabaseWorkspaceCodec.DOMAIN_KITCHEN,
        SupabaseWorkspaceCodec.DOMAIN_CHORES_SUITE,
        SupabaseWorkspaceCodec.DOMAIN_FINANCE,
        SupabaseWorkspaceCodec.DOMAIN_PRODUCTIVITY,
        SupabaseWorkspaceCodec.DOMAIN_LIFESTYLE
      )
      var count = 0
      for (domainKey in domains) {
        pushDomainMirror(token, householdId, userId, domainKey, snap).getOrThrow()
        count++
      }
      recordLastSyncedNow()
      count
    }
  }

  /**
   * Full bidirectional hydration: pulls all Supabase `household_workspaces` mirrors AND
   * overlays normalized PostgreSQL table rows into Room safely (preserving unsynced local edits).
   */
  suspend fun pullAllFromSupabase(
    explicitHouseholdId: String? = null
  ): SupabasePullSummary = syncMutex.withLock {
    withContext(Dispatchers.IO) {
      val session = sessionStore.currentSnapshot()
      val householdId = explicitHouseholdId?.takeIf { it.isNotBlank() } ?: session.householdId
      if (!client.isConfigured() || !session.isSignedIn || householdId.isBlank()) {
        return@withContext SupabasePullSummary(0, emptyList(), "Sign in and select a Supabase household first.")
      }
      val token = sessionStore.ensureValidAccessToken(client)
        ?: return@withContext SupabasePullSummary(0, emptyList(), "Supabase session expired.")

      var totalApplied = 0
      val updatedDomains = mutableListOf<String>()
      var errorMsg: String? = null

      // 1) Pull all lossless domain mirrors from `household_workspaces`
      val workspacesResult = client.fetchAllWorkspaceDomains(token, householdId)
      val workspaces = workspacesResult.getOrElse { err ->
        errorMsg = err.localizedMessage
        emptyMap()
      }

      workspaces[SupabaseWorkspaceCodec.DOMAIN_KITCHEN]?.let { payload ->
        SupabaseWorkspaceCodec.decodeKitchen(payload)?.let { k ->
          totalApplied += applyKitchenPayload(k, token)
          updatedDomains.add("kitchen")
        }
      }
      workspaces[SupabaseWorkspaceCodec.DOMAIN_CHORES_SUITE]?.let { payload ->
        SupabaseWorkspaceCodec.decodeChoresSuite(payload)?.let { cs ->
          totalApplied += applyChoresSuitePayload(cs, token)
          updatedDomains.add("chores_suite")
        }
      }
      workspaces[SupabaseWorkspaceCodec.DOMAIN_FINANCE]?.let { payload ->
        SupabaseWorkspaceCodec.decodeFinance(payload)?.let { f ->
          totalApplied += applyFinancePayload(f)
          updatedDomains.add("finance")
        }
      }
      workspaces[SupabaseWorkspaceCodec.DOMAIN_PRODUCTIVITY]?.let { payload ->
        SupabaseWorkspaceCodec.decodeProductivity(payload)?.let { p ->
          totalApplied += applyProductivityPayload(p)
          updatedDomains.add("productivity")
        }
      }
      workspaces[SupabaseWorkspaceCodec.DOMAIN_LIFESTYLE]?.let { payload ->
        SupabaseWorkspaceCodec.decodeLifestyle(payload)?.let { l ->
          totalApplied += applyLifestylePayload(l, token)
          updatedDomains.add("lifestyle")
        }
      }

      // 2) Also overlay normalized core tables in case rows were inserted/updated directly via SQL or external client
      totalApplied += overlayNormalizedGroceries(token, householdId)
      totalApplied += overlayNormalizedChores(token, householdId)
      totalApplied += overlayNormalizedNotes(token, householdId)

      if (errorMsg == null) {
        recordLastSyncedNow()
      }
      SupabasePullSummary(
        pulledCount = totalApplied,
        domainsUpdated = updatedDomains,
        errorMessage = errorMsg
      )
    }
  }

  /**
   * Targeted low-latency pull invoked when [SupabaseRealtimeManager] receives a `postgres_changes`
   * event for a specific table or workspace domain.
   */
  suspend fun pullForRealtimeChange(
    table: String,
    domainKey: String = ""
  ): Int = syncMutex.withLock {
    withContext(Dispatchers.IO) {
      val session = sessionStore.currentSnapshot()
      if (!client.isConfigured() || !session.hasActiveHousehold) return@withContext 0
      val token = sessionStore.ensureValidAccessToken(client) ?: return@withContext 0
      val hid = session.householdId

      val resolvedDomain = when {
        table == "household_workspaces" && domainKey.isNotBlank() -> domainKey
        table in setOf("recipes", "planned_meals", "inventory_items", "groceries", "food_waste_records") ->
          SupabaseWorkspaceCodec.DOMAIN_KITCHEN
        table in setOf("chores", "chore_rewards", "chore_supplies", "maintenance_tasks", "household_notes", "calendar_events") ->
          SupabaseWorkspaceCodec.DOMAIN_CHORES_SUITE
        table in setOf("finance_accounts", "finance_recurring_bills", "finance_credit_cards", "finance_transactions", "home_bank_accounts") ->
          SupabaseWorkspaceCodec.DOMAIN_FINANCE
        table in setOf("household_checklists", "household_routines", "household_goals") ->
          SupabaseWorkspaceCodec.DOMAIN_PRODUCTIVITY
        table in setOf("household_members", "wardrobe_items", "library_books", "relationship_people", "space_wishlists") ->
          SupabaseWorkspaceCodec.DOMAIN_LIFESTYLE
        else -> ""
      }

      var applied = 0
      if (resolvedDomain.isNotBlank()) {
        val payload = client.fetchWorkspaceDomain(token, hid, resolvedDomain).getOrNull()
        applied += when (resolvedDomain) {
          SupabaseWorkspaceCodec.DOMAIN_KITCHEN ->
            SupabaseWorkspaceCodec.decodeKitchen(payload)?.let { applyKitchenPayload(it, token) } ?: 0
          SupabaseWorkspaceCodec.DOMAIN_CHORES_SUITE ->
            SupabaseWorkspaceCodec.decodeChoresSuite(payload)?.let { applyChoresSuitePayload(it, token) } ?: 0
          SupabaseWorkspaceCodec.DOMAIN_FINANCE ->
            SupabaseWorkspaceCodec.decodeFinance(payload)?.let { applyFinancePayload(it) } ?: 0
          SupabaseWorkspaceCodec.DOMAIN_PRODUCTIVITY ->
            SupabaseWorkspaceCodec.decodeProductivity(payload)?.let { applyProductivityPayload(it) } ?: 0
          SupabaseWorkspaceCodec.DOMAIN_LIFESTYLE ->
            SupabaseWorkspaceCodec.decodeLifestyle(payload)?.let { applyLifestylePayload(it, token) } ?: 0
          else -> 0
        }
      }

      when (table) {
        "groceries" -> applied += overlayNormalizedGroceries(token, hid)
        "chores" -> applied += overlayNormalizedChores(token, hid)
        "household_notes" -> applied += overlayNormalizedNotes(token, hid)
      }
      if (applied > 0) recordLastSyncedNow()
      applied
    }
  }

  // ---------------------------------------------------------------------------
  // Local Snapshot & Operation Replay
  // ---------------------------------------------------------------------------

  private data class LocalRoomSnapshot(
    val recipes: List<Recipe>,
    val meals: List<PlannedMeal>,
    val inventory: List<InventoryItem>,
    val movements: List<InventoryMovement>,
    val groceries: List<GroceryItem>,
    val waste: List<FoodWasteRecord>,
    val members: List<FamilyMember>,
    val chores: List<HouseholdChore>,
    val choreRewards: List<ChoreReward>,
    val choreLogs: List<ChoreActivityLog>,
    val choreSupplies: List<ChoreSupplyItem>,
    val wardrobeItems: List<WardrobeItem>,
    val outfitPlans: List<OutfitPlan>,
    val capsules: List<WardrobeCapsule>,
    val bodyRoutines: List<BodyCareRoutine>,
    val bodyProducts: List<BodyCareProduct>,
    val bodyLogs: List<BodyCareLog>,
    val wishlistItems: List<WishlistItem>,
    val maintenanceTasks: List<MaintenanceTask>,
    val maintenanceLogs: List<MaintenanceServiceLog>,
    val householdNotes: List<HouseholdNote>,
    val calendarEvents: List<FamilyCalendarEvent>,
    val relationshipPeople: List<RelationshipPerson>,
    val relationshipLinks: List<RelationshipLink>,
    val relationshipInteractions: List<RelationshipInteractionLog>,
    val relationshipMilestones: List<RelationshipMilestone>,
    val externalContacts: List<ExternalContact>,
    val libraryBooks: List<LibraryBook>,
    val studyAreas: List<StudyArea>,
    val growthGoals: List<PersonalGrowthGoal>,
    val studySessions: List<StudySessionLog>,
    val studyNotes: List<StudyReflectionNote>,
    val checklists: List<HouseholdChecklist>,
    val checklistRuns: List<ChecklistRunLog>,
    val routines: List<HouseholdRoutine>,
    val routineRuns: List<RoutineRunLog>,
    val goals: List<HouseholdGoal>,
    val goalProjects: List<GoalProject>,
    val projectTasks: List<ProjectTask>,
    val financeProfiles: List<FinancialProfile>,
    val moneyLocations: List<MoneyLocation>,
    val recurringDeposits: List<RecurringDeposit>,
    val accountTxs: List<AccountTransaction>,
    val recurringExpenses: List<RecurringExpense>,
    val creditCards: List<CreditCardAccount>,
    val financeMilestones: List<CoupleMilestone>,
    val financeWishlist: List<FinanceWishlistItem>,
    val goalInstallments: List<GoalInstallment>,
    val financeReminders: List<ScheduledFinanceReminder>,
    val monthlyCheckIns: List<MonthlyCheckIn>,
    val homeBankAccounts: List<HomeBankAccount>,
    val homeBankRequests: List<HomeBankTransferRequest>,
    val homeBankTxs: List<HomeBankTransaction>,
    val homeBankRules: List<HomeBankRule>,
    val financeAccess: List<FinanceAccessMember>,
    val financeGovernanceRules: FinanceGovernanceRules
  )

  private suspend fun loadLocalSnapshot(): LocalRoomSnapshot = LocalRoomSnapshot(
    recipes = localRepo.getCurrentRecipesSnapshot(),
    meals = localRepo.getCurrentPlannedMealsSnapshot(),
    inventory = localRepo.getCurrentInventorySnapshot(),
    movements = localRepo.getCurrentMovementsSnapshot(),
    groceries = localRepo.getCurrentGroceriesSnapshot(),
    waste = localRepo.getCurrentWasteSnapshot(),
    members = localRepo.getCurrentMembersSnapshot(),
    chores = localRepo.getCurrentChoresSnapshot(),
    choreRewards = localRepo.getCurrentChoreRewardsSnapshot(),
    choreLogs = localRepo.getCurrentChoreLogsSnapshot(),
    choreSupplies = localRepo.getCurrentChoreSuppliesSnapshot(),
    wardrobeItems = localRepo.getCurrentWardrobeItemsSnapshot(),
    outfitPlans = localRepo.getCurrentOutfitPlansSnapshot(),
    capsules = localRepo.getCurrentWardrobeCapsulesSnapshot(),
    bodyRoutines = localRepo.getCurrentBodyCareRoutinesSnapshot(),
    bodyProducts = localRepo.getCurrentBodyCareProductsSnapshot(),
    bodyLogs = localRepo.getCurrentBodyCareLogsSnapshot(),
    wishlistItems = localRepo.getCurrentWishlistItemsSnapshot(),
    maintenanceTasks = localRepo.getCurrentMaintenanceTasksSnapshot(),
    maintenanceLogs = localRepo.getCurrentMaintenanceServiceLogsSnapshot(),
    householdNotes = localRepo.getCurrentHouseholdNotesSnapshot(),
    calendarEvents = localRepo.getCurrentCalendarEventsSnapshot(),
    relationshipPeople = localRepo.getCurrentRelationshipPeopleSnapshot(),
    relationshipLinks = localRepo.getCurrentRelationshipLinksSnapshot(),
    relationshipInteractions = localRepo.getCurrentRelationshipInteractionsSnapshot(),
    relationshipMilestones = localRepo.getCurrentRelationshipMilestonesSnapshot(),
    externalContacts = localRepo.getCurrentExternalContactsSnapshot(),
    libraryBooks = localRepo.getCurrentLibraryBooksSnapshot(),
    studyAreas = localRepo.getCurrentStudyAreasSnapshot(),
    growthGoals = localRepo.getCurrentGrowthGoalsSnapshot(),
    studySessions = localRepo.getCurrentStudySessionsSnapshot(),
    studyNotes = localRepo.getCurrentStudyNotesSnapshot(),
    checklists = localRepo.getCurrentChecklistsSnapshot(),
    checklistRuns = localRepo.getCurrentChecklistRunsSnapshot(),
    routines = localRepo.getCurrentRoutinesSnapshot(),
    routineRuns = localRepo.getCurrentRoutineRunsSnapshot(),
    goals = localRepo.getCurrentGoalsSnapshot(),
    goalProjects = localRepo.getCurrentGoalProjectsSnapshot(),
    projectTasks = localRepo.getCurrentProjectTasksSnapshot(),
    financeProfiles = financeRepo.getProfilesSnapshot(),
    moneyLocations = financeRepo.getMoneyLocationsSnapshot(),
    recurringDeposits = financeRepo.getRecurringDepositsSnapshot(),
    accountTxs = financeRepo.getAccountTransactionsSnapshot(),
    recurringExpenses = financeRepo.getRecurringExpensesSnapshot(),
    creditCards = financeRepo.getCreditCardsSnapshot(),
    financeMilestones = financeRepo.getMilestonesSnapshot(),
    financeWishlist = financeRepo.getFinanceWishlistSnapshot(),
    goalInstallments = financeRepo.getGoalInstallmentsSnapshot(),
    financeReminders = financeRepo.getRemindersSnapshot(),
    monthlyCheckIns = financeRepo.getMonthlyCheckInsSnapshot(),
    homeBankAccounts = financeRepo.getHomeBankAccountsSnapshot(),
    homeBankRequests = financeRepo.getHomeBankTransferRequestsSnapshot(),
    homeBankTxs = financeRepo.getHomeBankTransactionsSnapshot(),
    homeBankRules = financeRepo.getHomeBankRulesSnapshot(),
    financeAccess = financeRepo.getFinanceAccessMembersSnapshot(),
    financeGovernanceRules = financeRepo.getGovernanceRulesSnapshot()
  )

  private suspend fun replayOperationToSupabase(
    token: String,
    householdId: String,
    userId: String,
    isAdmin: Boolean,
    type: String,
    action: String,
    entityId: String,
    snap: LocalRoomSnapshot,
    dirtyDomains: MutableSet<String>
  ): Result<Unit> {
    val isDelete = action == "DELETE"
    return when (type) {
      // Kitchen
      "RECIPE" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_KITCHEN)
        val local = snap.recipes.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "recipes", householdId, entityId)
        else upsertSingle(token, "recipes", SupabaseWorkspaceCodec.recipeRow(householdId, local))
      }
      "PLANNED_MEAL" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_KITCHEN)
        val local = snap.meals.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "planned_meals", householdId, entityId)
        else {
          val recipeTitle = snap.recipes.firstOrNull { it.id == local.recipeId }?.title.orEmpty()
          val memberName = snap.members.firstOrNull { it.id == local.assignedMemberId }?.name.orEmpty()
          upsertSingle(token, "planned_meals", SupabaseWorkspaceCodec.plannedMealRow(householdId, local, recipeTitle, memberName))
        }
      }
      "INVENTORY_ITEM" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_KITCHEN)
        val local = snap.inventory.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "inventory_items", householdId, entityId)
        else upsertSingle(token, "inventory_items", SupabaseWorkspaceCodec.inventoryRow(householdId, local))
      }
      "INVENTORY_MOVEMENT" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_KITCHEN)
        Result.success(Unit)
      }
      "GROCERY_ITEM" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_KITCHEN)
        val local = snap.groceries.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "groceries", householdId, entityId)
        else upsertSingle(token, "groceries", SupabaseWorkspaceCodec.groceryRow(householdId, local))
      }
      "FOOD_WASTE" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_KITCHEN)
        val local = snap.waste.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "food_waste_records", householdId, entityId)
        else upsertSingle(token, "food_waste_records", SupabaseWorkspaceCodec.foodWasteRow(householdId, local))
      }

      // Chores, Maintenance, Notes, Calendar
      "HOUSEHOLD_CHORE" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_CHORES_SUITE)
        val local = snap.chores.firstOrNull { it.id == entityId }
        if (isDelete || local == null || local.isDeleted) client.deleteRow(token, "chores", householdId, entityId)
        else upsertSingle(token, "chores", SupabaseWorkspaceCodec.choreRow(householdId, local))
      }
      "CHORE_REWARD" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_CHORES_SUITE)
        val local = snap.choreRewards.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "chore_rewards", householdId, entityId)
        else upsertSingle(token, "chore_rewards", SupabaseWorkspaceCodec.choreRewardRow(householdId, local))
      }
      "CHORE_LOG" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_CHORES_SUITE)
        Result.success(Unit)
      }
      "CHORE_SUPPLY" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_CHORES_SUITE)
        val local = snap.choreSupplies.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "chore_supplies", householdId, entityId)
        else upsertSingle(token, "chore_supplies", SupabaseWorkspaceCodec.choreSupplyRow(householdId, local))
      }
      "MAINTENANCE_TASK" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_CHORES_SUITE)
        val local = snap.maintenanceTasks.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "maintenance_tasks", householdId, entityId)
        else upsertSingle(token, "maintenance_tasks", SupabaseWorkspaceCodec.maintenanceRow(householdId, local))
      }
      "MAINTENANCE_SERVICE_LOG" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_CHORES_SUITE)
        Result.success(Unit)
      }
      "HOUSEHOLD_NOTE" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_CHORES_SUITE)
        val local = snap.householdNotes.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "household_notes", householdId, entityId)
        else upsertSingle(token, "household_notes", SupabaseWorkspaceCodec.householdNoteRow(householdId, local))
      }
      "CALENDAR_EVENT" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_CHORES_SUITE)
        val local = snap.calendarEvents.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "calendar_events", householdId, entityId)
        else upsertSingle(token, "calendar_events", SupabaseWorkspaceCodec.calendarEventRow(householdId, local))
      }

      // Finance & Home Bank
      FinanceRepository.ENTITY_LOCATION -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_FINANCE)
        val local = snap.moneyLocations.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "finance_accounts", householdId, entityId)
        else upsertSingle(token, "finance_accounts", SupabaseWorkspaceCodec.financeAccountRow(householdId, local))
      }
      FinanceRepository.ENTITY_EXPENSE -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_FINANCE)
        val local = snap.recurringExpenses.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "finance_recurring_bills", householdId, entityId)
        else upsertSingle(token, "finance_recurring_bills", SupabaseWorkspaceCodec.recurringBillRow(householdId, local))
      }
      FinanceRepository.ENTITY_CREDIT_CARD -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_FINANCE)
        val local = snap.creditCards.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "finance_credit_cards", householdId, entityId)
        else upsertSingle(token, "finance_credit_cards", SupabaseWorkspaceCodec.creditCardRow(householdId, local))
      }
      FinanceRepository.ENTITY_ACCOUNT_TX -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_FINANCE)
        val local = snap.accountTxs.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "finance_transactions", householdId, entityId)
        else upsertSingle(token, "finance_transactions", SupabaseWorkspaceCodec.financeTxRow(householdId, local))
      }
      FinanceRepository.ENTITY_HB_ACCOUNT -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_FINANCE)
        val local = snap.homeBankAccounts.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "home_bank_accounts", householdId, entityId)
        else upsertSingle(token, "home_bank_accounts", SupabaseWorkspaceCodec.homeBankRow(householdId, local))
      }
      FinanceRepository.ENTITY_PROFILE,
      FinanceRepository.ENTITY_DEPOSIT,
      FinanceRepository.ENTITY_MILESTONE,
      FinanceRepository.ENTITY_WISHLIST,
      FinanceRepository.ENTITY_INSTALLMENT,
      FinanceRepository.ENTITY_REMINDER,
      FinanceRepository.ENTITY_CHECKIN,
      FinanceRepository.ENTITY_HB_REQUEST,
      FinanceRepository.ENTITY_HB_TX,
      FinanceRepository.ENTITY_HB_RULE,
      FinanceRepository.ENTITY_ACCESS_MEMBER,
      FinanceRepository.ENTITY_GOVERNANCE -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_FINANCE)
        Result.success(Unit)
      }

      // Productivity
      "CHECKLIST" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_PRODUCTIVITY)
        val local = snap.checklists.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "household_checklists", householdId, entityId)
        else upsertSingle(token, "household_checklists", SupabaseWorkspaceCodec.checklistRow(householdId, local))
      }
      "HOUSEHOLD_ROUTINE" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_PRODUCTIVITY)
        val local = snap.routines.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "household_routines", householdId, entityId)
        else upsertSingle(token, "household_routines", SupabaseWorkspaceCodec.routineRow(householdId, local))
      }
      "HOUSEHOLD_GOAL" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_PRODUCTIVITY)
        val local = snap.goals.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "household_goals", householdId, entityId)
        else upsertSingle(token, "household_goals", SupabaseWorkspaceCodec.goalRow(householdId, local))
      }
      "CHECKLIST_RUN", "ROUTINE_RUN", "GOAL_PROJECT", "PROJECT_TASK" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_PRODUCTIVITY)
        Result.success(Unit)
      }

      // Lifestyle, Profiles, Relationships, Library, Settings
      "FAMILY_MEMBER" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_LIFESTYLE)
        if (!isAdmin) return Result.success(Unit)
        val local = snap.members.firstOrNull { it.id == entityId }
        if (isDelete || local == null) {
          client.deleteRowByColumn(token, "household_members", householdId, "member_id", entityId)
        } else {
          client.upsertRows(
            token, "household_members", "household_id,member_id",
            JSONArray().put(SupabaseWorkspaceCodec.memberRow(householdId, local))
          ).map { Unit }
        }
      }
      "WARDROBE_ITEM" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_LIFESTYLE)
        val local = snap.wardrobeItems.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "wardrobe_items", householdId, entityId)
        else upsertSingle(token, "wardrobe_items", SupabaseWorkspaceCodec.wardrobeRow(householdId, local))
      }
      "LIBRARY_BOOK" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_LIFESTYLE)
        val local = snap.libraryBooks.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "library_books", householdId, entityId)
        else upsertSingle(token, "library_books", SupabaseWorkspaceCodec.libraryBookRow(householdId, local))
      }
      "RELATIONSHIP_PERSON" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_LIFESTYLE)
        val local = snap.relationshipPeople.firstOrNull { it.id == entityId }
        if (isDelete || local == null || local.isDeleted) client.deleteRow(token, "relationship_people", householdId, entityId)
        else upsertSingle(token, "relationship_people", SupabaseWorkspaceCodec.relationshipPersonRow(householdId, local))
      }
      "WISHLIST_ITEM" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_LIFESTYLE)
        val local = snap.wishlistItems.firstOrNull { it.id == entityId }
        if (isDelete || local == null) client.deleteRow(token, "space_wishlists", householdId, entityId)
        else upsertSingle(token, "space_wishlists", SupabaseWorkspaceCodec.wishlistRow(householdId, local))
      }
      "WARDROBE_OUTFIT", "WARDROBE_CAPSULE", "BODY_ROUTINE", "BODY_PRODUCT", "BODY_LOG",
      "RELATIONSHIP_LINK", "RELATIONSHIP_INTERACTION", "RELATIONSHIP_MILESTONE", "EXTERNAL_CONTACT",
      "STUDY_AREA", "GROWTH_GOAL", "STUDY_SESSION", "STUDY_NOTE" -> {
        dirtyDomains.add(SupabaseWorkspaceCodec.DOMAIN_LIFESTYLE)
        Result.success(Unit)
      }
      "WORKSPACE_SETTINGS", "PERMISSIONS_POLICY" -> {
        val bundle = settingsStorage.getCurrentBundle()
        val payload = JSONObject()
          .put("householdName", sessionStore.currentSnapshot().householdName)
          .put("currencySymbol", bundle.appSettings.currencySymbol.ifBlank { "$" })
          .put("weeklyFoodBudgetCents", bundle.foodBudget.weeklyBudgetCents)
          .put("permissionsPolicyJson", bundle.permissionsPolicyJson)
          .put("updatedAtMillis", System.currentTimeMillis())
        client.upsertWorkspaceDomain(
          accessToken = token,
          householdId = householdId,
          domainKey = SupabaseWorkspaceCodec.DOMAIN_SETTINGS,
          payload = payload,
          userId = userId
        )
      }
      else -> Result.success(Unit)
    }
  }

  private suspend fun upsertSingle(token: String, table: String, row: JSONObject): Result<Unit> =
    client.upsertRows(
      accessToken = token,
      table = table,
      onConflict = "household_id,id",
      rows = JSONArray().put(row)
    ).map { Unit }

  private suspend fun pushDomainMirror(
    token: String,
    householdId: String,
    userId: String,
    domainKey: String,
    snap: LocalRoomSnapshot
  ): Result<Unit> {
    val payload = when (domainKey) {
      SupabaseWorkspaceCodec.DOMAIN_KITCHEN -> SupabaseWorkspaceCodec.encodeKitchen(
        mediaSyncManager.prepareKitchenForCloudPush(
          payload = SupabaseKitchenDomainPayload(
            recipes = snap.recipes,
            plannedMeals = snap.meals,
            inventory = snap.inventory,
            movements = snap.movements,
            groceries = snap.groceries,
            wasteRecords = snap.waste
          ),
          accessToken = token,
          householdId = householdId
        )
      )
      SupabaseWorkspaceCodec.DOMAIN_CHORES_SUITE -> SupabaseWorkspaceCodec.encodeChoresSuite(
        mediaSyncManager.prepareChoresForCloudPush(
          payload = SupabaseChoresSuiteDomainPayload(
            chores = snap.chores,
            choreRewards = snap.choreRewards,
            choreLogs = snap.choreLogs,
            choreSupplies = snap.choreSupplies,
            maintenanceTasks = snap.maintenanceTasks,
            maintenanceLogs = snap.maintenanceLogs,
            householdNotes = snap.householdNotes,
            calendarEvents = snap.calendarEvents
          ),
          accessToken = token,
          householdId = householdId
        )
      )
      SupabaseWorkspaceCodec.DOMAIN_FINANCE -> SupabaseWorkspaceCodec.encodeFinance(
        SupabaseFinanceDomainPayload(
          profiles = snap.financeProfiles,
          moneyLocations = snap.moneyLocations,
          recurringDeposits = snap.recurringDeposits,
          accountTransactions = snap.accountTxs,
          recurringExpenses = snap.recurringExpenses,
          creditCards = snap.creditCards,
          milestones = snap.financeMilestones,
          financeWishlist = snap.financeWishlist,
          goalInstallments = snap.goalInstallments,
          reminders = snap.financeReminders,
          monthlyCheckIns = snap.monthlyCheckIns,
          homeBankAccounts = snap.homeBankAccounts,
          homeBankRequests = snap.homeBankRequests,
          homeBankTransactions = snap.homeBankTxs,
          homeBankRules = snap.homeBankRules,
          financeAccessMembers = snap.financeAccess,
          governanceRules = snap.financeGovernanceRules
        )
      )
      SupabaseWorkspaceCodec.DOMAIN_PRODUCTIVITY -> SupabaseWorkspaceCodec.encodeProductivity(
        SupabaseProductivityDomainPayload(
          checklists = snap.checklists,
          checklistRuns = snap.checklistRuns,
          routines = snap.routines,
          routineRuns = snap.routineRuns,
          goals = snap.goals,
          goalProjects = snap.goalProjects,
          projectTasks = snap.projectTasks
        )
      )
      SupabaseWorkspaceCodec.DOMAIN_LIFESTYLE -> SupabaseWorkspaceCodec.encodeLifestyle(
        mediaSyncManager.prepareLifestyleForCloudPush(
          payload = SupabaseLifestyleDomainPayload(
            members = snap.members,
            wardrobeItems = snap.wardrobeItems,
            outfitPlans = snap.outfitPlans,
            wardrobeCapsules = snap.capsules,
            bodyCareRoutines = snap.bodyRoutines,
            bodyCareProducts = snap.bodyProducts,
            bodyCareLogs = snap.bodyLogs,
            wishlistItems = snap.wishlistItems,
            libraryBooks = snap.libraryBooks,
            studyAreas = snap.studyAreas,
            growthGoals = snap.growthGoals,
            studySessions = snap.studySessions,
            studyNotes = snap.studyNotes,
            relationshipPeople = snap.relationshipPeople,
            relationshipLinks = snap.relationshipLinks,
            relationshipInteractions = snap.relationshipInteractions,
            relationshipMilestones = snap.relationshipMilestones,
            externalContacts = snap.externalContacts
          ),
          accessToken = token,
          householdId = householdId
        )
      )
      else -> return Result.success(Unit)
    }
    return client.upsertWorkspaceDomain(
      accessToken = token,
      householdId = householdId,
      domainKey = domainKey,
      payload = payload,
      userId = userId
    )
  }

  // ---------------------------------------------------------------------------
  // Silent Cloud -> Room Hydration Helpers
  // ---------------------------------------------------------------------------

  private suspend fun applyKitchenPayload(raw: SupabaseKitchenDomainPayload, token: String): Int {
    val k = mediaSyncManager.hydrateKitchenFromCloud(raw, token)
    var count = 0
    if (k.recipes.isNotEmpty()) { localRepo.applyCloudRecipesSnapshot(k.recipes); count += k.recipes.size }
    localRepo.applyCloudMealsSnapshot(k.plannedMeals); count += k.plannedMeals.size
    localRepo.applyCloudInventorySnapshot(k.inventory); count += k.inventory.size
    localRepo.applyCloudMovementsSnapshot(k.movements); count += k.movements.size
    localRepo.applyCloudGroceriesSnapshot(k.groceries); count += k.groceries.size
    localRepo.applyCloudWasteSnapshot(k.wasteRecords); count += k.wasteRecords.size
    return count
  }

  private suspend fun applyChoresSuitePayload(raw: SupabaseChoresSuiteDomainPayload, token: String): Int {
    val cs = mediaSyncManager.hydrateChoresFromCloud(raw, token)
    var count = 0
    localRepo.applyCloudChoresSnapshot(cs.chores); count += cs.chores.size
    localRepo.applyCloudChoreRewardsSnapshot(cs.choreRewards); count += cs.choreRewards.size
    localRepo.applyCloudChoreLogsSnapshot(cs.choreLogs); count += cs.choreLogs.size
    localRepo.applyCloudChoreSuppliesSnapshot(cs.choreSupplies); count += cs.choreSupplies.size
    localRepo.applyCloudMaintenanceTasksSnapshot(cs.maintenanceTasks); count += cs.maintenanceTasks.size
    localRepo.applyCloudMaintenanceServiceLogsSnapshot(cs.maintenanceLogs); count += cs.maintenanceLogs.size
    localRepo.applyCloudHouseholdNotesSnapshot(cs.householdNotes); count += cs.householdNotes.size
    localRepo.applyCloudCalendarEventsSnapshot(cs.calendarEvents); count += cs.calendarEvents.size
    return count
  }

  private suspend fun applyFinancePayload(f: SupabaseFinanceDomainPayload): Int {
    var count = 0
    for (scope in FinanceScope.entries) {
      val locs = f.moneyLocations.filter { it.scope == scope }
      if (locs.isNotEmpty()) { financeRepo.applyCloudMoneyLocationsSnapshot(scope, locs); count += locs.size }
      val deps = f.recurringDeposits.filter { it.scope == scope }
      if (deps.isNotEmpty()) { financeRepo.applyCloudRecurringDepositsSnapshot(scope, deps); count += deps.size }
      val txs = f.accountTransactions.filter { it.scope == scope }
      if (txs.isNotEmpty()) { financeRepo.applyCloudAccountTransactionsSnapshot(scope, txs); count += txs.size }
      val exps = f.recurringExpenses.filter { it.scope == scope }
      if (exps.isNotEmpty()) { financeRepo.applyCloudRecurringExpensesSnapshot(scope, exps); count += exps.size }
      val cards = f.creditCards.filter { it.scope == scope }
      if (cards.isNotEmpty()) { financeRepo.applyCloudCreditCardsSnapshot(scope, cards); count += cards.size }
      val miles = f.milestones.filter { it.scope == scope }
      if (miles.isNotEmpty()) { financeRepo.applyCloudMilestonesSnapshot(scope, miles); count += miles.size }
      val wish = f.financeWishlist.filter { it.scope == scope }
      if (wish.isNotEmpty()) { financeRepo.applyCloudFinanceWishlistSnapshot(scope, wish); count += wish.size }
      val inst = f.goalInstallments.filter { it.scope == scope }
      if (inst.isNotEmpty()) { financeRepo.applyCloudGoalInstallmentsSnapshot(scope, inst); count += inst.size }
      val rem = f.reminders.filter { it.scope == scope }
      if (rem.isNotEmpty()) { financeRepo.applyCloudRemindersSnapshot(scope, rem); count += rem.size }
      val checks = f.monthlyCheckIns.filter { it.scope == scope }
      if (checks.isNotEmpty()) { financeRepo.applyCloudMonthlyCheckInsSnapshot(scope, checks); count += checks.size }
    }
    financeRepo.applyCloudHomeBankAccountsSnapshot(f.homeBankAccounts); count += f.homeBankAccounts.size
    financeRepo.applyCloudHomeBankRequestsSnapshot(f.homeBankRequests); count += f.homeBankRequests.size
    financeRepo.applyCloudHomeBankTransactionsSnapshot(f.homeBankTransactions); count += f.homeBankTransactions.size
    financeRepo.applyCloudHomeBankRulesSnapshot(f.homeBankRules); count += f.homeBankRules.size
    financeRepo.applyCloudAccessMembersSnapshot(f.financeAccessMembers); count += f.financeAccessMembers.size
    financeRepo.applyCloudGovernanceRules(f.governanceRules)
    return count
  }

  private suspend fun applyProductivityPayload(p: SupabaseProductivityDomainPayload): Int {
    var count = 0
    localRepo.applyCloudChecklistsSnapshot(p.checklists); count += p.checklists.size
    localRepo.applyCloudChecklistRunsSnapshot(p.checklistRuns); count += p.checklistRuns.size
    localRepo.applyCloudRoutinesSnapshot(p.routines); count += p.routines.size
    localRepo.applyCloudRoutineRunsSnapshot(p.routineRuns); count += p.routineRuns.size
    localRepo.applyCloudGoalsSnapshot(p.goals); count += p.goals.size
    localRepo.applyCloudGoalProjectsSnapshot(p.goalProjects); count += p.goalProjects.size
    localRepo.applyCloudProjectTasksSnapshot(p.projectTasks); count += p.projectTasks.size
    return count
  }

  private suspend fun applyLifestylePayload(raw: SupabaseLifestyleDomainPayload, token: String): Int {
    val l = mediaSyncManager.hydrateLifestyleFromCloud(raw, token)
    var count = 0
    if (l.members.isNotEmpty()) { localRepo.applyCloudMemberProfilesSnapshot(l.members); count += l.members.size }
    localRepo.applyCloudWardrobeItemsSnapshot(l.wardrobeItems); count += l.wardrobeItems.size
    localRepo.applyCloudOutfitPlansSnapshot(l.outfitPlans); count += l.outfitPlans.size
    localRepo.applyCloudWardrobeCapsulesSnapshot(l.wardrobeCapsules); count += l.wardrobeCapsules.size
    localRepo.applyCloudBodyCareRoutinesSnapshot(l.bodyCareRoutines); count += l.bodyCareRoutines.size
    localRepo.applyCloudBodyCareProductsSnapshot(l.bodyCareProducts); count += l.bodyCareProducts.size
    localRepo.applyCloudBodyCareLogsSnapshot(l.bodyCareLogs); count += l.bodyCareLogs.size
    localRepo.applyCloudWishlistItemsSnapshot(l.wishlistItems); count += l.wishlistItems.size
    localRepo.applyCloudLibraryBooksSnapshot(l.libraryBooks); count += l.libraryBooks.size
    localRepo.applyCloudStudyAreasSnapshot(l.studyAreas); count += l.studyAreas.size
    localRepo.applyCloudGrowthGoalsSnapshot(l.growthGoals); count += l.growthGoals.size
    localRepo.applyCloudStudySessionsSnapshot(l.studySessions); count += l.studySessions.size
    localRepo.applyCloudStudyNotesSnapshot(l.studyNotes); count += l.studyNotes.size
    localRepo.applyCloudRelationshipPeopleSnapshot(l.relationshipPeople); count += l.relationshipPeople.size
    localRepo.applyCloudRelationshipLinksSnapshot(l.relationshipLinks); count += l.relationshipLinks.size
    localRepo.applyCloudRelationshipInteractionsSnapshot(l.relationshipInteractions); count += l.relationshipInteractions.size
    localRepo.applyCloudRelationshipMilestonesSnapshot(l.relationshipMilestones); count += l.relationshipMilestones.size
    localRepo.applyCloudExternalContactsSnapshot(l.externalContacts); count += l.externalContacts.size
    return count
  }

  private suspend fun overlayNormalizedGroceries(token: String, householdId: String): Int {
    val rows = client.fetchTableRows(token, "groceries", householdId).getOrNull() ?: return 0
    if (rows.length() == 0) return 0
    val localById = localRepo.getCurrentGroceriesSnapshot().associateBy { it.id }
    val merged = buildList {
      for (i in 0 until rows.length()) {
        val row = rows.optJSONObject(i) ?: continue
        val id = row.optString("id")
        if (id.isBlank()) continue
        val existing = localById[id]
        val parsedCategory = runCatching {
          InventoryCategory.valueOf(row.optString("category", "PANTRY").uppercase(Locale.US))
        }.getOrDefault(existing?.category ?: InventoryCategory.PANTRY)
        val qty = row.optDouble("quantity", existing?.quantity ?: 1.0)
        val unitLabel = row.optString("unit", existing?.unit ?: "pcs")
        add(
          (existing ?: GroceryItem(
            id = id,
            name = row.optString("name", "Item"),
            category = parsedCategory,
            quantity = qty,
            unit = unitLabel
          )).copy(
            name = row.optString("name", existing?.name ?: "Item"),
            category = parsedCategory,
            quantity = qty,
            unit = unitLabel,
            isPurchased = row.optBoolean("is_purchased", existing?.isPurchased ?: false),
            storageLocationName = row.optString("storage_location", existing?.storageLocationName ?: "")
          )
        )
      }
    }
    if (merged.isNotEmpty()) localRepo.applyCloudGroceriesSnapshot(merged)
    return merged.size
  }

  private suspend fun overlayNormalizedChores(token: String, householdId: String): Int {
    val rows = client.fetchTableRows(token, "chores", householdId).getOrNull() ?: return 0
    if (rows.length() == 0) return 0
    val localById = localRepo.getCurrentChoresSnapshot().associateBy { it.id }
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val merged = buildList {
      for (i in 0 until rows.length()) {
        val row = rows.optJSONObject(i) ?: continue
        if (row.optBoolean("is_deleted", false)) continue
        val id = row.optString("id")
        if (id.isBlank()) continue
        val existing = localById[id]
        val status = runCatching { ChoreStatus.valueOf(row.optString("status", "PENDING")) }
          .getOrDefault(existing?.status ?: ChoreStatus.PENDING)
        val dueDate = row.optString("due_date", existing?.dueDateString ?: today)
        add(
          (existing ?: HouseholdChore(
            id = id,
            title = row.optString("title", "Chore"),
            dueDateString = dueDate
          )).copy(
            title = row.optString("title", existing?.title ?: "Chore"),
            assignedMemberName = row.optString("assigned_member_name", existing?.assignedMemberName ?: ""),
            dueDateString = dueDate,
            dueTime = row.optString("due_time", existing?.dueTime ?: "19:00"),
            points = row.optInt("points", existing?.points ?: 15),
            status = status
          )
        )
      }
    }
    if (merged.isNotEmpty()) localRepo.applyCloudChoresSnapshot(merged)
    return merged.size
  }

  private suspend fun overlayNormalizedNotes(token: String, householdId: String): Int {
    val rows = client.fetchTableRows(token, "household_notes", householdId).getOrNull() ?: return 0
    if (rows.length() == 0) return 0
    val localById = localRepo.getCurrentHouseholdNotesSnapshot().associateBy { it.id }
    val merged = buildList {
      for (i in 0 until rows.length()) {
        val row = rows.optJSONObject(i) ?: continue
        val id = row.optString("id")
        if (id.isBlank()) continue
        val existing = localById[id]
        add(
          (existing ?: HouseholdNote(id = id, title = row.optString("title", "Note"))).copy(
            title = row.optString("title", existing?.title ?: "Note"),
            body = row.optString("body", existing?.body ?: ""),
            completed = row.optBoolean("is_completed", existing?.completed ?: false),
            pinned = row.optBoolean("is_pinned", existing?.pinned ?: false)
          )
        )
      }
    }
    if (merged.isNotEmpty()) localRepo.applyCloudHouseholdNotesSnapshot(merged)
    return merged.size
  }

  companion object {
    private val syncMutex = Mutex()

    suspend fun <T> withSyncLock(block: suspend () -> T): T = syncMutex.withLock { block() }
  }
}
