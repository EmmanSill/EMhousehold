package com.example.familyos.ui.delegates

import android.graphics.Bitmap
import com.example.familyos.data.remote.FinanceCloudRepository
import com.example.familyos.data.repository.FinanceRepository
import com.example.familyos.domain.BuyVsSaveVerdict
import com.example.familyos.domain.CashFlowSummary
import com.example.familyos.domain.FinanceAiAdvisorEngine
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.domain.GiftBudgetPlan
import com.example.familyos.domain.HomeBankBackingAudit
import com.example.familyos.finance.domain.BudgetAndSinkingFundsReport
import com.example.familyos.finance.domain.FinanceAnalyticsAndForecastEngine
import com.example.familyos.finance.domain.FinanceDataFilterEngine
import com.example.familyos.finance.domain.FinanceForecastResult
import com.example.familyos.finance.domain.FinanceTransactionFilter
import com.example.familyos.finance.domain.HouseholdFinanceAlert
import com.example.familyos.finance.domain.MoneyLocationsPortfolioSummary
import com.example.familyos.finance.domain.PocketMoneyAnalyticsReport
import com.example.familyos.model.*
import com.example.familyos.ui.HouseholdAccessState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

enum class FinanceHubTab(val label: String, val spaceTabIndex: Int) {
  OVERVIEW("Overview", 0),
  CASH_FLOW("Accounts & Ledger", 1),
  BILLS_CARDS("Bills & Cards", 1),
  BUDGET_FORECAST("Budget & Forecast", 2),
  FORESIGHT("Foresight", 2),
  HOME_BANK("Home Bank", 3),
  GOALS("Goals & Buy", 3),
  WEALTH_ECO("Wealth & Eco", 4),
  AI_GUARDRAILS("AI & Rules", 4);

  companion object {
    fun subTabsForSpaceTab(
      spaceTabIndex: Int,
      scope: FinanceScope
    ): List<FinanceHubTab> = when (spaceTabIndex) {
      0 -> listOf(OVERVIEW)
      1 -> listOf(CASH_FLOW, BILLS_CARDS)
      2 -> listOf(BUDGET_FORECAST, FORESIGHT)
      3 -> if (scope == FinanceScope.PERSONAL_PRIVATE) listOf(GOALS) else listOf(HOME_BANK, GOALS)
      4 -> listOf(WEALTH_ECO, AI_GUARDRAILS)
      else -> listOf(OVERVIEW)
    }

    fun defaultForSpaceTab(
      spaceTabIndex: Int,
      scope: FinanceScope
    ): FinanceHubTab = subTabsForSpaceTab(spaceTabIndex, scope).first()
  }
}

sealed interface ForesightAiUiState {
  data object Idle : ForesightAiUiState
  data class Loading(val statusMessage: String) : ForesightAiUiState
  data class Success(val plan: com.example.familyos.finance.domain.FinanceForesightAiPlan) : ForesightAiUiState
  data class Error(val message: String) : ForesightAiUiState
}

data class BuyVsSaveQueueRow(
  val item: FinanceWishlistItem,
  val verdict: BuyVsSaveVerdict
)

class FinanceStateDelegate(
  private val scope: CoroutineScope,
  private val financeRepo: FinanceRepository,
  private val financeCloudRepo: FinanceCloudRepository,
  private val authSessionState: StateFlow<AuthSessionState>,
  private val householdAccessState: StateFlow<HouseholdAccessState>,
  private val activePersonId: StateFlow<String>,
  private val familyMembers: StateFlow<List<FamilyMember>>,
  private val foodBudget: StateFlow<FoodBudget>,
  private val groceryItems: StateFlow<List<GroceryItem>>,
  private val giftBudgetPlan: StateFlow<GiftBudgetPlan>,
  private val currentActorAttribution: () -> Triple<String, String, String>,
  private val onPublishCloudActivity: (
    clearQueueEntities: List<Pair<String, String>>,
    category: ActivityCategory?,
    action: ActivityAction,
    summary: String?,
    deepLink: String?,
    block: suspend (householdId: String, memberUids: List<String>) -> Unit
  ) -> Unit,
  private val activeCloudContext: () -> Pair<String, List<String>>?,
  private val onClearSyncQueueEntity: suspend (entityType: String, entityId: String) -> Unit,
  private val onRedeemChorePointsForAllowance: (memberId: String, memberName: String, title: String, points: Int) -> Unit,
  private val showBanner: (String) -> Unit,
  private val deviceNotificationPrefs: StateFlow<DeviceNotificationPreferences> =
    MutableStateFlow(DeviceNotificationPreferences()),
  private val actorGovernance: StateFlow<ActorGovernanceContext> =
    MutableStateFlow(ActorGovernanceContext(isFoundingCreator = true)),
  private val onSyncMemberFinanceAccessToPolicy: (FinanceAccessMember) -> Unit = {}
) {

  private val _activeScope = MutableStateFlow(FinanceScope.FAMILY_SHARED)
  val activeScope: StateFlow<FinanceScope> = _activeScope.asStateFlow()

  private val _selectedTab = MutableStateFlow(FinanceHubTab.OVERVIEW)
  val selectedTab: StateFlow<FinanceHubTab> = _selectedTab.asStateFlow()

  private val _aiState = MutableStateFlow<FinanceAiUiState>(FinanceAiUiState.Idle)
  val aiState: StateFlow<FinanceAiUiState> = _aiState.asStateFlow()

  private val _foresightScenario = MutableStateFlow(com.example.familyos.finance.domain.ForesightScenarioInput())
  val foresightScenario: StateFlow<com.example.familyos.finance.domain.ForesightScenarioInput> =
    _foresightScenario.asStateFlow()

  private val _foresightAiState = MutableStateFlow<ForesightAiUiState>(ForesightAiUiState.Idle)
  val foresightAiState: StateFlow<ForesightAiUiState> = _foresightAiState.asStateFlow()

  private val _duplicateTxWarning = MutableStateFlow<String?>(null)
  val duplicateTxWarning: StateFlow<String?> = _duplicateTxWarning.asStateFlow()

  private val _governanceSecurity = MutableStateFlow(FinanceGovernanceSecurity())
  val governanceSecurity: StateFlow<FinanceGovernanceSecurity> = _governanceSecurity.asStateFlow()

  private var aiJob: Job? = null
  private var foresightAiJob: Job? = null

  private fun currentUid(): String = (authSessionState.value as? AuthSessionState.SignedIn)?.uid.orEmpty()

  private fun <T> scopeFilterFlow(
    source: kotlinx.coroutines.flow.Flow<List<T>>,
    scopeOf: (T) -> FinanceScope,
    ownerUidOf: (T) -> String
  ): StateFlow<List<T>> = combine(source, _activeScope, authSessionState) { items, activeScp, auth ->
    val uid = (auth as? AuthSessionState.SignedIn)?.uid.orEmpty()
    items.filter { item ->
      val itemScope = scopeOf(item)
      if (itemScope != activeScp) return@filter false
      if (itemScope == FinanceScope.PERSONAL_PRIVATE) {
        val owner = ownerUidOf(item)
        uid.isBlank() || owner.isBlank() || owner == uid
      } else {
        true
      }
    }
  }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val profiles: StateFlow<List<FinancialProfile>> = scopeFilterFlow(
    financeRepo.profiles, { it.scope }, { it.ownerUid.ifBlank { it.userId } }
  )
  val moneyLocations: StateFlow<List<MoneyLocation>> = scopeFilterFlow(
    financeRepo.moneyLocations, { it.scope }, { it.ownerUid.ifBlank { it.userId } }
  )
  val recurringDeposits: StateFlow<List<RecurringDeposit>> = scopeFilterFlow(
    financeRepo.recurringDeposits, { it.scope }, { it.ownerUid.ifBlank { it.userId } }
  )
  val accountTransactions: StateFlow<List<AccountTransaction>> = scopeFilterFlow(
    financeRepo.accountTransactions, { it.scope }, { it.ownerUid.ifBlank { it.userId } }
  )
  val recurringExpenses: StateFlow<List<RecurringExpense>> = scopeFilterFlow(
    financeRepo.recurringExpenses, { it.scope }, { it.ownerUid.ifBlank { it.userId } }
  )
  val creditCards: StateFlow<List<CreditCardAccount>> = scopeFilterFlow(
    financeRepo.creditCards, { it.scope }, { it.ownerUid.ifBlank { it.userId } }
  )
  val milestones: StateFlow<List<CoupleMilestone>> = scopeFilterFlow(
    financeRepo.milestones, { it.scope }, { it.ownerUid.ifBlank { it.userId } }
  )
  val financeWishlist: StateFlow<List<FinanceWishlistItem>> = scopeFilterFlow(
    financeRepo.financeWishlist, { it.scope }, { it.ownerUid.ifBlank { it.userId } }
  )
  val goalInstallments: StateFlow<List<GoalInstallment>> = scopeFilterFlow(
    financeRepo.goalInstallments, { it.scope }, { it.ownerUid.ifBlank { it.userId } }
  )
  val reminders: StateFlow<List<ScheduledFinanceReminder>> = scopeFilterFlow(
    financeRepo.reminders, { it.scope }, { it.ownerUid.ifBlank { it.userId } }
  )
  val monthlyCheckIns: StateFlow<List<MonthlyCheckIn>> = scopeFilterFlow(
    financeRepo.monthlyCheckIns, { it.scope }, { it.ownerUid.ifBlank { it.userId } }
  )

  val homeBankAccounts: StateFlow<List<HomeBankAccount>> =
    financeRepo.homeBankAccounts.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val homeBankTransferRequests: StateFlow<List<HomeBankTransferRequest>> =
    financeRepo.homeBankTransferRequests.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val homeBankTransactions: StateFlow<List<HomeBankTransaction>> =
    financeRepo.homeBankTransactions.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val homeBankRules: StateFlow<List<HomeBankRule>> =
    financeRepo.homeBankRules.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val financeAccessMembers: StateFlow<List<FinanceAccessMember>> =
    financeRepo.financeAccessMembers.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val governanceRules: StateFlow<FinanceGovernanceRules> =
    financeRepo.governanceRules.stateIn(scope, SharingStarted.WhileSubscribed(5000), FinanceGovernanceRules())

  val activeProfile: StateFlow<FinancialProfile?> = combine(profiles) { arr ->
    @Suppress("UNCHECKED_CAST")
    (arr[0] as List<FinancialProfile>).firstOrNull()
  }.stateIn(scope, SharingStarted.WhileSubscribed(5000), null)

  val purchasedGrocerySpendCents: StateFlow<Long> = groceryItems.let { flow ->
    combine(flow) { arr ->
      @Suppress("UNCHECKED_CAST")
      val list = arr[0] as List<GroceryItem>
      list.filter { it.isPurchased }.sumOf { item ->
        val cost = if (item.actualCostCents > 0) item.actualCostCents else item.estimatedCostCents
        cost.toLong().coerceAtLeast(0L)
      }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), 0L)
  }

  val cashFlowSummary: StateFlow<CashFlowSummary> = combine(
    activeProfile,
    moneyLocations,
    recurringDeposits,
    recurringExpenses,
    creditCards,
    milestones,
    foodBudget,
    purchasedGrocerySpendCents,
    giftBudgetPlan
  ) { arr ->
    FinanceCalculationEngine.computeCashFlowSummary(
      profile = arr[0] as FinancialProfile?,
      locations = @Suppress("UNCHECKED_CAST") (arr[1] as List<MoneyLocation>),
      deposits = @Suppress("UNCHECKED_CAST") (arr[2] as List<RecurringDeposit>),
      expenses = @Suppress("UNCHECKED_CAST") (arr[3] as List<RecurringExpense>),
      creditCards = @Suppress("UNCHECKED_CAST") (arr[4] as List<CreditCardAccount>),
      milestones = @Suppress("UNCHECKED_CAST") (arr[5] as List<CoupleMilestone>),
      foodBudget = arr[6] as FoodBudget,
      purchasedGroceriesThisMonthCents = arr[7] as Long,
      annualGiftBudgetCents = (arr[8] as GiftBudgetPlan).totalAllocatedCents.toLong()
    )
  }.stateIn(
    scope,
    SharingStarted.WhileSubscribed(5000),
    FinanceCalculationEngine.computeCashFlowSummary(
      profile = null,
      locations = emptyList(),
      deposits = emptyList(),
      expenses = emptyList(),
      creditCards = emptyList(),
      milestones = emptyList(),
      foodBudget = FoodBudget(),
      purchasedGroceriesThisMonthCents = 0L,
      annualGiftBudgetCents = 0L
    )
  )

  val buyVsSaveQueue: StateFlow<List<BuyVsSaveQueueRow>> =
    combine(financeWishlist, cashFlowSummary) { items, summary ->
      items
        .sortedWith(compareBy<FinanceWishlistItem> { it.purchased }.thenBy { it.priorityRank }.thenBy { it.priority.sortRank })
        .map { item -> BuyVsSaveQueueRow(item, FinanceCalculationEngine.evaluateBuyVsSave(item, summary)) }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val homeBankBackingAudit: StateFlow<HomeBankBackingAudit> =
    combine(financeRepo.moneyLocations, homeBankAccounts, governanceRules) { allLocations, accounts, rules ->
      val sharedLocations = allLocations.filter { it.scope == FinanceScope.FAMILY_SHARED }
      FinanceCalculationEngine.auditHomeBankBacking(sharedLocations, accounts, rules)
    }.stateIn(
      scope,
      SharingStarted.WhileSubscribed(5000),
      HomeBankBackingAudit(0L, 0L, 0L, 0L, 10_000L, isFullyBacked = true, isAboveTreasuryFloor = false)
    )

  val pendingTransferCount: StateFlow<Int> = combine(homeBankTransferRequests) { arr ->
    @Suppress("UNCHECKED_CAST")
    (arr[0] as List<HomeBankTransferRequest>).count {
      it.status == TransferRequestStatus.PENDING_REAL_ACTION || it.status == TransferRequestStatus.MARKED_PAID
    }
  }.stateIn(scope, SharingStarted.WhileSubscribed(5000), 0)

  private val _transactionFilter = MutableStateFlow(FinanceTransactionFilter())
  val transactionFilter: StateFlow<FinanceTransactionFilter> = _transactionFilter.asStateFlow()

  val filteredTransactions: StateFlow<List<AccountTransaction>> = combine(
    accountTransactions,
    _transactionFilter,
    moneyLocations
  ) { txs, filter, locs ->
    val nameMap = locs.associate { it.id to it.name }
    FinanceDataFilterEngine.filterAndSortTransactions(txs, filter, nameMap)
  }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val moneyLocationsPortfolio: StateFlow<MoneyLocationsPortfolioSummary> = combine(moneyLocations) { arr ->
    @Suppress("UNCHECKED_CAST")
    FinanceDataFilterEngine.summarizeMoneyLocations(arr[0] as List<MoneyLocation>)
  }.stateIn(
    scope,
    SharingStarted.WhileSubscribed(5000),
    MoneyLocationsPortfolioSummary(0L, 0L, 0L, 0L, 0.0, emptyList())
  )

  val forecast12Month: StateFlow<FinanceForecastResult> = combine(
    cashFlowSummary,
    moneyLocations,
    creditCards,
    milestones
  ) { sum, locs, cards, ms ->
    FinanceAnalyticsAndForecastEngine.compute12MonthForecast(sum, locs, cards, ms)
  }.stateIn(
    scope,
    SharingStarted.WhileSubscribed(5000),
    FinanceForecastResult(emptyList(), 0L, 0L, 0L, 0L, 0L, 0L)
  )

  val budgetAndSinkingFunds: StateFlow<BudgetAndSinkingFundsReport> = combine(
    cashFlowSummary,
    recurringExpenses,
    accountTransactions,
    milestones,
    financeWishlist,
    foodBudget,
    purchasedGrocerySpendCents,
    giftBudgetPlan
  ) { arr ->
    FinanceAnalyticsAndForecastEngine.computeBudgetAndSinkingFunds(
      summary = arr[0] as CashFlowSummary,
      expenses = @Suppress("UNCHECKED_CAST") (arr[1] as List<RecurringExpense>),
      transactions = @Suppress("UNCHECKED_CAST") (arr[2] as List<AccountTransaction>),
      milestones = @Suppress("UNCHECKED_CAST") (arr[3] as List<CoupleMilestone>),
      wishlistItems = @Suppress("UNCHECKED_CAST") (arr[4] as List<FinanceWishlistItem>),
      foodBudget = arr[5] as FoodBudget,
      purchasedGroceriesThisMonthCents = arr[6] as Long,
      annualGiftBudgetCents = (arr[7] as GiftBudgetPlan).totalAllocatedCents.toLong()
    )
  }.stateIn(
    scope,
    SharingStarted.WhileSubscribed(5000),
    BudgetAndSinkingFundsReport(emptyList(), emptyList(), 0L, 0L, 0L, 0L)
  )

  val financeAlerts: StateFlow<List<HouseholdFinanceAlert>> = combine(
    cashFlowSummary,
    recurringExpenses,
    creditCards,
    homeBankBackingAudit,
    pendingTransferCount,
    activeProfile
  ) { arr ->
    FinanceAnalyticsAndForecastEngine.evaluateHouseholdFinanceAlerts(
      summary = arr[0] as CashFlowSummary,
      expenses = @Suppress("UNCHECKED_CAST") (arr[1] as List<RecurringExpense>),
      creditCards = @Suppress("UNCHECKED_CAST") (arr[2] as List<CreditCardAccount>),
      backingAudit = arr[3] as HomeBankBackingAudit,
      pendingTransferCount = arr[4] as Int,
      currencyCode = (arr[5] as FinancialProfile?)?.currencyCode?.ifBlank { "USD" } ?: "USD"
    )
  }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val pocketMoneyAnalytics: StateFlow<PocketMoneyAnalyticsReport> = combine(homeBankAccounts) { arr ->
    @Suppress("UNCHECKED_CAST")
    FinanceAnalyticsAndForecastEngine.computePocketMoneyAnalytics(arr[0] as List<HomeBankAccount>)
  }.stateIn(
    scope,
    SharingStarted.WhileSubscribed(5000),
    PocketMoneyAnalyticsReport(0L, 0L, 0L, 0L, 0L, 0, 0, 0, 0L, emptyList())
  )

  val dashboardChartsState: StateFlow<com.example.familyos.finance.domain.FinanceDashboardChartsState> = combine(
    cashFlowSummary,
    forecast12Month,
    budgetAndSinkingFunds,
    creditCards,
    pocketMoneyAnalytics,
    homeBankBackingAudit,
    activeProfile
  ) { arr ->
    com.example.familyos.finance.domain.FinanceForesightEngine.computeDashboardChartsState(
      summary = arr[0] as CashFlowSummary,
      forecast12Month = arr[1] as FinanceForecastResult,
      budgetReport = arr[2] as BudgetAndSinkingFundsReport,
      creditCards = @Suppress("UNCHECKED_CAST") (arr[3] as List<CreditCardAccount>),
      pocketMoney = arr[4] as PocketMoneyAnalyticsReport,
      backingAudit = arr[5] as HomeBankBackingAudit,
      activeProfile = arr[6] as FinancialProfile?
    )
  }.stateIn(
    scope,
    SharingStarted.WhileSubscribed(5000),
    com.example.familyos.finance.domain.FinanceForesightEngine.computeDashboardChartsState(
      summary = cashFlowSummary.value,
      forecast12Month = forecast12Month.value,
      budgetReport = budgetAndSinkingFunds.value,
      creditCards = emptyList(),
      pocketMoney = pocketMoneyAnalytics.value,
      backingAudit = homeBankBackingAudit.value,
      activeProfile = null
    )
  )

  val foresightReport: StateFlow<com.example.familyos.finance.domain.ForesightProjectionReport> = combine(
    cashFlowSummary,
    moneyLocations,
    recurringDeposits,
    recurringExpenses,
    creditCards,
    milestones,
    homeBankBackingAudit,
    _foresightScenario,
    deviceNotificationPrefs,
    activeProfile
  ) { arr ->
    com.example.familyos.finance.domain.FinanceForesightEngine.computeForesightReport(
      summary = arr[0] as CashFlowSummary,
      locations = @Suppress("UNCHECKED_CAST") (arr[1] as List<MoneyLocation>),
      deposits = @Suppress("UNCHECKED_CAST") (arr[2] as List<RecurringDeposit>),
      expenses = @Suppress("UNCHECKED_CAST") (arr[3] as List<RecurringExpense>),
      creditCards = @Suppress("UNCHECKED_CAST") (arr[4] as List<CreditCardAccount>),
      milestones = @Suppress("UNCHECKED_CAST") (arr[5] as List<CoupleMilestone>),
      backingAudit = arr[6] as HomeBankBackingAudit,
      scenario = arr[7] as com.example.familyos.finance.domain.ForesightScenarioInput,
      prefs = arr[8] as DeviceNotificationPreferences,
      currencyCode = (arr[9] as FinancialProfile?)?.currencyCode?.ifBlank { "USD" } ?: "USD"
    )
  }.stateIn(
    scope,
    SharingStarted.WhileSubscribed(5000),
    com.example.familyos.finance.domain.FinanceForesightEngine.computeForesightReport(
      summary = cashFlowSummary.value,
      locations = emptyList(),
      deposits = emptyList(),
      expenses = emptyList(),
      creditCards = emptyList(),
      milestones = emptyList(),
      backingAudit = homeBankBackingAudit.value,
      scenario = com.example.familyos.finance.domain.ForesightScenarioInput()
    )
  )

  val activeAccessMember: StateFlow<FinanceAccessMember> = combine(
    financeAccessMembers,
    authSessionState,
    householdAccessState,
    activePersonId,
    familyMembers,
    actorGovernance
  ) { arr ->
    @Suppress("UNCHECKED_CAST")
    val accessList = arr[0] as List<FinanceAccessMember>
    val auth = arr[1] as AuthSessionState
    val hhAccess = arr[2] as HouseholdAccessState
    val personId = arr[3] as String
    @Suppress("UNCHECKED_CAST")
    val members = arr[4] as List<FamilyMember>
    val gov = arr[5] as ActorGovernanceContext

    if (gov.isPreviewMode) {
      return@combine gov.effectiveProfile.toFinanceAccessMember(isHouseholdCreator = false)
    }

    val targetMemberId = gov.actorMemberId.ifBlank { personId }
    val uid = (auth as? AuthSessionState.SignedIn)?.uid.orEmpty().ifBlank { gov.actorUid }
    val byUid = uid.takeIf { it.isNotBlank() }?.let { u ->
      accessList.firstOrNull { it.memberUid == u || it.id == u }
    }
    val byPerson = accessList.firstOrNull { it.familyMemberId == targetMemberId }
    val resolved = byPerson ?: byUid
    val isCreator = gov.isFoundingCreator ||
      (hhAccess as? HouseholdAccessState.ApprovedMember)?.isCreator == true ||
      auth is AuthSessionState.GuestLocal ||
      auth is AuthSessionState.LocalAccountSignedIn ||
      accessList.isEmpty()
    val fromGovernance = gov.effectiveProfile.toFinanceAccessMember(isHouseholdCreator = isCreator)
    if (resolved != null) {
      fromGovernance.copy(
        id = resolved.id,
        memberUid = resolved.memberUid.ifBlank { fromGovernance.memberUid },
        familyMemberId = resolved.familyMemberId.ifBlank { fromGovernance.familyMemberId },
        displayName = resolved.displayName.ifBlank { fromGovernance.displayName }
      )
    } else {
      val currentMember = members.firstOrNull { it.id == targetMemberId }
      fromGovernance.copy(
        id = uid.ifBlank { targetMemberId.ifBlank { "owner" } },
        memberUid = uid,
        familyMemberId = targetMemberId,
        displayName = currentMember?.name
          ?: (auth as? AuthSessionState.SignedIn)?.displayName
          ?: gov.actorName.ifBlank { "Family Admin" }
      )
    }
  }.stateIn(
    scope,
    SharingStarted.WhileSubscribed(5000),
    FinanceAccessMember(
      id = "default_admin",
      displayName = "Admin",
      role = FinanceAccessRole.ADMIN,
      isHouseholdCreator = true,
      canEditAccountsAndCashFlow = true,
      canManageHomeBank = true,
      canApproveTransfers = true,
      canManageFamilyAndRoles = true
    )
  )

  private val lastSubTabBySpaceTab = mutableMapOf<Int, FinanceHubTab>()

  fun setActiveScope(newScope: FinanceScope) {
    _activeScope.value = newScope
    if (newScope == FinanceScope.PERSONAL_PRIVATE && _selectedTab.value == FinanceHubTab.HOME_BANK) {
      _selectedTab.value = FinanceHubTab.GOALS
      lastSubTabBySpaceTab[FinanceHubTab.GOALS.spaceTabIndex] = FinanceHubTab.GOALS
    }
  }

  fun selectTab(tab: FinanceHubTab) {
    val effectiveTab = if (_activeScope.value == FinanceScope.PERSONAL_PRIVATE && tab == FinanceHubTab.HOME_BANK) {
      FinanceHubTab.GOALS
    } else {
      tab
    }
    lastSubTabBySpaceTab[effectiveTab.spaceTabIndex] = effectiveTab
    _selectedTab.value = effectiveTab
  }

  fun selectSpaceTab(spaceTabIndex: Int) {
    val allowed = FinanceHubTab.subTabsForSpaceTab(spaceTabIndex, _activeScope.value)
    val remembered = lastSubTabBySpaceTab[spaceTabIndex]?.takeIf { it in allowed }
    val target = remembered ?: allowed.first()
    lastSubTabBySpaceTab[spaceTabIndex] = target
    _selectedTab.value = target
  }

  fun clearDuplicateWarning() {
    _duplicateTxWarning.value = null
  }

  fun updateTransactionFilter(transform: (FinanceTransactionFilter) -> FinanceTransactionFilter) {
    _transactionFilter.value = transform(_transactionFilter.value)
  }

  fun resetTransactionFilter() {
    _transactionFilter.value = FinanceTransactionFilter()
  }

  fun importSpaceWishlistItemToFinance(item: WishlistItem) {
    val alreadyLinked = financeWishlist.value.any { it.linkedFamilyWishlistId == item.id }
    if (alreadyLinked) {
      showBanner("\"${item.title}\" is already tracked in the Buy-vs-Save queue.")
      return
    }
    val estPriceCents = (item.estimatedCostCents.toLong().takeIf { it > 0L } ?: 5_000L)
    val financePriority = when (item.priority) {
      WishlistPriority.ESSENTIAL -> FinancePriority.HIGH
      WishlistPriority.HIGH_IMPACT -> FinancePriority.MEDIUM
      WishlistPriority.NICE_TO_HAVE -> FinancePriority.LOW
    }
    saveFinanceWishlistItem(
      FinanceWishlistItem(
        id = "fwl_link_${item.id}",
        title = item.title,
        category = item.space.title,
        priceCents = estPriceCents,
        savedForGoalCents = 0L,
        durationType = if (estPriceCents >= 30_000L) GoalDurationType.SHORT_TERM_SAVINGS else GoalDurationType.ONE_TIME,
        monthlyInstallmentCents = (estPriceCents / 3L).coerceAtLeast(1_000L),
        priority = financePriority,
        isSavingsGoal = true,
        notes = item.notes.ifBlank { "Linked from ${item.space.title} Wishlist" },
        linkedFamilyWishlistId = item.id
      )
    )
  }

  private fun syncScopedMutation(
    entityType: String,
    entityId: String,
    itemScope: FinanceScope,
    category: ActivityCategory?,
    action: ActivityAction,
    summary: String?,
    cloudBlock: suspend (householdId: String, memberUids: List<String>) -> Unit
  ) {
    if (itemScope == FinanceScope.PERSONAL_PRIVATE) {
      val uid = currentUid()
      if (uid.isNotBlank()) {
        scope.launch {
          suspendRunCatching {
            cloudBlock(activeCloudContext()?.first.orEmpty(), activeCloudContext()?.second.orEmpty())
            onClearSyncQueueEntity(entityType, entityId)
          }
        }
      }
      return
    }
    onPublishCloudActivity(
      listOf(entityType to entityId),
      category,
      action,
      summary,
      "familyos://finance",
      cloudBlock
    )
  }

  fun saveProfile(profile: FinancialProfile) {
    val (uid, _, _) = currentActorAttribution()
    val scp = _activeScope.value
    val docId = if (scp == FinanceScope.PERSONAL_PRIVATE) {
      "private_${uid.ifBlank { "local" }}"
    } else {
      profile.id.ifBlank { "main" }
    }
    val enriched = profile.copy(
      id = docId,
      userId = profile.userId.ifBlank { uid },
      ownerUid = profile.ownerUid.ifBlank { uid },
      scope = scp,
      updatedAtMillis = System.currentTimeMillis()
    )
    scope.launch {
      financeRepo.saveProfile(enriched)
      syncScopedMutation(
        FinanceRepository.ENTITY_PROFILE, enriched.id, scp,
        ActivityCategory.FINANCE, ActivityAction.UPDATED,
        "Updated ${scp.label} financial profile"
      ) { hid, uids -> financeCloudRepo.upsertProfile(hid, enriched, uids).getOrThrow() }
      showBanner("Saved ${scp.label} financial baseline.")
    }
  }

  fun saveMoneyLocation(location: MoneyLocation) {
    val (uid, _, name) = currentActorAttribution()
    val scp = _activeScope.value
    val id = location.id.ifBlank { "loc_${UUID.randomUUID().toString().take(8)}" }
    val enriched = location.copy(
      id = id,
      userId = location.userId.ifBlank { uid },
      ownerUid = location.ownerUid.ifBlank { uid },
      createdByUid = location.createdByUid.ifBlank { uid },
      createdByName = location.createdByName.ifBlank { name },
      scope = scp,
      lastVerifiedAtMillis = System.currentTimeMillis(),
      updatedAtMillis = System.currentTimeMillis()
    )
    scope.launch {
      financeRepo.saveMoneyLocation(enriched)
      syncScopedMutation(
        FinanceRepository.ENTITY_LOCATION, enriched.id, scp,
        ActivityCategory.FINANCE, ActivityAction.UPDATED,
        "Updated account '${enriched.name}'"
      ) { hid, uids -> financeCloudRepo.upsertMoneyLocation(hid, enriched, uids).getOrThrow() }
      showBanner("Saved account '${enriched.name}'.")
    }
  }

  fun deleteMoneyLocation(location: MoneyLocation) {
    scope.launch {
      financeRepo.deleteMoneyLocation(location.id, location.scope)
      syncScopedMutation(
        FinanceRepository.ENTITY_LOCATION, location.id, location.scope,
        ActivityCategory.FINANCE, ActivityAction.DELETED,
        "Removed account '${location.name}'"
      ) { hid, _ -> financeCloudRepo.deleteMoneyLocation(location.scope, hid, location.id).getOrThrow() }
      showBanner("Removed '${location.name}'.")
    }
  }

  fun saveRecurringDeposit(deposit: RecurringDeposit) {
    val (uid, _, name) = currentActorAttribution()
    val scp = _activeScope.value
    val id = deposit.id.ifBlank { "dep_${UUID.randomUUID().toString().take(8)}" }
    val enriched = deposit.copy(
      id = id,
      userId = deposit.userId.ifBlank { uid },
      ownerUid = deposit.ownerUid.ifBlank { uid },
      createdByUid = deposit.createdByUid.ifBlank { uid },
      createdByName = deposit.createdByName.ifBlank { name },
      scope = scp,
      updatedAtMillis = System.currentTimeMillis()
    )
    scope.launch {
      financeRepo.saveRecurringDeposit(enriched)
      syncScopedMutation(
        FinanceRepository.ENTITY_DEPOSIT, enriched.id, scp,
        ActivityCategory.FINANCE, ActivityAction.UPDATED,
        "Saved income schedule '${enriched.title}'"
      ) { hid, uids -> financeCloudRepo.upsertRecurringDeposit(hid, enriched, uids).getOrThrow() }
      showBanner("Saved income stream '${enriched.title}'.")
    }
  }

  fun deleteRecurringDeposit(deposit: RecurringDeposit) {
    scope.launch {
      financeRepo.deleteRecurringDeposit(deposit.id, deposit.scope)
      syncScopedMutation(
        FinanceRepository.ENTITY_DEPOSIT, deposit.id, deposit.scope,
        ActivityCategory.FINANCE, ActivityAction.DELETED,
        "Removed income '${deposit.title}'"
      ) { hid, _ -> financeCloudRepo.deleteRecurringDeposit(deposit.scope, hid, deposit.id).getOrThrow() }
      showBanner("Removed income stream.")
    }
  }

  fun recordAccountTransaction(
    tx: AccountTransaction,
    allowDuplicateOverride: Boolean = false
  ) {
    val (uid, _, name) = currentActorAttribution()
    val scp = _activeScope.value
    val existingTxs = accountTransactions.value
    if (!allowDuplicateOverride) {
      val dup = FinanceCalculationEngine.findPossibleDuplicateTransaction(
        amountCents = tx.amountCents,
        timestampMillis = tx.timestampMillis,
        existingTxs = existingTxs
      )
      if (dup != null && dup.note.equals(tx.note, ignoreCase = true)) {
        _duplicateTxWarning.value = "Possible duplicate: ${FinanceCalculationEngine.formatCurrencyCents(tx.amountCents)} ('${dup.note}') already logged within 24h."
        return
      }
    }
    _duplicateTxWarning.value = null

    val rules = governanceRules.value
    val autoMatchedRule = FinanceCalculationEngine.suggestCategoryForMerchant(tx.note, rules.merchantRules)
    val resolvedCategory = if (tx.category == AccountTxCategory.OTHER && autoMatchedRule != null) {
      autoMatchedRule.category
    } else {
      tx.category
    }

    val id = tx.id.ifBlank { "tx_${UUID.randomUUID().toString().take(8)}" }
    val enriched = tx.copy(
      id = id,
      userId = tx.userId.ifBlank { uid },
      ownerUid = tx.ownerUid.ifBlank { uid },
      createdByUid = tx.createdByUid.ifBlank { uid },
      createdByName = tx.createdByName.ifBlank { name },
      scope = scp,
      category = resolvedCategory
    )

    scope.launch {
      val allLocations = financeRepo.getMoneyLocationsSnapshot()
      val srcLoc = allLocations.firstOrNull { it.id == enriched.accountId }
      val dstLoc = enriched.counterpartyAccountId?.let { dstId -> allLocations.firstOrNull { it.id == dstId } }

      when (enriched.direction) {
        AccountTxDirection.DEPOSIT -> {
          srcLoc?.let {
            val next = it.copy(balanceCents = it.balanceCents + enriched.amountCents, updatedAtMillis = System.currentTimeMillis())
            financeRepo.saveMoneyLocation(next)
            syncScopedMutation(FinanceRepository.ENTITY_LOCATION, next.id, next.scope, null, ActivityAction.UPDATED, null) { hid, uids ->
              financeCloudRepo.upsertMoneyLocation(hid, next, uids).getOrThrow()
            }
          }
        }
        AccountTxDirection.WITHDRAWAL, AccountTxDirection.CARD_PAYMENT -> {
          srcLoc?.let {
            val next = it.copy(balanceCents = it.balanceCents - enriched.amountCents, updatedAtMillis = System.currentTimeMillis())
            financeRepo.saveMoneyLocation(next)
            syncScopedMutation(FinanceRepository.ENTITY_LOCATION, next.id, next.scope, null, ActivityAction.UPDATED, null) { hid, uids ->
              financeCloudRepo.upsertMoneyLocation(hid, next, uids).getOrThrow()
            }
          }
          if (enriched.direction == AccountTxDirection.CARD_PAYMENT && !enriched.creditCardId.isNullOrBlank()) {
            val card = financeRepo.getCreditCardsSnapshot().firstOrNull { it.id == enriched.creditCardId }
            card?.let {
              val nextCard = it.copy(
                statementBalanceCents = (it.statementBalanceCents - enriched.amountCents).coerceAtLeast(0L),
                updatedAtMillis = System.currentTimeMillis()
              )
              financeRepo.saveCreditCard(nextCard)
              syncScopedMutation(FinanceRepository.ENTITY_CREDIT_CARD, nextCard.id, nextCard.scope, null, ActivityAction.UPDATED, null) { hid, uids ->
                financeCloudRepo.upsertCreditCard(hid, nextCard, uids).getOrThrow()
              }
            }
          }
        }
        AccountTxDirection.TRANSFER -> {
          srcLoc?.let {
            val next = it.copy(balanceCents = it.balanceCents - enriched.amountCents, updatedAtMillis = System.currentTimeMillis())
            financeRepo.saveMoneyLocation(next)
            syncScopedMutation(FinanceRepository.ENTITY_LOCATION, next.id, next.scope, null, ActivityAction.UPDATED, null) { hid, uids ->
              financeCloudRepo.upsertMoneyLocation(hid, next, uids).getOrThrow()
            }
          }
          dstLoc?.let {
            val next = it.copy(balanceCents = it.balanceCents + enriched.amountCents, updatedAtMillis = System.currentTimeMillis())
            financeRepo.saveMoneyLocation(next)
            syncScopedMutation(FinanceRepository.ENTITY_LOCATION, next.id, next.scope, null, ActivityAction.UPDATED, null) { hid, uids ->
              financeCloudRepo.upsertMoneyLocation(hid, next, uids).getOrThrow()
            }
          }
        }
      }

      financeRepo.saveAccountTransaction(enriched)
      val alertNote = if (rules.singleTransactionAlertCents > 0L && enriched.amountCents >= rules.singleTransactionAlertCents) {
        " (Large transaction alert triggered)"
      } else ""
      val fmtAmt = FinanceCalculationEngine.formatCurrencyCents(enriched.amountCents, activeProfile.value?.currencyCode ?: "USD")
      syncScopedMutation(
        FinanceRepository.ENTITY_ACCOUNT_TX, enriched.id, scp,
        ActivityCategory.FINANCE, ActivityAction.ADDED,
        "Logged ${enriched.direction.label} $fmtAmt${alertNote}"
      ) { hid, uids -> financeCloudRepo.upsertAccountTransaction(hid, enriched, uids).getOrThrow() }
      showBanner("Recorded ${enriched.direction.label}: $fmtAmt$alertNote.")
    }
  }

  fun saveRecurringExpense(expense: RecurringExpense) {
    val (uid, _, name) = currentActorAttribution()
    val scp = _activeScope.value
    val id = expense.id.ifBlank { "exp_${UUID.randomUUID().toString().take(8)}" }
    val enriched = expense.copy(
      id = id,
      userId = expense.userId.ifBlank { uid },
      ownerUid = expense.ownerUid.ifBlank { uid },
      createdByUid = expense.createdByUid.ifBlank { uid },
      createdByName = expense.createdByName.ifBlank { name },
      scope = scp,
      updatedAtMillis = System.currentTimeMillis()
    )
    scope.launch {
      financeRepo.saveRecurringExpense(enriched)
      syncScopedMutation(
        FinanceRepository.ENTITY_EXPENSE, enriched.id, scp,
        ActivityCategory.FINANCE, ActivityAction.UPDATED,
        "Saved bill '${enriched.name}'"
      ) { hid, uids -> financeCloudRepo.upsertRecurringExpense(hid, enriched, uids).getOrThrow() }
      showBanner("Saved '${enriched.name}'.")
    }
  }

  fun deleteRecurringExpense(expense: RecurringExpense) {
    scope.launch {
      financeRepo.deleteRecurringExpense(expense.id, expense.scope)
      syncScopedMutation(
        FinanceRepository.ENTITY_EXPENSE, expense.id, expense.scope,
        ActivityCategory.FINANCE, ActivityAction.DELETED,
        "Deleted bill '${expense.name}'"
      ) { hid, _ -> financeCloudRepo.deleteRecurringExpense(expense.scope, hid, expense.id).getOrThrow() }
      showBanner("Removed '${expense.name}'.")
    }
  }

  fun toggleExpensePaidThisMonth(expense: RecurringExpense, payFromAccountId: String? = null) {
    val willPay = !expense.paidThisMonth
    val todayIso = FinanceCalculationEngine.currentDateIso()
    val updated = expense.copy(
      paidThisMonth = willPay,
      lastPaidDateIso = if (willPay) todayIso else expense.lastPaidDateIso,
      updatedAtMillis = System.currentTimeMillis()
    )
    scope.launch {
      financeRepo.saveRecurringExpense(updated)
      syncScopedMutation(
        FinanceRepository.ENTITY_EXPENSE, updated.id, updated.scope,
        ActivityCategory.FINANCE, if (willPay) ActivityAction.COMPLETED else ActivityAction.UPDATED,
        if (willPay) "Paid bill '${updated.name}'" else "Unmarked bill '${updated.name}'"
      ) { hid, uids -> financeCloudRepo.upsertRecurringExpense(hid, updated, uids).getOrThrow() }

      if (willPay && expense.amountCents > 0L) {
        val accountId = payFromAccountId ?: moneyLocations.value.firstOrNull {
          it.type == MoneyLocationType.BANK_CHECKING || it.type == MoneyLocationType.DEBIT_CARD
        }?.id.orEmpty()
        if (accountId.isNotBlank()) {
          recordAccountTransaction(
            AccountTransaction(
              accountId = accountId,
              direction = AccountTxDirection.WITHDRAWAL,
              category = if (expense.isSubscription) AccountTxCategory.SUBSCRIPTION else AccountTxCategory.BILL,
              amountCents = expense.amountCents,
              note = "Paid ${expense.name}",
              linkedEntityId = expense.id
            ),
            allowDuplicateOverride = true
          )
          return@launch
        }
      }
      showBanner(if (willPay) "Marked '${expense.name}' paid this month." else "Marked '${expense.name}' unpaid.")
    }
  }

  fun saveCreditCard(card: CreditCardAccount) {
    val (uid, _, name) = currentActorAttribution()
    val scp = _activeScope.value
    val id = card.id.ifBlank { "cc_${UUID.randomUUID().toString().take(8)}" }
    val enriched = card.copy(
      id = id,
      userId = card.userId.ifBlank { uid },
      ownerUid = card.ownerUid.ifBlank { uid },
      createdByUid = card.createdByUid.ifBlank { uid },
      createdByName = card.createdByName.ifBlank { name },
      scope = scp,
      updatedAtMillis = System.currentTimeMillis()
    )
    scope.launch {
      financeRepo.saveCreditCard(enriched)
      syncScopedMutation(
        FinanceRepository.ENTITY_CREDIT_CARD, enriched.id, scp,
        ActivityCategory.FINANCE, ActivityAction.UPDATED,
        "Saved credit card '${enriched.nickname}'"
      ) { hid, uids -> financeCloudRepo.upsertCreditCard(hid, enriched, uids).getOrThrow() }
      showBanner("Saved card '${enriched.nickname}'.")
    }
  }

  fun deleteCreditCard(card: CreditCardAccount) {
    scope.launch {
      financeRepo.deleteCreditCard(card.id, card.scope)
      syncScopedMutation(
        FinanceRepository.ENTITY_CREDIT_CARD, card.id, card.scope,
        ActivityCategory.FINANCE, ActivityAction.DELETED,
        "Removed credit card '${card.nickname}'"
      ) { hid, _ -> financeCloudRepo.deleteCreditCard(card.scope, hid, card.id).getOrThrow() }
      showBanner("Removed card '${card.nickname}'.")
    }
  }

  fun recordCreditCardPayment(card: CreditCardAccount, amountCents: Long, sourceAccountId: String?) {
    if (amountCents <= 0L) return
    val accountId = sourceAccountId ?: moneyLocations.value.firstOrNull {
      it.type == MoneyLocationType.BANK_CHECKING
    }?.id.orEmpty()
    if (accountId.isNotBlank()) {
      recordAccountTransaction(
        AccountTransaction(
          accountId = accountId,
          creditCardId = card.id,
          direction = AccountTxDirection.CARD_PAYMENT,
          category = AccountTxCategory.CREDIT_CARD_PAYMENT,
          amountCents = amountCents,
          note = "Payment to ${card.nickname}",
          linkedEntityId = card.id
        ),
        allowDuplicateOverride = true
      )
    } else {
      val next = card.copy(
        statementBalanceCents = (card.statementBalanceCents - amountCents).coerceAtLeast(0L),
        updatedAtMillis = System.currentTimeMillis()
      )
      saveCreditCard(next)
    }
  }

  fun saveMilestone(milestone: CoupleMilestone) {
    val (uid, _, name) = currentActorAttribution()
    val scp = _activeScope.value
    val id = milestone.id.ifBlank { "ms_${UUID.randomUUID().toString().take(8)}" }
    val enriched = milestone.copy(
      id = id,
      userId = milestone.userId.ifBlank { uid },
      ownerUid = milestone.ownerUid.ifBlank { uid },
      createdByUid = milestone.createdByUid.ifBlank { uid },
      createdByName = milestone.createdByName.ifBlank { name },
      scope = scp,
      updatedAtMillis = System.currentTimeMillis()
    )
    scope.launch {
      financeRepo.saveMilestone(enriched)
      syncScopedMutation(
        FinanceRepository.ENTITY_MILESTONE, enriched.id, scp,
        ActivityCategory.FINANCE, ActivityAction.UPDATED,
        "Saved milestone '${enriched.title}'"
      ) { hid, uids -> financeCloudRepo.upsertMilestone(hid, enriched, uids).getOrThrow() }
      showBanner("Saved milestone '${enriched.title}'.")
    }
  }

  fun contributeToMilestone(milestone: CoupleMilestone, amountCents: Long) {
    if (amountCents <= 0L) return
    val updated = milestone.copy(
      savedSoFarCents = milestone.savedSoFarCents + amountCents,
      updatedAtMillis = System.currentTimeMillis()
    )
    saveMilestone(updated)
  }

  fun deleteMilestone(milestone: CoupleMilestone) {
    scope.launch {
      financeRepo.deleteMilestone(milestone.id, milestone.scope)
      syncScopedMutation(
        FinanceRepository.ENTITY_MILESTONE, milestone.id, milestone.scope,
        ActivityCategory.FINANCE, ActivityAction.DELETED,
        "Deleted milestone '${milestone.title}'"
      ) { hid, _ -> financeCloudRepo.deleteMilestone(milestone.scope, hid, milestone.id).getOrThrow() }
      showBanner("Deleted milestone.")
    }
  }

  fun saveFinanceWishlistItem(item: FinanceWishlistItem) {
    val (uid, _, name) = currentActorAttribution()
    val scp = _activeScope.value
    val id = item.id.ifBlank { "fgoal_${UUID.randomUUID().toString().take(8)}" }
    val enriched = item.copy(
      id = id,
      userId = item.userId.ifBlank { uid },
      ownerUid = item.ownerUid.ifBlank { uid },
      createdByUid = item.createdByUid.ifBlank { uid },
      createdByName = item.createdByName.ifBlank { name },
      scope = scp,
      updatedAtMillis = System.currentTimeMillis()
    )
    scope.launch {
      financeRepo.saveFinanceWishlistItem(enriched)
      syncScopedMutation(
        FinanceRepository.ENTITY_WISHLIST, enriched.id, scp,
        ActivityCategory.FINANCE, ActivityAction.UPDATED,
        "Updated goal '${enriched.title}'"
      ) { hid, uids -> financeCloudRepo.upsertFinanceWishlistItem(hid, enriched, uids).getOrThrow() }
      showBanner("Saved goal '${enriched.title}'.")
    }
  }

  fun fundFinanceWishlistItem(item: FinanceWishlistItem, amountCents: Long) {
    if (amountCents <= 0L) return
    val nextSaved = (item.savedForGoalCents + amountCents).coerceAtMost(item.priceCents.coerceAtLeast(item.savedForGoalCents + amountCents))
    saveFinanceWishlistItem(item.copy(savedForGoalCents = nextSaved))
  }

  fun toggleFinanceWishlistPurchased(item: FinanceWishlistItem) {
    saveFinanceWishlistItem(item.copy(purchased = !item.purchased))
  }

  fun deleteFinanceWishlistItem(item: FinanceWishlistItem) {
    scope.launch {
      financeRepo.deleteFinanceWishlistItem(item.id, item.scope)
      syncScopedMutation(
        FinanceRepository.ENTITY_WISHLIST, item.id, item.scope,
        ActivityCategory.FINANCE, ActivityAction.DELETED,
        "Removed goal '${item.title}'"
      ) { hid, _ -> financeCloudRepo.deleteFinanceWishlistItem(item.scope, hid, item.id).getOrThrow() }
      showBanner("Removed goal.")
    }
  }

  fun importFamilyWishlistItemToFinance(wishlistItem: WishlistItem) {
    val existing = financeWishlist.value.firstOrNull { it.linkedFamilyWishlistId == wishlistItem.id }
    if (existing != null) {
      _selectedTab.value = FinanceHubTab.GOALS
      showBanner("'${wishlistItem.title}' is already tracked in Buy-vs-Save.")
      return
    }
    val mappedPriority = when (wishlistItem.priority) {
      WishlistPriority.ESSENTIAL, WishlistPriority.HIGH_IMPACT -> FinancePriority.HIGH
      WishlistPriority.NICE_TO_HAVE -> FinancePriority.MEDIUM
    }
    val price = wishlistItem.estimatedCostCents.toLong().coerceAtLeast(1_000L)
    val item = FinanceWishlistItem(
      title = wishlistItem.title,
      category = "${wishlistItem.space.title} • ${wishlistItem.categoryTag}",
      priceCents = price,
      priority = mappedPriority,
      priorityRank = if (mappedPriority == FinancePriority.HIGH) 1 else 3,
      linkedFamilyWishlistId = wishlistItem.id,
      notes = wishlistItem.rationale.ifBlank { wishlistItem.notes }
    )
    saveFinanceWishlistItem(item)
    _selectedTab.value = FinanceHubTab.GOALS
    showBanner("Linked '${wishlistItem.title}' to Finance Buy-vs-Save!")
  }

  fun recordMonthlyCheckIn(
    highlights: String,
    nextMonthFocus: String,
    stressScore: Int,
    incomeWasConsistent: Boolean
  ) {
    val (uid, _, name) = currentActorAttribution()
    val scp = _activeScope.value
    val summary = cashFlowSummary.value
    val paidBills = recurringExpenses.value.filter { it.paidThisMonth }.sumOf { it.amountCents }
    val item = MonthlyCheckIn(
      id = "fchk_${UUID.randomUUID().toString().take(8)}",
      userId = uid,
      ownerUid = uid,
      createdByUid = uid,
      createdByName = name,
      scope = scp,
      monthKey = FinanceCalculationEngine.currentMonthKey(),
      cashSnapshotCents = summary.totalLiquidCashCents,
      totalBillsPaidCents = paidBills,
      totalDebtBalanceCents = summary.totalCreditCardDebtCents,
      totalSavingsCents = summary.totalInvestmentsCents + milestones.value.sumOf { it.savedSoFarCents },
      grocerySpendSnapshotCents = purchasedGrocerySpendCents.value,
      incomeWasConsistent = incomeWasConsistent,
      stressScore = stressScore.coerceIn(1, 5),
      highlights = highlights.trim(),
      nextMonthFocus = nextMonthFocus.trim(),
      timestampMillis = System.currentTimeMillis()
    )
    scope.launch {
      financeRepo.saveMonthlyCheckIn(item)
      syncScopedMutation(
        FinanceRepository.ENTITY_CHECKIN, item.id, scp,
        ActivityCategory.FINANCE, ActivityAction.COMPLETED,
        "Completed ${item.monthKey} Monthly Check-In"
      ) { hid, uids -> financeCloudRepo.upsertMonthlyCheckIn(hid, item, uids).getOrThrow() }
      showBanner("Saved ${item.monthKey} Check-In snapshot!")
    }
  }

  // =========================================================================
  // FAMILY HOME BANK (TREASURY BACKING, JARS, TWO-PHASE APPROVALS, LEDGER)
  // =========================================================================

  fun saveHomeBankAccount(account: HomeBankAccount) {
    val id = account.id.ifBlank { "hba_${UUID.randomUUID().toString().take(8)}" }
    val enriched = account.copy(
      id = id,
      updatedAtMillis = System.currentTimeMillis()
    )
    scope.launch {
      financeRepo.saveHomeBankAccount(enriched)
      onPublishCloudActivity(
        listOf(FinanceRepository.ENTITY_HB_ACCOUNT to enriched.id),
        ActivityCategory.FINANCE, ActivityAction.UPDATED,
        "Updated Home Bank jar '${enriched.title}'",
        "familyos://homebank"
      ) { hid, uids -> financeCloudRepo.upsertHomeBankAccount(hid, enriched, uids).getOrThrow() }
      showBanner("Saved Home Bank jar '${enriched.title}'.")
    }
  }

  fun deleteHomeBankAccount(account: HomeBankAccount) {
    scope.launch {
      financeRepo.deleteHomeBankAccount(account.id)
      onPublishCloudActivity(
        listOf(FinanceRepository.ENTITY_HB_ACCOUNT to account.id),
        ActivityCategory.FINANCE, ActivityAction.DELETED,
        "Removed Home Bank jar '${account.title}'",
        "familyos://homebank"
      ) { hid, _ -> financeCloudRepo.deleteHomeBankAccount(hid, account.id).getOrThrow() }
      showBanner("Removed '${account.title}'.")
    }
  }

  fun submitTransferRequest(
    sourceAccount: HomeBankAccount,
    destinationAccount: HomeBankAccount?,
    requestType: TransferRequestType,
    amountCents: Long,
    title: String,
    note: String,
    payoutMethod: PayoutMethod
  ) {
    if (amountCents <= 0L) {
      showBanner("Enter an amount greater than $0.00.")
      return
    }
    val access = activeAccessMember.value
    if (access.lockSaveAndGiveJars && !access.canManageHomeBank &&
      (sourceAccount.accountType == HomeBankAccountType.SAVE_JAR || sourceAccount.accountType == HomeBankAccountType.GIVE_JAR)
    ) {
      showBanner("Save & Give jars are locked for ${access.displayName}. Ask a parent to unlock.")
      return
    }
    if (sourceAccount.isLocked && !access.canManageHomeBank) {
      showBanner("'${sourceAccount.title}' is locked by parent guardrails.")
      return
    }
    if (!access.canManageHomeBank && access.maxTransferRequestCents > 0L && amountCents > access.maxTransferRequestCents) {
      val cap = FinanceCalculationEngine.formatCurrencyCents(access.maxTransferRequestCents)
      showBanner("Exceeds max request limit of $cap for ${access.displayName}.")
      return
    }
    if (sourceAccount.accountType != HomeBankAccountType.TREASURY_BACKING &&
      amountCents > sourceAccount.availableBalanceCents
    ) {
      showBanner("Insufficient available balance after pending holds in '${sourceAccount.title}'.")
      return
    }

    val (uid, memberId, actorName) = currentActorAttribution()
    val now = System.currentTimeMillis()
    val request = HomeBankTransferRequest(
      id = "hbreq_${UUID.randomUUID().toString().take(8)}",
      requesterMemberId = memberId.ifBlank { sourceAccount.ownerMemberId },
      requesterUid = uid,
      requesterName = actorName,
      sourceAccountId = sourceAccount.id,
      destinationAccountId = destinationAccount?.id,
      requestType = requestType,
      amountCents = amountCents,
      title = title.ifBlank { requestType.label },
      note = note.trim(),
      status = TransferRequestStatus.PENDING_REAL_ACTION,
      payoutMethod = payoutMethod,
      updatedAtMillis = now
    )
    val heldSource = sourceAccount.copy(
      pendingHoldCents = sourceAccount.pendingHoldCents + amountCents,
      updatedAtMillis = now
    )

    scope.launch {
      financeRepo.saveHomeBankAccount(heldSource)
      financeRepo.saveHomeBankTransferRequest(request)
      onPublishCloudActivity(
        listOf(
          FinanceRepository.ENTITY_HB_ACCOUNT to heldSource.id,
          FinanceRepository.ENTITY_HB_REQUEST to request.id
        ),
        ActivityCategory.FINANCE, ActivityAction.ADDED,
        "$actorName requested ${FinanceCalculationEngine.formatCurrencyCents(amountCents)} from ${sourceAccount.title}",
        "familyos://homebank"
      ) { hid, uids ->
        financeCloudRepo.upsertHomeBankAccount(hid, heldSource, uids).getOrThrow()
        financeCloudRepo.upsertHomeBankTransferRequest(hid, request, uids).getOrThrow()
      }
      showBanner("Submitted transfer request '${request.title}' (hold placed).")
    }
  }

  fun markTransferPaid(request: HomeBankTransferRequest) {
    if (!activeAccessMember.value.canApproveTransfers) {
      showBanner("Parent / Co-Manager permission required to mark payouts paid.")
      return
    }
    val (uid, _, actorName) = currentActorAttribution()
    val now = System.currentTimeMillis()
    val updated = request.copy(
      status = TransferRequestStatus.MARKED_PAID,
      reviewedByUid = uid,
      reviewedByName = actorName,
      reviewedAtMillis = request.reviewedAtMillis ?: now,
      updatedAtMillis = now
    )
    scope.launch {
      financeRepo.saveHomeBankTransferRequest(updated)
      onPublishCloudActivity(
        listOf(FinanceRepository.ENTITY_HB_REQUEST to updated.id),
        ActivityCategory.FINANCE, ActivityAction.UPDATED,
        "$actorName marked '${updated.title}' as paid — confirm settlement",
        "familyos://homebank"
      ) { hid, uids ->
        financeCloudRepo.upsertHomeBankTransferRequest(hid, updated, uids).getOrThrow()
      }
      showBanner("Marked '${updated.title}' paid. Ready to settle!")
    }
  }

  fun settleOrCancelTransferRequest(
    request: HomeBankTransferRequest,
    newStatus: TransferRequestStatus
  ) {
    val isCancel = newStatus == TransferRequestStatus.CANCELLED
    if (!isCancel && !activeAccessMember.value.canApproveTransfers) {
      showBanner("Parent / Co-Manager approval required to settle or decline transfers.")
      return
    }
    val (uid, _, actorName) = currentActorAttribution()
    val now = System.currentTimeMillis()

    scope.launch {
      val accounts = financeRepo.getHomeBankAccountsSnapshot()
      val src = accounts.firstOrNull { it.id == request.sourceAccountId }
      val dst = request.destinationAccountId?.let { id -> accounts.firstOrNull { it.id == id } }
      val updatedReq = request.copy(
        status = newStatus,
        reviewedByUid = uid,
        reviewedByName = actorName,
        reviewedAtMillis = request.reviewedAtMillis ?: now,
        settledAtMillis = if (newStatus == TransferRequestStatus.SETTLED) now else request.settledAtMillis,
        updatedAtMillis = now
      )

      val updatedAccounts = mutableListOf<HomeBankAccount>()
      val newLedgerTxs = mutableListOf<HomeBankTransaction>()

      if (src != null) {
        val nextHold = (src.pendingHoldCents - request.amountCents).coerceAtLeast(0L)
        if (newStatus == TransferRequestStatus.SETTLED) {
          val nextBal = src.balanceCents - request.amountCents
          val nextSrc = src.copy(balanceCents = nextBal, pendingHoldCents = nextHold, updatedAtMillis = now)
          updatedAccounts.add(nextSrc)
          newLedgerTxs.add(
            HomeBankTransaction(
              id = "hbtx_d_${UUID.randomUUID().toString().take(8)}",
              accountId = src.id,
              memberUid = request.requesterUid.ifBlank { uid },
              memberName = request.requesterName.ifBlank { actorName },
              direction = HomeBankTxDirection.DEBIT,
              category = when (request.requestType) {
                TransferRequestType.INTERNAL_TRANSFER -> HomeBankTxCategory.JAR_TRANSFER
                TransferRequestType.GOAL_CONTRIBUTION -> HomeBankTxCategory.GOAL_CONTRIBUTION
                TransferRequestType.LOAN_REPAYMENT -> HomeBankTxCategory.LOAN_REPAYMENT
                else -> HomeBankTxCategory.SPEND_PAYOUT
              },
              amountCents = request.amountCents,
              runningBalanceCents = nextBal,
              counterpartyAccountId = dst?.id,
              relatedTransferRequestId = request.id,
              note = "${request.title} • ${request.payoutMethod.label}",
              createdByUid = uid,
              createdByName = actorName,
              createdAtMillis = now
            )
          )
        } else {
          updatedAccounts.add(src.copy(pendingHoldCents = nextHold, updatedAtMillis = now))
        }
      }

      if (newStatus == TransferRequestStatus.SETTLED && dst != null) {
        val dstNextBal = dst.balanceCents + request.amountCents
        updatedAccounts.add(dst.copy(balanceCents = dstNextBal, updatedAtMillis = now))
        newLedgerTxs.add(
          HomeBankTransaction(
            id = "hbtx_c_${UUID.randomUUID().toString().take(8)}",
            accountId = dst.id,
            memberUid = dst.ownerUid.ifBlank { request.requesterUid },
            memberName = dst.ownerName.ifBlank { request.requesterName },
            direction = HomeBankTxDirection.CREDIT,
            category = HomeBankTxCategory.JAR_TRANSFER,
            amountCents = request.amountCents,
            runningBalanceCents = dstNextBal,
            counterpartyAccountId = src?.id,
            relatedTransferRequestId = request.id,
            note = "Transfer from ${src?.title ?: "Jar"}: ${request.title}",
            createdByUid = uid,
            createdByName = actorName,
            createdAtMillis = now
          )
        )
      }

      val ctx = activeCloudContext()
      if (ctx != null) {
        // Atomic cloud settlement first if signed into household; falls back cleanly to outbox queue
        financeRepo.saveHomeBankTransferRequest(updatedReq)
        updatedAccounts.forEach { financeRepo.saveHomeBankAccount(it) }
        newLedgerTxs.forEach { financeRepo.saveHomeBankTransaction(it) }
        onPublishCloudActivity(
          listOf(FinanceRepository.ENTITY_HB_REQUEST to updatedReq.id) +
            updatedAccounts.map { FinanceRepository.ENTITY_HB_ACCOUNT to it.id } +
            newLedgerTxs.map { FinanceRepository.ENTITY_HB_TX to it.id },
          ActivityCategory.FINANCE, ActivityAction.COMPLETED,
          "${newStatus.label}: '${updatedReq.title}' (${FinanceCalculationEngine.formatCurrencyCents(updatedReq.amountCents)})",
          "familyos://homebank"
        ) { hid, uids ->
          financeCloudRepo.settleTransferRequestAtomically(
            householdId = hid,
            request = request,
            newStatus = newStatus,
            reviewerName = actorName,
            coMembers = uids
          ).getOrThrow()
        }
      } else {
        financeRepo.saveHomeBankTransferRequest(updatedReq)
        updatedAccounts.forEach { financeRepo.saveHomeBankAccount(it) }
        newLedgerTxs.forEach { financeRepo.saveHomeBankTransaction(it) }
      }
      showBanner("${newStatus.label}: '${updatedReq.title}'.")
    }
  }

  fun creditJarDirectly(
    account: HomeBankAccount,
    amountCents: Long,
    category: HomeBankTxCategory,
    note: String
  ) {
    if (amountCents <= 0L) return
    val (uid, _, actorName) = currentActorAttribution()
    val now = System.currentTimeMillis()
    val nextBal = account.balanceCents + amountCents
    val updated = account.copy(balanceCents = nextBal, updatedAtMillis = now)
    val tx = HomeBankTransaction(
      id = "hbtx_${UUID.randomUUID().toString().take(8)}",
      accountId = account.id,
      memberUid = account.ownerUid.ifBlank { uid },
      memberName = account.ownerName.ifBlank { actorName },
      direction = HomeBankTxDirection.CREDIT,
      category = category,
      amountCents = amountCents,
      runningBalanceCents = nextBal,
      note = note.ifBlank { category.label },
      createdByUid = uid,
      createdByName = actorName,
      createdAtMillis = now
    )
    scope.launch {
      financeRepo.saveHomeBankAccount(updated)
      financeRepo.saveHomeBankTransaction(tx)
      onPublishCloudActivity(
        listOf(
          FinanceRepository.ENTITY_HB_ACCOUNT to updated.id,
          FinanceRepository.ENTITY_HB_TX to tx.id
        ),
        ActivityCategory.FINANCE, ActivityAction.UPDATED,
        "Added ${FinanceCalculationEngine.formatCurrencyCents(amountCents)} to '${account.title}'",
        "familyos://homebank"
      ) { hid, uids ->
        financeCloudRepo.upsertHomeBankAccount(hid, updated, uids).getOrThrow()
        financeCloudRepo.upsertHomeBankTransaction(hid, tx, uids).getOrThrow()
      }
      showBanner("Credited ${FinanceCalculationEngine.formatCurrencyCents(amountCents)} to '${account.title}'.")
    }
  }

  fun saveHomeBankRule(rule: HomeBankRule) {
    val id = rule.id.ifBlank { "hbr_${UUID.randomUUID().toString().take(8)}" }
    val enriched = rule.copy(id = id, updatedAtMillis = System.currentTimeMillis())
    scope.launch {
      financeRepo.saveHomeBankRule(enriched)
      onPublishCloudActivity(
        listOf(FinanceRepository.ENTITY_HB_RULE to enriched.id),
        ActivityCategory.FINANCE, ActivityAction.UPDATED,
        "Updated Home Bank rule '${enriched.title}'",
        "familyos://homebank"
      ) { hid, uids -> financeCloudRepo.upsertHomeBankRule(hid, enriched, uids).getOrThrow() }
      showBanner("Saved rule '${enriched.title}'.")
    }
  }

  fun deleteHomeBankRule(rule: HomeBankRule) {
    scope.launch {
      financeRepo.deleteHomeBankRule(rule.id)
      onPublishCloudActivity(
        listOf(FinanceRepository.ENTITY_HB_RULE to rule.id),
        ActivityCategory.FINANCE, ActivityAction.DELETED,
        "Removed Home Bank rule '${rule.title}'",
        "familyos://homebank"
      ) { hid, _ -> financeCloudRepo.deleteHomeBankRule(hid, rule.id).getOrThrow() }
      showBanner("Removed rule.")
    }
  }

  fun runAllowanceCyclesNow() {
    if (!activeAccessMember.value.canManageHomeBank) {
      showBanner("Only Household Admin / Home Bank Manager can run allowance payouts.")
      return
    }
    val (uid, _, actorName) = currentActorAttribution()
    val now = System.currentTimeMillis()
    val monthKey = FinanceCalculationEngine.currentMonthKey(now)
    scope.launch {
      val rules = financeRepo.getHomeBankRulesSnapshot().filter {
        it.isEnabled && it.ruleType == HomeBankRuleType.ALLOWANCE_SPLIT && it.amountCents > 0L
      }
      if (rules.isEmpty()) {
        showBanner("No active Allowance Split rules configured yet.")
        return@launch
      }
      val accessList = financeRepo.getFinanceAccessMembersSnapshot()
      val accounts = financeRepo.getHomeBankAccountsSnapshot().toMutableList()
      var distributedCount = 0

      for (rule in rules) {
        val paused = accessList.firstOrNull { it.familyMemberId == rule.targetMemberId }?.allowancePaused == true
        if (paused) continue
        val split = FinanceCalculationEngine.computeAllowanceSplit(
          rule.amountCents, rule.spendPercent, rule.savePercent, rule.givePercent
        )
        val memberAccounts = accounts.filter { it.ownerMemberId == rule.targetMemberId || it.ownerName.equals(rule.targetMemberName, ignoreCase = true) }
        val spendJar = memberAccounts.firstOrNull { it.accountType == HomeBankAccountType.SPEND_JAR }
        val saveJar = memberAccounts.firstOrNull { it.accountType == HomeBankAccountType.SAVE_JAR }
        val giveJar = memberAccounts.firstOrNull { it.accountType == HomeBankAccountType.GIVE_JAR }

        suspend fun creditPart(jar: HomeBankAccount?, cents: Long, label: String) {
          if (jar == null || cents <= 0L) return
          val next = jar.copy(balanceCents = jar.balanceCents + cents, updatedAtMillis = now)
          val idx = accounts.indexOfFirst { it.id == jar.id }
          if (idx >= 0) accounts[idx] = next
          val tx = HomeBankTransaction(
            id = "hbtx_alw_${UUID.randomUUID().toString().take(8)}",
            accountId = jar.id,
            memberUid = jar.ownerUid.ifBlank { uid },
            memberName = jar.ownerName.ifBlank { rule.targetMemberName },
            direction = HomeBankTxDirection.CREDIT,
            category = HomeBankTxCategory.ALLOWANCE,
            amountCents = cents,
            runningBalanceCents = next.balanceCents,
            note = "${rule.title} ($label split)",
            createdByUid = uid,
            createdByName = actorName,
            createdAtMillis = now
          )
          financeRepo.saveHomeBankAccount(next)
          financeRepo.saveHomeBankTransaction(tx)
          onPublishCloudActivity(
            listOf(FinanceRepository.ENTITY_HB_ACCOUNT to next.id, FinanceRepository.ENTITY_HB_TX to tx.id),
            null, ActivityAction.UPDATED, null, null
          ) { hid, uids ->
            financeCloudRepo.upsertHomeBankAccount(hid, next, uids).getOrThrow()
            financeCloudRepo.upsertHomeBankTransaction(hid, tx, uids).getOrThrow()
          }
          distributedCount++
        }

        creditPart(spendJar, split.spendCents, "${rule.spendPercent}% Spend")
        creditPart(saveJar, split.saveCents, "${rule.savePercent}% Save")
        creditPart(giveJar, split.giveCents, "${rule.givePercent}% Give")
        val updatedRule = rule.copy(lastRunMonthKey = monthKey, updatedAtMillis = now)
        financeRepo.saveHomeBankRule(updatedRule)
        onPublishCloudActivity(
          listOf(FinanceRepository.ENTITY_HB_RULE to updatedRule.id),
          null, ActivityAction.UPDATED, null, null
        ) { hid, uids -> financeCloudRepo.upsertHomeBankRule(hid, updatedRule, uids).getOrThrow() }
      }
      if (distributedCount > 0) {
        showBanner("Allowance splits credited across $distributedCount Home Bank jars.")
      } else {
        showBanner("No matching Spend/Save/Give jars found for active allowance rules.")
      }
    }
  }

  fun applyMonthlySaveJarInterestNow() {
    if (!activeAccessMember.value.canManageHomeBank) {
      showBanner("Only Household Admin / Home Bank Manager can post monthly APY interest.")
      return
    }
    val gov = governanceRules.value
    if (gov.lockHomeBankInterest) {
      showBanner("Home Bank APY interest is paused in Governance Guardrails.")
      return
    }
    val (uid, _, actorName) = currentActorAttribution()
    val now = System.currentTimeMillis()
    scope.launch {
      val saveJars = financeRepo.getHomeBankAccountsSnapshot().filter {
        it.accountType == HomeBankAccountType.SAVE_JAR && it.balanceCents > 0L
      }
      val cap = gov.homeBankInterestMonthlyCapCents.coerceAtLeast(100L)
      var totalInterest = 0L
      var jarsCredited = 0

      for (jar in saveJars) {
        val apy = jar.interestApyPercent.takeIf { it > 0.0 } ?: 3.5
        val interest = FinanceCalculationEngine.computeCappedMonthlySaveInterestCents(
          balanceCents = jar.balanceCents,
          apyPercent = apy,
          monthlyCapCents = cap,
          interestLocked = false
        )
        if (interest > 0L) {
          val next = jar.copy(balanceCents = jar.balanceCents + interest, updatedAtMillis = now)
          val tx = HomeBankTransaction(
            id = "hbtx_int_${UUID.randomUUID().toString().take(8)}",
            accountId = jar.id,
            memberUid = jar.ownerUid.ifBlank { uid },
            memberName = jar.ownerName,
            direction = HomeBankTxDirection.CREDIT,
            category = HomeBankTxCategory.INTEREST,
            amountCents = interest,
            runningBalanceCents = next.balanceCents,
            note = "Monthly Save APY (${apy}%, cap ${FinanceCalculationEngine.formatCurrencyCents(cap)})",
            createdByUid = uid,
            createdByName = actorName,
            createdAtMillis = now
          )
          financeRepo.saveHomeBankAccount(next)
          financeRepo.saveHomeBankTransaction(tx)
          onPublishCloudActivity(
            listOf(FinanceRepository.ENTITY_HB_ACCOUNT to next.id, FinanceRepository.ENTITY_HB_TX to tx.id),
            null, ActivityAction.UPDATED, null, null
          ) { hid, uids ->
            financeCloudRepo.upsertHomeBankAccount(hid, next, uids).getOrThrow()
            financeCloudRepo.upsertHomeBankTransaction(hid, tx, uids).getOrThrow()
          }
          totalInterest += interest
          jarsCredited++
        }
      }
      if (jarsCredited > 0) {
        showBanner("Credited ${FinanceCalculationEngine.formatCurrencyCents(totalInterest)} interest across $jarsCredited Save jars!")
      } else {
        showBanner("No Save jars with positive balance eligible for APY interest.")
      }
    }
  }

  fun convertChorePointsToHomeBank(memberId: String, memberName: String, pointsToConvert: Int) {
    if (!activeAccessMember.value.canManageHomeBank && !activeAccessMember.value.canApproveTransfers) {
      showBanner("Parent approval required to convert chore/routine points into Home Bank cash.")
      return
    }
    if (pointsToConvert <= 0) {
      showBanner("Enter positive chore points to convert.")
      return
    }
    val conversionRule = homeBankRules.value.firstOrNull {
      it.isEnabled && it.ruleType == HomeBankRuleType.CHORE_POINT_CONVERSION
    }
    val centsPerPt = (conversionRule?.centsPerChorePoint ?: 5).coerceAtLeast(1)
    val rewardCents = pointsToConvert.toLong() * centsPerPt.toLong()

    scope.launch {
      val spendJar = financeRepo.getHomeBankAccountsSnapshot().firstOrNull {
        (it.ownerMemberId == memberId || it.ownerName.equals(memberName, ignoreCase = true)) &&
          it.accountType == HomeBankAccountType.SPEND_JAR
      } ?: HomeBankAccount(
        id = "hba_spend_${memberId.ifBlank { UUID.randomUUID().toString().take(6) }}",
        ownerMemberId = memberId,
        ownerName = memberName,
        accountType = HomeBankAccountType.SPEND_JAR,
        title = "$memberName Spend Jar",
        colorHex = "#4F46E5"
      ).also { financeRepo.saveHomeBankAccount(it) }

      creditJarDirectly(
        account = spendJar,
        amountCents = rewardCents,
        category = HomeBankTxCategory.CHORE_BONUS,
        note = "Redeemed $pointsToConvert Chore & Routine pts (@ ${centsPerPt}¢/pt)"
      )
      onRedeemChorePointsForAllowance(
        memberId,
        memberName,
        "Converted to Home Bank (${FinanceCalculationEngine.formatCurrencyCents(rewardCents)})",
        -pointsToConvert
      )
    }
  }

  // =========================================================================
  // ROLE ACCESS & GOVERNANCE RULES
  // =========================================================================

  fun saveFinanceAccessMember(member: FinanceAccessMember) {
    if (!activeAccessMember.value.canManageFamilyAndRoles && !actorGovernance.value.canManageMemberPermissions()) {
      showBanner("Only Household Admin can modify Finance member roles.")
      return
    }
    val updated = member.copy(updatedAtMillis = System.currentTimeMillis())
    onSyncMemberFinanceAccessToPolicy(updated)
    scope.launch {
      financeRepo.saveFinanceAccessMember(updated)
      onPublishCloudActivity(
        listOf(FinanceRepository.ENTITY_ACCESS_MEMBER to updated.id),
        ActivityCategory.FINANCE, ActivityAction.UPDATED,
        "Updated Finance access role for ${updated.displayName} (${updated.role.label})",
        "familyos://finance"
      ) { hid, uids -> financeCloudRepo.upsertFinanceAccessMember(hid, updated, uids).getOrThrow() }
      showBanner("Updated access permissions for ${updated.displayName}.")
    }
  }

  fun syncFinanceAccessMemberFromGovernance(member: FinanceAccessMember) {
    val updated = member.copy(updatedAtMillis = System.currentTimeMillis())
    scope.launch {
      financeRepo.saveFinanceAccessMember(updated)
      onPublishCloudActivity(
        listOf(FinanceRepository.ENTITY_ACCESS_MEMBER to updated.id),
        null, ActivityAction.UPDATED, null, null
      ) { hid, uids -> financeCloudRepo.upsertFinanceAccessMember(hid, updated, uids).getOrThrow() }
    }
  }

  fun updateGovernanceRules(updated: FinanceGovernanceRules) {
    if (!activeAccessMember.value.canManageFamilyAndRoles) {
      showBanner("Only Household Admin can change governance guardrails.")
      return
    }
    val stamped = updated.copy(updatedAtMillis = System.currentTimeMillis())
    scope.launch {
      financeRepo.saveGovernanceRules(stamped)
      onPublishCloudActivity(
        listOf(FinanceRepository.ENTITY_GOVERNANCE to stamped.id),
        ActivityCategory.FINANCE, ActivityAction.UPDATED,
        "Updated Finance governance guardrails",
        "familyos://finance"
      ) { hid, uids -> financeCloudRepo.upsertGovernanceRules(hid, stamped, uids).getOrThrow() }
      showBanner("Saved Finance governance rules.")
    }
  }

  fun addMerchantRule(keyword: String, category: AccountTxCategory, defaultNote: String) {
    val cleanKw = keyword.trim()
    if (cleanKw.isBlank()) return
    val current = governanceRules.value
    val nextList = current.merchantRules + MerchantCategoryRule(
      id = "mr_${UUID.randomUUID().toString().take(8)}",
      merchantKeyword = cleanKw,
      category = category,
      defaultNote = defaultNote.trim().ifBlank { category.label }
    )
    updateGovernanceRules(current.copy(merchantRules = nextList))
  }

  fun removeMerchantRule(ruleId: String) {
    val current = governanceRules.value
    updateGovernanceRules(current.copy(merchantRules = current.merchantRules.filterNot { it.id == ruleId }))
  }

  // =========================================================================
  // GEMINI AI FINANCIAL ADVISOR & RECEIPT SCANNER
  // =========================================================================

  private fun buildContextSnapshotPrompt(): String = FinanceAiAdvisorEngine.buildHouseholdFinancialContextPrompt(
    scope = _activeScope.value,
    summary = cashFlowSummary.value,
    locations = moneyLocations.value,
    expenses = recurringExpenses.value,
    creditCards = creditCards.value,
    milestones = milestones.value,
    buyGoals = financeWishlist.value,
    backingAudit = homeBankBackingAudit.value,
    pendingTransfersCount = pendingTransferCount.value,
    currencyCode = activeProfile.value?.currencyCode ?: "USD"
  )

  fun askAiAdvisor(question: String) {
    if (!activeAccessMember.value.canUseAiAdvisor || !governanceRules.value.allowAiAdvisor) {
      showBanner("AI Financial Advisor is disabled for this role in Governance.")
      return
    }
    val cleanQ = question.trim()
    if (cleanQ.isBlank()) {
      showBanner("Enter a financial question first.")
      return
    }
    aiJob?.cancel()
    aiJob = scope.launch {
      _aiState.value = FinanceAiUiState.Loading("Analyzing household cash flow & balances...")
      val ctx = buildContextSnapshotPrompt()
      try {
        FinanceAiAdvisorEngine.streamAdvisorAnswer(cleanQ, ctx).collect { partial ->
          _aiState.value = FinanceAiUiState.ChatSuccess(cleanQ, partial)
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _aiState.value = FinanceAiUiState.Error(e.localizedMessage ?: "Unable to reach AI Advisor right now.")
      }
    }
  }

  fun runFinancialHealthAudit() {
    if (!activeAccessMember.value.canUseAiAdvisor || !governanceRules.value.allowAiAdvisor) {
      showBanner("AI Audit is disabled for this role in Governance.")
      return
    }
    aiJob?.cancel()
    aiJob = scope.launch {
      _aiState.value = FinanceAiUiState.Loading("Generating structured financial health audit...")
      val ctx = buildContextSnapshotPrompt()
      FinanceAiAdvisorEngine.runStructuredAudit(ctx).fold(
        onSuccess = { report -> _aiState.value = FinanceAiUiState.AuditSuccess(report) },
        onFailure = { err -> _aiState.value = FinanceAiUiState.Error(err.localizedMessage ?: "Audit failed.") }
      )
    }
  }

  fun scanReceiptBitmap(bitmap: Bitmap, previewUri: String = "") {
    if (!activeAccessMember.value.canUseAiAdvisor) {
      showBanner("AI Receipt Scanner is restricted for your role.")
      return
    }
    aiJob?.cancel()
    aiJob = scope.launch {
      _aiState.value = FinanceAiUiState.Loading("Extracting merchant, total & category from receipt...")
      FinanceAiAdvisorEngine.scanReceiptBitmap(bitmap, governanceRules.value.merchantRules).fold(
        onSuccess = { res -> _aiState.value = FinanceAiUiState.ReceiptSuccess(res, previewUri) },
        onFailure = { err -> _aiState.value = FinanceAiUiState.Error(err.localizedMessage ?: "Could not scan receipt.") }
      )
    }
  }

  fun postScannedReceiptAsTransaction(
    receipt: ReceiptScanResult,
    accountId: String,
    previewUri: String = ""
  ) {
    if (receipt.totalCents <= 0L) {
      showBanner("Scanned receipt total is $0.00 — edit amount before posting.")
      return
    }
    recordAccountTransaction(
      AccountTransaction(
        accountId = accountId,
        direction = AccountTxDirection.WITHDRAWAL,
        category = receipt.category,
        amountCents = receipt.totalCents,
        note = receipt.suggestedNote.ifBlank { "${receipt.merchantName}: ${receipt.lineItemsSummary}" }.take(300),
        receiptImageUri = previewUri
      )
    )
    _aiState.value = FinanceAiUiState.Idle
  }

  fun resetAiState() {
    aiJob?.cancel()
    _aiState.value = FinanceAiUiState.Idle
  }

  fun updateForesightScenario(
    transform: (com.example.familyos.finance.domain.ForesightScenarioInput) -> com.example.familyos.finance.domain.ForesightScenarioInput
  ) {
    _foresightScenario.value = transform(_foresightScenario.value)
  }

  fun applyForesightPreset(preset: com.example.familyos.finance.domain.ForesightScenarioPreset) {
    _foresightScenario.value = com.example.familyos.finance.domain.FinanceForesightEngine.scenarioForPreset(
      preset = preset,
      currentHorizon = _foresightScenario.value.horizon
    )
  }

  fun resetForesightScenario() {
    _foresightScenario.value = com.example.familyos.finance.domain.ForesightScenarioInput(
      horizon = _foresightScenario.value.horizon
    )
  }

  fun generateForesightAiPlan() {
    if (!activeAccessMember.value.canUseAiAdvisor || !governanceRules.value.allowAiAdvisor) {
      showBanner("AI Foresight Strategist is disabled for this role in Governance.")
      return
    }
    foresightAiJob?.cancel()
    foresightAiJob = scope.launch {
      _foresightAiState.value = ForesightAiUiState.Loading("Modeling 90-day cash radar & multi-year scenario with Gemini...")
      val ctx = buildContextSnapshotPrompt()
      val report = foresightReport.value
      val currencyCode = activeProfile.value?.currencyCode?.ifBlank { "USD" } ?: "USD"
      FinanceAiAdvisorEngine.generateForesightActionPlan(ctx, report, currencyCode).fold(
        onSuccess = { plan -> _foresightAiState.value = ForesightAiUiState.Success(plan) },
        onFailure = { err ->
          _foresightAiState.value = ForesightAiUiState.Error(
            err.localizedMessage ?: "Unable to generate Finance Foresight plan right now."
          )
        }
      )
    }
  }

  fun resetForesightAiState() {
    foresightAiJob?.cancel()
    _foresightAiState.value = ForesightAiUiState.Idle
  }

  fun buildHouseholdSyncDiagnosticItemsCount(): Int {
    return moneyLocations.value.size +
      recurringExpenses.value.size +
      creditCards.value.size +
      milestones.value.size +
      financeWishlist.value.size +
      homeBankAccounts.value.size +
      homeBankTransferRequests.value.size
  }

  fun monthSummaryLabel(): String {
    val cal = Calendar.getInstance()
    return "${cal.get(Calendar.YEAR)}-${(cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')}"
  }
}
