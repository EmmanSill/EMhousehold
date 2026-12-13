package com.example.familyos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.MeasurementSystemPreference
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeIngredient
import com.example.familyos.ui.CookingTimerState
import com.example.familyos.ui.components.AdaptiveDialogActionFooter
import com.example.familyos.ui.components.AdaptiveFormDialog
import com.example.familyos.ui.components.FoodItemThumbnail
import com.example.familyos.ui.components.MeasurementSystemSwitcherBar
import com.example.familyos.ui.components.QuickMeasurementConverterDialog
import com.example.familyos.ui.components.RecipePhoto
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.moodHeroAccent
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroSurface
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CookingModeScreen(
  recipe: Recipe,
  meal: PlannedMeal?,
  timers: List<CookingTimerState>,
  measurementSystem: MeasurementSystemPreference = MeasurementSystemPreference.IMPERIAL,
  onSelectMeasurementSystem: (MeasurementSystemPreference) -> Unit = {},
  onToggleTimer: (Int) -> Unit,
  onResetTimer: (Int) -> Unit,
  onFinishAndServe: (PlannedMeal?, Recipe) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier
) {
  val checkedSteps = remember(recipe.id) { mutableStateListOf<Int>() }
  val checkedIngredients = remember(recipe.id) { mutableStateListOf<Int>() }
  var scaledServings by remember(recipe.id) { mutableIntStateOf(meal?.servings ?: recipe.servings) }
  val servingRatio = if (recipe.servings > 0) scaledServings.toDouble() / recipe.servings else 1.0
  var showConfirmServeDialog by remember { mutableStateOf(false) }
  var converterSeed by remember { mutableStateOf<Triple<Double, String, String>?>(null) }
  val metrics = com.example.familyos.ui.components.rememberResponsiveMetrics()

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

  Scaffold(
    contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
    topBar = {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = moodHeroSurface(),
        tonalElevation = 2.dp
      ) {
        val heroInk = moodHeroInk()
        val heroAccent = moodHeroAccent()
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.statusBars)
            .padding(horizontal = 12.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
          ) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("cooking_close_button")) {
              Icon(Icons.Default.Close, contentDescription = "Exit Cook Mode", tint = heroInk)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Default.QrCode2,
                  contentDescription = null,
                  tint = heroAccent,
                  modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "COOKING MODE & MEASUREMENTS",
                  style = MaterialTheme.typography.labelSmall.copy(
                    color = heroAccent,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                  )
                )
              }
              Text(
                text = recipe.title,
                style = MaterialTheme.typography.titleLarge.copy(
                  color = heroInk,
                  fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }
    },
    bottomBar = {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = metrics.horizontalPadding, vertical = 12.dp),
          contentAlignment = Alignment.Center
        ) {
          Button(
            onClick = { showConfirmServeDialog = true },
            modifier = Modifier
              .widthIn(max = metrics.maxScreenContentWidth)
              .fillMaxWidth()
              .height(52.dp)
              .testTag("mark_served_button"),
            colors = ButtonDefaults.buttonColors(containerColor = MintPrimary),
            shape = RoundedCornerShape(14.dp)
          ) {
            Icon(Icons.Default.Restaurant, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Mark Served & Deduct Ingredients",
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = Color.White
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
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
        contentPadding = PaddingValues(top = metrics.verticalPadding, bottom = metrics.bottomStandardSafePadding)
      ) {
      // 0. Dish Hero Banner + Time & Local-First Sync Summary
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp)
        ) {
          Box(
            modifier = Modifier
              .height(metrics.cardMediaHeight)
              .fillMaxWidth()
          ) {
            RecipePhoto(
              title = recipe.title,
              photoUri = recipe.photoUri,
              recipeId = recipe.id,
              photoFileName = recipe.photoFileName,
              photoSource = recipe.photoSource,
              syncedPhotoData = recipe.syncedPhotoData,
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop
            )
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0xE60F172A))
                  )
                )
            )
            Column(
              modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp)
            ) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFFF6B7A).copy(alpha = 0.25f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                  Text(
                    text = "Prep: ${recipe.prepTimeMinutes}m",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = Color(0xFFFF8592),
                      fontWeight = FontWeight.Bold
                    )
                  )
                }
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFFFD147).copy(alpha = 0.25f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                  Text(
                    text = "Cook: ${recipe.cookTimeMinutes}m",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = Color(0xFFFFDF75),
                      fontWeight = FontWeight.Bold
                    )
                  )
                }
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF8CE545).copy(alpha = 0.25f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                  Text(
                    text = "Total: ${recipe.prepTimeMinutes + recipe.cookTimeMinutes}m",
                    style = MaterialTheme.typography.labelSmall.copy(
                      color = Color(0xFFA3F065),
                      fontWeight = FontWeight.Bold
                    )
                  )
                }
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = recipe.title,
                style = MaterialTheme.typography.titleMedium.copy(
                  color = Color.White,
                  fontWeight = FontWeight.ExtraBold
                )
              )
              Text(
                text = "Stored locally in Room DB • Synced app-to-app online",
                style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFD1FAE5))
              )
            }
          }
        }
      }

      // 1. Exact Ingredient Measurements Section with Live Portion Scaler
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1F4649).copy(alpha = 0.1f)
          )
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
              ) {
                Icon(
                  Icons.Default.Scale,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Exact Ingredient Measurements",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "${checkedIngredients.size}/${recipe.ingredients.size} measured • Auto-scaled for $scaledServings servings",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                }
              }

              // Live Servings Scaler
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .clip(RoundedCornerShape(20.dp))
                  .background(MaterialTheme.colorScheme.surface)
                  .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                  .padding(horizontal = 4.dp, vertical = 2.dp)
              ) {
                IconButton(
                  onClick = { if (scaledServings > 1) scaledServings-- },
                  modifier = Modifier
                    .size(28.dp)
                    .testTag("cook_decrease_servings")
                ) {
                  Icon(Icons.Default.Remove, contentDescription = "Decrease Servings", modifier = Modifier.size(14.dp))
                }
                Text(
                  text = "$scaledServings srv",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                  modifier = Modifier.padding(horizontal = 6.dp)
                )
                IconButton(
                  onClick = { if (scaledServings < 20) scaledServings++ },
                  modifier = Modifier
                    .size(28.dp)
                    .testTag("cook_increase_servings")
                ) {
                  Icon(Icons.Default.Add, contentDescription = "Increase Servings", modifier = Modifier.size(14.dp))
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            MeasurementSystemSwitcherBar(
              activeSystem = measurementSystem,
              onSelectSystem = onSelectMeasurementSystem,
              onOpenConverter = {
                val firstIng = recipe.ingredients.firstOrNull()
                converterSeed = if (firstIng != null) {
                  Triple(firstIng.amount * servingRatio, firstIng.unit, firstIng.name)
                } else {
                  Triple(1.0, "cup", "All-Purpose Flour")
                }
              },
              compact = true
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Ingredient Measurement Rows
            recipe.ingredients.forEachIndexed { idx, ing ->
              val isMeasured = checkedIngredients.contains(idx)
              val scaledAmount = ing.amount * servingRatio
              val converted = UnitConverter.convertForMeasurementSystem(
                amount = scaledAmount,
                unit = ing.unit,
                targetSystem = measurementSystem,
                ingredientName = ing.name
              )
              val formattedMeasurement = converted.formatted

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 4.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(MaterialTheme.colorScheme.surface)
                  .clickable {
                    if (isMeasured) checkedIngredients.remove(idx) else checkedIngredients.add(idx)
                  }
                  .padding(horizontal = 10.dp, vertical = 8.dp)
                  .testTag("cook_measurement_row_$idx"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f)
                ) {
                  Checkbox(
                    checked = isMeasured,
                    onCheckedChange = { checked ->
                      if (checked) checkedIngredients.add(idx) else checkedIngredients.remove(idx)
                    },
                    colors = CheckboxDefaults.colors(checkedColor = MintPrimary),
                    modifier = Modifier.size(24.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  FoodItemThumbnail(
                    name = ing.name,
                    category = InventoryCategory.PRODUCE,
                    size = 36.dp
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column {
                    Text(
                      text = ing.name,
                      style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (isMeasured) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (isMeasured) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                      )
                    )
                    if (ing.notes.isNotBlank()) {
                      Text(
                        text = ing.notes,
                        style = MaterialTheme.typography.labelSmall.copy(
                          color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                      )
                    }
                  }
                }

                // Exact Measurement Pill
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                      if (isMeasured)
                        MaterialTheme.colorScheme.surfaceVariant
                      else
                        MaterialTheme.colorScheme.primaryContainer
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                  Text(
                    text = formattedMeasurement,
                    style = MaterialTheme.typography.labelMedium.copy(
                      fontWeight = FontWeight.ExtraBold,
                      color = if (isMeasured)
                        MaterialTheme.colorScheme.onSurfaceVariant
                      else
                        MaterialTheme.colorScheme.onPrimaryContainer
                    )
                  )
                }
              }
            }
          }
        }
      }

      // 2. Step-by-Step Instructions with Inline Matched Ingredient Measurements
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Step-by-Step Cooking Instructions",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
            Text(
              text = "Each step shows the exact ingredient measurements needed",
              style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
          Text(
            text = "${checkedSteps.size}/${recipe.instructions.size} done",
            style = MaterialTheme.typography.labelSmall.copy(
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold
            )
          )
        }
      }

      itemsIndexed(recipe.instructions) { index, step ->
        val isChecked = checkedSteps.contains(index)
        // Match ingredients mentioned in this instruction step
        val stepIngredients = remember(step, recipe.ingredients, scaledServings) {
          findIngredientsForStep(step, recipe.ingredients)
        }

        Card(
          modifier = Modifier
            .fillMaxWidth()
            .clickable {
              if (isChecked) checkedSteps.remove(index) else checkedSteps.add(index)
            }
            .testTag("cooking_step_card_$index"),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (isChecked)
              MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else
              MaterialTheme.colorScheme.surface
          ),
          elevation = CardDefaults.cardElevation(defaultElevation = if (isChecked) 0.dp else 1.dp)
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
          ) {
            Checkbox(
              checked = isChecked,
              onCheckedChange = { checked ->
                if (checked) checkedSteps.add(index) else checkedSteps.remove(index)
              },
              colors = CheckboxDefaults.colors(checkedColor = MintPrimary)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "STEP ${index + 1}",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                    letterSpacing = 0.8.sp
                  )
                )
                if (isChecked) {
                  Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "Step Completed",
                    tint = MintPrimary,
                    modifier = Modifier.size(16.dp)
                  )
                }
              }

              Spacer(modifier = Modifier.height(4.dp))

              Text(
                text = step,
                style = MaterialTheme.typography.bodyMedium.copy(
                  color = if (isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                  textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None
                )
              )

              // Inline Matched Ingredient Measurements for this specific step
              if (stepIngredients.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  stepIngredients.forEach { ing ->
                    val converted = UnitConverter.convertForMeasurementSystem(
                      amount = ing.amount * servingRatio,
                      unit = ing.unit,
                      targetSystem = measurementSystem,
                      ingredientName = ing.name
                    )
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1F4649).copy(alpha = 0.12f))
                        .border(1.dp, Color(0xFF1F4649).copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .clickable {
                          converterSeed = Triple(ing.amount * servingRatio, ing.unit, ing.name)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                      Text(
                        text = "${ing.name}: ${converted.formatted}",
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.primary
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

      // 3. Interactive Timers Row
      item {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Active Cooking Timers",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
      }

      itemsIndexed(timers) { index, timer ->
        val minutes = timer.remainingSeconds / 60
        val seconds = timer.remainingSeconds % 60
        val timeDisplay = String.format(Locale.US, "%02d:%02d", minutes, seconds)

        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(
            containerColor = if (timer.isRunning) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
          ),
          shape = RoundedCornerShape(14.dp)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Default.Timer,
                contentDescription = null,
                tint = if (timer.isRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = timer.label,
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                  text = timeDisplay,
                  style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = if (timer.isRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                  )
                )
              }
            }

            Row {
              IconButton(onClick = { onToggleTimer(index) }) {
                Icon(
                  imageVector = if (timer.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                  contentDescription = if (timer.isRunning) "Pause" else "Start",
                  tint = MaterialTheme.colorScheme.primary
                )
              }
              IconButton(onClick = { onResetTimer(index) }) {
                Icon(
                  Icons.Default.Refresh,
                  contentDescription = "Reset",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        }
      }
      }
    }
  }

  // Confirmation Dialog
  if (showConfirmServeDialog) {
    AdaptiveFormDialog(
      onDismissRequest = { showConfirmServeDialog = false },
      title = "Serve Meal & Deduct Stock?",
      subtitle = recipe.title,
      footer = {
        AdaptiveDialogActionFooter(
          cancelLabel = "Cancel",
          confirmLabel = "Confirm & Deduct",
          onCancel = { showConfirmServeDialog = false },
          onConfirm = {
            showConfirmServeDialog = false
            onFinishAndServe(meal, recipe)
          },
          confirmContainerColor = MintPrimary,
          cancelTestTag = "cancel_serve_meal_btn",
          confirmTestTag = "confirm_serve_meal_btn"
        )
      }
    ) {
      val ingredientSummary = recipe.ingredients
        .mapNotNull { it.name.trim().takeIf { name -> name.isNotEmpty() } }
        .joinToString()
        .ifBlank { "the required recipe ingredients" }
      Text(
        text = "FamilyOS will mark this meal as Served and automatically deduct $ingredientSummary from your kitchen inventory. An auditable inventory movement will be recorded.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

/**
 * Matches ingredients whose name or keywords appear in the given cooking instruction step
 * so the exact measurement can be displayed inline right inside that step.
 */
private fun findIngredientsForStep(
  stepText: String,
  ingredients: List<RecipeIngredient>
): List<RecipeIngredient> {
  val lowerStep = stepText.lowercase(Locale.ROOT)
  return ingredients.filter { ing ->
    val words = ing.name.lowercase(Locale.ROOT)
      .split(" ", "-", ",")
      .map { it.trim().removeSuffix("s") }
      .filter { it.length >= 3 }
    words.any { word -> lowerStep.contains(word) }
  }
}
