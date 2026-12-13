package com.example.familyos.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familyos.model.FamilyMember
import com.example.familyos.ui.screens.EmergencyReadinessHubScreen

/**
 * Isolated screen host for [EmergencyReadinessHubScreen] to keep `MainActivity.kt` modular
 * and comfortably below the JVM method bytecode size limit.
 */
@Composable
fun FamilyOSEmergencyHost(
  viewModel: MainViewModel,
  familyMembers: List<FamilyMember>,
  onOpenChecklistsHub: () -> Unit,
  onOpenShoppingList: () -> Unit,
  onOpenPrintCenter: () -> Unit,
  onBack: () -> Unit
) {
  val householdName by viewModel.householdName.collectAsStateWithLifecycle()
  val snapshot by viewModel.emergencySnapshot.collectAsStateWithLifecycle()
  val summary by viewModel.emergencyReadinessSummary.collectAsStateWithLifecycle()
  val memberSummaries by viewModel.emergencyMemberSummaries.collectAsStateWithLifecycle()
  val activeDrill by viewModel.activeEmergencyDrill.collectAsStateWithLifecycle()
  val aiState by viewModel.emergencyAiState.collectAsStateWithLifecycle()
  val nationalSafetyAiState by viewModel.nationalSafetyAiState.collectAsStateWithLifecycle()
  val posterUiState by viewModel.emergencyPosterUiState.collectAsStateWithLifecycle()
  val externalContacts by viewModel.externalContacts.collectAsStateWithLifecycle()

  val emergencyExternalContacts = externalContacts.filter { it.isEmergencyContact }

  LaunchedEffect(familyMembers) {
    viewModel.syncEmergencyHouseholdRoster(familyMembers)
  }

  EmergencyReadinessHubScreen(
    householdName = householdName.ifBlank { "FamilyOS Home" },
    snapshot = snapshot,
    summary = summary,
    memberSummaries = memberSummaries,
    familyMembers = familyMembers,
    externalEmergencyContacts = emergencyExternalContacts,
    activeDrill = activeDrill,
    aiState = aiState,
    nationalSafetyAiState = nationalSafetyAiState,
    posterUiState = posterUiState,
    onBack = onBack,
    onStartLiveDrill = { scId, participants, isSurprise, kidMode, voice ->
      viewModel.startEmergencyLiveDrill(scId, participants, isSurprise, kidMode, voice)
    },
    onTriggerSurpriseDrill = { viewModel.triggerRandomEmergencySurpriseDrill() },
    onToggleDrillPause = { viewModel.toggleEmergencyDrillPause() },
    onToggleDrillVoice = { viewModel.toggleEmergencyDrillVoice() },
    onToggleDrillKidMode = { viewModel.toggleEmergencyDrillKidMode() },
    onRepeatDrillVoice = { viewModel.repeatEmergencyDrillVoice() },
    onPreviousDrillStep = { viewModel.previousEmergencyDrillStep() },
    onCompleteDrillStep = { viewModel.completeEmergencyDrillStep() },
    onDismissActiveDrill = { viewModel.dismissActiveEmergencyDrill() },
    onUpdateScenarioRoles = { scId, roles -> viewModel.updateEmergencyScenarioRoles(scId, roles) },
    onDeleteCustomScenario = { scId -> viewModel.deleteCustomEmergencyScenario(scId) },
    onGenerateAiScenario = { prompt -> viewModel.generateAiEmergencyScenario(prompt) },
    onSavePreviewedAiScenario = { includeSup -> viewModel.savePreviewedAiEmergencyScenario(includeSup) },
    onClearAiScenarioState = { viewModel.clearAiEmergencyScenarioState() },
    onRateFlashcard = { cardId, rating -> viewModel.rateEmergencyFlashcard(cardId, rating) },
    onRecordQuizAttempt = { scId, correct, total -> viewModel.recordEmergencyQuizAttempt(scId, correct, total) },
    onSaveSupply = { viewModel.saveEmergencySupplyItem(it) },
    onDeleteSupply = { viewModel.deleteEmergencySupplyItem(it) },
    onUpdateSupplyQty = { id, qty -> viewModel.updateEmergencySupplyQuantity(id, qty) },
    onPushSupplyToShopping = { viewModel.pushEmergencySupplyToShopping(it) },
    onPushAllNeededSuppliesToShopping = { viewModel.pushAllNeededEmergencySuppliesToShopping() },
    onToggleAutoPushSupplies = { viewModel.toggleAutoPushEmergencySupplies(it) },
    onSaveHomeProfile = { viewModel.saveEmergencyHomeProfile(it) },
    onSaveHomeSpot = { viewModel.saveEmergencyHomeSpot(it) },
    onAttachSpotPhoto = { spotId, uri -> viewModel.attachEmergencySpotPhoto(spotId, uri) },
    onSaveMedicalCard = { viewModel.saveEmergencyMedicalCard(it) },
    onSaveScheduleRule = { viewModel.saveEmergencyScheduleRule(it) },
    onDeleteScheduleRule = { viewModel.deleteEmergencyScheduleRule(it) },
    onCreateLinkedChecklist = { viewModel.createLinkedEmergencyChecklist(it) },
    onGeneratePosterIllustration = { viewModel.generateEmergencyPosterIllustration(it) },
    onSelectNationalCountry = { viewModel.selectNationalEmergencyCountry(it) },
    onLookupNationalCountryWithAi = { viewModel.lookupNationalCountryWithAi(it) },
    onToggleSpeedDialPin = { viewModel.toggleEmergencySpeedDialPin(it) },
    onSaveNationalContact = { viewModel.saveNationalEmergencyContact(it) },
    onRestoreNationalContactDefault = { viewModel.restoreNationalEmergencyContactDefault(it) },
    onResetCountryContactsToDefaults = { viewModel.resetActiveCountryEmergencyContactsToDefaults() },
    onDeleteNationalContact = { viewModel.deleteNationalEmergencyContact(it) },
    onSaveExternalContact = { viewModel.saveExternalContact(it) },
    onTailorRightsWithAi = { viewModel.tailorCivicRightsWithAi(it) },
    onSavePersonalLegalContact = { name, phone -> viewModel.savePersonalLegalContact(name, phone) },
    onSaveRightsPersonalNote = { type, note -> viewModel.saveCivicRightsPersonalNote(type, note) },
    onClearNationalSafetyAiState = { viewModel.clearNationalSafetyAiState() },
    onSpeakCalmRightsScript = { viewModel.speakCalmRightsScript(it) },
    onOpenChecklistsHub = onOpenChecklistsHub,
    onOpenShoppingList = onOpenShoppingList,
    onOpenPrintCenter = onOpenPrintCenter,
    onStatusBanner = { viewModel.showBanner(it) }
  )
}
