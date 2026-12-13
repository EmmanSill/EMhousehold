package com.example.familyos.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdActivityEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CollapsibleRecentActivitySection(
  activities: List<HouseholdActivityEvent>,
  modifier: Modifier = Modifier,
  title: String = "Recent Activity",
  subtitle: String? = null,
  members: List<FamilyMember> = emptyList(),
  isAdmin: Boolean = false,
  isClearingLog: Boolean = false,
  maxVisibleItems: Int = 6,
  initiallyExpanded: Boolean = false,
  onClearLog: () -> Unit = {},
  onOpenEvent: ((HouseholdActivityEvent) -> Unit)? = null,
  headerTestTag: String = "recent_activity_toggle",
  clearButtonTestTag: String = "btn_clear_activity_log"
) {
  var isExpanded by rememberSaveable(headerTestTag) { mutableStateOf(initiallyExpanded) }
  var showClearConfirm by remember { mutableStateOf(false) }
  val timeFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }
  val chevronRotation by animateFloatAsState(
    targetValue = if (isExpanded) 180f else 0f,
    label = "activity_chevron_rotation"
  )

  val previewText = when {
    subtitle != null && activities.isEmpty() -> subtitle
    activities.isNotEmpty() -> {
      val latest = activities.first()
      "${latest.actorName}: ${latest.summary}"
    }
    else -> "Tap to view household updates"
  }

  GlassCard(modifier = modifier.fillMaxWidth()) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(12.dp))
          .clickable { isExpanded = !isExpanded }
          .padding(vertical = 4.dp)
          .testTag(headerTestTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
          modifier = Modifier.size(36.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Icon(
              imageVector = Icons.Default.History,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(19.dp)
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            SemanticStatusPill(
              text = if (activities.isEmpty()) "Empty" else "${activities.size}",
              tone = if (activities.isEmpty()) StatusPillTone.NEUTRAL else StatusPillTone.INFO
            )
          }
          if (!isExpanded) {
            Text(
              text = previewText,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        if (isAdmin && activities.isNotEmpty()) {
          TextButton(
            onClick = { showClearConfirm = true },
            enabled = !isClearingLog,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag(clearButtonTestTag),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
          ) {
            if (isClearingLog) {
              CircularProgressIndicator(
                modifier = Modifier.size(15.dp),
                strokeWidth = 2.dp
              )
            } else {
              Icon(
                imageVector = Icons.Default.DeleteSweep,
                contentDescription = "Clear activity log",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(17.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "Clear",
                style = MaterialTheme.typography.labelMedium.copy(
                  color = MaterialTheme.colorScheme.error,
                  fontWeight = FontWeight.Bold
                )
              )
            }
          }
        }

        Icon(
          imageVector = Icons.Default.ExpandMore,
          contentDescription = if (isExpanded) "Collapse $title" else "Expand $title",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier
            .size(22.dp)
            .rotate(chevronRotation)
        )
      }

      AnimatedVisibility(
        visible = isExpanded,
        enter = expandVertically(animationSpec = spring()) + fadeIn(),
        exit = shrinkVertically(animationSpec = spring()) + fadeOut()
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
          if (activities.isEmpty()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Icon(
                imageVector = Icons.Default.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
              )
              Text(
                text = "No recent household updates yet. Changes to meals, groceries, chores, and settings appear here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          } else {
            activities.take(maxVisibleItems).forEach { act ->
              val matchedMember = members.firstOrNull {
                it.name.equals(act.actorName, ignoreCase = true)
              }
              val colorHex = matchedMember?.avatarColorHex ?: "#4A66F5"
              val rowModifier = if (onOpenEvent != null) {
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { onOpenEvent(act) }
                  .padding(vertical = 4.dp, horizontal = 4.dp)
              } else {
                Modifier
                  .fillMaxWidth()
                  .padding(vertical = 2.dp)
              }
              Row(
                modifier = rowModifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                MemberAvatarDot(
                  name = act.actorName,
                  colorHex = colorHex,
                  size = 28.dp,
                  photoUri = matchedMember?.avatarPhotoUri
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${act.actorName}: ${act.summary}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    SemanticStatusPill(
                      text = act.entityCategory.displayName,
                      tone = StatusPillTone.INFO
                    )
                    Text(
                      text = timeFmt.format(Date(act.timestampMillis)),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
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

  if (showClearConfirm) {
    AdminClearActivityLogDialog(
      entryCount = activities.size,
      isClearing = isClearingLog,
      onConfirm = {
        showClearConfirm = false
        onClearLog()
      },
      onDismiss = { showClearConfirm = false }
    )
  }
}

@Composable
fun AdminClearActivityLogDialog(
  entryCount: Int,
  isClearing: Boolean = false,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit
) {
  AlertDialog(
    onDismissRequest = { if (!isClearing) onDismiss() },
    icon = {
      Icon(
        imageVector = Icons.Default.DeleteSweep,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error
      )
    },
    title = {
      Text(
        text = "Clear Household Activity Log?",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
      )
    },
    text = {
      Text(
        text = "This Admin action removes all $entryCount recorded activity ${if (entryCount == 1) "entry" else "entries"} from this device and synced household feed. Meals, chores, recipes, and inventory stay untouched.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        enabled = !isClearing,
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.error,
          contentColor = MaterialTheme.colorScheme.onError
        ),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("btn_confirm_clear_activity_log"),
        shape = RoundedCornerShape(12.dp)
      ) {
        Text("Clear Log", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        enabled = !isClearing,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("btn_cancel_clear_activity_log"),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Text("Cancel", fontWeight = FontWeight.Bold)
      }
    }
  )
}
