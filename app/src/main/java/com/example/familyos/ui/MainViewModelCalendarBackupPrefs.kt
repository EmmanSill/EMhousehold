package com.example.familyos.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.example.familyos.data.local.HouseholdBackupSnapshot
import com.example.familyos.data.local.StorageBackupManager
import com.example.familyos.domain.DeliveryDecision
import com.example.familyos.domain.FamilyNotificationHelper
import com.example.familyos.domain.HouseholdEmailComposerEngine
import com.example.familyos.domain.HouseholdPrintPacketEngine
import com.example.familyos.domain.IcsCalendarExporter
import com.example.familyos.domain.NotificationEngine
import com.example.familyos.domain.QuietHoursEvaluator
import com.example.familyos.domain.TwoWayCalendarSyncManager
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.AppMoodTheme
import com.example.familyos.model.AppSettings
import com.example.familyos.model.AuthSessionState
import com.example.familyos.model.CalendarEventCategory
import com.example.familyos.model.CalendarSyncModulePreferences
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.DeviceNotificationPreferences
import com.example.familyos.model.EmailDraftPreview
import com.example.familyos.model.EmailRecipientPreset
import com.example.familyos.model.EmailTemplateType
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.ImportedDeviceCalendarEvent
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.MeasurementSystemPreference
import com.example.familyos.model.NotificationActionStatus
import com.example.familyos.model.NotificationEntityType
import com.example.familyos.model.NotificationInboxRecord
import com.example.familyos.model.NotificationSpaceKey
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.PrintInkMode
import com.example.familyos.model.PrintPaperSize
import com.example.familyos.model.PrintRenderOptions
import com.example.familyos.model.PrintableSheetType
import com.example.familyos.model.ReadingStatus
import com.example.familyos.model.ReminderSettings
import com.example.familyos.model.SystemCategoryId
import com.example.familyos.model.ThemeModePreference
import com.example.familyos.model.UiDesignEdition
import com.example.familyos.widget.WidgetUpdateDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal fun MainViewModel.performUpdateReminderSettings(newSettings: ReminderSettings) {
  if (!requireManageSettingsOrBudgets()) return
  _reminderSettings.value = newSettings
  viewModelScope.launch {
    settingsStorageManager.saveReminderSettings(newSettings)
    rearmAllAlarmsInternal()
    syncWorkspaceSettingsToCloud()
  }
}

internal fun MainViewModel.performUpdateMealReminderLeadTime(meal: PlannedMeal, leadMinutes: Int) {
  if (!requireSpaceEdit(GovernanceSpace.KITCHEN, meal.createdByUid, meal.createdByMemberId, meal.createdByName)) return
  viewModelScope.launch {
    val updated = meal.copy(reminderLeadMinutes = leadMinutes, reminderEnabled = true)
    repository.savePlannedMeal(updated)
    launchCloudSync { hid, uids -> cloudWorkspaceSyncRepo.upsertMeal(hid, updated, uids) }
    val recipe = updated.recipeId?.let { id -> recipes.value.find { it.id == id } }
    FamilyNotificationHelper.scheduleMealAlarm(
      getApplication(),
      updated,
      recipe,
      _reminderSettings.value.defaultMealLeadMinutes
    )
    showBanner("Updated reminder lead time to ${leadMinutes}m before prep for ${updated.customTitle.ifBlank { recipe?.title ?: "Meal" }}.")
  }
}

internal fun MainViewModel.performMarkMealSyncedToCalendar(meal: PlannedMeal) {
  if (!requireSpaceEdit(GovernanceSpace.KITCHEN, meal.createdByUid, meal.createdByMemberId, meal.createdByName)) return
  viewModelScope.launch {
    val updated = meal.copy(syncedToGoogleCalendar = true)
    repository.savePlannedMeal(updated)
    launchCloudSync { hid, uids -> cloudWorkspaceSyncRepo.upsertMeal(hid, updated, uids) }
  }
}

internal fun MainViewModel.performUpdateDeviceNotificationPrefs(newPrefs: DeviceNotificationPreferences) {
  val activeMember = familyMembers.value.firstOrNull { it.id == _activePersonId.value }
  val normalized = newPrefs.copy(
    activeFilterMemberId = newPrefs.activeFilterMemberId.ifBlank { activeMember?.id.orEmpty() },
    activeFilterMemberName = newPrefs.activeFilterMemberName.ifBlank {
      activeMember?.name ?: getActivePersonName()
    }
  )
  _deviceNotificationPrefs.value = normalized
  _householdUpdateAlertsEnabled.value = normalized.householdUpdatesEnabled
  persistHouseholdUpdateAlertsEnabled(normalized.householdUpdatesEnabled)
  viewModelScope.launch {
    settingsStorageManager.saveDeviceNotificationPrefs(normalized)
    rearmAllAlarmsInternal()
  }
}

internal fun MainViewModel.performRearmAllNotificationsNow() {
  viewModelScope.launch {
    val counts = performRearmAllAlarmsWithCountInternal()
    val exactActive = FamilyNotificationHelper.canScheduleExactAlarms(getApplication())
    val modeLabel = if (exactActive) "exact-time" else "battery-optimized"
    showBanner(
      "Re-armed ${counts.total} $modeLabel alert(s) (${counts.meals} meals, ${counts.calendarEvents} events, ${counts.chores} chores, ${counts.maintenance} home care, ${counts.routines} routines, ${counts.relationships} dates, ${counts.briefings} briefings)."
    )
  }
}

internal fun MainViewModel.performSnoozeNotificationRecord(
  record: NotificationInboxRecord,
  snoozeMinutes: Int
) {
  viewModelScope.launch {
    val safeMins = snoozeMinutes.coerceIn(5, 180)
    val rawTarget = System.currentTimeMillis() + safeMins * 60_000L
    val decision = QuietHoursEvaluator.evaluateDeliveryForSpace(
      nowMillis = rawTarget,
      prefs = _deviceNotificationPrefs.value,
      spaceKey = record.spaceKey,
      isUrgent = record.isUrgent
    )
    val finalTarget = when (decision) {
      is DeliveryDecision.DeferUntil -> decision.targetEpochMillis
      DeliveryDecision.DeliverNow -> rawTarget
    }
    FamilyNotificationHelper.scheduleSnoozeAlarm(
      context = getApplication(),
      triggerAtMillis = finalTarget,
      notificationId = record.androidNotificationId,
      channelId = record.channelId,
      title = record.title,
      body = record.body,
      deepLinkUri = record.deepLinkUri,
      entityType = record.entityType,
      entityId = record.entityId,
      spaceKey = record.spaceKey,
      isUrgent = record.isUrgent,
      supportsMarkDone = record.entityType in setOf(
        NotificationEntityType.CHORE,
        NotificationEntityType.MEAL,
        NotificationEntityType.BODY_ROUTINE,
        NotificationEntityType.MAINTENANCE_TASK,
        NotificationEntityType.FINANCE_BILL,
        NotificationEntityType.HOME_BANK_TRANSFER
      ) && record.entityId.isNotBlank(),
      snoozeMinutes = safeMins,
      recordId = record.id
    )
    repository.updateNotificationActionStatus(
      id = record.id,
      status = NotificationActionStatus.SNOOZED,
      snoozedUntilMillis = finalTarget,
      markRead = true
    )
    showBanner("Snoozed \"${record.title}\" for ${NotificationEngine.formatSnoozeLabel(safeMins)}.")
  }
}

internal fun MainViewModel.performCompleteNotificationRecord(record: NotificationInboxRecord) {
  viewModelScope.launch {
    when (record.entityType) {
      NotificationEntityType.CHORE -> {
        chores.value.firstOrNull { it.id == record.entityId && !it.isDeleted }?.let {
          completeOrSubmitChore(it)
        }
      }
      NotificationEntityType.MEAL -> {
        plannedMeals.value.firstOrNull { it.id == record.entityId }?.let { target ->
          val nextStatus = when (target.prepStatus) {
            PrepStatus.NOT_STARTED -> PrepStatus.PREPARING
            PrepStatus.PREPARING -> PrepStatus.COOKING
            PrepStatus.COOKING -> PrepStatus.READY
            PrepStatus.READY, PrepStatus.SERVED -> PrepStatus.SERVED
          }
          updateMealPrepStatus(target.id, nextStatus)
        }
      }
      NotificationEntityType.BODY_ROUTINE -> {
        bodyCareRoutines.value.firstOrNull { it.id == record.entityId }?.let {
          completeBodyCareRoutine(it)
        }
      }
      NotificationEntityType.MAINTENANCE_TASK -> {
        maintenanceTasks.value.firstOrNull { it.id == record.entityId }?.let { target ->
          repository.saveMaintenanceTask(
            target.copy(
              status = MaintenanceTaskStatus.COMPLETED,
              completedAtMillis = System.currentTimeMillis()
            )
          )
          FamilyNotificationHelper.cancelMaintenanceAlarm(getApplication(), target.id)
        }
      }
      NotificationEntityType.FINANCE_BILL -> {
        financeRecurringExpenses.value.firstOrNull { it.id == record.entityId && !it.paidThisMonth }?.let { bill ->
          toggleFinanceExpensePaid(bill, financeMoneyLocations.value.firstOrNull()?.id)
        }
      }
      NotificationEntityType.HOME_BANK_TRANSFER -> {
        homeBankTransferRequests.value.firstOrNull {
          it.id == record.entityId && it.status == com.example.familyos.model.TransferRequestStatus.PENDING_REAL_ACTION
        }?.let { req ->
          settleOrCancelHomeBankTransfer(req, com.example.familyos.model.TransferRequestStatus.SETTLED)
        }
      }
      else -> Unit
    }
    repository.updateNotificationActionStatus(
      id = record.id,
      status = NotificationActionStatus.COMPLETED_FROM_SHADE,
      snoozedUntilMillis = 0L,
      markRead = true
    )
    val doneVerb = when (record.entityType) {
      NotificationEntityType.FINANCE_BILL -> "Marked bill paid"
      NotificationEntityType.HOME_BANK_TRANSFER -> "Approved transfer"
      else -> "Marked done"
    }
    showBanner("$doneVerb: \"${record.title}\".")
  }
}

internal fun MainViewModel.performSendTestNotification(
  spaceKey: NotificationSpaceKey,
  urgent: Boolean
) {
  val ctx = getApplication<Application>()
  val snoozeMins = _deviceNotificationPrefs.value.defaultSnoozeMinutes
  val posted = when (spaceKey) {
    NotificationSpaceKey.KITCHEN -> {
      val meal = plannedMeals.value.firstOrNull()
      val recipe = meal?.recipeId?.let { id -> recipes.value.firstOrNull { it.id == id } }
      if (meal != null) {
        FamilyNotificationHelper.postMealPrepNotification(ctx, meal, recipe, snoozeMins)
      } else {
        FamilyNotificationHelper.dispatchSystemNotification(
          context = ctx,
          channelId = if (urgent) FamilyNotificationHelper.CHANNEL_EXPIRY_ALERTS else FamilyNotificationHelper.CHANNEL_MEAL_PREP,
          notificationId = 8101,
          title = if (urgent) "Urgent Pantry Test: Use Fresh Spinach Today" else "Kitchen Test: Dinner Prep in 30m",
          body = "Interactive test alert with Snooze and Open actions. Tap to inspect Kitchen.",
          deepLinkUri = if (urgent) "familyos://inventory" else "familyos://cookbook",
          entityType = NotificationEntityType.TEST,
          spaceKey = spaceKey,
          isUrgent = urgent,
          supportsMarkDone = false,
          snoozeMinutes = snoozeMins
        )
      }
    }

    NotificationSpaceKey.CHORES -> {
      val activeChore = chores.value.firstOrNull { !it.isDeleted && it.status == ChoreStatus.PENDING }
      if (activeChore != null) {
        val assignees = activeChore.assigneesDisplayLabel.ifBlank { "Anyone in household" }
        FamilyNotificationHelper.dispatchSystemNotification(
          context = ctx,
          channelId = FamilyNotificationHelper.CHANNEL_CHORE_REMINDERS,
          notificationId = ("test_chore_" + activeChore.id).hashCode(),
          title = "Chore Due: ${activeChore.title}",
          body = "Assigned to $assignees • ${activeChore.zone.displayName} • +${activeChore.points} pts. Try Mark Done or Snooze right in the shade!",
          deepLinkUri = "familyos://chores",
          entityType = NotificationEntityType.CHORE,
          entityId = activeChore.id,
          spaceKey = spaceKey,
          isUrgent = urgent,
          supportsMarkDone = true,
          snoozeMinutes = snoozeMins
        )
      } else {
        FamilyNotificationHelper.dispatchSystemNotification(
          context = ctx,
          channelId = FamilyNotificationHelper.CHANNEL_CHORE_REMINDERS,
          notificationId = 8102,
          title = "Chore Test: Evening Kitchen Reset",
          body = "Interactive test alert for Household Chores with Snooze and Open shade buttons.",
          deepLinkUri = "familyos://chores",
          entityType = NotificationEntityType.TEST,
          spaceKey = spaceKey,
          isUrgent = urgent,
          supportsMarkDone = false,
          snoozeMinutes = snoozeMins
        )
      }
    }

    NotificationSpaceKey.WARDROBE -> {
      val washItems = wardrobeItems.value.filter { it.status == GarmentStatus.IN_WASH }
      if (washItems.isNotEmpty()) {
        FamilyNotificationHelper.postWardrobeWashDigestNotification(ctx, washItems)
      } else {
        FamilyNotificationHelper.dispatchSystemNotification(
          context = ctx,
          channelId = FamilyNotificationHelper.CHANNEL_WARDROBE_REMINDERS,
          notificationId = 8103,
          title = "Wardrobe Test: Laundry Basket Ready",
          body = "Dedicated Wardrobe & Laundry channel test alert. Tap to open Wardrobe.",
          deepLinkUri = "familyos://wardrobe",
          entityType = NotificationEntityType.WARDROBE,
          spaceKey = spaceKey,
          isUrgent = urgent,
          supportsMarkDone = false,
          snoozeMinutes = snoozeMins
        )
      }
    }

    NotificationSpaceKey.BODY_CARE -> {
      val routine = bodyCareRoutines.value.firstOrNull()
      if (routine != null) {
        FamilyNotificationHelper.dispatchSystemNotification(
          context = ctx,
          channelId = FamilyNotificationHelper.CHANNEL_BODY_CARE_REMINDERS,
          notificationId = ("test_body_" + routine.id).hashCode(),
          title = "${routine.period.displayName} Body Care: ${routine.title}",
          body = "${routine.memberName.ifBlank { "Family" }} • ${routine.category.displayName} • Tap Mark Done or Snooze in the shade!",
          deepLinkUri = "familyos://bodycare",
          entityType = NotificationEntityType.BODY_ROUTINE,
          entityId = routine.id,
          spaceKey = spaceKey,
          isUrgent = urgent,
          supportsMarkDone = true,
          snoozeMinutes = snoozeMins
        )
      } else {
        FamilyNotificationHelper.dispatchSystemNotification(
          context = ctx,
          channelId = FamilyNotificationHelper.CHANNEL_BODY_CARE_REMINDERS,
          notificationId = 8104,
          title = "Body Care Test: Evening Skincare Ritual",
          body = "Interactive test alert for Body Care Routines. Tap to open Body Care.",
          deepLinkUri = "familyos://bodycare",
          entityType = NotificationEntityType.TEST,
          spaceKey = spaceKey,
          isUrgent = urgent,
          supportsMarkDone = false,
          snoozeMinutes = snoozeMins
        )
      }
    }

    NotificationSpaceKey.CALENDAR -> {
      val nextEvent = calendarEvents.value.firstOrNull()
      FamilyNotificationHelper.dispatchSystemNotification(
        context = ctx,
        channelId = FamilyNotificationHelper.CHANNEL_CALENDAR_EVENTS,
        notificationId = 8106,
        title = nextEvent?.let { "Upcoming Event: ${it.title}" } ?: "Calendar Test: Family Dinner & Soccer",
        body = nextEvent?.let { "${it.dateString} at ${it.startTime} • Tap to open Family Calendar." }
          ?: "Dedicated Family Calendar channel alert with Snooze and Open actions.",
        deepLinkUri = "familyos://calendar",
        entityType = NotificationEntityType.CALENDAR_EVENT,
        entityId = nextEvent?.id.orEmpty(),
        spaceKey = spaceKey,
        isUrgent = urgent,
        supportsMarkDone = false,
        snoozeMinutes = snoozeMins
      )
    }

    NotificationSpaceKey.MAINTENANCE -> {
      val task = maintenanceTasks.value.firstOrNull { it.status != MaintenanceTaskStatus.COMPLETED }
      FamilyNotificationHelper.dispatchSystemNotification(
        context = ctx,
        channelId = FamilyNotificationHelper.CHANNEL_HOME_MAINTENANCE,
        notificationId = 8107,
        title = task?.let { "Home Care Due: ${it.title}" } ?: "Home Maintenance Test: HVAC Filter Check",
        body = task?.let { "${it.systemCategory.displayName} • Due ${it.dueDateString}. Try Mark Done in the shade!" }
          ?: "Dedicated Home Maintenance channel alert.",
        deepLinkUri = "familyos://maintenance",
        entityType = if (task != null) NotificationEntityType.MAINTENANCE_TASK else NotificationEntityType.TEST,
        entityId = task?.id.orEmpty(),
        spaceKey = spaceKey,
        isUrgent = urgent,
        supportsMarkDone = task != null,
        snoozeMinutes = snoozeMins
      )
    }

    NotificationSpaceKey.RELATIONSHIPS -> {
      val nextRel = upcomingRelationshipDates.value.firstOrNull()
      FamilyNotificationHelper.dispatchSystemNotification(
        context = ctx,
        channelId = FamilyNotificationHelper.CHANNEL_RELATIONSHIP_CARE,
        notificationId = 8108,
        title = nextRel?.let { "Celebration Soon: ${it.title}" } ?: "Relationships Test: Upcoming Family Birthday",
        body = nextRel?.let { "Reach out via ${it.preferredCareChannel.shortLabel} (${it.nextOccurrenceDateString})." }
          ?: "Dedicated Relationships & Care channel alert.",
        deepLinkUri = "familyos://relationships",
        entityType = NotificationEntityType.RELATIONSHIP_MILESTONE,
        entityId = nextRel?.id.orEmpty(),
        spaceKey = spaceKey,
        isUrgent = urgent,
        supportsMarkDone = false,
        snoozeMinutes = snoozeMins
      )
    }

    NotificationSpaceKey.BUDGET -> {
      FamilyNotificationHelper.postBudgetAlertNotification(
        context = ctx,
        title = "Budget Alert Test: Weekly Target Check",
        body = "Dedicated Household & Gift Budget channel alert. Tap to inspect Budget Hub.",
        deepLinkUri = "familyos://budget"
      )
    }

    NotificationSpaceKey.FINANCE -> {
      val unpaidBill = financeRecurringExpenses.value.firstOrNull { !it.paidThisMonth }
      FamilyNotificationHelper.postFinanceBillNotification(
        context = ctx,
        title = unpaidBill?.let {
          "Bill Due: ${it.name} (${com.example.familyos.domain.FinanceCalculationEngine.formatCurrencyCents(it.amountCents)})"
        } ?: "Finance Bill Test: Monthly Internet ($79.00)",
        body = unpaidBill?.let { "Due day ${it.dueDayOfMonth} • Tap Mark Paid right from the notification shade!" }
          ?: "Dedicated Finance Bills & Cards channel test with Mark Paid and Snooze actions.",
        billId = unpaidBill?.id.orEmpty(),
        isUrgent = urgent,
        snoozeMinutes = snoozeMins
      )
    }

    NotificationSpaceKey.FINANCE_FORESIGHT -> {
      val topWarn = financeForesightReport.value.warnings.firstOrNull()
      FamilyNotificationHelper.postFinanceForesightWarningNotification(
        context = ctx,
        warningId = topWarn?.id ?: "test_foresight",
        title = topWarn?.let { "Foresight: ${it.title}" } ?: "Foresight Test: Projected Bill Spike Week",
        body = topWarn?.detail ?: "Early cash-crunch & bill-spike radar alert. Tap Open Foresight to simulate fixes.",
        isCritical = urgent || topWarn?.severity == com.example.familyos.finance.domain.FinanceAlertSeverity.CRITICAL,
        snoozeMinutes = snoozeMins
      )
    }

    NotificationSpaceKey.HOME_BANK -> {
      val pendingReq = homeBankTransferRequests.value.firstOrNull {
        it.status == com.example.familyos.model.TransferRequestStatus.PENDING_REAL_ACTION
      }
      FamilyNotificationHelper.postHomeBankTransferApprovalNotification(
        context = ctx,
        transferRequestId = pendingReq?.id.orEmpty(),
        title = pendingReq?.let {
          "Approve ${it.requesterName}'s Transfer (${com.example.familyos.domain.FinanceCalculationEngine.formatCurrencyCents(it.amountCents)})"
        } ?: "Home Bank Test: Transfer Request ($15.00)",
        body = pendingReq?.title?.ifBlank { "Tap Approve right from the shade or inspect Family Home Bank." }
          ?: "Dedicated Home Bank Approvals channel alert with quick Approve and Snooze buttons.",
        snoozeMinutes = snoozeMins
      )
    }

    NotificationSpaceKey.DAILY_BRIEFING -> {
      val devPrefs = _deviceNotificationPrefs.value
      val unpaidBillsCount = if (devPrefs.includeFinancePulseInBriefing) {
        financeRecurringExpenses.value.count { !it.paidThisMonth }
      } else 0
      val pendingTransfers = if (devPrefs.includeFinancePulseInBriefing) {
        pendingHomeBankTransfersCount.value
      } else 0
      val criticalForesight = if (devPrefs.includeFinancePulseInBriefing) {
        financeForesightReport.value.warnings.count {
          it.severity == com.example.familyos.finance.domain.FinanceAlertSeverity.CRITICAL
        }
      } else 0
      val summary = NotificationEngine.buildDailyBriefingSummaryText(
        todayDateStr = _selectedDate.value,
        plannedMeals = plannedMeals.value,
        recipesMap = recipes.value.associateBy { it.id },
        calendarEvents = calendarEvents.value,
        chores = chores.value,
        maintenanceTasks = maintenanceTasks.value,
        upcomingRelationshipsCount = upcomingRelationshipDates.value.size,
        financeDueSoonBillsCount = unpaidBillsCount,
        pendingHomeBankTransfersCount = pendingTransfers,
        foresightCriticalWarningsCount = criticalForesight
      )
      FamilyNotificationHelper.dispatchSystemNotification(
        context = ctx,
        channelId = FamilyNotificationHelper.CHANNEL_DAILY_BRIEFING,
        notificationId = 8109,
        title = "Morning Household Briefing (Test)",
        body = summary,
        deepLinkUri = "familyos://today",
        entityType = NotificationEntityType.DAILY_BRIEFING,
        spaceKey = spaceKey,
        isUrgent = false,
        supportsMarkDone = false,
        snoozeMinutes = snoozeMins
      )
    }

    NotificationSpaceKey.HOUSEHOLD_SYNC -> {
      FamilyNotificationHelper.dispatchSystemNotification(
        context = ctx,
        channelId = FamilyNotificationHelper.CHANNEL_HOUSEHOLD_UPDATES,
        notificationId = 8105,
        title = "${getActivePersonName()} • Household Update Test",
        body = "Live household update channel test alert. Tap to inspect Sync Center.",
        deepLinkUri = "familyos://sync",
        entityType = NotificationEntityType.TEST,
        spaceKey = spaceKey,
        isUrgent = urgent,
        supportsMarkDone = false,
        snoozeMinutes = snoozeMins
      )
    }

    NotificationSpaceKey.LIBRARY_GROWTH -> {
      val activeBook = libraryBooks.value.firstOrNull { it.readingStatus == ReadingStatus.READING }
      FamilyNotificationHelper.dispatchSystemNotification(
        context = ctx,
        channelId = FamilyNotificationHelper.CHANNEL_CALENDAR_EVENTS,
        notificationId = 8110,
        title = activeBook?.let { "Evening Study & Reading: ${it.title}" } ?: "Library & Growth Test: 25m Focus Session",
        body = activeBook?.let { "Page ${it.currentPage}/${it.totalPages} • Tap to open Home Library & Study Timer." }
          ?: "Interactive test alert for Home Library & Personal Growth study reminders.",
        deepLinkUri = "familyos://library",
        entityType = NotificationEntityType.TEST,
        spaceKey = spaceKey,
        isUrgent = urgent,
        supportsMarkDone = false,
        snoozeMinutes = snoozeMins
      )
    }
  }

  showBanner(
    if (posted) "Sent ${spaceKey.shortLabel} test notification! Pull down the Android shade to try Mark Done, Snooze & Open."
    else "Logged to Inbox. Grant Android Notification Permission in Controls to display alerts in the shade."
  )
}

internal fun MainViewModel.performUpdateAppSettings(newSettings: AppSettings) {
  val previous = _appSettings.value
  val sharedSettingsChanged = previous.measurementSystem != newSettings.measurementSystem ||
    previous.autoConvertUnits != newSettings.autoConvertUnits ||
    previous.currencySymbol != newSettings.currencySymbol ||
    previous.defaultMinStockLevel != newSettings.defaultMinStockLevel ||
    previous.defaultCardStyle != newSettings.defaultCardStyle ||
    previous.defaultInventoryPrintGroupedByLocation != newSettings.defaultInventoryPrintGroupedByLocation ||
    previous.defaultShoppingPrintScope != newSettings.defaultShoppingPrintScope ||
    previous.includePricesOnPrintedPdfs != newSettings.includePricesOnPrintedPdfs ||
    previous.includePhotosOnPrintedPdfs != newSettings.includePhotosOnPrintedPdfs ||
    previous.defaultChoresRequireApproval != newSettings.defaultChoresRequireApproval ||
    previous.autoGenerateMealChores != newSettings.autoGenerateMealChores ||
    previous.choreStreakBonusEnabled != newSettings.choreStreakBonusEnabled ||
    previous.defaultMaxWearsBeforeWash != newSettings.defaultMaxWearsBeforeWash ||
    previous.autoCreateLaundryChoreFromWashQueue != newSettings.autoCreateLaundryChoreFromWashQueue ||
    previous.bodyCareExpiryWarningDays != newSettings.bodyCareExpiryWarningDays ||
    previous.autoSuggestBodyCareRefills != newSettings.autoSuggestBodyCareRefills

  val effectiveNext = if (sharedSettingsChanged && !actorGovernance.value.canManageSettingsAndBudgets()) {
    showBanner("⚠️ Restricted: Only Admins or permitted members can modify shared household rules.")
    previous.copy(
      themeMode = newSettings.themeMode,
      designEdition = newSettings.designEdition,
      moodTheme = newSettings.moodTheme,
      fontScaleMultiplier = newSettings.fontScaleMultiplier,
      wardrobeDefaultPrivate = newSettings.wardrobeDefaultPrivate,
      bodyCareDefaultPrivate = newSettings.bodyCareDefaultPrivate,
      pinnedSidebarItemIdsCsv = newSettings.pinnedSidebarItemIdsCsv,
      collapsedSidebarGroupsCsv = newSettings.collapsedSidebarGroupsCsv,
      sidebarCompactRailMode = newSettings.sidebarCompactRailMode,
      selectedSystemCategoriesCsv = newSettings.selectedSystemCategoriesCsv
    )
  } else {
    newSettings
  }
  _appSettings.value = effectiveNext
  persistMeasurementSystem(effectiveNext.measurementSystem)
  if (previous.autoGenerateMealChores != effectiveNext.autoGenerateMealChores) {
    _autoGenerateMealChoresEnabled.value = effectiveNext.autoGenerateMealChores
    persistAutoGenerateMealChoresEnabled(effectiveNext.autoGenerateMealChores)
  }
  viewModelScope.launch {
    settingsStorageManager.saveAppSettings(effectiveNext)
    if (!previous.autoGenerateMealChores && effectiveNext.autoGenerateMealChores) {
      syncMealLinkedChoresNowInternal(silent = true)
    }
    if (sharedSettingsChanged && actorGovernance.value.canManageSettingsAndBudgets()) {
      syncWorkspaceSettingsToCloud()
    }
  }
}

internal fun MainViewModel.performSetMeasurementSystem(system: MeasurementSystemPreference) {
  if (!requireManageSettingsOrBudgets()) return
  if (_appSettings.value.measurementSystem != system) {
    val next = _appSettings.value.copy(measurementSystem = system)
    _appSettings.value = next
    persistMeasurementSystem(system)
    viewModelScope.launch {
      settingsStorageManager.saveAppSettings(next)
      syncWorkspaceSettingsToCloud()
    }
    showBanner("Ingredients switched to ${system.displayName} (${system.subtitle})")
  }
}

internal fun MainViewModel.performToggleDesignEdition() {
  val current = _appSettings.value.designEdition
  val nextEdition = if (current == UiDesignEdition.PREMIUM_EDITORIAL) {
    UiDesignEdition.MINIMALIST
  } else {
    UiDesignEdition.PREMIUM_EDITORIAL
  }
  val next = _appSettings.value.copy(designEdition = nextEdition)
  _appSettings.value = next
  viewModelScope.launch { settingsStorageManager.saveAppSettings(next) }
  showBanner("Switched to ${nextEdition.displayName} (${nextEdition.subtitle})")
}

internal fun MainViewModel.performCycleThemeMode() {
  val next = when (_appSettings.value.themeMode) {
    ThemeModePreference.SYSTEM -> ThemeModePreference.LIGHT
    ThemeModePreference.LIGHT -> ThemeModePreference.DARK
    ThemeModePreference.DARK -> ThemeModePreference.SYSTEM
  }
  setThemeMode(next)
}

internal fun MainViewModel.performSetThemeMode(mode: ThemeModePreference) {
  if (_appSettings.value.themeMode != mode) {
    val next = _appSettings.value.copy(themeMode = mode)
    _appSettings.value = next
    viewModelScope.launch { settingsStorageManager.saveAppSettings(next) }
    showBanner("Theme mode set to ${mode.displayName}")
  }
}

internal fun MainViewModel.performSetMoodTheme(mood: AppMoodTheme) {
  if (_appSettings.value.moodTheme != mood) {
    val next = _appSettings.value.copy(moodTheme = mood)
    _appSettings.value = next
    viewModelScope.launch { settingsStorageManager.saveAppSettings(next) }
    showBanner("Mood theme switched to ${mood.displayName}")
  }
}

fun MainViewModel.cycleMoodTheme() {
  val entries = AppMoodTheme.entries
  val currentIdx = entries.indexOf(_appSettings.value.moodTheme).coerceAtLeast(0)
  val nextMood = entries[(currentIdx + 1) % entries.size]
  performSetMoodTheme(nextMood)
}

fun MainViewModel.toggleSidebarPinnedItem(itemId: String) {
  val trimmed = itemId.trim()
  if (trimmed.isEmpty()) return
  val current = _appSettings.value.pinnedSidebarItemIds.toMutableSet()
  val added = if (current.contains(trimmed)) {
    current.remove(trimmed)
    false
  } else {
    current.add(trimmed)
    true
  }
  val next = _appSettings.value.copy(pinnedSidebarItemIdsCsv = current.joinToString(","))
  _appSettings.value = next
  viewModelScope.launch { settingsStorageManager.saveAppSettings(next) }
  showBanner(if (added) "Pinned to Quick Access" else "Removed from Quick Access")
}

fun MainViewModel.toggleSidebarCollapsedGroup(groupHeading: String) {
  val trimmed = groupHeading.trim()
  if (trimmed.isEmpty()) return
  val current = _appSettings.value.collapsedSidebarGroups.toMutableSet()
  if (current.contains(trimmed)) {
    current.remove(trimmed)
  } else {
    current.add(trimmed)
  }
  val next = _appSettings.value.copy(collapsedSidebarGroupsCsv = current.joinToString(","))
  _appSettings.value = next
  viewModelScope.launch { settingsStorageManager.saveAppSettings(next) }
}

fun MainViewModel.setSidebarCompactRailMode(compact: Boolean) {
  if (_appSettings.value.sidebarCompactRailMode != compact) {
    val next = _appSettings.value.copy(sidebarCompactRailMode = compact)
    _appSettings.value = next
    viewModelScope.launch { settingsStorageManager.saveAppSettings(next) }
  }
}

fun MainViewModel.setDesktopCompactDensity(compact: Boolean) {
  if (_appSettings.value.desktopCompactDensity != compact) {
    val next = _appSettings.value.copy(desktopCompactDensity = compact)
    _appSettings.value = next
    viewModelScope.launch { settingsStorageManager.saveAppSettings(next) }
    showBanner(if (compact) "Desktop Compact Density enabled" else "Desktop Comfortable Density enabled")
  }
}

fun MainViewModel.setShowKeyboardShortcutHints(show: Boolean) {
  if (_appSettings.value.showKeyboardShortcutHints != show) {
    val next = _appSettings.value.copy(showKeyboardShortcutHints = show)
    _appSettings.value = next
    viewModelScope.launch { settingsStorageManager.saveAppSettings(next) }
  }
}

fun MainViewModel.focusSingleSystemCategory(category: SystemCategoryId) {
  val next = _appSettings.value.copy(selectedSystemCategoriesCsv = category.name)
  _appSettings.value = next
  viewModelScope.launch { settingsStorageManager.saveAppSettings(next) }
  showBanner("Sidebar focused on ${category.displayName}")
}

fun MainViewModel.toggleSelectedSystemCategory(category: SystemCategoryId) {
  val current = _appSettings.value.selectedSystemCategories.toMutableSet()
  if (current.isEmpty()) {
    current.add(category)
  } else if (category in current) {
    current.remove(category)
  } else {
    current.add(category)
  }
  val csv = if (current.isEmpty() || current.size >= SystemCategoryId.entries.size) {
    ""
  } else {
    current.joinToString(",") { it.name }
  }
  val next = _appSettings.value.copy(selectedSystemCategoriesCsv = csv)
  _appSettings.value = next
  viewModelScope.launch { settingsStorageManager.saveAppSettings(next) }
}

fun MainViewModel.setSelectedSystemCategories(categories: Set<SystemCategoryId>) {
  val csv = if (categories.isEmpty() || categories.size >= SystemCategoryId.entries.size) {
    ""
  } else {
    categories.joinToString(",") { it.name }
  }
  val next = _appSettings.value.copy(selectedSystemCategoriesCsv = csv)
  _appSettings.value = next
  viewModelScope.launch { settingsStorageManager.saveAppSettings(next) }
  if (csv.isEmpty()) {
    showBanner("Showing all household categories in Sidebar")
  } else {
    showBanner("Sidebar customized to ${categories.size} selected ${if (categories.size == 1) "category" else "categories"}")
  }
}

fun MainViewModel.showAllSystemCategories() {
  if (_appSettings.value.selectedSystemCategoriesCsv.isNotEmpty()) {
    val next = _appSettings.value.copy(selectedSystemCategoriesCsv = "")
    _appSettings.value = next
    viewModelScope.launch { settingsStorageManager.saveAppSettings(next) }
    showBanner("All household categories restored to Sidebar")
  }
}

internal fun MainViewModel.performUpdateFoodBudget(newBudget: FoodBudget) {
  if (!requireManageSettingsOrBudgets()) return
  _foodBudget.value = newBudget
  viewModelScope.launch {
    settingsStorageManager.saveFoodBudget(newBudget)
    syncWorkspaceSettingsToCloud()
  }
}

internal suspend fun MainViewModel.performRearmAllAlarmsWithCountInternal(): MainViewModel.ArmedAlarmsBreakdown {
  val ctx = getApplication<Application>()
  val devPrefs = _deviceNotificationPrefs.value
  val remSettings = _reminderSettings.value
  val meals = suspendRunCatching { repository.allPlannedMeals.first() }.getOrDefault(plannedMeals.value)
  val recipesMap = suspendRunCatching { repository.allRecipes.first().associateBy { it.id } }
    .getOrDefault(recipes.value.associateBy { it.id })
  val mealsArmed = FamilyNotificationHelper.rearmAllMealAlarms(ctx, meals, recipesMap, remSettings, devPrefs)
  val currentEvents = suspendRunCatching { repository.getCurrentCalendarEventsSnapshot() }
    .getOrDefault(calendarEvents.value)
  val eventsArmed = FamilyNotificationHelper.rearmAllCalendarEventAlarms(ctx, currentEvents, remSettings, devPrefs)
  val currentChores = suspendRunCatching { repository.getCurrentChoresSnapshot() }.getOrDefault(chores.value)
  val choresArmed = FamilyNotificationHelper.rearmAllChoreAlarms(ctx, currentChores, remSettings.choreRemindersEnabled, devPrefs)
  val currentMaint = suspendRunCatching { repository.getCurrentMaintenanceTasksSnapshot() }
    .getOrDefault(maintenanceTasks.value)
  val maintArmed = FamilyNotificationHelper.rearmAllMaintenanceAlarms(ctx, currentMaint, remSettings.maintenanceRemindersEnabled, devPrefs)
  val currentBodyRoutines = suspendRunCatching { repository.getCurrentBodyCareRoutinesSnapshot() }
    .getOrDefault(bodyCareRoutines.value)
  val routinesArmed = FamilyNotificationHelper.rearmAllBodyRoutineAlarms(ctx, currentBodyRoutines, remSettings.bodyCareRemindersEnabled, devPrefs)
  val relArmed = FamilyNotificationHelper.rearmAllRelationshipAlarms(
    context = ctx,
    people = relationshipPeople.value,
    milestones = relationshipMilestones.value,
    externalContacts = externalContacts.value,
    settings = remSettings,
    devicePrefs = devPrefs,
    annualGiftBudgetCents = _foodBudget.value.annualGiftBudgetCents,
    currencySymbol = _foodBudget.value.currencySymbol.ifBlank { _appSettings.value.currencySymbol }
  )
  val morningSummary = NotificationEngine.buildDailyBriefingSummaryText(
    todayDateStr = _selectedDate.value,
    plannedMeals = meals,
    recipesMap = recipesMap,
    calendarEvents = currentEvents,
    chores = currentChores,
    maintenanceTasks = currentMaint,
    upcomingRelationshipsCount = upcomingRelationshipDates.value.size
  )
  val briefingsArmed = FamilyNotificationHelper.rearmDailyBriefingAlarms(ctx, devPrefs, morningSummary)
  return MainViewModel.ArmedAlarmsBreakdown(
    meals = mealsArmed,
    calendarEvents = eventsArmed,
    chores = choresArmed,
    maintenance = maintArmed,
    routines = routinesArmed,
    relationships = relArmed,
    briefings = briefingsArmed
  )
}

internal fun MainViewModel.performExportHouseholdBackup(uri: Uri) {
  viewModelScope.launch {
    val snapshot = HouseholdBackupSnapshot(
      householdName = _householdName.value,
      appSettings = _appSettings.value,
      reminderSettings = _reminderSettings.value,
      foodBudget = _foodBudget.value,
      recipes = repository.allRecipes.first(),
      plannedMeals = repository.allPlannedMeals.first(),
      familyMembers = repository.allMembers.first(),
      inventory = repository.allInventory.first(),
      inventoryMovements = repository.getCurrentMovementsSnapshot(),
      groceryItems = repository.allGroceryItems.first(),
      wasteRecords = repository.allWasteRecords.first(),
      wardrobeItems = repository.getCurrentWardrobeItemsSnapshot(),
      outfitPlans = repository.getCurrentOutfitPlansSnapshot(),
      wardrobeCapsules = repository.getCurrentWardrobeCapsulesSnapshot(),
      bodyCareRoutines = repository.getCurrentBodyCareRoutinesSnapshot(),
      bodyCareProducts = repository.getCurrentBodyCareProductsSnapshot(),
      bodyCareLogs = repository.getCurrentBodyCareLogsSnapshot(),
      chores = repository.getCurrentChoresSnapshot(),
      choreRewards = repository.getCurrentChoreRewardsSnapshot(),
      choreActivityLogs = repository.getCurrentChoreLogsSnapshot(),
      choreSupplies = repository.getCurrentChoreSuppliesSnapshot(),
      relationshipPeople = repository.getCurrentRelationshipPeopleSnapshot(),
      relationshipLinks = repository.getCurrentRelationshipLinksSnapshot(),
      relationshipInteractions = repository.getCurrentRelationshipInteractionsSnapshot(),
      relationshipMilestones = repository.getCurrentRelationshipMilestonesSnapshot(),
      externalContacts = repository.getCurrentExternalContactsSnapshot(),
      maintenanceTasks = repository.getCurrentMaintenanceTasksSnapshot(),
      maintenanceServiceLogs = repository.getCurrentMaintenanceServiceLogsSnapshot(),
      householdNotes = repository.getCurrentHouseholdNotesSnapshot(),
      calendarEvents = repository.getCurrentCalendarEventsSnapshot(),
      wishlistItems = repository.getCurrentWishlistItemsSnapshot(),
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
      routineRuns = repository.getCurrentRoutineRunsSnapshot(),
      financeProfiles = financeRepository.getProfilesSnapshot(),
      financeMoneyLocations = financeRepository.getMoneyLocationsSnapshot(),
      financeRecurringDeposits = financeRepository.getRecurringDepositsSnapshot(),
      financeAccountTransactions = financeRepository.getAccountTransactionsSnapshot(),
      financeRecurringExpenses = financeRepository.getRecurringExpensesSnapshot(),
      financeCreditCards = financeRepository.getCreditCardsSnapshot(),
      financeMilestones = financeRepository.getMilestonesSnapshot(),
      financeWishlistItems = financeRepository.getFinanceWishlistSnapshot(),
      financeGoalInstallments = financeRepository.getGoalInstallmentsSnapshot(),
      financeReminders = financeRepository.getRemindersSnapshot(),
      financeMonthlyCheckIns = financeRepository.getMonthlyCheckInsSnapshot(),
      homeBankAccounts = financeRepository.getHomeBankAccountsSnapshot(),
      homeBankTransferRequests = financeRepository.getHomeBankTransferRequestsSnapshot(),
      homeBankTransactions = financeRepository.getHomeBankTransactionsSnapshot(),
      homeBankRules = financeRepository.getHomeBankRulesSnapshot(),
      financeAccessMembers = financeRepository.getFinanceAccessMembersSnapshot(),
      financeGovernanceRules = financeRepository.getGovernanceRulesSnapshot()
    )
    StorageBackupManager.writeBackupToUri(getApplication(), uri, snapshot).fold(
      onSuccess = {
        val now = System.currentTimeMillis()
        lastBackupTimestampMillis = now
        settingsStorageManager.saveLastBackupTimestamp(now)
        refreshStorageAuditInternal()
        showBanner(
          "Exported full FamilyOS backup: ${snapshot.recipes.size} recipes, ${snapshot.chores.size} chores, ${snapshot.wardrobeItems.size} wardrobe, ${snapshot.financeMoneyLocations.size + snapshot.homeBankAccounts.size} finance accounts & ${snapshot.relationshipPeople.size + snapshot.externalContacts.size} relationships!"
        )
      },
      onFailure = { err ->
        showBanner("Backup export failed: ${err.message ?: "Unable to write file."}")
      }
    )
  }
}

internal fun MainViewModel.performImportHouseholdBackup(uri: Uri) {
  if (!actorGovernance.value.canResetData()) {
    showBanner("🔒 Only the Founding Creator or a Co-Admin can restore a full household backup.")
    return
  }
  viewModelScope.launch {
    StorageBackupManager.readBackupFromUri(getApplication(), uri).fold(
      onSuccess = { snapshot ->
        repository.restoreFromBackupSnapshot(snapshot)
        _appSettings.value = snapshot.appSettings
        _reminderSettings.value = snapshot.reminderSettings
        _foodBudget.value = snapshot.foodBudget
        persistMeasurementSystem(snapshot.appSettings.measurementSystem)
        settingsStorageManager.saveAllSettings(
          appSettings = snapshot.appSettings,
          reminderSettings = snapshot.reminderSettings,
          foodBudget = snapshot.foodBudget
        )
        val restoredHouseholdName = snapshot.householdName.trim()
        if (restoredHouseholdName.isNotBlank()) {
          _householdName.value = restoredHouseholdName
          val uid = (_authSessionState.value as? AuthSessionState.SignedIn)?.uid
          persistHouseholdName(uid, restoredHouseholdName)
        }
        rearmAllAlarmsInternal()
        refreshStorageAuditInternal()
        WidgetUpdateDispatcher.refreshAll(getApplication())
        launchCloudSync { hid, uids ->
          val access = _householdAccessState.value as? HouseholdAccessState.ApprovedMember
          if (restoredHouseholdName.isNotBlank() && access?.isCreator == true) {
            cloudHouseholdRepo.renameHousehold(hid, _householdInviteCode.value, restoredHouseholdName)
          }
          pushFullWorkspaceToCloudInternal(
            householdId = hid,
            memberUids = uids,
            deleteMissingRemote = true
          )
        }
        showBanner(
          "Restored backup & synced across devices: ${snapshot.recipes.size} recipes, ${snapshot.plannedMeals.size} meals & ${snapshot.inventory.size} items!"
        )
      },
      onFailure = { err ->
        showBanner("Backup restore failed: ${err.message ?: "Invalid backup JSON file."}")
      }
    )
  }
}

internal fun MainViewModel.performRefreshDeviceCalendarsAndImports() {
  viewModelScope.launch(Dispatchers.IO) {
    val ctx = getApplication<Application>()
    val calendars = TwoWayCalendarSyncManager.queryWritableDeviceCalendars(ctx)
    _deviceCalendars.value = calendars

    val currentPrefs = _calendarSyncPrefs.value
    val effectivePrefs = if (currentPrefs.selectedCalendarId <= 0L && calendars.isNotEmpty()) {
      val picked = calendars.first()
      currentPrefs.copy(selectedCalendarId = picked.calendarId, selectedCalendarName = picked.displayName).also {
        _calendarSyncPrefs.value = it
        settingsStorageManager.saveCalendarSyncPreferences(it)
      }
    } else currentPrefs

    if (effectivePrefs.twoWayImportEnabled && FamilyNotificationHelper.hasCalendarPermission(ctx)) {
      val imported = TwoWayCalendarSyncManager.importUpcomingDeviceEvents(
        context = ctx,
        selectedCalendarId = effectivePrefs.selectedCalendarId,
        windowDays = effectivePrefs.importWindowDays
      )
      _importedDeviceEvents.value = imported
      _calendarConflicts.value = TwoWayCalendarSyncManager.detectScheduleConflicts(
        deviceEvents = imported,
        familyEvents = calendarEvents.value,
        plannedMeals = plannedMeals.value,
        recipesMap = recipes.value.associateBy { it.id }
      )
    } else {
      _importedDeviceEvents.value = emptyList()
      _calendarConflicts.value = emptyList()
    }
  }
}

internal fun MainViewModel.performRunTwoWayCalendarSync() {
  if (_isCalendarSyncing.value) return
  viewModelScope.launch(Dispatchers.IO) {
    _isCalendarSyncing.value = true
    try {
      val ctx = getApplication<Application>()
      val prefs = _calendarSyncPrefs.value
      val report = TwoWayCalendarSyncManager.pushSelectedModulesToDeviceCalendar(
        context = ctx,
        syncPrefs = prefs,
        calendarEvents = calendarEvents.value,
        plannedMeals = plannedMeals.value,
        recipesMap = recipes.value.associateBy { it.id },
        familyMembers = familyMembers.value,
        upcomingRelationships = upcomingRelationshipDates.value,
        maintenanceTasks = maintenanceTasks.value,
        chores = chores.value,
        groceryItems = groceryItems.value,
        reminderSettings = _reminderSettings.value
      )
      val updatedPrefs = prefs.copy(
        selectedCalendarName = if (!report.usedPermissionlessFallback) report.calendarDisplayName else prefs.selectedCalendarName,
        lastSyncedAtMillis = if (!report.usedPermissionlessFallback) System.currentTimeMillis() else prefs.lastSyncedAtMillis,
        lastImportedCount = report.importedDeviceEventCount
      )
      _calendarSyncPrefs.value = updatedPrefs
      settingsStorageManager.saveCalendarSyncPreferences(updatedPrefs)

      if (!report.usedPermissionlessFallback && updatedPrefs.twoWayImportEnabled) {
        val imported = TwoWayCalendarSyncManager.importUpcomingDeviceEvents(
          context = ctx,
          selectedCalendarId = updatedPrefs.selectedCalendarId,
          windowDays = updatedPrefs.importWindowDays
        )
        _importedDeviceEvents.value = imported
        _calendarConflicts.value = TwoWayCalendarSyncManager.detectScheduleConflicts(
          deviceEvents = imported,
          familyEvents = calendarEvents.value,
          plannedMeals = plannedMeals.value,
          recipesMap = recipes.value.associateBy { it.id }
        )
      }
      showBanner(report.message)
    } finally {
      _isCalendarSyncing.value = false
    }
  }
}

internal fun MainViewModel.performImportDeviceEventIntoFamilyCalendar(imported: ImportedDeviceCalendarEvent) {
  saveCalendarEvent(
    FamilyCalendarEvent(
      title = imported.title,
      dateString = imported.dateString,
      startTime = imported.startTime,
      endTime = imported.endTime,
      allDay = imported.allDay,
      eventCategory = CalendarEventCategory.FAMILY,
      locationOrNote = imported.location.ifBlank { "Imported from ${imported.calendarDisplayName}" }
    )
  )
  showBanner("Imported \"${imported.title}\" into FamilyOS Calendar.")
}

internal fun MainViewModel.performExportHouseholdScheduleIcs(windowDays: Int) {
  viewModelScope.launch(Dispatchers.IO) {
    val ctx = getApplication<Application>()
    val exported = IcsCalendarExporter.exportHouseholdSchedule(
      householdName = _householdName.value.ifBlank { "FamilyOS" },
      windowDays = windowDays,
      syncPrefs = _calendarSyncPrefs.value,
      calendarEvents = calendarEvents.value,
      plannedMeals = plannedMeals.value,
      recipesMap = recipes.value.associateBy { it.id },
      upcomingRelationships = upcomingRelationshipDates.value,
      maintenanceTasks = maintenanceTasks.value,
      chores = chores.value,
      groceryItems = groceryItems.value,
      reminderSettings = _reminderSettings.value
    )
    if (exported.eventCount == 0) {
      showBanner("No upcoming schedule items found in the next ${windowDays}d to export.")
      return@launch
    }
    val result = IcsCalendarExporter.shareIcsFile(ctx, exported)
    showBanner(result.getOrElse { "Could not share .ics file: ${it.message}" })
  }
}

internal fun MainViewModel.performExportSingleCalendarEventIcs(event: FamilyCalendarEvent) {
  viewModelScope.launch(Dispatchers.IO) {
    val ctx = getApplication<Application>()
    val exported = IcsCalendarExporter.exportSingleCalendarEvent(
      event = event,
      leadMinutes = _reminderSettings.value.calendarEventLeadMinutes
    )
    val result = IcsCalendarExporter.shareIcsFile(ctx, exported)
    showBanner(result.getOrElse { "Could not share .ics file: ${it.message}" })
  }
}

internal fun MainViewModel.performSaveEmailRecipientPreset(preset: EmailRecipientPreset) {
  val current = _emailRecipientPresets.value.toMutableList()
  val idx = current.indexOfFirst { it.id == preset.id }
  if (idx >= 0) current[idx] = preset else current.add(preset)
  _emailRecipientPresets.value = current
  viewModelScope.launch {
    settingsStorageManager.saveEmailRecipientPresets(current)
    showBanner("Saved recipient preset \"${preset.label}\".")
  }
}

internal fun MainViewModel.performBuildHouseholdEmailDraft(template: EmailTemplateType): EmailDraftPreview {
  val emergencyLines = externalContacts.value
    .filter { it.isEmergencyContact }
    .map { c -> "${c.fullName} (${c.roleOrSpecialty.ifBlank { "Emergency" }}): ${c.phone.ifBlank { c.email }}" }
  val weeklySpendCents = groceryItems.value.sumOf { it.estimatedCostCents }
  val giftSpendCents = giftBudgetPlan.value.totalAllocatedCents
  val snapshot = HouseholdEmailComposerEngine.HouseholdEmailSnapshot(
    householdName = _householdName.value.ifBlank { "FamilyOS Home" },
    familyMembers = familyMembers.value,
    calendarEvents = calendarEvents.value,
    plannedMeals = plannedMeals.value,
    recipesMap = recipes.value.associateBy { it.id },
    groceryItems = groceryItems.value,
    inventory = inventory.value,
    chores = chores.value,
    maintenanceTasks = maintenanceTasks.value,
    upcomingRelationships = upcomingRelationshipDates.value,
    emergencyContactsSummary = emergencyLines,
    foodBudget = _foodBudget.value,
    weeklyFoodSpendCents = weeklySpendCents,
    annualGiftSpendCents = giftSpendCents,
    reminderSettings = _reminderSettings.value,
    financeSummary = financeCashFlowSummary.value,
    financeUnpaidBillsCount = financeRecurringExpenses.value.count { !it.paidThisMonth },
    homeBankBackingHealthy = homeBankBackingAudit.value.isFullyBacked
  )
  return HouseholdEmailComposerEngine.buildDraft(template, snapshot)
}

internal fun MainViewModel.performLaunchHouseholdEmailComposer(
  recipientsCsv: String,
  subject: String,
  body: String,
  attachPdf: Boolean,
  pdfSheetIds: List<String>,
  useInkSaverPdf: Boolean,
  attachIcs: Boolean,
  icsWindowDays: Int
) {
  viewModelScope.launch(Dispatchers.IO) {
    val ctx = getApplication<Application>()
    val attachments = mutableListOf<Uri>()

    if (attachPdf) {
      val sheets = pdfSheetIds.mapNotNull { id ->
        runCatching { PrintableSheetType.valueOf(id) }.getOrNull()
      }.ifEmpty {
        listOf(PrintableSheetType.WEEKLY_MEAL_SCHEDULE, PrintableSheetType.FAMILY_CALENDAR_NOTES)
      }
      val printSnapshot = buildHouseholdPrintSnapshot()
      val options = PrintRenderOptions(
        inkMode = if (useInkSaverPdf) PrintInkMode.INK_SAVER else PrintInkMode.COLOR,
        paperSize = PrintPaperSize.A4,
        dateWindowDays = icsWindowDays.coerceIn(7, 60),
        includeBrandingHeader = true
      )
      HouseholdPrintPacketEngine.writePacketPdfToCacheUri(
        context = ctx,
        packetTitle = subject.take(28).ifBlank { "Household_Briefing" },
        sheets = sheets,
        snapshot = printSnapshot,
        options = options
      ).onSuccess { uri -> attachments.add(uri) }
    }

    if (attachIcs) {
      val exported = IcsCalendarExporter.exportHouseholdSchedule(
        householdName = _householdName.value.ifBlank { "FamilyOS" },
        windowDays = icsWindowDays.coerceIn(1, 60),
        syncPrefs = _calendarSyncPrefs.value,
        calendarEvents = calendarEvents.value,
        plannedMeals = plannedMeals.value,
        recipesMap = recipes.value.associateBy { it.id },
        upcomingRelationships = upcomingRelationshipDates.value,
        maintenanceTasks = maintenanceTasks.value,
        chores = chores.value,
        groceryItems = groceryItems.value,
        reminderSettings = _reminderSettings.value
      )
      if (exported.eventCount > 0) {
        IcsCalendarExporter.writeIcsToCacheUri(ctx, exported).onSuccess { uri -> attachments.add(uri) }
      }
    }

    val recipientList = recipientsCsv
      .split(",", ";", "\n")
      .map { it.trim() }
      .filter { it.isNotBlank() }
      .distinct()

    val launchResult = HouseholdEmailComposerEngine.launchEmailWithAttachments(
      context = ctx,
      recipients = recipientList,
      subject = subject,
      body = body,
      attachmentUris = attachments
    )
    showBanner(launchResult.getOrElse { "Could not open email app: ${it.message}" })
  }
}
