package com.example.familyos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.GoalProjectEngine
import com.example.familyos.model.ChecklistLinkTargetType
import com.example.familyos.model.ChecklistRecurrence
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GoalAiPlanDraft
import com.example.familyos.model.GoalAiUiState
import com.example.familyos.model.GoalCategory
import com.example.familyos.model.GoalMilestone
import com.example.familyos.model.GoalProject
import com.example.familyos.model.GoalStatus
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdGoal
import com.example.familyos.model.PersonalGrowthGoal
import com.example.familyos.model.ProjectExpenseEntry
import com.example.familyos.model.ProjectStatus
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.TaskPriority
import com.example.familyos.model.TaskStatus
import com.example.familyos.model.TaskSubItem
import com.example.familyos.ui.components.AdaptiveDialogActionFooter
import com.example.familyos.ui.components.AdaptiveFormDialog
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalEditorDialog(
  existing: HouseholdGoal?,
  activeMember: FamilyMember?,
  activeUserUid: String,
  onDismiss: () -> Unit,
  onSave: (HouseholdGoal) -> Unit,
  onDelete: ((String) -> Unit)? = null
) {
  var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
  var titleError by remember { mutableStateOf<String?>(null) }
  var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
  var category by remember(existing) { mutableStateOf(existing?.category ?: GoalCategory.FAMILY_HOME) }
  var status by remember(existing) { mutableStateOf(existing?.status ?: GoalStatus.ACTIVE) }
  var privateItem by remember(existing) { mutableStateOf(existing?.privateItem ?: false) }
  var pinned by remember(existing) { mutableStateOf(existing?.pinned ?: false) }
  var targetDaysText by remember(existing) {
    val existingDays = existing?.targetDateEpochDay?.let { (it - LocalDate.now().toEpochDay()).coerceAtLeast(1L) }
    mutableStateOf(existingDays?.toString() ?: "60")
  }
  val milestones = remember(existing) {
    mutableStateListOf<GoalMilestone>().apply {
      existing?.milestones?.let { addAll(it) }
    }
  }
  var newMilestoneTitle by remember { mutableStateOf("") }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "New Goal" else "Edit Goal",
    subtitle = "Set milestones, target timeline, and household or private visibility",
    headerTrailing = if (existing != null && onDelete != null) {
      {
        IconButton(
          onClick = { onDelete(existing.id) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_delete_goal_dialog")
        ) {
          Icon(Icons.Default.Delete, contentDescription = "Delete Goal", tint = MaterialTheme.colorScheme.error)
        }
      }
    } else null,
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = if (existing == null) "Create Goal" else "Save Goal",
        onCancel = onDismiss,
        onConfirm = {
          val clean = title.trim()
          if (clean.isBlank()) {
            titleError = "Please enter a goal title."
            return@AdaptiveDialogActionFooter
          }
          val days = targetDaysText.trim().toLongOrNull()?.coerceIn(1L, 3650L)
          val targetEpoch = days?.let { LocalDate.now().toEpochDay() + it } ?: existing?.targetDateEpochDay
          val saved = (existing ?: HouseholdGoal(
            title = clean,
            ownerMemberId = activeMember?.id.orEmpty(),
            ownerMemberName = activeMember?.name.orEmpty(),
            ownerUid = activeUserUid
          )).copy(
            title = clean,
            description = description.trim(),
            category = category,
            status = status,
            targetDateEpochDay = targetEpoch,
            privateItem = privateItem,
            pinned = pinned,
            milestones = milestones.toList(),
            updatedAtMillis = System.currentTimeMillis()
          )
          onSave(saved)
        },
        confirmTestTag = "btn_save_goal_editor"
      )
    }
  ) {
    OutlinedTextField(
      value = title,
      onValueChange = { title = it; titleError = null },
      label = { Text("Goal title") },
      placeholder = { Text("e.g., Renovate Backyard Patio") },
      isError = titleError != null,
      supportingText = titleError?.let { msg -> { Text(msg) } },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("input_goal_title")
    )
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
      value = description,
      onValueChange = { description = it },
      label = { Text("Why this goal matters (optional)") },
      minLines = 2,
      maxLines = 3,
      modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(10.dp))
    Text("Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      GoalCategory.entries.forEach { cat ->
        FilterChip(
          selected = category == cat,
          onClick = { category = cat },
          label = { Text(cat.shortLabel) }
        )
      }
    }
    Spacer(Modifier.height(10.dp))
    Text("Status", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      GoalStatus.entries.forEach { st ->
        FilterChip(
          selected = status == st,
          onClick = { status = st },
          label = { Text(st.displayName) }
        )
      }
    }
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
      value = targetDaysText,
      onValueChange = { targetDaysText = it.filter { ch -> ch.isDigit() } },
      label = { Text("Target timeline (days from today)") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(10.dp))
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
              Text("Private Goal", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
            Text(
              "Only visible to you (also hides child projects & tasks)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Switch(checked = privateItem, onCheckedChange = { privateItem = it }, modifier = Modifier.testTag("switch_goal_private"))
        }
        HorizontalDivider()
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Pin to top of Goals Hub", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = pinned, onCheckedChange = { pinned = it })
        }
      }
    }
    Spacer(Modifier.height(12.dp))
    Text("Milestones (${milestones.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = newMilestoneTitle,
        onValueChange = { newMilestoneTitle = it },
        placeholder = { Text("Add a milestone...") },
        singleLine = true,
        modifier = Modifier.weight(1f)
      )
      OutlinedButton(
        onClick = {
          val clean = newMilestoneTitle.trim()
          if (clean.isNotBlank()) {
            milestones.add(GoalMilestone(title = clean))
            newMilestoneTitle = ""
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize()
      ) {
        Icon(Icons.Default.Add, contentDescription = "Add milestone", modifier = Modifier.size(18.dp))
      }
    }
    milestones.forEachIndexed { idx, ms ->
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text("• ${ms.title}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        IconButton(onClick = { milestones.removeAt(idx) }, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Default.Close, contentDescription = "Remove milestone", modifier = Modifier.size(16.dp))
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectEditorDialog(
  existing: GoalProject?,
  defaultGoalId: String = "",
  defaultGrowthGoalId: String = "",
  goals: List<HouseholdGoal>,
  growthGoals: List<PersonalGrowthGoal>,
  familyMembers: List<FamilyMember>,
  activeMember: FamilyMember?,
  activeUserUid: String,
  currencySymbol: String,
  onDismiss: () -> Unit,
  onSave: (GoalProject) -> Unit,
  onDelete: ((String) -> Unit)? = null
) {
  var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
  var titleError by remember { mutableStateOf<String?>(null) }
  var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
  var selectedGoalId by remember(existing, defaultGoalId) { mutableStateOf(existing?.goalId ?: defaultGoalId) }
  var selectedGrowthGoalId by remember(existing, defaultGrowthGoalId) { mutableStateOf(existing?.linkedGrowthGoalId ?: defaultGrowthGoalId) }
  var status by remember(existing) { mutableStateOf(existing?.status ?: ProjectStatus.ACTIVE) }
  var priority by remember(existing) { mutableStateOf(existing?.priority ?: TaskPriority.MEDIUM) }
  var budgetText by remember(existing) {
    mutableStateOf(
      existing?.budgetAllocated?.takeIf { it > 0.0 }?.let { "%.0f".format(it) }.orEmpty()
    )
  }
  var targetDaysText by remember(existing) {
    val days = existing?.targetDateEpochDay?.let { (it - LocalDate.now().toEpochDay()).coerceAtLeast(1L) }
    mutableStateOf(days?.toString() ?: "30")
  }
  var leadMemberId by remember(existing) { mutableStateOf(existing?.leadMemberId?.ifBlank { activeMember?.id.orEmpty() } ?: activeMember?.id.orEmpty()) }
  var privateItem by remember(existing) { mutableStateOf(existing?.privateItem ?: false) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "New Project" else "Edit Project",
    subtitle = "Organize tasks, budget, lead owner, and parent goal alignment",
    headerTrailing = if (existing != null && onDelete != null) {
      {
        IconButton(
          onClick = { onDelete(existing.id) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_delete_project_dialog")
        ) {
          Icon(Icons.Default.Delete, contentDescription = "Delete Project", tint = MaterialTheme.colorScheme.error)
        }
      }
    } else null,
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = if (existing == null) "Create Project" else "Save Project",
        onCancel = onDismiss,
        onConfirm = {
          val clean = title.trim()
          if (clean.isBlank()) {
            titleError = "Please enter a project title."
            return@AdaptiveDialogActionFooter
          }
          val budget = budgetText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
          val days = targetDaysText.trim().toLongOrNull()?.coerceIn(1L, 3650L)
          val targetEpoch = days?.let { LocalDate.now().toEpochDay() + it } ?: existing?.targetDateEpochDay
          val leadName = familyMembers.firstOrNull { it.id == leadMemberId }?.name ?: activeMember?.name.orEmpty()
          val saved = (existing ?: GoalProject(
            title = clean,
            startDateEpochDay = LocalDate.now().toEpochDay(),
            ownerUid = activeUserUid
          )).copy(
            goalId = selectedGoalId,
            linkedGrowthGoalId = selectedGrowthGoalId,
            title = clean,
            description = description.trim(),
            status = status,
            priority = priority,
            targetDateEpochDay = targetEpoch,
            leadMemberId = leadMemberId,
            leadMemberName = leadName,
            budgetAllocated = budget,
            privateItem = privateItem,
            updatedAtMillis = System.currentTimeMillis()
          )
          onSave(saved)
        },
        confirmTestTag = "btn_save_project_editor"
      )
    }
  ) {
    OutlinedTextField(
      value = title,
      onValueChange = { title = it; titleError = null },
      label = { Text("Project title") },
      placeholder = { Text("e.g., Patio Lighting & Furniture") },
      isError = titleError != null,
      supportingText = titleError?.let { msg -> { Text(msg) } },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("input_project_title")
    )
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
      value = description,
      onValueChange = { description = it },
      label = { Text("Project scope (optional)") },
      minLines = 2,
      maxLines = 3,
      modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(10.dp))
    Text("Parent Goal", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      FilterChip(
        selected = selectedGoalId.isBlank() && selectedGrowthGoalId.isBlank(),
        onClick = { selectedGoalId = ""; selectedGrowthGoalId = "" },
        label = { Text("Standalone") }
      )
      goals.filter { !it.archived }.forEach { g ->
        FilterChip(
          selected = selectedGoalId == g.id,
          onClick = { selectedGoalId = g.id; selectedGrowthGoalId = "" },
          label = { Text(g.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        )
      }
      growthGoals.forEach { gg ->
        FilterChip(
          selected = selectedGrowthGoalId == gg.id,
          onClick = { selectedGrowthGoalId = gg.id; selectedGoalId = "" },
          label = { Text("Growth: ${gg.title}", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        )
      }
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedTextField(
        value = budgetText,
        onValueChange = { budgetText = it.filter { ch -> ch.isDigit() || ch == '.' } },
        label = { Text("Budget ($currencySymbol)") },
        placeholder = { Text("0") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = targetDaysText,
        onValueChange = { targetDaysText = it.filter { ch -> ch.isDigit() } },
        label = { Text("Due in (days)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1f)
      )
    }
    Spacer(Modifier.height(10.dp))
    Text("Priority & Status", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      TaskPriority.entries.forEach { p ->
        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.displayName) })
      }
    }
    Spacer(Modifier.height(6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      ProjectStatus.entries.forEach { st ->
        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.displayName) })
      }
    }
    if (familyMembers.isNotEmpty()) {
      Spacer(Modifier.height(10.dp))
      Text("Project Lead", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.height(6.dp))
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        familyMembers.forEach { m ->
          FilterChip(selected = leadMemberId == m.id, onClick = { leadMemberId = m.id }, label = { Text(m.name) })
        }
      }
    }
    Spacer(Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Private Project", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text("Only visible to you", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Switch(checked = privateItem, onCheckedChange = { privateItem = it })
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskEditorDialog(
  existing: ProjectTask?,
  project: GoalProject,
  siblingTasks: List<ProjectTask>,
  allTasks: List<ProjectTask>,
  familyMembers: List<FamilyMember>,
  activeMember: FamilyMember?,
  activeUserUid: String,
  onDismiss: () -> Unit,
  onSave: (ProjectTask) -> Unit,
  onDelete: ((String) -> Unit)? = null
) {
  var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
  var titleError by remember { mutableStateOf<String?>(null) }
  var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
  var status by remember(existing) { mutableStateOf(existing?.status ?: TaskStatus.TODO) }
  var priority by remember(existing) { mutableStateOf(existing?.priority ?: TaskPriority.MEDIUM) }
  var assignedMemberId by remember(existing) { mutableStateOf(existing?.assignedMemberId?.ifBlank { activeMember?.id.orEmpty() } ?: activeMember?.id.orEmpty()) }
  var dueDaysText by remember(existing) {
    val d = existing?.dueDateEpochDay?.let { (it - LocalDate.now().toEpochDay()).coerceAtLeast(0L) }
    mutableStateOf(d?.toString() ?: "7")
  }
  var estMinutesText by remember(existing) { mutableStateOf((existing?.estimatedMinutes ?: 30).toString()) }
  val selectedDepIds = remember(existing) {
    mutableStateListOf<String>().apply { existing?.dependsOnTaskIds?.let { addAll(it) } }
  }
  val subTasks = remember(existing) {
    mutableStateListOf<TaskSubItem>().apply { existing?.subTasks?.let { addAll(it) } }
  }
  var newSubTitle by remember { mutableStateOf("") }
  val editingId = existing?.id ?: "ptask_draft_new"

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "New Project Task" else "Edit Project Task",
    subtitle = "Project: ${project.title}",
    headerTrailing = if (existing != null && onDelete != null) {
      {
        IconButton(
          onClick = { onDelete(existing.id) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_delete_task_dialog")
        ) {
          Icon(Icons.Default.Delete, contentDescription = "Delete Task", tint = MaterialTheme.colorScheme.error)
        }
      }
    } else null,
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = if (existing == null) "Add Task" else "Save Task",
        onCancel = onDismiss,
        onConfirm = {
          val clean = title.trim()
          if (clean.isBlank()) {
            titleError = "Please enter a task title."
            return@AdaptiveDialogActionFooter
          }
          val dueDays = dueDaysText.trim().toLongOrNull()
          val dueEpoch = dueDays?.let { LocalDate.now().toEpochDay() + it }
          val estMins = estMinutesText.trim().toIntOrNull()?.coerceIn(5, 10000) ?: 30
          val assigneeName = familyMembers.firstOrNull { it.id == assignedMemberId }?.name.orEmpty()
          val saved = (existing ?: ProjectTask(
            projectId = project.id,
            goalId = project.goalId,
            title = clean,
            ownerUid = project.ownerUid.ifBlank { activeUserUid },
            privateItem = project.privateItem
          )).copy(
            title = clean,
            notes = notes.trim(),
            status = status,
            priority = priority,
            assignedMemberId = assignedMemberId,
            assignedMemberName = assigneeName,
            dueDateEpochDay = dueEpoch,
            estimatedMinutes = estMins,
            dependsOnTaskIds = selectedDepIds.toList(),
            subTasks = subTasks.toList(),
            updatedAtMillis = System.currentTimeMillis()
          )
          onSave(saved)
        },
        confirmTestTag = "btn_save_task_editor"
      )
    }
  ) {
    OutlinedTextField(
      value = title,
      onValueChange = { title = it; titleError = null },
      label = { Text("Task title") },
      placeholder = { Text("e.g., Get 3 contractor quotes") },
      isError = titleError != null,
      supportingText = titleError?.let { msg -> { Text(msg) } },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("input_task_title")
    )
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
      value = notes,
      onValueChange = { notes = it },
      label = { Text("Notes (optional)") },
      minLines = 2,
      maxLines = 3,
      modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(10.dp))
    Text("Status", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(4.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      TaskStatus.entries.forEach { st ->
        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.displayName) })
      }
    }
    Spacer(Modifier.height(8.dp))
    Text("Priority", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(4.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      TaskPriority.entries.forEach { p ->
        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.displayName) })
      }
    }
    if (familyMembers.isNotEmpty()) {
      Spacer(Modifier.height(8.dp))
      Text("Assignee", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.height(4.dp))
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
          selected = assignedMemberId.isBlank(),
          onClick = { assignedMemberId = "" },
          label = { Text("Unassigned") }
        )
        familyMembers.forEach { m ->
          FilterChip(selected = assignedMemberId == m.id, onClick = { assignedMemberId = m.id }, label = { Text(m.name) })
        }
      }
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedTextField(
        value = dueDaysText,
        onValueChange = { dueDaysText = it.filter { ch -> ch.isDigit() } },
        label = { Text("Due in (days)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = estMinutesText,
        onValueChange = { estMinutesText = it.filter { ch -> ch.isDigit() } },
        label = { Text("Est. minutes") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.weight(1f)
      )
    }
    val eligibleDeps = siblingTasks.filter { candidate ->
      candidate.id != editingId &&
        !GoalProjectEngine.wouldCreateDependencyCycle(editingId, candidate.id, allTasks)
    }
    if (eligibleDeps.isNotEmpty()) {
      Spacer(Modifier.height(10.dp))
      Text("Blocked by (Dependencies)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.height(4.dp))
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        eligibleDeps.forEach { dep ->
          val chosen = dep.id in selectedDepIds
          FilterChip(
            selected = chosen,
            onClick = {
              if (chosen) selectedDepIds.remove(dep.id) else selectedDepIds.add(dep.id)
            },
            label = { Text(dep.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
          )
        }
      }
    }
    Spacer(Modifier.height(10.dp))
    Text("Subtasks (${subTasks.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(4.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = newSubTitle,
        onValueChange = { newSubTitle = it },
        placeholder = { Text("Add a subtask step...") },
        singleLine = true,
        modifier = Modifier.weight(1f)
      )
      OutlinedButton(
        onClick = {
          val clean = newSubTitle.trim()
          if (clean.isNotBlank()) {
            subTasks.add(TaskSubItem(title = clean))
            newSubTitle = ""
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize()
      ) {
        Icon(Icons.Default.Add, contentDescription = "Add subtask", modifier = Modifier.size(18.dp))
      }
    }
    subTasks.forEachIndexed { idx, sub ->
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text("• ${sub.title}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        IconButton(onClick = { subTasks.removeAt(idx) }, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Default.Close, contentDescription = "Remove subtask", modifier = Modifier.size(16.dp))
        }
      }
    }
  }
}

@Composable
fun ProjectExpenseDialog(
  projectTitle: String,
  currencySymbol: String,
  defaultPayerName: String,
  onDismiss: () -> Unit,
  onSave: (ProjectExpenseEntry) -> Unit
) {
  var title by remember { mutableStateOf("") }
  var amountText by remember { mutableStateOf("") }
  var category by remember { mutableStateOf("Materials") }
  var notes by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Log Project Expense",
    subtitle = "Project: $projectTitle",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Add Expense",
        onCancel = onDismiss,
        onConfirm = {
          val clean = title.trim()
          val amount = amountText.trim().toDoubleOrNull() ?: 0.0
          if (clean.isBlank() || amount <= 0.0) {
            error = "Enter an expense name and positive amount."
            return@AdaptiveDialogActionFooter
          }
          onSave(
            ProjectExpenseEntry(
              title = clean,
              amount = amount,
              category = category.trim().ifBlank { "General" },
              dateEpochDay = LocalDate.now().toEpochDay(),
              paidByMemberName = defaultPayerName,
              notes = notes.trim()
            )
          )
        },
        confirmTestTag = "btn_save_project_expense"
      )
    }
  ) {
    OutlinedTextField(
      value = title,
      onValueChange = { title = it; error = null },
      label = { Text("Expense item") },
      placeholder = { Text("e.g., Exterior paint & rollers") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedTextField(
        value = amountText,
        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' }; error = null },
        label = { Text("Amount ($currencySymbol)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = category,
        onValueChange = { category = it },
        label = { Text("Category") },
        singleLine = true,
        modifier = Modifier.weight(1f)
      )
    }
    if (error != null) {
      Spacer(Modifier.height(4.dp))
      Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
      value = notes,
      onValueChange = { notes = it },
      label = { Text("Notes (optional)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttachChecklistDialog(
  targetType: ChecklistLinkTargetType,
  targetTitle: String,
  targetIsPrivate: Boolean,
  attachedChecklistIds: List<String>,
  availableChecklists: List<HouseholdChecklist>,
  onDismiss: () -> Unit,
  onToggleAttach: (String) -> Unit,
  onCreateNewAndAttach: (title: String, recurrence: ChecklistRecurrence, items: List<String>) -> Unit
) {
  var newTitle by remember { mutableStateOf("") }
  var newRecurrence by remember {
    mutableStateOf(
      if (targetType == ChecklistLinkTargetType.GOAL) ChecklistRecurrence.WEEKLY else ChecklistRecurrence.ONE_TIME
    )
  }
  var newItemsRaw by remember { mutableStateOf("") }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Connect Checklists",
    subtitle = "${targetType.label}: $targetTitle",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Close",
        confirmLabel = if (newTitle.isNotBlank()) "Create & Link" else "Done",
        onCancel = onDismiss,
        onConfirm = {
          if (newTitle.isNotBlank()) {
            val items = newItemsRaw.lines().map { it.trim() }.filter { it.isNotBlank() }
              .ifEmpty { listOf("First action step") }
            onCreateNewAndAttach(newTitle.trim(), newRecurrence, items)
          }
          onDismiss()
        },
        confirmTestTag = "btn_confirm_attach_checklist"
      )
    }
  ) {
    Text("Link existing checklists", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(6.dp))
    val compatible = availableChecklists.filter { !it.isTemplate && !it.archived && (!it.privateItem || targetIsPrivate) }
    if (compatible.isEmpty()) {
      Text(
        "No matching checklists yet — create one below to link instantly.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    } else {
      compatible.forEach { list ->
        val attached = list.id in attachedChecklistIds
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (attached) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
          onClick = { onToggleAttach(list.id) }
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = if (attached) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
              contentDescription = if (attached) "Linked" else "Not linked",
              tint = if (attached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(list.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
              Text(
                "${list.completedItemCount}/${list.totalItemCount} done • ${list.recurrence.shortLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            if (attached) {
              Icon(Icons.Default.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
          }
        }
      }
    }

    Spacer(Modifier.height(14.dp))
    HorizontalDivider()
    Spacer(Modifier.height(12.dp))
    Text(
      if (targetType == ChecklistLinkTargetType.GOAL) "Or create a new Habit / Prep Checklist" else "Or create a new linked Checklist",
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(6.dp))
    OutlinedTextField(
      value = newTitle,
      onValueChange = { newTitle = it },
      label = { Text("New checklist title") },
      placeholder = { Text(if (targetType == ChecklistLinkTargetType.GOAL) "e.g., Weekly Goal Check-In" else "e.g., Supplies & Prep") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      ChecklistRecurrence.entries.forEach { rec ->
        FilterChip(selected = newRecurrence == rec, onClick = { newRecurrence = rec }, label = { Text(rec.shortLabel) })
      }
    }
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
      value = newItemsRaw,
      onValueChange = { newItemsRaw = it },
      label = { Text("Steps (one per line)") },
      placeholder = { Text("Review progress\nUpdate budget\nPick next week's focus") },
      minLines = 3,
      maxLines = 5,
      modifier = Modifier.fillMaxWidth()
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PromoteChecklistToProjectDialog(
  checklist: HouseholdChecklist,
  goals: List<HouseholdGoal>,
  onDismiss: () -> Unit,
  onConfirmPromote: (targetGoalId: String) -> Unit
) {
  var selectedGoalId by remember { mutableStateOf("") }
  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Promote to Project",
    subtitle = "Convert \"${checklist.title}\" (${checklist.items.size} items) into a full Project with Kanban tasks",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Promote to Project",
        onCancel = onDismiss,
        onConfirm = { onConfirmPromote(selectedGoalId) },
        confirmTestTag = "btn_confirm_promote_checklist"
      )
    }
  ) {
    Text(
      "Choose an optional parent Goal (the original checklist will stay linked automatically):",
      style = MaterialTheme.typography.bodyMedium
    )
    Spacer(Modifier.height(10.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      FilterChip(
        selected = selectedGoalId.isBlank(),
        onClick = { selectedGoalId = "" },
        label = { Text("Standalone Project") }
      )
      goals.filter { !it.archived }.forEach { g ->
        FilterChip(
          selected = selectedGoalId == g.id,
          onClick = { selectedGoalId = g.id },
          label = { Text(g.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        )
      }
    }
  }
}

@Composable
fun AiGoalPlannerDialog(
  aiState: GoalAiUiState,
  currencySymbol: String,
  onDismiss: () -> Unit,
  onGenerate: (prompt: String, budget: Double?, targetDateEpochDay: Long?, privateItem: Boolean) -> Unit,
  onAcceptDraft: (draft: GoalAiPlanDraft, includeChecklists: Boolean) -> Unit,
  onReset: () -> Unit,
  onAcceptAndOpenWallPoster: ((draft: GoalAiPlanDraft) -> Unit)? = null
) {
  var prompt by remember { mutableStateOf("") }
  var budgetText by remember { mutableStateOf("") }
  var daysText by remember { mutableStateOf("60") }
  var privateItem by remember { mutableStateOf(false) }
  var includeChecklists by remember { mutableStateOf(true) }

  AdaptiveFormDialog(
    onDismissRequest = {
      onReset()
      onDismiss()
    },
    title = "AI Goal & Project Planner",
    subtitle = "Turn any family or personal ambition into structured milestones, projects, tasks & habit checklists",
    footer = {
      when (aiState) {
        is GoalAiUiState.DraftReady -> {
          AdaptiveDialogActionFooter(
            cancelLabel = "Revise",
            confirmLabel = "Save Full Plan",
            onCancel = onReset,
            onConfirm = { onAcceptDraft(aiState.draft, includeChecklists) },
            confirmTestTag = "btn_accept_ai_goal_plan"
          )
        }
        is GoalAiUiState.Loading -> {
          AdaptiveDialogActionFooter(
            cancelLabel = "Cancel",
            confirmLabel = "Planning...",
            onCancel = { onReset(); onDismiss() },
            onConfirm = {},
            confirmEnabled = false
          )
        }
        else -> {
          AdaptiveDialogActionFooter(
            cancelLabel = "Cancel",
            confirmLabel = "Generate Plan",
            onCancel = onDismiss,
            onConfirm = {
              val budget = budgetText.trim().toDoubleOrNull()?.takeIf { it > 0.0 }
              val days = daysText.trim().toLongOrNull()?.coerceIn(7L, 730L)
              val targetEpoch = days?.let { LocalDate.now().toEpochDay() + it }
              onGenerate(prompt, budget, targetEpoch, privateItem)
            },
            confirmEnabled = prompt.isNotBlank(),
            confirmTestTag = "btn_generate_ai_goal_plan"
          )
        }
      }
    }
  ) {
    when (aiState) {
      is GoalAiUiState.Loading -> {
        Column(
          modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          CircularProgressIndicator()
          Text(aiState.statusMessage, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
      }
      is GoalAiUiState.DraftReady -> {
        val draft = aiState.draft
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
              Text(draft.goal.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (draft.goal.description.isNotBlank()) {
              Text(draft.goal.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
              "${draft.goal.milestones.size} milestones • ${draft.projects.size} projects • ${draft.tasks.size} tasks",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary
            )
          }
        }
        Spacer(Modifier.height(10.dp))
        if (draft.goal.milestones.isNotEmpty()) {
          Text("Milestones", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
          draft.goal.milestones.forEach { ms ->
            Text("• ${ms.title}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp))
          }
          Spacer(Modifier.height(8.dp))
        }
        draft.projects.forEach { proj ->
          val pTasks = draft.tasks.filter { it.projectId == proj.id }
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
          ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(proj.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (proj.budgetAllocated > 0.0) {
                  Text(
                    "$currencySymbol${"%.0f".format(proj.budgetAllocated)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                  )
                }
              }
              pTasks.forEach { t ->
                val depTag = if (t.dependsOnTaskIds.isNotEmpty()) " (sequenced)" else ""
                Text("  ◦ ${t.title}$depTag", style = MaterialTheme.typography.bodySmall)
              }
            }
          }
        }
        if (draft.suggestedChecklists.isNotEmpty()) {
          Spacer(Modifier.height(8.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = includeChecklists, onCheckedChange = { includeChecklists = it })
            Column {
              Text("Include ${draft.suggestedChecklists.size} connected checklist(s)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
              Text(
                draft.suggestedChecklists.joinToString(" • ") { "${it.title} (${it.recurrence.shortLabel})" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          if (onAcceptAndOpenWallPoster != null && includeChecklists) {
            Spacer(Modifier.height(6.dp))
            FilledTonalButton(
              onClick = { onAcceptAndOpenWallPoster(draft) },
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("btn_accept_ai_goal_plan_with_poster")
            ) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Save Plan & Generate Printable AI Wall Poster")
            }
          }
        }
      }
      else -> {
        if (aiState is GoalAiUiState.Error) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
          ) {
            Text(
              aiState.message,
              color = MaterialTheme.colorScheme.onErrorContainer,
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.padding(10.dp)
            )
          }
        }
        OutlinedTextField(
          value = prompt,
          onValueChange = { prompt = it },
          label = { Text("Describe your goal") },
          placeholder = { Text("e.g., Plan a 10-day family road trip under $2,500 by July") },
          minLines = 3,
          maxLines = 5,
          modifier = Modifier.fillMaxWidth().testTag("input_ai_goal_prompt")
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedTextField(
            value = budgetText,
            onValueChange = { budgetText = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text("Budget cap ($currencySymbol)") },
            placeholder = { Text("Optional") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = daysText,
            onValueChange = { daysText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Timeline (days)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Keep this AI Goal Plan private", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = privateItem, onCheckedChange = { privateItem = it })
        }
      }
    }
  }
}
