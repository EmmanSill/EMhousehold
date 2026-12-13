package com.example.familyos.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.familyos.domain.CareOutreachHelper
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GiftStatus
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeImportSource
import com.example.familyos.model.RelationshipInteractionLog
import com.example.familyos.model.SpaceWorkspace
import com.example.familyos.ui.components.AccountSessionDialog
import com.example.familyos.ui.components.AdminBrandingStudioDialog
import com.example.familyos.ui.components.AdminPermissionsStudioDialog
import com.example.familyos.ui.components.AdminResetDataDialog
import com.example.familyos.ui.components.EditHouseholdNameDialog
import com.example.familyos.ui.components.HouseholdCollaborationDialog
import com.example.familyos.ui.components.PrintableRecipeCardDialog
import com.example.familyos.ui.components.QuickMeasurementConverterDialog
import com.example.familyos.ui.components.UniversalRecipeImporterDialog
import com.example.familyos.ui.components.UniversalSearchOverlayDialog
import com.example.familyos.ui.screens.AddRecipeDialog
import com.example.familyos.ui.screens.CareMessageComposerDialog
import com.example.familyos.ui.screens.ExternalContactEditorDialog
import com.example.familyos.ui.screens.GiftBudgetPlannerDialog
import com.example.familyos.ui.screens.GiftCareSheetDialog
import com.example.familyos.ui.screens.RelationshipDialogRequest
import com.example.familyos.ui.screens.RelationshipInteractionDialog
import com.example.familyos.ui.screens.RelationshipLinkEditorDialog
import com.example.familyos.ui.screens.RelationshipMilestoneDialog
import com.example.familyos.ui.screens.RelationshipPersonEditorDialog

@Composable
fun FamilyOSWorkspaceOverlays(
  viewModel: MainViewModel,
  context: Context,
  realFamilyMembers: List<FamilyMember>,
  activePerson: FamilyMember?,
  activePersonName: String,
  isHouseholdCreator: Boolean,
  creatorRestrictionReason: String,
  canCreateAdminLocalAccount: Boolean,
  showAddRecipeDialog: Boolean,
  onDismissAddRecipeDialog: () -> Unit,
  showUniversalImporterFromDrawer: Boolean,
  importerInitialTabFromDrawer: Int = 0,
  onDismissUniversalImporterFromDrawer: () -> Unit,
  printQrRecipeFromImporter: Recipe?,
  onSetPrintQrRecipeFromImporter: (Recipe?) -> Unit,
  showCollaborationHubDialog: Boolean,
  onOpenCollaborationHubDialog: () -> Unit,
  onDismissCollaborationHubDialog: () -> Unit,
  showAdminPermissionsDialog: Boolean,
  permissionsDialogPreselectedMemberId: String?,
  onOpenAdminPermissionsDialog: (String?) -> Unit,
  onDismissAdminPermissionsDialog: () -> Unit,
  showAdminResetDataDialog: Boolean,
  onOpenAdminResetDataDialog: () -> Unit,
  onDismissAdminResetDataDialog: () -> Unit,
  showAdminBrandingDialog: Boolean,
  onDismissAdminBrandingDialog: () -> Unit,
  showAccountSessionDialog: Boolean,
  onDismissAccountSessionDialog: () -> Unit,
  onRequestSignOut: () -> Unit,
  showEditHouseholdNameDialog: Boolean,
  onDismissEditHouseholdNameDialog: () -> Unit,
  showGlobalUnitConverterDialog: Boolean,
  onDismissGlobalUnitConverterDialog: () -> Unit,
  showUniversalSearchDialog: Boolean,
  onDismissUniversalSearchDialog: () -> Unit,
  onSelectKitchenSubTab: (Int) -> Unit,
  relationshipDialogRequest: RelationshipDialogRequest? = null,
  onOpenRelationshipDialog: (RelationshipDialogRequest) -> Unit = {},
  onDismissRelationshipDialog: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val recipes by viewModel.recipes.collectAsStateWithLifecycle()
  val inventory by viewModel.inventory.collectAsStateWithLifecycle()
  val groceryItems by viewModel.groceryItems.collectAsStateWithLifecycle()
  val chores by viewModel.chores.collectAsStateWithLifecycle()
  val maintenanceTasks by viewModel.maintenanceTasks.collectAsStateWithLifecycle()
  val wardrobeItems by viewModel.wardrobeItems.collectAsStateWithLifecycle()
  val outfitPlans by viewModel.outfitPlans.collectAsStateWithLifecycle()
  val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
  val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
  val appBranding by viewModel.appBranding.collectAsStateWithLifecycle()
  val actorGovernance by viewModel.actorGovernance.collectAsStateWithLifecycle()
  val permissionsPolicy by viewModel.permissionsPolicy.collectAsStateWithLifecycle()
  val creatorAuthority by viewModel.creatorAuthority.collectAsStateWithLifecycle()
  val authSessionState by viewModel.authSessionState.collectAsStateWithLifecycle()
  val activeLocalAccount by viewModel.activeLocalAccount.collectAsStateWithLifecycle()
  val localAccounts by viewModel.localAccounts.collectAsStateWithLifecycle()
  val pendingJoinRequests by viewModel.pendingJoinRequests.collectAsStateWithLifecycle()
  val currentUserEmail by viewModel.currentUserEmail.collectAsStateWithLifecycle()
  val currentUserName by viewModel.currentUserName.collectAsStateWithLifecycle()
  val householdName by viewModel.householdName.collectAsStateWithLifecycle()
  val householdInviteCode by viewModel.householdInviteCode.collectAsStateWithLifecycle()
  val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
  val importExtractionState by viewModel.importExtractionState.collectAsStateWithLifecycle()
  val relationshipPeople by viewModel.relationshipPeople.collectAsStateWithLifecycle()
  val relationshipMilestones by viewModel.relationshipMilestones.collectAsStateWithLifecycle()
  val externalContacts by viewModel.externalContacts.collectAsStateWithLifecycle()
  val foodBudget by viewModel.foodBudget.collectAsStateWithLifecycle()
  val giftBudgetPlan by viewModel.giftBudgetPlan.collectAsStateWithLifecycle()
  val activeChores = chores.filter { !it.isDeleted }

  if (showAddRecipeDialog) {
    AddRecipeDialog(
      onDismiss = onDismissAddRecipeDialog,
      onConfirm = { newRecipe ->
        viewModel.saveRecipe(newRecipe)
        onDismissAddRecipeDialog()
      },
      familyMembers = realFamilyMembers
    )
  }

  if (showUniversalImporterFromDrawer) {
    UniversalRecipeImporterDialog(
      existingRecipes = recipes,
      familyMembers = realFamilyMembers,
      inventoryItems = inventory,
      defaultCardStyle = appSettings.defaultCardStyle,
      initialTabIndex = importerInitialTabFromDrawer,
      extractionState = importExtractionState,
      onExtractPdfUri = { pdfUri -> viewModel.extractRecipesFromPdfUri(pdfUri) },
      onImportSamsungFood = { rawInput -> viewModel.importFromSamsungFoodInput(rawInput) },
      onRetryExtraction = { viewModel.retryLastImportExtraction() },
      onClearExtractionState = { viewModel.clearImportExtractionState() },
      onSaveMultipleRecipes = { extractedList ->
        viewModel.saveAllExtractedRecipes(extractedList)
        onDismissUniversalImporterFromDrawer()
      },
      canCreateKitchen = actorGovernance.canCreate(GovernanceSpace.KITCHEN),
      onDismiss = onDismissUniversalImporterFromDrawer,
      onSaveImportedRecipe = { importedRec, openQrStudio ->
        viewModel.saveRecipe(importedRec)
        onDismissUniversalImporterFromDrawer()
        if (openQrStudio) {
          onSetPrintQrRecipeFromImporter(importedRec)
        } else {
          viewModel.selectRecipe(importedRec)
          viewModel.openSubScreen(SubScreen.RECIPE_DETAIL)
        }
      },
      onStartCookingNow = { importedRec ->
        viewModel.saveRecipe(importedRec)
        onDismissUniversalImporterFromDrawer()
        viewModel.startCooking(importedRec, null)
      }
    )
  }

  if (printQrRecipeFromImporter != null) {
    PrintableRecipeCardDialog(
      initialRecipe = printQrRecipeFromImporter,
      allRecipes = recipes,
      onDismiss = { onSetPrintQrRecipeFromImporter(null) },
      onOpenRecipeOverview = { rec ->
        onSetPrintQrRecipeFromImporter(null)
        viewModel.selectRecipe(rec)
        viewModel.openSubScreen(SubScreen.RECIPE_DETAIL)
      },
      onStartCookingInstructions = { rec ->
        onSetPrintQrRecipeFromImporter(null)
        viewModel.startCooking(rec, null)
      }
    )
  }

  if (showCollaborationHubDialog) {
    HouseholdCollaborationDialog(
      currentUserEmail = currentUserEmail,
      currentUserName = currentUserName,
      householdInviteCode = householdInviteCode,
      householdName = householdName,
      syncStatus = syncStatus,
      familyMembers = realFamilyMembers,
      activePerson = activePerson,
      creatorMemberName = creatorAuthority.creatorMemberName,
      isHouseholdCreator = isHouseholdCreator,
      actorGovernance = actorGovernance,
      creatorRestrictionReason = creatorRestrictionReason,
      pendingJoinRequestCount = if (isHouseholdCreator) pendingJoinRequests.size else 0,
      onSelectActivePerson = { member -> viewModel.setActivePerson(member) },
      onOpenFamilyProfiles = {
        onDismissCollaborationHubDialog()
        viewModel.openSubScreen(SubScreen.FAMILY_PROFILES)
      },
      onOpenPermissionsStudio = {
        onOpenAdminPermissionsDialog(null)
      },
      onOpenAdminResetDialog = onOpenAdminResetDataDialog,
      onRegenerateFamilyCode = { viewModel.regenerateUniqueFamilyCode() },
      onGoogleSignedIn = { user -> viewModel.onGoogleUserSignedIn(user) },
      onRequestSignOut = onRequestSignOut,
      onDeleteCloudAccountAndData = { viewModel.deleteCloudAccountAndData() },
      onResetAllFamilyDataByCreator = { viewModel.resetAllFamilyDataByCreator() },
      onPushLocalToCloudNow = { viewModel.pushLocalGroceriesToCloudNow() },
      onDismiss = onDismissCollaborationHubDialog
    )
  }

  if (showAdminPermissionsDialog) {
    AdminPermissionsStudioDialog(
      actorGovernance = actorGovernance,
      permissionsPolicy = permissionsPolicy,
      familyMembers = realFamilyMembers,
      foundingCreatorUid = creatorAuthority.creatorGoogleUid.orEmpty(),
      foundingCreatorMemberId = creatorAuthority.creatorMemberId,
      initialSelectedMemberId = permissionsDialogPreselectedMemberId,
      onApplyRolePreset = { member, preset -> viewModel.applyMemberRolePreset(member, preset) },
      onUpdateSpacePermission = { member, space, perm ->
        viewModel.updateMemberSpacePermission(member, space, perm)
      },
      onUpdateSystemPrivilege = { member, canApprove, canManage ->
        viewModel.updateMemberSystemPrivilege(member, canApprove, canManage)
      },
      onToggleCoAdmin = { member, promote -> viewModel.toggleMemberCoAdmin(member, promote) },
      onUpdateMemberProfile = { member, transform, summary ->
        viewModel.updateMemberPermissionProfile(member, transform, summary)
      },
      onStartPreviewAsMember = { member ->
        viewModel.startAdminPreviewAsMember(member)
      },
      onDismiss = onDismissAdminPermissionsDialog
    )
  }

  if (showAdminResetDataDialog) {
    AdminResetDataDialog(
      actorGovernance = actorGovernance,
      onConfirmReset = { spaces, resetRules ->
        viewModel.resetSpacesByAdmin(spaces, resetRules)
      },
      onDismiss = onDismissAdminResetDataDialog
    )
  }

  if (showAdminBrandingDialog) {
    AdminBrandingStudioDialog(
      currentBranding = appBranding,
      householdName = householdName,
      actorGovernance = actorGovernance,
      onSaveBranding = { viewModel.updateAppBranding(it, hostContext = context) },
      onResetBranding = { viewModel.resetAppBrandingToDefault() },
      onProcessLogoUri = { uri -> viewModel.processPickedAppLogoUri(uri) },
      onProcessLauncherIconUri = { uri -> viewModel.processPickedLauncherIconUri(uri) },
      onPinCustomHomeIcon = { branding, force ->
        viewModel.pinCustomHomeScreenIcon(
          branding = branding,
          hostContext = context,
          forceRequestPin = force
        )
      },
      onShowBanner = { msg -> viewModel.showBanner(msg) },
      onDismiss = onDismissAdminBrandingDialog
    )
  }

  if (showAccountSessionDialog) {
    AccountSessionDialog(
      authSessionState = authSessionState,
      householdName = householdName,
      householdInviteCode = householdInviteCode,
      syncStatus = syncStatus,
      activePersonName = activePersonName,
      activeLocalAccount = activeLocalAccount,
      localAccounts = localAccounts,
      canCreateAdminAccount = canCreateAdminLocalAccount,
      customAccountAvatarUri = appSettings.customAccountAvatarUri,
      onUpdateProfilePhoto = { newPhotoUri ->
        viewModel.updateActiveAccountProfilePhoto(newPhotoUri)
      },
      onGoogleSignedIn = { user ->
        viewModel.onGoogleUserSignedIn(user)
        viewModel.showBanner("Signed in as ${user.email ?: user.displayName ?: "Google Account"}")
      },
      onOpenSignInScreen = { viewModel.openSignInScreen() },
      onOpenCollaborationHub = onOpenCollaborationHubDialog,
      onSyncNow = { viewModel.triggerSync() },
      onRequestSignOut = onRequestSignOut,
      onBeforeAccountSwitch = { viewModel.cancelCloudListenersBeforeSignOut() },
      onSignInLocalAccount = { u, p, cb ->
        viewModel.signInLocalAccount(u, p, cb)
      },
      onCreateLocalAccount = { display, u, p, cp, role, adm, avatarUri, cb ->
        viewModel.registerLocalAccount(display, u, p, cp, role, adm, avatarUri, cb)
      },
      onSignOutLocalAccount = {
        viewModel.signOutLocalAccount(openWelcomeGate = false)
      },
      onShowMessage = { msg -> viewModel.showBanner(msg) },
      onDismiss = onDismissAccountSessionDialog
    )
  }

  if (showEditHouseholdNameDialog) {
    EditHouseholdNameDialog(
      currentHouseholdName = householdName,
      onDismiss = onDismissEditHouseholdNameDialog,
      onSave = { updated ->
        viewModel.updateHouseholdName(updated)
        onDismissEditHouseholdNameDialog()
      }
    )
  }

  if (showGlobalUnitConverterDialog) {
    QuickMeasurementConverterDialog(
      activeSystem = appSettings.measurementSystem,
      onSelectActiveSystem = { sys -> viewModel.setMeasurementSystem(sys) },
      onDismiss = onDismissGlobalUnitConverterDialog
    )
  }

  if (showUniversalSearchDialog) {
    UniversalSearchOverlayDialog(
      onDismiss = onDismissUniversalSearchDialog,
      recipes = recipes,
      inventory = inventory,
      groceries = groceryItems,
      chores = activeChores,
      maintenanceTasks = maintenanceTasks,
      wardrobeItems = wardrobeItems,
      outfitPlans = outfitPlans,
      calendarEvents = calendarEvents,
      onOpenRecipe = { rec ->
        viewModel.selectRecipe(rec)
        viewModel.openSubScreen(SubScreen.RECIPE_DETAIL)
      },
      onJumpToInventory = {
        viewModel.closeSubScreen()
        onSelectKitchenSubTab(0)
        viewModel.enterSpace(SpaceWorkspace.KITCHEN, 3)
      },
      onJumpToShopping = {
        viewModel.closeSubScreen()
        onSelectKitchenSubTab(1)
        viewModel.enterSpace(SpaceWorkspace.KITCHEN, 3)
      },
      onJumpToChores = {
        viewModel.closeSubScreen()
        viewModel.enterSpace(SpaceWorkspace.CHORES, 0)
      },
      onJumpToMaintenance = { viewModel.openSubScreen(SubScreen.HOME_MAINTENANCE) },
      onJumpToWardrobe = {
        viewModel.closeSubScreen()
        viewModel.enterSpace(SpaceWorkspace.WARDROBE, 0)
      },
      onJumpToOutfitPlanner = { viewModel.openSubScreen(SubScreen.OUTFIT_PLANNER) },
      onJumpToCalendar = { viewModel.openSubScreen(SubScreen.REMINDERS_CALENDAR) }
    )
  }

  when (val req = relationshipDialogRequest) {
    is RelationshipDialogRequest.EditPerson -> {
      RelationshipPersonEditorDialog(
        existing = req.existing,
        onDismiss = onDismissRelationshipDialog,
        onSave = { person ->
          viewModel.saveRelationshipPerson(person)
          onDismissRelationshipDialog()
        }
      )
    }
    is RelationshipDialogRequest.EditLink -> {
      RelationshipLinkEditorDialog(
        people = relationshipPeople,
        preselectedSourceId = req.preselectedSourceId,
        onDismiss = onDismissRelationshipDialog,
        onSave = { link ->
          viewModel.saveRelationshipLink(link)
          onDismissRelationshipDialog()
        }
      )
    }
    is RelationshipDialogRequest.LogInteraction -> {
      RelationshipInteractionDialog(
        people = relationshipPeople,
        externalContacts = externalContacts,
        preselectedPersonId = req.preselectedPersonId,
        preselectedContactId = req.preselectedContactId,
        onDismiss = onDismissRelationshipDialog,
        onSave = { log ->
          viewModel.logRelationshipInteraction(log)
          onDismissRelationshipDialog()
        }
      )
    }
    is RelationshipDialogRequest.EditMilestone -> {
      RelationshipMilestoneDialog(
        people = relationshipPeople,
        existing = req.existing,
        onDismiss = onDismissRelationshipDialog,
        onSave = { milestone ->
          viewModel.saveRelationshipMilestone(milestone)
          onDismissRelationshipDialog()
        }
      )
    }
    is RelationshipDialogRequest.EditExternalContact -> {
      ExternalContactEditorDialog(
        existing = req.existing,
        onDismiss = onDismissRelationshipDialog,
        onSave = { contact ->
          viewModel.saveExternalContact(contact)
          onDismissRelationshipDialog()
        }
      )
    }
    is RelationshipDialogRequest.OpenCareComposer -> {
      CareMessageComposerDialog(
        request = req,
        onDismiss = onDismissRelationshipDialog,
        onLaunchAndMaybeLog = { channel, recipient, subject, message, autoLog ->
          val result = CareOutreachHelper.launchCareOutreach(
            context = context,
            channel = channel,
            recipient = recipient,
            subject = subject,
            message = message
          )
          result.onSuccess { msg -> viewModel.showBanner(msg) }
            .onFailure { err -> viewModel.showBanner(err.message ?: "Could not open ${channel.shortLabel}.") }
          if (autoLog) {
            val summaryTitle = req.occasionTitle.ifBlank { "Care outreach via ${channel.shortLabel}" }
            viewModel.logRelationshipInteraction(
              RelationshipInteractionLog(
                personId = if (req.isExternalContact) "" else req.targetId,
                externalContactId = if (req.isExternalContact) req.targetId else "",
                personName = req.displayName,
                channel = CareOutreachHelper.toInteractionChannel(channel),
                summary = "${channel.shortLabel}: $summaryTitle",
                notes = message,
                moodRating = 5,
                interactionTimestamp = System.currentTimeMillis()
              )
            )
          }
          onDismissRelationshipDialog()
        }
      )
    }
    is RelationshipDialogRequest.OpenGiftSheet -> {
      val person = if (!req.isExternalContact) relationshipPeople.firstOrNull { it.id == req.targetId } else null
      val contact = if (req.isExternalContact) externalContacts.firstOrNull { it.id == req.targetId } else null
      val milestone = req.milestoneId?.let { mid -> relationshipMilestones.firstOrNull { it.id == mid } }
      val initialIdeas = person?.giftIdeas ?: contact?.giftIdeas ?: ""
      val initialStatus = milestone?.giftStatus?.takeIf { it != GiftStatus.NONE }
        ?: person?.giftStatus
        ?: contact?.giftStatus
        ?: GiftStatus.NONE
      val initialIncludeGift = milestone?.includeGift ?: (person?.giftEligible ?: contact?.giftEligible ?: true)
      GiftCareSheetDialog(
        request = req,
        giftPlan = giftBudgetPlan,
        currencySymbol = foodBudget.currencySymbol,
        initialGiftIdeas = initialIdeas,
        initialGiftStatus = initialStatus,
        initialIncludeGift = initialIncludeGift,
        onSaveGiftDetails = { ideas, status, includeGift ->
          if (req.isExternalContact) {
            viewModel.updateContactGiftDetails(req.targetId, ideas, status)
          } else {
            viewModel.updatePersonGiftDetails(req.targetId, ideas, status)
          }
          if (req.milestoneId != null) {
            viewModel.updateMilestoneGiftDetails(req.milestoneId, includeGift, status)
          }
        },
        onOpenBudgetPlanner = {
          onOpenRelationshipDialog(RelationshipDialogRequest.OpenGiftPlanner)
        },
        onDismiss = onDismissRelationshipDialog
      )
    }
    RelationshipDialogRequest.OpenGiftPlanner -> {
      GiftBudgetPlannerDialog(
        giftPlan = giftBudgetPlan,
        currencySymbol = foodBudget.currencySymbol,
        onUpdateAnnualBudgetCents = { cents -> viewModel.updateAnnualGiftBudgetCents(cents) },
        onUpdatePersonGiftShare = { id, pct, gCount, elig ->
          viewModel.updatePersonGiftShare(id, pct, gCount, elig)
        },
        onUpdateContactGiftShare = { id, pct, gCount, elig ->
          viewModel.updateExternalContactGiftShare(id, pct, gCount, elig)
        },
        onAutoBalance = { viewModel.autoBalanceGiftPercentages() },
        onSplitEqually = { viewModel.splitGiftPercentagesEqually() },
        onDismiss = onDismissRelationshipDialog
      )
    }
    null -> Unit
  }
}
