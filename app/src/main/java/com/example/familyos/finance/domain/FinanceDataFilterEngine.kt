package com.example.familyos.finance.domain

import com.example.familyos.model.*

enum class FinanceTransactionSort(val label: String) {
  NEWEST_FIRST("Newest"),
  OLDEST_FIRST("Oldest"),
  HIGHEST_AMOUNT("Highest $"),
  LOWEST_AMOUNT("Lowest $")
}

data class FinanceTransactionFilter(
  val searchQuery: String = "",
  val direction: AccountTxDirection? = null,
  val category: AccountTxCategory? = null,
  val accountId: String? = null,
  val minAmountCents: Long? = null,
  val maxAmountCents: Long? = null,
  val sortOrder: FinanceTransactionSort = FinanceTransactionSort.NEWEST_FIRST
) {
  val isActive: Boolean
    get() = searchQuery.isNotBlank() ||
      direction != null ||
      category != null ||
      !accountId.isNullOrBlank() ||
      minAmountCents != null ||
      maxAmountCents != null
}

data class MoneyLocationAllocation(
  val type: MoneyLocationType,
  val totalCents: Long,
  val accountCount: Int,
  val sharePercent: Int
)

data class MoneyLocationsPortfolioSummary(
  val totalTrackedCents: Long,
  val liquidCashCents: Long,
  val investmentCents: Long,
  val homeBankBackedCents: Long,
  val weightedAnnualYieldPercent: Double,
  val allocations: List<MoneyLocationAllocation>
)

/**
 * Search, filter, sort, and money-location portfolio aggregation engine for EM Finance.
 */
object FinanceDataFilterEngine {

  fun filterAndSortTransactions(
    transactions: List<AccountTransaction>,
    filter: FinanceTransactionFilter,
    accountNameById: Map<String, String> = emptyMap()
  ): List<AccountTransaction> {
    val q = filter.searchQuery.trim().lowercase()
    val filtered = transactions.filter { tx ->
      if (filter.direction != null && tx.direction != filter.direction) return@filter false
      if (filter.category != null && tx.category != filter.category) return@filter false
      if (!filter.accountId.isNullOrBlank() && tx.accountId != filter.accountId && tx.counterpartyAccountId != filter.accountId) {
        return@filter false
      }
      if (filter.minAmountCents != null && tx.amountCents < filter.minAmountCents) return@filter false
      if (filter.maxAmountCents != null && tx.amountCents > filter.maxAmountCents) return@filter false
      if (q.isNotBlank()) {
        val acctName = accountNameById[tx.accountId].orEmpty().lowercase()
        val hay = "${tx.note} ${tx.category.label} ${tx.category.name} ${tx.direction.label} ${tx.createdByName} $acctName".lowercase()
        if (q !in hay) return@filter false
      }
      true
    }
    return when (filter.sortOrder) {
      FinanceTransactionSort.NEWEST_FIRST -> filtered.sortedByDescending { it.timestampMillis }
      FinanceTransactionSort.OLDEST_FIRST -> filtered.sortedBy { it.timestampMillis }
      FinanceTransactionSort.HIGHEST_AMOUNT -> filtered.sortedByDescending { it.amountCents }
      FinanceTransactionSort.LOWEST_AMOUNT -> filtered.sortedBy { it.amountCents }
    }
  }

  fun filterRecurringExpenses(
    expenses: List<RecurringExpense>,
    searchQuery: String = "",
    onlyUnpaid: Boolean = false,
    onlySubscriptions: Boolean = false,
    category: ExpenseCategory? = null
  ): List<RecurringExpense> {
    val q = searchQuery.trim().lowercase()
    return expenses
      .filter { bill ->
        if (onlyUnpaid && bill.paidThisMonth) return@filter false
        if (onlySubscriptions && !bill.isSubscription) return@filter false
        if (category != null && bill.category != category) return@filter false
        if (q.isNotBlank()) {
          val hay = "${bill.name} ${bill.category.label} ${bill.notes}".lowercase()
          if (q !in hay) return@filter false
        }
        true
      }
      .sortedWith(compareBy<RecurringExpense> { it.paidThisMonth }.thenBy { it.dueDayOfMonth })
  }

  fun summarizeMoneyLocations(locations: List<MoneyLocation>): MoneyLocationsPortfolioSummary {
    val total = locations.sumOf { it.balanceCents.coerceAtLeast(0L) }
    val liquid = locations.filter { it.type != MoneyLocationType.INVESTMENT }.sumOf { it.balanceCents.coerceAtLeast(0L) }
    val invest = locations.filter { it.type == MoneyLocationType.INVESTMENT }.sumOf { it.balanceCents.coerceAtLeast(0L) }
    val backed = locations.filter { it.countsTowardHomeBankBacking }.sumOf { it.balanceCents.coerceAtLeast(0L) }
    val weightedApy = if (total > 0L) {
      locations.sumOf { it.balanceCents.coerceAtLeast(0L) * it.annualYieldPercent.coerceAtLeast(0.0) } / total.toDouble()
    } else 0.0

    val denom = total.coerceAtLeast(1L).toDouble()
    val allocations = MoneyLocationType.entries.mapNotNull { type ->
      val group = locations.filter { it.type == type }
      if (group.isEmpty()) return@mapNotNull null
      val sum = group.sumOf { it.balanceCents.coerceAtLeast(0L) }
      MoneyLocationAllocation(
        type = type,
        totalCents = sum,
        accountCount = group.size,
        sharePercent = ((sum / denom) * 100.0).toInt().coerceIn(0, 100)
      )
    }.sortedByDescending { it.totalCents }

    return MoneyLocationsPortfolioSummary(
      totalTrackedCents = total,
      liquidCashCents = liquid,
      investmentCents = invest,
      homeBankBackedCents = backed,
      weightedAnnualYieldPercent = weightedApy,
      allocations = allocations
    )
  }
}
