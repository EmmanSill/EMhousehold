package com.example.familyos.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.familyos.model.ActiveLiveDrillState
import com.example.familyos.model.EmergencyRoleAssignment
import com.example.familyos.model.EmergencyScenario
import com.example.familyos.model.FamilyMember

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmergencyScenarioDetailDialog(
  scenario: EmergencyScenario,
  emergencyNumber: String,
  familyMembers: List<FamilyMember>,
  onDismiss: () -> Unit,
  onStartLiveDrill: (participantIds: Set<String>, kidMode: Boolean, voiceEnabled: Boolean) -> Unit,
  onSaveRoles: (List<EmergencyRoleAssignment>) -> Unit,
  onSyncChecklist: () -> Unit,
  onOpenPosterStudio: () -> Unit,
  onDeleteCustom: (() -> Unit)? = null
) {
  var editableRoles by remember(scenario.id, scenario.roleAssignments) {
    mutableStateOf(scenario.roleAssignments)
  }
  var selectedParticipants by remember(scenario.id, familyMembers) {
    mutableStateOf(familyMembers.map { it.id }.toSet())
  }
  var kidFocusMode by remember { mutableStateOf(false) }
  var voiceCoachEnabled by remember { mutableStateOf(true) }

  com.example.familyos.ui.components.SafeAreaDialogHost(
    onDismissRequest = onDismiss,
    dismissOnClickOutside = false,
    backdropColor = MaterialTheme.colorScheme.background
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = MaterialTheme.colorScheme.background
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Top App Bar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("scenario_detail_close")
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Safety Hub")
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = scenario.category.displayName,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold
            )
            Text(
              text = scenario.title,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold
            )
          }
          if (onDeleteCustom != null && scenario.isCustomAi) {
            IconButton(
              onClick = {
                onDeleteCustom()
                onDismiss()
              },
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Icon(
                Icons.Default.Delete,
                contentDescription = "Delete custom scenario",
                tint = MaterialTheme.colorScheme.error
              )
            }
          }
        }

        HorizontalDivider()

        LazyColumn(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          item { Spacer(Modifier.height(4.dp)) }

          if (scenario.category.showMedicalDisclaimer) {
            item {
              Card(
                colors = CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                ),
                shape = RoundedCornerShape(16.dp)
              ) {
                Row(
                  modifier = Modifier.padding(14.dp),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalAlignment = Alignment.Top
                ) {
                  Icon(
                    Icons.Default.Info,
                    contentDescription = "Safety notice",
                    tint = MaterialTheme.colorScheme.error
                  )
                  Text(
                    text = "Educational Preparedness Training: In any real life-threatening crisis, immediately dial ${emergencyNumber.ifBlank { "911" }}. Never practice real abdominal thrusts or chest compressions on a healthy person—use a pillow or mime motions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                  )
                }
              }
            }
          }

          // Summary & Quick Actions
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
              shape = RoundedCornerShape(20.dp)
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Text(
                  text = scenario.summary,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  MetaPill("Target ${scenario.targetDurationSeconds}s", Icons.Default.Timer)
                  MetaPill("${scenario.steps.size} Steps", Icons.Default.Shield)
                  MetaPill(scenario.difficultyLabel, Icons.Default.EmojiEvents)
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  OutlinedButton(
                    onClick = onOpenPosterStudio,
                    modifier = Modifier
                      .weight(1f)
                      .testTag("scenario_open_poster")
                  ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Wall Poster")
                  }
                  OutlinedButton(
                    onClick = onSyncChecklist,
                    modifier = Modifier
                      .weight(1f)
                      .testTag("scenario_sync_checklist")
                  ) {
                    Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Checklist")
                  }
                }
              }
            }
          }

          // Golden Rules
          if (scenario.keyRules.isNotEmpty()) {
            item {
              Text(
                text = "Golden Rules Under Pressure",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              Spacer(Modifier.height(6.dp))
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(16.dp)
              ) {
                Column(
                  modifier = Modifier.padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  scenario.keyRules.forEach { rule ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      Text("•", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                      Text(rule, style = MaterialTheme.typography.bodyMedium)
                    }
                  }
                }
              }
            }
          }

          // Family Role Assignments
          if (editableRoles.isNotEmpty()) {
            item {
              Text(
                text = "Family Role Assignments",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = "Tap a role to assign who handles it so even young kids know their exact job.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            itemsIndexed(editableRoles) { idx, role ->
              var expanded by remember(idx) { mutableStateOf(false) }
              Card(
                colors = CardDefaults.cardColors(
                  containerColor = if (role.isKidRole) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                  } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                  }
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { expanded = true }
              ) {
                Box(modifier = Modifier.padding(14.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                  ) {
                    Icon(
                      imageVector = if (role.isKidRole) Icons.Default.ChildCare else Icons.Default.Shield,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = role.roleTitle + if (role.isKidRole) " (Kid-Friendly)" else "",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                      )
                      Text(
                        text = role.kidFriendlyDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                    Surface(
                      color = MaterialTheme.colorScheme.primaryContainer,
                      shape = RoundedCornerShape(12.dp)
                    ) {
                      Text(
                        text = role.assignedMemberName.ifBlank { "Assign" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                      )
                    }
                  }
                  DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    familyMembers.forEach { member ->
                      DropdownMenuItem(
                        text = { Text("${member.name} (${member.role})") },
                        onClick = {
                          val next = editableRoles.toMutableList()
                          next[idx] = role.copy(
                            assignedMemberId = member.id,
                            assignedMemberName = member.name
                          )
                          editableRoles = next
                          onSaveRoles(next)
                          expanded = false
                        }
                      )
                    }
                  }
                }
              }
            }
          }

          // Drill Steps Preview
          item {
            Text(
              text = "Timed Drill Sequence (${scenario.steps.size} Steps)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
          }
          itemsIndexed(scenario.steps.sortedBy { it.orderIndex }) { idx, step ->
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
              shape = RoundedCornerShape(16.dp)
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
              ) {
                Box(
                  modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "${idx + 1}",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                  )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = step.title,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.weight(1f)
                    )
                    Text(
                      text = "${step.targetSeconds}s",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.Bold
                    )
                  }
                  Text(
                    text = step.actionInstruction,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  if (step.kidCue.isNotBlank()) {
                    Text(
                      text = "Kid Cue: ${step.kidCue}",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.tertiary
                    )
                  }
                }
              }
            }
          }

          // Live Drill Options (Participants + Voice + Kid Mode)
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
              shape = RoundedCornerShape(20.dp)
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Text(
                  text = "Live Rehearsal Setup",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold
                )
                if (familyMembers.isNotEmpty()) {
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    familyMembers.forEach { member ->
                      val selected = member.id in selectedParticipants
                      FilterChip(
                        selected = selected,
                        onClick = {
                          selectedParticipants = if (selected) {
                            selectedParticipants - member.id
                          } else {
                            selectedParticipants + member.id
                          }
                        },
                        label = { Text(member.name) }
                      )
                    }
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text("Offline Spoken Voice Coach", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("Reads steps & 5-second countdown cues aloud hands-free", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  Switch(checked = voiceCoachEnabled, onCheckedChange = { voiceCoachEnabled = it })
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text("Kid-Friendly Focus Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("Highlights kid cues & uses calmer, slower spoken pace", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  Switch(checked = kidFocusMode, onCheckedChange = { kidFocusMode = it })
                }
              }
            }
          }

          item { Spacer(Modifier.height(16.dp)) }
        }

        // Bottom Launch Bar
        Surface(
          tonalElevation = 4.dp,
          shadowElevation = 6.dp
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Button(
              onClick = { onStartLiveDrill(selectedParticipants, kidFocusMode, voiceCoachEnabled) },
              modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("launch_live_drill_button"),
              shape = RoundedCornerShape(16.dp)
            ) {
              Icon(Icons.Default.PlayArrow, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(
                text = "Start Timed Live Drill",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MetaPill(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
  Surface(
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
    shape = RoundedCornerShape(12.dp)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(5.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
      Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
    }
  }
}

/**
 * Full-screen distraction-free timed live drill runner with per-step countdown ring,
 * offline Voice Coach controls, Kid Focus toggle, and completion celebration.
 */
@Composable
fun EmergencyLiveDrillRunnerDialog(
  drillState: ActiveLiveDrillState,
  emergencyNumber: String,
  onTogglePause: () -> Unit,
  onToggleVoice: () -> Unit,
  onToggleKidMode: () -> Unit,
  onRepeatVoice: () -> Unit,
  onPreviousStep: () -> Unit,
  onCompleteStep: () -> Unit,
  onDismiss: () -> Unit
) {
  val view = LocalView.current
  DisposableEffect(view) {
    val previous = view.keepScreenOn
    view.keepScreenOn = true
    onDispose { view.keepScreenOn = previous }
  }

  BackHandler(onBack = onDismiss)

  com.example.familyos.ui.components.SafeAreaDialogHost(
    onDismissRequest = onDismiss,
    dismissOnBackPress = true,
    dismissOnClickOutside = false,
    backdropColor = MaterialTheme.colorScheme.background
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = MaterialTheme.colorScheme.background
    ) {
      if (drillState.isFinished) {
        DrillCompletionCelebrationView(drillState = drillState, onDone = onDismiss)
      } else {
        val steps = drillState.scenario.steps
        val currentStep = steps.getOrNull(drillState.currentStepIndex) ?: return@Surface
        val assignedRole = drillState.scenario.roleAssignments.firstOrNull {
          it.roleTag == currentStep.assignedRoleTag
        }
        val stepTotal = currentStep.targetSeconds.coerceAtLeast(1)
        val rawFraction = (drillState.stepRemainingSeconds.toFloat() / stepTotal.toFloat()).coerceIn(0f, 1f)
        val animatedFraction by animateFloatAsState(targetValue = rawFraction, label = "stepCountdown")

        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          // Top Header Bar
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            IconButton(
              onClick = onDismiss,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("live_drill_exit_button")
            ) {
              Icon(Icons.Default.Close, contentDescription = "Exit drill")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
              Surface(
                color = if (drillState.isSurpriseDrill) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp)
              ) {
                Text(
                  text = if (drillState.isSurpriseDrill) "PRACTICE DRILL — SURPRISE REHEARSAL" else "PRACTICE DRILL • NOT A REAL EMERGENCY",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
              }
              Spacer(Modifier.height(2.dp))
              Text(
                text = "Step ${drillState.currentStepIndex + 1} of ${steps.size} • Total ${formatDrillTime(drillState.totalElapsedSeconds)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            IconButton(
              onClick = onToggleVoice,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("live_drill_voice_toggle")
            ) {
              Icon(
                imageVector = if (drillState.voiceCoachEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = if (drillState.voiceCoachEnabled) "Mute voice coach" else "Enable voice coach",
                tint = if (drillState.voiceCoachEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          LinearProgressIndicator(
            progress = { (drillState.currentStepIndex + 1).toFloat() / steps.size.coerceAtLeast(1).toFloat() },
            modifier = Modifier
              .fillMaxWidth()
              .height(8.dp)
              .clip(RoundedCornerShape(8.dp))
          )

          // Countdown Ring + Quick Controls
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
          ) {
            OutlinedButton(
              onClick = onToggleKidMode,
              modifier = Modifier.testTag("live_drill_kid_mode_toggle")
            ) {
              Icon(Icons.Default.ChildCare, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (drillState.kidFocusMode) "Kid Mode ON" else "Kid Mode")
            }

            Box(
              modifier = Modifier.size(136.dp),
              contentAlignment = Alignment.Center
            ) {
              val ringColor = when {
                drillState.stepRemainingSeconds <= 5 -> MaterialTheme.colorScheme.error
                drillState.stepRemainingSeconds <= 10 -> MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.primary
              }
              val trackColor = MaterialTheme.colorScheme.surfaceVariant
              Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 12.dp.toPx()
                drawArc(
                  color = trackColor,
                  startAngle = -90f,
                  sweepAngle = 360f,
                  useCenter = false,
                  style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                  color = ringColor,
                  startAngle = -90f,
                  sweepAngle = 360f * animatedFraction,
                  useCenter = false,
                  style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = "${drillState.stepRemainingSeconds}s",
                  fontSize = 34.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = if (drillState.isRunning) "STEP TIMER" else "PAUSED",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }

            OutlinedButton(
              onClick = onRepeatVoice,
              modifier = Modifier.testTag("live_drill_repeat_voice")
            ) {
              Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Speak")
            }
          }

          // Main Step Action Card
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              if (assignedRole != null) {
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = RoundedCornerShape(12.dp)
                ) {
                  Text(
                    text = "LEAD ROLE: ${assignedRole.roleTitle}" +
                      if (assignedRole.assignedMemberName.isNotBlank()) " • ${assignedRole.assignedMemberName}" else "",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                  )
                }
              }

              Text(
                text = currentStep.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
              )

              Text(
                text = currentStep.actionInstruction,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 24.sp
              )

              if (currentStep.kidCue.isNotBlank()) {
                Card(
                  colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                  ),
                  shape = RoundedCornerShape(16.dp)
                ) {
                  Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(
                      Icons.Default.ChildCare,
                      contentDescription = "Kid role cue",
                      tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Column {
                      Text(
                        text = "Kid-Friendly Cue",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                      )
                      Text(
                        text = currentStep.kidCue,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                      )
                    }
                  }
                }
              }

              if (currentStep.criticalWarning.isNotBlank()) {
                Card(
                  colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                  ),
                  shape = RoundedCornerShape(14.dp)
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Text(
                      text = currentStep.criticalWarning,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onErrorContainer
                    )
                  }
                }
              }

              Spacer(Modifier.weight(1f))
              Text(
                text = "Real Emergency Number: ${emergencyNumber.ifBlank { "911" }}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }

          // Bottom Runner Controls
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            FilledTonalButton(
              onClick = onTogglePause,
              modifier = Modifier
                .height(56.dp)
                .testTag("live_drill_pause_button"),
              shape = RoundedCornerShape(16.dp)
            ) {
              Icon(
                imageVector = if (drillState.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (drillState.isRunning) "Pause" else "Resume"
              )
            }
            if (drillState.currentStepIndex > 0) {
              OutlinedButton(
                onClick = onPreviousStep,
                modifier = Modifier.height(56.dp),
                shape = RoundedCornerShape(16.dp)
              ) {
                Text("Back")
              }
            }
            Button(
              onClick = onCompleteStep,
              modifier = Modifier
                .weight(1f)
                .height(56.dp)
                .testTag("live_drill_complete_step_button"),
              shape = RoundedCornerShape(16.dp),
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
              Icon(Icons.Default.CheckCircle, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(
                text = if (drillState.currentStepIndex == steps.lastIndex) "Finish Drill!" else "Step Done → Next",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DrillCompletionCelebrationView(
  drillState: ActiveLiveDrillState,
  onDone: () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Box(
      modifier = Modifier
        .size(92.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.primaryContainer),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        Icons.Default.EmojiEvents,
        contentDescription = "Drill Completed",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(50.dp)
      )
    }
    Spacer(Modifier.height(18.dp))
    Text(
      text = "Muscle Memory Upgraded!",
      style = MaterialTheme.typography.headlineMedium,
      fontWeight = FontWeight.ExtraBold,
      textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(8.dp))
    Text(
      text = drillState.scenario.title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.primary,
      fontWeight = FontWeight.SemiBold,
      textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(14.dp))
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      shape = RoundedCornerShape(20.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Text(
          text = formatDrillTime(drillState.totalElapsedSeconds),
          fontSize = 42.sp,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.primary
        )
        Text(
          text = "Target Time: ${formatDrillTime(drillState.scenario.targetDurationSeconds)}",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
          text = drillState.completionSummaryText,
          style = MaterialTheme.typography.bodyMedium,
          textAlign = TextAlign.Center
        )
      }
    }
    Spacer(Modifier.height(24.dp))
    Button(
      onClick = onDone,
      modifier = Modifier
        .fillMaxWidth()
        .height(54.dp)
        .testTag("live_drill_finish_done_button"),
      shape = RoundedCornerShape(16.dp)
    ) {
      Text("Back to Safety & Readiness Hub", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
  }
}

private fun formatDrillTime(seconds: Int): String {
  val m = seconds / 60
  val s = seconds % 60
  return "%d:%02d".format(m, s)
}
