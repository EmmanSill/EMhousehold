package com.example.familyos.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.AppSettings
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.HouseholdPermissionsPolicy
import com.example.familyos.model.RecordMutationScope
import com.example.familyos.model.SpaceWorkspace
import com.example.familyos.model.SystemCategoryId
import com.example.familyos.model.ThemeModePreference
import com.example.familyos.ui.SubScreen
import com.example.ui.theme.moodBadgeContainer
import com.example.ui.theme.moodBadgeContent
import com.example.ui.theme.moodHeroAccent
import com.example.ui.theme.moodHeroDeepSurface
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroOnAccent
import com.example.ui.theme.moodHeroSoftSurface
import com.example.ui.theme.moodHeroSurface

private data class SidebarNavItem(
  val id: String,
  val label: String,
  val keywords: String = "",
  val icon: ImageVector,
  val selected: Boolean,
  val badge: String? = null,
  val badgeCountNumeric: Int = 0,
  val isAlertBadge: Boolean = false,
  val visible: Boolean = true,
  val category: SystemCategoryId = SystemCategoryId.COMMAND_DASHBOARD,
  val governanceSpace: GovernanceSpace? = null,
  val permissionPillLabel: String? = null,
  val isReadOnlyRestriction: Boolean = false,
  val onClick: () -> Unit
)

private data class SidebarNavGroup(
  val heading: String,
  val items: List<SidebarNavItem>
)

private fun resolvePermissionPill(
  space: GovernanceSpace?,
  actorGovernance: ActorGovernanceContext
): Pair<String?, Boolean> {
  if (space == null || actorGovernance.isAdmin) return null to false
  val perm = actorGovernance.effectiveProfile.forSpace(space)
  if (!perm.canView) return "Hidden" to true
  return when {
    !perm.canCreate && perm.editScope == RecordMutationScope.NONE -> "Read-Only" to true
    !perm.canCreate -> "No Add" to true
    perm.editScope == RecordMutationScope.NONE -> "No Edit" to true
    perm.editScope == RecordMutationScope.OWN_ONLY -> "Own" to false
    else -> null to false
  }
}

/**
 * Unified Adaptive Mood Glass Command Sidebar shared across phones (inside ModalDrawerSheet)
 * and medium/expanded tablets or landscape screens (permanently docked left navigation drawer
 * or 76.dp compact glass icon rail).
 */
@Composable
fun FamilyOSRoyalIndigoSidebar(
  appBranding: AppBrandingConfig,
  householdName: String,
  activePersonName: String,
  activeSpace: SpaceWorkspace,
  currentTab: Int,
  kitchenSubTab: Int,
  activeSubScreen: SubScreen?,
  openChoresCount: Int,
  openChecklistsCount: Int = 0,
  openRoutinesCount: Int = 0,
  activeGoalsCount: Int = 0,
  unpurchasedGroceriesCount: Int,
  dueMaintenanceCount: Int,
  lowOrOutInventoryCount: Int = 0,
  unreadNotificationCount: Int = 0,
  overdueRelationshipCheckInsCount: Int = 0,
  pendingJoinRequestCount: Int = 0,
  pendingSyncCount: Int = 0,
  syncStatus: String = "Synced",
  isSignedIn: Boolean = false,
  activePersonPhotoUri: String? = null,
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(),
  permissionsPolicy: HouseholdPermissionsPolicy = HouseholdPermissionsPolicy(),
  appSettings: AppSettings = AppSettings(),
  isModalDrawer: Boolean = false,
  onCloseDrawer: () -> Unit = {},
  onReturnToCover: () -> Unit = {},
  onOpenNotifications: () -> Unit = {},
  onOpenCollaborationHub: () -> Unit = {},
  onNavigateDashboard: () -> Unit,
  onNavigateGoals: () -> Unit = {},
  onNavigateChecklists: () -> Unit = {},
  onNavigateRoutines: () -> Unit = {},
  onNavigateFinance: () -> Unit = {},
  pendingFinanceApprovalsCount: Int = 0,
  financeAlertsCount: Int = 0,
  onNavigateMaintenance: () -> Unit,
  onNavigateEmergency: () -> Unit = {},
  onNavigateHealthMedicine: () -> Unit = {},
  healthDueDosesOrAlertsCount: Int = 0,
  onNavigateRolesParenting: () -> Unit = {},
  canViewRolesParentingHub: Boolean = true,
  onNavigateFamilyGuide: () -> Unit = {},
  focusVisibleSpaces: Set<GovernanceSpace> = GovernanceSpace.entries.toSet(),
  onNavigateMeals: () -> Unit,
  onNavigateRecipes: () -> Unit = onNavigateMeals,
  onNavigateShopping: () -> Unit,
  onNavigateInventory: () -> Unit,
  onNavigateChores: () -> Unit,
  onNavigateWardrobe: () -> Unit,
  onNavigateOutfitPlanner: () -> Unit,
  onNavigateCalendar: () -> Unit,
  onNavigateBodyCare: () -> Unit,
  onNavigateLibraryGrowth: () -> Unit = {},
  onNavigateRelationships: () -> Unit = {},
  onNavigateAiChef: () -> Unit,
  onNavigateReports: () -> Unit = {},
  onNavigateWishlist: () -> Unit = {},
  onNavigateFamilyAdmin: () -> Unit = {},
  onNavigatePrintCenter: () -> Unit = {},
  onNavigateLaptopHub: () -> Unit = {},
  onNavigateSyncCenter: () -> Unit = {},
  onNavigateSettings: () -> Unit,
  onOpenAccountMenu: () -> Unit,
  onRequestSignOut: (() -> Unit)? = null,
  onQuickAddMeal: () -> Unit = onNavigateMeals,
  onQuickAddChore: () -> Unit = onNavigateChores,
  onQuickAddExpense: () -> Unit = onNavigateFinance,
  onQuickAddNote: () -> Unit = onNavigateCalendar,
  onTogglePinItem: (String) -> Unit = {},
  onToggleCollapseGroup: (String) -> Unit = {},
  onToggleCompactRail: (Boolean) -> Unit = {},
  onCycleMoodTheme: () -> Unit = {},
  onCycleThemeMode: () -> Unit = {},
  onExitAdminPreview: () -> Unit = {},
  onOpenSystemCategoryHub: () -> Unit = {},
  onShowAllSystemCategories: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val topColor = moodHeroSurface()
  val midColor = moodHeroSoftSurface()
  val bottomColor = moodHeroDeepSurface()
  val heroInk = moodHeroInk()
  val heroAccent = moodHeroAccent()
  val heroOnAccent = moodHeroOnAccent()
  val badgeContainer = moodBadgeContainer()
  val badgeContent = moodBadgeContent()

  val isCompactRail = !isModalDrawer && appSettings.sidebarCompactRailMode
  var searchQuery by rememberSaveable { mutableStateOf("") }

  val containerShape = if (isModalDrawer) {
    RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp)
  } else {
    RoundedCornerShape(0.dp)
  }

  fun navigate(action: () -> Unit) {
    action()
    if (isModalDrawer) onCloseDrawer()
  }

  fun isSpaceVisible(space: GovernanceSpace): Boolean =
    actorGovernance.isSpaceVisibleInNav(space, permissionsPolicy) && space in focusVisibleSpaces

  fun buildNavItem(
    id: String,
    label: String,
    keywords: String,
    icon: ImageVector,
    selected: Boolean,
    category: SystemCategoryId,
    count: Int = 0,
    isAlertBadge: Boolean = false,
    visible: Boolean = true,
    space: GovernanceSpace? = null,
    onClick: () -> Unit
  ): SidebarNavItem {
    val (permLabel, isReadOnly) = resolvePermissionPill(space, actorGovernance)
    val categoryVisible = appSettings.isCategoryVisibleInSidebar(category)
    return SidebarNavItem(
      id = id,
      label = label,
      keywords = keywords,
      icon = icon,
      selected = selected,
      badge = if (count > 0) "$count" else null,
      badgeCountNumeric = count.coerceAtLeast(0),
      isAlertBadge = isAlertBadge,
      visible = visible && categoryVisible,
      category = category,
      governanceSpace = space,
      permissionPillLabel = permLabel,
      isReadOnlyRestriction = isReadOnly,
      onClick = onClick
    )
  }

  val financeTotalBadge = pendingFinanceApprovalsCount + financeAlertsCount
  val rawGroups = listOf(
    SidebarNavGroup(
      heading = "COMMAND",
      items = listOf(
        buildNavItem(
          id = "sidebar_dashboard",
          label = "Household Dashboard",
          keywords = "home command center overview pulse briefing",
          icon = Icons.Filled.Dashboard,
          selected = activeSubScreen == null && activeSpace == SpaceWorkspace.KITCHEN && currentTab == 0,
          category = SystemCategoryId.COMMAND_DASHBOARD,
          onClick = { navigate(onNavigateDashboard) }
        ),
        buildNavItem(
          id = "sidebar_family_guide",
          label = "FamilyOS Guide",
          keywords = "compass guide roadmap focus mode tips badges habits onboarding explorer",
          icon = Icons.Filled.Explore,
          selected = activeSubScreen == SubScreen.FAMILY_GUIDE,
          category = SystemCategoryId.COMMAND_DASHBOARD,
          visible = true,
          space = null,
          onClick = { navigate(onNavigateFamilyGuide) }
        ),
        buildNavItem(
          id = "sidebar_goals",
          label = "Goals & Projects",
          keywords = "roadmap milestones targets family goals",
          icon = Icons.Filled.Flag,
          selected = activeSubScreen == SubScreen.GOALS_PROJECTS,
          category = SystemCategoryId.GOALS_PROJECTS,
          count = activeGoalsCount,
          visible = isSpaceVisible(GovernanceSpace.GOALS_PROJECTS),
          space = GovernanceSpace.GOALS_PROJECTS,
          onClick = { navigate(onNavigateGoals) }
        ),
        buildNavItem(
          id = "sidebar_checklists",
          label = "Checklists Hub",
          keywords = "lists packing errands templates",
          icon = Icons.Filled.Checklist,
          selected = activeSubScreen == SubScreen.CHECKLISTS,
          category = SystemCategoryId.CHECKLISTS_ROUTINES,
          count = openChecklistsCount,
          visible = isSpaceVisible(GovernanceSpace.CHECKLISTS_ROUTINES),
          space = GovernanceSpace.CHECKLISTS_ROUTINES,
          onClick = { navigate(onNavigateChecklists) }
        ),
        buildNavItem(
          id = "sidebar_routines",
          label = "Routines Hub",
          keywords = "morning evening daily habits schedule",
          icon = Icons.Filled.Schedule,
          selected = activeSubScreen == SubScreen.ROUTINES,
          category = SystemCategoryId.CHECKLISTS_ROUTINES,
          count = openRoutinesCount,
          visible = isSpaceVisible(GovernanceSpace.CHECKLISTS_ROUTINES),
          space = GovernanceSpace.CHECKLISTS_ROUTINES,
          onClick = { navigate(onNavigateRoutines) }
        ),
        buildNavItem(
          id = "sidebar_finance",
          label = "Finance & Home Bank",
          keywords = "money budget bills accounts cash flow allowance jars",
          icon = Icons.Filled.AccountBalanceWallet,
          selected = (activeSubScreen == null && activeSpace == SpaceWorkspace.FINANCE) ||
            activeSubScreen == SubScreen.FINANCE,
          category = SystemCategoryId.FINANCE,
          count = financeTotalBadge,
          isAlertBadge = financeTotalBadge > 0,
          visible = isSpaceVisible(GovernanceSpace.FINANCE),
          space = GovernanceSpace.FINANCE,
          onClick = { navigate(onNavigateFinance) }
        ),
        buildNavItem(
          id = "sidebar_calendar",
          label = "Family Calendar",
          keywords = "events schedule reminders notes inbox notifications",
          icon = Icons.Filled.CalendarMonth,
          selected = activeSubScreen == SubScreen.REMINDERS_CALENDAR,
          category = SystemCategoryId.CALENDAR_NOTES,
          count = unreadNotificationCount,
          isAlertBadge = unreadNotificationCount > 0,
          visible = isSpaceVisible(GovernanceSpace.CALENDAR_NOTES),
          space = GovernanceSpace.CALENDAR_NOTES,
          onClick = { navigate(onNavigateCalendar) }
        ),
        buildNavItem(
          id = "sidebar_maintenance",
          label = "Home Maintenance",
          keywords = "repairs hvac filters seasonal upkeep service",
          icon = Icons.Filled.HomeRepairService,
          selected = activeSubScreen == SubScreen.HOME_MAINTENANCE,
          category = SystemCategoryId.HOME_MAINTENANCE,
          count = dueMaintenanceCount,
          isAlertBadge = dueMaintenanceCount > 0,
          visible = isSpaceVisible(GovernanceSpace.HOME_MAINTENANCE),
          space = GovernanceSpace.HOME_MAINTENANCE,
          onClick = { navigate(onNavigateMaintenance) }
        ),
        buildNavItem(
          id = "sidebar_emergency_safety",
          label = "Safety & Readiness",
          keywords = "emergency drills cpr first aid fire go bag shutoffs medical cards",
          icon = Icons.Filled.Shield,
          selected = activeSubScreen == SubScreen.EMERGENCY_READINESS,
          category = SystemCategoryId.HOME_MAINTENANCE,
          visible = true,
          space = null,
          onClick = { navigate(onNavigateEmergency) }
        ),
        buildNavItem(
          id = "sidebar_roles_parenting",
          label = "Roles & Parenting",
          keywords = "roles responsibilities husband wife guardian parenting prebirth baby budget values discipline milestones charter",
          icon = Icons.Filled.FamilyRestroom,
          selected = activeSubScreen == SubScreen.ROLES_AND_PARENTING,
          category = SystemCategoryId.RELATIONSHIPS,
          visible = canViewRolesParentingHub,
          space = null,
          onClick = { navigate(onNavigateRolesParenting) }
        ),
        buildNavItem(
          id = "sidebar_health_medicine",
          label = "Health & Medicine",
          keywords = "health medicine medication supplement reminder dose complaint symptoms cabinet inventory remedies herbal wellness",
          icon = Icons.Filled.MedicalServices,
          selected = activeSubScreen == SubScreen.HEALTH_MEDICINE,
          count = healthDueDosesOrAlertsCount,
          category = SystemCategoryId.BODY_CARE,
          visible = true,
          space = null,
          onClick = { navigate(onNavigateHealthMedicine) }
        )
      )
    ),
    SidebarNavGroup(
      heading = "KITCHEN & HOME",
      items = listOf(
        buildNavItem(
          id = "sidebar_meals",
          label = "Meal Planning",
          keywords = "menu breakfast lunch dinner weekly board",
          icon = Icons.Filled.RestaurantMenu,
          selected = activeSubScreen == null && activeSpace == SpaceWorkspace.KITCHEN && currentTab == 1,
          category = SystemCategoryId.KITCHEN,
          visible = isSpaceVisible(GovernanceSpace.KITCHEN),
          space = GovernanceSpace.KITCHEN,
          onClick = { navigate(onNavigateMeals) }
        ),
        buildNavItem(
          id = "sidebar_recipes",
          label = "Recipes & Cookbook",
          keywords = "cooking dishes ingredients instructions",
          icon = Icons.AutoMirrored.Filled.MenuBook,
          selected = activeSubScreen == null && activeSpace == SpaceWorkspace.KITCHEN && currentTab == 2,
          category = SystemCategoryId.KITCHEN,
          visible = isSpaceVisible(GovernanceSpace.KITCHEN),
          space = GovernanceSpace.KITCHEN,
          onClick = { navigate(onNavigateRecipes) }
        ),
        buildNavItem(
          id = "sidebar_shopping",
          label = "Shopping List",
          keywords = "groceries market cart buy store",
          icon = Icons.Filled.ShoppingCart,
          selected = activeSubScreen == null && activeSpace == SpaceWorkspace.KITCHEN && currentTab == 3 && kitchenSubTab == 1,
          category = SystemCategoryId.KITCHEN,
          count = unpurchasedGroceriesCount,
          visible = isSpaceVisible(GovernanceSpace.KITCHEN),
          space = GovernanceSpace.KITCHEN,
          onClick = { navigate(onNavigateShopping) }
        ),
        buildNavItem(
          id = "sidebar_inventory",
          label = "Pantry & Inventory",
          keywords = "stock fridge freezer shelf expiry",
          icon = Icons.Filled.Kitchen,
          selected = activeSubScreen == null && activeSpace == SpaceWorkspace.KITCHEN && currentTab == 3 && kitchenSubTab == 0,
          category = SystemCategoryId.KITCHEN,
          count = lowOrOutInventoryCount,
          isAlertBadge = lowOrOutInventoryCount > 0,
          visible = isSpaceVisible(GovernanceSpace.KITCHEN),
          space = GovernanceSpace.KITCHEN,
          onClick = { navigate(onNavigateInventory) }
        ),
        buildNavItem(
          id = "sidebar_chores",
          label = "Tasks & Chores",
          keywords = "cleaning points rewards leaderboard",
          icon = Icons.Filled.TaskAlt,
          selected = activeSubScreen == null && activeSpace == SpaceWorkspace.CHORES,
          category = SystemCategoryId.CHORES,
          count = openChoresCount,
          visible = isSpaceVisible(GovernanceSpace.CHORES),
          space = GovernanceSpace.CHORES,
          onClick = { navigate(onNavigateChores) }
        )
      )
    ),
    SidebarNavGroup(
      heading = "LIFESTYLE & CARE",
      items = listOf(
        buildNavItem(
          id = "sidebar_wardrobe",
          label = "Wardrobe",
          keywords = "closet clothes laundry garments wear",
          icon = Icons.Filled.Checkroom,
          selected = activeSubScreen == null && activeSpace == SpaceWorkspace.WARDROBE,
          category = SystemCategoryId.WARDROBE,
          visible = isSpaceVisible(GovernanceSpace.WARDROBE),
          space = GovernanceSpace.WARDROBE,
          onClick = { navigate(onNavigateWardrobe) }
        ),
        buildNavItem(
          id = "sidebar_outfits",
          label = "Outfit Planner",
          keywords = "style lookbook packing capsule",
          icon = Icons.Filled.Style,
          selected = activeSubScreen == SubScreen.OUTFIT_PLANNER,
          category = SystemCategoryId.WARDROBE,
          visible = isSpaceVisible(GovernanceSpace.WARDROBE),
          space = GovernanceSpace.WARDROBE,
          onClick = { navigate(onNavigateOutfitPlanner) }
        ),
        buildNavItem(
          id = "sidebar_bodycare",
          label = "Body Care",
          keywords = "skincare rituals products shelf wellness",
          icon = Icons.Filled.Spa,
          selected = activeSubScreen == null && activeSpace == SpaceWorkspace.BODY_CARE,
          category = SystemCategoryId.BODY_CARE,
          visible = isSpaceVisible(GovernanceSpace.BODY_CARE),
          space = GovernanceSpace.BODY_CARE,
          onClick = { navigate(onNavigateBodyCare) }
        ),
        buildNavItem(
          id = "sidebar_library_growth",
          label = "Library & Growth",
          keywords = "books reading study focus timer reflection",
          icon = Icons.AutoMirrored.Filled.MenuBook,
          selected = activeSubScreen == null && activeSpace == SpaceWorkspace.LIBRARY_GROWTH,
          category = SystemCategoryId.LIBRARY_GROWTH,
          visible = isSpaceVisible(GovernanceSpace.LIBRARY_GROWTH),
          space = GovernanceSpace.LIBRARY_GROWTH,
          onClick = { navigate(onNavigateLibraryGrowth) }
        ),
        buildNavItem(
          id = "sidebar_relationships",
          label = "Relationships",
          keywords = "family tree birthdays milestones gifts check-ins",
          icon = Icons.Filled.Favorite,
          selected = activeSubScreen == SubScreen.RELATIONSHIPS,
          category = SystemCategoryId.RELATIONSHIPS,
          count = overdueRelationshipCheckInsCount,
          isAlertBadge = overdueRelationshipCheckInsCount > 0,
          visible = isSpaceVisible(GovernanceSpace.RELATIONSHIPS),
          space = GovernanceSpace.RELATIONSHIPS,
          onClick = { navigate(onNavigateRelationships) }
        )
      )
    ),
    SidebarNavGroup(
      heading = "TOOLS & INSIGHTS",
      items = listOf(
        buildNavItem(
          id = "sidebar_aichef",
          label = "AI Assistant",
          keywords = "gemini smart chef coach advisor",
          icon = Icons.Filled.AutoAwesome,
          selected = activeSubScreen == SubScreen.AI_ASSISTANT,
          category = SystemCategoryId.TOOLS_INSIGHTS,
          visible = actorGovernance.canUseAiAssistant(),
          onClick = { navigate(onNavigateAiChef) }
        ),
        buildNavItem(
          id = "sidebar_reports",
          label = "Reports & Insights",
          keywords = "analytics nutrition waste spending charts",
          icon = Icons.Filled.Analytics,
          selected = activeSubScreen == SubScreen.REPORTS ||
            activeSubScreen == SubScreen.BUDGET ||
            activeSubScreen == SubScreen.FOOD_WASTE ||
            activeSubScreen == SubScreen.NUTRITION,
          category = SystemCategoryId.TOOLS_INSIGHTS,
          visible = isSpaceVisible(GovernanceSpace.KITCHEN) || isSpaceVisible(GovernanceSpace.FINANCE),
          onClick = { navigate(onNavigateReports) }
        ),
        buildNavItem(
          id = "sidebar_wishlist",
          label = "Space Wishlist",
          keywords = "saved ideas shopping wish",
          icon = Icons.Filled.BookmarkAdd,
          selected = activeSubScreen == SubScreen.SPACE_WISHLIST || currentTab == 4,
          category = SystemCategoryId.TOOLS_INSIGHTS,
          visible = isSpaceVisible(GovernanceSpace.WISHLISTS),
          space = GovernanceSpace.WISHLISTS,
          onClick = { navigate(onNavigateWishlist) }
        ),
        buildNavItem(
          id = "sidebar_print_center",
          label = "Print Center",
          keywords = "pdf exportbinder sheets binder csv excel",
          icon = Icons.Filled.Print,
          selected = activeSubScreen == SubScreen.PRINT_CENTER,
          category = SystemCategoryId.TOOLS_INSIGHTS,
          visible = actorGovernance.canExportAndPrint(),
          onClick = { navigate(onNavigatePrintCenter) }
        ),
        buildNavItem(
          id = "sidebar_laptop_desktop",
          label = "Web App & Supabase",
          keywords = "browser web app url vercel supabase database migration wifi server csv export",
          icon = Icons.Filled.Language,
          selected = activeSubScreen == SubScreen.LAPTOP_DESKTOP_HUB,
          category = SystemCategoryId.TOOLS_INSIGHTS,
          visible = true,
          onClick = { navigate(onNavigateLaptopHub) }
        ),
        buildNavItem(
          id = "sidebar_family_admin",
          label = "Household & Admin",
          keywords = "permissions roles members governance security",
          icon = Icons.Filled.AdminPanelSettings,
          selected = activeSubScreen == SubScreen.FAMILY_PROFILES,
          category = SystemCategoryId.TOOLS_INSIGHTS,
          count = pendingJoinRequestCount,
          isAlertBadge = pendingJoinRequestCount > 0,
          onClick = { navigate(onNavigateFamilyAdmin) }
        )
      )
    )
  )

  val visibleGroups = rawGroups.mapNotNull { grp ->
    val visibleItems = grp.items.filter { it.visible }
    if (visibleItems.isEmpty()) null else grp.copy(items = visibleItems)
  }

  val allVisibleItems = visibleGroups.flatMap { it.items }
  val pinnedIds = appSettings.pinnedSidebarItemIds
  val collapsedGroups = appSettings.collapsedSidebarGroups
  val pinnedItems = allVisibleItems.filter { it.id in pinnedIds }

  val trimmedQuery = searchQuery.trim()
  val filteredGroups = if (trimmedQuery.isEmpty()) {
    visibleGroups
  } else {
    visibleGroups.mapNotNull { grp ->
      val matched = grp.items.filter { item ->
        item.label.contains(trimmedQuery, ignoreCase = true) ||
          item.keywords.contains(trimmedQuery, ignoreCase = true) ||
          grp.heading.contains(trimmedQuery, ignoreCase = true)
      }
      if (matched.isEmpty()) null else grp.copy(items = matched)
    }
  }

  val isOffline = syncStatus.contains("offline", ignoreCase = true) ||
    syncStatus.contains("error", ignoreCase = true)
  val isSyncing = syncStatus.contains("syncing", ignoreCase = true)
  val syncIcon = when {
    isOffline -> Icons.Filled.CloudOff
    isSyncing || pendingSyncCount > 0 -> Icons.Filled.Sync
    else -> Icons.Filled.CloudDone
  }
  val syncDotColor = when {
    isOffline -> Color(0xFFFCA5A5)
    isSyncing || pendingSyncCount > 0 -> Color(0xFFFCD34D)
    else -> Color(0xFF6EE7B7)
  }
  val syncSummaryText = when {
    pendingSyncCount > 0 -> "$pendingSyncCount pending sync"
    syncStatus.isNotBlank() -> syncStatus
    else -> "Cloud Synced"
  }

  val themeModeIcon = when (appSettings.themeMode) {
    ThemeModePreference.SYSTEM -> Icons.Filled.BrightnessAuto
    ThemeModePreference.LIGHT -> Icons.Filled.LightMode
    ThemeModePreference.DARK -> Icons.Filled.DarkMode
  }
  val themeModeShortLabel = when (appSettings.themeMode) {
    ThemeModePreference.SYSTEM -> "Auto"
    ThemeModePreference.LIGHT -> "Light"
    ThemeModePreference.DARK -> "Dark"
  }

  Box(
    modifier = modifier
      .then(
        when {
          isModalDrawer -> Modifier.widthIn(min = 286.dp, max = 316.dp)
          isCompactRail -> Modifier.width(76.dp)
          else -> Modifier.width(268.dp)
        }
      )
      .fillMaxHeight()
      .clip(containerShape)
      .background(Brush.verticalGradient(listOf(topColor, midColor, bottomColor)))
      .border(
        width = 1.dp,
        color = heroInk.copy(alpha = 0.16f),
        shape = containerShape
      )
      .testTag(if (isModalDrawer) "royal_indigo_modal_drawer" else "royal_indigo_sidebar")
  ) {
    if (isCompactRail) {
      CompactMoodGlassSidebarRail(
        appBranding = appBranding,
        activePersonName = activePersonName,
        activePersonPhotoUri = activePersonPhotoUri,
        isSignedIn = isSignedIn,
        unreadNotificationCount = unreadNotificationCount,
        syncDotColor = syncDotColor,
        heroInk = heroInk,
        heroAccent = heroAccent,
        heroOnAccent = heroOnAccent,
        badgeContainer = badgeContainer,
        badgeContent = badgeContent,
        themeModeIcon = themeModeIcon,
        items = allVisibleItems,
        settingsSelected = activeSubScreen == SubScreen.SETTINGS,
        onExpandRail = { onToggleCompactRail(false) },
        onReturnToCover = { navigate(onReturnToCover) },
        onOpenNotifications = {
          navigate {
            onOpenNotifications()
          }
        },
        onCycleMoodTheme = onCycleMoodTheme,
        onCycleThemeMode = onCycleThemeMode,
        onNavigateSyncCenter = { navigate(onNavigateSyncCenter) },
        onOpenAccountMenu = { navigate(onOpenAccountMenu) },
        onNavigateSettings = { navigate(onNavigateSettings) }
      )
    } else {
      Column(
        modifier = Modifier
          .fillMaxHeight()
          .fillMaxWidth()
          .windowInsetsPadding(WindowInsets.statusBars)
          .windowInsetsPadding(WindowInsets.navigationBars)
          .padding(horizontal = 13.dp, vertical = 10.dp)
      ) {
        // ── Brand Header + Action Shortcuts ──────────────────────────────────
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          AppBrandLogo(
            branding = appBranding,
            size = 38.dp,
            shape = RoundedCornerShape(12.dp),
            containerColor = heroInk.copy(alpha = 0.16f),
            accentColor = heroAccent,
            borderColor = heroAccent.copy(alpha = 0.45f),
            contentDescription = appBranding.effectiveAppName,
            modifier = Modifier
              .testTag("sidebar_brand_logo")
              .clickable { navigate(onOpenCollaborationHub) }
          )
          Column(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .clickable { navigate(onOpenCollaborationHub) }
              .padding(vertical = 2.dp)
          ) {
            Text(
              text = appBranding.effectiveAppName,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = heroInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("sidebar_brand_app_name")
            )
            Text(
              text = householdName.ifBlank { appBranding.effectiveTagline },
              style = MaterialTheme.typography.labelSmall,
              color = heroInk.copy(alpha = 0.76f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }

          // System Category Hub Shortcut
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(heroInk.copy(alpha = 0.13f))
              .border(1.dp, heroInk.copy(alpha = 0.20f), CircleShape)
              .clickable { navigate(onOpenSystemCategoryHub) }
              .testTag("sidebar_open_category_hub_btn"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Filled.GridView,
              contentDescription = "Choose Sidebar System Categories",
              tint = heroAccent,
              modifier = Modifier.size(16.dp)
            )
          }

          // Peaceful Cover Sanctuary Lock-Screen Shortcut
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(heroInk.copy(alpha = 0.13f))
              .border(1.dp, heroInk.copy(alpha = 0.20f), CircleShape)
              .clickable { navigate(onReturnToCover) }
              .testTag("sidebar_peaceful_cover_btn"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = "Return to Peaceful Cover Sanctuary",
              tint = heroAccent,
              modifier = Modifier.size(16.dp)
            )
          }

          // Notification Center Inbox Quick Button with Badge
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(heroInk.copy(alpha = 0.13f))
              .border(1.dp, heroInk.copy(alpha = 0.20f), CircleShape)
              .clickable { navigate(onOpenNotifications) }
              .testTag("sidebar_notifications_btn"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Filled.Notifications,
              contentDescription = "Notification Center Inbox",
              tint = heroInk,
              modifier = Modifier.size(17.dp)
            )
            if (unreadNotificationCount > 0) {
              Box(
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .offset(x = (-2).dp, y = 2.dp)
                  .size(9.dp)
                  .clip(CircleShape)
                  .background(Color(0xFFEF4444))
              )
            }
          }

          if (isModalDrawer) {
            IconButton(
              onClick = onCloseDrawer,
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(heroInk.copy(alpha = 0.14f))
                .testTag("btn_close_side_drawer")
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Close navigation menu",
                tint = heroInk,
                modifier = Modifier.size(17.dp)
              )
            }
          } else {
            IconButton(
              onClick = { onToggleCompactRail(true) },
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(heroInk.copy(alpha = 0.14f))
                .testTag("sidebar_compact_rail_toggle")
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuOpen,
                contentDescription = "Collapse to compact icon rail",
                tint = heroInk,
                modifier = Modifier.size(17.dp)
              )
            }
          }
        }

        // ── Inline Admin Preview-as-Member Banner Pill ───────────────────────
        if (actorGovernance.isPreviewMode) {
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(Color(0xFFF59E0B).copy(alpha = 0.22f))
              .border(1.dp, Color(0xFFFCD34D).copy(alpha = 0.65f), RoundedCornerShape(10.dp))
              .padding(horizontal = 10.dp, vertical = 6.dp)
              .testTag("sidebar_admin_preview_banner"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Visibility,
              contentDescription = "Admin preview active",
              tint = Color(0xFFFDE68A),
              modifier = Modifier.size(15.dp)
            )
            Text(
              text = "Previewing: ${actorGovernance.previewTargetName.ifBlank { activePersonName }}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = heroInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = Color(0xFFFDE68A),
              modifier = Modifier
                .clickable { onExitAdminPreview() }
                .testTag("sidebar_exit_preview_btn")
            ) {
              Text(
                text = "Exit",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF451A03),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // ── Search & Filter Bar ──────────────────────────────────────────────
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(heroInk.copy(alpha = 0.12f))
            .border(
              width = 1.dp,
              color = if (trimmedQuery.isNotEmpty()) heroAccent.copy(alpha = 0.65f)
              else heroInk.copy(alpha = 0.18f),
              shape = RoundedCornerShape(11.dp)
            )
            .padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = "Search sidebar destinations",
            tint = heroInk.copy(alpha = 0.75f),
            modifier = Modifier.size(16.dp)
          )
          Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
          ) {
            if (searchQuery.isEmpty()) {
              Text(
                text = "Filter spaces, tools, or tasks...",
                style = MaterialTheme.typography.labelMedium,
                color = heroInk.copy(alpha = 0.56f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            BasicTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              singleLine = true,
              textStyle = MaterialTheme.typography.labelMedium.copy(
                color = heroInk,
                fontWeight = FontWeight.Medium
              ),
              cursorBrush = SolidColor(heroAccent),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("sidebar_search_input")
            )
          }
          if (searchQuery.isNotEmpty()) {
            Box(
              modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(heroInk.copy(alpha = 0.18f))
                .clickable { searchQuery = "" }
                .testTag("sidebar_search_clear_btn"),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Clear search",
                tint = heroInk,
                modifier = Modifier.size(12.dp)
              )
            }
          }
        }

        // ── Active System Category Focus Pill ───────────────────────────────
        if (appSettings.isSidebarCategoryFilterActive) {
          val selectedSet = appSettings.selectedSystemCategories
          val focusLabel = if (selectedSet.size == 1) {
            "Focused: ${selectedSet.first().shortLabel}"
          } else {
            "Focused: ${selectedSet.size} categories"
          }
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(heroAccent.copy(alpha = 0.18f))
              .border(1.dp, heroAccent.copy(alpha = 0.48f), RoundedCornerShape(10.dp))
              .padding(horizontal = 9.dp, vertical = 6.dp)
              .testTag("sidebar_category_focus_banner"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.FilterCenterFocus,
              contentDescription = null,
              tint = heroAccent,
              modifier = Modifier.size(14.dp)
            )
            Text(
              text = focusLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = heroInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = heroInk.copy(alpha = 0.16f),
              modifier = Modifier
                .clickable { navigate(onOpenSystemCategoryHub) }
                .testTag("sidebar_change_categories_btn")
            ) {
              Text(
                text = "Edit",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                fontWeight = FontWeight.Bold,
                color = heroInk,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
              )
            }
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = heroAccent,
              modifier = Modifier
                .clickable { onShowAllSystemCategories() }
                .testTag("sidebar_show_all_categories_btn")
            ) {
              Text(
                text = "Show All",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                fontWeight = FontWeight.ExtraBold,
                color = heroOnAccent,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
              )
            }
          }
        }

        // ── 1-Tap Quick-Add Action Bar ───────────────────────────────────────
        val canAddMeal = appSettings.isCategoryVisibleInSidebar(SystemCategoryId.KITCHEN) &&
          isSpaceVisible(GovernanceSpace.KITCHEN) &&
          actorGovernance.canCreate(GovernanceSpace.KITCHEN)
        val canAddChore = appSettings.isCategoryVisibleInSidebar(SystemCategoryId.CHORES) &&
          isSpaceVisible(GovernanceSpace.CHORES) &&
          actorGovernance.canCreate(GovernanceSpace.CHORES)
        val canAddExpense = appSettings.isCategoryVisibleInSidebar(SystemCategoryId.FINANCE) &&
          isSpaceVisible(GovernanceSpace.FINANCE) &&
          actorGovernance.canCreate(GovernanceSpace.FINANCE)
        val canAddNote = appSettings.isCategoryVisibleInSidebar(SystemCategoryId.CALENDAR_NOTES) &&
          isSpaceVisible(GovernanceSpace.CALENDAR_NOTES) &&
          actorGovernance.canCreate(GovernanceSpace.CALENDAR_NOTES)

        if (canAddMeal || canAddChore || canAddExpense || canAddNote) {
          Spacer(modifier = Modifier.height(7.dp))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (canAddMeal) {
              QuickAddActionChip(
                label = "Meal",
                heroInk = heroInk,
                heroAccent = heroAccent,
                testTag = "sidebar_quick_add_meal",
                onClick = { navigate(onQuickAddMeal) }
              )
            }
            if (canAddChore) {
              QuickAddActionChip(
                label = "Chore",
                heroInk = heroInk,
                heroAccent = heroAccent,
                testTag = "sidebar_quick_add_chore",
                onClick = { navigate(onQuickAddChore) }
              )
            }
            if (canAddExpense) {
              QuickAddActionChip(
                label = "Expense",
                heroInk = heroInk,
                heroAccent = heroAccent,
                testTag = "sidebar_quick_add_expense",
                onClick = { navigate(onQuickAddExpense) }
              )
            }
            if (canAddNote) {
              QuickAddActionChip(
                label = "Note",
                heroInk = heroInk,
                heroAccent = heroAccent,
                testTag = "sidebar_quick_add_note",
                onClick = { navigate(onQuickAddNote) }
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = heroInk.copy(alpha = 0.14f))
        Spacer(modifier = Modifier.height(6.dp))

        // ── Pinned Quick Access + Collapsible Grouped Navigation Modules ─────
        Column(
          modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          // Pinned Quick Access section (shown when not filtering by search query)
          if (trimmedQuery.isEmpty() && pinnedItems.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                  Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = heroAccent,
                    modifier = Modifier.size(12.dp)
                  )
                  Text(
                    text = "QUICK ACCESS",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontSize = 10.5.sp,
                      letterSpacing = 1.05.sp,
                      fontWeight = FontWeight.Bold
                    ),
                    color = heroAccent
                  )
                }
                Text(
                  text = "${pinnedItems.size}",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                  color = heroInk.copy(alpha = 0.65f)
                )
              }
              pinnedItems.forEach { item ->
                SidebarNavRow(
                  item = item,
                  isPinned = true,
                  isQuickAccessClone = true,
                  heroInk = heroInk,
                  heroAccent = heroAccent,
                  badgeContainer = badgeContainer,
                  badgeContent = badgeContent,
                  onTogglePin = { onTogglePinItem(item.id) }
                )
              }
            }
          }

          if (filteredGroups.isEmpty()) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "No matching sidebar spaces for \"$trimmedQuery\"",
                style = MaterialTheme.typography.labelMedium,
                color = heroInk.copy(alpha = 0.68f)
              )
            }
          }

          filteredGroups.forEach { group ->
            val isGroupCollapsed = trimmedQuery.isEmpty() && group.heading in collapsedGroups
            val groupBadgeTotal = group.items.sumOf { it.badgeCountNumeric }
            val groupHasAlert = group.items.any { it.isAlertBadge && it.badgeCountNumeric > 0 }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .clickable { onToggleCollapseGroup(group.heading) }
                  .padding(horizontal = 8.dp, vertical = 4.dp)
                  .testTag("sidebar_group_${group.heading.lowercase().replace(" ", "_")}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = group.heading,
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    letterSpacing = 1.05.sp,
                    fontWeight = FontWeight.SemiBold
                  ),
                  color = heroInk.copy(alpha = 0.68f),
                  modifier = Modifier.weight(1f)
                )
                if (isGroupCollapsed && groupBadgeTotal > 0) {
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (groupHasAlert) Color(0xFFEF4444) else badgeContainer
                  ) {
                    Text(
                      text = "$groupBadgeTotal",
                      style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                      fontWeight = FontWeight.Bold,
                      color = if (groupHasAlert) Color.White else badgeContent,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                  }
                }
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = heroInk.copy(alpha = 0.11f)
                ) {
                  Text(
                    text = "${group.items.size}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = heroInk.copy(alpha = 0.72f),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                  )
                }
                Icon(
                  imageVector = if (isGroupCollapsed) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                  contentDescription = if (isGroupCollapsed) "Expand ${group.heading}" else "Collapse ${group.heading}",
                  tint = heroInk.copy(alpha = 0.65f),
                  modifier = Modifier.size(15.dp)
                )
              }

              AnimatedVisibility(
                visible = !isGroupCollapsed,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  group.items.forEach { item ->
                    SidebarNavRow(
                      item = item,
                      isPinned = item.id in pinnedIds,
                      isQuickAccessClone = false,
                      heroInk = heroInk,
                      heroAccent = heroAccent,
                      badgeContainer = badgeContainer,
                      badgeContent = badgeContent,
                      onTogglePin = { onTogglePinItem(item.id) }
                    )
                  }
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
        }

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = heroInk.copy(alpha = 0.15f))
        Spacer(modifier = Modifier.height(8.dp))

        // ── Compact Docked Footer: Mood & Theme Quick Toggles + Sync + Profile ─
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          // Mood Theme Cycler Chip
          Row(
            modifier = Modifier
              .weight(1.25f)
              .heightIn(min = 36.dp)
              .clip(RoundedCornerShape(11.dp))
              .background(heroInk.copy(alpha = 0.12f))
              .border(1.dp, heroAccent.copy(alpha = 0.35f), RoundedCornerShape(11.dp))
              .clickable { onCycleMoodTheme() }
              .padding(horizontal = 9.dp, vertical = 6.dp)
              .testTag("sidebar_mood_theme_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(heroAccent)
            )
            Icon(
              imageVector = Icons.Filled.Palette,
              contentDescription = "Cycle Mood Theme",
              tint = heroInk.copy(alpha = 0.90f),
              modifier = Modifier.size(14.dp)
            )
            Text(
              text = appSettings.moodTheme.shortName,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = heroInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
          }

          // Dark / Light / System Quick Toggle Chip
          Row(
            modifier = Modifier
              .weight(0.95f)
              .heightIn(min = 36.dp)
              .clip(RoundedCornerShape(11.dp))
              .background(heroInk.copy(alpha = 0.12f))
              .border(1.dp, heroInk.copy(alpha = 0.18f), RoundedCornerShape(11.dp))
              .clickable { onCycleThemeMode() }
              .padding(horizontal = 9.dp, vertical = 6.dp)
              .testTag("sidebar_theme_mode_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = themeModeIcon,
              contentDescription = "Cycle Light/Dark/System Theme Mode",
              tint = heroAccent,
              modifier = Modifier.size(15.dp)
            )
            Text(
              text = themeModeShortLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = heroInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Sync Status Bar
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
              if (activeSubScreen == SubScreen.SYNC_CENTER) heroInk.copy(alpha = 0.22f)
              else heroInk.copy(alpha = 0.11f)
            )
            .border(1.dp, heroInk.copy(alpha = 0.16f), RoundedCornerShape(11.dp))
            .clickable { navigate(onNavigateSyncCenter) }
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("sidebar_sync_status"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Box(
            modifier = Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(syncDotColor)
          )
          Icon(
            imageVector = syncIcon,
            contentDescription = "Cloud sync status",
            tint = heroInk.copy(alpha = 0.92f),
            modifier = Modifier.size(15.dp)
          )
          Text(
            text = syncSummaryText,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = heroInk.copy(alpha = 0.94f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
          )
        }

        Spacer(modifier = Modifier.height(7.dp))

        // Profile Card + Settings + Sign Out
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
          Row(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(heroInk.copy(alpha = 0.14f))
              .border(1.dp, heroInk.copy(alpha = 0.20f), RoundedCornerShape(14.dp))
              .clickable { navigate(onOpenAccountMenu) }
              .padding(horizontal = 10.dp, vertical = 7.dp)
              .testTag("sidebar_profile_card"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
          ) {
            MemberAvatarDot(
              name = activePersonName.ifBlank { "Family" },
              colorHex = if (isSignedIn) "#34D399" else "#93C5FD",
              size = 30.dp,
              photoUri = activePersonPhotoUri
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = activePersonName.ifBlank { "Family Member" },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = heroInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = actorGovernance.roleBadgeLabel.ifBlank { "Family Account" },
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = heroAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          val settingsSelected = activeSubScreen == SubScreen.SETTINGS
          Box(
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .size(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(
                if (settingsSelected) heroInk.copy(alpha = 0.26f)
                else heroInk.copy(alpha = 0.14f)
              )
              .border(
                width = 1.dp,
                color = if (settingsSelected) heroAccent.copy(alpha = 0.65f)
                else heroInk.copy(alpha = 0.20f),
                shape = RoundedCornerShape(14.dp)
              )
              .clickable { navigate(onNavigateSettings) }
              .testTag("sidebar_settings"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Filled.Settings,
              contentDescription = "Settings",
              tint = heroInk,
              modifier = Modifier.size(20.dp)
            )
          }

          if (isSignedIn && onRequestSignOut != null) {
            Box(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(heroInk.copy(alpha = 0.11f))
                .border(1.dp, heroInk.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                .clickable { navigate(onRequestSignOut) }
                .testTag("sidebar_signout"),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = "Sign Out",
                tint = heroInk.copy(alpha = 0.90f),
                modifier = Modifier.size(19.dp)
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuickAddActionChip(
  label: String,
  heroInk: Color,
  heroAccent: Color,
  testTag: String,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .clip(RoundedCornerShape(999.dp))
      .background(heroInk.copy(alpha = 0.13f))
      .border(1.dp, heroAccent.copy(alpha = 0.36f), RoundedCornerShape(999.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 9.dp, vertical = 5.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(3.dp)
  ) {
    Icon(
      imageVector = Icons.Filled.Add,
      contentDescription = "Quick add $label",
      tint = heroAccent,
      modifier = Modifier.size(13.dp)
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = heroInk
    )
  }
}

@Composable
private fun SidebarNavRow(
  item: SidebarNavItem,
  isPinned: Boolean,
  isQuickAccessClone: Boolean,
  heroInk: Color,
  heroAccent: Color,
  badgeContainer: Color,
  badgeContent: Color,
  onTogglePin: () -> Unit
) {
  val bg by animateColorAsState(
    targetValue = if (item.selected) heroInk.copy(alpha = 0.22f) else Color.Transparent,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "sidebar_row_bg"
  )
  val borderColor by animateColorAsState(
    targetValue = if (item.selected) heroAccent.copy(alpha = 0.50f) else Color.Transparent,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "sidebar_row_border"
  )

  val rowTag = if (isQuickAccessClone) "${item.id}_pinned" else item.id

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 44.dp)
      .clip(RoundedCornerShape(12.dp))
      .background(bg)
      .border(1.dp, borderColor, RoundedCornerShape(12.dp))
      .desktopHoverSurface(
        shape = RoundedCornerShape(12.dp),
        hoverTint = heroInk.copy(alpha = 0.14f),
        hoverBorder = heroAccent.copy(alpha = 0.35f),
        onClick = item.onClick
      )
      .padding(start = 9.dp, end = 6.dp, top = 7.dp, bottom = 7.dp)
      .testTag(rowTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Box(
      modifier = Modifier
        .width(3.dp)
        .height(18.dp)
        .clip(RoundedCornerShape(999.dp))
        .background(if (item.selected) heroAccent else Color.Transparent)
    )
    Icon(
      imageVector = item.icon,
      contentDescription = item.label,
      tint = if (item.selected) heroAccent else heroInk.copy(alpha = 0.85f),
      modifier = Modifier.size(18.dp)
    )
    Text(
      text = item.label,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium,
      color = if (item.selected) heroInk else heroInk.copy(alpha = 0.92f),
      modifier = Modifier.weight(1f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )

    // Live Permission & Read-Only Indicator Pill
    if (item.permissionPillLabel != null) {
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (item.isReadOnlyRestriction) Color(0xFFF59E0B).copy(alpha = 0.24f)
        else heroInk.copy(alpha = 0.14f)
      ) {
        Text(
          text = item.permissionPillLabel,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
          fontWeight = FontWeight.SemiBold,
          color = if (item.isReadOnlyRestriction) Color(0xFFFDE68A) else heroInk.copy(alpha = 0.84f),
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
        )
      }
    }

    if (item.badge != null) {
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (item.isAlertBadge) Color(0xFFEF4444) else badgeContainer
      ) {
        Text(
          text = item.badge,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
          color = if (item.isAlertBadge) Color.White else badgeContent,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
        )
      }
    }

    // Pin / Unpin to Quick Access Star Action
    Box(
      modifier = Modifier
        .size(24.dp)
        .clip(CircleShape)
        .clickable(onClick = onTogglePin)
        .testTag(if (isQuickAccessClone) "${item.id}_unpin" else "${item.id}_pin_toggle"),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = if (isPinned) Icons.Filled.Star else Icons.Filled.StarBorder,
        contentDescription = if (isPinned) "Unpin ${item.label}" else "Pin ${item.label} to Quick Access",
        tint = if (isPinned) heroAccent else heroInk.copy(alpha = 0.38f),
        modifier = Modifier.size(14.dp)
      )
    }
  }
}

@Composable
private fun CompactMoodGlassSidebarRail(
  appBranding: AppBrandingConfig,
  activePersonName: String,
  activePersonPhotoUri: String?,
  isSignedIn: Boolean,
  unreadNotificationCount: Int,
  syncDotColor: Color,
  heroInk: Color,
  heroAccent: Color,
  heroOnAccent: Color,
  badgeContainer: Color,
  badgeContent: Color,
  themeModeIcon: ImageVector,
  items: List<SidebarNavItem>,
  settingsSelected: Boolean,
  onExpandRail: () -> Unit,
  onReturnToCover: () -> Unit,
  onOpenNotifications: () -> Unit,
  onCycleMoodTheme: () -> Unit,
  onCycleThemeMode: () -> Unit,
  onNavigateSyncCenter: () -> Unit,
  onOpenAccountMenu: () -> Unit,
  onNavigateSettings: () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxHeight()
      .fillMaxWidth()
      .windowInsetsPadding(WindowInsets.statusBars)
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(horizontal = 8.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    AppBrandLogo(
      branding = appBranding,
      size = 38.dp,
      shape = RoundedCornerShape(12.dp),
      containerColor = heroInk.copy(alpha = 0.16f),
      accentColor = heroAccent,
      borderColor = heroAccent.copy(alpha = 0.45f),
      contentDescription = appBranding.effectiveAppName,
      modifier = Modifier
        .testTag("sidebar_brand_logo")
        .clickable { onExpandRail() }
    )
    Spacer(modifier = Modifier.height(6.dp))
    Row(
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(CircleShape)
          .background(heroInk.copy(alpha = 0.14f))
          .clickable { onReturnToCover() }
          .testTag("sidebar_peaceful_cover_btn"),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Filled.Lock,
          contentDescription = "Return to Peaceful Cover",
          tint = heroAccent,
          modifier = Modifier.size(14.dp)
        )
      }
      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(CircleShape)
          .background(heroInk.copy(alpha = 0.14f))
          .clickable { onExpandRail() }
          .testTag("sidebar_compact_rail_toggle"),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.MenuOpen,
          contentDescription = "Expand sidebar drawer",
          tint = heroInk,
          modifier = Modifier.size(15.dp)
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
    HorizontalDivider(color = heroInk.copy(alpha = 0.15f))
    Spacer(modifier = Modifier.height(6.dp))

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
      items.forEach { item ->
        Box(
          modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(
              if (item.selected) heroInk.copy(alpha = 0.22f) else Color.Transparent
            )
            .border(
              width = 1.dp,
              color = if (item.selected) heroAccent.copy(alpha = 0.55f) else Color.Transparent,
              shape = RoundedCornerShape(13.dp)
            )
            .clickable(onClick = item.onClick)
            .testTag(item.id),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = item.icon,
            contentDescription = item.label,
            tint = if (item.selected) heroAccent else heroInk.copy(alpha = 0.84f),
            modifier = Modifier.size(20.dp)
          )
          if (item.badge != null) {
            Box(
              modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-4).dp, y = 4.dp)
                .size(9.dp)
                .clip(CircleShape)
                .background(if (item.isAlertBadge) Color(0xFFEF4444) else heroAccent)
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))
    HorizontalDivider(color = heroInk.copy(alpha = 0.15f))
    Spacer(modifier = Modifier.height(6.dp))

    Row(
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(CircleShape)
          .background(heroInk.copy(alpha = 0.12f))
          .clickable { onCycleMoodTheme() }
          .testTag("sidebar_mood_theme_toggle"),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Filled.Palette,
          contentDescription = "Cycle Mood Theme",
          tint = heroAccent,
          modifier = Modifier.size(14.dp)
        )
      }
      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(CircleShape)
          .background(heroInk.copy(alpha = 0.12f))
          .clickable { onCycleThemeMode() }
          .testTag("sidebar_theme_mode_toggle"),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = themeModeIcon,
          contentDescription = "Cycle Theme Mode",
          tint = heroInk,
          modifier = Modifier.size(14.dp)
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(heroInk.copy(alpha = 0.14f))
        .clickable { onOpenAccountMenu() }
        .testTag("sidebar_profile_card"),
      contentAlignment = Alignment.Center
    ) {
      MemberAvatarDot(
        name = activePersonName.ifBlank { "Family" },
        colorHex = if (isSignedIn) "#34D399" else "#93C5FD",
        size = 28.dp,
        photoUri = activePersonPhotoUri
      )
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .size(9.dp)
          .clip(CircleShape)
          .background(syncDotColor)
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(
          if (settingsSelected) heroInk.copy(alpha = 0.26f) else heroInk.copy(alpha = 0.13f)
        )
        .clickable { onNavigateSettings() }
        .testTag("sidebar_settings"),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = Icons.Filled.Settings,
        contentDescription = "Settings",
        tint = heroInk,
        modifier = Modifier.size(18.dp)
      )
    }
  }
}
