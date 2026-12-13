package com.example.familyos.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familyos.ui.screens.LaptopDesktopHubScreen

@Composable
fun FamilyOSLaptopHubHost(
  viewModel: MainViewModel,
  onOpenCommandPalette: () -> Unit,
  onOpenKeyboardShortcuts: () -> Unit,
  onOpenPrintCenter: () -> Unit,
  onOpenSyncCenter: () -> Unit,
  onBack: () -> Unit
) {
  val householdName by viewModel.householdName.collectAsStateWithLifecycle()
  val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
  val healthSnapshot by viewModel.healthMedicineSnapshot.collectAsStateWithLifecycle()
  val emergencySnapshot by viewModel.emergencySnapshot.collectAsStateWithLifecycle()
  val supabaseState by viewModel.supabaseCloudState.collectAsStateWithLifecycle()
  val localWebServerState by viewModel.localWebServerState.collectAsStateWithLifecycle()

  val printSnapshot = remember(householdName, healthSnapshot, emergencySnapshot) {
    viewModel.buildHouseholdPrintSnapshot()
  }

  LaptopDesktopHubScreen(
    householdName = householdName,
    supabaseState = supabaseState,
    localWebServerState = localWebServerState,
    appSettings = appSettings,
    printSnapshot = printSnapshot,
    healthSnapshot = healthSnapshot,
    emergencySnapshot = emergencySnapshot,
    onStartLocalWebServer = { viewModel.supabaseWebDelegate.startLocalWebServer() },
    onStopLocalWebServer = { viewModel.supabaseWebDelegate.stopLocalWebServer() },
    onRegenerateLocalWebPin = { viewModel.supabaseWebDelegate.regenerateLocalWebPin() },
    onSupabaseSignIn = { email, pass -> viewModel.supabaseWebDelegate.signIn(email, pass) },
    onSupabaseSignUp = { email, pass -> viewModel.supabaseWebDelegate.signUp(email, pass) },
    onSupabaseGoogleIdToken = { idToken -> viewModel.supabaseWebDelegate.signInWithGoogleIdToken(idToken) },
    onSupabaseSignOut = { viewModel.supabaseWebDelegate.signOut() },
    onCreateSupabaseHousehold = { name -> viewModel.supabaseWebDelegate.createSupabaseHousehold(name) },
    onJoinSupabaseHousehold = { code -> viewModel.supabaseWebDelegate.joinSupabaseHousehold(code) },
    onSelectSupabaseHousehold = { rec -> viewModel.supabaseWebDelegate.selectSupabaseHousehold(rec) },
    onVerifySupabaseDeployment = { viewModel.supabaseWebDelegate.runDeploymentVerification(silent = false) },
    onUploadHouseholdPhoto = { uri, spaceTag -> viewModel.supabaseWebDelegate.uploadHouseholdPhoto(uri, spaceTag) },
    onMigrateToSupabase = { viewModel.supabaseWebDelegate.migrateEntireHouseholdToSupabase() },
    onPullFromSupabase = { viewModel.supabaseWebDelegate.pullFromSupabase() },
    onShareApk = { viewModel.supabaseWebDelegate.shareInstalledApk() },
    onSyncFamilyPhotosNow = { viewModel.supabaseWebDelegate.syncFamilyPhotosNow() },
    onClearPendingJoinCode = { viewModel.supabaseWebDelegate.clearPendingJoinInviteCode() },
    onToggleCompactDensity = { viewModel.setDesktopCompactDensity(it) },
    onToggleShortcutHints = { viewModel.setShowKeyboardShortcutHints(it) },
    onToggleCompactRail = { viewModel.setSidebarCompactRailMode(it) },
    onOpenCommandPalette = onOpenCommandPalette,
    onOpenKeyboardShortcuts = onOpenKeyboardShortcuts,
    onOpenPrintCenter = onOpenPrintCenter,
    onStatusBanner = { msg -> viewModel.showBanner(msg) },
    onBack = onBack
  )
}
