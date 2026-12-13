package com.example

import android.content.Context
import android.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.data.local.SettingsStorageManager
import com.example.familyos.domain.GiftBudgetPlan
import com.example.familyos.domain.HouseholdPrintPacketEngine
import com.example.familyos.domain.HouseholdPrintSheetRenderers
import com.example.familyos.domain.PersonGiftAllocation
import com.example.familyos.domain.UpcomingRelationshipDate
import com.example.familyos.model.CalendarEventCategory
import com.example.familyos.model.CareChannel
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.FoodWasteRecord
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdNote
import com.example.familyos.model.HouseholdPrintDataSnapshot
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.MaintenanceScheduleType
import com.example.familyos.model.MaintenanceServiceLog
import com.example.familyos.model.MaintenanceSystemCategory
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.MilestoneType
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.PrintInkMode
import com.example.familyos.model.PrintPacketPreset
import com.example.familyos.model.PrintPaperSize
import com.example.familyos.model.PrintRenderOptions
import com.example.familyos.model.PrintableSheetType
import com.example.familyos.model.RelationshipCategory
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.WardrobeCapsule
import com.example.familyos.model.WardrobeCategory
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WardrobeSeason
import com.example.familyos.ui.components.QuickPrintSheetDialog
import com.example.familyos.ui.delegates.PrintCenterStateDelegate
import com.example.familyos.ui.delegates.QuickPrintSheetRequest
import com.example.familyos.ui.screens.PrintCenterScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class PrintCenterPacketTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
  }

  private fun buildRichSnapshot(): HouseholdPrintDataSnapshot {
    val members = listOf(
      FamilyMember(id = "m1", name = "Maya", role = "Parent"),
      FamilyMember(id = "m2", name = "Liam", role = "Parent")
    )
    val people = listOf(
      RelationshipPerson(
        id = "p1",
        fullName = "Grandma Rose",
        roleOrTitle = "Grandmother",
        category = RelationshipCategory.EXTENDED_FAMILY,
        phone = "555-0101",
        email = "rose@example.com",
        giftAllocationPercent = 40.0,
        giftsPerYearOverride = 2,
        giftIdeas = "Tea set, gardening gloves"
      ),
      RelationshipPerson(
        id = "p2",
        fullName = "Aunt Clara",
        roleOrTitle = "Aunt",
        category = RelationshipCategory.EXTENDED_FAMILY,
        phone = "555-0102",
        giftAllocationPercent = 60.0,
        giftsPerYearOverride = 3,
        giftIdeas = "Books, silk scarf"
      )
    )
    val contacts = listOf(
      ExternalContact(
        id = "ec1",
        fullName = "Dr. Elena Patel",
        roleOrSpecialty = "Pediatrician",
        organization = "Oakwood Clinic",
        phone = "555-0199",
        isEmergencyContact = true,
        isPrivate = false
      ),
      ExternalContact(
        id = "ec2",
        fullName = "Private Legal Counsel",
        roleOrSpecialty = "Attorney",
        organization = "Confidential LLP",
        phone = "555-0999",
        isEmergencyContact = false,
        isPrivate = true
      )
    )
    val upcomingDates = listOf(
      UpcomingRelationshipDate(
        id = "ud1",
        title = "Birthday",
        personId = "p1",
        personName = "Grandma Rose",
        milestoneType = MilestoneType.BIRTHDAY,
        originalDateString = "1952-06-15",
        nextOccurrenceDateString = "2026-06-15",
        daysUntil = 5,
        yearsCount = 74,
        preferredCareChannel = CareChannel.WHATSAPP,
        phone = "555-0101",
        whatsappNumber = "555-0101",
        email = "rose@example.com",
        perGiftAmountCents = 24000,
        giftIdeas = "Tea set"
      )
    )
    val giftPlan = GiftBudgetPlan(
      annualBudgetCents = 120_000,
      totalAllocatedPercent = 100.0,
      unallocatedPercent = 0.0,
      totalGiftsThisYear = 5,
      totalAllocatedCents = 120_000,
      unallocatedCents = 0,
      isBalancedExact = true,
      isOverAllocated = false,
      allocations = listOf(
        PersonGiftAllocation(
          targetId = "p1",
          isExternalContact = false,
          displayName = "Grandma Rose",
          category = RelationshipCategory.EXTENDED_FAMILY,
          avatarColorHex = "#4F46E5",
          giftEligible = true,
          sharePercent = 40.0,
          yearlyGiftsCount = 2,
          annualGiftAllowanceCents = 48_000,
          perGiftAmountCents = 24_000,
          giftIdeas = "Tea set, gardening gloves",
          giftStatus = com.example.familyos.model.GiftStatus.PLANNED
        ),
        PersonGiftAllocation(
          targetId = "p2",
          isExternalContact = false,
          displayName = "Aunt Clara",
          category = RelationshipCategory.EXTENDED_FAMILY,
          avatarColorHex = "#7C3AED",
          giftEligible = true,
          sharePercent = 60.0,
          yearlyGiftsCount = 3,
          annualGiftAllowanceCents = 72_000,
          perGiftAmountCents = 24_000,
          giftIdeas = "Books, silk scarf",
          giftStatus = com.example.familyos.model.GiftStatus.NONE
        )
      )
    )
    val garments = listOf(
      WardrobeItem(
        id = "w1",
        name = "Linen Overshirt",
        category = WardrobeCategory.TOPS,
        color = "Ivory",
        season = WardrobeSeason.SPRING,
        status = GarmentStatus.CLEAN
      ),
      WardrobeItem(
        id = "w2",
        name = "Denim Jacket",
        category = WardrobeCategory.OUTERWEAR,
        color = "Indigo",
        season = WardrobeSeason.SPRING,
        status = GarmentStatus.IN_WASH
      )
    )
    val outfits = listOf(
      OutfitPlan(
        id = "o1",
        title = "Monday School Run",
        dateString = "2026-06-10",
        occasion = "Casual",
        itemIds = listOf("w1"),
        isPrivate = false
      ),
      OutfitPlan(
        id = "o2",
        title = "Private Surprise Outfit",
        dateString = "2026-06-11",
        occasion = "Date Night",
        itemIds = listOf("w1", "w2"),
        isPrivate = true
      )
    )
    val capsules = listOf(
      WardrobeCapsule(
        id = "cap1",
        title = "Weekend Coast Pack",
        itemIds = listOf("w1", "w2"),
        packedItemIds = listOf("w1")
      )
    )
    return HouseholdPrintDataSnapshot(
      householdName = "Harmony House",
      anchorDate = "2026-06-10",
      currencySymbol = "$",
      familyMembers = members,
      groceryItems = listOf(
        GroceryItem(
          id = "g1",
          name = "Organic Milk",
          quantity = 2.0,
          unit = "L",
          category = InventoryCategory.DAIRY,
          isPurchased = false,
          estimatedCostCents = 650
        ),
        GroceryItem(
          id = "g2",
          name = "Sourdough Bread",
          quantity = 1.0,
          unit = "loaf",
          category = InventoryCategory.BAKERY,
          isPurchased = true,
          actualCostCents = 580
        )
      ),
      foodBudget = FoodBudget(
        weeklyBudgetCents = 25_000,
        monthlyBudgetCents = 100_000,
        annualGiftBudgetCents = 120_000,
        currencySymbol = "$"
      ),
      wasteRecords = listOf(
        FoodWasteRecord(
          id = "fw1",
          itemName = "Spinach",
          quantity = 1.0,
          unit = "bag",
          estimatedLossCents = 420,
          reason = "Expired"
        )
      ),
      chores = listOf(
        HouseholdChore(
          id = "c1",
          title = "Empty Dishwasher",
          assignedMemberId = "m1",
          assignedMemberName = "Maya",
          dueDateString = "2026-06-10",
          status = ChoreStatus.PENDING
        )
      ),
      wardrobeItems = garments,
      outfitPlans = outfits,
      wardrobeCapsules = capsules,
      maintenanceTasks = listOf(
        MaintenanceTask(
          id = "mt1",
          title = "Replace HVAC Air Filter",
          systemCategory = MaintenanceSystemCategory.HVAC,
          scheduleType = MaintenanceScheduleType.SEASONAL,
          dueDateString = "2026-06-14",
          status = MaintenanceTaskStatus.SCHEDULED,
          assignedMemberName = "Liam",
          estimatedCostCents = 3500
        )
      ),
      maintenanceServiceLogs = listOf(
        MaintenanceServiceLog(
          id = "ms1",
          title = "Boiler Tune-Up",
          systemCategory = MaintenanceSystemCategory.HVAC,
          serviceDateString = "2026-05-20",
          workerName = "Sam Rivera",
          companyName = "Apex Heating",
          costCents = 14500,
          promisedCallbackDateString = "2026-06-20",
          isExternalWorkerVisit = true
        )
      ),
      householdNotes = listOf(
        HouseholdNote(
          id = "n1",
          title = "Trash Pickup",
          body = "Bins out by 7 AM Thursday",
          authorMemberName = "Maya",
          pinned = true
        )
      ),
      calendarEvents = listOf(
        FamilyCalendarEvent(
          id = "ev1",
          title = "Soccer Practice",
          dateString = "2026-06-11",
          startTime = "16:30",
          eventCategory = CalendarEventCategory.FAMILY
        )
      ),
      relationshipPeople = people,
      externalContacts = contacts,
      upcomingRelationshipDates = upcomingDates,
      giftBudgetPlan = giftPlan,
      routines = listOf(
        com.example.familyos.model.HouseholdRoutine(
          id = "rtn_print_sample",
          title = "Morning Family Launch",
          timeBlock = com.example.familyos.model.RoutineTimeBlock.MORNING,
          scheduledTime = "07:00",
          steps = listOf(
            com.example.familyos.model.RoutineStep(
              id = "rs_print_1",
              title = "Prep breakfast",
              estimatedSeconds = 300,
              targetSpace = com.example.familyos.model.RoutineTargetSpace.KITCHEN_MEAL_PREP
            )
          )
        )
      )
    )
  }

  @Test
  fun allUpgradeSheetRenderers_renderNonEmptyBitmaps_inColorAndInkSaver_A4AndLetter() {
    val snapshot = buildRichSnapshot()
    val newSheets = PrintableSheetType.entries.filter { it.isNewUpgradeSheet }
    assertEquals(15, newSheets.size)

    for (sheet in newSheets) {
      val colorA4 = HouseholdPrintPacketEngine.renderSheetBitmap(
        sheet = sheet,
        snapshot = snapshot,
        options = PrintRenderOptions(
          inkMode = PrintInkMode.COLOR,
          paperSize = PrintPaperSize.A4,
          dateWindowDays = 365
        ),
        pageNumber = 1,
        totalPages = 1,
        scale = 0.5f,
        context = context
      )
      val inkSaverLetter = HouseholdPrintPacketEngine.renderSheetBitmap(
        sheet = sheet,
        snapshot = snapshot,
        options = PrintRenderOptions(
          inkMode = PrintInkMode.INK_SAVER,
          paperSize = PrintPaperSize.US_LETTER,
          dateWindowDays = 365
        ),
        pageNumber = 1,
        totalPages = 1,
        scale = 0.5f,
        context = context
      )

      assertEquals((PrintPaperSize.A4.renderWidthPx * 0.5f).toInt(), colorA4.width)
      assertEquals((PrintPaperSize.A4.renderHeightPx * 0.5f).toInt(), colorA4.height)
      assertEquals((PrintPaperSize.US_LETTER.renderWidthPx * 0.5f).toInt(), inkSaverLetter.width)
      assertEquals((PrintPaperSize.US_LETTER.renderHeightPx * 0.5f).toInt(), inkSaverLetter.height)

      // Confirm actual pixels were drawn (not an all-white blank canvas)
      assertTrue("Expected drawn pixels on $sheet (Color)", hasNonWhitePixel(colorA4))
      assertTrue("Expected drawn pixels on $sheet (Ink-Saver)", hasNonWhitePixel(inkSaverLetter))

      // Confirm Ink-Saver header uses clean white background inside header band vs Color tinted header
      val colorTopBand = colorA4.getPixel(colorA4.width / 2, (colorA4.height * 0.04f).toInt())
      val saverTopBand = inkSaverLetter.getPixel(inkSaverLetter.width / 2, (inkSaverLetter.height * 0.04f).toInt())
      assertNotEquals("Expected Color vs Ink-Saver header styling difference for $sheet", colorTopBand, saverTopBand)

      colorA4.recycle()
      inkSaverLetter.recycle()
    }
  }

  @Test
  fun emptySnapshot_rendersGracefully_andMarksSheetsAsSparse() {
    val emptySnapshot = HouseholdPrintDataSnapshot(householdName = "Empty Home", anchorDate = "2026-06-10")
    val defaultOpts = PrintRenderOptions()
    assertTrue(HouseholdPrintPacketEngine.isSheetSparse(PrintableSheetType.RELATIONSHIPS_DATES_CALENDAR, emptySnapshot, defaultOpts))
    assertTrue(HouseholdPrintPacketEngine.isSheetSparse(PrintableSheetType.HOME_MAINTENANCE_CHECKLIST, emptySnapshot, defaultOpts))
    assertTrue(HouseholdPrintPacketEngine.isSheetSparse(PrintableSheetType.WARDROBE_OUTFITS_CAPSULE, emptySnapshot, defaultOpts))

    val bmp = HouseholdPrintSheetRenderers.renderHomeMaintenanceBitmap(
      snapshot = emptySnapshot,
      options = PrintRenderOptions(inkMode = PrintInkMode.INK_SAVER),
      pageNumber = 1,
      totalPages = 1,
      width = 496,
      height = 701
    )
    assertTrue(bmp.width > 100 && bmp.height > 100)
    assertTrue(hasNonWhitePixel(bmp))
    bmp.recycle()
  }

  @Test
  fun privacyFilter_excludesPrivateContactsAndOutfitsByDefault() {
    val snapshot = buildRichSnapshot()
    val defaultSummaryContacts = HouseholdPrintPacketEngine.summarizeSheetContent(
      sheet = PrintableSheetType.EMERGENCY_EXTERNAL_CONTACTS,
      snapshot = snapshot,
      options = PrintRenderOptions(includePrivateNotes = false)
    )
    val privateSummaryContacts = HouseholdPrintPacketEngine.summarizeSheetContent(
      sheet = PrintableSheetType.EMERGENCY_EXTERNAL_CONTACTS,
      snapshot = snapshot,
      options = PrintRenderOptions(includePrivateNotes = true)
    )
    // With includePrivateNotes=false: 1 visible contact (Dr. Elena Patel)
    // With includePrivateNotes=true: 2 visible contacts (includes Private Legal Counsel)
    assertTrue(defaultSummaryContacts.contains("1"))
    assertTrue(privateSummaryContacts.contains("2"))
    assertNotEquals(defaultSummaryContacts, privateSummaryContacts)

    val defaultOutfits = HouseholdPrintPacketEngine.summarizeSheetContent(
      sheet = PrintableSheetType.WARDROBE_OUTFITS_CAPSULE,
      snapshot = snapshot,
      options = PrintRenderOptions(includePrivateNotes = false)
    )
    val privateOutfits = HouseholdPrintPacketEngine.summarizeSheetContent(
      sheet = PrintableSheetType.WARDROBE_OUTFITS_CAPSULE,
      snapshot = snapshot,
      options = PrintRenderOptions(includePrivateNotes = true)
    )
    assertNotEquals(defaultOutfits, privateOutfits)
  }

  @Test
  fun renderPacketPages_matchesPageCountAndExactPaperSizeSpecs() {
    val snapshot = buildRichSnapshot()

    // Verify exact PDF point geometry for Portrait A4 & US Letter
    assertEquals(595, PrintPaperSize.A4.pdfWidthPts)
    assertEquals(842, PrintPaperSize.A4.pdfHeightPts)
    assertEquals(612, PrintPaperSize.US_LETTER.pdfWidthPts)
    assertEquals(792, PrintPaperSize.US_LETTER.pdfHeightPts)

    // 1. Weekly Fridge Pack (5 pages, A4 Portrait)
    val fridgePages = HouseholdPrintPacketEngine.renderPacketPages(
      sheets = PrintPacketPreset.WEEKLY_FRIDGE_PACK.sheets,
      snapshot = snapshot,
      options = PrintRenderOptions(inkMode = PrintInkMode.COLOR, paperSize = PrintPaperSize.A4),
      scale = 0.4f,
      context = context
    )
    assertEquals(5, fridgePages.size)
    fridgePages.forEach { bmp ->
      assertEquals((PrintPaperSize.A4.renderWidthPx * 0.4f).toInt(), bmp.width)
      assertEquals((PrintPaperSize.A4.renderHeightPx * 0.4f).toInt(), bmp.height)
      assertTrue(hasNonWhitePixel(bmp))
      bmp.recycle()
    }

    // 2. Relationships & Gift Binder (3 pages, US Letter, Ink-Saver)
    val binderPages = HouseholdPrintPacketEngine.renderPacketPages(
      sheets = PrintPacketPreset.RELATIONSHIPS_GIFT_BINDER.sheets,
      snapshot = snapshot,
      options = PrintRenderOptions(
        inkMode = PrintInkMode.INK_SAVER,
        paperSize = PrintPaperSize.US_LETTER,
        dateWindowDays = 365
      ),
      scale = 0.4f,
      context = context
    )
    assertEquals(3, binderPages.size)
    binderPages.forEach { bmp ->
      assertEquals((PrintPaperSize.US_LETTER.renderWidthPx * 0.4f).toInt(), bmp.width)
      assertEquals((PrintPaperSize.US_LETTER.renderHeightPx * 0.4f).toInt(), bmp.height)
      assertTrue(hasNonWhitePixel(bmp))
      bmp.recycle()
    }

    // 3. Empty packet returns empty list
    val emptyPages = HouseholdPrintPacketEngine.renderPacketPages(
      sheets = emptyList(),
      snapshot = snapshot,
      options = PrintRenderOptions(),
      scale = 0.4f,
      context = context
    )
    assertTrue(emptyPages.isEmpty())
  }

  @Test
  fun printCenterStateDelegate_reordersSheetsSwitchesPresetsAndPersistsPreferences() = runBlocking {
    val delegateScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    val storage = SettingsStorageManager(context)
    var openedCenterCount = 0

    val delegate = PrintCenterStateDelegate(
      scope = delegateScope,
      settingsStorageManager = storage,
      onOpenPrintCenterScreen = { openedCenterCount++ },
      showBanner = {}
    )
    delay(150)

    // Select Relationships & Gift Binder preset
    delegate.selectPreset(PrintPacketPreset.RELATIONSHIPS_GIFT_BINDER)
    delay(150)
    assertEquals(PrintPacketPreset.RELATIONSHIPS_GIFT_BINDER, delegate.activePreset.value)
    assertEquals(3, delegate.selectedSheets.value.size)
    assertEquals(365, delegate.renderOptions.value.dateWindowDays)

    // Move second sheet up -> custom order clears preset match
    val secondSheet = delegate.selectedSheets.value[1]
    delegate.moveSheetUp(secondSheet)
    delay(150)
    assertEquals(secondSheet, delegate.selectedSheets.value[0])
    assertNull(delegate.activePreset.value)

    // Toggle Ink-Saver & US Letter and verify persistence across reload
    delegate.setInkMode(PrintInkMode.INK_SAVER)
    delegate.setPaperSize(PrintPaperSize.US_LETTER)
    var persistedBundle = storage.getCurrentBundle()
    repeat(20) {
      if (persistedBundle.printCenterInkMode == PrintInkMode.INK_SAVER.name &&
        persistedBundle.printCenterPaperSize == PrintPaperSize.US_LETTER.name
      ) return@repeat
      delay(100)
      persistedBundle = storage.getCurrentBundle()
    }
    assertEquals(PrintInkMode.INK_SAVER.name, persistedBundle.printCenterInkMode)
    assertEquals(PrintPaperSize.US_LETTER.name, persistedBundle.printCenterPaperSize)

    val reloaded = PrintCenterStateDelegate(
      scope = delegateScope,
      settingsStorageManager = storage,
      onOpenPrintCenterScreen = {},
      showBanner = {}
    )
    repeat(20) {
      if (reloaded.renderOptions.value.inkMode == PrintInkMode.INK_SAVER &&
        reloaded.renderOptions.value.paperSize == PrintPaperSize.US_LETTER &&
        reloaded.selectedSheets.value == delegate.selectedSheets.value
      ) return@repeat
      delay(100)
    }
    assertEquals(PrintInkMode.INK_SAVER, reloaded.renderOptions.value.inkMode)
    assertEquals(PrintPaperSize.US_LETTER, reloaded.renderOptions.value.paperSize)
    assertEquals(delegate.selectedSheets.value, reloaded.selectedSheets.value)
    // Privacy always defaults back to false on fresh start
    assertFalse(reloaded.renderOptions.value.includePrivateNotes)

    // Quick Print escalation opens Print Center with requested sheets
    delegate.openPrintCenterWithSheets(
      sheets = listOf(PrintableSheetType.HOME_MAINTENANCE_CHECKLIST),
      recommendedDateWindowDays = 30
    )
    delay(100)
    assertEquals(1, openedCenterCount)
    assertEquals(listOf(PrintableSheetType.HOME_MAINTENANCE_CHECKLIST), delegate.selectedSheets.value)
  }

  @Test
  fun printCenterScreen_presetClickInkSaverAndClearAllBehavior() {
    val snapshot = buildRichSnapshot()
    var selectedSheets by mutableStateOf(PrintPacketPreset.WEEKLY_FRIDGE_PACK.sheets)
    var activePreset by mutableStateOf<PrintPacketPreset?>(PrintPacketPreset.WEEKLY_FRIDGE_PACK)
    var options by mutableStateOf(PrintRenderOptions())
    var previewIndex by mutableIntStateOf(0)

    composeTestRule.setContent {
      MyApplicationTheme {
        PrintCenterScreen(
          snapshot = snapshot,
          selectedSheets = selectedSheets,
          activePreset = activePreset,
          renderOptions = options,
          activePreviewIndex = previewIndex,
          onSelectPreset = { preset ->
            activePreset = preset
            selectedSheets = preset.sheets
            previewIndex = 0
          },
          onToggleSheet = { sheet ->
            selectedSheets = if (sheet in selectedSheets) selectedSheets - sheet else selectedSheets + sheet
            activePreset = null
          },
          onMoveSheetUp = {},
          onMoveSheetDown = {},
          onClearSelection = {
            selectedSheets = emptyList()
            activePreset = null
            previewIndex = 0
          },
          onSetInkMode = { options = options.copy(inkMode = it) },
          onSetPaperSize = { options = options.copy(paperSize = it) },
          onSetDateWindowDays = { options = options.copy(dateWindowDays = it) },
          onToggleIncludeBranding = { options = options.copy(includeBrandingHeader = !options.includeBrandingHeader) },
          onToggleIncludePrivateNotes = { options = options.copy(includePrivateNotes = !options.includePrivateNotes) },
          onSetActivePreviewIndex = { previewIndex = it },
          onDispatchResult = { _, _, _ -> },
          onBack = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("print_center_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("print_preset_relationships_gift_binder").performClick()
    composeTestRule.waitForIdle()
    assertEquals(PrintPacketPreset.RELATIONSHIPS_GIFT_BINDER, activePreset)
    assertEquals(3, selectedSheets.size)

    composeTestRule.onNodeWithTag("print_center_list")
      .performScrollToNode(hasTestTag("print_ink_saver"))
    composeTestRule.onNodeWithTag("print_ink_saver").performClick()
    composeTestRule.waitForIdle()
    assertEquals(PrintInkMode.INK_SAVER, options.inkMode)

    composeTestRule.onNodeWithTag("print_center_list")
      .performScrollToNode(hasTestTag("btn_clear_print_selection"))
    composeTestRule.onNodeWithTag("btn_clear_print_selection").performClick()
    composeTestRule.waitForIdle()
    assertTrue(selectedSheets.isEmpty())
    composeTestRule.onNodeWithTag("btn_print_packet").assertIsNotEnabled()
    composeTestRule.onNodeWithTag("btn_share_packet_pdf").assertIsNotEnabled()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w320dp-h540dp-mdpi")
  fun quickPrintSheetDialog_customizeButtonEscalatesToPrintCenter() {
    val snapshot = buildRichSnapshot()
    var escalatedSheets: List<PrintableSheetType>? = null

    composeTestRule.setContent {
      MyApplicationTheme {
        QuickPrintSheetDialog(
          request = QuickPrintSheetRequest(
            title = "Home Maintenance Checklist",
            subtitle = "Print or share maintenance tasks",
            sheets = listOf(PrintableSheetType.HOME_MAINTENANCE_CHECKLIST),
            recommendedDateWindowDays = 30
          ),
          snapshot = snapshot,
          renderOptions = PrintRenderOptions(),
          onSetInkMode = {},
          onSetPaperSize = {},
          onOpenInPrintCenter = { sheets, _ -> escalatedSheets = sheets },
          onDispatchResult = { _, _, _ -> },
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("quick_print_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("quick_print_open_center_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(listOf(PrintableSheetType.HOME_MAINTENANCE_CHECKLIST), escalatedSheets)
  }

  private fun hasNonWhitePixel(bitmap: android.graphics.Bitmap): Boolean {
    val stepX = (bitmap.width / 24).coerceAtLeast(1)
    val stepY = (bitmap.height / 32).coerceAtLeast(1)
    var y = 0
    while (y < bitmap.height) {
      var x = 0
      while (x < bitmap.width) {
        val px = bitmap.getPixel(x, y)
        if (Color.red(px) < 245 || Color.green(px) < 245 || Color.blue(px) < 245) {
          return true
        }
        x += stepX
      }
      y += stepY
    }
    return false
  }
}
