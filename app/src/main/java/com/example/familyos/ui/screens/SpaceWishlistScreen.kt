package com.example.familyos.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.AiWishlistSuggestion
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.SpaceWishlistAiState
import com.example.familyos.model.SpaceWorkspace
import com.example.familyos.model.WishlistGoalPillar
import com.example.familyos.model.WishlistItem
import com.example.familyos.model.WishlistPriority
import com.example.familyos.ui.components.AdaptiveGridChunkRow
import com.example.familyos.ui.components.GovernanceActionBanner
import com.example.familyos.ui.components.OwnershipLockBadge
import com.example.familyos.ui.components.rememberResponsiveMetrics
import com.example.familyos.ui.components.responsiveScreenContainer
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.adaptiveForestAccent
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptivePlumAccent
import com.example.ui.theme.adaptiveSlateAccent
import com.example.ui.theme.adaptiveTerracottaAccent
import java.util.Locale

private enum class WishlistVisibilityFilter(val label: String) {
  ALL("All"),
  SHARED("Shared"),
  PRIVATE("Private")
}

private enum class WishlistStatusFilter(val label: String) {
  ALL("All"),
  TO_BUY("To Buy"),
  PURCHASED("Purchased")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpaceWishlistScreen(
  space: SpaceWorkspace,
  wishlistItems: List<WishlistItem>,
  aiState: SpaceWishlistAiState,
  currencySymbol: String,
  currentUserUid: String,
  activeMemberName: String,
  liveSpaceSummaryText: String,
  onRunAiAudit: (Set<WishlistGoalPillar>, String) -> Unit,
  onSaveAiSuggestion: (AiWishlistSuggestion, Boolean) -> Unit,
  onDismissAiSuggestion: (String) -> Unit,
  onSaveWishlistItem: (WishlistItem) -> Unit,
  onTogglePurchased: (WishlistItem) -> Unit,
  onDeleteWishlistItem: (String) -> Unit,
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(isFoundingCreator = true),
  onBack: (() -> Unit)? = null,
  onTrackInFinance: ((WishlistItem) -> Unit)? = null,
  onOpenFinanceBuyVsSave: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  if (onBack != null) {
    BackHandler(onBack = onBack)
  }
  val metrics = rememberResponsiveMetrics()
  val spaceAccent = spaceAccentColor(space)
  val safeCurrency = currencySymbol.ifBlank { "$" }
  val canCreateWish = actorGovernance.canCreate(GovernanceSpace.WISHLISTS)
  val canCheckOffWish = actorGovernance.canCheckOff(GovernanceSpace.WISHLISTS)

  var selectedAuditPillars by remember(space) { mutableStateOf(WishlistGoalPillar.entries.toSet()) }
  var customFocusInput by rememberSaveable(space.name) { mutableStateOf("") }
  var visibilityFilter by rememberSaveable(space.name) { mutableStateOf(WishlistVisibilityFilter.ALL) }
  var statusFilter by rememberSaveable(space.name) { mutableStateOf(WishlistStatusFilter.ALL) }
  var selectedGoalFilter by rememberSaveable(space.name) { mutableStateOf<WishlistGoalPillar?>(null) }

  var editingItem by remember { mutableStateOf<WishlistItem?>(null) }
  var showEditorDialog by remember { mutableStateOf(false) }

  val spaceItems = remember(wishlistItems, space) {
    wishlistItems.filter { it.space == space }
  }
  val toBuyCount = remember(spaceItems) { spaceItems.count { !it.purchased } }
  val purchasedCount = remember(spaceItems) { spaceItems.count { it.purchased } }
  val estimatedToBuyCents = remember(spaceItems) {
    spaceItems.filter { !it.purchased }.sumOf { it.estimatedCostCents }
  }

  val filteredItems = remember(spaceItems, visibilityFilter, statusFilter, selectedGoalFilter) {
    spaceItems.filter { item ->
      val visOk = when (visibilityFilter) {
        WishlistVisibilityFilter.ALL -> true
        WishlistVisibilityFilter.SHARED -> !item.isPrivate
        WishlistVisibilityFilter.PRIVATE -> item.isPrivate
      }
      val statusOk = when (statusFilter) {
        WishlistStatusFilter.ALL -> true
        WishlistStatusFilter.TO_BUY -> !item.purchased
        WishlistStatusFilter.PURCHASED -> item.purchased
      }
      val goalOk = selectedGoalFilter == null || selectedGoalFilter in item.goalPillars
      visOk && statusOk && goalOk
    }.sortedWith(
      compareBy<WishlistItem> { it.purchased }
        .thenBy { it.priority.sortWeight }
        .thenByDescending { it.updatedAtMillis }
    )
  }

  val cardColumns = if (metrics.gridColumns >= 2) 2 else 1

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .responsiveScreenContainer()
        .fillMaxSize()
        .testTag("space_wishlist_list_${space.name.lowercase(Locale.US)}"),
      contentPadding = com.example.familyos.ui.components.rememberResponsiveListPadding(hasFabOrStickyBottom = false),
      verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
    ) {
      if (onBack != null) {
        item(key = "wishlist_back_nav_header") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("space_wishlist_back_btn")
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
              text = "${space.title} Wishlist",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      // 1. Space Wishlist Hero Summary Card
      item(key = "wishlist_summary_header") {
        WishlistHeroSummaryCard(
          space = space,
          accentColor = spaceAccent,
          liveSpaceSummaryText = liveSpaceSummaryText,
          toBuyCount = toBuyCount,
          purchasedCount = purchasedCount,
          estimatedToBuyCents = estimatedToBuyCents,
          currencySymbol = safeCurrency,
          visibilityFilter = visibilityFilter,
          onSelectVisibility = { visibilityFilter = it },
          onOpenFinanceBuyVsSave = onOpenFinanceBuyVsSave
        )
      }

      if (!canCreateWish || !canCheckOffWish) {
        item(key = "wishlist_governance_banner") {
          val msg = when {
            !canCheckOffWish && !canCreateWish ->
              "View Only (${actorGovernance.roleBadgeLabel}): You can browse shared wishlist picks, while adding or checking off items requires Admin permission."
            !canCreateWish -> actorGovernance.explainCreateLockReason(GovernanceSpace.WISHLISTS)
            else -> actorGovernance.explainCheckOffLockReason(GovernanceSpace.WISHLISTS)
          }
          GovernanceActionBanner(message = msg, isWarning = !canCheckOffWish)
        }
      }

      // 2. AI Suggestive Space Audit Studio
      item(key = "wishlist_ai_audit_card") {
        AiWishlistAuditCard(
          space = space,
          accentColor = spaceAccent,
          aiState = aiState,
          currencySymbol = safeCurrency,
          selectedPillars = selectedAuditPillars,
          customFocus = customFocusInput,
          canSaveToWishlist = canCreateWish,
          createLockReason = actorGovernance.explainCreateLockReason(GovernanceSpace.WISHLISTS),
          onTogglePillar = { pillar ->
            selectedAuditPillars = if (pillar in selectedAuditPillars) {
              if (selectedAuditPillars.size > 1) selectedAuditPillars - pillar else selectedAuditPillars
            } else {
              selectedAuditPillars + pillar
            }
          },
          onCustomFocusChange = { customFocusInput = it.take(160) },
          onRunAudit = { onRunAiAudit(selectedAuditPillars, customFocusInput) },
          onSaveSuggestion = onSaveAiSuggestion,
          onDismissSuggestion = onDismissAiSuggestion
        )
      }

      // 3. Saved Wishlist Section Header & Filters
      item(key = "wishlist_saved_header") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Saved ${space.title} Wishlist",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
              )
              Text(
                text = "Shared with household by default • Creator & Admin can edit or delete",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
              onClick = {
                editingItem = null
                showEditorDialog = true
              },
              enabled = canCreateWish,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("add_wishlist_item_button"),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
              Icon(Icons.Default.Add, contentDescription = "Add wishlist item", modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Add Item", maxLines = 1)
            }
          }

          // Status filters
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            WishlistStatusFilter.entries.forEach { filter ->
              val count = when (filter) {
                WishlistStatusFilter.ALL -> spaceItems.size
                WishlistStatusFilter.TO_BUY -> toBuyCount
                WishlistStatusFilter.PURCHASED -> purchasedCount
              }
              FilterChip(
                selected = statusFilter == filter,
                onClick = { statusFilter = filter },
                label = { Text("${filter.label} ($count)") },
                modifier = Modifier.testTag("wishlist_status_filter_${filter.name.lowercase(Locale.US)}")
              )
            }
          }

          // Goal pillar filters
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            FilterChip(
              selected = selectedGoalFilter == null,
              onClick = { selectedGoalFilter = null },
              label = { Text("All Pillars") }
            )
            WishlistGoalPillar.entries.forEach { pillar ->
              val selected = selectedGoalFilter == pillar
              FilterChip(
                selected = selected,
                onClick = { selectedGoalFilter = if (selected) null else pillar },
                leadingIcon = {
                  Icon(
                    imageVector = pillarIcon(pillar),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                  )
                },
                label = { Text(pillar.shortLabel) }
              )
            }
          }
        }
      }

      // 4. Saved Wishlist Cards or Calm Empty State
      if (filteredItems.isEmpty()) {
        item(key = "wishlist_empty_state") {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Surface(
                shape = CircleShape,
                color = spaceAccent.copy(alpha = 0.14f),
                modifier = Modifier.size(52.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = spaceAccent,
                    modifier = Modifier.size(26.dp)
                  )
                }
              }
              Text(
                text = if (spaceItems.isEmpty()) {
                  "No ${space.title.lowercase(Locale.US)} wishlist items yet"
                } else {
                  "No items match these filters"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = if (spaceItems.isEmpty()) {
                  "Run the AI Space Audit above to get personalized picks for beauty, organization, efficiency, and effectiveness — or add your own item."
                } else {
                  "Try switching to All items or clearing the active goal pillar filter."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      } else {
        val chunked = filteredItems.chunked(cardColumns)
        items(
          count = chunked.size,
          key = { idx -> "wishlist_row_${chunked[idx].joinToString("_") { it.id }}" }
        ) { rowIdx ->
          AdaptiveGridChunkRow(
            itemsInRow = chunked[rowIdx],
            columns = cardColumns
          ) { item ->
            val canEditOrDelete = actorGovernance.canEditOrDelete(
              createdByUid = item.effectiveCreatedByUid,
              createdByMemberId = item.effectiveCreatedByMemberId,
              createdByName = item.effectiveCreatedByName
            )
            SavedWishlistItemCard(
              item = item,
              accentColor = spaceAccent,
              currencySymbol = safeCurrency,
              canCheckOff = canCheckOffWish,
              canEditOrDelete = canEditOrDelete,
              onTogglePurchased = { onTogglePurchased(item) },
              onEdit = {
                if (canEditOrDelete) {
                  editingItem = item
                  showEditorDialog = true
                }
              },
              onDelete = {
                if (canEditOrDelete) {
                  onDeleteWishlistItem(item.id)
                }
              },
              onTrackInFinance = onTrackInFinance
            )
          }
        }
      }

      item(key = "wishlist_bottom_spacer") {
        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }

  if (showEditorDialog) {
    WishlistItemEditorDialog(
      space = space,
      existing = editingItem,
      currencySymbol = safeCurrency,
      currentUserUid = currentUserUid,
      activeMemberName = activeMemberName,
      onDismiss = { showEditorDialog = false },
      onSave = { updated ->
        onSaveWishlistItem(updated)
        showEditorDialog = false
      },
      onDelete = editingItem?.let { target ->
        {
          onDeleteWishlistItem(target.id)
          showEditorDialog = false
        }
      }
    )
  }
}

@Composable
private fun WishlistHeroSummaryCard(
  space: SpaceWorkspace,
  accentColor: Color,
  liveSpaceSummaryText: String,
  toBuyCount: Int,
  purchasedCount: Int,
  estimatedToBuyCents: Int,
  currencySymbol: String,
  visibilityFilter: WishlistVisibilityFilter,
  onSelectVisibility: (WishlistVisibilityFilter) -> Unit,
  onOpenFinanceBuyVsSave: (() -> Unit)? = null
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = accentColor.copy(alpha = 0.14f),
          modifier = Modifier.size(44.dp)
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Default.AutoAwesome,
              contentDescription = null,
              tint = accentColor,
              modifier = Modifier.size(22.dp)
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${space.title} Wishlist",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = liveSpaceSummaryText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        WishlistStatPill(
          label = "To Buy",
          value = toBuyCount.toString(),
          accent = accentColor,
          modifier = Modifier.weight(1f)
        )
        WishlistStatPill(
          label = "Purchased",
          value = purchasedCount.toString(),
          accent = adaptiveForestAccent(),
          modifier = Modifier.weight(1f)
        )
        WishlistStatPill(
          label = "Est. Total",
          value = formatWishlistPrice(estimatedToBuyCents, currencySymbol),
          accent = adaptiveHoneyAccent(),
          modifier = Modifier.weight(1f)
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        WishlistVisibilityFilter.entries.forEach { vis ->
          val selected = visibilityFilter == vis
          FilterChip(
            selected = selected,
            onClick = { onSelectVisibility(vis) },
            leadingIcon = when (vis) {
              WishlistVisibilityFilter.SHARED -> ({
                Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
              })
              WishlistVisibilityFilter.PRIVATE -> ({
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
              })
              WishlistVisibilityFilter.ALL -> null
            },
            label = { Text(vis.label) },
            modifier = Modifier.testTag("wishlist_vis_filter_${vis.name.lowercase(Locale.US)}")
          )
        }
      }

      if (onOpenFinanceBuyVsSave != null) {
        OutlinedButton(
          onClick = onOpenFinanceBuyVsSave,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("btn_wishlist_open_finance_buy_vs_save"),
          shape = RoundedCornerShape(12.dp)
        ) {
          Icon(
            imageVector = Icons.Default.AccountBalanceWallet,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Open Buy-vs-Save & Finance Milestones", fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}

@Composable
private fun WishlistStatPill(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall.copy(fontFamily = FrauncesFontFamily),
        fontWeight = FontWeight.Bold,
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiWishlistAuditCard(
  space: SpaceWorkspace,
  accentColor: Color,
  aiState: SpaceWishlistAiState,
  currencySymbol: String,
  selectedPillars: Set<WishlistGoalPillar>,
  customFocus: String,
  canSaveToWishlist: Boolean,
  createLockReason: String,
  onTogglePillar: (WishlistGoalPillar) -> Unit,
  onCustomFocusChange: (String) -> Unit,
  onRunAudit: () -> Unit,
  onSaveSuggestion: (AiWishlistSuggestion, Boolean) -> Unit,
  onDismissSuggestion: (String) -> Unit
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
    ),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(
          imageVector = Icons.Default.AutoAwesome,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(20.dp)
        )
        Text(
          text = "AI Space Audit",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )
      }

      Text(
        text = "Audits your live ${space.title.lowercase(Locale.US)} records to recommend tailored upgrades with concrete reasons.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        WishlistGoalPillar.entries.forEach { pillar ->
          val selected = pillar in selectedPillars
          FilterChip(
            selected = selected,
            onClick = { onTogglePillar(pillar) },
            leadingIcon = {
              Icon(
                imageVector = pillarIcon(pillar),
                contentDescription = null,
                modifier = Modifier.size(16.dp)
              )
            },
            label = { Text(pillar.shortLabel) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = pillarAccentColor(pillar).copy(alpha = 0.18f),
              selectedLabelColor = MaterialTheme.colorScheme.onSurface,
              selectedLeadingIconColor = pillarAccentColor(pillar)
            ),
            modifier = Modifier.testTag("ai_pillar_chip_${pillar.name.lowercase(Locale.US)}")
          )
        }
      }

      OutlinedTextField(
        value = customFocus,
        onValueChange = onCustomFocusChange,
        label = { Text("Optional focus (e.g., under ${currencySymbol}30, minimalist, small space)") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("ai_wishlist_focus_input"),
        shape = RoundedCornerShape(14.dp)
      )

      val isLoading = aiState is SpaceWishlistAiState.Loading
      Button(
        onClick = onRunAudit,
        enabled = !isLoading,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("run_ai_wishlist_audit_button"),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary
        )
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text("Auditing ${space.title}...")
        } else {
          Icon(
            imageVector = if (aiState is SpaceWishlistAiState.Success) Icons.Default.Refresh else Icons.Default.AutoAwesome,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            if (aiState is SpaceWishlistAiState.Success) "Refresh AI Space Audit"
            else "Run AI Space Audit"
          )
        }
      }

      when (aiState) {
        is SpaceWishlistAiState.Idle -> Unit

        is SpaceWishlistAiState.Loading -> {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.5.dp,
                color = accentColor
              )
              Text(
                text = aiState.auditProgressMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
          }
        }

        is SpaceWishlistAiState.Error -> {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("ai_wishlist_error_card"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.errorContainer
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.ErrorOutline,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.size(20.dp)
                )
                Text(
                  text = "AI Audit Unavailable",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onErrorContainer
                )
              }
              Text(
                text = aiState.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
              )
              OutlinedButton(
                onClick = onRunAudit,
                modifier = Modifier.heightIn(min = 44.dp)
              ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Retry Audit")
              }
            }
          }
        }

        is SpaceWishlistAiState.Success -> {
          if (aiState.suggestions.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            Text(
              text = aiState.auditHeadline,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              aiState.suggestions.forEach { suggestion ->
                AiSuggestionCard(
                  suggestion = suggestion,
                  currencySymbol = currencySymbol,
                  canSaveToWishlist = canSaveToWishlist,
                  createLockReason = createLockReason,
                  onSaveShared = { onSaveSuggestion(suggestion, false) },
                  onSavePrivate = { onSaveSuggestion(suggestion, true) },
                  onDismiss = { onDismissSuggestion(suggestion.id) }
                )
              }
            }
          } else {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surface
            ) {
              Text(
                text = "You've reviewed all recommendations from this audit. Tap Refresh AI Space Audit anytime for new picks.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp)
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiSuggestionCard(
  suggestion: AiWishlistSuggestion,
  currencySymbol: String,
  canSaveToWishlist: Boolean,
  createLockReason: String,
  onSaveShared: () -> Unit,
  onSavePrivate: () -> Unit,
  onDismiss: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("ai_suggestion_card_${suggestion.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = suggestion.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            WishlistBadgeChip(
              text = suggestion.categoryTag,
              bgColor = MaterialTheme.colorScheme.surfaceVariant,
              textColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PriorityBadgeChip(priority = suggestion.priority)
            if (suggestion.estimatedCostCents > 0) {
              WishlistBadgeChip(
                text = formatWishlistPrice(suggestion.estimatedCostCents, currencySymbol),
                bgColor = MaterialTheme.colorScheme.secondaryContainer,
                textColor = MaterialTheme.colorScheme.onSecondaryContainer
              )
            }
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(48.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Dismiss suggestion",
            tint = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        suggestion.goalPillars.forEach { pillar ->
          GoalPillarPill(pillar = pillar)
        }
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
      ) {
        Column(
          modifier = Modifier.padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Text(
            text = "Why this fits your space",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = suggestion.rationale.ifBlank { "Closes an optimization gap found in your live space data." },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
          )
          if (suggestion.evidenceTag.isNotBlank()) {
            Text(
              text = "Audit signal: ${suggestion.evidenceTag}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilledTonalButton(
          onClick = onSaveShared,
          enabled = canSaveToWishlist,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("save_shared_suggestion_${suggestion.id}"),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        ) {
          Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Save Shared", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = onSavePrivate,
          enabled = canSaveToWishlist,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("save_private_suggestion_${suggestion.id}"),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        ) {
          Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Save Private", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
      if (!canSaveToWishlist) {
        Text(
          text = createLockReason,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedWishlistItemCard(
  item: WishlistItem,
  accentColor: Color,
  currencySymbol: String,
  canCheckOff: Boolean,
  canEditOrDelete: Boolean,
  onTogglePurchased: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onTrackInFinance: ((WishlistItem) -> Unit)? = null
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable(enabled = canEditOrDelete, onClick = onEdit)
      .testTag("wishlist_item_card_${item.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (item.purchased) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
      } else {
        MaterialTheme.colorScheme.surface
      }
    ),
    border = BorderStroke(
      width = 1.dp,
      color = if (item.purchased) {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
      } else {
        MaterialTheme.colorScheme.outlineVariant
      }
    )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        IconButton(
          onClick = onTogglePurchased,
          enabled = canCheckOff,
          modifier = Modifier
            .size(48.dp)
            .testTag("wishlist_check_${item.id}")
        ) {
          Icon(
            imageVector = if (item.purchased) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = if (item.purchased) "Mark as not purchased" else "Mark as purchased",
            tint = if (!canCheckOff) {
              MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            } else if (item.purchased) {
              adaptiveForestAccent()
            } else {
              accentColor
            },
            modifier = Modifier.size(26.dp)
          )
        }

        Column(
          modifier = Modifier
            .weight(1f)
            .padding(top = 6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (item.purchased) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            textDecoration = if (item.purchased) TextDecoration.LineThrough else TextDecoration.None
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            WishlistBadgeChip(
              text = item.categoryTag,
              bgColor = MaterialTheme.colorScheme.surfaceVariant,
              textColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PriorityBadgeChip(priority = item.priority)
            if (item.estimatedCostCents > 0) {
              WishlistBadgeChip(
                text = formatWishlistPrice(item.estimatedCostCents, currencySymbol),
                bgColor = MaterialTheme.colorScheme.secondaryContainer,
                textColor = MaterialTheme.colorScheme.onSecondaryContainer
              )
            }
            WishlistBadgeChip(
              text = if (item.isPrivate) "Private" else "Shared",
              bgColor = if (item.isPrivate) {
                adaptivePlumAccent().copy(alpha = 0.18f)
              } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
              },
              textColor = if (item.isPrivate) adaptivePlumAccent() else MaterialTheme.colorScheme.onPrimaryContainer,
              icon = if (item.isPrivate) Icons.Default.Lock else Icons.Default.Groups
            )
            if (item.aiSuggested) {
              WishlistBadgeChip(
                text = "AI Pick",
                bgColor = accentColor.copy(alpha = 0.16f),
                textColor = accentColor,
                icon = Icons.Default.AutoAwesome
              )
            }
            OwnershipLockBadge(
              createdByName = item.effectiveCreatedByName,
              canEditOrDelete = canEditOrDelete
            )
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            item.goalPillars.forEach { pillar ->
              GoalPillarPill(pillar = pillar)
            }
          }

          if (item.rationale.isNotBlank()) {
            Text(
              text = item.rationale,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis
            )
          }
          if (item.notes.isNotBlank()) {
            Text(
              text = item.notes,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        if (canEditOrDelete) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(
              onClick = onEdit,
              modifier = Modifier
                .size(48.dp)
                .testTag("wishlist_edit_${item.id}")
            ) {
              Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Edit wishlist item",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
              )
            }
            IconButton(
              onClick = onDelete,
              modifier = Modifier
                .size(48.dp)
                .testTag("wishlist_delete_${item.id}")
            ) {
              Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Delete wishlist item",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
              )
            }
          }
        }
      }
      if (!item.purchased && onTrackInFinance != null) {
        FilledTonalButton(
          onClick = { onTrackInFinance(item) },
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("wishlist_fund_finance_${item.id}"),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
          Icon(
            imageVector = Icons.Filled.AccountBalanceWallet,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Fund in Finance (Buy-vs-Save)", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WishlistItemEditorDialog(
  space: SpaceWorkspace,
  existing: WishlistItem?,
  currencySymbol: String,
  currentUserUid: String,
  activeMemberName: String,
  onDismiss: () -> Unit,
  onSave: (WishlistItem) -> Unit,
  onDelete: (() -> Unit)?
) {
  var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
  var categoryTag by remember(existing) {
    mutableStateOf(
      existing?.categoryTag ?: when (space) {
        SpaceWorkspace.KITCHEN -> "Pantry Organization"
        SpaceWorkspace.CHORES -> "Cleaning Tool"
        SpaceWorkspace.WARDROBE -> "Closet Upgrade"
        SpaceWorkspace.BODY_CARE -> "Self-Care Essential"
        SpaceWorkspace.LIBRARY_GROWTH -> "Book & Study Upgrade"
        SpaceWorkspace.FINANCE -> "Financial Tool & Upgrade"
      }
    )
  }
  var selectedPillars by remember(existing) {
    mutableStateOf(
      existing?.goalPillars?.toSet()?.ifEmpty { setOf(WishlistGoalPillar.ORGANIZATION) }
        ?: setOf(WishlistGoalPillar.ORGANIZATION)
    )
  }
  var priority by remember(existing) { mutableStateOf(existing?.priority ?: WishlistPriority.HIGH_IMPACT) }
  var costText by remember(existing) {
    mutableStateOf(
      existing?.estimatedCostCents?.takeIf { it > 0 }?.let {
        String.format(Locale.US, "%.2f", it / 100.0)
      }.orEmpty()
    )
  }
  var rationale by remember(existing) { mutableStateOf(existing?.rationale.orEmpty()) }
  var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
  var isPrivate by remember(existing) { mutableStateOf(existing?.isPrivate ?: false) }

  val canChangePrivacy = existing == null ||
    existing.ownerUid.isBlank() ||
    currentUserUid.isBlank() ||
    existing.ownerUid == currentUserUid

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "Add ${space.title} Wishlist Item" else "Edit Wishlist Item",
    subtitle = "Save planned upgrades, priority & estimated cost",
    headerTrailing = if (onDelete != null) {
      {
        IconButton(
          onClick = onDelete,
          modifier = Modifier.size(48.dp)
        ) {
          Icon(
            Icons.Default.DeleteOutline,
            contentDescription = "Delete wishlist item",
            tint = MaterialTheme.colorScheme.error
          )
        }
      }
    } else null,
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save",
        onCancel = onDismiss,
        onConfirm = {
          val cents = ((costText.toDoubleOrNull() ?: 0.0) * 100.0).toInt().coerceIn(0, 10_000_000)
          val base = existing ?: WishlistItem(
            space = space,
            title = title.trim(),
            ownerMemberName = activeMemberName,
            ownerUid = currentUserUid
          )
          onSave(
            base.copy(
              space = space,
              title = title.trim(),
              categoryTag = categoryTag.trim().ifBlank { "General" },
              goalPillars = selectedPillars.toList(),
              priority = priority,
              estimatedCostCents = cents,
              rationale = rationale.trim(),
              notes = notes.trim(),
              isPrivate = if (canChangePrivacy) isPrivate else base.isPrivate
            )
          )
        },
        confirmEnabled = title.trim().isNotEmpty(),
        confirmTestTag = "wishlist_editor_save_button"
      )
    }
  ) {
    OutlinedTextField(
      value = title,
      onValueChange = { title = it.take(140) },
      label = { Text("Item Name *") },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("wishlist_editor_title"),
      shape = RoundedCornerShape(14.dp)
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      OutlinedTextField(
        value = categoryTag,
        onValueChange = { categoryTag = it.take(60) },
        label = { Text("Category") },
        singleLine = true,
        modifier = Modifier.weight(1.2f),
        shape = RoundedCornerShape(14.dp)
      )
      OutlinedTextField(
        value = costText,
        onValueChange = { raw ->
          costText = raw.filter { it.isDigit() || it == '.' }.take(9)
        },
        label = { Text("Est. Price ($currencySymbol)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(0.8f),
        shape = RoundedCornerShape(14.dp)
      )
    }

    Text(
      text = "Goal Pillars",
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      WishlistGoalPillar.entries.forEach { pillar ->
        val selected = pillar in selectedPillars
        FilterChip(
          selected = selected,
          onClick = {
            selectedPillars = if (selected) {
              if (selectedPillars.size > 1) selectedPillars - pillar else selectedPillars
            } else {
              selectedPillars + pillar
            }
          },
          leadingIcon = {
            Icon(pillarIcon(pillar), contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = { Text(pillar.shortLabel) }
        )
      }
    }

    Text(
      text = "Priority",
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface
    )
    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      WishlistPriority.entries.forEach { prio ->
        FilterChip(
          selected = priority == prio,
          onClick = { priority = prio },
          label = { Text(prio.displayName, maxLines = 1) }
        )
      }
    }

    OutlinedTextField(
      value = rationale,
      onValueChange = { rationale = it.take(600) },
      label = { Text("Why this helps your ${space.title.lowercase(Locale.US)}") },
      minLines = 2,
      maxLines = 4,
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp)
    )

    OutlinedTextField(
      value = notes,
      onValueChange = { notes = it.take(600) },
      label = { Text("Brand, dimensions, or shopping notes") },
      minLines = 2,
      maxLines = 3,
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp)
    )

    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Private Personal Item",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = if (!canChangePrivacy) {
              "Only the member who created this item can change its privacy."
            } else if (isPrivate) {
              "Visible only to you ($activeMemberName) on this account."
            } else {
              "Shared with all approved household members."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
          checked = isPrivate,
          enabled = canChangePrivacy,
          onCheckedChange = { isPrivate = it },
          modifier = Modifier.testTag("wishlist_editor_private_switch")
        )
      }
    }
  }
}

@Composable
private fun GoalPillarPill(pillar: WishlistGoalPillar) {
  val tint = pillarAccentColor(pillar)
  WishlistBadgeChip(
    text = pillar.shortLabel,
    bgColor = tint.copy(alpha = 0.14f),
    textColor = tint,
    icon = pillarIcon(pillar)
  )
}

@Composable
private fun PriorityBadgeChip(priority: WishlistPriority) {
  val (bg, fg) = when (priority) {
    WishlistPriority.ESSENTIAL ->
      adaptiveTerracottaAccent().copy(alpha = 0.16f) to adaptiveTerracottaAccent()
    WishlistPriority.HIGH_IMPACT ->
      adaptiveHoneyAccent().copy(alpha = 0.16f) to adaptiveHoneyAccent()
    WishlistPriority.NICE_TO_HAVE ->
      MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
  }
  WishlistBadgeChip(text = priority.displayName, bgColor = bg, textColor = fg)
}

@Composable
private fun WishlistBadgeChip(
  text: String,
  bgColor: Color,
  textColor: Color,
  icon: ImageVector? = null
) {
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = bgColor
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = textColor,
          modifier = Modifier.size(12.dp)
        )
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
          fontWeight = FontWeight.SemiBold,
          color = textColor
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun spaceAccentColor(space: SpaceWorkspace): Color = when (space) {
  SpaceWorkspace.KITCHEN -> adaptiveForestAccent()
  SpaceWorkspace.CHORES -> adaptiveHoneyAccent()
  SpaceWorkspace.WARDROBE -> adaptiveSlateAccent()
  SpaceWorkspace.BODY_CARE -> adaptivePlumAccent()
  SpaceWorkspace.LIBRARY_GROWTH -> adaptiveForestAccent()
  SpaceWorkspace.FINANCE -> adaptiveForestAccent()
}

@Composable
private fun pillarAccentColor(pillar: WishlistGoalPillar): Color = when (pillar) {
  WishlistGoalPillar.BEAUTY -> adaptivePlumAccent()
  WishlistGoalPillar.ORGANIZATION -> adaptiveSlateAccent()
  WishlistGoalPillar.EFFICIENCY -> adaptiveHoneyAccent()
  WishlistGoalPillar.EFFECTIVENESS -> adaptiveForestAccent()
}

private fun pillarIcon(pillar: WishlistGoalPillar): ImageVector = when (pillar) {
  WishlistGoalPillar.BEAUTY -> Icons.Default.AutoAwesome
  WishlistGoalPillar.ORGANIZATION -> Icons.Default.GridView
  WishlistGoalPillar.EFFICIENCY -> Icons.Default.Bolt
  WishlistGoalPillar.EFFECTIVENESS -> Icons.Default.Verified
}

private fun formatWishlistPrice(cents: Int, currencySymbol: String): String {
  if (cents <= 0) return "${currencySymbol}0"
  val whole = cents / 100
  val rem = cents % 100
  return if (rem == 0) {
    "$currencySymbol$whole"
  } else {
    "$currencySymbol${String.format(Locale.US, "%.2f", cents / 100.0)}"
  }
}
