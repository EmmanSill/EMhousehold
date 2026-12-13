package com.example.familyos.finance.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import com.example.familyos.finance.domain.FinanceAlertSeverity
import com.example.familyos.finance.domain.ForesightHorizon
import com.example.familyos.finance.domain.ForesightProjectionReport
import com.example.familyos.finance.domain.ForesightScenarioInput
import com.example.familyos.finance.domain.ForesightScenarioPreset
import com.example.familyos.finance.domain.ForesightWarningItem
import com.example.familyos.ui.delegates.ForesightAiUiState
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseAllergy
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private fun formatForesightAmount(cents: Long, currencyCode: String, hideBalances: Boolean): String {
  if (hideBalances) return "••••"
  return FinanceCalculationEngine.formatCurrencyCents(cents, currencyCode)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinanceForesightTabContent(
  currencyCode: String,
  scenario: ForesightScenarioInput,
  report: ForesightProjectionReport,
  aiState: ForesightAiUiState,
  lowCashFloorCents: Long,
  hideBalances: Boolean,
  onUpdateScenario: ((ForesightScenarioInput) -> ForesightScenarioInput) -> Unit,
  onApplyPreset: (ForesightScenarioPreset) -> Unit,
  onResetScenario: () -> Unit,
  onGenerateAiPlan: () -> Unit,
  onOpenDeepLink: (String) -> Unit,
  onOpenAlertThresholds: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier.fillMaxWidth().testTag("finance_foresight_tab_content"),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // 1. Readiness Hero + Horizon Switcher + Quick Scenario Presets
    ForesightHeaderAndPresetsCard(
      scenario = scenario,
      report = report,
      onSelectHorizon = { h -> onUpdateScenario { it.copy(horizon = h) } },
      onApplyPreset = onApplyPreset,
      onOpenAlertThresholds = onOpenAlertThresholds
    )

    // 2. 90-Day Cash Crunch & Bill Spike Early Warning Radar
    CashCrunchRadarCard(
      report = report,
      lowCashFloorCents = lowCashFloorCents,
      currencyCode = currencyCode,
      hideBalances = hideBalances,
      onOpenDeepLink = onOpenDeepLink,
      onOpenAlertThresholds = onOpenAlertThresholds
    )

    // 3. Multi-Year Base vs. Scenario Wealth Projection Chart
    MultiYearWealthProjectionCard(
      report = report,
      currencyCode = currencyCode,
      hideBalances = hideBalances
    )

    // 4. Interactive What-If Scenario Simulator Sliders
    WhatIfScenarioSimulatorCard(
      scenario = scenario,
      currencyCode = currencyCode,
      onUpdateScenario = onUpdateScenario,
      onResetScenario = onResetScenario
    )

    // 5. Gemini AI Foresight Action Plan
    GeminiForesightActionPlanCard(
      aiState = aiState,
      onGenerateAiPlan = onGenerateAiPlan
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ForesightHeaderAndPresetsCard(
  scenario: ForesightScenarioInput,
  report: ForesightProjectionReport,
  onSelectHorizon: (ForesightHorizon) -> Unit,
  onApplyPreset: (ForesightScenarioPreset) -> Unit,
  onOpenAlertThresholds: () -> Unit
) {
  val cs = MaterialTheme.colorScheme
  val scoreColor = when {
    report.readinessScore >= 75 -> MintPrimary
    report.readinessScore >= 50 -> AmberAlert
    else -> RoseAllergy
  }
  val scoreLabel = when {
    report.readinessScore >= 75 -> "Resilient Outlook"
    report.readinessScore >= 50 -> "Watch Closely"
    else -> "Action Needed"
  }

  Card(
    modifier = Modifier.fillMaxWidth().testTag("foresight_header_card"),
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
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Box(
          modifier = Modifier
            .size(58.dp)
            .clip(CircleShape)
            .background(scoreColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "${report.readinessScore}",
            style = MaterialTheme.typography.titleLarge,
            fontFamily = FrauncesFontFamily,
            fontWeight = FontWeight.Bold,
            color = scoreColor
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Finance Foresight Studio",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "$scoreLabel • ${report.warnings.size} early warning(s) • ${scenario.horizon.label} view",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
          )
        }
        OutlinedButton(
          onClick = onOpenAlertThresholds,
          modifier = Modifier.heightIn(min = 48.dp).testTag("foresight_alert_rules_btn")
        ) {
          Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Rules")
        }
      }

      // Horizon Switcher (12M / 3Y / 5Y)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("Horizon:", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        ForesightHorizon.entries.forEach { horizon ->
          FilterChip(
            selected = scenario.horizon == horizon,
            onClick = { onSelectHorizon(horizon) },
            label = { Text(horizon.label) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("foresight_horizon_${horizon.name.lowercase(Locale.US)}")
          )
        }
      }

      // Quick Scenario Presets
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        ForesightScenarioPreset.entries.forEach { preset ->
          FilterChip(
            selected = isPresetActive(scenario, preset),
            onClick = { onApplyPreset(preset) },
            label = { Text(preset.label) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("foresight_preset_${preset.name.lowercase(Locale.US)}")
          )
        }
      }
    }
  }
}

private fun isPresetActive(s: ForesightScenarioInput, p: ForesightScenarioPreset): Boolean = when (p) {
  ForesightScenarioPreset.BASELINE -> !s.isModified
  ForesightScenarioPreset.TIGHTEN_BELT -> s.monthlyExpenseCutCents == 35_000L && s.incomeChangePercent == 0 && s.extraMonthlyDebtPaymentCents == 0L && s.oneTimeShockCents == 0L
  ForesightScenarioPreset.DEBT_BLITZ -> s.extraMonthlyDebtPaymentCents == 30_000L && s.incomeChangePercent == 0 && s.monthlyExpenseCutCents == 0L && s.oneTimeShockCents == 0L
  ForesightScenarioPreset.INCOME_BOOST -> s.incomeChangePercent == 15 && s.monthlyExpenseCutCents == 0L && s.extraMonthlyDebtPaymentCents == 0L && s.oneTimeShockCents == 0L
  ForesightScenarioPreset.EMERGENCY_SHOCK -> s.oneTimeShockCents == 250_000L && s.incomeChangePercent == 0 && s.monthlyExpenseCutCents == 0L && s.extraMonthlyDebtPaymentCents == 0L
}

@Composable
private fun CashCrunchRadarCard(
  report: ForesightProjectionReport,
  lowCashFloorCents: Long,
  currencyCode: String,
  hideBalances: Boolean,
  onOpenDeepLink: (String) -> Unit,
  onOpenAlertThresholds: () -> Unit
) {
  val cs = MaterialTheme.colorScheme
  val days = report.dayPoints90d
  var selectedDayIdx by remember(days.size) {
    val lowestIdx = days.indices.minByOrNull { days[it].projectedCashCents } ?: 0
    mutableIntStateOf(lowestIdx)
  }
  val activeDay = days.getOrNull(selectedDayIdx.coerceIn(0, (days.lastIndex).coerceAtLeast(0)))

  Card(
    modifier = Modifier.fillMaxWidth().testTag("foresight_radar_card"),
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
          Icon(
            imageVector = if (report.warnings.isEmpty()) Icons.Filled.Shield else Icons.Filled.WarningAmber,
            contentDescription = null,
            tint = if (report.warnings.isEmpty()) MintPrimary else AmberAlert
          )
          Column {
            Text("90-Day Cash Crunch & Bill Spike Radar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
              text = "Custom cash floor: ${formatForesightAmount(lowCashFloorCents, currencyCode, hideBalances)}",
              style = MaterialTheme.typography.labelSmall,
              color = cs.onSurfaceVariant
            )
          }
        }
      }

      if (days.isNotEmpty() && activeDay != null) {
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
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${activeDay.dateLabel} (Day +${activeDay.dayOffset})",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = cs.primary
              )
              if (activeDay.eventNote.isNotBlank()) {
                Text(
                  text = activeDay.eventNote,
                  style = MaterialTheme.typography.labelSmall,
                  color = cs.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = formatForesightAmount(activeDay.projectedCashCents, currencyCode, hideBalances),
                style = MaterialTheme.typography.titleSmall,
                fontFamily = FrauncesFontFamily,
                fontWeight = FontWeight.Bold,
                color = if (activeDay.projectedCashCents < lowCashFloorCents) RoseAllergy else MintPrimary
              )
              if (activeDay.dayOutflowCents > 0L || activeDay.dayInflowCents > 0L) {
                val netDay = activeDay.dayInflowCents - activeDay.dayOutflowCents
                val sign = if (netDay >= 0L) "+" else ""
                Text(
                  text = if (hideBalances) "••••" else "Day $sign${FinanceCalculationEngine.formatCurrencyCents(netDay, currencyCode)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (netDay >= 0L) MintPrimary else RoseAllergy
                )
              }
            }
          }
        }

        val lineColor = cs.primary
        val gridColor = cs.outlineVariant.copy(alpha = 0.4f)
        val dotFill = cs.surface

        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(142.dp)
            .semantics { contentDescription = "90-day daily projected cash balance radar chart with low cash floor line" }
            .pointerInput(days.size) {
              detectTapGestures { offset ->
                if (days.size > 1) {
                  val padX = 12.dp.toPx()
                  val chartW = (size.width - padX * 2f).coerceAtLeast(1f)
                  val frac = ((offset.x - padX) / chartW).coerceIn(0f, 1f)
                  selectedDayIdx = (frac * days.lastIndex).roundToInt().coerceIn(0, days.lastIndex)
                }
              }
            }
            .pointerInput(days.size) {
              detectHorizontalDragGestures { change, _ ->
                if (days.size > 1) {
                  val padX = 12.dp.toPx()
                  val chartW = (size.width - padX * 2f).coerceAtLeast(1f)
                  val frac = ((change.position.x - padX) / chartW).coerceIn(0f, 1f)
                  selectedDayIdx = (frac * days.lastIndex).roundToInt().coerceIn(0, days.lastIndex)
                }
              }
            }
        ) {
          val padX = 12.dp.toPx()
          val padTop = 10.dp.toPx()
          val padBottom = 10.dp.toPx()
          val chartW = (size.width - padX * 2f).coerceAtLeast(1f)
          val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

          val minVal = minOf(days.minOf { it.projectedCashCents }, lowCashFloorCents) - 15_000L
          val maxVal = maxOf(days.maxOf { it.projectedCashCents }, lowCashFloorCents + 50_000L) + 15_000L
          val span = (maxVal - minVal).coerceAtLeast(1L).toFloat()

          fun xFor(i: Int): Float = padX + (chartW * i / days.lastIndex.coerceAtLeast(1).toFloat())
          fun yFor(c: Long): Float = padTop + chartH - (((c - minVal).toFloat() / span) * chartH)

          // Floor line
          val floorY = yFor(lowCashFloorCents)
          drawLine(
            color = RoseAllergy.copy(alpha = 0.85f),
            start = Offset(padX, floorY),
            end = Offset(size.width - padX, floorY),
            strokeWidth = 1.6.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
          )

          // Mid grid
          drawLine(
            color = gridColor,
            start = Offset(padX, padTop + chartH / 2f),
            end = Offset(size.width - padX, padTop + chartH / 2f),
            strokeWidth = 1.dp.toPx()
          )

          val curve = Path()
          days.forEachIndexed { idx, pt ->
            val p = Offset(xFor(idx), yFor(pt.projectedCashCents))
            if (idx == 0) curve.moveTo(p.x, p.y) else curve.lineTo(p.x, p.y)
          }
          drawPath(
            path = curve,
            color = lineColor,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
          )

          val selIdx = selectedDayIdx.coerceIn(0, days.lastIndex)
          val selPt = Offset(xFor(selIdx), yFor(days[selIdx].projectedCashCents))
          val dotColor = if (days[selIdx].projectedCashCents < lowCashFloorCents) RoseAllergy else lineColor
          drawCircle(color = dotColor, radius = 5.5.dp.toPx(), center = selPt)
          drawCircle(color = dotFill, radius = 2.5.dp.toPx(), center = selPt)
        }
      }

      if (report.warnings.isEmpty()) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MintPrimary.copy(alpha = 0.12f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MintPrimary)
            Column(modifier = Modifier.weight(1f)) {
              Text("All Clear for 90 Days", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text(
                "No cash crunches, bill spikes, or threshold breaches detected under your current rules.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
              )
            }
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          report.warnings.forEach { warning ->
            ForesightWarningRow(
              warning = warning,
              onOpen = { onOpenDeepLink(warning.deepLinkUri) }
            )
          }
        }
      }

      TextButton(
        onClick = onOpenAlertThresholds,
        modifier = Modifier.heightIn(min = 48.dp)
      ) {
        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Customize Cash Floor, Utilization & Spike Thresholds")
      }
    }
  }
}

@Composable
private fun ForesightWarningRow(
  warning: ForesightWarningItem,
  onOpen: () -> Unit
) {
  val accent = when (warning.severity) {
    FinanceAlertSeverity.CRITICAL -> RoseAllergy
    FinanceAlertSeverity.WARNING -> AmberAlert
    FinanceAlertSeverity.INFO -> MaterialTheme.colorScheme.primary
  }
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = accent.copy(alpha = 0.10f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth().testTag("foresight_warning_${warning.id}")
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Icon(Icons.Filled.WarningAmber, contentDescription = warning.type.label, tint = accent)
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = warning.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Text(
          text = "${warning.dateLabel} • ${warning.detail}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis
        )
      }
      TextButton(onClick = onOpen, modifier = Modifier.heightIn(min = 48.dp)) {
        Text("Review")
      }
    }
  }
}

@Composable
private fun MultiYearWealthProjectionCard(
  report: ForesightProjectionReport,
  currencyCode: String,
  hideBalances: Boolean
) {
  val cs = MaterialTheme.colorScheme
  val points = report.points
  var selectedMonthIdx by remember(points.size) { mutableIntStateOf((points.lastIndex).coerceAtLeast(0)) }
  val activePoint = points.getOrNull(selectedMonthIdx.coerceIn(0, (points.lastIndex).coerceAtLeast(0)))

  Card(
    modifier = Modifier.fillMaxWidth().testTag("foresight_projection_card"),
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
          Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = cs.primary)
          Column {
            Text(
              text = "${report.horizon.label} Wealth Projection",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Baseline (solid) vs. What-If Scenario (dashed)",
              style = MaterialTheme.typography.labelSmall,
              color = cs.onSurfaceVariant
            )
          }
        }
      }

      if (activePoint != null) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = cs.surfaceContainerHigh,
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column {
              Text(activePoint.label, style = MaterialTheme.typography.labelSmall, color = cs.primary, fontWeight = FontWeight.Bold)
              Text(
                text = "Base ${formatForesightAmount(activePoint.baselineNetWorthCents, currencyCode, hideBalances)}",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text("Scenario Net Worth", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
              Text(
                text = formatForesightAmount(activePoint.scenarioNetWorthCents, currencyCode, hideBalances),
                style = MaterialTheme.typography.titleSmall,
                fontFamily = FrauncesFontFamily,
                fontWeight = FontWeight.Bold,
                color = if (activePoint.scenarioNetWorthCents >= activePoint.baselineNetWorthCents) MintPrimary else AmberAlert
              )
            }
          }
        }
      }

      if (points.size >= 2) {
        val baseColor = cs.primary
        val scenarioColor = MintPrimary
        val gridColor = cs.outlineVariant.copy(alpha = 0.4f)
        val dotFill = cs.surface

        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .semantics { contentDescription = "Multi-year baseline versus What-If scenario wealth projection chart" }
            .pointerInput(points.size) {
              detectTapGestures { offset ->
                val padX = 14.dp.toPx()
                val chartW = (size.width - padX * 2f).coerceAtLeast(1f)
                val frac = ((offset.x - padX) / chartW).coerceIn(0f, 1f)
                selectedMonthIdx = (frac * points.lastIndex).roundToInt().coerceIn(0, points.lastIndex)
              }
            }
            .pointerInput(points.size) {
              detectHorizontalDragGestures { change, _ ->
                val padX = 14.dp.toPx()
                val chartW = (size.width - padX * 2f).coerceAtLeast(1f)
                val frac = ((change.position.x - padX) / chartW).coerceIn(0f, 1f)
                selectedMonthIdx = (frac * points.lastIndex).roundToInt().coerceIn(0, points.lastIndex)
              }
            }
        ) {
          val padX = 14.dp.toPx()
          val padTop = 12.dp.toPx()
          val padBottom = 12.dp.toPx()
          val chartW = (size.width - padX * 2f).coerceAtLeast(1f)
          val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

          val allVals = points.flatMap { listOf(it.baselineNetWorthCents, it.scenarioNetWorthCents) }
          val rawMin = allVals.minOrNull() ?: 0L
          val rawMax = allVals.maxOrNull() ?: 100_000L
          val padSpan = max(rawMax - rawMin, 20_000L)
          val minVal = rawMin - (padSpan * 0.1f).toLong()
          val maxVal = rawMax + (padSpan * 0.1f).toLong()
          val span = (maxVal - minVal).coerceAtLeast(1L).toFloat()

          fun xFor(i: Int): Float = padX + (chartW * i / points.lastIndex.toFloat())
          fun yFor(c: Long): Float = padTop + chartH - (((c - minVal).toFloat() / span) * chartH)

          for (i in 0..3) {
            val y = padTop + chartH * i / 3f
            drawLine(gridColor, Offset(padX, y), Offset(size.width - padX, y), strokeWidth = 1.dp.toPx())
          }

          // Scenario area gradient
          val areaPath = Path().apply {
            moveTo(xFor(0), padTop + chartH)
            points.forEachIndexed { idx, p -> lineTo(xFor(idx), yFor(p.scenarioNetWorthCents)) }
            lineTo(xFor(points.lastIndex), padTop + chartH)
            close()
          }
          drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
              colors = listOf(scenarioColor.copy(alpha = 0.22f), Color.Transparent),
              startY = padTop,
              endY = padTop + chartH
            )
          )

          // Baseline solid line
          val basePath = Path()
          points.forEachIndexed { idx, p ->
            val pt = Offset(xFor(idx), yFor(p.baselineNetWorthCents))
            if (idx == 0) basePath.moveTo(pt.x, pt.y) else basePath.lineTo(pt.x, pt.y)
          }
          drawPath(basePath, baseColor, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))

          // Scenario dashed line
          val scenPath = Path()
          points.forEachIndexed { idx, p ->
            val pt = Offset(xFor(idx), yFor(p.scenarioNetWorthCents))
            if (idx == 0) scenPath.moveTo(pt.x, pt.y) else scenPath.lineTo(pt.x, pt.y)
          }
          drawPath(
            scenPath,
            scenarioColor,
            style = Stroke(
              width = 3.dp.toPx(),
              cap = StrokeCap.Round,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            )
          )

          val selIdx = selectedMonthIdx.coerceIn(0, points.lastIndex)
          val selX = xFor(selIdx)
          drawLine(
            baseColor.copy(alpha = 0.35f),
            Offset(selX, padTop),
            Offset(selX, padTop + chartH),
            strokeWidth = 1.2.dp.toPx()
          )
          val bDot = Offset(selX, yFor(points[selIdx].baselineNetWorthCents))
          val sDot = Offset(selX, yFor(points[selIdx].scenarioNetWorthCents))
          drawCircle(baseColor, 5.dp.toPx(), bDot)
          drawCircle(dotFill, 2.5.dp.toPx(), bDot)
          drawCircle(scenarioColor, 6.dp.toPx(), sDot)
          drawCircle(dotFill, 3.dp.toPx(), sDot)
        }
      }

      // 4 KPI Comparison Tiles (2x2)
      val deltaPrefix = if (report.scenarioNetWorthDeltaCents >= 0L) "+" else ""
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ForesightKpiTile(
          label = "Scenario Delta",
          value = if (hideBalances) "••••" else "$deltaPrefix${FinanceCalculationEngine.formatCurrencyCents(report.scenarioNetWorthDeltaCents, currencyCode)}",
          valueColor = if (report.scenarioNetWorthDeltaCents >= 0L) MintPrimary else RoseAllergy,
          modifier = Modifier.weight(1f)
        )
        ForesightKpiTile(
          label = "Debt-Free ETA",
          value = report.scenarioDebtFreeMonth?.let { if (it == 0) "Debt-Free" else "Month $it" } ?: "> ${report.horizon.months} mo",
          valueColor = cs.primary,
          modifier = Modifier.weight(1f)
        )
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ForesightKpiTile(
          label = "6-Mo Emergency ETA",
          value = report.scenarioEmergencyTargetMonth?.let { if (it == 0) "Funded" else "Month $it" } ?: "In Progress",
          valueColor = MintPrimary,
          modifier = Modifier.weight(1f)
        )
        ForesightKpiTile(
          label = "Interest Saved",
          value = formatForesightAmount(report.totalInterestSavedCents, currencyCode, hideBalances),
          valueColor = if (report.totalInterestSavedCents > 0L) MintPrimary else cs.onSurface,
          modifier = Modifier.weight(1f)
        )
      }
    }
  }
}

@Composable
private fun ForesightKpiTile(
  label: String,
  value: String,
  valueColor: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        fontFamily = FrauncesFontFamily,
        fontWeight = FontWeight.Bold,
        color = valueColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun WhatIfScenarioSimulatorCard(
  scenario: ForesightScenarioInput,
  currencyCode: String,
  onUpdateScenario: ((ForesightScenarioInput) -> ForesightScenarioInput) -> Unit,
  onResetScenario: () -> Unit
) {
  val cs = MaterialTheme.colorScheme
  Card(
    modifier = Modifier.fillMaxWidth().testTag("foresight_simulator_card"),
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
          Icon(Icons.Filled.Tune, contentDescription = null, tint = cs.primary)
          Column {
            Text("What-If Scenario Simulator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Drag sliders to stress-test income, spending & debt payoff", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
          }
        }
        if (scenario.isModified) {
          TextButton(
            onClick = onResetScenario,
            modifier = Modifier.heightIn(min = 48.dp).testTag("foresight_reset_btn")
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Reset")
          }
        }
      }

      // 1. Income Change %
      SimulatorSliderRow(
        label = "Monthly Income Change",
        valueText = "${if (scenario.incomeChangePercent >= 0) "+" else ""}${scenario.incomeChangePercent}%",
        value = scenario.incomeChangePercent.toFloat(),
        valueRange = -30f..50f,
        steps = 15,
        testTag = "foresight_slider_income",
        onValueChange = { v -> onUpdateScenario { it.copy(incomeChangePercent = (v / 5f).roundToInt() * 5) } }
      )

      // 2. Monthly Expense Cut
      SimulatorSliderRow(
        label = "Monthly Expense Cut",
        valueText = "-${FinanceCalculationEngine.formatCurrencyCents(scenario.monthlyExpenseCutCents, currencyCode)}/mo",
        value = (scenario.monthlyExpenseCutCents / 100f),
        valueRange = 0f..2000f,
        steps = 39,
        testTag = "foresight_slider_expense_cut",
        onValueChange = { v ->
          val snapped = ((v / 50f).roundToInt() * 50L) * 100L
          onUpdateScenario { it.copy(monthlyExpenseCutCents = snapped) }
        }
      )

      // 3. Extra Monthly Debt Payment
      SimulatorSliderRow(
        label = "Extra Monthly Debt Paydown",
        valueText = "+${FinanceCalculationEngine.formatCurrencyCents(scenario.extraMonthlyDebtPaymentCents, currencyCode)}/mo",
        value = (scenario.extraMonthlyDebtPaymentCents / 100f),
        valueRange = 0f..1500f,
        steps = 29,
        testTag = "foresight_slider_extra_debt",
        onValueChange = { v ->
          val snapped = ((v / 50f).roundToInt() * 50L) * 100L
          onUpdateScenario { it.copy(extraMonthlyDebtPaymentCents = snapped) }
        }
      )

      // 4. One-Time Shock / Major Purchase
      SimulatorSliderRow(
        label = "One-Time Shock / Purchase (Month ${scenario.shockMonthOffset})",
        valueText = FinanceCalculationEngine.formatCurrencyCents(scenario.oneTimeShockCents, currencyCode),
        value = (scenario.oneTimeShockCents / 100f),
        valueRange = 0f..10000f,
        steps = 39,
        testTag = "foresight_slider_shock",
        onValueChange = { v ->
          val snapped = ((v / 250f).roundToInt() * 250L) * 100L
          onUpdateScenario { it.copy(oneTimeShockCents = snapped) }
        }
      )

      // 5. Investment Return APY Override
      val apyVal = (scenario.investmentApyOverridePercent ?: 6.0).toFloat()
      SimulatorSliderRow(
        label = "Investment APY Assumption",
        valueText = if (scenario.investmentApyOverridePercent == null) "Account Default" else "${String.format(Locale.US, "%.1f", apyVal)}%",
        value = apyVal,
        valueRange = 2f..12f,
        steps = 19,
        testTag = "foresight_slider_apy",
        onValueChange = { v ->
          val snapped = (v * 2f).roundToInt() / 2.0
          onUpdateScenario { it.copy(investmentApyOverridePercent = snapped) }
        }
      )
    }
  }
}

@Composable
private fun SimulatorSliderRow(
  label: String,
  valueText: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  steps: Int,
  testTag: String,
  onValueChange: (Float) -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
      Text(
        text = valueText,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
      )
    }
    Slider(
      value = value.coerceIn(valueRange.start, valueRange.endInclusive),
      onValueChange = onValueChange,
      valueRange = valueRange,
      steps = steps,
      modifier = Modifier.fillMaxWidth().testTag(testTag)
    )
  }
}

@Composable
private fun GeminiForesightActionPlanCard(
  aiState: ForesightAiUiState,
  onGenerateAiPlan: () -> Unit
) {
  val cs = MaterialTheme.colorScheme
  Card(
    modifier = Modifier.fillMaxWidth().testTag("foresight_ai_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = cs.primaryContainer.copy(alpha = 0.28f)),
    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f))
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
          Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = cs.primary)
          Column {
            Text("Gemini Foresight Action Plan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("AI-tailored crunch defense & wealth strategy for your scenario", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
          }
        }
      }

      when (aiState) {
        is ForesightAiUiState.Idle -> {
          Text(
            text = "Analyze your live 90-day cash radar, early warnings, and active What-If scenario sliders to generate a prioritized household action plan.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
          )
          Button(
            onClick = onGenerateAiPlan,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("foresight_generate_ai_btn")
          ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Generate Foresight Action Plan")
          }
        }

        is ForesightAiUiState.Loading -> {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
            Text(aiState.statusMessage, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
          }
        }

        is ForesightAiUiState.Error -> {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = cs.errorContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = cs.onErrorContainer)
              FilledTonalButton(
                onClick = onGenerateAiPlan,
                modifier = Modifier.heightIn(min = 48.dp).testTag("foresight_retry_ai_btn")
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Retry Foresight Plan")
              }
            }
          }
        }

        is ForesightAiUiState.Success -> {
          val plan = aiState.plan
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = cs.surface,
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = plan.headline,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.weight(1f)
                )
                Surface(shape = RoundedCornerShape(50), color = cs.primaryContainer) {
                  Text(
                    text = "Score ${plan.readinessScore}/100",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                  )
                }
              }

              Text(plan.scenarioVerdict, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)

              if (plan.crunchDefense.isNotEmpty()) {
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
                Text("90-Day Crunch Defense", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                plan.crunchDefense.forEach { step ->
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                    Text(step, style = MaterialTheme.typography.bodySmall)
                  }
                }
              }

              if (plan.prioritizedMoves.isNotEmpty()) {
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
                Text("Prioritized Action Moves", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                plan.prioritizedMoves.forEach { move ->
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                          modifier = Modifier.weight(1f)
                        ) {
                          Icon(Icons.Filled.Bolt, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                          Text(move.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Surface(
                          shape = RoundedCornerShape(50),
                          color = when (move.priority.uppercase(Locale.US)) {
                            "HIGH" -> RoseAllergy.copy(alpha = 0.16f)
                            "MEDIUM" -> AmberAlert.copy(alpha = 0.18f)
                            else -> MintPrimary.copy(alpha = 0.16f)
                          }
                        ) {
                          Text(
                            text = move.priority.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                          )
                        }
                      }
                      Text(move.detail, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                      if (move.estimatedImpactLabel.isNotBlank()) {
                        Text(
                          text = "Impact: ${move.estimatedImpactLabel}",
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.SemiBold,
                          color = MintPrimary
                        )
                      }
                    }
                  }
                }
              }

              if (plan.longTermInsight.isNotBlank()) {
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
                Text(
                  text = plan.longTermInsight,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Medium,
                  color = cs.primary
                )
              }

              OutlinedButton(
                onClick = onGenerateAiPlan,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("foresight_refresh_ai_btn")
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Re-run with Updated Sliders")
              }
            }
          }
        }
      }
    }
  }
}
