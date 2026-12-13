package com.example

import com.example.familyos.data.local.toEntity
import com.example.familyos.data.local.toModel
import com.example.familyos.domain.AiMealEngine
import com.example.familyos.domain.AllergySentinel
import com.example.familyos.domain.GroceryCalculator
import com.example.familyos.domain.UnitConverter
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.MealType
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.RecipeIngredient
import com.example.familyos.model.StorageLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MealPlanningLogicTest {

  @Test
  fun testUnitConverter_volumeAndWeight() {
    // 1 cup = 16 tbsp
    val tbspFromCup = UnitConverter.convert(1.0, "cup", "tbsp")
    assertNotNull(tbspFromCup)
    assertEquals(16.0, tbspFromCup!!, 0.1)

    // 1 lb = 16 oz
    val ozFromLb = UnitConverter.convert(1.0, "lb", "oz")
    assertNotNull(ozFromLb)
    assertEquals(16.0, ozFromLb!!, 0.1)

    // Incompatible units return null
    val invalid = UnitConverter.convert(1.0, "cup", "lb")
    assertEquals(null, invalid)
  }

  @Test
  fun testAllergySentinel_identifiesAllergenConflict() {
    val peanutAllergicMember = FamilyMember(
      id = "mem_1",
      name = "Leo",
      role = "Child",
      allergies = listOf("Peanuts")
    )

    val safeRecipe = Recipe(
      id = "rec_safe",
      title = "Grilled Salmon with Asparagus",
      description = "Fresh salmon fillets with lemon and garlic",
      category = RecipeCategory.DINNER,
      prepTimeMinutes = 10,
      cookTimeMinutes = 15,
      servings = 4,
      ingredients = listOf(
        RecipeIngredient("Salmon", 1.5, "lbs"),
        RecipeIngredient("Asparagus", 1.0, "bunch"),
        RecipeIngredient("Olive Oil", 2.0, "tbsp")
      )
    )

    val conflictRecipe = Recipe(
      id = "rec_danger",
      title = "Thai Peanut Chicken Satay",
      description = "Chicken skewers with creamy peanut butter sauce",
      category = RecipeCategory.DINNER,
      prepTimeMinutes = 15,
      cookTimeMinutes = 15,
      servings = 4,
      ingredients = listOf(
        RecipeIngredient("Chicken", 1.0, "lb"),
        RecipeIngredient("Peanut Butter", 0.5, "cup")
      ),
      tags = listOf("Peanut")
    )

    val safeResult = AllergySentinel.checkRecipe(safeRecipe, listOf(peanutAllergicMember))
    assertFalse(safeResult.hasConflict)

    val conflictResult = AllergySentinel.checkRecipe(conflictRecipe, listOf(peanutAllergicMember))
    assertTrue(conflictResult.hasConflict)
    assertTrue(conflictResult.conflictingMemberNames.contains("Leo"))
  }

  @Test
  fun testGroceryCalculator_consolidatesAndSubtractsInventory() {
    val recipeA = Recipe(
      id = "rec_a",
      title = "Recipe A",
      description = "Test A",
      category = RecipeCategory.DINNER,
      prepTimeMinutes = 10,
      cookTimeMinutes = 10,
      servings = 4,
      ingredients = listOf(
        RecipeIngredient("Olive Oil", 2.0, "tbsp"),
        RecipeIngredient("Chicken", 2.0, "lbs")
      )
    )

    val plannedMeals = listOf(
      PlannedMeal(
        id = "meal_1",
        dateString = "2026-11-10",
        mealType = MealType.DINNER,
        recipeId = "rec_a",
        servings = 4
      )
    )

    // Current stock: 1 lb chicken available
    val inventory = listOf(
      InventoryItem(
        id = "inv_1",
        name = "Chicken",
        category = InventoryCategory.MEAT_SEAFOOD,
        location = StorageLocation.REFRIGERATOR,
        quantity = 1.0,
        unit = "lbs"
      ),
      InventoryItem(
        id = "inv_2",
        name = "Olive Oil",
        category = InventoryCategory.PANTRY,
        location = StorageLocation.PANTRY,
        quantity = 1.0,
        unit = "cup" // 1 cup = 16 tbsp > 2 tbsp required
      )
    )

    val neededGroceries = GroceryCalculator.generateGroceryList(
      meals = plannedMeals,
      recipesMap = mapOf("rec_a" to recipeA),
      inventory = inventory,
      existingGroceryItems = emptyList()
    )

    // Should only need 1.0 lb chicken (2 needed - 1 in stock). Olive oil has enough in stock!
    val chickenItem = neededGroceries.find { it.name.contains("Chicken", ignoreCase = true) }
    assertNotNull(chickenItem)
    assertEquals(1.0, chickenItem!!.quantity, 0.01)

    val oilItem = neededGroceries.find { it.name.contains("Olive Oil", ignoreCase = true) }
    assertEquals(null, oilItem)
  }

  @Test
  fun testAiMealEngine_filtersOutAllergens() {
    val peanutMember = FamilyMember(
      id = "m1",
      name = "Child",
      role = "Child",
      allergies = listOf("Peanuts")
    )

    val recipes = listOf(
      Recipe(
        id = "r1",
        title = "Peanut Butter Noodles",
        description = "Contains peanut butter",
        category = RecipeCategory.DINNER,
        prepTimeMinutes = 10,
        cookTimeMinutes = 10,
        servings = 2,
        ingredients = listOf(RecipeIngredient("Peanut Butter", 0.5, "cup"))
      ),
      Recipe(
        id = "r2",
        title = "Steamed Rice and Veggies",
        description = "Allergen free",
        category = RecipeCategory.DINNER,
        prepTimeMinutes = 10,
        cookTimeMinutes = 15,
        servings = 2,
        ingredients = listOf(RecipeIngredient("Rice", 1.0, "cup"))
      )
    )

    val recommendations = AiMealEngine.generateSmartMealPlan(
      recipes = recipes,
      inventory = emptyList(),
      members = listOf(peanutMember),
      budgetRemainingCents = 5000
    )

    assertTrue(recommendations.none { it.recipe.id == "r1" })
    assertTrue(recommendations.any { it.recipe.id == "r2" })
  }

  @Test
  fun testRecipeCardPrinter_qrPayloadsAndMatrix() {
    val teriyaki = Recipe(
      id = "rec_0",
      title = "Teriyaki chicken stir-fry",
      description = "Glossy teriyaki chicken with bok choy and brown rice",
      category = RecipeCategory.DINNER,
      prepTimeMinutes = 15,
      cookTimeMinutes = 15,
      servings = 4,
      ingredients = listOf(RecipeIngredient("Chicken Breasts", 1.25, "lbs")),
      instructions = listOf("Whisk teriyaki glaze.", "Stir-fry chicken and bok choy.")
    )

    val recipeQr = com.example.familyos.domain.RecipeCardPrinter.buildRecipeQrPayload(teriyaki)
    val instructionsQr = com.example.familyos.domain.RecipeCardPrinter.buildInstructionsQrPayload(teriyaki)

    assertTrue(recipeQr.startsWith("familyos://recipe/rec_0"))
    assertTrue(instructionsQr.startsWith("familyos://instructions/rec_0"))

    val matrix = com.example.familyos.domain.RecipeCardPrinter.generateQrMatrix(recipeQr, 29)
    assertEquals(29, matrix.size)
    assertEquals(29, matrix[0].size)
    // Top-left finder pattern corner should be dark (true)
    assertTrue(matrix[0][0])

    val parsedRecipe = com.example.familyos.domain.RecipeCardPrinter.parseQrPayload(recipeQr, listOf(teriyaki))
    assertNotNull(parsedRecipe)
    assertEquals("rec_0", parsedRecipe!!.first.id)
    assertEquals(com.example.familyos.domain.ScannedQrTargetType.RECIPE_OVERVIEW, parsedRecipe.second)

    val parsedInstructions = com.example.familyos.domain.RecipeCardPrinter.parseQrPayload(instructionsQr, listOf(teriyaki))
    assertNotNull(parsedInstructions)
    assertEquals("rec_0", parsedInstructions!!.first.id)
    assertEquals(com.example.familyos.domain.ScannedQrTargetType.COOKING_INSTRUCTIONS, parsedInstructions.second)

    // Verify App-to-App Online Reconstruction when scanning a QR code on another device (empty local list)
    val remoteParsed = com.example.familyos.domain.RecipeCardPrinter.parseQrPayload(instructionsQr, emptyList())
    assertNotNull(remoteParsed)
    assertEquals("rec_0", remoteParsed!!.first.id)
    assertEquals("Teriyaki chicken stir-fry", remoteParsed.first.title)
    assertEquals(1, remoteParsed.first.ingredients.size)
    assertEquals("Chicken Breasts", remoteParsed.first.ingredients[0].name)
    assertEquals(1.25, remoteParsed.first.ingredients[0].amount, 0.01)
    assertEquals("lbs", remoteParsed.first.ingredients[0].unit)
    assertEquals(2, remoteParsed.first.instructions.size)
    assertEquals(com.example.familyos.domain.ScannedQrTargetType.COOKING_INSTRUCTIONS, remoteParsed.second)
  }

  @Test
  fun testPortraitA4_47mmCalibration_and_ScheduleBuilders() {
    assertEquals(210.0f, com.example.familyos.domain.RecipeCardPrinter.A4_PORTRAIT_WIDTH_MM, 0.01f)
    assertEquals(297.0f, com.example.familyos.domain.RecipeCardPrinter.A4_PORTRAIT_HEIGHT_MM, 0.01f)
    assertEquals(47.6f, com.example.familyos.domain.RecipeCardPrinter.CARD_WIDTH_MM, 0.01f)
    assertEquals(47.6f, com.example.familyos.domain.RecipeCardPrinter.CARD_HEIGHT_MM, 0.01f)

    // 47.6 mm in points = (47.6 / 25.4) * 72 = 134.929 pt
    val cardPt = com.example.familyos.domain.RecipeCardPrinter.mmToPoints(47.6f)
    assertEquals(134.93f, cardPt, 0.05f)

    // 4 columns x 47.6 mm = 190.4 mm <= 210.0 mm Portrait A4 width
    assertTrue(4 * com.example.familyos.domain.RecipeCardPrinter.CARD_WIDTH_MM <= com.example.familyos.domain.RecipeCardPrinter.A4_PORTRAIT_WIDTH_MM)
    // 5 rows x 47.6 mm = 238.0 mm <= 297.0 mm Portrait A4 height
    assertTrue(5 * com.example.familyos.domain.RecipeCardPrinter.CARD_HEIGHT_MM <= com.example.familyos.domain.RecipeCardPrinter.A4_PORTRAIT_HEIGHT_MM)

    // Weekly (7 days) and Monthly (28 days) schedule builders
    val weekDates = com.example.familyos.domain.FamilyDocumentPrinter.buildWeekDates("2026-11-11")
    assertEquals(7, weekDates.size)
    assertEquals("2026-11-11", weekDates.first().first)

    val monthDates = com.example.familyos.domain.FamilyDocumentPrinter.buildMonthDates("2026-11-11")
    assertEquals(28, monthDates.size)
  }

  @Test
  fun testGoogleCalendarAndSmartNotificationReminders() {
    val recipe = Recipe(
      id = "rec_0",
      title = "Teriyaki chicken stir-fry",
      description = "Glossy teriyaki chicken",
      category = RecipeCategory.DINNER,
      prepTimeMinutes = 15,
      cookTimeMinutes = 20, // Total 35 min prep+cook
      servings = 4,
      ingredients = listOf(RecipeIngredient("Chicken Breasts", 1.25, "lbs"))
    )

    val meal = PlannedMeal(
      id = "meal_cal_1",
      dateString = "2026-11-15",
      mealType = MealType.DINNER,
      recipeId = "rec_0",
      customTitle = "Teriyaki chicken stir-fry",
      servings = 4,
      servingTime = "18:30",
      reminderLeadMinutes = 30
    )

    val timing = com.example.familyos.domain.GoogleCalendarConnector.calculateMealTiming(meal, recipe)
    // Serving at 18:30, 35m prep+cook -> Prep starts at 17:55, 30m lead -> Reminder at 17:25
    assertEquals("18:30", timing.servingTimeFormatted)
    assertEquals("17:55", timing.prepStartTimeFormatted)
    assertEquals("17:25", timing.reminderTimeFormatted)
    assertEquals(35, timing.totalPrepAndCookMinutes)
    assertEquals(30, timing.leadMinutes)

    val calDescription = com.example.familyos.domain.GoogleCalendarConnector.buildMealCalendarDescription(
      meal = meal,
      recipe = recipe,
      assignedCookName = "Emma"
    )
    assertTrue(calDescription.contains("Teriyaki chicken stir-fry"))
    assertTrue(calDescription.contains("familyos://cookbook/rec_0"))
    assertFalse(calDescription.contains("familyos://instructions/rec_0"))
    assertTrue(calDescription.contains("Chicken Breasts"))

    // Custom meal without a linked recipe should link to the main Cookbook library
    val customMeal = PlannedMeal(
      id = "meal_cal_custom",
      dateString = "2026-11-16",
      mealType = MealType.LUNCH,
      recipeId = null,
      customTitle = "Leftovers Picnic",
      servings = 3,
      servingTime = "12:30",
      reminderLeadMinutes = 15
    )
    val customDescription = com.example.familyos.domain.GoogleCalendarConnector.buildMealCalendarDescription(
      meal = customMeal,
      recipe = null,
      assignedCookName = null
    )
    assertTrue(customDescription.contains("familyos://cookbook"))
    assertEquals("familyos://cookbook/rec_0", com.example.familyos.domain.GoogleCalendarConnector.buildMealCookbookDeepLink(recipe))
    assertEquals("familyos://cookbook", com.example.familyos.domain.GoogleCalendarConnector.buildMealCookbookDeepLink(null))

    // Cookbook deep-link parser checks
    assertEquals("rec_0", com.example.familyos.domain.GoogleCalendarConnector.extractCookbookRecipeId("familyos://cookbook/rec_0"))
    assertEquals("rec_0", com.example.familyos.domain.GoogleCalendarConnector.extractCookbookRecipeId("familyos://cookbook/rec_0?from=notif"))
    assertEquals("", com.example.familyos.domain.GoogleCalendarConnector.extractCookbookRecipeId("familyos://cookbook"))
    assertEquals("", com.example.familyos.domain.GoogleCalendarConnector.extractCookbookRecipeId("familyos://cookbook/"))
    assertNull(com.example.familyos.domain.GoogleCalendarConnector.extractCookbookRecipeId("familyos://instructions/rec_0"))
    assertNull(com.example.familyos.domain.GoogleCalendarConnector.extractCookbookRecipeId("familyos://reminders"))

    val settings = com.example.familyos.model.ReminderSettings(
      mealRemindersEnabled = true,
      expiryAlertsEnabled = true,
      groceryRemindersEnabled = true
    )
    val queue = com.example.familyos.domain.GoogleCalendarConnector.buildUpcomingRemindersQueue(
      plannedMeals = listOf(meal),
      recipesMap = mapOf("rec_0" to recipe),
      inventory = emptyList(),
      groceryItems = emptyList(),
      settings = settings
    )
    assertEquals(1, queue.size)
    assertEquals(com.example.familyos.model.ReminderCategory.MEAL_PREP, queue.first().category)
    assertEquals(30, queue.first().leadMinutes)
  }

  @Test
  fun testVisualFoodInventoryDatabase_photosAndShelfSpots() {
    val item = InventoryItem(
      id = "inv_visual_1",
      name = "Organic Greek Yogurt",
      category = InventoryCategory.DAIRY,
      location = StorageLocation.REFRIGERATOR,
      subLocation = "Top Shelf • Dairy Zone",
      quantity = 2.0,
      unit = "tubs",
      expirationDate = "2026-11-20",
      itemPhotoUri = "/data/user/0/com.example/files/inventory_photos/item_yogurt.jpg",
      locationPhotoUri = "/data/user/0/com.example/files/inventory_photos/loc_fridge_top.jpg",
      notes = "Plain whole milk yogurt for breakfast parfaits"
    )

    assertEquals("Top Shelf • Dairy Zone", item.subLocation)
    assertTrue(item.itemPhotoUri.endsWith("item_yogurt.jpg"))
    assertTrue(item.locationPhotoUri.endsWith("loc_fridge_top.jpg"))
    assertTrue(item.notes.contains("parfaits"))

    val fridgeSpots = com.example.familyos.domain.FoodPhotoProvider.getSuggestedShelfSpots(StorageLocation.REFRIGERATOR)
    assertTrue(fridgeSpots.contains("Top Glass Shelf"))
    assertTrue(fridgeSpots.contains("Bottom Chiller Drawer"))

    val pantrySpots = com.example.familyos.domain.FoodPhotoProvider.getSuggestedShelfSpots(StorageLocation.PANTRY)
    assertTrue(pantrySpots.contains("Shelf 2 • Dry Goods Bin A"))

    val locationPhotoUrl = com.example.familyos.domain.FoodPhotoProvider.getStorageLocationPhotoUrl(
      StorageLocation.REFRIGERATOR
    )
    assertTrue(locationPhotoUrl.startsWith("https://images.unsplash.com/"))
  }

  @Test
  fun testMealBoardCardStyle_serializationAndCategoryColorResolution() {
    val autoStyle = com.example.familyos.model.MealBoardCardStyle(
      preset = com.example.familyos.model.CardThemePreset.AUTO_CATEGORY,
      patternStyle = com.example.familyos.model.CardPatternStyle.BOTANICAL,
      borderStyle = com.example.familyos.model.CardBorderStyle.DOUBLE_CREST,
      layoutStyle = com.example.familyos.model.CardLayoutStyle.CLASSIC_CIRCULAR,
      fontStyle = com.example.familyos.model.CardFontStyle.SERIF_EDITORIAL,
      monogram = "E&M"
    )

    // Breakfast -> Saffron Sunrise (#9A5B13), Lunch -> Sage Garden (#3B6247), Dinner -> Botanical Teal (#2B5B5E)
    val breakfastColors = autoStyle.resolveColors(
      category = RecipeCategory.BREAKFAST,
      mealType = MealType.BREAKFAST
    )
    assertEquals("#9A5B13", breakfastColors.primaryBgHex)

    val lunchColors = autoStyle.resolveColors(
      category = RecipeCategory.LUNCH,
      mealType = MealType.LUNCH
    )
    assertEquals("#3B6247", lunchColors.primaryBgHex)

    val dinnerColors = autoStyle.resolveColors(
      category = RecipeCategory.DINNER,
      mealType = MealType.DINNER
    )
    assertEquals("#2B5B5E", dinnerColors.primaryBgHex)

    // Custom style with custom hex overrides and monogram crest
    val customStyle = com.example.familyos.model.MealBoardCardStyle(
      preset = com.example.familyos.model.CardThemePreset.BERRY_PLUM,
      primaryBgHex = "#6B2446",
      bannerBgHex = "#3E1126",
      accentBadgeHex = "#F48FB1",
      notePaperHex = "#FCE4EC",
      patternStyle = com.example.familyos.model.CardPatternStyle.GEOMETRIC,
      borderStyle = com.example.familyos.model.CardBorderStyle.STITCHED_DASHED,
      layoutStyle = com.example.familyos.model.CardLayoutStyle.ROUNDED_FRAME,
      fontStyle = com.example.familyos.model.CardFontStyle.SCRIPT_BISTRO,
      monogram = "K&L"
    )

    val serialized = customStyle.serialize()
    val deserialized = com.example.familyos.model.MealBoardCardStyle.deserialize(serialized)

    assertEquals(com.example.familyos.model.CardThemePreset.BERRY_PLUM, deserialized.preset)
    assertEquals("#6B2446", deserialized.primaryBgHex)
    assertEquals("#3E1126", deserialized.bannerBgHex)
    assertEquals("#F48FB1", deserialized.accentBadgeHex)
    assertEquals("#FCE4EC", deserialized.notePaperHex)
    assertEquals(com.example.familyos.model.CardPatternStyle.GEOMETRIC, deserialized.patternStyle)
    assertEquals(com.example.familyos.model.CardBorderStyle.STITCHED_DASHED, deserialized.borderStyle)
    assertEquals(com.example.familyos.model.CardLayoutStyle.ROUNDED_FRAME, deserialized.layoutStyle)
    assertEquals(com.example.familyos.model.CardFontStyle.SCRIPT_BISTRO, deserialized.fontStyle)
    assertEquals("K&L", deserialized.monogram)
  }

  @Test
  fun testLowStockAndOutOfStockShoppingList_generationAndMultiUserAttribution() {
    val inventory = listOf(
      InventoryItem(
        id = "inv_milk",
        name = "Organic Whole Milk",
        category = InventoryCategory.DAIRY,
        location = StorageLocation.REFRIGERATOR,
        subLocation = "Right Door Gallon Bin",
        quantity = 0.0,
        unit = "gallon",
        minStockLevel = 1.0,
        priceCents = 499,
        updatedByMemberName = "Sarah"
      ),
      InventoryItem(
        id = "inv_bread",
        name = "Artisan Sourdough Bread",
        category = InventoryCategory.BAKERY,
        location = StorageLocation.PANTRY,
        subLocation = "Top Shelf • Bread Box",
        quantity = 0.5,
        unit = "loaf",
        minStockLevel = 1.0,
        priceCents = 549,
        updatedByMemberName = "Mark"
      ),
      InventoryItem(
        id = "inv_rice",
        name = "Jasmine Rice",
        category = InventoryCategory.PANTRY,
        location = StorageLocation.PANTRY,
        quantity = 5.0,
        unit = "lbs",
        minStockLevel = 2.0,
        priceCents = 699
      )
    )

    assertTrue(inventory[0].isOutOfStock)
    assertTrue(inventory[0].needsRestock)
    assertFalse(inventory[1].isOutOfStock)
    assertTrue(inventory[1].isRunningLow)
    assertTrue(inventory[1].needsRestock)
    assertFalse(inventory[2].needsRestock)

    val restockGroceries = GroceryCalculator.buildLowAndOutOfStockGroceryItems(
      inventory = inventory,
      addedByMemberName = "Sarah"
    )
    assertEquals(2, restockGroceries.size)

    val milkGrocery = restockGroceries.find { it.name.contains("Milk") }
    assertNotNull(milkGrocery)
    assertEquals(com.example.familyos.model.GroceryRestockReason.OUT_OF_STOCK, milkGrocery!!.restockReason)
    assertEquals("RAN OUT", milkGrocery.restockReason.badgeLabel)
    assertEquals(499, milkGrocery.estimatedCostCents)
    assertTrue(milkGrocery.storageLocationName.contains("Right Door Gallon Bin"))

    val breadGrocery = restockGroceries.find { it.name.contains("Bread") }
    assertNotNull(breadGrocery)
    assertEquals(com.example.familyos.model.GroceryRestockReason.LOW_STOCK, breadGrocery!!.restockReason)
    assertEquals("LOW STOCK", breadGrocery.restockReason.badgeLabel)
    assertEquals("Sarah", breadGrocery.addedByMemberName)
  }

  @Test
  fun testAppSettings_and_SettingsSubmenuTabs() {
    val defaultSettings = com.example.familyos.model.AppSettings()
    assertEquals(com.example.familyos.model.ThemeModePreference.SYSTEM, defaultSettings.themeMode)
    assertEquals(com.example.familyos.model.MeasurementSystemPreference.IMPERIAL, defaultSettings.measurementSystem)
    assertEquals("$", defaultSettings.currencySymbol)
    assertEquals(1.0f, defaultSettings.fontScaleMultiplier, 0.01f)
    assertEquals(1.0, defaultSettings.defaultMinStockLevel, 0.01)

    val updatedSettings = defaultSettings.copy(
      themeMode = com.example.familyos.model.ThemeModePreference.DARK,
      measurementSystem = com.example.familyos.model.MeasurementSystemPreference.METRIC,
      currencySymbol = "€",
      fontScaleMultiplier = 1.15f,
      defaultMinStockLevel = 2.0,
      defaultCardStyle = defaultSettings.defaultCardStyle.copy(monogram = "M&J")
    )
    assertEquals(com.example.familyos.model.ThemeModePreference.DARK, updatedSettings.themeMode)
    assertEquals(com.example.familyos.model.MeasurementSystemPreference.METRIC, updatedSettings.measurementSystem)
    assertEquals("€", updatedSettings.currencySymbol)
    assertEquals(1.15f, updatedSettings.fontScaleMultiplier, 0.01f)
    assertEquals(2.0, updatedSettings.defaultMinStockLevel, 0.01)
    assertEquals("M&J", updatedSettings.defaultCardStyle.monogram)

    assertEquals(7, com.example.familyos.model.SettingsSubmenuTab.entries.size)
    assertTrue(
      com.example.familyos.model.SettingsSubmenuTab.entries.contains(
        com.example.familyos.model.SettingsSubmenuTab.SPACES_RULES
      )
    )
    assertTrue(
      com.example.familyos.model.SettingsSubmenuTab.entries.contains(
        com.example.familyos.model.SettingsSubmenuTab.PLAY_STORE_READY
      )
    )
  }

  @Test
  fun testShoppingListPrintGrouping_byRecipeAndUrgency() {
    val mealPlanItem = com.example.familyos.model.GroceryItem(
      id = "g_meal_1",
      name = "Salmon Fillets",
      category = InventoryCategory.MEAT_SEAFOOD,
      quantity = 1.5,
      unit = "lbs",
      estimatedCostCents = 1499,
      sourceMealId = "Creamy Garlic Tuscan Salmon",
      restockReason = com.example.familyos.model.GroceryRestockReason.MEAL_PLAN
    )

    val ranOutItem = com.example.familyos.model.GroceryItem(
      id = "g_out_1",
      name = "Organic Whole Milk",
      category = InventoryCategory.DAIRY,
      quantity = 1.0,
      unit = "gallon",
      estimatedCostCents = 499,
      sourceMealId = "Ran Out (0 gallon left in Refrigerator)",
      restockReason = com.example.familyos.model.GroceryRestockReason.OUT_OF_STOCK
    )

    val recipeGroup = com.example.familyos.domain.FamilyDocumentPrinter.resolveRecipeGroupLabel(mealPlanItem)
    assertEquals("RECIPE: Creamy Garlic Tuscan Salmon", recipeGroup)

    val urgentGroup = com.example.familyos.domain.FamilyDocumentPrinter.resolveRecipeGroupLabel(ranOutItem)
    assertTrue(urgentGroup.contains("RAN OUT"))
  }

  @Test
  fun testUniversalRecipeImporter_qrTextAndStructuredJson() {
    val rawText = """
      Creamy Garlic Lemon Chicken
      Quick weeknight skillet chicken in a bright lemon garlic cream sauce.
      Ingredients:
      1.5 lbs Chicken Breasts
      3 cloves Garlic
      0.75 cup Heavy Cream
      2 tbsp Olive Oil
      Instructions:
      1. Season chicken breasts and sear in olive oil for 5 minutes per side.
      2. Add minced garlic, lemon juice, and heavy cream and simmer until glossy.
    """.trimIndent()

    val parsedDeterministic = com.example.familyos.domain.RecipeImportEngine.parseRawRecipeTextDeterministic(
      rawText = rawText,
      sourceType = com.example.familyos.model.RecipeImportSource.PASTED_TEXT
    )
    assertEquals("Creamy Garlic Lemon Chicken", parsedDeterministic.title)
    assertTrue(parsedDeterministic.ingredients.isNotEmpty())
    assertTrue(parsedDeterministic.instructions.size >= 2)

    // Test Gemini structured JSON schema parser
    val geminiJson = """
      {
        "title": "YouTube Crispy Honey Garlic Tofu",
        "description": "Crispy pan-seared tofu tossed in a sticky honey garlic glaze.",
        "category": "DINNER",
        "prepTimeMinutes": 12,
        "cookTimeMinutes": 15,
        "servings": 4,
        "caloriesPerServing": 410,
        "proteinGrams": 22,
        "carbsGrams": 44,
        "fatGrams": 16,
        "estimatedCostCents": 1150,
        "ingredients": [
          {"name": "Firm Tofu", "amount": 16.0, "unit": "oz"},
          {"name": "Honey", "amount": 3.0, "unit": "tbsp"}
        ],
        "instructions": [
          "Press and cube firm tofu, then coat lightly with cornstarch.",
          "Pan-sear until golden and toss in honey garlic sauce."
        ],
        "tags": ["YouTube", "Vegetarian", "Quick"]
      }
    """.trimIndent()

    val parsedFromJson = com.example.familyos.domain.RecipeImportEngine.parseGeminiStructuredRecipeJson(
      jsonString = geminiJson,
      sourceType = com.example.familyos.model.RecipeImportSource.YOUTUBE,
      sourceReference = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
      defaultCardStyle = com.example.familyos.model.MealBoardCardStyle()
    )
    assertNotNull(parsedFromJson)
    assertEquals("YouTube Crispy Honey Garlic Tofu", parsedFromJson.title)
    assertEquals(12, parsedFromJson.prepTimeMinutes)
    assertEquals(15, parsedFromJson.cookTimeMinutes)
    assertEquals(2, parsedFromJson.ingredients.size)
    assertEquals("Firm Tofu", parsedFromJson.ingredients[0].name)
    assertEquals(2, parsedFromJson.instructions.size)
    assertTrue(parsedFromJson.tags.contains("YouTube"))
  }

  @Test
  fun testUiDesignEdition_minimalistAndPremium() {
    val defaultSettings = com.example.familyos.model.AppSettings()
    assertEquals(com.example.familyos.model.UiDesignEdition.PREMIUM_EDITORIAL, defaultSettings.designEdition)

    val minimalistSettings = defaultSettings.copy(
      designEdition = com.example.familyos.model.UiDesignEdition.MINIMALIST,
      themeMode = com.example.familyos.model.ThemeModePreference.DARK
    )
    assertEquals(com.example.familyos.model.UiDesignEdition.MINIMALIST, minimalistSettings.designEdition)
    assertEquals("Minimalist", minimalistSettings.designEdition.shortBadge)
    assertEquals(com.example.familyos.model.ThemeModePreference.DARK, minimalistSettings.themeMode)
    assertEquals(6, com.example.familyos.model.RecipeImportSource.entries.size)
  }

  @Test
  fun testSyncQueueDeduplicator_chronologicalLastEditWins_acrossCoreAndSuiteDomains() {
    val ops = listOf(
      com.example.familyos.data.local.SyncQueueEntity(
        idempotencyKey = "idem_rec_1",
        entityType = "RECIPE",
        entityId = "rec_101",
        operationType = "UPSERT",
        payloadJson = """{"id":"rec_101","v":1}""",
        createdAtMillis = 1_000L
      ),
      com.example.familyos.data.local.SyncQueueEntity(
        idempotencyKey = "idem_maint_1",
        entityType = "MAINTENANCE_TASK",
        entityId = "maint_1",
        operationType = "UPSERT",
        payloadJson = """{"id":"maint_1"}""",
        createdAtMillis = 1_500L
      ),
      com.example.familyos.data.local.SyncQueueEntity(
        idempotencyKey = "idem_rec_2",
        entityType = "RECIPE",
        entityId = "rec_101",
        operationType = "UPSERT",
        payloadJson = """{"id":"rec_101","v":2}""",
        createdAtMillis = 2_000L
      ),
      com.example.familyos.data.local.SyncQueueEntity(
        idempotencyKey = "idem_maint_2",
        entityType = "MAINTENANCE_TASK",
        entityId = "maint_1",
        operationType = "DELETE",
        payloadJson = """{"id":"maint_1"}""",
        createdAtMillis = 3_000L
      ),
      com.example.familyos.data.local.SyncQueueEntity(
        idempotencyKey = "idem_log_1",
        entityType = "MAINTENANCE_SERVICE_LOG",
        entityId = "mlog_9",
        operationType = "UPSERT",
        payloadJson = """{"id":"mlog_9"}""",
        createdAtMillis = 2_500L
      )
    )

    val deduped = com.example.familyos.model.SyncQueueDeduplicator.deduplicateChronologically(ops)
    assertEquals(3, deduped.size)

    // Chronological order by latest effective timestamp: rec_101 (2000), mlog_9 (2500), maint_1 (3000)
    assertEquals("idem_rec_2", deduped[0].effectiveOperation.idempotencyKey)
    assertEquals(listOf("idem_rec_1", "idem_rec_2"), deduped[0].coveredIdempotencyKeys)

    assertEquals("idem_log_1", deduped[1].effectiveOperation.idempotencyKey)
    assertEquals(listOf("idem_log_1"), deduped[1].coveredIdempotencyKeys)

    assertEquals("idem_maint_2", deduped[2].effectiveOperation.idempotencyKey)
    assertEquals("DELETE", deduped[2].effectiveOperation.operationType)
    assertEquals(listOf("idem_maint_1", "idem_maint_2"), deduped[2].coveredIdempotencyKeys)
  }

  @Test
  fun testSyncQueueDao_retryExhaustion_and_resetFailedOperationsToPending() =
    kotlinx.coroutines.test.runTest {
      val fakeRows = mutableMapOf<String, com.example.familyos.data.local.SyncQueueEntity>()

      val fakeDao = object : com.example.familyos.data.local.SyncQueueDao {
        override suspend fun getPendingSyncOperations(): List<com.example.familyos.data.local.SyncQueueEntity> {
          return fakeRows.values
            .filter { it.retryState == "PENDING" || it.attemptCount < 5 }
            .sortedBy { it.createdAtMillis }
        }

        override fun observeAllSyncOperations(): kotlinx.coroutines.flow.Flow<List<com.example.familyos.data.local.SyncQueueEntity>> {
          return kotlinx.coroutines.flow.flowOf(fakeRows.values.toList())
        }

        override fun observePendingSyncCount(): kotlinx.coroutines.flow.Flow<Int> {
          return kotlinx.coroutines.flow.flowOf(
            fakeRows.values.count { it.retryState == "PENDING" || it.attemptCount < 5 }
          )
        }

        override suspend fun getByIdempotencyKey(idempotencyKey: String): com.example.familyos.data.local.SyncQueueEntity? {
          return fakeRows[idempotencyKey]
        }

        override suspend fun insertSyncOperation(operation: com.example.familyos.data.local.SyncQueueEntity) {
          fakeRows[operation.idempotencyKey] = operation
        }

        override suspend fun insertSyncOperations(operations: List<com.example.familyos.data.local.SyncQueueEntity>) {
          operations.forEach { fakeRows[it.idempotencyKey] = it }
        }

        override suspend fun getAllSyncOperationsOnce(): List<com.example.familyos.data.local.SyncQueueEntity> {
          return fakeRows.values.sortedBy { it.createdAtMillis }
        }

        override suspend fun getOperationsForEntityType(entityType: String): List<com.example.familyos.data.local.SyncQueueEntity> {
          return fakeRows.values.filter { it.entityType == entityType }.sortedBy { it.createdAtMillis }
        }

        override suspend fun deleteByIdempotencyKey(idempotencyKey: String) {
          fakeRows.remove(idempotencyKey)
        }

        override suspend fun deleteByEntity(entityType: String, entityId: String) {
          val toRemove = fakeRows.values.filter { it.entityType == entityType && it.entityId == entityId }.map { it.idempotencyKey }
          toRemove.forEach { fakeRows.remove(it) }
        }

        override suspend fun deleteByEntityTypes(entityTypes: List<String>) {
          val typeSet = entityTypes.toSet()
          val toRemove = fakeRows.values.filter { it.entityType in typeSet }.map { it.idempotencyKey }
          toRemove.forEach { fakeRows.remove(it) }
        }

        override suspend fun resetFailedOperationsToPending(updatedAtMillis: Long) {
          fakeRows.entries.forEach { (key, op) ->
            if (op.retryState == "FAILED" || op.attemptCount >= 5) {
              fakeRows[key] = op.copy(
                attemptCount = 0,
                retryState = "PENDING",
                lastError = null,
                updatedAtMillis = updatedAtMillis
              )
            }
          }
        }

        override suspend fun incrementAttemptAndSetError(
          idempotencyKey: String,
          lastError: String,
          updatedAtMillis: Long
        ) {
          val existing = fakeRows[idempotencyKey] ?: return
          val nextAttempt = existing.attemptCount + 1
          fakeRows[idempotencyKey] = existing.copy(
            attemptCount = nextAttempt,
            retryState = if (nextAttempt >= 5) "FAILED" else "RETRYING",
            lastError = lastError,
            updatedAtMillis = updatedAtMillis
          )
        }

        override suspend fun clearAllSyncOperations() {
          fakeRows.clear()
        }
      }

      fakeDao.insertSyncOperations(
        listOf(
          com.example.familyos.data.local.SyncQueueEntity(
            idempotencyKey = "key_ack_1",
            entityType = "GROCERY_ITEM",
            entityId = "g_1",
            operationType = "UPSERT",
            payloadJson = """{"id":"g_1"}""",
            retryState = "PENDING",
            attemptCount = 0
          ),
          com.example.familyos.data.local.SyncQueueEntity(
            idempotencyKey = "key_unack_2",
            entityType = "INVENTORY_ITEM",
            entityId = "inv_2",
            operationType = "UPSERT",
            payloadJson = """{"id":"inv_2"}""",
            retryState = "RETRYING",
            attemptCount = 4
          ),
          com.example.familyos.data.local.SyncQueueEntity(
            idempotencyKey = "key_exhausted_3",
            entityType = "RECIPE",
            entityId = "rec_3",
            operationType = "DELETE",
            payloadJson = """{"id":"rec_3"}""",
            retryState = "FAILED",
            attemptCount = 5
          )
        )
      )

      // Exhausted FAILED item is excluded from pending queue
      assertEquals(listOf("key_ack_1", "key_unack_2"), fakeDao.getPendingSyncOperations().map { it.idempotencyKey })

      // Acknowledge key_ack_1 and fail key_unack_2 once more (reaches 5 -> FAILED)
      fakeDao.deleteByIdempotencyKey("key_ack_1")
      fakeDao.incrementAttemptAndSetError("key_unack_2", "Firestore unavailable", 12345L)
      assertNull(fakeDao.getByIdempotencyKey("key_ack_1"))
      val failedRow = fakeDao.getByIdempotencyKey("key_unack_2")
      assertEquals(5, failedRow?.attemptCount)
      assertEquals("FAILED", failedRow?.retryState)
      assertTrue(fakeDao.getPendingSyncOperations().isEmpty())

      // Resetting failed operations restores both failed rows to PENDING with attemptCount = 0
      fakeDao.resetFailedOperationsToPending(99999L)
      val restored = fakeDao.getPendingSyncOperations()
      assertEquals(2, restored.size)
      assertTrue(restored.all { it.retryState == "PENDING" && it.attemptCount == 0 && it.lastError == null })

      val summary = com.example.familyos.data.sync.SyncResultSummary(
        queueCleared = false,
        shouldRetry = true,
        pushedCount = 1,
        acknowledgedKeys = listOf("key_ack_1"),
        unacknowledgedKeys = listOf("key_unack_2"),
        errorMessage = "Firestore unavailable"
      )
      assertFalse(summary.queueCleared)
      assertTrue(summary.shouldRetry)
      assertEquals(1, summary.pushedCount)
    }

  @Test
  fun testAuthSessionPolicy_optionalLaunchGate_and_signOutDataDisposition() {
    // 1. Fresh unauthenticated user without remembered guest preference -> show optional Sign-In screen
    assertTrue(
      com.example.familyos.model.AuthSessionPolicy.shouldShowSignInGateOnLaunch(
        isSignedIn = false,
        rememberGuestOnLaunch = false,
        guestBypassedThisSession = false
      )
    )

    // 2. Signed-in user -> never block with Sign-In screen
    assertFalse(
      com.example.familyos.model.AuthSessionPolicy.shouldShowSignInGateOnLaunch(
        isSignedIn = true,
        rememberGuestOnLaunch = false,
        guestBypassedThisSession = false
      )
    )

    // 3. Returning Guest who checked "Remember Guest Local Mode" -> go directly to app
    assertFalse(
      com.example.familyos.model.AuthSessionPolicy.shouldShowSignInGateOnLaunch(
        isSignedIn = false,
        rememberGuestOnLaunch = true,
        guestBypassedThisSession = false
      )
    )

    // 4. Sign out while keeping local data -> stays in Guest Local Mode, preserves data, dismisses gate
    val keepTransition = com.example.familyos.model.AuthSessionPolicy.resolveSignOutTransition(
      clearLocalData = false
    )
    assertFalse(keepTransition.shouldClearLocalData)
    assertFalse(keepTransition.showSignInGateAfter)
    assertTrue(keepTransition.persistRememberGuestOnLaunch)
    assertTrue(keepTransition.nextSessionState.rememberGuestOnLaunch)
    assertEquals("Guest Local Mode (Data Kept)", keepTransition.statusLabel)

    // 5. Sign out while clearing local data -> wipes local data, resets guest bypass, returns to Welcome Sign-In screen
    val clearTransition = com.example.familyos.model.AuthSessionPolicy.resolveSignOutTransition(
      clearLocalData = true
    )
    assertTrue(clearTransition.shouldClearLocalData)
    assertTrue(clearTransition.showSignInGateAfter)
    assertFalse(clearTransition.persistRememberGuestOnLaunch)
    assertFalse(clearTransition.nextSessionState.rememberGuestOnLaunch)
    assertEquals("Signed Out • Local Data Cleared", clearTransition.statusLabel)

    // 6. AuthSessionState sealed hierarchy captures both SignedIn and GuestLocal
    val signedIn: com.example.familyos.model.AuthSessionState =
      com.example.familyos.model.AuthSessionState.SignedIn(
        uid = "uid_123",
        email = "chef@example.com",
        displayName = "Alex"
      )
    assertTrue(signedIn is com.example.familyos.model.AuthSessionState.SignedIn)
  }

  @Test
  fun testMathematicalPrecision_and_HouseholdCreatorResetAuthorization() {
    // 1. Exact US Volume & Weight conversion identities (zero drift)
    assertEquals(16.0, UnitConverter.convert(1.0, "cup", "tbsp")!!, 1e-9)
    assertEquals(3.0, UnitConverter.convert(1.0, "tbsp", "tsp")!!, 1e-9)
    assertEquals(16.0, UnitConverter.convert(1.0, "gallon", "cups")!!, 1e-9)
    assertEquals(16.0, UnitConverter.convert(1.0, "lb", "oz")!!, 1e-9)

    // 2. Singular/plural count unit alias conversion
    assertEquals(3.0, UnitConverter.convert(3.0, "cloves", "clove")!!, 1e-9)
    assertEquals(2.0, UnitConverter.convert(2.0, "can", "cans")!!, 1e-9)
    assertEquals(4.0, UnitConverter.convert(4.0, "piece", "pieces")!!, 1e-9)

    // 3. Quantity & Currency formatting (including hundredths and negative variance)
    assertEquals("0.25", UnitConverter.formatQuantity(0.25))
    assertEquals("1.75", UnitConverter.formatQuantity(1.75))
    assertEquals("1.5", UnitConverter.formatQuantity(1.5))
    assertEquals("2", UnitConverter.formatQuantity(2.0))
    assertEquals("$14.50", UnitConverter.formatPrice(1450, "$"))
    assertEquals("-$4.50", UnitConverter.formatPrice(-450, "$"))
    assertEquals("€12.00", UnitConverter.formatPrice(1200, "€"))

    // 4. Date difference & expiry callout precision
    assertEquals(2, UnitConverter.daysBetweenDates("2026-11-18", "2026-11-20"))
    assertEquals(0, UnitConverter.daysBetweenDates("2026-11-18", "2026-11-18"))
    assertEquals(-1, UnitConverter.daysBetweenDates("2026-11-18", "2026-11-17"))
    assertEquals("Expires in 2d", UnitConverter.formatExpiryCallout("2026-11-18", "2026-11-20"))
    assertEquals("Expires tomorrow (1d)", UnitConverter.formatExpiryCallout("2026-11-18", "2026-11-19"))
    assertEquals("Expires today", UnitConverter.formatExpiryCallout("2026-11-18", "2026-11-18"))
    assertEquals("Expired yesterday", UnitConverter.formatExpiryCallout("2026-11-18", "2026-11-17"))
    assertEquals("Expired 3d ago", UnitConverter.formatExpiryCallout("2026-11-18", "2026-11-15"))

    // 5. HouseholdCreatorAuthority enforces creator-only Reset All Data permission
    val authority = com.example.familyos.model.HouseholdCreatorAuthority(
      creatorMemberId = "mem_1",
      creatorMemberName = "Sarah",
      creatorGoogleUid = "uid_sarah_1",
      creatorGoogleEmail = "sarah@example.com",
      foundingInviteCode = "FAM24K",
      isJoinedExternalHousehold = false
    )

    // Founding creator Sarah ("mem_1") with matching Google UID is authorized
    assertTrue(
      authority.isCurrentUserCreator(
        activePersonId = "mem_1",
        activePersonName = "Sarah",
        signedInUid = "uid_sarah_1"
      )
    )

    // Non-creator family member Mark ("mem_2") is denied
    assertFalse(
      authority.isCurrentUserCreator(
        activePersonId = "mem_2",
        activePersonName = "Mark",
        signedInUid = "uid_sarah_1"
      )
    )
    assertTrue(
      authority.buildRestrictionReason("mem_2", "Mark", "uid_sarah_1")
        .contains("Only the family account creator (Sarah)")
    )

    // Different Google account UID is denied
    assertFalse(
      authority.isCurrentUserCreator(
        activePersonId = "mem_1",
        activePersonName = "Sarah",
        signedInUid = "uid_other_99"
      )
    )

    // Joined an external partner's household invite code -> denied
    val joinedExternalAuthority = authority.copy(isJoinedExternalHousehold = true)
    assertFalse(
      joinedExternalAuthority.isCurrentUserCreator(
        activePersonId = "mem_1",
        activePersonName = "Sarah",
        signedInUid = "uid_sarah_1"
      )
    )
  }

  @Test
  fun testFamilyCodeGenerator_formatNormalizationAndUniqueness() {
    val generated = (1..50).map { com.example.familyos.domain.FamilyCodeGenerator.generateUniqueCode() }
    val forbiddenChars = setOf('0', 'O', '1', 'I')

    generated.forEach { code ->
      assertTrue("Code must start with FAM-: $code", code.startsWith("FAM-"))
      assertEquals("Code length must be 10 (FAM-XXXXXX): $code", 10, code.length)
      assertTrue("Generated code must pass validation: $code", com.example.familyos.domain.FamilyCodeGenerator.isValidCodeFormat(code))
      val suffix = code.removePrefix("FAM-")
      assertTrue(
        "Suffix must exclude ambiguous characters 0/O/1/I: $code",
        suffix.none { it in forbiddenChars }
      )
    }
    assertEquals(50, generated.toSet().size)

    assertEquals("FAM-7K9P2Q", com.example.familyos.domain.FamilyCodeGenerator.normalizeCode("  fam - 7k9p2q  "))
    assertEquals("FAM-9M4X2W", com.example.familyos.domain.FamilyCodeGenerator.normalizeCode("fam-9m4x2w"))

    assertTrue(com.example.familyos.domain.FamilyCodeGenerator.isValidCodeFormat("FAM-7K9P2Q"))
    assertTrue(com.example.familyos.domain.FamilyCodeGenerator.isValidCodeFormat("fam-7k9p2q"))
    assertFalse(com.example.familyos.domain.FamilyCodeGenerator.isValidCodeFormat("AB"))
    assertFalse(com.example.familyos.domain.FamilyCodeGenerator.isValidCodeFormat("FAM_7K9P2Q!"))
    assertFalse(com.example.familyos.domain.FamilyCodeGenerator.isValidCodeFormat("FAM-12345678901234567890"))
  }

  @Test
  fun testMultiMeasurementSystems_conversionAndDensityEquivalents() {
    // 1. US Customary -> Metric (weight and volume)
    val chickenMetric = UnitConverter.convertForMeasurementSystem(
      amount = 1.0,
      unit = "lb",
      targetSystem = com.example.familyos.model.MeasurementSystemPreference.METRIC,
      ingredientName = "Chicken Breasts"
    )
    assertEquals("454 g", chickenMetric.formatted)
    assertTrue(chickenMetric.isConverted)

    val milkMetric = UnitConverter.convertForMeasurementSystem(
      amount = 2.0,
      unit = "cups",
      targetSystem = com.example.familyos.model.MeasurementSystemPreference.METRIC,
      ingredientName = "Milk"
    )
    assertEquals("473 ml", milkMetric.formatted)
    assertTrue(milkMetric.isConverted)

    // 2. Metric -> US Customary with kitchen fractions
    val brothUs = UnitConverter.convertForMeasurementSystem(
      amount = 236.5882365,
      unit = "ml",
      targetSystem = com.example.familyos.model.MeasurementSystemPreference.IMPERIAL,
      ingredientName = "Broth"
    )
    assertEquals("1 cup", brothUs.formatted)

    // 3. UK Imperial fluid ounces / pints
    val stockUk = UnitConverter.convertForMeasurementSystem(
      amount = 568.26125,
      unit = "ml",
      targetSystem = com.example.familyos.model.MeasurementSystemPreference.UK_IMPERIAL,
      ingredientName = "Stock"
    )
    assertEquals("1 UK pt", stockUk.formatted)

    // 4. Baker's Grams converts volume flour using culinary flour density (~121 g / cup)
    val flourBakers = UnitConverter.convertForMeasurementSystem(
      amount = 1.0,
      unit = "cup",
      targetSystem = com.example.familyos.model.MeasurementSystemPreference.BAKERS_GRAMS,
      ingredientName = "All-Purpose Flour"
    )
    assertTrue("Expected ~121 g for 1 cup flour, got ${flourBakers.formatted}", flourBakers.formatted.startsWith("~12"))
    assertTrue(flourBakers.isEstimatedDensityConversion)

    // 5. Cups & Spoons converts weight butter into cups/tbsp without a kitchen scale
    val butterSpoons = UnitConverter.convertForMeasurementSystem(
      amount = 113.5,
      unit = "g",
      targetSystem = com.example.familyos.model.MeasurementSystemPreference.KITCHEN_SPOONS,
      ingredientName = "Butter"
    )
    assertEquals("~½ cup", butterSpoons.formatted)
    assertTrue(butterSpoons.isEstimatedDensityConversion)

    // 6. Count units (cloves, fillets, slices) remain preserved across every measurement system
    val garlicCloves = UnitConverter.convertForMeasurementSystem(
      amount = 3.0,
      unit = "cloves",
      targetSystem = com.example.familyos.model.MeasurementSystemPreference.BAKERS_GRAMS,
      ingredientName = "Garlic"
    )
    assertEquals("3 cloves", garlicCloves.formatted)
    assertFalse(garlicCloves.isConverted)

    // 7. Equivalent breakdown returns all 5 systems
    val breakdown = UnitConverter.buildEquivalentBreakdown(1.0, "cup", "Granulated Sugar")
    assertEquals(5, breakdown.size)
  }

  @Test
  fun testStorageBackupManager_snapshotJsonRoundTripAndFormatting() {
    val snapshot = com.example.familyos.data.local.HouseholdBackupSnapshot(
      householdName = "Rivera Sanctuary",
      appSettings = com.example.familyos.model.AppSettings(
        themeMode = com.example.familyos.model.ThemeModePreference.DARK,
        designEdition = com.example.familyos.model.UiDesignEdition.MINIMALIST,
        measurementSystem = com.example.familyos.model.MeasurementSystemPreference.METRIC,
        currencySymbol = "€",
        fontScaleMultiplier = 1.1f
      ),
      reminderSettings = com.example.familyos.model.ReminderSettings(
        mealRemindersEnabled = false,
        expiryAlertsEnabled = true,
        groceryRemindersEnabled = true,
        defaultMealLeadMinutes = 45,
        expiryWarningHours = 72,
        groceryTripDay = "Sunday",
        groceryTripTime = "09:00"
      ),
      foodBudget = com.example.familyos.model.FoodBudget(
        weeklyBudgetCents = 22500,
        monthlyBudgetCents = 90000,
        currencySymbol = "€"
      ),
      recipes = listOf(
        Recipe(
          id = "rec_backup_1",
          title = "Herb Focaccia",
          description = "Crisp olive oil bread",
          category = RecipeCategory.SNACK,
          prepTimeMinutes = 20,
          cookTimeMinutes = 25,
          servings = 6,
          ingredients = listOf(RecipeIngredient("Flour", 500.0, "g"))
        )
      ),
      plannedMeals = listOf(
        PlannedMeal(
          id = "meal_backup_1",
          dateString = "2026-11-24",
          mealType = MealType.DINNER,
          recipeId = "rec_backup_1",
          customTitle = "Herb Focaccia",
          servings = 6
        )
      ),
      familyMembers = listOf(
        FamilyMember(id = "mem_b1", name = "Jordan", role = "Creator")
      ),
      inventory = listOf(
        InventoryItem(
          id = "inv_b1",
          name = "Olive Oil",
          category = InventoryCategory.PANTRY,
          location = StorageLocation.PANTRY,
          quantity = 750.0,
          unit = "ml"
        )
      ),
      groceryItems = listOf(
        com.example.familyos.model.GroceryItem(
          id = "gro_b1",
          name = "Sea Salt",
          category = InventoryCategory.SPICES_CONDIMENTS,
          quantity = 1.0,
          unit = "jar"
        )
      )
    )

    val json = com.example.familyos.data.local.StorageBackupManager.serializeSnapshot(snapshot)
    val decoded = com.example.familyos.data.local.StorageBackupManager.deserializeSnapshot(json)
    assertNotNull(decoded)
    assertEquals("Rivera Sanctuary", decoded!!.householdName)
    assertEquals(com.example.familyos.model.ThemeModePreference.DARK, decoded.appSettings.themeMode)
    assertEquals(com.example.familyos.model.MeasurementSystemPreference.METRIC, decoded.appSettings.measurementSystem)
    assertFalse(decoded.reminderSettings.mealRemindersEnabled)
    assertEquals(45, decoded.reminderSettings.defaultMealLeadMinutes)
    assertEquals(22500, decoded.foodBudget.weeklyBudgetCents)
    assertEquals(1, decoded.recipes.size)
    assertEquals("Herb Focaccia", decoded.recipes.first().title)
    assertEquals(1, decoded.plannedMeals.size)
    assertEquals(1, decoded.inventory.size)
    assertEquals(1, decoded.groceryItems.size)

    assertEquals("0 B", com.example.familyos.data.local.StorageBackupManager.formatBytes(0L))
    assertEquals("512 B", com.example.familyos.data.local.StorageBackupManager.formatBytes(512L))
    assertEquals("2.0 KB", com.example.familyos.data.local.StorageBackupManager.formatBytes(2048L))
    assertEquals("Never exported yet", com.example.familyos.data.local.StorageBackupManager.formatBackupTimestamp(0L))
  }

  @Test
  fun testHouseholdCloudModelsAndPayloadMapper_alignWithFirestoreRules() {
    val recipe = Recipe(
      id = "rec_cloud_1",
      title = "Ginger Miso Noodles",
      description = "Warming weeknight bowl",
      category = RecipeCategory.DINNER,
      prepTimeMinutes = 10,
      cookTimeMinutes = 12,
      servings = 4,
      estimatedCostCents = 1350,
      ingredients = listOf(RecipeIngredient("Udon Noodles", 400.0, "g", "fresh")),
      instructions = listOf("Boil udon", "Whisk miso glaze"),
      tags = listOf("Quick", "Vegetarian"),
      isFavorite = true
    )
    val recipePayload = com.example.familyos.data.remote.CloudPayloadMapper.recipeCreatePayload(
      uid = "uid_creator",
      householdId = "house_1",
      memberUids = listOf("uid_creator", "uid_partner"),
      recipe = recipe
    )
    assertEquals("uid_creator", recipePayload["userId"])
    assertEquals("house_1", recipePayload["householdId"])
    assertEquals(true, recipePayload["favorite"])
    assertEquals(false, recipePayload["archived"])
    assertFalse("Update payload must not include immutable userId",
      com.example.familyos.data.remote.CloudPayloadMapper.recipeMutableFields(recipe, listOf("uid_creator")).containsKey("userId")
    )

    val cloudRecipe = com.example.familyos.data.remote.CloudHouseholdRecipe(
      id = "rec_cloud_1",
      userId = "uid_creator",
      householdId = "house_1",
      memberUids = listOf("uid_creator", "uid_partner"),
      title = "Ginger Miso Noodles",
      category = "DINNER",
      prepTimeMinutes = 10L,
      cookTimeMinutes = 12L,
      servings = 4L,
      favorite = true,
      ingredients = listOf(com.example.familyos.data.remote.CloudRecipeIngredient("Udon Noodles", 400.0, "g", "fresh"))
    ).toDomainModel()
    assertEquals("Ginger Miso Noodles", cloudRecipe.title)
    assertTrue(cloudRecipe.isFavorite)
    assertEquals(1, cloudRecipe.ingredients.size)

    val cloudSettings = com.example.familyos.data.remote.CloudHouseholdWorkspaceSettings(
      id = "settings",
      measurementSystem = "METRIC",
      currencySymbol = "€",
      weeklyBudgetCents = 24000L,
      monthlyBudgetCents = 96000L,
      defaultMealLeadMinutes = 45L,
      groceryTripDay = "Sunday"
    )
    val localSettings = com.example.familyos.model.AppSettings(
      themeMode = com.example.familyos.model.ThemeModePreference.DARK,
      fontScaleMultiplier = 1.15f
    )
    val mergedApp = cloudSettings.applyToAppSettings(localSettings)
    // Shared settings sync while device-local theme & font scale remain preserved
    assertEquals(com.example.familyos.model.MeasurementSystemPreference.METRIC, mergedApp.measurementSystem)
    assertEquals("€", mergedApp.currencySymbol)
    assertEquals(com.example.familyos.model.ThemeModePreference.DARK, mergedApp.themeMode)
    assertEquals(1.15f, mergedApp.fontScaleMultiplier, 0.001f)
    assertEquals(24000, cloudSettings.toFoodBudget().weeklyBudgetCents)
    assertEquals(45, cloudSettings.toReminderSettings().defaultMealLeadMinutes)
    assertEquals("Sunday", cloudSettings.toReminderSettings().groceryTripDay)
  }

  @Test
  fun testResponsiveLayoutMetrics_allScreenSizesAndOrientations() {
    // 1. Narrow compact phone (320 x 568)
    val narrow = com.example.familyos.ui.components.computeResponsiveMetrics(320, 568)
    assertTrue(narrow.isCompactNarrow)
    assertTrue(narrow.isCompact)
    assertFalse(narrow.isMedium)
    assertFalse(narrow.isExpanded)
    assertFalse(narrow.isShortHeight)
    assertEquals(com.example.familyos.ui.components.ScreenHeightTier.COMPACT_MEDIUM, narrow.heightTier)
    assertFalse(narrow.useNavigationRail)
    assertEquals(1, narrow.gridColumns)
    assertFalse(narrow.twoPaneThreshold)
    assertTrue(narrow.heroBannerHeight.value in 132f..260f)
    assertTrue(narrow.outfitStageHeight.value in 268f..520f)
    assertTrue(narrow.compactOutfitStageHeight.value < narrow.outfitStageHeight.value)

    // 2. Standard portrait phone (392 x 800)
    val phone = com.example.familyos.ui.components.computeResponsiveMetrics(392, 800)
    assertFalse(phone.isCompactNarrow)
    assertTrue(phone.isCompact)
    assertFalse(phone.isLandscape)
    assertFalse(phone.useNavigationRail)
    assertEquals(com.example.familyos.ui.components.ScreenHeightTier.STANDARD, phone.heightTier)
    assertEquals(1, phone.gridColumns)
    assertTrue(phone.heroBannerHeight > narrow.heroBannerHeight)
    assertTrue(phone.cardMediaHeight > narrow.cardMediaHeight)
    assertTrue(phone.outfitStageHeight > narrow.outfitStageHeight)
    assertTrue(phone.outfitPreviewHeight > narrow.outfitPreviewHeight)
    assertTrue(phone.savedOutfitPreviewHeight > narrow.savedOutfitPreviewHeight)
    assertTrue(phone.formPreviewHeight > narrow.formPreviewHeight)

    // 3. Short landscape phone (640 x 360)
    val landscapePhone = com.example.familyos.ui.components.computeResponsiveMetrics(640, 360)
    assertTrue(landscapePhone.isMedium)
    assertTrue(landscapePhone.isShortHeight)
    assertTrue(landscapePhone.isLandscape)
    assertTrue(landscapePhone.useNavigationRail)
    assertEquals(com.example.familyos.ui.components.ScreenHeightTier.COMPACT_SHORT, landscapePhone.heightTier)
    assertEquals(2, landscapePhone.gridColumns)
    assertTrue(landscapePhone.maxDialogHeight.value in 240f..360f)
    assertEquals(132f, landscapePhone.heroBannerHeight.value, 0.01f)
    assertEquals(112f, landscapePhone.cardMediaHeight.value, 0.01f)
    assertEquals(268f, landscapePhone.outfitStageHeight.value, 0.01f)
    assertEquals(228f, landscapePhone.compactOutfitStageHeight.value, 0.01f)
    assertEquals(84f, landscapePhone.formPreviewHeight.value, 0.01f)
    assertTrue(landscapePhone.outfitStageHeight < phone.outfitStageHeight)
    assertTrue(landscapePhone.sectionSpacing < phone.sectionSpacing)

    // 4. Medium foldable (700 x 840)
    val foldable = com.example.familyos.ui.components.computeResponsiveMetrics(700, 840)
    assertTrue(foldable.isMedium)
    assertFalse(foldable.isExpanded)
    assertTrue(foldable.useNavigationRail)
    assertEquals(com.example.familyos.ui.components.ScreenHeightTier.STANDARD, foldable.heightTier)
    assertEquals(2, foldable.gridColumns)
    assertFalse(foldable.twoPaneThreshold)

    // 5. Tall tablet (840 x 1100)
    val tablet = com.example.familyos.ui.components.computeResponsiveMetrics(840, 1100)
    assertTrue(tablet.isExpanded)
    assertTrue(tablet.useNavigationRail)
    assertEquals(com.example.familyos.ui.components.ScreenHeightTier.TALL, tablet.heightTier)
    assertEquals(2, tablet.gridColumns)
    assertTrue(tablet.twoPaneThreshold)
    assertEquals(260f, tablet.heroBannerHeight.value, 0.01f)
    assertEquals(520f, tablet.outfitStageHeight.value, 0.01f)
    assertEquals(408f, tablet.compactOutfitStageHeight.value, 0.01f)
    assertEquals(240f, tablet.outfitPreviewHeight.value, 0.01f)
    assertEquals(224f, tablet.savedOutfitPreviewHeight.value, 0.01f)
    assertEquals(148f, tablet.formPreviewHeight.value, 0.01f)

    // 6. Medium desktop / tablet landscape (1024 x 768) -> 3 columns
    val desktopThreeCol = com.example.familyos.ui.components.computeResponsiveMetrics(1024, 768)
    assertTrue(desktopThreeCol.isExpanded)
    assertEquals(3, desktopThreeCol.gridColumns)

    // 7. Large tablet / wide desktop (1280 x 800) -> 4 columns
    val desktop = com.example.familyos.ui.components.computeResponsiveMetrics(1280, 800)
    assertTrue(desktop.isExpanded)
    assertTrue(desktop.useNavigationRail)
    assertEquals(com.example.familyos.ui.components.ScreenHeightTier.STANDARD, desktop.heightTier)
    assertEquals(4, desktop.gridColumns)
    assertTrue(desktop.twoPaneThreshold)
  }

  @Test
  fun testSyncQueueDeduplicator_lastEditWinsAndPreservesChronologicalReplay() {
    val ops = listOf(
      com.example.familyos.data.local.SyncQueueEntity(
        idempotencyKey = "k_meal_1",
        entityType = "PLANNED_MEAL",
        entityId = "meal_1",
        operationType = "UPSERT",
        payloadJson = """{"title":"Draft"}""",
        createdAtMillis = 1000L
      ),
      com.example.familyos.data.local.SyncQueueEntity(
        idempotencyKey = "k_groc_1",
        entityType = "GROCERY_ITEM",
        entityId = "groc_1",
        operationType = "UPSERT",
        payloadJson = """{"name":"Milk"}""",
        createdAtMillis = 1500L
      ),
      com.example.familyos.data.local.SyncQueueEntity(
        idempotencyKey = "k_meal_2",
        entityType = "PLANNED_MEAL",
        entityId = "meal_1",
        operationType = "DELETE",
        payloadJson = """{"id":"meal_1"}""",
        createdAtMillis = 2000L
      ),
      com.example.familyos.data.local.SyncQueueEntity(
        idempotencyKey = "k_rec_1",
        entityType = "RECIPE",
        entityId = "rec_9",
        operationType = "DELETE",
        payloadJson = """{"id":"rec_9"}""",
        createdAtMillis = 2100L
      ),
      com.example.familyos.data.local.SyncQueueEntity(
        idempotencyKey = "k_rec_2",
        entityType = "RECIPE",
        entityId = "rec_9",
        operationType = "UPSERT",
        payloadJson = """{"id":"rec_9","title":"Restored"}""",
        createdAtMillis = 2500L
      )
    )

    val deduplicated = com.example.familyos.model.SyncQueueDeduplicator.deduplicateChronologically(ops)
    assertEquals(3, deduplicated.size)

    // Ordered by each entity's latest effective timestamp: groc_1 (1500), meal_1 (2000), rec_9 (2500)
    assertEquals("groc_1", deduplicated[0].effectiveOperation.entityId)
    assertEquals("UPSERT", deduplicated[0].effectiveOperation.operationType)
    assertEquals(listOf("k_groc_1"), deduplicated[0].coveredIdempotencyKeys)

    assertEquals("meal_1", deduplicated[1].effectiveOperation.entityId)
    assertEquals("DELETE", deduplicated[1].effectiveOperation.operationType)
    assertEquals(listOf("k_meal_1", "k_meal_2"), deduplicated[1].coveredIdempotencyKeys)

    assertEquals("rec_9", deduplicated[2].effectiveOperation.entityId)
    assertEquals("UPSERT", deduplicated[2].effectiveOperation.operationType)
    assertEquals(listOf("k_rec_1", "k_rec_2"), deduplicated[2].coveredIdempotencyKeys)
  }

  @Test
  fun testHouseholdActivityAlertFilter_and_CloudActivityPayloadParity() {
    val sessionStart = 100_000L
    val events = listOf(
      com.example.familyos.model.HouseholdActivityEvent(
        id = "act_old",
        userId = "uid_partner",
        householdId = "house_1",
        actorName = "Mark",
        entityCategory = com.example.familyos.model.ActivityCategory.GROCERY,
        actionType = com.example.familyos.model.ActivityAction.ADDED,
        summary = "Historical event",
        deepLinkUri = "familyos://grocery",
        timestampMillis = 50_000L
      ),
      com.example.familyos.model.HouseholdActivityEvent(
        id = "act_self",
        userId = "uid_me",
        householdId = "house_1",
        actorName = "Sarah",
        entityCategory = com.example.familyos.model.ActivityCategory.MEAL,
        actionType = com.example.familyos.model.ActivityAction.UPDATED,
        summary = "Own edit should not alert self",
        deepLinkUri = "familyos://calendar",
        timestampMillis = 105_000L
      ),
      com.example.familyos.model.HouseholdActivityEvent(
        id = "act_seen",
        userId = "uid_partner",
        householdId = "house_1",
        actorName = "Mark",
        entityCategory = com.example.familyos.model.ActivityCategory.INVENTORY,
        actionType = com.example.familyos.model.ActivityAction.UPDATED,
        summary = "Already notified",
        deepLinkUri = "familyos://inventory",
        timestampMillis = 106_000L
      ),
      com.example.familyos.model.HouseholdActivityEvent(
        id = "act_new_2",
        userId = "uid_partner",
        householdId = "house_1",
        actorName = "Mark",
        entityCategory = com.example.familyos.model.ActivityCategory.RECIPE,
        actionType = com.example.familyos.model.ActivityAction.ADDED,
        summary = "Saved Pasta Primavera",
        deepLinkUri = "familyos://cookbook/rec_1",
        timestampMillis = 109_000L
      ),
      com.example.familyos.model.HouseholdActivityEvent(
        id = "act_new_1",
        userId = "uid_partner",
        householdId = "house_1",
        actorName = "Mark",
        entityCategory = com.example.familyos.model.ActivityCategory.GROCERY,
        actionType = com.example.familyos.model.ActivityAction.COMPLETED,
        summary = "Checked off Eggs",
        deepLinkUri = "familyos://grocery",
        timestampMillis = 107_000L
      )
    )

    val selected = com.example.familyos.model.HouseholdActivityAlertFilter.selectNewRemoteAlerts(
      incomingEvents = events,
      currentUserUid = "uid_me",
      sessionStartMillis = sessionStart,
      alreadyNotifiedIds = setOf("act_seen")
    )
    assertEquals(listOf("act_new_1", "act_new_2"), selected.map { it.id })

    // Verify CloudPayloadMapper.activityCreatePayload & CloudHouseholdActivity.toDomainModel parity
    val payload = com.example.familyos.data.remote.CloudPayloadMapper.activityCreatePayload(
      uid = "uid_partner",
      householdId = "house_1",
      memberUids = listOf("uid_me", "uid_partner"),
      actorName = "Mark",
      category = com.example.familyos.model.ActivityCategory.RECIPE,
      action = com.example.familyos.model.ActivityAction.ADDED,
      summary = "Saved Pasta Primavera to Cookbook",
      deepLinkUri = "familyos://cookbook/rec_1"
    )
    assertEquals("uid_partner", payload["userId"])
    assertEquals("house_1", payload["householdId"])
    assertEquals("Mark", payload["actorName"])
    assertEquals("RECIPE", payload["entityCategory"])
    assertEquals("ADDED", payload["actionType"])
    assertEquals("familyos://cookbook/rec_1", payload["deepLinkUri"])

    val roundTripped = com.example.familyos.data.remote.CloudHouseholdActivity(
      id = "act_1",
      userId = "uid_partner",
      householdId = "house_1",
      memberUids = listOf("uid_me", "uid_partner"),
      actorName = "Mark",
      entityCategory = "UNKNOWN_FUTURE_CATEGORY",
      actionType = "UNKNOWN_FUTURE_ACTION",
      summary = "Updated kitchen",
      deepLinkUri = ""
    ).toDomainModel()
    assertEquals(com.example.familyos.model.ActivityCategory.HOUSEHOLD, roundTripped.entityCategory)
    assertEquals(com.example.familyos.model.ActivityAction.UPDATED, roundTripped.actionType)
    assertEquals("familyos://sync", roundTripped.deepLinkUri)
  }

  @Test
  fun testChoreEngine_smartRotationApprovalStreaksAndMealLinkedChores() {
    val mom = FamilyMember(id = "mem_mom", name = "Sarah", role = "Parent")
    val chloe = FamilyMember(id = "mem_chloe", name = "Chloe", role = "Child")
    val leo = FamilyMember(id = "mem_leo", name = "Leo", role = "Teen")
    val members = listOf(mom, chloe, leo)

    // 1. Smart Rotation for recurring daily chore (no approval required) -> awards points & rotates to next member
    val dishesChore = com.example.familyos.model.HouseholdChore(
      id = "chore_dishes",
      title = "Load Dishwasher",
      zone = com.example.familyos.model.ChoreZone.KITCHEN,
      recurrence = com.example.familyos.model.ChoreRecurrence.DAILY,
      assignmentMode = com.example.familyos.model.ChoreAssignmentMode.SMART_ROTATION,
      assignedMemberId = chloe.id,
      assignedMemberName = chloe.name,
      rotationMemberIds = listOf(mom.id, chloe.id, leo.id),
      rotationIndex = 1,
      points = 20,
      dueDateString = "2026-11-25",
      dueTime = "20:00",
      requiresApproval = false
    )

    val rotatedResult = com.example.familyos.domain.ChoreEngine.completeChoreTransition(
      chore = dishesChore,
      actorMember = chloe,
      isActorParentOrCreator = false,
      members = members,
      todayDate = "2026-11-25"
    )
    assertEquals(com.example.familyos.model.ChoreStatus.PENDING, rotatedResult.updatedChore.status)
    assertEquals(leo.id, rotatedResult.updatedChore.assignedMemberId)
    assertEquals("Leo", rotatedResult.updatedChore.assignedMemberName)
    assertEquals("2026-11-26", rotatedResult.updatedChore.dueDateString)
    assertNotNull(rotatedResult.activityLog)
    assertEquals(20, rotatedResult.activityLog!!.pointsDelta)
    assertTrue(rotatedResult.rotatedToNextMember)

    // 2. Parent approval gate: child completes -> AWAITING_APPROVAL (no log yet); parent approves -> log created & rotated
    val roomChore = com.example.familyos.model.HouseholdChore(
      id = "chore_tidy",
      title = "Tidy Living Room",
      zone = com.example.familyos.model.ChoreZone.LIVING_ROOM,
      recurrence = com.example.familyos.model.ChoreRecurrence.DAILY,
      assignmentMode = com.example.familyos.model.ChoreAssignmentMode.SMART_ROTATION,
      assignedMemberId = leo.id,
      assignedMemberName = leo.name,
      rotationMemberIds = listOf(mom.id, chloe.id, leo.id),
      rotationIndex = 2,
      points = 15,
      dueDateString = "2026-11-25",
      requiresApproval = true
    )

    val submitted = com.example.familyos.domain.ChoreEngine.completeChoreTransition(
      chore = roomChore,
      actorMember = leo,
      isActorParentOrCreator = false,
      members = members,
      todayDate = "2026-11-25"
    )
    assertEquals(com.example.familyos.model.ChoreStatus.AWAITING_APPROVAL, submitted.updatedChore.status)
    assertNull(submitted.activityLog)

    val approved = com.example.familyos.domain.ChoreEngine.approveChoreTransition(
      chore = submitted.updatedChore,
      approverName = "Sarah",
      members = members,
      todayDate = "2026-11-25"
    )
    assertNotNull(approved.activityLog)
    assertEquals(15, approved.activityLog!!.pointsDelta)
    assertEquals(mom.id, approved.updatedChore.assignedMemberId)
    assertEquals("2026-11-26", approved.updatedChore.dueDateString)

    // 3. Consecutive-day streak calculation
    val streak = com.example.familyos.domain.ChoreEngine.computeConsecutiveDayStreak(
      completedDates = setOf("2026-11-23", "2026-11-24", "2026-11-25"),
      todayDate = "2026-11-25"
    )
    assertEquals(3, streak)

    // 4. Meal-Linked Kitchen Chores auto-generation (Set Table, Dishes, Wipe Counters) avoiding the cook
    val dinner = PlannedMeal(
      id = "meal_d_1",
      dateString = "2026-11-25",
      mealType = MealType.DINNER,
      recipeId = null,
      customTitle = "Herb Roasted Salmon",
      servings = 4,
      servingTime = "18:30",
      assignedMemberId = mom.id
    )
    val generated = com.example.familyos.domain.ChoreEngine.generateMealLinkedChores(
      plannedMeals = listOf(dinner),
      recipesMap = emptyMap(),
      members = members,
      existingChores = emptyList(),
      todayDate = "2026-11-25"
    )
    assertEquals(3, generated.size)
    assertTrue(generated.all { it.linkedMealId == "meal_d_1" })
    assertTrue(generated.all { it.assignedMemberId != mom.id })

    // Calling again should be idempotent (0 duplicates)
    val duplicateRun = com.example.familyos.domain.ChoreEngine.generateMealLinkedChores(
      plannedMeals = listOf(dinner),
      recipesMap = emptyMap(),
      members = members,
      existingChores = generated,
      todayDate = "2026-11-25"
    )
    assertEquals(0, duplicateRun.size)

    // 5. CloudPayloadMapper & Cloud model round-trip parity for chores & rewards
    val chorePayload = com.example.familyos.data.remote.CloudPayloadMapper.choreCreatePayload(
      uid = "uid_1",
      householdId = "house_1",
      memberUids = listOf("uid_1", "uid_2"),
      chore = dishesChore
    )
    assertEquals("uid_1", chorePayload["userId"])
    assertEquals("house_1", chorePayload["householdId"])
    assertEquals("Load Dishwasher", chorePayload["title"])
    assertEquals("KITCHEN", chorePayload["zone"])
    assertEquals(20L, chorePayload["points"])

    val reward = com.example.familyos.model.ChoreReward(
      id = "rew_1",
      title = "Pick Friday Movie",
      description = "Family cinema pick",
      pointCost = 60,
      iconKey = "movie",
      isAvailable = true,
      createdByName = "Sarah"
    )
    val rewardPayload = com.example.familyos.data.remote.CloudPayloadMapper.choreRewardCreatePayload(
      uid = "uid_1",
      householdId = "house_1",
      memberUids = listOf("uid_1"),
      reward = reward
    )
    assertEquals(true, rewardPayload["available"])
    assertEquals(60L, rewardPayload["pointCost"])
  }

  @Test
  fun wardrobeAndBodyCare_engineAndPrivacyAndPayloadSerialization() {
    val members = listOf(
      FamilyMember(id = "m_1", name = "Alice", role = "Creator", avatarColorHex = "#10B981"),
      FamilyMember(id = "m_2", name = "Bob", role = "Partner", avatarColorHex = "#3B82F6")
    )

    // 1. Outfit wear escalation -> moves garment to IN_WASH at threshold
    val shirt = com.example.familyos.model.WardrobeItem(
      id = "w_1",
      name = "Linen Shirt",
      category = com.example.familyos.model.WardrobeCategory.TOPS,
      ownerMemberId = "m_1",
      ownerMemberName = "Alice",
      ownerUid = "uid_1",
      wearCountSinceWash = 1,
      totalWearCount = 4,
      maxWearsBeforeWash = 2,
      status = com.example.familyos.model.GarmentStatus.WORN,
      isPrivate = false,
      isFavorite = true
    )
    val jeans = com.example.familyos.model.WardrobeItem(
      id = "w_2",
      name = "Denim Jeans",
      category = com.example.familyos.model.WardrobeCategory.BOTTOMS,
      ownerMemberId = "m_1",
      ownerMemberName = "Alice",
      ownerUid = "uid_1",
      wearCountSinceWash = 0,
      totalWearCount = 1,
      maxWearsBeforeWash = 4,
      status = com.example.familyos.model.GarmentStatus.CLEAN
    )
    val outfit = com.example.familyos.model.OutfitPlan(
      id = "out_1",
      dateString = "2026-11-25",
      memberId = "m_1",
      memberName = "Alice",
      ownerUid = "uid_1",
      title = "Market Linen",
      itemIds = listOf("w_1", "w_2")
    )
    val wornResult = com.example.familyos.domain.WardrobeBodyCareEngine.markOutfitWorn(outfit, listOf(shirt, jeans))
    assertTrue(wornResult.updatedOutfit.isWornCompleted)
    assertEquals(1, wornResult.movedToWashCount)
    val updatedShirt = wornResult.updatedItems.first { it.id == "w_1" }
    val updatedJeans = wornResult.updatedItems.first { it.id == "w_2" }
    assertEquals(com.example.familyos.model.GarmentStatus.IN_WASH, updatedShirt.status)
    assertEquals(2, updatedShirt.wearCountSinceWash)
    assertEquals(5, updatedShirt.totalWearCount)
    assertEquals(com.example.familyos.model.GarmentStatus.WORN, updatedJeans.status)

    // 2. Laundry Chore bridge creates ChoreZone.LAUNDRY chore
    val laundryChore = com.example.familyos.domain.WardrobeBodyCareEngine.buildLaundryChoreFromWashItems(
      washItems = listOf(updatedShirt),
      members = members,
      todayDate = "2026-11-25"
    )
    assertEquals(com.example.familyos.model.ChoreZone.LAUNDRY, laundryChore.zone)
    assertEquals("chore_wardrobe_wash_20261125", laundryChore.id)
    assertTrue(laundryChore.description.contains("Linen Shirt"))

    // 3. Body Care PAO expiry assessment & refill-to-shopping item
    val expiringSpf = com.example.familyos.model.BodyCareProduct(
      id = "bp_1",
      name = "Daily Mineral SPF 50",
      brand = "Botanica",
      category = com.example.familyos.model.BodyCareCategory.SUN_CARE,
      stockLevel = com.example.familyos.model.StockLevel.LOW,
      ownerMemberId = "m_1",
      ownerMemberName = "Alice",
      ownerUid = "uid_1",
      openedDate = "2026-06-10",
      paoMonths = 6,
      estimatedCostCents = 2400
    )
    val assessment = com.example.familyos.domain.WardrobeBodyCareEngine.assessProductExpiry(
      product = expiringSpf,
      todayDate = "2026-11-25"
    )
    assertEquals("2026-12-10", assessment.effectiveExpiryDate)
    assertEquals(com.example.familyos.model.ProductExpiryState.EXPIRING_SOON, assessment.state)
    assertEquals(15, assessment.daysRemaining)
    assertTrue(com.example.familyos.domain.WardrobeBodyCareEngine.productNeedsRefill(expiringSpf, "2026-11-25"))

    val refillGrocery = com.example.familyos.domain.WardrobeBodyCareEngine.buildRefillGroceryItem(
      product = expiringSpf,
      addedByMemberName = "Alice"
    )
    assertEquals("groc_body_bp_1", refillGrocery.id)
    assertEquals("Botanica Daily Mineral SPF 50", refillGrocery.name)
    assertEquals(InventoryCategory.OTHER, refillGrocery.category)
    assertEquals(com.example.familyos.model.GroceryRestockReason.LOW_STOCK, refillGrocery.restockReason)

    // 4. Body Care routine completion increments consecutive-day streak
    val routine = com.example.familyos.model.BodyCareRoutine(
      id = "br_1",
      title = "Evening Repair",
      period = com.example.familyos.model.BodyCarePeriod.EVENING,
      category = com.example.familyos.model.BodyCareCategory.SKINCARE,
      memberId = "m_1",
      memberName = "Alice",
      ownerUid = "uid_1",
      steps = listOf("Cleanse", "Cream"),
      streakDays = 4,
      lastCompletedDate = "2026-11-24",
      isPrivate = true
    )
    val completion = com.example.familyos.domain.WardrobeBodyCareEngine.completeRoutineTransition(
      routine = routine,
      actorMemberId = "m_1",
      actorMemberName = "Alice",
      ownerUid = "uid_1",
      todayDate = "2026-11-25",
      nowMillis = 1700000000000L
    )
    assertEquals(5, completion.updatedRoutine.streakDays)
    assertEquals("2026-11-25", completion.updatedRoutine.lastCompletedDate)
    assertTrue(completion.log.isPrivate)

    // 5. Privacy isolation & visibleToUids enforcement
    assertTrue(com.example.familyos.domain.WardrobeBodyCareEngine.isVisibleToUser(isPrivate = true, ownerUid = "uid_1", currentUserUid = "uid_1"))
    assertFalse(com.example.familyos.domain.WardrobeBodyCareEngine.isVisibleToUser(isPrivate = true, ownerUid = "uid_1", currentUserUid = "uid_2"))
    assertTrue(com.example.familyos.domain.WardrobeBodyCareEngine.isVisibleToUser(isPrivate = false, ownerUid = "uid_1", currentUserUid = "uid_2"))
    assertEquals(
      listOf("uid_1"),
      com.example.familyos.domain.WardrobeBodyCareEngine.resolveVisibleToUids(true, "uid_1", listOf("uid_1", "uid_2"))
    )
    assertEquals(
      listOf("uid_1", "uid_2"),
      com.example.familyos.domain.WardrobeBodyCareEngine.resolveVisibleToUids(false, "uid_1", listOf("uid_1", "uid_2"))
    )

    // 6. CloudPayloadMapper Wardrobe & Body Care key conventions (no is-prefix booleans)
    val wardrobePayload = com.example.familyos.data.remote.CloudPayloadMapper.wardrobeItemCreatePayload(
      uid = "uid_1",
      householdId = "house_1",
      memberUids = listOf("uid_1", "uid_2"),
      item = shirt.copy(isPrivate = true, isFavorite = true)
    )
    assertEquals(true, wardrobePayload["privateItem"])
    assertEquals(true, wardrobePayload["favorite"])
    assertFalse(wardrobePayload.containsKey("isPrivate"))
    assertFalse(wardrobePayload.containsKey("isFavorite"))
    assertEquals(listOf("uid_1"), wardrobePayload["visibleToUids"])
    assertEquals(2L, wardrobePayload["maxWearsBeforeWash"])

    val outfitPayload = com.example.familyos.data.remote.CloudPayloadMapper.outfitPlanCreatePayload(
      uid = "uid_1",
      householdId = "house_1",
      memberUids = listOf("uid_1", "uid_2"),
      outfit = wornResult.updatedOutfit
    )
    assertEquals(true, outfitPayload["wornCompleted"])
    assertEquals(false, outfitPayload["privateItem"])
    assertFalse(outfitPayload.containsKey("isWornCompleted"))
    assertFalse(outfitPayload.containsKey("isPrivate"))

    val productPayload = com.example.familyos.data.remote.CloudPayloadMapper.bodyCareProductCreatePayload(
      uid = "uid_1",
      householdId = "house_1",
      memberUids = listOf("uid_1", "uid_2"),
      product = expiringSpf
    )
    assertEquals(6L, productPayload["paoMonths"])
    assertEquals(2400L, productPayload["estimatedCostCents"])
    assertEquals(false, productPayload["privateItem"])
    assertFalse(productPayload.containsKey("isPrivate"))
  }

  @Test
  fun fourSpaceRulesAndBackupAndCloudSettings_preserveLocalPrivacyAndSyncRules() {
    // 1. ReminderSettings default AM/PM helper & 4-space reminder toggles
    val reminders = com.example.familyos.model.ReminderSettings(
      choreRemindersEnabled = false,
      choreDailyDigestTime = "18:30",
      wardrobeWashRemindersEnabled = true,
      bodyCareRemindersEnabled = false,
      bodyCareDefaultMorningTime = "06:30",
      bodyCareDefaultEveningTime = "22:00"
    )
    assertEquals("06:30", reminders.defaultTimeForBodyCarePeriod(com.example.familyos.model.BodyCarePeriod.MORNING))
    assertEquals("22:00", reminders.defaultTimeForBodyCarePeriod(com.example.familyos.model.BodyCarePeriod.EVENING))
    assertEquals(
      com.example.familyos.model.BodyCarePeriod.WEEKLY.defaultTime,
      reminders.defaultTimeForBodyCarePeriod(com.example.familyos.model.BodyCarePeriod.WEEKLY)
    )

    // 2. CloudHouseholdWorkspaceSettings syncs 13 cross-system keys & preserves device-local privacy toggles
    val localApp = com.example.familyos.model.AppSettings(
      defaultChoresRequireApproval = false,
      defaultMaxWearsBeforeWash = 2,
      wardrobeDefaultPrivate = true,
      bodyCareExpiryWarningDays = 30,
      bodyCareDefaultPrivate = true
    )
    val remoteCloudSettings = com.example.familyos.data.remote.CloudHouseholdWorkspaceSettings(
      id = "settings",
      defaultChoresRequireApproval = true,
      autoGenerateMealChores = false,
      choreStreakBonusEnabled = false,
      defaultMaxWearsBeforeWash = 4L,
      autoCreateLaundryChoreFromWashQueue = false,
      bodyCareExpiryWarningDays = 45L,
      autoSuggestBodyCareRefills = false,
      choreRemindersEnabled = false,
      choreDailyDigestTime = "18:00",
      wardrobeWashRemindersEnabled = false,
      bodyCareRemindersEnabled = false,
      bodyCareDefaultMorningTime = "06:45",
      bodyCareDefaultEveningTime = "21:45"
    )
    val syncedApp = remoteCloudSettings.applyToAppSettings(localApp)
    assertTrue(syncedApp.defaultChoresRequireApproval)
    assertFalse(syncedApp.autoGenerateMealChores)
    assertFalse(syncedApp.choreStreakBonusEnabled)
    assertEquals(4, syncedApp.defaultMaxWearsBeforeWash)
    assertFalse(syncedApp.autoCreateLaundryChoreFromWashQueue)
    assertEquals(45, syncedApp.bodyCareExpiryWarningDays)
    assertFalse(syncedApp.autoSuggestBodyCareRefills)
    // Device-local privacy defaults MUST NOT be overwritten by cloud workspace sync
    assertTrue(syncedApp.wardrobeDefaultPrivate)
    assertTrue(syncedApp.bodyCareDefaultPrivate)

    val syncedReminders = remoteCloudSettings.toReminderSettings()
    assertFalse(syncedReminders.choreRemindersEnabled)
    assertEquals("18:00", syncedReminders.choreDailyDigestTime)
    assertFalse(syncedReminders.wardrobeWashRemindersEnabled)
    assertFalse(syncedReminders.bodyCareRemindersEnabled)
    assertEquals("06:45", syncedReminders.bodyCareDefaultMorningTime)
    assertEquals("21:45", syncedReminders.bodyCareDefaultEveningTime)

    val mutablePayload = com.example.familyos.data.remote.CloudPayloadMapper.workspaceSettingsMutableFields(
      appSettings = syncedApp,
      foodBudget = com.example.familyos.model.FoodBudget(),
      reminderSettings = reminders,
      memberUids = listOf("uid_1")
    )
    assertTrue(mutablePayload.containsKey("defaultChoresRequireApproval"))
    assertTrue(mutablePayload.containsKey("defaultMaxWearsBeforeWash"))
    assertTrue(mutablePayload.containsKey("bodyCareExpiryWarningDays"))
    assertTrue(mutablePayload.containsKey("choreDailyDigestTime"))
    assertTrue(mutablePayload.containsKey("bodyCareDefaultMorningTime"))
    assertFalse(mutablePayload.containsKey("wardrobeDefaultPrivate"))
    assertFalse(mutablePayload.containsKey("bodyCareDefaultPrivate"))

    // 3. HouseholdBackupSnapshot serializes and restores Chores + Rewards + Logs alongside Kitchen/Wardrobe/BodyCare
    val snapshot = com.example.familyos.data.local.HouseholdBackupSnapshot(
      householdName = "Sanctuary 4-Space",
      appSettings = localApp.copy(bodyCareExpiryWarningDays = 60),
      reminderSettings = reminders,
      chores = listOf(
        com.example.familyos.model.HouseholdChore(
          id = "chore_b1",
          title = "Fold Laundry",
          zone = com.example.familyos.model.ChoreZone.LAUNDRY,
          points = 25,
          dueDateString = "2026-11-25",
          requiresApproval = true
        )
      ),
      choreRewards = listOf(
        com.example.familyos.model.ChoreReward(
          id = "rew_b1",
          title = "Game Night Pick",
          pointCost = 50
        )
      ),
      choreActivityLogs = listOf(
        com.example.familyos.model.ChoreActivityLog(
          id = "clog_b1",
          choreId = "chore_b1",
          memberId = "m_1",
          memberName = "Alice",
          entryType = com.example.familyos.model.ChoreLogEntryType.CHORE_APPROVED,
          title = "Fold Laundry",
          pointsDelta = 25,
          dateString = "2026-11-25"
        )
      )
    )
    val backupJson = com.example.familyos.data.local.StorageBackupManager.serializeSnapshot(snapshot)
    val decodedSnapshot = com.example.familyos.data.local.StorageBackupManager.deserializeSnapshot(backupJson)
    assertNotNull(decodedSnapshot)
    assertEquals(60, decodedSnapshot!!.appSettings.bodyCareExpiryWarningDays)
    assertEquals("06:30", decodedSnapshot.reminderSettings.bodyCareDefaultMorningTime)
    assertEquals(1, decodedSnapshot.chores.size)
    assertEquals("Fold Laundry", decodedSnapshot.chores.first().title)
    assertEquals(1, decodedSnapshot.choreRewards.size)
    assertEquals(1, decodedSnapshot.choreActivityLogs.size)
    assertEquals(25, decodedSnapshot.choreActivityLogs.first().pointsDelta)

    // 4. Configurable PAO warning window days affects Body Care expiry & refill alerts
    val product = com.example.familyos.model.BodyCareProduct(
      id = "bp_window",
      name = "Gentle Cleanser",
      category = com.example.familyos.model.BodyCareCategory.SKINCARE,
      stockLevel = com.example.familyos.model.StockLevel.FULL,
      openedDate = "2026-07-05",
      paoMonths = 6 // Effective expiry: 2027-01-05 (41 days after 2026-11-25)
    )
    val defaultWindow = com.example.familyos.domain.WardrobeBodyCareEngine.assessProductExpiry(
      product = product,
      todayDate = "2026-11-25",
      warningDays = 30
    )
    assertEquals(com.example.familyos.model.ProductExpiryState.FRESH, defaultWindow.state)
    assertFalse(com.example.familyos.domain.WardrobeBodyCareEngine.productNeedsRefill(product, "2026-11-25", warningDays = 30))

    val expandedWindow = com.example.familyos.domain.WardrobeBodyCareEngine.assessProductExpiry(
      product = product,
      todayDate = "2026-11-25",
      warningDays = 45
    )
    assertEquals(com.example.familyos.model.ProductExpiryState.EXPIRING_SOON, expandedWindow.state)
    assertTrue(com.example.familyos.domain.WardrobeBodyCareEngine.productNeedsRefill(product, "2026-11-25", warningDays = 45))
  }

  @Test
  fun choresSystem_checklistsSuppliesManualsSchedulesAndPhotoProof() {
    val members = listOf(
      FamilyMember(id = "m_1", name = "Sarah", role = "Creator", avatarColorHex = "#10B981"),
      FamilyMember(id = "m_2", name = "Leo", role = "Child", avatarColorHex = "#F59E0B")
    )

    // 1. Starter chores include multi-step checklists, linked cleaning supplies, time blocks, and SOP/Manual attachments
    val starters = com.example.familyos.domain.ChoreEngine.starterChores(members, "2026-11-25")
    assertTrue(starters.size >= 4)
    val dishwasherChore = starters.first { it.id == "chore_starter_dishes" }
    assertEquals(com.example.familyos.model.ChoreTimeBlock.EVENING, dishwasherChore.timeBlock)
    assertEquals(15, dishwasherChore.estimatedDurationMinutes)
    assertTrue(dishwasherChore.checklist.size >= 3)
    assertTrue(dishwasherChore.requiredSupplyIds.contains("supply_dishwasher_pods"))
    assertTrue(dishwasherChore.attachments.isNotEmpty())

    // 2. Interactive checklist step toggling & progress calculation
    val secondStepId = dishwasherChore.checklist[1].id
    assertFalse(dishwasherChore.checklist[1].isCompleted)
    val afterSecondStep = com.example.familyos.domain.ChoreEngine.toggleChecklistStep(dishwasherChore, secondStepId)
    val (doneCount, totalCount) = com.example.familyos.domain.ChoreEngine.checklistProgress(afterSecondStep)
    assertEquals(2, doneCount) // step 0 was initially true, step 1 toggled to true
    assertEquals(dishwasherChore.checklist.size, totalCount)

    // 3. Completing a recurring chore resets checklist steps for the next cycle while child submission awaits approval
    val childSubmission = com.example.familyos.domain.ChoreEngine.completeChoreTransition(
      chore = afterSecondStep.copy(
        requiresApproval = true,
        beforePhotoUri = "file:///internal/before.jpg",
        afterPhotoUri = "file:///internal/after.jpg"
      ),
      actorMember = members[1], // Child -> requires approval
      isActorParentOrCreator = false,
      members = members,
      todayDate = "2026-11-25"
    )
    assertEquals(com.example.familyos.model.ChoreStatus.AWAITING_APPROVAL, childSubmission.updatedChore.status)
    assertTrue(childSubmission.updatedChore.checklist.all { it.isCompleted })
    assertEquals("file:///internal/before.jpg", childSubmission.updatedChore.beforePhotoUri)
    assertEquals("file:///internal/after.jpg", childSubmission.updatedChore.afterPhotoUri)

    val parentApproval = com.example.familyos.domain.ChoreEngine.approveChoreTransition(
      chore = childSubmission.updatedChore,
      approverName = "Sarah",
      members = members,
      todayDate = "2026-11-25"
    )
    // Rolled over to next day with fresh unchecked checklist steps and cleared proof photos
    assertEquals("2026-11-26", parentApproval.updatedChore.dueDateString)
    assertEquals(com.example.familyos.model.ChoreStatus.PENDING, parentApproval.updatedChore.status)
    assertTrue(parentApproval.updatedChore.checklist.none { it.isCompleted })
    assertEquals("", parentApproval.updatedChore.beforePhotoUri)
    assertEquals("", parentApproval.updatedChore.afterPhotoUri)

    // 4. Dedicated Cleaning Supplies Inventory & 1-tap sync to Kitchen Shopping List
    val supplies = com.example.familyos.domain.ChoreEngine.starterSupplies()
    assertTrue(supplies.size >= 7)
    val lowSupply = supplies.first { it.id == "supply_glass_cleaner" }
    assertTrue(com.example.familyos.domain.ChoreEngine.supplyNeedsRestock(lowSupply))

    val restockGrocery = com.example.familyos.domain.ChoreEngine.buildSupplyRestockGroceryItem(
      supply = lowSupply,
      addedByName = "Sarah"
    )
    assertEquals("groc_supply_supply_glass_cleaner", restockGrocery.id)
    assertEquals(com.example.familyos.model.GroceryRestockReason.LOW_STOCK, restockGrocery.restockReason)
    assertTrue(restockGrocery.name.contains("Chores Supply"))

    val cycledSupply = com.example.familyos.domain.ChoreEngine.cycleSupplyStockLevel(lowSupply)
    assertEquals(com.example.familyos.model.StockLevel.EMPTY, cycledSupply.stockLevel)

    // 5. 7-Day Schedule & Time-Block grouping + Member Daily Workload Minutes
    val dayChores = com.example.familyos.domain.ChoreEngine.choresScheduledForDay(starters, "2026-11-25")
    val groupedByBlock = com.example.familyos.domain.ChoreEngine.groupChoresByTimeBlock(dayChores)
    assertTrue(groupedByBlock[com.example.familyos.model.ChoreTimeBlock.EVENING].orEmpty().isNotEmpty())
    val workloadMap = com.example.familyos.domain.ChoreEngine.computeMemberDailyMinutes(starters, members, "2026-11-25")
    assertTrue(workloadMap.values.sum() > 0)

    // 6. Cloud payload & JSON converters for checklist, SOP attachments, and chore supplies
    val checklistJson = com.example.familyos.data.local.JsonHelper.choreChecklistToJson(dishwasherChore.checklist)
    val decodedChecklist = com.example.familyos.data.local.JsonHelper.jsonToChoreChecklist(checklistJson)
    assertEquals(dishwasherChore.checklist.size, decodedChecklist.size)

    val attachmentsJson = com.example.familyos.data.local.JsonHelper.choreAttachmentsToJson(dishwasherChore.attachments)
    val decodedAttachments = com.example.familyos.data.local.JsonHelper.jsonToChoreAttachments(attachmentsJson)
    assertEquals(dishwasherChore.attachments.size, decodedAttachments.size)
    assertEquals(dishwasherChore.attachments.first().applianceModel, decodedAttachments.first().applianceModel)

    val supplyPayload = com.example.familyos.data.remote.CloudPayloadMapper.choreSupplyCreatePayload(
      uid = "uid_1",
      householdId = "house_1",
      memberUids = listOf("uid_1"),
      supply = lowSupply
    )
    assertEquals("Ammonia-Free Glass & Mirror Mist", supplyPayload["name"])
    assertEquals("LOW", supplyPayload["stockLevel"])
  }

  @Test
  fun testSpaceInventoryWorkspace_strictPerSpaceFiltering_and_printableRows() {
    val members = listOf(FamilyMember(id = "mem_1", name = "Sarah", role = "Parent"))
    val choreSupply = com.example.familyos.domain.ChoreEngine.starterSupplies().first()
    val wardrobeGarment = com.example.familyos.domain.WardrobeBodyCareEngine.starterWardrobeItems(members).first()
    val bodyCareProduct = com.example.familyos.domain.WardrobeBodyCareEngine.starterBodyCareProducts(members).first()

    val choreEntry = com.example.familyos.ui.components.SpaceInventoryAdapters.mapChoreSupply(
      supply = choreSupply,
      visualMeta = com.example.familyos.ui.components.SpaceItemVisualMeta(
        locationZone = "Under Kitchen Sink",
        subLocationSpot = "Left Caddy"
      )
    )
    val wardrobeEntry = com.example.familyos.ui.components.SpaceInventoryAdapters.mapWardrobeItem(
      item = wardrobeGarment,
      visualMeta = com.example.familyos.ui.components.SpaceItemVisualMeta(
        locationZone = "Master Closet Rack",
        subLocationSpot = "Top Rail"
      )
    )
    val bodyCareEntry = com.example.familyos.ui.components.SpaceInventoryAdapters.mapBodyCareProduct(
      product = bodyCareProduct,
      todayIso = "2026-11-26",
      warningDays = 30,
      visualMeta = com.example.familyos.ui.components.SpaceItemVisualMeta(
        locationZone = "Top Vanity Mirror Shelf",
        subLocationSpot = "AM Tray"
      )
    )

    val combined = listOf(choreEntry, wardrobeEntry, bodyCareEntry)

    // Strict per-space filtering: Chores space returns ONLY Chores supplies
    val choresFiltered = com.example.familyos.ui.components.filterSpaceInventoryEntries(
      entries = combined,
      activeSpace = com.example.familyos.ui.components.HouseholdInventorySpace.CHORES,
      selectedZone = null,
      onlyLowOrOut = false,
      onlyAlerts = false,
      searchQuery = ""
    )
    assertEquals(1, choresFiltered.size)
    assertEquals(com.example.familyos.ui.components.HouseholdInventorySpace.CHORES, choresFiltered.first().space)
    assertEquals("CHORES", choresFiltered.first().toPrintableRow().spaceKey)

    // Strict per-space filtering: Wardrobe space returns ONLY Wardrobe garments
    val wardrobeFiltered = com.example.familyos.ui.components.filterSpaceInventoryEntries(
      entries = combined,
      activeSpace = com.example.familyos.ui.components.HouseholdInventorySpace.WARDROBE,
      selectedZone = null,
      onlyLowOrOut = false,
      onlyAlerts = false,
      searchQuery = ""
    )
    assertEquals(1, wardrobeFiltered.size)
    assertEquals(com.example.familyos.ui.components.HouseholdInventorySpace.WARDROBE, wardrobeFiltered.first().space)
    assertEquals("WARDROBE", wardrobeFiltered.first().toPrintableRow().spaceKey)

    // Strict per-space filtering: Body Care space returns ONLY Body Care products
    val bodyCareFiltered = com.example.familyos.ui.components.filterSpaceInventoryEntries(
      entries = combined,
      activeSpace = com.example.familyos.ui.components.HouseholdInventorySpace.BODY_CARE,
      selectedZone = null,
      onlyLowOrOut = false,
      onlyAlerts = false,
      searchQuery = ""
    )
    assertEquals(1, bodyCareFiltered.size)
    assertEquals(com.example.familyos.ui.components.HouseholdInventorySpace.BODY_CARE, bodyCareFiltered.first().space)
    assertEquals("BODY_CARE", bodyCareFiltered.first().toPrintableRow().spaceKey)
  }

  @Test
  fun testBodyCareSystemRebuild_interactiveSteps_diaryPhotos_attachments_and_schedule() {
    val members = listOf(
      FamilyMember(id = "mem_1", name = "Sarah", role = "Parent"),
      FamilyMember(id = "mem_2", name = "Mark", role = "Parent"),
      FamilyMember(id = "mem_3", name = "Chloe", role = "Child")
    )
    val starterRoutines = com.example.familyos.domain.WardrobeBodyCareEngine.starterBodyCareRoutines(members)
    val starterProducts = com.example.familyos.domain.WardrobeBodyCareEngine.starterBodyCareProducts(members, "2026-11-26")

    assertEquals(3, starterRoutines.size)
    assertEquals(4, starterProducts.size)

    val amRoutine = starterRoutines.first { it.id == "b_rout_am_1" }
    assertEquals(4, amRoutine.resolvedStepItems.size)
    assertEquals(0, amRoutine.completedStepCount)
    assertTrue(amRoutine.totalWaitSeconds >= 270)
    assertEquals(2, amRoutine.attachments.size)
    assertEquals("Daily Antioxidant + SPF", amRoutine.skinCyclingTag)

    // Toggle step 1 & step 3
    val toggledOnce = com.example.familyos.domain.WardrobeBodyCareEngine.toggleRoutineStep(
      amRoutine,
      "b_rout_am_1_s1"
    )
    assertEquals(1, toggledOnce.completedStepCount)
    val toggledTwice = com.example.familyos.domain.WardrobeBodyCareEngine.toggleRoutineStep(
      toggledOnce,
      "b_rout_am_1_s3"
    )
    assertEquals(2, toggledTwice.completedStepCount)

    // Complete routine with Before/After progress diary photos & skin feel
    val completion = com.example.familyos.domain.WardrobeBodyCareEngine.completeRoutineTransition(
      routine = toggledTwice,
      actorMemberId = "mem_1",
      actorMemberName = "Sarah",
      ownerUid = "uid_sarah",
      todayDate = "2026-11-26",
      beforePhotoUri = "content://media/picker/before_am.jpg",
      afterPhotoUri = "content://media/picker/after_am.jpg",
      skinFeel = com.example.familyos.model.BodyCareSkinFeel.GLOWING_SMOOTH,
      diaryNotes = "Ceramide cream + Mineral SPF 50 layered cleanly after 2m wait"
    )
    assertEquals(4, completion.updatedRoutine.completedStepCount)
    assertEquals("content://media/picker/before_am.jpg", completion.log.beforePhotoUri)
    assertEquals("content://media/picker/after_am.jpg", completion.log.afterPhotoUri)
    assertEquals(com.example.familyos.model.BodyCareSkinFeel.GLOWING_SMOOTH, completion.log.skinFeel)
    assertEquals(2, completion.log.completedStepsCount)
    assertEquals(4, completion.log.totalStepsCount)

    // Verify Room Entity round-tripping for Routine, Product, and Log
    val routineRoundTrip = completion.updatedRoutine
      .copy(referencePhotoUri = "content://media/picker/routine_ref.jpg")
      .toEntity()
      .toModel()
    assertEquals("content://media/picker/routine_ref.jpg", routineRoundTrip.referencePhotoUri)
    assertEquals(4, routineRoundTrip.resolvedStepItems.size)
    assertEquals(2, routineRoundTrip.attachments.size)
    assertEquals("Daily Antioxidant + SPF", routineRoundTrip.skinCyclingTag)

    val spfProduct = starterProducts.first { it.id == "b_prod_1" }.copy(
      referencePhotoUri = "content://media/picker/spf50.jpg"
    )
    val productRoundTrip = spfProduct.toEntity().toModel()
    assertEquals("content://media/picker/spf50.jpg", productRoundTrip.referencePhotoUri)
    assertTrue(productRoundTrip.activeIngredients.contains("Zinc Oxide"))
    assertEquals(1, productRoundTrip.attachments.size)
    assertEquals("Used daily by whole family", productRoundTrip.notes)

    val logRoundTrip = completion.log.toEntity().toModel()
    assertEquals("Morning Hydration & SPF", logRoundTrip.routineTitle)
    assertEquals("content://media/picker/before_am.jpg", logRoundTrip.beforePhotoUri)
    assertEquals("content://media/picker/after_am.jpg", logRoundTrip.afterPhotoUri)
    assertEquals(com.example.familyos.model.BodyCareSkinFeel.GLOWING_SMOOTH, logRoundTrip.skinFeel)
    assertEquals(2, logRoundTrip.completedStepsCount)
    assertEquals(4, logRoundTrip.totalStepsCount)

    // Verify 7-day schedule filtering & time-blocked grouping
    val mondayScheduled = com.example.familyos.domain.WardrobeBodyCareEngine.routinesScheduledForDayCode(
      routines = starterRoutines,
      dayCode = "MON"
    )
    assertEquals(2, mondayScheduled.size) // Daily AM & PM routines

    val sundayScheduled = com.example.familyos.domain.WardrobeBodyCareEngine.routinesScheduledForDayCode(
      routines = starterRoutines,
      dayCode = "SUN"
    )
    assertEquals(3, sundayScheduled.size) // Daily AM, PM + Sunday Weekly Hair/Body Reset
    val sundayByPeriod = com.example.familyos.domain.WardrobeBodyCareEngine.groupRoutinesByPeriod(sundayScheduled)
    assertEquals(1, sundayByPeriod[com.example.familyos.model.BodyCarePeriod.MORNING]?.size)
    assertEquals(1, sundayByPeriod[com.example.familyos.model.BodyCarePeriod.EVENING]?.size)
    assertEquals(1, sundayByPeriod[com.example.familyos.model.BodyCarePeriod.WEEKLY]?.size)

    val sundayMemberMinutes = com.example.familyos.domain.WardrobeBodyCareEngine.computeMemberDailyRitualMinutes(
      routines = starterRoutines,
      members = members,
      dayCode = "SUN"
    )
    assertEquals(16, sundayMemberMinutes["Sarah"]) // 7m AM + 9m PM
    assertEquals(20, sundayMemberMinutes["Chloe"]) // 20m Sunday Scalp & Body Reset
  }

  @Test
  fun testWardrobeOutfitStudio_categories_seasonalReadiness_transparentCutout_and_aiStylist() {
    val members = listOf(
      com.example.familyos.model.FamilyMember(id = "mem_1", name = "Sarah", role = "Mom"),
      com.example.familyos.model.FamilyMember(id = "mem_2", name = "Mark", role = "Dad")
    )

    // 1. Starter inventory covers Clothes/Tops, Caps, Scarfs, Pants/Bottoms, Dresses, Outerwear, and Shoes
    val starterItems = com.example.familyos.domain.WardrobeBodyCareEngine.starterWardrobeItems(members)
    val categoriesPresent = starterItems.map { it.category }.toSet()
    assertTrue(categoriesPresent.contains(com.example.familyos.model.WardrobeCategory.TOPS))
    assertTrue(categoriesPresent.contains(com.example.familyos.model.WardrobeCategory.CAPS))
    assertTrue(categoriesPresent.contains(com.example.familyos.model.WardrobeCategory.SCARFS))
    assertTrue(categoriesPresent.contains(com.example.familyos.model.WardrobeCategory.BOTTOMS))
    assertTrue(categoriesPresent.contains(com.example.familyos.model.WardrobeCategory.DRESSES_SUITS))
    assertTrue(categoriesPresent.contains(com.example.familyos.model.WardrobeCategory.SHOES))
    assertTrue(categoriesPresent.contains(com.example.familyos.model.WardrobeCategory.OUTERWEAR))

    // 2. Seasonal Readiness Checklist evaluates what is needed for each season and builds Shopping List items
    val winterReport = com.example.familyos.domain.WardrobeBodyCareEngine.evaluateSeasonalReadiness(
      items = starterItems,
      season = com.example.familyos.model.WardrobeSeason.WINTER,
      memberName = "Household"
    )
    assertEquals(7, winterReport.categories.size)
    // Cashmere Plaid Winter Scarf is present and CLEAN in Winter
    val scarfReadiness = winterReport.categories.first {
      it.requirement.category == com.example.familyos.model.WardrobeCategory.SCARFS
    }
    assertTrue(scarfReadiness.isSatisfied)
    assertEquals(1, scarfReadiness.cleanReadyCount)

    // Missing Winter Dress requirement can be pushed to Shared Shopping List
    val dressReadiness = winterReport.categories.first {
      it.requirement.category == com.example.familyos.model.WardrobeCategory.DRESSES_SUITS
    }
    assertFalse(dressReadiness.isSatisfied)
    val missingGrocery = com.example.familyos.domain.WardrobeBodyCareEngine.buildMissingSeasonalEssentialGroceryItem(
      season = com.example.familyos.model.WardrobeSeason.WINTER,
      requirement = dressReadiness.requirement,
      memberId = "mem_1",
      memberName = "Sarah",
      addedByMemberName = "Sarah"
    )
    assertTrue(missingGrocery.name.contains("Winter"))
    assertTrue(missingGrocery.storageLocationName.contains("Wardrobe"))

    // 3. Transparent Cutout Processor color distance & Room Entity round-trip persistence
    val distSame = com.example.familyos.domain.GarmentCutoutProcessor.colorDistance(
      0xFFFAFAFA.toInt(),
      0xFFF8F9FA.toInt()
    )
    assertTrue("Near-identical background pixels should have distance < 10", distSame < 10.0)
    val distContrast = com.example.familyos.domain.GarmentCutoutProcessor.colorDistance(
      0xFFFAFAFA.toInt(),
      0xFF2B4C6E.toInt()
    )
    assertTrue("Indigo garment pixel vs white backdrop should exceed threshold", distContrast > 120.0)

    val customCap = starterItems.first { it.category == com.example.familyos.model.WardrobeCategory.CAPS }.copy(
      photoUri = "content://media/picker/sun_cap_raw.jpg",
      cutoutPhotoUri = "file:///data/user/0/com.example/files/wardrobe_cutouts/cap_cutout.png",
      cutoutThreshold = 42,
      featherEdges = true,
      notes = "Favorite summer market cap"
    )
    val capRoundTrip = customCap.toEntity().toModel()
    assertEquals("content://media/picker/sun_cap_raw.jpg", capRoundTrip.photoUri)
    assertEquals("content://media/picker/sun_cap_raw.jpg", capRoundTrip.effectiveDisplayPhotoUri)
    assertEquals("content://media/picker/sun_cap_raw.jpg", capRoundTrip.effectiveTransparentUri)
    assertEquals("Favorite summer market cap", capRoundTrip.notes)

    // 4. Drag-and-Drop Outfit Canvas placements & AI Outfit Stylist deterministic setups
    val suggestions = com.example.familyos.domain.AiOutfitStylistEngine.generateDeterministicOutfitSetups(
      items = starterItems,
      season = com.example.familyos.model.WardrobeSeason.SPRING,
      weatherTag = "Warm & Sunny",
      occasion = "Daily Casual",
      memberId = "mem_1",
      memberName = "Sarah"
    )
    assertTrue("AI Outfit Stylist should generate at least 2 matching setups", suggestions.size >= 2)
    val topSuggestion = suggestions.first()
    assertTrue(topSuggestion.colorHarmonyScore >= 85)
    assertTrue(topSuggestion.allItemsClean)
    assertTrue(topSuggestion.placements.isNotEmpty())

    val savedOutfit = topSuggestion.toOutfitPlan(
      dateString = "2026-11-26",
      canvasMode = com.example.familyos.model.OutfitCanvasMode.FREEFORM_COLLAGE
    )
    val outfitRoundTrip = savedOutfit.toEntity().toModel()
    assertEquals(com.example.familyos.model.OutfitCanvasMode.FREEFORM_COLLAGE, outfitRoundTrip.canvasMode)
    assertEquals(com.example.familyos.model.WardrobeSeason.SPRING, outfitRoundTrip.season)
    assertEquals(savedOutfit.canvasPlacements.size, outfitRoundTrip.canvasPlacements.size)
    assertTrue(outfitRoundTrip.colorHarmonyNote.contains("Harmony"))
    assertTrue(outfitRoundTrip.aiStylistRationale.isNotBlank())

    // 5. CloudPayloadMapper -> Cloud*.toDomainModel() round-trip verification for Wardrobe & Body Care
    val capPayload = com.example.familyos.data.remote.CloudPayloadMapper.wardrobeItemMutableFields(
      item = customCap,
      ownerUid = "uid_1",
      memberUids = listOf("uid_1")
    )
    val cloudCap = com.example.familyos.data.remote.CloudWardrobeItem(
      id = customCap.id,
      name = capPayload["name"] as String,
      category = capPayload["category"] as String,
      season = capPayload["season"] as String,
      notes = capPayload["notes"] as String
    ).toDomainModel()
    assertEquals(com.example.familyos.model.WardrobeCategory.CAPS, cloudCap.category)
    assertEquals("file:///data/user/0/com.example/files/wardrobe_cutouts/cap_cutout.png", cloudCap.cutoutPhotoUri)
    assertEquals(42, cloudCap.cutoutThreshold)
    assertEquals("Favorite summer market cap", cloudCap.notes)

    val outfitPayload = com.example.familyos.data.remote.CloudPayloadMapper.outfitPlanMutableFields(
      outfit = savedOutfit,
      ownerUid = "uid_1",
      memberUids = listOf("uid_1")
    )
    val cloudOutfit = com.example.familyos.data.remote.CloudOutfitPlan(
      id = savedOutfit.id,
      dateString = savedOutfit.dateString,
      title = outfitPayload["title"] as String,
      itemIds = savedOutfit.itemIds,
      notes = outfitPayload["notes"] as String
    ).toDomainModel()
    assertEquals(com.example.familyos.model.OutfitCanvasMode.FREEFORM_COLLAGE, cloudOutfit.canvasMode)
    assertEquals(com.example.familyos.model.WardrobeSeason.SPRING, cloudOutfit.season)
    assertEquals(savedOutfit.canvasPlacements.size, cloudOutfit.canvasPlacements.size)

    val starterRoutine = com.example.familyos.domain.WardrobeBodyCareEngine.starterBodyCareRoutines(members).first()
    val routinePayload = com.example.familyos.data.remote.CloudPayloadMapper.bodyCareRoutineMutableFields(
      routine = starterRoutine,
      ownerUid = "uid_1",
      memberUids = listOf("uid_1")
    )
    val cloudRoutine = com.example.familyos.data.remote.CloudBodyCareRoutine(
      id = starterRoutine.id,
      title = routinePayload["title"] as String,
      steps = starterRoutine.steps,
      notes = routinePayload["notes"] as String
    ).toDomainModel()
    assertEquals(starterRoutine.resolvedStepItems.size, cloudRoutine.resolvedStepItems.size)
    assertEquals(starterRoutine.skinCyclingTag, cloudRoutine.skinCyclingTag)
    assertEquals(starterRoutine.attachments.size, cloudRoutine.attachments.size)

    val starterProduct = com.example.familyos.domain.WardrobeBodyCareEngine.starterBodyCareProducts(members).first()
      .copy(referencePhotoUri = "content://media/picker/spf_cloud.jpg")
    val productPayload = com.example.familyos.data.remote.CloudPayloadMapper.bodyCareProductMutableFields(
      product = starterProduct,
      ownerUid = "uid_1",
      memberUids = listOf("uid_1")
    )
    val cloudProduct = com.example.familyos.data.remote.CloudBodyCareProduct(
      id = starterProduct.id,
      name = productPayload["name"] as String,
      notes = productPayload["notes"] as String
    ).toDomainModel()
    assertEquals("content://media/picker/spf_cloud.jpg", cloudProduct.referencePhotoUri)
    assertEquals(starterProduct.activeIngredients, cloudProduct.activeIngredients)
    assertEquals(starterProduct.attachments.size, cloudProduct.attachments.size)

    val diaryLog = com.example.familyos.model.BodyCareLog(
      id = "bc_log_cloud_1",
      routineId = starterRoutine.id,
      routineTitle = "Morning Hydration & SPF",
      dateString = "2026-11-26",
      beforePhotoUri = "content://media/picker/before.jpg",
      afterPhotoUri = "content://media/picker/after.jpg",
      skinFeel = com.example.familyos.model.BodyCareSkinFeel.GLOWING_SMOOTH,
      diaryNotes = "Zero irritation",
      completedStepsCount = 4,
      totalStepsCount = 4
    )
    val logPayload = com.example.familyos.data.remote.CloudPayloadMapper.bodyCareLogCreatePayload(
      uid = "uid_1",
      householdId = "hh_1",
      memberUids = listOf("uid_1"),
      log = diaryLog
    )
    val cloudLog = com.example.familyos.data.remote.CloudBodyCareLog(
      id = diaryLog.id,
      routineId = diaryLog.routineId,
      routineTitle = logPayload["routineTitle"] as String
    ).toDomainModel()
    assertEquals("Morning Hydration & SPF", cloudLog.routineTitle)
    assertEquals("content://media/picker/before.jpg", cloudLog.beforePhotoUri)
    assertEquals("content://media/picker/after.jpg", cloudLog.afterPhotoUri)
    assertEquals(com.example.familyos.model.BodyCareSkinFeel.GLOWING_SMOOTH, cloudLog.skinFeel)
    assertEquals("Zero irritation", cloudLog.diaryNotes)
    assertEquals(4, cloudLog.completedStepsCount)

    // 6. Vertical Full-Body Anatomical Ordering, Semantic Z-Layering & Smart Auto-Layering
    val capItem = starterItems.first { it.category == com.example.familyos.model.WardrobeCategory.CAPS }
    val scarfItem = starterItems.first { it.category == com.example.familyos.model.WardrobeCategory.SCARFS }
    val topItem = starterItems.first { it.category == com.example.familyos.model.WardrobeCategory.TOPS }
    val coatItem = starterItems.first { it.category == com.example.familyos.model.WardrobeCategory.OUTERWEAR }
    val pantsItem = starterItems.first { it.category == com.example.familyos.model.WardrobeCategory.BOTTOMS }
    val shoesItem = starterItems.first { it.category == com.example.familyos.model.WardrobeCategory.SHOES }
    val dressItem = starterItems.first { it.category == com.example.familyos.model.WardrobeCategory.DRESSES_SUITS }

    val fullBodyPlacements = com.example.familyos.domain.AiOutfitStylistEngine.buildPlacementsForItems(
      items = listOf(capItem, scarfItem, topItem, coatItem, pantsItem, shoesItem),
      mode = com.example.familyos.model.OutfitCanvasMode.HEAD_TO_TOE_SLOTS
    )
    val byRole = fullBodyPlacements.associateBy { it.slotRole }
    assertTrue(byRole[com.example.familyos.model.OutfitSlotRole.HEAD_CAP]!!.normalizedY < byRole[com.example.familyos.model.OutfitSlotRole.NECK_SCARF]!!.normalizedY)
    assertTrue(byRole[com.example.familyos.model.OutfitSlotRole.NECK_SCARF]!!.normalizedY < byRole[com.example.familyos.model.OutfitSlotRole.UPPER_TOP]!!.normalizedY)
    assertTrue(byRole[com.example.familyos.model.OutfitSlotRole.UPPER_TOP]!!.normalizedY < byRole[com.example.familyos.model.OutfitSlotRole.LOWER_PANTS]!!.normalizedY)
    assertTrue(byRole[com.example.familyos.model.OutfitSlotRole.LOWER_PANTS]!!.normalizedY < byRole[com.example.familyos.model.OutfitSlotRole.FEET_SHOES]!!.normalizedY)
    // Semantic depth: Pants < Top < Outerwear < Scarf < Cap
    assertTrue(byRole[com.example.familyos.model.OutfitSlotRole.LOWER_PANTS]!!.zIndex < byRole[com.example.familyos.model.OutfitSlotRole.UPPER_TOP]!!.zIndex)
    assertTrue(byRole[com.example.familyos.model.OutfitSlotRole.UPPER_TOP]!!.zIndex < byRole[com.example.familyos.model.OutfitSlotRole.OUTER_LAYER]!!.zIndex)
    assertTrue(byRole[com.example.familyos.model.OutfitSlotRole.OUTER_LAYER]!!.zIndex < byRole[com.example.familyos.model.OutfitSlotRole.NECK_SCARF]!!.zIndex)
    assertTrue(byRole[com.example.familyos.model.OutfitSlotRole.NECK_SCARF]!!.zIndex < byRole[com.example.familyos.model.OutfitSlotRole.HEAD_CAP]!!.zIndex)

    // Smart auto-layering: dropping a Dress replaces Top & Pants while keeping Cap, Scarf, Coat, Shoes
    val withDress = com.example.familyos.domain.AiOutfitStylistEngine.applySmartBodyPlacement(
      currentPlacements = fullBodyPlacements,
      item = dressItem,
      mode = com.example.familyos.model.OutfitCanvasMode.HEAD_TO_TOE_SLOTS
    )
    val dressRoles = withDress.map { it.slotRole }.toSet()
    assertTrue(com.example.familyos.model.OutfitSlotRole.FULL_DRESS in dressRoles)
    assertFalse(com.example.familyos.model.OutfitSlotRole.UPPER_TOP in dressRoles)
    assertFalse(com.example.familyos.model.OutfitSlotRole.LOWER_PANTS in dressRoles)
    assertTrue(com.example.familyos.model.OutfitSlotRole.OUTER_LAYER in dressRoles)
    assertTrue(com.example.familyos.model.OutfitSlotRole.NECK_SCARF in dressRoles)
    assertTrue(com.example.familyos.model.OutfitSlotRole.HEAD_CAP in dressRoles)
    assertTrue(com.example.familyos.model.OutfitSlotRole.FEET_SHOES in dressRoles)

    // Dropping a Top back onto the body replaces Full Dress
    val backToTop = com.example.familyos.domain.AiOutfitStylistEngine.applySmartBodyPlacement(
      currentPlacements = withDress,
      item = topItem,
      mode = com.example.familyos.model.OutfitCanvasMode.HEAD_TO_TOE_SLOTS
    )
    assertTrue(backToTop.any { it.slotRole == com.example.familyos.model.OutfitSlotRole.UPPER_TOP })
    assertFalse(backToTop.any { it.slotRole == com.example.familyos.model.OutfitSlotRole.FULL_DRESS })
  }

  @Test
  fun testChores_multiMemberSharedCredit_softDeleteRestore_and_undoCheckoff() {
    val sarah = FamilyMember(id = "mem_sarah", name = "Sarah", role = "Mom")
    val mark = FamilyMember(id = "mem_mark", name = "Mark", role = "Dad")
    val leo = FamilyMember(id = "mem_leo", name = "Leo", role = "Child")
    val members = listOf(sarah, mark, leo)

    // 1. Multi-member assignment normalization, filtering, workload minutes, and shared credit completion
    val rawTeamChore = com.example.familyos.model.HouseholdChore(
      id = "chore_team_clean",
      title = "Clean Living Room Together",
      zone = com.example.familyos.model.ChoreZone.LIVING_ROOM,
      recurrence = com.example.familyos.model.ChoreRecurrence.ONCE,
      assignmentMode = com.example.familyos.model.ChoreAssignmentMode.ASSIGNED_MEMBER,
      assignedMemberIds = listOf("mem_sarah", "mem_leo"),
      points = 30,
      dueDateString = "2026-11-26",
      dueTime = "17:00",
      estimatedDurationMinutes = 25,
      checklist = listOf(
        com.example.familyos.model.ChoreChecklistItem(id = "s1", title = "Put toys away", isCompleted = true),
        com.example.familyos.model.ChoreChecklistItem(id = "s2", title = "Vacuum rug", isCompleted = false)
      )
    )
    val normalized = com.example.familyos.domain.ChoreEngine.normalizeChoreAssignments(rawTeamChore, members)
    assertEquals(listOf("mem_sarah", "mem_leo"), normalized.assignedMemberIds)
    assertEquals(listOf("Sarah", "Leo"), normalized.assignedMemberNames)
    assertEquals("mem_sarah", normalized.assignedMemberId)
    assertEquals("Sarah & Leo", normalized.assignedMemberName)
    assertEquals("Sarah & Leo", com.example.familyos.domain.ChoreEngine.formatAssigneeSummary(normalized, members))
    assertTrue(com.example.familyos.domain.ChoreEngine.isMemberAssignedToChore(normalized, "mem_sarah", "Sarah"))
    assertTrue(com.example.familyos.domain.ChoreEngine.isMemberAssignedToChore(normalized, "mem_leo", "Leo"))
    assertFalse(com.example.familyos.domain.ChoreEngine.isMemberAssignedToChore(normalized, "mem_mark", "Mark"))

    val dailyMins = com.example.familyos.domain.ChoreEngine.computeMemberDailyMinutes(
      chores = listOf(normalized),
      members = members,
      isoDate = "2026-11-26"
    )
    assertEquals(25, dailyMins["mem_sarah"])
    assertEquals(25, dailyMins["mem_leo"])
    assertEquals(0, dailyMins["mem_mark"])

    // Any assignee finishes -> ALL assigned members earn full points via separate ChoreActivityLog records
    val completion = com.example.familyos.domain.ChoreEngine.completeChoreTransition(
      chore = normalized,
      actorMember = leo,
      isActorParentOrCreator = false,
      members = members,
      nowMillis = 1764200000000L,
      todayDate = "2026-11-26"
    )
    assertEquals(com.example.familyos.model.ChoreStatus.COMPLETED, completion.updatedChore.status)
    assertEquals(2, completion.activityLogs.size)
    assertEquals(setOf("mem_sarah", "mem_leo"), completion.activityLogs.map { it.memberId }.toSet())
    assertTrue(completion.activityLogs.all { it.pointsDelta == 30 })
    assertEquals(completion.activityLogs.map { it.id }, completion.updatedChore.lastAwardedLogIds)
    assertTrue(com.example.familyos.domain.ChoreEngine.canUndoChoreCompletion(completion.updatedChore, "2026-11-26"))

    // 2. Undo Checkoff on completed one-time chore: reopens to PENDING, reverts all awarded log IDs, keeps checklist steps
    val undoOneTime = com.example.familyos.domain.ChoreEngine.undoChoreCompletionTransition(
      chore = completion.updatedChore,
      members = members
    )
    assertEquals(com.example.familyos.model.ChoreStatus.PENDING, undoOneTime.updatedChore.status)
    assertEquals(2, undoOneTime.removedLogIds.size)
    assertEquals(completion.activityLogs.map { it.id }.toSet(), undoOneTime.removedLogIds.toSet())
    assertTrue(undoOneTime.updatedChore.lastAwardedLogIds.isEmpty())
    // Checklist preserves prior checked state (step s1 checked, step s2 unchecked)
    assertEquals(2, undoOneTime.updatedChore.checklist.size)
    assertTrue(undoOneTime.updatedChore.checklist.first { it.id == "s1" }.isCompleted)
    assertFalse(undoOneTime.updatedChore.checklist.first { it.id == "s2" }.isCompleted)

    // 3. Undo submission on AWAITING_APPROVAL chore: reopens to PENDING, no logs to remove, keeps checklist steps
    val approvalChore = normalized.copy(id = "chore_approval_1", requiresApproval = true)
    val submitted = com.example.familyos.domain.ChoreEngine.completeChoreTransition(
      chore = approvalChore,
      actorMember = leo,
      isActorParentOrCreator = false,
      members = members,
      nowMillis = 1764200100000L,
      todayDate = "2026-11-26"
    )
    assertEquals(com.example.familyos.model.ChoreStatus.AWAITING_APPROVAL, submitted.updatedChore.status)
    assertTrue(submitted.activityLogs.isEmpty())
    val undoApproval = com.example.familyos.domain.ChoreEngine.undoChoreCompletionTransition(
      chore = submitted.updatedChore,
      members = members
    )
    assertEquals(com.example.familyos.model.ChoreStatus.PENDING, undoApproval.updatedChore.status)
    assertTrue(undoApproval.removedLogIds.isEmpty())
    assertTrue(undoApproval.updatedChore.checklist.first { it.id == "s1" }.isCompleted)

    // 4. Undo Checkoff on recurring SMART_ROTATION chore: rolls back dueDate, previous assignee, rotationIndex, logs, and checklist
    val recurringChore = com.example.familyos.model.HouseholdChore(
      id = "chore_daily_dishes",
      title = "Load Dishwasher",
      zone = com.example.familyos.model.ChoreZone.KITCHEN,
      recurrence = com.example.familyos.model.ChoreRecurrence.DAILY,
      assignmentMode = com.example.familyos.model.ChoreAssignmentMode.SMART_ROTATION,
      assignedMemberId = "mem_sarah",
      assignedMemberName = "Sarah",
      rotationMemberIds = listOf("mem_sarah", "mem_mark", "mem_leo"),
      rotationIndex = 0,
      points = 20,
      dueDateString = "2026-11-26",
      dueTime = "20:00",
      checklist = listOf(
        com.example.familyos.model.ChoreChecklistItem(id = "d1", title = "Rinse plates", isCompleted = true),
        com.example.familyos.model.ChoreChecklistItem(id = "d2", title = "Start cycle", isCompleted = true)
      )
    )
    val recurringCompleted = com.example.familyos.domain.ChoreEngine.completeChoreTransition(
      chore = recurringChore,
      actorMember = sarah,
      isActorParentOrCreator = true,
      members = members,
      nowMillis = 1764200200000L,
      todayDate = "2026-11-26"
    )
    assertEquals("2026-11-27", recurringCompleted.updatedChore.dueDateString)
    assertEquals("mem_mark", recurringCompleted.updatedChore.assignedMemberId)
    assertEquals(1, recurringCompleted.updatedChore.rotationIndex)
    assertTrue(com.example.familyos.domain.ChoreEngine.canUndoChoreCompletion(recurringCompleted.updatedChore, "2026-11-26"))

    val undoRecurring = com.example.familyos.domain.ChoreEngine.undoChoreCompletionTransition(
      chore = recurringCompleted.updatedChore,
      members = members
    )
    assertEquals(com.example.familyos.model.ChoreStatus.PENDING, undoRecurring.updatedChore.status)
    assertEquals("2026-11-26", undoRecurring.updatedChore.dueDateString)
    assertEquals("mem_sarah", undoRecurring.updatedChore.assignedMemberId)
    assertEquals("Sarah", undoRecurring.updatedChore.assignedMemberName)
    assertEquals(0, undoRecurring.updatedChore.rotationIndex)
    assertEquals(1, undoRecurring.removedLogIds.size)
    assertTrue(undoRecurring.updatedChore.checklist.all { it.isCompleted })

    // 5. Soft-delete into Trash Bin excludes chore from schedules, overdue, and stats; Restore brings it back
    val trashed = com.example.familyos.domain.ChoreEngine.softDeleteChore(
      chore = normalized.copy(dueDateString = "2026-11-20"),
      deletedByMemberName = "Mark",
      nowMillis = 1764200500000L
    )
    assertTrue(trashed.isDeleted)
    assertEquals(1764200500000L, trashed.deletedAtMillis)
    assertEquals("Mark", trashed.deletedByMemberName)
    assertFalse(com.example.familyos.domain.ChoreEngine.isChoreOverdue(trashed, "2026-11-26"))
    assertTrue(com.example.familyos.domain.ChoreEngine.choresScheduledForDay(listOf(trashed), "2026-11-20").isEmpty())

    val restored = com.example.familyos.domain.ChoreEngine.restoreDeletedChore(trashed)
    assertFalse(restored.isDeleted)
    assertEquals(0L, restored.deletedAtMillis)
    assertEquals("", restored.deletedByMemberName)
    assertTrue(com.example.familyos.domain.ChoreEngine.isChoreOverdue(restored, "2026-11-26"))

    // 6. CloudPayloadMapper -> CloudHouseholdChore.toDomainModel() round-trip parity for all 11 new fields
    val richChore = completion.updatedChore.copy(
      isDeleted = true,
      deletedAtMillis = 1764200900000L,
      deletedByMemberName = "Sarah"
    )
    val cloudFields = com.example.familyos.data.remote.CloudPayloadMapper.choreMutableFields(
      chore = richChore,
      memberUids = listOf("uid_1", "uid_2")
    )
    assertEquals(richChore.assignedMemberIds, cloudFields["assignedMemberIds"])
    assertEquals(richChore.assignedMemberNames, cloudFields["assignedMemberNames"])
    assertEquals(true, cloudFields["deleted"])
    assertEquals(1764200900000L, cloudFields["deletedAtMillis"])
    assertEquals("Sarah", cloudFields["deletedByMemberName"])
    assertEquals(richChore.lastAwardedLogIds, cloudFields["lastAwardedLogIds"])
    assertEquals(richChore.lastCompletionDueDate, cloudFields["lastCompletionDueDate"])
    assertEquals(richChore.lastCompletionAssignedMemberId, cloudFields["lastCompletionAssignedMemberId"])
    assertEquals(richChore.lastCompletionAssignedMemberName, cloudFields["lastCompletionAssignedMemberName"])
    assertEquals(richChore.lastCompletionRotationIndex.toLong(), cloudFields["lastCompletionRotationIndex"])
    assertEquals(richChore.lastCompletionChecklistJson, cloudFields["lastCompletionChecklistJson"])

    @Suppress("UNCHECKED_CAST")
    val cloudRoundTrip = com.example.familyos.data.remote.CloudHouseholdChore(
      id = richChore.id,
      title = cloudFields["title"] as String,
      assignmentMode = cloudFields["assignmentMode"] as String,
      assignedMemberId = cloudFields["assignedMemberId"] as String,
      assignedMemberName = cloudFields["assignedMemberName"] as String,
      assignedMemberIds = cloudFields["assignedMemberIds"] as List<String>,
      assignedMemberNames = cloudFields["assignedMemberNames"] as List<String>,
      deleted = cloudFields["deleted"] as Boolean,
      deletedAtMillis = cloudFields["deletedAtMillis"] as Long,
      deletedByMemberName = cloudFields["deletedByMemberName"] as String,
      lastAwardedLogIds = cloudFields["lastAwardedLogIds"] as List<String>,
      lastCompletionDueDate = cloudFields["lastCompletionDueDate"] as String,
      lastCompletionAssignedMemberId = cloudFields["lastCompletionAssignedMemberId"] as String,
      lastCompletionAssignedMemberName = cloudFields["lastCompletionAssignedMemberName"] as String,
      lastCompletionRotationIndex = (cloudFields["lastCompletionRotationIndex"] as Long).toInt(),
      lastCompletionChecklistJson = cloudFields["lastCompletionChecklistJson"] as String
    ).toDomainModel()
    assertEquals(richChore.assignedMemberIds, cloudRoundTrip.assignedMemberIds)
    assertEquals(richChore.assignedMemberNames, cloudRoundTrip.assignedMemberNames)
    assertEquals(true, cloudRoundTrip.isDeleted)
    assertEquals(1764200900000L, cloudRoundTrip.deletedAtMillis)
    assertEquals("Sarah", cloudRoundTrip.deletedByMemberName)
    assertEquals(richChore.lastAwardedLogIds, cloudRoundTrip.lastAwardedLogIds)
    assertEquals(richChore.lastCompletionDueDate, cloudRoundTrip.lastCompletionDueDate)
    assertEquals(richChore.lastCompletionChecklistJson, cloudRoundTrip.lastCompletionChecklistJson)
  }

  @Test
  fun testNotificationQuietHoursEvaluator_overnightSameDayUrgentBypassAndDeferral() {
    // 1. Overnight window 22:00 -> 07:00
    assertTrue(com.example.familyos.domain.QuietHoursEvaluator.isTimeInQuietHours(22, 0, "22:00", "07:00"))
    assertTrue(com.example.familyos.domain.QuietHoursEvaluator.isTimeInQuietHours(23, 45, "22:00", "07:00"))
    assertTrue(com.example.familyos.domain.QuietHoursEvaluator.isTimeInQuietHours(2, 30, "22:00", "07:00"))
    assertTrue(com.example.familyos.domain.QuietHoursEvaluator.isTimeInQuietHours(6, 59, "22:00", "07:00"))
    assertFalse(com.example.familyos.domain.QuietHoursEvaluator.isTimeInQuietHours(7, 0, "22:00", "07:00"))
    assertFalse(com.example.familyos.domain.QuietHoursEvaluator.isTimeInQuietHours(14, 15, "22:00", "07:00"))
    assertFalse(com.example.familyos.domain.QuietHoursEvaluator.isTimeInQuietHours(21, 59, "22:00", "07:00"))

    // 2. Same-day window 13:00 -> 15:00
    assertTrue(com.example.familyos.domain.QuietHoursEvaluator.isTimeInQuietHours(13, 30, "13:00", "15:00"))
    assertFalse(com.example.familyos.domain.QuietHoursEvaluator.isTimeInQuietHours(15, 0, "13:00", "15:00"))
    assertFalse(com.example.familyos.domain.QuietHoursEvaluator.isTimeInQuietHours(12, 59, "13:00", "15:00"))

    // 3. Evaluate delivery at 23:15 -> non-urgent deferred to next 07:00; urgent allowed when bypass enabled
    val lateNight = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.NOVEMBER, 26, 23, 15, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis

    val prefs = com.example.familyos.model.DeviceNotificationPreferences(
      quietHoursEnabled = true,
      quietHoursStart = "22:00",
      quietHoursEnd = "07:00",
      allowUrgentDuringQuietHours = true
    )

    val nonUrgentDecision = com.example.familyos.domain.QuietHoursEvaluator.evaluateDelivery(
      nowMillis = lateNight,
      prefs = prefs,
      isUrgent = false
    )
    assertTrue(nonUrgentDecision is com.example.familyos.domain.DeliveryDecision.DeferUntil)
    val deferredCal = java.util.Calendar.getInstance().apply {
      timeInMillis = (nonUrgentDecision as com.example.familyos.domain.DeliveryDecision.DeferUntil).targetEpochMillis
    }
    assertEquals(7, deferredCal.get(java.util.Calendar.HOUR_OF_DAY))
    assertEquals(0, deferredCal.get(java.util.Calendar.MINUTE))
    assertTrue(deferredCal.timeInMillis > lateNight)

    val urgentDecision = com.example.familyos.domain.QuietHoursEvaluator.evaluateDelivery(
      nowMillis = lateNight,
      prefs = prefs,
      isUrgent = true
    )
    assertTrue(urgentDecision is com.example.familyos.domain.DeliveryDecision.DeliverNow)

    val strictPrefs = prefs.copy(allowUrgentDuringQuietHours = false)
    val urgentHeldDecision = com.example.familyos.domain.QuietHoursEvaluator.evaluateDelivery(
      nowMillis = lateNight,
      prefs = strictPrefs,
      isUrgent = true
    )
    assertTrue(urgentHeldDecision is com.example.familyos.domain.DeliveryDecision.DeferUntil)
  }

  @Test
  fun testNotificationScopeFilter_myTasksOnlyMultiMemberChoresAndSoftDeletedExclusion() {
    val myPrefs = com.example.familyos.model.DeviceNotificationPreferences(
      myTasksOnlyOnDevice = true,
      activeFilterMemberId = "mem_sarah",
      activeFilterMemberName = "Sarah",
      choreAlertsEnabled = true,
      bodyCareAlertsEnabled = true
    )

    val sharedChoreWithSarah = com.example.familyos.model.HouseholdChore(
      id = "ch_shared",
      title = "Clean Kitchen Island",
      dueDateString = "2026-11-27",
      assignedMemberIds = listOf("mem_mark", "mem_sarah"),
      assignedMemberNames = listOf("Mark", "Sarah")
    )
    val marksOnlyChore = com.example.familyos.model.HouseholdChore(
      id = "ch_mark",
      title = "Take Out Recycling",
      dueDateString = "2026-11-27",
      assignedMemberId = "mem_mark",
      assignedMemberName = "Mark"
    )
    val deletedChore = sharedChoreWithSarah.copy(
      id = "ch_deleted",
      isDeleted = true,
      deletedAtMillis = 1764200900000L
    )

    assertTrue(com.example.familyos.domain.ScopeFilter.shouldNotifyChore(sharedChoreWithSarah, myPrefs))
    assertFalse(com.example.familyos.domain.ScopeFilter.shouldNotifyChore(marksOnlyChore, myPrefs))
    assertFalse(com.example.familyos.domain.ScopeFilter.shouldNotifyChore(deletedChore, myPrefs))

    val householdWidePrefs = myPrefs.copy(myTasksOnlyOnDevice = false)
    assertTrue(com.example.familyos.domain.ScopeFilter.shouldNotifyChore(marksOnlyChore, householdWidePrefs))
    assertFalse(com.example.familyos.domain.ScopeFilter.shouldNotifyChore(deletedChore, householdWidePrefs))
  }

  @Test
  fun testNotificationEngine_buildUnifiedUpcomingQueueAcrossAllFourSpaces() {
    val meal = PlannedMeal(
      id = "meal_u1",
      dateString = "2026-11-27",
      mealType = MealType.DINNER,
      recipeId = null,
      customTitle = "Lemon Herb Chicken",
      servings = 4,
      servingTime = "18:30",
      reminderEnabled = true,
      reminderLeadMinutes = 30
    )
    val activeChore = com.example.familyos.model.HouseholdChore(
      id = "chore_u1",
      title = "Sweep Patio",
      dueDateString = "2026-11-27",
      dueTime = "17:00",
      assignedMemberIds = listOf("mem_1", "mem_2"),
      assignedMemberNames = listOf("Sarah", "Mark"),
      reminderEnabled = true
    )
    val deletedChore = activeChore.copy(id = "chore_deleted", isDeleted = true)
    val washShirt = com.example.familyos.model.WardrobeItem(
      id = "w_u1",
      name = "Cotton Hoodie",
      category = com.example.familyos.model.WardrobeCategory.OUTERWEAR,
      status = com.example.familyos.model.GarmentStatus.IN_WASH
    )
    val bodyRoutine = com.example.familyos.model.BodyCareRoutine(
      id = "br_u1",
      title = "Evening Retinol & Balm",
      period = com.example.familyos.model.BodyCarePeriod.EVENING,
      memberId = "mem_1",
      memberName = "Sarah",
      reminderTime = "21:15",
      reminderEnabled = true
    )

    val queue = com.example.familyos.domain.NotificationEngine.buildUnifiedUpcomingQueue(
      plannedMeals = listOf(meal),
      recipesMap = emptyMap(),
      inventory = emptyList(),
      groceryItems = emptyList(),
      chores = listOf(activeChore, deletedChore),
      wardrobeItems = listOf(washShirt),
      bodyCareRoutines = listOf(bodyRoutine),
      bodyCareProducts = emptyList(),
      reminderSettings = com.example.familyos.model.ReminderSettings(),
      devicePrefs = com.example.familyos.model.DeviceNotificationPreferences()
    )

    assertEquals(4, queue.size)
    assertTrue(queue.any { it.spaceKey == com.example.familyos.model.NotificationSpaceKey.KITCHEN && it.mealId == "meal_u1" })
    assertTrue(queue.any { it.spaceKey == com.example.familyos.model.NotificationSpaceKey.CHORES && it.choreId == "chore_u1" })
    assertFalse(queue.any { it.choreId == "chore_deleted" })
    assertTrue(queue.any { it.spaceKey == com.example.familyos.model.NotificationSpaceKey.WARDROBE })
    assertTrue(queue.any { it.spaceKey == com.example.familyos.model.NotificationSpaceKey.BODY_CARE && it.routineId == "br_u1" })

    // Muting Wardrobe on device hides wardrobe alerts from queue
    val mutedWardrobeQueue = com.example.familyos.domain.NotificationEngine.buildUnifiedUpcomingQueue(
      plannedMeals = listOf(meal),
      recipesMap = emptyMap(),
      inventory = emptyList(),
      groceryItems = emptyList(),
      chores = listOf(activeChore, deletedChore),
      wardrobeItems = listOf(washShirt),
      bodyCareRoutines = listOf(bodyRoutine),
      bodyCareProducts = emptyList(),
      reminderSettings = com.example.familyos.model.ReminderSettings(),
      devicePrefs = com.example.familyos.model.DeviceNotificationPreferences(wardrobeAlertsEnabled = false)
    )
    assertEquals(3, mutedWardrobeQueue.size)
    assertFalse(mutedWardrobeQueue.any { it.spaceKey == com.example.familyos.model.NotificationSpaceKey.WARDROBE })
  }

  @Test
  fun testAiWishlistEngine_spaceAuditSnapshotsAcrossAllFourSpaces() {
    val members = listOf(
      FamilyMember(id = "m1", name = "Sarah", role = "Creator", allergies = listOf("Peanuts"), dietaryRestrictions = listOf("Gluten-Free")),
      FamilyMember(id = "m2", name = "Mark", role = "Parent")
    )

    // 1. Kitchen snapshot includes low-stock items, allergies, and existing wishlist exclusion
    val kitchenCtx = com.example.familyos.domain.SpaceAuditContext(
      space = com.example.familyos.model.SpaceWorkspace.KITCHEN,
      householdName = "Rivera Sanctuary",
      activeMemberName = "Sarah",
      currencySymbol = "$",
      familyMembers = members,
      inventory = listOf(
        InventoryItem(
          id = "inv_1",
          name = "Olive Oil",
          category = InventoryCategory.PANTRY,
          location = StorageLocation.PANTRY,
          quantity = 0.2,
          unit = "bottle",
          minStockLevel = 1.0
        )
      ),
      recipes = listOf(
        Recipe(
          id = "rec_1",
          title = "Sheet Pan Salmon",
          description = "Herb roasted weeknight salmon",
          category = RecipeCategory.DINNER,
          prepTimeMinutes = 15,
          cookTimeMinutes = 25,
          servings = 4
        )
      ),
      existingWishlistItems = listOf(
        com.example.familyos.model.WishlistItem(
          id = "w_k1",
          space = com.example.familyos.model.SpaceWorkspace.KITCHEN,
          title = "Glass Spice Jars"
        )
      )
    )
    val kitchenSnap = com.example.familyos.domain.AiWishlistEngine.buildSpaceAuditSnapshot(kitchenCtx, "2026-11-26")
    assertTrue(kitchenSnap.contains("Olive Oil"))
    assertTrue(kitchenSnap.contains("Peanuts"))
    assertTrue(kitchenSnap.contains("Glass Spice Jars"))
    assertTrue(com.example.familyos.domain.AiWishlistEngine.buildAuditProgressMessage(kitchenCtx).contains("1 pantry items"))

    // 2. Chores snapshot reflects active chores (ignoring deleted) and low supplies
    val choresCtx = com.example.familyos.domain.SpaceAuditContext(
      space = com.example.familyos.model.SpaceWorkspace.CHORES,
      householdName = "Rivera Sanctuary",
      activeMemberName = "Sarah",
      currencySymbol = "$",
      familyMembers = members,
      chores = listOf(
        com.example.familyos.model.HouseholdChore(
          id = "c1",
          title = "Mop Kitchen Floor",
          zone = com.example.familyos.model.ChoreZone.KITCHEN,
          dueDateString = "2026-11-26",
          status = com.example.familyos.model.ChoreStatus.PENDING
        ),
        com.example.familyos.model.HouseholdChore(
          id = "c2",
          title = "Deleted Chore",
          dueDateString = "2026-11-26",
          isDeleted = true
        )
      ),
      choreSupplies = listOf(
        com.example.familyos.model.ChoreSupplyItem(
          id = "s1",
          name = "Microfiber Mop Pads",
          stockLevel = com.example.familyos.model.StockLevel.LOW
        )
      )
    )
    val choresSnap = com.example.familyos.domain.AiWishlistEngine.buildSpaceAuditSnapshot(choresCtx, "2026-11-26")
    assertTrue(choresSnap.contains("Active Chores: 1"))
    assertTrue(choresSnap.contains("Microfiber Mop Pads"))

    // 3. Wardrobe snapshot reflects dominant colors and repair queue
    val wardrobeCtx = com.example.familyos.domain.SpaceAuditContext(
      space = com.example.familyos.model.SpaceWorkspace.WARDROBE,
      householdName = "Rivera Sanctuary",
      activeMemberName = "Sarah",
      currencySymbol = "$",
      familyMembers = members,
      wardrobeItems = listOf(
        com.example.familyos.model.WardrobeItem(
          id = "g1",
          name = "Cashmere Cardigan",
          category = com.example.familyos.model.WardrobeCategory.OUTERWEAR,
          color = "Oatmeal",
          status = com.example.familyos.model.GarmentStatus.NEEDS_REPAIR
        )
      )
    )
    val wardrobeSnap = com.example.familyos.domain.AiWishlistEngine.buildSpaceAuditSnapshot(wardrobeCtx, "2026-11-26")
    assertTrue(wardrobeSnap.contains("Oatmeal"))
    assertTrue(wardrobeSnap.contains("Needs Repair: 1"))

    // 4. Body Care snapshot reflects routines, actives, and low/empty shelf items
    val bodyCtx = com.example.familyos.domain.SpaceAuditContext(
      space = com.example.familyos.model.SpaceWorkspace.BODY_CARE,
      householdName = "Rivera Sanctuary",
      activeMemberName = "Sarah",
      currencySymbol = "$",
      familyMembers = members,
      bodyCareRoutines = listOf(
        com.example.familyos.model.BodyCareRoutine(
          id = "r1",
          title = "Morning Glow",
          period = com.example.familyos.model.BodyCarePeriod.MORNING,
          steps = listOf("Cleanser", "Moisturizer")
        )
      ),
      bodyCareProducts = listOf(
        com.example.familyos.model.BodyCareProduct(
          id = "p1",
          name = "Mineral Sunscreen SPF 50",
          category = com.example.familyos.model.BodyCareCategory.SUN_CARE,
          stockLevel = com.example.familyos.model.StockLevel.LOW,
          activeIngredients = "Zinc Oxide 18%"
        )
      )
    )
    val bodySnap = com.example.familyos.domain.AiWishlistEngine.buildSpaceAuditSnapshot(bodyCtx, "2026-11-26")
    assertTrue(bodySnap.contains("Morning Glow"))
    assertTrue(bodySnap.contains("Mineral Sunscreen SPF 50"))
    assertTrue(bodySnap.contains("Zinc Oxide 18%"))
  }

  @Test
  fun testAiWishlistEngine_jsonParsingDeduplicationAndCloudPayloadParity() {
    val rawJson = """
      {
        "auditHeadline": "Elevate pantry visibility and weeknight prep speed",
        "suggestions": [
          {
            "title": "Stackable Glass Spice Jars!",
            "categoryTag": "Pantry Organization",
            "goalPillars": ["BEAUTY", "ORGANIZATION"],
            "priority": "ESSENTIAL",
            "estimatedCostUsd": 29.5,
            "rationale": "Duplicate of existing saved item should be filtered out.",
            "evidenceTag": "Existing item"
          },
          {
            "title": "Pull-Out Bamboo Pantry Lazy Susan",
            "categoryTag": "Storage Zoning",
            "goalPillars": ["BEAUTY", "ORGANIZATION", "EFFICIENCY"],
            "priority": "HIGH_IMPACT",
            "estimatedCostUsd": 24.0,
            "rationale": "Makes olive oil and vinegars visible at a glance so low stock never surprises you.",
            "evidenceTag": "Low-stock pantry oils"
          },
          {
            "title": "Pull-Out Bamboo Pantry Lazy Susan",
            "categoryTag": "Storage Zoning",
            "goalPillars": ["ORGANIZATION"],
            "priority": "NICE_TO_HAVE",
            "estimatedCostUsd": 24.0,
            "rationale": "Internal duplicate should also be removed.",
            "evidenceTag": "Duplicate"
          },
          {
            "title": "Digital Instant-Read Cooking Thermometer",
            "categoryTag": "Prep Accuracy",
            "goalPillars": ["EFFICIENCY", "EFFECTIVENESS"],
            "priority": "ESSENTIAL",
            "estimatedCostUsd": 19.99,
            "rationale": "Ensures Sheet Pan Salmon hits exact doneness quickly without overcooking.",
            "evidenceTag": "40 min average dinner cook time"
          }
        ]
      }
    """.trimIndent()

    val parsed = com.example.familyos.domain.AiWishlistEngine.parseSuggestionsJson(
      rawJson = rawJson,
      space = com.example.familyos.model.SpaceWorkspace.KITCHEN,
      existingWishlistTitles = listOf("stackable glass spice jars")
    )
    assertEquals("Elevate pantry visibility and weeknight prep speed", parsed.auditHeadline)
    assertEquals(2, parsed.suggestions.size)
    assertEquals("Pull-Out Bamboo Pantry Lazy Susan", parsed.suggestions[0].title)
    assertEquals(2400, parsed.suggestions[0].estimatedCostCents)
    assertEquals(
      listOf(
        com.example.familyos.model.WishlistGoalPillar.BEAUTY,
        com.example.familyos.model.WishlistGoalPillar.ORGANIZATION,
        com.example.familyos.model.WishlistGoalPillar.EFFICIENCY
      ),
      parsed.suggestions[0].goalPillars
    )
    assertEquals("Digital Instant-Read Cooking Thermometer", parsed.suggestions[1].title)
    assertEquals(1999, parsed.suggestions[1].estimatedCostCents)
    assertEquals(com.example.familyos.model.WishlistPriority.ESSENTIAL, parsed.suggestions[1].priority)

    // Convert to Shared vs Private WishlistItem and verify CloudPayloadMapper + CloudWishlistItem parity
    val sharedItem = parsed.suggestions[0].toWishlistItem(
      isPrivate = false,
      ownerMemberId = "m1",
      ownerMemberName = "Sarah",
      ownerUid = "uid_sarah"
    )
    val privateItem = parsed.suggestions[1].toWishlistItem(
      isPrivate = true,
      ownerMemberId = "m1",
      ownerMemberName = "Sarah",
      ownerUid = "uid_sarah"
    )

    val memberUids = listOf("uid_sarah", "uid_mark")
    val sharedCreate = com.example.familyos.data.remote.CloudPayloadMapper.wishlistItemCreatePayload(
      uid = "uid_sarah",
      householdId = "house_1",
      memberUids = memberUids,
      item = sharedItem
    )
    assertEquals(memberUids, sharedCreate["visibleToUids"])
    assertEquals(false, sharedCreate["privateItem"])
    assertEquals("KITCHEN", sharedCreate["space"])
    assertEquals(true, sharedCreate["aiSuggested"])
    assertEquals(false, sharedCreate["purchased"])

    val privateCreate = com.example.familyos.data.remote.CloudPayloadMapper.wishlistItemCreatePayload(
      uid = "uid_sarah",
      householdId = "house_1",
      memberUids = memberUids,
      item = privateItem
    )
    assertEquals(listOf("uid_sarah"), privateCreate["visibleToUids"])
    assertEquals(true, privateCreate["privateItem"])

    val updateFields = com.example.familyos.data.remote.CloudPayloadMapper.wishlistItemMutableFields(
      item = sharedItem.copy(purchased = true, purchasedAtMillis = 123456789L),
      ownerUid = "uid_sarah",
      memberUids = memberUids
    )
    assertFalse("Mutable update map must never contain userId", updateFields.containsKey("userId"))
    assertFalse("Mutable update map must never contain createdAt", updateFields.containsKey("createdAt"))
    assertEquals(true, updateFields["purchased"])
    assertEquals(123456789L, updateFields["purchasedAtMillis"])

    val roundTripped = com.example.familyos.data.remote.CloudWishlistItem(
      id = privateItem.id,
      userId = "uid_sarah",
      householdId = "house_1",
      memberUids = memberUids,
      visibleToUids = listOf("uid_sarah"),
      space = "KITCHEN",
      title = privateItem.title,
      categoryTag = privateItem.categoryTag,
      goalPillars = listOf("EFFICIENCY", "EFFECTIVENESS"),
      priority = "ESSENTIAL",
      estimatedCostCents = 1999L,
      rationale = privateItem.rationale,
      notes = privateItem.notes,
      aiSuggested = true,
      purchased = false,
      purchasedAtMillis = 0L,
      privateItem = true,
      ownerMemberId = "m1",
      ownerMemberName = "Sarah",
      ownerUid = "uid_sarah"
    ).toDomainModel()
    assertEquals(privateItem.title, roundTripped.title)
    assertTrue(roundTripped.isPrivate)
    assertTrue(roundTripped.aiSuggested)
    assertEquals(1999, roundTripped.estimatedCostCents)
    assertEquals(com.example.familyos.model.WishlistPriority.ESSENTIAL, roundTripped.priority)
  }

  @Test
  fun moodThemePalettes_lightDarkEditionsAndDeviceLocalPreservation() {
    val themes = com.example.familyos.model.AppMoodTheme.entries
    assertEquals(6, themes.size)

    val lightPrimaryColors = mutableSetOf<androidx.compose.ui.graphics.Color>()
    val darkPrimaryColors = mutableSetOf<androidx.compose.ui.graphics.Color>()

    themes.forEach { mood ->
      assertTrue(mood.displayName.isNotBlank())
      assertTrue(mood.shortName.isNotBlank())
      assertTrue(mood.tagline.isNotBlank())

      // Verify both Light and Dark MoodPaletteSpec specs have high-contrast hero & badge surfaces
      listOf(false, true).forEach { dark ->
        val spec = com.example.ui.theme.resolveMoodPaletteSpec(moodTheme = mood, darkTheme = dark)
        assertFalse("heroSurface must differ from heroInk for $mood (dark=$dark)", spec.heroSurface == spec.heroInk)
        assertFalse("heroAccent must differ from heroOnAccent for $mood (dark=$dark)", spec.heroAccent == spec.heroOnAccent)
        assertFalse("badgeContainer must differ from badgeContent for $mood (dark=$dark)", spec.badgeContainer == spec.badgeContent)
      }

      // Verify ColorScheme across Light/Dark & Editorial/Minimalist
      com.example.familyos.model.UiDesignEdition.entries.forEach { edition ->
        val lightScheme = com.example.ui.theme.resolveMoodColorScheme(
          moodTheme = mood,
          darkTheme = false,
          designEdition = edition
        )
        val darkScheme = com.example.ui.theme.resolveMoodColorScheme(
          moodTheme = mood,
          darkTheme = true,
          designEdition = edition
        )
        assertFalse("Light background must differ from onBackground ($mood/$edition)", lightScheme.background == lightScheme.onBackground)
        assertFalse("Light primary must differ from onPrimary ($mood/$edition)", lightScheme.primary == lightScheme.onPrimary)
        assertFalse("Dark background must differ from onBackground ($mood/$edition)", darkScheme.background == darkScheme.onBackground)
        assertFalse("Dark primary must differ from onPrimary ($mood/$edition)", darkScheme.primary == darkScheme.onPrimary)
        assertFalse("Light & Dark backgrounds must differ ($mood/$edition)", lightScheme.background == darkScheme.background)

        if (edition == com.example.familyos.model.UiDesignEdition.PREMIUM_EDITORIAL) {
          lightPrimaryColors += lightScheme.primary
          darkPrimaryColors += darkScheme.primary
        }
      }
    }

    assertEquals("Each mood should have a distinct editorial light primary", 6, lightPrimaryColors.size)
    assertEquals("Each mood should have a distinct editorial dark primary", 6, darkPrimaryColors.size)

    // Verify cloud workspace settings never overwrite device-local moodTheme, themeMode, or designEdition
    val localSettings = com.example.familyos.model.AppSettings(
      themeMode = com.example.familyos.model.ThemeModePreference.DARK,
      designEdition = com.example.familyos.model.UiDesignEdition.MINIMALIST,
      moodTheme = com.example.familyos.model.AppMoodTheme.SOFT_LAVENDER,
      fontScaleMultiplier = 1.15f
    )
    val cloudWorkspaceSettings = com.example.familyos.data.remote.CloudHouseholdWorkspaceSettings(
      measurementSystem = com.example.familyos.model.MeasurementSystemPreference.METRIC.name,
      currencySymbol = "£"
    )
    val merged = cloudWorkspaceSettings.applyToAppSettings(localSettings)
    assertEquals(com.example.familyos.model.AppMoodTheme.SOFT_LAVENDER, merged.moodTheme)
    assertEquals(com.example.familyos.model.ThemeModePreference.DARK, merged.themeMode)
    assertEquals(com.example.familyos.model.UiDesignEdition.MINIMALIST, merged.designEdition)
    assertEquals(1.15f, merged.fontScaleMultiplier, 0.001f)
    assertEquals("£", merged.currencySymbol)

    // Verify StorageBackupManager round-trips moodTheme
    val backupSnapshot = com.example.familyos.data.local.HouseholdBackupSnapshot(
      householdName = "Coastal Home",
      appSettings = com.example.familyos.model.AppSettings(
        themeMode = com.example.familyos.model.ThemeModePreference.LIGHT,
        moodTheme = com.example.familyos.model.AppMoodTheme.ROAST_ESPRESSO
      )
    )
    val json = com.example.familyos.data.local.StorageBackupManager.serializeSnapshot(backupSnapshot)
    val restored = com.example.familyos.data.local.StorageBackupManager.deserializeSnapshot(json)
    assertNotNull(restored)
    assertEquals(com.example.familyos.model.AppMoodTheme.ROAST_ESPRESSO, restored!!.appSettings.moodTheme)
  }

  @Test
  fun testRecipeImportEngine_parseIngredientLine_handlesParenLeadingFractionAndCount() {
    val paren = com.example.familyos.domain.RecipeImportEngine.parseIngredientLine("Chicken Breasts (1.5 lbs)")
    assertNotNull(paren)
    assertEquals("Chicken Breasts", paren!!.name)
    assertEquals(1.5, paren.amount, 0.01)
    assertEquals("lbs", paren.unit)

    val leading = com.example.familyos.domain.RecipeImportEngine.parseIngredientLine("2 tbsp Olive Oil")
    assertNotNull(leading)
    assertEquals("Olive Oil", leading!!.name)
    assertEquals(2.0, leading.amount, 0.01)
    assertEquals("tbsp", leading.unit)

    val fraction = com.example.familyos.domain.RecipeImportEngine.parseIngredientLine("1/2 cup Heavy Cream")
    assertNotNull(fraction)
    assertEquals("Heavy Cream", fraction!!.name)
    assertEquals(0.5, fraction.amount, 0.01)
    assertEquals("cup", fraction.unit)

    val countOnly = com.example.familyos.domain.RecipeImportEngine.parseIngredientLine("3 Eggs")
    assertNotNull(countOnly)
    assertEquals("Eggs", countOnly!!.name)
    assertEquals(3.0, countOnly.amount, 0.01)
    assertEquals("whole", countOnly.unit)
  }

  @Test
  fun testRecipeImportEngine_geminiJson_preservesDifficultyCostAndRejectsEmptyWhenStrict() {
    val aiJson = """
      {
        "title": "15-Minute Garlic Butter Shrimp",
        "description": "Fast skillet shrimp tossed with lemon and parsley.",
        "category": "QUICK_EASY",
        "prepTimeMinutes": 5,
        "cookTimeMinutes": 10,
        "servings": 4,
        "difficulty": "Easy",
        "estimatedCostCents": 1875,
        "caloriesPerServing": 340,
        "proteinGrams": 29,
        "carbsGrams": 8,
        "fatGrams": 21,
        "fiberGrams": 2,
        "ingredients": [
          {"name": "Shrimp", "amount": 1.5, "unit": "lbs"}
        ],
        "instructions": [
          "Sear shrimp in garlic butter for 4 minutes."
        ],
        "tags": ["Seafood", "Quick"]
      }
    """.trimIndent()

    val parsed = com.example.familyos.domain.RecipeImportEngine.parseGeminiStructuredRecipeJson(
      jsonString = aiJson,
      sourceType = com.example.familyos.model.RecipeImportSource.PDF_DOCUMENT,
      sourceReference = "cookbook.pdf#1",
      requireValidContent = true
    )
    assertEquals(RecipeCategory.QUICK_EASY, parsed.category)
    assertEquals("Easy", parsed.difficulty)
    assertEquals(1875, parsed.estimatedCostCents)
    assertEquals(2, parsed.fiberGrams)

    var threwMissingTitle = false
    try {
      com.example.familyos.domain.RecipeImportEngine.parseGeminiStructuredRecipeJson(
        jsonString = """{"title":"","ingredients":[{"name":"Salt","amount":1,"unit":"tsp"}],"instructions":["Mix"]}""",
        sourceType = com.example.familyos.model.RecipeImportSource.PDF_DOCUMENT,
        sourceReference = "empty.pdf#1",
        requireValidContent = true
      )
    } catch (_: IllegalStateException) {
      threwMissingTitle = true
    }
    assertTrue("Expected strict PDF JSON parser to reject missing title", threwMissingTitle)

    var threwMissingIngredients = false
    try {
      com.example.familyos.domain.RecipeImportEngine.parseGeminiStructuredRecipeJson(
        jsonString = """{"title":"Valid Title","ingredients":[],"instructions":["Mix"]}""",
        sourceType = com.example.familyos.model.RecipeImportSource.PDF_DOCUMENT,
        sourceReference = "empty_ing.pdf#1",
        requireValidContent = true
      )
    } catch (_: IllegalStateException) {
      threwMissingIngredients = true
    }
    assertTrue("Expected strict PDF JSON parser to reject missing ingredients", threwMissingIngredients)
  }

  @Test
  fun testRecipeImportEngine_parseGeminiPdfRecipesJson_supportsSingleAndMultiRecipePdfs() {
    val multiPdfJson = """
      {
        "documentSummary": "Sunday Brunch Booklet",
        "recipes": [
          {
            "title": "Lemon Ricotta Pancakes",
            "description": "Fluffy brunch pancakes",
            "category": "Breakfast",
            "prepTimeMinutes": 10,
            "cookTimeMinutes": 15,
            "servings": 4,
            "ingredients": [
              {"name": "Ricotta Cheese", "amount": 1.0, "unit": "cup"},
              {"name": "Flour", "amount": 1.5, "unit": "cups"}
            ],
            "instructions": ["Whisk batter.", "Griddle 2 minutes per side."],
            "tags": ["Breakfast"]
          },
          {
            "title": "",
            "ingredients": [],
            "instructions": []
          },
          {
            "title": "Roasted Tomato Soup",
            "description": "Velvety basil tomato bisque",
            "category": "Lunch",
            "prepTimeMinutes": 10,
            "cookTimeMinutes": 35,
            "servings": 6,
            "ingredients": [
              {"name": "Roma Tomatoes", "amount": 2.0, "unit": "lbs"}
            ],
            "instructions": ["Roast tomatoes at 400F.", "Blend smooth with broth."],
            "tags": ["Soup"]
          }
        ]
      }
    """.trimIndent()

    val (summary, recipes) = com.example.familyos.domain.RecipeImportEngine.parseGeminiPdfRecipesJson(
      jsonString = multiPdfJson,
      fileName = "brunch.pdf"
    )
    assertEquals("Sunday Brunch Booklet", summary)
    assertEquals(2, recipes.size)
    assertEquals("Lemon Ricotta Pancakes", recipes[0].title)
    assertEquals(2, recipes[0].instructions.size)
    assertEquals("Roasted Tomato Soup", recipes[1].title)
    assertTrue(recipes.all { it.tags.contains("PDF AI") })
  }

  @Test
  fun testRecipeImportEngine_extractRecipesFromPdf_validatesPayloadSize() =
    kotlinx.coroutines.test.runTest {
      var threwEmpty = false
      try {
        com.example.familyos.domain.RecipeImportEngine.extractRecipesFromPdf(
          pdfBytes = ByteArray(0),
          fileName = "blank.pdf"
        )
      } catch (_: IllegalArgumentException) {
        threwEmpty = true
      }
      assertTrue("Empty PDF must throw IllegalArgumentException", threwEmpty)

      var threwOversized = false
      try {
        com.example.familyos.domain.RecipeImportEngine.extractRecipesFromPdf(
          pdfBytes = ByteArray((20 * 1024 * 1024) + 1),
          fileName = "huge.pdf"
        )
      } catch (_: IllegalArgumentException) {
        threwOversized = true
      }
      assertTrue("PDF over 20 MB must throw IllegalArgumentException", threwOversized)
    }

  @Test
  fun testRecipeImportEngine_samsungFoodUrlDetectionAndTextImport() =
    kotlinx.coroutines.test.runTest {
      assertTrue(com.example.familyos.domain.RecipeImportEngine.isSamsungFoodUrl("https://app.samsungfood.com/recipes/abc123"))
      assertTrue(com.example.familyos.domain.RecipeImportEngine.isSamsungFoodUrl("https://whi.sk/xyz987"))
      assertFalse(com.example.familyos.domain.RecipeImportEngine.isSamsungFoodUrl("https://example.com/recipe"))

      val extractedShareUrl = com.example.familyos.domain.RecipeImportEngine.extractSamsungFoodUrl(
        "Check out Creamy Tuscan Pasta on Samsung Food!\nhttps://whi.sk/pasta123\nGreat for weeknights."
      )
      assertEquals("https://whi.sk/pasta123", extractedShareUrl)

      val copiedSamsungText = """
        Creamy Garlic Pasta
        Ingredients:
        200 g Spaghetti
        2 tbsp Olive Oil
        3 cloves Garlic
        Instructions:
        1. Boil spaghetti until al dente.
        2. Sauté garlic in olive oil and toss with pasta.
      """.trimIndent()
      assertEquals(null, com.example.familyos.domain.RecipeImportEngine.extractSamsungFoodUrl(copiedSamsungText))

      val imported = com.example.familyos.domain.RecipeImportEngine.importFromSamsungFood(copiedSamsungText)
      assertEquals("Creamy Garlic Pasta", imported.recipe.title)
      assertEquals(com.example.familyos.model.RecipeImportSource.SAMSUNG_FOOD, imported.source)
      assertTrue(imported.recipe.tags.contains("Samsung Food"))
      assertTrue(imported.recipe.ingredients.size >= 3)
      assertTrue(imported.recipe.instructions.size >= 2)

      var threwBlank = false
      try {
        com.example.familyos.domain.RecipeImportEngine.importFromSamsungFood("   ")
      } catch (_: IllegalArgumentException) {
        threwBlank = true
      }
      assertTrue("Blank Samsung Food input must throw IllegalArgumentException", threwBlank)
    }

  @Test
  fun testRecipeCardPrinter_availableUniqueRecipes_andNoModuloDuplicates() {
    val lemonPasta = Recipe(
      id = "rec_1",
      title = "Lemon Herb Pasta",
      description = "Fresh citrus pasta",
      category = RecipeCategory.DINNER,
      prepTimeMinutes = 10,
      cookTimeMinutes = 15,
      servings = 4
    )
    val dupIdRecipe = lemonPasta.copy(title = "Lemon Herb Pasta Copy")
    val dupTitleRecipe = Recipe(
      id = "rec_1_dup",
      title = "  lemon   herb pasta  ",
      description = "Duplicate title variant",
      category = RecipeCategory.DINNER,
      prepTimeMinutes = 10,
      cookTimeMinutes = 15,
      servings = 4
    )
    val archivedRecipe = Recipe(
      id = "rec_archived",
      title = "Archived Soup",
      description = "Hidden",
      category = RecipeCategory.LUNCH,
      prepTimeMinutes = 5,
      cookTimeMinutes = 20,
      servings = 2,
      isArchived = true
    )
    val garlicShrimp = Recipe(
      id = "rec_2",
      title = "Garlic Butter Shrimp",
      description = "Quick skillet",
      category = RecipeCategory.QUICK_EASY,
      prepTimeMinutes = 5,
      cookTimeMinutes = 8,
      servings = 2
    )

    val filtered = com.example.familyos.domain.RecipeCardPrinter.filterAvailableUniqueRecipes(
      listOf(lemonPasta, dupIdRecipe, dupTitleRecipe, archivedRecipe, garlicShrimp)
    )
    assertEquals(2, filtered.size)
    assertEquals("rec_1", filtered[0].id)
    assertEquals("rec_2", filtered[1].id)

    val portraitCardsAll = com.example.familyos.domain.RecipeCardPrinter.buildPortraitA4CardList(
      selectedRecipe = lemonPasta,
      allRecipesForSheet = listOf(lemonPasta, dupTitleRecipe, garlicShrimp),
      includeAllAvailable = true
    )
    // Must stay 2 unique cards — never padded/repeated to 24 slots
    assertEquals(2, portraitCardsAll.size)

    val singleCardOnly = com.example.familyos.domain.RecipeCardPrinter.buildPortraitA4CardList(
      selectedRecipe = lemonPasta,
      allRecipesForSheet = listOf(lemonPasta, garlicShrimp),
      includeAllAvailable = false
    )
    assertEquals(1, singleCardOnly.size)
    assertEquals("rec_1", singleCardOnly[0].id)

    // Over 24 unique recipes paginate cleanly across 24-slot A4 sheets with zero repeats
    val thirtyUnique = (1..30).map { i ->
      lemonPasta.copy(id = "rec_u_$i", title = "Unique Dish $i")
    }
    val thirtyCards = com.example.familyos.domain.RecipeCardPrinter.buildPortraitA4CardList(
      selectedRecipe = thirtyUnique.first(),
      allRecipesForSheet = thirtyUnique,
      includeAllAvailable = true
    )
    assertEquals(30, thirtyCards.size)
    assertEquals(2, thirtyCards.chunked(24).size)
  }
}











