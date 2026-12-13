package com.example.familyos.ui.screens

import com.example.familyos.ui.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familyos.domain.RoutineEngine
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdRoutine
import com.example.familyos.model.RoutineAiUiState
import com.example.familyos.model.RoutineApprovalStatus
import com.example.familyos.model.RoutineFocusRunnerState
import com.example.familyos.model.RoutineLiveStepStatus
import com.example.familyos.model.RoutineRunLog
import com.example.familyos.model.RoutineStep
import com.example.familyos.model.RoutineTimeBlock
import com.example.familyos.ui.MainViewModel
import com.example.ui.theme.LocalAppMoodTheme
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.resolveMoodPaletteSpec
import java.time.LocalDate
import java.util.Locale

private enum class RoutineFilterMode(val label: String) {
  ALL("All"),
  MINE("Mine"),
  SHARED("Shared"),
  PRIVATE("Private"),
  SIGN_OFF("Sign-Off")
}

@Composable
fun RoutinesHubScreenHost(
  viewModel: MainViewModel,
  familyMembers: List<FamilyMember>,
  activeMember: FamilyMember?,
  activeUserUid: String,
  isParentOrAdmin: Boolean,
  onBack: () -> Unit
) {
  val routines by viewModel.routines.collectAsStateWithLifecycle()
  val routineRuns by viewModel.routineRuns.collectAsStateWithLifecycle()
  val focusRunnerState by viewModel.routineFocusRunnerState.collectAsStateWithLifecycle()
  val routineAiState by viewModel.routineAiState.collectAsStateWithLifecycle()

  val recipes by viewModel.recipes.collectAsStateWithLifecycle()
  val plannedMeals by viewModel.plannedMeals.collectAsStateWithLifecycle()
  val chores by viewModel.chores.collectAsStateWithLifecycle()
  val maintenanceTasks by viewModel.maintenanceTasks.collectAsStateWithLifecycle()
  val bodyCareRoutines by viewModel.bodyCareRoutines.collectAsStateWithLifecycle()
  val outfitPlans by viewModel.outfitPlans.collectAsStateWithLifecycle()
  val growthGoals by viewModel.growthGoals.collectAsStateWithLifecycle()
  val studyAreas by viewModel.studyAreas.collectAsStateWithLifecycle()
  val projectTasks by viewModel.projectTasks.collectAsStateWithLifecycle()
  val checklists by viewModel.checklists.collectAsStateWithLifecycle()
  val relationshipPeople by viewModel.relationshipPeople.collectAsStateWithLifecycle()
  val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()

  val targetCatalog = remember(
    plannedMeals, recipes, chores, maintenanceTasks, bodyCareRoutines, outfitPlans,
    growthGoals, studyAreas, projectTasks, checklists, relationshipPeople, calendarEvents
  ) {
    RoutineTargetCatalog(
      plannedMeals = plannedMeals,
      recipesById = recipes.associateBy { it.id },
      chores = chores,
      maintenanceTasks = maintenanceTasks,
      bodyCareRoutines = bodyCareRoutines,
      outfitPlans = outfitPlans,
      growthGoals = growthGoals,
      studyAreas = studyAreas,
      projectTasks = projectTasks,
      checklists = checklists,
      relationshipPeople = relationshipPeople,
      calendarEvents = calendarEvents
    )
  }

  RoutinesHubScreen(
    routines = routines,
    routineRuns = routineRuns,
    focusRunnerState = focusRunnerState,
    aiState = routineAiState,
    familyMembers = familyMembers,
    activeMember = activeMember,
    activeUserUid = activeUserUid,
    isParentOrAdmin = isParentOrAdmin,
    targetCatalog = targetCatalog,
    onBack = onBack,
    onSaveRoutine = { viewModel.saveRoutine(it) },
    onDeleteRoutine = { viewModel.deleteRoutine(it) },
    onTogglePin = { viewModel.toggleRoutinePin(it) },
    onToggleStep = { rid, sid -> viewModel.toggleRoutineStep(rid, sid) },
    onResetRoutine = { viewModel.resetRoutine(it) },
    onLaunchTemplate = { viewModel.launchRoutineTemplate(it) },
    onSaveAsTemplate = { viewModel.saveRoutineAsTemplate(it) },
    onApproveRoutine = { rid, note -> viewModel.approveRoutine(rid, note) },
    onRequestRevision = { rid, note -> viewModel.requestRoutineRevision(rid, note) },
    onStartFocusRunner = { rid -> viewModel.startRoutineFocusRunner(rid) },
    onDismissFocusRunner = { viewModel.dismissRoutineFocusRunner() },
    onToggleRunnerPlayPause = { viewModel.toggleRoutineRunnerPlayPause() },
    onAddRunnerMinute = { viewModel.addRoutineRunnerMinute() },
    onResetRunnerTimer = { viewModel.resetRoutineRunnerTimer() },
    onSelectRunnerStep = { viewModel.selectRoutineRunnerStep(it) },
    onCompleteRunnerStep = { viewModel.completeRoutineRunnerStepAndAdvance() },
    onFinishRunnerSession = { viewModel.finishRoutineRunnerSession() },
    resolveStepStatus = { viewModel.resolveRoutineStepLiveStatus(it) },
    onTriggerLinkedAction = { viewModel.triggerRoutineStepLinkedAction(it) },
    onGenerateWithAi = { prompt, block, priv -> viewModel.generateRoutineWithAi(prompt, block, priv) },
    onAcceptAiDraft = { viewModel.acceptAiRoutineDraft(it) },
    onResetAiState = { viewModel.resetRoutineAiState() },
    onOpenPrintRoutines = { focusedId -> viewModel.openQuickPrintForRoutines(focusedId) }
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutinesHubScreen(
  routines: List<HouseholdRoutine>,
  routineRuns: List<RoutineRunLog>,
  focusRunnerState: RoutineFocusRunnerState?,
  aiState: RoutineAiUiState,
  familyMembers: List<FamilyMember>,
  activeMember: FamilyMember?,
  activeUserUid: String,
  isParentOrAdmin: Boolean,
  targetCatalog: RoutineTargetCatalog = RoutineTargetCatalog(),
  onBack: () -> Unit,
  onSaveRoutine: (HouseholdRoutine) -> Unit,
  onDeleteRoutine: (String) -> Unit,
  onTogglePin: (HouseholdRoutine) -> Unit,
  onToggleStep: (routineId: String, stepId: String) -> Unit,
  onResetRoutine: (String) -> Unit,
  onLaunchTemplate: (HouseholdRoutine) -> Unit,
  onSaveAsTemplate: (HouseholdRoutine) -> Unit,
  onApproveRoutine: (routineId: String, note: String) -> Unit,
  onRequestRevision: (routineId: String, note: String) -> Unit,
  onStartFocusRunner: (String) -> Unit,
  onDismissFocusRunner: () -> Unit,
  onToggleRunnerPlayPause: () -> Unit,
  onAddRunnerMinute: () -> Unit,
  onResetRunnerTimer: () -> Unit,
  onSelectRunnerStep: (Int) -> Unit,
  onCompleteRunnerStep: () -> Unit,
  onFinishRunnerSession: () -> Unit,
  resolveStepStatus: (RoutineStep) -> RoutineLiveStepStatus,
  onTriggerLinkedAction: (RoutineStep) -> Unit,
  onGenerateWithAi: (prompt: String, preferredBlock: RoutineTimeBlock?, privateItem: Boolean) -> Unit,
  onAcceptAiDraft: (HouseholdRoutine) -> Unit,
  onResetAiState: () -> Unit,
  onOpenPrintRoutines: (String?) -> Unit
) {
  BackHandler(onBack = onBack)

  val mood = resolveMoodPaletteSpec(LocalAppMoodTheme.current, LocalIsDarkTheme.current)
  var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0: Today, 1: All, 2: Blueprints & AI, 3: History
  var filterMode by rememberSaveable { mutableStateOf(RoutineFilterMode.ALL) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var showEditorDialog by remember { mutableStateOf(false) }
  var editingRoutine by remember { mutableStateOf<HouseholdRoutine?>(null) }
  var showAiDialog by remember { mutableStateOf(false) }

  val visibleRoutines = remember(routines, activeUserUid, activeMember?.id) {
    routines.filter { !it.archived && it.isVisibleTo(activeUserUid, activeMember?.id) }
  }
  val activeRoutines = remember(visibleRoutines) {
    visibleRoutines.filter { !it.isTemplate }
      .sortedWith(
        compareByDescending<HouseholdRoutine> { it.pinned }
          .thenBy { it.timeBlock.ordinal }
          .thenBy { it.scheduledTime }
      )
  }
  val todayDate = remember { LocalDate.now() }
  val todayScheduledRoutines = remember(activeRoutines, todayDate) {
    activeRoutines.filter { RoutineEngine.isScheduledForDate(it, todayDate) }
  }
  val customTemplates = remember(visibleRoutines) {
    visibleRoutines.filter { it.isTemplate }
  }
  val builtInTemplates = remember { RoutineEngine.builtInBlueprints() }
  val visibleRuns = remember(routineRuns, activeUserUid) {
    routineRuns.filter { !it.privateItem || it.ownerUid.isBlank() || it.ownerUid == activeUserUid }
  }

  val filteredAllRoutines = remember(activeRoutines, filterMode, searchQuery, activeMember?.id) {
    val q = searchQuery.trim().lowercase(Locale.US)
    activeRoutines.filter { rtn ->
      val matchesFilter = when (filterMode) {
        RoutineFilterMode.ALL -> true
        RoutineFilterMode.MINE -> rtn.ownerMemberId == activeMember?.id ||
          (activeMember?.id?.let { it in rtn.assignedMemberIds } == true)
        RoutineFilterMode.SHARED -> !rtn.privateItem
        RoutineFilterMode.PRIVATE -> rtn.privateItem
        RoutineFilterMode.SIGN_OFF -> rtn.approvalStatus == RoutineApprovalStatus.AWAITING_APPROVAL
      }
      val matchesQuery = q.isBlank() ||
        rtn.title.lowercase(Locale.US).contains(q) ||
        rtn.description.lowercase(Locale.US).contains(q) ||
        rtn.steps.any { it.title.lowercase(Locale.US).contains(q) }
      matchesFilter && matchesQuery
    }
  }

  val todayStepsTotal = remember(todayScheduledRoutines) { todayScheduledRoutines.sumOf { it.totalStepCount } }
  val todayStepsDone = remember(todayScheduledRoutines) { todayScheduledRoutines.sumOf { it.completedStepCount } }
  val todayProgress = if (todayStepsTotal == 0) 0f else todayStepsDone.toFloat() / todayStepsTotal.toFloat()
  val topStreak = remember(activeRoutines) { activeRoutines.maxOfOrNull { maxOf(it.streakCount, it.bestStreakCount) } ?: 0 }
  val pendingApprovalsCount = remember(activeRoutines) {
    activeRoutines.count { it.approvalStatus == RoutineApprovalStatus.AWAITING_APPROVAL }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("routines_hub_screen"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item(key = "routines_hero") {
      RoutineHeroHeader(
        mood = mood,
        scheduledTodayCount = todayScheduledRoutines.size,
        activeRoutinesCount = activeRoutines.size,
        overallProgress = todayProgress,
        topStreak = topStreak,
        pendingApprovalsCount = pendingApprovalsCount,
        onBack = onBack,
        onNewRoutine = {
          editingRoutine = null
          showEditorDialog = true
        },
        onOpenAiArchitect = { showAiDialog = true },
        onOpenPrint = { onOpenPrintRoutines(null) },
        onFilterNeedsApproval = {
          selectedTab = 1
          filterMode = RoutineFilterMode.SIGN_OFF
        }
      )
    }

    item(key = "routines_tabs") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        val tabs = listOf(
          Triple(0, "Today (${todayScheduledRoutines.size})", Icons.Default.Today),
          Triple(1, "All Routines (${activeRoutines.size})", Icons.Default.Schedule),
          Triple(2, "Blueprints & AI (${customTemplates.size + builtInTemplates.size})", Icons.Default.ViewModule),
          Triple(3, "History & Streaks (${visibleRuns.size})", Icons.Default.History)
        )
        tabs.forEach { (idx, label, icon) ->
          FilterChip(
            selected = selectedTab == idx,
            onClick = { onSelectTabAndReset(idx) { selectedTab = it } },
            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text(label, maxLines = 1) },
            modifier = Modifier
              .heightIn(min = 44.dp)
              .testTag("tab_routines_$idx")
          )
        }
      }
    }

    when (selectedTab) {
      // TAB 0: TODAY BY TIME-OF-DAY BLOCK
      0 -> {
        if (todayScheduledRoutines.isEmpty()) {
          item(key = "today_empty") {
            RoutineEmptyStateCard(
              title = "No routines scheduled for today",
              subtitle = "Build a custom routine linking Kitchen, Chores, Body Care & Library—or launch one of our ready-made blueprints.",
              primaryLabel = "Create Routine",
              onPrimary = {
                editingRoutine = null
                showEditorDialog = true
              },
              secondaryLabel = "Browse Blueprints",
              onSecondary = { selectedTab = 2 }
            )
          }
        } else {
          RoutineTimeBlock.entries.forEach { block ->
            val blockRoutines = todayScheduledRoutines.filter { it.timeBlock == block }
            if (blockRoutines.isNotEmpty()) {
              item(key = "block_header_${block.name}") {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = block.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                  )
                  Text(
                    text = block.windowHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
              items(blockRoutines, key = { "today_${it.id}" }) { routine ->
                RoutineOrchestratorCard(
                  routine = routine,
                  mood = mood,
                  isParentOrAdmin = isParentOrAdmin,
                  defaultExpanded = !routine.isAllStepsComplete,
                  showManagementActions = false,
                  resolveStepStatus = resolveStepStatus,
                  onStartRunner = { onStartFocusRunner(routine.id) },
                  onToggleStep = { sid -> onToggleStep(routine.id, sid) },
                  onTriggerLinkedAction = onTriggerLinkedAction,
                  onResetRoutine = { onResetRoutine(routine.id) },
                  onTogglePin = { onTogglePin(routine) },
                  onEdit = {
                    editingRoutine = routine
                    showEditorDialog = true
                  },
                  onSaveAsBlueprint = { onSaveAsTemplate(routine) },
                  onPrintSingle = { onOpenPrintRoutines(routine.id) },
                  onDelete = { onDeleteRoutine(routine.id) },
                  onApprove = { note -> onApproveRoutine(routine.id, note) },
                  onRequestRevision = { note -> onRequestRevision(routine.id, note) }
                )
              }
            }
          }
        }
      }

      // TAB 1: ALL ROUTINES MANAGEMENT & FILTERS
      1 -> {
        item(key = "all_routines_search") {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
              trailingIcon = if (searchQuery.isNotBlank()) {
                {
                  IconButton(onClick = { searchQuery = "" }) {
                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                  }
                }
              } else null,
              placeholder = { Text("Search routines or steps…") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("input_search_routines")
            )
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              RoutineFilterMode.entries.forEach { mode ->
                FilterChip(
                  selected = filterMode == mode,
                  onClick = { filterMode = mode },
                  label = { Text(mode.label) }
                )
              }
            }
          }
        }

        if (filteredAllRoutines.isEmpty()) {
          item(key = "all_empty") {
            RoutineEmptyStateCard(
              title = "No routines match this filter",
              subtitle = "Try clearing search filters, adding a new routine, or asking Gemini AI Architect to build one.",
              primaryLabel = "Create Routine",
              onPrimary = {
                editingRoutine = null
                showEditorDialog = true
              },
              secondaryLabel = "AI Architect",
              onSecondary = { showAiDialog = true }
            )
          }
        } else {
          items(filteredAllRoutines, key = { "all_${it.id}" }) { routine ->
            RoutineOrchestratorCard(
              routine = routine,
              mood = mood,
              isParentOrAdmin = isParentOrAdmin,
              defaultExpanded = false,
              showManagementActions = true,
              resolveStepStatus = resolveStepStatus,
              onStartRunner = { onStartFocusRunner(routine.id) },
              onToggleStep = { sid -> onToggleStep(routine.id, sid) },
              onTriggerLinkedAction = onTriggerLinkedAction,
              onResetRoutine = { onResetRoutine(routine.id) },
              onTogglePin = { onTogglePin(routine) },
              onEdit = {
                editingRoutine = routine
                showEditorDialog = true
              },
              onSaveAsBlueprint = { onSaveAsTemplate(routine) },
              onPrintSingle = { onOpenPrintRoutines(routine.id) },
              onDelete = { onDeleteRoutine(routine.id) },
              onApprove = { note -> onApproveRoutine(routine.id, note) },
              onRequestRevision = { note -> onRequestRevision(routine.id, note) }
            )
          }
        }
      }

      // TAB 2: BLUEPRINTS & AI ARCHITECT
      2 -> {
        item(key = "ai_routine_spotlight") {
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
                  text = "Design a custom cross-system routine",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.ExtraBold
                )
                Text(
                  text = "Describe your morning, dinner, study, or weekend flow and Gemini links your household apps automatically.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Button(
                onClick = { showAiDialog = true },
                modifier = Modifier
                  .heightIn(min = 44.dp)
                  .testTag("btn_ai_routine_card_open")
              ) {
                Text("Build")
              }
            }
          }
        }

        if (customTemplates.isNotEmpty()) {
          item(key = "custom_routine_tpl_heading") {
            Text(
              text = "Saved Family Blueprints (${customTemplates.size})",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.ExtraBold
            )
          }
          items(customTemplates, key = { it.id }) { tpl ->
            RoutineBlueprintCard(
              template = tpl,
              isBuiltIn = false,
              onUseBlueprint = {
                onLaunchTemplate(tpl)
                selectedTab = 0
              },
              onDelete = { onDeleteRoutine(tpl.id) }
            )
          }
        }

        item(key = "builtin_routine_tpl_heading") {
          Text(
            text = "Household Starter Blueprints",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold
          )
        }
        items(builtInTemplates, key = { it.id }) { tpl ->
          RoutineBlueprintCard(
            template = tpl,
            isBuiltIn = true,
            onUseBlueprint = {
              onLaunchTemplate(tpl)
              selectedTab = 0
            },
            onDelete = null
          )
        }
      }

      // TAB 3: HISTORY & STREAKS
      3 -> {
        val streakLeaders = activeRoutines.filter { it.bestStreakCount > 0 || it.streakCount > 0 }
          .sortedByDescending { maxOf(it.bestStreakCount, it.streakCount) }
        if (streakLeaders.isNotEmpty()) {
          item(key = "streak_leaders_strip") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              streakLeaders.take(5).forEach { leader ->
                StatusBadgePill(
                  text = "${leader.title}: ${leader.streakCount}d (best ${leader.bestStreakCount}d)",
                  icon = Icons.Default.LocalFireDepartment,
                  containerColor = mood.choresAccent.copy(alpha = 0.16f),
                  contentColor = mood.choresAccent
                )
              }
            }
          }
        }

        if (visibleRuns.isEmpty()) {
          item(key = "runs_empty") {
            RoutineEmptyStateCard(
              title = "No routine runs logged yet",
              subtitle = "Complete a routine in the Focus Runner or check off all steps to record completion streaks and reward points here.",
              primaryLabel = "Go to Today",
              onPrimary = { selectedTab = 0 }
            )
          }
        } else {
          items(visibleRuns, key = { it.id }) { run ->
            RoutineHistoryRunCard(
              run = run,
              sageAccent = mood.sageAccent,
              onReRun = {
                val target = activeRoutines.firstOrNull { it.id == run.routineId }
                if (target != null) {
                  onResetRoutine(target.id)
                  onStartFocusRunner(target.id)
                } else {
                  selectedTab = 0
                }
              }
            )
          }
        }
      }
    }

    item(key = "routines_bottom_pad") {
      Spacer(modifier = Modifier.height(72.dp))
    }
  }

  val activeRunnerRoutine = remember(focusRunnerState?.routineId, visibleRoutines) {
    focusRunnerState?.routineId?.let { id -> visibleRoutines.firstOrNull { it.id == id } }
  }
  if (focusRunnerState != null && activeRunnerRoutine != null) {
    RoutineFocusRunnerDialog(
      routine = activeRunnerRoutine,
      runnerState = focusRunnerState,
      sageAccent = mood.sageAccent,
      resolveStepStatus = resolveStepStatus,
      onTriggerLinkedAction = onTriggerLinkedAction,
      onTogglePlayPause = onToggleRunnerPlayPause,
      onAddMinute = onAddRunnerMinute,
      onResetStepTimer = onResetRunnerTimer,
      onSelectStep = onSelectRunnerStep,
      onCompleteStepAndAdvance = onCompleteRunnerStep,
      onFinishSession = onFinishRunnerSession,
      onDismiss = onDismissFocusRunner
    )
  }

  if (showEditorDialog) {
    RoutineEditorDialog(
      existing = editingRoutine,
      familyMembers = familyMembers,
      activeMember = activeMember,
      activeUserUid = activeUserUid,
      targetCatalog = targetCatalog,
      onSave = { saved ->
        onSaveRoutine(saved)
        showEditorDialog = false
        editingRoutine = null
      },
      onDelete = editingRoutine?.let { existing ->
        { id ->
          onDeleteRoutine(id)
          showEditorDialog = false
          editingRoutine = null
        }
      },
      onDismiss = {
        showEditorDialog = false
        editingRoutine = null
      }
    )
  }

  if (showAiDialog) {
    AiRoutineArchitectDialog(
      aiState = aiState,
      onGenerate = onGenerateWithAi,
      onAcceptDraft = { draft ->
        onAcceptAiDraft(draft)
        selectedTab = 0
        showAiDialog = false
      },
      onResetAiState = onResetAiState,
      onDismiss = { showAiDialog = false }
    )
  }
}

private inline fun onSelectTabAndReset(idx: Int, assign: (Int) -> Unit) {
  assign(idx)
}
