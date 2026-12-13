package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.remote.GoalProjectCloudPayloadMapper
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.domain.AiGoalPlannerEngine
import com.example.familyos.domain.GoalProjectEngine
import com.example.familyos.domain.HouseholdPrintPacketEngine
import com.example.familyos.model.ChecklistCategory
import com.example.familyos.model.ChecklistItem
import com.example.familyos.model.ChecklistLinkTargetType
import com.example.familyos.model.ChecklistRecurrence
import com.example.familyos.model.ChecklistSection
import com.example.familyos.model.ChecklistSubItem
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GoalAiUiState
import com.example.familyos.model.GoalCategory
import com.example.familyos.model.GoalMilestone
import com.example.familyos.model.GoalProject
import com.example.familyos.model.GoalStatus
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdGoal
import com.example.familyos.model.HouseholdPrintDataSnapshot
import com.example.familyos.model.PrintInkMode
import com.example.familyos.model.PrintPaperSize
import com.example.familyos.model.PrintRenderOptions
import com.example.familyos.model.PrintableSheetType
import com.example.familyos.model.ProjectExpenseEntry
import com.example.familyos.model.ProjectStatus
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.TaskPriority
import com.example.familyos.model.TaskStatus
import com.example.familyos.model.TaskSubItem
import com.example.familyos.model.UnifiedSpaceChecklistSource
import com.example.familyos.ui.screens.GoalEditorDialog
import com.example.familyos.ui.screens.GoalsProjectsHubScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
class GoalProjectSystemTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun migration25To26_createsGoalProjectTaskTablesAndRoundTripsViaRepository() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbFile = File(context.cacheDir, "test_mig_25_26_${System.currentTimeMillis()}.db")
    if (dbFile.exists()) dbFile.delete()

    val openHelper = FrameworkSQLiteOpenHelperFactory().create(
      SupportSQLiteOpenHelper.Configuration.builder(context)
        .name(dbFile.absolutePath)
        .callback(object : SupportSQLiteOpenHelper.Callback(25) {
          override fun onCreate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE IF NOT EXISTS dummy_v25 (id TEXT PRIMARY KEY NOT NULL)")
          }

          override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        })
        .build()
    )

    try {
      val sqliteDb = openHelper.writableDatabase
      AppDatabase.MIGRATION_25_26.migrate(sqliteDb)
      sqliteDb.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
        val tables = mutableSetOf<String>()
        while (cursor.moveToNext()) tables += cursor.getString(0)
        assertTrue(tables.contains("household_goals"))
        assertTrue(tables.contains("goal_projects"))
        assertTrue(tables.contains("project_tasks"))
      }
    } finally {
      openHelper.close()
      dbFile.delete()
    }

    // Room in-memory CRUD round-trip via MealPlanningRepository
    val roomDb = AppDatabase.createInMemoryDatabase(context)
    val repo = MealPlanningRepository(roomDb)
    try {
      val goal = HouseholdGoal(
        id = "goal_repo_1",
        title = "Pay Off Family Car",
        category = GoalCategory.FINANCE,
        milestones = listOf(GoalMilestone(id = "ms_1", title = "Halfway Paid", completed = true)),
        linkedChecklistIds = listOf("chk_1")
      )
      val project = GoalProject(
        id = "proj_repo_1",
        goalId = goal.id,
        title = "Monthly Extra Payment Plan",
        budgetAllocated = 1500.0,
        expenses = listOf(ProjectExpenseEntry(id = "exp_1", title = "April Extra Payment", amount = 500.0))
      )
      val task = ProjectTask(
        id = "task_repo_1",
        projectId = project.id,
        goalId = goal.id,
        title = "Set up automatic bank transfer",
        priority = TaskPriority.HIGH,
        subTasks = listOf(TaskSubItem(id = "sub_1", title = "Confirm account routing", completed = true))
      )

      repo.saveHouseholdGoal(goal)
      repo.saveGoalProject(project)
      repo.saveProjectTask(task)

      assertEquals("Pay Off Family Car", repo.getCurrentGoalsSnapshot().single().title)
      assertEquals(500.0, repo.getCurrentGoalProjectsSnapshot().single().totalSpent, 0.01)
      assertEquals(1, repo.getCurrentProjectTasksSnapshot().single().subTasks.size)
    } finally {
      roomDb.close()
    }
  }

  @Test
  fun bottomUpProgressAndBudgetRollup_reflectsTasksSubtasksAndLinkedChecklists() {
    val checklist = HouseholdChecklist(
      id = "chk_paint",
      title = "Paint Prep Supplies",
      recurrence = ChecklistRecurrence.ONE_TIME,
      items = listOf(
        ChecklistItem(id = "ci1", sectionId = "s1", title = "Drop cloths", checked = true),
        ChecklistItem(id = "ci2", sectionId = "s1", title = "Painter tape", checked = true)
      )
    )
    val habitChecklist = HouseholdChecklist(
      id = "chk_habit",
      title = "15-Min Daily Declutter",
      recurrence = ChecklistRecurrence.DAILY,
      streakCount = 6,
      items = listOf(ChecklistItem(id = "hi1", sectionId = "s1", title = "Clear kitchen counter", checked = true))
    )
    val task1 = ProjectTask(
      id = "t1",
      projectId = "p1",
      goalId = "g1",
      title = "Prep walls",
      status = TaskStatus.DONE,
      linkedChecklistIds = listOf("chk_paint")
    )
    val task2 = ProjectTask(
      id = "t2",
      projectId = "p1",
      goalId = "g1",
      title = "Roll two coats",
      status = TaskStatus.IN_PROGRESS,
      subTasks = listOf(
        TaskSubItem(id = "st1", title = "First coat", completed = true),
        TaskSubItem(id = "st2", title = "Second coat", completed = false)
      )
    )
    val project = GoalProject(
      id = "p1",
      goalId = "g1",
      title = "Living Room Refresh",
      budgetAllocated = 600.0,
      expenses = listOf(ProjectExpenseEntry(id = "e1", title = "Paint cans", amount = 180.0))
    )
    val goal = HouseholdGoal(
      id = "g1",
      title = "Cozy Home Refresh",
      milestones = listOf(
        GoalMilestone(id = "m1", title = "Room cleared", completed = true),
        GoalMilestone(id = "m2", title = "Fresh paint finished", completed = false)
      ),
      linkedChecklistIds = listOf("chk_habit")
    )

    val checklistsById = listOf(checklist, habitChecklist).associateBy { it.id }
    val task2Progress = GoalProjectEngine.computeTaskRollup(task2, listOf(task1, task2), checklistsById).progressFraction
    assertEquals(0.5f, task2Progress, 0.01f)

    val projRollup = GoalProjectEngine.computeProjectRollup(project, listOf(task1, task2), checklistsById)
    assertEquals(1, projRollup.doneTasksCount)
    assertEquals(2, projRollup.totalTasksCount)
    assertEquals(0.75f, projRollup.progressFraction, 0.01f)
    assertEquals(420.0, projRollup.budgetAllocated - projRollup.totalSpent, 0.01)

    val goalRollup = GoalProjectEngine.computeGoalRollup(goal, listOf(project), listOf(task1, task2), checklistsById)
    assertEquals(1, goalRollup.projectCount)
    assertEquals(1, goalRollup.linkedHabitChecklistsCount)
    assertEquals(6, goalRollup.bestHabitStreak)
    assertEquals(600.0, goalRollup.totalBudgetAllocated, 0.01)
    assertEquals(180.0, goalRollup.totalBudgetSpent, 0.01)
    assertTrue(goalRollup.progressFraction > 0.6f && goalRollup.progressFraction < 0.85f)
  }

  @Test
  fun dependencyCycleDetection_blocksDirectAndIndirectCycles() {
    val tA = ProjectTask(id = "A", projectId = "p1", title = "Step A", dependsOnTaskIds = emptyList())
    val tB = ProjectTask(id = "B", projectId = "p1", title = "Step B", dependsOnTaskIds = listOf("A"))
    val tC = ProjectTask(id = "C", projectId = "p1", title = "Step C", dependsOnTaskIds = listOf("B"))
    val all = listOf(tA, tB, tC)

    // Self-dependency
    assertTrue(GoalProjectEngine.wouldCreateDependencyCycle("A", "A", all))
    // Indirect cycle: A -> C -> B -> A
    assertTrue(GoalProjectEngine.wouldCreateDependencyCycle("A", "C", all))
    // Valid acyclic dependency: new task D depends on C
    assertFalse(GoalProjectEngine.wouldCreateDependencyCycle("D", "C", all))
    // Blocker detection
    assertEquals(listOf("A"), GoalProjectEngine.incompleteBlockingDependencies(tB, all))
  }

  @Test
  fun bidirectionalChecklistConversion_andAllSpacesFeed_andPrivacyCascade() {
    val checklist = HouseholdChecklist(
      id = "chk_trip",
      title = "Summer Beach Packing",
      sections = listOf(ChecklistSection(id = "sec_gear", title = "Beach Gear")),
      items = listOf(
        ChecklistItem(
          id = "i1",
          sectionId = "sec_gear",
          title = "Pack sunscreen",
          checked = true,
          assignedMemberName = "Sarah",
          subItems = listOf(ChecklistSubItem(id = "s1", title = "SPF 50", checked = true))
        ),
        ChecklistItem(id = "i2", sectionId = "sec_gear", title = "Load cooler", checked = false)
      )
    )

    // 1. Promote Checklist -> Project
    val (promotedProject, promotedTasks) = GoalProjectEngine.promoteChecklistToProject(
      checklist = checklist,
      goalId = "goal_vacation",
      ownerUid = "uid_alice"
    )
    assertEquals("Summer Beach Packing", promotedProject.title)
    assertTrue("chk_trip" in promotedProject.linkedChecklistIds)
    assertEquals(2, promotedTasks.size)
    assertEquals(TaskStatus.DONE, promotedTasks[0].status)
    assertEquals(TaskStatus.TODO, promotedTasks[1].status)
    assertEquals(1, promotedTasks[0].subTasks.size)

    // 2. Export Project -> Checklist Template
    val exportedTemplate = GoalProjectEngine.exportProjectAsChecklist(
      project = promotedProject,
      projectTasks = promotedTasks,
      asTemplate = true,
      ownerUid = "uid_alice"
    )
    assertTrue(exportedTemplate.isTemplate)
    assertEquals(2, exportedTemplate.items.size)
    assertTrue(exportedTemplate.items.none { it.checked })

    // 3. Reverse link resolution & All Spaces live cards
    val goal = HouseholdGoal(
      id = "goal_vacation",
      title = "Family Vacation",
      milestones = listOf(GoalMilestone(id = "ms_book", title = "Book cabin")),
      ownerUid = "uid_alice",
      privateItem = true
    )
    val refs = GoalProjectEngine.buildChecklistLinkReferences("chk_trip", listOf(goal), listOf(promotedProject), promotedTasks)
    assertEquals(1, refs.size)
    assertEquals(ChecklistLinkTargetType.PROJECT, refs.single().targetType)

    // Privacy cascade from private Goal down to child Project & Tasks
    val (cascadedProjs, cascadedTasks) = GoalProjectEngine.cascadeGoalPrivacy(goal, listOf(promotedProject), promotedTasks)
    assertTrue(cascadedProjs.single().privateItem)
    assertTrue(cascadedTasks.all { it.privateItem && it.ownerUid == "uid_alice" })

    // All Spaces cards respect privacy isolation
    val aliceCards = GoalProjectEngine.buildUnifiedSpaceChecklistCards(
      goals = listOf(goal),
      projects = cascadedProjs,
      tasks = cascadedTasks,
      currentUid = "uid_alice",
      currentMemberId = null
    )
    assertEquals(2, aliceCards.size)
    assertTrue(aliceCards.all { it.source == UnifiedSpaceChecklistSource.GOAL_PROJECT_TASKS })

    val bobCards = GoalProjectEngine.buildUnifiedSpaceChecklistCards(
      goals = listOf(goal),
      projects = cascadedProjs,
      tasks = cascadedTasks,
      currentUid = "uid_bob",
      currentMemberId = null
    )
    assertTrue(bobCards.isEmpty())
  }

  @Test
  fun aiGoalPlannerJsonParser_parsesHierarchyDependenciesAndChecklists() {
    val rawJson = """
      {
        "goalTitle": "Summer Backyard Oasis",
        "goalDescription": "Transform the patio into a cozy family dining space.",
        "category": "FAMILY_HOME",
        "targetDaysFromNow": 30,
        "milestones": [
          { "title": "Patio cleared & power-washed", "daysFromToday": 7 },
          { "title": "Lights & seating installed", "daysFromToday": 21 }
        ],
        "projects": [
          {
            "title": "Lighting & Seating Setup",
            "description": "Hang string lights and assemble dining table.",
            "priority": "HIGH",
            "estimatedBudget": 450,
            "tasks": [
              {
                "title": "Measure patio perimeter",
                "priority": "HIGH",
                "dueDaysFromNow": 3,
                "dependsOnTaskIndex": -1,
                "subTasks": ["Check outlet distance"]
              },
              {
                "title": "Hang weatherproof string lights",
                "priority": "MEDIUM",
                "dueDaysFromNow": 10,
                "dependsOnTaskIndex": 0,
                "subTasks": ["Mount hooks", "Test dimmer switch"]
              }
            ]
          }
        ],
        "suggestedChecklists": [
          {
            "title": "Weekly Garden & Patio Care",
            "attachTarget": "GOAL",
            "recurrence": "WEEKLY",
            "items": ["Water planter boxes", "Sweep stone tiles"]
          },
          {
            "title": "Hardware Store Run",
            "attachTarget": "FIRST_PROJECT",
            "recurrence": "ONE_TIME",
            "items": ["Outdoor hooks", "48ft LED string lights"]
          }
        ]
      }
    """.trimIndent()

    val draft = AiGoalPlannerEngine.parseGoalPlanJson(
      rawJson = rawJson,
      fallbackBudget = 500.0,
      overrideTargetDateEpochDay = null,
      ownerMemberId = "m1",
      ownerMemberName = "Sarah",
      ownerUid = "uid_sarah",
      privateItem = false,
      sourceSummary = "Backyard upgrade"
    )

    assertEquals("Summer Backyard Oasis", draft.goal.title)
    assertEquals(GoalCategory.FAMILY_HOME, draft.goal.category)
    assertEquals(2, draft.goal.milestones.size)
    assertEquals(1, draft.projects.size)
    assertEquals(450.0, draft.projects.single().budgetAllocated, 0.01)
    assertEquals(2, draft.tasks.size)
    // Task 2 depends on Task 1
    assertEquals(listOf(draft.tasks[0].id), draft.tasks[1].dependsOnTaskIds)
    // Both habit checklist and project supply checklist created & linked
    assertEquals(2, draft.suggestedChecklists.size)
    assertEquals(1, draft.goal.linkedChecklistIds.size)
    assertEquals(1, draft.projects.single().linkedChecklistIds.size)

    // Markdown-fenced & preamble-wrapped AI responses must parse identically
    val fencedDraft = AiGoalPlannerEngine.parseGoalPlanJson(
      rawJson = "Here is your plan:\n```json\n$rawJson\n```\nGood luck!",
      fallbackBudget = 500.0,
      overrideTargetDateEpochDay = null,
      ownerMemberId = "m1",
      ownerMemberName = "Sarah",
      ownerUid = "uid_sarah",
      privateItem = false,
      sourceSummary = "Backyard upgrade"
    )
    assertEquals("Summer Backyard Oasis", fencedDraft.goal.title)
    assertEquals(1, fencedDraft.projects.size)
    assertEquals(2, fencedDraft.tasks.size)
  }

  @Test
  fun cloudPayloadMapper_enforcesVisibleToUidsPrivacyParity() {
    val privateGoal = HouseholdGoal(
      id = "g_priv",
      title = "Private Savings Goal",
      ownerUid = "uid_alice",
      privateItem = true
    )
    val privPayload = GoalProjectCloudPayloadMapper.goalCreatePayload("uid_alice", "hh_1", listOf("uid_alice", "uid_bob"), privateGoal)
    assertEquals(listOf("uid_alice"), privPayload["visibleToUids"])

    val sharedGoal = privateGoal.copy(id = "g_shared", privateItem = false)
    val sharedPayload = GoalProjectCloudPayloadMapper.goalCreatePayload("uid_alice", "hh_1", listOf("uid_alice", "uid_bob"), sharedGoal)
    assertEquals(listOf("uid_alice", "uid_bob"), sharedPayload["visibleToUids"])
  }

  @Test
  fun printCenterGoalsProjectsRoadmap_rendersColorAndInkSaverAndExcludesPrivateByDefault() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val sharedGoal = HouseholdGoal(
      id = "g_pub",
      title = "Family Emergency Fund",
      milestones = listOf(GoalMilestone(id = "m1", title = "First $1000 saved", completed = true)),
      privateItem = false
    )
    val privateGoal = HouseholdGoal(
      id = "g_secret",
      title = "Secret Birthday Surprise",
      privateItem = true
    )
    val project = GoalProject(
      id = "p_pub",
      goalId = sharedGoal.id,
      title = "Trim Subscriptions",
      budgetAllocated = 200.0
    )
    val snapshot = HouseholdPrintDataSnapshot(
      householdName = "The Alvarez Home",
      currencySymbol = "$",
      householdGoals = listOf(sharedGoal, privateGoal),
      goalProjects = listOf(project),
      projectTasks = listOf(ProjectTask(id = "t1", projectId = project.id, goalId = sharedGoal.id, title = "Audit streaming plans"))
    )

    val summaryDefault = HouseholdPrintPacketEngine.summarizeSheetContent(
      PrintableSheetType.GOALS_PROJECTS_ROADMAP,
      snapshot,
      PrintRenderOptions(includePrivateNotes = false)
    )
    assertTrue(summaryDefault.contains("1 goals"))

    val colorBmp = HouseholdPrintPacketEngine.renderSheetBitmap(
      sheet = PrintableSheetType.GOALS_PROJECTS_ROADMAP,
      snapshot = snapshot,
      options = PrintRenderOptions(inkMode = PrintInkMode.COLOR, paperSize = PrintPaperSize.A4),
      scale = 0.4f,
      context = context
    )
    val bwBmp = HouseholdPrintPacketEngine.renderSheetBitmap(
      sheet = PrintableSheetType.GOALS_PROJECTS_ROADMAP,
      snapshot = snapshot,
      options = PrintRenderOptions(inkMode = PrintInkMode.INK_SAVER, paperSize = PrintPaperSize.US_LETTER),
      scale = 0.4f,
      context = context
    )
    assertNotNull(colorBmp)
    assertNotNull(bwBmp)
    assertTrue(colorBmp.width > 100 && colorBmp.height > 100)
    assertTrue(bwBmp.width > 100 && bwBmp.height > 100)
    colorBmp.recycle()
    bwBmp.recycle()
  }

  @Test
  fun compactScreen_goalEditorDialog_pinsCancelAndSaveButtonsVisibly() {
    composeTestRule.setContent {
      MyApplicationTheme {
        GoalEditorDialog(
          existing = null,
          activeMember = FamilyMember(id = "m1", name = "Sarah", role = "Parent"),
          activeUserUid = "uid_sarah",
          onDismiss = {},
          onSave = {},
          onDelete = null
        )
      }
    }
    composeTestRule.onNodeWithText("Cancel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_save_goal_editor").assertIsDisplayed()
  }

  @Test
  fun compactScreen_goalsHubAndKanbanBoard_renderAndNavigateCleanly() {
    val goal = HouseholdGoal(
      id = "g1",
      title = "Launch Family Garden",
      status = GoalStatus.ACTIVE,
      milestones = listOf(GoalMilestone(id = "m1", title = "Build raised beds"))
    )
    val project = GoalProject(
      id = "p1",
      goalId = "g1",
      title = "Raised Bed Build",
      status = ProjectStatus.ACTIVE,
      budgetAllocated = 350.0
    )
    val task = ProjectTask(
      id = "t1",
      projectId = "p1",
      goalId = "g1",
      title = "Buy cedar planks",
      status = TaskStatus.TODO,
      priority = TaskPriority.HIGH
    )

    composeTestRule.setContent {
      MyApplicationTheme {
        GoalsProjectsHubScreen(
          goals = listOf(goal),
          projects = listOf(project),
          tasks = listOf(task),
          growthGoals = emptyList(),
          checklists = emptyList(),
          familyMembers = listOf(FamilyMember(id = "m1", name = "Sarah", role = "Parent")),
          activeMember = FamilyMember(id = "m1", name = "Sarah", role = "Parent"),
          activeUserUid = "uid_sarah",
          currencySymbol = "$",
          aiState = GoalAiUiState.Idle,
          onBack = {},
          onSaveGoal = {},
          onDeleteGoal = {},
          onToggleGoalPin = {},
          onToggleGoalMilestone = { _, _ -> },
          onAddGoalMilestone = { _, _ -> },
          onToggleGrowthGoalMilestone = { _, _ -> },
          onSaveProject = {},
          onDeleteProject = {},
          onAddProjectExpense = { _, _ -> },
          onDeleteProjectExpense = { _, _ -> },
          onSaveTask = {},
          onQuickAddTask = { _, _ -> },
          onDeleteTask = {},
          onToggleTaskDone = {},
          onMoveTaskStatus = { _, _ -> },
          onToggleTaskSubItem = { _, _ -> },
          onToggleChecklistAttachment = { _, _, _ -> },
          onCreateAndAttachChecklist = { _, _, _, _, _, _ -> },
          onToggleChecklistItem = { _, _ -> },
          onExportProjectAsChecklist = { _, _ -> },
          onLaunchBlueprint = {},
          onGenerateAiPlan = { _, _, _, _ -> },
          onAcceptAiDraft = { _, _ -> },
          onResetAiState = {},
          onOpenPrintRoadmap = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("goals_projects_hub_screen").assertIsDisplayed()
    composeTestRule.onNodeWithText("Launch Family Garden").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tab_goals_1").performClick()
    composeTestRule.onNodeWithTag("project_card_p1").assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("project_detail_pane").assertIsDisplayed()
    composeTestRule.onNodeWithTag("project_mode_kanban").performClick()
    composeTestRule.onNodeWithTag("kanban_board_row").assertIsDisplayed()
  }
}
