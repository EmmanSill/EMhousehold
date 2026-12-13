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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.CareOutreachHelper
import com.example.familyos.domain.GiftBudgetPlan
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.FoodWasteRecord
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseAllergy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FoodBudgetScreen(
  budget: FoodBudget,
  groceryItems: List<GroceryItem>,
  plannedMeals: List<PlannedMeal>,
  recipes: List<Recipe>,
  wasteRecords: List<FoodWasteRecord>,
  inventory: List<InventoryItem> = emptyList(),
  todayDate: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
  onBack: () -> Unit,
  giftBudgetPlan: GiftBudgetPlan? = null,
  onUpdateAnnualGiftBudget: (Int) -> Unit = {},
  onAutoBalanceGiftPercentages: () -> Unit = {},
  onSplitGiftPercentagesEqually: () -> Unit = {},
  onOpenGiftPlanner: () -> Unit = {},
  onQuickPrint: (() -> Unit)? = null,
  onOpenFinanceHub: (() -> Unit)? = null,
  onOpenFinanceForecast: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val recipesMap = recipes.associateBy { it.id }
  val currency = budget.currencySymbol.ifBlank { "$" }

  // 1. Exact integer-cents grocery rollups (Purchased vs Pending Cart vs Projected Total)
  val actualGrocerySpendCents = groceryItems
    .filter { it.isPurchased }
    .sumOf { if (it.actualCostCents > 0) it.actualCostCents else it.estimatedCostCents }

  val pendingCartCostCents = groceryItems
    .filter { !it.isPurchased }
    .sumOf { if (it.actualCostCents > 0) it.actualCostCents else it.estimatedCostCents }

  val projectedGroceryTotalCents = actualGrocerySpendCents + pendingCartCostCents

  // 2. Exact planned meals cost rollup with roundToInt() instead of integer truncation
  val plannedMealsCostCents = plannedMeals.sumOf { meal ->
    val recipe = meal.recipeId?.let { recipesMap[it] }
    if (recipe != null) {
      val servingScaleRatio = meal.servings.toDouble() / recipe.servings.coerceAtLeast(1).toDouble()
      (recipe.estimatedCostCents.toDouble() * servingScaleRatio).roundToInt()
    } else {
      0
    }
  }

  val totalPlannedServings = plannedMeals.sumOf { meal ->
    if (meal.recipeId != null && recipesMap.containsKey(meal.recipeId)) {
      meal.servings.coerceAtLeast(1)
    } else {
      0
    }
  }
  val weightedCostPerPlannedServingCents = if (totalPlannedServings > 0) {
    (plannedMealsCostCents.toDouble() / totalPlannedServings.toDouble()).roundToInt()
  } else {
    0
  }

  // 3. Waste financial loss & pantry value rollups
  val totalWasteLossCents = wasteRecords.sumOf { it.estimatedLossCents }
  val totalInStockInventoryValueCents = inventory
    .filter { it.quantity > 0.001 }
    .sumOf { it.priceCents.coerceAtLeast(0) }

  // 4. Weekly & Monthly budget variance calculations
  val weeklyCapCents = budget.weeklyBudgetCents.coerceAtLeast(1)
  val monthlyCapCents = budget.monthlyBudgetCents.coerceAtLeast(1)
  val remainingWeeklyAfterPurchasedCents = budget.weeklyBudgetCents - actualGrocerySpendCents
  val remainingWeeklyAfterCartCents = budget.weeklyBudgetCents - projectedGroceryTotalCents
  val remainingMonthlyAfterCartCents = budget.monthlyBudgetCents - projectedGroceryTotalCents

  val weeklyPurchasedRatio = (actualGrocerySpendCents.toFloat() / weeklyCapCents.toFloat()).coerceIn(0f, 1f)
  val weeklyProjectedRatio = (projectedGroceryTotalCents.toFloat() / weeklyCapCents.toFloat()).coerceIn(0f, 1f)
  val monthlyProjectedRatio = (projectedGroceryTotalCents.toFloat() / monthlyCapCents.toFloat()).coerceIn(0f, 1f)

  // 5. Dynamic Pantry-First Expiring & Leftover Savings Opportunity calculation
  val expiringOrLeftoverItems = inventory.filter { item ->
    item.quantity > 0.001 && (
      item.isLeftover ||
        (item.expirationDate.isNotBlank() &&
          (UnitConverter.daysBetweenDates(todayDate, item.expirationDate) ?: 999) <= 3)
      )
  }
  val potentialSavingsCents = expiringOrLeftoverItems.sumOf { it.priceCents.coerceAtLeast(0) }
  val expiringItemNamesSummary = expiringOrLeftoverItems
    .map { it.name }
    .distinct()
    .take(3)
    .joinToString(", ")

  // 6. Category Spend Breakdown (Purchased + Pending Cart grouped by InventoryCategory)
  val categorySpendBreakdown = groceryItems
    .groupBy { it.category }
    .map { (cat, items) ->
      val catTotalCents = items.sumOf { if (it.actualCostCents > 0) it.actualCostCents else it.estimatedCostCents }
      val catPurchasedCents = items
        .filter { it.isPurchased }
        .sumOf { if (it.actualCostCents > 0) it.actualCostCents else it.estimatedCostCents }
      Triple(cat, catTotalCents, catPurchasedCents)
    }
    .filter { it.second > 0 }
    .sortedByDescending { it.second }

  val metrics = com.example.familyos.ui.components.rememberResponsiveMetrics()
  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      com.example.familyos.ui.components.SanctuarySubScreenTopBar(
        title = "Food & Gift Budget",
        subtitle = "Weekly food spending & annual relationship gift shares",
        onBack = onBack,
        backTestTag = "budget_back_button",
        trailingContent = {
          if (onQuickPrint != null) {
            IconButton(
              onClick = onQuickPrint,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("budget_print_button")
            ) {
              Icon(
                imageVector = Icons.Filled.Print,
                contentDescription = "Print household budget summary",
                tint = MaterialTheme.colorScheme.primary
              )
            }
          }
        }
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
        // 1. Weekly & Monthly Budget Progress Card with Stacked Allocation Graph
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
                Text(
                  text = "Weekly Household Budget",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                  text = UnitConverter.formatPrice(budget.weeklyBudgetCents, currency),
                  style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FrauncesFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                  )
                )
              }

              Spacer(modifier = Modifier.height(10.dp))

              // Stacked Horizontal Allocation Bar Chart (Purchased + Pending Cart + Remaining Cap)
              val purchasedFraction = (actualGrocerySpendCents.toFloat() / weeklyCapCents.toFloat()).coerceIn(0f, 1f)
              val pendingFraction = (pendingCartCostCents.toFloat() / weeklyCapCents.toFloat())
                .coerceIn(0f, (1f - purchasedFraction).coerceAtLeast(0f))
              val remainingFraction = (1f - purchasedFraction - pendingFraction).coerceAtLeast(0f)

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(14.dp)
                  .clip(RoundedCornerShape(7.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant)
              ) {
                if (purchasedFraction > 0f) {
                  Box(
                    modifier = Modifier
                      .weight(purchasedFraction.coerceAtLeast(0.01f))
                      .fillMaxHeight()
                      .background(MintPrimary)
                  )
                }
                if (pendingFraction > 0f) {
                  Box(
                    modifier = Modifier
                      .weight(pendingFraction.coerceAtLeast(0.01f))
                      .fillMaxHeight()
                      .background(AmberAlert)
                  )
                }
                if (remainingFraction > 0f) {
                  Box(
                    modifier = Modifier
                      .weight(remainingFraction.coerceAtLeast(0.01f))
                      .fillMaxHeight()
                      .background(MaterialTheme.colorScheme.surfaceVariant)
                  )
                }
              }

              Spacer(modifier = Modifier.height(8.dp))
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                BudgetLegendDot(
                  color = MintPrimary,
                  label = "Bought: ${UnitConverter.formatPrice(actualGrocerySpendCents, currency)} (${(weeklyPurchasedRatio * 100).roundToInt()}%)"
                )
                BudgetLegendDot(
                  color = AmberAlert,
                  label = "In Cart: ${UnitConverter.formatPrice(pendingCartCostCents, currency)}"
                )
              }

              Spacer(modifier = Modifier.height(12.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column {
                  Text(
                    text = "Spent to Date (Purchased)",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                  Text(
                    text = UnitConverter.formatPrice(actualGrocerySpendCents, currency),
                    style = MaterialTheme.typography.titleLarge.copy(
                      fontFamily = FrauncesFontFamily,
                      fontWeight = FontWeight.Bold
                    )
                  )
                  Text(
                    text = "Projected w/ Cart: ${UnitConverter.formatPrice(projectedGroceryTotalCents, currency)}",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text = if (remainingWeeklyAfterCartCents >= 0) "Remaining Weekly Cap" else "Over Weekly Cap",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                  Text(
                    text = UnitConverter.formatPrice(remainingWeeklyAfterCartCents, currency),
                    style = MaterialTheme.typography.titleLarge.copy(
                      fontFamily = FrauncesFontFamily,
                      fontWeight = FontWeight.Bold,
                      color = if (remainingWeeklyAfterCartCents >= 0) MintPrimary else RoseAllergy
                    )
                  )
                  Text(
                    text = "Before Cart: ${UnitConverter.formatPrice(remainingWeeklyAfterPurchasedCents, currency)} left",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                  )
                }
              }

              Spacer(modifier = Modifier.height(12.dp))
              HorizontalDivider()
              Spacer(modifier = Modifier.height(10.dp))

              // Monthly Rollup Bar
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(2.dp)
              ) {
                Text(
                  text = "Monthly Cap (${UnitConverter.formatPrice(budget.monthlyBudgetCents, currency)})",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                  text = "${(monthlyProjectedRatio * 100).roundToInt()}% committed • ${UnitConverter.formatPrice(remainingMonthlyAfterCartCents, currency)} remaining",
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              LinearProgressIndicator(
                progress = { monthlyProjectedRatio },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(RoundedCornerShape(3.dp)),
                color = MaterialTheme.colorScheme.primary
              )
              if (onOpenFinanceHub != null || onOpenFinanceForecast != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  if (onOpenFinanceHub != null) {
                    OutlinedButton(
                      onClick = onOpenFinanceHub,
                      modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("budget_open_finance_btn")
                    ) {
                      Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = if (onOpenFinanceForecast != null) "Finance Hub" else "Open Finance Hub (Cash Flow & Check-Ins)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }
                  if (onOpenFinanceForecast != null) {
                    FilledTonalButton(
                      onClick = onOpenFinanceForecast,
                      modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("budget_open_finance_forecast_btn")
                    ) {
                      Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text("12-Mo Forecast", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                  }
                }
              }
            }
          }
        }

        // 1b. Annual Relationship Gift Budget & Allocation Breakdown
        if (giftBudgetPlan != null) {
          item(key = "annual_gift_budget_card") {
            var annualGiftCapDollars by remember(giftBudgetPlan.annualBudgetCents) {
              mutableStateOf((giftBudgetPlan.annualBudgetCents / 100.0).let {
                if (it % 1.0 == 0.0) it.toInt().toString() else String.format(Locale.US, "%.2f", it)
              })
            }
            val eligibleAllocations = remember(giftBudgetPlan.allocations) {
              giftBudgetPlan.allocations.filter { it.giftEligible }
            }
            val meterColor = when {
              giftBudgetPlan.isOverAllocated -> RoseAllergy
              giftBudgetPlan.isBalancedExact -> MintPrimary
              else -> AmberAlert
            }
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("budget_annual_gift_card"),
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                  ) {
                    Icon(
                      imageVector = Icons.Default.CardGiftcard,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(20.dp)
                    )
                    Column {
                      Text(
                        text = "Annual Relationship Gift Budget",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                      )
                      Text(
                        text = "${giftBudgetPlan.totalGiftsThisYear} planned gifts/yr across ${eligibleAllocations.size} people",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                      )
                    }
                  }
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = meterColor.copy(alpha = 0.14f)
                  ) {
                    Text(
                      text = when {
                        giftBudgetPlan.isBalancedExact -> "100% Balanced"
                        giftBudgetPlan.isOverAllocated -> "${CareOutreachHelper.formatPercentLabel(giftBudgetPlan.totalAllocatedPercent)}% (Over)"
                        else -> "${CareOutreachHelper.formatPercentLabel(giftBudgetPlan.totalAllocatedPercent)}% Allocated"
                      },
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                      color = meterColor,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                  }
                }

                LinearProgressIndicator(
                  progress = { (giftBudgetPlan.totalAllocatedPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                  color = meterColor
                )

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = "Allocated: ${CareOutreachHelper.formatGiftAmount(giftBudgetPlan.totalAllocatedCents, currency)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                  )
                  Text(
                    text = if (giftBudgetPlan.unallocatedCents >= 0) {
                      "Unallocated: ${CareOutreachHelper.formatGiftAmount(giftBudgetPlan.unallocatedCents, currency)}"
                    } else {
                      "Over by ${CareOutreachHelper.formatGiftAmount(abs(giftBudgetPlan.unallocatedCents), currency)}"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                      fontWeight = FontWeight.SemiBold,
                      color = if (giftBudgetPlan.unallocatedCents < 0) RoseAllergy else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  OutlinedTextField(
                    value = annualGiftCapDollars,
                    onValueChange = { annualGiftCapDollars = it },
                    label = { Text("Annual Gift Cap ($currency)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                      .weight(1f)
                      .testTag("budget_annual_gift_cap_input")
                  )
                  Button(
                    onClick = {
                      val cents = ((annualGiftCapDollars.toDoubleOrNull() ?: 0.0) * 100.0).roundToInt().coerceAtLeast(0)
                      onUpdateAnnualGiftBudget(cents)
                    },
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .testTag("budget_save_gift_cap_btn")
                  ) {
                    Text("Save Cap", fontWeight = FontWeight.Bold)
                  }
                }

                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  FilledTonalButton(
                    onClick = onOpenGiftPlanner,
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .testTag("budget_open_gift_planner_btn")
                  ) {
                    Text("Plan Gift Shares")
                  }
                  if (!giftBudgetPlan.isBalancedExact && eligibleAllocations.isNotEmpty()) {
                    Button(
                      onClick = onAutoBalanceGiftPercentages,
                      modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("budget_auto_balance_gifts_btn")
                    ) {
                      Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text("Auto-Balance 100%")
                    }
                  }
                  if (eligibleAllocations.isNotEmpty()) {
                    OutlinedButton(
                      onClick = onSplitGiftPercentagesEqually,
                      modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("budget_equal_split_gifts_btn")
                    ) {
                      Text("Equal Split")
                    }
                  }
                }

                if (eligibleAllocations.isNotEmpty()) {
                  HorizontalDivider()
                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    eligibleAllocations.take(8).forEach { alloc ->
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = alloc.displayName,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                          )
                          Text(
                            text = "${CareOutreachHelper.formatPercentLabel(alloc.sharePercent)}% share • ${alloc.yearlyGiftsCount} gift(s)/yr",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                          )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                          Text(
                            text = "${CareOutreachHelper.formatGiftAmount(alloc.perGiftAmountCents, currency)} / gift",
                            style = MaterialTheme.typography.bodySmall.copy(
                              fontWeight = FontWeight.ExtraBold,
                              color = MaterialTheme.colorScheme.primary
                            )
                          )
                          Text(
                            text = "${CareOutreachHelper.formatGiftAmount(alloc.annualGiftAllowanceCents, currency)} / yr",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // 2. Cost Analysis Grid (Planned Meals, Weighted Cost/Serving, Waste Loss, Pantry Stock Value)
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Card(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text(
                  text = "Planned Meals Cost",
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = UnitConverter.formatPrice(plannedMealsCostCents, currency),
                  style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FrauncesFontFamily,
                    fontWeight = FontWeight.Bold
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "${plannedMeals.size} meals • $totalPlannedServings servings (${UnitConverter.formatPrice(weightedCostPerPlannedServingCents, currency)}/srv)",
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
              }
            }

            Card(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Text(
                  text = "Waste Financial Loss",
                  style = MaterialTheme.typography.labelSmall.copy(color = RoseAllergy),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = UnitConverter.formatPrice(totalWasteLossCents, currency),
                  style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FrauncesFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = RoseAllergy
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "${wasteRecords.size} discarded • Pantry value: ${UnitConverter.formatPrice(totalInStockInventoryValueCents, currency)}",
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
              }
            }
          }
        }

        // 3. Grocery Spend by Category Chart / Graph
        if (categorySpendBreakdown.isNotEmpty()) {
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
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Grocery Spend by Category Chart",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                  )
                }
                Text(
                  text = "Proportional distribution of ${UnitConverter.formatPrice(projectedGroceryTotalCents, currency)} total cart value",
                  style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
                Spacer(modifier = Modifier.height(12.dp))

                val totalCatBase = projectedGroceryTotalCents.coerceAtLeast(1)
                for ((category, totalCents, boughtCents) in categorySpendBreakdown) {
                  val pct = ((totalCents.toDouble() / totalCatBase.toDouble()) * 100.0).roundToInt()
                  val barRatio = (totalCents.toFloat() / totalCatBase.toFloat()).coerceIn(0f, 1f)
                  Column(modifier = Modifier.padding(vertical = 5.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                      Text(
                        text = category.displayName,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                      )
                      Text(
                        text = "${UnitConverter.formatPrice(totalCents, currency)} ($pct% • ${UnitConverter.formatPrice(boughtCents, currency)} bought)",
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.primary
                        )
                      )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                      progress = { barRatio },
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                      color = if (boughtCents >= totalCents && totalCents > 0) MintPrimary else MaterialTheme.colorScheme.primary
                    )
                  }
                }
              }
            }
          }
        }

        // 4. Average Cost Per Serving Breakdown Chart
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Default.PieChart,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Cost per Serving Breakdown",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
              }
              Spacer(modifier = Modifier.height(10.dp))

              val maxPerServingCents = recipes
                .map { r ->
                  if (r.servings > 0) (r.estimatedCostCents.toDouble() / r.servings.toDouble()).roundToInt() else 0
                }
                .maxOrNull()
                ?.coerceAtLeast(1) ?: 1

              for (recipe in recipes.take(6)) {
                val costPerServingCents = if (recipe.servings > 0) {
                  (recipe.estimatedCostCents.toDouble() / recipe.servings.toDouble()).roundToInt()
                } else {
                  0
                }
                val barFraction = (costPerServingCents.toFloat() / maxPerServingCents.toFloat()).coerceIn(0f, 1f)
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text(
                      text = "${recipe.title} (${recipe.servings} srv • ${UnitConverter.formatPrice(recipe.estimatedCostCents, currency)})",
                      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "${UnitConverter.formatPrice(costPerServingCents, currency)} / serving",
                      style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                      )
                    )
                  }
                  Spacer(modifier = Modifier.height(3.dp))
                  LinearProgressIndicator(
                    progress = { barFraction },
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(5.dp)
                      .clip(RoundedCornerShape(3.dp)),
                    color = MintPrimary
                  )
                }
              }
            }
          }
        }

        // 5. Dynamic Smart Budget Savings Callout (Computed from actual expiring & leftover inventory)
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                Icons.Default.Savings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "Pantry-First Savings Opportunity",
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                  )
                )
                Text(
                  text = if (expiringOrLeftoverItems.isNotEmpty() && potentialSavingsCents > 0) {
                    "Cooking meals using your ${expiringOrLeftoverItems.size} expiring/leftover items ($expiringItemNamesSummary) will save an estimated ${UnitConverter.formatPrice(potentialSavingsCents, currency)} in avoided waste this week."
                  } else if (totalInStockInventoryValueCents > 0) {
                    "Your kitchen holds ${UnitConverter.formatPrice(totalInStockInventoryValueCents, currency)} in fresh inventory with zero items expiring in the next 3 days."
                  } else {
                    "Add item prices and expiration dates in Kitchen Inventory to track real-time pantry-first waste avoidance savings."
                  },
                  style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onPrimaryContainer)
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
private fun BudgetLegendDot(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(9.dp)
        .clip(CircleShape)
        .background(color)
    )
    Spacer(modifier = Modifier.width(5.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    )
  }
}
