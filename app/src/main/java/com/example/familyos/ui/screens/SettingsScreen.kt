package com.example.familyos.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.data.local.DeviceStorageSummary
import com.example.familyos.domain.FamilyDocumentPrinter
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.AppSettings
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.LauncherIconPreset
import com.example.familyos.model.LauncherPhotoFrameStyle
import com.example.familyos.model.ReminderSettings
import com.example.familyos.model.SettingsCategoryDomain
import com.example.familyos.model.SettingsSubmenuTab
import com.example.familyos.ui.components.AppIconPickerDialog
import com.example.familyos.ui.components.QuickAppIconAccessCard
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroSurface

@Composable
fun SettingsScreen(
  appSettings: AppSettings,
  activeTab: SettingsSubmenuTab,
  foodBudget: FoodBudget,
  reminderSettings: ReminderSettings,
  recipeCount: Int,
  plannedMealCount: Int,
  inventory: List<InventoryItem>,
  groceryItems: List<GroceryItem>,
  movementCount: Int,
  choresCount: Int = 0,
  choreRewardsCount: Int = 0,
  wardrobeCount: Int = 0,
  wardrobeWashCount: Int = 0,
  bodyCareProductsCount: Int = 0,
  bodyCareRoutinesCount: Int = 0,
  relationshipsCount: Int = 0,
  externalContactsCount: Int = 0,
  financeRecordsCount: Int = 0,
  householdName: String,
  householdInviteCode: String,
  currentUserEmail: String? = null,
  currentUserName: String? = null,
  activePersonName: String = "Household Member",
  creatorMemberName: String = "Household Member",
  isHouseholdCreator: Boolean = true,
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(isFoundingCreator = isHouseholdCreator),
  appBranding: AppBrandingConfig = AppBrandingConfig(),
  creatorRestrictionReason: String = "",
  onSelectDomain: (SettingsCategoryDomain) -> Unit = {},
  onSelectTab: (SettingsSubmenuTab) -> Unit,
  onUpdateAppSettings: (AppSettings) -> Unit,
  onUpdateAppBranding: (AppBrandingConfig) -> Unit = {},
  onResetAppBranding: () -> Unit = {},
  onProcessAppLogoUri: suspend (Uri) -> Result<String> = { Result.failure(UnsupportedOperationException()) },
  onProcessLauncherIconUri: suspend (Uri) -> Result<String> = onProcessAppLogoUri,
  onPinCustomHomeIcon: (AppBrandingConfig, Boolean) -> Unit = { _, _ -> },
  activeLauncherIcon: LauncherIconPreset = appBranding.launcherIconPreset,
  onSwitchLauncherIcon: (LauncherIconPreset) -> Unit = {},
  onPinPersonalPhotoIcon: (Uri, LauncherPhotoFrameStyle) -> Unit = { _, _ -> },
  onUpdateFoodBudget: (FoodBudget) -> Unit,
  onUpdateReminderSettings: (ReminderSettings) -> Unit,
  onApplyDefaultCardStyleToAllRecipes: () -> Unit,
  onRestoreStarterSeedData: () -> Unit,
  onClearPurchasedGroceries: () -> Unit,
  onClearMovementHistory: () -> Unit,
  onWipeAllLocalDeviceData: () -> Unit = {},
  onResetAllFamilyDataByCreator: () -> Unit = {},
  onDeleteCloudAccountAndData: () -> Unit = {},
  onOpenPermissionsStudio: () -> Unit = {},
  onOpenHouseholdAdmin: () -> Unit = onOpenPermissionsStudio,
  onOpenAdminResetDialog: (() -> Unit)? = null,
  onOpenCollaborationHub: () -> Unit,
  onOpenSyncCenter: () -> Unit = onOpenCollaborationHub,
  onOpenFamilyAppShare: () -> Unit = {},
  onOpenPrintCenter: () -> Unit = {},
  onGoogleSignInClick: () -> Unit = onOpenCollaborationHub,
  onSwitchGoogleAccountClick: () -> Unit = onOpenCollaborationHub,
  onOpenSignInScreen: () -> Unit = onOpenCollaborationHub,
  onRequestSignOut: () -> Unit = {},
  storageSummary: DeviceStorageSummary = DeviceStorageSummary(),
  onRefreshStorageAudit: () -> Unit = {},
  onClearAppCache: () -> Unit = {},
  onExportBackupUri: (Uri) -> Unit = {},
  onImportBackupUri: (Uri) -> Unit = {},
  onShowBanner: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  var showRestoreConfirmDialog by remember { mutableStateOf(false) }
  var showWipeLocalConfirmDialog by remember { mutableStateOf(false) }
  var showDeleteCloudConfirmDialog by remember { mutableStateOf(false) }
  var showResetAllDataConfirmDialog by remember { mutableStateOf(false) }
  var showAppIconStudioDialog by remember { mutableStateOf(false) }

  // Founding Creator & Co-Admins see Admin Settings; non-admin members strictly see General Settings.
  val isAdmin = actorGovernance.isAdmin
  val canAdminReset = actorGovernance.canResetData()

  // Automatically snap back to General Settings if the active role switches from Admin to non-Admin.
  LaunchedEffect(isAdmin, activeTab) {
    if (!isAdmin && activeTab.domain == SettingsCategoryDomain.ADMIN) {
      onSelectTab(SettingsSubmenuTab.APPEARANCE_CARDS)
    }
  }

  val effectiveTab = if (!isAdmin && activeTab.domain == SettingsCategoryDomain.ADMIN) {
    SettingsSubmenuTab.APPEARANCE_CARDS
  } else {
    activeTab
  }
  val activeDomain = effectiveTab.domain
  val domainTabs = remember(activeDomain) {
    SettingsSubmenuTab.entries.filter { it.domain == activeDomain }
  }

  val openResetStudioAction: () -> Unit = {
    if (canAdminReset) {
      if (onOpenAdminResetDialog != null) {
        onOpenAdminResetDialog()
      } else {
        showResetAllDataConfirmDialog = true
      }
    } else {
      onShowBanner(creatorRestrictionReason.ifBlank { "Only the Founding Creator ($creatorMemberName) or a Co-Admin can reset household data." })
    }
  }

  Column(
    modifier = modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    // Peaceful Sanctuary Top Header Bar
    com.example.familyos.ui.components.SanctuarySubScreenTopBar(
      title = if (activeDomain == SettingsCategoryDomain.ADMIN) "Admin Settings" else "General Settings",
      subtitle = effectiveTab.title,
      onBack = onBack,
      backTestTag = "settings_back_button"
    )

    val metrics = com.example.familyos.ui.components.rememberResponsiveMetrics()

    // Top-level General | Admin Segmented Switcher (Strictly shown for Admins only!)
    if (isAdmin) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
          .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
      ) {
        SettingsDomainSwitcher(
          activeDomain = activeDomain,
          roleBadgeLabel = actorGovernance.roleBadgeLabel,
          onSelectDomain = { domain ->
            if (domain != activeDomain) {
              onSelectDomain(domain)
              val firstTab = SettingsSubmenuTab.entries.first { it.domain == domain }
              onSelectTab(firstTab)
            }
          },
          modifier = Modifier.widthIn(max = metrics.maxScreenContentWidth)
        )
      }
    }

    // Domain-Scoped Category Tabs
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)),
      contentAlignment = Alignment.Center
    ) {
      ScrollableTabRow(
        selectedTabIndex = domainTabs.indexOf(effectiveTab).coerceAtLeast(0),
        modifier = Modifier.widthIn(max = metrics.maxScreenContentWidth),
        edgePadding = 12.dp,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.primary
      ) {
        domainTabs.forEach { tab ->
          Tab(
            selected = effectiveTab == tab,
            onClick = { onSelectTab(tab) },
            text = {
              Text(
                text = tab.shortLabel,
                fontWeight = if (effectiveTab == tab) FontWeight.ExtraBold else FontWeight.Medium,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            },
            modifier = Modifier.testTag("settings_tab_${tab.name}")
          )
        }
      }
    }

    // Settings Content Body
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.navigationBars)
        .imePadding()
        .then(com.example.familyos.ui.components.responsiveScreenContainerModifier())
        .padding(vertical = metrics.verticalPadding)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
    ) {
      if (activeDomain == SettingsCategoryDomain.ADMIN && isAdmin) {
        AdminSettingsBanner(
          householdName = householdName,
          roleBadgeLabel = actorGovernance.roleBadgeLabel
        )
      }

      when (effectiveTab) {
        // ==================== GENERAL SETTINGS (ALL USERS) ====================
        SettingsSubmenuTab.APPEARANCE_CARDS -> {
          QuickAppIconAccessCard(
            activePreset = activeLauncherIcon,
            appName = appBranding.effectiveAppName,
            onOpenIconStudio = { showAppIconStudioDialog = true }
          )

          SettingsAccountSessionCard(
            currentUserEmail = currentUserEmail,
            currentUserName = currentUserName,
            householdName = householdName,
            householdInviteCode = householdInviteCode,
            onSignInWithGoogle = onGoogleSignInClick,
            onSwitchAccount = onSwitchGoogleAccountClick,
            onOpenSignInScreen = onOpenSignInScreen,
            onRequestSignOut = onRequestSignOut,
            onRequestDeleteAccount = { showDeleteCloudConfirmDialog = true }
          )

          com.example.familyos.ui.components.FamilyShareEntryCard(
            householdName = householdName,
            inviteCode = householdInviteCode,
            onOpenShareHub = onOpenFamilyAppShare
          )

          AppearanceAndCardSettingsPanel(
            appSettings = appSettings,
            appBranding = appBranding,
            householdName = householdName,
            actorGovernance = actorGovernance,
            onUpdateAppSettings = onUpdateAppSettings,
            onUpdateAppBranding = onUpdateAppBranding,
            onResetAppBranding = onResetAppBranding,
            onProcessAppLogoUri = onProcessAppLogoUri,
            onProcessLauncherIconUri = onProcessLauncherIconUri,
            onPinCustomHomeIcon = onPinCustomHomeIcon,
            activeLauncherIcon = activeLauncherIcon,
            onSwitchLauncherIcon = onSwitchLauncherIcon,
            onPinPersonalPhotoIcon = onPinPersonalPhotoIcon,
            onApplyDefaultCardStyleToAllRecipes = onApplyDefaultCardStyleToAllRecipes,
            onShowBanner = onShowBanner
          )
        }

        SettingsSubmenuTab.NOTIFICATIONS_PRINT -> {
          NotificationsCalendarAndPrintSettingsPanel(
            appSettings = appSettings,
            reminderSettings = reminderSettings,
            onUpdateAppSettings = onUpdateAppSettings,
            onUpdateReminderSettings = onUpdateReminderSettings,
            onOpenPrintCenter = onOpenPrintCenter,
            onShowBanner = onShowBanner
          )
        }

        SettingsSubmenuTab.PLAY_STORE_READY -> {
          PlayStoreReadinessAndPrivacyPanel(
            currentUserEmail = currentUserEmail,
            householdName = householdName,
            householdInviteCode = householdInviteCode,
            appBranding = appBranding,
            storageSummary = storageSummary,
            onRefreshStorageAudit = onRefreshStorageAudit,
            onClearAppCache = onClearAppCache,
            onRequestDeleteCloudAccount = { showDeleteCloudConfirmDialog = true },
            onRequestWipeAllLocalData = { showWipeLocalConfirmDialog = true },
            onOpenCollaborationHub = onOpenCollaborationHub,
            onShowBanner = onShowBanner
          )
        }

        // ==================== ADMIN SETTINGS (ADMINS ONLY) ====================
        SettingsSubmenuTab.ADMIN_GOVERNANCE_BRANDING -> {
          AdminGovernanceCommandCard(
            actorGovernance = actorGovernance,
            onOpenHouseholdAdmin = onOpenHouseholdAdmin,
            onOpenPermissionsStudio = onOpenPermissionsStudio,
            onOpenResetStudio = openResetStudioAction
          )

          AdminBrandingSettingsPanel(
            appBranding = appBranding,
            householdName = householdName,
            actorGovernance = actorGovernance,
            onUpdateAppBranding = onUpdateAppBranding,
            onResetAppBranding = onResetAppBranding,
            onProcessAppLogoUri = onProcessAppLogoUri,
            onProcessLauncherIconUri = onProcessLauncherIconUri,
            onPinCustomHomeIcon = onPinCustomHomeIcon,
            onShowBanner = onShowBanner
          )
        }

        SettingsSubmenuTab.UNITS_BUDGET -> {
          UnitsCurrencyAndBudgetSettingsPanel(
            appSettings = appSettings,
            foodBudget = foodBudget,
            canManageSharedRules = actorGovernance.canManageSettingsAndBudgets(),
            onUpdateAppSettings = onUpdateAppSettings,
            onUpdateFoodBudget = onUpdateFoodBudget,
            onShowBanner = onShowBanner
          )
        }

        SettingsSubmenuTab.SPACES_RULES -> {
          SpacesAndRulesSettingsPanel(
            appSettings = appSettings,
            reminderSettings = reminderSettings,
            canManageSharedRules = actorGovernance.canManageSettingsAndBudgets(),
            onUpdateAppSettings = onUpdateAppSettings,
            onUpdateReminderSettings = onUpdateReminderSettings,
            onShowBanner = onShowBanner
          )
        }

        SettingsSubmenuTab.DATABASE_BACKUP -> {
          DatabaseBackupAndCacheSettingsPanel(
            recipeCount = recipeCount,
            plannedMealCount = plannedMealCount,
            inventory = inventory,
            groceryItems = groceryItems,
            movementCount = movementCount,
            choresCount = choresCount,
            choreRewardsCount = choreRewardsCount,
            wardrobeCount = wardrobeCount,
            wardrobeWashCount = wardrobeWashCount,
            bodyCareProductsCount = bodyCareProductsCount,
            bodyCareRoutinesCount = bodyCareRoutinesCount,
            relationshipsCount = relationshipsCount,
            externalContactsCount = externalContactsCount,
            financeRecordsCount = financeRecordsCount,
            householdName = householdName,
            householdInviteCode = householdInviteCode,
            storageSummary = storageSummary,
            onRefreshStorageAudit = onRefreshStorageAudit,
            onClearAppCache = onClearAppCache,
            onExportBackupUri = onExportBackupUri,
            onImportBackupUri = onImportBackupUri,
            onPrintInventorySnapshot = {
              FamilyDocumentPrinter.printInventoryTablePdf(
                context = context,
                inventory = inventory,
                selectedLocation = null,
                groupedByLocation = appSettings.defaultInventoryPrintGroupedByLocation
              )
              onShowBanner("Opening Portrait A4 Inventory Database Snapshot PDF...")
            },
            onPrintShoppingSnapshot = {
              FamilyDocumentPrinter.printShoppingListPdf(
                context = context,
                groceryItems = groceryItems,
                filterTitle = "Full Household Shopping & Restock Snapshot",
                householdName = householdName
              )
              onShowBanner("Opening Portrait A4 Shopping List Snapshot PDF...")
            },
            onRequestRestoreSeed = { showRestoreConfirmDialog = true },
            onClearPurchasedGroceries = {
              onClearPurchasedGroceries()
              onShowBanner("Cleared all purchased items from the Shopping List.")
            },
            onClearMovementHistory = {
              onClearMovementHistory()
              onShowBanner("Cleared inventory movement audit logs.")
            },
            onOpenCollaborationHub = onOpenCollaborationHub,
            onOpenSyncCenter = onOpenSyncCenter,
            onOpenPlayStorePrivacyTab = {
              onSelectTab(SettingsSubmenuTab.PLAY_STORE_READY)
            },
            roleBadgeLabel = actorGovernance.roleBadgeLabel,
            onRequestResetAllData = openResetStudioAction,
            onShowBanner = onShowBanner
          )
        }
      }

      Spacer(modifier = Modifier.height(60.dp))
    }
  }

  if (showAppIconStudioDialog) {
    AppIconPickerDialog(
      activePreset = activeLauncherIcon,
      appName = appBranding.effectiveAppName,
      onSelectPreset = onSwitchLauncherIcon,
      onPinPersonalPhotoIcon = onPinPersonalPhotoIcon,
      onDismiss = { showAppIconStudioDialog = false }
    )
  }

  if (showRestoreConfirmDialog) {
    com.example.familyos.ui.components.AdaptiveFormDialog(
      onDismissRequest = { showRestoreConfirmDialog = false },
      title = "Restore Starter Recipes & Sample Inventory?",
      footer = {
        com.example.familyos.ui.components.AdaptiveDialogActionFooter(
          cancelLabel = "Cancel",
          confirmLabel = "Restore Data",
          onCancel = { showRestoreConfirmDialog = false },
          onConfirm = {
            showRestoreConfirmDialog = false
            onRestoreStarterSeedData()
            onShowBanner("Starter recipes, family profiles & sample inventory restored!")
          }
        )
      }
    ) {
      Text(
        text = "This will re-seed all default FamilyOS recipes, family member profiles, sample kitchen inventory items, and starter shopping list entries without deleting your custom additions.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }

  if (showWipeLocalConfirmDialog) {
    com.example.familyos.ui.components.AdaptiveFormDialog(
      onDismissRequest = { showWipeLocalConfirmDialog = false },
      title = "Clear My Local Device Data?",
      footer = {
        com.example.familyos.ui.components.AdaptiveDialogActionFooter(
          cancelLabel = "Cancel",
          confirmLabel = "Clear Local Data",
          onCancel = { showWipeLocalConfirmDialog = false },
          onConfirm = {
            showWipeLocalConfirmDialog = false
            onWipeAllLocalDeviceData()
          },
          isDestructive = true,
          confirmTestTag = "btn_confirm_wipe_local_data"
        )
      }
    ) {
      Text(
        text = "This removes locally stored recipes, meal plans, inventory, checklists, chores, wardrobe, body care, and temporary cache from this phone only. Your synced Cloud Firestore household data and other family devices will NOT be affected.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }

  if (showDeleteCloudConfirmDialog) {
    com.example.familyos.ui.components.AdaptiveFormDialog(
      onDismissRequest = { showDeleteCloudConfirmDialog = false },
      title = "Delete Cloud Account & Household Data?",
      footer = {
        com.example.familyos.ui.components.AdaptiveDialogActionFooter(
          cancelLabel = "Cancel",
          confirmLabel = "Delete Cloud Data",
          onCancel = { showDeleteCloudConfirmDialog = false },
          onConfirm = {
            showDeleteCloudConfirmDialog = false
            onDeleteCloudAccountAndData()
          },
          isDestructive = true,
          confirmTestTag = "btn_confirm_delete_cloud_data_settings"
        )
      }
    ) {
      Text(
        text = "This permanently deletes all synced household records (including recipes, groceries, checklists, goals, projects, tasks, chores, and member profiles) associated with your Google account from Cloud Firestore and signs out your account on this device.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }

  if (showResetAllDataConfirmDialog && canAdminReset) {
    com.example.familyos.ui.components.AdaptiveFormDialog(
      onDismissRequest = { showResetAllDataConfirmDialog = false },
      title = "Caution: Reset All Household Data?",
      subtitle = "Admin Verified: $activePersonName (${actorGovernance.roleBadgeLabel})",
      footer = {
        com.example.familyos.ui.components.AdaptiveDialogActionFooter(
          cancelLabel = "Cancel",
          confirmLabel = "Reset All Data",
          onCancel = { showResetAllDataConfirmDialog = false },
          onConfirm = {
            showResetAllDataConfirmDialog = false
            onResetAllFamilyDataByCreator()
          },
          isDestructive = true,
          cancelTestTag = "btn_cancel_reset_all_data_settings",
          confirmTestTag = "btn_confirm_reset_all_data_settings"
        )
      }
    ) {
      Text(
        text = "Proceed with caution: This resets all family recipes, meal plans, pantry & fridge inventory, checklists, goals, projects, tasks, chores, budgets, and shopping lists back to their clean initial household state. Only the Founding Creator or a Co-Admin can perform this reset.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun SettingsDomainSwitcher(
  activeDomain: SettingsCategoryDomain,
  roleBadgeLabel: String,
  onSelectDomain: (SettingsCategoryDomain) -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
      .padding(4.dp)
      .testTag("settings_domain_switcher"),
    horizontalArrangement = Arrangement.spacedBy(6.dp)
  ) {
    val isGeneral = activeDomain == SettingsCategoryDomain.GENERAL
    val isAdminSelected = activeDomain == SettingsCategoryDomain.ADMIN

    Surface(
      shape = RoundedCornerShape(11.dp),
      color = if (isGeneral) MaterialTheme.colorScheme.primary else Color.Transparent,
      tonalElevation = if (isGeneral) 2.dp else 0.dp,
      modifier = Modifier
        .weight(1f)
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(11.dp))
        .clickable { onSelectDomain(SettingsCategoryDomain.GENERAL) }
        .testTag("btn_settings_domain_general")
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          imageVector = Icons.Default.Tune,
          contentDescription = null,
          tint = if (isGeneral) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "General",
          style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.ExtraBold,
            color = if (isGeneral) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }

    Surface(
      shape = RoundedCornerShape(11.dp),
      color = if (isAdminSelected) MaterialTheme.colorScheme.secondary else Color.Transparent,
      tonalElevation = if (isAdminSelected) 2.dp else 0.dp,
      modifier = Modifier
        .weight(1f)
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(11.dp))
        .clickable { onSelectDomain(SettingsCategoryDomain.ADMIN) }
        .testTag("btn_settings_domain_admin")
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          imageVector = Icons.Default.AdminPanelSettings,
          contentDescription = null,
          tint = if (isAdminSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Admin",
          style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.ExtraBold,
            color = if (isAdminSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(6.dp))
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = if (isAdminSelected) {
            MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.2f)
          } else {
            MaterialTheme.colorScheme.secondaryContainer
          }
        ) {
          Text(
            text = roleBadgeLabel,
            style = MaterialTheme.typography.labelSmall.copy(
              fontSize = 9.sp,
              fontWeight = FontWeight.ExtraBold,
              color = if (isAdminSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSecondaryContainer
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun AdminSettingsBanner(
  householdName: String,
  roleBadgeLabel: String
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("settings_admin_banner")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Icon(
        imageVector = Icons.Default.AdminPanelSettings,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.size(20.dp)
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Admin Settings • $householdName",
          style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer
          )
        )
        Text(
          text = "Visible only to Founding Creator & Co-Admins ($roleBadgeLabel). Changes here govern shared household rules, branding, backups & resets.",
          style = MaterialTheme.typography.labelSmall.copy(
            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
          )
        )
      }
    }
  }
}

@Composable
private fun AdminGovernanceCommandCard(
  actorGovernance: ActorGovernanceContext,
  onOpenHouseholdAdmin: () -> Unit,
  onOpenPermissionsStudio: () -> Unit,
  onOpenResetStudio: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("settings_admin_governance_card"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Default.Security,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "Household Governance & Permissions",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = "Manage member role presets, space capabilities & clean-slate resets",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.primaryContainer
        ) {
          Text(
            text = actorGovernance.roleBadgeLabel,
            style = MaterialTheme.typography.labelSmall.copy(
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              fontWeight = FontWeight.ExtraBold
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onOpenHouseholdAdmin,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("btn_settings_open_household_admin"),
          shape = RoundedCornerShape(10.dp)
        ) {
          Text(
            text = "Open Household & Admin Command Center",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(
            onClick = onOpenPermissionsStudio,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_settings_open_permissions_studio"),
            shape = RoundedCornerShape(10.dp)
          ) {
            Text(
              "Permissions Matrix",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          OutlinedButton(
            onClick = onOpenResetStudio,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_settings_open_reset_studio"),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f))
          ) {
            Text(
              text = "Reset Spaces",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsAccountSessionCard(
  currentUserEmail: String?,
  currentUserName: String?,
  householdName: String,
  householdInviteCode: String,
  onSignInWithGoogle: () -> Unit,
  onSwitchAccount: () -> Unit,
  onOpenSignInScreen: () -> Unit,
  onRequestSignOut: () -> Unit,
  onRequestDeleteAccount: () -> Unit
) {
  val isSignedIn = !currentUserEmail.isNullOrBlank()
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("settings_account_session_card"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      width = 1.dp,
      color = if (isSignedIn) Color(0xFF10B981).copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(
                if (isSignedIn) Color(0xFF10B981).copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.primaryContainer
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = if (isSignedIn) Icons.Default.CloudDone else Icons.Default.AccountCircle,
              contentDescription = if (isSignedIn) "Signed in" else "Guest Local Mode",
              tint = if (isSignedIn) Color(0xFF059669) else MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(21.dp)
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = if (isSignedIn) (currentUserName ?: "Google Account Connected") else "Account & Session • Guest Local Mode",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = if (isSignedIn) {
                "$currentUserEmail • Household $householdName ($householdInviteCode)"
              } else {
                "Local device data stays saved automatically • Sign in for cloud sync"
              },
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            )
          }
        }
      }

      if (!isSignedIn) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = onSignInWithGoogle,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_settings_sign_in"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = moodHeroSurface(),
              contentColor = moodHeroInk()
            )
          ) {
            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Sign in with Google", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }

          OutlinedButton(
            onClick = onOpenSignInScreen,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_settings_open_welcome_sign_in"),
            shape = RoundedCornerShape(10.dp)
          ) {
            Text("Welcome Gate", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(
            onClick = onSwitchAccount,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_settings_switch_account"),
            shape = RoundedCornerShape(10.dp)
          ) {
            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Switch Account", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }

          Button(
            onClick = onRequestSignOut,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_settings_sign_out"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.errorContainer,
              contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
          ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Sign Out", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }

        OutlinedButton(
          onClick = onRequestDeleteAccount,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("btn_account_card_delete_account"),
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
        ) {
          Icon(
            Icons.Default.DeleteForever,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(15.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            "Delete My Cloud Account",
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.error
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }
  }
}
