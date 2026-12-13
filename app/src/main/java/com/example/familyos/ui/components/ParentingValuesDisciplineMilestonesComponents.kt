package com.example.familyos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.familyos.model.ChildDevelopmentStage
import com.example.familyos.model.ChildTrainingMilestone
import com.example.familyos.model.DevelopmentFocusArea
import com.example.familyos.model.DisciplinePlaybookEntry
import com.example.familyos.model.DisciplineStage
import com.example.familyos.model.FamilyCoreValue

@Composable
fun CoreValuesSection(
  values: List<FamilyCoreValue>,
  onAddValue: () -> Unit,
  onEditValue: (FamilyCoreValue) -> Unit,
  onDeleteValue: (String) -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Core Family Values to Impart",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
        )
        Text(
          text = "What we stand for, how parents model it daily, and how we teach it intentionally.",
          style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
      }
      OutlinedButton(
        onClick = onAddValue,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier
          .heightIn(min = 42.dp)
          .testTag("btn_add_core_value")
      ) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Value")
      }
    }

    values.forEach { value ->
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("core_value_card_${value.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
              )
              Text(
                text = value.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
              )
            }
            Row {
              IconButton(onClick = { onEditValue(value) }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "Edit value", modifier = Modifier.size(18.dp))
              }
              IconButton(onClick = { onDeleteValue(value.id) }, modifier = Modifier.size(36.dp)) {
                Icon(
                  Icons.Default.Delete,
                  contentDescription = "Delete value",
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }

          if (value.tagline.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            ) {
              Text(
                text = "\"${value.tagline}\"",
                style = MaterialTheme.typography.bodySmall.copy(
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
              )
            }
          }

          if (value.whyItMatters.isNotBlank()) {
            LabeledGuideRow("Why It Matters", value.whyItMatters)
          }
          if (value.howParentsModel.isNotBlank()) {
            LabeledGuideRow("How Parents Model It", value.howParentsModel)
          }
          if (value.teachingPrompts.isNotBlank()) {
            LabeledGuideRow("Everyday Teaching Prompts", value.teachingPrompts)
          }
          if (value.characterFruit.isNotBlank()) {
            LabeledGuideRow("Target Character Fruit", value.characterFruit)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalmDisciplineSection(
  entries: List<DisciplinePlaybookEntry>,
  onAddEntry: () -> Unit,
  onEditEntry: (DisciplinePlaybookEntry) -> Unit,
  onDeleteEntry: (String) -> Unit,
  onToggleAligned: (String) -> Unit
) {
  var selectedStage by remember { mutableStateOf<DisciplineStage?>(null) }
  val filtered = remember(entries, selectedStage) {
    if (selectedStage == null) entries else entries.filter { it.stage == selectedStage }
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Calm Discipline & Correction Playbook",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
        )
        Text(
          text = "Parent-aligned boundaries, calm coaching scripts, logical consequences, and repair.",
          style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
      }
      OutlinedButton(
        onClick = onAddEntry,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier
          .heightIn(min = 42.dp)
          .testTag("btn_add_discipline_entry")
      ) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Rule")
      }
    }

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      FilterChip(
        selected = selectedStage == null,
        onClick = { selectedStage = null },
        label = { Text("All (${entries.size})") }
      )
      DisciplineStage.entries.forEach { st ->
        FilterChip(
          selected = selectedStage == st,
          onClick = { selectedStage = st },
          label = { Text(st.shortLabel) }
        )
      }
    }

    filtered.forEach { entry ->
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("discipline_card_${entry.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Balance,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp)
                )
                Text(
                  text = entry.boundaryTitle,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
              }
              FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                  Text(
                    entry.stage.shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                  )
                }
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = if (entry.parentAligned) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Icon(
                      imageVector = if (entry.parentAligned) Icons.Default.Verified else Icons.Default.Handshake,
                      contentDescription = null,
                      modifier = Modifier.size(12.dp)
                    )
                    Text(
                      text = if (entry.parentAligned) "Parents Aligned" else "Review Together",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    )
                  }
                }
              }
            }
            Row {
              IconButton(onClick = { onEditEntry(entry) }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "Edit discipline rule", modifier = Modifier.size(18.dp))
              }
              IconButton(onClick = { onDeleteEntry(entry.id) }, modifier = Modifier.size(36.dp)) {
                Icon(
                  Icons.Default.Delete,
                  contentDescription = "Delete discipline rule",
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }

          if (entry.calmScript.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "CALM COACHING SCRIPT",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.ExtraBold
                  )
                )
                Text(
                  text = "\"${entry.calmScript}\"",
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                )
              }
            }
          }

          if (entry.logicalConsequence.isNotBlank()) {
            LabeledGuideRow("Natural / Logical Consequence", entry.logicalConsequence)
          }
          if (entry.repairAndRestoreStep.isNotBlank()) {
            LabeledGuideRow("Repair & Restore Connection", entry.repairAndRestoreStep)
          }
          if (entry.notes.isNotBlank()) {
            LabeledGuideRow("Parent Alignment Note", entry.notes)
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(
              onClick = { onToggleAligned(entry.id) },
              modifier = Modifier.testTag("btn_toggle_align_${entry.id}")
            ) {
              Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(if (entry.parentAligned) "Mark Needs Review" else "Confirm Parent Alignment")
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrainingMilestonesSection(
  milestones: List<ChildTrainingMilestone>,
  onToggleMastered: (String) -> Unit,
  onAddMilestone: () -> Unit,
  onEditMilestone: (ChildTrainingMilestone) -> Unit,
  onDeleteMilestone: (String) -> Unit
) {
  var selectedStage by remember { mutableStateOf(ChildDevelopmentStage.INFANT_0_1) }
  var selectedFocus by remember { mutableStateOf<DevelopmentFocusArea?>(null) }

  val stageItems = remember(milestones, selectedStage) {
    milestones.filter { it.stage == selectedStage }
  }
  val filtered = remember(stageItems, selectedFocus) {
    if (selectedFocus == null) stageItems else stageItems.filter { it.focusArea == selectedFocus }
  }
  val masteredInStage = stageItems.count { it.mastered }
  val progress = if (stageItems.isEmpty()) 0f else masteredInStage.toFloat() / stageItems.size.toFloat()

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Age-by-Age Training Roadmap",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
        )
        Text(
          text = "Intentional life skills, character, and emotional habits from infant to launch.",
          style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
      }
      OutlinedButton(
        onClick = onAddMilestone,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier
          .heightIn(min = 42.dp)
          .testTag("btn_add_milestone")
      ) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Milestone")
      }
    }

    // Stage Selector
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      ChildDevelopmentStage.entries.forEach { st ->
        FilterChip(
          selected = selectedStage == st,
          onClick = { selectedStage = st },
          label = { Text("${st.shortLabel} (${st.ageRange})") },
          modifier = Modifier.testTag("chip_stage_${st.name.lowercase()}")
        )
      }
    }

    // Stage Progress Banner
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
    ) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "${selectedStage.displayName} (${selectedStage.ageRange})",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
          )
          Text(
            text = "$masteredInStage / ${stageItems.size} practiced",
            style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
          )
        }
        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
        )
      }
    }

    // Focus Area Filter
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      FilterChip(
        selected = selectedFocus == null,
        onClick = { selectedFocus = null },
        label = { Text("All Areas") }
      )
      DevelopmentFocusArea.entries.forEach { area ->
        FilterChip(
          selected = selectedFocus == area,
          onClick = { selectedFocus = area },
          label = { Text(area.shortLabel) }
        )
      }
    }

    filtered.forEach { milestone ->
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("milestone_card_${milestone.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp),
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          IconButton(
            onClick = { onToggleMastered(milestone.id) },
            modifier = Modifier.testTag("toggle_milestone_${milestone.id}")
          ) {
            Icon(
              imageVector = if (milestone.mastered) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
              contentDescription = if (milestone.mastered) "Mark in progress" else "Mark mastered",
              tint = if (milestone.mastered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Column(
            modifier = Modifier
              .weight(1f)
              .padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
              Text(
                milestone.focusArea.displayName,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
              )
            }
            Text(
              text = milestone.title,
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
            )
            if (milestone.coachingTip.isNotBlank()) {
              Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Top) {
                Icon(
                  imageVector = Icons.Default.AutoAwesome,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier
                    .padding(top = 2.dp)
                    .size(13.dp)
                )
                Text(
                  text = milestone.coachingTip,
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
              }
            }
          }
          Column {
            IconButton(onClick = { onEditMilestone(milestone) }, modifier = Modifier.size(36.dp)) {
              Icon(Icons.Default.Edit, contentDescription = "Edit milestone", modifier = Modifier.size(17.dp))
            }
            IconButton(onClick = { onDeleteMilestone(milestone.id) }, modifier = Modifier.size(36.dp)) {
              Icon(
                Icons.Default.Delete,
                contentDescription = "Delete milestone",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(17.dp)
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LabeledGuideRow(label: String, body: String) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = label.uppercase(),
      style = MaterialTheme.typography.labelSmall.copy(
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.ExtraBold
      )
    )
    Text(
      text = body,
      style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface)
    )
  }
}

@Composable
fun CoreValueEditorDialog(
  existing: FamilyCoreValue?,
  onDismiss: () -> Unit,
  onSave: (FamilyCoreValue) -> Unit
) {
  var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
  var tagline by remember(existing) { mutableStateOf(existing?.tagline.orEmpty()) }
  var whyItMatters by remember(existing) { mutableStateOf(existing?.whyItMatters.orEmpty()) }
  var howParentsModel by remember(existing) { mutableStateOf(existing?.howParentsModel.orEmpty()) }
  var teachingPrompts by remember(existing) { mutableStateOf(existing?.teachingPrompts.orEmpty()) }
  var characterFruit by remember(existing) { mutableStateOf(existing?.characterFruit.orEmpty()) }

  SafeAreaDialogHost(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 520.dp)
        .padding(16.dp),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = if (existing == null) "Add Core Family Value" else "Edit Core Value",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
          )
          IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
        }
        HorizontalDivider()
        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Value Title (e.g., Honesty & Integrity)") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_value_title")
          )
          OutlinedTextField(
            value = tagline,
            onValueChange = { tagline = it },
            label = { Text("Family Motto / Tagline") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = whyItMatters,
            onValueChange = { whyItMatters = it },
            label = { Text("Why It Matters") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = howParentsModel,
            onValueChange = { howParentsModel = it },
            label = { Text("How Husband, Wife, or Guardians Model It Daily") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = teachingPrompts,
            onValueChange = { teachingPrompts = it },
            label = { Text("Everyday Teaching Prompts & Habits") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = characterFruit,
            onValueChange = { characterFruit = it },
            label = { Text("Target Character Fruit") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
        }
        HorizontalDivider()
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
          TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
          Button(
            onClick = {
              onSave(
                (existing ?: FamilyCoreValue()).copy(
                  title = title.trim(),
                  tagline = tagline.trim(),
                  whyItMatters = whyItMatters.trim(),
                  howParentsModel = howParentsModel.trim(),
                  teachingPrompts = teachingPrompts.trim(),
                  characterFruit = characterFruit.trim()
                )
              )
            },
            enabled = title.isNotBlank(),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_save_core_value")
          ) {
            Text("Save")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisciplineEntryEditorDialog(
  existing: DisciplinePlaybookEntry?,
  onDismiss: () -> Unit,
  onSave: (DisciplinePlaybookEntry) -> Unit
) {
  var boundaryTitle by remember(existing) { mutableStateOf(existing?.boundaryTitle.orEmpty()) }
  var stage by remember(existing) { mutableStateOf(existing?.stage ?: DisciplineStage.ALL_AGES) }
  var calmScript by remember(existing) { mutableStateOf(existing?.calmScript.orEmpty()) }
  var logicalConsequence by remember(existing) { mutableStateOf(existing?.logicalConsequence.orEmpty()) }
  var repairStep by remember(existing) { mutableStateOf(existing?.repairAndRestoreStep.orEmpty()) }
  var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }

  SafeAreaDialogHost(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 520.dp)
        .padding(16.dp),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = if (existing == null) "Add Discipline Playbook Entry" else "Edit Discipline Guideline",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
          )
          IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
        }
        HorizontalDivider()
        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedTextField(
            value = boundaryTitle,
            onValueChange = { boundaryTitle = it },
            label = { Text("Boundary / Situation") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_discipline_title")
          )
          Text("Age Stage", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DisciplineStage.entries.forEach { st ->
              FilterChip(
                selected = stage == st,
                onClick = { stage = st },
                label = { Text(st.shortLabel) }
              )
            }
          }
          OutlinedTextField(
            value = calmScript,
            onValueChange = { calmScript = it },
            label = { Text("Calm Parent Coaching Script") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = logicalConsequence,
            onValueChange = { logicalConsequence = it },
            label = { Text("Age-Appropriate Natural / Logical Consequence") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = repairStep,
            onValueChange = { repairStep = it },
            label = { Text("Repair & Restoration Step") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Parent Alignment Note (Optional)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
        }
        HorizontalDivider()
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
          TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
          Button(
            onClick = {
              onSave(
                (existing ?: DisciplinePlaybookEntry()).copy(
                  stage = stage,
                  boundaryTitle = boundaryTitle.trim(),
                  calmScript = calmScript.trim(),
                  logicalConsequence = logicalConsequence.trim(),
                  repairAndRestoreStep = repairStep.trim(),
                  notes = notes.trim()
                )
              )
            },
            enabled = boundaryTitle.isNotBlank(),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_save_discipline_entry")
          ) {
            Text("Save")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrainingMilestoneEditorDialog(
  existing: ChildTrainingMilestone?,
  onDismiss: () -> Unit,
  onSave: (ChildTrainingMilestone) -> Unit
) {
  var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
  var stage by remember(existing) { mutableStateOf(existing?.stage ?: ChildDevelopmentStage.INFANT_0_1) }
  var focusArea by remember(existing) { mutableStateOf(existing?.focusArea ?: DevelopmentFocusArea.CHARACTER) }
  var coachingTip by remember(existing) { mutableStateOf(existing?.coachingTip.orEmpty()) }

  SafeAreaDialogHost(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 520.dp)
        .padding(16.dp),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = if (existing == null) "Add Training Milestone" else "Edit Training Milestone",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
          )
          IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
        }
        HorizontalDivider()
        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Skill or Character Milestone") },
            minLines = 2,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_milestone_title")
          )
          Text("Age Stage", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ChildDevelopmentStage.entries.forEach { st ->
              FilterChip(
                selected = stage == st,
                onClick = { stage = st },
                label = { Text(st.shortLabel) }
              )
            }
          }
          Text("Focus Area", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DevelopmentFocusArea.entries.forEach { area ->
              FilterChip(
                selected = focusArea == area,
                onClick = { focusArea = area },
                label = { Text(area.shortLabel) }
              )
            }
          }
          OutlinedTextField(
            value = coachingTip,
            onValueChange = { coachingTip = it },
            label = { Text("Parent Coaching Tip") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
        }
        HorizontalDivider()
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
          TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
          Button(
            onClick = {
              onSave(
                (existing ?: ChildTrainingMilestone()).copy(
                  stage = stage,
                  focusArea = focusArea,
                  title = title.trim(),
                  coachingTip = coachingTip.trim()
                )
              )
            },
            enabled = title.isNotBlank(),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_save_milestone")
          ) {
            Text("Save")
          }
        }
      }
    }
  }
}
