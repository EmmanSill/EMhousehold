package com.example

import android.app.NotificationManager
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.domain.FamilyNotificationHelper
import com.example.familyos.domain.FinanceAiAdvisorEngine
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.domain.NotificationEngine
import com.example.familyos.domain.QuietHoursEvaluator
import com.example.familyos.domain.ScopeFilter
import com.example.familyos.finance.domain.FinanceAnalyticsAndForecastEngine
import com.example.familyos.finance.domain.FinanceForesightEngine
import com.example.familyos.finance.domain.ForesightHorizon
import com.example.familyos.finance.domain.ForesightScenarioInput
import com.example.familyos.finance.domain.ForesightScenarioPreset
import com.example.familyos.finance.domain.ForesightWarningType
import com.example.familyos.finance.ui.FinanceDashboardChartsSection
import com.example.familyos.model.*
import com.example.familyos.ui.components.FinanceForesightThresholdsCard
import com.example.ui.theme.MyApplicationTheme
import java.util.Calendar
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FinanceForesightAndNotificationsTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
  }

  private fun baseProfile() = FinancialProfile(
    id = "p_main",
    displayName = "Household Budget",
    monthlyIncomeCents = 550_000L,
    incomeIncludesPartner = true,
    partnerMonthlyIncomeCents = 250_000L,
    cashReserveCents = 400_000L,
    savingsReserveCents = 600_000L,
    emergencyTargetMonths = 6,
    currencyCode = "USD"
  )

  private fun baseLocations() = listOf(
    MoneyLocation(
      id = "loc_checking",
      name = "Joint Checking",
      type = MoneyLocationType.BANK_CHECKING,
      balanceCents = 180_000L,
      annualYieldPercent = 0.5,
      countsTowardHomeBankBacking = true
    ),
    MoneyLocation(
      id = "loc_hysa",
      name = "Emergency HYSA",
      type = MoneyLocationType.BANK_SAVINGS,
      balanceCents = 420_000L,
      annualYieldPercent = 4.2,
      countsTowardHomeBankBacking = false
    ),
    MoneyLocation(
      id = "loc_invest",
      name = "Index Brokerage",
      type = MoneyLocationType.INVESTMENT,
      balanceCents = 1_500_000L,
      annualYieldPercent = 7.0,
      countsTowardHomeBankBacking = false
    )
  )

  private fun baseDeposits() = listOf(
    RecurringDeposit(
      id = "dep_1",
      title = "Primary Salary",
      amountCents = 400_000L,
      frequency = DepositFrequency.BIWEEKLY,
      nextPayDayOfMonth = 15,
      isEnabled = true
    )
  )

  private fun baseExpenses() = listOf(
    RecurringExpense(
      id = "bill_rent",
      name = "Mortgage",
      amountCents = 240_000L,
      dueDayOfMonth = 1,
      category = ExpenseCategory.HOUSING,
      paidThisMonth = false
    ),
    RecurringExpense(
      id = "bill_util",
      name = "Utilities & Internet",
      amountCents = 35_000L,
      dueDayOfMonth = 3,
      category = ExpenseCategory.UTILITIES,
      paidThisMonth = false
    ),
    RecurringExpense(
      id = "bill_ins",
      name = "Auto Insurance",
      amountCents = 42_000L,
      dueDayOfMonth = 4,
      category = ExpenseCategory.INSURANCE,
      paidThisMonth = false
    )
  )

  private fun baseCards() = listOf(
    CreditCardAccount(
      id = "card_main",
      nickname = "Family Sapphire",
      creditLimitCents = 500_000L,
      statementBalanceCents = 240_000L, // 48% utilization
      aprPercent = 21.9,
      minimumPaymentCents = 7_500L,
      plannedMonthlyPaymentCents = 35_000L,
      dueDayOfMonth = 18
    )
  )

  private fun baseHomeBankAccounts() = listOf(
    HomeBankAccount(id = "hb_spend", ownerName = "Maya", title = "Maya Spend", accountType = HomeBankAccountType.SPEND_JAR, balanceCents = 12_000L),
    HomeBankAccount(id = "hb_save", ownerName = "Maya", title = "Maya Save", accountType = HomeBankAccountType.SAVE_JAR, balanceCents = 25_000L, interestApyPercent = 5.0),
    HomeBankAccount(id = "hb_give", ownerName = "Maya", title = "Maya Give", accountType = HomeBankAccountType.GIVE_JAR, balanceCents = 8_000L)
  )

  private fun buildSummary(locations: List<MoneyLocation> = baseLocations()) =
    FinanceCalculationEngine.computeCashFlowSummary(
      profile = baseProfile(),
      locations = locations,
      deposits = baseDeposits(),
      expenses = baseExpenses(),
      creditCards = baseCards(),
      milestones = emptyList(),
      foodBudget = FoodBudget(monthlyBudgetCents = 75_000),
      purchasedGroceriesThisMonthCents = 25_000L,
      annualGiftBudgetCents = 120_000L
    )

  private fun buildChartsState(locations: List<MoneyLocation> = baseLocations()): com.example.familyos.finance.domain.FinanceDashboardChartsState {
    val summary = buildSummary(locations)
    val forecast = FinanceAnalyticsAndForecastEngine.compute12MonthForecast(
      summary = summary,
      locations = locations,
      creditCards = baseCards(),
      milestones = emptyList()
    )
    val budget = FinanceAnalyticsAndForecastEngine.computeBudgetAndSinkingFunds(
      summary = summary,
      expenses = baseExpenses(),
      transactions = emptyList(),
      milestones = emptyList(),
      wishlistItems = emptyList(),
      foodBudget = FoodBudget(monthlyBudgetCents = 75_000),
      purchasedGroceriesThisMonthCents = 25_000L,
      annualGiftBudgetCents = 120_000L
    )
    val pocket = FinanceAnalyticsAndForecastEngine.computePocketMoneyAnalytics(baseHomeBankAccounts())
    val backing = FinanceCalculationEngine.auditHomeBankBacking(
      locations = locations,
      accounts = baseHomeBankAccounts(),
      governanceRules = FinanceGovernanceRules()
    )
    return FinanceForesightEngine.computeDashboardChartsState(
      summary = summary,
      forecast12Month = forecast,
      budgetReport = budget,
      creditCards = baseCards(),
      pocketMoney = pocket,
      backingAudit = backing,
      activeProfile = baseProfile()
    )
  }

  @Test
  fun notificationChannelsIncludeFinanceForesightAndHomeBankChannels() {
    FamilyNotificationHelper.ensureNotificationChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    val channelIds = nm.notificationChannels.map { it.id }.toSet()
    assertTrue(FamilyNotificationHelper.CHANNEL_FINANCE_BILLS in channelIds)
    assertTrue(FamilyNotificationHelper.CHANNEL_FINANCE_FORESIGHT_URGENT in channelIds)
    assertTrue(FamilyNotificationHelper.CHANNEL_HOME_BANK_APPROVALS in channelIds)
    assertTrue("Expected at least 15 registered channels", channelIds.size >= 15)

    val groupIds = nm.notificationChannelGroups.map { it.id }.toSet()
    assertTrue(FamilyNotificationHelper.GROUP_FINANCE in groupIds)
  }

  @Test
  fun quietHoursFinanceUrgentBypassAndSpaceFiltersWork() {
    val prefsBypassOn = DeviceNotificationPreferences(
      quietHoursEnabled = true,
      quietHoursStart = "22:00",
      quietHoursEnd = "07:00",
      allowUrgentDuringQuietHours = false,
      allowFinanceUrgentDuringQuietHours = true,
      financeBillsAlertsEnabled = true,
      financeForesightAlertsEnabled = true,
      homeBankAlertsEnabled = false
    )
    val lateNight = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 23)
      set(Calendar.MINUTE, 15)
    }.timeInMillis

    val foresightUrgent = QuietHoursEvaluator.evaluateDeliveryForSpace(
      nowMillis = lateNight,
      prefs = prefsBypassOn,
      spaceKey = NotificationSpaceKey.FINANCE_FORESIGHT,
      isUrgent = true
    )
    assertTrue(foresightUrgent is com.example.familyos.domain.DeliveryDecision.DeliverNow)

    val prefsBypassOff = prefsBypassOn.copy(allowFinanceUrgentDuringQuietHours = false)
    val deferred = QuietHoursEvaluator.evaluateDeliveryForSpace(
      nowMillis = lateNight,
      prefs = prefsBypassOff,
      spaceKey = NotificationSpaceKey.FINANCE_FORESIGHT,
      isUrgent = true
    )
    assertTrue(deferred is com.example.familyos.domain.DeliveryDecision.DeferUntil)

    assertTrue(ScopeFilter.isSpaceEnabledOnDevice(NotificationSpaceKey.FINANCE, prefsBypassOn))
    assertTrue(ScopeFilter.isSpaceEnabledOnDevice(NotificationSpaceKey.FINANCE_FORESIGHT, prefsBypassOn))
    assertFalse(ScopeFilter.isSpaceEnabledOnDevice(NotificationSpaceKey.HOME_BANK, prefsBypassOn))

    val briefing = NotificationEngine.buildDailyBriefingSummaryText(
      todayDateStr = "2026-12-07",
      plannedMeals = emptyList(),
      recipesMap = emptyMap(),
      calendarEvents = emptyList(),
      chores = emptyList(),
      maintenanceTasks = emptyList(),
      upcomingRelationshipsCount = 0,
      financeDueSoonBillsCount = 2,
      pendingHomeBankTransfersCount = 1,
      foresightCriticalWarningsCount = 2
    )
    assertTrue("Expected bill pulse in briefing: $briefing", briefing.contains("2 bill(s)"))
    assertTrue("Expected Home Bank pulse in briefing: $briefing", briefing.contains("1 Home Bank approval(s)"))
    assertTrue("Expected Foresight pulse in briefing: $briefing", briefing.contains("2 foresight alert(s)"))
  }

  @Test
  fun foresightRadarDetectsCashCrunchUtilizationRunwayAndBackingWarnings() {
    val lowCashLocations = listOf(
      MoneyLocation(
        id = "loc_low",
        name = "Checking",
        type = MoneyLocationType.BANK_CHECKING,
        balanceCents = 40_000L, // $400 liquid -> below $1,000 floor & low runway
        countsTowardHomeBankBacking = true
      )
    )
    val heavyJars = listOf(
      HomeBankAccount(id = "j1", ownerName = "Kid", title = "Kid Spend", accountType = HomeBankAccountType.SPEND_JAR, balanceCents = 80_000L)
    )
    val summary = buildSummary(lowCashLocations)
    val backingAudit = FinanceCalculationEngine.auditHomeBankBacking(
      locations = lowCashLocations,
      accounts = heavyJars,
      governanceRules = FinanceGovernanceRules()
    )
    val prefs = DeviceNotificationPreferences(
      lowCashFloorThresholdCents = 100_000L,
      creditUtilizationAlertPercent = 30,
      emergencyRunwayAlertMonths = 3.0f,
      billSpikeMultiplier = 1.4f
    )

    val (days, warnings) = FinanceForesightEngine.compute90DayCashRadar(
      summary = summary,
      deposits = baseDeposits(),
      expenses = baseExpenses(),
      creditCards = baseCards(),
      backingAudit = backingAudit,
      prefs = prefs
    )

    assertEquals(90, days.size)
    val warningTypes = warnings.map { it.type }.toSet()
    assertTrue("Expected CASH_CRUNCH warning", ForesightWarningType.CASH_CRUNCH in warningTypes)
    assertTrue("Expected CARD_UTILIZATION warning", ForesightWarningType.CARD_UTILIZATION in warningTypes)
    assertTrue("Expected RUNWAY_DROP warning", ForesightWarningType.RUNWAY_DROP in warningTypes)
    assertTrue("Expected HOME_BANK_BACKING warning", ForesightWarningType.HOME_BANK_BACKING in warningTypes)
  }

  @Test
  fun foresightMultiYearProjectionRespondsToHorizonsAndWhatIfSliders() {
    val summary = buildSummary()
    val backingAudit = FinanceCalculationEngine.auditHomeBankBacking(
      locations = baseLocations(),
      accounts = baseHomeBankAccounts(),
      governanceRules = FinanceGovernanceRules()
    )
    val prefs = DeviceNotificationPreferences()

    val report12m = FinanceForesightEngine.computeForesightReport(
      summary = summary,
      locations = baseLocations(),
      deposits = baseDeposits(),
      expenses = baseExpenses(),
      creditCards = baseCards(),
      milestones = emptyList(),
      backingAudit = backingAudit,
      scenario = ForesightScenarioInput(horizon = ForesightHorizon.ONE_YEAR),
      prefs = prefs
    )
    assertEquals(12, report12m.points.size)

    val aggressiveScenario = ForesightScenarioInput(
      horizon = ForesightHorizon.FIVE_YEARS,
      incomeChangePercent = 15,
      monthlyExpenseCutCents = 40_000L,
      extraMonthlyDebtPaymentCents = 30_000L
    )
    val report5y = FinanceForesightEngine.computeForesightReport(
      summary = summary,
      locations = baseLocations(),
      deposits = baseDeposits(),
      expenses = baseExpenses(),
      creditCards = baseCards(),
      milestones = emptyList(),
      backingAudit = backingAudit,
      scenario = aggressiveScenario,
      prefs = prefs
    )
    assertEquals(60, report5y.points.size)
    assertTrue(
      "What-If boosts should raise ending net worth above baseline",
      report5y.scenarioEndingNetWorthCents > report5y.baselineEndingNetWorthCents
    )
    assertTrue(report5y.scenarioNetWorthDeltaCents > 0L)
    if (report5y.baselineDebtFreeMonth != null && report5y.scenarioDebtFreeMonth != null) {
      assertTrue(report5y.scenarioDebtFreeMonth!! <= report5y.baselineDebtFreeMonth!!)
    }

    val shockScenario = FinanceForesightEngine.scenarioForPreset(
      ForesightScenarioPreset.EMERGENCY_SHOCK,
      ForesightHorizon.ONE_YEAR
    )
    val shockReport = FinanceForesightEngine.computeForesightReport(
      summary = summary,
      locations = baseLocations(),
      deposits = baseDeposits(),
      expenses = baseExpenses(),
      creditCards = baseCards(),
      milestones = emptyList(),
      backingAudit = backingAudit,
      scenario = shockScenario,
      prefs = prefs
    )
    assertTrue(shockReport.scenarioEndingNetWorthCents < shockReport.baselineEndingNetWorthCents)
  }

  @Test
  fun dashboardChartsStateAggregatesAllFiveVisualSeries() {
    val charts = buildChartsState()
    assertEquals(12, charts.trendMonths.size)
    assertTrue(charts.spendingSlices.isNotEmpty())
    val shareSum = charts.spendingSlices.sumOf { it.sharePercent }
    assertTrue("Donut slices should roughly sum to 100% (got $shareSum)", shareSum in 95..105)
    assertEquals(buildSummary().monthlyExpectedIncomeCents, charts.incomeVsOutflow.incomeCents)
    assertTrue(charts.gauges.utilizationPercent > 40.0)
    assertEquals(45_000L, charts.pocketMoney.totalJarsCents)
  }

  @Test
  fun parseForesightPlanJsonHandlesMarkdownFencedOutput() {
    val raw = """
      ```json
      {
        "readinessScore": 78,
        "headline": "Build a 2-week bill buffer before paying extra principal",
        "scenarioVerdict": "Adding $300/mo to debt eliminates card interest 8 months sooner.",
        "crunchDefense": ["Shift Auto Insurance due date after payday", "Keep $1,000 floor in Checking"],
        "prioritizedMoves": [
          {
            "title": "Avalanche Sapphire Card",
            "detail": "Direct $300/mo extra to your 21.9% APR balance.",
            "estimatedImpactLabel": "Saves ~$420 interest",
            "priority": "HIGH"
          }
        ],
        "longTermInsight": "Staying consistent adds over $42,000 to household net worth over 5 years."
      }
      ```
    """.trimIndent()
    val parsed = FinanceAiAdvisorEngine.parseForesightPlanJson(raw)
    assertNotNull(parsed)
    assertEquals(78, parsed?.readinessScore)
    assertEquals(2, parsed?.crunchDefense?.size)
    assertEquals(1, parsed?.prioritizedMoves?.size)
    assertEquals("HIGH", parsed?.prioritizedMoves?.first()?.priority)
  }

  @Test
  fun dashboardChartsAndThresholdCardRenderAndRespond() {
    val prefs = DeviceNotificationPreferences()
    val charts = buildChartsState()

    var updatedFloorCents = prefs.lowCashFloorThresholdCents
    composeTestRule.setContent {
      MyApplicationTheme {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          FinanceDashboardChartsSection(
            chartsState = charts,
            activeScope = FinanceScope.FAMILY_SHARED,
            currencyCode = "USD",
            hideBalances = false,
            onNavigateTabKey = {},
            onOpenForesight = {}
          )
          FinanceForesightThresholdsCard(
            devicePrefs = prefs,
            currencySymbol = "$",
            onUpdatePrefs = { updatedFloorCents = it.lowCashFloorThresholdCents }
          )
        }
      }
    }

    composeTestRule.onNodeWithTag("finance_chart_trend_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("finance_chart_donut_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("finance_chart_bar_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("finance_chart_gauges_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("finance_chart_homebank_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("notif_cash_floor_100000").performScrollTo().performClick()
    assertEquals(100_000L, updatedFloorCents)
  }
}
