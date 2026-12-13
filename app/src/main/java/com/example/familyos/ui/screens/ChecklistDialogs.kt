package com.example.familyos.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.familyos.domain.ChecklistEngine
import com.example.familyos.model.ChecklistAiUiState
import com.example.familyos.model.ChecklistCategory
import com.example.familyos.model.ChecklistItem
import com.example.familyos.model.ChecklistLinkedSpace
import com.example.familyos.model.ChecklistRecurrence
import com.example.familyos.model.ChecklistSection
import com.example.familyos.model.ChecklistSubItem
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.ui.components.AdaptiveDialogActionFooter
import com.example.familyos.ui.components.AdaptiveFormDialog
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChecklistEditorDialog(
  existing: HouseholdChecklist?,
  familyMembers: List<FamilyMember>,
  activeMember: FamilyMember?,
  activeUserUid: String,
  onDismiss: () -> Unit,
  onSave: (HouseholdChecklist) -> Unit,
  onDelete: ((String) -> Unit)? = null
) {
  var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
  var titleError by remember { mutableStateOf<String?>(null) }
  var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
  var category by remember(existing) { mutableStateOf(existing?.category ?: ChecklistCategory.ROUTINE) }
  var linkedSpace by remember(existing) { mutableStateOf(existing?.linkedSpace ?: ChecklistLinkedSpace.NONE) }
  var privateItem by remember(existing) { mutableStateOf(existing?.privateItem ?: false) }
  var isTemplate by remember(existing) { mutableStateOf(existing?.isTemplate ?: false) }
  var pinned by remember(existing) { mutableStateOf(existing?.pinned ?: false) }
  var recurrence by remember(existing) { mutableStateOf(existing?.recurrence ?: ChecklistRecurrence.ONE_TIME) }
  var resetTime by remember(existing) { mutableStateOf(existing?.resetTime?.ifBlank { "06:00" } ?: "06:00") }
  var gamificationEnabled by remember(existing) { mutableStateOf(existing?.gamificationEnabled ?: false) }
  var pointsReward by remember(existing) { mutableIntStateOf(existing?.pointsReward ?: 20) }
  var requiresApproval by remember(existing) { mutableStateOf(existing?.requiresApproval ?: false) }

  val sections = remember(existing) {
    mutableStateListOf<ChecklistSection>().apply {
      val seed = existing?.sections?.takeIf { it.isNotEmpty() }
        ?: listOf(ChecklistSection(id = "sec_default", title = "Checklist Items"))
      addAll(seed)
    }
  }
  val items = remember(existing) {
    mutableStateListOf<ChecklistItem>().apply {
      existing?.items?.let { addAll(it) }
    }
  }

  var newSectionTitle by remember { mutableStateOf("") }
  var selectedSectionId by remember(existing) {
    mutableStateOf(existing?.sections?.firstOrNull()?.id ?: "sec_default")
  }
  var quickItemTitle by remember { mutableStateOf("") }
  var quickItemDueTime by remember { mutableStateOf("") }
  var quickItemSubItemsCsv by remember { mutableStateOf("") }
  var quickItemRequirePhoto by remember { mutableStateOf(false) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "New Checklist" else "Edit Checklist",
    subtitle = "Configure recurrence, sharing privacy, streaks, and grouped items",
    headerTrailing = if (existing != null && onDelete != null) {
      {
        IconButton(
          onClick = { onDelete(existing.id) },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("btn_delete_checklist_dialog")
        ) {
          Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = "Delete Checklist",
            tint = MaterialTheme.colorScheme.error
          )
        }
      }
    } else null,
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = if (existing == null) "Create List" else "Save Changes",
        onCancel = onDismiss,
        onConfirm = {
          val cleanTitle = title.trim()
          if (cleanTitle.isBlank()) {
            titleError = "Please enter a checklist title."
            return@AdaptiveDialogActionFooter
          }
          val finalSections = sections.toList().ifEmpty {
            listOf(ChecklistSection(id = "sec_default", title = "Checklist Items"))
          }
          val fallbackSecId = finalSections.first().id
          val finalItems = items.toList().mapIndexed { idx, item ->
            val validSec = if (finalSections.any { it.id == item.sectionId }) item.sectionId else fallbackSecId
            item.copy(sectionId = validSec, sortOrder = idx)
          }
          val saved = (existing ?: HouseholdChecklist(
            title = cleanTitle,
            ownerMemberId = activeMember?.id.orEmpty(),
            ownerMemberName = activeMember?.name.orEmpty(),
            ownerUid = activeUserUid,
            createdByMemberId = activeMember?.id.orEmpty(),
            createdByName = activeMember?.name.orEmpty()
          )).copy(
            title = cleanTitle,
            description = description.trim(),
            category = category,
            linkedSpace = linkedSpace,
            pinned = pinned,
            isTemplate = isTemplate,
            privateItem = privateItem,
            recurrence = recurrence,
            resetTime = resetTime.trim().ifBlank { "06:00" },
            lastResetCycleKey = existing?.lastResetCycleKey?.ifBlank {
              ChecklistEngine.currentCycleKey(recurrence)
            } ?: ChecklistEngine.currentCycleKey(recurrence),
            gamificationEnabled = gamificationEnabled,
            pointsReward = pointsReward.coerceIn(5, 500),
            requiresApproval = requiresApproval,
            sections = finalSections,
            items = finalItems,
            updatedAtMillis = System.currentTimeMillis()
          )
          onSave(saved)
        },
        cancelTestTag = "btn_cancel_checklist_editor",
        confirmTestTag = "btn_save_checklist_editor"
      )
    }
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      OutlinedTextField(
        value = title,
        onValueChange = {
          title = it
          if (titleError != null) titleError = null
        },
        label = { Text("Checklist Title *") },
        placeholder = { Text("e.g., Weekend Trip Packing, Kids Morning Launch") },
        singleLine = true,
        isError = titleError != null,
        supportingText = titleError?.let { err -> { Text(err) } },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_checklist_title")
      )

      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text("Description / Notes") },
        placeholder = { Text("Short context for household members") },
        maxLines = 2,
        modifier = Modifier.fillMaxWidth()
      )

      Text(
        text = "Category",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        ChecklistCategory.entries.forEach { cat ->
          FilterChip(
            selected = category == cat,
            onClick = { category = cat },
            label = { Text(cat.shortLabel) }
          )
        }
      }

      Text(
        text = "Linked Household Space",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        ChecklistLinkedSpace.entries.forEach { sp ->
          FilterChip(
            selected = linkedSpace == sp,
            onClick = { linkedSpace = sp },
            label = { Text(sp.displayName) }
          )
        }
      }

      Text(
        text = "Auto-Reset Schedule",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        ChecklistRecurrence.entries.forEach { rec ->
          FilterChip(
            selected = recurrence == rec,
            onClick = { recurrence = rec },
            label = { Text(rec.shortLabel) }
          )
        }
      }

      if (recurrence != ChecklistRecurrence.ONE_TIME) {
        OutlinedTextField(
          value = resetTime,
          onValueChange = { resetTime = it },
          label = { Text("Cycle Reset Time (HH:mm)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          ToggleSettingRow(
            title = "Private to Me",
            subtitle = "Hidden from other household members & excluded from shared prints",
            checked = privateItem,
            onCheckedChange = { privateItem = it },
            testTag = "switch_checklist_private"
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
          ToggleSettingRow(
            title = "Pin to Top of Hub",
            subtitle = "Keep this checklist front-and-center in Active Lists",
            checked = pinned,
            onCheckedChange = { pinned = it }
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
          ToggleSettingRow(
            title = "Save as Reusable Template",
            subtitle = "Store in Templates library for one-tap reuse",
            checked = isTemplate,
            onCheckedChange = { isTemplate = it }
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
          ToggleSettingRow(
            title = "Streaks & Reward Points",
            subtitle = "Track consecutive completion streaks and award household points",
            checked = gamificationEnabled,
            onCheckedChange = { gamificationEnabled = it },
            testTag = "switch_checklist_gamification"
          )
          if (gamificationEnabled) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(10, 20, 35, 50, 75).forEach { pts ->
                FilterChip(
                  selected = pointsReward == pts,
                  onClick = { pointsReward = pts },
                  label = { Text("+$pts pts") }
                )
              }
            }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
          ToggleSettingRow(
            title = "Require Parent / Caregiver Sign-Off",
            subtitle = "Completed lists wait for admin/parent approval before awarding streak & points",
            checked = requiresApproval,
            onCheckedChange = { requiresApproval = it },
            testTag = "switch_checklist_approval"
          )
        }
      }

      // Sections & Quick Item Composer
      Text(
        text = "Sections & Items (${items.size})",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.ExtraBold
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedTextField(
          value = newSectionTitle,
          onValueChange = { newSectionTitle = it },
          label = { Text("Add Section Group") },
          singleLine = true,
          modifier = Modifier.weight(1f)
        )
        OutlinedButton(
          onClick = {
            val clean = newSectionTitle.trim()
            if (clean.isNotBlank()) {
              val created = ChecklistSection(title = clean)
              sections.add(created)
              selectedSectionId = created.id
              newSectionTitle = ""
            }
          },
          modifier = Modifier.heightIn(min = 48.dp)
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Section")
        }
      }

      if (sections.size > 1) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          sections.forEach { sec ->
            FilterChip(
              selected = selectedSectionId == sec.id,
              onClick = { selectedSectionId = sec.id },
              label = { Text(sec.title) }
            )
          }
        }
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedTextField(
            value = quickItemTitle,
            onValueChange = { quickItemTitle = it },
            label = { Text("New Checklist Item") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_checklist_new_item")
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedTextField(
              value = quickItemDueTime,
              onValueChange = { quickItemDueTime = it },
              label = { Text("Due (HH:mm)") },
              singleLine = true,
              modifier = Modifier.weight(0.45f)
            )
            OutlinedTextField(
              value = quickItemSubItemsCsv,
              onValueChange = { quickItemSubItemsCsv = it },
              label = { Text("Sub-items (comma)") },
              singleLine = true,
              modifier = Modifier.weight(0.55f)
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            FilterChip(
              selected = quickItemRequirePhoto,
              onClick = { quickItemRequirePhoto = !quickItemRequirePhoto },
              leadingIcon = { Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = { Text("Photo Proof") }
            )
            Button(
              onClick = {
                val clean = quickItemTitle.trim()
                if (clean.isNotBlank()) {
                  val subs = quickItemSubItemsCsv.split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .map { ChecklistSubItem(title = it) }
                  items.add(
                    ChecklistItem(
                      sectionId = selectedSectionId,
                      title = clean,
                      dueTime = quickItemDueTime.trim(),
                      requirePhotoProof = quickItemRequirePhoto,
                      subItems = subs,
                      sortOrder = items.size
                    )
                  )
                  quickItemTitle = ""
                  quickItemDueTime = ""
                  quickItemSubItemsCsv = ""
                  quickItemRequirePhoto = false
                }
              },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_add_checklist_item_in_editor")
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Add Item")
            }
          }
        }
      }

      if (items.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          items.forEachIndexed { idx, item ->
            val secName = sections.firstOrNull { it.id == item.sectionId }?.title.orEmpty()
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  val meta = buildList {
                    if (secName.isNotBlank() && sections.size > 1) add(secName)
                    if (item.dueTime.isNotBlank()) add("Due ${item.dueTime}")
                    if (item.subItems.isNotEmpty()) add("${item.subItems.size} sub-items")
                    if (item.requirePhotoProof) add("Photo proof")
                  }.joinToString(" • ")
                  if (meta.isNotBlank()) {
                    Text(
                      text = meta,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
                IconButton(
                  onClick = { items.removeAt(idx) },
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove item",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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
fun ChecklistItemEditorDialog(
  existing: ChecklistItem?,
  sections: List<ChecklistSection>,
  defaultSectionId: String,
  familyMembers: List<FamilyMember>,
  onDismiss: () -> Unit,
  onSave: (ChecklistItem) -> Unit,
  onDelete: ((String) -> Unit)? = null
) {
  var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
  var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
  var dueTime by remember(existing) { mutableStateOf(existing?.dueTime.orEmpty()) }
  var sectionId by remember(existing) { mutableStateOf(existing?.sectionId ?: defaultSectionId) }
  var assignedMemberId by remember(existing) { mutableStateOf(existing?.assignedMemberId.orEmpty()) }
  var assignedMemberName by remember(existing) { mutableStateOf(existing?.assignedMemberName.orEmpty()) }
  var requirePhotoProof by remember(existing) { mutableStateOf(existing?.requirePhotoProof ?: false) }
  var newSubTitle by remember { mutableStateOf("") }
  val subItems = remember(existing) {
    mutableStateListOf<ChecklistSubItem>().apply { existing?.subItems?.let { addAll(it) } }
  }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "Add Checklist Item" else "Edit Item",
    subtitle = "Assign a family member, set due time, or add nested sub-items",
    headerTrailing = if (existing != null && onDelete != null) {
      {
        IconButton(
          onClick = { onDelete(existing.id) },
          modifier = Modifier.minimumInteractiveComponentSize()
        ) {
          Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = "Delete Item",
            tint = MaterialTheme.colorScheme.error
          )
        }
      }
    } else null,
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Item",
        onCancel = onDismiss,
        onConfirm = {
          val clean = title.trim()
          if (clean.isBlank()) return@AdaptiveDialogActionFooter
          val updated = (existing ?: ChecklistItem(sectionId = sectionId, title = clean)).copy(
            sectionId = sectionId,
            title = clean,
            notes = notes.trim(),
            dueTime = dueTime.trim(),
            assignedMemberId = assignedMemberId,
            assignedMemberName = assignedMemberName,
            requirePhotoProof = requirePhotoProof,
            subItems = subItems.toList()
          )
          onSave(updated)
        },
        confirmEnabled = title.isNotBlank(),
        cancelTestTag = "btn_cancel_item_editor",
        confirmTestTag = "btn_save_item_editor"
      )
    }
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Item Title *") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_item_editor_title")
      )
      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Notes / Quantity / Instructions") },
        maxLines = 3,
        modifier = Modifier.fillMaxWidth()
      )
      OutlinedTextField(
        value = dueTime,
        onValueChange = { dueTime = it },
        label = { Text("Due Time (Optional, e.g. 07:45)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
      )

      if (sections.size > 1) {
        Text("Section", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          sections.forEach { sec ->
            FilterChip(
              selected = sectionId == sec.id,
              onClick = { sectionId = sec.id },
              label = { Text(sec.title) }
            )
          }
        }
      }

      if (familyMembers.isNotEmpty()) {
        Text("Assign To", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FilterChip(
            selected = assignedMemberId.isBlank(),
            onClick = {
              assignedMemberId = ""
              assignedMemberName = ""
            },
            label = { Text("Anyone") }
          )
          familyMembers.forEach { member ->
            FilterChip(
              selected = assignedMemberId == member.id,
              onClick = {
                assignedMemberId = member.id
                assignedMemberName = member.name
              },
              label = { Text(member.name) }
            )
          }
        }
      }

      ToggleSettingRow(
        title = "Require Photo Proof",
        subtitle = "Prompt for a quick verification photo when checking off",
        checked = requirePhotoProof,
        onCheckedChange = { requirePhotoProof = it }
      )

      Text("Nested Sub-Items (${subItems.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedTextField(
          value = newSubTitle,
          onValueChange = { newSubTitle = it },
          label = { Text("Add sub-item") },
          singleLine = true,
          modifier = Modifier.weight(1f)
        )
        OutlinedButton(
          onClick = {
            val clean = newSubTitle.trim()
            if (clean.isNotBlank()) {
              subItems.add(ChecklistSubItem(title = clean))
              newSubTitle = ""
            }
          },
          modifier = Modifier.heightIn(min = 48.dp)
        ) {
          Text("Add")
        }
      }

      subItems.forEachIndexed { idx, sub ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "• ${sub.title}",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
          )
          IconButton(
            onClick = { subItems.removeAt(idx) },
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Icon(Icons.Default.Close, contentDescription = "Remove sub-item")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiChecklistBuilderDialog(
  aiState: ChecklistAiUiState,
  onDismiss: () -> Unit,
  onGenerate: (prompt: String, photoUri: Uri?, privateItem: Boolean) -> Unit,
  onAcceptDraft: (HouseholdChecklist, saveAsTemplate: Boolean) -> Unit,
  onResetAiState: () -> Unit
) {
  var prompt by remember { mutableStateOf("") }
  var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
  var privateItem by remember { mutableStateOf(false) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      selectedPhotoUri = uri
    }
  }

  val isLoading = aiState is ChecklistAiUiState.Loading
  val draftReady = aiState as? ChecklistAiUiState.DraftReady

  AdaptiveFormDialog(
    onDismissRequest = {
      onResetAiState()
      onDismiss()
    },
    title = "AI Checklist Builder",
    subtitle = "Describe any goal or upload a photo of a note, whiteboard, or room",
    footer = {
      if (draftReady != null) {
        AdaptiveDialogActionFooter(
          cancelLabel = "Save Template",
          confirmLabel = "Create Checklist",
          onCancel = { onAcceptDraft(draftReady.draft, true) },
          onConfirm = { onAcceptDraft(draftReady.draft, false) },
          cancelTestTag = "btn_ai_save_template",
          confirmTestTag = "btn_ai_create_checklist"
        )
      } else {
        AdaptiveDialogActionFooter(
          cancelLabel = "Cancel",
          confirmLabel = if (isLoading) "Generating..." else "Build with AI",
          onCancel = {
            onResetAiState()
            onDismiss()
          },
          onConfirm = { onGenerate(prompt, selectedPhotoUri, privateItem) },
          confirmEnabled = !isLoading && (prompt.isNotBlank() || selectedPhotoUri != null),
          cancelTestTag = "btn_ai_builder_cancel",
          confirmTestTag = "btn_ai_builder_generate"
        )
      }
    }
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      OutlinedTextField(
        value = prompt,
        onValueChange = { prompt = it },
        label = { Text("What checklist should we build?") },
        placeholder = { Text("e.g., 4-day mountain cabin trip with 2 kids and a dog") },
        minLines = 2,
        maxLines = 4,
        enabled = !isLoading,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_ai_checklist_prompt")
      )

      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
          "3-day family camping trip",
          "Kids bedtime routine with rewards",
          "Host Sunday family brunch",
          "Storm & power outage prep"
        ).forEach { chipPrompt ->
          FilterChip(
            selected = prompt == chipPrompt,
            onClick = { prompt = chipPrompt },
            enabled = !isLoading,
            label = { Text(chipPrompt) }
          )
        }
      }

      // Zero-permission Photo Picker for whiteboard / handwritten list / room scan
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        OutlinedButton(
          onClick = {
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          enabled = !isLoading,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_ai_pick_photo")
        ) {
          Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(if (selectedPhotoUri == null) "Attach Photo / Note" else "Change Photo")
        }
        if (selectedPhotoUri != null) {
          IconButton(
            onClick = { selectedPhotoUri = null },
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Icon(Icons.Default.Close, contentDescription = "Remove attached photo")
          }
        }
      }

      if (selectedPhotoUri != null) {
        AsyncImage(
          model = selectedPhotoUri,
          contentDescription = "Selected photo for AI checklist extraction",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(12.dp))
        )
      }

      ToggleSettingRow(
        title = "Make Generated List Private",
        subtitle = "Only visible to you in this household",
        checked = privateItem,
        onCheckedChange = { privateItem = it }
      )

      when (aiState) {
        is ChecklistAiUiState.Idle -> Unit
        is ChecklistAiUiState.Loading -> {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
              Column {
                Text(
                  text = aiState.statusMessage,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "Organizing sections, sub-items, and recurrence...",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        }
        is ChecklistAiUiState.Error -> {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer
          ) {
            Text(
              text = aiState.message,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(12.dp)
            )
          }
        }
        is ChecklistAiUiState.DraftReady -> {
          val draft = aiState.draft
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                  text = draft.title,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.ExtraBold,
                  modifier = Modifier.weight(1f)
                )
              }
              if (draft.description.isNotBlank()) {
                Text(
                  text = draft.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Text(
                text = "${draft.sections.size} sections • ${draft.items.size} items • ${draft.recurrence.displayName}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
              )
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
              draft.sections.forEach { sec ->
                val secItems = draft.items.filter { it.sectionId == sec.id }
                if (secItems.isNotEmpty()) {
                  Text(
                    text = sec.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                  )
                  secItems.forEach { item ->
                    Text(
                      text = "☐ ${item.title}" + if (item.subItems.isNotEmpty()) " (${item.subItems.size} sub-items)" else "",
                      style = MaterialTheme.typography.bodySmall,
                      modifier = Modifier.padding(start = 6.dp)
                    )
                  }
                }
              }
              OutlinedButton(
                onClick = onResetAiState,
                modifier = Modifier.align(Alignment.End)
              ) {
                Text("Regenerate")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ToggleSettingRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String? = null
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
      Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
    )
  }
}
