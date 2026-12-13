package com.example

import com.example.familyos.ui.*
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent as AndroidKeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import android.view.Menu
import androidx.core.content.IntentCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LaptopWindows
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.graphics.toArgb
import com.example.familyos.domain.AppBrandingController
import com.example.familyos.domain.ChoreEngine
import com.example.familyos.domain.FamilyDocumentPrinter
import com.example.familyos.domain.WardrobeBodyCareEngine
import com.example.familyos.domain.configureAppCheck
import com.example.familyos.model.AuthSessionState
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.GroceryRestockReason
import com.example.familyos.model.RecipeImportSource
import com.example.familyos.model.SpaceWorkspace
import com.example.familyos.model.StockLevel
import com.example.familyos.model.ThemeModePreference
import com.example.familyos.ui.FamilyOSAdminHouseholdHost
import com.example.familyos.ui.FamilyOSDashboardHost
import com.example.familyos.ui.FamilyOSLibraryGrowthWorkspaceHost
import com.example.familyos.ui.HouseholdAccessState
import com.example.familyos.ui.MainViewModel
import com.example.familyos.ui.SubScreen
import com.example.familyos.ui.compassFocusVisibleSpaces
import com.example.familyos.ui.hasParentingRoleTitleForMember
import com.example.familyos.ui.openFamilyGuideHub
import com.example.familyos.ui.rolesAndParentingSnapshot
import com.example.familyos.ui.components.AccountSessionDialog
import com.example.familyos.ui.components.AdminBrandingStudioDialog
import com.example.familyos.ui.components.AdminPermissionsStudioDialog
import com.example.familyos.ui.components.AdminResetDataDialog
import com.example.familyos.ui.components.DesktopCommandItem
import com.example.familyos.ui.components.DesktopCommandPaletteDialog
import com.example.familyos.ui.components.EditHouseholdNameDialog
import com.example.familyos.ui.components.FamilyOSBottomNav
import com.example.familyos.ui.components.FamilyOSNavigationRail
import com.example.familyos.ui.components.FamilyOSRoyalIndigoSidebar
import com.example.familyos.ui.components.FamilyOSTopBar
import com.example.familyos.ui.components.GoogleAuthGateScreen
import com.example.familyos.ui.components.GoogleHouseholdAuthManager
import com.example.familyos.ui.components.HouseholdCollaborationDialog
import com.example.familyos.ui.components.HouseholdMembershipCheckingScreen
import com.example.familyos.ui.components.HouseholdOnboardingGatewayScreen
import com.example.familyos.ui.components.KeyboardShortcutsCheatSheetDialog
import com.example.familyos.ui.components.LocalResponsiveMetrics
import com.example.familyos.ui.components.MessageBannerToast
import com.example.familyos.ui.components.PendingJoinRequestsAlertBanner
import com.example.familyos.ui.components.PrintableRecipeCardDialog
import com.example.familyos.ui.components.QuickMeasurementConverterDialog
import com.example.familyos.ui.components.SignOutConfirmationDialog
import com.example.familyos.ui.components.SpaceAccessRestrictedNotice
import com.example.familyos.ui.components.SyncedHomeIconPinBanner
import com.example.familyos.ui.components.UniversalRecipeImporterDialog
import com.example.familyos.ui.components.WaitingForApprovalScreen
import com.example.familyos.ui.components.computeResponsiveMetrics
import com.example.familyos.ui.components.responsiveScreenContainer
import com.example.familyos.ui.screens.AddRecipeDialog
import com.example.familyos.ui.screens.AiAssistantScreen
import com.example.familyos.ui.screens.BodyCareScreen
import com.example.familyos.ui.screens.ChoresScreen
import com.example.familyos.ui.screens.CookingModeScreen
import com.example.familyos.ui.screens.FoodBudgetScreen
import com.example.familyos.ui.screens.FoodWasteScreen
import com.example.familyos.ui.screens.GroceryListScreen
import com.example.familyos.ui.screens.KitchenInventoryScreen
import com.example.familyos.ui.screens.MealCalendarScreen
import com.example.familyos.ui.screens.NutritionScreen
import com.example.familyos.ui.screens.PeacefulCoverScreen
import com.example.familyos.ui.screens.RecipeDetailScreen
import com.example.familyos.ui.screens.RecipeLibraryScreen
import com.example.familyos.ui.screens.RemindersCalendarScreen
import com.example.familyos.ui.screens.ReportsScreen
import com.example.familyos.ui.screens.SettingsScreen
import com.example.familyos.ui.screens.SyncCenterScreen
import com.example.familyos.ui.screens.WardrobeScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  private var pendingDeepLinkUri by mutableStateOf<String?>(null)
  private var pendingSharedText by mutableStateOf<String?>(null)
  private var pendingSharedPdfUri by mutableStateOf<Uri?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    captureIncomingIntent(intent)
    enableEdgeToEdge()
    setContent {
      FamilyOSApp(
        incomingDeepLinkUri = pendingDeepLinkUri,
        onConsumeDeepLink = { pendingDeepLinkUri = null },
        incomingSharedText = pendingSharedText,
        onConsumeSharedText = { pendingSharedText = null },
        incomingSharedPdfUri = pendingSharedPdfUri,
        onConsumeSharedPdfUri = { pendingSharedPdfUri = null }
      )
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    configureAppCheck(this, intent)
    captureIncomingIntent(intent)
  }

  private fun captureIncomingIntent(incomingIntent: Intent?) {
    if (incomingIntent == null) return
    incomingIntent.dataString?.let { uriStr ->
      pendingDeepLinkUri = uriStr
    }
    if (incomingIntent.action == Intent.ACTION_SEND) {
      val mimeType = incomingIntent.type.orEmpty().lowercase()
      when {
        mimeType == "application/pdf" || mimeType.endsWith("/pdf") -> {
          val pdfUri = IntentCompat.getParcelableExtra(incomingIntent, Intent.EXTRA_STREAM, Uri::class.java)
            ?: incomingIntent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
          if (pdfUri != null) {
            pendingSharedPdfUri = pdfUri
          }
        }
        mimeType.startsWith("text/") -> {
          val sharedBody = incomingIntent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
          val sharedSubject = incomingIntent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty()
          val combined = when {
            sharedBody.isBlank() -> sharedSubject
            sharedSubject.isBlank() || sharedBody.contains(sharedSubject, ignoreCase = true) -> sharedBody
            else -> "$sharedSubject\n$sharedBody"
          }
          if (combined.isNotBlank()) {
            pendingSharedText = combined
          }
        }
      }
    }
  }

  override fun onProvideKeyboardShortcuts(
    data: MutableList<KeyboardShortcutGroup>?,
    menu: Menu?,
    deviceId: Int
  ) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && data != null) {
      val general = KeyboardShortcutGroup(
        "General",
        listOf(
          KeyboardShortcutInfo("Quick Search & Command Palette", AndroidKeyEvent.KEYCODE_K, AndroidKeyEvent.META_CTRL_ON),
          KeyboardShortcutInfo("Search Household", AndroidKeyEvent.KEYCODE_F, AndroidKeyEvent.META_CTRL_ON),
          KeyboardShortcutInfo("Print & CSV/PDF Export Center", AndroidKeyEvent.KEYCODE_P, AndroidKeyEvent.META_CTRL_ON),
          KeyboardShortcutInfo("Refresh Cloud Sync", AndroidKeyEvent.KEYCODE_R, AndroidKeyEvent.META_CTRL_ON),
          KeyboardShortcutInfo(
            "Laptop & Web Companion Hub",
            AndroidKeyEvent.KEYCODE_L,
            AndroidKeyEvent.META_CTRL_ON or AndroidKeyEvent.META_SHIFT_ON
          ),
          KeyboardShortcutInfo(
            "Keyboard Shortcuts Cheat Sheet",
            AndroidKeyEvent.KEYCODE_SLASH,
            AndroidKeyEvent.META_CTRL_ON or AndroidKeyEvent.META_SHIFT_ON
          )
        )
      )
      val navigation = KeyboardShortcutGroup(
        "Navigation",
        listOf(
          KeyboardShortcutInfo("Household Dashboard", AndroidKeyEvent.KEYCODE_1, AndroidKeyEvent.META_CTRL_ON),
          KeyboardShortcutInfo("Kitchen & Meal Planning", AndroidKeyEvent.KEYCODE_2, AndroidKeyEvent.META_CTRL_ON),
          KeyboardShortcutInfo("Tasks & Chores", AndroidKeyEvent.KEYCODE_3, AndroidKeyEvent.META_CTRL_ON),
          KeyboardShortcutInfo("Finance & Home Bank", AndroidKeyEvent.KEYCODE_4, AndroidKeyEvent.META_CTRL_ON),
          KeyboardShortcutInfo("Family Calendar", AndroidKeyEvent.KEYCODE_5, AndroidKeyEvent.META_CTRL_ON),
          KeyboardShortcutInfo("Routines Hub", AndroidKeyEvent.KEYCODE_6, AndroidKeyEvent.META_CTRL_ON),
          KeyboardShortcutInfo("Health & Medicine Hub", AndroidKeyEvent.KEYCODE_7, AndroidKeyEvent.META_CTRL_ON),
          KeyboardShortcutInfo("Roles & Parenting Hub", AndroidKeyEvent.KEYCODE_8, AndroidKeyEvent.META_CTRL_ON),
          KeyboardShortcutInfo("Safety & Readiness Hub", AndroidKeyEvent.KEYCODE_9, AndroidKeyEvent.META_CTRL_ON)
        )
      )
      data.add(general)
      data.add(navigation)
    } else {
      super.onProvideKeyboardShortcuts(data, menu, deviceId)
    }
  }
}

@Composable
fun FamilyOSApp(
  viewModel: MainViewModel = viewModel(),
  incomingDeepLinkUri: String? = null,
  onConsumeDeepLink: () -> Unit = {},
  incomingSharedText: String? = null,
  onConsumeSharedText: () -> Unit = {},
  incomingSharedPdfUri: Uri? = null,
  onConsumeSharedPdfUri: () -> Unit = {}
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

  LaunchedEffect(Unit) {
    GoogleHouseholdAuthManager.trySilentAutoSignIn(context) { user ->
      viewModel.onGoogleUserSignedIn(user)
    }
  }

  LaunchedEffect(incomingDeepLinkUri) {
    if (!incomingDeepLinkUri.isNullOrBlank()) {
      viewModel.handleScannedQrPayload(incomingDeepLinkUri)
      onConsumeDeepLink()
    }
  }

  LaunchedEffect(incomingSharedText) {
    if (!incomingSharedText.isNullOrBlank()) {
      viewModel.handleIncomingSharedText(incomingSharedText)
      onConsumeSharedText()
    }
  }

  LaunchedEffect(incomingSharedPdfUri) {
    if (incomingSharedPdfUri != null) {
      viewModel.handleIncomingSharedPdf(incomingSharedPdfUri)
      onConsumeSharedPdfUri()
    }
  }

  val activeSpace by viewModel.activeSpace.collectAsStateWithLifecycle()
  val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
  val activeSubScreen by viewModel.activeSubScreen.collectAsStateWithLifecycle()
  val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
  val selectedRecipe by viewModel.selectedRecipe.collectAsStateWithLifecycle()
  val activeCookingMeal by viewModel.activeCookingMeal.collectAsStateWithLifecycle()
  val cookingTimers by viewModel.cookingTimers.collectAsStateWithLifecycle()
  val recipeSearchQuery by viewModel.recipeSearchQuery.collectAsStateWithLifecycle()
  val selectedRecipeCategory by viewModel.selectedRecipeCategory.collectAsStateWithLifecycle()
  val selectedLocation by viewModel.selectedLocation.collectAsStateWithLifecycle()
  val activeMemberFilterId by viewModel.activeMemberFilterId.collectAsStateWithLifecycle()
  val activePersonId by viewModel.activePersonId.collectAsStateWithLifecycle()
  val currentUserEmail by viewModel.currentUserEmail.collectAsStateWithLifecycle()
  val currentUserName by viewModel.currentUserName.collectAsStateWithLifecycle()
  val authSessionState by viewModel.authSessionState.collectAsStateWithLifecycle()
  val showSignInGate by viewModel.showSignInGate.collectAsStateWithLifecycle()
  val rememberGuestOnLaunch by viewModel.rememberGuestOnLaunch.collectAsStateWithLifecycle()
  val householdInviteCode by viewModel.householdInviteCode.collectAsStateWithLifecycle()
  val householdName by viewModel.householdName.collectAsStateWithLifecycle()
  val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
  val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
  val foodBudget by viewModel.foodBudget.collectAsStateWithLifecycle()
  val reminderSettings by viewModel.reminderSettings.collectAsStateWithLifecycle()
  val deviceNotificationPrefs by viewModel.deviceNotificationPrefs.collectAsStateWithLifecycle()
  val notificationRecords by viewModel.notificationRecords.collectAsStateWithLifecycle()
  val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
  val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
  val activeSettingsTab by viewModel.activeSettingsTab.collectAsStateWithLifecycle()
  val creatorAuthority by viewModel.creatorAuthority.collectAsStateWithLifecycle()
  val actorGovernance by viewModel.actorGovernance.collectAsStateWithLifecycle()
  val permissionsPolicy by viewModel.permissionsPolicy.collectAsStateWithLifecycle()
  val appBranding by viewModel.appBranding.collectAsStateWithLifecycle()
  val pendingHomeIconPinPrompt by viewModel.pendingHomeIconPinPrompt.collectAsStateWithLifecycle()

  val recipes by viewModel.recipes.collectAsStateWithLifecycle()
  val plannedMeals by viewModel.plannedMeals.collectAsStateWithLifecycle()
  val inventory by viewModel.inventory.collectAsStateWithLifecycle()
  val groceryItems by viewModel.groceryItems.collectAsStateWithLifecycle()
  val familyMembers by viewModel.familyMembers.collectAsStateWithLifecycle()
  val wasteRecords by viewModel.wasteRecords.collectAsStateWithLifecycle()
  val movements by viewModel.movements.collectAsStateWithLifecycle()
  val chores by viewModel.chores.collectAsStateWithLifecycle()
  val choreUndoToast by viewModel.choreUndoToast.collectAsStateWithLifecycle()
  val choreRewards by viewModel.choreRewards.collectAsStateWithLifecycle()
  val choreLogs by viewModel.choreLogs.collectAsStateWithLifecycle()
  val choreSupplies by viewModel.choreSupplies.collectAsStateWithLifecycle()
  val wardrobeItems by viewModel.wardrobeItems.collectAsStateWithLifecycle()
  val outfitPlans by viewModel.outfitPlans.collectAsStateWithLifecycle()
  val wardrobeCapsules by viewModel.wardrobeCapsules.collectAsStateWithLifecycle()
  val bodyCareRoutines by viewModel.bodyCareRoutines.collectAsStateWithLifecycle()
  val bodyCareProducts by viewModel.bodyCareProducts.collectAsStateWithLifecycle()
  val bodyCareLogs by viewModel.bodyCareLogs.collectAsStateWithLifecycle()
  val wishlistItems by viewModel.wishlistItems.collectAsStateWithLifecycle()
  val spaceWishlistAiStates by viewModel.spaceWishlistAiStates.collectAsStateWithLifecycle()
  val autoGenerateMealChoresEnabled by viewModel.autoGenerateMealChoresEnabled.collectAsStateWithLifecycle()
  val isDeviceOnline by viewModel.isDeviceOnline.collectAsStateWithLifecycle()
  val householdAccessState by viewModel.householdAccessState.collectAsStateWithLifecycle()
  val pendingJoinRequests by viewModel.pendingJoinRequests.collectAsStateWithLifecycle()
  val deviceStorageSummary by viewModel.deviceStorageSummary.collectAsStateWithLifecycle()
  val syncDiagnostics by viewModel.syncDiagnostics.collectAsStateWithLifecycle()
  val databaseHealthReport by viewModel.databaseHealthReport.collectAsStateWithLifecycle()
  val isRepairingDatabase by viewModel.isRepairingDatabase.collectAsStateWithLifecycle()
  val lastDatabaseRepairSummary by viewModel.lastDatabaseRepairSummary.collectAsStateWithLifecycle()
  val syncQueueItems by viewModel.syncQueueItems.collectAsStateWithLifecycle()
  val householdActivityFeed by viewModel.householdActivityFeed.collectAsStateWithLifecycle()
  val activeLocalAccount by viewModel.activeLocalAccount.collectAsStateWithLifecycle()
  val localAccounts by viewModel.localAccounts.collectAsStateWithLifecycle()
  val isClearingActivityLog by viewModel.isClearingActivityLog.collectAsStateWithLifecycle()
  val maintenanceTasks by viewModel.maintenanceTasks.collectAsStateWithLifecycle()
  val maintenanceServiceLogs by viewModel.maintenanceServiceLogs.collectAsStateWithLifecycle()
  val householdNotes by viewModel.householdNotes.collectAsStateWithLifecycle()
  val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
  val requestedKitchenSubTab by viewModel.requestedKitchenSubTab.collectAsStateWithLifecycle()
  val requestedImporterFromDeepLink by viewModel.requestedImporterFromDeepLink.collectAsStateWithLifecycle()
  val requestedImporterTab by viewModel.requestedImporterTab.collectAsStateWithLifecycle()
  val importExtractionState by viewModel.importExtractionState.collectAsStateWithLifecycle()
  val relationshipPeople by viewModel.relationshipPeople.collectAsStateWithLifecycle()
  val relationshipMilestones by viewModel.relationshipMilestones.collectAsStateWithLifecycle()
  val externalContacts by viewModel.externalContacts.collectAsStateWithLifecycle()
  val upcomingRelationshipDates by viewModel.upcomingRelationshipDates.collectAsStateWithLifecycle()
  val overdueRelationshipCheckIns by viewModel.overdueRelationshipCheckIns.collectAsStateWithLifecycle()
  val giftBudgetPlan by viewModel.giftBudgetPlan.collectAsStateWithLifecycle()
  val libraryGrowthMetrics by viewModel.libraryGrowthMetrics.collectAsStateWithLifecycle()
  val checklists by viewModel.checklists.collectAsStateWithLifecycle()
  val routines by viewModel.routines.collectAsStateWithLifecycle()
  val pendingHomeBankTransfersCount by viewModel.pendingHomeBankTransfersCount.collectAsStateWithLifecycle()
  val financeHouseholdAlerts by viewModel.financeHouseholdAlerts.collectAsStateWithLifecycle()
  val financeSelectedTab by viewModel.financeSelectedTab.collectAsStateWithLifecycle()
  val financeActiveScope by viewModel.financeActiveScope.collectAsStateWithLifecycle()
  val financeForesightReport by viewModel.financeForesightReport.collectAsStateWithLifecycle()
  val financeBillsBadgeCount = remember(financeHouseholdAlerts) {
    financeHouseholdAlerts.count { it.actionTabKey == "BILLS_CARDS" || it.actionTabKey == "CASH_FLOW" }
  }
  val financeForesightBadgeCount = financeForesightReport.warnings.size
  val financeIsPrivateScope = financeActiveScope == com.example.familyos.model.FinanceScope.PERSONAL_PRIVATE

  var showPeacefulCover by rememberSaveable {
    mutableStateOf(
      incomingDeepLinkUri.isNullOrBlank() &&
        incomingSharedText.isNullOrBlank() &&
        incomingSharedPdfUri == null
    )
  }
  var showSystemCategoryPage by rememberSaveable { mutableStateOf(false) }
  var showUniversalSearchDialog by remember { mutableStateOf(false) }
  var showCommandPalette by remember { mutableStateOf(false) }
  var showKeyboardShortcutsDialog by remember { mutableStateOf(false) }
  val healthMedicineSnapshot by viewModel.healthMedicineSnapshot.collectAsStateWithLifecycle()
  var showEditHouseholdNameDialog by remember { mutableStateOf(false) }
  var showGlobalUnitConverterDialog by remember { mutableStateOf(false) }
  var showAddRecipeDialog by remember { mutableStateOf(false) }
  var showCollaborationHubDialog by remember { mutableStateOf(false) }
  var showAccountSessionDialog by remember { mutableStateOf(false) }
  var showSignOutConfirmDialog by remember { mutableStateOf(false) }
  var isSigningOut by remember { mutableStateOf(false) }
  var showUniversalImporterFromDrawer by remember { mutableStateOf(false) }
  var importerTabFromDrawer by remember { mutableIntStateOf(0) }
  var printQrRecipeFromImporter by remember { mutableStateOf<com.example.familyos.model.Recipe?>(null) }
  var kitchenSubTab by remember { mutableIntStateOf(0) } // 0: Inventory, 1: Grocery
  var inventoryLowStockFilterFromDrawer by remember { mutableStateOf(false) }
  var shoppingFilterFromDrawer by remember { mutableIntStateOf(0) }
  var openShoppingPrintStudioFromDrawer by remember { mutableStateOf(false) }
  var openAddChoreFromDrawer by remember { mutableStateOf(false) }
  var openAddGarmentFromDrawer by remember { mutableStateOf(false) }
  var showAdminPermissionsDialog by remember { mutableStateOf(false) }
  var permissionsDialogPreselectedMemberId by remember { mutableStateOf<String?>(null) }
  var showAdminResetDataDialog by remember { mutableStateOf(false) }
  var showAdminBrandingDialog by remember { mutableStateOf(false) }
  var relationshipDialogRequest by remember {
    mutableStateOf<com.example.familyos.ui.screens.RelationshipDialogRequest?>(null)
  }

  val openCareComposerForDate: (
    com.example.familyos.domain.UpcomingRelationshipDate,
    com.example.familyos.model.CareChannel
  ) -> Unit = { date, channel ->
    val personObj = if (!date.isExternalContact) relationshipPeople.firstOrNull { it.id == date.personId } else null
    relationshipDialogRequest = com.example.familyos.ui.screens.RelationshipDialogRequest.OpenCareComposer(
      targetId = date.personId,
      displayName = date.personName,
      isExternalContact = date.isExternalContact,
      occasionTitle = date.title,
      milestoneType = date.milestoneType,
      yearsCount = date.yearsCount,
      initialChannel = channel,
      phone = date.phone,
      whatsappNumber = date.whatsappNumber,
      email = date.email,
      instagramHandle = date.instagramHandle,
      preferencesNotes = personObj?.preferencesNotes.orEmpty(),
      giftIdeas = date.giftIdeas,
      daysUntil = date.daysUntil
    )
  }
  val openGiftSheetForDate: (com.example.familyos.domain.UpcomingRelationshipDate) -> Unit = { date ->
    relationshipDialogRequest = com.example.familyos.ui.screens.RelationshipDialogRequest.OpenGiftSheet(
      targetId = date.personId,
      displayName = date.personName,
      isExternalContact = date.isExternalContact,
      milestoneId = date.milestoneId,
      occasionTitle = date.title
    )
  }

  LaunchedEffect(incomingDeepLinkUri, incomingSharedText, incomingSharedPdfUri) {
    if (!incomingDeepLinkUri.isNullOrBlank() || !incomingSharedText.isNullOrBlank() || incomingSharedPdfUri != null) {
      showPeacefulCover = false
    }
  }

  LaunchedEffect(requestedKitchenSubTab) {
    val target = requestedKitchenSubTab
    if (target != null) {
      kitchenSubTab = target
      viewModel.consumeRequestedKitchenSubTab()
    }
  }

  LaunchedEffect(requestedImporterFromDeepLink) {
    if (requestedImporterFromDeepLink) {
      importerTabFromDrawer = requestedImporterTab ?: 0
      showUniversalImporterFromDrawer = true
      viewModel.consumeRequestedImporterFromDeepLink()
    }
  }

  val signedInSession = authSessionState as? AuthSessionState.SignedIn
  val localSignedInSession = authSessionState as? AuthSessionState.LocalAccountSignedIn
  val signedInUid = signedInSession?.uid

  // Dismiss transient dialogs, sheets, and drawer overlays when switching account or household
  LaunchedEffect(signedInUid, activeLocalAccount?.id, householdInviteCode) {
    showUniversalSearchDialog = false
    showEditHouseholdNameDialog = false
    showGlobalUnitConverterDialog = false
    showAddRecipeDialog = false
    showCollaborationHubDialog = false
    showAccountSessionDialog = false
    showSignOutConfirmDialog = false
    showUniversalImporterFromDrawer = false
    printQrRecipeFromImporter = null
    openShoppingPrintStudioFromDrawer = false
    openAddChoreFromDrawer = false
    openAddGarmentFromDrawer = false
    showAdminPermissionsDialog = false
    permissionsDialogPreselectedMemberId = null
    showAdminResetDataDialog = false
    showAdminBrandingDialog = false
    relationshipDialogRequest = null
    if (drawerState.isOpen) {
      drawerState.close()
    }
  }
  val isSignedIn = authSessionState is AuthSessionState.SignedIn
  val isSignedInAnyAccount = isSignedIn ||
    activeLocalAccount != null ||
    authSessionState is AuthSessionState.LocalAccountSignedIn
  val resolvedAccountDisplayName = currentUserName ?: activeLocalAccount?.displayName
  val resolvedAccountEmail = currentUserEmail ?: activeLocalAccount?.let { "@${it.username}" }
  val resolvedAccountPhotoUri = when {
    isSignedIn -> appSettings.customAccountAvatarUri.ifBlank { signedInSession?.photoUrl.orEmpty() }
    activeLocalAccount != null -> activeLocalAccount?.avatarPhotoUri.orEmpty().ifBlank { appSettings.customAccountAvatarUri }
    localSignedInSession != null -> localSignedInSession.avatarPhotoUri.ifBlank { appSettings.customAccountAvatarUri }
    else -> appSettings.customAccountAvatarUri
  }.takeIf { it.isNotBlank() }
  val canCreateAdminLocalAccount = actorGovernance.isAdmin || (!isSignedIn && localAccounts.isEmpty())
  val sampleIds = remember { setOf("mem_1", "mem_2", "mem_3", "mem_4") }
  val sampleNames = remember { setOf("Sarah", "Mark", "Chloe", "Leo") }
  val realFamilyMembers = remember(familyMembers, isSignedIn) {
    if (isSignedIn && familyMembers.all { it.id in sampleIds && it.name in sampleNames }) {
      emptyList()
    } else {
      familyMembers
    }
  }
  val activePerson = realFamilyMembers.find { it.id == activePersonId }
    ?: realFamilyMembers.firstOrNull()
  val localAccountDisplayName = activeLocalAccount?.displayName?.takeIf { it.isNotBlank() }
  val signedInUserName = currentUserName?.takeIf { it.isNotBlank() }
  val activePersonName = when {
    !isSignedIn && localAccountDisplayName != null -> localAccountDisplayName
    activePerson != null -> activePerson.name
    signedInUserName != null -> signedInUserName
    else -> "Household Member"
  }
  val resolvedActivePersonPhotoUri = resolvedAccountPhotoUri
    ?: activePerson?.avatarPhotoUri?.takeIf { it.isNotBlank() }
  val resolvedActivePersonId = activePerson?.id ?: activePersonId
  val isHouseholdCreator = when (val access = householdAccessState) {
    is HouseholdAccessState.ApprovedMember -> access.isCreator
    else -> creatorAuthority.isCurrentUserCreator(
      activePersonId = resolvedActivePersonId,
      activePersonName = activePersonName,
      signedInUid = signedInUid
    )
  }
  val creatorRestrictionReason = creatorAuthority.buildRestrictionReason(
    activePersonId = resolvedActivePersonId,
    activePersonName = activePersonName,
    signedInUid = signedInUid
  )

  val systemDark = isSystemInDarkTheme()
  val resolvedDarkTheme = when (appSettings.themeMode) {
    ThemeModePreference.SYSTEM -> systemDark
    ThemeModePreference.LIGHT -> false
    ThemeModePreference.DARK -> true
  }
  val baseDensity = LocalDensity.current
  val scaledDensity = remember(baseDensity, appSettings.fontScaleMultiplier) {
    Density(
      density = baseDensity.density,
      fontScale = (baseDensity.fontScale * appSettings.fontScaleMultiplier).coerceIn(0.85f, 1.35f)
    )
  }

  val launchStage = when {
    showPeacefulCover -> 0
    showSystemCategoryPage -> 6
    showSignInGate -> 1
    householdAccessState is HouseholdAccessState.CheckingMembership -> 2
    householdAccessState is HouseholdAccessState.NeedsHouseholdChoice -> 3
    householdAccessState is HouseholdAccessState.PendingApproval -> 4
    else -> 5
  }

  // Back handler for System Category Page, Sign-In screen, open drawer, or active sub-screen
  BackHandler(
    enabled = !showPeacefulCover && (showSystemCategoryPage || showSignInGate || (launchStage == 5 && (drawerState.isOpen || activeSubScreen != null)))
  ) {
    when {
      showSystemCategoryPage -> {
        showSystemCategoryPage = false
        showPeacefulCover = true
      }
      showSignInGate -> viewModel.dismissSignInScreen()
      drawerState.isOpen -> scope.launch { drawerState.close() }
      else -> viewModel.closeSubScreen()
    }
  }

  val screenTitle = when {
    activeSubScreen == SubScreen.SETTINGS -> "Settings"
    activeSubScreen == SubScreen.NUTRITION -> "Nutrition Center"
    activeSubScreen == SubScreen.BUDGET -> "Food Budget"
    activeSubScreen == SubScreen.FOOD_WASTE -> "Food Waste Care"
    activeSubScreen == SubScreen.AI_ASSISTANT -> "AI Assistant Hub"
    activeSubScreen == SubScreen.FAMILY_PROFILES -> "Household & Admin"
    activeSubScreen == SubScreen.REPORTS -> "Household & Finance Reports"
    activeSubScreen == SubScreen.COOKING_MODE -> "Cooking Mode"
    activeSubScreen == SubScreen.RECIPE_DETAIL -> "Recipe"
    activeSubScreen == SubScreen.REMINDERS_CALENDAR -> "Family Calendar"
    activeSubScreen == SubScreen.SYNC_CENTER -> "Sync Center"
    activeSubScreen == SubScreen.HOME_MAINTENANCE -> "Home Maintenance"
    activeSubScreen == SubScreen.OUTFIT_PLANNER -> "Outfit Planner"
    activeSubScreen == SubScreen.RELATIONSHIPS -> "Relationships"
    activeSubScreen == SubScreen.PRINT_CENTER -> "Print Center"
    activeSubScreen == SubScreen.CHECKLISTS -> "Checklists Hub"
    activeSubScreen == SubScreen.GOALS_PROJECTS -> "Goals & Projects"
    activeSubScreen == SubScreen.ROUTINES -> "Routines Hub"
    activeSubScreen == SubScreen.FINANCE -> "Finance & Home Bank"
    activeSubScreen == SubScreen.EMERGENCY_READINESS -> "Safety & Readiness"
    activeSubScreen == SubScreen.ROLES_AND_PARENTING -> "Roles & Parenting"
    activeSubScreen == SubScreen.HEALTH_MEDICINE -> "Health & Medicine"
    activeSubScreen == SubScreen.LAPTOP_DESKTOP_HUB -> "Web App & Supabase"
    activeSubScreen == SubScreen.FAMILY_GUIDE -> "FamilyOS Guide"
    activeSubScreen == SubScreen.SPACE_WISHLIST -> "Space Wishlists"
    activeSpace == SpaceWorkspace.CHORES -> when (currentTab) {
      1 -> "Schedule & Rotations"
      2 -> "Supplies & Manuals"
      3 -> "Review & Rewards"
      4 -> "Chores Wishlist"
      else -> "Household Chores"
    }
    activeSpace == SpaceWorkspace.WARDROBE -> when (currentTab) {
      1 -> "Outfit Planner"
      2 -> "Capsules & Packing"
      3 -> "Laundry & Care"
      4 -> "Wardrobe Wishlist"
      else -> "Family Wardrobe"
    }
    activeSpace == SpaceWorkspace.BODY_CARE -> when (currentTab) {
      1 -> "Bathroom Shelf"
      2 -> "Refills & Expiry"
      3 -> "Ritual Schedule"
      4 -> "Body Care Wishlist"
      else -> "Body Care Routines"
    }
    activeSpace == SpaceWorkspace.LIBRARY_GROWTH -> when (currentTab) {
      1 -> "Study Areas & Focus Timer"
      2 -> "Personal Growth Goals"
      3 -> "Study Notes & AI Mentor"
      4 -> "Library & Growth Wishlist"
      else -> "Home Library & Lending"
    }
    activeSpace == SpaceWorkspace.FINANCE -> when (currentTab) {
      1 -> if (financeSelectedTab == com.example.familyos.ui.delegates.FinanceHubTab.BILLS_CARDS) {
        "Bills & Cards"
      } else {
        "Accounts & Ledger"
      }
      2 -> if (financeSelectedTab == com.example.familyos.ui.delegates.FinanceHubTab.FORESIGHT) {
        "Financial Foresight"
      } else {
        "Budget & Forecast"
      }
      3 -> if (financeSelectedTab == com.example.familyos.ui.delegates.FinanceHubTab.GOALS || financeIsPrivateScope) {
        "Goals & Buy Queue"
      } else {
        "Home Bank Jars"
      }
      4 -> if (financeSelectedTab == com.example.familyos.ui.delegates.FinanceHubTab.AI_GUARDRAILS) {
        "Finance AI & Rules"
      } else {
        "Wealth & Eco"
      }
      else -> "Finance Overview"
    }
    currentTab == 0 -> "Household Dashboard"
    currentTab == 1 -> "Meal Planner"
    currentTab == 2 -> "Cookbook"
    currentTab == 4 -> "Kitchen Wishlist"
    else -> if (kitchenSubTab == 0) "Kitchen Pantry" else "Shopping List"
  }

  val isActorParentOrCreator = actorGovernance.canApproveChores()
  val activeChores = remember(chores) { chores.filter { !it.isDeleted } }
  val deletedChores = remember(chores) {
    chores.filter { it.isDeleted }.sortedByDescending { it.deletedAtMillis }
  }
  val choresDueTodayCount = remember(activeChores, selectedDate) {
    activeChores.count { it.status == ChoreStatus.PENDING && it.dueDateString <= selectedDate }
  }
  val choreApprovalsCount = remember(activeChores) {
    activeChores.count { it.status == ChoreStatus.AWAITING_APPROVAL }
  }
  val choreBadgeCount = choresDueTodayCount + choreApprovalsCount

  val todayMealCount = remember(plannedMeals, selectedDate) {
    plannedMeals.count { it.dateString == selectedDate }
  }
  val wardrobeWashCount = remember(wardrobeItems) {
    wardrobeItems.count { it.status == GarmentStatus.IN_WASH }
  }
  val bodyCareRefillCount = remember(
    bodyCareProducts,
    selectedDate,
    appSettings.bodyCareExpiryWarningDays,
    appSettings.autoSuggestBodyCareRefills
  ) {
    bodyCareProducts.count {
      if (appSettings.autoSuggestBodyCareRefills) {
        WardrobeBodyCareEngine.productNeedsRefill(
          it,
          selectedDate,
          warningDays = appSettings.bodyCareExpiryWarningDays
        )
      } else {
        it.stockLevel == StockLevel.EMPTY
      }
    }
  }
  val activeSpaceWishlistBadgeCount = remember(wishlistItems, activeSpace) {
    wishlistItems.count { it.space == activeSpace && !it.purchased }
  }

  MyApplicationTheme(
    darkTheme = resolvedDarkTheme,
    designEdition = appSettings.designEdition,
    moodTheme = appSettings.moodTheme
  ) {
    val taskDescriptionColor = MaterialTheme.colorScheme.primary.toArgb()
    LaunchedEffect(appBranding, taskDescriptionColor) {
      (context as? Activity)?.let { act ->
        AppBrandingController.applyTaskDescription(
          activity = act,
          branding = appBranding,
          primaryColorArgb = taskDescriptionColor
        )
      }
    }
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .onPreviewKeyEvent { keyEvent ->
          if (launchStage != 5) return@onPreviewKeyEvent false
          if (keyEvent.type != KeyEventType.KeyDown || keyEvent.nativeKeyEvent.repeatCount > 0) {
            return@onPreviewKeyEvent false
          }
          if (keyEvent.key == Key.Escape) {
            when {
              showCommandPalette -> { showCommandPalette = false; return@onPreviewKeyEvent true }
              showKeyboardShortcutsDialog -> { showKeyboardShortcutsDialog = false; return@onPreviewKeyEvent true }
              showUniversalSearchDialog -> { showUniversalSearchDialog = false; return@onPreviewKeyEvent true }
              activeSubScreen != null -> { viewModel.closeSubScreen(); return@onPreviewKeyEvent true }
              else -> return@onPreviewKeyEvent false
            }
          }
          if (!keyEvent.isCtrlPressed) return@onPreviewKeyEvent false
          when {
            keyEvent.key == Key.K || keyEvent.key == Key.F -> {
              showCommandPalette = true
              true
            }
            keyEvent.key == Key.P -> {
              viewModel.openSubScreen(SubScreen.PRINT_CENTER)
              true
            }
            keyEvent.key == Key.R -> {
              viewModel.triggerSync()
              viewModel.showBanner("Refreshing Firebase Cloud Sync...")
              true
            }
            keyEvent.isShiftPressed && keyEvent.key == Key.L -> {
              viewModel.openSubScreen(SubScreen.LAPTOP_DESKTOP_HUB)
              true
            }
            keyEvent.isShiftPressed && keyEvent.key == Key.Slash -> {
              showKeyboardShortcutsDialog = true
              true
            }
            keyEvent.key == Key.One -> {
              viewModel.closeSubScreen()
              viewModel.enterSpace(SpaceWorkspace.KITCHEN, 0)
              true
            }
            keyEvent.key == Key.Two -> {
              viewModel.closeSubScreen()
              viewModel.enterSpace(SpaceWorkspace.KITCHEN, 1)
              true
            }
            keyEvent.key == Key.Three -> {
              viewModel.closeSubScreen()
              viewModel.enterSpace(SpaceWorkspace.CHORES, 0)
              true
            }
            keyEvent.key == Key.Four -> {
              viewModel.openFinanceHub()
              true
            }
            keyEvent.key == Key.Five -> {
              viewModel.openSubScreen(SubScreen.REMINDERS_CALENDAR)
              true
            }
            keyEvent.key == Key.Six -> {
              viewModel.openSubScreen(SubScreen.ROUTINES)
              true
            }
            keyEvent.key == Key.Seven -> {
              viewModel.openHealthMedicineHub()
              true
            }
            keyEvent.key == Key.Eight -> {
              viewModel.openSubScreen(SubScreen.ROLES_AND_PARENTING)
              true
            }
            keyEvent.key == Key.Nine -> {
              viewModel.openSubScreen(SubScreen.EMERGENCY_READINESS)
              true
            }
            else -> false
          }
        }
    ) {
      val responsiveMetrics = remember(maxWidth, maxHeight, appSettings.desktopCompactDensity) {
        computeResponsiveMetrics(
          widthDp = maxWidth.value.toInt(),
          heightDp = maxHeight.value.toInt(),
          compactDesktopDensity = appSettings.desktopCompactDensity
        )
      }
      CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalResponsiveMetrics provides responsiveMetrics
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
      Crossfade(
        targetState = launchStage,
        label = "app_launch_stage_crossfade"
      ) { stage ->
        when (stage) {
          0 -> {
            com.example.familyos.ui.FamilyOSPeacefulCoverHost(
              viewModel = viewModel,
              householdName = householdName,
              activePersonName = activePersonName,
              todayMealCount = todayMealCount,
              recipeCount = recipes.size,
              choresDueCount = choresDueTodayCount,
              wardrobeItemCount = wardrobeItems.size,
              wardrobeWashCount = wardrobeWashCount,
              bodyCareRoutineCount = bodyCareRoutines.size,
              bodyCareRefillCount = bodyCareRefillCount,
              relationshipCount = relationshipPeople.size,
              upcomingRelationshipDates = upcomingRelationshipDates,
              overdueCheckInsCount = overdueRelationshipCheckIns.size,
              libraryBooksCount = libraryGrowthMetrics.totalBooksCount,
              growthGoalsCount = libraryGrowthMetrics.activeGrowthGoalsCount,
              activeChecklistsCount = checklists.count { !it.isTemplate && !it.archived },
              openChecklistItemsCount = checklists
                .filter { !it.isTemplate && !it.archived }
                .sumOf { (it.totalItemCount - it.completedItemCount).coerceAtLeast(0) },
              openRoutinesCount = routines.count {
                !it.isTemplate &&
                  !it.archived &&
                  com.example.familyos.domain.RoutineEngine.isScheduledForDate(it) &&
                  !it.isAllStepsComplete
              },
              totalRoutinesCount = routines.count { !it.isTemplate && !it.archived },
              currencySymbol = foodBudget.currencySymbol.ifBlank { appSettings.currencySymbol },
              isDeviceOnline = isDeviceOnline,
              appBranding = appBranding,
              onOpenSystemCategories = {
                showPeacefulCover = false
                showSystemCategoryPage = true
              },
              onEnterSpace = { space ->
                viewModel.enterSpace(space, 0)
                showPeacefulCover = false
                showSystemCategoryPage = false
              },
              onEnterRelationships = {
                showPeacefulCover = false
                showSystemCategoryPage = false
                viewModel.openSubScreen(SubScreen.RELATIONSHIPS)
              },
              onEnterChecklists = {
                showPeacefulCover = false
                showSystemCategoryPage = false
                viewModel.openSubScreen(SubScreen.CHECKLISTS)
              },
              onEnterGoals = {
                showPeacefulCover = false
                showSystemCategoryPage = false
                viewModel.openSubScreen(SubScreen.GOALS_PROJECTS)
              },
              onEnterRoutines = {
                showPeacefulCover = false
                showSystemCategoryPage = false
                viewModel.openSubScreen(SubScreen.ROUTINES)
              },
              onEnterFinance = {
                showPeacefulCover = false
                showSystemCategoryPage = false
                viewModel.openFinanceHub(com.example.familyos.ui.delegates.FinanceHubTab.OVERVIEW)
              },
              actorGovernance = actorGovernance,
              permissionsPolicy = permissionsPolicy
            )
          }

          6 -> {
            val hubDueMaintenanceCount = maintenanceTasks.count {
              it.status != com.example.familyos.model.MaintenanceTaskStatus.COMPLETED
            }
            com.example.familyos.ui.FamilyOSSystemCategoryHubHost(
              viewModel = viewModel,
              householdName = householdName,
              activePersonName = activePersonName,
              appBranding = appBranding,
              appSettings = appSettings,
              todayMealCount = todayMealCount,
              recipeCount = recipes.size,
              choresDueCount = choresDueTodayCount,
              wardrobeItemCount = wardrobeItems.size,
              wardrobeWashCount = wardrobeWashCount,
              bodyCareRoutineCount = bodyCareRoutines.size,
              bodyCareRefillCount = bodyCareRefillCount,
              relationshipCount = relationshipPeople.size,
              upcomingRelationshipDates = upcomingRelationshipDates,
              overdueCheckInsCount = overdueRelationshipCheckIns.size,
              libraryBooksCount = libraryGrowthMetrics.totalBooksCount,
              growthGoalsCount = libraryGrowthMetrics.activeGrowthGoalsCount,
              activeChecklistsCount = checklists.count { !it.isTemplate && !it.archived },
              openChecklistItemsCount = checklists
                .filter { !it.isTemplate && !it.archived }
                .sumOf { (it.totalItemCount - it.completedItemCount).coerceAtLeast(0) },
              openRoutinesCount = routines.count {
                !it.isTemplate &&
                  !it.archived &&
                  com.example.familyos.domain.RoutineEngine.isScheduledForDate(it) &&
                  !it.isAllStepsComplete
              },
              totalRoutinesCount = routines.count { !it.isTemplate && !it.archived },
              dueMaintenanceCount = hubDueMaintenanceCount,
              unreadNotificationCount = unreadNotificationCount,
              currencySymbol = foodBudget.currencySymbol.ifBlank { appSettings.currencySymbol },
              actorGovernance = actorGovernance,
              permissionsPolicy = permissionsPolicy,
              onBackToCover = {
                showSystemCategoryPage = false
                showPeacefulCover = true
              },
              onEnterWithCurrentSidebarSelection = {
                showSystemCategoryPage = false
                showPeacefulCover = false
              },
              onEnterDashboard = {
                showSystemCategoryPage = false
                showPeacefulCover = false
                viewModel.closeSubScreen()
                viewModel.enterSpace(SpaceWorkspace.KITCHEN, 0)
              },
              onEnterSpace = { space ->
                showSystemCategoryPage = false
                showPeacefulCover = false
                viewModel.closeSubScreen()
                val initialTab = if (space == SpaceWorkspace.KITCHEN) 1 else 0
                viewModel.enterSpace(space, initialTab)
              },
              onEnterFinance = {
                showSystemCategoryPage = false
                showPeacefulCover = false
                viewModel.openFinanceHub(com.example.familyos.ui.delegates.FinanceHubTab.OVERVIEW)
              },
              onEnterCalendar = {
                showSystemCategoryPage = false
                showPeacefulCover = false
                viewModel.openSubScreen(SubScreen.REMINDERS_CALENDAR)
              },
              onEnterChecklists = {
                showSystemCategoryPage = false
                showPeacefulCover = false
                viewModel.openSubScreen(SubScreen.CHECKLISTS)
              },
              onEnterRoutines = {
                showSystemCategoryPage = false
                showPeacefulCover = false
                viewModel.openSubScreen(SubScreen.ROUTINES)
              },
              onEnterGoals = {
                showSystemCategoryPage = false
                showPeacefulCover = false
                viewModel.openSubScreen(SubScreen.GOALS_PROJECTS)
              },
              onEnterRelationships = {
                showSystemCategoryPage = false
                showPeacefulCover = false
                viewModel.openSubScreen(SubScreen.RELATIONSHIPS)
              },
              onEnterMaintenance = {
                showSystemCategoryPage = false
                showPeacefulCover = false
                viewModel.openSubScreen(SubScreen.HOME_MAINTENANCE)
              },
              onEnterAiAndTools = {
                showSystemCategoryPage = false
                showPeacefulCover = false
                if (actorGovernance.canUseAiAssistant()) {
                  viewModel.openSubScreen(SubScreen.AI_ASSISTANT)
                } else {
                  viewModel.openSubScreen(SubScreen.REPORTS)
                }
              }
            )
          }

          1 -> {
            GoogleAuthGateScreen(
              initialRememberGuestOnLaunch = rememberGuestOnLaunch,
              isCurrentlySignedIn = isSignedIn,
              currentUserEmail = currentUserEmail,
              currentUserPhotoUrl = resolvedAccountPhotoUri,
              appBranding = appBranding,
              localAccounts = localAccounts,
              activeLocalAccount = activeLocalAccount,
              canCreateAdminAccount = canCreateAdminLocalAccount,
              onSignedIn = { user ->
                viewModel.onGoogleUserSignedIn(user)
                viewModel.showBanner("Signed in as ${user.email ?: user.displayName ?: "Google Account"}")
              },
              onContinueLocalGuestHousehold = { rememberChoice ->
                viewModel.continueInGuestMode(rememberChoice)
              },
              onReturnToSignedInWorkspace = {
                viewModel.dismissSignInScreen()
              },
              onSignInLocalAccount = { u, p, cb ->
                viewModel.signInLocalAccount(u, p, cb)
              },
              onCreateLocalAccount = { display, u, p, cp, role, adm, avatarUri, cb ->
                viewModel.registerLocalAccount(display, u, p, cp, role, adm, avatarUri, cb)
              },
              onSignOutLocalAccount = {
                viewModel.signOutLocalAccount(openWelcomeGate = true)
              },
              onShowMessage = { msg -> viewModel.showBanner(msg) }
            )
          }

          2 -> {
            HouseholdMembershipCheckingScreen(
              userDisplayName = currentUserName ?: activePersonName,
              userEmail = currentUserEmail
            )
          }

          3 -> {
            val choiceState = householdAccessState as? HouseholdAccessState.NeedsHouseholdChoice
            val defaultNewFamilyName = remember(currentUserName) {
              val first = currentUserName?.trim()?.substringBefore(" ")?.takeIf { it.isNotBlank() }
              if (first != null) "$first's FamilyOS Home" else "My FamilyOS Home"
            }
            HouseholdOnboardingGatewayScreen(
              userDisplayName = currentUserName ?: activePersonName,
              userEmail = currentUserEmail,
              defaultHouseholdName = defaultNewFamilyName,
              isSubmitting = choiceState?.isSubmitting == true,
              errorMessage = choiceState?.errorMessage,
              onCreateHousehold = { name -> viewModel.createNewFamilyHousehold(name) },
              onRequestJoinByCode = { code, role -> viewModel.requestJoinHouseholdByCode(code, role) },
              onRequestSignOut = { showSignOutConfirmDialog = true }
            )
          }

          4 -> {
            val pendingState = householdAccessState as? HouseholdAccessState.PendingApproval
            if (pendingState != null) {
              WaitingForApprovalScreen(
                membership = pendingState.membership,
                isActionLoading = pendingState.isActionLoading,
                onCancelRequest = { viewModel.cancelPendingJoinRequest() },
                onTryAnotherCode = { viewModel.retryJoinOrCreateAfterDecline() },
                onRequestSignOut = { showSignOutConfirmDialog = true }
              )
            } else {
              HouseholdMembershipCheckingScreen(
                userDisplayName = currentUserName ?: activePersonName,
                userEmail = currentUserEmail
              )
            }
          }

          else -> {
      val showTopLevelChrome = activeSubScreen == null
      val showExpandedSidebar = responsiveMetrics.isExpanded
      val showNavRail = showTopLevelChrome && responsiveMetrics.useNavigationRail && !showExpandedSidebar
      val unpurchasedGroceryCount = groceryItems.count { !it.isPurchased }
      val lowOrOutInventoryCount = inventory.count { it.needsRestock }
      val dueMaintenanceCount = maintenanceTasks.count {
        it.status != com.example.familyos.model.MaintenanceTaskStatus.COMPLETED
      }
      val pendingJoinCountForActor = if (isHouseholdCreator) pendingJoinRequests.size else 0
      val openChecklistsCount = checklists.count { !it.isTemplate && !it.archived && !it.isAllComplete }
      val openRoutinesCount = routines.count {
        !it.isTemplate &&
          !it.archived &&
          com.example.familyos.domain.RoutineEngine.isScheduledForDate(it) &&
          !it.isAllStepsComplete
      }

      val navDashboard: () -> Unit = {
        viewModel.closeSubScreen()
        viewModel.enterSpace(SpaceWorkspace.KITCHEN, 0)
      }
      val navRoutines: () -> Unit = { viewModel.openSubScreen(SubScreen.ROUTINES) }
      val navFinance: () -> Unit = { viewModel.openFinanceHub() }
      val navChecklists: () -> Unit = { viewModel.openSubScreen(SubScreen.CHECKLISTS) }
      val navGoals: () -> Unit = { viewModel.openSubScreen(SubScreen.GOALS_PROJECTS) }
      val navMaintenance: () -> Unit = { viewModel.openSubScreen(SubScreen.HOME_MAINTENANCE) }
      val navEmergency: () -> Unit = { viewModel.openSubScreen(SubScreen.EMERGENCY_READINESS) }
      val navHealthMedicine: () -> Unit = { viewModel.openHealthMedicineHub() }
      val healthSummary by viewModel.healthMedicineSummary.collectAsStateWithLifecycle()
      val healthAlertBadgeCount = ((healthSummary.totalSchedulesToday - healthSummary.completedDosesToday).coerceAtLeast(0)) +
        healthSummary.lowOrOutOfStockCount + healthSummary.expiredOrSoonCount
      val navRolesParenting: () -> Unit = { viewModel.openSubScreen(SubScreen.ROLES_AND_PARENTING) }
      val navFamilyGuide: () -> Unit = { viewModel.openFamilyGuideHub() }
      val rolesParentingSnapshot by viewModel.rolesAndParentingSnapshot.collectAsStateWithLifecycle()
      val activeMemberHasParentingTitle = remember(rolesParentingSnapshot, activePersonId, familyMembers) {
        val charter = rolesParentingSnapshot.charters.firstOrNull { it.memberId == activePersonId }
        charter?.hasParentingTitle ?: viewModel.hasParentingRoleTitleForMember(activePersonId)
      }
      val canViewRolesParentingHub = actorGovernance.canViewRolesCharter() ||
        actorGovernance.canAccessParentingSystem(activeMemberHasParentingTitle)
      val compassFocusVisibleSpaces by viewModel.compassFocusVisibleSpaces.collectAsStateWithLifecycle()
      val navMeals: () -> Unit = {
        viewModel.closeSubScreen()
        viewModel.enterSpace(SpaceWorkspace.KITCHEN, 1)
      }
      val navRecipes: () -> Unit = {
        viewModel.closeSubScreen()
        viewModel.enterSpace(SpaceWorkspace.KITCHEN, 2)
      }
      val navShopping: () -> Unit = {
        viewModel.closeSubScreen()
        kitchenSubTab = 1
        viewModel.enterSpace(SpaceWorkspace.KITCHEN, 3)
      }
      val navInventory: () -> Unit = {
        viewModel.closeSubScreen()
        kitchenSubTab = 0
        viewModel.enterSpace(SpaceWorkspace.KITCHEN, 3)
      }
      val navChores: () -> Unit = {
        viewModel.closeSubScreen()
        viewModel.enterSpace(SpaceWorkspace.CHORES, 0)
      }
      val navWardrobe: () -> Unit = {
        viewModel.closeSubScreen()
        viewModel.enterSpace(SpaceWorkspace.WARDROBE, 0)
      }
      val navOutfitPlanner: () -> Unit = { viewModel.openSubScreen(SubScreen.OUTFIT_PLANNER) }
      val navCalendar: () -> Unit = { viewModel.openSubScreen(SubScreen.REMINDERS_CALENDAR) }
      val navBodyCare: () -> Unit = {
        viewModel.closeSubScreen()
        viewModel.enterSpace(SpaceWorkspace.BODY_CARE, 0)
      }
      val navLibraryGrowth: () -> Unit = {
        viewModel.closeSubScreen()
        viewModel.enterSpace(SpaceWorkspace.LIBRARY_GROWTH, 0)
      }
      val navRelationships: () -> Unit = { viewModel.openSubScreen(SubScreen.RELATIONSHIPS) }
      val navAiChef: () -> Unit = { viewModel.openSubScreen(SubScreen.AI_ASSISTANT) }
      val navReports: () -> Unit = { viewModel.openSubScreen(SubScreen.REPORTS) }
      val navWishlist: () -> Unit = { viewModel.openSubScreen(SubScreen.SPACE_WISHLIST) }
      val navFamilyAdmin: () -> Unit = { viewModel.openSubScreen(SubScreen.FAMILY_PROFILES) }
      val navPrintCenter: () -> Unit = { viewModel.openSubScreen(SubScreen.PRINT_CENTER) }
      val navLaptopHub: () -> Unit = { viewModel.openSubScreen(SubScreen.LAPTOP_DESKTOP_HUB) }
      val navSyncCenter: () -> Unit = { viewModel.openSubScreen(SubScreen.SYNC_CENTER) }
      val navSettings: () -> Unit = { viewModel.openSubScreen(SubScreen.SETTINGS) }

      val navQuickAddChore: () -> Unit = {
        viewModel.closeSubScreen()
        viewModel.enterSpace(SpaceWorkspace.CHORES, 0)
        openAddChoreFromDrawer = true
      }
      val navQuickAddExpense: () -> Unit = {
        viewModel.openFinanceHub(com.example.familyos.ui.delegates.FinanceHubTab.CASH_FLOW)
      }

      ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !showExpandedSidebar,
        drawerContent = {
          androidx.compose.material3.ModalDrawerSheet(
            drawerContainerColor = androidx.compose.ui.graphics.Color.Transparent,
            drawerContentColor = androidx.compose.ui.graphics.Color.White,
            windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
          ) {
            FamilyOSRoyalIndigoSidebar(
              appBranding = appBranding,
              householdName = householdName,
              activePersonName = activePersonName,
              activeSpace = activeSpace,
              currentTab = currentTab,
              kitchenSubTab = kitchenSubTab,
              activeSubScreen = activeSubScreen,
              openChoresCount = choreBadgeCount,
              openChecklistsCount = openChecklistsCount,
              openRoutinesCount = openRoutinesCount,
              unpurchasedGroceriesCount = unpurchasedGroceryCount,
              dueMaintenanceCount = dueMaintenanceCount,
              lowOrOutInventoryCount = lowOrOutInventoryCount,
              unreadNotificationCount = unreadNotificationCount,
              overdueRelationshipCheckInsCount = overdueRelationshipCheckIns.size,
              pendingJoinRequestCount = pendingJoinCountForActor,
              pendingSyncCount = syncQueueItems.size,
              syncStatus = syncStatus,
              isSignedIn = isSignedInAnyAccount,
              activePersonPhotoUri = resolvedActivePersonPhotoUri,
              actorGovernance = actorGovernance,
              permissionsPolicy = permissionsPolicy,
              appSettings = appSettings,
              onReturnToCover = { showPeacefulCover = true },
              onOpenNotifications = navCalendar,
              onOpenCollaborationHub = { showCollaborationHubDialog = true },
              onNavigateDashboard = navDashboard,
              onNavigateRoutines = navRoutines,
              onNavigateFinance = navFinance,
              pendingFinanceApprovalsCount = pendingHomeBankTransfersCount,
              financeAlertsCount = financeHouseholdAlerts.size,
              onNavigateGoals = navGoals,
              onNavigateChecklists = navChecklists,
              onNavigateMaintenance = navMaintenance,
              onNavigateEmergency = navEmergency,
              onNavigateHealthMedicine = navHealthMedicine,
              healthDueDosesOrAlertsCount = healthAlertBadgeCount,
              onNavigateRolesParenting = navRolesParenting,
              canViewRolesParentingHub = canViewRolesParentingHub,
              onNavigateFamilyGuide = navFamilyGuide,
              focusVisibleSpaces = compassFocusVisibleSpaces,
              onNavigateMeals = navMeals,
              onNavigateRecipes = navRecipes,
              onNavigateShopping = navShopping,
              onNavigateInventory = navInventory,
              onNavigateChores = navChores,
              onNavigateWardrobe = navWardrobe,
              onNavigateOutfitPlanner = navOutfitPlanner,
              onNavigateCalendar = navCalendar,
              onNavigateBodyCare = navBodyCare,
              onNavigateLibraryGrowth = navLibraryGrowth,
              onNavigateRelationships = navRelationships,
              onNavigateAiChef = navAiChef,
              onNavigateReports = navReports,
              onNavigateWishlist = navWishlist,
              onNavigateFamilyAdmin = navFamilyAdmin,
              onNavigatePrintCenter = navPrintCenter,
              onNavigateLaptopHub = navLaptopHub,
              onNavigateSyncCenter = navSyncCenter,
              onNavigateSettings = navSettings,
              onOpenAccountMenu = { showAccountSessionDialog = true },
              onRequestSignOut = { showSignOutConfirmDialog = true },
              onQuickAddMeal = navMeals,
              onQuickAddChore = navQuickAddChore,
              onQuickAddExpense = navQuickAddExpense,
              onQuickAddNote = navCalendar,
              onTogglePinItem = { viewModel.toggleSidebarPinnedItem(it) },
              onToggleCollapseGroup = { viewModel.toggleSidebarCollapsedGroup(it) },
              onToggleCompactRail = { viewModel.setSidebarCompactRailMode(it) },
              onCycleMoodTheme = { viewModel.cycleMoodTheme() },
              onCycleThemeMode = { viewModel.cycleThemeMode() },
              onExitAdminPreview = { viewModel.exitAdminPreviewMode() },
              onOpenSystemCategoryHub = { showSystemCategoryPage = true },
              onShowAllSystemCategories = { viewModel.showAllSystemCategories() },
              isModalDrawer = true,
              onCloseDrawer = { scope.launch { drawerState.close() } }
            )
          }
        }
      ) {
        com.example.familyos.ui.components.HouseholdAtmosphericBackdrop {
        Row(modifier = Modifier.fillMaxSize()) {
          if (showExpandedSidebar) {
            com.example.familyos.ui.components.FamilyOSRoyalIndigoSidebar(
              appBranding = appBranding,
              householdName = householdName,
              activePersonName = activePersonName,
              activeSpace = activeSpace,
              currentTab = currentTab,
              kitchenSubTab = kitchenSubTab,
              activeSubScreen = activeSubScreen,
              openChoresCount = choreBadgeCount,
              openChecklistsCount = openChecklistsCount,
              openRoutinesCount = openRoutinesCount,
              unpurchasedGroceriesCount = unpurchasedGroceryCount,
              dueMaintenanceCount = dueMaintenanceCount,
              lowOrOutInventoryCount = lowOrOutInventoryCount,
              unreadNotificationCount = unreadNotificationCount,
              overdueRelationshipCheckInsCount = overdueRelationshipCheckIns.size,
              pendingJoinRequestCount = pendingJoinCountForActor,
              pendingSyncCount = syncQueueItems.size,
              syncStatus = syncStatus,
              isSignedIn = isSignedInAnyAccount,
              activePersonPhotoUri = resolvedActivePersonPhotoUri,
              actorGovernance = actorGovernance,
              permissionsPolicy = permissionsPolicy,
              appSettings = appSettings,
              isModalDrawer = false,
              onReturnToCover = { showPeacefulCover = true },
              onOpenNotifications = navCalendar,
              onOpenCollaborationHub = { showCollaborationHubDialog = true },
              onNavigateDashboard = navDashboard,
              onNavigateRoutines = navRoutines,
              onNavigateFinance = navFinance,
              pendingFinanceApprovalsCount = pendingHomeBankTransfersCount,
              financeAlertsCount = financeHouseholdAlerts.size,
              onNavigateGoals = navGoals,
              onNavigateChecklists = navChecklists,
              onNavigateMaintenance = navMaintenance,
              onNavigateEmergency = navEmergency,
              onNavigateHealthMedicine = navHealthMedicine,
              healthDueDosesOrAlertsCount = healthAlertBadgeCount,
              onNavigateRolesParenting = navRolesParenting,
              canViewRolesParentingHub = canViewRolesParentingHub,
              onNavigateFamilyGuide = navFamilyGuide,
              focusVisibleSpaces = compassFocusVisibleSpaces,
              onNavigateMeals = navMeals,
              onNavigateRecipes = navRecipes,
              onNavigateShopping = navShopping,
              onNavigateInventory = navInventory,
              onNavigateChores = navChores,
              onNavigateWardrobe = navWardrobe,
              onNavigateOutfitPlanner = navOutfitPlanner,
              onNavigateCalendar = navCalendar,
              onNavigateBodyCare = navBodyCare,
              onNavigateLibraryGrowth = navLibraryGrowth,
              onNavigateRelationships = navRelationships,
              onNavigateAiChef = navAiChef,
              onNavigateReports = navReports,
              onNavigateWishlist = navWishlist,
              onNavigateFamilyAdmin = navFamilyAdmin,
              onNavigatePrintCenter = navPrintCenter,
              onNavigateLaptopHub = navLaptopHub,
              onNavigateSyncCenter = navSyncCenter,
              onNavigateSettings = navSettings,
              onOpenAccountMenu = { showAccountSessionDialog = true },
              onRequestSignOut = { showSignOutConfirmDialog = true },
              onQuickAddMeal = navMeals,
              onQuickAddChore = navQuickAddChore,
              onQuickAddExpense = navQuickAddExpense,
              onQuickAddNote = navCalendar,
              onTogglePinItem = { viewModel.toggleSidebarPinnedItem(it) },
              onToggleCollapseGroup = { viewModel.toggleSidebarCollapsedGroup(it) },
              onToggleCompactRail = { viewModel.setSidebarCompactRailMode(it) },
              onCycleMoodTheme = { viewModel.cycleMoodTheme() },
              onCycleThemeMode = { viewModel.cycleThemeMode() },
              onExitAdminPreview = { viewModel.exitAdminPreviewMode() },
              onOpenSystemCategoryHub = { showSystemCategoryPage = true },
              onShowAllSystemCategories = { viewModel.showAllSystemCategories() }
            )
          } else if (showNavRail) {
            FamilyOSNavigationRail(
              currentTab = currentTab,
              groceryCount = unpurchasedGroceryCount,
              choreBadgeCount = choreBadgeCount,
              wardrobeWashCount = wardrobeWashCount,
              bodyCareRefillCount = bodyCareRefillCount,
              wishlistBadgeCount = activeSpaceWishlistBadgeCount,
              activeSpace = activeSpace,
              appBranding = appBranding,
              showWishlistTab = actorGovernance.isSpaceVisibleInNav(GovernanceSpace.WISHLISTS, permissionsPolicy),
              selectedSystemCategories = appSettings.selectedSystemCategories,
              financeBillsBadgeCount = financeBillsBadgeCount,
              financeForesightBadgeCount = financeForesightBadgeCount,
              financeHomeBankBadgeCount = pendingHomeBankTransfersCount,
              financeIsPrivateScope = financeIsPrivateScope,
              onSelectTab = { tabIndex ->
                viewModel.setTab(tabIndex)
              }
            )
          }

          Scaffold(
            modifier = Modifier.weight(1f),
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
              if (showTopLevelChrome) {
                FamilyOSTopBar(
                  title = screenTitle,
                  syncStatus = syncStatus,
                  familyMembers = realFamilyMembers,
                  selectedMemberId = activeMemberFilterId,
                  onSelectMember = { viewModel.setActiveMemberFilter(it) },
                  onTriggerSync = { viewModel.triggerSync() },
                  householdName = householdName,
                  showMemberFilterBar = activeSpace == SpaceWorkspace.KITCHEN && currentTab in listOf(1, 2),
                  activePersonName = activePersonName,
                  onOpenCollaborationHub = { showCollaborationHubDialog = true },
                  onOpenDrawer = { scope.launch { drawerState.open() } },
                  onOpenSettings = { viewModel.openSubScreen(SubScreen.SETTINGS) },
                  onOpenFamilyAccess = { viewModel.openSubScreen(SubScreen.FAMILY_PROFILES) },
                  pendingJoinRequestCount = pendingJoinCountForActor,
                  isSignedIn = isSignedInAnyAccount,
                  accountEmail = resolvedAccountEmail,
                  accountDisplayName = resolvedAccountDisplayName,
                  accountPhotoUri = resolvedAccountPhotoUri,
                  onOpenAccountMenu = { showAccountSessionDialog = true },
                  showPrintShoppingButton = false,
                  designEdition = appSettings.designEdition,
                  onToggleDesignEdition = { viewModel.toggleDesignEdition() },
                  activeSpace = activeSpace,
                  appBranding = appBranding,
                  onSelectSpace = { space -> viewModel.switchSpace(space, 0) },
                  onReturnToCover = { showPeacefulCover = true },
                  onOpenUniversalSearch = { showUniversalSearchDialog = true },
                  onOpenCommandPalette = { showCommandPalette = true },
                  onOpenKeyboardShortcuts = { showKeyboardShortcutsDialog = true },
                  onOpenLaptopHub = navLaptopHub,
                  showKeyboardShortcutHints = appSettings.showKeyboardShortcutHints,
                  unreadNotificationCount = unreadNotificationCount,
                  onOpenNotifications = { viewModel.openSubScreen(SubScreen.REMINDERS_CALENDAR) },
                  showMenuButton = !showExpandedSidebar
                )
              }
            },
            bottomBar = {
              if (showTopLevelChrome && !showNavRail && !showExpandedSidebar) {
                FamilyOSBottomNav(
                  currentTab = currentTab,
                  groceryCount = unpurchasedGroceryCount,
                  choreBadgeCount = choreBadgeCount,
                  wardrobeWashCount = wardrobeWashCount,
                  bodyCareRefillCount = bodyCareRefillCount,
                  wishlistBadgeCount = activeSpaceWishlistBadgeCount,
                  activeSpace = activeSpace,
                  showWishlistTab = actorGovernance.isSpaceVisibleInNav(GovernanceSpace.WISHLISTS, permissionsPolicy),
                  selectedSystemCategories = appSettings.selectedSystemCategories,
                  financeBillsBadgeCount = financeBillsBadgeCount,
                  financeForesightBadgeCount = financeForesightBadgeCount,
                  financeHomeBankBadgeCount = pendingHomeBankTransfersCount,
                  financeIsPrivateScope = financeIsPrivateScope,
                  onSelectTab = { tabIndex ->
                    viewModel.setTab(tabIndex)
                  }
                )
              }
            }
          ) { innerPadding ->
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding)
              .consumeWindowInsets(innerPadding)
              .imePadding()
          ) {
            Column(modifier = Modifier.fillMaxSize()) {
              com.example.familyos.ui.components.AdminPreviewModeBanner(
                actorGovernance = actorGovernance,
                onExitPreview = { viewModel.exitAdminPreviewMode() }
              )
              if (isHouseholdCreator && activeSubScreen != SubScreen.FAMILY_PROFILES && pendingJoinRequests.isNotEmpty()) {
                PendingJoinRequestsAlertBanner(
                  pendingRequests = pendingJoinRequests,
                  onReviewRequests = { viewModel.openSubScreen(SubScreen.FAMILY_PROFILES) }
                )
              }
              AnimatedVisibility(visible = pendingHomeIconPinPrompt != null) {
                pendingHomeIconPinPrompt?.let { promptBranding ->
                  SyncedHomeIconPinBanner(
                    branding = promptBranding,
                    onPinNow = {
                      viewModel.pinCustomHomeScreenIcon(
                        branding = promptBranding,
                        hostContext = context,
                        forceRequestPin = false
                      )
                    },
                    onDismiss = { viewModel.dismissPendingHomeIconPinPrompt() }
                  )
                }
              }
              Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Main Body Routing
            when {
              activeSubScreen == SubScreen.SETTINGS -> {
                com.example.familyos.ui.FamilyOSSettingsHost(
                  viewModel = viewModel,
                  activePersonName = activePersonName,
                  isHouseholdCreator = isHouseholdCreator,
                  creatorRestrictionReason = creatorRestrictionReason,
                  onOpenPermissionsStudio = {
                    permissionsDialogPreselectedMemberId = null
                    showAdminPermissionsDialog = true
                  },
                  onOpenAdminResetDialog = { showAdminResetDataDialog = true },
                  onOpenCollaborationHub = { showCollaborationHubDialog = true },
                  onOpenPrintCenter = navPrintCenter,
                  onRequestSignOut = { showSignOutConfirmDialog = true }
                )
              }

              activeSubScreen == SubScreen.COOKING_MODE && selectedRecipe != null -> {
                val activeCookingRecipe = selectedRecipe
                if (activeCookingRecipe != null) {
                  CookingModeScreen(
                    recipe = activeCookingRecipe,
                    meal = activeCookingMeal,
                    timers = cookingTimers,
                    measurementSystem = appSettings.measurementSystem,
                    onSelectMeasurementSystem = { viewModel.setMeasurementSystem(it) },
                    onToggleTimer = { viewModel.toggleCookingTimer(it) },
                    onResetTimer = { viewModel.resetCookingTimer(it) },
                    onFinishAndServe = { meal, rec -> viewModel.finishCookingAndServe(meal, rec) },
                    onClose = { viewModel.closeSubScreen() }
                  )
                }
              }

              activeSubScreen == SubScreen.RECIPE_DETAIL && selectedRecipe != null -> {
                val activeSelectedRecipe = selectedRecipe
                if (activeSelectedRecipe != null) {
                  val recipePhotoUpdatingIds by viewModel.recipePhotoUpdatingIds.collectAsStateWithLifecycle()
                  RecipeDetailScreen(
                    recipe = activeSelectedRecipe,
                    familyMembers = realFamilyMembers,
                    measurementSystem = appSettings.measurementSystem,
                    onSelectMeasurementSystem = { viewModel.setMeasurementSystem(it) },
                    onBack = { viewModel.closeSubScreen() },
                    onStartCooking = { rec -> viewModel.startCooking(rec, null) },
                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                    onDeleteRecipe = { viewModel.deleteRecipe(it) },
                    onSaveRecipe = { rec ->
                      viewModel.saveRecipe(rec)
                      viewModel.selectRecipe(rec)
                    },
                    isUpdatingRecipePhoto = recipePhotoUpdatingIds.contains(activeSelectedRecipe.id),
                    onGenerateAiDishPhoto = { rec -> viewModel.generateExactAiPhotoForRecipe(rec) },
                    onPickRecipePhotoUri = { rec, uri -> viewModel.updateRecipePhotoFromPickerUri(rec, uri) },
                    actorGovernance = actorGovernance
                  )
                }
              }

              activeSubScreen == SubScreen.NUTRITION -> {
                NutritionScreen(
                  todayDate = selectedDate,
                  plannedMeals = plannedMeals,
                  recipes = recipes,
                  familyMembers = realFamilyMembers,
                  onBack = { viewModel.closeSubScreen() }
                )
              }

              activeSubScreen == SubScreen.BUDGET -> {
                com.example.familyos.ui.FamilyOSFoodBudgetHost(
                  viewModel = viewModel,
                  budget = foodBudget,
                  groceryItems = groceryItems,
                  plannedMeals = plannedMeals,
                  recipes = recipes,
                  wasteRecords = wasteRecords,
                  inventory = inventory,
                  todayDate = selectedDate,
                  giftBudgetPlan = giftBudgetPlan,
                  onOpenGiftPlanner = {
                    relationshipDialogRequest = com.example.familyos.ui.screens.RelationshipDialogRequest.OpenGiftPlanner
                  },
                  onBack = { viewModel.closeSubScreen() }
                )
              }

              activeSubScreen == SubScreen.FOOD_WASTE -> {
                FoodWasteScreen(
                  inventory = inventory,
                  wasteRecords = wasteRecords,
                  onLogWaste = { record, invId -> viewModel.logFoodWaste(record, invId) },
                  onBack = { viewModel.closeSubScreen() },
                  actorGovernance = actorGovernance
                )
              }

              activeSubScreen == SubScreen.AI_ASSISTANT -> {
                com.example.familyos.ui.FamilyOSAiAssistantHost(
                  viewModel = viewModel,
                  recipes = recipes,
                  inventory = inventory,
                  familyMembers = realFamilyMembers,
                  foodBudget = foodBudget,
                  actorGovernance = actorGovernance,
                  onBack = { viewModel.closeSubScreen() }
                )
              }

              activeSubScreen == SubScreen.FAMILY_PROFILES -> {
                FamilyOSAdminHouseholdHost(
                  viewModel = viewModel,
                  familyMembers = realFamilyMembers,
                  householdName = householdName,
                  householdInviteCode = householdInviteCode,
                  isHouseholdCreator = isHouseholdCreator,
                  actorGovernance = actorGovernance,
                  permissionsPolicy = permissionsPolicy,
                  foundingCreatorUid = creatorAuthority.creatorGoogleUid.orEmpty(),
                  foundingCreatorMemberId = creatorAuthority.creatorMemberId,
                  pendingJoinRequests = if (isHouseholdCreator) pendingJoinRequests else emptyList(),
                  relationshipPeople = relationshipPeople,
                  upcomingRelationshipDates = upcomingRelationshipDates,
                  giftBudgetPlan = giftBudgetPlan,
                  currencySymbol = foodBudget.currencySymbol.ifBlank { appSettings.currencySymbol },
                  onOpenBrandingStudio = { showAdminBrandingDialog = true },
                  onOpenCleanSlateReset = { showAdminResetDataDialog = true },
                  onOpenSyncCenter = { viewModel.openSubScreen(SubScreen.SYNC_CENTER) },
                  onOpenRelationshipDialog = { relationshipDialogRequest = it }
                )
              }

              activeSubScreen == SubScreen.REPORTS -> {
                com.example.familyos.ui.FamilyOSReportsHost(
                  viewModel = viewModel,
                  plannedMeals = plannedMeals,
                  recipes = recipes,
                  movements = movements,
                  wasteRecords = wasteRecords,
                  inventory = inventory,
                  onBack = { viewModel.closeSubScreen() }
                )
              }

              activeSubScreen == SubScreen.REMINDERS_CALENDAR -> {
                com.example.familyos.ui.screens.RemindersCalendarScreenHost(
                  viewModel = viewModel,
                  realFamilyMembers = realFamilyMembers,
                  activePersonName = activePersonName,
                  onOpenCareComposer = openCareComposerForDate,
                  onOpenGiftSheet = openGiftSheetForDate,
                  onBack = { viewModel.closeSubScreen() }
                )
              }

              activeSubScreen == SubScreen.RELATIONSHIPS -> {
                com.example.familyos.ui.screens.RelationshipsScreenHost(
                  viewModel = viewModel,
                  onOpenDialog = { req -> relationshipDialogRequest = req },
                  onBack = { viewModel.closeSubScreen() }
                )
              }

              activeSubScreen == SubScreen.PRINT_CENTER -> {
                com.example.familyos.ui.screens.PrintCenterScreenHost(
                  viewModel = viewModel,
                  onBack = { viewModel.closeSubScreen() }
                )
              }

              activeSubScreen == SubScreen.CHECKLISTS -> {
                val activeMemberObj = realFamilyMembers.firstOrNull { it.id == activePersonId }
                  ?: familyMembers.firstOrNull { it.id == activePersonId }
                  ?: realFamilyMembers.firstOrNull()
                val isParentOrAdminActor = actorGovernance.isAdmin ||
                  isHouseholdCreator ||
                  activeMemberObj?.role?.contains("Parent", ignoreCase = true) == true ||
                  activeMemberObj?.role?.contains("Admin", ignoreCase = true) == true
                com.example.familyos.ui.screens.ChecklistHubScreenHost(
                  viewModel = viewModel,
                  familyMembers = realFamilyMembers.ifEmpty { familyMembers },
                  activeMember = activeMemberObj,
                  activeUserUid = signedInUid.orEmpty(),
                  isParentOrAdmin = isParentOrAdminActor,
                  onBack = { viewModel.closeSubScreen() }
                )
              }

              activeSubScreen == SubScreen.GOALS_PROJECTS -> {
                val activeMemberObj = realFamilyMembers.firstOrNull { it.id == activePersonId }
                  ?: familyMembers.firstOrNull { it.id == activePersonId }
                  ?: realFamilyMembers.firstOrNull()
                com.example.familyos.ui.screens.GoalsProjectsHubScreenHost(
                  viewModel = viewModel,
                  familyMembers = realFamilyMembers.ifEmpty { familyMembers },
                  activeMember = activeMemberObj,
                  activeUserUid = signedInUid.orEmpty(),
                  currencySymbol = foodBudget.currencySymbol.ifBlank { appSettings.currencySymbol }.ifBlank { "$" },
                  onBack = { viewModel.closeSubScreen() }
                )
              }

              activeSubScreen == SubScreen.ROUTINES -> {
                val activeMemberObj = realFamilyMembers.firstOrNull { it.id == activePersonId }
                  ?: familyMembers.firstOrNull { it.id == activePersonId }
                  ?: realFamilyMembers.firstOrNull()
                val isParentOrAdminActor = actorGovernance.isAdmin ||
                  activeMemberObj?.role?.contains("Parent", ignoreCase = true) == true ||
                  activeMemberObj?.role?.contains("Admin", ignoreCase = true) == true
                com.example.familyos.ui.screens.RoutinesHubScreenHost(
                  viewModel = viewModel,
                  familyMembers = realFamilyMembers.ifEmpty { familyMembers },
                  activeMember = activeMemberObj,
                  activeUserUid = signedInUid.orEmpty(),
                  isParentOrAdmin = isParentOrAdminActor,
                  onBack = { viewModel.closeSubScreen() }
                )
              }

              activeSubScreen == SubScreen.FINANCE -> {
                com.example.familyos.ui.screens.FinanceHubScreenHost(
                  viewModel = viewModel,
                  familyMembers = realFamilyMembers.ifEmpty { familyMembers },
                  onOpenFoodBudget = { viewModel.openSubScreen(SubScreen.BUDGET) },
                  onBack = { viewModel.closeSubScreen() }
                )
              }

              activeSubScreen == SubScreen.EMERGENCY_READINESS -> {
                com.example.familyos.ui.FamilyOSEmergencyHost(
                  viewModel = viewModel,
                  familyMembers = realFamilyMembers.ifEmpty { familyMembers },
                  onOpenChecklistsHub = navChecklists,
                  onOpenShoppingList = navShopping,
                  onOpenPrintCenter = navPrintCenter,
                  onBack = { viewModel.closeSubScreen() }
                )
              }

              activeSubScreen == SubScreen.ROLES_AND_PARENTING -> {
                com.example.familyos.ui.FamilyOSRolesParentingHost(
                  viewModel = viewModel,
                  familyMembers = realFamilyMembers.ifEmpty { familyMembers },
                  onOpenChecklistsHub = navChecklists,
                  onOpenFinanceHub = navFinance,
                  onBack = { viewModel.closeSubScreen() }
                )
              }

              activeSubScreen == SubScreen.HEALTH_MEDICINE -> {
                com.example.familyos.ui.FamilyOSHealthMedicineHost(
                  viewModel = viewModel,
                  familyMembers = realFamilyMembers.ifEmpty { familyMembers },
                  onOpenRoutinesHub = navRoutines,
                  onOpenShoppingList = navShopping,
                  onBack = { viewModel.closeSubScreen() }
                )
              }

              activeSubScreen == SubScreen.LAPTOP_DESKTOP_HUB -> {
                com.example.familyos.ui.FamilyOSLaptopHubHost(
                  viewModel = viewModel,
                  onOpenCommandPalette = { showCommandPalette = true },
                  onOpenKeyboardShortcuts = { showKeyboardShortcutsDialog = true },
                  onOpenPrintCenter = navPrintCenter,
                  onOpenSyncCenter = navSyncCenter,
                  onBack = { viewModel.closeSubScreen() }
                )
              }

              activeSubScreen == SubScreen.FAMILY_GUIDE -> {
                com.example.familyos.guide.ui.FamilyCompassScreenHost(
                  viewModel = viewModel,
                  onBack = { viewModel.closeSubScreen() }
                )
              }

              activeSubScreen == SubScreen.HOME_MAINTENANCE -> {
                com.example.familyos.ui.screens.HomeMaintenanceScreen(
                  tasks = maintenanceTasks,
                  serviceLogs = maintenanceServiceLogs,
                  members = realFamilyMembers,
                  currencySymbol = appSettings.currencySymbol,
                  onSaveTask = { viewModel.saveMaintenanceTask(it) },
                  onToggleTaskComplete = { viewModel.toggleMaintenanceTaskComplete(it) },
                  onDeleteTask = { viewModel.deleteMaintenanceTask(it) },
                  onSaveServiceLog = { viewModel.saveMaintenanceServiceLog(it) },
                  onDeleteServiceLog = { viewModel.deleteMaintenanceServiceLog(it) },
                  onOpenShopping = {
                    viewModel.closeSubScreen()
                    kitchenSubTab = 1
                    viewModel.enterSpace(SpaceWorkspace.KITCHEN, 3)
                  },
                  onBack = { viewModel.closeSubScreen() },
                  onQuickPrint = {
                    viewModel.openQuickPrint(
                      title = "Home Maintenance Checklist",
                      sheets = listOf(
                        com.example.familyos.model.PrintableSheetType.HOME_MAINTENANCE_CHECKLIST
                      )
                    )
                  }
                )
              }

              activeSubScreen == SubScreen.OUTFIT_PLANNER -> {
                com.example.familyos.ui.screens.OutfitPlannerScreen(
                  outfitPlans = outfitPlans,
                  wardrobeItems = wardrobeItems,
                  members = realFamilyMembers,
                  onSaveOutfitPlan = { viewModel.saveOutfitPlan(it) },
                  onMarkOutfitWorn = { viewModel.markOutfitWorn(it) },
                  onDeleteOutfitPlan = { viewModel.deleteOutfitPlan(it) },
                  onOpenWardrobe = {
                    viewModel.closeSubScreen()
                    viewModel.enterSpace(SpaceWorkspace.WARDROBE, 0)
                  },
                  onOpenCanvasStudio = {
                    viewModel.closeSubScreen()
                    viewModel.enterSpace(SpaceWorkspace.WARDROBE, 1)
                  },
                  onBack = { viewModel.closeSubScreen() },
                  onQuickPrint = {
                    viewModel.openQuickPrint(
                      title = "Weekly Outfits & Capsule List",
                      sheets = listOf(
                        com.example.familyos.model.PrintableSheetType.WARDROBE_OUTFITS_CAPSULE
                      )
                    )
                  }
                )
              }

              activeSubScreen == SubScreen.SYNC_CENTER -> {
                SyncCenterScreen(
                  diagnostics = syncDiagnostics,
                  queueItems = syncQueueItems,
                  activityFeed = householdActivityFeed,
                  onSyncNow = { viewModel.flushSyncQueueNow() },
                  onRetryFailed = { viewModel.retryFailedSyncOperations() },
                  onForceFullResync = { viewModel.forceFullCloudResync() },
                  onClearQueueHistory = { viewModel.clearSyncQueueHistory() },
                  onToggleHouseholdAlerts = { enabled -> viewModel.setHouseholdUpdateAlertsEnabled(enabled) },
                  onOpenDeepLink = { uri -> viewModel.handleScannedQrPayload(uri) },
                  onOpenSignIn = { viewModel.openSignInScreen() },
                  onBack = { viewModel.closeSubScreen() },
                  isAdmin = actorGovernance.isAdmin,
                  isClearingActivityLog = isClearingActivityLog,
                  onClearActivityLog = { viewModel.clearHouseholdActivityLog() },
                  databaseHealth = databaseHealthReport,
                  isRepairingDatabase = isRepairingDatabase,
                  lastRepairSummary = lastDatabaseRepairSummary,
                  onScanDatabaseHealth = { viewModel.refreshDatabaseHealth(showToast = true) },
                  onRepairDatabaseIntegrity = { viewModel.runDatabaseHealthScanAndRepair() },
                  onReplayStuckSyncOps = { viewModel.resetAndReplayStuckSyncOps() },
                  onOpenHouseholdAdmin = { viewModel.openSubScreen(SubScreen.FAMILY_PROFILES) },
                  onOpenFamilyAppShare = { viewModel.openSubScreen(SubScreen.LAPTOP_DESKTOP_HUB) }
                )
              }

              activeSubScreen == SubScreen.SPACE_WISHLIST -> {
                if (!actorGovernance.canView(GovernanceSpace.WISHLISTS)) {
                  SpaceAccessRestrictedNotice(
                    spaceTitle = GovernanceSpace.WISHLISTS.displayName,
                    roleBadgeLabel = actorGovernance.roleBadgeLabel
                  )
                } else {
                  val liveSummary = when (activeSpace) {
                    SpaceWorkspace.KITCHEN ->
                      "${inventory.size} pantry items • ${recipes.size} recipes • ${plannedMeals.size} planned meals"
                    SpaceWorkspace.CHORES ->
                      "${activeChores.size} active chores • ${choreSupplies.size} cleaning supplies"
                    SpaceWorkspace.WARDROBE ->
                      "${wardrobeItems.size} garments • ${outfitPlans.size} outfits • ${wardrobeCapsules.size} capsules"
                    SpaceWorkspace.BODY_CARE ->
                      "${bodyCareRoutines.size} routines • ${bodyCareProducts.size} shelf products"
                    SpaceWorkspace.LIBRARY_GROWTH ->
                      "${libraryGrowthMetrics.totalBooksCount} books • ${libraryGrowthMetrics.totalStudyAreasCount} study areas • ${libraryGrowthMetrics.activeGrowthGoalsCount} growth goals"
                    SpaceWorkspace.FINANCE ->
                      "${financeHouseholdAlerts.size} active alert(s) • $pendingHomeBankTransfersCount pending Home Bank approval(s)"
                  }
                  com.example.familyos.ui.screens.SpaceWishlistScreen(
                    space = activeSpace,
                    wishlistItems = wishlistItems,
                    aiState = spaceWishlistAiStates[activeSpace]
                      ?: com.example.familyos.model.SpaceWishlistAiState.Idle,
                    currencySymbol = appSettings.currencySymbol,
                    currentUserUid = signedInUid.orEmpty(),
                    activeMemberName = activePersonName,
                    liveSpaceSummaryText = liveSummary,
                    onRunAiAudit = { pillars, customFocus ->
                      viewModel.runAiWishlistAudit(activeSpace, pillars, customFocus)
                    },
                    onSaveAiSuggestion = { suggestion, isPrivate ->
                      viewModel.saveAiWishlistSuggestion(suggestion, isPrivate)
                    },
                    onDismissAiSuggestion = { suggestionId ->
                      viewModel.dismissAiWishlistSuggestion(activeSpace, suggestionId)
                    },
                    onSaveWishlistItem = { item ->
                      viewModel.saveWishlistItem(item)
                    },
                    onTogglePurchased = { item ->
                      viewModel.toggleWishlistItemPurchased(item)
                    },
                    onDeleteWishlistItem = { itemId ->
                      viewModel.deleteWishlistItem(itemId)
                    },
                    actorGovernance = actorGovernance,
                    onBack = { viewModel.closeSubScreen() },
                    onTrackInFinance = { viewModel.trackSpaceWishlistInFinance(it) },
                    onOpenFinanceBuyVsSave = {
                      viewModel.openFinanceHub(com.example.familyos.ui.delegates.FinanceHubTab.GOALS)
                    }
                  )
                }
              }

              // First-class Finance & Home Bank Space (5 grouped tabs with inner sub-switches)
              activeSpace == SpaceWorkspace.FINANCE -> {
                if (!actorGovernance.canView(GovernanceSpace.FINANCE)) {
                  SpaceAccessRestrictedNotice(
                    spaceTitle = GovernanceSpace.FINANCE.displayName,
                    roleBadgeLabel = actorGovernance.roleBadgeLabel
                  )
                } else {
                  com.example.familyos.ui.screens.FinanceHubScreenHost(
                    viewModel = viewModel,
                    familyMembers = realFamilyMembers.ifEmpty { familyMembers },
                    onOpenFoodBudget = { viewModel.openSubScreen(SubScreen.BUDGET) },
                    onBack = { viewModel.enterSpace(SpaceWorkspace.KITCHEN, 0) }
                  )
                }
              }

              // Dedicated AI Suggestive Wishlist Tab (index 4) inside each non-Finance space
              currentTab == 4 -> {
                if (!actorGovernance.canView(GovernanceSpace.WISHLISTS)) {
                  SpaceAccessRestrictedNotice(
                    spaceTitle = GovernanceSpace.WISHLISTS.displayName,
                    roleBadgeLabel = actorGovernance.roleBadgeLabel
                  )
                } else {
                val liveSummary = when (activeSpace) {
                  SpaceWorkspace.KITCHEN ->
                    "${inventory.size} pantry items • ${recipes.size} recipes • ${plannedMeals.size} planned meals"
                  SpaceWorkspace.CHORES ->
                    "${activeChores.size} active chores • ${choreSupplies.size} cleaning supplies"
                  SpaceWorkspace.WARDROBE ->
                    "${wardrobeItems.size} garments • ${outfitPlans.size} outfits • ${wardrobeCapsules.size} capsules"
                  SpaceWorkspace.BODY_CARE ->
                    "${bodyCareRoutines.size} routines • ${bodyCareProducts.size} shelf products"
                  SpaceWorkspace.LIBRARY_GROWTH ->
                    "${libraryGrowthMetrics.totalBooksCount} books • ${libraryGrowthMetrics.totalStudyAreasCount} study areas • ${libraryGrowthMetrics.activeGrowthGoalsCount} growth goals"
                  SpaceWorkspace.FINANCE ->
                    "${financeHouseholdAlerts.size} active alert(s) • $pendingHomeBankTransfersCount pending Home Bank approval(s)"
                }
                com.example.familyos.ui.screens.SpaceWishlistScreen(
                  space = activeSpace,
                  wishlistItems = wishlistItems,
                  aiState = spaceWishlistAiStates[activeSpace]
                    ?: com.example.familyos.model.SpaceWishlistAiState.Idle,
                  currencySymbol = appSettings.currencySymbol,
                  currentUserUid = signedInUid.orEmpty(),
                  activeMemberName = activePersonName,
                  liveSpaceSummaryText = liveSummary,
                  onRunAiAudit = { pillars, customFocus ->
                    viewModel.runAiWishlistAudit(activeSpace, pillars, customFocus)
                  },
                  onSaveAiSuggestion = { suggestion, isPrivate ->
                    viewModel.saveAiWishlistSuggestion(suggestion, isPrivate)
                  },
                  onDismissAiSuggestion = { suggestionId ->
                    viewModel.dismissAiWishlistSuggestion(activeSpace, suggestionId)
                  },
                  onSaveWishlistItem = { item ->
                    viewModel.saveWishlistItem(item)
                  },
                  onTogglePurchased = { item ->
                    viewModel.toggleWishlistItemPurchased(item)
                  },
                  onDeleteWishlistItem = { itemId ->
                    viewModel.deleteWishlistItem(itemId)
                  },
                  actorGovernance = actorGovernance,
                  onTrackInFinance = { viewModel.trackSpaceWishlistInFinance(it) },
                  onOpenFinanceBuyVsSave = {
                    viewModel.openFinanceHub(com.example.familyos.ui.delegates.FinanceHubTab.GOALS)
                  }
                )
                }
              }

              // Focused Space Routing across Kitchen, Chores, Wardrobe & Body Care
              activeSpace == SpaceWorkspace.KITCHEN && !actorGovernance.canView(GovernanceSpace.KITCHEN) -> {
                SpaceAccessRestrictedNotice(
                  spaceTitle = GovernanceSpace.KITCHEN.displayName,
                  roleBadgeLabel = actorGovernance.roleBadgeLabel
                )
              }

              activeSpace == SpaceWorkspace.KITCHEN && currentTab == 0 -> {
                FamilyOSDashboardHost(
                  viewModel = viewModel,
                  todayDate = selectedDate,
                  plannedMeals = plannedMeals,
                  recipes = recipes,
                  inventory = inventory,
                  groceryItems = groceryItems,
                  familyMembers = realFamilyMembers,
                  foodBudget = foodBudget,
                  householdName = householdName,
                  activePersonName = activePersonName,
                  chores = activeChores,
                  choreLogs = choreLogs,
                  activePerson = activePerson,
                  actorGovernance = actorGovernance,
                  permissionsPolicy = permissionsPolicy,
                  syncDiagnostics = syncDiagnostics,
                  pendingJoinRequestsCount = pendingJoinRequests.size,
                  wardrobeItemCount = wardrobeItems.size,
                  wardrobeWashCount = wardrobeWashCount,
                  bodyCareRoutineCount = bodyCareRoutines.size,
                  bodyCareRefillCount = bodyCareRefillCount,
                  openWishlistCount = wishlistItems.count { !it.purchased },
                  maintenanceTasks = maintenanceTasks,
                  householdNotes = householdNotes,
                  calendarEvents = calendarEvents,
                  recentActivities = householdActivityFeed,
                  isClearingActivityLog = isClearingActivityLog,
                  extractionState = importExtractionState,
                  upcomingRelationshipDates = upcomingRelationshipDates,
                  overdueRelationshipCheckIns = overdueRelationshipCheckIns,
                  relationshipPeople = relationshipPeople,
                  externalContacts = externalContacts,
                  libraryGrowthMetrics = libraryGrowthMetrics,
                  onOpenUnitConverter = { showGlobalUnitConverterDialog = true },
                  onOpenInventory = navInventory,
                  onOpenShopping = navShopping,
                  onOpenWardrobe = navWardrobe,
                  onOpenBodyCare = navBodyCare,
                  onOpenLibraryGrowth = navLibraryGrowth,
                  onOpenWishlists = navWishlist,
                  onOpenHouseholdAdmin = navFamilyAdmin,
                  onOpenSyncCenter = navSyncCenter,
                  onOpenRelationshipCareComposer = openCareComposerForDate,
                  onOpenRelationshipGiftSheet = openGiftSheetForDate,
                  onOpenRelationshipDialog = { req -> relationshipDialogRequest = req }
                )
              }

              activeSpace == SpaceWorkspace.KITCHEN && currentTab == 1 -> {
                MealCalendarScreen(
                  selectedDate = selectedDate,
                  plannedMeals = plannedMeals,
                  recipes = recipes,
                  familyMembers = realFamilyMembers,
                  onSelectDate = { viewModel.setSelectedDate(it) },
                  onSaveMeal = { viewModel.savePlannedMeal(it) },
                  onDeleteMeal = { viewModel.deletePlannedMeal(it) },
                  onSwapMeals = { a, b -> viewModel.swapMeals(a, b) },
                  onStartCooking = { rec, meal -> viewModel.startCooking(rec, meal) },
                  onSelectRecipeDetail = { rec ->
                    viewModel.openRecipeInCookbook(rec)
                  },
                  onOpenCookbook = {
                    viewModel.openCookbookTab()
                  },
                  onSaveRecipe = { rec -> viewModel.saveRecipe(rec) },
                  onOpenRemindersHub = { viewModel.openSubScreen(SubScreen.REMINDERS_CALENDAR) },
                  onOpenShoppingList = navShopping,
                  onShowBanner = { msg -> viewModel.showBanner(msg) },
                  calendarEvents = calendarEvents,
                  actorGovernance = actorGovernance
                )
              }

              activeSpace == SpaceWorkspace.KITCHEN && currentTab == 2 -> {
                RecipeLibraryScreen(
                  recipes = recipes,
                  familyMembers = realFamilyMembers,
                  inventoryItems = inventory,
                  defaultCardStyle = appSettings.defaultCardStyle,
                  searchQuery = recipeSearchQuery,
                  selectedCategory = selectedRecipeCategory,
                  onSearchChange = { viewModel.setRecipeSearchQuery(it) },
                  onCategorySelect = { viewModel.setRecipeCategory(it) },
                  onRecipeClick = { rec ->
                    viewModel.selectRecipe(rec)
                    viewModel.openSubScreen(SubScreen.RECIPE_DETAIL)
                  },
                  onStartCooking = { rec -> viewModel.startCooking(rec, null) },
                  onToggleFavorite = { viewModel.toggleFavorite(it) },
                  onOpenNewRecipe = { showAddRecipeDialog = true },
                  onSaveRecipe = { rec -> viewModel.saveRecipe(rec) },
                  onScanQrPayload = { payload -> viewModel.handleScannedQrPayload(payload) },
                  actorGovernance = actorGovernance,
                  extractionState = importExtractionState,
                  onExtractPdfUri = { pdfUri -> viewModel.extractRecipesFromPdfUri(pdfUri) },
                  onImportSamsungFood = { rawInput -> viewModel.importFromSamsungFoodInput(rawInput) },
                  onRetryExtraction = { viewModel.retryLastImportExtraction() },
                  onClearExtractionState = { viewModel.clearImportExtractionState() },
                  onSaveMultipleRecipes = { extractedList -> viewModel.saveAllExtractedRecipes(extractedList) }
                )
              }

              activeSpace == SpaceWorkspace.KITCHEN && currentTab == 3 -> {
                Column(
                  modifier = Modifier.fillMaxSize()
                ) {
                  // Calm Sanctuary Segmented Pill Switcher (Pantry | Shopping List)
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Row(
                      modifier = Modifier
                        .responsiveScreenContainer()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        .padding(4.dp),
                      horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                      val pantrySelected = kitchenSubTab == 0
                      val shoppingSelected = kitchenSubTab == 1
                      Box(
                        modifier = Modifier
                          .weight(1f)
                          .clip(RoundedCornerShape(12.dp))
                          .background(
                            if (pantrySelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                          )
                          .clickable { kitchenSubTab = 0 }
                          .padding(horizontal = 8.dp, vertical = 10.dp)
                          .testTag("tab_kitchen_inventory"),
                        contentAlignment = Alignment.Center
                      ) {
                        Text(
                          text = "Pantry (${inventory.size})",
                          style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (pantrySelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (pantrySelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                          ),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                      }
                      Box(
                        modifier = Modifier
                          .weight(1f)
                          .clip(RoundedCornerShape(12.dp))
                          .background(
                            if (shoppingSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                          )
                          .clickable { kitchenSubTab = 1 }
                          .padding(horizontal = 8.dp, vertical = 10.dp)
                          .testTag("tab_kitchen_grocery"),
                        contentAlignment = Alignment.Center
                      ) {
                        Text(
                          text = if (responsiveMetrics.isCompactNarrow) "List (${groceryItems.size})" else "Shopping List (${groceryItems.size})",
                          style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (shoppingSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (shoppingSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                          ),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                      }
                    }
                  }

                  if (kitchenSubTab == 0) {
                    KitchenInventoryScreen(
                      inventory = inventory,
                      selectedLocation = selectedLocation,
                      onSelectLocation = {
                        inventoryLowStockFilterFromDrawer = false
                        viewModel.setSelectedLocation(it)
                      },
                      onSaveItem = { viewModel.saveInventoryItem(it) },
                      onDeleteItem = { viewModel.deleteInventoryItem(it) },
                      movements = movements,
                      activePersonName = activePersonName,
                      householdName = householdName,
                      initialFilterLowOrOutOnly = inventoryLowStockFilterFromDrawer,
                      onSyncLowStockToCart = {
                        viewModel.syncLowStockOnlyToGroceryList()
                        kitchenSubTab = 1
                      },
                      measurementSystem = appSettings.measurementSystem,
                      onSelectMeasurementSystem = { viewModel.setMeasurementSystem(it) },
                      onShowBanner = { msg -> viewModel.showBanner(msg) },
                      actorGovernance = actorGovernance
                    )
                  } else {
                    GroceryListScreen(
                      groceryItems = groceryItems,
                      onTogglePurchased = { viewModel.toggleGroceryPurchased(it) },
                      onDeleteItem = { viewModel.deleteGroceryItem(it) },
                      onSaveItem = { viewModel.saveGroceryItem(it) },
                      onGenerateFromPlan = { viewModel.generateGroceryListFromPlan() },
                      onCompleteTrip = { viewModel.completeShoppingTrip(false) },
                      onClearPurchased = { viewModel.clearPurchasedGroceries() },
                      onCompleteTripWithOption = { checkoutAll -> viewModel.completeShoppingTrip(checkoutAll) },
                      onMarkAllPurchased = { purchased -> viewModel.markAllGroceryItemsPurchased(purchased) },
                      familyMembers = realFamilyMembers,
                      activePersonName = activePersonName,
                      householdName = householdName,
                      initialStockFilterMode = shoppingFilterFromDrawer,
                      openPrintStudioOnStart = openShoppingPrintStudioFromDrawer,
                      onConsumedPrintStudioTrigger = { openShoppingPrintStudioFromDrawer = false },
                      onSyncLowStockOnly = { viewModel.syncLowStockOnlyToGroceryList() },
                      onAssignItemToMember = { id, m -> viewModel.assignGroceryItemToMember(id, m) },
                      onAssignAisleToMember = { cat, m -> viewModel.assignGroceryAisleToMember(cat, m) },
                      onOpenCollaborationHub = { showCollaborationHubDialog = true },
                      measurementSystem = appSettings.measurementSystem,
                      onSelectMeasurementSystem = { viewModel.setMeasurementSystem(it) },
                      onShowBanner = { msg -> viewModel.showBanner(msg) },
                      actorGovernance = actorGovernance
                    )
                  }
                }
              }

              activeSpace == SpaceWorkspace.CHORES -> {
                if (!actorGovernance.canView(GovernanceSpace.CHORES)) {
                  SpaceAccessRestrictedNotice(
                    spaceTitle = GovernanceSpace.CHORES.displayName,
                    roleBadgeLabel = actorGovernance.roleBadgeLabel
                  )
                } else {
                ChoresScreen(
                  chores = activeChores,
                  rewards = choreRewards,
                  logs = choreLogs,
                  familyMembers = realFamilyMembers,
                  activePerson = activePerson,
                  activePersonName = activePersonName,
                  isParentOrCreator = isActorParentOrCreator,
                  todayDate = selectedDate,
                  autoGenerateMealChores = autoGenerateMealChoresEnabled,
                  onToggleAutoMealChores = { viewModel.setAutoGenerateMealChoresEnabled(it) },
                  onSyncMealChoresNow = { viewModel.syncMealLinkedChoresNow(silent = false) },
                  onSaveChore = { viewModel.saveChore(it) },
                  onDeleteChore = { viewModel.deleteChore(it) },
                  onCompleteOrSubmitChore = { viewModel.completeOrSubmitChore(it) },
                  onApproveChore = { viewModel.approveChore(it) },
                  onRejectChore = { chore, note -> viewModel.rejectChore(chore, note) },
                  onRotateChoreNow = { viewModel.rotateChoreNow(it) },
                  onClaimOpenChore = { viewModel.claimOpenChore(it) },
                  onSaveReward = { viewModel.saveChoreReward(it) },
                  onDeleteReward = { viewModel.deleteChoreReward(it) },
                  onRedeemReward = { viewModel.redeemChoreReward(it) },
                  onPrintWeeklyChoreChart = { stats ->
                    FamilyDocumentPrinter.printWeeklyChoreChartPdf(
                      context = context,
                      householdName = householdName,
                      anchorDate = selectedDate,
                      chores = activeChores,
                      familyMembers = realFamilyMembers,
                      memberStats = stats,
                      supplies = choreSupplies
                    )
                    viewModel.showBanner("Opening Portrait A4 Weekly Family Chore Chart PDF...")
                  },
                  supplies = choreSupplies,
                  onToggleChecklistStep = { chore, stepId ->
                    viewModel.toggleChoreChecklistStep(chore, stepId)
                  },
                  onCompleteOrSubmitChoreWithProof = { chore, beforeUri, afterUri, lowSupplyIds ->
                    viewModel.completeOrSubmitChore(
                      chore = chore,
                      beforePhotoUri = beforeUri,
                      afterPhotoUri = afterUri,
                      lowSupplyIds = lowSupplyIds
                    )
                  },
                  onSaveSupply = { viewModel.saveChoreSupply(it) },
                  onDeleteSupply = { viewModel.deleteChoreSupply(it) },
                  onCycleSupplyStock = { viewModel.cycleChoreSupplyStock(it) },
                  onAdjustSupplyQuantity = { supply, delta -> viewModel.adjustChoreSupplyQuantity(supply, delta) },
                  onPushSupplyToShopping = { viewModel.pushChoreSupplyToShopping(it) },
                  onPushAllLowSuppliesToShopping = { viewModel.pushAllLowChoreSuppliesToShopping() },
                  onOpenShoppingList = {
                    kitchenSubTab = 1
                    viewModel.enterSpace(SpaceWorkspace.KITCHEN, 3)
                  },
                  householdName = householdName,
                  movements = movements,
                  externalSubTab = currentTab,
                  onSubTabChanged = { viewModel.setTab(it) },
                  defaultRequiresApproval = appSettings.defaultChoresRequireApproval,
                  openAddChoreTrigger = openAddChoreFromDrawer,
                  onConsumedOpenAddChoreTrigger = { openAddChoreFromDrawer = false },
                  deletedChores = deletedChores,
                  undoToastState = choreUndoToast,
                  onRestoreChore = { viewModel.restoreDeletedChore(it) },
                  onRestoreAllChores = { viewModel.restoreAllDeletedChores() },
                  onPermanentlyDeleteChore = { viewModel.permanentlyDeleteChore(it) },
                  onEmptyChoreTrash = { viewModel.emptyDeletedChoresTrash() },
                  onUndoChoreCompletion = { viewModel.undoChoreCompletion(it) },
                  onExecuteUndoToast = { viewModel.executeChoreUndoToast() },
                  onDismissUndoToast = { viewModel.dismissChoreUndoToast() },
                  actorGovernance = actorGovernance,
                  onOpenHomeBank = {
                    viewModel.openFinanceHub(com.example.familyos.ui.delegates.FinanceHubTab.HOME_BANK)
                  },
                  pendingHomeBankTransfersCount = pendingHomeBankTransfersCount
                )
                }
              }

              activeSpace == SpaceWorkspace.WARDROBE -> {
                if (!actorGovernance.canView(GovernanceSpace.WARDROBE)) {
                  SpaceAccessRestrictedNotice(
                    spaceTitle = GovernanceSpace.WARDROBE.displayName,
                    roleBadgeLabel = actorGovernance.roleBadgeLabel
                  )
                } else {
                WardrobeScreen(
                  items = wardrobeItems,
                  outfits = outfitPlans,
                  capsules = wardrobeCapsules,
                  familyMembers = realFamilyMembers,
                  activePerson = activePerson,
                  activePersonName = activePersonName,
                  todayDate = selectedDate,
                  onSaveItem = { viewModel.saveWardrobeItem(it) },
                  onDeleteItem = { viewModel.deleteWardrobeItem(it) },
                  onToggleFavorite = { viewModel.toggleWardrobeItemFavorite(it) },
                  onTogglePrivacy = { viewModel.toggleWardrobeItemPrivacy(it) },
                  onResetWashItemsToClean = { viewModel.resetWashItemsToClean(it) },
                  onSendWashLoadToChores = { viewModel.sendWashLoadToChores(it) },
                  onSaveOutfit = { viewModel.saveOutfitPlan(it) },
                  onDeleteOutfit = { viewModel.deleteOutfitPlan(it) },
                  onMarkOutfitWorn = { viewModel.markOutfitWorn(it) },
                  onSaveCapsule = { viewModel.saveWardrobeCapsule(it) },
                  onDeleteCapsule = { viewModel.deleteWardrobeCapsule(it) },
                  onToggleCapsuleItemPacked = { cap, itemId -> viewModel.toggleCapsuleItemPacked(cap, itemId) },
                  onToggleCapsuleChecklistEntry = { cap, entry -> viewModel.toggleCapsuleChecklistEntry(cap, entry) },
                  onOpenChoresSpace = { viewModel.enterSpace(SpaceWorkspace.CHORES, 0) },
                  onPushItemToShopping = { viewModel.pushWardrobeItemToShopping(it) },
                  onPushSeasonalEssentialToShopping = { season, req ->
                    viewModel.pushMissingSeasonalEssentialToShopping(season, req)
                  },
                  householdName = householdName,
                  movements = movements,
                  externalSubTab = currentTab,
                  onSubTabChanged = { viewModel.setTab(it) },
                  defaultMaxWearsBeforeWash = appSettings.defaultMaxWearsBeforeWash,
                  defaultIsPrivate = appSettings.wardrobeDefaultPrivate,
                  openAddGarmentTrigger = openAddGarmentFromDrawer,
                  onConsumedOpenAddGarmentTrigger = { openAddGarmentFromDrawer = false },
                  actorGovernance = actorGovernance,
                  onOpenOutfitPlanner = { viewModel.openSubScreen(SubScreen.OUTFIT_PLANNER) },
                  onQuickPrint = {
                    viewModel.openQuickPrint(
                      title = "Wardrobe Outfits & Capsule List",
                      sheets = listOf(
                        com.example.familyos.model.PrintableSheetType.WARDROBE_OUTFITS_CAPSULE
                      )
                    )
                  }
                )
                }
              }

              activeSpace == SpaceWorkspace.BODY_CARE -> {
                if (!actorGovernance.canView(GovernanceSpace.BODY_CARE)) {
                  SpaceAccessRestrictedNotice(
                    spaceTitle = GovernanceSpace.BODY_CARE.displayName,
                    roleBadgeLabel = actorGovernance.roleBadgeLabel
                  )
                } else {
                BodyCareScreen(
                  routines = bodyCareRoutines,
                  products = bodyCareProducts,
                  logs = bodyCareLogs,
                  familyMembers = realFamilyMembers,
                  activePerson = activePerson,
                  todayDate = selectedDate,
                  onSaveRoutine = { viewModel.saveBodyCareRoutine(it) },
                  onDeleteRoutine = { viewModel.deleteBodyCareRoutine(it) },
                  onCompleteRoutine = { viewModel.completeBodyCareRoutine(it) },
                  onSaveProduct = { viewModel.saveBodyCareProduct(it) },
                  onDeleteProduct = { viewModel.deleteBodyCareProduct(it) },
                  onAdjustStockLevel = { prod, level -> viewModel.adjustProductStockLevel(prod, level) },
                  onMarkRestocked = { viewModel.markProductRestocked(it) },
                  onAddRefillToShopping = { viewModel.addBodyCareRefillToShopping(it) },
                  onToggleRoutineStep = { routine, stepId ->
                    viewModel.toggleBodyCareRoutineStep(routine, stepId)
                  },
                  onCompleteRoutineWithDiary = { routine, beforeUri, afterUri, skinFeel, diaryNotes, lowProductIds ->
                    viewModel.completeBodyCareRoutineWithDiary(
                      routine = routine,
                      beforePhotoUri = beforeUri,
                      afterPhotoUri = afterUri,
                      skinFeel = skinFeel,
                      diaryNotes = diaryNotes,
                      lowProductIds = lowProductIds
                    )
                  },
                  onPushAllDueRefillsToShopping = { viewModel.pushAllDueBodyCareRefillsToShopping() },
                  onOpenShoppingList = {
                    kitchenSubTab = 1
                    viewModel.enterSpace(SpaceWorkspace.KITCHEN, 3)
                  },
                  householdName = householdName,
                  movements = movements,
                  externalSubTab = currentTab,
                  onSubTabChanged = { viewModel.setTab(it) },
                  bodyCareExpiryWarningDays = appSettings.bodyCareExpiryWarningDays,
                  autoSuggestBodyCareRefills = appSettings.autoSuggestBodyCareRefills,
                  defaultMorningTime = reminderSettings.bodyCareDefaultMorningTime,
                  defaultEveningTime = reminderSettings.bodyCareDefaultEveningTime,
                  defaultIsPrivate = appSettings.bodyCareDefaultPrivate,
                  actorGovernance = actorGovernance
                )
                }
              }

              else -> {
                FamilyOSLibraryGrowthWorkspaceHost(
                  viewModel = viewModel,
                  actorGovernance = actorGovernance,
                  selectedDate = selectedDate,
                  currentTab = currentTab,
                  realFamilyMembers = realFamilyMembers,
                  activePersonId = activePersonId
                )
              }
            }
              }
            }

            // Feedback / Alert banner overlay
            MessageBannerToast(
              message = bannerMessage,
              onDismiss = { viewModel.clearBanner() },
              modifier = Modifier.padding(top = 8.dp)
            )

            com.example.familyos.ui.FamilyOSWorkspaceOverlays(
              viewModel = viewModel,
              context = context,
              realFamilyMembers = realFamilyMembers,
              activePerson = activePerson,
              activePersonName = activePersonName,
              isHouseholdCreator = isHouseholdCreator,
              creatorRestrictionReason = creatorRestrictionReason,
              canCreateAdminLocalAccount = canCreateAdminLocalAccount,
              showAddRecipeDialog = showAddRecipeDialog,
              onDismissAddRecipeDialog = { showAddRecipeDialog = false },
              showUniversalImporterFromDrawer = showUniversalImporterFromDrawer,
              importerInitialTabFromDrawer = importerTabFromDrawer,
              onDismissUniversalImporterFromDrawer = { showUniversalImporterFromDrawer = false },
              printQrRecipeFromImporter = printQrRecipeFromImporter,
              onSetPrintQrRecipeFromImporter = { printQrRecipeFromImporter = it },
              showCollaborationHubDialog = showCollaborationHubDialog,
              onOpenCollaborationHubDialog = { showCollaborationHubDialog = true },
              onDismissCollaborationHubDialog = { showCollaborationHubDialog = false },
              showAdminPermissionsDialog = showAdminPermissionsDialog,
              permissionsDialogPreselectedMemberId = permissionsDialogPreselectedMemberId,
              onOpenAdminPermissionsDialog = { targetMemberId ->
                permissionsDialogPreselectedMemberId = targetMemberId
                showAdminPermissionsDialog = true
              },
              onDismissAdminPermissionsDialog = { showAdminPermissionsDialog = false },
              showAdminResetDataDialog = showAdminResetDataDialog,
              onOpenAdminResetDataDialog = { showAdminResetDataDialog = true },
              onDismissAdminResetDataDialog = { showAdminResetDataDialog = false },
              showAdminBrandingDialog = showAdminBrandingDialog,
              onDismissAdminBrandingDialog = { showAdminBrandingDialog = false },
              showAccountSessionDialog = showAccountSessionDialog,
              onDismissAccountSessionDialog = { showAccountSessionDialog = false },
              onRequestSignOut = { showSignOutConfirmDialog = true },
              showEditHouseholdNameDialog = showEditHouseholdNameDialog,
              onDismissEditHouseholdNameDialog = { showEditHouseholdNameDialog = false },
              showGlobalUnitConverterDialog = showGlobalUnitConverterDialog,
              onDismissGlobalUnitConverterDialog = { showGlobalUnitConverterDialog = false },
              showUniversalSearchDialog = showUniversalSearchDialog,
              onDismissUniversalSearchDialog = { showUniversalSearchDialog = false },
              onSelectKitchenSubTab = { kitchenSubTab = it },
              relationshipDialogRequest = relationshipDialogRequest,
              onOpenRelationshipDialog = { req -> relationshipDialogRequest = req },
              onDismissRelationshipDialog = { relationshipDialogRequest = null }
            )

            com.example.familyos.ui.components.QuickPrintSheetHost(viewModel = viewModel)
          }
        }
        }
      }
          }
        }
        }
      }

      // Outer-level feedback toast when outside main workspace (Gateway / Waiting / Sign-In)
      if (launchStage != 5) {
        MessageBannerToast(
          message = bannerMessage,
          onDismiss = { viewModel.clearBanner() },
          modifier = Modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 8.dp)
        )
      }

      // Sign-Out Confirmation Dialog (always preserves local data automatically)
      if (showSignOutConfirmDialog) {
        SignOutConfirmationDialog(
          currentUserEmail = currentUserEmail,
          isSigningOut = isSigningOut,
          onConfirmSignOut = {
            isSigningOut = true
            scope.launch {
              GoogleHouseholdAuthManager.signOut(
                context = context,
                onBeforeSignOut = { viewModel.cancelCloudListenersBeforeSignOut() },
                onSignedOut = {
                  isSigningOut = false
                  showSignOutConfirmDialog = false
                  showCollaborationHubDialog = false
                  showAccountSessionDialog = false
                  viewModel.completeSignOutWithDataChoice(clearLocalData = false)
                }
              )
            }
          },
          onDismiss = { showSignOutConfirmDialog = false }
        )
      }

      // Desktop Quick Search & Command Palette (Ctrl+K)
      if (showCommandPalette) {
        val desktopCommands = remember(
          recipes,
          checklists,
          healthMedicineSnapshot
        ) {
          buildList {
            add(
              DesktopCommandItem(
                id = "hub_dashboard",
                title = "Household Dashboard",
                subtitle = "Overview, today's schedule & quick pulse",
                category = "Hub",
                shortcutHint = "Ctrl+1",
                icon = Icons.Default.Dashboard,
                keywords = "home overview pulse",
                onExecute = {
                  viewModel.closeSubScreen()
                  viewModel.enterSpace(SpaceWorkspace.KITCHEN, 0)
                }
              )
            )
            add(
              DesktopCommandItem(
                id = "hub_kitchen",
                title = "Kitchen, Meal Planning & Groceries",
                subtitle = "Weekly meal board, cookbook, pantry & shopping",
                category = "Hub",
                shortcutHint = "Ctrl+2",
                icon = Icons.Default.RestaurantMenu,
                keywords = "meals recipes food pantry grocery",
                onExecute = {
                  viewModel.closeSubScreen()
                  viewModel.enterSpace(SpaceWorkspace.KITCHEN, 1)
                }
              )
            )
            add(
              DesktopCommandItem(
                id = "hub_shopping",
                title = "Shopping List",
                subtitle = "Jump straight to household grocery list",
                category = "Hub",
                icon = Icons.Default.ShoppingCart,
                keywords = "groceries cart store buy",
                onExecute = {
                  viewModel.closeSubScreen()
                  kitchenSubTab = 1
                  viewModel.enterSpace(SpaceWorkspace.KITCHEN, 3)
                }
              )
            )
            add(
              DesktopCommandItem(
                id = "hub_chores",
                title = "Tasks & Household Chores",
                subtitle = "Daily chores, points, rewards & supplies",
                category = "Hub",
                shortcutHint = "Ctrl+3",
                icon = Icons.Default.TaskAlt,
                keywords = "cleaning tasks points",
                onExecute = {
                  viewModel.closeSubScreen()
                  viewModel.enterSpace(SpaceWorkspace.CHORES, 0)
                }
              )
            )
            add(
              DesktopCommandItem(
                id = "hub_finance",
                title = "Finance & Home Bank",
                subtitle = "Accounts, bills, cards, cash flow & jars",
                category = "Hub",
                shortcutHint = "Ctrl+4",
                icon = Icons.Default.AccountBalanceWallet,
                keywords = "money budget bills bank",
                onExecute = { viewModel.openFinanceHub() }
              )
            )
            add(
              DesktopCommandItem(
                id = "hub_calendar",
                title = "Family Calendar & Reminders",
                subtitle = "Shared schedule, notes & notifications",
                category = "Hub",
                shortcutHint = "Ctrl+5",
                icon = Icons.Default.CalendarMonth,
                keywords = "events calendar schedule",
                onExecute = { viewModel.openSubScreen(SubScreen.REMINDERS_CALENDAR) }
              )
            )
            add(
              DesktopCommandItem(
                id = "hub_routines",
                title = "Daily Routines Hub",
                subtitle = "Morning, evening & family habit routines",
                category = "Hub",
                shortcutHint = "Ctrl+6",
                icon = Icons.Default.Schedule,
                keywords = "habits daily morning evening",
                onExecute = { viewModel.openSubScreen(SubScreen.ROUTINES) }
              )
            )
            add(
              DesktopCommandItem(
                id = "hub_health",
                title = "Health & Medicine Hub",
                subtitle = "Medications, supplements, complaints, cabinet & remedies",
                category = "Hub",
                shortcutHint = "Ctrl+7",
                icon = Icons.Default.MedicalServices,
                keywords = "medicine pills remedies symptoms wellness",
                onExecute = { viewModel.openHealthMedicineHub() }
              )
            )
            add(
              DesktopCommandItem(
                id = "hub_roles",
                title = "Roles & Parenting Hub",
                subtitle = "Household role charter, pre-birth checklist, baby budget & values",
                category = "Hub",
                shortcutHint = "Ctrl+8",
                icon = Icons.Default.FamilyRestroom,
                keywords = "roles responsibilities parenting baby values discipline",
                onExecute = { viewModel.openSubScreen(SubScreen.ROLES_AND_PARENTING) }
              )
            )
            add(
              DesktopCommandItem(
                id = "hub_safety",
                title = "Safety & Readiness Hub",
                subtitle = "Emergency hotlines, drills, go-bags & medical cards",
                category = "Hub",
                shortcutHint = "Ctrl+9",
                icon = Icons.Default.Shield,
                keywords = "emergency first aid safety",
                onExecute = { viewModel.openSubScreen(SubScreen.EMERGENCY_READINESS) }
              )
            )
            add(
              DesktopCommandItem(
                id = "hub_laptop",
                title = "Browser Web App & Supabase Hub",
                subtitle = "Instant Wi-Fi browser URL, Supabase migration, Vercel guide & CSV exports",
                category = "Web & Cloud",
                shortcutHint = "Ctrl+Shift+L",
                icon = Icons.Default.Language,
                keywords = "browser web app url vercel supabase database migration wifi server csv export",
                onExecute = { viewModel.openSubScreen(SubScreen.LAPTOP_DESKTOP_HUB) }
              )
            )
            add(
              DesktopCommandItem(
                id = "hub_print",
                title = "Print & CSV/PDF Export Center",
                subtitle = "Save multi-page PDFs, print binders & export Excel CSV tables",
                category = "Desktop",
                shortcutHint = "Ctrl+P",
                icon = Icons.Default.Print,
                keywords = "print pdf csv excel export binder",
                onExecute = { viewModel.openSubScreen(SubScreen.PRINT_CENTER) }
              )
            )
            add(
              DesktopCommandItem(
                id = "action_sync",
                title = "Refresh Firebase Cloud Sync",
                subtitle = "Sync latest changes between phone and laptop now",
                category = "Action",
                shortcutHint = "Ctrl+R",
                icon = Icons.Default.Sync,
                keywords = "cloud sync refresh",
                onExecute = {
                  viewModel.triggerSync()
                  viewModel.showBanner("Refreshing Firebase Cloud Sync...")
                }
              )
            )
            add(
              DesktopCommandItem(
                id = "action_shortcuts",
                title = "Keyboard Shortcuts Cheat Sheet",
                subtitle = "View all desktop hotkeys",
                category = "Desktop",
                shortcutHint = "Ctrl+Shift+/",
                icon = Icons.Default.Keyboard,
                keywords = "keys hotkeys shortcuts help",
                onExecute = { showKeyboardShortcutsDialog = true }
              )
            )
            add(
              DesktopCommandItem(
                id = "hub_ai",
                title = "AI Assistant Hub",
                subtitle = "Smart household chef & advisor",
                category = "Tools",
                icon = Icons.Default.AutoAwesome,
                keywords = "ai assistant gemini",
                onExecute = { viewModel.openSubScreen(SubScreen.AI_ASSISTANT) }
              )
            )
            add(
              DesktopCommandItem(
                id = "hub_settings",
                title = "Settings & Appearance",
                subtitle = "Themes, notifications & household preferences",
                category = "Tools",
                icon = Icons.Default.Settings,
                keywords = "preferences theme settings",
                onExecute = { viewModel.openSubScreen(SubScreen.SETTINGS) }
              )
            )
            recipes.take(8).forEach { recipe ->
              add(
                DesktopCommandItem(
                  id = "recipe_${recipe.id}",
                  title = recipe.title,
                  subtitle = "${recipe.category.name} • ${recipe.prepTimeMinutes}m",
                  category = "Recipe",
                  icon = Icons.Default.RestaurantMenu,
                  keywords = recipe.tags.joinToString(" "),
                  onExecute = {
                    viewModel.selectRecipe(recipe)
                    viewModel.openSubScreen(SubScreen.RECIPE_DETAIL)
                  }
                )
              )
            }
            checklists.filter { !it.archived && !it.isTemplate }.take(6).forEach { cl ->
              add(
                DesktopCommandItem(
                  id = "checklist_${cl.id}",
                  title = cl.title,
                  subtitle = "${cl.completedItemCount}/${cl.totalItemCount} complete",
                  category = "Checklist",
                  icon = Icons.Default.Checklist,
                  onExecute = { viewModel.openSubScreen(SubScreen.CHECKLISTS) }
                )
              )
            }
            healthMedicineSnapshot.schedules.take(6).forEach { sched ->
              add(
                DesktopCommandItem(
                  id = "med_${sched.id}",
                  title = sched.name,
                  subtitle = "${sched.memberName} • ${sched.dosage}",
                  category = "Medication",
                  icon = Icons.Default.Medication,
                  keywords = "${sched.purpose} ${sched.kind.displayName}",
                  onExecute = { viewModel.openHealthMedicineHub() }
                )
              )
            }
          }
        }
        DesktopCommandPaletteDialog(
          commands = desktopCommands,
          onDismiss = { showCommandPalette = false }
        )
      }

      if (showKeyboardShortcutsDialog) {
        KeyboardShortcutsCheatSheetDialog(
          onDismiss = { showKeyboardShortcutsDialog = false }
        )
      }
      }
      }
    }
  }
}

