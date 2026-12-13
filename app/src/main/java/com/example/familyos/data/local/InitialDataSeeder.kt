package com.example.familyos.data.local

import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.MealType
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.RecipeIngredient
import com.example.familyos.model.StorageLocation
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object InitialDataSeeder {

  private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

  private fun getRelativeDate(offsetDays: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, offsetDays)
    return dateFormat.format(cal.time)
  }

  fun getSeedMembers(): List<FamilyMemberEntity> {
    return listOf(
      FamilyMemberEntity(
        id = "mem_1",
        name = "Sarah",
        role = "Parent (Chef)",
        avatarColorHex = "#10B981", // Mint
        portionMultiplier = 1.0,
        allergiesJson = JsonHelper.stringListToJson(listOf("Shellfish")),
        dietaryRestrictionsJson = JsonHelper.stringListToJson(listOf("High Fiber")),
        dislikesJson = JsonHelper.stringListToJson(listOf("Anchovies")),
        favoriteFoodsJson = JsonHelper.stringListToJson(listOf("Salmon", "Quinoa Bowls"))
      ),
      FamilyMemberEntity(
        id = "mem_2",
        name = "Mark",
        role = "Parent",
        avatarColorHex = "#0284C7", // Sky
        portionMultiplier = 1.25,
        allergiesJson = JsonHelper.stringListToJson(emptyList()),
        dietaryRestrictionsJson = JsonHelper.stringListToJson(listOf("High Protein")),
        dislikesJson = JsonHelper.stringListToJson(listOf("Cilantro")),
        favoriteFoodsJson = JsonHelper.stringListToJson(listOf("Steak", "Fajitas"))
      ),
      FamilyMemberEntity(
        id = "mem_3",
        name = "Chloe",
        role = "Teen",
        avatarColorHex = "#8B5CF6", // Violet
        portionMultiplier = 1.0,
        allergiesJson = JsonHelper.stringListToJson(listOf("Tree Nuts")),
        dietaryRestrictionsJson = JsonHelper.stringListToJson(listOf("Low Sugar")),
        dislikesJson = JsonHelper.stringListToJson(listOf("Olives")),
        favoriteFoodsJson = JsonHelper.stringListToJson(listOf("Pasta Bolognese", "Pancakes"))
      ),
      FamilyMemberEntity(
        id = "mem_4",
        name = "Leo",
        role = "Child",
        avatarColorHex = "#F59E0B", // Amber
        portionMultiplier = 0.75,
        allergiesJson = JsonHelper.stringListToJson(listOf("Peanuts")),
        dietaryRestrictionsJson = JsonHelper.stringListToJson(emptyList()),
        dislikesJson = JsonHelper.stringListToJson(listOf("Mushrooms", "Broccoli")),
        favoriteFoodsJson = JsonHelper.stringListToJson(listOf("Tacos", "Pancakes", "Chicken Strips"))
      )
    )
  }

  fun getSeedRecipes(): List<RecipeEntity> {
    return listOf(
      RecipeEntity(
        id = "rec_0",
        title = "Teriyaki chicken stir-fry",
        description = "Glossy ginger-garlic teriyaki glazed chicken breast tossed in a hot wok with crisp baby bok choy, carrots, scallions, and steamed brown rice.",
        category = RecipeCategory.DINNER.name,
        prepTimeMinutes = 15,
        cookTimeMinutes = 15,
        servings = 4,
        difficulty = "Easy",
        estimatedCostCents = 1350,
        instructionsJson = JsonHelper.stringListToJson(
          listOf(
            "Whisk soy sauce, mirin, honey, grated fresh ginger, minced garlic, and 1 tsp cornstarch in a small bowl for the teriyaki glaze.",
            "Slice chicken breasts into bite-sized medallions and season lightly with black pepper.",
            "Heat sesame oil in a large wok or skillet over high heat. Sear chicken pieces for 4-5 minutes until golden brown.",
            "Add julienned carrots, baby bok choy halves, and sliced scallions; stir-fry briskly for 3 minutes until crisp-tender.",
            "Pour in the teriyaki sauce and toss for 1-2 minutes until glossy and thickened. Serve warm over brown rice."
          )
        ),
        ingredientsJson = JsonHelper.ingredientsToJson(
          listOf(
            RecipeIngredient("Chicken Breasts", 1.25, "lbs", "Sliced into medallions"),
            RecipeIngredient("Baby Bok Choy", 3.0, "heads", "Halved lengthwise"),
            RecipeIngredient("Carrot", 2.0, "pieces", "Sliced into ribbons"),
            RecipeIngredient("Brown Rice", 2.0, "cups", "Steamed"),
            RecipeIngredient("Teriyaki Glaze", 0.5, "cup", "Soy, ginger, honey & garlic"),
            RecipeIngredient("Green Scallions", 3.0, "stalks", "Sliced on bias")
          )
        ),
        calories = 440,
        proteinGrams = 42,
        carbsGrams = 44,
        fatGrams = 10,
        fiberGrams = 5,
        sodiumMg = 540,
        tagsJson = JsonHelper.stringListToJson(listOf("Quick & Easy", "Nut-Free", "Board-Card", "Dinner")),
        isFavorite = true,
        isArchived = false,
        notes = "Post this card on the kitchen board! Scan 'Recipe' for ingredients or 'Instructions' for live wok timers."
      ),
      RecipeEntity(
        id = "rec_1",
        title = "Lemon Herb Chicken with Roasted Veggies",
        description = "Juicy seared chicken breast marinated in fresh lemon, rosemary, and garlic alongside tender asparagus and bell peppers.",
        category = RecipeCategory.DINNER.name,
        prepTimeMinutes = 15,
        cookTimeMinutes = 25,
        servings = 4,
        difficulty = "Easy",
        estimatedCostCents = 1650,
        instructionsJson = JsonHelper.stringListToJson(
          listOf(
            "Pat chicken breasts dry with paper towel and season generously with salt, pepper, and dried oregano.",
            "Whisk olive oil, freshly squeezed lemon juice, minced garlic, and chopped fresh rosemary in a small bowl.",
            "Heat a large skillet over medium-high heat with 1 tbsp olive oil. Sear chicken for 6-7 minutes per side until golden (internal temp 165°F).",
            "Toss asparagus spears and sliced bell peppers on a baking sheet with remaining olive oil and roast at 400°F for 15 minutes.",
            "Slice chicken on a bias, arrange over warm vegetables, and drizzle with pan lemon juices."
          )
        ),
        ingredientsJson = JsonHelper.ingredientsToJson(
          listOf(
            RecipeIngredient("Chicken Breasts", 1.5, "lbs", "Boneless, skinless"),
            RecipeIngredient("Lemon", 2.0, "pieces", "Juiced and zested"),
            RecipeIngredient("Fresh Rosemary", 2.0, "tbsp", "Finely chopped"),
            RecipeIngredient("Garlic", 4.0, "cloves", "Minced"),
            RecipeIngredient("Asparagus", 1.0, "bunch", "Trimmed woody ends"),
            RecipeIngredient("Olive Oil", 3.0, "tbsp"),
            RecipeIngredient("Bell Peppers", 2.0, "pieces", "Sliced")
          )
        ),
        calories = 420,
        proteinGrams = 46,
        carbsGrams = 14,
        fatGrams = 18,
        fiberGrams = 5,
        sodiumMg = 480,
        tagsJson = JsonHelper.stringListToJson(listOf("High-Protein", "Gluten-Free", "Nut-Free", "Dinner")),
        isFavorite = true,
        isArchived = false,
        notes = "Kids love this when served with warm crusty bread or steamed rice."
      ),
      RecipeEntity(
        id = "rec_2",
        title = "Classic Family Beef Bolognese",
        description = "Slow-simmered savory minced beef ragù with aromatics, Italian crushed tomatoes, and al dente rigatoni pasta.",
        category = RecipeCategory.DINNER.name,
        prepTimeMinutes = 20,
        cookTimeMinutes = 40,
        servings = 6,
        difficulty = "Medium",
        estimatedCostCents = 1950,
        instructionsJson = JsonHelper.stringListToJson(
          listOf(
            "Finely dice onion, carrots, and celery to form a traditional mirepoix base.",
            "Heat olive oil in a Dutch oven over medium heat. Sauté the aromatics for 8 minutes until translucent.",
            "Add ground beef, breaking it up with a wooden spatula until browned completely. Drain excess grease if desired.",
            "Stir in crushed San Marzano tomatoes, tomato paste, dried oregano, and bay leaf. Bring to a gentle simmer for 30 minutes.",
            "Cook rigatoni in heavily salted boiling water until al dente. Reserve 1/2 cup pasta water.",
            "Combine pasta with warm Bolognese, toss with reserved water, and finish with grated parmesan."
          )
        ),
        ingredientsJson = JsonHelper.ingredientsToJson(
          listOf(
            RecipeIngredient("Lean Ground Beef", 1.5, "lbs", "85/15 lean"),
            RecipeIngredient("Rigatoni Pasta", 1.0, "lb"),
            RecipeIngredient("Crushed Tomatoes", 28.0, "oz", "1 large can"),
            RecipeIngredient("Yellow Onion", 1.0, "piece", "Diced"),
            RecipeIngredient("Carrot", 2.0, "pieces", "Finely diced"),
            RecipeIngredient("Celery", 2.0, "pieces", "Finely diced"),
            RecipeIngredient("Garlic", 3.0, "cloves", "Minced"),
            RecipeIngredient("Parmesan Cheese", 0.5, "cup", "Grated")
          )
        ),
        calories = 580,
        proteinGrams = 38,
        carbsGrams = 62,
        fatGrams = 19,
        fiberGrams = 6,
        sodiumMg = 620,
        tagsJson = JsonHelper.stringListToJson(listOf("Family-Favorite", "Nut-Free", "Kid-Friendly", "Comfort")),
        isFavorite = true,
        isArchived = false,
        notes = "Freeze half the sauce for busy school nights."
      ),
      RecipeEntity(
        id = "rec_3",
        title = "Sheet-Pan Mediterranean Fajitas",
        description = "Colorful bell peppers, sliced chicken strips, and red onions tossed with smokey paprika and cumin, baked in 20 minutes.",
        category = RecipeCategory.QUICK_EASY.name,
        prepTimeMinutes = 10,
        cookTimeMinutes = 20,
        servings = 4,
        difficulty = "Easy",
        estimatedCostCents = 1450,
        instructionsJson = JsonHelper.stringListToJson(
          listOf(
            "Preheat oven to 425°F (220°C). Lightly grease a large rimmed sheet pan.",
            "Slice chicken breast, red onion, and 3 tri-color bell peppers into 1/2-inch strips.",
            "In a bowl, mix olive oil, ground cumin, smoked paprika, garlic powder, onion powder, salt, and black pepper.",
            "Spread chicken and veggies evenly in a single layer on the baking sheet. Bake for 18-20 minutes.",
            "Warm flour or corn tortillas and serve with lime wedges, sliced avocado, and salsa."
          )
        ),
        ingredientsJson = JsonHelper.ingredientsToJson(
          listOf(
            RecipeIngredient("Chicken Breasts", 1.2, "lbs", "Sliced into strips"),
            RecipeIngredient("Bell Peppers", 3.0, "pieces", "Assorted colors"),
            RecipeIngredient("Red Onion", 1.0, "piece", "Sliced"),
            RecipeIngredient("Olive Oil", 2.0, "tbsp"),
            RecipeIngredient("Cumin & Paprika", 1.5, "tbsp", "Fajita seasoning"),
            RecipeIngredient("Tortillas", 8.0, "pieces", "Corn or flour"),
            RecipeIngredient("Lime", 2.0, "pieces")
          )
        ),
        calories = 390,
        proteinGrams = 36,
        carbsGrams = 28,
        fatGrams = 14,
        fiberGrams = 6,
        sodiumMg = 510,
        tagsJson = JsonHelper.stringListToJson(listOf("Quick & Easy", "Nut-Free", "Dinner", "Sheet-Pan")),
        isFavorite = false,
        isArchived = false,
        notes = "One pan cleanup makes this ideal for weeknight chaos."
      ),
      RecipeEntity(
        id = "rec_4",
        title = "Fluffy Oatmeal Blueberry Pancakes",
        description = "Wholesome weekend breakfast stacked high with rolled oats, fresh ripe blueberries, and pure maple syrup.",
        category = RecipeCategory.BREAKFAST.name,
        prepTimeMinutes = 10,
        cookTimeMinutes = 15,
        servings = 4,
        difficulty = "Easy",
        estimatedCostCents = 750,
        instructionsJson = JsonHelper.stringListToJson(
          listOf(
            "Blend rolled oats in a blender for 30 seconds into a coarse flour.",
            "In a large bowl, whisk oat flour, baking powder, cinnamon, and a pinch of salt.",
            "Add milk, two eggs, melted butter, and honey. Whisk until smooth batter forms. Let rest for 5 minutes.",
            "Heat a non-stick griddle over medium heat. Pour 1/4 cup batter per pancake and drop fresh blueberries onto the surface.",
            "Flip when bubbles form and edges look set (about 2-3 minutes). Cook for another 2 minutes until golden."
          )
        ),
        ingredientsJson = JsonHelper.ingredientsToJson(
          listOf(
            RecipeIngredient("Rolled Oats", 2.0, "cups"),
            RecipeIngredient("Milk", 1.25, "cups"),
            RecipeIngredient("Eggs", 2.0, "pieces"),
            RecipeIngredient("Blueberries", 1.0, "cup", "Fresh or frozen"),
            RecipeIngredient("Baking Powder", 2.0, "tsp"),
            RecipeIngredient("Maple Syrup", 4.0, "tbsp")
          )
        ),
        calories = 310,
        proteinGrams = 12,
        carbsGrams = 48,
        fatGrams = 8,
        fiberGrams = 5,
        sodiumMg = 240,
        tagsJson = JsonHelper.stringListToJson(listOf("Breakfast", "Nut-Free", "Kid-Friendly", "Weekend")),
        isFavorite = true,
        isArchived = false,
        notes = "Double the batch and freeze individual pancakes for toaster breakfasts."
      )
    )
  }

  fun getSeedInventory(): List<InventoryItemEntity> {
    return listOf(
      // Refrigerator
      InventoryItemEntity(
        id = "inv_1",
        name = "Organic Chicken Breasts",
        category = InventoryCategory.MEAT_SEAFOOD.name,
        location = StorageLocation.REFRIGERATOR.name,
        quantity = 2.0,
        unit = "lbs",
        minStockLevel = 1.0,
        purchaseDate = getRelativeDate(-2),
        expirationDate = getRelativeDate(2), // EXPIRING SOON!
        priceCents = 1199,
        barcode = "01122334455",
        isLeftover = false,
        subLocation = "Bottom Chiller Drawer",
        notes = "Vacuum-sealed twin pack"
      ),
      InventoryItemEntity(
        id = "inv_2",
        name = "Baby Spinach",
        category = InventoryCategory.PRODUCE.name,
        location = StorageLocation.REFRIGERATOR.name,
        quantity = 1.0,
        unit = "bag",
        minStockLevel = 1.0,
        purchaseDate = getRelativeDate(-3),
        expirationDate = getRelativeDate(1), // EXPIRING TOMORROW!
        priceCents = 349,
        barcode = "02233445566",
        isLeftover = false,
        subLocation = "Left Crisper Drawer",
        notes = "Triple-washed organic greens"
      ),
      InventoryItemEntity(
        id = "inv_3",
        name = "Pasture-Raised Eggs",
        category = InventoryCategory.DAIRY.name,
        location = StorageLocation.REFRIGERATOR.name,
        quantity = 8.0,
        unit = "pieces",
        minStockLevel = 6.0,
        purchaseDate = getRelativeDate(-5),
        expirationDate = getRelativeDate(14),
        priceCents = 489,
        barcode = "03344556677",
        isLeftover = false,
        subLocation = "Top Glass Shelf (Egg Tray)",
        notes = "Large brown Grade A"
      ),
      InventoryItemEntity(
        id = "inv_4",
        name = "Whole Milk",
        category = InventoryCategory.DAIRY.name,
        location = StorageLocation.REFRIGERATOR.name,
        quantity = 0.5,
        unit = "gallon",
        minStockLevel = 0.5,
        purchaseDate = getRelativeDate(-4),
        expirationDate = getRelativeDate(5),
        priceCents = 399,
        barcode = "04455667788",
        isLeftover = false,
        subLocation = "Right Door Gallon Bin",
        notes = "Organic Vitamin D"
      ),
      InventoryItemEntity(
        id = "inv_5",
        name = "Leftover Roast Herb Chicken",
        category = InventoryCategory.MEAT_SEAFOOD.name,
        location = StorageLocation.REFRIGERATOR.name,
        quantity = 2.0,
        unit = "servings",
        minStockLevel = 0.0,
        purchaseDate = getRelativeDate(-2),
        expirationDate = getRelativeDate(1), // Leftover rescue priority
        priceCents = 400,
        barcode = "",
        isLeftover = true,
        subLocation = "Middle Shelf (Glass Container)",
        notes = "Great for quesadillas or stir-fry"
      ),

      // Pantry
      InventoryItemEntity(
        id = "inv_6",
        name = "Rigatoni Pasta",
        category = InventoryCategory.PANTRY.name,
        location = StorageLocation.PANTRY.name,
        quantity = 2.0,
        unit = "boxes",
        minStockLevel = 1.0,
        purchaseDate = getRelativeDate(-10),
        expirationDate = getRelativeDate(180),
        priceCents = 249,
        barcode = "05566778899",
        isLeftover = false,
        subLocation = "Shelf 2 • Dry Goods Bin A",
        notes = "Bronze-die extruded"
      ),
      InventoryItemEntity(
        id = "inv_7",
        name = "Extra Virgin Olive Oil",
        category = InventoryCategory.PANTRY.name,
        location = StorageLocation.PANTRY.name,
        quantity = 500.0,
        unit = "ml",
        minStockLevel = 250.0,
        purchaseDate = getRelativeDate(-15),
        expirationDate = getRelativeDate(240),
        priceCents = 1299,
        barcode = "06677889900",
        isLeftover = false,
        subLocation = "Shelf 1 • Oils & Vinegars Turntable",
        notes = "Cold-pressed cooking & finishing oil"
      ),
      InventoryItemEntity(
        id = "inv_8",
        name = "San Marzano Crushed Tomatoes",
        category = InventoryCategory.PANTRY.name,
        location = StorageLocation.PANTRY.name,
        quantity = 3.0,
        unit = "cans",
        minStockLevel = 2.0,
        purchaseDate = getRelativeDate(-12),
        expirationDate = getRelativeDate(360),
        priceCents = 399,
        barcode = "07788990011",
        isLeftover = false,
        subLocation = "Shelf 3 • Canned Goods Rack",
        notes = "28 oz cans for Bolognese"
      ),
      InventoryItemEntity(
        id = "inv_9",
        name = "Rolled Oats",
        category = InventoryCategory.PANTRY.name,
        location = StorageLocation.PANTRY.name,
        quantity = 1.0,
        unit = "tub",
        minStockLevel = 0.5,
        purchaseDate = getRelativeDate(-8),
        expirationDate = getRelativeDate(120),
        priceCents = 459,
        barcode = "08899001122",
        isLeftover = false,
        subLocation = "Top Shelf • Breakfast Canister",
        notes = "Old-fashioned whole grain oats"
      ),

      // Freezer
      InventoryItemEntity(
        id = "inv_10",
        name = "Wild Atlantic Salmon Portions",
        category = InventoryCategory.MEAT_SEAFOOD.name,
        location = StorageLocation.FREEZER.name,
        quantity = 4.0,
        unit = "fillets",
        minStockLevel = 2.0,
        purchaseDate = getRelativeDate(-14),
        expirationDate = getRelativeDate(90),
        priceCents = 1599,
        barcode = "09900112233",
        isLeftover = false,
        subLocation = "Upper Freezer Basket",
        notes = "Individually vacuum-packed 6 oz fillets"
      ),
      InventoryItemEntity(
        id = "inv_11",
        name = "Frozen Wild Blueberries",
        category = InventoryCategory.FROZEN.name,
        location = StorageLocation.FREEZER.name,
        quantity = 1.0,
        unit = "bag",
        minStockLevel = 1.0,
        purchaseDate = getRelativeDate(-7),
        expirationDate = getRelativeDate(150),
        priceCents = 429,
        barcode = "10011223344",
        isLeftover = false,
        subLocation = "Lower Freezer Fruit Bin",
        notes = "For oatmeal pancakes & smoothies"
      ),
      InventoryItemEntity(
        id = "inv_12",
        name = "Artisan Sourdough Bread",
        category = InventoryCategory.BAKERY.name,
        location = StorageLocation.PANTRY.name,
        quantity = 0.0,
        unit = "loaf",
        minStockLevel = 1.0,
        purchaseDate = getRelativeDate(-5),
        expirationDate = getRelativeDate(2),
        priceCents = 549,
        barcode = "10022334455",
        isLeftover = false,
        subLocation = "Countertop Bread Box",
        notes = "Ran out this morning — restock needed",
        updatedByMemberName = "Mark"
      ),
      InventoryItemEntity(
        id = "inv_13",
        name = "Salted Grass-Fed Butter",
        category = InventoryCategory.DAIRY.name,
        location = StorageLocation.REFRIGERATOR.name,
        quantity = 0.0,
        unit = "pack",
        minStockLevel = 2.0,
        purchaseDate = getRelativeDate(-10),
        expirationDate = getRelativeDate(30),
        priceCents = 499,
        barcode = "10033445566",
        isLeftover = false,
        subLocation = "Upper Door Butter Compartment",
        notes = "Used last stick for pancake batter",
        updatedByMemberName = "Sarah"
      )
    )
  }

  fun getSeedPlannedMeals(): List<PlannedMealEntity> {
    return listOf(
      PlannedMealEntity(
        id = "meal_today_b",
        dateString = getRelativeDate(0),
        mealType = MealType.BREAKFAST.name,
        recipeId = "rec_4",
        customTitle = "Fluffy Oatmeal Blueberry Pancakes",
        servings = 4,
        assignedMemberId = "mem_1", // Sarah
        prepStatus = PrepStatus.SERVED.name,
        servingTime = "07:30",
        notes = "Kids loved the wild blueberries topping!",
        cookedByMemberName = "Sarah"
      ),
      PlannedMealEntity(
        id = "meal_today_l",
        dateString = getRelativeDate(0),
        mealType = MealType.LUNCH.name,
        recipeId = null,
        customTitle = "Leftover Herb Chicken Quesadillas",
        servings = 3,
        assignedMemberId = "mem_2", // Mark
        prepStatus = PrepStatus.READY.name,
        servingTime = "12:30",
        notes = "Rescued 2 servings of roast chicken.",
        cookedByMemberName = "Mark"
      ),
      PlannedMealEntity(
        id = "meal_today_d",
        dateString = getRelativeDate(0),
        mealType = MealType.DINNER.name,
        recipeId = "rec_1",
        customTitle = "Lemon Herb Chicken with Roasted Veggies",
        servings = 4,
        assignedMemberId = "mem_1", // Sarah
        prepStatus = PrepStatus.PREPARING.name,
        servingTime = "18:45",
        notes = "Preheating oven for asparagus and peppers."
      ),
      PlannedMealEntity(
        id = "meal_tmrw_d",
        dateString = getRelativeDate(1),
        mealType = MealType.DINNER.name,
        recipeId = "rec_2",
        customTitle = "Classic Family Beef Bolognese",
        servings = 6,
        assignedMemberId = "mem_2", // Mark
        prepStatus = PrepStatus.NOT_STARTED.name,
        servingTime = "19:00",
        notes = "Simmering sauce for family game night."
      ),
      PlannedMealEntity(
        id = "meal_day2_d",
        dateString = getRelativeDate(2),
        mealType = MealType.DINNER.name,
        recipeId = "rec_3",
        customTitle = "Sheet-Pan Mediterranean Fajitas",
        servings = 4,
        assignedMemberId = "mem_1",
        prepStatus = PrepStatus.NOT_STARTED.name,
        servingTime = "18:30",
        notes = "Warm tortillas and lime wedges."
      )
    )
  }

  fun getSeedGroceryItems(): List<GroceryItemEntity> {
    return listOf(
      GroceryItemEntity(
        id = "groc_out_1",
        name = "Artisan Sourdough Bread",
        category = InventoryCategory.BAKERY.name,
        quantity = 1.0,
        unit = "loaf",
        estimatedCostCents = 549,
        actualCostCents = 0,
        isPurchased = false,
        isManual = false,
        sourceMealId = "Ran Out (0 loaf left in Pantry)",
        assignedMemberId = "mem_2",
        assignedMemberName = "Mark",
        addedByMemberName = "Mark",
        restockReason = "OUT_OF_STOCK",
        currentStockSnapshot = 0.0,
        minStockSnapshot = 1.0,
        storageLocationName = "Pantry • Countertop Bread Box"
      ),
      GroceryItemEntity(
        id = "groc_out_2",
        name = "Salted Grass-Fed Butter",
        category = InventoryCategory.DAIRY.name,
        quantity = 2.0,
        unit = "pack",
        estimatedCostCents = 499,
        actualCostCents = 0,
        isPurchased = false,
        isManual = false,
        sourceMealId = "Ran Out (0 pack left in Refrigerator)",
        assignedMemberId = "mem_1",
        assignedMemberName = "Sarah",
        addedByMemberName = "Sarah",
        restockReason = "OUT_OF_STOCK",
        currentStockSnapshot = 0.0,
        minStockSnapshot = 2.0,
        storageLocationName = "Refrigerator • Upper Door Butter Compartment"
      ),
      GroceryItemEntity(
        id = "groc_low_1",
        name = "Whole Milk",
        category = InventoryCategory.DAIRY.name,
        quantity = 1.0,
        unit = "gallon",
        estimatedCostCents = 399,
        actualCostCents = 0,
        isPurchased = false,
        isManual = false,
        sourceMealId = "Running Low (0.5 / 0.5 gallon)",
        assignedMemberId = "mem_1",
        assignedMemberName = "Sarah",
        addedByMemberName = "Sarah",
        restockReason = "LOW_STOCK",
        currentStockSnapshot = 0.5,
        minStockSnapshot = 0.5,
        storageLocationName = "Refrigerator • Right Door Gallon Bin"
      ),
      GroceryItemEntity(
        id = "groc_low_2",
        name = "Baby Spinach",
        category = InventoryCategory.PRODUCE.name,
        quantity = 1.0,
        unit = "bag",
        estimatedCostCents = 349,
        actualCostCents = 0,
        isPurchased = false,
        isManual = false,
        sourceMealId = "Running Low (1 / 1 bag)",
        assignedMemberId = "mem_2",
        assignedMemberName = "Mark",
        addedByMemberName = "Mark",
        restockReason = "LOW_STOCK",
        currentStockSnapshot = 1.0,
        minStockSnapshot = 1.0,
        storageLocationName = "Refrigerator • Left Crisper Drawer"
      ),
      GroceryItemEntity(
        id = "groc_1",
        name = "Lean Ground Beef (85/15)",
        category = InventoryCategory.MEAT_SEAFOOD.name,
        quantity = 1.5,
        unit = "lbs",
        estimatedCostCents = 899,
        actualCostCents = 899,
        isPurchased = true,
        isManual = false,
        sourceMealId = "Classic Family Beef Bolognese",
        assignedMemberId = "mem_1",
        assignedMemberName = "Sarah",
        addedByMemberName = "Sarah",
        purchasedByMemberName = "Sarah",
        restockReason = "MEAL_PLAN"
      ),
      GroceryItemEntity(
        id = "groc_3",
        name = "Parmesan Reggiano Wedge",
        category = InventoryCategory.DAIRY.name,
        quantity = 1.0,
        unit = "piece",
        estimatedCostCents = 599,
        actualCostCents = 0,
        isPurchased = false,
        isManual = false,
        sourceMealId = "Classic Family Beef Bolognese",
        assignedMemberId = "mem_2",
        assignedMemberName = "Mark",
        addedByMemberName = "Sarah",
        restockReason = "MEAL_PLAN"
      )
    )
  }

  fun getSeedWasteRecords(): List<FoodWasteEntity> {
    return listOf(
      FoodWasteEntity(
        id = "waste_1",
        itemName = "Greek Yogurt (partial tub)",
        quantity = 0.5,
        unit = "tub",
        reason = "Expired",
        estimatedLossCents = 250,
        timestampMillis = System.currentTimeMillis() - (86400000L * 3)
      ),
      FoodWasteEntity(
        id = "waste_2",
        itemName = "Avocados (overripe)",
        quantity = 2.0,
        unit = "pieces",
        reason = "Spoilage",
        estimatedLossCents = 300,
        timestampMillis = System.currentTimeMillis() - (86400000L * 6)
      )
    )
  }

  fun getSeedMaintenanceTasks(): List<MaintenanceTaskEntity> {
    return listOf(
      MaintenanceTaskEntity(
        id = "maint_hvac_filter",
        title = "Change HVAC Air Filter",
        systemCategory = "HVAC",
        scheduleType = "TODAY",
        dueDateString = getRelativeDate(0),
        status = "DUE_SOON",
        assignedMemberId = "mem_1",
        assignedMemberName = "Sarah",
        estimatedCostCents = 2800,
        notes = "Replace 20x25x1 MERV-11 filter in hallway return vent.",
        checklistPinned = true,
        completedAtMillis = 0L
      ),
      MaintenanceTaskEntity(
        id = "maint_water_softener",
        title = "Check Water Softener Salt",
        systemCategory = "PLUMBING",
        scheduleType = "TODAY",
        dueDateString = getRelativeDate(0),
        status = "SCHEDULED",
        assignedMemberId = "mem_2",
        assignedMemberName = "Mark",
        estimatedCostCents = 1400,
        notes = "Top up brine tank if below 1/3 full.",
        checklistPinned = true,
        completedAtMillis = 0L
      ),
      MaintenanceTaskEntity(
        id = "maint_smoke_detectors",
        title = "Test Smoke & CO Detectors",
        systemCategory = "SAFETY",
        scheduleType = "WEEKLY",
        dueDateString = getRelativeDate(1),
        status = "DUE_SOON",
        assignedMemberId = "mem_2",
        assignedMemberName = "Mark",
        estimatedCostCents = 1200,
        notes = "Test upstairs hallway, kitchen, and basement alarms.",
        checklistPinned = true,
        completedAtMillis = 0L
      ),
      MaintenanceTaskEntity(
        id = "maint_gutters",
        title = "Inspect & Clean Gutters",
        systemCategory = "ROOF_GUTTERS",
        scheduleType = "SEASONAL",
        dueDateString = getRelativeDate(4),
        status = "SCHEDULED",
        assignedMemberId = "mem_2",
        assignedMemberName = "Mark",
        estimatedCostCents = 0,
        notes = "Clear spring leaves and check downspout drainage.",
        checklistPinned = true,
        completedAtMillis = 0L
      ),
      MaintenanceTaskEntity(
        id = "maint_sump_pump",
        title = "Test & Clean Sump Pump",
        systemCategory = "PLUMBING",
        scheduleType = "SEASONAL",
        dueDateString = getRelativeDate(-2),
        status = "OVERDUE",
        assignedMemberId = "mem_1",
        assignedMemberName = "Sarah",
        estimatedCostCents = 0,
        notes = "Pour bucket of water to confirm float switch activates.",
        checklistPinned = true,
        completedAtMillis = 0L
      ),
      MaintenanceTaskEntity(
        id = "maint_fridge_filter",
        title = "Replace Refrigerator Water Filter",
        systemCategory = "APPLIANCES",
        scheduleType = "SEASONAL",
        dueDateString = getRelativeDate(6),
        status = "SCHEDULED",
        assignedMemberId = "mem_1",
        assignedMemberName = "Sarah",
        estimatedCostCents = 4200,
        notes = "Flush 2 gallons after installing new cartridge.",
        checklistPinned = false,
        completedAtMillis = 0L
      )
    )
  }

  fun getSeedMaintenanceServiceLogs(): List<MaintenanceServiceLogEntity> {
    return listOf(
      MaintenanceServiceLogEntity(
        id = "mlog_hvac_1",
        taskId = "maint_hvac_filter",
        systemCategory = "HVAC",
        title = "HVAC Seasonal Tune-Up",
        serviceDateString = getRelativeDate(-21),
        itemCount = 12,
        costCents = 13000,
        providerOrNotes = "Coils cleaned, airflow calibrated & refrigerant checked",
        healthStatus = "GOOD",
        performedByMemberName = "Mark",
        isExternalWorkerVisit = true,
        workerName = "Marcus Vance",
        companyName = "Apex Comfort HVAC",
        visitType = "Routine Check",
        problemReported = "Seasonal AC & furnace coil check and thermostat calibration",
        isProblemSolved = true,
        promisedCallbackDateString = ""
      ),
      MaintenanceServiceLogEntity(
        id = "mlog_roof_1",
        taskId = "maint_gutters",
        systemCategory = "ROOF_GUTTERS",
        title = "Roof & Gutter Seal Inspection",
        serviceDateString = getRelativeDate(-45),
        itemCount = 8,
        costCents = 55000,
        providerOrNotes = "Resealed chimney flashing & cleared downspout joints",
        healthStatus = "GOOD",
        performedByMemberName = "Sarah",
        isExternalWorkerVisit = true,
        workerName = "Elena Rostova",
        companyName = "ClearSky Roofing",
        visitType = "Repair",
        problemReported = "Damp spot near attic chimney flashing after heavy rain",
        isProblemSolved = true,
        promisedCallbackDateString = ""
      ),
      MaintenanceServiceLogEntity(
        id = "mlog_plumb_1",
        taskId = "maint_water_softener",
        systemCategory = "PLUMBING",
        title = "Water Heater Flush & Valve Check",
        serviceDateString = getRelativeDate(-5),
        itemCount = 5,
        costCents = 9500,
        providerOrNotes = "Ordered replacement brass pressure relief valve; temporary seal applied",
        healthStatus = "DUE_SOON",
        performedByMemberName = "Mark",
        isExternalWorkerVisit = true,
        workerName = "Devon Brooks",
        companyName = "Metro Rooter & Plumbing",
        visitType = "Repair",
        problemReported = "Water heater pressure relief valve dripping intermittently",
        isProblemSolved = false,
        promisedCallbackDateString = getRelativeDate(2)
      )
    )
  }

  fun getSeedHouseholdNotes(): List<HouseholdNoteEntity> {
    val now = System.currentTimeMillis()
    return listOf(
      HouseholdNoteEntity(
        id = "hnote_1",
        title = "Change HVAC air filters",
        body = "Spare 20x25 filters are on the top garage shelf.",
        dueLabel = "By Friday",
        pinned = true,
        completed = false,
        authorMemberName = "Sarah",
        timestampMillis = now - 3600_000L * 2
      ),
      HouseholdNoteEntity(
        id = "hnote_2",
        title = "Leo's soccer jersey in laundry room",
        body = "Needs cold wash before Saturday morning game.",
        dueLabel = "Tonight",
        pinned = true,
        completed = false,
        authorMemberName = "Mark",
        timestampMillis = now - 3600_000L * 5
      ),
      HouseholdNoteEntity(
        id = "hnote_3",
        title = "Family BBQ on Sunday at 3 PM",
        body = "Confirm extra charcoal & fresh salad greens on shopping list.",
        dueLabel = "Sunday 3 PM",
        pinned = false,
        completed = false,
        authorMemberName = "Sarah",
        timestampMillis = now - 3600_000L * 18
      )
    )
  }

  fun getSeedCalendarEvents(): List<FamilyCalendarEventEntity> {
    return listOf(
      FamilyCalendarEventEntity(
        id = "cal_1",
        title = "Family Dinner & Weekly Check-In",
        dateString = getRelativeDate(0),
        startTime = "18:30",
        endTime = "19:30",
        allDay = false,
        eventCategory = "FAMILY",
        memberIdsJson = JsonHelper.stringListToJson(listOf("mem_1", "mem_2", "mem_3", "mem_4")),
        memberNamesJson = JsonHelper.stringListToJson(listOf("Sarah", "Mark", "Chloe", "Leo")),
        locationOrNote = "Dining Room • Plan weekend activities",
        weatherTag = "Sunny 72°",
        colorKey = "emerald"
      ),
      FamilyCalendarEventEntity(
        id = "cal_2",
        title = "Chloe's Dentist Appointment",
        dateString = getRelativeDate(1),
        startTime = "15:30",
        endTime = "16:30",
        allDay = false,
        eventCategory = "APPOINTMENT",
        memberIdsJson = JsonHelper.stringListToJson(listOf("mem_1", "mem_3")),
        memberNamesJson = JsonHelper.stringListToJson(listOf("Sarah", "Chloe")),
        locationOrNote = "Oakridge Family Dental",
        weatherTag = "Partly Cloudy 69°",
        colorKey = "rose"
      ),
      FamilyCalendarEventEntity(
        id = "cal_3",
        title = "Leo's Soccer Practice",
        dateString = getRelativeDate(2),
        startTime = "16:00",
        endTime = "17:30",
        allDay = false,
        eventCategory = "FAMILY",
        memberIdsJson = JsonHelper.stringListToJson(listOf("mem_2", "mem_4")),
        memberNamesJson = JsonHelper.stringListToJson(listOf("Mark", "Leo")),
        locationOrNote = "Westfield Community Park Field 3",
        weatherTag = "Sunny 74°",
        colorKey = "indigo"
      ),
      FamilyCalendarEventEntity(
        id = "cal_4",
        title = "HVAC Seasonal Inspection Window",
        dateString = getRelativeDate(3),
        startTime = "10:00",
        endTime = "11:30",
        allDay = false,
        eventCategory = "REMINDER",
        memberIdsJson = JsonHelper.stringListToJson(listOf("mem_2")),
        memberNamesJson = JsonHelper.stringListToJson(listOf("Mark")),
        locationOrNote = "Technician arrival window",
        weatherTag = "Clear 71°",
        colorKey = "amber"
      ),
      FamilyCalendarEventEntity(
        id = "cal_5",
        title = "Weekend Grocery & Farmers Market",
        dateString = getRelativeDate(4),
        startTime = "09:30",
        endTime = "11:00",
        allDay = false,
        eventCategory = "TASK",
        memberIdsJson = JsonHelper.stringListToJson(listOf("mem_1", "mem_2")),
        memberNamesJson = JsonHelper.stringListToJson(listOf("Sarah", "Mark")),
        locationOrNote = "Downtown Market + Organic Grocer",
        weatherTag = "Sunny 75°",
        colorKey = "indigo"
      )
    )
  }

  private fun getBirthdayWithRelativeOffset(year: Int, offsetDaysFromToday: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, offsetDaysFromToday)
    cal.set(Calendar.YEAR, year)
    return dateFormat.format(cal.time)
  }

  fun getSeedRelationshipPeople(): List<RelationshipPersonEntity> {
    val now = System.currentTimeMillis()
    val dayMs = 86_400_000L
    return listOf(
      RelationshipPersonEntity(
        id = "rper_sarah",
        householdId = "local_household",
        linkedFamilyMemberId = "mem_1",
        fullName = "Sarah",
        nickname = "Sarah",
        roleOrTitle = "Partner & Co-Lead",
        category = "IMMEDIATE_FAMILY",
        generationOffset = 0,
        birthDateString = getBirthdayWithRelativeOffset(1989, 11),
        anniversaryDateString = getBirthdayWithRelativeOffset(2016, 18),
        loveLanguage = "QUALITY_TIME",
        preferencesNotes = "Loves morning pour-over coffee, botanical gardens, and Friday date nights.",
        sharedNotes = "Coordinates weekly meal plan and school calendar.",
        privateNotes = "Planning surprise ceramic workshop gift for anniversary.",
        isPrivate = false,
        avatarColorHex = "#10B981",
        phone = "(555) 201-4410",
        email = "sarah@familyos.home",
        address = "Home",
        whatsappNumber = "+15552014410",
        instagramHandle = "sarah.familyos",
        preferredCareChannel = "WHATSAPP",
        giftEligible = true,
        giftAllocationPercent = 18.0,
        giftsPerYearOverride = 0,
        giftIdeas = "Ceramic workshop pass, pour-over kettle, botanical tea set",
        giftStatus = "PLANNED",
        tagsJson = JsonHelper.stringListToJson(listOf("Core Family", "Partner", "Chef")),
        checkInFrequency = "DAILY",
        lastContactedAt = now - (dayMs * 0),
        healthScore = 5,
        createdAt = now - (dayMs * 60),
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipPersonEntity(
        id = "rper_mark",
        householdId = "local_household",
        linkedFamilyMemberId = "mem_2",
        fullName = "Mark",
        nickname = "Mark",
        roleOrTitle = "Partner & Home Steward",
        category = "IMMEDIATE_FAMILY",
        generationOffset = 0,
        birthDateString = getBirthdayWithRelativeOffset(1987, 45),
        anniversaryDateString = getBirthdayWithRelativeOffset(2016, 18),
        loveLanguage = "ACTS_OF_SERVICE",
        preferencesNotes = "Enjoys backyard grilling, cycling trails, and espresso.",
        sharedNotes = "Coaches Leo's weekend soccer and manages home maintenance.",
        privateNotes = "",
        isPrivate = false,
        avatarColorHex = "#0284C7",
        phone = "(555) 201-4411",
        email = "mark@familyos.home",
        address = "Home",
        whatsappNumber = "+15552014411",
        instagramHandle = "mark.rides",
        preferredCareChannel = "WHATSAPP",
        giftEligible = true,
        giftAllocationPercent = 17.0,
        giftsPerYearOverride = 0,
        giftIdeas = "Espresso tamper, trail cycling jersey, cast iron grill press",
        giftStatus = "NONE",
        tagsJson = JsonHelper.stringListToJson(listOf("Core Family", "Partner")),
        checkInFrequency = "DAILY",
        lastContactedAt = now - (dayMs * 0),
        healthScore = 5,
        createdAt = now - (dayMs * 60),
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipPersonEntity(
        id = "rper_chloe",
        householdId = "local_household",
        linkedFamilyMemberId = "mem_3",
        fullName = "Chloe",
        nickname = "Chloe",
        roleOrTitle = "Daughter (Teen)",
        category = "IMMEDIATE_FAMILY",
        generationOffset = 1,
        birthDateString = getBirthdayWithRelativeOffset(2011, 27),
        anniversaryDateString = "",
        loveLanguage = "WORDS_OF_AFFIRMATION",
        preferencesNotes = "Loves sketching, indie playlists, matcha lattes, and robotics club.",
        sharedNotes = "Weekly 1-on-1 coffee & sketchbook walk every Sunday afternoon.",
        privateNotes = "",
        isPrivate = false,
        avatarColorHex = "#8B5CF6",
        phone = "(555) 201-4412",
        email = "chloe@familyos.home",
        address = "Home",
        whatsappNumber = "+15552014412",
        instagramHandle = "chloe.sketches",
        preferredCareChannel = "INSTAGRAM",
        giftEligible = true,
        giftAllocationPercent = 18.0,
        giftsPerYearOverride = 0,
        giftIdeas = "Alcohol art markers, robotics toolkit upgrade, matcha starter kit",
        giftStatus = "PLANNED",
        tagsJson = JsonHelper.stringListToJson(listOf("Core Family", "Teen", "Robotics")),
        checkInFrequency = "DAILY",
        lastContactedAt = now - (dayMs * 1),
        healthScore = 4,
        createdAt = now - (dayMs * 60),
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipPersonEntity(
        id = "rper_leo",
        householdId = "local_household",
        linkedFamilyMemberId = "mem_4",
        fullName = "Leo",
        nickname = "Leo",
        roleOrTitle = "Son",
        category = "IMMEDIATE_FAMILY",
        generationOffset = 1,
        birthDateString = getBirthdayWithRelativeOffset(2017, 62),
        anniversaryDateString = "",
        loveLanguage = "PHYSICAL_TOUCH",
        preferencesNotes = "Obsessed with dinosaurs, soccer, LEGO space sets, and blueberry pancakes.",
        sharedNotes = "Bedtime story ritual every night at 8:00 PM.",
        privateNotes = "",
        isPrivate = false,
        avatarColorHex = "#F59E0B",
        phone = "",
        email = "",
        address = "Home",
        whatsappNumber = "",
        instagramHandle = "",
        preferredCareChannel = "GIFT_AND_MESSAGE",
        giftEligible = true,
        giftAllocationPercent = 15.0,
        giftsPerYearOverride = 0,
        giftIdeas = "LEGO Space Explorer, dinosaur encyclopedia, youth soccer cleats",
        giftStatus = "NONE",
        tagsJson = JsonHelper.stringListToJson(listOf("Core Family", "Soccer", "LEGO")),
        checkInFrequency = "DAILY",
        lastContactedAt = now - (dayMs * 0),
        healthScore = 5,
        createdAt = now - (dayMs * 60),
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipPersonEntity(
        id = "rper_eleanor",
        householdId = "local_household",
        linkedFamilyMemberId = "",
        fullName = "Eleanor Vance",
        nickname = "Grandma Eleanor",
        roleOrTitle = "Maternal Grandmother",
        category = "EXTENDED_FAMILY",
        generationOffset = -1,
        birthDateString = getBirthdayWithRelativeOffset(1958, 5),
        anniversaryDateString = "",
        loveLanguage = "QUALITY_TIME",
        preferencesNotes = "Loves heirloom gardening, Earl Grey tea, and Sunday video calls with the kids.",
        sharedNotes = "Ask her for her sourdough starter recipe next call.",
        privateNotes = "",
        isPrivate = false,
        avatarColorHex = "#EC4899",
        phone = "(555) 318-8820",
        email = "eleanor.vance@example.com",
        address = "412 Maplewood Ln, Oakridge",
        whatsappNumber = "+15553188820",
        instagramHandle = "",
        preferredCareChannel = "CALL",
        giftEligible = true,
        giftAllocationPercent = 12.0,
        giftsPerYearOverride = 0,
        giftIdeas = "Printed hardcover family photo album & loose-leaf Earl Grey tins",
        giftStatus = "PLANNED",
        tagsJson = JsonHelper.stringListToJson(listOf("Grandparent", "Heritage", "Sunday Call")),
        checkInFrequency = "WEEKLY",
        lastContactedAt = now - (dayMs * 11), // Overdue weekly check-in!
        healthScore = 4,
        createdAt = now - (dayMs * 50),
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipPersonEntity(
        id = "rper_robert",
        householdId = "local_household",
        linkedFamilyMemberId = "",
        fullName = "Robert Vance",
        nickname = "Grandpa Rob",
        roleOrTitle = "Maternal Grandfather",
        category = "EXTENDED_FAMILY",
        generationOffset = -1,
        birthDateString = getBirthdayWithRelativeOffset(1956, 84),
        anniversaryDateString = "",
        loveLanguage = "ACTS_OF_SERVICE",
        preferencesNotes = "Woodworking, classic jazz vinyl, and local history stories.",
        sharedNotes = "Helping Leo build a wooden birdhouse next visit.",
        privateNotes = "",
        isPrivate = false,
        avatarColorHex = "#6366F1",
        phone = "(555) 318-8821",
        email = "rob.vance@example.com",
        address = "412 Maplewood Ln, Oakridge",
        whatsappNumber = "+15553188821",
        instagramHandle = "",
        preferredCareChannel = "CALL",
        giftEligible = true,
        giftAllocationPercent = 8.0,
        giftsPerYearOverride = 0,
        giftIdeas = "Blue Note jazz vinyl record, Japanese woodworking chisels",
        giftStatus = "NONE",
        tagsJson = JsonHelper.stringListToJson(listOf("Grandparent", "Heritage", "Woodworking")),
        checkInFrequency = "BIWEEKLY",
        lastContactedAt = now - (dayMs * 19), // Overdue biweekly check-in!
        healthScore = 4,
        createdAt = now - (dayMs * 50),
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipPersonEntity(
        id = "rper_maya",
        householdId = "local_household",
        linkedFamilyMemberId = "",
        fullName = "Maya Chen",
        nickname = "Aunt Maya",
        roleOrTitle = "Sarah's Sister",
        category = "EXTENDED_FAMILY",
        generationOffset = 0,
        birthDateString = getBirthdayWithRelativeOffset(1992, 16),
        anniversaryDateString = "",
        loveLanguage = "RECEIVING_GIFTS",
        preferencesNotes = "Travel photography, spicy Thai food, and specialty loose-leaf tea.",
        sharedNotes = "Hosting Thanksgiving rotation this year.",
        privateNotes = "",
        isPrivate = false,
        avatarColorHex = "#14B8A6",
        phone = "(555) 442-1904",
        email = "maya.chen@example.com",
        address = "Portland, OR",
        whatsappNumber = "+15554421904",
        instagramHandle = "maya.captures",
        preferredCareChannel = "INSTAGRAM",
        giftEligible = true,
        giftAllocationPercent = 7.0,
        giftsPerYearOverride = 0,
        giftIdeas = "Leather camera strap, artisanal Thai spice flight",
        giftStatus = "NONE",
        tagsJson = JsonHelper.stringListToJson(listOf("Sibling", "Extended Family", "Holidays")),
        checkInFrequency = "BIWEEKLY",
        lastContactedAt = now - (dayMs * 9),
        healthScore = 4,
        createdAt = now - (dayMs * 45),
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipPersonEntity(
        id = "rper_sofia",
        householdId = "local_household",
        linkedFamilyMemberId = "",
        fullName = "Sofia Chen",
        nickname = "Cousin Sofia",
        roleOrTitle = "Niece / Cousin",
        category = "EXTENDED_FAMILY",
        generationOffset = 1,
        birthDateString = getBirthdayWithRelativeOffset(2015, 34),
        anniversaryDateString = "",
        loveLanguage = "QUALITY_TIME",
        preferencesNotes = "Loves watercolor painting and summer camp with Chloe and Leo.",
        sharedNotes = "",
        privateNotes = "",
        isPrivate = false,
        avatarColorHex = "#F43F5E",
        phone = "",
        email = "",
        address = "Portland, OR",
        whatsappNumber = "",
        instagramHandle = "",
        preferredCareChannel = "WHATSAPP",
        giftEligible = true,
        giftAllocationPercent = 5.0,
        giftsPerYearOverride = 0,
        giftIdeas = "Pocket watercolor travel palette & sketchbook",
        giftStatus = "NONE",
        tagsJson = JsonHelper.stringListToJson(listOf("Cousin", "Extended Family")),
        checkInFrequency = "MONTHLY",
        lastContactedAt = now - (dayMs * 20),
        healthScore = 4,
        createdAt = now - (dayMs * 40),
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      )
    )
  }

  fun getSeedRelationshipLinks(): List<RelationshipLinkEntity> {
    val now = System.currentTimeMillis()
    return listOf(
      RelationshipLinkEntity(
        id = "rlink_1",
        householdId = "local_household",
        sourceId = "rper_sarah",
        targetId = "rper_mark",
        relationType = "SPOUSE",
        customLabel = "Married 2016",
        notes = "Co-leads of the household",
        createdAt = now,
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipLinkEntity(
        id = "rlink_2",
        householdId = "local_household",
        sourceId = "rper_sarah",
        targetId = "rper_chloe",
        relationType = "PARENT",
        customLabel = "Mother",
        notes = "",
        createdAt = now,
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipLinkEntity(
        id = "rlink_3",
        householdId = "local_household",
        sourceId = "rper_sarah",
        targetId = "rper_leo",
        relationType = "PARENT",
        customLabel = "Mother",
        notes = "",
        createdAt = now,
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipLinkEntity(
        id = "rlink_4",
        householdId = "local_household",
        sourceId = "rper_chloe",
        targetId = "rper_leo",
        relationType = "SIBLING",
        customLabel = "Older Sister",
        notes = "",
        createdAt = now,
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipLinkEntity(
        id = "rlink_5",
        householdId = "local_household",
        sourceId = "rper_eleanor",
        targetId = "rper_sarah",
        relationType = "PARENT",
        customLabel = "Mother",
        notes = "Maternal lineage",
        createdAt = now,
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipLinkEntity(
        id = "rlink_6",
        householdId = "local_household",
        sourceId = "rper_eleanor",
        targetId = "rper_robert",
        relationType = "SPOUSE",
        customLabel = "Married 42 yrs",
        notes = "",
        createdAt = now,
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipLinkEntity(
        id = "rlink_7",
        householdId = "local_household",
        sourceId = "rper_sarah",
        targetId = "rper_maya",
        relationType = "SIBLING",
        customLabel = "Sisters",
        notes = "",
        createdAt = now,
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipLinkEntity(
        id = "rlink_8",
        householdId = "local_household",
        sourceId = "rper_maya",
        targetId = "rper_sofia",
        relationType = "PARENT",
        customLabel = "Mother",
        notes = "",
        createdAt = now,
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      )
    )
  }

  fun getSeedRelationshipInteractions(): List<RelationshipInteractionLogEntity> {
    val now = System.currentTimeMillis()
    val dayMs = 86_400_000L
    return listOf(
      RelationshipInteractionLogEntity(
        id = "rint_1",
        householdId = "local_household",
        personId = "rper_sarah",
        externalContactId = "",
        personName = "Sarah",
        channel = "FAMILY_DINNER",
        summary = "Weekly family sync & Saturday garden plan",
        notes = "Aligned on school carpool and anniversary weekend sitter.",
        moodRating = 5,
        interactionTimestamp = now - (dayMs * 1),
        followUpDateString = getRelativeDate(6),
        isPrivate = false,
        createdAt = now - (dayMs * 1),
        updatedAt = now - (dayMs * 1),
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipInteractionLogEntity(
        id = "rint_2",
        householdId = "local_household",
        personId = "rper_eleanor",
        externalContactId = "",
        personName = "Grandma Eleanor",
        channel = "VIDEO_CALL",
        summary = "Sunday FaceTime catch-up with Leo & Chloe",
        notes = "Shared photos from Leo's soccer match; promised to call before her birthday.",
        moodRating = 5,
        interactionTimestamp = now - (dayMs * 11),
        followUpDateString = getRelativeDate(2),
        isPrivate = false,
        createdAt = now - (dayMs * 11),
        updatedAt = now - (dayMs * 11),
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipInteractionLogEntity(
        id = "rint_3",
        householdId = "local_household",
        personId = "",
        externalContactId = "rext_dr_patel",
        personName = "Dr. Ananya Patel",
        channel = "APPOINTMENT",
        summary = "Annual pediatric wellness check for Leo",
        notes = "All vaccines up to date; peanut allergy action plan refreshed for school.",
        moodRating = 4,
        interactionTimestamp = now - (dayMs * 25),
        followUpDateString = getRelativeDate(160),
        isPrivate = false,
        createdAt = now - (dayMs * 25),
        updatedAt = now - (dayMs * 25),
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      )
    )
  }

  fun getSeedRelationshipMilestones(): List<RelationshipMilestoneEntity> {
    val now = System.currentTimeMillis()
    return listOf(
      RelationshipMilestoneEntity(
        id = "rmile_1",
        householdId = "local_household",
        personId = "rper_eleanor",
        personName = "Grandma Eleanor",
        title = "Grandma Eleanor's Birthday Dinner",
        milestoneType = "BIRTHDAY",
        dateString = getBirthdayWithRelativeOffset(1958, 5),
        isRecurringYearly = true,
        reminderDaysBefore = 7,
        notes = "Order Earl Grey cake & bring printed family photo album.",
        careActionType = "GIFT_AND_MESSAGE",
        includeGift = true,
        giftStatus = "PLANNED",
        isPrivate = false,
        createdAt = now,
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipMilestoneEntity(
        id = "rmile_2",
        householdId = "local_household",
        personId = "rper_sarah",
        personName = "Sarah & Mark",
        title = "Wedding Anniversary",
        milestoneType = "ANNIVERSARY",
        dateString = getBirthdayWithRelativeOffset(2016, 18),
        isRecurringYearly = true,
        reminderDaysBefore = 14,
        notes = "Book Hannah Brooks for babysitting and reserve table at Bistro Verde.",
        careActionType = "GIFT_AND_MESSAGE",
        includeGift = true,
        giftStatus = "PLANNED",
        isPrivate = false,
        createdAt = now,
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      RelationshipMilestoneEntity(
        id = "rmile_3",
        householdId = "local_household",
        personId = "rper_chloe",
        personName = "Chloe",
        title = "Robotics Regional Showcase",
        milestoneType = "FAMILY_TRADITION",
        dateString = getRelativeDate(12),
        isRecurringYearly = false,
        reminderDaysBefore = 5,
        notes = "Whole family cheering section at Oakridge High auditorium.",
        careActionType = "GIFT_AND_MESSAGE",
        includeGift = true,
        giftStatus = "NONE",
        isPrivate = false,
        createdAt = now,
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      )
    )
  }

  fun getSeedExternalContacts(): List<ExternalContactEntity> {
    val now = System.currentTimeMillis()
    val dayMs = 86_400_000L
    return listOf(
      ExternalContactEntity(
        id = "rext_dr_patel",
        householdId = "local_household",
        fullName = "Dr. Ananya Patel",
        organization = "Oakridge Pediatrics",
        roleOrSpecialty = "Family Pediatrician",
        category = "PROFESSIONAL",
        phone = "(555) 704-2210",
        email = "care@oakridgepeds.example.com",
        address = "850 Wellness Blvd, Suite 210",
        whatsappNumber = "",
        instagramHandle = "",
        preferredCareChannel = "CALL",
        giftEligible = false,
        isEmergencyContact = true,
        tagsJson = JsonHelper.stringListToJson(listOf("Doctor", "Emergency", "Kids Health")),
        checkInFrequency = "QUARTERLY",
        lastContactedAt = now - (dayMs * 25),
        nextFollowUpDateString = getRelativeDate(65),
        notes = "After-hours nurse line available on same number. Knows Leo's peanut allergy plan.",
        isPrivate = false,
        createdAt = now - (dayMs * 90),
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      ExternalContactEntity(
        id = "rext_ms_carter",
        householdId = "local_household",
        fullName = "Ms. Lauren Carter",
        organization = "Westfield Elementary",
        roleOrSpecialty = "3rd Grade Teacher (Leo)",
        category = "PROFESSIONAL",
        phone = "(555) 612-3390",
        email = "lcarter@westfield.edu",
        address = "Westfield Elementary Room 204",
        whatsappNumber = "",
        instagramHandle = "",
        preferredCareChannel = "EMAIL",
        giftEligible = false,
        giftIdeas = "Teacher appreciation coffee card",
        isEmergencyContact = false,
        tagsJson = JsonHelper.stringListToJson(listOf("School", "Teacher", "Leo")),
        checkInFrequency = "MONTHLY",
        lastContactedAt = now - (dayMs * 18),
        nextFollowUpDateString = getRelativeDate(9),
        notes = "Prefers email updates before 4 PM; coordinating spring science fair.",
        isPrivate = false,
        createdAt = now - (dayMs * 80),
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      ExternalContactEntity(
        id = "rext_hannah",
        householdId = "local_household",
        fullName = "Hannah Brooks",
        organization = "Trusted Local Care",
        roleOrSpecialty = "Babysitter & Pet Sitter",
        category = "COMMUNITY",
        phone = "(555) 883-1049",
        email = "hannah.brooks@example.com",
        address = "2 blocks north on Cedar St",
        whatsappNumber = "+15558831049",
        instagramHandle = "hannah.b.care",
        preferredCareChannel = "WHATSAPP",
        giftEligible = false,
        isEmergencyContact = true,
        tagsJson = JsonHelper.stringListToJson(listOf("Babysitter", "Emergency", "Date Night")),
        checkInFrequency = "MONTHLY",
        lastContactedAt = now - (dayMs * 35), // Overdue monthly check-in!
        nextFollowUpDateString = getRelativeDate(3),
        notes = "CPR certified; kids adore her. Confirm availability for anniversary evening.",
        isPrivate = false,
        createdAt = now - (dayMs * 70),
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      ExternalContactEntity(
        id = "rext_david_kim",
        householdId = "local_household",
        fullName = "David Kim",
        organization = "Next-Door Neighbor",
        roleOrSpecialty = "Neighbor & Spare Key Holder",
        category = "COMMUNITY",
        phone = "(555) 919-7742",
        email = "david.kim@example.com",
        address = "118 Birchwood Ave",
        whatsappNumber = "+15559197742",
        instagramHandle = "",
        preferredCareChannel = "WHATSAPP",
        giftEligible = false,
        isEmergencyContact = true,
        tagsJson = JsonHelper.stringListToJson(listOf("Neighbor", "Emergency", "Spare Key")),
        checkInFrequency = "BIWEEKLY",
        lastContactedAt = now - (dayMs * 5),
        nextFollowUpDateString = "",
        notes = "Holds our spare house key and waters garden during family travel.",
        isPrivate = false,
        createdAt = now - (dayMs * 120),
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      ),
      ExternalContactEntity(
        id = "rext_priya",
        householdId = "local_household",
        fullName = "Priya Nair",
        organization = "Family Friend",
        roleOrSpecialty = "Close Friend & Soccer Carpool",
        category = "FRIEND",
        phone = "(555) 405-6631",
        email = "priya.nair@example.com",
        address = "304 Willow Creek Rd",
        whatsappNumber = "+15554056631",
        instagramHandle = "priya.nair.home",
        preferredCareChannel = "WHATSAPP",
        giftEligible = false,
        giftIdeas = "Artisan olive oil or sourdough loaf",
        isEmergencyContact = false,
        tagsJson = JsonHelper.stringListToJson(listOf("Close Friend", "Carpool", "BBQ")),
        checkInFrequency = "BIWEEKLY",
        lastContactedAt = now - (dayMs * 17), // Overdue biweekly check-in!
        nextFollowUpDateString = getRelativeDate(1),
        notes = "Invite Priya's family to Sunday BBQ; shares Saturday soccer carpool.",
        isPrivate = false,
        createdAt = now - (dayMs * 100),
        updatedAt = now,
        isDeleted = false,
        syncStatus = "LOCAL_ONLY"
      )
    )
  }

  fun getSeedLibraryBooks(): List<LibraryBookEntity> {
    val now = System.currentTimeMillis()
    val todayEpochDay = now / 86_400_000L
    return listOf(
      com.example.familyos.model.LibraryBook(
        id = "book_atomic_habits",
        title = "Atomic Habits",
        author = "James Clear",
        isbn = "978-0735211292",
        category = com.example.familyos.model.BookCategory.PERSONAL_GROWTH,
        format = com.example.familyos.model.BookFormat.HARDCOVER,
        shelfLocation = "Study Room • Top Walnut Shelf",
        studyAreaId = "area_quiet_study_desk",
        totalPages = 320,
        currentPage = 215,
        readingStatus = com.example.familyos.model.ReadingStatus.READING,
        ownerMemberId = "mem_1",
        currentReaderMemberId = "mem_1",
        rating = 5,
        keyTakeaway = "Small 1% daily systems compound into remarkable family & personal identity shifts.",
        tags = listOf("Habits", "Mindset", "Systems"),
        isFavorite = true,
        isPrivate = false,
        updatedAtEpochMillis = now - 3_600_000L
      ).toEntity(),
      com.example.familyos.model.LibraryBook(
        id = "book_deep_work",
        title = "Deep Work",
        author = "Cal Newport",
        isbn = "978-1455586691",
        category = com.example.familyos.model.BookCategory.PERSONAL_GROWTH,
        format = com.example.familyos.model.BookFormat.PAPERBACK,
        shelfLocation = "Study Room • Focus Reference Shelf",
        studyAreaId = "area_quiet_study_desk",
        totalPages = 296,
        currentPage = 296,
        readingStatus = com.example.familyos.model.ReadingStatus.COMPLETED,
        ownerMemberId = "mem_2",
        currentReaderMemberId = "mem_2",
        rating = 5,
        keyTakeaway = "Protect distraction-free 45-minute focus blocks with clear rituals and shutdown routines.",
        tags = listOf("Focus", "Productivity", "Career"),
        isFavorite = true,
        isPrivate = false,
        updatedAtEpochMillis = now - 7_200_000L
      ).toEntity(),
      com.example.familyos.model.LibraryBook(
        id = "book_robotics_python",
        title = "Python for Teen Robotics & Makers",
        author = "Dr. Elena Vance",
        isbn = "978-1098123456",
        category = com.example.familyos.model.BookCategory.SCIENCE_TECH,
        format = com.example.familyos.model.BookFormat.WORKBOOK,
        shelfLocation = "Maker Studio • Engineering Cubby",
        studyAreaId = "area_shared_study_table",
        totalPages = 240,
        currentPage = 148,
        readingStatus = com.example.familyos.model.ReadingStatus.READING,
        ownerMemberId = "mem_3",
        currentReaderMemberId = "mem_3",
        rating = 5,
        keyTakeaway = "PID sensor loops and clean modular state machines make autonomous bots reliable.",
        tags = listOf("Robotics", "Python", "STEM"),
        isFavorite = true,
        isPrivate = false,
        updatedAtEpochMillis = now - 10_800_000L
      ).toEntity(),
      com.example.familyos.model.LibraryBook(
        id = "book_wild_robot",
        title = "The Wild Robot",
        author = "Peter Brown",
        isbn = "978-0316381994",
        category = com.example.familyos.model.BookCategory.KIDS_YOUTH,
        format = com.example.familyos.model.BookFormat.HARDCOVER,
        shelfLocation = "Living Room • Reading Nook Basket",
        studyAreaId = "area_reading_nook",
        totalPages = 288,
        currentPage = 164,
        readingStatus = com.example.familyos.model.ReadingStatus.READING,
        ownerMemberId = "mem_4",
        currentReaderMemberId = "mem_4",
        rating = 5,
        keyTakeaway = "Kindness and curiosity help Roz adapt and unite the island animals.",
        tags = listOf("Bedtime Read", "Adventure", "Illustrated"),
        isFavorite = true,
        isPrivate = false,
        updatedAtEpochMillis = now - 14_400_000L
      ).toEntity(),
      com.example.familyos.model.LibraryBook(
        id = "book_whole_brain_child",
        title = "The Whole-Brain Child",
        author = "Daniel J. Siegel & Tina Payne Bryson",
        isbn = "978-0553386691",
        category = com.example.familyos.model.BookCategory.PARENTING_FAMILY,
        format = com.example.familyos.model.BookFormat.PAPERBACK,
        shelfLocation = "Living Room • Main Bookcase",
        studyAreaId = "area_reading_nook",
        totalPages = 192,
        currentPage = 192,
        readingStatus = com.example.familyos.model.ReadingStatus.COMPLETED,
        ownerMemberId = "mem_1",
        currentReaderMemberId = "",
        borrowerName = "Priya Nair",
        borrowedDateEpochDay = todayEpochDay - 16L,
        dueDateEpochDay = todayEpochDay - 2L,
        rating = 5,
        keyTakeaway = "Connect and redirect: engage emotional right-brain empathy before left-brain logic.",
        tags = listOf("Parenting", "Empathy", "Lent Out"),
        isFavorite = false,
        isPrivate = false,
        updatedAtEpochMillis = now - 18_000_000L
      ).toEntity(),
      com.example.familyos.model.LibraryBook(
        id = "book_salt_fat_acid_heat",
        title = "Salt, Fat, Acid, Heat",
        author = "Samin Nosrat",
        isbn = "978-1476753836",
        category = com.example.familyos.model.BookCategory.COOKING_HOME,
        format = com.example.familyos.model.BookFormat.HARDCOVER,
        shelfLocation = "Kitchen • Culinary Credenza",
        studyAreaId = "area_reading_nook",
        totalPages = 480,
        currentPage = 110,
        readingStatus = com.example.familyos.model.ReadingStatus.REFERENCE,
        ownerMemberId = "mem_1",
        currentReaderMemberId = "mem_1",
        rating = 5,
        keyTakeaway = "Balance bright acid at the end of cooking to lift rich braised dishes.",
        tags = listOf("Culinary", "Reference", "Flavor"),
        isFavorite = true,
        isPrivate = false,
        updatedAtEpochMillis = now - 21_600_000L
      ).toEntity()
    )
  }

  fun getSeedStudyAreas(): List<StudyAreaEntity> {
    val now = System.currentTimeMillis()
    return listOf(
      com.example.familyos.model.StudyArea(
        id = "area_quiet_study_desk",
        name = "Quiet Study Sanctuary Desk",
        roomLocation = "Upstairs Study Alcove",
        environmentType = com.example.familyos.model.StudyEnvironmentType.DEEP_FOCUS_DESK,
        status = com.example.familyos.model.StudyAreaStatus.AVAILABLE,
        capacity = 1,
        noiseLevelLabel = "Silent Deep-Work Zone",
        lightingProfile = "Warm 3000K Task Lamp + North Window",
        equipmentChecklist = listOf(
          com.example.familyos.model.StudyEquipmentItem("eq_1", "Ergonomic Chair & Footrest", true),
          com.example.familyos.model.StudyEquipmentItem("eq_2", "Noise-Canceling Headphones", true),
          com.example.familyos.model.StudyEquipmentItem("eq_3", "Analog Pomodoro Timer & Notepad", true),
          com.example.familyos.model.StudyEquipmentItem("eq_4", "USB-C Dock & Reading Stand", true)
        ),
        assignedMemberId = "mem_1",
        currentSessionTopic = "Evening Reading & Leadership Notes",
        quietHoursSchedule = "06:30 - 08:00 & 19:30 - 21:30",
        nextScheduledBlockEpochMillis = now + 3_600_000L * 4,
        readinessScore = 98,
        notes = "Phone-free sanctuary desk. Keep water carafe and highlighter tray stocked.",
        updatedAtEpochMillis = now
      ).toEntity(),
      com.example.familyos.model.StudyArea(
        id = "area_reading_nook",
        name = "Sunlit Window Reading Nook",
        roomLocation = "Living Room Bay Window",
        environmentType = com.example.familyos.model.StudyEnvironmentType.READING_NOOK,
        status = com.example.familyos.model.StudyAreaStatus.AVAILABLE,
        capacity = 2,
        noiseLevelLabel = "Soft Acoustic / Read-Aloud",
        lightingProfile = "Natural Daylight + Brass Floor Lamp",
        equipmentChecklist = listOf(
          com.example.familyos.model.StudyEquipmentItem("eq_5", "Throw Blanket & Lumbar Pillows", true),
          com.example.familyos.model.StudyEquipmentItem("eq_6", "Kids Book Basket & Bookmarks", true),
          com.example.familyos.model.StudyEquipmentItem("eq_7", "Warm Tea Coaster Side Table", true)
        ),
        assignedMemberId = "mem_4",
        currentSessionTopic = "Family Read-Aloud & Chapter Books",
        quietHoursSchedule = "16:30 - 17:30 & 20:00 - 20:45",
        nextScheduledBlockEpochMillis = now + 3_600_000L * 2,
        readinessScore = 95,
        notes = "Favorite spot for Leo's 20-minute evening chapter reading with Sarah or Mark.",
        updatedAtEpochMillis = now
      ).toEntity(),
      com.example.familyos.model.StudyArea(
        id = "area_shared_study_table",
        name = "STEM & Homework Workbench",
        roomLocation = "Family Den • East Wall",
        environmentType = com.example.familyos.model.StudyEnvironmentType.SHARED_STUDY_TABLE,
        status = com.example.familyos.model.StudyAreaStatus.IN_FOCUS_SESSION,
        capacity = 2,
        noiseLevelLabel = "Collaborative Study",
        lightingProfile = "Daylight LED Bar + Whiteboard Spot",
        equipmentChecklist = listOf(
          com.example.familyos.model.StudyEquipmentItem("eq_8", "Magnetic Glass Whiteboard & Markers", true),
          com.example.familyos.model.StudyEquipmentItem("eq_9", "Graph Paper, Compass & Calculators", true),
          com.example.familyos.model.StudyEquipmentItem("eq_10", "Robotics Kit & Charging Tray", true)
        ),
        assignedMemberId = "mem_3",
        currentSessionTopic = "Chloe's Python Robotics & Algebra Prep",
        quietHoursSchedule = "16:00 - 18:30 Weekdays",
        nextScheduledBlockEpochMillis = now + 1_800_000L,
        readinessScore = 92,
        notes = "Reset workbench surface and cap dry-erase markers before dinner.",
        updatedAtEpochMillis = now
      ).toEntity()
    )
  }

  fun getSeedGrowthGoals(): List<PersonalGrowthGoalEntity> {
    val now = System.currentTimeMillis()
    val todayEpochDay = now / 86_400_000L
    return listOf(
      com.example.familyos.model.PersonalGrowthGoal(
        id = "goal_sarah_mindful_leadership",
        memberId = "mem_1",
        title = "Mindful Family Leadership & Evening Reading",
        pillar = com.example.familyos.model.GrowthPillar.FAMILY_LEADERSHIP,
        status = com.example.familyos.model.GrowthGoalStatus.ACTIVE,
        targetSkillOrOutcome = "Complete 12 leadership & family systems books this year with actionable weekly notes",
        linkedBookId = "book_atomic_habits",
        preferredStudyAreaId = "area_quiet_study_desk",
        habitPrompt = "25m deep reading + 1 reflection takeaway after dinner cleanup",
        habitCadence = com.example.familyos.model.HabitCadence.DAILY,
        targetMinutesPerWeek = 175,
        loggedMinutesThisWeek = 135,
        totalLoggedMinutes = 890,
        streakDays = 9,
        lastCompletedEpochDay = todayEpochDay,
        targetDateEpochDay = todayEpochDay + 30L,
        rewardPointsOnCompletion = 30,
        milestones = listOf(
          com.example.familyos.model.GrowthMilestoneStep("ms_1", "Finish Part I & II of Atomic Habits", true, todayEpochDay - 5L),
          com.example.familyos.model.GrowthMilestoneStep("ms_2", "Design family evening reset ritual card", true, todayEpochDay - 2L),
          com.example.familyos.model.GrowthMilestoneStep("ms_3", "Complete final chapters & synthesize 5 household takeaways", false, null)
        ),
        reflectionSummary = "Replacing evening phone scrolling with 25 minutes at the Study Desk has boosted sleep and calm.",
        isPrivate = false,
        updatedAtEpochMillis = now
      ).toEntity(),
      com.example.familyos.model.PersonalGrowthGoal(
        id = "goal_mark_system_architecture",
        memberId = "mem_2",
        title = "Distributed Systems & Deep Work Mastery",
        pillar = com.example.familyos.model.GrowthPillar.CAREER_SKILLS,
        status = com.example.familyos.model.GrowthGoalStatus.ACTIVE,
        targetSkillOrOutcome = "Practice 3 uninterrupted 45-minute morning focus blocks per week",
        linkedBookId = "book_deep_work",
        preferredStudyAreaId = "area_quiet_study_desk",
        habitPrompt = "45m morning deep-work architecture study before checking messages",
        habitCadence = com.example.familyos.model.HabitCadence.THREE_PER_WEEK,
        targetMinutesPerWeek = 150,
        loggedMinutesThisWeek = 115,
        totalLoggedMinutes = 740,
        streakDays = 6,
        lastCompletedEpochDay = todayEpochDay - 1L,
        targetDateEpochDay = todayEpochDay + 21L,
        rewardPointsOnCompletion = 35,
        milestones = listOf(
          com.example.familyos.model.GrowthMilestoneStep("ms_4", "Complete Deep Work shutdown ritual template", true, todayEpochDay - 7L),
          com.example.familyos.model.GrowthMilestoneStep("ms_5", "Log 10 distraction-free 45m study blocks", true, todayEpochDay - 1L),
          com.example.familyos.model.GrowthMilestoneStep("ms_6", "Publish technical architecture study notes", false, null)
        ),
        reflectionSummary = "Morning blocks at the Upstairs Study Desk double my weekly learning velocity.",
        isPrivate = false,
        updatedAtEpochMillis = now - 3_600_000L
      ).toEntity(),
      com.example.familyos.model.PersonalGrowthGoal(
        id = "goal_chloe_robotics_python",
        memberId = "mem_3",
        title = "Autonomous Robotics Python & Sensor Fusion",
        pillar = com.example.familyos.model.GrowthPillar.ACADEMIC_MASTERY,
        status = com.example.familyos.model.GrowthGoalStatus.ACTIVE,
        targetSkillOrOutcome = "Build and program autonomous line-tracking & obstacle avoidance before regional showcase",
        linkedBookId = "book_robotics_python",
        preferredStudyAreaId = "area_shared_study_table",
        habitPrompt = "30m Python workbook lab + whiteboard pseudocode practice",
        habitCadence = com.example.familyos.model.HabitCadence.WEEKDAYS,
        targetMinutesPerWeek = 180,
        loggedMinutesThisWeek = 155,
        totalLoggedMinutes = 620,
        streakDays = 7,
        lastCompletedEpochDay = todayEpochDay,
        targetDateEpochDay = todayEpochDay + 12L,
        rewardPointsOnCompletion = 40,
        milestones = listOf(
          com.example.familyos.model.GrowthMilestoneStep("ms_7", "Complete Chapters 1-5 sensor calibration labs", true, todayEpochDay - 4L),
          com.example.familyos.model.GrowthMilestoneStep("ms_8", "Tune PID controller loop on test track", true, todayEpochDay),
          com.example.familyos.model.GrowthMilestoneStep("ms_9", "Run full 3-minute autonomous demo routine", false, null)
        ),
        reflectionSummary = "Drawing state transitions on the glass whiteboard first saved hours of debugging.",
        isPrivate = false,
        updatedAtEpochMillis = now - 7_200_000L
      ).toEntity(),
      com.example.familyos.model.PersonalGrowthGoal(
        id = "goal_leo_adventure_reader",
        memberId = "mem_4",
        title = "Leo's Chapter Book Adventure Club",
        pillar = com.example.familyos.model.GrowthPillar.INTELLECTUAL,
        status = com.example.familyos.model.GrowthGoalStatus.ACTIVE,
        targetSkillOrOutcome = "Read 20 minutes every evening in the Sunlit Reading Nook and finish The Wild Robot",
        linkedBookId = "book_wild_robot",
        preferredStudyAreaId = "area_reading_nook",
        habitPrompt = "20m aloud or independent chapter reading in the Window Nook",
        habitCadence = com.example.familyos.model.HabitCadence.DAILY,
        targetMinutesPerWeek = 140,
        loggedMinutesThisWeek = 120,
        totalLoggedMinutes = 480,
        streakDays = 11,
        lastCompletedEpochDay = todayEpochDay,
        targetDateEpochDay = todayEpochDay + 14L,
        rewardPointsOnCompletion = 25,
        milestones = listOf(
          com.example.familyos.model.GrowthMilestoneStep("ms_10", "Read first 100 pages of The Wild Robot", true, todayEpochDay - 6L),
          com.example.familyos.model.GrowthMilestoneStep("ms_11", "Reach page 160 & draw favorite island scene", true, todayEpochDay),
          com.example.familyos.model.GrowthMilestoneStep("ms_12", "Finish book & pick next family adventure title", false, null)
        ),
        reflectionSummary = "Leo loves earning bonus points when he explains his favorite chapter at dinner!",
        isPrivate = false,
        updatedAtEpochMillis = now - 10_800_000L
      ).toEntity()
    )
  }

  fun getSeedStudySessions(): List<StudySessionLogEntity> {
    val now = System.currentTimeMillis()
    val todayEpochDay = now / 86_400_000L
    return listOf(
      com.example.familyos.model.StudySessionLog(
        id = "sess_1",
        memberId = "mem_1",
        studyAreaId = "area_quiet_study_desk",
        bookId = "book_atomic_habits",
        growthGoalId = "goal_sarah_mindful_leadership",
        title = "Atomic Habits • Environment Design Chapters",
        durationMinutes = 25,
        pagesRead = 18,
        focusRating = 5,
        pointsAwarded = 10,
        sessionEpochDay = todayEpochDay,
        startTimeLabel = "20:15",
        takeawayNote = "Make good habits obvious by placing books and study notebooks in plain sight.",
        isPrivate = false,
        updatedAtEpochMillis = now - 3_600_000L
      ).toEntity(),
      com.example.familyos.model.StudySessionLog(
        id = "sess_2",
        memberId = "mem_3",
        studyAreaId = "area_shared_study_table",
        bookId = "book_robotics_python",
        growthGoalId = "goal_chloe_robotics_python",
        title = "PID Feedback Loop Lab & Code Review",
        durationMinutes = 45,
        pagesRead = 22,
        focusRating = 5,
        pointsAwarded = 20,
        sessionEpochDay = todayEpochDay,
        startTimeLabel = "17:00",
        takeawayNote = "Reduced oscillation by lowering derivative gain and smoothing ultrasonic readings.",
        isPrivate = false,
        updatedAtEpochMillis = now - 7_200_000L
      ).toEntity(),
      com.example.familyos.model.StudySessionLog(
        id = "sess_3",
        memberId = "mem_4",
        studyAreaId = "area_reading_nook",
        bookId = "book_wild_robot",
        growthGoalId = "goal_leo_adventure_reader",
        title = "The Wild Robot • Chapters 38 to 43",
        durationMinutes = 25,
        pagesRead = 20,
        focusRating = 5,
        pointsAwarded = 10,
        sessionEpochDay = todayEpochDay,
        startTimeLabel = "19:45",
        takeawayNote = "Read aloud with Mom; practiced new vocabulary words about migration.",
        isPrivate = false,
        updatedAtEpochMillis = now - 10_800_000L
      ).toEntity(),
      com.example.familyos.model.StudySessionLog(
        id = "sess_4",
        memberId = "mem_2",
        studyAreaId = "area_quiet_study_desk",
        bookId = "book_deep_work",
        growthGoalId = "goal_mark_system_architecture",
        title = "Morning Deep Work • Rule #2 Embrace Boredom",
        durationMinutes = 45,
        pagesRead = 24,
        focusRating = 5,
        pointsAwarded = 20,
        sessionEpochDay = todayEpochDay - 1L,
        startTimeLabel = "06:45",
        takeawayNote = "Scheduled offline focus blocks train attention stamina just like interval running.",
        isPrivate = false,
        updatedAtEpochMillis = now - 86_400_000L
      ).toEntity()
    )
  }

  fun getSeedStudyNotes(): List<StudyReflectionNoteEntity> {
    val now = System.currentTimeMillis()
    val todayEpochDay = now / 86_400_000L
    return listOf(
      com.example.familyos.model.StudyReflectionNote(
        id = "snote_1",
        memberId = "mem_1",
        bookId = "book_atomic_habits",
        growthGoalId = "goal_sarah_mindful_leadership",
        noteType = com.example.familyos.model.StudyNoteType.BOOK_HIGHLIGHT,
        title = "Be the Architect of Your Environment",
        quoteOrHighlight = "You do not rise to the level of your goals. You fall to the level of your systems.",
        pageReference = "p. 27 & p. 87",
        reflectionBody = "When our reading nook basket and study desk are reset each evening, everyone naturally gravitates toward reading instead of screens.",
        actionItem = "Keep a 5-minute 8:30 PM study area reset in our evening routine.",
        tags = listOf("Environment Design", "Family Culture", "Habits"),
        isPinned = true,
        isPrivate = false,
        createdAtEpochDay = todayEpochDay,
        updatedAtEpochMillis = now - 3_600_000L
      ).toEntity(),
      com.example.familyos.model.StudyReflectionNote(
        id = "snote_2",
        memberId = "mem_3",
        bookId = "book_robotics_python",
        growthGoalId = "goal_chloe_robotics_python",
        noteType = com.example.familyos.model.StudyNoteType.STUDY_SUMMARY,
        title = "PID Controller Tuning Formula Notes",
        quoteOrHighlight = "Start with Kp until steady oscillation, then introduce Kd to dampen overshoot before adding small Ki.",
        pageReference = "p. 142",
        reflectionBody = "Tested on the den floor track: Kp=1.4, Kd=0.35 kept the robot centered even on sharp turns.",
        actionItem = "Document telemetry plots in robotics showcase binder.",
        tags = listOf("Robotics", "Python", "PID"),
        isPinned = true,
        isPrivate = false,
        createdAtEpochDay = todayEpochDay,
        updatedAtEpochMillis = now - 7_200_000L
      ).toEntity(),
      com.example.familyos.model.StudyReflectionNote(
        id = "snote_3",
        memberId = "mem_2",
        bookId = "book_deep_work",
        growthGoalId = "goal_mark_system_architecture",
        noteType = com.example.familyos.model.StudyNoteType.ACTION_TAKEAWAY,
        title = "Evening Shutdown Ritual Protocol",
        quoteOrHighlight = "A strict shutdown ritual ensures work thoughts don't leak into family evenings.",
        pageReference = "p. 151",
        reflectionBody = "Writing tomorrow's top 2 priorities in the Study Desk notebook at 5:45 PM lets me be 100% present for dinner and Leo's reading time.",
        actionItem = "Complete 3-step shutdown checklist before leaving the study desk.",
        tags = listOf("Deep Work", "Boundaries", "Presence"),
        isPinned = false,
        isPrivate = false,
        createdAtEpochDay = todayEpochDay - 1L,
        updatedAtEpochMillis = now - 86_400_000L
      ).toEntity()
    )
  }
}
