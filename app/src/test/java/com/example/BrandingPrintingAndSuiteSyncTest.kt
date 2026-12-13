package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.util.Base64
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.local.SettingsStorageManager
import com.example.familyos.data.remote.HouseholdFirestoreRepository
import com.example.familyos.data.remote.HouseholdWorkspaceSyncRepository
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.domain.AppBrandingController
import com.example.familyos.domain.FamilyDocumentPrinter
import com.example.familyos.domain.RecipeCardPrinter
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.AppLogoMode
import com.example.familyos.model.AuthSessionState
import com.example.familyos.model.CalendarEventCategory
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdCreatorAuthority
import com.example.familyos.model.HouseholdNote
import com.example.familyos.model.HouseholdPermissionsPolicy
import com.example.familyos.model.HouseholdRolePreset
import com.example.familyos.model.LauncherIconPreset
import com.example.familyos.model.LauncherPhotoFrameStyle
import com.example.familyos.model.MaintenanceHealthStatus
import com.example.familyos.model.MaintenanceScheduleType
import com.example.familyos.model.MaintenanceServiceLog
import com.example.familyos.model.MaintenanceSystemCategory
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.MealType
import com.example.familyos.model.MemberPermissionProfile
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.RecipeIngredient
import com.example.familyos.model.SyncQueueDeduplicator
import com.example.familyos.ui.delegates.GovernanceBrandingStateDelegate
import com.example.familyos.widget.FamilyKitchenWidgetProvider
import com.example.familyos.widget.WidgetSnapshotData
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import com.example.familyos.data.remote.CloudHouseholdPermissions
import com.example.familyos.data.remote.CloudPayloadMapper
import com.example.familyos.domain.GoogleCalendarConnector
import com.example.familyos.model.GovernancePolicySerializer
import com.example.familyos.model.SpaceWorkspace
import com.example.familyos.ui.components.FamilyCalendarGlassContent
import com.example.familyos.ui.components.FamilyOSRoyalIndigoSidebar
import com.example.familyos.ui.screens.MealCalendarScreen
import com.example.ui.theme.MyApplicationTheme
import org.junit.Rule
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BrandingPrintingAndSuiteSyncTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var database: AppDatabase
  private lateinit var repository: MealPlanningRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    AppBrandingController.cacheBranding(context, AppBrandingConfig())
    database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repository = MealPlanningRepository(database)
  }

  @After
  fun tearDown() {
    AppBrandingController.clearPersistedCustomIcons(context)
    AppBrandingController.cacheBranding(context, AppBrandingConfig())
    database.close()
  }

  private fun createSolidPngBase64(color: Int, sizePx: Int = 64): String {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    bmp.eraseColor(color)
    val out = ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.JPEG, 95, out)
    bmp.recycle()
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
  }

  @Test
  fun testAppBrandingController_cacheRoundTrip_logoBitmaps_andAdaptiveIcon() {
    val coralBase64 = createSolidPngBase64(Color.rgb(244, 114, 94), sizePx = 80)
    val customConfig = AppBrandingConfig(
      appName = "Rivera Hearth",
      logoMode = AppLogoMode.CUSTOM_PHOTO,
      logoPhotoBase64 = coralBase64,
      launcherIconPreset = LauncherIconPreset.WARM_TERRACOTTA
    )

    AppBrandingController.cacheBranding(context, customConfig)
    val cached = AppBrandingController.getCachedBranding(context)
    assertEquals("Rivera Hearth", cached.effectiveAppName)
    assertEquals(AppLogoMode.CUSTOM_PHOTO, cached.logoMode)
    assertTrue(cached.hasCustomPhoto)
    assertEquals(LauncherIconPreset.WARM_TERRACOTTA, cached.launcherIconPreset)

    val decoded = AppBrandingController.decodeCachedLogoBitmap(context)
    assertNotNull(decoded)
    assertEquals(AppBrandingController.THUMBNAIL_ICON_SIZE_PX, decoded!!.width)
    assertEquals(AppBrandingController.THUMBNAIL_ICON_SIZE_PX, decoded.height)

    val circular = AppBrandingController.createCircularLogoBitmap(decoded, sizePx = 96)
    assertEquals(96, circular.width)
    assertEquals(96, circular.height)
    assertEquals(0, Color.alpha(circular.getPixel(0, 0)))
    assertNotEquals(0, Color.alpha(circular.getPixel(48, 48)))

    val framedAdaptive = AppBrandingController.buildAdaptiveLauncherBitmap(
      source = decoded,
      frameStyle = LauncherPhotoFrameStyle.ADAPTIVE_FRAMED_MOOD
    )
    assertEquals(216, framedAdaptive.width)
    assertEquals(216, framedAdaptive.height)

    val fullBleedAdaptive = AppBrandingController.buildAdaptiveLauncherBitmap(
      source = decoded,
      frameStyle = LauncherPhotoFrameStyle.ADAPTIVE_FULL_BLEED
    )
    assertEquals(216, fullBleedAdaptive.width)
    assertEquals(216, fullBleedAdaptive.height)

    // Clearing logo falls back cleanly without throwing
    AppBrandingController.cacheBranding(context, AppBrandingConfig())
    assertNull(AppBrandingController.decodeCachedLogoBitmap(context))

    decoded.recycle()
    circular.recycle()
    framedAdaptive.recycle()
    fullBleedAdaptive.recycle()
  }

  @Test
  fun testFamilyDocumentPrinter_andRecipeCardPrinter_renderCustomBrandingHeaders() {
    val goldBase64 = createSolidPngBase64(Color.rgb(245, 196, 48), sizePx = 96)
    val sampleRecipe = Recipe(
      id = "rec_brand_test",
      title = "Lemon Herb Salmon",
      description = "Bright sheet-pan dinner",
      category = RecipeCategory.DINNER,
      prepTimeMinutes = 10,
      cookTimeMinutes = 20,
      servings = 4,
      difficulty = "Easy",
      estimatedCostCents = 1850,
      ingredients = listOf(RecipeIngredient("Salmon", 1.5, "lbs", "")),
      instructions = listOf("Season fish", "Roast at 400F for 20 minutes")
    )
    val sampleMeal = PlannedMeal(
      id = "meal_brand_test",
      dateString = "2026-11-29",
      mealType = MealType.DINNER,
      recipeId = sampleRecipe.id,
      customTitle = sampleRecipe.title,
      servings = 4,
      assignedMemberId = "mem_1"
    )
    val sampleMember = FamilyMember(
      id = "mem_1",
      name = "Alice Rivera",
      role = "Parent",
      avatarColorHex = "#10B981"
    )

    // 1. Default branding render (no custom logo)
    AppBrandingController.cacheBranding(context, AppBrandingConfig())
    val defaultScheduleBmp = FamilyDocumentPrinter.renderWeeklyScheduleBitmap(
      anchorDate = "2026-11-29",
      plannedMeals = listOf(sampleMeal),
      recipes = listOf(sampleRecipe),
      familyMembers = listOf(sampleMember),
      width = 1240,
      height = 1754,
      context = context
    )
    val defaultCookbookBmp = RecipeCardPrinter.renderRecipeBookFullPageBitmap(
      context = context,
      recipe = sampleRecipe,
      recipeIndex = 1,
      totalRecipes = 1,
      width = 1240,
      height = 1754
    )

    // 2. Custom App Name + custom gold logo cached
    AppBrandingController.cacheBranding(
      context,
      AppBrandingConfig(
        appName = "Rivera Kitchen",
        logoMode = AppLogoMode.CUSTOM_PHOTO,
        logoPhotoBase64 = goldBase64
      )
    )
    val brandedScheduleBmp = FamilyDocumentPrinter.renderWeeklyScheduleBitmap(
      anchorDate = "2026-11-29",
      plannedMeals = listOf(sampleMeal),
      recipes = listOf(sampleRecipe),
      familyMembers = listOf(sampleMember),
      width = 1240,
      height = 1754,
      context = context
    )
    val brandedCookbookBmp = RecipeCardPrinter.renderRecipeBookFullPageBitmap(
      context = context,
      recipe = sampleRecipe,
      recipeIndex = 1,
      totalRecipes = 1,
      width = 1240,
      height = 1754
    )
    val brandedCardBmp = RecipeCardPrinter.renderCardBitmap(
      context = context,
      recipe = sampleRecipe,
      monogram = "RK",
      fillInDetails = true,
      customNote = "Family favorite",
      width = 800,
      height = 800
    )

    assertEquals(1240, brandedScheduleBmp.width)
    assertEquals(1754, brandedScheduleBmp.height)
    assertEquals(1240, brandedCookbookBmp.width)
    assertEquals(1754, brandedCookbookBmp.height)
    assertEquals(800, brandedCardBmp.width)
    assertEquals(800, brandedCardBmp.height)

    // Emblem center pixel inside banner must reflect the custom gold logo instead of dark teal header background
    assertNotEquals(
      defaultScheduleBmp.getPixel(114, 102),
      brandedScheduleBmp.getPixel(114, 102)
    )
    assertNotEquals(
      defaultCookbookBmp.getPixel(98, 101),
      brandedCookbookBmp.getPixel(98, 101)
    )

    defaultScheduleBmp.recycle()
    defaultCookbookBmp.recycle()
    brandedScheduleBmp.recycle()
    brandedCookbookBmp.recycle()
    brandedCardBmp.recycle()
  }

  @Test
  fun testHouseholdSuiteDao_offlinePersistence_outboxQueueing_andCloudMergeProtection() = runTest {
    val task = MaintenanceTask(
      id = "maint_hvac_1",
      title = "Replace Upstairs HVAC Filter",
      systemCategory = MaintenanceSystemCategory.HVAC,
      scheduleType = MaintenanceScheduleType.SEASONAL,
      dueDateString = "2026-12-01",
      status = MaintenanceTaskStatus.DUE_SOON,
      assignedMemberId = "mem_1",
      assignedMemberName = "Alice",
      estimatedCostCents = 2500,
      notes = "20x25x1 MERV 11",
      checklistPinned = true
    )
    val workerVisitLog = MaintenanceServiceLog(
      id = "mlog_worker_1",
      taskId = task.id,
      systemCategory = MaintenanceSystemCategory.HVAC,
      title = "Furnace Blower Diagnostic",
      serviceDateString = "2026-11-28",
      itemCount = 1,
      costCents = 14500,
      providerOrNotes = "Ordered replacement capacitor",
      healthStatus = MaintenanceHealthStatus.NEEDS_ATTENTION,
      performedByMemberName = "Alice",
      isExternalWorkerVisit = true,
      workerName = "Carlos Mendez",
      companyName = "Apex Comfort HVAC",
      visitType = "Repair",
      problemReported = "Weak upstairs airflow in evenings",
      isProblemSolved = false,
      promisedCallbackDateString = "2026-12-03"
    )
    val note = HouseholdNote(
      id = "hnote_1",
      title = "Buy water softener salt",
      body = "2 bags of solar salt pellets",
      dueLabel = "This Weekend",
      pinned = true,
      completed = false,
      authorMemberName = "Bob"
    )
    val event = FamilyCalendarEvent(
      id = "cal_1",
      title = "HVAC Follow-Up Visit",
      dateString = "2026-12-03",
      startTime = "10:00",
      endTime = "11:30",
      eventCategory = CalendarEventCategory.APPOINTMENT,
      memberIds = listOf("mem_1"),
      memberNames = listOf("Alice"),
      locationOrNote = "Apex Comfort callback",
      colorKey = "indigo"
    )

    // 1. Offline mutations write to Room AND atomically enqueue sync_queue rows
    repository.saveMaintenanceTask(task)
    repository.saveMaintenanceTask(task.copy(status = MaintenanceTaskStatus.COMPLETED, completedAtMillis = 123456L))
    repository.saveMaintenanceServiceLog(workerVisitLog)
    repository.saveHouseholdNote(note)
    repository.saveCalendarEvent(event)

    val savedTasks = repository.getCurrentMaintenanceTasksSnapshot()
    assertEquals(1, savedTasks.size)
    assertEquals(MaintenanceTaskStatus.COMPLETED, savedTasks.first().status)

    val savedLogs = repository.getCurrentMaintenanceServiceLogsSnapshot()
    assertEquals(1, savedLogs.size)
    assertTrue(savedLogs.first().isExternalWorkerVisit)
    assertEquals("Carlos Mendez", savedLogs.first().workerName)
    assertEquals("Apex Comfort HVAC", savedLogs.first().companyName)
    assertFalse(savedLogs.first().isProblemSolved)
    assertEquals("2026-12-03", savedLogs.first().promisedCallbackDateString)

    assertEquals(1, repository.getCurrentHouseholdNotesSnapshot().size)
    assertEquals(1, repository.getCurrentCalendarEventsSnapshot().size)

    // 2. Verify sync_queue outbox contains all 4 suite entity types & deduplicates double edit on maint_hvac_1
    val rawQueue = database.syncQueueDao().getPendingSyncOperations()
    assertEquals(5, rawQueue.size)
    val deduped = SyncQueueDeduplicator.deduplicateChronologically(rawQueue)
    assertEquals(4, deduped.size)
    assertEquals(
      setOf("MAINTENANCE_TASK", "MAINTENANCE_SERVICE_LOG", "HOUSEHOLD_NOTE", "CALENDAR_EVENT"),
      deduped.map { it.effectiveOperation.entityType }.toSet()
    )

    // 3. Stale cloud snapshot must NOT overwrite pending local offline edit on maint_hvac_1
    val staleCloudTask = task.copy(status = MaintenanceTaskStatus.OVERDUE, title = "Stale Cloud Title")
    val mergedChanged = repository.applyCloudMaintenanceTasksSnapshot(listOf(staleCloudTask))
    assertFalse(mergedChanged)
    val afterCloudMerge = repository.getCurrentMaintenanceTasksSnapshot()
    assertEquals(MaintenanceTaskStatus.COMPLETED, afterCloudMerge.first().status)
    assertEquals("Replace Upstairs HVAC Filter", afterCloudMerge.first().title)

    // 4. Offline delete removes local row and enqueues DELETE operation that supersedes prior UPSERTs
    repository.deleteMaintenanceTask(task.id)
    assertTrue(repository.getCurrentMaintenanceTasksSnapshot().isEmpty())
    val dedupedAfterDelete = SyncQueueDeduplicator.deduplicateChronologically(
      database.syncQueueDao().getPendingSyncOperations()
    )
    val maintOp = dedupedAfterDelete.first { it.effectiveOperation.entityType == "MAINTENANCE_TASK" }
    assertEquals("DELETE", maintOp.effectiveOperation.operationType)
    assertEquals(3, maintOp.coveredIdempotencyKeys.size)
  }

  @Test
  fun testUploadedIconBitmapProcessing_centerCropsSaves512And192PngsAndPersists() {
    // 900x600 non-square image: red side bars (x < 150 or x >= 750) and royal blue center 600x600 square
    val nonSquare = Bitmap.createBitmap(900, 600, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(nonSquare)
    val paint = Paint()
    paint.color = Color.rgb(220, 38, 38)
    canvas.drawRect(0f, 0f, 900f, 600f, paint)
    paint.color = Color.rgb(37, 99, 235)
    canvas.drawRect(150f, 0f, 750f, 600f, paint)

    val result = AppBrandingController.processAndPersistCustomIcon(context, nonSquare)
    nonSquare.recycle()

    assertTrue("Processing should succeed", result.isSuccess)
    val processed = result.getOrThrow()

    assertTrue(processed.fullIconFile.exists())
    assertTrue(processed.thumbnailFile.exists())
    assertEquals(512, processed.fullWidth)
    assertEquals(512, processed.fullHeight)
    assertEquals(192, processed.thumbWidth)
    assertEquals(192, processed.thumbHeight)
    assertTrue(processed.syncBase64.isNotBlank())
    assertTrue(processed.syncBase64.length <= AppBrandingConfig.MAX_LOGO_BASE64_CHARS)

    // Verify persisted 512x512 PNG decodes cleanly and preserves center-cropped blue pixels (no red bars)
    val loaded512 = BitmapFactory.decodeFile(processed.fullIconFile.absolutePath)
    assertNotNull(loaded512)
    assertEquals(512, loaded512.width)
    assertEquals(512, loaded512.height)
    val edgePixel = loaded512.getPixel(4, 256)
    assertTrue("Edge pixel should be blue after center-crop", Color.blue(edgePixel) > 200 && Color.red(edgePixel) < 80)

    val loaded192 = AppBrandingController.loadCustomThumbnail192(context)
    assertNotNull(loaded192)
    assertEquals(192, loaded192!!.width)
    assertEquals(192, loaded192.height)

    // Verify loadBestLogoBitmap uses high-res 512x512 vs 192x192 thumbnail when hash matches
    val branding = AppBrandingConfig(
      appName = "Blue Crest Home",
      logoMode = AppLogoMode.CUSTOM_PHOTO,
      logoPhotoBase64 = processed.syncBase64
    )
    val highRes = AppBrandingController.loadBestLogoBitmap(context, branding, preferHighRes = true)
    val thumbRes = AppBrandingController.loadBestLogoBitmap(context, branding, preferHighRes = false)
    assertNotNull(highRes)
    assertNotNull(thumbRes)
    assertEquals(512, highRes!!.width)
    assertEquals(192, thumbRes!!.width)

    loaded512.recycle()
    loaded192.recycle()
    highRes.recycle()
    thumbRes.recycle()

    // Clearing persisted icons removes internal storage files cleanly
    AppBrandingController.clearPersistedCustomIcons(context)
    assertFalse(AppBrandingController.getCustomIcon512File(context).exists())
    assertFalse(AppBrandingController.getCustomThumbnail192File(context).exists())
    assertNull(AppBrandingController.loadCustomIcon512(context))
    assertNull(AppBrandingController.loadCustomThumbnail192(context))
  }

  @Test
  fun testNonAdminCannotOverwriteCustomBranding_andAdminCanUpdateAndReset() = runTest {
    val application = ApplicationProvider.getApplicationContext<Application>()
    if (FirebaseApp.getApps(application).isEmpty()) {
      FirebaseApp.initializeApp(
        application,
        FirebaseOptions.Builder()
          .setProjectId("familyos-test-project")
          .setApplicationId("1:1234567890:android:testapp")
          .setApiKey("AIzaSyTestKeyForRobolectricOnly")
          .build()
      )
    }
    val initialLogoBase64 = createSolidPngBase64(Color.rgb(20, 184, 166), sizePx = 64)
    val initialBranding = AppBrandingConfig(
      appName = "Rivera Sanctuary",
      logoMode = AppLogoMode.CUSTOM_PHOTO,
      logoPhotoBase64 = initialLogoBase64,
      updatedByName = "Sarah"
    ).sanitized()
    AppBrandingController.cacheBranding(context, initialBranding)

    val permissionsPolicy = MutableStateFlow(HouseholdPermissionsPolicy(appBranding = initialBranding))
    val appBrandingFlow = MutableStateFlow(initialBranding)
    val nonAdminProfile = MemberPermissionProfile.fromPreset(
      preset = HouseholdRolePreset.ADULT,
      memberId = "mem_guest",
      memberUid = "uid_adult",
      displayName = "Mark"
    )
    val actorGovernance = MutableStateFlow(
      ActorGovernanceContext(
        actorMemberId = "mem_guest",
        actorName = "Mark",
        actorUid = "uid_adult",
        isFoundingCreator = false,
        isCoAdmin = false,
        effectiveProfile = nonAdminProfile
      )
    )
    val banners = mutableListOf<String>()
    var persistedCalls = 0
    var handledRevision = 0L

    val delegate = GovernanceBrandingStateDelegate(
      application = application,
      scope = backgroundScope,
      repository = repository,
      settingsStorageManager = SettingsStorageManager(application),
      workspaceSyncRepo = HouseholdWorkspaceSyncRepository(application),
      householdRepo = HouseholdFirestoreRepository(application),
      permissionsPolicy = permissionsPolicy,
      householdAdminUids = MutableStateFlow(listOf("uid_creator")),
      approvedMemberUids = MutableStateFlow(listOf("uid_creator", "uid_adult")),
      householdDocId = MutableStateFlow(""),
      authSessionState = MutableStateFlow(AuthSessionState.GuestLocal()),
      creatorAuthority = MutableStateFlow(HouseholdCreatorAuthority()),
      pendingHomeIconPinPrompt = MutableStateFlow(null),
      actorGovernance = actorGovernance,
      appBranding = appBrandingFlow,
      getHandledLauncherIconRevision = { handledRevision },
      setHandledLauncherIconRevision = { handledRevision = it },
      getAppliedResetEpochMillis = { 0L },
      setAppliedResetEpochMillis = {},
      primaryMemberIdForUid = { "" },
      getActivePersonName = { "Mark" },
      resolveActiveMoodLauncherColors = { 0xFF122925.toInt() to 0xFF81C784.toInt() },
      syncLauncherIconPresetIfNeeded = {},
      persistAndSyncPermissionsPolicy = { nextPolicy, _ ->
        persistedCalls++
        permissionsPolicy.value = nextPolicy
        appBrandingFlow.value = nextPolicy.appBranding.sanitized()
      },
      activeCloudSyncContext = { null },
      onApplySettingsResetBundle = { _, _, _ -> },
      onClearKitchenUiFilters = {},
      rearmAllAlarms = {},
      refreshStorageAudit = {},
      showBanner = { banners.add(it) }
    )

    // 1. Non-admin member MUST be blocked from editing, uploading, or resetting branding
    delegate.updateAppBranding(
      AppBrandingConfig(appName = "Hijacked Name", logoMode = AppLogoMode.MONOGRAM_BADGE)
    )
    delegate.resetAppBrandingToDefault()
    val pickResult = delegate.processPickedAppLogoUri(Uri.parse("content://test/fake_logo.png"))

    assertEquals(0, persistedCalls)
    assertEquals("Rivera Sanctuary", permissionsPolicy.value.appBranding.effectiveAppName)
    assertEquals(initialLogoBase64, permissionsPolicy.value.appBranding.logoPhotoBase64)
    assertEquals("Rivera Sanctuary", AppBrandingController.getCachedBranding(context).effectiveAppName)
    assertTrue(pickResult.isFailure)
    assertTrue(pickResult.exceptionOrNull() is SecurityException)
    assertTrue(banners.any { it.contains("Co-Admin", ignoreCase = true) })

    // 2. Promote actor to Admin -> update succeeds, enforces 24-char cap, and persists cache
    val adminProfile = MemberPermissionProfile.fromPreset(
      preset = HouseholdRolePreset.CO_ADMIN,
      memberId = "mem_admin",
      memberUid = "uid_creator",
      displayName = "Sarah"
    )
    actorGovernance.value = ActorGovernanceContext(
      actorMemberId = "mem_admin",
      actorName = "Sarah",
      actorUid = "uid_creator",
      isFoundingCreator = true,
      isCoAdmin = true,
      effectiveProfile = adminProfile
    )

    val newLogoBase64 = createSolidPngBase64(Color.rgb(99, 102, 241), sizePx = 64)
    delegate.updateAppBranding(
      AppBrandingConfig(
        appName = "Rivera Extended Household App Name Exceeding Limit",
        logoMode = AppLogoMode.CUSTOM_PHOTO,
        logoPhotoBase64 = newLogoBase64
      )
    )
    assertEquals(1, persistedCalls)
    val saved = permissionsPolicy.value.appBranding
    assertTrue(saved.effectiveAppName.length <= AppBrandingConfig.MAX_APP_NAME_CHARS)
    assertEquals(24, saved.effectiveAppName.length)
    assertEquals(saved.effectiveAppName, AppBrandingController.getCachedBranding(context).effectiveAppName)
    assertTrue(AppBrandingController.getCustomIcon512File(context).exists())

    // 3. Admin reset restores default name and deletes local PNG icon files
    delegate.resetAppBrandingToDefault()
    assertEquals(2, persistedCalls)
    assertEquals(AppBrandingConfig.DEFAULT_APP_NAME, permissionsPolicy.value.appBranding.effectiveAppName)
    assertFalse(permissionsPolicy.value.appBranding.hasCustomPhoto)
    assertFalse(AppBrandingController.getCustomIcon512File(context).exists())
    assertFalse(AppBrandingController.getCustomThumbnail192File(context).exists())
  }

  @Test
  fun testCustomBrandingPropagatesToWidgetAndRecentAppsTaskDescription() {
    val amberSrc = Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.rgb(245, 158, 11))
    }
    val processed = AppBrandingController.processAndPersistCustomIcon(context, amberSrc).getOrThrow()
    amberSrc.recycle()

    val customBranding = AppBrandingConfig(
      appName = "Rivera Kitchen",
      logoMode = AppLogoMode.CUSTOM_PHOTO,
      logoPhotoBase64 = processed.syncBase64
    ).sanitized()
    AppBrandingController.cacheBranding(context, customBranding)

    // 1. Verify FamilyKitchenWidgetProvider renders custom App Name & circular custom logo bitmap
    val snapshot = WidgetSnapshotData(
      householdName = customBranding.effectiveAppName,
      dateSubtitle = "Today • Sun, Nov 29",
      todayMeals = emptyList(),
      recipesMap = emptyMap(),
      unpurchasedGroceryCount = 2,
      appBranding = customBranding
    )
    val remoteViews = FamilyKitchenWidgetProvider.buildRemoteViews(context, snapshot)
    val inflated = remoteViews.apply(context, FrameLayout(context))
    val titleView = inflated.findViewById<TextView>(R.id.widget_household_title)
    val logoView = inflated.findViewById<ImageView>(R.id.widget_household_logo)
    assertNotNull(titleView)
    assertNotNull(logoView)
    assertEquals("Rivera Kitchen", titleView.text.toString())
    val logoDrawable = logoView.drawable as? BitmapDrawable
    assertNotNull("Widget logo should use the circular custom bitmap", logoDrawable)
    assertEquals(96, logoDrawable!!.bitmap.width)
    assertEquals(96, logoDrawable.bitmap.height)

    // 2. Verify Recent Apps ActivityManager.TaskDescription carries custom App Name & icon
    val customTaskDesc = AppBrandingController.buildTaskDescription(
      context = context,
      branding = customBranding,
      primaryColorArgb = 0xFF1E3A8A.toInt()
    )
    assertEquals("Rivera Kitchen", customTaskDesc.label)

    // 3. Fallback when branding is reset to default
    AppBrandingController.clearPersistedCustomIcons(context)
    val defaultTaskDesc = AppBrandingController.buildTaskDescription(
      context = context,
      branding = AppBrandingConfig(),
      primaryColorArgb = 0xFF1E3A8A.toInt()
    )
    assertEquals(AppBrandingConfig.DEFAULT_APP_NAME, defaultTaskDesc.label)
  }

  @Test
  fun testCloudBrandingSyncPayload_respectsFirestoreSizeLimit_andReplaysOfflineOutbox() = runTest {
    val logoBase64 = createSolidPngBase64(Color.rgb(16, 185, 129), sizePx = 128)
    val customBranding = AppBrandingConfig(
      appName = "Rivera Sanctuary Extended Title",
      appTagline = "Quiet Family Rhythms",
      logoMode = AppLogoMode.CUSTOM_PHOTO,
      logoPhotoBase64 = logoBase64,
      launcherIconPreset = LauncherIconPreset.WARM_TERRACOTTA,
      updatedByName = "Alice"
    )
    // Add many large member profiles to push naive serialization close to/beyond 62 KB
    val largeProfiles = (1..40).associate { idx ->
      val memberId = "mem_$idx"
      memberId to MemberPermissionProfile.fromPreset(
        preset = HouseholdRolePreset.ADULT,
        memberId = memberId,
        memberUid = "uid_$idx",
        displayName = "Household Member Number $idx " + "X".repeat(300)
      )
    }
    val policy = HouseholdPermissionsPolicy(
      adminUids = listOf("uid_creator"),
      profilesByMemberId = largeProfiles,
      appBranding = customBranding
    )

    val boundedJson = GovernancePolicySerializer.toBoundedCloudJson(policy, maxChars = 62000)
    assertTrue("Bounded cloud JSON must stay <= 62000 chars", boundedJson.length <= 62000)

    // Must parse cleanly back into valid domain policy without JSON corruption
    val fields = CloudPayloadMapper.permissionsMutableFields(
      policy = policy,
      adminUids = listOf("uid_creator"),
      memberUids = listOf("uid_creator", "uid_member")
    )
    val policyJson = fields["policyJson"] as String
    assertTrue(policyJson.length <= 62000)

    val remoteDoc = CloudHouseholdPermissions(
      householdId = "house_1",
      memberUids = listOf("uid_creator", "uid_member"),
      adminUids = listOf("uid_creator"),
      policyJson = policyJson
    )
    val hydrated = remoteDoc.toDomainModel()
    assertEquals("Rivera Sanctuary Extende", hydrated.appBranding.effectiveAppName)
    assertTrue(hydrated.appBranding.effectiveAppName.length <= AppBrandingConfig.MAX_APP_NAME_CHARS)
    assertEquals(AppLogoMode.CUSTOM_PHOTO, hydrated.appBranding.logoMode)
    assertTrue(hydrated.appBranding.logoPhotoBase64.isNotBlank())

    // Offline outbox queueing for PERMISSIONS_POLICY deduplicates cleanly
    repository.enqueuePermissionsPolicySync()
    repository.enqueuePermissionsPolicySync()
    val pending = SyncQueueDeduplicator.deduplicateChronologically(
      database.syncQueueDao().getPendingSyncOperations()
    )
    val policyOps = pending.filter { it.effectiveOperation.entityType == "PERMISSIONS_POLICY" }
    assertEquals(1, policyOps.size)
    assertEquals("permissions", policyOps.first().effectiveOperation.entityId)
    assertEquals("UPSERT", policyOps.first().effectiveOperation.operationType)
  }

  @Test
  fun testRoyalIndigoSidebar_rendersCustomBrandingAndFallsBackToDefault() {
    val logoBitmap = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.rgb(99, 102, 241))
    }
    val processed = AppBrandingController.processAndPersistCustomIcon(context, logoBitmap).getOrThrow()
    logoBitmap.recycle()

    val brandingState = mutableStateOf(AppBrandingConfig())

    composeTestRule.setContent {
      MyApplicationTheme {
        FamilyOSRoyalIndigoSidebar(
          appBranding = brandingState.value,
          householdName = "Rivera Home",
          activePersonName = "Alice",
          activeSpace = SpaceWorkspace.KITCHEN,
          currentTab = 0,
          kitchenSubTab = 0,
          activeSubScreen = null,
          openChoresCount = 0,
          unpurchasedGroceriesCount = 0,
          dueMaintenanceCount = 0,
          onNavigateDashboard = {},
          onNavigateMaintenance = {},
          onNavigateMeals = {},
          onNavigateShopping = {},
          onNavigateInventory = {},
          onNavigateChores = {},
          onNavigateWardrobe = {},
          onNavigateOutfitPlanner = {},
          onNavigateCalendar = {},
          onNavigateBodyCare = {},
          onNavigateAiChef = {},
          onNavigateSettings = {},
          onOpenAccountMenu = {}
        )
      }
    }

    // 1. Default unset state renders default app name and emblem icon (no custom bitmap image)
    composeTestRule.onNodeWithTag("sidebar_brand_app_name", useUnmergedTree = true)
      .assertIsDisplayed()
      .assertTextEquals(AppBrandingConfig.DEFAULT_APP_NAME)
    assertEquals(
      0,
      composeTestRule.onAllNodesWithTag("app_brand_logo_image", useUnmergedTree = true)
        .fetchSemanticsNodes().size
    )

    // 2. Switching to Admin custom branding updates sidebar name and renders uploaded logo bitmap
    val customBranding = AppBrandingConfig(
      appName = "Rivera Hearth",
      logoMode = AppLogoMode.CUSTOM_PHOTO,
      logoPhotoBase64 = processed.syncBase64
    ).sanitized()
    AppBrandingController.cacheBranding(context, customBranding)
    composeTestRule.runOnUiThread {
      brandingState.value = customBranding
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("sidebar_brand_app_name", useUnmergedTree = true)
      .assertIsDisplayed()
      .assertTextEquals("Rivera Hearth")
    composeTestRule.onNodeWithTag("app_brand_logo_image", useUnmergedTree = true)
      .assertIsDisplayed()

    // 3. Resetting back to default restores DEFAULT_APP_NAME and clears custom bitmap image
    AppBrandingController.clearPersistedCustomIcons(context)
    AppBrandingController.cacheBranding(context, AppBrandingConfig())
    composeTestRule.runOnUiThread {
      brandingState.value = AppBrandingConfig()
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("sidebar_brand_app_name", useUnmergedTree = true)
      .assertIsDisplayed()
      .assertTextEquals(AppBrandingConfig.DEFAULT_APP_NAME)
    assertEquals(
      0,
      composeTestRule.onAllNodesWithTag("app_brand_logo_image", useUnmergedTree = true)
        .fetchSemanticsNodes().size
    )
  }

  @Test
  fun testFamilyCalendar_monthWeekDay_multiEventStacking_editAndUnifiedGoogleSync() {
    val todayIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    val alice = FamilyMember(id = "mem_1", name = "Alice", role = "Parent")
    val bob = FamilyMember(id = "mem_2", name = "Bob", role = "Parent")

    val allDayEvent = FamilyCalendarEvent(
      id = "cal_allday_1",
      title = "Family Reunion Picnic",
      dateString = todayIso,
      allDay = true,
      eventCategory = CalendarEventCategory.FAMILY,
      memberIds = listOf("mem_1", "mem_2"),
      memberNames = listOf("Alice", "Bob"),
      locationOrNote = "Lakeside Park"
    )
    // Two overlapping events in the 10:00–11:59 slot
    val dentistEvent = FamilyCalendarEvent(
      id = "cal_slot_1",
      title = "Dentist Checkup",
      dateString = todayIso,
      startTime = "10:00",
      endTime = "11:00",
      allDay = false,
      eventCategory = CalendarEventCategory.APPOINTMENT,
      memberIds = listOf("mem_1"),
      memberNames = listOf("Alice"),
      locationOrNote = "Smile Clinic"
    )
    val musicLessonEvent = FamilyCalendarEvent(
      id = "cal_slot_2",
      title = "Piano Lesson",
      dateString = todayIso,
      startTime = "10:30",
      endTime = "11:30",
      allDay = false,
      eventCategory = CalendarEventCategory.FAMILY,
      memberIds = listOf("mem_2"),
      memberNames = listOf("Bob"),
      locationOrNote = "Music Studio"
    )
    val sampleMeal = PlannedMeal(
      id = "meal_cal_1",
      dateString = todayIso,
      mealType = MealType.DINNER,
      customTitle = "Herb Roasted Chicken",
      servings = 4,
      servingTime = "18:30",
      assignedMemberId = "mem_1"
    )

    // 1. Verify GoogleCalendarConnector calculates epoch ranges and sync summary for both events and meals
    val (allDayStart, allDayEnd) = GoogleCalendarConnector.calculateEventEpochRange(allDayEvent)
    assertEquals(24L * 60L * 60_000L, allDayEnd - allDayStart)

    val (timedStart, timedEnd) = GoogleCalendarConnector.calculateEventEpochRange(dentistEvent)
    assertEquals(60L * 60_000L, timedEnd - timedStart)

    val desc = GoogleCalendarConnector.buildFamilyEventCalendarDescription(dentistEvent)
    assertTrue(desc.contains("Dentist Checkup"))
    assertTrue(desc.contains("Smile Clinic"))

    val syncRes = GoogleCalendarConnector.syncHouseholdScheduleToAndroidCalendar(
      context = context,
      calendarEvents = listOf(allDayEvent, dentistEvent),
      meals = listOf(sampleMeal),
      recipesMap = emptyMap(),
      familyMembers = listOf(alice, bob)
    )
    assertTrue(syncRes.syncedCount >= 1)
    assertTrue(syncRes.message.isNotBlank())

    // 2. Verify FamilyCalendarGlassContent Month/Week/Day scopes, multi-event slot stacking, and event editing
    val eventsState = mutableStateOf(listOf(allDayEvent, dentistEvent, musicLessonEvent))

    composeTestRule.setContent {
      MyApplicationTheme {
        FamilyCalendarGlassContent(
          calendarEvents = eventsState.value,
          plannedMeals = listOf(sampleMeal),
          recipes = emptyList(),
          chores = emptyList(),
          maintenanceTasks = emptyList(),
          familyMembers = listOf(alice, bob),
          recentActivities = emptyList(),
          onSaveCalendarEvent = { saved ->
            val current = eventsState.value.toMutableList()
            val idx = current.indexOfFirst { it.id == saved.id }
            if (idx >= 0) current[idx] = saved else current.add(saved)
            eventsState.value = current
          },
          onDeleteCalendarEvent = { delId ->
            eventsState.value = eventsState.value.filterNot { it.id == delId }
          },
          modifier = androidx.compose.ui.Modifier.height(1400.dp)
        )
      }
    }

    // Default Week view contains both stacked 10:00-slot events in the Compose tree (neither is dropped)
    composeTestRule.onNodeWithTag("calendar_week_grid_card").assertExists()
    composeTestRule.onNodeWithTag("calendar_block_ev_cal_slot_1", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("calendar_block_ev_cal_slot_2", useUnmergedTree = true).assertExists()

    // Switch to Month view -> interactive month grid and today cell exist in the tree
    composeTestRule.onNodeWithTag("calendar_scope_month").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("calendar_month_grid_card").assertExists()
    composeTestRule.onNodeWithTag("calendar_month_cell_$todayIso").assertExists()

    // Switch to Day view -> single-day timeline card exists with both stacked 10:00-slot events
    composeTestRule.onNodeWithTag("calendar_scope_day").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("calendar_day_grid_card").assertExists()
    composeTestRule.onNodeWithTag("calendar_block_ev_cal_slot_1", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("calendar_block_ev_cal_slot_2", useUnmergedTree = true).assertExists()

    // Scroll the outer LazyColumn to the Selected Day Agenda card -> tap event row -> edit and save
    composeTestRule.onNodeWithTag("family_calendar_glass_view")
      .performScrollToNode(androidx.compose.ui.test.hasTestTag("calendar_selected_day_agenda_card"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("agenda_row_ev_cal_slot_1", useUnmergedTree = true)
      .performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("cal_detail_dialog_title", useUnmergedTree = true).assertTextEquals("Dentist Checkup")
    composeTestRule.onNodeWithTag("cal_detail_edit_btn").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("cal_dialog_title").performTextReplacement("Orthodontist Follow-Up")
    composeTestRule.onNodeWithTag("cal_dialog_save").performClick()
    composeTestRule.waitForIdle()

    assertEquals(
      "Orthodontist Follow-Up",
      eventsState.value.first { it.id == "cal_slot_1" }.title
    )
  }

  @Test
  fun testRecipeBookBookOnly_andPortraitA4UniqueCardsLeaveBlankSlotsCleanWhite() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val firstRecipe = Recipe(
      id = "rec_p_1",
      title = "Herb Roasted Salmon",
      description = "Crisp skin roasted salmon",
      category = RecipeCategory.DINNER,
      prepTimeMinutes = 10,
      cookTimeMinutes = 15,
      servings = 4,
      ingredients = listOf(
        RecipeIngredient("Salmon Fillets", 1.5, "lbs"),
        RecipeIngredient("Olive Oil", 2.0, "tbsp")
      ),
      instructions = listOf("Preheat oven to 400F.", "Roast salmon for 15 minutes.")
    )
    val dupTitle = firstRecipe.copy(id = "rec_p_1_dup", title = "herb roasted salmon")

    // 1. Portrait A4 Sheet with 1 unique recipe (plus a duplicate): slot (0,0) renders card; slot (1,0) stays pure WHITE
    val sheetBmp = RecipeCardPrinter.renderPortraitA4CardSheetBitmap(
      context = context,
      recipes = listOf(firstRecipe, dupTitle),
      monogram = "E&M",
      width = 1050,
      height = 1485
    )
    // Slot (0,0) center is around x=165, y=135 -> non-white colored card
    assertNotEquals(android.graphics.Color.WHITE, sheetBmp.getPixel(165, 135))
    // Slot (1,0) center (col 1, row 0) is around x=410, y=135 -> clean white blank space (no duplicate card, no outline)
    assertEquals(android.graphics.Color.WHITE, sheetBmp.getPixel(410, 135))
    sheetBmp.recycle()

    // 2. Recipe Book Full Page Bitmap: top-right area where embedded card used to be must have NO card pixels
    //    Header ends at y=178; full-width table header bar is y=244..286; y=210 near x=1060 must be pure white.
    val bookBmp = RecipeCardPrinter.renderRecipeBookFullPageBitmap(
      context = context,
      recipe = firstRecipe,
      recipeIndex = 1,
      totalRecipes = 1,
      monogram = "E&M",
      width = 1240,
      height = 1754
    )
    assertEquals(android.graphics.Color.WHITE, bookBmp.getPixel(1060, 210))
    // Table header now spans full width to margin (width - 36 = 1204): x=1060, y=260 is dark table header, not card
    assertEquals(android.graphics.Color.parseColor("#0F172A"), bookBmp.getPixel(1060, 260))
    bookBmp.recycle()
  }
}
