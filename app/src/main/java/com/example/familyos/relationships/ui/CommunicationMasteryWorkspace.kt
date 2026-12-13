package com.example.familyos.relationships.ui

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familyos.domain.CommunicationMasteryEngine
import com.example.familyos.model.*
import com.example.familyos.ui.*
import com.example.ui.theme.FrauncesFontFamily
import kotlinx.coroutines.delay
import java.util.Locale

// Warm Diplomatic Salon & Modern Rhetoric palette
internal val SalonIndigo = Color(0xFF24324D)
internal val SalonBurgundy = Color(0xFF8C3B32)
internal val SalonGold = Color(0xFFB58428)
internal val SalonSage = Color(0xFF3E6254)
internal val SalonParchmentTint = Color(0xFFF6EFE0)

/**
 * Root tab host embedded inside the Relationships Hub (`RelationshipsTab.SOCIAL_MASTERY`).
 * Renders inside RelationshipsScreen's scrollable LazyColumn as a cohesive modular workspace.
 */
@Composable
fun CommunicationMasteryTabHost(
  viewModel: MainViewModel,
  people: List<RelationshipPerson>,
  externalContacts: List<ExternalContact>,
  modifier: Modifier = Modifier
) {
  val snapshot by viewModel.communicationMasterySnapshot.collectAsStateWithLifecycle()
  val activeSection by viewModel.communicationActiveSection.collectAsStateWithLifecycle()
  val selectedMemberId by viewModel.communicationSelectedMemberId.collectAsStateWithLifecycle()
  val selectedAgeTier by viewModel.communicationSelectedAgeTier.collectAsStateWithLifecycle()
  val overview by viewModel.communicationMasteryOverview.collectAsStateWithLifecycle()
  val allLessons by viewModel.communicationAllLessons.collectAsStateWithLifecycle()
  val roleplayState by viewModel.communicationRoleplayState.collectAsStateWithLifecycle()
  val rewriterState by viewModel.communicationRewriterState.collectAsStateWithLifecycle()
  val customLessonState by viewModel.communicationCustomLessonState.collectAsStateWithLifecycle()
  val isPolishingPlan by viewModel.communicationIsPolishingPlan.collectAsStateWithLifecycle()
  val printUiState by viewModel.communicationPrintUiState.collectAsStateWithLifecycle()
  val familyMembers by viewModel.familyMembers.collectAsStateWithLifecycle()
  val householdName by viewModel.householdName.collectAsStateWithLifecycle()

  LaunchedEffect(familyMembers) {
    viewModel.syncCommunicationRoster(familyMembers)
  }

  val activeProgress = remember(snapshot.memberProgress, selectedMemberId) {
    snapshot.memberProgress.firstOrNull { it.memberId == selectedMemberId }
      ?: snapshot.memberProgress.firstOrNull()
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("communication_mastery_workspace"),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // 1. Warm Diplomatic Salon Hero Card
    CommunicationMasteryHeroCard(
      overview = overview,
      familyMotto = snapshot.familyCommunicationMotto,
      familyMembers = familyMembers,
      selectedMemberId = selectedMemberId,
      selectedAgeTier = selectedAgeTier,
      activeProgress = activeProgress,
      onSelectMember = { viewModel.selectCommunicationMember(it) },
      onSelectAgeTier = { viewModel.selectCommunicationAgeTier(it) }
    )

    // 2. Six-Lens Workspace Switcher
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("comm_section_strip")
    ) {
      items(CommunicationWorkspaceSection.entries, key = { it.name }) { section ->
        val selected = section == activeSection
        val icon = when (section) {
          CommunicationWorkspaceSection.STUDIO -> Icons.Filled.RecordVoiceOver
          CommunicationWorkspaceSection.ACADEMY -> Icons.Filled.School
          CommunicationWorkspaceSection.PSYCHOLOGY -> Icons.Filled.Psychology
          CommunicationWorkspaceSection.AI_COACH -> Icons.Filled.AutoAwesome
          CommunicationWorkspaceSection.TALK_PLANNER -> Icons.Filled.Forum
          CommunicationWorkspaceSection.FAMILY_PRINT -> Icons.Filled.Groups
        }
        FilterChip(
          selected = selected,
          onClick = { viewModel.selectCommunicationSection(section) },
          label = { Text(section.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
          leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = SalonIndigo,
            selectedLabelColor = Color.White,
            selectedLeadingIconColor = Color(0xFFF3D99B)
          ),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("comm_section_${section.name.lowercase()}")
        )
      }
    }

    // 3. Active Lens Content
    when (activeSection) {
      CommunicationWorkspaceSection.STUDIO -> CommunicationStudioSection(
        ageTier = selectedAgeTier,
        activeProgress = activeProgress,
        overview = overview,
        onCompleteDrill = { drill, rating -> viewModel.completeArticulationDrill(drill, rating) },
        onJumpSection = { viewModel.selectCommunicationSection(it) }
      )

      CommunicationWorkspaceSection.ACADEMY -> CommunicationAcademySection(
        ageTier = selectedAgeTier,
        lessons = allLessons,
        completedLessonIds = activeProgress?.completedLessonIds.orEmpty().toSet(),
        quizBestScores = activeProgress?.quizBestScores.orEmpty(),
        customLessonState = customLessonState,
        onCompleteLessonQuiz = { lesson, correct, total ->
          viewModel.completeCommunicationLessonQuiz(lesson, correct, total)
        },
        onDeleteCustomLesson = { viewModel.deleteCustomCommunicationLesson(it) },
        onGenerateCustomLesson = { topic -> viewModel.generateCustomCommunicationLesson(topic, selectedAgeTier) },
        onSaveCustomLesson = { viewModel.savePreviewedCommunicationLesson() },
        onClearCustomPreview = { viewModel.clearCustomCommunicationLessonPreview() }
      )

      CommunicationWorkspaceSection.PSYCHOLOGY -> CommunicationPsychologyDeckSection(
        acceptedIds = activeProgress?.acceptedPsychCardIds.orEmpty().toSet(),
        masteredIds = activeProgress?.masteredPsychCardIds.orEmpty().toSet(),
        reflections = activeProgress?.psychReflections.orEmpty(),
        onAcceptChallenge = { viewModel.acceptPsychologyChallenge(it) },
        onCompleteChallenge = { card, reflection -> viewModel.completePsychologyChallenge(card, reflection) }
      )

      CommunicationWorkspaceSection.AI_COACH -> CommunicationAiCoachSection(
        ageTier = selectedAgeTier,
        roleplayState = roleplayState,
        rewriterState = rewriterState,
        savedRewrites = snapshot.savedRewrites,
        roleplayHistory = snapshot.roleplayHistory,
        onStartPreset = { viewModel.startCommunicationRoleplayPreset(it) },
        onStartCustom = { title, role, opening, goal ->
          viewModel.startCustomCommunicationRoleplay(title, role, opening, goal)
        },
        onSendTurn = { viewModel.sendCommunicationRoleplayTurn(it) },
        onGradeSession = { viewModel.gradeCommunicationRoleplay() },
        onResetRoleplay = { viewModel.resetCommunicationRoleplay() },
        onRewriteDraft = { draft, goal, audience ->
          viewModel.rewriteCommunicationDraft(draft, goal, audience)
        },
        onSaveRewrite = { viewModel.saveFavoriteCommunicationRewrite(it) },
        onDeleteSavedRewrite = { viewModel.deleteSavedCommunicationRewrite(it) }
      )

      CommunicationWorkspaceSection.TALK_PLANNER -> ToughConversationPlannerSection(
        plans = snapshot.toughPlans,
        people = people,
        externalContacts = externalContacts,
        isPolishing = isPolishingPlan,
        onSavePlan = { viewModel.saveToughConversationPlan(it) },
        onDeletePlan = { viewModel.deleteToughConversationPlan(it) },
        onCompletePlan = { plan, reflection, logCheckIn ->
          viewModel.completeToughConversationPlan(plan, reflection, logCheckIn)
        },
        onPolishWithAi = { contactLabel, relContext, goalTitle, notes, onPolished ->
          viewModel.polishToughPlanWithAi(contactLabel, relContext, goalTitle, notes, onPolished)
        }
      )

      CommunicationWorkspaceSection.FAMILY_PRINT -> FamilyTableTalkAndPrintSection(
        householdName = householdName.ifBlank { "FamilyOS Home" },
        familyMotto = snapshot.familyCommunicationMotto,
        tableTalkHistory = snapshot.tableTalkHistory,
        printArtPaths = snapshot.printArtPaths,
        printUiState = printUiState,
        onRecordTableTalk = { prompt, participants, highlight ->
          viewModel.recordFamilyTableTalkRound(prompt, participants, highlight)
        },
        onUpdateMotto = { viewModel.updateFamilyCommunicationMotto(it) },
        onGenerateArtwork = { viewModel.generateCommunicationPrintArtwork(it) }
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommunicationMasteryHeroCard(
  overview: CommunicationMasteryOverview,
  familyMotto: String,
  familyMembers: List<FamilyMember>,
  selectedMemberId: String,
  selectedAgeTier: CommunicationAgeTier,
  activeProgress: MemberCommunicationProgress?,
  onSelectMember: (String) -> Unit,
  onSelectAgeTier: (CommunicationAgeTier) -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("comm_mastery_hero_card"),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors = listOf(SalonIndigo, Color(0xFF342B49), SalonBurgundy)
          )
        )
        .padding(18.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "ELOQUENCE & ETHICAL LEADERSHIP",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFFF3D99B),
              fontWeight = FontWeight.Bold
            )
            Text(
              text = overview.tierLabel,
              style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FrauncesFontFamily),
              color = Color.White,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "“$familyMotto”",
              style = MaterialTheme.typography.bodySmall,
              fontStyle = FontStyle.Italic,
              color = Color.White.copy(alpha = 0.85f)
            )
          }
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, Color(0xFFF3D99B).copy(alpha = 0.45f))
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = "${overview.householdMasteryPercent}%",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = FrauncesFontFamily),
                color = Color(0xFFF3D99B),
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Mastery",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f)
              )
            }
          }
        }

        // Compact KPI Strip
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          HeroStatPill(
            icon = Icons.Filled.LocalFireDepartment,
            value = "${activeProgress?.streakDays ?: overview.activeStreakDays}d",
            label = "Streak",
            modifier = Modifier.weight(1f)
          )
          HeroStatPill(
            icon = Icons.Filled.Psychology,
            value = "${overview.totalPsychMastered}/18",
            label = "Psych Cards",
            modifier = Modifier.weight(1f)
          )
          HeroStatPill(
            icon = Icons.Filled.EmojiEvents,
            value = "${activeProgress?.xpPoints ?: 0} XP",
            label = CommunicationMasteryEngine.rankTitleForXp(activeProgress?.xpPoints ?: 0).substringAfterLast(" "),
            modifier = Modifier.weight(1f)
          )
        }

        // Member Switcher (if household has members)
        if (familyMembers.isNotEmpty()) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(familyMembers, key = { it.id }) { member ->
              val isSelected = member.id == selectedMemberId
              Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isSelected) Color(0xFFF3D99B) else Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                  .clip(RoundedCornerShape(20.dp))
                  .clickable { onSelectMember(member.id) }
                  .testTag("comm_member_chip_${member.id}")
              ) {
                Text(
                  text = member.name,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  color = if (isSelected) SalonIndigo else Color.White,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
              }
            }
          }
        }

        // Age-Tier Switcher (Explorers | Ambassadors | Adults)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          CommunicationAgeTier.entries.forEach { tier ->
            val selected = tier == selectedAgeTier
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (selected) Color.White else Color.White.copy(alpha = 0.12f),
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable { onSelectAgeTier(tier) }
                .testTag("comm_age_tier_${tier.name.lowercase()}")
            ) {
              Text(
                text = tier.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) SalonIndigo else Color.White.copy(alpha = 0.92f),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HeroStatPill(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  value: String,
  label: String,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = Color.White.copy(alpha = 0.12f)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Icon(icon, contentDescription = null, tint = Color(0xFFF3D99B), modifier = Modifier.size(16.dp))
      Column {
        Text(
          text = value,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          maxLines = 1
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = Color.White.copy(alpha = 0.78f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

// =========================================================================
// LENS 1: DAILY ARTICULATION & SPEAKING STUDIO
// =========================================================================
@Composable
private fun CommunicationStudioSection(
  ageTier: CommunicationAgeTier,
  activeProgress: MemberCommunicationProgress?,
  overview: CommunicationMasteryOverview,
  onCompleteDrill: (ArticulationDrill, Int) -> Unit,
  onJumpSection: (CommunicationWorkspaceSection) -> Unit
) {
  val context = LocalContext.current
  val tierDrills = remember(ageTier) {
    CommunicationMasteryEngine.builtInArticulationDrills().filter { it.ageTier == ageTier }
      .ifEmpty { CommunicationMasteryEngine.builtInArticulationDrills() }
  }
  val todayEpoch = remember { System.currentTimeMillis() / 86_400_000L }
  var drillIndex by remember(ageTier) { mutableIntStateOf(((todayEpoch % tierDrills.size) + tierDrills.size).toInt() % tierDrills.size) }
  val activeDrill = tierDrills[drillIndex % tierDrills.size]

  var secondsLeft by remember(activeDrill.id) { mutableIntStateOf(activeDrill.durationSeconds) }
  var isRunning by remember(activeDrill.id) { mutableStateOf(false) }
  var selfRating by remember(activeDrill.id) { mutableIntStateOf(4) }
  var ttsReady by remember { mutableStateOf(false) }

  val tts = remember(context) {
    var instance: TextToSpeech? = null
    instance = TextToSpeech(context.applicationContext) { status ->
      if (status == TextToSpeech.SUCCESS) {
        instance?.language = Locale.US
        ttsReady = true
      }
    }
    instance
  }
  DisposableEffect(tts) {
    onDispose {
      tts.stop()
      tts.shutdown()
    }
  }

  LaunchedEffect(isRunning, secondsLeft) {
    if (isRunning && secondsLeft > 0) {
      delay(1000L)
      secondsLeft -= 1
    } else if (isRunning && secondsLeft == 0) {
      isRunning = false
    }
  }

  val psychDeck = remember { CommunicationMasteryEngine.builtInPsychologyDeck() }
  val spotlightPsych = remember(todayEpoch, activeProgress?.masteredPsychCardIds) {
    val unmastered = psychDeck.filterNot { it.id in (activeProgress?.masteredPsychCardIds.orEmpty()) }
    val pool = unmastered.ifEmpty { psychDeck }
    pool[((todayEpoch % pool.size) + pool.size).toInt() % pool.size]
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Daily Articulation Drill Card
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("comm_daily_drill_card"),
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, SalonGold.copy(alpha = 0.45f))
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "DAILY ARTICULATION DRILL • ${activeDrill.focusTag.uppercase()}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = SalonBurgundy
            )
            Text(
              text = activeDrill.title,
              style = MaterialTheme.typography.titleMedium.copy(fontFamily = FrauncesFontFamily),
              fontWeight = FontWeight.Bold
            )
          }
          IconButton(
            onClick = {
              isRunning = false
              drillIndex = (drillIndex + 1) % tierDrills.size
            },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("comm_next_drill_btn")
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = "Next articulation drill", tint = SalonIndigo)
          }
        }

        Text(
          text = activeDrill.prompt,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface
        )

        // Coaching Cues
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            activeDrill.coachingCues.forEach { cue ->
              Text(
                text = "• $cue",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        // Optional Word-Upgrade Swaps
        if (activeDrill.wordUpgradePairs.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Precision Word Upgrades",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = SalonIndigo
            )
            activeDrill.wordUpgradePairs.forEach { swap ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = SalonSage.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, SalonSage.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = "Instead of: \"${swap.weakPhrase}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Text(
                    text = "Say: \"${swap.strongPhrase}\"",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = SalonSage
                  )
                }
              }
            }
          }
        }

        // Live Countdown Timer + Spoken Prompt Controls
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = SalonIndigo.copy(alpha = 0.1f)
          ) {
            Text(
              text = String.format(Locale.US, "%02d:%02d", secondsLeft / 60, secondsLeft % 60),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = SalonIndigo,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
          }
          Button(
            onClick = {
              if (secondsLeft == 0) secondsLeft = activeDrill.durationSeconds
              isRunning = !isRunning
            },
            colors = ButtonDefaults.buttonColors(containerColor = if (isRunning) SalonBurgundy else SalonIndigo),
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("comm_drill_timer_toggle_btn")
          ) {
            Icon(
              imageVector = if (isRunning) Icons.Filled.Stop else Icons.Filled.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(if (isRunning) "Pause" else if (secondsLeft == 0) "Restart" else "Start Drill")
          }
          OutlinedIconButton(
            onClick = {
              if (ttsReady) {
                tts.speak(activeDrill.spokenCueText, TextToSpeech.QUEUE_FLUSH, null, "drill_cue")
              }
            },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("comm_drill_speak_prompt_btn")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.VolumeUp,
              contentDescription = "Read drill cue aloud",
              tint = SalonIndigo
            )
          }
        }

        // Self-Rating & Complete Drill
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Poise:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            (1..5).forEach { star ->
              Surface(
                shape = CircleShape,
                color = if (star <= selfRating) SalonGold else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                  .size(28.dp)
                  .clip(CircleShape)
                  .clickable { selfRating = star }
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = "$star",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (star <= selfRating) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }
          }
          FilledTonalButton(
            onClick = {
              isRunning = false
              onCompleteDrill(activeDrill, selfRating)
            },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("comm_complete_drill_btn")
          ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Log Rep")
          }
        }
      }
    }

    // Today's Ethical Psychology Spotlight Card
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .clickable { onJumpSection(CommunicationWorkspaceSection.PSYCHOLOGY) }
        .testTag("comm_daily_psych_spotlight"),
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = SalonSage.copy(alpha = 0.09f)),
      border = BorderStroke(1.dp, SalonSage.copy(alpha = 0.35f))
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "TODAY'S ETHICAL PSYCHOLOGY TECHNIQUE • ${spotlightPsych.category.label.uppercase()}",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = SalonSage
        )
        Text(
          text = spotlightPsych.title,
          style = MaterialTheme.typography.titleMedium.copy(fontFamily = FrauncesFontFamily),
          fontWeight = FontWeight.Bold
        )
        Text(
          text = spotlightPsych.summary,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
          text = "Try saying: ${spotlightPsych.exactPhrasing}",
          style = MaterialTheme.typography.bodySmall,
          fontStyle = FontStyle.Italic,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurface
        )
        Text(
          text = "Tap to open all 18 Psychology Technique Cards & Micro-Challenges →",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = SalonSage
        )
      }
    }

    // Quick-Launch Action Tiles (AI Roleplay | Clarity Rewriter | Tough-Talk Planner | Family Night)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      QuickStudioTile(
        title = "AI Roleplay & Rewriter",
        subtitle = "Practice live talks or polish messages in 4 tones",
        accent = SalonIndigo,
        testTag = "comm_studio_jump_ai",
        onClick = { onJumpSection(CommunicationWorkspaceSection.AI_COACH) },
        modifier = Modifier.weight(1f)
      )
      QuickStudioTile(
        title = "Tough-Talk Planner",
        subtitle = "Script hard talks linked to Relationships contacts",
        accent = SalonBurgundy,
        testTag = "comm_studio_jump_planner",
        onClick = { onJumpSection(CommunicationWorkspaceSection.TALK_PLANNER) },
        modifier = Modifier.weight(1f)
      )
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      QuickStudioTile(
        title = "6-Pillar Academy",
        subtitle = "${overview.totalLessonsCompleted} lessons done • Flashcards & quizzes",
        accent = SalonGold,
        testTag = "comm_studio_jump_academy",
        onClick = { onJumpSection(CommunicationWorkspaceSection.ACADEMY) },
        modifier = Modifier.weight(1f)
      )
      QuickStudioTile(
        title = "Table-Talk & Print",
        subtitle = "Dinner debate games & printable wall guides",
        accent = SalonSage,
        testTag = "comm_studio_jump_family",
        onClick = { onJumpSection(CommunicationWorkspaceSection.FAMILY_PRINT) },
        modifier = Modifier.weight(1f)
      )
    }
  }
}

@Composable
private fun QuickStudioTile(
  title: String,
  subtitle: String,
  accent: Color,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag(testTag),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.08f)),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = accent
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}
