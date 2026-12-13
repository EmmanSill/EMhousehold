package com.example.familyos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.domain.CareOutreachHelper
import com.example.familyos.domain.UpcomingRelationshipDate
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.AppSettings
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.HouseholdPermissionsPolicy
import com.example.familyos.model.MilestoneType
import com.example.familyos.model.SpaceWorkspace
import com.example.familyos.model.SystemCategoryId
import com.example.familyos.model.SystemCategoryPreset
import com.example.ui.theme.moodHeroAccent
import com.example.ui.theme.moodHeroDeepSurface
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroOnAccent
import com.example.ui.theme.moodHeroSoftSurface
import com.example.ui.theme.moodHeroSurface

private data class SystemCategoryTileSpec(
  val categoryId: SystemCategoryId,
  val title: String,
  val subtitle: String,
  val statText: String,
  val icon: ImageVector,
  val accentColor: Color,
  val testTag: String,
  val onFocusAndEnter: () -> Unit
)

/**
 * Dedicated System Category Hub Page located directly after the Peaceful Cover page.
 *
 * Users can:
 * 1. Tap any category card for 1-Tap Focus Mode (opens that system and hides all other
 *    categories from the Sidebar to minimize fidgeting and visual noise).
 * 2. Toggle checkboxes on multiple categories (or pick a quick preset chip like
 *    "Daily Essentials" or "Finance & Planning") so only those selected categories appear
 *    on the Sidebar and Bottom Navigation.
 */
@Composable
fun SystemCategoryHubScreen(
  householdName: String,
  activePersonName: String,
  appBranding: AppBrandingConfig,
  appSettings: AppSettings,
  todayMealCount: Int,
  recipeCount: Int,
  choresDueCount: Int,
  wardrobeItemCount: Int,
  wardrobeWashCount: Int,
  bodyCareRoutineCount: Int,
  bodyCareRefillCount: Int,
  libraryBooksCount: Int,
  growthGoalsCount: Int,
  activeChecklistsCount: Int,
  openChecklistItemsCount: Int,
  openRoutinesCount: Int,
  totalRoutinesCount: Int,
  dueMaintenanceCount: Int = 0,
  unreadNotificationCount: Int = 0,
  relationshipCount: Int = 0,
  upcomingRelationshipDates: List<UpcomingRelationshipDate> = emptyList(),
  overdueCheckInsCount: Int = 0,
  financeLiquidCashLabel: String = "",
  financeHealthScore: Int = 0,
  financeAlertsCount: Int = 0,
  pendingHomeBankTransfersCount: Int = 0,
  currencySymbol: String = "$",
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(isFoundingCreator = true),
  permissionsPolicy: HouseholdPermissionsPolicy = HouseholdPermissionsPolicy(),
  onBackToCover: () -> Unit,
  onFocusCategoryAndNavigate: (SystemCategoryId, () -> Unit) -> Unit,
  onToggleCategoryInSidebar: (SystemCategoryId) -> Unit,
  onApplyPresetCategories: (Set<SystemCategoryId>) -> Unit,
  onEnterWithCurrentSidebarSelection: () -> Unit,
  onEnterDashboard: () -> Unit,
  onEnterSpace: (SpaceWorkspace) -> Unit,
  onEnterFinance: () -> Unit,
  onEnterCalendar: () -> Unit,
  onEnterChecklists: () -> Unit,
  onEnterRoutines: () -> Unit,
  onEnterGoals: () -> Unit,
  onEnterRelationships: () -> Unit,
  onEnterMaintenance: () -> Unit,
  onEnterAiAndTools: () -> Unit,
  modifier: Modifier = Modifier
) {
  val topColor = moodHeroSurface()
  val midColor = moodHeroSoftSurface()
  val bottomColor = moodHeroDeepSurface()
  val heroInk = moodHeroInk()
  val heroAccent = moodHeroAccent()
  val heroOnAccent = moodHeroOnAccent()

  fun isSpaceVisible(space: GovernanceSpace?): Boolean =
    if (space == null) true else actorGovernance.isSpaceVisibleInNav(space, permissionsPolicy)

  val allCategorySpecs = listOfNotNull(
    SystemCategoryTileSpec(
      categoryId = SystemCategoryId.COMMAND_DASHBOARD,
      title = "Household Dashboard",
      subtitle = "Unified command center, daily briefing & pulse",
      statText = "$todayMealCount meals • $choresDueCount chores due today",
      icon = Icons.Default.Dashboard,
      accentColor = Color(0xFF93C5FD),
      testTag = "btn_cat_enter_dashboard",
      onFocusAndEnter = onEnterDashboard
    ),
    if (isSpaceVisible(GovernanceSpace.KITCHEN)) {
      SystemCategoryTileSpec(
        categoryId = SystemCategoryId.KITCHEN,
        title = "Kitchen & Meals",
        subtitle = "Meals, cookbook, shopping list & pantry inventory",
        statText = "$todayMealCount meals today • $recipeCount recipes",
        icon = Icons.Default.RestaurantMenu,
        accentColor = Color(0xFFF3D59B),
        testTag = "btn_cover_enter_kitchen",
        onFocusAndEnter = { onEnterSpace(SpaceWorkspace.KITCHEN) }
      )
    } else null,
    if (isSpaceVisible(GovernanceSpace.CHORES)) {
      SystemCategoryTileSpec(
        categoryId = SystemCategoryId.CHORES,
        title = "Tasks & Chores",
        subtitle = "Daily chores, points ledger, rotations & rewards",
        statText = if (choresDueCount > 0) "$choresDueCount due today" else "All caught up",
        icon = Icons.Default.TaskAlt,
        accentColor = Color(0xFFA7E3BE),
        testTag = "btn_cover_enter_chores",
        onFocusAndEnter = { onEnterSpace(SpaceWorkspace.CHORES) }
      )
    } else null,
    if (isSpaceVisible(GovernanceSpace.FINANCE)) {
      val financeStat = when {
        pendingHomeBankTransfersCount > 0 && financeLiquidCashLabel.isNotBlank() ->
          "$financeLiquidCashLabel liquid • $pendingHomeBankTransfersCount approval${if (pendingHomeBankTransfersCount == 1) "" else "s"}"
        financeAlertsCount > 0 && financeLiquidCashLabel.isNotBlank() ->
          "$financeLiquidCashLabel liquid • $financeAlertsCount alert${if (financeAlertsCount == 1) "" else "s"}"
        financeLiquidCashLabel.isNotBlank() ->
          "$financeLiquidCashLabel liquid • Health $financeHealthScore/100"
        else -> "Cash flow, 12-mo forecast, bills & Home Bank"
      }
      SystemCategoryTileSpec(
        categoryId = SystemCategoryId.FINANCE,
        title = "Finance & Home Bank",
        subtitle = "Accounts, cash flow, bills, foresight & Home Bank jars",
        statText = financeStat,
        icon = Icons.Default.AccountBalanceWallet,
        accentColor = Color(0xFF6EE7B7),
        testTag = "btn_cover_enter_finance",
        onFocusAndEnter = onEnterFinance
      )
    } else null,
    if (isSpaceVisible(GovernanceSpace.CALENDAR_NOTES)) {
      SystemCategoryTileSpec(
        categoryId = SystemCategoryId.CALENDAR_NOTES,
        title = "Family Calendar & Notes",
        subtitle = "Shared events, reminders, inbox alerts & notes",
        statText = if (unreadNotificationCount > 0) "$unreadNotificationCount unread alerts" else "Events & shared notes",
        icon = Icons.Default.CalendarMonth,
        accentColor = Color(0xFFFDE68A),
        testTag = "btn_cat_enter_calendar",
        onFocusAndEnter = onEnterCalendar
      )
    } else null,
    if (isSpaceVisible(GovernanceSpace.CHECKLISTS_ROUTINES)) {
      val checklistRoutineStat = when {
        openChecklistItemsCount > 0 || openRoutinesCount > 0 ->
          "$activeChecklistsCount lists • $openRoutinesCount active routines"
        else -> "$activeChecklistsCount checklists • $totalRoutinesCount routines"
      }
      SystemCategoryTileSpec(
        categoryId = SystemCategoryId.CHECKLISTS_ROUTINES,
        title = "Checklists & Routines",
        subtitle = "Templates, packing lists & AM/PM daily routine flows",
        statText = checklistRoutineStat,
        icon = Icons.Default.Checklist,
        accentColor = Color(0xFF86EFAC),
        testTag = "btn_cover_enter_checklists",
        onFocusAndEnter = onEnterChecklists
      )
    } else null,
    if (isSpaceVisible(GovernanceSpace.GOALS_PROJECTS)) {
      SystemCategoryTileSpec(
        categoryId = SystemCategoryId.GOALS_PROJECTS,
        title = "Goals & Projects",
        subtitle = "Family goals, project roadmaps, budgets & task boards",
        statText = if (growthGoalsCount > 0) "$growthGoalsCount active goals & projects" else "Roadmaps & milestones",
        icon = Icons.Default.Flag,
        accentColor = Color(0xFFA5B4FC),
        testTag = "btn_cover_enter_goals",
        onFocusAndEnter = onEnterGoals
      )
    } else null,
    if (isSpaceVisible(GovernanceSpace.RELATIONSHIPS)) {
      val relStat = when {
        upcomingRelationshipDates.isNotEmpty() ->
          "$relationshipCount bonds • ${upcomingRelationshipDates.size} upcoming dates"
        overdueCheckInsCount > 0 ->
          "$relationshipCount bonds • $overdueCheckInsCount check-in due"
        else -> "$relationshipCount bonds • family tree & gift budget"
      }
      SystemCategoryTileSpec(
        categoryId = SystemCategoryId.RELATIONSHIPS,
        title = "Relationships & Care",
        subtitle = "Family tree, birthdays, check-ins & gift planner",
        statText = relStat,
        icon = Icons.Default.Favorite,
        accentColor = Color(0xFFF6B7C8),
        testTag = "btn_cover_enter_relationships",
        onFocusAndEnter = onEnterRelationships
      )
    } else null,
    if (isSpaceVisible(GovernanceSpace.HOME_MAINTENANCE)) {
      SystemCategoryTileSpec(
        categoryId = SystemCategoryId.HOME_MAINTENANCE,
        title = "Home Maintenance",
        subtitle = "Seasonal upkeep tasks, home systems & service logs",
        statText = if (dueMaintenanceCount > 0) "$dueMaintenanceCount upkeep tasks open" else "All home systems current",
        icon = Icons.Default.HomeRepairService,
        accentColor = Color(0xFFFDBA74),
        testTag = "btn_cat_enter_maintenance",
        onFocusAndEnter = onEnterMaintenance
      )
    } else null,
    if (isSpaceVisible(GovernanceSpace.WARDROBE)) {
      SystemCategoryTileSpec(
        categoryId = SystemCategoryId.WARDROBE,
        title = "Wardrobe & Outfits",
        subtitle = "Closet pieces, outfit canvas, laundry & packing capsules",
        statText = if (wardrobeWashCount > 0) "$wardrobeItemCount pieces • $wardrobeWashCount in wash" else "$wardrobeItemCount pieces ready",
        icon = Icons.Default.Checkroom,
        accentColor = Color(0xFFBBD7F4),
        testTag = "btn_cover_enter_wardrobe",
        onFocusAndEnter = { onEnterSpace(SpaceWorkspace.WARDROBE) }
      )
    } else null,
    if (isSpaceVisible(GovernanceSpace.BODY_CARE)) {
      SystemCategoryTileSpec(
        categoryId = SystemCategoryId.BODY_CARE,
        title = "Body Care & Shelf",
        subtitle = "AM/PM skincare rituals, product shelf & refill alerts",
        statText = if (bodyCareRefillCount > 0) "$bodyCareRoutineCount rituals • $bodyCareRefillCount refill" else "$bodyCareRoutineCount active rituals",
        icon = Icons.Default.Spa,
        accentColor = Color(0xFFE7C7EC),
        testTag = "btn_cover_enter_body_care",
        onFocusAndEnter = { onEnterSpace(SpaceWorkspace.BODY_CARE) }
      )
    } else null,
    if (isSpaceVisible(GovernanceSpace.LIBRARY_GROWTH)) {
      SystemCategoryTileSpec(
        categoryId = SystemCategoryId.LIBRARY_GROWTH,
        title = "Library & Growth",
        subtitle = "Home library catalog, study areas, focus timer & notes",
        statText = "$libraryBooksCount books • $growthGoalsCount goals",
        icon = Icons.AutoMirrored.Filled.MenuBook,
        accentColor = Color(0xFFC7D2FE),
        testTag = "btn_cover_enter_library_growth",
        onFocusAndEnter = { onEnterSpace(SpaceWorkspace.LIBRARY_GROWTH) }
      )
    } else null,
    SystemCategoryTileSpec(
      categoryId = SystemCategoryId.TOOLS_INSIGHTS,
      title = "AI, Reports & Tools",
      subtitle = "AI Assistant, analytics reports, wishlists, print & admin",
      statText = "Smart advisor, print studio & governance",
      icon = Icons.Default.AutoAwesome,
      accentColor = Color(0xFFD8B4FE),
      testTag = "btn_cat_enter_tools",
      onFocusAndEnter = onEnterAiAndTools
    )
  )

  val selectedCategories = appSettings.selectedSystemCategories
  val isCustomFilterActive = appSettings.isSidebarCategoryFilterActive
  val visibleCheckedCount = if (selectedCategories.isEmpty()) {
    allCategorySpecs.size
  } else {
    allCategorySpecs.count { it.categoryId in selectedCategories }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Brush.verticalGradient(listOf(topColor, midColor, bottomColor)))
      .testTag("system_category_hub_screen")
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
      val isWide = maxWidth >= 660.dp
      val horizontalPad = if (maxWidth >= 840.dp) 32.dp else 16.dp

      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = horizontalPad, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        // ── Top Header Bar ─────────────────────────────────────────────────
        Row(
          modifier = Modifier
            .widthIn(max = 960.dp)
            .fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          IconButton(
            onClick = onBackToCover,
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(heroInk.copy(alpha = 0.14f))
              .border(1.dp, heroInk.copy(alpha = 0.22f), CircleShape)
              .testTag("btn_category_hub_back_to_cover")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back to Peaceful Cover",
              tint = heroInk,
              modifier = Modifier.size(18.dp)
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "System Categories",
              style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                color = heroInk
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Tap any system for 1-Tap Focus Mode, or check multiple systems for your custom Sidebar",
              style = MaterialTheme.typography.labelSmall.copy(
                color = heroInk.copy(alpha = 0.78f)
              ),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }

          Surface(
            shape = RoundedCornerShape(999.dp),
            color = heroInk.copy(alpha = 0.15f),
            border = BorderStroke(1.dp, heroAccent.copy(alpha = 0.45f)),
            modifier = Modifier
              .clickable {
                onApplyPresetCategories(emptySet())
                onEnterDashboard()
              }
              .testTag("btn_category_hub_show_all_enter")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Visibility,
                contentDescription = null,
                tint = heroAccent,
                modifier = Modifier.size(15.dp)
              )
              Text(
                text = "Show All",
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = FontWeight.Bold,
                  color = heroInk
                )
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // ── Quick Focus Presets Bar ────────────────────────────────────────
        Row(
          modifier = Modifier
            .widthIn(max = 960.dp)
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          SystemCategoryPreset.entries.forEach { preset ->
            val isPresetSelected = when (preset) {
              SystemCategoryPreset.ALL_SYSTEMS -> !isCustomFilterActive
              else -> selectedCategories == preset.categories
            }
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = if (isPresetSelected) heroAccent else heroInk.copy(alpha = 0.12f),
              border = BorderStroke(
                width = 1.dp,
                color = if (isPresetSelected) heroAccent else heroInk.copy(alpha = 0.22f)
              ),
              modifier = Modifier
                .clickable { onApplyPresetCategories(preset.categories) }
                .testTag("preset_chip_${preset.name.lowercase()}")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.FilterCenterFocus,
                  contentDescription = null,
                  tint = if (isPresetSelected) heroOnAccent else heroAccent,
                  modifier = Modifier.size(14.dp)
                )
                Text(
                  text = preset.label,
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isPresetSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (isPresetSelected) heroOnAccent else heroInk
                  )
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(
          modifier = Modifier.widthIn(max = 960.dp),
          color = heroInk.copy(alpha = 0.14f)
        )
        Spacer(modifier = Modifier.height(10.dp))

        // ── Scrollable Category Cards Grid ─────────────────────────────────
        Column(
          modifier = Modifier
            .widthIn(max = 960.dp)
            .weight(1f)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          val canSeeRelationships = isSpaceVisible(GovernanceSpace.RELATIONSHIPS)
          val nextCareMoment = upcomingRelationshipDates.firstOrNull()
          if (canSeeRelationships && (nextCareMoment != null || overdueCheckInsCount > 0)) {
            CategoryHubUpcomingCareBanner(
              nextCareMoment = nextCareMoment,
              upcomingCount = upcomingRelationshipDates.size,
              overdueCheckInsCount = overdueCheckInsCount,
              currencySymbol = currencySymbol,
              accentColor = heroAccent,
              onClick = {
                onFocusCategoryAndNavigate(SystemCategoryId.RELATIONSHIPS, onEnterRelationships)
              }
            )
          }

          val columns = if (isWide) 2 else 1
          allCategorySpecs.chunked(columns).forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              rowItems.forEach { spec ->
                val isIncludedInSidebar = selectedCategories.isEmpty() || spec.categoryId in selectedCategories
                val isExplicitlyChecked = spec.categoryId in selectedCategories
                SystemCategoryHubCard(
                  spec = spec,
                  isIncludedInSidebar = isIncludedInSidebar,
                  isExplicitlyChecked = isExplicitlyChecked,
                  isCustomFilterActive = isCustomFilterActive,
                  heroInk = heroInk,
                  heroAccent = heroAccent,
                  onFocusAndEnter = {
                    onFocusCategoryAndNavigate(spec.categoryId, spec.onFocusAndEnter)
                  },
                  onToggleSidebarInclude = {
                    onToggleCategoryInSidebar(spec.categoryId)
                  },
                  modifier = Modifier.weight(1f)
                )
              }
              if (columns == 2 && rowItems.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))

        // ── Sticky Bottom Workspace Launch Bar ─────────────────────────────
        Surface(
          modifier = Modifier
            .widthIn(max = 960.dp)
            .fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = heroInk.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, heroAccent.copy(alpha = 0.42f))
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isCustomFilterActive) {
                  "Sidebar Focus: $visibleCheckedCount of ${allCategorySpecs.size} categories visible"
                } else {
                  "All ${allCategorySpecs.size} categories visible in Sidebar"
                },
                style = MaterialTheme.typography.labelLarge.copy(
                  fontWeight = FontWeight.Bold,
                  color = heroInk
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "Unchecked categories stay hidden from your Sidebar to prevent clutter",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = heroInk.copy(alpha = 0.74f),
                  fontSize = 11.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = heroAccent,
              modifier = Modifier
                .clickable(onClick = onEnterWithCurrentSidebarSelection)
                .testTag("btn_enter_with_selected_categories")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = if (isCustomFilterActive) "Enter Workspace ($visibleCheckedCount)" else "Enter Workspace",
                  style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = heroOnAccent
                  )
                )
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                  contentDescription = null,
                  tint = heroOnAccent,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SystemCategoryHubCard(
  spec: SystemCategoryTileSpec,
  isIncludedInSidebar: Boolean,
  isExplicitlyChecked: Boolean,
  isCustomFilterActive: Boolean,
  heroInk: Color,
  heroAccent: Color,
  onFocusAndEnter: () -> Unit,
  onToggleSidebarInclude: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier
      .heightIn(min = 98.dp)
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onFocusAndEnter)
      .testTag(spec.testTag),
    shape = RoundedCornerShape(18.dp),
    color = if (isIncludedInSidebar) Color(0x28FFFFFF) else Color(0x12FFFFFF),
    border = BorderStroke(
      width = if (isExplicitlyChecked) 1.5.dp else 1.dp,
      color = if (isIncludedInSidebar) spec.accentColor.copy(alpha = 0.55f)
      else heroInk.copy(alpha = 0.16f)
    )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(spec.accentColor.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = spec.icon,
              contentDescription = spec.title,
              tint = spec.accentColor,
              modifier = Modifier.size(20.dp)
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = spec.title,
              style = MaterialTheme.typography.titleSmall.copy(
                color = heroInk,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = spec.statText,
              style = MaterialTheme.typography.labelSmall.copy(
                color = spec.accentColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        // Checkbox pill to include/exclude from Sidebar without leaving the hub
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
              if (isIncludedInSidebar) heroInk.copy(alpha = 0.16f)
              else heroInk.copy(alpha = 0.08f)
            )
            .border(
              width = 1.dp,
              color = if (isIncludedInSidebar) heroAccent.copy(alpha = 0.55f)
              else heroInk.copy(alpha = 0.18f),
              shape = RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onToggleSidebarInclude)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag("toggle_sidebar_cat_${spec.categoryId.name.lowercase()}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Icon(
            imageVector = if (isIncludedInSidebar) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
            contentDescription = if (isIncludedInSidebar) "Visible on Sidebar" else "Hidden from Sidebar",
            tint = if (isIncludedInSidebar) heroAccent else heroInk.copy(alpha = 0.55f),
            modifier = Modifier.size(15.dp)
          )
          Text(
            text = if (isIncludedInSidebar) "On Sidebar" else "Hidden",
            style = MaterialTheme.typography.labelSmall.copy(
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold,
              color = if (isIncludedInSidebar) heroInk else heroInk.copy(alpha = 0.62f)
            )
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = spec.subtitle,
          style = MaterialTheme.typography.labelSmall.copy(
            color = heroInk.copy(alpha = 0.74f),
            fontSize = 11.sp
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Text(
            text = "Focus & Open",
            style = MaterialTheme.typography.labelSmall.copy(
              color = heroAccent,
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp
            )
          )
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = "Focus and enter ${spec.title}",
            tint = heroAccent,
            modifier = Modifier.size(14.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun CategoryHubUpcomingCareBanner(
  nextCareMoment: UpcomingRelationshipDate?,
  upcomingCount: Int,
  overdueCheckInsCount: Int,
  currencySymbol: String,
  accentColor: Color,
  onClick: () -> Unit
) {
  val icon = when (nextCareMoment?.milestoneType) {
    MilestoneType.BIRTHDAY -> Icons.Default.Cake
    MilestoneType.ANNIVERSARY -> Icons.Default.Favorite
    MilestoneType.GRADUATION, MilestoneType.FAMILY_TRADITION -> Icons.Default.Celebration
    else -> if (nextCareMoment?.includeGift == true) Icons.Default.CardGiftcard else Icons.Default.Favorite
  }
  val titleText = if (nextCareMoment != null) {
    val moreLabel = if (upcomingCount > 1) " (+${upcomingCount - 1})" else ""
    "${nextCareMoment.title}$moreLabel"
  } else {
    "$overdueCheckInsCount check-${if (overdueCheckInsCount == 1) "in" else "ins"} overdue"
  }
  val subtitleText = if (nextCareMoment != null) {
    val whenPart = when (nextCareMoment.daysUntil) {
      0 -> "Today"
      1 -> "Tomorrow"
      else -> "In ${nextCareMoment.daysUntil} days"
    }
    val giftPart = if (nextCareMoment.includeGift && nextCareMoment.perGiftAmountCents > 0) {
      " • ${CareOutreachHelper.formatGiftAmount(nextCareMoment.perGiftAmountCents, currencySymbol)} gift"
    } else ""
    val channelPart = " • ${nextCareMoment.preferredCareChannel.shortLabel}"
    "$whenPart$giftPart$channelPart"
  } else {
    "Tap to focus on Relationships & send a quick care note"
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 52.dp)
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag("cover_upcoming_care_preview"),
    shape = RoundedCornerShape(16.dp),
    color = Color(0x30FFFFFF),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(Color(0xFFF6B7C8).copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = "Upcoming care moment",
          tint = Color(0xFFFAD0DC),
          modifier = Modifier.size(18.dp)
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = titleText,
          style = MaterialTheme.typography.labelLarge.copy(
            color = Color(0xFFFCF8EE),
            fontWeight = FontWeight.Bold
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = subtitleText,
          style = MaterialTheme.typography.labelSmall.copy(
            color = accentColor.copy(alpha = 0.95f),
            fontSize = 11.sp
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xFFF6B7C8).copy(alpha = 0.24f),
        border = BorderStroke(1.dp, Color(0xFFF6B7C8).copy(alpha = 0.45f))
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Text(
            text = "Focus Care",
            style = MaterialTheme.typography.labelSmall.copy(
              color = Color(0xFFFCF8EE),
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp
            )
          )
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = "Open Relationships",
            tint = Color(0xFFFCF8EE),
            modifier = Modifier.size(12.dp)
          )
        }
      }
    }
  }
}
