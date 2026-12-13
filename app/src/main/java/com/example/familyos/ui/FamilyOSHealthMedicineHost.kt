package com.example.familyos.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familyos.model.FamilyMember
import com.example.familyos.ui.screens.HealthMedicineHubScreen

/**
 * Isolated screen host for [HealthMedicineHubScreen] keeping `MainActivity.kt` clean and modular.
 */
@Composable
fun FamilyOSHealthMedicineHost(
  viewModel: MainViewModel,
  familyMembers: List<FamilyMember>,
  onOpenRoutinesHub: () -> Unit,
  onOpenShoppingList: () -> Unit,
  onBack: () -> Unit
) {
  val householdName by viewModel.householdName.collectAsStateWithLifecycle()
  val snapshot by viewModel.healthMedicineSnapshot.collectAsStateWithLifecycle()
  val summary by viewModel.healthMedicineSummary.collectAsStateWithLifecycle()
  val aiState by viewModel.healthAiUiState.collectAsStateWithLifecycle()
  val activePersonId by viewModel.activePersonId.collectAsStateWithLifecycle()
  val governance by viewModel.actorGovernance.collectAsStateWithLifecycle()
  val emergencySnapshot by viewModel.emergencySnapshot.collectAsStateWithLifecycle()

  val activeMember = familyMembers.firstOrNull { it.id == activePersonId } ?: familyMembers.firstOrNull()

  HealthMedicineHubScreen(
    householdName = householdName.ifBlank { "FamilyOS Home" },
    snapshot = snapshot,
    summary = summary,
    aiState = aiState,
    familyMembers = familyMembers,
    activeMember = activeMember,
    governance = governance,
    medicalCards = emergencySnapshot.medicalCards,
    onBack = onBack,
    onSaveSchedule = { viewModel.saveMedicationSchedule(it) },
    onToggleScheduleReminder = { viewModel.toggleMedicationReminder(it) },
    onDeleteSchedule = { viewModel.deleteMedicationSchedule(it) },
    onLogDose = { sched, time, status -> viewModel.logMedicationDose(sched, time, status) },
    onClearDoseLog = { schedId, time -> viewModel.clearMedicationDoseLog(schedId, time) },
    onSyncMemberToRoutinesHub = { member -> viewModel.syncMemberMedicationsToRoutinesHub(member) },
    onSaveComplaint = { viewModel.saveMedicalComplaint(it) },
    onUpdateComplaintStatus = { id, status -> viewModel.updateMedicalComplaintStatus(id, status) },
    onDeleteComplaint = { viewModel.deleteMedicalComplaint(it) },
    onSaveTreatment = { compId, treat -> viewModel.saveComplaintTreatment(compId, treat) },
    onDeleteTreatment = { compId, treatId -> viewModel.deleteComplaintTreatment(compId, treatId) },
    onSaveCabinetItem = { viewModel.saveMedicineCabinetItem(it) },
    onAdjustCabinetQty = { itemId, delta -> viewModel.adjustMedicineCabinetQty(itemId, delta) },
    onDeleteCabinetItem = { viewModel.deleteMedicineCabinetItem(it) },
    onPushCabinetRefillToShopping = { viewModel.pushCabinetRefillToShopping(it) },
    onPushRemedyToShopping = { viewModel.pushSuggestedRemedyToShopping(it) },
    onAskAiWellness = { query, member, allergies -> viewModel.askHealthWellnessAi(query, member, allergies) },
    onResetAiWellness = { viewModel.resetHealthWellnessAi() },
    onOpenRoutinesHub = onOpenRoutinesHub,
    onOpenShoppingList = onOpenShoppingList,
    onStatusBanner = { viewModel.showBanner(it) }
  )
}
