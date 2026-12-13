package com.example.familyos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.familyos.model.StorageLocation
import com.example.familyos.model.WardrobeItem
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptiveSageAccent
import java.util.UUID

// ============================================================================
// Screen 3: Meal Planner Glass Hero Card (Photo + Ingredients + Recipe Steps)
// ============================================================================

@Composable
fun MealPlannerGlassHeroSection(
  selectedDate: String,
  dayMeals: List<PlannedMeal>,
  recipes: List<Recipe>,
  onStartCooking: (Recipe, PlannedMeal?) -> Unit,
  onSelectRecipeDetail: (Recipe) -> Unit,
  onOpenGroceryList: () -> Unit = {},
  onOpenRemindersHub: () -> Unit = {},
  onQuickAddMeal: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val recipesMap = remember(recipes) { recipes.associateBy { it.id } }
  val featuredMeal = remember(dayMeals) {
    dayMeals.firstOrNull { it.mealType.name == "DINNER" } ?: dayMeals.firstOrNull()
  }
  val featuredRecipe = remember(featuredMeal, recipesMap, recipes) {
    featuredMeal?.recipeId?.let { recipesMap[it] } ?: recipes.firstOrNull()
  }
  var checkedIngredients by remember(featuredRecipe?.id) { mutableStateOf(setOf<String>()) }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    val bannerMsg = if (featuredMeal != null && featuredRecipe != null) {
      "Dinner Reminder: ${featuredMeal.mealType.displayName} (${featuredRecipe.title}) @ ${featuredMeal.servingTime}"
    } else {
      "Meal Reminder: Plan tonight's family meal & send ingredients to Shopping List"
    }
    DashboardReminderBanner(text = bannerMsg, onClick = onOpenRemindersHub)

    if (featuredRecipe != null) {
      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          RecipePhoto(
            title = featuredRecipe.title,
            photoUri = featuredRecipe.photoUri,
            recipeId = featuredRecipe.id,
            photoFileName = featuredRecipe.photoFileName,
            photoSource = featuredRecipe.photoSource,
            syncedPhotoData = featuredRecipe.syncedPhotoData,
            categoryBadge = featuredRecipe.category.displayName,
            modifier = Modifier
              .size(88.dp)
              .clip(RoundedCornerShape(16.dp))
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              SemanticStatusPill(
                text = featuredMeal?.let { "${it.mealType.displayName} • ${it.servingTime}" } ?: "Featured Recipe",
                tone = StatusPillTone.INFO
              )
              TextButton(
                onClick = onOpenGroceryList,
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Grocery List", style = MaterialTheme.typography.labelMedium)
              }
            }
            Text(
              text = featuredRecipe.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "${featuredRecipe.prepTimeMinutes + featuredRecipe.cookTimeMinutes} min • ${featuredRecipe.calories} cal • ${featuredMeal?.cookedByMemberName?.ifBlank { "Family Chef" } ?: "Saved"}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          // Checkable Ingredients Column
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Ingredients", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            featuredRecipe.ingredients.take(5).forEach { ing ->
              val checked = ing.name in checkedIngredients
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 36.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .clickable {
                    checkedIngredients = if (checked) checkedIngredients - ing.name else checkedIngredients + ing.name
                  }
                  .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                  contentDescription = null,
                  tint = if (checked) adaptiveSageAccent() else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = ing.name,
                  style = MaterialTheme.typography.bodySmall,
                  textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
          // Numbered Recipe Steps Column
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Recipe Steps", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            featuredRecipe.instructions.take(3).forEachIndexed { idx, step ->
              Text(
                text = "${idx + 1}. $step",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = { onStartCooking(featuredRecipe, featuredMeal) },
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .testTag("meal_hero_cook_btn")
          ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Cook Now", style = MaterialTheme.typography.labelLarge)
          }
          FilledTonalButton(
            onClick = { onSelectRecipeDetail(featuredRecipe) },
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
          ) {
            Text("Full Recipe", style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }
  }
}

// ============================================================================
// Screen 4: Shopping List Glass Estimated Cost, Quick Add & Donut Analytics
// ============================================================================

@Composable
fun ShoppingGlassCostAndQuickAddCard(
  groceryItems: List<GroceryItem>,
  onQuickSaveItem: (GroceryItem) -> Unit,
  modifier: Modifier = Modifier
) {
  var quickName by remember { mutableStateOf("") }
  val totalCents = groceryItems.sumOf { it.estimatedCostCents }
  val produceCents = groceryItems.filter { it.category == InventoryCategory.PRODUCE || it.category == InventoryCategory.MEAT_SEAFOOD }.sumOf { it.estimatedCostCents }
  val pantryCents = groceryItems.filter { it.category == InventoryCategory.PANTRY || it.category == InventoryCategory.DAIRY || it.category == InventoryCategory.BAKERY }.sumOf { it.estimatedCostCents }
  val otherCents = (totalCents - produceCents - pantryCents).coerceAtLeast(0)
  val denom = totalCents.coerceAtLeast(1).toFloat()

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text("Estimated Cost", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
          text = UnitConverter.formatPrice(totalCents),
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.primary
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      CostBreakdownRow("Fresh & Protein", produceCents, produceCents / denom, Color(0xFF4A66F5))
      Spacer(modifier = Modifier.height(4.dp))
      CostBreakdownRow("Pantry & Dairy", pantryCents, pantryCents / denom, Color(0xFF10B981))
      Spacer(modifier = Modifier.height(4.dp))
      CostBreakdownRow("Household & Other", otherCents, otherCents / denom, Color(0xFFF59E0B))
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedTextField(
          value = quickName,
          onValueChange = { quickName = it },
          placeholder = { Text("Quick add item...") },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("shopping_quick_add_input"),
          shape = RoundedCornerShape(14.dp)
        )
        Button(
          onClick = {
            if (quickName.isNotBlank()) {
              onQuickSaveItem(
                GroceryItem(
                  id = "groc_${UUID.randomUUID()}",
                  name = quickName.trim(),
                  category = InventoryCategory.PANTRY,
                  quantity = 1.0,
                  unit = "count",
                  estimatedCostCents = 499,
                  isManual = true
                )
              )
              quickName = ""
            }
          },
          enabled = quickName.isNotBlank(),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("shopping_quick_add_btn")
        ) {
          Icon(Icons.Filled.Add, contentDescription = "Quick add item")
        }
      }
    }
  }
}

@Composable
private fun CostBreakdownRow(label: String, cents: Int, ratio: Float, color: Color) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      modifier = Modifier.widthIn(min = 100.dp, max = 128.dp),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
    LinearProgressIndicator(
      progress = { ratio.coerceIn(0f, 1f) },
      color = color,
      trackColor = MaterialTheme.colorScheme.surfaceVariant,
      modifier = Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(999.dp))
    )
    Text(UnitConverter.formatPrice(cents), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
fun ShoppingGlassAnalyticsFooter(
  groceryItems: List<GroceryItem>,
  modifier: Modifier = Modifier
) {
  val palette = listOf(Color(0xFF4A66F5), Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEC4899), Color(0xFF8B5CF6))
  val slices = remember(groceryItems) {
    groceryItems.groupBy { it.category }.entries
      .sortedByDescending { it.value.size }
      .take(5)
      .mapIndexed { idx, (cat, items) ->
        DonutChartSlice(cat.displayName, items.size.toFloat(), palette[idx % palette.size])
      }
  }
  val unchecked = groceryItems.count { !it.isPurchased }
  val totalCents = groceryItems.sumOf { it.estimatedCostCents }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    DonutCategoryChart(
      title = "Grocery Categories",
      slices = slices,
      centerLabel = "${groceryItems.size}",
      centerSublabel = "Items"
    )
    GlassCard(modifier = Modifier.fillMaxWidth()) {
      Text("Shopping Insights", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "${groceryItems.size} items total • $unchecked unchecked • Est. Total: ${UnitConverter.formatPrice(totalCents)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

// ============================================================================
// Screen 6: Wardrobe Glass KPI Strip + Outfit Suggestions
// ============================================================================

@Composable
fun WardrobeGlassKpiAndPlannerBar(
  items: List<WardrobeItem>,
  onOpenOutfitPlanner: () -> Unit,
  modifier: Modifier = Modifier
) {
  val recentlyWorn = remember(items) { items.count { it.totalWearCount > 0 } }
  val unusedCount = remember(items) { items.count { it.totalWearCount == 0 } }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      KpiSummaryTile(
        title = "Clothing",
        primaryMetric = "${items.size}",
        secondaryMetric = "Total items",
        icon = Icons.Filled.Checkroom,
        accentColor = Color(0xFF4A66F5),
        modifier = Modifier.weight(1f)
      )
      KpiSummaryTile(
        title = "Worn",
        primaryMetric = "$recentlyWorn",
        secondaryMetric = "Active rotation",
        icon = Icons.Filled.Star,
        accentColor = Color(0xFFF59E0B),
        modifier = Modifier.weight(1f)
      )
      KpiSummaryTile(
        title = "Unused",
        primaryMetric = "$unusedCount",
        secondaryMetric = "Try styling",
        icon = Icons.Filled.Style,
        accentColor = Color(0xFFEC4899),
        modifier = Modifier.weight(1f),
        onClick = onOpenOutfitPlanner
      )
    }
    GlassCard(
      modifier = Modifier.fillMaxWidth(),
      cornerRadius = 16.dp,
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
      onClick = onOpenOutfitPlanner
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Weekly Outfit Planner", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text(
            text = "Plan looks by weather, occasion & clean garments",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        SemanticStatusPill(text = "Open Planner", tone = StatusPillTone.INFO)
      }
    }
  }
}

// ============================================================================
// Screen 7: Chores Per-Member Chore Boards (John / Karen / Sarah / Michael)
// ============================================================================

@Composable
fun ChoresPerMemberBoardsSection(
  chores: List<HouseholdChore>,
  familyMembers: List<FamilyMember>,
  onCompleteChore: (HouseholdChore) -> Unit,
  onAddChoreForMember: () -> Unit,
  modifier: Modifier = Modifier
) {
  if (familyMembers.isEmpty()) return
  val activeChores = remember(chores) { chores.filter { !it.isDeleted } }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = "Family Chore Boards",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      items(familyMembers, key = { it.id }) { member ->
        val memberChores = activeChores.filter { c ->
          c.assignedMemberId == member.id ||
            member.id in c.effectiveAssignedMemberIds ||
            c.assignedMemberName.equals(member.name, ignoreCase = true)
        }
        val doneCount = memberChores.count { it.status == ChoreStatus.COMPLETED }

        GlassCard(
          modifier = Modifier.width(210.dp),
          cornerRadius = 18.dp,
          contentPadding = PaddingValues(12.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            MemberAvatarDot(
              name = member.name,
              colorHex = member.avatarColorHex,
              size = 32.dp,
              photoUri = member.avatarPhotoUri
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(member.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
              Text("$doneCount of ${memberChores.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          if (memberChores.isEmpty()) {
            Text(
              text = "No chores assigned yet.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(vertical = 8.dp)
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              memberChores.take(3).forEach { chore ->
                val done = chore.status == ChoreStatus.COMPLETED
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onCompleteChore(chore) }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Checkbox(
                    checked = done,
                    onCheckedChange = { onCompleteChore(chore) }
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = chore.title,
                    style = MaterialTheme.typography.bodySmall,
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          FilledTonalButton(
            onClick = onAddChoreForMember,
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize(),
            contentPadding = PaddingValues(vertical = 8.dp)
          ) {
            Text("+ Add Chore", style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }
  }
}

// ============================================================================
// Screen 9: Inventory Usage Overview & Expense Insights Footer
// ============================================================================

@Composable
fun InventoryGlassAnalyticsFooter(
  inventory: List<InventoryItem>,
  foodBudget: FoodBudget = FoodBudget(),
  onSyncLowStockToCart: () -> Unit,
  modifier: Modifier = Modifier
) {
  val inStock = remember(inventory) { inventory.filter { it.quantity > 0.001 } }
  val lowAlerts = remember(inventory) { inventory.filter { it.needsRestock } }
  val totalValueCents = inStock.sumOf { it.priceCents.coerceAtLeast(0) }

  val perishables = inStock.filter { it.location == StorageLocation.REFRIGERATOR }
  val frozen = inStock.filter { it.location == StorageLocation.FREEZER }
  val dryGoods = inStock.filter { it.location == StorageLocation.PANTRY }
  val spicesOther = inStock.filter { it.location == StorageLocation.SPICE_RACK }

  val slices = listOf(
    DonutChartSlice("Perishables", perishables.size.toFloat().coerceAtLeast(0.1f), Color(0xFF4A66F5), "${perishables.size} items • ${UnitConverter.formatPrice(perishables.sumOf { it.priceCents })}"),
    DonutChartSlice("Frozen", frozen.size.toFloat(), Color(0xFF0EA5E9), "${frozen.size} items • ${UnitConverter.formatPrice(frozen.sumOf { it.priceCents })}"),
    DonutChartSlice("Dry Goods", dryGoods.size.toFloat(), Color(0xFF10B981), "${dryGoods.size} items • ${UnitConverter.formatPrice(dryGoods.sumOf { it.priceCents })}"),
    DonutChartSlice("Spices & Other", spicesOther.size.toFloat(), Color(0xFFF59E0B), "${spicesOther.size} items • ${UnitConverter.formatPrice(spicesOther.sumOf { it.priceCents })}")
  )

  val budgetRatio = (totalValueCents.toFloat() / foodBudget.monthlyBudgetCents.coerceAtLeast(100).toFloat()).coerceIn(0f, 1f)

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    // Restock Alerts Panel
    if (lowAlerts.isNotEmpty()) {
      GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = adaptiveHoneyAccent(), modifier = Modifier.size(18.dp))
            Text("Restock Alerts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          TextButton(
            onClick = onSyncLowStockToCart,
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Send to List")
          }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          lowAlerts.take(4).forEach { item ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(item.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
              SemanticStatusPill(
                text = if (item.isOutOfStock) "Ran Out!" else "Running Low!",
                tone = if (item.isOutOfStock) StatusPillTone.DANGER else StatusPillTone.WARNING
              )
            }
          }
        }
      }
    }

    // Usage Overview Segmented Bar Chart
    SegmentedUsageBarChart(
      title = "Usage Overview",
      totalLabel = UnitConverter.formatPrice(totalValueCents),
      slices = slices
    )

    // Expense Insights
    GlassCard(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text("Expense Insights", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        SemanticStatusPill("${(budgetRatio * 100).toInt()}% of budget", StatusPillTone.INFO)
      }
      Spacer(modifier = Modifier.height(8.dp))
      LinearProgressIndicator(
        progress = { budgetRatio },
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Stocked value ${UnitConverter.formatPrice(totalValueCents)} vs. ${UnitConverter.formatPrice(foodBudget.monthlyBudgetCents)} monthly budget",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}
