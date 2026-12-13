package com.example.familyos.domain

import com.example.familyos.model.GroceryItem
import com.example.familyos.model.GroceryRestockReason
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.Recipe
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Deterministic Grocery Consolidation & Pantry Stock Deduction Engine.
 *
 * Formulas & Conditions:
 * 1. Recipe Portion Scaling:
 *    `servingRatio = meal.servings.toDouble() / recipe.servings.coerceAtLeast(1)`
 *    `scaledIngredientAmount = ingredient.amount * servingRatio`
 * 2. Ingredient Aggregation:
 *    Identical ingredients across planned un-served meals are summed in a common compatible unit
 *    via [UnitConverter.convert].
 * 3. Pantry & Refrigerator Stock Subtraction:
 *    Available stock (`quantity > 0`) for matching non-expired inventory items is converted to the
 *    target recipe unit and subtracted:
 *    `netNeeded = max(0.0, grossRequired - availableConvertedStock)`
 * 4. Low-Stock & Out-of-Stock Restock Calculation:
 *    - Out of Stock (`quantity <= 0.001`): `restockQty = max(minStockLevel, 1.0)`
 *    - Running Low (`0.001 < quantity <= minStockLevel`):
 *      `targetParLevel = max(minStockLevel * 2.0, minStockLevel + 1.0)`
 *      `restockQty = max(minStockLevel, targetParLevel - quantity)`
 */
object GroceryCalculator {

  private data class AggregatedRequirement(
    val displayName: String,
    var amount: Double,
    val unit: String,
    val mealTitles: MutableSet<String>
  )

  fun generateGroceryList(
    meals: List<PlannedMeal>,
    recipesMap: Map<String, Recipe>,
    inventory: List<InventoryItem>,
    existingGroceryItems: List<GroceryItem> = emptyList(),
    includeLowStockInventory: Boolean = true,
    addedByMemberName: String = "Household Member"
  ): List<GroceryItem> {
    val calculated = calculateRequiredGroceries(
      plannedMeals = meals,
      recipesMap = recipesMap,
      currentInventory = inventory,
      includeLowStockInventory = includeLowStockInventory,
      addedByMemberName = addedByMemberName
    )

    if (existingGroceryItems.isEmpty()) return calculated

    val existingByLowerName = existingGroceryItems.associateBy { it.name.trim().lowercase(Locale.US) }
    val merged = calculated.map { item ->
      val prev = existingByLowerName[item.name.trim().lowercase(Locale.US)]
      if (prev != null) {
        item.copy(
          id = prev.id,
          isPurchased = prev.isPurchased,
          actualCostCents = prev.actualCostCents,
          assignedMemberId = prev.assignedMemberId,
          assignedMemberName = prev.assignedMemberName,
          purchasedByMemberName = prev.purchasedByMemberName,
          itemPhotoUri = prev.itemPhotoUri.ifBlank { item.itemPhotoUri }
        )
      } else {
        item
      }
    }.toMutableList()

    // Preserve manual items already in the cart
    existingGroceryItems.filter { it.isManual }.forEach { manual ->
      val key = manual.name.trim().lowercase(Locale.US)
      if (merged.none { it.name.trim().lowercase(Locale.US) == key }) {
        merged.add(manual)
      }
    }

    return merged
  }

  fun buildLowAndOutOfStockGroceryItems(
    inventory: List<InventoryItem>,
    addedByMemberName: String = "Household Member"
  ): List<GroceryItem> {
    return inventory
      .filter { it.needsRestock }
      .map { inv ->
        val restockQty = if (inv.isOutOfStock) {
          inv.minStockLevel.coerceAtLeast(1.0)
        } else {
          val deficitToDoublePar = (inv.minStockLevel * 2.0 - inv.quantity).coerceAtLeast(inv.minStockLevel)
          ((deficitToDoublePar * 100.0).roundToLong() / 100.0).coerceAtLeast(1.0)
        }

        val reason = if (inv.isOutOfStock) {
          GroceryRestockReason.OUT_OF_STOCK
        } else {
          GroceryRestockReason.LOW_STOCK
        }

        val sourceLabel = if (inv.isOutOfStock) {
          "Ran Out (0 ${inv.unit} left in ${inv.location.displayName})"
        } else {
          "Running Low (${UnitConverter.formatQuantity(inv.quantity)} / ${UnitConverter.formatQuantity(inv.minStockLevel)} ${inv.unit})"
        }

        val estimatedRestockCostCents = if (inv.priceCents > 0) {
          inv.priceCents
        } else {
          estimateCostCents(inv.name, restockQty, inv.unit, inv.category, inv)
        }

        GroceryItem(
          id = "restock_${inv.id}",
          name = inv.name,
          category = inv.category,
          quantity = restockQty,
          unit = inv.unit,
          estimatedCostCents = estimatedRestockCostCents,
          actualCostCents = 0,
          isPurchased = false,
          isManual = false,
          sourceMealId = sourceLabel,
          addedByMemberName = addedByMemberName.ifBlank { inv.updatedByMemberName.ifBlank { "Household Member" } },
          restockReason = reason,
          currentStockSnapshot = inv.quantity,
          minStockSnapshot = inv.minStockLevel,
          storageLocationName = if (inv.subLocation.isNotBlank()) {
            "${inv.location.displayName} • ${inv.subLocation}"
          } else {
            inv.location.displayName
          },
          itemPhotoUri = inv.itemPhotoUri
        )
      }
      .sortedWith(
        compareBy<GroceryItem> {
          if (it.restockReason == GroceryRestockReason.OUT_OF_STOCK) 0 else 1
        }.thenBy { it.category.ordinal }.thenBy { it.name }
      )
  }

  fun calculateRequiredGroceries(
    plannedMeals: List<PlannedMeal>,
    recipesMap: Map<String, Recipe>,
    currentInventory: List<InventoryItem>,
    includeLowStockInventory: Boolean = true,
    addedByMemberName: String = "Household Member"
  ): List<GroceryItem> {
    // 1. Aggregate ingredients across all un-served planned meals
    val requiredMap = mutableMapOf<String, AggregatedRequirement>()

    for (meal in plannedMeals) {
      if (meal.prepStatus == PrepStatus.SERVED) continue
      val recipe = meal.recipeId?.let { recipesMap[it] } ?: continue
      val baseServings = recipe.servings.coerceAtLeast(1)
      val servingRatio = meal.servings.toDouble() / baseServings.toDouble()
      val mealLabel = meal.customTitle.ifBlank { recipe.title }

      for (ing in recipe.ingredients) {
        val scaledAmount = ing.amount * servingRatio
        if (scaledAmount <= 0.0001) continue
        val key = ing.name.trim().lowercase(Locale.US)
        val existing = requiredMap[key]
        if (existing == null) {
          requiredMap[key] = AggregatedRequirement(
            displayName = ing.name.trim(),
            amount = scaledAmount,
            unit = ing.unit.trim(),
            mealTitles = mutableSetOf(mealLabel)
          )
        } else {
          val converted = UnitConverter.convert(scaledAmount, ing.unit, existing.unit)
          if (converted != null) {
            existing.amount += converted
          } else {
            existing.amount += scaledAmount
          }
          existing.mealTitles.add(mealLabel)
        }
      }
    }

    // 2. Subtract available stock from Kitchen Inventory and emit Meal-Plan GroceryItems
    val resultList = mutableListOf<GroceryItem>()
    val coveredInventoryKeys = mutableSetOf<String>()

    for ((key, req) in requiredMap) {
      val matchingInv = currentInventory.find { inv ->
        val invKey = inv.name.trim().lowercase(Locale.US)
        invKey == key || invKey.contains(key) || key.contains(invKey)
      }

      var netNeededAmount = req.amount
      if (matchingInv != null && matchingInv.quantity > 0.001) {
        val invInReqUnit = UnitConverter.convert(matchingInv.quantity, matchingInv.unit, req.unit)
        netNeededAmount = if (invInReqUnit != null) {
          (req.amount - invInReqUnit).coerceAtLeast(0.0)
        } else {
          if (!matchingInv.needsRestock) 0.0 else req.amount
        }
        // If current stock covers the meal with surplus remaining, do not re-trigger low-stock restock for it
        if (netNeededAmount <= 0.01) {
          coveredInventoryKeys.add(matchingInv.name.trim().lowercase(Locale.US))
        }
      }

      if (netNeededAmount > 0.01) {
        val category = guessCategory(req.displayName)
        val roundedQty = ((netNeededAmount * 100.0).roundToLong() / 100.0).coerceAtLeast(0.1)
        val estCost = estimateCostCents(
          name = req.displayName,
          amount = roundedQty,
          unit = req.unit,
          category = category,
          referenceInventory = matchingInv
        )
        val isAlsoOut = matchingInv?.isOutOfStock == true
        val isAlsoLow = matchingInv?.isRunningLow == true
        val reason = when {
          isAlsoOut -> GroceryRestockReason.OUT_OF_STOCK
          isAlsoLow -> GroceryRestockReason.LOW_STOCK
          else -> GroceryRestockReason.MEAL_PLAN
        }

        if (matchingInv != null) {
          coveredInventoryKeys.add(matchingInv.name.trim().lowercase(Locale.US))
        }

        resultList.add(
          GroceryItem(
            id = "auto_${UUID.randomUUID()}",
            name = req.displayName,
            category = category,
            quantity = roundedQty,
            unit = req.unit,
            estimatedCostCents = estCost,
            actualCostCents = 0,
            isPurchased = false,
            isManual = false,
            sourceMealId = req.mealTitles.joinToString(", "),
            addedByMemberName = addedByMemberName,
            restockReason = reason,
            currentStockSnapshot = matchingInv?.quantity ?: 0.0,
            minStockSnapshot = matchingInv?.minStockLevel ?: 1.0,
            storageLocationName = matchingInv?.let {
              if (it.subLocation.isNotBlank()) "${it.location.displayName} • ${it.subLocation}"
              else it.location.displayName
            } ?: ""
          )
        )
      }
    }

    // 3. Automatically include Running-Low and Out-of-Stock Inventory Items not already in the list
    if (includeLowStockInventory) {
      val lowOrOutItems = buildLowAndOutOfStockGroceryItems(
        inventory = currentInventory,
        addedByMemberName = addedByMemberName
      )
      for (restockItem in lowOrOutItems) {
        val invKey = restockItem.name.trim().lowercase(Locale.US)
        val alreadyAdded = coveredInventoryKeys.contains(invKey) || resultList.any { existing ->
          val existKey = existing.name.trim().lowercase(Locale.US)
          existKey == invKey || existKey.contains(invKey) || invKey.contains(existKey)
        }
        if (!alreadyAdded) {
          resultList.add(restockItem)
        }
      }
    }

    return resultList.sortedWith(
      compareBy<GroceryItem> {
        when (it.restockReason) {
          GroceryRestockReason.OUT_OF_STOCK -> 0
          GroceryRestockReason.LOW_STOCK -> 1
          GroceryRestockReason.MEAL_PLAN -> 2
          GroceryRestockReason.MANUAL -> 3
        }
      }.thenBy { it.category.ordinal }.thenBy { it.name }
    )
  }

  fun guessCategory(ingredientName: String): InventoryCategory {
    val lower = ingredientName.lowercase(Locale.US)
    return when {
      listOf("chicken", "beef", "pork", "salmon", "fish", "shrimp", "steak", "turkey", "bacon").any { lower.contains(it) } ->
        InventoryCategory.MEAT_SEAFOOD
      listOf("milk", "cheese", "butter", "yogurt", "cream", "egg", "parmesan", "cheddar", "mozzarella").any { lower.contains(it) } ->
        InventoryCategory.DAIRY
      listOf("bread", "tortilla", "bagel", "bun", "roll", "pita", "croissant", "sourdough").any { lower.contains(it) } ->
        InventoryCategory.BAKERY
      listOf("frozen", "ice cream").any { lower.contains(it) } ->
        InventoryCategory.FROZEN
      listOf("oil", "salt", "pepper", "cumin", "paprika", "rosemary", "oregano", "garlic powder", "syrup", "sauce", "glaze", "vinegar", "honey", "spice").any { lower.contains(it) } ->
        InventoryCategory.SPICES_CONDIMENTS
      listOf("pasta", "rigatoni", "rice", "oat", "flour", "sugar", "bean", "canned", "crushed tomato", "broth", "stock", "quinoa").any { lower.contains(it) } ->
        InventoryCategory.PANTRY
      listOf("juice", "coffee", "tea", "soda", "water", "sparkling").any { lower.contains(it) } ->
        InventoryCategory.BEVERAGES
      else -> InventoryCategory.PRODUCE
    }
  }

  private fun estimateCostCents(
    name: String,
    amount: Double,
    unit: String,
    category: InventoryCategory,
    referenceInventory: InventoryItem? = null
  ): Int {
    if (referenceInventory != null && referenceInventory.priceCents > 0) {
      val refQty = referenceInventory.quantity.coerceAtLeast(referenceInventory.minStockLevel).coerceAtLeast(1.0)
      val convertedNeeded = UnitConverter.convert(amount, unit, referenceInventory.unit)
      if (convertedNeeded != null) {
        val ratio = (convertedNeeded / refQty).coerceIn(0.25, 4.0)
        return (referenceInventory.priceCents * ratio).roundToInt().coerceIn(75, 4500)
      }
    }

    val baseUnitCents = when (category) {
      InventoryCategory.MEAT_SEAFOOD -> 650
      InventoryCategory.DAIRY -> 350
      InventoryCategory.PRODUCE -> 175
      InventoryCategory.BAKERY -> 400
      InventoryCategory.PANTRY -> 250
      InventoryCategory.FROZEN -> 450
      InventoryCategory.SPICES_CONDIMENTS -> 150
      InventoryCategory.BEVERAGES -> 325
      InventoryCategory.OTHER -> 300
    }

    val normalizedUnit = unit.trim().lowercase(Locale.US)
    val quantityMultiplier = when {
      normalizedUnit in listOf("tbsp", "tsp", "clove", "cloves", "stalk", "stalks", "slice", "slices") -> 0.35
      normalizedUnit in listOf("oz", "fl oz") -> (amount / 8.0).coerceIn(0.35, 3.0)
      normalizedUnit in listOf("g", "ml") -> (amount / 250.0).coerceIn(0.35, 3.0)
      else -> amount.coerceIn(0.5, 4.0)
    }
    return (baseUnitCents * quantityMultiplier).roundToInt().coerceIn(99, 3500)
  }
}
