package com.example.familyos.relationships.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.CommunicationMasteryEngine
import com.example.familyos.model.*
import com.example.familyos.ui.delegates.CustomLessonUiState
import com.example.ui.theme.FrauncesFontFamily

// =========================================================================
// LENS 2: 6-PILLAR ACADEMY, SCENARIO QUIZZES, FLASHCARDS & CUSTOM AI LESSONS
// =========================================================================
@Composable
internal fun CommunicationAcademySection(
  ageTier: CommunicationAgeTier,
  lessons: List<CommunicationLessonModule>,
  completedLessonIds: Set<String>,
  quizBestScores: Map<String, Int>,
  customLessonState: CustomLessonUiState,
  onCompleteLessonQuiz: (CommunicationLessonModule, Int, Int) -> Unit,
  onDeleteCustomLesson: (String) -> Unit,
  onGenerateCustomLesson: (String) -> Unit,
  onSaveCustomLesson: () -> Unit,
  onClearCustomPreview: () -> Unit
) {
  var selectedPillar by remember { mutableStateOf<CommunicationPillar?>(null) }
  var showFlashcards by remember { mutableStateOf(false) }
  var flashcardIndex by remember { mutableIntStateOf(0) }
  var flashcardFlipped by remember { mutableStateOf(false) }
  var activeLessonId by remember { mutableStateOf<String?>(null) }
  var customTopicInput by remember { mutableStateOf("") }

  val tierLessons = remember(lessons, ageTier, selectedPillar) {
    lessons.filter { it.ageTier == ageTier && (selectedPillar == null || it.pillar == selectedPillar) }
  }
  val flashcards = remember(selectedPillar) {
    val all = CommunicationMasteryEngine.builtInFlashcards()
    if (selectedPillar == null) all else all.filter { it.pillar == selectedPillar }.ifEmpty { all }
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Sub-mode Toggle: Lessons & Quizzes vs. Rhetoric Flashcards
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = !showFlashcards,
        onClick = { showFlashcards = false },
        label = { Text("6-Pillar Lessons (${tierLessons.size})") },
        leadingIcon = { Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(16.dp)) },
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("comm_academy_mode_lessons")
      )
      FilterChip(
        selected = showFlashcards,
        onClick = { showFlashcards = true },
        label = { Text("Flashcards (${flashcards.size})") },
        leadingIcon = { Icon(Icons.Filled.Flip, contentDescription = null, modifier = Modifier.size(16.dp)) },
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("comm_academy_mode_flashcards")
      )
    }

    // Pillar Filter Strip
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      item {
        FilterChip(
          selected = selectedPillar == null,
          onClick = { selectedPillar = null },
          label = { Text("All 6 Pillars") },
          modifier = Modifier.testTag("comm_pillar_filter_all")
        )
      }
      items(CommunicationPillar.entries, key = { it.name }) { pillar ->
        FilterChip(
          selected = selectedPillar == pillar,
          onClick = { selectedPillar = pillar },
          label = { Text(pillar.shortLabel) },
          modifier = Modifier.testTag("comm_pillar_filter_${pillar.name.lowercase()}")
        )
      }
    }

    if (showFlashcards) {
      val card = flashcards[flashcardIndex % flashcards.size]
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(22.dp))
          .clickable { flashcardFlipped = !flashcardFlipped }
          .testTag("comm_flashcard_surface"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
          containerColor = if (flashcardFlipped) SalonIndigo.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.5.dp, if (flashcardFlipped) SalonIndigo else SalonGold.copy(alpha = 0.55f))
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "${card.pillar.shortLabel.uppercase()} • ${card.ageTier.shortLabel.uppercase()}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = SalonBurgundy
            )
            Text(
              text = "${(flashcardIndex % flashcards.size) + 1} / ${flashcards.size}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Text(
            text = if (flashcardFlipped) card.backAnswer else card.frontPrompt,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FrauncesFontFamily),
            fontWeight = FontWeight.Bold
          )
          if (flashcardFlipped) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = SalonSage.copy(alpha = 0.1f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                text = "Example: ${card.realWorldExample}",
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                modifier = Modifier.padding(12.dp)
              )
            }
          } else {
            Text(
              text = "Tap card to reveal answer & exact phrasing →",
              style = MaterialTheme.typography.labelMedium,
              color = SalonGold
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            OutlinedButton(
              onClick = {
                flashcardFlipped = false
                flashcardIndex = if (flashcardIndex <= 0) flashcards.lastIndex else flashcardIndex - 1
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("comm_flashcard_prev")
            ) { Text("Previous") }
            FilledTonalButton(
              onClick = { flashcardFlipped = !flashcardFlipped },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("comm_flashcard_flip")
            ) { Text(if (flashcardFlipped) "Show Prompt" else "Reveal") }
            Button(
              onClick = {
                flashcardFlipped = false
                flashcardIndex = (flashcardIndex + 1) % flashcards.size
              },
              colors = ButtonDefaults.buttonColors(containerColor = SalonIndigo),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("comm_flashcard_next")
            ) { Text("Next") }
          }
        }
      }
    } else {
      // Custom AI Lesson Generator Card
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SalonIndigo.copy(alpha = 0.06f)),
        border = BorderStroke(1.dp, SalonIndigo.copy(alpha = 0.25f))
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SalonGold, modifier = Modifier.size(18.dp))
            Text(
              text = "Build a Custom ${ageTier.shortLabel} Lesson with AI",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = SalonIndigo
            )
          }
          OutlinedTextField(
            value = customTopicInput,
            onValueChange = { customTopicInput = it },
            label = { Text("e.g., Speaking calmly in interviews, handling teasing, leading group projects") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("comm_custom_lesson_input")
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
          ) {
            Button(
              onClick = { onGenerateCustomLesson(customTopicInput) },
              enabled = !customLessonState.isGenerating && customTopicInput.isNotBlank(),
              colors = ButtonDefaults.buttonColors(containerColor = SalonIndigo),
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("comm_generate_custom_lesson_btn")
            ) {
              if (customLessonState.isGenerating) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Creating...")
              } else {
                Text("Generate Lesson")
              }
            }
          }
          customLessonState.errorMessage?.let { err ->
            Text(text = err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
          }
          customLessonState.previewLesson?.let { preview ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, SalonGold),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = "Preview: ${preview.title}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold
                )
                Text(text = preview.coreConcept, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(onClick = onClearCustomPreview) { Text("Discard") }
                  Button(
                    onClick = {
                      onSaveCustomLesson()
                      customTopicInput = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SalonSage),
                    modifier = Modifier.testTag("comm_save_custom_lesson_btn")
                  ) { Text("Add to Academy") }
                }
              }
            }
          }
        }
      }

      // Lesson Cards
      tierLessons.forEach { lesson ->
        val isExpanded = activeLessonId == lesson.id
        val isCompleted = lesson.id in completedLessonIds
        val bestScore = quizBestScores[lesson.id]

        InteractiveLessonCard(
          lesson = lesson,
          isExpanded = isExpanded,
          isCompleted = isCompleted,
          bestScore = bestScore,
          onToggleExpand = { activeLessonId = if (isExpanded) null else lesson.id },
          onCompleteQuiz = { correct, total -> onCompleteLessonQuiz(lesson, correct, total) },
          onDeleteCustom = if (lesson.isAiGenerated) ({ onDeleteCustomLesson(lesson.id) }) else null
        )
      }
    }
  }
}

@Composable
private fun InteractiveLessonCard(
  lesson: CommunicationLessonModule,
  isExpanded: Boolean,
  isCompleted: Boolean,
  bestScore: Int?,
  onToggleExpand: () -> Unit,
  onCompleteQuiz: (Int, Int) -> Unit,
  onDeleteCustom: (() -> Unit)?
) {
  var selectedScenarioIndex by remember(lesson.id) { mutableStateOf<Int?>(null) }
  var selectedQuizAnswers by remember(lesson.id) { mutableStateOf<Map<Int, Int>>(emptyMap()) }
  var quizSubmitted by remember(lesson.id) { mutableStateOf(false) }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("comm_lesson_card_${lesson.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      1.dp,
      if (isCompleted) SalonSage.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
    )
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(onClick = onToggleExpand),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = lesson.pillar.shortLabel.uppercase(),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = SalonBurgundy
            )
            if (isCompleted) {
              Icon(Icons.Filled.CheckCircle, contentDescription = "Completed", tint = SalonSage, modifier = Modifier.size(15.dp))
              bestScore?.let {
                Text("$it%", style = MaterialTheme.typography.labelSmall, color = SalonSage, fontWeight = FontWeight.Bold)
              }
            }
          }
          Text(
            text = lesson.title,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = FrauncesFontFamily),
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "${lesson.subtitle} • ${lesson.estimatedMinutes} min",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (onDeleteCustom != null) {
            IconButton(onClick = onDeleteCustom) {
              Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete custom lesson", tint = MaterialTheme.colorScheme.error)
            }
          }
          Icon(
            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = if (isExpanded) "Collapse lesson" else "Expand lesson"
          )
        }
      }

      AnimatedVisibility(visible = isExpanded) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          HorizontalDivider()
          Text(text = lesson.coreConcept, style = MaterialTheme.typography.bodyMedium)

          // Key Principles
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Key Principles", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = SalonIndigo)
            lesson.keyPrinciples.forEach { p ->
              Text("• $p", style = MaterialTheme.typography.bodySmall)
            }
          }

          // Weak vs Strong Phrasing Swaps
          if (lesson.phrasingSwaps.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("Weak vs. High-Respect Phrasing", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = SalonIndigo)
              lesson.phrasingSwaps.forEach { swap ->
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Avoid: \"${swap.weakPhrase}\"", style = MaterialTheme.typography.bodySmall, color = SalonBurgundy)
                    Text("Upgrade: \"${swap.strongPhrase}\"", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = SalonSage)
                    if (swap.whyItLandsBetter.isNotBlank()) {
                      Text(swap.whyItLandsBetter, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                }
              }
            }
          }

          // Branching Real-World Scenario
          if (lesson.scenarioPrompt.isNotBlank() && lesson.scenarioChoices.isNotEmpty()) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = SalonGold.copy(alpha = 0.08f),
              border = BorderStroke(1.dp, SalonGold.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("REAL-LIFE SCENARIO", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SalonGold)
                Text(lesson.scenarioPrompt, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                lesson.scenarioChoices.forEachIndexed { idx, choice ->
                  val picked = selectedScenarioIndex == idx
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                      picked && choice.isRecommended -> SalonSage.copy(alpha = 0.16f)
                      picked -> SalonBurgundy.copy(alpha = 0.12f)
                      else -> MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                      1.dp,
                      if (picked) (if (choice.isRecommended) SalonSage else SalonBurgundy)
                      else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .clickable { selectedScenarioIndex = idx }
                  ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                      Text(choice.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                      if (picked) {
                        Text(
                          text = choice.feedback,
                          style = MaterialTheme.typography.labelSmall,
                          color = if (choice.isRecommended) SalonSage else SalonBurgundy,
                          fontWeight = FontWeight.Bold
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          // Quick Mastery Quiz
          if (lesson.quizQuestions.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("Mastery Check", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = SalonIndigo)
              lesson.quizQuestions.forEachIndexed { qIdx, q ->
                Text("${qIdx + 1}. ${q.question}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                q.options.forEachIndexed { oIdx, option ->
                  val isPicked = selectedQuizAnswers[qIdx] == oIdx
                  val isCorrect = oIdx == q.correctIndex
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                      quizSubmitted && isCorrect -> SalonSage.copy(alpha = 0.18f)
                      quizSubmitted && isPicked && !isCorrect -> SalonBurgundy.copy(alpha = 0.14f)
                      isPicked -> SalonIndigo.copy(alpha = 0.12f)
                      else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    },
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .clickable(enabled = !quizSubmitted) {
                        selectedQuizAnswers = selectedQuizAnswers + (qIdx to oIdx)
                      }
                  ) {
                    Text(
                      text = option,
                      style = MaterialTheme.typography.bodySmall,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                  }
                }
                if (quizSubmitted) {
                  Text(q.explanation, style = MaterialTheme.typography.labelSmall, color = SalonSage)
                }
              }
              Button(
                onClick = {
                  quizSubmitted = true
                  val correct = lesson.quizQuestions.indices.count { i ->
                    selectedQuizAnswers[i] == lesson.quizQuestions[i].correctIndex
                  }
                  onCompleteQuiz(correct, lesson.quizQuestions.size)
                },
                enabled = !quizSubmitted && selectedQuizAnswers.size == lesson.quizQuestions.size,
                colors = ButtonDefaults.buttonColors(containerColor = SalonIndigo),
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("comm_submit_quiz_${lesson.id}")
              ) {
                Text(if (quizSubmitted) "Mastery Recorded" else "Submit & Earn Eloquence XP")
              }
            }
          }

          if (lesson.tryTodayAction.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = SalonSage.copy(alpha = 0.10f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                text = "Try Today: ${lesson.tryTodayAction}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = SalonSage,
                modifier = Modifier.padding(10.dp)
              )
            }
          }
        }
      }
    }
  }
}

// =========================================================================
// LENS 3: 18-CARD ETHICAL SOCIAL PSYCHOLOGY TECHNIQUE DECK
// =========================================================================
@Composable
internal fun CommunicationPsychologyDeckSection(
  acceptedIds: Set<String>,
  masteredIds: Set<String>,
  reflections: Map<String, String>,
  onAcceptChallenge: (PsychologyTechniqueCard) -> Unit,
  onCompleteChallenge: (PsychologyTechniqueCard, String) -> Unit
) {
  val context = LocalContext.current
  val allCards = remember { CommunicationMasteryEngine.builtInPsychologyDeck() }
  var selectedCategory by remember { mutableStateOf<PsychologyCategory?>(null) }
  var expandedCardId by remember { mutableStateOf<String?>(allCards.firstOrNull()?.id) }

  val filteredCards = remember(allCards, selectedCategory) {
    if (selectedCategory == null) allCards else allCards.filter { it.category == selectedCategory }
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Ethical Influence Charter Banner
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = SalonIndigo.copy(alpha = 0.08f),
      border = BorderStroke(1.dp, SalonIndigo.copy(alpha = 0.25f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier.padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(Icons.Filled.Shield, contentDescription = null, tint = SalonIndigo, modifier = Modifier.size(22.dp))
        Column {
          Text(
            text = "Ethical Influence & Manipulation Defense Deck",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = SalonIndigo
          )
          Text(
            text = "${masteredIds.size}/${allCards.size} techniques mastered • Every technique builds genuine trust & teaches how to spot misuse.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }

    // Category Filter Chips
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      item {
        FilterChip(
          selected = selectedCategory == null,
          onClick = { selectedCategory = null },
          label = { Text("All (${allCards.size})") },
          modifier = Modifier.testTag("comm_psych_cat_all")
        )
      }
      items(PsychologyCategory.entries, key = { it.name }) { cat ->
        FilterChip(
          selected = selectedCategory == cat,
          onClick = { selectedCategory = cat },
          label = { Text(cat.label) },
          modifier = Modifier.testTag("comm_psych_cat_${cat.name.lowercase()}")
        )
      }
    }

    // Technique Cards
    filteredCards.forEach { card ->
      val isExpanded = expandedCardId == card.id
      val isMastered = card.id in masteredIds
      val isAccepted = card.id in acceptedIds
      var reflectionDraft by remember(card.id, reflections[card.id]) {
        mutableStateOf(reflections[card.id].orEmpty())
      }

      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("comm_psych_card_${card.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
          1.dp,
          when {
            isMastered -> SalonSage.copy(alpha = 0.6f)
            isAccepted -> SalonGold.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.outlineVariant
          }
        )
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { expandedCardId = if (isExpanded) null else card.id },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Psychology, contentDescription = null, tint = SalonGold, modifier = Modifier.size(15.dp))
                Text(
                  text = card.category.label.uppercase(),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = SalonBurgundy
                )
                if (isMastered) {
                  Text("• MASTERED", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SalonSage)
                } else if (isAccepted) {
                  Text("• ACTIVE CHALLENGE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SalonGold)
                }
              }
              Text(
                text = card.title,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FrauncesFontFamily),
                fontWeight = FontWeight.Bold
              )
              Text(
                text = card.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Icon(
              imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
              contentDescription = if (isExpanded) "Collapse psychology card" else "Expand psychology card"
            )
          }

          AnimatedVisibility(visible = isExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              HorizontalDivider()
              Text(
                text = "Science: ${card.principleName}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = SalonIndigo
              )
              Text(text = card.whyBrainResponds, style = MaterialTheme.typography.bodySmall)

              // Exact Phrasing Box + Copy Button
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = SalonSage.copy(alpha = 0.09f),
                border = BorderStroke(1.dp, SalonSage.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("EXACT WORD-FOR-WORD PHRASING", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SalonSage)
                    Text(card.exactPhrasing, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic)
                  }
                  IconButton(
                    onClick = {
                      val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                      cm?.setPrimaryClip(ClipData.newPlainText(card.title, card.exactPhrasing))
                      Toast.makeText(context, "Phrasing copied!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                  ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy phrasing", tint = SalonSage, modifier = Modifier.size(18.dp))
                  }
                }
              }

              // Ethical Guardrail & Manipulation Defense
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = SalonBurgundy.copy(alpha = 0.07f),
                border = BorderStroke(1.dp, SalonBurgundy.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text("ETHICAL GUARDRAIL & SPOTTING MISUSE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SalonBurgundy)
                  Text(card.ethicalGuardrail, style = MaterialTheme.typography.bodySmall)
                }
              }

              // 24-Hour Micro-Challenge Tracker
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = SalonGold.copy(alpha = 0.09f),
                border = BorderStroke(1.dp, SalonGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text("24-HOUR REAL-WORLD MICRO-CHALLENGE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SalonGold)
                  Text(card.microChallenge, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                  OutlinedTextField(
                    value = reflectionDraft,
                    onValueChange = { reflectionDraft = it },
                    label = { Text("Quick reflection after trying it (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isAccepted && !isMastered) {
                      OutlinedButton(
                        onClick = { onAcceptChallenge(card) },
                        modifier = Modifier
                          .weight(1f)
                          .minimumInteractiveComponentSize()
                          .testTag("comm_psych_accept_${card.id}")
                      ) { Text("Accept Challenge") }
                    }
                    Button(
                      onClick = { onCompleteChallenge(card, reflectionDraft) },
                      colors = ButtonDefaults.buttonColors(containerColor = SalonSage),
                      modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("comm_psych_master_${card.id}")
                    ) {
                      Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text(if (isMastered) "Update Reflection" else "Mark Mastered (+45 XP)")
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
