package com.example.familyos.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.ChoreActivityLog
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.Recipe
import android.net.Uri
import com.example.familyos.ui.RecipeImportExtractionUiState
import com.example.familyos.ui.SubScreen
import com.example.familyos.ui.components.AdaptiveGridChunkRow
import com.example.familyos.ui.components.PrintableRecipeCardDialog
import com.example.familyos.ui.components.RecipePhoto
import com.example.familyos.ui.components.SanctuarySectionHeader
import com.example.familyos.ui.components.UniversalRecipeImporterDialog
import com.example.familyos.ui.components.rememberResponsiveListPadding
import com.example.familyos.ui.components.rememberResponsiveMetrics
import com.example.familyos.ui.components.responsiveScreenContainer
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptivePlumAccent
import com.example.ui.theme.adaptiveSageAccent
import com.example.ui.theme.adaptiveTerracottaAccent
import com.example.ui.theme.moodHeroAccent
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroSurface
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun OverviewScreen(
  todayDate: String,
  plannedMeals: List<PlannedMeal>,
  recipes: List<Recipe>,
  inventory: List<InventoryItem>,
  groceryItems: List<GroceryItem>,
  familyMembers: List<FamilyMember>,
  foodBudget: FoodBudget,
  onNavigateToTab: (Int) -> Unit,
  onOpenSubScreen: (SubScreen) -> Unit,
  onStartCooking: (Recipe, PlannedMeal?) -> Unit,
  onSelectRecipeDetail: (Recipe) -> Unit,
  onUpdateMealStatus: (String, PrepStatus) -> Unit,
  onSaveRecipe: (Recipe) -> Unit = {},
  onScanQrPayload: (String) -> Unit = {},
  householdName: String = "Family Kitchen",
  activePersonName: String = "",
  onOpenUnitConverter: () -> Unit = {},
  chores: List<HouseholdChore> = emptyList(),
  choreLogs: List<ChoreActivityLog> = emptyList(),
  activePerson: FamilyMember? = null,
  onCompleteChore: (HouseholdChore) -> Unit = {},
  onOpenChores: () -> Unit = { onNavigateToTab(4) },
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(isFoundingCreator = true),
  maintenanceTasks: List<com.example.familyos.model.MaintenanceTask> = emptyList(),
  householdNotes: List<com.example.familyos.model.HouseholdNote> = emptyList(),
  calendarEvents: List<com.example.familyos.model.FamilyCalendarEvent> = emptyList(),
  recentActivities: List<com.example.familyos.model.HouseholdActivityEvent> = emptyList(),
  onSaveHouseholdNote: (com.example.familyos.model.HouseholdNote) -> Unit = {},
  onToggleHouseholdNoteComplete: (com.example.familyos.model.HouseholdNote) -> Unit = {},
  onDeleteHouseholdNote: (String) -> Unit = {},
  onOpenWardrobe: () -> Unit = {},
  onOpenInventory: () -> Unit = { onNavigateToTab(3) },
  onOpenShopping: () -> Unit = { onNavigateToTab(3) },
  isClearingActivityLog: Boolean = false,
  onClearActivityLog: () -> Unit = {},
  extractionState: RecipeImportExtractionUiState = RecipeImportExtractionUiState.Idle,
  onExtractPdfUri: ((Uri) -> Unit)? = null,
  onImportSamsungFood: ((String) -> Unit)? = null,
  onRetryExtraction: (() -> Unit)? = null,
  onClearExtractionState: (() -> Unit)? = null,
  onSaveMultipleRecipes: ((List<Recipe>) -> Unit)? = null,
  upcomingRelationshipDates: List<com.example.familyos.domain.UpcomingRelationshipDate> = emptyList(),
  overdueRelationshipCheckIns: List<com.example.familyos.domain.OverdueCheckInAlert> = emptyList(),
  onQuickLogRelationshipCheckIn: (targetId: String, displayName: String, isExternal: Boolean) -> Unit = { _, _, _ -> },
  onOpenRelationshipCareComposer: (com.example.familyos.domain.UpcomingRelationshipDate, com.example.familyos.model.CareChannel) -> Unit = { _, _ -> },
  onOpenRelationshipGiftSheet: (com.example.familyos.domain.UpcomingRelationshipDate) -> Unit = {},
  onOpenOverdueRelationshipCare: (com.example.familyos.domain.OverdueCheckInAlert) -> Unit = {},
  libraryGrowthMetrics: com.example.familyos.model.LibraryGrowthSummaryMetrics = com.example.familyos.model.LibraryGrowthSummaryMetrics(),
  onOpenLibraryGrowth: () -> Unit = {},
  permissionsPolicy: com.example.familyos.model.HouseholdPermissionsPolicy = com.example.familyos.model.HouseholdPermissionsPolicy(),
  syncDiagnostics: com.example.familyos.model.SyncDiagnosticsState = com.example.familyos.model.SyncDiagnosticsState(),
  pendingJoinRequestsCount: Int = 0,
  wardrobeItemCount: Int = 0,
  wardrobeWashCount: Int = 0,
  bodyCareRoutineCount: Int = 0,
  bodyCareRefillCount: Int = 0,
  openWishlistCount: Int = 0,
  onOpenBodyCare: () -> Unit = {},
  onOpenWishlists: () -> Unit = { onOpenSubScreen(SubScreen.SPACE_WISHLIST) },
  onOpenHouseholdAdmin: () -> Unit = { onOpenSubScreen(SubScreen.FAMILY_PROFILES) },
  onOpenSyncCenter: () -> Unit = { onOpenSubScreen(SubScreen.SYNC_CENTER) },
  financeSummary: com.example.familyos.domain.CashFlowSummary? = null,
  financeCurrencyCode: String = "USD",
  financeAlerts: List<com.example.familyos.finance.domain.HouseholdFinanceAlert> = emptyList(),
  pendingHomeBankTransfersCount: Int = 0,
  homeBankTotalJarsCents: Long = 0L,
  onOpenFinanceTab: (com.example.familyos.ui.delegates.FinanceHubTab) -> Unit = { onOpenSubScreen(SubScreen.FINANCE) },
  commMasteryPercent: Int = 0,
  commMasteryTier: String = "Observant Listener",
  commActiveStreakDays: Int = 0,
  onOpenCommunicationMastery: (() -> Unit)? = null,
  compassOverview: com.example.familyos.model.CompassOverviewSummary? = null,
  compassSmartNextAction: com.example.familyos.model.SmartNextBestAction? = null,
  compassFocusVisibleSpaces: Set<GovernanceSpace> = GovernanceSpace.entries.toSet(),
  onDoCompassNextAction: ((com.example.familyos.model.GuideTargetDestination) -> Unit)? = null,
  onOpenFamilyGuide: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val canCreateKitchen = actorGovernance.canCreate(GovernanceSpace.KITCHEN)
  val canCheckOffKitchen = actorGovernance.canCheckOff(GovernanceSpace.KITCHEN)
  val canViewChores = actorGovernance.canView(GovernanceSpace.CHORES)
  val canCheckOffChores = actorGovernance.canCheckOff(GovernanceSpace.CHORES)
  val recipesMap = remember(recipes) { recipes.associateBy { it.id } }
  val todayMeals = remember(plannedMeals, todayDate) {
    plannedMeals.filter { it.dateString == todayDate }.sortedBy { it.mealType.ordinal }
  }
  val expiringItems = remember(inventory, todayDate) {
    val today = try { LocalDate.parse(todayDate) } catch (_: Exception) { LocalDate.now() }
    inventory.mapNotNull { item ->
      val expStr = item.expirationDate.trim()
      if (expStr.isBlank()) null
      else try {
        val days = java.time.temporal.ChronoUnit.DAYS.between(today, LocalDate.parse(expStr)).toInt()
        if (days <= 4) item to days else null
      } catch (_: Exception) {
        null
      }
    }.sortedBy { it.second }
  }
  val lowStockCount = remember(inventory) { inventory.count { it.needsRestock } }
  val favoriteRecipes = remember(recipes) { recipes.filter { it.isFavorite } }
  val unpurchasedGroceries = groceryItems.count { !it.isPurchased }
  val purchasedGroceries = groceryItems.count { it.isPurchased }
  val totalGroceryCostCents = groceryItems.sumOf { it.estimatedCostCents }
  val overdueChoresCount = remember(chores, todayDate) {
    chores.count {
      !it.isDeleted &&
        it.status != com.example.familyos.model.ChoreStatus.COMPLETED &&
        it.dueDateString < todayDate
    }
  }
  val dueMaintenanceCount = remember(maintenanceTasks) {
    maintenanceTasks.count { it.status != com.example.familyos.model.MaintenanceTaskStatus.COMPLETED }
  }
  val upcomingCalendarEvents = remember(calendarEvents, todayDate) {
    calendarEvents.filter { it.dateString >= todayDate }.sortedWith(compareBy({ it.dateString }, { it.startTime }))
  }
  val urgentExpiringCount = remember(expiringItems) { expiringItems.count { it.second <= 2 } }
  val relationshipAlertCount = remember(upcomingRelationshipDates, overdueRelationshipCheckIns) {
    overdueRelationshipCheckIns.size + upcomingRelationshipDates.count { it.daysUntil <= 7 }
  }

  val firstName = remember(activePersonName) {
    activePersonName.trim().substringBefore(" ").takeIf { it.isNotBlank() && it != "Household" }
  }
  val greeting = remember(firstName) {
    val hour = try { LocalTime.now().hour } catch (_: Exception) { 12 }
    val base = when (hour) {
      in 5..11 -> "Good Morning"
      in 12..16 -> "Good Afternoon"
      in 17..21 -> "Good Evening"
      else -> "Peaceful Evening"
    }
    if (firstName != null) "$base, $firstName" else base
  }
  val formattedDate = remember(todayDate) {
    try {
      LocalDate.parse(todayDate).format(DateTimeFormatter.ofPattern("EEEE, MMMM d"))
    } catch (_: Exception) {
      todayDate
    }
  }

  var showBoardCardStudio by remember { mutableStateOf(false) }
  var showUniversalImporter by remember { mutableStateOf(false) }
  var printQrRecipeAfterImport by remember { mutableStateOf<Recipe?>(null) }

  if (showBoardCardStudio && recipes.isNotEmpty()) {
    val featuredRecipe = todayMeals.firstOrNull()?.let { recipesMap[it.recipeId] } ?: recipes.first()
    PrintableRecipeCardDialog(
      initialRecipe = featuredRecipe,
      allRecipes = recipes,
      onDismiss = { showBoardCardStudio = false },
      onOpenRecipeOverview = { rec ->
        showBoardCardStudio = false
        onSelectRecipeDetail(rec)
      },
      onStartCookingInstructions = { rec ->
        showBoardCardStudio = false
        onStartCooking(rec, null)
      }
    )
  }

  if (showUniversalImporter) {
    UniversalRecipeImporterDialog(
      initialTabIndex = 0,
      existingRecipes = recipes,
      familyMembers = familyMembers,
      inventoryItems = inventory,
      extractionState = extractionState,
      onExtractPdfUri = onExtractPdfUri,
      onImportSamsungFood = onImportSamsungFood,
      onRetryExtraction = onRetryExtraction,
      onClearExtractionState = onClearExtractionState,
      onSaveMultipleRecipes = { extractedList ->
        onSaveMultipleRecipes?.invoke(extractedList)
        showUniversalImporter = false
      },
      canCreateKitchen = canCreateKitchen,
      onDismiss = { showUniversalImporter = false },
      onSaveImportedRecipe = { importedRec, openQrStudio ->
        onSaveRecipe(importedRec)
        showUniversalImporter = false
        if (openQrStudio) {
          printQrRecipeAfterImport = importedRec
        } else {
          onSelectRecipeDetail(importedRec)
        }
      },
      onStartCookingNow = { importedRec ->
        onSaveRecipe(importedRec)
        showUniversalImporter = false
        onStartCooking(importedRec, null)
      }
    )
  }

  printQrRecipeAfterImport?.let { qrRecipe ->
    PrintableRecipeCardDialog(
      initialRecipe = qrRecipe,
      allRecipes = recipes,
      onDismiss = { printQrRecipeAfterImport = null },
      onOpenRecipeOverview = { rec ->
        printQrRecipeAfterImport = null
        onSelectRecipeDetail(rec)
      },
      onStartCookingInstructions = { rec ->
        printQrRecipeAfterImport = null
        onStartCooking(rec, null)
      }
    )
  }

  val metrics = rememberResponsiveMetrics()
  val heroSurface = moodHeroSurface()
  val heroAccent = moodHeroAccent()
  val plumAccent = adaptivePlumAccent()
  val honeyAccent = adaptiveHoneyAccent()
  val sageAccent = adaptiveSageAccent()
  val terracottaAccent = adaptiveTerracottaAccent()

  Box(
    modifier = modifier
      .fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .responsiveScreenContainer()
        .testTag("overview_screen_list"),
      contentPadding = rememberResponsiveListPadding(hasFabOrStickyBottom = false),
      verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
    ) {
      // 0. Upgraded Command Hero, Live Sync/Quiet Status, 4-KPI Grid & 6-Space Hub Strip
      item(key = "household_glass_dashboard_header") {
        com.example.familyos.ui.components.HouseholdDashboardCommandHero(
          greeting = greeting,
          formattedDate = formattedDate,
          householdName = householdName,
          familyMembers = familyMembers,
          chores = chores,
          todayMeals = todayMeals,
          inventory = inventory,
          maintenanceTasks = maintenanceTasks,
          calendarEvents = calendarEvents,
          todayDate = todayDate,
          libraryGrowthMetrics = libraryGrowthMetrics,
          wardrobeCount = wardrobeItemCount,
          wardrobeWashCount = wardrobeWashCount,
          bodyCareRoutineCount = bodyCareRoutineCount,
          bodyCareRefillCount = bodyCareRefillCount,
          openWishlistCount = openWishlistCount,
          relationshipAlertCount = relationshipAlertCount,
          pendingJoinRequestsCount = pendingJoinRequestsCount,
          permissionsPolicy = permissionsPolicy,
          actorGovernance = actorGovernance,
          syncDiagnostics = syncDiagnostics,
          onNavigateToTab = onNavigateToTab,
          onOpenSubScreen = onOpenSubScreen,
          onOpenChores = onOpenChores,
          onOpenWardrobe = onOpenWardrobe,
          onOpenBodyCare = onOpenBodyCare,
          onOpenLibraryGrowth = onOpenLibraryGrowth,
          onOpenWishlists = onOpenWishlists,
          onOpenInventory = onOpenInventory,
          onOpenShopping = onOpenShopping,
          onOpenHouseholdAdmin = onOpenHouseholdAdmin,
          onOpenSyncCenter = onOpenSyncCenter,
          financeAlertsBadgeCount = financeAlerts.size + pendingHomeBankTransfersCount,
          focusVisibleSpaces = compassFocusVisibleSpaces
        )
      }

      // 0-compass. Compact FamilyOS Compass Smart Next-Best-Action Card
      if (compassOverview != null && compassSmartNextAction != null && onDoCompassNextAction != null && onOpenFamilyGuide != null) {
        item(key = "home_family_compass_card") {
          com.example.familyos.guide.ui.HomeFamilyCompassCard(
            overview = compassOverview,
            nextAction = compassSmartNextAction,
            onDoNextAction = onDoCompassNextAction,
            onOpenGuideHub = onOpenFamilyGuide
          )
        }
      }

      // 0-safety. Family Safety & Emergency Readiness Hub Quick Card
      item(key = "home_emergency_readiness_card") {
        Card(
          onClick = { onOpenSubScreen(SubScreen.EMERGENCY_READINESS) },
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
          ),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("home_open_safety_hub_card")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = "Family Safety & Readiness",
                tint = MaterialTheme.colorScheme.primary
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Family Safety & Emergency Readiness",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Live drills with voice coach, flashcards, Go-Bag expiry, home shutoffs & medical cards",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = "Open Safety Hub",
              tint = MaterialTheme.colorScheme.primary
            )
          }
        }
      }

      // 0a. Smart Actionable Attention Radar (only renders when urgent items exist)
      if ((actorGovernance.canManageInvites() && pendingJoinRequestsCount > 0) ||
        overdueChoresCount > 0 ||
        urgentExpiringCount > 0 ||
        overdueRelationshipCheckIns.isNotEmpty() ||
        dueMaintenanceCount > 0 ||
        bodyCareRefillCount > 0 ||
        libraryGrowthMetrics.overdueLentBooksCount > 0 ||
        financeAlerts.isNotEmpty() ||
        pendingHomeBankTransfersCount > 0
      ) {
        item(key = "household_attention_radar") {
          com.example.familyos.ui.components.HouseholdAttentionRadarStrip(
            pendingJoinRequestsCount = pendingJoinRequestsCount,
            canManageInvites = actorGovernance.canManageInvites(),
            overdueChoresCount = overdueChoresCount,
            expiringSoonCount = urgentExpiringCount,
            overdueCheckInsCount = overdueRelationshipCheckIns.size,
            dueMaintenanceCount = dueMaintenanceCount,
            bodyCareRefillCount = bodyCareRefillCount,
            overdueLentBooksCount = libraryGrowthMetrics.overdueLentBooksCount,
            onOpenHouseholdAdmin = onOpenHouseholdAdmin,
            onOpenChores = onOpenChores,
            onOpenInventory = onOpenInventory,
            onOpenRelationships = { onOpenSubScreen(SubScreen.RELATIONSHIPS) },
            onOpenMaintenance = { onOpenSubScreen(SubScreen.HOME_MAINTENANCE) },
            onOpenBodyCare = onOpenBodyCare,
            onOpenLibraryGrowth = onOpenLibraryGrowth,
            financeAlertsCount = financeAlerts.size,
            financeTopAlertTitle = financeAlerts.firstOrNull()?.title.orEmpty(),
            pendingHomeBankTransfersCount = pendingHomeBankTransfersCount,
            onOpenFinance = { onOpenFinanceTab(com.example.familyos.ui.delegates.FinanceHubTab.OVERVIEW) },
            onOpenHomeBank = { onOpenFinanceTab(com.example.familyos.ui.delegates.FinanceHubTab.HOME_BANK) }
          )
        }
      }

      // 0a2. Live Finance & Home Bank Executive Pulse Card
      if (financeSummary != null && actorGovernance.isSpaceVisibleInNav(GovernanceSpace.FINANCE, permissionsPolicy)) {
        item(key = "household_finance_pulse_overview") {
          com.example.familyos.ui.components.HouseholdFinancePulseCard(
            summary = financeSummary,
            currencyCode = financeCurrencyCode,
            homeBankTotalJarsCents = homeBankTotalJarsCents,
            pendingHomeBankTransfersCount = pendingHomeBankTransfersCount,
            onOpenFinanceTab = onOpenFinanceTab
          )
        }
      }

      // 0b. Interactive Chore List & Synced Household Notes Panel
      item(key = "household_glass_chores_and_notes") {
        com.example.familyos.ui.components.HouseholdDashboardChoreAndNotesPanel(
          chores = if (canViewChores) chores else emptyList(),
          notes = if (actorGovernance.isSpaceVisibleInNav(GovernanceSpace.CALENDAR_NOTES, permissionsPolicy)) householdNotes else emptyList(),
          members = familyMembers,
          activePersonId = activePerson?.id ?: "",
          todayDate = todayDate,
          onCompleteChore = { chore ->
            if (canCheckOffChores) onCompleteChore(chore)
          },
          onOpenChores = onOpenChores,
          onSaveNote = onSaveHouseholdNote,
          onToggleNoteComplete = onToggleHouseholdNoteComplete,
          onDeleteNote = onDeleteHouseholdNote
        )
      }

      // 0c. Upgraded Home Library, Study Areas & Personal Growth Spotlight Card
      if (actorGovernance.isSpaceVisibleInNav(GovernanceSpace.LIBRARY_GROWTH, permissionsPolicy)) {
        item(key = "household_library_growth_overview") {
          com.example.familyos.ui.components.HouseholdLibraryGrowthSpotlightCard(
            metrics = libraryGrowthMetrics,
            onOpenLibraryGrowth = onOpenLibraryGrowth
          )
        }
      }

      // 0d. Shared House Rules & Quiet Hours Governance Card
      item(key = "household_governance_rules_overview") {
        com.example.familyos.ui.components.HouseholdGovernanceRulesCard(
          permissionsPolicy = permissionsPolicy,
          actorGovernance = actorGovernance,
          onOpenHouseholdAdmin = onOpenHouseholdAdmin
        )
      }

      // 0e. Compact Relationships Upcoming Dates & Check-Ins Card
      if (actorGovernance.isSpaceVisibleInNav(GovernanceSpace.RELATIONSHIPS, permissionsPolicy) &&
        (upcomingRelationshipDates.isNotEmpty() || overdueRelationshipCheckIns.isNotEmpty())
      ) {
        item(key = "household_glass_relationships_overview") {
          com.example.familyos.ui.components.HouseholdRelationshipsOverviewCard(
            upcomingDates = upcomingRelationshipDates,
            overdueCheckIns = overdueRelationshipCheckIns,
            onOpenRelationships = { onOpenSubScreen(SubScreen.RELATIONSHIPS) },
            onQuickCheckIn = onQuickLogRelationshipCheckIn,
            currencySymbol = foodBudget.currencySymbol,
            onOpenCareComposer = onOpenRelationshipCareComposer,
            onOpenGiftSheet = onOpenRelationshipGiftSheet,
            onOpenOverdueCare = onOpenOverdueRelationshipCare
          )
        }
      }

      // 0e2. Family Communication, Ethical Leadership & Social Psychology Quick-Launch Card
      if (onOpenCommunicationMastery != null &&
        actorGovernance.isSpaceVisibleInNav(GovernanceSpace.RELATIONSHIPS, permissionsPolicy)
      ) {
        item(key = "household_comm_mastery_spotlight") {
          val salonIndigo = Color(0xFF24324D)
          val salonGold = Color(0xFFB58428)
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(22.dp))
              .clickable { onOpenCommunicationMastery() }
              .testTag("home_open_comm_mastery_card"),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = salonIndigo.copy(alpha = 0.08f)),
            border = androidx.compose.foundation.BorderStroke(1.dp, salonGold.copy(alpha = 0.45f))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                  text = "COMMUNICATION & LEADERSHIP STUDIO",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = salonGold
                )
                Text(
                  text = "$commMasteryTier • $commMasteryPercent%",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = "${if (commActiveStreakDays > 0) "${commActiveStreakDays}d drill streak • " else ""}Daily articulation rep, 18 psychology cards, AI roleplay & clarity rewriter.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Spacer(Modifier.width(10.dp))
              Button(
                onClick = onOpenCommunicationMastery,
                colors = ButtonDefaults.buttonColors(containerColor = salonIndigo),
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("home_open_comm_mastery_btn")
              ) {
                Text("Train")
              }
            }
          }
        }
      }

      // 0f. All-Spaces Snapshot Grid (Wardrobe, Body Care, Wishlists, Upcoming Calendar)
      item(key = "household_spaces_snapshot") {
        com.example.familyos.ui.components.HouseholdSpacesSnapshotSection(
          permissionsPolicy = permissionsPolicy,
          actorGovernance = actorGovernance,
          wardrobeItemCount = wardrobeItemCount,
          wardrobeWashCount = wardrobeWashCount,
          bodyCareRoutineCount = bodyCareRoutineCount,
          bodyCareRefillCount = bodyCareRefillCount,
          openWishlistCount = openWishlistCount,
          upcomingEvents = upcomingCalendarEvents,
          onOpenWardrobe = onOpenWardrobe,
          onOpenBodyCare = onOpenBodyCare,
          onOpenWishlists = onOpenWishlists,
          onOpenCalendar = { onOpenSubScreen(SubScreen.REMINDERS_CALENDAR) }
        )
      }

      // 2. Kitchen Tools (AI Chef, Import/Scan Recipe, Board Cards, Unit Guide)
      item(key = "kitchen_helpers") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            if (actorGovernance.canUseAiAssistant()) {
              SanctuaryUtilityTile(
                title = "AI Chef",
                subtitle = "PDF & Pantry",
                icon = Icons.Default.AutoAwesome,
                tint = plumAccent,
                onClick = { onOpenSubScreen(SubScreen.AI_ASSISTANT) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("btn_overview_ai_chef")
              )
            }
            if (actorGovernance.canExportAndPrint()) {
              SanctuaryUtilityTile(
                title = "Board Cards",
                subtitle = "Print & QR",
                icon = Icons.Default.Style,
                tint = honeyAccent,
                onClick = {
                  if (recipes.isNotEmpty()) showBoardCardStudio = true else onNavigateToTab(2)
                },
                modifier = Modifier
                  .weight(1f)
                  .testTag("btn_overview_board_cards")
              )
            }
            SanctuaryUtilityTile(
              title = "Unit Guide",
              subtitle = "Convert",
              icon = Icons.Default.Scale,
              tint = sageAccent,
              onClick = onOpenUnitConverter,
              modifier = Modifier
                .weight(1f)
                .testTag("btn_overview_unit_converter")
            )
            if (canCreateKitchen) {
              SanctuaryUtilityTile(
                title = "Import",
                subtitle = "Scan recipe",
                icon = Icons.Default.QrCodeScanner,
                tint = MaterialTheme.colorScheme.primary,
                onClick = { showUniversalImporter = true },
                modifier = Modifier
                  .weight(1f)
                  .testTag("btn_overview_open_importer")
              )
            }
          }
        }
      }

      // 3. Today's Table Section
      item(key = "todays_table_header") {
        SanctuarySectionHeader(
          title = "Today's Table",
          subtitle = if (todayMeals.isEmpty()) "Open canvas for today" else "${todayMeals.size} planned dishes",
          actionLabel = "Full Calendar",
          onAction = { onNavigateToTab(1) }
        )
      }

      if (todayMeals.isEmpty()) {
        item(key = "todays_table_empty") {
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
              .clickable { onNavigateToTab(1) },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surface,
              contentColor = MaterialTheme.colorScheme.onSurface
            )
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.LocalDining,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.size(22.dp)
                )
              }
              Text(
                text = "Nothing planned for today yet",
                style = MaterialTheme.typography.titleMedium.copy(
                  color = MaterialTheme.colorScheme.onSurface
                )
              )
              Text(
                text = "Tap to pick a dish from your calendar or import a PDF / Samsung Food recipe.",
                style = MaterialTheme.typography.bodySmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              )
            }
          }
        }
      } else if (metrics.gridColumns >= 2) {
        val mealRows = todayMeals.chunked(2)
        items(mealRows, key = { row -> "today_meal_row_${row.joinToString("_") { it.id }}" }) { rowMeals ->
          AdaptiveGridChunkRow(
            itemsInRow = rowMeals,
            columns = 2,
            horizontalSpacing = metrics.itemSpacing
          ) { meal ->
            val recipe = recipesMap[meal.recipeId]
            TodayMealSanctuaryCard(
              meal = meal,
              recipe = recipe,
              canCheckOffMeal = canCheckOffKitchen,
              onOpenRecipe = { if (recipe != null) onSelectRecipeDetail(recipe) },
              onCook = { if (recipe != null) onStartCooking(recipe, meal) },
              onToggleDone = {
                val nextStatus = if (meal.prepStatus == PrepStatus.SERVED) {
                  PrepStatus.NOT_STARTED
                } else {
                  PrepStatus.SERVED
                }
                onUpdateMealStatus(meal.id, nextStatus)
              }
            )
          }
        }
      } else {
        items(todayMeals, key = { "today_meal_${it.id}" }) { meal ->
          val recipe = recipesMap[meal.recipeId]
          TodayMealSanctuaryCard(
            meal = meal,
            recipe = recipe,
            canCheckOffMeal = canCheckOffKitchen,
            onOpenRecipe = { if (recipe != null) onSelectRecipeDetail(recipe) },
            onCook = { if (recipe != null) onStartCooking(recipe, meal) },
            onToggleDone = {
              val nextStatus = if (meal.prepStatus == PrepStatus.SERVED) {
                PrepStatus.NOT_STARTED
              } else {
                PrepStatus.SERVED
              }
              onUpdateMealStatus(meal.id, nextStatus)
            }
          )
        }
      }

      // 5. Kitchen Pulse: Shopping List & Weekly Budget side-by-side (plus Expiring alert if urgent)
      item(key = "kitchen_pulse_header") {
        SanctuarySectionHeader(
          title = "Kitchen Pulse",
          subtitle = if (expiringItems.isNotEmpty()) {
            "Shopping, budget & ${expiringItems.size} expiring soon"
          } else {
            "Shopping progress & weekly budget"
          }
        )
      }

      if (expiringItems.isNotEmpty()) {
        item(key = "expiring_soon_pills") {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(expiringItems.take(6), key = { "exp_${it.first.id}" }) { (item, days) ->
              val badgeText = when {
                days <= 0 -> "Today"
                days == 1 -> "1d left"
                else -> "${days}d left"
              }
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(12.dp))
                  .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                  .border(1.dp, honeyAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                  .clickable { onOpenInventory() }
                  .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(Icons.Default.Eco, contentDescription = null, tint = honeyAccent, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = item.name,
                  style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                  )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = badgeText,
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = if (days <= 1) terracottaAccent else honeyAccent,
                    fontWeight = FontWeight.Bold
                  )
                )
              }
            }
          }
        }
      }

      item(key = "kitchen_pulse_cards") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          // Shopping Progress Card
          val groceryProgress = if (groceryItems.isEmpty()) 0f else purchasedGroceries.toFloat() / groceryItems.size
          Card(
            modifier = Modifier
              .weight(1f)
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
              .clickable { onOpenShopping() },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surface,
              contentColor = MaterialTheme.colorScheme.onSurface
            )
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(sageAccent.copy(alpha = 0.20f)),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.ShoppingBag,
                    contentDescription = null,
                    tint = sageAccent,
                    modifier = Modifier.size(17.dp)
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Shopping",
                  style = MaterialTheme.typography.titleSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Text(
                text = if (unpurchasedGroceries == 0) "All stocked" else "$unpurchasedGroceries left to buy",
                style = MaterialTheme.typography.titleMedium.copy(
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              LinearProgressIndicator(
                progress = { groceryProgress.coerceIn(0f, 1f) },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(3.dp)),
                color = sageAccent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
              )
              Text(
                text = "Est. ${UnitConverter.formatPrice(totalGroceryCostCents)}",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          // Weekly Budget Card
          val weeklyLimit = foodBudget.weeklyBudgetCents.coerceAtLeast(1)
          val currentSpentCents = totalGroceryCostCents
          val spendRatio = (currentSpentCents.toFloat() / weeklyLimit).coerceIn(0f, 1f)
          val isOverBudget = currentSpentCents > foodBudget.weeklyBudgetCents
          Card(
            modifier = Modifier
              .weight(1f)
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
              .clickable { onOpenSubScreen(SubScreen.BUDGET) },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surface,
              contentColor = MaterialTheme.colorScheme.onSurface
            )
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(honeyAccent.copy(alpha = 0.22f)),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = honeyAccent,
                    modifier = Modifier.size(17.dp)
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Budget",
                  style = MaterialTheme.typography.titleSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Text(
                text = UnitConverter.formatPrice(currentSpentCents),
                style = MaterialTheme.typography.titleMedium.copy(
                  color = if (isOverBudget) terracottaAccent else MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              LinearProgressIndicator(
                progress = { spendRatio },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(3.dp)),
                color = if (isOverBudget) terracottaAccent else honeyAccent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
              )
              Text(
                text = "of ${UnitConverter.formatPrice(foodBudget.weeklyBudgetCents)}/wk",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }

      // 6. Family Favorites Showcase
      if (favoriteRecipes.isNotEmpty()) {
        item(key = "favorites_header") {
          SanctuarySectionHeader(
            title = "Family Favorites",
            subtitle = "Beloved dishes ready to cook anytime",
            actionLabel = "Cookbook",
            onAction = { onNavigateToTab(2) }
          )
        }

        item(key = "favorites_row") {
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            items(favoriteRecipes.take(8), key = { "fav_${it.id}" }) { recipe ->
              Card(
                modifier = Modifier
                  .width(196.dp)
                  .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                  .clickable { onSelectRecipeDetail(recipe) },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
              ) {
                Column {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(metrics.formPreviewHeight)
                  ) {
                    RecipePhoto(
                      title = recipe.title,
                      photoUri = recipe.photoUri,
                      recipeId = recipe.id,
                      photoFileName = recipe.photoFileName,
                      photoSource = recipe.photoSource,
                      syncedPhotoData = recipe.syncedPhotoData,
                      modifier = Modifier.fillMaxSize(),
                      categoryBadge = recipe.category.displayName,
                      enableFullScreenOnClick = false
                    )
                    Box(
                      modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(heroSurface.copy(alpha = 0.82f)),
                      contentAlignment = Alignment.Center
                    ) {
                      Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = heroAccent,
                        modifier = Modifier.size(14.dp)
                      )
                    }
                  }
                  Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Text(
                      text = recipe.title,
                      style = MaterialTheme.typography.titleSmall.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                      ),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                      )
                      Text(
                        text = "${recipe.prepTimeMinutes + recipe.cookTimeMinutes} min • ${recipe.servings} srv",
                        style = MaterialTheme.typography.labelSmall.copy(
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 7. Pantry Health & Live Household Activity Feed
      item(key = "household_glass_pantry_and_activity") {
        com.example.familyos.ui.components.HouseholdDashboardPantryAndActivityPanel(
          inventory = inventory,
          groceryItems = groceryItems,
          plannedMeals = plannedMeals,
          recipes = recipes,
          recentActivities = recentActivities,
          members = familyMembers,
          onOpenInventory = onOpenInventory,
          onOpenShopping = onOpenShopping,
          onOpenMeals = { onNavigateToTab(1) },
          isAdmin = actorGovernance.isAdmin,
          isClearingActivityLog = isClearingActivityLog,
          onClearActivityLog = onClearActivityLog
        )
      }
    }
  }
}

@Composable
private fun SanctuaryUtilityTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  tint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
      .clickable { onClick() },
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface
    )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(tint.copy(alpha = 0.20f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = tint,
          modifier = Modifier.size(19.dp)
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.SemiBold
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall.copy(
          color = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun TodayMealSanctuaryCard(
  meal: PlannedMeal,
  recipe: Recipe?,
  canCheckOffMeal: Boolean = true,
  onOpenRecipe: () -> Unit,
  onCook: () -> Unit,
  onToggleDone: () -> Unit
) {
  val isDone = meal.prepStatus == PrepStatus.SERVED
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
      .clickable { onOpenRecipe() },
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface
    )
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      if (recipe != null) {
        RecipePhoto(
          title = recipe.title,
          photoUri = recipe.photoUri,
          recipeId = recipe.id,
          photoFileName = recipe.photoFileName,
          photoSource = recipe.photoSource,
          syncedPhotoData = recipe.syncedPhotoData,
          modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(14.dp)),
          categoryBadge = recipe.category.displayName,
          enableFullScreenOnClick = false
        )
      } else {
        Box(
          modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Restaurant,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = meal.mealType.displayName.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
              color = adaptiveHoneyAccent(),
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.6.sp
            )
          )
          if (isDone) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = "Completed",
              tint = adaptiveSageAccent(),
              modifier = Modifier.size(14.dp)
            )
          }
        }
        Text(
          text = recipe?.title ?: meal.customTitle,
          style = MaterialTheme.typography.titleMedium.copy(
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "${meal.servings} servings • ${recipe?.let { it.prepTimeMinutes + it.cookTimeMinutes } ?: 25} min",
          style = MaterialTheme.typography.bodySmall.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        )
      }

      if (recipe != null && !isDone) {
        Box(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primary)
            .clickable { onCook() }
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("btn_cook_today_${meal.id}")
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.PlayArrow,
              contentDescription = "Start Cooking",
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Cook",
              style = MaterialTheme.typography.labelMedium.copy(
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold
              )
            )
          }
        }
      } else if (canCheckOffMeal) {
        Box(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable { onToggleDone() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
          Text(
            text = if (isDone) "Served" else "Mark Done",
            style = MaterialTheme.typography.labelMedium.copy(
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              fontWeight = FontWeight.Bold
            )
          )
        }
      } else {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
          Text(
            text = if (isDone) "Served" else "View Only",
            style = MaterialTheme.typography.labelMedium.copy(
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.Bold
            )
          )
        }
      }
    }
  }
}
