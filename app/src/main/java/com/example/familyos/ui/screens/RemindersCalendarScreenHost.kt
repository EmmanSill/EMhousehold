package com.example.familyos.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familyos.domain.UpcomingRelationshipDate
import com.example.familyos.model.CareChannel
import com.example.familyos.model.PrintableSheetType
import com.example.familyos.ui.*
import com.example.familyos.ui.MainViewModel

@Composable
fun RemindersCalendarScreenHost(
  viewModel: MainViewModel,
  realFamilyMembers: List<com.example.familyos.model.FamilyMember>,
  activePersonName: String,
  onOpenCareComposer: (UpcomingRelationshipDate, CareChannel) -> Unit,
  onOpenGiftSheet: (UpcomingRelationshipDate) -> Unit,
  onBack: () -> Unit
) {
  val plannedMeals by viewModel.plannedMeals.collectAsStateWithLifecycle()
  val recipes by viewModel.recipes.collectAsStateWithLifecycle()
  val inventory by viewModel.inventory.collectAsStateWithLifecycle()
  val groceryItems by viewModel.groceryItems.collectAsStateWithLifecycle()
  val chores by viewModel.chores.collectAsStateWithLifecycle()
  val wardrobeItems by viewModel.wardrobeItems.collectAsStateWithLifecycle()
  val bodyCareRoutines by viewModel.bodyCareRoutines.collectAsStateWithLifecycle()
  val bodyCareProducts by viewModel.bodyCareProducts.collectAsStateWithLifecycle()
  val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
  val reminderSettings by viewModel.reminderSettings.collectAsStateWithLifecycle()
  val deviceNotificationPrefs by viewModel.deviceNotificationPrefs.collectAsStateWithLifecycle()
  val notificationRecords by viewModel.notificationRecords.collectAsStateWithLifecycle()
  val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
  val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
  val maintenanceTasks by viewModel.maintenanceTasks.collectAsStateWithLifecycle()
  val householdActivityFeed by viewModel.householdActivityFeed.collectAsStateWithLifecycle()
  val actorGovernance by viewModel.actorGovernance.collectAsStateWithLifecycle()
  val isClearingActivityLog by viewModel.isClearingActivityLog.collectAsStateWithLifecycle()
  val relationshipPeople by viewModel.relationshipPeople.collectAsStateWithLifecycle()
  val relationshipMilestones by viewModel.relationshipMilestones.collectAsStateWithLifecycle()
  val externalContacts by viewModel.externalContacts.collectAsStateWithLifecycle()
  val foodBudget by viewModel.foodBudget.collectAsStateWithLifecycle()
  val giftBudgetPlan by viewModel.giftBudgetPlan.collectAsStateWithLifecycle()
  val upcomingRelationshipDates by viewModel.upcomingRelationshipDates.collectAsStateWithLifecycle()
  val calendarSyncPrefs by viewModel.calendarSyncPrefs.collectAsStateWithLifecycle()
  val deviceCalendars by viewModel.deviceCalendars.collectAsStateWithLifecycle()
  val importedDeviceEvents by viewModel.importedDeviceEvents.collectAsStateWithLifecycle()
  val calendarConflicts by viewModel.calendarConflicts.collectAsStateWithLifecycle()
  val isCalendarSyncing by viewModel.isCalendarSyncing.collectAsStateWithLifecycle()
  val emailRecipientPresets by viewModel.emailRecipientPresets.collectAsStateWithLifecycle()
  val householdRoutines by viewModel.routines.collectAsStateWithLifecycle()
  val financeExpenses by viewModel.financeRecurringExpenses.collectAsStateWithLifecycle()
  val financeCreditCards by viewModel.financeCreditCards.collectAsStateWithLifecycle()
  val financeReminders by viewModel.financeReminders.collectAsStateWithLifecycle()
  val homeBankTransferRequests by viewModel.homeBankTransferRequests.collectAsStateWithLifecycle()
  val financeForesightReport by viewModel.financeForesightReport.collectAsStateWithLifecycle()

  val activeChores = remember(chores) { chores.filter { !it.isDeleted } }
  val weeklyFoodSpendCents = remember(groceryItems) {
    groceryItems.sumOf { it.estimatedCostCents }
  }

  RemindersCalendarScreen(
    plannedMeals = plannedMeals,
    recipes = recipes,
    inventory = inventory,
    groceryItems = groceryItems,
    chores = activeChores,
    wardrobeItems = wardrobeItems,
    bodyCareRoutines = bodyCareRoutines,
    bodyCareProducts = bodyCareProducts,
    familyMembers = realFamilyMembers,
    activePersonName = activePersonName,
    bodyCareExpiryWarningDays = appSettings.bodyCareExpiryWarningDays,
    reminderSettings = reminderSettings,
    deviceNotificationPrefs = deviceNotificationPrefs,
    notificationRecords = notificationRecords,
    unreadNotificationCount = unreadNotificationCount,
    onUpdateSettings = { viewModel.updateReminderSettings(it) },
    onUpdateDeviceNotificationPrefs = { viewModel.updateDeviceNotificationPrefs(it) },
    onUpdateMealLeadTime = { meal, lead -> viewModel.updateMealReminderLeadTime(meal, lead) },
    onMarkMealCalendarSynced = { meal -> viewModel.markMealSyncedToCalendar(meal) },
    onRearmAllAlarms = { viewModel.rearmAllNotificationsNow() },
    onMarkNotificationRead = { id -> viewModel.markNotificationRead(id) },
    onMarkAllNotificationsRead = { viewModel.markAllNotificationsRead() },
    onDeleteNotificationRecord = { id -> viewModel.deleteNotificationRecord(id) },
    onClearReadNotifications = { viewModel.clearReadNotifications() },
    onSnoozeNotificationRecord = { rec -> viewModel.snoozeNotificationRecord(rec) },
    onCompleteNotificationRecord = { rec -> viewModel.completeNotificationRecord(rec) },
    onSendTestNotification = { space, urgent -> viewModel.sendTestNotification(space, urgent) },
    onOpenDeepLink = { uri -> viewModel.handleScannedQrPayload(uri) },
    onShowBanner = { msg -> viewModel.showBanner(msg) },
    onBack = onBack,
    calendarEvents = calendarEvents,
    maintenanceTasks = maintenanceTasks,
    recentActivities = householdActivityFeed,
    onSaveCalendarEvent = { viewModel.saveCalendarEvent(it) },
    onDeleteCalendarEvent = { viewModel.deleteCalendarEvent(it) },
    isAdmin = actorGovernance.isAdmin,
    isClearingActivityLog = isClearingActivityLog,
    onClearActivityLog = { viewModel.clearHouseholdActivityLog() },
    relationshipPeople = relationshipPeople,
    relationshipMilestones = relationshipMilestones,
    externalContacts = externalContacts,
    annualGiftBudgetCents = foodBudget.annualGiftBudgetCents,
    currencySymbol = foodBudget.currencySymbol.ifBlank { appSettings.currencySymbol },
    upcomingRelationshipDates = upcomingRelationshipDates,
    onOpenCareComposer = onOpenCareComposer,
    onOpenGiftSheet = onOpenGiftSheet,
    onQuickPrint = {
      viewModel.openQuickPrint(
        title = "Family Calendar & Care Dates",
        sheets = listOf(
          PrintableSheetType.FAMILY_CALENDAR_NOTES,
          PrintableSheetType.RELATIONSHIPS_DATES_CALENDAR
        ),
        recommendedDateWindowDays = 30
      )
    },
    foodBudget = foodBudget,
    weeklyFoodSpendCents = weeklyFoodSpendCents,
    annualGiftSpendCents = giftBudgetPlan.totalAllocatedCents,
    calendarSyncPrefs = calendarSyncPrefs,
    deviceCalendars = deviceCalendars,
    importedDeviceEvents = importedDeviceEvents,
    calendarConflicts = calendarConflicts,
    isCalendarSyncing = isCalendarSyncing,
    onRefreshDeviceCalendars = { viewModel.refreshDeviceCalendarsAndImports() },
    onUpdateCalendarSyncPrefs = { viewModel.updateCalendarSyncPrefs(it) },
    onRunTwoWayCalendarSync = { viewModel.runTwoWayCalendarSync() },
    onImportDeviceEvent = { viewModel.importDeviceEventIntoFamilyCalendar(it) },
    onExportIcsWindow = { days -> viewModel.exportHouseholdScheduleIcs(days) },
    emailRecipientPresets = emailRecipientPresets,
    onSaveEmailRecipientPreset = { viewModel.saveEmailRecipientPreset(it) },
    onBuildEmailDraft = { template -> viewModel.buildHouseholdEmailDraft(template) },
    onSendHouseholdEmail = { recipientsCsv, subject, body, attachPdf, pdfSheetIds, useInkSaverPdf, attachIcs, icsWindowDays ->
      viewModel.launchHouseholdEmailComposer(
        recipientsCsv = recipientsCsv,
        subject = subject,
        body = body,
        attachPdf = attachPdf,
        pdfSheetIds = pdfSheetIds,
        useInkSaverPdf = useInkSaverPdf,
        attachIcs = attachIcs,
        icsWindowDays = icsWindowDays
      )
    },
    householdRoutines = householdRoutines,
    financeExpenses = financeExpenses,
    financeCreditCards = financeCreditCards,
    financeReminders = financeReminders,
    pendingHomeBankTransfers = homeBankTransferRequests,
    foresightWarnings = financeForesightReport.warnings
  )
}
