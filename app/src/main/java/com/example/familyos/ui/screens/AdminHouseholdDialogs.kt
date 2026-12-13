package com.example.familyos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseRuleCategory
import com.example.familyos.model.HouseholdQuietHoursConfig
import com.example.familyos.model.HouseholdRule
import com.example.familyos.ui.components.AdaptiveFormDialog
import com.example.familyos.ui.components.GovernanceActionBanner
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminHouseRuleEditorDialog(
  existingRule: HouseholdRule? = null,
  onDismiss: () -> Unit,
  onSave: (HouseholdRule) -> Unit
) {
  var title by remember(existingRule) { mutableStateOf(existingRule?.title.orEmpty()) }
  var description by remember(existingRule) { mutableStateOf(existingRule?.description.orEmpty()) }
  var category by remember(existingRule) { mutableStateOf(existingRule?.category ?: HouseRuleCategory.GENERAL) }
  var isPinned by remember(existingRule) { mutableStateOf(existingRule?.pinned ?: false) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existingRule == null) "Add House Rule" else "Edit House Rule",
    subtitle = "Shared with every approved member across all devices",
    headerTrailing = {
      Icon(
        imageVector = Icons.Default.Gavel,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary
      )
    },
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = if (existingRule == null) "Add Rule" else "Save Rule",
        onCancel = onDismiss,
        onConfirm = {
          onSave(
            HouseholdRule(
              id = existingRule?.id ?: "rule_${UUID.randomUUID().toString().take(8)}",
              title = title.trim(),
              description = description.trim(),
              category = category,
              pinned = isPinned,
              updatedAtMillis = System.currentTimeMillis()
            )
          )
        },
        confirmEnabled = title.trim().isNotEmpty(),
        cancelTestTag = "btn_cancel_house_rule",
        confirmTestTag = "btn_save_house_rule"
      )
    }
  ) {
    OutlinedTextField(
      value = title,
      onValueChange = { if (it.length <= 80) title = it },
      label = { Text("Rule Title") },
      placeholder = { Text("e.g. Rinse dishes before leaving the kitchen") },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("input_house_rule_title")
    )

    OutlinedTextField(
      value = description,
      onValueChange = { if (it.length <= 240) description = it },
      label = { Text("Details & Expectations (optional)") },
      placeholder = { Text("Add helpful context for the whole household...") },
      minLines = 2,
      maxLines = 4,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("input_house_rule_description")
    )

    Text(
      text = "Category",
      style = MaterialTheme.typography.labelLarge.copy(
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary
      )
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      HouseRuleCategory.entries.forEach { cat ->
        FilterChip(
          selected = category == cat,
          onClick = { category = cat },
          label = { Text(cat.displayName, fontWeight = FontWeight.Bold) },
          leadingIcon = if (category == cat) {
            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
          } else null,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("chip_rule_cat_${cat.name.lowercase()}")
        )
      }
    }

    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f)
        ) {
          Icon(
            imageVector = Icons.Default.PushPin,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
          )
          Column {
            Text(
              text = "Pin to top of House Rules",
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
              text = "Keep this rule highlighted for everyone",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        }
        Switch(
          checked = isPinned,
          onCheckedChange = { isPinned = it },
          modifier = Modifier.testTag("switch_pin_house_rule")
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminQuietHoursEditorDialog(
  currentConfig: HouseholdQuietHoursConfig,
  onDismiss: () -> Unit,
  onSave: (HouseholdQuietHoursConfig) -> Unit
) {
  val parsedStart = remember(currentConfig.startTime) {
    val parts = currentConfig.startTime.split(":")
    (parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 22) to
      (parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0)
  }
  val parsedEnd = remember(currentConfig.endTime) {
    val parts = currentConfig.endTime.split(":")
    (parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 7) to
      (parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0)
  }
  var enabled by remember(currentConfig) { mutableStateOf(currentConfig.enabled) }
  var startHour by remember(currentConfig) { mutableIntStateOf(parsedStart.first) }
  var startMinute by remember(currentConfig) { mutableIntStateOf(parsedStart.second) }
  var endHour by remember(currentConfig) { mutableIntStateOf(parsedEnd.first) }
  var endMinute by remember(currentConfig) { mutableIntStateOf(parsedEnd.second) }
  var allowUrgentOnly by remember(currentConfig) { mutableStateOf(currentConfig.allowUrgentOnly) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Household Quiet Hours",
    subtitle = "Shared restful hours synced across household devices",
    headerTrailing = {
      Icon(
        imageVector = Icons.Default.Bedtime,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary
      )
    },
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Schedule",
        onCancel = onDismiss,
        onConfirm = {
          onSave(
            HouseholdQuietHoursConfig(
              enabled = enabled,
              startTime = String.format(Locale.US, "%02d:%02d", startHour, startMinute),
              endTime = String.format(Locale.US, "%02d:%02d", endHour, endMinute),
              allowUrgentOnly = allowUrgentOnly
            )
          )
        },
        cancelTestTag = "btn_cancel_quiet_hours",
        confirmTestTag = "btn_save_quiet_hours"
      )
    }
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Enable Quiet Hours",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = if (enabled) {
              String.format(Locale.US, "Active %02d:%02d – %02d:%02d", startHour, startMinute, endHour, endMinute)
            } else {
              "Currently disabled"
            },
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = enabled,
          onCheckedChange = { enabled = it },
          modifier = Modifier.testTag("switch_quiet_hours_enabled")
        )
      }
    }

    Text(
      text = "Quick Presets",
      style = MaterialTheme.typography.labelLarge.copy(
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary
      )
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      val presets = listOf(
        Triple("21:30 – 06:30", 21 to 30, 6 to 30),
        Triple("22:00 – 07:00", 22 to 0, 7 to 0),
        Triple("23:00 – 08:00", 23 to 0, 8 to 0)
      )
      presets.forEach { (label, start, end) ->
        val selected = startHour == start.first && startMinute == start.second &&
          endHour == end.first && endMinute == end.second
        FilterChip(
          selected = selected,
          onClick = {
            enabled = true
            startHour = start.first
            startMinute = start.second
            endHour = end.first
            endMinute = end.second
          },
          label = { Text(label, fontWeight = FontWeight.Bold) },
          modifier = Modifier.heightIn(min = 48.dp)
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      HourStepperCard(
        label = "Start Time",
        hour = startHour,
        minute = startMinute,
        enabled = enabled,
        onDecrement = { startHour = (startHour + 23) % 24 },
        onIncrement = { startHour = (startHour + 1) % 24 },
        modifier = Modifier.weight(1f)
      )
      HourStepperCard(
        label = "End Time",
        hour = endHour,
        minute = endMinute,
        enabled = enabled,
        onDecrement = { endHour = (endHour + 23) % 24 },
        onIncrement = { endHour = (endHour + 1) % 24 },
        modifier = Modifier.weight(1f)
      )
    }

    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Allow Urgent Alerts",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Still allow allergy safety or critical household reminders",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = allowUrgentOnly,
          onCheckedChange = { allowUrgentOnly = it },
          enabled = enabled,
          modifier = Modifier.testTag("switch_quiet_hours_urgent")
        )
      }
    }
  }
}

@Composable
private fun HourStepperCard(
  label: String,
  hour: Int,
  minute: Int,
  enabled: Boolean,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.Bold
        )
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        IconButton(onClick = onDecrement, enabled = enabled) {
          Icon(Icons.Default.Remove, contentDescription = "Earlier hour")
        }
        Text(
          text = String.format(Locale.US, "%02d:%02d", hour, minute),
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
        )
        IconButton(onClick = onIncrement, enabled = enabled) {
          Icon(Icons.Default.Add, contentDescription = "Later hour")
        }
      }
    }
  }
}

@Composable
fun TransferOwnershipDialog(
  candidates: List<FamilyMember>,
  householdName: String,
  isTransferring: Boolean,
  onConfirmTransfer: (FamilyMember) -> Unit,
  onDismiss: () -> Unit
) {
  var selectedMemberId by remember(candidates) { mutableStateOf(candidates.firstOrNull()?.id.orEmpty()) }
  var isConfirmStep by remember { mutableStateOf(false) }
  var confirmText by remember { mutableStateOf("") }

  val selectedMember = candidates.firstOrNull { it.id == selectedMemberId }

  AdaptiveFormDialog(
    onDismissRequest = { if (!isTransferring) onDismiss() },
    title = "Transfer Household Ownership",
    subtitle = "Hand over Founding Creator control for $householdName",
    headerTrailing = {
      Icon(
        imageVector = Icons.Default.SwapHoriz,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error
      )
    },
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (isConfirmStep) {
          OutlinedButton(
            onClick = {
              isConfirmStep = false
              confirmText = ""
            },
            enabled = !isTransferring,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_transfer_owner_back"),
            shape = RoundedCornerShape(12.dp)
          ) {
            Text("Back", fontWeight = FontWeight.Bold)
          }
          Button(
            onClick = {
              if (selectedMember != null) {
                onConfirmTransfer(selectedMember)
              }
            },
            enabled = !isTransferring && selectedMember != null && confirmText.trim().equals("TRANSFER", ignoreCase = true),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_confirm_transfer_ownership"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError
            )
          ) {
            if (isTransferring) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onError
              )
            } else {
              Text("Transfer Now", fontWeight = FontWeight.ExtraBold)
            }
          }
        } else {
          com.example.familyos.ui.components.AdaptiveDialogActionFooter(
            cancelLabel = "Cancel",
            confirmLabel = "Continue",
            onCancel = onDismiss,
            onConfirm = { isConfirmStep = true },
            confirmEnabled = selectedMember != null,
            isDestructive = true,
            cancelTestTag = "btn_cancel_transfer_ownership",
            confirmTestTag = "btn_continue_transfer_ownership"
          )
        }
      }
    }
  ) {
    if (candidates.isEmpty()) {
      GovernanceActionBanner(
        message = "No other approved household members are eligible yet. Approve another member via your Family Code first.",
        isWarning = true
      )
    } else if (!isConfirmStep) {
      GovernanceActionBanner(
        message = "The new owner becomes Founding Creator with invite, approval, and ownership powers. You automatically stay a Co-Admin."
      )
      Text(
        text = "Select New Household Owner",
        style = MaterialTheme.typography.labelLarge.copy(
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.ExtraBold
        )
      )
      candidates.forEach { member ->
        val isSelected = member.id == selectedMember?.id
        val fallbackColor = MaterialTheme.colorScheme.primary
        val avatarColor = remember(member.avatarColorHex) {
          runCatching { Color(android.graphics.Color.parseColor(member.avatarColorHex)) }
            .getOrDefault(fallbackColor)
        }
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { selectedMemberId = member.id }
            .testTag("transfer_candidate_${member.id}"),
          shape = RoundedCornerShape(14.dp),
          color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
          border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
          )
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(avatarColor),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = member.name.firstOrNull()?.uppercaseChar()?.toString() ?: "M",
                style = MaterialTheme.typography.labelLarge.copy(color = Color.White, fontWeight = FontWeight.ExtraBold)
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = member.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = member.role.ifBlank { "Member" },
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            }
            if (isSelected) {
              Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary
              )
            }
          }
        }
      }
    } else if (selectedMember != null) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Warning,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
              text = "Confirm Ownership Transfer",
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onErrorContainer
              )
            )
          }
          Text(
            text = "${selectedMember.name} will become the Founding Creator of $householdName immediately. You will remain a Co-Admin and keep access to all spaces.",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onErrorContainer)
          )
        }
      }

      OutlinedTextField(
        value = confirmText,
        onValueChange = { confirmText = it },
        label = { Text("Type TRANSFER to confirm") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_confirm_transfer_keyword")
      )
    }
  }
}

@Composable
fun ConfirmRemoveMemberDialog(
  member: FamilyMember,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit
) {
  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Remove ${member.name}?",
    subtitle = "Revokes household access and removes their roster entry",
    headerTrailing = {
      Icon(
        imageVector = Icons.Default.DeleteForever,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error
      )
    },
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Remove",
        onCancel = onDismiss,
        onConfirm = onConfirm,
        isDestructive = true,
        cancelTestTag = "btn_cancel_remove_member",
        confirmTestTag = "btn_confirm_remove_member"
      )
    }
  ) {
    GovernanceActionBanner(
      message = "${member.name} will lose live cloud access to this household right away. They can rejoin later if you share your Family Code and approve them again.",
      isWarning = true
    )
  }
}

@Composable
fun ConfirmRegenerateCodeDialog(
  currentCode: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit
) {
  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Rotate Family Code?",
    subtitle = "Replaces $currentCode with a brand-new unique invite code",
    headerTrailing = {
      Icon(
        imageVector = Icons.Default.Key,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary
      )
    },
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Rotate Code",
        onCancel = onDismiss,
        onConfirm = onConfirm,
        confirmTestTag = "btn_confirm_regenerate_code"
      )
    }
  ) {
    GovernanceActionBanner(
      message = "The old code ($currentCode) stops accepting new join requests immediately. Already-approved members keep full direct access."
    )
  }
}

@Composable
fun ConfirmClearAuditLogsDialog(
  logCount: Int,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit
) {
  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Clear Audit Log?",
    subtitle = "Permanently deletes $logCount recorded governance event(s)",
    headerTrailing = {
      Icon(
        imageVector = Icons.Default.DeleteForever,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error
      )
    },
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Clear History",
        onCancel = onDismiss,
        onConfirm = onConfirm,
        isDestructive = true,
        confirmTestTag = "btn_confirm_clear_audit_logs"
      )
    }
  ) {
    GovernanceActionBanner(
      message = "Only the Founding Creator can clear the audit history. Future admin actions will continue to be logged automatically.",
      isWarning = true
    )
  }
}
