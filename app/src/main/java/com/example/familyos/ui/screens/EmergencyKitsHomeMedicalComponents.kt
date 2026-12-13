package com.example.familyos.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.familyos.domain.EmergencyReadinessEngine
import com.example.familyos.model.EmergencyKitBucket
import com.example.familyos.model.EmergencyReadinessSnapshot
import com.example.familyos.model.EmergencySupplyItem
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.HomeSafetyProfile
import com.example.familyos.model.HomeSafetySpot
import com.example.familyos.model.HomeSafetySpotType
import com.example.familyos.model.MemberMedicalCard
import com.example.familyos.model.SupplyStatus
import java.io.File
import java.time.LocalDate
import java.util.UUID

// =============================================================================
// TAB 3: Go-Bags, First-Aid Kits, Expiry Alerts & Shopping List Sync
// =============================================================================

@Composable
fun EmergencyKitsAndSuppliesTab(
  snapshot: EmergencyReadinessSnapshot,
  onSaveSupply: (EmergencySupplyItem) -> Unit,
  onDeleteSupply: (String) -> Unit,
  onUpdateQty: (String, Int) -> Unit,
  onPushOneToShopping: (String) -> Unit,
  onPushAllNeededToShopping: () -> Unit,
  onToggleAutoPush: (Boolean) -> Unit,
  onOpenShoppingList: () -> Unit
) {
  var selectedBucket by remember { mutableStateOf<EmergencyKitBucket?>(null) }
  var editingItem by remember { mutableStateOf<EmergencySupplyItem?>(null) }
  var showEditor by remember { mutableStateOf(false) }

  val neededCount = snapshot.supplies.count { EmergencyReadinessEngine.resolveSupplyStatus(it).needsRestock }
  val filtered = remember(snapshot.supplies, selectedBucket) {
    val list = if (selectedBucket == null) snapshot.supplies else snapshot.supplies.filter { it.bucket == selectedBucket }
    list.sortedByDescending { EmergencyReadinessEngine.resolveSupplyStatus(it).needsRestock }
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Shopping List Sync Control Card
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      shape = RoundedCornerShape(20.dp)
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Auto-Push Missing/Expired to Shopping",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = if (neededCount > 0) "$neededCount supply item${if (neededCount == 1) "" else "s"} need restocking or replacement"
              else "All tracked Go-Bag & First-Aid supplies are stocked & unexpired",
              style = MaterialTheme.typography.bodySmall,
              color = if (neededCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
          }
          Switch(
            checked = snapshot.autoPushSuppliesToShopping,
            onCheckedChange = onToggleAutoPush,
            modifier = Modifier.testTag("supplies_auto_push_switch")
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = onPushAllNeededToShopping,
            modifier = Modifier
              .weight(1f)
              .testTag("push_all_supplies_shopping"),
            shape = RoundedCornerShape(14.dp)
          ) {
            Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Sync Needed ($neededCount)")
          }
          OutlinedButton(
            onClick = onOpenShoppingList,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag("open_shopping_from_safety")
          ) {
            Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("List")
          }
        }
      }
    }

    // Bucket Filter Row + Add Button
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier
          .weight(1f)
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        FilterChip(
          selected = selectedBucket == null,
          onClick = { selectedBucket = null },
          label = { Text("All (${snapshot.supplies.size})") }
        )
        EmergencyKitBucket.entries.forEach { bucket ->
          val count = snapshot.supplies.count { it.bucket == bucket }
          FilterChip(
            selected = selectedBucket == bucket,
            onClick = { selectedBucket = bucket },
            label = { Text("${bucket.shortLabel} ($count)") }
          )
        }
      }
      FilledTonalButton(
        onClick = {
          editingItem = EmergencySupplyItem(bucket = selectedBucket ?: EmergencyKitBucket.GO_BAG)
          showEditor = true
        },
        modifier = Modifier.testTag("add_emergency_supply_button"),
        shape = RoundedCornerShape(14.dp)
      ) {
        Icon(Icons.Default.Add, contentDescription = "Add supply item", modifier = Modifier.size(18.dp))
        Text("Add")
      }
    }

    // Supply Items List
    filtered.forEach { item ->
      val status = EmergencyReadinessEngine.resolveSupplyStatus(item)
      val daysLeft = EmergencyReadinessEngine.daysUntilExpiry(item)
      val statusBg = when (status) {
        SupplyStatus.READY -> MaterialTheme.colorScheme.primaryContainer
        SupplyStatus.EXPIRING_SOON, SupplyStatus.LOW -> MaterialTheme.colorScheme.tertiaryContainer
        SupplyStatus.MISSING, SupplyStatus.EXPIRED -> MaterialTheme.colorScheme.errorContainer
      }
      val statusInk = when (status) {
        SupplyStatus.READY -> MaterialTheme.colorScheme.onPrimaryContainer
        SupplyStatus.EXPIRING_SOON, SupplyStatus.LOW -> MaterialTheme.colorScheme.onTertiaryContainer
        SupplyStatus.MISSING, SupplyStatus.EXPIRED -> MaterialTheme.colorScheme.onErrorContainer
      }

      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(color = statusBg, shape = RoundedCornerShape(8.dp)) {
                  Text(
                    text = when {
                      status == SupplyStatus.EXPIRING_SOON && daysLeft != null -> "Expires in ${daysLeft}d"
                      status == SupplyStatus.EXPIRED -> "EXPIRED"
                      else -> status.label
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = statusInk,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                  )
                }
                Text(
                  text = item.bucket.shortLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
              )
              if (item.locationNote.isNotBlank() || item.expiryDateIso.isNotBlank()) {
                Text(
                  text = listOfNotNull(
                    item.locationNote.takeIf { it.isNotBlank() },
                    item.expiryDateIso.takeIf { it.isNotBlank() }?.let { "Exp: $it" }
                  ).joinToString(" • "),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            Row {
              IconButton(
                onClick = {
                  editingItem = item
                  showEditor = true
                },
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(Icons.Default.Edit, contentDescription = "Edit supply", modifier = Modifier.size(19.dp))
              }
              IconButton(
                onClick = { onDeleteSupply(item.id) },
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete supply", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            // Quantity Stepper
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              IconButton(
                onClick = { onUpdateQty(item.id, (item.quantityPacked - 1).coerceAtLeast(0)) },
                modifier = Modifier.size(38.dp)
              ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease quantity")
              }
              Text(
                text = "${item.quantityPacked} / ${item.quantityTarget} ${item.unit}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
              )
              IconButton(
                onClick = { onUpdateQty(item.id, item.quantityPacked + 1) },
                modifier = Modifier.size(38.dp)
              ) {
                Icon(Icons.Default.Add, contentDescription = "Increase quantity")
              }
            }

            if (status.needsRestock) {
              FilledTonalButton(
                onClick = { onPushOneToShopping(item.id) },
                shape = RoundedCornerShape(12.dp)
              ) {
                Icon(
                  imageVector = if (item.pushedToShoppingList) Icons.Default.CheckCircle else Icons.Default.AddShoppingCart,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (item.pushedToShoppingList) "On List" else "Shop")
              }
            }
          }
        }
      }
    }
  }

  val currentEditing = editingItem
  if (showEditor && currentEditing != null) {
    SupplyItemEditorDialog(
      initial = currentEditing,
      onDismiss = { showEditor = false },
      onSave = {
        onSaveSupply(it)
        showEditor = false
      }
    )
  }
}

@Composable
private fun SupplyItemEditorDialog(
  initial: EmergencySupplyItem,
  onDismiss: () -> Unit,
  onSave: (EmergencySupplyItem) -> Unit
) {
  var name by remember { mutableStateOf(initial.name) }
  var bucket by remember { mutableStateOf(initial.bucket) }
  var targetQty by remember { mutableStateOf(initial.quantityTarget.toString()) }
  var packedQty by remember { mutableStateOf(initial.quantityPacked.toString()) }
  var unit by remember { mutableStateOf(initial.unit.ifBlank { "pcs" }) }
  var expiryIso by remember { mutableStateOf(initial.expiryDateIso) }
  var location by remember { mutableStateOf(initial.locationNote) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial.name.isBlank()) "Add Emergency Supply" else "Edit Supply Item") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Item Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          EmergencyKitBucket.entries.forEach { b ->
            FilterChip(
              selected = bucket == b,
              onClick = { bucket = b },
              label = { Text(b.shortLabel) }
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = packedQty,
            onValueChange = { packedQty = it.filter(Char::isDigit) },
            label = { Text("Packed") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = targetQty,
            onValueChange = { targetQty = it.filter(Char::isDigit) },
            label = { Text("Target") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = unit,
            onValueChange = { unit = it },
            label = { Text("Unit") },
            singleLine = true,
            modifier = Modifier.weight(1f)
          )
        }
        OutlinedTextField(
          value = expiryIso,
          onValueChange = { expiryIso = it },
          label = { Text("Expiry Date (YYYY-MM-DD, optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          TextButton(onClick = { expiryIso = LocalDate.now().plusMonths(6).toString() }) { Text("+6 mo") }
          TextButton(onClick = { expiryIso = LocalDate.now().plusYears(1).toString() }) { Text("+1 yr") }
          TextButton(onClick = { expiryIso = "" }) { Text("No Expiry") }
        }
        OutlinedTextField(
          value = location,
          onValueChange = { location = it },
          label = { Text("Storage Location") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        enabled = name.isNotBlank(),
        onClick = {
          onSave(
            initial.copy(
              name = name.trim(),
              bucket = bucket,
              quantityPacked = packedQty.toIntOrNull()?.coerceAtLeast(0) ?: 0,
              quantityTarget = targetQty.toIntOrNull()?.coerceAtLeast(1) ?: 1,
              unit = unit.trim().ifBlank { "pcs" },
              expiryDateIso = expiryIso.trim(),
              locationNote = location.trim()
            )
          )
        }
      ) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
  )
}

// =============================================================================
// TAB 4: Home Shutoffs, Exits, Meeting Spots & Family Medical / ICE Cards
// =============================================================================

@Composable
fun EmergencyHomeAndMedicalTab(
  snapshot: EmergencyReadinessSnapshot,
  externalEmergencyContacts: List<ExternalContact>,
  onSaveHomeProfile: (HomeSafetyProfile) -> Unit,
  onSaveHomeSpot: (HomeSafetySpot) -> Unit,
  onAttachSpotPhoto: (spotId: String, uri: Uri) -> Unit,
  onSaveMedicalCard: (MemberMedicalCard) -> Unit,
  onSaveExternalContact: (ExternalContact) -> Unit = {}
) {
  val context = LocalContext.current
  var subTab by remember { mutableIntStateOf(0) } // 0 = Home Blueprint, 1 = Medical & ICE Cards
  var showProfileEditor by remember { mutableStateOf(false) }
  var editingSpot by remember { mutableStateOf<HomeSafetySpot?>(null) }
  var editingMedical by remember { mutableStateOf<MemberMedicalCard?>(null) }
  var editingExternalIce by remember { mutableStateOf<ExternalContact?>(null) }
  var pendingPhotoSpotId by remember { mutableStateOf<String?>(null) }

  // Zero-permission Android Photo Picker for shutoff/exit photos
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    val targetSpot = pendingPhotoSpotId
    if (uri != null && !targetSpot.isNullOrBlank()) {
      onAttachSpotPhoto(targetSpot, uri)
    }
    pendingPhotoSpotId = null
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = subTab == 0,
        onClick = { subTab = 0 },
        leadingIcon = { Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp)) },
        label = { Text("Shutoffs, Exits & Spots") },
        modifier = Modifier.testTag("home_map_subtab")
      )
      FilterChip(
        selected = subTab == 1,
        onClick = { subTab = 1 },
        leadingIcon = { Icon(Icons.Default.MedicalServices, contentDescription = null, modifier = Modifier.size(18.dp)) },
        label = { Text("Medical & ICE Cards") },
        modifier = Modifier.testTag("medical_cards_subtab")
      )
    }

    if (subTab == 0) {
      // Home Address & Emergency Hotline Card
      val profile = snapshot.homeProfile
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text("Home Dispatch Info (Offline Ready)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            TextButton(onClick = { showProfileEditor = true }) {
              Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Edit")
            }
          }
          Text(
            text = "Emergency: ${profile.emergencyNumber.ifBlank { "911" }}  •  Poison: ${profile.poisonControlNumber.ifBlank { "1-800-222-1222" }}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.error
          )
          Text(
            text = "Address: ${profile.homeAddress.ifBlank { "Tap Edit to add street address so kids can recite it to dispatch" }}",
            style = MaterialTheme.typography.bodyMedium
          )
          if (profile.crossStreets.isNotBlank() || profile.outOfAreaContactName.isNotBlank()) {
            Text(
              text = listOfNotNull(
                profile.crossStreets.takeIf { it.isNotBlank() }?.let { "Cross-streets: $it" },
                profile.outOfAreaContactName.takeIf { it.isNotBlank() }?.let { "Out-of-Area Contact: $it (${profile.outOfAreaContactPhone})" }
              ).joinToString(" • "),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("Shutoffs, Exits & Rally Points", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        FilledTonalButton(
          onClick = {
            editingSpot = HomeSafetySpot(
              id = UUID.randomUUID().toString(),
              type = HomeSafetySpotType.SAFE_ROOM,
              label = "New Safety Spot"
            )
          },
          shape = RoundedCornerShape(12.dp)
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Text("Add Spot")
        }
      }

      profile.spots.forEach { spot ->
        val filled = spot.locationDescription.isNotBlank()
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          shape = RoundedCornerShape(18.dp),
          border = if (!filled) BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)) else null,
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(spot.type.shortLabel.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(spot.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              }
              Row {
                IconButton(
                  onClick = {
                    pendingPhotoSpotId = spot.id
                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                  },
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Icon(Icons.Default.CameraAlt, contentDescription = "Attach shutoff photo")
                }
                IconButton(
                  onClick = { editingSpot = spot },
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Icon(Icons.Default.Edit, contentDescription = "Edit home safety spot")
                }
              }
            }
            Text(
              text = if (filled) "Location: ${spot.locationDescription}" else "Location not set yet — tap Edit to record where this is!",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = if (filled) FontWeight.SemiBold else FontWeight.Normal,
              color = if (filled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.tertiary
            )
            if (spot.instructions.isNotBlank()) {
              Text(spot.instructions, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (spot.photoPath.isNotBlank() && File(spot.photoPath).exists()) {
              AsyncImage(
                model = File(spot.photoPath),
                contentDescription = "Photo of ${spot.label}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(140.dp)
                  .clip(RoundedCornerShape(14.dp))
              )
            }
          }
        }
      }
    } else {
      // Quick Emergency Dial Banner
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Emergency Services", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onErrorContainer)
            Text(
              text = "Dial ${snapshot.homeProfile.emergencyNumber.ifBlank { "911" }}",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.error
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
              onClick = { showProfileEditor = true },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("edit_quick_emergency_number_button")
            ) {
              Icon(
                Icons.Default.Edit,
                contentDescription = "Edit emergency dispatch number",
                tint = MaterialTheme.colorScheme.onErrorContainer
              )
            }
            Button(
              onClick = {
                val dial = snapshot.homeProfile.emergencyNumber.ifBlank { "911" }
                runCatching {
                  context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dial")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
              },
              shape = RoundedCornerShape(14.dp)
            ) {
              Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Open Dialer")
            }
          }
        }
      }

      // Per-member Medical & Allergy Cards
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("Family Medical & Allergy Cards", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        FilledTonalButton(
          onClick = { editingMedical = MemberMedicalCard(memberName = "") },
          shape = RoundedCornerShape(12.dp)
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Text("Add Card")
        }
      }

      snapshot.medicalCards.forEach { card ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(card.memberName.ifBlank { "Household Member" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  text = listOfNotNull(
                    card.role.takeIf { it.isNotBlank() },
                    card.bloodType.takeIf { it.isNotBlank() }?.let { "Blood: $it" },
                    card.dateOfBirth.takeIf { it.isNotBlank() }?.let { "DOB: $it" }
                  ).joinToString(" • ").ifBlank { "Tap Edit to add blood type, allergies & meds" },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              IconButton(
                onClick = { editingMedical = card },
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(Icons.Default.Edit, contentDescription = "Edit medical card")
              }
            }
            if (card.allergies.isNotBlank()) {
              Surface(color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f), shape = RoundedCornerShape(10.dp)) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                  Text(
                    text = "Allergies: ${card.allergies}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                  )
                }
              }
            }
            if (card.medications.isNotBlank()) {
              Text("Medications: ${card.medications}", style = MaterialTheme.typography.bodySmall)
            }
            if (card.primaryDoctorName.isNotBlank() || card.primaryDoctorPhone.isNotBlank()) {
              Text("Doctor: ${card.primaryDoctorName} ${card.primaryDoctorPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (card.emergencyContactName.isNotBlank() || card.emergencyContactPhone.isNotBlank()) {
              Text("ICE Contact: ${card.emergencyContactName} ${card.emergencyContactPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }

      // Mirrored External Emergency Contacts from Relationships Hub
      if (externalEmergencyContacts.isNotEmpty()) {
        Text("Synced Emergency Contacts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        externalEmergencyContacts.forEach { contact ->
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(contact.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  text = "${contact.category.name} • ${contact.phone.ifBlank { contact.email }}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = { editingExternalIce = contact },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("edit_external_ice_${contact.id}")
                ) {
                  Icon(Icons.Default.Edit, contentDescription = "Edit ${contact.fullName} phone number", tint = MaterialTheme.colorScheme.primary)
                }
                if (contact.phone.isNotBlank()) {
                  IconButton(
                    onClick = {
                      runCatching {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                      }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                  ) {
                    Icon(Icons.Default.Call, contentDescription = "Call ${contact.fullName}", tint = MaterialTheme.colorScheme.primary)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showProfileEditor) {
    HomeProfileEditorDialog(
      initial = snapshot.homeProfile,
      onDismiss = { showProfileEditor = false },
      onSave = {
        onSaveHomeProfile(it)
        showProfileEditor = false
      }
    )
  }

  editingSpot?.let { spot ->
    HomeSpotEditorDialog(
      initial = spot,
      onDismiss = { editingSpot = null },
      onSave = {
        onSaveHomeSpot(it)
        editingSpot = null
      }
    )
  }

  editingMedical?.let { card ->
    MedicalCardEditorDialog(
      initial = card,
      onDismiss = { editingMedical = null },
      onSave = {
        onSaveMedicalCard(it)
        editingMedical = null
      }
    )
  }

  editingExternalIce?.let { contact ->
    ExternalIceContactEditorDialog(
      initial = contact,
      onDismiss = { editingExternalIce = null },
      onSave = { updated ->
        onSaveExternalContact(updated)
        editingExternalIce = null
      }
    )
  }
}

@Composable
private fun ExternalIceContactEditorDialog(
  initial: ExternalContact,
  onDismiss: () -> Unit,
  onSave: (ExternalContact) -> Unit
) {
  var fullName by remember(initial.id) { mutableStateOf(initial.fullName) }
  var phone by remember(initial.id) { mutableStateOf(initial.phone) }
  var email by remember(initial.id) { mutableStateOf(initial.email) }
  var notes by remember(initial.id) { mutableStateOf(initial.notes) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Edit Synced ICE Contact") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it },
          label = { Text("Contact Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("Phone Number") },
          singleLine = true,
          keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone
          ),
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          label = { Text("Email (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Notes (optional)") },
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        enabled = fullName.isNotBlank(),
        onClick = {
          onSave(
            initial.copy(
              fullName = fullName.trim(),
              phone = phone.trim(),
              email = email.trim(),
              notes = notes.trim()
            )
          )
        }
      ) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
  )
}

@Composable
private fun HomeProfileEditorDialog(
  initial: HomeSafetyProfile,
  onDismiss: () -> Unit,
  onSave: (HomeSafetyProfile) -> Unit
) {
  var emergencyNum by remember { mutableStateOf(initial.emergencyNumber.ifBlank { "911" }) }
  var poisonNum by remember { mutableStateOf(initial.poisonControlNumber) }
  var address by remember { mutableStateOf(initial.homeAddress) }
  var crossStreets by remember { mutableStateOf(initial.crossStreets) }
  var gateCode by remember { mutableStateOf(initial.gateOrAccessCode) }
  var outName by remember { mutableStateOf(initial.outOfAreaContactName) }
  var outPhone by remember { mutableStateOf(initial.outOfAreaContactPhone) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Home Safety Dispatch Profile") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedTextField(value = emergencyNum, onValueChange = { emergencyNum = it }, label = { Text("Local Emergency Number (e.g. 911 / 112 / 999)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = poisonNum, onValueChange = { poisonNum = it }, label = { Text("Poison Control Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Full Home Street Address") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = crossStreets, onValueChange = { crossStreets = it }, label = { Text("Nearest Cross-Streets") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = gateCode, onValueChange = { gateCode = it }, label = { Text("Gate / Door Access Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Out-of-Area Family Check-In Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = outPhone, onValueChange = { outPhone = it }, label = { Text("Out-of-Area Contact Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      Button(onClick = {
        onSave(
          initial.copy(
            emergencyNumber = emergencyNum.trim().ifBlank { "911" },
            poisonControlNumber = poisonNum.trim(),
            homeAddress = address.trim(),
            crossStreets = crossStreets.trim(),
            gateOrAccessCode = gateCode.trim(),
            outOfAreaContactName = outName.trim(),
            outOfAreaContactPhone = outPhone.trim()
          )
        )
      }) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
  )
}

@Composable
private fun HomeSpotEditorDialog(
  initial: HomeSafetySpot,
  onDismiss: () -> Unit,
  onSave: (HomeSafetySpot) -> Unit
) {
  var label by remember { mutableStateOf(initial.label) }
  var type by remember { mutableStateOf(initial.type) }
  var location by remember { mutableStateOf(initial.locationDescription) }
  var instructions by remember { mutableStateOf(initial.instructions) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Edit Home Safety Spot") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          HomeSafetySpotType.entries.forEach { t ->
            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.shortLabel) })
          }
        }
        OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Spot Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Exact Location (e.g. Garage north wall)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Action / Shutoff Instructions") }, modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      Button(
        enabled = label.isNotBlank(),
        onClick = {
          onSave(
            initial.copy(
              type = type,
              label = label.trim(),
              locationDescription = location.trim(),
              instructions = instructions.trim(),
              verifiedAtMillis = System.currentTimeMillis()
            )
          )
        }
      ) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
  )
}

@Composable
private fun MedicalCardEditorDialog(
  initial: MemberMedicalCard,
  onDismiss: () -> Unit,
  onSave: (MemberMedicalCard) -> Unit
) {
  var name by remember { mutableStateOf(initial.memberName) }
  var role by remember { mutableStateOf(initial.role) }
  var dob by remember { mutableStateOf(initial.dateOfBirth) }
  var blood by remember { mutableStateOf(initial.bloodType) }
  var allergies by remember { mutableStateOf(initial.allergies) }
  var reactionPlan by remember { mutableStateOf(initial.allergyReactionPlan) }
  var meds by remember { mutableStateOf(initial.medications) }
  var conditions by remember { mutableStateOf(initial.medicalConditions) }
  var docName by remember { mutableStateOf(initial.primaryDoctorName) }
  var docPhone by remember { mutableStateOf(initial.primaryDoctorPhone) }
  var iceName by remember { mutableStateOf(initial.emergencyContactName) }
  var icePhone by remember { mutableStateOf(initial.emergencyContactPhone) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Medical & Allergy Card") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = blood, onValueChange = { blood = it }, label = { Text("Blood Type") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("DOB") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = allergies, onValueChange = { allergies = it }, label = { Text("Allergies (Foods, Meds, Stings)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = reactionPlan, onValueChange = { reactionPlan = it }, label = { Text("Allergy Action Plan (e.g. EpiPen location)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = meds, onValueChange = { meds = it }, label = { Text("Daily / Emergency Medications") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = conditions, onValueChange = { conditions = it }, label = { Text("Medical Conditions (e.g. Asthma)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = docName, onValueChange = { docName = it }, label = { Text("Doctor / Pediatrician Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = docPhone, onValueChange = { docPhone = it }, label = { Text("Doctor Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = iceName, onValueChange = { iceName = it }, label = { Text("Emergency Contact Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = icePhone, onValueChange = { icePhone = it }, label = { Text("Emergency Contact Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      Button(
        enabled = name.isNotBlank(),
        onClick = {
          onSave(
            initial.copy(
              memberName = name.trim(),
              role = role.trim(),
              dateOfBirth = dob.trim(),
              bloodType = blood.trim(),
              allergies = allergies.trim(),
              allergyReactionPlan = reactionPlan.trim(),
              medications = meds.trim(),
              medicalConditions = conditions.trim(),
              primaryDoctorName = docName.trim(),
              primaryDoctorPhone = docPhone.trim(),
              emergencyContactName = iceName.trim(),
              emergencyContactPhone = icePhone.trim()
            )
          )
        }
      ) { Text("Save Card") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
  )
}
