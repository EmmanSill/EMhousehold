package com.example

import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.domain.FamilyNotificationHelper
import com.example.familyos.domain.HouseholdEmailComposerEngine
import com.example.familyos.domain.IcsCalendarExporter
import com.example.familyos.domain.NotificationEngine
import com.example.familyos.domain.ScopeFilter
import com.example.familyos.domain.TwoWayCalendarSyncManager
import com.example.familyos.domain.UpcomingRelationshipDate
import com.example.familyos.model.CalendarConflictWarning
import com.example.familyos.model.CalendarEventCategory
import com.example.familyos.model.CalendarSyncModulePreferences
import com.example.familyos.model.CareChannel
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.DeviceCalendarAccount
import com.example.familyos.model.DeviceNotificationPreferences
import com.example.familyos.model.EmailTemplateType
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.ImportedDeviceCalendarEvent
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.MaintenanceScheduleType
import com.example.familyos.model.MaintenanceSystemCategory
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.MealType
import com.example.familyos.model.MilestoneType
import com.example.familyos.model.NotificationSpaceKey
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrintableSheetType
import com.example.familyos.model.Recipe
import com.example.familyos.model.ReminderCategory
import com.example.familyos.model.ReminderSettings
import com.example.familyos.ui.screens.RemindersCalendarScreen
import com.example.ui.theme.MyApplicationTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CommunicationsCalendarNotificationsTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
  }

  private fun isoDateOffset(daysFromToday: Int): String {
    val cal = Calendar.getInstance().apply {
      add(Calendar.DAY_OF_YEAR, daysFromToday)
    }
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
  }

  @Test
  fun notificationChannelsAndGroupsRegisterAllTwelveChannels() {
    FamilyNotificationHelper.ensureNotificationChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    val expectedChannels = listOf(
      FamilyNotificationHelper.CHANNEL_MEAL_PREP,
      FamilyNotificationHelper.CHANNEL_EXPIRY_ALERTS,
      FamilyNotificationHelper.CHANNEL_GROCERY_TRIPS,
      FamilyNotificationHelper.CHANNEL_CALENDAR_EVENTS,
      FamilyNotificationHelper.CHANNEL_CHORE_REMINDERS,
      FamilyNotificationHelper.CHANNEL_HOME_MAINTENANCE,
      FamilyNotificationHelper.CHANNEL_WARDROBE_REMINDERS,
      FamilyNotificationHelper.CHANNEL_BODY_CARE_REMINDERS,
      FamilyNotificationHelper.CHANNEL_RELATIONSHIP_CARE,
      FamilyNotificationHelper.CHANNEL_BUDGET_ALERTS,
      FamilyNotificationHelper.CHANNEL_DAILY_BRIEFING,
      FamilyNotificationHelper.CHANNEL_HOUSEHOLD_UPDATES
    )
    val registeredIds = nm.notificationChannels.map { it.id }.toSet()
    expectedChannels.forEach { channelId ->
      assertTrue("Missing channel $channelId", channelId in registeredIds)
    }

    val expectedGroups = listOf(
      FamilyNotificationHelper.GROUP_KITCHEN,
      FamilyNotificationHelper.GROUP_CALENDAR,
      FamilyNotificationHelper.GROUP_CHORES,
      FamilyNotificationHelper.GROUP_WARDROBE_BODY_CARE,
      FamilyNotificationHelper.GROUP_RELATIONSHIPS,
      FamilyNotificationHelper.GROUP_BUDGET,
      FamilyNotificationHelper.GROUP_BRIEFINGS,
      FamilyNotificationHelper.GROUP_HOUSEHOLD_SYNC
    )
    val registeredGroupIds = nm.notificationChannelGroups.map { it.id }.toSet()
    expectedGroups.forEach { groupId ->
      assertTrue("Missing channel group $groupId", groupId in registeredGroupIds)
    }
  }

  @Test
  fun unifiedUpcomingQueueIncludesCalendarMaintenanceBudgetAndBriefings() {
    val tomorrow = isoDateOffset(1)
    val events = listOf(
      FamilyCalendarEvent(
        id = "ev_school",
        title = "Pediatric Dentist",
        dateString = tomorrow,
        startTime = "14:30",
        endTime = "15:30",
        eventCategory = CalendarEventCategory.APPOINTMENT,
        memberIds = listOf("m1"),
        memberNames = listOf("Maya")
      )
    )
    val maintenance = listOf(
      MaintenanceTask(
        id = "mt_hvac",
        title = "Replace HVAC Air Filter",
        systemCategory = MaintenanceSystemCategory.HVAC,
        scheduleType = MaintenanceScheduleType.SEASONAL,
        dueDateString = tomorrow,
        status = MaintenanceTaskStatus.SCHEDULED,
        assignedMemberId = "m1",
        assignedMemberName = "Maya"
      )
    )
    val budget = FoodBudget(
      weeklyBudgetCents = 20000,
      annualGiftBudgetCents = 50000,
      currencySymbol = "$"
    )
    val settings = ReminderSettings(
      calendarEventRemindersEnabled = true,
      calendarEventLeadMinutes = 30,
      maintenanceRemindersEnabled = true,
      budgetAlertsEnabled = true,
      budgetAlertThresholdPercent = 85
    )
    val devicePrefs = DeviceNotificationPreferences(
      morningBriefingEnabled = true,
      eveningBriefingEnabled = true,
      weeklyEmailReminderEnabled = true
    )

    val queue = NotificationEngine.buildUnifiedUpcomingQueue(
      plannedMeals = emptyList(),
      recipesMap = emptyMap(),
      inventory = emptyList(),
      groceryItems = emptyList(),
      chores = emptyList(),
      wardrobeItems = emptyList(),
      bodyCareRoutines = emptyList(),
      bodyCareProducts = emptyList(),
      reminderSettings = settings,
      devicePrefs = devicePrefs,
      calendarEvents = events,
      maintenanceTasks = maintenance,
      foodBudget = budget,
      weeklyFoodSpendCents = 18500, // 92.5% -> above 85% threshold
      annualGiftSpendCents = 46000  // 92% -> above 85% threshold
    )

    assertTrue(queue.any { it.category == ReminderCategory.CALENDAR_EVENT && it.spaceKey == NotificationSpaceKey.CALENDAR })
    assertTrue(queue.any { it.category == ReminderCategory.HOME_MAINTENANCE && it.spaceKey == NotificationSpaceKey.MAINTENANCE })
    assertTrue(queue.any { it.category == ReminderCategory.BUDGET_WARNING && it.spaceKey == NotificationSpaceKey.BUDGET && it.id.contains("food") })
    assertTrue(queue.any { it.category == ReminderCategory.BUDGET_WARNING && it.spaceKey == NotificationSpaceKey.BUDGET && it.id.contains("gift") })
    assertTrue(queue.any { it.category == ReminderCategory.DAILY_BRIEFING && it.id == "rem_daily_briefing_morning" })
    assertTrue(queue.any { it.category == ReminderCategory.DAILY_BRIEFING && it.id == "rem_daily_briefing_evening" })
    assertTrue(queue.any { it.category == ReminderCategory.DAILY_BRIEFING && it.id == "rem_weekly_email_prompt" })

    // Verify per-space device mutes filter out Calendar, Maintenance & Budget
    val mutedPrefs = devicePrefs.copy(
      calendarAlertsEnabled = false,
      maintenanceAlertsEnabled = false,
      budgetAlertsEnabled = false
    )
    val filteredQueue = NotificationEngine.buildUnifiedUpcomingQueue(
      plannedMeals = emptyList(),
      recipesMap = emptyMap(),
      inventory = emptyList(),
      groceryItems = emptyList(),
      chores = emptyList(),
      wardrobeItems = emptyList(),
      bodyCareRoutines = emptyList(),
      bodyCareProducts = emptyList(),
      reminderSettings = settings,
      devicePrefs = mutedPrefs,
      calendarEvents = events,
      maintenanceTasks = maintenance,
      foodBudget = budget,
      weeklyFoodSpendCents = 18500,
      annualGiftSpendCents = 46000
    )
    assertFalse(filteredQueue.any { it.spaceKey == NotificationSpaceKey.CALENDAR })
    assertFalse(filteredQueue.any { it.spaceKey == NotificationSpaceKey.MAINTENANCE })
    assertFalse(filteredQueue.any { it.spaceKey == NotificationSpaceKey.BUDGET })
  }

  @Test
  fun scopeFilterRespectsMyTasksOnlyForCalendarAndMaintenance() {
    val myOnlyPrefs = DeviceNotificationPreferences(
      myTasksOnlyOnDevice = true,
      activeFilterMemberId = "m1",
      activeFilterMemberName = "Maya"
    )
    val myEvent = FamilyCalendarEvent(
      id = "e1",
      title = "My Meeting",
      dateString = isoDateOffset(1),
      memberIds = listOf("m1")
    )
    val otherEvent = FamilyCalendarEvent(
      id = "e2",
      title = "Alex Soccer",
      dateString = isoDateOffset(1),
      memberIds = listOf("m2")
    )
    val sharedEvent = FamilyCalendarEvent(
      id = "e3",
      title = "Family Dinner",
      dateString = isoDateOffset(1),
      memberIds = emptyList()
    )

    assertTrue(ScopeFilter.shouldNotifyCalendarEvent(myEvent, myOnlyPrefs))
    assertFalse(ScopeFilter.shouldNotifyCalendarEvent(otherEvent, myOnlyPrefs))
    assertTrue(ScopeFilter.shouldNotifyCalendarEvent(sharedEvent, myOnlyPrefs))

    val myTask = MaintenanceTask(id = "t1", title = "Filter", dueDateString = isoDateOffset(1), assignedMemberId = "m1")
    val otherTask = MaintenanceTask(id = "t2", title = "Roof", dueDateString = isoDateOffset(1), assignedMemberId = "m2")
    assertTrue(ScopeFilter.shouldNotifyMaintenanceTask(myTask, myOnlyPrefs))
    assertFalse(ScopeFilter.shouldNotifyMaintenanceTask(otherTask, myOnlyPrefs))
  }

  @Test
  fun emailComposerBuildsAllSixTemplatesWithValidPrintSheetsAndEmptySafety() {
    val tomorrow = isoDateOffset(1)
    val sampleRecipe = Recipe(
      id = "r1",
      title = "Herb Roast Chicken",
      description = "Family favorite roast chicken",
      category = com.example.familyos.model.RecipeCategory.DINNER,
      prepTimeMinutes = 15,
      cookTimeMinutes = 45,
      servings = 4
    )
    val richSnapshot = HouseholdEmailComposerEngine.HouseholdEmailSnapshot(
      householdName = "Rivera Home",
      familyMembers = listOf(FamilyMember(id = "m1", name = "Maya", role = "Parent")),
      calendarEvents = listOf(
        FamilyCalendarEvent(
          id = "e1",
          title = "Piano Recital",
          dateString = tomorrow,
          startTime = "16:00",
          endTime = "17:00",
          locationOrNote = "Music Hall"
        )
      ),
      plannedMeals = listOf(
        PlannedMeal(id = "pm1", dateString = tomorrow, mealType = MealType.DINNER, customTitle = "Herb Roast Chicken", recipeId = "r1")
      ),
      recipesMap = mapOf("r1" to sampleRecipe),
      groceryItems = listOf(
        GroceryItem(id = "g1", name = "Olive Oil", quantity = 1.0, unit = "bottle", category = InventoryCategory.PANTRY, estimatedCostCents = 1200)
      ),
      inventory = emptyList(),
      chores = listOf(
        HouseholdChore(id = "c1", title = "Unload Dishwasher", dueDateString = tomorrow, status = ChoreStatus.PENDING)
      ),
      maintenanceTasks = listOf(
        MaintenanceTask(id = "mt1", title = "Check Smoke Detectors", dueDateString = tomorrow, status = MaintenanceTaskStatus.SCHEDULED)
      ),
      upcomingRelationships = listOf(
        UpcomingRelationshipDate(
          id = "rel1",
          title = "Grandma Elena's Birthday",
          personId = "p1",
          personName = "Grandma Elena",
          milestoneType = MilestoneType.BIRTHDAY,
          originalDateString = "1954-12-03",
          nextOccurrenceDateString = tomorrow,
          daysUntil = 1,
          yearsCount = 72,
          preferredCareChannel = CareChannel.CALL,
          perGiftAmountCents = 5000,
          giftIdeas = "Tea sampler",
          phone = "555-0199",
          email = "elena@example.com",
          milestoneId = "ms1"
        )
      ),
      emergencyContactsSummary = listOf("Dr. Lin (Pediatrician): 555-0100"),
      foodBudget = FoodBudget(weeklyBudgetCents = 15000, annualGiftBudgetCents = 50000, currencySymbol = "$"),
      weeklyFoodSpendCents = 12000,
      annualGiftSpendCents = 25000
    )

    val validSheetNames = PrintableSheetType.entries.map { it.name }.toSet()
    EmailTemplateType.entries.forEach { template ->
      val draft = HouseholdEmailComposerEngine.buildDraft(template, richSnapshot)
      assertTrue("Subject blank for $template", draft.subject.isNotBlank())
      assertTrue("Body blank for $template", draft.body.isNotBlank())
      assertTrue("Household name missing for $template", draft.subject.contains("Rivera Home") || draft.body.contains("Rivera Home"))
      draft.suggestedPdfSheetIds.forEach { sheetId ->
        assertTrue("Invalid sheet id $sheetId for $template", sheetId in validSheetNames)
      }
    }

    // Verify empty-state resilience across all 6 templates
    val emptySnapshot = HouseholdEmailComposerEngine.HouseholdEmailSnapshot(householdName = "Quiet Home")
    EmailTemplateType.entries.forEach { template ->
      val draft = HouseholdEmailComposerEngine.buildDraft(template, emptySnapshot)
      assertTrue(draft.subject.isNotBlank())
      assertTrue(draft.body.isNotBlank())
    }
  }

  @Test
  fun icsExporterGeneratesValidRfc5545CalendarWithEscapingAndYearlyRecurrence() {
    val tomorrow = isoDateOffset(1)
    val exported = IcsCalendarExporter.exportHouseholdSchedule(
      householdName = "Rivera, Family; Home",
      windowDays = 14,
      syncPrefs = CalendarSyncModulePreferences(
        syncFamilyEvents = true,
        syncPlannedMeals = true,
        syncRelationships = true,
        syncHomeMaintenance = true,
        syncChores = true,
        syncGroceryTrip = true
      ),
      calendarEvents = listOf(
        FamilyCalendarEvent(
          id = "ev1",
          title = "School, Pick-up; Gate A",
          dateString = tomorrow,
          startTime = "15:00",
          endTime = "15:30",
          locationOrNote = "North Wing, Bldg 2\nGate B"
        )
      ),
      plannedMeals = listOf(
        PlannedMeal(id = "pm1", dateString = tomorrow, mealType = MealType.DINNER, customTitle = "Taco Night")
      ),
      recipesMap = emptyMap(),
      upcomingRelationships = listOf(
        UpcomingRelationshipDate(
          id = "rel1",
          title = "Sam's Birthday",
          personId = "p1",
          personName = "Sam",
          milestoneType = MilestoneType.BIRTHDAY,
          originalDateString = "1996-12-03",
          nextOccurrenceDateString = tomorrow,
          daysUntil = 1,
          yearsCount = 30,
          preferredCareChannel = CareChannel.WHATSAPP,
          perGiftAmountCents = 4000,
          giftIdeas = "Coffee beans",
          milestoneId = "ms1"
        )
      ),
      maintenanceTasks = listOf(
        MaintenanceTask(id = "mt1", title = "Flush Water Heater", dueDateString = tomorrow, status = MaintenanceTaskStatus.SCHEDULED)
      ),
      chores = listOf(
        HouseholdChore(id = "c1", title = "Take Out Recycling", dueDateString = tomorrow, status = ChoreStatus.PENDING)
      ),
      groceryItems = listOf(
        GroceryItem(id = "g1", name = "Milk", quantity = 1.0, unit = "gal", category = InventoryCategory.DAIRY)
      ),
      reminderSettings = ReminderSettings()
    )

    assertTrue(exported.eventCount >= 5)
    assertTrue(exported.icsContent.startsWith("BEGIN:VCALENDAR\r\n"))
    assertTrue(exported.icsContent.trimEnd().endsWith("END:VCALENDAR"))
    assertTrue(exported.icsContent.contains("BEGIN:VEVENT\r\n"))
    assertTrue(exported.icsContent.contains("BEGIN:VALARM\r\n"))
    assertTrue(exported.icsContent.contains("RRULE:FREQ=YEARLY\r\n"))
    assertTrue(exported.icsContent.contains("School\\, Pick-up\\; Gate A"))
    assertTrue(exported.icsContent.contains("North Wing\\, Bldg 2\\nGate B"))
  }

  @Test
  fun twoWayCalendarSyncDetectsOverlapsAndRecognizesSyncTags() {
    val tomorrow = isoDateOffset(1)
    val cal = Calendar.getInstance().apply {
      add(Calendar.DAY_OF_YEAR, 1)
      set(Calendar.HOUR_OF_DAY, 14)
      set(Calendar.MINUTE, 15)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val startMs = cal.timeInMillis
    val endMs = startMs + 60L * 60_000L

    val syncTag = TwoWayCalendarSyncManager.buildSyncTag("event", "ev_123")
    assertEquals("[FamilyOS-Sync:event:ev_123]", syncTag)
    assertTrue(TwoWayCalendarSyncManager.isFamilyOsOriginatedDescription("Notes\n$syncTag"))
    assertFalse(TwoWayCalendarSyncManager.isFamilyOsOriginatedDescription("Personal Dentist Visit"))

    val familyEvent = FamilyCalendarEvent(
      id = "ev_overlap",
      title = "Soccer Carpool",
      dateString = tomorrow,
      startTime = "14:00",
      endTime = "15:00"
    )
    val externalEvent = ImportedDeviceCalendarEvent(
      deviceEventId = 9001L,
      calendarId = 1L,
      calendarDisplayName = "Work Calendar",
      title = "Client Standup",
      dateString = tomorrow,
      startTime = "14:15",
      endTime = "15:15",
      allDay = false,
      startEpochMillis = startMs,
      endEpochMillis = endMs
    )

    val conflicts = TwoWayCalendarSyncManager.detectScheduleConflicts(
      deviceEvents = listOf(externalEvent),
      familyEvents = listOf(familyEvent),
      plannedMeals = emptyList()
    )
    assertEquals(1, conflicts.size)
    assertEquals("Soccer Carpool", conflicts.first().familyItemTitle)
    assertEquals("Client Standup", conflicts.first().deviceEventTitle)
  }

  @Test
  fun unifiedPlannerHubSwitchesAcrossAllFourTabsAndHandlesPermissionlessExports() {
    var exportedWindowDays = -1
    var sentEmailSubject = ""

    composeTestRule.setContent {
      MyApplicationTheme {
        RemindersCalendarScreen(
          plannedMeals = emptyList(),
          recipes = emptyList(),
          inventory = emptyList(),
          groceryItems = emptyList(),
          chores = emptyList(),
          wardrobeItems = emptyList(),
          bodyCareRoutines = emptyList(),
          bodyCareProducts = emptyList(),
          familyMembers = listOf(FamilyMember(id = "m1", name = "Maya", role = "Parent")),
          activePersonName = "Maya",
          bodyCareExpiryWarningDays = 30,
          reminderSettings = ReminderSettings(),
          deviceNotificationPrefs = DeviceNotificationPreferences(),
          notificationRecords = emptyList(),
          unreadNotificationCount = 0,
          onUpdateSettings = {},
          onUpdateDeviceNotificationPrefs = {},
          onUpdateMealLeadTime = { _, _ -> },
          onMarkMealCalendarSynced = {},
          onRearmAllAlarms = {},
          onMarkNotificationRead = {},
          onMarkAllNotificationsRead = {},
          onDeleteNotificationRecord = {},
          onClearReadNotifications = {},
          onSnoozeNotificationRecord = {},
          onCompleteNotificationRecord = {},
          onSendTestNotification = { _, _ -> },
          onOpenDeepLink = {},
          onShowBanner = {},
          onBack = {},
          deviceCalendars = listOf(
            DeviceCalendarAccount(
              calendarId = 1L,
              displayName = "Family Google Calendar",
              accountName = "maya@example.com",
              accountType = "com.google",
              colorInt = 0xFF4285F4.toInt(),
              isPrimary = true
            )
          ),
          calendarConflicts = listOf(
            CalendarConflictWarning(
              dateString = isoDateOffset(1),
              deviceEventTitle = "Team Call",
              familyItemTitle = "Dinner Prep",
              timeWindowLabel = "18:00–19:00"
            )
          ),
          onExportIcsWindow = { days -> exportedWindowDays = days },
          onSendHouseholdEmail = { _, subject, _, _, _, _, _, _ -> sentEmailSubject = subject }
        )
      }
    }

    // Tab 0: Calendar & Sync -> open Two-Way Sync & .ics sub-mode and tap 14-day .ics export
    composeTestRule.onNodeWithTag("calendar_sub_two_way_sync").performClick()
    composeTestRule.onNodeWithTag("cal_export_ics_14d_btn").performScrollTo().performClick()
    assertEquals(14, exportedWindowDays)

    // Tab 1: Alerts & Inbox
    composeTestRule.onNodeWithTag("notif_tab_alerts").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("notif_tab_upcoming").assertIsDisplayed()
    composeTestRule.onNodeWithTag("notif_tab_inbox").performClick()
    composeTestRule.onNodeWithTag("alerts_lazy_list").performScrollToNode(
      androidx.compose.ui.test.hasTestTag("notif_inbox_filter_all")
    )
    composeTestRule.onNodeWithTag("notif_inbox_filter_all").assertIsDisplayed()

    // Tab 2: Email Composer -> switch template & send
    composeTestRule.onNodeWithTag("notif_tab_email").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("email_template_grocery_restock").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("email_send_launcher_button").performScrollTo().performClick()
    assertTrue("Expected email subject to be populated", sentEmailSubject.isNotBlank())

    // Tab 3: Controls & Lab
    composeTestRule.onNodeWithTag("notif_tab_controls").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("notif_tab_controls").assertIsDisplayed()
  }
}
