package com.example.familyos.ui.screens

import com.example.familyos.ui.*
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.net.Uri
import com.example.familyos.domain.GoalProjectCoverMediaPipeline
import com.example.familyos.domain.GoalProjectEngine
import com.example.familyos.model.ChecklistLinkTargetType
import com.example.familyos.model.ChecklistRecurrence
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GoalAiPlanDraft
import com.example.familyos.model.GoalAiUiState
import com.example.familyos.model.GoalCoverArtStyle
import com.example.familyos.model.GoalCoverTargetType
import com.example.familyos.model.GoalProject
import com.example.familyos.model.GoalProjectCoverUiState
import com.example.familyos.model.GoalStatus
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdGoal
import com.example.familyos.model.PersonalGrowthGoal
import com.example.familyos.model.ProjectExpenseEntry
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.ResolvedGoalProjectCover
import com.example.familyos.model.TaskStatus
import com.example.familyos.ui.MainViewModel
import com.example.familyos.ui.components.FullScreenImageViewerDialog
import com.example.familyos.ui.delegates.FinanceHubTab
import com.example.ui.theme.LocalAppMoodTheme
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.resolveMoodPaletteSpec
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private enum class GoalsFilterMode(val label: String) {
  ALL("All"),
  MINE("Mine"),
  SHARED("Shared"),
  PRIVATE("Private"),
  AT_RISK("At Risk"),
  PERSONAL_GROWTH("Growth")
}

private data class AttachChecklistRequest(
  val targetType: ChecklistLinkTargetType,
  val targetId: String,
  val targetTitle: String,
  val targetIsPrivate: Boolean
)

@Composable
fun GoalsProjectsHubScreenHost(
  viewModel: MainViewModel,
  familyMembers: List<FamilyMember>,
  activeMember: FamilyMember?,
  activeUserUid: String,
  currencySymbol: String,
  onBack: () -> Unit
) {
  val goals by viewModel.householdGoals.collectAsStateWithLifecycle()
  val projects by viewModel.goalProjects.collectAsStateWithLifecycle()
  val tasks by viewModel.projectTasks.collectAsStateWithLifecycle()
  val growthGoals by viewModel.growthGoals.collectAsStateWithLifecycle()
  val checklists by viewModel.checklists.collectAsStateWithLifecycle()
  val aiState by viewModel.goalAiState.collectAsStateWithLifecycle()
  val workflowCelebration by viewModel.goalWorkflowCelebration.collectAsStateWithLifecycle()
  val deepLinkTarget by viewModel.goalsHubDeepLinkTarget.collectAsStateWithLifecycle()
  val checklistPosterState by viewModel.checklistPosterUiState.collectAsStateWithLifecycle()
  val coverStates by viewModel.goalProjectCoverStates.collectAsStateWithLifecycle()
  val householdName by viewModel.householdName.collectAsStateWithLifecycle()
  val appBranding by viewModel.appBranding.collectAsStateWithLifecycle()
  val context = LocalContext.current

  GoalsProjectsHubScreen(
    goals = goals,
    projects = projects,
    tasks = tasks,
    growthGoals = growthGoals,
    checklists = checklists,
    familyMembers = familyMembers,
    activeMember = activeMember,
    activeUserUid = activeUserUid,
    currencySymbol = currencySymbol,
    aiState = aiState,
    workflowCelebration = workflowCelebration,
    deepLinkTarget = deepLinkTarget,
    posterState = checklistPosterState,
    householdName = householdName.ifBlank { "FamilyOS Home" },
    appBranding = appBranding,
    onBack = onBack,
    onSaveGoal = { viewModel.saveHouseholdGoal(it) },
    onDeleteGoal = { viewModel.deleteHouseholdGoal(it) },
    onToggleGoalPin = { viewModel.toggleHouseholdGoalPin(it) },
    onToggleGoalMilestone = { gid, mid -> viewModel.toggleHouseholdGoalMilestone(gid, mid) },
    onAddGoalMilestone = { gid, title -> viewModel.addHouseholdGoalMilestone(gid, title) },
    onToggleGrowthGoalMilestone = { ggId, msId -> viewModel.toggleGrowthGoalMilestone(ggId, msId) },
    onSaveProject = { viewModel.saveGoalProject(it) },
    onDeleteProject = { viewModel.deleteGoalProject(it) },
    onAddProjectExpense = { pid, exp -> viewModel.addGoalProjectExpense(pid, exp) },
    onDeleteProjectExpense = { pid, eid -> viewModel.deleteGoalProjectExpense(pid, eid) },
    onSaveTask = { viewModel.saveProjectTask(it) },
    onQuickAddTask = { pid, title -> viewModel.quickAddProjectTask(pid, title) },
    onDeleteTask = { viewModel.deleteProjectTask(it) },
    onToggleTaskDone = { viewModel.toggleProjectTaskDone(it) },
    onMoveTaskStatus = { tid, st -> viewModel.moveProjectTaskStatus(tid, st) },
    onToggleTaskSubItem = { tid, sid -> viewModel.toggleProjectTaskSubItem(tid, sid) },
    onToggleChecklistAttachment = { type, targetId, chkId ->
      viewModel.toggleGoalChecklistAttachment(type, targetId, chkId)
    },
    onCreateAndAttachChecklist = { type, targetId, title, rec, items, priv ->
      viewModel.createAndAttachGoalChecklist(type, targetId, title, rec, items, priv)
    },
    onToggleChecklistItem = { cid, iid -> viewModel.toggleChecklistItem(cid, iid) },
    onExportProjectAsChecklist = { pid, asTemplate -> viewModel.exportGoalProjectAsChecklist(pid, asTemplate) },
    onConvertTaskToChecklist = { taskId -> viewModel.convertProjectTaskToChecklist(taskId) },
    onImportChecklistIntoProjectTasks = { chk, projId ->
      viewModel.importChecklistIntoProjectTasks(chk, projId)
    },
    onOpenChecklistInHub = { chkId -> viewModel.openChecklistInChecklistsHub(chkId) },
    onLaunchBlueprint = { bp -> viewModel.launchGoalBlueprint(bp) },
    onGenerateAiPlan = { prompt, budget, targetDay, priv ->
      viewModel.generateGoalPlanWithAi(prompt, budget, targetDay, priv)
    },
    onAcceptAiDraft = { draft, includeChecklists ->
      viewModel.acceptAiGoalPlanDraft(draft, includeChecklists)
    },
    onResetAiState = { viewModel.resetGoalAiState() },
    onDismissWorkflowCelebration = { viewModel.dismissGoalWorkflowCelebration() },
    onConsumeDeepLinkTarget = { viewModel.consumeGoalsHubDeepLinkTarget() },
    onOpenPosterStudio = { chk, autoGen -> viewModel.openChecklistPosterStudio(chk, autoGen) },
    onGenerateWallPoster = { chk -> viewModel.generateChecklistWallPoster(chk) },
    onPrintWallPoster = { chk, opts -> viewModel.printChecklistWallPoster(context, chk, opts) },
    onShareWallPosterPdf = { chk, opts -> viewModel.shareChecklistWallPosterPdf(context, chk, opts) },
    onOpenPrintRoadmap = { viewModel.openQuickPrintForGoalsProjects() },
    onOpenPrintGoalAndChecklistPacket = { focusedId ->
      viewModel.openQuickPrintGoalAndChecklistPacket(focusedId)
    },
    onOpenFinanceGoals = { viewModel.openFinanceHub(FinanceHubTab.GOALS) },
    coverStates = coverStates,
    onGenerateGoalCover = { goal, style, customHint ->
      viewModel.generateGoalCoverArtwork(goal, style, customHint, forceRegenerate = true)
    },
    onGenerateProjectCover = { project, style, customHint ->
      viewModel.generateProjectCoverArtwork(project, style, customHint, forceRegenerate = true)
    },
    onUploadCoverPhoto = { targetType, targetId, title, uri ->
      viewModel.importCustomGoalProjectCoverPhoto(targetType, targetId, title, uri)
    },
    onRemoveCoverArtwork = { targetType, targetId ->
      viewModel.removeGoalProjectCoverArtwork(targetType, targetId)
    },
    onGenerateMissingCovers = { targetGoals, targetProjects, style ->
      viewModel.generateMissingGoalProjectCovers(targetGoals, targetProjects, style)
    }
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalsProjectsHubScreen(
  goals: List<HouseholdGoal>,
  projects: List<GoalProject>,
  tasks: List<ProjectTask>,
  growthGoals: List<PersonalGrowthGoal>,
  checklists: List<HouseholdChecklist>,
  familyMembers: List<FamilyMember>,
  activeMember: FamilyMember?,
  activeUserUid: String,
  currencySymbol: String,
  aiState: GoalAiUiState,
  onBack: () -> Unit,
  onSaveGoal: (HouseholdGoal) -> Unit,
  onDeleteGoal: (String) -> Unit,
  onToggleGoalPin: (String) -> Unit,
  onToggleGoalMilestone: (goalId: String, milestoneId: String) -> Unit,
  onAddGoalMilestone: (goalId: String, title: String) -> Unit,
  onToggleGrowthGoalMilestone: (growthGoalId: String, milestoneId: String) -> Unit,
  onSaveProject: (GoalProject) -> Unit,
  onDeleteProject: (String) -> Unit,
  onAddProjectExpense: (projectId: String, expense: ProjectExpenseEntry) -> Unit,
  onDeleteProjectExpense: (projectId: String, expenseId: String) -> Unit,
  onSaveTask: (ProjectTask) -> Unit,
  onQuickAddTask: (projectId: String, title: String) -> Unit,
  onDeleteTask: (String) -> Unit,
  onToggleTaskDone: (String) -> Unit,
  onMoveTaskStatus: (taskId: String, status: TaskStatus) -> Unit,
  onToggleTaskSubItem: (taskId: String, subId: String) -> Unit,
  onToggleChecklistAttachment: (ChecklistLinkTargetType, String, String) -> Unit,
  onCreateAndAttachChecklist: (ChecklistLinkTargetType, String, String, ChecklistRecurrence, List<String>, Boolean) -> Unit,
  onToggleChecklistItem: (checklistId: String, itemId: String) -> Unit,
  onExportProjectAsChecklist: (projectId: String, asTemplate: Boolean) -> Unit,
  onLaunchBlueprint: (GoalProjectEngine.GoalBlueprintTemplate) -> Unit,
  onGenerateAiPlan: (prompt: String, budget: Double?, targetDateEpochDay: Long?, privateItem: Boolean) -> Unit,
  onAcceptAiDraft: (draft: GoalAiPlanDraft, includeChecklists: Boolean) -> Unit,
  onResetAiState: () -> Unit,
  onOpenPrintRoadmap: () -> Unit,
  onOpenFinanceGoals: (() -> Unit)? = null,
  workflowCelebration: com.example.familyos.model.WorkflowCelebrationBanner? = null,
  deepLinkTarget: com.example.familyos.model.GoalsHubDeepLinkTarget? = null,
  posterState: com.example.familyos.model.ChecklistPosterUiState = com.example.familyos.model.ChecklistPosterUiState.Idle,
  householdName: String = "FamilyOS Home",
  appBranding: com.example.familyos.model.AppBrandingConfig = com.example.familyos.model.AppBrandingConfig(),
  onConvertTaskToChecklist: (String) -> HouseholdChecklist? = { null },
  onImportChecklistIntoProjectTasks: (HouseholdChecklist, String) -> Unit = { _, _ -> },
  onOpenChecklistInHub: (String) -> Unit = {},
  onDismissWorkflowCelebration: () -> Unit = {},
  onConsumeDeepLinkTarget: () -> Unit = {},
  onOpenPosterStudio: (HouseholdChecklist, Boolean) -> Unit = { _, _ -> },
  onGenerateWallPoster: (HouseholdChecklist) -> Unit = {},
  onPrintWallPoster: (HouseholdChecklist, com.example.familyos.model.ChecklistPosterOptions) -> Unit = { _, _ -> },
  onShareWallPosterPdf: (HouseholdChecklist, com.example.familyos.model.ChecklistPosterOptions) -> Unit = { _, _ -> },
  onOpenPrintGoalAndChecklistPacket: (String?) -> Unit = {},
  coverStates: Map<String, GoalProjectCoverUiState> = emptyMap(),
  onGenerateGoalCover: (HouseholdGoal, GoalCoverArtStyle, String) -> Unit = { _, _, _ -> },
  onGenerateProjectCover: (GoalProject, GoalCoverArtStyle, String) -> Unit = { _, _, _ -> },
  onUploadCoverPhoto: (GoalCoverTargetType, String, String, Uri) -> Unit = { _, _, _, _ -> },
  onRemoveCoverArtwork: (GoalCoverTargetType, String) -> Unit = { _, _ -> },
  onGenerateMissingCovers: (List<HouseholdGoal>, List<GoalProject>, GoalCoverArtStyle) -> Unit = { _, _, _ -> }
) {
  var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0=Goals, 1=Projects, 2=Vision Board, 3=Hierarchy Tree, 4=Today Focus, 5=Templates & AI
  var projectsSubMode by rememberSaveable { mutableIntStateOf(0) } // 0=Project Cards, 1=Timeline Roadmap
  var filterMode by rememberSaveable { mutableStateOf(GoalsFilterMode.ALL) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedGoalId by rememberSaveable { mutableStateOf<String?>(null) }
  var selectedProjectId by rememberSaveable { mutableStateOf<String?>(null) }
  var activePosterChecklistId by rememberSaveable { mutableStateOf<String?>(null) }
  var activeCoverStudioTarget by remember { mutableStateOf<CoverStudioTarget?>(null) }
  var fullscreenCoverPreview by remember { mutableStateOf<Triple<String, String, ResolvedGoalProjectCover>?>(null) }

  LaunchedEffect(deepLinkTarget) {
    val target = deepLinkTarget ?: return@LaunchedEffect
    when {
      !target.projectId.isNullOrBlank() -> {
        selectedProjectId = target.projectId
        selectedGoalId = target.goalId
      }
      !target.goalId.isNullOrBlank() -> {
        selectedProjectId = null
        selectedGoalId = target.goalId
      }
    }
    onConsumeDeepLinkTarget()
  }

  // Dialog states
  var showGoalEditor by remember { mutableStateOf(false) }
  var editingGoal by remember { mutableStateOf<HouseholdGoal?>(null) }
  var showProjectEditor by remember { mutableStateOf(false) }
  var editingProject by remember { mutableStateOf<GoalProject?>(null) }
  var defaultProjectGoalId by remember { mutableStateOf("") }
  var defaultProjectGrowthGoalId by remember { mutableStateOf("") }
  var editingTaskProject by remember { mutableStateOf<GoalProject?>(null) }
  var editingTask by remember { mutableStateOf<ProjectTask?>(null) }
  var expenseTargetProject by remember { mutableStateOf<GoalProject?>(null) }
  var attachChecklistReq by remember { mutableStateOf<AttachChecklistRequest?>(null) }
  var showAiPlanner by remember { mutableStateOf(false) }

  val visibleGoals = remember(goals, activeUserUid, activeMember?.id) {
    goals.filter { !it.archived && it.isVisibleTo(activeUserUid, activeMember?.id) }
  }
  val visibleProjects = remember(projects, activeUserUid, activeMember?.id) {
    projects.filter { it.isVisibleTo(activeUserUid, activeMember?.id) }
  }
  val visibleTasks = remember(tasks, activeUserUid, activeMember?.id) {
    tasks.filter { it.isVisibleTo(activeUserUid, activeMember?.id) }
  }
  val visibleChecklists = remember(checklists, activeUserUid, activeMember?.id) {
    checklists.filter { it.isVisibleTo(activeUserUid, activeMember?.id) }
  }
  val checklistsById = remember(visibleChecklists) { visibleChecklists.associateBy { it.id } }
  val visibleGrowthGoals = remember(growthGoals, activeUserUid, activeMember?.id) {
    growthGoals.filter { gg ->
      !gg.isPrivate ||
        (activeUserUid.isNotBlank() && gg.createdByUid == activeUserUid) ||
        (activeMember?.id?.isNotBlank() == true && gg.memberId == activeMember.id)
    }
  }
  val todayFocusQueue = remember(visibleGoals, visibleProjects, visibleTasks, checklistsById) {
    GoalProjectEngine.buildSmartTodayFocusQueue(
      goals = visibleGoals,
      projects = visibleProjects,
      tasks = visibleTasks,
      checklistsById = checklistsById
    )
  }

  val selectedProject = remember(selectedProjectId, visibleProjects) {
    visibleProjects.firstOrNull { it.id == selectedProjectId }
  }
  val selectedGoal = remember(selectedGoalId, visibleGoals) {
    visibleGoals.firstOrNull { it.id == selectedGoalId }
  }

  BackHandler {
    when {
      selectedProject != null -> selectedProjectId = null
      selectedGoal != null -> selectedGoalId = null
      else -> onBack()
    }
  }

  val moodTheme = LocalAppMoodTheme.current
  val isDark = LocalIsDarkTheme.current
  val paletteSpec = remember(moodTheme, isDark) { resolveMoodPaletteSpec(moodTheme, isDark) }
  val dateFmt = remember { DateTimeFormatter.ofPattern("MMM d") }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("goals_projects_hub_screen")
  ) {
    // Full-focus drilldown into Project Detail (List / Kanban / Timeline / Budget & Checklists)
    if (selectedProject != null) {
      val parentTitle = visibleGoals.firstOrNull { it.id == selectedProject.goalId }?.title
        ?: visibleGrowthGoals.firstOrNull { it.id == selectedProject.linkedGrowthGoalId }?.title
      val pTasks = visibleTasks.filter { it.projectId == selectedProject.id }
      val pMetrics = GoalProjectEngine.computeProjectRollup(selectedProject, visibleTasks, checklistsById)
      LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        if (workflowCelebration != null) {
          item(key = "proj_celebration") {
            WorkflowCelebrationBannerCard(
              banner = workflowCelebration,
              onDismiss = onDismissWorkflowCelebration,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
          }
        }
        item {
          ProjectDetailPane(
            project = selectedProject,
            parentGoalTitle = parentTitle,
            metrics = pMetrics,
            tasks = pTasks,
            allTasks = visibleTasks,
            checklistsById = checklistsById,
            currencySymbol = currencySymbol,
            onBack = { selectedProjectId = null },
            onEditProject = {
              editingProject = selectedProject
              defaultProjectGoalId = selectedProject.goalId
              defaultProjectGrowthGoalId = selectedProject.linkedGrowthGoalId
              showProjectEditor = true
            },
            onQuickAddTask = { title -> onQuickAddTask(selectedProject.id, title) },
            onAddTaskFull = {
              editingTask = null
              editingTaskProject = selectedProject
            },
            onEditTask = { t ->
              editingTask = t
              editingTaskProject = selectedProject
            },
            onToggleTaskDone = onToggleTaskDone,
            onMoveTaskStatus = onMoveTaskStatus,
            onToggleTaskSubItem = onToggleTaskSubItem,
            onAttachChecklistToProject = {
              attachChecklistReq = AttachChecklistRequest(
                targetType = ChecklistLinkTargetType.PROJECT,
                targetId = selectedProject.id,
                targetTitle = selectedProject.title,
                targetIsPrivate = selectedProject.privateItem
              )
            },
            onAttachChecklistToTask = { t ->
              attachChecklistReq = AttachChecklistRequest(
                targetType = ChecklistLinkTargetType.TASK,
                targetId = t.id,
                targetTitle = t.title,
                targetIsPrivate = t.privateItem
              )
            },
            onToggleChecklistItem = onToggleChecklistItem,
            onAddExpense = { expenseTargetProject = selectedProject },
            onDeleteExpense = { expId -> onDeleteProjectExpense(selectedProject.id, expId) },
            onExportToChecklist = { asTemplate -> onExportProjectAsChecklist(selectedProject.id, asTemplate) },
            onPrintProject = { onOpenPrintGoalAndChecklistPacket(selectedProject.linkedChecklistIds.firstOrNull()) },
            onConvertTaskToChecklist = { taskId ->
              onConvertTaskToChecklist(taskId)
            },
            onImportChecklistIntoProjectTasks = { chk ->
              onImportChecklistIntoProjectTasks(chk, selectedProject.id)
            },
            onOpenChecklistInHub = onOpenChecklistInHub,
            onOpenWallPosterForChecklist = { chk ->
              onOpenPosterStudio(chk, false)
              activePosterChecklistId = chk.id
            },
            coverState = coverStates[GoalProjectCoverMediaPipeline.targetKeyForProject(selectedProject.id)],
            onOpenProjectCoverStudio = {
              activeCoverStudioTarget = CoverStudioTarget(
                targetType = GoalCoverTargetType.PROJECT,
                targetId = selectedProject.id,
                title = selectedProject.title,
                subtitle = "Project • ${selectedProject.status.displayName}",
                project = selectedProject
              )
            },
            onQuickGenerateProjectCover = {
              onGenerateProjectCover(selectedProject, GoalCoverArtStyle.EDITORIAL_ILLUSTRATION, "")
            },
            onTapCoverFullscreen = { title, subtitle, cov ->
              fullscreenCoverPreview = Triple(title, subtitle, cov)
            }
          )
        }
      }
    } else if (selectedGoal != null) {
      val gMetrics = GoalProjectEngine.computeGoalRollup(selectedGoal, visibleProjects, visibleTasks, checklistsById)
      val childProjects = visibleProjects.filter { it.goalId == selectedGoal.id }
      LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        if (workflowCelebration != null) {
          item(key = "goal_celebration") {
            WorkflowCelebrationBannerCard(
              banner = workflowCelebration,
              onDismiss = onDismissWorkflowCelebration,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
          }
        }
        item {
          GoalDetailPane(
            goal = selectedGoal,
            metrics = gMetrics,
            childProjects = childProjects,
            allTasks = visibleTasks,
            checklistsById = checklistsById,
            currencySymbol = currencySymbol,
            onBack = { selectedGoalId = null },
            onEditGoal = {
              editingGoal = selectedGoal
              showGoalEditor = true
            },
            onTogglePin = { onToggleGoalPin(selectedGoal.id) },
            onToggleMilestone = { msId -> onToggleGoalMilestone(selectedGoal.id, msId) },
            onQuickAddMilestone = { msTitle -> onAddGoalMilestone(selectedGoal.id, msTitle) },
            onOpenProject = { proj -> selectedProjectId = proj.id },
            onAddProject = {
              editingProject = null
              defaultProjectGoalId = selectedGoal.id
              defaultProjectGrowthGoalId = ""
              showProjectEditor = true
            },
            onAttachChecklist = {
              attachChecklistReq = AttachChecklistRequest(
                targetType = ChecklistLinkTargetType.GOAL,
                targetId = selectedGoal.id,
                targetTitle = selectedGoal.title,
                targetIsPrivate = selectedGoal.privateItem
              )
            },
            onToggleChecklistItem = onToggleChecklistItem,
            onPrintGoal = onOpenPrintRoadmap,
            onPrintGoalAndChecklistPacket = {
              onOpenPrintGoalAndChecklistPacket(selectedGoal.linkedChecklistIds.firstOrNull())
            },
            onOpenChecklistInHub = onOpenChecklistInHub,
            onOpenWallPosterForChecklist = { chk ->
              onOpenPosterStudio(chk, false)
              activePosterChecklistId = chk.id
            },
            coverState = coverStates[GoalProjectCoverMediaPipeline.targetKeyForGoal(selectedGoal.id)],
            coverStates = coverStates,
            onOpenGoalCoverStudio = {
              activeCoverStudioTarget = CoverStudioTarget(
                targetType = GoalCoverTargetType.GOAL,
                targetId = selectedGoal.id,
                title = selectedGoal.title,
                subtitle = "${selectedGoal.category.displayName} • ${selectedGoal.status.displayName}",
                goal = selectedGoal
              )
            },
            onQuickGenerateGoalCover = {
              onGenerateGoalCover(selectedGoal, GoalCoverArtStyle.EDITORIAL_ILLUSTRATION, "")
            },
            onOpenProjectCoverStudio = { proj ->
              activeCoverStudioTarget = CoverStudioTarget(
                targetType = GoalCoverTargetType.PROJECT,
                targetId = proj.id,
                title = proj.title,
                subtitle = "Project • ${proj.status.displayName}",
                project = proj
              )
            },
            onQuickGenerateProjectCover = { proj ->
              onGenerateProjectCover(proj, GoalCoverArtStyle.EDITORIAL_ILLUSTRATION, "")
            },
            onTapCoverFullscreen = { title, subtitle, cov ->
              fullscreenCoverPreview = Triple(title, subtitle, cov)
            }
          )
        }
      }
    } else {
      // Main Hub
      val overallProgress = remember(visibleGoals, visibleProjects, visibleTasks, checklistsById) {
        if (visibleGoals.isEmpty()) 0f
        else visibleGoals.map { GoalProjectEngine.computeGoalRollup(it, visibleProjects, visibleTasks, checklistsById).progressFraction }.average().toFloat()
      }
      val openTasksCount = remember(visibleTasks) { visibleTasks.count { !it.isDone } }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Hero Banner
        item {
          Surface(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .background(
                  Brush.linearGradient(
                    listOf(
                      paletteSpec.heroSurface.copy(alpha = 0.22f),
                      paletteSpec.heroDeepSurface.copy(alpha = 0.12f)
                    )
                  )
                )
                .padding(16.dp)
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_goals_hub_back")
                  ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text("Goals & Projects Hub", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                      "${visibleGoals.size + visibleGrowthGoals.size} goals • ${visibleProjects.size} projects • $openTasksCount open tasks",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                  GoalCircularProgressRing(progress = overallProgress, ringSize = 54.dp)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Button(
                    onClick = { editingGoal = null; showGoalEditor = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_new_goal")
                  ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Goal")
                  }
                  FilledTonalButton(
                    onClick = {
                      editingProject = null
                      defaultProjectGoalId = ""
                      defaultProjectGrowthGoalId = ""
                      showProjectEditor = true
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_new_project")
                  ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Project")
                  }
                  FilledTonalButton(
                    onClick = { showAiPlanner = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_open_ai_goal_planner")
                  ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI Planner")
                  }
                  OutlinedButton(
                    onClick = { onOpenPrintGoalAndChecklistPacket(null) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_print_goals_hub")
                  ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Print Roadmap + Checklists")
                  }
                  if (onOpenFinanceGoals != null) {
                    OutlinedButton(
                      onClick = onOpenFinanceGoals,
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_goals_open_finance")
                    ) {
                      Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text("Finance Milestones")
                    }
                  }
                }
              }
            }
          }
        }

        // Celebration / Dependency Auto-Unlock Banner
        if (workflowCelebration != null) {
          item(key = "hub_workflow_celebration") {
            WorkflowCelebrationBannerCard(
              banner = workflowCelebration,
              onDismiss = onDismissWorkflowCelebration
            )
          }
        }

        // 6-Tab Bar (including Vision Board Gallery)
        item {
          val tabs = listOf(
            "Goals (${visibleGoals.size + visibleGrowthGoals.size})",
            "Projects (${visibleProjects.size})",
            "Vision Board",
            "Hierarchy Tree",
            "Today Focus (${todayFocusQueue.size})",
            "Templates & AI"
          )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            tabs.forEachIndexed { idx, label ->
              FilterChip(
                selected = selectedTab == idx,
                onClick = { selectedTab = idx },
                label = { Text(label) },
                modifier = Modifier.testTag("tab_goals_$idx")
              )
            }
          }
        }

        when (selectedTab) {
          0 -> {
            // Search & Filter bar
            item {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                  value = searchQuery,
                  onValueChange = { searchQuery = it },
                  leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                  placeholder = { Text("Search household & personal growth goals...") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth()
                )
                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  GoalsFilterMode.entries.forEach { mode ->
                    FilterChip(
                      selected = filterMode == mode,
                      onClick = { filterMode = mode },
                      label = { Text(mode.label) }
                    )
                  }
                }
              }
            }

            val q = searchQuery.trim()
            val filteredGoals = visibleGoals.filter { g ->
              val matchesQ = q.isBlank() || g.title.contains(q, ignoreCase = true) || g.description.contains(q, ignoreCase = true)
              val matchesF = when (filterMode) {
                GoalsFilterMode.ALL -> true
                GoalsFilterMode.MINE -> g.ownerMemberId == activeMember?.id || g.ownerUid == activeUserUid
                GoalsFilterMode.SHARED -> !g.privateItem
                GoalsFilterMode.PRIVATE -> g.privateItem
                GoalsFilterMode.AT_RISK -> g.status == GoalStatus.AT_RISK
                GoalsFilterMode.PERSONAL_GROWTH -> false
              }
              matchesQ && matchesF
            }

            if (filteredGoals.isEmpty() && filterMode != GoalsFilterMode.PERSONAL_GROWTH && visibleGrowthGoals.isEmpty()) {
              item {
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No goals yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                      "Create a shared family goal, launch a curated blueprint, or let Gemini break your big idea into Projects, Tasks, and Checklists.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }
            }

            items(filteredGoals, key = { it.id }) { goal ->
              val metrics = GoalProjectEngine.computeGoalRollup(goal, visibleProjects, visibleTasks, checklistsById)
              val goalCoverState = coverStates[GoalProjectCoverMediaPipeline.targetKeyForGoal(goal.id)]
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                onClick = { selectedGoalId = goal.id },
                modifier = Modifier.fillMaxWidth().testTag("goal_card_${goal.id}")
              ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                  GoalProjectCoverBanner(
                    title = goal.title,
                    badgeLabel = "Goal • ${goal.category.shortLabel}",
                    coverState = goalCoverState,
                    height = 144.dp,
                    showEmptyCta = true,
                    isHeroHeader = false,
                    onOpenCoverStudio = {
                      activeCoverStudioTarget = CoverStudioTarget(
                        targetType = GoalCoverTargetType.GOAL,
                        targetId = goal.id,
                        title = goal.title,
                        subtitle = "${goal.category.displayName} • ${goal.status.displayName}",
                        goal = goal
                      )
                    },
                    onQuickGenerate = {
                      onGenerateGoalCover(goal, GoalCoverArtStyle.EDITORIAL_ILLUSTRATION, "")
                    },
                    onTapImageFullscreen = { cov ->
                      fullscreenCoverPreview = Triple(
                        goal.title,
                        "${goal.category.displayName} • ${goal.status.displayName}",
                        cov
                      )
                    }
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                  ) {
                    GoalCircularProgressRing(progress = metrics.progressFraction, ringSize = 54.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (goal.pinned) Icon(Icons.Default.PushPin, contentDescription = "Pinned", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(goal.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (goal.privateItem) Icon(Icons.Default.Lock, contentDescription = "Private", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.tertiary)
                      }
                      Text(
                        "${goal.category.shortLabel} • ${goal.status.displayName}" +
                          (goal.targetDateEpochDay?.let { " • Due ${LocalDate.ofEpochDay(it).format(dateFmt)}" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SmallInfoPill("${metrics.completedMilestonesCount}/${metrics.totalMilestonesCount} milestones")
                        SmallInfoPill("${metrics.projectCount} projects")
                        if (metrics.linkedChecklistCount > 0) SmallInfoPill("${metrics.linkedChecklistCount} checklists")
                        if (metrics.bestHabitStreak > 0) SmallInfoPill("🔥 ${metrics.bestHabitStreak}d")
                      }
                    }
                  }
                }
              }
            }

            // Unified Personal Growth Goals bridge!
            val showGrowthSection = filterMode in setOf(GoalsFilterMode.ALL, GoalsFilterMode.PERSONAL_GROWTH, GoalsFilterMode.MINE, GoalsFilterMode.SHARED, GoalsFilterMode.PRIVATE)
            val filteredGrowth = if (showGrowthSection) {
              visibleGrowthGoals.filter { gg ->
                val matchesQ = q.isBlank() || gg.title.contains(q, ignoreCase = true)
                val matchesF = when (filterMode) {
                  GoalsFilterMode.PRIVATE -> gg.isPrivate
                  GoalsFilterMode.SHARED -> !gg.isPrivate
                  GoalsFilterMode.MINE -> gg.memberId == activeMember?.id
                  else -> true
                }
                matchesQ && matchesF
              }
            } else emptyList()

            if (filteredGrowth.isNotEmpty()) {
              item {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  modifier = Modifier.padding(top = 6.dp)
                ) {
                  Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                  Text("Personal Growth Goals (Library Sync)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
              }
              items(filteredGrowth, key = { "gg_${it.id}" }) { gg ->
                val ggMetrics = GoalProjectEngine.computeGrowthGoalRollup(gg, visibleProjects, visibleTasks, checklistsById)
                val linkedProjs = visibleProjects.filter { it.linkedGrowthGoalId == gg.id }
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                  modifier = Modifier.fillMaxWidth().testTag("unified_growth_goal_${gg.id}")
                ) {
                  Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                      GoalCircularProgressRing(progress = ggMetrics.progressFraction, ringSize = 50.dp, accentColor = MaterialTheme.colorScheme.secondary)
                      Column(modifier = Modifier.weight(1f)) {
                        Text(gg.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                          "Personal Growth • ${gg.pillar.displayName} • ${gg.streakDays}d streak • ${linkedProjs.size} projects",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      }
                      OutlinedButton(
                        onClick = {
                          editingProject = null
                          defaultProjectGoalId = ""
                          defaultProjectGrowthGoalId = gg.id
                          showProjectEditor = true
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                      ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("Project")
                      }
                    }
                    gg.milestones.take(4).forEach { ms ->
                      Row(
                        modifier = Modifier.fillMaxWidth().clickable { onToggleGrowthGoalMilestone(gg.id, ms.id) }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                      ) {
                        Icon(
                          imageVector = if (ms.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                          tint = if (ms.isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                          ms.title,
                          style = MaterialTheme.typography.bodySmall,
                          textDecoration = if (ms.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        )
                      }
                    }
                    linkedProjs.forEach { proj ->
                      val pM = GoalProjectEngine.computeProjectRollup(proj, visibleTasks, checklistsById)
                      ProjectSummaryRowCard(
                        project = proj,
                        metrics = pM,
                        currencySymbol = currencySymbol,
                        coverState = coverStates[GoalProjectCoverMediaPipeline.targetKeyForProject(proj.id)],
                        showEmptyCoverCta = false,
                        onOpenCoverStudio = {
                          activeCoverStudioTarget = CoverStudioTarget(
                            targetType = GoalCoverTargetType.PROJECT,
                            targetId = proj.id,
                            title = proj.title,
                            subtitle = "Project • ${proj.status.displayName}",
                            project = proj
                          )
                        },
                        onQuickGenerateCover = {
                          onGenerateProjectCover(proj, GoalCoverArtStyle.EDITORIAL_ILLUSTRATION, "")
                        },
                        onTapCoverFullscreen = { cov ->
                          fullscreenCoverPreview = Triple(proj.title, "Project • ${proj.status.displayName}", cov)
                        }
                      ) { selectedProjectId = proj.id }
                    }
                  }
                }
              }
            }
          }

          1 -> {
            // Projects tab with Project Cards vs Timeline Roadmap toggle
            item(key = "projects_view_mode_switcher") {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                FilterChip(
                  selected = projectsSubMode == 0,
                  onClick = { projectsSubMode = 0 },
                  label = { Text("Project Cards (${visibleProjects.size})") },
                  modifier = Modifier.testTag("projects_submode_cards")
                )
                FilterChip(
                  selected = projectsSubMode == 1,
                  onClick = { projectsSubMode = 1 },
                  label = { Text("Timeline Roadmap") },
                  modifier = Modifier.testTag("projects_submode_timeline")
                )
              }
            }
            if (visibleProjects.isEmpty()) {
              item {
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                  Text(
                    "No projects yet. Create a project directly or promote any checklist from the Checklists Hub into a project!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                  )
                }
              }
            } else if (projectsSubMode == 1) {
              item(key = "projects_timeline_section") {
                ProjectsTimelineRoadmapSection(
                  goals = visibleGoals,
                  projects = visibleProjects,
                  tasks = visibleTasks,
                  checklistsById = checklistsById,
                  currencySymbol = currencySymbol,
                  onOpenProject = { proj -> selectedProjectId = proj.id },
                  onToggleTaskDone = onToggleTaskDone
                )
              }
            } else {
              items(visibleProjects, key = { it.id }) { proj ->
                val pMetrics = GoalProjectEngine.computeProjectRollup(proj, visibleTasks, checklistsById)
                ProjectSummaryRowCard(
                  project = proj,
                  metrics = pMetrics,
                  currencySymbol = currencySymbol,
                  coverState = coverStates[GoalProjectCoverMediaPipeline.targetKeyForProject(proj.id)],
                  showEmptyCoverCta = true,
                  onOpenCoverStudio = {
                    activeCoverStudioTarget = CoverStudioTarget(
                      targetType = GoalCoverTargetType.PROJECT,
                      targetId = proj.id,
                      title = proj.title,
                      subtitle = "Project • ${proj.status.displayName}",
                      project = proj
                    )
                  },
                  onQuickGenerateCover = {
                    onGenerateProjectCover(proj, GoalCoverArtStyle.EDITORIAL_ILLUSTRATION, "")
                  },
                  onTapCoverFullscreen = { cov ->
                    fullscreenCoverPreview = Triple(proj.title, "Project • ${proj.status.displayName}", cov)
                  }
                ) { selectedProjectId = proj.id }
              }
            }
          }

          2 -> {
            // Vision Board Gallery showcasing all active Goals & Projects cover artwork
            item(key = "goals_vision_board_tab") {
              GoalsVisionBoardGallerySection(
                goals = visibleGoals,
                projects = visibleProjects,
                tasks = visibleTasks,
                checklistsById = checklistsById,
                coverStates = coverStates,
                onOpenGoal = { goal -> selectedGoalId = goal.id },
                onOpenProject = { proj -> selectedProjectId = proj.id },
                onOpenCoverStudio = { target -> activeCoverStudioTarget = target },
                onGenerateMissingCovers = { style ->
                  onGenerateMissingCovers(visibleGoals, visibleProjects, style)
                },
                onTapImageFullscreen = { title, subtitle, cov ->
                  fullscreenCoverPreview = Triple(title, subtitle, cov)
                }
              )
            }
          }

          3 -> {
            // Unified Hierarchy Tree: Goal -> Milestones & Projects -> Tasks -> Checklists
            item(key = "unified_hierarchy_tree_tab") {
              UnifiedGoalHierarchyTreeSection(
                goals = visibleGoals,
                projects = visibleProjects,
                tasks = visibleTasks,
                checklistsById = checklistsById,
                currencySymbol = currencySymbol,
                onOpenGoal = { goal -> selectedGoalId = goal.id },
                onOpenProject = { proj -> selectedProjectId = proj.id },
                onToggleMilestone = onToggleGoalMilestone,
                onToggleTaskDone = onToggleTaskDone,
                onToggleTaskSubItem = onToggleTaskSubItem,
                onToggleChecklistItem = onToggleChecklistItem,
                onConvertTaskToChecklist = { taskId -> onConvertTaskToChecklist(taskId) },
                onExportProjectAsChecklist = { projId -> onExportProjectAsChecklist(projId, false) },
                onOpenChecklistInHub = onOpenChecklistInHub,
                onOpenWallPosterForChecklist = { chk ->
                  onOpenPosterStudio(chk, false)
                  activePosterChecklistId = chk.id
                },
                onPrintGoalAndChecklistsPacket = onOpenPrintGoalAndChecklistPacket
              )
            }
          }

          4 -> {
            // Smart Today Focus Queue
            item(key = "smart_today_focus_tab") {
              SmartTodayFocusQueueSection(
                focusItems = todayFocusQueue,
                checklistsById = checklistsById,
                onToggleTaskDone = onToggleTaskDone,
                onToggleMilestone = onToggleGoalMilestone,
                onToggleChecklistItem = onToggleChecklistItem,
                onOpenGoalId = { gid -> selectedGoalId = gid },
                onOpenProjectId = { pid -> selectedProjectId = pid },
                onConvertTaskToChecklist = { taskId -> onConvertTaskToChecklist(taskId) },
                onOpenChecklistInHub = onOpenChecklistInHub,
                onOpenWallPosterForChecklist = { chk ->
                  onOpenPosterStudio(chk, false)
                  activePosterChecklistId = chk.id
                }
              )
            }
          }

          else -> {
            // Templates & AI tab
            item {
              Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Gemini AI Goal & Project Planner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  }
                  Text(
                    "Describe any household or personal goal and Gemini will design milestones, projects, budgets, sequenced tasks, and connected habit checklists.",
                    style = MaterialTheme.typography.bodySmall
                  )
                  Button(
                    onClick = { showAiPlanner = true },
                    modifier = Modifier.minimumInteractiveComponentSize()
                  ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Launch AI Goal Planner")
                  }
                }
              }
            }
            items(GoalProjectEngine.builtInGoalBlueprints(), key = { it.id }) { bp ->
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(bp.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                      Text(bp.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    FilledTonalButton(
                      onClick = { onLaunchBlueprint(bp); selectedTab = 0 },
                      modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_launch_bp_${bp.id}")
                    ) {
                      Text("Use Plan")
                    }
                  }
                  Text(
                    "${bp.milestones.size} milestones • ${bp.tasks.size} tasks • Habit checklist included • Est. $currencySymbol${"%.0f".format(bp.suggestedBudget)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                  )
                }
              }
            }
          }
        }

        item { Spacer(Modifier.height(72.dp)) }
      }
    }
  }

  // Dialogs (all using safe-area AdaptiveFormDialog!)
  if (showGoalEditor) {
    GoalEditorDialog(
      existing = editingGoal,
      activeMember = activeMember,
      activeUserUid = activeUserUid,
      onDismiss = { showGoalEditor = false; editingGoal = null },
      onSave = { saved ->
        onSaveGoal(saved)
        showGoalEditor = false
        editingGoal = null
      },
      onDelete = editingGoal?.let { g ->
        {
          onDeleteGoal(g.id)
          if (selectedGoalId == g.id) selectedGoalId = null
          showGoalEditor = false
          editingGoal = null
        }
      }
    )
  }

  if (showProjectEditor) {
    ProjectEditorDialog(
      existing = editingProject,
      defaultGoalId = defaultProjectGoalId,
      defaultGrowthGoalId = defaultProjectGrowthGoalId,
      goals = visibleGoals,
      growthGoals = visibleGrowthGoals,
      familyMembers = familyMembers,
      activeMember = activeMember,
      activeUserUid = activeUserUid,
      currencySymbol = currencySymbol,
      onDismiss = { showProjectEditor = false; editingProject = null },
      onSave = { saved ->
        onSaveProject(saved)
        showProjectEditor = false
        editingProject = null
      },
      onDelete = editingProject?.let { p ->
        {
          onDeleteProject(p.id)
          if (selectedProjectId == p.id) selectedProjectId = null
          showProjectEditor = false
          editingProject = null
        }
      }
    )
  }

  editingTaskProject?.let { proj ->
    TaskEditorDialog(
      existing = editingTask,
      project = proj,
      siblingTasks = visibleTasks.filter { it.projectId == proj.id },
      allTasks = visibleTasks,
      familyMembers = familyMembers,
      activeMember = activeMember,
      activeUserUid = activeUserUid,
      onDismiss = { editingTaskProject = null; editingTask = null },
      onSave = { saved ->
        onSaveTask(saved)
        editingTaskProject = null
        editingTask = null
      },
      onDelete = editingTask?.let { t ->
        {
          onDeleteTask(t.id)
          editingTaskProject = null
          editingTask = null
        }
      }
    )
  }

  expenseTargetProject?.let { proj ->
    ProjectExpenseDialog(
      projectTitle = proj.title,
      currencySymbol = currencySymbol,
      defaultPayerName = activeMember?.name.orEmpty(),
      onDismiss = { expenseTargetProject = null },
      onSave = { exp ->
        onAddProjectExpense(proj.id, exp)
        expenseTargetProject = null
      }
    )
  }

  attachChecklistReq?.let { req ->
    val currentAttachedIds = when (req.targetType) {
      ChecklistLinkTargetType.GOAL -> visibleGoals.firstOrNull { it.id == req.targetId }?.linkedChecklistIds.orEmpty()
      ChecklistLinkTargetType.PROJECT -> visibleProjects.firstOrNull { it.id == req.targetId }?.linkedChecklistIds.orEmpty()
      ChecklistLinkTargetType.TASK -> visibleTasks.firstOrNull { it.id == req.targetId }?.linkedChecklistIds.orEmpty()
    }
    AttachChecklistDialog(
      targetType = req.targetType,
      targetTitle = req.targetTitle,
      targetIsPrivate = req.targetIsPrivate,
      attachedChecklistIds = currentAttachedIds,
      availableChecklists = visibleChecklists,
      onDismiss = { attachChecklistReq = null },
      onToggleAttach = { chkId -> onToggleChecklistAttachment(req.targetType, req.targetId, chkId) },
      onCreateNewAndAttach = { title, rec, items ->
        onCreateAndAttachChecklist(req.targetType, req.targetId, title, rec, items, req.targetIsPrivate)
      }
    )
  }

  if (showAiPlanner) {
    AiGoalPlannerDialog(
      aiState = aiState,
      currencySymbol = currencySymbol,
      onDismiss = { showAiPlanner = false },
      onGenerate = onGenerateAiPlan,
      onAcceptDraft = { draft, includeChecklists ->
        onAcceptAiDraft(draft, includeChecklists)
        showAiPlanner = false
        selectedTab = 0
      },
      onReset = onResetAiState,
      onAcceptAndOpenWallPoster = { draft ->
        onAcceptAiDraft(draft, true)
        showAiPlanner = false
        selectedTab = 0
        val firstChecklist = draft.suggestedChecklists.firstOrNull()
        if (firstChecklist != null) {
          onOpenPosterStudio(firstChecklist, true)
          activePosterChecklistId = firstChecklist.id
        }
      }
    )
  }

  val activePosterChecklist = remember(activePosterChecklistId, visibleChecklists) {
    val id = activePosterChecklistId ?: return@remember null
    visibleChecklists.firstOrNull { it.id == id }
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

  activeCoverStudioTarget?.let { target ->
    val liveGoal = target.goal?.let { g -> visibleGoals.firstOrNull { it.id == g.id } ?: g }
    val liveProject = target.project?.let { p -> visibleProjects.firstOrNull { it.id == p.id } ?: p }
    GoalProjectCoverStudioDialog(
      target = target,
      coverState = coverStates[target.targetKey],
      onGenerateWithStyle = { style, customHint ->
        when (target.targetType) {
          GoalCoverTargetType.GOAL -> liveGoal?.let { onGenerateGoalCover(it, style, customHint) }
          GoalCoverTargetType.PROJECT -> liveProject?.let { onGenerateProjectCover(it, style, customHint) }
        }
      },
      onUploadPhoto = { uri ->
        onUploadCoverPhoto(target.targetType, target.targetId, target.title, uri)
      },
      onRemoveCover = {
        onRemoveCoverArtwork(target.targetType, target.targetId)
      },
      onDismiss = { activeCoverStudioTarget = null }
    )
  }

  fullscreenCoverPreview?.let { (title, subtitle, cov) ->
    FullScreenImageViewerDialog(
      title = title,
      categoryLabel = "${cov.targetType.label} • ${cov.style.displayName}",
      subtitleText = subtitle,
      itemImageModel = Uri.parse(cov.imageUri).path?.let { File(it) } ?: cov.imageUri,
      onDismiss = { fullscreenCoverPreview = null }
    )
  }
}
