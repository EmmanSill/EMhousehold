package com.example.familyos.ui.components

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCartCheckout
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.familyos.domain.ChoreEngine
import com.example.familyos.domain.FamilyDocumentPrinter
import com.example.familyos.domain.UnitConverter
import com.example.familyos.domain.WardrobeBodyCareEngine
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.ChoreSupplyItem
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.InventoryMovement
import com.example.familyos.model.ProductExpiryState
import com.example.familyos.model.StockLevel
import com.example.familyos.model.StorageLocation
import com.example.familyos.model.WardrobeItem
import com.example.ui.theme.adaptiveForestAccent
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptivePlumAccent
import com.example.ui.theme.adaptiveSageAccent
import com.example.ui.theme.adaptiveSlateAccent
import com.example.ui.theme.adaptiveTerracottaAccent
import com.example.ui.theme.moodHeroAccentSoft
import com.example.ui.theme.moodHeroDeepSurface
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroOnAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Defines the 4 distinct household spaces that each maintain an isolated Kitchen-grade inventory system
 * and space-only Portrait A4 PDF printouts.
 */
enum class HouseholdInventorySpace(
  val spaceKey: String,
  val title: String,
  val shortLabel: String,
  val itemNoun: String,
  val searchHint: String,
  val lowFilterLabel: String,
  val alertFilterLabel: String,
  val defaultZones: List<String>
) {
  KITCHEN(
    spaceKey = "KITCHEN",
    title = "Kitchen Food & Pantry",
    shortLabel = "Kitchen Pantry",
    itemNoun = "food item",
    searchHint = "Search item, category, shelf spot, or note...",
    lowFilterLabel = "Low / Ran Out",
    alertFilterLabel = "Expiring Soon",
    defaultZones = listOf("Refrigerator", "Pantry", "Freezer", "Spice Rack")
  ),
  CHORES(
    spaceKey = "CHORES",
    title = "Chores Cleaning Supplies",
    shortLabel = "Chores Supplies",
    itemNoun = "cleaning supply",
    searchHint = "Search supply, cabinet, shelf spot, or category...",
    lowFilterLabel = "Low / Ran Out",
    alertFilterLabel = "Restock Alert",
    defaultZones = listOf(
      "Under Kitchen Sink",
      "Laundry Room Shelf",
      "Bathroom Vanity Cabinet",
      "Utility Closet",
      "Garage Supply Rack"
    )
  ),
  WARDROBE(
    spaceKey = "WARDROBE",
    title = "Wardrobe Closet & Garments",
    shortLabel = "Wardrobe Closet",
    itemNoun = "garment",
    searchHint = "Search garment, color, closet rack, drawer, or owner...",
    lowFilterLabel = "In Wash / Care Needed",
    alertFilterLabel = "Due for Wash",
    defaultZones = listOf(
      "Master Closet Rack",
      "Hat & Scarf Shelf",
      "Folded Knitwear Shelf",
      "Dresser Drawer",
      "Entry Coat & Shoe Rack",
      "Laundry Hamper / Care"
    )
  ),
  BODY_CARE(
    spaceKey = "BODY_CARE",
    title = "Body Care & Vanity Shelf",
    shortLabel = "Body Care Shelf",
    itemNoun = "product",
    searchHint = "Search product, brand, vanity shelf, or PAO status...",
    lowFilterLabel = "Refill Needed / Empty",
    alertFilterLabel = "PAO Expiring / Expired",
    defaultZones = listOf(
      "Top Vanity Mirror Shelf",
      "Shower Caddy",
      "Daily Skincare Tray",
      "Medicine & SPF Drawer",
      "Linen Closet Backup"
    )
  )
}

/**
 * Unified visual inventory record used by [SpaceInventoryWorkspace] to render Kitchen-style
 * Table View, Grouped By Location View, Photo Cards View, Track Stock History Modal, and Space-Only PDFs.
 */
data class SpaceInventoryEntry(
  val id: String,
  val space: HouseholdInventorySpace,
  val name: String,
  val subtitle: String,
  val categoryLabel: String,
  val iconCategory: InventoryCategory,
  val fallbackLocation: StorageLocation,
  val locationZone: String,
  val subLocationSpot: String,
  val quantity: Double,
  val unit: String,
  val minStockLevel: Double,
  val quantityDisplay: String,
  val minStockDisplay: String,
  val priceCents: Int,
  val statusOrExpiryLabel: String,
  val statusBadge: String,
  val isRunningLow: Boolean,
  val isOutOfStock: Boolean,
  val isAlertOrExpiring: Boolean,
  val isPrivate: Boolean = false,
  val itemPhotoUri: String = "",
  val locationPhotoUri: String = "",
  val notes: String = "",
  val ownerOrUpdatedBy: String = "",
  val stepDownLabel: String = "-1",
  val stepUpLabel: String = "+1",
  val createdByName: String = "",
  val canEditOrDelete: Boolean = true
) {
  fun toPrintableRow(): FamilyDocumentPrinter.SpacePrintableInventoryRow =
    FamilyDocumentPrinter.SpacePrintableInventoryRow(
      id = id,
      spaceKey = space.spaceKey,
      spaceTitle = space.title,
      name = name,
      subtitleOrNotes = subtitle.ifBlank { notes },
      categoryLabel = categoryLabel,
      locationZone = locationZone,
      subLocationSpot = subLocationSpot,
      quantityText = quantityDisplay,
      minStockText = minStockDisplay,
      statusOrExpiryText = statusOrExpiryLabel,
      priceCents = priceCents,
      statusBadge = statusBadge,
      isAlertOrLow = isRunningLow || isOutOfStock || isAlertOrExpiring,
      isOutOfStock = isOutOfStock
    )
}

/**
 * Lightweight local store for dual item/location photos and custom shelf/bin spot labels
 * across Chores, Wardrobe, and Body Care items so every space supports the exact dual-photo
 * and shelf-spot capabilities of Kitchen Inventory without altering existing cloud sync schemas.
 */
data class SpaceItemVisualMeta(
  val itemPhotoUri: String = "",
  val locationPhotoUri: String = "",
  val locationZone: String = "",
  val subLocationSpot: String = ""
)

object SpaceInventoryVisualStore {
  private const val PREFS_NAME = "familyos_space_inventory_visuals_v1"

  fun load(context: Context, space: HouseholdInventorySpace, itemId: String): SpaceItemVisualMeta {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val prefix = "${space.spaceKey}_${itemId}_"
    return SpaceItemVisualMeta(
      itemPhotoUri = prefs.getString("${prefix}itemPhoto", "") ?: "",
      locationPhotoUri = prefs.getString("${prefix}locPhoto", "") ?: "",
      locationZone = prefs.getString("${prefix}zone", "") ?: "",
      subLocationSpot = prefs.getString("${prefix}spot", "") ?: ""
    )
  }

  fun save(
    context: Context,
    space: HouseholdInventorySpace,
    itemId: String,
    itemPhotoUri: String? = null,
    locationPhotoUri: String? = null,
    locationZone: String? = null,
    subLocationSpot: String? = null
  ) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val prefix = "${space.spaceKey}_${itemId}_"
    val editor = prefs.edit()
    if (itemPhotoUri != null) editor.putString("${prefix}itemPhoto", itemPhotoUri)
    if (locationPhotoUri != null) editor.putString("${prefix}locPhoto", locationPhotoUri)
    if (locationZone != null) editor.putString("${prefix}zone", locationZone)
    if (subLocationSpot != null) editor.putString("${prefix}spot", subLocationSpot)
    editor.apply()
  }
}

/**
 * Deterministic converters that map Chores Supplies, Wardrobe Closet Items, and Body Care Shelf Products
 * into [SpaceInventoryEntry] records strictly scoped to their respective space.
 */
object SpaceInventoryAdapters {

  fun mapChoreSupply(
    supply: ChoreSupplyItem,
    visualMeta: SpaceItemVisualMeta = SpaceItemVisualMeta()
  ): SpaceInventoryEntry {
    val isLow = ChoreEngine.supplyNeedsRestock(supply)
    val isOut = supply.stockLevel == StockLevel.EMPTY || supply.quantity <= 0.0
    val zone = visualMeta.locationZone.ifBlank {
      supply.storageLocation.ifBlank { "Under Kitchen Sink" }
    }
    val spot = visualMeta.subLocationSpot.ifBlank {
      "${supply.category.shortLabel} Supply Shelf"
    }
    val statusBadge = when {
      isOut -> "OUT"
      isLow -> "LOW STOCK"
      else -> "STOCKED"
    }
    return SpaceInventoryEntry(
      id = supply.id,
      space = HouseholdInventorySpace.CHORES,
      name = supply.name,
      subtitle = "${supply.category.displayName} • ${supply.stockLevel.displayName}",
      categoryLabel = supply.category.shortLabel,
      iconCategory = InventoryCategory.OTHER,
      fallbackLocation = StorageLocation.PANTRY,
      locationZone = zone,
      subLocationSpot = spot,
      quantity = supply.quantity,
      unit = supply.unit,
      minStockLevel = supply.minQuantity,
      quantityDisplay = "${UnitConverter.formatQuantity(supply.quantity)} ${supply.unit}",
      minStockDisplay = "Min ${UnitConverter.formatQuantity(supply.minQuantity)}",
      priceCents = supply.estimatedCostCents,
      statusOrExpiryLabel = "${supply.stockLevel.displayName} (${supply.stockLevel.percentFilled}%)",
      statusBadge = statusBadge,
      isRunningLow = isLow,
      isOutOfStock = isOut,
      isAlertOrExpiring = isLow,
      itemPhotoUri = visualMeta.itemPhotoUri.ifBlank { supply.photoUri },
      locationPhotoUri = visualMeta.locationPhotoUri,
      notes = supply.notes,
      ownerOrUpdatedBy = supply.updatedByMemberName,
      stepDownLabel = "-1",
      stepUpLabel = "+1",
      createdByName = supply.createdByName
    )
  }

  fun mapWardrobeItem(
    item: WardrobeItem,
    visualMeta: SpaceItemVisualMeta = SpaceItemVisualMeta()
  ): SpaceInventoryEntry {
    val inHamperOrRepair = item.status == GarmentStatus.IN_WASH || item.status == GarmentStatus.NEEDS_REPAIR
    val dueForWash = inHamperOrRepair || item.wearCountSinceWash >= item.maxWearsBeforeWash
    val remainingWears = (item.maxWearsBeforeWash - item.wearCountSinceWash).coerceAtLeast(0)
    val defaultZone = when {
      inHamperOrRepair -> "Laundry Hamper / Care"
      item.category.name == "CAPS" || item.category.name == "SCARFS" -> "Hat & Scarf Shelf"
      item.category.name == "OUTERWEAR" || item.category.name == "SHOES" -> "Entry Coat & Shoe Rack"
      item.category.name == "TOPS" || item.category.name == "BOTTOMS" || item.category.name == "DRESSES_SUITS" -> "Master Closet Rack"
      else -> "Dresser Drawer"
    }
    val zone = visualMeta.locationZone.ifBlank { defaultZone }
    val spot = visualMeta.subLocationSpot.ifBlank {
      listOfNotNull(
        "${item.season.displayName} Section",
        item.color.takeIf { it.isNotBlank() },
        item.size.takeIf { it.isNotBlank() }?.let { "Size $it" }
      ).joinToString(" • ")
    }
    val statusBadge = when (item.status) {
      GarmentStatus.IN_WASH -> "IN WASH"
      GarmentStatus.NEEDS_REPAIR -> "REPAIR"
      GarmentStatus.WORN -> if (dueForWash) "WASH DUE" else "WORN"
      GarmentStatus.CLEAN -> "CLEAN"
    }
    val estimatedGarmentValueCents = when (item.category.name) {
      "OUTERWEAR" -> 8500
      "SHOES" -> 6500
      "DRESSES_SUITS" -> 9500
      "CAPS", "SCARFS" -> 2800
      else -> 3500
    }
    return SpaceInventoryEntry(
      id = item.id,
      space = HouseholdInventorySpace.WARDROBE,
      name = item.name,
      subtitle = listOfNotNull(
        item.color.takeIf { it.isNotBlank() },
        item.brand.takeIf { it.isNotBlank() },
        item.season.displayName,
        item.ownerMemberName
      ).joinToString(" • "),
      categoryLabel = item.category.displayName,
      iconCategory = InventoryCategory.OTHER,
      fallbackLocation = StorageLocation.PANTRY,
      locationZone = zone,
      subLocationSpot = spot,
      quantity = remainingWears.toDouble(),
      unit = "wears left",
      minStockLevel = 1.0,
      quantityDisplay = "${item.wearCountSinceWash}/${item.maxWearsBeforeWash} wears",
      minStockDisplay = "$remainingWears wears left",
      priceCents = estimatedGarmentValueCents,
      statusOrExpiryLabel = item.status.displayName,
      statusBadge = statusBadge,
      isRunningLow = dueForWash,
      isOutOfStock = inHamperOrRepair,
      isAlertOrExpiring = dueForWash,
      isPrivate = item.isPrivate,
      itemPhotoUri = visualMeta.itemPhotoUri.ifBlank { item.effectiveTransparentUri },
      locationPhotoUri = visualMeta.locationPhotoUri,
      notes = listOfNotNull(
        item.fabricCareNotes.takeIf { it.isNotBlank() },
        item.notes.takeIf { it.isNotBlank() }
      ).joinToString(" • "),
      ownerOrUpdatedBy = item.ownerMemberName,
      stepDownLabel = "+1 Wear",
      stepUpLabel = "Fresh Wash",
      createdByName = item.effectiveCreatedByName
    )
  }

  fun mapBodyCareProduct(
    product: BodyCareProduct,
    todayIso: String,
    warningDays: Int = 21,
    visualMeta: SpaceItemVisualMeta = SpaceItemVisualMeta()
  ): SpaceInventoryEntry {
    val expiry = WardrobeBodyCareEngine.assessProductExpiry(product, todayIso, warningDays)
    val isExpired = expiry.state == ProductExpiryState.EXPIRED
    val isExpiringSoon = expiry.state == ProductExpiryState.EXPIRING_SOON
    val needsRefill = WardrobeBodyCareEngine.productNeedsRefill(product, todayIso, warningDays)
    val isEmpty = product.stockLevel == StockLevel.EMPTY
    val defaultZone = when (product.category.name) {
      "HAIRCARE", "BODY_BATH" -> "Shower Caddy"
      "ORAL_CARE" -> "Top Vanity Mirror Shelf"
      "SUN_CARE", "FRAGRANCE_WELLNESS" -> "Medicine & SPF Drawer"
      else -> "Daily Skincare Tray"
    }
    val zone = visualMeta.locationZone.ifBlank { defaultZone }
    val spot = visualMeta.subLocationSpot.ifBlank {
      "${product.category.displayName} Shelf • ${product.ownerMemberName}"
    }
    val paoLabel = when {
      isExpired -> "PAO Expired (${expiry.effectiveExpiryDate})"
      isExpiringSoon && expiry.daysRemaining != null -> "PAO ${expiry.daysRemaining}d left"
      expiry.daysRemaining != null -> "PAO ${expiry.daysRemaining}d (${product.paoMonths}M)"
      else -> "PAO ${product.paoMonths}M"
    }
    val statusBadge = when {
      isExpired -> "EXPIRED"
      isEmpty -> "EMPTY"
      needsRefill -> "REFILL"
      else -> "FRESH"
    }
    return SpaceInventoryEntry(
      id = product.id,
      space = HouseholdInventorySpace.BODY_CARE,
      name = product.name,
      subtitle = listOfNotNull(
        product.brand.takeIf { it.isNotBlank() },
        product.ownerMemberName,
        product.stockLevel.displayName
      ).joinToString(" • "),
      categoryLabel = product.category.displayName,
      iconCategory = InventoryCategory.OTHER,
      fallbackLocation = StorageLocation.REFRIGERATOR,
      locationZone = zone,
      subLocationSpot = spot,
      quantity = product.stockLevel.percentFilled.toDouble(),
      unit = "%",
      minStockLevel = 25.0,
      quantityDisplay = "${product.stockLevel.displayName} (${product.stockLevel.percentFilled}%)",
      minStockDisplay = "PAO ${product.paoMonths}M",
      priceCents = product.estimatedCostCents,
      statusOrExpiryLabel = paoLabel,
      statusBadge = statusBadge,
      isRunningLow = needsRefill,
      isOutOfStock = isEmpty,
      isAlertOrExpiring = isExpired || isExpiringSoon,
      isPrivate = product.isPrivate,
      itemPhotoUri = visualMeta.itemPhotoUri.ifBlank { product.referencePhotoUri },
      locationPhotoUri = visualMeta.locationPhotoUri,
      notes = listOfNotNull(
        product.activeIngredients.takeIf { it.isNotBlank() }?.let { "Actives: $it" },
        product.conflictWarning.takeIf { it.isNotBlank() }?.let { "Safety: $it" },
        product.notes.takeIf { it.isNotBlank() }
      ).joinToString(" • "),
      ownerOrUpdatedBy = product.ownerMemberName,
      stepDownLabel = "Use / Step",
      stepUpLabel = "Restock Full",
      createdByName = product.effectiveCreatedByName
    )
  }
}

/**
 * Strictly filters a list of [SpaceInventoryEntry] records so only items belonging to [activeSpace]
 * and matching the user's active location/status/search filters are returned.
 */
fun filterSpaceInventoryEntries(
  entries: List<SpaceInventoryEntry>,
  activeSpace: HouseholdInventorySpace,
  selectedZone: String?,
  onlyLowOrOut: Boolean,
  onlyAlerts: Boolean,
  searchQuery: String
): List<SpaceInventoryEntry> {
  return entries.filter { entry ->
    val matchSpace = entry.space == activeSpace
    val matchZone = selectedZone == null || entry.locationZone.equals(selectedZone, ignoreCase = true)
    val matchLow = !onlyLowOrOut || entry.isRunningLow || entry.isOutOfStock
    val matchAlert = !onlyAlerts || entry.isAlertOrExpiring || entry.isRunningLow
    val matchSearch = searchQuery.isBlank() ||
      entry.name.contains(searchQuery, ignoreCase = true) ||
      entry.subtitle.contains(searchQuery, ignoreCase = true) ||
      entry.categoryLabel.contains(searchQuery, ignoreCase = true) ||
      entry.locationZone.contains(searchQuery, ignoreCase = true) ||
      entry.subLocationSpot.contains(searchQuery, ignoreCase = true) ||
      entry.notes.contains(searchQuery, ignoreCase = true)
    matchSpace && matchZone && matchLow && matchAlert && matchSearch
  }
}

/**
 * Full Kitchen-style Inventory System for Chores, Wardrobe, Body Care (and Kitchen).
 * Strictly displays, filters, tracks, restocks, and prints ONLY the inventory of [space].
 * Uses a non-lazy [Column] so it embeds cleanly inside any screen's outer [LazyColumn].
 */
@Composable
fun SpaceInventoryWorkspace(
  space: HouseholdInventorySpace,
  householdName: String,
  entries: List<SpaceInventoryEntry>,
  movements: List<InventoryMovement>,
  onAddNewItem: () -> Unit,
  onEditItem: (String) -> Unit,
  onStepDownItem: (String) -> Unit,
  onStepUpItem: (String) -> Unit,
  onDeleteItem: (String) -> Unit,
  onSendSingleToCart: (String) -> Unit,
  onSendAllLowToCart: () -> Unit,
  onUpdateVisualMeta: (itemId: String, itemPhotoUri: String?, locationPhotoUri: String?, zone: String?, spot: String?) -> Unit = { _, _, _, _, _ -> },
  topFilterSlot: @Composable (() -> Unit)? = null,
  bottomExtraSlot: @Composable (() -> Unit)? = null,
  canCreate: Boolean = true,
  canCheckOff: Boolean = true,
  canSendToShoppingList: Boolean = true,
  canEditOrDeleteItem: (String) -> Boolean = { id ->
    entries.firstOrNull { it.id == id }?.canEditOrDelete ?: true
  },
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current

  val spaceAccent = when (space) {
    HouseholdInventorySpace.KITCHEN -> adaptiveForestAccent()
    HouseholdInventorySpace.CHORES -> adaptiveHoneyAccent()
    HouseholdInventorySpace.WARDROBE -> adaptiveSlateAccent()
    HouseholdInventorySpace.BODY_CARE -> adaptivePlumAccent()
  }
  val alertAccent = adaptiveTerracottaAccent()
  val honeyAccent = adaptiveHoneyAccent()
  val sageAccent = adaptiveSageAccent()

  // Guarantee strict space isolation
  val spaceOnlyEntries = remember(entries, space) {
    entries.filter { it.space == space }
  }

  var searchQuery by remember(space) { mutableStateOf("") }
  var selectedZone by remember(space) { mutableStateOf<String?>(null) }
  var onlyLowStock by remember(space) { mutableStateOf(false) }
  var onlyAlertStock by remember(space) { mutableStateOf(false) }
  // 0 = Visual Database Table View, 1 = Grouped by Storage Location View, 2 = Rich Photo Cards View
  var viewLayoutMode by remember(space) { mutableIntStateOf(0) }
  var showPrintAndToolsBar by remember(space) { mutableStateOf(true) }

  var trackingItemId by remember(space) { mutableStateOf<String?>(null) }
  var photoTargetPair by remember(space) { mutableStateOf<Pair<String, Boolean>?>(null) }
  var spotEditorTargetId by remember(space) { mutableStateOf<String?>(null) }

  val filteredItems = remember(spaceOnlyEntries, space, selectedZone, onlyLowStock, onlyAlertStock, searchQuery) {
    filterSpaceInventoryEntries(
      entries = spaceOnlyEntries,
      activeSpace = space,
      selectedZone = selectedZone,
      onlyLowOrOut = onlyLowStock,
      onlyAlerts = onlyAlertStock,
      searchQuery = searchQuery
    )
  }

  val totalValueCents = remember(filteredItems) { filteredItems.sumOf { it.priceCents } }
  val lowStockCount = remember(spaceOnlyEntries) { spaceOnlyEntries.count { it.isRunningLow || it.isOutOfStock } }
  val outOfStockCount = remember(spaceOnlyEntries) { spaceOnlyEntries.count { it.isOutOfStock } }
  val alertCount = remember(spaceOnlyEntries) { spaceOnlyEntries.count { it.isAlertOrExpiring } }

  val distinctZones = remember(spaceOnlyEntries, space) {
    (space.defaultZones + spaceOnlyEntries.map { it.locationZone.ifBlank { "General Zone" } })
      .distinct()
      .filter { zone ->
        spaceOnlyEntries.any { it.locationZone.equals(zone, ignoreCase = true) } ||
          zone in space.defaultZones.take(3)
      }
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    val currentTarget = photoTargetPair?.let { (id, isLoc) ->
      spaceOnlyEntries.find { it.id == id }?.let { it to isLoc }
    }
    if (uri != null && currentTarget != null) {
      val (entry, isLocationPhoto) = currentTarget
      val savedUri = com.example.familyos.domain.FoodPhotoProvider.copyPickerUriToInternalStorage(
        context,
        uri,
        "${space.spaceKey.lowercase()}_${if (isLocationPhoto) "loc" else "item"}"
      )
      if (savedUri.isNotBlank()) {
        if (isLocationPhoto) {
          SpaceInventoryVisualStore.save(context, space, entry.id, locationPhotoUri = savedUri)
          onUpdateVisualMeta(entry.id, null, savedUri, null, null)
        } else {
          SpaceInventoryVisualStore.save(context, space, entry.id, itemPhotoUri = savedUri)
          onUpdateVisualMeta(entry.id, savedUri, null, null, null)
        }
      }
    }
    photoTargetPair = null
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("space_inventory_list_${space.spaceKey.lowercase()}"),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    // Optional space-specific top filter bar (e.g., member or category pills)
    if (topFilterSlot != null) {
      topFilterSlot()
    }

    if (!canCreate || !canCheckOff) {
      val msg = when {
        !canCreate && !canCheckOff -> "Read-only access in ${space.shortLabel}. Only an Admin or creator can modify items."
        !canCreate -> "Adding new ${space.itemNoun}s is restricted to Admins or permitted members in ${space.shortLabel}."
        else -> "Stock & check-off actions are disabled for your role in ${space.shortLabel}."
      }
      GovernanceActionBanner(message = msg)
    }

    // 1. Search Bar + 3-Mode View Switcher (Table / By Location / Photo Cards) + Print/Restock Toggle
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = {
          Text(
            space.searchHint,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        },
        leadingIcon = {
          Icon(
            Icons.Default.Search,
            contentDescription = "Search ${space.title}",
            tint = spaceAccent,
            modifier = Modifier.size(18.dp)
          )
        },
        trailingIcon = {
          if (searchQuery.isNotBlank()) {
            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(40.dp)) {
              Icon(Icons.Default.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .weight(1f)
          .testTag("space_inventory_search_${space.spaceKey.lowercase()}")
      )

      val nextModeLabel = when (viewLayoutMode) {
        0 -> "By Location"
        1 -> "Photo Cards"
        else -> "Table View"
      }
      val modeIcon = when (viewLayoutMode) {
        0 -> Icons.Default.TableChart
        1 -> Icons.Default.ViewAgenda
        else -> Icons.Default.GridView
      }
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier
          .height(52.dp)
          .clickable { viewLayoutMode = (viewLayoutMode + 1) % 3 }
          .testTag("btn_toggle_space_inventory_view_${space.spaceKey.lowercase()}")
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = modeIcon,
            contentDescription = "Switch View Mode",
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(17.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = nextModeLabel,
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer
            )
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (showPrintAndToolsBar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
          .size(52.dp)
          .clickable { showPrintAndToolsBar = !showPrintAndToolsBar }
          .testTag("btn_toggle_space_inventory_tools_${space.spaceKey.lowercase()}")
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            Icons.Default.Print,
            contentDescription = "Toggle ${space.shortLabel} Print & Restock Bar",
            tint = if (showPrintAndToolsBar) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
          )
        }
      }
    }

    // 2. Space-Scoped Summary, Printouts (Print Table, Print By Location, Print Low-Stock) & 1-Tap Restock Bar
    if (showPrintAndToolsBar) {
      Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${space.title} • Strictly Space-Filtered (${filteredItems.size} items)",
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = FontWeight.Bold,
                  color = spaceAccent
                )
              )
              Text(
                text = "Est. Value: ${UnitConverter.formatPrice(totalValueCents)} • Alerts: $alertCount • Low/Out: $lowStockCount ($outOfStockCount out)",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              )
            }
            if (canCreate) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                  .clickable { onAddNewItem() }
                  .testTag("btn_add_space_inventory_${space.spaceKey.lowercase()}")
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(
                    Icons.Default.Add,
                    contentDescription = "Add ${space.itemNoun}",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(15.dp)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "Add",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = MaterialTheme.colorScheme.onPrimary,
                      fontWeight = FontWeight.Bold
                    )
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            val printableRows = remember(filteredItems) { filteredItems.map { it.toPrintableRow() } }
            val allSpacePrintableRows = remember(spaceOnlyEntries) { spaceOnlyEntries.map { it.toPrintableRow() } }
            val zoneLabel = selectedZone ?: "All ${space.shortLabel} Locations"

            Button(
              onClick = {
                FamilyDocumentPrinter.printSpaceInventoryTablePdf(
                  context = context,
                  spaceKey = space.spaceKey,
                  spaceTitle = space.title,
                  householdName = householdName,
                  rows = printableRows,
                  selectedLocationLabel = zoneLabel,
                  groupedByLocation = false
                )
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
              ),
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier
                .heightIn(min = 42.dp)
                .testTag("btn_print_space_table_${space.spaceKey.lowercase()}")
            ) {
              Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Print Table", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }

            OutlinedButton(
              onClick = {
                FamilyDocumentPrinter.printSpaceInventoryTablePdf(
                  context = context,
                  spaceKey = space.spaceKey,
                  spaceTitle = space.title,
                  householdName = householdName,
                  rows = printableRows,
                  selectedLocationLabel = zoneLabel,
                  groupedByLocation = true
                )
              },
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier
                .heightIn(min = 42.dp)
                .testTag("btn_print_space_by_location_${space.spaceKey.lowercase()}")
            ) {
              Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(16.dp), tint = spaceAccent)
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                "Print By Location",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.onSurface,
                  fontWeight = FontWeight.SemiBold
                )
              )
            }

            OutlinedButton(
              onClick = {
                FamilyDocumentPrinter.printSpaceLowStockPdf(
                  context = context,
                  spaceKey = space.spaceKey,
                  spaceTitle = space.title,
                  householdName = householdName,
                  rows = allSpacePrintableRows
                )
              },
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier
                .heightIn(min = 42.dp)
                .testTag("btn_print_space_low_stock_${space.spaceKey.lowercase()}")
            ) {
              Icon(Icons.Default.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp), tint = alertAccent)
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                "Print Low-Stock ($lowStockCount)",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = alertAccent,
                  fontWeight = FontWeight.Bold
                )
              )
            }

            if (lowStockCount > 0 && canSendToShoppingList) {
              Button(
                onClick = onSendAllLowToCart,
                colors = ButtonDefaults.buttonColors(
                  containerColor = adaptiveHoneyAccent(),
                  contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                  .heightIn(min = 42.dp)
                  .testTag("btn_send_space_low_to_cart_${space.spaceKey.lowercase()}")
              ) {
                Icon(Icons.Default.ShoppingCartCheckout, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Send Low to Cart", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
              }
            }
          }
        }
      }
    }

    // 3. Space Location Zone & Alert Filter Chips
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      item {
        FilterChip(
          label = "All Zones (${spaceOnlyEntries.size})",
          selected = selectedZone == null && !onlyLowStock && !onlyAlertStock,
          onClick = {
            selectedZone = null
            onlyLowStock = false
            onlyAlertStock = false
          }
        )
      }
      item {
        FilterChip(
          label = "${space.lowFilterLabel} ($lowStockCount)",
          selected = onlyLowStock,
          onClick = {
            onlyLowStock = !onlyLowStock
            if (onlyLowStock) onlyAlertStock = false
          },
          modifier = Modifier.testTag("chip_space_low_${space.spaceKey.lowercase()}")
        )
      }
      if (alertCount > 0) {
        item {
          FilterChip(
            label = "${space.alertFilterLabel} ($alertCount)",
            selected = onlyAlertStock,
            onClick = {
              onlyAlertStock = !onlyAlertStock
              if (onlyAlertStock) onlyLowStock = false
            },
            modifier = Modifier.testTag("chip_space_alert_${space.spaceKey.lowercase()}")
          )
        }
      }
      items(distinctZones, key = { "zone_${space.spaceKey}_$it" }) { zone ->
        val count = spaceOnlyEntries.count { it.locationZone.equals(zone, ignoreCase = true) }
        FilterChip(
          label = "$zone ($count)",
          selected = selectedZone.equals(zone, ignoreCase = true),
          onClick = {
            selectedZone = if (selectedZone.equals(zone, ignoreCase = true)) null else zone
          }
        )
      }
    }

    // 4. Empty state or Active Layout Mode (0 = Table View, 1 = Grouped By Location, 2 = Photo Cards)
    if (filteredItems.isEmpty()) {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Icon(
            imageVector = when (space) {
              HouseholdInventorySpace.KITCHEN -> Icons.Default.Inventory2
              HouseholdInventorySpace.CHORES -> Icons.Default.CleaningServices
              HouseholdInventorySpace.WARDROBE -> Icons.Default.Checkroom
              HouseholdInventorySpace.BODY_CARE -> Icons.Default.Spa
            },
            contentDescription = null,
            tint = spaceAccent,
            modifier = Modifier.size(36.dp)
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "No ${space.title} items match this filter",
            style = MaterialTheme.typography.titleSmall.copy(
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
          )
          Text(
            text = "Only items belonging to ${space.title} are shown and printed here.",
            style = MaterialTheme.typography.bodySmall.copy(
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          )
          if (canCreate) {
            Spacer(modifier = Modifier.height(12.dp))
            Button(
              onClick = onAddNewItem,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
              ),
              shape = RoundedCornerShape(10.dp)
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Add ${space.itemNoun.replaceFirstChar { it.uppercase() }}")
            }
          }
        }
      }
    } else if (viewLayoutMode == 0) {
      // MODE 0: Visual Database Table View
      Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
          color = moodHeroDeepSurface(),
          shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              "Item & Photo",
              style = MaterialTheme.typography.labelSmall.copy(
                color = moodHeroInk(),
                fontWeight = FontWeight.Bold
              ),
              modifier = Modifier.weight(1.9f)
            )
            Text(
              "Location & Spot",
              style = MaterialTheme.typography.labelSmall.copy(
                color = moodHeroInk(),
                fontWeight = FontWeight.Bold
              ),
              modifier = Modifier.weight(1.35f)
            )
            Text(
              "Stock / Status",
              style = MaterialTheme.typography.labelSmall.copy(
                color = moodHeroInk(),
                fontWeight = FontWeight.Bold
              ),
              modifier = Modifier.weight(1.1f)
            )
            Text(
              "Actions",
              style = MaterialTheme.typography.labelSmall.copy(
                color = moodHeroInk(),
                fontWeight = FontWeight.Bold
              ),
              modifier = Modifier.weight(1.25f)
            )
          }
        }

        filteredItems.forEach { entry ->
          val canEdit = canEditOrDeleteItem(entry.id)
          Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
              .fillMaxWidth()
              .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              // Col 1: Dual Item Photo + Name & Category
              Row(
                modifier = Modifier.weight(1.9f),
                verticalAlignment = Alignment.CenterVertically
              ) {
                FoodItemThumbnail(
                  name = entry.name,
                  category = entry.iconCategory,
                  customPhotoUri = entry.itemPhotoUri,
                  size = 38.dp,
                  shapeRadius = 8.dp,
                  quantityText = entry.quantityDisplay,
                  location = entry.fallbackLocation,
                  subLocation = "${entry.locationZone} • ${entry.subLocationSpot}",
                  customLocationPhotoUri = entry.locationPhotoUri,
                  subtitleText = entry.statusOrExpiryLabel,
                  onUpdateItemPhotoUri = if (canEdit) {
                    { newUri ->
                      SpaceInventoryVisualStore.save(context, space, entry.id, itemPhotoUri = newUri)
                      onUpdateVisualMeta(entry.id, newUri, null, null, null)
                    }
                  } else null,
                  onUpdateLocationPhotoUri = if (canEdit) {
                    { newShelfUri ->
                      SpaceInventoryVisualStore.save(context, space, entry.id, locationPhotoUri = newShelfUri)
                      onUpdateVisualMeta(entry.id, null, newShelfUri, null, null)
                    }
                  } else null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.clickable(enabled = canEdit) { onEditItem(entry.id) }) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = entry.name,
                      style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                      ),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    if (entry.isPrivate) {
                      Spacer(modifier = Modifier.width(4.dp))
                      Icon(
                        Icons.Default.Lock,
                        contentDescription = "Private",
                        tint = spaceAccent,
                        modifier = Modifier.size(11.dp)
                      )
                    }
                  }
                  Text(
                    text = "${entry.categoryLabel} • ${UnitConverter.formatPrice(entry.priceCents)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  if (!canEdit) {
                    Spacer(modifier = Modifier.height(2.dp))
                    OwnershipLockBadge(
                      createdByName = entry.createdByName,
                      canEditOrDelete = false
                    )
                  }
                }
              }

              // Col 2: Location Photo + Zone & Shelf Spot
              Row(
                modifier = Modifier
                  .weight(1.35f)
                  .clickable(enabled = canEdit) { spotEditorTargetId = entry.id },
                verticalAlignment = Alignment.CenterVertically
              ) {
                StorageLocationThumbnail(
                  location = entry.fallbackLocation,
                  subLocation = "${entry.locationZone} • ${entry.subLocationSpot}",
                  customLocationPhotoUri = entry.locationPhotoUri,
                  size = 32.dp,
                  shapeRadius = 7.dp,
                  itemName = entry.name,
                  itemCategory = entry.iconCategory,
                  customItemPhotoUri = entry.itemPhotoUri,
                  quantityText = entry.quantityDisplay,
                  onUpdateLocationPhotoUri = if (canEdit) {
                    { newShelfUri ->
                      SpaceInventoryVisualStore.save(context, space, entry.id, locationPhotoUri = newShelfUri)
                      onUpdateVisualMeta(entry.id, null, newShelfUri, null, null)
                    }
                  } else null,
                  onUpdateItemPhotoUri = if (canEdit) {
                    { newUri ->
                      SpaceInventoryVisualStore.save(context, space, entry.id, itemPhotoUri = newUri)
                      onUpdateVisualMeta(entry.id, newUri, null, null, null)
                    }
                  } else null
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                  Text(
                    text = entry.locationZone,
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = FontWeight.SemiBold,
                      color = spaceAccent
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = entry.subLocationSpot.ifBlank { if (canEdit) "Tap to set spot" else "Standard Spot" },
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }

              // Col 3: Stock & Status / Expiry
              Column(modifier = Modifier.weight(1.1f)) {
                Text(
                  text = entry.quantityDisplay,
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (entry.isOutOfStock || entry.isRunningLow) alertAccent else MaterialTheme.colorScheme.onSurface
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "${entry.statusBadge} • ${entry.statusOrExpiryLabel}",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (entry.isAlertOrExpiring || entry.isRunningLow) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                      entry.isAlertOrExpiring || entry.isOutOfStock -> alertAccent
                      entry.isRunningLow -> honeyAccent
                      else -> sageAccent
                    }
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }

              // Col 4: Quick Actions (Edit, Track History, Send to Cart, Delete)
              Row(
                modifier = Modifier.weight(1.25f),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
              ) {
                if (canEdit) {
                  IconButton(
                    onClick = { onEditItem(entry.id) },
                    modifier = Modifier
                      .size(36.dp)
                      .testTag("table_edit_${space.spaceKey.lowercase()}_${entry.id}")
                  ) {
                    Icon(
                      Icons.Default.Edit,
                      contentDescription = "Edit ${entry.name}",
                      tint = spaceAccent,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                }
                IconButton(
                  onClick = { trackingItemId = entry.id },
                  modifier = Modifier
                    .size(36.dp)
                    .testTag("table_track_${space.spaceKey.lowercase()}_${entry.id}")
                ) {
                  Icon(
                    Icons.Default.History,
                    contentDescription = "Track Stock & Audit History",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                  )
                }
                if (canSendToShoppingList) {
                  IconButton(
                    onClick = { onSendSingleToCart(entry.id) },
                    modifier = Modifier
                      .size(36.dp)
                      .testTag("table_cart_${space.spaceKey.lowercase()}_${entry.id}")
                  ) {
                    Icon(
                      Icons.Default.AddShoppingCart,
                      contentDescription = "Add ${entry.name} to Shopping List",
                      tint = if (entry.isRunningLow || entry.isOutOfStock) alertAccent else honeyAccent,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                }
                if (canEdit) {
                  IconButton(
                    onClick = { onDeleteItem(entry.id) },
                    modifier = Modifier
                      .size(36.dp)
                      .testTag("table_delete_${space.spaceKey.lowercase()}_${entry.id}")
                  ) {
                    Icon(
                      Icons.Default.Delete,
                      contentDescription = "Delete ${entry.name}",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(16.dp)
                    )
                  }
                }
              }
            }
          }
        }
      }
    } else if (viewLayoutMode == 1) {
      // MODE 1: Grouped By Storage Location View
      val groupedByZone = filteredItems.groupBy { it.locationZone.ifBlank { "General Zone" } }
      groupedByZone.forEach { (zoneName, zoneItems) ->
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Default.Place,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "${zoneName.uppercase()} (${zoneItems.size} items)",
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer
                )
              )
            }
            Text(
              text = "Zone Value: ${UnitConverter.formatPrice(zoneItems.sumOf { it.priceCents })}",
              style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.SemiBold
              )
            )
          }
        }

        zoneItems.forEach { entry ->
          val canEdit = canEditOrDeleteItem(entry.id)
          SpaceInventoryPhotoCard(
            entry = entry,
            spaceAccent = spaceAccent,
            alertAccent = alertAccent,
            honeyAccent = honeyAccent,
            canEdit = canEdit,
            canCheckOff = canCheckOff,
            canSendToCart = canSendToShoppingList,
            onUpdateItemPhoto = { newUri ->
              SpaceInventoryVisualStore.save(context, space, entry.id, itemPhotoUri = newUri)
              onUpdateVisualMeta(entry.id, newUri, null, null, null)
            },
            onUpdateLocationPhoto = { newShelfUri ->
              SpaceInventoryVisualStore.save(context, space, entry.id, locationPhotoUri = newShelfUri)
              onUpdateVisualMeta(entry.id, null, newShelfUri, null, null)
            },
            onEditSpot = { spotEditorTargetId = entry.id },
            onEditItem = { onEditItem(entry.id) },
            onTrackHistory = { trackingItemId = entry.id },
            onStepDown = { onStepDownItem(entry.id) },
            onStepUp = { onStepUpItem(entry.id) },
            onSendToCart = { onSendSingleToCart(entry.id) },
            onDelete = { onDeleteItem(entry.id) }
          )
        }
      }
    } else {
      // MODE 2: Rich Photo Cards View
      filteredItems.forEach { entry ->
        val canEdit = canEditOrDeleteItem(entry.id)
        SpaceInventoryPhotoCard(
          entry = entry,
          spaceAccent = spaceAccent,
          alertAccent = alertAccent,
          honeyAccent = honeyAccent,
          canEdit = canEdit,
          canCheckOff = canCheckOff,
          canSendToCart = canSendToShoppingList,
          onUpdateItemPhoto = { newUri ->
            SpaceInventoryVisualStore.save(context, space, entry.id, itemPhotoUri = newUri)
            onUpdateVisualMeta(entry.id, newUri, null, null, null)
          },
          onUpdateLocationPhoto = { newShelfUri ->
            SpaceInventoryVisualStore.save(context, space, entry.id, locationPhotoUri = newShelfUri)
            onUpdateVisualMeta(entry.id, null, newShelfUri, null, null)
          },
          onEditSpot = { spotEditorTargetId = entry.id },
          onEditItem = { onEditItem(entry.id) },
          onTrackHistory = { trackingItemId = entry.id },
          onStepDown = { onStepDownItem(entry.id) },
          onStepUp = { onStepUpItem(entry.id) },
          onSendToCart = { onSendSingleToCart(entry.id) },
          onDelete = { onDeleteItem(entry.id) }
        )
      }
    }

    // Optional bottom slot
    if (bottomExtraSlot != null) {
      Spacer(modifier = Modifier.height(6.dp))
      bottomExtraSlot()
    }
  }

  // Track Stock & Movement Audit History Modal
  val trackedEntry = trackingItemId?.let { id -> spaceOnlyEntries.find { it.id == id } }
  if (trackedEntry != null) {
    val canEditTracked = canEditOrDeleteItem(trackedEntry.id)
    TrackSpaceInventoryItemDialog(
      entry = trackedEntry,
      movements = movements.filter {
        it.itemId == trackedEntry.id || it.itemName.equals(trackedEntry.name, ignoreCase = true)
      },
      canEditPhotos = canEditTracked,
      canCheckOff = canCheckOff,
      canSendToCart = canSendToShoppingList,
      onCaptureItemPhoto = {
        photoTargetPair = trackedEntry.id to false
        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
      },
      onCaptureLocationPhoto = {
        photoTargetPair = trackedEntry.id to true
        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
      },
      onUpdateItemPhotoUri = { newUri ->
        SpaceInventoryVisualStore.save(context, space, trackedEntry.id, itemPhotoUri = newUri)
        onUpdateVisualMeta(trackedEntry.id, newUri, null, null, null)
      },
      onUpdateLocationPhotoUri = { newShelfUri ->
        SpaceInventoryVisualStore.save(context, space, trackedEntry.id, locationPhotoUri = newShelfUri)
        onUpdateVisualMeta(trackedEntry.id, null, newShelfUri, null, null)
      },
      onStepDown = { onStepDownItem(trackedEntry.id) },
      onStepUp = { onStepUpItem(trackedEntry.id) },
      onSendToCart = { onSendSingleToCart(trackedEntry.id) },
      onDismiss = { trackingItemId = null }
    )
  }

  // Quick Storage Location Zone & Shelf Spot Editor Dialog
  val spotTargetEntry = spotEditorTargetId?.let { id -> spaceOnlyEntries.find { it.id == id } }
  if (spotTargetEntry != null) {
    SpaceLocationSpotDialog(
      entry = spotTargetEntry,
      suggestedZones = space.defaultZones,
      onSave = { newZone, newSpot ->
        SpaceInventoryVisualStore.save(
          context = context,
          space = space,
          itemId = spotTargetEntry.id,
          locationZone = newZone,
          subLocationSpot = newSpot
        )
        onUpdateVisualMeta(spotTargetEntry.id, null, null, newZone, newSpot)
        spotEditorTargetId = null
      },
      onDismiss = { spotEditorTargetId = null }
    )
  }
}

@Composable
private fun SpaceInventoryPhotoCard(
  entry: SpaceInventoryEntry,
  spaceAccent: Color,
  alertAccent: Color,
  honeyAccent: Color,
  canEdit: Boolean = true,
  canCheckOff: Boolean = true,
  canSendToCart: Boolean = true,
  onUpdateItemPhoto: (String) -> Unit,
  onUpdateLocationPhoto: (String) -> Unit,
  onEditSpot: () -> Unit,
  onEditItem: () -> Unit,
  onTrackHistory: () -> Unit,
  onStepDown: () -> Unit,
  onStepUp: () -> Unit,
  onSendToCart: () -> Unit,
  onDelete: () -> Unit
) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        // Dual Thumbnails: Item Photo + Storage Location / Shelf Photo
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          FoodItemThumbnail(
            name = entry.name,
            category = entry.iconCategory,
            customPhotoUri = entry.itemPhotoUri,
            size = 54.dp,
            shapeRadius = 12.dp,
            quantityText = entry.quantityDisplay,
            location = entry.fallbackLocation,
            subLocation = "${entry.locationZone} • ${entry.subLocationSpot}",
            customLocationPhotoUri = entry.locationPhotoUri,
            subtitleText = entry.statusOrExpiryLabel,
            onUpdateItemPhotoUri = if (canEdit) onUpdateItemPhoto else null,
            onUpdateLocationPhotoUri = if (canEdit) onUpdateLocationPhoto else null
          )
          StorageLocationThumbnail(
            location = entry.fallbackLocation,
            subLocation = "${entry.locationZone} • ${entry.subLocationSpot}",
            customLocationPhotoUri = entry.locationPhotoUri,
            size = 54.dp,
            shapeRadius = 12.dp,
            itemName = entry.name,
            itemCategory = entry.iconCategory,
            customItemPhotoUri = entry.itemPhotoUri,
            quantityText = entry.quantityDisplay,
            onUpdateLocationPhotoUri = if (canEdit) onUpdateLocationPhoto else null,
            onUpdateItemPhotoUri = if (canEdit) onUpdateItemPhoto else null
          )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = entry.name,
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            if (entry.isPrivate) {
              Spacer(modifier = Modifier.width(6.dp))
              Icon(
                Icons.Default.Lock,
                contentDescription = "Private item",
                tint = spaceAccent,
                modifier = Modifier.size(13.dp)
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .padding(top = 2.dp)
              .clickable(enabled = canEdit) { onEditSpot() }
          ) {
            Icon(
              Icons.Default.Place,
              contentDescription = null,
              tint = spaceAccent,
              modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = buildString {
                append(entry.locationZone)
                if (entry.subLocationSpot.isNotBlank()) append(" (${entry.subLocationSpot})")
              },
              style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                color = spaceAccent
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }

          Text(
            text = "${entry.categoryLabel} • ${UnitConverter.formatPrice(entry.priceCents)} • ${entry.subtitle}",
            style = MaterialTheme.typography.labelSmall.copy(
              color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 4.dp)
          ) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = when {
                entry.isOutOfStock || entry.isAlertOrExpiring -> MaterialTheme.colorScheme.errorContainer
                entry.isRunningLow -> moodHeroAccentSoft()
                else -> MaterialTheme.colorScheme.primaryContainer
              }
            ) {
              Text(
                text = "${entry.statusBadge} • ${entry.statusOrExpiryLabel}",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  color = when {
                    entry.isOutOfStock || entry.isAlertOrExpiring -> MaterialTheme.colorScheme.onErrorContainer
                    entry.isRunningLow -> moodHeroOnAccent()
                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                  }
                ),
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
              )
            }
            if (entry.notes.isNotBlank()) {
              Text(
                text = entry.notes,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          if (!canEdit) {
            Spacer(modifier = Modifier.height(4.dp))
            OwnershipLockBadge(
              createdByName = entry.createdByName,
              canEditOrDelete = false
            )
          }
        }

        // Quick Stepper (- / +)
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = entry.quantityDisplay,
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              color = if (entry.isOutOfStock || entry.isRunningLow) alertAccent else spaceAccent
            )
          )
          Text(
            text = entry.minStockDisplay,
            style = MaterialTheme.typography.labelSmall.copy(
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 4.dp)
          ) {
            IconButton(
              onClick = onStepDown,
              enabled = canCheckOff,
              modifier = Modifier
                .size(40.dp)
                .testTag("card_step_down_${entry.space.spaceKey.lowercase()}_${entry.id}")
            ) {
              Icon(
                Icons.Default.Remove,
                contentDescription = entry.stepDownLabel,
                tint = if (canCheckOff) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
              )
            }
            IconButton(
              onClick = onStepUp,
              enabled = canCheckOff,
              modifier = Modifier
                .size(40.dp)
                .testTag("card_step_up_${entry.space.spaceKey.lowercase()}_${entry.id}")
            ) {
              Icon(
                Icons.Default.Add,
                contentDescription = entry.stepUpLabel,
                tint = if (canCheckOff) spaceAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
      Spacer(modifier = Modifier.height(4.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          if (canEdit) {
            TextButton(onClick = onEditItem) {
              Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp), tint = spaceAccent)
              Spacer(modifier = Modifier.width(4.dp))
              Text("Edit", fontSize = 12.sp, color = spaceAccent, fontWeight = FontWeight.SemiBold)
            }
          }
          TextButton(onClick = onTrackHistory) {
            Icon(
              Icons.Default.History,
              contentDescription = null,
              modifier = Modifier.size(15.dp),
              tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Track", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
          }
          if (canEdit) {
            TextButton(onClick = onEditSpot) {
              Icon(
                Icons.Default.Place,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = spaceAccent
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Spot", fontSize = 12.sp, color = spaceAccent)
            }
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          if (canSendToCart) {
            TextButton(onClick = onSendToCart) {
              Icon(
                Icons.Default.AddShoppingCart,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = if (entry.isRunningLow || entry.isOutOfStock) alertAccent else honeyAccent
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (entry.isRunningLow || entry.isOutOfStock) "Restock" else "To Cart",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (entry.isRunningLow || entry.isOutOfStock) alertAccent else honeyAccent
              )
            }
          }
          if (canEdit) {
            IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
              Icon(
                Icons.Default.Delete,
                contentDescription = "Delete ${entry.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun TrackSpaceInventoryItemDialog(
  entry: SpaceInventoryEntry,
  movements: List<InventoryMovement>,
  canEditPhotos: Boolean = true,
  canCheckOff: Boolean = true,
  canSendToCart: Boolean = true,
  onCaptureItemPhoto: () -> Unit,
  onCaptureLocationPhoto: () -> Unit,
  onUpdateItemPhotoUri: (String) -> Unit,
  onUpdateLocationPhotoUri: (String) -> Unit,
  onStepDown: () -> Unit,
  onStepUp: () -> Unit,
  onSendToCart: () -> Unit,
  onDismiss: () -> Unit
) {
  val spaceAccent = when (entry.space) {
    HouseholdInventorySpace.KITCHEN -> adaptiveForestAccent()
    HouseholdInventorySpace.CHORES -> adaptiveHoneyAccent()
    HouseholdInventorySpace.WARDROBE -> adaptiveSlateAccent()
    HouseholdInventorySpace.BODY_CARE -> adaptivePlumAccent()
  }
  val alertAccent = adaptiveTerracottaAccent()
  val dateFormatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Track: ${entry.name}",
    subtitle = "${entry.space.title} • ${entry.locationZone} (${entry.subLocationSpot.ifBlank { "Standard Spot" }})",
    footer = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
      ) {
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.heightIn(min = 48.dp)
        ) {
          Text("Done", fontWeight = FontWeight.Bold)
        }
      }
    }
  ) {
        if (!canEditPhotos) {
          OwnershipLockBadge(
            createdByName = entry.createdByName,
            canEditOrDelete = false
          )
        }

        // Dual Photos & Quick Camera Buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          FoodItemThumbnail(
            name = entry.name,
            category = entry.iconCategory,
            customPhotoUri = entry.itemPhotoUri,
            size = 64.dp,
            shapeRadius = 12.dp,
            quantityText = entry.quantityDisplay,
            location = entry.fallbackLocation,
            subLocation = "${entry.locationZone} • ${entry.subLocationSpot}",
            customLocationPhotoUri = entry.locationPhotoUri,
            subtitleText = entry.statusOrExpiryLabel,
            onUpdateItemPhotoUri = if (canEditPhotos) onUpdateItemPhotoUri else null,
            onUpdateLocationPhotoUri = if (canEditPhotos) onUpdateLocationPhotoUri else null
          )
          StorageLocationThumbnail(
            location = entry.fallbackLocation,
            subLocation = "${entry.locationZone} • ${entry.subLocationSpot}",
            customLocationPhotoUri = entry.locationPhotoUri,
            size = 64.dp,
            shapeRadius = 12.dp,
            itemName = entry.name,
            itemCategory = entry.iconCategory,
            customItemPhotoUri = entry.itemPhotoUri,
            quantityText = entry.quantityDisplay,
            onUpdateLocationPhotoUri = if (canEditPhotos) onUpdateLocationPhotoUri else null,
            onUpdateItemPhotoUri = if (canEditPhotos) onUpdateItemPhotoUri else null
          )
          if (canEditPhotos) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              OutlinedButton(
                onClick = onCaptureItemPhoto,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp), tint = spaceAccent)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Update Item Photo", fontSize = 11.sp)
              }
              OutlinedButton(
                onClick = onCaptureLocationPhoto,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(14.dp), tint = spaceAccent)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Update Location Photo", fontSize = 11.sp)
              }
            }
          }
        }

        // Stock Level & Quick Step Controls
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = "Current Status: ${entry.quantityDisplay} (${entry.minStockDisplay})",
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
            )
            Text(
              text = "Category: ${entry.categoryLabel} • Value: ${UnitConverter.formatPrice(entry.priceCents)} • ${entry.statusOrExpiryLabel}",
              style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = onStepDown,
                enabled = canCheckOff,
                modifier = Modifier.weight(1f)
              ) {
                Text(entry.stepDownLabel)
              }
              Button(
                onClick = onStepUp,
                enabled = canCheckOff,
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.weight(1f)
              ) {
                Text(entry.stepUpLabel)
              }
              if (canSendToCart) {
                OutlinedButton(
                  onClick = onSendToCart,
                  modifier = Modifier.weight(1f)
                ) {
                  Text("To Cart")
                }
              }
            }
          }
        }

        Text(
          text = "Movement & Audit History (${movements.size})",
          style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
          )
        )

        if (movements.isEmpty()) {
          Text(
            text = "No stock changes logged yet for this item. Adjusting stock or status records an audit entry automatically.",
            style = MaterialTheme.typography.bodySmall.copy(
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            movements.sortedByDescending { it.timestampMillis }.take(10).forEach { mov ->
              val formattedDate = runCatching { dateFormatter.format(Date(mov.timestampMillis)) }.getOrDefault("")
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                  .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = mov.reason.ifBlank { "${entry.space.shortLabel} update" },
                    style = MaterialTheme.typography.labelMedium.copy(
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface
                    )
                  )
                  Text(
                    text = "$formattedDate • by ${mov.performedByMemberName}",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  )
                }
                Text(
                  text = "${if (mov.changeAmount >= 0) "+" else ""}${UnitConverter.formatQuantity(mov.changeAmount)} ${mov.unit}",
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (mov.changeAmount >= 0) spaceAccent else alertAccent
                  )
                )
              }
            }
          }
        }
  }
}

@Composable
private fun SpaceLocationSpotDialog(
  entry: SpaceInventoryEntry,
  suggestedZones: List<String>,
  onSave: (zone: String, spot: String) -> Unit,
  onDismiss: () -> Unit
) {
  var zone by remember(entry) { mutableStateOf(entry.locationZone) }
  var spot by remember(entry) { mutableStateOf(entry.subLocationSpot) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Storage Location & Shelf Spot",
    subtitle = "${entry.name} (${entry.space.shortLabel})",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Spot",
        onCancel = onDismiss,
        onConfirm = { onSave(zone.trim().ifBlank { entry.locationZone }, spot.trim()) }
      )
    }
  ) {

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(suggestedZones) { suggested ->
            FilterChip(
              label = suggested,
              selected = zone.equals(suggested, ignoreCase = true),
              onClick = { zone = suggested }
            )
          }
        }

        OutlinedTextField(
          value = zone,
          onValueChange = { zone = it },
          label = { Text("Storage Location Zone") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
          value = spot,
          onValueChange = { spot = it },
          label = { Text("Specific Shelf, Bin, Drawer, or Rack Spot") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
  }
}
