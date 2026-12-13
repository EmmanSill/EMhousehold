package com.example.familyos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.model.CalendarConflictWarning
import com.example.familyos.model.CalendarSyncModulePreferences
import com.example.familyos.model.DeviceCalendarAccount
import com.example.familyos.model.ImportedDeviceCalendarEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TwoWayCalendarSyncSection(
  hasCalendarPermission: Boolean,
  syncPrefs: CalendarSyncModulePreferences,
  deviceCalendars: List<DeviceCalendarAccount>,
  importedEvents: List<ImportedDeviceCalendarEvent>,
  conflicts: List<CalendarConflictWarning>,
  isSyncing: Boolean,
  onRequestCalendarPermission: () -> Unit,
  onRefreshCalendars: () -> Unit,
  onUpdateSyncPrefs: (CalendarSyncModulePreferences) -> Unit,
  onRunTwoWaySync: () -> Unit,
  onImportDeviceEvent: (ImportedDeviceCalendarEvent) -> Unit,
  onExportIcsWindow: (Int) -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // 1. Target Calendar Picker & Primary Sync Actions
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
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
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(Icons.Default.CloudSync, contentDescription = null, tint = cs.primary)
            Column {
              Text(
                text = "Two-Way Android & Google Calendar Sync",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              val lastSyncText = if (syncPrefs.lastSyncedAtMillis > 0L) {
                "Last synced ${SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(syncPrefs.lastSyncedAtMillis))}"
              } else {
                "Pick a device calendar or export portable .ics schedules"
              }
              Text(
                text = lastSyncText,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
              )
            }
          }
          if (hasCalendarPermission) {
            OutlinedButton(
              onClick = onRefreshCalendars,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("cal_sync_refresh_accounts_btn")
            ) {
              Icon(Icons.Default.Refresh, contentDescription = "Refresh device calendars", modifier = Modifier.size(16.dp))
            }
          }
        }

        if (!hasCalendarPermission) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = cs.secondaryContainer.copy(alpha = 0.55f)
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = "Connect Device Calendar (Optional)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = cs.onSecondaryContainer
              )
              Text(
                text = "Grant Calendar access to pick your shared Family Google Calendar, update events without duplicates, and spot conflicts. Or export .ics files below with zero permissions.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSecondaryContainer.copy(alpha = 0.9f)
              )
              Button(
                onClick = onRequestCalendarPermission,
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("cal_sync_grant_permission_btn")
              ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Enable Two-Way Calendar Access")
              }
            }
          }
        } else {
          Text(
            text = "Target Device Calendar (${deviceCalendars.size} found)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
          )
          if (deviceCalendars.isEmpty()) {
            Text(
              text = "No writable Google or Android calendars detected on this device. Tap Refresh or use .ics export below.",
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurfaceVariant
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              deviceCalendars.take(6).forEach { cal ->
                val isSelected = syncPrefs.selectedCalendarId == cal.calendarId ||
                  (syncPrefs.selectedCalendarId <= 0L && deviceCalendars.firstOrNull()?.calendarId == cal.calendarId)
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                      if (isSelected) cs.primaryContainer.copy(alpha = 0.45f)
                      else cs.surfaceContainerHighest.copy(alpha = 0.45f)
                    )
                    .clickable {
                      onUpdateSyncPrefs(
                        syncPrefs.copy(
                          selectedCalendarId = cal.calendarId,
                          selectedCalendarName = cal.displayName
                        )
                      )
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("cal_picker_item_${cal.calendarId}"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  RadioButton(
                    selected = isSelected,
                    onClick = {
                      onUpdateSyncPrefs(
                        syncPrefs.copy(
                          selectedCalendarId = cal.calendarId,
                          selectedCalendarName = cal.displayName
                        )
                      )
                    }
                  )
                  Box(
                    modifier = Modifier
                      .size(12.dp)
                      .clip(CircleShape)
                      .background(Color(cal.colorInt))
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = cal.displayName,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    if (cal.accountName.isNotBlank()) {
                      Text(
                        text = cal.accountName,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }
                  if (cal.isPrimary) {
                    Surface(
                      shape = RoundedCornerShape(50),
                      color = cs.primaryContainer
                    ) {
                      Text(
                        text = "Primary",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                      )
                    }
                  }
                }
              }
            }
          }
        }

        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))

        // Modules to sync chips
        Text(
          text = "FamilyOS Layers to Sync & Export",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          FilterChip(
            selected = syncPrefs.syncFamilyEvents,
            onClick = { onUpdateSyncPrefs(syncPrefs.copy(syncFamilyEvents = !syncPrefs.syncFamilyEvents)) },
            label = { Text("Family Events") },
            modifier = Modifier.heightIn(min = 48.dp).testTag("cal_sync_toggle_events")
          )
          FilterChip(
            selected = syncPrefs.syncPlannedMeals,
            onClick = { onUpdateSyncPrefs(syncPrefs.copy(syncPlannedMeals = !syncPrefs.syncPlannedMeals)) },
            label = { Text("Meals") },
            modifier = Modifier.heightIn(min = 48.dp).testTag("cal_sync_toggle_meals")
          )
          FilterChip(
            selected = syncPrefs.syncRelationships,
            onClick = { onUpdateSyncPrefs(syncPrefs.copy(syncRelationships = !syncPrefs.syncRelationships)) },
            label = { Text("Birthdays & Care") },
            modifier = Modifier.heightIn(min = 48.dp).testTag("cal_sync_toggle_relationships")
          )
          FilterChip(
            selected = syncPrefs.syncHomeMaintenance,
            onClick = { onUpdateSyncPrefs(syncPrefs.copy(syncHomeMaintenance = !syncPrefs.syncHomeMaintenance)) },
            label = { Text("Maintenance") },
            modifier = Modifier.heightIn(min = 48.dp).testTag("cal_sync_toggle_maintenance")
          )
          FilterChip(
            selected = syncPrefs.syncChores,
            onClick = { onUpdateSyncPrefs(syncPrefs.copy(syncChores = !syncPrefs.syncChores)) },
            label = { Text("Chores") },
            modifier = Modifier.heightIn(min = 48.dp).testTag("cal_sync_toggle_chores")
          )
          FilterChip(
            selected = syncPrefs.syncGroceryTrip,
            onClick = { onUpdateSyncPrefs(syncPrefs.copy(syncGroceryTrip = !syncPrefs.syncGroceryTrip)) },
            label = { Text("Grocery Run") },
            modifier = Modifier.heightIn(min = 48.dp).testTag("cal_sync_toggle_grocery")
          )
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Two-Way Read & Conflict Detection",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold
            )
            Text(
              text = "Read external device events (next ${syncPrefs.importWindowDays}d) to flag overlaps",
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurfaceVariant
            )
          }
          Switch(
            checked = syncPrefs.twoWayImportEnabled,
            onCheckedChange = { onUpdateSyncPrefs(syncPrefs.copy(twoWayImportEnabled = it)) },
            modifier = Modifier.testTag("cal_sync_two_way_switch")
          )
        }

        // Primary Sync + .ics Export buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = {
              if (hasCalendarPermission) onRunTwoWaySync() else onRequestCalendarPermission()
            },
            enabled = !isSyncing,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("cal_sync_run_now_btn")
          ) {
            if (isSyncing) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = cs.onPrimary)
            } else {
              Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text(if (hasCalendarPermission) "Two-Way Sync" else "Connect & Sync")
          }
          FilledTonalButton(
            onClick = { onExportIcsWindow(14) },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("cal_export_ics_14d_btn")
          ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Export .ics (14d)")
          }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = { onExportIcsWindow(7) },
            modifier = Modifier.heightIn(min = 48.dp).testTag("cal_export_ics_7d_btn")
          ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("7-Day .ics")
          }
          OutlinedButton(
            onClick = { onExportIcsWindow(30) },
            modifier = Modifier.heightIn(min = 48.dp).testTag("cal_export_ics_30d_btn")
          ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("30-Day .ics")
          }
        }
      }
    }

    // 2. Schedule Conflict Warnings (if any detected)
    if (conflicts.isNotEmpty()) {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("cal_conflicts_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cs.errorContainer.copy(alpha = 0.72f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = cs.error)
            Text(
              text = "${conflicts.size} Schedule Overlap${if (conflicts.size > 1) "s" else ""} Detected",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = cs.onErrorContainer
            )
          }
          conflicts.take(5).forEach { conflict ->
            Text(
              text = "• ${conflict.dateString}: \"${conflict.deviceEventTitle}\" vs \"${conflict.familyItemTitle}\" (${conflict.timeWindowLabel})",
              style = MaterialTheme.typography.bodySmall,
              color = cs.onErrorContainer
            )
          }
        }
      }
    }

    // 3. Imported External Device Calendar Events
    if (importedEvents.isNotEmpty()) {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("cal_imported_events_card"),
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
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = cs.primary)
            Text(
              text = "External Device Calendar Events (${importedEvents.size})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
          }
          importedEvents.take(8).forEachIndexed { index, ext ->
            if (index > 0) HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(Color(ext.colorInt))
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = ext.title,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                val timePart = if (ext.allDay) "All-day" else "${ext.startTime}–${ext.endTime}"
                Text(
                  text = "${ext.dateString} • $timePart • ${ext.calendarDisplayName}",
                  style = MaterialTheme.typography.bodySmall,
                  color = cs.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              OutlinedButton(
                onClick = { onImportDeviceEvent(ext) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("cal_import_device_event_${ext.deviceEventId}")
              ) {
                Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import")
              }
            }
          }
        }
      }
    }
  }
}
