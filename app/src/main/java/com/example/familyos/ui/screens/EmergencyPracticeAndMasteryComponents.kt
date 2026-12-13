package com.example.familyos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.EmergencyReadinessEngine
import com.example.familyos.model.EmergencyFlashcard
import com.example.familyos.model.EmergencyQuizQuestion
import com.example.familyos.model.EmergencyReadinessSnapshot
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FlashcardRating
import com.example.familyos.model.MasteryTier
import com.example.familyos.model.MemberReadinessSummary

@Composable
fun EmergencyPracticeAndMasteryTab(
  snapshot: EmergencyReadinessSnapshot,
  familyMembers: List<FamilyMember>,
  memberSummaries: List<MemberReadinessSummary>,
  onRateFlashcard: (cardId: String, rating: FlashcardRating) -> Unit,
  onRecordQuizAttempt: (scenarioId: String, correct: Int, total: Int) -> Unit,
  onStartScenarioDrill: (scenarioId: String) -> Unit
) {
  var selectedScenarioId by remember { mutableStateOf<String?>(null) }
  var practiceMode by remember { mutableIntStateOf(0) } // 0 = Flashcards, 1 = Memory Quiz, 2 = Mastery & Streaks

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Sub-mode switcher
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      FilterChip(
        selected = practiceMode == 0,
        onClick = { practiceMode = 0 },
        leadingIcon = { Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(18.dp)) },
        label = { Text("Flashcards") },
        modifier = Modifier.testTag("practice_mode_flashcards")
      )
      FilterChip(
        selected = practiceMode == 1,
        onClick = { practiceMode = 1 },
        leadingIcon = { Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp)) },
        label = { Text("Quiz") },
        modifier = Modifier.testTag("practice_mode_quiz")
      )
      FilterChip(
        selected = practiceMode == 2,
        onClick = { practiceMode = 2 },
        leadingIcon = { Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp)) },
        label = { Text("Mastery") },
        modifier = Modifier.testTag("practice_mode_mastery")
      )
    }

    if (practiceMode != 2) {
      // Scenario Filter Row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(
          selected = selectedScenarioId == null,
          onClick = { selectedScenarioId = null },
          label = { Text("All Scenarios") }
        )
        snapshot.scenarios.forEach { sc ->
          FilterChip(
            selected = selectedScenarioId == sc.id,
            onClick = { selectedScenarioId = sc.id },
            label = { Text(sc.category.shortLabel + ": " + sc.title.take(18)) }
          )
        }
      }
    }

    when (practiceMode) {
      0 -> {
        val deck = remember(snapshot.flashcards, selectedScenarioId) {
          val filtered = if (selectedScenarioId == null) snapshot.flashcards
          else snapshot.flashcards.filter { it.scenarioId == selectedScenarioId }
          filtered.sortedBy { it.nextReviewAtMillis }
        }
        FlashcardReflexDeck(
          cards = deck,
          onRate = onRateFlashcard
        )
      }
      1 -> {
        val questions = remember(snapshot.quizQuestions, selectedScenarioId) {
          if (selectedScenarioId == null) snapshot.quizQuestions
          else snapshot.quizQuestions.filter { it.scenarioId == selectedScenarioId }
        }
        MemoryQuizRunnerCard(
          scenarioId = selectedScenarioId ?: snapshot.scenarios.firstOrNull()?.id.orEmpty(),
          questions = questions,
          onComplete = onRecordQuizAttempt
        )
      }
      else -> {
        FamilyMasteryAndStreaksPanel(
          snapshot = snapshot,
          familyMembers = familyMembers,
          memberSummaries = memberSummaries,
          onStartScenarioDrill = onStartScenarioDrill
        )
      }
    }
  }
}

@Composable
private fun FlashcardReflexDeck(
  cards: List<EmergencyFlashcard>,
  onRate: (cardId: String, rating: FlashcardRating) -> Unit
) {
  if (cards.isEmpty()) {
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      shape = RoundedCornerShape(20.dp)
    ) {
      Text(
        text = "No flashcards in this filter yet. Generate a custom AI scenario or switch to All Scenarios.",
        modifier = Modifier.padding(18.dp),
        style = MaterialTheme.typography.bodyMedium
      )
    }
    return
  }

  var index by remember(cards.size) { mutableIntStateOf(0) }
  val safeIndex = index.coerceIn(0, cards.lastIndex)
  val card = cards[safeIndex]
  var isFlipped by remember(card.id, safeIndex) { mutableStateOf(false) }
  val now = System.currentTimeMillis()
  val dueCount = cards.count { it.nextReviewAtMillis <= now }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "Card ${safeIndex + 1} of ${cards.size}",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold
      )
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(10.dp)
      ) {
        Text(
          text = "$dueCount due for review",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
      }
    }

    Card(
      modifier = Modifier
        .fillMaxWidth()
        .clickable { isFlipped = !isFlipped }
        .testTag("flashcard_flip_surface"),
      colors = CardDefaults.cardColors(
        containerColor = if (isFlipped) {
          MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
          MaterialTheme.colorScheme.surfaceContainerLow
        }
      ),
      border = BorderStroke(
        width = 1.5.dp,
        color = if (isFlipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
      ),
      shape = RoundedCornerShape(24.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(10.dp)
          ) {
            Text(
              text = card.category.shortLabel.uppercase(),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
          Text(
            text = if (isFlipped) "ANSWER REVEALED" else "TAP CARD TO REVEAL",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
          )
        }

        Text(
          text = card.prompt,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )

        if (isFlipped) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(MaterialTheme.colorScheme.surface)
              .padding(16.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = card.answer,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
              )
              if (card.kidHint.isNotBlank()) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(Icons.Default.ChildCare, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                  Text(
                    text = "Kid Memory Cue: ${card.kidHint}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.SemiBold
                  )
                }
              }
            }
          }
        } else {
          Spacer(Modifier.height(12.dp))
          FilledTonalButton(
            onClick = { isFlipped = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
          ) {
            Text("Reveal Answer & Rate Recall")
          }
        }
      }
    }

    if (isFlipped) {
      Text(
        text = "How fast did you remember?",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = {
            onRate(card.id, FlashcardRating.STILL_LEARNING)
            isFlipped = false
            index = (safeIndex + 1) % cards.size
          },
          modifier = Modifier
            .weight(1f)
            .testTag("flashcard_rate_learning"),
          shape = RoundedCornerShape(14.dp)
        ) {
          Text("Learning", maxLines = 1)
        }
        FilledTonalButton(
          onClick = {
            onRate(card.id, FlashcardRating.GOT_IT)
            isFlipped = false
            index = (safeIndex + 1) % cards.size
          },
          modifier = Modifier
            .weight(1f)
            .testTag("flashcard_rate_got_it"),
          shape = RoundedCornerShape(14.dp)
        ) {
          Text("Got It", maxLines = 1)
        }
        Button(
          onClick = {
            onRate(card.id, FlashcardRating.INSTANT_REFLEX)
            isFlipped = false
            index = (safeIndex + 1) % cards.size
          },
          modifier = Modifier
            .weight(1f)
            .testTag("flashcard_rate_reflex"),
          shape = RoundedCornerShape(14.dp)
        ) {
          Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
          Text("Reflex!", maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun MemoryQuizRunnerCard(
  scenarioId: String,
  questions: List<EmergencyQuizQuestion>,
  onComplete: (scenarioId: String, correct: Int, total: Int) -> Unit
) {
  if (questions.isEmpty()) {
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      shape = RoundedCornerShape(20.dp)
    ) {
      Text(
        text = "No quiz questions available for this filter.",
        modifier = Modifier.padding(18.dp)
      )
    }
    return
  }

  val activeBatch = remember(questions) { questions.take(6) }
  var qIndex by remember(activeBatch) { mutableIntStateOf(0) }
  var selectedChoice by remember(activeBatch, qIndex) { mutableStateOf<Int?>(null) }
  var correctCount by remember(activeBatch) { mutableIntStateOf(0) }
  var finished by remember(activeBatch) { mutableStateOf(false) }

  if (finished) {
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
      shape = RoundedCornerShape(24.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(42.dp))
        Text(
          text = "Quiz Complete: $correctCount / ${activeBatch.size}",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.ExtraBold
        )
        Text(
          text = if (correctCount == activeBatch.size) {
            "Perfect score! Your emergency reflexes are razor sharp."
          } else {
            "Great practice! Review any tricky items in Flashcards and try again."
          },
          style = MaterialTheme.typography.bodyMedium
        )
        Button(
          onClick = {
            qIndex = 0
            selectedChoice = null
            correctCount = 0
            finished = false
          },
          modifier = Modifier.testTag("quiz_restart_button"),
          shape = RoundedCornerShape(14.dp)
        ) {
          Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Retake Quiz")
        }
      }
    }
    return
  }

  val q = activeBatch[qIndex]
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(22.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = "Question ${qIndex + 1} of ${activeBatch.size}",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = "Score: $correctCount",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold
        )
      }

      Text(
        text = q.question,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
      )

      q.options.forEachIndexed { optIdx, optText ->
        val answered = selectedChoice != null
        val isSelected = selectedChoice == optIdx
        val isCorrect = optIdx == q.correctIndex
        val containerColor = when {
          answered && isCorrect -> MaterialTheme.colorScheme.primaryContainer
          answered && isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
          else -> MaterialTheme.colorScheme.surface
        }
        val borderColor = when {
          answered && isCorrect -> MaterialTheme.colorScheme.primary
          answered && isSelected && !isCorrect -> MaterialTheme.colorScheme.error
          else -> MaterialTheme.colorScheme.outlineVariant
        }
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !answered) {
              selectedChoice = optIdx
              if (optIdx == q.correctIndex) correctCount++
            }
            .testTag("quiz_option_$optIdx"),
          shape = RoundedCornerShape(14.dp),
          color = containerColor,
          border = BorderStroke(1.5.dp, borderColor)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Text(
              text = "${('A' + optIdx)}.",
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
            Text(
              text = optText,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f)
            )
            if (answered && isCorrect) {
              Icon(Icons.Default.CheckCircle, contentDescription = "Correct", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
          }
        }
      }

      if (selectedChoice != null) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
          shape = RoundedCornerShape(14.dp)
        ) {
          Text(
            text = q.explanation,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp)
          )
        }
        Button(
          onClick = {
            if (qIndex == activeBatch.lastIndex) {
              finished = true
              onComplete(scenarioId, correctCount, activeBatch.size)
            } else {
              qIndex++
              selectedChoice = null
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("quiz_next_button"),
          shape = RoundedCornerShape(14.dp)
        ) {
          Text(if (qIndex == activeBatch.lastIndex) "See Results & Log Mastery" else "Next Question")
        }
      }
    }
  }
}

@Composable
private fun FamilyMasteryAndStreaksPanel(
  snapshot: EmergencyReadinessSnapshot,
  familyMembers: List<FamilyMember>,
  memberSummaries: List<MemberReadinessSummary>,
  onStartScenarioDrill: (scenarioId: String) -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text(
      text = "Family Muscle-Memory Leaderboard",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold
    )

    memberSummaries.forEach { summary ->
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = summary.memberName.take(1).uppercase(),
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer
                )
              }
              Column {
                Text(summary.memberName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  text = "${summary.tier.label} • ${summary.totalDrillsCompleted} drills • ${summary.masteredScenarioCount}/${summary.totalScenarioCount} confident",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "${summary.overallMasteryScore}%",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
              )
              if (summary.streakCount > 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(14.dp))
                  Text("${summary.streakCount} streak", style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
          LinearProgressIndicator(
            progress = { summary.overallMasteryScore / 100f },
            modifier = Modifier
              .fillMaxWidth()
              .height(7.dp)
              .clip(RoundedCornerShape(6.dp))
          )
        }
      }
    }

    // Per-Scenario Freshness Breakdown
    val focusMember = familyMembers.firstOrNull() ?: FamilyMember(id = "household_default", name = "Household", role = "Parent")
    Text(
      text = "Scenario Freshness & Reflex Status",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold
    )
    snapshot.scenarios.forEach { sc ->
      val m = EmergencyReadinessEngine.computeMemberScenarioMastery(focusMember, sc, snapshot)
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(sc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
              text = "${m.tier.label} (${m.computedScore}%) • ${m.drillCount} drill${if (m.drillCount == 1) "" else "s"}" +
                (m.bestElapsedSeconds?.let { " • Best ${it}s" } ?: ""),
              style = MaterialTheme.typography.bodySmall,
              color = if (m.needsRefresh) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          FilledTonalButton(
            onClick = { onStartScenarioDrill(sc.id) },
            shape = RoundedCornerShape(12.dp)
          ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (m.tier == MasteryTier.MUSCLE_MEMORY) "Refresh" else "Drill")
          }
        }
      }
    }
  }
}
