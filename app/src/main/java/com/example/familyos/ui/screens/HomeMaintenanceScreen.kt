package com.example.familyos.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.MaintenanceHealthStatus
import com.example.familyos.model.MaintenanceScheduleType
import com.example.familyos.model.MaintenanceServiceLog
import com.example.familyos.model.MaintenanceSystemCategory
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.ui.components.AdaptiveFormDialog
import com.example.familyos.ui.components.DashboardReminderBanner
import com.example.familyos.ui.components.DonutCategoryChart
import com.example.familyos.ui.components.DonutChartSlice
import com.example.familyos.ui.components.GlassCard
import com.example.familyos.ui.components.MemberAvatarStack
import com.example.familyos.ui.components.SemanticStatusPill
import com.example.familyos.ui.components.StatusPillTone
import com.example.familyos.ui.components.WeekDotCalendarStrip
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeMaintenanceScreen(
  tasks: List<MaintenanceTask>,
  serviceLogs: List<MaintenanceServiceLog>,
  members: List<FamilyMember>,
  currencySymbol: String,
  onSaveTask: (MaintenanceTask) -> Unit,
  onToggleTaskComplete: (MaintenanceTask) -> Unit,
  onDeleteTask: (String) -> Unit,
  onSaveServiceLog: (MaintenanceServiceLog) -> Unit,
  onDeleteServiceLog: (String) -> Unit,
  onOpenShopping: () -> Unit,
  onBack: () -> Unit,
  onQuickPrint: (() -> Unit)? = null
) {
  BackHandler(onBack = onBack)

  val todayIso = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
  var selectedTab by remember { mutableIntStateOf(0) } // 0=All, 1=Weekly, 2=Seasonal, 3=History, 4=Workers & Mechanics
  var selectedDate by remember { mutableStateOf(todayIso) }
  var showAddTaskDialog by remember { mutableStateOf(false) }
  var showLogServiceDialog by remember { mutableStateOf(false) }
  var editingWorkerLog by remember { mutableStateOf<MaintenanceServiceLog?>(null) }
  var defaultExternalWorkerMode by remember { mutableStateOf(true) }
  var showReportsDialog by remember { mutableStateOf(false) }
  var workerStatusFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Pending Callback, 2=Unresolved, 3=Solved, 4=Routine Check, 5=Repair

  val openTasks = remember(tasks) { tasks.filter { it.status != MaintenanceTaskStatus.COMPLETED } }
  val completedTasks = remember(tasks) { tasks.filter { it.status == MaintenanceTaskStatus.COMPLETED } }

  val workerVisits = remember(serviceLogs) {
    serviceLogs.filter {
      it.isExternalWorkerVisit || it.workerName.isNotBlank() || it.companyName.isNotBlank()
    }
  }
  val pendingCallbackVisits = remember(workerVisits) {
    workerVisits.filter { it.promisedCallbackDateString.isNotBlank() }
  }
  val unresolvedWorkerVisits = remember(workerVisits) {
    workerVisits.filter { !it.isProblemSolved }
  }
  val filteredWorkerVisits = remember(workerVisits, workerStatusFilter) {
    when (workerStatusFilter) {
      1 -> workerVisits.filter { it.promisedCallbackDateString.isNotBlank() }
      2 -> workerVisits.filter { !it.isProblemSolved }
      3 -> workerVisits.filter { it.isProblemSolved }
      4 -> workerVisits.filter { it.visitType.equals("Routine Check", ignoreCase = true) }
      5 -> workerVisits.filter { it.visitType.equals("Repair", ignoreCase = true) }
      else -> workerVisits
    }
  }

  val filteredTasks = remember(tasks, selectedTab, selectedDate) {
    when (selectedTab) {
      1 -> tasks.filter { it.dueDateString == selectedDate || it.scheduleType == MaintenanceScheduleType.WEEKLY || it.scheduleType == MaintenanceScheduleType.TODAY }
      2 -> tasks.filter { it.scheduleType == MaintenanceScheduleType.SEASONAL }
      3 -> tasks.filter { it.status == MaintenanceTaskStatus.COMPLETED }
      else -> tasks
    }
  }

  val todaysTasks = remember(filteredTasks, todayIso) {
    filteredTasks.filter {
      it.scheduleType == MaintenanceScheduleType.TODAY || it.dueDateString == todayIso
    }
  }
  val overdueTasks = remember(filteredTasks, todayIso) {
    filteredTasks.filter {
      it.status != MaintenanceTaskStatus.COMPLETED &&
        (it.status == MaintenanceTaskStatus.OVERDUE || it.dueDateString < todayIso)
    }
  }
  val upcomingTasks = remember(filteredTasks, todayIso) {
    filteredTasks.filter {
      it.status != MaintenanceTaskStatus.COMPLETED &&
        it.dueDateString > todayIso &&
        it.scheduleType != MaintenanceScheduleType.TODAY
    }.sortedBy { it.dueDateString }
  }

  val nextDueTask = remember(openTasks) {
    openTasks.sortedBy { it.dueDateString }.firstOrNull()
  }

  val totalAnnualSpendCents = remember(serviceLogs) { serviceLogs.sumOf { it.costCents } }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("home_maintenance_screen"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Header Row
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("maintenance_back_btn")
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to dashboard")
          }
          Column {
            Text(
              text = "Home Maintenance Tracker",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Manage upkeep, external workers & mechanic visits",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        if (onQuickPrint != null) {
          IconButton(
            onClick = onQuickPrint,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("maintenance_print_button")
          ) {
            Icon(
              imageVector = Icons.Filled.Print,
              contentDescription = "Print home maintenance checklist",
              tint = MaterialTheme.colorScheme.primary
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilledTonalButton(
          onClick = onOpenShopping,
          modifier = Modifier.weight(1f).testTag("maintenance_shopping_btn")
        ) {
          Icon(Icons.Filled.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Shopping", maxLines = 1)
        }
        OutlinedButton(
          onClick = {
            editingWorkerLog = null
            defaultExternalWorkerMode = true
            showLogServiceDialog = true
          },
          modifier = Modifier.weight(1.2f).testTag("maintenance_log_service_btn")
        ) {
          Icon(Icons.Filled.Engineering, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Log Worker", maxLines = 1)
        }
        Button(
          onClick = { showAddTaskDialog = true },
          modifier = Modifier.weight(1f).testTag("maintenance_add_task_btn")
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Add Task", maxLines = 1)
        }
      }
    }

    // Reminder Banner
    item {
      val firstCallback = pendingCallbackVisits.firstOrNull()
      val bannerText = when {
        firstCallback != null -> {
          val who = firstCallback.workerName.ifBlank { firstCallback.companyName.ifBlank { "Technician" } }
          val companyPart = if (firstCallback.companyName.isNotBlank() && firstCallback.workerName.isNotBlank()) {
            " (${firstCallback.companyName})"
          } else ""
          "Callback Alert: $who$companyPart promised to return ${formatShortDate(firstCallback.promisedCallbackDateString)}"
        }
        nextDueTask != null -> {
          "Dashboard Reminder: ${nextDueTask.title} due ${formatShortDate(nextDueTask.dueDateString)}"
        }
        else -> {
          "All home systems and worker visits are up to date — no pending alerts."
        }
      }
      DashboardReminderBanner(
        text = bannerText,
        onClick = { showReportsDialog = true }
      )
    }

    // Filter Tabs
    item {
      val tabs = listOf(
        "All Tasks",
        "Weekly View",
        "Seasonal Tasks",
        "History (${completedTasks.size})",
        "Workers & Mechanics (${workerVisits.size})"
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(tabs.indices.toList()) { idx ->
          FilterChip(
            selected = selectedTab == idx,
            onClick = { selectedTab = idx },
            label = { Text(tabs[idx]) },
            modifier = Modifier.testTag("maintenance_tab_$idx")
          )
        }
      }
    }

    // Weekly Dot Calendar Strip
    item {
      WeekDotCalendarStrip(
        selectedDate = selectedDate,
        onSelectDate = { selectedDate = it },
        dotProvider = { iso ->
          val taskColors = tasks.filter { it.dueDateString == iso }.map { Color(it.systemCategory.colorHex) }
          val callbackColors = workerVisits.filter { it.promisedCallbackDateString == iso || it.serviceDateString == iso }
            .map { Color(it.systemCategory.colorHex) }
          (taskColors + callbackColors).take(4)
        }
      )
    }

    // Dedicated Worker & Mechanic Visits Section (shown in "All Tasks" and "Workers & Mechanics" tab)
    if (selectedTab == 0 || selectedTab == 4) {
      item {
        WorkerAndMechanicVisitsSection(
          workerVisits = workerVisits,
          filteredVisits = filteredWorkerVisits,
          pendingCallbackVisits = pendingCallbackVisits,
          unresolvedVisits = unresolvedWorkerVisits,
          selectedFilterIndex = workerStatusFilter,
          onSelectFilter = { workerStatusFilter = it },
          todayIso = todayIso,
          currencySymbol = currencySymbol,
          onLogNewWorkerVisit = {
            editingWorkerLog = null
            defaultExternalWorkerMode = true
            showLogServiceDialog = true
          },
          onEditVisit = { log ->
            editingWorkerLog = log
            defaultExternalWorkerMode = log.isExternalWorkerVisit
            showLogServiceDialog = true
          },
          onToggleSolved = { log ->
            val nowSolved = !log.isProblemSolved
            onSaveServiceLog(
              log.copy(
                isProblemSolved = nowSolved,
                healthStatus = if (nowSolved) MaintenanceHealthStatus.GOOD else MaintenanceHealthStatus.NEEDS_ATTENTION
              )
            )
          },
          onClearCallback = { log ->
            onSaveServiceLog(
              log.copy(
                promisedCallbackDateString = "",
                isProblemSolved = true,
                healthStatus = MaintenanceHealthStatus.GOOD
              )
            )
          },
          onDeleteVisit = onDeleteServiceLog
        )
      }
    }

    if (selectedTab != 3 && selectedTab != 4) {
      // Today's Tasks Card
      item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Today's Tasks",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            TextButton(onClick = { showAddTaskDialog = true }) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Add Task")
            }
          }
          val displayToday = if (todaysTasks.isNotEmpty()) todaysTasks else openTasks.take(4)
          if (displayToday.isEmpty()) {
            Text(
              text = "No maintenance tasks scheduled for today.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(vertical = 8.dp)
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              displayToday.forEach { task ->
                MaintenanceTaskRow(
                  task = task,
                  members = members,
                  onToggle = { onToggleTaskComplete(task) },
                  onDelete = { onDeleteTask(task.id) }
                )
              }
            }
          }
        }
      }

      // Upcoming Tasks Card
      item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Upcoming Tasks",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            SemanticStatusPill(
              text = "${upcomingTasks.size} scheduled",
              tone = StatusPillTone.INFO
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          if (upcomingTasks.isEmpty()) {
            Text(
              text = "No upcoming seasonal or scheduled tasks.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              upcomingTasks.take(6).forEach { task ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onToggleTaskComplete(task) }
                    .padding(vertical = 4.dp),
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
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(task.systemCategory.colorHex))
                    )
                    Column {
                      Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      Text(
                        text = "${task.scheduleType.displayName} • ${task.systemCategory.shortLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  }
                  Text(
                    text = formatShortDate(task.dueDateString),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                  )
                }
              }
            }
          }
        }
      }

      // Overdue Tasks
      if (overdueTasks.isNotEmpty()) {
        item {
          GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                  Icons.Filled.WarningAmber,
                  contentDescription = null,
                  tint = Color(0xFFD9304F),
                  modifier = Modifier.size(18.dp)
                )
                Text(
                  text = "Overdue Tasks",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold
                )
              }
              SemanticStatusPill(text = "${overdueTasks.size} attention", tone = StatusPillTone.DANGER)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              overdueTasks.forEach { task ->
                MaintenanceTaskRow(
                  task = task,
                  members = members,
                  onToggle = { onToggleTaskComplete(task) },
                  onDelete = { onDeleteTask(task.id) }
                )
              }
            }
          }
        }
      }
    } else if (selectedTab == 3) {
      // Completed History Tab
      item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "Completed Maintenance History",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(8.dp))
          if (completedTasks.isEmpty()) {
            Text(
              text = "Check off any maintenance task to record it here.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              completedTasks.forEach { task ->
                MaintenanceTaskRow(
                  task = task,
                  members = members,
                  onToggle = { onToggleTaskComplete(task) },
                  onDelete = { onDeleteTask(task.id) }
                )
              }
            }
          }
        }
      }
    }

    // System Health Cards (HVAC / Due Soon)
    item {
      val latestHvac = serviceLogs.firstOrNull { it.systemCategory == MaintenanceSystemCategory.HVAC }
      val nextDue = overdueTasks.firstOrNull() ?: openTasks.firstOrNull()
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        GlassCard(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(13.dp),
          onClick = {
            editingWorkerLog = null
            defaultExternalWorkerMode = true
            showLogServiceDialog = true
          }
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
              Icons.Filled.HomeRepairService,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
              Text("HVAC", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text(
                text = latestHvac?.let { "Serviced ${formatShortDate(it.serviceDateString)}" } ?: "Not logged yet",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          SemanticStatusPill(
            text = latestHvac?.healthStatus?.displayName ?: "Good",
            tone = if (latestHvac?.healthStatus == MaintenanceHealthStatus.NEEDS_ATTENTION) StatusPillTone.DANGER else StatusPillTone.SUCCESS,
            leadingIcon = Icons.Filled.Verified
          )
        }

        GlassCard(
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(13.dp),
          onClick = { showReportsDialog = true }
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
              Icons.Filled.Assessment,
              contentDescription = null,
              tint = Color(0xFFD97706),
              modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
              Text("Due Soon", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text(
                text = nextDue?.title ?: "All caught up",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          SemanticStatusPill(
            text = nextDue?.assignedMemberName?.ifBlank { "Household" } ?: "Ready",
            tone = if (overdueTasks.isNotEmpty()) StatusPillTone.WARNING else StatusPillTone.INFO
          )
        }
      }
    }

    // Maintenance Checklist Card
    if (selectedTab != 4) {
      item {
        val checklistTasks = remember(tasks) {
          tasks.filter { it.checklistPinned }.ifEmpty { tasks.take(5) }
        }
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Maintenance Checklist",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            TextButton(onClick = { showAddTaskDialog = true }) {
              Text("+ Add Item")
            }
          }
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            checklistTasks.forEach { task ->
              val checked = task.status == MaintenanceTaskStatus.COMPLETED
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { onToggleTaskComplete(task) }
                  .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Checkbox(
                  checked = checked,
                  onCheckedChange = { onToggleTaskComplete(task) }
                )
                Text(
                  text = task.title,
                  style = MaterialTheme.typography.bodyMedium,
                  textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                  color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.weight(1f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
        }
      }
    }

    // Service & Repairs Log + Maintenance Reports Card
    item {
      GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "All Service & Repairs Log",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          TextButton(
            onClick = { showReportsDialog = true },
            modifier = Modifier.testTag("maintenance_view_reports_btn")
          ) {
            Text("View Reports")
          }
        }
        if (serviceLogs.isEmpty()) {
          Text(
            text = "No service logs yet. Tap Log Worker to track repairs, mechanics, and costs.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp)
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            serviceLogs.forEach { log ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    editingWorkerLog = log
                    defaultExternalWorkerMode = log.isExternalWorkerVisit
                    showLogServiceDialog = true
                  }
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      Box(
                        modifier = Modifier
                          .size(10.dp)
                          .clip(CircleShape)
                          .background(Color(log.systemCategory.colorHex))
                      )
                      Text(
                        text = log.systemCategory.shortLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                      )
                      Text(
                        text = formatShortDate(log.serviceDateString),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                      if (log.isExternalWorkerVisit && log.visitType.isNotBlank()) {
                        SemanticStatusPill(
                          text = log.visitType,
                          tone = if (log.visitType.equals("Routine Check", ignoreCase = true)) StatusPillTone.INFO else StatusPillTone.NEUTRAL
                        )
                      }
                    }
                    val workerSubtitle = buildString {
                      append(log.title)
                      if (log.workerName.isNotBlank() || log.companyName.isNotBlank()) {
                        append(" • ")
                        append(listOf(log.workerName, log.companyName).filter { it.isNotBlank() }.joinToString(" @ "))
                      } else {
                        append(" • ${log.itemCount} items")
                      }
                    }
                    Text(
                      text = workerSubtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                      text = "$currencySymbol${String.format(Locale.US, "%.0f", log.costCents / 100.0)}",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                      onClick = { onDeleteServiceLog(log.id) },
                      modifier = Modifier.size(48.dp)
                    ) {
                      Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Delete log",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                      )
                    }
                  }
                }
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Logged Annual Maintenance Spend",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            text = "$currencySymbol${String.format(Locale.US, "%.2f", totalAnnualSpendCents / 100.0)}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
        }
      }
    }

    item { Spacer(modifier = Modifier.height(72.dp)) }
  }

  if (showAddTaskDialog) {
    AddMaintenanceTaskDialog(
      members = members,
      defaultDate = selectedDate,
      onDismiss = { showAddTaskDialog = false },
      onSave = { task ->
        onSaveTask(task)
        showAddTaskDialog = false
      }
    )
  }

  if (showLogServiceDialog) {
    LogMaintenanceServiceDialog(
      defaultDate = todayIso,
      existingLog = editingWorkerLog,
      defaultIsExternalWorker = defaultExternalWorkerMode,
      onDismiss = {
        showLogServiceDialog = false
        editingWorkerLog = null
      },
      onSave = { log ->
        onSaveServiceLog(log)
        showLogServiceDialog = false
        editingWorkerLog = null
      }
    )
  }

  if (showReportsDialog) {
    MaintenanceReportsDialog(
      tasks = tasks,
      serviceLogs = serviceLogs,
      currencySymbol = currencySymbol,
      onDismiss = { showReportsDialog = false }
    )
  }
}

@Composable
private fun WorkerAndMechanicVisitsSection(
  workerVisits: List<MaintenanceServiceLog>,
  filteredVisits: List<MaintenanceServiceLog>,
  pendingCallbackVisits: List<MaintenanceServiceLog>,
  unresolvedVisits: List<MaintenanceServiceLog>,
  selectedFilterIndex: Int,
  onSelectFilter: (Int) -> Unit,
  todayIso: String,
  currencySymbol: String,
  onLogNewWorkerVisit: () -> Unit,
  onEditVisit: (MaintenanceServiceLog) -> Unit,
  onToggleSolved: (MaintenanceServiceLog) -> Unit,
  onClearCallback: (MaintenanceServiceLog) -> Unit,
  onDeleteVisit: (String) -> Unit
) {
  GlassCard(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("worker_mechanic_visits_section")
  ) {
    // Section Header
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
        Icon(
          Icons.Filled.Engineering,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp)
        )
        Column {
          Text(
            text = "Worker & Mechanic Visits",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "Track technicians, routine checks, repairs & callbacks",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
      FilledTonalButton(
        onClick = onLogNewWorkerVisit,
        modifier = Modifier.testTag("add_worker_visit_btn")
      ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Log Visit")
      }
    }

    // Callback & Unresolved Alert Banner
    if (pendingCallbackVisits.isNotEmpty() || unresolvedVisits.isNotEmpty()) {
      Spacer(modifier = Modifier.height(10.dp))
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF59E0B).copy(alpha = 0.14f),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("worker_callback_alert_banner")
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(
              Icons.Filled.EventRepeat,
              contentDescription = null,
              tint = Color(0xFFD97706),
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = buildString {
                if (pendingCallbackVisits.isNotEmpty()) {
                  append("${pendingCallbackVisits.size} Promised Callback${if (pendingCallbackVisits.size > 1) "s" else ""}")
                }
                if (pendingCallbackVisits.isNotEmpty() && unresolvedVisits.isNotEmpty()) {
                  append(" • ")
                }
                if (unresolvedVisits.isNotEmpty()) {
                  append("${unresolvedVisits.size} Problem${if (unresolvedVisits.size > 1) "s" else ""} Not Solved Yet")
                }
              },
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = Color(0xFFB45309)
            )
          }
          pendingCallbackVisits.take(2).forEach { visit ->
            val who = listOf(visit.workerName, visit.companyName).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { visit.title }
            val isOverdueCallback = visit.promisedCallbackDateString < todayIso
            Text(
              text = "• $who promised to come back on ${formatShortDate(visit.promisedCallbackDateString)}${if (isOverdueCallback) " (Overdue)" else ""} for ${visit.problemReported.ifBlank { visit.title }}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface
            )
          }
        }
      }
    }

    // Status Filter Chips
    Spacer(modifier = Modifier.height(10.dp))
    val filterLabels = listOf(
      "All Visits (${workerVisits.size})",
      "Pending Callback (${pendingCallbackVisits.size})",
      "Not Solved (${unresolvedVisits.size})",
      "Solved (${workerVisits.count { it.isProblemSolved }})",
      "Routine Checks (${workerVisits.count { it.visitType.equals("Routine Check", ignoreCase = true) }})",
      "Repairs (${workerVisits.count { it.visitType.equals("Repair", ignoreCase = true) }})"
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      items(filterLabels.indices.toList()) { idx ->
        FilterChip(
          selected = selectedFilterIndex == idx,
          onClick = { onSelectFilter(idx) },
          label = { Text(filterLabels[idx]) },
          modifier = Modifier.testTag("worker_filter_chip_$idx")
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    if (filteredVisits.isEmpty()) {
      Text(
        text = "No worker or mechanic visits match this filter. Tap 'Log Visit' to record an external technician check or repair.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp)
      )
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        filteredVisits.forEach { visit ->
          WorkerVisitCard(
            visit = visit,
            todayIso = todayIso,
            currencySymbol = currencySymbol,
            onEdit = { onEditVisit(visit) },
            onToggleSolved = { onToggleSolved(visit) },
            onClearCallback = { onClearCallback(visit) },
            onDelete = { onDeleteVisit(visit.id) }
          )
        }
      }
    }
  }
}

@Composable
private fun WorkerVisitCard(
  visit: MaintenanceServiceLog,
  todayIso: String,
  currencySymbol: String,
  onEdit: () -> Unit,
  onToggleSolved: () -> Unit,
  onClearCallback: () -> Unit,
  onDelete: () -> Unit
) {
  val hasCallback = visit.promisedCallbackDateString.isNotBlank()
  val callbackOverdue = hasCallback && visit.promisedCallbackDateString < todayIso
  val isRoutine = visit.visitType.equals("Routine Check", ignoreCase = true)

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("worker_visit_card_${visit.id}")
  ) {
    Column(
      modifier = Modifier.padding(13.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      // Top Row: Worker Name + Company + System Pill + Cost
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(Color(visit.systemCategory.colorHex))
            )
            Text(
              text = visit.workerName.ifBlank { "External Technician" },
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
            if (visit.companyName.isNotBlank()) {
              Text(
                text = "• ${visit.companyName}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
          Text(
            text = "Visited ${formatShortDate(visit.serviceDateString)} • ${visit.systemCategory.displayName}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        if (visit.costCents > 0) {
          Text(
            text = "$currencySymbol${String.format(Locale.US, "%.0f", visit.costCents / 100.0)}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
        }
      }

      // Status Pills Row: Visit Type + Resolution Status + Promised Callback
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        SemanticStatusPill(
          text = visit.visitType.ifBlank { "Repair" },
          tone = if (isRoutine) StatusPillTone.INFO else StatusPillTone.NEUTRAL
        )
        SemanticStatusPill(
          text = if (visit.isProblemSolved) "Problem Solved" else "Not Solved",
          tone = if (visit.isProblemSolved) StatusPillTone.SUCCESS else StatusPillTone.DANGER
        )
        if (hasCallback) {
          SemanticStatusPill(
            text = if (callbackOverdue) {
              "Return Overdue (${formatShortDate(visit.promisedCallbackDateString)})"
            } else {
              "Promised Return: ${formatShortDate(visit.promisedCallbackDateString)}"
            },
            tone = if (callbackOverdue) StatusPillTone.DANGER else StatusPillTone.WARNING
          )
        }
      }

      // What They Checked / Problem Reported
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Checked: ${visit.title}",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold
        )
        if (visit.problemReported.isNotBlank()) {
          Text(
            text = if (isRoutine) "Inspection Scope: ${visit.problemReported}" else "Problem Reported: ${visit.problemReported}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
          )
        }
        if (visit.providerOrNotes.isNotBlank()) {
          Text(
            text = "Outcome / Notes: ${visit.providerOrNotes}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      // Quick Actions Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          TextButton(
            onClick = onToggleSolved,
            modifier = Modifier.testTag("worker_toggle_solved_${visit.id}")
          ) {
            Icon(
              imageVector = if (visit.isProblemSolved) Icons.Filled.WarningAmber else Icons.Filled.CheckCircle,
              contentDescription = null,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(if (visit.isProblemSolved) "Mark Unresolved" else "Mark Solved")
          }
          if (hasCallback) {
            TextButton(
              onClick = onClearCallback,
              modifier = Modifier.testTag("worker_clear_callback_${visit.id}")
            ) {
              Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Returned & Done")
            }
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onEdit,
            modifier = Modifier.size(48.dp).testTag("worker_edit_${visit.id}")
          ) {
            Icon(
              Icons.Filled.Edit,
              contentDescription = "Edit worker visit",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp)
            )
          }
          IconButton(
            onClick = onDelete,
            modifier = Modifier.size(48.dp).testTag("worker_delete_${visit.id}")
          ) {
            Icon(
              Icons.Filled.DeleteOutline,
              contentDescription = "Delete worker visit",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MaintenanceTaskRow(
  task: MaintenanceTask,
  members: List<FamilyMember>,
  onToggle: () -> Unit,
  onDelete: () -> Unit
) {
  val isDone = task.status == MaintenanceTaskStatus.COMPLETED
  val pillTone = when (task.status) {
    MaintenanceTaskStatus.COMPLETED -> StatusPillTone.SUCCESS
    MaintenanceTaskStatus.OVERDUE -> StatusPillTone.DANGER
    MaintenanceTaskStatus.DUE_SOON -> StatusPillTone.WARNING
    MaintenanceTaskStatus.SCHEDULED -> StatusPillTone.INFO
  }
  val pillText = when {
    isDone -> "Done"
    task.status == MaintenanceTaskStatus.OVERDUE -> "Overdue"
    task.status == MaintenanceTaskStatus.DUE_SOON -> "Due Soon"
    else -> task.scheduleType.displayName
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onToggle)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Icon(
        imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
        contentDescription = if (isDone) "Completed" else "Mark complete",
        tint = if (isDone) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(22.dp)
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = task.title,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
          textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "Due ${formatShortDate(task.dueDateString)} • ${task.assignedMemberName.ifBlank { "Household" }}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      if (task.assignedMemberName.isNotBlank()) {
        MemberAvatarStack(
          names = listOf(task.assignedMemberName),
          members = members,
          avatarSize = 22.dp
        )
      }
      SemanticStatusPill(text = pillText, tone = pillTone)
      IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
        Icon(
          Icons.Filled.DeleteOutline,
          contentDescription = "Delete maintenance task",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(16.dp)
        )
      }
    }
  }
}

@Composable
private fun AddMaintenanceTaskDialog(
  members: List<FamilyMember>,
  defaultDate: String,
  onDismiss: () -> Unit,
  onSave: (MaintenanceTask) -> Unit
) {
  var title by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(MaintenanceSystemCategory.HVAC) }
  var schedule by remember { mutableStateOf(MaintenanceScheduleType.SEASONAL) }
  var dueDate by remember { mutableStateOf(defaultDate) }
  var selectedMember by remember { mutableStateOf(members.firstOrNull()) }
  var notes by remember { mutableStateOf("") }

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Add Maintenance Task",
    subtitle = "Schedule upkeep tasks and assign household owners",
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Task",
        onCancel = onDismiss,
        onConfirm = {
          if (title.isNotBlank()) {
            onSave(
              MaintenanceTask(
                title = title.trim(),
                systemCategory = category,
                scheduleType = schedule,
                dueDateString = dueDate.trim().ifBlank { defaultDate },
                status = if (schedule == MaintenanceScheduleType.TODAY) MaintenanceTaskStatus.DUE_SOON else MaintenanceTaskStatus.SCHEDULED,
                assignedMemberId = selectedMember?.id ?: "",
                assignedMemberName = selectedMember?.name ?: "Household",
                notes = notes.trim(),
                checklistPinned = true
              )
            )
          }
        },
        confirmEnabled = title.isNotBlank(),
        confirmTestTag = "maint_dialog_save"
      )
    }
  ) {
    OutlinedTextField(
      value = title,
      onValueChange = { title = it },
      label = { Text("Task Title") },
      placeholder = { Text("e.g., Replace HVAC Filter") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("maint_dialog_title")
    )
    Text("System Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      items(MaintenanceSystemCategory.entries) { cat ->
        FilterChip(
          selected = category == cat,
          onClick = { category = cat },
          label = { Text(cat.shortLabel) }
        )
      }
    }
    Text("Schedule", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      items(MaintenanceScheduleType.entries) { sched ->
        FilterChip(
          selected = schedule == sched,
          onClick = { schedule = sched },
          label = { Text(sched.displayName) }
        )
      }
    }
    OutlinedTextField(
      value = dueDate,
      onValueChange = { dueDate = it },
      label = { Text("Due Date (YYYY-MM-DD)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )
    if (members.isNotEmpty()) {
      Text("Assign To", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(members) { m ->
          FilterChip(
            selected = selectedMember?.id == m.id,
            onClick = { selectedMember = m },
            label = { Text(m.name) }
          )
        }
      }
    }
    OutlinedTextField(
      value = notes,
      onValueChange = { notes = it },
      label = { Text("Notes (optional)") },
      modifier = Modifier.fillMaxWidth()
    )
  }
}

@Composable
private fun LogMaintenanceServiceDialog(
  defaultDate: String,
  existingLog: MaintenanceServiceLog? = null,
  defaultIsExternalWorker: Boolean = true,
  onDismiss: () -> Unit,
  onSave: (MaintenanceServiceLog) -> Unit
) {
  var isExternalWorkerVisit by remember(existingLog) {
    mutableStateOf(existingLog?.isExternalWorkerVisit ?: defaultIsExternalWorker)
  }
  var visitType by remember(existingLog) {
    mutableStateOf(existingLog?.visitType?.ifBlank { "Repair" } ?: "Repair")
  }
  var workerName by remember(existingLog) {
    mutableStateOf(existingLog?.workerName ?: "")
  }
  var companyName by remember(existingLog) {
    mutableStateOf(existingLog?.companyName ?: "")
  }
  var title by remember(existingLog) {
    mutableStateOf(existingLog?.title ?: "")
  }
  var problemReported by remember(existingLog) {
    mutableStateOf(existingLog?.problemReported ?: "")
  }
  var category by remember(existingLog) {
    mutableStateOf(existingLog?.systemCategory ?: MaintenanceSystemCategory.HVAC)
  }
  var date by remember(existingLog) {
    mutableStateOf(existingLog?.serviceDateString ?: defaultDate)
  }
  var isProblemSolved by remember(existingLog) {
    mutableStateOf(existingLog?.isProblemSolved ?: true)
  }
  var promisedToComeBack by remember(existingLog) {
    mutableStateOf(existingLog?.promisedCallbackDateString?.isNotBlank() == true)
  }
  var promisedCallbackDate by remember(existingLog) {
    mutableStateOf(
      existingLog?.promisedCallbackDateString?.ifBlank {
        runCatching { LocalDate.parse(defaultDate).plusDays(3).format(DateTimeFormatter.ISO_LOCAL_DATE) }
          .getOrDefault(defaultDate)
      } ?: runCatching { LocalDate.parse(defaultDate).plusDays(3).format(DateTimeFormatter.ISO_LOCAL_DATE) }
        .getOrDefault(defaultDate)
    )
  }
  var costDollars by remember(existingLog) {
    mutableStateOf(
      existingLog?.costCents?.let { if (it > 0) String.format(Locale.US, "%.0f", it / 100.0) else "" } ?: ""
    )
  }
  var itemCount by remember(existingLog) {
    mutableStateOf((existingLog?.itemCount ?: 1).toString())
  }
  var providerOrNotes by remember(existingLog) {
    mutableStateOf(existingLog?.providerOrNotes ?: "")
  }

  val canSave = title.isNotBlank() || problemReported.isNotBlank() || workerName.isNotBlank()

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existingLog != null) "Update Worker / Service Visit" else "Log Worker & Mechanic Visit",
    subtitle = "Track service visits, technician details, costs & callback dates",
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = if (existingLog != null) "Update Visit" else "Save Visit",
        onCancel = onDismiss,
        onConfirm = {
          if (canSave) {
            val cents = ((costDollars.toDoubleOrNull() ?: 0.0) * 100.0).toInt()
            val resolvedTitle = title.trim().ifBlank {
              problemReported.trim().ifBlank {
                "${category.shortLabel} ${visitType.ifBlank { "Visit" }}"
              }
            }
            val callbackIso = if (isExternalWorkerVisit && promisedToComeBack) {
              promisedCallbackDate.trim()
            } else {
              ""
            }
            onSave(
              MaintenanceServiceLog(
                id = existingLog?.id ?: "mlog_${System.currentTimeMillis()}",
                taskId = existingLog?.taskId ?: "",
                systemCategory = category,
                title = resolvedTitle,
                serviceDateString = date.trim().ifBlank { defaultDate },
                itemCount = itemCount.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                costCents = cents,
                providerOrNotes = providerOrNotes.trim(),
                healthStatus = if (!isProblemSolved) {
                  MaintenanceHealthStatus.NEEDS_ATTENTION
                } else if (callbackIso.isNotBlank()) {
                  MaintenanceHealthStatus.DUE_SOON
                } else {
                  MaintenanceHealthStatus.GOOD
                },
                performedByMemberName = existingLog?.performedByMemberName ?: "",
                isExternalWorkerVisit = isExternalWorkerVisit,
                workerName = if (isExternalWorkerVisit) workerName.trim() else "",
                companyName = if (isExternalWorkerVisit) companyName.trim() else "",
                visitType = if (isExternalWorkerVisit) visitType else "Repair",
                problemReported = if (isExternalWorkerVisit) problemReported.trim() else "",
                isProblemSolved = if (isExternalWorkerVisit) isProblemSolved else true,
                promisedCallbackDateString = callbackIso
              )
            )
          }
        },
        confirmEnabled = canSave,
        confirmTestTag = "maint_log_save_btn"
      )
    }
  ) {
    // External Worker toggle
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "External Worker / Mechanic Visit",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold
        )
        Text(
          text = "Record company, technician, resolution & callback promise",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Switch(
        checked = isExternalWorkerVisit,
        onCheckedChange = { isExternalWorkerVisit = it },
        modifier = Modifier.testTag("maint_log_external_switch")
      )
    }

    if (isExternalWorkerVisit) {
      Text(
        text = "Visit Type",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Repair", "Routine Check").forEach { typeOption ->
          FilterChip(
            selected = visitType.equals(typeOption, ignoreCase = true),
            onClick = { visitType = typeOption },
            label = { Text(typeOption) },
            modifier = Modifier.testTag("maint_visit_type_${typeOption.lowercase(Locale.US).replace(' ', '_')}")
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = workerName,
          onValueChange = { workerName = it },
          label = { Text("Worker / Mechanic") },
          placeholder = { Text("e.g., Devon Brooks") },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("maint_worker_name_input")
        )
        OutlinedTextField(
          value = companyName,
          onValueChange = { companyName = it },
          label = { Text("Company") },
          placeholder = { Text("e.g., Metro Plumbing") },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("maint_company_name_input")
        )
      }
    }

    Text(
      text = "System Checked",
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      items(MaintenanceSystemCategory.entries) { cat ->
        FilterChip(
          selected = category == cat,
          onClick = { category = cat },
          label = { Text(cat.shortLabel) }
        )
      }
    }

    OutlinedTextField(
      value = title,
      onValueChange = { title = it },
      label = { Text("What They Checked / Service Title") },
      placeholder = { Text("e.g., Water Heater Pressure Valve") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("maint_log_title")
    )

    if (isExternalWorkerVisit) {
      OutlinedTextField(
        value = problemReported,
        onValueChange = { problemReported = it },
        label = {
          Text(
            if (visitType.equals("Routine Check", ignoreCase = true)) {
              "Routine Inspection Scope"
            } else {
              "Problem Reported"
            }
          )
        },
        placeholder = {
          Text(
            if (visitType.equals("Routine Check", ignoreCase = true)) {
              "e.g., Seasonal coil & pressure check"
            } else {
              "e.g., Valve dripping after heating cycle"
            }
          )
        },
        modifier = Modifier.fillMaxWidth().testTag("maint_problem_reported_input")
      )
    }

    OutlinedTextField(
      value = date,
      onValueChange = { date = it },
      label = { Text("Visit Date (YYYY-MM-DD)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("maint_visit_date_input")
    )

    if (isExternalWorkerVisit) {
      Text(
        text = "Was the Problem Solved?",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = isProblemSolved,
          onClick = { isProblemSolved = true },
          label = { Text("Yes, Solved") },
          modifier = Modifier.testTag("maint_problem_solved_yes")
        )
        FilterChip(
          selected = !isProblemSolved,
          onClick = {
            isProblemSolved = false
            promisedToComeBack = true
          },
          label = { Text("Not Solved Yet") },
          modifier = Modifier.testTag("maint_problem_solved_no")
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Promised to Come Back?",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
          )
          Text(
            text = "Set an expected follow-up return date",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Switch(
          checked = promisedToComeBack,
          onCheckedChange = { promisedToComeBack = it },
          modifier = Modifier.testTag("maint_promised_callback_switch")
        )
      }

      if (promisedToComeBack) {
        OutlinedTextField(
          value = promisedCallbackDate,
          onValueChange = { promisedCallbackDate = it },
          label = { Text("Promised Return Date (YYYY-MM-DD)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("maint_callback_date_input")
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf("In 2 Days" to 2L, "In 1 Week" to 7L, "In 2 Weeks" to 14L)) { (label, daysToAdd) ->
            FilterChip(
              selected = false,
              onClick = {
                promisedCallbackDate = runCatching {
                  LocalDate.parse(defaultDate).plusDays(daysToAdd).format(DateTimeFormatter.ISO_LOCAL_DATE)
                }.getOrDefault(defaultDate)
              },
              label = { Text(label) }
            )
          }
        }
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = costDollars,
        onValueChange = { costDollars = it.filter { c -> c.isDigit() || c == '.' } },
        label = { Text("Cost") },
        placeholder = { Text("130") },
        singleLine = true,
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = itemCount,
        onValueChange = { itemCount = it.filter { c -> c.isDigit() } },
        label = { Text("Items") },
        singleLine = true,
        modifier = Modifier.weight(0.7f)
      )
    }

    OutlinedTextField(
      value = providerOrNotes,
      onValueChange = { providerOrNotes = it },
      label = { Text("Work Performed / Follow-Up Notes") },
      placeholder = { Text("e.g., Ordered replacement part, temporary seal applied") },
      modifier = Modifier.fillMaxWidth().testTag("maint_notes_input")
    )
  }
}

@Composable
private fun MaintenanceReportsDialog(
  tasks: List<MaintenanceTask>,
  serviceLogs: List<MaintenanceServiceLog>,
  currencySymbol: String,
  onDismiss: () -> Unit
) {
  val completedCount = tasks.count { it.status == MaintenanceTaskStatus.COMPLETED }
  val overdueCount = tasks.count { it.status == MaintenanceTaskStatus.OVERDUE }
  val workerVisitsCount = serviceLogs.count { it.isExternalWorkerVisit }
  val unresolvedVisitsCount = serviceLogs.count { it.isExternalWorkerVisit && !it.isProblemSolved }
  val callbackCount = serviceLogs.count { it.isExternalWorkerVisit && it.promisedCallbackDateString.isNotBlank() }
  val totalSpend = serviceLogs.sumOf { it.costCents } / 100.0
  val spendSlices = remember(serviceLogs) {
    serviceLogs.groupBy { it.systemCategory }.map { (cat, logs) ->
      val sum = logs.sumOf { it.costCents } / 100f
      DonutChartSlice(
        label = cat.shortLabel,
        value = sum.coerceAtLeast(1f),
        color = Color(cat.colorHex),
        detailText = "$currencySymbol${String.format(Locale.US, "%.0f", sum)}"
      )
    }
  }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Maintenance Reports",
    footer = {
      Button(
        onClick = onDismiss,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp)
      ) {
        Text("Done", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
      }
    }
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(
        text = "Annual Summary: $completedCount of ${tasks.size} tasks completed • $overdueCount overdue",
        style = MaterialTheme.typography.bodyMedium
      )
      Text(
        text = "External Workers & Mechanics: $workerVisitsCount visits logged • $unresolvedVisitsCount unresolved • $callbackCount pending callbacks",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      DonutCategoryChart(
        title = "Expense Breakdown by System",
        slices = spendSlices,
        centerLabel = "$currencySymbol${String.format(Locale.US, "%.0f", totalSpend)}",
        centerSublabel = "${serviceLogs.size} logs"
      )
    }
  }
}

private fun formatShortDate(iso: String): String {
  return runCatching {
    LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
  }.getOrDefault(iso)
}
