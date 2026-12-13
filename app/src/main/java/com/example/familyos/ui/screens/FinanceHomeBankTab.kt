package com.example.familyos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.domain.HomeBankBackingAudit
import com.example.familyos.model.*
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseAllergy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinanceHomeBankTabContent(
  currencyCode: String,
  backingAudit: HomeBankBackingAudit,
  accounts: List<HomeBankAccount>,
  transferRequests: List<HomeBankTransferRequest>,
  transactions: List<HomeBankTransaction>,
  rules: List<HomeBankRule>,
  activeAccessMember: FinanceAccessMember,
  pocketMoneyAnalytics: com.example.familyos.finance.domain.PocketMoneyAnalyticsReport? = null,
  onAddJar: () -> Unit,
  onEditJar: (HomeBankAccount) -> Unit,
  onRequestTransfer: (HomeBankAccount) -> Unit,
  onDirectCreditJar: (HomeBankAccount) -> Unit,
  onMarkPaid: (HomeBankTransferRequest) -> Unit,
  onSettleOrCancel: (HomeBankTransferRequest, TransferRequestStatus) -> Unit,
  onAddRule: () -> Unit,
  onDeleteRule: (HomeBankRule) -> Unit,
  onRunAllowancesNow: () -> Unit,
  onApplyInterestNow: () -> Unit,
  onOpenChoreConversion: () -> Unit
) {
  val dateFmt = SimpleDateFormat("MMM d, h:mm a", Locale.US)

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    pocketMoneyAnalytics?.let { report ->
      com.example.familyos.finance.ui.PocketMoneyAnalyticsCard(
        analytics = report,
        currencyCode = currencyCode
      )
    }

    // 1. Treasury Backing Reconciliation Card
    Card(
      modifier = Modifier.fillMaxWidth().testTag("homebank_treasury_card"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(
        containerColor = if (backingAudit.isFullyBacked) MaterialTheme.colorScheme.surface else RoseAllergy.copy(alpha = 0.08f)
      ),
      border = BorderStroke(
        1.dp,
        if (backingAudit.isFullyBacked) MintPrimary.copy(alpha = 0.45f) else RoseAllergy.copy(alpha = 0.6f)
      )
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
              imageVector = if (backingAudit.isFullyBacked) Icons.Filled.AccountBalance else Icons.Filled.WarningAmber,
              contentDescription = null,
              tint = if (backingAudit.isFullyBacked) MintPrimary else RoseAllergy
            )
            Text("Treasury Backing & Solvency", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = (if (backingAudit.isFullyBacked) MintPrimary else RoseAllergy).copy(alpha = 0.14f)
          ) {
            Text(
              text = if (backingAudit.isFullyBacked) "100% Backed" else "Underfunded",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (backingAudit.isFullyBacked) MintPrimary else RoseAllergy,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Column {
            Text("Real Backed Funds", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              text = if (activeAccessMember.hideHouseholdBankBalances) "••••" else FinanceCalculationEngine.formatCurrencyCents(backingAudit.backedRealMoneyCents, currencyCode),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Virtual Jars Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              text = FinanceCalculationEngine.formatCurrencyCents(backingAudit.virtualJarLiabilityCents, currencyCode),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
          }
          Column(horizontalAlignment = Alignment.End) {
            Text("Pending Holds", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              text = FinanceCalculationEngine.formatCurrencyCents(backingAudit.pendingHoldsTotalCents, currencyCode),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = if (backingAudit.pendingHoldsTotalCents > 0L) AmberAlert else MaterialTheme.colorScheme.onSurface
            )
          }
        }
        if (!backingAudit.isAboveTreasuryFloor) {
          Text(
            text = "Reserve delta below treasury floor (${FinanceCalculationEngine.formatCurrencyCents(backingAudit.treasuryFloorCents, currencyCode)}). Flag a checking/savings location as Home Bank backing.",
            style = MaterialTheme.typography.labelSmall,
            color = AmberAlert
          )
        }
      }
    }

    // 2. Pending Two-Phase Transfer Approvals
    val activeRequests = transferRequests.filter {
      it.status == TransferRequestStatus.PENDING_REAL_ACTION || it.status == TransferRequestStatus.MARKED_PAID
    }
    Card(
      modifier = Modifier.fillMaxWidth().testTag("homebank_approvals_card"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Two-Phase Transfer Approvals (${activeRequests.size} open)",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
        if (activeRequests.isEmpty()) {
          Text(
            text = "No pending withdrawals or parent purchases. Any jar request places an immediate hold until settled.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          activeRequests.forEach { req ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(req.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                      "${req.requesterName} • ${req.requestType.label} • ${req.payoutMethod.label}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                  Text(
                    FinanceCalculationEngine.formatCurrencyCents(req.amountCents, currencyCode),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                  )
                }
                Text(
                  text = "Status: ${req.status.label}",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (req.status == TransferRequestStatus.MARKED_PAID) MintPrimary else AmberAlert,
                  fontWeight = FontWeight.SemiBold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  if (req.status == TransferRequestStatus.PENDING_REAL_ACTION && activeAccessMember.canApproveTransfers) {
                    FilledTonalButton(
                      onClick = { onMarkPaid(req) },
                      modifier = Modifier.heightIn(min = 48.dp).testTag("hb_mark_paid_${req.id}")
                    ) {
                      Icon(Icons.Filled.Paid, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Mark Paid")
                    }
                  }
                  if (activeAccessMember.canApproveTransfers) {
                    Button(
                      onClick = { onSettleOrCancel(req, TransferRequestStatus.SETTLED) },
                      modifier = Modifier.heightIn(min = 48.dp).testTag("hb_settle_${req.id}")
                    ) {
                      Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Settle Ledger")
                    }
                    OutlinedButton(
                      onClick = { onSettleOrCancel(req, TransferRequestStatus.DECLINED) },
                      modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                      Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Decline")
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // 3. Family Home Bank Jars
    Card(
      modifier = Modifier.fillMaxWidth().testTag("homebank_jars_card"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Member Spend / Save / Give Jars", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          if (activeAccessMember.canManageHomeBank) {
            FilledTonalButton(
              onClick = onAddJar,
              modifier = Modifier.heightIn(min = 48.dp).testTag("homebank_add_jar_btn")
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("New Jar")
            }
          }
        }
        if (accounts.isEmpty()) {
          Text(
            "No jars yet. Create Spend, Save, and Give jars for kids or shared family goals.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          accounts.forEach { acc ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
              modifier = Modifier.fillMaxWidth().testTag("homebank_jar_row_${acc.id}")
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      Text(acc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      if (acc.isLocked) {
                        Icon(Icons.Filled.Lock, contentDescription = "Locked jar", modifier = Modifier.size(14.dp), tint = AmberAlert)
                      }
                    }
                    Text("${acc.ownerName} • ${acc.accountType.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    Text(
                      FinanceCalculationEngine.formatCurrencyCents(acc.balanceCents, currencyCode),
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary
                    )
                    if (acc.pendingHoldCents > 0L) {
                      Text(
                        "Avail: ${FinanceCalculationEngine.formatCurrencyCents(acc.availableBalanceCents, currencyCode)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberAlert
                      )
                    }
                  }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  OutlinedButton(
                    onClick = { onRequestTransfer(acc) },
                    modifier = Modifier.heightIn(min = 48.dp)
                  ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Transfer")
                  }
                  if (activeAccessMember.canManageHomeBank) {
                    FilledTonalButton(
                      onClick = { onDirectCreditJar(acc) },
                      modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                      Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Credit")
                    }
                    IconButton(onClick = { onEditJar(acc) }, modifier = Modifier.size(48.dp)) {
                      Icon(Icons.Filled.Edit, contentDescription = "Edit jar")
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // 4. Allowance Splits, Monthly Save APY & Chore Point Redemption
    Card(
      modifier = Modifier.fillMaxWidth().testTag("homebank_automation_card"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Allowance Splits, APY & Chore Rewards", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          if (activeAccessMember.canManageHomeBank) {
            IconButton(onClick = onAddRule, modifier = Modifier.size(48.dp)) {
              Icon(Icons.Filled.Add, contentDescription = "Add allowance rule")
            }
          }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          FilledTonalButton(
            onClick = onRunAllowancesNow,
            enabled = activeAccessMember.canManageHomeBank,
            modifier = Modifier.heightIn(min = 48.dp).testTag("homebank_run_allowance_btn")
          ) {
            Icon(Icons.Filled.Savings, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Run Allowance Splits")
          }
          FilledTonalButton(
            onClick = onApplyInterestNow,
            enabled = activeAccessMember.canManageHomeBank,
            modifier = Modifier.heightIn(min = 48.dp).testTag("homebank_apply_apy_btn")
          ) {
            Icon(Icons.Filled.Percent, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Post Save APY")
          }
          OutlinedButton(
            onClick = onOpenChoreConversion,
            enabled = activeAccessMember.canManageHomeBank || activeAccessMember.canApproveTransfers,
            modifier = Modifier.heightIn(min = 48.dp).testTag("homebank_convert_chores_btn")
          ) {
            Icon(Icons.Filled.Stars, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Chore Pts -> Cash")
          }
        }
        if (rules.isNotEmpty()) {
          HorizontalDivider()
          rules.forEach { rule ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${rule.title} • ${rule.targetMemberName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(
                  if (rule.ruleType == HomeBankRuleType.ALLOWANCE_SPLIT) {
                    "${FinanceCalculationEngine.formatCurrencyCents(rule.amountCents, currencyCode)} (${rule.spendPercent}%/${rule.savePercent}%/${rule.givePercent}%)"
                  } else {
                    "${rule.centsPerChorePoint}¢ per chore/routine point"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              if (activeAccessMember.canManageHomeBank) {
                IconButton(onClick = { onDeleteRule(rule) }, modifier = Modifier.size(48.dp)) {
                  Icon(Icons.Filled.Close, contentDescription = "Delete rule")
                }
              }
            }
          }
        }
      }
    }

    // 5. Immutable Append-Only Home Bank Ledger
    Card(
      modifier = Modifier.fillMaxWidth().testTag("homebank_ledger_card"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Immutable Home Bank Ledger (Last ${transactions.take(12).size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (transactions.isEmpty()) {
          Text("No ledger entries recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          transactions.take(12).forEach { tx ->
            val isCredit = tx.direction == HomeBankTxDirection.CREDIT
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${tx.memberName}: ${tx.category.label}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(
                  "${tx.note.ifBlank { "Home Bank entry" }} • ${dateFmt.format(Date(tx.createdAtMillis))}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Text(
                text = (if (isCredit) "+" else "-") + FinanceCalculationEngine.formatCurrencyCents(tx.amountCents, currencyCode),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (isCredit) MintPrimary else RoseAllergy
              )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
          }
        }
      }
    }
  }
}
