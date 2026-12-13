package com.example.familyos.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.local.SyncQueueEntity
import com.example.familyos.data.local.toDomain
import com.example.familyos.data.local.toEntity
import com.example.familyos.model.AccountTransaction
import com.example.familyos.model.CoupleMilestone
import com.example.familyos.model.CreditCardAccount
import com.example.familyos.model.FinanceAccessMember
import com.example.familyos.model.FinanceGovernanceRules
import com.example.familyos.model.FinanceScope
import com.example.familyos.model.FinanceWishlistItem
import com.example.familyos.model.FinancialProfile
import com.example.familyos.model.GoalInstallment
import com.example.familyos.model.HomeBankAccount
import com.example.familyos.model.HomeBankRule
import com.example.familyos.model.HomeBankTransaction
import com.example.familyos.model.HomeBankTransferRequest
import com.example.familyos.model.MoneyLocation
import com.example.familyos.model.MonthlyCheckIn
import com.example.familyos.model.RecurringDeposit
import com.example.familyos.model.RecurringExpense
import com.example.familyos.model.ScheduledFinanceReminder
import com.example.familyos.model.SyncQueueDeduplicator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

/**
 * Offline-first Room repository for EM Finance & Family Home Bank.
 * Mirrors FamilyOS's outbox `sync_queue` pattern for every mutation so offline changes
 * survive restarts and merge cleanly when cloud snapshots arrive.
 */
class FinanceRepository(
  private val database: AppDatabase
) {
  constructor(context: Context) : this(AppDatabase.getDatabase(context))

  private val financeDao = database.financeDao()
  private val syncQueueDao = database.syncQueueDao()

  val profiles: Flow<List<FinancialProfile>> = financeDao.observeProfiles().map { l -> l.map { it.toDomain() } }
  val moneyLocations: Flow<List<MoneyLocation>> = financeDao.observeMoneyLocations().map { l -> l.map { it.toDomain() } }
  val recurringDeposits: Flow<List<RecurringDeposit>> = financeDao.observeRecurringDeposits().map { l -> l.map { it.toDomain() } }
  val accountTransactions: Flow<List<AccountTransaction>> = financeDao.observeAccountTransactions().map { l -> l.map { it.toDomain() } }
  val recurringExpenses: Flow<List<RecurringExpense>> = financeDao.observeRecurringExpenses().map { l -> l.map { it.toDomain() } }
  val creditCards: Flow<List<CreditCardAccount>> = financeDao.observeCreditCards().map { l -> l.map { it.toDomain() } }
  val milestones: Flow<List<CoupleMilestone>> = financeDao.observeMilestones().map { l -> l.map { it.toDomain() } }
  val financeWishlist: Flow<List<FinanceWishlistItem>> = financeDao.observeFinanceWishlist().map { l -> l.map { it.toDomain() } }
  val goalInstallments: Flow<List<GoalInstallment>> = financeDao.observeGoalInstallments().map { l -> l.map { it.toDomain() } }
  val reminders: Flow<List<ScheduledFinanceReminder>> = financeDao.observeReminders().map { l -> l.map { it.toDomain() } }
  val monthlyCheckIns: Flow<List<MonthlyCheckIn>> = financeDao.observeMonthlyCheckIns().map { l -> l.map { it.toDomain() } }
  val homeBankAccounts: Flow<List<HomeBankAccount>> = financeDao.observeHomeBankAccounts().map { l -> l.map { it.toDomain() } }
  val homeBankTransferRequests: Flow<List<HomeBankTransferRequest>> = financeDao.observeHomeBankTransferRequests().map { l -> l.map { it.toDomain() } }
  val homeBankTransactions: Flow<List<HomeBankTransaction>> = financeDao.observeHomeBankTransactions().map { l -> l.map { it.toDomain() } }
  val homeBankRules: Flow<List<HomeBankRule>> = financeDao.observeHomeBankRules().map { l -> l.map { it.toDomain() } }
  val financeAccessMembers: Flow<List<FinanceAccessMember>> = financeDao.observeFinanceAccessMembers().map { l -> l.map { it.toDomain() } }
  val governanceRules: Flow<FinanceGovernanceRules> = financeDao.observeGovernanceRules().map { list ->
    list.firstOrNull()?.toDomain() ?: FinanceGovernanceRules()
  }

  private suspend fun enqueue(entityType: String, entityId: String, operationType: String, scope: FinanceScope? = null) {
    val key = "${entityType.lowercase(Locale.US)}_${entityId}_${operationType.lowercase(Locale.US)}_${UUID.randomUUID()}"
    val json = JSONObject().apply {
      put("id", entityId)
      if (scope != null) put("scope", scope.name)
    }.toString()
    syncQueueDao.insertSyncOperation(
      SyncQueueEntity(
        idempotencyKey = key,
        entityType = entityType,
        entityId = entityId,
        operationType = operationType,
        payloadJson = json,
        retryState = "PENDING",
        attemptCount = 0,
        lastError = null
      )
    )
  }

  private suspend fun <T> mergeWithPending(
    entityType: String,
    cloudEntities: List<T>,
    localEntities: List<T>,
    idSelector: (T) -> String
  ): List<T> {
    val ops = syncQueueDao.getOperationsForEntityType(entityType)
    if (ops.isEmpty()) return cloudEntities.sortedBy(idSelector)
    val latest = SyncQueueDeduplicator.deduplicateChronologically(ops)
      .associate { it.effectiveOperation.entityId to it.effectiveOperation.operationType.uppercase() }
    val localById = localEntities.associateBy(idSelector)
    val merged = LinkedHashMap<String, T>()
    for (c in cloudEntities) {
      val id = idSelector(c)
      when (latest[id]) {
        "DELETE" -> Unit
        "UPSERT" -> merged[id] = localById[id] ?: c
        else -> merged[id] = c
      }
    }
    for ((id, opType) in latest) {
      if (opType != "DELETE" && id !in merged) {
        localById[id]?.let { merged[id] = it }
      }
    }
    return merged.values.sortedBy(idSelector)
  }

  // Snapshots
  suspend fun getProfilesSnapshot() = withContext(Dispatchers.IO) { financeDao.getProfilesOnce().map { it.toDomain() } }
  suspend fun getMoneyLocationsSnapshot() = withContext(Dispatchers.IO) { financeDao.getMoneyLocationsOnce().map { it.toDomain() } }
  suspend fun getRecurringDepositsSnapshot() = withContext(Dispatchers.IO) { financeDao.getRecurringDepositsOnce().map { it.toDomain() } }
  suspend fun getAccountTransactionsSnapshot() = withContext(Dispatchers.IO) { financeDao.getAccountTransactionsOnce().map { it.toDomain() } }
  suspend fun getRecurringExpensesSnapshot() = withContext(Dispatchers.IO) { financeDao.getRecurringExpensesOnce().map { it.toDomain() } }
  suspend fun getCreditCardsSnapshot() = withContext(Dispatchers.IO) { financeDao.getCreditCardsOnce().map { it.toDomain() } }
  suspend fun getMilestonesSnapshot() = withContext(Dispatchers.IO) { financeDao.getMilestonesOnce().map { it.toDomain() } }
  suspend fun getFinanceWishlistSnapshot() = withContext(Dispatchers.IO) { financeDao.getFinanceWishlistOnce().map { it.toDomain() } }
  suspend fun getGoalInstallmentsSnapshot() = withContext(Dispatchers.IO) { financeDao.getGoalInstallmentsOnce().map { it.toDomain() } }
  suspend fun getRemindersSnapshot() = withContext(Dispatchers.IO) { financeDao.getRemindersOnce().map { it.toDomain() } }
  suspend fun getMonthlyCheckInsSnapshot() = withContext(Dispatchers.IO) { financeDao.getMonthlyCheckInsOnce().map { it.toDomain() } }
  suspend fun getHomeBankAccountsSnapshot() = withContext(Dispatchers.IO) { financeDao.getHomeBankAccountsOnce().map { it.toDomain() } }
  suspend fun getHomeBankTransferRequestsSnapshot() = withContext(Dispatchers.IO) { financeDao.getHomeBankTransferRequestsOnce().map { it.toDomain() } }
  suspend fun getHomeBankTransactionsSnapshot() = withContext(Dispatchers.IO) { financeDao.getHomeBankTransactionsOnce().map { it.toDomain() } }
  suspend fun getHomeBankRulesSnapshot() = withContext(Dispatchers.IO) { financeDao.getHomeBankRulesOnce().map { it.toDomain() } }
  suspend fun getFinanceAccessMembersSnapshot() = withContext(Dispatchers.IO) { financeDao.getFinanceAccessMembersOnce().map { it.toDomain() } }
  suspend fun getGovernanceRulesSnapshot(): FinanceGovernanceRules = withContext(Dispatchers.IO) {
    financeDao.getGovernanceRulesOnce().firstOrNull()?.toDomain() ?: FinanceGovernanceRules()
  }

  // Saves & Deletes
  suspend fun saveProfile(profile: FinancialProfile) = withContext(Dispatchers.IO) {
    val updated = profile.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      financeDao.upsertProfile(updated.toEntity())
      enqueue(ENTITY_PROFILE, updated.id, "UPSERT", updated.scope)
    }
  }

  suspend fun saveMoneyLocation(item: MoneyLocation) = withContext(Dispatchers.IO) {
    val updated = item.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      financeDao.upsertMoneyLocation(updated.toEntity())
      enqueue(ENTITY_LOCATION, updated.id, "UPSERT", updated.scope)
    }
  }

  suspend fun deleteMoneyLocation(id: String, scope: FinanceScope) = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.deleteMoneyLocationById(id)
      enqueue(ENTITY_LOCATION, id, "DELETE", scope)
    }
  }

  suspend fun saveRecurringDeposit(item: RecurringDeposit) = withContext(Dispatchers.IO) {
    val updated = item.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      financeDao.upsertRecurringDeposit(updated.toEntity())
      enqueue(ENTITY_DEPOSIT, updated.id, "UPSERT", updated.scope)
    }
  }

  suspend fun deleteRecurringDeposit(id: String, scope: FinanceScope) = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.deleteRecurringDepositById(id)
      enqueue(ENTITY_DEPOSIT, id, "DELETE", scope)
    }
  }

  suspend fun saveAccountTransaction(item: AccountTransaction) = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.upsertAccountTransaction(item.toEntity())
      enqueue(ENTITY_ACCOUNT_TX, item.id, "UPSERT", item.scope)
    }
  }

  suspend fun deleteAccountTransaction(id: String, scope: FinanceScope) = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.deleteAccountTransactionById(id)
      enqueue(ENTITY_ACCOUNT_TX, id, "DELETE", scope)
    }
  }

  suspend fun saveRecurringExpense(item: RecurringExpense) = withContext(Dispatchers.IO) {
    val updated = item.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      financeDao.upsertRecurringExpense(updated.toEntity())
      enqueue(ENTITY_EXPENSE, updated.id, "UPSERT", updated.scope)
    }
  }

  suspend fun deleteRecurringExpense(id: String, scope: FinanceScope) = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.deleteRecurringExpenseById(id)
      enqueue(ENTITY_EXPENSE, id, "DELETE", scope)
    }
  }

  suspend fun saveCreditCard(item: CreditCardAccount) = withContext(Dispatchers.IO) {
    val updated = item.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      financeDao.upsertCreditCard(updated.toEntity())
      enqueue(ENTITY_CREDIT_CARD, updated.id, "UPSERT", updated.scope)
    }
  }

  suspend fun deleteCreditCard(id: String, scope: FinanceScope) = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.deleteCreditCardById(id)
      enqueue(ENTITY_CREDIT_CARD, id, "DELETE", scope)
    }
  }

  suspend fun saveMilestone(item: CoupleMilestone) = withContext(Dispatchers.IO) {
    val updated = item.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      financeDao.upsertMilestone(updated.toEntity())
      enqueue(ENTITY_MILESTONE, updated.id, "UPSERT", updated.scope)
    }
  }

  suspend fun deleteMilestone(id: String, scope: FinanceScope) = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.deleteMilestoneById(id)
      enqueue(ENTITY_MILESTONE, id, "DELETE", scope)
    }
  }

  suspend fun saveFinanceWishlistItem(item: FinanceWishlistItem) = withContext(Dispatchers.IO) {
    val updated = item.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      financeDao.upsertFinanceWishlistItem(updated.toEntity())
      enqueue(ENTITY_WISHLIST, updated.id, "UPSERT", updated.scope)
    }
  }

  suspend fun deleteFinanceWishlistItem(id: String, scope: FinanceScope) = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.deleteFinanceWishlistItemById(id)
      enqueue(ENTITY_WISHLIST, id, "DELETE", scope)
    }
  }

  suspend fun saveGoalInstallment(item: GoalInstallment) = withContext(Dispatchers.IO) {
    val updated = item.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      financeDao.upsertGoalInstallment(updated.toEntity())
      enqueue(ENTITY_INSTALLMENT, updated.id, "UPSERT", updated.scope)
    }
  }

  suspend fun deleteGoalInstallment(id: String, scope: FinanceScope) = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.deleteGoalInstallmentById(id)
      enqueue(ENTITY_INSTALLMENT, id, "DELETE", scope)
    }
  }

  suspend fun saveReminder(item: ScheduledFinanceReminder) = withContext(Dispatchers.IO) {
    val updated = item.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      financeDao.upsertReminder(updated.toEntity())
      enqueue(ENTITY_REMINDER, updated.id, "UPSERT", updated.scope)
    }
  }

  suspend fun deleteReminder(id: String, scope: FinanceScope) = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.deleteReminderById(id)
      enqueue(ENTITY_REMINDER, id, "DELETE", scope)
    }
  }

  suspend fun saveMonthlyCheckIn(item: MonthlyCheckIn) = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.upsertMonthlyCheckIn(item.toEntity())
      enqueue(ENTITY_CHECKIN, item.id, "UPSERT", item.scope)
    }
  }

  suspend fun deleteMonthlyCheckIn(id: String, scope: FinanceScope) = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.deleteMonthlyCheckInById(id)
      enqueue(ENTITY_CHECKIN, id, "DELETE", scope)
    }
  }

  suspend fun saveHomeBankAccount(item: HomeBankAccount) = withContext(Dispatchers.IO) {
    val updated = item.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      financeDao.upsertHomeBankAccount(updated.toEntity())
      enqueue(ENTITY_HB_ACCOUNT, updated.id, "UPSERT")
    }
  }

  suspend fun deleteHomeBankAccount(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.deleteHomeBankAccountById(id)
      enqueue(ENTITY_HB_ACCOUNT, id, "DELETE")
    }
  }

  suspend fun saveHomeBankTransferRequest(item: HomeBankTransferRequest) = withContext(Dispatchers.IO) {
    val updated = item.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      financeDao.upsertHomeBankTransferRequest(updated.toEntity())
      enqueue(ENTITY_HB_REQUEST, updated.id, "UPSERT")
    }
  }

  suspend fun deleteHomeBankTransferRequest(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.deleteHomeBankTransferRequestById(id)
      enqueue(ENTITY_HB_REQUEST, id, "DELETE")
    }
  }

  suspend fun saveHomeBankTransaction(item: HomeBankTransaction) = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.upsertHomeBankTransaction(item.toEntity())
      enqueue(ENTITY_HB_TX, item.id, "UPSERT")
    }
  }

  suspend fun saveHomeBankRule(item: HomeBankRule) = withContext(Dispatchers.IO) {
    val updated = item.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      financeDao.upsertHomeBankRule(updated.toEntity())
      enqueue(ENTITY_HB_RULE, updated.id, "UPSERT")
    }
  }

  suspend fun deleteHomeBankRule(id: String) = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.deleteHomeBankRuleById(id)
      enqueue(ENTITY_HB_RULE, id, "DELETE")
    }
  }

  suspend fun saveFinanceAccessMember(item: FinanceAccessMember) = withContext(Dispatchers.IO) {
    val updated = item.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      financeDao.upsertFinanceAccessMember(updated.toEntity())
      enqueue(ENTITY_ACCESS_MEMBER, updated.id, "UPSERT")
    }
  }

  suspend fun saveGovernanceRules(rules: FinanceGovernanceRules) = withContext(Dispatchers.IO) {
    val updated = rules.copy(updatedAtMillis = System.currentTimeMillis())
    database.withTransaction {
      financeDao.upsertGovernanceRules(updated.toEntity())
      enqueue(ENTITY_GOVERNANCE, updated.id, "UPSERT")
    }
  }

  // Cloud snapshot merge helpers (preserve different scopes cleanly)
  suspend fun applyCloudProfilesSnapshot(scope: FinanceScope, items: List<FinancialProfile>) = withContext(Dispatchers.IO) {
    val all = financeDao.getProfilesOnce().map { it.toDomain() }
    val otherScope = all.filter { it.scope != scope }
    val sameScopeLocal = all.filter { it.scope == scope }
    val merged = mergeWithPending(ENTITY_PROFILE, items.map { it.copy(scope = scope) }, sameScopeLocal) { it.id }
    val next = (otherScope + merged).map { it.toEntity() }
    database.withTransaction {
      financeDao.clearProfiles()
      if (next.isNotEmpty()) financeDao.upsertProfiles(next)
    }
  }

  suspend fun applyCloudMoneyLocationsSnapshot(scope: FinanceScope, items: List<MoneyLocation>) = withContext(Dispatchers.IO) {
    val all = financeDao.getMoneyLocationsOnce().map { it.toDomain() }
    val otherScope = all.filter { it.scope != scope }
    val sameScopeLocal = all.filter { it.scope == scope }
    val merged = mergeWithPending(ENTITY_LOCATION, items.map { it.copy(scope = scope) }, sameScopeLocal) { it.id }
    val next = (otherScope + merged).map { it.toEntity() }
    database.withTransaction {
      financeDao.clearMoneyLocations()
      if (next.isNotEmpty()) financeDao.upsertMoneyLocations(next)
    }
  }

  suspend fun applyCloudRecurringDepositsSnapshot(scope: FinanceScope, items: List<RecurringDeposit>) = withContext(Dispatchers.IO) {
    val all = financeDao.getRecurringDepositsOnce().map { it.toDomain() }
    val otherScope = all.filter { it.scope != scope }
    val sameScopeLocal = all.filter { it.scope == scope }
    val merged = mergeWithPending(ENTITY_DEPOSIT, items.map { it.copy(scope = scope) }, sameScopeLocal) { it.id }
    val next = (otherScope + merged).map { it.toEntity() }
    database.withTransaction {
      financeDao.clearRecurringDeposits()
      if (next.isNotEmpty()) financeDao.upsertRecurringDeposits(next)
    }
  }

  suspend fun applyCloudAccountTransactionsSnapshot(scope: FinanceScope, items: List<AccountTransaction>) = withContext(Dispatchers.IO) {
    val all = financeDao.getAccountTransactionsOnce().map { it.toDomain() }
    val otherScope = all.filter { it.scope != scope }
    val sameScopeLocal = all.filter { it.scope == scope }
    val merged = mergeWithPending(ENTITY_ACCOUNT_TX, items.map { it.copy(scope = scope) }, sameScopeLocal) { it.id }
    val next = (otherScope + merged).map { it.toEntity() }
    database.withTransaction {
      financeDao.clearAccountTransactions()
      if (next.isNotEmpty()) financeDao.upsertAccountTransactions(next)
    }
  }

  suspend fun applyCloudRecurringExpensesSnapshot(scope: FinanceScope, items: List<RecurringExpense>) = withContext(Dispatchers.IO) {
    val all = financeDao.getRecurringExpensesOnce().map { it.toDomain() }
    val otherScope = all.filter { it.scope != scope }
    val sameScopeLocal = all.filter { it.scope == scope }
    val merged = mergeWithPending(ENTITY_EXPENSE, items.map { it.copy(scope = scope) }, sameScopeLocal) { it.id }
    val next = (otherScope + merged).map { it.toEntity() }
    database.withTransaction {
      financeDao.clearRecurringExpenses()
      if (next.isNotEmpty()) financeDao.upsertRecurringExpenses(next)
    }
  }

  suspend fun applyCloudCreditCardsSnapshot(scope: FinanceScope, items: List<CreditCardAccount>) = withContext(Dispatchers.IO) {
    val all = financeDao.getCreditCardsOnce().map { it.toDomain() }
    val otherScope = all.filter { it.scope != scope }
    val sameScopeLocal = all.filter { it.scope == scope }
    val merged = mergeWithPending(ENTITY_CREDIT_CARD, items.map { it.copy(scope = scope) }, sameScopeLocal) { it.id }
    val next = (otherScope + merged).map { it.toEntity() }
    database.withTransaction {
      financeDao.clearCreditCards()
      if (next.isNotEmpty()) financeDao.upsertCreditCards(next)
    }
  }

  suspend fun applyCloudMilestonesSnapshot(scope: FinanceScope, items: List<CoupleMilestone>) = withContext(Dispatchers.IO) {
    val all = financeDao.getMilestonesOnce().map { it.toDomain() }
    val otherScope = all.filter { it.scope != scope }
    val sameScopeLocal = all.filter { it.scope == scope }
    val merged = mergeWithPending(ENTITY_MILESTONE, items.map { it.copy(scope = scope) }, sameScopeLocal) { it.id }
    val next = (otherScope + merged).map { it.toEntity() }
    database.withTransaction {
      financeDao.clearMilestones()
      if (next.isNotEmpty()) financeDao.upsertMilestones(next)
    }
  }

  suspend fun applyCloudFinanceWishlistSnapshot(scope: FinanceScope, items: List<FinanceWishlistItem>) = withContext(Dispatchers.IO) {
    val all = financeDao.getFinanceWishlistOnce().map { it.toDomain() }
    val otherScope = all.filter { it.scope != scope }
    val sameScopeLocal = all.filter { it.scope == scope }
    val merged = mergeWithPending(ENTITY_WISHLIST, items.map { it.copy(scope = scope) }, sameScopeLocal) { it.id }
    val next = (otherScope + merged).map { it.toEntity() }
    database.withTransaction {
      financeDao.clearFinanceWishlist()
      if (next.isNotEmpty()) financeDao.upsertFinanceWishlistItems(next)
    }
  }

  suspend fun applyCloudGoalInstallmentsSnapshot(scope: FinanceScope, items: List<GoalInstallment>) = withContext(Dispatchers.IO) {
    val all = financeDao.getGoalInstallmentsOnce().map { it.toDomain() }
    val otherScope = all.filter { it.scope != scope }
    val sameScopeLocal = all.filter { it.scope == scope }
    val merged = mergeWithPending(ENTITY_INSTALLMENT, items.map { it.copy(scope = scope) }, sameScopeLocal) { it.id }
    val next = (otherScope + merged).map { it.toEntity() }
    database.withTransaction {
      financeDao.clearGoalInstallments()
      if (next.isNotEmpty()) financeDao.upsertGoalInstallments(next)
    }
  }

  suspend fun applyCloudRemindersSnapshot(scope: FinanceScope, items: List<ScheduledFinanceReminder>) = withContext(Dispatchers.IO) {
    val all = financeDao.getRemindersOnce().map { it.toDomain() }
    val otherScope = all.filter { it.scope != scope }
    val sameScopeLocal = all.filter { it.scope == scope }
    val merged = mergeWithPending(ENTITY_REMINDER, items.map { it.copy(scope = scope) }, sameScopeLocal) { it.id }
    val next = (otherScope + merged).map { it.toEntity() }
    database.withTransaction {
      financeDao.clearReminders()
      if (next.isNotEmpty()) financeDao.upsertReminders(next)
    }
  }

  suspend fun applyCloudMonthlyCheckInsSnapshot(scope: FinanceScope, items: List<MonthlyCheckIn>) = withContext(Dispatchers.IO) {
    val all = financeDao.getMonthlyCheckInsOnce().map { it.toDomain() }
    val otherScope = all.filter { it.scope != scope }
    val sameScopeLocal = all.filter { it.scope == scope }
    val merged = mergeWithPending(ENTITY_CHECKIN, items.map { it.copy(scope = scope) }, sameScopeLocal) { it.id }
    val next = (otherScope + merged).map { it.toEntity() }
    database.withTransaction {
      financeDao.clearMonthlyCheckIns()
      if (next.isNotEmpty()) financeDao.upsertMonthlyCheckIns(next)
    }
  }

  suspend fun applyCloudHomeBankAccountsSnapshot(items: List<HomeBankAccount>) = withContext(Dispatchers.IO) {
    val existing = financeDao.getHomeBankAccountsOnce().map { it.toDomain() }
    val merged = mergeWithPending(ENTITY_HB_ACCOUNT, items, existing) { it.id }.map { it.toEntity() }
    database.withTransaction {
      financeDao.clearHomeBankAccounts()
      if (merged.isNotEmpty()) financeDao.upsertHomeBankAccounts(merged)
    }
  }

  suspend fun applyCloudHomeBankRequestsSnapshot(items: List<HomeBankTransferRequest>) = withContext(Dispatchers.IO) {
    val existing = financeDao.getHomeBankTransferRequestsOnce().map { it.toDomain() }
    val merged = mergeWithPending(ENTITY_HB_REQUEST, items, existing) { it.id }.map { it.toEntity() }
    database.withTransaction {
      financeDao.clearHomeBankTransferRequests()
      if (merged.isNotEmpty()) financeDao.upsertHomeBankTransferRequests(merged)
    }
  }

  suspend fun applyCloudHomeBankTransactionsSnapshot(items: List<HomeBankTransaction>) = withContext(Dispatchers.IO) {
    val existing = financeDao.getHomeBankTransactionsOnce().map { it.toDomain() }
    val merged = mergeWithPending(ENTITY_HB_TX, items, existing) { it.id }.map { it.toEntity() }
    database.withTransaction {
      financeDao.clearHomeBankTransactions()
      if (merged.isNotEmpty()) financeDao.upsertHomeBankTransactions(merged)
    }
  }

  suspend fun applyCloudHomeBankRulesSnapshot(items: List<HomeBankRule>) = withContext(Dispatchers.IO) {
    val existing = financeDao.getHomeBankRulesOnce().map { it.toDomain() }
    val merged = mergeWithPending(ENTITY_HB_RULE, items, existing) { it.id }.map { it.toEntity() }
    database.withTransaction {
      financeDao.clearHomeBankRules()
      if (merged.isNotEmpty()) financeDao.upsertHomeBankRules(merged)
    }
  }

  suspend fun applyCloudAccessMembersSnapshot(items: List<FinanceAccessMember>) = withContext(Dispatchers.IO) {
    val existing = financeDao.getFinanceAccessMembersOnce().map { it.toDomain() }
    val merged = mergeWithPending(ENTITY_ACCESS_MEMBER, items, existing) { it.id }.map { it.toEntity() }
    database.withTransaction {
      financeDao.clearFinanceAccessMembers()
      if (merged.isNotEmpty()) financeDao.upsertFinanceAccessMembers(merged)
    }
  }

  suspend fun applyCloudGovernanceRules(rules: FinanceGovernanceRules) = withContext(Dispatchers.IO) {
    val ops = syncQueueDao.getOperationsForEntityType(ENTITY_GOVERNANCE)
    if (ops.isNotEmpty()) return@withContext
    database.withTransaction {
      financeDao.upsertGovernanceRules(rules.toEntity())
    }
  }

  suspend fun clearAllFinanceData() = withContext(Dispatchers.IO) {
    database.withTransaction {
      financeDao.clearProfiles()
      financeDao.clearMoneyLocations()
      financeDao.clearRecurringDeposits()
      financeDao.clearAccountTransactions()
      financeDao.clearRecurringExpenses()
      financeDao.clearCreditCards()
      financeDao.clearMilestones()
      financeDao.clearFinanceWishlist()
      financeDao.clearGoalInstallments()
      financeDao.clearReminders()
      financeDao.clearMonthlyCheckIns()
      financeDao.clearHomeBankAccounts()
      financeDao.clearHomeBankTransferRequests()
      financeDao.clearHomeBankTransactions()
      financeDao.clearHomeBankRules()
      financeDao.clearFinanceAccessMembers()
      financeDao.clearGovernanceRules()
      syncQueueDao.deleteByEntityTypes(ALL_FINANCE_ENTITY_TYPES)
    }
  }

  companion object {
    const val ENTITY_PROFILE = "FINANCE_PROFILE"
    const val ENTITY_LOCATION = "FINANCE_LOCATION"
    const val ENTITY_DEPOSIT = "FINANCE_DEPOSIT"
    const val ENTITY_ACCOUNT_TX = "FINANCE_ACCOUNT_TX"
    const val ENTITY_EXPENSE = "FINANCE_EXPENSE"
    const val ENTITY_CREDIT_CARD = "FINANCE_CREDIT_CARD"
    const val ENTITY_MILESTONE = "FINANCE_MILESTONE"
    const val ENTITY_WISHLIST = "FINANCE_WISHLIST"
    const val ENTITY_INSTALLMENT = "FINANCE_INSTALLMENT"
    const val ENTITY_REMINDER = "FINANCE_REMINDER"
    const val ENTITY_CHECKIN = "FINANCE_CHECKIN"
    const val ENTITY_HB_ACCOUNT = "HOME_BANK_ACCOUNT"
    const val ENTITY_HB_REQUEST = "HOME_BANK_REQUEST"
    const val ENTITY_HB_TX = "HOME_BANK_TX"
    const val ENTITY_HB_RULE = "HOME_BANK_RULE"
    const val ENTITY_ACCESS_MEMBER = "FINANCE_ACCESS_MEMBER"
    const val ENTITY_GOVERNANCE = "FINANCE_GOVERNANCE"

    val ALL_FINANCE_ENTITY_TYPES = listOf(
      ENTITY_PROFILE,
      ENTITY_LOCATION,
      ENTITY_DEPOSIT,
      ENTITY_ACCOUNT_TX,
      ENTITY_EXPENSE,
      ENTITY_CREDIT_CARD,
      ENTITY_MILESTONE,
      ENTITY_WISHLIST,
      ENTITY_INSTALLMENT,
      ENTITY_REMINDER,
      ENTITY_CHECKIN,
      ENTITY_HB_ACCOUNT,
      ENTITY_HB_REQUEST,
      ENTITY_HB_TX,
      ENTITY_HB_RULE,
      ENTITY_ACCESS_MEMBER,
      ENTITY_GOVERNANCE
    )
  }
}
