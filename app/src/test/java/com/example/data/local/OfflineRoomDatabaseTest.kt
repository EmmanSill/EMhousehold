package com.example.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.model.MealType
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.RecipeIngredient
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies local Room SQLite initialization, seeding, and full offline CRUD & indexed queries
 * for recipes and meal plan entries with zero network dependency.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineRoomDatabaseTest {

  private lateinit var database: AppDatabase
  private lateinit var repository: MealPlanningRepository

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    database = AppDatabase.createInMemoryDatabase(context)
    repository = MealPlanningRepository(database)
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun initializeSeedDataIfNeeded_seedsRecipesAndMealPlansIdempotently() = runBlocking {
    repository.initializeSeedDataIfNeeded()
    val firstRecipes = repository.allRecipes.first()
    val firstMeals = repository.allPlannedMeals.first()

    assertTrue("Expected starter recipes seeded locally", firstRecipes.isNotEmpty())
    assertTrue("Expected starter meal plan entries seeded locally", firstMeals.isNotEmpty())
    assertEquals(firstRecipes.size, repository.offlineRecipeCount.first())
    assertEquals(firstMeals.size, repository.offlinePlannedMealCount.first())

    // Calling initializeSeedDataIfNeeded again must not duplicate rows
    repository.initializeSeedDataIfNeeded()
    val secondRecipes = repository.allRecipes.first()
    val secondMeals = repository.allPlannedMeals.first()

    assertEquals(firstRecipes.size, secondRecipes.size)
    assertEquals(firstMeals.size, secondMeals.size)
  }

  @Test
  fun offlineRecipesCrud_searchCategoryFavoriteAndSyncOutboxWorkLocally() = runBlocking {
    val customRecipe = Recipe(
      id = "rec_offline_001",
      title = "Offline Roasted Garlic Pasta",
      description = "Creamy pantry pasta made completely offline.",
      category = RecipeCategory.DINNER,
      prepTimeMinutes = 10,
      cookTimeMinutes = 15,
      servings = 4,
      estimatedCostCents = 1100,
      calories = 480,
      proteinGrams = 18,
      carbsGrams = 62,
      fatGrams = 16,
      ingredients = listOf(
        RecipeIngredient(name = "Spaghetti", amount = 400.0, unit = "g"),
        RecipeIngredient(name = "Garlic Cloves", amount = 6.0, unit = "pcs")
      ),
      instructions = listOf("Boil pasta", "Saute roasted garlic", "Toss together"),
      tags = listOf("pantry", "quick"),
      isFavorite = false
    )

    repository.saveRecipe(customRecipe)

    // Direct lookup by ID
    val fetched = repository.getRecipeById("rec_offline_001")
    assertNotNull(fetched)
    assertEquals("Offline Roasted Garlic Pasta", fetched?.title)
    assertEquals(2, fetched?.ingredients?.size)

    // Indexed category query & offline search query
    val dinnerRecipes = repository.observeRecipesByCategory(RecipeCategory.DINNER).first()
    assertTrue(dinnerRecipes.any { it.id == "rec_offline_001" })

    val searchMatches = repository.searchOfflineRecipes("Garlic").first()
    assertEquals(1, searchMatches.size)
    assertEquals("rec_offline_001", searchMatches.first().id)

    // Toggle favorite and verify favorites query
    repository.toggleFavorite("rec_offline_001")
    val favorites = repository.observeFavoriteRecipes().first()
    assertTrue(favorites.any { it.id == "rec_offline_001" && it.isFavorite })

    // Verify offline mutation recorded in Room sync_queue outbox
    val pendingBeforeDelete = repository.pendingOfflineSyncCount.first()
    assertTrue("Expected offline recipe mutations queued in sync_queue", pendingBeforeDelete >= 2)

    // Delete recipe locally
    repository.deleteRecipe("rec_offline_001")
    assertNull(repository.getRecipeById("rec_offline_001"))
    assertFalse(repository.allRecipes.first().any { it.id == "rec_offline_001" })
  }

  @Test
  fun offlinePlannedMealsCrud_dateRangePrepStatusAndAtomicSwapWorkLocally() = runBlocking {
    val mealA = PlannedMeal(
      id = "meal_offline_a",
      dateString = "2026-11-21",
      mealType = MealType.LUNCH,
      recipeId = "rec_offline_a",
      customTitle = "Avocado Toast Bowl",
      servings = 2,
      prepStatus = PrepStatus.NOT_STARTED
    )
    val mealB = PlannedMeal(
      id = "meal_offline_b",
      dateString = "2026-11-23",
      mealType = MealType.DINNER,
      recipeId = "rec_offline_b",
      customTitle = "Lemon Herb Salmon",
      servings = 4,
      prepStatus = PrepStatus.NOT_STARTED
    )

    repository.savePlannedMeal(mealA)
    repository.savePlannedMeal(mealB)

    // Indexed date & date range queries
    val nov21Meals = repository.observeMealsForDate("2026-11-21").first()
    assertEquals(1, nov21Meals.size)
    assertEquals("meal_offline_a", nov21Meals.first().id)

    val rangeMeals = repository.observeMealsForDateRange("2026-11-20", "2026-11-24").first()
    assertEquals(2, rangeMeals.size)

    // Prep status update
    repository.updateMealPrepStatus("meal_offline_a", PrepStatus.PREPARING)
    val updatedA = repository.getPlannedMealById("meal_offline_a")
    assertEquals(PrepStatus.PREPARING, updatedA?.prepStatus)

    // Atomic swap across dates & meal types
    repository.swapPlannedMeals(updatedA!!, mealB)
    val swappedA = repository.getPlannedMealById("meal_offline_a")
    val swappedB = repository.getPlannedMealById("meal_offline_b")

    assertEquals("2026-11-23", swappedA?.dateString)
    assertEquals(MealType.DINNER, swappedA?.mealType)
    assertEquals("2026-11-21", swappedB?.dateString)
    assertEquals(MealType.LUNCH, swappedB?.mealType)

    // Delete locally
    repository.deletePlannedMeal("meal_offline_a")
    assertNull(repository.getPlannedMealById("meal_offline_a"))
    assertEquals(1, repository.offlinePlannedMealCount.first())
  }

  @Test
  fun replaceSampleMembersWithRealRoster_replacesSampleProfilesAndRewritesAttributions() = runBlocking {
    repository.initializeSeedDataIfNeeded()
    val seededMembers = repository.getCurrentMembersSnapshot()
    assertTrue("Expected seeded starter roster to be detected as sample-only", repository.isOnlySampleMembers(seededMembers))

    val recipesBefore = repository.allRecipes.first().size
    val mealsBefore = repository.allPlannedMeals.first().size

    val primaryUser = com.example.familyos.model.FamilyMember(
      id = "uid_real_user_123",
      name = "Jordan Rivera",
      role = "Parent",
      avatarColorHex = "#0EA5E9",
      allergies = emptyList(),
      dietaryRestrictions = emptyList(),
      dislikes = emptyList()
    )
    val partner = com.example.familyos.model.FamilyMember(
      id = "mem_partner_1",
      name = "Taylor Rivera",
      role = "Partner",
      avatarColorHex = "#10B981",
      allergies = listOf("Peanuts"),
      dietaryRestrictions = emptyList(),
      dislikes = emptyList()
    )

    repository.replaceSampleMembersWithRealRoster(
      primaryMember = primaryUser,
      additionalMembers = listOf(partner)
    )

    val updatedMembers = repository.getCurrentMembersSnapshot()
    assertFalse("Real roster should no longer be flagged as sample-only", repository.isOnlySampleMembers(updatedMembers))
    assertEquals(listOf("Jordan Rivera", "Taylor Rivera"), updatedMembers.map { it.name })
    assertFalse(updatedMembers.any { it.name in setOf("Sarah", "Mark", "Chloe", "Leo") })

    // Recipes and planned meals remain preserved, while sample attributions are rewritten to the signed-in user
    assertEquals(recipesBefore, repository.allRecipes.first().size)
    assertEquals(mealsBefore, repository.allPlannedMeals.first().size)
    val updatedMeals = repository.allPlannedMeals.first()
    assertTrue(updatedMeals.none { it.cookedByMemberName in setOf("Sarah", "Mark", "Chloe", "Leo") })
    assertTrue(updatedMeals.none { it.assignedMemberId in setOf("mem_1", "mem_2", "mem_3", "mem_4") })

    val updatedInventory = repository.allInventory.first()
    assertTrue(updatedInventory.none { it.updatedByMemberName in setOf("Sarah", "Mark", "Chloe", "Leo") })

    val updatedGroceries = repository.allGroceryItems.first()
    assertTrue(updatedGroceries.none { it.addedByMemberName in setOf("Sarah", "Mark", "Chloe", "Leo") })
    assertTrue(updatedGroceries.none { it.assignedMemberName in setOf("Sarah", "Mark", "Chloe", "Leo") })
  }

  @Test
  fun settingsStorageManager_and_backupRestorePersistAllPreferencesAndData() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val storage = com.example.familyos.data.local.SettingsStorageManager(context)

    val customApp = com.example.familyos.model.AppSettings(
      themeMode = com.example.familyos.model.ThemeModePreference.DARK,
      designEdition = com.example.familyos.model.UiDesignEdition.MINIMALIST,
      fontScaleMultiplier = 1.2f,
      measurementSystem = com.example.familyos.model.MeasurementSystemPreference.BAKERS_GRAMS,
      currencySymbol = "£",
      defaultMinStockLevel = 3.0
    )
    val customReminders = com.example.familyos.model.ReminderSettings(
      mealRemindersEnabled = true,
      expiryAlertsEnabled = false,
      groceryRemindersEnabled = true,
      defaultMealLeadMinutes = 60,
      expiryWarningHours = 72,
      groceryTripDay = "Friday",
      groceryTripTime = "17:30",
      autoSyncMealsToGoogleCalendar = true
    )
    val customBudget = com.example.familyos.model.FoodBudget(
      weeklyBudgetCents = 19500,
      monthlyBudgetCents = 78000,
      currencySymbol = "£"
    )

    storage.saveAllSettings(customApp, customReminders, customBudget)
    storage.saveLastBackupTimestamp(1763500000000L)

    val loaded = storage.getCurrentBundle()
    assertEquals(com.example.familyos.model.ThemeModePreference.DARK, loaded.appSettings.themeMode)
    assertEquals(com.example.familyos.model.UiDesignEdition.MINIMALIST, loaded.appSettings.designEdition)
    assertEquals(1.2f, loaded.appSettings.fontScaleMultiplier, 0.01f)
    assertEquals(com.example.familyos.model.MeasurementSystemPreference.BAKERS_GRAMS, loaded.appSettings.measurementSystem)
    assertEquals("£", loaded.appSettings.currencySymbol)
    assertEquals(false, loaded.reminderSettings.expiryAlertsEnabled)
    assertEquals(60, loaded.reminderSettings.defaultMealLeadMinutes)
    assertEquals("Friday", loaded.reminderSettings.groceryTripDay)
    assertEquals(19500, loaded.foodBudget.weeklyBudgetCents)
    assertEquals(1763500000000L, loaded.lastBackupTimestampMillis)

    // Restore a clean backup snapshot via repository
    val snapshot = com.example.familyos.data.local.HouseholdBackupSnapshot(
      householdName = "Backup Test House",
      appSettings = customApp,
      reminderSettings = customReminders,
      foodBudget = customBudget,
      recipes = listOf(
        Recipe(
          id = "rec_snap_1",
          title = "Snapshot Lentil Soup",
          description = "Restored from JSON",
          category = RecipeCategory.DINNER,
          prepTimeMinutes = 10,
          cookTimeMinutes = 25,
          servings = 4
        )
      ),
      plannedMeals = listOf(
        PlannedMeal(
          id = "meal_snap_1",
          dateString = "2026-11-24",
          mealType = MealType.DINNER,
          recipeId = "rec_snap_1",
          customTitle = "Snapshot Lentil Soup",
          servings = 4
        )
      )
    )
    repository.restoreFromBackupSnapshot(snapshot)
    assertEquals(1, repository.allRecipes.first().size)
    assertEquals("Snapshot Lentil Soup", repository.allRecipes.first().first().title)
    assertEquals(1, repository.allPlannedMeals.first().size)

    // Verify widget snapshot loader returns non-empty Peaceful Sanctuary metadata cleanly
    val widgetData = com.example.familyos.widget.FamilyKitchenWidgetProvider.loadWidgetSnapshot(context)
    assertTrue(widgetData.householdName.isNotBlank())
    assertTrue(widgetData.dateSubtitle.contains("Today's Table"))
  }

  @Test
  fun cloudSnapshotReconciliation_appliesUpsertsAndDeletionsWithoutSyncQueueEcho() = runBlocking {
    val cloudRecipe1 = Recipe(
      id = "rec_sync_1",
      title = "Cloud Lemon Pasta",
      description = "Synced from Device A",
      category = RecipeCategory.DINNER,
      prepTimeMinutes = 8,
      cookTimeMinutes = 12,
      servings = 4
    )
    val cloudRecipe2 = Recipe(
      id = "rec_sync_2",
      title = "Cloud Berry Parfait",
      description = "Synced from Device A",
      category = RecipeCategory.BREAKFAST,
      prepTimeMinutes = 5,
      cookTimeMinutes = 0,
      servings = 2
    )

    // Initial cloud snapshot hydrates local Room and returns true
    assertTrue(repository.applyCloudRecipesSnapshot(listOf(cloudRecipe1, cloudRecipe2)))
    assertEquals(2, repository.getCurrentRecipesSnapshot().size)
    // Must NOT echo into local sync_queue outbox
    assertEquals(0, repository.pendingOfflineSyncCount.first())

    // Identical snapshot is a no-op and returns false
    assertFalse(repository.applyCloudRecipesSnapshot(listOf(cloudRecipe1, cloudRecipe2)))

    // Remote deletion on Device A removes rec_sync_2 from Device B
    assertTrue(repository.applyCloudRecipesSnapshot(listOf(cloudRecipe1.copy(title = "Cloud Lemon Pasta v2"))))
    val afterDelete = repository.getCurrentRecipesSnapshot()
    assertEquals(1, afterDelete.size)
    assertEquals("Cloud Lemon Pasta v2", afterDelete.first().title)
    assertEquals(0, repository.pendingOfflineSyncCount.first())

    // Empty grocery snapshot after remote checkout clears local grocery items cleanly
    val grocery = com.example.familyos.model.GroceryItem(
      id = "gro_sync_1",
      name = "Avocados",
      category = com.example.familyos.model.InventoryCategory.PRODUCE,
      quantity = 3.0,
      unit = "pcs"
    )
    assertTrue(repository.applyCloudGroceriesSnapshot(listOf(grocery)))
    assertEquals(1, repository.getCurrentGroceriesSnapshot().size)
    assertTrue(repository.applyCloudGroceriesSnapshot(emptyList()))
    assertEquals(0, repository.getCurrentGroceriesSnapshot().size)
    assertEquals(0, repository.pendingOfflineSyncCount.first())
  }
}
