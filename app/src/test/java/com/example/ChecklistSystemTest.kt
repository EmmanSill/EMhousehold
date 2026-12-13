package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.local.toDomain
import com.example.familyos.data.local.toEntity
import com.example.familyos.data.remote.ChecklistCloudPayloadMapper
import com.example.familyos.domain.AiChecklistEngine
import com.example.familyos.domain.ChecklistEngine
import com.example.familyos.domain.HouseholdPrintPacketEngine
import com.example.familyos.model.BodyCarePeriod
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.BodyCareStepItem
import com.example.familyos.model.ChecklistAiUiState
import com.example.familyos.model.ChecklistApprovalStatus
import com.example.familyos.model.ChecklistCategory
import com.example.familyos.model.ChecklistItem
import com.example.familyos.model.ChecklistRecurrence
import com.example.familyos.model.ChecklistSection
import com.example.familyos.model.ChecklistSubItem
import com.example.familyos.model.ChoreChecklistItem
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdPrintDataSnapshot
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.PrintInkMode
import com.example.familyos.model.PrintPaperSize
import com.example.familyos.model.PrintRenderOptions
import com.example.familyos.model.PrintableSheetType
import com.example.familyos.model.StudyArea
import com.example.familyos.model.StudyEquipmentItem
import com.example.familyos.model.UnifiedSpaceChecklistSource
import com.example.familyos.model.WardrobeCapsule
import com.example.familyos.ui.screens.ChecklistEditorDialog
import com.example.familyos.ui.screens.ChecklistHubScreen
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
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xxhdpi")
class ChecklistSystemTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun migration24To25_createsChecklistTablesAndSupportsCrud() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    val dbName = "test_checklist_mig_${System.nanoTime()}.db"
    val helper = FrameworkSQLiteOpenHelperFactory().create(
      SupportSQLiteOpenHelper.Configuration.builder(context)
        .name(dbName)
        .callback(object : SupportSQLiteOpenHelper.Callback(24) {
          override fun onCreate(db: SupportSQLiteDatabase) {
            // Minimal v24 schema anchor
            db.execSQL("CREATE TABLE IF NOT EXISTS dummy_v24 (id TEXT PRIMARY KEY NOT NULL)")
          }
          override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        })
        .build()
    )
    val sqlDb = helper.writableDatabase
    AppDatabase.MIGRATION_24_25.migrate(sqlDb)

    // Verify both tables exist after MIGRATION_24_25
    sqlDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name IN ('checklists', 'checklist_runs')").use { c ->
      val names = mutableSetOf<String>()
      while (c.moveToNext()) names += c.getString(0)
      assertTrue("checklists table must exist", "checklists" in names)
      assertTrue("checklist_runs table must exist", "checklist_runs" in names)
    }
    sqlDb.close()
    context.deleteDatabase(dbName)

    // Verify full Room DAO round-trip
    val roomDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val starter = ChecklistEngine.starterChecklists("mem_1", "Alice", "uid_1").first()
      roomDb.checklistDao().upsertChecklist(starter.toEntity())
      val loaded = roomDb.checklistDao().getAllChecklistsOnce().map { it.toDomain() }
      assertEquals(1, loaded.size)
      assertEquals(starter.title, loaded.first().title)
      assertEquals(starter.items.size, loaded.first().items.size)
    } finally {
      roomDb.close()
    }
  }

  @Test
  fun checklistEngine_autoResetCyclesSubItemsStreaksAndApprovalPoints() {
    val monday = LocalDate.of(2026, 12, 7)
    val tuesday = LocalDate.of(2026, 12, 8)
    val nextWeekMonday = LocalDate.of(2026, 12, 14)

    val list = HouseholdChecklist(
      id = "chk_kids_am",
      title = "Morning School Launch",
      category = ChecklistCategory.ROUTINE,
      recurrence = ChecklistRecurrence.DAILY,
      lastResetCycleKey = ChecklistEngine.currentCycleKey(ChecklistRecurrence.DAILY, monday),
      gamificationEnabled = true,
      pointsReward = 30,
      requiresApproval = true,
      sections = listOf(ChecklistSection(id = "s1", title = "Before Bus")),
      items = listOf(
        ChecklistItem(
          id = "i1",
          sectionId = "s1",
          title = "Pack Backpack",
          subItems = listOf(
            ChecklistSubItem(id = "sub1", title = "Homework folder"),
            ChecklistSubItem(id = "sub2", title = "Water bottle")
          )
        )
      )
    )

    // Toggling both nested sub-items auto-completes parent item & submits for parent sign-off
    val t1 = ChecklistEngine.toggleSubItem(list, "i1", "sub1", "mem_kid", "Leo", nowDate = monday)
    assertFalse(t1.checklist.items.first().checked)

    val t2 = ChecklistEngine.toggleSubItem(t1.checklist, "i1", "sub2", "mem_kid", "Leo", nowDate = monday)
    assertTrue("Completing all sub-items must auto-check parent item", t2.checklist.items.first().checked)
    assertEquals(ChecklistApprovalStatus.AWAITING_APPROVAL, t2.checklist.approvalStatus)
    assertEquals("Points must wait until parent sign-off", 0, t2.pointsAwarded)

    // Parent approves -> increments streak & awards points + generates run log
    val approved = ChecklistEngine.approveChecklist(
      checklist = t2.checklist,
      approverName = "Mom",
      approvalNote = "Awesome morning!",
      completedByMemberId = "mem_kid",
      completedByMemberName = "Leo",
      nowDate = monday
    )
    assertEquals(ChecklistApprovalStatus.APPROVED, approved.checklist.approvalStatus)
    assertEquals(1, approved.checklist.streakCount)
    assertEquals(30, approved.pointsAwarded)
    assertNotNull(approved.runLog)

    // Auto-reset triggers on next day for DAILY, and next week for WEEKLY
    assertFalse(ChecklistEngine.shouldAutoReset(approved.checklist, monday))
    assertTrue(ChecklistEngine.shouldAutoReset(approved.checklist, tuesday))

    val resetResult = ChecklistEngine.resetChecklistForCycle(
      checklist = approved.checklist,
      newCycleKey = ChecklistEngine.currentCycleKey(approved.checklist.recurrence, tuesday),
      actorMemberId = "mem_kid",
      actorName = "Leo"
    )
    val resetList = resetResult.checklist
    val archivedRun = resetResult.runLog
    assertEquals(0, resetList.completedItemCount)
    assertTrue(resetList.items.first().subItems.none { it.checked })
    assertEquals(ChecklistApprovalStatus.NONE, resetList.approvalStatus)
    assertNotNull(archivedRun)

    // Weekly cycle key changes across week boundary
    val w1 = ChecklistEngine.currentCycleKey(ChecklistRecurrence.WEEKLY, monday)
    val w2 = ChecklistEngine.currentCycleKey(ChecklistRecurrence.WEEKLY, nextWeekMonday)
    assertTrue("Weekly cycle key must roll over on new week", w1 != w2)
  }

  @Test
  fun checklistEngine_unifiedSpaceFeedAndTemplateLifecycle() {
    val feed = ChecklistEngine.buildUnifiedSpaceFeed(
      chores = listOf(
        HouseholdChore(
          id = "c1",
          title = "Kitchen Reset",
          dueDateString = "2026-12-05",
          checklist = listOf(ChoreChecklistItem(id = "cs1", title = "Wipe counters", isCompleted = true))
        )
      ),
      routines = listOf(
        BodyCareRoutine(
          id = "r1",
          title = "AM Skincare",
          period = BodyCarePeriod.MORNING,
          stepItems = listOf(BodyCareStepItem(id = "bs1", title = "SPF 50", isCompleted = false))
        )
      ),
      groceries = listOf(
        GroceryItem(id = "g1", name = "Milk", category = InventoryCategory.DAIRY, quantity = 1.0, unit = "gal")
      ),
      maintenanceTasks = listOf(
        MaintenanceTask(id = "m1", title = "Change HVAC filter", dueDateString = "2026-12-10")
      ),
      capsules = listOf(
        WardrobeCapsule(id = "w1", title = "Ski Weekend", extraChecklist = listOf("Thermal socks"), completedChecklist = emptyList())
      ),
      studyAreas = listOf(
        StudyArea(id = "st1", name = "Study Desk", equipmentChecklist = listOf(StudyEquipmentItem(id = "eq1", label = "Desk lamp", isReady = true)))
      )
    )
    val sources = feed.map { it.source }.toSet()
    assertEquals(6, sources.size)
    assertTrue(UnifiedSpaceChecklistSource.CHORE_SOP in sources)
    assertTrue(UnifiedSpaceChecklistSource.BODY_CARE_ROUTINE in sources)
    assertTrue(UnifiedSpaceChecklistSource.GROCERY_SHOPPING in sources)
    assertTrue(UnifiedSpaceChecklistSource.HOME_MAINTENANCE in sources)
    assertTrue(UnifiedSpaceChecklistSource.WARDROBE_CAPSULE in sources)
    assertTrue(UnifiedSpaceChecklistSource.LIBRARY_STUDY_AREA in sources)

    // Built-in templates instantiate cleanly with fresh IDs and unchecked items
    val templates = ChecklistEngine.builtInTemplates()
    assertTrue("Should ship rich built-in templates", templates.size >= 8)
    val instance = ChecklistEngine.instantiateFromTemplate(templates.first(), ownerMemberId = "m1", ownerMemberName = "Alice", ownerUid = "u1")
    assertFalse(instance.isTemplate)
    assertEquals(0, instance.completedItemCount)
    assertTrue(instance.items.isNotEmpty())
  }

  @Test
  fun aiChecklistEngine_parsesStructuredJsonCorrectly() {
    val rawJson = """
      {
        "title": "Camping Trip Gear",
        "description": "Weekend forest camp checklist",
        "category": "TRAVEL_PACKING",
        "linkedSpace": "WARDROBE",
        "recurrence": "ONE_TIME",
        "gamificationSuggested": false,
        "pointsReward": 20,
        "sections": [
          {
            "title": "Shelter",
            "items": [
              {
                "title": "4-person tent",
                "notes": "Check stakes",
                "dueTime": "08:00",
                "requirePhotoProof": false,
                "subItems": ["Rainfly", "Ground tarp"]
              }
            ]
          }
        ]
      }
    """.trimIndent()

    val parsed = AiChecklistEngine.parseGeneratedChecklistJson(
      rawJson = rawJson,
      ownerMemberId = "mem_1",
      ownerMemberName = "Alice",
      ownerUid = "uid_1",
      privateItem = true
    )
    assertNotNull(parsed)
    assertEquals("Camping Trip Gear", parsed!!.title)
    assertEquals(ChecklistCategory.TRAVEL_PACKING, parsed.category)
    assertTrue(parsed.privateItem)
    assertEquals(1, parsed.sections.size)
    assertEquals(1, parsed.items.size)
    assertEquals(2, parsed.items.first().subItems.size)
  }

  @Test
  fun aiChecklistEngine_parsesMarkdownFencedJson_andEmptySectionTemplateDoesNotCrash() {
    val fencedResponse = """
      Sure! Here is your checklist:
      ```json
      {
        "title": "Road Trip Essentials",
        "description": "Quick car check",
        "category": "TRAVEL_PACKING",
        "linkedSpace": "NONE",
        "recurrence": "ONE_TIME",
        "gamificationSuggested": false,
        "pointsReward": 15,
        "sections": [
          {
            "title": "Glovebox",
            "items": [
              { "title": "Registration & insurance", "notes": "", "dueTime": "", "requirePhotoProof": false, "subItems": [] }
            ]
          }
        ]
      }
      ```
    """.trimIndent()

    val parsed = AiChecklistEngine.parseGeneratedChecklistJson(
      rawJson = fencedResponse,
      ownerMemberId = "mem_1",
      ownerMemberName = "Alice",
      ownerUid = "uid_1",
      privateItem = false
    )
    assertNotNull(parsed)
    assertEquals("Road Trip Essentials", parsed!!.title)
    assertEquals(1, parsed.items.size)

    // Empty-section template instantiation must never throw NoSuchElementException
    val emptySectionsTemplate = HouseholdChecklist(
      id = "tpl_empty_sec",
      title = "Bare List",
      isTemplate = true,
      sections = emptyList(),
      items = listOf(ChecklistItem(id = "i_orphan", sectionId = "missing_sec", title = "Verify keys"))
    )
    val instance = ChecklistEngine.instantiateFromTemplate(
      template = emptySectionsTemplate,
      ownerMemberId = "mem_1",
      ownerMemberName = "Alice",
      ownerUid = "uid_1"
    )
    assertFalse(instance.isTemplate)
    assertEquals(1, instance.items.size)
    assertEquals("sec_default", instance.items.first().sectionId)
  }

  @Test
  fun cloudPayloadMapper_enforcesPrivacyVisibleToUidsParity() {
    val shared = HouseholdChecklist(id = "c_pub", title = "Shared List", privateItem = false, ownerUid = "u1")
    val priv = HouseholdChecklist(id = "c_priv", title = "Private List", privateItem = true, ownerUid = "u1")

    val sharedPayload = ChecklistCloudPayloadMapper.checklistCreatePayload("u1", "hh_1", listOf("u1", "u2"), shared)
    val privPayload = ChecklistCloudPayloadMapper.checklistCreatePayload("u1", "hh_1", listOf("u1", "u2"), priv)

    assertEquals(listOf("u1", "u2"), sharedPayload["visibleToUids"])
    assertEquals(listOf("u1"), privPayload["visibleToUids"])
    assertEquals(false, sharedPayload["templateBlueprint"])
  }

  @Test
  fun printCenter_rendersHouseholdChecklistsInColorAndInkSaverAndHidesPrivateByDefault() {
    val shared = ChecklistEngine.starterChecklists("m1", "Alice", "u1").first().copy(privateItem = false)
    val secret = HouseholdChecklist(
      id = "chk_secret",
      title = "Private Gift Ideas",
      privateItem = true,
      ownerUid = "u1",
      sections = listOf(ChecklistSection(id = "s1", title = "Hidden")),
      items = listOf(ChecklistItem(id = "i1", sectionId = "s1", title = "Watch"))
    )
    val snapshot = HouseholdPrintDataSnapshot(
      householdName = "Rivera Home",
      checklists = listOf(shared, secret)
    )

    val defaultSummary = HouseholdPrintPacketEngine.summarizeSheetContent(
      PrintableSheetType.HOUSEHOLD_CHECKLISTS,
      snapshot,
      PrintRenderOptions(includePrivateNotes = false)
    )
    assertTrue("Private checklist must be excluded by default", defaultSummary.startsWith("1 checklists"))

    val includePrivSummary = HouseholdPrintPacketEngine.summarizeSheetContent(
      PrintableSheetType.HOUSEHOLD_CHECKLISTS,
      snapshot,
      PrintRenderOptions(includePrivateNotes = true)
    )
    assertTrue("Private checklist included when opted-in", includePrivSummary.startsWith("2 checklists"))

    val colorA4 = HouseholdPrintPacketEngine.renderSheetBitmap(
      sheet = PrintableSheetType.HOUSEHOLD_CHECKLISTS,
      snapshot = snapshot,
      options = PrintRenderOptions(inkMode = PrintInkMode.COLOR, paperSize = PrintPaperSize.A4),
      scale = 0.5f
    )
    val bwLetter = HouseholdPrintPacketEngine.renderSheetBitmap(
      sheet = PrintableSheetType.HOUSEHOLD_CHECKLISTS,
      snapshot = snapshot,
      options = PrintRenderOptions(inkMode = PrintInkMode.INK_SAVER, paperSize = PrintPaperSize.US_LETTER),
      scale = 0.5f
    )
    assertTrue(colorA4.width > 0 && colorA4.height > 0)
    assertTrue(bwLetter.width > 0 && bwLetter.height > 0)
    colorA4.recycle()
    bwLetter.recycle()
  }

  @Test
  fun checklistEditorDialog_compactScreen_cancelAndSavePinnedAndVisible() {
    var dismissed = false
    composeTestRule.setContent {
      MaterialTheme {
        ChecklistEditorDialog(
          existing = null,
          familyMembers = listOf(FamilyMember(id = "m1", name = "Alice", role = "Parent")),
          activeMember = FamilyMember(id = "m1", name = "Alice", role = "Parent"),
          activeUserUid = "u1",
          onDismiss = { dismissed = true },
          onSave = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    val cancelBtn = composeTestRule.onNodeWithText("Cancel")
    val saveBtn = composeTestRule.onNodeWithTag("btn_save_checklist_editor")

    cancelBtn.assertIsDisplayed().assertHasClickAction().assertHeightIsAtLeast(48.dp)
    saveBtn.assertIsDisplayed().assertHasClickAction().assertHeightIsAtLeast(48.dp)
    assertTrue(cancelBtn.getUnclippedBoundsInRoot().bottom <= 640.dp)
    assertTrue(saveBtn.getUnclippedBoundsInRoot().bottom <= 640.dp)

    cancelBtn.performClick()
    composeTestRule.waitForIdle()
    assertTrue(dismissed)
  }

  @Test
  fun checklistHubScreen_rendersTabsAndSwitchesCleanly() {
    val starters = ChecklistEngine.starterChecklists("m1", "Alice", "u1")
    composeTestRule.setContent {
      MaterialTheme {
        ChecklistHubScreen(
          checklists = starters,
          checklistRuns = emptyList(),
          unifiedSpaceCards = emptyList(),
          familyMembers = listOf(FamilyMember(id = "m1", name = "Alice", role = "Parent")),
          activeMember = FamilyMember(id = "m1", name = "Alice", role = "Parent"),
          activeUserUid = "u1",
          isParentOrAdmin = true,
          aiState = ChecklistAiUiState.Idle,
          undoResetChecklistId = null,
          onBack = {},
          onSaveChecklist = {},
          onDeleteChecklist = {},
          onToggleChecklistItem = { _, _ -> },
          onToggleChecklistSubItem = { _, _, _ -> },
          onQuickAddItem = { _, _, _ -> },
          onAttachPhotoProof = { _, _, _ -> },
          onSaveEditedItem = { _, _ -> },
          onDeleteItem = { _, _ -> },
          onResetChecklist = {},
          onUndoReset = {},
          onSaveAsTemplate = {},
          onLaunchTemplate = {},
          onTogglePin = {},
          onSubmitForApproval = {},
          onApproveChecklist = { _, _ -> },
          onRequestRevision = { _, _ -> },
          onToggleUnifiedSpaceStep = { _, _ -> },
          onGenerateWithAi = { _, _, _ -> },
          onAcceptAiDraft = { _, _ -> },
          onResetAiState = {},
          onOpenPrintChecklists = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("checklist_hub_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tab_checklists_2").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tab_checklists_0").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
  }

  @Test
  fun checklistCloudPayloadMapperAndRecipeDeterministicFallback_handleEdgeCasesSafely() {
    val run = com.example.familyos.model.ChecklistRunLog(
      id = "crun_1",
      checklistId = "chk_1",
      checklistTitle = "Morning Launch",
      category = com.example.familyos.model.ChecklistCategory.ROUTINE,
      cycleKey = "2026-12-07",
      completedItemCount = 2,
      totalItemCount = 2,
      completionPercent = 100,
      completedByMemberId = "m1",
      completedByMemberName = "Alice",
      pointsAwarded = 15,
      privateItem = true,
      ownerUid = "u1",
      timestampMillis = 1765100000000L
    )
    val payload = com.example.familyos.data.remote.ChecklistCloudPayloadMapper.checklistRunCreatePayload(
      uid = "u1",
      householdId = "hh_1",
      memberUids = listOf("u1", "u2"),
      run = run
    )
    assertEquals(listOf("u1"), payload["visibleToUids"])
    assertEquals(listOf("u1", "u2"), payload["memberUids"])
    assertEquals("Morning Launch", payload["checklistTitle"])

    val blankFallback = com.example.familyos.domain.RecipeImportEngine.parseRawRecipeTextDeterministic("   ")
    assertTrue(blankFallback.title.isNotBlank())
    assertTrue(blankFallback.ingredients.isNotEmpty())
    assertTrue(blankFallback.instructions.isNotEmpty())
  }
}
