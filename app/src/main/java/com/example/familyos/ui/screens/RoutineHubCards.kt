package com.example.familyos.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.model.HouseholdRoutine
import com.example.familyos.model.RoutineApprovalStatus
import com.example.familyos.model.RoutineLiveStepStatus
import com.example.familyos.model.RoutineRunLog
import com.example.familyos.model.RoutineStep
import com.example.familyos.model.RoutineTargetSpace
import com.example.ui.theme.MoodPaletteSpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RoutineHeroHeader(
  mood: MoodPaletteSpec,
  scheduledTodayCount: Int,
  activeRoutinesCount: Int,
  overallProgress: Float,
  topStreak: Int,
  pendingApprovalsCount: Int,
  onBack: () -> Unit,
  onNewRoutine: () -> Unit,
  onOpenAiArchitect: () -> Unit,
  onOpenPrint: () -> Unit,
  onFilterNeedsApproval: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = mood.heroSurface,
    tonalElevation = 4.dp
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(Brush.linearGradient(listOf(mood.heroSurface, mood.heroDeepSurface)))
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("btn_routines_hub_back")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = mood.heroInk
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Routines Hub",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = mood.heroInk
          )
          Text(
            text = "$scheduledTodayCount scheduled today • $activeRoutinesCount total flows",
            style = MaterialTheme.typography.bodySmall,
            color = mood.heroInk.copy(alpha = 0.84f)
          )
        }
        RoutineProgressRing(
          progress = overallProgress,
          size = 56.dp,
          strokeWidth = 5.5.dp,
          accentColor = mood.sageAccent,
          trackColor = mood.heroInk.copy(alpha = 0.22f),
          labelColor = mood.heroInk,
          centerLabel = "${(overallProgress * 100).toInt()}%"
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = onNewRoutine,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_new_routine"),
          colors = ButtonDefaults.buttonColors(
            containerColor = mood.heroInk,
            contentColor = mood.heroDeepSurface
          )
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("New Routine", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FilledTonalButton(
          onClick = onOpenAiArchitect,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_open_ai_routine"),
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = mood.heroInk.copy(alpha = 0.18f),
            contentColor = mood.heroInk
          )
        ) {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(Modifier.width(4.dp))
          Text("AI Architect", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(
          onClick = onOpenPrint,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(mood.heroInk.copy(alpha = 0.18f))
            .testTag("btn_print_routines_hub")
        ) {
          Icon(
            imageVector = Icons.Default.Print,
            contentDescription = "Print Routines",
            tint = mood.heroInk
          )
        }
      }

      if (topStreak > 0 || pendingApprovalsCount > 0) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          if (topStreak > 0) {
            StatusBadgePill(
              text = "Top routine streak: ${topStreak}d",
              icon = Icons.Default.LocalFireDepartment,
              containerColor = mood.choresAccent.copy(alpha = 0.25f),
              contentColor = mood.heroInk
            )
          }
          if (pendingApprovalsCount > 0) {
            StatusBadgePill(
              text = "$pendingApprovalsCount awaiting sign-off",
              icon = Icons.Default.Verified,
              containerColor = mood.alertAccent.copy(alpha = 0.3f),
              contentColor = mood.heroInk,
              onClick = onFilterNeedsApproval
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RoutineOrchestratorCard(
  routine: HouseholdRoutine,
  mood: MoodPaletteSpec,
  isParentOrAdmin: Boolean,
  defaultExpanded: Boolean = true,
  showManagementActions: Boolean = false,
  resolveStepStatus: (RoutineStep) -> RoutineLiveStepStatus,
  onStartRunner: () -> Unit,
  onToggleStep: (String) -> Unit,
  onTriggerLinkedAction: (RoutineStep) -> Unit,
  onResetRoutine: () -> Unit,
  onTogglePin: () -> Unit,
  onEdit: () -> Unit,
  onSaveAsBlueprint: () -> Unit,
  onPrintSingle: () -> Unit,
  onDelete: () -> Unit,
  onApprove: (String) -> Unit,
  onRequestRevision: (String) -> Unit
) {
  var expanded by rememberSaveable(routine.id) { mutableStateOf(defaultExpanded) }
  val borderColor = when {
    routine.isAllStepsComplete -> mood.sageAccent.copy(alpha = 0.55f)
    routine.approvalStatus == RoutineApprovalStatus.AWAITING_APPROVAL -> mood.choresAccent.copy(alpha = 0.6f)
    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
  }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    border = BorderStroke(1.dp, borderColor),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("routine_card_${routine.id}")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { expanded = !expanded },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        RoutineProgressRing(
          progress = routine.progressFraction,
          size = 50.dp,
          strokeWidth = 5.dp,
          accentColor = if (routine.isAllStepsComplete) mood.sageAccent else MaterialTheme.colorScheme.primary,
          centerLabel = "${routine.completedStepCount}/${routine.totalStepCount}"
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (routine.pinned) {
              Icon(Icons.Default.PushPin, contentDescription = "Pinned routine", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
            }
            if (routine.privateItem) {
              Icon(Icons.Default.Lock, contentDescription = "Private routine", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
            }
            Text(
              text = routine.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false)
            )
          }
          Text(
            text = "${routine.scheduledTime} • ${routine.recurrence.shortLabel} • ~${routine.totalEstimatedMinutes}m" +
              if (routine.assignedMemberNames.isNotEmpty()) " • ${routine.assignedMemberNames.joinToString(", ")}" else "",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        IconButton(
          onClick = { expanded = !expanded },
          modifier = Modifier.minimumInteractiveComponentSize()
        ) {
          Icon(
            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = if (expanded) "Collapse steps" else "Expand steps"
          )
        }
      }

      // Linked systems + streaks + points badges
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (routine.streakCount > 0) {
          StatusBadgePill(
            text = "${routine.streakCount}d streak",
            icon = Icons.Default.LocalFireDepartment,
            containerColor = mood.choresAccent.copy(alpha = 0.16f),
            contentColor = mood.choresAccent
          )
        }
        if (routine.gamificationEnabled) {
          StatusBadgePill(
            text = "+${routine.pointsReward} pts",
            containerColor = mood.sageAccent.copy(alpha = 0.14f),
            contentColor = mood.sageAccent
          )
        }
        if (routine.approvalStatus == RoutineApprovalStatus.AWAITING_APPROVAL) {
          StatusBadgePill(
            text = "Awaiting Sign-Off",
            icon = Icons.Default.Verified,
            containerColor = mood.choresAccent.copy(alpha = 0.22f),
            contentColor = mood.choresAccent
          )
        } else if (routine.approvalStatus == RoutineApprovalStatus.NEEDS_REVISION) {
          StatusBadgePill(
            text = "Needs Redo",
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
          )
        }
        routine.linkedSpaces.filter { it != RoutineTargetSpace.GENERAL }.take(4).forEach { space ->
          StatusBadgePill(
            text = space.shortBadge,
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
          )
        }
      }

      // Primary Run CTA Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Button(
          onClick = onStartRunner,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 46.dp)
            .testTag("btn_start_runner_${routine.id}")
        ) {
          Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(if (routine.isAllStepsComplete) "Re-Run Focus Timer" else "Start Focus Runner", maxLines = 1)
        }
        OutlinedButton(
          onClick = onEdit,
          modifier = Modifier
            .heightIn(min = 46.dp)
            .testTag("btn_edit_routine_${routine.id}")
        ) {
          Icon(Icons.Default.Edit, contentDescription = "Edit routine", modifier = Modifier.size(16.dp))
        }
      }

      // Parent Sign-Off Controls when Awaiting Approval
      if (routine.approvalStatus == RoutineApprovalStatus.AWAITING_APPROVAL && isParentOrAdmin) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = mood.choresAccent.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, mood.choresAccent.copy(alpha = 0.35f))
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Parent review",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.weight(1f)
            )
            OutlinedButton(
              onClick = { onRequestRevision("Please double-check missed steps.") },
              modifier = Modifier.heightIn(min = 40.dp)
            ) {
              Text("Redo")
            }
            Button(
              onClick = { onApprove("Great routine flow!") },
              colors = ButtonDefaults.buttonColors(containerColor = mood.sageAccent),
              modifier = Modifier
                .heightIn(min = 40.dp)
                .testTag("btn_approve_routine_${routine.id}")
            ) {
              Text("Approve")
            }
          }
        }
      }

      AnimatedVisibility(visible = expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
          routine.steps.sortedBy { it.sortOrder }.forEach { step ->
            val live = resolveStepStatus(step)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onToggleStep(step.id) }
                .padding(vertical = 4.dp, horizontal = 4.dp)
                .testTag("routine_step_toggle_${step.id}"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Icon(
                imageVector = if (step.checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = if (step.checked) "Completed" else "Pending",
                tint = if (step.checked) mood.sageAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
              )
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = step.title,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  textDecoration = if (step.checked) TextDecoration.LineThrough else TextDecoration.None,
                  color = if (step.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = "${step.estimatedMinutesRounded}m • ${live.liveSummary}",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (live.isLinkedEntityLiveCompleted) mood.sageAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              if (step.targetSpace != RoutineTargetSpace.GENERAL) {
                IconButton(
                  onClick = { onTriggerLinkedAction(step) },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_step_space_action_${step.id}")
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = live.actionLabel,
                    tint = MaterialTheme.colorScheme.primary
                  )
                }
              }
            }
          }

          if (showManagementActions) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              OutlinedButton(onClick = onTogglePin, modifier = Modifier.heightIn(min = 40.dp)) {
                Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (routine.pinned) "Unpin" else "Pin")
              }
              OutlinedButton(onClick = onResetRoutine, modifier = Modifier.heightIn(min = 40.dp)) {
                Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset")
              }
              OutlinedButton(onClick = onSaveAsBlueprint, modifier = Modifier.heightIn(min = 40.dp)) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Blueprint")
              }
              OutlinedButton(onClick = onPrintSingle, modifier = Modifier.heightIn(min = 40.dp)) {
                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Print Sheet")
              }
              OutlinedButton(onClick = onDelete, modifier = Modifier.heightIn(min = 40.dp)) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Delete", color = MaterialTheme.colorScheme.error)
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
internal fun RoutineBlueprintCard(
  template: HouseholdRoutine,
  isBuiltIn: Boolean,
  onUseBlueprint: () -> Unit,
  onDelete: (() -> Unit)?
) {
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
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(template.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
          Text(
            text = "${template.timeBlock.displayName} • ${template.steps.size} steps • ~${template.totalEstimatedMinutes}m",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
          )
        }
        if (!isBuiltIn && onDelete != null) {
          IconButton(onClick = onDelete) {
            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete blueprint", tint = MaterialTheme.colorScheme.error)
          }
        }
      }
      if (template.description.isNotBlank()) {
        Text(
          text = template.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        template.linkedSpaces.filter { it != RoutineTargetSpace.GENERAL }.forEach { space ->
          StatusBadgePill(
            text = space.shortBadge,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
          )
        }
      }
      Button(
        onClick = onUseBlueprint,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 44.dp)
          .testTag("btn_use_routine_tpl_${template.id}")
      ) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Add to My Routines")
      }
    }
  }
}

@Composable
internal fun RoutineHistoryRunCard(
  run: RoutineRunLog,
  sageAccent: Color,
  onReRun: () -> Unit
) {
  val dateStr = rememberTimestampLabel(run.timestampMillis)
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      RoutineProgressRing(
        progress = run.completionPercent / 100f,
        size = 46.dp,
        strokeWidth = 4.5.dp,
        accentColor = sageAccent,
        centerLabel = "${run.completionPercent}%"
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(run.routineTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
          text = "$dateStr • ${run.completedStepCount}/${run.totalStepCount} steps • by ${run.completedByMemberName.ifBlank { "Family" }}" +
            if (run.durationSecondsSpent > 0) " • ${run.durationSecondsSpent / 60}m" else "" +
            if (run.pointsAwarded > 0) " • +${run.pointsAwarded} pts" else "",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (run.notes.isNotBlank()) {
          Text(run.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      OutlinedButton(
        onClick = onReRun,
        modifier = Modifier.heightIn(min = 40.dp)
      ) {
        Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text("Re-Run")
      }
    }
  }
}

@Composable
internal fun RoutineEmptyStateCard(
  title: String,
  subtitle: String,
  primaryLabel: String,
  onPrimary: () -> Unit,
  secondaryLabel: String? = null,
  onSecondary: (() -> Unit)? = null
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(34.dp), tint = MaterialTheme.colorScheme.primary)
      Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onPrimary, modifier = Modifier.heightIn(min = 44.dp)) {
          Text(primaryLabel)
        }
        if (secondaryLabel != null && onSecondary != null) {
          OutlinedButton(onClick = onSecondary, modifier = Modifier.heightIn(min = 44.dp)) {
            Text(secondaryLabel)
          }
        }
      }
    }
  }
}

@Composable
private fun rememberTimestampLabel(timestampMillis: Long): String {
  return SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(timestampMillis))
}
