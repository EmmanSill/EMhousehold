package com.example.familyos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseAllergy
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NutritionScreen(
  todayDate: String,
  plannedMeals: List<PlannedMeal>,
  recipes: List<Recipe>,
  familyMembers: List<FamilyMember>,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val recipesMap = recipes.associateBy { it.id }
  val todayMeals = plannedMeals.filter { it.dateString == todayDate }
  var showHouseholdAggregate by remember { mutableStateOf(false) }

  // Total household portion equivalents: sum of all family members' portionMultiplier (e.g. 1.0 + 1.25 + 1.0 + 0.75 = 4.0)
  val householdPortionEquivalents = familyMembers
    .sumOf { it.portionMultiplier }
    .takeIf { it > 0.0 } ?: 1.0

  // Recipe nutrition fields represent 1 standard serving (1.0x reference adult portion).
  // When a meal is scheduled for `meal.servings` vs `recipe.servings`, the per-person serving scale is
  // `meal.servings.toDouble() / recipe.servings.coerceAtLeast(1).toDouble()`, and total household cooked
  // nutrition across all plated servings is `recipe.<nutrient> * meal.servings`.
  var perPersonCalories = 0.0
  var perPersonProtein = 0.0
  var perPersonCarbs = 0.0
  var perPersonFat = 0.0
  var perPersonFiber = 0.0
  var perPersonSodium = 0.0

  var householdTotalCalories = 0
  var householdTotalProtein = 0
  var householdTotalCarbs = 0
  var householdTotalFat = 0
  var householdTotalFiber = 0
  var householdTotalSodium = 0

  for (meal in todayMeals) {
    val recipe = meal.recipeId?.let { recipesMap[it] }
    if (recipe != null) {
      val baseServings = recipe.servings.coerceAtLeast(1)
      val plannedServings = meal.servings.coerceAtLeast(1)
      // Per-person (1.0x portion) share of this planned meal:
      val perPersonScale = plannedServings.toDouble() / baseServings.toDouble()
      perPersonCalories += recipe.calories * perPersonScale
      perPersonProtein += recipe.proteinGrams * perPersonScale
      perPersonCarbs += recipe.carbsGrams * perPersonScale
      perPersonFat += recipe.fatGrams * perPersonScale
      perPersonFiber += recipe.fiberGrams * perPersonScale
      perPersonSodium += recipe.sodiumMg * perPersonScale

      // Total household plated nutrients across all `plannedServings`:
      householdTotalCalories += recipe.calories * plannedServings
      householdTotalProtein += recipe.proteinGrams * plannedServings
      householdTotalCarbs += recipe.carbsGrams * plannedServings
      householdTotalFat += recipe.fatGrams * plannedServings
      householdTotalFiber += recipe.fiberGrams * plannedServings
      householdTotalSodium += recipe.sodiumMg * plannedServings
    }
  }

  // Reference 1.0x Adult Daily Targets
  val baseTargetCalories = 2000
  val baseTargetProtein = 80
  val baseTargetCarbs = 220
  val baseTargetFat = 65
  val baseTargetFiber = 30
  val baseTargetSodium = 2300

  val activeCalories = if (showHouseholdAggregate) householdTotalCalories else perPersonCalories.roundToInt()
  val activeProtein = if (showHouseholdAggregate) householdTotalProtein else perPersonProtein.roundToInt()
  val activeCarbs = if (showHouseholdAggregate) householdTotalCarbs else perPersonCarbs.roundToInt()
  val activeFat = if (showHouseholdAggregate) householdTotalFat else perPersonFat.roundToInt()
  val activeFiber = if (showHouseholdAggregate) householdTotalFiber else perPersonFiber.roundToInt()
  val activeSodium = if (showHouseholdAggregate) householdTotalSodium else perPersonSodium.roundToInt()

  val scaleFactorForTargets = if (showHouseholdAggregate) householdPortionEquivalents else 1.0
  val targetCalories = (baseTargetCalories * scaleFactorForTargets).roundToInt()
  val targetProtein = (baseTargetProtein * scaleFactorForTargets).roundToInt()
  val targetCarbs = (baseTargetCarbs * scaleFactorForTargets).roundToInt()
  val targetFat = (baseTargetFat * scaleFactorForTargets).roundToInt()
  val targetFiber = (baseTargetFiber * scaleFactorForTargets).roundToInt()
  val targetSodium = (baseTargetSodium * scaleFactorForTargets).roundToInt()

  // Atwater Macronutrient Caloric Energy Conversion:
  // Protein = 4 kcal/g, Carbohydrate = 4 kcal/g, Fat = 9 kcal/g
  val proteinKcal = activeProtein * 4
  val carbsKcal = activeCarbs * 4
  val fatKcal = activeFat * 9
  val totalMacroKcal = (proteinKcal + carbsKcal + fatKcal).coerceAtLeast(1)
  val proteinCalPct = ((proteinKcal.toDouble() / totalMacroKcal.toDouble()) * 100.0).roundToInt()
  val carbsCalPct = ((carbsKcal.toDouble() / totalMacroKcal.toDouble()) * 100.0).roundToInt()
  val fatCalPct = (100 - proteinCalPct - carbsCalPct).coerceAtLeast(0)

  val metrics = com.example.familyos.ui.components.rememberResponsiveMetrics()
  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      com.example.familyos.ui.components.SanctuarySubScreenTopBar(
        title = "Nutrition Center",
        subtitle = "Daily calories & macro balance",
        onBack = onBack,
        backTestTag = "nutrition_back_button"
      )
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
        // 1. Mandatory Disclaimer Card
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.Top
            ) {
              Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "Culinary Nutrition Estimates",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                  text = "Nutritional values are calculated per serving and scaled by each meal's scheduled servings and each family member's portion multiplier. Not verified clinical medical data.",
                  style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
              }
            }
          }
        }

        // 2. Today's Macro Progress Card (Per-Person 1.0x vs Total Household Toggle)
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Today's Intake vs Goals",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                  )
                  Text(
                    text = if (showHouseholdAggregate) {
                      "All ${familyMembers.size} members (${UnitConverter.formatQuantity(householdPortionEquivalents)}x portions) across ${todayMeals.size} planned meals"
                    } else {
                      "Per 1.0x standard adult portion across ${todayMeals.size} planned meals today"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                }
              }

              Spacer(modifier = Modifier.height(10.dp))
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                FilterChip(
                  selected = !showHouseholdAggregate,
                  onClick = { showHouseholdAggregate = false },
                  label = { Text("Per Person (1.0x)") },
                  modifier = Modifier.testTag("chip_nutrition_per_person")
                )
                FilterChip(
                  selected = showHouseholdAggregate,
                  onClick = { showHouseholdAggregate = true },
                  label = { Text("Household Total (${UnitConverter.formatQuantity(householdPortionEquivalents)}x)") },
                  modifier = Modifier.testTag("chip_nutrition_household_total")
                )
              }

              Spacer(modifier = Modifier.height(14.dp))

              MacroBar(label = "Calories", current = activeCalories, target = targetCalories, unit = "kcal")
              Spacer(modifier = Modifier.height(12.dp))
              MacroBar(label = "Protein (4 kcal/g)", current = activeProtein, target = targetProtein, unit = "g")
              Spacer(modifier = Modifier.height(12.dp))
              MacroBar(label = "Carbohydrates (4 kcal/g)", current = activeCarbs, target = targetCarbs, unit = "g")
              Spacer(modifier = Modifier.height(12.dp))
              MacroBar(label = "Healthy Fats (9 kcal/g)", current = activeFat, target = targetFat, unit = "g")
              Spacer(modifier = Modifier.height(12.dp))
              MacroBar(label = "Dietary Fiber", current = activeFiber, target = targetFiber, unit = "g")
              Spacer(modifier = Modifier.height(12.dp))
              MacroBar(
                label = "Sodium Limit",
                current = activeSodium,
                target = targetSodium,
                unit = "mg",
                barColor = if (activeSodium > targetSodium) RoseAllergy else AmberAlert
              )
            }
          }
        }

        // 3. Macronutrient Caloric Energy Distribution Chart
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Default.BarChart,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Macronutrient Caloric Distribution Chart",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
              }
              Text(
                text = "Atwater energy breakdown: Protein 4 kcal/g • Carbs 4 kcal/g • Fat 9 kcal/g",
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )

              Spacer(modifier = Modifier.height(12.dp))

              val pFrac = (proteinKcal.toFloat() / totalMacroKcal.toFloat()).coerceIn(0f, 1f)
              val cFrac = (carbsKcal.toFloat() / totalMacroKcal.toFloat()).coerceIn(0f, 1f)
              val fFrac = (fatKcal.toFloat() / totalMacroKcal.toFloat()).coerceIn(0f, 1f)

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(16.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant)
              ) {
                if (pFrac > 0f) {
                  Box(
                    modifier = Modifier
                      .weight(pFrac.coerceAtLeast(0.01f))
                      .fillMaxHeight()
                      .background(MintPrimary)
                  )
                }
                if (cFrac > 0f) {
                  Box(
                    modifier = Modifier
                      .weight(cFrac.coerceAtLeast(0.01f))
                      .fillMaxHeight()
                      .background(Color(0xFF3B82F6))
                  )
                }
                if (fFrac > 0f) {
                  Box(
                    modifier = Modifier
                      .weight(fFrac.coerceAtLeast(0.01f))
                      .fillMaxHeight()
                      .background(AmberAlert)
                  )
                }
              }

              Spacer(modifier = Modifier.height(10.dp))
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                MacroCalorieLegend(
                  color = MintPrimary,
                  title = "Protein",
                  detail = "$proteinKcal kcal ($proteinCalPct%)"
                )
                MacroCalorieLegend(
                  color = Color(0xFF3B82F6),
                  title = "Carbs",
                  detail = "$carbsKcal kcal ($carbsCalPct%)"
                )
                MacroCalorieLegend(
                  color = AmberAlert,
                  title = "Fat",
                  detail = "$fatKcal kcal ($fatCalPct%)"
                )
              }
            }
          }
        }

        // 4. Per-Member Portion-Scaled Daily Nutrition Breakdown
        item {
          Text(
            text = "Household Dietary & Portion-Scaled Intake",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
          )
        }

        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              for ((index, member) in familyMembers.withIndex()) {
                val memberCalories = (perPersonCalories * member.portionMultiplier).roundToInt()
                val memberTargetCalories = (baseTargetCalories * member.portionMultiplier).roundToInt()
                val memberProtein = (perPersonProtein * member.portionMultiplier).roundToInt()
                val memberCarbs = (perPersonCarbs * member.portionMultiplier).roundToInt()
                val memberFat = (perPersonFat * member.portionMultiplier).roundToInt()
                val memberCalRatio = if (memberTargetCalories > 0) {
                  (memberCalories.toFloat() / memberTargetCalories.toFloat()).coerceIn(0f, 1f)
                } else {
                  0f
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${member.name} (${member.role})",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                      )
                      val goals = member.dietaryRestrictions.ifEmpty { listOf("Standard Balanced") }
                      val allergyNote = if (member.allergies.isNotEmpty()) {
                        " • Allergies: ${member.allergies.joinToString(", ")}"
                      } else {
                        ""
                      }
                      Text(
                        text = goals.joinToString(" • ") + allergyNote,
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                      )
                    }
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                      Text(
                        text = "${(member.portionMultiplier * 100).roundToInt()}% Portion (${UnitConverter.formatQuantity(member.portionMultiplier)}x)",
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                      )
                    }
                  }

                  FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                  ) {
                    Text(
                      text = "Scaled Today: $memberCalories / $memberTargetCalories kcal",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                      )
                    )
                    Text(
                      text = "P: ${memberProtein}g • C: ${memberCarbs}g • F: ${memberFat}g",
                      style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                  }

                  LinearProgressIndicator(
                    progress = { memberCalRatio },
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(6.dp)
                      .clip(RoundedCornerShape(3.dp)),
                    color = MintPrimary
                  )
                }

                if (index < familyMembers.lastIndex) {
                  HorizontalDivider()
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun MacroBar(
  label: String,
  current: Int,
  target: Int,
  unit: String,
  barColor: Color = MintPrimary
) {
  val ratio = if (target > 0) (current.toFloat() / target).coerceIn(0f, 1f) else 0f
  val pct = if (target > 0) ((current.toDouble() / target.toDouble()) * 100.0).roundToInt() else 0
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(text = label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
      Text(
        text = "$current / $target $unit ($pct%)",
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      )
    }
    Spacer(modifier = Modifier.height(4.dp))
    LinearProgressIndicator(
      progress = { ratio },
      modifier = Modifier
        .fillMaxWidth()
        .height(8.dp)
        .clip(RoundedCornerShape(4.dp)),
      color = barColor
    )
  }
}

@Composable
private fun MacroCalorieLegend(
  color: Color,
  title: String,
  detail: String
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(10.dp)
        .clip(CircleShape)
        .background(color)
    )
    Spacer(modifier = Modifier.width(6.dp))
    Column {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
      )
      Text(
        text = detail,
        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
      )
    }
  }
}
