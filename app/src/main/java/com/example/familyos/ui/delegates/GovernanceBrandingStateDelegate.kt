package com.example.familyos.ui.delegates

import android.app.Application
import android.content.Context
import android.net.Uri
import com.example.familyos.data.local.PersistedSettingsBundle
import com.example.familyos.data.local.SettingsStorageManager
import com.example.familyos.data.remote.HouseholdFirestoreRepository
import com.example.familyos.data.remote.HouseholdWorkspaceSyncRepository
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.domain.AppBrandingController
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.domain.HomeIconPinResult
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.AdminAuditAction
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.AppSettings
import com.example.familyos.model.AuthSessionState
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.GovernancePolicySerializer
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.HouseholdCreatorAuthority
import com.example.familyos.model.HouseholdPermissionsPolicy
import com.example.familyos.model.HouseholdQuietHoursConfig
import com.example.familyos.model.HouseholdRolePreset
import com.example.familyos.model.HouseholdRule
import com.example.familyos.model.LauncherIconPreset
import com.example.familyos.model.MemberPermissionProfile
import com.example.familyos.model.ReminderSettings
import com.example.familyos.model.ResettableSpace
import com.example.familyos.model.SpacePermission
import com.example.familyos.widget.WidgetUpdateDispatcher
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Modular state-holder delegate for Household Governance, Role Permissions,
 * Admin Clean-Slate Reset, and App Branding / Home Screen Launcher Icons.
 */
class GovernanceBrandingStateDelegate(
  private val application: Application,
  private val scope: CoroutineScope,
  private val repository: MealPlanningRepository,
  private val settingsStorageManager: SettingsStorageManager,
  private val workspaceSyncRepo: HouseholdWorkspaceSyncRepository,
  private val householdRepo: HouseholdFirestoreRepository,
  private val permissionsPolicy: MutableStateFlow<HouseholdPermissionsPolicy>,
  private val householdAdminUids: MutableStateFlow<List<String>>,
  private val approvedMemberUids: StateFlow<List<String>>,
  private val householdDocId: StateFlow<String>,
  private val authSessionState: StateFlow<AuthSessionState>,
  private val creatorAuthority: StateFlow<HouseholdCreatorAuthority>,
  private val pendingHomeIconPinPrompt: MutableStateFlow<AppBrandingConfig?>,
  private val actorGovernance: StateFlow<ActorGovernanceContext>,
  private val appBranding: StateFlow<AppBrandingConfig>,
  private val getHandledLauncherIconRevision: () -> Long,
  private val setHandledLauncherIconRevision: (Long) -> Unit,
  private val getAppliedResetEpochMillis: () -> Long,
  private val setAppliedResetEpochMillis: (Long) -> Unit,
  private val primaryMemberIdForUid: (String) -> String,
  private val getActivePersonName: () -> String,
  private val resolveActiveMoodLauncherColors: () -> Pair<Int, Int>,
  private val syncLauncherIconPresetIfNeeded: (LauncherIconPreset) -> Unit,
  private val persistAndSyncPermissionsPolicy: (HouseholdPermissionsPolicy, String) -> Unit,
  private val activeCloudSyncContext: () -> Pair<String, List<String>>?,
  private val onApplySettingsResetBundle: (AppSettings, ReminderSettings, FoodBudget) -> Unit,
  private val onClearKitchenUiFilters: () -> Unit,
  private val rearmAllAlarms: suspend () -> Unit,
  private val refreshStorageAudit: suspend () -> Unit,
  private val onRecordAdminAudit: (AdminAuditAction, String, String) -> Unit = { _, _, _ -> },
  private val onSyncFinanceAccessMember: (com.example.familyos.model.FinanceAccessMember) -> Unit = {},
  private val showBanner: (String) -> Unit
) {

  suspend fun processPickedAppLogoUri(uri: Uri): Result<String> {
    if (!actorGovernance.value.canManageMemberPermissions()) {
      return Result.failure(SecurityException("Only the Founding Creator or a Co-Admin can update the app logo."))
    }
    return AppBrandingController.compressLogoFromUri(application, uri)
  }

  suspend fun processPickedLauncherIconUri(uri: Uri): Result<String> {
    if (!actorGovernance.value.canManageMemberPermissions()) {
      return Result.failure(SecurityException("Only the Founding Creator or a Co-Admin can upload the Home screen icon."))
    }
    return AppBrandingController.compressLauncherIconFromUri(application, uri)
  }

  fun updateAppBranding(
    nextBranding: AppBrandingConfig,
    hostContext: Context? = null
  ) {
    val gov = actorGovernance.value
    if (!gov.canManageMemberPermissions()) {
      showBanner("Only the Founding Creator or a Co-Admin can change the app name and logo.")
      return
    }
    val now = System.currentTimeMillis()
    val actorName = gov.actorName.ifBlank { getActivePersonName() }
    val previous = permissionsPolicy.value.appBranding.sanitized()
    val sanitizedDraft = nextBranding.sanitized()
    val customHomeIconChanged = sanitizedDraft.hasCustomLauncherPhoto && (
      !previous.hasCustomLauncherPhoto ||
        previous.launcherIconSource != sanitizedDraft.launcherIconSource ||
        previous.effectiveLauncherPhotoBase64 != sanitizedDraft.effectiveLauncherPhotoBase64 ||
        previous.launcherPhotoFrameStyle != sanitizedDraft.launcherPhotoFrameStyle ||
        previous.effectiveAppName != sanitizedDraft.effectiveAppName ||
        previous.launcherIconRevision <= 0L
      )
    val resolvedRevision = when {
      !sanitizedDraft.hasCustomLauncherPhoto -> previous.launcherIconRevision
      customHomeIconChanged -> maxOf(now, previous.launcherIconRevision + 1L)
      else -> previous.launcherIconRevision.takeIf { it > 0L } ?: now
    }
    val cleanBranding = sanitizedDraft.copy(
      launcherIconRevision = resolvedRevision,
      updatedByName = actorName,
      updatedAtMillis = now
    )
    val nextPolicy = permissionsPolicy.value.copy(appBranding = cleanBranding)
    AppBrandingController.cacheBranding(application, cleanBranding)
    persistAndSyncPermissionsPolicy(
      nextPolicy,
      "Updated app branding to '${cleanBranding.effectiveAppName}'"
    )
    onRecordAdminAudit(
      AdminAuditAction.BRANDING_UPDATED,
      cleanBranding.effectiveAppName,
      "Updated app branding to '${cleanBranding.effectiveAppName}'"
    )
    if (previous.launcherIconPreset != cleanBranding.launcherIconPreset) {
      AppBrandingController.saveDevicePreferredLauncherIconPreset(application, cleanBranding.launcherIconPreset)
    }
    syncLauncherIconPresetIfNeeded(cleanBranding.launcherIconPreset)
    WidgetUpdateDispatcher.refreshAll(application)

    if (cleanBranding.hasCustomLauncherPhoto) {
      val nextHandled = maxOf(getHandledLauncherIconRevision(), cleanBranding.launcherIconRevision)
      setHandledLauncherIconRevision(nextHandled)
      scope.launch {
        settingsStorageManager.saveHandledLauncherIconRevision(nextHandled)
      }
      pendingHomeIconPinPrompt.value = null
      pinCustomHomeScreenIcon(
        branding = cleanBranding,
        hostContext = hostContext,
        forceRequestPin = false
      )
    } else {
      pendingHomeIconPinPrompt.value = null
      showBanner("App branding updated to '${cleanBranding.effectiveAppName}' and synced to your household.")
    }
  }

  fun pinCustomHomeScreenIcon(
    branding: AppBrandingConfig = appBranding.value,
    hostContext: Context? = null,
    forceRequestPin: Boolean = false
  ) {
    val clean = branding.sanitized()
    if (!clean.hasCustomLauncherPhoto) {
      showBanner("Upload a logo photo first to pin it as your Home screen launcher icon.")
      return
    }
    val targetContext = hostContext ?: application
    val (moodBg, moodAccent) = resolveActiveMoodLauncherColors()
    val result = AppBrandingController.pinOrUpdateCustomLauncherIcon(
      context = targetContext,
      branding = clean,
      moodBgArgb = moodBg,
      moodAccentArgb = moodAccent,
      forceRequestPin = forceRequestPin
    )
    val revision = clean.launcherIconRevision.takeIf { it > 0L } ?: clean.updatedAtMillis
    when (result) {
      HomeIconPinResult.PIN_REQUESTED -> {
        if (revision > getHandledLauncherIconRevision()) {
          setHandledLauncherIconRevision(revision)
          scope.launch { settingsStorageManager.saveHandledLauncherIconRevision(revision) }
        }
        pendingHomeIconPinPrompt.value = null
        showBanner("Branding saved! Tap 'Add' on Android's prompt to place '${clean.effectiveAppName}' on your Home screen.")
      }
      HomeIconPinResult.UPDATED_IN_PLACE -> {
        if (revision > getHandledLauncherIconRevision()) {
          setHandledLauncherIconRevision(revision)
          scope.launch { settingsStorageManager.saveHandledLauncherIconRevision(revision) }
        }
        pendingHomeIconPinPrompt.value = null
        showBanner("Saved & updated your Home screen icon to '${clean.effectiveAppName}' across your household.")
      }
      HomeIconPinResult.UNSUPPORTED_LAUNCHER -> {
        if (revision > getHandledLauncherIconRevision()) {
          setHandledLauncherIconRevision(revision)
          scope.launch { settingsStorageManager.saveHandledLauncherIconRevision(revision) }
        }
        pendingHomeIconPinPrompt.value = null
        showBanner("Branding synced! Your current launcher blocks app-pinned icons, so the built-in preset remains active.")
      }
      HomeIconPinResult.NO_CUSTOM_PHOTO -> {
        showBanner("Upload a logo photo first.")
      }
      HomeIconPinResult.FAILED -> {
        showBanner("Branding saved, but your launcher couldn't pin the Home icon. Tap 'Pin to Home Screen' to retry.")
      }
    }
  }

  fun dismissPendingHomeIconPinPrompt() {
    val prompt = pendingHomeIconPinPrompt.value
    val revision = prompt?.launcherIconRevision?.takeIf { it > 0L }
      ?: prompt?.updatedAtMillis
      ?: 0L
    if (revision > getHandledLauncherIconRevision()) {
      setHandledLauncherIconRevision(revision)
      scope.launch {
        settingsStorageManager.saveHandledLauncherIconRevision(revision)
      }
    }
    pendingHomeIconPinPrompt.value = null
  }

  fun resetAppBrandingToDefault() {
    val gov = actorGovernance.value
    if (!gov.canManageMemberPermissions()) {
      showBanner("Only the Founding Creator or a Co-Admin can reset app branding.")
      return
    }
    val actorName = gov.actorName.ifBlank { getActivePersonName() }
    val defaultBranding = AppBrandingConfig(
      updatedByName = actorName,
      updatedAtMillis = System.currentTimeMillis()
    )
    val nextPolicy = permissionsPolicy.value.copy(appBranding = defaultBranding)
    AppBrandingController.clearPersistedCustomIcons(application)
    AppBrandingController.cacheBranding(application, defaultBranding)
    persistAndSyncPermissionsPolicy(
      nextPolicy,
      "Reset app branding to '${defaultBranding.effectiveAppName}'"
    )
    onRecordAdminAudit(
      AdminAuditAction.BRANDING_UPDATED,
      defaultBranding.effectiveAppName,
      "Restored default app branding ('${defaultBranding.effectiveAppName}')"
    )
    AppBrandingController.clearDevicePreferredLauncherIconPreset(application)
    pendingHomeIconPinPrompt.value = null
    syncLauncherIconPresetIfNeeded(defaultBranding.launcherIconPreset)
    WidgetUpdateDispatcher.refreshAll(application)
    showBanner("Restored default app name & Botanical emblem.")
  }

  fun applyMemberRolePreset(member: FamilyMember, preset: HouseholdRolePreset) {
    val gov = actorGovernance.value
    if (!gov.canManageMemberPermissions()) {
      showBanner("🔒 Only an Admin can assign role presets or permissions.")
      return
    }
    if (preset == HouseholdRolePreset.CO_ADMIN && !gov.canPromoteCoAdmins()) {
      showBanner("🔒 Only the Founding Creator can promote or demote Co-Admins.")
      return
    }
    val targetUid = member.linkedUid.ifBlank {
      approvedMemberUids.value.firstOrNull { primaryMemberIdForUid(it) == member.id }.orEmpty()
    }
    val nextProfile = MemberPermissionProfile.fromPreset(
      preset = preset,
      memberId = member.id,
      memberUid = targetUid,
      displayName = member.name
    )
    val current = permissionsPolicy.value
    val nextPolicy = current.copy(
      profilesByMemberId = current.profilesByMemberId + (member.id to nextProfile)
    )
    persistAndSyncPermissionsPolicy(nextPolicy, "Updated ${member.name}'s role to ${preset.displayName}")
    onSyncFinanceAccessMember(nextProfile.toFinanceAccessMember(isHouseholdCreator = false))
    onRecordAdminAudit(
      AdminAuditAction.ROLE_UPDATED,
      member.name,
      "Assigned ${preset.displayName} role preset to ${member.name}"
    )
    showBanner("Applied ${preset.displayName} preset to ${member.name}.")
  }

  fun updateMemberSpacePermission(
    member: FamilyMember,
    space: GovernanceSpace,
    permission: SpacePermission
  ) {
    val gov = actorGovernance.value
    if (!gov.canManageMemberPermissions()) {
      showBanner("🔒 Only an Admin can adjust space permissions.")
      return
    }
    val targetUid = member.linkedUid.ifBlank {
      approvedMemberUids.value.firstOrNull { primaryMemberIdForUid(it) == member.id }.orEmpty()
    }
    val current = permissionsPolicy.value
    val existingProfile = current.resolveProfile(member, targetUid, isFoundingCreator = false)
    val normalizedPermission = if (!permission.canView) {
      permission.copy(
        canCreate = false,
        canCheckOff = false,
        editScope = com.example.familyos.model.RecordMutationScope.NONE,
        deleteScope = com.example.familyos.model.RecordMutationScope.NONE
      )
    } else {
      permission
    }
    val nextProfile = existingProfile.copy(
      memberId = member.id,
      memberUid = targetUid.ifBlank { existingProfile.memberUid },
      displayName = member.name,
      spacePermissions = existingProfile.spacePermissions + (space to normalizedPermission)
    )
    val nextPolicy = current.copy(
      profilesByMemberId = current.profilesByMemberId + (member.id to nextProfile)
    )
    persistAndSyncPermissionsPolicy(nextPolicy, "Updated ${member.name}'s ${space.shortLabel} permissions")
    if (space == GovernanceSpace.FINANCE) {
      onSyncFinanceAccessMember(nextProfile.toFinanceAccessMember(isHouseholdCreator = false))
    }
    onRecordAdminAudit(
      AdminAuditAction.ROLE_UPDATED,
      "${member.name} • ${space.shortLabel}",
      "Updated ${space.shortLabel} access for ${member.name} (View=${normalizedPermission.canView}, Add=${normalizedPermission.canCreate}, CheckOff=${normalizedPermission.canCheckOff}, Edit=${normalizedPermission.editScope.shortLabel}, Delete=${normalizedPermission.deleteScope.shortLabel})"
    )
  }

  fun updateMemberSystemPrivilege(
    member: FamilyMember,
    canApproveChores: Boolean,
    canManageBudgetsAndSettings: Boolean,
    canApproveHomeBankTransfers: Boolean? = null,
    canUseAiAssistant: Boolean? = null,
    canExportAndPrint: Boolean? = null
  ) {
    val gov = actorGovernance.value
    if (!gov.canManageMemberPermissions()) {
      showBanner("🔒 Only an Admin can change member system privileges.")
      return
    }
    val targetUid = member.linkedUid.ifBlank {
      approvedMemberUids.value.firstOrNull { primaryMemberIdForUid(it) == member.id }.orEmpty()
    }
    val current = permissionsPolicy.value
    val existingProfile = current.resolveProfile(member, targetUid, isFoundingCreator = false)
    val nextProfile = existingProfile.copy(
      memberId = member.id,
      memberUid = targetUid.ifBlank { existingProfile.memberUid },
      displayName = member.name,
      canApproveChores = canApproveChores,
      canApproveHomeBankTransfers = canApproveHomeBankTransfers ?: existingProfile.canApproveHomeBankTransfers,
      canManageBudgetsAndSettings = canManageBudgetsAndSettings,
      canUseAiAssistant = canUseAiAssistant ?: existingProfile.canUseAiAssistant,
      canExportAndPrint = canExportAndPrint ?: existingProfile.canExportAndPrint
    )
    val nextPolicy = current.copy(
      profilesByMemberId = current.profilesByMemberId + (member.id to nextProfile)
    )
    persistAndSyncPermissionsPolicy(nextPolicy, "Updated ${member.name}'s system capabilities")
    onSyncFinanceAccessMember(nextProfile.toFinanceAccessMember(isHouseholdCreator = false))
    onRecordAdminAudit(
      AdminAuditAction.ROLE_UPDATED,
      member.name,
      "Updated system capabilities for ${member.name} (Approve Chores=$canApproveChores, Home Bank=${nextProfile.canApproveHomeBankTransfers}, Settings=$canManageBudgetsAndSettings, AI=${nextProfile.canUseAiAssistant}, Export=${nextProfile.canExportAndPrint})"
    )
  }

  fun updateMemberProfile(
    member: FamilyMember,
    transform: (MemberPermissionProfile) -> MemberPermissionProfile,
    auditSummary: String = "Updated permissions for ${member.name}"
  ) {
    val gov = actorGovernance.value
    if (!gov.canManageMemberPermissions()) {
      showBanner("🔒 Only an Admin can change member permissions.")
      return
    }
    val targetUid = member.linkedUid.ifBlank {
      approvedMemberUids.value.firstOrNull { primaryMemberIdForUid(it) == member.id }.orEmpty()
    }
    val current = permissionsPolicy.value
    val existingProfile = current.resolveProfile(member, targetUid, isFoundingCreator = false)
    val nextProfile = transform(existingProfile).copy(
      memberId = member.id,
      memberUid = targetUid.ifBlank { existingProfile.memberUid },
      displayName = member.name
    )
    val nextPolicy = current.copy(
      profilesByMemberId = current.profilesByMemberId + (member.id to nextProfile)
    )
    persistAndSyncPermissionsPolicy(nextPolicy, auditSummary)
    onSyncFinanceAccessMember(nextProfile.toFinanceAccessMember(isHouseholdCreator = false))
    onRecordAdminAudit(
      AdminAuditAction.ROLE_UPDATED,
      member.name,
      auditSummary
    )
  }

  fun toggleMemberCoAdmin(member: FamilyMember, promote: Boolean) {
    val gov = actorGovernance.value
    if (!gov.canPromoteCoAdmins()) {
      showBanner("🔒 Only the Founding Creator can promote or demote Co-Admins.")
      return
    }
    val targetUid = member.linkedUid.ifBlank {
      approvedMemberUids.value.firstOrNull { primaryMemberIdForUid(it) == member.id }.orEmpty()
    }
    val ownerUid = creatorAuthority.value.creatorGoogleUid
      ?: (authSessionState.value as? AuthSessionState.SignedIn)?.uid.orEmpty()
    if (targetUid.isNotBlank() && targetUid == ownerUid && !promote) {
      showBanner("The Founding Creator always retains Admin authority.")
      return
    }

    val nextPreset = if (promote) HouseholdRolePreset.CO_ADMIN else HouseholdRolePreset.ADULT
    val updatedProfile = MemberPermissionProfile.fromPreset(
      preset = nextPreset,
      memberId = member.id,
      memberUid = targetUid,
      displayName = member.name
    )
    val nextAdmins = if (targetUid.isNotBlank()) {
      if (promote) {
        (householdAdminUids.value + listOfNotNull(ownerUid.takeIf { it.isNotBlank() }, targetUid)).distinct()
      } else {
        (householdAdminUids.value - targetUid + listOfNotNull(ownerUid.takeIf { it.isNotBlank() })).distinct()
      }
    } else {
      householdAdminUids.value
    }
    householdAdminUids.value = nextAdmins
    val nextPolicy = permissionsPolicy.value.copy(
      profilesByMemberId = permissionsPolicy.value.profilesByMemberId + (member.id to updatedProfile),
      adminUids = nextAdmins
    )
    permissionsPolicy.value = nextPolicy

    scope.launch {
      settingsStorageManager.savePermissionsPolicyJson(GovernancePolicySerializer.toJson(nextPolicy))
      val updatedMember = member.copy(role = if (promote) "Co-Admin" else "Adult")
      repository.saveFamilyMember(updatedMember)

      val docId = householdDocId.value
      val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
      if (docId.isNotBlank() && currentUser != null) {
        if (targetUid.isNotBlank()) {
          householdRepo.updateHouseholdAdmins(
            householdId = docId,
            adminUids = nextAdmins,
            ownerUid = currentUser.uid
          ).onFailure { err ->
            showBanner("⚠️ Could not update cloud Co-Admin roster: ${err.message ?: "check connection"}")
          }
        }
        val uids = (approvedMemberUids.value + currentUser.uid).filter { it.isNotBlank() }.distinct()
        workspaceSyncRepo.upsertProfile(docId, updatedMember, uids)
        workspaceSyncRepo.upsertPermissionsPolicy(
          householdId = docId,
          policy = nextPolicy,
          adminUids = nextAdmins,
          coMemberUids = uids
        )
      }
      onRecordAdminAudit(
        AdminAuditAction.CO_ADMIN_CHANGED,
        member.name,
        if (promote) "Promoted ${member.name} to Co-Admin"
        else "Changed ${member.name} from Co-Admin back to Adult"
      )
      showBanner(
        if (promote) "Promoted ${member.name} to Co-Admin!"
        else "Changed ${member.name} from Co-Admin back to Adult."
      )
    }
  }

  fun resetSpacesByAdmin(
    spaces: Set<ResettableSpace>,
    resetSettingsAndRules: Boolean = false,
    onResult: (Boolean, String) -> Unit = { _, _ -> }
  ) {
    val gov = actorGovernance.value
    if (!gov.canResetData()) {
      val reason = "Only the Founding Creator or a promoted Co-Admin can reset household data."
      showBanner("⚠️ $reason")
      onResult(false, reason)
      return
    }
    if (spaces.isEmpty() && !resetSettingsAndRules) {
      val reason = "Select at least one space or settings option to reset."
      showBanner(reason)
      onResult(false, reason)
      return
    }

    scope.launch {
      val actorName = gov.actorName.ifBlank { getActivePersonName() }
      repository.wipeSpacesData(spaces = spaces, wipeMemberProfiles = false)

      var refreshedBundle: PersistedSettingsBundle? = null
      if (resetSettingsAndRules) {
        settingsStorageManager.resetHouseholdSettingsAndBudgetsToDefault(keepAppearancePrefs = true)
        val refreshed = settingsStorageManager.getCurrentBundle()
        refreshedBundle = refreshed
        onApplySettingsResetBundle(refreshed.appSettings, refreshed.reminderSettings, refreshed.foodBudget)
      }

      if (ResettableSpace.KITCHEN in spaces) {
        onClearKitchenUiFilters()
      }

      val nextEpoch = System.currentTimeMillis().coerceAtLeast(getAppliedResetEpochMillis() + 1L)
      setAppliedResetEpochMillis(nextEpoch)
      settingsStorageManager.saveAppliedResetEpochMillis(nextEpoch)
      val nextPolicy = permissionsPolicy.value.copy(
        lastResetEpochMillis = nextEpoch,
        lastResetSpaces = spaces.map { it.name },
        lastResetByName = actorName
      )
      permissionsPolicy.value = nextPolicy
      settingsStorageManager.savePermissionsPolicyJson(GovernancePolicySerializer.toJson(nextPolicy))

      val ctx = activeCloudSyncContext()
      if (ctx != null) {
        val (hid, uids) = ctx
        if (spaces.isNotEmpty()) {
          workspaceSyncRepo.purgeSpacesFromCloud(hid, spaces, isAdmin = true)
          if (ResettableSpace.KITCHEN in spaces) {
            householdRepo.purgeHouseholdGroceriesForReset(hid, isAdmin = true)
          }
        }
        if (resetSettingsAndRules && refreshedBundle != null) {
          workspaceSyncRepo.upsertWorkspaceSettings(
            householdId = hid,
            appSettings = refreshedBundle.appSettings,
            foodBudget = refreshedBundle.foodBudget,
            reminderSettings = refreshedBundle.reminderSettings,
            coMemberUids = uids
          )
        }
        val admins = (householdAdminUids.value + nextPolicy.adminUids).filter { it.isNotBlank() }.distinct()
        workspaceSyncRepo.upsertPermissionsPolicy(
          householdId = hid,
          policy = nextPolicy,
          adminUids = admins,
          coMemberUids = uids
        )
        suspendRunCatching {
          workspaceSyncRepo.publishActivityEvent(
            householdId = hid,
            actorName = actorName,
            category = ActivityCategory.HOUSEHOLD,
            action = ActivityAction.DELETED,
            summary = if (spaces.size == ResettableSpace.entries.size) {
              "Admin $actorName reset all spaces to a clean slate"
            } else {
              "Admin $actorName reset ${spaces.joinToString { it.displayName }}"
            },
            deepLinkUri = "familyos://sync",
            coMemberUids = uids
          )
        }
      }

      rearmAllAlarms()
      refreshStorageAudit()
      WidgetUpdateDispatcher.refreshAll(application)

      val scopeLabel = if (spaces.size == ResettableSpace.entries.size) {
        "All spaces"
      } else {
        spaces.joinToString { it.displayName }
      }
      val msg = "$scopeLabel reset to a clean slate by Admin ($actorName)."
      onRecordAdminAudit(
        AdminAuditAction.CLEAN_SLATE_RESET,
        scopeLabel,
        msg
      )
      showBanner(msg)
      onResult(true, msg)
    }
  }

  fun resetAllFamilyDataByCreator(onResult: (Boolean, String) -> Unit = { _, _ -> }) {
    resetSpacesByAdmin(
      spaces = ResettableSpace.entries.toSet(),
      resetSettingsAndRules = true,
      onResult = onResult
    )
  }

  fun toggleHouseholdSpaceEnabled(space: GovernanceSpace, enabled: Boolean) {
    val gov = actorGovernance.value
    if (!gov.canManageHouseRulesAndSpaces()) {
      showBanner("Only the Founding Creator or a Co-Admin can toggle household spaces.")
      return
    }
    val current = permissionsPolicy.value
    val activeSpaces = current.effectiveEnabledSpaces()
    if (!enabled && activeSpaces.size <= 1 && space in activeSpaces) {
      showBanner("At least one household space must stay enabled.")
      return
    }
    val nextSpaces = if (enabled) activeSpaces + space else activeSpaces - space
    val nextPolicy = current.copy(enabledSpaces = nextSpaces.toList())
    val verb = if (enabled) "Enabled" else "Paused"
    persistAndSyncPermissionsPolicy(nextPolicy, "$verb ${space.displayName} for the household")
    onRecordAdminAudit(
      AdminAuditAction.SPACE_VISIBILITY_CHANGED,
      space.displayName,
      "$verb ${space.displayName} (${nextSpaces.size}/${GovernanceSpace.entries.size} spaces active)"
    )
    showBanner("$verb ${space.displayName}.")
  }

  fun updateHouseholdQuietHours(config: HouseholdQuietHoursConfig) {
    val gov = actorGovernance.value
    if (!gov.canManageHouseRulesAndSpaces()) {
      showBanner("Only the Founding Creator or a Co-Admin can change household quiet hours.")
      return
    }
    val sanitized = config.copy(
      startTime = config.startTime.trim().ifBlank { "22:00" }.take(5),
      endTime = config.endTime.trim().ifBlank { "07:00" }.take(5)
    )
    val windowText = "${sanitized.startTime} – ${sanitized.endTime}"
    val nextPolicy = permissionsPolicy.value.copy(quietHours = sanitized)
    val summary = if (sanitized.enabled) {
      "Set household quiet hours to $windowText"
    } else {
      "Turned off household quiet hours"
    }
    persistAndSyncPermissionsPolicy(nextPolicy, summary)
    onRecordAdminAudit(
      AdminAuditAction.QUIET_HOURS_UPDATED,
      if (sanitized.enabled) windowText else "Disabled",
      summary
    )
    showBanner(summary)
  }

  fun saveHouseholdRule(rule: HouseholdRule) {
    val gov = actorGovernance.value
    if (!gov.canManageHouseRulesAndSpaces()) {
      showBanner("Only the Founding Creator or a Co-Admin can edit household rules.")
      return
    }
    val cleanTitle = rule.title.trim().take(80)
    if (cleanTitle.isBlank()) {
      showBanner("Enter a short title for the house rule.")
      return
    }
    val now = System.currentTimeMillis()
    val actorName = gov.actorName.ifBlank { getActivePersonName() }
    val normalized = rule.copy(
      title = cleanTitle,
      description = rule.description.trim().take(240),
      updatedByName = actorName,
      updatedAtMillis = now
    )
    val current = permissionsPolicy.value
    val isUpdate = current.houseRules.any { it.id == normalized.id }
    val updatedRules = (current.houseRules.filterNot { it.id == normalized.id } + normalized)
      .sortedWith(compareByDescending<HouseholdRule> { it.pinned }.thenByDescending { it.updatedAtMillis })
      .take(30)
    val nextPolicy = current.copy(houseRules = updatedRules)
    val summary = if (isUpdate) "Updated house rule '${normalized.title}'" else "Added house rule '${normalized.title}'"
    persistAndSyncPermissionsPolicy(nextPolicy, summary)
    onRecordAdminAudit(
      AdminAuditAction.HOUSE_RULES_UPDATED,
      normalized.title,
      summary
    )
    showBanner(summary)
  }

  fun deleteHouseholdRule(ruleId: String) {
    val gov = actorGovernance.value
    if (!gov.canManageHouseRulesAndSpaces()) {
      showBanner("Only the Founding Creator or a Co-Admin can remove household rules.")
      return
    }
    val current = permissionsPolicy.value
    val existing = current.houseRules.firstOrNull { it.id == ruleId } ?: return
    val nextPolicy = current.copy(houseRules = current.houseRules.filterNot { it.id == ruleId })
    val summary = "Removed house rule '${existing.title}'"
    persistAndSyncPermissionsPolicy(nextPolicy, summary)
    onRecordAdminAudit(
      AdminAuditAction.HOUSE_RULES_UPDATED,
      existing.title,
      summary
    )
    showBanner(summary)
  }

  fun toggleHouseholdRulePinned(ruleId: String) {
    val gov = actorGovernance.value
    if (!gov.canManageHouseRulesAndSpaces()) {
      showBanner("Only the Founding Creator or a Co-Admin can pin household rules.")
      return
    }
    val current = permissionsPolicy.value
    val existing = current.houseRules.firstOrNull { it.id == ruleId } ?: return
    val toggled = existing.copy(
      pinned = !existing.pinned,
      updatedAtMillis = System.currentTimeMillis()
    )
    val updatedRules = current.houseRules.map { if (it.id == ruleId) toggled else it }
      .sortedWith(compareByDescending<HouseholdRule> { it.pinned }.thenByDescending { it.updatedAtMillis })
    val nextPolicy = current.copy(houseRules = updatedRules)
    val summary = if (toggled.pinned) "Pinned house rule '${toggled.title}'" else "Unpinned house rule '${toggled.title}'"
    persistAndSyncPermissionsPolicy(nextPolicy, summary)
    onRecordAdminAudit(
      AdminAuditAction.HOUSE_RULES_UPDATED,
      toggled.title,
      summary
    )
    showBanner(summary)
  }
}
