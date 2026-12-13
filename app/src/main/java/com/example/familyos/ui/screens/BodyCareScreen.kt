package com.example.familyos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.domain.FamilyDocumentPrinter
import com.example.familyos.domain.WardrobeBodyCareEngine
import com.example.familyos.model.BodyCareAttachment
import com.example.familyos.model.BodyCareCategory
import com.example.familyos.model.BodyCareLog
import com.example.familyos.model.BodyCarePeriod
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.BodyCareSkinFeel
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.InventoryMovement
import com.example.familyos.model.ProductExpiryState
import com.example.familyos.model.StockLevel
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.ui.components.FoodItemThumbnail
import com.example.familyos.ui.components.GovernanceActionBanner
import com.example.familyos.ui.components.HouseholdInventorySpace
import com.example.familyos.ui.components.OwnershipLockBadge
import com.example.familyos.ui.components.SanctuarySectionHeader
import com.example.familyos.ui.components.SpaceInventoryAdapters
import com.example.familyos.ui.components.SpaceInventoryVisualStore
import com.example.familyos.ui.components.SpaceInventoryWorkspace
import com.example.familyos.ui.components.rememberResponsiveListPadding
import com.example.familyos.ui.components.rememberResponsiveMetrics
import com.example.familyos.ui.components.responsiveScreenContainer
import com.example.ui.theme.adaptiveForestAccent
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptivePlumAccent
import com.example.ui.theme.adaptiveSageAccent
import com.example.ui.theme.adaptiveTerracottaAccent
import com.example.ui.theme.moodHeroAccent
import com.example.ui.theme.moodHeroAccentSoft
import com.example.ui.theme.moodHeroDeepSurface
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroSurface

private val CALENDAR_DAY_CODES = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyCareScreen(
  routines: List<BodyCareRoutine>,
  products: List<BodyCareProduct>,
  logs: List<BodyCareLog>,
  familyMembers: List<FamilyMember>,
  activePerson: FamilyMember?,
  todayDate: String,
  onSaveRoutine: (BodyCareRoutine) -> Unit,
  onDeleteRoutine: (String) -> Unit,
  onCompleteRoutine: (BodyCareRoutine) -> Unit,
  onSaveProduct: (BodyCareProduct) -> Unit,
  onDeleteProduct: (String) -> Unit,
  onAdjustStockLevel: (BodyCareProduct, StockLevel) -> Unit,
  onMarkRestocked: (BodyCareProduct) -> Unit,
  onAddRefillToShopping: (BodyCareProduct) -> Unit,
  onToggleRoutineStep: (BodyCareRoutine, String) -> Unit = { routine, stepId ->
    onSaveRoutine(WardrobeBodyCareEngine.toggleRoutineStep(routine, stepId))
  },
  onCompleteRoutineWithDiary: (
    routine: BodyCareRoutine,
    beforePhotoUri: String,
    afterPhotoUri: String,
    skinFeel: BodyCareSkinFeel,
    diaryNotes: String,
    lowProductIds: List<String>
  ) -> Unit = { routine, _, _, _, _, _ ->
    onCompleteRoutine(routine)
  },
  onPushAllDueRefillsToShopping: () -> Unit = {},
  onOpenShoppingList: () -> Unit = {},
  householdName: String = "Family Sanctuary",
  movements: List<InventoryMovement> = emptyList(),
  externalSubTab: Int? = null,
  onSubTabChanged: ((Int) -> Unit)? = null,
  bodyCareExpiryWarningDays: Int = 30,
  autoSuggestBodyCareRefills: Boolean = true,
  defaultMorningTime: String = BodyCarePeriod.MORNING.defaultTime,
  defaultEveningTime: String = BodyCarePeriod.EVENING.defaultTime,
  defaultIsPrivate: Boolean = false,
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(isFoundingCreator = true),
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val metrics = rememberResponsiveMetrics()
  val canCreateBodyCare = actorGovernance.canCreate(GovernanceSpace.BODY_CARE)
  val canCheckOffBodyCare = actorGovernance.canCheckOff(GovernanceSpace.BODY_CARE)
  val canCreateKitchen = actorGovernance.canCreate(GovernanceSpace.KITCHEN)
  var selectedSubTab by rememberSaveable { mutableIntStateOf(externalSubTab?.coerceIn(0, 3) ?: 0) }
  LaunchedEffect(externalSubTab) {
    if (externalSubTab != null && externalSubTab in 0..3 && selectedSubTab != externalSubTab) {
      selectedSubTab = externalSubTab
    }
  }

  var selectedPeriodFilter by remember { mutableStateOf<BodyCarePeriod?>(null) }
  var selectedMemberFilterId by remember { mutableStateOf<String?>(null) }
  var selectedCategoryFilter by remember { mutableStateOf<BodyCareCategory?>(null) }
  var selectedScheduleDayCode by remember { mutableStateOf(WardrobeBodyCareEngine.todayDayCode()) }

  var showAddEditRoutineDialog by remember { mutableStateOf(false) }
  var editingRoutine by remember { mutableStateOf<BodyCareRoutine?>(null) }

  var showAddEditProductDialog by remember { mutableStateOf(false) }
  var editingProduct by remember { mutableStateOf<BodyCareProduct?>(null) }

  var completingDiaryRoutine by remember { mutableStateOf<BodyCareRoutine?>(null) }
  var viewingAttachmentPair by remember { mutableStateOf<Pair<BodyCareAttachment, String>?>(null) }
  var zoomPhotoTriple by remember { mutableStateOf<Triple<String, String, String>?>(null) }
  var visualMetaVersion by remember { mutableIntStateOf(0) }

  val refillProducts = remember(products, todayDate, bodyCareExpiryWarningDays, autoSuggestBodyCareRefills) {
    products.filter {
      if (autoSuggestBodyCareRefills) {
        WardrobeBodyCareEngine.productNeedsRefill(it, todayDate, warningDays = bodyCareExpiryWarningDays)
      } else {
        it.stockLevel == StockLevel.EMPTY
      }
    }.sortedBy { it.stockLevel.sortPriority }
  }
  val activeStreaks = remember(routines) { routines.count { it.streakDays > 0 } }
  val topStreak = remember(routines) { routines.maxOfOrNull { it.streakDays } ?: 0 }

  val allVaultGuides = remember(routines, products) {
    val fromRoutines = routines.flatMap { r -> r.attachments.map { it to "Routine: ${r.title}" } }
    val fromProducts = products.flatMap { p -> p.attachments.map { it to "Shelf: ${p.name}" } }
    (fromRoutines + fromProducts).distinctBy { it.first.id }
  }

  val filteredRoutines = remember(routines, selectedPeriodFilter, selectedMemberFilterId) {
    routines.filter { routine ->
      val periodMatch = selectedPeriodFilter == null || routine.period == selectedPeriodFilter
      val memberMatch = selectedMemberFilterId == null ||
        routine.memberId.isBlank() ||
        routine.memberId == selectedMemberFilterId
      periodMatch && memberMatch
    }
  }
  val filteredProducts = remember(products, selectedCategoryFilter) {
    products.filter { selectedCategoryFilter == null || it.category == selectedCategoryFilter }
  }

  val productsById = remember(products) { products.associateBy { it.id } }

  val printRitualChartAction = {
    FamilyDocumentPrinter.printBodyCareRitualChartPdf(
      context = context,
      householdName = householdName,
      anchorDate = todayDate,
      routines = routines,
      products = products,
      logs = logs,
      familyMembers = familyMembers
    )
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .responsiveScreenContainer()
        .testTag("body_care_screen_list"),
      contentPadding = rememberResponsiveListPadding(hasFabOrStickyBottom = false),
      verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
    ) {
      item(key = "body_care_hero") {
        val totalStepsToday = remember(routines) { routines.sumOf { it.resolvedStepItems.size } }
        val completedStepsToday = remember(routines, todayDate) {
          routines.sumOf { r ->
            if (r.lastCompletedDate == todayDate) r.resolvedStepItems.size else r.completedStepCount
          }
        }
        BodyCareSanctuaryHeroCard(
          routineCount = routines.size,
          activeStreaks = activeStreaks,
          topStreak = topStreak,
          refillCount = refillProducts.size,
          completedStepsToday = completedStepsToday,
          totalStepsToday = totalStepsToday,
          guideCount = allVaultGuides.size,
          onAddRoutine = {
            editingRoutine = null
            showAddEditRoutineDialog = true
          },
          onAddProduct = {
            editingProduct = null
            showAddEditProductDialog = true
          },
          onPrintChart = printRitualChartAction,
          canCreate = canCreateBodyCare
        )
      }

      item(key = "body_care_subtabs") {
        val tabs = listOf(
          0 to "Routines",
          1 to "Shelf",
          2 to if (refillProducts.isNotEmpty()) "Refills (${refillProducts.size})" else "Refills & Guides",
          3 to "Schedule"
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
                .testTag("body_care_tab_$idx"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                  color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                  fontSize = if (metrics.isCompactNarrow) 11.sp else 12.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }

      if (!canCreateBodyCare || !canCheckOffBodyCare) {
        item(key = "body_care_governance_banner") {
          val msg = when {
            !canCreateBodyCare && !canCheckOffBodyCare ->
              "Read-only Body Care access (${actorGovernance.roleBadgeLabel}). You can view routines, shelf items & guides."
            !canCreateBodyCare ->
              "Check-off mode (${actorGovernance.roleBadgeLabel}). You can check off steps, log ritual diaries & mark restocks, while adding or editing items is restricted."
            else ->
              "Checking off rituals & shelf restocks is paused for ${actorGovernance.roleBadgeLabel}."
          }
          GovernanceActionBanner(message = msg)
        }
      }

      when (selectedSubTab) {
        // ===================================================================
        // TAB 0: INTERACTIVE ROUTINES, STEP CHECKLISTS, PRODUCT LINKS & TIMERS
        // ===================================================================
        0 -> {
          item(key = "body_routine_period_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "period_all") {
                  FilterChip(
                    selected = selectedPeriodFilter == null,
                    onClick = { selectedPeriodFilter = null },
                    label = { Text("All Rituals (${routines.size})", style = MaterialTheme.typography.labelMedium) }
                  )
                }
                items(BodyCarePeriod.entries, key = { it.name }) { period ->
                  FilterChip(
                    selected = selectedPeriodFilter == period,
                    onClick = {
                      selectedPeriodFilter = if (selectedPeriodFilter == period) null else period
                    },
                    label = { Text(period.displayName, style = MaterialTheme.typography.labelMedium) }
                  )
                }
              }
              if (familyMembers.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  item(key = "member_all") {
                    FilterChip(
                      selected = selectedMemberFilterId == null,
                      onClick = { selectedMemberFilterId = null },
                      label = { Text("All Members", style = MaterialTheme.typography.labelMedium) }
                    )
                  }
                  items(familyMembers, key = { "rout_mem_${it.id}" }) { member ->
                    FilterChip(
                      selected = selectedMemberFilterId == member.id,
                      onClick = {
                        selectedMemberFilterId = if (selectedMemberFilterId == member.id) null else member.id
                      },
                      label = { Text(member.name, style = MaterialTheme.typography.labelMedium) }
                    )
                  }
                }
              }
            }
          }

          item(key = "body_routines_header") {
            SanctuarySectionHeader(
              title = "AM, PM & Weekly Rituals (${filteredRoutines.size})",
              subtitle = "Check off steps, start wait timers, view linked shelf items & dermatologist guides",
              actionLabel = if (canCreateBodyCare) "+ Routine" else null,
              onAction = if (canCreateBodyCare) {
                {
                  editingRoutine = null
                  showAddEditRoutineDialog = true
                }
              } else null
            )
          }

          if (filteredRoutines.isEmpty()) {
            item(key = "body_routines_empty") {
              EmptySpacePromptCard(
                icon = Icons.Default.Spa,
                title = "No body care routines yet",
                subtitle = "Create morning SPF steps, evening skin recovery, or weekly scalp care.",
                actionLabel = if (canCreateBodyCare) "Add Routine" else "",
                actionTag = "btn_empty_add_routine",
                onAction = if (canCreateBodyCare) {
                  {
                    editingRoutine = null
                    showAddEditRoutineDialog = true
                  }
                } else null
              )
            }
          } else {
            items(filteredRoutines, key = { it.id }) { routine ->
              BodyCareRoutineCard(
                routine = routine,
                productsById = productsById,
                todayDate = todayDate,
                warningDays = bodyCareExpiryWarningDays,
                onEdit = {
                  editingRoutine = routine
                  showAddEditRoutineDialog = true
                },
                onToggleStep = { stepId ->
                  onToggleRoutineStep(routine, stepId)
                },
                onOpenGuidedComplete = {
                  completingDiaryRoutine = routine
                },
                onQuickComplete = {
                  onCompleteRoutine(routine)
                },
                onOpenProduct = { prod ->
                  editingProduct = prod
                  showAddEditProductDialog = true
                },
                onOpenAttachment = { att ->
                  viewingAttachmentPair = att to routine.title
                },
                onOpenReferencePhoto = {
                  if (routine.referencePhotoUri.isNotBlank()) {
                    zoomPhotoTriple = Triple(
                      routine.referencePhotoUri,
                      routine.title,
                      "${routine.period.displayName} • ${routine.memberName}"
                    )
                  }
                },
                canEdit = actorGovernance.canEdit(
                  GovernanceSpace.BODY_CARE,
                  routine.effectiveCreatedByUid,
                  routine.effectiveCreatedByMemberId,
                  routine.effectiveCreatedByName
                ),
                canCheckOff = canCheckOffBodyCare,
                canEditProduct = { prod ->
                  actorGovernance.canEdit(
                    GovernanceSpace.BODY_CARE,
                    prod.effectiveCreatedByUid,
                    prod.effectiveCreatedByMemberId,
                    prod.effectiveCreatedByName
                  )
                }
              )
            }
          }
        }

        // ===================================================================
        // TAB 1: BATHROOM SHELF (SPACE-ISOLATED KITCHEN-STYLE INVENTORY)
        // ===================================================================
        1 -> {
          item(key = "body_shelf_inventory_workspace") {
            val bodyCareEntries = remember(filteredProducts, todayDate, bodyCareExpiryWarningDays, visualMetaVersion) {
              filteredProducts.map { product ->
                val meta = SpaceInventoryVisualStore.load(context, HouseholdInventorySpace.BODY_CARE, product.id)
                SpaceInventoryAdapters.mapBodyCareProduct(
                  product = product,
                  todayIso = todayDate,
                  warningDays = bodyCareExpiryWarningDays,
                  visualMeta = meta
                )
              }
            }
            SpaceInventoryWorkspace(
              space = HouseholdInventorySpace.BODY_CARE,
              householdName = householdName,
              entries = bodyCareEntries,
              movements = movements,
              canCreate = canCreateBodyCare,
              canCheckOff = canCheckOffBodyCare,
              canSendToShoppingList = canCreateKitchen,
              canEditOrDeleteItem = { id ->
                products.firstOrNull { it.id == id }?.let {
                  actorGovernance.canEdit(
                    GovernanceSpace.BODY_CARE,
                    it.effectiveCreatedByUid,
                    it.effectiveCreatedByMemberId,
                    it.effectiveCreatedByName
                  )
                } ?: false
              },
              onAddNewItem = {
                editingProduct = null
                showAddEditProductDialog = true
              },
              onEditItem = { id ->
                products.find { it.id == id }?.let { product ->
                  editingProduct = product
                  showAddEditProductDialog = true
                }
              },
              onStepDownItem = { id ->
                products.find { it.id == id }?.let { product ->
                  val nextLevel = when (product.stockLevel) {
                    StockLevel.FULL -> StockLevel.HALF
                    StockLevel.HALF -> StockLevel.LOW
                    StockLevel.LOW -> StockLevel.EMPTY
                    StockLevel.EMPTY -> StockLevel.EMPTY
                  }
                  onAdjustStockLevel(product, nextLevel)
                }
              },
              onStepUpItem = { id ->
                products.find { it.id == id }?.let { product ->
                  onMarkRestocked(product)
                }
              },
              onDeleteItem = { id -> onDeleteProduct(id) },
              onSendSingleToCart = { id ->
                products.find { it.id == id }?.let { product ->
                  onAddRefillToShopping(product)
                }
              },
              onSendAllLowToCart = onPushAllDueRefillsToShopping,
              onUpdateVisualMeta = { itemId, itemPhotoUri, locationPhotoUri, zone, spot ->
                SpaceInventoryVisualStore.save(
                  context = context,
                  space = HouseholdInventorySpace.BODY_CARE,
                  itemId = itemId,
                  itemPhotoUri = itemPhotoUri,
                  locationPhotoUri = locationPhotoUri,
                  locationZone = zone,
                  subLocationSpot = spot
                )
                if (!itemPhotoUri.isNullOrBlank()) {
                  products.find { it.id == itemId }?.let { prod ->
                    if (prod.referencePhotoUri != itemPhotoUri) {
                      onSaveProduct(prod.copy(referencePhotoUri = itemPhotoUri))
                    }
                  }
                }
                visualMetaVersion++
              },
              topFilterSlot = {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  item(key = "shelf_cat_all") {
                    FilterChip(
                      selected = selectedCategoryFilter == null,
                      onClick = { selectedCategoryFilter = null },
                      label = { Text("All Shelf (${products.size})", style = MaterialTheme.typography.labelMedium) }
                    )
                  }
                  items(BodyCareCategory.entries, key = { it.name }) { cat ->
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
            )
          }
        }

        // ===================================================================
        // TAB 2: REFILLS, PAO EXPIRY ALERTS & DERMATOLOGY / INGREDIENT GUIDES
        // ===================================================================
        2 -> {
          item(key = "body_refills_header") {
            SanctuarySectionHeader(
              title = "Refill & PAO Expiry Alerts (${refillProducts.size})",
              subtitle = "Push low or expiring essentials straight to your Shared Shopping List",
              actionLabel = if (actorGovernance.canView(GovernanceSpace.KITCHEN)) "Open List" else null,
              onAction = if (actorGovernance.canView(GovernanceSpace.KITCHEN)) onOpenShoppingList else null
            )
          }

          if (refillProducts.isNotEmpty() && canCreateKitchen) {
            item(key = "body_refills_push_all_banner") {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = adaptiveHoneyAccent().copy(alpha = 0.14f),
                border = BorderStroke(1.dp, adaptiveHoneyAccent().copy(alpha = 0.45f))
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "${refillProducts.size} shelf product(s) running low or nearing PAO expiry",
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                      color = adaptiveHoneyAccent()
                    )
                    Text(
                      text = "Queue all due refills to your Shared Shopping List in one tap",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Button(
                    onClick = onPushAllDueRefillsToShopping,
                    colors = ButtonDefaults.buttonColors(
                      containerColor = moodHeroSurface(),
                      contentColor = moodHeroInk()
                    ),
                    modifier = Modifier.testTag("btn_push_all_body_refills")
                  ) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Queue All")
                  }
                }
              }
            }
          }

          if (refillProducts.isEmpty()) {
            item(key = "body_refills_empty") {
              EmptySpacePromptCard(
                icon = Icons.Default.CheckCircle,
                title = "Everything is stocked & fresh",
                subtitle = "No bottles are running low, empty, or nearing their PAO expiry.",
                actionLabel = "View Shelf",
                actionTag = "btn_view_shelf_from_refills",
                onAction = {
                  selectedSubTab = 1
                  onSubTabChanged?.invoke(1)
                }
              )
            }
          } else {
            items(refillProducts, key = { "refill_${it.id}" }) { product ->
              BodyCareRefillCard(
                product = product,
                todayDate = todayDate,
                warningDays = bodyCareExpiryWarningDays,
                onQueueShopping = { onAddRefillToShopping(product) },
                onMarkRestocked = { onMarkRestocked(product) },
                onEditProduct = {
                  editingProduct = product
                  showAddEditProductDialog = true
                },
                canEdit = actorGovernance.canEdit(
                  GovernanceSpace.BODY_CARE,
                  product.effectiveCreatedByUid,
                  product.effectiveCreatedByMemberId,
                  product.effectiveCreatedByName
                ),
                canQueueShopping = canCreateKitchen,
                canRestock = canCheckOffBodyCare
              )
            }
          }

          // DERMATOLOGY, INGREDIENT LAYERING & ROUTINE GUIDES VAULT
          item(key = "body_dermatology_vault_header") {
            SanctuarySectionHeader(
              title = "Dermatology, Ingredient & Protocol Vault (${allVaultGuides.size})",
              subtitle = "Clinical instructions, active-ingredient conflict warnings & attached PDFs",
              actionLabel = "Print Chart",
              onAction = printRitualChartAction
            )
          }

          if (allVaultGuides.isEmpty()) {
            item(key = "body_dermatology_vault_empty") {
              val editableRoutine = routines.firstOrNull {
                actorGovernance.canEdit(
                  GovernanceSpace.BODY_CARE,
                  it.effectiveCreatedByUid,
                  it.effectiveCreatedByMemberId,
                  it.effectiveCreatedByName
                )
              }
              EmptySpacePromptCard(
                icon = Icons.Default.Description,
                title = "No dermatologist or ingredient guides attached yet",
                subtitle = "Edit any routine or shelf product to attach dermatologist notes, conflict warnings, or PDFs.",
                actionLabel = if (canCreateBodyCare && editableRoutine != null) "+ Add to Routine" else "",
                actionTag = "btn_empty_add_guide",
                onAction = if (canCreateBodyCare && editableRoutine != null) {
                  {
                    editingRoutine = editableRoutine
                    showAddEditRoutineDialog = true
                  }
                } else null
              )
            }
          } else {
            items(allVaultGuides, key = { "vault_${it.first.id}" }) { (guide, parentLabel) ->
              BodyCareGuideVaultCard(
                attachment = guide,
                parentLabel = parentLabel,
                onClick = { viewingAttachmentPair = guide to parentLabel }
              )
            }
          }
        }

        // ===================================================================
        // TAB 3: TIME-BLOCKED AM/PM/WEEKLY CALENDAR, PRINT CHART & DIARY LOG
        // ===================================================================
        3 -> {
          item(key = "body_schedule_header") {
            SanctuarySectionHeader(
              title = "Time-Blocked AM / PM / Weekly Calendar",
              subtitle = "Inspect daily rituals by weekday, track member minutes & print A4 ritual charts",
              actionLabel = "Print A4 Chart",
              onAction = printRitualChartAction
            )
          }

          item(key = "body_schedule_day_strip") {
            val forestAccent = adaptiveForestAccent()
            val plumAccent = adaptivePlumAccent()
            val todayDayCode = remember { WardrobeBodyCareEngine.todayDayCode() }
            val memberDailyMinutes = remember(routines, familyMembers, selectedScheduleDayCode) {
              WardrobeBodyCareEngine.computeMemberDailyRitualMinutes(
                routines = routines,
                members = familyMembers,
                dayCode = selectedScheduleDayCode
              )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                CALENDAR_DAY_CODES.forEach { code ->
                  val selected = selectedScheduleDayCode == code
                  val isToday = code == todayDayCode
                  val dayCount = routines.count { WardrobeBodyCareEngine.isRoutineScheduledForDayCode(it, code) }
                  val heroSurface = moodHeroSurface()
                  val heroInk = moodHeroInk()
                  val heroAccentSoft = moodHeroAccentSoft()
                  Surface(
                    modifier = Modifier
                      .weight(1f)
                      .clickable { selectedScheduleDayCode = code }
                      .testTag("body_schedule_day_$code"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) heroSurface else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                      1.dp,
                      when {
                        selected -> heroSurface
                        isToday -> forestAccent
                        else -> MaterialTheme.colorScheme.outlineVariant
                      }
                    )
                  ) {
                    Column(
                      modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                      Text(
                        text = code,
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontWeight = FontWeight.Bold,
                          color = if (selected) heroInk else MaterialTheme.colorScheme.onSurface
                        )
                      )
                      Text(
                        text = "$dayCount",
                        style = MaterialTheme.typography.labelSmall.copy(
                          color = if (selected) heroAccentSoft else forestAccent,
                          fontWeight = FontWeight.Bold
                        )
                      )
                    }
                  }
                }
              }

              // Member Daily Ritual Load & Print A4 Chart strip
              if (memberDailyMinutes.isNotEmpty()) {
                Surface(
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
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      Text(
                        text = "$selectedScheduleDayCode Ritual Time Budget by Member",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                      )
                      FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                      ) {
                        memberDailyMinutes.forEach { (memberName, mins) ->
                          Text(
                            text = "$memberName: ${mins}m",
                            style = MaterialTheme.typography.labelSmall.copy(
                              color = plumAccent,
                              fontWeight = FontWeight.Bold
                            )
                          )
                        }
                      }
                    }
                    OutlinedButton(
                      onClick = printRitualChartAction,
                      modifier = Modifier.testTag("btn_print_body_care_chart")
                    ) {
                      Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text("Print A4")
                    }
                  }
                }
              }
            }
          }

          val scheduledForDay = WardrobeBodyCareEngine.routinesScheduledForDayCode(
            routines = routines,
            dayCode = selectedScheduleDayCode,
            memberIdFilter = selectedMemberFilterId
          )
          val groupedPeriods = WardrobeBodyCareEngine.groupRoutinesByPeriod(scheduledForDay)

          BodyCarePeriod.entries.forEach { period ->
            val periodList = groupedPeriods[period].orEmpty()
            if (periodList.isNotEmpty()) {
              item(key = "sched_period_hdr_${period.name}") {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = adaptiveForestAccent().copy(alpha = 0.12f)
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = "${period.displayName} Block (${periodList.size})",
                      style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = adaptiveForestAccent()
                      )
                    )
                    Text(
                      text = "${periodList.sumOf { it.estimatedDurationMinutes }}m total",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = adaptiveForestAccent()
                      )
                    )
                  }
                }
              }

              items(periodList, key = { "sched_item_${period.name}_${it.id}" }) { routine ->
                val dayLabel = if (routine.daysOfWeek.isEmpty()) "Every Day" else routine.daysOfWeek.joinToString(", ")
                val steps = routine.resolvedStepItems
                val canEditRoutine = actorGovernance.canEdit(
                  GovernanceSpace.BODY_CARE,
                  routine.effectiveCreatedByUid,
                  routine.effectiveCreatedByMemberId,
                  routine.effectiveCreatedByName
                )
                Card(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = canEditRoutine) {
                      editingRoutine = routine
                      showAddEditRoutineDialog = true
                    },
                  shape = RoundedCornerShape(16.dp),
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
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                      ) {
                        Icon(
                          imageVector = Icons.Default.Schedule,
                          contentDescription = null,
                          tint = adaptiveForestAccent()
                        )
                        Column {
                          Text(
                            text = routine.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                          )
                          Text(
                            text = "$dayLabel • ${routine.reminderTime} • ${routine.memberName} • ${routine.estimatedDurationMinutes}m",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                          )
                        }
                      }
                      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                          shape = RoundedCornerShape(10.dp),
                          color = if (routine.reminderEnabled) adaptiveForestAccent().copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                          Text(
                            text = if (routine.reminderEnabled) "Alarm On" else "Muted",
                            style = MaterialTheme.typography.labelSmall.copy(
                              color = if (routine.reminderEnabled) adaptiveForestAccent() else MaterialTheme.colorScheme.onSurfaceVariant,
                              fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                          )
                        }
                        OutlinedButton(
                          onClick = { completingDiaryRoutine = routine },
                          enabled = canCheckOffBodyCare
                        ) {
                          Text("Log Diary")
                        }
                      }
                    }

                    if (routine.skinCyclingTag.isNotBlank() || steps.isNotEmpty() || !canEditRoutine) {
                      FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                      ) {
                        if (routine.skinCyclingTag.isNotBlank()) {
                          Surface(
                            shape = RoundedCornerShape(50),
                            color = adaptivePlumAccent().copy(alpha = 0.15f)
                          ) {
                            Text(
                              text = routine.skinCyclingTag,
                              style = MaterialTheme.typography.labelSmall.copy(
                                color = adaptivePlumAccent(),
                                fontWeight = FontWeight.Bold
                              ),
                              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                          }
                        }
                        Surface(
                          shape = RoundedCornerShape(50),
                          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                          Text(
                            text = "${routine.completedStepCount}/${steps.size} steps checked",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                          )
                        }
                        OwnershipLockBadge(
                          createdByName = routine.effectiveCreatedByName,
                          canEditOrDelete = canEditRoutine
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          // VISUAL PROGRESS & RITUAL DIARY LOGS
          item(key = "body_recent_logs_header") {
            SanctuarySectionHeader(
              title = "Visual Progress & Ritual Diary (${logs.size})",
              subtitle = "Before/After progress photos, skin-feel check-ins & completed step records"
            )
          }

          if (logs.isEmpty()) {
            item(key = "body_recent_logs_empty") {
              EmptySpacePromptCard(
                icon = Icons.Default.Spa,
                title = "No ritual completions logged yet",
                subtitle = "Tap 'Complete Ritual' on any routine to log progress photos, skin feel, and streak days.",
                actionLabel = "Go to Routines",
                actionTag = "btn_logs_go_routines",
                onAction = {
                  selectedSubTab = 0
                  onSubTabChanged?.invoke(0)
                }
              )
            }
          } else {
            items(logs.take(20), key = { it.id }) { log ->
              BodyCareDiaryLogCard(
                log = log,
                onInspectPhoto = { uri, title, sub ->
                  zoomPhotoTriple = Triple(uri, title, sub)
                }
              )
            }
          }
        }
      }
    }
  }

  if (showAddEditRoutineDialog) {
    AddEditBodyCareRoutineDialog(
      existingRoutine = editingRoutine,
      familyMembers = familyMembers,
      defaultMember = activePerson,
      defaultMemberName = activePerson?.name ?: "Household",
      onDismiss = { showAddEditRoutineDialog = false },
      onSave = { routine ->
        onSaveRoutine(routine)
        showAddEditRoutineDialog = false
      },
      onDelete = { id ->
        onDeleteRoutine(id)
        showAddEditRoutineDialog = false
      },
      availableProducts = products,
      defaultMorningTime = defaultMorningTime,
      defaultEveningTime = defaultEveningTime,
      defaultIsPrivate = defaultIsPrivate
    )
  }

  if (showAddEditProductDialog) {
    AddEditBodyCareProductDialog(
      existingProduct = editingProduct,
      familyMembers = familyMembers,
      defaultMember = activePerson,
      defaultMemberName = activePerson?.name ?: "Shared Bath",
      todayDate = todayDate,
      onDismiss = { showAddEditProductDialog = false },
      onSave = { product ->
        onSaveProduct(product)
        if (product.referencePhotoUri.isNotBlank()) {
          SpaceInventoryVisualStore.save(
            context = context,
            space = HouseholdInventorySpace.BODY_CARE,
            itemId = product.id,
            itemPhotoUri = product.referencePhotoUri
          )
          visualMetaVersion++
        }
        showAddEditProductDialog = false
      },
      onDelete = { id ->
        onDeleteProduct(id)
        showAddEditProductDialog = false
      },
      defaultIsPrivate = defaultIsPrivate
    )
  }

  completingDiaryRoutine?.let { targetRoutine ->
    val liveRoutine = routines.firstOrNull { it.id == targetRoutine.id } ?: targetRoutine
    CompleteBodyCareRitualDiaryDialog(
      routine = liveRoutine,
      products = products,
      onDismiss = { completingDiaryRoutine = null },
      onToggleStep = { stepId ->
        onToggleRoutineStep(liveRoutine, stepId)
      },
      onConfirmComplete = { beforeUri, afterUri, skinFeel, diaryNotes, lowProductIds ->
        onCompleteRoutineWithDiary(
          liveRoutine,
          beforeUri,
          afterUri,
          skinFeel,
          diaryNotes,
          lowProductIds
        )
        completingDiaryRoutine = null
      }
    )
  }

  viewingAttachmentPair?.let { (attachment, parentLabel) ->
    BodyCareAttachmentViewerDialog(
      attachment = attachment,
      parentLabel = parentLabel,
      onDismiss = { viewingAttachmentPair = null }
    )
  }
}

@Composable
private fun BodyCareSanctuaryHeroCard(
  routineCount: Int,
  activeStreaks: Int,
  topStreak: Int,
  refillCount: Int,
  completedStepsToday: Int,
  totalStepsToday: Int,
  guideCount: Int,
  onAddRoutine: () -> Unit,
  onAddProduct: () -> Unit,
  onPrintChart: () -> Unit,
  canCreate: Boolean = true
) {
  val heroSurface = moodHeroSurface()
  val heroDeep = moodHeroDeepSurface()
  val heroInk = moodHeroInk()
  val heroAccent = moodHeroAccent()
  val heroAccentSoft = moodHeroAccentSoft()
  val plumAccent = adaptivePlumAccent()
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("body_care_hero_card"),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = heroDeep)
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            listOf(heroDeep, heroSurface, plumAccent.copy(alpha = 0.85f))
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
              text = "BODY CARE & DERMATOLOGY SANCTUARY",
              style = MaterialTheme.typography.labelSmall.copy(
                color = heroAccent,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
              )
            )
            Text(
              text = "$routineCount Rituals • ${topStreak}d Best Streak",
              style = MaterialTheme.typography.titleLarge.copy(
                color = heroInk,
                fontWeight = FontWeight.Bold
              )
            )
            Text(
              text = "Steps Today: $completedStepsToday/$totalStepsToday • $activeStreaks Active Streak(s) • $refillCount Refill(s) Due • $guideCount Derm Guide(s)",
              style = MaterialTheme.typography.bodySmall.copy(
                color = heroInk.copy(alpha = 0.88f)
              )
            )
          }
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(heroInk.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Spa,
              contentDescription = "Body Care Space",
              tint = heroAccentSoft,
              modifier = Modifier.size(26.dp)
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          if (canCreate) {
            HeroQuickActionButton(
              label = "+ Routine",
              onClick = onAddRoutine,
              testTag = "btn_body_add_routine",
              modifier = Modifier.weight(1f)
            )
            HeroQuickActionButton(
              label = "+ Product",
              onClick = onAddProduct,
              testTag = "btn_body_add_product",
              modifier = Modifier.weight(1f)
            )
          }
          HeroQuickActionButton(
            label = "Print A4",
            onClick = onPrintChart,
            testTag = "btn_body_hero_print_chart",
            modifier = Modifier.weight(1f)
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BodyCareRoutineCard(
  routine: BodyCareRoutine,
  productsById: Map<String, BodyCareProduct>,
  todayDate: String,
  warningDays: Int,
  onEdit: () -> Unit,
  onToggleStep: (String) -> Unit,
  onOpenGuidedComplete: () -> Unit,
  onQuickComplete: () -> Unit,
  onOpenProduct: (BodyCareProduct) -> Unit,
  onOpenAttachment: (BodyCareAttachment) -> Unit,
  onOpenReferencePhoto: () -> Unit,
  canEdit: Boolean = true,
  canCheckOff: Boolean = true,
  canEditProduct: (BodyCareProduct) -> Boolean = { true }
) {
  val completedToday = routine.lastCompletedDate == todayDate
  val forestAccent = adaptiveForestAccent()
  val honeyAccent = adaptiveHoneyAccent()
  val plumAccent = adaptivePlumAccent()
  val sageAccent = adaptiveSageAccent()
  val terracottaAccent = adaptiveTerracottaAccent()

  val steps = routine.resolvedStepItems
  val totalSteps = steps.size
  val completedSteps = if (completedToday) totalSteps else routine.completedStepCount
  val stepProgress = if (totalSteps > 0) (completedSteps.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f) else 0f

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(enabled = canEdit, onClick = onEdit)
      .testTag("body_routine_card_${routine.id}"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      1.dp,
      if (routine.isPrivate) plumAccent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
    )
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.Top
        ) {
          FoodItemThumbnail(
            name = routine.title,
            category = InventoryCategory.OTHER,
            customPhotoUri = routine.referencePhotoUri,
            size = 52.dp,
            shapeRadius = 14.dp
          )

          Column(modifier = Modifier.weight(1f)) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = forestAccent.copy(alpha = 0.14f)
              ) {
                Text(
                  text = routine.period.shortLabel,
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = forestAccent,
                    fontWeight = FontWeight.Bold
                  ),
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
              }
              if (routine.skinCyclingTag.isNotBlank()) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = plumAccent.copy(alpha = 0.14f)
                ) {
                  Text(
                    text = routine.skinCyclingTag,
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = plumAccent,
                      fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                  )
                }
              }
              if (routine.streakDays > 0) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = honeyAccent.copy(alpha = 0.16f)
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                  ) {
                    Icon(
                      Icons.Default.LocalFireDepartment,
                      contentDescription = null,
                      tint = honeyAccent,
                      modifier = Modifier.size(12.dp)
                    )
                    Text(
                      text = "${routine.streakDays}d",
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = honeyAccent,
                        fontWeight = FontWeight.Bold
                      )
                    )
                  }
                }
              }
              if (routine.isPrivate) {
                Icon(
                  Icons.Default.Lock,
                  contentDescription = "Private routine",
                  tint = plumAccent,
                  modifier = Modifier.size(15.dp)
                )
              }
              OwnershipLockBadge(
                createdByName = routine.effectiveCreatedByName,
                canEditOrDelete = canEdit
              )
            }

            Text(
              text = routine.title,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              modifier = Modifier.padding(top = 4.dp)
            )
            val scheduleDaysLabel = if (routine.daysOfWeek.isEmpty()) "Daily" else routine.daysOfWeek.joinToString(", ")
            Text(
              text = "${routine.category.displayName} • ${routine.memberName} • $scheduleDaysLabel @ ${routine.reminderTime} (${routine.estimatedDurationMinutes}m)",
              style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        }

        Spacer(modifier = Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Button(
            onClick = onOpenGuidedComplete,
            enabled = canCheckOff,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_complete_routine_${routine.id}"),
            colors = ButtonDefaults.buttonColors(
              containerColor = if (completedToday) sageAccent else moodHeroSurface(),
              contentColor = moodHeroInk()
            )
          ) {
            Text(if (completedToday) "Done ✓" else "Complete")
          }
          if (!completedToday && canCheckOff) {
            Text(
              text = "Quick 1-Tap ✓",
              style = MaterialTheme.typography.labelSmall.copy(
                color = forestAccent,
                fontWeight = FontWeight.Bold
              ),
              modifier = Modifier
                .clickable { onQuickComplete() }
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .testTag("btn_quick_complete_routine_${routine.id}")
            )
          }
        }
      }

      // Step Progress Bar
      if (totalSteps > 0) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Step Checklist Progress",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = "$completedSteps / $totalSteps steps (${(stepProgress * 100).toInt()}%)",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = forestAccent
              )
            )
          }
          LinearProgressIndicator(
            progress = { stepProgress },
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(50)),
            color = forestAccent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
          )
        }
      }

      // Interactive Step Rows with Linked Shelf Products & Timers
      if (steps.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          steps.forEachIndexed { idx, step ->
            val linkedProduct = step.linkedProductId.takeIf { it.isNotBlank() }?.let { productsById[it] }
            val productNeedsRefill = linkedProduct != null &&
              WardrobeBodyCareEngine.productNeedsRefill(linkedProduct, todayDate, warningDays)

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (step.isCompleted) {
                forestAccent.copy(alpha = 0.09f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
              },
              border = BorderStroke(
                1.dp,
                if (step.isCompleted) forestAccent.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
              )
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable(enabled = canCheckOff) { onToggleStep(step.id) }
                  .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    Checkbox(
                      checked = step.isCompleted,
                      enabled = canCheckOff,
                      onCheckedChange = { onToggleStep(step.id) },
                      modifier = Modifier
                        .size(22.dp)
                        .testTag("chk_routine_step_${routine.id}_${step.id}")
                    )
                    Text(
                      text = "${idx + 1}. ${step.title}",
                      style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (step.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                      )
                    )
                  }
                  if (step.waitSeconds > 0) {
                    Surface(
                      shape = RoundedCornerShape(50),
                      color = honeyAccent.copy(alpha = 0.16f),
                      modifier = Modifier.clickable(enabled = canCheckOff) { onOpenGuidedComplete() }
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                      ) {
                        Icon(
                          Icons.Default.Timer,
                          contentDescription = "Step timer",
                          tint = honeyAccent,
                          modifier = Modifier.size(12.dp)
                        )
                        Text(
                          text = formatWaitDuration(step.waitSeconds),
                          style = MaterialTheme.typography.labelSmall.copy(
                            color = honeyAccent,
                            fontWeight = FontWeight.Bold
                          )
                        )
                      }
                    }
                  }
                }

                if (step.linkedProductName.isNotBlank() || step.ingredientNote.isNotBlank()) {
                  FlowRow(
                    modifier = Modifier.padding(start = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    if (step.linkedProductName.isNotBlank()) {
                      val pillColor = if (productNeedsRefill) terracottaAccent else sageAccent
                      Surface(
                        shape = RoundedCornerShape(50),
                        color = pillColor.copy(alpha = 0.15f),
                        modifier = Modifier.clickable(enabled = linkedProduct != null && canEditProduct(linkedProduct)) {
                          if (linkedProduct != null) onOpenProduct(linkedProduct)
                        }
                      ) {
                        val stockSuffix = linkedProduct?.let { " (${it.stockLevel.displayName})" }.orEmpty()
                        Text(
                          text = "Shelf: ${step.linkedProductName}$stockSuffix",
                          style = MaterialTheme.typography.labelSmall.copy(
                            color = pillColor,
                            fontWeight = FontWeight.Bold
                          ),
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                      }
                    }
                    if (step.ingredientNote.isNotBlank()) {
                      Text(
                        text = step.ingredientNote,
                        style = MaterialTheme.typography.labelSmall.copy(
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Attached Dermatologist Notes, Ingredient Layering Guides & Routine PDFs
      if (routine.attachments.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          routine.attachments.forEach { att ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = plumAccent.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, plumAccent.copy(alpha = 0.4f)),
              modifier = Modifier
                .clickable { onOpenAttachment(att) }
                .testTag("btn_open_routine_attachment_${att.id}")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Description,
                  contentDescription = null,
                  tint = plumAccent,
                  modifier = Modifier.size(14.dp)
                )
                Text(
                  text = "${att.type.shortBadge}: ${att.title}",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = plumAccent,
                    fontWeight = FontWeight.Bold
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
        }
      }

      if (routine.notes.isNotBlank()) {
        Text(
          text = "Tip: ${routine.notes}",
          style = MaterialTheme.typography.bodySmall.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        )
      }

      if (routine.reminderEnabled) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Icon(Icons.Default.Alarm, contentDescription = null, tint = forestAccent, modifier = Modifier.size(14.dp))
          Text(
            text = "Daily reminder armed at ${routine.reminderTime}",
            style = MaterialTheme.typography.labelSmall.copy(color = forestAccent)
          )
        }
      }
    }
  }
}

@Composable
private fun BodyCareRefillCard(
  product: BodyCareProduct,
  todayDate: String,
  warningDays: Int = 30,
  onQueueShopping: () -> Unit,
  onMarkRestocked: () -> Unit,
  onEditProduct: () -> Unit = {},
  canEdit: Boolean = true,
  canQueueShopping: Boolean = true,
  canRestock: Boolean = true
) {
  val assessment = remember(product, todayDate, warningDays) {
    WardrobeBodyCareEngine.assessProductExpiry(product, todayDate, warningDays = warningDays)
  }
  val reasonText = buildString {
    if (product.stockLevel == StockLevel.EMPTY) append("Empty bottle")
    else if (product.stockLevel == StockLevel.LOW) append("Running low")
    if (assessment.state == ProductExpiryState.EXPIRED) {
      if (isNotEmpty()) append(" • ")
      append("PAO expired (${assessment.effectiveExpiryDate})")
    } else if (assessment.state == ProductExpiryState.EXPIRING_SOON) {
      if (isNotEmpty()) append(" • ")
      append("Expires in ${assessment.daysRemaining ?: 0}d")
    }
  }

  val honeyAccent = adaptiveHoneyAccent()
  val terracottaAccent = adaptiveTerracottaAccent()
  val forestAccent = adaptiveForestAccent()

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(enabled = canEdit) { onEditProduct() }
      .testTag("body_refill_card_${product.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, honeyAccent.copy(alpha = 0.55f))
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        FoodItemThumbnail(
          name = product.name,
          category = InventoryCategory.OTHER,
          customPhotoUri = product.referencePhotoUri,
          size = 48.dp,
          shapeRadius = 12.dp
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (product.brand.isNotBlank()) "${product.brand} ${product.name}" else product.name,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = reasonText.ifBlank { product.stockLevel.displayName },
            style = MaterialTheme.typography.bodySmall.copy(color = terracottaAccent, fontWeight = FontWeight.SemiBold)
          )
          if (product.activeIngredients.isNotBlank()) {
            Text(
              text = "Actives: ${product.activeIngredients}",
              style = MaterialTheme.typography.labelSmall.copy(color = forestAccent, fontWeight = FontWeight.SemiBold)
            )
          }
          if (!canEdit) {
            Spacer(modifier = Modifier.height(4.dp))
            OwnershipLockBadge(
              createdByName = product.effectiveCreatedByName,
              canEditOrDelete = false
            )
          }
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = onQueueShopping,
          enabled = canQueueShopping,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_add_refill_shopping_${product.id}"),
          colors = ButtonDefaults.buttonColors(
            containerColor = moodHeroSurface(),
            contentColor = moodHeroInk()
          )
        ) {
          Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Add to Shop List", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = onMarkRestocked,
          enabled = canRestock,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("btn_mark_restocked_${product.id}")
        ) {
          Text("Restocked")
        }
      }
    }
  }
}

@Composable
private fun BodyCareGuideVaultCard(
  attachment: BodyCareAttachment,
  parentLabel: String,
  onClick: () -> Unit
) {
  val plumAccent = adaptivePlumAccent()
  val honeyAccent = adaptiveHoneyAccent()
  val forestAccent = adaptiveForestAccent()

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("body_vault_guide_card_${attachment.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, plumAccent.copy(alpha = 0.45f))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = plumAccent.copy(alpha = 0.16f)
        ) {
          Text(
            text = "${attachment.type.shortBadge} • $parentLabel",
            style = MaterialTheme.typography.labelSmall.copy(
              color = plumAccent,
              fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
          )
        }
        if (attachment.sourceOrDoctor.isNotBlank()) {
          Text(
            text = attachment.sourceOrDoctor,
            style = MaterialTheme.typography.labelSmall.copy(
              color = forestAccent,
              fontWeight = FontWeight.Bold
            )
          )
        }
      }

      Text(
        text = attachment.title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
      )

      if (attachment.conflictWarning.isNotBlank()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
            tint = honeyAccent,
            modifier = Modifier.size(15.dp)
          )
          Text(
            text = attachment.conflictWarning,
            style = MaterialTheme.typography.bodySmall.copy(
              color = honeyAccent,
              fontWeight = FontWeight.SemiBold
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      if (attachment.summaryNotes.isNotBlank()) {
        Text(
          text = attachment.summaryNotes,
          style = MaterialTheme.typography.bodySmall.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant
          ),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
private fun BodyCareDiaryLogCard(
  log: BodyCareLog,
  onInspectPhoto: (uri: String, title: String, subtitle: String) -> Unit
) {
  val forestAccent = adaptiveForestAccent()
  val honeyAccent = adaptiveHoneyAccent()
  val terracottaAccent = adaptiveTerracottaAccent()
  val feelColor = when (log.skinFeel) {
    BodyCareSkinFeel.MILD_SENSITIVITY -> terracottaAccent
    BodyCareSkinFeel.GLOWING_SMOOTH -> honeyAccent
    else -> forestAccent
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("body_diary_log_card_${log.id}"),
    shape = RoundedCornerShape(16.dp),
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
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = log.routineTitle,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
          )
          val stepSuffix = if (log.totalStepsCount > 0) {
            " • ${log.completedStepsCount}/${log.totalStepsCount} steps"
          } else {
            ""
          }
          Text(
            text = "${log.memberName} • ${log.period.displayName}$stepSuffix",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = log.dateString,
            style = MaterialTheme.typography.labelSmall.copy(
              color = forestAccent,
              fontWeight = FontWeight.Bold
            )
          )
          Surface(
            shape = RoundedCornerShape(50),
            color = feelColor.copy(alpha = 0.15f)
          ) {
            Text(
              text = log.skinFeel.badgeLabel,
              style = MaterialTheme.typography.labelSmall.copy(
                color = feelColor,
                fontWeight = FontWeight.Bold
              ),
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
          }
        }
      }

      if (log.diaryNotes.isNotBlank()) {
        Text(
          text = "\"${log.diaryNotes}\"",
          style = MaterialTheme.typography.bodySmall.copy(
            color = MaterialTheme.colorScheme.onSurface
          )
        )
      }

      if (log.beforePhotoUri.isNotBlank() || log.afterPhotoUri.isNotBlank()) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (log.beforePhotoUri.isNotBlank()) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.clickable {
                onInspectPhoto(
                  log.beforePhotoUri,
                  "Before: ${log.routineTitle}",
                  "${log.memberName} • ${log.dateString}"
                )
              }
            ) {
              FoodItemThumbnail(
                name = "Before ${log.routineTitle}",
                category = InventoryCategory.OTHER,
                customPhotoUri = log.beforePhotoUri,
                size = 42.dp,
                shapeRadius = 10.dp
              )
              Text(
                text = "Before Photo",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
              )
            }
          }
          if (log.afterPhotoUri.isNotBlank()) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.clickable {
                onInspectPhoto(
                  log.afterPhotoUri,
                  "After: ${log.routineTitle}",
                  "${log.memberName} • ${log.dateString} • ${log.skinFeel.displayName}"
                )
              }
            ) {
              FoodItemThumbnail(
                name = "After ${log.routineTitle}",
                category = InventoryCategory.OTHER,
                customPhotoUri = log.afterPhotoUri,
                size = 42.dp,
                shapeRadius = 10.dp
              )
              Text(
                text = "After Photo",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
              )
            }
          }
        }
      }
    }
  }
}
