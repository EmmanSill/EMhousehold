package com.example.familyos.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.domain.ChoreEngine
import com.example.familyos.model.ChoreActivityLog
import com.example.familyos.model.ChoreAssignmentMode
import com.example.familyos.model.ChoreAttachmentFile
import com.example.familyos.model.ChoreFileCategory
import com.example.familyos.model.ChoreLogEntryType
import com.example.familyos.model.ChoreReward
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.ChoreSupplyCategory
import com.example.familyos.model.ChoreSupplyItem
import com.example.familyos.model.ChoreTimeBlock
import com.example.familyos.model.ChoreUndoToastState
import com.example.familyos.model.ChoreZone
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.MemberChoreStats
import com.example.familyos.ui.components.AdaptiveGridChunkRow
import com.example.familyos.ui.components.AddChoreRewardDialog
import com.example.familyos.ui.components.AddEditChoreDialog
import com.example.familyos.ui.components.AddEditChoreSupplyDialog
import com.example.familyos.ui.components.ChoreActivityLogRow
import com.example.familyos.ui.components.ChoreApprovalFeedbackDialog
import com.example.familyos.ui.components.ChoreAttachmentFileCard
import com.example.familyos.ui.components.ChoreAttachmentViewerDialog
import com.example.familyos.ui.components.ChoreCompletionProofDialog
import com.example.familyos.ui.components.ChoreLeaderboardRow
import com.example.familyos.ui.components.ChoreRewardCard
import com.example.familyos.ui.components.ChoreRotationCard
import com.example.familyos.ui.components.ChoreSupplyCard
import com.example.familyos.ui.components.ChoreTaskCard
import com.example.familyos.ui.components.ChoreTrashDialog
import com.example.familyos.ui.components.ChoresSanctuaryHeroCard
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalContext
import com.example.familyos.model.InventoryMovement
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.ui.components.GovernanceActionBanner
import com.example.familyos.ui.components.HouseholdInventorySpace
import com.example.familyos.ui.components.PendingApprovalChoreCard
import com.example.familyos.ui.components.SanctuarySectionHeader
import com.example.familyos.ui.components.SpaceInventoryAdapters
import com.example.familyos.ui.components.SpaceInventoryVisualStore
import com.example.familyos.ui.components.SpaceInventoryWorkspace
import com.example.familyos.ui.components.rememberResponsiveListPadding
import com.example.familyos.ui.components.rememberResponsiveMetrics
import com.example.familyos.ui.components.responsiveScreenContainer
import com.example.ui.theme.adaptiveForestAccent
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptiveSageAccent
import com.example.ui.theme.moodHeroAccent
import com.example.ui.theme.moodHeroAccentSoft
import com.example.ui.theme.moodHeroDeepSurface
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroOnAccent
import com.example.ui.theme.moodHeroSurface

private data class ChoreBoundAttachment(
  val chore: HouseholdChore,
  val attachment: ChoreAttachmentFile
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChoresScreen(
  chores: List<HouseholdChore>,
  rewards: List<ChoreReward>,
  logs: List<ChoreActivityLog>,
  familyMembers: List<FamilyMember>,
  activePerson: FamilyMember?,
  activePersonName: String,
  isParentOrCreator: Boolean,
  todayDate: String,
  autoGenerateMealChores: Boolean,
  onToggleAutoMealChores: (Boolean) -> Unit,
  onSyncMealChoresNow: () -> Unit,
  onSaveChore: (HouseholdChore) -> Unit,
  onDeleteChore: (String) -> Unit,
  onCompleteOrSubmitChore: (HouseholdChore) -> Unit,
  onApproveChore: (HouseholdChore) -> Unit,
  onRejectChore: (HouseholdChore, String) -> Unit,
  onRotateChoreNow: (HouseholdChore) -> Unit,
  onClaimOpenChore: (HouseholdChore) -> Unit,
  onSaveReward: (ChoreReward) -> Unit,
  onDeleteReward: (String) -> Unit,
  onRedeemReward: (ChoreReward) -> Unit,
  onPrintWeeklyChoreChart: (List<MemberChoreStats>) -> Unit,
  supplies: List<ChoreSupplyItem> = emptyList(),
  onToggleChecklistStep: (HouseholdChore, String) -> Unit = { _, _ -> },
  onCompleteOrSubmitChoreWithProof: (
    chore: HouseholdChore,
    beforePhotoUri: String,
    afterPhotoUri: String,
    lowSupplyIds: List<String>
  ) -> Unit = { c, _, _, _ -> onCompleteOrSubmitChore(c) },
  onSaveSupply: (ChoreSupplyItem) -> Unit = {},
  onDeleteSupply: (String) -> Unit = {},
  onCycleSupplyStock: (ChoreSupplyItem) -> Unit = {},
  onAdjustSupplyQuantity: (ChoreSupplyItem, Double) -> Unit = { s, _ -> onCycleSupplyStock(s) },
  onPushSupplyToShopping: (ChoreSupplyItem) -> Unit = {},
  onPushAllLowSuppliesToShopping: () -> Unit = {},
  onOpenShoppingList: () -> Unit = {},
  householdName: String = "Family Sanctuary",
  movements: List<InventoryMovement> = emptyList(),
  externalSubTab: Int? = null,
  onSubTabChanged: ((Int) -> Unit)? = null,
  defaultRequiresApproval: Boolean = false,
  openAddChoreTrigger: Boolean = false,
  onConsumedOpenAddChoreTrigger: () -> Unit = {},
  deletedChores: List<HouseholdChore> = emptyList(),
  undoToastState: ChoreUndoToastState? = null,
  onRestoreChore: (String) -> Unit = {},
  onRestoreAllChores: () -> Unit = {},
  onPermanentlyDeleteChore: (String) -> Unit = {},
  onEmptyChoreTrash: () -> Unit = {},
  onUndoChoreCompletion: (HouseholdChore) -> Unit = {},
  onExecuteUndoToast: () -> Unit = {},
  onDismissUndoToast: () -> Unit = {},
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(isFoundingCreator = true),
  onOpenHomeBank: (() -> Unit)? = null,
  pendingHomeBankTransfersCount: Int = 0,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val metrics = rememberResponsiveMetrics()
  val canCreateChores = actorGovernance.canCreate(GovernanceSpace.CHORES)
  val canCheckOffChores = actorGovernance.canCheckOff(GovernanceSpace.CHORES)
  val canApproveChores = actorGovernance.canApproveChores()
  val canCreateKitchen = actorGovernance.canCreate(GovernanceSpace.KITCHEN)
  val activeChores = remember(chores) { chores.filter { !it.isDeleted } }
  val allDeletedChores = remember(chores, deletedChores) {
    (deletedChores + chores.filter { it.isDeleted })
      .distinctBy { it.id }
      .sortedByDescending { it.deletedAtMillis }
  }
  // 0: Today & Checklists, 1: Schedule & Rotation, 2: Supplies & Manuals, 3: Review & Rewards
  var selectedSubTab by rememberSaveable { mutableIntStateOf(externalSubTab?.coerceIn(0, 3) ?: 0) }
  LaunchedEffect(externalSubTab) {
    if (externalSubTab != null && externalSubTab in 0..3 && selectedSubTab != externalSubTab) {
      selectedSubTab = externalSubTab
    }
  }

  LaunchedEffect(undoToastState?.timestampMillis) {
    if (undoToastState != null) {
      delay(6500L)
      onDismissUndoToast()
    }
  }

  var selectedZoneFilter by remember { mutableStateOf<ChoreZone?>(null) }
  var selectedMemberFilterId by remember { mutableStateOf<String?>(null) }
  var selectedTimeBlockFilter by remember { mutableStateOf<ChoreTimeBlock?>(null) }
  var selectedScheduleDate by remember(todayDate) { mutableStateOf(todayDate) }

  // Tab 2 sub-mode: 0 = Cleaning Supplies Stock, 1 = Manuals, Warranties & SOP Binder
  var suppliesOrFilesSection by rememberSaveable { mutableIntStateOf(0) }
  var selectedSupplyCategoryFilter by remember { mutableStateOf<ChoreSupplyCategory?>(null) }
  var selectedFileCategoryFilter by remember { mutableStateOf<ChoreFileCategory?>(null) }

  var showAddEditDialog by remember { mutableStateOf(false) }
  var editingChore by remember { mutableStateOf<HouseholdChore?>(null) }
  var showTrashDialog by remember { mutableStateOf(false) }
  var showAddRewardDialog by remember { mutableStateOf(false) }
  var rejectTargetChore by remember { mutableStateOf<HouseholdChore?>(null) }
  var proofTargetChore by remember { mutableStateOf<HouseholdChore?>(null) }
  var showAddEditSupplyDialog by remember { mutableStateOf(false) }
  var editingSupply by remember { mutableStateOf<ChoreSupplyItem?>(null) }
  var viewingAttachment by remember { mutableStateOf<ChoreBoundAttachment?>(null) }

  LaunchedEffect(openAddChoreTrigger) {
    if (openAddChoreTrigger) {
      if (canCreateChores) {
        editingChore = null
        showAddEditDialog = true
      }
      onConsumedOpenAddChoreTrigger()
    }
  }

  val memberStats = remember(familyMembers, activeChores, logs, todayDate) {
    ChoreEngine.computeMemberStats(familyMembers, activeChores, logs, todayDate)
  }
  val activeMemberStats = remember(memberStats, activePerson) {
    memberStats.firstOrNull { it.member.id == activePerson?.id } ?: memberStats.firstOrNull()
  }

  val awaitingApprovalList = remember(activeChores) {
    activeChores.filter { it.status == ChoreStatus.AWAITING_APPROVAL }
  }
  val nowTime = remember(activeChores) { ChoreEngine.currentTime24h() }

  val filteredChores = remember(activeChores, familyMembers, selectedZoneFilter, selectedMemberFilterId, selectedTimeBlockFilter) {
    val memberFilterId = selectedMemberFilterId
    val selectedMemberName = memberFilterId?.let { id ->
      familyMembers.firstOrNull { it.id == id }?.name.orEmpty()
    }.orEmpty()
    activeChores.filter { chore ->
      val zoneOk = selectedZoneFilter == null || chore.zone == selectedZoneFilter
      val memberOk = memberFilterId == null ||
        ChoreEngine.isMemberAssignedToChore(chore, memberFilterId, selectedMemberName) ||
        chore.assignmentMode == ChoreAssignmentMode.OPEN_CLAIM
      val blockOk = selectedTimeBlockFilter == null || chore.timeBlock == selectedTimeBlockFilter
      zoneOk && memberOk && blockOk
    }
  }

  val overdueChores = remember(filteredChores, todayDate, nowTime) {
    filteredChores.filter { ChoreEngine.isChoreOverdue(it, todayDate, nowTime) }
  }
  val overdueIds = remember(overdueChores) { overdueChores.map { it.id }.toSet() }

  val mealLinkedPending = remember(filteredChores, overdueIds) {
    filteredChores.filter {
      it.status == ChoreStatus.PENDING &&
        !it.linkedMealId.isNullOrBlank() &&
        it.id !in overdueIds
    }.sortedWith(compareBy<HouseholdChore> { it.dueDateString }.thenBy { it.dueTime })
  }

  val regularPending = remember(filteredChores, overdueIds) {
    filteredChores.filter {
      it.status == ChoreStatus.PENDING &&
        it.linkedMealId.isNullOrBlank() &&
        it.id !in overdueIds
    }.sortedWith(
      compareBy<HouseholdChore> { it.timeBlock.ordinal }
        .thenBy { it.dueDateString }
        .thenBy { it.dueTime }
    )
  }

  val completedTodayLogs = remember(logs, todayDate) {
    logs.filter {
      it.dateString == todayDate &&
        (it.entryType == ChoreLogEntryType.CHORE_COMPLETED || it.entryType == ChoreLogEntryType.CHORE_APPROVED)
    }
  }
  val completedOrSubmittedChores = remember(filteredChores) {
    filteredChores.filter {
      it.status == ChoreStatus.COMPLETED || it.status == ChoreStatus.AWAITING_APPROVAL
    }.sortedByDescending { it.completedAtMillis }
  }

  val dueTodayCount = remember(activeChores, todayDate) {
    activeChores.count { it.status == ChoreStatus.PENDING && it.dueDateString <= todayDate }
  }
  val totalOverdueCount = remember(activeChores, todayDate, nowTime) {
    activeChores.count { ChoreEngine.isChoreOverdue(it, todayDate, nowTime) }
  }

  val rotationChores = remember(activeChores) {
    activeChores.filter { it.assignmentMode == ChoreAssignmentMode.SMART_ROTATION }
  }

  // 7-Day Schedule & Time-Block Calendar computations
  val scheduleWeekDates = remember(todayDate) {
    (0..6).map { offset ->
      val iso = ChoreEngine.addDaysToIsoDate(todayDate, offset)
      val dow = ChoreEngine.dayOfWeekShortForIsoDate(iso)
      iso to dow
    }
  }
  val scheduleBlocksForSelectedDate = remember(activeChores, selectedScheduleDate) {
    val dayChores = ChoreEngine.choresScheduledForDay(activeChores, selectedScheduleDate)
    ChoreEngine.groupChoresByTimeBlock(dayChores)
  }
  val memberDailyWorkloadMinutes = remember(activeChores, familyMembers, selectedScheduleDate) {
    ChoreEngine.computeMemberDailyMinutes(activeChores, familyMembers, selectedScheduleDate)
  }

  // Supplies & Attached SOP / Manual Files computations
  val lowSupplies = remember(supplies) {
    supplies.filter { ChoreEngine.supplyNeedsRestock(it) }
  }
  val filteredSupplies = remember(supplies, selectedSupplyCategoryFilter) {
    supplies.filter { selectedSupplyCategoryFilter == null || it.category == selectedSupplyCategoryFilter }
  }
  val allBoundAttachments = remember(activeChores) {
    activeChores.flatMap { chore ->
      chore.attachments.map { att -> ChoreBoundAttachment(chore, att) }
    }
  }
  val filteredBoundAttachments = remember(allBoundAttachments, selectedFileCategoryFilter) {
    allBoundAttachments.filter {
      selectedFileCategoryFilter == null || it.attachment.category == selectedFileCategoryFilter
    }
  }

  val handleChoreCompleteClicked: (HouseholdChore) -> Unit = { chore ->
    val hasSupplyOrPhotoPrompt = chore.requirePhotoProof ||
      chore.requiredSupplyIds.isNotEmpty() ||
      chore.checklist.any { it.requiresPhoto }
    if (hasSupplyOrPhotoPrompt) {
      proofTargetChore = chore
    } else {
      onCompleteOrSubmitChore(chore)
    }
  }

  if (showAddEditDialog) {
    AddEditChoreDialog(
      existingChore = editingChore,
      familyMembers = familyMembers,
      defaultMemberId = activePerson?.id,
      todayDate = todayDate,
      onDismiss = {
        showAddEditDialog = false
        editingChore = null
      },
      onSave = { saved ->
        onSaveChore(saved)
        showAddEditDialog = false
        editingChore = null
      },
      onDelete = { id ->
        onDeleteChore(id)
        showAddEditDialog = false
        editingChore = null
      },
      defaultRequiresApproval = defaultRequiresApproval,
      supplies = supplies
    )
  }

  if (showTrashDialog) {
    ChoreTrashDialog(
      deletedChores = allDeletedChores,
      familyMembers = familyMembers,
      onDismiss = { showTrashDialog = false },
      onRestore = { id -> onRestoreChore(id) },
      onRestoreAll = {
        onRestoreAllChores()
        showTrashDialog = false
      },
      onDeleteForever = { id -> onPermanentlyDeleteChore(id) },
      onEmptyTrash = {
        onEmptyChoreTrash()
        showTrashDialog = false
      },
      isAdmin = actorGovernance.isAdmin,
      canEditOrDeleteChore = { chore ->
        actorGovernance.canDelete(GovernanceSpace.CHORES, chore.createdByUid, chore.createdByMemberId, chore.createdByName)
      }
    )
  }

  proofTargetChore?.let { targetChore ->
    ChoreCompletionProofDialog(
      chore = targetChore,
      supplies = supplies,
      onDismiss = { proofTargetChore = null },
      onConfirmComplete = { beforeUri, afterUri, lowIds ->
        proofTargetChore = null
        onCompleteOrSubmitChoreWithProof(targetChore, beforeUri, afterUri, lowIds)
      }
    )
  }

  if (showAddEditSupplyDialog) {
    AddEditChoreSupplyDialog(
      existingSupply = editingSupply,
      onDismiss = {
        showAddEditSupplyDialog = false
        editingSupply = null
      },
      onSave = { saved ->
        onSaveSupply(saved)
        showAddEditSupplyDialog = false
        editingSupply = null
      }
    )
  }

  viewingAttachment?.let { currentViewing ->
    ChoreAttachmentViewerDialog(
      attachment = currentViewing.attachment,
      choreTitle = currentViewing.chore.title,
      onDismiss = { viewingAttachment = null }
    )
  }

  if (showAddRewardDialog) {
    AddChoreRewardDialog(
      creatorName = activePersonName,
      onDismiss = { showAddRewardDialog = false },
      onSave = { reward ->
        onSaveReward(reward)
        showAddRewardDialog = false
      }
    )
  }

  rejectTargetChore?.let { targetRejectChore ->
    ChoreApprovalFeedbackDialog(
      chore = targetRejectChore,
      onDismiss = { rejectTargetChore = null },
      onSendBack = { note ->
        onRejectChore(targetRejectChore, note)
        rejectTargetChore = null
      }
    )
  }

  Box(
    modifier = modifier
      .fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .responsiveScreenContainer()
        .testTag("chores_screen_list"),
      contentPadding = rememberResponsiveListPadding(hasFabOrStickyBottom = false),
      verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
    ) {
      item(key = "chores_hero") {
        ChoresSanctuaryHeroCard(
          activeMemberStats = activeMemberStats,
          activePersonName = activePersonName,
          dueTodayCount = dueTodayCount,
          overdueCount = totalOverdueCount,
          completedTodayCount = completedTodayLogs.size,
          awaitingApprovalCount = awaitingApprovalList.size,
          autoGenerateMealChores = autoGenerateMealChores,
          onToggleAutoMealChores = onToggleAutoMealChores,
          onSyncMealChoresNow = onSyncMealChoresNow,
          onPrintChoreChart = { onPrintWeeklyChoreChart(memberStats) },
          onAddChore = {
            editingChore = null
            showAddEditDialog = true
          },
          lowSuppliesCount = lowSupplies.size,
          manualsCount = allBoundAttachments.size,
          trashedChoresCount = allDeletedChores.size,
          onOpenTrash = { showTrashDialog = true },
          canCreateChore = canCreateChores,
          canSyncMeals = canCreateChores
        )
      }

      // 4 Clean Sub-Tab Pills: 0: Today, 1: Schedule, 2: Supplies, 3: Rewards
      item(key = "chores_subtabs") {
        val tabs = listOf(
          0 to "Today",
          1 to "Schedule",
          2 to if (lowSupplies.isNotEmpty()) "Supplies (${lowSupplies.size})" else "Supplies",
          3 to if (awaitingApprovalList.isNotEmpty()) "Review (${awaitingApprovalList.size})" else "Rewards"
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          tabs.forEach { (idx, label) ->
            val selected = selectedSubTab == idx
            Box(
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0f))
                .clickable {
                  selectedSubTab = idx
                  onSubTabChanged?.invoke(idx)
                }
                .padding(horizontal = 6.dp, vertical = 10.dp)
                .testTag("chores_tab_$idx"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = label,
                style = (if (metrics.isCompactNarrow) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium).copy(
                  color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }

      if (!canCreateChores || !canCheckOffChores) {
        item(key = "chores_governance_banner") {
          val msg = when {
            !canCreateChores && !canCheckOffChores ->
              "Read-only Chores access (${actorGovernance.roleBadgeLabel}). You can view tasks, schedules & supplies."
            !canCreateChores ->
              "Check-off mode (${actorGovernance.roleBadgeLabel}). You can complete tasks and claim open chores, while adding or editing items is restricted."
            else ->
              "Checking off chores is paused for ${actorGovernance.roleBadgeLabel}."
          }
          GovernanceActionBanner(message = msg)
        }
      }

      when (selectedSubTab) {
        0 -> {
          item(key = "chores_week_dot_strip") {
            val doneColor = adaptiveSageAccent()
            val pendingColor = MaterialTheme.colorScheme.primary
            com.example.familyos.ui.components.WeekDotCalendarStrip(
              selectedDate = selectedScheduleDate,
              onSelectDate = { iso ->
                selectedScheduleDate = iso
                if (iso != todayDate) {
                  selectedSubTab = 1
                  onSubTabChanged?.invoke(1)
                }
              },
              dotProvider = { iso ->
                activeChores.filter { it.dueDateString == iso }.take(3).map {
                  if (it.status == ChoreStatus.COMPLETED) doneColor else pendingColor
                }
              }
            )
          }

          item(key = "chores_per_member_boards") {
            com.example.familyos.ui.components.ChoresPerMemberBoardsSection(
              chores = activeChores,
              familyMembers = familyMembers,
              onCompleteChore = handleChoreCompleteClicked,
              onAddChoreForMember = {
                editingChore = null
                showAddEditDialog = true
              }
            )
          }

          // Filters: Member, Time Block & Zone
          item(key = "chores_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              if (familyMembers.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  item(key = "filter_all_members") {
                    FilterChip(
                      selected = selectedMemberFilterId == null,
                      onClick = { selectedMemberFilterId = null },
                      label = { Text("Everyone", style = MaterialTheme.typography.labelMedium) }
                    )
                  }
                  items(familyMembers, key = { "mem_filter_${it.id}" }) { m ->
                    FilterChip(
                      selected = selectedMemberFilterId == m.id,
                      onClick = {
                        selectedMemberFilterId = if (selectedMemberFilterId == m.id) null else m.id
                      },
                      label = { Text(m.name, style = MaterialTheme.typography.labelMedium) }
                    )
                  }
                }
              }

              // Time Block Filter Strip
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "filter_all_blocks") {
                  FilterChip(
                    selected = selectedTimeBlockFilter == null,
                    onClick = { selectedTimeBlockFilter = null },
                    label = { Text("All Time Blocks", style = MaterialTheme.typography.labelMedium) }
                  )
                }
                items(ChoreTimeBlock.entries, key = { "block_${it.name}" }) { block ->
                  FilterChip(
                    selected = selectedTimeBlockFilter == block,
                    onClick = {
                      selectedTimeBlockFilter = if (selectedTimeBlockFilter == block) null else block
                    },
                    label = { Text(block.shortLabel, style = MaterialTheme.typography.labelMedium) }
                  )
                }
              }

              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "filter_all_zones") {
                  FilterChip(
                    selected = selectedZoneFilter == null,
                    onClick = { selectedZoneFilter = null },
                    label = { Text("All Zones", style = MaterialTheme.typography.labelMedium) }
                  )
                }
                items(ChoreZone.entries, key = { "zone_${it.name}" }) { zone ->
                  FilterChip(
                    selected = selectedZoneFilter == zone,
                    onClick = {
                      selectedZoneFilter = if (selectedZoneFilter == zone) null else zone
                    },
                    label = { Text(zone.shortLabel, style = MaterialTheme.typography.labelMedium) }
                  )
                }
              }
            }
          }

          if (overdueChores.isNotEmpty()) {
            item(key = "header_overdue") {
              SanctuarySectionHeader(
                title = "Needs Attention (${overdueChores.size})",
                subtitle = "Overdue or past scheduled time"
              )
            }
            items(overdueChores, key = { "overdue_${it.id}" }) { chore ->
              ChoreTaskCard(
                chore = chore,
                familyMembers = familyMembers,
                isOverdue = true,
                onCompleteOrSubmit = { handleChoreCompleteClicked(chore) },
                onClaimOpen = { onClaimOpenChore(chore) },
                onEdit = {
                  editingChore = chore
                  showAddEditDialog = true
                },
                supplies = supplies,
                onToggleChecklistStep = { stepId -> onToggleChecklistStep(chore, stepId) },
                onOpenAttachment = { att -> viewingAttachment = ChoreBoundAttachment(chore, att) },
                onDelete = { onDeleteChore(chore.id) },
                onUndoCompletion = { onUndoChoreCompletion(chore) },
                canUndoCompletion = ChoreEngine.canUndoChoreCompletion(chore, todayDate),
                canEdit = actorGovernance.canEdit(
                  GovernanceSpace.CHORES,
                  chore.createdByUid,
                  chore.createdByMemberId,
                  chore.createdByName
                ),
                canDelete = actorGovernance.canDelete(
                  GovernanceSpace.CHORES,
                  chore.createdByUid,
                  chore.createdByMemberId,
                  chore.createdByName
                ),
                canCheckOff = canCheckOffChores
              )
            }
          }

          if (mealLinkedPending.isNotEmpty()) {
            item(key = "header_meal_duties") {
              SanctuarySectionHeader(
                title = "Meal-Linked Kitchen Duties",
                subtitle = "Set table, dishes & leftovers synced with Meal Calendar"
              )
            }
            if (metrics.gridColumns >= 2) {
              val chunks = mealLinkedPending.chunked(2)
              items(chunks, key = { row -> "meal_row_${row.joinToString("_") { it.id }}" }) { row ->
                AdaptiveGridChunkRow(row, 2, metrics.itemSpacing) { chore ->
                  ChoreTaskCard(
                    chore = chore,
                    familyMembers = familyMembers,
                    isOverdue = false,
                    onCompleteOrSubmit = { handleChoreCompleteClicked(chore) },
                    onClaimOpen = { onClaimOpenChore(chore) },
                    onEdit = {
                      editingChore = chore
                      showAddEditDialog = true
                    },
                    supplies = supplies,
                    onToggleChecklistStep = { stepId -> onToggleChecklistStep(chore, stepId) },
                    onOpenAttachment = { att -> viewingAttachment = ChoreBoundAttachment(chore, att) },
                    onDelete = { onDeleteChore(chore.id) },
                    onUndoCompletion = { onUndoChoreCompletion(chore) },
                    canUndoCompletion = ChoreEngine.canUndoChoreCompletion(chore, todayDate),
                    canEdit = actorGovernance.canEdit(
                      GovernanceSpace.CHORES,
                      chore.createdByUid,
                      chore.createdByMemberId,
                      chore.createdByName
                    ),
                    canDelete = actorGovernance.canDelete(
                      GovernanceSpace.CHORES,
                      chore.createdByUid,
                      chore.createdByMemberId,
                      chore.createdByName
                    ),
                    canCheckOff = canCheckOffChores
                  )
                }
              }
            } else {
              items(mealLinkedPending, key = { "meal_chore_${it.id}" }) { chore ->
                ChoreTaskCard(
                  chore = chore,
                  familyMembers = familyMembers,
                  isOverdue = false,
                  onCompleteOrSubmit = { handleChoreCompleteClicked(chore) },
                  onClaimOpen = { onClaimOpenChore(chore) },
                  onEdit = {
                    editingChore = chore
                    showAddEditDialog = true
                  },
                  supplies = supplies,
                  onToggleChecklistStep = { stepId -> onToggleChecklistStep(chore, stepId) },
                  onOpenAttachment = { att -> viewingAttachment = ChoreBoundAttachment(chore, att) },
                  onDelete = { onDeleteChore(chore.id) },
                  onUndoCompletion = { onUndoChoreCompletion(chore) },
                  canUndoCompletion = ChoreEngine.canUndoChoreCompletion(chore, todayDate),
                  canEdit = actorGovernance.canEdit(
                    GovernanceSpace.CHORES,
                    chore.createdByUid,
                    chore.createdByMemberId,
                    chore.createdByName
                  ),
                  canDelete = actorGovernance.canDelete(
                    GovernanceSpace.CHORES,
                    chore.createdByUid,
                    chore.createdByMemberId,
                    chore.createdByName
                  ),
                  canCheckOff = canCheckOffChores
                )
              }
            }
          }

          item(key = "header_household_duties") {
            SanctuarySectionHeader(
              title = "Household Checklists & SOP Tasks",
              subtitle = if (regularPending.isEmpty()) "All clear right now" else "${regularPending.size} scheduled tasks with interactive steps",
              actionLabel = if (canCreateChores) "+ Add Chore" else null,
              onAction = if (canCreateChores) {
                {
                  editingChore = null
                  showAddEditDialog = true
                }
              } else null
            )
          }

          if (regularPending.isEmpty() && mealLinkedPending.isEmpty() && overdueChores.isEmpty()) {
            item(key = "chores_empty_state") {
              Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(Icons.Default.TaskAlt, contentDescription = null, tint = adaptiveSageAccent(), modifier = Modifier.size(34.dp))
                  Text("Everything is tidy!", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                  Text(
                    "Add a recurring chore with a checklist or tap 'Meal Duties' to generate dinner cleanup tasks.",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                }
              }
            }
          } else {
            if (metrics.gridColumns >= 2) {
              val chunks = regularPending.chunked(2)
              items(chunks, key = { row -> "reg_row_${row.joinToString("_") { it.id }}" }) { row ->
                AdaptiveGridChunkRow(row, 2, metrics.itemSpacing) { chore ->
                  ChoreTaskCard(
                    chore = chore,
                    familyMembers = familyMembers,
                    isOverdue = false,
                    onCompleteOrSubmit = { handleChoreCompleteClicked(chore) },
                    onClaimOpen = { onClaimOpenChore(chore) },
                    onEdit = {
                      editingChore = chore
                      showAddEditDialog = true
                    },
                    supplies = supplies,
                    onToggleChecklistStep = { stepId -> onToggleChecklistStep(chore, stepId) },
                    onOpenAttachment = { att -> viewingAttachment = ChoreBoundAttachment(chore, att) },
                    onDelete = { onDeleteChore(chore.id) },
                    onUndoCompletion = { onUndoChoreCompletion(chore) },
                    canUndoCompletion = ChoreEngine.canUndoChoreCompletion(chore, todayDate),
                    canEdit = actorGovernance.canEdit(
                      GovernanceSpace.CHORES,
                      chore.createdByUid,
                      chore.createdByMemberId,
                      chore.createdByName
                    ),
                    canDelete = actorGovernance.canDelete(
                      GovernanceSpace.CHORES,
                      chore.createdByUid,
                      chore.createdByMemberId,
                      chore.createdByName
                    ),
                    canCheckOff = canCheckOffChores
                  )
                }
              }
            } else {
              items(regularPending, key = { "reg_${it.id}" }) { chore ->
                ChoreTaskCard(
                  chore = chore,
                  familyMembers = familyMembers,
                  isOverdue = false,
                  onCompleteOrSubmit = { handleChoreCompleteClicked(chore) },
                  onClaimOpen = { onClaimOpenChore(chore) },
                  onEdit = {
                    editingChore = chore
                    showAddEditDialog = true
                  },
                  supplies = supplies,
                  onToggleChecklistStep = { stepId -> onToggleChecklistStep(chore, stepId) },
                  onOpenAttachment = { att -> viewingAttachment = ChoreBoundAttachment(chore, att) },
                  onDelete = { onDeleteChore(chore.id) },
                  onUndoCompletion = { onUndoChoreCompletion(chore) },
                  canUndoCompletion = ChoreEngine.canUndoChoreCompletion(chore, todayDate),
                  canEdit = actorGovernance.canEdit(
                    GovernanceSpace.CHORES,
                    chore.createdByUid,
                    chore.createdByMemberId,
                    chore.createdByName
                  ),
                  canDelete = actorGovernance.canDelete(
                    GovernanceSpace.CHORES,
                    chore.createdByUid,
                    chore.createdByMemberId,
                    chore.createdByName
                  ),
                  canCheckOff = canCheckOffChores
                )
              }
            }
          }

          if (completedOrSubmittedChores.isNotEmpty()) {
            item(key = "header_completed_one_off") {
              SanctuarySectionHeader(
                title = "Completed & Submitted (${completedOrSubmittedChores.size})",
                subtitle = "Tap Undo Checkoff to reopen and revert points while keeping checklist steps"
              )
            }
            items(completedOrSubmittedChores.take(12), key = { "done_${it.id}" }) { chore ->
              ChoreTaskCard(
                chore = chore,
                familyMembers = familyMembers,
                isOverdue = false,
                onCompleteOrSubmit = {},
                onClaimOpen = {},
                onEdit = {
                  editingChore = chore
                  showAddEditDialog = true
                },
                supplies = supplies,
                onToggleChecklistStep = { stepId -> onToggleChecklistStep(chore, stepId) },
                onOpenAttachment = { att -> viewingAttachment = ChoreBoundAttachment(chore, att) },
                onDelete = { onDeleteChore(chore.id) },
                onUndoCompletion = { onUndoChoreCompletion(chore) },
                canUndoCompletion = ChoreEngine.canUndoChoreCompletion(chore, todayDate),
                canEdit = actorGovernance.canEdit(
                  GovernanceSpace.CHORES,
                  chore.createdByUid,
                  chore.createdByMemberId,
                  chore.createdByName
                ),
                canDelete = actorGovernance.canDelete(
                  GovernanceSpace.CHORES,
                  chore.createdByUid,
                  chore.createdByMemberId,
                  chore.createdByName
                ),
                canCheckOff = canCheckOffChores
              )
            }
          }
        }

        1 -> {
          // Tab 1: 7-Day Time-Block Schedule Calendar + Smart Turn Rotation
          item(key = "schedule_calendar_header") {
            SanctuarySectionHeader(
              title = "7-Day Schedule & Time Blocks",
              subtitle = "Morning, Afternoon, Evening & Anytime blocks with daily workload balance"
            )
          }

          item(key = "schedule_7day_strip") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(scheduleWeekDates, key = { it.first }) { (isoDate, dowShort) ->
                val isSelected = selectedScheduleDate == isoDate
                val dayChoresCount = remember(activeChores, isoDate) {
                  ChoreEngine.choresScheduledForDay(activeChores, isoDate).size
                }
                val heroSurface = moodHeroSurface()
                val heroInk = moodHeroInk()
                val heroAccent = moodHeroAccent()
                val heroAccentSoft = moodHeroAccentSoft()
                Column(
                  modifier = Modifier
                    .width(74.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                      if (isSelected) heroSurface else MaterialTheme.colorScheme.surface
                    )
                    .border(
                      1.dp,
                      if (isSelected) heroAccent else MaterialTheme.colorScheme.outlineVariant,
                      RoundedCornerShape(14.dp)
                    )
                    .heightIn(min = 64.dp)
                    .clickable { selectedScheduleDate = isoDate }
                    .padding(vertical = 10.dp, horizontal = 10.dp)
                    .testTag("schedule_date_$isoDate"),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                  Text(
                    text = dowShort,
                    style = MaterialTheme.typography.labelMedium.copy(
                      color = if (isSelected) heroAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                      fontWeight = FontWeight.Bold
                    )
                  )
                  Text(
                    text = isoDate.takeLast(5),
                    style = MaterialTheme.typography.titleSmall.copy(
                      color = if (isSelected) heroInk else MaterialTheme.colorScheme.onSurface,
                      fontWeight = FontWeight.Bold
                    )
                  )
                  Text(
                    text = "$dayChoresCount tasks",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = if (isSelected) heroAccentSoft else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  )
                }
              }
            }
          }

          if (memberDailyWorkloadMinutes.isNotEmpty()) {
            item(key = "schedule_workload_summary") {
              Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                )
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = adaptiveForestAccent(), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "Estimated Daily Workload ($selectedScheduleDate)",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                  }
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    memberDailyWorkloadMinutes.entries.forEach { (memberId, totalMins) ->
                      val memberName = familyMembers.firstOrNull { it.id == memberId }?.name ?: memberId
                      Box(
                        modifier = Modifier
                          .clip(RoundedCornerShape(10.dp))
                          .background(MaterialTheme.colorScheme.surface)
                          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                          .padding(horizontal = 10.dp, vertical = 5.dp)
                      ) {
                        Text(
                          text = "$memberName: ${totalMins}m",
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          ChoreTimeBlock.entries.forEach { block ->
            val choresInBlock = scheduleBlocksForSelectedDate[block].orEmpty()
            if (choresInBlock.isNotEmpty()) {
              item(key = "block_header_${block.name}") {
                SanctuarySectionHeader(
                  title = "${block.displayName} (${choresInBlock.size})",
                  subtitle = "${block.timeRangeLabel} • ${choresInBlock.sumOf { it.estimatedDurationMinutes }}m total"
                )
              }
              items(choresInBlock, key = { "sched_${block.name}_${it.id}" }) { chore ->
                ChoreTaskCard(
                  chore = chore,
                  familyMembers = familyMembers,
                  isOverdue = ChoreEngine.isChoreOverdue(chore, todayDate, nowTime),
                  onCompleteOrSubmit = { handleChoreCompleteClicked(chore) },
                  onClaimOpen = { onClaimOpenChore(chore) },
                  onEdit = {
                    editingChore = chore
                    showAddEditDialog = true
                  },
                  supplies = supplies,
                  onToggleChecklistStep = { stepId -> onToggleChecklistStep(chore, stepId) },
                  onOpenAttachment = { att -> viewingAttachment = ChoreBoundAttachment(chore, att) },
                  canEdit = actorGovernance.canEdit(
                    GovernanceSpace.CHORES,
                    chore.createdByUid,
                    chore.createdByMemberId,
                    chore.createdByName
                  ),
                  canDelete = actorGovernance.canDelete(
                    GovernanceSpace.CHORES,
                    chore.createdByUid,
                    chore.createdByMemberId,
                    chore.createdByName
                  ),
                  canCheckOff = canCheckOffChores
                )
              }
            }
          }

          item(key = "rotation_header") {
            SanctuarySectionHeader(
              title = "Smart Turn Rotation Pools (${rotationChores.size})",
              subtitle = "Fair automatic handoff after every completion — or rotate early anytime."
            )
          }
          if (rotationChores.isEmpty()) {
            item(key = "rotation_empty") {
              Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(Icons.Default.Autorenew, contentDescription = null, tint = adaptiveForestAccent(), modifier = Modifier.size(32.dp))
                  Text("No auto-rotating chores yet", style = MaterialTheme.typography.titleMedium)
                  if (canCreateChores) {
                    Button(onClick = {
                      editingChore = null
                      showAddEditDialog = true
                    }) {
                      Text("Create Rotating Chore")
                    }
                  }
                }
              }
            }
          } else {
            items(rotationChores, key = { "rot_${it.id}" }) { chore ->
              val canEditChore = actorGovernance.canEdit(
                GovernanceSpace.CHORES,
                chore.createdByUid,
                chore.createdByMemberId,
                chore.createdByName
              )
              ChoreRotationCard(
                chore = chore,
                familyMembers = familyMembers,
                onRotateNow = { onRotateChoreNow(chore) },
                onEdit = {
                  editingChore = chore
                  showAddEditDialog = true
                },
                canEditOrDelete = canEditChore,
                canRotate = canCheckOffChores || canEditChore
              )
            }
          }
        }

        2 -> {
          // Tab 2: Dedicated Cleaning Supplies Inventory + Instruction Manuals / Warranties / SOP Binder
          item(key = "supplies_files_mode_switcher") {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                .padding(4.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              val isSupplies = suppliesOrFilesSection == 0
              Box(
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (isSupplies) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0f))
                  .clickable { suppliesOrFilesSection = 0 }
                  .padding(vertical = 10.dp, horizontal = 8.dp)
                  .testTag("btn_submode_cleaning_supplies"),
                contentAlignment = Alignment.Center
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.Default.CleaningServices,
                    contentDescription = null,
                    tint = if (isSupplies) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Cleaning Supplies (${supplies.size})",
                    style = MaterialTheme.typography.labelMedium.copy(
                      color = if (isSupplies) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                      fontWeight = FontWeight.Bold
                    )
                  )
                }
              }

              Box(
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (!isSupplies) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0f))
                  .clickable { suppliesOrFilesSection = 1 }
                  .padding(vertical = 10.dp, horizontal = 8.dp)
                  .testTag("btn_submode_manuals_sops"),
                contentAlignment = Alignment.Center
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = if (!isSupplies) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Manuals & SOPs (${allBoundAttachments.size})",
                    style = MaterialTheme.typography.labelMedium.copy(
                      color = if (!isSupplies) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                      fontWeight = FontWeight.Bold
                    )
                  )
                }
              }
            }
          }

          if (suppliesOrFilesSection == 0) {
            if (lowSupplies.isNotEmpty()) {
              item(key = "low_supplies_alert_banner") {
                Card(
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_low_supplies_banner"),
                  shape = RoundedCornerShape(18.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, adaptiveHoneyAccent().copy(alpha = 0.7f))
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(Icons.Default.Warning, contentDescription = null, tint = adaptiveHoneyAccent(), modifier = Modifier.size(20.dp))
                      Spacer(modifier = Modifier.width(8.dp))
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = "${lowSupplies.size} Cleaning Supplies Running Low",
                          style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                          )
                        )
                        Text(
                          text = lowSupplies.joinToString(", ") { "${it.name} (${it.stockLevel.displayName})" },
                          style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis
                        )
                      }
                    }
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                      if (canCreateKitchen) {
                        Button(
                          onClick = onPushAllLowSuppliesToShopping,
                          modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_sync_low_supplies_to_kitchen"),
                          shape = RoundedCornerShape(12.dp),
                          colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                          )
                        ) {
                          Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(modifier = Modifier.width(6.dp))
                          Text("Send All to Kitchen List", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                      }
                      if (actorGovernance.canView(GovernanceSpace.KITCHEN)) {
                        OutlinedButton(
                          onClick = onOpenShoppingList,
                          modifier = Modifier
                            .weight(0.9f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_open_kitchen_shopping_from_chores"),
                          shape = RoundedCornerShape(12.dp)
                        ) {
                          Text("Kitchen List", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                      }
                    }
                  }
                }
              }
            }

            item(key = "chores_space_inventory_workspace") {
              var visualMetaVersion by remember { mutableIntStateOf(0) }
              val supplyEntries = remember(filteredSupplies, visualMetaVersion) {
                filteredSupplies.map { supply ->
                  val meta = SpaceInventoryVisualStore.load(context, HouseholdInventorySpace.CHORES, supply.id)
                  SpaceInventoryAdapters.mapChoreSupply(supply, meta)
                }
              }
              SpaceInventoryWorkspace(
                space = HouseholdInventorySpace.CHORES,
                householdName = householdName,
                entries = supplyEntries,
                movements = movements,
                canCreate = canCreateChores,
                canCheckOff = canCheckOffChores,
                canSendToShoppingList = canCreateKitchen,
                canEditOrDeleteItem = { id ->
                  supplies.firstOrNull { it.id == id }?.let {
                    actorGovernance.canEdit(GovernanceSpace.CHORES, it.createdByUid, it.createdByMemberId, it.createdByName)
                  } ?: false
                },
                onAddNewItem = {
                  editingSupply = null
                  showAddEditSupplyDialog = true
                },
                onEditItem = { id ->
                  supplies.firstOrNull { it.id == id }?.let { found ->
                    editingSupply = found
                    showAddEditSupplyDialog = true
                  }
                },
                onStepDownItem = { id ->
                  supplies.firstOrNull { it.id == id }?.let { found ->
                    onAdjustSupplyQuantity(found, -1.0)
                  }
                },
                onStepUpItem = { id ->
                  supplies.firstOrNull { it.id == id }?.let { found ->
                    onAdjustSupplyQuantity(found, 1.0)
                  }
                },
                onDeleteItem = { id -> onDeleteSupply(id) },
                onSendSingleToCart = { id ->
                  supplies.firstOrNull { it.id == id }?.let { found ->
                    onPushSupplyToShopping(found)
                  }
                },
                onSendAllLowToCart = onPushAllLowSuppliesToShopping,
                onUpdateVisualMeta = { itemId, itemPhotoUri, _, zone, _ ->
                  visualMetaVersion++
                  val existing = supplies.firstOrNull { it.id == itemId }
                  if (existing != null && (itemPhotoUri != null || zone != null)) {
                    onSaveSupply(
                      existing.copy(
                        photoUri = itemPhotoUri ?: existing.photoUri,
                        storageLocation = zone ?: existing.storageLocation
                      )
                    )
                  }
                },
                topFilterSlot = {
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "sup_cat_all") {
                      FilterChip(
                        selected = selectedSupplyCategoryFilter == null,
                        onClick = { selectedSupplyCategoryFilter = null },
                        label = { Text("All Categories (${supplies.size})", style = MaterialTheme.typography.labelMedium) }
                      )
                    }
                    items(ChoreSupplyCategory.entries, key = { "sup_cat_${it.name}" }) { cat ->
                      FilterChip(
                        selected = selectedSupplyCategoryFilter == cat,
                        onClick = {
                          selectedSupplyCategoryFilter = if (selectedSupplyCategoryFilter == cat) null else cat
                        },
                        label = { Text(cat.shortLabel, style = MaterialTheme.typography.labelMedium) }
                      )
                    }
                  }
                }
              )
            }
          } else {
            // Manuals, Warranty PDFs & SOP Guides Binder
            item(key = "file_category_filters") {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "file_cat_all") {
                  FilterChip(
                    selected = selectedFileCategoryFilter == null,
                    onClick = { selectedFileCategoryFilter = null },
                    label = { Text("All Docs (${allBoundAttachments.size})", style = MaterialTheme.typography.labelMedium) }
                  )
                }
                items(ChoreFileCategory.entries, key = { "file_cat_${it.name}" }) { cat ->
                  FilterChip(
                    selected = selectedFileCategoryFilter == cat,
                    onClick = {
                      selectedFileCategoryFilter = if (selectedFileCategoryFilter == cat) null else cat
                    },
                    label = { Text(cat.shortLabel, style = MaterialTheme.typography.labelMedium) }
                  )
                }
              }
            }

            item(key = "manuals_binder_header") {
              val editableTargetChore = activeChores.firstOrNull {
                actorGovernance.canEdit(GovernanceSpace.CHORES, it.createdByUid, it.createdByMemberId, it.createdByName)
              }
              SanctuarySectionHeader(
                title = "Appliance Manuals, Warranties & SOPs",
                subtitle = "Instruction manuals, warranty PDFs & care guides attached to chores",
                actionLabel = if (canCreateChores) "+ Attach to Chore" else null,
                onAction = if (canCreateChores) {
                  {
                    editingChore = editableTargetChore
                    showAddEditDialog = true
                  }
                } else null
              )
            }

            if (filteredBoundAttachments.isEmpty()) {
              item(key = "manuals_empty") {
                Card(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(18.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = adaptiveForestAccent(), modifier = Modifier.size(32.dp))
                    Text("No manuals or SOP guides in this filter", style = MaterialTheme.typography.titleMedium)
                    Text(
                      "Open any chore to attach PDF manuals, warranty cards, or step-by-step SOP care instructions.",
                      style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                  }
                }
              }
            } else {
              items(filteredBoundAttachments, key = { "bound_att_${it.chore.id}_${it.attachment.id}" }) { bound ->
                ChoreAttachmentFileCard(
                  attachment = bound.attachment,
                  choreTitle = bound.chore.title,
                  choreZone = bound.chore.zone,
                  onOpen = { viewingAttachment = bound },
                  onEditParentChore = {
                    editingChore = bound.chore
                    showAddEditDialog = true
                  },
                  canEditParentChore = actorGovernance.canEdit(
                    GovernanceSpace.CHORES,
                    bound.chore.createdByUid,
                    bound.chore.createdByMemberId,
                    bound.chore.createdByName
                  ),
                  parentCreatedByName = bound.chore.createdByName
                )
              }
            }
          }
        }

        else -> {
          // Tab 3: Parent Approval Queue (with Before/After Proof Comparison) + Family Home Bank Bridge + Leaderboard + Rewards
          if (onOpenHomeBank != null) {
            item(key = "chores_home_bank_bridge") {
              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("chores_home_bank_bridge_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      modifier = Modifier.weight(1f)
                    ) {
                      Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp)
                      )
                      Text(
                        text = "Family Home Bank & Allowances",
                        style = MaterialTheme.typography.titleSmall.copy(
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                      )
                    }
                    if (pendingHomeBankTransfersCount > 0) {
                      Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = adaptiveHoneyAccent().copy(alpha = 0.24f)
                      ) {
                        Text(
                          text = "$pendingHomeBankTransfersCount pending",
                          style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                          ),
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                      }
                    }
                  }
                  Text(
                    text = "Pay out chore allowances into Spend, Save & Give jars and approve kid transfer requests in Finance.",
                    style = MaterialTheme.typography.bodySmall.copy(
                      color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f)
                    )
                  )
                  Button(
                    onClick = onOpenHomeBank,
                    modifier = Modifier
                      .fillMaxWidth()
                      .heightIn(min = 48.dp)
                      .testTag("btn_chores_open_home_bank"),
                    shape = RoundedCornerShape(12.dp)
                  ) {
                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Family Home Bank", fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }
          item(key = "approvals_header") {
            SanctuarySectionHeader(
              title = "Parent Approval Queue (${awaitingApprovalList.size})",
              subtitle = if (canApproveChores) "Compare Before/After proof photos & release points" else "Chores waiting for parent/admin approval"
            )
          }
          if (awaitingApprovalList.isEmpty()) {
            item(key = "approvals_empty") {
              Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Icon(Icons.Default.CheckCircle, contentDescription = null, tint = adaptiveSageAccent())
                  Text(
                    "No chores waiting for approval right now.",
                    style = MaterialTheme.typography.bodyMedium
                  )
                }
              }
            }
          } else {
            items(awaitingApprovalList, key = { "app_${it.id}" }) { chore ->
              PendingApprovalChoreCard(
                chore = chore,
                onApprove = { onApproveChore(chore) },
                onSendBack = { rejectTargetChore = chore },
                onUndoSubmission = { onUndoChoreCompletion(chore) },
                canApprove = canApproveChores,
                canUndoSubmission = canCheckOffChores
              )
            }
          }

          item(key = "leaderboard_header") {
            SanctuarySectionHeader(
              title = "Family Leaderboard",
              subtitle = "Weekly points, available balance & daily streaks"
            )
          }
          items(memberStats.indices.toList(), key = { idx -> "lb_${memberStats[idx].member.id}" }) { idx ->
            val stat = memberStats[idx]
            ChoreLeaderboardRow(
              rank = idx + 1,
              stats = stat,
              isCurrentActor = stat.member.id == activePerson?.id
            )
          }

          item(key = "rewards_store_header") {
            SanctuarySectionHeader(
              title = "Family Rewards Store",
              subtitle = "Redeem earned points as ${activePersonName.ifBlank { "member" }}",
              actionLabel = if (canCreateChores) "+ Reward" else null,
              onAction = if (canCreateChores) {
                { showAddRewardDialog = true }
              } else null
            )
          }
          items(rewards, key = { "rew_${it.id}" }) { reward ->
            val canDeleteReward = actorGovernance.canDelete(
              GovernanceSpace.CHORES,
              reward.createdByUid,
              reward.createdByMemberId,
              reward.createdByName
            )
            ChoreRewardCard(
              reward = reward,
              activeStats = activeMemberStats,
              isParentOrCreator = isParentOrCreator,
              onRedeem = { onRedeemReward(reward) },
              onDelete = { onDeleteReward(reward.id) },
              canDeleteReward = canDeleteReward,
              canRedeem = canCheckOffChores
            )
          }

          item(key = "ledger_header") {
            SanctuarySectionHeader(
              title = "Points & Redemption History",
              subtitle = "Synced across all family members"
            )
          }
          if (logs.isEmpty()) {
            item(key = "ledger_empty") {
              Text(
                text = "Complete chores to start earning points and building streaks!",
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                modifier = Modifier.padding(horizontal = 4.dp)
              )
            }
          } else {
            items(logs.take(25), key = { "log_${it.id}" }) { log ->
              ChoreActivityLogRow(log = log)
            }
          }
        }
      }

      item(key = "chores_bottom_spacer") {
        Spacer(modifier = Modifier.height(if (undoToastState != null) 88.dp else 24.dp))
      }
    }

    AnimatedVisibility(
      visible = undoToastState != null,
      enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
      exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
      undoToastState?.let { toast ->
        val heroDeep = moodHeroDeepSurface()
        val heroAccent = moodHeroAccent()
        val heroInk = moodHeroInk()
        val heroOnAccent = moodHeroOnAccent()
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .testTag("chore_undo_toast"),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = heroDeep),
          border = BorderStroke(1.dp, heroAccent.copy(alpha = 0.7f)),
          elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(
              text = toast.message,
              style = MaterialTheme.typography.bodySmall.copy(
                color = heroInk,
                fontWeight = FontWeight.Medium
              ),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Button(
              onClick = onExecuteUndoToast,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("btn_chore_undo_toast"),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = heroAccent,
                contentColor = heroOnAccent
              ),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Undo,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(toast.actionLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            IconButton(
              onClick = onDismissUndoToast,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("btn_dismiss_chore_undo_toast")
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Dismiss Undo Banner",
                tint = heroInk.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }
    }
  }
}
