package com.example.familyos.finance.domain

import com.example.familyos.domain.CashFlowSummary
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.domain.HomeBankBackingAudit
import com.example.familyos.model.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class ForesightHorizon(val label: String, val months: Int) {
  ONE_YEAR("12M", 12),
  THREE_YEARS("3Y", 36),
  FIVE_YEARS("5Y", 60)
}

enum class ForesightWarningType(val label: String) {
  CASH_CRUNCH("Cash Crunch"),
  BILL_SPIKE("Bill Spike"),
  CARD_UTILIZATION("High Utilization"),
  RUNWAY_DROP("Low Runway"),
  HOME_BANK_BACKING("Treasury Backing")
}

data class ForesightScenarioInput(
  val horizon: ForesightHorizon = ForesightHorizon.THREE_YEARS,
  val incomeChangePercent: Int = 0,
  val monthlyExpenseCutCents: Long = 0L,
  val extraMonthlyDebtPaymentCents: Long = 0L,
  val oneTimeShockCents: Long = 0L,
  val shockMonthOffset: Int = 2,
  val investmentApyOverridePercent: Double? = null,
  val emergencyTargetMonths: Float = 6.0f
) {
  val isModified: Boolean
    get() = incomeChangePercent != 0 ||
      monthlyExpenseCutCents != 0L ||
      extraMonthlyDebtPaymentCents != 0L ||
      oneTimeShockCents != 0L ||
      investmentApyOverridePercent != null
}

enum class ForesightScenarioPreset(val label: String, val description: String) {
  BASELINE("Baseline", "Current household pace"),
  TIGHTEN_BELT("Tighten Belt", "-$350/mo spending"),
  DEBT_BLITZ("Debt Blitz", "+$300/mo card paydown"),
  INCOME_BOOST("Income +15%", "+15% monthly earnings"),
  EMERGENCY_SHOCK("Car Repair", "$2,500 surprise bill")
}

data class ForesightDayPoint(
  val dayOffset: Int,
  val dateIso: String,
  val dateLabel: String,
  val epochMillis: Long,
  val projectedCashCents: Long,
  val dayInflowCents: Long,
  val dayOutflowCents: Long,
  val eventNote: String = ""
)

data class ForesightWarningItem(
  val id: String,
  val type: ForesightWarningType,
  val severity: FinanceAlertSeverity,
  val title: String,
  val detail: String,
  val dateLabel: String,
  val projectedDateEpochMillis: Long,
  val impactCents: Long,
  val deepLinkUri: String
)

data class ForesightProjectionPoint(
  val monthIndex: Int,
  val label: String,
  val baselineNetWorthCents: Long,
  val scenarioNetWorthCents: Long,
  val baselineLiquidCashCents: Long,
  val scenarioLiquidCashCents: Long,
  val scenarioInvestmentsCents: Long,
  val scenarioDebtCents: Long,
  val scenarioMonthlySurplusCents: Long
)

data class ForesightProjectionReport(
  val horizon: ForesightHorizon,
  val scenario: ForesightScenarioInput,
  val points: List<ForesightProjectionPoint>,
  val startingNetWorthCents: Long,
  val baselineEndingNetWorthCents: Long,
  val scenarioEndingNetWorthCents: Long,
  val scenarioNetWorthDeltaCents: Long,
  val baselineLowestLiquidCents: Long,
  val scenarioLowestLiquidCents: Long,
  val baselineDebtFreeMonth: Int?,
  val scenarioDebtFreeMonth: Int?,
  val baselineEmergencyTargetMonth: Int?,
  val scenarioEmergencyTargetMonth: Int?,
  val totalInterestSavedCents: Long,
  val totalInvestmentGrowthCents: Long,
  val dayPoints90d: List<ForesightDayPoint>,
  val warnings: List<ForesightWarningItem>,
  val readinessScore: Int
)

data class SpendingSlice(
  val id: String,
  val label: String,
  val amountCents: Long,
  val sharePercent: Int,
  val colorIndex: Int,
  val targetTabKey: String
)

data class IncomeVsOutflowBarData(
  val incomeCents: Long,
  val billsCents: Long,
  val livingBudgetsCents: Long,
  val debtServiceCents: Long,
  val netSavingsCents: Long
)

data class DebtRunwayGaugeData(
  val emergencyRunwayMonths: Double,
  val emergencyTargetMonths: Double,
  val emergencyFundedPercent: Int,
  val totalCreditDebtCents: Long,
  val totalCreditLimitCents: Long,
  val utilizationPercent: Double,
  val estimatedDebtFreeMonths: Int?
)

data class FinanceDashboardChartsState(
  val trendMonths: List<ForecastMonthPoint>,
  val spendingSlices: List<SpendingSlice>,
  val incomeVsOutflow: IncomeVsOutflowBarData,
  val gauges: DebtRunwayGaugeData,
  val pocketMoney: PocketMoneyAnalyticsReport,
  val backingAudit: HomeBankBackingAudit
)

data class ForesightAiMove(
  val title: String,
  val detail: String,
  val estimatedImpactLabel: String,
  val priority: String
)

data class FinanceForesightAiPlan(
  val readinessScore: Int,
  val headline: String,
  val scenarioVerdict: String,
  val crunchDefense: List<String>,
  val prioritizedMoves: List<ForesightAiMove>,
  val longTermInsight: String
)

/**
 * Pure-JVM Finance Foresight & Interactive Dashboard Chart aggregation engine.
 * Computes 90-day day-by-day cash crunch & bill spike early warnings, What-If scenario
 * simulations, 12M/3Y/5Y multi-year wealth projections, and interactive dashboard chart series.
 */
object FinanceForesightEngine {

  fun scenarioForPreset(preset: ForesightScenarioPreset, currentHorizon: ForesightHorizon): ForesightScenarioInput =
    when (preset) {
      ForesightScenarioPreset.BASELINE -> ForesightScenarioInput(horizon = currentHorizon)
      ForesightScenarioPreset.TIGHTEN_BELT -> ForesightScenarioInput(
        horizon = currentHorizon,
        monthlyExpenseCutCents = 35_000L
      )
      ForesightScenarioPreset.DEBT_BLITZ -> ForesightScenarioInput(
        horizon = currentHorizon,
        extraMonthlyDebtPaymentCents = 30_000L
      )
      ForesightScenarioPreset.INCOME_BOOST -> ForesightScenarioInput(
        horizon = currentHorizon,
        incomeChangePercent = 15
      )
      ForesightScenarioPreset.EMERGENCY_SHOCK -> ForesightScenarioInput(
        horizon = currentHorizon,
        oneTimeShockCents = 250_000L,
        shockMonthOffset = 2
      )
    }

  fun compute90DayCashRadar(
    summary: CashFlowSummary,
    deposits: List<RecurringDeposit>,
    expenses: List<RecurringExpense>,
    creditCards: List<CreditCardAccount>,
    backingAudit: HomeBankBackingAudit,
    prefs: DeviceNotificationPreferences = DeviceNotificationPreferences(),
    currencyCode: String = "USD",
    nowMillis: Long = System.currentTimeMillis()
  ): Pair<List<ForesightDayPoint>, List<ForesightWarningItem>> {
    val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val shortFmt = SimpleDateFormat("MMM d", Locale.US)
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, 9)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }

    val activeDeposits = deposits.filter { it.isEnabled && it.amountCents > 0L }
    val weeklyLivingBurn = ((max(summary.foodBudgetMonthlyCents, summary.monthlyGrocerySpentCents) +
      summary.monthlyGiftBudgetReserveCents) / 4L).coerceAtLeast(0L)

    var runningCash = summary.totalLiquidCashCents
    val dayPoints = mutableListOf<ForesightDayPoint>()

    for (dayOffset in 0 until 90) {
      val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
      val dom = dayCal.get(Calendar.DAY_OF_MONTH)
      val dow = dayCal.get(Calendar.DAY_OF_WEEK)
      val maxDom = dayCal.getActualMaximum(Calendar.DAY_OF_MONTH)

      var inflow = 0L
      var outflow = 0L
      val notes = mutableListOf<String>()

      // Income credits
      if (activeDeposits.isNotEmpty()) {
        activeDeposits.forEach { dep ->
          val payDay = dep.nextPayDayOfMonth.coerceIn(1, maxDom)
          val matches = when (dep.frequency) {
            DepositFrequency.MONTHLY -> dom == payDay
            DepositFrequency.SEMIMONTHLY -> dom == payDay || dom == ((payDay + 14) % maxDom).coerceAtLeast(1)
            DepositFrequency.BIWEEKLY -> (dayOffset % 14) == ((payDay - cal.get(Calendar.DAY_OF_MONTH)).mod(14))
            DepositFrequency.WEEKLY -> (dayOffset % 7) == ((payDay - cal.get(Calendar.DAY_OF_MONTH)).mod(7))
          }
          if (matches) {
            inflow += dep.amountCents
            notes.add("+${dep.title}")
          }
        }
      } else if (summary.monthlyExpectedIncomeCents > 0L && (dom == 1 || dom == 15)) {
        inflow += summary.monthlyExpectedIncomeCents / 2L
        notes.add("+Household Income")
      }

      // Recurring bills
      expenses.filter { it.amountCents > 0L }.forEach { bill ->
        val due = bill.dueDayOfMonth.coerceIn(1, maxDom)
        val skipCurrentMonthPaid = dayOffset < 28 && bill.paidThisMonth &&
          dayCal.get(Calendar.MONTH) == cal.get(Calendar.MONTH)
        if (dom == due && !skipCurrentMonthPaid) {
          outflow += bill.amountCents
          notes.add("-${bill.name}")
        }
      }

      // Credit card statement due dates
      creditCards.filter { it.statementBalanceCents > 0L }.forEach { card ->
        val due = card.dueDayOfMonth.coerceIn(1, maxDom)
        if (dom == due) {
          val payment = max(card.plannedMonthlyPaymentCents, card.minimumPaymentCents)
            .coerceAtMost(card.statementBalanceCents)
          if (payment > 0L) {
            outflow += payment
            notes.add("-${card.nickname}")
          }
        }
      }

      // Weekly groceries & gift burn on Sundays
      if (dow == Calendar.SUNDAY && weeklyLivingBurn > 0L) {
        outflow += weeklyLivingBurn
        notes.add("-Groceries & Living")
      }

      runningCash += inflow - outflow
      dayPoints.add(
        ForesightDayPoint(
          dayOffset = dayOffset,
          dateIso = isoFmt.format(dayCal.time),
          dateLabel = shortFmt.format(dayCal.time),
          epochMillis = dayCal.timeInMillis,
          projectedCashCents = runningCash,
          dayInflowCents = inflow,
          dayOutflowCents = outflow,
          eventNote = notes.take(3).joinToString(" • ")
        )
      )
    }

    val warnings = mutableListOf<ForesightWarningItem>()
    val fmt = { c: Long -> FinanceCalculationEngine.formatCurrencyCents(c, currencyCode) }

    // 1. Cash Crunch detection (below user's custom Low Cash Floor)
    val floorCents = prefs.lowCashFloorThresholdCents.coerceAtLeast(0L)
    val lowestPoint = dayPoints.minByOrNull { it.projectedCashCents }
    val firstCrunchPoint = dayPoints.firstOrNull { it.projectedCashCents < floorCents }
    if (firstCrunchPoint != null && lowestPoint != null) {
      val isNegative = lowestPoint.projectedCashCents < 0L
      val shortfall = (floorCents - lowestPoint.projectedCashCents).coerceAtLeast(0L)
      warnings.add(
        ForesightWarningItem(
          id = "foresight_cash_crunch_${firstCrunchPoint.dateIso}",
          type = ForesightWarningType.CASH_CRUNCH,
          severity = if (isNegative) FinanceAlertSeverity.CRITICAL else FinanceAlertSeverity.WARNING,
          title = if (isNegative) {
            "Cash Overdraft Risk on ${lowestPoint.dateLabel}"
          } else {
            "Cash Dips Below ${fmt(floorCents)} Floor on ${firstCrunchPoint.dateLabel}"
          },
          detail = "Projected liquid cash reaches ${fmt(lowestPoint.projectedCashCents)} (${fmt(shortfall)} below safety floor). ${firstCrunchPoint.eventNote.ifBlank { "Clustered bills ahead." }}",
          dateLabel = "In ${firstCrunchPoint.dayOffset}d (${firstCrunchPoint.dateLabel})",
          projectedDateEpochMillis = firstCrunchPoint.epochMillis,
          impactCents = shortfall,
          deepLinkUri = "familyos://finance_foresight"
        )
      )
    }

    // 2. Bill Spike detection (rolling 7-day outflow exceeds custom multiplier x weekly norm)
    val total90dOutflow = dayPoints.sumOf { it.dayOutflowCents }
    val avgWeeklyOutflow = (total90dOutflow.toDouble() / (90.0 / 7.0)).coerceAtLeast(1.0)
    val spikeThreshold = avgWeeklyOutflow * prefs.billSpikeMultiplier.coerceIn(1.1f, 3.0f).toDouble()
    var peakWeekStartIdx = -1
    var peakWeekOutflow = 0L
    for (start in 0..(dayPoints.size - 7)) {
      val windowSum = (start until start + 7).sumOf { dayPoints[it].dayOutflowCents }
      if (windowSum > peakWeekOutflow) {
        peakWeekOutflow = windowSum
        peakWeekStartIdx = start
      }
    }
    if (peakWeekStartIdx >= 0 && peakWeekOutflow >= 20_000L && peakWeekOutflow.toDouble() >= spikeThreshold) {
      val startPt = dayPoints[peakWeekStartIdx]
      val endPt = dayPoints[peakWeekStartIdx + 6]
      val ratio = peakWeekOutflow.toDouble() / avgWeeklyOutflow
      warnings.add(
        ForesightWarningItem(
          id = "foresight_bill_spike_${startPt.dateIso}",
          type = ForesightWarningType.BILL_SPIKE,
          severity = if (ratio >= 2.0) FinanceAlertSeverity.CRITICAL else FinanceAlertSeverity.WARNING,
          title = "Bill Spike Week: ${fmt(peakWeekOutflow)} (${startPt.dateLabel}–${endPt.dateLabel})",
          detail = "${"%.1f".format(ratio)}× your average weekly outflow (${fmt(avgWeeklyOutflow.roundToLong())}/wk). Pre-stage liquid cash before ${startPt.dateLabel}.",
          dateLabel = "${startPt.dateLabel}–${endPt.dateLabel}",
          projectedDateEpochMillis = startPt.epochMillis,
          impactCents = peakWeekOutflow,
          deepLinkUri = "familyos://finance_bills"
        )
      )
    }

    // 3. Credit Card Utilization against custom threshold
    val utilLimit = prefs.creditUtilizationAlertPercent.coerceIn(10, 95).toDouble()
    creditCards.forEach { card ->
      val proj = FinanceCalculationEngine.projectCreditCardPayoff(card)
      if (card.statementBalanceCents > 0L && (proj.utilizationPercent >= utilLimit || proj.isMinimumTooLow)) {
        warnings.add(
          ForesightWarningItem(
            id = "foresight_card_util_${card.id}",
            type = ForesightWarningType.CARD_UTILIZATION,
            severity = if (proj.utilizationPercent >= 50.0 || proj.isMinimumTooLow) {
              FinanceAlertSeverity.CRITICAL
            } else {
              FinanceAlertSeverity.WARNING
            },
            title = "${card.nickname} at ${"%.0f".format(proj.utilizationPercent)}% Utilization",
            detail = "Threshold is ${prefs.creditUtilizationAlertPercent}%. Balance ${fmt(card.statementBalanceCents)} @ ${card.aprPercent}% APR.",
            dateLabel = "Due Day ${card.dueDayOfMonth}",
            projectedDateEpochMillis = nowMillis + 24 * 60 * 60_000L,
            impactCents = card.statementBalanceCents,
            deepLinkUri = "familyos://finance_bills"
          )
        )
      }
    }

    // 4. Emergency Runway against custom threshold
    val runwayLimit = prefs.emergencyRunwayAlertMonths.coerceIn(0.5f, 12.0f).toDouble()
    if (summary.monthlyRecurringBillsCents > 0L && summary.emergencyRunwayMonths < runwayLimit) {
      val targetCash = (summary.monthlyRecurringBillsCents + summary.foodBudgetMonthlyCents) * runwayLimit
      val gap = (targetCash.roundToLong() - summary.totalLiquidCashCents).coerceAtLeast(0L)
      warnings.add(
        ForesightWarningItem(
          id = "foresight_runway_low",
          type = ForesightWarningType.RUNWAY_DROP,
          severity = if (summary.emergencyRunwayMonths < 1.5) FinanceAlertSeverity.CRITICAL else FinanceAlertSeverity.WARNING,
          title = "Emergency Runway at ${"%.1f".format(summary.emergencyRunwayMonths)} Mo (Goal ${"%.1f".format(runwayLimit)} Mo)",
          detail = "Add ${fmt(gap)} to liquid reserves to clear your custom runway safety threshold.",
          dateLabel = "Immediate",
          projectedDateEpochMillis = nowMillis + 12 * 60 * 60_000L,
          impactCents = gap,
          deepLinkUri = "familyos://finance_foresight"
        )
      )
    }

    // 5. Home Bank Treasury Backing
    if (!backingAudit.isFullyBacked) {
      val deficit = abs(backingAudit.backingDeltaCents)
      warnings.add(
        ForesightWarningItem(
          id = "foresight_homebank_backing",
          type = ForesightWarningType.HOME_BANK_BACKING,
          severity = FinanceAlertSeverity.CRITICAL,
          title = "Home Bank Under-Backed by ${fmt(deficit)}",
          detail = "Kids' virtual jars (${fmt(backingAudit.virtualJarLiabilityCents)}) exceed backed household cash (${fmt(backingAudit.backedRealMoneyCents)}).",
          dateLabel = "Immediate",
          projectedDateEpochMillis = nowMillis + 6 * 60 * 60_000L,
          impactCents = deficit,
          deepLinkUri = "familyos://finance_homebank"
        )
      )
    }

    return dayPoints to warnings.sortedBy { it.severity.ordinal }
  }

  fun computeForesightReport(
    summary: CashFlowSummary,
    locations: List<MoneyLocation>,
    deposits: List<RecurringDeposit>,
    expenses: List<RecurringExpense>,
    creditCards: List<CreditCardAccount>,
    milestones: List<CoupleMilestone>,
    backingAudit: HomeBankBackingAudit,
    scenario: ForesightScenarioInput,
    prefs: DeviceNotificationPreferences = DeviceNotificationPreferences(),
    currencyCode: String = "USD",
    nowMillis: Long = System.currentTimeMillis()
  ): ForesightProjectionReport {
    val totalMonths = scenario.horizon.months
    val monthFmt = SimpleDateFormat(if (totalMonths <= 12) "MMM" else "MMM ''yy", Locale.US)

    val liquidLocs = locations.filter { it.type != MoneyLocationType.INVESTMENT }
    val investLocs = locations.filter { it.type == MoneyLocationType.INVESTMENT }

    val savingsApy = if (liquidLocs.sumOf { it.balanceCents.coerceAtLeast(0L) } > 0L) {
      val total = liquidLocs.sumOf { it.balanceCents.coerceAtLeast(0L) }.toDouble()
      liquidLocs.sumOf { it.balanceCents.coerceAtLeast(0L) * it.annualYieldPercent.coerceAtLeast(0.0) } / total
    } else 1.5

    val baseInvestApy = if (investLocs.sumOf { it.balanceCents.coerceAtLeast(0L) } > 0L) {
      val total = investLocs.sumOf { it.balanceCents.coerceAtLeast(0L) }.toDouble()
      investLocs.sumOf { it.balanceCents.coerceAtLeast(0L) * it.annualYieldPercent.coerceAtLeast(0.0) } / total
    } else 6.5
    val scenarioInvestApy = (scenario.investmentApyOverridePercent ?: baseInvestApy).coerceIn(0.0, 18.0)

    val investMilestoneContribution = milestones
      .filter { it.type == FinanceMilestoneType.INVESTMENT }
      .sumOf { it.monthlyContributionCents.coerceAtLeast(0L) }
      .toDouble()

    val baseNonCardOutflow = (
      summary.monthlyRecurringBillsCents +
        max(summary.foodBudgetMonthlyCents, summary.monthlyGrocerySpentCents) +
        summary.monthlyGiftBudgetReserveCents
      ).toDouble()

    val emergencyTargetCash = max(
      summary.emergencyTargetCents.toDouble(),
      (summary.monthlyRecurringBillsCents + summary.foodBudgetMonthlyCents).toDouble() *
        scenario.emergencyTargetMonths.coerceIn(1f, 12f)
    )

    // Simulation state: Baseline vs Scenario
    var baseLiquid = summary.totalLiquidCashCents.toDouble()
    var baseInvest = summary.totalInvestmentsCents.toDouble()
    val baseCards = creditCards.map { it.statementBalanceCents.coerceAtLeast(0L).toDouble() }.toMutableList()
    var baseInterestPaid = 0.0

    var scenLiquid = summary.totalLiquidCashCents.toDouble()
    var scenInvest = summary.totalInvestmentsCents.toDouble()
    val scenCards = creditCards.map { it.statementBalanceCents.coerceAtLeast(0L).toDouble() }.toMutableList()
    var scenInterestPaid = 0.0
    var scenInvestGrowth = 0.0

    val cardMonthlyRates = creditCards.map { (it.aprPercent.coerceAtLeast(0.0) / 100.0) / 12.0 }
    val cardPlannedPayments = creditCards.map { max(it.plannedMonthlyPaymentCents, it.minimumPaymentCents).toDouble() }
    val avalancheOrder = creditCards.indices.sortedByDescending { creditCards[it].aprPercent }

    val startingNetWorth = summary.totalNetTrackedCents
    var baseLowestLiquid = summary.totalLiquidCashCents
    var scenLowestLiquid = summary.totalLiquidCashCents
    var baseDebtFreeMonth: Int? = if (summary.totalCreditCardDebtCents <= 0L) 0 else null
    var scenDebtFreeMonth: Int? = if (summary.totalCreditCardDebtCents <= 0L) 0 else null
    var baseEmergencyMonth: Int? = if (summary.totalLiquidCashCents >= emergencyTargetCash) 0 else null
    var scenEmergencyMonth: Int? = if (summary.totalLiquidCashCents >= emergencyTargetCash) 0 else null

    val points = mutableListOf<ForesightProjectionPoint>()
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }

    for (m in 1..totalMonths) {
      cal.add(Calendar.MONTH, 1)
      val label = monthFmt.format(cal.time)

      // --- Baseline month step ---
      var baseCardPay = 0.0
      for (i in baseCards.indices) {
        val bal = baseCards[i]
        if (bal > 0.01) {
          val interest = bal * cardMonthlyRates[i]
          baseInterestPaid += interest
          val owed = bal + interest
          val pay = cardPlannedPayments[i].coerceAtMost(owed)
          baseCards[i] = (owed - pay).coerceAtLeast(0.0)
          baseCardPay += pay
        }
      }
      val baseSavYield = baseLiquid.coerceAtLeast(0.0) * (savingsApy / 100.0) / 12.0
      val baseInvYield = baseInvest.coerceAtLeast(0.0) * (baseInvestApy / 100.0) / 12.0
      val baseIncome = summary.monthlyExpectedIncomeCents.toDouble() + baseSavYield
      val baseFlow = baseIncome - (baseNonCardOutflow + baseCardPay)
      val baseInvTransfer = investMilestoneContribution.coerceAtMost(max(0.0, baseLiquid + baseFlow))
      baseLiquid += baseFlow - baseInvTransfer
      baseInvest += baseInvYield + baseInvTransfer
      val baseDebtNow = baseCards.sum()
      val baseNetWorth = (baseLiquid + baseInvest - baseDebtNow).roundToLong()
      if (baseLiquid.roundToLong() < baseLowestLiquid) baseLowestLiquid = baseLiquid.roundToLong()
      if (baseDebtFreeMonth == null && baseDebtNow <= 0.5) baseDebtFreeMonth = m
      if (baseEmergencyMonth == null && baseLiquid >= emergencyTargetCash) baseEmergencyMonth = m

      // --- What-If Scenario month step ---
      var scenCardPay = 0.0
      var extraDebtPool = scenario.extraMonthlyDebtPaymentCents.coerceAtLeast(0L).toDouble()
      // First apply scheduled payments + accrue interest
      for (i in scenCards.indices) {
        val bal = scenCards[i]
        if (bal > 0.01) {
          val interest = bal * cardMonthlyRates[i]
          scenInterestPaid += interest
          val owed = bal + interest
          val pay = cardPlannedPayments[i].coerceAtMost(owed)
          scenCards[i] = (owed - pay).coerceAtLeast(0.0)
          scenCardPay += pay
        }
      }
      // Then apply extra debt paydown using highest-APR avalanche order
      for (idx in avalancheOrder) {
        if (extraDebtPool <= 0.01) break
        val rem = scenCards[idx]
        if (rem > 0.01) {
          val extraPay = extraDebtPool.coerceAtMost(rem)
          scenCards[idx] = (rem - extraPay).coerceAtLeast(0.0)
          scenCardPay += extraPay
          extraDebtPool -= extraPay
        }
      }

      val scenSavYield = scenLiquid.coerceAtLeast(0.0) * (savingsApy / 100.0) / 12.0
      val scenInvYield = scenInvest.coerceAtLeast(0.0) * (scenarioInvestApy / 100.0) / 12.0
      scenInvestGrowth += scenInvYield

      val incomeMultiplier = 1.0 + (scenario.incomeChangePercent.coerceIn(-50, 100) / 100.0)
      val scenIncome = (summary.monthlyExpectedIncomeCents.toDouble() * incomeMultiplier).coerceAtLeast(0.0) + scenSavYield
      val scenNonCard = (baseNonCardOutflow - scenario.monthlyExpenseCutCents.coerceAtLeast(0L).toDouble()).coerceAtLeast(0.0)
      val shockThisMonth = if (m == scenario.shockMonthOffset.coerceIn(1, totalMonths)) {
        scenario.oneTimeShockCents.toDouble()
      } else 0.0

      val scenFlow = scenIncome - (scenNonCard + scenCardPay + shockThisMonth)
      val scenInvTransfer = investMilestoneContribution.coerceAtMost(max(0.0, scenLiquid + scenFlow))
      scenLiquid += scenFlow - scenInvTransfer
      scenInvest += scenInvYield + scenInvTransfer

      val scenDebtNow = scenCards.sum()
      val scenNetWorth = (scenLiquid + scenInvest - scenDebtNow).roundToLong()
      if (scenLiquid.roundToLong() < scenLowestLiquid) scenLowestLiquid = scenLiquid.roundToLong()
      if (scenDebtFreeMonth == null && scenDebtNow <= 0.5) scenDebtFreeMonth = m
      if (scenEmergencyMonth == null && scenLiquid >= emergencyTargetCash) scenEmergencyMonth = m

      points.add(
        ForesightProjectionPoint(
          monthIndex = m,
          label = label,
          baselineNetWorthCents = baseNetWorth,
          scenarioNetWorthCents = scenNetWorth,
          baselineLiquidCashCents = baseLiquid.roundToLong(),
          scenarioLiquidCashCents = scenLiquid.roundToLong(),
          scenarioInvestmentsCents = scenInvest.roundToLong(),
          scenarioDebtCents = scenDebtNow.roundToLong(),
          scenarioMonthlySurplusCents = scenFlow.roundToLong()
        )
      )
    }

    val (dayPoints90d, warnings) = compute90DayCashRadar(
      summary = summary,
      deposits = deposits,
      expenses = expenses,
      creditCards = creditCards,
      backingAudit = backingAudit,
      prefs = prefs,
      currencyCode = currencyCode,
      nowMillis = nowMillis
    )

    // Deterministic Foresight Readiness Score (0..100)
    val runwayScore = (min(summary.emergencyRunwayMonths / 6.0, 1.0) * 35.0)
    val surplusRatio = if (summary.monthlyExpectedIncomeCents > 0L) {
      (summary.estimatedMonthlySurplusCents.toDouble() / summary.monthlyExpectedIncomeCents.toDouble()).coerceIn(-0.5, 0.35)
    } else 0.0
    val surplusScore = (((surplusRatio + 0.1) / 0.45).coerceIn(0.0, 1.0) * 25.0)
    val totalLimit = creditCards.sumOf { it.creditLimitCents.coerceAtLeast(0L) }
    val utilPct = if (totalLimit > 0L) {
      (summary.totalCreditCardDebtCents.toDouble() / totalLimit.toDouble()) * 100.0
    } else 0.0
    val debtScore = ((1.0 - (utilPct / 75.0).coerceIn(0.0, 1.0)) * 20.0)
    val criticalCount = warnings.count { it.severity == FinanceAlertSeverity.CRITICAL }
    val warningCount = warnings.count { it.severity == FinanceAlertSeverity.WARNING }
    val radarScore = (20.0 - criticalCount * 8.0 - warningCount * 3.0).coerceIn(0.0, 20.0)
    val readiness = (runwayScore + surplusScore + debtScore + radarScore).roundToInt().coerceIn(0, 100)

    val baseEnd = points.lastOrNull()?.baselineNetWorthCents ?: startingNetWorth
    val scenEnd = points.lastOrNull()?.scenarioNetWorthCents ?: startingNetWorth

    return ForesightProjectionReport(
      horizon = scenario.horizon,
      scenario = scenario,
      points = points,
      startingNetWorthCents = startingNetWorth,
      baselineEndingNetWorthCents = baseEnd,
      scenarioEndingNetWorthCents = scenEnd,
      scenarioNetWorthDeltaCents = scenEnd - baseEnd,
      baselineLowestLiquidCents = baseLowestLiquid,
      scenarioLowestLiquidCents = scenLowestLiquid,
      baselineDebtFreeMonth = baseDebtFreeMonth,
      scenarioDebtFreeMonth = scenDebtFreeMonth,
      baselineEmergencyTargetMonth = baseEmergencyMonth,
      scenarioEmergencyTargetMonth = scenEmergencyMonth,
      totalInterestSavedCents = (baseInterestPaid - scenInterestPaid).roundToLong().coerceAtLeast(0L),
      totalInvestmentGrowthCents = scenInvestGrowth.roundToLong(),
      dayPoints90d = dayPoints90d,
      warnings = warnings,
      readinessScore = readiness
    )
  }

  fun computeDashboardChartsState(
    summary: CashFlowSummary,
    forecast12Month: FinanceForecastResult,
    budgetReport: BudgetAndSinkingFundsReport,
    creditCards: List<CreditCardAccount>,
    pocketMoney: PocketMoneyAnalyticsReport,
    backingAudit: HomeBankBackingAudit,
    activeProfile: FinancialProfile?
  ): FinanceDashboardChartsState {
    // 1. Spending Breakdown Donut slices (combine recurring bills, food, gifts, card service)
    val rawSlices = mutableListOf<Triple<String, Long, String>>()
    budgetReport.categories.forEach { row ->
      val amt = max(row.plannedMonthlyCents, row.actualSpentThisMonthCents)
      if (amt > 0L) {
        val targetTab = when (row.category) {
          ExpenseCategory.FOOD, ExpenseCategory.GIFTS -> "BUDGET_FORECAST"
          ExpenseCategory.DEBT -> "BILLS_CARDS"
          else -> "BILLS_CARDS"
        }
        rawSlices.add(Triple(row.category.label, amt, targetTab))
      }
    }
    if (summary.monthlyCardPlannedPayCents > 0L && rawSlices.none { it.first.equals("Debt", ignoreCase = true) }) {
      rawSlices.add(Triple("Card Payments", summary.monthlyCardPlannedPayCents, "BILLS_CARDS"))
    }
    val sortedSlices = rawSlices.sortedByDescending { it.second }
    val topSlices = if (sortedSlices.size > 6) {
      val head = sortedSlices.take(5)
      val tailSum = sortedSlices.drop(5).sumOf { it.second }
      head + Triple("Other", tailSum, "BUDGET_FORECAST")
    } else {
      sortedSlices
    }
    val totalSpend = topSlices.sumOf { it.second }.coerceAtLeast(1L)
    val spendingSlices = topSlices.mapIndexed { idx, (label, amt, tab) ->
      SpendingSlice(
        id = "slice_${idx}_${label.lowercase(Locale.US)}",
        label = label,
        amountCents = amt,
        sharePercent = ((amt.toDouble() / totalSpend.toDouble()) * 100.0).roundToInt().coerceIn(1, 100),
        colorIndex = idx,
        targetTabKey = tab
      )
    }

    // 2. Income vs Bills, Living Budgets, Debt Service & Net Savings
    val livingBudgets = max(summary.foodBudgetMonthlyCents, summary.monthlyGrocerySpentCents) +
      summary.monthlyGiftBudgetReserveCents
    val incomeVsOutflow = IncomeVsOutflowBarData(
      incomeCents = summary.monthlyExpectedIncomeCents,
      billsCents = summary.monthlyRecurringBillsCents,
      livingBudgetsCents = livingBudgets,
      debtServiceCents = summary.monthlyCardPlannedPayCents,
      netSavingsCents = summary.estimatedMonthlySurplusCents
    )

    // 3. Debt Payoff & Emergency Runway Visual Gauges
    val totalLimit = creditCards.sumOf { it.creditLimitCents.coerceAtLeast(0L) }
    val utilPct = if (totalLimit > 0L) {
      (summary.totalCreditCardDebtCents.toDouble() / totalLimit.toDouble()) * 100.0
    } else 0.0
    val longestCardPayoff = creditCards
      .filter { it.statementBalanceCents > 0L }
      .mapNotNull { FinanceCalculationEngine.projectCreditCardPayoff(it).monthsToPayoff }
      .maxOrNull()
    val targetMonths = (activeProfile?.emergencyTargetMonths ?: 6).toDouble().coerceAtLeast(1.0)
    val gauges = DebtRunwayGaugeData(
      emergencyRunwayMonths = summary.emergencyRunwayMonths,
      emergencyTargetMonths = targetMonths,
      emergencyFundedPercent = summary.emergencyFundedPercent,
      totalCreditDebtCents = summary.totalCreditCardDebtCents,
      totalCreditLimitCents = totalLimit,
      utilizationPercent = utilPct,
      estimatedDebtFreeMonths = if (summary.totalCreditCardDebtCents <= 0L) 0 else longestCardPayoff
    )

    return FinanceDashboardChartsState(
      trendMonths = forecast12Month.months,
      spendingSlices = spendingSlices,
      incomeVsOutflow = incomeVsOutflow,
      gauges = gauges,
      pocketMoney = pocketMoney,
      backingAudit = backingAudit
    )
  }
}
