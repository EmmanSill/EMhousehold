package com.example.familyos.ui

import androidx.lifecycle.viewModelScope
import com.example.FamilyOSApplication
import com.example.familyos.data.repository.FinanceRepository
import com.example.familyos.data.sync.FirestoreSyncEngine
import com.example.familyos.domain.AppBrandingController
import com.example.familyos.domain.FamilyNotificationHelper
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.AuthSessionState
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FinanceScope
import com.example.familyos.model.GovernancePolicySerializer
import com.example.familyos.model.HouseholdActivityAlertFilter
import com.example.familyos.model.ResettableSpace
import com.example.familyos.model.SyncDiagnosticsState
import com.example.familyos.model.SyncDomainHealth
import com.example.familyos.model.SyncStateLevel
import com.example.familyos.widget.WidgetUpdateDispatcher
import com.google.firebase.Firebase
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

internal fun MainViewModel.performCountActiveCloudListeners(): Int {
  val jobs = listOf(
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
  )
  return jobs.count { it?.isActive == true } +
    cloudFinancePrivateJobs.count { it.isActive } +
    cloudFinanceSharedJobs.count { it.isActive }
}

internal fun MainViewModel.performRefreshSyncDiagnostics() {
  val queue = syncQueueItems.value
  val pendingCount = queue.size
  val failedCount = queue.count { it.attemptCount >= 5 || !it.lastError.isNullOrBlank() }
  val online = isDeviceOnline.value
  val signedIn = _authSessionState.value is AuthSessionState.SignedIn && _householdDocId.value.isNotBlank()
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
      isListening = cloudRecipesListenerJob?.isActive == true
    ),
    SyncDomainHealth(
      key = "PLANNED_MEAL",
      label = "Meal Calendar",
      itemCount = plannedMeals.value.size,
      pendingCount = pendingByType["PLANNED_MEAL"] ?: 0,
      isListening = cloudMealsListenerJob?.isActive == true
    ),
    SyncDomainHealth(
      key = "GROCERY_ITEM",
      label = "Shopping List",
      itemCount = groceryItems.value.size,
      pendingCount = pendingByType["GROCERY_ITEM"] ?: 0,
      isListening = cloudGroceryListenerJob?.isActive == true
    ),
    SyncDomainHealth(
      key = "INVENTORY_ITEM",
      label = "Kitchen Pantry",
      itemCount = inventory.value.size,
      pendingCount = (pendingByType["INVENTORY_ITEM"] ?: 0) + (pendingByType["INVENTORY_MOVEMENT"] ?: 0),
      isListening = cloudInventoryListenerJob?.isActive == true
    ),
    SyncDomainHealth(
      key = "HOUSEHOLD_CHORE",
      label = "Household Chores",
      itemCount = chores.value.size,
      pendingCount = (pendingByType["HOUSEHOLD_CHORE"] ?: 0) +
        (pendingByType["CHORE_REWARD"] ?: 0) +
        (pendingByType["CHORE_LOG"] ?: 0),
      isListening = cloudChoresListenerJob?.isActive == true
    ),
    SyncDomainHealth(
      key = "WARDROBE",
      label = "Wardrobe",
      itemCount = wardrobeItems.value.size + outfitPlans.value.size + wardrobeCapsules.value.size,
      pendingCount = (pendingByType["WARDROBE_ITEM"] ?: 0) +
        (pendingByType["WARDROBE_OUTFIT"] ?: 0) +
        (pendingByType["WARDROBE_CAPSULE"] ?: 0),
      isListening = cloudWardrobeItemsListenerJob?.isActive == true
    ),
    SyncDomainHealth(
      key = "BODY_CARE",
      label = "Body Care",
      itemCount = bodyCareRoutines.value.size + bodyCareProducts.value.size,
      pendingCount = (pendingByType["BODY_ROUTINE"] ?: 0) +
        (pendingByType["BODY_PRODUCT"] ?: 0) +
        (pendingByType["BODY_LOG"] ?: 0),
      isListening = cloudBodyRoutinesListenerJob?.isActive == true
    ),
    SyncDomainHealth(
      key = "WISHLIST_ITEM",
      label = "Space Wishlists",
      itemCount = wishlistItems.value.size,
      pendingCount = pendingByType["WISHLIST_ITEM"] ?: 0,
      isListening = cloudWishlistListenerJob?.isActive == true
    ),
    SyncDomainHealth(
      key = "FAMILY_MEMBER",
      label = "Family Profiles",
      itemCount = familyMembers.value.size,
      pendingCount = pendingByType["FAMILY_MEMBER"] ?: 0,
      isListening = cloudProfilesListenerJob?.isActive == true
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
      isListening = cloudMaintenanceTasksListenerJob?.isActive == true ||
        cloudMaintenanceLogsListenerJob?.isActive == true ||
        cloudHouseholdNotesListenerJob?.isActive == true ||
        cloudCalendarEventsListenerJob?.isActive == true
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
      isListening = cloudRelationshipPeopleListenerJob?.isActive == true ||
        cloudRelationshipLinksListenerJob?.isActive == true ||
        cloudRelationshipInteractionsListenerJob?.isActive == true ||
        cloudRelationshipMilestonesListenerJob?.isActive == true ||
        cloudExternalContactsListenerJob?.isActive == true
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
      isListening = cloudLibraryBooksListenerJob?.isActive == true ||
        cloudStudyAreasListenerJob?.isActive == true ||
        cloudGrowthGoalsListenerJob?.isActive == true ||
        cloudStudySessionsListenerJob?.isActive == true ||
        cloudStudyNotesListenerJob?.isActive == true
    ),
    SyncDomainHealth(
      key = "CHECKLISTS",
      label = "Household Checklists",
      itemCount = checklists.value.size + checklistRuns.value.size,
      pendingCount = (pendingByType["CHECKLIST"] ?: 0) + (pendingByType["CHECKLIST_RUN"] ?: 0),
      isListening = cloudChecklistsListenerJob?.isActive == true ||
        cloudChecklistRunsListenerJob?.isActive == true
    ),
    SyncDomainHealth(
      key = "GOALS_PROJECTS",
      label = "Goals, Projects & Tasks",
      itemCount = householdGoals.value.size + goalProjects.value.size + projectTasks.value.size,
      pendingCount = (pendingByType["HOUSEHOLD_GOAL"] ?: 0) +
        (pendingByType["GOAL_PROJECT"] ?: 0) +
        (pendingByType["PROJECT_TASK"] ?: 0),
      isListening = cloudGoalsListenerJob?.isActive == true ||
        cloudGoalProjectsListenerJob?.isActive == true ||
        cloudProjectTasksListenerJob?.isActive == true
    ),
    SyncDomainHealth(
      key = "ROUTINES",
      label = "Household Routines",
      itemCount = routines.value.size + routineRuns.value.size,
      pendingCount = (pendingByType["HOUSEHOLD_ROUTINE"] ?: 0) + (pendingByType["ROUTINE_RUN"] ?: 0),
      isListening = cloudRoutinesListenerJob?.isActive == true ||
        cloudRoutineRunsListenerJob?.isActive == true
    ),
    SyncDomainHealth(
      key = "FINANCE",
      label = "Finance & Home Bank",
      itemCount = financeDelegate.buildHouseholdSyncDiagnosticItemsCount(),
      pendingCount = FinanceRepository.ALL_FINANCE_ENTITY_TYPES
        .sumOf { pendingByType[it] ?: 0 },
      isListening = cloudFinanceSharedJobs.any { it.isActive } || cloudFinancePrivateJobs.any { it.isActive }
    ),
    SyncDomainHealth(
      key = "GOVERNANCE_AUDIT",
      label = "Governance, Rules & Audit",
      itemCount = permissionsPolicy.value.houseRules.size +
        adminAuditLogs.value.size +
        permissionsPolicy.value.profilesByMemberId.size,
      pendingCount = pendingByType["PERMISSIONS_POLICY"] ?: 0,
      isListening = cloudPermissionsListenerJob?.isActive == true ||
        cloudAdminAuditListenerJob?.isActive == true
    ),
    SyncDomainHealth(
      key = "WORKSPACE_SETTINGS",
      label = "Settings & Budget",
      itemCount = 1,
      pendingCount = pendingByType["WORKSPACE_SETTINGS"] ?: 0,
      isListening = cloudWorkspaceSettingsListenerJob?.isActive == true
    )
  )

  _syncDiagnostics.value = SyncDiagnosticsState(
    isOnline = online,
    isSignedIn = signedIn,
    isSyncingNow = syncingNow,
    stateLevel = stateLevel,
    householdName = _householdName.value,
    inviteCode = _householdInviteCode.value,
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

  // Full cutover: when Supabase PostgreSQL is active as primary database, skip legacy Firestore writes.
  if (supabaseWebDelegate.isPrimarySupabaseConnected) {
    _syncStatus.value = "Primary DB: Supabase PostgreSQL"
    return
  }

  val ctx = activeCloudSyncContext() ?: return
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
  viewModelScope.launch {
    try {
      FirestoreSyncEngine.withSyncLock {
        block(ctx.first, ctx.second)
        clearQueueEntities.forEach { (entityType, entityId) ->
          repository.clearQueuedOperationsForEntity(entityType, entityId)
        }
      }
      _lastSyncedAtMillis.value = firestoreSyncEngine.recordLastSyncedNow()
      _lastSyncError.value = null
      if (activityCategory != null && !activitySummary.isNullOrBlank() && sharedEventId != null) {
        suspendRunCatching {
          cloudWorkspaceSyncRepo.publishActivityEvent(
            householdId = ctx.first,
            actorName = getActivePersonName(),
            category = activityCategory,
            action = activityAction,
            summary = activitySummary,
            deepLinkUri = activityDeepLink ?: activityCategory.defaultDeepLink,
            coMemberUids = ctx.second,
            eventId = sharedEventId
          )
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      _lastSyncError.value = e.localizedMessage ?: "Cloud sync delayed — queued for automatic retry."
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
  val appSettings = _appSettings.value
  val budget = _foodBudget.value
  val reminders = _reminderSettings.value
  viewModelScope.launch {
    repository.enqueueWorkspaceSettingsSync()
    launchCloudSync(
      clearQueueEntities = listOf("WORKSPACE_SETTINGS" to "workspace_settings"),
      activityCategory = ActivityCategory.SETTINGS,
      activityAction = ActivityAction.UPDATED,
      activitySummary = activitySummary,
      activityDeepLink = "familyos://sync"
    ) { householdId, memberUids ->
      cloudWorkspaceSyncRepo.upsertWorkspaceSettings(
        householdId = householdId,
        appSettings = appSettings,
        foodBudget = budget,
        reminderSettings = reminders,
        coMemberUids = memberUids
      ).getOrThrow()
    }
  }
}

internal fun MainViewModel.performStartObservingPrivateFinance() {
  cloudFinancePrivateJobs.forEach { it.cancel() }
  cloudFinancePrivateJobs.clear()
  val repo = cloudWorkspaceSyncRepo.financeCloudRepo
  val priv = FinanceScope.PERSONAL_PRIVATE
  cloudFinancePrivateJobs += viewModelScope.launch {
    repo.observeProfiles(priv, "").catch { }.collect { financeRepository.applyCloudProfilesSnapshot(priv, it) }
  }
  cloudFinancePrivateJobs += viewModelScope.launch {
    repo.observeMoneyLocations(priv, "").catch { }.collect { financeRepository.applyCloudMoneyLocationsSnapshot(priv, it) }
  }
  cloudFinancePrivateJobs += viewModelScope.launch {
    repo.observeRecurringDeposits(priv, "").catch { }.collect { financeRepository.applyCloudRecurringDepositsSnapshot(priv, it) }
  }
  cloudFinancePrivateJobs += viewModelScope.launch {
    repo.observeAccountTransactions(priv, "").catch { }.collect { financeRepository.applyCloudAccountTransactionsSnapshot(priv, it) }
  }
  cloudFinancePrivateJobs += viewModelScope.launch {
    repo.observeRecurringExpenses(priv, "").catch { }.collect { financeRepository.applyCloudRecurringExpensesSnapshot(priv, it) }
  }
  cloudFinancePrivateJobs += viewModelScope.launch {
    repo.observeCreditCards(priv, "").catch { }.collect { financeRepository.applyCloudCreditCardsSnapshot(priv, it) }
  }
  cloudFinancePrivateJobs += viewModelScope.launch {
    repo.observeMilestones(priv, "").catch { }.collect { financeRepository.applyCloudMilestonesSnapshot(priv, it) }
  }
  cloudFinancePrivateJobs += viewModelScope.launch {
    repo.observeFinanceWishlist(priv, "").catch { }.collect { financeRepository.applyCloudFinanceWishlistSnapshot(priv, it) }
  }
  cloudFinancePrivateJobs += viewModelScope.launch {
    repo.observeGoalInstallments(priv, "").catch { }.collect { financeRepository.applyCloudGoalInstallmentsSnapshot(priv, it) }
  }
  cloudFinancePrivateJobs += viewModelScope.launch {
    repo.observeReminders(priv, "").catch { }.collect { financeRepository.applyCloudRemindersSnapshot(priv, it) }
  }
  cloudFinancePrivateJobs += viewModelScope.launch {
    repo.observeMonthlyCheckIns(priv, "").catch { }.collect { financeRepository.applyCloudMonthlyCheckInsSnapshot(priv, it) }
  }
}

internal fun MainViewModel.performStartObservingCloudHousehold(householdId: String) {
  viewModelScope.launch {
    flushSyncQueueInternal(silent = true)
  }

  cloudGroceryListenerJob?.cancel()
  cloudGroceryListenerJob = viewModelScope.launch {
    cloudHouseholdRepo.observeHouseholdGroceries(householdIdFilter = householdId)
      .catch { }
      .collect { cloudItems ->
        val mapped = cloudItems.map { it.toDomainModel() }
        val changed = repository.applyCloudGroceriesSnapshot(mapped)
        if (changed) {
          WidgetUpdateDispatcher.refreshAll(getApplication())
        }
      }
  }

  cloudRecipesListenerJob?.cancel()
  cloudRecipesListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeRecipes(householdId)
      .catch { }
      .collect { cloudRecipes ->
        val changed = repository.applyCloudRecipesSnapshot(cloudRecipes)
        if (changed) {
          val currentSelectedId = _selectedRecipe.value?.id
          if (currentSelectedId != null) {
            cloudRecipes.firstOrNull { it.id == currentSelectedId }?.let { updated ->
              _selectedRecipe.value = updated
            }
          }
          WidgetUpdateDispatcher.refreshAll(getApplication())
        }
      }
  }

  cloudMealsListenerJob?.cancel()
  cloudMealsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeMeals(householdId)
      .catch { }
      .collect { cloudMeals ->
        val changed = repository.applyCloudMealsSnapshot(cloudMeals)
        if (changed) {
          val activeMealId = _activeCookingMeal.value?.id
          if (activeMealId != null) {
            cloudMeals.firstOrNull { it.id == activeMealId }?.let { updated ->
              _activeCookingMeal.value = updated
            }
          }
          rearmAllAlarmsInternal()
          WidgetUpdateDispatcher.refreshAll(getApplication())
        }
      }
  }

  cloudInventoryListenerJob?.cancel()
  cloudInventoryListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeInventory(householdId)
      .catch { }
      .collect { cloudInventory -> repository.applyCloudInventorySnapshot(cloudInventory) }
  }

  cloudMovementsListenerJob?.cancel()
  cloudMovementsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeMovements(householdId)
      .catch { }
      .collect { cloudMovements -> repository.applyCloudMovementsSnapshot(cloudMovements) }
  }

  cloudWasteListenerJob?.cancel()
  cloudWasteListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeWaste(householdId)
      .catch { }
      .collect { cloudWaste -> repository.applyCloudWasteSnapshot(cloudWaste) }
  }

  cloudProfilesListenerJob?.cancel()
  cloudProfilesListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeProfiles(householdId)
      .catch { }
      .collect { cloudProfiles ->
        if (cloudProfiles.isNotEmpty()) {
          val uidByMemberId = _approvedMemberUids.value.associateBy { primaryMemberIdForUid(it) }
          val normalizedProfiles = cloudProfiles.map { member ->
            val resolvedUid = member.linkedUid.ifBlank { uidByMemberId[member.id].orEmpty() }
            if (resolvedUid != member.linkedUid) member.copy(linkedUid = resolvedUid) else member
          }
          repository.applyCloudMemberProfilesSnapshot(normalizedProfiles)
        }
        val signedInUser = Firebase.authOrNull()?.currentUser
        if (signedInUser != null) {
          val ownId = primaryMemberIdForUid(signedInUser.uid)
          val existingCloudOwn = cloudProfiles.firstOrNull { it.id == ownId }
          if (existingCloudOwn == null || existingCloudOwn.linkedUid.isBlank()) {
            val localOwn = (existingCloudOwn ?: repository.getCurrentMembersSnapshot().firstOrNull { it.id == ownId })
              ?.copy(linkedUid = signedInUser.uid)
              ?: FamilyMember(
                id = ownId,
                name = performResolveGoogleDisplayName(signedInUser),
                role = when {
                  (_householdAccessState.value as? HouseholdAccessState.ApprovedMember)?.isCreator == true -> "Creator"
                  signedInUser.uid in _householdAdminUids.value -> "Co-Admin"
                  else -> "Family Member"
                },
                avatarColorHex = "#10B981",
                portionMultiplier = 1.0,
                linkedUid = signedInUser.uid
              )
            launchCloudSync { hid, uids ->
              cloudWorkspaceSyncRepo.upsertProfile(hid, localOwn, uids)
            }
          }
        }
      }
  }

  cloudWorkspaceSettingsListenerJob?.cancel()
  cloudWorkspaceSettingsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeWorkspaceSettings(householdId)
      .catch { }
      .collect { remoteSettings ->
        if (remoteSettings == null) return@collect
        val nextApp = remoteSettings.applyToAppSettings(_appSettings.value)
        val nextBudget = remoteSettings.toFoodBudget()
        val nextReminders = remoteSettings.toReminderSettings()

        val appChanged = nextApp != _appSettings.value
        val budgetChanged = nextBudget != _foodBudget.value
        val remindersChanged = nextReminders != _reminderSettings.value

        if (appChanged || budgetChanged || remindersChanged) {
          if (appChanged) {
            _appSettings.value = nextApp
            persistMeasurementSystem(nextApp.measurementSystem)
            _autoGenerateMealChoresEnabled.value = nextApp.autoGenerateMealChores
            persistAutoGenerateMealChoresEnabled(nextApp.autoGenerateMealChores)
          }
          if (budgetChanged) _foodBudget.value = nextBudget
          if (remindersChanged) _reminderSettings.value = nextReminders
          settingsStorageManager.saveAllSettings(
            appSettings = nextApp,
            reminderSettings = nextReminders,
            foodBudget = nextBudget
          )
          if (remindersChanged) rearmAllAlarmsInternal()
          WidgetUpdateDispatcher.refreshAll(getApplication())
        }
      }
  }

  cloudPermissionsListenerJob?.cancel()
  cloudPermissionsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observePermissionsPolicy(householdId)
      .catch { }
      .collect { remotePolicy ->
        if (remotePolicy == null) return@collect
        val previousBranding = _permissionsPolicy.value.appBranding.sanitized()
        val mergedAdmins = (_householdAdminUids.value + remotePolicy.adminUids)
          .filter { it.isNotBlank() }
          .distinct()
        val cleanBranding = remotePolicy.appBranding.sanitized()
        val normalizedRemote = remotePolicy.copy(
          adminUids = mergedAdmins,
          appBranding = cleanBranding
        )
        _householdAdminUids.value = mergedAdmins
        _permissionsPolicy.value = normalizedRemote
        AppBrandingController.cacheBranding(getApplication(), cleanBranding)
        settingsStorageManager.savePermissionsPolicyJson(GovernancePolicySerializer.toJson(normalizedRemote))
        syncLauncherIconPresetIfNeeded(cleanBranding.launcherIconPreset)
        evaluateSyncedCustomHomeIcon(cleanBranding, isFromRemoteSync = cleanBranding != previousBranding)
        if (cleanBranding != previousBranding) {
          WidgetUpdateDispatcher.refreshAll(getApplication())
        }

        if (normalizedRemote.lastResetEpochMillis > appliedResetEpochMillis &&
          normalizedRemote.lastResetSpaces.isNotEmpty()
        ) {
          appliedResetEpochMillis = normalizedRemote.lastResetEpochMillis
          settingsStorageManager.saveAppliedResetEpochMillis(appliedResetEpochMillis)
          val resetSpaces = normalizedRemote.lastResetSpaces.mapNotNull { raw ->
            ResettableSpace.entries.firstOrNull { it.name == raw }
          }.toSet()
          if (resetSpaces.isNotEmpty()) {
            val isAdmin = actorGovernance.value.isAdmin
            repository.wipeSpacesData(spaces = resetSpaces, wipeMemberProfiles = false)
            cloudWorkspaceSyncRepo.purgeSpacesFromCloud(
              householdId = householdId,
              spaces = resetSpaces,
              isAdmin = isAdmin
            )
            if (ResettableSpace.KITCHEN in resetSpaces) {
              cloudHouseholdRepo.purgeHouseholdGroceriesForReset(
                householdId = householdId,
                isAdmin = isAdmin
              )
            }
            rearmAllAlarmsInternal()
            refreshStorageAuditInternal()
            WidgetUpdateDispatcher.refreshAll(getApplication())
            val actor = normalizedRemote.lastResetByName.ifBlank { "Admin" }
            showBanner("$actor reset ${resetSpaces.joinToString { it.displayName }}.")
          }
        }
      }
  }

  cloudChoresListenerJob?.cancel()
  cloudChoresListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeChores(householdId).catch { }.collect { cloudChores ->
      if (repository.applyCloudChoresSnapshot(cloudChores)) rearmAllAlarmsInternal()
    }
  }
  cloudChoreRewardsListenerJob?.cancel()
  cloudChoreRewardsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeChoreRewards(householdId).catch { }.collect {
      repository.applyCloudChoreRewardsSnapshot(it)
    }
  }
  cloudChoreLogsListenerJob?.cancel()
  cloudChoreLogsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeChoreLogs(householdId).catch { }.collect {
      repository.applyCloudChoreLogsSnapshot(it)
    }
  }
  cloudChoreSuppliesListenerJob?.cancel()
  cloudChoreSuppliesListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeChoreSupplies(householdId).catch { }.collect {
      repository.applyCloudChoreSuppliesSnapshot(it); refreshSyncDiagnostics()
    }
  }

  cloudWardrobeItemsListenerJob?.cancel()
  cloudWardrobeItemsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeWardrobeItems(householdId).catch { }.collect {
      repository.applyCloudWardrobeItemsSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudOutfitsListenerJob?.cancel()
  cloudOutfitsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeOutfitPlans(householdId).catch { }.collect {
      repository.applyCloudOutfitPlansSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudCapsulesListenerJob?.cancel()
  cloudCapsulesListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeWardrobeCapsules(householdId).catch { }.collect {
      repository.applyCloudWardrobeCapsulesSnapshot(it); refreshSyncDiagnostics()
    }
  }

  cloudBodyRoutinesListenerJob?.cancel()
  cloudBodyRoutinesListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeBodyCareRoutines(householdId).catch { }.collect { cloudRoutines ->
      if (repository.applyCloudBodyCareRoutinesSnapshot(cloudRoutines)) rearmAllAlarmsInternal()
      refreshSyncDiagnostics()
    }
  }
  cloudBodyProductsListenerJob?.cancel()
  cloudBodyProductsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeBodyCareProducts(householdId).catch { }.collect {
      repository.applyCloudBodyCareProductsSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudBodyLogsListenerJob?.cancel()
  cloudBodyLogsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeBodyCareLogs(householdId).catch { }.collect {
      repository.applyCloudBodyCareLogsSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudWishlistListenerJob?.cancel()
  cloudWishlistListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeWishlistItems(householdId).catch { }.collect {
      repository.applyCloudWishlistItemsSnapshot(it); refreshSyncDiagnostics()
    }
  }

  cloudMaintenanceTasksListenerJob?.cancel()
  cloudMaintenanceTasksListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeMaintenanceTasks(householdId).catch { }.collect {
      repository.applyCloudMaintenanceTasksSnapshot(it)
    }
  }
  cloudMaintenanceLogsListenerJob?.cancel()
  cloudMaintenanceLogsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeMaintenanceServiceLogs(householdId).catch { }.collect {
      repository.applyCloudMaintenanceServiceLogsSnapshot(it)
    }
  }
  cloudHouseholdNotesListenerJob?.cancel()
  cloudHouseholdNotesListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeHouseholdNotes(householdId).catch { }.collect {
      repository.applyCloudHouseholdNotesSnapshot(it)
    }
  }
  cloudCalendarEventsListenerJob?.cancel()
  cloudCalendarEventsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeCalendarEvents(householdId).catch { }.collect {
      repository.applyCloudCalendarEventsSnapshot(it)
    }
  }

  cloudRelationshipPeopleListenerJob?.cancel()
  cloudRelationshipPeopleListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeRelationshipPeople(householdId).catch { }.collect {
      repository.applyCloudRelationshipPeopleSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudRelationshipLinksListenerJob?.cancel()
  cloudRelationshipLinksListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeRelationshipLinks(householdId).catch { }.collect {
      repository.applyCloudRelationshipLinksSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudRelationshipInteractionsListenerJob?.cancel()
  cloudRelationshipInteractionsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeRelationshipInteractions(householdId).catch { }.collect {
      repository.applyCloudRelationshipInteractionsSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudRelationshipMilestonesListenerJob?.cancel()
  cloudRelationshipMilestonesListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeRelationshipMilestones(householdId).catch { }.collect {
      repository.applyCloudRelationshipMilestonesSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudExternalContactsListenerJob?.cancel()
  cloudExternalContactsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeExternalContacts(householdId).catch { }.collect {
      repository.applyCloudExternalContactsSnapshot(it); refreshSyncDiagnostics()
    }
  }

  cloudLibraryBooksListenerJob?.cancel()
  cloudLibraryBooksListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeLibraryBooks(householdId).catch { }.collect {
      repository.applyCloudLibraryBooksSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudStudyAreasListenerJob?.cancel()
  cloudStudyAreasListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeStudyAreas(householdId).catch { }.collect {
      repository.applyCloudStudyAreasSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudGrowthGoalsListenerJob?.cancel()
  cloudGrowthGoalsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeGrowthGoals(householdId).catch { }.collect {
      repository.applyCloudGrowthGoalsSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudStudySessionsListenerJob?.cancel()
  cloudStudySessionsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeStudySessions(householdId).catch { }.collect {
      repository.applyCloudStudySessionsSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudStudyNotesListenerJob?.cancel()
  cloudStudyNotesListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeStudyNotes(householdId).catch { }.collect {
      repository.applyCloudStudyNotesSnapshot(it); refreshSyncDiagnostics()
    }
  }

  cloudChecklistsListenerJob?.cancel()
  cloudChecklistsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeChecklists(householdId).catch { }.collect {
      repository.applyCloudChecklistsSnapshot(it)
      checklistDelegate.evaluateAutoResets()
      refreshSyncDiagnostics()
    }
  }
  cloudChecklistRunsListenerJob?.cancel()
  cloudChecklistRunsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeChecklistRuns(householdId).catch { }.collect {
      repository.applyCloudChecklistRunsSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudGoalsListenerJob?.cancel()
  cloudGoalsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeGoals(householdId).catch { }.collect {
      repository.applyCloudGoalsSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudGoalProjectsListenerJob?.cancel()
  cloudGoalProjectsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeGoalProjects(householdId).catch { }.collect {
      repository.applyCloudGoalProjectsSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudProjectTasksListenerJob?.cancel()
  cloudProjectTasksListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeProjectTasks(householdId).catch { }.collect {
      repository.applyCloudProjectTasksSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudRoutinesListenerJob?.cancel()
  cloudRoutinesListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeRoutines(householdId).catch { }.collect {
      repository.applyCloudRoutinesSnapshot(it)
      routineDelegate.evaluateAutoResets()
      refreshSyncDiagnostics()
    }
  }
  cloudRoutineRunsListenerJob?.cancel()
  cloudRoutineRunsListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeRoutineRuns(householdId).catch { }.collect {
      repository.applyCloudRoutineRunsSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudAdminAuditListenerJob?.cancel()
  cloudAdminAuditListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeAdminAuditLogs(householdId).catch { }.collect {
      repository.applyCloudAdminAuditLogsSnapshot(it); refreshSyncDiagnostics()
    }
  }

  cloudActivityListenerJob?.cancel()
  activitySessionStartMillis = System.currentTimeMillis()
  activityInitialSnapshotLoaded = false
  notifiedActivityIds.clear()
  cloudActivityListenerJob = viewModelScope.launch {
    cloudWorkspaceSyncRepo.observeActivityFeed(householdId)
      .catch { }
      .collect { events ->
        val clearedBefore = _activityClearedBeforeMillis.value
        _cloudActivityFeed.value = events.filter { it.timestampMillis > clearedBefore }
        if (!activityInitialSnapshotLoaded) {
          activityInitialSnapshotLoaded = true
          notifiedActivityIds.addAll(events.map { it.id })
        } else {
          val currentUid = Firebase.authOrNull()?.currentUser?.uid
          val newAlerts = HouseholdActivityAlertFilter.selectNewRemoteAlerts(
            incomingEvents = events,
            currentUserUid = currentUid,
            sessionStartMillis = activitySessionStartMillis,
            alreadyNotifiedIds = notifiedActivityIds
          )
          newAlerts.forEach { alert ->
            notifiedActivityIds.add(alert.id)
            showBanner("${alert.actorName}: ${alert.summary}")
            if (_householdUpdateAlertsEnabled.value && _deviceNotificationPrefs.value.householdUpdatesEnabled) {
              FamilyNotificationHelper.postHouseholdUpdateNotification(
                context = getApplication(),
                event = alert,
                devicePrefs = _deviceNotificationPrefs.value
              )
            }
          }
        }
        refreshSyncDiagnostics()
      }
  }

  cloudFinanceSharedJobs.forEach { it.cancel() }
  cloudFinanceSharedJobs.clear()
  val finRepo = cloudWorkspaceSyncRepo.financeCloudRepo
  val shared = FinanceScope.FAMILY_SHARED
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeProfiles(shared, householdId).catch { }.collect {
      financeRepository.applyCloudProfilesSnapshot(shared, it); refreshSyncDiagnostics()
    }
  }
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeMoneyLocations(shared, householdId).catch { }.collect {
      financeRepository.applyCloudMoneyLocationsSnapshot(shared, it); refreshSyncDiagnostics()
    }
  }
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeRecurringDeposits(shared, householdId).catch { }.collect {
      financeRepository.applyCloudRecurringDepositsSnapshot(shared, it); refreshSyncDiagnostics()
    }
  }
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeAccountTransactions(shared, householdId).catch { }.collect {
      financeRepository.applyCloudAccountTransactionsSnapshot(shared, it); refreshSyncDiagnostics()
    }
  }
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeRecurringExpenses(shared, householdId).catch { }.collect {
      financeRepository.applyCloudRecurringExpensesSnapshot(shared, it); refreshSyncDiagnostics()
    }
  }
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeCreditCards(shared, householdId).catch { }.collect {
      financeRepository.applyCloudCreditCardsSnapshot(shared, it); refreshSyncDiagnostics()
    }
  }
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeMilestones(shared, householdId).catch { }.collect {
      financeRepository.applyCloudMilestonesSnapshot(shared, it); refreshSyncDiagnostics()
    }
  }
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeFinanceWishlist(shared, householdId).catch { }.collect {
      financeRepository.applyCloudFinanceWishlistSnapshot(shared, it); refreshSyncDiagnostics()
    }
  }
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeGoalInstallments(shared, householdId).catch { }.collect {
      financeRepository.applyCloudGoalInstallmentsSnapshot(shared, it); refreshSyncDiagnostics()
    }
  }
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeReminders(shared, householdId).catch { }.collect {
      financeRepository.applyCloudRemindersSnapshot(shared, it); refreshSyncDiagnostics()
    }
  }
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeMonthlyCheckIns(shared, householdId).catch { }.collect {
      financeRepository.applyCloudMonthlyCheckInsSnapshot(shared, it); refreshSyncDiagnostics()
    }
  }
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeHomeBankAccounts(householdId).catch { }.collect {
      financeRepository.applyCloudHomeBankAccountsSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeHomeBankTransferRequests(householdId).catch { }.collect {
      financeRepository.applyCloudHomeBankRequestsSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeHomeBankTransactions(householdId).catch { }.collect {
      financeRepository.applyCloudHomeBankTransactionsSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeHomeBankRules(householdId).catch { }.collect {
      financeRepository.applyCloudHomeBankRulesSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeFinanceAccessMembers(householdId).catch { }.collect {
      financeRepository.applyCloudAccessMembersSnapshot(it); refreshSyncDiagnostics()
    }
  }
  cloudFinanceSharedJobs += viewModelScope.launch {
    finRepo.observeGovernanceRules(householdId).catch { }.collect { rules ->
      if (rules != null) financeRepository.applyCloudGovernanceRules(rules)
      refreshSyncDiagnostics()
    }
  }
  refreshSyncDiagnostics()
}

internal suspend fun MainViewModel.performPushFullWorkspaceToCloudInternal(
  householdId: String,
  memberUids: List<String>,
  deleteMissingRemote: Boolean
) {
  val groceriesSnapshot = repository.getCurrentGroceriesSnapshot()
  cloudWorkspaceSyncRepo.syncFullWorkspaceToCloud(
    householdId = householdId,
    coMemberUids = memberUids,
    recipes = repository.getCurrentRecipesSnapshot(),
    meals = repository.getCurrentPlannedMealsSnapshot(),
    inventory = repository.getCurrentInventorySnapshot(),
    movements = repository.getCurrentMovementsSnapshot(),
    wasteRecords = repository.getCurrentWasteSnapshot(),
    profiles = repository.getCurrentMembersSnapshot(),
    appSettings = _appSettings.value,
    foodBudget = _foodBudget.value,
    reminderSettings = _reminderSettings.value,
    deleteMissingRemote = deleteMissingRemote,
    chores = repository.getCurrentChoresSnapshot(),
    choreRewards = repository.getCurrentChoreRewardsSnapshot(),
    choreLogs = repository.getCurrentChoreLogsSnapshot(),
    choreSupplies = repository.getCurrentChoreSuppliesSnapshot(),
    wardrobeItems = repository.getCurrentWardrobeItemsSnapshot(),
    outfitPlans = repository.getCurrentOutfitPlansSnapshot(),
    wardrobeCapsules = repository.getCurrentWardrobeCapsulesSnapshot(),
    bodyCareRoutines = repository.getCurrentBodyCareRoutinesSnapshot(),
    bodyCareProducts = repository.getCurrentBodyCareProductsSnapshot(),
    bodyCareLogs = repository.getCurrentBodyCareLogsSnapshot(),
    wishlistItems = repository.getCurrentWishlistItemsSnapshot(),
    maintenanceTasks = repository.getCurrentMaintenanceTasksSnapshot(),
    maintenanceServiceLogs = repository.getCurrentMaintenanceServiceLogsSnapshot(),
    householdNotes = repository.getCurrentHouseholdNotesSnapshot(),
    calendarEvents = repository.getCurrentCalendarEventsSnapshot(),
    relationshipPeople = repository.getCurrentRelationshipPeopleSnapshot(),
    relationshipLinks = repository.getCurrentRelationshipLinksSnapshot(),
    relationshipInteractions = repository.getCurrentRelationshipInteractionsSnapshot(),
    relationshipMilestones = repository.getCurrentRelationshipMilestonesSnapshot(),
    externalContacts = repository.getCurrentExternalContactsSnapshot(),
    libraryBooks = repository.getCurrentLibraryBooksSnapshot(),
    studyAreas = repository.getCurrentStudyAreasSnapshot(),
    growthGoals = repository.getCurrentGrowthGoalsSnapshot(),
    studySessions = repository.getCurrentStudySessionsSnapshot(),
    studyNotes = repository.getCurrentStudyNotesSnapshot(),
    checklists = repository.getCurrentChecklistsSnapshot(),
    checklistRuns = repository.getCurrentChecklistRunsSnapshot(),
    householdGoals = repository.getCurrentGoalsSnapshot(),
    goalProjects = repository.getCurrentGoalProjectsSnapshot(),
    projectTasks = repository.getCurrentProjectTasksSnapshot(),
    routines = repository.getCurrentRoutinesSnapshot(),
    routineRuns = repository.getCurrentRoutineRunsSnapshot()
  )
  cloudHouseholdRepo.syncGroceriesSnapshotToCloud(
    items = groceriesSnapshot,
    householdId = householdId,
    coMemberUids = memberUids,
    deleteMissingRemote = deleteMissingRemote
  )
  if (actorGovernance.value.canManageMemberPermissions()) {
    val currentPolicy = _permissionsPolicy.value
    val admins = (_householdAdminUids.value + currentPolicy.adminUids)
      .filter { it.isNotBlank() }
      .distinct()
    cloudWorkspaceSyncRepo.upsertPermissionsPolicy(
      householdId = householdId,
      policy = currentPolicy,
      adminUids = admins,
      coMemberUids = memberUids
    )
  }
}

internal fun MainViewModel.performPushLocalGroceriesToCloudNow() {
  viewModelScope.launch {
    suspendRunCatching {
      val ctx = activeCloudSyncContext()
      if (ctx != null) {
        val groceries = repository.getCurrentGroceriesSnapshot()
        cloudHouseholdRepo.syncGroceriesSnapshotToCloud(
          items = groceries,
          householdId = ctx.first,
          coMemberUids = ctx.second,
          deleteMissingRemote = false
        )
        showBanner("Synced all ${groceries.size} shopping items to ${_householdName.value}!")
      } else {
        generateGroceryListFromPlan()
      }
    }.onFailure {
      generateGroceryListFromPlan()
    }
  }
}

internal suspend fun MainViewModel.performFlushSyncQueueInternal(silent: Boolean) {
  val ctx = activeCloudSyncContext() ?: return
  if (!isDeviceOnline.value) {
    if (!silent) {
      val queued = syncQueueItems.value.size
      _syncStatus.value = "Offline Mode • $queued Queued Locally"
      showBanner("Offline mode: $queued change(s) saved safely in Room and will auto-replay when back online.")
    }
    refreshSyncDiagnostics()
    return
  }
  _isSyncingNow.value = true
  refreshSyncDiagnostics()
  try {
    val summary = firestoreSyncEngine.drainQueueToFirestore(
      explicitHouseholdId = ctx.first,
      explicitMemberUids = ctx.second
    )
    _lastSyncedAtMillis.value = firestoreSyncEngine.readLastSyncedAtMillis()
    _lastSyncError.value = summary.errorMessage
    if (summary.acknowledgedKeys.isNotEmpty()) {
      _syncStatus.value = if (_householdInviteCode.value.isNotBlank()) {
        "Live Sync Active (${summary.acknowledgedKeys.size} replayed) • ${_householdInviteCode.value}"
      } else {
        "Live Sync Active (${summary.acknowledgedKeys.size} replayed)"
      }
      if (!silent) {
        showBanner("Synced ${summary.acknowledgedKeys.size} offline change(s) to ${_householdName.value}!")
      }
    } else if (summary.unacknowledgedKeys.isNotEmpty()) {
      _syncStatus.value = "Sync Retry Scheduled (${summary.unacknowledgedKeys.size} pending)"
      runCatching {
        FamilyOSApplication.enqueueUniqueSyncWorker(
          context = getApplication(),
          existingWorkPolicy = androidx.work.ExistingWorkPolicy.REPLACE
        )
      }
      if (!silent) {
        showBanner("Some changes could not sync yet (${summary.errorMessage ?: "retrying automatically"}). ")
      }
    } else {
      _syncStatus.value = if (_householdInviteCode.value.isNotBlank()) {
        "Live Sync Active (${_householdInviteCode.value})"
      } else {
        "Live Sync Active"
      }
      if (!silent) {
        showBanner("Everything in ${_householdName.value} is up to date!")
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
      showBanner("Re-queued $resetCount stuck sync operation(s) for upload.")
    }
  }
}

internal fun MainViewModel.performForceFullCloudResync() {
  viewModelScope.launch {
    if (!isDeviceOnline.value) {
      showBanner("Offline mode: reconnect to the internet to run Full Cloud Resync.")
      return@launch
    }
    if (supabaseWebDelegate.isPrimarySupabaseConnected) {
      _syncStatus.value = "Primary Sync: Supabase PostgreSQL..."
      supabaseWebDelegate.migrateEntireHouseholdToSupabase()
      return@launch
    }
    val ctx = activeCloudSyncContext()
    if (ctx == null) {
      showBanner("Sign in to Supabase in Web App & Supabase Hub to run Full Cloud Resync.")
      return@launch
    }
    _isSyncingNow.value = true
    _syncStatus.value = "Full Cloud Resync in progress..."
    refreshSyncDiagnostics()
    try {
      firestoreSyncEngine.drainQueueToFirestore(
        explicitHouseholdId = ctx.first,
        explicitMemberUids = ctx.second
      )
      pushFullWorkspaceToCloudInternal(
        householdId = ctx.first,
        memberUids = ctx.second,
        deleteMissingRemote = false
      )
      repository.clearAllQueuedSyncOperations()
      _lastSyncedAtMillis.value = firestoreSyncEngine.recordLastSyncedNow()
      _lastSyncError.value = null
      _syncStatus.value = if (_householdInviteCode.value.isNotBlank()) {
        "Live Sync Active (${_householdInviteCode.value})"
      } else {
        "Live Sync Active"
      }
      showBanner("Full Cloud Resync complete across recipes, meals, pantry, groceries & settings!")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      _lastSyncError.value = e.localizedMessage ?: "Full resync encountered an error."
      showBanner("Full resync failed: ${_lastSyncError.value}")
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
      showBanner("Offline mode: Changes are saved locally in Room and will auto-replay when back online.")
      refreshSyncDiagnostics()
      return@launch
    }
    if (supabaseWebDelegate.isPrimarySupabaseConnected) {
      _syncStatus.value = "Primary Sync: Supabase PostgreSQL"
      supabaseWebDelegate.migrateEntireHouseholdToSupabase()
      return@launch
    }
    val ctx = activeCloudSyncContext()
    if (ctx != null) {
      flushSyncQueueInternal(silent = false)
    } else {
      pushLocalGroceriesToCloudNow()
    }
  }
}
