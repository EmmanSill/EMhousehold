package com.example.familyos.domain

import com.example.familyos.model.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Currency
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong

data class CashFlowSummary(
  val totalLiquidCashCents: Long,
  val totalInvestmentsCents: Long,
  val totalNetTrackedCents: Long,
  val monthlyExpectedIncomeCents: Long,
  val monthlyRecurringBillsCents: Long,
  val unpaidBillsRemainingThisMonthCents: Long,
  val monthlySubscriptionsCents: Long,
  val totalCreditCardDebtCents: Long,
  val monthlyCardPlannedPayCents: Long,
  val monthlyMilestoneSavingCents: Long,
  val foodBudgetMonthlyCents: Long,
  val monthlyGrocerySpentCents: Long,
  val monthlyGiftBudgetReserveCents: Long,
  val estimatedMonthlySurplusCents: Long,
  val emergencyTargetCents: Long,
  val emergencyFundedPercent: Int,
  val emergencyRunwayMonths: Double,
  val healthScore: Int
)

data class CardPayoffProjection(
  val utilizationPercent: Double,
  val monthsToPayoff: Int,
  val totalInterestCents: Long,
  val isMinimumTooLow: Boolean
)

enum class BuyAffordabilityStatus(val label: String) {
  READY_NOW("Safe to Buy"),
  COOLING_OFF("Cooling-Off Active"),
  SAVE_PLAN("Save via Monthly Plan"),
  PAUSE_LOW_SURPLUS("Pause — Tighten Buffer")
}

data class BuyVsSaveVerdict(
  val status: BuyAffordabilityStatus,
  val remainingToSaveCents: Long,
  val estimatedMonths: Int,
  val explanation: String
)

data class HomeBankBackingAudit(
  val backedRealMoneyCents: Long,
  val virtualJarLiabilityCents: Long,
  val pendingHoldsTotalCents: Long,
  val backingDeltaCents: Long,
  val treasuryFloorCents: Long,
  val isFullyBacked: Boolean,
  val isAboveTreasuryFloor: Boolean
)

data class AllowanceSplitCents(
  val spendCents: Long,
  val saveCents: Long,
  val giveCents: Long
)

object FinanceCalculationEngine {

  fun currentMonthKey(nowMillis: Long = System.currentTimeMillis()): String =
    SimpleDateFormat("yyyy-MM", Locale.US).format(Date(nowMillis))

  fun currentDateIso(nowMillis: Long = System.currentTimeMillis()): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

  fun formatCurrencyCents(cents: Long, currencyCode: String = "USD"): String {
    val fmt = NumberFormat.getCurrencyInstance(Locale.US)
    runCatching { fmt.currency = Currency.getInstance(currencyCode.ifBlank { "USD" }) }
    return fmt.format(cents / 100.0)
  }

  fun computeCashFlowSummary(
    profile: FinancialProfile?,
    locations: List<MoneyLocation>,
    deposits: List<RecurringDeposit>,
    expenses: List<RecurringExpense>,
    creditCards: List<CreditCardAccount>,
    milestones: List<CoupleMilestone>,
    foodBudget: FoodBudget,
    purchasedGroceriesThisMonthCents: Long,
    annualGiftBudgetCents: Long
  ): CashFlowSummary {
    val liquidLocations = locations.filter { it.type != MoneyLocationType.INVESTMENT }
    val investmentLocations = locations.filter { it.type == MoneyLocationType.INVESTMENT }

    val liquidTotal = if (locations.isNotEmpty()) {
      liquidLocations.sumOf { it.balanceCents }
    } else {
      (profile?.cashReserveCents ?: 0L) + (profile?.savingsReserveCents ?: 0L)
    }
    val investTotal = investmentLocations.sumOf { it.balanceCents }
    val debtTotal = creditCards.sumOf { it.statementBalanceCents.coerceAtLeast(0L) }

    val activeDepositMonthly = deposits.filter { it.isEnabled }.sumOf {
      (it.amountCents * it.frequency.periodsPerMonth).roundToLong()
    }
    val profileBaselineIncome = (profile?.monthlyIncomeCents ?: 0L) +
      if (profile?.incomeIncludesPartner == true) profile.partnerMonthlyIncomeCents else 0L
    val monthlyIncome = max(activeDepositMonthly, profileBaselineIncome)

    val monthlyBillsTotal = expenses.sumOf { it.amountCents.coerceAtLeast(0L) }
    val unpaidBills = expenses.filter { !it.paidThisMonth }.sumOf { it.amountCents.coerceAtLeast(0L) }
    val monthlySubs = expenses.filter { it.isSubscription }.sumOf { it.amountCents.coerceAtLeast(0L) }

    val cardPayMonthly = creditCards.sumOf { card ->
      max(card.plannedMonthlyPaymentCents, card.minimumPaymentCents)
    }
    val milestoneSaveMonthly = milestones.sumOf { it.monthlyContributionCents.coerceAtLeast(0L) }
    val foodCommit = max(foodBudget.monthlyBudgetCents.toLong(), purchasedGroceriesThisMonthCents)
    val giftMonthlyReserve = (annualGiftBudgetCents / 12L).coerceAtLeast(0L)

    val monthlyOutflow = monthlyBillsTotal + cardPayMonthly + foodCommit + giftMonthlyReserve
    val surplus = monthlyIncome - monthlyOutflow

    val essentialSpend = max(1L, monthlyBillsTotal + foodCommit)
    val targetMonths = (profile?.emergencyTargetMonths ?: 6).coerceIn(1, 36)
    val emergencyTarget = essentialSpend * targetMonths
    val runwayMonths = if (essentialSpend > 0L) liquidTotal.toDouble() / essentialSpend.toDouble() else 0.0
    val emergencyPct = if (emergencyTarget > 0L) {
      ((liquidTotal.toDouble() / emergencyTarget.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    } else {
      100
    }

    // Weighted Financial Health Score (0..100)
    var score = 50
    if (monthlyIncome > 0L) {
      val surplusRate = surplus.toDouble() / monthlyIncome.toDouble()
      score += when {
        surplusRate >= 0.20 -> 20
        surplusRate >= 0.10 -> 12
        surplusRate >= 0.0 -> 5
        else -> -15
      }
    }
    score += (emergencyPct * 0.20).toInt()
    val totalCreditLimit = creditCards.sumOf { it.creditLimitCents.coerceAtLeast(0L) }
    if (totalCreditLimit > 0L) {
      val util = debtTotal.toDouble() / totalCreditLimit.toDouble()
      score += when {
        util <= 0.10 -> 10
        util <= 0.30 -> 5
        util <= 0.50 -> -5
        else -> -15
      }
    } else if (debtTotal == 0L) {
      score += 10
    }
    if (unpaidBills == 0L && expenses.isNotEmpty()) score += 5

    return CashFlowSummary(
      totalLiquidCashCents = liquidTotal,
      totalInvestmentsCents = investTotal,
      totalNetTrackedCents = liquidTotal + investTotal - debtTotal,
      monthlyExpectedIncomeCents = monthlyIncome,
      monthlyRecurringBillsCents = monthlyBillsTotal,
      unpaidBillsRemainingThisMonthCents = unpaidBills,
      monthlySubscriptionsCents = monthlySubs,
      totalCreditCardDebtCents = debtTotal,
      monthlyCardPlannedPayCents = cardPayMonthly,
      monthlyMilestoneSavingCents = milestoneSaveMonthly,
      foodBudgetMonthlyCents = foodBudget.monthlyBudgetCents.toLong(),
      monthlyGrocerySpentCents = purchasedGroceriesThisMonthCents,
      monthlyGiftBudgetReserveCents = giftMonthlyReserve,
      estimatedMonthlySurplusCents = surplus,
      emergencyTargetCents = emergencyTarget,
      emergencyFundedPercent = emergencyPct,
      emergencyRunwayMonths = runwayMonths,
      healthScore = score.coerceIn(5, 100)
    )
  }

  fun projectCreditCardPayoff(
    card: CreditCardAccount,
    overrideMonthlyPaymentCents: Long? = null
  ): CardPayoffProjection {
    val utilization = if (card.creditLimitCents > 0L) {
      (card.statementBalanceCents.toDouble() / card.creditLimitCents.toDouble()) * 100.0
    } else {
      0.0
    }
    var balance = card.statementBalanceCents.coerceAtLeast(0L).toDouble()
    if (balance <= 0.0) {
      return CardPayoffProjection(utilization, 0, 0L, false)
    }
    val monthlyPayment = (overrideMonthlyPaymentCents
      ?: max(card.plannedMonthlyPaymentCents, card.minimumPaymentCents)).coerceAtLeast(0L).toDouble()
    val monthlyRate = (card.aprPercent.coerceAtLeast(0.0) / 100.0) / 12.0
    val firstMonthInterest = balance * monthlyRate
    if (monthlyPayment <= firstMonthInterest + 1.0 && monthlyRate > 0.0) {
      return CardPayoffProjection(utilization, 999, -1L, true)
    }
    if (monthlyPayment <= 0.0) {
      return CardPayoffProjection(utilization, 999, -1L, true)
    }

    var months = 0
    var interestAccum = 0.0
    while (balance > 0.01 && months < 600) {
      val interest = balance * monthlyRate
      interestAccum += interest
      balance = (balance + interest - monthlyPayment).coerceAtLeast(0.0)
      months++
    }
    return CardPayoffProjection(
      utilizationPercent = utilization,
      monthsToPayoff = months,
      totalInterestCents = interestAccum.roundToLong(),
      isMinimumTooLow = false
    )
  }

  fun projectMilestoneFutureValue(
    savedCents: Long,
    monthlyContributionCents: Long,
    annualReturnPercent: Double,
    months: Int
  ): Long {
    if (months <= 0) return savedCents
    val monthlyRate = (annualReturnPercent.coerceAtLeast(0.0) / 100.0) / 12.0
    if (monthlyRate == 0.0) {
      return savedCents + monthlyContributionCents * months
    }
    val growth = (1.0 + monthlyRate).pow(months.toDouble())
    val fvPrincipal = savedCents * growth
    val fvSeries = monthlyContributionCents * ((growth - 1.0) / monthlyRate)
    return (fvPrincipal + fvSeries).roundToLong()
  }

  fun estimateMonthsToTarget(
    savedCents: Long,
    targetCents: Long,
    monthlyContributionCents: Long,
    annualReturnPercent: Double
  ): Int? {
    if (savedCents >= targetCents) return 0
    if (monthlyContributionCents <= 0L && annualReturnPercent <= 0.0) return null
    val monthlyRate = (annualReturnPercent.coerceAtLeast(0.0) / 100.0) / 12.0
    var balance = savedCents.toDouble()
    var months = 0
    while (balance < targetCents && months < 600) {
      balance = balance * (1.0 + monthlyRate) + monthlyContributionCents
      months++
    }
    return if (balance >= targetCents) months else null
  }

  fun evaluateBuyVsSave(
    item: FinanceWishlistItem,
    summary: CashFlowSummary
  ): BuyVsSaveVerdict {
    if (item.purchased) {
      return BuyVsSaveVerdict(BuyAffordabilityStatus.READY_NOW, 0L, 0, "Already marked purchased.")
    }
    val remaining = (item.priceCents - item.savedForGoalCents).coerceAtLeast(0L)
    val safeMonthly = max(item.monthlyInstallmentCents, summary.estimatedMonthlySurplusCents.coerceAtLeast(0L))
    val estMonths = if (remaining == 0L) 0 else if (safeMonthly > 0L) {
      ceil(remaining.toDouble() / safeMonthly.toDouble()).toInt().coerceAtLeast(1)
    } else 99

    val emergencyFloorOk = summary.totalLiquidCashCents - remaining >= (summary.emergencyTargetCents / 2L)
    return when {
      remaining == 0L && item.coolingOffDays > 0 -> BuyVsSaveVerdict(
        status = BuyAffordabilityStatus.COOLING_OFF,
        remainingToSaveCents = 0L,
        estimatedMonths = 0,
        explanation = "Goal funded — verify ${item.coolingOffDays}-day cooling-off check before buying."
      )
      remaining == 0L || (summary.estimatedMonthlySurplusCents > 0L && emergencyFloorOk && remaining <= summary.estimatedMonthlySurplusCents) ->
        BuyVsSaveVerdict(
          status = BuyAffordabilityStatus.READY_NOW,
          remainingToSaveCents = remaining,
          estimatedMonths = 0,
          explanation = "Fits cleanly within current surplus without breaching your reserve floor."
        )
      summary.estimatedMonthlySurplusCents <= 0L -> BuyVsSaveVerdict(
        status = BuyAffordabilityStatus.PAUSE_LOW_SURPLUS,
        remainingToSaveCents = remaining,
        estimatedMonths = estMonths,
        explanation = "Monthly surplus is tight or negative — prioritize bills and emergency buffer first."
      )
      else -> BuyVsSaveVerdict(
        status = BuyAffordabilityStatus.SAVE_PLAN,
        remainingToSaveCents = remaining,
        estimatedMonths = estMonths,
        explanation = "Set aside ~${formatCurrencyCents(max(1_000L, item.monthlyInstallmentCents.takeIf { it > 0L } ?: (remaining / max(1, estMonths))))}/mo (~$estMonths mo)."
      )
    }
  }

  fun auditHomeBankBacking(
    locations: List<MoneyLocation>,
    accounts: List<HomeBankAccount>,
    governanceRules: FinanceGovernanceRules
  ): HomeBankBackingAudit {
    val backedReal = locations.filter { it.countsTowardHomeBankBacking }.sumOf { it.balanceCents }
    val virtualAccounts = accounts.filter {
      it.accountType != HomeBankAccountType.TREASURY_BACKING && it.accountType != HomeBankAccountType.LOAN_ACCOUNT
    }
    val treasuryAccounts = accounts.filter { it.accountType == HomeBankAccountType.TREASURY_BACKING }
    val totalBacked = if (backedReal > 0L) backedReal else treasuryAccounts.sumOf { it.balanceCents }
    val liability = virtualAccounts.sumOf { it.balanceCents.coerceAtLeast(0L) }
    val holds = accounts.sumOf { it.pendingHoldCents.coerceAtLeast(0L) }
    val delta = totalBacked - liability
    return HomeBankBackingAudit(
      backedRealMoneyCents = totalBacked,
      virtualJarLiabilityCents = liability,
      pendingHoldsTotalCents = holds,
      backingDeltaCents = delta,
      treasuryFloorCents = governanceRules.homeBankTreasuryFloorCents,
      isFullyBacked = delta >= 0L,
      isAboveTreasuryFloor = (totalBacked - liability) >= governanceRules.homeBankTreasuryFloorCents ||
        (totalBacked >= governanceRules.homeBankTreasuryFloorCents && liability == 0L)
    )
  }

  fun computeAllowanceSplit(
    amountCents: Long,
    spendPercent: Int,
    savePercent: Int,
    givePercent: Int
  ): AllowanceSplitCents {
    if (amountCents <= 0L) return AllowanceSplitCents(0L, 0L, 0L)
    val sPct = spendPercent.coerceIn(0, 100)
    val svPct = savePercent.coerceIn(0, 100 - sPct)
    val gPct = min(givePercent.coerceAtLeast(0), 100 - sPct - svPct)
    val save = (amountCents * svPct) / 100L
    val give = (amountCents * gPct) / 100L
    val spend = amountCents - save - give
    return AllowanceSplitCents(spendCents = spend, saveCents = save, giveCents = give)
  }

  fun computeCappedMonthlySaveInterestCents(
    balanceCents: Long,
    apyPercent: Double,
    monthlyCapCents: Long,
    interestLocked: Boolean = false
  ): Long {
    if (interestLocked || balanceCents <= 0L || apyPercent <= 0.0) return 0L
    val rawInterest = ((balanceCents.toDouble() * (apyPercent / 100.0)) / 12.0).roundToLong().coerceAtLeast(0L)
    return if (monthlyCapCents > 0L) min(rawInterest, monthlyCapCents) else rawInterest
  }

  fun suggestCategoryForMerchant(
    descriptionOrMerchant: String,
    rules: List<MerchantCategoryRule>
  ): MerchantCategoryRule? {
    val normalized = descriptionOrMerchant.trim().lowercase(Locale.US)
    if (normalized.isBlank()) return null
    return rules.firstOrNull { rule ->
      val kw = rule.merchantKeyword.trim().lowercase(Locale.US)
      kw.isNotBlank() && normalized.contains(kw)
    }
  }

  fun findPossibleDuplicateTransaction(
    amountCents: Long,
    timestampMillis: Long,
    existingTxs: List<AccountTransaction>,
    windowMillis: Long = 24L * 60L * 60L * 1000L
  ): AccountTransaction? {
    if (amountCents <= 0L) return null
    return existingTxs.firstOrNull { tx ->
      tx.amountCents == amountCents &&
        kotlin.math.abs(tx.timestampMillis - timestampMillis) <= windowMillis
    }
  }
}
