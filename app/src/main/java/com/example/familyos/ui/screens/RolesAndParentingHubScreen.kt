package com.example.familyos.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.AssignedHouseholdRole
import com.example.familyos.model.ChildTrainingMilestone
import com.example.familyos.model.DisciplinePlaybookEntry
import com.example.familyos.model.FamilyCoreValue
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdPermissionsPolicy
import com.example.familyos.model.HouseholdResponsibilityItem
import com.example.familyos.model.HouseholdRoleTitle
import com.example.familyos.model.MemberHouseholdRoleCharter
import com.example.familyos.model.MemberPermissionProfile
import com.example.familyos.model.PreBirthBudgetItem
import com.example.familyos.model.PreBirthChecklistItem
import com.example.familyos.model.RolesAndParentingSnapshot
import com.example.familyos.model.RolesAndParentingSummary
import com.example.familyos.model.RolesParentingPrintSheetType
import com.example.familyos.model.RolesVisibilityMode
import com.example.familyos.ui.components.AdaptiveSplitPaneLayout
import com.example.familyos.ui.components.AdminRolesVisibilityDialog
import com.example.familyos.ui.components.AssignHouseholdRoleDialog
import com.example.familyos.ui.components.CalmDisciplineSection
import com.example.familyos.ui.components.CoreValueEditorDialog
import com.example.familyos.ui.components.CoreValuesSection
import com.example.familyos.ui.components.DisciplineEntryEditorDialog
import com.example.familyos.ui.components.MemberRoleCharterCard
import com.example.familyos.ui.components.MissionEditorDialog
import com.example.familyos.ui.components.ParentingJourneyHeaderDialog
import com.example.familyos.ui.components.PreBirthBudgetEditorDialog
import com.example.familyos.ui.components.PreBirthBudgetSection
import com.example.familyos.ui.components.PreBirthChecklistEditorDialog
import com.example.familyos.ui.components.PreBirthChecklistSection
import com.example.familyos.ui.components.ResponsibilityEditorDialog
import com.example.familyos.ui.components.RolesParentingPrintStudioDialog
import com.example.familyos.ui.components.TrainingMilestoneEditorDialog
import com.example.familyos.ui.components.TrainingMilestonesSection
import com.example.familyos.ui.components.desktopHoverSurface

private enum class RolesHubPrimaryTab(val label: String) {
  ROLES_CHARTER("Roles & Duties"),
  PARENTING_PREP("Parenting Prep")
}

private enum class ParentingModuleTab(val label: String) {
  PRE_BIRTH_CHECKLIST("Pre-Birth Checklist"),
  BABY_BUDGET("Baby Budget"),
  CORE_VALUES("Core Values"),
  CALM_DISCIPLINE("Discipline"),
  AGE_MILESTONES("Age Milestones")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RolesAndParentingHubScreen(
  householdName: String,
  snapshot: RolesAndParentingSnapshot,
  summary: RolesAndParentingSummary,
  familyMembers: List<FamilyMember>,
  activeMember: FamilyMember?,
  governance: ActorGovernanceContext,
  permissionsPolicy: HouseholdPermissionsPolicy,
  foundingCreatorUid: String,
  coAdminUids: Set<String>,
  onBack: () -> Unit,
  onUpdateMemberProfile: (FamilyMember, (MemberPermissionProfile) -> MemberPermissionProfile, String) -> Unit,
  onUpdateMemberMission: (String, String) -> Unit,
  onAddRoleToMember: (FamilyMember, HouseholdRoleTitle, String, String, Boolean) -> Unit,
  onDeleteRoleFromMember: (String, String) -> Unit,
  onSaveResponsibility: (String, String, HouseholdResponsibilityItem) -> Unit,
  onDeleteResponsibility: (String, String, String) -> Unit,
  onUpdateParentingJourneyHeader: (String, String) -> Unit,
  onTogglePreBirthChecklistItem: (String) -> Unit,
  onSavePreBirthChecklistItem: (PreBirthChecklistItem) -> Unit,
  onDeletePreBirthChecklistItem: (String) -> Unit,
  onSyncPreBirthChecklistToHub: () -> Unit,
  onSavePreBirthBudgetItem: (PreBirthBudgetItem) -> Unit,
  onQuickSaveBudget: (String, Long) -> Unit,
  onToggleBudgetPurchased: (String) -> Unit,
  onDeletePreBirthBudgetItem: (String) -> Unit,
  onSyncPreBirthBudgetToFinance: () -> Unit,
  onSaveCoreValue: (FamilyCoreValue) -> Unit,
  onDeleteCoreValue: (String) -> Unit,
  onSaveDisciplineEntry: (DisciplinePlaybookEntry) -> Unit,
  onToggleDisciplineAligned: (String) -> Unit,
  onDeleteDisciplineEntry: (String) -> Unit,
  onToggleMilestoneMastered: (String) -> Unit,
  onSaveTrainingMilestone: (ChildTrainingMilestone) -> Unit,
  onDeleteTrainingMilestone: (String) -> Unit,
  onOpenChecklistsHub: () -> Unit,
  onOpenFinanceHub: () -> Unit,
  onStatusBanner: (String) -> Unit
) {
  BackHandler { onBack() }

  val currentMemberId = activeMember?.id ?: governance.actorMemberId
  val currentCharter = remember(snapshot.charters, currentMemberId) {
    snapshot.charters.firstOrNull { it.memberId == currentMemberId }
  }
  val hasParentingRoleTitle = currentCharter?.hasParentingTitle == true

  val isAdmin = governance.canManageHouseholdRoles()
  val rolesVisibilityMode = governance.effectiveRolesVisibility()
  val canViewRoles = governance.canViewRolesCharter()
  val canViewAllRoles = governance.canViewOtherMembersRoles()
  val canAccessParenting = governance.canAccessParentingSystem(hasParentingRoleTitle)

  val visibleCharters = remember(snapshot.charters, canViewRoles, canViewAllRoles, currentMemberId) {
    when {
      !canViewRoles -> emptyList()
      canViewAllRoles -> snapshot.charters
      else -> snapshot.charters.filter { it.memberId == currentMemberId }
    }
  }

  var activePrimaryTab by rememberSaveable(canViewRoles, canAccessParenting) {
    mutableStateOf(
      if (!canViewRoles && canAccessParenting) RolesHubPrimaryTab.PARENTING_PREP
      else RolesHubPrimaryTab.ROLES_CHARTER
    )
  }
  var activeParentingTab by rememberSaveable { mutableStateOf(ParentingModuleTab.PRE_BIRTH_CHECKLIST) }

  // Modal state
  var showVisibilityDialog by remember { mutableStateOf(false) }
  var showPrintStudio by remember { mutableStateOf(false) }
  var assignRoleForMember by remember { mutableStateOf<FamilyMember?>(null) }
  var editMissionCharter by remember { mutableStateOf<MemberHouseholdRoleCharter?>(null) }
  var editRespTarget by remember { mutableStateOf<Triple<String, AssignedHouseholdRole, HouseholdResponsibilityItem?>?>(null) }
  var showJourneyHeaderDialog by remember { mutableStateOf(false) }
  var showChecklistEditor by remember { mutableStateOf(false) }
  var editingChecklistItem by remember { mutableStateOf<PreBirthChecklistItem?>(null) }
  var showBudgetEditor by remember { mutableStateOf(false) }
  var editingBudgetItem by remember { mutableStateOf<PreBirthBudgetItem?>(null) }
  var showValueEditor by remember { mutableStateOf(false) }
  var editingValue by remember { mutableStateOf<FamilyCoreValue?>(null) }
  var showDisciplineEditor by remember { mutableStateOf(false) }
  var editingDiscipline by remember { mutableStateOf<DisciplinePlaybookEntry?>(null) }
  var showMilestoneEditor by remember { mutableStateOf(false) }
  var editingMilestone by remember { mutableStateOf<ChildTrainingMilestone?>(null) }

  Scaffold(
    topBar = {
      TopAppBar(
        windowInsets = WindowInsets.statusBars.union(WindowInsets.captionBar),
        title = {
          Column {
            Text(
              text = "Roles & Parenting",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = householdName.ifBlank { "FamilyOS Home" },
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("btn_roles_parenting_back")
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (isAdmin) {
            IconButton(
              onClick = { showVisibilityDialog = true },
              modifier = Modifier.testTag("btn_open_admin_roles_visibility")
            ) {
              Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin visibility controls")
            }
          }
          if (canViewRoles || canAccessParenting) {
            IconButton(
              onClick = { showPrintStudio = true },
              modifier = Modifier.testTag("btn_open_roles_parenting_print")
            ) {
              Icon(Icons.Default.Print, contentDescription = "Print sheets")
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface
        )
      )
    }
  ) { innerPadding ->
    val parentingModuleBody: @Composable () -> Unit = {
      when (activeParentingTab) {
        ParentingModuleTab.PRE_BIRTH_CHECKLIST -> PreBirthChecklistSection(
          items = snapshot.preBirthChecklist,
          summary = summary,
          expectedDueDateLabel = snapshot.expectedDueDateLabel,
          lastChecklistSyncMillis = snapshot.lastChecklistSyncMillis,
          onToggleItem = onTogglePreBirthChecklistItem,
          onAddItem = {
            editingChecklistItem = null
            showChecklistEditor = true
          },
          onEditItem = {
            editingChecklistItem = it
            showChecklistEditor = true
          },
          onDeleteItem = onDeletePreBirthChecklistItem,
          onEditJourneyHeader = { showJourneyHeaderDialog = true },
          onSyncToChecklistsHub = onSyncPreBirthChecklistToHub,
          onOpenChecklistsHub = onOpenChecklistsHub
        )

        ParentingModuleTab.BABY_BUDGET -> PreBirthBudgetSection(
          items = snapshot.preBirthBudget,
          summary = summary,
          lastFinanceSyncMillis = snapshot.lastFinanceSyncMillis,
          onAddBudgetItem = {
            editingBudgetItem = null
            showBudgetEditor = true
          },
          onEditBudgetItem = {
            editingBudgetItem = it
            showBudgetEditor = true
          },
          onDeleteBudgetItem = onDeletePreBirthBudgetItem,
          onQuickSave = onQuickSaveBudget,
          onTogglePurchased = onToggleBudgetPurchased,
          onSyncToFinance = onSyncPreBirthBudgetToFinance,
          onOpenFinanceHub = onOpenFinanceHub
        )

        ParentingModuleTab.CORE_VALUES -> CoreValuesSection(
          values = snapshot.coreValues,
          onAddValue = {
            editingValue = null
            showValueEditor = true
          },
          onEditValue = {
            editingValue = it
            showValueEditor = true
          },
          onDeleteValue = onDeleteCoreValue
        )

        ParentingModuleTab.CALM_DISCIPLINE -> CalmDisciplineSection(
          entries = snapshot.disciplinePlaybook,
          onAddEntry = {
            editingDiscipline = null
            showDisciplineEditor = true
          },
          onEditEntry = {
            editingDiscipline = it
            showDisciplineEditor = true
          },
          onDeleteEntry = onDeleteDisciplineEntry,
          onToggleAligned = onToggleDisciplineAligned
        )

        ParentingModuleTab.AGE_MILESTONES -> TrainingMilestonesSection(
          milestones = snapshot.trainingMilestones,
          onToggleMastered = onToggleMilestoneMastered,
          onAddMilestone = {
            editingMilestone = null
            showMilestoneEditor = true
          },
          onEditMilestone = {
            editingMilestone = it
            showMilestoneEditor = true
          },
          onDeleteMilestone = onDeleteTrainingMilestone
        )
      }
    }

    AdaptiveSplitPaneLayout(
      masterWeight = 0.38f,
      detailWeight = 0.62f,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      masterPane = {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          item(key = "desktop_roles_hero") {
            RolesAndParentingHeroCard(
              summary = summary,
              rolesVisibilityMode = rolesVisibilityMode,
              isAdmin = isAdmin,
              canAccessParenting = canAccessParenting,
              onOpenVisibilityControls = { showVisibilityDialog = true },
              onOpenPrintStudio = { showPrintStudio = true }
            )
          }
          item(key = "desktop_primary_nav") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "WORKSPACES",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.ExtraBold
                )
              )
              RolesHubPrimaryTab.entries.forEach { tab ->
                val selected = activePrimaryTab == tab
                Surface(
                  modifier = Modifier
                    .fillMaxWidth()
                    .desktopHoverSurface(
                      shape = RoundedCornerShape(12.dp),
                      onClick = { activePrimaryTab = tab }
                    )
                    .testTag("desktop_tab_primary_${tab.name.lowercase()}"),
                  shape = RoundedCornerShape(12.dp),
                  color = if (selected) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                  border = BorderStroke(
                    1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                  )
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    Icon(
                      imageVector = if (tab == RolesHubPrimaryTab.ROLES_CHARTER) Icons.Default.Badge else Icons.Default.FamilyRestroom,
                      contentDescription = null,
                      tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp)
                    )
                    Text(
                      text = tab.label,
                      style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                      )
                    )
                  }
                }
              }
            }
          }
          if (activePrimaryTab == RolesHubPrimaryTab.PARENTING_PREP && canAccessParenting) {
            item(key = "desktop_parenting_modules") {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = "CHILD PREPAREDNESS MODULES",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                  )
                )
                ParentingModuleTab.entries.forEach { mod ->
                  val selected = activeParentingTab == mod
                  Surface(
                    modifier = Modifier
                      .fillMaxWidth()
                      .desktopHoverSurface(
                        shape = RoundedCornerShape(10.dp),
                        onClick = { activeParentingTab = mod }
                      )
                      .testTag("desktop_tab_parenting_${mod.name.lowercase()}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                  ) {
                    Text(
                      text = mod.label,
                      style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                      ),
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                  }
                }
              }
            }
          }
        }
      },
      detailPane = {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 28.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          if (activePrimaryTab == RolesHubPrimaryTab.ROLES_CHARTER) {
            if (!canViewRoles) {
              item(key = "desktop_roles_hidden_gate") {
                RestrictedPrivacyCard(
                  title = "Household Roles Charter is Hidden",
                  body = "An Admin has set your Household Roles & Responsibilities visibility to Hidden. Ask a Household Admin if you need access to view your role charter."
                )
              }
            } else if (visibleCharters.isEmpty()) {
              item(key = "desktop_roles_empty") {
                Card(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(16.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                  Text(
                    text = "Add family members in Household Settings to begin assigning roles and responsibilities.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                  )
                }
              }
            } else {
              items(visibleCharters, key = { "desktop_${it.memberId}" }) { charter ->
                val member = familyMembers.firstOrNull { it.id == charter.memberId }
                val memberUid = member?.linkedUid.orEmpty()
                val isFounder = foundingCreatorUid.isNotBlank() && memberUid == foundingCreatorUid
                val isCoAdm = memberUid.isNotBlank() && memberUid in coAdminUids
                val visBadge = if (isAdmin && member != null) {
                  val prof = permissionsPolicy.resolveProfile(
                    member = member,
                    memberUid = memberUid,
                    isFoundingCreator = isFounder
                  )
                  if (isFounder || isCoAdm || prof.isCoAdmin) "All (Admin)" else prof.rolesVisibilityMode.shortLabel
                } else null

                MemberRoleCharterCard(
                  charter = charter,
                  member = member,
                  isAdmin = isAdmin,
                  isCurrentMember = charter.memberId == currentMemberId,
                  visibilityBadgeLabel = visBadge,
                  onEditMission = { editMissionCharter = charter },
                  onAddRole = {
                    val target = member ?: FamilyMember(
                      id = charter.memberId,
                      name = charter.memberName,
                      role = "Member",
                      avatarColorHex = charter.avatarColorHex
                    )
                    assignRoleForMember = target
                  },
                  onDeleteRole = { role -> onDeleteRoleFromMember(charter.memberId, role.id) },
                  onAddResponsibility = { role -> editRespTarget = Triple(charter.memberId, role, null) },
                  onEditResponsibility = { role, duty -> editRespTarget = Triple(charter.memberId, role, duty) },
                  onDeleteResponsibility = { role, duty -> onDeleteResponsibility(charter.memberId, role.id, duty.id) }
                )
              }
            }
          } else {
            if (!canAccessParenting) {
              item(key = "desktop_parenting_locked") {
                RestrictedPrivacyCard(
                  title = "Reserved for Husband, Wife & Guardian Parenting Roles",
                  body = "The Child Training & Development Preparedness System unlocks automatically for household members assigned the Husband, Wife, or Guardian role—or when explicitly allowed by a Household Admin."
                )
              }
            } else {
              item(key = "desktop_parenting_body_${activeParentingTab.name}") {
                parentingModuleBody()
              }
            }
          }
        }
      },
      singlePaneContent = {
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.TopCenter
        ) {
          LazyColumn(
            modifier = Modifier
              .fillMaxSize()
              .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            item(key = "hero") {
              RolesAndParentingHeroCard(
                summary = summary,
                rolesVisibilityMode = rolesVisibilityMode,
                isAdmin = isAdmin,
                canAccessParenting = canAccessParenting,
                onOpenVisibilityControls = { showVisibilityDialog = true },
                onOpenPrintStudio = { showPrintStudio = true }
              )
            }

            item(key = "primary_tabs") {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                RolesHubPrimaryTab.entries.forEach { tab ->
                  val selected = activePrimaryTab == tab
                  FilterChip(
                    selected = selected,
                    onClick = { activePrimaryTab = tab },
                    leadingIcon = {
                      Icon(
                        imageVector = if (tab == RolesHubPrimaryTab.ROLES_CHARTER) {
                          Icons.Default.Badge
                        } else {
                          Icons.Default.FamilyRestroom
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                      )
                    },
                    label = {
                      Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                      )
                    },
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 48.dp)
                      .testTag("tab_primary_${tab.name.lowercase()}")
                  )
                }
              }
            }

            if (activePrimaryTab == RolesHubPrimaryTab.ROLES_CHARTER) {
              if (!canViewRoles) {
                item(key = "roles_hidden_gate") {
                  RestrictedPrivacyCard(
                    title = "Household Roles Charter is Hidden",
                    body = "An Admin has set your Household Roles & Responsibilities visibility to Hidden. Ask a Household Admin if you need access to view your role charter."
                  )
                }
              } else {
                item(key = "roles_scope_banner") {
                  Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                      Icon(
                        imageVector = if (isAdmin) Icons.Default.AdminPanelSettings else Icons.Default.Badge,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                      )
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = when {
                            isAdmin -> "Admin Charter Control • Full Household View"
                            rolesVisibilityMode == RolesVisibilityMode.OWN_ONLY -> "Viewing Your Own Role Charter"
                            else -> "Viewing All Household Roles & Responsibilities"
                          },
                          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                          text = when {
                            isAdmin -> "Assign multiple roles per person, state clear responsibilities, and control who sees this."
                            rolesVisibilityMode == RolesVisibilityMode.OWN_ONLY -> "Admins have configured your account to view your own assigned roles and duties."
                            else -> "Every household member's roles and stated commitments in one shared charter."
                          },
                          style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                      }
                    }
                  }
                }

                if (visibleCharters.isEmpty()) {
                  item(key = "roles_empty") {
                    Card(
                      modifier = Modifier.fillMaxWidth(),
                      shape = RoundedCornerShape(16.dp),
                      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                      Text(
                        text = "Add family members in Household Settings to begin assigning roles and responsibilities.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                      )
                    }
                  }
                } else {
                  items(visibleCharters, key = { it.memberId }) { charter ->
                    val member = familyMembers.firstOrNull { it.id == charter.memberId }
                    val memberUid = member?.linkedUid.orEmpty()
                    val isFounder = foundingCreatorUid.isNotBlank() && memberUid == foundingCreatorUid
                    val isCoAdm = memberUid.isNotBlank() && memberUid in coAdminUids
                    val visBadge = if (isAdmin && member != null) {
                      val prof = permissionsPolicy.resolveProfile(
                        member = member,
                        memberUid = memberUid,
                        isFoundingCreator = isFounder
                      )
                      if (isFounder || isCoAdm || prof.isCoAdmin) "All (Admin)" else prof.rolesVisibilityMode.shortLabel
                    } else null

                    MemberRoleCharterCard(
                      charter = charter,
                      member = member,
                      isAdmin = isAdmin,
                      isCurrentMember = charter.memberId == currentMemberId,
                      visibilityBadgeLabel = visBadge,
                      onEditMission = { editMissionCharter = charter },
                      onAddRole = {
                        val target = member ?: FamilyMember(
                          id = charter.memberId,
                          name = charter.memberName,
                          role = "Member",
                          avatarColorHex = charter.avatarColorHex
                        )
                        assignRoleForMember = target
                      },
                      onDeleteRole = { role -> onDeleteRoleFromMember(charter.memberId, role.id) },
                      onAddResponsibility = { role -> editRespTarget = Triple(charter.memberId, role, null) },
                      onEditResponsibility = { role, duty -> editRespTarget = Triple(charter.memberId, role, duty) },
                      onDeleteResponsibility = { role, duty -> onDeleteResponsibility(charter.memberId, role.id, duty.id) }
                    )
                  }
                }
              }
            } else {
              if (!canAccessParenting) {
                item(key = "parenting_locked_gate") {
                  RestrictedPrivacyCard(
                    title = "Reserved for Husband, Wife & Guardian Parenting Roles",
                    body = "The Child Training & Development Preparedness System (Pre-Birth Checklist, Baby Budget, Core Values, Calm Discipline, and Age Milestones) unlocks automatically for household members assigned the Husband, Wife, or Guardian role—or when explicitly allowed by a Household Admin."
                  )
                }
              } else {
                item(key = "parenting_subtabs") {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    ParentingModuleTab.entries.forEach { mod ->
                      FilterChip(
                        selected = activeParentingTab == mod,
                        onClick = { activeParentingTab = mod },
                        label = {
                          Text(
                            text = mod.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                          )
                        },
                        modifier = Modifier
                          .heightIn(min = 42.dp)
                          .testTag("tab_parenting_${mod.name.lowercase()}")
                      )
                    }
                  }
                }

                item(key = "parenting_module_body_${activeParentingTab.name}") {
                  parentingModuleBody()
                }
              }
            }

            item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(24.dp)) }
          }
        }
      }
    )
  }

  // Modals (all built on SafeAreaDialogHost)
  if (showVisibilityDialog && isAdmin) {
    AdminRolesVisibilityDialog(
      members = familyMembers,
      policy = permissionsPolicy,
      foundingCreatorUid = foundingCreatorUid,
      coAdminUids = coAdminUids,
      onUpdateMemberProfile = onUpdateMemberProfile,
      onDismiss = { showVisibilityDialog = false }
    )
  }

  if (showPrintStudio && (canViewRoles || canAccessParenting)) {
    val defaultSheet = if (activePrimaryTab == RolesHubPrimaryTab.ROLES_CHARTER && canViewRoles) {
      RolesParentingPrintSheetType.HOUSEHOLD_ROLE_CHARTER
    } else {
      when (activeParentingTab) {
        ParentingModuleTab.PRE_BIRTH_CHECKLIST, ParentingModuleTab.BABY_BUDGET ->
          RolesParentingPrintSheetType.PRE_BIRTH_CHECKLIST_BUDGET
        ParentingModuleTab.CORE_VALUES -> RolesParentingPrintSheetType.FAMILY_VALUES_POSTER
        ParentingModuleTab.CALM_DISCIPLINE -> RolesParentingPrintSheetType.CALM_DISCIPLINE_GUIDE
        ParentingModuleTab.AGE_MILESTONES -> RolesParentingPrintSheetType.TRAINING_MILESTONES_ROADMAP
      }
    }
    RolesParentingPrintStudioDialog(
      householdName = householdName,
      snapshot = snapshot,
      visibleCharters = visibleCharters,
      canPrintRoles = canViewRoles,
      canPrintParenting = canAccessParenting,
      initialSheet = defaultSheet,
      onStatusBanner = onStatusBanner,
      onDismiss = { showPrintStudio = false }
    )
  }

  assignRoleForMember?.let { member ->
    AssignHouseholdRoleDialog(
      member = member,
      onDismiss = { assignRoleForMember = null },
      onConfirm = { roleTitle, customTitle, summaryText, includeStarter ->
        onAddRoleToMember(member, roleTitle, customTitle, summaryText, includeStarter)
        assignRoleForMember = null
      }
    )
  }

  editMissionCharter?.let { charter ->
    MissionEditorDialog(
      memberName = charter.memberName,
      initialMission = charter.householdMission,
      onDismiss = { editMissionCharter = null },
      onSave = { nextMission ->
        onUpdateMemberMission(charter.memberId, nextMission)
        editMissionCharter = null
      }
    )
  }

  editRespTarget?.let { (memberId, role, existingDuty) ->
    ResponsibilityEditorDialog(
      roleTitle = role.effectiveTitle,
      existing = existingDuty,
      onDismiss = { editRespTarget = null },
      onSave = { savedDuty ->
        onSaveResponsibility(memberId, role.id, savedDuty)
        editRespTarget = null
      }
    )
  }

  if (showJourneyHeaderDialog) {
    ParentingJourneyHeaderDialog(
      initialTitle = snapshot.parentingJourneyTitle,
      initialDueDate = snapshot.expectedDueDateLabel,
      onDismiss = { showJourneyHeaderDialog = false },
      onSave = { nextTitle, nextDue ->
        onUpdateParentingJourneyHeader(nextTitle, nextDue)
        showJourneyHeaderDialog = false
      }
    )
  }

  if (showChecklistEditor) {
    PreBirthChecklistEditorDialog(
      existing = editingChecklistItem,
      onDismiss = { showChecklistEditor = false },
      onSave = { item ->
        onSavePreBirthChecklistItem(item)
        showChecklistEditor = false
      }
    )
  }

  if (showBudgetEditor) {
    PreBirthBudgetEditorDialog(
      existing = editingBudgetItem,
      onDismiss = { showBudgetEditor = false },
      onSave = { item ->
        onSavePreBirthBudgetItem(item)
        showBudgetEditor = false
      }
    )
  }

  if (showValueEditor) {
    CoreValueEditorDialog(
      existing = editingValue,
      onDismiss = { showValueEditor = false },
      onSave = { value ->
        onSaveCoreValue(value)
        showValueEditor = false
      }
    )
  }

  if (showDisciplineEditor) {
    DisciplineEntryEditorDialog(
      existing = editingDiscipline,
      onDismiss = { showDisciplineEditor = false },
      onSave = { entry ->
        onSaveDisciplineEntry(entry)
        showDisciplineEditor = false
      }
    )
  }

  if (showMilestoneEditor) {
    TrainingMilestoneEditorDialog(
      existing = editingMilestone,
      onDismiss = { showMilestoneEditor = false },
      onSave = { milestone ->
        onSaveTrainingMilestone(milestone)
        showMilestoneEditor = false
      }
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RolesAndParentingHeroCard(
  summary: RolesAndParentingSummary,
  rolesVisibilityMode: RolesVisibilityMode,
  isAdmin: Boolean,
  canAccessParenting: Boolean,
  onOpenVisibilityControls: () -> Unit,
  onOpenPrintStudio: () -> Unit
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 178.dp)
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_roles_parenting_hero_1796981790089),
        contentDescription = "Sunlit home sanctuary representing household roles and child nurturing",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .matchParentSize()
          .clip(RoundedCornerShape(22.dp))
      )
      Box(
        modifier = Modifier
          .matchParentSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                Color(0xAA1E1B4B),
                Color(0xD91E1B4B)
              )
            )
          )
      )
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "HOUSEHOLD CHARTER & CHILD PREPAREDNESS",
          style = MaterialTheme.typography.labelSmall.copy(
            color = Color(0xFFFDE68A),
            fontWeight = FontWeight.ExtraBold
          )
        )
        Text(
          text = "Clear Roles, United Parenting & Intentional Growth",
          style = MaterialTheme.typography.titleMedium.copy(
            color = Color.White,
            fontWeight = FontWeight.ExtraBold
          )
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          HeroMetricBadge("${summary.membersWithRolesCount} Members Chartered")
          HeroMetricBadge("${summary.totalResponsibilitiesCount} Stated Duties")
          if (canAccessParenting) {
            HeroMetricBadge("Pre-Birth ${summary.preBirthReadinessPercent}% Ready")
            HeroMetricBadge("${summary.valuesCount} Core Values")
          } else {
            HeroMetricBadge("Scope: ${rolesVisibilityMode.shortLabel}")
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          if (isAdmin) {
            Button(
              onClick = onOpenVisibilityControls,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier
                .heightIn(min = 40.dp)
                .testTag("hero_btn_admin_visibility")
            ) {
              Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Who Sees What", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
          }
          OutlinedButton(
            onClick = onOpenPrintStudio,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
            modifier = Modifier
              .heightIn(min = 40.dp)
              .testTag("hero_btn_print_charter")
          ) {
            Icon(Icons.Default.Print, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Print Sheets", color = Color.White, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
          }
        }
      }
    }
  }
}

@Composable
private fun HeroMetricBadge(text: String) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = Color.White.copy(alpha = 0.16f)
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(
        color = Color.White,
        fontWeight = FontWeight.SemiBold
      ),
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
    )
  }
}

@Composable
private fun RestrictedPrivacyCard(
  title: String,
  body: String
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier.padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Icon(
        imageVector = Icons.Default.Lock,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(32.dp)
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
      )
      Text(
        text = body,
        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
      )
    }
  }
}
