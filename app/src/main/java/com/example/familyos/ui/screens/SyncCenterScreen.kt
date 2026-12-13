package com.example.familyos.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.data.local.DatabaseHealthReport
import com.example.familyos.data.local.DatabaseRepairSummary
import com.example.familyos.data.local.SyncQueueEntity
import com.example.familyos.domain.FamilyNotificationHelper
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.HouseholdActivityEvent
import com.example.familyos.model.SyncDiagnosticsState
import com.example.familyos.model.SyncDomainHealth
import com.example.familyos.model.SyncStateLevel
import com.example.familyos.ui.components.AdminClearActivityLogDialog
import com.example.familyos.ui.components.DatabaseHealthPanel
import com.example.familyos.ui.components.FamilyShareEntryCard
import com.example.familyos.ui.components.SanctuarySubScreenTopBar
import com.example.familyos.ui.components.SemanticStatusPill
import com.example.familyos.ui.components.StatusPillTone
import com.example.familyos.ui.components.rememberResponsiveMetrics
import com.example.familyos.ui.components.responsiveScreenContainerModifier
import com.example.ui.theme.adaptiveForestAccent
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptivePlumAccent
import com.example.ui.theme.adaptiveSageAccent
import com.example.ui.theme.adaptiveSlateAccent
import com.example.ui.theme.moodHeroAccent
import com.example.ui.theme.moodHeroAccentSoft
import com.example.ui.theme.moodHeroDeepSurface
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroOnAccent
import com.example.ui.theme.moodHeroSurface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SyncCenterScreen(
  diagnostics: SyncDiagnosticsState,
  queueItems: List<SyncQueueEntity>,
  activityFeed: List<HouseholdActivityEvent>,
  onSyncNow: () -> Unit,
  onRetryFailed: () -> Unit,
  onForceFullResync: () -> Unit,
  onClearQueueHistory: () -> Unit,
  onToggleHouseholdAlerts: (Boolean) -> Unit,
  onOpenDeepLink: (String) -> Unit,
  onOpenSignIn: () -> Unit,
  onBack: () -> Unit,
  isAdmin: Boolean = false,
  isClearingActivityLog: Boolean = false,
  onClearActivityLog: () -> Unit = {},
  databaseHealth: DatabaseHealthReport? = null,
  isRepairingDatabase: Boolean = false,
  lastRepairSummary: DatabaseRepairSummary? = null,
  onScanDatabaseHealth: () -> Unit = {},
  onRepairDatabaseIntegrity: () -> Unit = {},
  onReplayStuckSyncOps: () -> Unit = {},
  onOpenHouseholdAdmin: (() -> Unit)? = null,
  onOpenFamilyAppShare: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val metrics = rememberResponsiveMetrics()
  BackHandler(onBack = onBack)
  var isActivityExpanded by rememberSaveable { mutableStateOf(false) }
  var showClearConfirm by remember { mutableStateOf(false) }
  val activityChevronRotation by animateFloatAsState(
    targetValue = if (isActivityExpanded) 180f else 0f,
    label = "sync_activity_chevron"
  )

  Column(
    modifier = modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    SanctuarySubScreenTopBar(
      title = "Sync Center",
      subtitle = if (diagnostics.inviteCode.isNotBlank()) {
        "${diagnostics.householdName} • ${diagnostics.inviteCode}"
      } else {
        diagnostics.householdName
      },
      onBack = onBack,
      backTestTag = "sync_center_back_button"
    )

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.navigationBars)
        .then(responsiveScreenContainerModifier()),
      contentPadding = PaddingValues(vertical = metrics.verticalPadding),
      verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
    ) {
      // 1. Live Sync Health Hero Card
      item(key = "sync_health_hero") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          if (onOpenFamilyAppShare != null) {
            FamilyShareEntryCard(
              householdName = diagnostics.householdName,
              inviteCode = diagnostics.inviteCode,
              onOpenShareHub = onOpenFamilyAppShare
            )
          }
          if (onOpenHouseholdAdmin != null) {
            OutlinedButton(
              onClick = onOpenHouseholdAdmin,
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("btn_sync_center_open_household_admin"),
              shape = RoundedCornerShape(14.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Group,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Open Household & Admin Command Center", fontWeight = FontWeight.Bold)
            }
          }
        }
      }
      item(key = "sync_health_hero_card") {
        SyncHealthHeroCard(
          diagnostics = diagnostics,
          onSyncNow = onSyncNow,
          onForceFullResync = onForceFullResync,
          onOpenSignIn = onOpenSignIn
        )
      }

      // 2. Real-Time Member Update Notifications Card
      item(key = "sync_member_alerts_card") {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("sync_alerts_toggle_card"),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(adaptiveHoneyAccent().copy(alpha = 0.14f)),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = adaptiveHoneyAccent(),
                    modifier = Modifier.size(20.dp)
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = "Member Update Notifications",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                  )
                  Text(
                    text = "Alert this device when family members edit meals, recipes, finances, Home Bank, or groceries",
                    style = MaterialTheme.typography.bodySmall.copy(
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  )
                }
              }
              Spacer(modifier = Modifier.width(8.dp))
              Switch(
                checked = diagnostics.householdAlertsEnabled,
                onCheckedChange = onToggleHouseholdAlerts,
                modifier = Modifier.testTag("switch_household_update_alerts")
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Auto-replay on reconnect + 15m background sync",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.weight(1f)
              )
              TextButton(
                onClick = {
                  FamilyNotificationHelper.openChannelNotificationSettings(
                    context = context,
                    channelId = FamilyNotificationHelper.CHANNEL_HOUSEHOLD_UPDATES
                  )
                },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("btn_sync_channel_settings")
              ) {
                Text("Android Channel", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }

      // 3. Per-Domain Sync Health Grid
      if (diagnostics.domains.isNotEmpty()) {
        item(key = "sync_domains_header") {
          Text(
            text = "Household Domains (${diagnostics.activeListenerCount} Live Streams)",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
          )
        }
        item(key = "sync_domains_grid") {
          val columns = if (metrics.screenWidthDp >= 600) 3 else 2
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            diagnostics.domains.chunked(columns).forEach { rowItems ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                rowItems.forEach { domain ->
                  SyncDomainTile(
                    domain = domain,
                    modifier = Modifier.weight(1f)
                  )
                }
                repeat(columns - rowItems.size) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        }
      }

      // 4. Offline Outbox Queue Inspector
      item(key = "sync_queue_header") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Offline Outbox Queue",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
              text = if (queueItems.isEmpty()) {
                "Last edit wins • All local edits synced to cloud"
              } else {
                "${queueItems.size} queued operation(s) waiting for cloud acknowledgement"
              },
              style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            )
          }
          if (diagnostics.failedQueueCount > 0) {
            OutlinedButton(
              onClick = onRetryFailed,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_sync_retry_failed"),
              shape = RoundedCornerShape(12.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Retry (${diagnostics.failedQueueCount})", fontSize = 12.sp)
            }
          }
        }
      }

      if (queueItems.isEmpty()) {
        item(key = "sync_queue_empty") {
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("sync_queue_empty_card"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = adaptiveForestAccent(),
                modifier = Modifier.size(22.dp)
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "Queue is clean",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                  text = "Offline edits are saved safely in Room and automatically replayed when reconnecting.",
                  style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                )
              }
            }
          }
        }
      } else {
        items(queueItems.take(20), key = { it.idempotencyKey }) { item ->
          SyncQueueItemRow(item = item)
        }
        item(key = "sync_queue_actions") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Button(
              onClick = onSyncNow,
              enabled = diagnostics.isOnline && diagnostics.isSignedIn && !diagnostics.isSyncingNow,
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_sync_flush_queue"),
              shape = RoundedCornerShape(12.dp)
            ) {
              Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Flush Queue Now")
            }
            OutlinedButton(
              onClick = onClearQueueHistory,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_sync_clear_queue"),
              shape = RoundedCornerShape(12.dp)
            ) {
              Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Clear")
            }
          }
        }
      }

      // 5. Collapsible Live Household Activity Feed (collapsed by default)
      item(key = "activity_feed_header") {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 52.dp)
              .clip(RoundedCornerShape(16.dp))
              .clickable { isActivityExpanded = !isActivityExpanded }
              .padding(horizontal = 14.dp, vertical = 10.dp)
              .testTag("sync_recent_activity_toggle"),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.History,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Text(
                  text = "Recent Activity",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                SemanticStatusPill(
                  text = if (activityFeed.isEmpty()) "Empty" else "${activityFeed.size}",
                  tone = if (activityFeed.isEmpty()) StatusPillTone.NEUTRAL else StatusPillTone.INFO
                )
              }
              Text(
                text = if (isActivityExpanded) {
                  "Live updates from everyone in ${diagnostics.householdName}"
                } else {
                  activityFeed.firstOrNull()?.let { "${it.actorName}: ${it.summary}" }
                    ?: "Tap to view live updates in ${diagnostics.householdName}"
                },
                style = MaterialTheme.typography.bodySmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            if (isAdmin && activityFeed.isNotEmpty()) {
              TextButton(
                onClick = { showClearConfirm = true },
                enabled = !isClearingActivityLog,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("btn_sync_clear_activity_log"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
              ) {
                if (isClearingActivityLog) {
                  CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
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
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
            Icon(
              imageVector = Icons.Default.ExpandMore,
              contentDescription = if (isActivityExpanded) "Collapse Recent Activity" else "Expand Recent Activity",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier
                .size(22.dp)
                .rotate(activityChevronRotation)
            )
          }
        }
      }

      if (isActivityExpanded) {
        if (activityFeed.isEmpty()) {
          item(key = "activity_feed_empty") {
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("sync_activity_empty_card"),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.CloudQueue,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(28.dp)
                )
                Text(
                  text = "No household activity recorded yet",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                  text = "When any member adds a meal, checks off groceries, updates pantry stock, or saves a recipe, it appears here immediately.",
                  style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                )
              }
            }
          }
        } else {
          items(activityFeed, key = { it.id }) { event ->
            HouseholdActivityRow(
              event = event,
              onClick = { onOpenDeepLink(event.deepLinkUri) }
            )
          }
        }
      }

      item(key = "database_health_panel") {
        DatabaseHealthPanel(
          report = databaseHealth,
          isRepairing = isRepairingDatabase,
          lastRepairSummary = lastRepairSummary,
          onScanHealth = onScanDatabaseHealth,
          onRepairIntegrity = onRepairDatabaseIntegrity,
          onReplayStuckSync = onReplayStuckSyncOps
        )
      }

      item(key = "sync_bottom_spacer") {
        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }

  if (showClearConfirm) {
    AdminClearActivityLogDialog(
      entryCount = activityFeed.size,
      isClearing = isClearingActivityLog,
      onConfirm = {
        showClearConfirm = false
        onClearActivityLog()
      },
      onDismiss = { showClearConfirm = false }
    )
  }
}

@Composable
private fun SyncHealthHeroCard(
  diagnostics: SyncDiagnosticsState,
  onSyncNow: () -> Unit,
  onForceFullResync: () -> Unit,
  onOpenSignIn: () -> Unit
) {
  val statusIcon = when (diagnostics.stateLevel) {
    SyncStateLevel.LIVE_SYNCED -> Icons.Default.CloudDone
    SyncStateLevel.SYNCING -> Icons.Default.CloudSync
    SyncStateLevel.OFFLINE_QUEUED -> Icons.Default.CloudOff
    SyncStateLevel.ATTENTION_NEEDED -> Icons.Default.WarningAmber
    SyncStateLevel.GUEST_LOCAL -> Icons.Default.CloudQueue
  }

  val heroSurface = moodHeroSurface()
  val heroDeep = moodHeroDeepSurface()
  val heroInk = moodHeroInk()
  val heroAccent = moodHeroAccent()
  val heroAccentSoft = moodHeroAccentSoft()
  val heroOnAccent = moodHeroOnAccent()
  val honeyAccent = adaptiveHoneyAccent()

  val badgeBg = when (diagnostics.stateLevel) {
    SyncStateLevel.LIVE_SYNCED -> heroAccent
    SyncStateLevel.SYNCING -> heroAccentSoft
    SyncStateLevel.OFFLINE_QUEUED -> honeyAccent
    SyncStateLevel.ATTENTION_NEEDED -> Color(0xFFFCA5A5)
    SyncStateLevel.GUEST_LOCAL -> Color.White.copy(alpha = 0.2f)
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("sync_health_hero_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = heroDeep)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(listOf(heroDeep, heroSurface))
        )
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.14f))
              .border(1.dp, heroAccent.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
          ) {
            if (diagnostics.isSyncingNow) {
              CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = heroAccent,
                strokeWidth = 2.5.dp
              )
            } else {
              Icon(
                imageVector = statusIcon,
                contentDescription = diagnostics.stateLevel.label,
                tint = heroAccent,
                modifier = Modifier.size(22.dp)
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = diagnostics.stateLevel.label,
              style = MaterialTheme.typography.titleMedium.copy(
                color = heroInk,
                fontWeight = FontWeight.Bold
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = buildString {
                append(if (diagnostics.isOnline) "Online" else "Offline")
                append(" • ")
                append(formatRelativeSyncTime(diagnostics.lastSyncedAtMillis))
              },
              style = MaterialTheme.typography.labelMedium.copy(
                color = heroAccentSoft.copy(alpha = 0.9f)
              )
            )
          }
        }

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(badgeBg)
            .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
          Text(
            text = if (diagnostics.pendingQueueCount > 0) "${diagnostics.pendingQueueCount} Queued" else "Up to Date",
            style = MaterialTheme.typography.labelSmall.copy(
              color = heroOnAccent,
              fontWeight = FontWeight.Bold
            )
          )
        }
      }

      if (!diagnostics.lastErrorMessage.isNullOrBlank()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .padding(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = Color(0xFFFCA5A5),
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = diagnostics.lastErrorMessage,
            style = MaterialTheme.typography.labelSmall.copy(color = heroInk),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (diagnostics.isSignedIn) {
          Button(
            onClick = onSyncNow,
            enabled = diagnostics.isOnline && !diagnostics.isSyncingNow,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_sync_center_sync_now"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = heroAccent,
              contentColor = heroOnAccent
            )
          ) {
            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Sync Now", fontWeight = FontWeight.Bold)
          }

          OutlinedButton(
            onClick = onForceFullResync,
            enabled = diagnostics.isOnline && !diagnostics.isSyncingNow,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_sync_center_full_resync"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, heroAccent.copy(alpha = 0.65f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = heroInk)
          ) {
            Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Full Resync", fontWeight = FontWeight.SemiBold)
          }
        } else {
          Button(
            onClick = onOpenSignIn,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("btn_sync_center_sign_in"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = heroAccent,
              contentColor = heroOnAccent
            )
          ) {
            Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sign In with Google to Enable Cloud Sync", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun SyncDomainTile(
  domain: SyncDomainHealth,
  modifier: Modifier = Modifier
) {
  val icon = when (domain.key) {
    "RECIPE" -> Icons.Default.RestaurantMenu
    "PLANNED_MEAL" -> Icons.Default.CalendarMonth
    "GROCERY_ITEM" -> Icons.Default.ShoppingCart
    "INVENTORY_ITEM" -> Icons.Default.Kitchen
    "HOUSEHOLD_CHORE" -> Icons.Default.TaskAlt
    "WARDROBE" -> Icons.Default.Checkroom
    "BODY_CARE" -> Icons.Default.Spa
    "LIBRARY_GROWTH" -> Icons.Default.TaskAlt
    "GOALS_PROJECTS" -> Icons.Default.Flag
    "CHECKLISTS" -> Icons.Default.CheckCircle
    "ROUTINES" -> Icons.Default.History
    "WISHLIST_ITEM" -> Icons.Default.ShoppingCart
    "HOUSEHOLD_SUITE" -> Icons.Default.CalendarMonth
    "RELATIONSHIPS" -> Icons.Default.Group
    "FINANCE" -> Icons.Default.AccountBalanceWallet
    "GOVERNANCE_AUDIT" -> Icons.Default.Group
    "FAMILY_MEMBER" -> Icons.Default.Group
    "WORKSPACE_SETTINGS" -> Icons.Default.Settings
    else -> Icons.Default.Home
  }

  Card(
    modifier = modifier.testTag("sync_domain_${domain.key.lowercase()}"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp)
        )
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(
              when {
                domain.pendingCount > 0 -> adaptiveHoneyAccent()
                domain.isListening -> adaptiveSageAccent()
                else -> MaterialTheme.colorScheme.outline
              }
            )
        )
      }
      Text(
        text = domain.label,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = if (domain.pendingCount > 0) {
          "${domain.itemCount} items • ${domain.pendingCount} pending"
        } else if (domain.isListening) {
          "${domain.itemCount} items • Live"
        } else {
          "${domain.itemCount} items • Local"
        },
        style = MaterialTheme.typography.labelSmall.copy(
          color = if (domain.pendingCount > 0) adaptiveHoneyAccent() else MaterialTheme.colorScheme.onSurfaceVariant
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun SyncQueueItemRow(item: SyncQueueEntity) {
  val isFailed = item.attemptCount >= 5 || !item.lastError.isNullOrBlank()
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("sync_queue_item_${item.idempotencyKey}"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      width = 1.dp,
      color = if (isFailed) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
      else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "${item.operationType} • ${formatEntityTypeLabel(item.entityType)}",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        )
        Text(
          text = if (item.attemptCount > 0) "Attempt ${item.attemptCount}/5" else "Queued",
          style = MaterialTheme.typography.labelSmall.copy(
            color = if (isFailed) MaterialTheme.colorScheme.error else adaptiveHoneyAccent(),
            fontWeight = FontWeight.SemiBold
          )
        )
      }
      Text(
        text = "Record ID: ${item.entityId.take(36)} • ${formatRelativeSyncTime(item.createdAtMillis)}",
        style = MaterialTheme.typography.bodySmall.copy(
          color = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      if (!item.lastError.isNullOrBlank()) {
        Text(
          text = item.lastError,
          style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.error),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
private fun HouseholdActivityRow(
  event: HouseholdActivityEvent,
  onClick: () -> Unit
) {
  val (icon, tint) = categoryVisuals(event.entityCategory)
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag("sync_activity_item_${event.id}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = event.entityCategory.displayName,
          tint = tint,
          modifier = Modifier.size(20.dp)
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = event.actorName,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = formatRelativeSyncTime(event.timestampMillis),
            style = MaterialTheme.typography.labelSmall.copy(
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = event.summary,
          style = MaterialTheme.typography.bodySmall.copy(
            color = MaterialTheme.colorScheme.onSurface
          ),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = event.entityCategory.displayName,
          style = MaterialTheme.typography.labelSmall.copy(
            color = tint,
            fontWeight = FontWeight.SemiBold
          )
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = "Open ${event.entityCategory.displayName}",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp)
      )
    }
  }
}

@Composable
private fun categoryVisuals(category: ActivityCategory): Pair<ImageVector, Color> = when (category) {
  ActivityCategory.RECIPE -> Icons.Default.RestaurantMenu to adaptiveHoneyAccent()
  ActivityCategory.MEAL -> Icons.Default.CalendarMonth to adaptiveSlateAccent()
  ActivityCategory.GROCERY -> Icons.Default.ShoppingCart to adaptiveForestAccent()
  ActivityCategory.INVENTORY -> Icons.Default.Kitchen to adaptiveSageAccent()
  ActivityCategory.CHORE -> Icons.Default.TaskAlt to adaptiveSageAccent()
  ActivityCategory.WARDROBE -> Icons.Default.Checkroom to adaptiveSlateAccent()
  ActivityCategory.BODY_CARE -> Icons.Default.Spa to adaptivePlumAccent()
  ActivityCategory.WASTE -> Icons.Default.DeleteSweep to adaptivePlumAccent()
  ActivityCategory.PROFILE -> Icons.Default.Group to adaptiveSlateAccent()
  ActivityCategory.SETTINGS -> Icons.Default.Settings to adaptiveForestAccent()
  ActivityCategory.HOUSEHOLD -> Icons.Default.Home to adaptiveHoneyAccent()
  ActivityCategory.RELATIONSHIPS -> Icons.Default.Group to adaptivePlumAccent()
  ActivityCategory.LIBRARY_GROWTH -> Icons.Default.TaskAlt to adaptiveSageAccent()
  ActivityCategory.CHECKLIST -> Icons.Default.TaskAlt to adaptiveSlateAccent()
  ActivityCategory.GOALS -> Icons.Default.Flag to adaptivePlumAccent()
  ActivityCategory.ROUTINES -> Icons.Default.TaskAlt to adaptiveForestAccent()
  ActivityCategory.FINANCE -> Icons.Default.AccountBalanceWallet to adaptiveForestAccent()
}

private fun formatEntityTypeLabel(raw: String): String = when (raw.uppercase()) {
  "RECIPE" -> "Recipe"
  "PLANNED_MEAL" -> "Planned Meal"
  "INVENTORY_ITEM" -> "Pantry Item"
  "INVENTORY_MOVEMENT" -> "Stock Log"
  "GROCERY_ITEM" -> "Shopping Item"
  "FOOD_WASTE" -> "Food Waste"
  "HOUSEHOLD_CHORE" -> "Household Chore"
  "CHORE_REWARD" -> "Chore Reward"
  "CHORE_LOG" -> "Points Ledger"
  "CHORE_SUPPLY" -> "Chore Supply"
  "CHECKLIST" -> "Checklist"
  "HOUSEHOLD_CHECKLIST" -> "Checklist"
  "CHECKLIST_RUN" -> "Checklist Run"
  "HOUSEHOLD_GOAL" -> "Household Goal"
  "GOAL_PROJECT" -> "Goal Project"
  "PROJECT_TASK" -> "Project Task"
  "HOUSEHOLD_ROUTINE" -> "Household Routine"
  "ROUTINE_RUN" -> "Routine Run"
  "WARDROBE_ITEM" -> "Wardrobe Item"
  "WARDROBE_OUTFIT" -> "Outfit Plan"
  "WARDROBE_CAPSULE" -> "Wardrobe Capsule"
  "BODY_ROUTINE" -> "Body Care Routine"
  "BODY_PRODUCT" -> "Body Care Product"
  "BODY_LOG" -> "Body Care Log"
  "WISHLIST_ITEM" -> "Wishlist Item"
  "MAINTENANCE_TASK" -> "Maintenance Task"
  "MAINTENANCE_SERVICE_LOG" -> "Service Log"
  "HOUSEHOLD_NOTE" -> "Household Note"
  "CALENDAR_EVENT" -> "Calendar Event"
  "LIBRARY_BOOK" -> "Library Book"
  "STUDY_AREA" -> "Study Area"
  "GROWTH_GOAL" -> "Growth Goal"
  "STUDY_SESSION" -> "Study Session"
  "STUDY_NOTE" -> "Study Note"
  "PERMISSIONS_POLICY" -> "Permissions Policy"
  "FAMILY_MEMBER" -> "Family Profile"
  "WORKSPACE_SETTINGS" -> "Shared Settings"
  "RELATIONSHIP_PERSON" -> "Relationship Person"
  "RELATIONSHIP_LINK" -> "Family Tree Link"
  "RELATIONSHIP_INTERACTION" -> "Check-In Log"
  "RELATIONSHIP_MILESTONE" -> "Family Milestone"
  "EXTERNAL_CONTACT" -> "External Contact"
  "FINANCE_PROFILE" -> "Finance Profile"
  "MONEY_LOCATION" -> "Cash / Bank Account"
  "RECURRING_DEPOSIT" -> "Income Deposit"
  "ACCOUNT_TRANSACTION" -> "Cash Flow Entry"
  "RECURRING_EXPENSE" -> "Bill / Subscription"
  "CREDIT_CARD" -> "Credit Card"
  "COUPLE_MILESTONE" -> "Savings Milestone"
  "FINANCE_WISHLIST" -> "Buy-vs-Save Item"
  "GOAL_INSTALLMENT" -> "Goal Installment"
  "FINANCE_REMINDER" -> "Finance Reminder"
  "MONTHLY_CHECK_IN" -> "Monthly Check-In"
  "HOME_BANK_ACCOUNT" -> "Home Bank Jar"
  "HOME_BANK_TX" -> "Home Bank Entry"
  "HOME_BANK_TRANSFER" -> "Home Bank Transfer"
  "HOME_BANK_RULE" -> "Allowance Rule"
  "FINANCE_ACCESS" -> "Finance Scope Access"
  "FINANCE_GOVERNANCE" -> "Finance Policy"
  else -> raw
}

private fun formatRelativeSyncTime(timestampMillis: Long): String {
  if (timestampMillis <= 0L) return "Not synced yet"
  val diff = (System.currentTimeMillis() - timestampMillis).coerceAtLeast(0L)
  return when {
    diff < 60_000L -> "Just now"
    diff < 3_600_000L -> "${diff / 60_000L}m ago"
    diff < 86_400_000L -> "${diff / 3_600_000L}h ago"
    else -> SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(timestampMillis))
  }
}
