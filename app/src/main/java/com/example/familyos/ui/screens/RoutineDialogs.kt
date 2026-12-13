package com.example.familyos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.familyos.model.HouseholdRoutine
import com.example.familyos.model.RoutineAiUiState
import com.example.familyos.model.RoutineFocusRunnerState
import com.example.familyos.model.RoutineLiveStepStatus
import com.example.familyos.model.RoutineStep
import com.example.familyos.model.RoutineTargetSpace
import com.example.familyos.model.RoutineTimeBlock
import com.example.familyos.ui.components.AdaptiveDialogActionFooter
import com.example.familyos.ui.components.AdaptiveFormDialog
import java.util.Locale

@Composable
internal fun RoutineProgressRing(
  progress: Float,
  size: Dp = 54.dp,
  strokeWidth: Dp = 5.5.dp,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
  labelColor: Color = MaterialTheme.colorScheme.onSurface,
  centerLabel: String? = null,
  modifier: Modifier = Modifier
) {
  val clamped = progress.coerceIn(0f, 1f)
  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = strokeWidth.toPx()
      val diameter = minOf(this.size.width, this.size.height) - strokePx
      val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
      val arcSize = Size(diameter, diameter)
      drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round)
      )
      if (clamped > 0.005f) {
        drawArc(
          color = accentColor,
          startAngle = -90f,
          sweepAngle = 360f * clamped,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
      }
    }
    Text(
      text = centerLabel ?: "${(clamped * 100).toInt()}%",
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.ExtraBold,
      color = labelColor
    )
  }
}

private fun formatTimerSeconds(totalSeconds: Int): String {
  val safe = totalSeconds.coerceAtLeast(0)
  val mins = safe / 60
  val secs = safe % 60
  return String.format(Locale.US, "%02d:%02d", mins, secs)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutineFocusRunnerDialog(
  routine: HouseholdRoutine,
  runnerState: RoutineFocusRunnerState,
  sageAccent: Color,
  resolveStepStatus: (RoutineStep) -> RoutineLiveStepStatus,
  onTriggerLinkedAction: (RoutineStep) -> Unit,
  onTogglePlayPause: () -> Unit,
  onAddMinute: () -> Unit,
  onResetStepTimer: () -> Unit,
  onSelectStep: (Int) -> Unit,
  onCompleteStepAndAdvance: () -> Unit,
  onFinishSession: () -> Unit,
  onDismiss: () -> Unit
) {
  val orderedSteps = remember(routine.steps) { routine.steps.sortedBy { it.sortOrder } }
  val currentStep = orderedSteps.getOrNull(runnerState.stepIndex)
  val liveStatus = currentStep?.let(resolveStepStatus)

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = routine.title,
    subtitle = "${routine.timeBlock.displayName} • ${orderedSteps.size} steps • Elapsed ${formatTimerSeconds(runnerState.totalElapsedSeconds)}",
    dismissOnClickOutside = false,
    footer = {
      if (runnerState.completedSession) {
        Button(
          onClick = onDismiss,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("btn_runner_celebration_done")
        ) {
          Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Done & Back to Routines")
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedButton(
            onClick = { onSelectStep((runnerState.stepIndex - 1).coerceAtLeast(0)) },
            enabled = runnerState.stepIndex > 0,
            modifier = Modifier
              .weight(0.85f)
              .heightIn(min = 48.dp)
              .testTag("btn_runner_prev_step")
          ) {
            Text("Prev", maxLines = 1, softWrap = false)
          }
          Button(
            onClick = onCompleteStepAndAdvance,
            modifier = Modifier
              .weight(1.35f)
              .heightIn(min = 48.dp)
              .testTag("btn_runner_complete_step"),
            colors = ButtonDefaults.buttonColors(containerColor = sageAccent, contentColor = Color.White)
          ) {
            Text(
              text = if (runnerState.stepIndex >= orderedSteps.lastIndex) "Done Step" else "Check & Next",
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis
            )
          }
          OutlinedButton(
            onClick = onFinishSession,
            modifier = Modifier
              .weight(0.9f)
              .heightIn(min = 48.dp)
              .testTag("btn_runner_finish_all")
          ) {
            Text("Finish", maxLines = 1, softWrap = false)
          }
        }
      }
    }
  ) {
    if (runnerState.completedSession) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = sageAccent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, sageAccent.copy(alpha = 0.35f)),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("runner_celebration_card")
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Icon(
            imageVector = Icons.Default.LocalFireDepartment,
            contentDescription = null,
            tint = sageAccent,
            modifier = Modifier.size(44.dp)
          )
          Text(
            text = "Routine Flow Complete!",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold
          )
          Text(
            text = "Finished in ${formatTimerSeconds(runnerState.totalElapsedSeconds)} • Streak ${routine.streakCount.coerceAtLeast(1)} day(s)" +
              if (routine.gamificationEnabled) " • +${routine.pointsReward} pts" else "",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    } else if (currentStep != null) {
      val totalDuration = currentStep.estimatedSeconds.coerceAtLeast(30)
      val timerProgress = (runnerState.remainingSeconds.toFloat() / totalDuration.toFloat()).coerceIn(0f, 1f)

      // Overall progress indicator + step selector strip
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "Step ${runnerState.stepIndex + 1} of ${orderedSteps.size}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = "${routine.completedStepCount}/${routine.totalStepCount} checked",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        LinearProgressIndicator(
          progress = { (runnerState.stepIndex + 1).toFloat() / orderedSteps.size.coerceAtLeast(1).toFloat() },
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          orderedSteps.forEachIndexed { idx, step ->
            FilterChip(
              selected = idx == runnerState.stepIndex,
              onClick = { onSelectStep(idx) },
              leadingIcon = if (step.checked) {
                { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp)) }
              } else null,
              label = { Text("${idx + 1}. ${step.title}", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
          }
        }
      }

      // Countdown Timer Card
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          RoutineProgressRing(
            progress = timerProgress,
            size = 112.dp,
            strokeWidth = 9.dp,
            accentColor = if (runnerState.remainingSeconds <= 15) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            centerLabel = formatTimerSeconds(runnerState.remainingSeconds),
            modifier = Modifier.testTag("runner_timer_display")
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Button(
              onClick = onTogglePlayPause,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_runner_play_pause")
            ) {
              Icon(
                imageVector = if (runnerState.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (runnerState.isRunning) "Pause timer" else "Start timer"
              )
              Spacer(Modifier.width(6.dp))
              Text(if (runnerState.isRunning) "Pause" else "Resume")
            }
            OutlinedButton(
              onClick = onAddMinute,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_runner_add_minute")
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Text("1m")
            }
            IconButton(
              onClick = onResetStepTimer,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("btn_runner_reset_timer")
            ) {
              Icon(Icons.Default.Replay, contentDescription = "Reset step timer")
            }
          }
        }
      }

      // Active Step Detail & Cross-System Action Card
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusBadgePill(
              text = currentStep.targetSpace.displayName,
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
            StatusBadgePill(
              text = "${currentStep.estimatedMinutesRounded} min target",
              icon = Icons.Default.Timer,
              containerColor = MaterialTheme.colorScheme.surfaceVariant,
              contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Text(
            text = currentStep.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
          )
          if (currentStep.notes.isNotBlank()) {
            Text(
              text = currentStep.notes,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          if (liveStatus != null && currentStep.targetSpace != RoutineTargetSpace.GENERAL) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = liveStatus.liveSummary,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  color = if (liveStatus.isLinkedEntityLiveCompleted) sageAccent else MaterialTheme.colorScheme.onSurface
                )
              }
              OutlinedButton(
                onClick = { onTriggerLinkedAction(currentStep) },
                modifier = Modifier
                  .heightIn(min = 40.dp)
                  .testTag("btn_runner_linked_action")
              ) {
                Text(liveStatus.actionLabel, maxLines = 1)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiRoutineArchitectDialog(
  aiState: RoutineAiUiState,
  onGenerate: (prompt: String, preferredBlock: RoutineTimeBlock?, privateItem: Boolean) -> Unit,
  onAcceptDraft: (HouseholdRoutine) -> Unit,
  onResetAiState: () -> Unit,
  onDismiss: () -> Unit
) {
  var prompt by remember { mutableStateOf("") }
  var selectedBlock by remember { mutableStateOf<RoutineTimeBlock?>(RoutineTimeBlock.MORNING) }
  var privateItem by remember { mutableStateOf(false) }

  val presets = remember {
    listOf(
      "School-day morning routine uniting body care, weather outfit, breakfast prep, and door check",
      "Evening dinner service, dishwashing reset, shopping restock check, and PM skincare wind-down",
      "Sunday household reset covering pantry purge, HVAC upkeep, checklist reset, and weekly goals",
      "Quiet 45-minute afternoon study block with desk readiness, deep reading, and habit log"
    )
  }

  AdaptiveFormDialog(
    onDismissRequest = {
      onResetAiState()
      onDismiss()
    },
    title = "AI Routine Architect",
    subtitle = "Powered by Gemini — orchestrates Kitchen, Chores, Body Care, Library & Goals",
    footer = {
      when (aiState) {
        is RoutineAiUiState.Preview -> AdaptiveDialogActionFooter(
          cancelLabel = "Regenerate",
          confirmLabel = "Add Routine",
          onCancel = { onResetAiState() },
          onConfirm = {
            onAcceptDraft(aiState.routine)
            onDismiss()
          },
          cancelTestTag = "btn_ai_routine_retry",
          confirmTestTag = "btn_ai_routine_accept"
        )
        is RoutineAiUiState.Loading -> AdaptiveDialogActionFooter(
          cancelLabel = "Cancel",
          confirmLabel = "Architecting…",
          onCancel = {
            onResetAiState()
            onDismiss()
          },
          onConfirm = {},
          confirmEnabled = false
        )
        else -> AdaptiveDialogActionFooter(
          cancelLabel = "Close",
          confirmLabel = "Design Routine",
          onCancel = {
            onResetAiState()
            onDismiss()
          },
          onConfirm = {
            if (prompt.isNotBlank()) onGenerate(prompt, selectedBlock, privateItem)
          },
          confirmEnabled = prompt.isNotBlank(),
          cancelTestTag = "btn_ai_routine_close",
          confirmTestTag = "btn_ai_routine_generate"
        )
      }
    }
  ) {
    when (aiState) {
      is RoutineAiUiState.Loading -> {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          CircularProgressIndicator()
          Text(
            text = aiState.statusText,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
          )
        }
      }

      is RoutineAiUiState.Preview -> {
        val draft = aiState.routine
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text(draft.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
            if (draft.description.isNotBlank()) {
              Text(draft.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              StatusBadgePill(
                text = "${draft.timeBlock.shortLabel} ${draft.scheduledTime}",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
              )
              StatusBadgePill(
                text = "${draft.totalEstimatedMinutes}m total",
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
              )
              if (draft.gamificationEnabled) {
                StatusBadgePill(
                  text = "+${draft.pointsReward} pts",
                  containerColor = MaterialTheme.colorScheme.secondaryContainer,
                  contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            draft.steps.forEachIndexed { idx, step ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${idx + 1}. ${step.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                  Text(
                    text = "${step.targetSpace.displayName} • ${step.estimatedMinutesRounded}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                  )
                }
              }
            }
          }
        }
      }

      else -> {
        if (aiState is RoutineAiUiState.Error) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Default.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
              Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
            }
          }
        }
        Text("Time-of-day block", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          RoutineTimeBlock.entries.forEach { block ->
            FilterChip(
              selected = selectedBlock == block,
              onClick = { selectedBlock = if (selectedBlock == block) null else block },
              label = { Text(block.shortLabel) }
            )
          }
        }
        OutlinedTextField(
          value = prompt,
          onValueChange = { prompt = it },
          label = { Text("Describe the routine goal or household flow") },
          placeholder = { Text("e.g., Calm weekday morning launch for 2 kids before 8 AM…") },
          minLines = 3,
          maxLines = 5,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_ai_routine_prompt")
        )
        Text("Quick Prompts", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          presets.forEach { preset ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { prompt = preset }
            ) {
              Text(
                text = preset,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(10.dp)
              )
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Keep this routine private to me", style = MaterialTheme.typography.bodySmall)
          }
          Switch(checked = privateItem, onCheckedChange = { privateItem = it })
        }
      }
    }
  }
}
