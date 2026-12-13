package com.example.familyos.finance.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.familyos.domain.CashFlowSummary
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.domain.WealthSustainabilityEngine
import com.example.familyos.model.*
import com.example.ui.theme.FrauncesFontFamily
import java.util.Locale
import kotlin.math.roundToLong

// =========================================================================
// 1. 6-PILLAR ACADEMY, SCENARIOS & INTERACTIVE MASTERY QUIZ
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WealthAcademySectionContent(
  lessons: List<WealthLessonModule>,
  selectedAgeTier: WealthAgeTier,
  snapshot: WealthSustainabilitySnapshot,
  masteryOverview: WealthMasteryOverview,
  onOpenLesson: (WealthLessonModule) -> Unit,
  onDeleteAiLesson: (String) -> Unit,
  onOpenAiCoach: () -> Unit
) {
  var selectedPillar by remember { mutableStateOf<WealthPillar?>(null) }

  val completedIds = remember(snapshot.memberProgress) {
    snapshot.memberProgress.flatMap { it.completedLessonIds }.toSet()
  }
  val bestScoresByLesson = remember(snapshot.memberProgress) {
    snapshot.memberProgress.flatMap { it.quizBestScores.entries }
      .groupBy({ it.key }, { it.value })
      .mapValues { (_, list) -> list.maxOrNull() ?: 0 }
  }

  val filteredLessons = remember(lessons, selectedAgeTier, selectedPillar) {
    lessons.filter { lesson ->
      val tierOk = selectedAgeTier == WealthAgeTier.ALL_FAMILY ||
        lesson.ageTier == WealthAgeTier.ALL_FAMILY ||
        lesson.ageTier == selectedAgeTier
      val pillarOk = selectedPillar == null || lesson.pillar == selectedPillar
      tierOk && pillarOk
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // Household Mastery Banner
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = WealthGoldAccent)
            Column {
              Text(
                "${masteryOverview.tierLabel} • ${masteryOverview.householdMasteryPercent}%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              Text(
                "${masteryOverview.completedLessonsHousehold}/${masteryOverview.totalLessons} lessons mastered • ${masteryOverview.totalXp} Family XP",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          FilledTonalButton(onClick = onOpenAiCoach, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("AI Lesson")
          }
        }
        LinearProgressIndicator(
          progress = { (masteryOverview.householdMasteryPercent / 100f).coerceIn(0f, 1f) },
          modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
          color = WealthEmeraldPrimary
        )
        if (snapshot.memberProgress.isNotEmpty()) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            snapshot.memberProgress.forEach { mp ->
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
              ) {
                Text(
                  text = "${mp.memberName}: ${mp.xpPoints} XP (${mp.completedLessonIds.size} done)",
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
              }
            }
          }
        }
      }
    }

    // 6-Pillar Filter Cards (2-column grid)
    Text("6 Family Wealth & Eco Pillars", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    WealthPillar.entries.chunked(2).forEach { rowPillars ->
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        rowPillars.forEach { pillar ->
          val isSelected = selectedPillar == pillar
          val pct = masteryOverview.perPillarCompletionPercent[pillar] ?: 0
          val accent = runCatching { Color(android.graphics.Color.parseColor(pillar.accentHex)) }.getOrDefault(WealthEmeraldPrimary)
          Card(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(18.dp))
              .clickable { selectedPillar = if (isSelected) null else pillar }
              .testTag("wealth_pillar_${pillar.name.lowercase(Locale.US)}"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (isSelected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(pillar.shortLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text(pillar.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
              LinearProgressIndicator(
                progress = { pct / 100f },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                color = accent
              )
              Text("$pct% mastered", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = accent)
            }
          }
        }
      }
    }

    // Lesson List
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = if (selectedPillar == null) "Interactive Lessons (${filteredLessons.size})" else "${selectedPillar?.shortLabel} Lessons (${filteredLessons.size})",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
      )
      if (selectedPillar != null) {
        TextButton(onClick = { selectedPillar = null }) { Text("Show All 6 Pillars") }
      }
    }

    filteredLessons.forEach { lesson ->
      val isDone = lesson.id in completedIds
      val bestScore = bestScoresByLesson[lesson.id]
      val pillarAccent = runCatching { Color(android.graphics.Color.parseColor(lesson.pillar.accentHex)) }.getOrDefault(WealthEmeraldPrimary)
      Card(
        modifier = Modifier.fillMaxWidth().testTag("wealth_lesson_card_${lesson.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isDone) WealthEmeraldPrimary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Surface(shape = RoundedCornerShape(999.dp), color = pillarAccent.copy(alpha = 0.14f)) {
                Text(lesson.pillar.shortLabel, style = MaterialTheme.typography.labelSmall, color = pillarAccent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
              }
              Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Text("${lesson.ageTier.label} • ${lesson.estimatedMinutes} min", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
              }
              if (lesson.isCustomAi) {
                Surface(shape = RoundedCornerShape(999.dp), color = WealthIndigoAccent.copy(alpha = 0.15f)) {
                  Text("AI Coach", style = MaterialTheme.typography.labelSmall, color = WealthIndigoAccent, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
              }
            }
            if (isDone) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Completed", tint = WealthEmeraldPrimary, modifier = Modifier.size(18.dp))
                if (bestScore != null) {
                  Text("$bestScore%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = WealthEmeraldPrimary)
                }
              }
            }
          }
          Text(lesson.title, style = MaterialTheme.typography.titleMedium, fontFamily = FrauncesFontFamily, fontWeight = FontWeight.Bold)
          Text(lesson.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Button(
              onClick = { onOpenLesson(lesson) },
              modifier = Modifier.heightIn(min = 48.dp).testTag("wealth_start_lesson_${lesson.id}"),
              colors = ButtonDefaults.buttonColors(containerColor = WealthEmeraldPrimary)
            ) {
              Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (isDone) "Review & Quiz" else "Start Lesson & Quiz")
            }
            if (lesson.isCustomAi) {
              IconButton(onClick = { onDeleteAiLesson(lesson.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete custom AI lesson", tint = WealthRoseAlert)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun WealthLessonRunnerDialog(
  lesson: WealthLessonModule,
  onDismiss: () -> Unit,
  onCompleteQuiz: (correct: Int, total: Int) -> Unit,
  onJumpToSimulators: () -> Unit
) {
  var phase by remember { mutableIntStateOf(0) } // 0 = Story, 1 = Scenario, 2 = Quiz, 3 = Summary
  var selectedScenarioIdx by remember { mutableStateOf<Int?>(null) }
  var currentQuestionIdx by remember { mutableIntStateOf(0) }
  var selectedOptionIdx by remember { mutableStateOf<Int?>(null) }
  var correctCount by remember { mutableIntStateOf(0) }

  com.example.familyos.ui.components.SafeAreaDialogHost(
    onDismissRequest = onDismiss,
    dismissOnClickOutside = true,
    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = maxHeight)
        .testTag("wealth_lesson_runner_dialog"),
      shape = RoundedCornerShape(26.dp),
      color = MaterialTheme.colorScheme.surface
    ) {
      Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${lesson.pillar.shortLabel} • ${lesson.ageTier.label}", style = MaterialTheme.typography.labelSmall, color = WealthEmeraldPrimary, fontWeight = FontWeight.Bold)
            Text(lesson.title, style = MaterialTheme.typography.titleLarge, fontFamily = FrauncesFontFamily, fontWeight = FontWeight.Bold)
          }
          TextButton(onClick = onDismiss) { Text("Close") }
        }

        LinearProgressIndicator(
          progress = { ((phase + 1) / 4f).coerceIn(0.25f, 1f) },
          modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
          color = WealthEmeraldPrimary
        )

        Column(
          modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          when (phase) {
            0 -> {
              Text(lesson.storySummary, style = MaterialTheme.typography.bodyLarge)
              Text("Key Family Takeaways", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              lesson.keyTakeaways.forEachIndexed { idx, takeaway ->
                Surface(shape = RoundedCornerShape(14.dp), color = WealthEmeraldPrimary.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth()) {
                  Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                      modifier = Modifier.size(24.dp).clip(CircleShape).background(WealthEmeraldPrimary),
                      contentAlignment = Alignment.Center
                    ) {
                      Text("${idx + 1}", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Text(takeaway, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                  }
                }
              }
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = WealthGoldAccent.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text("Try This Week Together", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = WealthGoldAccent)
                  Text(lesson.tryThisWeekAction, style = MaterialTheme.typography.bodySmall)
                }
              }
            }

            1 -> {
              Text("Family Decision Scenario", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = WealthIndigoAccent)
              Text(lesson.scenarioPrompt.ifBlank { "Talk through how your family would apply this lesson together!" }, style = MaterialTheme.typography.bodyLarge)
              lesson.scenarioChoices.forEachIndexed { idx, choice ->
                val isPicked = selectedScenarioIdx == idx
                val borderColor = when {
                  isPicked && choice.isRecommended -> WealthEmeraldPrimary
                  isPicked && !choice.isRecommended -> WealthGoldAccent
                  else -> MaterialTheme.colorScheme.outlineVariant
                }
                Card(
                  modifier = Modifier.fillMaxWidth().clickable { selectedScenarioIdx = idx },
                  shape = RoundedCornerShape(16.dp),
                  border = BorderStroke(if (isPicked) 2.dp else 1.dp, borderColor),
                  colors = CardDefaults.cardColors(
                    containerColor = if (isPicked) borderColor.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                  )
                ) {
                  Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(choice.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (isPicked) {
                      Text(choice.outcomeFeedback, style = MaterialTheme.typography.bodySmall, color = borderColor, fontWeight = FontWeight.Medium)
                    }
                  }
                }
              }
            }

            2 -> {
              val q = lesson.quizQuestions.getOrNull(currentQuestionIdx)
              if (q == null) {
                phase = 3
              } else {
                Text(
                  "Mastery Check ${currentQuestionIdx + 1} of ${lesson.quizQuestions.size}",
                  style = MaterialTheme.typography.labelLarge,
                  color = WealthIndigoAccent,
                  fontWeight = FontWeight.Bold
                )
                Text(q.question, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                q.options.forEachIndexed { idx, opt ->
                  val answered = selectedOptionIdx != null
                  val isPicked = selectedOptionIdx == idx
                  val isCorrect = idx == q.correctIndex
                  val bg = when {
                    !answered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    isCorrect -> WealthEmeraldPrimary.copy(alpha = 0.16f)
                    isPicked -> WealthRoseAlert.copy(alpha = 0.16f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                  }
                  Card(
                    modifier = Modifier.fillMaxWidth().clickable(enabled = !answered) {
                      selectedOptionIdx = idx
                      if (idx == q.correctIndex) correctCount++
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = bg),
                    border = BorderStroke(1.dp, if (answered && isCorrect) WealthEmeraldPrimary else MaterialTheme.colorScheme.outlineVariant)
                  ) {
                    Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                  }
                }
                if (selectedOptionIdx != null && q.explanation.isNotBlank()) {
                  Surface(shape = RoundedCornerShape(14.dp), color = WealthEmeraldPrimary.copy(alpha = 0.10f), modifier = Modifier.fillMaxWidth()) {
                    Text(q.explanation, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                  }
                }
              }
            }

            3 -> {
              val total = lesson.quizQuestions.size.coerceAtLeast(1)
              val pct = ((correctCount.toDouble() / total.toDouble()) * 100.0).toInt()
              Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = WealthGoldAccent, modifier = Modifier.size(56.dp))
                Text("Lesson Mastered!", style = MaterialTheme.typography.headlineSmall, fontFamily = FrauncesFontFamily, fontWeight = FontWeight.Bold)
                Text("Quiz Score: $correctCount / $total ($pct%)", style = MaterialTheme.typography.titleMedium, color = WealthEmeraldPrimary, fontWeight = FontWeight.Bold)
                Text(
                  "Action for this week: ${lesson.tryThisWeekAction}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onJumpToSimulators, modifier = Modifier.heightIn(min = 48.dp)) {
                  Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Apply in Wealth Simulators")
                }
              }
            }
          }
        }

        // Bottom CTA Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          when (phase) {
            0 -> Button(
              onClick = { phase = if (lesson.scenarioChoices.isNotEmpty()) 1 else if (lesson.quizQuestions.isNotEmpty()) 2 else 3 },
              modifier = Modifier.heightIn(min = 48.dp),
              colors = ButtonDefaults.buttonColors(containerColor = WealthEmeraldPrimary)
            ) { Text("Practice Scenario →") }

            1 -> Button(
              onClick = { phase = if (lesson.quizQuestions.isNotEmpty()) 2 else 3 },
              modifier = Modifier.heightIn(min = 48.dp),
              colors = ButtonDefaults.buttonColors(containerColor = WealthEmeraldPrimary)
            ) {
              Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Take Mastery Quiz →")
            }

            2 -> Button(
              enabled = selectedOptionIdx != null,
              onClick = {
                if (currentQuestionIdx < lesson.quizQuestions.lastIndex) {
                  currentQuestionIdx++
                  selectedOptionIdx = null
                } else {
                  phase = 3
                }
              },
              modifier = Modifier.heightIn(min = 48.dp),
              colors = ButtonDefaults.buttonColors(containerColor = WealthEmeraldPrimary)
            ) { Text(if (currentQuestionIdx < lesson.quizQuestions.lastIndex) "Next Question →" else "See Score →") }

            3 -> Button(
              onClick = { onCompleteQuiz(correctCount, lesson.quizQuestions.size.coerceAtLeast(1)) },
              modifier = Modifier.heightIn(min = 48.dp),
              colors = ButtonDefaults.buttonColors(containerColor = WealthEmeraldPrimary)
            ) { Text("Claim Wealth XP & Finish") }
          }
        }
      }
    }
  }
}

// =========================================================================
// 2. LIVE WEALTH SIMULATORS (COMPOUND GROWTH, DEBT PAYOFF, FI FREEDOM)
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WealthSimulatorsSectionContent(
  currencyCode: String,
  cashFlowSummary: CashFlowSummary,
  netWorthReport: HouseholdNetWorthReport,
  ecoSummary: EcoSavingsSummary,
  creditCards: List<CreditCardAccount>,
  liabilities: List<WealthLiabilityItem>
) {
  var selectedLab by remember { mutableIntStateOf(0) } // 0 = Compound, 1 = Debt, 2 = FI Freedom

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf("Compound Lab", "Debt Freedom", "FI Planner").forEachIndexed { idx, label ->
        FilterChip(
          selected = selectedLab == idx,
          onClick = { selectedLab = idx },
          label = { Text(label) },
          modifier = Modifier.weight(1f).testTag("wealth_sim_tab_$idx")
        )
      }
    }

    when (selectedLab) {
      0 -> CompoundGrowthLabCard(currencyCode = currencyCode, ecoSummary = ecoSummary)
      1 -> DebtFreedomSimulatorCard(currencyCode = currencyCode, creditCards = creditCards, liabilities = liabilities)
      else -> FiFreedomPlannerCard(
        currencyCode = currencyCode,
        cashFlowSummary = cashFlowSummary,
        netWorthReport = netWorthReport,
        ecoSummary = ecoSummary
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompoundGrowthLabCard(
  currencyCode: String,
  ecoSummary: EcoSavingsSummary
) {
  var startDollars by remember { mutableFloatStateOf(2500f) }
  var monthlyDollars by remember { mutableFloatStateOf(300f) }
  var annualReturn by remember { mutableFloatStateOf(8.0f) }
  var years by remember { mutableFloatStateOf(25f) }

  val result = remember(startDollars, monthlyDollars, annualReturn, years) {
    WealthSustainabilityEngine.simulateCompoundGrowth(
      startingCents = (startDollars * 100.0).roundToLong(),
      monthlyContributionCents = (monthlyDollars * 100.0).roundToLong(),
      annualReturnPercent = annualReturn.toDouble(),
      years = years.toInt()
    )
  }

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text("Compound Growth Lab", style = MaterialTheme.typography.titleMedium, fontFamily = FrauncesFontFamily, fontWeight = FontWeight.Bold)
      Text("Watch how steady monthly investing turns small habits into generational wealth.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

      // Quick Presets
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AssistChip(
          onClick = { startDollars = 500f; monthlyDollars = 50f; annualReturn = 8f; years = 40f },
          label = { Text("Teen Start ($50/mo, 40y)") }
        )
        AssistChip(
          onClick = { startDollars = 5000f; monthlyDollars = 500f; annualReturn = 8f; years = 25f },
          label = { Text("Family Builder ($500/mo)") }
        )
        AssistChip(
          onClick = {
            startDollars = 0f
            monthlyDollars = (ecoSummary.monthlyEcoHabitSavingsCents / 100f).coerceIn(50f, 1500f)
            annualReturn = 7.5f
            years = 20f
          },
          label = { Text("Invest Eco-Savings") }
        )
      }

      // Live Output Banner
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricSummaryTile(
          title = "Projected Total",
          value = WealthSustainabilityEngine.formatCompactCurrency(result.finalBalanceCents, currencyCode),
          subtitle = "${String.format(Locale.US, "%.1f", result.growthMultiplier)}× contributed",
          accent = WealthEmeraldPrimary,
          modifier = Modifier.weight(1f)
        )
        MetricSummaryTile(
          title = "Growth Earned",
          value = WealthSustainabilityEngine.formatCompactCurrency(result.totalGrowthEarnedCents, currencyCode),
          subtitle = "Put in: ${WealthSustainabilityEngine.formatCompactCurrency(result.totalContributedCents, currencyCode)}",
          accent = WealthIndigoAccent,
          modifier = Modifier.weight(1f)
        )
      }

      // Custom Compose Canvas Stacked Area Curve
      CompoundStackedAreaChart(points = result.points)

      // Interactive Sliders
      SliderControlRow(
        label = "Starting Deposit",
        valueText = FinanceCalculationEngine.formatCurrencyCents((startDollars * 100).roundToLong(), currencyCode),
        value = startDollars,
        onValueChange = { startDollars = it },
        valueRange = 0f..50000f
      )
      SliderControlRow(
        label = "Monthly Contribution",
        valueText = FinanceCalculationEngine.formatCurrencyCents((monthlyDollars * 100).roundToLong(), currencyCode),
        value = monthlyDollars,
        onValueChange = { monthlyDollars = it },
        valueRange = 25f..3000f
      )
      SliderControlRow(
        label = "Est. Annual Return",
        valueText = "${String.format(Locale.US, "%.1f", annualReturn)}%",
        value = annualReturn,
        onValueChange = { annualReturn = it },
        valueRange = 2f..12f
      )
      SliderControlRow(
        label = "Time Horizon",
        valueText = "${years.toInt()} years",
        value = years,
        onValueChange = { years = it },
        valueRange = 5f..40f
      )
    }
  }
}

@Composable
private fun CompoundStackedAreaChart(points: List<CompoundYearPoint>) {
  if (points.size < 2) return
  val maxVal = points.maxOf { it.totalBalanceCents }.coerceAtLeast(100L).toFloat()

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(170.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
        .padding(12.dp)
    ) {
      val w = size.width
      val h = size.height
      val stepX = w / (points.size - 1).coerceAtLeast(1)

      val totalPath = Path().apply {
        moveTo(0f, h)
        points.forEachIndexed { i, pt ->
          val x = i * stepX
          val y = h - (pt.totalBalanceCents.toFloat() / maxVal) * h
          lineTo(x, y)
        }
        lineTo(w, h)
        close()
      }
      drawPath(totalPath, color = WealthEmeraldPrimary.copy(alpha = 0.28f))

      val contribPath = Path().apply {
        moveTo(0f, h)
        points.forEachIndexed { i, pt ->
          val x = i * stepX
          val y = h - (pt.totalContributedCents.toFloat() / maxVal) * h
          lineTo(x, y)
        }
        lineTo(w, h)
        close()
      }
      drawPath(contribPath, color = WealthIndigoAccent.copy(alpha = 0.35f))

      val totalLine = Path().apply {
        points.forEachIndexed { i, pt ->
          val x = i * stepX
          val y = h - (pt.totalBalanceCents.toFloat() / maxVal) * h
          if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
      }
      drawPath(totalLine, color = WealthEmeraldPrimary, style = Stroke(width = 5f, cap = StrokeCap.Round))

      val contribLine = Path().apply {
        points.forEachIndexed { i, pt ->
          val x = i * stepX
          val y = h - (pt.totalContributedCents.toFloat() / maxVal) * h
          if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
      }
      drawPath(contribLine, color = WealthIndigoAccent, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(WealthIndigoAccent))
        Text("Your Contributions", style = MaterialTheme.typography.labelSmall)
      }
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(WealthEmeraldPrimary))
        Text("Compound Growth", style = MaterialTheme.typography.labelSmall)
      }
      Text("Year 0 → ${points.lastOrNull()?.year ?: 0}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun DebtFreedomSimulatorCard(
  currencyCode: String,
  creditCards: List<CreditCardAccount>,
  liabilities: List<WealthLiabilityItem>
) {
  var extraMonthlyDollars by remember { mutableFloatStateOf(200f) }
  val hasRealDebts = remember(creditCards, liabilities) {
    creditCards.any { it.statementBalanceCents > 0L } || liabilities.any { it.balanceCents > 0L }
  }
  val debtInputs = remember(creditCards, liabilities) {
    WealthSustainabilityEngine.buildCombinedDebtInputs(creditCards, liabilities)
  }
  val comparison = remember(debtInputs, extraMonthlyDollars) {
    WealthSustainabilityEngine.compareDebtPayoff(debtInputs, (extraMonthlyDollars * 100.0).roundToLong())
  }

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text("Debt Freedom Comparator", style = MaterialTheme.typography.titleMedium, fontFamily = FrauncesFontFamily, fontWeight = FontWeight.Bold)
      Text(
        text = if (hasRealDebts) {
          "Pre-loaded with ${debtInputs.size} active household card/loan balance(s) totaling ${FinanceCalculationEngine.formatCurrencyCents(comparison.totalDebtCents, currencyCode)}."
        } else {
          "Your tracked debts are $0 — exploring an educational sample debt scenario so your family can practice Avalanche vs. Snowball!"
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      SliderControlRow(
        label = "Extra Monthly Attack Payment",
        valueText = "+${FinanceCalculationEngine.formatCurrencyCents((extraMonthlyDollars * 100).roundToLong(), currencyCode)}/mo",
        value = extraMonthlyDollars,
        onValueChange = { extraMonthlyDollars = it },
        valueRange = 0f..1500f
      )

      val interestSavedByAvalanche = (comparison.baselineMinimumInterestCents - comparison.avalanche.totalInterestPaidCents).coerceAtLeast(0L)
      val monthsSaved = (comparison.baselineMinimumOnlyMonths - comparison.avalanche.monthsToDebtFree).coerceAtLeast(0)

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = WealthEmeraldPrimary.copy(alpha = 0.12f),
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          text = "Adding +${FinanceCalculationEngine.formatCurrencyCents((extraMonthlyDollars * 100).roundToLong(), currencyCode)}/mo saves ${FinanceCalculationEngine.formatCurrencyCents(interestSavedByAvalanche, currencyCode)} in interest and finishes $monthsSaved months sooner than minimums!",
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.SemiBold,
          color = WealthEmeraldPrimary,
          modifier = Modifier.padding(12.dp)
        )
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DebtOutcomeCard(
          outcome = comparison.avalanche,
          badge = "Lowest Cost",
          currencyCode = currencyCode,
          accent = WealthEmeraldPrimary,
          modifier = Modifier.weight(1f)
        )
        DebtOutcomeCard(
          outcome = comparison.snowball,
          badge = "Fastest Win",
          currencyCode = currencyCode,
          accent = WealthIndigoAccent,
          modifier = Modifier.weight(1f)
        )
      }
    }
  }
}

@Composable
private fun DebtOutcomeCard(
  outcome: DebtStrategyOutcome,
  badge: String,
  currencyCode: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = accent.copy(alpha = 0.08f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
    modifier = modifier
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(badge.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent)
      Text(outcome.strategyName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      Text("Debt-Free: ${WealthSustainabilityEngine.formatMonthsAsYearsMonths(outcome.monthsToDebtFree)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
      Text("Interest: ${FinanceCalculationEngine.formatCurrencyCents(outcome.totalInterestPaidCents, currencyCode)}", style = MaterialTheme.typography.labelSmall)
      Text("First Win: ${outcome.firstDebtPaidMonths} mo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      if (outcome.payoffOrderNames.isNotEmpty()) {
        Text("Order: ${outcome.payoffOrderNames.take(3).joinToString(" → ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}

@Composable
private fun FiFreedomPlannerCard(
  currencyCode: String,
  cashFlowSummary: CashFlowSummary,
  netWorthReport: HouseholdNetWorthReport,
  ecoSummary: EcoSavingsSummary
) {
  val initialExp = remember(cashFlowSummary) {
    val live = (cashFlowSummary.monthlyRecurringBillsCents + cashFlowSummary.foodBudgetMonthlyCents + cashFlowSummary.monthlyCardPlannedPayCents) / 100f
    if (live >= 1000f) live.coerceIn(1000f, 15000f) else 4000f
  }
  val initialInvest = remember(cashFlowSummary) {
    val live = (cashFlowSummary.estimatedMonthlySurplusCents / 100f)
    if (live >= 200f) live.coerceIn(200f, 6000f) else 800f
  }

  var monthlyExpDollars by remember { mutableFloatStateOf(initialExp) }
  var monthlyInvestDollars by remember { mutableFloatStateOf(initialInvest) }
  var expectedReturn by remember { mutableFloatStateOf(7.5f) }
  var ecoRedirectDollars by remember { mutableFloatStateOf((ecoSummary.monthlyEcoHabitSavingsCents / 100f).coerceIn(50f, 1000f)) }

  val currentInvestable = (netWorthReport.financeTrackedInvestmentsCents + netWorthReport.longTermAssetsCents).coerceAtLeast(0L)
  val fi = remember(monthlyExpDollars, currentInvestable, monthlyInvestDollars, expectedReturn, ecoRedirectDollars) {
    WealthSustainabilityEngine.simulateFinancialIndependence(
      monthlyExpensesCents = (monthlyExpDollars * 100.0).roundToLong(),
      currentInvestableCents = currentInvestable,
      monthlyInvestmentCents = (monthlyInvestDollars * 100.0).roundToLong(),
      annualReturnPercent = expectedReturn.toDouble(),
      monthlyEcoSavingsRedirectCents = (ecoRedirectDollars * 100.0).roundToLong()
    )
  }

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text("Financial Independence (Freedom) Planner", style = MaterialTheme.typography.titleMedium, fontFamily = FrauncesFontFamily, fontWeight = FontWeight.Bold)
      Text("Estimates your 25× Core Freedom Number and shows how lower waste speeds up independence.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricSummaryTile(
          title = "Lean FI (80%)",
          value = WealthSustainabilityEngine.formatCompactCurrency(fi.leanFiTargetCents, currencyCode),
          subtitle = "Essential living",
          accent = Color(0xFF0F766E),
          modifier = Modifier.weight(1f)
        )
        MetricSummaryTile(
          title = "Core FI (25×)",
          value = WealthSustainabilityEngine.formatCompactCurrency(fi.coreFiTargetCents, currencyCode),
          subtitle = "${String.format(Locale.US, "%.1f", fi.estimatedYearsToCoreFi)} yrs est.",
          accent = WealthEmeraldPrimary,
          modifier = Modifier.weight(1f)
        )
        MetricSummaryTile(
          title = "Abundant FI",
          value = WealthSustainabilityEngine.formatCompactCurrency(fi.abundantFiTargetCents, currencyCode),
          subtitle = "125% comfort",
          accent = WealthGoldAccent,
          modifier = Modifier.weight(1f)
        )
      }

      LinearProgressIndicator(
        progress = { (fi.percentToCoreFi / 100f).coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
        color = WealthEmeraldPrimary
      )
      Text(
        "Current Investable Assets: ${WealthSustainabilityEngine.formatCompactCurrency(fi.currentInvestableCents, currencyCode)} (${fi.percentToCoreFi}% toward Core FI)",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      if (fi.yearsSavedWithEcoRedirect >= 0.2) {
        Surface(shape = RoundedCornerShape(14.dp), color = WealthEmeraldPrimary.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "Eco-Freedom Boost: Cutting & investing ${FinanceCalculationEngine.formatCurrencyCents((ecoRedirectDollars * 100).roundToLong(), currencyCode)}/mo of household waste trims ~${String.format(Locale.US, "%.1f", fi.yearsSavedWithEcoRedirect)} years off your Freedom Date!",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = WealthEmeraldPrimary,
            modifier = Modifier.padding(12.dp)
          )
        }
      }

      SliderControlRow(
        label = "Monthly Living Expenses",
        valueText = FinanceCalculationEngine.formatCurrencyCents((monthlyExpDollars * 100).roundToLong(), currencyCode),
        value = monthlyExpDollars,
        onValueChange = { monthlyExpDollars = it },
        valueRange = 1200f..15000f
      )
      SliderControlRow(
        label = "Monthly Wealth Investment",
        valueText = FinanceCalculationEngine.formatCurrencyCents((monthlyInvestDollars * 100).roundToLong(), currencyCode),
        value = monthlyInvestDollars,
        onValueChange = { monthlyInvestDollars = it },
        valueRange = 100f..6000f
      )
      SliderControlRow(
        label = "Eco/Waste Savings Redirected",
        valueText = "+${FinanceCalculationEngine.formatCurrencyCents((ecoRedirectDollars * 100).roundToLong(), currencyCode)}/mo",
        value = ecoRedirectDollars,
        onValueChange = { ecoRedirectDollars = it },
        valueRange = 0f..1000f
      )
      SliderControlRow(
        label = "Est. Real Annual Return",
        valueText = "${String.format(Locale.US, "%.1f", expectedReturn)}%",
        value = expectedReturn,
        onValueChange = { expectedReturn = it },
        valueRange = 4f..11f
      )
    }
  }
}

@Composable
private fun SliderControlRow(
  label: String,
  valueText: String,
  value: Float,
  onValueChange: (Float) -> Unit,
  valueRange: ClosedFloatingPointRange<Float>
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(valueText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
    Slider(value = value, onValueChange = onValueChange, valueRange = valueRange)
  }
}
