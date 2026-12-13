package com.example.familyos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.GoalProjectEngine
import com.example.familyos.model.GoalProject
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdGoal
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.TodayFocusItemType
import com.example.familyos.model.TodayFocusWorkflowItem
import com.example.familyos.model.WorkflowCelebrationBanner
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkflowCelebrationBannerCard(
  banner: WorkflowCelebrationBanner,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
    modifier = modifier
      .fillMaxWidth()
      .testTag("workflow_celebration_banner")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            listOf(
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
              MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
            )
          )
        )
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(
          modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = if (banner.unlockedTaskTitles.isNotEmpty() && banner.awardedPoints == 0) {
              Icons.Default.LockOpen
            } else {
              Icons.Default.EmojiEvents
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = banner.headline,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
          )
          if (banner.subtitle.isNotBlank()) {
            Text(
              text = banner.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("btn_dismiss_workflow_celebration")
        ) {
          Icon(Icons.Default.Close, contentDescription = "Dismiss celebration")
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        if (banner.awardedPoints > 0) {
          Surface(
            shape = RoundedCornerShape(99.dp),
            color = MaterialTheme.colorScheme.primary
          ) {
            Text(
              text = "+${banner.awardedPoints} pts to ${banner.recipientMemberName.ifBlank { "Family Ledger" }}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
          }
        }
        banner.unlockedTaskTitles.forEach { unlocked ->
          Surface(
            shape = RoundedCornerShape(99.dp),
            color = MaterialTheme.colorScheme.secondaryContainer
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Icon(
                Icons.Default.LockOpen,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer
              )
              Text(
                text = "Unlocked: $unlocked",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedGoalHierarchyTreeSection(
  goals: List<HouseholdGoal>,
  projects: List<GoalProject>,
  tasks: List<ProjectTask>,
  checklistsById: Map<String, HouseholdChecklist>,
  currencySymbol: String,
  onOpenGoal: (HouseholdGoal) -> Unit,
  onOpenProject: (GoalProject) -> Unit,
  onToggleMilestone: (goalId: String, milestoneId: String) -> Unit,
  onToggleTaskDone: (taskId: String) -> Unit,
  onToggleTaskSubItem: (taskId: String, subId: String) -> Unit,
  onToggleChecklistItem: (checklistId: String, itemId: String) -> Unit,
  onConvertTaskToChecklist: (taskId: String) -> Unit,
  onExportProjectAsChecklist: (projectId: String) -> Unit,
  onOpenChecklistInHub: (checklistId: String) -> Unit,
  onOpenWallPosterForChecklist: (HouseholdChecklist) -> Unit,
  onPrintGoalAndChecklistsPacket: (focusedChecklistId: String?) -> Unit
) {
  val expandedGoals = remember { mutableStateMapOf<String, Boolean>() }
  val expandedProjects = remember { mutableStateMapOf<String, Boolean>() }
  val expandedTasks = remember { mutableStateMapOf<String, Boolean>() }
  val tasksById = remember(tasks) { tasks.associateBy { it.id } }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("unified_goal_hierarchy_tree"),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f)
        ) {
          Icon(
            Icons.Default.AccountTree,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
          )
          Column {
            Text(
              "Unified Workflow Hierarchy Tree",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            Text(
              "Goal → Milestones & Projects → Tasks → Checklists & Wall Posters",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        OutlinedButton(
          onClick = { onPrintGoalAndChecklistsPacket(null) },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("btn_tree_print_packet")
        ) {
          Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Print Packet")
        }
      }
    }

    if (goals.isEmpty() && projects.isEmpty()) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          "No goals or projects yet. Create a Goal or launch an AI Goal Plan to see your full Goal → Project → Task → Checklist tree here.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(16.dp)
        )
      }
    }

    goals.forEach { goal ->
      val isGoalExpanded = expandedGoals[goal.id] ?: true
      val goalMetrics = GoalProjectEngine.computeGoalRollup(goal, projects, tasks, checklistsById)
      val childProjects = projects.filter { it.goalId == goal.id }
      val goalChecklists = goal.linkedChecklistIds.mapNotNull { checklistsById[it] }

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tree_goal_${goal.id}")
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          // Goal node header
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            IconButton(
              onClick = { expandedGoals[goal.id] = !isGoalExpanded },
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Icon(
                imageVector = if (isGoalExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (isGoalExpanded) "Collapse goal" else "Expand goal"
              )
            }
            GoalCircularProgressRing(progress = goalMetrics.progressFraction, ringSize = 48.dp, strokeWidth = 5.dp)
            Column(
              modifier = Modifier
                .weight(1f)
                .clickable { onOpenGoal(goal) }
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                  text = goal.title,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.ExtraBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Text(
                text = "${goal.status.displayName} • ${goalMetrics.completedMilestonesCount}/${goalMetrics.totalMilestonesCount} milestones • ${childProjects.size} projects",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            OutlinedButton(
              onClick = { onOpenGoal(goal) },
              modifier = Modifier.heightIn(min = 40.dp)
            ) {
              Text("Open")
            }
          }

          if (isGoalExpanded) {
            // Goal Milestones branch
            if (goal.milestones.isNotEmpty()) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(start = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Text(
                  "Milestones",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary
                )
                goal.milestones.forEach { ms ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .clickable { onToggleMilestone(goal.id, ms.id) }
                      .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Icon(
                      imageVector = if (ms.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                      contentDescription = null,
                      tint = if (ms.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp)
                    )
                    Text(
                      text = ms.title,
                      style = MaterialTheme.typography.bodySmall,
                      textDecoration = if (ms.completed) TextDecoration.LineThrough else TextDecoration.None
                    )
                  }
                }
              }
            }

            // Goal-attached checklists branch
            if (goalChecklists.isNotEmpty()) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(start = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  "Goal Habit & Action Checklists",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.secondary
                )
                goalChecklists.forEach { chk ->
                  InlineLinkedChecklistCard(
                    checklist = chk,
                    onToggleItem = { itemId -> onToggleChecklistItem(chk.id, itemId) },
                    onOpenInChecklistsHub = { onOpenChecklistInHub(chk.id) },
                    onOpenWallPoster = { onOpenWallPosterForChecklist(chk) }
                  )
                }
              }
            }

            // Child Projects branch
            childProjects.forEach { proj ->
              HierarchyProjectBranchCard(
                project = proj,
                allTasks = tasks,
                tasksById = tasksById,
                checklistsById = checklistsById,
                currencySymbol = currencySymbol,
                isExpanded = expandedProjects[proj.id] ?: true,
                onToggleExpand = {
                  expandedProjects[proj.id] = !(expandedProjects[proj.id] ?: true)
                },
                expandedTasks = expandedTasks,
                onOpenProject = { onOpenProject(proj) },
                onToggleTaskDone = onToggleTaskDone,
                onToggleTaskSubItem = onToggleTaskSubItem,
                onToggleChecklistItem = onToggleChecklistItem,
                onConvertTaskToChecklist = onConvertTaskToChecklist,
                onExportProjectAsChecklist = { onExportProjectAsChecklist(proj.id) },
                onOpenChecklistInHub = onOpenChecklistInHub,
                onOpenWallPosterForChecklist = onOpenWallPosterForChecklist,
                modifier = Modifier.padding(start = 16.dp)
              )
            }
          }
        }
      }
    }

    // Standalone Projects (not linked to a HouseholdGoal)
    val standaloneProjects = projects.filter { it.goalId.isBlank() }
    if (standaloneProjects.isNotEmpty()) {
      Text(
        "Standalone Projects (${standaloneProjects.size})",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 4.dp)
      )
      standaloneProjects.forEach { proj ->
        HierarchyProjectBranchCard(
          project = proj,
          allTasks = tasks,
          tasksById = tasksById,
          checklistsById = checklistsById,
          currencySymbol = currencySymbol,
          isExpanded = expandedProjects[proj.id] ?: true,
          onToggleExpand = {
            expandedProjects[proj.id] = !(expandedProjects[proj.id] ?: true)
          },
          expandedTasks = expandedTasks,
          onOpenProject = { onOpenProject(proj) },
          onToggleTaskDone = onToggleTaskDone,
          onToggleTaskSubItem = onToggleTaskSubItem,
          onToggleChecklistItem = onToggleChecklistItem,
          onConvertTaskToChecklist = onConvertTaskToChecklist,
          onExportProjectAsChecklist = { onExportProjectAsChecklist(proj.id) },
          onOpenChecklistInHub = onOpenChecklistInHub,
          onOpenWallPosterForChecklist = onOpenWallPosterForChecklist
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HierarchyProjectBranchCard(
  project: GoalProject,
  allTasks: List<ProjectTask>,
  tasksById: Map<String, ProjectTask>,
  checklistsById: Map<String, HouseholdChecklist>,
  currencySymbol: String,
  isExpanded: Boolean,
  onToggleExpand: () -> Unit,
  expandedTasks: MutableMap<String, Boolean>,
  onOpenProject: () -> Unit,
  onToggleTaskDone: (String) -> Unit,
  onToggleTaskSubItem: (String, String) -> Unit,
  onToggleChecklistItem: (String, String) -> Unit,
  onConvertTaskToChecklist: (String) -> Unit,
  onExportProjectAsChecklist: () -> Unit,
  onOpenChecklistInHub: (String) -> Unit,
  onOpenWallPosterForChecklist: (HouseholdChecklist) -> Unit,
  modifier: Modifier = Modifier
) {
  val projMetrics = GoalProjectEngine.computeProjectRollup(project, allTasks, checklistsById)
  val projTasks = allTasks.filter { it.projectId == project.id }.sortedWith(
    compareBy<ProjectTask> { it.isDone }.thenBy { it.priority.sortWeight }.thenBy { it.sortOrder }
  )
  val projChecklists = project.linkedChecklistIds.mapNotNull { checklistsById[it] }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    modifier = modifier
      .fillMaxWidth()
      .testTag("tree_project_${project.id}")
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        IconButton(
          onClick = onToggleExpand,
          modifier = Modifier.minimumInteractiveComponentSize()
        ) {
          Icon(
            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = if (isExpanded) "Collapse project" else "Expand project"
          )
        }
        Icon(
          Icons.Default.FolderOpen,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp)
        )
        Column(
          modifier = Modifier
            .weight(1f)
            .clickable { onOpenProject() }
        ) {
          Text(
            text = project.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "${projMetrics.doneTasksCount}/${projMetrics.totalTasksCount} tasks • ${projMetrics.completionPercent}%" +
              if (project.budgetAllocated > 0.0) " • $currencySymbol${"%.0f".format(project.totalSpent)}/$currencySymbol${"%.0f".format(project.budgetAllocated)}" else "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        OutlinedButton(
          onClick = onExportProjectAsChecklist,
          modifier = Modifier.heightIn(min = 38.dp)
        ) {
          Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(14.dp))
          Spacer(Modifier.width(4.dp))
          Text("To Checklist")
        }
      }

      LinearProgressIndicator(
        progress = { projMetrics.progressFraction },
        modifier = Modifier
          .fillMaxWidth()
          .height(5.dp)
      )

      if (isExpanded) {
        // Project-level attached checklists
        projChecklists.forEach { chk ->
          InlineLinkedChecklistCard(
            checklist = chk,
            onToggleItem = { itemId -> onToggleChecklistItem(chk.id, itemId) },
            onOpenInChecklistsHub = { onOpenChecklistInHub(chk.id) },
            onOpenWallPoster = { onOpenWallPosterForChecklist(chk) },
            modifier = Modifier.padding(start = 12.dp)
          )
        }

        // Tasks branch
        projTasks.forEach { task ->
          val tRollup = GoalProjectEngine.computeTaskRollup(task, allTasks, checklistsById)
          val blockerTitles = tRollup.incompleteBlockingDependencyIds.mapNotNull { tasksById[it]?.title }
          val taskChecklists = task.linkedChecklistIds.mapNotNull { checklistsById[it] }
          val isTaskExpanded = expandedTasks[task.id] ?: (taskChecklists.isNotEmpty() || task.subTasks.isNotEmpty())

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
              1.dp,
              if (tRollup.isBlockedByDependencies) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
              else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            ),
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 12.dp)
              .testTag("tree_task_${task.id}")
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                IconButton(
                  onClick = { onToggleTaskDone(task.id) },
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Icon(
                    imageVector = if (task.isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = if (task.isDone) "Task completed" else "Mark task done",
                    tint = if (task.isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Column(
                  modifier = Modifier
                    .weight(1f)
                    .clickable { expandedTasks[task.id] = !isTaskExpanded }
                ) {
                  Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None
                  )
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    PriorityPill(task.priority)
                    SmallInfoPill(task.status.shortLabel)
                    if (task.subTasks.isNotEmpty()) {
                      SmallInfoPill("${task.completedSubTasksCount}/${task.subTasks.size} subtasks")
                    }
                    if (taskChecklists.isNotEmpty()) {
                      SmallInfoPill("${tRollup.attachedChecklistDoneItems}/${tRollup.attachedChecklistTotalItems} chk steps")
                    }
                  }
                  if (blockerTitles.isNotEmpty()) {
                    Text(
                      text = "Waiting on: ${blockerTitles.joinToString(", ")}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.error
                    )
                  }
                }
                FilledTonalButton(
                  onClick = { onConvertTaskToChecklist(task.id) },
                  modifier = Modifier
                    .heightIn(min = 38.dp)
                    .testTag("btn_tree_task_to_checklist_${task.id}")
                ) {
                  Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(14.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Make Checklist")
                }
              }

              if (isTaskExpanded) {
                task.subTasks.forEach { sub ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clickable { onToggleTaskSubItem(task.id, sub.id) }
                      .padding(start = 14.dp, top = 2.dp, bottom = 2.dp),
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
                      text = sub.title,
                      style = MaterialTheme.typography.bodySmall,
                      textDecoration = if (sub.completed) TextDecoration.LineThrough else TextDecoration.None
                    )
                  }
                }
                taskChecklists.forEach { chk ->
                  InlineLinkedChecklistCard(
                    checklist = chk,
                    onToggleItem = { itemId -> onToggleChecklistItem(chk.id, itemId) },
                    onOpenInChecklistsHub = { onOpenChecklistInHub(chk.id) },
                    onOpenWallPoster = { onOpenWallPosterForChecklist(chk) },
                    modifier = Modifier.padding(start = 10.dp)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartTodayFocusQueueSection(
  focusItems: List<TodayFocusWorkflowItem>,
  checklistsById: Map<String, HouseholdChecklist>,
  onToggleTaskDone: (taskId: String) -> Unit,
  onToggleMilestone: (goalId: String, milestoneId: String) -> Unit,
  onToggleChecklistItem: (checklistId: String, itemId: String) -> Unit,
  onOpenGoalId: (goalId: String) -> Unit,
  onOpenProjectId: (projectId: String) -> Unit,
  onConvertTaskToChecklist: (taskId: String) -> Unit,
  onOpenChecklistInHub: (checklistId: String) -> Unit,
  onOpenWallPosterForChecklist: (HouseholdChecklist) -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("smart_today_focus_queue"),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(
          Icons.Default.Today,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            "Smart Today Focus Queue (${focusItems.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
          )
          Text(
            "Unblocked tasks, upcoming goal milestones, and active linked checklists ready for execution today.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }

    if (focusItems.isEmpty()) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(
          "Your Today Focus queue is clear! All unblocked due tasks, milestones, and active linked checklists are up to date.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(16.dp)
        )
      }
    } else {
      focusItems.forEach { item ->
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(
            1.dp,
            if (item.isOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("today_focus_item_${item.id}")
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              when (item.itemType) {
                TodayFocusItemType.TASK -> {
                  IconButton(
                    onClick = { onToggleTaskDone(item.taskId) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                  ) {
                    Icon(
                      Icons.Default.RadioButtonUnchecked,
                      contentDescription = "Complete task",
                      tint = MaterialTheme.colorScheme.primary
                    )
                  }
                }
                TodayFocusItemType.MILESTONE -> {
                  IconButton(
                    onClick = { onToggleMilestone(item.parentGoalId, item.milestoneId) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                  ) {
                    Icon(
                      Icons.Default.Flag,
                      contentDescription = "Complete milestone",
                      tint = MaterialTheme.colorScheme.secondary
                    )
                  }
                }
                TodayFocusItemType.CHECKLIST -> {
                  IconButton(
                    onClick = { onOpenChecklistInHub(item.checklistId) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                  ) {
                    Icon(
                      Icons.Default.Checklist,
                      contentDescription = "Open checklist",
                      tint = MaterialTheme.colorScheme.tertiary
                    )
                  }
                }
              }

              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  SmallInfoPill(item.itemType.label, isError = item.isOverdue)
                  PriorityPill(item.priority)
                  if (item.assignedMemberName.isNotBlank()) {
                    SmallInfoPill(item.assignedMemberName)
                  }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                  text = item.title,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = item.subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }

            // Inline checklist items if this focus item is a linked checklist
            if (item.itemType == TodayFocusItemType.CHECKLIST) {
              val chk = checklistsById[item.checklistId]
              if (chk != null) {
                InlineLinkedChecklistCard(
                  checklist = chk,
                  onToggleItem = { iid -> onToggleChecklistItem(chk.id, iid) },
                  onOpenInChecklistsHub = { onOpenChecklistInHub(chk.id) },
                  onOpenWallPoster = { onOpenWallPosterForChecklist(chk) }
                )
              }
            }

            // Action row
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              if (item.parentProjectId.isNotBlank()) {
                OutlinedButton(
                  onClick = { onOpenProjectId(item.parentProjectId) },
                  modifier = Modifier.heightIn(min = 38.dp)
                ) {
                  Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Open Project")
                }
              } else if (item.parentGoalId.isNotBlank()) {
                OutlinedButton(
                  onClick = { onOpenGoalId(item.parentGoalId) },
                  modifier = Modifier.heightIn(min = 38.dp)
                ) {
                  Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(14.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Open Goal")
                }
              }

              if (item.itemType == TodayFocusItemType.TASK && item.taskId.isNotBlank()) {
                FilledTonalButton(
                  onClick = { onConvertTaskToChecklist(item.taskId) },
                  modifier = Modifier.heightIn(min = 38.dp)
                ) {
                  Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(14.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Convert to Checklist")
                }
              }

              if (item.itemType == TodayFocusItemType.CHECKLIST && item.checklistId.isNotBlank()) {
                val chk = checklistsById[item.checklistId]
                if (chk != null) {
                  Button(
                    onClick = { onOpenWallPosterForChecklist(chk) },
                    modifier = Modifier.heightIn(min = 38.dp)
                  ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI Wall Poster")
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectsTimelineRoadmapSection(
  goals: List<HouseholdGoal>,
  projects: List<GoalProject>,
  tasks: List<ProjectTask>,
  checklistsById: Map<String, HouseholdChecklist>,
  currencySymbol: String,
  onOpenProject: (GoalProject) -> Unit,
  onToggleTaskDone: (String) -> Unit
) {
  val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d, yyyy") }
  val goalsById = remember(goals) { goals.associateBy { it.id } }
  val sortedProjects = remember(projects) {
    projects.sortedWith(
      compareBy<GoalProject> { it.targetDateEpochDay ?: Long.MAX_VALUE }
        .thenBy { it.priority.sortWeight }
    )
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("projects_timeline_roadmap"),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    sortedProjects.forEach { proj ->
      val metrics = GoalProjectEngine.computeProjectRollup(proj, tasks, checklistsById)
      val parentGoal = goalsById[proj.goalId]
      val projTasks = tasks.filter { it.projectId == proj.id }.sortedWith(
        compareBy<ProjectTask> { it.dueDateEpochDay ?: Long.MAX_VALUE }
          .thenBy { it.sortOrder }
      )

      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onOpenProject(proj) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(
                  Icons.Default.Schedule,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp)
                )
                Text(
                  text = buildString {
                    proj.startDateEpochDay?.let { append(LocalDate.ofEpochDay(it).format(dateFmt)) } ?: append("Now")
                    append(" → ")
                    proj.targetDateEpochDay?.let { append(LocalDate.ofEpochDay(it).format(dateFmt)) } ?: append("Ongoing")
                  },
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold
                )
              }
              Text(
                text = proj.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
              )
              if (parentGoal != null) {
                Text(
                  text = "Goal: ${parentGoal.title} • ${metrics.doneTasksCount}/${metrics.totalTasksCount} tasks",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            GoalCircularProgressRing(progress = metrics.progressFraction, ringSize = 48.dp, strokeWidth = 5.dp)
          }

          if (projTasks.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            projTasks.forEach { task ->
              val tRollup = GoalProjectEngine.computeTaskRollup(task, tasks, checklistsById)
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                IconButton(
                  onClick = { onToggleTaskDone(task.id) },
                  modifier = Modifier.size(36.dp)
                ) {
                  Icon(
                    imageVector = if (task.isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (task.isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None
                  )
                  Text(
                    text = buildString {
                      append(task.status.shortLabel)
                      task.dueDateEpochDay?.let { append(" • Due ${LocalDate.ofEpochDay(it).format(dateFmt)}") }
                      if (tRollup.isBlockedByDependencies) append(" • Blocked by dependency")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (tRollup.isBlockedByDependencies) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                PriorityPill(task.priority)
              }
            }
          }
        }
      }
    }
  }
}
