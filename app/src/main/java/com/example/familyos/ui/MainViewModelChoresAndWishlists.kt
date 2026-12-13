package com.example.familyos.ui

import androidx.lifecycle.viewModelScope
import com.example.familyos.domain.AiWishlistEngine
import com.example.familyos.domain.ChoreEngine
import com.example.familyos.domain.FamilyNotificationHelper
import com.example.familyos.domain.SpaceAuditContext
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.AiWishlistSuggestion
import com.example.familyos.model.AuthSessionState
import com.example.familyos.model.ChoreActivityLog
import com.example.familyos.model.ChoreAssignmentMode
import com.example.familyos.model.ChoreLogEntryType
import com.example.familyos.model.ChoreReward
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.ChoreSupplyItem
import com.example.familyos.model.ChoreUndoActionKind
import com.example.familyos.model.ChoreUndoToastState
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.SpaceWishlistAiState
import com.example.familyos.model.SpaceWorkspace
import com.example.familyos.model.StockLevel
import com.example.familyos.model.WishlistGoalPillar
import com.example.familyos.model.WishlistItem
import com.example.familyos.widget.WidgetUpdateDispatcher
import java.util.UUID
import kotlinx.coroutines.launch

internal fun MainViewModel.performIsActiveActorParentOrCreator(actorMember: FamilyMember?): Boolean {
  val gov = actorGovernance.value
  if (actorMember == null || actorMember.id == _activePersonId.value) {
    return gov.canApproveChores()
  }
  val signedInUid = (_authSessionState.value as? AuthSessionState.SignedIn)?.uid.orEmpty()
  val isCreator = _creatorAuthority.value.isCurrentUserCreator(
    activePersonId = actorMember.id,
    activePersonName = actorMember.name,
    signedInUid = actorMember.linkedUid.ifBlank { signedInUid }
  )
  return _permissionsPolicy.value.resolveProfile(
    member = actorMember,
    memberUid = actorMember.linkedUid,
    isFoundingCreator = isCreator
  ).let { it.isCoAdmin || it.canApproveChores }
}

internal fun MainViewModel.performSetAutoGenerateMealChoresEnabled(enabled: Boolean) {
  if (!requireManageSettingsOrBudgets()) return
  _autoGenerateMealChoresEnabled.value = enabled
  persistAutoGenerateMealChoresEnabled(enabled)
  val nextSettings = _appSettings.value.copy(autoGenerateMealChores = enabled)
  _appSettings.value = nextSettings
  viewModelScope.launch {
    settingsStorageManager.saveAppSettings(nextSettings)
    syncWorkspaceSettingsToCloud()
  }
  if (enabled) {
    syncMealLinkedChoresNow(silent = false)
  } else {
    showBanner("Automatic meal-linked chore generation paused.")
  }
}

internal fun MainViewModel.performSaveChore(chore: HouseholdChore) {
  viewModelScope.launch {
    val existing = repository.getCurrentChoresSnapshot().firstOrNull { it.id == chore.id }
    if (existing == null) {
      if (!requireSpaceCreate(GovernanceSpace.CHORES)) return@launch
    } else if (!requireSpaceEdit(GovernanceSpace.CHORES, existing.createdByUid, existing.createdByMemberId, existing.createdByName)) {
      return@launch
    }
    val (uid, memId, name) = currentActorAttribution()
    val members = repository.getCurrentMembersSnapshot().ifEmpty { familyMembers.value }
    val poolIds = if (chore.assignmentMode == ChoreAssignmentMode.SMART_ROTATION) {
      chore.rotationMemberIds.ifEmpty { members.map { it.id } }
    } else chore.rotationMemberIds
    val baseNormalized = if (chore.assignmentMode == ChoreAssignmentMode.SMART_ROTATION &&
      chore.assignedMemberId.isNullOrBlank() && poolIds.isNotEmpty()
    ) {
      val firstMember = members.firstOrNull { it.id == poolIds.first() } ?: members.firstOrNull()
      chore.copy(
        rotationMemberIds = poolIds,
        assignedMemberId = firstMember?.id,
        assignedMemberName = firstMember?.name.orEmpty(),
        rotationIndex = 0
      )
    } else chore.copy(rotationMemberIds = poolIds)
    val attributed = baseNormalized.copy(
      createdByUid = existing?.createdByUid?.ifBlank { uid } ?: baseNormalized.createdByUid.ifBlank { uid },
      createdByMemberId = existing?.createdByMemberId?.ifBlank { memId } ?: baseNormalized.createdByMemberId.ifBlank { memId },
      createdByName = existing?.createdByName?.ifBlank { name } ?: baseNormalized.createdByName.ifBlank { name }
    )
    val normalized = ChoreEngine.normalizeChoreAssignments(attributed, members)

    repository.saveChore(normalized)
    if (!normalized.isDeleted && _reminderSettings.value.choreRemindersEnabled) {
      FamilyNotificationHelper.scheduleChoreAlarm(getApplication(), normalized)
    } else {
      FamilyNotificationHelper.cancelChoreAlarm(getApplication(), normalized.id)
    }
    launchCloudSync(
      clearQueueEntities = listOf("HOUSEHOLD_CHORE" to normalized.id),
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Saved chore '${normalized.title}' (${normalized.zone.shortLabel})",
      activityDeepLink = "familyos://chores"
    ) { hid, uids -> cloudWorkspaceSyncRepo.upsertChore(hid, normalized, uids).getOrThrow() }
    showBanner("Saved chore '${normalized.title}' (+${normalized.points} pts).")
  }
}

internal fun MainViewModel.performDeleteChore(choreId: String) {
  viewModelScope.launch {
    val existing = repository.getCurrentChoresSnapshot().firstOrNull { it.id == choreId } ?: return@launch
    if (!requireSpaceDelete(GovernanceSpace.CHORES, existing.createdByUid, existing.createdByMemberId, existing.createdByName)) return@launch
    val trashed = ChoreEngine.softDeleteChore(existing, getActivePersonName())
    repository.saveChore(trashed)
    FamilyNotificationHelper.cancelChoreAlarm(getApplication(), choreId)
    launchCloudSync(
      clearQueueEntities = listOf("HOUSEHOLD_CHORE" to choreId),
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.DELETED,
      activitySummary = "Moved chore '${existing.title}' to Trash",
      activityDeepLink = "familyos://chores"
    ) { hid, uids -> cloudWorkspaceSyncRepo.upsertChore(hid, trashed, uids).getOrThrow() }
    _choreUndoToast.value = ChoreUndoToastState(
      choreId = choreId,
      message = "Moved '${existing.title}' to Trash",
      actionLabel = "Undo",
      kind = ChoreUndoActionKind.SOFT_DELETE
    )
  }
}

internal fun MainViewModel.performRestoreDeletedChore(choreId: String) {
  viewModelScope.launch {
    val existing = repository.getCurrentChoresSnapshot().firstOrNull { it.id == choreId } ?: return@launch
    if (!requireSpaceDelete(GovernanceSpace.CHORES, existing.createdByUid, existing.createdByMemberId, existing.createdByName)) return@launch
    val restored = ChoreEngine.restoreDeletedChore(existing)
    repository.saveChore(restored)
    if (_reminderSettings.value.choreRemindersEnabled && restored.reminderEnabled && restored.status == ChoreStatus.PENDING) {
      FamilyNotificationHelper.scheduleChoreAlarm(getApplication(), restored)
    }
    if (_choreUndoToast.value?.choreId == choreId) _choreUndoToast.value = null
    launchCloudSync(
      clearQueueEntities = listOf("HOUSEHOLD_CHORE" to restored.id),
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Restored chore '${restored.title}' from Trash",
      activityDeepLink = "familyos://chores"
    ) { hid, uids -> cloudWorkspaceSyncRepo.upsertChore(hid, restored, uids).getOrThrow() }
    showBanner("Restored '${restored.title}'.")
  }
}

internal fun MainViewModel.performRestoreAllDeletedChores() {
  viewModelScope.launch {
    val trashed = repository.getCurrentChoresSnapshot().filter { it.isDeleted }
    if (trashed.isEmpty()) return@launch
    val restorable = trashed.filter {
      actorGovernance.value.canDelete(GovernanceSpace.CHORES, it.createdByUid, it.createdByMemberId, it.createdByName)
    }
    if (restorable.isEmpty()) {
      showBanner("🔒 Only permitted members or an Admin can restore trashed chores.")
      return@launch
    }
    val restoredList = restorable.map { ChoreEngine.restoreDeletedChore(it) }
    repository.saveChores(restoredList)
    if (_reminderSettings.value.choreRemindersEnabled) {
      restoredList.filter { it.reminderEnabled && it.status == ChoreStatus.PENDING }
        .forEach { FamilyNotificationHelper.scheduleChoreAlarm(getApplication(), it) }
    }
    _choreUndoToast.value = null
    launchCloudSync(
      clearQueueEntities = restoredList.map { "HOUSEHOLD_CHORE" to it.id },
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Restored ${restoredList.size} chore(s) from Trash",
      activityDeepLink = "familyos://chores"
    ) { hid, uids ->
      restoredList.forEach { ch -> cloudWorkspaceSyncRepo.upsertChore(hid, ch, uids).getOrThrow() }
    }
    showBanner("Restored ${restoredList.size} chore(s) from Trash.")
  }
}

internal fun MainViewModel.performPermanentlyDeleteChore(choreId: String) {
  viewModelScope.launch {
    val existing = repository.getCurrentChoresSnapshot().firstOrNull { it.id == choreId }
    if (existing != null) {
      if (!requireSpaceDelete(GovernanceSpace.CHORES, existing.createdByUid, existing.createdByMemberId, existing.createdByName)) return@launch
    } else if (!actorGovernance.value.isAdmin) {
      showBanner("🔒 Only an Admin can permanently delete unattributed chores.")
      return@launch
    }
    repository.deleteChore(choreId)
    FamilyNotificationHelper.cancelChoreAlarm(getApplication(), choreId)
    if (_choreUndoToast.value?.choreId == choreId) _choreUndoToast.value = null
    launchCloudSync(
      clearQueueEntities = listOf("HOUSEHOLD_CHORE" to choreId),
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.DELETED,
      activitySummary = "Permanently deleted chore '${existing?.title ?: "Household Chore"}'",
      activityDeepLink = "familyos://chores"
    ) { hid, _ -> cloudWorkspaceSyncRepo.deleteChore(hid, choreId).getOrThrow() }
    showBanner("Permanently deleted '${existing?.title ?: "chore"}'.")
  }
}

internal fun MainViewModel.performEmptyDeletedChoresTrash() {
  viewModelScope.launch {
    val trashed = repository.getCurrentChoresSnapshot().filter { it.isDeleted }
    if (trashed.isEmpty()) return@launch
    val deletable = trashed.filter {
      actorGovernance.value.canDelete(GovernanceSpace.CHORES, it.createdByUid, it.createdByMemberId, it.createdByName)
    }
    if (deletable.isEmpty()) {
      showBanner("🔒 Only permitted members or an Admin can permanently delete trashed chores.")
      return@launch
    }
    val ids = deletable.map { it.id }
    repository.deleteChoresByIds(ids)
    ids.forEach { FamilyNotificationHelper.cancelChoreAlarm(getApplication(), it) }
    if (_choreUndoToast.value?.choreId in ids) _choreUndoToast.value = null
    launchCloudSync(
      clearQueueEntities = ids.map { "HOUSEHOLD_CHORE" to it },
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.DELETED,
      activitySummary = "Emptied Chore Trash (${ids.size} item(s) permanently deleted)",
      activityDeepLink = "familyos://chores"
    ) { hid, _ ->
      ids.forEach { id -> cloudWorkspaceSyncRepo.deleteChore(hid, id).getOrThrow() }
    }
    showBanner("Emptied Trash (${ids.size} chore(s) deleted permanently).")
  }
}

internal fun MainViewModel.performToggleChoreChecklistStep(chore: HouseholdChore, stepId: String) {
  if (!requireSpaceCheckOff(GovernanceSpace.CHORES)) return
  viewModelScope.launch {
    val updated = ChoreEngine.toggleChecklistStep(chore, stepId)
    repository.saveChore(updated)
    val isOwnerOrAdmin = isCurrentActorOwnerOrAdmin(updated.createdByUid, updated.createdByMemberId, updated.createdByName)
    val (doneCount, totalCount) = ChoreEngine.checklistProgress(updated)
    launchCloudSync(
      clearQueueEntities = listOf("HOUSEHOLD_CHORE" to updated.id),
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Checklist progress on '${updated.title}' ($doneCount/$totalCount steps)",
      activityDeepLink = "familyos://chores"
    ) { hid, uids ->
      if (isOwnerOrAdmin) cloudWorkspaceSyncRepo.upsertChore(hid, updated, uids).getOrThrow()
      else cloudWorkspaceSyncRepo.updateChoreCheckOffPartial(hid, updated).getOrThrow()
    }
  }
}

internal fun MainViewModel.performCompleteOrSubmitChore(
  chore: HouseholdChore,
  actor: FamilyMember?,
  beforePhotoUri: String,
  afterPhotoUri: String,
  lowSupplyIds: List<String>
) {
  if (!requireSpaceCheckOff(GovernanceSpace.CHORES)) return
  viewModelScope.launch {
    val members = repository.getCurrentMembersSnapshot().ifEmpty { familyMembers.value }
    val resolvedActor = actor ?: members.find { it.id == _activePersonId.value } ?: members.firstOrNull()
    val isParent = performIsActiveActorParentOrCreator(resolvedActor)
    val choreWithProof = chore.copy(
      beforePhotoUri = beforePhotoUri.ifBlank { chore.beforePhotoUri },
      afterPhotoUri = afterPhotoUri.ifBlank { chore.afterPhotoUri }
    )
    val result = ChoreEngine.completeChoreTransition(choreWithProof, resolvedActor, isParent, members)
    repository.saveChore(result.updatedChore)
    val awardedLogs = result.activityLogs
    if (awardedLogs.isNotEmpty()) repository.addChoreLogs(awardedLogs)

    val flaggedSupplies = mutableListOf<ChoreSupplyItem>()
    if (lowSupplyIds.isNotEmpty()) {
      val currentSupplies = repository.getCurrentChoreSuppliesSnapshot()
      val actorName = resolvedActor?.name ?: getActivePersonName()
      for (supplyId in lowSupplyIds.distinct()) {
        val match = currentSupplies.firstOrNull { it.id == supplyId } ?: continue
        if (match.stockLevel == StockLevel.FULL || match.stockLevel == StockLevel.HALF) {
          val lowered = match.copy(
            stockLevel = StockLevel.LOW,
            quantity = (match.minQuantity * 0.5).coerceAtLeast(0.5),
            updatedByMemberName = actorName
          )
          repository.saveChoreSupply(lowered)
          flaggedSupplies.add(lowered)
        }
      }
    }

    if (_reminderSettings.value.choreRemindersEnabled &&
      result.updatedChore.reminderEnabled && result.updatedChore.status == ChoreStatus.PENDING
    ) {
      FamilyNotificationHelper.scheduleChoreAlarm(getApplication(), result.updatedChore)
    } else {
      FamilyNotificationHelper.cancelChoreAlarm(getApplication(), result.updatedChore.id)
    }
    val isChoreOwnerOrAdmin = isCurrentActorOwnerOrAdmin(
      result.updatedChore.createdByUid, result.updatedChore.createdByMemberId, result.updatedChore.createdByName
    )
    val clearEntities = buildList {
      add("HOUSEHOLD_CHORE" to result.updatedChore.id)
      awardedLogs.forEach { add("CHORE_LOG" to it.id) }
      flaggedSupplies.forEach { add("CHORE_SUPPLY" to it.id) }
    }
    val action = if (result.updatedChore.status == ChoreStatus.AWAITING_APPROVAL) {
      ActivityAction.UPDATED
    } else ActivityAction.COMPLETED
    launchCloudSync(
      clearQueueEntities = clearEntities,
      activityCategory = ActivityCategory.CHORE,
      activityAction = action,
      activitySummary = result.message,
      activityDeepLink = "familyos://chores"
    ) { hid, uids ->
      if (isChoreOwnerOrAdmin) cloudWorkspaceSyncRepo.upsertChore(hid, result.updatedChore, uids).getOrThrow()
      else cloudWorkspaceSyncRepo.updateChoreCheckOffPartial(hid, result.updatedChore).getOrThrow()
      awardedLogs.forEach { logEntry -> cloudWorkspaceSyncRepo.upsertChoreLog(hid, logEntry, uids).getOrThrow() }
      flaggedSupplies.forEach { sup ->
        if (isCurrentActorOwnerOrAdmin(sup.createdByUid, sup.createdByMemberId, sup.createdByName)) {
          cloudWorkspaceSyncRepo.upsertChoreSupply(hid, sup, uids).getOrThrow()
        } else {
          cloudWorkspaceSyncRepo.updateChoreSupplyStockPartial(
            hid, sup.id, sup.stockLevel, sup.quantity, sup.updatedByMemberName
          ).getOrThrow()
        }
      }
    }
    val supplySuffix = if (flaggedSupplies.isNotEmpty()) " • Flagged ${flaggedSupplies.size} supply item(s) low." else ""
    _choreUndoToast.value = ChoreUndoToastState(
      choreId = result.updatedChore.id,
      message = result.message + supplySuffix,
      actionLabel = "Undo",
      kind = ChoreUndoActionKind.COMPLETION
    )
  }
}

internal fun MainViewModel.performApproveChore(chore: HouseholdChore) {
  if (!actorGovernance.value.canApproveChores()) {
    showBanner("⚠️ Restricted: Only Admins or permitted adults can approve completed chores.")
    return
  }
  viewModelScope.launch {
    val members = repository.getCurrentMembersSnapshot().ifEmpty { familyMembers.value }
    val result = ChoreEngine.approveChoreTransition(chore, getActivePersonName(), members)
    repository.saveChore(result.updatedChore)
    val awardedLogs = result.activityLogs
    if (awardedLogs.isNotEmpty()) repository.addChoreLogs(awardedLogs)
    if (_reminderSettings.value.choreRemindersEnabled &&
      result.updatedChore.reminderEnabled && result.updatedChore.status == ChoreStatus.PENDING
    ) {
      FamilyNotificationHelper.scheduleChoreAlarm(getApplication(), result.updatedChore)
    } else {
      FamilyNotificationHelper.cancelChoreAlarm(getApplication(), result.updatedChore.id)
    }
    val isChoreOwnerOrAdmin = isCurrentActorOwnerOrAdmin(
      result.updatedChore.createdByUid, result.updatedChore.createdByMemberId, result.updatedChore.createdByName
    )
    val clearEntities = buildList {
      add("HOUSEHOLD_CHORE" to result.updatedChore.id)
      awardedLogs.forEach { add("CHORE_LOG" to it.id) }
    }
    launchCloudSync(
      clearQueueEntities = clearEntities,
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.COMPLETED,
      activitySummary = "Approved '${chore.title}': ${result.message}",
      activityDeepLink = "familyos://chores"
    ) { hid, uids ->
      if (isChoreOwnerOrAdmin) cloudWorkspaceSyncRepo.upsertChore(hid, result.updatedChore, uids).getOrThrow()
      else cloudWorkspaceSyncRepo.updateChoreApprovalPartial(
        hid, result.updatedChore.id, result.updatedChore.status, result.updatedChore.approvalNote
      ).getOrThrow()
      awardedLogs.forEach { logEntry -> cloudWorkspaceSyncRepo.upsertChoreLog(hid, logEntry, uids).getOrThrow() }
    }
    _choreUndoToast.value = ChoreUndoToastState(
      choreId = result.updatedChore.id,
      message = "Approved! ${result.message}",
      actionLabel = "Undo",
      kind = ChoreUndoActionKind.COMPLETION
    )
  }
}

internal fun MainViewModel.performUndoChoreCompletion(chore: HouseholdChore) {
  if (!requireSpaceCheckOff(GovernanceSpace.CHORES)) return
  viewModelScope.launch {
    val members = repository.getCurrentMembersSnapshot().ifEmpty { familyMembers.value }
    val latest = repository.getCurrentChoresSnapshot().firstOrNull { it.id == chore.id } ?: chore
    val undoResult = ChoreEngine.undoChoreCompletionTransition(latest, members)
    repository.saveChore(undoResult.updatedChore)
    if (undoResult.removedLogIds.isNotEmpty()) repository.deleteChoreLogsByIds(undoResult.removedLogIds)
    if (_reminderSettings.value.choreRemindersEnabled &&
      undoResult.updatedChore.reminderEnabled && undoResult.updatedChore.status == ChoreStatus.PENDING
    ) {
      FamilyNotificationHelper.scheduleChoreAlarm(getApplication(), undoResult.updatedChore)
    }
    if (_choreUndoToast.value?.choreId == chore.id) _choreUndoToast.value = null
    val isChoreOwnerOrAdmin = isCurrentActorOwnerOrAdmin(
      undoResult.updatedChore.createdByUid, undoResult.updatedChore.createdByMemberId, undoResult.updatedChore.createdByName
    )
    val clearEntities = buildList {
      add("HOUSEHOLD_CHORE" to undoResult.updatedChore.id)
      undoResult.removedLogIds.forEach { add("CHORE_LOG" to it) }
    }
    launchCloudSync(
      clearQueueEntities = clearEntities,
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.UPDATED,
      activitySummary = undoResult.message,
      activityDeepLink = "familyos://chores"
    ) { hid, uids ->
      if (isChoreOwnerOrAdmin) cloudWorkspaceSyncRepo.upsertChore(hid, undoResult.updatedChore, uids).getOrThrow()
      else cloudWorkspaceSyncRepo.updateChoreCheckOffPartial(hid, undoResult.updatedChore).getOrThrow()
      undoResult.removedLogIds.forEach { logId ->
        suspendRunCatching { cloudWorkspaceSyncRepo.deleteChoreLog(hid, logId) }
      }
    }
    showBanner(undoResult.message)
  }
}

internal fun MainViewModel.performRejectChore(chore: HouseholdChore, feedbackNote: String) {
  if (!actorGovernance.value.canApproveChores()) {
    showBanner("⚠️ Restricted: Only Admins or permitted adults can request another pass on chores.")
    return
  }
  viewModelScope.launch {
    val returned = ChoreEngine.rejectChoreTransition(chore, feedbackNote)
    repository.saveChore(returned)
    if (_reminderSettings.value.choreRemindersEnabled && returned.reminderEnabled) {
      FamilyNotificationHelper.scheduleChoreAlarm(getApplication(), returned)
    } else {
      FamilyNotificationHelper.cancelChoreAlarm(getApplication(), returned.id)
    }
    val isChoreOwnerOrAdmin = isCurrentActorOwnerOrAdmin(
      returned.createdByUid, returned.createdByMemberId, returned.createdByName
    )
    launchCloudSync(
      clearQueueEntities = listOf("HOUSEHOLD_CHORE" to returned.id),
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Requested another pass on '${returned.title}'",
      activityDeepLink = "familyos://chores"
    ) { hid, uids ->
      if (isChoreOwnerOrAdmin) cloudWorkspaceSyncRepo.upsertChore(hid, returned, uids).getOrThrow()
      else cloudWorkspaceSyncRepo.updateChoreApprovalPartial(
        hid, returned.id, returned.status, returned.approvalNote
      ).getOrThrow()
    }
    showBanner("Sent '${returned.title}' back with feedback.")
  }
}

internal fun MainViewModel.performRotateChoreNow(chore: HouseholdChore) {
  if (!requireSpaceEdit(GovernanceSpace.CHORES, chore.createdByUid, chore.createdByMemberId, chore.createdByName)) return
  viewModelScope.launch {
    val members = repository.getCurrentMembersSnapshot().ifEmpty { familyMembers.value }
    val next = ChoreEngine.resolveNextRotationMember(chore, members)
    val rotated = chore.copy(
      assignedMemberId = next.memberId,
      assignedMemberName = next.memberName,
      rotationMemberIds = next.effectivePoolIds,
      rotationIndex = next.nextRotationIndex,
      assignmentMode = ChoreAssignmentMode.SMART_ROTATION
    )
    repository.saveChore(rotated)
    if (_reminderSettings.value.choreRemindersEnabled) {
      FamilyNotificationHelper.scheduleChoreAlarm(getApplication(), rotated)
    } else {
      FamilyNotificationHelper.cancelChoreAlarm(getApplication(), rotated.id)
    }
    launchCloudSync(
      clearQueueEntities = listOf("HOUSEHOLD_CHORE" to rotated.id),
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Rotated '${rotated.title}' to ${next.memberName}",
      activityDeepLink = "familyos://chores"
    ) { hid, uids -> cloudWorkspaceSyncRepo.upsertChore(hid, rotated, uids).getOrThrow() }
    showBanner("Rotated '${rotated.title}' to ${next.memberName.ifBlank { "next member" }}.")
  }
}

internal fun MainViewModel.performClaimOpenChore(chore: HouseholdChore) {
  if (!requireSpaceCheckOff(GovernanceSpace.CHORES)) return
  viewModelScope.launch {
    val members = repository.getCurrentMembersSnapshot().ifEmpty { familyMembers.value }
    val actor = members.find { it.id == _activePersonId.value } ?: members.firstOrNull()
    val actorName = actor?.name ?: getActivePersonName()
    val claimed = chore.copy(assignedMemberId = actor?.id, assignedMemberName = actorName)
    repository.saveChore(claimed)
    if (_reminderSettings.value.choreRemindersEnabled) {
      FamilyNotificationHelper.scheduleChoreAlarm(getApplication(), claimed)
    } else {
      FamilyNotificationHelper.cancelChoreAlarm(getApplication(), claimed.id)
    }
    val isChoreOwnerOrAdmin = isCurrentActorOwnerOrAdmin(
      claimed.createdByUid, claimed.createdByMemberId, claimed.createdByName
    )
    launchCloudSync(
      clearQueueEntities = listOf("HOUSEHOLD_CHORE" to claimed.id),
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "$actorName claimed '${claimed.title}'",
      activityDeepLink = "familyos://chores"
    ) { hid, uids ->
      if (isChoreOwnerOrAdmin) cloudWorkspaceSyncRepo.upsertChore(hid, claimed, uids).getOrThrow()
      else cloudWorkspaceSyncRepo.updateChoreCheckOffPartial(hid, claimed).getOrThrow()
    }
    showBanner("$actorName claimed '${claimed.title}' (+${claimed.points} pts).")
  }
}

internal suspend fun MainViewModel.performSyncMealLinkedChoresNowInternal(silent: Boolean) {
  if (!actorGovernance.value.canCreate(GovernanceSpace.CHORES)) return
  val (uid, memId, name) = currentActorAttribution()
  val generated = ChoreEngine.generateMealLinkedChores(
    plannedMeals = repository.getCurrentPlannedMealsSnapshot(),
    recipesMap = repository.getCurrentRecipesSnapshot().associateBy { it.id },
    members = repository.getCurrentMembersSnapshot(),
    existingChores = repository.getCurrentChoresSnapshot()
  ).map { ch ->
    ch.copy(
      createdByUid = ch.createdByUid.ifBlank { uid },
      createdByMemberId = ch.createdByMemberId.ifBlank { memId },
      createdByName = ch.createdByName.ifBlank { name }
    )
  }
  if (generated.isEmpty()) {
    if (!silent) showBanner("All upcoming dinner & lunch duties are already scheduled.")
    return
  }
  repository.saveChores(generated)
  if (_reminderSettings.value.choreRemindersEnabled) {
    generated.forEach { FamilyNotificationHelper.scheduleChoreAlarm(getApplication(), it) }
  }
  launchCloudSync(
    clearQueueEntities = generated.map { "HOUSEHOLD_CHORE" to it.id },
    activityCategory = ActivityCategory.CHORE,
    activityAction = ActivityAction.ADDED,
    activitySummary = "Scheduled ${generated.size} meal-linked kitchen chores",
    activityDeepLink = "familyos://chores"
  ) { hid, uids ->
    generated.forEach { ch -> cloudWorkspaceSyncRepo.upsertChore(hid, ch, uids).getOrThrow() }
  }
  if (!silent) showBanner("Added ${generated.size} meal-linked duties (Set Table, Dishes, Wipe Down).")
}

internal fun MainViewModel.performSaveChoreReward(reward: ChoreReward) {
  viewModelScope.launch {
    val existing = repository.getCurrentChoreRewardsSnapshot().firstOrNull { it.id == reward.id }
    if (existing == null) {
      if (!requireSpaceCreate(GovernanceSpace.CHORES)) return@launch
    } else if (!requireSpaceEdit(GovernanceSpace.CHORES, existing.createdByUid, existing.createdByMemberId, existing.createdByName)) {
      return@launch
    }
    val (uid, memId, name) = currentActorAttribution()
    val attributed = reward.copy(
      createdByUid = existing?.createdByUid?.ifBlank { uid } ?: reward.createdByUid.ifBlank { uid },
      createdByMemberId = existing?.createdByMemberId?.ifBlank { memId } ?: reward.createdByMemberId.ifBlank { memId },
      createdByName = existing?.createdByName?.ifBlank { name } ?: reward.createdByName.ifBlank { name }
    )
    repository.saveChoreReward(attributed)
    launchCloudSync(
      clearQueueEntities = listOf("CHORE_REWARD" to attributed.id),
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Updated family reward '${attributed.title}' (${attributed.pointCost} pts)",
      activityDeepLink = "familyos://chores"
    ) { hid, uids -> cloudWorkspaceSyncRepo.upsertChoreReward(hid, attributed, uids).getOrThrow() }
    showBanner("Saved reward '${attributed.title}' (${attributed.pointCost} pts).")
  }
}

internal fun MainViewModel.performDeleteChoreReward(rewardId: String) {
  viewModelScope.launch {
    val existing = repository.getCurrentChoreRewardsSnapshot().firstOrNull { it.id == rewardId }
    if (existing != null) {
      if (!requireSpaceDelete(GovernanceSpace.CHORES, existing.createdByUid, existing.createdByMemberId, existing.createdByName)) return@launch
    } else if (!actorGovernance.value.isAdmin) {
      showBanner("🔒 Only an Admin or the reward creator can delete this reward.")
      return@launch
    }
    repository.deleteChoreReward(rewardId)
    launchCloudSync(
      clearQueueEntities = listOf("CHORE_REWARD" to rewardId),
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.DELETED,
      activitySummary = "Removed a family reward",
      activityDeepLink = "familyos://chores"
    ) { hid, _ -> cloudWorkspaceSyncRepo.deleteChoreReward(hid, rewardId).getOrThrow() }
    showBanner("Removed reward.")
  }
}

internal fun MainViewModel.performRedeemChoreReward(reward: ChoreReward) {
  if (!requireSpaceCheckOff(GovernanceSpace.CHORES)) return
  viewModelScope.launch {
    val members = repository.getCurrentMembersSnapshot().ifEmpty { familyMembers.value }
    val actor = members.find { it.id == _activePersonId.value } ?: members.firstOrNull()
    if (actor == null) {
      showBanner("Select a family member to redeem '${reward.title}'.")
      return@launch
    }
    val stats = ChoreEngine.computeMemberStats(
      members, repository.getCurrentChoresSnapshot(), repository.getCurrentChoreLogsSnapshot()
    ).firstOrNull { it.member.id == actor.id }
    if (!ChoreEngine.canRedeemReward(stats, reward)) {
      val currentPts = stats?.availablePoints ?: 0
      showBanner("${actor.name} needs ${reward.pointCost - currentPts} more pts to redeem '${reward.title}'.")
      return@launch
    }
    val log = ChoreActivityLog(
      id = "clog_${UUID.randomUUID()}",
      choreId = "",
      rewardId = reward.id,
      memberId = actor.id,
      memberName = actor.name,
      entryType = ChoreLogEntryType.REWARD_REDEEMED,
      title = reward.title,
      pointsDelta = -reward.pointCost,
      dateString = ChoreEngine.todayIsoDate(),
      timestampMillis = System.currentTimeMillis(),
      approvedByName = actor.name
    )
    repository.addChoreLog(log)
    launchCloudSync(
      clearQueueEntities = listOf("CHORE_LOG" to log.id),
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.COMPLETED,
      activitySummary = "${actor.name} redeemed '${reward.title}' (-${reward.pointCost} pts)",
      activityDeepLink = "familyos://chores"
    ) { hid, uids -> cloudWorkspaceSyncRepo.upsertChoreLog(hid, log, uids).getOrThrow() }
    showBanner("${actor.name} redeemed '${reward.title}' for ${reward.pointCost} pts!")
  }
}

internal fun MainViewModel.performSaveChoreSupply(supply: ChoreSupplyItem) {
  viewModelScope.launch {
    val existing = repository.getCurrentChoreSuppliesSnapshot().firstOrNull { it.id == supply.id }
    if (existing == null) {
      if (!requireSpaceCreate(GovernanceSpace.CHORES)) return@launch
    } else if (!requireSpaceEdit(GovernanceSpace.CHORES, existing.createdByUid, existing.createdByMemberId, existing.createdByName)) {
      return@launch
    }
    val (uid, memId, name) = currentActorAttribution()
    val normalized = supply.copy(
      updatedByMemberName = supply.updatedByMemberName.ifBlank { name },
      createdByUid = existing?.createdByUid?.ifBlank { uid } ?: supply.createdByUid.ifBlank { uid },
      createdByMemberId = existing?.createdByMemberId?.ifBlank { memId } ?: supply.createdByMemberId.ifBlank { memId },
      createdByName = existing?.createdByName?.ifBlank { name } ?: supply.createdByName.ifBlank { name }
    )
    repository.saveChoreSupply(normalized)
    launchCloudSync(
      clearQueueEntities = listOf("CHORE_SUPPLY" to normalized.id),
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Updated cleaning supply '${normalized.name}' (${normalized.stockLevel.displayName})",
      activityDeepLink = "familyos://chores"
    ) { hid, uids -> cloudWorkspaceSyncRepo.upsertChoreSupply(hid, normalized, uids).getOrThrow() }
    showBanner("Saved cleaning supply '${normalized.name}'.")
  }
}

internal fun MainViewModel.performDeleteChoreSupply(supplyId: String) {
  viewModelScope.launch {
    val existing = repository.getCurrentChoreSuppliesSnapshot().firstOrNull { it.id == supplyId }
    if (existing != null) {
      if (!requireSpaceDelete(GovernanceSpace.CHORES, existing.createdByUid, existing.createdByMemberId, existing.createdByName)) return@launch
    } else if (!actorGovernance.value.isAdmin) {
      showBanner("🔒 Only an Admin or creator can remove this cleaning supply.")
      return@launch
    }
    repository.deleteChoreSupply(supplyId)
    launchCloudSync(
      clearQueueEntities = listOf("CHORE_SUPPLY" to supplyId),
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.DELETED,
      activitySummary = "Removed cleaning supply '${existing?.name ?: "supply"}'",
      activityDeepLink = "familyos://chores"
    ) { hid, _ -> cloudWorkspaceSyncRepo.deleteChoreSupply(hid, supplyId).getOrThrow() }
    showBanner("Removed '${existing?.name ?: "supply"}' from Cleaning Supplies.")
  }
}

internal fun MainViewModel.performCycleChoreSupplyStock(supply: ChoreSupplyItem) {
  if (!requireSpaceCheckOff(GovernanceSpace.CHORES)) return
  val actorName = getActivePersonName()
  val cycled = ChoreEngine.cycleSupplyStockLevel(supply, updatedByName = actorName)
  viewModelScope.launch {
    repository.saveChoreSupply(cycled)
    val isOwnerOrAdmin = isCurrentActorOwnerOrAdmin(
      cycled.createdByUid, cycled.createdByMemberId, cycled.createdByName
    )
    launchCloudSync(
      clearQueueEntities = listOf("CHORE_SUPPLY" to cycled.id),
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Updated cleaning supply '${cycled.name}' to ${cycled.stockLevel.displayName}",
      activityDeepLink = "familyos://chores"
    ) { hid, uids ->
      if (isOwnerOrAdmin) cloudWorkspaceSyncRepo.upsertChoreSupply(hid, cycled, uids).getOrThrow()
      else cloudWorkspaceSyncRepo.updateChoreSupplyStockPartial(
        hid, cycled.id, cycled.stockLevel, cycled.quantity, actorName
      ).getOrThrow()
    }
    showBanner("Marked '${cycled.name}' as ${cycled.stockLevel.displayName}.")
  }
}

internal fun MainViewModel.performAdjustChoreSupplyQuantity(supply: ChoreSupplyItem, delta: Double) {
  if (!requireSpaceCheckOff(GovernanceSpace.CHORES)) return
  val actorName = getActivePersonName()
  val nextQty = (supply.quantity + delta).coerceAtLeast(0.0)
  val nextLevel = when {
    nextQty <= 0.0 -> StockLevel.EMPTY
    nextQty <= supply.minQuantity -> StockLevel.LOW
    nextQty < supply.minQuantity * 1.75 -> StockLevel.HALF
    else -> StockLevel.FULL
  }
  val updated = supply.copy(quantity = nextQty, stockLevel = nextLevel, updatedByMemberName = actorName)
  viewModelScope.launch {
    repository.saveChoreSupply(updated)
    val isOwnerOrAdmin = isCurrentActorOwnerOrAdmin(
      updated.createdByUid, updated.createdByMemberId, updated.createdByName
    )
    launchCloudSync(
      clearQueueEntities = listOf("CHORE_SUPPLY" to updated.id),
      activityCategory = ActivityCategory.CHORE,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Adjusted '${updated.name}' stock (${updated.stockLevel.displayName})",
      activityDeepLink = "familyos://chores"
    ) { hid, uids ->
      if (isOwnerOrAdmin) cloudWorkspaceSyncRepo.upsertChoreSupply(hid, updated, uids).getOrThrow()
      else cloudWorkspaceSyncRepo.updateChoreSupplyStockPartial(
        hid, updated.id, updated.stockLevel, updated.quantity, actorName
      ).getOrThrow()
    }
  }
}

internal fun MainViewModel.performPushChoreSupplyToShopping(supply: ChoreSupplyItem) {
  if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return
  viewModelScope.launch {
    val (uid, memId, actorName) = currentActorAttribution()
    val grocery = ChoreEngine.buildSupplyRestockGroceryItem(supply, actorName).copy(
      createdByUid = uid, createdByMemberId = memId, createdByName = actorName
    )
    repository.saveGroceryItem(grocery)
    WidgetUpdateDispatcher.refreshAll(getApplication())
    launchCloudSync(
      clearQueueEntities = listOf("GROCERY_ITEM" to grocery.id),
      activityCategory = ActivityCategory.GROCERY,
      activityAction = ActivityAction.ADDED,
      activitySummary = "Added cleaning supply '${supply.name}' to Kitchen Shopping List",
      activityDeepLink = "familyos://grocery"
    ) { hid, uids -> cloudHouseholdRepo.createGroceryItem(grocery, hid, uids).getOrThrow() }
    showBanner("Added '${supply.name}' to Kitchen Shopping List.")
  }
}

internal fun MainViewModel.performPushAllLowChoreSuppliesToShopping() {
  if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return
  viewModelScope.launch {
    val lowSupplies = repository.getCurrentChoreSuppliesSnapshot().filter { ChoreEngine.supplyNeedsRestock(it) }
    if (lowSupplies.isEmpty()) {
      showBanner("All cleaning supplies are well stocked!")
      return@launch
    }
    val (uid, memId, actorName) = currentActorAttribution()
    val groceries = lowSupplies.map { sup ->
      ChoreEngine.buildSupplyRestockGroceryItem(sup, actorName).copy(
        createdByUid = uid, createdByMemberId = memId, createdByName = actorName
      )
    }
    groceries.forEach { repository.saveGroceryItem(it) }
    WidgetUpdateDispatcher.refreshAll(getApplication())
    launchCloudSync(
      clearQueueEntities = groceries.map { "GROCERY_ITEM" to it.id },
      activityCategory = ActivityCategory.GROCERY,
      activityAction = ActivityAction.ADDED,
      activitySummary = "Synced ${groceries.size} low cleaning supply item(s) to Kitchen Shopping List",
      activityDeepLink = "familyos://grocery"
    ) { hid, uids ->
      groceries.forEach { g -> cloudHouseholdRepo.createGroceryItem(g, hid, uids).getOrThrow() }
    }
    showBanner("Sent ${groceries.size} low cleaning supply item(s) to Kitchen Shopping List!")
  }
}

private fun wishlistActivityCategoryFor(space: SpaceWorkspace): ActivityCategory = when (space) {
  SpaceWorkspace.KITCHEN -> ActivityCategory.INVENTORY
  SpaceWorkspace.CHORES -> ActivityCategory.CHORE
  SpaceWorkspace.WARDROBE -> ActivityCategory.WARDROBE
  SpaceWorkspace.BODY_CARE -> ActivityCategory.BODY_CARE
  SpaceWorkspace.LIBRARY_GROWTH -> ActivityCategory.LIBRARY_GROWTH
  SpaceWorkspace.FINANCE -> ActivityCategory.FINANCE
}

private fun wishlistDeepLinkFor(space: SpaceWorkspace): String = when (space) {
  SpaceWorkspace.KITCHEN -> "familyos://inventory"
  SpaceWorkspace.CHORES -> "familyos://chores"
  SpaceWorkspace.WARDROBE -> "familyos://wardrobe"
  SpaceWorkspace.BODY_CARE -> "familyos://bodycare"
  SpaceWorkspace.LIBRARY_GROWTH -> "familyos://library"
  SpaceWorkspace.FINANCE -> "familyos://finance"
}

internal fun MainViewModel.performRunAiWishlistAudit(
  space: SpaceWorkspace,
  focusPillars: Set<WishlistGoalPillar>,
  customFocus: String
) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Wishlist Audit is disabled for your profile.")
    return
  }
  wishlistAuditJobs[space]?.cancel()
  wishlistAuditJobs[space] = viewModelScope.launch {
    val context = SpaceAuditContext(
      space = space,
      householdName = _householdName.value,
      activeMemberName = getActivePersonName(),
      currencySymbol = _appSettings.value.currencySymbol,
      familyMembers = familyMembers.value,
      inventory = inventory.value,
      recipes = recipes.value,
      plannedMeals = plannedMeals.value,
      groceryItems = groceryItems.value,
      chores = chores.value,
      choreSupplies = choreSupplies.value,
      wardrobeItems = wardrobeItems.value,
      outfitPlans = outfitPlans.value,
      wardrobeCapsules = wardrobeCapsules.value,
      bodyCareRoutines = bodyCareRoutines.value,
      bodyCareProducts = bodyCareProducts.value,
      libraryBooks = libraryBooks.value,
      studyAreas = studyAreas.value,
      growthGoals = growthGoals.value,
      existingWishlistItems = wishlistItems.value
    )
    _spaceWishlistAiStates.value = _spaceWishlistAiStates.value + (
      space to SpaceWishlistAiState.Loading(AiWishlistEngine.buildAuditProgressMessage(context))
    )
    val result = AiWishlistEngine.generateSpaceWishlistAudit(context, focusPillars, customFocus)
    result.onSuccess { audit ->
      _spaceWishlistAiStates.value = _spaceWishlistAiStates.value + (
        space to SpaceWishlistAiState.Success(
          auditHeadline = audit.auditHeadline,
          suggestions = audit.suggestions,
          auditedAtMillis = System.currentTimeMillis()
        )
      )
    }.onFailure { err ->
      val message = err.localizedMessage?.takeIf { it.isNotBlank() }
        ?: "Could not complete AI audit right now. Check your connection and try again."
      _spaceWishlistAiStates.value = _spaceWishlistAiStates.value + (
        space to SpaceWishlistAiState.Error(message)
      )
    }
  }
}

internal fun MainViewModel.performSaveAiWishlistSuggestion(
  suggestion: AiWishlistSuggestion,
  isPrivate: Boolean
) {
  if (!requireSpaceCreate(GovernanceSpace.WISHLISTS)) return
  val (uid, memId, name) = currentActorAttribution()
  saveWishlistItem(
    suggestion.toWishlistItem(
      isPrivate = isPrivate,
      ownerMemberId = memId,
      ownerMemberName = name,
      ownerUid = uid
    )
  )
  dismissAiWishlistSuggestion(suggestion.space, suggestion.id)
}

internal fun MainViewModel.performDismissAiWishlistSuggestion(space: SpaceWorkspace, suggestionId: String) {
  val current = _spaceWishlistAiStates.value[space] as? SpaceWishlistAiState.Success ?: return
  _spaceWishlistAiStates.value = _spaceWishlistAiStates.value + (
    space to current.copy(suggestions = current.suggestions.filterNot { it.id == suggestionId })
  )
}

internal fun MainViewModel.performSaveWishlistItem(item: WishlistItem) {
  viewModelScope.launch {
    val existing = repository.getCurrentWishlistItemsSnapshot().firstOrNull { it.id == item.id }
    if (existing == null) {
      if (!requireSpaceCreate(GovernanceSpace.WISHLISTS)) return@launch
    } else if (!requireSpaceEdit(
        GovernanceSpace.WISHLISTS,
        existing.effectiveCreatedByUid,
        existing.effectiveCreatedByMemberId,
        existing.effectiveCreatedByName
      )
    ) {
      return@launch
    }
    val now = System.currentTimeMillis()
    val (uid, memId, name) = currentActorAttribution()
    val ownerUid = existing?.ownerUid?.ifBlank { uid } ?: item.ownerUid.ifBlank { uid }
    val normalized = item.copy(
      title = item.title.trim().take(140).ifBlank { "Wishlist Item" },
      categoryTag = item.categoryTag.trim().take(60).ifBlank { "General" },
      goalPillars = item.goalPillars.distinct().ifEmpty { listOf(WishlistGoalPillar.ORGANIZATION) },
      estimatedCostCents = item.estimatedCostCents.coerceAtLeast(0),
      rationale = item.rationale.trim().take(600),
      notes = item.notes.trim().take(600),
      ownerMemberId = existing?.ownerMemberId?.ifBlank { memId } ?: item.ownerMemberId.ifBlank { memId },
      ownerMemberName = existing?.ownerMemberName?.ifBlank { name } ?: item.ownerMemberName.ifBlank { name },
      ownerUid = ownerUid,
      createdByUid = existing?.createdByUid?.ifBlank { ownerUid } ?: item.createdByUid.ifBlank { ownerUid },
      createdByMemberId = existing?.createdByMemberId?.ifBlank { memId } ?: item.createdByMemberId.ifBlank { memId },
      createdByName = existing?.createdByName?.ifBlank { name } ?: item.createdByName.ifBlank { name },
      createdAtMillis = existing?.createdAtMillis?.takeIf { it > 0L }
        ?: if (item.createdAtMillis > 0L) item.createdAtMillis else now,
      updatedAtMillis = now
    )
    repository.saveWishlistItem(normalized)
    launchCloudSync(
      clearQueueEntities = listOf("WISHLIST_ITEM" to normalized.id),
      activityCategory = if (normalized.isPrivate) null else wishlistActivityCategoryFor(normalized.space),
      activityAction = ActivityAction.UPDATED,
      activitySummary = "Saved '${normalized.title}' to ${normalized.space.title} wishlist",
      activityDeepLink = wishlistDeepLinkFor(normalized.space)
    ) { hid, uids -> cloudWorkspaceSyncRepo.upsertWishlistItem(hid, normalized, uids).getOrThrow() }
    val visibilityLabel = if (normalized.isPrivate) "Private Wishlist" else "${normalized.space.title} Wishlist"
    showBanner("Saved '${normalized.title}' to $visibilityLabel.")
  }
}

internal fun MainViewModel.performToggleWishlistItemPurchased(item: WishlistItem) {
  if (!requireSpaceCheckOff(GovernanceSpace.WISHLISTS)) return
  val nextPurchased = !item.purchased
  val now = System.currentTimeMillis()
  val updated = item.copy(
    purchased = nextPurchased,
    purchasedAtMillis = if (nextPurchased) now else 0L,
    updatedAtMillis = now
  )
  viewModelScope.launch {
    repository.saveWishlistItem(updated)
    val isOwnerOrAdmin = isCurrentActorOwnerOrAdmin(
      updated.effectiveCreatedByUid, updated.effectiveCreatedByMemberId, updated.effectiveCreatedByName
    )
    launchCloudSync(
      clearQueueEntities = listOf("WISHLIST_ITEM" to updated.id),
      activityCategory = if (updated.isPrivate) null else wishlistActivityCategoryFor(updated.space),
      activityAction = ActivityAction.COMPLETED,
      activitySummary = if (nextPurchased) {
        "Checked off '${updated.title}' on ${updated.space.title} wishlist"
      } else "Reopened '${updated.title}' on ${updated.space.title} wishlist",
      activityDeepLink = wishlistDeepLinkFor(updated.space)
    ) { hid, uids ->
      if (isOwnerOrAdmin) cloudWorkspaceSyncRepo.upsertWishlistItem(hid, updated, uids).getOrThrow()
      else cloudWorkspaceSyncRepo.updateWishlistPurchasedPartial(
        hid, updated.id, updated.purchased, updated.purchasedAtMillis
      ).getOrThrow()
    }
    showBanner(
      if (nextPurchased) "Marked '${updated.title}' as purchased."
      else "Moved '${updated.title}' back to To Buy."
    )
  }
}

internal fun MainViewModel.performDeleteWishlistItem(itemId: String) {
  viewModelScope.launch {
    val existing = repository.getCurrentWishlistItemsSnapshot().firstOrNull { it.id == itemId }
    if (existing != null) {
      if (!requireSpaceDelete(
          GovernanceSpace.WISHLISTS,
          existing.effectiveCreatedByUid,
          existing.effectiveCreatedByMemberId,
          existing.effectiveCreatedByName
        )
      ) return@launch
    } else if (!actorGovernance.value.isAdmin) {
      showBanner("🔒 Only an Admin or wishlist creator can remove this item.")
      return@launch
    }
    repository.deleteWishlistItem(itemId)
    launchCloudSync(
      clearQueueEntities = listOf("WISHLIST_ITEM" to itemId),
      activityCategory = if (existing == null || existing.isPrivate) null else wishlistActivityCategoryFor(existing.space),
      activityAction = ActivityAction.DELETED,
      activitySummary = "Removed '${existing?.title ?: "item"}' from wishlist",
      activityDeepLink = existing?.space?.let { wishlistDeepLinkFor(it) } ?: "familyos://today"
    ) { hid, _ -> cloudWorkspaceSyncRepo.deleteWishlistItem(hid, itemId).getOrThrow() }
    showBanner("Removed '${existing?.title ?: "wishlist item"}'.")
  }
}
