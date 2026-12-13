package com.example.familyos.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.familyos.domain.NationalSafetyAndRightsCatalog
import com.example.familyos.model.CivicRightsScenarioGuide
import com.example.familyos.model.CivicRightsScenarioType
import com.example.familyos.model.EmergencyHotlineCategory
import com.example.familyos.model.EmergencyPosterType
import com.example.familyos.model.EmergencyReadinessSnapshot
import com.example.familyos.model.NationalEmergencyContact
import com.example.familyos.model.NationalSafetyAiUiState
import com.example.familyos.ui.components.AdaptiveFormDialog

/**
 * Zero-permission phone dialer handoff (`ACTION_DIAL`).
 * Pre-fills the emergency number in the native dialer without requiring `CALL_PHONE`.
 */
fun launchZeroPermissionDialer(context: Context, rawNumber: String, onError: (String) -> Unit) {
  val cleaned = rawNumber.trim().replace(Regex("[^0-9+*#-]"), "")
  if (cleaned.isBlank()) {
    onError("No valid phone number to dial.")
    return
  }
  runCatching {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
  }.onFailure {
    onError("Phone dialer is not available on this device.")
  }
}

/**
 * Zero-permission Contacts insert handoff (`ContactsContract.Intents.Insert.ACTION`).
 * Opens the native Contacts app pre-filled so the user can save an emergency number in 1 tap.
 */
fun launchSaveContactToPhone(
  context: Context,
  label: String,
  number: String,
  countryName: String,
  description: String,
  onError: (String) -> Unit
) {
  runCatching {
    val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
      type = ContactsContract.RawContacts.CONTENT_TYPE
      putExtra(ContactsContract.Intents.Insert.NAME, "ICE - $label ($countryName)")
      putExtra(ContactsContract.Intents.Insert.PHONE, number)
      putExtra(ContactsContract.Intents.Insert.PHONE_TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MAIN)
      putExtra(ContactsContract.Intents.Insert.NOTES, description)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
  }.onFailure {
    onError("Contacts app is not available on this device.")
  }
}

/**
 * Always-available compact Speed-Dial bar displayed near the top of the Safety & Readiness Hub.
 */
@Composable
fun EmergencySpeedDialStrip(
  countryName: String,
  contacts: List<NationalEmergencyContact>,
  onManageHotlines: () -> Unit,
  onPrintSpeedDial: () -> Unit,
  onStatusBanner: (String) -> Unit
) {
  val context = LocalContext.current
  val pinned = remember(contacts) {
    contacts.filter { it.isPinnedToSpeedDial }.ifEmpty { contacts.take(3) }.take(6)
  }

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.32f)),
    shape = RoundedCornerShape(22.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("emergency_speed_dial_strip")
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Box(
            modifier = Modifier
              .size(30.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.error),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Default.Call, contentDescription = null, tint = MaterialTheme.colorScheme.onError, modifier = Modifier.size(16.dp))
          }
          Column {
            Text(
              text = "Speed Dial • $countryName",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.ExtraBold
            )
            Text(
              text = "Tap to open dialer immediately",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          IconButton(
            onClick = onPrintSpeedDial,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("speed_dial_print_button")
          ) {
            Icon(Icons.Default.Print, contentDescription = "Print Speed Dial Poster", modifier = Modifier.size(20.dp))
          }
          FilledTonalButton(
            onClick = onManageHotlines,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("speed_dial_manage_button")
          ) {
            Text("Edit", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        pinned.forEach { contact ->
          Surface(
            onClick = { launchZeroPermissionDialer(context, contact.number, onStatusBanner) },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 1.dp,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("speed_dial_chip_${contact.id}")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Icon(
                Icons.Default.Call,
                contentDescription = "Dial ${contact.label}",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
              )
              Column {
                Text(
                  text = contact.number,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.error
                )
                Text(
                  text = contact.label.take(18),
                  style = MaterialTheme.typography.labelSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Tab: Global National Emergency Contacts, Country Switcher, AI Country Lookup,
 * Speed-Dial Pinning, Save-to-Phone-Contacts, and Personal Legal Contact.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmergencyNationalHotlinesTab(
  snapshot: EmergencyReadinessSnapshot,
  nationalAiState: NationalSafetyAiUiState,
  onSelectCountry: (String) -> Unit,
  onLookupCountryWithAi: (String) -> Unit,
  onToggleSpeedDialPin: (String) -> Unit,
  onSaveCustomContact: (NationalEmergencyContact) -> Unit,
  onRestoreContactDefault: (String) -> Unit = {},
  onResetCountryDefaults: () -> Unit = {},
  onDeleteContact: (String) -> Unit,
  onSavePersonalLegalContact: (name: String, phone: String) -> Unit,
  onClearAiState: () -> Unit,
  onOpenPosterStudio: (EmergencyPosterType, String?) -> Unit,
  onStatusBanner: (String) -> Unit
) {
  val context = LocalContext.current
  var customCountryInput by remember { mutableStateOf("") }
  var showAddContactDialog by remember { mutableStateOf(false) }
  var editingContact by remember { mutableStateOf<NationalEmergencyContact?>(null) }
  var showResetDefaultsConfirm by remember { mutableStateOf(false) }
  var legalName by remember(snapshot.personalLegalContactName) { mutableStateOf(snapshot.personalLegalContactName) }
  var legalPhone by remember(snapshot.personalLegalContactPhone) { mutableStateOf(snapshot.personalLegalContactPhone) }

  val contacts = remember(snapshot.nationalEmergencyContacts, snapshot.selectedCountryCode) {
    snapshot.nationalEmergencyContacts.ifEmpty {
      NationalSafetyAndRightsCatalog.contactsForCountry(snapshot.selectedCountryCode)
    }
  }
  val hasEditedBuiltInContacts = remember(contacts) {
    contacts.any { !it.isCustom && it.isUserEdited }
  }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // Editorial Hero Card
    Card(
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_civic_readiness_banner_1796929539468),
            contentDescription = "National emergency readiness illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                )
              )
          )
          Column(
            modifier = Modifier
              .align(Alignment.BottomStart)
              .padding(16.dp)
          ) {
            Text(
              text = "${snapshot.selectedCountryName} Emergency Directory",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White
            )
            Text(
              text = "Offline national numbers • Pin to Speed Dial • Save to Phone Contacts",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.9f)
            )
          }
        }

        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Text(
            text = "Select Country Preset (Works Offline)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            NationalSafetyAndRightsCatalog.presets.forEach { preset ->
              FilterChip(
                selected = snapshot.selectedCountryCode.equals(preset.code, ignoreCase = true),
                onClick = { onSelectCountry(preset.code) },
                leadingIcon = { Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("${preset.name} (${preset.primaryEmergencyNumber})") },
                modifier = Modifier.testTag("country_preset_${preset.code.lowercase()}")
              )
            }
          }

          // Optional AI lookup for any other country
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedTextField(
              value = customCountryInput,
              onValueChange = { customCountryInput = it },
              label = { Text("Another country? (e.g. Jamaica, Japan, Brazil)") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("ai_country_lookup_input")
            )
            val isLookingUp = nationalAiState is NationalSafetyAiUiState.LoadingCountry
            Button(
              enabled = !isLookingUp && customCountryInput.isNotBlank(),
              onClick = { onLookupCountryWithAi(customCountryInput) },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .height(54.dp)
                .testTag("ai_country_lookup_button")
            ) {
              if (isLookingUp) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
              } else {
                Icon(Icons.Default.AutoAwesome, contentDescription = "Look up with AI", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Lookup")
              }
            }
          }

          if (nationalAiState is NationalSafetyAiUiState.Error) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = nationalAiState.message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
              )
              OutlinedButton(onClick = onClearAiState) { Text("Dismiss") }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            FilledTonalButton(
              onClick = { showAddContactDialog = true },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("add_custom_national_contact_button")
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Add Custom")
            }
            Button(
              onClick = { onOpenPosterStudio(EmergencyPosterType.NATIONAL_SPEED_DIAL_POSTER, null) },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("print_national_speed_dial_poster_button")
            ) {
              Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Print Poster")
            }
          }

          if (hasEditedBuiltInContacts) {
            OutlinedButton(
              onClick = { showResetDefaultsConfirm = true },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("reset_country_defaults_button")
            ) {
              Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Reset ${snapshot.selectedCountryName} Numbers to Defaults")
            }
          }
        }
      }
    }

    // Contacts List
    contacts.sortedByDescending { it.isPinnedToSpeedDial }.forEach { contact ->
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
          containerColor = if (contact.isPinnedToSpeedDial) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
          } else {
            MaterialTheme.colorScheme.surfaceContainerLow
          }
        ),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = "${contact.category.shortLabel} • ${contact.availabilityNote}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f, fill = false)
                )
                if (!contact.isCustom && contact.isUserEdited) {
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                  ) {
                    Text(
                      text = "Edited",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onTertiaryContainer,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                }
              }
              Text(
                text = contact.label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = contact.number,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.error
              )
            }
            Row {
              IconButton(
                onClick = { editingContact = contact },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("edit_contact_${contact.id}")
              ) {
                Icon(
                  imageVector = Icons.Default.Edit,
                  contentDescription = "Edit ${contact.label} number",
                  tint = MaterialTheme.colorScheme.primary
                )
              }
              IconButton(
                onClick = { onToggleSpeedDialPin(contact.id) },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("pin_speed_dial_${contact.id}")
              ) {
                Icon(
                  imageVector = if (contact.isPinnedToSpeedDial) Icons.Default.Star else Icons.Default.StarOutline,
                  contentDescription = if (contact.isPinnedToSpeedDial) "Unpin from Speed Dial" else "Pin to Speed Dial",
                  tint = if (contact.isPinnedToSpeedDial) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              if (contact.isCustom) {
                IconButton(
                  onClick = { onDeleteContact(contact.id) },
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Icon(Icons.Default.Delete, contentDescription = "Delete custom contact", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }

          if (contact.description.isNotBlank()) {
            Text(
              text = contact.description,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Button(
              onClick = { launchZeroPermissionDialer(context, contact.number, onStatusBanner) },
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("dial_contact_${contact.id}")
            ) {
              Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Dial Now")
            }
            OutlinedButton(
              onClick = {
                launchSaveContactToPhone(
                  context = context,
                  label = contact.label,
                  number = contact.number,
                  countryName = snapshot.selectedCountryName,
                  description = contact.description,
                  onError = onStatusBanner
                )
              },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("save_to_contacts_${contact.id}")
            ) {
              Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Save Contact")
            }
          }
        }
      }
    }

    // Personal Attorney / Legal Contact Block (prints onto Wallet Card & Speed-Dial Poster)
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "Personal Attorney / Legal Aid Contact (Optional)",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = "Printed automatically on your Know-Your-Rights Wallet Card and Speed-Dial Fridge Poster.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
          value = legalName,
          onValueChange = { legalName = it },
          label = { Text("Attorney or Legal Aid Name") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = legalPhone,
          onValueChange = { legalPhone = it },
          label = { Text("Direct Phone Number") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          FilledTonalButton(
            onClick = { onSavePersonalLegalContact(legalName, legalPhone) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("save_personal_legal_contact_button")
          ) {
            Text("Save Legal Contact")
          }
          if (legalPhone.isNotBlank()) {
            OutlinedButton(
              onClick = { launchZeroPermissionDialer(context, legalPhone, onStatusBanner) },
              shape = RoundedCornerShape(14.dp)
            ) {
              Icon(Icons.Default.Call, contentDescription = "Call Attorney", modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Call")
            }
          }
        }
      }
    }
  }

  if (showAddContactDialog) {
    NationalContactEditorDialog(
      initial = null,
      countryCode = snapshot.selectedCountryCode,
      onDismiss = { showAddContactDialog = false },
      onSave = { contact ->
        onSaveCustomContact(contact)
        showAddContactDialog = false
      }
    )
  }

  editingContact?.let { target ->
    NationalContactEditorDialog(
      initial = target,
      countryCode = snapshot.selectedCountryCode,
      onDismiss = { editingContact = null },
      onSave = { updated ->
        onSaveCustomContact(updated)
        editingContact = null
      },
      onRestoreDefault = if (!target.isCustom && target.isUserEdited) {
        {
          onRestoreContactDefault(target.id)
          editingContact = null
        }
      } else null
    )
  }

  if (showResetDefaultsConfirm) {
    AlertDialog(
      onDismissRequest = { showResetDefaultsConfirm = false },
      title = { Text("Reset ${snapshot.selectedCountryName} Defaults?") },
      text = {
        Text(
          "This restores all built-in national emergency numbers for ${snapshot.selectedCountryName} to their official defaults. Any custom contacts you added will be kept."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onResetCountryDefaults()
            showResetDefaultsConfirm = false
          },
          modifier = Modifier.testTag("confirm_reset_country_defaults")
        ) {
          Text("Reset Defaults")
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetDefaultsConfirm = false }) {
          Text("Cancel")
        }
      }
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NationalContactEditorDialog(
  initial: NationalEmergencyContact?,
  countryCode: String,
  onDismiss: () -> Unit,
  onSave: (NationalEmergencyContact) -> Unit,
  onRestoreDefault: (() -> Unit)? = null
) {
  val isEditing = initial != null
  var label by remember(initial?.id) { mutableStateOf(initial?.label.orEmpty()) }
  var number by remember(initial?.id) { mutableStateOf(initial?.number.orEmpty()) }
  var availabilityNote by remember(initial?.id) { mutableStateOf(initial?.availabilityNote ?: "Custom Contact") }
  var description by remember(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
  var category by remember(initial?.id) { mutableStateOf(initial?.category ?: EmergencyHotlineCategory.CUSTOM) }
  var pinToSpeedDial by remember(initial?.id) { mutableStateOf(initial?.isPinnedToSpeedDial ?: true) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (isEditing) "Edit Emergency Number" else "Add Emergency or Civic Contact",
    subtitle = if (isEditing) {
      "Update the phone number or details if this service changed. Edits stay saved for this country."
    } else {
      "Save a local police desk, utility emergency line, embassy, or family attorney."
    },
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = if (isEditing) "Save Changes" else "Save Contact",
        onCancel = onDismiss,
        onConfirm = {
          onSave(
            (initial ?: NationalEmergencyContact(countryCode = countryCode, isCustom = true)).copy(
              countryCode = countryCode,
              label = label.trim(),
              number = number.trim(),
              category = category,
              description = description.trim().ifBlank { initial?.description ?: "Custom household emergency contact" },
              availabilityNote = availabilityNote.trim().ifBlank { initial?.availabilityNote ?: "Custom Contact" },
              isPinnedToSpeedDial = pinToSpeedDial
            )
          )
        },
        confirmEnabled = label.isNotBlank() && number.isNotBlank(),
        confirmTestTag = "confirm_save_custom_national_contact"
      )
    }
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      OutlinedTextField(
        value = label,
        onValueChange = { label = it },
        label = { Text("Service or Contact Name") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("national_contact_label_input")
      )
      OutlinedTextField(
        value = number,
        onValueChange = { number = it },
        label = { Text("Phone Number") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("national_contact_number_input")
      )
      OutlinedTextField(
        value = availabilityNote,
        onValueChange = { availabilityNote = it },
        label = { Text("Availability / Label (e.g. 24/7 National Service)") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
      )
      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text("When to call (optional)") },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
      )
      Text("Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EmergencyHotlineCategory.entries.forEach { cat ->
          FilterChip(
            selected = category == cat,
            onClick = { category = cat },
            label = { Text(cat.shortLabel) }
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("Pin to top Speed Dial bar", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Switch(checked = pinToSpeedDial, onCheckedChange = { pinToSpeedDial = it })
      }
      if (onRestoreDefault != null) {
        OutlinedButton(
          onClick = onRestoreDefault,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("restore_single_national_contact_default")
        ) {
          Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Restore Official Default Number")
        }
      }
    }
  }
}

/**
 * Tab: Know Your Rights Civic Protection Hub — All 6 Real-Life Scenarios with
 * Calm Spoken Scripts ("What to Say"), Protective Actions ("What to Do"),
 * Safety Boundaries ("What to Avoid"), Documentation Checklist, TTS Read-Aloud,
 * Copy, AI Country Tailoring, and Printable Wallet Cards & Reference Sheets.
 */
@Composable
fun EmergencyKnowYourRightsTab(
  snapshot: EmergencyReadinessSnapshot,
  nationalAiState: NationalSafetyAiUiState,
  onTailorGuideWithAi: (CivicRightsScenarioType) -> Unit,
  onSavePersonalNote: (CivicRightsScenarioType, String) -> Unit,
  onSpeakScript: (String) -> Unit,
  onClearAiState: () -> Unit,
  onOpenPosterStudio: (EmergencyPosterType, String?) -> Unit,
  onStatusBanner: (String) -> Unit
) {
  val clipboard = LocalClipboardManager.current
  val guides = remember(snapshot.civicRightsGuides, snapshot.selectedCountryCode, snapshot.selectedCountryName) {
    val existing = snapshot.civicRightsGuides
    if (existing.size >= CivicRightsScenarioType.entries.size) existing
    else NationalSafetyAndRightsCatalog.rightsGuidesForCountry(snapshot.selectedCountryCode, snapshot.selectedCountryName)
  }

  var selectedScenarioType by remember { mutableStateOf(CivicRightsScenarioType.TRAFFIC_STOP) }
  val activeGuide = guides.firstOrNull { it.scenarioType == selectedScenarioType } ?: guides.first()
  var personalNoteDraft by remember(activeGuide.id, activeGuide.personalAttorneyNote) {
    mutableStateOf(activeGuide.personalAttorneyNote)
  }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // Calm Civic Protection Banner + Print Actions
    Card(
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Default.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Know Your Rights • ${snapshot.selectedCountryName}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold
            )
            Text(
              text = "Calm words, safe actions & printable pocket protection",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = { onOpenPosterStudio(EmergencyPosterType.RIGHTS_WALLET_POCKET_CARD, activeGuide.scenarioType.name) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("print_rights_wallet_card_button")
          ) {
            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Wallet Card")
          }
          FilledTonalButton(
            onClick = { onOpenPosterStudio(EmergencyPosterType.RIGHTS_SCENARIO_SHEET, activeGuide.scenarioType.name) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("print_rights_scenario_sheet_button")
          ) {
            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Print Guide")
          }
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
          ) {
            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text(
              text = NationalSafetyAndRightsCatalog.EDUCATIONAL_DISCLAIMER,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
    }

    // 6-Scenario Selector Strip
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      CivicRightsScenarioType.entries.forEach { scType ->
        FilterChip(
          selected = selectedScenarioType == scType,
          onClick = { selectedScenarioType = scType },
          leadingIcon = { Icon(scenarioIconFor(scType), contentDescription = null, modifier = Modifier.size(16.dp)) },
          label = { Text(scType.shortTitle, fontWeight = FontWeight.SemiBold) },
          modifier = Modifier.testTag("rights_scenario_chip_${scType.name.lowercase()}")
        )
      }
    }

    // Active Scenario Overview + AI Country Tailoring
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = activeGuide.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f)
          )
          if (activeGuide.isAiTailored) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
              Text(
                text = "AI Tailored",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
              )
            }
          }
        }
        Text(
          text = activeGuide.summary,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        val isTailoringThis = nationalAiState is NationalSafetyAiUiState.LoadingRights &&
          nationalAiState.scenarioType == activeGuide.scenarioType
        FilledTonalButton(
          enabled = !isTailoringThis,
          onClick = { onTailorGuideWithAi(activeGuide.scenarioType) },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("tailor_rights_ai_button")
        ) {
          if (isTailoringThis) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text("Tailoring ${activeGuide.scenarioType.shortTitle} for ${snapshot.selectedCountryName}...")
          } else {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Tailor Deeper Law Context for ${snapshot.selectedCountryName} (AI)")
          }
        }

        if (nationalAiState is NationalSafetyAiUiState.Error) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = nationalAiState.message,
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = onClearAiState) { Text("Dismiss") }
          }
        }
      }
    }

    // 1. Calm Spoken Scripts ("What to Say")
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "1. What to Say Calmly (Read Verbatim)",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.primary
        )
        activeGuide.calmSpokenScripts.forEachIndexed { idx, script ->
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Text(
                text = script,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                  onClick = {
                    clipboard.setText(AnnotatedString(script))
                    onStatusBanner("Copied calm script to clipboard.")
                  },
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("copy_script_$idx")
                ) {
                  Icon(Icons.Default.ContentCopy, contentDescription = "Copy script", modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Copy", style = MaterialTheme.typography.labelMedium)
                }
                FilledTonalButton(
                  onClick = { onSpeakScript(script) },
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.testTag("speak_script_$idx")
                ) {
                  Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Play calm voice", modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Hear Calmly", style = MaterialTheme.typography.labelMedium)
                }
              }
            }
          }
        }
      }
    }

    // 2. Protective Actions ("What to Do")
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "2. Protective Actions (What to Do)",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.secondary
        )
        activeGuide.protectiveActions.forEach { action ->
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Icon(
              Icons.Default.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
            )
            Text(text = action, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    }

    // 3. Safety Boundaries ("What to Avoid")
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.32f)),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "3. Safety Boundaries (What to Avoid)",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.error
        )
        activeGuide.avoidActions.forEach { avoid ->
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Icon(
              Icons.Default.Warning,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
            )
            Text(text = avoid, style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    }

    // 4. Documentation Checklist, Legal Aid & Personal Note
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "4. Record, Document & Legal Aid",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.ExtraBold
        )
        activeGuide.documentationChecklist.forEach { doc ->
          Text(text = "☐  $doc", style = MaterialTheme.typography.bodyMedium)
        }
        HorizontalDivider()
        Text(
          text = "National Legal Aid: ${activeGuide.legalAidResource}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold
        )
        OutlinedTextField(
          value = personalNoteDraft,
          onValueChange = { personalNoteDraft = it },
          label = { Text("Personal Household Note (prints on this sheet)") },
          placeholder = { Text("e.g. Local tenant hotline, family lawyer extension, dashcam location") },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          FilledTonalButton(
            onClick = { onSavePersonalNote(activeGuide.scenarioType, personalNoteDraft) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f)
          ) {
            Text("Save Note")
          }
          Button(
            onClick = { onOpenPosterStudio(EmergencyPosterType.RIGHTS_SCENARIO_SHEET, activeGuide.scenarioType.name) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f)
          ) {
            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Print Sheet")
          }
        }
      }
    }
  }
}

private fun scenarioIconFor(type: CivicRightsScenarioType): ImageVector = when (type) {
  CivicRightsScenarioType.TRAFFIC_STOP -> Icons.Default.DirectionsCar
  CivicRightsScenarioType.HOME_DOORSTEP -> Icons.Default.Home
  CivicRightsScenarioType.PUBLIC_STOP_ID -> Icons.Default.Badge
  CivicRightsScenarioType.WORKPLACE_HOUSING -> Icons.Default.Work
  CivicRightsScenarioType.MEDICAL_CONSUMER -> Icons.Default.MedicalServices
  CivicRightsScenarioType.YOUTH_SCHOOL_DIGITAL -> Icons.Default.School
}
