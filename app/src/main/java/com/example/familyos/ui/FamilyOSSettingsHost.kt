package com.example.familyos.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familyos.ui.components.GoogleHouseholdAuthManager
import com.example.familyos.ui.screens.SettingsScreen
import kotlinx.coroutines.launch

/**
 * Dedicated screen host for [SettingsScreen] to keep `MainActivity.kt` modular and well under
 * the JVM method bytecode size limit while collecting Settings & App Icon states cleanly.
 */
@Composable
fun FamilyOSSettingsHost(
  viewModel: MainViewModel,
  activePersonName: String,
  isHouseholdCreator: Boolean,
  creatorRestrictionReason: String,
  onOpenPermissionsStudio: () -> Unit,
  onOpenAdminResetDialog: () -> Unit,
  onOpenCollaborationHub: () -> Unit,
  onOpenPrintCenter: () -> Unit,
  onRequestSignOut: () -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
  val activeSettingsTab by viewModel.activeSettingsTab.collectAsStateWithLifecycle()
  val foodBudget by viewModel.foodBudget.collectAsStateWithLifecycle()
  val reminderSettings by viewModel.reminderSettings.collectAsStateWithLifecycle()
  val recipes by viewModel.recipes.collectAsStateWithLifecycle()
  val plannedMeals by viewModel.plannedMeals.collectAsStateWithLifecycle()
  val inventory by viewModel.inventory.collectAsStateWithLifecycle()
  val groceryItems by viewModel.groceryItems.collectAsStateWithLifecycle()
  val movements by viewModel.movements.collectAsStateWithLifecycle()
  val chores by viewModel.chores.collectAsStateWithLifecycle()
  val choreRewards by viewModel.choreRewards.collectAsStateWithLifecycle()
  val wardrobeItems by viewModel.wardrobeItems.collectAsStateWithLifecycle()
  val bodyCareProducts by viewModel.bodyCareProducts.collectAsStateWithLifecycle()
  val bodyCareRoutines by viewModel.bodyCareRoutines.collectAsStateWithLifecycle()
  val relationshipPeople by viewModel.relationshipPeople.collectAsStateWithLifecycle()
  val externalContacts by viewModel.externalContacts.collectAsStateWithLifecycle()
  val householdName by viewModel.householdName.collectAsStateWithLifecycle()
  val householdInviteCode by viewModel.householdInviteCode.collectAsStateWithLifecycle()
  val currentUserEmail by viewModel.currentUserEmail.collectAsStateWithLifecycle()
  val currentUserName by viewModel.currentUserName.collectAsStateWithLifecycle()
  val creatorAuthority by viewModel.creatorAuthority.collectAsStateWithLifecycle()
  val actorGovernance by viewModel.actorGovernance.collectAsStateWithLifecycle()
  val appBranding by viewModel.appBranding.collectAsStateWithLifecycle()
  val activeDeviceLauncherIcon by viewModel.activeDeviceLauncherIcon.collectAsStateWithLifecycle()
  val deviceStorageSummary by viewModel.deviceStorageSummary.collectAsStateWithLifecycle()

  val activeChoresCount = chores.count { !it.isDeleted }
  val wardrobeWashCount = wardrobeItems.count { it.status == com.example.familyos.model.GarmentStatus.IN_WASH }

  SettingsScreen(
    appSettings = appSettings,
    activeTab = activeSettingsTab,
    foodBudget = foodBudget,
    reminderSettings = reminderSettings,
    recipeCount = recipes.size,
    plannedMealCount = plannedMeals.size,
    inventory = inventory,
    groceryItems = groceryItems,
    movementCount = movements.size,
    choresCount = activeChoresCount,
    choreRewardsCount = choreRewards.size,
    wardrobeCount = wardrobeItems.size,
    wardrobeWashCount = wardrobeWashCount,
    bodyCareProductsCount = bodyCareProducts.size,
    bodyCareRoutinesCount = bodyCareRoutines.size,
    relationshipsCount = relationshipPeople.size,
    externalContactsCount = externalContacts.size,
    financeRecordsCount = rememberFinanceRecordsCount(viewModel),
    householdName = householdName,
    householdInviteCode = householdInviteCode,
    currentUserEmail = currentUserEmail,
    currentUserName = currentUserName,
    activePersonName = activePersonName,
    creatorMemberName = creatorAuthority.creatorMemberName,
    isHouseholdCreator = isHouseholdCreator,
    actorGovernance = actorGovernance,
    appBranding = appBranding,
    creatorRestrictionReason = creatorRestrictionReason,
    onSelectDomain = { viewModel.selectSettingsDomain(it) },
    onSelectTab = { viewModel.setActiveSettingsTab(it) },
    onUpdateAppSettings = { viewModel.updateAppSettings(it) },
    onUpdateAppBranding = { viewModel.updateAppBranding(it, hostContext = context) },
    onResetAppBranding = { viewModel.resetAppBrandingToDefault() },
    onProcessAppLogoUri = { uri -> viewModel.processPickedAppLogoUri(uri) },
    onProcessLauncherIconUri = { uri -> viewModel.processPickedLauncherIconUri(uri) },
    onPinCustomHomeIcon = { branding, force ->
      viewModel.pinCustomHomeScreenIcon(
        branding = branding,
        hostContext = context,
        forceRequestPin = force
      )
    },
    activeLauncherIcon = activeDeviceLauncherIcon,
    onSwitchLauncherIcon = { preset -> viewModel.switchAppLauncherIcon(preset) },
    onPinPersonalPhotoIcon = { uri, frameStyle ->
      viewModel.pinPersonalPhotoLauncherIcon(uri, frameStyle, hostContext = context)
    },
    onUpdateFoodBudget = { viewModel.updateFoodBudget(it) },
    onUpdateReminderSettings = { viewModel.updateReminderSettings(it) },
    onApplyDefaultCardStyleToAllRecipes = { viewModel.applyDefaultCardStyleToAllRecipes() },
    onRestoreStarterSeedData = { viewModel.restoreStarterSeedData() },
    onClearPurchasedGroceries = { viewModel.clearPurchasedGroceries() },
    onClearMovementHistory = { viewModel.clearMovementHistory() },
    onWipeAllLocalDeviceData = { viewModel.clearMyLocalDeviceData() },
    onDeleteCloudAccountAndData = { viewModel.deleteCloudAccountAndData() },
    onResetAllFamilyDataByCreator = { viewModel.resetAllFamilyDataByCreator() },
    onOpenPermissionsStudio = onOpenPermissionsStudio,
    onOpenHouseholdAdmin = { viewModel.openSubScreen(SubScreen.FAMILY_PROFILES) },
    onOpenAdminResetDialog = onOpenAdminResetDialog,
    onOpenCollaborationHub = onOpenCollaborationHub,
    onOpenSyncCenter = { viewModel.openSubScreen(SubScreen.SYNC_CENTER) },
    onOpenFamilyAppShare = { viewModel.openSubScreen(SubScreen.LAPTOP_DESKTOP_HUB) },
    onOpenPrintCenter = onOpenPrintCenter,
    onGoogleSignInClick = {
      scope.launch {
        GoogleHouseholdAuthManager.signInInteractive(
          context = context,
          onSuccess = { user ->
            viewModel.onGoogleUserSignedIn(user)
            viewModel.showBanner("Signed in as ${user.email ?: user.displayName ?: "Google Account"}")
          },
          onError = { err -> viewModel.showBanner(err) }
        )
      }
    },
    onSwitchGoogleAccountClick = {
      scope.launch {
        GoogleHouseholdAuthManager.switchGoogleAccountInteractive(
          context = context,
          onBeforeSignOut = { viewModel.cancelCloudListenersBeforeSignOut() },
          onSuccess = { user ->
            viewModel.onGoogleUserSignedIn(user)
            viewModel.showBanner("Switched to ${user.email ?: user.displayName ?: "Google Account"}")
          },
          onError = { err -> viewModel.showBanner(err) }
        )
      }
    },
    onOpenSignInScreen = { viewModel.openSignInScreen() },
    onRequestSignOut = onRequestSignOut,
    storageSummary = deviceStorageSummary,
    onRefreshStorageAudit = { viewModel.refreshStorageAudit() },
    onClearAppCache = { viewModel.clearAppCache() },
    onExportBackupUri = { uri -> viewModel.exportHouseholdBackup(uri) },
    onImportBackupUri = { uri -> viewModel.importHouseholdBackup(uri) },
    onShowBanner = { msg -> viewModel.showBanner(msg) },
    onBack = { viewModel.closeSubScreen() }
  )
}
