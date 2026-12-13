package com.example.familyos.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familyos.model.FamilyMember
import com.example.familyos.ui.screens.RolesAndParentingHubScreen

/**
 * Isolated screen host for [RolesAndParentingHubScreen] keeping `MainActivity.kt` modular.
 */
@Composable
fun FamilyOSRolesParentingHost(
  viewModel: MainViewModel,
  familyMembers: List<FamilyMember>,
  onOpenChecklistsHub: () -> Unit,
  onOpenFinanceHub: () -> Unit,
  onBack: () -> Unit
) {
  val householdName by viewModel.householdName.collectAsStateWithLifecycle()
  val snapshot by viewModel.rolesAndParentingSnapshot.collectAsStateWithLifecycle()
  val summary by viewModel.rolesAndParentingSummary.collectAsStateWithLifecycle()
  val activePersonId by viewModel.activePersonId.collectAsStateWithLifecycle()
  val governance by viewModel.actorGovernance.collectAsStateWithLifecycle()
  val permissionsPolicy by viewModel.permissionsPolicy.collectAsStateWithLifecycle()
  val creatorAuthority by viewModel.creatorAuthority.collectAsStateWithLifecycle()
  val coAdminUidsList by viewModel.householdAdminUids.collectAsStateWithLifecycle()

  val activeMember = familyMembers.firstOrNull { it.id == activePersonId } ?: familyMembers.firstOrNull()
  val foundingCreatorUid = creatorAuthority.creatorGoogleUid.orEmpty()
  val coAdminUids = coAdminUidsList.toSet()

  LaunchedEffect(familyMembers) {
    viewModel.syncRolesAndParentingRoster(familyMembers)
  }

  RolesAndParentingHubScreen(
    householdName = householdName.ifBlank { "FamilyOS Home" },
    snapshot = snapshot,
    summary = summary,
    familyMembers = familyMembers,
    activeMember = activeMember,
    governance = governance,
    permissionsPolicy = permissionsPolicy,
    foundingCreatorUid = foundingCreatorUid,
    coAdminUids = coAdminUids,
    onBack = onBack,
    onUpdateMemberProfile = { member, transform, note ->
      viewModel.updateMemberPermissionProfile(member, transform, note)
    },
    onUpdateMemberMission = { memberId, mission ->
      viewModel.updateHouseholdMemberMission(memberId, mission)
    },
    onAddRoleToMember = { member, roleTitle, customTitle, summaryText, includeStarter ->
      viewModel.addRoleToHouseholdMember(member, roleTitle, customTitle, summaryText, includeStarter)
    },
    onDeleteRoleFromMember = { memberId, roleId ->
      viewModel.deleteRoleFromHouseholdMember(memberId, roleId)
    },
    onSaveResponsibility = { memberId, roleId, item ->
      viewModel.saveHouseholdResponsibility(memberId, roleId, item)
    },
    onDeleteResponsibility = { memberId, roleId, respId ->
      viewModel.deleteHouseholdResponsibility(memberId, roleId, respId)
    },
    onUpdateParentingJourneyHeader = { title, dueDate ->
      viewModel.updateParentingJourneyHeader(title, dueDate)
    },
    onTogglePreBirthChecklistItem = { itemId ->
      viewModel.togglePreBirthChecklistItem(itemId)
    },
    onSavePreBirthChecklistItem = { item ->
      viewModel.savePreBirthChecklistItem(item)
    },
    onDeletePreBirthChecklistItem = { itemId ->
      viewModel.deletePreBirthChecklistItem(itemId)
    },
    onSyncPreBirthChecklistToHub = {
      viewModel.syncPreBirthChecklistToHub()
    },
    onSavePreBirthBudgetItem = { item ->
      viewModel.savePreBirthBudgetItem(item)
    },
    onQuickSaveBudget = { itemId, deltaCents ->
      viewModel.addSavingsToPreBirthBudgetItem(itemId, deltaCents)
    },
    onToggleBudgetPurchased = { itemId ->
      viewModel.togglePreBirthBudgetPurchased(itemId)
    },
    onDeletePreBirthBudgetItem = { itemId ->
      viewModel.deletePreBirthBudgetItem(itemId)
    },
    onSyncPreBirthBudgetToFinance = {
      viewModel.syncPreBirthBudgetToFinance()
    },
    onSaveCoreValue = { value ->
      viewModel.saveParentingCoreValue(value)
    },
    onDeleteCoreValue = { valueId ->
      viewModel.deleteParentingCoreValue(valueId)
    },
    onSaveDisciplineEntry = { entry ->
      viewModel.saveParentingDisciplineEntry(entry)
    },
    onToggleDisciplineAligned = { entryId ->
      viewModel.toggleParentingDisciplineAligned(entryId)
    },
    onDeleteDisciplineEntry = { entryId ->
      viewModel.deleteParentingDisciplineEntry(entryId)
    },
    onToggleMilestoneMastered = { milestoneId ->
      viewModel.toggleParentingMilestoneMastered(milestoneId)
    },
    onSaveTrainingMilestone = { milestone ->
      viewModel.saveParentingTrainingMilestone(milestone)
    },
    onDeleteTrainingMilestone = { milestoneId ->
      viewModel.deleteParentingTrainingMilestone(milestoneId)
    },
    onOpenChecklistsHub = onOpenChecklistsHub,
    onOpenFinanceHub = onOpenFinanceHub,
    onStatusBanner = { viewModel.showBanner(it) }
  )
}
