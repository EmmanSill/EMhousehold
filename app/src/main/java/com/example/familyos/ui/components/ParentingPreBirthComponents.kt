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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Sync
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.RolesAndParentingPrintRenderer
import com.example.familyos.model.BabyBudgetCategory
import com.example.familyos.model.PreBirthBudgetItem
import com.example.familyos.model.PreBirthChecklistItem
import com.example.familyos.model.PreBirthPhase
import com.example.familyos.model.RolesAndParentingSummary
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreBirthChecklistSection(
  items: List<PreBirthChecklistItem>,
  summary: RolesAndParentingSummary,
  expectedDueDateLabel: String,
  lastChecklistSyncMillis: Long,
  onToggleItem: (String) -> Unit,
  onAddItem: () -> Unit,
  onEditItem: (PreBirthChecklistItem) -> Unit,
  onDeleteItem: (String) -> Unit,
  onEditJourneyHeader: () -> Unit,
  onSyncToChecklistsHub: () -> Unit,
  onOpenChecklistsHub: () -> Unit
) {
  var selectedPhase by remember { mutableStateOf<PreBirthPhase?>(null) }
  val filtered = remember(items, selectedPhase) {
    if (selectedPhase == null) items else items.filter { it.phase == selectedPhase }
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Readiness Progress & Checklists Hub Bridge Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Pre-Birth Readiness Checklist",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = if (expectedDueDateLabel.isNotBlank()) {
                "Target Arrival: $expectedDueDateLabel • ${summary.preBirthCompletedCount}/${summary.preBirthTotalCount} ready"
              } else {
                "${summary.preBirthCompletedCount} of ${summary.preBirthTotalCount} essentials ready before baby arrives"
              },
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
          TextButton(onClick = onEditJourneyHeader) {
            Text(if (expectedDueDateLabel.isBlank()) "Set Due Date" else "Edit Date")
          }
        }

        LinearProgressIndicator(
          progress = { (summary.preBirthReadinessPercent / 100f).coerceIn(0f, 1f) },
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = onSyncToChecklistsHub,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
              .heightIn(min = 42.dp)
              .testTag("btn_sync_prebirth_checklists")
          ) {
            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              if (lastChecklistSyncMillis > 0L) "Update in Checklists Hub" else "Sync to Checklists Hub",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
          }
          OutlinedButton(
            onClick = onOpenChecklistsHub,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
              .heightIn(min = 42.dp)
              .testTag("btn_open_checklists_from_parenting")
          ) {
            Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Open Checklists", style = MaterialTheme.typography.labelMedium)
          }
          OutlinedButton(
            onClick = onAddItem,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
              .heightIn(min = 42.dp)
              .testTag("btn_add_prebirth_item")
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Item", style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }

    // Phase filter chips
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      FilterChip(
        selected = selectedPhase == null,
        onClick = { selectedPhase = null },
        label = { Text("All (${items.size})") }
      )
      PreBirthPhase.entries.forEach { phase ->
        val count = items.count { it.phase == phase }
        FilterChip(
          selected = selectedPhase == phase,
          onClick = { selectedPhase = phase },
          label = { Text("${phase.shortLabel} ($count)") }
        )
      }
    }

    // Checklist Items
    filtered.forEach { item ->
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("prebirth_item_${item.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
          containerColor = if (item.completed) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
          } else {
            MaterialTheme.colorScheme.surface
          }
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 10.dp),
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          IconButton(
            onClick = { onToggleItem(item.id) },
            modifier = Modifier.testTag("toggle_prebirth_${item.id}")
          ) {
            Icon(
              imageVector = if (item.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
              contentDescription = if (item.completed) "Mark incomplete" else "Mark complete",
              tint = if (item.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Column(
            modifier = Modifier
              .weight(1f)
              .padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Text(
              text = item.title,
              style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold,
                textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
              )
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
              ) {
                Text(
                  text = item.phase.shortLabel,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }
              if (item.dueTarget.isNotBlank()) {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                  Text(
                    text = item.dueTarget,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                  )
                }
              }
              if (item.assignedToName.isNotBlank()) {
                Text(
                  text = "Owner: ${item.assignedToName}",
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary)
                )
              }
            }
            if (item.notes.isNotBlank()) {
              Text(
                text = item.notes,
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            }
          }
          Column {
            IconButton(onClick = { onEditItem(item) }, modifier = Modifier.size(38.dp)) {
              Icon(Icons.Default.Edit, contentDescription = "Edit checklist item", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { onDeleteItem(item.id) }, modifier = Modifier.size(38.dp)) {
              Icon(
                Icons.Default.Delete,
                contentDescription = "Delete checklist item",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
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
fun PreBirthBudgetSection(
  items: List<PreBirthBudgetItem>,
  summary: RolesAndParentingSummary,
  lastFinanceSyncMillis: Long,
  onAddBudgetItem: () -> Unit,
  onEditBudgetItem: (PreBirthBudgetItem) -> Unit,
  onDeleteBudgetItem: (String) -> Unit,
  onQuickSave: (String, Long) -> Unit,
  onTogglePurchased: (String) -> Unit,
  onSyncToFinance: () -> Unit,
  onOpenFinanceHub: () -> Unit
) {
  var selectedCategory by remember { mutableStateOf<BabyBudgetCategory?>(null) }
  val filtered = remember(items, selectedCategory) {
    if (selectedCategory == null) items else items.filter { it.category == selectedCategory }
  }
  val gapCents = (summary.budgetEstimatedCents - summary.budgetSavedCents).coerceAtLeast(0L)

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Budget Readiness Summary + Finance Hub Bridge Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "Pre-Birth & Early Child Budget",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          BudgetKpiPill(
            label = "Estimated",
            value = RolesAndParentingPrintRenderer.formatMoney(summary.budgetEstimatedCents),
            modifier = Modifier.weight(1f)
          )
          BudgetKpiPill(
            label = "Saved",
            value = RolesAndParentingPrintRenderer.formatMoney(summary.budgetSavedCents),
            modifier = Modifier.weight(1f)
          )
          BudgetKpiPill(
            label = "Remaining",
            value = RolesAndParentingPrintRenderer.formatMoney(gapCents),
            modifier = Modifier.weight(1f)
          )
        }

        LinearProgressIndicator(
          progress = { (summary.budgetFundedPercent / 100f).coerceIn(0f, 1f) },
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
        )
        Text(
          text = "${summary.budgetFundedPercent}% funded • Spent so far: ${RolesAndParentingPrintRenderer.formatMoney(summary.budgetSpentCents)}",
          style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = onSyncToFinance,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
              .heightIn(min = 42.dp)
              .testTag("btn_sync_prebirth_finance")
          ) {
            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              if (lastFinanceSyncMillis > 0L) "Update Finance Goal" else "Sync to Finance Hub",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
          }
          OutlinedButton(
            onClick = onOpenFinanceHub,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
              .heightIn(min = 42.dp)
              .testTag("btn_open_finance_from_parenting")
          ) {
            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Open Finance", style = MaterialTheme.typography.labelMedium)
          }
          OutlinedButton(
            onClick = onAddBudgetItem,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
              .heightIn(min = 42.dp)
              .testTag("btn_add_prebirth_budget")
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Line", style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }

    // Category filter chips
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      FilterChip(
        selected = selectedCategory == null,
        onClick = { selectedCategory = null },
        label = { Text("All (${items.size})") }
      )
      BabyBudgetCategory.entries.forEach { cat ->
        val count = items.count { it.category == cat }
        FilterChip(
          selected = selectedCategory == cat,
          onClick = { selectedCategory = cat },
          label = { Text("${cat.shortLabel} ($count)") }
        )
      }
    }

    // Budget line cards
    filtered.forEach { line ->
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("prebirth_budget_${line.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = line.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold)
              )
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                  Text(
                    line.category.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                  )
                }
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = if (line.purchased) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                ) {
                  Text(
                    if (line.purchased) "Purchased ✓" else line.priorityLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                  )
                }
              }
            }
            Row {
              IconButton(onClick = { onEditBudgetItem(line) }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "Edit budget line", modifier = Modifier.size(18.dp))
              }
              IconButton(onClick = { onDeleteBudgetItem(line.id) }, modifier = Modifier.size(36.dp)) {
                Icon(
                  Icons.Default.Delete,
                  contentDescription = "Delete budget line",
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              "Est: ${RolesAndParentingPrintRenderer.formatMoney(line.estimatedCents)}",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
              "Saved: ${RolesAndParentingPrintRenderer.formatMoney(line.savedCents)}",
              style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            )
            Text(
              "Left: ${RolesAndParentingPrintRenderer.formatMoney(line.remainingToSaveCents)}",
              style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }

          LinearProgressIndicator(
            progress = { line.fundedFraction },
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(3.dp))
          )

          if (line.notes.isNotBlank()) {
            Text(
              text = line.notes,
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            OutlinedButton(
              onClick = { onQuickSave(line.id, 5_000L) },
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier.heightIn(min = 38.dp)
            ) {
              Text("+$50 Saved", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
              onClick = { onQuickSave(line.id, 10_000L) },
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier.heightIn(min = 38.dp)
            ) {
              Text("+$100 Saved", style = MaterialTheme.typography.labelSmall)
            }
            TextButton(
              onClick = { onTogglePurchased(line.id) },
              modifier = Modifier.heightIn(min = 38.dp)
            ) {
              Text(if (line.purchased) "Mark Unpurchased" else "Mark Purchased")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BudgetKpiPill(
  label: String,
  value: String,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
      )
      Text(
        text = value,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreBirthChecklistEditorDialog(
  existing: PreBirthChecklistItem?,
  onDismiss: () -> Unit,
  onSave: (PreBirthChecklistItem) -> Unit
) {
  var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
  var phase by remember(existing) { mutableStateOf(existing?.phase ?: PreBirthPhase.EARLY_PLANNING) }
  var dueTarget by remember(existing) { mutableStateOf(existing?.dueTarget.orEmpty()) }
  var assignedTo by remember(existing) { mutableStateOf(existing?.assignedToName.orEmpty()) }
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
            text = if (existing == null) "Add Pre-Birth Checklist Item" else "Edit Pre-Birth Item",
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
            label = { Text("Task / Preparation Step") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_prebirth_title")
          )
          Text("Phase", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PreBirthPhase.entries.forEach { p ->
              FilterChip(
                selected = phase == p,
                onClick = { phase = p },
                label = { Text(p.shortLabel) }
              )
            }
          }
          OutlinedTextField(
            value = dueTarget,
            onValueChange = { dueTarget = it },
            label = { Text("Target Timeline (e.g., Month 7, Week 36)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = assignedTo,
            onValueChange = { assignedTo = it },
            label = { Text("Lead Parent / Guardian (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Details & Checklist Notes") },
            minLines = 2,
            maxLines = 4,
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
                (existing ?: PreBirthChecklistItem()).copy(
                  phase = phase,
                  title = title.trim(),
                  dueTarget = dueTarget.trim(),
                  assignedToName = assignedTo.trim(),
                  notes = notes.trim()
                )
              )
            },
            enabled = title.isNotBlank(),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_save_prebirth_item")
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
fun PreBirthBudgetEditorDialog(
  existing: PreBirthBudgetItem?,
  onDismiss: () -> Unit,
  onSave: (PreBirthBudgetItem) -> Unit
) {
  var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
  var category by remember(existing) { mutableStateOf(existing?.category ?: BabyBudgetCategory.NURSERY_SLEEP) }
  var estimatedText by remember(existing) {
    mutableStateOf(if (existing != null) String.format("%.2f", existing.estimatedCents / 100.0) else "")
  }
  var savedText by remember(existing) {
    mutableStateOf(if (existing != null) String.format("%.2f", existing.savedCents / 100.0) else "0.00")
  }
  var spentText by remember(existing) {
    mutableStateOf(if (existing != null) String.format("%.2f", existing.spentCents / 100.0) else "0.00")
  }
  var priority by remember(existing) { mutableStateOf(existing?.priorityLabel ?: "Essential") }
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
            text = if (existing == null) "Add Pre-Birth Budget Line" else "Edit Budget Line",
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
            label = { Text("Budget Item Name") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_budget_title")
          )
          Text("Category", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BabyBudgetCategory.entries.forEach { cat ->
              FilterChip(
                selected = category == cat,
                onClick = { category = cat },
                label = { Text(cat.shortLabel) }
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = estimatedText,
              onValueChange = { estimatedText = it },
              label = { Text("Estimated ($)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
              value = savedText,
              onValueChange = { savedText = it },
              label = { Text("Saved ($)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = spentText,
              onValueChange = { spentText = it },
              label = { Text("Spent ($)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
              value = priority,
              onValueChange = { priority = it },
              label = { Text("Priority") },
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
          }
          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes / Brand / Research") },
            minLines = 2,
            maxLines = 4,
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
              val estCents = ((estimatedText.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong().coerceAtLeast(0L)
              val savCents = ((savedText.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong().coerceAtLeast(0L)
              val spCents = ((spentText.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong().coerceAtLeast(0L)
              onSave(
                (existing ?: PreBirthBudgetItem()).copy(
                  category = category,
                  title = title.trim(),
                  estimatedCents = estCents,
                  savedCents = savCents,
                  spentCents = spCents,
                  priorityLabel = priority.trim().ifBlank { "Essential" },
                  notes = notes.trim()
                )
              )
            },
            enabled = title.isNotBlank(),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_save_prebirth_budget")
          ) {
            Text("Save")
          }
        }
      }
    }
  }
}

@Composable
fun ParentingJourneyHeaderDialog(
  initialTitle: String,
  initialDueDate: String,
  onDismiss: () -> Unit,
  onSave: (String, String) -> Unit
) {
  var title by remember(initialTitle) { mutableStateOf(initialTitle) }
  var dueDate by remember(initialDueDate) { mutableStateOf(initialDueDate) }

  SafeAreaDialogHost(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 480.dp)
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
            text = "Parenting Plan Details",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
          )
          IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
        }
        HorizontalDivider()
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Plan Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = dueDate,
            onValueChange = { dueDate = it },
            label = { Text("Expected Arrival / Target Date") },
            placeholder = { Text("e.g., October 2026 or In Planning") },
            singleLine = true,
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
            onClick = { onSave(title, dueDate) },
            modifier = Modifier.heightIn(min = 48.dp)
          ) {
            Text("Save")
          }
        }
      }
    }
  }
}
