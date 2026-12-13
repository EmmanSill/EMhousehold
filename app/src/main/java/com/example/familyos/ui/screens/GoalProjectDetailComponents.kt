package com.example.familyos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ViewKanban
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.GoalProjectEngine
import com.example.familyos.model.ChecklistLinkTargetType
import com.example.familyos.model.ChecklistRecurrence
import com.example.familyos.model.GoalProject
import com.example.familyos.model.GoalRollupMetrics
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdGoal
import com.example.familyos.model.ProjectRollupMetrics
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.TaskPriority
import com.example.familyos.model.TaskStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun GoalCircularProgressRing(
  progress: Float,
  ringSize: Dp = 56.dp,
  strokeWidth: Dp = 6.dp,
  accentColor: Color = MaterialTheme.colorScheme.primary
) {
  val trackColor = MaterialTheme.colorScheme.surfaceVariant
  val pct = (progress.coerceIn(0f, 1f) * 100f).toInt()
  Box(contentAlignment = Alignment.Center, modifier = Modifier.size(ringSize)) {
    Canvas(modifier = Modifier.size(ringSize)) {
      val sw = strokeWidth.toPx()
      val pad = sw / 2f
      val arcSize = Size(size.width - sw, size.height - sw)
      drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = Offset(pad, pad),
        size = arcSize,
        style = Stroke(width = sw, cap = StrokeCap.Round)
      )
      drawArc(
        color = accentColor,
        startAngle = -90f,
        sweepAngle = 360f * progress.coerceIn(0f, 1f),
        useCenter = false,
        topLeft = Offset(pad, pad),
        size = arcSize,
        style = Stroke(width = sw, cap = StrokeCap.Round)
      )
    }
    Text(
      "$pct%",
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalDetailPane(
  goal: HouseholdGoal,
  metrics: GoalRollupMetrics,
  childProjects: List<GoalProject>,
  allTasks: List<ProjectTask>,
  checklistsById: Map<String, HouseholdChecklist>,
  currencySymbol: String,
  onBack: (() -> Unit)?,
  onEditGoal: () -> Unit,
  onTogglePin: () -> Unit,
  onToggleMilestone: (String) -> Unit,
  onQuickAddMilestone: (String) -> Unit,
  onOpenProject: (GoalProject) -> Unit,
  onAddProject: () -> Unit,
  onAttachChecklist: () -> Unit,
  onToggleChecklistItem: (checklistId: String, itemId: String) -> Unit,
  onPrintGoal: () -> Unit,
  onPrintGoalAndChecklistPacket: (() -> Unit)? = null,
  onOpenChecklistInHub: ((String) -> Unit)? = null,
  onOpenWallPosterForChecklist: ((HouseholdChecklist) -> Unit)? = null,
  coverState: com.example.familyos.model.GoalProjectCoverUiState? = null,
  coverStates: Map<String, com.example.familyos.model.GoalProjectCoverUiState> = emptyMap(),
  onOpenGoalCoverStudio: (() -> Unit)? = null,
  onQuickGenerateGoalCover: (() -> Unit)? = null,
  onOpenProjectCoverStudio: ((GoalProject) -> Unit)? = null,
  onQuickGenerateProjectCover: ((GoalProject) -> Unit)? = null,
  onTapCoverFullscreen: ((String, String, com.example.familyos.model.ResolvedGoalProjectCover) -> Unit)? = null
) {
  var quickMs by remember { mutableStateOf("") }
  val linkedLists = goal.linkedChecklistIds.mapNotNull { checklistsById[it] }
  val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d, yyyy") }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp)
      .testTag("goal_detail_pane"),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Header card with Hero Cover Artwork
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GoalProjectCoverBanner(
          title = goal.title,
          badgeLabel = "Goal • ${goal.category.shortLabel}",
          coverState = coverState,
          height = 196.dp,
          showEmptyCta = true,
          isHeroHeader = true,
          onOpenCoverStudio = onOpenGoalCoverStudio,
          onQuickGenerate = onQuickGenerateGoalCover,
          onTapImageFullscreen = onTapCoverFullscreen?.let { cb ->
            { cov -> cb(goal.title, "${goal.category.displayName} • ${goal.status.displayName}", cov) }
          }
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (onBack != null) {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_goal_detail_back")
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Goals")
            }
          }
          GoalCircularProgressRing(progress = metrics.progressFraction, ringSize = 60.dp)
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(goal.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              if (goal.privateItem) {
                Icon(Icons.Default.Lock, contentDescription = "Private Goal", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.tertiary)
              }
            }
            Text(
              buildString {
                append(goal.category.displayName)
                append(" • ")
                append(goal.status.displayName)
                goal.targetDateEpochDay?.let {
                  append(" • Target ")
                  append(LocalDate.ofEpochDay(it).format(dateFmt))
                }
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          IconButton(onClick = onTogglePin, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(
              Icons.Default.PushPin,
              contentDescription = if (goal.pinned) "Unpin Goal" else "Pin Goal",
              tint = if (goal.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        if (goal.description.isNotBlank()) {
          Text(goal.description, style = MaterialTheme.typography.bodyMedium)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          FilledTonalButton(
            onClick = onAddProject,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_goal_add_project")
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add Project")
          }
          OutlinedButton(
            onClick = onAttachChecklist,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_goal_attach_checklist")
          ) {
            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Link Habit / Checklist")
          }
          OutlinedButton(onClick = onEditGoal, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Edit")
          }
          OutlinedButton(onClick = onPrintGoal, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Print Roadmap")
          }
          if (onPrintGoalAndChecklistPacket != null) {
            OutlinedButton(
              onClick = onPrintGoalAndChecklistPacket,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("btn_goal_print_packet")
            ) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Print Goal + Checklists Packet")
            }
          }
        }
        if (metrics.totalBudgetAllocated > 0.0 || metrics.totalBudgetSpent > 0.0) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                Text("Rolled-Up Budget", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
              }
              Text(
                "$currencySymbol${"%.0f".format(metrics.totalBudgetSpent)} / $currencySymbol${"%.0f".format(metrics.totalBudgetAllocated)}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (metrics.totalBudgetAllocated > 0.0 && metrics.totalBudgetSpent > metrics.totalBudgetAllocated) {
                  MaterialTheme.colorScheme.error
                } else MaterialTheme.colorScheme.primary
              )
            }
          }
        }
      }
    }

    // Milestones section
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(
              "Milestones (${metrics.completedMilestonesCount}/${metrics.totalMilestonesCount})",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
          }
        }
        goal.milestones.forEach { ms ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onToggleMilestone(ms.id) }
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = if (ms.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
              contentDescription = if (ms.completed) "Milestone completed" else "Mark milestone done",
              tint = if (ms.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                ms.title,
                style = MaterialTheme.typography.bodyMedium,
                textDecoration = if (ms.completed) TextDecoration.LineThrough else TextDecoration.None
              )
              ms.targetDateEpochDay?.let {
                Text(
                  "Target ${LocalDate.ofEpochDay(it).format(dateFmt)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = quickMs,
            onValueChange = { quickMs = it },
            placeholder = { Text("Quick-add milestone...") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          FilledTonalButton(
            onClick = {
              if (quickMs.isNotBlank()) {
                onQuickAddMilestone(quickMs.trim())
                quickMs = ""
              }
            },
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Icon(Icons.Default.Add, contentDescription = "Add milestone", modifier = Modifier.size(18.dp))
          }
        }
      }
    }

    // Linked Habit & Action Checklists (Live Inline Runner!)
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.Checklist, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
            Text(
              "Connected Habit & Action Checklists (${linkedLists.size})",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
          }
          if (metrics.bestHabitStreak > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
              Icon(Icons.Default.LocalFireDepartment, contentDescription = "Streak", tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
              Text("${metrics.bestHabitStreak}d", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
          }
        }
        if (linkedLists.isEmpty()) {
          Text(
            "Attach recurring habit checklists or prep lists so every check-off advances this goal automatically.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          linkedLists.forEach { chk ->
            InlineLinkedChecklistCard(
              checklist = chk,
              onToggleItem = { itemId -> onToggleChecklistItem(chk.id, itemId) },
              onOpenInChecklistsHub = onOpenChecklistInHub?.let { { it(chk.id) } },
              onOpenWallPoster = onOpenWallPosterForChecklist?.let { { it(chk) } }
            )
          }
        }
      }
    }

    // Child Projects
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Default.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
          Text("Projects (${childProjects.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (childProjects.isEmpty()) {
          Text(
            "Break this goal into actionable projects with tasks, Kanban columns, and budgets.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          childProjects.forEach { proj ->
            val pMetrics = GoalProjectEngine.computeProjectRollup(proj, allTasks, checklistsById)
            val pCoverKey = com.example.familyos.domain.GoalProjectCoverMediaPipeline.targetKeyForProject(proj.id)
            ProjectSummaryRowCard(
              project = proj,
              metrics = pMetrics,
              currencySymbol = currencySymbol,
              coverState = coverStates[pCoverKey],
              showEmptyCoverCta = false,
              onOpenCoverStudio = onOpenProjectCoverStudio?.let { { it(proj) } },
              onQuickGenerateCover = onQuickGenerateProjectCover?.let { { it(proj) } },
              onTapCoverFullscreen = onTapCoverFullscreen?.let { cb ->
                { cov -> cb(proj.title, "Project • ${proj.status.displayName}", cov) }
              },
              onClick = { onOpenProject(proj) }
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectDetailPane(
  project: GoalProject,
  parentGoalTitle: String?,
  metrics: ProjectRollupMetrics,
  tasks: List<ProjectTask>,
  allTasks: List<ProjectTask>,
  checklistsById: Map<String, HouseholdChecklist>,
  currencySymbol: String,
  onBack: () -> Unit,
  onEditProject: () -> Unit,
  onQuickAddTask: (String) -> Unit,
  onAddTaskFull: () -> Unit,
  onEditTask: (ProjectTask) -> Unit,
  onToggleTaskDone: (String) -> Unit,
  onMoveTaskStatus: (String, TaskStatus) -> Unit,
  onToggleTaskSubItem: (taskId: String, subId: String) -> Unit,
  onAttachChecklistToProject: () -> Unit,
  onAttachChecklistToTask: (ProjectTask) -> Unit,
  onToggleChecklistItem: (checklistId: String, itemId: String) -> Unit,
  onAddExpense: () -> Unit,
  onDeleteExpense: (String) -> Unit,
  onExportToChecklist: (asTemplate: Boolean) -> Unit,
  onPrintProject: () -> Unit,
  onConvertTaskToChecklist: ((String) -> Unit)? = null,
  onImportChecklistIntoProjectTasks: ((HouseholdChecklist) -> Unit)? = null,
  onOpenChecklistInHub: ((String) -> Unit)? = null,
  onOpenWallPosterForChecklist: ((HouseholdChecklist) -> Unit)? = null,
  coverState: com.example.familyos.model.GoalProjectCoverUiState? = null,
  onOpenProjectCoverStudio: (() -> Unit)? = null,
  onQuickGenerateProjectCover: (() -> Unit)? = null,
  onTapCoverFullscreen: ((String, String, com.example.familyos.model.ResolvedGoalProjectCover) -> Unit)? = null
) {
  var viewMode by rememberSaveable(project.id) { mutableIntStateOf(0) } // 0 = List, 1 = Kanban, 2 = Timeline, 3 = Budget & Checklists
  var quickTaskTitle by remember { mutableStateOf("") }
  val linkedProjectChecklists = project.linkedChecklistIds.mapNotNull { checklistsById[it] }
  val tasksById = remember(allTasks) { allTasks.associateBy { it.id } }
  val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d, yyyy") }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp)
      .testTag("project_detail_pane"),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Header with Hero Cover Artwork
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GoalProjectCoverBanner(
          title = project.title,
          badgeLabel = "Project • ${project.priority.displayName}",
          coverState = coverState,
          height = 196.dp,
          showEmptyCta = true,
          isHeroHeader = true,
          onOpenCoverStudio = onOpenProjectCoverStudio,
          onQuickGenerate = onQuickGenerateProjectCover,
          onTapImageFullscreen = onTapCoverFullscreen?.let { cb ->
            { cov -> cb(project.title, "Project • ${project.status.displayName}", cov) }
          }
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_project_detail_back")
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
          GoalCircularProgressRing(progress = metrics.progressFraction, ringSize = 54.dp)
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(project.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
              if (project.privateItem) {
                Icon(Icons.Default.Lock, contentDescription = "Private Project", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.tertiary)
              }
            }
            Text(
              buildString {
                if (!parentGoalTitle.isNullOrBlank()) append("Goal: $parentGoalTitle • ")
                append("${metrics.doneTasksCount}/${metrics.totalTasksCount} tasks")
                if (project.leadMemberName.isNotBlank()) append(" • Lead: ${project.leadMemberName}")
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          IconButton(onClick = onEditProject, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Default.Edit, contentDescription = "Edit Project")
          }
        }
        // Mode switcher (List / Kanban / Timeline / Budget & Checklists)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          FilterChip(
            selected = viewMode == 0,
            onClick = { viewMode = 0 },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.ViewList, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text("List (${tasks.size})") },
            modifier = Modifier.testTag("project_mode_list")
          )
          FilterChip(
            selected = viewMode == 1,
            onClick = { viewMode = 1 },
            leadingIcon = { Icon(Icons.Default.ViewKanban, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text("Kanban Board") },
            modifier = Modifier.testTag("project_mode_kanban")
          )
          FilterChip(
            selected = viewMode == 2,
            onClick = { viewMode = 2 },
            leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text("Timeline Roadmap") },
            modifier = Modifier.testTag("project_mode_timeline")
          )
          FilterChip(
            selected = viewMode == 3,
            onClick = { viewMode = 3 },
            leadingIcon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text("Budget & Checklists") },
            modifier = Modifier.testTag("project_mode_budget_checklists")
          )
        }
      }
    }

    when (viewMode) {
      0 -> {
        // Quick-add bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedTextField(
            value = quickTaskTitle,
            onValueChange = { quickTaskTitle = it },
            placeholder = { Text("Quick-add project task...") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("input_quick_add_task")
          )
          FilledTonalButton(
            onClick = {
              if (quickTaskTitle.isNotBlank()) {
                onQuickAddTask(quickTaskTitle.trim())
                quickTaskTitle = ""
              } else {
                onAddTaskFull()
              }
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_quick_add_task")
          ) {
            Icon(Icons.Default.Add, contentDescription = "Add Task", modifier = Modifier.size(18.dp))
          }
          OutlinedButton(
            onClick = onAddTaskFull,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_full_add_task")
          ) {
            Text("Details")
          }
        }

        if (tasks.isEmpty()) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              "No tasks yet. Add your first task above or link an existing checklist in the Budget & Checklists tab.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(16.dp)
            )
          }
        } else {
          val ordered = tasks.sortedWith(compareBy<ProjectTask> { it.isDone }.thenBy { it.priority.sortWeight }.thenBy { it.sortOrder })
          ordered.forEach { task ->
            val tRollup = GoalProjectEngine.computeTaskRollup(task, allTasks, checklistsById)
            val blockerNames = tRollup.incompleteBlockingDependencyIds.mapNotNull { tasksById[it]?.title }
            ProjectTaskListCard(
              task = task,
              rollup = tRollup,
              blockerNames = blockerNames,
              linkedChecklists = task.linkedChecklistIds.mapNotNull { checklistsById[it] },
              onToggleDone = { onToggleTaskDone(task.id) },
              onEdit = { onEditTask(task) },
              onAttachChecklist = { onAttachChecklistToTask(task) },
              onToggleSubItem = { subId -> onToggleTaskSubItem(task.id, subId) },
              onToggleChecklistItem = onToggleChecklistItem,
              onConvertToChecklist = onConvertTaskToChecklist?.let { { it(task.id) } },
              onOpenChecklistInHub = onOpenChecklistInHub,
              onOpenWallPosterForChecklist = onOpenWallPosterForChecklist
            )
          }
        }
      }

      1 -> {
        // Kanban Board View (4 horizontally scrollable columns with accessible 48dp column move buttons)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("Swipe columns or tap arrows to move tasks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          FilledTonalButton(onClick = onAddTaskFull, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Task")
          }
        }
        val columns = listOf(TaskStatus.TODO, TaskStatus.IN_PROGRESS, TaskStatus.BLOCKED, TaskStatus.DONE)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("kanban_board_row"),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          columns.forEachIndexed { colIdx, colStatus ->
            val colTasks = tasks.filter { it.status == colStatus }.sortedBy { it.priority.sortWeight }
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
              modifier = Modifier.width(268.dp).testTag("kanban_col_${colStatus.name}")
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(colStatus.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Surface(shape = RoundedCornerShape(99.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                      "${colTasks.size}",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                  }
                }
                if (colTasks.isEmpty()) {
                  Text(
                    "No tasks in ${colStatus.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                  )
                } else {
                  colTasks.forEach { task ->
                    val tRollup = GoalProjectEngine.computeTaskRollup(task, allTasks, checklistsById)
                    Surface(
                      shape = RoundedCornerShape(14.dp),
                      color = MaterialTheme.colorScheme.surface,
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                      onClick = { onEditTask(task) },
                      modifier = Modifier.fillMaxWidth()
                    ) {
                      Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(task.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                          PriorityPill(task.priority)
                          if (task.assignedMemberName.isNotBlank()) {
                            SmallInfoPill(task.assignedMemberName)
                          }
                          if (tRollup.attachedChecklistCount > 0) {
                            SmallInfoPill("${tRollup.attachedChecklistDoneItems}/${tRollup.attachedChecklistTotalItems} chk")
                          }
                          if (tRollup.isBlockedByDependencies) {
                            SmallInfoPill("Blocked", isError = true)
                          }
                        }
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically
                        ) {
                          IconButton(
                            onClick = {
                              if (colIdx > 0) onMoveTaskStatus(task.id, columns[colIdx - 1])
                            },
                            enabled = colIdx > 0,
                            modifier = Modifier.minimumInteractiveComponentSize()
                          ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Move task left", modifier = Modifier.size(18.dp))
                          }
                          Text("${tRollup.completionPercent}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                          IconButton(
                            onClick = {
                              if (colIdx < columns.lastIndex) onMoveTaskStatus(task.id, columns[colIdx + 1])
                            },
                            enabled = colIdx < columns.lastIndex,
                            modifier = Modifier.minimumInteractiveComponentSize()
                          ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Move task right", modifier = Modifier.size(18.dp))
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
      }

      2 -> {
        // Chronological Timeline Roadmap for this Project's tasks
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("project_timeline_roadmap_pane")
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Project Timeline Roadmap", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                  buildString {
                    project.startDateEpochDay?.let { append(LocalDate.ofEpochDay(it).format(dateFmt)) } ?: append("Start: Now")
                    append(" → ")
                    project.targetDateEpochDay?.let { append(LocalDate.ofEpochDay(it).format(dateFmt)) } ?: append("Target: Ongoing")
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary
                )
              }
              OutlinedButton(onClick = onPrintProject, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Print Packet")
              }
            }

            if (tasks.isEmpty()) {
              Text(
                "No scheduled tasks yet. Add tasks with due dates to map your timeline roadmap.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            } else {
              val timelineTasks = tasks.sortedWith(
                compareBy<ProjectTask> { it.dueDateEpochDay ?: Long.MAX_VALUE }
                  .thenBy { it.isDone }
                  .thenBy { it.sortOrder }
              )
              timelineTasks.forEach { task ->
                val tRollup = GoalProjectEngine.computeTaskRollup(task, allTasks, checklistsById)
                val blockerNames = tRollup.incompleteBlockingDependencyIds.mapNotNull { tasksById[it]?.title }
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(
                    1.dp,
                    if (tRollup.isBlockedByDependencies) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                  ),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    IconButton(
                      onClick = { onToggleTaskDone(task.id) },
                      modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                      Icon(
                        imageVector = if (task.isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = if (task.isDone) "Completed" else "Complete task",
                        tint = if (task.isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = task.dueDateEpochDay?.let { LocalDate.ofEpochDay(it).format(dateFmt) } ?: "Unscheduled",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                      )
                      Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None
                      )
                      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SmallInfoPill(task.status.shortLabel)
                        PriorityPill(task.priority)
                        if (tRollup.attachedChecklistCount > 0) {
                          SmallInfoPill("${tRollup.attachedChecklistDoneItems}/${tRollup.attachedChecklistTotalItems} chk")
                        }
                      }
                      if (blockerNames.isNotEmpty()) {
                        Text(
                          "Waiting on: ${blockerNames.joinToString(", ")}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.error
                        )
                      }
                    }
                    IconButton(onClick = { onEditTask(task) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                      Icon(Icons.Default.Edit, contentDescription = "Edit task", modifier = Modifier.size(18.dp))
                    }
                  }
                }
              }
            }
          }
        }
      }

      else -> {
        // Budget & Checklists Panel + One-tap Export to Checklist
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text("Project Budget & Expenses", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              FilledTonalButton(
                onClick = onAddExpense,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_add_project_expense")
              ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Log Expense")
              }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("Spent: $currencySymbol${"%.2f".format(project.totalSpent)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
              Text(
                if (project.budgetAllocated > 0.0) "Cap: $currencySymbol${"%.2f".format(project.budgetAllocated)}" else "No cap set",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            if (project.budgetAllocated > 0.0) {
              LinearProgressIndicator(
                progress = { project.budgetUtilizationFraction.coerceIn(0f, 1f) },
                color = if (project.isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth().height(8.dp)
              )
              if (project.isOverBudget) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                  Text(
                    "Over budget by $currencySymbol${"%.2f".format(project.totalSpent - project.budgetAllocated)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                  )
                }
              }
            }
            project.expenses.forEach { exp ->
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(exp.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                  Text(
                    "${exp.category}${if (exp.paidByMemberName.isNotBlank()) " • ${exp.paidByMemberName}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Text("$currencySymbol${"%.2f".format(exp.amount)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = { onDeleteExpense(exp.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                  Icon(Icons.Default.Delete, contentDescription = "Delete expense", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }

        // Connected Checklists & One-Tap Export
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Checklists Connection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              FilledTonalButton(
                onClick = onAttachChecklistToProject,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_project_attach_checklist")
              ) {
                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Link Checklist")
              }
              OutlinedButton(
                onClick = { onExportToChecklist(false) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_export_project_checklist")
              ) {
                Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Export as Checklist")
              }
              OutlinedButton(
                onClick = { onExportToChecklist(true) },
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Text("Save as Template")
              }
              OutlinedButton(onClick = onPrintProject, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Print Packet")
              }
            }
            if (linkedProjectChecklists.isEmpty()) {
              Text(
                "No checklists attached to this project yet. Link one or export these tasks into a reusable checklist.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            } else {
              linkedProjectChecklists.forEach { chk ->
                InlineLinkedChecklistCard(
                  checklist = chk,
                  onToggleItem = { itemId -> onToggleChecklistItem(chk.id, itemId) },
                  onOpenInChecklistsHub = onOpenChecklistInHub?.let { { it(chk.id) } },
                  onOpenWallPoster = onOpenWallPosterForChecklist?.let { { it(chk) } },
                  onImportIntoProjectTasks = onImportChecklistIntoProjectTasks?.let { { it(chk) } }
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProjectTaskListCard(
  task: ProjectTask,
  rollup: com.example.familyos.model.TaskRollupMetrics,
  blockerNames: List<String>,
  linkedChecklists: List<HouseholdChecklist>,
  onToggleDone: () -> Unit,
  onEdit: () -> Unit,
  onAttachChecklist: () -> Unit,
  onToggleSubItem: (String) -> Unit,
  onToggleChecklistItem: (checklistId: String, itemId: String) -> Unit,
  onConvertToChecklist: (() -> Unit)? = null,
  onOpenChecklistInHub: ((String) -> Unit)? = null,
  onOpenWallPosterForChecklist: ((HouseholdChecklist) -> Unit)? = null
) {
  var expanded by remember(task.id) { mutableStateOf(false) }
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(
      1.dp,
      if (rollup.isBlockedByDependencies) MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
      else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    ),
    modifier = Modifier.fillMaxWidth().testTag("project_task_card_${task.id}")
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton(onClick = onToggleDone, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(
            imageVector = if (task.isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = if (task.isDone) "Completed" else "Complete task",
            tint = if (task.isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Column(modifier = Modifier.weight(1f).clickable { expanded = !expanded }) {
          Text(
            task.title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            PriorityPill(task.priority)
            SmallInfoPill(task.status.shortLabel)
            if (task.assignedMemberName.isNotBlank()) SmallInfoPill(task.assignedMemberName)
            if (task.subTasks.isNotEmpty()) SmallInfoPill("${task.completedSubTasksCount}/${task.subTasks.size} steps")
            if (rollup.attachedChecklistCount > 0) {
              SmallInfoPill("${rollup.attachedChecklistDoneItems}/${rollup.attachedChecklistTotalItems} checklist")
            }
          }
          if (blockerNames.isNotEmpty()) {
            Text(
              "Blocked by: ${blockerNames.joinToString(", ")}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.padding(top = 2.dp)
            )
          }
        }
        if (onConvertToChecklist != null) {
          IconButton(
            onClick = onConvertToChecklist,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("btn_convert_task_to_checklist_${task.id}")
          ) {
            Icon(Icons.Default.Checklist, contentDescription = "Convert Task to Checklist", modifier = Modifier.size(18.dp))
          }
        }
        IconButton(onClick = onAttachChecklist, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Default.Link, contentDescription = "Link Checklist to Task", modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Default.Edit, contentDescription = "Edit Task", modifier = Modifier.size(18.dp))
        }
      }

      if (expanded) {
        if (task.notes.isNotBlank()) {
          Text(task.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        task.subTasks.forEach { sub ->
          Row(
            modifier = Modifier.fillMaxWidth().clickable { onToggleSubItem(sub.id) }.padding(start = 16.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = if (sub.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
              tint = if (sub.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              sub.title,
              style = MaterialTheme.typography.bodySmall,
              textDecoration = if (sub.completed) TextDecoration.LineThrough else TextDecoration.None
            )
          }
        }
        linkedChecklists.forEach { chk ->
          InlineLinkedChecklistCard(
            checklist = chk,
            onToggleItem = { itemId -> onToggleChecklistItem(chk.id, itemId) },
            onOpenInChecklistsHub = onOpenChecklistInHub?.let { { it(chk.id) } },
            onOpenWallPoster = onOpenWallPosterForChecklist?.let { { it(chk) } }
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InlineLinkedChecklistCard(
  checklist: HouseholdChecklist,
  onToggleItem: (itemId: String) -> Unit,
  onOpenInChecklistsHub: (() -> Unit)? = null,
  onOpenWallPoster: (() -> Unit)? = null,
  onImportIntoProjectTasks: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  var showAllItems by remember(checklist.id) { mutableStateOf(false) }
  val visibleItems = if (showAllItems) checklist.items else checklist.items.take(5)

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    modifier = modifier
      .fillMaxWidth()
      .testTag("inline_linked_checklist_${checklist.id}")
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(checklist.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          Text(
            "${checklist.completedItemCount}/${checklist.totalItemCount} done • ${checklist.recurrence.shortLabel}" +
              if (checklist.streakCount > 0) " • ${checklist.streakCount}d streak" else "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Text(
          "${checklist.completionPercent}%",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary
        )
      }
      LinearProgressIndicator(progress = { checklist.progressFraction }, modifier = Modifier.fillMaxWidth().height(5.dp))
      visibleItems.forEach { item ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleItem(item.id) }
            .padding(vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = if (item.checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = if (item.checked) "Checked" else "Unchecked",
            modifier = Modifier.size(18.dp),
            tint = if (item.checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
          )
          Text(
            item.title,
            style = MaterialTheme.typography.bodySmall,
            textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
          )
        }
      }
      if (checklist.items.size > 5) {
        Text(
          text = if (showAllItems) "Show fewer items" else "Show all ${checklist.items.size} items inline",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier
            .clickable { showAllItems = !showAllItems }
            .padding(vertical = 2.dp)
        )
      }
      if (onOpenWallPoster != null || onOpenInChecklistsHub != null || onImportIntoProjectTasks != null) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          if (onOpenWallPoster != null) {
            FilledTonalButton(
              onClick = onOpenWallPoster,
              modifier = Modifier
                .heightIn(min = 38.dp)
                .testTag("btn_inline_wall_poster_${checklist.id}")
            ) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
              Spacer(Modifier.width(4.dp))
              Text("AI Wall Poster", style = MaterialTheme.typography.labelSmall)
            }
          }
          if (onOpenInChecklistsHub != null) {
            OutlinedButton(
              onClick = onOpenInChecklistsHub,
              modifier = Modifier
                .heightIn(min = 38.dp)
                .testTag("btn_inline_open_checklists_hub_${checklist.id}")
            ) {
              Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
              Spacer(Modifier.width(4.dp))
              Text("Open in Checklists Hub", style = MaterialTheme.typography.labelSmall)
            }
          }
          if (onImportIntoProjectTasks != null) {
            OutlinedButton(
              onClick = onImportIntoProjectTasks,
              modifier = Modifier
                .heightIn(min = 38.dp)
                .testTag("btn_inline_import_as_tasks_${checklist.id}")
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
              Spacer(Modifier.width(4.dp))
              Text("Import Items as Tasks", style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }
    }
  }
}

@Composable
fun ProjectSummaryRowCard(
  project: GoalProject,
  metrics: ProjectRollupMetrics,
  currencySymbol: String,
  coverState: com.example.familyos.model.GoalProjectCoverUiState? = null,
  showEmptyCoverCta: Boolean = true,
  onOpenCoverStudio: (() -> Unit)? = null,
  onQuickGenerateCover: (() -> Unit)? = null,
  onTapCoverFullscreen: ((com.example.familyos.model.ResolvedGoalProjectCover) -> Unit)? = null,
  onClick: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag("project_card_${project.id}")
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      GoalProjectCoverBanner(
        title = project.title,
        badgeLabel = "Project • ${project.priority.displayName}",
        coverState = coverState,
        height = 136.dp,
        showEmptyCta = showEmptyCoverCta,
        isHeroHeader = false,
        onOpenCoverStudio = onOpenCoverStudio,
        onQuickGenerate = onQuickGenerateCover,
        onTapImageFullscreen = onTapCoverFullscreen
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        GoalCircularProgressRing(progress = metrics.progressFraction, ringSize = 48.dp, strokeWidth = 5.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(project.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (project.privateItem) {
              Icon(Icons.Default.Lock, contentDescription = "Private", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.tertiary)
            }
          }
          Text(
            "${metrics.doneTasksCount}/${metrics.totalTasksCount} tasks • ${project.status.displayName}" +
              if (metrics.linkedChecklistCount > 0) " • ${metrics.linkedChecklistCount} chk" else "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          if (project.budgetAllocated > 0.0 || project.totalSpent > 0.0) {
            Text(
              "Budget: $currencySymbol${"%.0f".format(project.totalSpent)} / $currencySymbol${"%.0f".format(project.budgetAllocated)}",
              style = MaterialTheme.typography.labelSmall,
              color = if (project.isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
            )
          }
        }
        PriorityPill(project.priority)
      }
    }
  }
}

@Composable
fun PriorityPill(priority: TaskPriority) {
  val (bg, fg) = when (priority) {
    TaskPriority.URGENT -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    TaskPriority.HIGH -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    TaskPriority.MEDIUM -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    TaskPriority.LOW -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
  }
  Surface(shape = RoundedCornerShape(99.dp), color = bg) {
    Text(
      priority.displayName,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = fg,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
    )
  }
}

@Composable
fun SmallInfoPill(label: String, isError: Boolean = false) {
  Surface(
    shape = RoundedCornerShape(99.dp),
    color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHighest
  ) {
    Text(
      label,
      style = MaterialTheme.typography.labelSmall,
      color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
    )
  }
}
