package com.example.familyos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.NotificationEngine
import com.example.familyos.model.DeviceNotificationPreferences
import com.example.familyos.model.NotificationActionStatus
import com.example.familyos.model.NotificationChannelStatusInfo
import com.example.familyos.model.NotificationEntityType
import com.example.familyos.model.NotificationInboxRecord
import com.example.familyos.model.NotificationSpaceKey
import com.example.familyos.model.NotificationSystemHealth
import com.example.familyos.model.ReminderCategory
import com.example.familyos.model.ScheduledReminderItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun iconForSpaceKey(spaceKey: NotificationSpaceKey): ImageVector = when (spaceKey) {
  NotificationSpaceKey.KITCHEN -> Icons.Default.Restaurant
  NotificationSpaceKey.CALENDAR -> Icons.Default.CalendarMonth
  NotificationSpaceKey.CHORES -> Icons.Default.CleaningServices
  NotificationSpaceKey.MAINTENANCE -> Icons.Default.Handyman
  NotificationSpaceKey.WARDROBE -> Icons.Default.Checkroom
  NotificationSpaceKey.BODY_CARE -> Icons.Default.Spa
  NotificationSpaceKey.RELATIONSHIPS -> Icons.Default.Favorite
  NotificationSpaceKey.BUDGET -> Icons.Default.AccountBalanceWallet
  NotificationSpaceKey.FINANCE -> Icons.Default.AccountBalanceWallet
  NotificationSpaceKey.FINANCE_FORESIGHT -> Icons.AutoMirrored.Filled.TrendingUp
  NotificationSpaceKey.HOME_BANK -> Icons.Default.Savings
  NotificationSpaceKey.DAILY_BRIEFING -> Icons.Default.WbSunny
  NotificationSpaceKey.HOUSEHOLD_SYNC -> Icons.Default.Group
  NotificationSpaceKey.LIBRARY_GROWTH -> Icons.Default.CalendarMonth
}

fun iconForReminderCategory(category: ReminderCategory): ImageVector = when (category) {
  ReminderCategory.MEAL_PREP -> Icons.Default.Restaurant
  ReminderCategory.EXPIRING_INGREDIENT -> Icons.Default.Warning
  ReminderCategory.GROCERY_TRIP -> Icons.Default.ShoppingCart
  ReminderCategory.CALENDAR_EVENT -> Icons.Default.CalendarMonth
  ReminderCategory.CHORE_DUE -> Icons.Default.CleaningServices
  ReminderCategory.HOME_MAINTENANCE -> Icons.Default.Handyman
  ReminderCategory.WARDROBE_WASH -> Icons.Default.Checkroom
  ReminderCategory.BODY_CARE_ROUTINE -> Icons.Default.Spa
  ReminderCategory.RELATIONSHIP_DATE -> Icons.Default.Favorite
  ReminderCategory.BUDGET_WARNING -> Icons.Default.AccountBalanceWallet
  ReminderCategory.FINANCE_BILL -> Icons.Default.AccountBalanceWallet
  ReminderCategory.FINANCE_FORESIGHT -> Icons.AutoMirrored.Filled.TrendingUp
  ReminderCategory.HOME_BANK_APPROVAL -> Icons.Default.Savings
  ReminderCategory.DAILY_BRIEFING -> Icons.Default.WbSunny
}

@Composable
fun accentColorForSpaceKey(spaceKey: NotificationSpaceKey): Color {
  val cs = MaterialTheme.colorScheme
  return when (spaceKey) {
    NotificationSpaceKey.KITCHEN -> cs.primary
    NotificationSpaceKey.CALENDAR -> cs.primary
    NotificationSpaceKey.CHORES -> cs.secondary
    NotificationSpaceKey.MAINTENANCE -> cs.tertiary
    NotificationSpaceKey.WARDROBE -> cs.tertiary
    NotificationSpaceKey.BODY_CARE -> cs.primary.copy(alpha = 0.85f)
    NotificationSpaceKey.RELATIONSHIPS -> cs.error
    NotificationSpaceKey.BUDGET -> cs.secondary
    NotificationSpaceKey.FINANCE -> cs.primary
    NotificationSpaceKey.FINANCE_FORESIGHT -> cs.error
    NotificationSpaceKey.HOME_BANK -> cs.secondary
    NotificationSpaceKey.DAILY_BRIEFING -> cs.primary
    NotificationSpaceKey.HOUSEHOLD_SYNC -> cs.onSurfaceVariant
    NotificationSpaceKey.LIBRARY_GROWTH -> cs.tertiary
  }
}

fun formatRelativeTimestamp(epochMillis: Long): String {
  val diff = System.currentTimeMillis() - epochMillis
  return when {
    diff < 60_000L -> "Just now"
    diff < 3_600_000L -> "${(diff / 60_000L).coerceAtLeast(1)}m ago"
    diff < 86_400_000L -> "${(diff / 3_600_000L).coerceAtLeast(1)}h ago"
    else -> SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(epochMillis))
  }
}

fun formatShortTime(epochMillis: Long): String {
  return SimpleDateFormat("HH:mm", Locale.US).format(Date(epochMillis))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationHealthBannerCard(
  health: NotificationSystemHealth,
  armedCount: Int,
  unreadCount: Int,
  onRequestNotificationPermission: () -> Unit,
  onOpenExactAlarmSettings: () -> Unit,
  onOpenSystemNotifSettings: () -> Unit,
  onRearmAll: () -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val allHealthy = health.areSystemNotificationsEnabled && health.canScheduleExactAlarms
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (allHealthy) cs.primaryContainer.copy(alpha = 0.55f)
      else cs.errorContainer.copy(alpha = 0.45f)
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (allHealthy) cs.primary else cs.error),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = if (allHealthy) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
            contentDescription = "Notification system status",
            tint = if (allHealthy) cs.onPrimary else cs.onError,
            modifier = Modifier.size(22.dp)
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (allHealthy) "Android Alerts Ready" else "Notification Setup Needed",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = cs.onSurface
          )
          Text(
            text = "$armedCount upcoming alert(s) • $unreadCount unread • Quiet ${health.quietHoursWindowLabel}",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
          )
        }
        IconButton(
          onClick = onRearmAll,
          modifier = Modifier
            .size(48.dp)
            .testTag("notif_rearm_all_button")
        ) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "Re-arm all notification alarms",
            tint = cs.primary
          )
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        StatusPillChip(
          icon = if (health.areSystemNotificationsEnabled) Icons.Default.CheckCircle else Icons.Default.Warning,
          label = if (health.areSystemNotificationsEnabled) "Shade Enabled" else "Alerts Blocked",
          highlighted = health.areSystemNotificationsEnabled
        )
        StatusPillChip(
          icon = Icons.Default.AccessAlarm,
          label = if (health.canScheduleExactAlarms) "Exact Alarms On" else "Battery Fallback",
          highlighted = health.canScheduleExactAlarms
        )
        StatusPillChip(
          icon = Icons.Default.Bedtime,
          label = if (health.isCurrentlyInQuietHours) "Quiet Hours Active" else "Quiet ${health.quietHoursWindowLabel}",
          highlighted = !health.isCurrentlyInQuietHours
        )
      }

      if (!health.areSystemNotificationsEnabled || !health.canScheduleExactAlarms) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          if (!health.areSystemNotificationsEnabled) {
            Button(
              onClick = onRequestNotificationPermission,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("notif_grant_permission_button")
            ) {
              Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Allow Alerts")
            }
          }
          if (!health.canScheduleExactAlarms) {
            FilledTonalButton(
              onClick = onOpenExactAlarmSettings,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("notif_enable_exact_alarms_button")
            ) {
              Icon(Icons.Default.AccessAlarm, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Enable Exact Alarms")
            }
          }
          OutlinedButton(
            onClick = onOpenSystemNotifSettings,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("notif_open_os_settings_button")
          ) {
            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("OS Settings")
          }
        }
      }
    }
  }
}

@Composable
private fun StatusPillChip(
  icon: ImageVector,
  label: String,
  highlighted: Boolean
) {
  val cs = MaterialTheme.colorScheme
  Surface(
    shape = RoundedCornerShape(50),
    color = if (highlighted) cs.surface.copy(alpha = 0.88f) else cs.error.copy(alpha = 0.14f)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (highlighted) cs.primary else cs.error,
        modifier = Modifier.size(14.dp)
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = if (highlighted) cs.onSurface else cs.error
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationInboxCard(
  record: NotificationInboxRecord,
  defaultSnoozeMinutes: Int,
  onMarkDone: () -> Unit,
  onSnooze: () -> Unit,
  onOpen: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val spaceColor = accentColorForSpaceKey(record.spaceKey)
  val canMarkDone = record.actionStatus != NotificationActionStatus.COMPLETED_FROM_SHADE &&
    record.entityId.isNotBlank() &&
    record.entityType in setOf(
      NotificationEntityType.CHORE,
      NotificationEntityType.MEAL,
      NotificationEntityType.BODY_ROUTINE,
      NotificationEntityType.MAINTENANCE_TASK,
      NotificationEntityType.FINANCE_BILL,
      NotificationEntityType.HOME_BANK_TRANSFER
    )
  val markDoneLabel = when (record.entityType) {
    NotificationEntityType.FINANCE_BILL -> "Mark Paid"
    NotificationEntityType.HOME_BANK_TRANSFER -> "Approve"
    else -> "Mark Done"
  }
  val openLabel = if (record.entityType == NotificationEntityType.FINANCE_FORESIGHT || record.spaceKey == NotificationSpaceKey.FINANCE_FORESIGHT) {
    "Open Foresight"
  } else {
    "Open"
  }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onOpen)
      .testTag("notif_inbox_card_${record.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (!record.isRead) cs.surfaceContainerHigh else cs.surfaceContainerLow
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = if (!record.isRead) 1.dp else 0.dp)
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
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(spaceColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = iconForSpaceKey(record.spaceKey),
            contentDescription = record.spaceKey.displayName,
            tint = spaceColor,
            modifier = Modifier.size(20.dp)
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            if (!record.isRead) {
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(cs.primary)
              )
            }
            Text(
              text = record.title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = if (!record.isRead) FontWeight.Bold else FontWeight.SemiBold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              color = cs.onSurface
            )
          }
          Text(
            text = "${record.spaceKey.shortLabel} • ${formatRelativeTimestamp(record.createdAtMillis)}",
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant
          )
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = when (record.actionStatus) {
            NotificationActionStatus.COMPLETED_FROM_SHADE -> cs.primaryContainer
            NotificationActionStatus.SNOOZED,
            NotificationActionStatus.DEFERRED_QUIET_HOURS -> cs.tertiaryContainer
            else -> cs.surfaceVariant
          }
        ) {
          Text(
            text = when {
              record.actionStatus == NotificationActionStatus.SNOOZED && record.snoozedUntilMillis > 0L ->
                "Until ${formatShortTime(record.snoozedUntilMillis)}"
              record.actionStatus == NotificationActionStatus.DEFERRED_QUIET_HOURS && record.snoozedUntilMillis > 0L ->
                "Held -> ${formatShortTime(record.snoozedUntilMillis)}"
              else -> record.actionStatus.displayName
            },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            color = cs.onSurfaceVariant
          )
        }
      }

      Text(
        text = record.body,
        style = MaterialTheme.typography.bodySmall,
        color = cs.onSurfaceVariant,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        if (canMarkDone) {
          FilledTonalButton(
            onClick = onMarkDone,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("notif_inbox_done_${record.id}")
          ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(markDoneLabel, style = MaterialTheme.typography.labelMedium)
          }
        }
        if (record.actionStatus != NotificationActionStatus.COMPLETED_FROM_SHADE) {
          OutlinedButton(
            onClick = onSnooze,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("notif_inbox_snooze_${record.id}")
          ) {
            Icon(Icons.Default.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
              "Snooze ${NotificationEngine.formatSnoozeLabel(defaultSnoozeMinutes)}",
              style = MaterialTheme.typography.labelMedium
            )
          }
        }
        TextButton(
          onClick = onOpen,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("notif_inbox_open_${record.id}")
        ) {
          Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(openLabel)
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier
            .size(48.dp)
            .testTag("notif_inbox_delete_${record.id}")
        ) {
          Icon(
            imageVector = Icons.Default.DeleteOutline,
            contentDescription = "Delete notification record",
            tint = cs.onSurfaceVariant
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpcomingReminderCard(
  item: ScheduledReminderItem,
  onOpen: () -> Unit,
  onSelectMealLeadMinutes: ((Int) -> Unit)? = null,
  onSyncMealToCalendar: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  val spaceColor = accentColorForSpaceKey(item.spaceKey)
  Card(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onOpen)
      .testTag("upcoming_reminder_card_${item.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(spaceColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = iconForReminderCategory(item.category),
            contentDescription = item.category.displayName,
            tint = spaceColor,
            modifier = Modifier.size(20.dp)
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = cs.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = item.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = cs.primaryContainer.copy(alpha = 0.65f)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Icon(
              imageVector = if (item.usesExactAlarm) Icons.Default.AlarmOn else Icons.Default.Kitchen,
              contentDescription = null,
              tint = cs.onPrimaryContainer,
              modifier = Modifier.size(13.dp)
            )
            Text(
              text = item.triggerTimeLabel,
              style = MaterialTheme.typography.labelSmall,
              color = cs.onPrimaryContainer
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = cs.surfaceVariant
        ) {
          Text(
            text = if (item.usesExactAlarm) "Exact Alarm" else "Daily Digest",
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }

      if (onSelectMealLeadMinutes != null || onSyncMealToCalendar != null) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          if (onSelectMealLeadMinutes != null) {
            listOf(15, 30, 60).forEach { mins ->
              FilterChip(
                selected = item.leadMinutes == mins,
                onClick = { onSelectMealLeadMinutes(mins) },
                label = { Text("${mins}m lead") },
                modifier = Modifier.heightIn(min = 48.dp)
              )
            }
          }
          if (onSyncMealToCalendar != null) {
            OutlinedButton(
              onClick = onSyncMealToCalendar,
              modifier = Modifier.heightIn(min = 48.dp)
            ) {
              Icon(Icons.Default.EventAvailable, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (item.isSyncedToCalendar) "Synced" else "Add to Calendar")
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuietHoursAndScopeCard(
  devicePrefs: DeviceNotificationPreferences,
  activePersonName: String,
  onUpdatePrefs: (DeviceNotificationPreferences) -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Section 1: Quiet Hours
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f)
        ) {
          Icon(Icons.Default.Bedtime, contentDescription = null, tint = cs.primary)
          Column {
            Text(
              text = "Quiet Hours",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = if (devicePrefs.quietHoursEnabled) {
                "Hold non-urgent alerts from ${devicePrefs.quietHoursStart} to ${devicePrefs.quietHoursEnd}"
              } else {
                "Deliver alerts at any hour"
              },
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurfaceVariant
            )
          }
        }
        Switch(
          checked = devicePrefs.quietHoursEnabled,
          onCheckedChange = { enabled ->
            onUpdatePrefs(devicePrefs.copy(quietHoursEnabled = enabled))
          },
          modifier = Modifier.testTag("notif_quiet_hours_switch")
        )
      }

      if (devicePrefs.quietHoursEnabled) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Quiet Window Start",
            style = MaterialTheme.typography.labelMedium,
            color = cs.onSurfaceVariant
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("21:00", "22:00", "23:00").forEach { start ->
              FilterChip(
                selected = devicePrefs.quietHoursStart == start,
                onClick = { onUpdatePrefs(devicePrefs.copy(quietHoursStart = start)) },
                label = { Text(start) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("notif_quiet_start_$start")
              )
            }
          }
          Text(
            text = "Resume Morning Alerts At",
            style = MaterialTheme.typography.labelMedium,
            color = cs.onSurfaceVariant
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("06:00", "07:00", "08:00").forEach { end ->
              FilterChip(
                selected = devicePrefs.quietHoursEnd == end,
                onClick = { onUpdatePrefs(devicePrefs.copy(quietHoursEnd = end)) },
                label = { Text(end) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("notif_quiet_end_$end")
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Allow Urgent Alerts During Quiet Hours",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
              )
              Text(
                text = "Let overdue chores and expiring food break through",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
              )
            }
            Switch(
              checked = devicePrefs.allowUrgentDuringQuietHours,
              onCheckedChange = { allow ->
                onUpdatePrefs(devicePrefs.copy(allowUrgentDuringQuietHours = allow))
              },
              modifier = Modifier.testTag("notif_quiet_urgent_bypass_switch")
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Allow Finance Urgent Warnings in Quiet Hours",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
              )
              Text(
                text = "Let critical cash crunch & same-day bill alerts break through",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
              )
            }
            Switch(
              checked = devicePrefs.allowFinanceUrgentDuringQuietHours,
              onCheckedChange = { allow ->
                onUpdatePrefs(devicePrefs.copy(allowFinanceUrgentDuringQuietHours = allow))
              },
              modifier = Modifier.testTag("notif_quiet_finance_bypass_switch")
            )
          }
        }
      }

      HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))

      // Section 2: My Tasks Only on This Device
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f)
        ) {
          Icon(Icons.Default.PersonPin, contentDescription = null, tint = cs.secondary)
          Column {
            Text(
              text = "My Tasks Only on This Device",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = if (devicePrefs.myTasksOnlyOnDevice) {
                "Only alerting for $activePersonName's chores, routines & meals"
              } else {
                "Alerting for all family members across this household"
              },
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurfaceVariant
            )
          }
        }
        Switch(
          checked = devicePrefs.myTasksOnlyOnDevice,
          onCheckedChange = { onlyMine ->
            onUpdatePrefs(devicePrefs.copy(myTasksOnlyOnDevice = onlyMine))
          },
          modifier = Modifier.testTag("notif_my_tasks_only_switch")
        )
      }

      HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))

      // Section 3: Default Snooze Duration
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Shade Snooze Duration",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(10, 15, 30, 60).forEach { mins ->
            FilterChip(
              selected = devicePrefs.defaultSnoozeMinutes == mins,
              onClick = { onUpdatePrefs(devicePrefs.copy(defaultSnoozeMinutes = mins)) },
              label = { Text(NotificationEngine.formatSnoozeLabel(mins)) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("notif_snooze_preset_$mins")
            )
          }
        }
      }

      HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))

      // Section 4: Per-Space Device Mutes
      Text(
        text = "Spaces Alerting on This Device",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
      )
      SpaceToggleRow(
        icon = Icons.Default.Restaurant,
        title = "Kitchen, Meals & Pantry",
        subtitle = "Prep reminders, expiry warnings, grocery trips",
        checked = devicePrefs.kitchenAlertsEnabled,
        testTag = "notif_space_kitchen_switch",
        onCheckedChange = { onUpdatePrefs(devicePrefs.copy(kitchenAlertsEnabled = it)) }
      )
      SpaceToggleRow(
        icon = Icons.Default.CalendarMonth,
        title = "Family Calendar Events",
        subtitle = "Lead-time alerts for appointments & shared plans",
        checked = devicePrefs.calendarAlertsEnabled,
        testTag = "notif_space_calendar_switch",
        onCheckedChange = { onUpdatePrefs(devicePrefs.copy(calendarAlertsEnabled = it)) }
      )
      SpaceToggleRow(
        icon = Icons.Default.CleaningServices,
        title = "Household Chores",
        subtitle = "Exact-time due chores & overdue digests",
        checked = devicePrefs.choreAlertsEnabled,
        testTag = "notif_space_chores_switch",
        onCheckedChange = { onUpdatePrefs(devicePrefs.copy(choreAlertsEnabled = it)) }
      )
      SpaceToggleRow(
        icon = Icons.Default.Handyman,
        title = "Home Maintenance & Upkeep",
        subtitle = "Due-today, seasonal & overdue home care alerts",
        checked = devicePrefs.maintenanceAlertsEnabled,
        testTag = "notif_space_maintenance_switch",
        onCheckedChange = { onUpdatePrefs(devicePrefs.copy(maintenanceAlertsEnabled = it)) }
      )
      SpaceToggleRow(
        icon = Icons.Default.Checkroom,
        title = "Wardrobe & Laundry",
        subtitle = "Wash basket and garment care digests",
        checked = devicePrefs.wardrobeAlertsEnabled,
        testTag = "notif_space_wardrobe_switch",
        onCheckedChange = { onUpdatePrefs(devicePrefs.copy(wardrobeAlertsEnabled = it)) }
      )
      SpaceToggleRow(
        icon = Icons.Default.Spa,
        title = "Body Care Rituals",
        subtitle = "Morning/evening routines & PAO expiry alerts",
        checked = devicePrefs.bodyCareAlertsEnabled,
        testTag = "notif_space_bodycare_switch",
        onCheckedChange = { onUpdatePrefs(devicePrefs.copy(bodyCareAlertsEnabled = it)) }
      )
      SpaceToggleRow(
        icon = Icons.Default.Favorite,
        title = "Relationships & Celebrations",
        subtitle = "Birthdays, anniversaries, gift prep & check-ins",
        checked = devicePrefs.relationshipAlertsEnabled,
        testTag = "notif_space_relationships_switch",
        onCheckedChange = { onUpdatePrefs(devicePrefs.copy(relationshipAlertsEnabled = it)) }
      )
      SpaceToggleRow(
        icon = Icons.Default.AccountBalanceWallet,
        title = "Household & Gift Budget",
        subtitle = "Spending threshold alerts for food & gifts",
        checked = devicePrefs.budgetAlertsEnabled,
        testTag = "notif_space_budget_switch",
        onCheckedChange = { onUpdatePrefs(devicePrefs.copy(budgetAlertsEnabled = it)) }
      )
      SpaceToggleRow(
        icon = Icons.Default.AccountBalanceWallet,
        title = "Finance Bills & Credit Cards",
        subtitle = "Upcoming bills, card due dates & Mark Paid shade actions",
        checked = devicePrefs.financeBillsAlertsEnabled,
        testTag = "notif_space_finance_bills_switch",
        onCheckedChange = { onUpdatePrefs(devicePrefs.copy(financeBillsAlertsEnabled = it)) }
      )
      SpaceToggleRow(
        icon = Icons.AutoMirrored.Filled.TrendingUp,
        title = "Finance Foresight Early Warnings",
        subtitle = "90-day cash crunch, bill spike, utilization & runway alerts",
        checked = devicePrefs.financeForesightAlertsEnabled,
        testTag = "notif_space_finance_foresight_switch",
        onCheckedChange = { onUpdatePrefs(devicePrefs.copy(financeForesightAlertsEnabled = it)) }
      )
      SpaceToggleRow(
        icon = Icons.Default.Savings,
        title = "Home Bank Approvals & Jars",
        subtitle = "Allowance transfer approvals & treasury backing alerts",
        checked = devicePrefs.homeBankAlertsEnabled,
        testTag = "notif_space_home_bank_switch",
        onCheckedChange = { onUpdatePrefs(devicePrefs.copy(homeBankAlertsEnabled = it)) }
      )
      SpaceToggleRow(
        icon = Icons.Default.WbSunny,
        title = "Daily & Weekly Briefings",
        subtitle = "Morning/evening digest and weekly email reminder",
        checked = devicePrefs.dailyBriefingAlertsEnabled,
        testTag = "notif_space_briefing_switch",
        onCheckedChange = { onUpdatePrefs(devicePrefs.copy(dailyBriefingAlertsEnabled = it)) }
      )
      SpaceToggleRow(
        icon = Icons.Default.Group,
        title = "Household Live Updates",
        subtitle = "Alerts when family members check off or add items",
        checked = devicePrefs.householdUpdatesEnabled,
        testTag = "notif_space_household_switch",
        onCheckedChange = { onUpdatePrefs(devicePrefs.copy(householdUpdatesEnabled = it)) }
      )

      if (devicePrefs.dailyBriefingAlertsEnabled) {
        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
        Text(
          text = "Briefing & Email Digest Schedule",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold
        )
        SpaceToggleRow(
          icon = Icons.AutoMirrored.Filled.TrendingUp,
          title = "Include Finance Pulse in Daily Briefing",
          subtitle = "Add bills due, Home Bank approvals & Foresight warnings to digest",
          checked = devicePrefs.includeFinancePulseInBriefing,
          testTag = "notif_briefing_finance_pulse_switch",
          onCheckedChange = { onUpdatePrefs(devicePrefs.copy(includeFinancePulseInBriefing = it)) }
        )
        SpaceToggleRow(
          icon = Icons.Default.WbSunny,
          title = "Morning Household Briefing",
          subtitle = "Daily summary at ${devicePrefs.morningBriefingTime}",
          checked = devicePrefs.morningBriefingEnabled,
          testTag = "notif_morning_briefing_switch",
          onCheckedChange = { onUpdatePrefs(devicePrefs.copy(morningBriefingEnabled = it)) }
        )
        if (devicePrefs.morningBriefingEnabled) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("06:30", "07:30", "08:30").forEach { t ->
              FilterChip(
                selected = devicePrefs.morningBriefingTime == t,
                onClick = { onUpdatePrefs(devicePrefs.copy(morningBriefingTime = t)) },
                label = { Text(t) },
                modifier = Modifier.heightIn(min = 48.dp)
              )
            }
          }
        }
        SpaceToggleRow(
          icon = Icons.Default.Bedtime,
          title = "Evening Tomorrow-Prep Recap",
          subtitle = "Preview next day's events & dinner at ${devicePrefs.eveningBriefingTime}",
          checked = devicePrefs.eveningBriefingEnabled,
          testTag = "notif_evening_briefing_switch",
          onCheckedChange = { onUpdatePrefs(devicePrefs.copy(eveningBriefingEnabled = it)) }
        )
        if (devicePrefs.eveningBriefingEnabled) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("19:00", "19:30", "20:30").forEach { t ->
              FilterChip(
                selected = devicePrefs.eveningBriefingTime == t,
                onClick = { onUpdatePrefs(devicePrefs.copy(eveningBriefingTime = t)) },
                label = { Text(t) },
                modifier = Modifier.heightIn(min = 48.dp)
              )
            }
          }
        }
        SpaceToggleRow(
          icon = Icons.Default.Email,
          title = "Weekly Family Email Reminder",
          subtitle = "Remind me on ${devicePrefs.weeklyEmailReminderDay} at ${devicePrefs.weeklyEmailReminderTime}",
          checked = devicePrefs.weeklyEmailReminderEnabled,
          testTag = "notif_weekly_email_reminder_switch",
          onCheckedChange = { onUpdatePrefs(devicePrefs.copy(weeklyEmailReminderEnabled = it)) }
        )
        if (devicePrefs.weeklyEmailReminderEnabled) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Sunday", "Friday", "Saturday").forEach { d ->
              FilterChip(
                selected = devicePrefs.weeklyEmailReminderDay.equals(d, ignoreCase = true),
                onClick = { onUpdatePrefs(devicePrefs.copy(weeklyEmailReminderDay = d)) },
                label = { Text(d) },
                modifier = Modifier.heightIn(min = 48.dp)
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SpaceToggleRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit
) {
  val cs = MaterialTheme.colorScheme
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 48.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag)
    )
  }
}

@Composable
fun AndroidChannelsCard(
  channels: List<NotificationChannelStatusInfo>,
  onOpenChannelSettings: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Text(
        text = "Android System Channels (${channels.size})",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
      )
      Text(
        text = "Customize sound, vibration, heads-up popups, and lock-screen visibility per channel in Android Settings.",
        style = MaterialTheme.typography.bodySmall,
        color = cs.onSurfaceVariant
      )

      channels.forEachIndexed { idx, channel ->
        if (idx > 0) {
          HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onOpenChannelSettings(channel.channelId) }
            .padding(vertical = 6.dp)
            .testTag("notif_channel_row_${channel.channelId}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Icon(
            imageVector = iconForSpaceKey(channel.spaceKey),
            contentDescription = channel.spaceKey.displayName,
            tint = if (channel.isEnabledInOs) accentColorForSpaceKey(channel.spaceKey) else cs.error,
            modifier = Modifier.size(20.dp)
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = channel.title,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              color = cs.onSurface
            )
            Text(
              text = channel.description,
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = if (channel.isEnabledInOs) cs.primaryContainer else cs.errorContainer
          ) {
            Text(
              text = channel.importanceLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = if (channel.isEnabledInOs) cs.onPrimaryContainer else cs.onErrorContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
          Icon(
            imageVector = Icons.Default.Settings,
            contentDescription = "Configure ${channel.title}",
            tint = cs.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinanceForesightThresholdsCard(
  devicePrefs: DeviceNotificationPreferences,
  currencySymbol: String,
  onUpdatePrefs: (DeviceNotificationPreferences) -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  Card(
    modifier = modifier.fillMaxWidth().testTag("notif_finance_thresholds_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(Icons.Default.Tune, contentDescription = null, tint = cs.primary)
        Column {
          Text(
            text = "Finance & Foresight Alert Thresholds",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "Customize when proactive cash crunch, bill spike, card utilization & runway warnings trigger.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
          )
        }
      }

      // 1. Low Cash Floor
      Text("Low Cash Floor Warning", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(25_000L to "250", 50_000L to "500", 100_000L to "1,000", 250_000L to "2,500").forEach { (cents, lbl) ->
          FilterChip(
            selected = devicePrefs.lowCashFloorThresholdCents == cents,
            onClick = { onUpdatePrefs(devicePrefs.copy(lowCashFloorThresholdCents = cents)) },
            label = { Text("$currencySymbol$lbl") },
            modifier = Modifier.heightIn(min = 48.dp).testTag("notif_cash_floor_$cents")
          )
        }
      }

      // 2. Credit Card Utilization Alert
      Text("Credit Utilization Alert Threshold", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(20, 30, 40, 50).forEach { pct ->
          FilterChip(
            selected = devicePrefs.creditUtilizationAlertPercent == pct,
            onClick = { onUpdatePrefs(devicePrefs.copy(creditUtilizationAlertPercent = pct)) },
            label = { Text("$pct%") },
            modifier = Modifier.heightIn(min = 48.dp).testTag("notif_card_util_$pct")
          )
        }
      }

      // 3. Emergency Runway Floor
      Text("Emergency Runway Floor", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(1.5f, 3.0f, 4.5f, 6.0f).forEach { months ->
          FilterChip(
            selected = kotlin.math.abs(devicePrefs.emergencyRunwayAlertMonths - months) < 0.05f,
            onClick = { onUpdatePrefs(devicePrefs.copy(emergencyRunwayAlertMonths = months)) },
            label = { Text("${String.format(Locale.US, "%.1f", months)} mo") },
            modifier = Modifier.heightIn(min = 48.dp).testTag("notif_runway_floor_${(months * 10).toInt()}")
          )
        }
      }

      // 4. Bill Spike Multiplier
      Text("Weekly Bill Spike Sensitivity", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(1.3f, 1.5f, 1.8f, 2.0f).forEach { mult ->
          FilterChip(
            selected = kotlin.math.abs(devicePrefs.billSpikeMultiplier - mult) < 0.05f,
            onClick = { onUpdatePrefs(devicePrefs.copy(billSpikeMultiplier = mult)) },
            label = { Text("${String.format(Locale.US, "%.1f", mult)}×") },
            modifier = Modifier.heightIn(min = 48.dp).testTag("notif_bill_spike_${(mult * 10).toInt()}")
          )
        }
      }

      // 5. Bill Due Lead Window
      Text("Upcoming Bill Lead Notice", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(1, 3, 5, 7).forEach { days ->
          FilterChip(
            selected = devicePrefs.billDueLeadDays == days,
            onClick = { onUpdatePrefs(devicePrefs.copy(billDueLeadDays = days)) },
            label = { Text("${days}d ahead") },
            modifier = Modifier.heightIn(min = 48.dp).testTag("notif_bill_lead_$days")
          )
        }
      }
    }
  }
}

