package com.example.familyos.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.familyos.domain.WardrobeBodyCareEngine
import com.example.familyos.model.BodyCareAttachment
import com.example.familyos.model.BodyCareCategory
import com.example.familyos.model.BodyCareDocumentType
import com.example.familyos.model.BodyCarePeriod
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.BodyCareSkinFeel
import com.example.familyos.model.BodyCareStepItem
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.StockLevel
import com.example.familyos.ui.components.FoodItemThumbnail
import com.example.familyos.ui.components.responsiveDialogSurface
import com.example.ui.theme.adaptiveForestAccent
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptivePlumAccent
import com.example.ui.theme.adaptiveSageAccent
import com.example.ui.theme.adaptiveTerracottaAccent
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroSurface
import kotlinx.coroutines.delay
import java.util.Locale
import java.util.UUID

private val WEEKDAY_CODES = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
private val PAO_MONTH_CHOICES = listOf(0, 3, 6, 12, 18, 24)
private val STEP_WAIT_CHOICES = listOf(0, 30, 60, 120, 300, 600)
private val SKIN_CYCLING_TAGS = listOf(
  "",
  "Daily Antioxidant + SPF",
  "Cycle Night 1: Gentle Exfoliation",
  "Cycle Night 2: Retinoid Repair",
  "Cycle Nights 3-4: Barrier Recovery",
  "Weekly Hair & Body Spa"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditBodyCareRoutineDialog(
  existingRoutine: BodyCareRoutine?,
  familyMembers: List<FamilyMember>,
  defaultMember: FamilyMember?,
  defaultMemberName: String,
  onDismiss: () -> Unit,
  onSave: (BodyCareRoutine) -> Unit,
  onDelete: (String) -> Unit,
  availableProducts: List<BodyCareProduct> = emptyList(),
  defaultMorningTime: String = BodyCarePeriod.MORNING.defaultTime,
  defaultEveningTime: String = BodyCarePeriod.EVENING.defaultTime,
  defaultIsPrivate: Boolean = false
) {
  val context = LocalContext.current
  val forestAccent = adaptiveForestAccent()
  val honeyAccent = adaptiveHoneyAccent()
  val plumAccent = adaptivePlumAccent()

  fun defaultTimeFor(p: BodyCarePeriod): String = when (p) {
    BodyCarePeriod.MORNING -> defaultMorningTime.ifBlank { BodyCarePeriod.MORNING.defaultTime }
    BodyCarePeriod.EVENING -> defaultEveningTime.ifBlank { BodyCarePeriod.EVENING.defaultTime }
    BodyCarePeriod.WEEKLY -> p.defaultTime
  }

  var title by remember(existingRoutine) { mutableStateOf(existingRoutine?.title.orEmpty()) }
  var period by remember(existingRoutine) { mutableStateOf(existingRoutine?.period ?: BodyCarePeriod.MORNING) }
  var category by remember(existingRoutine) { mutableStateOf(existingRoutine?.category ?: BodyCareCategory.SKINCARE) }
  var memberId by remember(existingRoutine) { mutableStateOf(existingRoutine?.memberId ?: defaultMember?.id.orEmpty()) }
  var memberName by remember(existingRoutine) {
    mutableStateOf(existingRoutine?.memberName ?: defaultMember?.name ?: defaultMemberName.ifBlank { "Household" })
  }
  var selectedDays by remember(existingRoutine) {
    mutableStateOf(existingRoutine?.daysOfWeek?.toSet() ?: emptySet())
  }
  var reminderTime by remember(existingRoutine, defaultMorningTime, defaultEveningTime) {
    mutableStateOf(existingRoutine?.reminderTime ?: defaultTimeFor(BodyCarePeriod.MORNING))
  }
  var reminderEnabled by remember(existingRoutine) { mutableStateOf(existingRoutine?.reminderEnabled ?: true) }
  var estimatedDurationMinutes by remember(existingRoutine) {
    mutableIntStateOf(existingRoutine?.estimatedDurationMinutes ?: 8)
  }
  var skinCyclingTag by remember(existingRoutine) {
    mutableStateOf(existingRoutine?.skinCyclingTag.orEmpty())
  }
  var referencePhotoUri by remember(existingRoutine) {
    mutableStateOf(existingRoutine?.referencePhotoUri.orEmpty())
  }
  var stepItems by remember(existingRoutine) {
    mutableStateOf(
      existingRoutine?.resolvedStepItems?.takeIf { it.isNotEmpty() } ?: listOf(
        BodyCareStepItem(
          id = "step_${UUID.randomUUID()}",
          title = "Gentle cleanse (lukewarm water)",
          waitSeconds = 30
        ),
        BodyCareStepItem(
          id = "step_${UUID.randomUUID()}",
          title = "Treatment serum or barrier moisturizer",
          waitSeconds = 60
        )
      )
    )
  }
  var attachments by remember(existingRoutine) {
    mutableStateOf(existingRoutine?.attachments ?: emptyList())
  }
  var notes by remember(existingRoutine) { mutableStateOf(existingRoutine?.notes.orEmpty()) }
  var isPrivate by remember(existingRoutine, defaultIsPrivate) {
    mutableStateOf(existingRoutine?.isPrivate ?: defaultIsPrivate)
  }
  var validationError by remember { mutableStateOf<String?>(null) }

  // New step builder draft state
  var newStepTitle by remember { mutableStateOf("") }
  var newStepProductId by remember { mutableStateOf("") }
  var newStepWaitSeconds by remember { mutableIntStateOf(0) }
  var newStepIngredientNote by remember { mutableStateOf("") }

  // New dermatologist/ingredient guide draft state
  var showAddAttachmentForm by remember { mutableStateOf(false) }
  var draftDocTitle by remember { mutableStateOf("") }
  var draftDocType by remember { mutableStateOf(BodyCareDocumentType.DERM_NOTE) }
  var draftDocSource by remember { mutableStateOf("") }
  var draftDocConflict by remember { mutableStateOf("") }
  var draftDocSummary by remember { mutableStateOf("") }
  var draftDocUri by remember { mutableStateOf("") }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
      }
      referencePhotoUri = uri.toString()
    }
  }

  val pdfPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
      }
      draftDocUri = uri.toString()
      if (draftDocTitle.isBlank()) {
        draftDocTitle = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Routine Protocol PDF" }
          ?: "Routine Protocol PDF"
      }
      showAddAttachmentForm = true
    }
  }

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("dialog_add_edit_body_routine"),
    title = if (existingRoutine == null) "Create Body Care Ritual" else "Edit Body Care Ritual",
    headerTrailing = if (existingRoutine != null) {
      {
        IconButton(
          onClick = { onDelete(existingRoutine.id) },
          modifier = Modifier.size(48.dp)
        ) {
          Icon(Icons.Default.Delete, contentDescription = "Delete Ritual", tint = MaterialTheme.colorScheme.error)
        }
      }
    } else null,
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Ritual",
        onCancel = onDismiss,
        onConfirm = {
          val cleanTitle = title.trim()
          if (cleanTitle.isEmpty()) {
            validationError = "Please enter a routine title."
            return@AdaptiveDialogActionFooter
          }
          val finalSteps = if (stepItems.isNotEmpty()) {
            stepItems
          } else {
            listOf(BodyCareStepItem(id = "step_1", title = "Complete ritual"))
          }
          onSave(
            BodyCareRoutine(
              id = existingRoutine?.id ?: "b_rout_${UUID.randomUUID()}",
              title = cleanTitle,
              period = period,
              category = category,
              memberId = memberId,
              memberName = memberName,
              ownerUid = existingRoutine?.ownerUid.orEmpty(),
              daysOfWeek = WEEKDAY_CODES.filter { it in selectedDays },
              steps = finalSteps.map { it.title },
              stepItems = finalSteps,
              attachments = attachments,
              referencePhotoUri = referencePhotoUri,
              estimatedDurationMinutes = estimatedDurationMinutes,
              skinCyclingTag = skinCyclingTag,
              reminderTime = reminderTime.trim().ifBlank { defaultTimeFor(period) },
              reminderEnabled = reminderEnabled,
              streakDays = existingRoutine?.streakDays ?: 0,
              lastCompletedDate = existingRoutine?.lastCompletedDate.orEmpty(),
              isPrivate = isPrivate,
              notes = notes.trim()
            )
          )
        },
        confirmContainerColor = moodHeroSurface(),
        confirmContentColor = moodHeroInk(),
        confirmTestTag = "btn_save_body_routine"
      )
    }
  ) {

        OutlinedTextField(
          value = title,
          onValueChange = {
            title = it
            validationError = null
          },
          label = { Text("Routine Title (e.g., Morning Hydration & SPF)") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_body_routine_title")
        )

        // Reference photo + Estimated duration row
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            FoodItemThumbnail(
              name = title.ifBlank { category.displayName },
              category = InventoryCategory.OTHER,
              customPhotoUri = referencePhotoUri,
              size = 56.dp,
              shapeRadius = 12.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Ritual Reference Photo & Duration",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
              )
              Text(
                text = if (referencePhotoUri.isNotBlank()) "Custom reference photo attached" else "Optional shelf lineup or diagram photo",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                  onClick = {
                    photoPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  }
                ) {
                  Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(if (referencePhotoUri.isBlank()) "Pick Photo" else "Change Photo")
                }
                if (referencePhotoUri.isNotBlank()) {
                  TextButton(onClick = { referencePhotoUri = "" }) {
                    Text("Clear")
                  }
                }
              }
            }
          }
        }

        Text(
          text = "Period",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          BodyCarePeriod.entries.forEach { p ->
            val selected = period == p
            Surface(
              shape = RoundedCornerShape(50),
              color = if (selected) moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
              modifier = Modifier.clickable {
                period = p
                if (existingRoutine == null) reminderTime = defaultTimeFor(p)
              }
            ) {
              Text(
                text = p.displayName,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) moodHeroInk() else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
              )
            }
          }
        }

        Text(
          text = "Category",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          BodyCareCategory.entries.forEach { cat ->
            val selected = category == cat
            Surface(
              shape = RoundedCornerShape(50),
              color = if (selected) adaptiveTerracottaAccent() else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
              modifier = Modifier.clickable { category = cat }
            ) {
              Text(
                text = cat.displayName,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) moodHeroInk() else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
              )
            }
          }
        }

        // Skin Cycling & Ritual Protocol Tag
        Text(
          text = "Skin-Cycling / Ritual Focus Tag",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          SKIN_CYCLING_TAGS.forEach { tag ->
            val label = tag.ifBlank { "Standard Routine" }
            val selected = skinCyclingTag == tag
            Surface(
              shape = RoundedCornerShape(50),
              color = if (selected) plumAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              border = if (selected) BorderStroke(1.dp, plumAccent) else null,
              modifier = Modifier.clickable { skinCyclingTag = tag }
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) plumAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
              )
            }
          }
        }

        if (familyMembers.isNotEmpty()) {
          Text(
            text = "Assigned Member",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            familyMembers.forEach { member ->
              val selected = memberId == member.id
              Surface(
                shape = RoundedCornerShape(50),
                color = if (selected) moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.clickable {
                  memberId = member.id
                  memberName = member.name
                }
              ) {
                Text(
                  text = member.name,
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = if (selected) moodHeroInk() else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
              }
            }
          }
        }

        Text(
          text = "Schedule Days (leave all unselected for Daily)",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          WEEKDAY_CODES.forEach { dayCode ->
            val selected = dayCode in selectedDays
            Surface(
              shape = RoundedCornerShape(50),
              color = if (selected) moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
              modifier = Modifier.clickable {
                selectedDays = if (selected) selectedDays - dayCode else selectedDays + dayCode
              }
            ) {
              Text(
                text = dayCode,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) moodHeroInk() else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = reminderTime,
            onValueChange = { reminderTime = it },
            label = { Text("Time (HH:mm)") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = estimatedDurationMinutes.toString(),
            onValueChange = { raw ->
              estimatedDurationMinutes = raw.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 120) ?: 8
            },
            label = { Text("Est. Mins") },
            singleLine = true,
            modifier = Modifier.width(105.dp)
          )
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Reminder", style = MaterialTheme.typography.labelSmall)
            Switch(
              checked = reminderEnabled,
              onCheckedChange = { reminderEnabled = it }
            )
          }
        }

        HorizontalDivider()

        // INTERACTIVE STEP CHECKLIST BUILDER (LINKED TO SHELF PRODUCTS & TIMERS)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = "Interactive Ritual Steps (${stepItems.size})",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
              text = "Link steps to Bathroom Shelf products & absorption timers",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          stepItems.forEachIndexed { idx, step ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = "${idx + 1}. ${step.title}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (step.linkedProductName.isNotBlank()) {
                      Text(
                        text = "Shelf: ${step.linkedProductName}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = forestAccent
                      )
                    }
                    if (step.waitSeconds > 0) {
                      Text(
                        text = "Timer: ${formatWaitDuration(step.waitSeconds)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = honeyAccent
                      )
                    }
                  }
                  if (step.ingredientNote.isNotBlank()) {
                    Text(
                      text = step.ingredientNote,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
                IconButton(
                  onClick = {
                    stepItems = stepItems.filterNot { it.id == step.id }
                  }
                ) {
                  Icon(Icons.Default.Close, contentDescription = "Remove step")
                }
              }
            }
          }
        }

        // Add new step composer box
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(
              text = "Add Step to Checklist",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
            OutlinedTextField(
              value = newStepTitle,
              onValueChange = { newStepTitle = it },
              label = { Text("Step instruction (e.g., Apply Vitamin C serum)") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("input_body_routine_new_step_title")
            )
            if (availableProducts.isNotEmpty()) {
              Text(
                text = "Link Bathroom Shelf Product (optional)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = if (newStepProductId.isBlank()) forestAccent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, if (newStepProductId.isBlank()) forestAccent else MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier.clickable { newStepProductId = "" }
                ) {
                  Text(
                    text = "None",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (newStepProductId.isBlank()) forestAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                  )
                }
                availableProducts.take(8).forEach { prod ->
                  val selected = newStepProductId == prod.id
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) forestAccent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (selected) forestAccent else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.clickable { newStepProductId = prod.id }
                  ) {
                    Text(
                      text = prod.name,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = if (selected) forestAccent else MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                  }
                }
              }
            }
            Text(
              text = "Step Wait / Absorption Timer",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              STEP_WAIT_CHOICES.forEach { sec ->
                val selected = newStepWaitSeconds == sec
                Surface(
                  shape = RoundedCornerShape(50),
                  color = if (selected) honeyAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, if (selected) honeyAccent else MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier.clickable { newStepWaitSeconds = sec }
                ) {
                  Text(
                    text = if (sec == 0) "No timer" else formatWaitDuration(sec),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) honeyAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                  )
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              OutlinedTextField(
                value = newStepIngredientNote,
                onValueChange = { newStepIngredientNote = it },
                label = { Text("Active ingredient or application tip (optional)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
              )
              Button(
                onClick = {
                  val clean = newStepTitle.trim()
                  if (clean.isNotEmpty()) {
                    val linkedProd = availableProducts.firstOrNull { it.id == newStepProductId }
                    stepItems = stepItems + BodyCareStepItem(
                      id = "step_${UUID.randomUUID()}",
                      title = clean,
                      linkedProductId = linkedProd?.id.orEmpty(),
                      linkedProductName = linkedProd?.name.orEmpty(),
                      waitSeconds = newStepWaitSeconds,
                      ingredientNote = newStepIngredientNote.trim()
                    )
                    newStepTitle = ""
                    newStepProductId = ""
                    newStepWaitSeconds = 0
                    newStepIngredientNote = ""
                  }
                },
                colors = ButtonDefaults.buttonColors(
                  containerColor = moodHeroSurface(),
                  contentColor = moodHeroInk()
                )
              ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Step")
              }
            }
          }
        }

        HorizontalDivider()

        // DERMATOLOGIST NOTES, INGREDIENT GUIDES & ROUTINE PDFs
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Dermatologist Notes, Ingredient Guides & PDFs (${attachments.size})",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
              text = "Attach clinical instructions, conflict warnings, or routine PDFs",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
              onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf", "image/*")) }
            ) {
              Text("Attach File")
            }
            OutlinedButton(
              onClick = { showAddAttachmentForm = !showAddAttachmentForm }
            ) {
              Text(if (showAddAttachmentForm) "Hide" else "+ Guide")
            }
          }
        }

        if (attachments.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            attachments.forEach { att ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = plumAccent.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, plumAccent.copy(alpha = 0.35f))
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = "[${att.type.shortBadge}] ${att.title}",
                      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                      color = plumAccent
                    )
                    if (att.conflictWarning.isNotBlank()) {
                      Text(
                        text = "Safety: ${att.conflictWarning}",
                        style = MaterialTheme.typography.bodySmall,
                        color = honeyAccent
                      )
                    }
                  }
                  IconButton(
                    onClick = { attachments = attachments.filterNot { it.id == att.id } }
                  ) {
                    Icon(Icons.Default.Close, contentDescription = "Remove attachment")
                  }
                }
              }
            }
          }
        }

        if (showAddAttachmentForm) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = "Add Dermatologist Note / Ingredient Guide",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                BodyCareDocumentType.entries.forEach { docType ->
                  val selected = draftDocType == docType
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) plumAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (selected) plumAccent else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.clickable { draftDocType = docType }
                  ) {
                    Text(
                      text = docType.displayName,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = if (selected) plumAccent else MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                  }
                }
              }
              OutlinedTextField(
                value = draftDocTitle,
                onValueChange = { draftDocTitle = it },
                label = { Text("Guide Title (e.g., Dr. Lin Retinoid Layering Protocol)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )
              OutlinedTextField(
                value = draftDocSource,
                onValueChange = { draftDocSource = it },
                label = { Text("Dermatologist / Source Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )
              OutlinedTextField(
                value = draftDocConflict,
                onValueChange = { draftDocConflict = it },
                label = { Text("Active Ingredient Conflict / Safety Warning") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
              )
              OutlinedTextField(
                value = draftDocSummary,
                onValueChange = { draftDocSummary = it },
                label = { Text("Step-by-step Instructions / Summary") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
              ) {
                Button(
                  onClick = {
                    val cleanTitle = draftDocTitle.trim()
                    if (cleanTitle.isNotEmpty()) {
                      attachments = attachments + BodyCareAttachment(
                        id = "att_${UUID.randomUUID()}",
                        title = cleanTitle,
                        type = draftDocType,
                        uriString = draftDocUri,
                        sourceOrDoctor = draftDocSource.trim(),
                        conflictWarning = draftDocConflict.trim(),
                        summaryNotes = draftDocSummary.trim()
                      )
                      draftDocTitle = ""
                      draftDocSource = ""
                      draftDocConflict = ""
                      draftDocSummary = ""
                      draftDocUri = ""
                      showAddAttachmentForm = false
                    }
                  },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = moodHeroSurface(),
                    contentColor = moodHeroInk()
                  )
                ) {
                  Text("Save Guide to Routine")
                }
              }
            }
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Additional Routine Notes (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Private Routine",
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
              text = "Only visible to your account",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Switch(
            checked = isPrivate,
            onCheckedChange = { isPrivate = it },
            modifier = Modifier.testTag("switch_body_routine_private")
          )
        }

        validationError?.let { err ->
          Text(
            text = err,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
          )
        }

  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditBodyCareProductDialog(
  existingProduct: BodyCareProduct?,
  familyMembers: List<FamilyMember>,
  defaultMember: FamilyMember?,
  defaultMemberName: String,
  todayDate: String,
  onDismiss: () -> Unit,
  onSave: (BodyCareProduct) -> Unit,
  onDelete: (String) -> Unit,
  defaultPaoMonths: Int = 12,
  defaultIsPrivate: Boolean = false
) {
  val context = LocalContext.current
  val plumAccent = adaptivePlumAccent()
  var name by remember(existingProduct) { mutableStateOf(existingProduct?.name.orEmpty()) }
  var brand by remember(existingProduct) { mutableStateOf(existingProduct?.brand.orEmpty()) }
  var category by remember(existingProduct) { mutableStateOf(existingProduct?.category ?: BodyCareCategory.SKINCARE) }
  var stockLevel by remember(existingProduct) { mutableStateOf(existingProduct?.stockLevel ?: StockLevel.FULL) }
  var ownerMemberId by remember(existingProduct) {
    mutableStateOf(existingProduct?.ownerMemberId ?: defaultMember?.id.orEmpty())
  }
  var ownerMemberName by remember(existingProduct) {
    mutableStateOf(existingProduct?.ownerMemberName ?: defaultMember?.name ?: defaultMemberName.ifBlank { "Shared Bath" })
  }
  var openedDate by remember(existingProduct) {
    mutableStateOf(existingProduct?.openedDate?.ifBlank { todayDate } ?: todayDate)
  }
  var paoMonths by remember(existingProduct, defaultPaoMonths) {
    mutableIntStateOf(existingProduct?.paoMonths ?: defaultPaoMonths.coerceAtLeast(0))
  }
  var expiryDate by remember(existingProduct) { mutableStateOf(existingProduct?.expiryDate.orEmpty()) }
  var routinePeriodTag by remember(existingProduct) {
    mutableStateOf(existingProduct?.routinePeriodTag ?: "AM & PM")
  }
  var costDollarsText by remember(existingProduct) {
    val cents = existingProduct?.estimatedCostCents ?: 0
    mutableStateOf(if (cents > 0) String.format(Locale.US, "%.2f", cents / 100.0) else "")
  }
  var referencePhotoUri by remember(existingProduct) {
    mutableStateOf(existingProduct?.referencePhotoUri.orEmpty())
  }
  var activeIngredients by remember(existingProduct) {
    mutableStateOf(existingProduct?.activeIngredients.orEmpty())
  }
  var conflictWarning by remember(existingProduct) {
    mutableStateOf(existingProduct?.conflictWarning.orEmpty())
  }
  var attachments by remember(existingProduct) {
    mutableStateOf(existingProduct?.attachments ?: emptyList())
  }
  var notes by remember(existingProduct) { mutableStateOf(existingProduct?.notes.orEmpty()) }
  var isPrivate by remember(existingProduct, defaultIsPrivate) {
    mutableStateOf(existingProduct?.isPrivate ?: defaultIsPrivate)
  }
  var validationError by remember { mutableStateOf<String?>(null) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
      }
      referencePhotoUri = uri.toString()
    }
  }

  val docPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
      }
      val fileName = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Product Safety Leaflet" }
        ?: "Product Safety Leaflet"
      attachments = attachments + BodyCareAttachment(
        id = "prod_att_${UUID.randomUUID()}",
        title = fileName,
        type = BodyCareDocumentType.INGREDIENT_GUIDE,
        uriString = uri.toString(),
        sourceOrDoctor = brand.ifBlank { "Product Guide" },
        conflictWarning = conflictWarning,
        summaryNotes = activeIngredients
      )
    }
  }

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("dialog_add_edit_body_product"),
    title = if (existingProduct == null) "Add Bathroom Shelf Product" else "Edit Shelf Product",
    headerTrailing = if (existingProduct != null) {
      {
        IconButton(
          onClick = { onDelete(existingProduct.id) },
          modifier = Modifier.size(48.dp)
        ) {
          Icon(Icons.Default.Delete, contentDescription = "Delete Product", tint = MaterialTheme.colorScheme.error)
        }
      }
    } else null,
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Product",
        onCancel = onDismiss,
        onConfirm = {
          val cleanName = name.trim()
          if (cleanName.isEmpty()) {
            validationError = "Please enter a product name."
            return@AdaptiveDialogActionFooter
          }
          val parsedDollars = costDollarsText.trim().toDoubleOrNull() ?: 0.0
          val costCents = (parsedDollars * 100).toInt().coerceAtLeast(0)
          onSave(
            BodyCareProduct(
              id = existingProduct?.id ?: "b_prod_${UUID.randomUUID()}",
              name = cleanName,
              brand = brand.trim(),
              category = category,
              stockLevel = stockLevel,
              ownerMemberId = ownerMemberId,
              ownerMemberName = ownerMemberName,
              ownerUid = existingProduct?.ownerUid.orEmpty(),
              openedDate = openedDate.trim(),
              paoMonths = paoMonths,
              expiryDate = expiryDate.trim(),
              routinePeriodTag = routinePeriodTag.trim().ifBlank { "Daily" },
              estimatedCostCents = costCents,
              isPrivate = isPrivate,
              notes = notes.trim(),
              referencePhotoUri = referencePhotoUri,
              activeIngredients = activeIngredients.trim(),
              conflictWarning = conflictWarning.trim(),
              attachments = attachments
            )
          )
        },
        confirmContainerColor = moodHeroSurface(),
        confirmContentColor = moodHeroInk(),
        confirmTestTag = "btn_save_body_product"
      )
    }
  ) {

        // Product Reference Photo Picker
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            FoodItemThumbnail(
              name = name.ifBlank { category.displayName },
              category = InventoryCategory.OTHER,
              customPhotoUri = referencePhotoUri,
              size = 56.dp,
              shapeRadius = 12.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Product Reference Photo",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                  onClick = {
                    photoPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  }
                ) {
                  Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(if (referencePhotoUri.isBlank()) "Pick Photo" else "Change Photo")
                }
                if (referencePhotoUri.isNotBlank()) {
                  TextButton(onClick = { referencePhotoUri = "" }) {
                    Text("Clear")
                  }
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedTextField(
            value = name,
            onValueChange = {
              name = it
              validationError = null
            },
            label = { Text("Product Name") },
            singleLine = true,
            modifier = Modifier
              .weight(1.4f)
              .testTag("input_body_product_name")
          )
          OutlinedTextField(
            value = brand,
            onValueChange = { brand = it },
            label = { Text("Brand") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }

        Text(
          text = "Category",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          BodyCareCategory.entries.forEach { cat ->
            val selected = category == cat
            Surface(
              shape = RoundedCornerShape(50),
              color = if (selected) moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
              modifier = Modifier.clickable { category = cat }
            ) {
              Text(
                text = cat.displayName,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) moodHeroInk() else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
              )
            }
          }
        }

        Text(
          text = "Stock Level",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          StockLevel.entries.forEach { level ->
            val selected = stockLevel == level
            Surface(
              shape = RoundedCornerShape(50),
              color = if (selected) adaptiveTerracottaAccent() else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
              modifier = Modifier.clickable { stockLevel = level }
            ) {
              Text(
                text = level.displayName,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) moodHeroInk() else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
              )
            }
          }
        }

        Text(
          text = "Owner / Bathroom Shelf",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          val sharedSelected = ownerMemberId.isBlank()
          Surface(
            shape = RoundedCornerShape(50),
            color = if (sharedSelected) moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.clickable {
              ownerMemberId = ""
              ownerMemberName = "Shared Bath"
            }
          ) {
            Text(
              text = "Shared Bath",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = if (sharedSelected) moodHeroInk() else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
          }
          familyMembers.forEach { member ->
            val selected = ownerMemberId == member.id
            Surface(
              shape = RoundedCornerShape(50),
              color = if (selected) moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
              modifier = Modifier.clickable {
                ownerMemberId = member.id
                ownerMemberName = member.name
              }
            ) {
              Text(
                text = member.name,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) moodHeroInk() else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedTextField(
            value = openedDate,
            onValueChange = { openedDate = it },
            label = { Text("Opened Date (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = expiryDate,
            onValueChange = { expiryDate = it },
            label = { Text("Explicit Expiry (optional)") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }

        Text(
          text = "PAO (Period After Opening in months)",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          PAO_MONTH_CHOICES.forEach { m ->
            val selected = paoMonths == m
            Surface(
              shape = RoundedCornerShape(50),
              color = if (selected) moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
              modifier = Modifier.clickable { paoMonths = m }
            ) {
              Text(
                text = if (m == 0) "No PAO" else "${m}M",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) moodHeroInk() else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
              )
            }
          }
        }

        // Active ingredients & layering conflict warning
        OutlinedTextField(
          value = activeIngredients,
          onValueChange = { activeIngredients = it },
          label = { Text("Key Active Ingredients (e.g., Ceramides NP, 18% Zinc Oxide)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = conflictWarning,
          onValueChange = { conflictWarning = it },
          label = { Text("Layering Conflict / Patch-Test Warning (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Attached Product Guides / PDFs (${attachments.size})",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
          )
          OutlinedButton(
            onClick = { docPickerLauncher.launch(arrayOf("application/pdf", "image/*")) }
          ) {
            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Attach Leaflet / PDF")
          }
        }
        if (attachments.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            attachments.forEach { att ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "• [${att.type.shortBadge}] ${att.title}",
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                  color = plumAccent,
                  modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { attachments = attachments.filterNot { it.id == att.id } }) {
                  Text("Remove")
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedTextField(
            value = routinePeriodTag,
            onValueChange = { routinePeriodTag = it },
            label = { Text("Usage Tag (e.g., AM & PM)") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = costDollarsText,
            onValueChange = { costDollarsText = it },
            label = { Text("Est. Cost ($)") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Notes (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Private Shelf Item",
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
              text = "Hidden from other household accounts",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Switch(
            checked = isPrivate,
            onCheckedChange = { isPrivate = it },
            modifier = Modifier.testTag("switch_body_product_private")
          )
        }

        validationError?.let { err ->
          Text(
            text = err,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
          )
        }

  }
}

/**
 * Interactive Guided Ritual Completion & Progress Diary Dialog:
 * - Step-by-step interactive checklist with live countdown timer for timed steps
 * - Before & After progress/reaction photo pickers
 * - Skin / Hair Feel selector chips & diary notes
 * - 1-tap checkbox to flag any linked Bathroom Shelf product as Running Low & push to Shopping List
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompleteBodyCareRitualDiaryDialog(
  routine: BodyCareRoutine,
  products: List<BodyCareProduct>,
  onDismiss: () -> Unit,
  onToggleStep: (String) -> Unit,
  onConfirmComplete: (
    beforePhotoUri: String,
    afterPhotoUri: String,
    skinFeel: BodyCareSkinFeel,
    diaryNotes: String,
    lowProductIds: List<String>
  ) -> Unit
) {
  val context = LocalContext.current
  val forestAccent = adaptiveForestAccent()
  val honeyAccent = adaptiveHoneyAccent()
  val plumAccent = adaptivePlumAccent()
  val terracottaAccent = adaptiveTerracottaAccent()

  val steps = routine.resolvedStepItems
  val linkedProducts = remember(routine, products) {
    val linkedIds = steps.mapNotNull { it.linkedProductId.takeIf { id -> id.isNotBlank() } }.toSet()
    products.filter { it.id in linkedIds }
  }

  var beforePhotoUri by remember { mutableStateOf("") }
  var afterPhotoUri by remember { mutableStateOf("") }
  var selectedSkinFeel by remember { mutableStateOf(BodyCareSkinFeel.CALM_HYDRATED) }
  var diaryNotes by remember { mutableStateOf("") }
  var flaggedLowProductIds by remember { mutableStateOf(setOf<String>()) }

  // Live step countdown timer state
  var activeTimerStepTitle by remember { mutableStateOf<String?>(null) }
  var remainingSeconds by remember { mutableIntStateOf(0) }
  var timerRunning by remember { mutableStateOf(false) }

  LaunchedEffect(timerRunning, remainingSeconds) {
    if (timerRunning && remainingSeconds > 0) {
      delay(1000L)
      remainingSeconds -= 1
      if (remainingSeconds == 0) {
        timerRunning = false
      }
    }
  }

  val beforePhotoLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      beforePhotoUri = uri.toString()
    }
  }

  val afterPhotoLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      runCatching {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      afterPhotoUri = uri.toString()
    }
  }

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("dialog_complete_body_ritual_diary"),
    title = "Complete Ritual & Progress Diary",
    subtitle = "${routine.title} • ${routine.memberName} • ${routine.period.displayName}",
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Log Ritual",
        onCancel = onDismiss,
        onConfirm = {
          onConfirmComplete(
            beforePhotoUri,
            afterPhotoUri,
            selectedSkinFeel,
            diaryNotes.trim(),
            flaggedLowProductIds.toList()
          )
        },
        confirmContainerColor = moodHeroSurface(),
        confirmContentColor = moodHeroInk(),
        confirmTestTag = "btn_confirm_complete_body_ritual"
      )
    }
  ) {

        // Live countdown timer banner when a step timer is running
        if (activeTimerStepTitle != null) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = honeyAccent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, honeyAccent)
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (remainingSeconds > 0) "Step Timer Running: ${formatWaitDuration(remainingSeconds)}" else "Timer Complete!",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = honeyAccent
                )
                Text(
                  text = activeTimerStepTitle.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (remainingSeconds > 0) {
                  OutlinedButton(onClick = { timerRunning = !timerRunning }) {
                    Text(if (timerRunning) "Pause" else "Resume")
                  }
                }
                TextButton(
                  onClick = {
                    timerRunning = false
                    remainingSeconds = 0
                    activeTimerStepTitle = null
                  }
                ) {
                  Text("Dismiss")
                }
              }
            }
          }
        }

        // Step-by-Step Interactive Checklist
        Text(
          text = "1. Interactive Step Checklist (${routine.completedStepCount}/${steps.size} checked)",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          steps.forEachIndexed { index, step ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (step.isCompleted) forestAccent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
              border = BorderStroke(
                1.dp,
                if (step.isCompleted) forestAccent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
              )
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onToggleStep(step.id) }
                  .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Checkbox(
                    checked = step.isCompleted,
                    onCheckedChange = { onToggleStep(step.id) }
                  )
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = "Step ${index + 1}: ${step.title}",
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    if (step.linkedProductName.isNotBlank()) {
                      Text(
                        text = "Shelf Product: ${step.linkedProductName}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = forestAccent
                      )
                    }
                    if (step.ingredientNote.isNotBlank()) {
                      Text(
                        text = step.ingredientNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  }
                }
                if (step.waitSeconds > 0) {
                  OutlinedButton(
                    onClick = {
                      activeTimerStepTitle = step.title
                      remainingSeconds = step.waitSeconds
                      timerRunning = true
                    }
                  ) {
                    Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(formatWaitDuration(step.waitSeconds))
                  }
                }
              }
            }
          }
        }

        HorizontalDivider()

        // Before & After Progress / Reaction Diary Photos
        Text(
          text = "2. Visual Progress & Skin/Hair Reaction Photos (Optional)",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              FoodItemThumbnail(
                name = "Before ${routine.title}",
                category = InventoryCategory.OTHER,
                customPhotoUri = beforePhotoUri,
                size = 54.dp,
                shapeRadius = 12.dp
              )
              Text(
                text = if (beforePhotoUri.isBlank()) "Before / Baseline" else "Before Photo Ready",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
              )
              OutlinedButton(
                onClick = {
                  beforePhotoLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                }
              ) {
                Text(if (beforePhotoUri.isBlank()) "Pick Before" else "Change")
              }
            }
          }

          Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              FoodItemThumbnail(
                name = "After ${routine.title}",
                category = InventoryCategory.OTHER,
                customPhotoUri = afterPhotoUri,
                size = 54.dp,
                shapeRadius = 12.dp
              )
              Text(
                text = if (afterPhotoUri.isBlank()) "After / Finish Glow" else "After Photo Ready",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
              )
              OutlinedButton(
                onClick = {
                  afterPhotoLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                }
              ) {
                Text(if (afterPhotoUri.isBlank()) "Pick After" else "Change")
              }
            }
          }
        }

        // Skin / Hair Feel Check-In
        Text(
          text = "3. Skin & Hair Feel Check-In",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          BodyCareSkinFeel.entries.forEach { feel ->
            val selected = selectedSkinFeel == feel
            val chipColor = if (feel == BodyCareSkinFeel.MILD_SENSITIVITY) terracottaAccent else forestAccent
            Surface(
              shape = RoundedCornerShape(50),
              color = if (selected) chipColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              border = BorderStroke(1.dp, if (selected) chipColor else MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.clickable { selectedSkinFeel = feel }
            ) {
              Text(
                text = feel.displayName,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (selected) chipColor else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
              )
            }
          }
        }

        OutlinedTextField(
          value = diaryNotes,
          onValueChange = { diaryNotes = it },
          label = { Text("Progress / Reaction Diary Note (e.g., Barrier feels calm, no redness)") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_body_ritual_diary_note")
        )

        // Flag any linked shelf products as Running Low -> Push to Shopping List
        if (linkedProducts.isNotEmpty()) {
          Text(
            text = "4. Flag Linked Shelf Products Running Low (Auto-Queues Shopping Refill)",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            linkedProducts.forEach { prod ->
              val flagged = prod.id in flaggedLowProductIds
              Surface(
                shape = RoundedCornerShape(50),
                color = if (flagged) honeyAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, if (flagged) honeyAccent else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.clickable {
                  flaggedLowProductIds = if (flagged) flaggedLowProductIds - prod.id else flaggedLowProductIds + prod.id
                }
              ) {
                Text(
                  text = if (flagged) "Running Low: ${prod.name} (Queued)" else "Flag Low: ${prod.name}",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                  color = if (flagged) honeyAccent else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                )
              }
            }
          }
        }

  }
}

/**
 * High-contrast Viewer Modal for Dermatologist Notes, Active Ingredient Layering Guides & Routine PDFs.
 */
@Composable
fun BodyCareAttachmentViewerDialog(
  attachment: BodyCareAttachment,
  parentLabel: String,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val plumAccent = adaptivePlumAccent()
  val honeyAccent = adaptiveHoneyAccent()
  val forestAccent = adaptiveForestAccent()

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("dialog_body_attachment_viewer"),
    title = attachment.title,
    subtitle = "${attachment.type.displayName} • $parentLabel",
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
      ) {
        Button(
          onClick = onDismiss,
          modifier = Modifier.heightIn(min = 48.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = moodHeroSurface(),
            contentColor = moodHeroInk()
          )
        ) {
          Text("Done")
        }
      }
    }
  ) {

        if (attachment.sourceOrDoctor.isNotBlank()) {
          Text(
            text = "Source / Clinician: ${attachment.sourceOrDoctor}",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = forestAccent
          )
        }

        if (attachment.conflictWarning.isNotBlank()) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = honeyAccent.copy(alpha = 0.15f),
            border = BorderStroke(1.dp, honeyAccent.copy(alpha = 0.55f))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Safety Warning",
                tint = honeyAccent
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Active Ingredient / Layering Safety Alert",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = honeyAccent
                )
                Text(
                  text = attachment.conflictWarning,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface
                )
              }
            }
          }
        }

        if (attachment.summaryNotes.isNotBlank()) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Text(
                text = "Protocol & Application Guide",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
              )
              Text(
                text = attachment.summaryNotes,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
          }
        }

        if (attachment.uriString.isNotBlank()) {
          OutlinedButton(
            onClick = {
              runCatching {
                val uri = Uri.parse(attachment.uriString)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                  setDataAndType(uri, if (attachment.uriString.endsWith(".pdf", true)) "application/pdf" else "*/*")
                  addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
              }
            },
            modifier = Modifier.fillMaxWidth()
          ) {
            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open External Document / PDF")
          }
        }

  }
}

fun formatWaitDuration(seconds: Int): String {
  if (seconds <= 0) return "0s"
  return if (seconds >= 60 && seconds % 60 == 0) {
    "${seconds / 60}m"
  } else if (seconds > 60) {
    "${seconds / 60}m ${seconds % 60}s"
  } else {
    "${seconds}s"
  }
}
