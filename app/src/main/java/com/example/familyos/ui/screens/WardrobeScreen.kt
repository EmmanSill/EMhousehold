package com.example.familyos.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.domain.AiOutfitStylistEngine
import com.example.familyos.domain.AiOutfitSuggestion
import com.example.familyos.domain.SeasonalEssentialRequirement
import com.example.familyos.domain.SeasonalReadinessReport
import com.example.familyos.domain.WardrobeBodyCareEngine
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.InventoryMovement
import com.example.familyos.model.OutfitCanvasMode
import com.example.familyos.model.OutfitCanvasPlacement
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.WardrobeCapsule
import com.example.familyos.model.WardrobeCategory
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WardrobeSeason
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.ui.components.GovernanceActionBanner
import com.example.familyos.ui.components.HouseholdInventorySpace
import com.example.familyos.ui.components.InteractiveOutfitCanvasBoard
import com.example.familyos.ui.components.OwnershipLockBadge
import com.example.familyos.ui.components.SanctuarySectionHeader
import com.example.familyos.ui.components.SpaceInventoryAdapters
import com.example.familyos.ui.components.SpaceInventoryVisualStore
import com.example.familyos.ui.components.SpaceInventoryWorkspace
import com.example.familyos.ui.components.VerticalOutfitFigurePreview
import com.example.familyos.ui.components.rememberResponsiveListPadding
import com.example.familyos.ui.components.rememberResponsiveMetrics
import com.example.familyos.ui.components.responsiveScreenContainer
import com.example.ui.theme.adaptiveForestAccent
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptivePlumAccent
import com.example.ui.theme.adaptiveSageAccent
import com.example.ui.theme.adaptiveSlateAccent
import com.example.ui.theme.adaptiveTerracottaAccent
import com.example.ui.theme.moodHeroAccent
import com.example.ui.theme.moodHeroAccentSoft
import com.example.ui.theme.moodHeroDeepSurface
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroSurface
import java.util.UUID
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WardrobeScreen(
  items: List<WardrobeItem>,
  outfits: List<OutfitPlan>,
  capsules: List<WardrobeCapsule>,
  familyMembers: List<FamilyMember>,
  activePerson: FamilyMember?,
  activePersonName: String,
  todayDate: String,
  onSaveItem: (WardrobeItem) -> Unit,
  onDeleteItem: (String) -> Unit,
  onToggleFavorite: (WardrobeItem) -> Unit,
  onTogglePrivacy: (WardrobeItem) -> Unit,
  onResetWashItemsToClean: (List<WardrobeItem>) -> Unit,
  onSendWashLoadToChores: (List<WardrobeItem>) -> Unit,
  onSaveOutfit: (OutfitPlan) -> Unit,
  onDeleteOutfit: (String) -> Unit,
  onMarkOutfitWorn: (OutfitPlan) -> Unit,
  onSaveCapsule: (WardrobeCapsule) -> Unit,
  onDeleteCapsule: (String) -> Unit,
  onToggleCapsuleItemPacked: (WardrobeCapsule, String) -> Unit,
  onToggleCapsuleChecklistEntry: (WardrobeCapsule, String) -> Unit,
  onOpenChoresSpace: () -> Unit = {},
  onPushItemToShopping: (WardrobeItem) -> Unit = {},
  onPushSeasonalEssentialToShopping: (WardrobeSeason, SeasonalEssentialRequirement) -> Unit = { _, _ -> },
  onSendAllWashOrCareToShopping: () -> Unit = {
    onSendWashLoadToChores(items.filter { it.status == GarmentStatus.IN_WASH })
  },
  householdName: String = "Family Sanctuary",
  movements: List<InventoryMovement> = emptyList(),
  externalSubTab: Int? = null,
  onSubTabChanged: ((Int) -> Unit)? = null,
  defaultMaxWearsBeforeWash: Int = 2,
  defaultIsPrivate: Boolean = false,
  openAddGarmentTrigger: Boolean = false,
  onConsumedOpenAddGarmentTrigger: () -> Unit = {},
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(isFoundingCreator = true),
  onOpenOutfitPlanner: () -> Unit = {},
  onQuickPrint: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val metrics = rememberResponsiveMetrics()
  val scope = rememberCoroutineScope()
  val canCreateWardrobe = actorGovernance.canCreate(GovernanceSpace.WARDROBE)
  val canCheckOffWardrobe = actorGovernance.canCheckOff(GovernanceSpace.WARDROBE)
  val canCreateChores = actorGovernance.canCreate(GovernanceSpace.CHORES)
  val canCreateKitchen = actorGovernance.canCreate(GovernanceSpace.KITCHEN)

  var selectedSubTab by rememberSaveable { mutableIntStateOf(externalSubTab?.coerceIn(0, 3) ?: 0) }
  LaunchedEffect(externalSubTab) {
    if (externalSubTab != null && externalSubTab in 0..3 && selectedSubTab != externalSubTab) {
      selectedSubTab = externalSubTab
    }
  }

  var selectedSeasonFilter by remember { mutableStateOf<WardrobeSeason?>(null) }
  var readinessChecklistSeason by remember { mutableStateOf(WardrobeSeason.SPRING) }
  var selectedCategoryFilter by remember { mutableStateOf<WardrobeCategory?>(null) }
  var selectedMemberFilterId by remember { mutableStateOf<String?>(null) }
  var showFavoritesOnly by remember { mutableStateOf(false) }

  var showAddEditItemDialog by remember { mutableStateOf(false) }
  var editingItem by remember { mutableStateOf<WardrobeItem?>(null) }
  var prefillCategory by remember { mutableStateOf<WardrobeCategory?>(null) }
  var prefillSeason by remember { mutableStateOf<WardrobeSeason?>(null) }

  LaunchedEffect(openAddGarmentTrigger) {
    if (openAddGarmentTrigger) {
      if (canCreateWardrobe) {
        editingItem = null
        prefillCategory = null
        prefillSeason = null
        showAddEditItemDialog = true
      }
      onConsumedOpenAddGarmentTrigger()
    }
  }

  var showAddEditOutfitDialog by remember { mutableStateOf(false) }
  var editingOutfit by remember { mutableStateOf<OutfitPlan?>(null) }

  var showAddEditCapsuleDialog by remember { mutableStateOf(false) }
  var editingCapsule by remember { mutableStateOf<WardrobeCapsule?>(null) }

  val washItems = remember(items) { items.filter { it.status == GarmentStatus.IN_WASH } }
  val repairItems = remember(items) { items.filter { it.status == GarmentStatus.NEEDS_REPAIR } }
  val privateCount = remember(items, outfits, capsules) {
    items.count { it.isPrivate } + outfits.count { it.isPrivate } + capsules.count { it.isPrivate }
  }

  val filteredItems = remember(
    items,
    selectedSeasonFilter,
    selectedCategoryFilter,
    selectedMemberFilterId,
    showFavoritesOnly
  ) {
    val seasonFilter = selectedSeasonFilter
    items.filter { item ->
      val matchSeason = seasonFilter == null ||
        WardrobeBodyCareEngine.itemMatchesSeason(item, seasonFilter)
      val matchCat = selectedCategoryFilter == null || item.category == selectedCategoryFilter
      val matchMember = selectedMemberFilterId == null || item.ownerMemberId == selectedMemberFilterId
      val matchFav = !showFavoritesOnly || item.isFavorite
      matchSeason && matchCat && matchMember && matchFav
    }.sortedWith(compareByDescending<WardrobeItem> { it.isFavorite }.thenBy { it.name })
  }

  val itemById = remember(items) { items.associateBy { it.id } }

  val seasonalReadinessReport = remember(items, readinessChecklistSeason, selectedMemberFilterId, familyMembers) {
    val memberLabel = familyMembers.firstOrNull { it.id == selectedMemberFilterId }?.name ?: "Household"
    WardrobeBodyCareEngine.evaluateSeasonalReadiness(
      items = items,
      season = readinessChecklistSeason,
      memberIdFilter = selectedMemberFilterId,
      memberName = memberLabel
    )
  }

  // Interactive Outfit Canvas & AI Stylist State for Tab 1 (Outfits & Studio)
  var studioSeason by remember { mutableStateOf(WardrobeSeason.SPRING) }
  var studioWeather by remember { mutableStateOf(AiOutfitStylistEngine.WEATHER_PRESETS.first()) }
  var studioOccasion by remember { mutableStateOf(AiOutfitStylistEngine.OCCASION_PRESETS.first()) }
  var studioCanvasMode by remember { mutableStateOf(OutfitCanvasMode.HEAD_TO_TOE_SLOTS) }
  var studioPlacements by remember { mutableStateOf<List<OutfitCanvasPlacement>>(emptyList()) }
  var hasInitializedStudioCanvas by remember { mutableStateOf(false) }
  LaunchedEffect(items) {
    val validIds = items.map { it.id }.toSet()
    if (!hasInitializedStudioCanvas && items.isNotEmpty()) {
      studioPlacements = AiOutfitStylistEngine.buildPlacementsForItems(
        items = items.filter { it.isWearableNow }.ifEmpty { items }.take(4),
        mode = studioCanvasMode
      )
      hasInitializedStudioCanvas = true
    } else if (hasInitializedStudioCanvas) {
      val pruned = studioPlacements.filter { it.itemId in validIds }
      if (pruned.size != studioPlacements.size) {
        studioPlacements = pruned
      }
    }
  }
  var studioOutfitTitle by remember { mutableStateOf("") }
  var studioAiRationale by remember { mutableStateOf("") }
  var aiSuggestions by remember { mutableStateOf<List<AiOutfitSuggestion>>(emptyList()) }
  var aiCycleIndex by remember { mutableIntStateOf(0) }
  LaunchedEffect(studioSeason, studioWeather, studioOccasion, items.isEmpty()) {
    aiCycleIndex = 0
    aiSuggestions = AiOutfitStylistEngine.generateDeterministicOutfitSetups(
      items = items,
      season = studioSeason,
      weatherTag = studioWeather,
      occasion = studioOccasion,
      memberId = activePerson?.id.orEmpty(),
      memberName = activePersonName.ifBlank { "Household" }
    )
  }
  var isAiStylistLoading by remember { mutableStateOf(false) }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .responsiveScreenContainer()
        .testTag("wardrobe_screen_list"),
      contentPadding = rememberResponsiveListPadding(hasFabOrStickyBottom = false),
      verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
    ) {
      item(key = "wardrobe_hero") {
        val recentlyWornCount = remember(items) { items.count { it.totalWearCount > 0 } }
        val unusedGarmentCount = remember(items) { items.count { it.totalWearCount == 0 } }
        WardrobeSanctuaryHeroCard(
          totalGarments = items.size,
          inWashCount = washItems.size,
          outfitCount = outfits.size,
          privateCount = privateCount,
          recentlyWornCount = recentlyWornCount,
          unusedCount = unusedGarmentCount,
          onOpenOutfitPlanner = onOpenOutfitPlanner,
          onAddItem = {
            editingItem = null
            prefillCategory = null
            prefillSeason = null
            showAddEditItemDialog = true
          },
          onAddOutfit = {
            editingOutfit = null
            showAddEditOutfitDialog = true
          },
          onAddCapsule = {
            editingCapsule = null
            showAddEditCapsuleDialog = true
          },
          onQuickPrint = onQuickPrint,
          canCreate = canCreateWardrobe
        )
      }

      item(key = "wardrobe_subtabs") {
        val tabs = listOf(
          0 to "Closet",
          1 to "Outfits & Studio",
          2 to "Capsules",
          3 to if (washItems.isNotEmpty()) "Wash (${washItems.size})" else "Care & Wash"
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
                .testTag("wardrobe_tab_$idx"),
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

      if (!canCreateWardrobe || !canCheckOffWardrobe) {
        item(key = "wardrobe_governance_banner") {
          val msg = when {
            !canCreateWardrobe && !canCheckOffWardrobe ->
              "Read-only Wardrobe access (${actorGovernance.roleBadgeLabel}). You can browse closets, outfits & capsules."
            !canCreateWardrobe ->
              "Check-off mode (${actorGovernance.roleBadgeLabel}). You can log outfits worn, pack capsules & update wash status, while adding or editing items is restricted."
            else ->
              "Wardrobe wash & wear updates are paused for ${actorGovernance.roleBadgeLabel}."
          }
          GovernanceActionBanner(message = msg)
        }
      }

      when (selectedSubTab) {
        0 -> {
          // Seasonal Readiness Checklist Card (Clothes, Caps, Scarfs, Pants, Dresses, Outerwear, Shoes needed per season)
          item(key = "wardrobe_seasonal_readiness_card") {
            SeasonalReadinessChecklistCard(
              report = seasonalReadinessReport,
              selectedSeason = readinessChecklistSeason,
              onSelectSeason = { season ->
                readinessChecklistSeason = season
              },
              onFilterClosetBySeasonAndCategory = { season, category ->
                selectedSeasonFilter = season
                selectedCategoryFilter = category
              },
              onAddMissingGarment = { season, req ->
                editingItem = null
                prefillCategory = req.category
                prefillSeason = season
                showAddEditItemDialog = true
              },
              onPushMissingToShopping = { season, req ->
                onPushSeasonalEssentialToShopping(season, req)
              },
              canCreateWardrobe = canCreateWardrobe,
              canCreateKitchen = canCreateKitchen
            )
          }

          item(key = "wardrobe_space_inventory_workspace") {
            var visualMetaVersion by remember { mutableIntStateOf(0) }
            val wardrobeEntries = remember(filteredItems, visualMetaVersion) {
              filteredItems.map { garment ->
                val meta = SpaceInventoryVisualStore.load(context, HouseholdInventorySpace.WARDROBE, garment.id)
                SpaceInventoryAdapters.mapWardrobeItem(garment, meta)
              }
            }
            SpaceInventoryWorkspace(
              space = HouseholdInventorySpace.WARDROBE,
              householdName = householdName,
              entries = wardrobeEntries,
              movements = movements,
              canCreate = canCreateWardrobe,
              canCheckOff = canCheckOffWardrobe,
              canSendToShoppingList = canCreateKitchen,
              canEditOrDeleteItem = { id ->
                items.firstOrNull { it.id == id }?.let {
                  actorGovernance.canEditOrDelete(
                    it.effectiveCreatedByUid,
                    it.effectiveCreatedByMemberId,
                    it.effectiveCreatedByName
                  )
                } ?: false
              },
              onAddNewItem = {
                editingItem = null
                prefillCategory = null
                prefillSeason = null
                showAddEditItemDialog = true
              },
              onEditItem = { id ->
                items.firstOrNull { it.id == id }?.let { found ->
                  editingItem = found
                  prefillCategory = null
                  prefillSeason = null
                  showAddEditItemDialog = true
                }
              },
              onStepDownItem = { id ->
                items.firstOrNull { it.id == id }?.let { garment ->
                  val nextWear = garment.wearCountSinceWash + 1
                  val nextStatus = if (nextWear >= garment.maxWearsBeforeWash) {
                    GarmentStatus.IN_WASH
                  } else {
                    GarmentStatus.WORN
                  }
                  onSaveItem(
                    garment.copy(
                      wearCountSinceWash = nextWear,
                      totalWearCount = garment.totalWearCount + 1,
                      status = nextStatus
                    )
                  )
                }
              },
              onStepUpItem = { id ->
                items.firstOrNull { it.id == id }?.let { garment ->
                  onResetWashItemsToClean(listOf(garment))
                }
              },
              onDeleteItem = { id -> onDeleteItem(id) },
              onSendSingleToCart = { id ->
                items.firstOrNull { it.id == id }?.let { garment ->
                  onPushItemToShopping(garment)
                }
              },
              onSendAllLowToCart = {
                if (canCreateChores) {
                  onSendAllWashOrCareToShopping()
                }
              },
              onUpdateVisualMeta = { _, _, _, _, _ ->
                visualMetaVersion++
              },
              topFilterSlot = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  // Season filter row
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "filter_season_all") {
                      FilterChip(
                        selected = selectedSeasonFilter == null,
                        onClick = { selectedSeasonFilter = null },
                        label = { Text("All Seasons", style = MaterialTheme.typography.labelMedium) }
                      )
                    }
                    items(WardrobeSeason.entries, key = { it.name }) { season ->
                      FilterChip(
                        selected = selectedSeasonFilter == season,
                        onClick = {
                          selectedSeasonFilter = if (selectedSeasonFilter == season) null else season
                        },
                        label = { Text(season.displayName, style = MaterialTheme.typography.labelMedium) }
                      )
                    }
                  }

                  // Member & Favorites filter row
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "filter_member_all") {
                      FilterChip(
                        selected = selectedMemberFilterId == null,
                        onClick = { selectedMemberFilterId = null },
                        label = { Text("All Closets", style = MaterialTheme.typography.labelMedium) }
                      )
                    }
                    items(familyMembers, key = { it.id }) { member ->
                      FilterChip(
                        selected = selectedMemberFilterId == member.id,
                        onClick = {
                          selectedMemberFilterId = if (selectedMemberFilterId == member.id) null else member.id
                        },
                        label = { Text(member.name, style = MaterialTheme.typography.labelMedium) }
                      )
                    }
                    item(key = "filter_fav") {
                      FilterChip(
                        selected = showFavoritesOnly,
                        onClick = { showFavoritesOnly = !showFavoritesOnly },
                        label = { Text("Favorites", style = MaterialTheme.typography.labelMedium) }
                      )
                    }
                  }

                  // Category filter row (Clothes, Caps, Scarfs, Pants, Dresses, Shoes, Outerwear)
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "filter_cat_all") {
                      FilterChip(
                        selected = selectedCategoryFilter == null,
                        onClick = { selectedCategoryFilter = null },
                        label = { Text("All Categories", style = MaterialTheme.typography.labelMedium) }
                      )
                    }
                    items(WardrobeCategory.entries, key = { it.name }) { cat ->
                      FilterChip(
                        selected = selectedCategoryFilter == cat,
                        onClick = {
                          selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat
                        },
                        label = { Text(cat.displayName, style = MaterialTheme.typography.labelMedium) }
                      )
                    }
                  }
                }
              }
            )
          }
        }

        1 -> {
          // 1. AI Outfit Stylist & Interactive Drag-and-Drop Transparent Cutout Studio
          item(key = "wardrobe_interactive_outfit_studio") {
            OutfitStudioWorkspaceCard(
              closetItems = items,
              itemById = itemById,
              studioSeason = studioSeason,
              onSeasonChange = { studioSeason = it },
              studioWeather = studioWeather,
              onWeatherChange = { studioWeather = it },
              studioOccasion = studioOccasion,
              onOccasionChange = { studioOccasion = it },
              canvasMode = studioCanvasMode,
              onCanvasModeChange = { studioCanvasMode = it },
              placements = studioPlacements,
              onPlacementsChange = { studioPlacements = it },
              outfitTitle = studioOutfitTitle,
              onOutfitTitleChange = { studioOutfitTitle = it },
              aiRationale = studioAiRationale,
              aiSuggestions = aiSuggestions,
              isAiLoading = isAiStylistLoading,
              onGenerateAiSuggestions = {
                if (!isAiStylistLoading) {
                  scope.launch {
                    isAiStylistLoading = true
                    val generated = AiOutfitStylistEngine.generateAiOutfitSetups(
                      items = items,
                      season = studioSeason,
                      weatherTag = studioWeather,
                      occasion = studioOccasion,
                      memberId = activePerson?.id.orEmpty(),
                      memberName = activePersonName.ifBlank { "Household" }
                    )
                    aiSuggestions = generated
                    aiCycleIndex = 0
                    val top = generated.firstOrNull()
                    if (top != null) {
                      studioOutfitTitle = top.title
                      studioAiRationale = top.rationale
                      val resolved = top.itemIds.mapNotNull { itemById[it] }
                      studioPlacements = AiOutfitStylistEngine.buildPlacementsForItems(resolved, studioCanvasMode)
                    }
                    isAiStylistLoading = false
                  }
                }
              },
              onLoadSuggestionToCanvas = { suggestion ->
                studioOutfitTitle = suggestion.title
                studioAiRationale = suggestion.rationale
                val resolved = suggestion.itemIds.mapNotNull { itemById[it] }
                studioPlacements = AiOutfitStylistEngine.buildPlacementsForItems(resolved, studioCanvasMode)
              },
              onCycleAiAutoAssemble = {
                if (aiSuggestions.isNotEmpty()) {
                  val picked = aiSuggestions[aiCycleIndex % aiSuggestions.size]
                  aiCycleIndex = (aiCycleIndex + 1) % aiSuggestions.size
                  studioOutfitTitle = picked.title
                  studioAiRationale = picked.rationale
                  val resolved = picked.itemIds.mapNotNull { itemById[it] }
                  studioPlacements = AiOutfitStylistEngine.buildPlacementsForItems(resolved, studioCanvasMode)
                }
              },
              onSaveSuggestionDirectly = { suggestion ->
                onSaveOutfit(suggestion.toOutfitPlan(todayDate, studioCanvasMode))
              },
              onSaveCanvasOutfit = {
                val chosenIds = studioPlacements.map { it.itemId }.distinct()
                val placedGarments = chosenIds.mapNotNull { itemById[it] }
                val (harmonyScore, harmonyBadge) = AiOutfitStylistEngine.scoreColorHarmony(placedGarments)
                val finalTitle = studioOutfitTitle.trim().ifBlank {
                  "${studioSeason.displayName} $studioOccasion Look"
                }
                val newOutfit = OutfitPlan(
                  id = "w_outfit_${UUID.randomUUID().toString().take(8)}",
                  dateString = todayDate,
                  memberId = activePerson?.id.orEmpty(),
                  memberName = activePersonName.ifBlank { "Household" },
                  title = finalTitle,
                  occasion = studioOccasion,
                  weatherTag = studioWeather,
                  itemIds = chosenIds,
                  notes = studioAiRationale.ifBlank { "Assembled on Interactive Outfit Canvas" },
                  season = studioSeason,
                  canvasMode = studioCanvasMode,
                  canvasPlacements = studioPlacements,
                  colorHarmonyNote = "$harmonyBadge ($harmonyScore% Harmony)",
                  aiStylistRationale = studioAiRationale
                )
                onSaveOutfit(newOutfit)
                studioOutfitTitle = ""
              },
              canCreate = canCreateWardrobe
            )
          }

          item(key = "wardrobe_outfits_header") {
            SanctuarySectionHeader(
              title = "Planned Outfits (${outfits.size})",
              subtitle = "Tap any outfit to edit on the outfit canvas, or log as worn to update laundry counts",
              actionLabel = if (canCreateWardrobe) "Full Dialog Builder" else null,
              onAction = if (canCreateWardrobe) {
                {
                  editingOutfit = null
                  showAddEditOutfitDialog = true
                }
              } else null
            )
          }

          if (outfits.isEmpty()) {
            item(key = "wardrobe_outfits_empty") {
              EmptySpacePromptCard(
                icon = Icons.Default.Style,
                title = "No outfits planned",
                subtitle = "Drag and drop garments above or let the AI Stylist suggest a head-to-toe look.",
                actionLabel = if (canCreateWardrobe) "Plan Outfit" else "",
                actionTag = "btn_empty_plan_outfit",
                onAction = if (canCreateWardrobe) {
                  {
                    editingOutfit = null
                    showAddEditOutfitDialog = true
                  }
                } else null
              )
            }
          } else {
            items(outfits, key = { it.id }) { outfit ->
              val canEditOutfit = actorGovernance.canEditOrDelete(
                outfit.effectiveCreatedByUid,
                outfit.effectiveCreatedByMemberId,
                outfit.effectiveCreatedByName
              )
              OutfitPlanCard(
                outfit = outfit,
                resolvedItems = outfit.itemIds.mapNotNull { itemById[it] },
                todayDate = todayDate,
                onEdit = {
                  editingOutfit = outfit
                  showAddEditOutfitDialog = true
                },
                onLoadToCanvas = {
                  studioSeason = outfit.season
                  studioWeather = outfit.weatherTag.ifBlank { studioWeather }
                  studioOccasion = outfit.occasion.ifBlank { studioOccasion }
                  studioCanvasMode = outfit.canvasMode
                  studioOutfitTitle = outfit.title
                  studioAiRationale = outfit.aiStylistRationale
                  studioPlacements = outfit.resolvedPlacements(itemById)
                },
                onMarkWorn = { onMarkOutfitWorn(outfit) },
                canEdit = canEditOutfit,
                canCreateOnCanvas = canCreateWardrobe,
                canCheckOff = canCheckOffWardrobe
              )
            }
          }
        }

        2 -> {
          item(key = "wardrobe_capsules_header") {
            SanctuarySectionHeader(
              title = "Capsules & Packing Lists (${capsules.size})",
              subtitle = "Check off garments and travel essentials in real time across devices",
              actionLabel = if (canCreateWardrobe) "New Capsule" else null,
              onAction = if (canCreateWardrobe) {
                {
                  editingCapsule = null
                  showAddEditCapsuleDialog = true
                }
              } else null
            )
          }

          if (capsules.isEmpty()) {
            item(key = "wardrobe_capsules_empty") {
              EmptySpacePromptCard(
                icon = Icons.Default.Luggage,
                title = "No capsules or trip bags",
                subtitle = "Create a seasonal edit or family weekend packing list synced live.",
                actionLabel = if (canCreateWardrobe) "Create Capsule" else "",
                actionTag = "btn_empty_create_capsule",
                onAction = if (canCreateWardrobe) {
                  {
                    editingCapsule = null
                    showAddEditCapsuleDialog = true
                  }
                } else null
              )
            }
          } else {
            items(capsules, key = { it.id }) { capsule ->
              WardrobeCapsuleCard(
                capsule = capsule,
                itemById = itemById,
                onEdit = {
                  editingCapsule = capsule
                  showAddEditCapsuleDialog = true
                },
                onToggleItemPacked = { itemId -> onToggleCapsuleItemPacked(capsule, itemId) },
                onToggleChecklistEntry = { entry -> onToggleCapsuleChecklistEntry(capsule, entry) },
                canEdit = actorGovernance.canEditOrDelete(
                  capsule.effectiveCreatedByUid,
                  capsule.effectiveCreatedByMemberId,
                  capsule.effectiveCreatedByName
                ),
                canCheckOff = canCheckOffWardrobe
              )
            }
          }
        }

        3 -> {
          item(key = "wardrobe_wash_banner") {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(22.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Box(
                    modifier = Modifier
                      .size(44.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .background(adaptiveSlateAccent().copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(
                      imageVector = Icons.Default.LocalLaundryService,
                      contentDescription = "Laundry Basket",
                      tint = adaptiveSlateAccent()
                    )
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "${washItems.size} garment(s) awaiting laundry",
                      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                      text = "Send this wash load directly into Household Chores with smart rotation.",
                      style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    )
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Button(
                    onClick = { onSendWashLoadToChores(washItems) },
                    enabled = washItems.isNotEmpty() && canCreateChores,
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 48.dp)
                      .testTag("btn_send_wash_to_chores"),
                    colors = ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                  ) {
                    Text("Send to Chores", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  OutlinedButton(
                    onClick = { onResetWashItemsToClean(washItems) },
                    enabled = washItems.isNotEmpty() && canCheckOffWardrobe,
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 48.dp)
                      .testTag("btn_mark_all_clean")
                  ) {
                    Text("Mark All Clean", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
                if (washItems.isNotEmpty() && actorGovernance.canView(GovernanceSpace.CHORES)) {
                  TextButtonRow(
                    label = "Open Chores Board",
                    onClick = onOpenChoresSpace
                  )
                }
              }
            }
          }

          if (washItems.isNotEmpty()) {
            item(key = "wardrobe_in_wash_header") {
              SanctuarySectionHeader(
                title = "In Laundry Basket (${washItems.size})",
                subtitle = "Tap any garment to edit fabric care instructions or reset status"
              )
            }
            items(washItems, key = { "wash_${it.id}" }) { garment ->
              WardrobeCareRowCard(
                item = garment,
                badgeColor = adaptiveSlateAccent(),
                onMarkClean = { onResetWashItemsToClean(listOf(garment)) },
                onEdit = {
                  editingItem = garment
                  showAddEditItemDialog = true
                },
                canEdit = actorGovernance.canEditOrDelete(
                  garment.effectiveCreatedByUid,
                  garment.effectiveCreatedByMemberId,
                  garment.effectiveCreatedByName
                ),
                canMarkClean = canCheckOffWardrobe
              )
            }
          }

          if (repairItems.isNotEmpty()) {
            item(key = "wardrobe_repair_header") {
              SanctuarySectionHeader(
                title = "Needs Repair / Special Care (${repairItems.size})",
                subtitle = "Tailoring, stain treatment, or button fixes"
              )
            }
            items(repairItems, key = { "repair_${it.id}" }) { garment ->
              WardrobeCareRowCard(
                item = garment,
                badgeColor = adaptiveTerracottaAccent(),
                onMarkClean = { onResetWashItemsToClean(listOf(garment)) },
                onEdit = {
                  editingItem = garment
                  showAddEditItemDialog = true
                },
                canEdit = actorGovernance.canEditOrDelete(
                  garment.effectiveCreatedByUid,
                  garment.effectiveCreatedByMemberId,
                  garment.effectiveCreatedByName
                ),
                canMarkClean = canCheckOffWardrobe
              )
            }
          }

          if (washItems.isEmpty() && repairItems.isEmpty()) {
            item(key = "wardrobe_all_clean_state") {
              EmptySpacePromptCard(
                icon = Icons.Default.CheckCircle,
                title = "Laundry basket is empty",
                subtitle = "Every tracked garment is clean and ready to wear.",
                actionLabel = "Browse Closet",
                actionTag = "btn_browse_closet",
                onAction = {
                  selectedSubTab = 0
                  onSubTabChanged?.invoke(0)
                }
              )
            }
          }
        }
      }
    }
  }

  if (showAddEditItemDialog) {
    AddEditWardrobeItemDialog(
      existingItem = editingItem,
      familyMembers = familyMembers,
      defaultMember = activePerson,
      defaultMemberName = activePersonName,
      onDismiss = {
        showAddEditItemDialog = false
        prefillCategory = null
        prefillSeason = null
      },
      onSave = { item ->
        onSaveItem(item)
        showAddEditItemDialog = false
        prefillCategory = null
        prefillSeason = null
      },
      onDelete = { id ->
        onDeleteItem(id)
        showAddEditItemDialog = false
        prefillCategory = null
        prefillSeason = null
      },
      defaultMaxWearsBeforeWash = defaultMaxWearsBeforeWash,
      defaultIsPrivate = defaultIsPrivate,
      initialCategory = prefillCategory,
      initialSeason = prefillSeason
    )
  }

  if (showAddEditOutfitDialog) {
    AddEditOutfitPlanDialog(
      existingOutfit = editingOutfit,
      closetItems = items,
      familyMembers = familyMembers,
      defaultMember = activePerson,
      defaultMemberName = activePersonName,
      todayDate = todayDate,
      onDismiss = { showAddEditOutfitDialog = false },
      onSave = { outfit ->
        onSaveOutfit(outfit)
        showAddEditOutfitDialog = false
      },
      onDelete = { id ->
        onDeleteOutfit(id)
        showAddEditOutfitDialog = false
      },
      defaultIsPrivate = defaultIsPrivate
    )
  }

  if (showAddEditCapsuleDialog) {
    AddEditWardrobeCapsuleDialog(
      existingCapsule = editingCapsule,
      closetItems = items,
      familyMembers = familyMembers,
      defaultMember = activePerson,
      defaultMemberName = activePersonName,
      todayDate = todayDate,
      onDismiss = { showAddEditCapsuleDialog = false },
      onSave = { capsule ->
        onSaveCapsule(capsule)
        showAddEditCapsuleDialog = false
      },
      onDelete = { id ->
        onDeleteCapsule(id)
        showAddEditCapsuleDialog = false
      },
      defaultIsPrivate = defaultIsPrivate
    )
  }
}

/**
 * Seasonal Readiness Checklist Card:
 * Categorizes what is needed for each season (Spring, Summer, Autumn, Winter, All-Season)
 * across Clothes/Tops, Caps, Scarfs, Pants, Dresses, Outerwear, and Shoes, showing missing-item
 * alerts and 1-tap Shopping List sync.
 */
@Composable
private fun SeasonalReadinessChecklistCard(
  report: SeasonalReadinessReport,
  selectedSeason: WardrobeSeason,
  onSelectSeason: (WardrobeSeason) -> Unit,
  onFilterClosetBySeasonAndCategory: (WardrobeSeason, WardrobeCategory) -> Unit,
  onAddMissingGarment: (WardrobeSeason, SeasonalEssentialRequirement) -> Unit,
  onPushMissingToShopping: (WardrobeSeason, SeasonalEssentialRequirement) -> Unit,
  canCreateWardrobe: Boolean = true,
  canCreateKitchen: Boolean = true
) {
  var isExpanded by rememberSaveable { mutableStateOf(true) }
  val forestAccent = adaptiveForestAccent()
  val honeyAccent = adaptiveHoneyAccent()
  val terracottaAccent = adaptiveTerracottaAccent()

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("wardrobe_seasonal_readiness_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { isExpanded = !isExpanded },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "SEASONAL READINESS CHECKLIST • ${report.season.displayName.uppercase()}",
            style = MaterialTheme.typography.labelSmall.copy(
              color = forestAccent,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.8.sp
            )
          )
          Text(
            text = "${report.readinessPercent}% Ready for ${report.season.displayName} (${report.memberName})",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = if (report.missingRequirements.isEmpty()) {
              "All Clothes, Caps, Scarfs, Pants, Dresses & Shoes covered and clean."
            } else {
              "${report.missingRequirements.size} seasonal category need(s) attention or restock."
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (report.missingRequirements.isEmpty()) {
              MaterialTheme.colorScheme.onSurfaceVariant
            } else {
              terracottaAccent
            }
          )
        }
        IconButton(onClick = { isExpanded = !isExpanded }) {
          Icon(
            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = if (isExpanded) "Collapse seasonal checklist" else "Expand seasonal checklist"
          )
        }
      }

      LinearProgressIndicator(
        progress = { report.readinessPercent / 100f },
        modifier = Modifier
          .fillMaxWidth()
          .height(7.dp)
          .clip(RoundedCornerShape(4.dp)),
        color = if (report.readinessPercent >= 80) forestAccent else honeyAccent,
        trackColor = MaterialTheme.colorScheme.surfaceVariant
      )

      // Season Selector Pills
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        listOf(
          WardrobeSeason.SPRING,
          WardrobeSeason.SUMMER,
          WardrobeSeason.AUTUMN,
          WardrobeSeason.WINTER,
          WardrobeSeason.ALL_SEASON
        ).forEach { season ->
          FilterChip(
            selected = selectedSeason == season,
            onClick = { onSelectSeason(season) },
            label = { Text(season.displayName) },
            modifier = Modifier.testTag("readiness_season_chip_${season.name.lowercase()}")
          )
        }
      }

      AnimatedVisibility(visible = isExpanded) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          report.categories.forEach { catReadiness ->
            val req = catReadiness.requirement
            val satisfied = catReadiness.isSatisfied
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (satisfied) {
                forestAccent.copy(alpha = 0.08f)
              } else {
                terracottaAccent.copy(alpha = 0.08f)
              },
              border = BorderStroke(
                1.dp,
                if (satisfied) forestAccent.copy(alpha = 0.28f) else terracottaAccent.copy(alpha = 0.32f)
              ),
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  onFilterClosetBySeasonAndCategory(selectedSeason, req.category)
                }
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Icon(
                    imageVector = if (satisfied) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = if (satisfied) forestAccent else terracottaAccent,
                    modifier = Modifier.size(18.dp)
                  )
                  Column {
                    Text(
                      text = "${req.category.shortLabel}: ${req.label}",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold
                    )
                    Text(
                      text = "Owned: ${catReadiness.totalOwnedCount}/${req.recommendedCount} • Clean ready: ${catReadiness.cleanReadyCount}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }

                if (!satisfied && (canCreateWardrobe || canCreateKitchen)) {
                  Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (canCreateWardrobe) {
                      IconButton(
                        onClick = { onAddMissingGarment(selectedSeason, req) },
                        modifier = Modifier
                          .size(48.dp)
                          .testTag("btn_add_seasonal_garment_${req.category.name.lowercase()}")
                      ) {
                        Icon(
                          Icons.Default.Add,
                          contentDescription = "Add to Closet",
                          tint = forestAccent,
                          modifier = Modifier.size(20.dp)
                        )
                      }
                    }
                    if (canCreateKitchen) {
                      IconButton(
                        onClick = { onPushMissingToShopping(selectedSeason, req) },
                        modifier = Modifier
                          .size(48.dp)
                          .testTag("btn_shop_seasonal_${req.category.name.lowercase()}")
                      ) {
                        Icon(
                          Icons.Default.AddShoppingCart,
                          contentDescription = "Add Missing Essential to Shopping List",
                          tint = terracottaAccent,
                          modifier = Modifier.size(20.dp)
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Interactive Drag-and-Drop Outfit Canvas Studio + AI Outfit Stylist Workspace Card in Tab 1.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OutfitStudioWorkspaceCard(
  closetItems: List<WardrobeItem>,
  itemById: Map<String, WardrobeItem>,
  studioSeason: WardrobeSeason,
  onSeasonChange: (WardrobeSeason) -> Unit,
  studioWeather: String,
  onWeatherChange: (String) -> Unit,
  studioOccasion: String,
  onOccasionChange: (String) -> Unit,
  canvasMode: OutfitCanvasMode,
  onCanvasModeChange: (OutfitCanvasMode) -> Unit,
  placements: List<OutfitCanvasPlacement>,
  onPlacementsChange: (List<OutfitCanvasPlacement>) -> Unit,
  outfitTitle: String,
  onOutfitTitleChange: (String) -> Unit,
  aiRationale: String,
  aiSuggestions: List<AiOutfitSuggestion>,
  isAiLoading: Boolean,
  onGenerateAiSuggestions: () -> Unit,
  onLoadSuggestionToCanvas: (AiOutfitSuggestion) -> Unit,
  onCycleAiAutoAssemble: () -> Unit,
  onSaveSuggestionDirectly: (AiOutfitSuggestion) -> Unit,
  onSaveCanvasOutfit: () -> Unit,
  canCreate: Boolean = true
) {
  val plumAccent = adaptivePlumAccent()
  val forestAccent = adaptiveForestAccent()

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("wardrobe_outfit_studio_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Responsive Studio Header (wraps cleanly on narrow phones without crowding title or button)
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Column(
          modifier = Modifier.weight(1f, fill = false),
          verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
          Text(
            text = "OUTFIT CUTOUT CANVAS & AI STYLIST",
            style = MaterialTheme.typography.labelSmall.copy(
              color = plumAccent,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.9.sp
            )
          )
          Text(
            text = "Dress Vertically Head-to-Toe or Let AI Style",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
          )
        }
        Button(
          onClick = onGenerateAiSuggestions,
          enabled = !isAiLoading && closetItems.isNotEmpty(),
          colors = ButtonDefaults.buttonColors(
            containerColor = plumAccent,
            contentColor = moodHeroInk()
          ),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_ai_suggest_outfits")
        ) {
          if (isAiLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
              color = moodHeroInk()
            )
          } else {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text("AI Suggest Setups")
        }
      }

      // Context Filters for AI Stylist & Season: Season, Weather, Occasion
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "1. Select Season, Weather & Occasion",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          listOf(
            WardrobeSeason.SPRING,
            WardrobeSeason.SUMMER,
            WardrobeSeason.AUTUMN,
            WardrobeSeason.WINTER,
            WardrobeSeason.ALL_SEASON
          ).forEach { season ->
            FilterChip(
              selected = studioSeason == season,
              onClick = { onSeasonChange(season) },
              label = { Text(season.displayName) }
            )
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          AiOutfitStylistEngine.WEATHER_PRESETS.forEach { weather ->
            FilterChip(
              selected = studioWeather == weather,
              onClick = { onWeatherChange(weather) },
              label = { Text(weather) }
            )
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          AiOutfitStylistEngine.OCCASION_PRESETS.forEach { occ ->
            FilterChip(
              selected = studioOccasion == occ,
              onClick = { onOccasionChange(occ) },
              label = { Text(occ) }
            )
          }
        }
      }

      // AI Suggested Outfit Setups Row
      if (aiSuggestions.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "2. AI Stylist Matching Setups (Season • Weather • Color Harmony • Clean Status)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = plumAccent
          )
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            items(aiSuggestions, key = { it.id }) { suggestion ->
              val sugItems = suggestion.itemIds.mapNotNull { itemById[it] }
              Surface(
                modifier = Modifier
                  .width(256.dp)
                  .testTag("ai_outfit_suggestion_${suggestion.id}"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, plumAccent.copy(alpha = 0.35f))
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
                    Text(
                      text = suggestion.title,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color = forestAccent.copy(alpha = 0.16f)
                    ) {
                      Text(
                        text = "${suggestion.colorHarmonyScore}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = forestAccent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                      )
                    }
                  }

                  Text(
                    text = "${suggestion.colorHarmonyBadge} • " +
                      if (suggestion.allItemsClean) "All Clean" else "Includes worn/wash",
                    style = MaterialTheme.typography.labelSmall,
                    color = forestAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )

                  val metrics = rememberResponsiveMetrics()
                  VerticalOutfitFigurePreview(
                    items = sugItems,
                    placements = suggestion.placements,
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(metrics.outfitPreviewHeight)
                  )

                  Text(
                    text = suggestion.rationale,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    OutlinedButton(
                      onClick = { onLoadSuggestionToCanvas(suggestion) },
                      modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                    ) {
                      Text("Load", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    if (canCreate) {
                      Button(
                        onClick = { onSaveSuggestionDirectly(suggestion) },
                        modifier = Modifier
                          .weight(1f)
                          .heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                          containerColor = moodHeroSurface(),
                          contentColor = moodHeroInk()
                        )
                      ) {
                        Text("Save Look", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      HorizontalDivider()

      // Interactive Drag-and-Drop Outfit Canvas
      Text(
        text = "3. Drag & Drop Outfit Canvas",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold
      )

      InteractiveOutfitCanvasBoard(
        closetItems = closetItems,
        canvasMode = canvasMode,
        onCanvasModeChange = onCanvasModeChange,
        placements = placements,
        onPlacementsChange = onPlacementsChange,
        activeSeason = studioSeason,
        onRequestAiSuggest = {
          if (aiSuggestions.isNotEmpty()) {
            onCycleAiAutoAssemble()
          } else {
            onGenerateAiSuggestions()
          }
        }
      )

      if (aiRationale.isNotBlank()) {
        Text(
          text = "Stylist Note: $aiRationale",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      if (canCreate) {
        // Save Assembled Canvas Outfit Bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = outfitTitle,
            onValueChange = onOutfitTitleChange,
            label = { Text("Outfit Name") },
            placeholder = { Text("${studioSeason.displayName} $studioOccasion Look") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("input_studio_outfit_name")
          )
          Button(
            onClick = onSaveCanvasOutfit,
            enabled = placements.isNotEmpty(),
            modifier = Modifier
              .heightIn(min = 52.dp)
              .testTag("btn_save_studio_canvas_outfit"),
            colors = ButtonDefaults.buttonColors(
              containerColor = moodHeroSurface(),
              contentColor = moodHeroInk()
            )
          ) {
            Text("Save Outfit")
          }
        }
      }
    }
  }
}

@Composable
private fun WardrobeSanctuaryHeroCard(
  totalGarments: Int,
  inWashCount: Int,
  outfitCount: Int,
  privateCount: Int,
  recentlyWornCount: Int,
  unusedCount: Int,
  onOpenOutfitPlanner: () -> Unit,
  onAddItem: () -> Unit,
  onAddOutfit: () -> Unit,
  onAddCapsule: () -> Unit,
  onQuickPrint: (() -> Unit)? = null,
  canCreate: Boolean = true
) {
  val heroSurface = moodHeroSurface()
  val heroDeep = moodHeroDeepSurface()
  val heroInk = moodHeroInk()
  val heroAccent = moodHeroAccent()
  val heroAccentSoft = moodHeroAccentSoft()
  val slateAccent = adaptiveSlateAccent()
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("wardrobe_hero_card"),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = heroDeep)
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            listOf(heroDeep, heroSurface, slateAccent.copy(alpha = 0.85f))
          )
        )
        .padding(18.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "WARDROBE & OUTFIT STUDIO",
              style = MaterialTheme.typography.labelSmall.copy(
                color = heroAccent,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
              )
            )
            Text(
              text = "$totalGarments Garments • $outfitCount Outfits",
              style = MaterialTheme.typography.titleLarge.copy(
                color = heroInk,
                fontWeight = FontWeight.Bold
              )
            )
            Text(
              text = "$recentlyWornCount worn • $unusedCount unstyled • $inWashCount in wash • $privateCount private",
              style = MaterialTheme.typography.bodySmall.copy(
                color = heroInk.copy(alpha = 0.85f)
              )
            )
          }
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (onQuickPrint != null) {
              IconButton(
                onClick = onQuickPrint,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(heroInk.copy(alpha = 0.16f))
                  .testTag("wardrobe_print_button")
              ) {
                Icon(
                  imageVector = Icons.Filled.Print,
                  contentDescription = "Print wardrobe outfits and capsule list",
                  tint = heroInk,
                  modifier = Modifier.size(21.dp)
                )
              }
            }
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(heroInk.copy(alpha = 0.14f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Checkroom,
                contentDescription = "Wardrobe Space",
                tint = heroAccentSoft,
                modifier = Modifier.size(26.dp)
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          if (canCreate) {
            HeroQuickActionButton(
              label = "+ Garment",
              onClick = onAddItem,
              testTag = "btn_wardrobe_add_garment",
              modifier = Modifier.weight(1f)
            )
            HeroQuickActionButton(
              label = "+ Outfit",
              onClick = onAddOutfit,
              testTag = "btn_wardrobe_add_outfit",
              modifier = Modifier.weight(1f)
            )
            HeroQuickActionButton(
              label = "+ Capsule",
              onClick = onAddCapsule,
              testTag = "btn_wardrobe_add_capsule",
              modifier = Modifier.weight(1f)
            )
          }
          HeroQuickActionButton(
            label = "Planner",
            onClick = onOpenOutfitPlanner,
            testTag = "btn_wardrobe_open_planner",
            modifier = Modifier.weight(1f)
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OutfitPlanCard(
  outfit: OutfitPlan,
  resolvedItems: List<WardrobeItem>,
  todayDate: String,
  onEdit: () -> Unit,
  onLoadToCanvas: () -> Unit,
  onMarkWorn: () -> Unit,
  canEdit: Boolean = true,
  canCreateOnCanvas: Boolean = true,
  canCheckOff: Boolean = true
) {
  val plumAccent = adaptivePlumAccent()
  val forestAccent = adaptiveForestAccent()
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(enabled = canEdit, onClick = onEdit)
      .testTag("outfit_card_${outfit.id}"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      1.dp,
      if (outfit.isPrivate) plumAccent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
    )
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top
      ) {
        if (resolvedItems.isNotEmpty()) {
          val metrics = rememberResponsiveMetrics()
          val thumbHeight = metrics.savedOutfitPreviewHeight
          val thumbWidth = (thumbHeight * 0.59f).coerceIn(94.dp, 128.dp)
          VerticalOutfitFigurePreview(
            items = resolvedItems,
            placements = outfit.canvasPlacements,
            modifier = Modifier
              .width(thumbWidth)
              .height(thumbHeight)
          )
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = outfit.title,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false)
            )
            if (outfit.isPrivate) {
              Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Private outfit",
                tint = plumAccent,
                modifier = Modifier.size(15.dp)
              )
            }
          }

          val dateLabel = if (outfit.dateString == todayDate) "Today (${outfit.dateString})" else outfit.dateString
          Text(
            text = "$dateLabel • ${outfit.season.displayName} • ${outfit.occasion} • ${outfit.weatherTag} • ${outfit.memberName}",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )

          if (outfit.colorHarmonyNote.isNotBlank()) {
            Text(
              text = outfit.colorHarmonyNote,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = forestAccent
            )
          }

          if (resolvedItems.isNotEmpty()) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              resolvedItems.forEach { garment ->
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                  Text(
                    text = "${garment.category.shortLabel}: ${garment.name}",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                  )
                }
              }
            }
          }

          if (outfit.aiStylistRationale.isNotBlank()) {
            Text(
              text = outfit.aiStylistRationale,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis
            )
          }

          OwnershipLockBadge(
            createdByName = outfit.effectiveCreatedByName,
            canEditOrDelete = canEdit
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        if (canCreateOnCanvas) {
          OutlinedButton(
            onClick = onLoadToCanvas,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
          ) {
            Text("Edit on Canvas", style = MaterialTheme.typography.labelMedium, maxLines = 1)
          }
        }
        Button(
          onClick = onMarkWorn,
          enabled = !outfit.isWornCompleted && canCheckOff,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_wear_outfit_${outfit.id}"),
          colors = ButtonDefaults.buttonColors(
            containerColor = if (outfit.isWornCompleted) adaptiveSageAccent() else MaterialTheme.colorScheme.primary,
            contentColor = if (outfit.isWornCompleted) moodHeroInk() else MaterialTheme.colorScheme.onPrimary
          )
        ) {
          Text(if (outfit.isWornCompleted) "Worn" else "Wear & Log", maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun WardrobeCapsuleCard(
  capsule: WardrobeCapsule,
  itemById: Map<String, WardrobeItem>,
  onEdit: () -> Unit,
  onToggleItemPacked: (String) -> Unit,
  onToggleChecklistEntry: (String) -> Unit,
  canEdit: Boolean = true,
  canCheckOff: Boolean = true
) {
  val totalTasks = capsule.itemIds.size + capsule.extraChecklist.size
  val packedTasks = capsule.packedItemIds.count { it in capsule.itemIds } +
    capsule.completedChecklist.count { it in capsule.extraChecklist }
  val progress = if (totalTasks > 0) packedTasks.toFloat() / totalTasks.toFloat() else 0f
  val plumAccent = adaptivePlumAccent()
  val forestAccent = adaptiveForestAccent()

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("capsule_card_${capsule.id}"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      1.dp,
      if (capsule.isPrivate) plumAccent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
    )
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(enabled = canEdit, onClick = onEdit),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = capsule.title,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            if (capsule.isPrivate) {
              Icon(Icons.Default.Lock, contentDescription = "Private capsule", tint = plumAccent, modifier = Modifier.size(15.dp))
            }
          }
          Text(
            text = "${capsule.capsuleType.displayName} • ${capsule.startDate} to ${capsule.endDate}",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
          if (!canEdit) {
            Spacer(modifier = Modifier.height(4.dp))
            OwnershipLockBadge(
              createdByName = capsule.effectiveCreatedByName,
              canEditOrDelete = false
            )
          }
        }
        Text(
          text = "$packedTasks/$totalTasks",
          style = MaterialTheme.typography.labelLarge.copy(
            color = forestAccent,
            fontWeight = FontWeight.Bold
          )
        )
      }

      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier
          .fillMaxWidth()
          .height(7.dp)
          .clip(RoundedCornerShape(4.dp)),
        color = forestAccent,
        trackColor = MaterialTheme.colorScheme.surfaceVariant
      )

      capsule.itemIds.forEach { itemId ->
        val garment = itemById[itemId] ?: return@forEach
        val checked = itemId in capsule.packedItemIds
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = canCheckOff) { onToggleItemPacked(itemId) }
            .padding(horizontal = 4.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Checkbox(
            checked = checked,
            enabled = canCheckOff,
            onCheckedChange = { onToggleItemPacked(itemId) }
          )
          Text(
            text = "${garment.name} (${garment.category.displayName})",
            style = MaterialTheme.typography.bodyMedium.copy(
              textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
            )
          )
        }
      }

      capsule.extraChecklist.forEach { entry ->
        val checked = entry in capsule.completedChecklist
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = canCheckOff) { onToggleChecklistEntry(entry) }
            .padding(horizontal = 4.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Checkbox(
            checked = checked,
            enabled = canCheckOff,
            onCheckedChange = { onToggleChecklistEntry(entry) }
          )
          Text(
            text = entry,
            style = MaterialTheme.typography.bodyMedium.copy(
              textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
            )
          )
        }
      }
    }
  }
}

@Composable
private fun WardrobeCareRowCard(
  item: WardrobeItem,
  badgeColor: androidx.compose.ui.graphics.Color,
  onMarkClean: () -> Unit,
  onEdit: () -> Unit,
  canEdit: Boolean = true,
  canMarkClean: Boolean = true
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(enabled = canEdit, onClick = onEdit),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(item.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
        Text(
          text = item.fabricCareNotes.ifBlank { "${item.ownerMemberName} • ${item.category.displayName}" },
          style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
        if (!canEdit) {
          Spacer(modifier = Modifier.height(4.dp))
          OwnershipLockBadge(
            createdByName = item.effectiveCreatedByName,
            canEditOrDelete = false
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      OutlinedButton(
        onClick = onMarkClean,
        enabled = canMarkClean,
        modifier = Modifier.heightIn(min = 48.dp),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
      ) {
        Text("Clean", color = badgeColor)
      }
    }
  }
}

@Composable
internal fun HeroQuickActionButton(
  label: String,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier
) {
  val heroInk = moodHeroInk()
  Box(
    modifier = modifier
      .heightIn(min = 48.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(heroInk.copy(alpha = 0.16f))
      .border(1.dp, heroInk.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 10.dp)
      .testTag(testTag),
    contentAlignment = Alignment.Center
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Icon(Icons.Default.Add, contentDescription = null, tint = heroInk, modifier = Modifier.size(15.dp))
      Text(
        text = label.removePrefix("+ ").trim(),
        style = MaterialTheme.typography.labelMedium.copy(
          color = heroInk,
          fontWeight = FontWeight.Bold
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
internal fun EmptySpacePromptCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  actionLabel: String = "",
  actionTag: String = "",
  onAction: (() -> Unit)? = null
) {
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
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Icon(icon, contentDescription = null, tint = adaptiveForestAccent(), modifier = Modifier.size(34.dp))
      Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
      Text(
        subtitle,
        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
      )
      if (actionLabel.isNotBlank() && onAction != null) {
        Button(
          onClick = onAction,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .let { if (actionTag.isNotBlank()) it.testTag(actionTag) else it },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
          )
        ) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
private fun TextButtonRow(label: String, onClick: () -> Unit) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 48.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge.copy(
        color = adaptiveForestAccent(),
        fontWeight = FontWeight.Bold
      )
    )
  }
}
