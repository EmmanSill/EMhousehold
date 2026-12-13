package com.example.familyos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.CashFlowSummary
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.HouseholdPermissionsPolicy
import com.example.familyos.model.LibraryGrowthSummaryMetrics
import com.example.familyos.ui.delegates.FinanceHubTab
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.adaptiveForestAccent
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptivePlumAccent
import com.example.ui.theme.adaptiveSageAccent
import com.example.ui.theme.adaptiveSlateAccent
import com.example.ui.theme.adaptiveTerracottaAccent
import java.util.Locale

private data class AttentionAlertItem(
  val id: String,
  val label: String,
  val detail: String,
  val icon: ImageVector,
  val tint: Color,
  val onClick: () -> Unit
)

@Composable
fun HouseholdAttentionRadarStrip(
  pendingJoinRequestsCount: Int,
  canManageInvites: Boolean,
  overdueChoresCount: Int,
  expiringSoonCount: Int,
  overdueCheckInsCount: Int,
  dueMaintenanceCount: Int,
  bodyCareRefillCount: Int,
  overdueLentBooksCount: Int,
  onOpenHouseholdAdmin: () -> Unit,
  onOpenChores: () -> Unit,
  onOpenInventory: () -> Unit,
  onOpenRelationships: () -> Unit,
  onOpenMaintenance: () -> Unit,
  onOpenBodyCare: () -> Unit,
  onOpenLibraryGrowth: () -> Unit,
  financeAlertsCount: Int = 0,
  financeTopAlertTitle: String = "",
  pendingHomeBankTransfersCount: Int = 0,
  onOpenFinance: () -> Unit = {},
  onOpenHomeBank: () -> Unit = onOpenFinance,
  modifier: Modifier = Modifier
) {
  val terracotta = adaptiveTerracottaAccent()
  val honey = adaptiveHoneyAccent()
  val plum = adaptivePlumAccent()
  val sage = adaptiveSageAccent()
  val forest = adaptiveForestAccent()

  val alerts = remember(
    pendingJoinRequestsCount,
    canManageInvites,
    overdueChoresCount,
    expiringSoonCount,
    overdueCheckInsCount,
    dueMaintenanceCount,
    bodyCareRefillCount,
    overdueLentBooksCount,
    financeAlertsCount,
    financeTopAlertTitle,
    pendingHomeBankTransfersCount,
    terracotta,
    honey,
    plum,
    sage,
    forest
  ) {
    buildList {
      if (canManageInvites && pendingJoinRequestsCount > 0) {
        add(
          AttentionAlertItem(
            id = "attn_join_requests",
            label = "$pendingJoinRequestsCount Join Request${if (pendingJoinRequestsCount == 1) "" else "s"}",
            detail = "Review in Admin",
            icon = Icons.Filled.NotificationsActive,
            tint = terracotta,
            onClick = onOpenHouseholdAdmin
          )
        )
      }
      if (overdueChoresCount > 0) {
        add(
          AttentionAlertItem(
            id = "attn_overdue_chores",
            label = "$overdueChoresCount Overdue Chore${if (overdueChoresCount == 1) "" else "s"}",
            detail = "Open Chores",
            icon = Icons.Filled.TaskAlt,
            tint = terracotta,
            onClick = onOpenChores
          )
        )
      }
      if (expiringSoonCount > 0) {
        add(
          AttentionAlertItem(
            id = "attn_expiring_pantry",
            label = "$expiringSoonCount Expiring Soon",
            detail = "Check Pantry",
            icon = Icons.Filled.Eco,
            tint = honey,
            onClick = onOpenInventory
          )
        )
      }
      if (overdueCheckInsCount > 0) {
        add(
          AttentionAlertItem(
            id = "attn_overdue_checkins",
            label = "$overdueCheckInsCount Overdue Check-In${if (overdueCheckInsCount == 1) "" else "s"}",
            detail = "Care Hub",
            icon = Icons.Filled.Favorite,
            tint = plum,
            onClick = onOpenRelationships
          )
        )
      }
      if (dueMaintenanceCount > 0) {
        add(
          AttentionAlertItem(
            id = "attn_due_upkeep",
            label = "$dueMaintenanceCount Upkeep Task${if (dueMaintenanceCount == 1) "" else "s"}",
            detail = "Maintenance",
            icon = Icons.Filled.HomeRepairService,
            tint = honey,
            onClick = onOpenMaintenance
          )
        )
      }
      if (bodyCareRefillCount > 0) {
        add(
          AttentionAlertItem(
            id = "attn_body_care_refill",
            label = "$bodyCareRefillCount Care Refill${if (bodyCareRefillCount == 1) "" else "s"}",
            detail = "Body Care",
            icon = Icons.Filled.Spa,
            tint = plum,
            onClick = onOpenBodyCare
          )
        )
      }
      if (overdueLentBooksCount > 0) {
        add(
          AttentionAlertItem(
            id = "attn_overdue_books",
            label = "$overdueLentBooksCount Lent Book${if (overdueLentBooksCount == 1) "" else "s"} Due",
            detail = "Home Library",
            icon = Icons.AutoMirrored.Filled.MenuBook,
            tint = sage,
            onClick = onOpenLibraryGrowth
          )
        )
      }
      if (pendingHomeBankTransfersCount > 0) {
        add(
          AttentionAlertItem(
            id = "attn_home_bank_transfers",
            label = "$pendingHomeBankTransfersCount Home Bank Request${if (pendingHomeBankTransfersCount == 1) "" else "s"}",
            detail = "Approve Jars",
            icon = Icons.Filled.AccountBalance,
            tint = forest,
            onClick = onOpenHomeBank
          )
        )
      }
      if (financeAlertsCount > 0) {
        add(
          AttentionAlertItem(
            id = "attn_finance_alerts",
            label = financeTopAlertTitle.ifBlank {
              "$financeAlertsCount Finance Alert${if (financeAlertsCount == 1) "" else "s"}"
            },
            detail = if (financeAlertsCount > 1) "+${financeAlertsCount - 1} more in Finance" else "Open Finance Hub",
            icon = Icons.Filled.AccountBalanceWallet,
            tint = honey,
            onClick = onOpenFinance
          )
        )
      }
    }
  }

  if (alerts.isEmpty()) return

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("dashboard_attention_radar"),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Icon(
        imageVector = Icons.Filled.WarningAmber,
        contentDescription = null,
        tint = honey,
        modifier = Modifier.size(16.dp)
      )
      Text(
        text = "Needs Attention (${alerts.size})",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      items(alerts, key = { it.id }) { item ->
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = item.tint.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, item.tint.copy(alpha = 0.35f)),
          modifier = Modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = item.onClick)
            .testTag(item.id)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Box(
              modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(item.tint.copy(alpha = 0.20f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = item.tint,
                modifier = Modifier.size(16.dp)
              )
            }
            Column {
              Text(
                text = item.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
              )
              Text(
                text = item.detail,
                style = MaterialTheme.typography.labelSmall,
                color = item.tint,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HouseholdFinancePulseCard(
  summary: CashFlowSummary,
  currencyCode: String = "USD",
  homeBankTotalJarsCents: Long = 0L,
  pendingHomeBankTransfersCount: Int = 0,
  onOpenFinanceTab: (FinanceHubTab) -> Unit,
  modifier: Modifier = Modifier
) {
  val forestAccent = adaptiveForestAccent()
  val sageAccent = adaptiveSageAccent()
  val honeyAccent = adaptiveHoneyAccent()
  val terracottaAccent = adaptiveTerracottaAccent()
  val slateAccent = adaptiveSlateAccent()
  val surplusPositive = summary.estimatedMonthlySurplusCents >= 0L
  val healthToneColor = when {
    summary.healthScore >= 75 -> forestAccent
    summary.healthScore >= 50 -> honeyAccent
    else -> terracottaAccent
  }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
      .clip(RoundedCornerShape(22.dp))
      .clickable { onOpenFinanceTab(FinanceHubTab.OVERVIEW) }
      .testTag("dashboard_finance_pulse_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface
    )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(forestAccent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Filled.AccountBalanceWallet,
              contentDescription = null,
              tint = forestAccent,
              modifier = Modifier.size(20.dp)
            )
          }
          Column {
            Text(
              text = "Finance & Home Bank",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = buildString {
                append("Net tracked ")
                append(FinanceCalculationEngine.formatCurrencyCents(summary.totalNetTrackedCents, currencyCode))
                if (homeBankTotalJarsCents > 0L) {
                  append(" • Jars ")
                  append(FinanceCalculationEngine.formatCurrencyCents(homeBankTotalJarsCents, currencyCode))
                }
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(999.dp),
          color = healthToneColor.copy(alpha = 0.15f),
          border = BorderStroke(1.dp, healthToneColor.copy(alpha = 0.35f))
        ) {
          Text(
            text = "Health ${summary.healthScore}/100",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = healthToneColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FinancePulseMetricTile(
          label = "Liquid Cash",
          value = FinanceCalculationEngine.formatCurrencyCents(summary.totalLiquidCashCents, currencyCode),
          accent = forestAccent,
          modifier = Modifier.weight(1f)
        )
        FinancePulseMetricTile(
          label = "Monthly Surplus",
          value = FinanceCalculationEngine.formatCurrencyCents(summary.estimatedMonthlySurplusCents, currencyCode),
          accent = if (surplusPositive) sageAccent else terracottaAccent,
          modifier = Modifier.weight(1f)
        )
        FinancePulseMetricTile(
          label = "Runway",
          value = String.format(Locale.US, "%.1f mo", summary.emergencyRunwayMonths),
          accent = slateAccent,
          modifier = Modifier.weight(1f)
        )
      }

      if (summary.unpaidBillsRemainingThisMonthCents > 0L || pendingHomeBankTransfersCount > 0) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = honeyAccent.copy(alpha = 0.12f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = buildString {
                if (summary.unpaidBillsRemainingThisMonthCents > 0L) {
                  append("Bills left: ")
                  append(FinanceCalculationEngine.formatCurrencyCents(summary.unpaidBillsRemainingThisMonthCents, currencyCode))
                }
                if (pendingHomeBankTransfersCount > 0) {
                  if (isNotEmpty()) append(" • ")
                  append("$pendingHomeBankTransfersCount Home Bank approval${if (pendingHomeBankTransfersCount == 1) "" else "s"}")
                }
              },
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = honeyAccent,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = "Open Finance Hub",
              tint = honeyAccent,
              modifier = Modifier.size(16.dp)
            )
          }
        }
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FinanceQuickJumpChip(
          label = "Cash Flow",
          icon = Icons.Filled.AccountBalanceWallet,
          tint = forestAccent,
          testTag = "dash_finance_jump_cashflow",
          onClick = { onOpenFinanceTab(FinanceHubTab.CASH_FLOW) }
        )
        FinanceQuickJumpChip(
          label = "12-Mo Forecast",
          icon = Icons.AutoMirrored.Filled.TrendingUp,
          tint = slateAccent,
          testTag = "dash_finance_jump_forecast",
          onClick = { onOpenFinanceTab(FinanceHubTab.BUDGET_FORECAST) }
        )
        FinanceQuickJumpChip(
          label = "Bills & Cards",
          icon = Icons.AutoMirrored.Filled.ReceiptLong,
          tint = honeyAccent,
          testTag = "dash_finance_jump_bills",
          onClick = { onOpenFinanceTab(FinanceHubTab.BILLS_CARDS) }
        )
        FinanceQuickJumpChip(
          label = "Home Bank",
          icon = Icons.Filled.Savings,
          tint = sageAccent,
          testTag = "dash_finance_jump_homebank",
          onClick = { onOpenFinanceTab(FinanceHubTab.HOME_BANK) }
        )
        FinanceQuickJumpChip(
          label = "Wealth & Eco",
          icon = Icons.AutoMirrored.Filled.TrendingUp,
          tint = forestAccent,
          testTag = "dash_finance_jump_wealtheco",
          onClick = { onOpenFinanceTab(FinanceHubTab.WEALTH_ECO) }
        )
      }
    }
  }
}

@Composable
private fun FinancePulseMetricTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall.copy(
          fontFamily = FrauncesFontFamily,
          fontWeight = FontWeight.Bold
        ),
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun FinanceQuickJumpChip(
  label: String,
  icon: ImageVector,
  tint: Color,
  testTag: String,
  onClick: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = tint.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, tint.copy(alpha = 0.30f)),
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .heightIn(min = 42.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .testTag(testTag)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(15.dp)
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1
      )
    }
  }
}

@Composable
fun HouseholdLibraryGrowthSpotlightCard(
  metrics: LibraryGrowthSummaryMetrics,
  onOpenLibraryGrowth: () -> Unit,
  modifier: Modifier = Modifier
) {
  val sageAccent = adaptiveSageAccent()
  val honeyAccent = adaptiveHoneyAccent()
  val plumAccent = adaptivePlumAccent()
  val terracottaAccent = adaptiveTerracottaAccent()

  Card(
    modifier = modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = onOpenLibraryGrowth)
      .testTag("overview_library_growth_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface
    )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(sageAccent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.MenuBook,
              contentDescription = null,
              tint = sageAccent,
              modifier = Modifier.size(21.dp)
            )
          }
          Column {
            Text(
              text = "Home Library & Growth",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "${metrics.totalBooksCount} books • ${metrics.totalStudyAreasCount} study areas • ${metrics.totalReflectionNotesCount} notes",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        if (metrics.topStreakDays > 0) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = honeyAccent.copy(alpha = 0.16f)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
              Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = "Study streak",
                tint = honeyAccent,
                modifier = Modifier.size(14.dp)
              )
              Text(
                text = "${metrics.topStreakDays}d",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = honeyAccent
              )
            }
          }
        } else {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Open Library & Growth",
            tint = MaterialTheme.colorScheme.primary
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        SpotlightMetricPill(
          label = "Reading",
          value = "${metrics.activeReadingCount}",
          accent = sageAccent,
          modifier = Modifier.weight(1f)
        )
        SpotlightMetricPill(
          label = "Goals",
          value = "${metrics.activeGrowthGoalsCount}",
          accent = plumAccent,
          modifier = Modifier.weight(1f)
        )
        SpotlightMetricPill(
          label = "7d Focus",
          value = "${metrics.weeklyStudyMinutesTotal}m",
          accent = honeyAccent,
          modifier = Modifier.weight(1f)
        )
      }

      if (metrics.overdueLentBooksCount > 0) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = terracottaAccent.copy(alpha = 0.12f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = "${metrics.overdueLentBooksCount} lent book${if (metrics.overdueLentBooksCount == 1) "" else "s"} past due date — tap to manage lending.",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = terracottaAccent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun SpotlightMetricPill(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        color = accent,
        maxLines = 1
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
fun HouseholdSpacesSnapshotSection(
  permissionsPolicy: HouseholdPermissionsPolicy,
  actorGovernance: ActorGovernanceContext,
  wardrobeItemCount: Int,
  wardrobeWashCount: Int,
  bodyCareRoutineCount: Int,
  bodyCareRefillCount: Int,
  openWishlistCount: Int,
  upcomingEvents: List<FamilyCalendarEvent>,
  onOpenWardrobe: () -> Unit,
  onOpenBodyCare: () -> Unit,
  onOpenWishlists: () -> Unit,
  onOpenCalendar: () -> Unit,
  modifier: Modifier = Modifier
) {
  val slateAccent = adaptiveSlateAccent()
  val plumAccent = adaptivePlumAccent()
  val honeyAccent = adaptiveHoneyAccent()
  val sageAccent = adaptiveSageAccent()

  val canSeeWardrobe = permissionsPolicy.isSpaceEnabled(GovernanceSpace.WARDROBE) &&
    actorGovernance.canView(GovernanceSpace.WARDROBE)
  val canSeeBodyCare = permissionsPolicy.isSpaceEnabled(GovernanceSpace.BODY_CARE) &&
    actorGovernance.canView(GovernanceSpace.BODY_CARE)
  val canSeeWishlists = permissionsPolicy.isSpaceEnabled(GovernanceSpace.WISHLISTS) &&
    actorGovernance.canView(GovernanceSpace.WISHLISTS)

  val cards = buildList<@Composable (Modifier) -> Unit> {
    if (canSeeWardrobe) {
      add { m ->
        SpaceMiniSnapshotCard(
          title = "Wardrobe",
          primaryStat = "$wardrobeItemCount items",
          secondaryStat = if (wardrobeWashCount > 0) "$wardrobeWashCount in laundry" else "Closet ready",
          icon = Icons.Filled.Checkroom,
          tint = slateAccent,
          onClick = onOpenWardrobe,
          modifier = m.testTag("dash_space_snapshot_wardrobe")
        )
      }
    }
    if (canSeeBodyCare) {
      add { m ->
        SpaceMiniSnapshotCard(
          title = "Body Care",
          primaryStat = "$bodyCareRoutineCount routines",
          secondaryStat = if (bodyCareRefillCount > 0) "$bodyCareRefillCount refill alert${if (bodyCareRefillCount == 1) "" else "s"}" else "Products stocked",
          icon = Icons.Filled.Spa,
          tint = plumAccent,
          onClick = onOpenBodyCare,
          modifier = m.testTag("dash_space_snapshot_body_care")
        )
      }
    }
    if (canSeeWishlists) {
      add { m ->
        SpaceMiniSnapshotCard(
          title = "Wishlists",
          primaryStat = "$openWishlistCount wishes",
          secondaryStat = "Shared & personal picks",
          icon = Icons.Filled.CardGiftcard,
          tint = honeyAccent,
          onClick = onOpenWishlists,
          modifier = m.testTag("dash_space_snapshot_wishlists")
        )
      }
    }
    add { m ->
      val nextEvent = upcomingEvents.firstOrNull()
      SpaceMiniSnapshotCard(
        title = "Calendar",
        primaryStat = if (upcomingEvents.isEmpty()) "No upcoming" else "${upcomingEvents.size} upcoming",
        secondaryStat = nextEvent?.let { "${it.title} • ${if (it.allDay) "All day" else it.startTime}" } ?: "Plan family moments",
        icon = Icons.Filled.CalendarMonth,
        tint = sageAccent,
        onClick = onOpenCalendar,
        modifier = m.testTag("dash_space_snapshot_calendar")
      )
    }
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    SanctuarySectionHeader(
      title = "Home Spaces Snapshot",
      subtitle = "Quick status across your active family spaces"
    )
    cards.chunked(2).forEach { rowCards ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        rowCards.forEach { renderCard ->
          renderCard(Modifier.weight(1f))
        }
        if (rowCards.size == 1) {
          Spacer(modifier = Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun SpaceMiniSnapshotCard(
  title: String,
  primaryStat: String,
  secondaryStat: String,
  icon: ImageVector,
  tint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier
      .heightIn(min = 104.dp)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface
    )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Box(
          modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.18f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(17.dp)
          )
        }
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      Text(
        text = primaryStat,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = secondaryStat,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
fun HouseholdGovernanceRulesCard(
  permissionsPolicy: HouseholdPermissionsPolicy,
  actorGovernance: ActorGovernanceContext,
  onOpenHouseholdAdmin: () -> Unit,
  modifier: Modifier = Modifier
) {
  val pinnedRules = remember(permissionsPolicy.houseRules) {
    val pinned = permissionsPolicy.houseRules.filter { it.pinned }
    if (pinned.isNotEmpty()) pinned.take(3) else permissionsPolicy.houseRules.take(2)
  }
  val quietHours = permissionsPolicy.quietHours
  val enabledSpaceCount = permissionsPolicy.effectiveEnabledSpaces().size

  // Show for everyone if rules or quiet hours exist, or for Admins as a quick governance anchor
  if (pinnedRules.isEmpty() && !quietHours.enabled && !actorGovernance.isAdmin) return

  val plumAccent = adaptivePlumAccent()
  val sageAccent = adaptiveSageAccent()

  Card(
    modifier = modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = onOpenHouseholdAdmin)
      .testTag("dashboard_house_rules_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface
    )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(plumAccent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Filled.Gavel,
              contentDescription = null,
              tint = plumAccent,
              modifier = Modifier.size(18.dp)
            )
          }
          Column {
            Text(
              text = "House Rules & Quiet Hours",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "$enabledSpaceCount of ${GovernanceSpace.entries.size} spaces active",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        TextButton(
          onClick = onOpenHouseholdAdmin,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("btn_dashboard_manage_house_rules")
        ) {
          Text(
            text = if (actorGovernance.canManageHouseRulesAndSpaces()) "Manage" else "Hub",
            fontWeight = FontWeight.Bold
          )
        }
      }

      if (quietHours.enabled) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = sageAccent.copy(alpha = 0.13f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Bedtime,
              contentDescription = null,
              tint = sageAccent,
              modifier = Modifier.size(16.dp)
            )
            Text(
              text = "Quiet Hours: ${quietHours.startTime} – ${quietHours.endTime}" +
                if (quietHours.allowUrgentOnly) " • Urgent alerts only" else " • All alerts silenced",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }

      if (pinnedRules.isEmpty()) {
        Text(
          text = "Pin shared household agreements, screen routines, or quiet-time expectations in the Admin Command Center.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          pinnedRules.forEach { rule ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.PushPin,
                  contentDescription = null,
                  tint = if (rule.pinned) plumAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(15.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = rule.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  if (rule.description.isNotBlank()) {
                    Text(
                      text = rule.description,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
                SemanticStatusPill(
                  text = rule.category.shortLabel,
                  tone = StatusPillTone.INFO
                )
              }
            }
          }
        }
      }
    }
  }
}
