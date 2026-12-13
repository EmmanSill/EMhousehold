package com.example.familyos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.RoutineEngine
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdRoutine
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.PersonalGrowthGoal
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.Recipe
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.RoutineRecurrence
import com.example.familyos.model.RoutineStep
import com.example.familyos.model.RoutineTargetSpace
import com.example.familyos.model.RoutineTimeBlock
import com.example.familyos.model.StudyArea
import com.example.familyos.ui.components.AdaptiveDialogActionFooter
import com.example.familyos.ui.components.AdaptiveFormDialog
import java.util.UUID

data class RoutineTargetOption(
  val id: String,
  val label: String
)

data class RoutineTargetCatalog(
  val plannedMeals: List<PlannedMeal> = emptyList(),
  val recipesById: Map<String, Recipe> = emptyMap(),
  val chores: List<HouseholdChore> = emptyList(),
  val maintenanceTasks: List<MaintenanceTask> = emptyList(),
  val bodyCareRoutines: List<BodyCareRoutine> = emptyList(),
  val outfitPlans: List<OutfitPlan> = emptyList(),
  val growthGoals: List<PersonalGrowthGoal> = emptyList(),
  val studyAreas: List<StudyArea> = emptyList(),
  val projectTasks: List<ProjectTask> = emptyList(),
  val checklists: List<HouseholdChecklist> = emptyList(),
  val relationshipPeople: List<RelationshipPerson> = emptyList(),
  val calendarEvents: List<FamilyCalendarEvent> = emptyList()
) {
  fun optionsFor(space: RoutineTargetSpace): List<RoutineTargetOption> = when (space) {
    RoutineTargetSpace.GENERAL,
    RoutineTargetSpace.KITCHEN_PANTRY_CHECK,
    RoutineTargetSpace.SHOPPING_PREP -> emptyList()

    RoutineTargetSpace.KITCHEN_MEAL_PREP -> plannedMeals.take(10).map { meal ->
      val title = meal.customTitle.ifBlank { meal.recipeId?.let { recipesById[it]?.title } ?: meal.mealType.displayName }
      RoutineTargetOption(meal.id, "$title (${meal.dateString})")
    }

    RoutineTargetSpace.CHORE -> chores.filter { !it.isDeleted }.take(12).map {
      RoutineTargetOption(it.id, it.title)
    }

    RoutineTargetSpace.HOME_MAINTENANCE -> maintenanceTasks.filter {
      it.status != MaintenanceTaskStatus.COMPLETED
    }.take(12).map { RoutineTargetOption(it.id, it.title) }

    RoutineTargetSpace.BODY_CARE_RITUAL -> bodyCareRoutines.take(12).map {
      RoutineTargetOption(it.id, "${it.title} (${it.period.shortLabel})")
    }

    RoutineTargetSpace.WARDROBE_OUTFIT -> outfitPlans.take(10).map {
      RoutineTargetOption(it.id, "${it.title} (${it.dateString})")
    }

    RoutineTargetSpace.LIBRARY_STUDY -> buildList {
      growthGoals.take(6).forEach { add(RoutineTargetOption(it.id, it.title)) }
      studyAreas.take(6).forEach { add(RoutineTargetOption(it.id, it.name)) }
    }

    RoutineTargetSpace.GOAL_PROJECT_TASK -> projectTasks.filter { !it.isDone }.take(12).map {
      RoutineTargetOption(it.id, it.title)
    }

    RoutineTargetSpace.CHECKLIST -> checklists.filter { !it.archived && !it.isTemplate }.take(12).map {
      RoutineTargetOption(it.id, it.title)
    }

    RoutineTargetSpace.RELATIONSHIP_CHECKIN -> relationshipPeople.filter { !it.isDeleted }.take(12).map {
      RoutineTargetOption(it.id, it.displayName)
    }

    RoutineTargetSpace.CALENDAR_EVENT -> calendarEvents.take(10).map {
      RoutineTargetOption(it.id, "${it.title} (${it.dateString})")
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutineEditorDialog(
  existing: HouseholdRoutine?,
  familyMembers: List<FamilyMember>,
  activeMember: FamilyMember?,
  activeUserUid: String,
  targetCatalog: RoutineTargetCatalog,
  onSave: (HouseholdRoutine) -> Unit,
  onDelete: ((String) -> Unit)? = null,
  onDismiss: () -> Unit
) {
  var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
  var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
  var timeBlock by remember(existing?.id) { mutableStateOf(existing?.timeBlock ?: RoutineTimeBlock.MORNING) }
  var scheduledTime by remember(existing?.id) {
    mutableStateOf(existing?.scheduledTime ?: RoutineTimeBlock.MORNING.defaultStartTime)
  }
  var recurrence by remember(existing?.id) { mutableStateOf(existing?.recurrence ?: RoutineRecurrence.DAILY) }
  val selectedDays = remember(existing?.id) {
    mutableStateListOf<Int>().apply { addAll(existing?.daysOfWeek.orEmpty()) }
  }
  val assignedIds = remember(existing?.id) {
    mutableStateListOf<String>().apply { addAll(existing?.assignedMemberIds.orEmpty()) }
  }
  var privateItem by remember(existing?.id) { mutableStateOf(existing?.privateItem ?: false) }
  var gamificationEnabled by remember(existing?.id) { mutableStateOf(existing?.gamificationEnabled ?: true) }
  var pointsReward by remember(existing?.id) { mutableIntStateOf(existing?.pointsReward ?: 20) }
  var requiresApproval by remember(existing?.id) { mutableStateOf(existing?.requiresApproval ?: false) }

  val steps = remember(existing?.id) {
    mutableStateListOf<RoutineStep>().apply {
      if (existing != null && existing.steps.isNotEmpty()) {
        addAll(existing.steps.sortedBy { it.sortOrder })
      }
    }
  }

  // Inline new-step draft controls
  var newStepTitle by remember { mutableStateOf("") }
  var newStepNotes by remember { mutableStateOf("") }
  var newStepMinutes by remember { mutableIntStateOf(5) }
  var newStepSpace by remember { mutableStateOf(RoutineTargetSpace.GENERAL) }
  var newStepTargetId by remember { mutableStateOf("") }
  var newStepTargetLabel by remember { mutableStateOf("") }

  val dayLabels = remember {
    listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")
  }
  val spaceOptions = remember(newStepSpace, targetCatalog) { targetCatalog.optionsFor(newStepSpace) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "Create Household Routine" else "Edit Routine",
    subtitle = "Chain timed steps across Kitchen, Chores, Body Care, Wardrobe, Library & Goals",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = if (existing == null) "Create Routine" else "Save Routine",
        onCancel = onDismiss,
        onConfirm = {
          val resolvedSteps = if (steps.isEmpty() && newStepTitle.isNotBlank()) {
            listOf(
              RoutineStep(
                title = newStepTitle.trim(),
                notes = newStepNotes.trim(),
                estimatedSeconds = (newStepMinutes.coerceIn(1, 120)) * 60,
                targetSpace = newStepSpace,
                targetEntityId = newStepTargetId,
                targetLabelSnapshot = newStepTargetLabel,
                sortOrder = 0
              )
            )
          } else {
            steps.mapIndexed { idx, s -> s.copy(sortOrder = idx) }
          }
          val resolvedMembers = familyMembers.filter { it.id in assignedIds }
          val saved = HouseholdRoutine(
            id = existing?.id ?: "rtn_${UUID.randomUUID().toString().take(10)}",
            title = title.trim(),
            description = description.trim(),
            timeBlock = timeBlock,
            scheduledTime = scheduledTime.trim().ifBlank { timeBlock.defaultStartTime },
            recurrence = recurrence,
            daysOfWeek = if (recurrence == RoutineRecurrence.WEEKLY || recurrence == RoutineRecurrence.CUSTOM_DAYS) {
              selectedDays.toList().sorted()
            } else {
              emptyList()
            },
            lastResetCycleKey = existing?.lastResetCycleKey?.takeIf { it.isNotBlank() }
              ?: RoutineEngine.currentCycleKey(recurrence),
            assignedMemberIds = resolvedMembers.map { it.id },
            assignedMemberNames = resolvedMembers.map { it.name },
            steps = resolvedSteps,
            gamificationEnabled = gamificationEnabled,
            pointsReward = pointsReward.coerceIn(5, 250),
            requiresApproval = requiresApproval,
            approvalStatus = existing?.approvalStatus ?: com.example.familyos.model.RoutineApprovalStatus.NONE,
            approvedByName = existing?.approvedByName.orEmpty(),
            approvalNote = existing?.approvalNote.orEmpty(),
            streakCount = existing?.streakCount ?: 0,
            bestStreakCount = existing?.bestStreakCount ?: 0,
            lastCompletedDateString = existing?.lastCompletedDateString.orEmpty(),
            pinned = existing?.pinned ?: false,
            isTemplate = existing?.isTemplate ?: false,
            archived = existing?.archived ?: false,
            privateItem = privateItem,
            ownerMemberId = existing?.ownerMemberId?.ifBlank { activeMember?.id.orEmpty() }
              ?: activeMember?.id.orEmpty(),
            ownerMemberName = existing?.ownerMemberName?.ifBlank { activeMember?.name.orEmpty() }
              ?: activeMember?.name.orEmpty(),
            ownerUid = existing?.ownerUid?.ifBlank { activeUserUid } ?: activeUserUid,
            createdByMemberId = existing?.createdByMemberId?.ifBlank { activeMember?.id.orEmpty() }
              ?: activeMember?.id.orEmpty(),
            createdByName = existing?.createdByName?.ifBlank { activeMember?.name.orEmpty() }
              ?: activeMember?.name.orEmpty(),
            updatedAtMillis = System.currentTimeMillis()
          )
          onSave(saved)
        },
        confirmEnabled = title.isNotBlank() && (steps.isNotEmpty() || newStepTitle.isNotBlank()),
        cancelTestTag = "btn_cancel_routine_editor",
        confirmTestTag = "btn_save_routine_editor"
      )
    }
  ) {
    OutlinedTextField(
      value = title,
      onValueChange = { title = it },
      label = { Text("Routine Title") },
      placeholder = { Text("e.g., Weekday Morning Launch") },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("input_routine_title")
    )

    OutlinedTextField(
      value = description,
      onValueChange = { description = it },
      label = { Text("Purpose / Notes (optional)") },
      maxLines = 2,
      modifier = Modifier.fillMaxWidth()
    )

    Text("Time-of-Day Block", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      RoutineTimeBlock.entries.forEach { block ->
        FilterChip(
          selected = timeBlock == block,
          onClick = {
            timeBlock = block
            if (existing == null) scheduledTime = block.defaultStartTime
          },
          label = { Text(block.shortLabel) }
        )
      }
    }

    OutlinedTextField(
      value = scheduledTime,
      onValueChange = { scheduledTime = it },
      label = { Text("Target Start Time (HH:mm)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )

    Text("Recurrence & Auto-Reset", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      RoutineRecurrence.entries.forEach { rec ->
        FilterChip(
          selected = recurrence == rec,
          onClick = { recurrence = rec },
          label = { Text(rec.shortLabel) }
        )
      }
    }

    if (recurrence == RoutineRecurrence.WEEKLY || recurrence == RoutineRecurrence.CUSTOM_DAYS) {
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        dayLabels.forEach { (isoDay, label) ->
          val isChosen = isoDay in selectedDays
          FilterChip(
            selected = isChosen,
            onClick = {
              if (isChosen) selectedDays.remove(isoDay) else selectedDays.add(isoDay)
            },
            label = { Text(label) }
          )
        }
      }
    }

    if (familyMembers.isNotEmpty()) {
      Text("Assigned Household Members", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        familyMembers.forEach { member ->
          val isSelected = member.id in assignedIds
          FilterChip(
            selected = isSelected,
            onClick = {
              if (isSelected) assignedIds.remove(member.id) else assignedIds.add(member.id)
            },
            label = { Text(member.name) }
          )
        }
      }
    }

    // Privacy, Sign-Off, and Points Settings
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Private to me", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
          }
          Switch(checked = privateItem, onCheckedChange = { privateItem = it })
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Require parent sign-off", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
          }
          Switch(checked = requiresApproval, onCheckedChange = { requiresApproval = it })
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Reward points (+$pointsReward pts)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (gamificationEnabled) {
              IconButton(
                onClick = { pointsReward = (pointsReward - 5).coerceAtLeast(5) },
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease reward points")
              }
              Text("$pointsReward", fontWeight = FontWeight.Bold)
              IconButton(
                onClick = { pointsReward = (pointsReward + 5).coerceAtMost(250) },
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(Icons.Default.Add, contentDescription = "Increase reward points")
              }
            }
            Switch(checked = gamificationEnabled, onCheckedChange = { gamificationEnabled = it })
          }
        }
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    // Ordered Step Builder
    Text(
      text = "Ordered Cross-System Steps (${steps.size})",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.ExtraBold
    )

    steps.forEachIndexed { idx, step ->
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${idx + 1}. ${step.title}",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "${step.targetSpace.displayName} • ${step.estimatedMinutesRounded} min" +
                if (step.targetLabelSnapshot.isNotBlank()) " • ${step.targetLabelSnapshot}" else "",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary
            )
          }
          IconButton(
            onClick = {
              if (idx > 0) {
                val moved = steps.removeAt(idx)
                steps.add(idx - 1, moved)
              }
            },
            enabled = idx > 0
          ) {
            Icon(Icons.Default.ArrowUpward, contentDescription = "Move step up", modifier = Modifier.size(18.dp))
          }
          IconButton(
            onClick = {
              if (idx < steps.lastIndex) {
                val moved = steps.removeAt(idx)
                steps.add(idx + 1, moved)
              }
            },
            enabled = idx < steps.lastIndex
          ) {
            Icon(Icons.Default.ArrowDownward, contentDescription = "Move step down", modifier = Modifier.size(18.dp))
          }
          IconButton(onClick = { steps.removeAt(idx) }) {
            Icon(
              Icons.Default.DeleteOutline,
              contentDescription = "Remove step",
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }
    }

    // Add New Step Form
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Text("Add Step & Link System", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(
          value = newStepTitle,
          onValueChange = { newStepTitle = it },
          label = { Text("Step Title") },
          placeholder = { Text("e.g., AM Skincare, Prep Breakfast, Sweep Entry") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_routine_step_title")
        )
        OutlinedTextField(
          value = newStepNotes,
          onValueChange = { newStepNotes = it },
          label = { Text("Step Cue / Notes (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Target duration: $newStepMinutes min", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { newStepMinutes = (newStepMinutes - 1).coerceAtLeast(1) }) {
              Icon(Icons.Default.Remove, contentDescription = "Decrease minutes")
            }
            Text("${newStepMinutes}m", fontWeight = FontWeight.Bold)
            IconButton(onClick = { newStepMinutes = (newStepMinutes + 1).coerceAtMost(90) }) {
              Icon(Icons.Default.Add, contentDescription = "Increase minutes")
            }
          }
        }

        Text("Connect to FamilyOS Module", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          RoutineTargetSpace.entries.forEach { space ->
            FilterChip(
              selected = newStepSpace == space,
              onClick = {
                newStepSpace = space
                newStepTargetId = ""
                newStepTargetLabel = ""
              },
              label = { Text(space.shortBadge) }
            )
          }
        }

        if (spaceOptions.isNotEmpty()) {
          Text("Optional Specific Item in ${newStepSpace.shortBadge}", style = MaterialTheme.typography.labelSmall)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            spaceOptions.forEach { option ->
              val picked = newStepTargetId == option.id
              FilterChip(
                selected = picked,
                onClick = {
                  if (picked) {
                    newStepTargetId = ""
                    newStepTargetLabel = ""
                  } else {
                    newStepTargetId = option.id
                    newStepTargetLabel = option.label
                    if (newStepTitle.isBlank()) newStepTitle = option.label
                  }
                },
                label = { Text(option.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
              )
            }
          }
        }

        Button(
          onClick = {
            if (newStepTitle.isNotBlank()) {
              steps.add(
                RoutineStep(
                  title = newStepTitle.trim(),
                  notes = newStepNotes.trim(),
                  estimatedSeconds = (newStepMinutes.coerceIn(1, 120)) * 60,
                  targetSpace = newStepSpace,
                  targetEntityId = newStepTargetId,
                  targetLabelSnapshot = newStepTargetLabel,
                  sortOrder = steps.size
                )
              )
              newStepTitle = ""
              newStepNotes = ""
              newStepTargetId = ""
              newStepTargetLabel = ""
            }
          },
          enabled = newStepTitle.isNotBlank(),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .testTag("btn_add_routine_step")
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Add Step to Sequence")
        }
      }
    }

    if (existing != null && onDelete != null) {
      OutlinedButton(
        onClick = { onDelete(existing.id) },
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 46.dp)
          .testTag("btn_delete_routine_in_editor")
      ) {
        Icon(
          Icons.Default.DeleteOutline,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text("Delete Routine", color = MaterialTheme.colorScheme.error)
      }
    }
  }
}
