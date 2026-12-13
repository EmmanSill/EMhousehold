package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.local.HouseholdBackupSnapshot
import com.example.familyos.data.remote.RoutineCloudPayloadMapper
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.domain.AiRoutineArchitectEngine
import com.example.familyos.domain.HouseholdPrintPacketEngine
import com.example.familyos.domain.RoutineEngine
import com.example.familyos.model.BodyCarePeriod
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdPrintDataSnapshot
import com.example.familyos.model.HouseholdRoutine
import com.example.familyos.model.MealType
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.PrintInkMode
import com.example.familyos.model.PrintPaperSize
import com.example.familyos.model.PrintRenderOptions
import com.example.familyos.model.PrintableSheetType
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.RoutineAiUiState
import com.example.familyos.model.RoutineApprovalStatus
import com.example.familyos.model.RoutineFocusRunnerState
import com.example.familyos.model.RoutineLiveStepStatus
import com.example.familyos.model.RoutineRecurrence
import com.example.familyos.model.RoutineRunLog
import com.example.familyos.model.RoutineStep
import com.example.familyos.model.RoutineTargetSpace
import com.example.familyos.model.RoutineTimeBlock
import com.example.familyos.model.StudyArea
import com.example.familyos.ui.screens.RoutineEditorDialog
import com.example.familyos.ui.screens.RoutineFocusRunnerDialog
import com.example.familyos.ui.screens.RoutineTargetCatalog
import com.example.familyos.ui.screens.RoutinesHubScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.DayOfWeek
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RoutineSystemTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
  }

  @Test
  fun migration26To27_createsRoutineTablesWithoutDataLoss_andPersistsCrudAndBackup() = runBlocking {
    val dbFile = context.getDatabasePath("test_mig_26_27_routines.db")
    dbFile.parentFile?.mkdirs()
    dbFile.delete()

    val preSqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
    try {
      preSqlite.execSQL("CREATE TABLE planned_meals (id TEXT NOT NULL PRIMARY KEY, dateString TEXT NOT NULL)")
      preSqlite.execSQL("INSERT INTO planned_meals VALUES ('meal_keep_27', '2026-12-05')")
      preSqlite.version = 26
    } finally {
      preSqlite.close()
    }

    val openHelper: SupportSQLiteOpenHelper = FrameworkSQLiteOpenHelperFactory().create(
      SupportSQLiteOpenHelper.Configuration.builder(context)
        .name(dbFile.absolutePath)
        .callback(object : SupportSQLiteOpenHelper.Callback(27) {
          override fun onCreate(db: SupportSQLiteDatabase) = Unit
          override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
            AppDatabase.MIGRATION_26_27.migrate(db)
          }
        })
        .build()
    )
    try {
      val migrated = openHelper.writableDatabase
      migrated.query("SELECT id FROM planned_meals WHERE id = 'meal_keep_27'").use { cursor ->
        assertTrue(cursor.moveToFirst())
      }
      migrated.query("PRAGMA index_list(`household_routines`)").use { idx ->
        val names = mutableListOf<String>()
        val col = idx.getColumnIndex("name")
        while (idx.moveToNext()) if (col >= 0) names += idx.getString(col)
        assertTrue(names.contains("index_household_routines_timeBlock"))
        assertTrue(names.contains("index_household_routines_isTemplate"))
        assertTrue(names.contains("index_household_routines_archived"))
        assertTrue(names.contains("index_household_routines_updatedAtMillis"))
      }
      migrated.query("PRAGMA index_list(`routine_runs`)").use { idx ->
        val names = mutableListOf<String>()
        val col = idx.getColumnIndex("name")
        while (idx.moveToNext()) if (col >= 0) names += idx.getString(col)
        assertTrue(names.contains("index_routine_runs_routineId"))
        assertTrue(names.contains("index_routine_runs_timestampMillis"))
      }
    } finally {
      openHelper.close()
      dbFile.delete()
    }

    val db = AppDatabase.createInMemoryDatabase(context)
    val repo = MealPlanningRepository(db, context)
    try {
      val routine = HouseholdRoutine(
        id = "rtn_persist_1",
        title = "Evening Kitchen Reset",
        timeBlock = RoutineTimeBlock.EVENING,
        scheduledTime = "20:00",
        recurrence = RoutineRecurrence.DAILY,
        steps = listOf(
          RoutineStep(
            id = "rs_1",
            title = "Start dishwasher",
            estimatedSeconds = 180,
            targetSpace = RoutineTargetSpace.CHORE
          )
        ),
        gamificationEnabled = true,
        pointsReward = 25,
        privateItem = false
      )
      val run = RoutineRunLog(
        id = "rrun_persist_1",
        routineId = "rtn_persist_1",
        routineTitle = "Evening Kitchen Reset",
        timeBlock = RoutineTimeBlock.EVENING,
        cycleKey = "2026-12-05",
        completedStepCount = 1,
        totalStepCount = 1,
        completionPercent = 100,
        durationSecondsSpent = 160,
        pointsAwarded = 25
      )
      repo.saveRoutine(routine)
      repo.saveRoutineRun(run)

      assertEquals(1, repo.getCurrentRoutinesSnapshot().size)
      assertEquals(1, repo.getCurrentRoutineRunsSnapshot().size)

      val snapshot = HouseholdBackupSnapshot(
        householdName = "Rivera Home",
        routines = repo.getCurrentRoutinesSnapshot(),
        routineRuns = repo.getCurrentRoutineRunsSnapshot()
      )
      repo.wipeAllUserData()
      assertTrue(repo.getCurrentRoutinesSnapshot().isEmpty())

      repo.restoreFromBackupSnapshot(snapshot)
      assertEquals("Evening Kitchen Reset", repo.getCurrentRoutinesSnapshot().first().title)
      assertEquals("rrun_persist_1", repo.getCurrentRoutineRunsSnapshot().first().id)
    } finally {
      db.close()
    }
  }

  @Test
  fun routineEngine_cycleReset_streaks_parentApproval_andCrossSpaceLiveStatusWork() {
    val monday = LocalDate.of(2026, 12, 7) // Monday
    assertEquals("2026-12-07", RoutineEngine.currentCycleKey(RoutineRecurrence.DAILY, monday))
    assertEquals("2026-W50", RoutineEngine.currentCycleKey(RoutineRecurrence.WEEKLY, monday))
    assertEquals("2026-12", RoutineEngine.currentCycleKey(RoutineRecurrence.MONTHLY, monday))
    assertEquals("2026-WINTER", RoutineEngine.currentCycleKey(RoutineRecurrence.SEASONAL, monday))

    val weekdayRoutine = HouseholdRoutine(
      id = "rtn_weekday",
      title = "School Morning Launch",
      recurrence = RoutineRecurrence.WEEKDAYS,
      lastResetCycleKey = "2026-12-04",
      gamificationEnabled = true,
      pointsReward = 30,
      requiresApproval = true,
      steps = listOf(
        RoutineStep(id = "s1", title = "Make bed", checked = true, sortOrder = 0),
        RoutineStep(id = "s2", title = "Pack backpack", checked = false, sortOrder = 1)
      )
    )
    assertTrue(RoutineEngine.isScheduledForDate(weekdayRoutine, monday))
    assertFalse(RoutineEngine.isScheduledForDate(weekdayRoutine, monday.with(DayOfWeek.SUNDAY)))
    assertTrue(RoutineEngine.shouldAutoReset(weekdayRoutine, monday))

    // Auto reset archives partial progress & clears steps
    val resetResult = RoutineEngine.resetRoutineForCycle(
      routine = weekdayRoutine,
      newCycleKey = "2026-12-07",
      actorMemberId = "m1",
      actorName = "Alice"
    )
    assertNotNull(resetResult.runLog)
    assertEquals(1, resetResult.runLog?.completedStepCount)
    assertEquals(0, resetResult.routine.completedStepCount)
    assertEquals("2026-12-07", resetResult.routine.lastResetCycleKey)

    // Complete remaining steps -> enters AWAITING_APPROVAL (no premature points until parent signs off)
    val step1 = RoutineEngine.toggleStep(resetResult.routine, "s1", "m3", "Leo", nowDate = monday)
    val step2 = RoutineEngine.toggleStep(step1.routine, "s2", "m3", "Leo", nowDate = monday)
    assertTrue(step2.newlyCompleted)
    assertEquals(RoutineApprovalStatus.AWAITING_APPROVAL, step2.routine.approvalStatus)
    assertEquals(0, step2.pointsAwarded)

    // Parent approves -> awards points & increments streak
    val approved = RoutineEngine.approveRoutine(
      routine = step2.routine,
      approverName = "Maya",
      approvalNote = "Super tidy!",
      completedByMemberId = "m3",
      completedByMemberName = "Leo",
      nowDate = monday
    )
    assertEquals(RoutineApprovalStatus.APPROVED, approved.routine.approvalStatus)
    assertEquals(30, approved.pointsAwarded)
    assertEquals(1, approved.routine.streakCount)

    // Live cross-space resolution checks across linked FamilyOS modules
    val recipe = Recipe(
      id = "rec_1",
      title = "Oatmeal Bowls",
      description = "Warm oats",
      category = RecipeCategory.BREAKFAST,
      prepTimeMinutes = 5,
      cookTimeMinutes = 10,
      servings = 4
    )
    val meal = PlannedMeal(
      id = "meal_1",
      dateString = monday.toString(),
      mealType = MealType.BREAKFAST,
      recipeId = "rec_1",
      prepStatus = PrepStatus.SERVED
    )
    val chore = HouseholdChore(
      id = "chore_1",
      title = "Empty dishwasher",
      dueDateString = monday.toString(),
      status = ChoreStatus.COMPLETED
    )
    val bodyCare = BodyCareRoutine(
      id = "bc_1",
      title = "AM Sunscreen",
      period = BodyCarePeriod.MORNING,
      lastCompletedDate = monday.toString()
    )
    val outfit = OutfitPlan(
      id = "out_1",
      title = "Monday School Kit",
      dateString = monday.toString()
    )
    val study = StudyArea(id = "study_1", name = "Math Focus")
    val task = ProjectTask(
      id = "pt_1",
      projectId = "p1",
      goalId = "g1",
      title = "Order mulch",
      status = com.example.familyos.model.TaskStatus.DONE
    )
    val checklist = HouseholdChecklist(id = "chk_1", title = "Backpack Check")
    val contact = RelationshipPerson(id = "rel_1", fullName = "Grandma Rose")
    val cal = FamilyCalendarEvent(id = "cal_1", title = "Soccer Practice", dateString = monday.toString(), startTime = "16:30")

    val mealStatus = RoutineEngine.resolveStepLiveStatus(
      step = RoutineStep(title = "Prep breakfast", targetSpace = RoutineTargetSpace.KITCHEN_MEAL_PREP, targetEntityId = "meal_1"),
      todayDateStr = monday.toString(),
      todayEpochDay = monday.toEpochDay(),
      plannedMeals = listOf(meal),
      recipesById = mapOf("rec_1" to recipe)
    )
    assertTrue(mealStatus.isLinkedEntityLiveCompleted)

    val choreStatus = RoutineEngine.resolveStepLiveStatus(
      step = RoutineStep(title = "Dishwasher", targetSpace = RoutineTargetSpace.CHORE, targetEntityId = "chore_1"),
      chores = listOf(chore)
    )
    assertTrue(choreStatus.isLinkedEntityLiveCompleted)

    val bcStatus = RoutineEngine.resolveStepLiveStatus(
      step = RoutineStep(title = "Sunscreen", targetSpace = RoutineTargetSpace.BODY_CARE_RITUAL, targetEntityId = "bc_1"),
      todayDateStr = monday.toString(),
      bodyCareRoutines = listOf(bodyCare)
    )
    assertTrue(bcStatus.isLinkedEntityLiveCompleted)

    val outfitStatus = RoutineEngine.resolveStepLiveStatus(
      step = RoutineStep(title = "Outfit", targetSpace = RoutineTargetSpace.WARDROBE_OUTFIT, targetEntityId = "out_1"),
      todayDateStr = monday.toString(),
      outfitPlans = listOf(outfit)
    )
    assertTrue(outfitStatus.linkedTargetExists)

    val studyStatus = RoutineEngine.resolveStepLiveStatus(
      step = RoutineStep(title = "Math block", targetSpace = RoutineTargetSpace.LIBRARY_STUDY, targetEntityId = "study_1"),
      studyAreas = listOf(study)
    )
    assertTrue(studyStatus.linkedTargetExists)

    val taskStatus = RoutineEngine.resolveStepLiveStatus(
      step = RoutineStep(title = "Project step", targetSpace = RoutineTargetSpace.GOAL_PROJECT_TASK, targetEntityId = "pt_1"),
      projectTasks = listOf(task)
    )
    assertTrue(taskStatus.isLinkedEntityLiveCompleted)

    val chkStatus = RoutineEngine.resolveStepLiveStatus(
      step = RoutineStep(title = "Checklist", targetSpace = RoutineTargetSpace.CHECKLIST, targetEntityId = "chk_1"),
      checklists = listOf(checklist)
    )
    assertTrue(chkStatus.linkedTargetExists)

    val relStatus = RoutineEngine.resolveStepLiveStatus(
      step = RoutineStep(title = "Call Grandma", targetSpace = RoutineTargetSpace.RELATIONSHIP_CHECKIN, targetEntityId = "rel_1"),
      relationshipPeople = listOf(contact)
    )
    assertTrue(relStatus.linkedTargetExists)

    val calStatus = RoutineEngine.resolveStepLiveStatus(
      step = RoutineStep(title = "Calendar check", targetSpace = RoutineTargetSpace.CALENDAR_EVENT, targetEntityId = "cal_1"),
      todayDateStr = monday.toString(),
      calendarEvents = listOf(cal)
    )
    assertTrue(calStatus.linkedTargetExists)
  }

  @Test
  fun aiRoutineArchitectParser_andCloudPrivacyMapper_preserveAllFields() {
    val fencedJson = """
      ```json
      {
        "title": "Sunday Reset & Meal Prep",
        "description": "Prep pantry, laundry, and weekly calendar together.",
        "timeBlock": "WEEKEND_SEASONAL",
        "scheduledTime": "16:00",
        "recurrence": "WEEKLY",
        "daysOfWeek": [7],
        "gamificationSuggested": true,
        "pointsReward": 45,
        "requiresApproval": false,
        "steps": [
          {
            "title": "Audit fridge & pantry staples",
            "notes": "Flag low milk and produce",
            "estimatedMinutes": 10,
            "targetSpace": "KITCHEN_PANTRY_CHECK"
          },
          {
            "title": "Prep Monday outfits",
            "estimatedMinutes": 8,
            "targetSpace": "WARDROBE_OUTFIT"
          },
          {
            "title": "Evening skincare wind-down",
            "estimatedMinutes": 6,
            "targetSpace": "BODY_CARE_RITUAL"
          }
        ]
      }
      ```
    """.trimIndent()

    val parsed = AiRoutineArchitectEngine.parseGeneratedRoutineJson(
      rawJson = fencedJson,
      ownerMemberId = "m1",
      ownerMemberName = "Maya",
      ownerUid = "uid_maya",
      privateItem = true
    )
    assertEquals("Sunday Reset & Meal Prep", parsed.title)
    assertEquals(RoutineTimeBlock.WEEKEND_SEASONAL, parsed.timeBlock)
    assertEquals(RoutineRecurrence.WEEKLY, parsed.recurrence)
    assertEquals(listOf(7), parsed.daysOfWeek)
    assertEquals(45, parsed.pointsReward)
    assertEquals(3, parsed.steps.size)
    assertEquals(RoutineTargetSpace.KITCHEN_PANTRY_CHECK, parsed.steps[0].targetSpace)
    assertEquals(600, parsed.steps[0].estimatedSeconds)
    assertTrue(parsed.privateItem)

    // Verify private vs shared visibleToUids payload mapping
    val privatePayload = RoutineCloudPayloadMapper.routineCreatePayload(
      uid = "uid_maya",
      householdId = "hh_1",
      memberUids = listOf("uid_maya", "uid_liam"),
      routine = parsed
    )
    assertEquals(listOf("uid_maya"), privatePayload["visibleToUids"])
    assertEquals(true, privatePayload["privateItem"])

    val sharedRoutine = parsed.copy(privateItem = false)
    val sharedPayload = RoutineCloudPayloadMapper.routineCreatePayload(
      uid = "uid_maya",
      householdId = "hh_1",
      memberUids = listOf("uid_maya", "uid_liam"),
      routine = sharedRoutine
    )
    assertEquals(listOf("uid_maya", "uid_liam"), sharedPayload["visibleToUids"])
    assertEquals(false, sharedPayload["privateItem"])
  }

  @Test
  fun printCenter_householdRoutinesSheet_rendersColorAndInkSaverPages() {
    val sharedRoutine = HouseholdRoutine(
      id = "rtn_print_1",
      title = "Morning Household Launch",
      timeBlock = RoutineTimeBlock.MORNING,
      scheduledTime = "07:00",
      recurrence = RoutineRecurrence.DAILY,
      privateItem = false,
      streakCount = 5,
      steps = listOf(
        RoutineStep(id = "sp1", title = "Start coffee & prep breakfast", estimatedSeconds = 300, targetSpace = RoutineTargetSpace.KITCHEN_MEAL_PREP),
        RoutineStep(id = "sp2", title = "AM skincare & sunscreen", estimatedSeconds = 240, targetSpace = RoutineTargetSpace.BODY_CARE_RITUAL)
      )
    )
    val snapshot = HouseholdPrintDataSnapshot(
      householdName = "Rivera Hearth",
      anchorDate = "2026-12-05",
      familyMembers = listOf(FamilyMember(id = "m1", name = "Maya", role = "Parent")),
      routines = listOf(sharedRoutine)
    )

    val colorBmp = HouseholdPrintPacketEngine.renderSheetBitmap(
      sheet = PrintableSheetType.HOUSEHOLD_ROUTINES,
      snapshot = snapshot,
      options = PrintRenderOptions(inkMode = PrintInkMode.COLOR, paperSize = PrintPaperSize.A4),
      pageNumber = 1,
      totalPages = 1,
      scale = 0.5f,
      context = context
    )
    assertTrue(colorBmp.width > 0 && colorBmp.height > 0)
    val bmp = HouseholdPrintPacketEngine.renderSheetBitmap(
      sheet = PrintableSheetType.HOUSEHOLD_ROUTINES,
      snapshot = snapshot,
      options = PrintRenderOptions(inkMode = PrintInkMode.INK_SAVER, paperSize = PrintPaperSize.A4),
      pageNumber = 1,
      totalPages = 1,
      scale = 0.5f,
      context = context
    )
    var whitePixels = 0
    var darkPixels = 0
    for (y in 0 until bmp.height step 4) {
      for (x in 0 until bmp.width step 4) {
        val px = bmp.getPixel(x, y)
        val r = Color.red(px)
        val g = Color.green(px)
        val b = Color.blue(px)
        if (r > 245 && g > 245 && b > 245) whitePixels++
        if (r < 80 && g < 80 && b < 80) darkPixels++
      }
    }
    assertTrue(whitePixels > 0)
    assertTrue(darkPixels > 0)
    assertTrue(whitePixels > darkPixels * 4)
    val colorTop = colorBmp.getPixel(colorBmp.width / 2, (colorBmp.height * 0.04f).toInt())
    val saverTop = bmp.getPixel(bmp.width / 2, (bmp.height * 0.04f).toInt())
    assertNotEquals(colorTop, saverTop)
  }

  @Test
  fun routinesHubScreen_andFocusRunnerDialog_renderAndRespondToActions() {
    val testRoutine = HouseholdRoutine(
      id = "rtn_ui_1",
      title = "Morning Launch Flow",
      description = "Smooth kitchen + chores + body care start",
      timeBlock = RoutineTimeBlock.MORNING,
      scheduledTime = "07:00",
      recurrence = RoutineRecurrence.DAILY,
      streakCount = 4,
      gamificationEnabled = true,
      pointsReward = 25,
      steps = listOf(
        RoutineStep(
          id = "step_ui_1",
          title = "Prep oatmeal & fruit",
          estimatedSeconds = 300,
          targetSpace = RoutineTargetSpace.KITCHEN_MEAL_PREP,
          sortOrder = 0
        ),
        RoutineStep(
          id = "step_ui_2",
          title = "AM sunscreen ritual",
          estimatedSeconds = 180,
          targetSpace = RoutineTargetSpace.BODY_CARE_RITUAL,
          sortOrder = 1
        )
      )
    )

    var toggledStepId: String? = null
    var startedRunnerId: String? = null

    composeTestRule.setContent {
      MyApplicationTheme {
        RoutinesHubScreen(
          routines = listOf(testRoutine),
          routineRuns = emptyList(),
          focusRunnerState = null,
          aiState = RoutineAiUiState.Idle,
          familyMembers = listOf(FamilyMember(id = "m1", name = "Maya", role = "Parent")),
          activeMember = FamilyMember(id = "m1", name = "Maya", role = "Parent"),
          activeUserUid = "uid_maya",
          isParentOrAdmin = true,
          targetCatalog = RoutineTargetCatalog(),
          onBack = {},
          onSaveRoutine = {},
          onDeleteRoutine = {},
          onTogglePin = {},
          onToggleStep = { _, sid -> toggledStepId = sid },
          onResetRoutine = {},
          onLaunchTemplate = {},
          onSaveAsTemplate = {},
          onApproveRoutine = { _, _ -> },
          onRequestRevision = { _, _ -> },
          onStartFocusRunner = { rid -> startedRunnerId = rid },
          onDismissFocusRunner = {},
          onToggleRunnerPlayPause = {},
          onAddRunnerMinute = {},
          onResetRunnerTimer = {},
          onSelectRunnerStep = {},
          onCompleteRunnerStep = {},
          onFinishRunnerSession = {},
          resolveStepStatus = { step ->
            RoutineLiveStepStatus(
              targetSpace = step.targetSpace,
              linkedTargetExists = false,
              isLinkedEntityLiveCompleted = step.checked,
              liveSummary = step.title,
              actionLabel = step.targetSpace.shortBadge
            )
          },
          onTriggerLinkedAction = {},
          onGenerateWithAi = { _, _, _ -> },
          onAcceptAiDraft = {},
          onResetAiState = {},
          onOpenPrintRoutines = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("routines_hub_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_new_routine").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_open_ai_routine").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_print_routines_hub").assertIsDisplayed()
    composeTestRule.onNodeWithText("Morning Launch Flow").assertIsDisplayed()

    composeTestRule.onNodeWithTag("routine_step_toggle_step_ui_1").performScrollTo().performClick()
    assertEquals("step_ui_1", toggledStepId)

    composeTestRule.onNodeWithTag("btn_start_runner_rtn_ui_1").performScrollTo().performClick()
    assertEquals("rtn_ui_1", startedRunnerId)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h540dp-mdpi")
  fun focusRunnerAndEditorDialogs_compactViewport_keepFooterActionsVisible() {
    val testRoutine = HouseholdRoutine(
      id = "rtn_compact",
      title = "Evening Wind-Down",
      timeBlock = RoutineTimeBlock.EVENING,
      scheduledTime = "20:30",
      recurrence = RoutineRecurrence.DAILY,
      steps = listOf(
        RoutineStep(
          id = "st_c1",
          title = "Kitchen sink shine",
          estimatedSeconds = 240,
          targetSpace = RoutineTargetSpace.CHORE
        )
      )
    )
    var completedStep = false

    composeTestRule.setContent {
      MyApplicationTheme {
        RoutineFocusRunnerDialog(
          routine = testRoutine,
          runnerState = RoutineFocusRunnerState(
            routineId = "rtn_compact",
            stepIndex = 0,
            remainingSeconds = 240,
            isRunning = false,
            totalElapsedSeconds = 10,
            completedSession = false
          ),
          sageAccent = androidx.compose.material3.MaterialTheme.colorScheme.primary,
          resolveStepStatus = { step ->
            RoutineLiveStepStatus(
              targetSpace = step.targetSpace,
              linkedTargetExists = false,
              isLinkedEntityLiveCompleted = step.checked,
              liveSummary = step.title,
              actionLabel = step.targetSpace.shortBadge
            )
          },
          onTriggerLinkedAction = {},
          onTogglePlayPause = {},
          onAddMinute = {},
          onResetStepTimer = {},
          onSelectStep = {},
          onCompleteStepAndAdvance = { completedStep = true },
          onFinishSession = {},
          onDismiss = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("runner_timer_display", useUnmergedTree = true)
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_runner_complete_step").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_runner_finish_all").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_runner_complete_step").performClick()
    assertTrue(completedStep)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h540dp-mdpi")
  fun routineEditorDialog_compactViewport_rendersInputAndSaveButton() {
    var savedTitle: String? = null
    composeTestRule.setContent {
      MyApplicationTheme {
        RoutineEditorDialog(
          existing = HouseholdRoutine(
            id = "rtn_edit_compact",
            title = "Weekend Prep",
            steps = listOf(RoutineStep(id = "e1", title = "Check grocery items"))
          ),
          familyMembers = listOf(FamilyMember(id = "m1", name = "Maya", role = "Parent")),
          activeMember = FamilyMember(id = "m1", name = "Maya", role = "Parent"),
          activeUserUid = "uid_maya",
          targetCatalog = RoutineTargetCatalog(),
          onDismiss = {},
          onSave = { savedTitle = it.title },
          onDelete = null
        )
      }
    }

    composeTestRule.onNodeWithTag("input_routine_title").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_save_routine_editor").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_save_routine_editor").performClick()
    assertEquals("Weekend Prep", savedTitle)
  }

  @Test
  fun routineCloudPayloadMapper_enforcesRunLogVisibilityAndKeys() {
    val privateRun = RoutineRunLog(
      id = "rrun_priv_1",
      routineId = "rtn_priv",
      routineTitle = "Private Reflection",
      timeBlock = RoutineTimeBlock.EVENING,
      cycleKey = "2026-12-07",
      completedStepCount = 3,
      totalStepCount = 3,
      completionPercent = 100,
      durationSecondsSpent = 420,
      completedByMemberId = "m1",
      completedByMemberName = "Maya",
      pointsAwarded = 20,
      approvalStatus = RoutineApprovalStatus.APPROVED,
      approvedByName = "Maya",
      notes = "Done",
      privateItem = true,
      ownerUid = "uid_maya",
      timestampMillis = 1765100000000L
    )
    val payload = RoutineCloudPayloadMapper.routineRunCreatePayload(
      uid = "uid_maya",
      householdId = "hh_1",
      memberUids = listOf("uid_maya", "uid_alex"),
      run = privateRun
    )
    assertEquals(listOf("uid_maya"), payload["visibleToUids"])
    assertEquals(listOf("uid_maya", "uid_alex"), payload["memberUids"])
    assertEquals("uid_maya", payload["ownerUid"])
    assertTrue(payload.containsKey("createdAt"))
    assertTrue(payload.containsKey("updatedAt"))

    val sharedVisible = RoutineCloudPayloadMapper.resolveVisibleToUids(
      privateItem = false,
      ownerUid = "uid_maya",
      memberUids = listOf("uid_maya", "uid_alex")
    )
    assertEquals(listOf("uid_maya", "uid_alex"), sharedVisible)
  }
}
