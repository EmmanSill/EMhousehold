package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.domain.HouseholdEmailComposerEngine
import com.example.familyos.domain.NotificationEngine
import com.example.familyos.finance.domain.FinanceAlertSeverity
import com.example.familyos.finance.domain.FinanceAnalyticsAndForecastEngine
import com.example.familyos.finance.domain.FinanceDataFilterEngine
import com.example.familyos.finance.domain.FinanceTransactionFilter
import com.example.familyos.finance.domain.FinanceTransactionSort
import com.example.familyos.finance.ui.FinanceAlertsBannerCard
import com.example.familyos.finance.ui.FinanceBudgetAndForecastTabContent
import com.example.familyos.finance.ui.FinanceQuickAddDialog
import com.example.familyos.finance.ui.SavingsGoalProgressChart
import com.example.familyos.model.*
import com.example.familyos.widget.FinanceWidgetBillRow
import com.example.familyos.widget.FinanceWidgetGoalRow
import com.example.familyos.widget.FinanceWidgetPreferencesStore
import com.example.familyos.widget.FinanceWidgetSnapshot
import com.example.familyos.widget.FinancialOverviewWidgetProvider
import com.example.familyos.widget.GoalsWishlistWidgetProvider
import com.example.familyos.widget.HomeBankJarsWidgetProvider
import com.example.familyos.widget.UpcomingBillsWidgetProvider
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FinanceSuiteIntegrationTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
  }

  private fun sampleProfile() = FinancialProfile(
    id = "main",
    displayName = "Sanctuary Family",
    monthlyIncomeCents = 600_000L,
    incomeIncludesPartner = true,
    partnerMonthlyIncomeCents = 300_000L,
    cashReserveCents = 1_200_000L,
    savingsReserveCents = 800_000L,
    emergencyTargetMonths = 6,
    currencyCode = "USD"
  )

  private fun sampleLocations() = listOf(
    MoneyLocation(
      id = "loc_chk",
      name = "Family Checking",
      type = MoneyLocationType.BANK_CHECKING,
      balanceCents = 1_200_000L,
      annualYieldPercent = 0.5,
      countsTowardHomeBankBacking = true
    ),
    MoneyLocation(
      id = "loc_hysa",
      name = "Emergency HYSA",
      type = MoneyLocationType.BANK_SAVINGS,
      balanceCents = 1_800_000L,
      annualYieldPercent = 4.5,
      countsTowardHomeBankBacking = true
    ),
    MoneyLocation(
      id = "loc_inv",
      name = "Index Portfolio",
      type = MoneyLocationType.INVESTMENT,
      balanceCents = 2_500_000L,
      annualYieldPercent = 7.0
    )
  )

  @Test
  fun forecast12Month_tracksDebtPaydownSavingsYieldAndNetWorthGrowth() {
    val profile = sampleProfile()
    val locations = sampleLocations()
    val expenses = listOf(
      RecurringExpense(
        id = "exp_rent",
        name = "Mortgage",
        category = ExpenseCategory.HOUSING,
        amountCents = 220_000L,
        dueDayOfMonth = 1,
        paidThisMonth = false
      ),
      RecurringExpense(
        id = "exp_net",
        name = "Fiber Internet",
        category = ExpenseCategory.UTILITIES,
        amountCents = 8_000L,
        dueDayOfMonth = 12,
        isSubscription = true,
        paidThisMonth = false
      )
    )
    val cards = listOf(
      CreditCardAccount(
        id = "cc_1",
        nickname = "Rewards Visa",
        statementBalanceCents = 180_000L,
        creditLimitCents = 1_000_000L,
        aprPercent = 19.99,
        minimumPaymentCents = 5_000L,
        plannedMonthlyPaymentCents = 40_000L,
        dueDayOfMonth = 20
      )
    )
    val milestones = listOf(
      CoupleMilestone(
        id = "ms_inv",
        type = FinanceMilestoneType.INVESTMENT,
        title = "Retirement Boost",
        targetAmountCents = 5_000_000L,
        savedSoFarCents = 1_000_000L,
        monthlyContributionCents = 50_000L,
        expectedAnnualReturnPercent = 7.0
      )
    )
    val foodBudget = FoodBudget(weeklyBudgetCents = 25_000, monthlyBudgetCents = 100_000, annualGiftBudgetCents = 120_000)

    val summary = FinanceCalculationEngine.computeCashFlowSummary(
      profile = profile,
      locations = locations,
      deposits = emptyList(),
      expenses = expenses,
      creditCards = cards,
      milestones = milestones,
      foodBudget = foodBudget,
      purchasedGroceriesThisMonthCents = 65_000L,
      annualGiftBudgetCents = foodBudget.annualGiftBudgetCents.toLong()
    )

    val forecast = FinanceAnalyticsAndForecastEngine.compute12MonthForecast(
      summary = summary,
      locations = locations,
      creditCards = cards,
      milestones = milestones
    )

    assertEquals(12, forecast.months.size)
    assertTrue(forecast.ending12MonthNetWorthCents > forecast.startingNetWorthCents)
    assertTrue(forecast.netWorthDeltaCents > 0L)
    assertEquals(0L, forecast.months.last().endingCreditDebtCents)
    assertTrue(forecast.projectedAnnualInterestSavedOrEarnedCents > 0L)
    assertTrue(forecast.months.last().endingInvestmentsCents > summary.totalInvestmentsCents)
  }

  @Test
  fun budgetAndSinkingFunds_bridgesKitchenFoodBudgetAndGiftsReserve() {
    val foodBudget = FoodBudget(weeklyBudgetCents = 20_000, monthlyBudgetCents = 80_000, annualGiftBudgetCents = 120_000)
    val expenses = listOf(
      RecurringExpense(
        id = "exp_house",
        name = "Rent",
        category = ExpenseCategory.HOUSING,
        amountCents = 200_000L,
        paidThisMonth = true
      )
    )
    val milestones = listOf(
      CoupleMilestone(
        id = "ms_car",
        type = FinanceMilestoneType.CAR,
        title = "Family Hybrid",
        targetAmountCents = 2_000_000L,
        savedSoFarCents = 500_000L,
        monthlyContributionCents = 100_000L
      )
    )
    val wishlist = listOf(
      FinanceWishlistItem(
        id = "w_sofa",
        title = "Living Room Sofa",
        priceCents = 120_000L,
        savedForGoalCents = 30_000L,
        monthlyInstallmentCents = 15_000L,
        isSavingsGoal = true,
        purchased = false
      )
    )
    val summary = FinanceCalculationEngine.computeCashFlowSummary(
      profile = sampleProfile(),
      locations = sampleLocations(),
      deposits = emptyList(),
      expenses = expenses,
      creditCards = emptyList(),
      milestones = milestones,
      foodBudget = foodBudget,
      purchasedGroceriesThisMonthCents = 90_000L,
      annualGiftBudgetCents = foodBudget.annualGiftBudgetCents.toLong()
    )

    val report = FinanceAnalyticsAndForecastEngine.computeBudgetAndSinkingFunds(
      summary = summary,
      expenses = expenses,
      transactions = emptyList(),
      milestones = milestones,
      wishlistItems = wishlist,
      foodBudget = foodBudget,
      purchasedGroceriesThisMonthCents = 90_000L,
      annualGiftBudgetCents = foodBudget.annualGiftBudgetCents.toLong()
    )

    val foodRow = report.categories.firstOrNull { it.category == ExpenseCategory.FOOD }
    val giftRow = report.categories.firstOrNull { it.category == ExpenseCategory.GIFTS }
    assertNotNull(foodRow)
    assertNotNull(giftRow)
    assertEquals(80_000L, foodRow!!.plannedMonthlyCents)
    assertEquals(90_000L, foodRow.actualSpentThisMonthCents)
    assertTrue(foodRow.isOverBudget)
    assertEquals(10_000L, giftRow!!.plannedMonthlyCents)
    assertTrue(report.sinkingFunds.any { it.title == "Family Hybrid" })
    assertTrue(report.sinkingFunds.any { it.title == "Living Room Sofa" })
    assertTrue(report.totalMonthlySinkingCommitmentCents >= 115_000L)
  }

  @Test
  fun householdFinanceAlerts_surfacesCriticalBackingCardUtilizationAndDueSoonBills() {
    val todayDay = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    val dueSoonDay = if (todayDay <= 25) todayDay + 2 else todayDay

    val locations = listOf(
      MoneyLocation(
        id = "loc_small",
        name = "Checking",
        type = MoneyLocationType.BANK_CHECKING,
        balanceCents = 10_000L,
        countsTowardHomeBankBacking = true
      )
    )
    val hbAccounts = listOf(
      HomeBankAccount(id = "hb_1", ownerName = "Maya", accountType = HomeBankAccountType.SPEND_JAR, balanceCents = 50_000L)
    )
    val backingAudit = FinanceCalculationEngine.auditHomeBankBacking(locations, hbAccounts, FinanceGovernanceRules())
    val cards = listOf(
      CreditCardAccount(
        id = "cc_high",
        nickname = "Travel Card",
        statementBalanceCents = 750_000L,
        creditLimitCents = 1_000_000L,
        aprPercent = 24.99,
        minimumPaymentCents = 10_000L,
        plannedMonthlyPaymentCents = 10_000L,
        dueDayOfMonth = dueSoonDay
      )
    )
    val expenses = listOf(
      RecurringExpense(
        id = "exp_due",
        name = "Electric Bill",
        amountCents = 18_000L,
        dueDayOfMonth = dueSoonDay,
        paidThisMonth = false
      )
    )
    val foodBudget = FoodBudget(weeklyBudgetCents = 15_000, monthlyBudgetCents = 60_000, annualGiftBudgetCents = 0)
    val summary = FinanceCalculationEngine.computeCashFlowSummary(
      profile = sampleProfile().copy(cashReserveCents = 10_000L, savingsReserveCents = 0L),
      locations = locations,
      deposits = emptyList(),
      expenses = expenses,
      creditCards = cards,
      milestones = emptyList(),
      foodBudget = foodBudget,
      purchasedGroceriesThisMonthCents = 72_000L,
      annualGiftBudgetCents = 0L
    )

    val alerts = FinanceAnalyticsAndForecastEngine.evaluateHouseholdFinanceAlerts(
      summary = summary,
      expenses = expenses,
      creditCards = cards,
      backingAudit = backingAudit,
      pendingTransferCount = 2,
      currencyCode = "USD"
    )

    assertTrue(alerts.any { it.id == "alert_homebank_unbacked" && it.severity == FinanceAlertSeverity.CRITICAL })
    assertTrue(alerts.any { it.id == "alert_cc_util_cc_high" && it.severity == FinanceAlertSeverity.CRITICAL })
    assertTrue(alerts.any { it.id == "alert_bills_due_soon" })
    assertTrue(alerts.any { it.id == "alert_food_budget" })
    assertTrue(alerts.any { it.id == "alert_homebank_approvals" })
  }

  @Test
  fun dataFilterAndPocketMoneyAnalytics_filterSortPortfolioAndTitheRatios() {
    val txs = listOf(
      AccountTransaction(
        id = "tx1",
        accountId = "loc_chk",
        direction = AccountTxDirection.WITHDRAWAL,
        category = AccountTxCategory.GROCERY,
        amountCents = 12_500L,
        note = "Trader Joe's weekly run",
        timestampMillis = 1_000L
      ),
      AccountTransaction(
        id = "tx2",
        accountId = "loc_chk",
        direction = AccountTxDirection.DEPOSIT,
        category = AccountTxCategory.PAYCHECK,
        amountCents = 300_000L,
        note = "Biweekly payroll",
        timestampMillis = 2_000L
      ),
      AccountTransaction(
        id = "tx3",
        accountId = "loc_hysa",
        direction = AccountTxDirection.WITHDRAWAL,
        category = AccountTxCategory.GROCERY,
        amountCents = 4_200L,
        note = "Organic fruit market",
        timestampMillis = 3_000L
      )
    )

    val filtered = FinanceDataFilterEngine.filterAndSortTransactions(
      transactions = txs,
      filter = FinanceTransactionFilter(
        searchQuery = "grocery",
        direction = AccountTxDirection.WITHDRAWAL,
        sortOrder = FinanceTransactionSort.HIGHEST_AMOUNT
      )
    )
    assertEquals(listOf("tx1", "tx3"), filtered.map { it.id })

    val portfolio = FinanceDataFilterEngine.summarizeMoneyLocations(sampleLocations())
    assertEquals(5_500_000L, portfolio.totalTrackedCents)
    assertEquals(3_000_000L, portfolio.liquidCashCents)
    assertEquals(2_500_000L, portfolio.investmentCents)
    assertEquals(3_000_000L, portfolio.homeBankBackedCents)
    assertTrue(portfolio.weightedAnnualYieldPercent > 4.0)

    val jars = listOf(
      HomeBankAccount(id = "j1", ownerName = "Leo", accountType = HomeBankAccountType.SPEND_JAR, balanceCents = 5_000L),
      HomeBankAccount(id = "j2", ownerName = "Leo", accountType = HomeBankAccountType.SAVE_JAR, balanceCents = 3_000L, interestApyPercent = 10.0),
      HomeBankAccount(id = "j3", ownerName = "Leo", accountType = HomeBankAccountType.GIVE_JAR, balanceCents = 2_000L)
    )
    val pocket = FinanceAnalyticsAndForecastEngine.computePocketMoneyAnalytics(jars)
    assertEquals(10_000L, pocket.totalJarsCents)
    assertEquals(50, pocket.spendPercent)
    assertEquals(30, pocket.savePercent)
    assertEquals(20, pocket.giveTithePercent)
    assertEquals(300L, pocket.projectedAnnualInterestCents)
    assertEquals(1, pocket.memberSummaries.size)
  }

  @Test
  fun calendarNotificationsAndWeeklyBriefingEmail_includeLiveFinancePulse() {
    val todayDay = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    val expenses = listOf(
      RecurringExpense(
        id = "exp_water",
        name = "City Water Utility",
        amountCents = 9_500L,
        dueDayOfMonth = todayDay,
        paidThisMonth = false
      )
    )
    val cards = listOf(
      CreditCardAccount(
        id = "cc_sapphire",
        nickname = "Family Card",
        statementBalanceCents = 85_000L,
        minimumPaymentCents = 4_000L,
        plannedMonthlyPaymentCents = 25_000L,
        dueDayOfMonth = todayDay
      )
    )
    val queue = NotificationEngine.buildUnifiedUpcomingQueue(
      plannedMeals = emptyList(),
      recipesMap = emptyMap(),
      inventory = emptyList(),
      groceryItems = emptyList(),
      chores = emptyList(),
      wardrobeItems = emptyList(),
      bodyCareRoutines = emptyList(),
      bodyCareProducts = emptyList(),
      reminderSettings = ReminderSettings(budgetAlertsEnabled = true),
      devicePrefs = DeviceNotificationPreferences(budgetAlertsEnabled = true),
      financeExpenses = expenses,
      financeCreditCards = cards
    )

    assertTrue(queue.any { it.deepLinkUri == "familyos://finance_bills" && it.title.contains("City Water Utility") })
    assertTrue(queue.any { it.deepLinkUri == "familyos://finance_bills" && it.title.contains("Family Card") })

    val summary = FinanceCalculationEngine.computeCashFlowSummary(
      profile = sampleProfile(),
      locations = sampleLocations(),
      deposits = emptyList(),
      expenses = expenses,
      creditCards = cards,
      milestones = emptyList(),
      foodBudget = FoodBudget(),
      purchasedGroceriesThisMonthCents = 0L,
      annualGiftBudgetCents = 0L
    )
    val draft = HouseholdEmailComposerEngine.buildDraft(
      template = EmailTemplateType.WEEKLY_FAMILY_BRIEFING,
      snapshot = HouseholdEmailComposerEngine.HouseholdEmailSnapshot(
        householdName = "Sanctuary Home",
        financeSummary = summary,
        financeUnpaidBillsCount = 1,
        homeBankBackingHealthy = true
      )
    )
    assertTrue(draft.body.contains("FINANCE & HOME BANK PULSE"))
    assertTrue(draft.body.contains("Emergency Runway"))
    assertTrue(draft.body.contains("Home Bank Treasury: Fully Backed"))
  }

  @Test
  fun financeWidgets_buildRemoteViewsAndToggleBalanceMasking() {
    FinanceWidgetPreferencesStore.setHideBalances(context, false)
    assertFalse(FinanceWidgetPreferencesStore.isHideBalances(context))
    assertTrue(FinanceWidgetPreferencesStore.toggleHideBalances(context))
    assertTrue(FinanceWidgetPreferencesStore.isHideBalances(context))
    FinanceWidgetPreferencesStore.setHideBalances(context, false)

    val summary = FinanceCalculationEngine.computeCashFlowSummary(
      profile = sampleProfile(),
      locations = sampleLocations(),
      deposits = emptyList(),
      expenses = emptyList(),
      creditCards = emptyList(),
      milestones = emptyList(),
      foodBudget = FoodBudget(),
      purchasedGroceriesThisMonthCents = 0L,
      annualGiftBudgetCents = 0L
    )
    val audit = FinanceCalculationEngine.auditHomeBankBacking(sampleLocations(), emptyList(), FinanceGovernanceRules())
    val snapshot = FinanceWidgetSnapshot(
      householdTitle = "Sanctuary Finance",
      currencyCode = "USD",
      hideBalances = false,
      summary = summary,
      upcomingBills = listOf(FinanceWidgetBillRow("Mortgage", "Due Day 1 • Auto-Pay", 220_000L, 1)),
      totalUpcomingDueCents = 220_000L,
      homeBankAudit = audit,
      spendJarTotalCents = 5_000L,
      saveJarTotalCents = 12_000L,
      giveJarTotalCents = 3_000L,
      activeJarsCount = 3,
      pendingApprovalsCount = 1,
      topGoals = listOf(FinanceWidgetGoalRow("Emergency Fund", 1_500_000L, 2_000_000L, 75)),
      overallGoalFundedPercent = 75
    )

    assertNotNull(FinancialOverviewWidgetProvider.buildRemoteViews(context, snapshot))
    assertNotNull(UpcomingBillsWidgetProvider.buildRemoteViews(context, snapshot))
    assertNotNull(HomeBankJarsWidgetProvider.buildRemoteViews(context, snapshot))
    assertNotNull(GoalsWishlistWidgetProvider.buildRemoteViews(context, snapshot))
    assertNotNull(FinancialOverviewWidgetProvider.buildRemoteViews(context, snapshot.copy(hideBalances = true)))
  }

  @Test
  fun financeBudgetForecastAndQuickAddComposables_renderCleanly() {
    val summary = FinanceCalculationEngine.computeCashFlowSummary(
      profile = sampleProfile(),
      locations = sampleLocations(),
      deposits = emptyList(),
      expenses = emptyList(),
      creditCards = emptyList(),
      milestones = emptyList(),
      foodBudget = FoodBudget(),
      purchasedGroceriesThisMonthCents = 0L,
      annualGiftBudgetCents = 0L
    )
    val forecast = FinanceAnalyticsAndForecastEngine.compute12MonthForecast(
      summary = summary,
      locations = sampleLocations(),
      creditCards = emptyList(),
      milestones = emptyList()
    )
    val budgetReport = FinanceAnalyticsAndForecastEngine.computeBudgetAndSinkingFunds(
      summary = summary,
      expenses = emptyList(),
      transactions = emptyList(),
      milestones = emptyList(),
      wishlistItems = emptyList(),
      foodBudget = FoodBudget(),
      purchasedGroceriesThisMonthCents = 0L,
      annualGiftBudgetCents = 0L
    )
    val milestones = listOf(
      CoupleMilestone(
        id = "ms1",
        title = "Home Upgrade",
        targetAmountCents = 1_000_000L,
        savedSoFarCents = 400_000L,
        monthlyContributionCents = 50_000L
      )
    )

    composeTestRule.setContent {
      MyApplicationTheme {
        androidx.compose.foundation.layout.Column {
          FinanceAlertsBannerCard(
            alerts = listOf(
              com.example.familyos.finance.domain.HouseholdFinanceAlert(
                id = "a1",
                severity = FinanceAlertSeverity.WARNING,
                title = "Sample Warning",
                detail = "Review upcoming bill.",
                actionTabKey = "BILLS_CARDS"
              )
            ),
            onAlertAction = {}
          )
          SavingsGoalProgressChart(
            milestones = milestones,
            buyItems = emptyList(),
            currencyCode = "USD"
          )
          FinanceBudgetAndForecastTabContent(
            currencyCode = "USD",
            forecast = forecast,
            budgetReport = budgetReport,
            hideBalances = false,
            onOpenFoodBudget = {},
            onAddBill = {},
            onAddMilestone = {}
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("finance_alerts_banner").assertExists()
    composeTestRule.onNodeWithTag("finance_savings_goal_progress_chart").assertExists()
    composeTestRule.onNodeWithTag("finance_budget_forecast_tab").assertExists()
  }

  @Test
  fun financeQuickAddDialog_displaysAllQuickActions() {
    composeTestRule.setContent {
      MyApplicationTheme {
        FinanceQuickAddDialog(
          onDismiss = {},
          onLogTransaction = {},
          onAddBill = {},
          onAddCreditCard = {},
          onAddMilestone = {},
          onAddBuyGoal = {},
          onOpenReceiptScanner = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("finance_quick_add_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("finance_quick_add_sheet").assertIsDisplayed()
  }
}
