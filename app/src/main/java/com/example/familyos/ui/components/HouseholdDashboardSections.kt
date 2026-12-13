package com.example.familyos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdActivityEvent
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdNote
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.familyos.ui.SubScreen
import com.example.ui.theme.IndigoDarkBorder
import com.example.ui.theme.LocalIsDarkTheme

data class HouseholdQuickModule(
  val id: String,
  val label: String,
  val icon: ImageVector,
  val onClick: () -> Unit
)

@Composable
fun HouseholdDashboardGlassHeader(
  greeting: String,
  formattedDate: String,
  householdName: String,
  chores: List<HouseholdChore>,
  inventory: List<InventoryItem>,
  maintenanceTasks: List<MaintenanceTask>,
  calendarEvents: List<FamilyCalendarEvent>,
  todayDate: String,
  onNavigateToTab: (Int) -> Unit,
  onOpenSubScreen: (SubScreen) -> Unit,
  onOpenChores: () -> Unit,
  onOpenWardrobe: () -> Unit,
  onOpenInventory: () -> Unit = { onNavigateToTab(3) },
  onOpenShopping: () -> Unit = { onNavigateToTab(3) },
  modifier: Modifier = Modifier
) {
  val pendingChores = chores.count { !it.isDeleted && it.status != ChoreStatus.COMPLETED }
  val overdueChores = chores.count { !it.isDeleted && it.status != ChoreStatus.COMPLETED && it.dueDateString < todayDate }
  val lowPantryCount = inventory.count { it.needsRestock }
  val dueMaintenance = maintenanceTasks.count { it.status != MaintenanceTaskStatus.COMPLETED }

  val statusSummary = remember(pendingChores, overdueChores, lowPantryCount, dueMaintenance) {
    val choreMood = when {
      overdueChores >= 2 -> "Busy Chore Day ($overdueChores Overdue)"
      pendingChores >= 3 -> "Moderate Chore Day"
      else -> "Light Chore Day"
    }
    val pantryMood = when {
      lowPantryCount >= 3 -> "Low Pantry Supply"
      lowPantryCount > 0 -> "$lowPantryCount Pantry Restocks"
      else -> "Pantry Well Stocked"
    }
    "$choreMood • $pantryMood"
  }

  val modules = listOf(
    HouseholdQuickModule("mod_maint", "Maintenance", Icons.Filled.HomeRepairService) { onOpenSubScreen(SubScreen.HOME_MAINTENANCE) },
    HouseholdQuickModule("mod_meals", "Meals", Icons.Filled.RestaurantMenu) { onNavigateToTab(1) },
    HouseholdQuickModule("mod_shop", "Shopping", Icons.Filled.ShoppingCart, onOpenShopping),
    HouseholdQuickModule("mod_inv", "Inventory", Icons.Filled.Kitchen, onOpenInventory),
    HouseholdQuickModule("mod_chores", "Tasks", Icons.Filled.TaskAlt, onOpenChores),
    HouseholdQuickModule("mod_outfit", "Outfits", Icons.Filled.Style) { onOpenSubScreen(SubScreen.OUTFIT_PLANNER) },
    HouseholdQuickModule("mod_closet", "Wardrobe", Icons.Filled.Checkroom, onOpenWardrobe),
    HouseholdQuickModule("mod_cal", "Calendar", Icons.Filled.CalendarMonth) { onOpenSubScreen(SubScreen.REMINDERS_CALENDAR) },
    HouseholdQuickModule("mod_print", "Print Center", Icons.Filled.Print) { onOpenSubScreen(SubScreen.PRINT_CENTER) }
  )

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    GlassCard(
      modifier = Modifier.fillMaxWidth(),
      cornerRadius = 22.dp,
      contentPadding = PaddingValues(16.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = greeting,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = formattedDate,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        SemanticStatusPill(text = householdName, tone = StatusPillTone.INFO)
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = statusSummary,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
      )
      Spacer(modifier = Modifier.height(12.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = onOpenChores,
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("dash_quick_add_task"),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Add Task", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FilledTonalButton(
          onClick = onOpenShopping,
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("dash_quick_shopping"),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
        ) {
          Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Shopping", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FilledTonalButton(
          onClick = { onOpenSubScreen(SubScreen.REMINDERS_CALENDAR) },
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("dash_quick_event"),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
        ) {
          Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Event", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }

    // Quick Household Module Switcher Strip
    val isDark = LocalIsDarkTheme.current
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      items(modules, key = { it.id }) { mod ->
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
          contentColor = MaterialTheme.colorScheme.onSurface,
          border = BorderStroke(
            1.dp,
            if (isDark) IndigoDarkBorder else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
          ),
          tonalElevation = 1.dp,
          modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .minimumInteractiveComponentSize()
            .clickable(onClick = mod.onClick)
            .testTag(mod.id)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              imageVector = mod.icon,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(17.dp)
            )
            Text(
              text = mod.label,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface
            )
          }
        }
      }
    }

    // 3 KPI Summary Tiles matching Dashboard Mockup
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      KpiSummaryTile(
        title = "Tasks",
        primaryMetric = "$pendingChores Open",
        secondaryMetric = if (overdueChores > 0) "$overdueChores overdue" else "On track",
        icon = Icons.Filled.TaskAlt,
        accentColor = if (isDark) Color(0xFF9FB8FF) else Color(0xFF4A66F5),
        modifier = Modifier.weight(1f),
        onClick = onOpenChores
      )
      KpiSummaryTile(
        title = "Calendar",
        primaryMetric = "${calendarEvents.size} Events",
        secondaryMetric = "$lowPantryCount low stock",
        icon = Icons.Filled.CalendarMonth,
        accentColor = if (isDark) Color(0xFF5EE8B5) else Color(0xFF10B981),
        modifier = Modifier.weight(1f),
        onClick = { onOpenSubScreen(SubScreen.REMINDERS_CALENDAR) }
      )
      KpiSummaryTile(
        title = "Upkeep",
        primaryMetric = "$dueMaintenance Due",
        secondaryMetric = "Home tracker",
        icon = Icons.Filled.HomeRepairService,
        accentColor = if (isDark) Color(0xFFFFD07A) else Color(0xFFF59E0B),
        modifier = Modifier.weight(1f),
        onClick = { onOpenSubScreen(SubScreen.HOME_MAINTENANCE) }
      )
    }
  }
}

@Composable
fun HouseholdDashboardChoreAndNotesPanel(
  chores: List<HouseholdChore>,
  notes: List<HouseholdNote>,
  members: List<FamilyMember>,
  activePersonId: String,
  todayDate: String,
  onCompleteChore: (HouseholdChore) -> Unit,
  onOpenChores: () -> Unit,
  onSaveNote: (HouseholdNote) -> Unit,
  onToggleNoteComplete: (HouseholdNote) -> Unit,
  onDeleteNote: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  var choreFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Mine, 2=Overdue
  var showAddNoteDialog by remember { mutableStateOf(false) }

  val activeChores = remember(chores, choreFilter, activePersonId, todayDate) {
    chores.filter { !it.isDeleted }.filter { c ->
      when (choreFilter) {
        1 -> activePersonId.isBlank() || c.assignedMemberId == activePersonId || activePersonId in c.effectiveAssignedMemberIds
        2 -> c.status != ChoreStatus.COMPLETED && c.dueDateString < todayDate
        else -> true
      }
    }.take(5)
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Chore List Card
    val isDark = LocalIsDarkTheme.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = "Chore List",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
        TextButton(
          onClick = onOpenChores,
          modifier = Modifier.minimumInteractiveComponentSize()
        ) { Text("+ Add Chore", fontWeight = FontWeight.SemiBold) }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("All", "Mine", "Overdue").forEachIndexed { idx, label ->
          FilterChip(
            selected = choreFilter == idx,
            onClick = { choreFilter = idx },
            colors = FilterChipDefaults.filterChipColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.75f else 0.55f),
              labelColor = MaterialTheme.colorScheme.onSurface,
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            label = {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (choreFilter == idx) FontWeight.Bold else FontWeight.Medium
              )
            }
          )
        }
      }
      Spacer(modifier = Modifier.height(6.dp))
      if (activeChores.isEmpty()) {
        Text(
          text = "No chores matching this filter.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          activeChores.forEach { chore ->
            val isDone = chore.status == ChoreStatus.COMPLETED
            val isOverdue = !isDone && chore.dueDateString < todayDate
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onCompleteChore(chore) }
                .padding(horizontal = 4.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (isDone) "Done" else "Complete chore",
                tint = if (isDone) (if (isDark) Color(0xFF5EE8B5) else Color(0xFF10B981)) else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = chore.title,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                  color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                  textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "${chore.assigneesDisplayLabel.ifBlank { "Anyone" }} • ${chore.dueDateString}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              if (chore.effectiveAssignedMemberNames.isNotEmpty()) {
                MemberAvatarStack(
                  names = chore.effectiveAssignedMemberNames,
                  members = members,
                  avatarSize = 22.dp
                )
              }
              SemanticStatusPill(
                text = when {
                  isDone -> "Done"
                  isOverdue -> "Overdue"
                  else -> "Today"
                },
                tone = when {
                  isDone -> StatusPillTone.SUCCESS
                  isOverdue -> StatusPillTone.DANGER
                  else -> StatusPillTone.INFO
                }
              )
            }
          }
        }
      }
    }

    // Household Notes Card (Real synced Room + Firestore)
    GlassCard(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.AutoMirrored.Filled.StickyNote2, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
          Text(
            text = "Household Notes",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
        }
        TextButton(
          onClick = { showAddNoteDialog = true },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("dash_add_note_btn")
        ) {
          Text("+ Add Note", fontWeight = FontWeight.SemiBold)
        }
      }
      if (notes.isEmpty()) {
        Text(
          text = "Pin quick reminders for the whole household (repair visits, deliveries, school notes).",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          notes.take(5).forEach { note ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.58f else 0.45f))
                .border(
                  1.dp,
                  MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.35f),
                  RoundedCornerShape(12.dp)
                )
                .clickable { onToggleNoteComplete(note) }
                .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Checkbox(checked = note.completed, onCheckedChange = { onToggleNoteComplete(note) })
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = note.title,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = if (note.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                  textDecoration = if (note.completed) TextDecoration.LineThrough else TextDecoration.None,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                if (note.body.isNotBlank() || note.dueLabel.isNotBlank()) {
                  Text(
                    text = listOf(note.dueLabel, note.body).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
              IconButton(
                onClick = { onDeleteNote(note.id) },
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(
                  Icons.Filled.DeleteOutline,
                  contentDescription = "Delete note",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }
        }
      }
    }
  }

  if (showAddNoteDialog) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var dueLabel by remember { mutableStateOf("This Week") }

    AdaptiveFormDialog(
      onDismissRequest = { showAddNoteDialog = false },
      title = "Add Household Note",
      footer = {
        AdaptiveDialogActionFooter(
          onCancel = { showAddNoteDialog = false },
          onConfirm = {
            if (title.isNotBlank()) {
              onSaveNote(HouseholdNote(title = title.trim(), body = body.trim(), dueLabel = dueLabel.trim()))
              showAddNoteDialog = false
            }
          },
          confirmLabel = "Save Note",
          confirmEnabled = title.isNotBlank(),
          confirmTestTag = "note_dialog_save"
        )
      }
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Note Title") },
          placeholder = { Text("e.g., Fix Leaky Faucet") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("note_dialog_title")
        )
        OutlinedTextField(
          value = dueLabel,
          onValueChange = { dueLabel = it },
          label = { Text("When / Label") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = body,
          onValueChange = { body = it },
          label = { Text("Details (optional)") },
          modifier = Modifier.fillMaxWidth()
        )
      }
    }
  }
}

@Composable
fun HouseholdDashboardPantryAndActivityPanel(
  inventory: List<InventoryItem>,
  groceryItems: List<GroceryItem>,
  plannedMeals: List<PlannedMeal>,
  recipes: List<Recipe>,
  recentActivities: List<HouseholdActivityEvent>,
  members: List<FamilyMember>,
  onOpenInventory: () -> Unit,
  onOpenShopping: () -> Unit,
  onOpenMeals: () -> Unit,
  isAdmin: Boolean = false,
  isClearingActivityLog: Boolean = false,
  onClearActivityLog: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val lowItems = inventory.filter { it.needsRestock }
  val totalInv = inventory.size.coerceAtLeast(1)
  val stockedRatio = ((inventory.size - lowItems.size).toFloat() / totalInv.toFloat()).coerceIn(0f, 1f)

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Pantry Inventory Health + Quick Reorder
    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenInventory) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = "Pantry Inventory",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
        TextButton(
          onClick = onOpenShopping,
          modifier = Modifier.minimumInteractiveComponentSize()
        ) { Text("+ Restock", fontWeight = FontWeight.SemiBold) }
      }
      LinearProgressIndicator(
        progress = { stockedRatio },
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "${inventory.size - lowItems.size} stocked • ${lowItems.size} running low • ${groceryItems.count { !it.isPurchased }} on shopping list",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      if (lowItems.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(lowItems.take(5), key = { it.id }) { item ->
            SemanticStatusPill(
              text = "${item.name} (${com.example.familyos.domain.UnitConverter.formatQuantity(item.quantity)} ${item.unit})",
              tone = if (item.isOutOfStock) StatusPillTone.DANGER else StatusPillTone.WARNING
            )
          }
        }
      }
    }

    // Collapsible Recent Activity Feed (collapsed by default)
    CollapsibleRecentActivitySection(
      activities = recentActivities,
      title = "Recent Activity",
      members = members,
      isAdmin = isAdmin,
      isClearingLog = isClearingActivityLog,
      maxVisibleItems = 6,
      initiallyExpanded = false,
      onClearLog = onClearActivityLog,
      headerTestTag = "dashboard_recent_activity_toggle",
      clearButtonTestTag = "btn_dashboard_clear_activity_log"
    )
  }
}

@Composable
fun HouseholdRelationshipsOverviewCard(
  upcomingDates: List<com.example.familyos.domain.UpcomingRelationshipDate>,
  overdueCheckIns: List<com.example.familyos.domain.OverdueCheckInAlert>,
  onOpenRelationships: () -> Unit,
  onQuickCheckIn: (targetId: String, displayName: String, isExternal: Boolean) -> Unit,
  currencySymbol: String = "$",
  onOpenCareComposer: (com.example.familyos.domain.UpcomingRelationshipDate, com.example.familyos.model.CareChannel) -> Unit = { _, _ -> onOpenRelationships() },
  onOpenGiftSheet: (com.example.familyos.domain.UpcomingRelationshipDate) -> Unit = { _ -> onOpenRelationships() },
  onOpenOverdueCare: (com.example.familyos.domain.OverdueCheckInAlert) -> Unit = { _ -> onOpenRelationships() },
  modifier: Modifier = Modifier
) {
  if (upcomingDates.isEmpty() && overdueCheckIns.isEmpty()) return

  GlassCard(
    modifier = modifier
      .fillMaxWidth()
      .testTag("overview_relationships_card"),
    onClick = onOpenRelationships
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Upcoming Care & Gift Moments",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
        Text(
          text = "${upcomingDates.size} upcoming • ${overdueCheckIns.size} overdue check-in${if (overdueCheckIns.size == 1) "" else "s"}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      TextButton(
        onClick = onOpenRelationships,
        modifier = Modifier.minimumInteractiveComponentSize()
      ) {
        Text("Open Hub", fontWeight = FontWeight.SemiBold)
      }
    }

    if (overdueCheckIns.isNotEmpty()) {
      Spacer(modifier = Modifier.height(8.dp))
      val topOverdue = overdueCheckIns.first()
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Reconnect with ${topOverdue.displayName}",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "${topOverdue.daysSinceLastContact} days since last check-in",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          IconButton(
            onClick = { onOpenOverdueCare(topOverdue) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("overview_overdue_care_btn")
          ) {
            Icon(Icons.Filled.Forum, contentDescription = "Reach out to ${topOverdue.displayName}")
          }
          FilledTonalButton(
            onClick = {
              onQuickCheckIn(topOverdue.targetId, topOverdue.displayName, topOverdue.isExternalContact)
            },
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Text("Check In")
          }
        }
      }
    }

    if (upcomingDates.isNotEmpty()) {
      Spacer(modifier = Modifier.height(8.dp))
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        upcomingDates.take(3).forEach { item ->
          val whenText = when (item.daysUntil) {
            0 -> "Today"
            1 -> "Tomorrow"
            else -> "in ${item.daysUntil}d"
          }
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = item.nextOccurrenceDateString,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                SemanticStatusPill(
                  text = whenText,
                  tone = if (item.daysUntil <= 7) StatusPillTone.WARNING else StatusPillTone.VIOLET
                )
              }
              LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val quickChannels = listOf(
                  com.example.familyos.model.CareChannel.WHATSAPP,
                  com.example.familyos.model.CareChannel.EMAIL,
                  com.example.familyos.model.CareChannel.INSTAGRAM,
                  com.example.familyos.model.CareChannel.CALL
                )
                items(quickChannels, key = { "ov_${item.id}_${it.name}" }) { ch ->
                  AssistChip(
                    onClick = { onOpenCareComposer(item, ch) },
                    label = { Text(ch.shortLabel) },
                    leadingIcon = {
                      Icon(
                        imageVector = when (ch) {
                          com.example.familyos.model.CareChannel.EMAIL -> Icons.Filled.Email
                          com.example.familyos.model.CareChannel.CALL -> Icons.Filled.Call
                          com.example.familyos.model.CareChannel.INSTAGRAM -> Icons.Filled.Share
                          else -> Icons.Filled.Forum
                        },
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                      )
                    },
                    modifier = Modifier.testTag("overview_care_${ch.name.lowercase()}_${item.id}")
                  )
                }
                if (item.includeGift) {
                  item(key = "ov_${item.id}_gift") {
                    val giftText = if (item.perGiftAmountCents > 0) {
                      "Gift ${com.example.familyos.domain.CareOutreachHelper.formatGiftAmount(item.perGiftAmountCents, currencySymbol)}"
                    } else {
                      "Gift"
                    }
                    AssistChip(
                      onClick = { onOpenGiftSheet(item) },
                      label = { Text(giftText, fontWeight = FontWeight.SemiBold) },
                      leadingIcon = {
                        Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                      },
                      modifier = Modifier.testTag("overview_gift_${item.id}")
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

