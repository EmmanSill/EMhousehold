package com.example.familyos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.familyos.domain.AiMealEngine
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.FoodWasteRecord
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.InventoryItem
import com.example.familyos.ui.components.GovernanceActionBanner
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.AmberAlertContainer
import com.example.ui.theme.RoseAllergy
import com.example.ui.theme.RoseAllergyContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun FoodWasteScreen(
  inventory: List<InventoryItem>,
  wasteRecords: List<FoodWasteRecord>,
  onLogWaste: (FoodWasteRecord, String?) -> Unit,
  onBack: () -> Unit,
  actorGovernance: ActorGovernanceContext = ActorGovernanceContext(isFoundingCreator = true),
  modifier: Modifier = Modifier
) {
  val canCreateKitchen = actorGovernance.canCreate(GovernanceSpace.KITCHEN)
  var showLogDialog by remember { mutableStateOf(false) }
  val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

  val totalLossCents = wasteRecords.sumOf { it.estimatedLossCents }
  val averageLossPerIncidentCents = if (wasteRecords.isNotEmpty()) {
    (totalLossCents.toDouble() / wasteRecords.size.toDouble()).roundToInt()
  } else {
    0
  }

  // At-risk inventory items: in-stock items expiring within 3 days or marked as leftover
  val expiringSoonItems = remember(inventory, todayStr) {
    inventory.filter { item ->
      item.quantity > 0.001 && (
        item.isLeftover ||
          (item.expirationDate.isNotBlank() &&
            (UnitConverter.daysBetweenDates(todayStr, item.expirationDate) ?: 999) <= 3)
        )
    }
  }
  val atRiskValueCents = expiringSoonItems.sumOf { it.priceCents.coerceAtLeast(0) }

  // Group waste records by reason for the Waste by Reason Chart
  val wasteByReason = remember(wasteRecords) {
    wasteRecords
      .groupBy { it.reason.ifBlank { "Unspecified" } }
      .map { (reason, records) ->
        Triple(reason, records.sumOf { it.estimatedLossCents }, records.size)
      }
      .sortedByDescending { it.second }
  }

  val leftoverSuggestions = remember(inventory) {
    AiMealEngine.suggestLeftoverTransformations(inventory)
  }

  val metrics = com.example.familyos.ui.components.rememberResponsiveMetrics()
  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      com.example.familyos.ui.components.SanctuarySubScreenTopBar(
        title = "Food Waste Care",
        subtitle = "Track & reduce kitchen food waste",
        onBack = onBack,
        backTestTag = "waste_back_button"
      )
    },
    floatingActionButton = {
      if (canCreateKitchen) {
        FloatingActionButton(
          onClick = { showLogDialog = true },
          containerColor = RoseAllergy,
          contentColor = Color.White,
          modifier = Modifier.testTag("fab_log_waste")
        ) {
          Icon(Icons.Default.Add, contentDescription = "Log Waste")
        }
      }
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
          .then(com.example.familyos.ui.components.responsiveScreenContainerModifier()),
        verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
        contentPadding = PaddingValues(top = metrics.verticalPadding, bottom = metrics.bottomFabSafePadding)
      ) {
        if (!canCreateKitchen) {
          item(key = "waste_governance_banner") {
            GovernanceActionBanner(
              message = "View-only Kitchen access. Logging new food waste entries is restricted by your household Admin.",
              isWarning = true
            )
          }
        }

        // 1. Loss Summary & At-Risk Inventory Rollup Cards
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Card(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = RoseAllergyContainer)
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "Total Recorded Loss",
                    style = MaterialTheme.typography.labelMedium.copy(
                      fontWeight = FontWeight.Bold,
                      color = RoseAllergy
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Icon(
                    Icons.Default.DeleteSweep,
                    contentDescription = null,
                    tint = RoseAllergy,
                    modifier = Modifier.size(20.dp)
                  )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = UnitConverter.formatPrice(totalLossCents),
                  style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = RoseAllergy
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "${wasteRecords.size} incidents • Avg ${UnitConverter.formatPrice(averageLossPerIncidentCents)}",
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }

            Card(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = AmberAlertContainer)
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "At-Risk (≤ 3 Days)",
                    style = MaterialTheme.typography.labelMedium.copy(
                      fontWeight = FontWeight.Bold,
                      color = AmberAlert
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = AmberAlert,
                    modifier = Modifier.size(20.dp)
                  )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = UnitConverter.formatPrice(atRiskValueCents),
                  style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = AmberAlert
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "${expiringSoonItems.size} items ready to rescue",
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
        }

        // 2. Waste by Reason Breakdown Chart
        if (wasteByReason.isNotEmpty()) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.Default.BarChart,
                    contentDescription = null,
                    tint = RoseAllergy,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Waste Loss by Reason Chart",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                  )
                }
                Spacer(modifier = Modifier.height(10.dp))

                val baseLoss = totalLossCents.coerceAtLeast(1)
                for ((reasonName, reasonCents, count) in wasteByReason) {
                  val pct = ((reasonCents.toDouble() / baseLoss.toDouble()) * 100.0).roundToInt()
                  val ratio = (reasonCents.toFloat() / baseLoss.toFloat()).coerceIn(0f, 1f)
                  Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                      Text(
                        text = "$reasonName ($count)",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                      )
                      Text(
                        text = "${UnitConverter.formatPrice(reasonCents)} ($pct%)",
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontWeight = FontWeight.Bold,
                          color = RoseAllergy
                        )
                      )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                      progress = { ratio },
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                      color = RoseAllergy
                    )
                  }
                }
              }
            }
          }
        }

        // 3. Leftover Transformation Ideas
        item {
          Text(
            text = "Leftover Rescue Ideas",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
          )
        }

        items(leftoverSuggestions) { suggestion ->
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Default.AutoAwesome,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Rescue: ${suggestion.sourceItem}",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                  )
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = suggestion.suggestedDish,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = suggestion.preparationTip,
                style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
              if (suggestion.missingIngredients.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "Pantry additions: ${suggestion.missingIngredients.joinToString(", ")}",
                  style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.primary)
                )
              }
            }
          }
        }

        // 4. Historical Waste Log
        item {
          Text(
            text = "Waste Audit Log",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
          )
        }

        if (wasteRecords.isEmpty()) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
              Text(
                text = "No food waste recorded yet. Excellent job keeping the kitchen zero-waste!",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp)
              )
            }
          }
        } else {
          items(wasteRecords, key = { it.id }) { record ->
            val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(record.timestampMillis))
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${record.itemName} (${UnitConverter.formatQuantity(record.quantity)} ${record.unit})",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                  )
                  Text(
                    text = "Reason: ${record.reason} • $dateStr",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                }
                Text(
                  text = "-${UnitConverter.formatPrice(record.estimatedLossCents)}",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = RoseAllergy)
                )
              }
            }
          }
        }
      }
    }

    if (showLogDialog) {
      LogWasteDialog(
        inventory = inventory,
        onDismiss = { showLogDialog = false },
        onConfirm = { record, invId ->
          onLogWaste(record, invId)
          showLogDialog = false
        }
      )
    }
  }
}

@Composable
fun LogWasteDialog(
  inventory: List<InventoryItem>,
  onDismiss: () -> Unit,
  onConfirm: (FoodWasteRecord, String?) -> Unit
) {
  val inStockInventory = remember(inventory) { inventory.filter { it.quantity > 0.001 } }
  var selectedInv by remember { mutableStateOf<InventoryItem?>(inStockInventory.firstOrNull()) }
  var itemName by remember { mutableStateOf(selectedInv?.name ?: "") }
  var quantityStr by remember {
    mutableStateOf(selectedInv?.let { UnitConverter.formatQuantity(it.quantity) } ?: "1")
  }
  var unitStr by remember { mutableStateOf(selectedInv?.unit ?: "item") }
  var reason by remember { mutableStateOf("Expired") }
  var lossDollars by remember {
    mutableStateOf(
      selectedInv?.let { String.format(Locale.US, "%.2f", it.priceCents / 100.0) } ?: "3.50"
    )
  }

  com.example.familyos.ui.components.AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Log Discarded Food",
    subtitle = "Record food waste and deduct from pantry stock",
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Log Waste",
        onCancel = onDismiss,
        onConfirm = {
          val cents = ((lossDollars.toDoubleOrNull() ?: 3.0) * 100.0).roundToInt().coerceAtLeast(0)
          val qty = (quantityStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.01)
          val record = FoodWasteRecord(
            id = "waste_${UUID.randomUUID()}",
            itemName = itemName.ifBlank { "Discarded Food" },
            quantity = qty,
            unit = unitStr.ifBlank { "item" },
            reason = reason.ifBlank { "Expired" },
            estimatedLossCents = cents
          )
          onConfirm(record, selectedInv?.id)
        },
        confirmContainerColor = RoseAllergy
      )
    }
  ) {
    if (inStockInventory.isNotEmpty()) {
      Text(
        text = "Pick from in-stock inventory (or type custom item below):",
        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(inStockInventory, key = { it.id }) { inv ->
          FilterChip(
            selected = selectedInv?.id == inv.id,
            onClick = {
              selectedInv = inv
              itemName = inv.name
              quantityStr = UnitConverter.formatQuantity(inv.quantity)
              unitStr = inv.unit
              lossDollars = String.format(Locale.US, "%.2f", inv.priceCents / 100.0)
            },
            label = { Text("${inv.name} (${UnitConverter.formatQuantity(inv.quantity)} ${inv.unit})") }
          )
        }
      }
    }

    OutlinedTextField(
      value = itemName,
      onValueChange = {
        itemName = it
        val currentSelectedInv = selectedInv
        if (currentSelectedInv != null && !currentSelectedInv.name.equals(it, ignoreCase = true)) {
          selectedInv = null
        }
      },
      label = { Text("Food Item Name") },
      modifier = Modifier.fillMaxWidth()
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      OutlinedTextField(
        value = quantityStr,
        onValueChange = { quantityStr = it },
        label = { Text("Wasted Qty") },
        modifier = Modifier.weight(1f),
        singleLine = true
      )
      OutlinedTextField(
        value = unitStr,
        onValueChange = { unitStr = it },
        label = { Text("Unit") },
        modifier = Modifier.weight(1f),
        singleLine = true
      )
    }

    OutlinedTextField(
      value = reason,
      onValueChange = { reason = it },
      label = { Text("Reason (Expired, Spoilage, Leftover forgotten)") },
      modifier = Modifier.fillMaxWidth()
    )

    OutlinedTextField(
      value = lossDollars,
      onValueChange = { lossDollars = it },
      label = { Text("Estimated Loss in $ (e.g. 4.25)") },
      modifier = Modifier.fillMaxWidth()
    )
  }
}
