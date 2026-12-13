package com.example.familyos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.data.remote.CloudHouseholdMembership
import com.example.familyos.domain.GiftBudgetPlan
import com.example.familyos.domain.UpcomingRelationshipDate
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.AdminAuditCategory
import com.example.familyos.model.AdminAuditLogEntry
import com.example.familyos.model.CareChannel
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.HouseholdPermissionsPolicy
import com.example.familyos.model.HouseholdQuietHoursConfig
import com.example.familyos.model.HouseholdRolePreset
import com.example.familyos.model.HouseholdRule
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.SpacePermission
import com.example.familyos.ui.components.AdaptiveFormDialog
import com.example.familyos.ui.components.EditHouseholdNameDialog
import com.example.familyos.ui.components.SanctuarySubScreenTopBar
import com.example.familyos.ui.components.rememberResponsiveMetrics
import com.example.familyos.ui.components.responsiveScreenContainerModifier
import com.example.ui.theme.moodHeroAccent
import com.example.ui.theme.moodHeroDeepSurface
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroSoftSurface
import com.example.ui.theme.moodHeroSurface

@Composable
fun FamilyProfilesScreen(
  familyMembers: List<FamilyMember>,
  householdName: String = "Family Kitchen",
  householdInviteCode: String = "",
  invitesLocked: Boolean = false,
  isHouseholdCreator: Boolean = true,
  isTransferringOwnership: Boolean = false,
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(isFoundingCreator = isHouseholdCreator),
  permissionsPolicy: HouseholdPermissionsPolicy = HouseholdPermissionsPolicy(),
  foundingCreatorUid: String = "",
  foundingCreatorMemberId: String = "",
  pendingJoinRequests: List<CloudHouseholdMembership> = emptyList(),
  adminAuditLogs: List<AdminAuditLogEntry> = emptyList(),
  onUpdateHouseholdName: (String) -> Unit = {},
  onRegenerateFamilyCode: () -> Unit = {},
  onToggleInvitesLocked: (Boolean) -> Unit = {},
  onApproveJoinRequest: (CloudHouseholdMembership, HouseholdRolePreset) -> Unit = { _, _ -> },
  onDeclineJoinRequest: (CloudHouseholdMembership) -> Unit = {},
  onApplyRolePreset: (FamilyMember, HouseholdRolePreset) -> Unit = { _, _ -> },
  onUpdateSpacePermission: (FamilyMember, GovernanceSpace, SpacePermission) -> Unit = { _, _, _ -> },
  onUpdateSystemPrivilege: (FamilyMember, Boolean, Boolean) -> Unit = { _, _, _ -> },
  onUpdateMemberProfile: (FamilyMember, (com.example.familyos.model.MemberPermissionProfile) -> com.example.familyos.model.MemberPermissionProfile, String) -> Unit = { _, _, _ -> },
  onStartPreviewAsMember: (FamilyMember) -> Unit = {},
  onToggleCoAdmin: (FamilyMember, Boolean) -> Unit = { _, _ -> },
  onTransferOwnership: (FamilyMember) -> Unit = {},
  onToggleSpaceEnabled: (GovernanceSpace, Boolean) -> Unit = { _, _ -> },
  onUpdateQuietHours: (HouseholdQuietHoursConfig) -> Unit = {},
  onSaveHouseRule: (HouseholdRule) -> Unit = {},
  onDeleteHouseRule: (String) -> Unit = {},
  onToggleHouseRulePinned: (String) -> Unit = {},
  onClearAuditLogs: () -> Unit = {},
  onOpenBrandingStudio: () -> Unit = {},
  onOpenCleanSlateReset: () -> Unit = {},
  onOpenSyncCenter: () -> Unit = {},
  onSaveMember: (FamilyMember) -> Unit,
  onDeleteMember: (String) -> Unit,
  onShowBanner: (String) -> Unit = {},
  onBack: () -> Unit,
  relationshipPeople: List<RelationshipPerson> = emptyList(),
  upcomingRelationshipDates: List<UpcomingRelationshipDate> = emptyList(),
  giftBudgetPlan: GiftBudgetPlan? = null,
  currencySymbol: String = "$",
  onOpenCareComposer: (RelationshipPerson, CareChannel, UpcomingRelationshipDate?) -> Unit = { _, _, _ -> },
  onOpenGiftSheet: (RelationshipPerson) -> Unit = {},
  onOpenGiftPlanner: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  var selectedTab by rememberSaveable { mutableStateOf(AdminHouseholdTab.MEMBERS) }
  var selectedPermMemberId by remember(familyMembers) {
    mutableStateOf(
      familyMembers.firstOrNull { it.id != foundingCreatorMemberId }?.id
        ?: familyMembers.firstOrNull()?.id.orEmpty()
    )
  }
  var selectedPermSpaceGroup by remember { mutableStateOf<com.example.familyos.model.GovernanceSpaceGroup?>(null) }
  val selectedApprovalPresets = remember { mutableStateMapOf<String, HouseholdRolePreset>() }
  var auditSearchQuery by rememberSaveable { mutableStateOf("") }
  var auditSelectedCategory by rememberSaveable { mutableStateOf<AdminAuditCategory?>(null) }

  // Dialog states
  var editingMember by remember { mutableStateOf<FamilyMember?>(null) }
  var removingMember by remember { mutableStateOf<FamilyMember?>(null) }
  var showEditHouseholdDialog by remember { mutableStateOf(false) }
  var showRegenerateCodeConfirm by remember { mutableStateOf(false) }
  var showTransferOwnershipDialog by remember { mutableStateOf(false) }
  var showQuietHoursDialog by remember { mutableStateOf(false) }
  var editingHouseRule by remember { mutableStateOf<HouseholdRule?>(null) }
  var showAddHouseRuleDialog by remember { mutableStateOf(false) }
  var showClearAuditDialog by remember { mutableStateOf(false) }

  val transferCandidates = remember(familyMembers, foundingCreatorUid, foundingCreatorMemberId) {
    familyMembers.filter { member ->
      val isCreatorMember = (foundingCreatorUid.isNotBlank() && member.linkedUid == foundingCreatorUid) ||
        (foundingCreatorMemberId.isNotBlank() && member.id == foundingCreatorMemberId)
      !isCreatorMember && (foundingCreatorUid.isBlank() || member.linkedUid.isNotBlank())
    }
  }
  val activeSpacesCount = permissionsPolicy.effectiveEnabledSpaces().size
  val metrics = rememberResponsiveMetrics()

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      SanctuarySubScreenTopBar(
        title = "Household & Admin",
        subtitle = "${actorGovernance.roleBadgeLabel} • Command Center",
        onBack = onBack,
        backTestTag = "profiles_back_button"
      )
    }
  ) { innerPadding ->
    Box(
      modifier = modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter
    ) {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .then(responsiveScreenContainerModifier()),
        verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
        contentPadding = PaddingValues(top = metrics.verticalPadding, bottom = 36.dp)
      ) {
        // 1. Atmospheric Household Command Hero Banner
        item(key = "admin_command_hero") {
          AdminHouseholdHeroBanner(
            householdName = householdName,
            roleBadge = actorGovernance.roleBadgeLabel,
            invitesLocked = invitesLocked,
            isHouseholdCreator = isHouseholdCreator,
            memberCount = familyMembers.size,
            pendingCount = pendingJoinRequests.size,
            activeSpacesCount = activeSpacesCount,
            totalSpacesCount = GovernanceSpace.entries.size,
            auditCount = adminAuditLogs.size,
            onRenameHousehold = { showEditHouseholdDialog = true }
          )
        }

        // 2. Unified 4-Tab Segmented Switcher
        item(key = "admin_command_tabs") {
          AdminCommandTabBar(
            selectedTab = selectedTab,
            pendingCount = pendingJoinRequests.size,
            onSelectTab = { selectedTab = it }
          )
        }

        // 3. Active Tab Body
        when (selectedTab) {
          AdminHouseholdTab.MEMBERS -> {
            membersInvitesTabItems(
              familyMembers = familyMembers,
              householdName = householdName,
              householdInviteCode = householdInviteCode,
              invitesLocked = invitesLocked,
              isHouseholdCreator = isHouseholdCreator,
              actorGovernance = actorGovernance,
              permissionsPolicy = permissionsPolicy,
              foundingCreatorUid = foundingCreatorUid,
              foundingCreatorMemberId = foundingCreatorMemberId,
              pendingJoinRequests = pendingJoinRequests,
              selectedApprovalPresets = selectedApprovalPresets,
              relationshipPeople = relationshipPeople,
              upcomingRelationshipDates = upcomingRelationshipDates,
              giftBudgetPlan = giftBudgetPlan,
              currencySymbol = currencySymbol,
              onToggleInvitesLocked = onToggleInvitesLocked,
              onRequestRegenerateCode = { showRegenerateCodeConfirm = true },
              onApproveJoinRequest = onApproveJoinRequest,
              onDeclineJoinRequest = onDeclineJoinRequest,
              onEditMemberProfile = { editingMember = it },
              onInspectMemberPermissions = { member ->
                selectedPermMemberId = member.id
                selectedTab = AdminHouseholdTab.PERMISSIONS
              },
              onRequestRemoveMember = { removingMember = it },
              onShowBanner = onShowBanner,
              onOpenCareComposer = onOpenCareComposer,
              onOpenGiftSheet = onOpenGiftSheet
            )
          }

          AdminHouseholdTab.PERMISSIONS -> {
            permissionsRolesTabItems(
              familyMembers = familyMembers,
              selectedMemberId = selectedPermMemberId,
              onSelectMember = { selectedPermMemberId = it },
              selectedSpaceGroup = selectedPermSpaceGroup,
              onSelectSpaceGroup = { selectedPermSpaceGroup = it },
              actorGovernance = actorGovernance,
              permissionsPolicy = permissionsPolicy,
              foundingCreatorUid = foundingCreatorUid,
              foundingCreatorMemberId = foundingCreatorMemberId,
              transferCandidates = transferCandidates,
              onApplyRolePreset = onApplyRolePreset,
              onUpdateSpacePermission = onUpdateSpacePermission,
              onUpdateSystemPrivilege = onUpdateSystemPrivilege,
              onUpdateMemberProfile = onUpdateMemberProfile,
              onStartPreviewAsMember = onStartPreviewAsMember,
              onToggleCoAdmin = onToggleCoAdmin,
              onOpenTransferOwnership = { showTransferOwnershipDialog = true }
            )
          }

          AdminHouseholdTab.RULES_SPACES -> {
            rulesSpacesTabItems(
              actorGovernance = actorGovernance,
              permissionsPolicy = permissionsPolicy,
              onToggleSpaceEnabled = onToggleSpaceEnabled,
              onOpenQuietHoursEditor = { showQuietHoursDialog = true },
              onOpenAddRule = { showAddHouseRuleDialog = true },
              onEditRule = { editingHouseRule = it },
              onToggleRulePinned = onToggleHouseRulePinned,
              onDeleteRule = onDeleteHouseRule,
              onOpenBrandingStudio = onOpenBrandingStudio,
              onOpenCleanSlateReset = onOpenCleanSlateReset,
              onOpenSyncCenter = onOpenSyncCenter
            )
          }

          AdminHouseholdTab.AUDIT_LOG -> {
            auditOversightTabItems(
              auditLogs = adminAuditLogs,
              searchQuery = auditSearchQuery,
              onSearchQueryChange = { auditSearchQuery = it },
              selectedCategory = auditSelectedCategory,
              onSelectCategory = { auditSelectedCategory = it },
              canClearLogs = actorGovernance.canClearAuditLogs(),
              onRequestClearLogs = { showClearAuditDialog = true }
            )
          }
        }
      }
    }

    // Dialogs
    editingMember?.let { member ->
      EditDietaryProfileDialog(
        member = member,
        onDismiss = { editingMember = null },
        onConfirm = { updated ->
          onSaveMember(updated)
          editingMember = null
        }
      )
    }

    removingMember?.let { member ->
      ConfirmRemoveMemberDialog(
        member = member,
        onConfirm = {
          onDeleteMember(member.id)
          removingMember = null
        },
        onDismiss = { removingMember = null }
      )
    }

    if (showEditHouseholdDialog) {
      EditHouseholdNameDialog(
        currentHouseholdName = householdName,
        onDismiss = { showEditHouseholdDialog = false },
        onSave = { updatedName ->
          onUpdateHouseholdName(updatedName)
          showEditHouseholdDialog = false
        }
      )
    }

    if (showRegenerateCodeConfirm) {
      ConfirmRegenerateCodeDialog(
        currentCode = householdInviteCode,
        onConfirm = {
          showRegenerateCodeConfirm = false
          onRegenerateFamilyCode()
        },
        onDismiss = { showRegenerateCodeConfirm = false }
      )
    }

    if (showTransferOwnershipDialog) {
      TransferOwnershipDialog(
        candidates = transferCandidates,
        householdName = householdName,
        isTransferring = isTransferringOwnership,
        onConfirmTransfer = { target ->
          onTransferOwnership(target)
          showTransferOwnershipDialog = false
        },
        onDismiss = { showTransferOwnershipDialog = false }
      )
    }

    if (showQuietHoursDialog) {
      AdminQuietHoursEditorDialog(
        currentConfig = permissionsPolicy.quietHours,
        onDismiss = { showQuietHoursDialog = false },
        onSave = { updated ->
          onUpdateQuietHours(updated)
          showQuietHoursDialog = false
        }
      )
    }

    if (showAddHouseRuleDialog || editingHouseRule != null) {
      AdminHouseRuleEditorDialog(
        existingRule = editingHouseRule,
        onDismiss = {
          showAddHouseRuleDialog = false
          editingHouseRule = null
        },
        onSave = { rule ->
          onSaveHouseRule(rule)
          showAddHouseRuleDialog = false
          editingHouseRule = null
        }
      )
    }

    if (showClearAuditDialog) {
      ConfirmClearAuditLogsDialog(
        logCount = adminAuditLogs.size,
        onConfirm = {
          onClearAuditLogs()
          showClearAuditDialog = false
        },
        onDismiss = { showClearAuditDialog = false }
      )
    }
  }
}

@Composable
private fun AdminHouseholdHeroBanner(
  householdName: String,
  roleBadge: String,
  invitesLocked: Boolean,
  isHouseholdCreator: Boolean,
  memberCount: Int,
  pendingCount: Int,
  activeSpacesCount: Int,
  totalSpacesCount: Int,
  auditCount: Int,
  onRenameHousehold: () -> Unit
) {
  val heroDeep = moodHeroDeepSurface()
  val heroMid = moodHeroSurface()
  val heroSoft = moodHeroSoftSurface()
  val heroInk = moodHeroInk()
  val heroAccent = moodHeroAccent()

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("admin_command_hero_card"),
    shape = RoundedCornerShape(24.dp),
    color = heroMid,
    border = BorderStroke(1.dp, heroAccent.copy(alpha = 0.28f))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(Brush.linearGradient(listOf(heroDeep, heroMid)))
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(heroAccent.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Home,
              contentDescription = null,
              tint = heroAccent,
              modifier = Modifier.size(22.dp)
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Text(
                text = roleBadge.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                  color = heroAccent,
                  fontWeight = FontWeight.ExtraBold,
                  letterSpacing = 0.8.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              if (invitesLocked) {
                Icon(
                  imageVector = Icons.Default.Lock,
                  contentDescription = "Invites paused",
                  tint = heroAccent,
                  modifier = Modifier.size(13.dp)
                )
              }
            }
            Text(
              text = householdName,
              style = MaterialTheme.typography.titleLarge.copy(
                color = heroInk,
                fontWeight = FontWeight.Black
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        if (isHouseholdCreator) {
          IconButton(
            onClick = onRenameHousehold,
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(heroSoft.copy(alpha = 0.72f))
              .testTag("btn_profiles_edit_household_name")
          ) {
            Icon(
              imageVector = Icons.Default.Edit,
              contentDescription = "Rename Household",
              tint = heroInk,
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }

      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val useTwoRows = maxWidth < 380.dp
        if (useTwoRows) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              AdminHeroMetricPill("Members", memberCount.toString(), heroSoft, heroInk, heroAccent, Modifier.weight(1f))
              AdminHeroMetricPill("Pending", pendingCount.toString(), heroSoft, heroInk, heroAccent, Modifier.weight(1f))
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              AdminHeroMetricPill("Spaces", "$activeSpacesCount/$totalSpacesCount", heroSoft, heroInk, heroAccent, Modifier.weight(1f))
              AdminHeroMetricPill("Audit", auditCount.toString(), heroSoft, heroInk, heroAccent, Modifier.weight(1f))
            }
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            AdminHeroMetricPill("Members", memberCount.toString(), heroSoft, heroInk, heroAccent, Modifier.weight(1f))
            AdminHeroMetricPill("Pending", pendingCount.toString(), heroSoft, heroInk, heroAccent, Modifier.weight(1f))
            AdminHeroMetricPill("Spaces", "$activeSpacesCount/$totalSpacesCount", heroSoft, heroInk, heroAccent, Modifier.weight(1f))
            AdminHeroMetricPill("Audit", auditCount.toString(), heroSoft, heroInk, heroAccent, Modifier.weight(1f))
          }
        }
      }
    }
  }
}

@Composable
private fun AdminHeroMetricPill(
  label: String,
  value: String,
  surfaceColor: androidx.compose.ui.graphics.Color,
  inkColor: androidx.compose.ui.graphics.Color,
  accentColor: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier.heightIn(min = 58.dp),
    shape = RoundedCornerShape(14.dp),
    color = surfaceColor.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium.copy(
          color = inkColor,
          fontWeight = FontWeight.Black
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          color = inkColor.copy(alpha = 0.78f),
          fontWeight = FontWeight.SemiBold,
          fontSize = 11.sp
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun AdminCommandTabBar(
  selectedTab: AdminHouseholdTab,
  pendingCount: Int,
  onSelectTab: (AdminHouseholdTab) -> Unit
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      AdminHouseholdTab.entries.forEach { tab ->
        val isSelected = selectedTab == tab
        Surface(
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onSelectTab(tab) }
            .testTag(tab.testTag),
          shape = RoundedCornerShape(14.dp),
          color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0f)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
          ) {
            Box {
              Icon(
                imageVector = tab.icon,
                contentDescription = tab.shortLabel,
                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
              )
              if (tab == AdminHouseholdTab.MEMBERS && pendingCount > 0) {
                Box(
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
                )
              }
            }
            Text(
              text = tab.shortLabel,
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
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

/**
 * Edits allergies, dietary preferences, and dislikes for an already-approved member
 * without allowing manual renaming of their authenticated Google identity.
 */
@Composable
fun EditDietaryProfileDialog(
  member: FamilyMember,
  onDismiss: () -> Unit,
  onConfirm: (FamilyMember) -> Unit
) {
  var allergies by remember(member) { mutableStateOf(member.allergies.joinToString(", ")) }
  var preferences by remember(member) { mutableStateOf(member.dietaryRestrictions.joinToString(", ")) }
  var dislikes by remember(member) { mutableStateOf(member.dislikes.joinToString(", ")) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Dietary Profile • ${member.name}",
    subtitle = "Member identity is linked to their approved Google account.",
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Preferences",
        onCancel = onDismiss,
        onConfirm = {
          onConfirm(
            member.copy(
              allergies = allergies.split(",").map { it.trim() }.filter { it.isNotBlank() },
              dietaryRestrictions = preferences.split(",").map { it.trim() }.filter { it.isNotBlank() },
              dislikes = dislikes.split(",").map { it.trim() }.filter { it.isNotBlank() }
            )
          )
        },
        confirmTestTag = "btn_save_member_profile"
      )
    }
  ) {
    OutlinedTextField(
      value = allergies,
      onValueChange = { allergies = it },
      label = { Text("Allergies (comma separated, e.g. Peanuts, Dairy)") },
      modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
      value = preferences,
      onValueChange = { preferences = it },
      label = { Text("Dietary Preferences (e.g. High Protein, Low Salt)") },
      modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
      value = dislikes,
      onValueChange = { dislikes = it },
      label = { Text("Dislikes (comma separated)") },
      modifier = Modifier.fillMaxWidth()
    )
  }
}
