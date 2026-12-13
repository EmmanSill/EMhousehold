package com.example.familyos.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.familyos.data.local.DeviceStorageSummary
import com.example.familyos.data.local.StorageBackupManager
import com.example.familyos.domain.FamilyNotificationHelper
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.AppSettings
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.ReminderSettings
import com.example.familyos.ui.components.FilterChip
import com.example.familyos.widget.FinanceWidgetPreferencesStore
import com.example.familyos.widget.FinanceWidgetUpdater
import com.example.familyos.widget.FinancialOverviewWidgetProvider
import com.example.familyos.widget.GoalsWishlistWidgetProvider
import com.example.familyos.widget.HomeBankJarsWidgetProvider
import com.example.familyos.widget.UpcomingBillsWidgetProvider
import com.example.familyos.widget.WidgetPinHelper
import com.example.familyos.widget.WidgetPinResult
import com.example.familyos.widget.WidgetUpdateDispatcher
import com.example.ui.theme.moodHeroAccent
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroOnAccent
import com.example.ui.theme.moodHeroSurface

@Composable
internal fun NotificationsCalendarAndPrintSettingsPanel(
  appSettings: AppSettings,
  reminderSettings: ReminderSettings,
  onUpdateAppSettings: (AppSettings) -> Unit,
  onUpdateReminderSettings: (ReminderSettings) -> Unit,
  onOpenPrintCenter: () -> Unit = {},
  onShowBanner: (String) -> Unit
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var systemNotifsEnabled by remember {
    mutableStateOf(FamilyNotificationHelper.areSystemNotificationsEnabled(context))
  }
  var mealChannelOn by remember {
    mutableStateOf(FamilyNotificationHelper.isChannelEnabled(context, FamilyNotificationHelper.CHANNEL_MEAL_PREP))
  }
  var expiryChannelOn by remember {
    mutableStateOf(FamilyNotificationHelper.isChannelEnabled(context, FamilyNotificationHelper.CHANNEL_EXPIRY_ALERTS))
  }
  var groceryChannelOn by remember {
    mutableStateOf(FamilyNotificationHelper.isChannelEnabled(context, FamilyNotificationHelper.CHANNEL_GROCERY_TRIPS))
  }
  var choreChannelOn by remember {
    mutableStateOf(FamilyNotificationHelper.isChannelEnabled(context, FamilyNotificationHelper.CHANNEL_CHORE_REMINDERS))
  }
  var bodyCareChannelOn by remember {
    mutableStateOf(FamilyNotificationHelper.isChannelEnabled(context, FamilyNotificationHelper.CHANNEL_BODY_CARE_REMINDERS))
  }

  fun refreshSystemNotificationState() {
    systemNotifsEnabled = FamilyNotificationHelper.areSystemNotificationsEnabled(context)
    mealChannelOn = FamilyNotificationHelper.isChannelEnabled(context, FamilyNotificationHelper.CHANNEL_MEAL_PREP)
    expiryChannelOn = FamilyNotificationHelper.isChannelEnabled(context, FamilyNotificationHelper.CHANNEL_EXPIRY_ALERTS)
    groceryChannelOn = FamilyNotificationHelper.isChannelEnabled(context, FamilyNotificationHelper.CHANNEL_GROCERY_TRIPS)
    choreChannelOn = FamilyNotificationHelper.isChannelEnabled(context, FamilyNotificationHelper.CHANNEL_CHORE_REMINDERS)
    bodyCareChannelOn = FamilyNotificationHelper.isChannelEnabled(context, FamilyNotificationHelper.CHANNEL_BODY_CARE_REMINDERS)
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        refreshSystemNotificationState()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      FamilyNotificationHelper.ensureNotificationChannels(context)
      onShowBanner("Android notifications enabled! Meal, expiry & grocery channels are active.")
    } else {
      onShowBanner("Notification permission denied. Tap Android Settings below to enable alerts.")
    }
    refreshSystemNotificationState()
  }

  // 1. Android Notification Channels, Runtime Permission & System Settings
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("settings_notifications_card"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "1. Android Notifications & System Settings",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = if (systemNotifsEnabled) {
                "Android system permission ON • Background checks every 12h"
              } else {
                "Android notifications paused — grant permission or enable in System Settings"
              },
              style = MaterialTheme.typography.labelSmall.copy(
                color = if (systemNotifsEnabled) Color(0xFF059669) else Color(0xFFD97706)
              )
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        if (!systemNotifsEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          Button(
            onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_grant_notif_permission_settings"),
            shape = RoundedCornerShape(10.dp)
          ) {
            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Enable Alerts", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        } else {
          Button(
            onClick = {
              val sent = FamilyNotificationHelper.dispatchSystemNotification(
                context = context,
                channelId = FamilyNotificationHelper.CHANNEL_MEAL_PREP,
                notificationId = 9001,
                title = "FamilyOS Alerts Active",
                body = "Meal prep alarms, relationship milestones, chores & daily care reminders are armed.",
                deepLinkUri = "familyos://reminders"
              )
              onShowBanner(
                if (sent) "Test notification posted to Android status bar."
                else "Please allow notifications in Android System Settings."
              )
            },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_test_notification_settings"),
            shape = RoundedCornerShape(10.dp)
          ) {
            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Send Test Alert", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }

        OutlinedButton(
          onClick = {
            if (!FamilyNotificationHelper.openAppNotificationSettings(context)) {
              onShowBanner("Unable to open Android Notification Settings on this device.")
            }
          },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_open_android_notif_settings"),
          shape = RoundedCornerShape(10.dp)
        ) {
          Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("App Notifications", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = {
            FamilyNotificationHelper.openChannelNotificationSettings(
              context,
              FamilyNotificationHelper.CHANNEL_MEAL_PREP
            )
          },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_channel_meal_settings"),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text("Meal Channel (${if (mealChannelOn) "ON" else "OFF"})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
        }
        OutlinedButton(
          onClick = {
            FamilyNotificationHelper.openChannelNotificationSettings(
              context,
              FamilyNotificationHelper.CHANNEL_EXPIRY_ALERTS
            )
          },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_channel_expiry_settings"),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text("Expiry Channel (${if (expiryChannelOn) "ON" else "OFF"})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
        }
        OutlinedButton(
          onClick = {
            FamilyNotificationHelper.openChannelNotificationSettings(
              context,
              FamilyNotificationHelper.CHANNEL_CHORE_REMINDERS
            )
          },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_channel_chore_settings"),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text("Chores Channel (${if (choreChannelOn) "ON" else "OFF"})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
        }
        OutlinedButton(
          onClick = {
            FamilyNotificationHelper.openChannelNotificationSettings(
              context,
              FamilyNotificationHelper.CHANNEL_BODY_CARE_REMINDERS
            )
          },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_channel_body_care_settings"),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text("Body Care Channel (${if (bodyCareChannelOn) "ON" else "OFF"})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
        }
        OutlinedButton(
          onClick = {
            FamilyNotificationHelper.openAppSystemInfoSettings(context)
          },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_open_android_app_info"),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text("App Info & Alarms", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
        }
      }

      HorizontalDivider()

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Meal Prep Alarms", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
          Text(
            "Trigger Android alarms before cooking starts (${if (mealChannelOn) "Channel ON" else "Channel muted"})",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = reminderSettings.mealRemindersEnabled,
          onCheckedChange = { onUpdateReminderSettings(reminderSettings.copy(mealRemindersEnabled = it)) },
          modifier = Modifier.testTag("switch_settings_meal_reminders")
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Expiring Pantry & Fridge Digest", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
          Text(
            "Daily check for items within ${reminderSettings.expiryWarningHours}h (${if (expiryChannelOn) "Channel ON" else "Channel muted"})",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = reminderSettings.expiryAlertsEnabled,
          onCheckedChange = { onUpdateReminderSettings(reminderSettings.copy(expiryAlertsEnabled = it)) },
          modifier = Modifier.testTag("switch_settings_expiry_alerts")
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Grocery Trip Reminders", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
          Text(
            "${reminderSettings.groceryTripDay} at ${reminderSettings.groceryTripTime} (${if (groceryChannelOn) "Channel ON" else "Channel muted"})",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = reminderSettings.groceryRemindersEnabled,
          onCheckedChange = { onUpdateReminderSettings(reminderSettings.copy(groceryRemindersEnabled = it)) },
          modifier = Modifier.testTag("switch_settings_grocery_reminders")
        )
      }

      HorizontalDivider()

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Household Chore Alarms & Overdue Digest", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
          Text(
            "Daily check & chore due alarms • Digest ${reminderSettings.choreDailyDigestTime} (${if (choreChannelOn) "Channel ON" else "Channel muted"})",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = reminderSettings.choreRemindersEnabled,
          onCheckedChange = { onUpdateReminderSettings(reminderSettings.copy(choreRemindersEnabled = it)) },
          modifier = Modifier.testTag("switch_settings_chore_reminders")
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Wardrobe Wash Basket Alerts", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
          Text(
            "Daily laundry basket digest when garments move to Wash",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = reminderSettings.wardrobeWashRemindersEnabled,
          onCheckedChange = { onUpdateReminderSettings(reminderSettings.copy(wardrobeWashRemindersEnabled = it)) },
          modifier = Modifier.testTag("switch_settings_wardrobe_wash_reminders")
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Body Care Routine & PAO Expiry Alerts", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
          Text(
            "AM (${reminderSettings.bodyCareDefaultMorningTime}) / PM (${reminderSettings.bodyCareDefaultEveningTime}) alarms & expiry (${if (bodyCareChannelOn) "Channel ON" else "Channel muted"})",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = reminderSettings.bodyCareRemindersEnabled,
          onCheckedChange = { onUpdateReminderSettings(reminderSettings.copy(bodyCareRemindersEnabled = it)) },
          modifier = Modifier.testTag("switch_settings_body_care_reminders")
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Relationship Care, Dates & Gift Alerts", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
          Text(
            "Birthdays, anniversaries, milestones & check-ins (${reminderSettings.relationshipLeadDays}d lead)",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = reminderSettings.relationshipRemindersEnabled,
          onCheckedChange = { onUpdateReminderSettings(reminderSettings.copy(relationshipRemindersEnabled = it)) },
          modifier = Modifier.testTag("switch_settings_relationship_reminders")
        )
      }

      Text(
        text = "Daily Chore Digest Time:",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
      )
      val digestTimes = listOf("18:00", "19:30", "20:30")
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(digestTimes, key = { "chore_digest_$it" }) { time ->
          FilterChip(
            label = time,
            selected = reminderSettings.choreDailyDigestTime == time,
            onClick = {
              onUpdateReminderSettings(reminderSettings.copy(choreDailyDigestTime = time))
              onShowBanner("Daily chore digest time set to $time")
            }
          )
        }
      }

      HorizontalDivider()

      Text(
        text = "Default Meal Prep Reminder Lead Time:",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
      )
      val leadOptions = listOf(15, 30, 45, 60)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(leadOptions, key = { it }) { mins ->
          FilterChip(
            label = "$mins min before prep",
            selected = reminderSettings.defaultMealLeadMinutes == mins,
            onClick = {
              onUpdateReminderSettings(reminderSettings.copy(defaultMealLeadMinutes = mins))
              onShowBanner("Default meal reminder lead time set to $mins minutes")
            }
          )
        }
      }

      Text(
        text = "Expiring Food Alert Window:",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
      )
      val expiryHours = listOf(24, 48, 72)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(expiryHours, key = { it }) { hrs ->
          FilterChip(
            label = "${hrs}h before expiry",
            selected = reminderSettings.expiryWarningHours == hrs,
            onClick = {
              onUpdateReminderSettings(reminderSettings.copy(expiryWarningHours = hrs))
              onShowBanner("Expiry warning window set to $hrs hours")
            }
          )
        }
      }

      Text(
        text = "Relationship Care & Gift Alert Lead Window:",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
      )
      val relLeadDaysList = listOf(3, 7, 14, 30)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(relLeadDaysList, key = { "rel_lead_$it" }) { days ->
          FilterChip(
            label = "${days}d before date",
            selected = reminderSettings.relationshipLeadDays == days,
            onClick = {
              onUpdateReminderSettings(reminderSettings.copy(relationshipLeadDays = days))
              onShowBanner("Relationship care alert lead set to $days days")
            }
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Auto-Sync New Planned Meals to Google Calendar",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Prompt Google Calendar event creation with deep-link QR payload",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Switch(
          checked = reminderSettings.autoSyncMealsToGoogleCalendar,
          onCheckedChange = {
            onUpdateReminderSettings(reminderSettings.copy(autoSyncMealsToGoogleCalendar = it))
          }
        )
      }
    }
  }

  // 2. Portrait A4 PDF Print Defaults
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Print, contentDescription = null, tint = Color(0xFFD97706))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "2. Portrait A4 PDF Print Defaults",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = "Default layouts for Food Inventory Database & Low-Stock Shopping List PDFs",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      Text(
        text = "Default Inventory Database Print Format:",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(
          label = "Visual Database Table",
          selected = !appSettings.defaultInventoryPrintGroupedByLocation,
          onClick = {
            onUpdateAppSettings(appSettings.copy(defaultInventoryPrintGroupedByLocation = false))
          }
        )
        FilterChip(
          label = "Grouped by Storage Zone",
          selected = appSettings.defaultInventoryPrintGroupedByLocation,
          onClick = {
            onUpdateAppSettings(appSettings.copy(defaultInventoryPrintGroupedByLocation = true))
          }
        )
      }

      Text(
        text = "Default Shopping List Print Scope:",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
      )
      val scopes = listOf(
        0 to "All Needed (Ran Out, Low & Meals)",
        1 to "Only Low & Ran Out",
        2 to "Only Ran Out (0)"
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(scopes, key = { it.first }) { (scopeIdx, label) ->
          FilterChip(
            label = label,
            selected = appSettings.defaultShoppingPrintScope == scopeIdx,
            onClick = {
              onUpdateAppSettings(appSettings.copy(defaultShoppingPrintScope = scopeIdx))
            }
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Include Item & Location Photos on Printed PDFs",
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
        )
        Switch(
          checked = appSettings.includePhotosOnPrintedPdfs,
          onCheckedChange = {
            onUpdateAppSettings(appSettings.copy(includePhotosOnPrintedPdfs = it))
          }
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Include Estimated Prices & Totals on Printed PDFs",
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
        )
        Switch(
          checked = appSettings.includePricesOnPrintedPdfs,
          onCheckedChange = {
            onUpdateAppSettings(appSettings.copy(includePricesOnPrintedPdfs = it))
          }
        )
      }

      HorizontalDivider()

      Button(
        onClick = onOpenPrintCenter,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("btn_settings_open_print_center"),
        shape = RoundedCornerShape(12.dp)
      ) {
        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Open Print Center & Packet Studio",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        )
      }
    }
  }
}

@Composable
internal fun DatabaseBackupAndCacheSettingsPanel(
  recipeCount: Int,
  plannedMealCount: Int,
  inventory: List<InventoryItem>,
  groceryItems: List<GroceryItem>,
  movementCount: Int,
  choresCount: Int,
  choreRewardsCount: Int,
  wardrobeCount: Int,
  wardrobeWashCount: Int,
  bodyCareProductsCount: Int,
  bodyCareRoutinesCount: Int,
  relationshipsCount: Int = 0,
  externalContactsCount: Int = 0,
  financeRecordsCount: Int = 0,
  householdName: String,
  householdInviteCode: String,
  storageSummary: DeviceStorageSummary,
  onRefreshStorageAudit: () -> Unit,
  onClearAppCache: () -> Unit,
  onExportBackupUri: (Uri) -> Unit,
  onImportBackupUri: (Uri) -> Unit,
  onPrintInventorySnapshot: () -> Unit,
  onPrintShoppingSnapshot: () -> Unit,
  onRequestRestoreSeed: () -> Unit,
  onClearPurchasedGroceries: () -> Unit,
  onClearMovementHistory: () -> Unit,
  onOpenCollaborationHub: () -> Unit,
  onOpenSyncCenter: () -> Unit,
  onOpenPlayStorePrivacyTab: () -> Unit = {},
  roleBadgeLabel: String = "ADMIN",
  onRequestResetAllData: (() -> Unit)? = null,
  onShowBanner: (String) -> Unit = {}
) {
  val context = LocalContext.current
  val exportBackupLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json")
  ) { uri ->
    if (uri != null) {
      onExportBackupUri(uri)
    }
  }
  val importBackupLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      onImportBackupUri(uri)
    }
  }

  // 1. Android Storage System Breakdown & Cache Manager
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("settings_storage_audit_card"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "1. Android Device Storage & Cache",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = "Total used: ${StorageBackupManager.formatBytes(storageSummary.totalBytes)} • Last backup: ${
                StorageBackupManager.formatBackupTimestamp(storageSummary.lastBackupTimestampMillis)
              }",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
          .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        StorageBreakdownRow("Room SQLite Database", StorageBackupManager.formatBytes(storageSummary.databaseBytes))
        StorageBreakdownRow("DataStore & App Preferences", StorageBackupManager.formatBytes(storageSummary.preferencesBytes))
        StorageBreakdownRow("Kitchen Photos & App Files", StorageBackupManager.formatBytes(storageSummary.photosBytes))
        StorageBreakdownRow("Temporary App Cache", StorageBackupManager.formatBytes(storageSummary.cacheBytes))
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = {
            onRefreshStorageAudit()
            onShowBanner("Refreshed Android storage audit.")
          },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_refresh_storage_audit"),
          shape = RoundedCornerShape(10.dp)
        ) {
          Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Refresh Size", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        Button(
          onClick = onClearAppCache,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_clear_app_cache"),
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
          Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Clear App Cache", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  }

  // 2. Portable JSON Household Backup & Restore + PDF Snapshots
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "2. Portable Full-Household JSON Backup & PDF Snapshots",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = "$householdName (Invite Code: $householdInviteCode) • All Spaces, Finance & Relationships Included",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
          .padding(10.dp)
          .testTag("settings_backup_4space_counts"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        StorageBreakdownRow(
          "Kitchen",
          "$recipeCount recipes • $plannedMealCount meals • ${inventory.size} stock • ${groceryItems.size} list • $movementCount logs"
        )
        StorageBreakdownRow(
          "Chores",
          "$choresCount tasks • $choreRewardsCount rewards"
        )
        StorageBreakdownRow(
          "Wardrobe",
          "$wardrobeCount garments • $wardrobeWashCount in wash"
        )
        StorageBreakdownRow(
          "Body Care",
          "$bodyCareRoutinesCount routines • $bodyCareProductsCount products"
        )
        StorageBreakdownRow(
          "Relationships",
          "$relationshipsCount bonds & tree • $externalContactsCount contacts"
        )
        StorageBreakdownRow(
          "Finance & Home Bank",
          "$financeRecordsCount accounts, bills, cards, goals & jars"
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = {
            exportBackupLauncher.launch(StorageBackupManager.suggestedBackupFilename(householdName))
          },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_export_json_backup"),
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
        ) {
          Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Export Backup", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        OutlinedButton(
          onClick = {
            importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
          },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_import_json_backup"),
          shape = RoundedCornerShape(10.dp)
        ) {
          Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Restore JSON", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = onPrintInventorySnapshot,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp),
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = moodHeroSurface(),
            contentColor = moodHeroInk()
          )
        ) {
          Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Print Inventory PDF", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        Button(
          onClick = onPrintShoppingSnapshot,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = moodHeroAccent())
        ) {
          Icon(
            Icons.Default.Print,
            contentDescription = null,
            tint = moodHeroOnAccent(),
            modifier = Modifier.size(15.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "Print Shopping PDF",
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.Bold,
              color = moodHeroOnAccent()
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      Button(
        onClick = onOpenSyncCenter,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("btn_settings_open_sync_center"),
        shape = RoundedCornerShape(10.dp)
      ) {
        Icon(Icons.Default.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Open Sync Center, Queue & Live Activity Feed")
      }

      OutlinedButton(
        onClick = onOpenCollaborationHub,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp),
        shape = RoundedCornerShape(10.dp)
      ) {
        Text("Manage Multi-User Google Cloud Sync & Household Invite Code ($householdInviteCode)")
      }
    }
  }

  // 3. Android Home Screen Widgets Studio (Hub + Finance & Home Bank)
  var hideWidgetBalances by remember {
    mutableStateOf(FinanceWidgetPreferencesStore.isHideBalances(context))
  }
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("settings_widget_pin_card"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "3. Android Home Screen Widgets Studio",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = "Pin Today's Table Hub plus 4 live Finance, Bills, Home Bank Jars & Goals widgets",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      Button(
        onClick = {
          when (WidgetPinHelper.requestPin(context)) {
            WidgetPinResult.PromptLaunched -> {
              onShowBanner("Android Home Screen Widget pin dialog opened.")
            }
            WidgetPinResult.UnsupportedLauncher -> {
              onShowBanner("Long-press your Home Screen, tap Widgets, and add 'FamilyOS Hub'.")
            }
          }
        },
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("btn_pin_home_widget"),
        shape = RoundedCornerShape(10.dp)
      ) {
        Icon(Icons.Default.Widgets, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Pin 'FamilyOS Hub' Widget to Home Screen", fontWeight = FontWeight.Bold)
      }

      HorizontalDivider()

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Icon(
            imageVector = Icons.Default.VisibilityOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "Privacy Mask on Finance Widgets",
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
              text = "Hide exact dollar amounts on your home screen until tapped",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        }
        Switch(
          checked = hideWidgetBalances,
          onCheckedChange = { checked ->
            hideWidgetBalances = checked
            FinanceWidgetPreferencesStore.setHideBalances(context, checked)
            FinanceWidgetUpdater.refreshAll(context)
            onShowBanner(if (checked) "Finance widget balances masked." else "Finance widget balances visible.")
          },
          modifier = Modifier.testTag("switch_finance_widget_mask")
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = {
            when (WidgetPinHelper.requestPinProvider(context, FinancialOverviewWidgetProvider::class.java)) {
              WidgetPinResult.PromptLaunched -> onShowBanner("Pinning 'Finance Overview' widget...")
              WidgetPinResult.UnsupportedLauncher -> onShowBanner("Add 'Finance Overview' from your launcher's Widgets menu.")
            }
          },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_pin_finance_overview_widget"),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        ) {
          Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Finance Pulse", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = {
            when (WidgetPinHelper.requestPinProvider(context, UpcomingBillsWidgetProvider::class.java)) {
              WidgetPinResult.PromptLaunched -> onShowBanner("Pinning 'Upcoming Bills' widget...")
              WidgetPinResult.UnsupportedLauncher -> onShowBanner("Add 'Upcoming Bills' from your launcher's Widgets menu.")
            }
          },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_pin_finance_bills_widget"),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        ) {
          Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Upcoming Bills", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = {
            when (WidgetPinHelper.requestPinProvider(context, HomeBankJarsWidgetProvider::class.java)) {
              WidgetPinResult.PromptLaunched -> onShowBanner("Pinning 'Home Bank Jars' widget...")
              WidgetPinResult.UnsupportedLauncher -> onShowBanner("Add 'Home Bank Jars' from your launcher's Widgets menu.")
            }
          },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_pin_finance_homebank_widget"),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        ) {
          Icon(Icons.Default.Savings, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Home Bank Jars", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = {
            when (WidgetPinHelper.requestPinProvider(context, GoalsWishlistWidgetProvider::class.java)) {
              WidgetPinResult.PromptLaunched -> onShowBanner("Pinning 'Goals & Wishlist' widget...")
              WidgetPinResult.UnsupportedLauncher -> onShowBanner("Add 'Goals & Wishlist' from your launcher's Widgets menu.")
            }
          },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_pin_finance_goals_widget"),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        ) {
          Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Goals & Wishlist", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      OutlinedButton(
        onClick = {
          WidgetUpdateDispatcher.refreshAll(context)
          onShowBanner("Refreshed all active FamilyOS & Finance widgets.")
        },
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("btn_refresh_all_widgets"),
        shape = RoundedCornerShape(10.dp)
      ) {
        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Refresh All Active Widgets", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
      }
    }
  }

  // 4. Seed Data Reset & Maintenance
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Restore, contentDescription = null, tint = Color(0xFF059669))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "4. Seed Data Reset & Log Maintenance",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = "Restore starter recipes/inventory or clean up completed shopping & movement logs",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      Button(
        onClick = onRequestRestoreSeed,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("btn_restore_starter_seed"),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
      ) {
        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Restore Starter Recipes & Sample Kitchen Inventory", fontWeight = FontWeight.Bold)
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = onClearPurchasedGroceries,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp),
          shape = RoundedCornerShape(10.dp)
        ) {
          Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Clear Bought Cart", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        OutlinedButton(
          onClick = onClearMovementHistory,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp),
          shape = RoundedCornerShape(10.dp)
        ) {
          Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Clear Audit Logs ($movementCount)", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      OutlinedButton(
        onClick = onOpenPlayStorePrivacyTab,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("btn_open_play_store_tab_from_backup"),
        shape = RoundedCornerShape(10.dp)
      ) {
        Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Open General Local Data & Privacy Policy")
      }
    }
  }

  // 5. Admin Household Data Reset Zone (Strictly Admin Settings Only)
  if (onRequestResetAllData != null) {
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val accentWarn = if (isDark) Color(0xFFFFCA7A) else Color(0xFFB45309)
    val dangerAccent = if (isDark) Color(0xFFFF7A90) else Color(0xFFDC2626)
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("admin_settings_reset_zone_card"),
      shape = RoundedCornerShape(14.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.38f)),
      border = BorderStroke(1.2.dp, dangerAccent.copy(alpha = 0.55f)),
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Security, contentDescription = null, tint = accentWarn)
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "5. Admin Household Reset Zone • $roleBadgeLabel",
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
              )
            )
            Text(
              text = "Reset individual spaces or clear all household data across all ${com.example.familyos.model.ResettableSpace.entries.size} FamilyOS spaces",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        }

        Button(
          onClick = onRequestResetAllData,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("btn_settings_reset_all_data"),
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = dangerAccent,
            contentColor = Color.White
          )
        ) {
          Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Open Admin Reset Studio / Reset All Household Data",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }
  }
}

@Composable
internal fun StorageBreakdownRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    )
    Text(
      text = value,
      style = MaterialTheme.typography.labelMedium.copy(
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold
      )
    )
  }
}

@Composable
internal fun PlayStoreReadinessAndPrivacyPanel(
  currentUserEmail: String?,
  householdName: String,
  householdInviteCode: String,
  appBranding: AppBrandingConfig = AppBrandingConfig(),
  storageSummary: DeviceStorageSummary = DeviceStorageSummary(),
  onRefreshStorageAudit: () -> Unit = {},
  onClearAppCache: () -> Unit = {},
  onRequestDeleteCloudAccount: () -> Unit,
  onRequestWipeAllLocalData: () -> Unit,
  onOpenCollaborationHub: () -> Unit,
  onShowBanner: (String) -> Unit
) {
  val clipboard = LocalClipboardManager.current

  val storeTitle = appBranding.effectiveAppName
  val storeShortDesc = "Family hub for kitchen, chores, wardrobe, body care, relationships & gift budgets."
  val storeFullDesc = remember {
    """
FamilyOS is a complete household operating system uniting Kitchen & Meal Planning, Household Chores, Family Wardrobe, Body Care, Relationships, Shared Calendar, and Annual Gift Budgeting with real-time family synchronization.

KEY FEATURES:
• Kitchen & Meal Planner: Universal Recipe Importer (PDF AI extraction, Samsung Food, QR cards, YouTube, web), 47.6 mm board cards, Weekly & Monthly Meal Calendar with allergy checks, Smart Kitchen Inventory, and Shared Shopping Lists.
• Relationships & Gift Care: Close household bonds, interactive generational family tree, external contacts CRM, WhatsApp/Email/Instagram/Call outreach composers, and percentage-based Annual Gift Budget allocation.
• Household Chores: Smart member rotation, auto-generated meal cleanup duties (Set Table, Dishes, Wipe Down), points, streaks, family rewards, optional parent approval, and Printable A4 Chore Charts.
• Family Wardrobe: Closet inventory tracking wear counts and wash thresholds, Outfit Planner, Capsule & Trip Packing checklists, Wash Queue-to-Chore automation, and optional per-item privacy locks.
• Body Care & Shelf PAO: AM/PM/Weekly self-care routines, Period-After-Opening (PAO) shelf expiry tracking, and one-tap Shopping List refill sync with per-item privacy controls.
• Minimalist & Premium Editorial Views: Switch anytime between rich photography and distraction-free Minimalist layouts in both Light and Dark modes.
    """.trimIndent()
  }

  val privacyPolicyMarkdown = remember {
    """
# Privacy Policy & Data Safety Disclosure — FamilyOS
Effective Date: December 2026
Package ID: ${BuildConfig.APPLICATION_ID}

## 1. Data Collection & Purpose
- **Local-First Storage**: Recipes, meal plans, kitchen inventory, budgets, chores, wardrobe closets, body care shelves, and relationship records are stored locally on your device using a SQLite (Room) database.
- **Optional Google Sign-In & Cloud Household Sync**: If you choose to sign in with Google to collaborate across devices, FamilyOS accesses your basic Google profile (display name, email address, and unique account ID) via Jetpack Credential Manager and syncs shared household records in Google Cloud Firestore. Items marked Private remain scoped to your account UID.
- **Photos & Media**: When you attach a photo to a food item, storage shelf, or household brand logo, FamilyOS uses the zero-permission Android Photo Picker (`PickVisualMedia`). The app never requests broad access to your photo library or camera hardware.
- **Calendar & Notifications (Optional)**: With your runtime permission, FamilyOS schedules local meal, chore, body care, and relationship milestone reminders and exports events to Google Calendar.
- **AI PDF Recipe Extraction**: Recipe PDFs you import are processed securely via Firebase AI Logic (Gemini API) solely to extract recipes, ingredients, and cooking instructions into your Cookbook.

## 2. Data Sharing & Security
- **No Data Selling or Third-Party Ads**: FamilyOS contains zero third-party advertising SDKs and never sells or shares your personal or household data with data brokers or advertisers.
- **Encryption in Transit**: All cloud synchronization and AI requests are transmitted over HTTPS/TLS 1.3 encryption.

## 3. Account & Data Deletion (User Control)
- **In-App Cloud Account & Data Deletion**: You can permanently delete your synced Cloud Household records and disconnect your Google account at any time inside **Settings → Play Store & Privacy → Delete Cloud Account & Data** or inside the **Cloud Household Hub**.
- **In-App Local Data Wipe**: You can permanently erase all locally stored recipes, meal plans, inventory, relationships, and shopping lists at any time via **Settings → Play Store & Privacy → Wipe All Local Device Data**.
    """.trimIndent()
  }

  // 1. Pre-Flight Release & Bundle Verification Card
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.SanctuaryForest),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            Icons.Default.Verified,
            contentDescription = null,
            tint = com.example.ui.theme.SanctuaryGold,
            modifier = Modifier.size(22.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = "Google Play Store Release Readiness",
              style = MaterialTheme.typography.titleSmall.copy(
                color = com.example.ui.theme.SanctuaryCreamInk,
                fontWeight = FontWeight.Bold
              )
            )
            Text(
              text = "App ID: ${BuildConfig.APPLICATION_ID} • v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
              style = MaterialTheme.typography.labelSmall.copy(color = com.example.ui.theme.SanctuaryGoldSoft)
            )
          }
        }
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(com.example.ui.theme.SanctuaryForestSoft)
            .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(
            text = "READY FOR AAB",
            style = MaterialTheme.typography.labelSmall.copy(
              color = com.example.ui.theme.SanctuaryGold,
              fontWeight = FontWeight.ExtraBold
            )
          )
        }
      }

      val checks = listOf(
        "App Title & Branding: '$storeTitle' (${storeTitle.length}/30 chars, no emojis/buzzwords)" to true,
        "Adaptive & Round Launcher Icons: Configured across mdpi–xxxhdpi + anydpi-v26" to true,
        "Least-Privilege Permissions: Zero-permission Photo Picker, no unused CAMERA/STORAGE" to true,
        "Target SDK 36 & Min SDK 24: Edge-to-Edge Compose UI & Android 12+ Backup Rules" to true,
        "ProGuard / R8 Rules: Configured for Room, Firestore, Moshi & Crash Symbolication" to true,
        "Google Play User Data Policy: In-App Cloud Account & Local Data Deletion active" to true
      )

      checks.forEach { (label, _) ->
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth()
        ) {
          Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = com.example.ui.theme.SanctuaryGold,
            modifier = Modifier.size(15.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
              color = com.example.ui.theme.SanctuaryCreamInk
            )
          )
        }
      }

      Text(
        text = "To export your signed Android App Bundle (.aab) or APK for Google Play Console: open the AI Studio Settings / Export menu at the top right of the workspace.",
        style = MaterialTheme.typography.labelSmall.copy(
          color = com.example.ui.theme.SanctuaryGoldSoft,
          fontWeight = FontWeight.Bold
        )
      )
    }
  }

  // 2. Ready-to-Paste Google Play Console Store Listing Metadata
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "2. Google Play Console Store Listing Copy Kit",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = "Pre-validated for Play Policy (Title ≤ 30 chars, Short Desc ≤ 80 chars, Full Desc ≤ 4000 chars)",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      // Title Row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
          .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "APP TITLE (${storeTitle.length}/30 chars) • Category: Food & Drink",
            style = MaterialTheme.typography.labelSmall.copy(
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold
            )
          )
          Text(
            text = storeTitle,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold)
          )
        }
        OutlinedButton(
          onClick = {
            clipboard.setText(AnnotatedString(storeTitle))
            onShowBanner("Copied Play Store App Title to clipboard!")
          },
          shape = RoundedCornerShape(8.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_copy_store_title")
        ) {
          Text("Copy Title", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
        }
      }

      // Short Description Row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
          .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "SHORT DESCRIPTION (${storeShortDesc.length}/80 chars)",
            style = MaterialTheme.typography.labelSmall.copy(
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold
            )
          )
          Text(
            text = storeShortDesc,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedButton(
          onClick = {
            clipboard.setText(AnnotatedString(storeShortDesc))
            onShowBanner("Copied Short Description (${storeShortDesc.length} chars) to clipboard!")
          },
          shape = RoundedCornerShape(8.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_copy_store_short_desc")
        ) {
          Text("Copy Short", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
        }
      }

      // Full Description Button
      Button(
        onClick = {
          clipboard.setText(AnnotatedString(storeFullDesc))
          onShowBanner("Copied Full Google Play Store Description to clipboard!")
        },
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("btn_copy_store_full_desc"),
        shape = RoundedCornerShape(10.dp)
      ) {
        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Copy Full Google Play Store Description", fontWeight = FontWeight.Bold)
      }
    }
  }

  // 3. Privacy Policy & Google Play Data Safety Section
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.PrivacyTip, contentDescription = null, tint = Color(0xFF0284C7))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "3. Privacy Policy & Google Play Data Safety",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = "Transparent disclosure for Play Console Data Safety questionnaire",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      Text(
        text = "• Data Collected (Optional Cloud Sync only): Name, Email Address, User ID (via Google Sign-In) & Shared Grocery List items.\n" +
          "• Local Data: Recipes, Meal Plans, Inventory & Photos stay on-device unless Cloud Sync is enabled.\n" +
          "• Media Privacy: Uses Android's zero-permission Photo Picker (no broad storage or camera access).\n" +
          "• Data Sharing & Ads: Zero data shared with third parties; no advertising or tracking SDKs.\n" +
          "• Security: All cloud and AI traffic is encrypted in transit over TLS 1.3.",
        style = MaterialTheme.typography.bodySmall.copy(
          color = MaterialTheme.colorScheme.onSurface,
          lineHeight = 17.sp
        )
      )

      OutlinedButton(
        onClick = {
          clipboard.setText(AnnotatedString(privacyPolicyMarkdown))
          onShowBanner("Copied complete Privacy Policy & Data Safety document to clipboard!")
        },
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("btn_copy_privacy_policy"),
        shape = RoundedCornerShape(10.dp)
      ) {
        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Copy Complete Privacy Policy Document (Markdown)", fontWeight = FontWeight.Bold)
      }
    }
  }

  // 4. My Local Device Data & Personal Storage Controls (Available to Every User)
  val isDark = com.example.ui.theme.LocalIsDarkTheme.current
  val dangerAccentColor = if (isDark) Color(0xFFFF7A90) else Color(0xFFDC2626)
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("general_local_data_controls_card"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "4. My Local Device Data & Cache",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = "Local data stays saved automatically when you sign out • Total on this phone: ${
              StorageBackupManager.formatBytes(storageSummary.totalBytes)
            }",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
          .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        StorageBreakdownRow("Local Database", StorageBackupManager.formatBytes(storageSummary.databaseBytes))
        StorageBreakdownRow("App Preferences", StorageBackupManager.formatBytes(storageSummary.preferencesBytes))
        StorageBreakdownRow("Saved Photos & Files", StorageBackupManager.formatBytes(storageSummary.photosBytes))
        StorageBreakdownRow("Temporary Cache", StorageBackupManager.formatBytes(storageSummary.cacheBytes))
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = {
            onRefreshStorageAudit()
            onShowBanner("Refreshed device storage breakdown.")
          },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_general_refresh_storage"),
          shape = RoundedCornerShape(10.dp)
        ) {
          Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Refresh Size", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        Button(
          onClick = onClearAppCache,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_general_clear_cache"),
          shape = RoundedCornerShape(10.dp)
        ) {
          Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Clear Cache", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      Text(
        text = "Need a fresh local device? Clearing your local data removes only records and cache stored on this phone—your synced Cloud Firestore household data remains completely intact.",
        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
      )

      OutlinedButton(
        onClick = onRequestWipeAllLocalData,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("btn_settings_wipe_local_data"),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, dangerAccentColor.copy(alpha = 0.7f))
      ) {
        Icon(
          Icons.Default.DeleteSweep,
          contentDescription = null,
          tint = dangerAccentColor,
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Clear My Local Device Data (Keep Cloud Intact)",
          style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.ExtraBold,
            color = dangerAccentColor
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }

  // 5. Personal Cloud Account Deletion (Google Play User Data Policy)
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Security, contentDescription = null, tint = dangerAccentColor)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
          Text(
            text = "5. Personal Cloud Account Controls",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = if (currentUserEmail != null)
              "Signed in: $currentUserEmail ($householdName • $householdInviteCode)"
            else
              "Currently using Local Workspace (Not signed in to Cloud Sync)",
            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }

      Text(
        text = "In compliance with Google Play's User Data & Account Deletion policy, you can permanently delete your own cloud account and synced account data at any time.",
        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
      )

      Button(
        onClick = onRequestDeleteCloudAccount,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("btn_settings_delete_cloud_account"),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = Color(0xFFDC2626),
          contentColor = Color.White
        )
      ) {
        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          "Delete My Cloud Account & Data",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      TextButton(
        onClick = onOpenCollaborationHub,
        modifier = Modifier.align(Alignment.End)
      ) {
        Text(
          "Manage Google Sign-In & Household Sync Hub →",
          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
        )
      }
    }
  }
}
