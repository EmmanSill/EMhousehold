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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.CashFlowSummary
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.FoodWasteRecord
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.InventoryMovement
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.Recipe
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseAllergy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
  plannedMeals: List<PlannedMeal>,
  recipes: List<Recipe>,
  movements: List<InventoryMovement>,
  wasteRecords: List<FoodWasteRecord>,
  inventory: List<InventoryItem> = emptyList(),
  onBack: () -> Unit,
  financeSummary: CashFlowSummary? = null,
  financeCurrencyCode: String = "USD",
  homeBankTotalJarsCents: Long = 0L,
  onOpenFinanceHub: (() -> Unit)? = null,
  onPrintContinuityKit: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val totalPlannedCount = plannedMeals.size
  val servedMealsCount = plannedMeals.count { it.prepStatus == PrepStatus.SERVED }
  val readyOrCookingCount = plannedMeals.count {
    it.prepStatus == PrepStatus.READY || it.prepStatus == PrepStatus.COOKING || it.prepStatus == PrepStatus.PREPARING
  }
  val mealCompletionPct = if (totalPlannedCount > 0) {
    ((servedMealsCount.toDouble() / totalPlannedCount.toDouble()) * 100.0).roundToInt()
  } else {
    0
  }

  val restockInflowCount = movements.count { it.changeAmount > 0.0 }
  val consumptionOutflowCount = movements.count { it.changeAmount < 0.0 }
  val totalWasteCents = wasteRecords.sumOf { it.estimatedLossCents }
  val totalInStockValueCents = inventory.filter { it.quantity > 0.001 }.sumOf { it.priceCents.coerceAtLeast(0) }

  // Meal Prep Pipeline breakdown across all 5 PrepStatus stages
  val prepStatusBreakdown = PrepStatus.entries.map { status ->
    val count = plannedMeals.count { it.prepStatus == status }
    val pct = if (totalPlannedCount > 0) ((count.toDouble() / totalPlannedCount.toDouble()) * 100.0).roundToInt() else 0
    Triple(status, count, pct)
  }

  // Cook / Member Activity Leaderboard (from PlannedMeals + InventoryMovements)
  val memberActivityCounts = buildMap<String, Int> {
    plannedMeals.forEach { meal ->
      val name = meal.cookedByMemberName.takeIf { it.isNotBlank() }
      if (name != null) {
        put(name, (get(name) ?: 0) + 1)
      }
    }
    movements.forEach { mov ->
      val name = mov.performedByMemberName.takeIf { it.isNotBlank() } ?: "Household Member"
      put(name, (get(name) ?: 0) + 1)
    }
  }.entries.sortedByDescending { it.value }

  // Recipe popularity sorted by times scheduled descending
  val sortedRecipesBySchedule = recipes
    .map { r -> r to plannedMeals.count { it.recipeId == r.id } }
    .sortedWith(compareByDescending<Pair<Recipe, Int>> { it.second }.thenBy { it.first.title })

  val maxRecipeScheduledCount = sortedRecipesBySchedule.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1

  val metrics = com.example.familyos.ui.components.rememberResponsiveMetrics()
  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      com.example.familyos.ui.components.SanctuarySubScreenTopBar(
        title = "Household & Finance Reports",
        subtitle = "Cash flow continuity, Home Bank & kitchen velocity",
        onBack = onBack,
        backTestTag = "reports_back_button"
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
        // 0. Financial Continuity & Home Bank Summary Card
        if (financeSummary != null) {
          item(key = "reports_finance_summary") {
            val healthColor = when {
              financeSummary.healthScore >= 75 -> MintPrimary
              financeSummary.healthScore >= 45 -> AmberAlert
              else -> RoseAllergy
            }
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("reports_finance_summary_card"),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                      Icons.Default.AccountBalanceWallet,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "Financial Continuity & Home Bank",
                      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = healthColor.copy(alpha = 0.14f)
                  ) {
                    Text(
                      text = "Health ${financeSummary.healthScore}/100",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = healthColor
                      ),
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                  }
                }

                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceAround,
                  verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  MetricItem(
                    label = "Liquid Cash",
                    value = FinanceCalculationEngine.formatCurrencyCents(
                      financeSummary.totalLiquidCashCents,
                      financeCurrencyCode
                    )
                  )
                  MetricItem(
                    label = "Net Tracked",
                    value = FinanceCalculationEngine.formatCurrencyCents(
                      financeSummary.totalNetTrackedCents,
                      financeCurrencyCode
                    )
                  )
                  MetricItem(
                    label = "Monthly Surplus",
                    value = FinanceCalculationEngine.formatCurrencyCents(
                      financeSummary.estimatedMonthlySurplusCents,
                      financeCurrencyCode
                    )
                  )
                  MetricItem(
                    label = "Emergency Runway",
                    value = String.format(Locale.US, "%.1f mo", financeSummary.emergencyRunwayMonths)
                  )
                }

                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  Text(
                    text = "Home Bank Jars: ${FinanceCalculationEngine.formatCurrencyCents(homeBankTotalJarsCents, financeCurrencyCode)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.primary
                    )
                  )
                  Text(
                    text = "Card Debt: ${FinanceCalculationEngine.formatCurrencyCents(financeSummary.totalCreditCardDebtCents, financeCurrencyCode)} • Bills/mo: ${FinanceCalculationEngine.formatCurrencyCents(financeSummary.monthlyRecurringBillsCents, financeCurrencyCode)}",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                }

                if (onOpenFinanceHub != null || onPrintContinuityKit != null) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    if (onOpenFinanceHub != null) {
                      Button(
                        onClick = onOpenFinanceHub,
                        modifier = Modifier
                          .weight(1f)
                          .heightIn(min = 48.dp)
                          .testTag("reports_open_finance_btn"),
                        shape = RoundedCornerShape(12.dp)
                      ) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Finance", maxLines = 1, overflow = TextOverflow.Ellipsis)
                      }
                    }
                    if (onPrintContinuityKit != null) {
                      OutlinedButton(
                        onClick = onPrintContinuityKit,
                        modifier = Modifier
                          .weight(1f)
                          .heightIn(min = 48.dp)
                          .testTag("reports_print_continuity_btn"),
                        shape = RoundedCornerShape(12.dp)
                      ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Continuity Kit", maxLines = 1, overflow = TextOverflow.Ellipsis)
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // 1. High-Level Summary Card
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Household Food Velocity",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
              }
              Spacer(modifier = Modifier.height(14.dp))
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                MetricItem(label = "Planned Meals", value = totalPlannedCount.toString())
                MetricItem(label = "Completion Rate", value = "$mealCompletionPct%")
                MetricItem(label = "Recipes in Book", value = recipes.size.toString())
                MetricItem(label = "Audit Logs", value = movements.size.toString())
              }
              Spacer(modifier = Modifier.height(10.dp))
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Text(
                  text = "Stock Inflows: +$restockInflowCount • Outflows: -$consumptionOutflowCount",
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
                Text(
                  text = "Pantry: ${UnitConverter.formatPrice(totalInStockValueCents)} • Waste: ${UnitConverter.formatPrice(totalWasteCents)}",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                  )
                )
              }
            }
          }
        }

        // 2. Meal Prep Pipeline Chart
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Default.Timeline,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Meal Prep Pipeline Chart",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
              }
              Text(
                text = "$servedMealsCount served • $readyOrCookingCount in progress • ${totalPlannedCount - servedMealsCount - readyOrCookingCount} not started",
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
              )
              Spacer(modifier = Modifier.height(10.dp))

              for ((status, count, pct) in prepStatusBreakdown) {
                val barRatio = if (totalPlannedCount > 0) (count.toFloat() / totalPlannedCount.toFloat()).coerceIn(0f, 1f) else 0f
                val barColor = when (status) {
                  PrepStatus.SERVED, PrepStatus.READY -> MintPrimary
                  PrepStatus.COOKING, PrepStatus.PREPARING -> AmberAlert
                  PrepStatus.NOT_STARTED -> MaterialTheme.colorScheme.primary
                }
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text(
                      text = status.displayName,
                      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                    )
                    Text(
                      text = "$count meals ($pct%)",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = barColor
                      )
                    )
                  }
                  Spacer(modifier = Modifier.height(3.dp))
                  LinearProgressIndicator(
                    progress = { barRatio },
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(6.dp)
                      .clip(RoundedCornerShape(3.dp)),
                    color = barColor
                  )
                }
              }
            }
          }
        }

        // 3. Household Member Contribution Chart
        if (memberActivityCounts.isNotEmpty()) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.Default.Group,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Household Member Activity Chart",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                  )
                }
                Spacer(modifier = Modifier.height(10.dp))

                val totalActions = memberActivityCounts.sumOf { it.value }.coerceAtLeast(1)
                for ((memberName, actionCount) in memberActivityCounts) {
                  val pct = ((actionCount.toDouble() / totalActions.toDouble()) * 100.0).roundToInt()
                  val ratio = (actionCount.toFloat() / totalActions.toFloat()).coerceIn(0f, 1f)
                  Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                      Text(
                        text = memberName,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                      )
                      Text(
                        text = "$actionCount logged actions ($pct%)",
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.primary
                        )
                      )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    LinearProgressIndicator(
                      progress = { ratio },
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                      color = MintPrimary
                    )
                  }
                }
              }
            }
          }
        }

        // 4. Recipe Popularity & Frequency Bar Chart
        item {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Default.BarChart,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Recipe Popularity & Schedule Frequency",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
          }
        }

        items(sortedRecipesBySchedule.take(6), key = { it.first.id }) { (recipe, timesScheduled) ->
          val barRatio = (timesScheduled.toFloat() / maxRecipeScheduledCount.toFloat()).coerceIn(0f, 1f)
          val perServingCents = if (recipe.servings > 0) {
            (recipe.estimatedCostCents.toDouble() / recipe.servings.toDouble()).roundToInt()
          } else {
            0
          }
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = recipe.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "${recipe.prepTimeMinutes + recipe.cookTimeMinutes} min total • ${UnitConverter.formatPrice(recipe.estimatedCostCents)} (${UnitConverter.formatPrice(perServingCents)}/srv)",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                  Text(
                    text = "$timesScheduled on schedule",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                  )
                }
              }
              Spacer(modifier = Modifier.height(6.dp))
              LinearProgressIndicator(
                progress = { barRatio },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(5.dp)
                  .clip(RoundedCornerShape(3.dp)),
                color = MaterialTheme.colorScheme.primary
              )
            }
          }
        }

        // 5. Auditable Inventory Movements History
        item {
          Text(
            text = "Auditable Inventory Movements",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
          )
        }

        if (movements.isEmpty()) {
          item {
            Text(
              text = "No movements recorded yet.",
              style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
          }
        } else {
          items(movements.take(12), key = { it.id }) { mov ->
            val dateStr = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(mov.timestampMillis))
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(10.dp),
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
                    text = mov.itemName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                  )
                  Text(
                    text = "${mov.reason} • By ${mov.performedByMemberName} • $dateStr",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                }
                val deltaStr = if (mov.changeAmount > 0) {
                  "+${UnitConverter.formatQuantity(mov.changeAmount)}"
                } else {
                  UnitConverter.formatQuantity(mov.changeAmount)
                }
                Text(
                  text = "$deltaStr ${mov.unit}",
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (mov.changeAmount > 0) MintPrimary else RoseAllergy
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

@Composable
fun MetricItem(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.headlineSmall.copy(
        fontFamily = FrauncesFontFamily,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
      )
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    )
  }
}
