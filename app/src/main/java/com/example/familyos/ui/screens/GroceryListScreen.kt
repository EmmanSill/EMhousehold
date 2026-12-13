package com.example.familyos.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ShoppingCartCheckout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.familyos.domain.FamilyDocumentPrinter
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.GroceryRestockReason
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.MeasurementSystemPreference
import com.example.familyos.ui.components.FilterChip
import com.example.familyos.ui.components.FoodItemThumbnail
import com.example.familyos.ui.components.GovernanceActionBanner
import com.example.familyos.ui.components.MeasurementSystemSwitcherBar
import com.example.familyos.ui.components.OwnershipLockBadge
import com.example.familyos.ui.components.QuickMeasurementConverterDialog
import com.example.ui.theme.MintPrimary
import java.util.Locale
import java.util.UUID

@Composable
fun GroceryListScreen(
  groceryItems: List<GroceryItem>,
  onTogglePurchased: (String) -> Unit,
  onDeleteItem: (String) -> Unit,
  onSaveItem: (GroceryItem) -> Unit,
  onGenerateFromPlan: () -> Unit,
  onCompleteTrip: () -> Unit,
  onClearPurchased: () -> Unit,
  onCompleteTripWithOption: (Boolean) -> Unit = { onCompleteTrip() },
  onMarkAllPurchased: (Boolean) -> Unit = {},
  familyMembers: List<FamilyMember> = emptyList(),
  activePersonName: String = "Household Member",
  householdName: String = "Shared Family Household",
  initialStockFilterMode: Int = 0,
  openPrintStudioOnStart: Boolean = false,
  onConsumedPrintStudioTrigger: () -> Unit = {},
  onSyncLowStockOnly: () -> Unit = onGenerateFromPlan,
  onAssignItemToMember: (String, FamilyMember?) -> Unit = { _, _ -> },
  onAssignAisleToMember: (InventoryCategory, FamilyMember?) -> Unit = { _, _ -> },
  onOpenCollaborationHub: () -> Unit = {},
  measurementSystem: MeasurementSystemPreference = MeasurementSystemPreference.IMPERIAL,
  onSelectMeasurementSystem: (MeasurementSystemPreference) -> Unit = {},
  onShowBanner: (String) -> Unit = {},
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(isFoundingCreator = true),
  modifier: Modifier = Modifier
) {
  val canCreateKitchen = actorGovernance.canCreate(GovernanceSpace.KITCHEN)
  val canCheckOffKitchen = actorGovernance.canCheckOff(GovernanceSpace.KITCHEN)
  val context = LocalContext.current
  var showAddDialog by remember { mutableStateOf(false) }
  var showRestockConfirmation by remember { mutableStateOf(false) }
  var converterSeed by remember { mutableStateOf<Triple<Double, String, String>?>(null) }
  var showPrintStudioDialog by remember(openPrintStudioOnStart) {
    if (openPrintStudioOnStart) {
      onConsumedPrintStudioTrigger()
      mutableStateOf(true)
    } else {
      mutableStateOf(false)
    }
  }
  var assigningItem by remember { mutableStateOf<GroceryItem?>(null) }
  var assigningAisle by remember { mutableStateOf<InventoryCategory?>(null) }

  converterSeed?.let { (amt, unit, name) ->
    QuickMeasurementConverterDialog(
      activeSystem = measurementSystem,
      initialAmount = amt,
      initialUnit = unit,
      initialIngredientName = name,
      onSelectActiveSystem = onSelectMeasurementSystem,
      onDismiss = { converterSeed = null }
    )
  }

  // 0 = All Items, 1 = Ran Out & Low Stock Only, 2 = Ran Out (0) Only, 3 = Meal Plan Only
  var stockFilterMode by remember(initialStockFilterMode) { mutableIntStateOf(initialStockFilterMode) }
  var selectedShopperFilterId by remember { mutableStateOf<String?>(null) }

  val outOfStockCount = groceryItems.count { it.restockReason == GroceryRestockReason.OUT_OF_STOCK }
  val lowStockCount = groceryItems.count { it.restockReason == GroceryRestockReason.LOW_STOCK }
  val mealPlanCount = groceryItems.count { it.restockReason == GroceryRestockReason.MEAL_PLAN }

  val filteredGroceries = groceryItems.filter { item ->
    val matchesStock = when (stockFilterMode) {
      1 -> item.restockReason == GroceryRestockReason.OUT_OF_STOCK || item.restockReason == GroceryRestockReason.LOW_STOCK
      2 -> item.restockReason == GroceryRestockReason.OUT_OF_STOCK
      3 -> item.restockReason == GroceryRestockReason.MEAL_PLAN
      else -> true
    }
    val matchesShopper = selectedShopperFilterId == null || item.assignedMemberId == selectedShopperFilterId
    matchesStock && matchesShopper
  }

  val purchasedCount = groceryItems.count { it.isPurchased }
  val totalEstimatedCents = filteredGroceries.sumOf { it.estimatedCostCents }

  val metrics = com.example.familyos.ui.components.rememberResponsiveMetrics()
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .then(com.example.familyos.ui.components.responsiveScreenContainerModifier()),
      verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
      contentPadding = PaddingValues(top = metrics.verticalPadding, bottom = metrics.bottomFabSafePadding)
    ) {
      // 0. Royal Indigo Glass Estimated Cost Breakdown & Inline Quick Add
      item(key = "grocery_glass_cost_quick_add") {
        com.example.familyos.ui.components.ShoppingGlassCostAndQuickAddCard(
          groceryItems = groceryItems,
          onQuickSaveItem = onSaveItem
        )
      }

      // 1. Progress, Print Shopping List PDF & Multi-User Controls Card
      item(key = "grocery_header_and_filters") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Trip Progress & Actions",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "$purchasedCount/${groceryItems.size} bought • Out: $outOfStockCount • Low: $lowStockCount",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }

                if (groceryItems.isNotEmpty()) {
                  Button(
                    onClick = { showRestockConfirmation = true },
                    enabled = canCheckOffKitchen,
                    colors = ButtonDefaults.buttonColors(containerColor = MintPrimary),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                      .heightIn(min = 42.dp)
                      .testTag("checkout_restock_button")
                  ) {
                    Icon(Icons.Default.ShoppingCartCheckout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = if (purchasedCount > 0) "Checkout ($purchasedCount)" else "Checkout (${groceryItems.size})",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                      maxLines = 1
                    )
                  }
                }
              }

              LinearProgressIndicator(
                progress = { if (groceryItems.isNotEmpty()) purchasedCount.toFloat() / groceryItems.size else 0f },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(999.dp)),
                color = MintPrimary
              )

              // Primary Print & Multi-User Row
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Button(
                  onClick = { showPrintStudioDialog = true },
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .testTag("btn_print_shopping_list"),
                  shape = RoundedCornerShape(12.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.moodHeroAccent()),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                  Icon(
                    Icons.Default.Print,
                    contentDescription = null,
                    tint = com.example.ui.theme.moodHeroOnAccent(),
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Print List",
                    style = MaterialTheme.typography.labelMedium.copy(
                      color = com.example.ui.theme.moodHeroOnAccent(),
                      fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }

                OutlinedButton(
                  onClick = onOpenCollaborationHub,
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .testTag("btn_open_household_share"),
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                  Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Share List",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }

              // Sync & Selection Strip
              LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                item {
                  OutlinedButton(
                    onClick = onGenerateFromPlan,
                    enabled = canCreateKitchen,
                    modifier = Modifier
                      .heightIn(min = 40.dp)
                      .testTag("generate_groceries_button"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                  ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync Meals + Low Stock", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                  }
                }
                item {
                  OutlinedButton(
                    onClick = onSyncLowStockOnly,
                    enabled = canCreateKitchen,
                    modifier = Modifier
                      .heightIn(min = 40.dp)
                      .testTag("btn_sync_low_stock_only"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                  ) {
                    Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync Low Stock", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                  }
                }
                if (groceryItems.isNotEmpty()) {
                  val allChecked = purchasedCount == groceryItems.size
                  item {
                    OutlinedButton(
                      onClick = { onMarkAllPurchased(!allChecked) },
                      enabled = canCheckOffKitchen,
                      modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("btn_check_all_groceries"),
                      shape = RoundedCornerShape(10.dp),
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                      Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(15.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = if (allChecked) "Uncheck All" else "Check All",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                      )
                    }
                  }
                }
                if (purchasedCount > 0 && canCreateKitchen) {
                  item {
                    TextButton(
                      onClick = onClearPurchased,
                      modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                      Text("Clear Bought", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                  }
                }
              }
            }
          }

          if (!canCreateKitchen || !canCheckOffKitchen) {
            GovernanceActionBanner(
              message = if (!canCheckOffKitchen) {
                "View-only Shopping List access. Only authorized members can check off or add items."
              } else {
                "Check-off mode: you can check off shared items on trips; adding or removing list items is restricted."
              },
              isWarning = !canCheckOffKitchen
            )
          }

          // 1b. Quick Ingredient Measurement System Switcher
          MeasurementSystemSwitcherBar(
            activeSystem = measurementSystem,
            onSelectSystem = onSelectMeasurementSystem,
            onOpenConverter = {
              val first = groceryItems.firstOrNull()
              converterSeed = if (first != null) {
                Triple(first.quantity, first.unit, first.name)
              } else {
                Triple(1.0, "lbs", "Chicken Breasts")
              }
            },
            compact = true
          )

          // 2. Filter Chips: Stock Status (All / Low & Ran Out / Ran Out 0 / Meal Plan) + Per-Person Filter
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            item {
              FilterChip(
                label = "All Needed (${groceryItems.size})",
                selected = stockFilterMode == 0 && selectedShopperFilterId == null,
                onClick = {
                  stockFilterMode = 0
                  selectedShopperFilterId = null
                }
              )
            }
            item {
              FilterChip(
                label = "🚨 Low & Ran Out (${outOfStockCount + lowStockCount})",
                selected = stockFilterMode == 1,
                onClick = { stockFilterMode = if (stockFilterMode == 1) 0 else 1 }
              )
            }
            item {
              FilterChip(
                label = "🔴 Ran Out 0 ($outOfStockCount)",
                selected = stockFilterMode == 2,
                onClick = { stockFilterMode = if (stockFilterMode == 2) 0 else 2 }
              )
            }
            item {
              FilterChip(
                label = "🍽️ Meal Plan ($mealPlanCount)",
                selected = stockFilterMode == 3,
                onClick = { stockFilterMode = if (stockFilterMode == 3) 0 else 3 }
              )
            }
            items(familyMembers, key = { "shopper_${it.id}" }) { member ->
              val assignedCount = groceryItems.count { it.assignedMemberId == member.id }
              FilterChip(
                label = "👤 ${member.name} ($assignedCount)",
                selected = selectedShopperFilterId == member.id,
                onClick = {
                  selectedShopperFilterId = if (selectedShopperFilterId == member.id) null else member.id
                }
              )
            }
          }
        }
      }

      // 3. Grouped Grocery List by Store Aisle / Category
      if (filteredGroceries.isEmpty()) {
        item(key = "grocery_empty_state") {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 48.dp),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "No shopping items match this filter",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Tap 'Sync Meals + Low Stock' to pull running-low and out-of-stock items from Kitchen Inventory.",
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                textAlign = TextAlign.Center
              )
            }
          }
        }
      } else {
        val grouped = filteredGroceries.groupBy { it.category }

        grouped.forEach { (category, items) ->
          item(key = "aisle_${category.name}") {
            val aisleShoppers = items.mapNotNull { it.assignedMemberName.takeIf { n -> n.isNotBlank() } }.distinct()
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .background(com.example.ui.theme.moodHeroSurface())
                  .padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${category.displayName} Aisle (${items.size} items • ${UnitConverter.formatPrice(items.sumOf { it.estimatedCostCents })})",
                    style = MaterialTheme.typography.labelLarge.copy(
                      fontWeight = FontWeight.Bold,
                      color = com.example.ui.theme.moodHeroInk()
                    )
                  )
                  Text(
                    text = if (aisleShoppers.isEmpty()) "Shopper: Any Household Person" else "Aisle Shopper: ${aisleShoppers.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall.copy(color = com.example.ui.theme.moodHeroAccentSoft())
                  )
                }

                if (canCreateKitchen) {
                      Box(
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .clip(RoundedCornerShape(10.dp))
                          .background(Color.White.copy(alpha = 0.14f))
                          .clickable { assigningAisle = category }
                          .padding(horizontal = 12.dp, vertical = 8.dp)
                          .testTag("btn_assign_aisle_${category.name}")
                      ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                          Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = com.example.ui.theme.moodHeroAccent(),
                            modifier = Modifier.size(14.dp)
                          )
                          Spacer(modifier = Modifier.width(4.dp))
                          Text(
                            text = "Assign",
                            style = MaterialTheme.typography.labelSmall.copy(
                              color = com.example.ui.theme.moodHeroInk(),
                              fontWeight = FontWeight.Bold
                            )
                          )
                        }
                      }
                    }
                  }
                }

                items(items, key = { it.id }) { item ->
                  val canEditItem = actorGovernance.canEdit(
                    space = GovernanceSpace.KITCHEN,
                    createdByUid = item.createdByUid,
                    createdByMemberId = item.createdByMemberId,
                    createdByName = item.createdByName
                  )
                  val canDeleteItem = actorGovernance.canDelete(
                    space = GovernanceSpace.KITCHEN,
                    createdByUid = item.createdByUid,
                    createdByMemberId = item.createdByMemberId,
                    createdByName = item.createdByName
                  )
                  val badgeBgColor = when (item.restockReason) {
                    GroceryRestockReason.OUT_OF_STOCK -> Color(0xFFE11D48)
                    GroceryRestockReason.LOW_STOCK -> Color(0xFFD97706)
                    GroceryRestockReason.MEAL_PLAN -> Color(0xFF1F4649)
                    GroceryRestockReason.MANUAL -> Color(0xFF475569)
                  }

                  Card(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clickable(enabled = canCheckOffKitchen) { onTogglePurchased(item.id) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                      containerColor = if (item.isPurchased)
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                      else
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                      contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                      ) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          modifier = Modifier.weight(1f)
                        ) {
                          Checkbox(
                            checked = item.isPurchased,
                            onCheckedChange = if (canCheckOffKitchen) {
                              { onTogglePurchased(item.id) }
                            } else null,
                            enabled = canCheckOffKitchen,
                            colors = CheckboxDefaults.colors(checkedColor = MintPrimary)
                          )
                          Spacer(modifier = Modifier.width(4.dp))
                          val convertedQty = UnitConverter.convertForMeasurementSystem(
                            amount = item.quantity,
                            unit = item.unit,
                            targetSystem = measurementSystem,
                            ingredientName = item.name
                          )
                          FoodItemThumbnail(
                            name = item.name,
                            category = item.category,
                            customPhotoUri = item.itemPhotoUri,
                            size = 48.dp,
                            quantityText = convertedQty.formatted,
                            subLocation = "Restock to: ${item.storageLocationName.ifBlank { "Pantry / Fridge" }}",
                            subtitleText = item.sourceMealId?.takeIf { it.isNotBlank() } ?: item.restockReason.badgeLabel
                          )
                          Spacer(modifier = Modifier.width(10.dp))
                          Column(modifier = Modifier.weight(1f)) {
                            Row(
                              verticalAlignment = Alignment.CenterVertically,
                              horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                              Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                  fontWeight = FontWeight.Bold,
                                  textDecoration = if (item.isPurchased) TextDecoration.LineThrough else TextDecoration.None,
                                  color = if (item.isPurchased) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                              )
                              Box(
                                modifier = Modifier
                                  .clip(RoundedCornerShape(6.dp))
                                  .background(badgeBgColor)
                                  .padding(horizontal = 6.dp, vertical = 2.dp)
                              ) {
                                Text(
                                  text = item.restockReason.badgeLabel,
                                  style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                  )
                                )
                              }
                            }

                            if (!item.sourceMealId.isNullOrBlank()) {
                              Text(
                                text = item.sourceMealId,
                                style = MaterialTheme.typography.labelSmall.copy(
                                  color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                              )
                            }

                            Text(
                              text = "Restock: ${item.storageLocationName.ifBlank { "Pantry / Fridge" }}",
                              style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                              ),
                              maxLines = 1
                            )
                          }
                        }

                        val convertedDisplay = UnitConverter.convertForMeasurementSystem(
                          amount = item.quantity,
                          unit = item.unit,
                          targetSystem = measurementSystem,
                          ingredientName = item.name
                        )
                        Column(
                          horizontalAlignment = Alignment.End,
                          modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                              converterSeed = Triple(item.quantity, item.unit, item.name)
                            }
                        ) {
                          Text(
                            text = convertedDisplay.formatted,
                            style = MaterialTheme.typography.titleSmall.copy(
                              fontWeight = FontWeight.Bold,
                              color = MaterialTheme.colorScheme.primary
                            )
                          )
                          Text(
                            text = UnitConverter.formatPrice(item.estimatedCostCents),
                            style = MaterialTheme.typography.labelSmall.copy(
                              fontWeight = FontWeight.SemiBold,
                              color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                          )
                        }
                      }

                      Spacer(modifier = Modifier.height(6.dp))

                      // Bottom Multi-User Collaboration Row: "Added by ...", "Bought by ...", & "Assign to Person"
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                          modifier = Modifier.weight(1f)
                        ) {
                          val attributionText = if (item.isPurchased && item.purchasedByMemberName.isNotBlank()) {
                            "Bought by ${item.purchasedByMemberName} (Added by ${item.addedByMemberName.ifBlank { "Household" }})"
                          } else {
                            "Added by ${item.addedByMemberName.ifBlank { "Household" }}"
                          }
                          Text(
                            text = attributionText,
                            style = MaterialTheme.typography.labelSmall.copy(
                              color = if (item.isPurchased) com.example.ui.theme.adaptiveSageAccent() else MaterialTheme.colorScheme.onSurfaceVariant,
                              fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                          )
                        }

                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                          OwnershipLockBadge(
                            createdByName = item.createdByName,
                            canEditOrDelete = canEditItem && canDeleteItem,
                            canEdit = canEditItem,
                            canDelete = canDeleteItem
                          )

                          if (canEditItem) {
                            Box(
                              modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                  if (item.assignedMemberName.isNotBlank())
                                    MaterialTheme.colorScheme.primaryContainer
                                  else
                                    MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { assigningItem = item }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("btn_assign_item_${item.id}")
                            ) {
                              Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                  Icons.Default.AccountCircle,
                                  contentDescription = null,
                                  modifier = Modifier.size(14.dp),
                                  tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                  text = if (item.assignedMemberName.isNotBlank())
                                    item.assignedMemberName
                                  else
                                    "Assign",
                                  style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                  )
                                )
                              }
                            }
                          } else if (item.assignedMemberName.isNotBlank()) {
                            Box(
                              modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                              Text(
                                text = item.assignedMemberName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                  fontWeight = FontWeight.Bold,
                                  color = MaterialTheme.colorScheme.onSurface
                                )
                              )
                            }
                          }

                          if (canDeleteItem) {
                            IconButton(
                              onClick = { onDeleteItem(item.id) },
                              modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                              Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp)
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

        // Bottom Royal Indigo Glass Category Donut Chart & Shopping Insights
        item(key = "grocery_glass_analytics_footer") {
          com.example.familyos.ui.components.ShoppingGlassAnalyticsFooter(
            groceryItems = groceryItems
          )
        }
      }

    // Bottom Sticky Checkout & Add Item Row
    Row(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      if (groceryItems.isNotEmpty()) {
        Button(
          onClick = { showRestockConfirmation = true },
          enabled = canCheckOffKitchen,
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("btn_bottom_checkout_shopping_list"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MintPrimary),
          elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
        ) {
          Icon(
            Icons.Default.ShoppingCartCheckout,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (purchasedCount > 0)
              "Checkout & Restock ($purchasedCount/${groceryItems.size} Checked)"
            else
              "Checkout All ${groceryItems.size} Items (${UnitConverter.formatPrice(totalEstimatedCents)})",
            style = MaterialTheme.typography.labelLarge.copy(
              color = Color.White,
              fontWeight = FontWeight.ExtraBold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      } else {
        Spacer(modifier = Modifier.weight(1f))
      }

      if (canCreateKitchen) {
        FloatingActionButton(
          onClick = { showAddDialog = true },
          modifier = Modifier
            .size(50.dp)
            .testTag("fab_add_grocery"),
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
          Icon(Icons.Default.Add, contentDescription = "Add Item")
        }
      }
    }

    // Add Item Dialog (with Shopper Assignment & Price)
    if (showAddDialog) {
      AddGroceryItemDialog(
        familyMembers = familyMembers,
        activePersonName = activePersonName,
        onDismiss = { showAddDialog = false },
        onConfirm = { newItem ->
          onSaveItem(newItem)
          showAddDialog = false
        }
      )
    }

    // Assign Single Item to Household Person Dialog
    val activeAssigningItem = assigningItem
    if (activeAssigningItem != null && familyMembers.isNotEmpty()) {
      AssignShopperDialog(
        title = "Assign '${activeAssigningItem.name}' to Shopper",
        familyMembers = familyMembers,
        currentMemberId = activeAssigningItem.assignedMemberId,
        onSelectMember = { member ->
          onAssignItemToMember(activeAssigningItem.id, member)
          assigningItem = null
        },
        onDismiss = { assigningItem = null }
      )
    }

    // Assign Store Aisle / Category to Household Person Dialog
    val activeAssigningAisle = assigningAisle
    if (activeAssigningAisle != null && familyMembers.isNotEmpty()) {
      AssignShopperDialog(
        title = "Assign '${activeAssigningAisle.displayName}' Aisle to Shopper",
        familyMembers = familyMembers,
        currentMemberId = null,
        onSelectMember = { member ->
          onAssignAisleToMember(activeAssigningAisle, member)
          assigningAisle = null
        },
        onDismiss = { assigningAisle = null }
      )
    }

    // Print Studio Dialog for Portrait A4 Low-Stock, Out-of-Stock & Meal Shopping List PDF
    if (showPrintStudioDialog) {
      ShoppingListPrintStudioDialog(
        allGroceryItems = groceryItems,
        familyMembers = familyMembers,
        householdName = householdName,
        onDismiss = { showPrintStudioDialog = false },
        onPrintConfirmed = { itemsToPrint, filterLabel, groupByRecipe, twoCol, writeInRows ->
          FamilyDocumentPrinter.printShoppingListPdf(
            context = context,
            groceryItems = itemsToPrint,
            filterTitle = filterLabel,
            householdName = householdName,
            groupingByRecipe = groupByRecipe,
            compactTwoColumn = twoCol,
            blankWriteInRowCount = writeInRows
          )
          onShowBanner("Opening Portrait A4 Shopping List PDF printer ($filterLabel)...")
          showPrintStudioDialog = false
        },
        onSharePdfConfirmed = { itemsToPrint, filterLabel, groupByRecipe, twoCol, writeInRows ->
          val shared = FamilyDocumentPrinter.shareShoppingListPdf(
            context = context,
            groceryItems = itemsToPrint,
            filterTitle = filterLabel,
            householdName = householdName,
            groupingByRecipe = groupByRecipe,
            compactTwoColumn = twoCol,
            blankWriteInRowCount = writeInRows
          )
          if (shared) {
            onShowBanner("Sharing Shopping List PDF ($filterLabel) via WhatsApp, Email, or Messages...")
          } else {
            onShowBanner("Generated Shopping List PDF ($filterLabel).")
          }
          showPrintStudioDialog = false
        }
      )
    }

    // Checkout Confirmation Dialog
    if (showRestockConfirmation) {
      com.example.familyos.ui.components.AdaptiveFormDialog(
        onDismissRequest = { showRestockConfirmation = false },
        title = "Checkout Shopping List ($activePersonName)",
        footer = {
          com.example.familyos.ui.components.AdaptiveDialogActionFooter(
            cancelLabel = "Cancel",
            confirmLabel = if (purchasedCount > 0)
              "Checkout $purchasedCount & Restock"
            else
              "Checkout All ${groceryItems.size}",
            onCancel = { showRestockConfirmation = false },
            onConfirm = {
              showRestockConfirmation = false
              val shouldCheckoutAll = purchasedCount == 0
              onCompleteTripWithOption(shouldCheckoutAll)
            },
            confirmContainerColor = MintPrimary,
            confirmTestTag = "btn_confirm_checkout_dialog"
          )
        }
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (purchasedCount > 0 && purchasedCount < groceryItems.size) {
            Text(
              text = "You have checked off $purchasedCount of ${groceryItems.size} items. Choose whether to checkout only your $purchasedCount checked item(s) or all ${groceryItems.size} items in the list."
            )
            OutlinedButton(
              onClick = {
                showRestockConfirmation = false
                onCompleteTripWithOption(true)
              },
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("btn_confirm_checkout_all_items"),
              shape = RoundedCornerShape(10.dp)
            ) {
              Text(
                text = "Checkout All ${groceryItems.size} Items & Restock Kitchen",
                fontWeight = FontWeight.Bold
              )
            }
          } else if (purchasedCount == 0) {
            Text(
              text = "No individual items are checked off yet. Confirming will mark all ${groceryItems.size} shopping list items as bought by $activePersonName and automatically restock them into your Kitchen Inventory (Pantry, Fridge & Freezer)."
            )
          } else {
            Text(
              text = "All $purchasedCount checked items will be automatically restocked into your Kitchen Inventory (Pantry, Fridge & Freezer) and logged as bought by $activePersonName."
            )
          }
        }
      }
    }
  }
}

/**
 * Interactive Portrait A4 Shopping List Print & PDF Share Studio Dialog:
 * Supports:
 * 1. Urgent List (Ran-Out & Low-Stock Items Only)
 * 2. Meal Plan Ingredients Grouped by Recipe
 * 3. All Needed Items Grouped by Store Aisle
 * 4. Compact 2-Column Paper-Saver Checklist vs Detailed 1-Column Visual Table
 * 5. Configurable Blank Write-In Rows (0, 4, 8, 12) for extra handwritten items
 * 6. Android System Print / Save as PDF + Direct Share PDF via WhatsApp, Email, or Messages
 */
@Composable
fun ShoppingListPrintStudioDialog(
  allGroceryItems: List<GroceryItem>,
  familyMembers: List<FamilyMember>,
  householdName: String,
  onDismiss: () -> Unit,
  onPrintConfirmed: (
    items: List<GroceryItem>,
    filterLabel: String,
    groupingByRecipe: Boolean,
    compactTwoColumn: Boolean,
    blankWriteInRowCount: Int
  ) -> Unit,
  onSharePdfConfirmed: (
    items: List<GroceryItem>,
    filterLabel: String,
    groupingByRecipe: Boolean,
    compactTwoColumn: Boolean,
    blankWriteInRowCount: Int
  ) -> Unit = { _, _, _, _, _ -> }
) {
  val context = LocalContext.current
  // 1 = Urgent (Ran-Out & Low-Stock Only), 3 = Meal Plan Ingredients Grouped by Recipe, 0 = All Needed, 2 = Only Ran Out (0)
  var printScopeMode by remember { mutableIntStateOf(1) }
  var groupingByRecipe by remember { mutableStateOf(false) }
  var compactTwoColumn by remember { mutableStateOf(true) }
  var blankWriteInRowCount by remember { mutableIntStateOf(6) }
  var selectedPersonFilter by remember { mutableStateOf<FamilyMember?>(null) }

  val itemsToPrint = remember(allGroceryItems, printScopeMode, selectedPersonFilter) {
    val filtered = allGroceryItems.filter { item ->
      val scopeMatch = when (printScopeMode) {
        1 -> item.restockReason == GroceryRestockReason.OUT_OF_STOCK || item.restockReason == GroceryRestockReason.LOW_STOCK
        2 -> item.restockReason == GroceryRestockReason.OUT_OF_STOCK
        3 -> item.restockReason == GroceryRestockReason.MEAL_PLAN || (!item.sourceMealId.isNullOrBlank() && !item.sourceMealId.startsWith("Ran Out") && !item.sourceMealId.startsWith("Running Low"))
        else -> true
      }
      val activePerson = selectedPersonFilter
      val personMatch = activePerson == null || item.assignedMemberId == activePerson.id
      scopeMatch && personMatch
    }
    if (filtered.isEmpty()) allGroceryItems else filtered
  }

  val filterTitle = remember(printScopeMode, groupingByRecipe, selectedPersonFilter) {
    val base = when (printScopeMode) {
      1 -> "Urgent List: Ran-Out & Low-Stock Only"
      2 -> "Out-of-Stock (Ran Out = 0) Only"
      3 -> "Meal Plan Ingredients by Recipe"
      else -> if (groupingByRecipe) "All Needed Items by Recipe" else "All Needed Items by Store Aisle"
    }
    val activePerson = selectedPersonFilter
    if (activePerson != null) "$base • ${activePerson.name}'s List" else base
  }

  val previewBitmap = remember(
    itemsToPrint,
    filterTitle,
    householdName,
    groupingByRecipe,
    compactTwoColumn,
    blankWriteInRowCount
  ) {
    FamilyDocumentPrinter.renderShoppingListBitmap(
      groceryItems = itemsToPrint,
      filterTitle = filterTitle,
      householdName = householdName,
      width = 820,
      height = 1160,
      context = context,
      groupingByRecipe = groupingByRecipe,
      compactTwoColumn = compactTwoColumn,
      blankWriteInRowCount = blankWriteInRowCount
    )
  }

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Print & Share Shopping Lists (A4 PDF)",
    subtitle = "Urgent Low/Out • Meal Ingredients by Recipe • 2-Column Saver & Write-In Lines",
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Button(
          onClick = {
            onPrintConfirmed(
              itemsToPrint,
              filterTitle,
              groupingByRecipe,
              compactTwoColumn,
              blankWriteInRowCount
            )
          },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_confirm_print_shopping_list_pdf"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.moodHeroAccent())
        ) {
          Icon(
            Icons.Default.Print,
            contentDescription = null,
            tint = com.example.ui.theme.moodHeroOnAccent(),
            modifier = Modifier.size(17.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Print / Save PDF",
            style = MaterialTheme.typography.labelLarge.copy(
              color = com.example.ui.theme.moodHeroOnAccent(),
              fontWeight = FontWeight.Bold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        Button(
          onClick = {
            onSharePdfConfirmed(
              itemsToPrint,
              filterTitle,
              groupingByRecipe,
              compactTwoColumn,
              blankWriteInRowCount
            )
          },
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("btn_share_shopping_list_pdf"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.moodHeroSurface())
        ) {
          Icon(
            Icons.Default.Group,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(17.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Share PDF",
            style = MaterialTheme.typography.labelLarge.copy(
              color = Color.White,
              fontWeight = FontWeight.ExtraBold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }
  ) {

        // 1. Shopping List Preset & Grouping Mode
        Text(
          text = "1. Choose Shopping List Layout & Scope:",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              label = "🔴 Urgent: Ran-Out & Low-Stock Only",
              selected = printScopeMode == 1,
              onClick = {
                printScopeMode = 1
                groupingByRecipe = false
              }
            )
          }
          item {
            FilterChip(
              label = "🍲 Meal Plan Ingredients by Recipe",
              selected = printScopeMode == 3,
              onClick = {
                printScopeMode = 3
                groupingByRecipe = true
              }
            )
          }
          item {
            FilterChip(
              label = "🛒 All Needed Items (Full List)",
              selected = printScopeMode == 0,
              onClick = {
                printScopeMode = 0
              }
            )
          }
          item {
            FilterChip(
              label = "⚠️ Only Ran Out (0 Remaining)",
              selected = printScopeMode == 2,
              onClick = {
                printScopeMode = 2
                groupingByRecipe = false
              }
            )
          }
        }

        // 2. Format Options: Compact 2-Column Checklist + Recipe vs Aisle Grouping
        Text(
          text = "2. Page Format & Paper-Saver Options:",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              label = "📄 Compact 2-Column Checklist (Save Paper)",
              selected = compactTwoColumn,
              onClick = { compactTwoColumn = true }
            )
          }
          item {
            FilterChip(
              label = "🖼️ Detailed 1-Column Table (With Photos)",
              selected = !compactTwoColumn,
              onClick = { compactTwoColumn = false }
            )
          }
          item {
            FilterChip(
              label = if (groupingByRecipe) "Grouped by: Recipe Title ✓" else "Grouped by: Store Aisle ✓",
              selected = groupingByRecipe,
              onClick = { groupingByRecipe = !groupingByRecipe }
            )
          }
        }

        // 3. Blank Write-In Rows for Extra Handwritten Items
        Text(
          text = "3. Blank Write-In Rows for Extra Handwritten Items:",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(0, 4, 6, 8, 12).forEach { count ->
            item {
              FilterChip(
                label = if (count == 0) "No Blank Rows" else "+$count Blank Write-In Rows",
                selected = blankWriteInRowCount == count,
                onClick = { blankWriteInRowCount = count }
              )
            }
          }
        }

        // 4. Person Filter Selector Chips
        if (familyMembers.isNotEmpty()) {
          Text(
            text = "4. Filter by Assigned Household Shopper (Optional):",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              FilterChip(
                label = "All Household Shoppers",
                selected = selectedPersonFilter == null,
                onClick = { selectedPersonFilter = null }
              )
            }
            items(familyMembers, key = { it.id }) { member ->
              FilterChip(
                label = "${member.name}'s List",
                selected = selectedPersonFilter?.id == member.id,
                onClick = {
                  selectedPersonFilter = if (selectedPersonFilter?.id == member.id) null else member
                }
              )
            }
          }
        }

        // Live Portrait A4 Sheet Preview
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
          shape = RoundedCornerShape(12.dp)
        ) {
          Image(
            bitmap = previewBitmap.asImageBitmap(),
            contentDescription = "Portrait A4 Shopping List Preview",
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
              .fillMaxWidth()
              .aspectRatio(210f / 297f)
          )
        }

  }
}

@Composable
private fun AssignShopperDialog(
  title: String,
  familyMembers: List<FamilyMember>,
  currentMemberId: String?,
  onSelectMember: (FamilyMember?) -> Unit,
  onDismiss: () -> Unit
) {
  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = title,
    subtitle = "Choose which household member is responsible for picking up these items",
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp),
          shape = RoundedCornerShape(12.dp)
        ) {
          Text("Cancel", fontWeight = FontWeight.SemiBold)
        }
        FilledTonalButton(
          onClick = { onSelectMember(null) },
          modifier = Modifier
            .weight(1.2f)
            .heightIn(min = 48.dp),
          shape = RoundedCornerShape(12.dp)
        ) {
          Text("Any Shopper", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  ) {
    familyMembers.forEach { member ->
      val isSelected = currentMemberId == member.id
      OutlinedButton(
        onClick = { onSelectMember(member) },
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp)
      ) {
        Text(
          text = "${member.name} (${member.role})" + if (isSelected) " ✓" else "",
          fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
        )
      }
    }
  }
}

@Composable
fun AddGroceryItemDialog(
  familyMembers: List<FamilyMember> = emptyList(),
  activePersonName: String = "Household Member",
  onDismiss: () -> Unit,
  onConfirm: (GroceryItem) -> Unit
) {
  var name by remember { mutableStateOf("") }
  var quantity by remember { mutableStateOf("1.0") }
  var unit by remember { mutableStateOf("items") }
  var priceDollars by remember { mutableStateOf("3.99") }
  var category by remember { mutableStateOf(InventoryCategory.PRODUCE) }
  var isRanOutItem by remember { mutableStateOf(false) }
  var assignedMember by remember { mutableStateOf<FamilyMember?>(familyMembers.firstOrNull()) }

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Add Household Shopping Item",
    subtitle = "Added by $activePersonName • Synced across household",
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Add to Cart",
        onCancel = onDismiss,
        onConfirm = {
          if (name.isNotBlank()) {
            val parsedCents = ((priceDollars.toDoubleOrNull() ?: 3.99) * 100).toInt().coerceAtLeast(50)
            val item = GroceryItem(
              id = "manual_${UUID.randomUUID()}",
              name = name.trim(),
              category = category,
              quantity = quantity.toDoubleOrNull() ?: 1.0,
              unit = unit.trim(),
              estimatedCostCents = parsedCents,
              isManual = true,
              restockReason = if (isRanOutItem) GroceryRestockReason.OUT_OF_STOCK else GroceryRestockReason.MANUAL,
              addedByMemberName = activePersonName,
              assignedMemberId = assignedMember?.id,
              assignedMemberName = assignedMember?.name ?: ""
            )
            onConfirm(item)
          }
        },
        confirmEnabled = name.isNotBlank()
      )
    }
  ) {
    OutlinedTextField(
      value = name,
      onValueChange = { name = it },
      label = { Text("Item Name (e.g. Sourdough Bread)") },
      modifier = Modifier.fillMaxWidth()
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = quantity,
        onValueChange = { quantity = it },
        label = { Text("Quantity") },
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = unit,
        onValueChange = { unit = it },
        label = { Text("Unit") },
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = priceDollars,
        onValueChange = { priceDollars = it },
        label = { Text("Price ($)") },
        modifier = Modifier.weight(1f)
      )
    }

    // Mark as Ran Out / Low Stock toggle chips
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        label = "🔴 Ran Out (0 Left)",
        selected = isRanOutItem,
        onClick = { isRanOutItem = !isRanOutItem }
      )
    }

    // Assign to Person
    if (familyMembers.isNotEmpty()) {
      Text(
        text = "Assign Shopper:",
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(familyMembers, key = { it.id }) { member ->
          FilterChip(
            label = member.name,
            selected = assignedMember?.id == member.id,
            onClick = { assignedMember = member }
          )
        }
      }
    }
  }
}
