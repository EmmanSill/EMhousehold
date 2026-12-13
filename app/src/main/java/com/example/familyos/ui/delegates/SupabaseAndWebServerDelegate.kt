package com.example.familyos.ui.delegates

import android.app.Application
import android.net.Uri
import com.example.familyos.data.remote.SupabaseAuthSession
import com.example.familyos.data.remote.SupabaseCloudClient
import com.example.familyos.data.remote.SupabaseDomainSyncMapper
import com.example.familyos.data.remote.SupabaseMediaSyncManager
import com.example.familyos.data.remote.SupabaseRealtimeManager
import com.example.familyos.data.remote.SupabaseSessionStore
import com.example.familyos.data.sync.SupabaseSyncEngine
import com.example.familyos.domain.DesktopCsvExportDataset
import com.example.familyos.domain.FamilyApkShareManager
import com.example.familyos.domain.FamilyOSLocalWebServer
import com.example.familyos.domain.HouseholdDataExportEngine
import com.example.familyos.domain.LocalWebServerBridge
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.DoseLogStatus
import com.example.familyos.model.EmergencyReadinessSnapshot
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HealthMedicineSnapshot
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdPrintDataSnapshot
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.LocalWebServerState
import com.example.familyos.model.MedicationFrequency
import com.example.familyos.model.MedicationItemKind
import com.example.familyos.model.MedicationReminderSchedule
import com.example.familyos.model.MedicineCabinetCategory
import com.example.familyos.model.MedicineCabinetItem
import com.example.familyos.model.RolesAndParentingSnapshot
import com.example.familyos.model.SupabaseCloudState
import com.example.familyos.model.SupabaseDeploymentVerification
import com.example.familyos.model.SupabaseHouseholdRecord
import com.example.familyos.model.SupabaseMigrationStatus
import com.example.familyos.model.SupabaseStorageMediaItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Primary Supabase Cloud Database & Storage Coordinator:
 * 1) Email/Password + Google Sign-In (Credential Manager ID Token) -> Supabase Auth
 * 2) Live Deployment Verification RPC (`verify_familyos_deployment`)
 * 3) Full 8-domain normalized PostgreSQL cutover sync & pull (all 34 tables)
 * 4) Private `household-media` photo uploads & signed URLs
 * 5) Built-in Instant Local Wi-Fi Browser Web App Server ([FamilyOSLocalWebServer])
 */
class SupabaseAndWebServerDelegate(
  private val application: Application,
  private val scope: CoroutineScope,
  private val printSnapshotProvider: () -> HouseholdPrintDataSnapshot,
  private val healthSnapshotProvider: () -> HealthMedicineSnapshot,
  private val rolesSnapshotProvider: () -> RolesAndParentingSnapshot,
  private val emergencySnapshotProvider: () -> EmergencyReadinessSnapshot,
  private val activeMemberNameProvider: () -> String,
  private val onSaveGroceryItem: (GroceryItem) -> Unit,
  private val onToggleGroceryItem: (String) -> Unit,
  private val onSaveChore: (HouseholdChore) -> Unit,
  private val onCompleteChoreById: (String) -> Unit,
  private val onToggleRecurringBillById: (String) -> Unit,
  private val onLogHealthDoseById: (String, DoseLogStatus) -> Unit,
  private val onSaveHealthSchedule: (MedicationReminderSchedule) -> Unit,
  private val onSaveMedicineCabinetItem: (MedicineCabinetItem) -> Unit,
  private val onAdjustCabinetById: (String, Int) -> Unit,
  private val onTogglePreBirthItemById: (String) -> Unit,
  private val onStatusBanner: (String) -> Unit,
  private val onSupabaseHouseholdActivated: (householdId: String, householdName: String, inviteCode: String) -> Unit = { _, _, _ -> },
  private val onSupabaseSignedOut: () -> Unit = {}
) {
  companion object {
    private const val MAX_UPLOAD_BYTES = 5 * 1024 * 1024
  }

  private val sessionStore = SupabaseSessionStore.getInstance(application)
  private val realtimeManager = SupabaseRealtimeManager.getInstance(application)
  private val mediaSyncManager = SupabaseMediaSyncManager.getInstance(application)
  private val syncEngine = SupabaseSyncEngine(application)
  private val client = SupabaseCloudClient()

  private val initialSession = sessionStore.currentSnapshot()

  private val _supabaseState = MutableStateFlow(
    SupabaseCloudState(
      isPrimaryDatabaseActive = true,
      isConfigured = client.isConfigured(),
      isSignedIn = initialSession.isSignedIn,
      authProviderLabel = initialSession.authProviderLabel,
      userEmail = initialSession.userEmail,
      userId = initialSession.userId,
      householdId = initialSession.householdId,
      householdName = initialSession.householdName,
      inviteCode = initialSession.inviteCode,
      realtimeStatus = realtimeManager.status.value,
      realtimeEventCount = realtimeManager.eventCount.value,
      syncStatusMessage = when {
        !client.isConfigured() -> "Add SUPABASE_URL & SUPABASE_ANON_KEY in AI Studio Secrets"
        initialSession.hasActiveHousehold -> "Primary Database: Supabase PostgreSQL Connected"
        initialSession.isSignedIn -> "Signed in — create or join a household to sync"
        else -> "Sign in with Google or Email to activate Supabase Primary Sync"
      }
    )
  )
  val supabaseState: StateFlow<SupabaseCloudState> = _supabaseState.asStateFlow()

  val isPrimarySupabaseConnected: Boolean
    get() = sessionStore.isReadyForSync(client)

  private val localWebServer = FamilyOSLocalWebServer(
    bridge = object : LocalWebServerBridge {
      override fun householdTitle(): String = printSnapshotProvider().householdName
      override fun buildLiveSnapshotJson(): JSONObject = buildBrowserSnapshotJson()
      override fun buildCsvExport(datasetName: String): String {
        val dataset = runCatching { DesktopCsvExportDataset.valueOf(datasetName) }
          .getOrDefault(DesktopCsvExportDataset.FULL_HOUSEHOLD_SUMMARY)
        return HouseholdDataExportEngine.buildCsvContent(
          dataset = dataset,
          printSnapshot = printSnapshotProvider(),
          healthSnapshot = healthSnapshotProvider(),
          emergencySnapshot = emergencySnapshotProvider()
        )
      }
      override fun addGroceryItem(name: String, quantity: Double, unit: String) {
        onSaveGroceryItem(
          GroceryItem(
            id = "groc_web_${UUID.randomUUID().toString().take(8)}",
            name = name,
            category = InventoryCategory.PANTRY,
            quantity = quantity,
            unit = unit,
            isManual = true,
            addedByMemberName = activeMemberNameProvider()
          )
        )
      }
      override fun toggleGroceryItem(id: String) = onToggleGroceryItem(id)
      override fun addChore(title: String, assignee: String, points: Int) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        onSaveChore(
          HouseholdChore(
            id = "chore_web_${UUID.randomUUID().toString().take(8)}",
            title = title,
            assignedMemberName = assignee.ifBlank { activeMemberNameProvider() },
            points = points,
            dueDateString = today
          )
        )
      }
      override fun completeChore(id: String) = onCompleteChoreById(id)
      override fun toggleBillPaid(id: String) = onToggleRecurringBillById(id)
      override fun logHealthDose(scheduleId: String, status: String) {
        val parsed = if (status.equals("SKIPPED", ignoreCase = true)) DoseLogStatus.SKIPPED else DoseLogStatus.TAKEN
        onLogHealthDoseById(scheduleId, parsed)
      }
      override fun adjustMedicineCabinet(id: String, delta: Int) = onAdjustCabinetById(id, delta)
      override fun togglePreBirthItem(id: String) = onTogglePreBirthItemById(id)
      override fun activeInviteCode(): String = _supabaseState.value.inviteCode
      override fun installedApkFile(): java.io.File? =
        com.example.familyos.domain.FamilyApkShareManager.inspectInstalledApk(application).sourceFile
      override fun appVersionLabel(): String =
        com.example.familyos.domain.FamilyApkShareManager.inspectInstalledApk(application).versionName
    }
  )

  val localWebServerState: StateFlow<LocalWebServerState> = localWebServer.state

  init {
    scope.launch {
      realtimeManager.status.collect { rtStatus ->
        _supabaseState.update { it.copy(realtimeStatus = rtStatus) }
      }
    }
    scope.launch {
      realtimeManager.eventCount.collect { count ->
        _supabaseState.update { it.copy(realtimeEventCount = count) }
      }
    }
    scope.launch {
      mediaSyncManager.stats.collect { photoStats ->
        _supabaseState.update {
          it.copy(
            photosUploadedCount = photoStats.uploadedCount,
            photosCachedCount = photoStats.cachedCount,
            isSyncingPhotos = photoStats.isSyncing
          )
        }
      }
    }
    if (client.isConfigured() && initialSession.isSignedIn) {
      if (initialSession.householdId.isNotBlank()) {
        realtimeManager.connectForHousehold(initialSession.householdId)
      }
      refreshHouseholds()
      runDeploymentVerification(silent = true)
    }
  }

  // ---------------------------------------------------------------------------
  // Local Wi-Fi Browser Web App Server Controls
  // ---------------------------------------------------------------------------

  fun startLocalWebServer() {
    localWebServer.start()
    val state = localWebServer.state.value
    if (state.isRunning) {
      onStatusBanner("Browser Web Server live at ${state.url}")
    } else if (!state.errorMessage.isNullOrBlank()) {
      onStatusBanner(state.errorMessage)
    }
  }

  fun stopLocalWebServer() {
    localWebServer.stop()
    onStatusBanner("Local Browser Web Server stopped.")
  }

  fun regenerateLocalWebPin() {
    localWebServer.regeneratePin()
    onStatusBanner("Generated a fresh 6-digit Browser Access PIN.")
  }

  // ---------------------------------------------------------------------------
  // Private Family APK Distribution & Automatic Photo Sync
  // ---------------------------------------------------------------------------

  fun setPendingJoinInviteCode(code: String) {
    val clean = code.trim().uppercase(Locale.US).filter { it.isLetterOrDigit() }.take(12)
    _supabaseState.update { it.copy(pendingJoinInviteCode = clean) }
  }

  fun clearPendingJoinInviteCode() {
    _supabaseState.update { it.copy(pendingJoinInviteCode = "") }
  }

  fun shareInstalledApk() {
    scope.launch {
      _supabaseState.update { it.copy(isPreparingApkShare = true, errorMessage = null) }
      FamilyApkShareManager.prepareShareableApkFile(application)
        .onSuccess { apkFile ->
          val launched = withContext(Dispatchers.Main) {
            FamilyApkShareManager.launchApkShareSheet(
              context = application,
              apkFile = apkFile,
              householdName = _supabaseState.value.householdName.ifBlank { printSnapshotProvider().householdName },
              inviteCode = _supabaseState.value.inviteCode
            )
          }
          _supabaseState.update { it.copy(isPreparingApkShare = false) }
          launched.onSuccess {
            onStatusBanner("Opened Share Sheet to send FamilyOS APK (${apkFile.name})")
          }.onFailure { err ->
            _supabaseState.update {
              it.copy(errorMessage = err.message ?: "Could not open Share Sheet for FamilyOS APK.")
            }
          }
        }
        .onFailure { err ->
          _supabaseState.update {
            it.copy(
              isPreparingApkShare = false,
              errorMessage = err.message ?: "Could not prepare FamilyOS APK for sharing."
            )
          }
        }
    }
  }

  fun syncFamilyPhotosNow() {
    scope.launch {
      val token = ensureValidToken()
      val householdId = _supabaseState.value.householdId
      val userId = _supabaseState.value.userId
      if (token.isNullOrBlank() || householdId.isBlank()) {
        _supabaseState.update { it.copy(errorMessage = "Sign in and join a household to sync family photos.") }
        return@launch
      }
      _supabaseState.update { it.copy(isSyncingPhotos = true, errorMessage = null) }
      suspendRunCatching {
        syncEngine.pushAllDomainMirrors(token, householdId, userId).getOrThrow()
        val pull = syncEngine.pullAllFromSupabase(householdId)
        if (!pull.errorMessage.isNullOrBlank()) {
          error(pull.errorMessage)
        }
        pull.pulledCount
      }.onSuccess { pulledCount ->
        val stamp = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())
        val stats = mediaSyncManager.stats.value
        _supabaseState.update {
          it.copy(
            isSyncingPhotos = false,
            lastSyncedAtLabel = stamp,
            photosUploadedCount = stats.uploadedCount,
            photosCachedCount = stats.cachedCount,
            syncStatusMessage = "Synced family data & photos (${stats.uploadedCount} uploaded, ${stats.cachedCount} cached)"
          )
        }
        onStatusBanner("Synced $pulledCount records & family photos across devices!")
      }.onFailure { err ->
        _supabaseState.update {
          it.copy(isSyncingPhotos = false, errorMessage = err.message ?: "Photo sync failed.")
        }
      }
    }
  }

  // ---------------------------------------------------------------------------
  // Supabase Auth (Email/Password + Google Sign-In ID Token)
  // ---------------------------------------------------------------------------

  fun signIn(email: String, password: String) {
    if (email.isBlank() || password.length < 6) {
      _supabaseState.update { it.copy(errorMessage = "Enter a valid email and 6+ character password.") }
      return
    }
    scope.launch {
      _supabaseState.update { it.copy(isLoading = true, errorMessage = null) }
      client.signInWithPassword(email, password)
        .onSuccess { session -> handleSignedInSession(session, "Email") }
        .onFailure { err ->
          _supabaseState.update { it.copy(isLoading = false, errorMessage = err.message ?: "Sign-in failed") }
        }
    }
  }

  fun signUp(email: String, password: String) {
    if (email.isBlank() || password.length < 6) {
      _supabaseState.update { it.copy(errorMessage = "Enter a valid email and password (min 6 characters).") }
      return
    }
    scope.launch {
      _supabaseState.update { it.copy(isLoading = true, errorMessage = null) }
      client.signUp(email, password)
        .onSuccess { session -> handleSignedInSession(session, "Email") }
        .onFailure { err ->
          _supabaseState.update { it.copy(isLoading = false, errorMessage = err.message ?: "Sign-up failed") }
        }
    }
  }

  fun signInWithGoogleIdToken(idToken: String) {
    if (idToken.isBlank()) {
      _supabaseState.update { it.copy(errorMessage = "Google Sign-In did not return an ID token.") }
      return
    }
    scope.launch {
      _supabaseState.update { it.copy(isLoading = true, errorMessage = null) }
      client.signInWithGoogleIdToken(idToken)
        .onSuccess { session -> handleSignedInSession(session, "Google") }
        .onFailure { err ->
          _supabaseState.update {
            it.copy(
              isLoading = false,
              errorMessage = err.message
                ?: "Google Sign-In failed. Ensure Google provider is enabled in Supabase Auth."
            )
          }
        }
    }
  }

  private fun handleSignedInSession(session: SupabaseAuthSession, providerLabel: String) {
    saveSession(session, providerLabel)
    _supabaseState.update {
      it.copy(
        isLoading = false,
        isSignedIn = true,
        authProviderLabel = providerLabel,
        userEmail = session.email,
        userId = session.userId,
        syncStatusMessage = "Signed in via $providerLabel (${session.email})"
      )
    }
    onStatusBanner("Signed in to Supabase via $providerLabel (${session.email})")
    refreshHouseholds()
    runDeploymentVerification(silent = true)
  }

  fun signOut() {
    realtimeManager.disconnect()
    sessionStore.clearSession()
    _supabaseState.value = SupabaseCloudState(
      isPrimaryDatabaseActive = true,
      isConfigured = client.isConfigured(),
      isSignedIn = false,
      syncStatusMessage = "Signed out of Supabase"
    )
    onSupabaseSignedOut()
    onStatusBanner("Signed out of Supabase.")
  }

  // ---------------------------------------------------------------------------
  // Households & Live Deployment Verifier RPC
  // ---------------------------------------------------------------------------

  fun runDeploymentVerification(silent: Boolean = false) {
    scope.launch {
      val token = ensureValidToken()
      if (token.isNullOrBlank()) {
        if (!silent) {
          _supabaseState.update { it.copy(errorMessage = "Sign in to Supabase before running live verification.") }
        }
        return@launch
      }
      _supabaseState.update { it.copy(isVerifying = true, errorMessage = if (silent) it.errorMessage else null) }
      client.verifyDeployment(token)
        .onSuccess { report ->
          _supabaseState.update { st ->
            st.copy(
              isVerifying = false,
              verification = report,
              syncStatusMessage = if (report.isFullyHealthy) {
                "Verified: ${report.presentTables}/${report.expectedTables} tables • RLS ${report.rlsEnabledTables} • Storage Ready (${report.latencyMs} ms)"
              } else {
                "Verification found ${report.missingTables.size} missing tables — run supabase db push"
              }
            )
          }
          if (!silent) {
            onStatusBanner(
              if (report.isFullyHealthy) {
                "Supabase verified! ${report.presentTables}/${report.expectedTables} tables, RLS & Storage active."
              } else {
                "Supabase partial deployment: ${report.presentTables}/${report.expectedTables} tables ready."
              }
            )
          }
        }
        .onFailure { err ->
          val hint = if (err.message?.contains("verify_familyos_deployment", ignoreCase = true) == true ||
            err.message?.contains("404", ignoreCase = true) == true
          ) {
            "Migrations 0001–0004 not deployed yet. Run `supabase db push` or execute `supabase/schema.sql`."
          } else {
            err.message ?: "Verification failed"
          }
          _supabaseState.update {
            it.copy(
              isVerifying = false,
              verification = SupabaseDeploymentVerification(
                expectedTables = 34,
                presentTables = 0,
                verifiedAtLabel = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date()),
                errorMessage = hint
              )
            )
          }
          if (!silent) onStatusBanner(hint)
        }
    }
  }

  fun refreshHouseholds() {
    scope.launch {
      val token = ensureValidToken() ?: return@launch
      _supabaseState.update { it.copy(isLoading = true, errorMessage = null) }
      client.fetchMyHouseholds(token)
        .onSuccess { list ->
          val active = list.firstOrNull { it.id == _supabaseState.value.householdId } ?: list.firstOrNull()
          if (active != null) saveHousehold(active)
          _supabaseState.update {
            it.copy(
              isLoading = false,
              availableHouseholds = list,
              householdId = active?.id.orEmpty(),
              householdName = active?.name.orEmpty(),
              inviteCode = active?.inviteCode.orEmpty(),
              syncStatusMessage = if (active != null) "Primary DB: ${active.name}" else "Create or join a household"
            )
          }
          if (active != null) {
            activateHouseholdRealtime(active)
          }
        }
        .onFailure { err ->
          _supabaseState.update { it.copy(isLoading = false, errorMessage = err.message) }
        }
    }
  }

  fun createSupabaseHousehold(customName: String) {
    scope.launch {
      val token = ensureValidToken() ?: return@launch
      _supabaseState.update { it.copy(isLoading = true, errorMessage = null) }
      val targetName = customName.ifBlank { printSnapshotProvider().householdName.ifBlank { "FamilyOS Home" } }
      client.createHousehold(
        accessToken = token,
        name = targetName,
        displayName = activeMemberNameProvider().ifBlank { "Admin" }
      ).onSuccess { record ->
        saveHousehold(record)
        _supabaseState.update { st ->
          st.copy(
            isLoading = false,
            householdId = record.id,
            householdName = record.name,
            inviteCode = record.inviteCode,
            availableHouseholds = (st.availableHouseholds.filterNot { it.id == record.id } + record),
            syncStatusMessage = "Created '${record.name}' (Code: ${record.inviteCode})"
          )
        }
        activateHouseholdRealtime(record)
        onStatusBanner("Created Supabase household '${record.name}' (Invite: ${record.inviteCode})")
      }.onFailure { err ->
        _supabaseState.update { it.copy(isLoading = false, errorMessage = err.message) }
      }
    }
  }

  fun joinSupabaseHousehold(inviteCode: String) {
    if (inviteCode.isBlank()) {
      _supabaseState.update { it.copy(errorMessage = "Enter a household invite code.") }
      return
    }
    scope.launch {
      val token = ensureValidToken() ?: return@launch
      _supabaseState.update { it.copy(isLoading = true, errorMessage = null) }
      client.joinHouseholdByCode(
        accessToken = token,
        inviteCode = inviteCode,
        displayName = activeMemberNameProvider().ifBlank { "Member" }
      ).onSuccess { record ->
        saveHousehold(record)
        _supabaseState.update { st ->
          st.copy(
            isLoading = false,
            householdId = record.id,
            householdName = record.name,
            inviteCode = record.inviteCode,
            pendingJoinInviteCode = "",
            availableHouseholds = (st.availableHouseholds.filterNot { it.id == record.id } + record),
            syncStatusMessage = "Joined '${record.name}' — syncing all household data & photos..."
          )
        }
        activateHouseholdRealtime(record)
        onStatusBanner("Joined '${record.name}' — downloading all household data & photos...")
        pullFromSupabase()
      }.onFailure { err ->
        _supabaseState.update { it.copy(isLoading = false, errorMessage = err.message) }
      }
    }
  }

  fun selectSupabaseHousehold(record: SupabaseHouseholdRecord) {
    saveHousehold(record)
    _supabaseState.update {
      it.copy(
        householdId = record.id,
        householdName = record.name,
        inviteCode = record.inviteCode,
        syncStatusMessage = "Active primary household: ${record.name}"
      )
    }
    activateHouseholdRealtime(record)
  }

  private fun activateHouseholdRealtime(record: SupabaseHouseholdRecord) {
    if (record.id.isBlank()) return
    realtimeManager.connectForHousehold(record.id)
    onSupabaseHouseholdActivated(record.id, record.name, record.inviteCode)
  }

  // ---------------------------------------------------------------------------
  // Private Household Photo Storage (`household-media`)
  // ---------------------------------------------------------------------------

  fun uploadHouseholdPhoto(uri: Uri, spaceTag: String = "general") {
    scope.launch {
      val token = ensureValidToken()
      val householdId = _supabaseState.value.householdId
      if (token.isNullOrBlank() || householdId.isBlank()) {
        _supabaseState.update { it.copy(errorMessage = "Sign in and select a Supabase household before uploading photos.") }
        return@launch
      }
      _supabaseState.update { it.copy(isUploadingMedia = true, errorMessage = null) }
      suspendRunCatching {
        val mime = application.contentResolver.getType(uri)?.lowercase(Locale.US) ?: "image/jpeg"
        val ext = when (mime) {
          "image/png" -> "png"
          "image/webp" -> "webp"
          "image/heic" -> "heic"
          else -> "jpg"
        }
        val bytes = withContext(Dispatchers.IO) {
          application.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Could not read selected photo.")
        }
        require(bytes.size <= MAX_UPLOAD_BYTES) { "Photo exceeds the 5 MB Supabase Storage limit." }
        val fileName = "family_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$ext"
        val storagePath = client.uploadHouseholdMedia(
          accessToken = token,
          householdId = householdId,
          spaceTag = spaceTag,
          fileName = fileName,
          mimeType = mime,
          bytes = bytes
        ).getOrThrow()
        val signedUrl = client.createSignedMediaUrl(token, storagePath).getOrThrow()
        SupabaseStorageMediaItem(
          storagePath = storagePath,
          signedUrl = signedUrl,
          spaceTag = spaceTag,
          uploadedAtLabel = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())
        )
      }.onSuccess { item ->
        _supabaseState.update { st ->
          st.copy(
            isUploadingMedia = false,
            recentMediaUploads = (listOf(item) + st.recentMediaUploads).take(8),
            syncStatusMessage = "Uploaded private photo to household-media/${item.spaceTag}"
          )
        }
        onStatusBanner("Photo uploaded securely to private Supabase Storage!")
      }.onFailure { err ->
        _supabaseState.update {
          it.copy(isUploadingMedia = false, errorMessage = err.message ?: "Photo upload failed")
        }
      }
    }
  }

  // ---------------------------------------------------------------------------
  // Full 8-Domain Normalized PostgreSQL Primary Sync (All 34 Tables)
  // ---------------------------------------------------------------------------

  fun migrateEntireHouseholdToSupabase() {
    scope.launch {
      val token = ensureValidToken()
      val householdId = _supabaseState.value.householdId
      val userId = _supabaseState.value.userId
      if (token.isNullOrBlank()) {
        _supabaseState.update { it.copy(errorMessage = "Please sign in to Supabase first.") }
        return@launch
      }
      if (householdId.isBlank()) {
        _supabaseState.update { it.copy(errorMessage = "Create or join a Supabase household first.") }
        return@launch
      }

      val isAdmin = _supabaseState.value.availableHouseholds
        .firstOrNull { it.id == householdId }?.isAdmin
        ?: sessionStore.currentSnapshot().isAdmin

      _supabaseState.update {
        it.copy(
          isMigrating = true,
          errorMessage = null,
          syncStatusMessage = "Syncing all 8 FamilyOS domains to Supabase PostgreSQL...",
          migrationSteps = SupabaseCloudState.defaultMigrationSteps()
        )
      }

      val printSnap = printSnapshotProvider()
      val healthSnap = healthSnapshotProvider()
      val rolesSnap = rolesSnapshotProvider()
      val emergencySnap = emergencySnapshotProvider()
      var hadFailure = false

      // 1. Core Identity & Settings
      markHub("identity", SupabaseMigrationStatus.SYNCING, 0, "Syncing household members & settings...")
      suspendRunCatching {
        var count = 0
        if (isAdmin) {
          count += client.upsertRows(
            token, "household_members", "household_id,member_id",
            SupabaseDomainSyncMapper.buildHouseholdMembersRows(householdId, printSnap)
          ).getOrThrow()
          count += client.upsertRows(
            token, "household_settings", "household_id",
            SupabaseDomainSyncMapper.buildHouseholdSettingsRow(householdId, userId, printSnap)
          ).getOrThrow()
        }
        val actRow = JSONArray().put(
          JSONObject()
            .put("id", "sync_${System.currentTimeMillis()}")
            .put("household_id", householdId)
            .put("category", "SYNC")
            .put("action", "SYNCED")
            .put("actor_name", activeMemberNameProvider().ifBlank { "FamilyOS" })
            .put("summary", "Full 8-domain primary sync completed from Android")
        )
        count += client.upsertRows(token, "household_activity_events", "household_id,id", actRow).getOrThrow()
        count
      }.onSuccess { count ->
        markHub("identity", SupabaseMigrationStatus.DONE, count, "$count identity & governance records synced")
      }.onFailure { err ->
        hadFailure = true
        markHub("identity", SupabaseMigrationStatus.ERROR, 0, err.message ?: "Failed")
      }

      // 2. Kitchen: Recipes, Planned Meals, Inventory, Groceries & Food Waste
      markHub("kitchen", SupabaseMigrationStatus.SYNCING, 0, "Syncing recipes, meal plan, pantry & groceries...")
      suspendRunCatching {
        var count = 0
        count += client.upsertRows(token, "recipes", "household_id,id", SupabaseDomainSyncMapper.buildRecipeRows(householdId, printSnap)).getOrThrow()
        count += client.upsertRows(token, "planned_meals", "household_id,id", SupabaseDomainSyncMapper.buildPlannedMealRows(householdId, printSnap)).getOrThrow()
        count += client.upsertRows(token, "inventory_items", "household_id,id", SupabaseDomainSyncMapper.buildInventoryRows(householdId, printSnap)).getOrThrow()
        count += client.upsertRows(token, "groceries", "household_id,id", SupabaseDomainSyncMapper.buildGroceryRows(householdId, printSnap)).getOrThrow()
        count += client.upsertRows(token, "food_waste_records", "household_id,id", SupabaseDomainSyncMapper.buildFoodWasteRows(householdId, printSnap)).getOrThrow()
        count
      }.onSuccess { count ->
        markHub("kitchen", SupabaseMigrationStatus.DONE, count, "$count kitchen rows synced")
      }.onFailure { err ->
        hadFailure = true
        markHub("kitchen", SupabaseMigrationStatus.ERROR, 0, err.message ?: "Failed")
      }

      // 3. Chores, Supplies, Maintenance, Notes & Calendar
      markHub("chores", SupabaseMigrationStatus.SYNCING, 0, "Syncing chores, maintenance, notes & calendar...")
      suspendRunCatching {
        var count = 0
        count += client.upsertRows(token, "chores", "household_id,id", SupabaseDomainSyncMapper.buildChoreRows(householdId, printSnap)).getOrThrow()
        count += client.upsertRows(token, "chore_supplies", "household_id,id", SupabaseDomainSyncMapper.buildChoreSupplyRows(householdId, printSnap)).getOrThrow()
        count += client.upsertRows(token, "maintenance_tasks", "household_id,id", SupabaseDomainSyncMapper.buildMaintenanceRows(householdId, printSnap)).getOrThrow()
        count += client.upsertRows(token, "household_notes", "household_id,id", SupabaseDomainSyncMapper.buildHouseholdNoteRows(householdId, printSnap)).getOrThrow()
        count += client.upsertRows(token, "calendar_events", "household_id,id", SupabaseDomainSyncMapper.buildCalendarEventRows(householdId, printSnap)).getOrThrow()
        count
      }.onSuccess { count ->
        markHub("chores", SupabaseMigrationStatus.DONE, count, "$count operations rows synced")
      }.onFailure { err ->
        hadFailure = true
        markHub("chores", SupabaseMigrationStatus.ERROR, 0, err.message ?: "Failed")
      }

      // 4. Finance & Home Bank
      markHub("finance", SupabaseMigrationStatus.SYNCING, 0, "Syncing accounts, bills, cards & home bank...")
      suspendRunCatching {
        var count = 0
        count += client.upsertRows(token, "finance_accounts", "household_id,id", SupabaseDomainSyncMapper.buildFinanceAccountRows(householdId, printSnap)).getOrThrow()
        count += client.upsertRows(token, "finance_recurring_bills", "household_id,id", SupabaseDomainSyncMapper.buildRecurringBillRows(householdId, printSnap)).getOrThrow()
        count += client.upsertRows(token, "finance_credit_cards", "household_id,id", SupabaseDomainSyncMapper.buildCreditCardRows(householdId, printSnap)).getOrThrow()
        count += client.upsertRows(token, "home_bank_accounts", "household_id,id", SupabaseDomainSyncMapper.buildHomeBankRows(householdId, printSnap)).getOrThrow()
        count
      }.onSuccess { count ->
        markHub("finance", SupabaseMigrationStatus.DONE, count, "$count finance rows synced")
      }.onFailure { err ->
        hadFailure = true
        markHub("finance", SupabaseMigrationStatus.ERROR, 0, err.message ?: "Failed")
      }

      // 5. Health, Dose Logs, Complaints & Medicine Cabinet
      markHub("health", SupabaseMigrationStatus.SYNCING, 0, "Syncing medications, logs, complaints & cabinet...")
      suspendRunCatching {
        var count = 0
        count += client.upsertRows(token, "health_schedules", "household_id,id", SupabaseDomainSyncMapper.buildHealthScheduleRows(householdId, healthSnap)).getOrThrow()
        count += client.upsertRows(token, "health_dose_logs", "household_id,id", SupabaseDomainSyncMapper.buildHealthDoseLogRows(householdId, healthSnap)).getOrThrow()
        count += client.upsertRows(token, "health_complaints", "household_id,id", SupabaseDomainSyncMapper.buildHealthComplaintRows(householdId, healthSnap)).getOrThrow()
        count += client.upsertRows(token, "medicine_cabinet", "household_id,id", SupabaseDomainSyncMapper.buildMedicineCabinetRows(householdId, healthSnap)).getOrThrow()
        count
      }.onSuccess { count ->
        markHub("health", SupabaseMigrationStatus.DONE, count, "$count health records synced")
      }.onFailure { err ->
        hadFailure = true
        markHub("health", SupabaseMigrationStatus.ERROR, 0, err.message ?: "Failed")
      }

      // 6. Roles & Parenting
      markHub("roles", SupabaseMigrationStatus.SYNCING, 0, "Syncing charters, pre-birth, values & milestones...")
      suspendRunCatching {
        var count = 0
        count += client.upsertRows(token, "role_charters", "household_id,id", SupabaseDomainSyncMapper.buildRoleCharterRows(householdId, rolesSnap)).getOrThrow()
        count += client.upsertRows(token, "pre_birth_checklist", "household_id,id", SupabaseDomainSyncMapper.buildPreBirthChecklistRows(householdId, rolesSnap)).getOrThrow()
        count += client.upsertRows(token, "pre_birth_budget", "household_id,id", SupabaseDomainSyncMapper.buildPreBirthBudgetRows(householdId, rolesSnap)).getOrThrow()
        count += client.upsertRows(token, "family_core_values", "household_id,id", SupabaseDomainSyncMapper.buildCoreValuesRows(householdId, rolesSnap)).getOrThrow()
        count += client.upsertRows(token, "child_training_milestones", "household_id,id", SupabaseDomainSyncMapper.buildTrainingMilestoneRows(householdId, rolesSnap)).getOrThrow()
        count
      }.onSuccess { count ->
        markHub("roles", SupabaseMigrationStatus.DONE, count, "$count roles & parenting rows synced")
      }.onFailure { err ->
        hadFailure = true
        markHub("roles", SupabaseMigrationStatus.ERROR, 0, err.message ?: "Failed")
      }

      // 7. Productivity: Checklists, Routines & Goals
      markHub("productivity", SupabaseMigrationStatus.SYNCING, 0, "Syncing checklists, routines & goals...")
      suspendRunCatching {
        var count = 0
        count += client.upsertRows(token, "household_checklists", "household_id,id", SupabaseDomainSyncMapper.buildChecklistRows(householdId, printSnap)).getOrThrow()
        count += client.upsertRows(token, "household_routines", "household_id,id", SupabaseDomainSyncMapper.buildRoutineRows(householdId, printSnap)).getOrThrow()
        count += client.upsertRows(token, "household_goals", "household_id,id", SupabaseDomainSyncMapper.buildGoalRows(householdId, printSnap)).getOrThrow()
        count
      }.onSuccess { count ->
        markHub("productivity", SupabaseMigrationStatus.DONE, count, "$count productivity items synced")
      }.onFailure { err ->
        hadFailure = true
        markHub("productivity", SupabaseMigrationStatus.ERROR, 0, err.message ?: "Failed")
      }

      // 8. Lifestyle & Safety: Wardrobe, Library, Relationships & Emergency Readiness
      markHub("lifestyle", SupabaseMigrationStatus.SYNCING, 0, "Syncing wardrobe, library, relationships & safety...")
      suspendRunCatching {
        var count = 0
        count += client.upsertRows(token, "wardrobe_items", "household_id,id", SupabaseDomainSyncMapper.buildWardrobeRows(householdId, printSnap)).getOrThrow()
        count += client.upsertRows(token, "library_books", "household_id,id", SupabaseDomainSyncMapper.buildLibraryBookRows(householdId, printSnap)).getOrThrow()
        count += client.upsertRows(token, "relationship_people", "household_id,id", SupabaseDomainSyncMapper.buildRelationshipPeopleRows(householdId, printSnap)).getOrThrow()
        count += client.upsertRows(token, "emergency_readiness", "household_id", SupabaseDomainSyncMapper.buildEmergencyReadinessRow(householdId, emergencySnap)).getOrThrow()
        count
      }.onSuccess { count ->
        markHub("lifestyle", SupabaseMigrationStatus.DONE, count, "$count lifestyle & safety records synced")
      }.onFailure { err ->
        hadFailure = true
        markHub("lifestyle", SupabaseMigrationStatus.ERROR, 0, err.message ?: "Failed")
      }

      // Also mirror lossless Room domain snapshots to `household_workspaces` for full cross-device hydration
      suspendRunCatching {
        syncEngine.pushAllDomainMirrors(token, householdId, userId).getOrThrow()
      }.onFailure {
        hadFailure = true
      }

      sessionStore.recordLastSyncedNow()
      val stamp = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())
      _supabaseState.update {
        it.copy(
          isMigrating = false,
          lastSyncedAtLabel = stamp,
          syncStatusMessage = if (hadFailure) {
            "Sync finished with warnings — run Live Verification below"
          } else {
            "All 8 FamilyOS domains synced to Supabase ($stamp)"
          }
        )
      }
      onStatusBanner(
        if (hadFailure) "Some Supabase tables reported errors — run Live Verification to check migrations 0001–0004."
        else "All 8 FamilyOS spaces synced to Supabase PostgreSQL!"
      )
    }
  }

  fun pullFromSupabase() {
    scope.launch {
      val token = ensureValidToken()
      val householdId = _supabaseState.value.householdId
      if (token.isNullOrBlank() || householdId.isBlank()) {
        _supabaseState.update { it.copy(errorMessage = "Sign in and select a Supabase household first.") }
        return@launch
      }
      _supabaseState.update { it.copy(isLoading = true, errorMessage = null) }
      var pulledTotal = 0
      suspendRunCatching {
        // 1) Pull all Room-backed domains losslessly (Kitchen, Chores, Suite, Finance, Productivity, Lifestyle)
        val roomPull = syncEngine.pullAllFromSupabase(householdId)
        if (!roomPull.errorMessage.isNullOrBlank()) {
          error(roomPull.errorMessage)
        }
        pulledTotal += roomPull.pulledCount

        // 2) Also overlay normalized Health schedules & medicine cabinet tables
        val schedules = client.fetchTableRows(token, "health_schedules", householdId).getOrNull()
        if (schedules != null) {
          for (i in 0 until schedules.length()) {
            val row = schedules.optJSONObject(i) ?: continue
            val id = row.optString("id")
            if (id.isBlank()) continue
            val timesArr = row.optJSONArray("reminder_times")
            val times = buildList {
              if (timesArr != null) {
                for (t in 0 until timesArr.length()) {
                  val s = timesArr.optString(t)
                  if (s.isNotBlank()) add(s)
                }
              }
            }.ifEmpty { listOf("08:00") }
            onSaveHealthSchedule(
              MedicationReminderSchedule(
                id = id,
                memberId = row.optString("member_id", ""),
                memberName = row.optString("member_name", "Family"),
                name = row.optString("name", "Medication"),
                kind = runCatching { MedicationItemKind.valueOf(row.optString("kind", "SUPPLEMENT")) }
                  .getOrDefault(MedicationItemKind.SUPPLEMENT),
                dosage = row.optString("dosage", ""),
                instructions = row.optString("instructions", ""),
                purpose = row.optString("purpose", ""),
                frequency = runCatching { MedicationFrequency.valueOf(row.optString("frequency", "DAILY")) }
                  .getOrDefault(MedicationFrequency.DAILY),
                reminderTimes = times,
                reminderEnabled = row.optBoolean("reminder_enabled", true),
                active = row.optBoolean("active", true)
              )
            )
            pulledTotal++
          }
        }

        val cabinet = client.fetchTableRows(token, "medicine_cabinet", householdId).getOrNull()
        if (cabinet != null) {
          for (i in 0 until cabinet.length()) {
            val row = cabinet.optJSONObject(i) ?: continue
            val id = row.optString("id")
            if (id.isBlank()) continue
            onSaveMedicineCabinetItem(
              MedicineCabinetItem(
                id = id,
                name = row.optString("name", "Remedy"),
                activeIngredientOrHerb = row.optString("active_ingredient", ""),
                category = runCatching { MedicineCabinetCategory.valueOf(row.optString("category", "PAIN_FEVER")) }
                  .getOrDefault(MedicineCabinetCategory.PAIN_FEVER),
                isAlternativeRemedy = row.optBoolean("is_alternative_remedy", false),
                quantityOnHand = row.optInt("quantity_on_hand", 1),
                unitLabel = row.optString("unit_label", "tablets"),
                lowStockThreshold = row.optInt("low_stock_threshold", 4),
                expiryDateIso = row.optString("expiry_date_iso", ""),
                storageLocation = row.optString("storage_location", "Medicine Cabinet"),
                ageAndSafetyNotes = row.optString("age_safety_notes", ""),
                assignedMemberName = row.optString("assigned_member_name", "")
              )
            )
            pulledTotal++
          }
        }
      }.onSuccess {
        val stamp = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())
        _supabaseState.update {
          it.copy(
            isLoading = false,
            lastSyncedAtLabel = stamp,
            syncStatusMessage = "Pulled $pulledTotal records from Supabase ($stamp)"
          )
        }
        onStatusBanner("Pulled $pulledTotal latest records from Supabase across all spaces!")
      }.onFailure { err ->
        _supabaseState.update { it.copy(isLoading = false, errorMessage = err.message) }
      }
    }
  }

  private fun buildBrowserSnapshotJson(): JSONObject {
    val printSnap = printSnapshotProvider()
    val healthSnap = healthSnapshotProvider()
    val rolesSnap = rolesSnapshotProvider()
    return JSONObject()
      .put("householdName", printSnap.householdName)
      .put("currencySymbol", printSnap.currencySymbol.ifBlank { "$" })
      .put("groceries", JSONArray().apply {
        printSnap.groceryItems.forEach { g ->
          put(JSONObject().put("id", g.id).put("name", g.name).put("category", g.category.displayName).put("quantity", g.quantity).put("unit", g.unit).put("isPurchased", g.isPurchased))
        }
      })
      .put("inventory", JSONArray().apply {
        printSnap.inventoryItems.forEach { i ->
          put(JSONObject().put("id", i.id).put("name", i.name).put("quantity", i.quantity).put("unit", i.unit).put("location", i.location.displayName))
        }
      })
      .put("recipes", JSONArray().apply {
        printSnap.recipes.forEach { r ->
          put(JSONObject().put("id", r.id).put("title", r.title).put("category", r.category.name).put("prepMinutes", r.prepTimeMinutes))
        }
      })
      .put("chores", JSONArray().apply {
        printSnap.chores.filter { !it.isDeleted }.forEach { ch ->
          put(JSONObject().put("id", ch.id).put("title", ch.title).put("assignedMemberName", ch.assignedMemberName.ifBlank { ch.assignedMemberNames.joinToString(", ") }).put("points", ch.points).put("status", ch.status.name))
        }
      })
      .put("bills", JSONArray().apply {
        printSnap.recurringExpenses.forEach { b ->
          put(JSONObject().put("id", b.id).put("name", b.name).put("category", b.category.name).put("amountCents", b.amountCents).put("dueDayOfMonth", b.dueDayOfMonth).put("paidThisMonth", b.paidThisMonth))
        }
      })
      .put("accounts", JSONArray().apply {
        printSnap.moneyLocations.forEach { a ->
          put(JSONObject().put("id", a.id).put("name", a.name).put("institutionName", a.institutionName).put("type", a.type.name).put("balanceCents", a.balanceCents))
        }
      })
      .put("creditCards", JSONArray().apply {
        printSnap.creditCards.forEach { c ->
          put(JSONObject().put("id", c.id).put("nickname", c.nickname).put("issuer", c.issuer).put("statementBalanceCents", c.statementBalanceCents).put("creditLimitCents", c.creditLimitCents).put("dueDayOfMonth", c.dueDayOfMonth))
        }
      })
      .put("healthSchedules", JSONArray().apply {
        healthSnap.schedules.forEach { s ->
          put(JSONObject().put("id", s.id).put("memberName", s.memberName).put("name", s.name).put("dosage", s.dosage).put("purpose", s.purpose).put("reminderTimes", JSONArray(s.reminderTimes)))
        }
      })
      .put("medicineCabinet", JSONArray().apply {
        healthSnap.cabinetItems.forEach { c ->
          put(JSONObject().put("id", c.id).put("name", c.name).put("quantityOnHand", c.quantityOnHand).put("unitLabel", c.unitLabel).put("storageLocation", c.storageLocation).put("expiryDateIso", c.expiryDateIso))
        }
      })
      .put("complaints", JSONArray().apply {
        healthSnap.complaints.forEach { comp ->
          put(JSONObject().put("id", comp.id).put("memberName", comp.memberName).put("title", comp.title).put("severity", comp.severity.shortLabel).put("status", comp.status.displayName).put("symptoms", comp.symptoms))
        }
      })
      .put("roleCharters", JSONArray().apply {
        rolesSnap.charters.forEach { ch ->
          put(JSONObject().put("memberName", ch.memberName).put("householdMission", ch.householdMission).put("roles", JSONArray(ch.roles.map { it.effectiveTitle })))
        }
      })
      .put("preBirthChecklist", JSONArray().apply {
        rolesSnap.preBirthChecklist.forEach { p ->
          put(JSONObject().put("id", p.id).put("phase", p.phase.shortLabel).put("title", p.title).put("dueTarget", p.dueTarget).put("completed", p.completed))
        }
      })
  }

  private fun markHub(key: String, status: SupabaseMigrationStatus, count: Int, detail: String) {
    _supabaseState.update { st ->
      st.copy(
        migrationSteps = st.migrationSteps.map { step ->
          if (step.hubKey == key) step.copy(status = status, itemCount = count, detail = detail) else step
        }
      )
    }
  }

  private suspend fun ensureValidToken(): String? = sessionStore.ensureValidAccessToken(client)

  private fun saveSession(session: SupabaseAuthSession, providerLabel: String) {
    sessionStore.saveAuthSession(session, providerLabel)
  }

  private fun saveHousehold(record: SupabaseHouseholdRecord) {
    sessionStore.saveActiveHousehold(record)
  }

  fun onCleared() {
    localWebServer.stop()
    realtimeManager.disconnect()
  }
}
