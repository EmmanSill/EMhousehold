package com.example.familyos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdPermissionsPolicy
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.LibraryGrowthSummaryMetrics
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.SyncDiagnosticsState
import com.example.familyos.model.SyncStateLevel
import com.example.familyos.ui.SubScreen
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.IndigoDarkBorder
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptivePlumAccent
import com.example.ui.theme.adaptiveSageAccent
import com.example.ui.theme.adaptiveSlateAccent
import com.example.ui.theme.adaptiveTerracottaAccent
import com.example.ui.theme.moodHeroAccent
import com.example.ui.theme.moodHeroDeepSurface
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroOnAccent
import com.example.ui.theme.moodHeroSoftSurface
import com.example.ui.theme.moodHeroSurface

data class UpgradedQuickModule(
  val id: String,
  val label: String,
  val icon: ImageVector,
  val tint: Color,
  val badgeCount: Int = 0,
  val onClick: () -> Unit
)

@Composable
fun HouseholdDashboardCommandHero(
  greeting: String,
  formattedDate: String,
  householdName: String,
  familyMembers: List<FamilyMember>,
  chores: List<HouseholdChore>,
  todayMeals: List<PlannedMeal>,
  inventory: List<InventoryItem>,
  maintenanceTasks: List<MaintenanceTask>,
  calendarEvents: List<FamilyCalendarEvent>,
  todayDate: String,
  libraryGrowthMetrics: LibraryGrowthSummaryMetrics,
  wardrobeCount: Int,
  wardrobeWashCount: Int,
  bodyCareRoutineCount: Int,
  bodyCareRefillCount: Int,
  openWishlistCount: Int,
  relationshipAlertCount: Int,
  pendingJoinRequestsCount: Int,
  permissionsPolicy: HouseholdPermissionsPolicy,
  actorGovernance: ActorGovernanceContext,
  syncDiagnostics: SyncDiagnosticsState,
  onNavigateToTab: (Int) -> Unit,
  onOpenSubScreen: (SubScreen) -> Unit,
  onOpenChores: () -> Unit,
  onOpenWardrobe: () -> Unit,
  onOpenBodyCare: () -> Unit,
  onOpenLibraryGrowth: () -> Unit,
  onOpenWishlists: () -> Unit,
  onOpenInventory: () -> Unit,
  onOpenShopping: () -> Unit,
  onOpenHouseholdAdmin: () -> Unit,
  onOpenSyncCenter: () -> Unit,
  financeAlertsBadgeCount: Int = 0,
  focusVisibleSpaces: Set<GovernanceSpace> = GovernanceSpace.entries.toSet(),
  modifier: Modifier = Modifier
) {
  val heroDeep = moodHeroDeepSurface()
  val heroMid = moodHeroSurface()
  val heroSoft = moodHeroSoftSurface()
  val heroInk = moodHeroInk()
  val heroAccent = moodHeroAccent()
  val heroOnAccent = moodHeroOnAccent()

  val sageAccent = adaptiveSageAccent()
  val honeyAccent = adaptiveHoneyAccent()
  val plumAccent = adaptivePlumAccent()
  val slateAccent = adaptiveSlateAccent()
  val terracottaAccent = adaptiveTerracottaAccent()

  val activeChores = remember(chores) { chores.filter { !it.isDeleted } }
  val pendingChores = remember(activeChores) { activeChores.count { it.status != ChoreStatus.COMPLETED } }
  val completedChores = remember(activeChores) { activeChores.count { it.status == ChoreStatus.COMPLETED } }
  val overdueChores = remember(activeChores, todayDate) {
    activeChores.count { it.status != ChoreStatus.COMPLETED && it.dueDateString < todayDate }
  }
  val lowPantryCount = remember(inventory) { inventory.count { it.needsRestock } }
  val dueMaintenance = remember(maintenanceTasks) {
    maintenanceTasks.count { it.status != MaintenanceTaskStatus.COMPLETED }
  }
  val upcomingEventsCount = remember(calendarEvents, todayDate) {
    calendarEvents.count { it.dateString >= todayDate }
  }
  val servedMealsToday = remember(todayMeals) { todayMeals.count { it.prepStatus == PrepStatus.SERVED } }

  // Daily rhythm completion ratio combining today's meals and household chores
  val dailyPulseRatio = remember(activeChores.size, completedChores, todayMeals.size, servedMealsToday) {
    val totalUnits = activeChores.size + todayMeals.size
    if (totalUnits == 0) 1f
    else ((completedChores + servedMealsToday).toFloat() / totalUnits.toFloat()).coerceIn(0f, 1f)
  }

  val pulseNarrative = remember(overdueChores, pendingChores, todayMeals.size, lowPantryCount, libraryGrowthMetrics.weeklyStudyMinutesTotal) {
    val parts = mutableListOf<String>()
    when {
      overdueChores > 0 -> parts.add("$overdueChores overdue chore${if (overdueChores == 1) "" else "s"}")
      pendingChores > 0 -> parts.add("$pendingChores chore${if (pendingChores == 1) "" else "s"} open")
      else -> parts.add("Chores clear")
    }
    if (todayMeals.isNotEmpty()) {
      parts.add("${todayMeals.size} meal${if (todayMeals.size == 1) "" else "s"} planned")
    }
    if (lowPantryCount > 0) {
      parts.add("$lowPantryCount low pantry")
    } else if (libraryGrowthMetrics.weeklyStudyMinutesTotal > 0) {
      parts.add("${libraryGrowthMetrics.weeklyStudyMinutesTotal}m focus this week")
    }
    parts.joinToString(" • ")
  }

  val syncStatusMeta = remember(syncDiagnostics) {
    when {
      syncDiagnostics.isSyncingNow -> Triple("Syncing", Icons.Filled.CloudSync, heroAccent)
      !syncDiagnostics.isOnline -> Triple("Offline", Icons.Filled.CloudOff, terracottaAccent)
      syncDiagnostics.stateLevel == SyncStateLevel.LIVE_SYNCED -> Triple("Live Sync", Icons.Filled.CloudDone, sageAccent)
      syncDiagnostics.pendingQueueCount > 0 -> Triple("${syncDiagnostics.pendingQueueCount} Queued", Icons.Filled.CloudSync, honeyAccent)
      else -> Triple("Local Mode", Icons.Filled.Sync, heroInk.copy(alpha = 0.8f))
    }
  }

  val canSeePendingApprovals = actorGovernance.canManageInvites() && pendingJoinRequestsCount > 0

  val modules = remember(
    permissionsPolicy,
    actorGovernance,
    focusVisibleSpaces,
    todayMeals.size,
    pendingChores,
    wardrobeWashCount,
    bodyCareRefillCount,
    libraryGrowthMetrics.activeReadingCount,
    openWishlistCount,
    relationshipAlertCount,
    upcomingEventsCount,
    dueMaintenance,
    pendingJoinRequestsCount,
    financeAlertsBadgeCount,
    sageAccent,
    honeyAccent,
    slateAccent,
    plumAccent,
    terracottaAccent
  ) {
    fun canShow(space: GovernanceSpace): Boolean =
      actorGovernance.isSpaceVisibleInNav(space, permissionsPolicy) && space in focusVisibleSpaces

    buildList {
      if (canShow(GovernanceSpace.KITCHEN)) {
        add(UpgradedQuickModule("mod_meals", "Meals", Icons.Filled.RestaurantMenu, sageAccent, todayMeals.size) { onNavigateToTab(1) })
        add(UpgradedQuickModule("mod_shop", "Shopping", Icons.Filled.ShoppingCart, sageAccent) { onOpenShopping() })
        add(UpgradedQuickModule("mod_inv", "Inventory", Icons.Filled.Kitchen, honeyAccent, lowPantryCount) { onOpenInventory() })
      }
      if (canShow(GovernanceSpace.CHORES)) {
        add(UpgradedQuickModule("mod_chores", "Chores", Icons.Filled.TaskAlt, honeyAccent, pendingChores, onOpenChores))
      }
      if (canShow(GovernanceSpace.WARDROBE)) {
        add(UpgradedQuickModule("mod_closet", "Wardrobe", Icons.Filled.Checkroom, slateAccent, wardrobeWashCount, onOpenWardrobe))
        add(UpgradedQuickModule("mod_outfit", "Outfits", Icons.Filled.Style, slateAccent) { onOpenSubScreen(SubScreen.OUTFIT_PLANNER) })
      }
      if (canShow(GovernanceSpace.BODY_CARE)) {
        add(UpgradedQuickModule("mod_body_care", "Body Care", Icons.Filled.Spa, plumAccent, bodyCareRefillCount, onOpenBodyCare))
      }
      if (canShow(GovernanceSpace.LIBRARY_GROWTH)) {
        add(UpgradedQuickModule("mod_library", "Library", Icons.AutoMirrored.Filled.MenuBook, sageAccent, libraryGrowthMetrics.activeReadingCount, onOpenLibraryGrowth))
      }
      if (canShow(GovernanceSpace.WISHLISTS)) {
        add(UpgradedQuickModule("mod_wishlists", "Wishlists", Icons.Filled.CardGiftcard, plumAccent, openWishlistCount, onOpenWishlists))
      }
      if (canShow(GovernanceSpace.CHECKLISTS_ROUTINES)) {
        add(UpgradedQuickModule("mod_routines", "Routines", Icons.Filled.Schedule, sageAccent) { onOpenSubScreen(SubScreen.ROUTINES) })
      }
      if (canShow(GovernanceSpace.FINANCE)) {
        add(UpgradedQuickModule("mod_finance", "Finance", Icons.Filled.AccountBalanceWallet, heroAccent, financeAlertsBadgeCount) { onOpenSubScreen(SubScreen.FINANCE) })
      }
      if (canShow(GovernanceSpace.GOALS_PROJECTS)) {
        add(UpgradedQuickModule("mod_goals_projects", "Goals", Icons.Filled.Flag, plumAccent) { onOpenSubScreen(SubScreen.GOALS_PROJECTS) })
      }
      if (canShow(GovernanceSpace.CHECKLISTS_ROUTINES)) {
        add(UpgradedQuickModule("mod_checklists", "Checklists", Icons.Filled.TaskAlt, slateAccent) { onOpenSubScreen(SubScreen.CHECKLISTS) })
      }
      if (canShow(GovernanceSpace.RELATIONSHIPS)) {
        add(UpgradedQuickModule("mod_relationships", "Care Hub", Icons.Filled.Favorite, terracottaAccent, relationshipAlertCount) { onOpenSubScreen(SubScreen.RELATIONSHIPS) })
      }
      if (canShow(GovernanceSpace.CALENDAR_NOTES)) {
        add(UpgradedQuickModule("mod_cal", "Calendar", Icons.Filled.CalendarMonth, slateAccent, upcomingEventsCount) { onOpenSubScreen(SubScreen.REMINDERS_CALENDAR) })
      }
      if (canShow(GovernanceSpace.HOME_MAINTENANCE)) {
        add(UpgradedQuickModule("mod_maint", "Upkeep", Icons.Filled.HomeRepairService, honeyAccent, dueMaintenance) { onOpenSubScreen(SubScreen.HOME_MAINTENANCE) })
      }
      add(UpgradedQuickModule("mod_safety", "Safety", Icons.Filled.Shield, terracottaAccent) { onOpenSubScreen(SubScreen.EMERGENCY_READINESS) })
      add(UpgradedQuickModule("mod_admin", "Household", Icons.Filled.AdminPanelSettings, heroAccent, if (actorGovernance.canManageInvites()) pendingJoinRequestsCount else 0, onOpenHouseholdAdmin))
      if (actorGovernance.canExportAndPrint()) {
        add(UpgradedQuickModule("mod_print", "Print", Icons.Filled.Print, slateAccent) { onOpenSubScreen(SubScreen.PRINT_CENTER) })
      }
    }
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 1. Atmospheric Command Hero Surface
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("dashboard_command_hero"),
      shape = RoundedCornerShape(24.dp),
      color = Color.Transparent,
      border = BorderStroke(1.dp, heroInk.copy(alpha = 0.14f)),
      shadowElevation = 2.dp
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.linearGradient(
              colors = listOf(heroDeep, heroMid, heroSoft)
            )
          )
          .padding(18.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          // Top Metadata Row: Household pill + Live Sync + Quiet Hours
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f)
            ) {
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = heroInk.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, heroInk.copy(alpha = 0.18f)),
                modifier = Modifier
                  .clip(RoundedCornerShape(999.dp))
                  .clickable(onClick = onOpenHouseholdAdmin)
                  .testTag("dash_hero_household_pill")
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .size(7.dp)
                      .clip(CircleShape)
                      .background(heroAccent)
                  )
                  Text(
                    text = householdName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = heroInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }

              if (permissionsPolicy.quietHours.enabled) {
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = heroAccent.copy(alpha = 0.18f),
                  border = BorderStroke(1.dp, heroAccent.copy(alpha = 0.35f)),
                  modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenHouseholdAdmin)
                    .testTag("dash_hero_quiet_hours_pill")
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Bedtime,
                      contentDescription = "Quiet hours active",
                      tint = heroAccent,
                      modifier = Modifier.size(13.dp)
                    )
                    Text(
                      text = "${permissionsPolicy.quietHours.startTime}–${permissionsPolicy.quietHours.endTime}",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = heroInk,
                      maxLines = 1
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Tappable Live Cloud Sync Pill
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = heroInk.copy(alpha = 0.12f),
              border = BorderStroke(1.dp, syncStatusMeta.third.copy(alpha = 0.45f)),
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onOpenSyncCenter)
                .testTag("dash_hero_sync_pill")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
              ) {
                Icon(
                  imageVector = syncStatusMeta.second,
                  contentDescription = "Cloud Sync Status",
                  tint = syncStatusMeta.third,
                  modifier = Modifier.size(14.dp)
                )
                Text(
                  text = syncStatusMeta.first,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = heroInk,
                  maxLines = 1
                )
              }
            }
          }

          // Greeting + Date + Member Avatars
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = greeting,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = heroInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = formattedDate,
                style = MaterialTheme.typography.bodySmall,
                color = heroInk.copy(alpha = 0.78f)
              )
            }
            if (familyMembers.isNotEmpty()) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(999.dp))
                  .clickable(onClick = onOpenHouseholdAdmin)
                  .padding(4.dp)
                  .testTag("dash_hero_members_stack")
              ) {
                MemberAvatarStack(
                  names = familyMembers.map { it.name },
                  members = familyMembers,
                  avatarSize = 28.dp
                )
              }
            }
          }

          // Daily Household Rhythm Pulse Bar
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = pulseNarrative,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = heroAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "${(dailyPulseRatio * 100).toInt()}% rhythm",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = heroInk.copy(alpha = 0.85f)
              )
            }
            LinearProgressIndicator(
              progress = { dailyPulseRatio },
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
              color = heroAccent,
              trackColor = heroInk.copy(alpha = 0.16f)
            )
          }

          // Pending Join Approvals Alert Banner (Founding Creator)
          if (canSeePendingApprovals) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = heroAccent.copy(alpha = 0.22f),
              border = BorderStroke(1.dp, heroAccent.copy(alpha = 0.5f)),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .minimumInteractiveComponentSize()
                .clickable(onClick = onOpenHouseholdAdmin)
                .testTag("dash_hero_pending_approvals_banner")
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.NotificationsActive,
                  contentDescription = null,
                  tint = heroAccent,
                  modifier = Modifier.size(18.dp)
                )
                Text(
                  text = "$pendingJoinRequestsCount pending join request${if (pendingJoinRequestsCount == 1) "" else "s"} to review",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = heroInk,
                  modifier = Modifier.weight(1f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                  contentDescription = "Review requests",
                  tint = heroAccent,
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }

          // Primary Hero Quick Actions Row (48dp accessible touch targets)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            HeroActionPill(
              label = "Add Task",
              icon = Icons.Filled.Add,
              isPrimary = true,
              containerColor = heroAccent,
              contentColor = heroOnAccent,
              borderColor = heroAccent,
              onClick = onOpenChores,
              modifier = Modifier
                .weight(1f)
                .testTag("dash_quick_add_task")
            )
            HeroActionPill(
              label = "Shopping",
              icon = Icons.Filled.ShoppingCart,
              isPrimary = false,
              containerColor = heroInk.copy(alpha = 0.13f),
              contentColor = heroInk,
              borderColor = heroInk.copy(alpha = 0.22f),
              onClick = onOpenShopping,
              modifier = Modifier
                .weight(1f)
                .testTag("dash_quick_shopping")
            )
            HeroActionPill(
              label = "Event",
              icon = Icons.Filled.Event,
              isPrimary = false,
              containerColor = heroInk.copy(alpha = 0.13f),
              contentColor = heroInk,
              borderColor = heroInk.copy(alpha = 0.22f),
              onClick = { onOpenSubScreen(SubScreen.REMINDERS_CALENDAR) },
              modifier = Modifier
                .weight(1f)
                .testTag("dash_quick_event")
            )
          }
        }
      }
    }

    // 2. Responsive 4-KPI Command Grid (2x2 on compact phones, 4-across on wide/tablets)
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val useTwoByTwo = maxWidth < 430.dp
      val tile1: @Composable (Modifier) -> Unit = { m ->
        DashboardKpiTile(
          label = "Chores",
          value = "$pendingChores",
          caption = if (overdueChores > 0) "$overdueChores overdue" else "$completedChores done",
          icon = Icons.Filled.TaskAlt,
          tint = if (overdueChores > 0) terracottaAccent else honeyAccent,
          onClick = onOpenChores,
          modifier = m.testTag("dash_kpi_chores")
        )
      }
      val tile2: @Composable (Modifier) -> Unit = { m ->
        DashboardKpiTile(
          label = "Meals & Pantry",
          value = "${todayMeals.size}",
          caption = if (lowPantryCount > 0) "$lowPantryCount low stock" else "Pantry stocked",
          icon = Icons.Filled.RestaurantMenu,
          tint = sageAccent,
          onClick = { onNavigateToTab(1) },
          modifier = m.testTag("dash_kpi_meals_pantry")
        )
      }
      val tile3: @Composable (Modifier) -> Unit = { m ->
        DashboardKpiTile(
          label = "Study Focus",
          value = "${libraryGrowthMetrics.weeklyStudyMinutesTotal}m",
          caption = "${libraryGrowthMetrics.activeReadingCount} reading • ${libraryGrowthMetrics.activeGrowthGoalsCount} goals",
          icon = Icons.AutoMirrored.Filled.MenuBook,
          tint = plumAccent,
          onClick = onOpenLibraryGrowth,
          modifier = m.testTag("dash_kpi_library_focus")
        )
      }
      val tile4: @Composable (Modifier) -> Unit = { m ->
        DashboardKpiTile(
          label = "Events & Upkeep",
          value = "$upcomingEventsCount",
          caption = if (dueMaintenance > 0) "$dueMaintenance upkeep due" else "Home on track",
          icon = Icons.Filled.CalendarMonth,
          tint = slateAccent,
          onClick = {
            if (dueMaintenance > 0) onOpenSubScreen(SubScreen.HOME_MAINTENANCE)
            else onOpenSubScreen(SubScreen.REMINDERS_CALENDAR)
          },
          modifier = m.testTag("dash_kpi_events_upkeep")
        )
      }

      if (useTwoByTwo) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            tile1(Modifier.weight(1f))
            tile2(Modifier.weight(1f))
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            tile3(Modifier.weight(1f))
            tile4(Modifier.weight(1f))
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          tile1(Modifier.weight(1f))
          tile2(Modifier.weight(1f))
          tile3(Modifier.weight(1f))
          tile4(Modifier.weight(1f))
        }
      }
    }

    // 3. All-Space & Utility Quick Launcher Strip (respects enabledSpaces & governance)
    val isDark = LocalIsDarkTheme.current
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("dash_all_spaces_strip")
    ) {
      items(modules, key = { it.id }) { mod ->
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          contentColor = MaterialTheme.colorScheme.onSurface,
          border = BorderStroke(
            1.dp,
            if (isDark) IndigoDarkBorder else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
          ),
          tonalElevation = 1.dp,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = mod.onClick)
            .testTag(mod.id)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(mod.tint.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = mod.icon,
                contentDescription = null,
                tint = mod.tint,
                modifier = Modifier.size(16.dp)
              )
            }
            Text(
              text = mod.label,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1
            )
            if (mod.badgeCount > 0) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(999.dp))
                  .background(mod.tint.copy(alpha = 0.18f))
                  .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = if (mod.badgeCount > 99) "99+" else "${mod.badgeCount}",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                  fontWeight = FontWeight.Bold,
                  color = mod.tint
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
private fun HeroActionPill(
  label: String,
  icon: ImageVector,
  isPrimary: Boolean,
  containerColor: Color,
  contentColor: Color,
  borderColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = containerColor,
    contentColor = contentColor,
    border = if (isPrimary) null else BorderStroke(1.dp, borderColor),
    modifier = modifier
      .heightIn(min = 48.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(16.dp)
      )
      Spacer(modifier = Modifier.width(5.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun DashboardKpiTile(
  label: String,
  value: String,
  caption: String,
  icon: ImageVector,
  tint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier
      .heightIn(min = 96.dp)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface
    )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(tint.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
          )
        }
      }
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FrauncesFontFamily),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1
      )
      Text(
        text = caption,
        style = MaterialTheme.typography.labelSmall,
        color = tint,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}
