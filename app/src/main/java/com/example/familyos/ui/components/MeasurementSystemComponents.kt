package com.example.familyos.ui.components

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.MeasurementSystemPreference

/**
 * Reusable 1-tap Measurement System Switcher Bar designed for Recipe Details,
 * Cooking Mode, Shopping List, and Kitchen Inventory. Lets cooks instantly switch
 * between US Customary, Metric, UK Imperial, Cups & Spoons, and Baker's Grams,
 * with a quick shortcut to the interactive Kitchen Unit Converter.
 */
@Composable
fun MeasurementSystemSwitcherBar(
  activeSystem: MeasurementSystemPreference,
  onSelectSystem: (MeasurementSystemPreference) -> Unit,
  onOpenConverter: (() -> Unit)? = null,
  compact: Boolean = false,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (compact) 0.45f else 0.55f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          horizontal = if (compact) 10.dp else 12.dp,
          vertical = if (compact) 8.dp else 10.dp
        ),
      verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Icon(
            imageVector = Icons.Default.Scale,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(if (compact) 15.dp else 17.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Column {
            Text(
              text = if (compact) "Units: ${activeSystem.displayName}" else "Ingredient Measurement System",
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            if (!compact) {
              Text(
                text = activeSystem.helperNote,
                style = MaterialTheme.typography.labelSmall.copy(
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  fontSize = 10.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }

        if (onOpenConverter != null) {
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.primaryContainer)
              .clickable { onOpenConverter() }
              .padding(horizontal = 9.dp, vertical = 6.dp)
              .testTag("btn_open_unit_converter"),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.SwapHoriz,
              contentDescription = "Open Kitchen Unit Converter",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Converter",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 11.sp
              )
            )
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        MeasurementSystemPreference.entries.forEach { system ->
          val selected = system == activeSystem
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
              width = if (selected) 1.5.dp else 1.dp,
              color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
              .heightIn(min = if (compact) 34.dp else 38.dp)
              .clip(RoundedCornerShape(999.dp))
              .clickable { onSelectSystem(system) }
              .testTag("chip_measurement_${system.name.lowercase()}")
          ) {
            Row(
              modifier = Modifier.padding(
                horizontal = if (compact) 11.dp else 13.dp,
                vertical = if (compact) 6.dp else 8.dp
              ),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
              if (selected) {
                Icon(
                  imageVector = Icons.Default.Check,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(13.dp)
                )
              }
              Text(
                text = system.shortLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                  color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                  fontSize = if (compact) 11.sp else 12.sp
                )
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Interactive Kitchen Unit Converter modal. Can be opened standalone from any screen
 * or pre-filled by tapping any ingredient row in a recipe to instantly inspect
 * equivalents across US Customary, Metric, UK Imperial, Cups & Spoons, and Baker's Grams.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickMeasurementConverterDialog(
  activeSystem: MeasurementSystemPreference,
  initialAmount: Double = 1.0,
  initialUnit: String = "cup",
  initialIngredientName: String = "All-Purpose Flour",
  onSelectActiveSystem: (MeasurementSystemPreference) -> Unit,
  onDismiss: () -> Unit
) {
  var amountText by remember(initialAmount) {
    mutableStateOf(UnitConverter.formatQuantity(initialAmount))
  }
  var selectedUnit by remember(initialUnit) {
    mutableStateOf(initialUnit.ifBlank { "cup" })
  }
  var ingredientName by remember(initialIngredientName) {
    mutableStateOf(initialIngredientName.ifBlank { "Water / General" })
  }

  val parsedAmount = amountText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
  val equivalents = remember(parsedAmount, selectedUnit, ingredientName) {
    UnitConverter.buildEquivalentBreakdown(
      amount = parsedAmount,
      unit = selectedUnit,
      ingredientName = ingredientName
    )
  }

  val unitPresets = listOf("cup", "tbsp", "tsp", "fl oz", "ml", "L", "oz", "lbs", "g", "kg")
  val ingredientPresets = listOf(
    "Water / General",
    "All-Purpose Flour",
    "Granulated Sugar",
    "Brown Sugar",
    "Butter",
    "Olive Oil",
    "Milk",
    "Honey",
    "Rice",
    "Oats",
    "Salt"
  )

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("quick_measurement_converter_dialog"),
    maxWidth = 540.dp,
    header = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Scale,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp)
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = "Kitchen Measurement Converter",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Compare all 5 culinary systems side-by-side",
              style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(48.dp)
            .testTag("btn_close_unit_converter")
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close Converter")
        }
      }
    },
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

          // Amount + Ingredient row
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedTextField(
              value = amountText,
              onValueChange = { next ->
                if (next.length <= 8 && next.all { it.isDigit() || it == '.' }) {
                  amountText = next
                }
              },
              label = { Text("Amount") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(0.38f)
                .testTag("input_converter_amount")
            )
            OutlinedTextField(
              value = ingredientName,
              onValueChange = { ingredientName = it.take(40) },
              label = { Text("Ingredient (for density)") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .weight(0.62f)
                .testTag("input_converter_ingredient")
            )
          }

          // Source Unit Chips
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Source Unit",
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              unitPresets.forEach { preset ->
                val isSelected = selectedUnit.equals(preset, ignoreCase = true)
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                      if (isSelected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    )
                    .border(
                      width = 1.dp,
                      color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                      shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { selectedUnit = preset }
                    .padding(horizontal = 11.dp, vertical = 7.dp)
                    .testTag("converter_unit_$preset")
                ) {
                  Text(
                    text = preset,
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                      color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                  )
                }
              }
            }
          }

          // Quick Ingredient Density Presets
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Common Ingredient Densities (for Cups ↔ Grams)",
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            )
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              ingredientPresets.forEach { preset ->
                val isSelected = ingredientName.equals(preset, ignoreCase = true)
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                      if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                    .clickable { ingredientName = preset }
                    .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                  Text(
                    text = preset,
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                      color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  )
                }
              }
            }
          }

          // Live Equivalents Across All 5 Measurement Systems
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Live Equivalents (Tap any system to make it active)",
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
              )
            )
            equivalents.forEach { eq ->
              val isActive = eq.system == activeSystem
              Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                  containerColor = if (isActive) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                  } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                  }
                ),
                border = BorderStroke(
                  width = if (isActive) 1.5.dp else 1.dp,
                  color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onSelectActiveSystem(eq.system) }
                  .testTag("converter_result_${eq.system.name.lowercase()}")
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Text(
                        text = eq.system.displayName,
                        style = MaterialTheme.typography.bodyMedium.copy(
                          fontWeight = FontWeight.ExtraBold,
                          color = MaterialTheme.colorScheme.onSurface
                        )
                      )
                      if (isActive) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                          modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                          Text(
                            text = "ACTIVE",
                            style = MaterialTheme.typography.labelSmall.copy(
                              fontSize = 9.sp,
                              fontWeight = FontWeight.ExtraBold,
                              color = MaterialTheme.colorScheme.onPrimary
                            )
                          )
                        }
                      }
                    }
                    Text(
                      text = eq.system.subtitle,
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    )
                  }

                  Column(horizontalAlignment = Alignment.End) {
                    Text(
                      text = eq.result.formatted,
                      style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                      )
                    )
                    if (eq.result.isEstimatedDensityConversion) {
                      Text(
                        text = "density est.",
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontSize = 9.5.sp,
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
