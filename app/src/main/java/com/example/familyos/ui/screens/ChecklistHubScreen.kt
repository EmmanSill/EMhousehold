package com.example.familyos.ui.screens

import com.example.familyos.ui.*
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familyos.domain.ChecklistEngine
import com.example.familyos.domain.GoalProjectEngine
import com.example.familyos.model.ChecklistAiUiState
import com.example.familyos.model.ChecklistApprovalStatus
import com.example.familyos.model.ChecklistItem
import com.example.familyos.model.ChecklistLinkReference
import com.example.familyos.model.ChecklistRunLog
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GoalProject
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdGoal
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.UnifiedSpaceChecklistCard
import com.example.familyos.model.UnifiedSpaceChecklistSource
import com.example.familyos.ui.MainViewModel
import com.example.ui.theme.LocalAppMoodTheme
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.resolveMoodPaletteSpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ChecklistFilterMode(val label: String) {
  ALL("All"),
  MINE("Mine"),
  SHARED("Shared"),
  PRIVATE("Private"),
  NEEDS_APPROVAL("Sign-Off")
}

@Composable
fun ChecklistHubScreenHost(
  viewModel: MainViewModel,
  familyMembers: List<FamilyMember>,
  activeMember: FamilyMember?,
  activeUserUid: String,
  isParentOrAdmin: Boolean,
  onBack: () -> Unit
) {
  val checklists by viewModel.checklists.collectAsStateWithLifecycle()
  val checklistRuns by viewModel.checklistRuns.collectAsStateWithLifecycle()
  val unifiedSpaceChecklists by viewModel.unifiedSpaceChecklists.collectAsStateWithLifecycle()
  val checklistAiState by viewModel.checklistAiState.collectAsStateWithLifecycle()
  val checklistPosterState by viewModel.checklistPosterUiState.collectAsStateWithLifecycle()
  val newlySavedChecklistForPoster by viewModel.newlySavedChecklistForPosterPrompt.collectAsStateWithLifecycle()
  val undoResetChecklistId by viewModel.undoResetChecklistId.collectAsStateWithLifecycle()
  val householdGoals by viewModel.householdGoals.collectAsStateWithLifecycle()
  val goalProjects by viewModel.goalProjects.collectAsStateWithLifecycle()
  val projectTasks by viewModel.projectTasks.collectAsStateWithLifecycle()
  val householdName by viewModel.householdName.collectAsStateWithLifecycle()
  val appBranding by viewModel.appBranding.collectAsStateWithLifecycle()
  val deepLinkSelectedChecklistId by viewModel.checklistDeepLinkSelectedId.collectAsStateWithLifecycle()
  val context = androidx.compose.ui.platform.LocalContext.current

  ChecklistHubScreen(
    checklists = checklists,
    checklistRuns = checklistRuns,
    unifiedSpaceCards = unifiedSpaceChecklists,
    familyMembers = familyMembers,
    activeMember = activeMember,
    activeUserUid = activeUserUid,
    isParentOrAdmin = isParentOrAdmin,
    aiState = checklistAiState,
    posterState = checklistPosterState,
    newlySavedChecklistForPosterPrompt = newlySavedChecklistForPoster,
    householdName = householdName.ifBlank { "FamilyOS Home" },
    appBranding = appBranding,
    undoResetChecklistId = undoResetChecklistId,
    onBack = onBack,
    onSaveChecklist = { viewModel.saveChecklist(it) },
    onDeleteChecklist = { viewModel.deleteChecklist(it) },
    onToggleChecklistItem = { cid, iid -> viewModel.toggleChecklistItem(cid, iid) },
    onToggleChecklistSubItem = { cid, iid, sid -> viewModel.toggleChecklistSubItem(cid, iid, sid) },
    onQuickAddItem = { cid, secId, title -> viewModel.quickAddChecklistItem(cid, secId, title) },
    onAttachPhotoProof = { cid, iid, uri -> viewModel.attachChecklistPhotoProof(cid, iid, uri) },
    onSaveEditedItem = { cid, item -> viewModel.saveEditedChecklistItem(cid, item) },
    onDeleteItem = { cid, iid -> viewModel.deleteChecklistItem(cid, iid) },
    onResetChecklist = { viewModel.resetChecklist(it) },
    onUndoReset = { viewModel.undoChecklistReset(it) },
    onSaveAsTemplate = { viewModel.saveChecklistAsTemplate(it) },
    onLaunchTemplate = { viewModel.launchChecklistTemplate(it) },
    onTogglePin = { viewModel.toggleChecklistPin(it) },
    onSubmitForApproval = { viewModel.submitChecklistForApproval(it) },
    onApproveChecklist = { cid, note -> viewModel.approveChecklist(cid, note) },
    onRequestRevision = { cid, note -> viewModel.requestChecklistRevision(cid, note) },
    onToggleUnifiedSpaceStep = { card, stepId -> viewModel.toggleUnifiedSpaceChecklistStep(card, stepId) },
    onGenerateWithAi = { prompt, uri, priv -> viewModel.generateChecklistWithAi(prompt, uri, priv) },
    onAcceptAiDraft = { draft, saveTpl -> viewModel.acceptAiChecklistDraft(draft, saveTpl) },
    onResetAiState = { viewModel.resetChecklistAiState() },
    onOpenPrintChecklists = { focusedId -> viewModel.openQuickPrintForChecklists(focusedId) },
    onOpenPosterStudio = { checklist, autoGen ->
      viewModel.openChecklistPosterStudio(checklist, autoGen)
    },
    onGenerateWallPoster = { checklist -> viewModel.generateChecklistWallPoster(checklist) },
    onDismissPosterAutoPrompt = { viewModel.dismissChecklistPosterAutoPrompt() },
    onPrintWallPoster = { checklist, opts ->
      viewModel.printChecklistWallPoster(context, checklist, opts)
    },
    onShareWallPosterPdf = { checklist, opts ->
      viewModel.shareChecklistWallPosterPdf(context, checklist, opts)
    },
    householdGoals = householdGoals,
    goalProjects = goalProjects,
    projectTasks = projectTasks,
    onPromoteChecklistToProject = { checklist, targetGoalId ->
      viewModel.promoteChecklistToProject(checklist, targetGoalId)
    },
    deepLinkSelectedChecklistId = deepLinkSelectedChecklistId,
    onConsumeDeepLinkChecklistId = { viewModel.consumeChecklistDeepLinkSelectedId() },
    onOpenLinkedGoalReference = { ref -> viewModel.openLinkedGoalOrProjectFromChecklist(ref) },
    onOpenEmergencyHub = { viewModel.openSubScreen(SubScreen.EMERGENCY_READINESS) }
  )
}

@Composable
fun ChecklistHubScreen(
  checklists: List<HouseholdChecklist>,
  checklistRuns: List<ChecklistRunLog>,
  unifiedSpaceCards: List<UnifiedSpaceChecklistCard>,
  familyMembers: List<FamilyMember>,
  activeMember: FamilyMember?,
  activeUserUid: String,
  isParentOrAdmin: Boolean,
  aiState: ChecklistAiUiState,
  undoResetChecklistId: String?,
  onBack: () -> Unit,
  onSaveChecklist: (HouseholdChecklist) -> Unit,
  onDeleteChecklist: (String) -> Unit,
  onToggleChecklistItem: (checklistId: String, itemId: String) -> Unit,
  onToggleChecklistSubItem: (checklistId: String, itemId: String, subItemId: String) -> Unit,
  onQuickAddItem: (checklistId: String, sectionId: String, title: String) -> Unit,
  onAttachPhotoProof: (checklistId: String, itemId: String, savedUri: String) -> Unit,
  onSaveEditedItem: (checklistId: String, item: ChecklistItem) -> Unit,
  onDeleteItem: (checklistId: String, itemId: String) -> Unit,
  onResetChecklist: (String) -> Unit,
  onUndoReset: (String) -> Unit,
  onSaveAsTemplate: (HouseholdChecklist) -> Unit,
  onLaunchTemplate: (HouseholdChecklist) -> Unit,
  onTogglePin: (HouseholdChecklist) -> Unit,
  onSubmitForApproval: (String) -> Unit,
  onApproveChecklist: (checklistId: String, note: String) -> Unit,
  onRequestRevision: (checklistId: String, note: String) -> Unit,
  onToggleUnifiedSpaceStep: (UnifiedSpaceChecklistCard, stepId: String) -> Unit,
  onGenerateWithAi: (prompt: String, photoUri: Uri?, privateItem: Boolean) -> Unit,
  onAcceptAiDraft: (HouseholdChecklist, saveAsTemplate: Boolean) -> Unit,
  onResetAiState: () -> Unit,
  onOpenPrintChecklists: (String?) -> Unit,
  posterState: com.example.familyos.model.ChecklistPosterUiState = com.example.familyos.model.ChecklistPosterUiState.Idle,
  newlySavedChecklistForPosterPrompt: HouseholdChecklist? = null,
  householdName: String = "FamilyOS Home",
  appBranding: com.example.familyos.model.AppBrandingConfig = com.example.familyos.model.AppBrandingConfig(),
  onOpenPosterStudio: (HouseholdChecklist, Boolean) -> Unit = { _, _ -> },
  onGenerateWallPoster: (HouseholdChecklist) -> Unit = {},
  onDismissPosterAutoPrompt: () -> Unit = {},
  onPrintWallPoster: (HouseholdChecklist, com.example.familyos.model.ChecklistPosterOptions) -> Unit = { _, _ -> },
  onShareWallPosterPdf: (HouseholdChecklist, com.example.familyos.model.ChecklistPosterOptions) -> Unit = { _, _ -> },
  householdGoals: List<HouseholdGoal> = emptyList(),
  goalProjects: List<GoalProject> = emptyList(),
  projectTasks: List<ProjectTask> = emptyList(),
  onPromoteChecklistToProject: ((HouseholdChecklist, String) -> Unit)? = null,
  deepLinkSelectedChecklistId: String? = null,
  onConsumeDeepLinkChecklistId: () -> Unit = {},
  onOpenLinkedGoalReference: ((ChecklistLinkReference) -> Unit)? = null,
  onOpenEmergencyHub: (() -> Unit)? = null
) {
  var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0: Active, 1: All Spaces, 2: Templates, 3: History
  var filterMode by rememberSaveable { mutableStateOf(ChecklistFilterMode.ALL) }
  var spaceFilter by rememberSaveable { mutableStateOf<UnifiedSpaceChecklistSource?>(null) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedChecklistId by rememberSaveable { mutableStateOf<String?>(null) }

  androidx.compose.runtime.LaunchedEffect(deepLinkSelectedChecklistId) {
    if (!deepLinkSelectedChecklistId.isNullOrBlank()) {
      selectedTab = 0
      filterMode = ChecklistFilterMode.ALL
      searchQuery = ""
      selectedChecklistId = deepLinkSelectedChecklistId
      onConsumeDeepLinkChecklistId()
    }
  }

  var showEditorDialog by remember { mutableStateOf(false) }
  var editingChecklist by remember { mutableStateOf<HouseholdChecklist?>(null) }
  var showAiDialog by remember { mutableStateOf(false) }
  var promotingChecklist by remember { mutableStateOf<HouseholdChecklist?>(null) }
  var activePosterChecklistId by rememberSaveable { mutableStateOf<String?>(null) }

  val visibleGoalsForPromotion = remember(householdGoals, activeUserUid, activeMember?.id) {
    householdGoals.filter { !it.archived && it.isVisibleTo(activeUserUid, activeMember?.id) }
  }
  val linkedReferencesByChecklistId = remember(checklists, householdGoals, goalProjects, projectTasks, activeUserUid, activeMember?.id) {
    val visGoals = householdGoals.filter { !it.archived && it.isVisibleTo(activeUserUid, activeMember?.id) }
    val visProjs = goalProjects.filter { it.isVisibleTo(activeUserUid, activeMember?.id) }
    val visTasks = projectTasks.filter { it.isVisibleTo(activeUserUid, activeMember?.id) }
    checklists.associate { list ->
      list.id to GoalProjectEngine.buildChecklistLinkReferences(list.id, visGoals, visProjs, visTasks)
    }
  }

  val visibleLists = remember(checklists, activeUserUid, activeMember?.id) {
    checklists.filter { !it.archived && it.isVisibleTo(activeUserUid, activeMember?.id) }
  }
  val activeLists = remember(visibleLists) {
    visibleLists.filter { !it.isTemplate }
      .sortedWith(compareByDescending<HouseholdChecklist> { it.pinned }.thenByDescending { it.updatedAtMillis })
  }
  val customTemplates = remember(visibleLists) {
    visibleLists.filter { it.isTemplate }
  }
  val builtInTemplates = remember { ChecklistEngine.builtInTemplates() }

  val visibleRuns = remember(checklistRuns, activeUserUid) {
    checklistRuns.filter { !it.privateItem || it.ownerUid.isBlank() || it.ownerUid == activeUserUid }
  }

  val filteredActiveLists = remember(activeLists, filterMode, searchQuery, activeMember?.id) {
    val q = searchQuery.trim().lowercase(Locale.US)
    activeLists.filter { list ->
      val matchesFilter = when (filterMode) {
        ChecklistFilterMode.ALL -> true
        ChecklistFilterMode.MINE -> list.ownerMemberId == activeMember?.id ||
          list.items.any { it.assignedMemberId == activeMember?.id }
        ChecklistFilterMode.SHARED -> !list.privateItem
        ChecklistFilterMode.PRIVATE -> list.privateItem
        ChecklistFilterMode.NEEDS_APPROVAL -> list.approvalStatus == ChecklistApprovalStatus.AWAITING_APPROVAL
      }
      val matchesQuery = q.isBlank() ||
        list.title.lowercase(Locale.US).contains(q) ||
        list.description.lowercase(Locale.US).contains(q) ||
        list.items.any { it.title.lowercase(Locale.US).contains(q) }
      matchesFilter && matchesQuery
    }
  }

  val selectedChecklist = remember(selectedChecklistId, activeLists) {
    activeLists.firstOrNull { it.id == selectedChecklistId }
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .testTag("checklist_hub_screen")
  ) {
    val isExpandedTwoPane = maxWidth >= 720.dp

    // Handle Android system back button cleanly
    BackHandler {
      if (!isExpandedTwoPane && selectedChecklist != null) {
        selectedChecklistId = null
      } else {
        onBack()
      }
    }

    if (isExpandedTwoPane) {
      val detailTarget = selectedChecklist ?: filteredActiveLists.firstOrNull()
      Row(modifier = Modifier.fillMaxSize()) {
        ChecklistHubListPane(
          selectedTab = selectedTab,
          onSelectTab = { selectedTab = it },
          filterMode = filterMode,
          onSelectFilter = { filterMode = it },
          spaceFilter = spaceFilter,
          onSelectSpaceFilter = { spaceFilter = it },
          searchQuery = searchQuery,
          onSearchQueryChange = { searchQuery = it },
          activeLists = activeLists,
          filteredActiveLists = filteredActiveLists,
          unifiedSpaceCards = unifiedSpaceCards,
          customTemplates = customTemplates,
          builtInTemplates = builtInTemplates,
          runs = visibleRuns,
          selectedChecklistId = detailTarget?.id,
          isParentOrAdmin = isParentOrAdmin,
          onBack = onBack,
          onOpenChecklist = { selectedChecklistId = it.id },
          onNewChecklist = {
            editingChecklist = null
            showEditorDialog = true
          },
          onOpenAiBuilder = { showAiDialog = true },
          onOpenPrint = { onOpenPrintChecklists(detailTarget?.id) },
          onToggleChecklistItem = onToggleChecklistItem,
          onToggleUnifiedSpaceStep = onToggleUnifiedSpaceStep,
          onLaunchTemplate = { tpl ->
            onLaunchTemplate(tpl)
            selectedTab = 0
          },
          onDeleteTemplate = onDeleteChecklist,
          onApproveChecklist = onApproveChecklist,
          onRequestRevision = onRequestRevision,
          onReRunFromHistory = { listId ->
            val target = activeLists.firstOrNull { it.id == listId }
            if (target != null) {
              onResetChecklist(target.id)
              selectedChecklistId = target.id
              selectedTab = 0
            }
          },
          newlySavedChecklistForPosterPrompt = newlySavedChecklistForPosterPrompt,
          onOpenWallPosterForChecklist = { list, autoGen ->
            onOpenPosterStudio(list, autoGen)
            activePosterChecklistId = list.id
          },
          onDismissPosterAutoPrompt = onDismissPosterAutoPrompt,
          linkedReferencesByChecklistId = linkedReferencesByChecklistId,
          onOpenLinkedGoalReference = onOpenLinkedGoalReference,
          onOpenEmergencyHub = onOpenEmergencyHub,
          modifier = Modifier
            .weight(0.46f)
            .fillMaxHeight()
        )
        Box(
          modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        )
        Box(
          modifier = Modifier
            .weight(0.54f)
            .fillMaxHeight()
        ) {
          if (detailTarget != null) {
            ChecklistRunnerPane(
              checklist = detailTarget,
              familyMembers = familyMembers,
              isParentOrAdmin = isParentOrAdmin,
              showBackButton = false,
              undoResetAvailable = undoResetChecklistId == detailTarget.id,
              onBack = { selectedChecklistId = null },
              onToggleItem = { itemId -> onToggleChecklistItem(detailTarget.id, itemId) },
              onToggleSubItem = { itemId, subId -> onToggleChecklistSubItem(detailTarget.id, itemId, subId) },
              onQuickAddItem = { secId, title -> onQuickAddItem(detailTarget.id, secId, title) },
              onAttachPhotoProof = { itemId, uri -> onAttachPhotoProof(detailTarget.id, itemId, uri) },
              onSaveEditedItem = { item -> onSaveEditedItem(detailTarget.id, item) },
              onDeleteItem = { itemId -> onDeleteItem(detailTarget.id, itemId) },
              onResetChecklist = { onResetChecklist(detailTarget.id) },
              onUndoReset = { onUndoReset(detailTarget.id) },
              onSaveAsTemplate = { onSaveAsTemplate(detailTarget) },
              onTogglePin = { onTogglePin(detailTarget) },
              onEditChecklist = {
                editingChecklist = detailTarget
                showEditorDialog = true
              },
              onPrintChecklist = { onOpenPrintChecklists(detailTarget.id) },
              onSubmitForApproval = { onSubmitForApproval(detailTarget.id) },
              onApproveChecklist = { note -> onApproveChecklist(detailTarget.id, note) },
              onRequestRevision = { note -> onRequestRevision(detailTarget.id, note) },
              linkedGoalReferences = linkedReferencesByChecklistId[detailTarget.id].orEmpty(),
              onOpenLinkedGoalReference = onOpenLinkedGoalReference,
              onPromoteToProject = onPromoteChecklistToProject?.let {
                { promotingChecklist = detailTarget }
              },
              onOpenWallPosterStudio = {
                onOpenPosterStudio(detailTarget, false)
                activePosterChecklistId = detailTarget.id
              }
            )
          } else {
            EmptyDetailPane(
              onNewChecklist = {
                editingChecklist = null
                showEditorDialog = true
              },
              onOpenAiBuilder = { showAiDialog = true }
            )
          }
        }
      }
    } else if (selectedChecklist != null) {
      Column(modifier = Modifier.fillMaxSize()) {
        if (newlySavedChecklistForPosterPrompt != null &&
          newlySavedChecklistForPosterPrompt.id == selectedChecklist.id
        ) {
          NewlySavedChecklistPosterOfferBanner(
            checklist = selectedChecklist,
            onGenerateWallPoster = { list ->
              onOpenPosterStudio(list, true)
              activePosterChecklistId = list.id
            },
            onDismiss = onDismissPosterAutoPrompt,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
          )
        }
        ChecklistRunnerPane(
          checklist = selectedChecklist,
          familyMembers = familyMembers,
          isParentOrAdmin = isParentOrAdmin,
          showBackButton = true,
          undoResetAvailable = undoResetChecklistId == selectedChecklist.id,
          onBack = { selectedChecklistId = null },
          onToggleItem = { itemId -> onToggleChecklistItem(selectedChecklist.id, itemId) },
          onToggleSubItem = { itemId, subId -> onToggleChecklistSubItem(selectedChecklist.id, itemId, subId) },
          onQuickAddItem = { secId, title -> onQuickAddItem(selectedChecklist.id, secId, title) },
          onAttachPhotoProof = { itemId, uri -> onAttachPhotoProof(selectedChecklist.id, itemId, uri) },
          onSaveEditedItem = { item -> onSaveEditedItem(selectedChecklist.id, item) },
          onDeleteItem = { itemId -> onDeleteItem(selectedChecklist.id, itemId) },
          onResetChecklist = { onResetChecklist(selectedChecklist.id) },
          onUndoReset = { onUndoReset(selectedChecklist.id) },
          onSaveAsTemplate = { onSaveAsTemplate(selectedChecklist) },
          onTogglePin = { onTogglePin(selectedChecklist) },
          onEditChecklist = {
            editingChecklist = selectedChecklist
            showEditorDialog = true
          },
          onPrintChecklist = { onOpenPrintChecklists(selectedChecklist.id) },
          onSubmitForApproval = { onSubmitForApproval(selectedChecklist.id) },
          onApproveChecklist = { note -> onApproveChecklist(selectedChecklist.id, note) },
          onRequestRevision = { note -> onRequestRevision(selectedChecklist.id, note) },
          linkedGoalReferences = linkedReferencesByChecklistId[selectedChecklist.id].orEmpty(),
          onOpenLinkedGoalReference = onOpenLinkedGoalReference,
          onPromoteToProject = onPromoteChecklistToProject?.let {
            { promotingChecklist = selectedChecklist }
          },
          onOpenWallPosterStudio = {
            onOpenPosterStudio(selectedChecklist, false)
            activePosterChecklistId = selectedChecklist.id
          },
          modifier = Modifier.weight(1f)
        )
      }
    } else {
      ChecklistHubListPane(
        selectedTab = selectedTab,
        onSelectTab = { selectedTab = it },
        filterMode = filterMode,
        onSelectFilter = { filterMode = it },
        spaceFilter = spaceFilter,
        onSelectSpaceFilter = { spaceFilter = it },
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        activeLists = activeLists,
        filteredActiveLists = filteredActiveLists,
        unifiedSpaceCards = unifiedSpaceCards,
        customTemplates = customTemplates,
        builtInTemplates = builtInTemplates,
        runs = visibleRuns,
        selectedChecklistId = null,
        isParentOrAdmin = isParentOrAdmin,
        onBack = onBack,
        onOpenChecklist = { selectedChecklistId = it.id },
        onNewChecklist = {
          editingChecklist = null
          showEditorDialog = true
        },
        onOpenAiBuilder = { showAiDialog = true },
        onOpenPrint = { onOpenPrintChecklists(null) },
        onToggleChecklistItem = onToggleChecklistItem,
        onToggleUnifiedSpaceStep = onToggleUnifiedSpaceStep,
        onLaunchTemplate = { tpl ->
          onLaunchTemplate(tpl)
          selectedTab = 0
        },
        onDeleteTemplate = onDeleteChecklist,
        onApproveChecklist = onApproveChecklist,
        onRequestRevision = onRequestRevision,
        onReRunFromHistory = { listId ->
          val target = activeLists.firstOrNull { it.id == listId }
          if (target != null) {
            onResetChecklist(target.id)
            selectedChecklistId = target.id
            selectedTab = 0
          }
        },
        newlySavedChecklistForPosterPrompt = newlySavedChecklistForPosterPrompt,
        onOpenWallPosterForChecklist = { list, autoGen ->
          onOpenPosterStudio(list, autoGen)
          activePosterChecklistId = list.id
        },
        onDismissPosterAutoPrompt = onDismissPosterAutoPrompt,
        linkedReferencesByChecklistId = linkedReferencesByChecklistId,
        onOpenLinkedGoalReference = onOpenLinkedGoalReference,
        onOpenEmergencyHub = onOpenEmergencyHub,
        modifier = Modifier.fillMaxSize()
      )
    }
  }

  if (showEditorDialog) {
    ChecklistEditorDialog(
      existing = editingChecklist,
      familyMembers = familyMembers,
      activeMember = activeMember,
      activeUserUid = activeUserUid,
      onDismiss = {
        showEditorDialog = false
        editingChecklist = null
      },
      onSave = { saved ->
        onSaveChecklist(saved)
        if (!saved.isTemplate) selectedChecklistId = saved.id
        showEditorDialog = false
        editingChecklist = null
      },
      onDelete = editingChecklist?.let { target ->
        { id ->
          onDeleteChecklist(id)
          if (selectedChecklistId == id) selectedChecklistId = null
          showEditorDialog = false
          editingChecklist = null
        }
      }
    )
  }

  if (showAiDialog) {
    AiChecklistBuilderDialog(
      aiState = aiState,
      onDismiss = { showAiDialog = false },
      onGenerate = onGenerateWithAi,
      onAcceptDraft = { draft, asTemplate ->
        onAcceptAiDraft(draft, asTemplate)
        if (!asTemplate) {
          selectedTab = 0
          selectedChecklistId = draft.id
        } else {
          selectedTab = 2
        }
        showAiDialog = false
      },
      onResetAiState = onResetAiState
    )
  }

  promotingChecklist?.let { targetChecklist ->
    PromoteChecklistToProjectDialog(
      checklist = targetChecklist,
      goals = visibleGoalsForPromotion,
      onDismiss = { promotingChecklist = null },
      onConfirmPromote = { selectedGoalId ->
        onPromoteChecklistToProject?.invoke(targetChecklist, selectedGoalId)
        promotingChecklist = null
      }
    )
  }

  val activePosterChecklist = remember(activePosterChecklistId, visibleLists, newlySavedChecklistForPosterPrompt) {
    val id = activePosterChecklistId ?: return@remember null
    visibleLists.firstOrNull { it.id == id }
      ?: newlySavedChecklistForPosterPrompt?.takeIf { it.id == id }
  }
  if (activePosterChecklist != null) {
    ChecklistWallPosterStudioDialog(
      checklist = activePosterChecklist,
      posterState = posterState,
      householdName = householdName,
      appBranding = appBranding,
      onGeneratePoster = { onGenerateWallPoster(activePosterChecklist) },
      onPrintPoster = { opts -> onPrintWallPoster(activePosterChecklist, opts) },
      onSharePosterPdf = { opts -> onShareWallPosterPdf(activePosterChecklist, opts) },
      onDismiss = { activePosterChecklistId = null }
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChecklistHubListPane(
  selectedTab: Int,
  onSelectTab: (Int) -> Unit,
  filterMode: ChecklistFilterMode,
  onSelectFilter: (ChecklistFilterMode) -> Unit,
  spaceFilter: UnifiedSpaceChecklistSource?,
  onSelectSpaceFilter: (UnifiedSpaceChecklistSource?) -> Unit,
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
  activeLists: List<HouseholdChecklist>,
  filteredActiveLists: List<HouseholdChecklist>,
  unifiedSpaceCards: List<UnifiedSpaceChecklistCard>,
  customTemplates: List<HouseholdChecklist>,
  builtInTemplates: List<HouseholdChecklist>,
  runs: List<ChecklistRunLog>,
  selectedChecklistId: String?,
  isParentOrAdmin: Boolean,
  onBack: () -> Unit,
  onOpenChecklist: (HouseholdChecklist) -> Unit,
  onNewChecklist: () -> Unit,
  onOpenAiBuilder: () -> Unit,
  onOpenPrint: () -> Unit,
  onToggleChecklistItem: (String, String) -> Unit,
  onToggleUnifiedSpaceStep: (UnifiedSpaceChecklistCard, String) -> Unit,
  onLaunchTemplate: (HouseholdChecklist) -> Unit,
  onDeleteTemplate: (String) -> Unit,
  onApproveChecklist: (String, String) -> Unit,
  onRequestRevision: (String, String) -> Unit,
  onReRunFromHistory: (String) -> Unit,
  newlySavedChecklistForPosterPrompt: HouseholdChecklist? = null,
  onOpenWallPosterForChecklist: (HouseholdChecklist, Boolean) -> Unit = { _, _ -> },
  onDismissPosterAutoPrompt: () -> Unit = {},
  linkedReferencesByChecklistId: Map<String, List<ChecklistLinkReference>> = emptyMap(),
  onOpenLinkedGoalReference: ((ChecklistLinkReference) -> Unit)? = null,
  onOpenEmergencyHub: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val mood = resolveMoodPaletteSpec(LocalAppMoodTheme.current, LocalIsDarkTheme.current)
  val totalItems = remember(activeLists) { activeLists.sumOf { it.totalItemCount } }
  val doneItems = remember(activeLists) { activeLists.sumOf { it.completedItemCount } }
  val overallProgress = if (totalItems == 0) 0f else doneItems.toFloat() / totalItems.toFloat()
  val pendingApprovalsCount = remember(activeLists) {
    activeLists.count { it.approvalStatus == ChecklistApprovalStatus.AWAITING_APPROVAL }
  }
  val topStreak = remember(activeLists) { activeLists.maxOfOrNull { it.streakCount } ?: 0 }

  LazyColumn(
    modifier = modifier,
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Hero Header Banner
    item(key = "hub_hero") {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = mood.heroSurface,
        tonalElevation = 4.dp
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.linearGradient(listOf(mood.heroSurface, mood.heroDeepSurface))
            )
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            IconButton(
              onClick = onBack,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("btn_checklists_hub_back")
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = mood.heroInk
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Checklist Hub",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = mood.heroInk
              )
              Text(
                text = "${activeLists.size} active lists • ${unifiedSpaceCards.size} live space checklists",
                style = MaterialTheme.typography.bodySmall,
                color = mood.heroInk.copy(alpha = 0.82f)
              )
            }
            ChecklistProgressRing(
              progress = overallProgress,
              size = 54.dp,
              strokeWidth = 5.5.dp,
              accentColor = mood.sageAccent,
              trackColor = mood.heroInk.copy(alpha = 0.22f),
              centerLabel = "${(overallProgress * 100).toInt()}%"
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Button(
              onClick = onNewChecklist,
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_new_checklist"),
              colors = ButtonDefaults.buttonColors(
                containerColor = mood.heroInk,
                contentColor = mood.heroDeepSurface
              )
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("New List", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            FilledTonalButton(
              onClick = onOpenAiBuilder,
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("btn_open_ai_checklist_builder"),
              colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = mood.heroInk.copy(alpha = 0.16f),
                contentColor = mood.heroInk
              )
            ) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
              Spacer(Modifier.width(4.dp))
              Text("AI Build", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(
              onClick = onOpenPrint,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .background(mood.heroInk.copy(alpha = 0.16f))
                .testTag("btn_print_checklists_hub")
            ) {
              Icon(
                imageVector = Icons.Default.Print,
                contentDescription = "Print Checklists",
                tint = mood.heroInk
              )
            }
          }

          if (topStreak > 0 || pendingApprovalsCount > 0) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              if (topStreak > 0) {
                StatusBadgePill(
                  text = "Best active streak: ${topStreak}d",
                  icon = Icons.Default.LocalFireDepartment,
                  containerColor = mood.choresAccent.copy(alpha = 0.25f),
                  contentColor = mood.heroInk
                )
              }
              if (pendingApprovalsCount > 0) {
                StatusBadgePill(
                  text = "$pendingApprovalsCount awaiting sign-off",
                  icon = Icons.Default.Verified,
                  containerColor = mood.alertAccent.copy(alpha = 0.28f),
                  contentColor = mood.heroInk,
                  onClick = {
                    onSelectTab(0)
                    onSelectFilter(ChecklistFilterMode.NEEDS_APPROVAL)
                  }
                )
              }
            }
          }
        }
      }
    }

    if (onOpenEmergencyHub != null) {
      item(key = "emergency_readiness_bridge") {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
          modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenEmergencyHub)
            .testTag("checklists_open_safety_hub_banner")
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Shield,
              contentDescription = "Family Safety & Readiness Hub",
              tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Family Safety & Emergency Drills",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Run timed live drills, review Go-Bag expirations, home shutoffs & medical cards",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            FilledTonalButton(
              onClick = onOpenEmergencyHub,
              shape = RoundedCornerShape(12.dp)
            ) {
              Text("Open")
            }
          }
        }
      }
    }

    // Auto-Offer AI Wall Poster Banner when a checklist is created or saved
    if (newlySavedChecklistForPosterPrompt != null) {
      item(key = "auto_offer_poster_${newlySavedChecklistForPosterPrompt.id}") {
        NewlySavedChecklistPosterOfferBanner(
          checklist = newlySavedChecklistForPosterPrompt,
          onGenerateWallPoster = { list -> onOpenWallPosterForChecklist(list, true) },
          onDismiss = onDismissPosterAutoPrompt
        )
      }
    }

    // 4 Segmented Hub Tabs
    item(key = "hub_tabs") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        val tabs = listOf(
          Triple(0, "Active (${activeLists.size})", Icons.Default.Checklist),
          Triple(1, "All Spaces (${unifiedSpaceCards.size})", Icons.Default.Layers),
          Triple(2, "Templates (${customTemplates.size + builtInTemplates.size})", Icons.Default.ViewModule),
          Triple(3, "History (${runs.size})", Icons.Default.History)
        )
        tabs.forEach { (idx, label, icon) ->
          FilterChip(
            selected = selectedTab == idx,
            onClick = { onSelectTab(idx) },
            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text(label, maxLines = 1) },
            modifier = Modifier
              .heightIn(min = 44.dp)
              .testTag("tab_checklists_$idx")
          )
        }
      }
    }

    when (selectedTab) {
      // TAB 0: ACTIVE LISTS
      0 -> {
        item(key = "active_search_and_filters") {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = onSearchQueryChange,
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
              trailingIcon = if (searchQuery.isNotBlank()) {
                {
                  IconButton(onClick = { onSearchQueryChange("") }) {
                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                  }
                }
              } else null,
              placeholder = { Text("Search checklists or items...") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              ChecklistFilterMode.entries.forEach { mode ->
                FilterChip(
                  selected = filterMode == mode,
                  onClick = { onSelectFilter(mode) },
                  label = { Text(mode.label) }
                )
              }
            }
          }
        }

        if (filteredActiveLists.isEmpty()) {
          item(key = "active_empty") {
            EmptyStateCard(
              title = "No checklists match this view",
              subtitle = "Create a custom checklist, launch a ready-made template, or let AI build one from a note or photo.",
              primaryLabel = "Create Checklist",
              onPrimary = onNewChecklist,
              secondaryLabel = "Browse Templates",
              onSecondary = { onSelectTab(2) }
            )
          }
        } else {
          items(filteredActiveLists, key = { it.id }) { checklist ->
            ActiveChecklistSummaryCard(
              checklist = checklist,
              linkedReferences = linkedReferencesByChecklistId[checklist.id].orEmpty(),
              isSelected = selectedChecklistId == checklist.id,
              sageAccent = mood.sageAccent,
              choresAccent = mood.choresAccent,
              onClick = { onOpenChecklist(checklist) },
              onTogglePreviewItem = { itemId -> onToggleChecklistItem(checklist.id, itemId) },
              onOpenWallPoster = { onOpenWallPosterForChecklist(checklist, false) },
              onOpenLinkedGoalReference = onOpenLinkedGoalReference
            )
          }
        }
      }

      // TAB 1: ALL SPACES LIVE FEDERATION
      1 -> {
        item(key = "space_filter_bar") {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            FilterChip(
              selected = spaceFilter == null,
              onClick = { onSelectSpaceFilter(null) },
              label = { Text("All Spaces (${unifiedSpaceCards.size})") }
            )
            UnifiedSpaceChecklistSource.entries.forEach { src ->
              val count = unifiedSpaceCards.count { it.source == src }
              if (count > 0) {
                FilterChip(
                  selected = spaceFilter == src,
                  onClick = { onSelectSpaceFilter(if (spaceFilter == src) null else src) },
                  label = { Text("${src.displayLabel} ($count)") }
                )
              }
            }
          }
        }

        val visibleSpaceCards = if (spaceFilter == null) {
          unifiedSpaceCards
        } else {
          unifiedSpaceCards.filter { it.source == spaceFilter }
        }

        if (visibleSpaceCards.isEmpty()) {
          item(key = "spaces_empty") {
            EmptyStateCard(
              title = "All space checklists are clear!",
              subtitle = "Live checklists from Chores, Body Care, Shopping, Home Maintenance, Wardrobe Packing, and Study Areas appear here automatically.",
              primaryLabel = "Create Custom Checklist",
              onPrimary = onNewChecklist
            )
          }
        } else {
          items(visibleSpaceCards, key = { it.id }) { card ->
            UnifiedSpaceLiveCard(
              card = card,
              sageAccent = mood.sageAccent,
              onToggleStep = { stepId -> onToggleUnifiedSpaceStep(card, stepId) }
            )
          }
        }
      }

      // TAB 2: TEMPLATES LIBRARY
      2 -> {
        item(key = "ai_template_spotlight") {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Need a custom checklist in seconds?",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.ExtraBold
                )
                Text(
                  text = "Type a trip, event, or routine—or snap a handwritten list—and Gemini builds a grouped checklist.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Button(
                onClick = onOpenAiBuilder,
                modifier = Modifier.heightIn(min = 44.dp)
              ) {
                Text("Build")
              }
            }
          }
        }

        if (customTemplates.isNotEmpty()) {
          item(key = "custom_tpl_heading") {
            Text(
              text = "Your Saved Templates (${customTemplates.size})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.ExtraBold
            )
          }
          items(customTemplates, key = { it.id }) { tpl ->
            TemplateCard(
              template = tpl,
              isBuiltIn = false,
              onUseTemplate = { onLaunchTemplate(tpl) },
              onDelete = { onDeleteTemplate(tpl.id) }
            )
          }
        }

        item(key = "builtin_tpl_heading") {
          Text(
            text = "Household Starter Templates",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold
          )
        }
        items(builtInTemplates, key = { it.id }) { tpl ->
          TemplateCard(
            template = tpl,
            isBuiltIn = true,
            onUseTemplate = { onLaunchTemplate(tpl) },
            onDelete = null
          )
        }
      }

      // TAB 3: HISTORY & STREAKS
      3 -> {
        val awaitingList = activeLists.filter { it.approvalStatus == ChecklistApprovalStatus.AWAITING_APPROVAL }
        if (awaitingList.isNotEmpty() && isParentOrAdmin) {
          item(key = "pending_approvals_heading") {
            Text(
              text = "Pending Parent Sign-Off (${awaitingList.size})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.ExtraBold
            )
          }
          items(awaitingList, key = { "approval_${it.id}" }) { pending ->
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = mood.choresAccent.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, mood.choresAccent.copy(alpha = 0.45f))
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Text(pending.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                Text(
                  text = "${pending.completedItemCount}/${pending.totalItemCount} items checked • +${pending.pointsReward} pts",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedButton(
                    onClick = { onRequestRevision(pending.id, "Please finish missed steps.") },
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                  ) {
                    Text("Redo")
                  }
                  Button(
                    onClick = { onApproveChecklist(pending.id, "Approved!") },
                    modifier = Modifier.weight(1.2f).heightIn(min = 44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = mood.sageAccent)
                  ) {
                    Text("Approve")
                  }
                }
              }
            }
          }
        }

        if (runs.isEmpty()) {
          item(key = "history_empty") {
            EmptyStateCard(
              title = "No completed runs logged yet",
              subtitle = "Finish or reset any checklist to automatically record completion history, streaks, and earned points here.",
              primaryLabel = "View Active Lists",
              onPrimary = { onSelectTab(0) }
            )
          }
        } else {
          items(runs, key = { it.id }) { run ->
            HistoryRunCard(
              run = run,
              sageAccent = mood.sageAccent,
              onReRun = { onReRunFromHistory(run.checklistId) }
            )
          }
        }
      }
    }

    item(key = "hub_bottom_pad") {
      Spacer(modifier = Modifier.height(72.dp))
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveChecklistSummaryCard(
  checklist: HouseholdChecklist,
  linkedReferences: List<ChecklistLinkReference> = emptyList(),
  isSelected: Boolean,
  sageAccent: Color,
  choresAccent: Color,
  onClick: () -> Unit,
  onTogglePreviewItem: (String) -> Unit,
  onOpenWallPoster: () -> Unit = {},
  onOpenLinkedGoalReference: ((ChecklistLinkReference) -> Unit)? = null
) {
  val context = androidx.compose.ui.platform.LocalContext.current
  val hasWallPoster = remember(checklist.id, checklist.updatedAtMillis) {
    com.example.familyos.domain.ChecklistPosterMediaPipeline.hasGeneratedPoster(
      context = context,
      checklistId = checklist.id,
      checklistTitle = checklist.title
    )
  }
  val borderColor = when {
    isSelected -> MaterialTheme.colorScheme.primary
    checklist.isAllComplete -> sageAccent.copy(alpha = 0.55f)
    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
  }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
    tonalElevation = if (isSelected) 3.dp else 1.dp,
    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag("checklist_card_${checklist.id}")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        ChecklistProgressRing(
          progress = checklist.progressFraction,
          size = 50.dp,
          strokeWidth = 5.dp,
          accentColor = if (checklist.isAllComplete) sageAccent else MaterialTheme.colorScheme.primary,
          centerLabel = "${checklist.completedItemCount}/${checklist.totalItemCount}"
        )
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (checklist.pinned) {
              Icon(
                imageVector = Icons.Default.PushPin,
                contentDescription = "Pinned",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
              )
            }
            Text(
              text = checklist.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          if (checklist.description.isNotBlank()) {
            Text(
              text = checklist.description,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        FilledTonalButton(
          onClick = onOpenWallPoster,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier
            .heightIn(min = 38.dp)
            .testTag("btn_card_wall_poster_${checklist.id}"),
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (hasWallPoster) sageAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.primaryContainer,
            contentColor = if (hasWallPoster) sageAccent else MaterialTheme.colorScheme.onPrimaryContainer
          )
        ) {
          Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            modifier = Modifier.size(15.dp)
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = if (hasWallPoster) "Wall Poster" else "AI Poster",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
          )
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        StatusBadgePill(
          text = checklist.category.shortLabel,
          containerColor = MaterialTheme.colorScheme.surfaceVariant,
          contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (checklist.recurrence.name != "ONE_TIME") {
          StatusBadgePill(
            text = checklist.recurrence.shortLabel,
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
            text = "${checklist.streakCount}d • +${checklist.pointsReward} pts",
            icon = Icons.Default.LocalFireDepartment,
            containerColor = choresAccent.copy(alpha = 0.18f),
            contentColor = MaterialTheme.colorScheme.onSurface
          )
        }
        if (checklist.approvalStatus == ChecklistApprovalStatus.AWAITING_APPROVAL) {
          StatusBadgePill(
            text = "Awaiting Sign-Off",
            icon = Icons.Default.Verified,
            containerColor = choresAccent.copy(alpha = 0.25f),
            contentColor = MaterialTheme.colorScheme.onSurface
          )
        }
        linkedReferences.take(2).forEach { ref ->
          StatusBadgePill(
            text = "↗ ${ref.targetType.label}: ${ref.targetTitle}",
            icon = Icons.Default.Flag,
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            onClick = onOpenLinkedGoalReference?.let { cb -> { cb(ref) } }
          )
        }
      }

      // Quick inline preview of up to 3 open items
      val previewItems = checklist.items.sortedBy { it.checked }.take(3)
      if (previewItems.isNotEmpty()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          previewItems.forEach { item ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { onTogglePreviewItem(item.id) }
                .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                imageVector = if (item.checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (item.checked) sageAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = item.title,
                style = MaterialTheme.typography.bodySmall,
                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
              if (item.assignedMemberName.isNotBlank()) {
                Text(
                  text = item.assignedMemberName,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary
                )
              }
            }
          }
          if (checklist.items.size > 3) {
            Text(
              text = "Open checklist to view all ${checklist.items.size} items →",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(top = 2.dp)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun UnifiedSpaceLiveCard(
  card: UnifiedSpaceChecklistCard,
  sageAccent: Color,
  onToggleStep: (String) -> Unit
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        ChecklistProgressRing(
          progress = card.progressFraction,
          size = 46.dp,
          strokeWidth = 4.5.dp,
          accentColor = if (card.isComplete) sageAccent else MaterialTheme.colorScheme.primary,
          centerLabel = "${card.doneCount}/${card.totalCount}"
        )
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusBadgePill(
              text = card.spaceLabel,
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
            if (card.assigneeName.isNotBlank()) {
              StatusBadgePill(
                text = card.assigneeName,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          Spacer(Modifier.height(4.dp))
          Text(
            text = card.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = card.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        card.steps.take(6).forEach { step ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .clickable { onToggleStep(step.id) }
              .padding(vertical = 6.dp, horizontal = 4.dp)
              .testTag("space_step_${card.id}_${step.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = if (step.checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
              contentDescription = null,
              tint = if (step.checked) sageAccent else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = step.label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (step.checked) FontWeight.Normal else FontWeight.Medium,
                textDecoration = if (step.checked) TextDecoration.LineThrough else TextDecoration.None,
                color = if (step.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
              )
              if (step.subtitle.isNotBlank()) {
                Text(
                  text = step.subtitle,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            if (step.badge.isNotBlank()) {
              StatusBadgePill(
                text = step.badge,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
        if (card.steps.size > 6) {
          Text(
            text = "+ ${card.steps.size - 6} more items in ${card.spaceLabel}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp, top = 2.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun TemplateCard(
  template: HouseholdChecklist,
  isBuiltIn: Boolean,
  onUseTemplate: () -> Unit,
  onDelete: (() -> Unit)?
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = template.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold
          )
          Text(
            text = "${template.sections.size} sections • ${template.items.size} items • ${template.recurrence.displayName}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
          )
        }
        if (!isBuiltIn && onDelete != null) {
          IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Default.Close, contentDescription = "Delete template")
          }
        }
      }
      if (template.description.isNotBlank()) {
        Text(
          text = template.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Button(
        onClick = onUseTemplate,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 44.dp)
          .testTag("btn_use_template_${template.id}")
      ) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Use Template")
      }
    }
  }
}

@Composable
private fun HistoryRunCard(
  run: ChecklistRunLog,
  sageAccent: Color,
  onReRun: () -> Unit
) {
  val dateLabel = remember(run.timestampMillis) {
    SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(run.timestampMillis))
  }
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      ChecklistProgressRing(
        progress = run.completionPercent / 100f,
        size = 44.dp,
        strokeWidth = 4.5.dp,
        accentColor = if (run.completionPercent >= 100) sageAccent else MaterialTheme.colorScheme.primary,
        centerLabel = "${run.completionPercent}%"
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = run.checklistTitle,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "${run.completedItemCount}/${run.totalItemCount} done • $dateLabel" +
            if (run.completedByMemberName.isNotBlank()) " • ${run.completedByMemberName}" else "",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (run.pointsAwarded > 0 || run.approvedByName.isNotBlank()) {
          val badge = buildList {
            if (run.pointsAwarded > 0) add("+${run.pointsAwarded} pts")
            if (run.approvedByName.isNotBlank()) add("Approved by ${run.approvedByName}")
          }.joinToString(" • ")
          Text(
            text = badge,
            style = MaterialTheme.typography.labelSmall,
            color = sageAccent,
            fontWeight = FontWeight.Bold
          )
        }
      }
      OutlinedButton(
        onClick = onReRun,
        modifier = Modifier.heightIn(min = 40.dp)
      ) {
        Text("Re-Run")
      }
    }
  }
}

@Composable
private fun EmptyStateCard(
  title: String,
  subtitle: String,
  primaryLabel: String,
  onPrimary: () -> Unit,
  secondaryLabel: String? = null,
  onSecondary: (() -> Unit)? = null
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Icon(
        imageVector = Icons.Default.Checklist,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(36.dp)
      )
      Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Spacer(Modifier.height(4.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(onClick = onPrimary, modifier = Modifier.heightIn(min = 48.dp)) {
          Text(primaryLabel)
        }
        if (secondaryLabel != null && onSecondary != null) {
          OutlinedButton(onClick = onSecondary, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(secondaryLabel)
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyDetailPane(
  onNewChecklist: () -> Unit,
  onOpenAiBuilder: () -> Unit
) {
  Box(
    modifier = Modifier.fillMaxSize().padding(32.dp),
    contentAlignment = Alignment.Center
  ) {
    EmptyStateCard(
      title = "Select a checklist to start checking off",
      subtitle = "Pick any active checklist on the left, create a new one, or build one with Gemini AI.",
      primaryLabel = "New Checklist",
      onPrimary = onNewChecklist,
      secondaryLabel = "AI Build",
      onSecondary = onOpenAiBuilder
    )
  }
}
