package com.example.familyos.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.data.remote.SupabaseSchemaSqlProvider
import com.example.familyos.domain.DesktopCsvExportDataset
import com.example.familyos.domain.HouseholdDataExportEngine
import com.example.familyos.model.AppSettings
import com.example.familyos.model.EmergencyReadinessSnapshot
import com.example.familyos.model.HealthMedicineSnapshot
import com.example.familyos.model.HouseholdPrintDataSnapshot
import com.example.familyos.model.LocalWebServerState
import com.example.familyos.model.SupabaseCloudState
import com.example.familyos.model.SupabaseHouseholdRecord
import com.example.familyos.model.SupabaseMigrationStatus
import com.example.familyos.ui.components.AdaptiveSplitPaneLayout
import com.example.familyos.ui.components.DesktopKeycapBadge
import com.example.familyos.ui.components.FamilyAppDistributionCard
import com.example.familyos.ui.components.desktopHoverSurface
import com.example.familyos.ui.components.rememberResponsiveMetrics
import kotlinx.coroutines.launch

/**
 * Browser Web App & Supabase Cloud Hub:
 * 1) Instant built-in Wi-Fi Browser Web App Server (live LAN URL + 6-digit PIN for all 6 hubs)
 * 2) Supabase PostgreSQL Auth, Household Onboarding & One-Tap Full 6-Hub Migration + Pull Sync
 * 3) Standalone Vercel Web App & SQL Schema Export tools
 * 4) Preserved Desktop Controls & Excel-ready UTF-8 CSV / PDF exports
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LaptopDesktopHubScreen(
  householdName: String,
  supabaseState: SupabaseCloudState,
  localWebServerState: LocalWebServerState,
  appSettings: AppSettings,
  printSnapshot: HouseholdPrintDataSnapshot,
  healthSnapshot: HealthMedicineSnapshot,
  emergencySnapshot: EmergencyReadinessSnapshot,
  onStartLocalWebServer: () -> Unit,
  onStopLocalWebServer: () -> Unit,
  onRegenerateLocalWebPin: () -> Unit,
  onSupabaseSignIn: (String, String) -> Unit,
  onSupabaseSignUp: (String, String) -> Unit,
  onSupabaseGoogleIdToken: (String) -> Unit,
  onSupabaseSignOut: () -> Unit,
  onCreateSupabaseHousehold: (String) -> Unit,
  onJoinSupabaseHousehold: (String) -> Unit,
  onSelectSupabaseHousehold: (SupabaseHouseholdRecord) -> Unit,
  onVerifySupabaseDeployment: () -> Unit,
  onUploadHouseholdPhoto: (Uri, String) -> Unit,
  onMigrateToSupabase: () -> Unit,
  onPullFromSupabase: () -> Unit,
  onShareApk: () -> Unit = {},
  onSyncFamilyPhotosNow: () -> Unit = {},
  onClearPendingJoinCode: () -> Unit = {},
  onToggleCompactDensity: (Boolean) -> Unit,
  onToggleShortcutHints: (Boolean) -> Unit,
  onToggleCompactRail: (Boolean) -> Unit,
  onOpenCommandPalette: () -> Unit,
  onOpenKeyboardShortcuts: () -> Unit,
  onOpenPrintCenter: () -> Unit,
  onStatusBanner: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler { onBack() }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val metrics = rememberResponsiveMetrics()

  var pendingCsvDataset by remember { mutableStateOf<DesktopCsvExportDataset?>(null) }
  var emailInput by rememberSaveable { mutableStateOf("") }
  var passwordInput by rememberSaveable { mutableStateOf("") }
  var newHouseholdInput by rememberSaveable { mutableStateOf(householdName.ifBlank { "FamilyOS Home" }) }
  var joinCodeInput by rememberSaveable { mutableStateOf(supabaseState.pendingJoinInviteCode) }

  LaunchedEffect(supabaseState.pendingJoinInviteCode) {
    if (supabaseState.pendingJoinInviteCode.isNotBlank()) {
      joinCodeInput = supabaseState.pendingJoinInviteCode
    }
  }

  val deployGuideMarkdown = remember(
    householdName,
    supabaseState.householdId,
    supabaseState.inviteCode,
    localWebServerState.url
  ) {
    SupabaseSchemaSqlProvider.buildVercelSupabaseDeployGuideMarkdown(
      householdName = householdName,
      supabaseHouseholdId = supabaseState.householdId,
      supabaseInviteCode = supabaseState.inviteCode,
      localServerUrl = localWebServerState.url
    )
  }

  val saveSqlLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/plain")
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val ok = HouseholdDataExportEngine.writeTextToUri(
          context,
          uri,
          SupabaseSchemaSqlProvider.fullSchemaSql
        )
        onStatusBanner(if (ok) "Saved supabase_schema.sql to device." else "Could not save SQL schema.")
      }
    }
  }

  val saveGuideLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/markdown")
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val ok = HouseholdDataExportEngine.writeTextToUri(context, uri, deployGuideMarkdown)
        onStatusBanner(if (ok) "Saved Vercel + Supabase Deploy Guide (.md)." else "Could not save guide.")
      }
    }
  }

  val saveCsvLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/csv")
  ) { uri ->
    val dataset = pendingCsvDataset
    pendingCsvDataset = null
    if (uri != null && dataset != null) {
      scope.launch {
        val csv = HouseholdDataExportEngine.buildCsvContent(
          dataset = dataset,
          printSnapshot = printSnapshot,
          healthSnapshot = healthSnapshot,
          emergencySnapshot = emergencySnapshot
        )
        val ok = HouseholdDataExportEngine.writeTextToUri(context, uri, csv)
        onStatusBanner(
          if (ok) "Saved ${dataset.title} CSV (Excel-ready UTF-8)."
          else "Could not save CSV export."
        )
      }
    }
  }

  val triggerCsvSave: (DesktopCsvExportDataset) -> Unit = { dataset ->
    pendingCsvDataset = dataset
    val fileName = HouseholdDataExportEngine.suggestedFileName(dataset.fileSlug, "csv")
    runCatching {
      saveCsvLauncher.launch(fileName)
    }.onFailure {
      pendingCsvDataset = null
      val csv = HouseholdDataExportEngine.buildCsvContent(
        dataset = dataset,
        printSnapshot = printSnapshot,
        healthSnapshot = healthSnapshot,
        emergencySnapshot = emergencySnapshot
      )
      HouseholdDataExportEngine.shareTextFile(
        context = context,
        fileName = fileName,
        mimeType = "text/csv",
        content = csv,
        chooserTitle = "Export ${dataset.title} CSV"
      )
    }
  }

  val copyText: (String, String) -> Unit = { label, text ->
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    onStatusBanner("Copied $label to clipboard.")
  }

  val heroCard: @Composable () -> Unit = {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.linearGradient(
              colors = listOf(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF0F766E))
            )
          )
          .padding(18.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = Color.White.copy(alpha = 0.16f),
              modifier = Modifier.size(42.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  Icons.Default.Language,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(22.dp)
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "STANDALONE BROWSER WEB APP & SUPABASE",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = Color(0xFFA5F3FC),
                  fontWeight = FontWeight.ExtraBold
                )
              )
              Text(
                text = "Run FamilyOS in Any Laptop Browser",
                style = MaterialTheme.typography.titleMedium.copy(
                  color = Color.White,
                  fontWeight = FontWeight.ExtraBold
                )
              )
            }
          }

          Text(
            text = "Open FamilyOS immediately in Chrome or Edge on your laptop via the built-in Wi-Fi Web Server, or migrate your entire database to Supabase and host the permanent Vercel web app URL.",
            style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.88f))
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            WebHubStatusPill(
              if (localWebServerState.isRunning) "Wi-Fi Server: LIVE" else "Wi-Fi Server: Off"
            )
            WebHubStatusPill(
              if (supabaseState.verification?.isFullyHealthy == true) {
                "DB Verified: 34 Tables"
              } else if (supabaseState.isSignedIn && supabaseState.householdId.isNotBlank()) {
                "Primary DB: Supabase"
              } else if (supabaseState.isConfigured) {
                "Supabase: Ready"
              } else {
                "Supabase: Needs Secrets"
              }
            )
            WebHubStatusPill(
              if (supabaseState.realtimeEventCount > 0) {
                "Realtime: ${supabaseState.realtimeStatus.label} (${supabaseState.realtimeEventCount})"
              } else {
                "Realtime: ${supabaseState.realtimeStatus.label}"
              }
            )
            WebHubStatusPill("8 Sync Domains + Photos")
            WebHubStatusPill("${metrics.screenWidthDp} × ${metrics.screenHeightDp} dp")
          }
        }
      }
    }
  }

  val localWebServerCard: @Composable () -> Unit = {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Icon(
            Icons.Default.Wifi,
            contentDescription = null,
            tint = if (localWebServerState.isRunning) Color(0xFF059669) else MaterialTheme.colorScheme.primary
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "INSTANT BROWSER URL • SAME WI-FI",
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold
              )
            )
            Text(
              text = "Built-in Local Wi-Fi Web App Server",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
          }
        }

        Text(
          text = "Start the built-in web server to get a live browser URL for Chrome or Edge right now—covering Dashboard, Kitchen, Chores, Finance, Health & Medicine, Roles & Parenting, and CSV downloads.",
          style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )

        if (localWebServerState.isRunning) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF059669).copy(alpha = 0.10f),
            border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.35f))
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = "OPEN THIS URL IN CHROME OR EDGE:",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.ExtraBold,
                  color = Color(0xFF047857)
                )
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
              ) {
                Text(
                  text = localWebServerState.url,
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold
                  ),
                  modifier = Modifier.weight(1f)
                )
                IconButton(
                  onClick = { copyText("Web App URL", localWebServerState.url) },
                  modifier = Modifier.testTag("btn_copy_local_web_url")
                ) {
                  Icon(Icons.Default.ContentCopy, contentDescription = "Copy browser URL")
                }
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                  text = "Access PIN: ${localWebServerState.accessPin}",
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold
                  ),
                  modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                  onClick = onRegenerateLocalWebPin,
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_rotate_local_web_pin")
                ) {
                  Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("New PIN")
                }
              }

              Text(
                text = "Active browsers: ${localWebServerState.activeSessionsCount} • ${localWebServerState.lastActivityLabel}",
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            }
          }
        }

        if (!localWebServerState.errorMessage.isNullOrBlank()) {
          Text(
            text = localWebServerState.errorMessage,
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.error)
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          if (!localWebServerState.isRunning) {
            Button(
              onClick = onStartLocalWebServer,
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_start_local_web_server")
            ) {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Start Browser Web Server")
            }
          } else {
            Button(
              onClick = onStopLocalWebServer,
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_stop_local_web_server")
            ) {
              Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Stop Server")
            }
            OutlinedButton(
              onClick = { copyText("Web App URL", localWebServerState.url) },
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_copy_local_web_url_secondary")
            ) {
              Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Copy URL")
            }
          }
        }
      }
    }
  }

  val supabaseConsoleCard: @Composable () -> Unit = {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Icon(
            imageVector = if (supabaseState.isSignedIn) Icons.Default.CloudDone else Icons.Default.Storage,
            contentDescription = null,
            tint = if (supabaseState.isSignedIn) Color(0xFF059669) else MaterialTheme.colorScheme.primary
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "PERMANENT CLOUD DATABASE • POSTGRESQL + RLS",
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold
              )
            )
            Text(
              text = "Supabase Cloud & Full Database Migration",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
          }
        }

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Text(
              text = supabaseState.syncStatusMessage,
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
            )
            if (supabaseState.householdId.isNotBlank()) {
              Text(
                text = "Household: ${supabaseState.householdName} • Invite Code: ${supabaseState.inviteCode}",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = FontFamily.Monospace,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              )
            }
            if (!supabaseState.isConfigured) {
              Text(
                text = "Set SUPABASE_URL and SUPABASE_ANON_KEY in the AI Studio Secrets panel, then rebuild to unlock live Supabase sign-in & migration.",
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            }
          }
        }

        if (!supabaseState.errorMessage.isNullOrBlank()) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = supabaseState.errorMessage,
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onErrorContainer)
              )
            }
          }
        }

        if (supabaseState.isConfigured && !supabaseState.isSignedIn) {
          SupabaseGoogleSignInButton(
            enabled = !supabaseState.isLoading,
            onGoogleIdToken = onSupabaseGoogleIdToken,
            onStatusBanner = onStatusBanner
          )
          OutlinedTextField(
            value = emailInput,
            onValueChange = { emailInput = it },
            label = { Text("Supabase Email") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_supabase_email")
          )
          OutlinedTextField(
            value = passwordInput,
            onValueChange = { passwordInput = it },
            label = { Text("Password (min 6 chars)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_supabase_password")
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Button(
              onClick = { onSupabaseSignIn(emailInput, passwordInput) },
              enabled = !supabaseState.isLoading,
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_supabase_sign_in")
            ) {
              Text("Sign In")
            }
            OutlinedButton(
              onClick = { onSupabaseSignUp(emailInput, passwordInput) },
              enabled = !supabaseState.isLoading,
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_supabase_sign_up")
            ) {
              Text("Create Account")
            }
          }
        } else if (supabaseState.isSignedIn) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Signed in: ${supabaseState.userEmail}",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              modifier = Modifier.weight(1f)
            )
            OutlinedButton(
              onClick = onSupabaseSignOut,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_supabase_sign_out")
            ) {
              Text("Sign Out")
            }
          }

          if (supabaseState.availableHouseholds.isNotEmpty()) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              supabaseState.availableHouseholds.forEach { rec ->
                FilterChip(
                  selected = rec.id == supabaseState.householdId,
                  onClick = { onSelectSupabaseHousehold(rec) },
                  label = { Text("${rec.name} (${rec.inviteCode})") }
                )
              }
            }
          }

          if (supabaseState.householdId.isBlank()) {
            OutlinedTextField(
              value = newHouseholdInput,
              onValueChange = { newHouseholdInput = it },
              label = { Text("New Household Name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )
            Button(
              onClick = { onCreateSupabaseHousehold(newHouseholdInput) },
              enabled = !supabaseState.isLoading,
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("btn_supabase_create_household")
            ) {
              Text("Create Supabase Household")
            }

            HorizontalDivider()

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              OutlinedTextField(
                value = joinCodeInput,
                onValueChange = { joinCodeInput = it.uppercase() },
                label = { Text("Invite Code") },
                singleLine = true,
                modifier = Modifier.weight(1f)
              )
              FilledTonalButton(
                onClick = { onJoinSupabaseHousehold(joinCodeInput) },
                enabled = !supabaseState.isLoading,
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("btn_supabase_join_household")
              ) {
                Text("Join")
              }
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Button(
                onClick = onMigrateToSupabase,
                enabled = !supabaseState.isMigrating && !supabaseState.isLoading,
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("btn_migrate_entire_household_supabase")
              ) {
                if (supabaseState.isMigrating) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                  )
                } else {
                  Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sync All 8 Spaces", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }

              OutlinedButton(
                onClick = onPullFromSupabase,
                enabled = !supabaseState.isMigrating && !supabaseState.isLoading,
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("btn_pull_from_supabase")
              ) {
                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pull Latest", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }

        HorizontalDivider()
        Text(
          text = "Full 8-Domain Primary Sync (34 Tables)",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
        )
        supabaseState.migrationSteps.forEach { step ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            when (step.status) {
              SupabaseMigrationStatus.DONE -> Icon(
                Icons.Default.CheckCircle,
                contentDescription = "Synced",
                tint = Color(0xFF059669),
                modifier = Modifier.size(18.dp)
              )
              SupabaseMigrationStatus.SYNCING -> CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp
              )
              SupabaseMigrationStatus.ERROR -> Icon(
                Icons.Default.ErrorOutline,
                contentDescription = "Error",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
              )
              SupabaseMigrationStatus.IDLE -> Icon(
                Icons.Default.Storage,
                contentDescription = "Pending",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = step.label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
              )
              if (step.detail.isNotBlank()) {
                Text(
                  text = step.detail,
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = if (step.status == SupabaseMigrationStatus.ERROR) {
                      MaterialTheme.colorScheme.error
                    } else {
                      MaterialTheme.colorScheme.onSurfaceVariant
                    }
                  )
                )
              }
            }
          }
        }
      }
    }
  }

  val vercelAndSqlCard: @Composable () -> Unit = {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "SUPABASE SQL SCHEMA & SETUP GUIDE",
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold
              )
            )
            Text(
              text = "PostgreSQL Schema & Browser Access Guide",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
          }
        }

        Text(
          text = "Your project includes /supabase/schema.sql and versioned /supabase/migrations/ (PostgreSQL + Zero-Trust RLS + Realtime + Private Storage) alongside the built-in Local Wi-Fi Browser Web Server for instant desktop access.",
          style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = { copyText("Supabase SQL Schema", SupabaseSchemaSqlProvider.fullSchemaSql) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_copy_supabase_sql")
          ) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Copy SQL Schema")
          }

          FilledTonalButton(
            onClick = {
              val name = HouseholdDataExportEngine.suggestedFileName("supabase_schema", "sql")
              runCatching { saveSqlLauncher.launch(name) }.onFailure {
                HouseholdDataExportEngine.shareTextFile(
                  context = context,
                  fileName = name,
                  mimeType = "text/plain",
                  content = SupabaseSchemaSqlProvider.fullSchemaSql,
                  chooserTitle = "Save Supabase SQL Schema"
                )
              }
            },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_save_supabase_sql")
          ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save schema.sql")
          }

          OutlinedButton(
            onClick = {
              val name = HouseholdDataExportEngine.suggestedFileName("supabase_setup_guide", "md")
              runCatching { saveGuideLauncher.launch(name) }.onFailure {
                HouseholdDataExportEngine.shareTextFile(
                  context = context,
                  fileName = name,
                  mimeType = "text/markdown",
                  content = deployGuideMarkdown,
                  chooserTitle = "Share Supabase Setup Guide"
                )
              }
            },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_save_vercel_guide")
          ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Setup Guide (.md)")
          }
        }
      }
    }
  }

  val desktopControlsCard: @Composable () -> Unit = {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(
            text = "Display, Shortcuts & Print Controls",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
          )
        }

        DesktopSettingSwitchRow(
          title = "Compact Desktop Density",
          subtitle = "Fit more columns and tighter card spacing on wide screens.",
          checked = appSettings.desktopCompactDensity,
          onCheckedChange = onToggleCompactDensity,
          testTag = "switch_desktop_compact_density"
        )
        HorizontalDivider()
        DesktopSettingSwitchRow(
          title = "Show Keyboard Shortcut Hints",
          subtitle = "Display Ctrl+K and shortcut keycap badges in the top bar.",
          checked = appSettings.showKeyboardShortcutHints,
          onCheckedChange = onToggleShortcutHints,
          testTag = "switch_desktop_shortcut_hints"
        )
        HorizontalDivider()
        DesktopSettingSwitchRow(
          title = "Compact Sidebar Rail",
          subtitle = "Collapse the left sidebar to a 76dp icon rail for wider workspaces.",
          checked = appSettings.sidebarCompactRailMode,
          onCheckedChange = onToggleCompactRail,
          testTag = "switch_desktop_compact_rail"
        )

        HorizontalDivider()

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          FilledTonalButton(
            onClick = onOpenCommandPalette,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_laptop_open_command_palette")
          ) {
            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Quick Search")
            Spacer(modifier = Modifier.width(6.dp))
            DesktopKeycapBadge("Ctrl+K")
          }

          OutlinedButton(
            onClick = onOpenKeyboardShortcuts,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_laptop_open_shortcuts")
          ) {
            Icon(Icons.Default.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Shortcuts")
          }

          OutlinedButton(
            onClick = onOpenPrintCenter,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_laptop_open_print_center")
          ) {
            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Print & PDF")
          }
        }
      }
    }
  }

  val csvExportsCard: @Composable () -> Unit = {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(Icons.Default.TableChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Excel-Ready CSV Spreadsheets",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = "UTF-8 BOM formatted for Microsoft Excel & Google Sheets. Zero storage permissions needed.",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        }

        DesktopCsvExportDataset.entries.forEach { dataset ->
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .desktopHoverSurface(
                shape = RoundedCornerShape(12.dp),
                onClick = { triggerCsvSave(dataset) }
              )
              .testTag("btn_laptop_csv_${dataset.fileSlug}"),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Icon(
                Icons.Default.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = dataset.title,
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                  text = dataset.subtitle,
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis
                )
              }
              IconButton(
                onClick = { triggerCsvSave(dataset) },
                modifier = Modifier.testTag("icon_save_csv_${dataset.fileSlug}")
              ) {
                Icon(Icons.Default.Download, contentDescription = "Save ${dataset.title} CSV")
              }
            }
          }
        }
      }
    }
  }

  val familyDistributionCard: @Composable () -> Unit = {
    FamilyAppDistributionCard(
      householdName = householdName,
      supabaseState = supabaseState,
      localWebServerState = localWebServerState,
      onShareApk = onShareApk,
      onStartWifiServer = onStartLocalWebServer,
      onStopWifiServer = onStopLocalWebServer,
      onRegenerateWifiPin = onRegenerateLocalWebPin,
      onSyncPhotosNow = onSyncFamilyPhotosNow,
      onCopyText = copyText
    )
  }

  val leftPaneContent: @Composable () -> Unit = {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      item(key = "hero") { heroCard() }
      item(key = "family_distribution") { familyDistributionCard() }
      item(key = "wifi_server") { localWebServerCard() }
      item(key = "controls") { desktopControlsCard() }
    }
  }

  val rightPaneContent: @Composable () -> Unit = {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      item(key = "supabase_console") { supabaseConsoleCard() }
      item(key = "supabase_verifier") {
        SupabaseLiveVerifierCard(
          supabaseState = supabaseState,
          onRunVerification = onVerifySupabaseDeployment
        )
      }
      item(key = "supabase_photos") {
        SupabasePrivatePhotoStorageCard(
          supabaseState = supabaseState,
          onUploadPhoto = onUploadHouseholdPhoto
        )
      }
      item(key = "vercel_sql") { vercelAndSqlCard() }
      item(key = "csv_exports") { csvExportsCard() }
    }
  }

  Scaffold(
    modifier = modifier
      .fillMaxSize()
      .testTag("web_app_supabase_hub_screen"),
    topBar = {
      TopAppBar(
        windowInsets = WindowInsets.statusBars.union(WindowInsets.captionBar),
        title = {
          Column {
            Text(
              text = "Web App & Supabase",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = householdName.ifBlank { "FamilyOS Standalone Browser & Cloud" },
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("btn_laptop_hub_back")
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(
            onClick = onOpenKeyboardShortcuts,
            modifier = Modifier.testTag("btn_laptop_topbar_shortcuts")
          ) {
            Icon(Icons.Default.Keyboard, contentDescription = "Keyboard shortcuts")
          }
          IconButton(
            onClick = onOpenPrintCenter,
            modifier = Modifier.testTag("btn_laptop_topbar_print")
          ) {
            Icon(Icons.Default.Print, contentDescription = "Print and Export Center")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    }
  ) { innerPadding ->
    AdaptiveSplitPaneLayout(
      masterWeight = 0.46f,
      detailWeight = 0.54f,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      masterPane = leftPaneContent,
      detailPane = rightPaneContent,
      singlePaneContent = {
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.TopCenter
        ) {
          LazyColumn(
            modifier = Modifier
              .fillMaxSize()
              .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            item(key = "sp_hero") { heroCard() }
            item(key = "sp_family_distribution") { familyDistributionCard() }
            item(key = "sp_supabase") { supabaseConsoleCard() }
            item(key = "sp_verifier") {
              SupabaseLiveVerifierCard(
                supabaseState = supabaseState,
                onRunVerification = onVerifySupabaseDeployment
              )
            }
            item(key = "sp_photos") {
              SupabasePrivatePhotoStorageCard(
                supabaseState = supabaseState,
                onUploadPhoto = onUploadHouseholdPhoto
              )
            }
            item(key = "sp_wifi_server") { localWebServerCard() }
            item(key = "sp_vercel") { vercelAndSqlCard() }
            item(key = "sp_controls") { desktopControlsCard() }
            item(key = "sp_csv") { csvExportsCard() }
          }
        }
      }
    )
  }
}

@Composable
private fun WebHubStatusPill(label: String) {
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = Color.White.copy(alpha = 0.16f)
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        color = Color.White,
        fontWeight = FontWeight.Bold
      ),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
    )
  }
}

@Composable
private fun DesktopSettingSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 48.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag)
    )
  }
}
