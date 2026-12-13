package com.example.familyos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.HealthMedicineCatalogAndEngine
import com.example.familyos.model.CabinetExpiryStatus
import com.example.familyos.model.DEFAULT_HEALTH_DISCLAIMER
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HealthAiUiState
import com.example.familyos.model.MedicineCabinetCategory
import com.example.familyos.model.MedicineCabinetItem

// -----------------------------------------------------------------------------
// 1. Family Medicine Cabinet & Natural Remedy Inventory Section
// -----------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicineCabinetSection(
  items: List<MedicineCabinetItem>,
  recordedAllergies: List<String>,
  onAddItem: () -> Unit,
  onEditItem: (MedicineCabinetItem) -> Unit,
  onDeleteItem: (String) -> Unit,
  onAdjustQty: (String, Int) -> Unit,
  onPushRefillToShopping: (MedicineCabinetItem) -> Unit,
  onOpenShoppingList: () -> Unit
) {
  var selectedCategory by remember { mutableStateOf<MedicineCabinetCategory?>(null) }
  var alertsOnly by remember { mutableStateOf(false) }

  val lowOrOutCount = remember(items) { items.count { it.isOutOfStock || it.isLowStock } }
  val expiryAlertCount = remember(items) {
    items.count {
      val st = it.expiryStatus()
      st == CabinetExpiryStatus.EXPIRED || st == CabinetExpiryStatus.EXPIRING_SOON
    }
  }

  val filtered = remember(items, selectedCategory, alertsOnly) {
    items.filter { item ->
      val catOk = selectedCategory == null || item.category == selectedCategory
      val alertOk = !alertsOnly || item.isOutOfStock || item.isLowStock ||
        item.expiryStatus() == CabinetExpiryStatus.EXPIRED ||
        item.expiryStatus() == CabinetExpiryStatus.EXPIRING_SOON
      catOk && alertOk
    }
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Family Medicine Cabinet",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
        )
        Text(
          text = "${items.size} items • $lowOrOutCount low/out • $expiryAlertCount expiry alert(s)",
          style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        )
      }
      Button(
        onClick = onAddItem,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("btn_add_cabinet_item")
      ) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Add Item")
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      FilterChip(
        selected = selectedCategory == null && !alertsOnly,
        onClick = {
          selectedCategory = null
          alertsOnly = false
        },
        label = { Text("All (${items.size})") }
      )
      FilterChip(
        selected = alertsOnly,
        onClick = { alertsOnly = !alertsOnly },
        label = { Text("Alerts (${lowOrOutCount + expiryAlertCount})") }
      )
      MedicineCabinetCategory.entries.forEach { cat ->
        val count = items.count { it.category == cat }
        FilterChip(
          selected = selectedCategory == cat,
          onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
          label = { Text("${cat.shortLabel} ($count)") }
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.End
    ) {
      TextButton(
        onClick = onOpenShoppingList,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("btn_open_shopping_from_cabinet")
      ) {
        Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Open Shopping List")
      }
    }

    if (filtered.isEmpty()) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            Icons.Default.Inventory2,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp)
          )
          Text(
            text = "No Matching Cabinet Items",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
          )
          Text(
            text = "Keep track of pain relievers, bandages, vitamins, and herbal teas so remedy suggestions match what you own.",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
          )
        }
      }
    } else {
      filtered.forEach { item ->
        val expStatus = item.expiryStatus()
        val allergyHit = remember(item, recordedAllergies) {
          HealthMedicineCatalogAndEngine.findAllergyOverlap(
            "${item.name} ${item.activeIngredientOrHerb}",
            recordedAllergies
          )
        }

        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("cabinet_item_card_${item.id}"),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(
            width = if (expStatus == CabinetExpiryStatus.EXPIRED || allergyHit != null) 1.5.dp else 1.dp,
            color = when {
              expStatus == CabinetExpiryStatus.EXPIRED || allergyHit != null -> MaterialTheme.colorScheme.error
              item.isOutOfStock || item.isLowStock -> Color(0xFFD97706)
              else -> MaterialTheme.colorScheme.outlineVariant
            }
          )
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Top
            ) {
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
              ) {
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                      text = item.category.shortLabel,
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                      ),
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                  if (item.isAlternativeRemedy) {
                    Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFD1FAE5)) {
                      Text(
                        text = "Natural / Alt",
                        style = MaterialTheme.typography.labelSmall.copy(
                          color = Color(0xFF065F46),
                          fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                      )
                    }
                  }
                  val expColor = when (expStatus) {
                    CabinetExpiryStatus.EXPIRED -> MaterialTheme.colorScheme.errorContainer
                    CabinetExpiryStatus.EXPIRING_SOON -> Color(0xFFFEF3C7)
                    CabinetExpiryStatus.GOOD -> Color(0xFFDCFCE7)
                    CabinetExpiryStatus.NO_DATE -> MaterialTheme.colorScheme.surfaceVariant
                  }
                  Surface(shape = RoundedCornerShape(6.dp), color = expColor) {
                    Text(
                      text = if (item.expiryDateIso.isNotBlank()) "${expStatus.label} (${item.expiryDateIso})" else expStatus.label,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                  }
                }
                Text(
                  text = item.name,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
                val meta = buildList {
                  if (item.activeIngredientOrHerb.isNotBlank()) add(item.activeIngredientOrHerb)
                  if (item.storageLocation.isNotBlank()) add("Stored: ${item.storageLocation}")
                  if (item.assignedMemberName.isNotBlank()) add("For: ${item.assignedMemberName}")
                }.joinToString(" • ")
                if (meta.isNotBlank()) {
                  Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                }
              }

              Row {
                IconButton(
                  onClick = { onEditItem(item) },
                  modifier = Modifier.testTag("btn_edit_cabinet_${item.id}")
                ) {
                  Icon(Icons.Default.Edit, contentDescription = "Edit cabinet item")
                }
                IconButton(
                  onClick = { onDeleteItem(item.id) },
                  modifier = Modifier.testTag("btn_delete_cabinet_${item.id}")
                ) {
                  Icon(Icons.Default.Delete, contentDescription = "Delete cabinet item", tint = MaterialTheme.colorScheme.error)
                }
              }
            }

            if (allergyHit != null) {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                  Text(
                    text = "Allergy Caution: May conflict with recorded allergy '$allergyHit'.",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = MaterialTheme.colorScheme.onErrorContainer,
                      fontWeight = FontWeight.Bold
                    )
                  )
                }
              }
            }

            if (item.ageAndSafetyNotes.isNotBlank()) {
              Text(
                text = "Safety Note: ${item.ageAndSafetyNotes}",
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                OutlinedButton(
                  onClick = { onAdjustQty(item.id, -1) },
                  contentPadding = PaddingValues(0.dp),
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("btn_dec_cabinet_${item.id}")
                ) {
                  Icon(Icons.Default.Remove, contentDescription = "Decrease quantity")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = "${item.quantityOnHand} ${item.unitLabel}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                  )
                  val stockLabel = when {
                    item.isOutOfStock -> "OUT OF STOCK"
                    item.isLowStock -> "LOW (min ${item.lowStockThreshold})"
                    else -> "In Stock"
                  }
                  Text(
                    text = stockLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = if (item.isOutOfStock || item.isLowStock) MaterialTheme.colorScheme.error else Color(0xFF047857),
                      fontWeight = FontWeight.Bold
                    )
                  )
                }
                OutlinedButton(
                  onClick = { onAdjustQty(item.id, +1) },
                  contentPadding = PaddingValues(0.dp),
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("btn_inc_cabinet_${item.id}")
                ) {
                  Icon(Icons.Default.Add, contentDescription = "Increase quantity")
                }
              }

              OutlinedButton(
                onClick = { onPushRefillToShopping(item) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("btn_refill_shopping_${item.id}")
              ) {
                Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Refill")
              }
            }
          }
        }
      }
    }
  }
}

// -----------------------------------------------------------------------------
// 2. Common Ailments & AI Wellness Advisor Section
// -----------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommonAilmentsAdvisorSection(
  symptomQuery: String,
  onSymptomQueryChange: (String) -> Unit,
  selectedMember: FamilyMember?,
  recordedAllergies: List<String>,
  cabinetItems: List<MedicineCabinetItem>,
  aiState: HealthAiUiState,
  onAskAi: () -> Unit,
  onResetAi: () -> Unit,
  onPushRemedyToShopping: (String) -> Unit
) {
  var librarySearch by remember { mutableStateOf("") }
  var expandedGuideId by remember { mutableStateOf<String?>(HealthMedicineCatalogAndEngine.commonAilmentGuides.firstOrNull()?.id) }

  val filteredGuides = remember(librarySearch) {
    val q = librarySearch.trim().lowercase()
    if (q.isBlank()) HealthMedicineCatalogAndEngine.commonAilmentGuides
    else HealthMedicineCatalogAndEngine.commonAilmentGuides.filter { g ->
      g.title.lowercase().contains(q) ||
        g.category.lowercase().contains(q) ||
        g.keywords.any { it.lowercase().contains(q) }
    }
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Non-diagnostic medical safety banner
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp),
      color = Color(0xFFFEF3C7),
      border = BorderStroke(1.dp, Color(0xFFD97706))
    ) {
      Row(
        modifier = Modifier.padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
      ) {
        Icon(
          Icons.Default.Warning,
          contentDescription = null,
          tint = Color(0xFFB45309),
          modifier = Modifier.size(20.dp)
        )
        Text(
          text = DEFAULT_HEALTH_DISCLAIMER,
          style = MaterialTheme.typography.labelSmall.copy(
            color = Color(0xFF78350F),
            fontWeight = FontWeight.Medium
          )
        )
      }
    }

    // Active member recorded allergies banner
    if (recordedAllergies.isNotEmpty()) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "Active Allergy Guard (${selectedMember?.name ?: "Household"})",
            style = MaterialTheme.typography.labelMedium.copy(
              color = MaterialTheme.colorScheme.onErrorContainer,
              fontWeight = FontWeight.ExtraBold
            )
          )
          Text(
            text = "Cross-checked automatically: ${recordedAllergies.joinToString(", ")}",
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onErrorContainer)
          )
        }
      }
    }

    // AI Wellness & Remedy Suggestions Card (Firebase AI Logic)
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "AI Family Wellness & Remedy Suggestions",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = "Matches your Medicine Cabinet & recorded allergies for ${selectedMember?.name ?: "the household"}.",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        }

        OutlinedTextField(
          value = symptomQuery,
          onValueChange = onSymptomQueryChange,
          label = { Text("Describe the regular health issue or symptoms") },
          placeholder = { Text("e.g., Mild sore throat and stuffy nose since last night") },
          minLines = 2,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("input_ai_wellness_query")
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          listOf("Tension headache", "Sore throat", "Stuffy nose & cold", "Mild upset stomach", "Seasonal sneezing", "Sore lower back").forEach { quick ->
            FilterChip(
              selected = symptomQuery.equals(quick, ignoreCase = true),
              onClick = { onSymptomQueryChange(quick) },
              label = { Text(quick) }
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = onAskAi,
            enabled = symptomQuery.isNotBlank() && aiState !is HealthAiUiState.Loading,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("btn_ask_wellness_ai")
          ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (aiState is HealthAiUiState.Loading) "Checking Cabinet & Remedies..." else "Get Wellness Suggestions")
          }
          if (aiState !is HealthAiUiState.Idle) {
            OutlinedButton(
              onClick = onResetAi,
              modifier = Modifier.heightIn(min = 48.dp)
            ) {
              Text("Clear")
            }
          }
        }

        when (aiState) {
          HealthAiUiState.Idle -> Unit
          HealthAiUiState.Loading -> {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
              Text(
                text = "Reviewing gentle natural remedies, OTC categories, cabinet stock, and red flags...",
                style = MaterialTheme.typography.bodySmall
              )
            }
          }
          is HealthAiUiState.Error -> {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.errorContainer
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = aiState.message,
                  style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onErrorContainer)
                )
                Text(
                  text = "You can also browse the Built-In Common Ailments Guide right below anytime (works 100% offline).",
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onErrorContainer)
                )
              }
            }
          }
          is HealthAiUiState.Success -> {
            val advice = aiState.advice
            HorizontalDivider()
            Text(
              text = "${advice.symptomSummary} • ${advice.memberContextLabel}",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            )

            if (advice.matchingCabinetItems.isNotEmpty()) {
              AdviceBulletBlock(
                title = "Matched in Your Family Medicine Cabinet",
                items = advice.matchingCabinetItems,
                containerColor = Color(0xFFDCFCE7),
                titleColor = Color(0xFF166534)
              )
            }
            if (advice.gentleHomeAndAlternativeRemedies.isNotEmpty()) {
              AdviceBulletBlock(
                title = "Gentle Home & Alternative Remedies",
                items = advice.gentleHomeAndAlternativeRemedies,
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                titleColor = MaterialTheme.colorScheme.onSecondaryContainer
              )
            }
            if (advice.generalOtcOptionsToDiscuss.isNotEmpty()) {
              AdviceBulletBlock(
                title = "OTC Options to Confirm with a Pharmacist",
                items = advice.generalOtcOptionsToDiscuss,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                titleColor = MaterialTheme.colorScheme.onPrimaryContainer
              )
            }
            if (advice.allergyAndSafetyCautions.isNotEmpty()) {
              AdviceBulletBlock(
                title = "Allergy & Safety Cautions",
                items = advice.allergyAndSafetyCautions,
                containerColor = Color(0xFFFEF3C7),
                titleColor = Color(0xFF92400E)
              )
            }
            if (advice.seekImmediateCareSigns.isNotEmpty()) {
              AdviceBulletBlock(
                title = "Seek Prompt Medical / Emergency Care If:",
                items = advice.seekImmediateCareSigns,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                titleColor = MaterialTheme.colorScheme.onErrorContainer
              )
            }
          }
        }
      }
    }

    // Built-In Offline Common Ailments & Remedies Library
    Text(
      text = "Built-In Everyday Ailments & Remedies Guide",
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
    )
    OutlinedTextField(
      value = librarySearch,
      onValueChange = { librarySearch = it },
      leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
      placeholder = { Text("Search headaches, cold, cough, fever, stomach, allergy...") },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("input_ailment_library_search")
    )

    filteredGuides.forEach { guide ->
      val expanded = expandedGuideId == guide.id
      val matchedCabinet = remember(guide, cabinetItems) {
        HealthMedicineCatalogAndEngine.findMatchingCabinetItems(guide, cabinetItems)
      }
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { expandedGuideId = if (expanded) null else guide.id }
          .testTag("ailment_guide_card_${guide.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
              Text(
                text = guide.category.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold
                )
              )
              Text(
                text = guide.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
              )
            }
            Icon(
              imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
              contentDescription = if (expanded) "Collapse" else "Expand"
            )
          }

          // Live Cabinet Matches Pill Row
          if (matchedCabinet.isNotEmpty()) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              matchedCabinet.forEach { cab ->
                val exp = cab.expiryStatus()
                val allergyHit = HealthMedicineCatalogAndEngine.findAllergyOverlap(
                  "${cab.name} ${cab.activeIngredientOrHerb}",
                  recordedAllergies
                )
                val badgeBg = when {
                  exp == CabinetExpiryStatus.EXPIRED || allergyHit != null -> MaterialTheme.colorScheme.errorContainer
                  cab.isOutOfStock || cab.isLowStock -> Color(0xFFFEF3C7)
                  else -> Color(0xFFDCFCE7)
                }
                val badgeText = when {
                  allergyHit != null -> "⚠ ${cab.name.take(20)} (Allergy!)"
                  exp == CabinetExpiryStatus.EXPIRED -> "⚠ ${cab.name.take(20)} (Expired)"
                  cab.isOutOfStock -> "${cab.name.take(20)} (Out)"
                  else -> "✓ In Cabinet: ${cab.name.take(24)} (${cab.quantityOnHand})"
                }
                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                  Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                  )
                }
              }
            }
          }

          if (expanded) {
            HorizontalDivider()
            AdviceBulletBlock(
              title = "Alternative & Natural Remedies",
              items = guide.alternativeRemedies,
              containerColor = Color(0xFFECFDF5),
              titleColor = Color(0xFF065F46)
            )
            AdviceBulletBlock(
              title = "Over-the-Counter Options (Confirm Dosing)",
              items = guide.otcOptions,
              containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
              titleColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
            AdviceBulletBlock(
              title = "Home Comfort Care",
              items = guide.homeComfortCare,
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              titleColor = MaterialTheme.colorScheme.onSurface
            )
            AdviceBulletBlock(
              title = "When to Seek Medical Care (Red Flags)",
              items = guide.redFlagWarnings,
              containerColor = MaterialTheme.colorScheme.errorContainer,
              titleColor = MaterialTheme.colorScheme.onErrorContainer
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedButton(
                onClick = {
                  onSymptomQueryChange(guide.title)
                },
                modifier = Modifier.heightIn(min = 48.dp)
              ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Personalize with AI")
              }
              OutlinedButton(
                onClick = { onPushRemedyToShopping("${guide.title} relief essentials") },
                modifier = Modifier.heightIn(min = 48.dp)
              ) {
                Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add to Shopping")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AdviceBulletBlock(
  title: String,
  items: List<String>,
  containerColor: Color,
  titleColor: Color
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    color = containerColor
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(
          color = titleColor,
          fontWeight = FontWeight.ExtraBold
        )
      )
      items.forEach { bullet ->
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.Top
        ) {
          Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = titleColor.copy(alpha = 0.75f),
            modifier = Modifier
              .padding(top = 2.dp)
              .size(14.dp)
          )
          Text(
            text = bullet,
            style = MaterialTheme.typography.bodySmall.copy(color = titleColor)
          )
        }
      }
    }
  }
}

// -----------------------------------------------------------------------------
// 3. Medicine Cabinet Editor Modal on SafeAreaDialogHost
// -----------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicineCabinetEditorDialog(
  initial: MedicineCabinetItem?,
  members: List<FamilyMember>,
  onSave: (MedicineCabinetItem) -> Unit,
  onDismiss: () -> Unit
) {
  var name by remember { mutableStateOf(initial?.name.orEmpty()) }
  var ingredient by remember { mutableStateOf(initial?.activeIngredientOrHerb.orEmpty()) }
  var category by remember { mutableStateOf(initial?.category ?: MedicineCabinetCategory.PAIN_FEVER) }
  var isAlternative by remember { mutableStateOf(initial?.isAlternativeRemedy ?: false) }
  var quantityText by remember { mutableStateOf((initial?.quantityOnHand ?: 10).toString()) }
  var unitLabel by remember { mutableStateOf(initial?.unitLabel ?: "tablets") }
  var lowThresholdText by remember { mutableStateOf((initial?.lowStockThreshold ?: 4).toString()) }
  var expiryIso by remember { mutableStateOf(initial?.expiryDateIso.orEmpty()) }
  var storageLocation by remember { mutableStateOf(initial?.storageLocation ?: "Main Medicine Cabinet") }
  var assignedMemberName by remember { mutableStateOf(initial?.assignedMemberName.orEmpty()) }
  var safetyNotes by remember { mutableStateOf(initial?.ageAndSafetyNotes.orEmpty()) }

  SafeAreaDialogHost(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 560.dp)
        .padding(14.dp),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = if (initial == null) "Add Cabinet Item" else "Edit Cabinet Item",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
          )
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        }
        HorizontalDivider()

        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Item Name *") },
            placeholder = { Text("e.g., Acetaminophen 500mg, Ginger Tea, Saline Spray") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_cabinet_item_name")
          )
          OutlinedTextField(
            value = ingredient,
            onValueChange = { ingredient = it },
            label = { Text("Active Ingredient or Herb") },
            placeholder = { Text("e.g., Acetaminophen, Chamomile, Menthol") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )

          Text("Category", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            MedicineCabinetCategory.entries.forEach { cat ->
              FilterChip(
                selected = category == cat,
                onClick = {
                  category = cat
                  if (cat == MedicineCabinetCategory.HERBAL_ALTERNATIVE) isAlternative = true
                },
                label = { Text(cat.shortLabel) }
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text("Herbal / Natural Alternative Remedy", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = isAlternative, onCheckedChange = { isAlternative = it })
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedTextField(
              value = quantityText,
              onValueChange = { quantityText = it.filter { ch -> ch.isDigit() } },
              label = { Text("Qty On Hand") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
              value = unitLabel,
              onValueChange = { unitLabel = it },
              label = { Text("Unit") },
              placeholder = { Text("tablets / bottle") },
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
              value = lowThresholdText,
              onValueChange = { lowThresholdText = it.filter { ch -> ch.isDigit() } },
              label = { Text("Low Alert") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
          }

          OutlinedTextField(
            value = expiryIso,
            onValueChange = { expiryIso = it },
            label = { Text("Expiry Date (YYYY-MM-DD, optional)") },
            placeholder = { Text("2027-06-30") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )

          OutlinedTextField(
            value = storageLocation,
            onValueChange = { storageLocation = it },
            label = { Text("Storage Location") },
            placeholder = { Text("Main Medicine Cabinet, Kitchen Pantry") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )

          if (members.isNotEmpty()) {
            Text("Assigned Member (or Shared Family Stock)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              FilterChip(
                selected = assignedMemberName.isBlank(),
                onClick = { assignedMemberName = "" },
                label = { Text("Shared Family") }
              )
              members.forEach { m ->
                FilterChip(
                  selected = assignedMemberName == m.name,
                  onClick = { assignedMemberName = m.name },
                  label = { Text(m.name) }
                )
              }
            }
          }

          OutlinedTextField(
            value = safetyNotes,
            onValueChange = { safetyNotes = it },
            label = { Text("Age & Safety Notes") },
            placeholder = { Text("e.g., Keep out of reach of children; take with food") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
          )
        }

        HorizontalDivider()
        FlowRow(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Cancel")
          }
          Button(
            onClick = {
              onSave(
                (initial ?: MedicineCabinetItem()).copy(
                  name = name,
                  activeIngredientOrHerb = ingredient,
                  category = category,
                  isAlternativeRemedy = isAlternative,
                  quantityOnHand = quantityText.toIntOrNull() ?: 0,
                  unitLabel = unitLabel.ifBlank { "units" },
                  lowStockThreshold = lowThresholdText.toIntOrNull() ?: 2,
                  expiryDateIso = expiryIso,
                  storageLocation = storageLocation,
                  assignedMemberName = assignedMemberName,
                  ageAndSafetyNotes = safetyNotes
                )
              )
            },
            enabled = name.isNotBlank(),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("btn_save_cabinet_item")
          ) {
            Text("Save Item")
          }
        }
      }
    }
  }
}
