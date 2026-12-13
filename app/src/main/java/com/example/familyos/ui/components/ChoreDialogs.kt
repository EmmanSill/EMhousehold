package com.example.familyos.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.familyos.domain.ChoreEngine
import com.example.familyos.domain.FoodPhotoProvider
import com.example.familyos.model.ChoreAssignmentMode
import com.example.familyos.model.ChoreAttachmentFile
import com.example.familyos.model.ChoreChecklistItem
import com.example.familyos.model.ChoreFileCategory
import com.example.familyos.model.ChoreRecurrence
import com.example.familyos.model.ChoreReward
import com.example.familyos.model.ChoreSupplyCategory
import com.example.familyos.model.ChoreSupplyItem
import com.example.familyos.model.ChoreTimeBlock
import com.example.familyos.model.ChoreZone
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.StockLevel
import com.example.ui.theme.adaptiveForestAccent
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptiveSageAccent
import com.example.ui.theme.adaptiveSlateAccent
import com.example.ui.theme.adaptiveTerracottaAccent
import com.example.ui.theme.moodHeroAccentSoft
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroOnAccent
import com.example.ui.theme.moodHeroSurface
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditChoreDialog(
  existingChore: HouseholdChore?,
  familyMembers: List<FamilyMember>,
  defaultMemberId: String?,
  todayDate: String,
  onDismiss: () -> Unit,
  onSave: (HouseholdChore) -> Unit,
  onDelete: ((String) -> Unit)? = null,
  defaultRequiresApproval: Boolean = false,
  supplies: List<ChoreSupplyItem> = emptyList()
) {
  val context = LocalContext.current
  val isEditing = existingChore != null
  var title by remember(existingChore) { mutableStateOf(existingChore?.title.orEmpty()) }
  var description by remember(existingChore) { mutableStateOf(existingChore?.description.orEmpty()) }
  var selectedZone by remember(existingChore) { mutableStateOf(existingChore?.zone ?: ChoreZone.KITCHEN) }
  var selectedRecurrence by remember(existingChore) { mutableStateOf(existingChore?.recurrence ?: ChoreRecurrence.DAILY) }
  var assignmentMode by remember(existingChore) { mutableStateOf(existingChore?.assignmentMode ?: ChoreAssignmentMode.SMART_ROTATION) }
  var selectedAssigneeId by remember(existingChore) {
    mutableStateOf(existingChore?.assignedMemberId ?: defaultMemberId ?: familyMembers.firstOrNull()?.id)
  }
  var selectedAssigneeIds by remember(existingChore, familyMembers) {
    mutableStateOf(
      if (existingChore != null) {
        ChoreEngine.effectiveAssigneeIds(existingChore).ifEmpty {
          listOfNotNull(defaultMemberId ?: familyMembers.firstOrNull()?.id)
        }
      } else {
        listOfNotNull(defaultMemberId ?: familyMembers.firstOrNull()?.id)
      }
    )
  }
  var rotationPoolIds by remember(existingChore, familyMembers) {
    mutableStateOf(
      existingChore?.rotationMemberIds?.takeIf { it.isNotEmpty() }
        ?: familyMembers.map { it.id }
    )
  }
  var dueDateString by remember(existingChore) { mutableStateOf(existingChore?.dueDateString ?: todayDate) }
  var dueTime by remember(existingChore) { mutableStateOf(existingChore?.dueTime ?: "19:30") }
  var points by remember(existingChore) { mutableIntStateOf(existingChore?.points ?: 15) }
  var reminderEnabled by remember(existingChore) { mutableStateOf(existingChore?.reminderEnabled ?: true) }
  var requiresApproval by remember(existingChore, defaultRequiresApproval) {
    mutableStateOf(existingChore?.requiresApproval ?: defaultRequiresApproval)
  }

  // New schedule, checklist, supply, photo & manual/SOP states
  var selectedTimeBlock by remember(existingChore) {
    mutableStateOf(existingChore?.timeBlock ?: ChoreTimeBlock.EVENING)
  }
  var estimatedDurationMinutes by remember(existingChore) {
    mutableIntStateOf(existingChore?.estimatedDurationMinutes ?: 15)
  }
  var scheduledDaysOfWeek by remember(existingChore) {
    mutableStateOf(existingChore?.scheduledDaysOfWeek?.ifEmpty { ChoreEngine.ALL_WEEKDAYS } ?: ChoreEngine.ALL_WEEKDAYS)
  }
  var checklist by remember(existingChore) {
    mutableStateOf(existingChore?.checklist ?: emptyList())
  }
  var newStepTitle by remember { mutableStateOf("") }
  var newStepRequiresPhoto by remember { mutableStateOf(false) }

  var requiredSupplyIds by remember(existingChore) {
    mutableStateOf(existingChore?.requiredSupplyIds ?: emptyList())
  }
  var referencePhotoUri by remember(existingChore) {
    mutableStateOf(existingChore?.referencePhotoUri.orEmpty())
  }
  var requirePhotoProof by remember(existingChore) {
    mutableStateOf(existingChore?.requirePhotoProof ?: false)
  }
  var attachments by remember(existingChore) {
    mutableStateOf(existingChore?.attachments ?: emptyList())
  }

  // Inline SOP / Manual / Warranty builder state
  var showAddAttachmentForm by remember { mutableStateOf(false) }
  var draftDocTitle by remember { mutableStateOf("") }
  var draftDocCategory by remember { mutableStateOf(ChoreFileCategory.SOP_GUIDE) }
  var draftDocModel by remember { mutableStateOf("") }
  var draftDocWarrantyDate by remember { mutableStateOf("") }
  var draftDocSopNotes by remember { mutableStateOf("") }
  var draftDocUri by remember { mutableStateOf("") }
  var draftDocMime by remember { mutableStateOf("application/pdf") }

  val referencePhotoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      val saved = FoodPhotoProvider.copyPickerUriToInternalStorage(context, uri, "chore_ref")
      if (!saved.isNullOrBlank()) {
        referencePhotoUri = saved
      }
    }
  }

  val referenceCameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicturePreview()
  ) { bmp ->
    if (bmp != null) {
      val saved = FoodPhotoProvider.saveCapturedBitmapToInternalStorage(context, bmp, "chore_ref_cam")
      if (!saved.isNullOrBlank()) {
        referencePhotoUri = saved
      }
    }
  }

  val documentFilePicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      try {
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
      } catch (_: Exception) {
      }
      draftDocUri = uri.toString()
      val mime = context.contentResolver.getType(uri) ?: "application/pdf"
      draftDocMime = mime
      if (draftDocTitle.isBlank()) {
        draftDocTitle = uri.lastPathSegment?.substringAfterLast("/")?.take(36) ?: "Attached Manual / PDF"
      }
      showAddAttachmentForm = true
    }
  }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("dialog_add_edit_chore"),
    title = if (isEditing) "Edit Household Chore" else "New Household Chore",
    subtitle = "Schedules, step-by-step checklists, cleaning supplies, reference photos & SOP manuals.",
    headerTrailing = if (existingChore != null && onDelete != null) {
      {
        IconButton(
          onClick = { onDelete(existingChore.id) },
          modifier = Modifier
            .size(48.dp)
            .testTag("btn_delete_chore")
        ) {
          Icon(
            Icons.Default.DeleteOutline,
            contentDescription = "Delete Chore",
            tint = adaptiveTerracottaAccent()
          )
        }
      }
    } else null,
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = if (isEditing) "Save Changes" else "Add Chore",
        onCancel = onDismiss,
        onConfirm = {
          val cleanTitle = title.trim()
          if (cleanTitle.isBlank()) return@AdaptiveDialogActionFooter
          val effectiveAssignee = when (assignmentMode) {
            ChoreAssignmentMode.OPEN_CLAIM -> null
            ChoreAssignmentMode.ASSIGNED_MEMBER -> {
              val firstId = selectedAssigneeIds.firstOrNull() ?: selectedAssigneeId
              familyMembers.firstOrNull { it.id == firstId } ?: familyMembers.firstOrNull()
            }
            ChoreAssignmentMode.SMART_ROTATION -> {
              familyMembers.firstOrNull { it.id == selectedAssigneeId } ?: familyMembers.firstOrNull()
            }
          }
          val effectiveMultiMembers = if (assignmentMode == ChoreAssignmentMode.ASSIGNED_MEMBER) {
            val ids = selectedAssigneeIds.ifEmpty { listOfNotNull(effectiveAssignee?.id) }
            ids.mapNotNull { id -> familyMembers.firstOrNull { it.id == id } }
          } else {
            emptyList()
          }
          val effectivePool = if (assignmentMode == ChoreAssignmentMode.SMART_ROTATION) {
            rotationPoolIds.ifEmpty { familyMembers.map { it.id } }
          } else {
            emptyList()
          }
          val rotIdx = if (effectiveAssignee != null && effectivePool.isNotEmpty()) {
            effectivePool.indexOf(effectiveAssignee.id).coerceAtLeast(0)
          } else {
            0
          }
          val rawSaved = HouseholdChore(
            id = existingChore?.id ?: "chore_${UUID.randomUUID()}",
            title = cleanTitle,
            description = description.trim(),
            zone = selectedZone,
            recurrence = selectedRecurrence,
            assignmentMode = assignmentMode,
            assignedMemberId = effectiveMultiMembers.firstOrNull()?.id ?: effectiveAssignee?.id,
            assignedMemberName = effectiveAssignee?.name.orEmpty(),
            assignedMemberIds = effectiveMultiMembers.map { it.id },
            assignedMemberNames = effectiveMultiMembers.map { it.name },
            rotationMemberIds = effectivePool,
            rotationIndex = rotIdx,
            points = points.coerceIn(1, 500),
            dueDateString = dueDateString.trim().ifBlank { todayDate },
            dueTime = dueTime.trim().ifBlank { "19:30" },
            reminderEnabled = reminderEnabled,
            requiresApproval = requiresApproval,
            status = existingChore?.status ?: com.example.familyos.model.ChoreStatus.PENDING,
            linkedMealId = existingChore?.linkedMealId,
            linkedMealTitle = existingChore?.linkedMealTitle.orEmpty(),
            completedByMemberId = existingChore?.completedByMemberId.orEmpty(),
            completedByMemberName = existingChore?.completedByMemberName.orEmpty(),
            completedAtMillis = existingChore?.completedAtMillis ?: 0L,
            approvalNote = existingChore?.approvalNote.orEmpty(),
            streakBonusEligible = existingChore?.streakBonusEligible ?: true,
            timeBlock = selectedTimeBlock,
            estimatedDurationMinutes = estimatedDurationMinutes,
            checklist = checklist,
            attachments = attachments,
            requiredSupplyIds = requiredSupplyIds,
            referencePhotoUri = referencePhotoUri,
            beforePhotoUri = existingChore?.beforePhotoUri.orEmpty(),
            afterPhotoUri = existingChore?.afterPhotoUri.orEmpty(),
            requirePhotoProof = requirePhotoProof,
            scheduledDaysOfWeek = scheduledDaysOfWeek,
            isDeleted = existingChore?.isDeleted ?: false,
            deletedAtMillis = existingChore?.deletedAtMillis ?: 0L,
            deletedByMemberName = existingChore?.deletedByMemberName.orEmpty(),
            lastAwardedLogIds = existingChore?.lastAwardedLogIds ?: emptyList(),
            lastCompletionDueDate = existingChore?.lastCompletionDueDate.orEmpty(),
            lastCompletionAssignedMemberId = existingChore?.lastCompletionAssignedMemberId.orEmpty(),
            lastCompletionAssignedMemberName = existingChore?.lastCompletionAssignedMemberName.orEmpty(),
            lastCompletionRotationIndex = existingChore?.lastCompletionRotationIndex ?: 0,
            lastCompletionChecklistJson = existingChore?.lastCompletionChecklistJson.orEmpty()
          )
          onSave(ChoreEngine.normalizeChoreAssignments(rawSaved, familyMembers))
        },
        confirmEnabled = title.trim().isNotEmpty(),
        confirmContainerColor = moodHeroSurface(),
        confirmContentColor = moodHeroInk(),
        confirmTestTag = "btn_save_chore"
      )
    }
  ) {

        if (!isEditing) {
          Text(
            text = "Quick Templates (with Checklists, Supplies & SOPs)",
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary
            )
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ChoreEngine.quickTemplates, key = { it.title }) { template ->
              FilterChip(
                selected = title == template.title,
                onClick = {
                  title = template.title
                  description = template.description
                  selectedZone = template.zone
                  selectedRecurrence = template.recurrence
                  assignmentMode = template.assignmentMode
                  points = template.points
                  dueTime = template.dueTime
                  requiresApproval = template.requiresApproval || defaultRequiresApproval
                  selectedTimeBlock = template.timeBlock
                  estimatedDurationMinutes = template.estimatedDurationMinutes
                  checklist = template.checklist
                  requiredSupplyIds = template.requiredSupplyIds
                  attachments = template.attachments
                  requirePhotoProof = template.requirePhotoProof
                },
                label = { Text("${template.title} (+${template.points})", fontSize = 11.sp) }
              )
            }
          }
        }

        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Chore Title") },
          placeholder = { Text("e.g., Load Dishwasher & Wipe Counters") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_chore_title")
        )

        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Summary / Quality Standard (optional)") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth()
        )

        Text(
          text = "Zone",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          ChoreZone.entries.forEach { zone ->
            FilterChip(
              selected = selectedZone == zone,
              onClick = { selectedZone = zone },
              label = { Text(zone.shortLabel, fontSize = 12.sp) }
            )
          }
        }

        // Time Block & Estimated Duration
        Text(
          text = "Time Block & Duration",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          ChoreTimeBlock.entries.forEach { block ->
            FilterChip(
              selected = selectedTimeBlock == block,
              onClick = {
                selectedTimeBlock = block
                dueTime = block.defaultDueTime
              },
              label = { Text("${block.shortLabel} (${block.timeRangeLabel})", fontSize = 11.sp) }
            )
          }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf(5, 10, 15, 20, 30, 45, 60), key = { "dur_$it" }) { mins ->
            FilterChip(
              selected = estimatedDurationMinutes == mins,
              onClick = { estimatedDurationMinutes = mins },
              label = { Text("${mins}m", fontSize = 11.sp) }
            )
          }
        }

        Text(
          text = "Schedule & Recurrence",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          val recurrenceChoices = ChoreRecurrence.entries.filter {
            it != ChoreRecurrence.MEAL_LINKED || existingChore?.recurrence == ChoreRecurrence.MEAL_LINKED
          }
          recurrenceChoices.forEach { rec ->
            FilterChip(
              selected = selectedRecurrence == rec,
              onClick = { selectedRecurrence = rec },
              label = { Text(rec.displayName, fontSize = 12.sp) }
            )
          }
        }

        // Scheduled Days of Week
        Text(
          text = "Scheduled Days of Week",
          style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(ChoreEngine.ALL_WEEKDAYS, key = { "dow_$it" }) { day ->
            val selected = day in scheduledDaysOfWeek
            FilterChip(
              selected = selected,
              onClick = {
                scheduledDaysOfWeek = if (selected) {
                  if (scheduledDaysOfWeek.size > 1) scheduledDaysOfWeek - day else scheduledDaysOfWeek
                } else {
                  scheduledDaysOfWeek + day
                }
              },
              label = { Text(day, fontSize = 11.sp) }
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedTextField(
            value = dueDateString,
            onValueChange = { dueDateString = it },
            label = { Text("Due Date (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.weight(1.2f)
          )
          OutlinedTextField(
            value = dueTime,
            onValueChange = { dueTime = it },
            label = { Text("Time (HH:mm)") },
            singleLine = true,
            modifier = Modifier.weight(0.8f)
          )
        }

        // Multi-Step Sub-Task Checklist Builder
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Text(
          text = "Multi-Step Sub-Task Checklist (${checklist.size} steps)",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        if (checklist.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            checklist.forEachIndexed { idx, step ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                  .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "${idx + 1}. ${step.title}",
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                  modifier = Modifier.weight(1f)
                )
                IconButton(
                  onClick = {
                    checklist = checklist.map {
                      if (it.id == step.id) it.copy(requiresPhoto = !it.requiresPhoto) else it
                    }
                  },
                  modifier = Modifier.size(32.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = "Toggle step photo proof",
                    tint = if (step.requiresPhoto) adaptiveHoneyAccent() else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(16.dp)
                  )
                }
                IconButton(
                  onClick = { checklist = checklist.filterNot { it.id == step.id } },
                  modifier = Modifier.size(32.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Remove checklist step",
                    tint = adaptiveTerracottaAccent(),
                    modifier = Modifier.size(16.dp)
                  )
                }
              }
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = newStepTitle,
            onValueChange = { newStepTitle = it },
            label = { Text("Add sub-task step...") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("input_chore_checklist_step")
          )
          FilterChip(
            selected = newStepRequiresPhoto,
            onClick = { newStepRequiresPhoto = !newStepRequiresPhoto },
            label = { Icon(Icons.Default.CameraAlt, contentDescription = "Photo required", modifier = Modifier.size(15.dp)) }
          )
          Button(
            onClick = {
              val clean = newStepTitle.trim()
              if (clean.isNotEmpty()) {
                checklist = checklist + ChoreChecklistItem(
                  id = "step_${UUID.randomUUID().toString().take(8)}",
                  title = clean,
                  isCompleted = false,
                  requiresPhoto = newStepRequiresPhoto
                )
                newStepTitle = ""
                newStepRequiresPhoto = false
              }
            },
            enabled = newStepTitle.trim().isNotEmpty(),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_add_chore_checklist_step"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = moodHeroSurface(),
              contentColor = moodHeroInk()
            )
          ) {
            Icon(Icons.Default.Add, contentDescription = "Add Step", modifier = Modifier.size(16.dp))
          }
        }

        // Linked Cleaning Supplies Multi-Select
        if (supplies.isNotEmpty()) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
          Text(
            text = "Required Cleaning Supplies (${requiredSupplyIds.size} linked)",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            supplies.forEach { supply ->
              val isSelected = supply.id in requiredSupplyIds
              val isLow = ChoreEngine.supplyNeedsRestock(supply)
              FilterChip(
                selected = isSelected,
                onClick = {
                  requiredSupplyIds = if (isSelected) {
                    requiredSupplyIds - supply.id
                  } else {
                    requiredSupplyIds + supply.id
                  }
                },
                label = {
                  Text(
                    text = if (isLow) "${supply.name} (${supply.stockLevel.displayName})" else supply.name,
                    fontSize = 11.sp
                  )
                }
              )
            }
          }
        }

        // Reference Photo & Before/After Photo Proof Gate
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Text(
          text = "Task Reference Photo & Before/After Proof",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        if (referencePhotoUri.isNotBlank()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
              .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            AsyncImage(
              model = referencePhotoUri,
              contentDescription = "Task Reference Photo",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(10.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
              Text("Reference Standard Photo Attached", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
              Text("Shows how the finished zone should look", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { referencePhotoUri = "" }) {
              Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Reference Photo", tint = adaptiveTerracottaAccent())
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(
            onClick = {
              referencePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_pick_chore_reference_photo"),
            shape = RoundedCornerShape(12.dp)
          ) {
            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Gallery Reference", fontSize = 11.sp)
          }
          OutlinedButton(
            onClick = { referenceCameraLauncher.launch(null) },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_capture_chore_reference_photo"),
            shape = RoundedCornerShape(12.dp)
          ) {
            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Camera Reference", fontSize = 11.sp)
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              Icons.Default.CameraAlt,
              contentDescription = null,
              tint = adaptiveSlateAccent(),
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text("Require Before / After Photo Proof", style = MaterialTheme.typography.labelLarge)
              Text(
                "Prompts for Before & After photos when marking complete",
                style = MaterialTheme.typography.bodySmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  fontSize = 11.sp
                )
              )
            }
          }
          Switch(
            checked = requirePhotoProof,
            onCheckedChange = { requirePhotoProof = it },
            modifier = Modifier.testTag("switch_require_photo_proof")
          )
        }

        // Attached Instruction Manuals, Warranty PDFs & SOP Guides
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Manuals, Warranties & SOP Guides (${attachments.size})",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(
              onClick = {
                documentFilePicker.launch(arrayOf("application/pdf", "image/*", "text/plain"))
              }
            ) {
              Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(3.dp))
              Text("Attach PDF/File", fontSize = 11.sp)
            }
            TextButton(
              onClick = { showAddAttachmentForm = !showAddAttachmentForm },
              modifier = Modifier.testTag("btn_toggle_sop_form")
            ) {
              Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(3.dp))
              Text(if (showAddAttachmentForm) "Hide SOP" else "+ SOP/Warranty", fontSize = 11.sp)
            }
          }
        }

        if (attachments.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            attachments.forEach { doc ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(moodHeroAccentSoft().copy(alpha = 0.45f))
                  .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(Icons.Default.Description, contentDescription = null, tint = moodHeroOnAccent(), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${doc.category.shortLabel}: ${doc.title}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                  )
                  val sub = listOfNotNull(
                    doc.applianceModel.takeIf { it.isNotBlank() }?.let { "Model: $it" },
                    doc.warrantyExpiryDate.takeIf { it.isNotBlank() }?.let { "Warranty: $it" }
                  ).joinToString(" • ")
                  if (sub.isNotBlank()) {
                    Text(sub, style = MaterialTheme.typography.labelSmall)
                  }
                }
                IconButton(
                  onClick = { attachments = attachments.filterNot { it.id == doc.id } },
                  modifier = Modifier.size(30.dp)
                ) {
                  Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Attachment", tint = adaptiveTerracottaAccent(), modifier = Modifier.size(16.dp))
                }
              }
            }
          }
        }

        if (showAddAttachmentForm) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(
              text = "Add Manual, Warranty PDF or SOP Guide",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              ChoreFileCategory.entries.forEach { cat ->
                FilterChip(
                  selected = draftDocCategory == cat,
                  onClick = { draftDocCategory = cat },
                  label = { Text(cat.shortLabel, fontSize = 11.sp) }
                )
              }
            }
            OutlinedTextField(
              value = draftDocTitle,
              onValueChange = { draftDocTitle = it },
              label = { Text("Document / SOP Title") },
              placeholder = { Text("e.g., Bosch 800 Filter & Salt SOP") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("input_sop_title")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = draftDocModel,
                onValueChange = { draftDocModel = it },
                label = { Text("Appliance Model (opt)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
              )
              OutlinedTextField(
                value = draftDocWarrantyDate,
                onValueChange = { draftDocWarrantyDate = it },
                label = { Text("Warranty Exp (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
              )
            }
            OutlinedTextField(
              value = draftDocSopNotes,
              onValueChange = { draftDocSopNotes = it },
              label = { Text("Step-by-Step SOP / Care Notes") },
              maxLines = 3,
              modifier = Modifier.fillMaxWidth()
            )
            if (draftDocUri.isNotBlank()) {
              Text(
                text = "Linked File: ${draftDocUri.takeLast(42)}",
                style = MaterialTheme.typography.labelSmall.copy(color = adaptiveForestAccent())
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End
            ) {
              TextButton(onClick = { showAddAttachmentForm = false }) {
                Text("Cancel")
              }
              Button(
                onClick = {
                  val cleanDocTitle = draftDocTitle.trim()
                  if (cleanDocTitle.isNotEmpty()) {
                    attachments = attachments + ChoreAttachmentFile(
                      id = "doc_${UUID.randomUUID().toString().take(8)}",
                      title = cleanDocTitle,
                      category = draftDocCategory,
                      fileUri = draftDocUri,
                      mimeType = draftDocMime,
                      applianceModel = draftDocModel.trim(),
                      warrantyExpiryDate = draftDocWarrantyDate.trim(),
                      sopNotes = draftDocSopNotes.trim()
                    )
                    draftDocTitle = ""
                    draftDocModel = ""
                    draftDocWarrantyDate = ""
                    draftDocSopNotes = ""
                    draftDocUri = ""
                    showAddAttachmentForm = false
                  }
                },
                enabled = draftDocTitle.trim().isNotEmpty(),
                modifier = Modifier.testTag("btn_save_sop_attachment"),
                colors = ButtonDefaults.buttonColors(
                  containerColor = moodHeroSurface(),
                  contentColor = moodHeroInk()
                )
              ) {
                Text("Add to Chore", fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        // Assignment Mode & Family Members
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Text(
          text = "Assignment Mode",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          ChoreAssignmentMode.entries.forEach { mode ->
            val selected = assignmentMode == mode
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                  if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                )
                .border(
                  1.dp,
                  if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                  RoundedCornerShape(12.dp)
                )
                .clickable { assignmentMode = mode }
                .padding(horizontal = 12.dp, vertical = 9.dp)
                .testTag("chore_mode_${mode.name.lowercase()}"),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Autorenew,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = mode.displayName,
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                  text = mode.subtitle,
                  style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                  )
                )
              }
            }
          }
        }

        if (familyMembers.isNotEmpty() && assignmentMode != ChoreAssignmentMode.OPEN_CLAIM) {
          Text(
            text = if (assignmentMode == ChoreAssignmentMode.SMART_ROTATION) {
              "Rotation Pool (tap members to include) & Starting Owner"
            } else {
              "Assigned Family Members (${selectedAssigneeIds.size} selected — all share credit)"
            },
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            if (assignmentMode == ChoreAssignmentMode.ASSIGNED_MEMBER && familyMembers.size >= 2) {
              val allIds = familyMembers.map { it.id }
              val allSelected = allIds.all { it in selectedAssigneeIds }
              FilterChip(
                selected = allSelected,
                onClick = {
                  selectedAssigneeIds = if (allSelected) {
                    listOfNotNull(defaultMemberId ?: familyMembers.firstOrNull()?.id)
                  } else {
                    allIds
                  }
                  selectedAssigneeId = selectedAssigneeIds.firstOrNull()
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                  )
                },
                label = { Text("All Family", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("chore_assignee_all_family")
              )
            }
            familyMembers.forEach { member ->
              val isSelected = if (assignmentMode == ChoreAssignmentMode.SMART_ROTATION) {
                member.id in rotationPoolIds
              } else {
                member.id in selectedAssigneeIds
              }
              FilterChip(
                selected = isSelected,
                onClick = {
                  if (assignmentMode == ChoreAssignmentMode.SMART_ROTATION) {
                    val next = if (member.id in rotationPoolIds) {
                      if (rotationPoolIds.size > 1) rotationPoolIds - member.id else rotationPoolIds
                    } else {
                      rotationPoolIds + member.id
                    }
                    rotationPoolIds = next
                    if (selectedAssigneeId !in next) {
                      selectedAssigneeId = next.firstOrNull()
                    }
                  } else {
                    val next = if (member.id in selectedAssigneeIds) {
                      if (selectedAssigneeIds.size > 1) selectedAssigneeIds - member.id else selectedAssigneeIds
                    } else {
                      selectedAssigneeIds + member.id
                    }
                    selectedAssigneeIds = next
                    selectedAssigneeId = next.firstOrNull()
                  }
                },
                label = {
                  Text(
                    text = if (assignmentMode == ChoreAssignmentMode.SMART_ROTATION && selectedAssigneeId == member.id) {
                      "${member.name} (Up First)"
                    } else {
                      member.name
                    },
                    fontSize = 12.sp
                  )
                },
                modifier = Modifier.testTag("chore_assignee_chip_${member.id}")
              )
            }
          }
          if (assignmentMode == ChoreAssignmentMode.SMART_ROTATION && rotationPoolIds.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Current Turn:",
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                modifier = Modifier.align(Alignment.CenterVertically)
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(familyMembers.filter { it.id in rotationPoolIds }, key = { "turn_${it.id}" }) { m ->
                  FilterChip(
                    selected = selectedAssigneeId == m.id,
                    onClick = { selectedAssigneeId = m.id },
                    label = { Text(m.name, fontSize = 11.sp) }
                  )
                }
              }
            }
          }
        }

        Text(
          text = "Reward Points",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf(10, 15, 20, 25, 30, 50), key = { it }) { pt ->
            FilterChip(
              selected = points == pt,
              onClick = { points = pt },
              label = { Text("+$pt pts", fontSize = 12.sp) }
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              Icons.Default.NotificationsActive,
              contentDescription = null,
              tint = adaptiveHoneyAccent(),
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text("Reminder Notification", style = MaterialTheme.typography.labelLarge)
              Text(
                "Alert when due & include in overdue digest",
                style = MaterialTheme.typography.bodySmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  fontSize = 11.sp
                )
              )
            }
          }
          Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              Icons.Default.VerifiedUser,
              contentDescription = null,
              tint = adaptiveForestAccent(),
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text("Require Parent Approval", style = MaterialTheme.typography.labelLarge)
              Text(
                "Kids submit for review before points are awarded",
                style = MaterialTheme.typography.bodySmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  fontSize = 11.sp
                )
              )
            }
          }
          Switch(checked = requiresApproval, onCheckedChange = { requiresApproval = it })
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChoreCompletionProofDialog(
  chore: HouseholdChore,
  supplies: List<ChoreSupplyItem>,
  onDismiss: () -> Unit,
  onConfirmComplete: (beforePhotoUri: String, afterPhotoUri: String, lowSupplyIds: List<String>) -> Unit
) {
  val context = LocalContext.current
  var beforePhotoUri by remember(chore) { mutableStateOf(chore.beforePhotoUri) }
  var afterPhotoUri by remember(chore) { mutableStateOf(chore.afterPhotoUri) }
  val linkedSupplies = remember(chore, supplies) {
    supplies.filter { it.id in chore.requiredSupplyIds }
  }
  var flaggedLowSupplyIds by remember(linkedSupplies) {
    mutableStateOf(linkedSupplies.filter { ChoreEngine.supplyNeedsRestock(it) }.map { it.id })
  }

  val beforePicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      FoodPhotoProvider.copyPickerUriToInternalStorage(context, uri, "chore_before")?.let {
        beforePhotoUri = it
      }
    }
  }
  val beforeCamera = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicturePreview()
  ) { bmp ->
    if (bmp != null) {
      FoodPhotoProvider.saveCapturedBitmapToInternalStorage(context, bmp, "chore_before_cam")?.let {
        beforePhotoUri = it
      }
    }
  }

  val afterPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      FoodPhotoProvider.copyPickerUriToInternalStorage(context, uri, "chore_after")?.let {
        afterPhotoUri = it
      }
    }
  }
  val afterCamera = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicturePreview()
  ) { bmp ->
    if (bmp != null) {
      FoodPhotoProvider.saveCapturedBitmapToInternalStorage(context, bmp, "chore_after_cam")?.let {
        afterPhotoUri = it
      }
    }
  }

  val metrics = rememberResponsiveMetrics()
  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("dialog_chore_completion_proof"),
    title = "Complete Chore & Attach Proof",
    subtitle = "${chore.title} • +${chore.points} pts",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = if (chore.requiresApproval) "Submit Review" else "Complete (+${chore.points})",
        onCancel = onDismiss,
        onConfirm = {
          onConfirmComplete(beforePhotoUri, afterPhotoUri, flaggedLowSupplyIds)
        },
        confirmContainerColor = moodHeroSurface(),
        confirmContentColor = moodHeroInk(),
        confirmTestTag = "btn_confirm_chore_proof"
      )
    }
  ) {
        if (chore.referencePhotoUri.isNotBlank()) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "Target Reference Photo",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
            )
            AsyncImage(
              model = chore.referencePhotoUri,
              contentDescription = "Reference Standard",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxWidth()
                .height(metrics.formPreviewHeight)
                .clip(RoundedCornerShape(12.dp))
            )
          }
        }

        // Before & After Photo Cards
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          // Before Photo Column
          Column(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(14.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
              .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text("Before Photo", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            if (beforePhotoUri.isNotBlank()) {
              AsyncImage(
                model = beforePhotoUri,
                contentDescription = "Before Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(90.dp)
                  .clip(RoundedCornerShape(10.dp))
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              OutlinedButton(
                onClick = { beforePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
              ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Pick", fontSize = 10.sp)
              }
              OutlinedButton(
                onClick = { beforeCamera.launch(null) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
              ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Snap", fontSize = 10.sp)
              }
            }
          }

          // After Photo Column
          Column(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(14.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
              .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text("After Proof Photo", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            if (afterPhotoUri.isNotBlank()) {
              AsyncImage(
                model = afterPhotoUri,
                contentDescription = "After Proof Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(90.dp)
                  .clip(RoundedCornerShape(10.dp))
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              OutlinedButton(
                onClick = { afterPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
              ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Pick", fontSize = 10.sp)
              }
              OutlinedButton(
                onClick = { afterCamera.launch(null) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f)
              ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Snap", fontSize = 10.sp)
              }
            }
          }
        }

        // Flag any Cleaning Supplies Running Low
        if (linkedSupplies.isNotEmpty()) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
          Text(
            text = "Did any cleaning supplies run low? (Auto-adds to Kitchen Shopping List)",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            linkedSupplies.forEach { supply ->
              val isFlagged = supply.id in flaggedLowSupplyIds
              FilterChip(
                selected = isFlagged,
                onClick = {
                  flaggedLowSupplyIds = if (isFlagged) {
                    flaggedLowSupplyIds - supply.id
                  } else {
                    flaggedLowSupplyIds + supply.id
                  }
                },
                label = {
                  Text(
                    text = if (isFlagged) "${supply.name} (Flag Low)" else supply.name,
                    fontSize = 11.sp
                  )
                }
              )
            }
          }
        }

  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditChoreSupplyDialog(
  existingSupply: ChoreSupplyItem?,
  onDismiss: () -> Unit,
  onSave: (ChoreSupplyItem) -> Unit
) {
  val context = LocalContext.current
  val isEditing = existingSupply != null
  var name by remember(existingSupply) { mutableStateOf(existingSupply?.name.orEmpty()) }
  var category by remember(existingSupply) {
    mutableStateOf(existingSupply?.category ?: ChoreSupplyCategory.SURFACE_CLEANERS)
  }
  var storageLocation by remember(existingSupply) {
    mutableStateOf(existingSupply?.storageLocation ?: "Under Kitchen Sink")
  }
  var stockLevel by remember(existingSupply) {
    mutableStateOf(existingSupply?.stockLevel ?: StockLevel.FULL)
  }
  var quantityText by remember(existingSupply) {
    mutableStateOf((existingSupply?.quantity ?: 1.0).toString())
  }
  var unit by remember(existingSupply) {
    mutableStateOf(existingSupply?.unit ?: "bottle")
  }
  var minQuantityText by remember(existingSupply) {
    mutableStateOf((existingSupply?.minQuantity ?: 1.0).toString())
  }
  var costDollarsText by remember(existingSupply) {
    val cents = existingSupply?.estimatedCostCents ?: 599
    mutableStateOf(String.format(java.util.Locale.US, "%.2f", cents / 100.0))
  }
  var photoUri by remember(existingSupply) {
    mutableStateOf(existingSupply?.photoUri.orEmpty())
  }
  var notes by remember(existingSupply) {
    mutableStateOf(existingSupply?.notes.orEmpty())
  }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      FoodPhotoProvider.copyPickerUriToInternalStorage(context, uri, "supply_photo")?.let {
        photoUri = it
      }
    }
  }
  val cameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicturePreview()
  ) { bmp ->
    if (bmp != null) {
      FoodPhotoProvider.saveCapturedBitmapToInternalStorage(context, bmp, "supply_cam")?.let {
        photoUri = it
      }
    }
  }

  val metrics = rememberResponsiveMetrics()
  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("dialog_add_edit_supply"),
    title = if (isEditing) "Edit Cleaning Supply" else "Add Cleaning Supply",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = if (isEditing) "Save Supply" else "Add Supply",
        onCancel = onDismiss,
        onConfirm = {
          val cleanName = name.trim()
          if (cleanName.isBlank()) return@AdaptiveDialogActionFooter
          val qty = quantityText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 1.0
          val minQty = minQuantityText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 1.0
          val cents = ((costDollarsText.toDoubleOrNull() ?: 5.99) * 100.0).toInt().coerceAtLeast(0)
          onSave(
            ChoreSupplyItem(
              id = existingSupply?.id ?: "sup_${UUID.randomUUID().toString().take(8)}",
              name = cleanName,
              category = category,
              storageLocation = storageLocation.trim().ifBlank { "Cleaning Closet" },
              stockLevel = stockLevel,
              quantity = qty,
              unit = unit.trim().ifBlank { "bottle" },
              minQuantity = minQty,
              estimatedCostCents = cents,
              photoUri = photoUri,
              notes = notes.trim()
            )
          )
        },
        confirmEnabled = name.trim().isNotEmpty(),
        confirmContainerColor = moodHeroSurface(),
        confirmContentColor = moodHeroInk(),
        confirmTestTag = "btn_save_supply"
      )
    }
  ) {

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Supply Name") },
          placeholder = { Text("e.g., Dishwasher Platinum Pods") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_supply_name")
        )

        Text("Category", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          ChoreSupplyCategory.entries.forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat.shortLabel, fontSize = 11.sp) }
            )
          }
        }

        OutlinedTextField(
          value = storageLocation,
          onValueChange = { storageLocation = it },
          label = { Text("Storage Spot / Cabinet") },
          placeholder = { Text("e.g., Under Kitchen Sink • Left Bin") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        Text("Current Stock Level", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          StockLevel.entries.forEach { level ->
            FilterChip(
              selected = stockLevel == level,
              onClick = { stockLevel = level },
              label = { Text(level.displayName, fontSize = 12.sp) }
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedTextField(
            value = quantityText,
            onValueChange = { quantityText = it },
            label = { Text("Qty") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = unit,
            onValueChange = { unit = it },
            label = { Text("Unit") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = minQuantityText,
            onValueChange = { minQuantityText = it },
            label = { Text("Min Qty") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = costDollarsText,
            onValueChange = { costDollarsText = it },
            label = { Text("Est. $") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }

        if (photoUri.isNotBlank()) {
          AsyncImage(
            model = photoUri,
            contentDescription = "Supply photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxWidth()
              .height(metrics.formPreviewHeight)
              .clip(RoundedCornerShape(12.dp))
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(
            onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.weight(1f)
          ) {
            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Gallery Photo", fontSize = 11.sp)
          }
          OutlinedButton(
            onClick = { cameraLauncher.launch(null) },
            modifier = Modifier.weight(1f)
          ) {
            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Camera Photo", fontSize = 11.sp)
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Usage & Refill Notes (optional)") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth()
        )

  }
}

@Composable
fun ChoreAttachmentViewerDialog(
  attachment: ChoreAttachmentFile,
  choreTitle: String,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("dialog_view_chore_attachment"),
    title = attachment.title,
    subtitle = "${attachment.category.displayName} • Attached to: $choreTitle",
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (attachment.fileUri.isNotBlank()) {
          OutlinedButton(
            onClick = {
              try {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                  setDataAndType(Uri.parse(attachment.fileUri), attachment.mimeType.ifBlank { "*/*" })
                  addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(intent)
              } catch (_: Exception) {
              }
            },
            modifier = Modifier.heightIn(min = 48.dp)
          ) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Open External File")
          }
          Spacer(modifier = Modifier.width(8.dp))
        }
        Button(
          onClick = onDismiss,
          modifier = Modifier.heightIn(min = 48.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = moodHeroSurface(),
            contentColor = moodHeroInk()
          )
        ) {
          Text("Done", fontWeight = FontWeight.Bold)
        }
      }
    }
  ) {
    if (attachment.applianceModel.isNotBlank() || attachment.warrantyExpiryDate.isNotBlank()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(moodHeroAccentSoft().copy(alpha = 0.5f))
          .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        if (attachment.applianceModel.isNotBlank()) {
          Text(
            text = "Model: ${attachment.applianceModel}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
          )
        }
        if (attachment.warrantyExpiryDate.isNotBlank()) {
          Text(
            text = "Warranty: ${attachment.warrantyExpiryDate}",
            style = MaterialTheme.typography.labelMedium.copy(
              color = moodHeroOnAccent(),
              fontWeight = FontWeight.Bold
            )
          )
        }
      }
    }

    if (attachment.sopNotes.isNotBlank()) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Text(
          text = "Standard Operating Procedure & Care Instructions",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        Text(
          text = attachment.sopNotes,
          style = MaterialTheme.typography.bodyMedium
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddChoreRewardDialog(
  creatorName: String,
  onDismiss: () -> Unit,
  onSave: (ChoreReward) -> Unit
) {
  var title by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var pointCost by remember { mutableIntStateOf(80) }
  var iconKey by remember { mutableStateOf("star") }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("dialog_add_chore_reward"),
    title = "Create Family Reward",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Reward",
        onCancel = onDismiss,
        onConfirm = {
          if (title.isBlank()) return@AdaptiveDialogActionFooter
          onSave(
            ChoreReward(
              id = "reward_${UUID.randomUUID()}",
              title = title.trim(),
              description = description.trim(),
              pointCost = pointCost,
              iconKey = iconKey,
              isAvailable = true,
              createdByName = creatorName
            )
          )
        },
        confirmEnabled = title.trim().isNotEmpty(),
        confirmContainerColor = moodHeroSurface(),
        confirmContentColor = moodHeroInk(),
        confirmTestTag = "btn_save_chore_reward"
      )
    }
  ) {
    OutlinedTextField(
      value = title,
      onValueChange = { title = it },
      label = { Text("Reward Title") },
      placeholder = { Text("e.g., Pick Sunday Dessert") },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("input_reward_title")
    )
    OutlinedTextField(
      value = description,
      onValueChange = { description = it },
      label = { Text("Description") },
      maxLines = 2,
      modifier = Modifier.fillMaxWidth()
    )
    Text(
      text = "Point Cost",
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      listOf(40, 60, 80, 100, 120, 150).forEach { cost ->
        FilterChip(
          selected = pointCost == cost,
          onClick = { pointCost = cost },
          label = { Text("$cost pts", fontSize = 12.sp) }
        )
      }
    }
    Text(
      text = "Badge Style",
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      listOf(
        "movie" to "Movie",
        "dinner" to "Dinner Pick",
        "pass" to "Chore Pass",
        "treat" to "Treat",
        "star" to "Privilege"
      ).forEach { (key, label) ->
        FilterChip(
          selected = iconKey == key,
          onClick = { iconKey = key },
          label = { Text(label, fontSize = 11.sp) }
        )
      }
    }
  }
}

@Composable
fun ChoreApprovalFeedbackDialog(
  chore: HouseholdChore,
  onDismiss: () -> Unit,
  onSendBack: (String) -> Unit
) {
  var note by remember { mutableStateOf("") }
  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Needs Another Pass",
    subtitle = "Let ${chore.completedByMemberName.ifBlank { "them" }} know what needs one quick finish on '${chore.title}'.",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Send Back",
        onCancel = onDismiss,
        onConfirm = { onSendBack(note) },
        confirmContainerColor = adaptiveHoneyAccent(),
        confirmContentColor = MaterialTheme.colorScheme.onPrimary
      )
    }
  ) {
    OutlinedTextField(
      value = note,
      onValueChange = { note = it },
      label = { Text("Friendly Note (optional)") },
      placeholder = { Text("e.g., Please wipe stove top too!") },
      modifier = Modifier.fillMaxWidth()
    )
  }
}

fun rewardIconForKey(iconKey: String): ImageVector = when (iconKey.lowercase()) {
  "movie" -> Icons.Default.Movie
  "dinner" -> Icons.Default.LocalDining
  "pass" -> Icons.Default.Weekend
  "treat" -> Icons.Default.Star
  else -> Icons.Default.Star
}

@Composable
fun ChoreTrashDialog(
  deletedChores: List<HouseholdChore>,
  familyMembers: List<FamilyMember>,
  onDismiss: () -> Unit,
  onRestore: (String) -> Unit,
  onRestoreAll: () -> Unit,
  onDeleteForever: (String) -> Unit,
  onEmptyTrash: () -> Unit,
  isAdmin: Boolean = true,
  canEditOrDeleteChore: (HouseholdChore) -> Boolean = { true }
) {
  var confirmEmptyTrash by remember { mutableStateOf(false) }
  val canBulkOperate = isAdmin || deletedChores.all { canEditOrDeleteChore(it) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("dialog_chore_trash"),
    title = "Chore Trash Bin (${deletedChores.size})",
    subtitle = "Deleted chores stay safely recoverable here until restored or permanently deleted.",
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (deletedChores.isNotEmpty() && canBulkOperate) {
          if (confirmEmptyTrash) {
            Button(
              onClick = {
                confirmEmptyTrash = false
                onEmptyTrash()
              },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_confirm_empty_chore_trash"),
              colors = ButtonDefaults.buttonColors(
                containerColor = adaptiveTerracottaAccent(),
                contentColor = MaterialTheme.colorScheme.onError
              )
            ) {
              Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Confirm Empty", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
          } else {
            OutlinedButton(
              onClick = { confirmEmptyTrash = true },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_empty_chore_trash"),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = adaptiveTerracottaAccent()),
              border = BorderStroke(1.dp, adaptiveTerracottaAccent().copy(alpha = 0.5f))
            ) {
              Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Empty Trash", fontSize = 12.sp)
            }
          }
          Spacer(modifier = Modifier.weight(1f))
          Button(
            onClick = {
              confirmEmptyTrash = false
              onRestoreAll()
            },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_restore_all_chores"),
            colors = ButtonDefaults.buttonColors(
              containerColor = moodHeroSurface(),
              contentColor = moodHeroInk()
            )
          ) {
            Icon(Icons.Default.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Restore All", fontWeight = FontWeight.Bold, fontSize = 12.sp)
          }
        } else {
          Spacer(modifier = Modifier.weight(1f))
          Button(
            onClick = onDismiss,
            modifier = Modifier.heightIn(min = 48.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = moodHeroSurface(),
              contentColor = moodHeroInk()
            )
          ) {
            Text("Done", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  ) {
    if (deletedChores.isEmpty()) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = Icons.Default.RestoreFromTrash,
            contentDescription = null,
            tint = adaptiveSageAccent(),
            modifier = Modifier.size(34.dp)
          )
          Text(
            text = "Trash Bin is Empty",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Any deleted task or chore will appear here so you can restore it anytime.",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }
    } else {
      val dateFormatter = remember {
        java.text.SimpleDateFormat("MMM d, h:mm a", java.util.Locale.getDefault())
      }
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        deletedChores.forEach { chore ->
          val canManageChore = isAdmin || canEditOrDeleteChore(chore)
          val assigneeSummary = ChoreEngine.formatAssigneeSummary(chore, familyMembers)
          val deletedTimeLabel = if (chore.deletedAtMillis > 0L) {
            dateFormatter.format(java.util.Date(chore.deletedAtMillis))
          } else {
            "Recently"
          }
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("trash_chore_card_${chore.id}"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = chore.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = buildString {
                      append(chore.zone.shortLabel)
                      if (assigneeSummary.isNotBlank()) append(" • $assigneeSummary")
                      if (chore.checklist.isNotEmpty()) append(" • ${chore.checklist.size} steps")
                    },
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "Deleted by ${chore.deletedByMemberName.ifBlank { "Family" }} • $deletedTimeLabel",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = adaptiveTerracottaAccent(),
                      fontSize = 10.sp
                    )
                  )
                  if (!canManageChore) {
                    Spacer(modifier = Modifier.height(4.dp))
                    OwnershipLockBadge(
                      createdByName = chore.createdByName,
                      canEditOrDelete = false
                    )
                  }
                }
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(moodHeroAccentSoft())
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                  Text(
                    text = "+${chore.points} pts",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = moodHeroOnAccent(),
                      fontWeight = FontWeight.Bold
                    )
                  )
                }
              }

              if (canManageChore) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Button(
                    onClick = { onRestore(chore.id) },
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 48.dp)
                      .testTag("btn_restore_chore_${chore.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                      containerColor = moodHeroSurface(),
                      contentColor = moodHeroInk()
                    )
                  ) {
                    Icon(Icons.Default.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                  }
                  OutlinedButton(
                    onClick = { onDeleteForever(chore.id) },
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .testTag("btn_purge_chore_${chore.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = adaptiveTerracottaAccent()),
                    border = BorderStroke(1.dp, adaptiveTerracottaAccent().copy(alpha = 0.55f))
                  ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = "Delete Forever", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete", fontSize = 12.sp)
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
