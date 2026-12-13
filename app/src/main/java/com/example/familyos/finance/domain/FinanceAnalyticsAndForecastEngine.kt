package com.example.familyos.finance.domain

import com.example.familyos.domain.CashFlowSummary
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.domain.HomeBankBackingAudit
import com.example.familyos.model.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

data class ForecastMonthPoint(
  val monthIndex: Int,
  val monthLabel: String,
  val monthKey: String,
  val projectedIncomeCents: Long,
  val projectedOutflowCents: Long,
  val netCashFlowCents: Long,
  val endingLiquidCashCents: Long,
  val endingInvestmentsCents: Long,
  val endingCreditDebtCents: Long,
  val endingNetWorthCents: Long
)

data class FinanceForecastResult(
  val months: List<ForecastMonthPoint>,
  val startingNetWorthCents: Long,
  val ending12MonthNetWorthCents: Long,
  val netWorthDeltaCents: Long,
  val lowestLiquidCashCents: Long,
  val projectedAnnualSurplusCents: Long,
  val projectedAnnualInterestSavedOrEarnedCents: Long
)

data class BudgetCategoryRow(
  val category: ExpenseCategory,
  val plannedMonthlyCents: Long,
  val actualSpentThisMonthCents: Long,
  val shareOfOutflowPercent: Int,
  val sourceLabel: String
) {
  val remainingCents: Long get() = plannedMonthlyCents - actualSpentThisMonthCents
  val isOverBudget: Boolean get() = plannedMonthlyCents > 0L && actualSpentThisMonthCents > plannedMonthlyCents
  val progressFraction: Float
    get() = if (plannedMonthlyCents > 0L) {
      (actualSpentThisMonthCents.toFloat() / plannedMonthlyCents.toFloat()).coerceIn(0f, 1.5f)
    } else 0f
}

data class SinkingFundItem(
  val id: String,
  val title: String,
  val sourceType: String,
  val targetCents: Long,
  val savedCents: Long,
  val monthlyAllocationCents: Long,
  val estimatedMonthsRemaining: Int?
) {
  val progressPercent: Int
    get() = if (targetCents > 0L) {
      ((savedCents.toDouble() / targetCents.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    } else 100
}

data class BudgetAndSinkingFundsReport(
  val categories: List<BudgetCategoryRow>,
  val sinkingFunds: List<SinkingFundItem>,
  val totalPlannedMonthlyBudgetCents: Long,
  val totalActualSpentThisMonthCents: Long,
  val totalMonthlySinkingCommitmentCents: Long,
  val unallocatedMonthlyBufferCents: Long
)

enum class FinanceAlertSeverity { CRITICAL, WARNING, INFO }

data class HouseholdFinanceAlert(
  val id: String,
  val severity: FinanceAlertSeverity,
  val title: String,
  val detail: String,
  val actionTabKey: String
)

data class PocketMoneyMemberSummary(
  val memberName: String,
  val spendCents: Long,
  val saveCents: Long,
  val giveCents: Long,
  val totalCents: Long,
  val pendingHoldCents: Long
) {
  val giveRatioPercent: Int
    get() = if (totalCents > 0L) ((giveCents.toDouble() / totalCents.toDouble()) * 100.0).toInt() else 0
}

data class PocketMoneyAnalyticsReport(
  val totalSpendJarsCents: Long,
  val totalSaveJarsCents: Long,
  val totalGiveJarsCents: Long,
  val totalCustomJarsCents: Long,
  val totalJarsCents: Long,
  val giveTithePercent: Int,
  val savePercent: Int,
  val spendPercent: Int,
  val projectedAnnualInterestCents: Long,
  val memberSummaries: List<PocketMoneyMemberSummary>
)

/**
 * Full EM Finance calculation, 12-month cash flow forecasting, sinking funds,
 * household alert evaluation, and Home Bank pocket-money analytics engine.
 */
object FinanceAnalyticsAndForecastEngine {

  fun compute12MonthForecast(
    summary: CashFlowSummary,
    locations: List<MoneyLocation>,
    creditCards: List<CreditCardAccount>,
    milestones: List<CoupleMilestone>,
    nowMillis: Long = System.currentTimeMillis()
  ): FinanceForecastResult {
    val labelFmt = SimpleDateFormat("MMM", Locale.US)
    val keyFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }

    val liquidLocs = locations.filter { it.type != MoneyLocationType.INVESTMENT }
    val investLocs = locations.filter { it.type == MoneyLocationType.INVESTMENT }

    val weightedSavingsApy = if (liquidLocs.sumOf { it.balanceCents.coerceAtLeast(0L) } > 0L) {
      val total = liquidLocs.sumOf { it.balanceCents.coerceAtLeast(0L) }.toDouble()
      liquidLocs.sumOf { it.balanceCents.coerceAtLeast(0L) * it.annualYieldPercent.coerceAtLeast(0.0) } / total
    } else 0.5

    val weightedInvestApy = if (investLocs.sumOf { it.balanceCents.coerceAtLeast(0L) } > 0L) {
      val total = investLocs.sumOf { it.balanceCents.coerceAtLeast(0L) }.toDouble()
      investLocs.sumOf { it.balanceCents.coerceAtLeast(0L) * it.annualYieldPercent.coerceAtLeast(0.0) } / total
    } else 6.0

    var liquid = summary.totalLiquidCashCents.toDouble()
    var investments = summary.totalInvestmentsCents.toDouble()
    val cardBalances = creditCards.map { it.statementBalanceCents.coerceAtLeast(0L).toDouble() }.toMutableList()
    val cardMonthlyRates = creditCards.map { (it.aprPercent.coerceAtLeast(0.0) / 100.0) / 12.0 }
    val cardPlannedPayments = creditCards.map { max(it.plannedMonthlyPaymentCents, it.minimumPaymentCents).toDouble() }

    val investMilestoneContribution = milestones
      .filter { it.type == FinanceMilestoneType.INVESTMENT }
      .sumOf { it.monthlyContributionCents.coerceAtLeast(0L) }
      .toDouble()

    val baseNonCardOutflow = (
      summary.monthlyRecurringBillsCents +
        max(summary.foodBudgetMonthlyCents, summary.monthlyGrocerySpentCents) +
        summary.monthlyGiftBudgetReserveCents
      ).toDouble()

    val startingNetWorth = summary.totalNetTrackedCents
    val points = mutableListOf<ForecastMonthPoint>()
    var lowestLiquid = summary.totalLiquidCashCents
    var totalSurplus = 0L
    var totalYieldEarned = 0L

    for (m in 1..12) {
      cal.add(Calendar.MONTH, 1)
      val monthLabel = labelFmt.format(cal.time)
      val monthKey = keyFmt.format(cal.time)

      var monthCardPayments = 0.0
      for (i in cardBalances.indices) {
        val bal = cardBalances[i]
        if (bal > 0.01) {
          val interest = bal * cardMonthlyRates[i]
          val owed = bal + interest
          val pay = cardPlannedPayments[i].coerceAtMost(owed)
          cardBalances[i] = (owed - pay).coerceAtLeast(0.0)
          monthCardPayments += pay
        }
      }

      val savingsYield = (liquid.coerceAtLeast(0.0) * (weightedSavingsApy / 100.0) / 12.0)
      val investYield = (investments.coerceAtLeast(0.0) * (weightedInvestApy / 100.0) / 12.0)
      totalYieldEarned += (savingsYield + investYield).roundToLong()

      val monthIncome = summary.monthlyExpectedIncomeCents.toDouble() + savingsYield
      val monthOutflow = baseNonCardOutflow + monthCardPayments
      val monthNetFlow = monthIncome - monthOutflow

      // Route investment milestone allocation from liquid cash into investments when positive
      val investTransfer = investMilestoneContribution.coerceAtMost(max(0.0, liquid + monthNetFlow))
      liquid += monthNetFlow - investTransfer
      investments += investYield + investTransfer

      val endLiquid = liquid.roundToLong()
      val endInvest = investments.roundToLong()
      val endDebt = cardBalances.sum().roundToLong()
      val endNetWorth = endLiquid + endInvest - endDebt

      if (endLiquid < lowestLiquid) lowestLiquid = endLiquid
      totalSurplus += monthNetFlow.roundToLong()

      points.add(
        ForecastMonthPoint(
          monthIndex = m,
          monthLabel = monthLabel,
          monthKey = monthKey,
          projectedIncomeCents = monthIncome.roundToLong(),
          projectedOutflowCents = monthOutflow.roundToLong(),
          netCashFlowCents = monthNetFlow.roundToLong(),
          endingLiquidCashCents = endLiquid,
          endingInvestmentsCents = endInvest,
          endingCreditDebtCents = endDebt,
          endingNetWorthCents = endNetWorth
        )
      )
    }

    val endingNetWorth = points.lastOrNull()?.endingNetWorthCents ?: startingNetWorth
    return FinanceForecastResult(
      months = points,
      startingNetWorthCents = startingNetWorth,
      ending12MonthNetWorthCents = endingNetWorth,
      netWorthDeltaCents = endingNetWorth - startingNetWorth,
      lowestLiquidCashCents = lowestLiquid,
      projectedAnnualSurplusCents = totalSurplus,
      projectedAnnualInterestSavedOrEarnedCents = totalYieldEarned
    )
  }

  fun computeBudgetAndSinkingFunds(
    summary: CashFlowSummary,
    expenses: List<RecurringExpense>,
    transactions: List<AccountTransaction>,
    milestones: List<CoupleMilestone>,
    wishlistItems: List<FinanceWishlistItem>,
    foodBudget: FoodBudget,
    purchasedGroceriesThisMonthCents: Long,
    annualGiftBudgetCents: Long,
    nowMillis: Long = System.currentTimeMillis()
  ): BudgetAndSinkingFundsReport {
    val currentMonth = FinanceCalculationEngine.currentMonthKey(nowMillis)
    val monthFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    val thisMonthWithdrawals = transactions.filter { tx ->
      (tx.direction == AccountTxDirection.WITHDRAWAL || tx.direction == AccountTxDirection.CARD_PAYMENT) &&
        monthFmt.format(Date(tx.timestampMillis)) == currentMonth
    }

    val plannedByCat = LinkedHashMap<ExpenseCategory, Long>()
    val actualByCat = LinkedHashMap<ExpenseCategory, Long>()
    val sourceByCat = LinkedHashMap<ExpenseCategory, String>()

    ExpenseCategory.entries.forEach { cat ->
      plannedByCat[cat] = 0L
      actualByCat[cat] = 0L
      sourceByCat[cat] = "Recurring Bills"
    }

    expenses.forEach { bill ->
      val amt = bill.amountCents.coerceAtLeast(0L)
      plannedByCat[bill.category] = (plannedByCat[bill.category] ?: 0L) + amt
      if (bill.paidThisMonth) {
        actualByCat[bill.category] = (actualByCat[bill.category] ?: 0L) + amt
      }
    }

    // Bridge Kitchen Food Budget + live purchased groceries into FOOD category
    val kitchenFoodBudget = foodBudget.monthlyBudgetCents.toLong().coerceAtLeast(0L)
    if (kitchenFoodBudget > 0L || purchasedGroceriesThisMonthCents > 0L) {
      plannedByCat[ExpenseCategory.FOOD] = max(plannedByCat[ExpenseCategory.FOOD] ?: 0L, kitchenFoodBudget)
      actualByCat[ExpenseCategory.FOOD] = (actualByCat[ExpenseCategory.FOOD] ?: 0L) + purchasedGroceriesThisMonthCents
      sourceByCat[ExpenseCategory.FOOD] = "Linked Kitchen Food Budget"
    }

    // Bridge Relationships Annual Gift Budget into GIFTS category
    val monthlyGiftReserve = (annualGiftBudgetCents / 12L).coerceAtLeast(0L)
    if (monthlyGiftReserve > 0L) {
      plannedByCat[ExpenseCategory.GIFTS] = (plannedByCat[ExpenseCategory.GIFTS] ?: 0L) + monthlyGiftReserve
      sourceByCat[ExpenseCategory.GIFTS] = "Linked Gift Reserve"
    }

    // Fold ledger withdrawals into corresponding ExpenseCategory actuals
    thisMonthWithdrawals.forEach { tx ->
      val mapped = when (tx.category) {
        AccountTxCategory.GROCERY -> ExpenseCategory.FOOD
        AccountTxCategory.BILL -> ExpenseCategory.UTILITIES
        AccountTxCategory.SUBSCRIPTION -> ExpenseCategory.SUBSCRIPTIONS
        AccountTxCategory.CREDIT_CARD_PAYMENT -> ExpenseCategory.DEBT
        AccountTxCategory.MILESTONE_CONTRIBUTION -> ExpenseCategory.SAVINGS
        AccountTxCategory.GIFT -> ExpenseCategory.GIFTS
        AccountTxCategory.RECEIPT_EXPENSE -> ExpenseCategory.FOOD
        else -> ExpenseCategory.OTHER
      }
      // Avoid double counting if paid bill already counted the same amount
      if (tx.linkedEntityId.isNullOrBlank()) {
        actualByCat[mapped] = (actualByCat[mapped] ?: 0L) + tx.amountCents.coerceAtLeast(0L)
      }
    }

    val totalPlanned = plannedByCat.values.sum().coerceAtLeast(1L)
    val rows = ExpenseCategory.entries
      .mapNotNull { cat ->
        val planned = plannedByCat[cat] ?: 0L
        val actual = actualByCat[cat] ?: 0L
        if (planned == 0L && actual == 0L) return@mapNotNull null
        BudgetCategoryRow(
          category = cat,
          plannedMonthlyCents = planned,
          actualSpentThisMonthCents = actual,
          shareOfOutflowPercent = ((planned.toDouble() / totalPlanned.toDouble()) * 100.0).toInt().coerceIn(0, 100),
          sourceLabel = sourceByCat[cat] ?: "Recurring Bills"
        )
      }
      .sortedByDescending { max(it.plannedMonthlyCents, it.actualSpentThisMonthCents) }

    val sinkingFunds = buildList {
      milestones.forEach { ms ->
        add(
          SinkingFundItem(
            id = "sf_ms_${ms.id}",
            title = ms.title,
            sourceType = ms.type.label,
            targetCents = ms.targetAmountCents,
            savedCents = ms.savedSoFarCents,
            monthlyAllocationCents = ms.monthlyContributionCents,
            estimatedMonthsRemaining = FinanceCalculationEngine.estimateMonthsToTarget(
              savedCents = ms.savedSoFarCents,
              targetCents = ms.targetAmountCents,
              monthlyContributionCents = ms.monthlyContributionCents,
              annualReturnPercent = ms.expectedAnnualReturnPercent
            )
          )
        )
      }
      wishlistItems.filter { !it.purchased && it.isSavingsGoal }.forEach { item ->
        val monthly = item.monthlyInstallmentCents.coerceAtLeast(0L)
        add(
          SinkingFundItem(
            id = "sf_wl_${item.id}",
            title = item.title,
            sourceType = "Buy-vs-Save Goal",
            targetCents = item.priceCents,
            savedCents = item.savedForGoalCents,
            monthlyAllocationCents = monthly,
            estimatedMonthsRemaining = FinanceCalculationEngine.estimateMonthsToTarget(
              savedCents = item.savedForGoalCents,
              targetCents = item.priceCents,
              monthlyContributionCents = monthly,
              annualReturnPercent = 0.0
            )
          )
        )
      }
    }

    val totalPlannedExact = plannedByCat.values.sum()
    val totalActual = actualByCat.values.sum()
    val totalSinking = sinkingFunds.sumOf { it.monthlyAllocationCents.coerceAtLeast(0L) }
    val unallocated = summary.monthlyExpectedIncomeCents - totalPlannedExact - summary.monthlyCardPlannedPayCents - totalSinking

    return BudgetAndSinkingFundsReport(
      categories = rows,
      sinkingFunds = sinkingFunds,
      totalPlannedMonthlyBudgetCents = totalPlannedExact,
      totalActualSpentThisMonthCents = totalActual,
      totalMonthlySinkingCommitmentCents = totalSinking,
      unallocatedMonthlyBufferCents = unallocated
    )
  }

  fun evaluateHouseholdFinanceAlerts(
    summary: CashFlowSummary,
    expenses: List<RecurringExpense>,
    creditCards: List<CreditCardAccount>,
    backingAudit: HomeBankBackingAudit,
    pendingTransferCount: Int,
    currencyCode: String = "USD",
    nowMillis: Long = System.currentTimeMillis()
  ): List<HouseholdFinanceAlert> {
    val alerts = mutableListOf<HouseholdFinanceAlert>()
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val todayDay = cal.get(Calendar.DAY_OF_MONTH)

    if (!backingAudit.isFullyBacked) {
      alerts.add(
        HouseholdFinanceAlert(
          id = "alert_homebank_unbacked",
          severity = FinanceAlertSeverity.CRITICAL,
          title = "Home Bank Treasury Under-Backed",
          detail = "Virtual jars exceed backed household accounts by ${FinanceCalculationEngine.formatCurrencyCents(-backingAudit.backingDeltaCents, currencyCode)}.",
          actionTabKey = "HOME_BANK"
        )
      )
    }

    if (pendingTransferCount > 0) {
      alerts.add(
        HouseholdFinanceAlert(
          id = "alert_homebank_approvals",
          severity = FinanceAlertSeverity.INFO,
          title = "$pendingTransferCount Home Bank Transfer(s) Awaiting Action",
          detail = "Review and settle pending pocket-money transfer requests.",
          actionTabKey = "HOME_BANK"
        )
      )
    }

    creditCards.forEach { card ->
      val proj = FinanceCalculationEngine.projectCreditCardPayoff(card)
      if (proj.utilizationPercent >= 50.0) {
        alerts.add(
          HouseholdFinanceAlert(
            id = "alert_cc_util_${card.id}",
            severity = FinanceAlertSeverity.CRITICAL,
            title = "${card.nickname} at ${"%.0f".format(proj.utilizationPercent)}% Utilization",
            detail = "Balance ${FinanceCalculationEngine.formatCurrencyCents(card.statementBalanceCents, currencyCode)} of ${FinanceCalculationEngine.formatCurrencyCents(card.creditLimitCents, currencyCode)} (${card.aprPercent}% APR).",
            actionTabKey = "BILLS_CARDS"
          )
        )
      } else if (proj.utilizationPercent >= 30.0) {
        alerts.add(
          HouseholdFinanceAlert(
            id = "alert_cc_warn_${card.id}",
            severity = FinanceAlertSeverity.WARNING,
            title = "${card.nickname} Above 30% Credit Utilization",
            detail = "Currently ${"%.0f".format(proj.utilizationPercent)}% utilized. Extra payment reduces interest drag.",
            actionTabKey = "BILLS_CARDS"
          )
        )
      }
      if (proj.isMinimumTooLow && card.statementBalanceCents > 0L) {
        alerts.add(
          HouseholdFinanceAlert(
            id = "alert_cc_min_${card.id}",
            severity = FinanceAlertSeverity.CRITICAL,
            title = "${card.nickname} Payment Doesn't Cover Monthly Interest",
            detail = "Increase planned monthly payment to begin reducing principal.",
            actionTabKey = "BILLS_CARDS"
          )
        )
      }
    }

    val dueSoonBills = expenses.filter { bill ->
      if (bill.paidThisMonth) return@filter false
      val delta = bill.dueDayOfMonth - todayDay
      delta in 0..7 || (todayDay >= 25 && bill.dueDayOfMonth <= 3)
    }
    if (dueSoonBills.isNotEmpty()) {
      val totalDue = dueSoonBills.sumOf { it.amountCents }
      alerts.add(
        HouseholdFinanceAlert(
          id = "alert_bills_due_soon",
          severity = FinanceAlertSeverity.WARNING,
          title = "${dueSoonBills.size} Unpaid Bill(s) Due Within 7 Days",
          detail = "Total due soon: ${FinanceCalculationEngine.formatCurrencyCents(totalDue, currencyCode)} (${dueSoonBills.take(2).joinToString { it.name }}).",
          actionTabKey = "BILLS_CARDS"
        )
      )
    }

    if (summary.monthlyRecurringBillsCents > 0L && summary.emergencyRunwayMonths < 3.0) {
      alerts.add(
        HouseholdFinanceAlert(
          id = "alert_low_runway",
          severity = FinanceAlertSeverity.WARNING,
          title = "Emergency Runway Under 3 Months",
          detail = "Liquid cash covers ${"%.1f".format(summary.emergencyRunwayMonths)} months of essential household costs.",
          actionTabKey = "BUDGET_FORECAST"
        )
      )
    }

    if (summary.foodBudgetMonthlyCents > 0L && summary.monthlyGrocerySpentCents > summary.foodBudgetMonthlyCents) {
      alerts.add(
        HouseholdFinanceAlert(
          id = "alert_food_budget",
          severity = FinanceAlertSeverity.WARNING,
          title = "Kitchen Grocery Spend Exceeds Monthly Budget",
          detail = "${FinanceCalculationEngine.formatCurrencyCents(summary.monthlyGrocerySpentCents, currencyCode)} spent vs. ${FinanceCalculationEngine.formatCurrencyCents(summary.foodBudgetMonthlyCents, currencyCode)} budgeted.",
          actionTabKey = "BUDGET_FORECAST"
        )
      )
    }

    return alerts.sortedBy { it.severity.ordinal }
  }

  fun computePocketMoneyAnalytics(
    accounts: List<HomeBankAccount>
  ): PocketMoneyAnalyticsReport {
    val spend = accounts.filter { it.accountType == HomeBankAccountType.SPEND_JAR }.sumOf { it.balanceCents.coerceAtLeast(0L) }
    val save = accounts.filter { it.accountType == HomeBankAccountType.SAVE_JAR }.sumOf { it.balanceCents.coerceAtLeast(0L) }
    val give = accounts.filter { it.accountType == HomeBankAccountType.GIVE_JAR }.sumOf { it.balanceCents.coerceAtLeast(0L) }
    val custom = accounts.filter { it.accountType == HomeBankAccountType.SHARED_GOAL }.sumOf { it.balanceCents.coerceAtLeast(0L) }
    val total = (spend + save + give + custom).coerceAtLeast(0L)

    val annualInterest = accounts
      .filter { it.accountType == HomeBankAccountType.SAVE_JAR && it.interestApyPercent > 0.0 }
      .sumOf { (it.balanceCents.coerceAtLeast(0L) * (it.interestApyPercent / 100.0)).roundToLong() }

    val byMember = accounts
      .groupBy { it.ownerName.ifBlank { "Family Member" } }
      .map { (name, list) ->
        val mSpend = list.filter { it.accountType == HomeBankAccountType.SPEND_JAR }.sumOf { it.balanceCents.coerceAtLeast(0L) }
        val mSave = list.filter { it.accountType == HomeBankAccountType.SAVE_JAR }.sumOf { it.balanceCents.coerceAtLeast(0L) }
        val mGive = list.filter { it.accountType == HomeBankAccountType.GIVE_JAR }.sumOf { it.balanceCents.coerceAtLeast(0L) }
        val mTotal = list.sumOf { it.balanceCents.coerceAtLeast(0L) }
        val mHolds = list.sumOf { it.pendingHoldCents.coerceAtLeast(0L) }
        PocketMoneyMemberSummary(name, mSpend, mSave, mGive, mTotal, mHolds)
      }
      .sortedByDescending { it.totalCents }

    val denom = total.coerceAtLeast(1L).toDouble()
    return PocketMoneyAnalyticsReport(
      totalSpendJarsCents = spend,
      totalSaveJarsCents = save,
      totalGiveJarsCents = give,
      totalCustomJarsCents = custom,
      totalJarsCents = total,
      giveTithePercent = if (total > 0L) ((give / denom) * 100.0).toInt() else 0,
      savePercent = if (total > 0L) ((save / denom) * 100.0).toInt() else 0,
      spendPercent = if (total > 0L) ((spend / denom) * 100.0).toInt() else 0,
      projectedAnnualInterestCents = annualInterest,
      memberSummaries = byMember
    )
  }
}
