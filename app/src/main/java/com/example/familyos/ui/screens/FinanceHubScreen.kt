package com.example.familyos.ui.screens

import com.example.familyos.ui.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familyos.domain.CashFlowSummary
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.domain.GiftBudgetPlan
import com.example.familyos.finance.domain.FinanceDashboardChartsState
import com.example.familyos.finance.domain.FinanceTransactionFilter
import com.example.familyos.finance.domain.HouseholdFinanceAlert
import com.example.familyos.finance.domain.MoneyLocationsPortfolioSummary
import com.example.familyos.finance.ui.FinanceAlertsBannerCard
import com.example.familyos.finance.ui.FinanceBudgetAndForecastTabContent
import com.example.familyos.finance.ui.FinanceDashboardChartsSection
import com.example.familyos.finance.ui.FinanceForesightTabContent
import com.example.familyos.finance.ui.FinanceQuickAddDialog
import com.example.familyos.finance.ui.FinanceTransactionFilterBar
import com.example.familyos.finance.ui.FinancialSummaryPrintDialog
import com.example.familyos.finance.ui.MoneyLocationsAllocationCard
import com.example.familyos.model.*
import com.example.familyos.ui.MainViewModel
import com.example.familyos.ui.compassDismissedTipKeys
import com.example.familyos.ui.dismissCompassSpaceTip
import com.example.familyos.ui.openFamilyGuideHub
import com.example.familyos.ui.components.SanctuarySubScreenTopBar
import com.example.familyos.ui.components.rememberResponsiveMetrics
import com.example.familyos.ui.components.responsiveScreenContainerModifier
import com.example.familyos.ui.delegates.FinanceHubTab
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.IndigoSidebarBottom
import com.example.ui.theme.IndigoSidebarTop
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseAllergy
import androidx.compose.material3.FloatingActionButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FinanceHubScreenHost(
  viewModel: MainViewModel,
  familyMembers: List<FamilyMember>,
  onOpenFoodBudget: () -> Unit,
  onBack: () -> Unit
) {
  val activeScope by viewModel.financeActiveScope.collectAsStateWithLifecycle()
  val selectedTab by viewModel.financeSelectedTab.collectAsStateWithLifecycle()
  BackHandler {
    if (selectedTab != FinanceHubTab.OVERVIEW) {
      viewModel.selectFinanceTab(FinanceHubTab.OVERVIEW)
    } else {
      onBack()
    }
  }
  val activeProfile by viewModel.financeActiveProfile.collectAsStateWithLifecycle()
  val locations by viewModel.financeMoneyLocations.collectAsStateWithLifecycle()
  val deposits by viewModel.financeRecurringDeposits.collectAsStateWithLifecycle()
  val transactions by viewModel.financeAccountTransactions.collectAsStateWithLifecycle()
  val expenses by viewModel.financeRecurringExpenses.collectAsStateWithLifecycle()
  val creditCards by viewModel.financeCreditCards.collectAsStateWithLifecycle()
  val milestones by viewModel.financeMilestones.collectAsStateWithLifecycle()
  val buyQueue by viewModel.financeBuyVsSaveQueue.collectAsStateWithLifecycle()
  val checkIns by viewModel.financeMonthlyCheckIns.collectAsStateWithLifecycle()
  val homeBankAccounts by viewModel.homeBankAccounts.collectAsStateWithLifecycle()
  val homeBankTransfers by viewModel.homeBankTransferRequests.collectAsStateWithLifecycle()
  val homeBankTransactions by viewModel.homeBankTransactions.collectAsStateWithLifecycle()
  val homeBankRules by viewModel.homeBankRules.collectAsStateWithLifecycle()
  val accessMembers by viewModel.financeAccessMembers.collectAsStateWithLifecycle()
  val compassDismissedTips by viewModel.compassDismissedTipKeys.collectAsStateWithLifecycle()
  val governanceRules by viewModel.financeGovernanceRules.collectAsStateWithLifecycle()
  val summary by viewModel.financeCashFlowSummary.collectAsStateWithLifecycle()
  val backingAudit by viewModel.homeBankBackingAudit.collectAsStateWithLifecycle()
  val activeAccessMember by viewModel.financeActiveAccessMember.collectAsStateWithLifecycle()
  val aiState by viewModel.financeAiState.collectAsStateWithLifecycle()
  val duplicateTxWarning by viewModel.financeDuplicateTxWarning.collectAsStateWithLifecycle()
  val purchasedGroceryCents by viewModel.financePurchasedGrocerySpendCents.collectAsStateWithLifecycle()
  val foodBudget by viewModel.foodBudget.collectAsStateWithLifecycle()
  val giftBudgetPlan by viewModel.giftBudgetPlan.collectAsStateWithLifecycle()
  val choreLogs by viewModel.choreLogs.collectAsStateWithLifecycle()
  val spaceWishlistItems by viewModel.wishlistItems.collectAsStateWithLifecycle()
  val transactionFilter by viewModel.financeTransactionFilter.collectAsStateWithLifecycle()
  val filteredTransactions by viewModel.financeFilteredTransactions.collectAsStateWithLifecycle()
  val locationsPortfolio by viewModel.financeMoneyLocationsPortfolio.collectAsStateWithLifecycle()
  val forecast12Month by viewModel.financeForecast12Month.collectAsStateWithLifecycle()
  val budgetAndSinkingFunds by viewModel.financeBudgetAndSinkingFunds.collectAsStateWithLifecycle()
  val financeAlerts by viewModel.financeHouseholdAlerts.collectAsStateWithLifecycle()
  val pocketMoneyAnalytics by viewModel.financePocketMoneyAnalytics.collectAsStateWithLifecycle()
  val dashboardCharts by viewModel.financeDashboardCharts.collectAsStateWithLifecycle()
  val foresightScenario by viewModel.financeForesightScenario.collectAsStateWithLifecycle()
  val foresightReport by viewModel.financeForesightReport.collectAsStateWithLifecycle()
  val foresightAiState by viewModel.financeForesightAiState.collectAsStateWithLifecycle()
  val deviceNotificationPrefs by viewModel.deviceNotificationPrefs.collectAsStateWithLifecycle()
  val householdName by viewModel.householdName.collectAsStateWithLifecycle()

  val memberPointsMap = remember(choreLogs) {
    choreLogs.groupBy { it.memberId }.mapValues { (_, list) ->
      list.sumOf { it.pointsDelta }.coerceAtLeast(0)
    }
  }
  val currencyCode = activeProfile?.currencyCode?.ifBlank { "USD" } ?: "USD"

  var showProfileDialog by remember { mutableStateOf(false) }
  var showQuickAddDialog by remember { mutableStateOf(false) }
  var showPrintSummaryDialog by remember { mutableStateOf(false) }
  var editingLocation by remember { mutableStateOf<MoneyLocation?>(null) }
  var showLocationDialog by remember { mutableStateOf(false) }
  var editingDeposit by remember { mutableStateOf<RecurringDeposit?>(null) }
  var showDepositDialog by remember { mutableStateOf(false) }
  var showTxDialog by remember { mutableStateOf(false) }
  var pendingDuplicateTx by remember { mutableStateOf<AccountTransaction?>(null) }
  var editingExpense by remember { mutableStateOf<RecurringExpense?>(null) }
  var showExpenseDialog by remember { mutableStateOf(false) }
  var editingCard by remember { mutableStateOf<CreditCardAccount?>(null) }
  var showCardDialog by remember { mutableStateOf(false) }
  var payingCard by remember { mutableStateOf<CreditCardAccount?>(null) }
  var editingMilestone by remember { mutableStateOf<CoupleMilestone?>(null) }
  var showMilestoneDialog by remember { mutableStateOf(false) }
  var contributingMilestone by remember { mutableStateOf<CoupleMilestone?>(null) }
  var editingWishlistItem by remember { mutableStateOf<FinanceWishlistItem?>(null) }
  var showWishlistDialog by remember { mutableStateOf(false) }
  var fundingWishlistItem by remember { mutableStateOf<FinanceWishlistItem?>(null) }
  var showCheckInDialog by remember { mutableStateOf(false) }
  var editingJar by remember { mutableStateOf<HomeBankAccount?>(null) }
  var showJarDialog by remember { mutableStateOf(false) }
  var transferSourceJar by remember { mutableStateOf<HomeBankAccount?>(null) }
  var creditingJar by remember { mutableStateOf<HomeBankAccount?>(null) }
  var showRuleDialog by remember { mutableStateOf(false) }
  var showChoreConvertDialog by remember { mutableStateOf(false) }
  var editingAccessMember by remember { mutableStateOf<FinanceAccessMember?>(null) }
  var showAccessMemberDialog by remember { mutableStateOf(false) }

  val metrics = rememberResponsiveMetrics()

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    floatingActionButton = {
      if (activeAccessMember.canEditAccountsAndCashFlow || activeAccessMember.canEditBudgetAndBills) {
        FloatingActionButton(
          onClick = { showQuickAddDialog = true },
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.testTag("finance_quick_add_fab")
        ) {
          Icon(Icons.Filled.Add, contentDescription = "Quick add to Finance")
        }
      }
    },
    topBar = {
      FinanceCompactActionBar(
        activeScope = activeScope,
        onSelectScope = { viewModel.setFinanceScope(it) },
        onOpenPrintKit = { showPrintSummaryDialog = true },
        onOpenProfileSettings = { showProfileDialog = true }
      )
    }
  ) { innerPadding ->
    val innerSubTabs = remember(selectedTab.spaceTabIndex, activeScope) {
      FinanceHubTab.subTabsForSpaceTab(selectedTab.spaceTabIndex, activeScope)
    }
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().then(responsiveScreenContainerModifier()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = metrics.verticalPadding, bottom = metrics.bottomStandardSafePadding)
      ) {
        if (selectedTab == FinanceHubTab.OVERVIEW) {
          // 1. Royal Indigo Hero Summary on Overview
          item(key = "finance_hero") {
            FinanceHeroBanner(
              activeScope = activeScope,
              summary = summary,
              currencyCode = currencyCode,
              hideBalances = activeAccessMember.hideHouseholdBankBalances
            )
          }

          item(key = "finance_compass_quick_tip") {
            com.example.familyos.guide.ui.SpaceQuickStartTipCard(
              tipKey = "tip_finance",
              dismissedTipKeys = compassDismissedTips,
              onDismissTip = { viewModel.dismissCompassSpaceTip(it) },
              onOpenGuideHub = { viewModel.openFamilyGuideHub() }
            )
          }
        } else if (innerSubTabs.size > 1) {
          // 2. Segmented 2-Way Inner Sub-Switch for Grouped Space Tabs
          item(key = "finance_inner_subtabs_${selectedTab.spaceTabIndex}") {
            FinanceInnerSubTabSwitch(
              subTabs = innerSubTabs,
              selectedTab = selectedTab,
              onSelectTab = { viewModel.selectFinanceTab(it) }
            )
          }
        }

        // 3. Active Tab Content
        item(key = "finance_tab_body_${selectedTab.name}") {
          when (selectedTab) {
            FinanceHubTab.OVERVIEW -> FinanceOverviewTabContent(
              activeScope = activeScope,
              currencyCode = currencyCode,
              summary = summary,
              activeProfile = activeProfile,
              alerts = financeAlerts,
              chartsState = dashboardCharts,
              foresightReadinessScore = foresightReport.readinessScore,
              foresightWarningsCount = foresightReport.warnings.size,
              foodBudget = foodBudget,
              purchasedGroceryCents = purchasedGroceryCents,
              giftBudgetPlan = giftBudgetPlan,
              checkIns = checkIns,
              hideBalances = activeAccessMember.hideHouseholdBankBalances,
              onAlertAction = { tabKey ->
                runCatching { FinanceHubTab.valueOf(tabKey) }.getOrNull()?.let { viewModel.selectFinanceTab(it) }
              },
              onOpenForesight = { viewModel.selectFinanceTab(FinanceHubTab.FORESIGHT) },
              onOpenWealthEco = { viewModel.selectFinanceTab(FinanceHubTab.WEALTH_ECO) },
              onEditProfile = { showProfileDialog = true },
              onRecordCheckIn = { showCheckInDialog = true },
              onOpenFoodBudget = onOpenFoodBudget
            )

            FinanceHubTab.WEALTH_ECO -> com.example.familyos.finance.ui.WealthSustainabilityTabHost(
              viewModel = viewModel,
              familyMembers = familyMembers,
              currencyCode = currencyCode,
              hideBalances = activeAccessMember.hideHouseholdBankBalances,
              cashFlowSummary = summary,
              creditCards = creditCards,
              homeBankAccounts = homeBankAccounts,
              householdName = householdName
            )

            FinanceHubTab.FORESIGHT -> FinanceForesightTabContent(
              currencyCode = currencyCode,
              scenario = foresightScenario,
              report = foresightReport,
              aiState = foresightAiState,
              lowCashFloorCents = deviceNotificationPrefs.lowCashFloorThresholdCents,
              hideBalances = activeAccessMember.hideHouseholdBankBalances,
              onUpdateScenario = { viewModel.updateFinanceForesightScenario(it) },
              onApplyPreset = { viewModel.applyFinanceForesightPreset(it) },
              onResetScenario = { viewModel.resetFinanceForesightScenario() },
              onGenerateAiPlan = { viewModel.generateFinanceForesightAiPlan() },
              onOpenDeepLink = { uri -> viewModel.handleScannedQrPayload(uri) },
              onOpenAlertThresholds = { viewModel.handleScannedQrPayload("familyos://reminders") }
            )

            FinanceHubTab.CASH_FLOW -> FinanceCashFlowTabContent(
              currencyCode = currencyCode,
              locations = locations,
              portfolio = locationsPortfolio,
              deposits = deposits,
              transactions = filteredTransactions,
              totalTransactionsCount = transactions.size,
              transactionFilter = transactionFilter,
              duplicateWarning = duplicateTxWarning,
              canEdit = activeAccessMember.canEditAccountsAndCashFlow,
              hideBalances = activeAccessMember.hideHouseholdBankBalances,
              onUpdateTransactionFilter = { viewModel.updateFinanceTransactionFilter(it) },
              onResetTransactionFilter = { viewModel.resetFinanceTransactionFilter() },
              onAddLocation = { editingLocation = null; showLocationDialog = true },
              onEditLocation = { editingLocation = it; showLocationDialog = true },
              onAddDeposit = { editingDeposit = null; showDepositDialog = true },
              onEditDeposit = { editingDeposit = it; showDepositDialog = true },
              onLogTransaction = { showTxDialog = true },
              onOverrideDuplicate = {
                pendingDuplicateTx?.let { viewModel.recordFinanceTransaction(it, allowDuplicateOverride = true) }
                pendingDuplicateTx = null
                viewModel.clearFinanceDuplicateWarning()
              },
              onDismissDuplicate = {
                pendingDuplicateTx = null
                viewModel.clearFinanceDuplicateWarning()
              }
            )

            FinanceHubTab.BUDGET_FORECAST -> FinanceBudgetAndForecastTabContent(
              currencyCode = currencyCode,
              forecast = forecast12Month,
              budgetReport = budgetAndSinkingFunds,
              hideBalances = activeAccessMember.hideHouseholdBankBalances,
              onOpenFoodBudget = onOpenFoodBudget,
              onAddBill = { editingExpense = null; showExpenseDialog = true },
              onAddMilestone = { editingMilestone = null; showMilestoneDialog = true }
            )

            FinanceHubTab.BILLS_CARDS -> FinanceBillsAndCardsTabContent(
              currencyCode = currencyCode,
              summary = summary,
              expenses = expenses,
              creditCards = creditCards,
              canEdit = activeAccessMember.canEditBudgetAndBills,
              onAddExpense = { editingExpense = null; showExpenseDialog = true },
              onEditExpense = { editingExpense = it; showExpenseDialog = true },
              onToggleExpensePaid = { viewModel.toggleFinanceExpensePaid(it, locations.firstOrNull()?.id) },
              onAddCard = { editingCard = null; showCardDialog = true },
              onEditCard = { editingCard = it; showCardDialog = true },
              onPayCard = { payingCard = it }
            )

            FinanceHubTab.GOALS -> FinanceGoalsAndBuyTabContent(
              currencyCode = currencyCode,
              buyQueue = buyQueue,
              milestones = milestones,
              canEdit = activeAccessMember.canEditMilestonesAndWishlist,
              onAddWishlistItem = { editingWishlistItem = null; showWishlistDialog = true },
              onEditWishlistItem = { editingWishlistItem = it; showWishlistDialog = true },
              onFundWishlistItem = { fundingWishlistItem = it },
              onToggleWishlistPurchased = { viewModel.toggleFinanceWishlistPurchased(it) },
              onAddMilestone = { editingMilestone = null; showMilestoneDialog = true },
              onEditMilestone = { editingMilestone = it; showMilestoneDialog = true },
              onContributeMilestone = { contributingMilestone = it },
              spaceWishlistItems = spaceWishlistItems,
              onImportSpaceWishlistItem = { viewModel.importSpaceWishlistItemToFinance(it) },
              onLinkMilestoneToHouseholdGoal = { viewModel.linkFinanceMilestoneToHouseholdGoal(it) }
            )

            FinanceHubTab.HOME_BANK -> FinanceHomeBankTabContent(
              currencyCode = currencyCode,
              backingAudit = backingAudit,
              accounts = homeBankAccounts,
              transferRequests = homeBankTransfers,
              transactions = homeBankTransactions,
              rules = homeBankRules,
              activeAccessMember = activeAccessMember,
              pocketMoneyAnalytics = pocketMoneyAnalytics,
              onAddJar = { editingJar = null; showJarDialog = true },
              onEditJar = { editingJar = it; showJarDialog = true },
              onRequestTransfer = { transferSourceJar = it },
              onDirectCreditJar = { creditingJar = it },
              onMarkPaid = { viewModel.markHomeBankTransferPaid(it) },
              onSettleOrCancel = { req, status -> viewModel.settleOrCancelHomeBankTransfer(req, status) },
              onAddRule = { showRuleDialog = true },
              onDeleteRule = { viewModel.deleteHomeBankRule(it) },
              onRunAllowancesNow = { viewModel.runHomeBankAllowanceCyclesNow() },
              onApplyInterestNow = { viewModel.applyHomeBankSaveInterestNow() },
              onOpenChoreConversion = { showChoreConvertDialog = true }
            )

            FinanceHubTab.AI_GUARDRAILS -> FinanceAiAndGuardrailsTabContent(
              currencyCode = currencyCode,
              aiState = aiState,
              locations = locations,
              governanceRules = governanceRules,
              accessMembers = accessMembers,
              activeAccessMember = activeAccessMember,
              onAskAi = { viewModel.askFinanceAiAdvisor(it) },
              onRunAudit = { viewModel.runFinanceAiAudit() },
              onScanReceipt = { bmp, uri -> viewModel.scanFinanceReceipt(bmp, uri) },
              onPostScannedReceipt = { rec, acctId, uri -> viewModel.postScannedFinanceReceipt(rec, acctId, uri) },
              onResetAi = { viewModel.resetFinanceAiState() },
              onSaveGovernanceRules = { viewModel.updateFinanceGovernanceRules(it) },
              onAddMerchantRule = { kw, cat, note -> viewModel.addFinanceMerchantRule(kw, cat, note) },
              onRemoveMerchantRule = { viewModel.removeFinanceMerchantRule(it) },
              onAddOrEditAccessMember = { editingAccessMember = it; showAccessMemberDialog = true }
            )
          }
        }
      }
    }
  }

  // ---- Active Modal Dialogs ----
  if (showProfileDialog) {
    FinancialProfileEditorDialog(
      existing = activeProfile,
      currencyCode = currencyCode,
      onDismiss = { showProfileDialog = false },
      onSave = {
        viewModel.saveFinancialProfile(it)
        showProfileDialog = false
      }
    )
  }
  if (showLocationDialog) {
    MoneyLocationEditorDialog(
      existing = editingLocation,
      onDismiss = { showLocationDialog = false },
      onSave = {
        viewModel.saveFinanceMoneyLocation(it)
        showLocationDialog = false
      },
      onDelete = editingLocation?.let { loc ->
        {
          viewModel.deleteFinanceMoneyLocation(loc)
          showLocationDialog = false
        }
      }
    )
  }
  if (showDepositDialog) {
    RecurringDepositEditorDialog(
      existing = editingDeposit,
      locations = locations,
      onDismiss = { showDepositDialog = false },
      onSave = {
        viewModel.saveFinanceRecurringDeposit(it)
        showDepositDialog = false
      },
      onDelete = editingDeposit?.let { dep ->
        {
          viewModel.deleteFinanceRecurringDeposit(dep)
          showDepositDialog = false
        }
      }
    )
  }
  if (showTxDialog) {
    AccountTransactionEditorDialog(
      locations = locations,
      onDismiss = { showTxDialog = false },
      onSave = { tx ->
        pendingDuplicateTx = tx
        viewModel.recordFinanceTransaction(tx)
        showTxDialog = false
      }
    )
  }
  if (showExpenseDialog) {
    RecurringExpenseEditorDialog(
      existing = editingExpense,
      onDismiss = { showExpenseDialog = false },
      onSave = {
        viewModel.saveFinanceRecurringExpense(it)
        showExpenseDialog = false
      },
      onDelete = editingExpense?.let { exp ->
        {
          viewModel.deleteFinanceRecurringExpense(exp)
          showExpenseDialog = false
        }
      }
    )
  }
  if (showCardDialog) {
    CreditCardEditorDialog(
      existing = editingCard,
      onDismiss = { showCardDialog = false },
      onSave = {
        viewModel.saveFinanceCreditCard(it)
        showCardDialog = false
      },
      onDelete = editingCard?.let { c ->
        {
          viewModel.deleteFinanceCreditCard(c)
          showCardDialog = false
        }
      }
    )
  }
  payingCard?.let { card ->
    CardPaymentDialog(
      card = card,
      locations = locations,
      onDismiss = { payingCard = null },
      onPay = { amt, srcId ->
        viewModel.recordFinanceCardPayment(card, amt, srcId)
        payingCard = null
      }
    )
  }
  if (showMilestoneDialog) {
    MilestoneEditorDialog(
      existing = editingMilestone,
      onDismiss = { showMilestoneDialog = false },
      onSave = {
        viewModel.saveFinanceMilestone(it)
        showMilestoneDialog = false
      },
      onDelete = editingMilestone?.let { m ->
        {
          viewModel.deleteFinanceMilestone(m)
          showMilestoneDialog = false
        }
      }
    )
  }
  contributingMilestone?.let { m ->
    QuickAmountDialog(
      title = "Contribute to ${m.title}",
      subtitle = "Saved ${FinanceCalculationEngine.formatCurrencyCents(m.savedSoFarCents, currencyCode)}",
      confirmLabel = "Add Contribution",
      onDismiss = { contributingMilestone = null },
      onConfirm = { amt, _ ->
        viewModel.contributeToFinanceMilestone(m, amt)
        contributingMilestone = null
      }
    )
  }
  if (showWishlistDialog) {
    FinanceWishlistEditorDialog(
      existing = editingWishlistItem,
      onDismiss = { showWishlistDialog = false },
      onSave = {
        viewModel.saveFinanceWishlistItem(it)
        showWishlistDialog = false
      },
      onDelete = editingWishlistItem?.let { item ->
        {
          viewModel.deleteFinanceWishlistItem(item)
          showWishlistDialog = false
        }
      }
    )
  }
  fundingWishlistItem?.let { item ->
    QuickAmountDialog(
      title = "Fund ${item.title}",
      subtitle = "Target ${FinanceCalculationEngine.formatCurrencyCents(item.priceCents, currencyCode)}",
      confirmLabel = "Fund Goal",
      onDismiss = { fundingWishlistItem = null },
      onConfirm = { amt, _ ->
        viewModel.fundFinanceWishlistItem(item, amt)
        fundingWishlistItem = null
      }
    )
  }
  if (showCheckInDialog) {
    MonthlyCheckInDialog(
      onDismiss = { showCheckInDialog = false },
      onSave = { hi, next, stress, consistent ->
        viewModel.recordFinanceMonthlyCheckIn(hi, next, stress, consistent)
        showCheckInDialog = false
      }
    )
  }
  if (showJarDialog) {
    HomeBankAccountEditorDialog(
      existing = editingJar,
      familyMembers = familyMembers,
      onDismiss = { showJarDialog = false },
      onSave = {
        viewModel.saveHomeBankAccount(it)
        showJarDialog = false
      },
      onDelete = editingJar?.let { jar ->
        {
          viewModel.deleteHomeBankAccount(jar)
          showJarDialog = false
        }
      }
    )
  }
  transferSourceJar?.let { src ->
    HomeBankTransferDialog(
      sourceAccount = src,
      allAccounts = homeBankAccounts,
      onDismiss = { transferSourceJar = null },
      onSubmit = { dest, reqType, amt, title, note, method ->
        viewModel.submitHomeBankTransferRequest(src, dest, reqType, amt, title, note, method)
        transferSourceJar = null
      }
    )
  }
  creditingJar?.let { jar ->
    QuickAmountDialog(
      title = "Credit ${jar.title}",
      subtitle = "Appends an immutable credit entry to ${jar.ownerName}'s jar",
      confirmLabel = "Credit Jar",
      onDismiss = { creditingJar = null },
      onConfirm = { amt, note ->
        viewModel.creditHomeBankJar(jar, amt, HomeBankTxCategory.TREASURY_DEPOSIT, note.ifBlank { "Parent deposit" })
        creditingJar = null
      }
    )
  }
  if (showRuleDialog) {
    HomeBankRuleEditorDialog(
      existing = null,
      familyMembers = familyMembers,
      onDismiss = { showRuleDialog = false },
      onSave = {
        viewModel.saveHomeBankRule(it)
        showRuleDialog = false
      }
    )
  }
  if (showChoreConvertDialog) {
    val centsPerPt = homeBankRules.firstOrNull { it.isEnabled && it.ruleType == HomeBankRuleType.CHORE_POINT_CONVERSION }?.centsPerChorePoint ?: 5
    ChorePointsConversionDialog(
      familyMembers = familyMembers,
      memberPointsMap = memberPointsMap,
      centsPerPoint = centsPerPt,
      onDismiss = { showChoreConvertDialog = false },
      onConvert = { mId, mName, pts ->
        viewModel.convertChorePointsToHomeBank(mId, mName, pts)
        showChoreConvertDialog = false
      }
    )
  }
  if (showAccessMemberDialog) {
    FinanceAccessMemberEditorDialog(
      existing = editingAccessMember,
      familyMembers = familyMembers,
      onDismiss = { showAccessMemberDialog = false },
      onSave = {
        viewModel.saveFinanceAccessMember(it)
        showAccessMemberDialog = false
      }
    )
  }
  if (showQuickAddDialog) {
    FinanceQuickAddDialog(
      onDismiss = { showQuickAddDialog = false },
      onLogTransaction = { showTxDialog = true },
      onAddBill = { editingExpense = null; showExpenseDialog = true },
      onAddCreditCard = { editingCard = null; showCardDialog = true },
      onAddMilestone = { editingMilestone = null; showMilestoneDialog = true },
      onAddBuyGoal = { editingWishlistItem = null; showWishlistDialog = true },
      onOpenReceiptScanner = { viewModel.selectFinanceTab(FinanceHubTab.AI_GUARDRAILS) }
    )
  }
  if (showPrintSummaryDialog) {
    FinancialSummaryPrintDialog(
      summary = summary,
      backingAudit = backingAudit,
      currencyCode = currencyCode,
      onDismiss = { showPrintSummaryDialog = false },
      onLaunchPrintCenter = { viewModel.openQuickPrintForFinance() }
    )
  }
}

@Composable
private fun FinanceCompactActionBar(
  activeScope: FinanceScope,
  onSelectScope: (FinanceScope) -> Unit,
  onOpenPrintKit: () -> Unit,
  onOpenProfileSettings: () -> Unit
) {
  val metrics = rememberResponsiveMetrics()
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier.fillMaxWidth().testTag("finance_compact_action_bar")
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = metrics.topBarHorizontalPadding, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            FinanceScope.entries.forEach { scp ->
              val isSelected = activeScope == scp
              val shortText = if (scp == FinanceScope.FAMILY_SHARED) "Family" else "Private"
              Surface(
                onClick = { onSelectScope(scp) },
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .heightIn(min = 48.dp)
                  .testTag("finance_scope_${scp.name.lowercase(Locale.US)}"),
                shape = RoundedCornerShape(11.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center
                ) {
                  Icon(
                    imageVector = if (scp == FinanceScope.PERSONAL_PRIVATE) Icons.Filled.Lock else Icons.Filled.Shield,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                  )
                  Spacer(modifier = Modifier.width(5.dp))
                  Text(
                    text = if (metrics.isCompactNarrow) shortText else scp.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }
        }

        IconButton(
          onClick = onOpenPrintKit,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("finance_print_kit_btn")
        ) {
          Icon(
            Icons.Filled.Print,
            contentDescription = "Print Financial Continuity Kit",
            tint = MaterialTheme.colorScheme.primary
          )
        }
        IconButton(
          onClick = onOpenProfileSettings,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("finance_profile_btn")
        ) {
          Icon(
            Icons.Filled.Settings,
            contentDescription = "Financial profile settings",
            tint = MaterialTheme.colorScheme.primary
          )
        }
      }
      HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
      )
    }
  }
}

@Composable
private fun FinanceInnerSubTabSwitch(
  subTabs: List<FinanceHubTab>,
  selectedTab: FinanceHubTab,
  onSelectTab: (FinanceHubTab) -> Unit
) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("finance_inner_subtab_switch"),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      subTabs.forEach { tab ->
        val isSelected = selectedTab == tab
        Surface(
          onClick = { onSelectTab(tab) },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("finance_tab_${tab.name.lowercase(Locale.US)}"),
          shape = RoundedCornerShape(12.dp),
          color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
          contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
          tonalElevation = if (isSelected) 2.dp else 0.dp
        ) {
          Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = tab.label,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FinanceHeroBanner(
  activeScope: FinanceScope,
  summary: CashFlowSummary,
  currencyCode: String,
  hideBalances: Boolean
) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("finance_hero_banner"),
    shape = RoundedCornerShape(22.dp),
    color = Color.Transparent,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(Brush.verticalGradient(listOf(IndigoSidebarTop, IndigoSidebarBottom)))
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.14f)
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            imageVector = if (activeScope == FinanceScope.PERSONAL_PRIVATE) Icons.Filled.Lock else Icons.Filled.Shield,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(14.dp)
          )
          Text(
            text = if (activeScope == FinanceScope.PERSONAL_PRIVATE) {
              "Personal Private Vault"
            } else {
              "Household Cash Flow, Jars & Continuity"
            },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
          )
        }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
          Text("Liquid Cash", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
          Text(
            text = if (hideBalances) "••••" else FinanceCalculationEngine.formatCurrencyCents(summary.totalLiquidCashCents, currencyCode),
            style = MaterialTheme.typography.titleLarge,
            fontFamily = FrauncesFontFamily,
            fontWeight = FontWeight.Bold,
            color = Color.White
          )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text("Monthly Surplus", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
          Text(
            text = if (hideBalances) "••••" else FinanceCalculationEngine.formatCurrencyCents(summary.estimatedMonthlySurplusCents, currencyCode),
            style = MaterialTheme.typography.titleLarge,
            fontFamily = FrauncesFontFamily,
            fontWeight = FontWeight.Bold,
            color = if (summary.estimatedMonthlySurplusCents >= 0L) Color(0xFF86EFAC) else Color(0xFFFCA5A5)
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text("Health Score", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
          Text(
            "${summary.healthScore}/100",
            style = MaterialTheme.typography.titleLarge,
            fontFamily = FrauncesFontFamily,
            fontWeight = FontWeight.Bold,
            color = Color.White
          )
        }
      }
    }
  }
}

@Composable
private fun FinanceOverviewTabContent(
  activeScope: FinanceScope,
  currencyCode: String,
  summary: CashFlowSummary,
  activeProfile: FinancialProfile?,
  alerts: List<HouseholdFinanceAlert>,
  chartsState: FinanceDashboardChartsState,
  foresightReadinessScore: Int,
  foresightWarningsCount: Int,
  foodBudget: FoodBudget,
  purchasedGroceryCents: Long,
  giftBudgetPlan: GiftBudgetPlan,
  checkIns: List<MonthlyCheckIn>,
  hideBalances: Boolean,
  onAlertAction: (String) -> Unit,
  onOpenForesight: () -> Unit,
  onOpenWealthEco: () -> Unit,
  onEditProfile: () -> Unit,
  onRecordCheckIn: () -> Unit,
  onOpenFoodBudget: () -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // 0. Live Household Finance Alerts Strip
    FinanceAlertsBannerCard(alerts = alerts, onAlertAction = onAlertAction)

    // 0.25. Family Wealth, Financial Mastery & Sustainability Academy Callout
    Card(
      modifier = Modifier.fillMaxWidth().testTag("finance_overview_wealth_eco_cta"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = Color(0xFF1B6B50).copy(alpha = 0.12f)),
      border = BorderStroke(1.dp, Color(0xFF1B6B50).copy(alpha = 0.35f))
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Wealth & Sustainability Academy",
            style = MaterialTheme.typography.titleSmall,
            fontFamily = FrauncesFontFamily,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1B6B50)
          )
          Text(
            text = "6-pillar family money lessons, Compound/Debt/FI labs, Kid 4-Jars, Eco-savings & AI Coach.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Spacer(Modifier.width(10.dp))
        Button(
          onClick = onOpenWealthEco,
          colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color(0xFF1B6B50)),
          modifier = Modifier.heightIn(min = 48.dp).testTag("finance_overview_open_wealth_eco_btn")
        ) {
          Text("Open")
        }
      }
    }

    // 0.5. Quick Finance Foresight Callout Banner
    Card(
      modifier = Modifier.fillMaxWidth().testTag("finance_overview_foresight_cta"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f))
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Finance Foresight • Score $foresightReadinessScore/100",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = if (foresightWarningsCount > 0) {
              "$foresightWarningsCount early warning(s) detected in your 90-day cash radar."
            } else {
              "Run 12M–5Y What-If scenarios and generate an AI wealth action plan."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Spacer(Modifier.width(10.dp))
        FilledTonalButton(
          onClick = onOpenForesight,
          modifier = Modifier.heightIn(min = 48.dp).testTag("finance_overview_open_foresight_btn")
        ) {
          Text("Foresight")
        }
      }
    }

    // 0.75. Interactive Finance Dashboard Graphs & Charts Suite
    FinanceDashboardChartsSection(
      chartsState = chartsState,
      activeScope = activeScope,
      currencyCode = currencyCode,
      hideBalances = hideBalances,
      onNavigateTabKey = onAlertAction,
      onOpenForesight = onOpenForesight
    )

    // 1. Emergency Runway & Monthly Flow
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Emergency Runway & Cash Pulse", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        LinearProgressIndicator(
          progress = { (summary.emergencyFundedPercent / 100f).coerceIn(0f, 1f) },
          modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
          color = MintPrimary
        )
        Text(
          text = if (hideBalances) "Emergency reserve masked (${summary.emergencyFundedPercent}% funded)" else "${summary.emergencyFundedPercent}% of ${FinanceCalculationEngine.formatCurrencyCents(summary.emergencyTargetCents, currencyCode)} target • ${String.format(Locale.US, "%.1f", summary.emergencyRunwayMonths)} mo runway",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider()
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Expected Monthly Income", style = MaterialTheme.typography.bodySmall)
          Text(if (hideBalances) "••••" else FinanceCalculationEngine.formatCurrencyCents(summary.monthlyExpectedIncomeCents, currencyCode), fontWeight = FontWeight.Bold)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Bills + Cards + Food + Gifts", style = MaterialTheme.typography.bodySmall)
          val commitments = summary.monthlyRecurringBillsCents + summary.monthlyCardPlannedPayCents +
            summary.foodBudgetMonthlyCents + summary.monthlyGiftBudgetReserveCents
          Text(if (hideBalances) "••••" else FinanceCalculationEngine.formatCurrencyCents(commitments, currencyCode), fontWeight = FontWeight.Bold)
        }
        OutlinedButton(onClick = onEditProfile, modifier = Modifier.heightIn(min = 48.dp)) {
          Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(activeProfile?.displayName ?: "Configure Baseline Income")
        }
      }
    }

    // 2. Live FamilyOS Food & Gift Budget Bridge
    Card(
      modifier = Modifier.fillMaxWidth().testTag("finance_food_gift_bridge_card"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.Restaurant, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text("Connected Food & Gift Budgets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Text(
          "Monthly Food Cap: ${FinanceCalculationEngine.formatCurrencyCents(foodBudget.monthlyBudgetCents.toLong(), currencyCode)} • Purchased Groceries: ${FinanceCalculationEngine.formatCurrencyCents(purchasedGroceryCents, currencyCode)}",
          style = MaterialTheme.typography.bodySmall
        )
        Text(
          "Relationships Annual Gift Reserve: ${FinanceCalculationEngine.formatCurrencyCents(giftBudgetPlan.totalAllocatedCents.toLong(), currencyCode)}/yr (${FinanceCalculationEngine.formatCurrencyCents(summary.monthlyGiftBudgetReserveCents, currencyCode)}/mo)",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FilledTonalButton(onClick = onOpenFoodBudget, modifier = Modifier.heightIn(min = 48.dp).testTag("finance_open_food_budget_btn")) {
          Text("Open Food & Gift Budget")
        }
      }
    }

    // 3. Monthly Check-Ins
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Monthly Check-Ins (${checkIns.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Button(onClick = onRecordCheckIn, modifier = Modifier.heightIn(min = 48.dp).testTag("finance_new_checkin_btn")) {
            Text("Check-In")
          }
        }
        if (checkIns.isEmpty()) {
          Text("Capture a monthly snapshot of liquid cash, paid bills, debt, and grocery spend.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          checkIns.take(4).forEach { ci ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f), modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${ci.monthKey} • Stress ${ci.stressScore}/5", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Cash ${FinanceCalculationEngine.formatCurrencyCents(ci.cashSnapshotCents, currencyCode)} • Debt ${FinanceCalculationEngine.formatCurrencyCents(ci.totalDebtBalanceCents, currencyCode)}", style = MaterialTheme.typography.labelSmall)
                if (ci.highlights.isNotBlank()) Text("Win: ${ci.highlights}", style = MaterialTheme.typography.bodySmall)
                if (ci.nextMonthFocus.isNotBlank()) Text("Focus: ${ci.nextMonthFocus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FinanceCashFlowTabContent(
  currencyCode: String,
  locations: List<MoneyLocation>,
  portfolio: MoneyLocationsPortfolioSummary,
  deposits: List<RecurringDeposit>,
  transactions: List<AccountTransaction>,
  totalTransactionsCount: Int,
  transactionFilter: FinanceTransactionFilter,
  duplicateWarning: String?,
  canEdit: Boolean,
  hideBalances: Boolean,
  onUpdateTransactionFilter: ((FinanceTransactionFilter) -> FinanceTransactionFilter) -> Unit,
  onResetTransactionFilter: () -> Unit,
  onAddLocation: () -> Unit,
  onEditLocation: (MoneyLocation) -> Unit,
  onAddDeposit: () -> Unit,
  onEditDeposit: (RecurringDeposit) -> Unit,
  onLogTransaction: () -> Unit,
  onOverrideDuplicate: () -> Unit,
  onDismissDuplicate: () -> Unit
) {
  val dateFmt = SimpleDateFormat("MMM d", Locale.US)

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    if (!duplicateWarning.isNullOrBlank()) {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AmberAlert.copy(alpha = 0.14f)),
        border = BorderStroke(1.dp, AmberAlert)
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = AmberAlert)
            Text(duplicateWarning, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = onOverrideDuplicate, modifier = Modifier.heightIn(min = 48.dp)) { Text("Record Anyway") }
            OutlinedButton(onClick = onDismissDuplicate, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
          }
        }
      }
    }

    // 0. Money Locations Portfolio Summary
    MoneyLocationsAllocationCard(
      portfolio = portfolio,
      currencyCode = currencyCode,
      hideBalances = hideBalances
    )

    // 1. Real Money Locations
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Money Locations (${locations.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          if (canEdit) {
            FilledTonalButton(onClick = onAddLocation, modifier = Modifier.heightIn(min = 48.dp).testTag("finance_add_location_btn")) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Account")
            }
          }
        }
        if (locations.isEmpty()) {
          Text("Add your Checking, High-Yield Savings, Cash Safe, or Brokerage accounts.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          locations.forEach { loc ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f), modifier = Modifier.fillMaxWidth()) {
              Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(loc.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Text(
                    "${loc.type.label}" +
                      (if (loc.institutionName.isNotBlank()) " • ${loc.institutionName}" else "") +
                      (if (loc.countsTowardHomeBankBacking) " • Home Bank Backed" else ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Text(
                  text = if (hideBalances) "••••" else FinanceCalculationEngine.formatCurrencyCents(loc.balanceCents, currencyCode),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold
                )
                if (canEdit) {
                  IconButton(onClick = { onEditLocation(loc) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit account")
                  }
                }
              }
            }
          }
        }
      }
    }

    // 2. Recurring Paychecks & Deposits
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Savings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Recurring Deposits (${deposits.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          if (canEdit) {
            FilledTonalButton(onClick = onAddDeposit, modifier = Modifier.heightIn(min = 48.dp)) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Income")
            }
          }
        }
        if (deposits.isEmpty()) {
          Text("Add biweekly or monthly paychecks to project net cash surplus.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          deposits.forEach { dep ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text(dep.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("${dep.frequency.label} • Pay day ${dep.nextPayDayOfMonth}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Text(if (hideBalances) "••••" else FinanceCalculationEngine.formatCurrencyCents(dep.amountCents, currencyCode), fontWeight = FontWeight.Bold, color = MintPrimary)
              if (canEdit) {
                IconButton(onClick = { onEditDeposit(dep) }, modifier = Modifier.size(48.dp)) {
                  Icon(Icons.Filled.Edit, contentDescription = "Edit deposit")
                }
              }
            }
          }
        }
      }
    }

    // 3. Recent Transactions Feed with Search, Direction & Sort Filters
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Account Transactions (${transactions.size}/$totalTransactionsCount)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          if (canEdit) {
            Button(onClick = onLogTransaction, modifier = Modifier.heightIn(min = 48.dp).testTag("finance_log_tx_btn")) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Log Tx")
            }
          }
        }
        if (totalTransactionsCount > 0) {
          FinanceTransactionFilterBar(
            filter = transactionFilter,
            totalMatches = transactions.size,
            onUpdateFilter = onUpdateTransactionFilter,
            onReset = onResetTransactionFilter
          )
        }
        if (transactions.isEmpty()) {
          Text(
            if (transactionFilter.isActive) "No transactions match your current filter." else "No transactions logged yet. Deposits and withdrawals update account balances live.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          transactions.take(15).forEach { tx ->
            val isDeposit = tx.direction == AccountTxDirection.DEPOSIT
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text(tx.note.ifBlank { tx.category.label }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${tx.category.label} • ${dateFmt.format(Date(tx.timestampMillis))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Text(
                text = if (hideBalances) "••••" else ((if (isDeposit) "+" else "-") + FinanceCalculationEngine.formatCurrencyCents(tx.amountCents, currencyCode)),
                fontWeight = FontWeight.Bold,
                color = if (isDeposit) MintPrimary else RoseAllergy
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
          }
        }
      }
    }
  }
}
