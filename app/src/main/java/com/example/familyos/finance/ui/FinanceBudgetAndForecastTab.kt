package com.example.familyos.finance.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.finance.domain.BudgetAndSinkingFundsReport
import com.example.familyos.finance.domain.FinanceForecastResult
import com.example.familyos.finance.domain.ForecastMonthPoint
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseAllergy
import kotlin.math.max
import kotlin.math.min

/**
 * Upgraded EM Finance workspace combining:
 * 1. Interactive 12-Month Cash Flow & Net Worth Forecast chart + monthly table
 * 2. Live Category Budget Allocation (bridging Kitchen Food Budget & Gift Reserve)
 * 3. Sinking Funds & Irregular Reserve Planner
 */
@Composable
fun FinanceBudgetAndForecastTabContent(
  currencyCode: String,
  forecast: FinanceForecastResult,
  budgetReport: BudgetAndSinkingFundsReport,
  hideBalances: Boolean,
  onOpenFoodBudget: () -> Unit,
  onAddBill: () -> Unit,
  onAddMilestone: () -> Unit
) {
  val fmt = { cents: Long ->
    if (hideBalances) "••••" else FinanceCalculationEngine.formatCurrencyCents(cents, currencyCode)
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("finance_budget_forecast_tab"),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // 1. 12-Month Cash Flow & Net Worth Forecast
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              Icons.AutoMirrored.Filled.TrendingUp,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary
            )
            Column {
              Text(
                "12-Month Cash Flow Forecast",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              Text(
                "Includes APR payoff decay, savings APY & linked budgets",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          ForecastMetricTile(
            label = "12-Mo Net Worth",
            value = fmt(forecast.ending12MonthNetWorthCents),
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
          )
          ForecastMetricTile(
            label = "Projected Change",
            value = (if (forecast.netWorthDeltaCents >= 0L && !hideBalances) "+" else "") +
              fmt(forecast.netWorthDeltaCents),
            accent = if (forecast.netWorthDeltaCents >= 0L) MintPrimary else RoseAllergy,
            modifier = Modifier.weight(1f)
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          ForecastMetricTile(
            label = "Lowest Cash Floor",
            value = fmt(forecast.lowestLiquidCashCents),
            accent = if (forecast.lowestLiquidCashCents >= 0L) MintPrimary else RoseAllergy,
            modifier = Modifier.weight(1f)
          )
          ForecastMetricTile(
            label = "Projected Annual Yield",
            value = fmt(forecast.projectedAnnualInterestSavedOrEarnedCents),
            accent = AmberAlert,
            modifier = Modifier.weight(1f)
          )
        }

        if (forecast.months.isNotEmpty() && !hideBalances) {
          TwelveMonthForecastLineChart(
            months = forecast.months,
            modifier = Modifier
              .fillMaxWidth()
              .height(168.dp)
              .testTag("finance_forecast_chart")
          )
        }

        // Scrollable month-by-month horizon cards
        if (forecast.months.isNotEmpty()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            forecast.months.forEach { pt ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                  Text(
                    pt.monthLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                  )
                  Text(
                    fmt(pt.endingNetWorthCents),
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = FrauncesFontFamily,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    "Flow: ${if (pt.netCashFlowCents >= 0L && !hideBalances) "+" else ""}${fmt(pt.netCashFlowCents)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (pt.netCashFlowCents >= 0L) MintPrimary else RoseAllergy
                  )
                }
              }
            }
          }
        }
      }
    }

    // 2. Category Budgets (Linked with Kitchen Food Budget & Gift Reserve)
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Filled.PieChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
              Text(
                "Monthly Category Budgets",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              Text(
                "Planned ${fmt(budgetReport.totalPlannedMonthlyBudgetCents)} • Spent ${fmt(budgetReport.totalActualSpentThisMonthCents)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          FilledTonalButton(
            onClick = onOpenFoodBudget,
            modifier = Modifier.testTag("finance_budget_open_kitchen_btn")
          ) {
            Icon(Icons.Filled.Restaurant, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Food")
          }
        }

        if (budgetReport.categories.isEmpty()) {
          Text(
            "Add recurring bills or set your Kitchen Food Budget to see live monthly category envelopes.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          FilledTonalButton(onClick = onAddBill) {
            Text("Add Recurring Bill")
          }
        } else {
          budgetReport.categories.forEach { row ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    row.category.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    "${row.sourceLabel} • ${row.shareOfOutflowPercent}% of budget",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Text(
                  "${fmt(row.actualSpentThisMonthCents)} / ${fmt(row.plannedMonthlyCents)}",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = if (row.isOverBudget) RoseAllergy else MaterialTheme.colorScheme.onSurface
                )
              }
              LinearProgressIndicator(
                progress = { row.progressFraction.coerceIn(0f, 1f) },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(7.dp)
                  .clip(RoundedCornerShape(999.dp)),
                color = if (row.isOverBudget) RoseAllergy else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
              )
            }
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            "Unallocated Monthly Buffer",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            fmt(budgetReport.unallocatedMonthlyBufferCents),
            style = MaterialTheme.typography.titleSmall,
            fontFamily = FrauncesFontFamily,
            fontWeight = FontWeight.Bold,
            color = if (budgetReport.unallocatedMonthlyBufferCents >= 0L) MintPrimary else RoseAllergy
          )
        }
      }
    }

    // 3. Sinking Funds & Irregular Reserve Planner
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Filled.Savings, contentDescription = null, tint = MintPrimary)
            Column {
              Text(
                "Sinking Funds & Reserves",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              Text(
                "Monthly accrual: ${fmt(budgetReport.totalMonthlySinkingCommitmentCents)}/mo",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          FilledTonalButton(onClick = onAddMilestone) {
            Icon(Icons.Filled.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add")
          }
        }

        if (budgetReport.sinkingFunds.isEmpty()) {
          Text(
            "Create a savings milestone or Buy-vs-Save goal to automatically track sinking fund accruals here.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          budgetReport.sinkingFunds.forEach { sf ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      sf.title,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      "${sf.sourceType} • +${fmt(sf.monthlyAllocationCents)}/mo" +
                        (sf.estimatedMonthsRemaining?.let { " • ~${it}m left" } ?: ""),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                  Text(
                    "${sf.progressPercent}%",
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = FrauncesFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MintPrimary
                  )
                }
                LinearProgressIndicator(
                  progress = { (sf.progressPercent / 100f).coerceIn(0f, 1f) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                  color = MintPrimary,
                  trackColor = MaterialTheme.colorScheme.surface
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ForecastMetricTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = accent.copy(alpha = 0.08f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Text(
        label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Text(
        value,
        style = MaterialTheme.typography.titleMedium,
        fontFamily = FrauncesFontFamily,
        fontWeight = FontWeight.Bold,
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun TwelveMonthForecastLineChart(
  months: List<ForecastMonthPoint>,
  modifier: Modifier = Modifier
) {
  val primaryLineColor = MaterialTheme.colorScheme.primary
  val liquidLineColor = MintPrimary
  val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

  Canvas(modifier = modifier) {
    if (months.size < 2) return@Canvas
    val padLeft = 10.dp.toPx()
    val padRight = 10.dp.toPx()
    val padTop = 12.dp.toPx()
    val padBottom = 12.dp.toPx()
    val plotW = (size.width - padLeft - padRight).coerceAtLeast(1f)
    val plotH = (size.height - padTop - padBottom).coerceAtLeast(1f)

    val allVals = months.flatMap { listOf(it.endingNetWorthCents, it.endingLiquidCashCents) }
    val rawMin = allVals.minOrNull() ?: 0L
    val rawMax = allVals.maxOrNull() ?: 100L
    val minVal = min(rawMin, 0L).toFloat()
    val maxVal = max(rawMax.toFloat(), minVal + 1000f)
    val span = (maxVal - minVal).coerceAtLeast(1f)

    // Subtle horizontal grid lines
    for (step in 0..3) {
      val y = padTop + plotH * (step / 3f)
      drawLine(
        color = gridColor,
        start = Offset(padLeft, y),
        end = Offset(padLeft + plotW, y),
        strokeWidth = 1.dp.toPx()
      )
    }

    fun xFor(idx: Int): Float = padLeft + (idx.toFloat() / (months.size - 1).toFloat()) * plotW
    fun yFor(cents: Long): Float = padTop + plotH * (1f - ((cents.toFloat() - minVal) / span))

    val netWorthPath = Path()
    val areaPath = Path()
    val liquidPath = Path()

    months.forEachIndexed { idx, pt ->
      val x = xFor(idx)
      val yNet = yFor(pt.endingNetWorthCents)
      val yLiq = yFor(pt.endingLiquidCashCents)
      if (idx == 0) {
        netWorthPath.moveTo(x, yNet)
        areaPath.moveTo(x, padTop + plotH)
        areaPath.lineTo(x, yNet)
        liquidPath.moveTo(x, yLiq)
      } else {
        netWorthPath.lineTo(x, yNet)
        areaPath.lineTo(x, yNet)
        liquidPath.lineTo(x, yLiq)
      }
      if (idx == months.lastIndex) {
        areaPath.lineTo(x, padTop + plotH)
        areaPath.close()
      }
    }

    drawPath(
      path = areaPath,
      brush = Brush.verticalGradient(
        colors = listOf(primaryLineColor.copy(alpha = 0.24f), Color.Transparent),
        startY = padTop,
        endY = padTop + plotH
      )
    )
    drawPath(
      path = liquidPath,
      color = liquidLineColor,
      style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
      path = netWorthPath,
      color = primaryLineColor,
      style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    months.forEachIndexed { idx, pt ->
      if (idx == 0 || idx == months.lastIndex || idx % 3 == 0) {
        drawCircle(
          color = primaryLineColor,
          radius = 3.5.dp.toPx(),
          center = Offset(xFor(idx), yFor(pt.endingNetWorthCents))
        )
      }
    }
  }
}
