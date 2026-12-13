package com.example.familyos.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.familyos.domain.FamilyDocumentPrinter
import com.example.familyos.domain.FoodPhotoProvider
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.InventoryMovement
import com.example.familyos.model.MeasurementSystemPreference
import com.example.familyos.model.StorageLocation
import com.example.familyos.ui.components.FilterChip
import com.example.familyos.ui.components.FoodItemThumbnail
import com.example.familyos.ui.components.GovernanceActionBanner
import com.example.familyos.ui.components.MeasurementSystemSwitcherBar
import com.example.familyos.ui.components.OwnershipLockBadge
import com.example.familyos.ui.components.QuickMeasurementConverterDialog
import com.example.familyos.ui.components.StorageLocationThumbnail
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.AmberAlertContainer
import com.example.ui.theme.RoseAllergy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun KitchenInventoryScreen(
  inventory: List<InventoryItem>,
  selectedLocation: StorageLocation?,
  onSelectLocation: (StorageLocation?) -> Unit,
  onSaveItem: (InventoryItem) -> Unit,
  onDeleteItem: (String) -> Unit,
  movements: List<InventoryMovement> = emptyList(),
  activePersonName: String = "Household Member",
  householdName: String = "Shared Family Household",
  initialFilterLowOrOutOnly: Boolean = false,
  onSyncLowStockToCart: () -> Unit = {},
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
  var editingItem by remember { mutableStateOf<InventoryItem?>(null) }
  var trackingItem by remember { mutableStateOf<InventoryItem?>(null) }
  var converterSeed by remember { mutableStateOf<Triple<Double, String, String>?>(null) }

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
  // 0 = Visual Database Table View, 1 = Grouped by Storage Location, 2 = Photo Cards View
  var viewLayoutMode by remember { mutableIntStateOf(0) }
  var searchQuery by remember { mutableStateOf("") }
  var filterExpiringOnly by remember { mutableStateOf(false) }
  var filterLowOrOutOnly by remember(initialFilterLowOrOutOnly) { mutableStateOf(initialFilterLowOrOutOnly) }

  val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
  val todayStr = remember { dateFormat.format(Date()) }

  val isItemExpiringSoon: (InventoryItem) -> Boolean = { item ->
    item.quantity > 0.001 && (
      item.isLeftover ||
        (item.expirationDate.isNotBlank() &&
          (UnitConverter.daysBetweenDates(todayStr, item.expirationDate) ?: 999) <= 3)
      )
  }

  val filteredItems = inventory.filter { item ->
    val matchesLoc = selectedLocation == null || item.location == selectedLocation
    val matchesQuery = searchQuery.isBlank() ||
        item.name.contains(searchQuery, ignoreCase = true) ||
        item.subLocation.contains(searchQuery, ignoreCase = true) ||
        item.category.displayName.contains(searchQuery, ignoreCase = true) ||
        item.notes.contains(searchQuery, ignoreCase = true)
    val matchesExp = !filterExpiringOnly || isItemExpiringSoon(item)
    val matchesLow = !filterLowOrOutOnly || item.needsRestock
    matchesLoc && matchesQuery && matchesExp && matchesLow
  }

  // Only sum in-stock items (quantity > 0.001) so out-of-stock (0 qty) rows do not inflate current kitchen value
  val totalEstimatedValueCents = filteredItems
    .filter { it.quantity > 0.001 }
    .sumOf { it.priceCents.coerceAtLeast(0) }
  val expiringCount = inventory.count { isItemExpiringSoon(it) }
  val outOfStockCount = inventory.count { it.isOutOfStock }
  val runningLowOnlyCount = inventory.count { it.isRunningLow }
  val lowStockCount = inventory.count { it.needsRestock } // runningLowOnlyCount + outOfStockCount

  val metrics = com.example.familyos.ui.components.rememberResponsiveMetrics()
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .then(com.example.familyos.ui.components.responsiveScreenContainerModifier())
    ) {
      val listState = rememberLazyListState()
      val isScrolled by remember {
        derivedStateOf {
          listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 20
        }
      }
      var showHeaderTools by remember { mutableStateOf(true) }

      Spacer(modifier = Modifier.height(4.dp))

      // 1. Compact Search Bar + View Switcher + Tools Toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            Icons.Default.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
          ) {
            if (searchQuery.isEmpty()) {
              Text(
                text = "Search item, shelf, or category...",
                style = MaterialTheme.typography.bodySmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            BasicTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              singleLine = true,
              textStyle = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
              ),
              cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("inventory_search_input")
            )
          }
          if (searchQuery.isNotBlank()) {
            IconButton(
              onClick = { searchQuery = "" },
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Icon(
                Icons.Default.Clear,
                contentDescription = "Clear search",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }

        // View Mode Switcher
        OutlinedButton(
          onClick = { viewLayoutMode = (viewLayoutMode + 1) % 3 },
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier
            .heightIn(min = 44.dp)
            .testTag("btn_toggle_inventory_table_view")
        ) {
          Text(
            text = when (viewLayoutMode) {
              0 -> "By Location"
              1 -> "Photo Cards"
              else -> "Table View"
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1
          )
        }

        // Toggle Print/Sync Tools Pill
        Box(
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
              if (showHeaderTools && !isScrolled) com.example.ui.theme.moodHeroSurface()
              else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable { showHeaderTools = !showHeaderTools }
            .padding(horizontal = 12.dp),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            Icons.Default.Print,
            contentDescription = "Toggle Print Tools",
            tint = if (showHeaderTools && !isScrolled) com.example.ui.theme.moodHeroAccent() else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
          )
        }
      }

      // 1b. Compact Ingredient Measurement System Switcher
      AnimatedVisibility(visible = !isScrolled) {
        Column {
          Spacer(modifier = Modifier.height(6.dp))
          MeasurementSystemSwitcherBar(
            activeSystem = measurementSystem,
            onSelectSystem = onSelectMeasurementSystem,
            onOpenConverter = {
              val first = inventory.firstOrNull()
              converterSeed = if (first != null) {
                Triple(first.quantity, first.unit, first.name)
              } else {
                Triple(1.0, "lbs", "Chicken Breasts")
              }
            },
            compact = true
          )
        }
      }

      // 2. Visual Food Inventory Summary & Print PDF Controls
      AnimatedVisibility(visible = showHeaderTools && !isScrolled) {
        Column {
          Spacer(modifier = Modifier.height(6.dp))
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.moodHeroSurface())
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Text(
                text = "Pantry (${filteredItems.size} items) • ${UnitConverter.formatPrice(totalEstimatedValueCents)} • Exp: $expiringCount • Restock: $lowStockCount",
                style = MaterialTheme.typography.labelMedium.copy(
                  color = com.example.ui.theme.moodHeroInk(),
                  fontWeight = FontWeight.SemiBold
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Button(
                  onClick = {
                    FamilyDocumentPrinter.printInventoryTablePdf(
                      context = context,
                      inventory = filteredItems,
                      selectedLocation = selectedLocation,
                      groupedByLocation = false
                    )
                    onShowBanner("Opening Portrait A4 Visual Inventory Database Table PDF printer...")
                  },
                  shape = RoundedCornerShape(10.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = com.example.ui.theme.moodHeroAccent()),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("btn_print_inventory_table")
                ) {
                  Icon(
                    Icons.Default.Print,
                    contentDescription = null,
                    tint = com.example.ui.theme.moodHeroOnAccent(),
                    modifier = Modifier.size(15.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Print Table",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = com.example.ui.theme.moodHeroOnAccent(),
                      fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                  )
                }

                Button(
                  onClick = {
                    FamilyDocumentPrinter.printInventoryTablePdf(
                      context = context,
                      inventory = filteredItems,
                      selectedLocation = selectedLocation,
                      groupedByLocation = true
                    )
                    onShowBanner("Opening Portrait A4 Location-Grouped Inventory Database PDF printer...")
                  },
                  shape = RoundedCornerShape(10.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                  ),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("btn_print_inventory_by_location")
                ) {
                  Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Print By Location",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = MaterialTheme.colorScheme.onSurface,
                      fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                  )
                }

                Button(
                  onClick = {
                    val lowStockGroceries = com.example.familyos.domain.GroceryCalculator.buildLowAndOutOfStockGroceryItems(
                      inventory = inventory,
                      addedByMemberName = activePersonName
                    )
                    FamilyDocumentPrinter.printShoppingListPdf(
                      context = context,
                      groceryItems = lowStockGroceries,
                      filterTitle = "Running-Low & Out-of-Stock Inventory Items",
                      householdName = householdName
                    )
                    onShowBanner("Printing Portrait A4 Shopping List for ${lowStockGroceries.size} running-low & ran-out items...")
                  },
                  shape = RoundedCornerShape(10.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                  ),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("btn_print_low_stock_from_inventory")
                ) {
                  Icon(
                    Icons.Default.Print,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Print Low/Out ($lowStockCount)",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                  )
                }

                OutlinedButton(
                  onClick = {
                    onSyncLowStockToCart()
                    onShowBanner("Synced $lowStockCount low-stock & ran-out items to Shared Shopping List!")
                  },
                  enabled = canCreateKitchen,
                  shape = RoundedCornerShape(10.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("btn_send_low_stock_to_cart")
                ) {
                  Text(
                    text = "Send Low to List",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = com.example.ui.theme.moodHeroInk(),
                      fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                  )
                }
              }
            }
          }
        }
      }

      if (!canCreateKitchen || !canCheckOffKitchen) {
        Spacer(modifier = Modifier.height(4.dp))
        GovernanceActionBanner(
          message = if (!canCheckOffKitchen) {
            "View-only Kitchen Pantry access. Only authorized members can update stock or add items."
          } else {
            "Check-off mode: you can adjust stock counts, while adding or editing items is restricted."
          },
          isWarning = !canCheckOffKitchen
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      // 3. Location Zone & Expiry Filter Chips
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        item {
          FilterChip(
            label = "All Zones (${inventory.size})",
            selected = selectedLocation == null && !filterExpiringOnly && !filterLowOrOutOnly,
            onClick = {
              onSelectLocation(null)
              filterExpiringOnly = false
              filterLowOrOutOnly = false
            }
          )
        }
        item {
          FilterChip(
            label = "🚨 Low / Ran Out ($lowStockCount • $outOfStockCount out)",
            selected = filterLowOrOutOnly,
            onClick = { filterLowOrOutOnly = !filterLowOrOutOnly }
          )
        }
        item {
          FilterChip(
            label = "⚠️ Expiring ($expiringCount)",
            selected = filterExpiringOnly,
            onClick = { filterExpiringOnly = !filterExpiringOnly }
          )
        }
        items(StorageLocation.values()) { loc ->
          val count = inventory.count { it.location == loc }
          FilterChip(
            label = "${loc.displayName} ($count)",
            selected = selectedLocation == loc,
            onClick = { onSelectLocation(if (selectedLocation == loc) null else loc) }
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      if (filteredItems.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 80.dp),
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "No inventory items match your filter",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Tap the + button to collect a food item with item & storage location photos.",
              style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        }
      } else if (viewLayoutMode == 0) {
        // MODE 0: Visual Database Table View with Item Photo + Location Photo + Shelf/Bin + Edit/Track/Delete
        Card(
          modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 80.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .testTag("inventory_table_view"),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
          Column(modifier = Modifier.fillMaxSize()) {
            // Table Header Row
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .background(com.example.ui.theme.moodHeroSurface())
                .padding(horizontal = 12.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Item",
                color = com.example.ui.theme.moodHeroInk(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(0.32f)
              )
              Text(
                text = "Location",
                color = com.example.ui.theme.moodHeroInk(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(0.28f)
              )
              Text(
                text = "Stock / Exp",
                color = com.example.ui.theme.moodHeroInk(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(0.20f)
              )
              Text(
                text = "Actions",
                color = com.example.ui.theme.moodHeroInk(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(0.20f)
              )
            }

            LazyColumn(
              state = listState,
              modifier = Modifier.fillMaxSize()
            ) {
              itemsIndexed(filteredItems, key = { _, it -> it.id }) { idx, item ->
                val isExpiringSoon = item.expirationDate.isNotBlank() && item.expirationDate <= todayStr
                val canEditOrDelete = actorGovernance.canEditOrDelete(
                  createdByUid = item.createdByUid,
                  createdByMemberId = item.createdByMemberId,
                  createdByName = item.createdByName
                )
                val rowBg = if (idx % 2 == 1)
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                else
                  Color.Transparent

                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .background(rowBg)
                    .clickable(enabled = canEditOrDelete) { editingItem = item }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  // Column 1: Food Item Photo + Name + Category
                  Row(
                    modifier = Modifier.weight(0.32f),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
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
                      size = 38.dp,
                      quantityText = convertedQty.formatted,
                      location = item.location,
                      subLocation = item.subLocation,
                      customLocationPhotoUri = item.locationPhotoUri,
                      subtitleText = if (item.expirationDate.isNotBlank()) "Expires: ${item.expirationDate}" else "",
                      onUpdateItemPhotoUri = { newUri ->
                        if (canEditOrDelete) {
                          onSaveItem(item.copy(itemPhotoUri = newUri, updatedByMemberName = activePersonName))
                          onShowBanner("Updated item photo for '${item.name}'")
                        } else {
                          onShowBanner("Only ${item.createdByName.ifBlank { "the creator" }} or an Admin can edit '${item.name}'.")
                        }
                      },
                      onUpdateLocationPhotoUri = { newShelfUri ->
                        if (canEditOrDelete) {
                          onSaveItem(item.copy(locationPhotoUri = newShelfUri, updatedByMemberName = activePersonName))
                          onShowBanner("Updated shelf location photo for '${item.name}'")
                        } else {
                          onShowBanner("Only ${item.createdByName.ifBlank { "the creator" }} or an Admin can edit '${item.name}'.")
                        }
                      }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                      Text(
                        text = item.name,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      Text(
                        text = "${item.category.displayName} • ${UnitConverter.formatPrice(item.priceCents)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      if (!canEditOrDelete) {
                        OwnershipLockBadge(
                          createdByName = item.createdByName,
                          canEditOrDelete = false
                        )
                      }
                    }
                  }

                  // Column 2: Storage Location Photo + Zone + Custom Shelf/Bin Spot
                  Row(
                    modifier = Modifier.weight(0.28f),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    val convertedLocQty = UnitConverter.convertForMeasurementSystem(
                      amount = item.quantity,
                      unit = item.unit,
                      targetSystem = measurementSystem,
                      ingredientName = item.name
                    )
                    StorageLocationThumbnail(
                      location = item.location,
                      subLocation = item.subLocation,
                      customLocationPhotoUri = item.locationPhotoUri,
                      size = 34.dp,
                      itemName = item.name,
                      itemCategory = item.category,
                      customItemPhotoUri = item.itemPhotoUri,
                      quantityText = convertedLocQty.formatted,
                      onUpdateLocationPhotoUri = { newShelfUri ->
                        if (canEditOrDelete) {
                          onSaveItem(item.copy(locationPhotoUri = newShelfUri, updatedByMemberName = activePersonName))
                          onShowBanner("Updated shelf location photo for '${item.name}'")
                        } else {
                          onShowBanner("Only ${item.createdByName.ifBlank { "the creator" }} or an Admin can edit '${item.name}'.")
                        }
                      },
                      onUpdateItemPhotoUri = { newUri ->
                        if (canEditOrDelete) {
                          onSaveItem(item.copy(itemPhotoUri = newUri, updatedByMemberName = activePersonName))
                          onShowBanner("Updated item photo for '${item.name}'")
                        } else {
                          onShowBanner("Only ${item.createdByName.ifBlank { "the creator" }} or an Admin can edit '${item.name}'.")
                        }
                      }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                      Text(
                        text = item.location.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      Text(
                        text = item.subLocation.ifBlank { "Shelf" },
                        style = MaterialTheme.typography.labelSmall.copy(
                          color = MaterialTheme.colorScheme.primary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }

                  // Column 3: Stock Level + Expiry Date
                  Column(modifier = Modifier.weight(0.20f)) {
                    Text(
                      text = UnitConverter.convertForMeasurementSystem(
                        amount = item.quantity,
                        unit = item.unit,
                        targetSystem = measurementSystem,
                        ingredientName = item.name
                      ).formatted,
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                      ),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = item.expirationDate.ifBlank { "No exp" },
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isExpiringSoon) FontWeight.Bold else FontWeight.Normal,
                        color = if (isExpiringSoon) RoseAllergy else MaterialTheme.colorScheme.onSurfaceVariant
                      ),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }

                  // Column 4: Edit, Track History, and Delete Actions
                  Row(
                    modifier = Modifier.weight(0.20f),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    if (canEditOrDelete) {
                      IconButton(
                        onClick = { editingItem = item },
                        modifier = Modifier
                          .size(32.dp)
                          .testTag("btn_edit_inventory_${item.id}")
                      ) {
                        Icon(
                          Icons.Default.Edit,
                          contentDescription = "Edit Item",
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(16.dp)
                        )
                      }
                    }
                    IconButton(
                      onClick = { trackingItem = item },
                      modifier = Modifier
                        .size(32.dp)
                        .testTag("btn_track_inventory_${item.id}")
                    ) {
                      Icon(
                        Icons.Default.History,
                        contentDescription = "Track Stock & History",
                        tint = com.example.ui.theme.adaptiveSlateAccent(),
                        modifier = Modifier.size(16.dp)
                      )
                    }
                    if (canEditOrDelete) {
                      IconButton(
                        onClick = {
                          onDeleteItem(item.id)
                          onShowBanner("Deleted '${item.name}' from Food Inventory Database.")
                        },
                        modifier = Modifier
                          .size(32.dp)
                          .testTag("btn_delete_inventory_${item.id}")
                      ) {
                        Icon(
                          Icons.Default.Delete,
                          contentDescription = "Delete Item",
                          tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                          modifier = Modifier.size(16.dp)
                        )
                      }
                    }
                  }
                }
              }
              item(key = "inventory_glass_analytics_footer") {
                Box(modifier = Modifier.padding(12.dp)) {
                  com.example.familyos.ui.components.InventoryGlassAnalyticsFooter(
                    inventory = inventory,
                    onSyncLowStockToCart = {
                      onSyncLowStockToCart()
                      onShowBanner("Synced low-stock items to Shared Shopping List!")
                    }
                  )
                }
              }
            }
          }
        }
      } else if (viewLayoutMode == 1) {
        // MODE 1: Grouped by Storage Location View with Shelf/Bin Spots & Dual Photos
        LazyColumn(
          state = listState,
          modifier = Modifier
            .fillMaxSize()
            .testTag("inventory_grouped_location_view"),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          contentPadding = PaddingValues(bottom = 88.dp)
        ) {
          StorageLocation.values().forEach { zone ->
            val zoneItems = filteredItems.filter { it.location == zone }
            if (zoneItems.isNotEmpty()) {
              item(key = "header_${zone.name}") {
                Card(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(14.dp),
                  colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.moodHeroSurface())
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = "${zone.displayName} (${zoneItems.size} items)",
                      style = MaterialTheme.typography.titleSmall.copy(
                        color = com.example.ui.theme.moodHeroInk(),
                        fontWeight = FontWeight.Bold
                      )
                    )
                    Text(
                      text = "Zone Value: ${UnitConverter.formatPrice(zoneItems.sumOf { it.priceCents })}",
                      style = MaterialTheme.typography.labelSmall.copy(color = com.example.ui.theme.moodHeroAccentSoft())
                    )
                  }
                }
              }

              items(zoneItems, key = { it.id }) { item ->
                val canEditOrDelete = actorGovernance.canEditOrDelete(
                  createdByUid = item.createdByUid,
                  createdByMemberId = item.createdByMemberId,
                  createdByName = item.createdByName
                )
                InventoryVisualCard(
                  item = item,
                  todayStr = todayStr,
                  measurementSystem = measurementSystem,
                  canEditOrDelete = canEditOrDelete,
                  canAdjustStock = canCheckOffKitchen,
                  onEdit = { editingItem = item },
                  onTrack = { trackingItem = item },
                  onAdjustQty = { newQty ->
                    onSaveItem(item.copy(quantity = newQty.coerceAtLeast(0.0), updatedByMemberName = activePersonName))
                  },
                  onDelete = {
                    onDeleteItem(item.id)
                    onShowBanner("Deleted '${item.name}' from inventory.")
                  },
                  onUpdateItemPhoto = { newUri ->
                    if (canEditOrDelete) {
                      onSaveItem(item.copy(itemPhotoUri = newUri, updatedByMemberName = activePersonName))
                      onShowBanner("Updated item photo for '${item.name}'")
                    } else {
                      onShowBanner("Only ${item.createdByName.ifBlank { "the creator" }} or an Admin can edit '${item.name}'.")
                    }
                  },
                  onUpdateLocationPhoto = { newShelfUri ->
                    if (canEditOrDelete) {
                      onSaveItem(item.copy(locationPhotoUri = newShelfUri, updatedByMemberName = activePersonName))
                      onShowBanner("Updated shelf location photo for '${item.name}'")
                    } else {
                      onShowBanner("Only ${item.createdByName.ifBlank { "the creator" }} or an Admin can edit '${item.name}'.")
                    }
                  }
                )
              }
            }
          }
          item(key = "inventory_glass_analytics_footer_loc") {
            com.example.familyos.ui.components.InventoryGlassAnalyticsFooter(
              inventory = inventory,
              onSyncLowStockToCart = {
                onSyncLowStockToCart()
                onShowBanner("Synced low-stock items to Shared Shopping List!")
              }
            )
          }
        }
      } else {
        // MODE 2: Rich Photo Cards View
        LazyColumn(
          state = listState,
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          contentPadding = PaddingValues(bottom = 88.dp)
        ) {
          items(filteredItems, key = { it.id }) { item ->
            val canEditOrDelete = actorGovernance.canEditOrDelete(
              createdByUid = item.createdByUid,
              createdByMemberId = item.createdByMemberId,
              createdByName = item.createdByName
            )
            InventoryVisualCard(
              item = item,
              todayStr = todayStr,
              measurementSystem = measurementSystem,
              canEditOrDelete = canEditOrDelete,
              canAdjustStock = canCheckOffKitchen,
              onEdit = { editingItem = item },
              onTrack = { trackingItem = item },
              onAdjustQty = { newQty ->
                onSaveItem(item.copy(quantity = newQty.coerceAtLeast(0.0), updatedByMemberName = activePersonName))
              },
              onDelete = {
                onDeleteItem(item.id)
                onShowBanner("Deleted '${item.name}' from inventory.")
              },
              onUpdateItemPhoto = { newUri ->
                if (canEditOrDelete) {
                  onSaveItem(item.copy(itemPhotoUri = newUri, updatedByMemberName = activePersonName))
                  onShowBanner("Updated item photo for '${item.name}'")
                } else {
                  onShowBanner("Only ${item.createdByName.ifBlank { "the creator" }} or an Admin can edit '${item.name}'.")
                }
              },
              onUpdateLocationPhoto = { newShelfUri ->
                if (canEditOrDelete) {
                  onSaveItem(item.copy(locationPhotoUri = newShelfUri, updatedByMemberName = activePersonName))
                  onShowBanner("Updated shelf location photo for '${item.name}'")
                } else {
                  onShowBanner("Only ${item.createdByName.ifBlank { "the creator" }} or an Admin can edit '${item.name}'.")
                }
              }
            )
          }
          item(key = "inventory_glass_analytics_footer_cards") {
            com.example.familyos.ui.components.InventoryGlassAnalyticsFooter(
              inventory = inventory,
              onSyncLowStockToCart = {
                onSyncLowStockToCart()
                onShowBanner("Synced low-stock items to Shared Shopping List!")
              }
            )
          }
        }
      }
    }

    // Floating Action Button to collect a new inventory item
    if (canCreateKitchen) {
      FloatingActionButton(
        onClick = { showAddDialog = true },
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(16.dp)
          .testTag("fab_add_inventory"),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
      ) {
        Icon(Icons.Default.Add, contentDescription = "Collect Food Item")
      }
    }

    // Add New Inventory Item Dialog
    if (showAddDialog) {
      AddEditInventoryDialog(
        initialItem = null,
        defaultLocation = selectedLocation ?: StorageLocation.REFRIGERATOR,
        onDismiss = { showAddDialog = false },
        onConfirm = { newItem ->
          onSaveItem(newItem)
          onShowBanner("Collected '${newItem.name}' (${newItem.location.displayName} • ${newItem.subLocation.ifBlank { "Shelf" }}) into database!")
          showAddDialog = false
        },
        onDelete = null
      )
    }

    // Edit Existing Inventory Item Dialog
    editingItem?.let { currentEditing ->
      AddEditInventoryDialog(
        initialItem = currentEditing,
        defaultLocation = currentEditing.location,
        onDismiss = { editingItem = null },
        onConfirm = { updatedItem ->
          onSaveItem(updatedItem)
          onShowBanner("Updated '${updatedItem.name}' in Food Inventory Database!")
          editingItem = null
        },
        onDelete = { idToDelete ->
          onDeleteItem(idToDelete)
          onShowBanner("Deleted item from Food Inventory Database.")
          editingItem = null
        }
      )
    }

    // Track Stock & Movement Audit History Dialog
    trackingItem?.let { currentTracking ->
      val liveItem = inventory.find { it.id == currentTracking.id } ?: currentTracking
      val canEditTracked = actorGovernance.canEditOrDelete(
        createdByUid = liveItem.createdByUid,
        createdByMemberId = liveItem.createdByMemberId,
        createdByName = liveItem.createdByName
      )
      TrackInventoryItemDialog(
        item = liveItem,
        movements = movements.filter { it.itemId == liveItem.id || it.itemName.equals(liveItem.name, ignoreCase = true) },
        canEditOrDelete = canEditTracked,
        canAdjustStock = canCheckOffKitchen,
        onAdjustQuantity = { updated ->
          onSaveItem(updated)
          trackingItem = updated
          onShowBanner("Tracked stock update: ${updated.name} → ${UnitConverter.formatQuantity(updated.quantity)} ${updated.unit}")
        },
        onOpenEdit = {
          val target = liveItem
          trackingItem = null
          editingItem = target
        },
        onDismiss = { trackingItem = null }
      )
    }
  }
}

@Composable
private fun InventoryVisualCard(
  item: InventoryItem,
  todayStr: String,
  measurementSystem: MeasurementSystemPreference = MeasurementSystemPreference.IMPERIAL,
  canEditOrDelete: Boolean = true,
  canAdjustStock: Boolean = true,
  onEdit: () -> Unit,
  onTrack: () -> Unit,
  onAdjustQty: (Double) -> Unit,
  onDelete: () -> Unit,
  onUpdateItemPhoto: (String) -> Unit = {},
  onUpdateLocationPhoto: (String) -> Unit = {}
) {
  val isExpiringSoon = item.expirationDate.isNotBlank() && item.expirationDate <= todayStr
  val convertedDisplay = UnitConverter.convertForMeasurementSystem(
    amount = item.quantity,
    unit = item.unit,
    targetSystem = measurementSystem,
    ingredientName = item.name
  )

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(enabled = canEditOrDelete) { onEdit() },
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Dual Thumbnails: Food Item Photo + Storage Location Photo
        Row(
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          FoodItemThumbnail(
            name = item.name,
            category = item.category,
            customPhotoUri = item.itemPhotoUri,
            size = 54.dp,
            quantityText = convertedDisplay.formatted,
            location = item.location,
            subLocation = item.subLocation,
            customLocationPhotoUri = item.locationPhotoUri,
            subtitleText = if (item.expirationDate.isNotBlank()) "Expires: ${item.expirationDate}" else "",
            onUpdateItemPhotoUri = onUpdateItemPhoto,
            onUpdateLocationPhotoUri = onUpdateLocationPhoto
          )
          StorageLocationThumbnail(
            location = item.location,
            subLocation = item.subLocation,
            customLocationPhotoUri = item.locationPhotoUri,
            size = 44.dp,
            itemName = item.name,
            itemCategory = item.category,
            customItemPhotoUri = item.itemPhotoUri,
            quantityText = convertedDisplay.formatted,
            onUpdateLocationPhotoUri = onUpdateLocationPhoto,
            onUpdateItemPhotoUri = onUpdateItemPhoto
          )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = item.name,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            if (item.isLeftover) {
              Spacer(modifier = Modifier.width(6.dp))
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(AmberAlertContainer)
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text(
                  text = "LEFTOVER",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = AmberAlert
                  )
                )
              }
            }
          }

          Text(
            text = "${item.location.displayName} • ${item.subLocation.ifBlank { "Standard Shelf" }}",
            style = MaterialTheme.typography.labelSmall.copy(
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold
            )
          )

          Text(
            text = "${item.category.displayName} • Value: ${UnitConverter.formatPrice(item.priceCents)}" +
                if (item.notes.isNotBlank()) " • ${item.notes}" else "",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )

          if (item.expirationDate.isNotBlank()) {
            Text(
              text = if (isExpiringSoon) "Expiring: ${item.expirationDate}" else "Expires: ${item.expirationDate}",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isExpiringSoon) FontWeight.Bold else FontWeight.Normal,
                color = if (isExpiringSoon) RoseAllergy else MaterialTheme.colorScheme.onSurfaceVariant
              )
            )
          }
          OwnershipLockBadge(
            createdByName = item.createdByName,
            canEditOrDelete = canEditOrDelete
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Bottom Action Row: Quick Stock +/- Controls + Edit + Track History + Delete
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
          IconButton(
            onClick = { onAdjustQty((item.quantity - 1.0).coerceAtLeast(0.0)) },
            enabled = canAdjustStock,
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Icon(Icons.Default.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
          }

          Text(
            text = convertedDisplay.formatted,
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.padding(horizontal = 6.dp)
          )

          IconButton(
            onClick = { onAdjustQty(item.quantity + 1.0) },
            enabled = canAdjustStock,
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Icon(Icons.Default.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (canEditOrDelete) {
            TextButton(
              onClick = onEdit,
              modifier = Modifier.minimumInteractiveComponentSize(),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Edit", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
          }

          TextButton(
            onClick = onTrack,
            modifier = Modifier.minimumInteractiveComponentSize(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
          ) {
            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Track", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          }

          if (canEditOrDelete) {
            IconButton(
              onClick = onDelete,
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Icon(
                Icons.Default.Delete,
                contentDescription = "Delete",
                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun AddEditInventoryDialog(
  initialItem: InventoryItem?,
  defaultLocation: StorageLocation,
  onDismiss: () -> Unit,
  onConfirm: (InventoryItem) -> Unit,
  onDelete: ((String) -> Unit)? = null
) {
  val context = LocalContext.current
  val isEditing = initialItem != null

  var name by remember { mutableStateOf(initialItem?.name ?: "") }
  var quantity by remember { mutableStateOf(initialItem?.quantity?.toString() ?: "1.0") }
  var unit by remember { mutableStateOf(initialItem?.unit ?: "pieces") }
  var minStockLevel by remember { mutableStateOf(initialItem?.minStockLevel?.toString() ?: "1.0") }
  var priceDollars by remember {
    mutableStateOf(
      if (initialItem != null && initialItem.priceCents > 0)
        String.format(Locale.US, "%.2f", initialItem.priceCents / 100.0)
      else "3.99"
    )
  }
  var location by remember { mutableStateOf(initialItem?.location ?: defaultLocation) }
  var subLocation by remember {
    mutableStateOf(
      initialItem?.subLocation?.ifBlank {
        FoodPhotoProvider.getSuggestedShelfSpots(initialItem.location).firstOrNull() ?: ""
      } ?: FoodPhotoProvider.getSuggestedShelfSpots(defaultLocation).firstOrNull().orEmpty()
    )
  }
  var category by remember { mutableStateOf(initialItem?.category ?: InventoryCategory.PRODUCE) }
  var expirationDate by remember { mutableStateOf(initialItem?.expirationDate ?: "") }
  var notes by remember { mutableStateOf(initialItem?.notes ?: "") }
  var isLeftover by remember { mutableStateOf(initialItem?.isLeftover ?: false) }

  var itemPhotoUri by remember { mutableStateOf(initialItem?.itemPhotoUri ?: "") }
  var locationPhotoUri by remember { mutableStateOf(initialItem?.locationPhotoUri ?: "") }
  // Track which photo target ("item" or "location") is requesting the camera
  var activeCameraTarget by remember { mutableStateOf("item") }

  // Camera capture launcher for Food Item Photo
  val itemCameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicturePreview()
  ) { bmp ->
    if (bmp != null) {
      val savedUri = FoodPhotoProvider.saveCapturedBitmapToInternalStorage(context, bmp, "item_cam")
      if (savedUri.isNotBlank()) {
        itemPhotoUri = savedUri
      }
    }
  }

  // Camera capture launcher for Storage Location Photo
  val locationCameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicturePreview()
  ) { bmp ->
    if (bmp != null) {
      val savedUri = FoodPhotoProvider.saveCapturedBitmapToInternalStorage(context, bmp, "loc_cam")
      if (savedUri.isNotBlank()) {
        locationPhotoUri = savedUri
      }
    }
  }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      if (activeCameraTarget == "location") {
        locationCameraLauncher.launch(null)
      } else {
        itemCameraLauncher.launch(null)
      }
    }
  }

  // Zero-permission Android Photo Picker for Food Item Photo
  val itemGalleryLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      itemPhotoUri = FoodPhotoProvider.copyPickerUriToInternalStorage(context, uri, "item_gal")
    }
  }

  // Zero-permission Android Photo Picker for Storage Location Photo
  val locationGalleryLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      locationPhotoUri = FoodPhotoProvider.copyPickerUriToInternalStorage(context, uri, "loc_gal")
    }
  }

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (isEditing) "Edit Inventory Item & Location" else "Collect Food Item & Location",
    subtitle = "Capture item photo, storage location photo & exact shelf/bin spot",
    headerTrailing = if (initialItem != null && onDelete != null) {
      {
        IconButton(
          onClick = { onDelete(initialItem.id) },
          modifier = Modifier.testTag("dialog_delete_inventory_btn")
        ) {
          Icon(
            Icons.Default.Delete,
            contentDescription = "Delete Item",
            tint = MaterialTheme.colorScheme.error
          )
        }
      }
    } else null,
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = if (isEditing) "Save Changes" else "Save Item",
        onCancel = onDismiss,
        onConfirm = {
          if (name.isNotBlank()) {
            val parsedCents = ((priceDollars.toDoubleOrNull() ?: 3.99) * 100).toInt().coerceAtLeast(0)
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val item = InventoryItem(
              id = initialItem?.id ?: "inv_${UUID.randomUUID()}",
              name = name.trim(),
              category = category,
              location = location,
              quantity = quantity.toDoubleOrNull() ?: 1.0,
              unit = unit.trim().ifBlank { "pieces" },
              minStockLevel = minStockLevel.toDoubleOrNull() ?: 1.0,
              purchaseDate = initialItem?.purchaseDate?.ifBlank { todayStr } ?: todayStr,
              expirationDate = expirationDate.trim(),
              priceCents = parsedCents,
              barcode = initialItem?.barcode ?: "",
              isLeftover = isLeftover,
              subLocation = subLocation.trim(),
              itemPhotoUri = itemPhotoUri,
              locationPhotoUri = locationPhotoUri,
              notes = notes.trim()
            )
            onConfirm(item)
          }
        },
        confirmEnabled = name.isNotBlank(),
        confirmTestTag = "btn_save_inventory_item"
      )
    }
  ) {

        // DUAL PHOTO COLLECTOR ROW: 1) Food Item Photo + 2) Storage Location Photo
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          // 1. Food Item Photo Card
          Card(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Text(
                text = "1. Food Item Picture",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold)
              )
              FoodItemThumbnail(
                name = name.ifBlank { "Food Item" },
                category = category,
                customPhotoUri = itemPhotoUri,
                size = 64.dp
              )
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                  onClick = {
                    activeCameraTarget = "item"
                    val hasCam = ContextCompat.checkSelfPermission(
                      context,
                      Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasCam) {
                      itemCameraLauncher.launch(null)
                    } else {
                      cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                  },
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("btn_capture_item_photo")
                ) {
                  Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Cam", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }

                OutlinedButton(
                  onClick = {
                    itemGalleryLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  },
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("btn_pick_item_photo")
                ) {
                  Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Photo", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
              }
            }
          }

          // 2. Storage Location Photo Card
          Card(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Text(
                text = "2. Location Picture",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold)
              )
              StorageLocationThumbnail(
                location = location,
                subLocation = subLocation,
                customLocationPhotoUri = locationPhotoUri,
                size = 64.dp
              )
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                  onClick = {
                    activeCameraTarget = "location"
                    val hasCam = ContextCompat.checkSelfPermission(
                      context,
                      Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasCam) {
                      locationCameraLauncher.launch(null)
                    } else {
                      cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                  },
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("btn_capture_location_photo")
                ) {
                  Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Cam", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }

                OutlinedButton(
                  onClick = {
                    locationGalleryLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  },
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("btn_pick_location_photo")
                ) {
                  Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(14.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Photo", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
              }
            }
          }
        }

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Food Item Name (e.g. Baby Spinach, Organic Chicken)") },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_inventory_name"),
          singleLine = true
        )

        // Category Selector
        Text(
          text = "Food Category:",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(InventoryCategory.values()) { cat ->
            val isSel = cat == category
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                .clickable { category = cat }
                .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Text(
                text = cat.displayName,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                  fontWeight = FontWeight.Bold
                )
              )
            }
          }
        }

        // Storage Zone Selector
        Text(
          text = "Storage Zone:",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(StorageLocation.values()) { loc ->
            val isSel = loc == location
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                .clickable {
                  location = loc
                  val suggested = FoodPhotoProvider.getSuggestedShelfSpots(loc)
                  if (subLocation.isBlank() || FoodPhotoProvider.getSuggestedShelfSpots(defaultLocation).contains(subLocation)) {
                    subLocation = suggested.firstOrNull().orEmpty()
                  }
                }
                .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Text(
                text = loc.displayName,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                  fontWeight = FontWeight.Bold
                )
              )
            }
          }
        }

        // Suggested Shelf / Bin Spots for Selected Zone
        val shelfSuggestions = remember(location) { FoodPhotoProvider.getSuggestedShelfSpots(location) }
        Text(
          text = "Shelf / Bin Spot in ${location.displayName}:",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(shelfSuggestions) { spot ->
            val isSel = subLocation.equals(spot, ignoreCase = true)
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (isSel) com.example.ui.theme.moodHeroSurface() else MaterialTheme.colorScheme.surfaceVariant)
                .clickable { subLocation = spot }
                .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Text(
                text = spot,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = if (isSel) com.example.ui.theme.moodHeroInk() else MaterialTheme.colorScheme.onSurfaceVariant,
                  fontWeight = FontWeight.Bold
                )
              )
            }
          }
        }

        OutlinedTextField(
          value = subLocation,
          onValueChange = { subLocation = it },
          label = { Text("Exact Shelf / Bin Spot (e.g. Left Crisper Drawer, Shelf 2 Bin A)") },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_inventory_sublocation"),
          singleLine = true
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = quantity,
            onValueChange = { quantity = it },
            label = { Text("Qty") },
            modifier = Modifier.weight(1f),
            singleLine = true
          )
          OutlinedTextField(
            value = unit,
            onValueChange = { unit = it },
            label = { Text("Unit") },
            modifier = Modifier.weight(1f),
            singleLine = true
          )
          OutlinedTextField(
            value = minStockLevel,
            onValueChange = { minStockLevel = it },
            label = { Text("Min Alert") },
            modifier = Modifier.weight(1f),
            singleLine = true
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = expirationDate,
            onValueChange = { expirationDate = it },
            label = { Text("Expires (YYYY-MM-DD)") },
            modifier = Modifier.weight(1.3f),
            singleLine = true
          )
          OutlinedTextField(
            value = priceDollars,
            onValueChange = { priceDollars = it },
            label = { Text("Est. Value ($)") },
            modifier = Modifier.weight(0.9f),
            singleLine = true
          )
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Tracking Notes (e.g. Vacuum-sealed, opened Tuesday)") },
          modifier = Modifier.fillMaxWidth(),
          singleLine = true
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Mark as Cooked Leftover Portion",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
          )
          Switch(checked = isLeftover, onCheckedChange = { isLeftover = it })
        }

  }
}

@Composable
fun TrackInventoryItemDialog(
  item: InventoryItem,
  movements: List<InventoryMovement>,
  canEditOrDelete: Boolean = true,
  canAdjustStock: Boolean = true,
  onAdjustQuantity: (InventoryItem) -> Unit,
  onOpenEdit: () -> Unit,
  onDismiss: () -> Unit
) {
  val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    header = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FoodItemThumbnail(
          name = item.name,
          category = item.category,
          customPhotoUri = item.itemPhotoUri,
          size = 44.dp
        )
        StorageLocationThumbnail(
          location = item.location,
          subLocation = item.subLocation,
          customLocationPhotoUri = item.locationPhotoUri,
          size = 40.dp
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.name,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1
          )
          Text(
            text = "📍 ${item.location.displayName} • ${item.subLocation.ifBlank { "Standard Shelf" }}",
            style = MaterialTheme.typography.labelSmall.copy(
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold
            ),
            maxLines = 1
          )
          OwnershipLockBadge(
            createdByName = item.createdByName,
            canEditOrDelete = canEditOrDelete
          )
        }
      }
    },
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (canEditOrDelete) {
          OutlinedButton(
            onClick = onOpenEdit,
            modifier = Modifier.heightIn(min = 48.dp)
          ) {
            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Edit Item & Photos")
          }
        } else {
          Spacer(modifier = Modifier.width(1.dp))
        }
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.heightIn(min = 48.dp)
        ) {
          Text("Done")
        }
      }
    }
  ) {
    // Quick Stock Tracking Bar
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(12.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
      Column(modifier = Modifier.padding(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = "Current Stock",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
            Text(
              text = "${UnitConverter.formatQuantity(item.quantity)} ${item.unit}",
              style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
              )
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
              onClick = {
                onAdjustQuantity(item.copy(quantity = (item.quantity - 1.0).coerceAtLeast(0.0)))
              },
              enabled = canAdjustStock,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.heightIn(min = 48.dp)
            ) {
              Text("-1 ${item.unit}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
            Button(
              onClick = {
                onAdjustQuantity(item.copy(quantity = item.quantity + 1.0))
              },
              enabled = canAdjustStock,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.heightIn(min = 48.dp)
            ) {
              Text("+1 Restock", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
          }
        }
      }
    }

    Text(
      text = "Inventory Movement & Tracking History (${movements.size}):",
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
    )

    if (movements.isEmpty()) {
      Text(
        text = "No stock movements recorded yet for this item.",
        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
      )
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        movements.take(10).forEach { mov ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
              .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = mov.reason,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
              )
              Text(
                text = dateFmt.format(Date(mov.timestampMillis)),
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              )
            }
            val sign = if (mov.changeAmount >= 0) "+" else ""
            Text(
              text = "$sign${UnitConverter.formatQuantity(mov.changeAmount)} ${mov.unit}",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                color = if (mov.changeAmount >= 0) Color(0xFF059669) else RoseAllergy
              )
            )
          }
        }
      }
    }
  }
}
