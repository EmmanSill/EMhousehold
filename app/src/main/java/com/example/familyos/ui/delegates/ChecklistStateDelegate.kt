package com.example.familyos.ui.delegates

import android.app.Application
import android.net.Uri
import com.example.familyos.data.remote.HouseholdWorkspaceSyncRepository
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.domain.AiChecklistEngine
import com.example.familyos.domain.ChecklistEngine
import com.example.familyos.domain.GoalProjectEngine
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.AuthSessionState
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.ChecklistAiUiState
import com.example.familyos.model.ChecklistApprovalStatus
import com.example.familyos.model.ChecklistItem
import com.example.familyos.model.ChecklistRunLog
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GoalProject
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdGoal
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.StudyArea
import com.example.familyos.model.UnifiedSpaceChecklistCard
import com.example.familyos.model.UnifiedSpaceChecklistSource
import com.example.familyos.model.WardrobeCapsule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Modular state-holder delegate for the FamilyOS Unified Checklist System.
 * Manages custom household & private checklists, reusable templates, auto-reset cycles,
 * instant undo reset snapshots, completion logs + parent sign-off points, federated space
 * step toggling, and Firebase AI Logic prompt/photo checklist generation.
 */
class ChecklistStateDelegate(
  private val application: Application,
  private val scope: CoroutineScope,
  private val repository: MealPlanningRepository,
  private val workspaceSyncRepo: HouseholdWorkspaceSyncRepository,
  private val authSessionState: StateFlow<AuthSessionState>,
  private val activePersonId: StateFlow<String>,
  private val familyMembers: StateFlow<List<FamilyMember>>,
  private val chores: StateFlow<List<HouseholdChore>>,
  private val bodyCareRoutines: StateFlow<List<BodyCareRoutine>>,
  private val groceryItems: StateFlow<List<GroceryItem>>,
  private val maintenanceTasks: StateFlow<List<MaintenanceTask>>,
  private val wardrobeCapsules: StateFlow<List<WardrobeCapsule>>,
  private val studyAreas: StateFlow<List<StudyArea>>,
  private val householdGoals: StateFlow<List<HouseholdGoal>>,
  private val goalProjects: StateFlow<List<GoalProject>>,
  private val projectTasks: StateFlow<List<ProjectTask>>,
  private val currentActorAttribution: () -> Triple<String, String, String>,
  private val onAwardChecklistPoints: (memberId: String, memberName: String, checklistTitle: String, points: Int) -> Unit,
  private val onToggleChoreStep: (HouseholdChore, String) -> Unit,
  private val onToggleBodyCareStep: (BodyCareRoutine, String) -> Unit,
  private val onToggleGroceryPurchased: (String) -> Unit,
  private val onToggleMaintenanceComplete: (MaintenanceTask) -> Unit,
  private val onSaveWardrobeCapsule: (WardrobeCapsule) -> Unit,
  private val onSaveStudyArea: (StudyArea) -> Unit,
  private val onToggleProjectTaskDone: (String) -> Unit,
  private val onToggleGoalMilestone: (goalId: String, milestoneId: String) -> Unit,
  private val showBanner: (String) -> Unit,
  private val launchCloudSync: (
    clearQueueEntities: List<Pair<String, String>>,
    activityCategory: ActivityCategory?,
    activityAction: ActivityAction,
    activitySummary: String?,
    activityDeepLink: String?,
    block: suspend (householdId: String, memberUids: List<String>) -> Unit
  ) -> Unit,
  private val onChecklistNewlyCompleted: (HouseholdChecklist) -> Unit = {}
) {

  val checklists: StateFlow<List<HouseholdChecklist>> =
    combine(repository.checklists, activePersonId, authSessionState) { lists, memberId, auth ->
      val uid = (auth as? AuthSessionState.SignedIn)?.uid.orEmpty()
      lists.filter { it.isVisibleTo(uid, memberId) }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val checklistRuns: StateFlow<List<ChecklistRunLog>> =
    combine(repository.checklistRuns, authSessionState) { runs, auth ->
      val uid = (auth as? AuthSessionState.SignedIn)?.uid.orEmpty()
      runs.filter { !it.privateItem || it.ownerUid.isBlank() || it.ownerUid == uid }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  @Suppress("UNCHECKED_CAST")
  val unifiedSpaceChecklists: StateFlow<List<UnifiedSpaceChecklistCard>> =
    combine(
      combine(
        chores,
        bodyCareRoutines,
        groceryItems,
        maintenanceTasks,
        wardrobeCapsules,
        studyAreas
      ) { values ->
        ChecklistEngine.buildUnifiedSpaceFeed(
          chores = values[0] as List<HouseholdChore>,
          routines = values[1] as List<BodyCareRoutine>,
          groceries = values[2] as List<GroceryItem>,
          maintenanceTasks = values[3] as List<MaintenanceTask>,
          capsules = values[4] as List<WardrobeCapsule>,
          studyAreas = values[5] as List<StudyArea>
        )
      },
      combine(
        householdGoals,
        goalProjects,
        projectTasks,
        authSessionState,
        activePersonId
      ) { goals, projects, tasks, auth, memberId ->
        val uid = (auth as? AuthSessionState.SignedIn)?.uid.orEmpty()
        GoalProjectEngine.buildUnifiedSpaceChecklistCards(
          goals = goals,
          projects = projects,
          tasks = tasks,
          currentUid = uid,
          currentMemberId = memberId
        )
      }
    ) { spaceCards, goalCards ->
      goalCards + spaceCards
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _aiState = MutableStateFlow<ChecklistAiUiState>(ChecklistAiUiState.Idle)
  val aiState: StateFlow<ChecklistAiUiState> = _aiState.asStateFlow()

  private val _posterUiState = MutableStateFlow<com.example.familyos.model.ChecklistPosterUiState>(
    com.example.familyos.model.ChecklistPosterUiState.Idle
  )
  val posterUiState: StateFlow<com.example.familyos.model.ChecklistPosterUiState> = _posterUiState.asStateFlow()

  private val _newlySavedChecklistForPosterPrompt = MutableStateFlow<HouseholdChecklist?>(null)
  val newlySavedChecklistForPosterPrompt: StateFlow<HouseholdChecklist?> =
    _newlySavedChecklistForPosterPrompt.asStateFlow()

  private val _undoResetChecklistId = MutableStateFlow<String?>(null)
  val undoResetChecklistId: StateFlow<String?> = _undoResetChecklistId.asStateFlow()

  private val _focusedPrintChecklistId = MutableStateFlow<String?>(null)
  val focusedPrintChecklistId: StateFlow<String?> = _focusedPrintChecklistId.asStateFlow()

  private val _deepLinkSelectedChecklistId = MutableStateFlow<String?>(null)
  val deepLinkSelectedChecklistId: StateFlow<String?> = _deepLinkSelectedChecklistId.asStateFlow()

  private var preResetSnapshot: HouseholdChecklist? = null
  private var aiGenerationJob: Job? = null
  private var posterGenerationJob: Job? = null

  fun setFocusedPrintChecklistId(checklistId: String?) {
    _focusedPrintChecklistId.value = checklistId
  }

  fun setDeepLinkSelectedChecklistId(checklistId: String?) {
    _deepLinkSelectedChecklistId.value = checklistId
  }

  fun consumeDeepLinkSelectedChecklistId() {
    _deepLinkSelectedChecklistId.value = null
  }

  /**
   * Evaluates all stored recurring checklists against today's cycle key and auto-resets
   * any whose cycle has rolled over (archiving a run log if progress was recorded).
   */
  fun evaluateAutoResets() {
    scope.launch {
      val stored = repository.getCurrentChecklistsSnapshot()
      val (_, memberId, actorName) = currentActorAttribution()
      var resetCount = 0
      stored.forEach { list ->
        if (ChecklistEngine.shouldAutoReset(list)) {
          val resetTransition = ChecklistEngine.resetChecklistForCycle(
            checklist = list,
            actorMemberId = memberId,
            actorName = actorName,
            reasonNote = "Automatic cycle reset"
          )
          repository.saveChecklist(resetTransition.checklist)
          resetTransition.runLog?.let { archivedRun ->
            repository.saveChecklistRun(archivedRun)
            syncRun(archivedRun)
          }
          syncChecklist(resetTransition.checklist, recordActivity = false)
          resetCount++
        }
      }
      if (resetCount > 0) {
        showBanner("Auto-reset $resetCount recurring ${if (resetCount == 1) "checklist" else "checklists"} for the new cycle.")
      }
    }
  }

  fun saveChecklist(checklist: HouseholdChecklist) {
    val (uid, memberId, actorName) = currentActorAttribution()
    val enriched = checklist.copy(
      ownerUid = checklist.ownerUid.ifBlank { uid },
      ownerMemberId = checklist.ownerMemberId.ifBlank { memberId },
      ownerMemberName = checklist.ownerMemberName.ifBlank { actorName },
      createdByMemberId = checklist.createdByMemberId.ifBlank { memberId },
      createdByName = checklist.createdByName.ifBlank { actorName },
      lastResetCycleKey = checklist.lastResetCycleKey.ifBlank {
        ChecklistEngine.currentCycleKey(checklist.recurrence)
      },
      updatedAtMillis = System.currentTimeMillis()
    )
    scope.launch {
      val isNewChecklist = repository.getCurrentChecklistsSnapshot().none { it.id == enriched.id }
      repository.saveChecklist(enriched)
      syncChecklist(
        checklist = enriched,
        recordActivity = true,
        action = if (isNewChecklist) ActivityAction.ADDED else ActivityAction.UPDATED,
        summary = "Saved checklist '${enriched.title}'"
      )
      if (!enriched.isTemplate && (isNewChecklist || !com.example.familyos.domain.ChecklistPosterMediaPipeline.hasGeneratedPoster(application, enriched.id, enriched.title))) {
        _newlySavedChecklistForPosterPrompt.value = enriched
      }
      showBanner("Saved checklist '${enriched.title}'.")
    }
  }

  fun deleteChecklist(checklistId: String) {
    scope.launch {
      val existing = repository.getCurrentChecklistsSnapshot().firstOrNull { it.id == checklistId }
      repository.deleteChecklist(checklistId)
      if (preResetSnapshot?.id == checklistId) {
        preResetSnapshot = null
        _undoResetChecklistId.value = null
      }
      launchCloudSync(
        listOf("CHECKLIST" to checklistId),
        ActivityCategory.CHECKLIST,
        ActivityAction.DELETED,
        "Deleted checklist '${existing?.title ?: "Checklist"}'",
        "familyos://checklists"
      ) { hid, _ ->
        workspaceSyncRepo.deleteChecklist(hid, checklistId).getOrThrow()
      }
      showBanner("Deleted checklist.")
    }
  }

  fun toggleChecklistItem(checklistId: String, itemId: String) {
    val (uid, memberId, actorName) = currentActorAttribution()
    scope.launch {
      val current = repository.getCurrentChecklistsSnapshot().firstOrNull { it.id == checklistId } ?: return@launch
      val transition = ChecklistEngine.toggleItem(
        checklist = current,
        itemId = itemId,
        actorMemberId = memberId,
        actorName = actorName
      )
      val enriched = transition.checklist.copy(
        ownerUid = transition.checklist.ownerUid.ifBlank { uid }
      )
      repository.saveChecklist(enriched)
      syncChecklist(
        checklist = enriched,
        recordActivity = transition.newlyCompleted,
        action = if (transition.newlyCompleted) ActivityAction.COMPLETED else ActivityAction.UPDATED,
        summary = if (transition.newlyCompleted) {
          "Completed checklist '${enriched.title}'"
        } else {
          "Updated '${enriched.title}'"
        }
      )
      transition.runLog?.let { run ->
        val enrichedRun = run.copy(ownerUid = run.ownerUid.ifBlank { uid })
        repository.saveChecklistRun(enrichedRun)
        syncRun(enrichedRun)
      }
      if (transition.pointsAwarded > 0) {
        onAwardChecklistPoints(memberId, actorName, enriched.title, transition.pointsAwarded)
        showBanner("Checklist complete! +${transition.pointsAwarded} pts awarded to $actorName.")
      } else if (transition.newlyCompleted && enriched.approvalStatus == ChecklistApprovalStatus.AWAITING_APPROVAL) {
        showBanner("All items done! '${enriched.title}' submitted for parent sign-off.")
      } else if (transition.newlyCompleted) {
        showBanner("Completed '${enriched.title}'!")
      }
      if (transition.newlyCompleted) {
        onChecklistNewlyCompleted(enriched)
      }
    }
  }

  fun toggleChecklistSubItem(checklistId: String, itemId: String, subItemId: String) {
    val (uid, memberId, actorName) = currentActorAttribution()
    scope.launch {
      val current = repository.getCurrentChecklistsSnapshot().firstOrNull { it.id == checklistId } ?: return@launch
      val transition = ChecklistEngine.toggleSubItem(
        checklist = current,
        itemId = itemId,
        subItemId = subItemId,
        actorMemberId = memberId,
        actorName = actorName
      )
      val enriched = transition.checklist.copy(ownerUid = transition.checklist.ownerUid.ifBlank { uid })
      repository.saveChecklist(enriched)
      syncChecklist(enriched, recordActivity = transition.newlyCompleted)
      transition.runLog?.let { run ->
        val enrichedRun = run.copy(ownerUid = run.ownerUid.ifBlank { uid })
        repository.saveChecklistRun(enrichedRun)
        syncRun(enrichedRun)
      }
      if (transition.pointsAwarded > 0) {
        onAwardChecklistPoints(memberId, actorName, enriched.title, transition.pointsAwarded)
        showBanner("Checklist complete! +${transition.pointsAwarded} pts awarded to $actorName.")
      }
      if (transition.newlyCompleted) {
        onChecklistNewlyCompleted(enriched)
      }
    }
  }

  fun quickAddItem(checklistId: String, sectionId: String, title: String) {
    val cleanTitle = title.trim()
    if (cleanTitle.isBlank()) return
    scope.launch {
      val current = repository.getCurrentChecklistsSnapshot().firstOrNull { it.id == checklistId } ?: return@launch
      val targetSectionId = sectionId.ifBlank { current.sections.firstOrNull()?.id ?: "sec_default" }
      val newItem = ChecklistItem(
        id = "chk_item_${UUID.randomUUID().toString().take(8)}",
        sectionId = targetSectionId,
        title = cleanTitle,
        sortOrder = current.items.size
      )
      val updated = current.copy(
        items = current.items + newItem,
        approvalStatus = if (current.approvalStatus == ChecklistApprovalStatus.APPROVED) {
          ChecklistApprovalStatus.NONE
        } else {
          current.approvalStatus
        },
        updatedAtMillis = System.currentTimeMillis()
      )
      repository.saveChecklist(updated)
      syncChecklist(updated, recordActivity = false)
    }
  }

  fun attachPhotoProof(checklistId: String, itemId: String, savedUri: String) {
    if (savedUri.isBlank()) return
    scope.launch {
      val current = repository.getCurrentChecklistsSnapshot().firstOrNull { it.id == checklistId } ?: return@launch
      val updatedItems = current.items.map { item ->
        if (item.id == itemId) item.copy(photoProofUri = savedUri) else item
      }
      val updated = current.copy(items = updatedItems, updatedAtMillis = System.currentTimeMillis())
      repository.saveChecklist(updated)
      syncChecklist(updated, recordActivity = false)
      showBanner("Photo proof attached.")
    }
  }

  fun saveEditedItem(checklistId: String, item: ChecklistItem) {
    scope.launch {
      val current = repository.getCurrentChecklistsSnapshot().firstOrNull { it.id == checklistId } ?: return@launch
      val exists = current.items.any { it.id == item.id }
      val updatedItems = if (exists) {
        current.items.map { if (it.id == item.id) item else it }
      } else {
        current.items + item.copy(sortOrder = current.items.size)
      }
      val updated = current.copy(items = updatedItems, updatedAtMillis = System.currentTimeMillis())
      repository.saveChecklist(updated)
      syncChecklist(updated, recordActivity = false)
    }
  }

  fun deleteItem(checklistId: String, itemId: String) {
    scope.launch {
      val current = repository.getCurrentChecklistsSnapshot().firstOrNull { it.id == checklistId } ?: return@launch
      val updated = current.copy(
        items = current.items.filterNot { it.id == itemId },
        updatedAtMillis = System.currentTimeMillis()
      )
      repository.saveChecklist(updated)
      syncChecklist(updated, recordActivity = false)
    }
  }

  fun resetChecklist(checklistId: String) {
    val (uid, memberId, actorName) = currentActorAttribution()
    scope.launch {
      val current = repository.getCurrentChecklistsSnapshot().firstOrNull { it.id == checklistId } ?: return@launch
      preResetSnapshot = current
      _undoResetChecklistId.value = checklistId
      val resetTransition = ChecklistEngine.resetChecklistForCycle(
        checklist = current,
        actorMemberId = memberId,
        actorName = actorName,
        reasonNote = "Manual reset by $actorName"
      )
      val resetList = resetTransition.checklist
      repository.saveChecklist(resetList)
      syncChecklist(
        checklist = resetList,
        recordActivity = true,
        action = ActivityAction.UPDATED,
        summary = "Reset checklist '${resetList.title}'"
      )
      resetTransition.runLog?.let { runLog ->
        val enrichedRun = runLog.copy(ownerUid = runLog.ownerUid.ifBlank { uid })
        repository.saveChecklistRun(enrichedRun)
        syncRun(enrichedRun)
      }
      showBanner("Reset '${resetList.title}'. Tap Undo to restore previous checkmarks.")
    }
  }

  fun undoReset(checklistId: String) {
    val snap = preResetSnapshot
    if (snap == null || snap.id != checklistId) {
      _undoResetChecklistId.value = null
      return
    }
    scope.launch {
      val restored = snap.copy(updatedAtMillis = System.currentTimeMillis())
      repository.saveChecklist(restored)
      preResetSnapshot = null
      _undoResetChecklistId.value = null
      syncChecklist(restored, recordActivity = false)
      showBanner("Restored '${restored.title}'.")
    }
  }

  fun saveAsTemplate(checklist: HouseholdChecklist) {
    val (uid, memberId, actorName) = currentActorAttribution()
    val template = ChecklistEngine.saveAsTemplate(
      source = checklist.copy(
        ownerUid = checklist.ownerUid.ifBlank { uid },
        ownerMemberId = checklist.ownerMemberId.ifBlank { memberId },
        ownerMemberName = checklist.ownerMemberName.ifBlank { actorName }
      )
    )
    scope.launch {
      repository.saveChecklist(template)
      syncChecklist(
        checklist = template,
        recordActivity = true,
        action = ActivityAction.ADDED,
        summary = "Saved reusable template '${template.title}'"
      )
      showBanner("Saved '${template.title}' to Templates.")
    }
  }

  fun launchTemplate(template: HouseholdChecklist) {
    val (uid, memberId, actorName) = currentActorAttribution()
    val instance = ChecklistEngine.instantiateFromTemplate(
      template = template,
      ownerMemberId = memberId,
      ownerMemberName = actorName,
      ownerUid = uid,
      privateItem = template.privateItem
    )
    scope.launch {
      repository.saveChecklist(instance)
      syncChecklist(
        checklist = instance,
        recordActivity = true,
        action = ActivityAction.ADDED,
        summary = "Started checklist '${instance.title}' from template"
      )
      _newlySavedChecklistForPosterPrompt.value = instance
      showBanner("Started '${instance.title}' in Active checklists.")
    }
  }

  fun togglePin(checklist: HouseholdChecklist) {
    val updated = checklist.copy(pinned = !checklist.pinned, updatedAtMillis = System.currentTimeMillis())
    scope.launch {
      repository.saveChecklist(updated)
      syncChecklist(updated, recordActivity = false)
    }
  }

  fun submitForApproval(checklistId: String) {
    scope.launch {
      val current = repository.getCurrentChecklistsSnapshot().firstOrNull { it.id == checklistId } ?: return@launch
      val updated = ChecklistEngine.submitForApproval(current)
      repository.saveChecklist(updated)
      syncChecklist(
        checklist = updated,
        recordActivity = true,
        action = ActivityAction.UPDATED,
        summary = "Submitted '${updated.title}' for parent sign-off"
      )
      showBanner("Submitted '${updated.title}' for parent sign-off.")
    }
  }

  fun approveChecklist(checklistId: String, note: String) {
    val (uid, memberId, approverName) = currentActorAttribution()
    scope.launch {
      val current = repository.getCurrentChecklistsSnapshot().firstOrNull { it.id == checklistId } ?: return@launch
      val completedById = current.items.lastOrNull { it.checkedByMemberId.isNotBlank() }?.checkedByMemberId
        ?: current.ownerMemberId.ifBlank { memberId }
      val completedByName = current.items.lastOrNull { it.checkedByMemberName.isNotBlank() }?.checkedByMemberName
        ?: current.ownerMemberName.ifBlank { approverName }
      val transition = ChecklistEngine.approveChecklist(
        checklist = current,
        approverName = approverName,
        approvalNote = note,
        completedByMemberId = completedById,
        completedByMemberName = completedByName
      )
      repository.saveChecklist(transition.checklist)
      syncChecklist(
        checklist = transition.checklist,
        recordActivity = true,
        action = ActivityAction.COMPLETED,
        summary = "Approved checklist '${transition.checklist.title}'"
      )
      transition.runLog?.let { run ->
        val enrichedRun = run.copy(ownerUid = run.ownerUid.ifBlank { uid })
        repository.saveChecklistRun(enrichedRun)
        syncRun(enrichedRun)
      }
      if (transition.pointsAwarded > 0) {
        onAwardChecklistPoints(completedById, completedByName, transition.checklist.title, transition.pointsAwarded)
        showBanner("Approved! +${transition.pointsAwarded} pts awarded to $completedByName.")
      } else {
        showBanner("Approved '${transition.checklist.title}'.")
      }
      if (transition.checklist.isAllComplete) {
        onChecklistNewlyCompleted(transition.checklist)
      }
    }
  }

  fun requestRevision(checklistId: String, note: String) {
    val (_, _, approverName) = currentActorAttribution()
    scope.launch {
      val current = repository.getCurrentChecklistsSnapshot().firstOrNull { it.id == checklistId } ?: return@launch
      val updated = ChecklistEngine.requestRevision(current, approverName, note)
      repository.saveChecklist(updated)
      syncChecklist(
        checklist = updated,
        recordActivity = true,
        action = ActivityAction.UPDATED,
        summary = "Requested revision on '${updated.title}'"
      )
      showBanner("Requested revision on '${updated.title}'.")
    }
  }

  fun toggleUnifiedSpaceStep(card: UnifiedSpaceChecklistCard, stepId: String) {
    when (card.source) {
      UnifiedSpaceChecklistSource.CHORE_SOP -> {
        val chore = chores.value.firstOrNull { it.id == card.sourceEntityId } ?: return
        onToggleChoreStep(chore, stepId)
      }
      UnifiedSpaceChecklistSource.BODY_CARE_ROUTINE -> {
        val routine = bodyCareRoutines.value.firstOrNull { it.id == card.sourceEntityId } ?: return
        onToggleBodyCareStep(routine, stepId)
      }
      UnifiedSpaceChecklistSource.GROCERY_SHOPPING -> {
        onToggleGroceryPurchased(stepId)
      }
      UnifiedSpaceChecklistSource.HOME_MAINTENANCE -> {
        val task = maintenanceTasks.value.firstOrNull { it.id == stepId } ?: return
        onToggleMaintenanceComplete(task)
      }
      UnifiedSpaceChecklistSource.WARDROBE_CAPSULE -> {
        val capsule = wardrobeCapsules.value.firstOrNull { it.id == card.sourceEntityId } ?: return
        val nextCompleted = if (stepId in capsule.completedChecklist) {
          capsule.completedChecklist - stepId
        } else {
          capsule.completedChecklist + stepId
        }
        onSaveWardrobeCapsule(capsule.copy(completedChecklist = nextCompleted))
      }
      UnifiedSpaceChecklistSource.LIBRARY_STUDY_AREA -> {
        val area = studyAreas.value.firstOrNull { it.id == card.sourceEntityId } ?: return
        val nextEquipment = area.equipmentChecklist.map { eq ->
          if (eq.id == stepId) eq.copy(isReady = !eq.isReady) else eq
        }
        val readyCount = nextEquipment.count { it.isReady }
        val readiness = if (nextEquipment.isEmpty()) 100 else (readyCount * 100) / nextEquipment.size
        onSaveStudyArea(area.copy(equipmentChecklist = nextEquipment, readinessScore = readiness))
      }
      UnifiedSpaceChecklistSource.GOAL_PROJECT_TASKS -> {
        when {
          stepId.startsWith("TASK:") -> {
            onToggleProjectTaskDone(stepId.removePrefix("TASK:"))
          }
          stepId.startsWith("MILESTONE:") && card.sourceEntityId.startsWith("GOAL:") -> {
            onToggleGoalMilestone(
              card.sourceEntityId.removePrefix("GOAL:"),
              stepId.removePrefix("MILESTONE:")
            )
          }
        }
      }
    }
  }

  fun generateWithAi(prompt: String, photoUri: Uri?, privateItem: Boolean) {
    aiGenerationJob?.cancel()
    val (uid, memberId, actorName) = currentActorAttribution()
    val memberNames = familyMembers.value.map { it.name }.filter { it.isNotBlank() }
    _aiState.value = ChecklistAiUiState.Loading(
      statusMessage = if (photoUri != null) {
        "Reading photo & organizing grouped checklist sections…"
      } else {
        "Building a tailored household checklist…"
      }
    )
    aiGenerationJob = scope.launch {
      val result = AiChecklistEngine.generateChecklist(
        context = application,
        userPrompt = prompt,
        photoUri = photoUri,
        householdMemberNames = memberNames,
        ownerMemberId = memberId,
        ownerMemberName = actorName,
        ownerUid = uid,
        privateItem = privateItem
      )
      result.fold(
        onSuccess = { draft ->
          val src = if (photoUri != null) "Generated from photo & prompt" else "Generated from prompt"
          _aiState.value = ChecklistAiUiState.DraftReady(draft = draft, sourceSummary = src)
        },
        onFailure = { err ->
          _aiState.value = ChecklistAiUiState.Error(
            err.localizedMessage?.takeIf { it.isNotBlank() }
              ?: "Could not build checklist right now. Check your connection and try again."
          )
        }
      )
    }
  }

  fun acceptAiDraft(draft: HouseholdChecklist, saveAsTemplate: Boolean) {
    saveChecklist(draft)
    if (saveAsTemplate) {
      saveAsTemplate(draft)
    }
    _aiState.value = ChecklistAiUiState.Idle
  }

  fun resetAiState() {
    aiGenerationJob?.cancel()
    _aiState.value = ChecklistAiUiState.Idle
  }

  fun dismissPosterAutoPrompt() {
    _newlySavedChecklistForPosterPrompt.value = null
  }

  fun openPosterStudio(checklist: HouseholdChecklist, autoGenerateIfMissing: Boolean = false) {
    _newlySavedChecklistForPosterPrompt.value = null
    val cached = com.example.familyos.domain.ChecklistPosterMediaPipeline.getCachedPosterInfo(
      context = application,
      checklistId = checklist.id,
      checklistTitle = checklist.title
    )
    if (cached != null) {
      _posterUiState.value = com.example.familyos.model.ChecklistPosterUiState.Ready(
        checklistId = checklist.id,
        illustrationUri = cached.illustrationUri,
        generatedAtMillis = cached.generatedAtMillis
      )
    } else if (autoGenerateIfMissing) {
      generateWallPoster(checklist)
    } else {
      val current = _posterUiState.value
      if (current !is com.example.familyos.model.ChecklistPosterUiState.Generating || current.checklistId != checklist.id) {
        _posterUiState.value = com.example.familyos.model.ChecklistPosterUiState.Idle
      }
    }
  }

  fun generateWallPoster(checklist: HouseholdChecklist) {
    posterGenerationJob?.cancel()
    _newlySavedChecklistForPosterPrompt.value = null
    _posterUiState.value = com.example.familyos.model.ChecklistPosterUiState.Generating(
      checklistId = checklist.id,
      statusMessage = "Illustrating friendly animated storyboard for '${checklist.title}' (may take 30–60s)…"
    )
    posterGenerationJob = scope.launch {
      val result = com.example.familyos.domain.ChecklistPosterMediaPipeline.generateAnimatedChecklistPosterIllustration(
        context = application,
        checklist = checklist
      )
      result.fold(
        onSuccess = { resolved ->
          _posterUiState.value = com.example.familyos.model.ChecklistPosterUiState.Ready(
            checklistId = checklist.id,
            illustrationUri = resolved.illustrationUri,
            generatedAtMillis = resolved.generatedAtMillis
          )
          showBanner("AI Animated Wall Poster ready for '${checklist.title}'!")
        },
        onFailure = { err ->
          _posterUiState.value = com.example.familyos.model.ChecklistPosterUiState.Error(
            checklistId = checklist.id,
            message = err.localizedMessage?.takeIf { it.isNotBlank() }
              ?: "Could not generate animated wall poster. Please check your connection and try again."
          )
        }
      )
    }
  }

  fun resetPosterState() {
    posterGenerationJob?.cancel()
    _posterUiState.value = com.example.familyos.model.ChecklistPosterUiState.Idle
  }

  private fun syncChecklist(
    checklist: HouseholdChecklist,
    recordActivity: Boolean = false,
    action: ActivityAction = ActivityAction.UPDATED,
    summary: String? = null
  ) {
    launchCloudSync(
      listOf("CHECKLIST" to checklist.id),
      if (recordActivity && !checklist.privateItem) ActivityCategory.CHECKLIST else null,
      action,
      summary,
      "familyos://checklists"
    ) { hid, uids ->
      workspaceSyncRepo.upsertChecklist(hid, checklist, uids).getOrThrow()
    }
  }

  private fun syncRun(run: ChecklistRunLog) {
    launchCloudSync(
      listOf("CHECKLIST_RUN" to run.id),
      null,
      ActivityAction.COMPLETED,
      null,
      null
    ) { hid, uids ->
      workspaceSyncRepo.upsertChecklistRun(hid, run, uids).getOrThrow()
    }
  }
}
