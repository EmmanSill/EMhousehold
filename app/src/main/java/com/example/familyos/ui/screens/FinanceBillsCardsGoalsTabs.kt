package com.example.familyos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.familyos.domain.BuyAffordabilityStatus
import com.example.familyos.domain.CashFlowSummary
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.model.*
import com.example.familyos.ui.delegates.BuyVsSaveQueueRow
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseAllergy
import java.util.Locale
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinanceBillsAndCardsTabContent(
  currencyCode: String,
  summary: CashFlowSummary,
  expenses: List<RecurringExpense>,
  creditCards: List<CreditCardAccount>,
  canEdit: Boolean,
  onAddExpense: () -> Unit,
  onEditExpense: (RecurringExpense) -> Unit,
  onToggleExpensePaid: (RecurringExpense) -> Unit,
  onAddCard: () -> Unit,
  onEditCard: (CreditCardAccount) -> Unit,
  onPayCard: (CreditCardAccount) -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // 1. Recurring Bills & Subscriptions
    Card(
      modifier = Modifier.fillMaxWidth().testTag("finance_bills_card"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Recurring Bills & Subscriptions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
              "Monthly ${FinanceCalculationEngine.formatCurrencyCents(summary.monthlyRecurringBillsCents, currencyCode)} • Unpaid ${FinanceCalculationEngine.formatCurrencyCents(summary.unpaidBillsRemainingThisMonthCents, currencyCode)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          if (canEdit) {
            FilledTonalButton(onClick = onAddExpense, modifier = Modifier.heightIn(min = 48.dp).testTag("finance_add_bill_btn")) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Bill")
            }
          }
        }
        if (expenses.isEmpty()) {
          Text("No recurring bills or subscriptions tracked yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          expenses.forEach { bill ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                IconButton(
                  onClick = { onToggleExpensePaid(bill) },
                  enabled = canEdit,
                  modifier = Modifier.size(48.dp).testTag("finance_bill_toggle_${bill.id}")
                ) {
                  Icon(
                    imageVector = if (bill.paidThisMonth) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = if (bill.paidThisMonth) "Mark unpaid" else "Mark paid",
                    tint = if (bill.paidThisMonth) MintPrimary else MaterialTheme.colorScheme.primary
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = bill.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (bill.paidThisMonth) TextDecoration.LineThrough else TextDecoration.None
                  )
                  FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                      "Due day ${bill.dueDayOfMonth} • ${bill.ownershipScope.label}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (bill.isSubscription) {
                      Text("Sub", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    if (bill.isAutoPay) {
                      Text("Auto", style = MaterialTheme.typography.labelSmall, color = MintPrimary, fontWeight = FontWeight.Bold)
                    }
                  }
                }
                Text(
                  FinanceCalculationEngine.formatCurrencyCents(bill.amountCents, currencyCode),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold
                )
                if (canEdit) {
                  IconButton(onClick = { onEditExpense(bill) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit bill")
                  }
                }
              }
            }
          }
        }
      }
    }

    // 2. Credit Cards & APR Payoff Simulator
    Card(
      modifier = Modifier.fillMaxWidth().testTag("finance_cards_section"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Credit Cards & Payoff Simulator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
              "Total Debt ${FinanceCalculationEngine.formatCurrencyCents(summary.totalCreditCardDebtCents, currencyCode)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          if (canEdit) {
            FilledTonalButton(onClick = onAddCard, modifier = Modifier.heightIn(min = 48.dp).testTag("finance_add_card_btn")) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Card")
            }
          }
        }

        if (creditCards.isEmpty()) {
          Text("No credit cards tracked. Add one to monitor utilization and simulate APR interest savings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          creditCards.forEach { card ->
            var extraMonthlyCents by remember(card.id) { mutableLongStateOf(0L) }
            val basePayoff = remember(card) { FinanceCalculationEngine.projectCreditCardPayoff(card) }
            val basePayment = max(card.plannedMonthlyPaymentCents, card.minimumPaymentCents)
            val simPayoff = remember(card, extraMonthlyCents) {
              FinanceCalculationEngine.projectCreditCardPayoff(card, basePayment + extraMonthlyCents)
            }
            val utilFraction = (basePayoff.utilizationPercent / 100.0).toFloat().coerceIn(0f, 1f)
            val utilColor = when {
              basePayoff.utilizationPercent >= 50.0 -> RoseAllergy
              basePayoff.utilizationPercent >= 30.0 -> AmberAlert
              else -> MintPrimary
            }

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.CreditCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                      Text(card.nickname, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      Text("${card.issuer.ifBlank { "Card" }} • ${String.format(Locale.US, "%.2f", card.aprPercent)}% APR • Due ${card.dueDayOfMonth}th", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                  Text(
                    FinanceCalculationEngine.formatCurrencyCents(card.statementBalanceCents, currencyCode),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (card.statementBalanceCents > 0L) RoseAllergy else MintPrimary
                  )
                }

                LinearProgressIndicator(
                  progress = { utilFraction },
                  modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                  color = utilColor
                )
                Text(
                  text = "Utilization: ${String.format(Locale.US, "%.1f", basePayoff.utilizationPercent)}% of ${FinanceCalculationEngine.formatCurrencyCents(card.creditLimitCents, currencyCode)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = utilColor,
                  fontWeight = FontWeight.SemiBold
                )

                if (card.statementBalanceCents > 0L) {
                  val simLabel = if (simPayoff.isMinimumTooLow) {
                    "Payment too low to cover interest — raise monthly payment."
                  } else {
                    "Payoff in ${simPayoff.monthsToPayoff} mo • Total interest ${FinanceCalculationEngine.formatCurrencyCents(simPayoff.totalInterestCents, currencyCode)}"
                  }
                  Text(simLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)

                  if (!basePayoff.isMinimumTooLow && extraMonthlyCents > 0L && basePayoff.totalInterestCents > simPayoff.totalInterestCents) {
                    val savedInterest = basePayoff.totalInterestCents - simPayoff.totalInterestCents
                    val savedMonths = (basePayoff.monthsToPayoff - simPayoff.monthsToPayoff).coerceAtLeast(0)
                    Text(
                      "Simulator (+${FinanceCalculationEngine.formatCurrencyCents(extraMonthlyCents, currencyCode)}/mo): saves ${FinanceCalculationEngine.formatCurrencyCents(savedInterest, currencyCode)} interest & $savedMonths mo",
                      style = MaterialTheme.typography.labelSmall,
                      color = MintPrimary,
                      fontWeight = FontWeight.Bold
                    )
                  }
                  Text(
                    "Extra Monthly Payment Simulator: +${FinanceCalculationEngine.formatCurrencyCents(extraMonthlyCents, currencyCode)}/mo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Slider(
                    value = (extraMonthlyCents / 100f),
                    onValueChange = { extraMonthlyCents = ((it / 25f).toLong() * 25L * 100L).coerceIn(0L, 100_000L) },
                    valueRange = 0f..500f
                  )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  if (canEdit && card.statementBalanceCents > 0L) {
                    FilledTonalButton(onClick = { onPayCard(card) }, modifier = Modifier.heightIn(min = 48.dp)) {
                      Icon(Icons.Filled.Paid, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Pay Card")
                    }
                  }
                  if (canEdit) {
                    OutlinedButton(onClick = { onEditCard(card) }, modifier = Modifier.heightIn(min = 48.dp)) {
                      Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Edit")
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinanceGoalsAndBuyTabContent(
  currencyCode: String,
  buyQueue: List<BuyVsSaveQueueRow>,
  milestones: List<CoupleMilestone>,
  canEdit: Boolean,
  onAddWishlistItem: () -> Unit,
  onEditWishlistItem: (FinanceWishlistItem) -> Unit,
  onFundWishlistItem: (FinanceWishlistItem) -> Unit,
  onToggleWishlistPurchased: (FinanceWishlistItem) -> Unit,
  onAddMilestone: () -> Unit,
  onEditMilestone: (CoupleMilestone) -> Unit,
  onContributeMilestone: (CoupleMilestone) -> Unit,
  spaceWishlistItems: List<WishlistItem> = emptyList(),
  onImportSpaceWishlistItem: (WishlistItem) -> Unit = {},
  onLinkMilestoneToHouseholdGoal: (CoupleMilestone) -> Unit = {}
) {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // 0. Savings Goal Progress Comparison Chart
    com.example.familyos.finance.ui.SavingsGoalProgressChart(
      milestones = milestones,
      buyItems = buyQueue.map { it.item },
      currencyCode = currencyCode
    )

    // 0b. Cross-Module Space Wishlist Import Strip
    val linkedIds = buyQueue.map { it.item.linkedFamilyWishlistId }.filter { it.isNotBlank() }.toSet()
    val importableWishlists = spaceWishlistItems.filter { !it.purchased && it.id !in linkedIds }.take(3)
    if (canEdit && importableWishlists.isNotEmpty()) {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Import from FamilyOS Space Wishlists", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          importableWishlists.forEach { wItem ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(wItem.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                Text("${wItem.space.title} • ${wItem.priority.displayName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              FilledTonalButton(
                onClick = { onImportSpaceWishlistItem(wItem) },
                modifier = Modifier.heightIn(min = 48.dp)
              ) {
                Text("Evaluate")
              }
            }
          }
        }
      }
    }

    // 1. Buy-vs-Save Priority Queue
    Card(
      modifier = Modifier.fillMaxWidth().testTag("finance_buy_queue_card"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Buy-vs-Save Priority Queue", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Evaluated against live monthly surplus & reserve floor", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          if (canEdit) {
            FilledTonalButton(onClick = onAddWishlistItem, modifier = Modifier.heightIn(min = 48.dp).testTag("finance_add_buy_item_btn")) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Goal")
            }
          }
        }

        if (buyQueue.isEmpty()) {
          Text("No Buy-vs-Save goals yet. Import any Space Wishlist item or add a planned purchase.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          buyQueue.forEach { row ->
            val item = row.item
            val verdict = row.verdict
            val badgeColor = when (verdict.status) {
              BuyAffordabilityStatus.READY_NOW -> MintPrimary
              BuyAffordabilityStatus.COOLING_OFF -> AmberAlert
              BuyAffordabilityStatus.SAVE_PLAN -> MaterialTheme.colorScheme.primary
              BuyAffordabilityStatus.PAUSE_LOW_SURPLUS -> RoseAllergy
            }
            val pct = if (item.priceCents > 0L) (item.savedForGoalCents.toFloat() / item.priceCents.toFloat()).coerceIn(0f, 1f) else 1f

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      item.title,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      textDecoration = if (item.purchased) TextDecoration.LineThrough else TextDecoration.None
                    )
                    Text("${item.category} • ${item.priority.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  Surface(shape = RoundedCornerShape(8.dp), color = badgeColor.copy(alpha = 0.14f)) {
                    Text(
                      verdict.status.label,
                      style = MaterialTheme.typography.labelSmall,
                      color = badgeColor,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                  }
                }
                LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)), color = badgeColor)
                Text(
                  "Saved ${FinanceCalculationEngine.formatCurrencyCents(item.savedForGoalCents, currencyCode)} of ${FinanceCalculationEngine.formatCurrencyCents(item.priceCents, currencyCode)} • ${verdict.explanation}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (canEdit) {
                  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!item.purchased) {
                      FilledTonalButton(onClick = { onFundWishlistItem(item) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.Paid, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Fund")
                      }
                    }
                    OutlinedButton(onClick = { onToggleWishlistPurchased(item) }, modifier = Modifier.heightIn(min = 48.dp)) {
                      Icon(Icons.Filled.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text(if (item.purchased) "Reopen" else "Bought")
                    }
                    IconButton(onClick = { onEditWishlistItem(item) }, modifier = Modifier.size(48.dp)) {
                      Icon(Icons.Filled.Edit, contentDescription = "Edit goal")
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // 2. Long-Term Milestones & Compounding Wealth Trajectory
    Card(
      modifier = Modifier.fillMaxWidth().testTag("finance_milestones_card"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Long-Term Milestones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Compounding 1y / 5y projections & ETA months", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          if (canEdit) {
            FilledTonalButton(onClick = onAddMilestone, modifier = Modifier.heightIn(min = 48.dp).testTag("finance_add_milestone_btn")) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Milestone")
            }
          }
        }

        if (milestones.isEmpty()) {
          Text("No long-term milestones yet. Add Emergency Fund, Home, Vehicle, or Investment targets.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          milestones.forEach { m ->
            val pct = if (m.targetAmountCents > 0L) (m.savedSoFarCents.toFloat() / m.targetAmountCents.toFloat()).coerceIn(0f, 1f) else 1f
            val eta = FinanceCalculationEngine.estimateMonthsToTarget(m.savedSoFarCents, m.targetAmountCents, m.monthlyContributionCents, m.expectedAnnualReturnPercent)
            val fv1y = FinanceCalculationEngine.projectMilestoneFutureValue(m.savedSoFarCents, m.monthlyContributionCents, m.expectedAnnualReturnPercent, 12)
            val fv5y = FinanceCalculationEngine.projectMilestoneFutureValue(m.savedSoFarCents, m.monthlyContributionCents, m.expectedAnnualReturnPercent, 60)

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  if (m.visionImageUri.isNotBlank()) {
                    AsyncImage(
                      model = m.visionImageUri,
                      contentDescription = "${m.title} vision photo",
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp))
                    )
                  } else {
                    Icon(Icons.Filled.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(m.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${m.type.label} • ${m.expectedAnnualReturnPercent}%/yr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  Text(
                    "${(pct * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MintPrimary
                  )
                }
                LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)), color = MintPrimary)
                Text(
                  "Saved ${FinanceCalculationEngine.formatCurrencyCents(m.savedSoFarCents, currencyCode)} / ${FinanceCalculationEngine.formatCurrencyCents(m.targetAmountCents, currencyCode)} • ${eta?.let { "ETA $it mo" } ?: "Add monthly deposit"}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                  "Trajectory: 1y ${FinanceCalculationEngine.formatCurrencyCents(fv1y, currencyCode)} • 5y ${FinanceCalculationEngine.formatCurrencyCents(fv5y, currencyCode)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold
                )
                if (canEdit) {
                  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { onContributeMilestone(m) }, modifier = Modifier.heightIn(min = 48.dp)) {
                      Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Contribute")
                    }
                    OutlinedButton(onClick = { onEditMilestone(m) }, modifier = Modifier.heightIn(min = 48.dp)) {
                      Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Edit")
                    }
                    OutlinedButton(
                      onClick = { onLinkMilestoneToHouseholdGoal(m) },
                      modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                      Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Sync to Goals")
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
