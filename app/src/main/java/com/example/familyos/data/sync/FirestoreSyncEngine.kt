package com.example.familyos.data.sync

import android.content.Context
import com.example.R
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.local.SettingsStorageManager
import com.example.familyos.data.local.SyncQueueDao
import com.example.familyos.data.remote.FinanceCloudRepository
import com.example.familyos.data.remote.HouseholdFirestoreRepository
import com.example.familyos.data.remote.HouseholdWorkspaceSyncRepository
import com.example.familyos.data.repository.FinanceRepository
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.model.FinanceScope
import com.example.familyos.model.GovernancePolicySerializer
import com.example.familyos.model.SyncQueueDeduplicator
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class SyncResultSummary(
  val queueCleared: Boolean,
  val shouldRetry: Boolean,
  val pushedCount: Int = 0,
  val acknowledgedKeys: List<String> = emptyList(),
  val unacknowledgedKeys: List<String> = emptyList(),
  val errorMessage: String? = null
)

/**
 * Authoritative offline-first outbox replayer that drains Room's `sync_queue`
 * directly into Firebase Firestore (named database) in chronological order using
 * last-edit-wins deduplication.
 *
 * Works both in-process (immediate reconnect / manual Sync Now) and out-of-process
 * (WorkManager background [SyncWorker] after app restart).
 */
class FirestoreSyncEngine(private val appContext: Context) {

  private val database: AppDatabase by lazy { AppDatabase.getDatabase(appContext) }
  private val syncQueueDao: SyncQueueDao by lazy { database.syncQueueDao() }
  private val localRepo: MealPlanningRepository by lazy { MealPlanningRepository(database) }
  private val financeRepo: FinanceRepository by lazy { FinanceRepository(database) }
  private val financeCloudRepo: FinanceCloudRepository by lazy {
    FinanceCloudRepository(
      FirebaseFirestore.getInstance(
        appContext.applicationContext.getString(R.string.firestore_database_id)
      )
    )
  }
  private val settingsStorage: SettingsStorageManager by lazy { SettingsStorageManager(appContext) }
  private val workspaceSyncRepo: HouseholdWorkspaceSyncRepository by lazy {
    HouseholdWorkspaceSyncRepository(appContext)
  }
  private val householdRepo: HouseholdFirestoreRepository by lazy {
    HouseholdFirestoreRepository(appContext)
  }

  private val authPrefs by lazy {
    appContext.getSharedPreferences(PREFS_AUTH, Context.MODE_PRIVATE)
  }

  data class ActiveSyncTarget(
    val userUid: String,
    val householdId: String,
    val memberUids: List<String>
  )

  fun resolveActiveSyncTarget(): ActiveSyncTarget? {
    val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return null
    val householdId = authPrefs.getString("approved_household_id_$uid", null).orEmpty()
    if (householdId.isBlank()) return null
    val storedMembers = authPrefs.getString("approved_member_uids_$uid", null)
      .orEmpty()
      .split(",")
      .map { it.trim() }
      .filter { it.isNotBlank() }
    val memberUids = (listOf(uid) + storedMembers).distinct().take(10)
    return ActiveSyncTarget(
      userUid = uid,
      householdId = householdId,
      memberUids = memberUids
    )
  }

  fun readLastSyncedAtMillis(): Long {
    val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return 0L
    return runCatching { authPrefs.getLong("last_synced_at_$uid", 0L) }.getOrDefault(0L)
  }

  fun recordLastSyncedNow(userUid: String? = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()): Long {
    val now = System.currentTimeMillis()
    if (!userUid.isNullOrBlank()) {
      runCatching { authPrefs.edit().putLong("last_synced_at_$userUid", now).apply() }
    }
    return now
  }

  /**
   * Drains all pending operations in Room's `sync_queue` to Firebase Firestore.
   * Deduplicates superseded mutations per `(entityType, entityId)` so the latest edit wins.
   */
  suspend fun drainQueueToFirestore(
    explicitHouseholdId: String? = null,
    explicitMemberUids: List<String>? = null
  ): SyncResultSummary = drainMutex.withLock {
    withContext(Dispatchers.IO) {
      val resolvedTarget = resolveActiveSyncTarget()
      val uid = resolvedTarget?.userUid ?: runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
      val householdId = explicitHouseholdId?.takeIf { it.isNotBlank() } ?: resolvedTarget?.householdId.orEmpty()
      val memberUids = if (!explicitMemberUids.isNullOrEmpty() && !uid.isNullOrBlank()) {
        (listOf(uid) + explicitMemberUids).distinct().take(10)
      } else {
        resolvedTarget?.memberUids.orEmpty()
      }

      if (uid.isNullOrBlank()) {
        return@withContext SyncResultSummary(
          queueCleared = true,
          shouldRetry = false,
          pushedCount = 0
        )
      }

      val allPending = syncQueueDao.getPendingSyncOperations()
      val pendingOperations = if (householdId.isBlank()) {
        allPending.filter { op ->
          op.entityType in FinanceRepository.ALL_FINANCE_ENTITY_TYPES &&
            parseScopeFromPayload(op.payloadJson) == FinanceScope.PERSONAL_PRIVATE
        }
      } else {
        allPending
      }
      if (pendingOperations.isEmpty()) {
        recordLastSyncedNow(uid)
        return@withContext SyncResultSummary(
          queueCleared = true,
          shouldRetry = false,
          pushedCount = 0
        )
      }

      val snap = loadLocalSnapshots()
      val deduplicated = SyncQueueDeduplicator.deduplicateChronologically(pendingOperations)
      val acknowledgedKeys = mutableListOf<String>()
      val unacknowledgedKeys = mutableListOf<String>()
      var lastError: String? = null

      for (item in deduplicated) {
        val op = item.effectiveOperation
        val type = op.entityType.uppercase()
        val action = op.operationType.uppercase()

        val result = try {
          replayOperation(
            type = type,
            action = action,
            entityId = op.entityId,
            payloadJson = op.payloadJson,
            uid = uid,
            householdId = householdId,
            memberUids = memberUids,
            snap = snap
          )
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Result.failure(e)
        }

        if (result.isSuccess) {
          for (key in item.coveredIdempotencyKeys) {
            syncQueueDao.deleteByIdempotencyKey(key)
            acknowledgedKeys.add(key)
          }
        } else {
          val errText = result.exceptionOrNull()?.localizedMessage ?: "Firestore sync write failed"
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

      if (acknowledgedKeys.isNotEmpty() || unacknowledgedKeys.isEmpty()) {
        recordLastSyncedNow(uid)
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

  private data class WorkspaceLocalSnapshot(
    val recipesById: Map<String, com.example.familyos.model.Recipe>,
    val mealsById: Map<String, com.example.familyos.model.PlannedMeal>,
    val inventoryById: Map<String, com.example.familyos.model.InventoryItem>,
    val movementsById: Map<String, com.example.familyos.model.InventoryMovement>,
    val groceriesById: Map<String, com.example.familyos.model.GroceryItem>,
    val wasteById: Map<String, com.example.familyos.model.FoodWasteRecord>,
    val membersById: Map<String, com.example.familyos.model.FamilyMember>,
    val choresById: Map<String, com.example.familyos.model.HouseholdChore>,
    val choreRewardsById: Map<String, com.example.familyos.model.ChoreReward>,
    val choreLogsById: Map<String, com.example.familyos.model.ChoreActivityLog>,
    val choreSuppliesById: Map<String, com.example.familyos.model.ChoreSupplyItem>,
    val wardrobeItemsById: Map<String, com.example.familyos.model.WardrobeItem>,
    val outfitPlansById: Map<String, com.example.familyos.model.OutfitPlan>,
    val capsulesById: Map<String, com.example.familyos.model.WardrobeCapsule>,
    val bodyRoutinesById: Map<String, com.example.familyos.model.BodyCareRoutine>,
    val bodyProductsById: Map<String, com.example.familyos.model.BodyCareProduct>,
    val bodyLogsById: Map<String, com.example.familyos.model.BodyCareLog>,
    val wishlistItemsById: Map<String, com.example.familyos.model.WishlistItem>,
    val maintenanceTasksById: Map<String, com.example.familyos.model.MaintenanceTask>,
    val maintenanceLogsById: Map<String, com.example.familyos.model.MaintenanceServiceLog>,
    val householdNotesById: Map<String, com.example.familyos.model.HouseholdNote>,
    val calendarEventsById: Map<String, com.example.familyos.model.FamilyCalendarEvent>,
    val relationshipPeopleById: Map<String, com.example.familyos.model.RelationshipPerson>,
    val relationshipLinksById: Map<String, com.example.familyos.model.RelationshipLink>,
    val relationshipInteractionsById: Map<String, com.example.familyos.model.RelationshipInteractionLog>,
    val relationshipMilestonesById: Map<String, com.example.familyos.model.RelationshipMilestone>,
    val externalContactsById: Map<String, com.example.familyos.model.ExternalContact>,
    val libraryBooksById: Map<String, com.example.familyos.model.LibraryBook>,
    val studyAreasById: Map<String, com.example.familyos.model.StudyArea>,
    val growthGoalsById: Map<String, com.example.familyos.model.PersonalGrowthGoal>,
    val studySessionsById: Map<String, com.example.familyos.model.StudySessionLog>,
    val studyNotesById: Map<String, com.example.familyos.model.StudyReflectionNote>,
    val checklistsById: Map<String, com.example.familyos.model.HouseholdChecklist>,
    val checklistRunsById: Map<String, com.example.familyos.model.ChecklistRunLog>,
    val routinesById: Map<String, com.example.familyos.model.HouseholdRoutine>,
    val routineRunsById: Map<String, com.example.familyos.model.RoutineRunLog>,
    val goalsById: Map<String, com.example.familyos.model.HouseholdGoal>,
    val goalProjectsById: Map<String, com.example.familyos.model.GoalProject>,
    val projectTasksById: Map<String, com.example.familyos.model.ProjectTask>,
    val financeProfilesById: Map<String, com.example.familyos.model.FinancialProfile>,
    val moneyLocationsById: Map<String, com.example.familyos.model.MoneyLocation>,
    val recurringDepositsById: Map<String, com.example.familyos.model.RecurringDeposit>,
    val accountTxsById: Map<String, com.example.familyos.model.AccountTransaction>,
    val recurringExpensesById: Map<String, com.example.familyos.model.RecurringExpense>,
    val creditCardsById: Map<String, com.example.familyos.model.CreditCardAccount>,
    val financeMilestonesById: Map<String, com.example.familyos.model.CoupleMilestone>,
    val financeWishlistById: Map<String, com.example.familyos.model.FinanceWishlistItem>,
    val goalInstallmentsById: Map<String, com.example.familyos.model.GoalInstallment>,
    val financeRemindersById: Map<String, com.example.familyos.model.ScheduledFinanceReminder>,
    val monthlyCheckInsById: Map<String, com.example.familyos.model.MonthlyCheckIn>,
    val homeBankAccountsById: Map<String, com.example.familyos.model.HomeBankAccount>,
    val homeBankRequestsById: Map<String, com.example.familyos.model.HomeBankTransferRequest>,
    val homeBankTxsById: Map<String, com.example.familyos.model.HomeBankTransaction>,
    val homeBankRulesById: Map<String, com.example.familyos.model.HomeBankRule>,
    val financeAccessById: Map<String, com.example.familyos.model.FinanceAccessMember>,
    val financeGovernanceRules: com.example.familyos.model.FinanceGovernanceRules
  )

  private suspend fun loadLocalSnapshots(): WorkspaceLocalSnapshot = WorkspaceLocalSnapshot(
    recipesById = localRepo.getCurrentRecipesSnapshot().associateBy { it.id },
    mealsById = localRepo.getCurrentPlannedMealsSnapshot().associateBy { it.id },
    inventoryById = localRepo.getCurrentInventorySnapshot().associateBy { it.id },
    movementsById = localRepo.getCurrentMovementsSnapshot().associateBy { it.id },
    groceriesById = localRepo.getCurrentGroceriesSnapshot().associateBy { it.id },
    wasteById = localRepo.getCurrentWasteSnapshot().associateBy { it.id },
    membersById = localRepo.getCurrentMembersSnapshot().associateBy { it.id },
    choresById = localRepo.getCurrentChoresSnapshot().associateBy { it.id },
    choreRewardsById = localRepo.getCurrentChoreRewardsSnapshot().associateBy { it.id },
    choreLogsById = localRepo.getCurrentChoreLogsSnapshot().associateBy { it.id },
    choreSuppliesById = localRepo.getCurrentChoreSuppliesSnapshot().associateBy { it.id },
    wardrobeItemsById = localRepo.getCurrentWardrobeItemsSnapshot().associateBy { it.id },
    outfitPlansById = localRepo.getCurrentOutfitPlansSnapshot().associateBy { it.id },
    capsulesById = localRepo.getCurrentWardrobeCapsulesSnapshot().associateBy { it.id },
    bodyRoutinesById = localRepo.getCurrentBodyCareRoutinesSnapshot().associateBy { it.id },
    bodyProductsById = localRepo.getCurrentBodyCareProductsSnapshot().associateBy { it.id },
    bodyLogsById = localRepo.getCurrentBodyCareLogsSnapshot().associateBy { it.id },
    wishlistItemsById = localRepo.getCurrentWishlistItemsSnapshot().associateBy { it.id },
    maintenanceTasksById = localRepo.getCurrentMaintenanceTasksSnapshot().associateBy { it.id },
    maintenanceLogsById = localRepo.getCurrentMaintenanceServiceLogsSnapshot().associateBy { it.id },
    householdNotesById = localRepo.getCurrentHouseholdNotesSnapshot().associateBy { it.id },
    calendarEventsById = localRepo.getCurrentCalendarEventsSnapshot().associateBy { it.id },
    relationshipPeopleById = localRepo.getCurrentRelationshipPeopleSnapshot().associateBy { it.id },
    relationshipLinksById = localRepo.getCurrentRelationshipLinksSnapshot().associateBy { it.id },
    relationshipInteractionsById = localRepo.getCurrentRelationshipInteractionsSnapshot().associateBy { it.id },
    relationshipMilestonesById = localRepo.getCurrentRelationshipMilestonesSnapshot().associateBy { it.id },
    externalContactsById = localRepo.getCurrentExternalContactsSnapshot().associateBy { it.id },
    libraryBooksById = localRepo.getCurrentLibraryBooksSnapshot().associateBy { it.id },
    studyAreasById = localRepo.getCurrentStudyAreasSnapshot().associateBy { it.id },
    growthGoalsById = localRepo.getCurrentGrowthGoalsSnapshot().associateBy { it.id },
    studySessionsById = localRepo.getCurrentStudySessionsSnapshot().associateBy { it.id },
    studyNotesById = localRepo.getCurrentStudyNotesSnapshot().associateBy { it.id },
    checklistsById = localRepo.getCurrentChecklistsSnapshot().associateBy { it.id },
    checklistRunsById = localRepo.getCurrentChecklistRunsSnapshot().associateBy { it.id },
    routinesById = localRepo.getCurrentRoutinesSnapshot().associateBy { it.id },
    routineRunsById = localRepo.getCurrentRoutineRunsSnapshot().associateBy { it.id },
    goalsById = localRepo.getCurrentGoalsSnapshot().associateBy { it.id },
    goalProjectsById = localRepo.getCurrentGoalProjectsSnapshot().associateBy { it.id },
    projectTasksById = localRepo.getCurrentProjectTasksSnapshot().associateBy { it.id },
    financeProfilesById = financeRepo.getProfilesSnapshot().associateBy { it.id },
    moneyLocationsById = financeRepo.getMoneyLocationsSnapshot().associateBy { it.id },
    recurringDepositsById = financeRepo.getRecurringDepositsSnapshot().associateBy { it.id },
    accountTxsById = financeRepo.getAccountTransactionsSnapshot().associateBy { it.id },
    recurringExpensesById = financeRepo.getRecurringExpensesSnapshot().associateBy { it.id },
    creditCardsById = financeRepo.getCreditCardsSnapshot().associateBy { it.id },
    financeMilestonesById = financeRepo.getMilestonesSnapshot().associateBy { it.id },
    financeWishlistById = financeRepo.getFinanceWishlistSnapshot().associateBy { it.id },
    goalInstallmentsById = financeRepo.getGoalInstallmentsSnapshot().associateBy { it.id },
    financeRemindersById = financeRepo.getRemindersSnapshot().associateBy { it.id },
    monthlyCheckInsById = financeRepo.getMonthlyCheckInsSnapshot().associateBy { it.id },
    homeBankAccountsById = financeRepo.getHomeBankAccountsSnapshot().associateBy { it.id },
    homeBankRequestsById = financeRepo.getHomeBankTransferRequestsSnapshot().associateBy { it.id },
    homeBankTxsById = financeRepo.getHomeBankTransactionsSnapshot().associateBy { it.id },
    homeBankRulesById = financeRepo.getHomeBankRulesSnapshot().associateBy { it.id },
    financeAccessById = financeRepo.getFinanceAccessMembersSnapshot().associateBy { it.id },
    financeGovernanceRules = financeRepo.getGovernanceRulesSnapshot()
  )

  private fun parseScopeFromPayload(payloadJson: String?): FinanceScope {
    val raw = payloadJson?.let {
      runCatching { JSONObject(it).optString("scope") }.getOrNull()
    }
    return if (raw == FinanceScope.PERSONAL_PRIVATE.name) {
      FinanceScope.PERSONAL_PRIVATE
    } else {
      FinanceScope.FAMILY_SHARED
    }
  }

  private suspend fun replayOperation(
    type: String,
    action: String,
    entityId: String,
    payloadJson: String?,
    uid: String,
    householdId: String,
    memberUids: List<String>,
    snap: WorkspaceLocalSnapshot
  ): Result<Unit> {
    replayFinanceOperation(type, action, entityId, payloadJson, householdId, memberUids, snap)?.let { return it }
    if (householdId.isBlank()) return Result.success(Unit)
    replayKitchenAndChoreOperation(type, action, entityId, uid, householdId, memberUids, snap)?.let { return it }
    replayWardrobeBodyAndSuiteOperation(type, action, entityId, householdId, memberUids, snap)?.let { return it }
    replayRelationshipOperation(type, action, entityId, householdId, memberUids, snap)?.let { return it }
    replayLibraryGrowthOperation(type, action, entityId, householdId, memberUids, snap)?.let { return it }
    return Result.success(Unit)
  }

  private suspend fun replayFinanceOperation(
    type: String,
    action: String,
    entityId: String,
    payloadJson: String?,
    householdId: String,
    memberUids: List<String>,
    snap: WorkspaceLocalSnapshot
  ): Result<Unit>? {
    val payloadScope = parseScopeFromPayload(payloadJson)
    return when (type) {
      FinanceRepository.ENTITY_PROFILE -> {
        val local = snap.financeProfilesById[entityId] ?: return Result.success(Unit)
        if (local.scope == FinanceScope.FAMILY_SHARED && householdId.isBlank()) return Result.success(Unit)
        financeCloudRepo.upsertProfile(householdId, local, memberUids)
      }
      FinanceRepository.ENTITY_LOCATION -> {
        val local = snap.moneyLocationsById[entityId]
        val scope = local?.scope ?: payloadScope
        if (scope == FinanceScope.FAMILY_SHARED && householdId.isBlank()) return Result.success(Unit)
        if (action == "DELETE" || local == null) financeCloudRepo.deleteMoneyLocation(scope, householdId, entityId)
        else financeCloudRepo.upsertMoneyLocation(householdId, local, memberUids)
      }
      FinanceRepository.ENTITY_DEPOSIT -> {
        val local = snap.recurringDepositsById[entityId]
        val scope = local?.scope ?: payloadScope
        if (scope == FinanceScope.FAMILY_SHARED && householdId.isBlank()) return Result.success(Unit)
        if (action == "DELETE" || local == null) financeCloudRepo.deleteRecurringDeposit(scope, householdId, entityId)
        else financeCloudRepo.upsertRecurringDeposit(householdId, local, memberUids)
      }
      FinanceRepository.ENTITY_ACCOUNT_TX -> {
        val local = snap.accountTxsById[entityId]
        val scope = local?.scope ?: payloadScope
        if (scope == FinanceScope.FAMILY_SHARED && householdId.isBlank()) return Result.success(Unit)
        if (action == "DELETE" || local == null) financeCloudRepo.deleteAccountTransaction(scope, householdId, entityId)
        else financeCloudRepo.upsertAccountTransaction(householdId, local, memberUids)
      }
      FinanceRepository.ENTITY_EXPENSE -> {
        val local = snap.recurringExpensesById[entityId]
        val scope = local?.scope ?: payloadScope
        if (scope == FinanceScope.FAMILY_SHARED && householdId.isBlank()) return Result.success(Unit)
        if (action == "DELETE" || local == null) financeCloudRepo.deleteRecurringExpense(scope, householdId, entityId)
        else financeCloudRepo.upsertRecurringExpense(householdId, local, memberUids)
      }
      FinanceRepository.ENTITY_CREDIT_CARD -> {
        val local = snap.creditCardsById[entityId]
        val scope = local?.scope ?: payloadScope
        if (scope == FinanceScope.FAMILY_SHARED && householdId.isBlank()) return Result.success(Unit)
        if (action == "DELETE" || local == null) financeCloudRepo.deleteCreditCard(scope, householdId, entityId)
        else financeCloudRepo.upsertCreditCard(householdId, local, memberUids)
      }
      FinanceRepository.ENTITY_MILESTONE -> {
        val local = snap.financeMilestonesById[entityId]
        val scope = local?.scope ?: payloadScope
        if (scope == FinanceScope.FAMILY_SHARED && householdId.isBlank()) return Result.success(Unit)
        if (action == "DELETE" || local == null) financeCloudRepo.deleteMilestone(scope, householdId, entityId)
        else financeCloudRepo.upsertMilestone(householdId, local, memberUids)
      }
      FinanceRepository.ENTITY_WISHLIST -> {
        val local = snap.financeWishlistById[entityId]
        val scope = local?.scope ?: payloadScope
        if (scope == FinanceScope.FAMILY_SHARED && householdId.isBlank()) return Result.success(Unit)
        if (action == "DELETE" || local == null) financeCloudRepo.deleteFinanceWishlistItem(scope, householdId, entityId)
        else financeCloudRepo.upsertFinanceWishlistItem(householdId, local, memberUids)
      }
      FinanceRepository.ENTITY_INSTALLMENT -> {
        val local = snap.goalInstallmentsById[entityId]
        val scope = local?.scope ?: payloadScope
        if (scope == FinanceScope.FAMILY_SHARED && householdId.isBlank()) return Result.success(Unit)
        if (action == "DELETE" || local == null) financeCloudRepo.deleteGoalInstallment(scope, householdId, entityId)
        else financeCloudRepo.upsertGoalInstallment(householdId, local, memberUids)
      }
      FinanceRepository.ENTITY_REMINDER -> {
        val local = snap.financeRemindersById[entityId]
        val scope = local?.scope ?: payloadScope
        if (scope == FinanceScope.FAMILY_SHARED && householdId.isBlank()) return Result.success(Unit)
        if (action == "DELETE" || local == null) financeCloudRepo.deleteReminder(scope, householdId, entityId)
        else financeCloudRepo.upsertReminder(householdId, local, memberUids)
      }
      FinanceRepository.ENTITY_CHECKIN -> {
        val local = snap.monthlyCheckInsById[entityId]
        val scope = local?.scope ?: payloadScope
        if (scope == FinanceScope.FAMILY_SHARED && householdId.isBlank()) return Result.success(Unit)
        if (action == "DELETE" || local == null) financeCloudRepo.deleteMonthlyCheckIn(scope, householdId, entityId)
        else financeCloudRepo.upsertMonthlyCheckIn(householdId, local, memberUids)
      }
      FinanceRepository.ENTITY_HB_ACCOUNT -> {
        if (householdId.isBlank()) return Result.success(Unit)
        val local = snap.homeBankAccountsById[entityId]
        if (action == "DELETE" || local == null) financeCloudRepo.deleteHomeBankAccount(householdId, entityId)
        else financeCloudRepo.upsertHomeBankAccount(householdId, local, memberUids)
      }
      FinanceRepository.ENTITY_HB_REQUEST -> {
        if (householdId.isBlank()) return Result.success(Unit)
        val local = snap.homeBankRequestsById[entityId] ?: return Result.success(Unit)
        financeCloudRepo.upsertHomeBankTransferRequest(householdId, local, memberUids)
      }
      FinanceRepository.ENTITY_HB_TX -> {
        if (householdId.isBlank()) return Result.success(Unit)
        val local = snap.homeBankTxsById[entityId] ?: return Result.success(Unit)
        financeCloudRepo.upsertHomeBankTransaction(householdId, local, memberUids)
      }
      FinanceRepository.ENTITY_HB_RULE -> {
        if (householdId.isBlank()) return Result.success(Unit)
        val local = snap.homeBankRulesById[entityId]
        if (action == "DELETE" || local == null) financeCloudRepo.deleteHomeBankRule(householdId, entityId)
        else financeCloudRepo.upsertHomeBankRule(householdId, local, memberUids)
      }
      FinanceRepository.ENTITY_ACCESS_MEMBER -> {
        if (householdId.isBlank()) return Result.success(Unit)
        val local = snap.financeAccessById[entityId] ?: return Result.success(Unit)
        financeCloudRepo.upsertFinanceAccessMember(householdId, local, memberUids)
      }
      FinanceRepository.ENTITY_GOVERNANCE -> {
        if (householdId.isBlank()) return Result.success(Unit)
        financeCloudRepo.upsertGovernanceRules(householdId, snap.financeGovernanceRules, memberUids)
      }
      else -> null
    }
  }

  private suspend fun replayKitchenAndChoreOperation(
    type: String,
    action: String,
    entityId: String,
    uid: String,
    householdId: String,
    memberUids: List<String>,
    snap: WorkspaceLocalSnapshot
  ): Result<Unit>? = when (type) {
    "RECIPE" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteRecipe(householdId, entityId)
      else snap.recipesById[entityId]?.let { workspaceSyncRepo.upsertRecipe(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteRecipe(householdId, entityId)
    }
    "PLANNED_MEAL" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteMeal(householdId, entityId)
      else snap.mealsById[entityId]?.let { workspaceSyncRepo.upsertMeal(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteMeal(householdId, entityId)
    }
    "INVENTORY_ITEM" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteInventory(householdId, entityId)
      else snap.inventoryById[entityId]?.let { workspaceSyncRepo.upsertInventory(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteInventory(householdId, entityId)
    }
    "INVENTORY_MOVEMENT" -> {
      if (action == "DELETE") {
        if (entityId == "ALL") workspaceSyncRepo.clearAllMovements(householdId) else Result.success(Unit)
      } else {
        snap.movementsById[entityId]?.let { workspaceSyncRepo.upsertMovement(householdId, it, memberUids) }
          ?: Result.success(Unit)
      }
    }
    "GROCERY_ITEM" -> {
      if (action == "DELETE") householdRepo.deleteGroceryItem(entityId)
      else snap.groceriesById[entityId]?.let {
        householdRepo.createGroceryItem(item = it, householdId = householdId, coMemberUids = memberUids).map { Unit }
      } ?: householdRepo.deleteGroceryItem(entityId)
    }
    "FOOD_WASTE" -> {
      if (action == "DELETE") Result.success(Unit)
      else snap.wasteById[entityId]?.let { workspaceSyncRepo.upsertWaste(householdId, it, memberUids) }
        ?: Result.success(Unit)
    }
    "FAMILY_MEMBER" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteProfile(householdId, entityId)
      else snap.membersById[entityId]?.let { workspaceSyncRepo.upsertProfile(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteProfile(householdId, entityId)
    }
    "WORKSPACE_SETTINGS" -> {
      val bundle = settingsStorage.getCurrentBundle()
      workspaceSyncRepo.upsertWorkspaceSettings(
        householdId = householdId,
        appSettings = bundle.appSettings,
        foodBudget = bundle.foodBudget,
        reminderSettings = bundle.reminderSettings,
        coMemberUids = memberUids
      )
    }
    "PERMISSIONS_POLICY" -> {
      val bundle = settingsStorage.getCurrentBundle()
      val policy = GovernancePolicySerializer.fromJson(bundle.permissionsPolicyJson)
      val cleanPolicy = policy.copy(appBranding = policy.appBranding.sanitized())
      val admins = cleanPolicy.adminUids.ifEmpty { listOf(uid) }.filter { it.isNotBlank() }.distinct()
      workspaceSyncRepo.upsertPermissionsPolicy(
        householdId = householdId,
        policy = cleanPolicy,
        adminUids = admins,
        coMemberUids = memberUids
      )
    }
    "HOUSEHOLD_CHORE" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteChore(householdId, entityId)
      else snap.choresById[entityId]?.let { workspaceSyncRepo.upsertChore(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteChore(householdId, entityId)
    }
    "CHORE_REWARD" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteChoreReward(householdId, entityId)
      else snap.choreRewardsById[entityId]?.let { workspaceSyncRepo.upsertChoreReward(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteChoreReward(householdId, entityId)
    }
    "CHORE_LOG" -> {
      if (action == "DELETE") Result.success(Unit)
      else snap.choreLogsById[entityId]?.let { workspaceSyncRepo.upsertChoreLog(householdId, it, memberUids) }
        ?: Result.success(Unit)
    }
    "CHORE_SUPPLY" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteChoreSupply(householdId, entityId)
      else snap.choreSuppliesById[entityId]?.let { workspaceSyncRepo.upsertChoreSupply(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteChoreSupply(householdId, entityId)
    }
    else -> null
  }

  private suspend fun replayWardrobeBodyAndSuiteOperation(
    type: String,
    action: String,
    entityId: String,
    householdId: String,
    memberUids: List<String>,
    snap: WorkspaceLocalSnapshot
  ): Result<Unit>? = when (type) {
    "WARDROBE_ITEM" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteWardrobeItem(householdId, entityId)
      else snap.wardrobeItemsById[entityId]?.let { workspaceSyncRepo.upsertWardrobeItem(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteWardrobeItem(householdId, entityId)
    }
    "WARDROBE_OUTFIT" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteOutfitPlan(householdId, entityId)
      else snap.outfitPlansById[entityId]?.let { workspaceSyncRepo.upsertOutfitPlan(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteOutfitPlan(householdId, entityId)
    }
    "WARDROBE_CAPSULE" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteWardrobeCapsule(householdId, entityId)
      else snap.capsulesById[entityId]?.let { workspaceSyncRepo.upsertWardrobeCapsule(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteWardrobeCapsule(householdId, entityId)
    }
    "BODY_ROUTINE" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteBodyCareRoutine(householdId, entityId)
      else snap.bodyRoutinesById[entityId]?.let { workspaceSyncRepo.upsertBodyCareRoutine(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteBodyCareRoutine(householdId, entityId)
    }
    "BODY_PRODUCT" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteBodyCareProduct(householdId, entityId)
      else snap.bodyProductsById[entityId]?.let { workspaceSyncRepo.upsertBodyCareProduct(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteBodyCareProduct(householdId, entityId)
    }
    "BODY_LOG" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteBodyCareLog(householdId, entityId)
      else snap.bodyLogsById[entityId]?.let { workspaceSyncRepo.upsertBodyCareLog(householdId, it, memberUids) }
        ?: Result.success(Unit)
    }
    "WISHLIST_ITEM" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteWishlistItem(householdId, entityId)
      else snap.wishlistItemsById[entityId]?.let { workspaceSyncRepo.upsertWishlistItem(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteWishlistItem(householdId, entityId)
    }
    "MAINTENANCE_TASK" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteMaintenanceTask(householdId, entityId)
      else snap.maintenanceTasksById[entityId]?.let { workspaceSyncRepo.upsertMaintenanceTask(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteMaintenanceTask(householdId, entityId)
    }
    "MAINTENANCE_SERVICE_LOG" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteMaintenanceServiceLog(householdId, entityId)
      else snap.maintenanceLogsById[entityId]?.let { workspaceSyncRepo.upsertMaintenanceServiceLog(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteMaintenanceServiceLog(householdId, entityId)
    }
    "HOUSEHOLD_NOTE" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteHouseholdNote(householdId, entityId)
      else snap.householdNotesById[entityId]?.let { workspaceSyncRepo.upsertHouseholdNote(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteHouseholdNote(householdId, entityId)
    }
    "CALENDAR_EVENT" -> {
      if (action == "DELETE") workspaceSyncRepo.deleteCalendarEvent(householdId, entityId)
      else snap.calendarEventsById[entityId]?.let { workspaceSyncRepo.upsertCalendarEvent(householdId, it, memberUids) }
        ?: workspaceSyncRepo.deleteCalendarEvent(householdId, entityId)
    }
    else -> null
  }

  private suspend fun replayRelationshipOperation(
    type: String,
    action: String,
    entityId: String,
    householdId: String,
    memberUids: List<String>,
    snap: WorkspaceLocalSnapshot
  ): Result<Unit>? = when (type) {
    "RELATIONSHIP_PERSON" -> {
      val local = snap.relationshipPeopleById[entityId]
      if (action == "DELETE" || local == null || local.isDeleted) {
        workspaceSyncRepo.deleteRelationshipPerson(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertRelationshipPerson(householdId, local, memberUids)
      }
    }
    "RELATIONSHIP_LINK" -> {
      val local = snap.relationshipLinksById[entityId]
      if (action == "DELETE" || local == null || local.isDeleted) {
        workspaceSyncRepo.deleteRelationshipLink(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertRelationshipLink(householdId, local, memberUids)
      }
    }
    "RELATIONSHIP_INTERACTION" -> {
      val local = snap.relationshipInteractionsById[entityId]
      if (action == "DELETE" || local == null || local.isDeleted) {
        workspaceSyncRepo.deleteRelationshipInteraction(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertRelationshipInteraction(householdId, local, memberUids)
      }
    }
    "RELATIONSHIP_MILESTONE" -> {
      val local = snap.relationshipMilestonesById[entityId]
      if (action == "DELETE" || local == null || local.isDeleted) {
        workspaceSyncRepo.deleteRelationshipMilestone(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertRelationshipMilestone(householdId, local, memberUids)
      }
    }
    "EXTERNAL_CONTACT" -> {
      val local = snap.externalContactsById[entityId]
      if (action == "DELETE" || local == null || local.isDeleted) {
        workspaceSyncRepo.deleteExternalContact(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertExternalContact(householdId, local, memberUids)
      }
    }
    else -> null
  }

  private suspend fun replayLibraryGrowthOperation(
    type: String,
    action: String,
    entityId: String,
    householdId: String,
    memberUids: List<String>,
    snap: WorkspaceLocalSnapshot
  ): Result<Unit>? = when (type) {
    "LIBRARY_BOOK" -> {
      val local = snap.libraryBooksById[entityId]
      if (action == "DELETE" || local == null) {
        workspaceSyncRepo.deleteLibraryBook(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertLibraryBook(householdId, local, memberUids)
      }
    }
    "STUDY_AREA" -> {
      val local = snap.studyAreasById[entityId]
      if (action == "DELETE" || local == null) {
        workspaceSyncRepo.deleteStudyArea(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertStudyArea(householdId, local, memberUids)
      }
    }
    "GROWTH_GOAL" -> {
      val local = snap.growthGoalsById[entityId]
      if (action == "DELETE" || local == null) {
        workspaceSyncRepo.deleteGrowthGoal(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertGrowthGoal(householdId, local, memberUids)
      }
    }
    "STUDY_SESSION" -> {
      val local = snap.studySessionsById[entityId]
      if (action == "DELETE" || local == null) {
        workspaceSyncRepo.deleteStudySession(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertStudySession(householdId, local, memberUids)
      }
    }
    "STUDY_NOTE" -> {
      val local = snap.studyNotesById[entityId]
      if (action == "DELETE" || local == null) {
        workspaceSyncRepo.deleteStudyNote(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertStudyNote(householdId, local, memberUids)
      }
    }
    "CHECKLIST" -> {
      val local = snap.checklistsById[entityId]
      if (action == "DELETE" || local == null) {
        workspaceSyncRepo.deleteChecklist(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertChecklist(householdId, local, memberUids)
      }
    }
    "CHECKLIST_RUN" -> {
      val local = snap.checklistRunsById[entityId]
      if (action == "DELETE" || local == null) {
        workspaceSyncRepo.deleteChecklistRun(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertChecklistRun(householdId, local, memberUids)
      }
    }
    "HOUSEHOLD_GOAL" -> {
      val local = snap.goalsById[entityId]
      if (action == "DELETE" || local == null) {
        workspaceSyncRepo.deleteGoal(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertGoal(householdId, local, memberUids)
      }
    }
    "GOAL_PROJECT" -> {
      val local = snap.goalProjectsById[entityId]
      if (action == "DELETE" || local == null) {
        workspaceSyncRepo.deleteGoalProject(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertGoalProject(householdId, local, memberUids)
      }
    }
    "PROJECT_TASK" -> {
      val local = snap.projectTasksById[entityId]
      if (action == "DELETE" || local == null) {
        workspaceSyncRepo.deleteProjectTask(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertProjectTask(householdId, local, memberUids)
      }
    }
    "HOUSEHOLD_ROUTINE" -> {
      val local = snap.routinesById[entityId]
      if (action == "DELETE" || local == null) {
        workspaceSyncRepo.deleteRoutine(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertRoutine(householdId, local, memberUids)
      }
    }
    "ROUTINE_RUN" -> {
      val local = snap.routineRunsById[entityId]
      if (action == "DELETE" || local == null) {
        workspaceSyncRepo.deleteRoutineRun(householdId, entityId)
      } else {
        workspaceSyncRepo.upsertRoutineRun(householdId, local, memberUids)
      }
    }
    else -> null
  }

  companion object {
    private const val PREFS_AUTH = "familyos_auth_prefs"
    private val drainMutex = Mutex()

    /**
     * Serializes immediate in-process Firestore writes with background/manual
     * outbox queue drains so concurrent mutations cannot overwrite newer edits.
     */
    suspend fun <T> withSyncLock(block: suspend () -> T): T = drainMutex.withLock { block() }
  }
}
