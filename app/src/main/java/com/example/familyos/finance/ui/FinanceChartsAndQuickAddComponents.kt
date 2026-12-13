package com.example.familyos.finance.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.CashFlowSummary
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.domain.HomeBankBackingAudit
import com.example.familyos.finance.domain.FinanceAlertSeverity
import com.example.familyos.finance.domain.FinanceTransactionFilter
import com.example.familyos.finance.domain.FinanceTransactionSort
import com.example.familyos.finance.domain.HouseholdFinanceAlert
import com.example.familyos.finance.domain.MoneyLocationsPortfolioSummary
import com.example.familyos.finance.domain.PocketMoneyAnalyticsReport
import com.example.familyos.model.*
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseAllergy

data class SavingsGoalChartEntry(
  val title: String,
  val savedCents: Long,
  val targetCents: Long,
  val isMilestone: Boolean
) {
  val fraction: Float
    get() = if (targetCents > 0L) (savedCents.toFloat() / targetCents.toFloat()).coerceIn(0f, 1f) else 1f
}

/**
 * Interactive Savings Goal Progress Chart comparing saved vs. target progress across
 * Milestones and Buy-vs-Save goals.
 */
@Composable
fun SavingsGoalProgressChart(
  milestones: List<CoupleMilestone>,
  buyItems: List<FinanceWishlistItem>,
  currencyCode: String,
  modifier: Modifier = Modifier
) {
  val entries = buildList {
    milestones.take(4).forEach {
      add(SavingsGoalChartEntry(it.title, it.savedSoFarCents, it.targetAmountCents, isMilestone = true))
    }
    buyItems.filter { !it.purchased }.take(4).forEach {
      add(SavingsGoalChartEntry(it.title, it.savedForGoalCents, it.priceCents, isMilestone = false))
    }
  }
  if (entries.isEmpty()) return

  val primaryBar = MaterialTheme.colorScheme.primary
  val secondaryBar = MintPrimary
  val trackColor = MaterialTheme.colorScheme.surfaceVariant

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("finance_savings_goal_progress_chart"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(Icons.Filled.Savings, contentDescription = null, tint = MintPrimary)
        Column {
          Text("Savings Goal Progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            "Milestones & Buy-vs-Save funding velocity",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      entries.forEach { entry ->
        val pct = (entry.fraction * 100f).toInt()
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = entry.title,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = "${FinanceCalculationEngine.formatCurrencyCents(entry.savedCents, currencyCode)} / ${FinanceCalculationEngine.formatCurrencyCents(entry.targetCents, currencyCode)} ($pct%)",
              style = MaterialTheme.typography.labelSmall,
              fontFamily = FrauncesFontFamily,
              fontWeight = FontWeight.Bold,
              color = if (entry.isMilestone) primaryBar else secondaryBar
            )
          }
          Canvas(
            modifier = Modifier
              .fillMaxWidth()
              .height(10.dp)
          ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = trackColor, size = size, cornerRadius = radius)
            val fillW = (size.width * entry.fraction).coerceIn(0f, size.width)
            if (fillW > 0f) {
              drawRoundRect(
                color = if (entry.isMilestone) primaryBar else secondaryBar,
                topLeft = Offset.Zero,
                size = Size(fillW, size.height),
                cornerRadius = radius
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Household Finance Alert strip showing high credit utilization, bills due within 7 days,
 * emergency runway warnings, and Home Bank backing alerts.
 */
@Composable
fun FinanceAlertsBannerCard(
  alerts: List<HouseholdFinanceAlert>,
  onAlertAction: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  if (alerts.isEmpty()) return
  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("finance_alerts_banner"),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    alerts.take(4).forEach { alert ->
      val accent = when (alert.severity) {
        FinanceAlertSeverity.CRITICAL -> RoseAllergy
        FinanceAlertSeverity.WARNING -> AmberAlert
        FinanceAlertSeverity.INFO -> MaterialTheme.colorScheme.primary
      }
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onAlertAction(alert.actionTabKey) }
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = if (alert.severity == FinanceAlertSeverity.INFO) Icons.Filled.NotificationsActive else Icons.Filled.WarningAmber,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp)
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              alert.title,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = accent
            )
            Text(
              alert.detail,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }
  }
}

/**
 * Multi-criteria filter & sort bar for the Accounts & Ledger transaction history.
 */
@Composable
fun FinanceTransactionFilterBar(
  filter: FinanceTransactionFilter,
  totalMatches: Int,
  onUpdateFilter: ((FinanceTransactionFilter) -> FinanceTransactionFilter) -> Unit,
  onReset: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("finance_tx_filter_bar"),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    OutlinedTextField(
      value = filter.searchQuery,
      onValueChange = { q -> onUpdateFilter { it.copy(searchQuery = q) } },
      modifier = Modifier
        .fillMaxWidth()
        .testTag("finance_tx_search_input"),
      singleLine = true,
      placeholder = { Text("Search transactions, notes, or accounts...") },
      leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
      trailingIcon = {
        if (filter.isActive) {
          IconButton(onClick = onReset, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.Clear, contentDescription = "Reset transaction filters")
          }
        }
      }
    )

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      FilterChip(
        selected = filter.direction == null,
        onClick = { onUpdateFilter { it.copy(direction = null) } },
        label = { Text("All ($totalMatches)") }
      )
      AccountTxDirection.entries.forEach { dir ->
        FilterChip(
          selected = filter.direction == dir,
          onClick = { onUpdateFilter { it.copy(direction = if (it.direction == dir) null else dir) } },
          label = { Text(dir.label) }
        )
      }
      FinanceTransactionSort.entries.forEach { sort ->
        FilterChip(
          selected = filter.sortOrder == sort,
          onClick = { onUpdateFilter { it.copy(sortOrder = sort) } },
          label = { Text("Sort: ${sort.label}") }
        )
      }
    }
  }
}

/**
 * Money Locations portfolio breakdown card showing Liquid vs. Investment vs. Home Bank Backed cash
 * and weighted annual yield.
 */
@Composable
fun MoneyLocationsAllocationCard(
  portfolio: MoneyLocationsPortfolioSummary,
  currencyCode: String,
  hideBalances: Boolean,
  modifier: Modifier = Modifier
) {
  if (portfolio.allocations.isEmpty()) return
  val fmt = { c: Long -> if (hideBalances) "••••" else FinanceCalculationEngine.formatCurrencyCents(c, currencyCode) }
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("Money Locations Portfolio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
          "Avg Yield ${"%.2f".format(portfolio.weightedAnnualYieldPercent)}% APY",
          style = MaterialTheme.typography.labelSmall,
          color = MintPrimary,
          fontWeight = FontWeight.SemiBold
        )
      }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        portfolio.allocations.forEach { alloc ->
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
          ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
              Text(alloc.type.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                "${fmt(alloc.totalCents)} (${alloc.sharePercent}%)",
                style = MaterialTheme.typography.labelLarge,
                fontFamily = FrauncesFontFamily,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Home Bank Pocket Money & Personal Tithe/Give Ratio analytics card.
 */
@Composable
fun PocketMoneyAnalyticsCard(
  analytics: PocketMoneyAnalyticsReport,
  currencyCode: String,
  modifier: Modifier = Modifier
) {
  if (analytics.totalJarsCents <= 0L) return
  val fmt = { c: Long -> FinanceCalculationEngine.formatCurrencyCents(c, currencyCode) }
  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("finance_pocket_money_analytics_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(Icons.Filled.VolunteerActivism, contentDescription = null, tint = MintPrimary)
        Column {
          Text("Spend • Save • Give Ratio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text(
            "Est. annual Save Jar interest: ${fmt(analytics.projectedAnnualInterestCents)}/yr",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        RatioPill("Spend ${analytics.spendPercent}%", fmt(analytics.totalSpendJarsCents), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        RatioPill("Save ${analytics.savePercent}%", fmt(analytics.totalSaveJarsCents), MintPrimary, Modifier.weight(1f))
        RatioPill("Give ${analytics.giveTithePercent}%", fmt(analytics.totalGiveJarsCents), AmberAlert, Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun RatioPill(label: String, amount: String, accent: Color, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = accent.copy(alpha = 0.1f)
  ) {
    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
      Text(amount, style = MaterialTheme.typography.labelMedium, fontFamily = FrauncesFontFamily, fontWeight = FontWeight.Bold)
    }
  }
}

/**
 * 1-tap Quick Add action sheet inside Finance Hub for logging transactions, bills,
 * cards, goals, or scanning a receipt.
 */
@Composable
fun FinanceQuickAddDialog(
  onDismiss: () -> Unit,
  onLogTransaction: () -> Unit,
  onAddBill: () -> Unit,
  onAddCreditCard: () -> Unit,
  onAddMilestone: () -> Unit,
  onAddBuyGoal: () -> Unit,
  onOpenReceiptScanner: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("finance_quick_add_dialog"),
    title = {
      Column {
        Text("Quick Add to Finance", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
          "Jump straight into any ledger, bill, goal, or AI receipt scan",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("finance_quick_add_sheet"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        QuickAddRow(Icons.AutoMirrored.Filled.ReceiptLong, "Log Account Transaction", "Deposit, withdrawal, transfer, or card payment") {
          onDismiss(); onLogTransaction()
        }
        QuickAddRow(Icons.Filled.AddCircle, "Add Recurring Bill / Subscription", "Track monthly due day and AutoPay status") {
          onDismiss(); onAddBill()
        }
        QuickAddRow(Icons.Filled.CreditCard, "Add Credit Card Account", "Track APR, credit utilization & payoff months") {
          onDismiss(); onAddCreditCard()
        }
        QuickAddRow(Icons.Filled.Flag, "Create Savings Milestone", "Emergency fund, car, home, or education target") {
          onDismiss(); onAddMilestone()
        }
        QuickAddRow(Icons.Filled.AccountBalanceWallet, "Add Buy-vs-Save Goal", "Check affordability before purchasing") {
          onDismiss(); onAddBuyGoal()
        }
        QuickAddRow(Icons.Filled.DocumentScanner, "Scan Receipt with Gemini AI", "Auto-extract merchant, total & category") {
          onDismiss(); onOpenReceiptScanner()
        }
      }
    },
    confirmButton = {
      OutlinedButton(onClick = onDismiss) {
        Text("Close")
      }
    }
  )
}

@Composable
private fun QuickAddRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

/**
 * In-hub Financial Summary & Continuity Print Dialog bridging directly into FamilyOS Print Center.
 */
@Composable
fun FinancialSummaryPrintDialog(
  summary: CashFlowSummary,
  backingAudit: HomeBankBackingAudit,
  currencyCode: String,
  onDismiss: () -> Unit,
  onLaunchPrintCenter: () -> Unit
) {
  val fmt = { c: Long -> FinanceCalculationEngine.formatCurrencyCents(c, currencyCode) }
  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("finance_print_dialog"),
    title = {
      Column {
        Text("Financial Continuity Print Kit", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
          "3 print-ready sheets (Color & Ink-Saver A4 / US Letter)",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Included Household Sheets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("1. Financial Continuity Kit — Net Worth (${fmt(summary.totalNetTrackedCents)}), Accounts & Runway", style = MaterialTheme.typography.bodySmall)
            Text("2. Bills, Subscriptions & Credit Cards — Monthly bills (${fmt(summary.monthlyRecurringBillsCents)}) & card APRs", style = MaterialTheme.typography.bodySmall)
            Text("3. Family Home Bank Ledger — Jars (${fmt(backingAudit.virtualJarLiabilityCents)}) vs. Real Backing (${fmt(backingAudit.backedRealMoneyCents)})", style = MaterialTheme.typography.bodySmall)
          }
        }
        Text(
          "Personal Private Vault items are automatically excluded from printed household kits unless toggled in Print Center.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
    confirmButton = {
      Button(
        onClick = { onDismiss(); onLaunchPrintCenter() },
        modifier = Modifier.testTag("finance_print_confirm_btn")
      ) {
        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Open Print Kit")
      }
    }
  )
}
