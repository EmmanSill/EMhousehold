package com.example.familyos.relationships.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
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
import com.example.familyos.domain.CommunicationPrintableRenderer
import com.example.familyos.model.*
import com.example.familyos.ui.delegates.CommPrintUiState
import com.example.familyos.ui.delegates.RewriterUiState
import com.example.familyos.ui.delegates.RoleplayUiState
import com.example.ui.theme.FrauncesFontFamily
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

// =========================================================================
// LENS 4: INTERACTIVE AI ROLEPLAY COACH + 4-TONE CLARITY REWRITER
// =========================================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CommunicationAiCoachSection(
  ageTier: CommunicationAgeTier,
  roleplayState: RoleplayUiState,
  rewriterState: RewriterUiState,
  savedRewrites: List<SavedPhraseRewrite>,
  roleplayHistory: List<RoleplaySessionRecord>,
  onStartPreset: (RoleplayScenarioPreset) -> Unit,
  onStartCustom: (String, String, String, String) -> Unit,
  onSendTurn: (String) -> Unit,
  onGradeSession: () -> Unit,
  onResetRoleplay: () -> Unit,
  onRewriteDraft: (String, String, String) -> Unit,
  onSaveRewrite: (RewriteVariation) -> Unit,
  onDeleteSavedRewrite: (String) -> Unit
) {
  val context = LocalContext.current
  var isRewriterMode by remember { mutableStateOf(false) }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Segmented Mode Toggle: Roleplay Partner vs Message & Speech Rewriter
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = !isRewriterMode,
        onClick = { isRewriterMode = false },
        label = { Text("AI Roleplay Coach") },
        leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SalonIndigo, selectedLabelColor = Color.White, selectedLeadingIconColor = Color(0xFFF3D99B)),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("comm_ai_tab_roleplay")
      )
      FilterChip(
        selected = isRewriterMode,
        onClick = { isRewriterMode = true },
        label = { Text("Clarity Rewriter") },
        leadingIcon = { Icon(Icons.Filled.EditNote, contentDescription = null, modifier = Modifier.size(16.dp)) },
        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SalonBurgundy, selectedLabelColor = Color.White, selectedLeadingIconColor = Color(0xFFF3D99B)),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("comm_ai_tab_rewriter")
      )
    }

    if (!isRewriterMode) {
      // ---- INTERACTIVE AI ROLEPLAY STUDIO ----
      if (roleplayState.activeScenarioTitle.isBlank()) {
        val presets = remember(ageTier) {
          val all = CommunicationMasteryEngine.builtInRoleplayPresets()
          val prioritized = all.filter { it.ageTier == ageTier } + all.filter { it.ageTier != ageTier }
          prioritized
        }
        var customTitle by remember { mutableStateOf("") }
        var customRole by remember { mutableStateOf("") }
        var customOpening by remember { mutableStateOf("") }

        Text(
          text = "Pick a Realistic Practice Scenario",
          style = MaterialTheme.typography.titleMedium.copy(fontFamily = FrauncesFontFamily),
          fontWeight = FontWeight.Bold
        )
        presets.forEach { preset ->
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable { onStartPreset(preset) }
              .testTag("comm_rp_preset_${preset.id}"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "${preset.pillar.shortLabel.uppercase()} • ${preset.ageTier.shortLabel.uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = SalonBurgundy
              )
              Text(preset.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text("Counterpart: ${preset.counterpartRole}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text("Goal: ${preset.coachingGoal}", style = MaterialTheme.typography.labelSmall, color = SalonSage)
            }
          }
        }

        // Custom Scenario Builder
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = SalonIndigo.copy(alpha = 0.06f)),
          border = BorderStroke(1.dp, SalonIndigo.copy(alpha = 0.25f))
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Or Create Your Own Roleplay", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SalonIndigo)
            OutlinedTextField(
              value = customTitle,
              onValueChange = { customTitle = it },
              label = { Text("Scenario (e.g., Negotiating rent or speaking with a coach)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("comm_rp_custom_title")
            )
            OutlinedTextField(
              value = customRole,
              onValueChange = { customRole = it },
              label = { Text("Who is AI playing? (e.g., Landlord, Coach, Coworker)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("comm_rp_custom_role")
            )
            OutlinedTextField(
              value = customOpening,
              onValueChange = { customOpening = it },
              label = { Text("Their opening line (optional)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )
            Button(
              onClick = { onStartCustom(customTitle, customRole, customOpening, "Practice calm authority, clarity, and empathy.") },
              enabled = customTitle.isNotBlank(),
              colors = ButtonDefaults.buttonColors(containerColor = SalonIndigo),
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("comm_rp_start_custom_btn")
            ) { Text("Start Custom Roleplay") }
          }
        }

        // Recent Roleplay Scores
        if (roleplayHistory.isNotEmpty()) {
          Text("Recent Roleplay Scores", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          roleplayHistory.take(4).forEach { rec ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(rec.scenarioTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                  Text(rec.summaryFeedback, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                }
                Spacer(Modifier.width(10.dp))
                Surface(shape = RoundedCornerShape(10.dp), color = SalonSage) {
                  Text(
                    text = "${rec.overallScore}/100",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                  )
                }
              }
            }
          }
        }
      } else {
        // Active Live Roleplay Conversation
        var replyDraft by remember { mutableStateOf("") }

        Card(
          modifier = Modifier.fillMaxWidth().testTag("comm_rp_active_card"),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, SalonIndigo.copy(alpha = 0.35f))
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(roleplayState.activeScenarioTitle, style = MaterialTheme.typography.titleSmall.copy(fontFamily = FrauncesFontFamily), fontWeight = FontWeight.Bold)
                Text("Partner: ${roleplayState.activeCounterpartRole}", style = MaterialTheme.typography.labelSmall, color = SalonBurgundy)
                Text("Goal: ${roleplayState.activeCoachingGoal}", style = MaterialTheme.typography.labelSmall, color = SalonSage)
              }
              TextButton(onClick = onResetRoleplay, modifier = Modifier.testTag("comm_rp_change_btn")) {
                Text("Switch")
              }
            }

            HorizontalDivider()

            // Transcript Bubbles
            roleplayState.turns.forEach { turn ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (turn.isUser) Arrangement.End else Arrangement.Start
              ) {
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = if (turn.isUser) SalonIndigo else MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.widthIn(max = 310.dp)
                ) {
                  Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = if (turn.isUser) "You" else roleplayState.activeCounterpartRole,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = if (turn.isUser) Color(0xFFF3D99B) else SalonBurgundy
                    )
                    Text(
                      text = turn.text,
                      style = MaterialTheme.typography.bodySmall,
                      color = if (turn.isUser) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                  }
                }
              }
            }

            if (roleplayState.streamingCounterpartText.isNotBlank()) {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.widthIn(max = 310.dp)
              ) {
                Text(
                  text = roleplayState.streamingCounterpartText,
                  style = MaterialTheme.typography.bodySmall,
                  modifier = Modifier.padding(12.dp)
                )
              }
            }

            roleplayState.errorMessage?.let { err ->
              Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            // Input Row
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedTextField(
                value = replyDraft,
                onValueChange = { replyDraft = it },
                label = { Text("Type your spoken response...") },
                modifier = Modifier.weight(1f).testTag("comm_rp_reply_input")
              )
              FilledIconButton(
                onClick = {
                  onSendTurn(replyDraft)
                  replyDraft = ""
                },
                enabled = !roleplayState.isSendingTurn && replyDraft.isNotBlank(),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = SalonIndigo),
                modifier = Modifier.minimumInteractiveComponentSize().testTag("comm_rp_send_btn")
              ) {
                if (roleplayState.isSendingTurn) {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                  Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send roleplay response", tint = Color.White)
                }
              }
            }

            // Grade & Coach Me Button
            Button(
              onClick = onGradeSession,
              enabled = !roleplayState.isGrading && !roleplayState.isSendingTurn && roleplayState.turns.any { it.isUser },
              colors = ButtonDefaults.buttonColors(containerColor = SalonGold),
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("comm_rp_grade_btn")
            ) {
              if (roleplayState.isGrading) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Analyzing your delivery...")
              } else {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("End & Get 5-Axis Coaching Scorecard")
              }
            }

            // 5-Axis Coaching Rubric Scorecard
            roleplayState.latestRubric?.let { rubric ->
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = SalonSage.copy(alpha = 0.09f),
                border = BorderStroke(1.dp, SalonSage.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().testTag("comm_rp_rubric_card")
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text("COACHING SCORECARD", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = SalonSage)
                    Text(
                      text = "${rubric.overallScore}/100",
                      style = MaterialTheme.typography.titleLarge.copy(fontFamily = FrauncesFontFamily),
                      fontWeight = FontWeight.Bold,
                      color = SalonIndigo
                    )
                  }
                  Text(rubric.summaryFeedback, style = MaterialTheme.typography.bodySmall)
                  RubricAxisBar("Clarity & Articulation", rubric.clarityScore)
                  RubricAxisBar("Empathy & Warmth", rubric.empathyScore)
                  RubricAxisBar("Respect & Calm Authority", rubric.respectAuthorityScore)
                  RubricAxisBar("Active Listening", rubric.listeningScore)
                  RubricAxisBar("Ethical Influence", rubric.ethicalInfluenceScore)

                  if (rubric.strengths.isNotEmpty()) {
                    Text("What You Nailed:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = SalonSage)
                    rubric.strengths.forEach { s -> Text("• $s", style = MaterialTheme.typography.bodySmall) }
                  }
                  if (rubric.sayThisInstead.isNotEmpty()) {
                    Text("Say This Instead (Upgrades):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = SalonBurgundy)
                    rubric.sayThisInstead.forEach { swap ->
                      Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                      ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                          if (swap.weakPhrase.isNotBlank()) {
                            Text("Before: \"${swap.weakPhrase}\"", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                          }
                          Text("Master Upgrade: \"${swap.strongPhrase}\"", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = SalonIndigo)
                          if (swap.whyItLandsBetter.isNotBlank()) {
                            Text(swap.whyItLandsBetter, style = MaterialTheme.typography.labelSmall, color = SalonSage)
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
    } else {
      // ---- 4-TONE MESSAGE & SPEECH CLARITY REWRITER ----
      var draftInput by remember { mutableStateOf("") }
      var audienceInput by remember { mutableStateOf("") }
      val goals = listOf("Command Respect", "De-Escalate Tension", "Persuade Ethically", "Shorten & Sharpen")
      var selectedGoal by remember { mutableStateOf(goals.first()) }

      Card(
        modifier = Modifier.fillMaxWidth().testTag("comm_rewriter_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SalonBurgundy.copy(alpha = 0.35f))
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Message & Speech Clarity Rewriter",
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FrauncesFontFamily),
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "Paste any rough text, email, boundary message, or short speech. Gemini rewrites it in 4 high-respect tones with psychological notes.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          OutlinedTextField(
            value = draftInput,
            onValueChange = { draftInput = it },
            label = { Text("Paste your raw message or speech draft") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("comm_rewriter_draft_input")
          )
          OutlinedTextField(
            value = audienceInput,
            onValueChange = { audienceInput = it },
            label = { Text("Who is this for? (e.g., Manager, Teacher, Relative, Team)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            goals.forEach { goal ->
              FilterChip(
                selected = selectedGoal == goal,
                onClick = { selectedGoal = goal },
                label = { Text(goal) }
              )
            }
          }
          Button(
            onClick = { onRewriteDraft(draftInput, selectedGoal, audienceInput) },
            enabled = !rewriterState.isRewriting && draftInput.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = SalonBurgundy),
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("comm_rewrite_submit_btn")
          ) {
            if (rewriterState.isRewriting) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
              Spacer(Modifier.width(8.dp))
              Text("Polishing in 4 Tones...")
            } else {
              Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Rewrite in 4 High-Respect Tones")
            }
          }
          rewriterState.errorMessage?.let { err ->
            Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
          }
        }
      }

      // 4-Tone Results
      rewriterState.variations.forEach { variation ->
        Card(
          modifier = Modifier.fillMaxWidth().testTag("comm_rewrite_result_${variation.tone.name.lowercase()}"),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, SalonGold.copy(alpha = 0.45f))
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "${variation.tone.label} • ${variation.tone.badge}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = SalonIndigo
              )
              Row {
                IconButton(
                  onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(variation.tone.label, variation.rewrittenText))
                    Toast.makeText(context, "Copied ${variation.tone.label} version!", Toast.LENGTH_SHORT).show()
                  },
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Icon(Icons.Filled.ContentCopy, contentDescription = "Copy rewritten phrasing", tint = SalonIndigo, modifier = Modifier.size(18.dp))
                }
                IconButton(
                  onClick = { onSaveRewrite(variation) },
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Icon(Icons.Filled.Bookmark, contentDescription = "Save to phrase bank", tint = SalonGold, modifier = Modifier.size(18.dp))
                }
              }
            }
            Text(variation.rewrittenText, style = MaterialTheme.typography.bodyMedium)
            if (variation.psychologyNote.isNotBlank()) {
              Text(
                text = "Why it lands: ${variation.psychologyNote}",
                style = MaterialTheme.typography.labelSmall,
                color = SalonSage,
                fontStyle = FontStyle.Italic
              )
            }
          }
        }
      }

      // Saved Phrase Bank
      if (savedRewrites.isNotEmpty()) {
        Text("Saved Family Phrase Bank (${savedRewrites.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        savedRewrites.take(6).forEach { saved ->
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(saved.chosenTone.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SalonBurgundy)
                Text(saved.rewrittenText, style = MaterialTheme.typography.bodySmall)
              }
              IconButton(onClick = { onDeleteSavedRewrite(saved.id) }) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove saved phrase", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun RubricAxisBar(label: String, score: Int) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, style = MaterialTheme.typography.labelSmall)
      Text("$score%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SalonIndigo)
    }
    LinearProgressIndicator(
      progress = { (score / 100f).coerceIn(0f, 1f) },
      modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
      color = SalonIndigo
    )
  }
}

// =========================================================================
// LENS 5: TOUGH-CONVERSATION PLANNER LINKED TO RELATIONSHIPS CONTACTS
// =========================================================================
@Composable
internal fun ToughConversationPlannerSection(
  plans: List<ToughConversationPlan>,
  people: List<RelationshipPerson>,
  externalContacts: List<ExternalContact>,
  isPolishing: Boolean,
  onSavePlan: (ToughConversationPlan) -> Unit,
  onDeletePlan: (String) -> Unit,
  onCompletePlan: (ToughConversationPlan, String, Boolean) -> Unit,
  onPolishWithAi: (String, String, String, String, (ToughConversationPlan) -> Unit) -> Unit
) {
  var showBuilder by remember { mutableStateOf(false) }
  var editingId by remember { mutableStateOf("") }
  var selectedContactId by remember { mutableStateOf("") }
  var selectedContactName by remember { mutableStateOf("") }
  var selectedContactSource by remember { mutableStateOf("CUSTOM") }
  var contactContext by remember { mutableStateOf("") }
  var goalTitle by remember { mutableStateOf("") }
  var groundedIntent by remember { mutableStateOf("") }
  var respectfulOpening by remember { mutableStateOf("") }
  var clearTruth by remember { mutableStateOf("") }
  var boundaryOrProposal by remember { mutableStateOf("") }
  var deEscalationLine by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }

  var completingPlan by remember { mutableStateOf<ToughConversationPlan?>(null) }
  var completionReflection by remember { mutableStateOf("") }
  var logToRelationships by remember { mutableStateOf(true) }

  completingPlan?.let { target ->
    AlertDialog(
      onDismissRequest = { completingPlan = null },
      title = { Text("Complete Tough Talk") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Great courage preparing for your conversation with ${target.contactName}.", style = MaterialTheme.typography.bodySmall)
          OutlinedTextField(
            value = completionReflection,
            onValueChange = { completionReflection = it },
            label = { Text("How did it go? What worked well?") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
          if (target.contactId.isNotBlank() && target.contactSource != "CUSTOM") {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Checkbox(checked = logToRelationships, onCheckedChange = { logToRelationships = it })
              Text("Also log this talk in Relationships history", style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onCompletePlan(target, completionReflection, logToRelationships)
            completingPlan = null
            completionReflection = ""
          },
          colors = ButtonDefaults.buttonColors(containerColor = SalonSage)
        ) { Text("Mark Completed (+60 XP)") }
      },
      dismissButton = {
        TextButton(onClick = { completingPlan = null }) { Text("Cancel") }
      }
    )
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Tough-Conversation Planner",
          style = MaterialTheme.typography.titleMedium.copy(fontFamily = FrauncesFontFamily),
          fontWeight = FontWeight.Bold
        )
        Text(
          text = "Link any person from Relationships & script a calm, ethical 5-step talk",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      FilledTonalButton(
        onClick = {
          editingId = ""
          selectedContactId = ""
          selectedContactName = ""
          selectedContactSource = "CUSTOM"
          contactContext = ""
          goalTitle = ""
          groundedIntent = ""
          respectfulOpening = ""
          clearTruth = ""
          boundaryOrProposal = ""
          deEscalationLine = ""
          notes = ""
          showBuilder = !showBuilder
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("comm_new_tough_plan_btn")
      ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(if (showBuilder) "Close" else "New Plan")
      }
    }

    if (showBuilder) {
      Card(
        modifier = Modifier.fillMaxWidth().testTag("comm_tough_plan_editor"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SalonIndigo.copy(alpha = 0.35f))
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("1. Link a Contact from Relationships (or type any name)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = SalonIndigo)

          if (people.isNotEmpty() || externalContacts.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(people, key = { "p_${it.id}" }) { person ->
                val picked = selectedContactId == person.id && selectedContactSource == "PERSON"
                FilterChip(
                  selected = picked,
                  onClick = {
                    selectedContactId = person.id
                    selectedContactName = person.displayName
                    selectedContactSource = "PERSON"
                    val love = person.loveLanguage.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
                    contactContext = buildString {
                      append(person.roleOrTitle.ifBlank { person.category.name.replace('_', ' ').lowercase() })
                      if (person.loveLanguage != LoveLanguage.UNSPECIFIED) append(" • Love Language: $love")
                      if (person.preferencesNotes.isNotBlank()) append(" • Notes: ${person.preferencesNotes.take(90)}")
                    }
                  },
                  label = { Text(person.displayName) }
                )
              }
              items(externalContacts, key = { "e_${it.id}" }) { ext ->
                val picked = selectedContactId == ext.id && selectedContactSource == "EXTERNAL"
                FilterChip(
                  selected = picked,
                  onClick = {
                    selectedContactId = ext.id
                    selectedContactName = ext.fullName
                    selectedContactSource = "EXTERNAL"
                    contactContext = listOf(ext.roleOrSpecialty, ext.organization, ext.notes.take(80))
                      .filter { it.isNotBlank() }
                      .joinToString(" • ")
                  },
                  label = { Text(ext.fullName) }
                )
              }
            }
          }

          OutlinedTextField(
            value = selectedContactName,
            onValueChange = {
              selectedContactName = it
              if (it.isBlank()) {
                selectedContactId = ""
                selectedContactSource = "CUSTOM"
              }
            },
            label = { Text("Person's Name or Role") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("comm_plan_contact_input")
          )
          if (contactContext.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = SalonSage.copy(alpha = 0.08f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                text = "Relationships Context: $contactContext",
                style = MaterialTheme.typography.labelSmall,
                color = SalonSage,
                modifier = Modifier.padding(8.dp)
              )
            }
          }

          OutlinedTextField(
            value = goalTitle,
            onValueChange = { goalTitle = it },
            label = { Text("Goal of This Conversation (e.g., Align on holiday budget)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("comm_plan_goal_input")
          )

          // AI 5-Step Diplomatic Script Polish Button
          OutlinedButton(
            onClick = {
              onPolishWithAi(
                selectedContactName.ifBlank { "My conversation partner" },
                contactContext,
                goalTitle,
                notes
              ) { polished ->
                groundedIntent = polished.groundedIntent
                respectfulOpening = polished.respectfulOpening
                clearTruth = polished.clearTruth
                boundaryOrProposal = polished.boundaryOrProposal
                deEscalationLine = polished.deEscalationLine
                if (polished.notes.isNotBlank()) notes = polished.notes
              }
            },
            enabled = !isPolishing && goalTitle.isNotBlank(),
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("comm_plan_ai_polish_btn")
          ) {
            if (isPolishing) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              Spacer(Modifier.width(8.dp))
              Text("Drafting Ethical 5-Step Script...")
            } else {
              Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SalonGold, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Draft / Polish 5-Step Script with AI")
            }
          }

          OutlinedTextField(value = groundedIntent, onValueChange = { groundedIntent = it }, label = { Text("Step 1: Grounded Intent (Why this matters)") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = respectfulOpening, onValueChange = { respectfulOpening = it }, label = { Text("Step 2: Respectful Warm Opening") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = clearTruth, onValueChange = { clearTruth = it }, label = { Text("Step 3: Objective Observation & Clear Truth") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = boundaryOrProposal, onValueChange = { boundaryOrProposal = it }, label = { Text("Step 4: Clear Boundary or Two-Option Proposal") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = deEscalationLine, onValueChange = { deEscalationLine = it }, label = { Text("Step 5: Calm De-Escalation Reset Line") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Body-language & pacing note") }, singleLine = true, modifier = Modifier.fillMaxWidth())

          Button(
            onClick = {
              onSavePlan(
                ToughConversationPlan(
                  id = editingId,
                  contactId = selectedContactId,
                  contactName = selectedContactName.ifBlank { "Conversation Partner" },
                  contactSource = selectedContactSource,
                  contactContextSummary = contactContext,
                  goalTitle = goalTitle.ifBlank { "Prepared Conversation" },
                  groundedIntent = groundedIntent,
                  respectfulOpening = respectfulOpening,
                  clearTruth = clearTruth,
                  boundaryOrProposal = boundaryOrProposal,
                  deEscalationLine = deEscalationLine,
                  notes = notes
                )
              )
              showBuilder = false
            },
            enabled = goalTitle.isNotBlank() || respectfulOpening.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = SalonIndigo),
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("comm_save_tough_plan_btn")
          ) { Text("Save Tough-Talk Plan") }
        }
      }
    }

    // Saved Plans List
    plans.forEach { plan ->
      Card(
        modifier = Modifier.fillMaxWidth().testTag("comm_plan_card_${plan.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (plan.isCompleted) SalonSage.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${plan.contactName}${if (plan.isCompleted) " • COMPLETED" else ""}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (plan.isCompleted) SalonSage else SalonBurgundy
              )
              Text(plan.goalTitle, style = MaterialTheme.typography.titleSmall.copy(fontFamily = FrauncesFontFamily), fontWeight = FontWeight.Bold)
              if (plan.contactContextSummary.isNotBlank()) {
                Text(plan.contactContextSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
            IconButton(onClick = { onDeletePlan(plan.id) }) {
              Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete conversation plan", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
          }
          if (plan.respectfulOpening.isNotBlank()) {
            Text("Opening: \"${plan.respectfulOpening}\"", style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic)
          }
          if (plan.clearTruth.isNotBlank()) {
            Text("Core Truth: ${plan.clearTruth}", style = MaterialTheme.typography.bodySmall)
          }
          if (plan.boundaryOrProposal.isNotBlank()) {
            Text("Proposal / Boundary: ${plan.boundaryOrProposal}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = SalonIndigo)
          }
          if (plan.deEscalationLine.isNotBlank()) {
            Text("De-Escalation Reset: \"${plan.deEscalationLine}\"", style = MaterialTheme.typography.labelSmall, color = SalonSage)
          }
          if (plan.outcomeReflection.isNotBlank()) {
            Text("Reflection: ${plan.outcomeReflection}", style = MaterialTheme.typography.labelSmall, color = SalonGold)
          }
          if (!plan.isCompleted) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = {
                  editingId = plan.id
                  selectedContactId = plan.contactId
                  selectedContactName = plan.contactName
                  selectedContactSource = plan.contactSource
                  contactContext = plan.contactContextSummary
                  goalTitle = plan.goalTitle
                  groundedIntent = plan.groundedIntent
                  respectfulOpening = plan.respectfulOpening
                  clearTruth = plan.clearTruth
                  boundaryOrProposal = plan.boundaryOrProposal
                  deEscalationLine = plan.deEscalationLine
                  notes = plan.notes
                  showBuilder = true
                },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
              ) { Text("Edit") }
              Button(
                onClick = { completingPlan = plan },
                colors = ButtonDefaults.buttonColors(containerColor = SalonSage),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("comm_complete_plan_${plan.id}")
              ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Mark Done")
              }
            }
          }
        }
      }
    }
  }
}

// =========================================================================
// LENS 6: WEEKLY FAMILY TABLE-TALK GAMES & PRINTABLE ILLUSTRATED GUIDES
// =========================================================================
@Composable
internal fun FamilyTableTalkAndPrintSection(
  householdName: String,
  familyMotto: String,
  tableTalkHistory: List<TableTalkHistoryEntry>,
  printArtPaths: Map<String, String>,
  printUiState: CommPrintUiState,
  onRecordTableTalk: (TableTalkPromptCard, String, String) -> Unit,
  onUpdateMotto: (String) -> Unit,
  onGenerateArtwork: (CommunicationPrintSheetType) -> Unit
) {
  val context = LocalContext.current
  val allPrompts = remember { CommunicationMasteryEngine.builtInTableTalkDeck() }
  var selectedMode by remember { mutableStateOf(TableTalkMode.DINNER_SPARK) }
  val modePrompts = remember(allPrompts, selectedMode) { allPrompts.filter { it.mode == selectedMode } }
  var promptIdx by remember(selectedMode) { mutableIntStateOf(0) }
  val activePrompt = modePrompts[promptIdx % modePrompts.size]

  var secondsLeft by remember(activePrompt.id) { mutableIntStateOf(activePrompt.durationSeconds) }
  var isTimerRunning by remember(activePrompt.id) { mutableStateOf(false) }
  var participantsInput by remember { mutableStateOf("Whole Family") }
  var highlightInput by remember { mutableStateOf("") }
  var mottoDraft by remember(familyMotto) { mutableStateOf(familyMotto) }

  LaunchedEffect(isTimerRunning, secondsLeft) {
    if (isTimerRunning && secondsLeft > 0) {
      delay(1000L)
      secondsLeft -= 1
    } else if (isTimerRunning && secondsLeft == 0) {
      isTimerRunning = false
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // 1. Weekly Family Table-Talk & 60s Mini-Debate Game Card
    Card(
      modifier = Modifier.fillMaxWidth().testTag("comm_table_talk_card"),
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, SalonGold.copy(alpha = 0.5f))
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Groups, contentDescription = null, tint = SalonBurgundy)
            Text(
              text = "Family Table-Talk & Debate Night",
              style = MaterialTheme.typography.titleMedium.copy(fontFamily = FrauncesFontFamily),
              fontWeight = FontWeight.Bold
            )
          }
          IconButton(
            onClick = {
              isTimerRunning = false
              promptIdx = (promptIdx + 1) % modePrompts.size
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("comm_table_talk_next_btn")
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = "Draw another table-talk card", tint = SalonIndigo)
          }
        }

        // Mode Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(TableTalkMode.entries, key = { it.name }) { mode ->
            FilterChip(
              selected = selectedMode == mode,
              onClick = {
                isTimerRunning = false
                selectedMode = mode
              },
              label = { Text(mode.label) },
              modifier = Modifier.testTag("comm_tt_mode_${mode.name.lowercase()}")
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = SalonParchmentTint.copy(alpha = 0.7f),
          border = BorderStroke(1.dp, SalonGold.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "${activePrompt.skillFocus.uppercase()} • ${activePrompt.durationSeconds}s",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = SalonBurgundy
            )
            Text(
              text = activePrompt.title,
              style = MaterialTheme.typography.titleMedium.copy(fontFamily = FrauncesFontFamily),
              fontWeight = FontWeight.Bold,
              color = SalonIndigo
            )
            Text(activePrompt.prompt, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF232323))
            Text(
              text = "Follow-Up: ${activePrompt.followUpQuestion}",
              style = MaterialTheme.typography.bodySmall,
              fontStyle = FontStyle.Italic,
              color = SalonSage
            )
          }
        }

        // Round Countdown Timer
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Surface(shape = RoundedCornerShape(12.dp), color = SalonIndigo.copy(alpha = 0.1f)) {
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
              if (secondsLeft == 0) secondsLeft = activePrompt.durationSeconds
              isTimerRunning = !isTimerRunning
            },
            colors = ButtonDefaults.buttonColors(containerColor = if (isTimerRunning) SalonBurgundy else SalonIndigo),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("comm_tt_timer_btn")
          ) {
            Icon(if (isTimerRunning) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isTimerRunning) "Pause Round" else "Start Round Timer")
          }
        }

        OutlinedTextField(
          value = highlightInput,
          onValueChange = { highlightInput = it },
          label = { Text("Favorite quote, winner, or family takeaway (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        FilledTonalButton(
          onClick = {
            isTimerRunning = false
            onRecordTableTalk(activePrompt, participantsInput, highlightInput)
            highlightInput = ""
          },
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("comm_tt_log_round_btn")
        ) {
          Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Log Family Table-Talk Round (+30 XP)")
        }

        if (tableTalkHistory.isNotEmpty()) {
          Text("Recent Family Nights (${tableTalkHistory.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          tableTalkHistory.take(3).forEach { h ->
            Text(
              text = "• ${h.dateString}: ${h.promptTitle}${if (h.highlightNote.isNotBlank()) " — ${h.highlightNote}" else ""}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }

    // 2. Family Communication Motto Editor (printed on every wall guide)
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Family Communication & Respect Motto", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        OutlinedTextField(
          value = mottoDraft,
          onValueChange = { mottoDraft = it },
          label = { Text("Printed across all family wall guides") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Button(
          onClick = { onUpdateMotto(mottoDraft) },
          enabled = mottoDraft.isNotBlank() && mottoDraft.trim() != familyMotto,
          colors = ButtonDefaults.buttonColors(containerColor = SalonIndigo),
          modifier = Modifier.align(Alignment.End).minimumInteractiveComponentSize()
        ) { Text("Save Motto") }
      }
    }

    // 3. Printable Family Etiquette, Speaking & Psychology Guides
    Text(
      text = "Printable Family Etiquette, Speaking & Psychology Guides",
      style = MaterialTheme.typography.titleMedium.copy(fontFamily = FrauncesFontFamily),
      fontWeight = FontWeight.Bold
    )
    printUiState.statusMessage?.let { msg ->
      Text(msg, style = MaterialTheme.typography.bodySmall, color = SalonSage, fontWeight = FontWeight.Medium)
    }

    CommunicationPrintSheetType.entries.forEach { sheet ->
      val artPath = printArtPaths[sheet.name]
      val hasArt = !artPath.isNullOrBlank() && File(artPath).exists()
      val isGeneratingThis = printUiState.generatingSheet == sheet

      Card(
        modifier = Modifier.fillMaxWidth().testTag("comm_print_card_${sheet.name.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (hasArt) SalonGold.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(sheet.title, style = MaterialTheme.typography.titleSmall.copy(fontFamily = FrauncesFontFamily), fontWeight = FontWeight.Bold)
          Text(sheet.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = { onGenerateArtwork(sheet) },
              enabled = printUiState.generatingSheet == null,
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("comm_print_art_${sheet.name.lowercase()}")
            ) {
              if (isGeneratingThis) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
              } else {
                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (hasArt) "Redraw Art" else "Add Art", maxLines = 1)
              }
            }
            FilledTonalButton(
              onClick = {
                val ok = CommunicationPrintableRenderer.printGuide(context, sheet, householdName, familyMotto, artPath)
                if (!ok) Toast.makeText(context, "Print service unavailable on this device.", Toast.LENGTH_SHORT).show()
              },
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("comm_print_btn_${sheet.name.lowercase()}")
            ) {
              Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Print", maxLines = 1)
            }
            Button(
              onClick = {
                val ok = CommunicationPrintableRenderer.shareGuidePdf(context, sheet, householdName, familyMotto, artPath)
                if (!ok) Toast.makeText(context, "Could not export PDF.", Toast.LENGTH_SHORT).show()
              },
              colors = ButtonDefaults.buttonColors(containerColor = SalonIndigo),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("comm_share_pdf_${sheet.name.lowercase()}")
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("PDF", maxLines = 1)
            }
          }
        }
      }
    }
  }
}
