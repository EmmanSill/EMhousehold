package com.example.familyos.finance.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.finance.domain.DebtRunwayGaugeData
import com.example.familyos.finance.domain.FinanceDashboardChartsState
import com.example.familyos.finance.domain.ForecastMonthPoint
import com.example.familyos.finance.domain.IncomeVsOutflowBarData
import com.example.familyos.finance.domain.PocketMoneyAnalyticsReport
import com.example.familyos.finance.domain.SpendingSlice
import com.example.familyos.domain.HomeBankBackingAudit
import com.example.familyos.model.FinanceScope
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseAllergy
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private val ChartPalette = listOf(
  Color(0xFF4F46E5), // Royal Indigo
  Color(0xFF10B981), // Emerald Mint
  Color(0xFFF59E0B), // Warm Amber
  Color(0xFFEC4899), // Rose Coral
  Color(0xFF0EA5E9), // Sky Cyan
  Color(0xFF8B5CF6)  // Soft Violet
)

private fun formatCompactCurrency(cents: Long, currencyCode: String, hideBalances: Boolean): String {
  if (hideBalances) return "••••"
  val absDollars = abs(cents) / 100.0
  val sign = if (cents < 0L) "-" else ""
  val symbol = if (currencyCode.equals("USD", ignoreCase = true)) "$" else "$currencyCode "
  return when {
    absDollars >= 1_000_000.0 -> "${sign}${symbol}${String.format(Locale.US, "%.1fM", absDollars / 1_000_000.0)}"
    absDollars >= 10_000.0 -> "${sign}${symbol}${String.format(Locale.US, "%.1fk", absDollars / 1_000.0)}"
    absDollars >= 1_000.0 -> "${sign}${symbol}${String.format(Locale.US, "%.1fk", absDollars / 1_000.0)}"
    else -> FinanceCalculationEngine.formatCurrencyCents(cents, currencyCode)
  }
}

@Composable
fun FinanceDashboardChartsSection(
  chartsState: FinanceDashboardChartsState,
  activeScope: FinanceScope,
  currencyCode: String,
  hideBalances: Boolean,
  onNavigateTabKey: (String) -> Unit,
  onOpenForesight: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier.fillMaxWidth().testTag("finance_dashboard_charts_section"),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // 1. Cash Flow & Net Worth Trend Line
    CashFlowAndNetWorthTrendCard(
      months = chartsState.trendMonths,
      currencyCode = currencyCode,
      hideBalances = hideBalances,
      onOpenForesight = onOpenForesight
    )

    // 2. Spending Breakdown Donut Chart
    SpendingBreakdownDonutCard(
      slices = chartsState.spendingSlices,
      currencyCode = currencyCode,
      hideBalances = hideBalances,
      onNavigateTabKey = onNavigateTabKey
    )

    // 3. Income vs. Bills & Savings Grouped Bar Chart
    IncomeVsBillsSavingsBarCard(
      data = chartsState.incomeVsOutflow,
      currencyCode = currencyCode,
      hideBalances = hideBalances
    )

    // 4. Debt Payoff & Emergency Runway Visual Gauges
    DebtAndRunwayGaugesCard(
      gauges = chartsState.gauges,
      currencyCode = currencyCode,
      hideBalances = hideBalances,
      onOpenBillsCards = { onNavigateTabKey("BILLS_CARDS") }
    )

    // 5. Home Bank Spend / Save / Give Jar Chart (Family Shared Scope)
    if (activeScope == FinanceScope.FAMILY_SHARED) {
      HomeBankJarChartCard(
        pocketMoney = chartsState.pocketMoney,
        backingAudit = chartsState.backingAudit,
        currencyCode = currencyCode,
        hideBalances = hideBalances,
        onOpenHomeBank = { onNavigateTabKey("HOME_BANK") }
      )
    }
  }
}

@Composable
fun CashFlowAndNetWorthTrendCard(
  months: List<ForecastMonthPoint>,
  currencyCode: String,
  hideBalances: Boolean,
  onOpenForesight: () -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  var showLiquidOverlay by remember { mutableStateOf(true) }
  var selectedIndex by remember(months.size) { mutableIntStateOf((months.lastIndex).coerceAtLeast(0)) }
  var animateIn by remember { mutableStateOf(false) }
  LaunchedEffect(months.size) { animateIn = true }
  val sweepProgress by animateFloatAsState(
    targetValue = if (animateIn) 1f else 0f,
    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
    label = "trend_sweep"
  )

  val selectedPoint = months.getOrNull(selectedIndex.coerceIn(0, (months.lastIndex).coerceAtLeast(0)))

  Card(
    modifier = modifier.fillMaxWidth().testTag("finance_chart_trend_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = cs.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f)
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
            contentDescription = null,
            tint = cs.primary
          )
          Column {
            Text(
              text = "Cash Flow & Net Worth Trend",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "12-month trajectory • tap or slide chart to inspect",
              style = MaterialTheme.typography.labelSmall,
              color = cs.onSurfaceVariant
            )
          }
        }
        TextButton(
          onClick = onOpenForesight,
          modifier = Modifier.heightIn(min = 48.dp).testTag("finance_chart_open_foresight_btn")
        ) {
          Text("5Y Foresight")
          Spacer(Modifier.width(4.dp))
          Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
        }
      }

      if (months.isEmpty()) {
        Text(
          text = "Add accounts, paychecks, or bills to unlock your 12-month cash flow & net worth curve.",
          style = MaterialTheme.typography.bodySmall,
          color = cs.onSurfaceVariant
        )
      } else {
        // Active scrub tooltip bar
        if (selectedPoint != null) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = cs.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(
                  text = selectedPoint.monthLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = cs.primary,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = if (hideBalances) "Net Worth ••••" else "Net ${FinanceCalculationEngine.formatCurrencyCents(selectedPoint.endingNetWorthCents, currencyCode)}",
                  style = MaterialTheme.typography.titleSmall,
                  fontFamily = FrauncesFontFamily,
                  fontWeight = FontWeight.Bold
                )
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Liquid Cash", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                Text(
                  text = formatCompactCurrency(selectedPoint.endingLiquidCashCents, currencyCode, hideBalances),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MintPrimary
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                Text("Monthly Flow", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                val prefix = if (selectedPoint.netCashFlowCents >= 0L) "+" else ""
                Text(
                  text = if (hideBalances) "••••" else "$prefix${formatCompactCurrency(selectedPoint.netCashFlowCents, currencyCode, false)}",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = if (selectedPoint.netCashFlowCents >= 0L) MintPrimary else RoseAllergy
                )
              }
            }
          }
        }

        val netWorthColor = cs.primary
        val liquidColor = MintPrimary
        val gridColor = cs.outlineVariant.copy(alpha = 0.45f)
        val dotFill = cs.surface

        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .semantics {
              contentDescription = "Interactive 12-month cash flow and net worth trend line chart"
            }
            .pointerInput(months.size) {
              detectTapGestures { offset ->
                if (months.size > 1) {
                  val padX = 16.dp.toPx()
                  val chartW = (size.width - padX * 2f).coerceAtLeast(1f)
                  val frac = ((offset.x - padX) / chartW).coerceIn(0f, 1f)
                  selectedIndex = (frac * months.lastIndex).roundToInt().coerceIn(0, months.lastIndex)
                }
              }
            }
            .pointerInput(months.size) {
              detectHorizontalDragGestures { change, _ ->
                if (months.size > 1) {
                  val padX = 16.dp.toPx()
                  val chartW = (size.width - padX * 2f).coerceAtLeast(1f)
                  val frac = ((change.position.x - padX) / chartW).coerceIn(0f, 1f)
                  selectedIndex = (frac * months.lastIndex).roundToInt().coerceIn(0, months.lastIndex)
                }
              }
            }
        ) {
          val padX = 16.dp.toPx()
          val padTop = 14.dp.toPx()
          val padBottom = 16.dp.toPx()
          val chartW = (size.width - padX * 2f).coerceAtLeast(1f)
          val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

          val values = buildList {
            months.forEach {
              add(it.endingNetWorthCents)
              if (showLiquidOverlay) add(it.endingLiquidCashCents)
            }
          }
          val rawMin = values.minOrNull() ?: 0L
          val rawMax = values.maxOrNull() ?: 100_000L
          val span = max(rawMax - rawMin, 10_000L)
          val minVal = rawMin - (span * 0.1f).toLong()
          val maxVal = rawMax + (span * 0.1f).toLong()
          val totalSpan = (maxVal - minVal).coerceAtLeast(1L).toFloat()

          // Grid lines
          for (i in 0..3) {
            val y = padTop + (chartH * i / 3f)
            drawLine(
              color = gridColor,
              start = Offset(padX, y),
              end = Offset(size.width - padX, y),
              strokeWidth = 1.dp.toPx()
            )
          }

          fun xFor(idx: Int): Float =
            if (months.size <= 1) padX + chartW / 2f
            else padX + (chartW * idx / months.lastIndex.toFloat())

          fun yFor(cents: Long): Float =
            padTop + chartH - (((cents - minVal).toFloat() / totalSpan) * chartH)

          val visibleCount = max(1, (months.size * sweepProgress).roundToInt().coerceAtMost(months.size))

          // Area fill under Net Worth
          val areaPath = Path().apply {
            moveTo(xFor(0), padTop + chartH)
            for (i in 0 until visibleCount) {
              lineTo(xFor(i), yFor(months[i].endingNetWorthCents))
            }
            lineTo(xFor(visibleCount - 1), padTop + chartH)
            close()
          }
          drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
              colors = listOf(netWorthColor.copy(alpha = 0.24f), Color.Transparent),
              startY = padTop,
              endY = padTop + chartH
            )
          )

          // Net Worth line
          val nwPath = Path()
          for (i in 0 until visibleCount) {
            val pt = Offset(xFor(i), yFor(months[i].endingNetWorthCents))
            if (i == 0) nwPath.moveTo(pt.x, pt.y) else nwPath.lineTo(pt.x, pt.y)
          }
          drawPath(
            path = nwPath,
            color = netWorthColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
          )

          // Liquid Cash dashed overlay
          if (showLiquidOverlay) {
            val liqPath = Path()
            for (i in 0 until visibleCount) {
              val pt = Offset(xFor(i), yFor(months[i].endingLiquidCashCents))
              if (i == 0) liqPath.moveTo(pt.x, pt.y) else liqPath.lineTo(pt.x, pt.y)
            }
            drawPath(
              path = liqPath,
              color = liquidColor,
              style = Stroke(
                width = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
              )
            )
          }

          // Selected cursor vertical guide & dots
          val selIdx = selectedIndex.coerceIn(0, visibleCount - 1)
          val selX = xFor(selIdx)
          drawLine(
            color = netWorthColor.copy(alpha = 0.35f),
            start = Offset(selX, padTop),
            end = Offset(selX, padTop + chartH),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
          )
          val nwDot = Offset(selX, yFor(months[selIdx].endingNetWorthCents))
          drawCircle(color = netWorthColor, radius = 6.dp.toPx(), center = nwDot)
          drawCircle(color = dotFill, radius = 3.dp.toPx(), center = nwDot)

          if (showLiquidOverlay) {
            val liqDot = Offset(selX, yFor(months[selIdx].endingLiquidCashCents))
            drawCircle(color = liquidColor, radius = 5.dp.toPx(), center = liqDot)
            drawCircle(color = dotFill, radius = 2.5.dp.toPx(), center = liqDot)
          }
        }

        // X-axis endpoints & Legend toggle
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDotLabel(color = cs.primary, label = "Net Worth")
            if (showLiquidOverlay) {
              LegendDotLabel(color = MintPrimary, label = "Liquid Cash")
            }
          }
          FilterChip(
            selected = showLiquidOverlay,
            onClick = { showLiquidOverlay = !showLiquidOverlay },
            label = { Text(if (showLiquidOverlay) "Cash Line On" else "Show Cash") },
            modifier = Modifier.heightIn(min = 48.dp).testTag("finance_chart_toggle_liquid")
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpendingBreakdownDonutCard(
  slices: List<SpendingSlice>,
  currencyCode: String,
  hideBalances: Boolean,
  onNavigateTabKey: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  var selectedSliceIdx by remember(slices.size) { mutableIntStateOf(0) }
  var animateIn by remember { mutableStateOf(false) }
  LaunchedEffect(slices.size) { animateIn = true }
  val sweep by animateFloatAsState(
    targetValue = if (animateIn) 1f else 0f,
    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
    label = "donut_sweep"
  )

  val totalCents = remember(slices) { slices.sumOf { it.amountCents }.coerceAtLeast(0L) }
  val activeSlice = slices.getOrNull(selectedSliceIdx.coerceIn(0, (slices.lastIndex).coerceAtLeast(0)))

  Card(
    modifier = modifier.fillMaxWidth().testTag("finance_chart_donut_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = cs.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.DonutLarge, contentDescription = null, tint = cs.primary)
          Column {
            Text("Spending Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Tap any slice pill to inspect monthly commitments", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
          }
        }
        if (activeSlice != null) {
          TextButton(
            onClick = { onNavigateTabKey(activeSlice.targetTabKey) },
            modifier = Modifier.heightIn(min = 48.dp)
          ) {
            Text("Inspect")
          }
        }
      }

      if (slices.isEmpty() || totalCents <= 0L) {
        Text(
          text = "Add bills, food/gift budgets, or transactions to visualize your household spending mix.",
          style = MaterialTheme.typography.bodySmall,
          color = cs.onSurfaceVariant
        )
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
          Box(
            modifier = Modifier.size(146.dp),
            contentAlignment = Alignment.Center
          ) {
            Canvas(
              modifier = Modifier
                .size(140.dp)
                .semantics { contentDescription = "Monthly spending breakdown donut chart" }
            ) {
              val strokeWidth = 22.dp.toPx()
              val diameter = size.minDimension - strokeWidth
              val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
              val arcSize = Size(diameter, diameter)
              var startAngle = -90f

              slices.forEachIndexed { idx, slice ->
                val sliceAngle = ((slice.amountCents.toFloat() / totalCents.toFloat()) * 360f) * sweep
                val color = ChartPalette[slice.colorIndex % ChartPalette.size]
                val isSelected = idx == selectedSliceIdx
                drawArc(
                  color = if (isSelected) color else color.copy(alpha = 0.72f),
                  startAngle = startAngle,
                  sweepAngle = (sliceAngle - 2f).coerceAtLeast(1f),
                  useCenter = false,
                  topLeft = topLeft,
                  size = arcSize,
                  style = Stroke(
                    width = if (isSelected) strokeWidth + 4.dp.toPx() else strokeWidth,
                    cap = StrokeCap.Butt
                  )
                )
                startAngle += sliceAngle
              }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = activeSlice?.label?.take(12) ?: "Total",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = if (activeSlice != null) "${activeSlice.sharePercent}%" else "100%",
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FrauncesFontFamily,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = formatCompactCurrency(activeSlice?.amountCents ?: totalCents, currencyCode, hideBalances),
                style = MaterialTheme.typography.labelSmall,
                color = cs.primary,
                fontWeight = FontWeight.SemiBold
              )
            }
          }

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            slices.forEachIndexed { idx, slice ->
              val color = ChartPalette[slice.colorIndex % ChartPalette.size]
              val isSelected = idx == selectedSliceIdx
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) color.copy(alpha = 0.14f) else Color.Transparent,
                border = if (isSelected) BorderStroke(1.dp, color.copy(alpha = 0.45f)) else null,
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { selectedSliceIdx = idx }
                  .testTag("finance_donut_slice_${slice.id}")
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Box(
                    modifier = Modifier.size(10.dp).clip(CircleShape).background(color)
                  )
                  Text(
                    text = slice.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                  )
                  Text(
                    text = "${slice.sharePercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun IncomeVsBillsSavingsBarCard(
  data: IncomeVsOutflowBarData,
  currencyCode: String,
  hideBalances: Boolean,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val bars = remember(data) {
    listOf(
      Triple("Income", data.incomeCents, Color(0xFF4F46E5)),
      Triple("Bills", data.billsCents, Color(0xFFF59E0B)),
      Triple("Living", data.livingBudgetsCents, Color(0xFF0EA5E9)),
      Triple("Debt", data.debtServiceCents, RoseAllergy),
      Triple(
        if (data.netSavingsCents >= 0L) "Savings" else "Deficit",
        data.netSavingsCents,
        if (data.netSavingsCents >= 0L) MintPrimary else RoseAllergy
      )
    )
  }
  var selectedBarIdx by remember { mutableIntStateOf(0) }
  val maxAbsCents = remember(bars) {
    bars.maxOfOrNull { abs(it.second) }?.coerceAtLeast(10_000L) ?: 10_000L
  }
  var animateIn by remember { mutableStateOf(false) }
  LaunchedEffect(data) { animateIn = true }
  val barScale by animateFloatAsState(
    targetValue = if (animateIn) 1f else 0f,
    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
    label = "bar_scale"
  )

  Card(
    modifier = modifier.fillMaxWidth().testTag("finance_chart_bar_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = cs.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.BarChart, contentDescription = null, tint = cs.primary)
          Column {
            Text("Income vs. Bills & Savings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Monthly cash allocation balance", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
          }
        }
        val activeBar = bars.getOrNull(selectedBarIdx) ?: bars.first()
        Surface(shape = RoundedCornerShape(50), color = activeBar.third.copy(alpha = 0.14f)) {
          Text(
            text = "${activeBar.first}: ${formatCompactCurrency(activeBar.second, currencyCode, hideBalances)}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = activeBar.third,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
          )
        }
      }

      val gridColor = cs.outlineVariant.copy(alpha = 0.4f)
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(148.dp)
          .semantics { contentDescription = "Grouped bar chart comparing income, bills, living budgets, debt, and savings" }
          .pointerInput(bars.size) {
            detectTapGestures { offset ->
              val slotW = size.width / bars.size.toFloat()
              selectedBarIdx = (offset.x / slotW).toInt().coerceIn(0, bars.lastIndex)
            }
          }
      ) {
        val padTop = 10.dp.toPx()
        val padBottom = 10.dp.toPx()
        val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)
        val slotW = size.width / bars.size.toFloat()
        val barW = (slotW * 0.56f).coerceIn(20.dp.toPx(), 46.dp.toPx())

        for (i in 0..2) {
          val y = padTop + (chartH * i / 2f)
          drawLine(color = gridColor, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }

        bars.forEachIndexed { idx, (_, cents, color) ->
          val ratio = (abs(cents).toFloat() / maxAbsCents.toFloat()).coerceIn(0.04f, 1f) * barScale
          val barH = (chartH * ratio).coerceAtLeast(6.dp.toPx())
          val left = idx * slotW + (slotW - barW) / 2f
          val top = padTop + chartH - barH
          val isSelected = idx == selectedBarIdx
          drawRoundRect(
            color = if (isSelected) color else color.copy(alpha = 0.78f),
            topLeft = Offset(left, top),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
          )
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
        bars.forEachIndexed { idx, (label, cents, color) ->
          val isSelected = idx == selectedBarIdx
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .clickable { selectedBarIdx = idx }
              .padding(horizontal = 4.dp, vertical = 2.dp)
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
              color = if (isSelected) color else cs.onSurfaceVariant
            )
            Text(
              text = formatCompactCurrency(cents, currencyCode, hideBalances),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = cs.onSurface
            )
          }
        }
      }
    }
  }
}

@Composable
fun DebtAndRunwayGaugesCard(
  gauges: DebtRunwayGaugeData,
  currencyCode: String,
  hideBalances: Boolean,
  onOpenBillsCards: () -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val runwayProgress = (gauges.emergencyRunwayMonths / gauges.emergencyTargetMonths.coerceAtLeast(1.0))
    .toFloat().coerceIn(0f, 1f)
  val utilProgress = (gauges.utilizationPercent / 100.0).toFloat().coerceIn(0f, 1f)

  val animRunway by animateFloatAsState(
    targetValue = runwayProgress,
    animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
    label = "runway_gauge"
  )
  val animUtil by animateFloatAsState(
    targetValue = utilProgress,
    animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
    label = "util_gauge"
  )

  val runwayColor = when {
    gauges.emergencyRunwayMonths >= gauges.emergencyTargetMonths * 0.75 -> MintPrimary
    gauges.emergencyRunwayMonths >= 2.0 -> AmberAlert
    else -> RoseAllergy
  }
  val utilColor = when {
    gauges.utilizationPercent <= 30.0 -> MintPrimary
    gauges.utilizationPercent <= 50.0 -> AmberAlert
    else -> RoseAllergy
  }

  Card(
    modifier = modifier.fillMaxWidth().testTag("finance_chart_gauges_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = cs.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.Speed, contentDescription = null, tint = cs.primary)
          Column {
            Text("Runway & Debt Health Gauges", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Emergency cushion & credit utilization", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
          }
        }
        TextButton(onClick = onOpenBillsCards, modifier = Modifier.heightIn(min = 48.dp)) {
          Text("Cards")
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        SemiCircularGaugeTile(
          title = "Emergency Runway",
          primaryValue = "${String.format(Locale.US, "%.1f", gauges.emergencyRunwayMonths)} mo",
          subtitle = "Target ${String.format(Locale.US, "%.0f", gauges.emergencyTargetMonths)} mo (${gauges.emergencyFundedPercent}%)",
          progress = animRunway,
          arcColor = runwayColor,
          modifier = Modifier.weight(1f)
        )
        SemiCircularGaugeTile(
          title = "Credit Utilization",
          primaryValue = "${gauges.utilizationPercent.roundToInt()}%",
          subtitle = when {
            gauges.totalCreditDebtCents <= 0L -> "Debt-free"
            gauges.estimatedDebtFreeMonths != null -> "Payoff ~${gauges.estimatedDebtFreeMonths} mo"
            else -> formatCompactCurrency(gauges.totalCreditDebtCents, currencyCode, hideBalances)
          },
          progress = animUtil,
          arcColor = utilColor,
          modifier = Modifier.weight(1f)
        )
      }
    }
  }
}

@Composable
private fun SemiCircularGaugeTile(
  title: String,
  primaryValue: String,
  subtitle: String,
  progress: Float,
  arcColor: Color,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val trackColor = cs.surfaceVariant
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = cs.surfaceContainerLow
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
      Box(
        modifier = Modifier.fillMaxWidth().height(92.dp),
        contentAlignment = Alignment.BottomCenter
      ) {
        Canvas(
          modifier = Modifier
            .size(124.dp, 86.dp)
            .semantics { contentDescription = "$title gauge at $primaryValue" }
        ) {
          val stroke = 13.dp.toPx()
          val arcDiameter = (size.width - stroke).coerceAtMost((size.height - stroke) * 2f)
          val left = (size.width - arcDiameter) / 2f
          val top = size.height - arcDiameter / 2f - stroke / 2f
          val arcSize = Size(arcDiameter, arcDiameter)

          drawArc(
            color = trackColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(left, top),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
          )
          drawArc(
            color = arcColor,
            startAngle = 180f,
            sweepAngle = (180f * progress).coerceIn(2f, 180f),
            useCenter = false,
            topLeft = Offset(left, top),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
          )
        }
        Text(
          text = primaryValue,
          style = MaterialTheme.typography.titleLarge,
          fontFamily = FrauncesFontFamily,
          fontWeight = FontWeight.Bold,
          color = arcColor,
          modifier = Modifier.padding(bottom = 2.dp)
        )
      }
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = cs.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
fun HomeBankJarChartCard(
  pocketMoney: PocketMoneyAnalyticsReport,
  backingAudit: HomeBankBackingAudit,
  currencyCode: String,
  hideBalances: Boolean,
  onOpenHomeBank: () -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val spendColor = Color(0xFF4F46E5)
  val saveColor = MintPrimary
  val giveColor = AmberAlert

  Card(
    modifier = modifier.fillMaxWidth().testTag("finance_chart_homebank_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = cs.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.Savings, contentDescription = null, tint = MintPrimary)
          Column {
            Text("Home Bank Spend • Save • Give", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
              text = if (backingAudit.isFullyBacked) "100% real-money backed" else "Treasury backing shortfall",
              style = MaterialTheme.typography.labelSmall,
              color = if (backingAudit.isFullyBacked) MintPrimary else RoseAllergy
            )
          }
        }
        TextButton(onClick = onOpenHomeBank, modifier = Modifier.heightIn(min = 48.dp)) {
          Text("Jars")
        }
      }

      if (pocketMoney.totalJarsCents <= 0L) {
        Text(
          text = "Create family Spend, Save, and Give jars in Home Bank to track allowance splits and annual interest.",
          style = MaterialTheme.typography.bodySmall,
          color = cs.onSurfaceVariant
        )
      } else {
        // Proportional stacked jar bar
        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .clip(RoundedCornerShape(11.dp))
            .semantics { contentDescription = "Home Bank Spend, Save, and Give proportional jar bar" }
        ) {
          val total = pocketMoney.totalJarsCents.coerceAtLeast(1L).toFloat()
          val wSpend = size.width * (pocketMoney.totalSpendJarsCents / total)
          val wSave = size.width * (pocketMoney.totalSaveJarsCents / total)
          val wGive = size.width * (pocketMoney.totalGiveJarsCents / total)
          val wCustom = (size.width - wSpend - wSave - wGive).coerceAtLeast(0f)

          var x = 0f
          if (wSpend > 0f) {
            drawRect(color = spendColor, topLeft = Offset(x, 0f), size = Size(wSpend, size.height))
            x += wSpend
          }
          if (wSave > 0f) {
            drawRect(color = saveColor, topLeft = Offset(x, 0f), size = Size(wSave, size.height))
            x += wSave
          }
          if (wGive > 0f) {
            drawRect(color = giveColor, topLeft = Offset(x, 0f), size = Size(wGive, size.height))
            x += wGive
          }
          if (wCustom > 0f) {
            drawRect(color = Color(0xFF8B5CF6), topLeft = Offset(x, 0f), size = Size(wCustom, size.height))
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          JarStatCol("Spend (${pocketMoney.spendPercent}%)", pocketMoney.totalSpendJarsCents, spendColor, currencyCode, hideBalances)
          JarStatCol("Save (${pocketMoney.savePercent}%)", pocketMoney.totalSaveJarsCents, saveColor, currencyCode, hideBalances)
          JarStatCol("Give (${pocketMoney.giveTithePercent}%)", pocketMoney.totalGiveJarsCents, giveColor, currencyCode, hideBalances)
        }

        if (pocketMoney.memberSummaries.isNotEmpty()) {
          HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
          pocketMoney.memberSummaries.take(4).forEach { member ->
            val mTotal = member.totalCents.coerceAtLeast(1L).toFloat()
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Text(
                text = member.memberName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(74.dp)
              )
              Canvas(
                modifier = Modifier
                  .weight(1f)
                  .height(10.dp)
                  .clip(RoundedCornerShape(5.dp))
              ) {
                val sw = size.width * (member.spendCents / mTotal)
                val vw = size.width * (member.saveCents / mTotal)
                val gw = size.width * (member.giveCents / mTotal)
                drawRect(spendColor, Offset(0f, 0f), Size(sw, size.height))
                drawRect(saveColor, Offset(sw, 0f), Size(vw, size.height))
                drawRect(giveColor, Offset(sw + vw, 0f), Size(gw, size.height))
              }
              Text(
                text = formatCompactCurrency(member.totalCents, currencyCode, hideBalances),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }

        if (pocketMoney.projectedAnnualInterestCents > 0L) {
          Text(
            text = "Projected annual Save jar interest: ${formatCompactCurrency(pocketMoney.projectedAnnualInterestCents, currencyCode, hideBalances)}/yr",
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant
          )
        }
      }
    }
  }
}

@Composable
private fun JarStatCol(
  label: String,
  amountCents: Long,
  color: Color,
  currencyCode: String,
  hideBalances: Boolean
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    LegendDotLabel(color = color, label = label)
    Text(
      text = formatCompactCurrency(amountCents, currencyCode, hideBalances),
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold
    )
  }
}

@Composable
private fun LegendDotLabel(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
}
