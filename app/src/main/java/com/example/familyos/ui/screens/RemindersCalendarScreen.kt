package com.example.familyos.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upcoming
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.familyos.domain.FamilyNotificationHelper
import com.example.familyos.domain.GoogleCalendarConnector
import com.example.familyos.domain.HouseholdEmailComposerEngine
import com.example.familyos.domain.NotificationEngine
import com.example.familyos.domain.RelationshipEngine
import com.example.familyos.domain.UpcomingRelationshipDate
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.CalendarConflictWarning
import com.example.familyos.model.CalendarSyncModulePreferences
import com.example.familyos.model.CareChannel
import com.example.familyos.model.CreditCardAccount
import com.example.familyos.model.DeviceCalendarAccount
import com.example.familyos.model.DeviceNotificationPreferences
import com.example.familyos.model.EmailDraftPreview
import com.example.familyos.model.EmailRecipientPreset
import com.example.familyos.model.EmailRecipientPresetSerializer
import com.example.familyos.model.EmailTemplateType
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.RecurringExpense
import com.example.familyos.model.ScheduledFinanceReminder
import com.example.familyos.model.HouseholdActivityEvent
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.ImportedDeviceCalendarEvent
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.finance.domain.ForesightWarningItem
import com.example.familyos.model.HomeBankTransferRequest
import com.example.familyos.model.NotificationActionStatus
import com.example.familyos.model.NotificationEntityType
import com.example.familyos.model.NotificationInboxRecord
import com.example.familyos.model.NotificationSpaceKey
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.familyos.model.RelationshipMilestone
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.ReminderSettings
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.HouseholdRoutine
import com.example.familyos.ui.components.AndroidChannelsCard
import com.example.familyos.ui.components.EmailComposerHubSection
import com.example.familyos.ui.components.FamilyCalendarGlassContent
import com.example.familyos.ui.components.FinanceForesightThresholdsCard
import com.example.familyos.ui.components.NotificationHealthBannerCard
import com.example.familyos.ui.components.NotificationInboxCard
import com.example.familyos.ui.components.QuietHoursAndScopeCard
import com.example.familyos.ui.components.SanctuarySubScreenTopBar
import com.example.familyos.ui.components.TwoWayCalendarSyncSection
import com.example.familyos.ui.components.UpcomingReminderCard
import com.example.familyos.ui.components.iconForSpaceKey

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RemindersCalendarScreen(
  plannedMeals: List<PlannedMeal>,
  recipes: List<Recipe>,
  inventory: List<InventoryItem>,
  groceryItems: List<GroceryItem>,
  chores: List<HouseholdChore>,
  wardrobeItems: List<WardrobeItem>,
  bodyCareRoutines: List<BodyCareRoutine>,
  bodyCareProducts: List<BodyCareProduct>,
  familyMembers: List<FamilyMember>,
  activePersonName: String,
  bodyCareExpiryWarningDays: Int,
  reminderSettings: ReminderSettings,
  deviceNotificationPrefs: DeviceNotificationPreferences,
  notificationRecords: List<NotificationInboxRecord>,
  unreadNotificationCount: Int,
  onUpdateSettings: (ReminderSettings) -> Unit,
  onUpdateDeviceNotificationPrefs: (DeviceNotificationPreferences) -> Unit,
  onUpdateMealLeadTime: (PlannedMeal, Int) -> Unit,
  onMarkMealCalendarSynced: (PlannedMeal) -> Unit,
  onRearmAllAlarms: () -> Unit,
  onMarkNotificationRead: (String) -> Unit,
  onMarkAllNotificationsRead: () -> Unit,
  onDeleteNotificationRecord: (String) -> Unit,
  onClearReadNotifications: () -> Unit,
  onSnoozeNotificationRecord: (NotificationInboxRecord) -> Unit,
  onCompleteNotificationRecord: (NotificationInboxRecord) -> Unit,
  onSendTestNotification: (NotificationSpaceKey, Boolean) -> Unit,
  onOpenDeepLink: (String) -> Unit,
  onShowBanner: (String) -> Unit,
  onBack: () -> Unit,
  calendarEvents: List<FamilyCalendarEvent> = emptyList(),
  maintenanceTasks: List<MaintenanceTask> = emptyList(),
  recentActivities: List<HouseholdActivityEvent> = emptyList(),
  onSaveCalendarEvent: (FamilyCalendarEvent) -> Unit = {},
  onDeleteCalendarEvent: (String) -> Unit = {},
  isAdmin: Boolean = false,
  isClearingActivityLog: Boolean = false,
  onClearActivityLog: () -> Unit = {},
  relationshipPeople: List<RelationshipPerson> = emptyList(),
  relationshipMilestones: List<RelationshipMilestone> = emptyList(),
  externalContacts: List<ExternalContact> = emptyList(),
  annualGiftBudgetCents: Int = 120000,
  currencySymbol: String = "$",
  upcomingRelationshipDates: List<UpcomingRelationshipDate> = emptyList(),
  onOpenCareComposer: (UpcomingRelationshipDate, CareChannel) -> Unit = { _, _ -> },
  onOpenGiftSheet: (UpcomingRelationshipDate) -> Unit = {},
  onQuickPrint: (() -> Unit)? = null,
  foodBudget: FoodBudget = FoodBudget(),
  weeklyFoodSpendCents: Int = 0,
  annualGiftSpendCents: Int = 0,
  calendarSyncPrefs: CalendarSyncModulePreferences = CalendarSyncModulePreferences(),
  deviceCalendars: List<DeviceCalendarAccount> = emptyList(),
  importedDeviceEvents: List<ImportedDeviceCalendarEvent> = emptyList(),
  calendarConflicts: List<CalendarConflictWarning> = emptyList(),
  isCalendarSyncing: Boolean = false,
  onRefreshDeviceCalendars: () -> Unit = {},
  onUpdateCalendarSyncPrefs: (CalendarSyncModulePreferences) -> Unit = {},
  onRunTwoWayCalendarSync: () -> Unit = {},
  onImportDeviceEvent: (ImportedDeviceCalendarEvent) -> Unit = {},
  onExportIcsWindow: (Int) -> Unit = {},
  emailRecipientPresets: List<EmailRecipientPreset> = EmailRecipientPresetSerializer.defaultPresets(),
  onSaveEmailRecipientPreset: (EmailRecipientPreset) -> Unit = {},
  onBuildEmailDraft: ((EmailTemplateType) -> EmailDraftPreview)? = null,
  onSendHouseholdEmail: (
    recipientsCsv: String,
    subject: String,
    body: String,
    attachPdf: Boolean,
    pdfSheetIds: List<String>,
    useInkSaverPdf: Boolean,
    attachIcs: Boolean,
    icsWindowDays: Int
  ) -> Unit = { _, _, _, _, _, _, _, _ -> },
  householdRoutines: List<HouseholdRoutine> = emptyList(),
  financeExpenses: List<RecurringExpense> = emptyList(),
  financeCreditCards: List<CreditCardAccount> = emptyList(),
  financeReminders: List<ScheduledFinanceReminder> = emptyList(),
  pendingHomeBankTransfers: List<HomeBankTransferRequest> = emptyList(),
  foresightWarnings: List<ForesightWarningItem> = emptyList(),
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val recipesMap = remember(recipes) { recipes.associateBy { it.id } }

  // 4-tab unified hub: 0 = Calendar & Sync, 1 = Alerts & Inbox, 2 = Email, 3 = Controls & Lab
  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var calendarSubMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Timeline, 1 = Two-Way Sync & .ics
  var alertsSubMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Upcoming Queue, 1 = Inbox History
  var inboxSpaceFilter by rememberSaveable { mutableStateOf<String?>(null) }
  var inboxStatusFilter by rememberSaveable { mutableStateOf("ALL") } // ALL, UNREAD, SNOOZED, ACTIONABLE
  var upcomingSpaceFilter by rememberSaveable { mutableStateOf<String?>(null) }
  var healthRefreshTick by remember { mutableIntStateOf(0) }

  var hasCalPerm by remember {
    mutableStateOf(FamilyNotificationHelper.hasCalendarPermission(context))
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        healthRefreshTick++
        hasCalPerm = FamilyNotificationHelper.hasCalendarPermission(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  LaunchedEffect(hasCalPerm) {
    if (hasCalPerm) {
      onRefreshDeviceCalendars()
    }
  }

  val systemHealth = remember(deviceNotificationPrefs, healthRefreshTick) {
    FamilyNotificationHelper.inspectSystemHealth(context, deviceNotificationPrefs)
  }

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    healthRefreshTick++
    if (granted) {
      FamilyNotificationHelper.ensureNotificationChannels(context)
      onRearmAllAlarms()
      onShowBanner("Android notifications enabled across all household spaces.")
    } else {
      FamilyNotificationHelper.openAppNotificationSettings(context)
      onShowBanner("Open Android Settings to re-enable FamilyOS notifications.")
    }
  }

  val calendarPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) { perms ->
    val granted = (perms[Manifest.permission.READ_CALENDAR] == true) &&
      (perms[Manifest.permission.WRITE_CALENDAR] == true)
    hasCalPerm = granted
    if (granted) {
      onRefreshDeviceCalendars()
      onRunTwoWayCalendarSync()
    } else {
      onShowBanner("Calendar access declined. You can still export .ics files or quick-add events.")
    }
  }

  val requestCalendarPermission = {
    calendarPermissionLauncher.launch(
      arrayOf(
        Manifest.permission.READ_CALENDAR,
        Manifest.permission.WRITE_CALENDAR
      )
    )
  }

  val triggerUnifiedCalendarSync = {
    if (hasCalPerm) {
      onRunTwoWayCalendarSync()
    } else {
      requestCalendarPermission()
    }
  }

  val resolvedUpcomingRelationshipDates = remember(
    upcomingRelationshipDates,
    relationshipPeople,
    relationshipMilestones,
    externalContacts,
    annualGiftBudgetCents
  ) {
    if (upcomingRelationshipDates.isNotEmpty()) {
      upcomingRelationshipDates
    } else if (relationshipPeople.isNotEmpty() || relationshipMilestones.isNotEmpty() || externalContacts.isNotEmpty()) {
      RelationshipEngine.computeUpcomingDates(
        people = relationshipPeople,
        milestones = relationshipMilestones,
        windowDays = 60,
        annualGiftBudgetCents = annualGiftBudgetCents,
        externalContacts = externalContacts
      )
    } else {
      emptyList()
    }
  }

  val unifiedUpcoming = remember(
    plannedMeals,
    recipesMap,
    inventory,
    groceryItems,
    chores,
    wardrobeItems,
    bodyCareRoutines,
    bodyCareProducts,
    reminderSettings,
    deviceNotificationPrefs,
    bodyCareExpiryWarningDays,
    relationshipPeople,
    relationshipMilestones,
    externalContacts,
    annualGiftBudgetCents,
    currencySymbol,
    calendarEvents,
    maintenanceTasks,
    foodBudget,
    weeklyFoodSpendCents,
    annualGiftSpendCents,
    householdRoutines,
    financeExpenses,
    financeCreditCards,
    financeReminders,
    pendingHomeBankTransfers,
    foresightWarnings
  ) {
    NotificationEngine.buildUnifiedUpcomingQueue(
      plannedMeals = plannedMeals,
      recipesMap = recipesMap,
      inventory = inventory,
      groceryItems = groceryItems,
      chores = chores,
      wardrobeItems = wardrobeItems,
      bodyCareRoutines = bodyCareRoutines,
      bodyCareProducts = bodyCareProducts,
      reminderSettings = reminderSettings,
      devicePrefs = deviceNotificationPrefs,
      bodyCareExpiryWarningDays = bodyCareExpiryWarningDays,
      relationshipPeople = relationshipPeople,
      relationshipMilestones = relationshipMilestones,
      externalContacts = externalContacts,
      annualGiftBudgetCents = annualGiftBudgetCents,
      currencySymbol = currencySymbol,
      calendarEvents = calendarEvents,
      maintenanceTasks = maintenanceTasks,
      foodBudget = foodBudget,
      weeklyFoodSpendCents = weeklyFoodSpendCents,
      annualGiftSpendCents = annualGiftSpendCents,
      householdRoutines = householdRoutines,
      financeExpenses = financeExpenses,
      financeCreditCards = financeCreditCards,
      financeReminders = financeReminders,
      pendingHomeBankTransfers = pendingHomeBankTransfers,
      foresightWarnings = foresightWarnings
    )
  }

  val knownContactEmails = remember(relationshipPeople, externalContacts) {
    (relationshipPeople.map { it.email } + externalContacts.map { it.email })
      .map { it.trim() }
      .filter { it.contains("@") }
      .distinct()
  }

  val fallbackDraftBuilder: (EmailTemplateType) -> EmailDraftPreview = remember(
    familyMembers,
    calendarEvents,
    plannedMeals,
    recipesMap,
    groceryItems,
    inventory,
    chores,
    maintenanceTasks,
    resolvedUpcomingRelationshipDates,
    externalContacts,
    foodBudget,
    weeklyFoodSpendCents,
    annualGiftSpendCents,
    reminderSettings
  ) {
    { template ->
      HouseholdEmailComposerEngine.buildDraft(
        template = template,
        snapshot = HouseholdEmailComposerEngine.HouseholdEmailSnapshot(
          householdName = "FamilyOS Home",
          familyMembers = familyMembers,
          calendarEvents = calendarEvents,
          plannedMeals = plannedMeals,
          recipesMap = recipesMap,
          groceryItems = groceryItems,
          inventory = inventory,
          chores = chores,
          maintenanceTasks = maintenanceTasks,
          upcomingRelationships = resolvedUpcomingRelationshipDates,
          emergencyContactsSummary = externalContacts
            .filter { it.isEmergencyContact }
            .map { "${it.fullName} (${it.roleOrSpecialty.ifBlank { "Emergency" }}): ${it.phone.ifBlank { it.email }}" },
          foodBudget = foodBudget,
          weeklyFoodSpendCents = weeklyFoodSpendCents,
          annualGiftSpendCents = annualGiftSpendCents,
          reminderSettings = reminderSettings
        )
      )
    }
  }

  val filteredInbox = remember(notificationRecords, inboxSpaceFilter, inboxStatusFilter) {
    val space = inboxSpaceFilter?.let { runCatching { NotificationSpaceKey.valueOf(it) }.getOrNull() }
    notificationRecords.filter { rec ->
      val spaceOk = space == null || rec.spaceKey == space
      val statusOk = when (inboxStatusFilter) {
        "UNREAD" -> !rec.isRead
        "SNOOZED" -> rec.actionStatus == NotificationActionStatus.SNOOZED || rec.actionStatus == NotificationActionStatus.DEFERRED_QUIET_HOURS
        "ACTIONABLE" -> rec.actionStatus != NotificationActionStatus.COMPLETED_FROM_SHADE &&
          rec.entityType in setOf(
            NotificationEntityType.CHORE,
            NotificationEntityType.MEAL,
            NotificationEntityType.BODY_ROUTINE,
            NotificationEntityType.MAINTENANCE_TASK,
            NotificationEntityType.FINANCE_BILL,
            NotificationEntityType.HOME_BANK_TRANSFER,
            NotificationEntityType.FINANCE_FORESIGHT
          )
        else -> true
      }
      spaceOk && statusOk
    }
  }

  val filteredUpcoming = remember(unifiedUpcoming, upcomingSpaceFilter) {
    val space = upcomingSpaceFilter?.let { runCatching { NotificationSpaceKey.valueOf(it) }.getOrNull() }
    if (space == null) unifiedUpcoming
    else unifiedUpcoming.filter { it.spaceKey == space }
  }

  val cs = MaterialTheme.colorScheme

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.navigationBars,
    containerColor = cs.background,
    topBar = {
      SanctuarySubScreenTopBar(
        title = "Alerts, Email & Calendar",
        subtitle = "Notifications, smart emails & two-way sync",
        onBack = onBack,
        backTestTag = "calendar_back_button",
        trailingContent = {
          if (onQuickPrint != null) {
            IconButton(
              onClick = onQuickPrint,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("calendar_print_button")
            ) {
              Icon(
                imageVector = Icons.Filled.Print,
                contentDescription = "Print family calendar and care dates",
                tint = cs.primary
              )
            }
          }
        }
      )
    }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 760.dp)
      ) {
        // Unified 4-Tab Planner Hub Navigation
        PrimaryScrollableTabRow(
          selectedTabIndex = selectedTab,
          containerColor = cs.surface,
          edgePadding = 8.dp,
          modifier = Modifier.fillMaxWidth()
        ) {
          Tab(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            modifier = Modifier
              .heightIn(min = 52.dp)
              .testTag("notif_tab_calendar"),
            text = {
              BadgedBox(
                badge = {
                  if (calendarConflicts.isNotEmpty()) {
                    Badge { Text("${calendarConflicts.size}") }
                  }
                }
              ) {
                Text("Calendar & Sync", maxLines = 1)
              }
            }
          )
          Tab(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            modifier = Modifier
              .heightIn(min = 52.dp)
              .testTag("notif_tab_alerts"),
            text = {
              BadgedBox(
                badge = {
                  if (unreadNotificationCount > 0) {
                    Badge { Text("$unreadNotificationCount") }
                  }
                }
              ) {
                Text("Alerts (${unifiedUpcoming.size})", maxLines = 1)
              }
            }
          )
          Tab(
            selected = selectedTab == 2,
            onClick = { selectedTab = 2 },
            modifier = Modifier
              .heightIn(min = 52.dp)
              .testTag("notif_tab_email"),
            text = {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Email", maxLines = 1)
              }
            }
          )
          Tab(
            selected = selectedTab == 3,
            onClick = { selectedTab = 3 },
            modifier = Modifier
              .heightIn(min = 52.dp)
              .testTag("notif_tab_controls"),
            text = { Text("Controls & Lab", maxLines = 1) }
          )
        }

        when (selectedTab) {
          // TAB 0: CALENDAR & TWO-WAY SYNC
          0 -> {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              FilterChip(
                selected = calendarSubMode == 0,
                onClick = { calendarSubMode = 0 },
                label = { Text("Family Timeline") },
                leadingIcon = {
                  Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("calendar_sub_timeline")
              )
              FilterChip(
                selected = calendarSubMode == 1,
                onClick = {
                  calendarSubMode = 1
                  if (hasCalPerm) onRefreshDeviceCalendars()
                },
                label = {
                  val suffix = when {
                    calendarConflicts.isNotEmpty() -> " (${calendarConflicts.size} conflicts)"
                    importedDeviceEvents.isNotEmpty() -> " (${importedDeviceEvents.size})"
                    else -> ""
                  }
                  Text("Two-Way Sync & .ics$suffix")
                },
                leadingIcon = {
                  Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("calendar_sub_two_way_sync")
              )
            }

            if (calendarSubMode == 0) {
              FamilyCalendarGlassContent(
                calendarEvents = calendarEvents,
                plannedMeals = plannedMeals,
                recipes = recipes,
                chores = chores,
                maintenanceTasks = maintenanceTasks,
                familyMembers = familyMembers,
                recentActivities = recentActivities,
                onSaveCalendarEvent = onSaveCalendarEvent,
                onDeleteCalendarEvent = onDeleteCalendarEvent,
                onSyncAllToGoogleCalendar = triggerUnifiedCalendarSync,
                onShowBanner = onShowBanner,
                isAdmin = isAdmin,
                isClearingActivityLog = isClearingActivityLog,
                onClearActivityLog = onClearActivityLog,
                upcomingRelationshipDates = resolvedUpcomingRelationshipDates,
                currencySymbol = currencySymbol,
                onOpenCareComposer = onOpenCareComposer,
                onOpenGiftSheet = onOpenGiftSheet
              )
            } else {
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                item(key = "two_way_sync_section") {
                  TwoWayCalendarSyncSection(
                    hasCalendarPermission = hasCalPerm,
                    syncPrefs = calendarSyncPrefs,
                    deviceCalendars = deviceCalendars,
                    importedEvents = importedDeviceEvents,
                    conflicts = calendarConflicts,
                    isSyncing = isCalendarSyncing,
                    onRequestCalendarPermission = requestCalendarPermission,
                    onRefreshCalendars = onRefreshDeviceCalendars,
                    onUpdateSyncPrefs = onUpdateCalendarSyncPrefs,
                    onRunTwoWaySync = onRunTwoWayCalendarSync,
                    onImportDeviceEvent = onImportDeviceEvent,
                    onExportIcsWindow = onExportIcsWindow
                  )
                }
                item { Spacer(Modifier.height(24.dp)) }
              }
            }
          }

          // TAB 1: ALERTS & INBOX
          1 -> {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              FilterChip(
                selected = alertsSubMode == 0,
                onClick = { alertsSubMode = 0 },
                label = { Text("Upcoming Queue (${unifiedUpcoming.size})") },
                leadingIcon = {
                  Icon(Icons.Default.Upcoming, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("notif_tab_upcoming")
              )
              FilterChip(
                selected = alertsSubMode == 1,
                onClick = { alertsSubMode = 1 },
                label = {
                  Text(
                    if (unreadNotificationCount > 0) "Inbox ($unreadNotificationCount unread)"
                    else "Inbox (${notificationRecords.size})"
                  )
                },
                leadingIcon = {
                  Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("notif_tab_inbox")
              )
            }

            LazyColumn(
              modifier = Modifier
                .fillMaxSize()
                .testTag("alerts_lazy_list"),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              item(key = "alerts_health_banner") {
                NotificationHealthBannerCard(
                  health = systemHealth,
                  armedCount = unifiedUpcoming.size,
                  unreadCount = unreadNotificationCount,
                  onRequestNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !systemHealth.hasNotificationPermission) {
                      notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                      FamilyNotificationHelper.openAppNotificationSettings(context)
                    }
                  },
                  onOpenExactAlarmSettings = {
                    FamilyNotificationHelper.openExactAlarmSettings(context)
                  },
                  onOpenSystemNotifSettings = {
                    FamilyNotificationHelper.openAppNotificationSettings(context)
                  },
                  onRearmAll = {
                    onRearmAllAlarms()
                    healthRefreshTick++
                  }
                )
              }

              if (alertsSubMode == 0) {
                item(key = "upcoming_filter_bar") {
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    FilterChip(
                      selected = upcomingSpaceFilter == null,
                      onClick = { upcomingSpaceFilter = null },
                      label = { Text("All Spaces (${unifiedUpcoming.size})") },
                      modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("notif_upcoming_filter_all")
                    )
                    NotificationSpaceKey.entries.forEach { space ->
                      val count = unifiedUpcoming.count { it.spaceKey == space }
                      if (count > 0 || upcomingSpaceFilter == space.name) {
                        FilterChip(
                          selected = upcomingSpaceFilter == space.name,
                          onClick = { upcomingSpaceFilter = space.name },
                          label = { Text("${space.shortLabel} ($count)") },
                          modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("notif_upcoming_filter_${space.name.lowercase()}")
                        )
                      }
                    }
                  }
                }

                if (filteredUpcoming.isEmpty()) {
                  item(key = "upcoming_empty") {
                    Card(
                      modifier = Modifier.fillMaxWidth(),
                      shape = RoundedCornerShape(20.dp),
                      colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)
                    ) {
                      Column(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                      ) {
                        Icon(
                          imageVector = Icons.Default.Upcoming,
                          contentDescription = null,
                          tint = cs.primary,
                          modifier = Modifier.size(34.dp)
                        )
                        Text(
                          text = "No Scheduled Alerts Matching Filter",
                          style = MaterialTheme.typography.titleMedium,
                          fontWeight = FontWeight.Bold
                        )
                        Text(
                          text = if (deviceNotificationPrefs.myTasksOnlyOnDevice) {
                            "My Tasks Only is enabled for $activePersonName. Turn it off in Controls & Lab to view all household alerts."
                          } else {
                            "Enable reminder spaces in Controls & Lab or schedule events, meals, chores, maintenance, or care dates."
                          },
                          style = MaterialTheme.typography.bodySmall,
                          color = cs.onSurfaceVariant
                        )
                      }
                    }
                  }
                } else {
                  items(filteredUpcoming, key = { it.id }) { item ->
                    val matchedMeal = item.mealId?.let { id -> plannedMeals.firstOrNull { it.id == id } }
                    UpcomingReminderCard(
                      item = item,
                      onOpen = {
                        if (item.deepLinkUri.isNotBlank()) {
                          onOpenDeepLink(item.deepLinkUri)
                        }
                      },
                      onSelectMealLeadMinutes = matchedMeal?.let { meal ->
                        { mins -> onUpdateMealLeadTime(meal, mins) }
                      },
                      onSyncMealToCalendar = matchedMeal?.let { meal ->
                        {
                          val recipe = meal.recipeId?.let { recipesMap[it] }
                          val cookName = familyMembers.firstOrNull { it.id == meal.assignedMemberId }?.name
                          GoogleCalendarConnector.launchGoogleCalendarMealIntent(context, meal, recipe, cookName)
                          onMarkMealCalendarSynced(meal)
                        }
                      }
                    )
                  }
                }
              } else {
                // INBOX HISTORY
                item(key = "inbox_filter_bar") {
                  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Status / urgency quick pills
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      listOf(
                        "ALL" to "All Status",
                        "UNREAD" to "Unread ($unreadNotificationCount)",
                        "SNOOZED" to "Snoozed/Held",
                        "ACTIONABLE" to "Actionable"
                      ).forEach { (key, label) ->
                        FilterChip(
                          selected = inboxStatusFilter == key,
                          onClick = { inboxStatusFilter = key },
                          label = { Text(label) },
                          modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("notif_inbox_status_${key.lowercase()}")
                        )
                      }
                    }

                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      FilterChip(
                        selected = inboxSpaceFilter == null,
                        onClick = { inboxSpaceFilter = null },
                        label = { Text("All Spaces (${notificationRecords.size})") },
                        modifier = Modifier
                          .heightIn(min = 48.dp)
                          .testTag("notif_inbox_filter_all")
                      )
                      NotificationSpaceKey.entries.forEach { space ->
                        val count = notificationRecords.count { it.spaceKey == space }
                        if (count > 0 || inboxSpaceFilter == space.name) {
                          FilterChip(
                            selected = inboxSpaceFilter == space.name,
                            onClick = { inboxSpaceFilter = space.name },
                            label = { Text("${space.shortLabel} ($count)") },
                            modifier = Modifier
                              .heightIn(min = 48.dp)
                              .testTag("notif_inbox_filter_${space.name.lowercase()}")
                          )
                        }
                      }
                    }

                    if (notificationRecords.isNotEmpty()) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        TextButton(
                          onClick = onMarkAllNotificationsRead,
                          modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("notif_mark_all_read_button")
                        ) {
                          Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                          Spacer(Modifier.width(6.dp))
                          Text("Mark All Read")
                        }
                        TextButton(
                          onClick = onClearReadNotifications,
                          modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("notif_clear_read_button")
                        ) {
                          Text("Clear Read")
                        }
                      }
                    }
                  }
                }

                if (filteredInbox.isEmpty()) {
                  item(key = "inbox_empty") {
                    Card(
                      modifier = Modifier.fillMaxWidth(),
                      shape = RoundedCornerShape(20.dp),
                      colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)
                    ) {
                      Column(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                      ) {
                        Icon(
                          imageVector = Icons.Default.NotificationsNone,
                          contentDescription = null,
                          tint = cs.primary,
                          modifier = Modifier.size(36.dp)
                        )
                        Text(
                          text = "Your Sanctuary Inbox Is Clear",
                          style = MaterialTheme.typography.titleMedium,
                          fontWeight = FontWeight.Bold
                        )
                        Text(
                          text = "Delivered alerts, snoozed reminders, daily briefings, and Quiet Hours holds across all household spaces appear here.",
                          style = MaterialTheme.typography.bodySmall,
                          color = cs.onSurfaceVariant
                        )
                        FilledTonalButton(
                          onClick = { selectedTab = 3 },
                          modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("notif_empty_open_test_lab_button")
                        ) {
                          Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                          Spacer(Modifier.width(6.dp))
                          Text("Open Test Lab")
                        }
                      }
                    }
                  }
                } else {
                  items(filteredInbox, key = { it.id }) { record ->
                    NotificationInboxCard(
                      record = record,
                      defaultSnoozeMinutes = deviceNotificationPrefs.defaultSnoozeMinutes,
                      onMarkDone = { onCompleteNotificationRecord(record) },
                      onSnooze = { onSnoozeNotificationRecord(record) },
                      onOpen = {
                        onMarkNotificationRead(record.id)
                        onOpenDeepLink(record.deepLinkUri)
                      },
                      onDelete = { onDeleteNotificationRecord(record.id) }
                    )
                  }
                }
              }

              item { Spacer(Modifier.height(24.dp)) }
            }
          }

          // TAB 2: SMART HOUSEHOLD EMAIL COMPOSER
          2 -> {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              item(key = "email_composer_hub") {
                EmailComposerHubSection(
                  recipientPresets = emailRecipientPresets,
                  knownContactEmails = knownContactEmails,
                  onBuildDraft = onBuildEmailDraft ?: fallbackDraftBuilder,
                  onSavePreset = onSaveEmailRecipientPreset,
                  onSendEmail = onSendHouseholdEmail
                )
              }
              item { Spacer(Modifier.height(24.dp)) }
            }
          }

          // TAB 3: CONTROLS, CHANNELS & TEST LAB
          else -> {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              item(key = "controls_health_banner") {
                NotificationHealthBannerCard(
                  health = systemHealth,
                  armedCount = unifiedUpcoming.size,
                  unreadCount = unreadNotificationCount,
                  onRequestNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !systemHealth.hasNotificationPermission) {
                      notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                      FamilyNotificationHelper.openAppNotificationSettings(context)
                    }
                  },
                  onOpenExactAlarmSettings = {
                    FamilyNotificationHelper.openExactAlarmSettings(context)
                  },
                  onOpenSystemNotifSettings = {
                    FamilyNotificationHelper.openAppNotificationSettings(context)
                  },
                  onRearmAll = {
                    onRearmAllAlarms()
                    healthRefreshTick++
                  }
                )
              }

              item(key = "quiet_hours_and_scope") {
                QuietHoursAndScopeCard(
                  devicePrefs = deviceNotificationPrefs,
                  activePersonName = activePersonName,
                  onUpdatePrefs = { updated ->
                    onUpdateDeviceNotificationPrefs(updated)
                    healthRefreshTick++
                  }
                )
              }

              item(key = "finance_foresight_thresholds") {
                FinanceForesightThresholdsCard(
                  devicePrefs = deviceNotificationPrefs,
                  currencySymbol = currencySymbol,
                  onUpdatePrefs = { updated ->
                    onUpdateDeviceNotificationPrefs(updated)
                    healthRefreshTick++
                  }
                )
              }

              item(key = "household_reminder_rules") {
                HouseholdReminderTimingCard(
                  reminderSettings = reminderSettings,
                  hasCalPerm = hasCalPerm,
                  calendarEventsCount = calendarEvents.size,
                  plannedMealsCount = plannedMeals.size,
                  onUpdateSettings = onUpdateSettings,
                  onSyncAllMealsToCalendar = triggerUnifiedCalendarSync
                )
              }

              item(key = "android_channels_card") {
                AndroidChannelsCard(
                  channels = systemHealth.channels,
                  onOpenChannelSettings = { channelId ->
                    FamilyNotificationHelper.openChannelNotificationSettings(context, channelId)
                  }
                )
              }

              item(key = "test_lab_card") {
                Card(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(20.dp),
                  colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                      Icon(Icons.Default.Science, contentDescription = null, tint = cs.primary)
                      Column {
                        Text(
                          text = "Interactive Shade Test Lab",
                          style = MaterialTheme.typography.titleMedium,
                          fontWeight = FontWeight.Bold
                        )
                        Text(
                          text = "Trigger real grouped Android notifications across all 10 household spaces to verify Mark Done, Snooze, and deep links.",
                          style = MaterialTheme.typography.bodySmall,
                          color = cs.onSurfaceVariant
                        )
                      }
                    }

                    NotificationSpaceKey.entries.forEach { space ->
                      Row(
                        modifier = Modifier
                          .fillMaxWidth()
                          .heightIn(min = 52.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                      ) {
                        Icon(
                          imageVector = iconForSpaceKey(space),
                          contentDescription = space.displayName,
                          tint = cs.primary,
                          modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = space.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                          )
                          Text(
                            text = when (space) {
                              NotificationSpaceKey.KITCHEN -> "Tests Meal Prep alert with Mark Done + Snooze"
                              NotificationSpaceKey.CALENDAR -> "Tests Family Calendar event lead-time alert"
                              NotificationSpaceKey.CHORES -> "Tests Active Chore with Mark Done + Shared Credit"
                              NotificationSpaceKey.MAINTENANCE -> "Tests Home Maintenance service alert with Mark Done"
                              NotificationSpaceKey.WARDROBE -> "Tests dedicated Wardrobe & Laundry channel"
                              NotificationSpaceKey.BODY_CARE -> "Tests Body Care routine with Mark Done + Snooze"
                              NotificationSpaceKey.RELATIONSHIPS -> "Tests Birthday, Anniversary & Check-In care alert"
                              NotificationSpaceKey.BUDGET -> "Tests Food & Gift Budget threshold warning"
                              NotificationSpaceKey.FINANCE -> "Tests Finance Bill due alert with Mark Paid + Snooze"
                              NotificationSpaceKey.FINANCE_FORESIGHT -> "Tests urgent Cash Crunch & Bill Spike Foresight warning"
                              NotificationSpaceKey.HOME_BANK -> "Tests Home Bank transfer approval alert with Approve + Snooze"
                              NotificationSpaceKey.DAILY_BRIEFING -> "Tests Morning / Evening briefing digest with Finance pulse"
                              NotificationSpaceKey.HOUSEHOLD_SYNC -> "Tests Household Live Update alert"
                              NotificationSpaceKey.LIBRARY_GROWTH -> "Tests Home Library & Study Session reminder alert"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                          )
                        }
                        FilledTonalButton(
                          onClick = { onSendTestNotification(space, false) },
                          modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("notif_test_send_${space.name.lowercase()}")
                        ) {
                          Text("Test")
                        }
                      }
                    }

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      Button(
                        onClick = { onSendTestNotification(NotificationSpaceKey.KITCHEN, true) },
                        modifier = Modifier
                          .weight(1f)
                          .heightIn(min = 48.dp)
                          .testTag("notif_test_urgent_button")
                      ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Urgent Alert Test")
                      }
                      OutlinedButton(
                        onClick = {
                          onRearmAllAlarms()
                          healthRefreshTick++
                        },
                        modifier = Modifier
                          .weight(1f)
                          .heightIn(min = 48.dp)
                          .testTag("notif_test_rearm_button")
                      ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Re-arm All")
                      }
                    }
                  }
                }
              }

              item { Spacer(Modifier.height(24.dp)) }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HouseholdReminderTimingCard(
  reminderSettings: ReminderSettings,
  hasCalPerm: Boolean,
  calendarEventsCount: Int,
  plannedMealsCount: Int,
  onUpdateSettings: (ReminderSettings) -> Unit,
  onSyncAllMealsToCalendar: () -> Unit
) {
  val cs = MaterialTheme.colorScheme
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text(
        text = "Household Alert Rules & Lead Times",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
      )
      Text(
        text = "Shared defaults for meals, calendar events, home maintenance, relationships, and budget warnings.",
        style = MaterialTheme.typography.bodySmall,
        color = cs.onSurfaceVariant
      )

      Text(
        text = "Default Meal Prep Lead Time",
        style = MaterialTheme.typography.labelMedium,
        color = cs.onSurfaceVariant
      )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(15, 30, 45, 60).forEach { mins ->
          FilterChip(
            selected = reminderSettings.defaultMealLeadMinutes == mins,
            onClick = { onUpdateSettings(reminderSettings.copy(defaultMealLeadMinutes = mins)) },
            label = { Text("${mins}m") },
            modifier = Modifier.heightIn(min = 48.dp)
          )
        }
      }

      Text(
        text = "Pantry Expiry Warning Window",
        style = MaterialTheme.typography.labelMedium,
        color = cs.onSurfaceVariant
      )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(24, 48, 72).forEach { hrs ->
          FilterChip(
            selected = reminderSettings.expiryWarningHours == hrs,
            onClick = { onUpdateSettings(reminderSettings.copy(expiryWarningHours = hrs)) },
            label = { Text("${hrs}h") },
            modifier = Modifier.heightIn(min = 48.dp)
          )
        }
      }

      HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Family Calendar Event Alerts",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
          )
          Text(
            text = "Appointments, school pickups & household milestones",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
          )
        }
        Switch(
          checked = reminderSettings.calendarEventRemindersEnabled,
          onCheckedChange = { enabled ->
            onUpdateSettings(reminderSettings.copy(calendarEventRemindersEnabled = enabled))
          },
          modifier = Modifier.testTag("notif_calendar_events_switch")
        )
      }

      if (reminderSettings.calendarEventRemindersEnabled) {
        Text(
          text = "Calendar Event Lead Time",
          style = MaterialTheme.typography.labelMedium,
          color = cs.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(10, 15, 30, 60).forEach { mins ->
            FilterChip(
              selected = reminderSettings.calendarEventLeadMinutes == mins,
              onClick = { onUpdateSettings(reminderSettings.copy(calendarEventLeadMinutes = mins)) },
              label = { Text("${mins}m") },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("notif_cal_lead_$mins")
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Home Maintenance Due Alerts",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
          )
          Text(
            text = "HVAC filters, appliances, seasonal checks & contractor dates",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
          )
        }
        Switch(
          checked = reminderSettings.maintenanceRemindersEnabled,
          onCheckedChange = { enabled ->
            onUpdateSettings(reminderSettings.copy(maintenanceRemindersEnabled = enabled))
          },
          modifier = Modifier.testTag("notif_maintenance_switch")
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Food & Gift Budget Warnings",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
          )
          Text(
            text = "Alerts when weekly groceries or annual gifts near your cap",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
          )
        }
        Switch(
          checked = reminderSettings.budgetAlertsEnabled,
          onCheckedChange = { enabled ->
            onUpdateSettings(reminderSettings.copy(budgetAlertsEnabled = enabled))
          },
          modifier = Modifier.testTag("notif_budget_alerts_switch")
        )
      }

      if (reminderSettings.budgetAlertsEnabled) {
        Text(
          text = "Budget Warning Threshold",
          style = MaterialTheme.typography.labelMedium,
          color = cs.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(75, 85, 90, 100).forEach { pct ->
            FilterChip(
              selected = reminderSettings.budgetAlertThresholdPercent == pct,
              onClick = { onUpdateSettings(reminderSettings.copy(budgetAlertThresholdPercent = pct)) },
              label = { Text("$pct%") },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("notif_budget_threshold_$pct")
            )
          }
        }
      }

      HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Relationship Care & Gift Alerts",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
          )
          Text(
            text = "Birthdays, anniversaries, overdue check-ins & per-gift allowances",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
          )
        }
        Switch(
          checked = reminderSettings.relationshipRemindersEnabled,
          onCheckedChange = { enabled ->
            onUpdateSettings(reminderSettings.copy(relationshipRemindersEnabled = enabled))
          },
          modifier = Modifier.testTag("notif_relationship_care_switch")
        )
      }

      Text(
        text = "Relationship Care Lead Window",
        style = MaterialTheme.typography.labelMedium,
        color = cs.onSurfaceVariant
      )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(3, 7, 14, 30).forEach { days ->
          FilterChip(
            selected = reminderSettings.relationshipLeadDays == days,
            onClick = { onUpdateSettings(reminderSettings.copy(relationshipLeadDays = days)) },
            label = { Text("${days}d") },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("notif_rel_lead_$days")
          )
        }
      }

      HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Auto-sync Meals & Events to Device Calendar",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = if (hasCalPerm) "Two-way calendar permission granted" else "Opens Calendar permission or .ics export",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
          )
        }
        Switch(
          checked = reminderSettings.autoSyncMealsToGoogleCalendar,
          onCheckedChange = { enabled ->
            onUpdateSettings(reminderSettings.copy(autoSyncMealsToGoogleCalendar = enabled))
          },
          modifier = Modifier.testTag("notif_auto_calendar_sync_switch")
        )
      }

      OutlinedButton(
        onClick = onSyncAllMealsToCalendar,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("notif_sync_all_meals_calendar_button")
      ) {
        Icon(
          imageVector = if (hasCalPerm) Icons.Default.CheckCircle else Icons.Default.CalendarMonth,
          contentDescription = null,
          modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text("Run Two-Way Sync ($calendarEventsCount Events & $plannedMealsCount Meals)")
      }
    }
  }
}
