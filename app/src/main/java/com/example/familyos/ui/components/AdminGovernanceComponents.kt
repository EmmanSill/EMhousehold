package com.example.familyos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Visibility
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.GovernanceSpaceGroup
import com.example.familyos.model.HouseholdPermissionsPolicy
import com.example.familyos.model.HouseholdRolePreset
import com.example.familyos.model.MemberPermissionProfile
import com.example.familyos.model.RecordMutationScope
import com.example.familyos.model.ResettableSpace
import com.example.familyos.model.RolesVisibilityMode
import com.example.familyos.model.SpacePermission

internal fun spaceIcon(space: GovernanceSpace): ImageVector = when (space) {
  GovernanceSpace.KITCHEN -> Icons.Default.Kitchen
  GovernanceSpace.CHORES -> Icons.AutoMirrored.Filled.FactCheck
  GovernanceSpace.WARDROBE -> Icons.Default.Checkroom
  GovernanceSpace.BODY_CARE -> Icons.Default.Spa
  GovernanceSpace.WISHLISTS -> Icons.Default.AutoAwesome
  GovernanceSpace.LIBRARY_GROWTH -> Icons.AutoMirrored.Filled.MenuBook
  GovernanceSpace.FINANCE -> Icons.Default.AccountBalance
  GovernanceSpace.CALENDAR_NOTES -> Icons.Default.CalendarMonth
  GovernanceSpace.HOME_MAINTENANCE -> Icons.Default.Build
  GovernanceSpace.RELATIONSHIPS -> Icons.Default.Favorite
  GovernanceSpace.GOALS_PROJECTS -> Icons.Default.Flag
  GovernanceSpace.CHECKLISTS_ROUTINES -> Icons.Default.Checklist
}

@Composable
fun AdminPreviewModeBanner(
  actorGovernance: ActorGovernanceContext,
  onExitPreview: () -> Unit,
  modifier: Modifier = Modifier
) {
  if (!actorGovernance.isPreviewMode) return
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("admin_preview_mode_banner"),
    color = MaterialTheme.colorScheme.tertiaryContainer,
    tonalElevation = 4.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f))
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f)
      ) {
        Box(
          modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Visibility,
            contentDescription = "Previewing member permissions",
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.size(18.dp)
          )
        }
        Column {
          Text(
            text = "Previewing as ${actorGovernance.previewTargetName.ifBlank { actorGovernance.actorName }} (${actorGovernance.roleBadgeLabel})",
            style = MaterialTheme.typography.labelLarge.copy(
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.onTertiaryContainer
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "Testing exact visibility, edit & delete rules live",
            style = MaterialTheme.typography.labelSmall.copy(
              color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.82f)
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      FilledTonalButton(
        onClick = onExitPreview,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("btn_exit_admin_preview"),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
      ) {
        Text("Exit Preview", fontWeight = FontWeight.ExtraBold)
      }
    }
  }
}

@Composable
fun OwnershipLockBadge(
  createdByName: String,
  canEditOrDelete: Boolean,
  modifier: Modifier = Modifier,
  canEdit: Boolean = canEditOrDelete,
  canDelete: Boolean = canEditOrDelete
) {
  if (canEdit && canDelete) return
  val ownerLabel = createdByName.trim().ifBlank { "creator" }
  val lockText = when {
    !canEdit && !canDelete -> "By $ownerLabel • Locked"
    !canEdit -> "By $ownerLabel • Edit Locked"
    else -> "By $ownerLabel • Delete Locked"
  }
  Surface(
    modifier = modifier.testTag("ownership_lock_badge"),
    shape = RoundedCornerShape(999.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Icon(
        imageVector = Icons.Default.Lock,
        contentDescription = "Created by $ownerLabel, $lockText",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(12.dp)
      )
      Text(
        text = lockText,
        style = MaterialTheme.typography.labelSmall.copy(
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.SemiBold,
          fontSize = 10.sp
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
fun GovernanceActionBanner(
  message: String,
  modifier: Modifier = Modifier,
  isWarning: Boolean = false
) {
  val containerColor = if (isWarning) {
    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
  } else {
    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
  }
  val contentColor = if (isWarning) {
    MaterialTheme.colorScheme.onErrorContainer
  } else {
    MaterialTheme.colorScheme.onSecondaryContainer
  }
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("governance_action_banner"),
    shape = RoundedCornerShape(14.dp),
    color = containerColor,
    border = BorderStroke(
      1.dp,
      if (isWarning) MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
      else MaterialTheme.colorScheme.outlineVariant
    )
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Icon(
        imageVector = if (isWarning) Icons.Default.Lock else Icons.Default.Info,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(18.dp)
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodySmall.copy(
          color = contentColor,
          fontWeight = FontWeight.Medium
        ),
        modifier = Modifier.weight(1f)
      )
    }
  }
}

@Composable
fun SpaceAccessRestrictedNotice(
  spaceTitle: String,
  roleBadgeLabel: String,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .padding(24.dp)
      .testTag("space_access_restricted_notice"),
    contentAlignment = Alignment.Center
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Box(
          modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.VisibilityOff,
            contentDescription = "$spaceTitle hidden",
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(28.dp)
          )
        }
        Text(
          text = "$spaceTitle Is Restricted",
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
          )
        )
        Text(
          text = "Your active role ($roleBadgeLabel) currently does not have view access to $spaceTitle. Ask the Founding Creator or a Co-Admin to enable access in Family & Access Permissions.",
          style = MaterialTheme.typography.bodySmall.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 19.sp
          )
        )
      }
    }
  }
}

@Composable
fun SpaceMutationScopeSelector(
  label: String,
  selectedScope: RecordMutationScope,
  enabled: Boolean,
  isAdminOverridden: Boolean,
  onSelectScope: (RecordMutationScope) -> Unit,
  testTagPrefix: String,
  modifier: Modifier = Modifier
) {
  val effectiveScope = if (isAdminOverridden) RecordMutationScope.ANY else selectedScope
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      )
      Text(
        text = effectiveScope.description,
        style = MaterialTheme.typography.labelSmall.copy(
          fontSize = 10.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      RecordMutationScope.entries.forEach { scope ->
        val isSelected = effectiveScope == scope
        FilterChip(
          selected = isSelected,
          onClick = { onSelectScope(scope) },
          enabled = enabled,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("${testTagPrefix}_${scope.name.lowercase()}"),
          label = {
            Text(
              text = scope.shortLabel,
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          },
          leadingIcon = if (isSelected) {
            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
          } else null,
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
          )
        )
      }
    }
  }
}

@Composable
fun MergedFinanceAndCapabilitiesSection(
  selectedMember: FamilyMember,
  targetProfile: MemberPermissionProfile,
  isTargetFoundingCreator: Boolean,
  matrixEditable: Boolean,
  onUpdateSystemPrivilege: (FamilyMember, Boolean, Boolean) -> Unit,
  onUpdateMemberProfile: (FamilyMember, (MemberPermissionProfile) -> MemberPermissionProfile, String) -> Unit,
  testTagPrefix: String = "perm"
) {
  val fullAdminAuthority = isTargetFoundingCreator || targetProfile.isCoAdmin

  // 4. Merged Finance & Home Bank Access Controls
  Text(
    text = "4. Finance & Home Bank Access",
    style = MaterialTheme.typography.titleSmall.copy(
      color = MaterialTheme.colorScheme.primary,
      fontWeight = FontWeight.ExtraBold
    )
  )

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(
          imageVector = Icons.Default.Savings,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp)
        )
        Text(
          text = "Household Finance Visibility & Home Bank Rules",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
        )
      }

      PermissionSwitchRow(
        title = "Hide Household Bank Balances",
        subtitle = "Mask main account balances & net worth while allowing Home Bank jars",
        checked = if (fullAdminAuthority) false else targetProfile.hideHouseholdBankBalances,
        enabled = matrixEditable,
        testTag = "${testTagPrefix}_switch_hide_bank_balances",
        onCheckedChange = { next ->
          onUpdateMemberProfile(
            selectedMember,
            { it.copy(hideHouseholdBankBalances = next) },
            "Updated bank balance privacy for ${selectedMember.name}."
          )
        }
      )

      HorizontalDivider()

      PermissionSwitchRow(
        title = "View Budgets, Bills & Recurring",
        subtitle = "Allow seeing monthly bills, recurring subscriptions & budget categories",
        checked = fullAdminAuthority || targetProfile.canViewBudgetAndBills,
        enabled = matrixEditable,
        testTag = "${testTagPrefix}_switch_view_budget_bills",
        onCheckedChange = { next ->
          onUpdateMemberProfile(
            selectedMember,
            {
              it.copy(
                canViewBudgetAndBills = next,
                canEditBudgetAndBills = if (!next) false else it.canEditBudgetAndBills
              )
            },
            "Updated budget & bills visibility for ${selectedMember.name}."
          )
        }
      )

      PermissionSwitchRow(
        title = "Edit Budgets, Bills & Recurring",
        subtitle = "Add or update recurring bills, credit cards & budget allocations",
        checked = fullAdminAuthority || targetProfile.canEditBudgetAndBills,
        enabled = matrixEditable && (fullAdminAuthority || targetProfile.canViewBudgetAndBills),
        testTag = "${testTagPrefix}_switch_edit_budget_bills",
        onCheckedChange = { next ->
          onUpdateMemberProfile(
            selectedMember,
            {
              it.copy(
                canViewBudgetAndBills = if (next) true else it.canViewBudgetAndBills,
                canEditBudgetAndBills = next
              )
            },
            "Updated budget & bills edit permission for ${selectedMember.name}."
          )
        }
      )

      HorizontalDivider()

      PermissionSwitchRow(
        title = "View Accounts & Cash Flow",
        subtitle = "Inspect bank locations, cash flow ledger & foresight trends",
        checked = fullAdminAuthority || targetProfile.canViewAccountsAndCashFlow,
        enabled = matrixEditable,
        testTag = "${testTagPrefix}_switch_view_accounts_cashflow",
        onCheckedChange = { next ->
          onUpdateMemberProfile(
            selectedMember,
            {
              it.copy(
                canViewAccountsAndCashFlow = next,
                canEditAccountsAndCashFlow = if (!next) false else it.canEditAccountsAndCashFlow
              )
            },
            "Updated accounts & cash flow visibility for ${selectedMember.name}."
          )
        }
      )

      PermissionSwitchRow(
        title = "Edit Accounts & Cash Flow",
        subtitle = "Record account transactions, transfers & money location balances",
        checked = fullAdminAuthority || targetProfile.canEditAccountsAndCashFlow,
        enabled = matrixEditable && (fullAdminAuthority || targetProfile.canViewAccountsAndCashFlow),
        testTag = "${testTagPrefix}_switch_edit_accounts_cashflow",
        onCheckedChange = { next ->
          onUpdateMemberProfile(
            selectedMember,
            {
              it.copy(
                canViewAccountsAndCashFlow = if (next) true else it.canViewAccountsAndCashFlow,
                canEditAccountsAndCashFlow = next
              )
            },
            "Updated accounts & cash flow edit permission for ${selectedMember.name}."
          )
        }
      )

      HorizontalDivider()

      PermissionSwitchRow(
        title = "Lock Save & Give Jars (Home Bank)",
        subtitle = "Require adult approval before spending from Save or Give jars",
        checked = if (fullAdminAuthority) false else targetProfile.lockSaveAndGiveJars,
        enabled = matrixEditable,
        testTag = "${testTagPrefix}_switch_lock_save_give_jars",
        onCheckedChange = { next ->
          onUpdateMemberProfile(
            selectedMember,
            { it.copy(lockSaveAndGiveJars = next) },
            "Updated Home Bank Save/Give jar lock for ${selectedMember.name}."
          )
        }
      )

      PermissionSwitchRow(
        title = "Pause Automatic Allowance",
        subtitle = "Temporarily hold scheduled Home Bank allowance payouts",
        checked = if (fullAdminAuthority) false else targetProfile.allowancePaused,
        enabled = matrixEditable,
        testTag = "${testTagPrefix}_switch_pause_allowance",
        onCheckedChange = { next ->
          onUpdateMemberProfile(
            selectedMember,
            { it.copy(allowancePaused = next) },
            "Updated Home Bank allowance pause state for ${selectedMember.name}."
          )
        }
      )
    }
  }

  // 5. Special Household Capabilities
  Text(
    text = "5. Special Household Capabilities",
    style = MaterialTheme.typography.titleSmall.copy(
      color = MaterialTheme.colorScheme.primary,
      fontWeight = FontWeight.ExtraBold
    )
  )

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      PermissionSwitchRow(
        title = "Approve & Reject Chores",
        subtitle = "Review submitted chore completions & award points",
        checked = fullAdminAuthority || targetProfile.canApproveChores,
        enabled = matrixEditable,
        testTag = "switch_perm_approve_chores",
        onCheckedChange = { nextApprove ->
          onUpdateSystemPrivilege(selectedMember, nextApprove, targetProfile.canManageBudgetsAndSettings)
        }
      )

      HorizontalDivider()

      PermissionSwitchRow(
        title = "Approve Home Bank Transfer Requests",
        subtitle = "Approve or decline family member jar transfer & withdrawal requests",
        checked = fullAdminAuthority || targetProfile.canApproveHomeBankTransfers,
        enabled = matrixEditable,
        testTag = "${testTagPrefix}_switch_approve_homebank_transfers",
        onCheckedChange = { next ->
          onUpdateMemberProfile(
            selectedMember,
            { it.copy(canApproveHomeBankTransfers = next) },
            "Updated Home Bank transfer approval capability for ${selectedMember.name}."
          )
        }
      )

      HorizontalDivider()

      PermissionSwitchRow(
        title = "Manage Budgets & Household Rules",
        subtitle = "Edit food budget, chore defaults & measurement system",
        checked = fullAdminAuthority || targetProfile.canManageBudgetsAndSettings,
        enabled = matrixEditable,
        testTag = "switch_perm_manage_settings",
        onCheckedChange = { nextManage ->
          onUpdateSystemPrivilege(selectedMember, targetProfile.canApproveChores, nextManage)
        }
      )

      HorizontalDivider()

      PermissionSwitchRow(
        title = "Use FamilyOS AI Assistant & Foresight",
        subtitle = "Access Gemini AI chat, smart recipe extraction & finance foresight",
        checked = fullAdminAuthority || targetProfile.canUseAiAssistant,
        enabled = matrixEditable,
        testTag = "${testTagPrefix}_switch_use_ai_assistant",
        onCheckedChange = { next ->
          onUpdateMemberProfile(
            selectedMember,
            { it.copy(canUseAiAssistant = next) },
            "Updated AI Assistant access for ${selectedMember.name}."
          )
        }
      )

      HorizontalDivider()

      PermissionSwitchRow(
        title = "Export, Backup & Print Center",
        subtitle = "Generate PDF printouts, QR recipe cards & workspace data exports",
        checked = fullAdminAuthority || targetProfile.canExportAndPrint,
        enabled = matrixEditable,
        testTag = "${testTagPrefix}_switch_export_print",
        onCheckedChange = { next ->
          onUpdateMemberProfile(
            selectedMember,
            { it.copy(canExportAndPrint = next) },
            "Updated Print & Export access for ${selectedMember.name}."
          )
        }
      )

      HorizontalDivider()

      // Household Roles & Responsibilities Visibility + Parenting Hub Access
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Household Roles & Responsibilities Visibility",
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
        )
        Text(
          text = if (fullAdminAuthority) {
            "Admins always see and manage all household roles & responsibilities."
          } else {
            targetProfile.rolesVisibilityMode.description
          },
          style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
        val effectiveMode = if (fullAdminAuthority) RolesVisibilityMode.ALL_ROLES else targetProfile.rolesVisibilityMode
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          RolesVisibilityMode.entries.forEach { mode ->
            val selected = effectiveMode == mode
            FilterChip(
              selected = selected,
              enabled = matrixEditable && !fullAdminAuthority,
              onClick = {
                onUpdateMemberProfile(
                  selectedMember,
                  { it.copy(rolesVisibilityMode = mode) },
                  "Set Roles & Responsibilities visibility for ${selectedMember.name} to ${mode.shortLabel}."
                )
              },
              label = {
                Text(
                  text = mode.shortLabel,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                )
              },
              modifier = Modifier
                .weight(1f)
                .testTag("${testTagPrefix}_roles_vis_${mode.name.lowercase()}")
            )
          }
        }
      }

      HorizontalDivider()

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Child Training & Parenting Hub Access",
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
        )
        val overrideState = targetProfile.parentingHubAccessOverride
        val overrideLabel = when {
          fullAdminAuthority -> "Always Enabled (Admin)"
          overrideState == null -> "Auto (Unlocked by Husband, Wife, or Guardian role)"
          overrideState -> "Explicitly Granted by Admin"
          else -> "Explicitly Hidden by Admin"
        }
        Text(
          text = overrideLabel,
          style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          listOf(
            Triple(null, "Auto", "auto"),
            Triple(true, "Allow", "allow"),
            Triple(false, "Hide", "hide")
          ).forEach { (value, label, tagKey) ->
            FilterChip(
              selected = if (fullAdminAuthority) value == true else overrideState == value,
              enabled = matrixEditable && !fullAdminAuthority,
              onClick = {
                onUpdateMemberProfile(
                  selectedMember,
                  { it.copy(parentingHubAccessOverride = value) },
                  "Set Parenting Hub access for ${selectedMember.name} to $label."
                )
              },
              label = {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                )
              },
              modifier = Modifier
                .weight(1f)
                .testTag("${testTagPrefix}_parenting_access_$tagKey")
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PermissionSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  enabled: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
      Text(
        subtitle,
        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
      )
    }
    Spacer(modifier = Modifier.width(8.dp))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      enabled = enabled,
      modifier = Modifier.testTag(testTag)
    )
  }
}

@Composable
fun AdminPermissionsStudioDialog(
  actorGovernance: ActorGovernanceContext,
  permissionsPolicy: HouseholdPermissionsPolicy,
  familyMembers: List<FamilyMember>,
  foundingCreatorUid: String,
  foundingCreatorMemberId: String,
  initialSelectedMemberId: String? = null,
  onApplyRolePreset: (FamilyMember, HouseholdRolePreset) -> Unit,
  onUpdateSpacePermission: (FamilyMember, GovernanceSpace, SpacePermission) -> Unit,
  onUpdateSystemPrivilege: (FamilyMember, Boolean, Boolean) -> Unit,
  onToggleCoAdmin: (FamilyMember, Boolean) -> Unit,
  onUpdateMemberProfile: (FamilyMember, (MemberPermissionProfile) -> MemberPermissionProfile, String) -> Unit = { _, _, _ -> },
  onStartPreviewAsMember: (FamilyMember) -> Unit = {},
  onDismiss: () -> Unit
) {
  var selectedMemberId by remember(initialSelectedMemberId, familyMembers) {
    mutableStateOf(
      initialSelectedMemberId?.takeIf { id -> familyMembers.any { it.id == id } }
        ?: familyMembers.firstOrNull { it.id != foundingCreatorMemberId }?.id
        ?: familyMembers.firstOrNull()?.id.orEmpty()
    )
  }
  var selectedSpaceGroup by remember { mutableStateOf<GovernanceSpaceGroup?>(null) }

  val selectedMember = familyMembers.firstOrNull { it.id == selectedMemberId } ?: familyMembers.firstOrNull()
  val isTargetFoundingCreator = selectedMember != null && (
    (foundingCreatorUid.isNotBlank() && selectedMember.linkedUid == foundingCreatorUid) ||
      (foundingCreatorMemberId.isNotBlank() && selectedMember.id == foundingCreatorMemberId)
    )
  val targetProfile = remember(selectedMember, permissionsPolicy, isTargetFoundingCreator) {
    if (selectedMember == null) {
      null
    } else {
      permissionsPolicy.resolveProfile(
        member = selectedMember,
        memberUid = selectedMember.linkedUid,
        isFoundingCreator = isTargetFoundingCreator
      )
    }
  }

  val canManage = actorGovernance.canManageMemberPermissions()

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Permissions & Role Matrix",
    subtitle = "Configure all 12 spaces, Edit/Delete scopes, Finance & capabilities",
    headerTrailing = {
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.primaryContainer
      ) {
        Text(
          text = actorGovernance.roleBadgeLabel,
          style = MaterialTheme.typography.labelSmall.copy(
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.ExtraBold
          ),
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
      }
    },
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (selectedMember != null && (actorGovernance.isAdmin || actorGovernance.realActorIsAdmin)) {
          OutlinedButton(
            onClick = {
              onStartPreviewAsMember(selectedMember)
              onDismiss()
            },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_preview_as_member"),
            shape = RoundedCornerShape(12.dp)
          ) {
            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Preview as ${selectedMember.name}", fontWeight = FontWeight.Bold)
          }
        } else {
          Spacer(modifier = Modifier.width(1.dp))
        }
        Button(
          onClick = onDismiss,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_close_permissions_studio"),
          shape = RoundedCornerShape(12.dp)
        ) {
          Text("Done", fontWeight = FontWeight.Bold)
        }
      }
    }
  ) {
    if (!canManage) {
      GovernanceActionBanner(
        message = "Only the Founding Creator or a Co-Admin can edit household permissions.",
        isWarning = true
      )
    }

    if (familyMembers.isEmpty()) {
      GovernanceActionBanner(
        message = "Add at least one household member profile first in Family & Access to customize permissions."
      )
    } else {
      Text(
        text = "1. Select Household Member",
        style = MaterialTheme.typography.labelLarge.copy(
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.ExtraBold
        )
      )

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        items(familyMembers, key = { it.id }) { member ->
          val isCreatorMember = (foundingCreatorUid.isNotBlank() && member.linkedUid == foundingCreatorUid) ||
            (foundingCreatorMemberId.isNotBlank() && member.id == foundingCreatorMemberId)
          val profile = permissionsPolicy.resolveProfile(member, member.linkedUid, isCreatorMember)
          val badge = when {
            isCreatorMember -> "CREATOR"
            profile.isCoAdmin -> "CO-ADMIN"
            else -> profile.rolePreset.shortLabel.uppercase()
          }
          val isSelected = selectedMember?.id == member.id
          val fallbackColor = MaterialTheme.colorScheme.primary
          val avatarColor = remember(member.avatarColorHex) {
            runCatching { Color(android.graphics.Color.parseColor(member.avatarColorHex)) }
              .getOrDefault(fallbackColor)
          }
          Surface(
            modifier = Modifier
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(14.dp))
              .clickable { selectedMemberId = member.id }
              .testTag("perm_member_chip_${member.id}"),
            shape = RoundedCornerShape(14.dp),
            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(
              width = if (isSelected) 1.5.dp else 1.dp,
              color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            )
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Box(
                modifier = Modifier
                  .size(28.dp)
                  .clip(CircleShape)
                  .background(avatarColor),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = member.name.firstOrNull()?.uppercaseChar()?.toString() ?: "M",
                  style = MaterialTheme.typography.labelMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                  )
                )
              }
              Column {
                Text(
                  text = member.name,
                  style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = badge,
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCreatorMember || profile.isCoAdmin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                  )
                )
              }
            }
          }
        }
      }

      if (selectedMember != null && targetProfile != null) {
        // Co-Admin Promotion / Founding Creator Banner
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
              ) {
                Icon(
                  imageVector = if (isTargetFoundingCreator || targetProfile.isCoAdmin) Icons.Default.AdminPanelSettings else Icons.Default.Shield,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary
                )
                Column {
                  Text(
                    text = if (isTargetFoundingCreator) "Founding Creator (Permanent Admin)" else "Co-Admin Authority",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                  )
                  Text(
                    text = when {
                      isTargetFoundingCreator -> "Founding Creator always holds full Admin, reset & promotion powers."
                      targetProfile.isCoAdmin -> "Can manage member permissions, reset spaces & override edit locks."
                      actorGovernance.canPromoteCoAdmins() -> "Promote ${selectedMember.name} to share Admin powers across spaces."
                      else -> "Only the Founding Creator can promote or demote Co-Admins."
                    },
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                }
              }
              Switch(
                checked = isTargetFoundingCreator || targetProfile.isCoAdmin,
                onCheckedChange = { promote -> onToggleCoAdmin(selectedMember, promote) },
                enabled = actorGovernance.canPromoteCoAdmins() && !isTargetFoundingCreator,
                modifier = Modifier.testTag("switch_co_admin_${selectedMember.id}")
              )
            }

            if (selectedMember.linkedUid.isBlank() && !isTargetFoundingCreator) {
              Text(
                text = "Note: ${selectedMember.name} has not joined via a separate Google account yet. Space & preset rules will govern them immediately when selected on a shared device.",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  fontSize = 11.sp
                )
              )
            }
          }
        }

        // 2. Role Presets
        Text(
          text = "2. Quick Role Preset",
          style = MaterialTheme.typography.labelLarge.copy(
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.ExtraBold
          )
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          HouseholdRolePreset.entries.forEach { preset ->
            val isSelected = if (isTargetFoundingCreator) {
              preset == HouseholdRolePreset.CO_ADMIN
            } else {
              targetProfile.rolePreset == preset && (preset != HouseholdRolePreset.CO_ADMIN || targetProfile.isCoAdmin)
            }
            val presetEnabled = canManage && !isTargetFoundingCreator &&
              (preset != HouseholdRolePreset.CO_ADMIN || actorGovernance.canPromoteCoAdmins())
            FilterChip(
              selected = isSelected,
              onClick = {
                if (preset == HouseholdRolePreset.CO_ADMIN) {
                  onToggleCoAdmin(selectedMember, true)
                } else {
                  if (targetProfile.isCoAdmin && actorGovernance.canPromoteCoAdmins()) {
                    onToggleCoAdmin(selectedMember, false)
                  }
                  onApplyRolePreset(selectedMember, preset)
                }
              },
              enabled = presetEnabled,
              label = { Text(preset.shortLabel, fontWeight = FontWeight.Bold) },
              leadingIcon = if (isSelected) {
                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
              } else null,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("preset_chip_${preset.name.lowercase()}")
            )
          }
        }

        Text(
          text = if (isTargetFoundingCreator) {
            "Founding Creator holds unrestricted access across all ${GovernanceSpace.entries.size} spaces."
          } else {
            targetProfile.rolePreset.description
          },
          style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )

        HorizontalDivider()

        // 3. Per-Space Matrix (All 12 Spaces + Edit/Delete scopes)
        Text(
          text = "3. 12-Space Visibility, Edit & Delete Matrix",
          style = MaterialTheme.typography.labelLarge.copy(
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.ExtraBold
          )
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          FilterChip(
            selected = selectedSpaceGroup == null,
            onClick = { selectedSpaceGroup = null },
            label = { Text("All (${GovernanceSpace.entries.size})", fontWeight = FontWeight.Bold) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("perm_space_group_all")
          )
          GovernanceSpaceGroup.entries.forEach { group ->
            FilterChip(
              selected = selectedSpaceGroup == group,
              onClick = { selectedSpaceGroup = group },
              label = { Text(group.shortLabel, fontWeight = FontWeight.Bold) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("perm_space_group_${group.name.lowercase()}")
            )
          }
        }

        val matrixEditable = canManage && !isTargetFoundingCreator && !targetProfile.isCoAdmin
        val fullAdminAuthority = isTargetFoundingCreator || targetProfile.isCoAdmin
        if (!matrixEditable && fullAdminAuthority) {
          GovernanceActionBanner(
            message = "Admins & Co-Admins automatically have full View, Add, Check-Off, Edit Any & Delete Any access across all ${GovernanceSpace.entries.size} spaces."
          )
        }

        val visibleSpaces = remember(selectedSpaceGroup) {
          GovernanceSpace.entries.filter { selectedSpaceGroup == null || it.group == selectedSpaceGroup }
        }

        visibleSpaces.forEach { space ->
          val currentPerm = targetProfile.forSpace(space)
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = spaceIcon(space),
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = space.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                  )
                  Text(
                    text = space.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      fontSize = 11.sp
                    )
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                SpaceToggleChip(
                  label = "View",
                  selected = if (fullAdminAuthority) true else currentPerm.canView,
                  enabled = matrixEditable,
                  onClick = {
                    val nextView = !currentPerm.canView
                    onUpdateSpacePermission(
                      selectedMember,
                      space,
                      if (!nextView) {
                        SpacePermission(
                          canView = false,
                          canCreate = false,
                          canCheckOff = false,
                          editScope = RecordMutationScope.NONE,
                          deleteScope = RecordMutationScope.NONE
                        )
                      } else {
                        currentPerm.copy(canView = true)
                      }
                    )
                  },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("perm_${space.name.lowercase()}_view")
                )
                SpaceToggleChip(
                  label = "Add",
                  selected = if (fullAdminAuthority) true else currentPerm.canCreate,
                  enabled = matrixEditable,
                  onClick = {
                    val nextCreate = !currentPerm.canCreate
                    onUpdateSpacePermission(
                      selectedMember,
                      space,
                      currentPerm.copy(
                        canView = if (nextCreate) true else currentPerm.canView,
                        canCreate = nextCreate
                      )
                    )
                  },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("perm_${space.name.lowercase()}_create")
                )
                SpaceToggleChip(
                  label = "Check Off",
                  selected = if (fullAdminAuthority) true else currentPerm.canCheckOff,
                  enabled = matrixEditable,
                  onClick = {
                    val nextCheck = !currentPerm.canCheckOff
                    onUpdateSpacePermission(
                      selectedMember,
                      space,
                      currentPerm.copy(
                        canView = if (nextCheck) true else currentPerm.canView,
                        canCheckOff = nextCheck
                      )
                    )
                  },
                  modifier = Modifier
                    .weight(1f)
                    .testTag("perm_${space.name.lowercase()}_checkoff")
                )
              }

              SpaceMutationScopeSelector(
                label = "Edit Records",
                selectedScope = currentPerm.editScope,
                enabled = matrixEditable && (fullAdminAuthority || currentPerm.canView),
                isAdminOverridden = fullAdminAuthority,
                onSelectScope = { scope ->
                  onUpdateSpacePermission(
                    selectedMember,
                    space,
                    currentPerm.copy(
                      canView = if (scope != RecordMutationScope.NONE) true else currentPerm.canView,
                      editScope = scope
                    )
                  )
                },
                testTagPrefix = "perm_${space.name.lowercase()}_edit"
              )

              SpaceMutationScopeSelector(
                label = "Delete Records",
                selectedScope = currentPerm.deleteScope,
                enabled = matrixEditable && (fullAdminAuthority || currentPerm.canView),
                isAdminOverridden = fullAdminAuthority,
                onSelectScope = { scope ->
                  onUpdateSpacePermission(
                    selectedMember,
                    space,
                    currentPerm.copy(
                      canView = if (scope != RecordMutationScope.NONE) true else currentPerm.canView,
                      deleteScope = scope
                    )
                  )
                },
                testTagPrefix = "perm_${space.name.lowercase()}_delete"
              )
            }
          }
        }

        MergedFinanceAndCapabilitiesSection(
          selectedMember = selectedMember,
          targetProfile = targetProfile,
          isTargetFoundingCreator = isTargetFoundingCreator,
          matrixEditable = matrixEditable,
          onUpdateSystemPrivilege = onUpdateSystemPrivilege,
          onUpdateMemberProfile = onUpdateMemberProfile,
          testTagPrefix = "perm"
        )

        GovernanceActionBanner(
          message = "Restricted spaces (View = Off) are automatically hidden from the sidebar, dashboard & bottom switcher for that member. Use 'Preview as ${selectedMember.name}' to test live."
        )
      }
    }
  }
}

@Composable
private fun SpaceToggleChip(
  label: String,
  selected: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.heightIn(min = 48.dp),
    label = {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    },
    leadingIcon = if (selected) {
      { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
    } else null,
    colors = FilterChipDefaults.filterChipColors(
      selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
      selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )
  )
}

@Composable
fun AdminResetDataDialog(
  actorGovernance: ActorGovernanceContext,
  onConfirmReset: (Set<ResettableSpace>, Boolean) -> Unit,
  onDismiss: () -> Unit
) {
  var selectedSpaces by remember { mutableStateOf(ResettableSpace.entries.toSet()) }
  var resetSettingsAndRules by remember { mutableStateOf(false) }
  var isConfirmStep by remember { mutableStateOf(false) }

  val canReset = actorGovernance.canResetData()
  val allSelected = selectedSpaces.size == ResettableSpace.entries.size

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Admin Clean-Slate Reset",
    subtitle = "Wipe all ${ResettableSpace.entries.size} spaces or selectively reset specific spaces",
    headerTrailing = {
      Icon(
        imageVector = Icons.Default.DeleteSweep,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error
      )
    },
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (isConfirmStep) {
          OutlinedButton(
            onClick = { isConfirmStep = false },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_reset_dialog_back"),
            shape = RoundedCornerShape(12.dp)
          ) {
            Text("Back", fontWeight = FontWeight.Bold)
          }
          Button(
            onClick = {
              onConfirmReset(selectedSpaces, resetSettingsAndRules)
              onDismiss()
            },
            enabled = canReset && selectedSpaces.isNotEmpty(),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_confirm_clean_slate_reset"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError
            )
          ) {
            Text("Confirm Reset", fontWeight = FontWeight.ExtraBold)
          }
        } else {
          TextButton(
            onClick = onDismiss,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_cancel_clean_slate_reset")
          ) {
            Text("Cancel", fontWeight = FontWeight.Bold)
          }
          Spacer(modifier = Modifier.weight(1f))
          Button(
            onClick = { isConfirmStep = true },
            enabled = canReset && selectedSpaces.isNotEmpty(),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_continue_clean_slate_reset"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError
            ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
          ) {
            Text("Continue (${selectedSpaces.size})", fontWeight = FontWeight.ExtraBold)
          }
        }
      }
    }
  ) {
    if (!canReset) {
      GovernanceActionBanner(
        message = "Only the Founding Creator or a Co-Admin can reset household data.",
        isWarning = true
      )
    }

    if (!isConfirmStep) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(
          selected = allSelected,
          onClick = { selectedSpaces = ResettableSpace.entries.toSet() },
          label = { Text("All ${ResettableSpace.entries.size} Spaces", fontWeight = FontWeight.Bold) },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("chip_reset_all_spaces")
        )
        FilterChip(
          selected = !allSelected,
          onClick = {
            if (allSelected) {
              selectedSpaces = setOf(ResettableSpace.KITCHEN)
            }
          },
          label = { Text("Choose Specific", fontWeight = FontWeight.Bold) },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("chip_reset_specific_spaces")
        )
      }

      ResettableSpace.entries.forEach { space ->
        val checked = space in selectedSpaces
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = canReset) {
              selectedSpaces = if (checked) selectedSpaces - space else selectedSpaces + space
            }
            .testTag("reset_space_${space.name.lowercase()}"),
          shape = RoundedCornerShape(14.dp),
          color = if (checked) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
          border = BorderStroke(
            1.dp,
            if (checked) MaterialTheme.colorScheme.error.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
          )
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Checkbox(
              checked = checked,
              onCheckedChange = { isChecked ->
                selectedSpaces = if (isChecked) selectedSpaces + space else selectedSpaces - space
              },
              enabled = canReset
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = space.displayName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
              )
              Text(
                text = space.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            }
          }
        }
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Also reset shared rules, budgets & reminder defaults",
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
              text = "Keeps your eye-comfort mood theme, light/dark mode & design edition.",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
          Switch(
            checked = resetSettingsAndRules,
            onCheckedChange = { resetSettingsAndRules = it },
            enabled = canReset,
            modifier = Modifier.testTag("switch_reset_shared_rules")
          )
        }
      }

      GovernanceActionBanner(
        message = "Clean-slate guarantee: Member roster, family invite code, and your personal theme stay intact. Sample starter data will NOT return."
      )
    } else {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Warning,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
              text = "Final Confirmation Required",
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onErrorContainer
              )
            )
          }
          Text(
            text = "This will permanently erase all local and synced cloud records for:",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onErrorContainer)
          )
          selectedSpaces.forEach { space ->
            Text(
              text = "• ${space.displayName}: ${space.subtitle}",
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer
              )
            )
          }
          if (resetSettingsAndRules) {
            Text(
              text = "• Shared household budgets, meal rules & reminder defaults",
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer
              )
            )
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Member roster, invite code, and eye-comfort mood theme will remain untouched.",
            style = MaterialTheme.typography.labelSmall.copy(
              color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
            )
          )
        }
      }
    }
  }
}
