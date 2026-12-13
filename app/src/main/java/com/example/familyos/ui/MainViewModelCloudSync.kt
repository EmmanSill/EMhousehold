package com.example.familyos.ui

import androidx.lifecycle.viewModelScope
import com.example.FamilyOSApplication
import com.example.familyos.data.repository.FinanceRepository
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.SupabaseRealtimeStatus
import com.example.familyos.model.SyncDiagnosticsState
import com.example.familyos.model.SyncDomainHealth
import com.example.familyos.model.SyncStateLevel
import com.example.familyos.widget.WidgetUpdateDispatcher
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Direct Supabase PostgreSQL & Realtime synchronization coordinator for [MainViewModel].
 *
 * Replaces all legacy Firebase Firestore listeners and outbox writes:
 * - Instant debounced push of Room's `sync_queue` to Supabase on every local mutation when online.
 * - Offline Room cache + WorkManager [com.example.familyos.data.sync.SyncWorker] drain when reconnected.
 * - Live Supabase Realtime WebSocket subscription triggering targeted per-domain pulls without polling.
 */

internal fun MainViewModel.performCountActiveCloudListeners(): Int {
  if (!supabaseWebDelegate.isPrimarySupabaseConnected) return 0
  val realtimeConnected = supabaseRealtimeManager.status.value == SupabaseRealtimeStatus.CONNECTED
  val collectorActive = supabaseRealtimeCollectorJob?.isActive == true
  return if (realtimeConnected || collectorActive) 18 else 0
}

internal fun MainViewModel.performRefreshSyncDiagnostics() {
  val queue = syncQueueItems.value
  val pendingCount = queue.size
  val failedCount = queue.count { it.attemptCount >= 5 || !it.lastError.isNullOrBlank() }
  val online = isDeviceOnline.value
  val supaSession = supabaseSessionStore.currentSnapshot()
  val signedIn = supabaseWebDelegate.isPrimarySupabaseConnected
  val realtimeLive = signedIn && (
    supabaseRealtimeManager.status.value == SupabaseRealtimeStatus.CONNECTED ||
      supabaseRealtimeCollectorJob?.isActive == true
    )
  val syncingNow = _isSyncingNow.value
  val listeners = performCountActiveCloudListeners()

  val stateLevel = when {
    !signedIn -> SyncStateLevel.GUEST_LOCAL
    syncingNow -> SyncStateLevel.SYNCING
    !online -> SyncStateLevel.OFFLINE_QUEUED
    failedCount > 0 || !_lastSyncError.value.isNullOrBlank() -> SyncStateLevel.ATTENTION_NEEDED
    else -> SyncStateLevel.LIVE_SYNCED
  }

  val pendingByType = queue.groupingBy { it.entityType.uppercase() }.eachCount()
  val domains = listOf(
    SyncDomainHealth(
      key = "RECIPE",
      label = "Cookbook",
      itemCount = recipes.value.size,
      pendingCount = pendingByType["RECIPE"] ?: 0,
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "PLANNED_MEAL",
      label = "Meal Calendar",
      itemCount = plannedMeals.value.size,
      pendingCount = pendingByType["PLANNED_MEAL"] ?: 0,
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "GROCERY_ITEM",
      label = "Shopping List",
      itemCount = groceryItems.value.size,
      pendingCount = pendingByType["GROCERY_ITEM"] ?: 0,
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "INVENTORY_ITEM",
      label = "Kitchen Pantry",
      itemCount = inventory.value.size,
      pendingCount = (pendingByType["INVENTORY_ITEM"] ?: 0) + (pendingByType["INVENTORY_MOVEMENT"] ?: 0),
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "HOUSEHOLD_CHORE",
      label = "Household Chores",
      itemCount = chores.value.size,
      pendingCount = (pendingByType["HOUSEHOLD_CHORE"] ?: 0) +
        (pendingByType["CHORE_REWARD"] ?: 0) +
        (pendingByType["CHORE_LOG"] ?: 0),
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "WARDROBE",
      label = "Wardrobe",
      itemCount = wardrobeItems.value.size + outfitPlans.value.size + wardrobeCapsules.value.size,
      pendingCount = (pendingByType["WARDROBE_ITEM"] ?: 0) +
        (pendingByType["WARDROBE_OUTFIT"] ?: 0) +
        (pendingByType["WARDROBE_CAPSULE"] ?: 0),
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "BODY_CARE",
      label = "Body Care",
      itemCount = bodyCareRoutines.value.size + bodyCareProducts.value.size,
      pendingCount = (pendingByType["BODY_ROUTINE"] ?: 0) +
        (pendingByType["BODY_PRODUCT"] ?: 0) +
        (pendingByType["BODY_LOG"] ?: 0),
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "WISHLIST_ITEM",
      label = "Space Wishlists",
      itemCount = wishlistItems.value.size,
      pendingCount = pendingByType["WISHLIST_ITEM"] ?: 0,
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "FAMILY_MEMBER",
      label = "Family Profiles",
      itemCount = familyMembers.value.size,
      pendingCount = pendingByType["FAMILY_MEMBER"] ?: 0,
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "HOUSEHOLD_SUITE",
      label = "Maintenance, Notes & Calendar",
      itemCount = maintenanceTasks.value.size +
        maintenanceServiceLogs.value.size +
        householdNotes.value.size +
        calendarEvents.value.size,
      pendingCount = (pendingByType["MAINTENANCE_TASK"] ?: 0) +
        (pendingByType["MAINTENANCE_SERVICE_LOG"] ?: 0) +
        (pendingByType["HOUSEHOLD_NOTE"] ?: 0) +
        (pendingByType["CALENDAR_EVENT"] ?: 0),
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "RELATIONSHIPS",
      label = "Relationships & Network",
      itemCount = relationshipPeople.value.size +
        relationshipLinks.value.size +
        relationshipInteractions.value.size +
        relationshipMilestones.value.size +
        externalContacts.value.size,
      pendingCount = (pendingByType["RELATIONSHIP_PERSON"] ?: 0) +
        (pendingByType["RELATIONSHIP_LINK"] ?: 0) +
        (pendingByType["RELATIONSHIP_INTERACTION"] ?: 0) +
        (pendingByType["RELATIONSHIP_MILESTONE"] ?: 0) +
        (pendingByType["EXTERNAL_CONTACT"] ?: 0),
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "LIBRARY_GROWTH",
      label = "Library, Study & Growth",
      itemCount = libraryBooks.value.size +
        studyAreas.value.size +
        growthGoals.value.size +
        studySessions.value.size +
        studyNotes.value.size,
      pendingCount = (pendingByType["LIBRARY_BOOK"] ?: 0) +
        (pendingByType["STUDY_AREA"] ?: 0) +
        (pendingByType["GROWTH_GOAL"] ?: 0) +
        (pendingByType["STUDY_SESSION"] ?: 0) +
        (pendingByType["STUDY_NOTE"] ?: 0),
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "CHECKLISTS",
      label = "Household Checklists",
      itemCount = checklists.value.size + checklistRuns.value.size,
      pendingCount = (pendingByType["CHECKLIST"] ?: 0) + (pendingByType["CHECKLIST_RUN"] ?: 0),
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "GOALS_PROJECTS",
      label = "Goals, Projects & Tasks",
      itemCount = householdGoals.value.size + goalProjects.value.size + projectTasks.value.size,
      pendingCount = (pendingByType["HOUSEHOLD_GOAL"] ?: 0) +
        (pendingByType["GOAL_PROJECT"] ?: 0) +
        (pendingByType["PROJECT_TASK"] ?: 0),
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "ROUTINES",
      label = "Household Routines",
      itemCount = routines.value.size + routineRuns.value.size,
      pendingCount = (pendingByType["HOUSEHOLD_ROUTINE"] ?: 0) + (pendingByType["ROUTINE_RUN"] ?: 0),
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "FINANCE",
      label = "Finance & Home Bank",
      itemCount = financeDelegate.buildHouseholdSyncDiagnosticItemsCount(),
      pendingCount = FinanceRepository.ALL_FINANCE_ENTITY_TYPES
        .sumOf { pendingByType[it] ?: 0 },
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "GOVERNANCE_AUDIT",
      label = "Governance, Rules & Audit",
      itemCount = permissionsPolicy.value.houseRules.size +
        adminAuditLogs.value.size +
        permissionsPolicy.value.profilesByMemberId.size,
      pendingCount = pendingByType["PERMISSIONS_POLICY"] ?: 0,
      isListening = realtimeLive
    ),
    SyncDomainHealth(
      key = "WORKSPACE_SETTINGS",
      label = "Settings & Budget",
      itemCount = 1,
      pendingCount = pendingByType["WORKSPACE_SETTINGS"] ?: 0,
      isListening = realtimeLive
    )
  )

  val displayHouseholdName = supaSession.householdName.ifBlank { _householdName.value }
  val displayInviteCode = supaSession.inviteCode.ifBlank { _householdInviteCode.value }

  _syncDiagnostics.value = SyncDiagnosticsState(
    isOnline = online,
    isSignedIn = signedIn,
    isSyncingNow = syncingNow,
    stateLevel = stateLevel,
    householdName = displayHouseholdName,
    inviteCode = displayInviteCode,
    memberCount = _approvedMemberUids.value.size.coerceAtLeast(familyMembers.value.size.coerceAtLeast(1)),
    pendingQueueCount = pendingCount,
    failedQueueCount = failedCount,
    lastSyncedAtMillis = _lastSyncedAtMillis.value,
    lastErrorMessage = _lastSyncError.value,
    activeListenerCount = listeners,
    householdAlertsEnabled = _householdUpdateAlertsEnabled.value,
    domains = domains
  )
}

internal fun MainViewModel.performLaunchCloudSync(
  clearQueueEntities: List<Pair<String, String>>,
  activityCategory: ActivityCategory?,
  activityAction: ActivityAction,
  activitySummary: String?,
  activityDeepLink: String?,
  @Suppress("UNUSED_PARAMETER")
  block: suspend (householdId: String, memberUids: List<String>) -> Unit
) {
  val sharedEventId = if (activityCategory != null && !activitySummary.isNullOrBlank()) {
    val id = "act_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
    recordUnifiedActivityEvent(
      actorName = getActivePersonName(),
      category = activityCategory,
      action = activityAction,
      summary = activitySummary,
      deepLinkUri = activityDeepLink ?: activityCategory.defaultDeepLink,
      eventId = id
    )
    id
  } else null

  if (!supabaseWebDelegate.isPrimarySupabaseConnected) {
    refreshSyncDiagnostics()
    return
  }

  val session = supabaseSessionStore.currentSnapshot()
  val householdId = session.householdId
  if (householdId.isBlank()) {
    refreshSyncDiagnostics()
    return
  }

  if (!isDeviceOnline.value) {
    runCatching {
      FamilyOSApplication.enqueueUniqueSyncWorker(
        context = getApplication(),
        existingWorkPolicy = androidx.work.ExistingWorkPolicy.REPLACE
      )
    }
    refreshSyncDiagnostics()
    return
  }

  // Publish activity event asynchronously to Supabase
  if (activityCategory != null && !activitySummary.isNullOrBlank() && sharedEventId != null) {
    viewModelScope.launch {
      suspendRunCatching {
        val token = supabaseSessionStore.ensureValidAccessToken(supabaseCloudClient) ?: return@suspendRunCatching
        supabaseCloudClient.publishActivityEvent(
          accessToken = token,
          householdId = householdId,
          eventId = sharedEventId,
          category = activityCategory.name,
          action = activityAction.name,
          actorName = getActivePersonName(),
          summary = activitySummary,
          deepLink = activityDeepLink ?: activityCategory.defaultDeepLink
        )
      }
    }
  }

  // Coalesce burst edits (150ms) then immediately push Room's sync_queue directly to Supabase PostgreSQL
  supabaseImmediatePushJob?.cancel()
  supabaseImmediatePushJob = viewModelScope.launch {
    delay(150L)
    try {
      val summary = supabaseSyncEngine.drainQueueToSupabase(explicitHouseholdId = householdId)
      _lastSyncedAtMillis.value = supabaseSyncEngine.readLastSyncedAtMillis()
      _lastSyncError.value = summary.errorMessage
      if (!summary.queueCleared || summary.shouldRetry) {
        runCatching {
          FamilyOSApplication.enqueueUniqueSyncWorker(
            context = getApplication(),
            existingWorkPolicy = androidx.work.ExistingWorkPolicy.REPLACE
          )
        }
      } else {
        val code = session.inviteCode
        _syncStatus.value = if (code.isNotBlank()) {
          "Supabase Realtime Live ($code)"
        } else {
          "Supabase Realtime Live"
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      _lastSyncError.value = e.localizedMessage ?: "Supabase sync delayed — queued for automatic retry."
      runCatching {
        FamilyOSApplication.enqueueUniqueSyncWorker(
          context = getApplication(),
          existingWorkPolicy = androidx.work.ExistingWorkPolicy.REPLACE
        )
      }
    } finally {
      refreshSyncDiagnostics()
    }
  }
}

internal fun MainViewModel.performSyncWorkspaceSettingsToCloud(activitySummary: String) {
  viewModelScope.launch {
    repository.enqueueWorkspaceSettingsSync()
    launchCloudSync(
      clearQueueEntities = listOf("WORKSPACE_SETTINGS" to "workspace_settings"),
      activityCategory = ActivityCategory.SETTINGS,
      activityAction = ActivityAction.UPDATED,
      activitySummary = activitySummary,
      activityDeepLink = "familyos://sync"
    ) { _, _ -> }
  }
}

internal fun MainViewModel.performActivateSupabasePrimaryHousehold(
  householdId: String,
  householdName: String,
  inviteCode: String
) {
  if (householdId.isBlank()) return
  cancelLegacyFirestoreListeners()

  _householdDocId.value = householdId
  if (householdName.isNotBlank()) {
    _householdName.value = householdName
  }
  if (inviteCode.isNotBlank()) {
    _householdInviteCode.value = inviteCode
  }

  // 1) Connect live Supabase Realtime WebSocket for this household
  supabaseRealtimeManager.connectForHousehold(householdId)

  // 2) Attach all 6 specialized domain delegates to Supabase + Realtime
  healthMedicineDelegate.attachCloudSync(householdId)
  rolesAndParentingDelegate.attachCloudSync(householdId)
  emergencyReadinessDelegate.attachCloudSync(householdId)
  wealthSustainabilityDelegate.attachCloudSync(householdId)
  familyCompassDelegate.attachCloudSync(householdId)
  communicationMasteryDelegate.attachCloudSync(householdId)

  // 3) Collect live postgres_changes and trigger debounced targeted Room hydration
  supabaseRealtimeCollectorJob?.cancel()
  supabaseRealtimeCollectorJob = viewModelScope.launch {
    val debounceJobs = ConcurrentHashMap<String, Job>()
    supabaseRealtimeManager.changes.collect { change ->
      if (change.householdId.isNotBlank() && change.householdId != householdId) return@collect
      val debounceKey = "${change.table}:${change.domainKey}"
      debounceJobs.remove(debounceKey)?.cancel()
      debounceJobs[debounceKey] = launch {
        delay(350L)
        suspendRunCatching {
          val applied = supabaseSyncEngine.pullForRealtimeChange(
            table = change.table,
            domainKey = change.domainKey
          )
          _lastSyncedAtMillis.value = supabaseSyncEngine.readLastSyncedAtMillis()
          if (applied > 0) {
            WidgetUpdateDispatcher.refreshAll(getApplication())
          }
          refreshSyncDiagnostics()
        }
      }
    }
  }

  // 4) Immediately drain any offline Room edits and hydrate latest Supabase state
  viewModelScope.launch {
    if (isDeviceOnline.value) {
      flushSyncQueueInternal(silent = true)
      suspendRunCatching {
        val pull = supabaseSyncEngine.pullAllFromSupabase(explicitHouseholdId = householdId)
        _lastSyncedAtMillis.value = supabaseSyncEngine.readLastSyncedAtMillis()
        if (pull.pulledCount > 0) {
          WidgetUpdateDispatcher.refreshAll(getApplication())
        }
      }
    }
    refreshSyncDiagnostics()
  }
}

internal fun MainViewModel.performDeactivateSupabasePrimaryHousehold() {
  supabaseRealtimeCollectorJob?.cancel()
  supabaseRealtimeCollectorJob = null
  supabaseImmediatePushJob?.cancel()
  supabaseImmediatePushJob = null
  cancelLegacyFirestoreListeners()

  healthMedicineDelegate.detachCloudSync()
  rolesAndParentingDelegate.detachCloudSync()
  emergencyReadinessDelegate.detachCloudSync()

  _householdDocId.value = ""
  _householdInviteCode.value = ""
  _syncStatus.value = "Local Room Ready (Offline-First)"
  refreshSyncDiagnostics()
}

private fun MainViewModel.cancelLegacyFirestoreListeners() {
  listOf(
    cloudGroceryListenerJob,
    cloudRecipesListenerJob,
    cloudMealsListenerJob,
    cloudInventoryListenerJob,
    cloudMovementsListenerJob,
    cloudWasteListenerJob,
    cloudProfilesListenerJob,
    cloudWorkspaceSettingsListenerJob,
    cloudPermissionsListenerJob,
    cloudActivityListenerJob,
    cloudChoresListenerJob,
    cloudChoreRewardsListenerJob,
    cloudChoreLogsListenerJob,
    cloudChoreSuppliesListenerJob,
    cloudWardrobeItemsListenerJob,
    cloudOutfitsListenerJob,
    cloudCapsulesListenerJob,
    cloudBodyRoutinesListenerJob,
    cloudBodyProductsListenerJob,
    cloudBodyLogsListenerJob,
    cloudWishlistListenerJob,
    cloudMaintenanceTasksListenerJob,
    cloudMaintenanceLogsListenerJob,
    cloudHouseholdNotesListenerJob,
    cloudCalendarEventsListenerJob,
    cloudRelationshipPeopleListenerJob,
    cloudRelationshipLinksListenerJob,
    cloudRelationshipInteractionsListenerJob,
    cloudRelationshipMilestonesListenerJob,
    cloudExternalContactsListenerJob,
    cloudLibraryBooksListenerJob,
    cloudStudyAreasListenerJob,
    cloudGrowthGoalsListenerJob,
    cloudStudySessionsListenerJob,
    cloudStudyNotesListenerJob,
    cloudChecklistsListenerJob,
    cloudChecklistRunsListenerJob,
    cloudGoalsListenerJob,
    cloudGoalProjectsListenerJob,
    cloudProjectTasksListenerJob,
    cloudRoutinesListenerJob,
    cloudRoutineRunsListenerJob,
    cloudAdminAuditListenerJob
  ).forEach { it?.cancel() }
  cloudFinancePrivateJobs.forEach { it.cancel() }
  cloudFinancePrivateJobs.clear()
  cloudFinanceSharedJobs.forEach { it.cancel() }
  cloudFinanceSharedJobs.clear()
}

internal fun MainViewModel.performStartObservingPrivateFinance() {
  // Replaced by Supabase primary database — never attach legacy Firestore listeners
  cloudFinancePrivateJobs.forEach { it.cancel() }
  cloudFinancePrivateJobs.clear()
}

internal fun MainViewModel.performStartObservingCloudHousehold(householdId: String) {
  // Replaced by Supabase primary database — route to Supabase Realtime if connected
  cancelLegacyFirestoreListeners()
  if (supabaseWebDelegate.isPrimarySupabaseConnected) {
    val session = supabaseSessionStore.currentSnapshot()
    performActivateSupabasePrimaryHousehold(
      householdId = session.householdId.ifBlank { householdId },
      householdName = session.householdName,
      inviteCode = session.inviteCode
    )
  }
}

internal suspend fun MainViewModel.performPushFullWorkspaceToCloudInternal(
  householdId: String,
  @Suppress("UNUSED_PARAMETER") memberUids: List<String>,
  @Suppress("UNUSED_PARAMETER") deleteMissingRemote: Boolean
) {
  if (!supabaseWebDelegate.isPrimarySupabaseConnected) return
  supabaseSyncEngine.drainQueueToSupabase(explicitHouseholdId = householdId)
  val token = supabaseSessionStore.ensureValidAccessToken(supabaseCloudClient) ?: return
  val userId = supabaseSessionStore.currentSnapshot().userId
  supabaseSyncEngine.pushAllDomainMirrors(token, householdId, userId)
  _lastSyncedAtMillis.value = supabaseSyncEngine.readLastSyncedAtMillis()
}

internal fun MainViewModel.performPushLocalGroceriesToCloudNow() {
  viewModelScope.launch {
    if (supabaseWebDelegate.isPrimarySupabaseConnected) {
      flushSyncQueueInternal(silent = false)
    } else {
      generateGroceryListFromPlan()
    }
  }
}

internal suspend fun MainViewModel.performFlushSyncQueueInternal(silent: Boolean) {
  if (!supabaseWebDelegate.isPrimarySupabaseConnected) {
    refreshSyncDiagnostics()
    return
  }
  val session = supabaseSessionStore.currentSnapshot()
  val householdId = session.householdId
  if (householdId.isBlank()) return

  if (!isDeviceOnline.value) {
    if (!silent) {
      val queued = syncQueueItems.value.size
      _syncStatus.value = "Offline Mode • $queued Queued Locally"
      showBanner("Offline mode: $queued change(s) saved safely in Room and will auto-replay to Supabase when back online.")
    }
    refreshSyncDiagnostics()
    return
  }

  _isSyncingNow.value = true
  refreshSyncDiagnostics()
  try {
    val summary = supabaseSyncEngine.drainQueueToSupabase(explicitHouseholdId = householdId)
    _lastSyncedAtMillis.value = supabaseSyncEngine.readLastSyncedAtMillis()
    _lastSyncError.value = summary.errorMessage
    val labelName = session.householdName.ifBlank { _householdName.value.ifBlank { "Supabase" } }
    if (summary.acknowledgedKeys.isNotEmpty()) {
      _syncStatus.value = if (session.inviteCode.isNotBlank()) {
        "Supabase Live (${summary.acknowledgedKeys.size} synced) • ${session.inviteCode}"
      } else {
        "Supabase Live (${summary.acknowledgedKeys.size} synced)"
      }
      if (!silent) {
        showBanner("Synced ${summary.acknowledgedKeys.size} change(s) directly to Supabase ($labelName)!")
      }
    } else if (summary.unacknowledgedKeys.isNotEmpty()) {
      _syncStatus.value = "Supabase Retry Scheduled (${summary.unacknowledgedKeys.size} pending)"
      runCatching {
        FamilyOSApplication.enqueueUniqueSyncWorker(
          context = getApplication(),
          existingWorkPolicy = androidx.work.ExistingWorkPolicy.REPLACE
        )
      }
      if (!silent) {
        showBanner("Some changes could not reach Supabase yet (${summary.errorMessage ?: "retrying automatically"}). ")
      }
    } else {
      _syncStatus.value = if (session.inviteCode.isNotBlank()) {
        "Supabase Realtime Live (${session.inviteCode})"
      } else {
        "Supabase Realtime Live"
      }
      if (!silent) {
        showBanner("Everything in $labelName is synced with Supabase!")
      }
    }
  } finally {
    _isSyncingNow.value = false
    refreshSyncDiagnostics()
  }
}

internal fun MainViewModel.performRefreshDatabaseHealth(showToast: Boolean) {
  viewModelScope.launch {
    val report = suspendRunCatching {
      repository.auditDatabaseHealth(getApplication())
    }.getOrNull()
    if (report != null) {
      _databaseHealthReport.value = report
      if (showToast) {
        val msg = if (report.isHealthy) {
          "Database healthy: ${report.totalRows} rows across ${report.tableCounts.size} tables."
        } else {
          "Scan found ${report.issueCount} database integrity issue(s)."
        }
        showBanner(msg)
      }
    }
  }
}

internal fun MainViewModel.performRunDatabaseHealthScanAndRepair() {
  if (_isRepairingDatabase.value) return
  viewModelScope.launch {
    _isRepairingDatabase.value = true
    try {
      val summary = repository.runDatabaseIntegrityRepair(
        context = getApplication(),
        resetFailedSync = true
      )
      _lastDatabaseRepairSummary.value = summary
      val report = repository.auditDatabaseHealth(getApplication())
      _databaseHealthReport.value = report
      refreshSyncDiagnostics()
      refreshStorageAuditInternal()
      showBanner(summary.summaryMessage)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      showBanner("Database repair encountered an issue: ${e.message ?: "Unknown error"}")
    } finally {
      _isRepairingDatabase.value = false
    }
  }
}

internal fun MainViewModel.performResetAndReplayStuckSyncOps() {
  viewModelScope.launch {
    val resetCount = repository.resetAndReplayStuckSyncOps()
    refreshDatabaseHealth()
    flushSyncQueueInternal(silent = false)
    if (resetCount > 0) {
      showBanner("Re-queued $resetCount stuck sync operation(s) for Supabase upload.")
    }
  }
}

internal fun MainViewModel.performForceFullCloudResync() {
  viewModelScope.launch {
    if (!isDeviceOnline.value) {
      showBanner("Offline mode: reconnect to the internet to run Full Supabase Resync.")
      return@launch
    }
    if (!supabaseWebDelegate.isPrimarySupabaseConnected) {
      showBanner("Sign in to Supabase in Web App & Supabase Hub to run Full Cloud Resync.")
      return@launch
    }
    val session = supabaseSessionStore.currentSnapshot()
    _isSyncingNow.value = true
    _syncStatus.value = "Full Supabase Resync in progress..."
    refreshSyncDiagnostics()
    try {
      supabaseSyncEngine.drainQueueToSupabase(explicitHouseholdId = session.householdId)
      supabaseWebDelegate.migrateEntireHouseholdToSupabase()
      supabaseSyncEngine.pullAllFromSupabase(explicitHouseholdId = session.householdId)
      repository.clearAllQueuedSyncOperations()
      _lastSyncedAtMillis.value = supabaseSyncEngine.recordLastSyncedNow()
      _lastSyncError.value = null
      _syncStatus.value = if (session.inviteCode.isNotBlank()) {
        "Supabase Realtime Live (${session.inviteCode})"
      } else {
        "Supabase Realtime Live"
      }
      WidgetUpdateDispatcher.refreshAll(getApplication())
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      _lastSyncError.value = e.localizedMessage ?: "Full Supabase resync encountered an error."
      showBanner("Full Supabase resync failed: ${_lastSyncError.value}")
    } finally {
      _isSyncingNow.value = false
      refreshSyncDiagnostics()
    }
  }
}

internal fun MainViewModel.performTriggerSync() {
  viewModelScope.launch {
    if (!isDeviceOnline.value) {
      val queued = syncQueueItems.value.size
      _syncStatus.value = "Offline Mode • Local Room Ready ($queued queued)"
      showBanner("Offline mode: Changes are saved locally in Room and will auto-replay to Supabase when back online.")
      refreshSyncDiagnostics()
      return@launch
    }
    if (!supabaseWebDelegate.isPrimarySupabaseConnected) {
      showBanner("Sign in to Supabase in Web App & Supabase Hub to sync across devices.")
      refreshSyncDiagnostics()
      return@launch
    }
    flushSyncQueueInternal(silent = false)
    suspendRunCatching {
      val pull = supabaseSyncEngine.pullAllFromSupabase()
      _lastSyncedAtMillis.value = supabaseSyncEngine.readLastSyncedAtMillis()
      if (pull.pulledCount > 0) {
        WidgetUpdateDispatcher.refreshAll(getApplication())
      }
    }
    refreshSyncDiagnostics()
  }
}
