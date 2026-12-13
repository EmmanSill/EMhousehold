package com.example.familyos.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.unit.sp
import com.example.familyos.data.local.DatabaseHealthReport
import com.example.familyos.data.local.DatabaseRepairSummary
import com.example.familyos.data.local.StorageBackupManager
import com.example.ui.theme.adaptiveForestAccent
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptiveSlateAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DatabaseHealthPanel(
  report: DatabaseHealthReport?,
  isRepairing: Boolean,
  lastRepairSummary: DatabaseRepairSummary?,
  onScanHealth: () -> Unit,
  onRepairIntegrity: () -> Unit,
  onReplayStuckSync: () -> Unit,
  modifier: Modifier = Modifier
) {
  var showTables by rememberSaveable { mutableStateOf(false) }
  val chevronRotation by animateFloatAsState(
    targetValue = if (showTables) 180f else 0f,
    label = "db_tables_chevron"
  )

  val forestAccent = adaptiveForestAccent()
  val honeyAccent = adaptiveHoneyAccent()
  val slateAccent = adaptiveSlateAccent()
  val healthy = report?.isHealthy ?: true
  val statusTone = when {
    report == null -> StatusPillTone.NEUTRAL
    !report.quickCheckOk -> StatusPillTone.DANGER
    healthy -> StatusPillTone.SUCCESS
    else -> StatusPillTone.WARNING
  }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("database_health_panel_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Box(
            modifier = Modifier
              .size(42.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(
                if (healthy) forestAccent.copy(alpha = 0.14f)
                else honeyAccent.copy(alpha = 0.16f)
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = if (healthy) Icons.Default.HealthAndSafety else Icons.Default.WarningAmber,
              contentDescription = "Database Health Status",
              tint = if (healthy) forestAccent else honeyAccent,
              modifier = Modifier.size(22.dp)
            )
          }
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Database Health & Integrity",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = if (report != null) {
                "Room v${report.schemaVersion} • ${report.journalMode.uppercase()} • ${report.databaseFileName}"
              } else {
                "Scanning local Room storage and integrity…"
              },
              style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFeatureSettings = "tnum"
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        SemanticStatusPill(
          text = when {
            report == null -> "Pending"
            !report.quickCheckOk -> "Check Failed"
            healthy -> "Healthy"
            else -> "${report.issueCount} Issue(s)"
          },
          tone = statusTone
        )
      }

      if (report != null) {
        // Key Telemetry Grid
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          DbMetricTile(
            label = "Storage",
            value = StorageBackupManager.formatBytes(report.totalStorageBytes),
            detail = "WAL ${StorageBackupManager.formatBytes(report.walFileBytes)}",
            modifier = Modifier.weight(1f)
          )
          DbMetricTile(
            label = "Records",
            value = "${report.totalRows}",
            detail = "${report.tableCounts.size} tables",
            modifier = Modifier.weight(1f)
          )
          DbMetricTile(
            label = "Quick Check",
            value = if (report.quickCheckOk) "OK" else "Warn",
            detail = formatMigrationBadge(report.migrationStatus),
            modifier = Modifier.weight(1f)
          )
        }

        // Integrity Findings Strip
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          DbCheckPill(
            label = "Orphans: ${report.totalOrphanReferences}",
            isClean = report.totalOrphanReferences == 0
          )
          DbCheckPill(
            label = "JSON Issues: ${report.malformedJsonRows}",
            isClean = report.malformedJsonRows == 0
          )
          DbCheckPill(
            label = "Outbox: ${report.pendingSyncOps} pending / ${report.failedSyncOps} failed",
            isClean = report.failedSyncOps == 0
          )
          if (report.legacyPlaceholderRecords > 0) {
            DbCheckPill(
              label = "Legacy Names: ${report.legacyPlaceholderRecords}",
              isClean = false
            )
          }
          if (report.legacyFilePresent) {
            DbCheckPill(
              label = "Legacy File Detected",
              isClean = false
            )
          }
        }

        if (report.migrationMessage.isNotBlank()) {
          Text(
            text = report.migrationMessage,
            style = MaterialTheme.typography.labelSmall.copy(
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          )
        }

        if (lastRepairSummary != null) {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("database_repair_summary_banner"),
            shape = RoundedCornerShape(12.dp),
            color = slateAccent.copy(alpha = 0.1f),
            border = BorderStroke(1.dp, slateAccent.copy(alpha = 0.25f))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = forestAccent,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = lastRepairSummary.summaryMessage,
                style = MaterialTheme.typography.bodySmall.copy(
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.Medium
                )
              )
            }
          }
        }

        // Collapsible Per-Table Breakdown
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { showTables = !showTables }
            .testTag("database_health_tables_toggle"),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Storage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = "Table Row Breakdown (${report.tableCounts.size})",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
              )
            }
            Icon(
              imageVector = Icons.Default.ExpandMore,
              contentDescription = if (showTables) "Collapse Table Breakdown" else "Expand Table Breakdown",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier
                .size(20.dp)
                .rotate(chevronRotation)
            )
          }
        }

        AnimatedVisibility(visible = showTables) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f))
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            report.tableCounts.entries.forEachIndexed { index, (tableName, rowCount) ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = tableName,
                  style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f)
                )
                Text(
                  text = "$rowCount",
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                  )
                )
              }
              if (index < report.tableCounts.size - 1) {
                HorizontalDivider(
                  color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
              }
            }
          }
        }
      }

      // Action Controls
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedButton(
          onClick = onScanHealth,
          enabled = !isRepairing,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_db_scan_health"),
          shape = RoundedCornerShape(12.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Scan", fontSize = 13.sp, maxLines = 1)
        }

        Button(
          onClick = onRepairIntegrity,
          enabled = !isRepairing,
          modifier = Modifier
            .weight(1.3f)
            .heightIn(min = 48.dp)
            .testTag("btn_db_repair_integrity"),
          shape = RoundedCornerShape(12.dp)
        ) {
          if (isRepairing) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary
            )
          } else {
            Icon(
              imageVector = Icons.Default.Build,
              contentDescription = null,
              modifier = Modifier.size(16.dp)
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (isRepairing) "Repairing…" else "Repair Integrity",
            fontSize = 13.sp,
            maxLines = 1
          )
        }
      }

      if ((report?.failedSyncOps ?: 0) > 0 || (report?.pendingSyncOps ?: 0) > 0) {
        OutlinedButton(
          onClick = onReplayStuckSync,
          enabled = !isRepairing,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("btn_db_replay_failed_sync"),
          shape = RoundedCornerShape(12.dp)
        ) {
          Icon(
            imageVector = Icons.Default.SyncProblem,
            contentDescription = null,
            modifier = Modifier.size(17.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Reset & Replay Stuck Sync Queue (${(report?.failedSyncOps ?: 0) + (report?.pendingSyncOps ?: 0)})",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }
  }
}

@Composable
private fun DbMetricTile(
  label: String,
  value: String,
  detail: String,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          color = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.Bold,
          fontFeatureSettings = "tnum"
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = detail,
        style = MaterialTheme.typography.labelSmall.copy(
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontSize = 10.sp
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun DbCheckPill(
  label: String,
  isClean: Boolean
) {
  val forestAccent = adaptiveForestAccent()
  val honeyAccent = adaptiveHoneyAccent()
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = if (isClean) forestAccent.copy(alpha = 0.12f) else honeyAccent.copy(alpha = 0.16f),
    border = BorderStroke(
      1.dp,
      if (isClean) forestAccent.copy(alpha = 0.3f) else honeyAccent.copy(alpha = 0.45f)
    )
  ) {
    Text(
      text = label,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      style = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum",
        color = if (isClean) forestAccent else honeyAccent
      )
    )
  }
}

private fun formatMigrationBadge(status: String): String = when (status.uppercase()) {
  "MIGRATED_FROM_LEGACY", "COPIED" -> "Migrated DB"
  "ALREADY_UNIFIED" -> "Unified DB"
  "FRESH_INSTALL" -> "Fresh DB"
  "FAILED" -> "Migration Err"
  else -> "Unified DB"
}
