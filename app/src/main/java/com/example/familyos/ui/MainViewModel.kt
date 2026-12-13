package com.example.familyos.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.familyos.data.local.DeviceStorageSummary
import com.example.familyos.data.local.SettingsStorageManager
import com.example.familyos.data.local.StorageBackupManager
import com.example.familyos.data.local.SyncQueueEntity
import com.example.familyos.data.remote.CloudHouseholdMembership
import com.example.familyos.data.remote.HouseholdFirestoreRepository
import com.example.familyos.data.remote.HouseholdWorkspaceSyncRepository
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.data.sync.FirestoreSyncEngine
import com.example.familyos.domain.AiMealRecommendation
import com.example.familyos.domain.AppBrandingController
import com.example.familyos.domain.FamilyNotificationHelper
import com.example.familyos.domain.ImportedRecipeResult
import com.example.familyos.domain.SeasonalEssentialRequirement
import com.example.familyos.domain.WardrobeBodyCareEngine
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.AdminAuditAction
import com.example.familyos.model.AdminAuditLogEntry
import com.example.familyos.model.AiWishlistSuggestion
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.AppMoodTheme
import com.example.familyos.model.AuthSessionPolicy
import com.example.familyos.model.AuthSessionState
import com.example.familyos.model.BodyCareLog
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.BodyCareSkinFeel
import com.example.familyos.model.ChoreActivityLog
import com.example.familyos.model.ChoreLogEntryType
import com.example.familyos.model.ChoreReward
import com.example.familyos.model.ChoreSupplyItem
import com.example.familyos.model.ChoreUndoActionKind
import com.example.familyos.model.ChoreUndoToastState
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.FoodWasteRecord
import com.example.familyos.model.GovernancePolicySerializer
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdActivityEvent
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdPermissionsPolicy
import com.example.familyos.model.HouseholdQuietHoursConfig
import com.example.familyos.model.HouseholdRolePreset
import com.example.familyos.model.HouseholdRule
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.InventoryMovement
import com.example.familyos.model.LauncherIconPreset
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.ResettableSpace
import com.example.familyos.model.SpacePermission
import com.example.familyos.model.SpaceWishlistAiState
import com.example.familyos.model.SpaceWorkspace
import com.example.familyos.model.StockLevel
import com.example.familyos.model.StorageLocation
import com.example.familyos.model.SyncDiagnosticsState
import com.example.familyos.model.WardrobeCapsule
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WardrobeSeason
import com.example.familyos.model.WishlistGoalPillar
import com.example.familyos.model.WishlistItem
import com.example.familyos.ui.components.authStateFlow
import com.example.familyos.widget.WidgetUpdateDispatcher
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class SubScreen {
  NUTRITION,
  BUDGET,
  FOOD_WASTE,
  AI_ASSISTANT,
  FAMILY_PROFILES,
  REPORTS,
  COOKING_MODE,
  RECIPE_DETAIL,
  ADD_RECIPE_DIALOG,
  ADD_INVENTORY_DIALOG,
  REMINDERS_CALENDAR,
  SETTINGS,
  SYNC_CENTER,
  HOME_MAINTENANCE,
  OUTFIT_PLANNER,
  SPACE_WISHLIST,
  RELATIONSHIPS,
  PRINT_CENTER,
  CHECKLISTS,
  GOALS_PROJECTS,
  ROUTINES,
  FINANCE,
  EMERGENCY_READINESS,
  ROLES_AND_PARENTING,
  HEALTH_MEDICINE,
  LAPTOP_DESKTOP_HUB,
  FAMILY_GUIDE
}

data class CookingTimerState(
  val label: String,
  val initialSeconds: Int,
  val remainingSeconds: Int,
  val isRunning: Boolean
)

enum class RecipeImportRetryAction {
  PDF,
  SAMSUNG_FOOD
}

sealed interface RecipeImportExtractionUiState {
  data object Idle : RecipeImportExtractionUiState

  data class Loading(
    val sourceLabel: String,
    val detailText: String
  ) : RecipeImportExtractionUiState

  data class SuccessSingle(
    val result: ImportedRecipeResult,
    val savedToCookbook: Boolean = false
  ) : RecipeImportExtractionUiState

  data class SuccessMultiple(
    val recipes: List<Recipe>,
    val documentSummary: String,
    val fileName: String,
    val statusNote: String,
    val photoWarning: String? = null
  ) : RecipeImportExtractionUiState

  data class Error(
    val message: String,
    val retryAction: RecipeImportRetryAction,
    val lastPdfUri: Uri? = null,
    val lastPdfFileName: String? = null,
    val lastSamsungFoodInput: String? = null
  ) : RecipeImportExtractionUiState
}

sealed interface HouseholdAccessState {
  data object GuestLocal : HouseholdAccessState
  data object CheckingMembership : HouseholdAccessState
  data class NeedsHouseholdChoice(
    val errorMessage: String? = null,
    val isSubmitting: Boolean = false
  ) : HouseholdAccessState
  data class PendingApproval(
    val membership: CloudHouseholdMembership,
    val isActionLoading: Boolean = false
  ) : HouseholdAccessState
  data class ApprovedMember(
    val householdId: String,
    val householdName: String,
    val inviteCode: String,
    val isCreator: Boolean
  ) : HouseholdAccessState
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
  internal val repository: MealPlanningRepository =
    (application as? com.example.FamilyOSApplication)?.mealPlanningRepository
      ?: MealPlanningRepository(application)
  internal val financeRepository: com.example.familyos.data.repository.FinanceRepository =
    (application as? com.example.FamilyOSApplication)?.financeRepository
      ?: com.example.familyos.data.repository.FinanceRepository(application)
  internal val cloudHouseholdRepo by lazy { HouseholdFirestoreRepository(application) }
  internal val cloudWorkspaceSyncRepo by lazy { HouseholdWorkspaceSyncRepository(application) }
  internal val supabaseSyncEngine by lazy {
    (application as? com.example.FamilyOSApplication)?.supabaseSyncEngine
      ?: com.example.familyos.data.sync.SupabaseSyncEngine(application)
  }
  internal val supabaseRealtimeManager by lazy {
    com.example.familyos.data.remote.SupabaseRealtimeManager.getInstance(application)
  }
  internal val supabaseSessionStore by lazy {
    com.example.familyos.data.remote.SupabaseSessionStore.getInstance(application)
  }
  internal val supabaseCloudClient by lazy {
    com.example.familyos.data.remote.SupabaseCloudClient()
  }
  internal var supabaseRealtimeCollectorJob: Job? = null
  internal var supabaseImmediatePushJob: Job? = null
  internal var supabaseRealtimeStatusJob: Job? = null
  internal val firestoreSyncEngine by lazy { FirestoreSyncEngine(application) }
  internal val settingsStorageManager = SettingsStorageManager(application)

  internal val householdSuiteDelegate by lazy {
    com.example.familyos.ui.delegates.HouseholdSuiteStateDelegate(
      scope = viewModelScope,
      repository = repository,
      workspaceSyncRepo = cloudWorkspaceSyncRepo,
      currentActorAttribution = ::currentActorAttribution,
      showBanner = ::showBanner,
      launchCloudSync = { clearEntities, cat, act, summary, deepLink, block ->
        launchCloudSync(clearEntities, cat, act, summary, deepLink, block)
      }
    )
  }

  internal val relationshipDelegate by lazy {
    com.example.familyos.ui.delegates.RelationshipStateDelegate(
      scope = viewModelScope,
      repository = repository,
      workspaceSyncRepo = cloudWorkspaceSyncRepo,
      authSessionState = _authSessionState,
      foodBudgetFlow = _foodBudget,
      onUpdateAnnualGiftBudget = { newCents ->
        updateFoodBudget(_foodBudget.value.copy(annualGiftBudgetCents = newCents.coerceAtLeast(0)))
      },
      currentHouseholdId = { _householdDocId.value },
      currentActorAttribution = ::currentActorAttribution,
      showBanner = ::showBanner,
      launchCloudSync = { clearEntities, cat, act, summary, deepLink, block ->
        launchCloudSync(clearEntities, cat, act, summary, deepLink, block)
      }
    )
  }

  internal val printCenterDelegate by lazy {
    com.example.familyos.ui.delegates.PrintCenterStateDelegate(
      scope = viewModelScope,
      settingsStorageManager = settingsStorageManager,
      onOpenPrintCenterScreen = { _activeSubScreen.value = SubScreen.PRINT_CENTER },
      showBanner = ::showBanner
    )
  }

  internal val libraryGrowthDelegate by lazy {
    com.example.familyos.ui.delegates.LibraryGrowthStateDelegate(
      application = getApplication(),
      scope = viewModelScope,
      repository = repository,
      workspaceSyncRepo = cloudWorkspaceSyncRepo,
      authSessionState = _authSessionState,
      activePersonId = _activePersonId,
      familyMembers = familyMembers,
      householdName = _householdName,
      currentActorAttribution = ::currentActorAttribution,
      onScheduleCalendarEvent = { event -> saveCalendarEvent(event) },
      showBanner = ::showBanner,
      launchCloudSync = { clearEntities, cat, act, summary, deepLink, block ->
        launchCloudSync(clearEntities, cat, act, summary, deepLink, block)
      }
    )
  }

  internal val emergencyReadinessDelegate by lazy {
    com.example.familyos.ui.delegates.EmergencyReadinessStateDelegate(
      application = getApplication(),
      scope = viewModelScope,
      familyMembersFlow = familyMembers,
      activeMemberProvider = {
        familyMembers.value.firstOrNull { it.id == _activePersonId.value }
          ?: familyMembers.value.firstOrNull()
      },
      signedInUidProvider = {
        (_authSessionState.value as? AuthSessionState.SignedIn)?.uid.orEmpty()
      },
      currentHouseholdIdProvider = { _householdDocId.value },
      coMemberUidsProvider = { activeCloudSyncContext()?.second.orEmpty() },
      onSaveGroceryItem = { item -> saveGroceryItem(item) },
      onSaveChecklist = { checklist -> saveChecklist(checklist) },
      onAwardPoints = { memberId, memberName, title, points ->
        awardRoutinePointsToLedger(memberId, memberName, title, points)
      },
      onStatusBanner = ::showBanner
    )
  }

  internal val rolesAndParentingDelegate by lazy {
    com.example.familyos.ui.delegates.RolesAndParentingStateDelegate(
      application = getApplication(),
      scope = viewModelScope,
      familyMembersFlow = familyMembers,
      activeMemberProvider = {
        familyMembers.value.firstOrNull { it.id == _activePersonId.value }
          ?: familyMembers.value.firstOrNull()
      },
      currentHouseholdIdProvider = { _householdDocId.value },
      coMemberUidsProvider = { activeCloudSyncContext()?.second.orEmpty() },
      onSaveChecklist = { checklist -> saveChecklist(checklist) },
      onSaveFinanceMilestone = { milestone -> financeDelegate.saveMilestone(milestone) },
      onSaveFinanceWishlistGoal = { goal -> financeDelegate.saveFinanceWishlistItem(goal) },
      onStatusBanner = ::showBanner
    )
  }

  internal val healthMedicineDelegate by lazy {
    com.example.familyos.ui.delegates.HealthMedicineStateDelegate(
      application = getApplication(),
      scope = viewModelScope,
      activeMemberProvider = {
        familyMembers.value.firstOrNull { it.id == _activePersonId.value }
          ?: familyMembers.value.firstOrNull()
      },
      currentHouseholdIdProvider = { _householdDocId.value },
      coMemberUidsProvider = { activeCloudSyncContext()?.second.orEmpty() },
      onSaveRoutine = { routine -> routineDelegate.saveRoutine(routine) },
      onSaveGroceryItem = { item -> saveGroceryItem(item) },
      onStatusBanner = ::showBanner
    )
  }

  internal val supabaseWebDelegate by lazy {
    com.example.familyos.ui.delegates.SupabaseAndWebServerDelegate(
      application = getApplication(),
      scope = viewModelScope,
      printSnapshotProvider = { buildHouseholdPrintSnapshot() },
      healthSnapshotProvider = { healthMedicineDelegate.snapshot.value },
      rolesSnapshotProvider = { rolesAndParentingDelegate.snapshot.value },
      emergencySnapshotProvider = { emergencyReadinessDelegate.snapshot.value },
      activeMemberNameProvider = { getActivePersonName() },
      onSaveGroceryItem = { item -> saveGroceryItem(item) },
      onToggleGroceryItem = { id -> toggleGroceryPurchased(id) },
      onSaveChore = { chore -> saveChore(chore) },
      onCompleteChoreById = { id ->
        chores.value.firstOrNull { it.id == id }?.let { completeOrSubmitChore(it) }
      },
      onToggleRecurringBillById = { id ->
        financeDelegate.recurringExpenses.value.firstOrNull { it.id == id }?.let {
          financeDelegate.toggleExpensePaidThisMonth(it)
        }
      },
      onLogHealthDoseById = { scheduleId, status ->
        healthMedicineDelegate.snapshot.value.schedules.firstOrNull { it.id == scheduleId }?.let { sched ->
          healthMedicineDelegate.logDose(
            schedule = sched,
            scheduledTime = sched.primaryTimeLabel,
            status = status
          )
        }
      },
      onSaveHealthSchedule = { sched -> healthMedicineDelegate.saveSchedule(sched) },
      onSaveMedicineCabinetItem = { item -> healthMedicineDelegate.saveCabinetItem(item) },
      onAdjustCabinetById = { id, delta -> healthMedicineDelegate.adjustCabinetQuantity(id, delta) },
      onTogglePreBirthItemById = { id -> rolesAndParentingDelegate.togglePreBirthChecklistItem(id) },
      onStatusBanner = ::showBanner,
      onSupabaseHouseholdActivated = { hid, name, code ->
        activateSupabasePrimaryHousehold(hid, name, code)
      },
      onSupabaseSignedOut = {
        deactivateSupabasePrimaryHousehold()
      }
    )
  }

  val supabaseCloudState: StateFlow<com.example.familyos.model.SupabaseCloudState>
    get() = supabaseWebDelegate.supabaseState

  val localWebServerState: StateFlow<com.example.familyos.model.LocalWebServerState>
    get() = supabaseWebDelegate.localWebServerState

  internal val wealthSustainabilityDelegate by lazy {
    com.example.familyos.ui.delegates.WealthSustainabilityStateDelegate(
      application = getApplication(),
      scope = viewModelScope,
      familyMembersFlow = familyMembers,
      cashFlowSummaryFlow = financeDelegate.cashFlowSummary,
      coupleMilestonesFlow = financeDelegate.milestones,
      foodWasteRecordsFlow = wasteRecords,
      activeMemberProvider = {
        familyMembers.value.firstOrNull { it.id == _activePersonId.value }
          ?: familyMembers.value.firstOrNull()
      },
      currentHouseholdIdProvider = { _householdDocId.value },
      coMemberUidsProvider = { activeCloudSyncContext()?.second.orEmpty() },
      onAwardPoints = { memberId, memberName, title, points ->
        awardRoutinePointsToLedger(memberId, memberName, title, points)
      },
      onStatusBanner = ::showBanner
    )
  }

  internal val communicationMasteryDelegate by lazy {
    com.example.familyos.ui.delegates.CommunicationMasteryStateDelegate(
      application = getApplication(),
      scope = viewModelScope,
      familyMembersFlow = familyMembers,
      activeMemberProvider = {
        familyMembers.value.firstOrNull { it.id == _activePersonId.value }
          ?: familyMembers.value.firstOrNull()
      },
      currentHouseholdIdProvider = { _householdDocId.value },
      coMemberUidsProvider = { activeCloudSyncContext()?.second.orEmpty() },
      onLogRelationshipCheckIn = { targetId, displayName, isExternal, summary ->
        quickLogRelationshipCheckIn(
          targetId = targetId,
          displayName = displayName,
          isExternalContact = isExternal,
          summary = summary
        )
      },
      onAwardPoints = { memberId, memberName, title, points ->
        awardRoutinePointsToLedger(memberId, memberName, title, points)
      },
      onStatusBanner = ::showBanner
    )
  }

  internal val familyCompassDelegate by lazy {
    com.example.familyos.ui.delegates.FamilyCompassStateDelegate(
      application = getApplication(),
      scope = viewModelScope,
      familyMembersFlow = familyMembers,
      permissionsPolicyFlow = permissionsPolicy,
      telemetryProvider = {
        val activeChores = chores.value.filter { !it.isDeleted }
        com.example.familyos.model.LiveHouseholdAdoptionTelemetry(
          recipesCount = recipes.value.size,
          plannedMealsCount = plannedMeals.value.size,
          pantryItemsCount = inventory.value.size,
          groceryItemsCount = groceryItems.value.size,
          choresCount = activeChores.size,
          completedChoresCount = activeChores.count { it.status == com.example.familyos.model.ChoreStatus.COMPLETED },
          checklistsCount = checklists.value.count { !it.archived },
          routinesCount = routines.value.count { !it.archived },
          financeAccountsCount = financeMoneyLocations.value.size,
          financeTransactionsCount = financeAccountTransactions.value.size + financeRecurringExpenses.value.size,
          wealthLessonsDone = wealthSustainabilityDelegate.snapshot.value.memberProgress.sumOf {
            it.completedLessonIds.size + it.completedChallengeIds.size
          },
          relationshipsCount = relationshipPeople.value.size,
          commPracticeCount = communicationMasteryDelegate.snapshot.value.memberProgress.sumOf {
            it.completedDrillIds.size + it.completedLessonIds.size + it.masteredPsychCardIds.size + it.roleplaySessionsCompleted
          },
          libraryBooksCount = libraryBooks.value.size,
          growthGoalsCount = growthGoals.value.size,
          householdGoalsCount = householdGoals.value.size,
          wardrobeItemsCount = wardrobeItems.value.size,
          bodyCareRoutinesCount = bodyCareRoutines.value.size,
          maintenanceTasksCount = maintenanceTasks.value.size,
          calendarEventsCount = calendarEvents.value.size,
          emergencyReadinessPercent = emergencyReadinessDelegate.readinessSummary.value.overallScore
        )
      },
      activeMemberProvider = {
        familyMembers.value.firstOrNull { it.id == _activePersonId.value }
          ?: familyMembers.value.firstOrNull()
      },
      currentHouseholdIdProvider = { _householdDocId.value },
      coMemberUidsProvider = { activeCloudSyncContext()?.second.orEmpty() },
      onAwardPoints = { memberId, memberName, title, points ->
        awardRoutinePointsToLedger(memberId, memberName, title, points)
      },
      onStatusBanner = ::showBanner
    )
  }

  internal val goalProjectDelegate by lazy {
    com.example.familyos.ui.delegates.GoalProjectStateDelegate(
      application = getApplication(),
      repository = repository,
      scope = viewModelScope,
      familyMembersProvider = { familyMembers.value },
      activeMemberProvider = {
        familyMembers.value.firstOrNull { it.id == _activePersonId.value }
          ?: familyMembers.value.firstOrNull()
      },
      signedInUidProvider = {
        (_authSessionState.value as? AuthSessionState.SignedIn)?.uid.orEmpty()
      },
      currencySymbolProvider = {
        _foodBudget.value.currencySymbol.ifBlank { _appSettings.value.currencySymbol }.ifBlank { "$" }
      },
      onSaveChecklist = { checklist -> saveChecklist(checklist) },
      onLogActivity = { category, action, summary, deepLink ->
        val sharedEventId = "act_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
        recordUnifiedActivityEvent(
          actorName = getActivePersonName(),
          category = category,
          action = action,
          summary = summary,
          deepLinkUri = deepLink,
          eventId = sharedEventId
        )
        val ctx = activeCloudSyncContext()
        if (ctx != null && isDeviceOnline.value) {
          viewModelScope.launch {
            suspendRunCatching {
              cloudWorkspaceSyncRepo.publishActivityEvent(
                householdId = ctx.first,
                actorName = getActivePersonName(),
                category = category,
                action = action,
                summary = summary,
                deepLinkUri = deepLink,
                coMemberUids = ctx.second,
                eventId = sharedEventId
              )
            }
          }
        }
      },
      onNotifySync = {
        refreshSyncDiagnostics()
        if (activeCloudSyncContext() != null) {
          if (isDeviceOnline.value) {
            viewModelScope.launch { flushSyncQueueInternal(silent = true) }
          } else {
            runCatching {
              com.example.FamilyOSApplication.enqueueUniqueSyncWorker(
                context = getApplication(),
                existingWorkPolicy = androidx.work.ExistingWorkPolicy.REPLACE
              )
            }
          }
        }
      },
      onStatusBanner = ::showBanner,
      onAwardPoints = { memberId, memberName, title, points ->
        awardChecklistPointsToLedger(memberId, memberName, title, points)
      }
    )
  }

  internal val checklistDelegate by lazy {
    com.example.familyos.ui.delegates.ChecklistStateDelegate(
      application = getApplication(),
      scope = viewModelScope,
      repository = repository,
      workspaceSyncRepo = cloudWorkspaceSyncRepo,
      authSessionState = _authSessionState,
      activePersonId = _activePersonId,
      familyMembers = familyMembers,
      chores = chores,
      bodyCareRoutines = bodyCareRoutines,
      groceryItems = groceryItems,
      maintenanceTasks = maintenanceTasks,
      wardrobeCapsules = wardrobeCapsules,
      studyAreas = studyAreas,
      householdGoals = householdGoals,
      goalProjects = goalProjects,
      projectTasks = projectTasks,
      currentActorAttribution = ::currentActorAttribution,
      onAwardChecklistPoints = { memberId, memberName, checklistTitle, points ->
        awardChecklistPointsToLedger(memberId, memberName, checklistTitle, points)
      },
      onToggleChoreStep = { chore, stepId -> toggleChoreChecklistStep(chore, stepId) },
      onToggleBodyCareStep = { routine, stepId -> toggleBodyCareRoutineStep(routine, stepId) },
      onToggleGroceryPurchased = { itemId -> toggleGroceryPurchased(itemId) },
      onToggleMaintenanceComplete = { task -> toggleMaintenanceTaskComplete(task) },
      onSaveWardrobeCapsule = { capsule -> saveWardrobeCapsule(capsule) },
      onSaveStudyArea = { area -> saveStudyArea(area) },
      onToggleProjectTaskDone = { taskId -> toggleProjectTaskDone(taskId) },
      onToggleGoalMilestone = { goalId, milestoneId -> toggleHouseholdGoalMilestone(goalId, milestoneId) },
      showBanner = ::showBanner,
      launchCloudSync = { clearEntities, cat, act, summary, deepLink, block ->
        launchCloudSync(clearEntities, cat, act, summary, deepLink, block)
      },
      onChecklistNewlyCompleted = { completedChecklist ->
        goalProjectDelegate.onLinkedChecklistCompleted(completedChecklist)
      }
    )
  }

  internal val routineDelegate by lazy {
    com.example.familyos.ui.delegates.RoutineStateDelegate(
      scope = viewModelScope,
      repository = repository,
      workspaceSyncRepo = cloudWorkspaceSyncRepo,
      authSessionState = _authSessionState,
      activePersonId = _activePersonId,
      familyMembers = familyMembers,
      recipes = recipes,
      plannedMeals = plannedMeals,
      inventory = inventory,
      groceryItems = groceryItems,
      chores = chores,
      maintenanceTasks = maintenanceTasks,
      bodyCareRoutines = bodyCareRoutines,
      outfitPlans = outfitPlans,
      studyAreas = studyAreas,
      growthGoals = growthGoals,
      projectTasks = projectTasks,
      checklists = checklists,
      relationshipPeople = relationshipPeople,
      calendarEvents = calendarEvents,
      currentActorAttribution = ::currentActorAttribution,
      onAwardRoutinePoints = { memberId, memberName, routineTitle, points ->
        awardRoutinePointsToLedger(memberId, memberName, routineTitle, points)
      },
      onQuickCompleteChore = { chore -> completeOrSubmitChore(chore) },
      onQuickCompleteBodyCare = { routine -> completeBodyCareRoutine(routine) },
      onQuickCompleteProjectTask = { taskId -> toggleProjectTaskDone(taskId) },
      onNavigateDeepLink = { uri -> handleScannedQrPayload(uri) },
      showBanner = ::showBanner,
      launchCloudSync = { clearEntities, cat, act, summary, deepLink, block ->
        launchCloudSync(clearEntities, cat, act, summary, deepLink, block)
      }
    )
  }

  internal val financeDelegate by lazy {
    com.example.familyos.ui.delegates.FinanceStateDelegate(
      scope = viewModelScope,
      financeRepo = financeRepository,
      financeCloudRepo = cloudWorkspaceSyncRepo.financeCloudRepo,
      authSessionState = _authSessionState,
      householdAccessState = _householdAccessState,
      activePersonId = _activePersonId,
      familyMembers = familyMembers,
      foodBudget = _foodBudget,
      groceryItems = groceryItems,
      giftBudgetPlan = giftBudgetPlan,
      currentActorAttribution = ::currentActorAttribution,
      onPublishCloudActivity = { clearEntities, cat, act, summary, deepLink, block ->
        launchCloudSync(clearEntities, cat, act, summary, deepLink, block)
      },
      activeCloudContext = ::activeCloudSyncContext,
      onClearSyncQueueEntity = { entityType, entityId ->
        repository.clearQueuedOperationsForEntity(entityType, entityId)
      },
      onRedeemChorePointsForAllowance = { memberId, memberName, title, delta ->
        recordChorePointAdjustmentToLedger(memberId, memberName, title, delta)
      },
      showBanner = ::showBanner,
      deviceNotificationPrefs = _deviceNotificationPrefs,
      actorGovernance = actorGovernance,
      onSyncMemberFinanceAccessToPolicy = { accessMember ->
        val memberId = accessMember.familyMemberId.ifBlank { accessMember.id }
        val matchMember = familyMembers.value.firstOrNull {
          it.id == memberId || (accessMember.memberUid.isNotBlank() && it.linkedUid == accessMember.memberUid)
        }
        if (matchMember != null) {
          val current = _permissionsPolicy.value
          val existingProfile = current.resolveProfile(matchMember, accessMember.memberUid, isFoundingCreator = false)
          val updatedProfile = existingProfile.withFinanceAccessMember(accessMember)
          val nextPolicy = current.copy(
            profilesByMemberId = current.profilesByMemberId + (matchMember.id to updatedProfile)
          )
          persistAndSyncPermissionsPolicy(
            updatedPolicy = nextPolicy,
            activitySummary = "Synced Finance & Home Bank access for ${matchMember.name}"
          )
        }
      }
    )
  }

  internal val wardrobeBodyCareDelegate by lazy {
    com.example.familyos.ui.delegates.WardrobeBodyCareStateDelegate(
      application = getApplication(),
      scope = viewModelScope,
      repository = repository,
      workspaceSyncRepo = cloudWorkspaceSyncRepo,
      householdRepo = cloudHouseholdRepo,
      authSessionState = _authSessionState,
      familyMembers = familyMembers,
      selectedDate = selectedDate,
      appSettings = appSettings,
      reminderSettings = reminderSettings,
      actorGovernance = actorGovernance,
      currentUidOrEmpty = ::currentUidOrEmpty,
      currentActorAttribution = ::currentActorAttribution,
      requireSpaceCreate = ::requireSpaceCreate,
      requireSpaceCheckOff = ::requireSpaceCheckOff,
      requireSpaceEdit = ::requireSpaceEdit,
      requireSpaceDelete = ::requireSpaceDelete,
      isCurrentActorOwnerOrAdmin = ::isCurrentActorOwnerOrAdmin,
      showBanner = ::showBanner,
      launchCloudSync = { clearEntities, cat, act, summary, deepLink, block ->
        launchCloudSync(clearEntities, cat, act, summary, deepLink, block)
      }
    )
  }

  internal val governanceBrandingDelegate by lazy {
    com.example.familyos.ui.delegates.GovernanceBrandingStateDelegate(
      application = getApplication(),
      scope = viewModelScope,
      repository = repository,
      settingsStorageManager = settingsStorageManager,
      workspaceSyncRepo = cloudWorkspaceSyncRepo,
      householdRepo = cloudHouseholdRepo,
      permissionsPolicy = _permissionsPolicy,
      householdAdminUids = _householdAdminUids,
      approvedMemberUids = _approvedMemberUids,
      householdDocId = _householdDocId,
      authSessionState = _authSessionState,
      creatorAuthority = _creatorAuthority,
      pendingHomeIconPinPrompt = _pendingHomeIconPinPrompt,
      actorGovernance = actorGovernance,
      appBranding = appBranding,
      getHandledLauncherIconRevision = { handledLauncherIconRevision },
      setHandledLauncherIconRevision = { handledLauncherIconRevision = it },
      getAppliedResetEpochMillis = { appliedResetEpochMillis },
      setAppliedResetEpochMillis = { appliedResetEpochMillis = it },
      primaryMemberIdForUid = ::primaryMemberIdForUid,
      getActivePersonName = ::getActivePersonName,
      resolveActiveMoodLauncherColors = ::resolveActiveMoodLauncherColors,
      syncLauncherIconPresetIfNeeded = ::syncLauncherIconPresetIfNeeded,
      persistAndSyncPermissionsPolicy = { policy, summary ->
        persistAndSyncPermissionsPolicy(updatedPolicy = policy, activitySummary = summary)
      },
      activeCloudSyncContext = ::activeCloudSyncContext,
      onApplySettingsResetBundle = { nextApp, nextReminders, nextBudget ->
        _appSettings.value = nextApp
        _reminderSettings.value = nextReminders
        _foodBudget.value = nextBudget
        persistMeasurementSystem(nextApp.measurementSystem)
        _autoGenerateMealChoresEnabled.value = nextApp.autoGenerateMealChores
        persistAutoGenerateMealChoresEnabled(nextApp.autoGenerateMealChores)
      },
      onClearKitchenUiFilters = {
        _recipeSearchQuery.value = ""
        _selectedRecipeCategory.value = null
        _selectedLocation.value = null
        _selectedRecipe.value = null
        _activeCookingMeal.value = null
      },
      rearmAllAlarms = ::rearmAllAlarmsInternal,
      refreshStorageAudit = ::refreshStorageAuditInternal,
      onRecordAdminAudit = ::recordAdminAuditLog,
      onSyncFinanceAccessMember = { accessMember ->
        financeDelegate.syncFinanceAccessMemberFromGovernance(accessMember)
      },
      showBanner = ::showBanner
    )
  }

  internal val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

  // Real-time connectivity state for offline-first Room persistence
  val isDeviceOnline: StateFlow<Boolean> =
    (application as? com.example.FamilyOSApplication)?.isDeviceOnline
      ?: MutableStateFlow(true).asStateFlow()

  // Navigation state
  internal val _activeSpace = MutableStateFlow(SpaceWorkspace.KITCHEN)
  val activeSpace: StateFlow<SpaceWorkspace> = _activeSpace.asStateFlow()

  internal val _currentTab = MutableStateFlow(0)
  val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

  internal val _activeSubScreen = MutableStateFlow<SubScreen?>(null)
  val activeSubScreen: StateFlow<SubScreen?> = _activeSubScreen.asStateFlow()

  internal val _requestedKitchenSubTab = MutableStateFlow<Int?>(null)
  val requestedKitchenSubTab: StateFlow<Int?> = _requestedKitchenSubTab.asStateFlow()

  internal val _requestedImporterFromDeepLink = MutableStateFlow(false)
  val requestedImporterFromDeepLink: StateFlow<Boolean> = _requestedImporterFromDeepLink.asStateFlow()

  private val _requestedImporterTab = MutableStateFlow<Int?>(null)
  val requestedImporterTab: StateFlow<Int?> = _requestedImporterTab.asStateFlow()

  // Selected date for calendar view
  internal val _selectedDate = MutableStateFlow(dateFormat.format(Date()))
  val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

  // Detail / Cooking selection
  internal val _selectedRecipe = MutableStateFlow<Recipe?>(null)
  val selectedRecipe: StateFlow<Recipe?> = _selectedRecipe.asStateFlow()

  internal val _activeCookingMeal = MutableStateFlow<PlannedMeal?>(null)
  val activeCookingMeal: StateFlow<PlannedMeal?> = _activeCookingMeal.asStateFlow()

  // Cooking Timers
  internal val _cookingTimers = MutableStateFlow<List<CookingTimerState>>(emptyList())
  val cookingTimers: StateFlow<List<CookingTimerState>> = _cookingTimers.asStateFlow()
  internal var timerJob: Job? = null

  // PDF AI & Samsung Food Recipe Extraction State
  internal val _importExtractionState = MutableStateFlow<RecipeImportExtractionUiState>(RecipeImportExtractionUiState.Idle)
  val importExtractionState: StateFlow<RecipeImportExtractionUiState> = _importExtractionState.asStateFlow()

  internal val _recipePhotoUpdatingIds = MutableStateFlow<Set<String>>(emptySet())
  val recipePhotoUpdatingIds: StateFlow<Set<String>> = _recipePhotoUpdatingIds.asStateFlow()
  internal var importExtractionJob: Job? = null

  // Filters & Search
  private val _recipeSearchQuery = MutableStateFlow("")
  val recipeSearchQuery: StateFlow<String> = _recipeSearchQuery.asStateFlow()

  private val _selectedRecipeCategory = MutableStateFlow<RecipeCategory?>(null)
  val selectedRecipeCategory: StateFlow<RecipeCategory?> = _selectedRecipeCategory.asStateFlow()

  private val _selectedLocation = MutableStateFlow<StorageLocation?>(null)
  val selectedLocation: StateFlow<StorageLocation?> = _selectedLocation.asStateFlow()

  private val _activeMemberFilterId = MutableStateFlow<String?>(null)
  val activeMemberFilterId: StateFlow<String?> = _activeMemberFilterId.asStateFlow()

  // Multi-User Collaboration & Cloud Household State
  private val authPrefs by lazy {
    application.getSharedPreferences("familyos_auth_prefs", Context.MODE_PRIVATE)
  }

  private fun readPreferGuestOnLaunch(): Boolean {
    return runCatching { authPrefs.getBoolean("prefer_guest_mode", false) }.getOrDefault(false)
  }

  internal fun persistPreferGuestOnLaunch(preferGuest: Boolean) {
    runCatching {
      authPrefs.edit().putBoolean("prefer_guest_mode", preferGuest).apply()
    }
  }

  private fun readHasActiveLocalAccount(): Boolean {
    return runCatching { authPrefs.getBoolean("has_active_local_account", false) }.getOrDefault(false)
  }

  internal fun persistHasActiveLocalAccount(hasActive: Boolean) {
    runCatching {
      authPrefs.edit().putBoolean("has_active_local_account", hasActive).apply()
    }
  }

  private fun readSavedMeasurementSystem(): com.example.familyos.model.MeasurementSystemPreference {
    val raw = runCatching { authPrefs.getString("measurement_system", null) }.getOrNull()
    return com.example.familyos.model.MeasurementSystemPreference.entries.firstOrNull {
      it.name == raw
    } ?: com.example.familyos.model.MeasurementSystemPreference.IMPERIAL
  }

  internal fun persistMeasurementSystem(system: com.example.familyos.model.MeasurementSystemPreference) {
    runCatching {
      authPrefs.edit().putString("measurement_system", system.name).apply()
    }
  }

  internal fun readSavedHouseholdName(uid: String?): String? {
    val key = if (uid.isNullOrBlank()) "household_name_guest" else "household_name_$uid"
    return runCatching { authPrefs.getString(key, null)?.trim()?.takeIf { it.isNotBlank() } }.getOrNull()
  }

  internal fun persistHouseholdName(uid: String?, name: String) {
    val key = if (uid.isNullOrBlank()) "household_name_guest" else "household_name_$uid"
    runCatching { authPrefs.edit().putString(key, name.trim()).apply() }
  }

  private fun readSavedActivePersonId(uid: String?): String? {
    val key = if (uid.isNullOrBlank()) "active_person_guest" else "active_person_$uid"
    return runCatching { authPrefs.getString(key, null)?.trim()?.takeIf { it.isNotBlank() } }.getOrNull()
  }

  internal fun persistActivePersonId(uid: String?, memberId: String) {
    val key = if (uid.isNullOrBlank()) "active_person_guest" else "active_person_$uid"
    runCatching { authPrefs.edit().putString(key, memberId).apply() }
  }

  internal fun readCachedApprovedHouseholdId(uid: String): String? {
    return runCatching { authPrefs.getString("approved_household_id_$uid", null)?.takeIf { it.isNotBlank() } }.getOrNull()
  }

  internal fun readCachedApprovedHouseholdCode(uid: String): String? {
    return runCatching { authPrefs.getString("approved_household_code_$uid", null)?.takeIf { it.isNotBlank() } }.getOrNull()
  }

  internal fun readCachedApprovedIsCreator(uid: String): Boolean {
    return runCatching { authPrefs.getBoolean("approved_household_is_creator_$uid", false) }.getOrDefault(false)
  }

  private fun readHouseholdUpdateAlertsEnabled(): Boolean {
    return runCatching { authPrefs.getBoolean("household_update_alerts_enabled", true) }.getOrDefault(true)
  }

  internal fun persistHouseholdUpdateAlertsEnabled(enabled: Boolean) {
    runCatching { authPrefs.edit().putBoolean("household_update_alerts_enabled", enabled).apply() }
  }

  private fun readAutoGenerateMealChoresEnabled(): Boolean {
    return runCatching { authPrefs.getBoolean("auto_generate_meal_chores", true) }.getOrDefault(true)
  }

  internal fun persistAutoGenerateMealChoresEnabled(enabled: Boolean) {
    runCatching { authPrefs.edit().putBoolean("auto_generate_meal_chores", enabled).apply() }
  }

  internal fun persistApprovedHouseholdCache(
    uid: String,
    householdId: String,
    inviteCode: String,
    isCreator: Boolean,
    memberUids: List<String> = _approvedMemberUids.value
  ) {
    val normalizedMembers = (listOf(uid) + memberUids).filter { it.isNotBlank() }.distinct().take(10)
    runCatching {
      authPrefs.edit()
        .putString("approved_household_id_$uid", householdId)
        .putString("approved_household_code_$uid", inviteCode)
        .putBoolean("approved_household_is_creator_$uid", isCreator)
        .putString("approved_member_uids_$uid", normalizedMembers.joinToString(","))
        .apply()
    }
  }

  internal fun clearApprovedHouseholdCache(uid: String) {
    runCatching {
      authPrefs.edit()
        .remove("approved_household_id_$uid")
        .remove("approved_household_code_$uid")
        .remove("approved_household_is_creator_$uid")
        .remove("approved_member_uids_$uid")
        .apply()
    }
  }

  internal fun primaryMemberIdForUid(uid: String): String = "user_${uid.take(20)}"

  internal val _rememberGuestOnLaunch = MutableStateFlow(readPreferGuestOnLaunch())
  val rememberGuestOnLaunch: StateFlow<Boolean> = _rememberGuestOnLaunch.asStateFlow()

  private val initialFirebaseUser: FirebaseUser? = runCatching { Firebase.auth.currentUser }.getOrNull()
  private val initialDisplayName: String? = initialFirebaseUser?.let { performResolveGoogleDisplayName(it) }
  private val initialCachedHouseholdId: String? = initialFirebaseUser?.let { readCachedApprovedHouseholdId(it.uid) }
  private val initialCachedInviteCode: String? = initialFirebaseUser?.let { readCachedApprovedHouseholdCode(it.uid) }
  private val initialCachedIsCreator: Boolean = initialFirebaseUser?.let { readCachedApprovedIsCreator(it.uid) } ?: false

  internal val _activePersonId = MutableStateFlow(
    if (initialFirebaseUser != null) {
      readSavedActivePersonId(initialFirebaseUser.uid) ?: primaryMemberIdForUid(initialFirebaseUser.uid)
    } else {
      readSavedActivePersonId(null) ?: "mem_1"
    }
  )
  val activePersonId: StateFlow<String> = _activePersonId.asStateFlow()

  internal val _creatorAuthority = MutableStateFlow(
    if (initialFirebaseUser != null && initialDisplayName != null) {
      com.example.familyos.model.HouseholdCreatorAuthority(
        creatorMemberId = primaryMemberIdForUid(initialFirebaseUser.uid),
        creatorMemberName = initialDisplayName,
        creatorGoogleUid = if (initialCachedIsCreator) initialFirebaseUser.uid else null,
        creatorGoogleEmail = if (initialCachedIsCreator) initialFirebaseUser.email else null,
        foundingInviteCode = initialCachedInviteCode ?: "",
        isJoinedExternalHousehold = initialCachedHouseholdId != null && !initialCachedIsCreator
      )
    } else {
      com.example.familyos.model.HouseholdCreatorAuthority(
        creatorMemberId = "mem_1",
        creatorMemberName = "Household Admin",
        foundingInviteCode = "FAM-LOCAL"
      )
    }
  )
  val creatorAuthority: StateFlow<com.example.familyos.model.HouseholdCreatorAuthority> = _creatorAuthority.asStateFlow()

  internal val _currentUserEmail = MutableStateFlow(initialFirebaseUser?.email)
  val currentUserEmail: StateFlow<String?> = _currentUserEmail.asStateFlow()

  internal val _currentUserName = MutableStateFlow(initialDisplayName)
  val currentUserName: StateFlow<String?> = _currentUserName.asStateFlow()

  internal val _householdInviteCode = MutableStateFlow(initialCachedInviteCode ?: "")
  val householdInviteCode: StateFlow<String> = _householdInviteCode.asStateFlow()

  internal val _householdDocId = MutableStateFlow(initialCachedHouseholdId ?: "")

  internal val _householdName = MutableStateFlow(
    if (initialFirebaseUser != null && initialDisplayName != null) {
      readSavedHouseholdName(initialFirebaseUser.uid) ?: performDefaultHouseholdNameFor(initialDisplayName)
    } else {
      readSavedHouseholdName(null) ?: "Family Kitchen"
    }
  )
  val householdName: StateFlow<String> = _householdName.asStateFlow()

  internal val _householdAccessState = MutableStateFlow<HouseholdAccessState>(
    when {
      initialFirebaseUser == null -> HouseholdAccessState.GuestLocal
      initialCachedHouseholdId != null -> HouseholdAccessState.ApprovedMember(
        householdId = initialCachedHouseholdId,
        householdName = _householdName.value,
        inviteCode = initialCachedInviteCode.orEmpty(),
        isCreator = initialCachedIsCreator
      )
      else -> HouseholdAccessState.CheckingMembership
    }
  )
  val householdAccessState: StateFlow<HouseholdAccessState> = _householdAccessState.asStateFlow()

  internal val _pendingJoinRequests = MutableStateFlow<List<CloudHouseholdMembership>>(emptyList())
  val pendingJoinRequests: StateFlow<List<CloudHouseholdMembership>> = _pendingJoinRequests.asStateFlow()

  internal val _approvedCloudMemberships = MutableStateFlow<List<CloudHouseholdMembership>>(emptyList())
  val approvedCloudMemberships: StateFlow<List<CloudHouseholdMembership>> = _approvedCloudMemberships.asStateFlow()

  internal val _approvedMemberUids = MutableStateFlow<List<String>>(
    listOfNotNull(initialFirebaseUser?.uid)
  )

  internal val _householdAdminUids = MutableStateFlow<List<String>>(
    if (initialFirebaseUser != null && initialCachedIsCreator) listOf(initialFirebaseUser.uid) else emptyList()
  )
  val householdAdminUids: StateFlow<List<String>> = _householdAdminUids.asStateFlow()

  internal val _permissionsPolicy = MutableStateFlow(HouseholdPermissionsPolicy())
  val permissionsPolicy: StateFlow<HouseholdPermissionsPolicy> = _permissionsPolicy.asStateFlow()
  internal val _householdInvitesLocked = MutableStateFlow(false)
  val householdInvitesLocked: StateFlow<Boolean> = _householdInvitesLocked.asStateFlow()
  internal val _isTransferringOwnership = MutableStateFlow(false)
  val isTransferringOwnership: StateFlow<Boolean> = _isTransferringOwnership.asStateFlow()
  val appBranding: StateFlow<AppBrandingConfig> = _permissionsPolicy
    .map { it.appBranding.sanitized() }
    .stateIn(viewModelScope, SharingStarted.Eagerly, AppBrandingConfig())
  private val _pendingHomeIconPinPrompt = MutableStateFlow<AppBrandingConfig?>(null)
  val pendingHomeIconPinPrompt: StateFlow<AppBrandingConfig?> = _pendingHomeIconPinPrompt.asStateFlow()
  private val _activeDeviceLauncherIcon = MutableStateFlow(
    AppBrandingController.getDevicePreferredLauncherIconPreset(application)
      ?: AppBrandingController.readActiveLauncherIconPreset(application)
  )
  val activeDeviceLauncherIcon: StateFlow<LauncherIconPreset> = _activeDeviceLauncherIcon.asStateFlow()
  private var lastAppliedLauncherPreset: LauncherIconPreset? = null
  internal var appliedResetEpochMillis: Long = 0L
  private var handledLauncherIconRevision: Long = 0L

  internal var cloudGroceryListenerJob: Job? = null
  internal var cloudRecipesListenerJob: Job? = null
  internal var cloudMealsListenerJob: Job? = null
  internal var cloudInventoryListenerJob: Job? = null
  internal var cloudMovementsListenerJob: Job? = null
  internal var cloudWasteListenerJob: Job? = null
  internal var cloudProfilesListenerJob: Job? = null
  internal var cloudWorkspaceSettingsListenerJob: Job? = null
  internal var cloudPermissionsListenerJob: Job? = null
  internal var cloudActivityListenerJob: Job? = null
  internal var cloudChoresListenerJob: Job? = null
  internal var cloudChoreRewardsListenerJob: Job? = null
  internal var cloudChoreLogsListenerJob: Job? = null
  internal var cloudChoreSuppliesListenerJob: Job? = null
  internal var cloudWardrobeItemsListenerJob: Job? = null
  internal var cloudOutfitsListenerJob: Job? = null
  internal var cloudCapsulesListenerJob: Job? = null
  internal var cloudBodyRoutinesListenerJob: Job? = null
  internal var cloudBodyProductsListenerJob: Job? = null
  internal var cloudBodyLogsListenerJob: Job? = null
  internal var cloudWishlistListenerJob: Job? = null
  internal var cloudMaintenanceTasksListenerJob: Job? = null
  internal var cloudMaintenanceLogsListenerJob: Job? = null
  internal var cloudHouseholdNotesListenerJob: Job? = null
  internal var cloudCalendarEventsListenerJob: Job? = null
  internal var cloudRelationshipPeopleListenerJob: Job? = null
  internal var cloudRelationshipLinksListenerJob: Job? = null
  internal var cloudRelationshipInteractionsListenerJob: Job? = null
  internal var cloudRelationshipMilestonesListenerJob: Job? = null
  internal var cloudExternalContactsListenerJob: Job? = null
  internal var cloudLibraryBooksListenerJob: Job? = null
  internal var cloudStudyAreasListenerJob: Job? = null
  internal var cloudGrowthGoalsListenerJob: Job? = null
  internal var cloudStudySessionsListenerJob: Job? = null
  internal var cloudStudyNotesListenerJob: Job? = null
  internal var cloudChecklistsListenerJob: Job? = null
  internal var cloudChecklistRunsListenerJob: Job? = null
  internal var cloudGoalsListenerJob: Job? = null
  internal var cloudGoalProjectsListenerJob: Job? = null
  internal var cloudProjectTasksListenerJob: Job? = null
  internal var cloudRoutinesListenerJob: Job? = null
  internal var cloudRoutineRunsListenerJob: Job? = null
  internal var cloudAdminAuditListenerJob: Job? = null
  internal val cloudFinancePrivateJobs = mutableListOf<Job>()
  internal val cloudFinanceSharedJobs = mutableListOf<Job>()
  internal val wishlistAuditJobs = mutableMapOf<SpaceWorkspace, Job>()
  internal var userMembershipListenerJob: Job? = null
  internal var creatorRequestsListenerJob: Job? = null
  internal var liveHouseholdListenerJob: Job? = null
  internal var guestBypassedThisSession: Boolean = false
  internal var activitySessionStartMillis: Long = System.currentTimeMillis()
  internal var activityInitialSnapshotLoaded: Boolean = false
  internal val notifiedActivityIds = mutableSetOf<String>()

  internal val _authSessionState = MutableStateFlow(
    if (initialFirebaseUser != null && initialDisplayName != null) {
      AuthSessionState.SignedIn(
        uid = initialFirebaseUser.uid,
        email = initialFirebaseUser.email ?: "Signed In",
        displayName = initialDisplayName,
        photoUrl = initialFirebaseUser.photoUrl?.toString()
      )
    } else {
      AuthSessionState.GuestLocal(rememberGuestOnLaunch = _rememberGuestOnLaunch.value)
    }
  )
  val authSessionState: StateFlow<AuthSessionState> = _authSessionState.asStateFlow()

  internal val _showSignInGate = MutableStateFlow(
    AuthSessionPolicy.shouldShowSignInGateOnLaunch(
      isSignedIn = initialFirebaseUser != null || readHasActiveLocalAccount(),
      rememberGuestOnLaunch = _rememberGuestOnLaunch.value,
      guestBypassedThisSession = false
    )
  )
  val showSignInGate: StateFlow<Boolean> = _showSignInGate.asStateFlow()

  // Feedback banner
  private val _bannerMessage = MutableStateFlow<String?>(null)
  val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

  // Sync state & Live Household Activity Feed
  internal val _syncStatus = MutableStateFlow(
    if (initialFirebaseUser != null) "Cloud Synced" else "Shared Household (Local)"
  )
  val syncStatus: StateFlow<String> = _syncStatus.asStateFlow()

  internal val _activeLocalAccount = MutableStateFlow<com.example.familyos.domain.LocalAccountSummary?>(null)
  val activeLocalAccount: StateFlow<com.example.familyos.domain.LocalAccountSummary?> =
    _activeLocalAccount.asStateFlow()

  val localAccounts: StateFlow<List<com.example.familyos.domain.LocalAccountSummary>> =
    repository.allLocalAccounts.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyList()
    )

  internal val _cloudActivityFeed = MutableStateFlow<List<HouseholdActivityEvent>>(emptyList())
  internal val _activityClearedBeforeMillis = MutableStateFlow(0L)
  internal val _isClearingActivityLog = MutableStateFlow(false)
  val isClearingActivityLog: StateFlow<Boolean> = _isClearingActivityLog.asStateFlow()

  val householdActivityFeed: StateFlow<List<HouseholdActivityEvent>> = combine(
    repository.allLocalActivityEvents,
    _cloudActivityFeed,
    _activityClearedBeforeMillis
  ) { localEvents, cloudEvents, clearedBefore ->
    (cloudEvents + localEvents)
      .asSequence()
      .filter { it.timestampMillis > clearedBefore }
      .distinctBy { it.id }
      .sortedByDescending { it.timestampMillis }
      .take(80)
      .toList()
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  internal val _householdUpdateAlertsEnabled = MutableStateFlow(readHouseholdUpdateAlertsEnabled())
  val householdUpdateAlertsEnabled: StateFlow<Boolean> = _householdUpdateAlertsEnabled.asStateFlow()

  internal val _autoGenerateMealChoresEnabled = MutableStateFlow(readAutoGenerateMealChoresEnabled())
  val autoGenerateMealChoresEnabled: StateFlow<Boolean> = _autoGenerateMealChoresEnabled.asStateFlow()

  internal val _isSyncingNow = MutableStateFlow(false)
  internal val _lastSyncedAtMillis = MutableStateFlow(supabaseSyncEngine.readLastSyncedAtMillis())
  internal val _lastSyncError = MutableStateFlow<String?>(null)

  internal val _syncDiagnostics = MutableStateFlow(SyncDiagnosticsState())
  val syncDiagnostics: StateFlow<SyncDiagnosticsState> = _syncDiagnostics.asStateFlow()

  internal val _databaseHealthReport = MutableStateFlow<com.example.familyos.data.local.DatabaseHealthReport?>(null)
  val databaseHealthReport: StateFlow<com.example.familyos.data.local.DatabaseHealthReport?> =
    _databaseHealthReport.asStateFlow()

  internal val _isRepairingDatabase = MutableStateFlow(false)
  val isRepairingDatabase: StateFlow<Boolean> = _isRepairingDatabase.asStateFlow()

  internal val _lastDatabaseRepairSummary = MutableStateFlow<com.example.familyos.data.local.DatabaseRepairSummary?>(null)
  val lastDatabaseRepairSummary: StateFlow<com.example.familyos.data.local.DatabaseRepairSummary?> =
    _lastDatabaseRepairSummary.asStateFlow()

  // Budget state
  internal val _foodBudget = MutableStateFlow(FoodBudget())
  val foodBudget: StateFlow<FoodBudget> = _foodBudget.asStateFlow()

  // Device-local notification preferences
  internal val _deviceNotificationPrefs = MutableStateFlow(
    com.example.familyos.model.DeviceNotificationPreferences()
  )
  val deviceNotificationPrefs: StateFlow<com.example.familyos.model.DeviceNotificationPreferences> =
    _deviceNotificationPrefs.asStateFlow()

  // Reminder & Google Calendar settings state
  internal val _reminderSettings = MutableStateFlow(com.example.familyos.model.ReminderSettings())
  val reminderSettings: StateFlow<com.example.familyos.model.ReminderSettings> = _reminderSettings.asStateFlow()

  // Two-Way Calendar Sync & Smart Email Composer state
  internal val _calendarSyncPrefs = MutableStateFlow(com.example.familyos.model.CalendarSyncModulePreferences())
  val calendarSyncPrefs: StateFlow<com.example.familyos.model.CalendarSyncModulePreferences> =
    _calendarSyncPrefs.asStateFlow()

  internal val _emailRecipientPresets = MutableStateFlow(
    com.example.familyos.model.EmailRecipientPresetSerializer.defaultPresets()
  )
  val emailRecipientPresets: StateFlow<List<com.example.familyos.model.EmailRecipientPreset>> =
    _emailRecipientPresets.asStateFlow()

  internal val _deviceCalendars = MutableStateFlow<List<com.example.familyos.model.DeviceCalendarAccount>>(emptyList())
  val deviceCalendars: StateFlow<List<com.example.familyos.model.DeviceCalendarAccount>> =
    _deviceCalendars.asStateFlow()

  internal val _importedDeviceEvents = MutableStateFlow<List<com.example.familyos.model.ImportedDeviceCalendarEvent>>(emptyList())
  val importedDeviceEvents: StateFlow<List<com.example.familyos.model.ImportedDeviceCalendarEvent>> =
    _importedDeviceEvents.asStateFlow()

  internal val _calendarConflicts = MutableStateFlow<List<com.example.familyos.model.CalendarConflictWarning>>(emptyList())
  val calendarConflicts: StateFlow<List<com.example.familyos.model.CalendarConflictWarning>> =
    _calendarConflicts.asStateFlow()

  internal val _isCalendarSyncing = MutableStateFlow(false)
  val isCalendarSyncing: StateFlow<Boolean> = _isCalendarSyncing.asStateFlow()

  // App Settings & Active Settings Submenu Tab
  internal val _appSettings = MutableStateFlow(
    com.example.familyos.model.AppSettings(
      measurementSystem = readSavedMeasurementSystem()
    )
  )
  val appSettings: StateFlow<com.example.familyos.model.AppSettings> = _appSettings.asStateFlow()

  private val _activeSettingsTab = MutableStateFlow(com.example.familyos.model.SettingsSubmenuTab.APPEARANCE_CARDS)
  val activeSettingsTab: StateFlow<com.example.familyos.model.SettingsSubmenuTab> = _activeSettingsTab.asStateFlow()

  internal var lastBackupTimestampMillis: Long = 0L
  private val _deviceStorageSummary = MutableStateFlow(DeviceStorageSummary())
  val deviceStorageSummary: StateFlow<DeviceStorageSummary> = _deviceStorageSummary.asStateFlow()

  // Repository Flows
  val adminAuditLogs: StateFlow<List<AdminAuditLogEntry>> = repository.adminAuditLogs.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
  )

  val recipes: StateFlow<List<Recipe>> = repository.allRecipes.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
  )

  val plannedMeals: StateFlow<List<PlannedMeal>> = repository.allPlannedMeals.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
  )

  val inventory: StateFlow<List<InventoryItem>> = repository.allInventory.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
  )

  val groceryItems: StateFlow<List<GroceryItem>> = repository.allGroceryItems.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
  )

  val familyMembers: StateFlow<List<FamilyMember>> = repository.allMembers.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
  )

  val wasteRecords: StateFlow<List<FoodWasteRecord>> = repository.allWasteRecords.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
  )

  val movements: StateFlow<List<InventoryMovement>> = repository.allMovements.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
  )

  val chores: StateFlow<List<HouseholdChore>> = repository.allChores.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
  )

  val choreRewards: StateFlow<List<ChoreReward>> = repository.allChoreRewards.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
  )

  val choreLogs: StateFlow<List<ChoreActivityLog>> = repository.allChoreLogs.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
  )

  val choreSupplies: StateFlow<List<ChoreSupplyItem>> = repository.allChoreSupplies.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
  )

  internal val _choreUndoToast = MutableStateFlow<ChoreUndoToastState?>(null)
  val choreUndoToast: StateFlow<ChoreUndoToastState?> = _choreUndoToast.asStateFlow()

  fun dismissChoreUndoToast() {
    _choreUndoToast.value = null
  }

  fun executeChoreUndoToast() {
    val current = _choreUndoToast.value ?: return
    _choreUndoToast.value = null
    when (current.kind) {
      ChoreUndoActionKind.SOFT_DELETE -> restoreDeletedChore(current.choreId)
      ChoreUndoActionKind.COMPLETION -> {
        viewModelScope.launch {
          val match = repository.getCurrentChoresSnapshot().firstOrNull { it.id == current.choreId }
          if (match != null) {
            undoChoreCompletion(match)
          }
        }
      }
    }
  }

  val wardrobeItems: StateFlow<List<WardrobeItem>> get() = wardrobeBodyCareDelegate.wardrobeItems
  val outfitPlans: StateFlow<List<OutfitPlan>> get() = wardrobeBodyCareDelegate.outfitPlans
  val wardrobeCapsules: StateFlow<List<WardrobeCapsule>> get() = wardrobeBodyCareDelegate.wardrobeCapsules
  val bodyCareRoutines: StateFlow<List<BodyCareRoutine>> get() = wardrobeBodyCareDelegate.bodyCareRoutines
  val bodyCareProducts: StateFlow<List<BodyCareProduct>> get() = wardrobeBodyCareDelegate.bodyCareProducts
  val bodyCareLogs: StateFlow<List<BodyCareLog>> get() = wardrobeBodyCareDelegate.bodyCareLogs

  val wishlistItems: StateFlow<List<WishlistItem>> =
    combine(repository.allWishlistItems, _authSessionState) { items, auth ->
      val uid = (auth as? AuthSessionState.SignedIn)?.uid
      items.filter { WardrobeBodyCareEngine.isVisibleToUser(it.isPrivate, it.ownerUid, uid) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val maintenanceTasks: StateFlow<List<com.example.familyos.model.MaintenanceTask>>
    get() = householdSuiteDelegate.maintenanceTasks
  val maintenanceServiceLogs: StateFlow<List<com.example.familyos.model.MaintenanceServiceLog>>
    get() = householdSuiteDelegate.maintenanceServiceLogs
  val householdNotes: StateFlow<List<com.example.familyos.model.HouseholdNote>>
    get() = householdSuiteDelegate.householdNotes
  val calendarEvents: StateFlow<List<com.example.familyos.model.FamilyCalendarEvent>>
    get() = householdSuiteDelegate.calendarEvents

  val relationshipPeople: StateFlow<List<com.example.familyos.model.RelationshipPerson>>
    get() = relationshipDelegate.people
  val relationshipLinks: StateFlow<List<com.example.familyos.model.RelationshipLink>>
    get() = relationshipDelegate.links
  val relationshipInteractions: StateFlow<List<com.example.familyos.model.RelationshipInteractionLog>>
    get() = relationshipDelegate.interactions
  val relationshipMilestones: StateFlow<List<com.example.familyos.model.RelationshipMilestone>>
    get() = relationshipDelegate.milestones
  val externalContacts: StateFlow<List<com.example.familyos.model.ExternalContact>>
    get() = relationshipDelegate.externalContacts
  val relationshipsSelectedTab: StateFlow<com.example.familyos.ui.delegates.RelationshipsTab>
    get() = relationshipDelegate.selectedTab
  val relationshipsSearchQuery: StateFlow<String>
    get() = relationshipDelegate.searchQuery
  val relationshipsCategoryFilter: StateFlow<com.example.familyos.model.RelationshipCategory?>
    get() = relationshipDelegate.selectedCategoryFilter
  val relationshipsTagFilter: StateFlow<String?>
    get() = relationshipDelegate.selectedTagFilter
  val relationshipsEmergencyOnly: StateFlow<Boolean>
    get() = relationshipDelegate.emergencyOnlyFilter
  val upcomingRelationshipDates: StateFlow<List<com.example.familyos.domain.UpcomingRelationshipDate>>
    get() = relationshipDelegate.upcomingDates
  val giftBudgetPlan: StateFlow<com.example.familyos.domain.GiftBudgetPlan>
    get() = relationshipDelegate.giftBudgetPlan
  val overdueRelationshipCheckIns: StateFlow<List<com.example.familyos.domain.OverdueCheckInAlert>>
    get() = relationshipDelegate.overdueCheckIns
  val familyTreeGenerations: StateFlow<List<com.example.familyos.domain.GenerationGroup>>
    get() = relationshipDelegate.familyTreeGenerations
  val relationshipHealthSummary: StateFlow<com.example.familyos.domain.RelationshipHealthSummary>
    get() = relationshipDelegate.healthSummary
  val relationshipAllTags: StateFlow<List<String>>
    get() = relationshipDelegate.allTags

  val printCenterSelectedSheets: StateFlow<List<com.example.familyos.model.PrintableSheetType>>
    get() = printCenterDelegate.selectedSheets
  val printCenterActivePreset: StateFlow<com.example.familyos.model.PrintPacketPreset?>
    get() = printCenterDelegate.activePreset
  val printCenterRenderOptions: StateFlow<com.example.familyos.model.PrintRenderOptions>
    get() = printCenterDelegate.renderOptions
  val printCenterActivePreviewIndex: StateFlow<Int>
    get() = printCenterDelegate.activePreviewIndex
  val quickPrintRequest: StateFlow<com.example.familyos.ui.delegates.QuickPrintSheetRequest?>
    get() = printCenterDelegate.quickPrintRequest

  val libraryBooks: StateFlow<List<com.example.familyos.model.LibraryBook>>
    get() = libraryGrowthDelegate.libraryBooks
  val studyAreas: StateFlow<List<com.example.familyos.model.StudyArea>>
    get() = libraryGrowthDelegate.studyAreas
  val growthGoals: StateFlow<List<com.example.familyos.model.PersonalGrowthGoal>>
    get() = libraryGrowthDelegate.growthGoals
  val studySessions: StateFlow<List<com.example.familyos.model.StudySessionLog>>
    get() = libraryGrowthDelegate.studySessions
  val studyNotes: StateFlow<List<com.example.familyos.model.StudyReflectionNote>>
    get() = libraryGrowthDelegate.studyNotes
  val libraryGrowthMetrics: StateFlow<com.example.familyos.model.LibraryGrowthSummaryMetrics>
    get() = libraryGrowthDelegate.summaryMetrics
  val aiBookRecommendations: StateFlow<List<com.example.familyos.model.AiLibraryBookRecommendation>>
    get() = libraryGrowthDelegate.aiBookRecommendations
  val aiStudyPlan: StateFlow<com.example.familyos.model.AiPersonalStudyPlan?>
    get() = libraryGrowthDelegate.aiStudyPlan
  val isGeneratingLibraryAi: StateFlow<Boolean>
    get() = libraryGrowthDelegate.isGeneratingAi
  val libraryAiErrorMessage: StateFlow<String?>
    get() = libraryGrowthDelegate.aiErrorMessage

  val checklists: StateFlow<List<com.example.familyos.model.HouseholdChecklist>>
    get() = checklistDelegate.checklists
  val checklistRuns: StateFlow<List<com.example.familyos.model.ChecklistRunLog>>
    get() = checklistDelegate.checklistRuns
  val unifiedSpaceChecklists: StateFlow<List<com.example.familyos.model.UnifiedSpaceChecklistCard>>
    get() = checklistDelegate.unifiedSpaceChecklists
  val checklistAiState: StateFlow<com.example.familyos.model.ChecklistAiUiState>
    get() = checklistDelegate.aiState
  val checklistPosterUiState: StateFlow<com.example.familyos.model.ChecklistPosterUiState>
    get() = checklistDelegate.posterUiState
  val newlySavedChecklistForPosterPrompt: StateFlow<com.example.familyos.model.HouseholdChecklist?>
    get() = checklistDelegate.newlySavedChecklistForPosterPrompt
  val undoResetChecklistId: StateFlow<String?>
    get() = checklistDelegate.undoResetChecklistId
  val checklistDeepLinkSelectedId: StateFlow<String?>
    get() = checklistDelegate.deepLinkSelectedChecklistId

  val householdGoals: StateFlow<List<com.example.familyos.model.HouseholdGoal>>
    get() = goalProjectDelegate.householdGoals
  val goalProjects: StateFlow<List<com.example.familyos.model.GoalProject>>
    get() = goalProjectDelegate.goalProjects
  val projectTasks: StateFlow<List<com.example.familyos.model.ProjectTask>>
    get() = goalProjectDelegate.projectTasks
  val goalAiState: StateFlow<com.example.familyos.model.GoalAiUiState>
    get() = goalProjectDelegate.aiState
  val goalWorkflowCelebration: StateFlow<com.example.familyos.model.WorkflowCelebrationBanner?>
    get() = goalProjectDelegate.workflowCelebration
  val goalsHubDeepLinkTarget: StateFlow<com.example.familyos.model.GoalsHubDeepLinkTarget?>
    get() = goalProjectDelegate.deepLinkTarget
  val goalProjectCoverStates: StateFlow<Map<String, com.example.familyos.model.GoalProjectCoverUiState>>
    get() = goalProjectDelegate.coverStates

  val routines: StateFlow<List<com.example.familyos.model.HouseholdRoutine>>
    get() = routineDelegate.routines
  val routineRuns: StateFlow<List<com.example.familyos.model.RoutineRunLog>>
    get() = routineDelegate.routineRuns
  val routineFocusRunnerState: StateFlow<com.example.familyos.model.RoutineFocusRunnerState?>
    get() = routineDelegate.focusRunnerState
  val routineAiState: StateFlow<com.example.familyos.model.RoutineAiUiState>
    get() = routineDelegate.aiState

  val financeActiveScope: StateFlow<com.example.familyos.model.FinanceScope>
    get() = financeDelegate.activeScope
  val financeSelectedTab: StateFlow<com.example.familyos.ui.delegates.FinanceHubTab>
    get() = financeDelegate.selectedTab
  val financeActiveProfile: StateFlow<com.example.familyos.model.FinancialProfile?>
    get() = financeDelegate.activeProfile
  val financeMoneyLocations: StateFlow<List<com.example.familyos.model.MoneyLocation>>
    get() = financeDelegate.moneyLocations
  val financeRecurringDeposits: StateFlow<List<com.example.familyos.model.RecurringDeposit>>
    get() = financeDelegate.recurringDeposits
  val financeAccountTransactions: StateFlow<List<com.example.familyos.model.AccountTransaction>>
    get() = financeDelegate.accountTransactions
  val financeRecurringExpenses: StateFlow<List<com.example.familyos.model.RecurringExpense>>
    get() = financeDelegate.recurringExpenses
  val financeCreditCards: StateFlow<List<com.example.familyos.model.CreditCardAccount>>
    get() = financeDelegate.creditCards
  val financeMilestones: StateFlow<List<com.example.familyos.model.CoupleMilestone>>
    get() = financeDelegate.milestones
  val financeWishlistItems: StateFlow<List<com.example.familyos.model.FinanceWishlistItem>>
    get() = financeDelegate.financeWishlist
  val financeMonthlyCheckIns: StateFlow<List<com.example.familyos.model.MonthlyCheckIn>>
    get() = financeDelegate.monthlyCheckIns
  val homeBankAccounts: StateFlow<List<com.example.familyos.model.HomeBankAccount>>
    get() = financeDelegate.homeBankAccounts
  val homeBankTransferRequests: StateFlow<List<com.example.familyos.model.HomeBankTransferRequest>>
    get() = financeDelegate.homeBankTransferRequests
  val homeBankTransactions: StateFlow<List<com.example.familyos.model.HomeBankTransaction>>
    get() = financeDelegate.homeBankTransactions
  val homeBankRules: StateFlow<List<com.example.familyos.model.HomeBankRule>>
    get() = financeDelegate.homeBankRules
  val financeAccessMembers: StateFlow<List<com.example.familyos.model.FinanceAccessMember>>
    get() = financeDelegate.financeAccessMembers
  val financeGovernanceRules: StateFlow<com.example.familyos.model.FinanceGovernanceRules>
    get() = financeDelegate.governanceRules
  val financeCashFlowSummary: StateFlow<com.example.familyos.domain.CashFlowSummary>
    get() = financeDelegate.cashFlowSummary
  val financeBuyVsSaveQueue: StateFlow<List<com.example.familyos.ui.delegates.BuyVsSaveQueueRow>>
    get() = financeDelegate.buyVsSaveQueue
  val homeBankBackingAudit: StateFlow<com.example.familyos.domain.HomeBankBackingAudit>
    get() = financeDelegate.homeBankBackingAudit
  val pendingHomeBankTransfersCount: StateFlow<Int>
    get() = financeDelegate.pendingTransferCount
  val financeActiveAccessMember: StateFlow<com.example.familyos.model.FinanceAccessMember>
    get() = financeDelegate.activeAccessMember
  val financeAiState: StateFlow<com.example.familyos.model.FinanceAiUiState>
    get() = financeDelegate.aiState
  val financeDuplicateTxWarning: StateFlow<String?>
    get() = financeDelegate.duplicateTxWarning
  val financePurchasedGrocerySpendCents: StateFlow<Long>
    get() = financeDelegate.purchasedGrocerySpendCents
  val financeTransactionFilter: StateFlow<com.example.familyos.finance.domain.FinanceTransactionFilter>
    get() = financeDelegate.transactionFilter
  val financeFilteredTransactions: StateFlow<List<com.example.familyos.model.AccountTransaction>>
    get() = financeDelegate.filteredTransactions
  val financeMoneyLocationsPortfolio: StateFlow<com.example.familyos.finance.domain.MoneyLocationsPortfolioSummary>
    get() = financeDelegate.moneyLocationsPortfolio
  val financeForecast12Month: StateFlow<com.example.familyos.finance.domain.FinanceForecastResult>
    get() = financeDelegate.forecast12Month
  val financeBudgetAndSinkingFunds: StateFlow<com.example.familyos.finance.domain.BudgetAndSinkingFundsReport>
    get() = financeDelegate.budgetAndSinkingFunds
  val financeHouseholdAlerts: StateFlow<List<com.example.familyos.finance.domain.HouseholdFinanceAlert>>
    get() = financeDelegate.financeAlerts
  val financePocketMoneyAnalytics: StateFlow<com.example.familyos.finance.domain.PocketMoneyAnalyticsReport>
    get() = financeDelegate.pocketMoneyAnalytics
  val financeReminders: StateFlow<List<com.example.familyos.model.ScheduledFinanceReminder>>
    get() = financeDelegate.reminders
  val financeDashboardCharts: StateFlow<com.example.familyos.finance.domain.FinanceDashboardChartsState>
    get() = financeDelegate.dashboardChartsState
  val financeForesightScenario: StateFlow<com.example.familyos.finance.domain.ForesightScenarioInput>
    get() = financeDelegate.foresightScenario
  val financeForesightReport: StateFlow<com.example.familyos.finance.domain.ForesightProjectionReport>
    get() = financeDelegate.foresightReport
  val financeForesightAiState: StateFlow<com.example.familyos.ui.delegates.ForesightAiUiState>
    get() = financeDelegate.foresightAiState

  fun updateFinanceForesightScenario(
    transform: (com.example.familyos.finance.domain.ForesightScenarioInput) -> com.example.familyos.finance.domain.ForesightScenarioInput
  ) = financeDelegate.updateForesightScenario(transform)

  fun applyFinanceForesightPreset(preset: com.example.familyos.finance.domain.ForesightScenarioPreset) =
    financeDelegate.applyForesightPreset(preset)

  fun resetFinanceForesightScenario() = financeDelegate.resetForesightScenario()

  fun generateFinanceForesightAiPlan() = financeDelegate.generateForesightAiPlan()

  fun resetFinanceForesightAiState() = financeDelegate.resetForesightAiState()

  fun updateFinanceTransactionFilter(
    transform: (com.example.familyos.finance.domain.FinanceTransactionFilter) -> com.example.familyos.finance.domain.FinanceTransactionFilter
  ) = financeDelegate.updateTransactionFilter(transform)

  fun resetFinanceTransactionFilter() = financeDelegate.resetTransactionFilter()

  fun importSpaceWishlistItemToFinance(item: WishlistItem) =
    financeDelegate.importSpaceWishlistItemToFinance(item)

  fun linkFinanceMilestoneToHouseholdGoal(milestone: com.example.familyos.model.CoupleMilestone) {
    val existing = householdGoals.value.any { it.title.equals(milestone.title, ignoreCase = true) }
    if (existing) {
      showBanner("\"${milestone.title}\" is already tracked in Household Goals.")
      return
    }
    saveHouseholdGoal(
      com.example.familyos.model.HouseholdGoal(
        id = "goal_fin_${milestone.id}",
        title = milestone.title,
        description = milestone.notes.ifBlank {
          "Synced from Finance Milestone (${milestone.type.label}) — Target ${com.example.familyos.domain.FinanceCalculationEngine.formatCurrencyCents(milestone.targetAmountCents)}"
        },
        category = com.example.familyos.model.GoalCategory.FINANCE,
        status = com.example.familyos.model.GoalStatus.ACTIVE,
        targetDateEpochDay = milestone.targetDateEpochMillis?.div(86_400_000L)
      )
    )
    showBanner("Linked \"${milestone.title}\" to Household Goals & Projects.")
  }

  internal val _spaceWishlistAiStates = MutableStateFlow<Map<SpaceWorkspace, SpaceWishlistAiState>>(emptyMap())
  val spaceWishlistAiStates: StateFlow<Map<SpaceWorkspace, SpaceWishlistAiState>> =
    _spaceWishlistAiStates.asStateFlow()

  internal val _previewAsMemberId = MutableStateFlow<String?>(null)
  val previewAsMemberId: StateFlow<String?> = _previewAsMemberId.asStateFlow()

  val actorGovernance: StateFlow<ActorGovernanceContext> =
    combine(
      combine(_permissionsPolicy, familyMembers, _activePersonId, _previewAsMemberId) { policy, members, activeId, previewId ->
        listOf(policy, members, activeId, previewId)
      },
      combine(_authSessionState, _householdAccessState, _activeLocalAccount) { auth, access, localAcct ->
        Triple(auth, access, localAcct)
      }
    ) { leftArr, (auth, access, localAcct) ->
      val policy = leftArr[0] as HouseholdPermissionsPolicy
      @Suppress("UNCHECKED_CAST")
      val members = leftArr[1] as List<FamilyMember>
      val activeId = leftArr[2] as String
      val previewId = leftArr[3] as String?
      resolveActorGovernanceContext(
        policy = policy,
        members = members,
        activeId = activeId,
        previewMemberId = previewId,
        auth = auth,
        access = access,
        localAccount = localAcct,
        adminUids = _householdAdminUids.value,
        authority = _creatorAuthority.value
      )
    }.stateIn(
      viewModelScope,
      SharingStarted.Eagerly,
      ActorGovernanceContext(isFoundingCreator = true)
    )

  private fun resolveActorGovernanceContext(
    policy: HouseholdPermissionsPolicy,
    members: List<FamilyMember>,
    activeId: String,
    previewMemberId: String?,
    auth: AuthSessionState,
    access: HouseholdAccessState,
    localAccount: com.example.familyos.domain.LocalAccountSummary?,
    adminUids: List<String>,
    authority: com.example.familyos.model.HouseholdCreatorAuthority
  ): ActorGovernanceContext {
    val signedInUid = (auth as? AuthSessionState.SignedIn)?.uid.orEmpty()
    val activeMember = members.firstOrNull { it.id == activeId } ?: members.firstOrNull()
    val effectiveUid = when {
      signedInUid.isBlank() -> ""
      activeMember == null -> signedInUid
      activeMember.linkedUid.isNotBlank() -> activeMember.linkedUid
      activeMember.id == primaryMemberIdForUid(signedInUid) -> signedInUid
      else -> ""
    }
    val isCreatorAccess = (access as? HouseholdAccessState.ApprovedMember)?.isCreator == true
    val isFoundingCreator = when {
      signedInUid.isNotBlank() -> isCreatorAccess && (activeMember == null || effectiveUid == signedInUid)
      localAccount != null -> localAccount.isAdmin
      else -> authority.isCurrentUserCreator(
        activePersonId = activeMember?.id ?: activeId,
        activePersonName = activeMember?.name ?: "Household Admin",
        signedInUid = null
      )
    }
    val mergedAdmins = (adminUids + policy.adminUids).filter { it.isNotBlank() }.distinct()
    val mergedPolicy = policy.copy(adminUids = mergedAdmins)
    val effectiveProfile = mergedPolicy.resolveProfile(
      member = activeMember,
      memberUid = effectiveUid,
      isFoundingCreator = isFoundingCreator
    )
    val isCoAdmin = isFoundingCreator ||
      (effectiveUid.isNotBlank() && effectiveUid in mergedAdmins) ||
      (localAccount != null && localAccount.isAdmin) ||
      effectiveProfile.isCoAdmin
    val realActorIsAdmin = isFoundingCreator || isCoAdmin

    if (realActorIsAdmin && !previewMemberId.isNullOrBlank()) {
      val previewMember = members.firstOrNull { it.id == previewMemberId }
      if (previewMember != null) {
        val previewUid = previewMember.linkedUid.ifBlank {
          _approvedMemberUids.value.firstOrNull { primaryMemberIdForUid(it) == previewMember.id }.orEmpty()
        }
        val previewProfile = mergedPolicy.resolveProfile(
          member = previewMember,
          memberUid = previewUid,
          isFoundingCreator = false
        ).copy(isCoAdmin = false)
        return ActorGovernanceContext(
          actorUid = previewUid.ifBlank { "preview_${previewMember.id}" },
          actorMemberId = previewMember.id,
          actorName = previewMember.name,
          isFoundingCreator = false,
          isCoAdmin = false,
          effectiveProfile = previewProfile,
          isPreviewMode = true,
          previewTargetMemberId = previewMember.id,
          previewTargetName = previewMember.name,
          realActorIsAdmin = true
        )
      }
    }

    val resolvedName = localAccount?.displayName?.takeIf { signedInUid.isBlank() && it.isNotBlank() }
      ?: activeMember?.name?.takeIf { it.isNotBlank() }
      ?: (auth as? AuthSessionState.SignedIn)?.displayName
      ?: "Household Member"
    return ActorGovernanceContext(
      actorUid = effectiveUid.ifBlank { signedInUid.ifBlank { localAccount?.id.orEmpty() } },
      actorMemberId = localAccount?.linkedMemberId?.ifBlank { null } ?: activeMember?.id ?: activeId,
      actorName = resolvedName,
      isFoundingCreator = isFoundingCreator,
      isCoAdmin = isCoAdmin,
      effectiveProfile = effectiveProfile,
      isPreviewMode = false,
      previewTargetMemberId = "",
      previewTargetName = "",
      realActorIsAdmin = realActorIsAdmin
    )
  }

  fun startAdminPreviewAsMember(member: FamilyMember) {
    val currentGov = actorGovernance.value
    if (!currentGov.canManageMemberPermissions() && !currentGov.realActorIsAdmin) {
      showBanner("🔒 Only an Admin can preview the app as another member.")
      return
    }
    _previewAsMemberId.value = member.id
    val nextGov = resolveActorGovernanceContext(
      policy = _permissionsPolicy.value,
      members = familyMembers.value,
      activeId = _activePersonId.value,
      previewMemberId = member.id,
      auth = _authSessionState.value,
      access = _householdAccessState.value,
      localAccount = _activeLocalAccount.value,
      adminUids = _householdAdminUids.value,
      authority = _creatorAuthority.value
    )
    ensureActiveNavigationIsPermittedFor(nextGov)
    showBanner("Previewing app as ${member.name} (${nextGov.effectiveProfile.rolePreset.shortLabel}). Tap 'Exit Preview' anytime.")
  }

  fun exitAdminPreviewMode() {
    val prevName = actorGovernance.value.previewTargetName
    _previewAsMemberId.value = null
    if (prevName.isNotBlank()) {
      showBanner("Exited preview mode for $prevName — full Admin access restored.")
    }
  }

  private fun ensureActiveNavigationIsPermittedFor(gov: ActorGovernanceContext) {
    val policy = _permissionsPolicy.value
    val activeSub = _activeSubScreen.value
    val subRequiredSpace = activeSub?.let { requiredGovernanceSpaceForSubScreen(it) }
    if (subRequiredSpace != null && !gov.isSpaceVisibleInNav(subRequiredSpace, policy)) {
      _activeSubScreen.value = null
    }
    if (activeSub == SubScreen.AI_ASSISTANT && !gov.canUseAiAssistant()) {
      _activeSubScreen.value = null
    }
    if (activeSub == SubScreen.PRINT_CENTER && !gov.canExportAndPrint()) {
      _activeSubScreen.value = null
    }
    val currentWorkspaceGov = GovernanceSpace.forSpaceWorkspace(_activeSpace.value)
    if (!gov.isSpaceVisibleInNav(currentWorkspaceGov, policy)) {
      val firstAllowedWorkspace = SpaceWorkspace.entries.firstOrNull { ws ->
        gov.isSpaceVisibleInNav(GovernanceSpace.forSpaceWorkspace(ws), policy)
      }
      if (firstAllowedWorkspace != null) {
        _activeSpace.value = firstAllowedWorkspace
        _currentTab.value = 0
      }
    }
  }

  fun requiredGovernanceSpaceForSubScreen(screen: SubScreen): GovernanceSpace? = when (screen) {
    SubScreen.NUTRITION,
    SubScreen.BUDGET,
    SubScreen.FOOD_WASTE,
    SubScreen.COOKING_MODE,
    SubScreen.RECIPE_DETAIL,
    SubScreen.ADD_RECIPE_DIALOG,
    SubScreen.ADD_INVENTORY_DIALOG -> GovernanceSpace.KITCHEN
    SubScreen.OUTFIT_PLANNER -> GovernanceSpace.WARDROBE
    SubScreen.SPACE_WISHLIST -> GovernanceSpace.WISHLISTS
    SubScreen.FINANCE -> GovernanceSpace.FINANCE
    SubScreen.REMINDERS_CALENDAR -> GovernanceSpace.CALENDAR_NOTES
    SubScreen.HOME_MAINTENANCE -> GovernanceSpace.HOME_MAINTENANCE
    SubScreen.RELATIONSHIPS -> GovernanceSpace.RELATIONSHIPS
    SubScreen.GOALS_PROJECTS -> GovernanceSpace.GOALS_PROJECTS
    SubScreen.CHECKLISTS,
    SubScreen.ROUTINES -> GovernanceSpace.CHECKLISTS_ROUTINES
    SubScreen.AI_ASSISTANT,
    SubScreen.FAMILY_PROFILES,
    SubScreen.REPORTS,
    SubScreen.SETTINGS,
    SubScreen.SYNC_CENTER,
    SubScreen.PRINT_CENTER,
    SubScreen.EMERGENCY_READINESS,
    SubScreen.ROLES_AND_PARENTING,
    SubScreen.HEALTH_MEDICINE,
    SubScreen.LAPTOP_DESKTOP_HUB,
    SubScreen.FAMILY_GUIDE -> null
  }

  val offlineRecipeCount: StateFlow<Int> = repository.offlineRecipeCount.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), 0
  )
  val offlinePlannedMealCount: StateFlow<Int> = repository.offlinePlannedMealCount.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), 0
  )
  val pendingOfflineSyncCount: StateFlow<Int> = repository.pendingOfflineSyncCount.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), 0
  )
  val syncQueueItems: StateFlow<List<SyncQueueEntity>> = repository.allSyncOperations.stateIn(
    viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
  )
  val notificationRecords: StateFlow<List<com.example.familyos.model.NotificationInboxRecord>> =
    repository.allNotificationRecords.stateIn(
      viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
  val unreadNotificationCount: StateFlow<Int> =
    repository.unreadNotificationCount.stateIn(
      viewModelScope, SharingStarted.WhileSubscribed(5000), 0
    )

  init {
    FamilyNotificationHelper.ensureNotificationChannels(application)
    refreshSyncDiagnostics()
    viewModelScope.launch {
      val persisted = suspendRunCatching { settingsStorageManager.getCurrentBundle() }.getOrNull()
      if (persisted != null) {
        lastBackupTimestampMillis = persisted.lastBackupTimestampMillis
        appliedResetEpochMillis = persisted.appliedResetEpochMillis
        handledLauncherIconRevision = persisted.handledLauncherIconRevision
        val savedPolicy = GovernancePolicySerializer.fromJson(persisted.permissionsPolicyJson)
        val cleanSavedPolicy = savedPolicy.copy(appBranding = savedPolicy.appBranding.sanitized())
        _permissionsPolicy.value = cleanSavedPolicy
        syncLauncherIconPresetIfNeeded(cleanSavedPolicy.appBranding.launcherIconPreset)
        if (cleanSavedPolicy.adminUids.isNotEmpty()) {
          _householdAdminUids.value = cleanSavedPolicy.adminUids
        }
        _appSettings.value = persisted.appSettings
        evaluateSyncedCustomHomeIcon(cleanSavedPolicy.appBranding, isFromRemoteSync = false)
        _reminderSettings.value = persisted.reminderSettings
        _foodBudget.value = persisted.foodBudget
        _deviceNotificationPrefs.value = persisted.deviceNotificationPrefs
        _calendarSyncPrefs.value = persisted.calendarSyncPrefs
        _emailRecipientPresets.value = persisted.emailRecipientPresets
        _autoGenerateMealChoresEnabled.value = persisted.appSettings.autoGenerateMealChores
        persistAutoGenerateMealChoresEnabled(persisted.appSettings.autoGenerateMealChores)
        _activityClearedBeforeMillis.value = persisted.activityClearedBeforeMillis
      }
      repository.initializeSeedDataIfNeeded()
      val savedLocalAccountId = persisted?.activeLocalAccountId.orEmpty()
      val restoredLocalAccount = if (savedLocalAccountId.isNotBlank()) {
        suspendRunCatching { repository.getLocalAccountById(savedLocalAccountId) }.getOrNull()
      } else null
      if (restoredLocalAccount != null) {
        _activeLocalAccount.value = restoredLocalAccount
        _activePersonId.value = restoredLocalAccount.linkedMemberId
      }
      val initialMembers = repository.getCurrentMembersSnapshot()
      val activeMember = initialMembers.firstOrNull { it.id == _activePersonId.value } ?: initialMembers.firstOrNull()
      if (activeMember != null && _deviceNotificationPrefs.value.activeFilterMemberId.isBlank()) {
        val updatedNotifPrefs = _deviceNotificationPrefs.value.copy(
          activeFilterMemberId = activeMember.id,
          activeFilterMemberName = activeMember.name
        )
        _deviceNotificationPrefs.value = updatedNotifPrefs
        settingsStorageManager.saveActiveFilterMember(activeMember.id, activeMember.name)
      }
      repository.seedStarterChoresAndRewardsIfEmpty(initialMembers, getActivePersonName())
      val initialOwnerUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
      repository.seedStarterWardrobeAndBodyCareIfEmpty(initialMembers, initialOwnerUid)
      repository.seedStarterChecklistsIfEmpty(
        ownerMemberId = activeMember?.id.orEmpty(),
        ownerMemberName = activeMember?.name.orEmpty().ifBlank { getActivePersonName() },
        ownerUid = initialOwnerUid
      )
      checklistDelegate.evaluateAutoResets()
      repository.seedStarterRoutinesIfEmpty(
        members = initialMembers,
        ownerMemberId = activeMember?.id.orEmpty(),
        ownerMemberName = activeMember?.name.orEmpty().ifBlank { getActivePersonName() },
        ownerUid = initialOwnerUid
      )
      routineDelegate.evaluateAutoResets()
      refreshStorageAuditInternal()
      rearmAllAlarmsInternal()
      WidgetUpdateDispatcher.refreshAll(getApplication())
      refreshSyncDiagnostics()
      val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
      if (currentUser != null) {
        onGoogleUserSignedIn(currentUser)
      } else if (restoredLocalAccount != null) {
        applySignedInLocalAccountState(restoredLocalAccount, persistSelection = false)
      } else if (readHasActiveLocalAccount()) {
        persistHasActiveLocalAccount(false)
      }
      val initialSupabaseSession = supabaseSessionStore.currentSnapshot()
      if (supabaseWebDelegate.isPrimarySupabaseConnected) {
        activateSupabasePrimaryHousehold(
          householdId = initialSupabaseSession.householdId,
          householdName = initialSupabaseSession.householdName,
          inviteCode = initialSupabaseSession.inviteCode
        )
      }
    }
    supabaseRealtimeStatusJob = viewModelScope.launch {
      supabaseRealtimeManager.status.collect { rtStatus ->
        if (supabaseWebDelegate.isPrimarySupabaseConnected) {
          val code = supabaseSessionStore.currentSnapshot().inviteCode
          _syncStatus.value = when (rtStatus) {
            com.example.familyos.model.SupabaseRealtimeStatus.CONNECTED ->
              if (code.isNotBlank()) "Supabase Realtime Live ($code)" else "Supabase Realtime Live"
            com.example.familyos.model.SupabaseRealtimeStatus.CONNECTING ->
              "Connecting to Supabase Realtime..."
            com.example.familyos.model.SupabaseRealtimeStatus.RECONNECTING ->
              "Reconnecting to Supabase Realtime..."
            com.example.familyos.model.SupabaseRealtimeStatus.DISCONNECTED ->
              if (isDeviceOnline.value) "Primary DB: Supabase PostgreSQL" else "Offline Mode • Local Room Ready"
          }
        }
        refreshSyncDiagnostics()
      }
    }
    viewModelScope.launch {
      isDeviceOnline.collect { online ->
        if (!online) {
          val queued = syncQueueItems.value.size
          _syncStatus.value = if (queued > 0) {
            "Offline Mode • $queued Queued Locally"
          } else {
            "Offline Mode • Local Room Ready"
          }
          refreshSyncDiagnostics()
        } else {
          if (supabaseWebDelegate.isPrimarySupabaseConnected) {
            val hid = supabaseSessionStore.currentSnapshot().householdId
            if (hid.isNotBlank()) {
              supabaseRealtimeManager.connectForHousehold(hid)
            }
            flushSyncQueueInternal(silent = true)
          } else if (_syncStatus.value.startsWith("Offline Mode")) {
            _syncStatus.value = "Local Room Ready (Online)"
          }
          refreshSyncDiagnostics()
        }
      }
    }
    viewModelScope.launch {
      syncQueueItems.collect {
        refreshSyncDiagnostics()
      }
    }
    viewModelScope.launch {
      try {
        Firebase.auth.authStateFlow().collect { user ->
          if (user != null) {
            if ((_authSessionState.value as? AuthSessionState.SignedIn)?.uid != user.uid) {
              onGoogleUserSignedIn(user)
            }
          } else if (_authSessionState.value is AuthSessionState.SignedIn) {
            onGoogleUserSignedOut()
          }
        }
      } catch (_: Exception) {
        // Ignore if running in unit test without FirebaseApp
      }
    }
  }

  // =========================================================================
  // ACTOR, NAVIGATION & BANNER HELPERS
  // =========================================================================

  fun getActivePersonName(): String {
    val members = familyMembers.value
    val activeMember = members.find { it.id == _activePersonId.value }
    val isSignedIn = _authSessionState.value is AuthSessionState.SignedIn
    if (isSignedIn && activeMember != null && !repository.isOnlySampleMembers(listOf(activeMember))) {
      return activeMember.name
    }
    val signedInName = _currentUserName.value
    if (isSignedIn && !signedInName.isNullOrBlank()) {
      return signedInName
    }
    return activeMember?.name
      ?: _currentUserName.value
      ?: members.firstOrNull()?.name
      ?: "Household Member"
  }

  fun setActivePerson(member: FamilyMember) {
    _activePersonId.value = member.id
    val uid = (_authSessionState.value as? AuthSessionState.SignedIn)?.uid
    persistActivePersonId(uid, member.id)
    val updatedPrefs = _deviceNotificationPrefs.value.copy(
      activeFilterMemberId = member.id,
      activeFilterMemberName = member.name
    )
    _deviceNotificationPrefs.value = updatedPrefs
    viewModelScope.launch {
      settingsStorageManager.saveActiveFilterMember(member.id, member.name)
      if (updatedPrefs.myTasksOnlyOnDevice) {
        rearmAllAlarmsInternal()
      }
    }
    showBanner("Switched active phone user to ${member.name} (${member.role}).")
  }

  fun openSignInScreen() {
    _showSignInGate.value = true
  }

  fun dismissSignInScreen() {
    guestBypassedThisSession = true
    _showSignInGate.value = false
  }

  fun retryJoinOrCreateAfterDecline() {
    userMembershipListenerJob?.cancel()
    userMembershipListenerJob = null
    _householdAccessState.value = HouseholdAccessState.NeedsHouseholdChoice()
  }

  fun consumeRequestedKitchenSubTab() {
    _requestedKitchenSubTab.value = null
  }

  fun openRecipeImporterOnTab(tabIndex: Int) {
    _requestedImporterTab.value = tabIndex
    _requestedImporterFromDeepLink.value = true
  }

  fun consumeRequestedImporterFromDeepLink() {
    _requestedImporterFromDeepLink.value = false
    _requestedImporterTab.value = null
  }

  fun enterSpace(space: SpaceWorkspace, tabIndex: Int = 0) {
    val gov = actorGovernance.value
    val policy = _permissionsPolicy.value
    val targetGovSpace = GovernanceSpace.forSpaceWorkspace(space)
    if (!gov.isSpaceVisibleInNav(targetGovSpace, policy)) {
      showBanner("🔒 ${targetGovSpace.displayName} is hidden for ${gov.actorName}.")
      return
    }
    val clamped = tabIndex.coerceIn(0, 4)
    _activeSpace.value = space
    _currentTab.value = clamped
    _activeSubScreen.value = null
    if (space == SpaceWorkspace.FINANCE) {
      financeDelegate.selectSpaceTab(clamped)
    }
  }

  fun switchSpace(space: SpaceWorkspace, tabIndex: Int = 0) {
    enterSpace(space, tabIndex)
  }

  fun setTab(index: Int) {
    val clamped = index.coerceIn(0, 4)
    _currentTab.value = clamped
    _activeSubScreen.value = null
    if (_activeSpace.value == SpaceWorkspace.FINANCE) {
      financeDelegate.selectSpaceTab(clamped)
    }
  }

  fun openSubScreen(screen: SubScreen) {
    if (screen == SubScreen.FINANCE) {
      openFinanceHub(null)
      return
    }
    val gov = actorGovernance.value
    val policy = _permissionsPolicy.value
    val requiredSpace = requiredGovernanceSpaceForSubScreen(screen)
    if (requiredSpace != null && !gov.isSpaceVisibleInNav(requiredSpace, policy)) {
      showBanner("🔒 ${requiredSpace.displayName} is hidden for ${gov.actorName}.")
      return
    }
    if (screen == SubScreen.AI_ASSISTANT && !gov.canUseAiAssistant()) {
      showBanner("🔒 AI Assistant is restricted for ${gov.actorName}.")
      return
    }
    if (screen == SubScreen.PRINT_CENTER && !gov.canExportAndPrint()) {
      showBanner("🔒 Print & Export Center is restricted for ${gov.actorName}.")
      return
    }
    _activeSubScreen.value = screen
    if (screen == SubScreen.SYNC_CENTER) {
      refreshDatabaseHealth()
    }
  }

  fun closeSubScreen() {
    _activeSubScreen.value = null
  }

  fun setSelectedDate(date: String) {
    _selectedDate.value = date
  }

  fun selectRecipe(recipe: Recipe?) {
    _selectedRecipe.value = recipe
  }

  fun setRecipeSearchQuery(query: String) {
    _recipeSearchQuery.value = query
  }

  fun setRecipeCategory(category: RecipeCategory?) {
    _selectedRecipeCategory.value = category
  }

  fun setSelectedLocation(location: StorageLocation?) {
    _selectedLocation.value = location
  }

  fun setActiveMemberFilter(memberId: String?) {
    _activeMemberFilterId.value = memberId
    if (memberId != null) {
      _activePersonId.value = memberId
    }
  }

  fun showBanner(msg: String) {
    _bannerMessage.value = msg
    viewModelScope.launch {
      delay(3500)
      if (_bannerMessage.value == msg) {
        _bannerMessage.value = null
      }
    }
  }

  fun clearBanner() {
    _bannerMessage.value = null
  }

  // =========================================================================
  // INTERNAL AUTH / GOVERNANCE / SYNC HELPERS FOR EXTENSION MODULES
  // =========================================================================

  internal fun Firebase.authOrNull() = runCatching { Firebase.auth }.getOrNull()

  internal fun activeCloudSyncContext(): Pair<String, List<String>>? {
    if (supabaseWebDelegate.isPrimarySupabaseConnected) {
      val session = supabaseSessionStore.currentSnapshot()
      val members = (_approvedMemberUids.value + session.userId).filter { it.isNotBlank() }.distinct()
      return session.householdId to members
    }
    return null
  }

  internal fun currentUidOrEmpty(): String {
    val supaUid = supabaseSessionStore.currentSnapshot().userId
    if (supaUid.isNotBlank()) return supaUid
    return ((_authSessionState.value as? AuthSessionState.SignedIn)?.uid
      ?: Firebase.authOrNull()?.currentUser?.uid).orEmpty()
  }

  internal fun currentActorAttribution(): Triple<String, String, String> {
    val gov = actorGovernance.value
    val uid = currentUidOrEmpty().ifBlank { gov.actorUid }
    val memberId = _activePersonId.value.ifBlank { gov.actorMemberId }
    val name = getActivePersonName().ifBlank { gov.actorName }
    return Triple(uid, memberId, name)
  }

  internal fun requireSpaceCreate(space: GovernanceSpace): Boolean {
    val gov = actorGovernance.value
    if (gov.canCreate(space)) return true
    showBanner("⚠️ ${gov.explainCreateLockReason(space)}")
    return false
  }

  internal fun requireSpaceCheckOff(space: GovernanceSpace): Boolean {
    val gov = actorGovernance.value
    if (gov.canCheckOff(space)) return true
    showBanner("⚠️ ${gov.explainCheckOffLockReason(space)}")
    return false
  }

  internal fun requireOwnerOrAdmin(
    createdByUid: String,
    createdByMemberId: String,
    createdByName: String
  ): Boolean {
    val gov = actorGovernance.value
    if (gov.canEditOrDelete(createdByUid, createdByMemberId, createdByName)) return true
    showBanner("🔒 ${gov.explainEditLockReason(createdByName)}")
    return false
  }

  internal fun requireSpaceEdit(
    space: GovernanceSpace,
    createdByUid: String = "",
    createdByMemberId: String = "",
    createdByName: String = ""
  ): Boolean {
    val gov = actorGovernance.value
    if (gov.canEdit(space, createdByUid, createdByMemberId, createdByName)) return true
    showBanner("🔒 ${gov.explainSpaceEditLockReason(space, createdByName)}")
    return false
  }

  internal fun requireSpaceDelete(
    space: GovernanceSpace,
    createdByUid: String = "",
    createdByMemberId: String = "",
    createdByName: String = ""
  ): Boolean {
    val gov = actorGovernance.value
    if (gov.canDelete(space, createdByUid, createdByMemberId, createdByName)) return true
    showBanner("🔒 ${gov.explainSpaceDeleteLockReason(space, createdByName)}")
    return false
  }

  internal fun isCurrentActorOwnerOrAdmin(
    createdByUid: String,
    createdByMemberId: String,
    createdByName: String
  ): Boolean = actorGovernance.value.canEditOrDelete(createdByUid, createdByMemberId, createdByName)

  internal fun requireManageSettingsOrBudgets(): Boolean {
    val gov = actorGovernance.value
    if (gov.canManageSettingsAndBudgets()) return true
    showBanner("⚠️ Restricted: Only Admins or permitted members can change shared settings & budgets.")
    return false
  }

  internal fun refreshSyncDiagnostics() = performRefreshSyncDiagnostics()

  internal fun launchCloudSync(
    clearQueueEntities: List<Pair<String, String>> = emptyList(),
    activityCategory: ActivityCategory? = null,
    activityAction: ActivityAction = ActivityAction.UPDATED,
    activitySummary: String? = null,
    activityDeepLink: String? = null,
    block: suspend (householdId: String, memberUids: List<String>) -> Unit
  ) = performLaunchCloudSync(
    clearQueueEntities = clearQueueEntities,
    activityCategory = activityCategory,
    activityAction = activityAction,
    activitySummary = activitySummary,
    activityDeepLink = activityDeepLink,
    block = block
  )

  internal fun syncWorkspaceSettingsToCloud(
    activitySummary: String = "Updated shared household settings"
  ) = performSyncWorkspaceSettingsToCloud(activitySummary)

  internal fun activateSupabasePrimaryHousehold(
    householdId: String,
    householdName: String,
    inviteCode: String
  ) = performActivateSupabasePrimaryHousehold(householdId, householdName, inviteCode)

  internal fun deactivateSupabasePrimaryHousehold() = performDeactivateSupabasePrimaryHousehold()

  internal fun startObservingPrivateFinance() = performStartObservingPrivateFinance()

  internal fun startObservingCloudHousehold(householdId: String) =
    performStartObservingCloudHousehold(householdId)

  internal suspend fun pushFullWorkspaceToCloudInternal(
    householdId: String,
    memberUids: List<String>,
    deleteMissingRemote: Boolean
  ) = performPushFullWorkspaceToCloudInternal(householdId, memberUids, deleteMissingRemote)

  internal suspend fun flushSyncQueueInternal(silent: Boolean) = performFlushSyncQueueInternal(silent)

  internal fun applySignedInLocalAccountState(
    account: com.example.familyos.domain.LocalAccountSummary,
    persistSelection: Boolean = true
  ) = performApplySignedInLocalAccountState(account, persistSelection)

  internal fun recordUnifiedActivityEvent(
    actorName: String,
    category: ActivityCategory,
    action: ActivityAction,
    summary: String,
    deepLinkUri: String,
    eventId: String = "act_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
  ) = performRecordUnifiedActivityEvent(actorName, category, action, summary, deepLinkUri, eventId)

  internal fun ensureTimerLoop() = performEnsureTimerLoop()

  internal suspend fun syncMealLinkedChoresNowInternal(silent: Boolean) =
    performSyncMealLinkedChoresNowInternal(silent)

  internal suspend fun refreshStorageAuditInternal() {
    _deviceStorageSummary.value = StorageBackupManager.auditDeviceStorage(
      context = getApplication(),
      lastBackupTimestampMillis = lastBackupTimestampMillis
    )
  }

  data class ArmedAlarmsBreakdown(
    val meals: Int,
    val calendarEvents: Int,
    val chores: Int,
    val maintenance: Int,
    val routines: Int,
    val relationships: Int,
    val briefings: Int
  ) {
    val total: Int get() = meals + calendarEvents + chores + maintenance + routines + relationships + briefings
  }

  internal suspend fun rearmAllAlarmsInternal() {
    performRearmAllAlarmsWithCountInternal()
  }

  // =========================================================================
  // AUTH, HOUSEHOLD COLLABORATION & ADMIN AUDIT (delegated to MainViewModelAuthCollaboration.kt)
  // =========================================================================

  fun updateHouseholdName(newName: String) = performUpdateHouseholdName(newName)
  fun createNewFamilyHousehold(customHouseholdName: String) = performCreateNewFamilyHousehold(customHouseholdName)
  fun requestJoinHouseholdByCode(rawCode: String, selectedRole: String) =
    performRequestJoinHouseholdByCode(rawCode, selectedRole)
  fun cancelPendingJoinRequest() = performCancelPendingJoinRequest()
  fun approveJoinRequest(
    membership: CloudHouseholdMembership,
    assignedPreset: HouseholdRolePreset = HouseholdRolePreset.ADULT
  ) = performApproveJoinRequest(membership, assignedPreset)
  fun declineJoinRequest(membership: CloudHouseholdMembership) = performDeclineJoinRequest(membership)
  fun regenerateUniqueFamilyCode() = performRegenerateUniqueFamilyCode()
  fun toggleHouseholdInvitesLocked(locked: Boolean) = performToggleHouseholdInvitesLocked(locked)
  fun transferHouseholdOwnership(
    targetMember: FamilyMember,
    onResult: (Boolean, String) -> Unit = { _, _ -> }
  ) = performTransferHouseholdOwnership(targetMember, onResult)
  fun recordAdminAuditLog(action: AdminAuditAction, targetLabel: String, summary: String) =
    performRecordAdminAuditLog(action, targetLabel, summary)
  fun clearAdminAuditLogs() = performClearAdminAuditLogs()
  fun onGoogleUserSignedIn(user: FirebaseUser) = performOnGoogleUserSignedIn(user)
  fun continueInGuestMode(rememberChoice: Boolean) = performContinueInGuestMode(rememberChoice)
  fun registerLocalAccount(
    displayName: String,
    username: String,
    password: String,
    confirmPassword: String,
    role: String = "Member",
    requestedAdmin: Boolean = false,
    avatarPhotoUri: String = "",
    onResult: (Result<com.example.familyos.domain.LocalAccountSummary>) -> Unit = {}
  ) = performRegisterLocalAccount(
    displayName = displayName,
    username = username,
    password = password,
    confirmPassword = confirmPassword,
    role = role,
    requestedAdmin = requestedAdmin,
    avatarPhotoUri = avatarPhotoUri,
    onResult = onResult
  )
  fun signInLocalAccount(
    username: String,
    password: String,
    onResult: (Result<com.example.familyos.domain.LocalAccountSummary>) -> Unit = {}
  ) = performSignInLocalAccount(username, password, onResult)
  fun updateActiveAccountProfilePhoto(
    newPhotoUri: String,
    onDone: (Result<String>) -> Unit = {}
  ) = performUpdateActiveAccountProfilePhoto(newPhotoUri, onDone)
  fun signOutLocalAccount(openWelcomeGate: Boolean = true) = performSignOutLocalAccount(openWelcomeGate)
  fun clearHouseholdActivityLog() = performClearHouseholdActivityLog()
  fun cancelCloudListenersBeforeSignOut() = performCancelCloudListenersBeforeSignOut()
  fun onGoogleUserSignedOut() = performOnGoogleUserSignedOut()
  fun completeSignOutWithDataChoice(clearLocalData: Boolean) =
    performCompleteSignOutWithDataChoice(clearLocalData)
  fun deleteCloudAccountAndData(onComplete: (String) -> Unit = {}) =
    performDeleteCloudAccountAndData(onComplete)

  // =========================================================================
  // CLOUD SYNC & DATABASE HEALTH (delegated to MainViewModelCloudSync.kt)
  // =========================================================================

  fun pushLocalGroceriesToCloudNow() = performPushLocalGroceriesToCloudNow()
  fun setHouseholdUpdateAlertsEnabled(enabled: Boolean) {
    _householdUpdateAlertsEnabled.value = enabled
    persistHouseholdUpdateAlertsEnabled(enabled)
    refreshSyncDiagnostics()
    showBanner(
      if (enabled) "Household member update notifications enabled."
      else "Household member update notifications paused on this device."
    )
  }
  fun flushSyncQueueNow() {
    viewModelScope.launch { flushSyncQueueInternal(silent = false) }
  }
  fun retryFailedSyncOperations() {
    viewModelScope.launch {
      repository.resetFailedSyncOperations()
      flushSyncQueueInternal(silent = false)
    }
  }
  fun refreshDatabaseHealth(showToast: Boolean = false) = performRefreshDatabaseHealth(showToast)
  fun runDatabaseHealthScanAndRepair() = performRunDatabaseHealthScanAndRepair()
  fun resetAndReplayStuckSyncOps() = performResetAndReplayStuckSyncOps()
  fun forceFullCloudResync() = performForceFullCloudResync()
  fun clearSyncQueueHistory() {
    viewModelScope.launch {
      repository.clearAllQueuedSyncOperations()
      _lastSyncError.value = null
      refreshSyncDiagnostics()
      showBanner("Cleared local offline sync queue.")
    }
  }
  fun triggerSync() = performTriggerSync()

  // =========================================================================
  // KITCHEN, MEALS, RECIPES, INVENTORY, GROCERIES & IMPORTS (MainViewModelKitchenActions.kt)
  // =========================================================================

  fun startCooking(recipe: Recipe, meal: PlannedMeal?) = performStartCooking(recipe, meal)
  fun toggleCookingTimer(index: Int) = performToggleCookingTimer(index)
  fun resetCookingTimer(index: Int) = performResetCookingTimer(index)
  fun finishCookingAndServe(meal: PlannedMeal?, recipe: Recipe) = performFinishCookingAndServe(meal, recipe)
  fun savePlannedMeal(meal: PlannedMeal) = performSavePlannedMeal(meal)
  fun deletePlannedMeal(id: String) = performDeletePlannedMeal(id)
  fun updateMealPrepStatus(mealId: String, status: PrepStatus) = performUpdateMealPrepStatus(mealId, status)
  fun swapMeals(mealA: PlannedMeal, mealB: PlannedMeal) = performSwapMeals(mealA, mealB)
  fun saveRecipe(recipe: Recipe) = performSaveRecipe(recipe)
  fun deleteRecipe(id: String) = performDeleteRecipe(id)
  fun toggleFavorite(recipeId: String) = performToggleFavorite(recipeId)
  fun saveInventoryItem(item: InventoryItem) = performSaveInventoryItem(item)
  fun deleteInventoryItem(id: String) = performDeleteInventoryItem(id)
  fun saveGroceryItem(item: GroceryItem) = performSaveGroceryItem(item)
  fun toggleGroceryPurchased(itemId: String) = performToggleGroceryPurchased(itemId)
  fun markAllGroceryItemsPurchased(purchased: Boolean) = performMarkAllGroceryItemsPurchased(purchased)
  fun assignGroceryItemToMember(itemId: String, member: FamilyMember?) =
    performAssignGroceryItemToMember(itemId, member)
  fun assignGroceryAisleToMember(category: InventoryCategory, member: FamilyMember?) =
    performAssignGroceryAisleToMember(category, member)
  fun deleteGroceryItem(id: String) = performDeleteGroceryItem(id)
  fun generateGroceryListFromPlan() = performGenerateGroceryListFromPlan()
  fun syncLowStockOnlyToGroceryList() = performSyncLowStockOnlyToGroceryList()
  fun completeShoppingTrip(checkoutAllItems: Boolean = false) =
    performCompleteShoppingTrip(checkoutAllItems)
  fun clearPurchasedGroceries() = performClearPurchasedGroceries()
  fun logFoodWaste(record: FoodWasteRecord, deductInventoryItemId: String? = null) =
    performLogFoodWaste(record, deductInventoryItemId)
  fun saveFamilyMember(member: FamilyMember) = performSaveFamilyMember(member)
  fun deleteFamilyMember(id: String) = performDeleteFamilyMember(id)
  fun approveAiMealRecommendation(rec: AiMealRecommendation) = performApproveAiMealRecommendation(rec)
  fun extractRecipesFromPdfUri(pdfUri: Uri) = performExtractRecipesFromPdfUri(pdfUri)
  fun importFromSamsungFoodInput(rawInput: String) = performImportFromSamsungFoodInput(rawInput)
  fun generateExactAiPhotoForRecipe(recipe: Recipe) = performGenerateExactAiPhotoForRecipe(recipe)
  fun updateRecipePhotoFromPickerUri(recipe: Recipe, imageUri: Uri) =
    performUpdateRecipePhotoFromPickerUri(recipe, imageUri)
  fun retryLastImportExtraction() {
    val current = _importExtractionState.value
    if (current !is RecipeImportExtractionUiState.Error) return
    when (current.retryAction) {
      RecipeImportRetryAction.PDF -> current.lastPdfUri?.let { extractRecipesFromPdfUri(it) }
      RecipeImportRetryAction.SAMSUNG_FOOD -> current.lastSamsungFoodInput?.let { importFromSamsungFoodInput(it) }
    }
  }
  fun clearImportExtractionState() {
    importExtractionJob?.cancel()
    importExtractionJob = null
    _importExtractionState.value = RecipeImportExtractionUiState.Idle
  }
  fun saveAllExtractedRecipes(extractedRecipes: List<Recipe>) =
    performSaveAllExtractedRecipes(extractedRecipes)
  fun handleIncomingSharedText(sharedText: String) {
    val trimmed = sharedText.trim()
    if (trimmed.isBlank()) return
    enterSpace(SpaceWorkspace.KITCHEN, 2)
    openRecipeImporterOnTab(1)
    importFromSamsungFoodInput(trimmed)
  }
  fun handleIncomingSharedPdf(pdfUri: Uri) {
    enterSpace(SpaceWorkspace.KITCHEN, 2)
    openRecipeImporterOnTab(0)
    extractRecipesFromPdfUri(pdfUri)
  }
  fun openCookbookTab(bannerText: String? = null) {
    _activeSpace.value = SpaceWorkspace.KITCHEN
    _activeSubScreen.value = null
    _currentTab.value = 2
    if (!bannerText.isNullOrBlank()) {
      showBanner(bannerText)
    }
  }
  fun openRecipeInCookbook(recipe: Recipe, bannerText: String? = null) {
    _activeSpace.value = SpaceWorkspace.KITCHEN
    _currentTab.value = 2
    _selectedRecipe.value = recipe
    _activeSubScreen.value = SubScreen.RECIPE_DETAIL
    if (!bannerText.isNullOrBlank()) {
      showBanner(bannerText)
    }
  }
  fun handleScannedQrPayload(payload: String) = performHandleScannedQrPayload(payload)

  // =========================================================================
  // NOTIFICATIONS, SETTINGS, STORAGE, BACKUP, CALENDAR SYNC & EMAIL (MainViewModelCalendarBackupPrefs.kt)
  // =========================================================================

  fun updateReminderSettings(newSettings: com.example.familyos.model.ReminderSettings) =
    performUpdateReminderSettings(newSettings)
  fun updateMealReminderLeadTime(meal: PlannedMeal, leadMinutes: Int) =
    performUpdateMealReminderLeadTime(meal, leadMinutes)
  fun markMealSyncedToCalendar(meal: PlannedMeal) = performMarkMealSyncedToCalendar(meal)
  fun updateDeviceNotificationPrefs(newPrefs: com.example.familyos.model.DeviceNotificationPreferences) =
    performUpdateDeviceNotificationPrefs(newPrefs)
  fun rearmAllNotificationsNow() = performRearmAllNotificationsNow()
  fun markNotificationRead(id: String) {
    viewModelScope.launch { repository.markNotificationRead(id) }
  }
  fun markAllNotificationsRead() {
    viewModelScope.launch {
      repository.markAllNotificationsRead()
      showBanner("Marked all notifications as read.")
    }
  }
  fun deleteNotificationRecord(id: String) {
    viewModelScope.launch { repository.deleteNotificationRecord(id) }
  }
  fun clearReadNotifications() {
    viewModelScope.launch {
      repository.deleteReadNotifications()
      showBanner("Cleared read notifications from inbox.")
    }
  }
  fun clearAllNotifications() {
    viewModelScope.launch {
      repository.clearAllNotifications()
      showBanner("Cleared Notification Center inbox.")
    }
  }
  fun snoozeNotificationRecord(
    record: com.example.familyos.model.NotificationInboxRecord,
    snoozeMinutes: Int = _deviceNotificationPrefs.value.defaultSnoozeMinutes
  ) = performSnoozeNotificationRecord(record, snoozeMinutes)
  fun completeNotificationRecord(record: com.example.familyos.model.NotificationInboxRecord) =
    performCompleteNotificationRecord(record)
  fun sendTestNotification(
    spaceKey: com.example.familyos.model.NotificationSpaceKey,
    urgent: Boolean = false
  ) = performSendTestNotification(spaceKey, urgent)

  fun openSettingsSubmenu(tab: com.example.familyos.model.SettingsSubmenuTab) {
    val safeTab = if (
      tab.domain == com.example.familyos.model.SettingsCategoryDomain.ADMIN &&
      !actorGovernance.value.isAdmin
    ) {
      com.example.familyos.model.SettingsSubmenuTab.APPEARANCE_CARDS
    } else {
      tab
    }
    _activeSettingsTab.value = safeTab
    _activeSubScreen.value = SubScreen.SETTINGS
    if (safeTab == com.example.familyos.model.SettingsSubmenuTab.DATABASE_BACKUP ||
      safeTab == com.example.familyos.model.SettingsSubmenuTab.PLAY_STORE_READY
    ) {
      refreshStorageAudit()
    }
  }

  fun setActiveSettingsTab(tab: com.example.familyos.model.SettingsSubmenuTab) {
    val safeTab = if (
      tab.domain == com.example.familyos.model.SettingsCategoryDomain.ADMIN &&
      !actorGovernance.value.isAdmin
    ) {
      com.example.familyos.model.SettingsSubmenuTab.APPEARANCE_CARDS
    } else {
      tab
    }
    _activeSettingsTab.value = safeTab
    if (safeTab == com.example.familyos.model.SettingsSubmenuTab.DATABASE_BACKUP ||
      safeTab == com.example.familyos.model.SettingsSubmenuTab.PLAY_STORE_READY
    ) {
      refreshStorageAudit()
    }
  }

  fun selectSettingsDomain(domain: com.example.familyos.model.SettingsCategoryDomain) {
    if (domain == com.example.familyos.model.SettingsCategoryDomain.ADMIN && !actorGovernance.value.isAdmin) {
      setActiveSettingsTab(com.example.familyos.model.SettingsSubmenuTab.APPEARANCE_CARDS)
      return
    }
    val current = _activeSettingsTab.value
    if (current.domain != domain) {
      val firstInDomain = com.example.familyos.model.SettingsSubmenuTab.entries.first { it.domain == domain }
      setActiveSettingsTab(firstInDomain)
    }
  }
  fun updateAppSettings(newSettings: com.example.familyos.model.AppSettings) =
    performUpdateAppSettings(newSettings)
  fun setMeasurementSystem(system: com.example.familyos.model.MeasurementSystemPreference) =
    performSetMeasurementSystem(system)
  fun toggleDesignEdition() = performToggleDesignEdition()
  fun cycleThemeMode() = performCycleThemeMode()
  fun setThemeMode(mode: com.example.familyos.model.ThemeModePreference) = performSetThemeMode(mode)
  fun setMoodTheme(mood: AppMoodTheme) = performSetMoodTheme(mood)
  fun updateFoodBudget(newBudget: FoodBudget) = performUpdateFoodBudget(newBudget)

  fun applyDefaultCardStyleToAllRecipes() {
    if (!actorGovernance.value.isAdmin) {
      showBanner("🔒 Only an Admin can batch-overwrite all family recipe card styles.")
      return
    }
    viewModelScope.launch {
      val updatedRecipes = repository.applyDefaultCardStyleToAllRecipes(_appSettings.value.defaultCardStyle)
      launchCloudSync { hid, uids ->
        updatedRecipes.forEach { recipe ->
          cloudWorkspaceSyncRepo.upsertRecipe(hid, recipe, uids)
        }
      }
    }
  }

  fun restoreStarterSeedData() {
    if (!actorGovernance.value.isAdmin) {
      showBanner("🔒 Only an Admin can restore starter sample data.")
      return
    }
    viewModelScope.launch {
      repository.restoreStarterSeedData()
      rearmAllAlarmsInternal()
      refreshStorageAuditInternal()
      WidgetUpdateDispatcher.refreshAll(getApplication())
      launchCloudSync { hid, uids ->
        pushFullWorkspaceToCloudInternal(
          householdId = hid,
          memberUids = uids,
          deleteMissingRemote = false
        )
      }
    }
  }

  fun clearMovementHistory() {
    if (!actorGovernance.value.isAdmin) {
      showBanner("🔒 Only an Admin can clear household stock movement logs.")
      return
    }
    viewModelScope.launch {
      repository.clearMovementHistory()
      launchCloudSync { hid, _ -> cloudWorkspaceSyncRepo.clearAllMovements(hid) }
      refreshStorageAuditInternal()
    }
  }

  /**
   * Clears ONLY this device's local database and temporary cache for the current user.
   * Cloud Firestore household records and other family members' devices remain completely intact.
   * Available to every user inside General Settings -> Local Data & Privacy.
   */
  fun clearMyLocalDeviceData() {
    viewModelScope.launch {
      repository.wipeAllUserData()
      StorageBackupManager.clearAppCache(
        context = getApplication(),
        lastBackupTimestampMillis = lastBackupTimestampMillis
      )
      refreshStorageAuditInternal()
      WidgetUpdateDispatcher.refreshAll(getApplication())
      showBanner("Cleared your local device data and cache. Cloud household data remains intact.")
    }
  }

  fun wipeAllLocalDeviceData() = clearMyLocalDeviceData()

  fun refreshStorageAudit() {
    viewModelScope.launch { refreshStorageAuditInternal() }
  }

  fun clearAppCache() {
    viewModelScope.launch {
      val (reclaimed, updatedSummary) = StorageBackupManager.clearAppCache(
        context = getApplication(),
        lastBackupTimestampMillis = lastBackupTimestampMillis
      )
      _deviceStorageSummary.value = updatedSummary
      val reclaimedStr = StorageBackupManager.formatBytes(reclaimed)
      showBanner(
        if (reclaimed > 0L) "Cleared $reclaimedStr of temporary app cache."
        else "App cache is already clean (0 B to clear)."
      )
    }
  }

  fun exportHouseholdBackup(uri: Uri) = performExportHouseholdBackup(uri)
  fun importHouseholdBackup(uri: Uri) = performImportHouseholdBackup(uri)

  fun updateCalendarSyncPrefs(newPrefs: com.example.familyos.model.CalendarSyncModulePreferences) {
    _calendarSyncPrefs.value = newPrefs
    viewModelScope.launch {
      settingsStorageManager.saveCalendarSyncPreferences(newPrefs)
    }
  }
  fun refreshDeviceCalendarsAndImports() = performRefreshDeviceCalendarsAndImports()
  fun runTwoWayCalendarSync() = performRunTwoWayCalendarSync()
  fun importDeviceEventIntoFamilyCalendar(imported: com.example.familyos.model.ImportedDeviceCalendarEvent) =
    performImportDeviceEventIntoFamilyCalendar(imported)
  fun exportHouseholdScheduleIcs(windowDays: Int = 14) = performExportHouseholdScheduleIcs(windowDays)
  fun exportSingleCalendarEventIcs(event: com.example.familyos.model.FamilyCalendarEvent) =
    performExportSingleCalendarEventIcs(event)
  fun saveEmailRecipientPreset(preset: com.example.familyos.model.EmailRecipientPreset) =
    performSaveEmailRecipientPreset(preset)
  fun buildHouseholdEmailDraft(template: com.example.familyos.model.EmailTemplateType) =
    performBuildHouseholdEmailDraft(template)
  fun launchHouseholdEmailComposer(
    recipientsCsv: String,
    subject: String,
    body: String,
    attachPdf: Boolean,
    pdfSheetIds: List<String>,
    useInkSaverPdf: Boolean,
    attachIcs: Boolean,
    icsWindowDays: Int
  ) = performLaunchHouseholdEmailComposer(
    recipientsCsv, subject, body, attachPdf, pdfSheetIds, useInkSaverPdf, attachIcs, icsWindowDays
  )

  // =========================================================================
  // ADMIN GOVERNANCE & BRANDING
  // =========================================================================

  internal fun persistAndSyncPermissionsPolicy(
    updatedPolicy: HouseholdPermissionsPolicy,
    activitySummary: String
  ) {
    val cleanPolicy = updatedPolicy.copy(appBranding = updatedPolicy.appBranding.sanitized())
    _permissionsPolicy.value = cleanPolicy
    AppBrandingController.cacheBranding(getApplication(), cleanPolicy.appBranding)
    viewModelScope.launch {
      settingsStorageManager.savePermissionsPolicyJson(GovernancePolicySerializer.toJson(cleanPolicy))
      repository.enqueuePermissionsPolicySync()
      launchCloudSync(
        clearQueueEntities = listOf("PERMISSIONS_POLICY" to "permissions"),
        activityCategory = ActivityCategory.HOUSEHOLD,
        activityAction = ActivityAction.UPDATED,
        activitySummary = activitySummary,
        activityDeepLink = "familyos://sync"
      ) { hid, uids ->
        val admins = (_householdAdminUids.value + cleanPolicy.adminUids)
          .filter { it.isNotBlank() }
          .distinct()
        cloudWorkspaceSyncRepo.upsertPermissionsPolicy(
          householdId = hid,
          policy = cleanPolicy,
          adminUids = admins,
          coMemberUids = uids
        ).getOrThrow()
      }
    }
  }

  private fun resolveActiveMoodLauncherColors(): Pair<Int, Int> {
    return when (_appSettings.value.moodTheme) {
      AppMoodTheme.ROYAL_INDIGO_GLASS -> 0xFF3950C6.toInt() to 0xFF9FB4FF.toInt()
      AppMoodTheme.BOTANICAL_SANCTUARY -> 0xFF122925.toInt() to 0xFF81C784.toInt()
      AppMoodTheme.COASTAL_TIDE -> 0xFF133447.toInt() to 0xFF7DD3FC.toInt()
      AppMoodTheme.WARM_TERRACOTTA -> 0xFF4A2018.toInt() to 0xFFFDBA74.toInt()
      AppMoodTheme.SOFT_LAVENDER -> 0xFF2E1E4A.toInt() to 0xFFC4B5FD.toInt()
      AppMoodTheme.ROAST_ESPRESSO -> 0xFF241913.toInt() to 0xFFE7C07B.toInt()
    }
  }

  internal fun syncLauncherIconPresetIfNeeded(preset: LauncherIconPreset) {
    val app = getApplication<Application>()
    val localOverride = AppBrandingController.getDevicePreferredLauncherIconPreset(app)
    val effectivePreset = localOverride ?: preset
    if (lastAppliedLauncherPreset == effectivePreset && _activeDeviceLauncherIcon.value == effectivePreset) return
    val applied = runCatching {
      AppBrandingController.applyLauncherIconPreset(app, effectivePreset)
    }.getOrDefault(false)
    if (applied) {
      lastAppliedLauncherPreset = effectivePreset
      _activeDeviceLauncherIcon.value = effectivePreset
    }
  }

  /**
   * Immediately switches the Android Home Screen & App Drawer icon for this device.
   * Works for ANY household member without requiring admin permissions; when called by an
   * Admin/Creator, also syncs the chosen preset to household branding.
   */
  fun switchAppLauncherIcon(preset: LauncherIconPreset) {
    val app = getApplication<Application>()
    val applied = AppBrandingController.applyLauncherIconPreset(app, preset)
    if (!applied) {
      showBanner("⚠️ Couldn't switch the app icon on this device. Please try again.")
      return
    }
    AppBrandingController.saveDevicePreferredLauncherIconPreset(app, preset)
    lastAppliedLauncherPreset = preset
    _activeDeviceLauncherIcon.value = preset

    if (actorGovernance.value.canManageMemberPermissions()) {
      val current = _permissionsPolicy.value.appBranding.sanitized()
      if (current.launcherIconPreset != preset) {
        val updated = current.copy(
          launcherIconPreset = preset,
          updatedByName = actorGovernance.value.actorName.ifBlank { getActivePersonName() },
          updatedAtMillis = System.currentTimeMillis()
        )
        AppBrandingController.cacheBranding(app, updated)
        persistAndSyncPermissionsPolicy(
          _permissionsPolicy.value.copy(appBranding = updated),
          "Changed app icon to '${preset.displayName}'"
        )
      }
    }
    showBanner("App icon switched to '${preset.displayName}'! Your home screen may take 1–2 seconds to refresh.")
  }

  /**
   * Allows any user (admin or member) to pick any photo from their gallery and pin it as a
   * custom adaptive Home Screen icon on their device via Android's native Pin Shortcut flow.
   */
  fun pinPersonalPhotoLauncherIcon(
    photoUri: Uri,
    frameStyle: com.example.familyos.model.LauncherPhotoFrameStyle = com.example.familyos.model.LauncherPhotoFrameStyle.ADAPTIVE_FULL_BLEED,
    hostContext: Context? = null
  ) {
    val targetContext = hostContext ?: getApplication<Application>()
    val (moodBg, moodAccent) = resolveActiveMoodLauncherColors()
    val appLabel = appBranding.value.effectiveAppName
    viewModelScope.launch {
      val result = AppBrandingController.pinPersonalPhotoAsHomeIcon(
        context = targetContext,
        photoUri = photoUri,
        label = appLabel,
        frameStyle = frameStyle,
        moodBgArgb = moodBg,
        moodAccentArgb = moodAccent
      )
      when (result) {
        com.example.familyos.domain.HomeIconPinResult.PIN_REQUESTED ->
          showBanner("Tap 'Add' on Android's prompt to place your custom photo icon on the Home screen!")
        com.example.familyos.domain.HomeIconPinResult.UPDATED_IN_PLACE ->
          showBanner("Updated your custom Home screen icon!")
        com.example.familyos.domain.HomeIconPinResult.UNSUPPORTED_LAUNCHER ->
          showBanner("Your current launcher doesn't allow app-pinned photo icons — use any of the 8 built-in adaptive icons above!")
        else ->
          showBanner("⚠️ Could not create custom photo icon. Please try another image.")
      }
    }
  }

  internal fun evaluateSyncedCustomHomeIcon(
    branding: AppBrandingConfig,
    isFromRemoteSync: Boolean
  ) {
    val clean = branding.sanitized()
    if (!clean.hasCustomLauncherPhoto) {
      _pendingHomeIconPinPrompt.value = null
      return
    }
    val app = getApplication<Application>()
    val (moodBg, moodAccent) = resolveActiveMoodLauncherColors()
    val revision = clean.launcherIconRevision.takeIf { it > 0L } ?: clean.updatedAtMillis
    val alreadyPinned = AppBrandingController.isCustomHomeIconPinned(app)

    if (alreadyPinned) {
      val updated = AppBrandingController.refreshPinnedCustomLauncherIconIfPinned(
        context = app,
        branding = clean,
        moodBgArgb = moodBg,
        moodAccentArgb = moodAccent
      )
      if (revision > handledLauncherIconRevision) {
        handledLauncherIconRevision = revision
        viewModelScope.launch {
          settingsStorageManager.saveHandledLauncherIconRevision(revision)
        }
        if (isFromRemoteSync && updated) {
          showBanner("Updated your Home screen icon to '${clean.effectiveAppName}'.")
        }
      }
      _pendingHomeIconPinPrompt.value = null
      return
    }

    if (revision > handledLauncherIconRevision && AppBrandingController.isCustomHomeIconPinSupported(app)) {
      _pendingHomeIconPinPrompt.value = clean
    }
  }

  suspend fun processPickedAppLogoUri(uri: Uri): Result<String> =
    governanceBrandingDelegate.processPickedAppLogoUri(uri)
  suspend fun processPickedLauncherIconUri(uri: Uri): Result<String> =
    governanceBrandingDelegate.processPickedLauncherIconUri(uri)
  fun updateAppBranding(nextBranding: AppBrandingConfig, hostContext: Context? = null) =
    governanceBrandingDelegate.updateAppBranding(nextBranding, hostContext)
  fun pinCustomHomeScreenIcon(
    branding: AppBrandingConfig = appBranding.value,
    hostContext: Context? = null,
    forceRequestPin: Boolean = false
  ) = governanceBrandingDelegate.pinCustomHomeScreenIcon(branding, hostContext, forceRequestPin)
  fun dismissPendingHomeIconPinPrompt() = governanceBrandingDelegate.dismissPendingHomeIconPinPrompt()
  fun resetAppBrandingToDefault() = governanceBrandingDelegate.resetAppBrandingToDefault()
  fun applyMemberRolePreset(member: FamilyMember, preset: HouseholdRolePreset) =
    governanceBrandingDelegate.applyMemberRolePreset(member, preset)
  fun updateMemberSpacePermission(
    member: FamilyMember,
    space: GovernanceSpace,
    permission: SpacePermission
  ) = governanceBrandingDelegate.updateMemberSpacePermission(member, space, permission)
  fun updateMemberSystemPrivilege(
    member: FamilyMember,
    canApproveChores: Boolean,
    canManageBudgetsAndSettings: Boolean,
    canApproveHomeBankTransfers: Boolean? = null,
    canUseAiAssistant: Boolean? = null,
    canExportAndPrint: Boolean? = null
  ) = governanceBrandingDelegate.updateMemberSystemPrivilege(
    member,
    canApproveChores,
    canManageBudgetsAndSettings,
    canApproveHomeBankTransfers,
    canUseAiAssistant,
    canExportAndPrint
  )
  fun updateMemberPermissionProfile(
    member: FamilyMember,
    transform: (com.example.familyos.model.MemberPermissionProfile) -> com.example.familyos.model.MemberPermissionProfile,
    auditSummary: String = "Updated permissions for ${member.name}"
  ) = governanceBrandingDelegate.updateMemberProfile(member, transform, auditSummary)
  fun toggleMemberCoAdmin(member: FamilyMember, promote: Boolean) =
    governanceBrandingDelegate.toggleMemberCoAdmin(member, promote)
  fun resetSpacesByAdmin(
    spaces: Set<ResettableSpace>,
    resetSettingsAndRules: Boolean = false,
    onResult: (Boolean, String) -> Unit = { _, _ -> }
  ) = governanceBrandingDelegate.resetSpacesByAdmin(spaces, resetSettingsAndRules, onResult)
  fun resetAllFamilyDataByCreator(onResult: (Boolean, String) -> Unit = { _, _ -> }) =
    governanceBrandingDelegate.resetAllFamilyDataByCreator(onResult)
  fun toggleHouseholdSpaceEnabled(space: GovernanceSpace, enabled: Boolean) =
    governanceBrandingDelegate.toggleHouseholdSpaceEnabled(space, enabled)
  fun updateHouseholdQuietHours(config: HouseholdQuietHoursConfig) =
    governanceBrandingDelegate.updateHouseholdQuietHours(config)
  fun saveHouseholdRule(rule: HouseholdRule) = governanceBrandingDelegate.saveHouseholdRule(rule)
  fun deleteHouseholdRule(ruleId: String) = governanceBrandingDelegate.deleteHouseholdRule(ruleId)
  fun toggleHouseholdRulePinned(ruleId: String) = governanceBrandingDelegate.toggleHouseholdRulePinned(ruleId)

  // =========================================================================
  // CHORES, REWARDS, SUPPLIES & AI WISHLISTS (MainViewModelChoresAndWishlists.kt)
  // =========================================================================

  fun setAutoGenerateMealChoresEnabled(enabled: Boolean) = performSetAutoGenerateMealChoresEnabled(enabled)
  fun saveChore(chore: HouseholdChore) = performSaveChore(chore)
  fun deleteChore(choreId: String) = performDeleteChore(choreId)
  fun restoreDeletedChore(choreId: String) = performRestoreDeletedChore(choreId)
  fun restoreAllDeletedChores() = performRestoreAllDeletedChores()
  fun permanentlyDeleteChore(choreId: String) = performPermanentlyDeleteChore(choreId)
  fun emptyDeletedChoresTrash() = performEmptyDeletedChoresTrash()
  fun toggleChoreChecklistStep(chore: HouseholdChore, stepId: String) =
    performToggleChoreChecklistStep(chore, stepId)
  fun completeOrSubmitChore(
    chore: HouseholdChore,
    actor: FamilyMember? = null,
    beforePhotoUri: String = chore.beforePhotoUri,
    afterPhotoUri: String = chore.afterPhotoUri,
    lowSupplyIds: List<String> = emptyList()
  ) = performCompleteOrSubmitChore(chore, actor, beforePhotoUri, afterPhotoUri, lowSupplyIds)
  fun approveChore(chore: HouseholdChore) = performApproveChore(chore)
  fun undoChoreCompletion(chore: HouseholdChore) = performUndoChoreCompletion(chore)
  fun rejectChore(chore: HouseholdChore, feedbackNote: String) = performRejectChore(chore, feedbackNote)
  fun rotateChoreNow(chore: HouseholdChore) = performRotateChoreNow(chore)
  fun claimOpenChore(chore: HouseholdChore) = performClaimOpenChore(chore)
  fun syncMealLinkedChoresNow(silent: Boolean = false) {
    viewModelScope.launch { syncMealLinkedChoresNowInternal(silent) }
  }
  fun saveChoreReward(reward: ChoreReward) = performSaveChoreReward(reward)
  fun deleteChoreReward(rewardId: String) = performDeleteChoreReward(rewardId)
  fun redeemChoreReward(reward: ChoreReward) = performRedeemChoreReward(reward)
  fun saveChoreSupply(supply: ChoreSupplyItem) = performSaveChoreSupply(supply)
  fun deleteChoreSupply(supplyId: String) = performDeleteChoreSupply(supplyId)
  fun cycleChoreSupplyStock(supply: ChoreSupplyItem) = performCycleChoreSupplyStock(supply)
  fun adjustChoreSupplyQuantity(supply: ChoreSupplyItem, delta: Double) =
    performAdjustChoreSupplyQuantity(supply, delta)
  fun pushChoreSupplyToShopping(supply: ChoreSupplyItem) = performPushChoreSupplyToShopping(supply)
  fun pushAllLowChoreSuppliesToShopping() = performPushAllLowChoreSuppliesToShopping()

  fun runAiWishlistAudit(
    space: SpaceWorkspace,
    focusPillars: Set<WishlistGoalPillar> = WishlistGoalPillar.entries.toSet(),
    customFocus: String = ""
  ) = performRunAiWishlistAudit(space, focusPillars, customFocus)
  fun saveAiWishlistSuggestion(suggestion: AiWishlistSuggestion, isPrivate: Boolean) =
    performSaveAiWishlistSuggestion(suggestion, isPrivate)
  fun dismissAiWishlistSuggestion(space: SpaceWorkspace, suggestionId: String) =
    performDismissAiWishlistSuggestion(space, suggestionId)
  fun saveWishlistItem(item: WishlistItem) = performSaveWishlistItem(item)
  fun toggleWishlistItemPurchased(item: WishlistItem) = performToggleWishlistItemPurchased(item)
  fun deleteWishlistItem(itemId: String) = performDeleteWishlistItem(itemId)

  override fun onCleared() {
    super.onCleared()
    supabaseRealtimeCollectorJob?.cancel()
    supabaseImmediatePushJob?.cancel()
    supabaseRealtimeStatusJob?.cancel()
    emergencyReadinessDelegate.onCleared()
    rolesAndParentingDelegate.onCleared()
    healthMedicineDelegate.onCleared()
    wealthSustainabilityDelegate.onCleared()
    communicationMasteryDelegate.onCleared()
    familyCompassDelegate.onCleared()
    supabaseWebDelegate.onCleared()
  }
}
