package com.example.familyos.ui

import com.example.familyos.data.remote.CloudHousehold
import com.example.familyos.data.remote.CloudHouseholdMembership
import com.example.familyos.data.remote.MembershipStatus
import com.example.familyos.domain.FamilyCodeGenerator
import com.example.familyos.domain.LocalAccountSummary
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.AdminAuditAction
import com.example.familyos.model.AdminAuditLogEntry
import com.example.familyos.model.AuthSessionPolicy
import com.example.familyos.model.AuthSessionState
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdActivityEvent
import com.example.familyos.model.HouseholdCreatorAuthority
import com.example.familyos.model.HouseholdRolePreset
import com.example.familyos.model.MemberPermissionProfile
import com.example.familyos.widget.WidgetUpdateDispatcher
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import androidx.lifecycle.viewModelScope

internal fun MainViewModel.performResolveGoogleDisplayName(user: FirebaseUser): String {
  val direct = user.displayName?.trim()
  if (!direct.isNullOrBlank()) return direct
  val emailPrefix = user.email?.substringBefore("@")?.trim().orEmpty()
  if (emailPrefix.isNotBlank()) {
    val formatted = emailPrefix
      .replace(Regex("[._\\-]+"), " ")
      .replace(Regex("\\d+$"), "")
      .trim()
      .split(Regex("\\s+"))
      .filter { it.isNotBlank() }
      .joinToString(" ") { part ->
        part.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString() }
      }
    if (formatted.isNotBlank()) return formatted
  }
  return "Household Member"
}

internal fun MainViewModel.performDefaultHouseholdNameFor(displayName: String): String {
  val firstName = displayName.trim().substringBefore(" ").trim()
  return if (firstName.isNotBlank()) "$firstName's Household" else "My Family Household"
}

internal fun MainViewModel.performUpdateHouseholdName(newName: String) {
  val clean = newName.trim().take(80)
  if (clean.isBlank()) return
  val access = _householdAccessState.value
  if (access is HouseholdAccessState.ApprovedMember && !access.isCreator) {
    showBanner("Only the household creator can rename the household.")
    return
  }
  _householdName.value = clean
  val uid = (_authSessionState.value as? AuthSessionState.SignedIn)?.uid
  persistHouseholdName(uid, clean)
  if (access is HouseholdAccessState.ApprovedMember) {
    _householdAccessState.value = access.copy(householdName = clean)
  }
  WidgetUpdateDispatcher.refreshAll(getApplication())
  viewModelScope.launch {
    val docId = _householdDocId.value
    val code = _householdInviteCode.value
    if (uid != null && docId.isNotBlank()) {
      cloudHouseholdRepo.renameHousehold(docId, code, clean)
    }
    recordAdminAuditLog(
      action = AdminAuditAction.HOUSEHOLD_RENAMED,
      targetLabel = clean,
      summary = "Renamed household to \"$clean\""
    )
    showBanner("Household name updated to \"$clean\".")
  }
}

internal fun MainViewModel.performCreateNewFamilyHousehold(customHouseholdName: String) {
  val user = Firebase.authOrNull()?.currentUser
  if (user == null) {
    _householdAccessState.value = HouseholdAccessState.NeedsHouseholdChoice(
      errorMessage = "Please sign in with Google first."
    )
    return
  }
  val displayName = performResolveGoogleDisplayName(user)
  val email = user.email.orEmpty()
  val cleanName = customHouseholdName.trim().take(80).ifBlank { performDefaultHouseholdNameFor(displayName) }

  _householdAccessState.value = HouseholdAccessState.NeedsHouseholdChoice(isSubmitting = true)
  viewModelScope.launch {
    val result = cloudHouseholdRepo.createHouseholdWithUniqueCode(
      householdName = cleanName,
      creatorDisplayName = displayName,
      creatorEmail = email
    )
    result.fold(
      onSuccess = { createdHousehold ->
        performEnterApprovedHousehold(user, createdHousehold)
        showBanner("Created \"$cleanName\"! Share code ${createdHousehold.inviteCode} so family can request to join.")
      },
      onFailure = { err ->
        _householdAccessState.value = HouseholdAccessState.NeedsHouseholdChoice(
          errorMessage = err.message ?: "Could not create household right now. Check your connection and try again."
        )
      }
    )
  }
}

internal fun MainViewModel.performRequestJoinHouseholdByCode(rawCode: String, selectedRole: String) {
  val user = Firebase.authOrNull()?.currentUser
  if (user == null) {
    _householdAccessState.value = HouseholdAccessState.NeedsHouseholdChoice(
      errorMessage = "Please sign in with Google first."
    )
    return
  }
  val displayName = performResolveGoogleDisplayName(user)
  val email = user.email.orEmpty()
  val normalized = FamilyCodeGenerator.normalizeCode(rawCode)

  _householdAccessState.value = HouseholdAccessState.NeedsHouseholdChoice(isSubmitting = true)
  viewModelScope.launch {
    val result = cloudHouseholdRepo.requestJoinByFamilyCode(
      rawCode = normalized,
      displayName = displayName,
      email = email,
      role = selectedRole
    )
    result.fold(
      onSuccess = { membership ->
        if (membership.status == MembershipStatus.APPROVED) {
          val household = cloudHouseholdRepo.getHouseholdById(membership.householdId).getOrNull()
          if (household != null) {
            performEnterApprovedHousehold(user, household)
            showBanner("Welcome back to ${household.householdName}!")
          } else {
            _householdAccessState.value = HouseholdAccessState.PendingApproval(membership)
            performStartObservingUserMembershipUnlock(user)
          }
        } else {
          _householdAccessState.value = HouseholdAccessState.PendingApproval(membership)
          _syncStatus.value = "Awaiting Approval (${membership.inviteCode})"
          performStartObservingUserMembershipUnlock(user)
          showBanner("Join request sent to ${membership.householdName}! Waiting for creator approval.")
        }
      },
      onFailure = { err ->
        _householdAccessState.value = HouseholdAccessState.NeedsHouseholdChoice(
          errorMessage = err.message ?: "Unable to verify that family code. Please check and try again."
        )
      }
    )
  }
}

internal fun MainViewModel.performCancelPendingJoinRequest() {
  val pendingState = _householdAccessState.value as? HouseholdAccessState.PendingApproval ?: return
  _householdAccessState.value = pendingState.copy(isActionLoading = true)
  viewModelScope.launch {
    cloudHouseholdRepo.cancelPendingJoinRequest(pendingState.membership.id).fold(
      onSuccess = {
        userMembershipListenerJob?.cancel()
        userMembershipListenerJob = null
        _householdAccessState.value = HouseholdAccessState.NeedsHouseholdChoice()
        showBanner("Cancelled your join request.")
      },
      onFailure = { err ->
        _householdAccessState.value = pendingState.copy(isActionLoading = false)
        showBanner(err.message ?: "Could not cancel request right now.")
      }
    )
  }
}

internal fun MainViewModel.performApproveJoinRequest(
  membership: CloudHouseholdMembership,
  assignedPreset: HouseholdRolePreset
) {
  viewModelScope.launch {
    cloudHouseholdRepo.approveMembershipRequest(
      membership = membership,
      assignedRole = assignedPreset.shortLabel
    ).fold(
      onSuccess = {
        val memberId = primaryMemberIdForUid(membership.userId)
        val profile = MemberPermissionProfile.fromPreset(
          preset = assignedPreset,
          memberId = memberId,
          memberUid = membership.userId,
          displayName = membership.displayName
        )
        val nextPolicy = _permissionsPolicy.value.copy(
          profilesByMemberId = _permissionsPolicy.value.profilesByMemberId + (memberId to profile)
        )
        persistAndSyncPermissionsPolicy(
          updatedPolicy = nextPolicy,
          activitySummary = "Approved ${membership.displayName} as ${assignedPreset.displayName}"
        )
        recordAdminAuditLog(
          action = AdminAuditAction.MEMBER_APPROVED,
          targetLabel = membership.displayName,
          summary = "Approved ${membership.displayName} into ${_householdName.value} with ${assignedPreset.displayName} permissions"
        )
        showBanner("Approved ${membership.displayName} as ${assignedPreset.displayName}! They can now enter ${_householdName.value} directly.")
      },
      onFailure = { err ->
        showBanner(err.message ?: "Could not approve ${membership.displayName}.")
      }
    )
  }
}

internal fun MainViewModel.performDeclineJoinRequest(membership: CloudHouseholdMembership) {
  viewModelScope.launch {
    cloudHouseholdRepo.declineMembershipRequest(membership.id).fold(
      onSuccess = {
        recordAdminAuditLog(
          action = AdminAuditAction.MEMBER_DECLINED,
          targetLabel = membership.displayName,
          summary = "Declined join request from ${membership.displayName}"
        )
        showBanner("Declined join request from ${membership.displayName}.")
      },
      onFailure = { err ->
        showBanner(err.message ?: "Could not decline request right now.")
      }
    )
  }
}

internal fun MainViewModel.performRegenerateUniqueFamilyCode() {
  val access = _householdAccessState.value as? HouseholdAccessState.ApprovedMember ?: return
  if (!access.isCreator) {
    showBanner("Only the household creator can generate a new family code.")
    return
  }
  viewModelScope.launch {
    cloudHouseholdRepo.regenerateFamilyCode(
      householdId = access.householdId,
      oldCode = _householdInviteCode.value,
      householdName = _householdName.value
    ).fold(
      onSuccess = { newCode ->
        _householdInviteCode.value = newCode
        _creatorAuthority.value = _creatorAuthority.value.copy(foundingInviteCode = newCode)
        _householdAccessState.value = access.copy(inviteCode = newCode)
        val uid = Firebase.authOrNull()?.currentUser?.uid
        if (uid != null) {
          persistApprovedHouseholdCache(uid, access.householdId, newCode, true)
        }
        _syncStatus.value = "Cloud Synced ($newCode)"
        recordAdminAuditLog(
          action = AdminAuditAction.INVITE_CODE_ROTATED,
          targetLabel = newCode,
          summary = "Rotated unique family invite code to $newCode"
        )
        showBanner("Generated new unique family code: $newCode. Approved members keep direct access.")
      },
      onFailure = { err ->
        showBanner(err.message ?: "Could not generate a new family code right now.")
      }
    )
  }
}

internal fun MainViewModel.performToggleHouseholdInvitesLocked(locked: Boolean) {
  val gov = actorGovernance.value
  if (!gov.canManageInvites()) {
    showBanner("Only the Founding Creator can pause or resume new family joins.")
    return
  }
  val access = _householdAccessState.value
  _householdInvitesLocked.value = locked
  val nextPolicy = _permissionsPolicy.value.copy(invitesLocked = locked)
  persistAndSyncPermissionsPolicy(
    updatedPolicy = nextPolicy,
    activitySummary = if (locked) "Paused new family invite joins" else "Resumed new family invite joins"
  )
  viewModelScope.launch {
    if (access is HouseholdAccessState.ApprovedMember && access.isCreator) {
      cloudHouseholdRepo.setHouseholdInvitesLocked(
        householdId = access.householdId,
        currentCode = _householdInviteCode.value,
        locked = locked
      ).onFailure { err ->
        showBanner(err.message ?: "Could not sync invite lock state to cloud right now.")
      }
    }
    recordAdminAuditLog(
      action = AdminAuditAction.INVITE_LOCK_TOGGLED,
      targetLabel = if (locked) "Invites Paused" else "Invites Open",
      summary = if (locked) {
        "Paused new family joins for ${_householdName.value} (existing members keep full access)"
      } else {
        "Re-opened family joins for ${_householdName.value}"
      }
    )
    showBanner(
      if (locked) "Paused new family joins. Existing approved members keep access."
      else "Re-opened family invite joins."
    )
  }
}

internal fun MainViewModel.performTransferHouseholdOwnership(
  targetMember: FamilyMember,
  onResult: (Boolean, String) -> Unit
) {
  val gov = actorGovernance.value
  if (!gov.canTransferOwnership()) {
    val msg = "Only the Founding Creator can transfer household ownership."
    showBanner(msg)
    onResult(false, msg)
    return
  }
  if (_isTransferringOwnership.value) return
  val access = _householdAccessState.value
  viewModelScope.launch {
    _isTransferringOwnership.value = true
    try {
      if (access is HouseholdAccessState.ApprovedMember) {
        val currentUser = Firebase.authOrNull()?.currentUser
        val targetUid = targetMember.linkedUid.ifBlank {
          _approvedMemberUids.value.firstOrNull { primaryMemberIdForUid(it) == targetMember.id }.orEmpty()
        }
        if (currentUser == null || targetUid.isBlank() || targetUid == currentUser.uid) {
          val msg = "${targetMember.name} must be an approved Google-linked household member before receiving ownership."
          showBanner(msg)
          onResult(false, msg)
          return@launch
        }
        val result = cloudHouseholdRepo.transferHouseholdOwnership(
          householdId = access.householdId,
          currentCode = _householdInviteCode.value,
          newOwnerUid = targetUid
        )
        result.fold(
          onSuccess = {
            val nextAdmins = (_householdAdminUids.value + listOf(targetUid, currentUser.uid))
              .filter { it.isNotBlank() }
              .distinct()
            _householdAdminUids.value = nextAdmins
            _creatorAuthority.value = _creatorAuthority.value.copy(
              creatorMemberId = targetMember.id,
              creatorMemberName = targetMember.name,
              creatorGoogleUid = targetUid,
              isJoinedExternalHousehold = true
            )
            _householdAccessState.value = access.copy(isCreator = false)
            persistApprovedHouseholdCache(
              uid = currentUser.uid,
              householdId = access.householdId,
              inviteCode = _householdInviteCode.value,
              isCreator = false,
              memberUids = _approvedMemberUids.value
            )
            creatorRequestsListenerJob?.cancel()
            creatorRequestsListenerJob = null
            _pendingJoinRequests.value = emptyList()

            val newOwnerProfile = MemberPermissionProfile.fromPreset(
              preset = HouseholdRolePreset.CO_ADMIN,
              memberId = targetMember.id,
              memberUid = targetUid,
              displayName = targetMember.name
            )
            val previousOwnerId = primaryMemberIdForUid(currentUser.uid)
            val previousOwnerName = gov.actorName.ifBlank { getActivePersonName() }
            val previousOwnerProfile = MemberPermissionProfile.fromPreset(
              preset = HouseholdRolePreset.CO_ADMIN,
              memberId = previousOwnerId,
              memberUid = currentUser.uid,
              displayName = previousOwnerName
            )
            val nextPolicy = _permissionsPolicy.value.copy(
              adminUids = nextAdmins,
              profilesByMemberId = _permissionsPolicy.value.profilesByMemberId +
                (targetMember.id to newOwnerProfile) +
                (previousOwnerId to previousOwnerProfile)
            )
            persistAndSyncPermissionsPolicy(
              updatedPolicy = nextPolicy,
              activitySummary = "Transferred household ownership to ${targetMember.name}"
            )
            val updatedTarget = targetMember.copy(role = "Household Creator")
            repository.saveFamilyMember(updatedTarget)
            val memberUids = (_approvedMemberUids.value + currentUser.uid).filter { it.isNotBlank() }.distinct()
            cloudWorkspaceSyncRepo.upsertProfile(access.householdId, updatedTarget, memberUids)

            recordAdminAuditLog(
              action = AdminAuditAction.OWNERSHIP_TRANSFERRED,
              targetLabel = targetMember.name,
              summary = "Transferred household ownership to ${targetMember.name} (previous owner retained as Co-Admin)"
            )
            val msg = "Transferred ownership of ${_householdName.value} to ${targetMember.name}. You remain a Co-Admin."
            showBanner(msg)
            onResult(true, msg)
          },
          onFailure = { err ->
            val msg = err.message ?: "Could not transfer ownership right now. Please try again."
            showBanner(msg)
            onResult(false, msg)
          }
        )
      } else {
        _creatorAuthority.value = _creatorAuthority.value.copy(
          creatorMemberId = targetMember.id,
          creatorMemberName = targetMember.name
        )
        repository.saveFamilyMember(targetMember.copy(role = "Household Creator"))
        recordAdminAuditLog(
          action = AdminAuditAction.OWNERSHIP_TRANSFERRED,
          targetLabel = targetMember.name,
          summary = "Transferred local household lead role to ${targetMember.name}"
        )
        val msg = "Transferred household lead role to ${targetMember.name}."
        showBanner(msg)
        onResult(true, msg)
      }
    } finally {
      _isTransferringOwnership.value = false
    }
  }
}

internal fun MainViewModel.performRecordAdminAuditLog(
  action: AdminAuditAction,
  targetLabel: String,
  summary: String
) {
  val gov = actorGovernance.value
  val actorUid = gov.actorUid.ifBlank { currentUidOrEmpty() }
  val actorName = gov.actorName.ifBlank { getActivePersonName() }
  val entry = AdminAuditLogEntry(
    id = "audit_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}",
    action = action,
    category = action.defaultCategory,
    actorUid = actorUid,
    actorName = actorName,
    actorRoleBadge = gov.roleBadgeLabel,
    targetLabel = targetLabel.trim().take(120),
    summary = summary.trim().take(280),
    timestampMillis = System.currentTimeMillis()
  )
  viewModelScope.launch {
    repository.saveAdminAuditLog(entry)
    val ctx = activeCloudSyncContext()
    if (ctx != null && gov.isAdmin) {
      val (hid, uids) = ctx
      cloudWorkspaceSyncRepo.publishAdminAuditLog(hid, entry, uids)
    }
  }
}

internal fun MainViewModel.performClearAdminAuditLogs() {
  val gov = actorGovernance.value
  if (!gov.canClearAuditLogs()) {
    showBanner("Only the Founding Creator can clear the admin audit log.")
    return
  }
  viewModelScope.launch {
    repository.clearLocalAdminAuditLogs()
    val ctx = activeCloudSyncContext()
    if (ctx != null) {
      cloudWorkspaceSyncRepo.clearAllAdminAuditLogs(ctx.first)
    }
    showBanner("Cleared admin audit log history.")
  }
}

internal fun MainViewModel.performOnGoogleUserSignedIn(user: FirebaseUser) {
  val email = user.email ?: "Signed In"
  val displayName = performResolveGoogleDisplayName(user)

  _currentUserEmail.value = email
  _currentUserName.value = displayName
  _authSessionState.value = AuthSessionState.SignedIn(
    uid = user.uid,
    email = email,
    displayName = displayName,
    photoUrl = user.photoUrl?.toString()
  )
  _showSignInGate.value = false

  val cachedHouseholdId = readCachedApprovedHouseholdId(user.uid)
  val cachedCode = readCachedApprovedHouseholdCode(user.uid).orEmpty()
  val cachedIsCreator = readCachedApprovedIsCreator(user.uid)
  val savedName = readSavedHouseholdName(user.uid) ?: performDefaultHouseholdNameFor(displayName)
  _householdName.value = savedName

  if (cachedHouseholdId != null) {
    _householdDocId.value = cachedHouseholdId
    _householdInviteCode.value = cachedCode
    _householdAccessState.value = HouseholdAccessState.ApprovedMember(
      householdId = cachedHouseholdId,
      householdName = savedName,
      inviteCode = cachedCode,
      isCreator = cachedIsCreator
    )
  } else {
    _householdAccessState.value = HouseholdAccessState.CheckingMembership
  }

  startObservingPrivateFinance()
  viewModelScope.launch {
    repository.initializeSeedDataIfNeeded()
    performResolveMembershipAndEnterHousehold(user, cachedHouseholdId)
  }
}

private suspend fun MainViewModel.performResolveMembershipAndEnterHousehold(
  user: FirebaseUser,
  cachedHouseholdId: String?
) {
  val displayName = performResolveGoogleDisplayName(user)
  val email = user.email.orEmpty()

  val cloudHouseholdResult = cloudHouseholdRepo.getUserHousehold()
  val membershipsResult = cloudHouseholdRepo.getUserMemberships()

  val directHousehold = cloudHouseholdResult.getOrNull()
  val memberships = membershipsResult.getOrNull().orEmpty()
  val approvedMembership = memberships.firstOrNull { it.status == MembershipStatus.APPROVED }
  val pendingMembership = memberships.firstOrNull { it.status == MembershipStatus.PENDING }
  val declinedMembership = memberships.firstOrNull { it.status == MembershipStatus.DECLINED }

  val resolvedApprovedHousehold = directHousehold
    ?: approvedMembership?.let { cloudHouseholdRepo.getHouseholdById(it.householdId).getOrNull() }

  if (resolvedApprovedHousehold != null) {
    val finalCode = if (resolvedApprovedHousehold.ownerId == user.uid) {
      cloudHouseholdRepo.ensureCreatorCodeAndFoundingMembership(
        household = resolvedApprovedHousehold,
        creatorDisplayName = displayName,
        creatorEmail = email
      ).getOrDefault(resolvedApprovedHousehold.inviteCode)
    } else {
      resolvedApprovedHousehold.inviteCode
    }
    performEnterApprovedHousehold(user, resolvedApprovedHousehold.copy(inviteCode = finalCode))
    return
  }

  val waitingMembership = pendingMembership ?: declinedMembership
  if (waitingMembership != null) {
    clearApprovedHouseholdCache(user.uid)
    _householdAccessState.value = HouseholdAccessState.PendingApproval(waitingMembership)
    _syncStatus.value = if (waitingMembership.status == MembershipStatus.PENDING) {
      "Awaiting Approval (${waitingMembership.inviteCode})"
    } else {
      "Request Declined"
    }
    performStartObservingUserMembershipUnlock(user)
    return
  }

  if (cachedHouseholdId != null && (cloudHouseholdResult.isFailure || !isDeviceOnline.value)) {
    val cachedCode = readCachedApprovedHouseholdCode(user.uid).orEmpty()
    val cachedCreator = readCachedApprovedIsCreator(user.uid)
    val savedName = readSavedHouseholdName(user.uid) ?: performDefaultHouseholdNameFor(displayName)
    _householdAccessState.value = HouseholdAccessState.ApprovedMember(
      householdId = cachedHouseholdId,
      householdName = savedName,
      inviteCode = cachedCode,
      isCreator = cachedCreator
    )
    _syncStatus.value = "Offline Mode • Local Room Ready"
    return
  }

  clearApprovedHouseholdCache(user.uid)
  _householdAccessState.value = HouseholdAccessState.NeedsHouseholdChoice()
  _syncStatus.value = "Choose Create or Join Family"
}

internal suspend fun MainViewModel.performEnterApprovedHousehold(
  user: FirebaseUser,
  household: CloudHousehold
) {
  val displayName = performResolveGoogleDisplayName(user)
  val isCreator = household.ownerId == user.uid
  val cleanName = household.householdName.trim().ifBlank { performDefaultHouseholdNameFor(displayName) }
  val code = household.inviteCode.trim()

  _householdDocId.value = household.id
  _householdName.value = cleanName
  _householdInviteCode.value = code
  _householdInvitesLocked.value = household.invitesLocked
  _approvedMemberUids.value = household.memberUids.ifEmpty { listOf(user.uid) }
  val resolvedAdmins = (listOf(household.ownerId) + household.adminUids).filter { it.isNotBlank() }.distinct()
  _householdAdminUids.value = resolvedAdmins
  _permissionsPolicy.value = _permissionsPolicy.value.copy(
    adminUids = resolvedAdmins,
    invitesLocked = household.invitesLocked
  )
  persistHouseholdName(user.uid, cleanName)
  persistApprovedHouseholdCache(user.uid, household.id, code, isCreator, _approvedMemberUids.value)

  val creatorName = household.memberNames.firstOrNull()?.takeIf { it.isNotBlank() } ?: displayName
  _creatorAuthority.value = HouseholdCreatorAuthority(
    creatorMemberId = primaryMemberIdForUid(household.ownerId.ifBlank { user.uid }),
    creatorMemberName = if (isCreator) displayName else creatorName,
    creatorGoogleUid = household.ownerId.ifBlank { user.uid },
    creatorGoogleEmail = if (isCreator) user.email else null,
    foundingInviteCode = code,
    isJoinedExternalHousehold = !isCreator
  )

  performSyncLocalRoomMembersFromCloudHousehold(user, household)

  _householdAccessState.value = HouseholdAccessState.ApprovedMember(
    householdId = household.id,
    householdName = cleanName,
    inviteCode = code,
    isCreator = isCreator
  )
  _syncStatus.value = if (code.isNotBlank()) "Live Sync Active ($code)" else "Live Sync Active"

  userMembershipListenerJob?.cancel()
  userMembershipListenerJob = null
  performStartObservingLiveHousehold(user, household.id)
  if (isCreator) {
    performStartObservingCreatorRequests(household.id)
  } else {
    creatorRequestsListenerJob?.cancel()
    creatorRequestsListenerJob = null
    _pendingJoinRequests.value = emptyList()
    _approvedCloudMemberships.value = emptyList()
  }

  val workspaceAlreadyInitialized = cloudWorkspaceSyncRepo.hasWorkspaceSettings(household.id)
  if (isCreator && !workspaceAlreadyInitialized) {
    pushFullWorkspaceToCloudInternal(
      householdId = household.id,
      memberUids = household.memberUids.ifEmpty { listOf(user.uid) },
      deleteMissingRemote = false
    )
    cloudWorkspaceSyncRepo.upsertPermissionsPolicy(
      householdId = household.id,
      policy = _permissionsPolicy.value,
      adminUids = resolvedAdmins,
      coMemberUids = household.memberUids.ifEmpty { listOf(user.uid) }
    )
  }
  startObservingCloudHousehold(household.id)
}

internal suspend fun MainViewModel.performSyncLocalRoomMembersFromCloudHousehold(
  user: FirebaseUser,
  household: CloudHousehold
) {
  val displayName = performResolveGoogleDisplayName(user)
  val primaryId = primaryMemberIdForUid(user.uid)
  val currentLocal = repository.getCurrentMembersSnapshot()
  val localById = currentLocal.associateBy { it.id }
  val palette = listOf("#10B981", "#0284C7", "#8B5CF6", "#F59E0B", "#EC4899", "#06B6D4")
  val sampleNames = setOf("Sarah", "Mark", "Chloe", "Leo")

  val cloudPairs: List<Pair<String, String>> = household.memberUids.mapIndexed { idx, memberUid ->
    val rawName = household.memberNames.getOrNull(idx)?.trim().orEmpty()
    val resolvedName = when {
      memberUid == user.uid -> rawName.ifBlank { displayName }
      rawName.isNotBlank() && rawName !in sampleNames -> rawName
      else -> "Family Member ${idx + 1}"
    }
    memberUid to resolvedName
  }.ifEmpty { listOf(user.uid to displayName) }

  val userPhotoUri = _appSettings.value.customAccountAvatarUri.ifBlank {
    user.photoUrl?.toString().orEmpty()
  }

  val membersToPersist = cloudPairs.mapIndexed { idx, (memberUid, memberName) ->
    val id = primaryMemberIdForUid(memberUid)
    val existing = localById[id]
    val isCloudCoAdmin = memberUid in household.adminUids && memberUid != household.ownerId
    val role = when {
      memberUid == household.ownerId -> "Creator"
      isCloudCoAdmin -> "Co-Admin"
      existing != null && existing.role.isNotBlank() && !existing.role.equals("Co-Admin", ignoreCase = true) -> existing.role
      else -> "Family Member"
    }
    val resolvedAvatarUri = if (memberUid == user.uid) {
      userPhotoUri.ifBlank { existing?.avatarPhotoUri.orEmpty() }
    } else {
      existing?.avatarPhotoUri.orEmpty()
    }
    existing?.copy(
      name = memberName,
      role = role,
      linkedUid = memberUid,
      avatarPhotoUri = resolvedAvatarUri
    ) ?: FamilyMember(
      id = id,
      name = memberName,
      role = role,
      avatarColorHex = palette[idx % palette.size],
      portionMultiplier = 1.0,
      linkedUid = memberUid,
      avatarPhotoUri = resolvedAvatarUri
    )
  }

  val primaryMember = membersToPersist.firstOrNull { it.id == primaryId } ?: FamilyMember(
    id = primaryId,
    name = displayName,
    role = when {
      household.ownerId == user.uid -> "Creator"
      user.uid in household.adminUids -> "Co-Admin"
      else -> "Family Member"
    },
    avatarColorHex = "#10B981",
    portionMultiplier = 1.0,
    linkedUid = user.uid,
    avatarPhotoUri = userPhotoUri
  )
  val others = membersToPersist.filterNot { it.id == primaryMember.id }

  repository.replaceSampleMembersWithRealRoster(
    primaryMember = primaryMember,
    additionalMembers = others
  )
  _activePersonId.value = primaryMember.id
  persistActivePersonId(user.uid, primaryMember.id)
}

internal fun MainViewModel.performStartObservingUserMembershipUnlock(user: FirebaseUser) {
  userMembershipListenerJob?.cancel()
  userMembershipListenerJob = viewModelScope.launch {
    cloudHouseholdRepo.observeUserMemberships()
      .catch { }
      .collect { memberships ->
        val approved = memberships.firstOrNull { it.status == MembershipStatus.APPROVED }
        if (approved != null) {
          val household = cloudHouseholdRepo.getHouseholdById(approved.householdId).getOrNull()
          if (household != null) {
            performEnterApprovedHousehold(user, household)
            showBanner("Approved! Welcome to ${household.householdName}.")
          }
          return@collect
        }

        val pending = memberships.firstOrNull { it.status == MembershipStatus.PENDING }
        val declined = memberships.firstOrNull { it.status == MembershipStatus.DECLINED }
        val current = pending ?: declined
        if (current != null) {
          _householdAccessState.value = HouseholdAccessState.PendingApproval(current)
        } else if (_householdAccessState.value is HouseholdAccessState.PendingApproval) {
          _householdAccessState.value = HouseholdAccessState.NeedsHouseholdChoice()
        }
      }
  }
}

internal fun MainViewModel.performStartObservingCreatorRequests(householdId: String) {
  creatorRequestsListenerJob?.cancel()
  creatorRequestsListenerJob = viewModelScope.launch {
    cloudHouseholdRepo.observeCreatorHouseholdMemberships(householdId)
      .catch { }
      .collect { allMemberships ->
        _pendingJoinRequests.value = allMemberships
          .filter { it.status == MembershipStatus.PENDING }
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
        _approvedCloudMemberships.value = allMemberships
          .filter { it.status == MembershipStatus.APPROVED }
      }
  }
}

internal fun MainViewModel.performStartObservingLiveHousehold(user: FirebaseUser, householdId: String) {
  liveHouseholdListenerJob?.cancel()
  liveHouseholdListenerJob = viewModelScope.launch {
    cloudHouseholdRepo.observeHouseholdById(householdId)
      .catch { }
      .collect { latestHousehold ->
        if (latestHousehold == null) return@collect
        val isStillMember = latestHousehold.ownerId == user.uid || user.uid in latestHousehold.memberUids
        if (!isStillMember) {
          clearApprovedHouseholdCache(user.uid)
          cancelCloudListenersBeforeSignOut()
          _householdAccessState.value = HouseholdAccessState.NeedsHouseholdChoice(
            errorMessage = "You are no longer a member of ${latestHousehold.householdName}."
          )
          return@collect
        }
        val isCreator = latestHousehold.ownerId == user.uid
        val previousName = _householdName.value
        val previousOwnerUid = _creatorAuthority.value.creatorGoogleUid
        _householdName.value = latestHousehold.householdName
        _householdInviteCode.value = latestHousehold.inviteCode
        _householdInvitesLocked.value = latestHousehold.invitesLocked
        _approvedMemberUids.value = latestHousehold.memberUids
        val resolvedAdmins = (listOf(latestHousehold.ownerId) + latestHousehold.adminUids)
          .filter { it.isNotBlank() }
          .distinct()
        _householdAdminUids.value = resolvedAdmins
        _permissionsPolicy.value = _permissionsPolicy.value.copy(
          adminUids = resolvedAdmins,
          invitesLocked = latestHousehold.invitesLocked
        )
        if (latestHousehold.ownerId.isNotBlank() && latestHousehold.ownerId != previousOwnerUid) {
          val ownerMember = familyMembers.value.firstOrNull {
            it.linkedUid == latestHousehold.ownerId || it.id == primaryMemberIdForUid(latestHousehold.ownerId)
          }
          val ownerName = ownerMember?.name
            ?: if (isCreator) performResolveGoogleDisplayName(user) else latestHousehold.memberNames.firstOrNull().orEmpty().ifBlank { "Creator" }
          _creatorAuthority.value = HouseholdCreatorAuthority(
            creatorMemberId = primaryMemberIdForUid(latestHousehold.ownerId),
            creatorMemberName = ownerName,
            creatorGoogleUid = latestHousehold.ownerId,
            creatorGoogleEmail = if (isCreator) user.email else null,
            foundingInviteCode = latestHousehold.inviteCode,
            isJoinedExternalHousehold = !isCreator
          )
          if (isCreator) {
            performStartObservingCreatorRequests(latestHousehold.id)
          } else {
            creatorRequestsListenerJob?.cancel()
            creatorRequestsListenerJob = null
            _pendingJoinRequests.value = emptyList()
            _approvedCloudMemberships.value = emptyList()
          }
        }
        persistHouseholdName(user.uid, latestHousehold.householdName)
        persistApprovedHouseholdCache(
          user.uid,
          latestHousehold.id,
          latestHousehold.inviteCode,
          isCreator,
          latestHousehold.memberUids
        )
        _householdAccessState.value = HouseholdAccessState.ApprovedMember(
          householdId = latestHousehold.id,
          householdName = latestHousehold.householdName,
          inviteCode = latestHousehold.inviteCode,
          isCreator = isCreator
        )
        _syncStatus.value = if (latestHousehold.inviteCode.isNotBlank()) {
          "Live Sync Active (${latestHousehold.inviteCode})"
        } else {
          "Live Sync Active"
        }
        performSyncLocalRoomMembersFromCloudHousehold(user, latestHousehold)
        if (previousName != latestHousehold.householdName) {
          WidgetUpdateDispatcher.refreshAll(getApplication())
        }
      }
  }
}

internal fun MainViewModel.performContinueInGuestMode(rememberChoice: Boolean) {
  guestBypassedThisSession = true
  _rememberGuestOnLaunch.value = rememberChoice
  persistPreferGuestOnLaunch(rememberChoice)
  if (Firebase.authOrNull()?.currentUser == null) {
    val localAcct = _activeLocalAccount.value
    if (localAcct != null) {
      _authSessionState.value = AuthSessionState.LocalAccountSignedIn(
        accountId = localAcct.id,
        username = localAcct.username,
        displayName = localAcct.displayName,
        role = localAcct.role,
        isAdmin = localAcct.isAdmin,
        linkedMemberId = localAcct.linkedMemberId,
        avatarPhotoUri = localAcct.avatarPhotoUri
      )
      _syncStatus.value = "Account: ${localAcct.displayName} (On-Device)"
    } else {
      _authSessionState.value = AuthSessionState.GuestLocal(rememberGuestOnLaunch = rememberChoice)
      _syncStatus.value = "Guest Local Mode (On-Device)"
    }
    _householdAccessState.value = HouseholdAccessState.GuestLocal
  }
  _showSignInGate.value = false
}

internal fun MainViewModel.performRegisterLocalAccount(
  displayName: String,
  username: String,
  password: String,
  confirmPassword: String,
  role: String,
  requestedAdmin: Boolean,
  avatarPhotoUri: String,
  onResult: (Result<LocalAccountSummary>) -> Unit
) {
  viewModelScope.launch {
    val allowAdminGrant = actorGovernance.value.isAdmin ||
      (_authSessionState.value !is AuthSessionState.SignedIn && localAccounts.value.isEmpty())
    val result = repository.createLocalAccount(
      displayName = displayName,
      username = username,
      password = password,
      confirmPassword = confirmPassword,
      role = role,
      requestedAdmin = requestedAdmin,
      allowAdminGrant = allowAdminGrant,
      avatarPhotoUri = avatarPhotoUri
    )
    result.onSuccess { created ->
      applySignedInLocalAccountState(created, persistSelection = true)
      recordUnifiedActivityEvent(
        actorName = created.displayName,
        category = ActivityCategory.HOUSEHOLD,
        action = ActivityAction.ADDED,
        summary = "Created personal account @${created.username}",
        deepLinkUri = "familyos://sync"
      )
      showBanner("Welcome, ${created.displayName}! Account @${created.username} is ready.")
    }.onFailure { err ->
      showBanner(err.message ?: "Could not create account.")
    }
    onResult(result)
  }
}

internal fun MainViewModel.performSignInLocalAccount(
  username: String,
  password: String,
  onResult: (Result<LocalAccountSummary>) -> Unit
) {
  viewModelScope.launch {
    val result = repository.authenticateLocalAccount(username = username, password = password)
    result.onSuccess { account ->
      applySignedInLocalAccountState(account, persistSelection = true)
      showBanner("Signed in as ${account.displayName} (@${account.username})")
    }.onFailure { err ->
      showBanner(err.message ?: "Incorrect username or password.")
    }
    onResult(result)
  }
}

internal fun MainViewModel.performUpdateActiveAccountProfilePhoto(
  newPhotoUri: String,
  onDone: (Result<String>) -> Unit
) {
  viewModelScope.launch {
    val cleanUri = newPhotoUri.trim()
    val signedIn = _authSessionState.value as? AuthSessionState.SignedIn
    val localAcct = _activeLocalAccount.value
    val result = suspendRunCatching {
      if (signedIn != null) {
        val updatedSettings = _appSettings.value.copy(customAccountAvatarUri = cleanUri)
        _appSettings.value = updatedSettings
        settingsStorageManager.saveAppSettings(updatedSettings)
        val effectiveMemberUri = cleanUri.ifBlank { signedIn.photoUrl.orEmpty() }
        val ownMemberId = primaryMemberIdForUid(signedIn.uid)
        repository.updateFamilyMemberAvatar(ownMemberId, effectiveMemberUri)
        if (localAcct != null) {
          repository.updateLocalAccountAvatar(localAcct.id, cleanUri).onSuccess {
            _activeLocalAccount.value = it
          }
        }
        if (cleanUri.isNotBlank()) {
          showBanner("Custom profile photo updated.")
        } else {
          showBanner("Restored Google account profile photo.")
        }
        effectiveMemberUri
      } else if (localAcct != null) {
        val updated = repository.updateLocalAccountAvatar(localAcct.id, cleanUri).getOrThrow()
        _activeLocalAccount.value = updated
        _authSessionState.value = AuthSessionState.LocalAccountSignedIn(
          accountId = updated.id,
          username = updated.username,
          displayName = updated.displayName,
          role = updated.role,
          isAdmin = updated.isAdmin,
          linkedMemberId = updated.linkedMemberId,
          avatarPhotoUri = updated.avatarPhotoUri
        )
        if (cleanUri.isNotBlank()) {
          showBanner("Profile photo updated for ${updated.displayName}.")
        } else {
          showBanner("Profile photo removed.")
        }
        updated.avatarPhotoUri
      } else {
        val updatedSettings = _appSettings.value.copy(customAccountAvatarUri = cleanUri)
        _appSettings.value = updatedSettings
        settingsStorageManager.saveAppSettings(updatedSettings)
        repository.updateFamilyMemberAvatar(_activePersonId.value, cleanUri)
        showBanner(if (cleanUri.isNotBlank()) "Profile photo updated." else "Profile photo removed.")
        cleanUri
      }
    }
    onDone(result)
  }
}

internal fun MainViewModel.performSignOutLocalAccount(openWelcomeGate: Boolean) {
  persistHasActiveLocalAccount(false)
  viewModelScope.launch {
    settingsStorageManager.saveActiveLocalAccountId("")
    _activeLocalAccount.value = null
    if (Firebase.authOrNull()?.currentUser == null) {
      _currentUserName.value = null
      _householdAccessState.value = HouseholdAccessState.GuestLocal
      _authSessionState.value = AuthSessionState.GuestLocal(rememberGuestOnLaunch = _rememberGuestOnLaunch.value)
      _syncStatus.value = "Guest Local Mode (On-Device)"
      if (openWelcomeGate) {
        _showSignInGate.value = true
      }
    }
    showBanner("Signed out of local account.")
  }
}

internal fun MainViewModel.performApplySignedInLocalAccountState(
  account: LocalAccountSummary,
  persistSelection: Boolean
) {
  _activeLocalAccount.value = account
  _activePersonId.value = account.linkedMemberId
  guestBypassedThisSession = true
  _showSignInGate.value = false
  if (persistSelection) {
    persistHasActiveLocalAccount(true)
  }
  if (Firebase.authOrNull()?.currentUser == null) {
    _currentUserName.value = account.displayName
    _householdAccessState.value = HouseholdAccessState.GuestLocal
    _authSessionState.value = AuthSessionState.LocalAccountSignedIn(
      accountId = account.id,
      username = account.username,
      displayName = account.displayName,
      role = account.role,
      isAdmin = account.isAdmin,
      linkedMemberId = account.linkedMemberId,
      avatarPhotoUri = account.avatarPhotoUri
    )
    _syncStatus.value = "Account: ${account.displayName} (On-Device)"
  }
  if (persistSelection) {
    viewModelScope.launch {
      settingsStorageManager.saveActiveLocalAccountId(account.id)
    }
  }
  refreshSyncDiagnostics()
}

internal fun MainViewModel.performClearHouseholdActivityLog() {
  if (!actorGovernance.value.isAdmin) {
    showBanner("Only a household Admin can clear the activity log.")
    return
  }
  if (_isClearingActivityLog.value) return
  viewModelScope.launch {
    _isClearingActivityLog.value = true
    try {
      val clearWatermark = System.currentTimeMillis()
      _activityClearedBeforeMillis.value = clearWatermark
      settingsStorageManager.saveActivityClearedBeforeMillis(clearWatermark)
      _cloudActivityFeed.value = emptyList()
      notifiedActivityIds.clear()
      repository.clearAllLocalActivityEvents()

      val ctx = activeCloudSyncContext()
      if (ctx != null && isDeviceOnline.value) {
        cloudWorkspaceSyncRepo.clearAllActivityEvents(ctx.first).onFailure { err ->
          showBanner(err.localizedMessage ?: "Cleared local log; cloud log clear failed.")
          return@launch
        }
      }
      showBanner("Household activity log cleared.")
    } finally {
      _isClearingActivityLog.value = false
    }
  }
}

internal fun MainViewModel.performRecordUnifiedActivityEvent(
  actorName: String,
  category: ActivityCategory,
  action: ActivityAction,
  summary: String,
  deepLinkUri: String,
  eventId: String
) {
  val event = HouseholdActivityEvent(
    id = eventId,
    userId = (_authSessionState.value as? AuthSessionState.SignedIn)?.uid
      ?: _activeLocalAccount.value?.id
      ?: "local",
    householdId = _householdDocId.value.ifBlank { "local_household" },
    actorName = actorName.ifBlank { getActivePersonName() },
    entityCategory = category,
    actionType = action,
    summary = summary,
    deepLinkUri = deepLinkUri,
    timestampMillis = System.currentTimeMillis()
  )
  viewModelScope.launch {
    repository.recordLocalActivityEvent(event)
  }
}

internal fun MainViewModel.performCancelCloudListenersBeforeSignOut() {
  cloudGroceryListenerJob?.cancel(); cloudGroceryListenerJob = null
  cloudRecipesListenerJob?.cancel(); cloudRecipesListenerJob = null
  cloudMealsListenerJob?.cancel(); cloudMealsListenerJob = null
  cloudInventoryListenerJob?.cancel(); cloudInventoryListenerJob = null
  cloudMovementsListenerJob?.cancel(); cloudMovementsListenerJob = null
  cloudWasteListenerJob?.cancel(); cloudWasteListenerJob = null
  cloudProfilesListenerJob?.cancel(); cloudProfilesListenerJob = null
  cloudWorkspaceSettingsListenerJob?.cancel(); cloudWorkspaceSettingsListenerJob = null
  cloudPermissionsListenerJob?.cancel(); cloudPermissionsListenerJob = null
  cloudActivityListenerJob?.cancel(); cloudActivityListenerJob = null
  cloudChoresListenerJob?.cancel(); cloudChoresListenerJob = null
  cloudChoreRewardsListenerJob?.cancel(); cloudChoreRewardsListenerJob = null
  cloudChoreLogsListenerJob?.cancel(); cloudChoreLogsListenerJob = null
  cloudChoreSuppliesListenerJob?.cancel(); cloudChoreSuppliesListenerJob = null
  cloudWardrobeItemsListenerJob?.cancel(); cloudWardrobeItemsListenerJob = null
  cloudOutfitsListenerJob?.cancel(); cloudOutfitsListenerJob = null
  cloudCapsulesListenerJob?.cancel(); cloudCapsulesListenerJob = null
  cloudBodyRoutinesListenerJob?.cancel(); cloudBodyRoutinesListenerJob = null
  cloudBodyProductsListenerJob?.cancel(); cloudBodyProductsListenerJob = null
  cloudBodyLogsListenerJob?.cancel(); cloudBodyLogsListenerJob = null
  cloudWishlistListenerJob?.cancel(); cloudWishlistListenerJob = null
  cloudMaintenanceTasksListenerJob?.cancel(); cloudMaintenanceTasksListenerJob = null
  cloudMaintenanceLogsListenerJob?.cancel(); cloudMaintenanceLogsListenerJob = null
  cloudHouseholdNotesListenerJob?.cancel(); cloudHouseholdNotesListenerJob = null
  cloudCalendarEventsListenerJob?.cancel(); cloudCalendarEventsListenerJob = null
  cloudRelationshipPeopleListenerJob?.cancel(); cloudRelationshipPeopleListenerJob = null
  cloudRelationshipLinksListenerJob?.cancel(); cloudRelationshipLinksListenerJob = null
  cloudRelationshipInteractionsListenerJob?.cancel(); cloudRelationshipInteractionsListenerJob = null
  cloudRelationshipMilestonesListenerJob?.cancel(); cloudRelationshipMilestonesListenerJob = null
  cloudExternalContactsListenerJob?.cancel(); cloudExternalContactsListenerJob = null
  cloudLibraryBooksListenerJob?.cancel(); cloudLibraryBooksListenerJob = null
  cloudStudyAreasListenerJob?.cancel(); cloudStudyAreasListenerJob = null
  cloudGrowthGoalsListenerJob?.cancel(); cloudGrowthGoalsListenerJob = null
  cloudStudySessionsListenerJob?.cancel(); cloudStudySessionsListenerJob = null
  cloudStudyNotesListenerJob?.cancel(); cloudStudyNotesListenerJob = null
  cloudChecklistsListenerJob?.cancel(); cloudChecklistsListenerJob = null
  cloudChecklistRunsListenerJob?.cancel(); cloudChecklistRunsListenerJob = null
  cloudGoalsListenerJob?.cancel(); cloudGoalsListenerJob = null
  cloudGoalProjectsListenerJob?.cancel(); cloudGoalProjectsListenerJob = null
  cloudProjectTasksListenerJob?.cancel(); cloudProjectTasksListenerJob = null
  cloudRoutinesListenerJob?.cancel(); cloudRoutinesListenerJob = null
  cloudRoutineRunsListenerJob?.cancel(); cloudRoutineRunsListenerJob = null
  cloudAdminAuditListenerJob?.cancel(); cloudAdminAuditListenerJob = null
  cloudFinancePrivateJobs.forEach { it.cancel() }
  cloudFinancePrivateJobs.clear()
  cloudFinanceSharedJobs.forEach { it.cancel() }
  cloudFinanceSharedJobs.clear()
  _cloudActivityFeed.value = emptyList()
  activityInitialSnapshotLoaded = false
  notifiedActivityIds.clear()
  userMembershipListenerJob?.cancel(); userMembershipListenerJob = null
  creatorRequestsListenerJob?.cancel(); creatorRequestsListenerJob = null
  liveHouseholdListenerJob?.cancel(); liveHouseholdListenerJob = null
  cloudWorkspaceSyncRepo.clearKnownDocumentCache()
  cloudHouseholdRepo.clearKnownGroceryCache()
  refreshSyncDiagnostics()
}

internal fun MainViewModel.performOnGoogleUserSignedOut() {
  cancelCloudListenersBeforeSignOut()
  _currentUserEmail.value = null
  val localAcct = _activeLocalAccount.value
  _pendingJoinRequests.value = emptyList()
  _approvedCloudMemberships.value = emptyList()
  _approvedMemberUids.value = emptyList()
  _householdAdminUids.value = emptyList()
  _householdAccessState.value = HouseholdAccessState.GuestLocal
  if (localAcct != null) {
    _currentUserName.value = localAcct.displayName
    _authSessionState.value = AuthSessionState.LocalAccountSignedIn(
      accountId = localAcct.id,
      username = localAcct.username,
      displayName = localAcct.displayName,
      role = localAcct.role,
      isAdmin = localAcct.isAdmin,
      linkedMemberId = localAcct.linkedMemberId
    )
    _syncStatus.value = "Account: ${localAcct.displayName} (On-Device)"
  } else {
    _currentUserName.value = null
    _authSessionState.value = AuthSessionState.GuestLocal(rememberGuestOnLaunch = _rememberGuestOnLaunch.value)
    _syncStatus.value = "Guest Local Mode (On-Device)"
  }
}

internal fun MainViewModel.performCompleteSignOutWithDataChoice(clearLocalData: Boolean) {
  cancelCloudListenersBeforeSignOut()
  persistHasActiveLocalAccount(false)
  val transition = AuthSessionPolicy.resolveSignOutTransition(clearLocalData = clearLocalData)
  _currentUserEmail.value = null
  _currentUserName.value = null
  _activeLocalAccount.value = null
  _pendingJoinRequests.value = emptyList()
  _approvedCloudMemberships.value = emptyList()
  _approvedMemberUids.value = emptyList()
  _householdAccessState.value = HouseholdAccessState.GuestLocal
  _rememberGuestOnLaunch.value = transition.persistRememberGuestOnLaunch
  persistPreferGuestOnLaunch(transition.persistRememberGuestOnLaunch)
  guestBypassedThisSession = !transition.showSignInGateAfter
  _authSessionState.value = transition.nextSessionState
  _syncStatus.value = transition.statusLabel
  _showSignInGate.value = transition.showSignInGateAfter
  viewModelScope.launch {
    settingsStorageManager.saveActiveLocalAccountId("")
    if (transition.shouldClearLocalData) {
      _activityClearedBeforeMillis.value = 0L
      settingsStorageManager.saveActivityClearedBeforeMillis(0L)
      repository.wipeAllUserData()
      _householdName.value = "Family Kitchen"
      _householdInviteCode.value = ""
      _householdDocId.value = ""
      showBanner("Signed out and cleared all local device data.")
    } else {
      showBanner("Signed out of Cloud Sync. Local household data kept on device.")
    }
  }
}

internal fun MainViewModel.performDeleteCloudAccountAndData(onComplete: (String) -> Unit) {
  viewModelScope.launch {
    cancelCloudListenersBeforeSignOut()
    var deletedDocs = 0
    var authDeleteWarning: String? = null
    try {
      val currentUser = Firebase.authOrNull()?.currentUser
      if (currentUser != null) {
        clearApprovedHouseholdCache(currentUser.uid)
        deletedDocs = cloudHouseholdRepo.deleteAllUserCloudData().getOrDefault(0)
        try {
          currentUser.delete().await()
        } catch (e: CancellationException) {
          throw e
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
          authDeleteWarning = "Cloud records deleted, but Google requires a fresh sign-in before removing the Auth login."
        } catch (e: Exception) {
          authDeleteWarning = "Cloud records deleted, but Auth removal failed: ${e.localizedMessage ?: "try again"}"
        }
        runCatching { Firebase.authOrNull()?.signOut() }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
    }
    _currentUserEmail.value = null
    _currentUserName.value = null
    _pendingJoinRequests.value = emptyList()
    _approvedCloudMemberships.value = emptyList()
    _approvedMemberUids.value = emptyList()
    _householdAdminUids.value = emptyList()
    _householdAccessState.value = HouseholdAccessState.GuestLocal
    _authSessionState.value = AuthSessionState.GuestLocal(rememberGuestOnLaunch = _rememberGuestOnLaunch.value)
    _syncStatus.value = if (authDeleteWarning == null) {
      "Cloud Account & Data Deleted"
    } else {
      "Cloud Data Deleted (Re-sign-in needed for Auth)"
    }
    val msg = authDeleteWarning ?: "Deleted Cloud Account & $deletedDocs synced household record(s)."
    showBanner(msg)
    onComplete(msg)
  }
}
