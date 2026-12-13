package com.example.familyos.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familyos.data.remote.CloudHouseholdMembership
import com.example.familyos.domain.GiftBudgetPlan
import com.example.familyos.domain.OverdueCheckInAlert
import com.example.familyos.domain.UpcomingRelationshipDate
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.CareChannel
import com.example.familyos.model.ChoreActivityLog
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdActivityEvent
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdNote
import com.example.familyos.model.HouseholdPermissionsPolicy
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.LibraryGrowthSummaryMetrics
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.SpaceWorkspace
import com.example.familyos.model.SyncDiagnosticsState
import com.example.familyos.ui.components.SpaceAccessRestrictedNotice
import com.example.familyos.ui.screens.FamilyProfilesScreen
import com.example.familyos.ui.screens.LibraryGrowthScreen
import com.example.familyos.ui.screens.OverviewScreen
import com.example.familyos.ui.screens.RelationshipDialogRequest

@Composable
internal fun FamilyOSLibraryGrowthWorkspaceHost(
  viewModel: MainViewModel,
  actorGovernance: ActorGovernanceContext,
  selectedDate: String,
  currentTab: Int,
  realFamilyMembers: List<FamilyMember>,
  activePersonId: String
) {
  if (!actorGovernance.canView(GovernanceSpace.LIBRARY_GROWTH)) {
    SpaceAccessRestrictedNotice(
      spaceTitle = GovernanceSpace.LIBRARY_GROWTH.displayName,
      roleBadgeLabel = actorGovernance.roleBadgeLabel
    )
    return
  }

  val libraryBooks by viewModel.libraryBooks.collectAsStateWithLifecycle()
  val studyAreas by viewModel.studyAreas.collectAsStateWithLifecycle()
  val growthGoals by viewModel.growthGoals.collectAsStateWithLifecycle()
  val studySessions by viewModel.studySessions.collectAsStateWithLifecycle()
  val studyNotes by viewModel.studyNotes.collectAsStateWithLifecycle()
  val libraryGrowthMetrics by viewModel.libraryGrowthMetrics.collectAsStateWithLifecycle()
  val aiBookRecommendations by viewModel.aiBookRecommendations.collectAsStateWithLifecycle()
  val aiStudyPlan by viewModel.aiStudyPlan.collectAsStateWithLifecycle()
  val isGeneratingLibraryAi by viewModel.isGeneratingLibraryAi.collectAsStateWithLifecycle()
  val libraryAiErrorMessage by viewModel.libraryAiErrorMessage.collectAsStateWithLifecycle()
  val visualStudyCards by viewModel.visualStudyCards.collectAsStateWithLifecycle()
  val visualStudyAiState by viewModel.visualStudyAiState.collectAsStateWithLifecycle()
  val wealthMastery by viewModel.wealthMasteryOverview.collectAsStateWithLifecycle()
  val commMastery by viewModel.communicationMasteryOverview.collectAsStateWithLifecycle()
  val compassDismissedTips by viewModel.compassDismissedTipKeys.collectAsStateWithLifecycle()

  val todayEpochDay = remember(selectedDate) {
    runCatching { java.time.LocalDate.parse(selectedDate).toEpochDay() }
      .getOrElse { System.currentTimeMillis() / 86_400_000L }
  }

  LibraryGrowthScreen(
    subTabIndex = currentTab.coerceIn(0, 3),
    onSelectSubTab = { viewModel.setTab(it) },
    books = libraryBooks,
    studyAreas = studyAreas,
    growthGoals = growthGoals,
    studySessions = studySessions,
    studyNotes = studyNotes,
    metrics = libraryGrowthMetrics,
    familyMembers = realFamilyMembers,
    activeMemberId = activePersonId,
    todayEpochDay = todayEpochDay,
    aiBookRecommendations = aiBookRecommendations,
    aiStudyPlan = aiStudyPlan,
    isGeneratingAi = isGeneratingLibraryAi,
    aiErrorMessage = libraryAiErrorMessage,
    onSaveBook = { viewModel.saveLibraryBook(it) },
    onDeleteBook = { viewModel.deleteLibraryBook(it) },
    onIncrementBookPages = { book, pages -> viewModel.incrementBookPages(book, pages) },
    onReturnLentBook = { viewModel.returnLentBook(it) },
    onSaveStudyArea = { viewModel.saveStudyArea(it) },
    onDeleteStudyArea = { viewModel.deleteStudyArea(it) },
    onScheduleStudyAreaOnCalendar = { viewModel.scheduleStudyAreaBlockOnCalendar(it) },
    onSaveGrowthGoal = { viewModel.saveGrowthGoal(it) },
    onDeleteGrowthGoal = { viewModel.deleteGrowthGoal(it) },
    onToggleGoalMilestone = { goal, milestoneId -> viewModel.toggleGoalMilestone(goal, milestoneId) },
    onLogGoalHabit = { goal, mins -> viewModel.logGoalHabit(goal, mins) },
    onCompleteFocusSession = { memberId, preset, durationMinutes, title, pagesRead, takeaway, area, book, goal ->
      viewModel.completeFocusSession(
        memberId = memberId,
        preset = preset,
        durationMinutes = durationMinutes,
        title = title,
        pagesRead = pagesRead,
        takeaway = takeaway,
        studyArea = area,
        book = book,
        goal = goal
      )
    },
    onSaveStudyNote = { viewModel.saveStudyNote(it) },
    onDeleteStudyNote = { viewModel.deleteStudyNote(it) },
    onRequestAiBookRecommendations = { interest -> viewModel.requestAiBookRecommendations(interest) },
    onRequestAiStudyPlan = { pillar, topic -> viewModel.requestAiPersonalStudyPlan(pillar, topic) },
    visualStudyCards = visualStudyCards,
    visualStudyAiState = visualStudyAiState,
    onAttachBookCoverPhoto = { bookId, uri -> viewModel.attachLibraryBookCoverPhoto(bookId, uri) },
    onClearBookCoverPhoto = { bookId -> viewModel.clearLibraryBookCoverPhoto(bookId) },
    onAttachStudyAreaHeroPhoto = { areaId, uri -> viewModel.attachStudyAreaHeroPhoto(areaId, uri) },
    onAddStudyAreaGalleryPhoto = { areaId, uri -> viewModel.addStudyAreaGalleryPhoto(areaId, uri) },
    onRemoveStudyAreaGalleryPhoto = { areaId, path -> viewModel.removeStudyAreaGalleryPhoto(areaId, path) },
    onAttachStudyNotePhoto = { noteId, uri, caption -> viewModel.attachStudyNotePhoto(noteId, uri, caption) },
    onClearStudyNotePhoto = { noteId -> viewModel.clearStudyNotePhoto(noteId) },
    onGenerateAiVisualStudyCard = { topic, takeaway, style, bookId, noteId, createNote ->
      viewModel.generateAiVisualStudyCard(topic, takeaway, style, bookId, noteId, createNote)
    },
    onDeleteVisualStudyCard = { cardId -> viewModel.deleteVisualStudyCard(cardId) },
    onClearVisualStudyAiState = { viewModel.clearVisualStudyAiState() },
    onStatusBanner = { msg -> viewModel.showBanner(msg) },
    onOpenPrintSheet = { sheetType ->
      viewModel.openQuickPrint(
        title = sheetType.title,
        sheets = listOf(sheetType)
      )
    },
    wealthMasteryPercent = wealthMastery.householdMasteryPercent,
    wealthMasteryTier = wealthMastery.tierLabel,
    onOpenWealthAcademy = {
      viewModel.openFinanceWealthAcademy(com.example.familyos.model.WealthWorkspaceSection.ACADEMY)
    },
    commMasteryPercent = commMastery.householdMasteryPercent,
    commMasteryTier = commMastery.tierLabel,
    onOpenCommunicationMastery = {
      viewModel.openRelationshipsMastery(com.example.familyos.model.CommunicationWorkspaceSection.STUDIO)
    },
    quickStartTipContent = {
      com.example.familyos.guide.ui.SpaceQuickStartTipCard(
        tipKey = "tip_library",
        dismissedTipKeys = compassDismissedTips,
        onDismissTip = { viewModel.dismissCompassSpaceTip(it) },
        onOpenGuideHub = { viewModel.openFamilyGuideHub() }
      )
    }
  )
}

@Composable
internal fun FamilyOSAdminHouseholdHost(
  viewModel: MainViewModel,
  familyMembers: List<FamilyMember>,
  householdName: String,
  householdInviteCode: String,
  isHouseholdCreator: Boolean,
  actorGovernance: ActorGovernanceContext,
  permissionsPolicy: HouseholdPermissionsPolicy,
  foundingCreatorUid: String,
  foundingCreatorMemberId: String,
  pendingJoinRequests: List<CloudHouseholdMembership>,
  relationshipPeople: List<RelationshipPerson>,
  upcomingRelationshipDates: List<UpcomingRelationshipDate>,
  giftBudgetPlan: GiftBudgetPlan?,
  currencySymbol: String,
  onOpenBrandingStudio: () -> Unit,
  onOpenCleanSlateReset: () -> Unit,
  onOpenSyncCenter: () -> Unit,
  onOpenRelationshipDialog: (RelationshipDialogRequest) -> Unit
) {
  val adminAuditLogs by viewModel.adminAuditLogs.collectAsStateWithLifecycle()
  val invitesLocked by viewModel.householdInvitesLocked.collectAsStateWithLifecycle()
  val isTransferringOwnership by viewModel.isTransferringOwnership.collectAsStateWithLifecycle()

  FamilyProfilesScreen(
    familyMembers = familyMembers,
    householdName = householdName,
    householdInviteCode = householdInviteCode,
    invitesLocked = invitesLocked,
    isHouseholdCreator = isHouseholdCreator,
    isTransferringOwnership = isTransferringOwnership,
    actorGovernance = actorGovernance,
    permissionsPolicy = permissionsPolicy,
    foundingCreatorUid = foundingCreatorUid,
    foundingCreatorMemberId = foundingCreatorMemberId,
    pendingJoinRequests = pendingJoinRequests,
    adminAuditLogs = adminAuditLogs,
    onUpdateHouseholdName = { viewModel.updateHouseholdName(it) },
    onRegenerateFamilyCode = { viewModel.regenerateUniqueFamilyCode() },
    onToggleInvitesLocked = { viewModel.toggleHouseholdInvitesLocked(it) },
    onApproveJoinRequest = { membership, preset -> viewModel.approveJoinRequest(membership, preset) },
    onDeclineJoinRequest = { viewModel.declineJoinRequest(it) },
    onApplyRolePreset = { member, preset -> viewModel.applyMemberRolePreset(member, preset) },
    onUpdateSpacePermission = { member, space, perm -> viewModel.updateMemberSpacePermission(member, space, perm) },
    onUpdateSystemPrivilege = { member, approveChores, manageSettings ->
      viewModel.updateMemberSystemPrivilege(member, approveChores, manageSettings)
    },
    onUpdateMemberProfile = { member, transform, summary ->
      viewModel.updateMemberPermissionProfile(member, transform, summary)
    },
    onStartPreviewAsMember = { member ->
      viewModel.startAdminPreviewAsMember(member)
    },
    onToggleCoAdmin = { member, promote -> viewModel.toggleMemberCoAdmin(member, promote) },
    onTransferOwnership = { targetMember -> viewModel.transferHouseholdOwnership(targetMember) },
    onToggleSpaceEnabled = { space, enabled -> viewModel.toggleHouseholdSpaceEnabled(space, enabled) },
    onUpdateQuietHours = { config -> viewModel.updateHouseholdQuietHours(config) },
    onSaveHouseRule = { rule -> viewModel.saveHouseholdRule(rule) },
    onDeleteHouseRule = { ruleId -> viewModel.deleteHouseholdRule(ruleId) },
    onToggleHouseRulePinned = { ruleId -> viewModel.toggleHouseholdRulePinned(ruleId) },
    onClearAuditLogs = { viewModel.clearAdminAuditLogs() },
    onOpenBrandingStudio = onOpenBrandingStudio,
    onOpenCleanSlateReset = onOpenCleanSlateReset,
    onOpenSyncCenter = onOpenSyncCenter,
    onSaveMember = { viewModel.saveFamilyMember(it) },
    onDeleteMember = { viewModel.deleteFamilyMember(it) },
    onShowBanner = { viewModel.showBanner(it) },
    onBack = { viewModel.closeSubScreen() },
    relationshipPeople = relationshipPeople,
    upcomingRelationshipDates = upcomingRelationshipDates,
    giftBudgetPlan = giftBudgetPlan,
    currencySymbol = currencySymbol,
    onOpenCareComposer = { person, channel, nextDate ->
      onOpenRelationshipDialog(
        RelationshipDialogRequest.OpenCareComposer(
          targetId = person.id,
          displayName = person.fullName,
          isExternalContact = false,
          occasionTitle = nextDate?.title ?: person.roleOrTitle,
          milestoneType = nextDate?.milestoneType,
          yearsCount = nextDate?.yearsCount,
          initialChannel = channel,
          phone = person.phone,
          whatsappNumber = person.whatsappNumber,
          email = person.email,
          instagramHandle = person.instagramHandle,
          preferencesNotes = person.preferencesNotes,
          giftIdeas = person.giftIdeas,
          daysUntil = nextDate?.daysUntil ?: 0
        )
      )
    },
    onOpenGiftSheet = { person ->
      onOpenRelationshipDialog(
        RelationshipDialogRequest.OpenGiftSheet(
          targetId = person.id,
          displayName = person.fullName,
          isExternalContact = false,
          occasionTitle = person.roleOrTitle
        )
      )
    },
    onOpenGiftPlanner = {
      onOpenRelationshipDialog(RelationshipDialogRequest.OpenGiftPlanner)
    }
  )
}

@Composable
internal fun FamilyOSDashboardHost(
  viewModel: MainViewModel,
  todayDate: String,
  plannedMeals: List<PlannedMeal>,
  recipes: List<Recipe>,
  inventory: List<InventoryItem>,
  groceryItems: List<GroceryItem>,
  familyMembers: List<FamilyMember>,
  foodBudget: FoodBudget,
  householdName: String,
  activePersonName: String,
  chores: List<HouseholdChore>,
  choreLogs: List<ChoreActivityLog>,
  activePerson: FamilyMember?,
  actorGovernance: ActorGovernanceContext,
  permissionsPolicy: HouseholdPermissionsPolicy,
  syncDiagnostics: SyncDiagnosticsState,
  pendingJoinRequestsCount: Int,
  wardrobeItemCount: Int,
  wardrobeWashCount: Int,
  bodyCareRoutineCount: Int,
  bodyCareRefillCount: Int,
  openWishlistCount: Int,
  maintenanceTasks: List<MaintenanceTask>,
  householdNotes: List<HouseholdNote>,
  calendarEvents: List<FamilyCalendarEvent>,
  recentActivities: List<HouseholdActivityEvent>,
  isClearingActivityLog: Boolean,
  extractionState: RecipeImportExtractionUiState,
  upcomingRelationshipDates: List<UpcomingRelationshipDate>,
  overdueRelationshipCheckIns: List<OverdueCheckInAlert>,
  relationshipPeople: List<RelationshipPerson>,
  externalContacts: List<ExternalContact>,
  libraryGrowthMetrics: LibraryGrowthSummaryMetrics,
  onOpenUnitConverter: () -> Unit,
  onOpenInventory: () -> Unit,
  onOpenShopping: () -> Unit,
  onOpenWardrobe: () -> Unit,
  onOpenBodyCare: () -> Unit,
  onOpenLibraryGrowth: () -> Unit,
  onOpenWishlists: () -> Unit,
  onOpenHouseholdAdmin: () -> Unit,
  onOpenSyncCenter: () -> Unit,
  onOpenRelationshipCareComposer: (UpcomingRelationshipDate, CareChannel) -> Unit,
  onOpenRelationshipGiftSheet: (UpcomingRelationshipDate) -> Unit,
  onOpenRelationshipDialog: (RelationshipDialogRequest) -> Unit
) {
  val financeSummary by viewModel.financeCashFlowSummary.collectAsStateWithLifecycle()
  val financeActiveProfile by viewModel.financeActiveProfile.collectAsStateWithLifecycle()
  val financeAlerts by viewModel.financeHouseholdAlerts.collectAsStateWithLifecycle()
  val pendingHomeBankCount by viewModel.pendingHomeBankTransfersCount.collectAsStateWithLifecycle()
  val pocketMoneyAnalytics by viewModel.financePocketMoneyAnalytics.collectAsStateWithLifecycle()
  val commMastery by viewModel.communicationMasteryOverview.collectAsStateWithLifecycle()
  val compassOverview by viewModel.compassOverviewSummary.collectAsStateWithLifecycle()
  val compassNextAction by viewModel.compassSmartNextAction.collectAsStateWithLifecycle()
  val compassFocusSpaces by viewModel.compassFocusVisibleSpaces.collectAsStateWithLifecycle()
  val financeCurrencyCode = financeActiveProfile?.currencyCode?.ifBlank { "USD" } ?: "USD"

  androidx.compose.runtime.LaunchedEffect(
    familyMembers.size,
    recipes.size,
    plannedMeals.size,
    chores.size,
    relationshipPeople.size,
    calendarEvents.size,
    maintenanceTasks.size
  ) {
    viewModel.syncFamilyCompassRosterAndCloud()
    viewModel.refreshFamilyCompassTelemetry()
  }

  OverviewScreen(
    todayDate = todayDate,
    plannedMeals = plannedMeals,
    recipes = recipes,
    inventory = inventory,
    groceryItems = groceryItems,
    familyMembers = familyMembers,
    foodBudget = foodBudget,
    onNavigateToTab = { target ->
      if (target == 4) viewModel.enterSpace(SpaceWorkspace.CHORES, 0)
      else viewModel.enterSpace(SpaceWorkspace.KITCHEN, target)
    },
    onOpenSubScreen = { viewModel.openSubScreen(it) },
    onStartCooking = { rec, meal -> viewModel.startCooking(rec, meal) },
    onSelectRecipeDetail = { rec ->
      viewModel.selectRecipe(rec)
      viewModel.openSubScreen(SubScreen.RECIPE_DETAIL)
    },
    onUpdateMealStatus = { id, status -> viewModel.updateMealPrepStatus(id, status) },
    onSaveRecipe = { rec -> viewModel.saveRecipe(rec) },
    onScanQrPayload = { payload -> viewModel.handleScannedQrPayload(payload) },
    householdName = householdName,
    activePersonName = activePersonName,
    onOpenUnitConverter = onOpenUnitConverter,
    chores = chores,
    choreLogs = choreLogs,
    activePerson = activePerson,
    onCompleteChore = { chore -> viewModel.completeOrSubmitChore(chore) },
    onOpenChores = { viewModel.enterSpace(SpaceWorkspace.CHORES, 0) },
    actorGovernance = actorGovernance,
    maintenanceTasks = maintenanceTasks,
    householdNotes = householdNotes,
    calendarEvents = calendarEvents,
    recentActivities = recentActivities,
    onSaveHouseholdNote = { viewModel.saveHouseholdNote(it) },
    onToggleHouseholdNoteComplete = { viewModel.toggleHouseholdNoteComplete(it) },
    onDeleteHouseholdNote = { viewModel.deleteHouseholdNote(it) },
    onOpenWardrobe = onOpenWardrobe,
    onOpenInventory = onOpenInventory,
    onOpenShopping = onOpenShopping,
    isClearingActivityLog = isClearingActivityLog,
    onClearActivityLog = { viewModel.clearHouseholdActivityLog() },
    extractionState = extractionState,
    onExtractPdfUri = { pdfUri -> viewModel.extractRecipesFromPdfUri(pdfUri) },
    onImportSamsungFood = { rawInput -> viewModel.importFromSamsungFoodInput(rawInput) },
    onRetryExtraction = { viewModel.retryLastImportExtraction() },
    onClearExtractionState = { viewModel.clearImportExtractionState() },
    onSaveMultipleRecipes = { extractedList -> viewModel.saveAllExtractedRecipes(extractedList) },
    upcomingRelationshipDates = upcomingRelationshipDates,
    overdueRelationshipCheckIns = overdueRelationshipCheckIns,
    onQuickLogRelationshipCheckIn = { targetId, displayName, isExternal ->
      viewModel.quickLogRelationshipCheckIn(targetId, displayName, isExternal)
    },
    onOpenRelationshipCareComposer = onOpenRelationshipCareComposer,
    onOpenRelationshipGiftSheet = onOpenRelationshipGiftSheet,
    onOpenOverdueRelationshipCare = { alert ->
      val personObj = if (!alert.isExternalContact) relationshipPeople.firstOrNull { it.id == alert.targetId } else null
      val contactObj = if (alert.isExternalContact) externalContacts.firstOrNull { it.id == alert.targetId } else null
      onOpenRelationshipDialog(
        RelationshipDialogRequest.OpenCareComposer(
          targetId = alert.targetId,
          displayName = alert.displayName,
          isExternalContact = alert.isExternalContact,
          occasionTitle = "Check-In",
          initialChannel = personObj?.preferredCareChannel
            ?: contactObj?.preferredCareChannel
            ?: CareChannel.WHATSAPP,
          phone = personObj?.phone ?: contactObj?.phone ?: alert.phone,
          whatsappNumber = personObj?.whatsappNumber ?: contactObj?.whatsappNumber ?: "",
          email = personObj?.email ?: contactObj?.email ?: "",
          instagramHandle = personObj?.instagramHandle ?: contactObj?.instagramHandle ?: "",
          preferencesNotes = personObj?.preferencesNotes.orEmpty(),
          giftIdeas = personObj?.giftIdeas ?: contactObj?.giftIdeas ?: "",
          daysUntil = 0
        )
      )
    },
    libraryGrowthMetrics = libraryGrowthMetrics,
    onOpenLibraryGrowth = onOpenLibraryGrowth,
    permissionsPolicy = permissionsPolicy,
    syncDiagnostics = syncDiagnostics,
    pendingJoinRequestsCount = pendingJoinRequestsCount,
    wardrobeItemCount = wardrobeItemCount,
    wardrobeWashCount = wardrobeWashCount,
    bodyCareRoutineCount = bodyCareRoutineCount,
    bodyCareRefillCount = bodyCareRefillCount,
    openWishlistCount = openWishlistCount,
    onOpenBodyCare = onOpenBodyCare,
    onOpenWishlists = onOpenWishlists,
    onOpenHouseholdAdmin = onOpenHouseholdAdmin,
    onOpenSyncCenter = onOpenSyncCenter,
    financeSummary = financeSummary,
    financeCurrencyCode = financeCurrencyCode,
    financeAlerts = financeAlerts,
    pendingHomeBankTransfersCount = pendingHomeBankCount,
    homeBankTotalJarsCents = pocketMoneyAnalytics.totalJarsCents,
    onOpenFinanceTab = { tab -> viewModel.openFinanceHub(tab) },
    commMasteryPercent = commMastery.householdMasteryPercent,
    commMasteryTier = commMastery.tierLabel,
    commActiveStreakDays = commMastery.activeStreakDays,
    onOpenCommunicationMastery = {
      viewModel.openRelationshipsMastery(com.example.familyos.model.CommunicationWorkspaceSection.STUDIO)
    },
    compassOverview = compassOverview,
    compassSmartNextAction = compassNextAction,
    compassFocusVisibleSpaces = compassFocusSpaces,
    onDoCompassNextAction = { dest -> viewModel.navigateToGuideDestination(dest) },
    onOpenFamilyGuide = { viewModel.openFamilyGuideHub() }
  )
}

@Composable
internal fun rememberFinanceRecordsCount(viewModel: MainViewModel): Int {
  val locations by viewModel.financeMoneyLocations.collectAsStateWithLifecycle()
  val expenses by viewModel.financeRecurringExpenses.collectAsStateWithLifecycle()
  val cards by viewModel.financeCreditCards.collectAsStateWithLifecycle()
  val milestones by viewModel.financeMilestones.collectAsStateWithLifecycle()
  val jars by viewModel.homeBankAccounts.collectAsStateWithLifecycle()
  return locations.size + expenses.size + cards.size + milestones.size + jars.size
}

@Composable
internal fun FamilyOSReportsHost(
  viewModel: MainViewModel,
  plannedMeals: List<PlannedMeal>,
  recipes: List<Recipe>,
  movements: List<com.example.familyos.model.InventoryMovement>,
  wasteRecords: List<com.example.familyos.model.FoodWasteRecord>,
  inventory: List<InventoryItem>,
  onBack: () -> Unit
) {
  val financeSummary by viewModel.financeCashFlowSummary.collectAsStateWithLifecycle()
  val financeActiveProfile by viewModel.financeActiveProfile.collectAsStateWithLifecycle()
  val pocketMoneyAnalytics by viewModel.financePocketMoneyAnalytics.collectAsStateWithLifecycle()
  val financeCurrencyCode = financeActiveProfile?.currencyCode?.ifBlank { "USD" } ?: "USD"

  com.example.familyos.ui.screens.ReportsScreen(
    plannedMeals = plannedMeals,
    recipes = recipes,
    movements = movements,
    wasteRecords = wasteRecords,
    inventory = inventory,
    onBack = onBack,
    financeSummary = financeSummary,
    financeCurrencyCode = financeCurrencyCode,
    homeBankTotalJarsCents = pocketMoneyAnalytics.totalJarsCents,
    onOpenFinanceHub = {
      viewModel.openFinanceHub(com.example.familyos.ui.delegates.FinanceHubTab.OVERVIEW)
    },
    onPrintContinuityKit = { viewModel.openQuickPrintForFinance() }
  )
}

@Composable
internal fun FamilyOSAiAssistantHost(
  viewModel: MainViewModel,
  recipes: List<Recipe>,
  inventory: List<InventoryItem>,
  familyMembers: List<FamilyMember>,
  foodBudget: FoodBudget,
  actorGovernance: ActorGovernanceContext,
  onBack: () -> Unit
) {
  val financeAlerts by viewModel.financeHouseholdAlerts.collectAsStateWithLifecycle()
  com.example.familyos.ui.screens.AiAssistantScreen(
    recipes = recipes,
    inventory = inventory,
    familyMembers = familyMembers,
    foodBudget = foodBudget,
    onApproveRecommendation = { viewModel.approveAiMealRecommendation(it) },
    onBack = onBack,
    actorGovernance = actorGovernance,
    onOpenPdfImporter = { viewModel.openRecipeImporterOnTab(0) },
    onOpenSamsungFoodImporter = { viewModel.openRecipeImporterOnTab(1) },
    onOpenFinanceAiAdvisor = {
      viewModel.openFinanceHub(com.example.familyos.ui.delegates.FinanceHubTab.AI_GUARDRAILS)
    },
    financeAlertsCount = financeAlerts.size
  )
}

@Composable
internal fun FamilyOSFoodBudgetHost(
  viewModel: MainViewModel,
  budget: FoodBudget,
  groceryItems: List<GroceryItem>,
  plannedMeals: List<PlannedMeal>,
  recipes: List<Recipe>,
  wasteRecords: List<com.example.familyos.model.FoodWasteRecord>,
  inventory: List<InventoryItem>,
  todayDate: String,
  giftBudgetPlan: GiftBudgetPlan?,
  onOpenGiftPlanner: () -> Unit,
  onBack: () -> Unit
) {
  com.example.familyos.ui.screens.FoodBudgetScreen(
    budget = budget,
    groceryItems = groceryItems,
    plannedMeals = plannedMeals,
    recipes = recipes,
    wasteRecords = wasteRecords,
    inventory = inventory,
    todayDate = todayDate,
    onBack = onBack,
    giftBudgetPlan = giftBudgetPlan,
    onUpdateAnnualGiftBudget = { viewModel.updateAnnualGiftBudgetCents(it) },
    onAutoBalanceGiftPercentages = { viewModel.autoBalanceGiftPercentages() },
    onSplitGiftPercentagesEqually = { viewModel.splitGiftPercentagesEqually() },
    onOpenGiftPlanner = onOpenGiftPlanner,
    onQuickPrint = {
      viewModel.openQuickPrint(
        title = "Household & Gift Budget",
        sheets = listOf(
          com.example.familyos.model.PrintableSheetType.HOUSEHOLD_BUDGET_SUMMARY,
          com.example.familyos.model.PrintableSheetType.GIFT_BUDGET_ALLOCATION
        )
      )
    },
    onOpenFinanceHub = {
      viewModel.openFinanceHub(com.example.familyos.ui.delegates.FinanceHubTab.CASH_FLOW)
    },
    onOpenFinanceForecast = {
      viewModel.openFinanceHub(com.example.familyos.ui.delegates.FinanceHubTab.BUDGET_FORECAST)
    }
  )
}

@Composable
internal fun FamilyOSPeacefulCoverHost(
  viewModel: MainViewModel,
  householdName: String,
  activePersonName: String,
  todayMealCount: Int,
  recipeCount: Int,
  choresDueCount: Int,
  wardrobeItemCount: Int,
  wardrobeWashCount: Int,
  bodyCareRoutineCount: Int,
  bodyCareRefillCount: Int,
  relationshipCount: Int,
  upcomingRelationshipDates: List<UpcomingRelationshipDate>,
  overdueCheckInsCount: Int,
  libraryBooksCount: Int,
  growthGoalsCount: Int,
  activeChecklistsCount: Int,
  openChecklistItemsCount: Int,
  openRoutinesCount: Int,
  totalRoutinesCount: Int,
  currencySymbol: String,
  isDeviceOnline: Boolean,
  appBranding: com.example.familyos.model.AppBrandingConfig,
  onOpenSystemCategories: () -> Unit = {},
  onEnterSpace: (SpaceWorkspace) -> Unit,
  onEnterRelationships: () -> Unit,
  onEnterChecklists: () -> Unit,
  onEnterGoals: () -> Unit,
  onEnterRoutines: () -> Unit,
  onEnterFinance: () -> Unit,
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(),
  permissionsPolicy: HouseholdPermissionsPolicy = HouseholdPermissionsPolicy()
) {
  val financeSummary by viewModel.financeCashFlowSummary.collectAsStateWithLifecycle()
  val financeActiveProfile by viewModel.financeActiveProfile.collectAsStateWithLifecycle()
  val financeAlerts by viewModel.financeHouseholdAlerts.collectAsStateWithLifecycle()
  val pendingHomeBankCount by viewModel.pendingHomeBankTransfersCount.collectAsStateWithLifecycle()
  val financeCurrencyCode = financeActiveProfile?.currencyCode?.ifBlank { "USD" } ?: "USD"

  com.example.familyos.ui.screens.PeacefulCoverScreen(
    householdName = householdName,
    activePersonName = activePersonName,
    todayMealCount = todayMealCount,
    recipeCount = recipeCount,
    choresDueCount = choresDueCount,
    wardrobeItemCount = wardrobeItemCount,
    wardrobeWashCount = wardrobeWashCount,
    bodyCareRoutineCount = bodyCareRoutineCount,
    bodyCareRefillCount = bodyCareRefillCount,
    relationshipCount = relationshipCount,
    upcomingRelationshipDates = upcomingRelationshipDates,
    overdueCheckInsCount = overdueCheckInsCount,
    libraryBooksCount = libraryBooksCount,
    growthGoalsCount = growthGoalsCount,
    activeChecklistsCount = activeChecklistsCount,
    openChecklistItemsCount = openChecklistItemsCount,
    openRoutinesCount = openRoutinesCount,
    totalRoutinesCount = totalRoutinesCount,
    currencySymbol = currencySymbol,
    isDeviceOnline = isDeviceOnline,
    appBranding = appBranding,
    onOpenSystemCategories = onOpenSystemCategories,
    onEnterSpace = onEnterSpace,
    onEnterRelationships = onEnterRelationships,
    onEnterChecklists = onEnterChecklists,
    onEnterGoals = onEnterGoals,
    onEnterRoutines = onEnterRoutines,
    financeLiquidCashLabel = com.example.familyos.domain.FinanceCalculationEngine.formatCurrencyCents(
      financeSummary.totalLiquidCashCents,
      financeCurrencyCode
    ),
    financeHealthScore = financeSummary.healthScore,
    financeAlertsCount = financeAlerts.size,
    pendingHomeBankTransfersCount = pendingHomeBankCount,
    onEnterFinance = onEnterFinance,
    actorGovernance = actorGovernance,
    permissionsPolicy = permissionsPolicy
  )
}

@Composable
internal fun FamilyOSSystemCategoryHubHost(
  viewModel: MainViewModel,
  householdName: String,
  activePersonName: String,
  appBranding: com.example.familyos.model.AppBrandingConfig,
  appSettings: com.example.familyos.model.AppSettings,
  todayMealCount: Int,
  recipeCount: Int,
  choresDueCount: Int,
  wardrobeItemCount: Int,
  wardrobeWashCount: Int,
  bodyCareRoutineCount: Int,
  bodyCareRefillCount: Int,
  relationshipCount: Int,
  upcomingRelationshipDates: List<UpcomingRelationshipDate>,
  overdueCheckInsCount: Int,
  libraryBooksCount: Int,
  growthGoalsCount: Int,
  activeChecklistsCount: Int,
  openChecklistItemsCount: Int,
  openRoutinesCount: Int,
  totalRoutinesCount: Int,
  dueMaintenanceCount: Int,
  unreadNotificationCount: Int,
  currencySymbol: String,
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(),
  permissionsPolicy: HouseholdPermissionsPolicy = HouseholdPermissionsPolicy(),
  onBackToCover: () -> Unit,
  onEnterWithCurrentSidebarSelection: () -> Unit,
  onEnterDashboard: () -> Unit,
  onEnterSpace: (SpaceWorkspace) -> Unit,
  onEnterFinance: () -> Unit,
  onEnterCalendar: () -> Unit,
  onEnterChecklists: () -> Unit,
  onEnterRoutines: () -> Unit,
  onEnterGoals: () -> Unit,
  onEnterRelationships: () -> Unit,
  onEnterMaintenance: () -> Unit,
  onEnterAiAndTools: () -> Unit
) {
  val financeSummary by viewModel.financeCashFlowSummary.collectAsStateWithLifecycle()
  val financeActiveProfile by viewModel.financeActiveProfile.collectAsStateWithLifecycle()
  val financeAlerts by viewModel.financeHouseholdAlerts.collectAsStateWithLifecycle()
  val pendingHomeBankCount by viewModel.pendingHomeBankTransfersCount.collectAsStateWithLifecycle()
  val financeCurrencyCode = financeActiveProfile?.currencyCode?.ifBlank { "USD" } ?: "USD"

  com.example.familyos.ui.screens.SystemCategoryHubScreen(
    householdName = householdName,
    activePersonName = activePersonName,
    appBranding = appBranding,
    appSettings = appSettings,
    todayMealCount = todayMealCount,
    recipeCount = recipeCount,
    choresDueCount = choresDueCount,
    wardrobeItemCount = wardrobeItemCount,
    wardrobeWashCount = wardrobeWashCount,
    bodyCareRoutineCount = bodyCareRoutineCount,
    bodyCareRefillCount = bodyCareRefillCount,
    libraryBooksCount = libraryBooksCount,
    growthGoalsCount = growthGoalsCount,
    activeChecklistsCount = activeChecklistsCount,
    openChecklistItemsCount = openChecklistItemsCount,
    openRoutinesCount = openRoutinesCount,
    totalRoutinesCount = totalRoutinesCount,
    dueMaintenanceCount = dueMaintenanceCount,
    unreadNotificationCount = unreadNotificationCount,
    relationshipCount = relationshipCount,
    upcomingRelationshipDates = upcomingRelationshipDates,
    overdueCheckInsCount = overdueCheckInsCount,
    financeLiquidCashLabel = com.example.familyos.domain.FinanceCalculationEngine.formatCurrencyCents(
      financeSummary.totalLiquidCashCents,
      financeCurrencyCode
    ),
    financeHealthScore = financeSummary.healthScore,
    financeAlertsCount = financeAlerts.size,
    pendingHomeBankTransfersCount = pendingHomeBankCount,
    currencySymbol = currencySymbol,
    actorGovernance = actorGovernance,
    permissionsPolicy = permissionsPolicy,
    onBackToCover = onBackToCover,
    onFocusCategoryAndNavigate = { categoryId, navAction ->
      viewModel.focusSingleSystemCategory(categoryId)
      navAction()
    },
    onToggleCategoryInSidebar = { categoryId ->
      viewModel.toggleSelectedSystemCategory(categoryId)
    },
    onApplyPresetCategories = { categories ->
      viewModel.setSelectedSystemCategories(categories)
    },
    onEnterWithCurrentSidebarSelection = onEnterWithCurrentSidebarSelection,
    onEnterDashboard = onEnterDashboard,
    onEnterSpace = onEnterSpace,
    onEnterFinance = onEnterFinance,
    onEnterCalendar = onEnterCalendar,
    onEnterChecklists = onEnterChecklists,
    onEnterRoutines = onEnterRoutines,
    onEnterGoals = onEnterGoals,
    onEnterRelationships = onEnterRelationships,
    onEnterMaintenance = onEnterMaintenance,
    onEnterAiAndTools = onEnterAiAndTools
  )
}


