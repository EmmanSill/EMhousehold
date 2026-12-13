package com.example.familyos.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.familyos.domain.FoodPhotoProvider
import com.example.familyos.model.ChecklistApprovalStatus
import com.example.familyos.model.ChecklistItem
import com.example.familyos.model.ChecklistLinkReference
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.ui.components.FullScreenImageViewerDialog
import com.example.ui.theme.LocalAppMoodTheme
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.resolveMoodPaletteSpec
import java.io.File

@Composable
fun ChecklistProgressRing(
  progress: Float,
  size: Dp = 56.dp,
  strokeWidth: Dp = 6.dp,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
  centerLabel: String? = null,
  modifier: Modifier = Modifier
) {
  val animatedProgress by animateFloatAsState(
    targetValue = progress.coerceIn(0f, 1f),
    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
    label = "checklist_ring_sweep"
  )
  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = strokeWidth.toPx()
      val diameter = minOf(this.size.width, this.size.height) - strokePx
      val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
      val arcSize = Size(diameter, diameter)
      drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round)
      )
      if (animatedProgress > 0.005f) {
        drawArc(
          color = accentColor,
          startAngle = -90f,
          sweepAngle = 360f * animatedProgress,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
      }
    }
    Text(
      text = centerLabel ?: "${(animatedProgress * 100).toInt()}%",
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.ExtraBold,
      color = MaterialTheme.colorScheme.onSurface
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChecklistRunnerPane(
  checklist: HouseholdChecklist,
  familyMembers: List<FamilyMember>,
  isParentOrAdmin: Boolean,
  showBackButton: Boolean,
  undoResetAvailable: Boolean,
  onBack: () -> Unit,
  onToggleItem: (String) -> Unit,
  onToggleSubItem: (itemId: String, subItemId: String) -> Unit,
  onQuickAddItem: (sectionId: String, title: String) -> Unit,
  onAttachPhotoProof: (itemId: String, savedUri: String) -> Unit,
  onSaveEditedItem: (ChecklistItem) -> Unit,
  onDeleteItem: (String) -> Unit,
  onResetChecklist: () -> Unit,
  onUndoReset: () -> Unit,
  onSaveAsTemplate: () -> Unit,
  onTogglePin: () -> Unit,
  onEditChecklist: () -> Unit,
  onPrintChecklist: () -> Unit,
  onSubmitForApproval: () -> Unit,
  onApproveChecklist: (String) -> Unit,
  onRequestRevision: (String) -> Unit,
  linkedGoalReferences: List<ChecklistLinkReference> = emptyList(),
  onOpenLinkedGoalReference: ((ChecklistLinkReference) -> Unit)? = null,
  onPromoteToProject: (() -> Unit)? = null,
  onOpenWallPosterStudio: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val mood = resolveMoodPaletteSpec(LocalAppMoodTheme.current, LocalIsDarkTheme.current)

  var editingItem by remember(checklist.id) { mutableStateOf<ChecklistItem?>(null) }
  var addingToSectionId by remember(checklist.id) { mutableStateOf<String?>(null) }
  var fullScreenProofItem by remember(checklist.id) { mutableStateOf<ChecklistItem?>(null) }
  var pendingPhotoTargetItemId by remember(checklist.id) { mutableStateOf<String?>(null) }
  val collapsedSections = remember(checklist.id) { mutableStateMapOf<String, Boolean>() }
  val expandedSubItems = remember(checklist.id) { mutableStateMapOf<String, Boolean>() }
  var inlineDraftBySection by remember(checklist.id) { mutableStateOf<Map<String, String>>(emptyMap()) }

  val hasCachedWallPoster = remember(checklist.id, checklist.updatedAtMillis) {
    com.example.familyos.domain.ChecklistPosterMediaPipeline.hasGeneratedPoster(
      context = context,
      checklistId = checklist.id,
      checklistTitle = checklist.title
    )
  }

  val proofPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    val targetId = pendingPhotoTargetItemId
    if (uri != null && targetId != null) {
      val savedUri = FoodPhotoProvider.copyPickerUriToInternalStorage(context, uri, "checklist_proof")
      if (savedUri.isNotBlank()) {
        onAttachPhotoProof(targetId, savedUri)
      }
    }
    pendingPhotoTargetItemId = null
  }

  val ringColor = if (checklist.isAllComplete) mood.sageAccent else MaterialTheme.colorScheme.primary

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("checklist_runner_pane"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 1. Runner Hero Header Card
    item(key = "runner_header") {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            if (showBackButton) {
              IconButton(
                onClick = onBack,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("btn_runner_back")
              ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Checklists")
              }
            }
            ChecklistProgressRing(
              progress = checklist.progressFraction,
              size = 58.dp,
              strokeWidth = 6.dp,
              accentColor = ringColor,
              centerLabel = "${checklist.completedItemCount}/${checklist.totalItemCount}"
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = checklist.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
              if (checklist.description.isNotBlank()) {
                Text(
                  text = checklist.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            StatusBadgePill(
              text = checklist.category.shortLabel,
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
            if (checklist.recurrence.name != "ONE_TIME") {
              StatusBadgePill(
                text = checklist.recurrence.displayName,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
              )
            }
            if (checklist.privateItem) {
              StatusBadgePill(
                text = "Private",
                icon = Icons.Default.Lock,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
              )
            }
            if (checklist.gamificationEnabled) {
              StatusBadgePill(
                text = "${checklist.streakCount}d streak • +${checklist.pointsReward} pts",
                icon = Icons.Default.LocalFireDepartment,
                containerColor = mood.choresAccent.copy(alpha = 0.18f),
                contentColor = MaterialTheme.colorScheme.onSurface
              )
            }
            linkedGoalReferences.take(3).forEach { ref ->
              StatusBadgePill(
                text = "↗ ${ref.targetType.label}: ${ref.targetTitle}",
                icon = Icons.Default.Flag,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onOpenLinkedGoalReference?.let { cb -> { cb(ref) } }
              )
            }
          }

          // Quick Utility Action Bar
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            if (onOpenWallPosterStudio != null) {
              Button(
                onClick = onOpenWallPosterStudio,
                modifier = Modifier
                  .heightIn(min = 44.dp)
                  .testTag("btn_runner_wall_poster"),
                colors = ButtonDefaults.buttonColors(
                  containerColor = mood.sageAccent,
                  contentColor = androidx.compose.ui.graphics.Color.White
                )
              ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (hasCachedWallPoster) "View Wall Poster" else "AI Wall Poster")
              }
            }
            if (linkedGoalReferences.isNotEmpty() && onOpenLinkedGoalReference != null) {
              val primaryRef = linkedGoalReferences.first()
              OutlinedButton(
                onClick = { onOpenLinkedGoalReference(primaryRef) },
                modifier = Modifier
                  .heightIn(min = 44.dp)
                  .testTag("btn_runner_open_goals_hub")
              ) {
                Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Open in Goals Hub")
              }
            }
            OutlinedButton(
              onClick = onEditChecklist,
              modifier = Modifier.heightIn(min = 44.dp).testTag("btn_runner_edit")
            ) {
              Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Edit")
            }
            OutlinedButton(
              onClick = onPrintChecklist,
              modifier = Modifier.heightIn(min = 44.dp).testTag("btn_runner_print")
            ) {
              Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Print Sheet")
            }
            OutlinedButton(
              onClick = onResetChecklist,
              enabled = checklist.hasAnyChecked,
              modifier = Modifier.heightIn(min = 44.dp).testTag("btn_runner_reset")
            ) {
              Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Reset")
            }
            OutlinedButton(
              onClick = onSaveAsTemplate,
              modifier = Modifier.heightIn(min = 44.dp).testTag("btn_runner_save_template")
            ) {
              Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Template")
            }
            if (onPromoteToProject != null) {
              OutlinedButton(
                onClick = onPromoteToProject,
                modifier = Modifier.heightIn(min = 44.dp).testTag("btn_runner_promote_project")
              ) {
                Icon(Icons.Default.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("To Project")
              }
            }
            IconButton(
              onClick = onTogglePin,
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Icon(
                imageVector = Icons.Default.PushPin,
                contentDescription = if (checklist.pinned) "Unpin checklist" else "Pin checklist",
                tint = if (checklist.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    }

    // Undo Reset Banner
    if (undoResetAvailable) {
      item(key = "undo_reset_banner") {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.secondaryContainer
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Checklist reset & archived to History.",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.weight(1f)
            )
            OutlinedButton(
              onClick = onUndoReset,
              modifier = Modifier.heightIn(min = 40.dp).testTag("btn_undo_checklist_reset")
            ) {
              Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(Modifier.width(4.dp))
              Text("Undo")
            }
          }
        }
      }
    }

    // Approval & Completion Status Banner
    if (checklist.requiresApproval || checklist.isAllComplete) {
      item(key = "approval_banner") {
        ChecklistCompletionAndApprovalBanner(
          checklist = checklist,
          isParentOrAdmin = isParentOrAdmin,
          sageAccent = mood.sageAccent,
          choresAccent = mood.choresAccent,
          onSubmitForApproval = onSubmitForApproval,
          onApproveChecklist = onApproveChecklist,
          onRequestRevision = onRequestRevision
        )
      }
    }

    // 2. Grouped Sections & Interactive Items
    val groupedSections = checklist.sections.ifEmpty {
      listOf(com.example.familyos.model.ChecklistSection(id = "sec_default", title = "Checklist Items"))
    }

    groupedSections.forEach { section ->
      val secItems = checklist.items.filter { it.sectionId == section.id }
      val isCollapsed = collapsedSections[section.id] ?: section.collapsed
      val doneInSection = secItems.count { it.checked }

      item(key = "section_${section.id}") {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 1.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { collapsedSections[section.id] = !isCollapsed }
                .padding(horizontal = 4.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
              ) {
                Icon(
                  imageVector = if (isCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                  contentDescription = if (isCollapsed) "Expand section" else "Collapse section",
                  tint = MaterialTheme.colorScheme.primary
                )
                Text(
                  text = section.title,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.ExtraBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              StatusBadgePill(
                text = "$doneInSection/${secItems.size}",
                containerColor = if (secItems.isNotEmpty() && doneInSection == secItems.size) {
                  mood.sageAccent.copy(alpha = 0.2f)
                } else {
                  MaterialTheme.colorScheme.surfaceVariant
                },
                contentColor = MaterialTheme.colorScheme.onSurface
              )
            }

            AnimatedVisibility(visible = !isCollapsed) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                secItems.forEach { item ->
                  val subExpanded = expandedSubItems[item.id] ?: item.hasSubItems
                  ChecklistRunnerItemRow(
                    item = item,
                    subExpanded = subExpanded,
                    sageAccent = mood.sageAccent,
                    onToggleChecked = { onToggleItem(item.id) },
                    onToggleSubExpanded = { expandedSubItems[item.id] = !subExpanded },
                    onToggleSubItem = { subId -> onToggleSubItem(item.id, subId) },
                    onPickPhotoProof = {
                      pendingPhotoTargetItemId = item.id
                      proofPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                      )
                    },
                    onViewPhotoProof = { fullScreenProofItem = item },
                    onEditItem = { editingItem = item }
                  )
                }

                // Inline Quick-Add Row
                val draftText = inlineDraftBySection[section.id].orEmpty()
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  OutlinedTextField(
                    value = draftText,
                    onValueChange = { value ->
                      inlineDraftBySection = inlineDraftBySection + (section.id to value)
                    },
                    placeholder = { Text("Quick add to ${section.title}...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                  )
                  IconButton(
                    onClick = {
                      val clean = draftText.trim()
                      if (clean.isNotBlank()) {
                        onQuickAddItem(section.id, clean)
                        inlineDraftBySection = inlineDraftBySection - section.id
                      } else {
                        addingToSectionId = section.id
                      }
                    },
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.primaryContainer)
                  ) {
                    Icon(
                      imageVector = Icons.Default.Add,
                      contentDescription = "Add item to ${section.title}",
                      tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    item(key = "runner_bottom_spacer") {
      Spacer(modifier = Modifier.height(72.dp))
    }
  }

  // Edit or Detailed Add Item Safe-Area Dialog
  val activeEditItem = editingItem
  val activeAddSecId = addingToSectionId
  if (activeEditItem != null || activeAddSecId != null) {
    ChecklistItemEditorDialog(
      existing = activeEditItem,
      sections = checklist.sections,
      defaultSectionId = activeAddSecId ?: activeEditItem?.sectionId ?: "sec_default",
      familyMembers = familyMembers,
      onDismiss = {
        editingItem = null
        addingToSectionId = null
      },
      onSave = { savedItem ->
        onSaveEditedItem(savedItem)
        editingItem = null
        addingToSectionId = null
      },
      onDelete = activeEditItem?.let { item ->
        { id ->
          onDeleteItem(id)
          editingItem = null
        }
      }
    )
  }

  // Safe-Area Full-Screen Photo Proof Viewer
  fullScreenProofItem?.let { proofItem ->
    val resolvedModel: Any = if (proofItem.photoProofUri.startsWith("file://")) {
      val path = android.net.Uri.parse(proofItem.photoProofUri).path
      if (!path.isNullOrBlank()) File(path) else proofItem.photoProofUri
    } else {
      proofItem.photoProofUri
    }
    FullScreenImageViewerDialog(
      title = proofItem.title,
      categoryLabel = "Checklist Photo Proof",
      quantityText = if (proofItem.checked) "Checked Off" else "In Progress",
      locationLabel = checklist.title,
      subtitleText = proofItem.notes,
      itemImageModel = resolvedModel,
      shelfImageModel = null,
      onUpdateItemPhotoUri = { newUri ->
        onAttachPhotoProof(proofItem.id, newUri)
        fullScreenProofItem = proofItem.copy(photoProofUri = newUri)
      },
      onDismiss = { fullScreenProofItem = null }
    )
  }
}

@Composable
private fun ChecklistCompletionAndApprovalBanner(
  checklist: HouseholdChecklist,
  isParentOrAdmin: Boolean,
  sageAccent: Color,
  choresAccent: Color,
  onSubmitForApproval: () -> Unit,
  onApproveChecklist: (String) -> Unit,
  onRequestRevision: (String) -> Unit
) {
  when {
    checklist.approvalStatus == ChecklistApprovalStatus.AWAITING_APPROVAL -> {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = choresAccent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, choresAccent.copy(alpha = 0.5f))
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = "Awaiting Parent / Caregiver Sign-Off",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold
          )
          Text(
            text = "All items are checked. A household parent or admin can review photo proofs and approve.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          if (isParentOrAdmin) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              OutlinedButton(
                onClick = { onRequestRevision("Please finish missed details and resubmit.") },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_checklist_request_redo")
              ) {
                Text("Request Redo", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              Button(
                onClick = { onApproveChecklist("Approved! Great job.") },
                modifier = Modifier.weight(1.2f).heightIn(min = 48.dp).testTag("btn_checklist_approve"),
                colors = ButtonDefaults.buttonColors(containerColor = sageAccent)
              ) {
                Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                  text = if (checklist.gamificationEnabled) "Approve (+${checklist.pointsReward})" else "Approve",
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
        }
      }
    }

    checklist.approvalStatus == ChecklistApprovalStatus.NEEDS_REVISION -> {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = "Revision Requested by ${checklist.approvedByName.ifBlank { "Parent" }}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onErrorContainer
          )
          if (checklist.approvalNote.isNotBlank()) {
            Text(
              text = checklist.approvalNote,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer
            )
          }
          if (checklist.isAllComplete) {
            Button(
              onClick = onSubmitForApproval,
              modifier = Modifier.heightIn(min = 48.dp)
            ) {
              Text("Resubmit for Sign-Off")
            }
          }
        }
      }
    }

    checklist.isAllComplete -> {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = sageAccent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, sageAccent.copy(alpha = 0.5f))
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = sageAccent,
            modifier = Modifier.size(28.dp)
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (checklist.approvedByName.isNotBlank()) {
                "Signed Off by ${checklist.approvedByName}"
              } else {
                "Checklist Complete!"
              },
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.ExtraBold
            )
            Text(
              text = if (checklist.gamificationEnabled) {
                "Streak: ${checklist.streakCount} • Logged in History"
              } else {
                "Logged in Completion History • Tap Reset anytime to re-run"
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChecklistRunnerItemRow(
  item: ChecklistItem,
  subExpanded: Boolean,
  sageAccent: Color,
  onToggleChecked: () -> Unit,
  onToggleSubExpanded: () -> Unit,
  onToggleSubItem: (String) -> Unit,
  onPickPhotoProof: () -> Unit,
  onViewPhotoProof: () -> Unit,
  onEditItem: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (item.checked) {
      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    } else {
      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
    },
    border = BorderStroke(
      width = 1.dp,
      color = if (item.checked) sageAccent.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onToggleChecked,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("chk_toggle_${item.id}")
        ) {
          Icon(
            imageVector = if (item.checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = if (item.checked) "Uncheck ${item.title}" else "Check ${item.title}",
            tint = if (item.checked) sageAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
          )
        }

        Column(
          modifier = Modifier
            .weight(1f)
            .clickable { onToggleChecked() }
            .padding(vertical = 4.dp)
        ) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (item.checked) FontWeight.Normal else FontWeight.SemiBold,
            textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
            color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
          )
          if (item.notes.isNotBlank()) {
            Text(
              text = item.notes,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }

          FlowRow(
            modifier = Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            if (item.assignedMemberName.isNotBlank()) {
              StatusBadgePill(
                text = item.assignedMemberName,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
              )
            }
            if (item.dueTime.isNotBlank()) {
              StatusBadgePill(
                text = item.dueTime,
                icon = Icons.Default.Schedule,
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
              )
            }
            if (item.hasSubItems) {
              StatusBadgePill(
                text = "${item.completedSubItemCount}/${item.subItems.size} sub-items",
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = onToggleSubExpanded
              )
            }
            if (item.requirePhotoProof || item.photoProofUri.isNotBlank()) {
              StatusBadgePill(
                text = if (item.photoProofUri.isNotBlank()) "Photo Added" else "Add Photo Proof",
                icon = Icons.Default.PhotoCamera,
                containerColor = if (item.photoProofUri.isNotBlank()) {
                  sageAccent.copy(alpha = 0.2f)
                } else {
                  MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f)
                },
                contentColor = if (item.photoProofUri.isNotBlank()) {
                  MaterialTheme.colorScheme.onSurface
                } else {
                  MaterialTheme.colorScheme.onErrorContainer
                },
                onClick = if (item.photoProofUri.isNotBlank()) onViewPhotoProof else onPickPhotoProof
              )
            }
            if (item.checked && item.checkedByMemberName.isNotBlank()) {
              StatusBadgePill(
                text = "By ${item.checkedByMemberName}",
                containerColor = sageAccent.copy(alpha = 0.14f),
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        if (item.photoProofUri.isNotBlank()) {
          val proofModel = remember(item.photoProofUri) {
            if (item.photoProofUri.startsWith("file://")) {
              val path = android.net.Uri.parse(item.photoProofUri).path
              val file = if (!path.isNullOrBlank()) File(path) else null
              if (file != null && file.exists()) file else null
            } else {
              item.photoProofUri
            }
          }
          var thumbFailed by remember(item.photoProofUri) { mutableStateOf(proofModel == null) }
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .clickable { onViewPhotoProof() },
            contentAlignment = Alignment.Center
          ) {
            if (proofModel != null && !thumbFailed) {
              AsyncImage(
                model = proofModel,
                contentDescription = "Photo proof thumbnail for ${item.title}",
                contentScale = ContentScale.Crop,
                onError = { thumbFailed = true },
                modifier = Modifier.fillMaxSize()
              )
            } else {
              Icon(
                imageVector = Icons.Default.PhotoCamera,
                contentDescription = "View or replace photo proof for ${item.title}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        } else {
          IconButton(
            onClick = onPickPhotoProof,
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Icon(
              imageVector = Icons.Default.PhotoCamera,
              contentDescription = "Attach photo proof",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp)
            )
          }
        }

        IconButton(
          onClick = onEditItem,
          modifier = Modifier.minimumInteractiveComponentSize()
        ) {
          Icon(
            imageVector = Icons.Default.Edit,
            contentDescription = "Edit ${item.title}",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
          )
        }
      }

      // Nested Sub-Items
      if (item.hasSubItems) {
        AnimatedVisibility(visible = subExpanded) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 36.dp, end = 8.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            item.subItems.forEach { sub ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .clickable { onToggleSubItem(sub.id) }
                  .padding(vertical = 6.dp, horizontal = 4.dp)
                  .testTag("chk_sub_toggle_${sub.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = if (sub.checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                  contentDescription = null,
                  tint = if (sub.checked) sageAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp)
                )
                Text(
                  text = sub.title,
                  style = MaterialTheme.typography.bodySmall,
                  textDecoration = if (sub.checked) TextDecoration.LineThrough else TextDecoration.None,
                  color = if (sub.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun StatusBadgePill(
  text: String,
  containerColor: Color,
  contentColor: Color,
  icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
  onClick: (() -> Unit)? = null
) {
  val baseMod = Modifier
    .clip(RoundedCornerShape(10.dp))
    .background(containerColor)
    .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    .padding(horizontal = 8.dp, vertical = 4.dp)

  Row(
    modifier = baseMod,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(12.dp)
      )
    }
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = contentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}
