package com.example.familyos.model

enum class MealType(val displayName: String) {
  BREAKFAST("Breakfast"),
  LUNCH("Lunch"),
  DINNER("Dinner"),
  SNACK("Snack")
}

enum class PrepStatus(val displayName: String) {
  NOT_STARTED("Not Started"),
  PREPARING("Preparing"),
  COOKING("Cooking"),
  READY("Ready"),
  SERVED("Served")
}

enum class StorageLocation(val displayName: String) {
  PANTRY("Pantry"),
  REFRIGERATOR("Refrigerator"),
  FREEZER("Freezer"),
  SPICE_RACK("Spice Rack")
}

enum class InventoryCategory(val displayName: String) {
  PRODUCE("Produce"),
  DAIRY("Dairy"),
  MEAT_SEAFOOD("Meat & Seafood"),
  PANTRY("Pantry Staples"),
  BAKERY("Bakery"),
  FROZEN("Frozen"),
  SPICES_CONDIMENTS("Spices & Condiments"),
  BEVERAGES("Beverages"),
  OTHER("Other")
}

enum class RecipeCategory(val displayName: String) {
  BREAKFAST("Breakfast"),
  LUNCH("Lunch"),
  DINNER("Dinner"),
  DESSERT("Dessert"),
  SNACK("Snack"),
  QUICK_EASY("Quick & Easy")
}

enum class CardThemePreset(
  val displayName: String,
  val primaryBgHex: String,
  val secondaryBgHex: String,
  val bannerBgHex: String,
  val borderHex: String,
  val accentBadgeHex: String,
  val notePaperHex: String
) {
  AUTO_CATEGORY("Auto by Category", "#2B5B5E", "#1F4649", "#2F3B3C", "#8BB2B5", "#0EA5E9", "#E8D8B9"),
  BOTANICAL_TEAL("Botanical Teal", "#2B5B5E", "#1F4649", "#2F3B3C", "#8BB2B5", "#0EA5E9", "#E8D8B9"),
  SAFFRON_SUNRISE("Saffron Sunrise", "#9A5B13", "#6E3F0B", "#4A2C0A", "#FBBF24", "#F59E0B", "#FEF3C7"),
  SAGE_GARDEN("Sage Garden", "#3B6247", "#274430", "#1E3526", "#86EFAC", "#10B981", "#ECFDF5"),
  TERRACOTTA_BISTRO("Terracotta Bistro", "#8C3B2B", "#63271B", "#431A12", "#FDBA74", "#F97316", "#FFEDD5"),
  BERRY_PLUM("Berry Plum", "#6B3054", "#4A1E39", "#38152A", "#F9A8D4", "#EC4899", "#FCE7F3"),
  OCEAN_COBALT("Ocean Cobalt", "#1E4E79", "#143757", "#112A45", "#7DD3FC", "#38BDF8", "#E0F2FE"),
  MIDNIGHT_SLATE("Midnight Slate", "#273444", "#18222F", "#0F172A", "#94A3B8", "#818CF8", "#F1F5F9"),
  ESPRESSO_CREAM("Espresso Cream", "#5C4033", "#3E2A20", "#2C1D16", "#D6BCAB", "#D97706", "#F5EBE6"),
  CUSTOM("Custom Palette", "#2B5B5E", "#1F4649", "#2F3B3C", "#8BB2B5", "#0EA5E9", "#E8D8B9");

  companion object {
    fun presetForCategory(category: RecipeCategory): CardThemePreset = when (category) {
      RecipeCategory.BREAKFAST -> SAFFRON_SUNRISE
      RecipeCategory.LUNCH -> SAGE_GARDEN
      RecipeCategory.DINNER -> BOTANICAL_TEAL
      RecipeCategory.DESSERT -> BERRY_PLUM
      RecipeCategory.SNACK -> TERRACOTTA_BISTRO
      RecipeCategory.QUICK_EASY -> OCEAN_COBALT
    }

    fun presetForMealType(mealType: MealType): CardThemePreset = when (mealType) {
      MealType.BREAKFAST -> SAFFRON_SUNRISE
      MealType.LUNCH -> SAGE_GARDEN
      MealType.DINNER -> BOTANICAL_TEAL
      MealType.SNACK -> TERRACOTTA_BISTRO
    }
  }
}

enum class CardPatternStyle(val displayName: String) {
  BOTANICAL("Botanical Fern"),
  GEOMETRIC("Geometric Grid"),
  POLKA_DOTS("Polka Dots"),
  DIAGONAL_STRIPES("Bistro Stripes"),
  MINIMAL("Minimal Clean")
}

enum class CardBorderStyle(val displayName: String) {
  DOUBLE_CREST("Double Crest"),
  BOLD_SOLID("Bold Frame"),
  STITCHED_DASHED("Stitched Dashed"),
  MINIMAL("Minimal Thin")
}

enum class CardLayoutStyle(val displayName: String) {
  CLASSIC_CIRCULAR("Circular Dish"),
  ROUNDED_FRAME("Square Frame"),
  MODERN_BANNER("Split Banner")
}

enum class CardFontStyle(val displayName: String) {
  SERIF_EDITORIAL("Editorial Serif"),
  CLEAN_SANS("Modern Sans"),
  SCRIPT_BISTRO("Bistro Script")
}

data class ResolvedCardColors(
  val primaryBgHex: String,
  val secondaryBgHex: String,
  val bannerBgHex: String,
  val borderHex: String,
  val accentBadgeHex: String,
  val notePaperHex: String
)

data class MealBoardCardStyle(
  val preset: CardThemePreset = CardThemePreset.AUTO_CATEGORY,
  val primaryBgHex: String = "",
  val secondaryBgHex: String = "",
  val bannerBgHex: String = "",
  val borderHex: String = "",
  val accentBadgeHex: String = "",
  val notePaperHex: String = "",
  val patternStyle: CardPatternStyle = CardPatternStyle.BOTANICAL,
  val borderStyle: CardBorderStyle = CardBorderStyle.DOUBLE_CREST,
  val layoutStyle: CardLayoutStyle = CardLayoutStyle.CLASSIC_CIRCULAR,
  val fontStyle: CardFontStyle = CardFontStyle.SERIF_EDITORIAL,
  val monogram: String = "E&M"
) {
  fun resolveColors(
    category: RecipeCategory = RecipeCategory.DINNER,
    mealType: MealType? = null
  ): ResolvedCardColors {
    val basePreset = when {
      preset != CardThemePreset.AUTO_CATEGORY && preset != CardThemePreset.CUSTOM -> preset
      mealType != null && preset == CardThemePreset.AUTO_CATEGORY -> CardThemePreset.presetForMealType(mealType)
      else -> CardThemePreset.presetForCategory(category)
    }
    return ResolvedCardColors(
      primaryBgHex = primaryBgHex.ifBlank { basePreset.primaryBgHex },
      secondaryBgHex = secondaryBgHex.ifBlank { basePreset.secondaryBgHex },
      bannerBgHex = bannerBgHex.ifBlank { basePreset.bannerBgHex },
      borderHex = borderHex.ifBlank { basePreset.borderHex },
      accentBadgeHex = accentBadgeHex.ifBlank { basePreset.accentBadgeHex },
      notePaperHex = notePaperHex.ifBlank { basePreset.notePaperHex }
    )
  }

  fun serialize(): String {
    return listOf(
      "preset=${preset.name}",
      "pBg=$primaryBgHex",
      "sBg=$secondaryBgHex",
      "bBg=$bannerBgHex",
      "bdr=$borderHex",
      "acc=$accentBadgeHex",
      "note=$notePaperHex",
      "pat=${patternStyle.name}",
      "bst=${borderStyle.name}",
      "lay=${layoutStyle.name}",
      "fnt=${fontStyle.name}",
      "mono=${monogram.replace("|", "").replace("=", "")}"
    ).joinToString("|")
  }

  companion object {
    fun deserialize(raw: String?): MealBoardCardStyle {
      if (raw.isNullOrBlank()) return MealBoardCardStyle()
      val map = mutableMapOf<String, String>()
      raw.split("|").forEach { token ->
        val idx = token.indexOf("=")
        if (idx > 0) {
          map[token.substring(0, idx)] = token.substring(idx + 1)
        }
      }
      return MealBoardCardStyle(
        preset = map["preset"]?.let { runCatching { CardThemePreset.valueOf(it) }.getOrNull() }
          ?: CardThemePreset.AUTO_CATEGORY,
        primaryBgHex = map["pBg"] ?: "",
        secondaryBgHex = map["sBg"] ?: "",
        bannerBgHex = map["bBg"] ?: "",
        borderHex = map["bdr"] ?: "",
        accentBadgeHex = map["acc"] ?: "",
        notePaperHex = map["note"] ?: "",
        patternStyle = map["pat"]?.let { runCatching { CardPatternStyle.valueOf(it) }.getOrNull() }
          ?: CardPatternStyle.BOTANICAL,
        borderStyle = map["bst"]?.let { runCatching { CardBorderStyle.valueOf(it) }.getOrNull() }
          ?: CardBorderStyle.DOUBLE_CREST,
        layoutStyle = map["lay"]?.let { runCatching { CardLayoutStyle.valueOf(it) }.getOrNull() }
          ?: CardLayoutStyle.CLASSIC_CIRCULAR,
        fontStyle = map["fnt"]?.let { runCatching { CardFontStyle.valueOf(it) }.getOrNull() }
          ?: CardFontStyle.SERIF_EDITORIAL,
        monogram = map["mono"]?.takeIf { it.isNotBlank() } ?: "E&M"
      )
    }
  }
}

data class RecipeIngredient(
  val name: String,
  val amount: Double,
  val unit: String,
  val notes: String = ""
)

object RecipePhotoSource {
  const val PDF_CROP = "PDF_CROP"
  const val SAMSUNG_FOOD = "SAMSUNG_FOOD"
  const val WEB_LINK = "WEB_LINK"
  const val AI_GENERATED = "AI_GENERATED"
  const val USER_UPLOAD = "USER_UPLOAD"

  fun displayLabel(source: String): String = when (source.uppercase()) {
    PDF_CROP -> "Cropped from PDF"
    SAMSUNG_FOOD -> "Samsung Food"
    WEB_LINK -> "From Recipe Link"
    AI_GENERATED -> "AI Dish Photo"
    USER_UPLOAD -> "Custom Photo"
    else -> ""
  }
}

data class Recipe(
  val id: String,
  val title: String,
  val description: String,
  val category: RecipeCategory,
  val prepTimeMinutes: Int,
  val cookTimeMinutes: Int,
  val servings: Int,
  val difficulty: String = "Medium",
  val estimatedCostCents: Int = 0,
  val instructions: List<String> = emptyList(),
  val ingredients: List<RecipeIngredient> = emptyList(),
  val calories: Int = 0,
  val proteinGrams: Int = 0,
  val carbsGrams: Int = 0,
  val fatGrams: Int = 0,
  val fiberGrams: Int = 0,
  val sodiumMg: Int = 0,
  val tags: List<String> = emptyList(),
  val isFavorite: Boolean = false,
  val isArchived: Boolean = false,
  val notes: String = "",
  val cardStyle: MealBoardCardStyle = MealBoardCardStyle(),
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = "",
  val photoUri: String = "",
  val photoFileName: String = "",
  val photoSource: String = "",
  val syncedPhotoData: String = ""
)

data class PlannedMeal(
  val id: String,
  val dateString: String, // YYYY-MM-DD
  val mealType: MealType,
  val recipeId: String? = null,
  val customTitle: String = "",
  val servings: Int = 4,
  val assignedMemberId: String? = null,
  val prepStatus: PrepStatus = PrepStatus.NOT_STARTED,
  val servingTime: String = "18:30",
  val notes: String = "",
  val reminderLeadMinutes: Int = 30,
  val reminderEnabled: Boolean = true,
  val syncedToGoogleCalendar: Boolean = false,
  val cardStyleOverride: String = "", // Optional serialized MealBoardCardStyle override for this slot
  val cookedByMemberName: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

data class FamilyMember(
  val id: String,
  val name: String,
  val role: String, // e.g. "Parent", "Teen", "Child"
  val avatarColorHex: String = "#10B981",
  val portionMultiplier: Double = 1.0,
  val allergies: List<String> = emptyList(),
  val dietaryRestrictions: List<String> = emptyList(),
  val dislikes: List<String> = emptyList(),
  val favoriteFoods: List<String> = emptyList(),
  val linkedUid: String = "",
  val avatarPhotoUri: String = ""
)

enum class GroceryRestockReason(val displayName: String, val badgeLabel: String) {
  OUT_OF_STOCK("Ran Out (Out of Stock)", "RAN OUT"),
  LOW_STOCK("Running Low", "LOW STOCK"),
  MEAL_PLAN("Needed for Meal Plan", "MEAL PLAN"),
  MANUAL("Added Manually", "MANUAL")
}

data class InventoryItem(
  val id: String,
  val name: String,
  val category: InventoryCategory,
  val location: StorageLocation,
  val quantity: Double,
  val unit: String,
  val minStockLevel: Double = 1.0,
  val purchaseDate: String = "",
  val expirationDate: String = "", // YYYY-MM-DD
  val priceCents: Int = 0,
  val barcode: String = "",
  val isLeftover: Boolean = false,
  val subLocation: String = "",
  val itemPhotoUri: String = "",
  val locationPhotoUri: String = "",
  val notes: String = "",
  val updatedByMemberName: String = "Household Member",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
) {
  val isOutOfStock: Boolean
    get() = !isLeftover && quantity <= 0.001

  val isRunningLow: Boolean
    get() = !isLeftover && quantity > 0.001 && minStockLevel > 0.0 && quantity <= minStockLevel

  val needsRestock: Boolean
    get() = isOutOfStock || isRunningLow
}

data class InventoryMovement(
  val id: String,
  val itemId: String,
  val itemName: String,
  val changeAmount: Double,
  val unit: String,
  val reason: String, // e.g. "Cooked Dinner", "Restocked", "Expired / Discarded"
  val timestampMillis: Long = System.currentTimeMillis(),
  val performedByMemberName: String = "Household Member"
)

data class GroceryItem(
  val id: String,
  val name: String,
  val category: InventoryCategory,
  val quantity: Double,
  val unit: String,
  val estimatedCostCents: Int = 0,
  val actualCostCents: Int = 0,
  val isPurchased: Boolean = false,
  val isManual: Boolean = false,
  val sourceMealId: String? = null,
  val assignedMemberId: String? = null,
  val assignedMemberName: String = "",
  val addedByMemberName: String = "Household Member",
  val purchasedByMemberName: String = "",
  val restockReason: GroceryRestockReason = GroceryRestockReason.MANUAL,
  val currentStockSnapshot: Double = 0.0,
  val minStockSnapshot: Double = 1.0,
  val storageLocationName: String = "",
  val itemPhotoUri: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

data class FoodWasteRecord(
  val id: String,
  val itemName: String,
  val quantity: Double,
  val unit: String,
  val reason: String, // "Expired", "Leftover Forgotten", "Spoilage", "Overcooked"
  val estimatedLossCents: Int,
  val timestampMillis: Long = System.currentTimeMillis(),
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

data class FoodBudget(
  val weeklyBudgetCents: Int = 17500, // $175.00 default
  val monthlyBudgetCents: Int = 75000, // $750.00 default
  val currencySymbol: String = "$",
  val annualGiftBudgetCents: Int = 120000 // $1,200.00 annual relationship gifts budget
)

enum class ReminderCategory(val displayName: String) {
  MEAL_PREP("Meal Prep & Cooking"),
  EXPIRING_INGREDIENT("Expiring Ingredient"),
  GROCERY_TRIP("Grocery Shopping Trip"),
  CALENDAR_EVENT("Family Calendar Event"),
  CHORE_DUE("Household Chore"),
  HOME_MAINTENANCE("Home Maintenance"),
  WARDROBE_WASH("Wardrobe Laundry"),
  BODY_CARE_ROUTINE("Body Care Ritual"),
  RELATIONSHIP_DATE("Relationships & Milestones"),
  BUDGET_WARNING("Budget Alert"),
  FINANCE_BILL("Finance Bill & Card"),
  FINANCE_FORESIGHT("Finance Foresight"),
  HOME_BANK_APPROVAL("Home Bank Approval"),
  DAILY_BRIEFING("Daily Briefing")
}

data class ReminderSettings(
  val mealRemindersEnabled: Boolean = true,
  val expiryAlertsEnabled: Boolean = true,
  val groceryRemindersEnabled: Boolean = true,
  val breakfastDefaultTime: String = "08:00",
  val lunchDefaultTime: String = "12:30",
  val dinnerDefaultTime: String = "18:30",
  val snackDefaultTime: String = "15:30",
  val defaultMealLeadMinutes: Int = 30,
  val expiryWarningHours: Int = 48,
  val groceryTripDay: String = "Saturday",
  val groceryTripTime: String = "10:00",
  val autoSyncMealsToGoogleCalendar: Boolean = false,
  val calendarEventRemindersEnabled: Boolean = true,
  val calendarEventLeadMinutes: Int = 30,
  val choreRemindersEnabled: Boolean = true,
  val choreDailyDigestTime: String = "19:30",
  val maintenanceRemindersEnabled: Boolean = true,
  val wardrobeWashRemindersEnabled: Boolean = true,
  val bodyCareRemindersEnabled: Boolean = true,
  val bodyCareDefaultMorningTime: String = "07:30",
  val bodyCareDefaultEveningTime: String = "21:15",
  val relationshipRemindersEnabled: Boolean = true,
  val relationshipLeadDays: Int = 7,
  val budgetAlertsEnabled: Boolean = true,
  val budgetAlertThresholdPercent: Int = 80
) {
  fun defaultTimeForMealType(mealType: MealType): String = when (mealType) {
    MealType.BREAKFAST -> breakfastDefaultTime
    MealType.LUNCH -> lunchDefaultTime
    MealType.DINNER -> dinnerDefaultTime
    MealType.SNACK -> snackDefaultTime
  }

  fun defaultTimeForBodyCarePeriod(period: BodyCarePeriod): String = when (period) {
    BodyCarePeriod.MORNING -> bodyCareDefaultMorningTime
    BodyCarePeriod.EVENING -> bodyCareDefaultEveningTime
    BodyCarePeriod.WEEKLY -> BodyCarePeriod.WEEKLY.defaultTime
  }
}

data class ScheduledReminderItem(
  val id: String,
  val category: ReminderCategory,
  val title: String,
  val subtitle: String,
  val triggerTimeLabel: String,
  val triggerEpochMillis: Long,
  val leadMinutes: Int,
  val mealId: String? = null,
  val recipeId: String? = null,
  val inventoryItemId: String? = null,
  val isSyncedToCalendar: Boolean = false,
  val choreId: String? = null,
  val routineId: String? = null,
  val calendarEventId: String? = null,
  val maintenanceTaskId: String? = null,
  val assigneeSummary: String = "",
  val deepLinkUri: String = "",
  val usesExactAlarm: Boolean = true,
  val spaceKey: NotificationSpaceKey = NotificationSpaceKey.KITCHEN
)

enum class ThemeModePreference(val displayName: String) {
  SYSTEM("System Default"),
  LIGHT("Light Mode"),
  DARK("Dark Mode")
}

enum class UiDesignEdition(val displayName: String, val subtitle: String, val badgeLabel: String) {
  PREMIUM_EDITORIAL(
    "Premium Editorial",
    "Rich culinary studio, botanical & gold accents, live 47.6 mm card previews",
    "✨ Premium"
  ),
  MINIMALIST(
    "Minimalist View",
    "Distraction-free Nordic layout, crisp typography & high whitespace",
    "◻ Minimalist"
  );

  val shortBadge: String
    get() = if (this == MINIMALIST) "Minimalist" else "Premium"
}

enum class AppMoodTheme(
  val displayName: String,
  val shortName: String,
  val tagline: String,
  val lightCanvasHex: Long,
  val darkCanvasHex: Long,
  val heroAccentHex: Long,
  val highlightAccentHex: Long
) {
  ROYAL_INDIGO_GLASS(
    displayName = "Royal Indigo Glass",
    shortName = "Indigo Glass",
    tagline = "Frosted cloud periwinkle, cobalt indigo & crisp daylight glass",
    lightCanvasHex = 0xFFEEF1FC,
    darkCanvasHex = 0xFF12172A,
    heroAccentHex = 0xFF4A66F5,
    highlightAccentHex = 0xFF9FB4FF
  ),
  BOTANICAL_SANCTUARY(
    displayName = "Botanical Sanctuary",
    shortName = "Botanical",
    tagline = "Warm sunlit linen, deep forest sage & honey gold",
    lightCanvasHex = 0xFFF6F1E6,
    darkCanvasHex = 0xFF142023,
    heroAccentHex = 0xFF1C3531,
    highlightAccentHex = 0xFFF3C97A
  ),
  COASTAL_TIDE(
    displayName = "Coastal Tide",
    shortName = "Coastal",
    tagline = "Misty seafoam ivory, harbor teal & driftwood sand",
    lightCanvasHex = 0xFFF2F6F7,
    darkCanvasHex = 0xFF142229,
    heroAccentHex = 0xFF1B3A4B,
    highlightAccentHex = 0xFFE4C390
  ),
  WARM_TERRACOTTA(
    displayName = "Warm Terracotta",
    shortName = "Terracotta",
    tagline = "Sunbaked sandstone, baked clay & golden ochre",
    lightCanvasHex = 0xFFFAF3EC,
    darkCanvasHex = 0xFF231A17,
    heroAccentHex = 0xFF8E3B2E,
    highlightAccentHex = 0xFFF1B97A
  ),
  SOFT_LAVENDER(
    displayName = "Soft Lavender",
    shortName = "Lavender",
    tagline = "Morning mist alabaster, muted iris & champagne",
    lightCanvasHex = 0xFFF5F3F9,
    darkCanvasHex = 0xFF1B1825,
    heroAccentHex = 0xFF4B3B6B,
    highlightAccentHex = 0xFFDFC29D
  ),
  ROAST_ESPRESSO(
    displayName = "Roast Espresso",
    shortName = "Espresso",
    tagline = "Creamy oat parchment, dark cacao & caramel brass",
    lightCanvasHex = 0xFFF7F3ED,
    darkCanvasHex = 0xFF1F1815,
    heroAccentHex = 0xFF3A2922,
    highlightAccentHex = 0xFFE6C08A
  )
}

enum class RecipeImportSource(val displayName: String, val badgeLabel: String, val subtitle: String) {
  PDF_DOCUMENT("PDF Recipe (Gemini AI)", "PDF AI", "Detect & extract recipes and steps from PDF files"),
  SAMSUNG_FOOD("Samsung Food", "Samsung Food", "Import via Samsung Food links, Share Sheet, or copied text"),
  QR_CARD("Scan QR Recipe Card", "QR Card", "Scan 47.6 mm board QR cards or web QR codes"),
  YOUTUBE("YouTube Video URL", "YouTube", "Import ingredients & steps from YouTube cooking videos"),
  WEBSITE("Food Recipe Website", "Web URL", "Extract recipes from food blogs & culinary websites"),
  PASTED_TEXT("Paste Recipe Text / Notes", "Text Note", "Convert social captions, notes, or transcripts")
}

enum class MeasurementSystemPreference(
  val displayName: String,
  val subtitle: String,
  val shortLabel: String,
  val helperNote: String
) {
  IMPERIAL(
    displayName = "US Customary",
    subtitle = "cups, tbsp, tsp, oz, lb, fl oz",
    shortLabel = "US",
    helperNote = "Standard US measuring cups, spoons, ounces & pounds"
  ),
  METRIC(
    displayName = "Metric",
    subtitle = "g, kg, ml, L",
    shortLabel = "Metric",
    helperNote = "International grams, kilograms, milliliters & liters"
  ),
  UK_IMPERIAL(
    displayName = "UK Imperial",
    subtitle = "UK fl oz, UK pt, oz, lb",
    shortLabel = "UK",
    helperNote = "British imperial pints, fluid ounces, ounces & pounds"
  ),
  KITCHEN_SPOONS(
    displayName = "Cups & Spoons",
    subtitle = "cups, tbsp, tsp, pinch",
    shortLabel = "Cups/Spoons",
    helperNote = "No kitchen scale needed — converts weights to cups & spoons"
  ),
  BAKERS_GRAMS(
    displayName = "Baker's Grams",
    subtitle = "precise grams (g) for scale",
    shortLabel = "Grams",
    helperNote = "Digital scale mode — converts cups & spoons to grams"
  )
}

enum class SettingsCategoryDomain(val label: String, val subtitle: String) {
  GENERAL("General Settings", "Personal preferences, alerts & local device data"),
  ADMIN("Admin Settings", "Household governance, branding, shared rules & resets")
}

enum class SettingsSubmenuTab(
  val title: String,
  val shortLabel: String,
  val domain: SettingsCategoryDomain
) {
  APPEARANCE_CARDS(
    title = "Account, Appearance & Moods",
    shortLabel = "Appearance",
    domain = SettingsCategoryDomain.GENERAL
  ),
  NOTIFICATIONS_PRINT(
    title = "Alerts, Calendar & Print",
    shortLabel = "Alerts & Print",
    domain = SettingsCategoryDomain.GENERAL
  ),
  PLAY_STORE_READY(
    title = "Local Data, Storage & Privacy",
    shortLabel = "Local Data & Privacy",
    domain = SettingsCategoryDomain.GENERAL
  ),
  ADMIN_GOVERNANCE_BRANDING(
    title = "Household Governance & Branding",
    shortLabel = "Governance & Brand",
    domain = SettingsCategoryDomain.ADMIN
  ),
  UNITS_BUDGET(
    title = "Shared Units, Currency & Budgets",
    shortLabel = "Units & Budgets",
    domain = SettingsCategoryDomain.ADMIN
  ),
  SPACES_RULES(
    title = "Shared Space Rules & Workflows",
    shortLabel = "Spaces & Rules",
    domain = SettingsCategoryDomain.ADMIN
  ),
  DATABASE_BACKUP(
    title = "Household Backup, Maintenance & Reset",
    shortLabel = "Backup & Reset",
    domain = SettingsCategoryDomain.ADMIN
  )
}

enum class SystemCategoryId(
  val displayName: String,
  val shortLabel: String,
  val subtitle: String,
  val governanceSpace: GovernanceSpace? = null
) {
  COMMAND_DASHBOARD(
    displayName = "Household Dashboard",
    shortLabel = "Dashboard",
    subtitle = "Unified command center, daily briefing & household pulse",
    governanceSpace = null
  ),
  KITCHEN(
    displayName = "Kitchen & Meals",
    shortLabel = "Kitchen",
    subtitle = "Meal planner, recipes, shopping list & pantry inventory",
    governanceSpace = GovernanceSpace.KITCHEN
  ),
  CHORES(
    displayName = "Tasks & Chores",
    shortLabel = "Chores",
    subtitle = "Daily chores, points ledger, rotations & rewards",
    governanceSpace = GovernanceSpace.CHORES
  ),
  FINANCE(
    displayName = "Finance & Home Bank",
    shortLabel = "Finance",
    subtitle = "Cash flow, 12-mo forecast, bills, cards & Family Home Bank",
    governanceSpace = GovernanceSpace.FINANCE
  ),
  CALENDAR_NOTES(
    displayName = "Family Calendar & Notes",
    shortLabel = "Calendar",
    subtitle = "Shared schedule, reminders, alerts & household notes",
    governanceSpace = GovernanceSpace.CALENDAR_NOTES
  ),
  CHECKLISTS_ROUTINES(
    displayName = "Checklists & Routines",
    shortLabel = "Checklists & Routines",
    subtitle = "Reusable checklists, morning/evening routines & focus flows",
    governanceSpace = GovernanceSpace.CHECKLISTS_ROUTINES
  ),
  GOALS_PROJECTS(
    displayName = "Goals & Projects",
    shortLabel = "Goals",
    subtitle = "Family goals, project roadmaps, milestones & task boards",
    governanceSpace = GovernanceSpace.GOALS_PROJECTS
  ),
  RELATIONSHIPS(
    displayName = "Relationships & Care",
    shortLabel = "Relationships",
    subtitle = "Family tree, birthdays, check-ins, outreach & gift budgets",
    governanceSpace = GovernanceSpace.RELATIONSHIPS
  ),
  HOME_MAINTENANCE(
    displayName = "Home Maintenance",
    shortLabel = "Maintenance",
    subtitle = "Seasonal home upkeep, systems & service history logs",
    governanceSpace = GovernanceSpace.HOME_MAINTENANCE
  ),
  WARDROBE(
    displayName = "Wardrobe & Outfits",
    shortLabel = "Wardrobe",
    subtitle = "Closet garments, outfit planner, laundry & packing capsules",
    governanceSpace = GovernanceSpace.WARDROBE
  ),
  BODY_CARE(
    displayName = "Body Care & Shelf",
    shortLabel = "Body Care",
    subtitle = "AM/PM skincare rituals, bathroom shelf & refill alerts",
    governanceSpace = GovernanceSpace.BODY_CARE
  ),
  LIBRARY_GROWTH(
    displayName = "Library & Growth",
    shortLabel = "Library",
    subtitle = "Home library books, study areas, focus timer & growth notes",
    governanceSpace = GovernanceSpace.LIBRARY_GROWTH
  ),
  TOOLS_INSIGHTS(
    displayName = "AI, Reports & Tools",
    shortLabel = "Tools & Insights",
    subtitle = "AI Assistant, household reports, wishlists, print & admin",
    governanceSpace = null
  )
}

enum class SystemCategoryPreset(
  val label: String,
  val categories: Set<SystemCategoryId>
) {
  ALL_SYSTEMS(
    label = "All Systems",
    categories = emptySet() // Empty means all permitted categories
  ),
  DAILY_ESSENTIALS(
    label = "Daily Essentials",
    categories = setOf(
      SystemCategoryId.COMMAND_DASHBOARD,
      SystemCategoryId.KITCHEN,
      SystemCategoryId.CHORES,
      SystemCategoryId.CALENDAR_NOTES,
      SystemCategoryId.CHECKLISTS_ROUTINES
    )
  ),
  KITCHEN_AND_HOME(
    label = "Kitchen & Home",
    categories = setOf(
      SystemCategoryId.COMMAND_DASHBOARD,
      SystemCategoryId.KITCHEN,
      SystemCategoryId.CHORES,
      SystemCategoryId.HOME_MAINTENANCE
    )
  ),
  FINANCE_AND_PLANNING(
    label = "Finance & Planning",
    categories = setOf(
      SystemCategoryId.COMMAND_DASHBOARD,
      SystemCategoryId.FINANCE,
      SystemCategoryId.CALENDAR_NOTES,
      SystemCategoryId.GOALS_PROJECTS,
      SystemCategoryId.RELATIONSHIPS
    )
  ),
  CARE_AND_GROWTH(
    label = "Care & Growth",
    categories = setOf(
      SystemCategoryId.WARDROBE,
      SystemCategoryId.BODY_CARE,
      SystemCategoryId.LIBRARY_GROWTH,
      SystemCategoryId.RELATIONSHIPS,
      SystemCategoryId.CHECKLISTS_ROUTINES
    )
  )
}

data class AppSettings(
  val themeMode: ThemeModePreference = ThemeModePreference.SYSTEM,
  val designEdition: UiDesignEdition = UiDesignEdition.PREMIUM_EDITORIAL,
  val moodTheme: AppMoodTheme = AppMoodTheme.ROYAL_INDIGO_GLASS,
  val fontScaleMultiplier: Float = 1.0f, // 0.9f, 1.0f, 1.1f, 1.2f
  val measurementSystem: MeasurementSystemPreference = MeasurementSystemPreference.IMPERIAL,
  val autoConvertUnits: Boolean = true,
  val currencySymbol: String = "$",
  val defaultMinStockLevel: Double = 1.0,
  val defaultCardStyle: MealBoardCardStyle = MealBoardCardStyle(),
  val defaultInventoryPrintGroupedByLocation: Boolean = false,
  val defaultShoppingPrintScope: Int = 0, // 0 = All Needed, 1 = Low & Out Only, 2 = Out of Stock (0) Only
  val includePricesOnPrintedPdfs: Boolean = true,
  val includePhotosOnPrintedPdfs: Boolean = true,
  // Chores rules (synced)
  val defaultChoresRequireApproval: Boolean = false,
  val autoGenerateMealChores: Boolean = true,
  val choreStreakBonusEnabled: Boolean = true,
  // Wardrobe rules & privacy default (synced rules + default privacy)
  val defaultMaxWearsBeforeWash: Int = 2,
  val autoCreateLaundryChoreFromWashQueue: Boolean = true,
  val wardrobeDefaultPrivate: Boolean = false,
  // Body Care rules & privacy default (synced rules + default privacy)
  val bodyCareExpiryWarningDays: Int = 30,
  val autoSuggestBodyCareRefills: Boolean = true,
  val bodyCareDefaultPrivate: Boolean = false,
  val customAccountAvatarUri: String = "",
  // Sidebar navigation preferences (device-local)
  val pinnedSidebarItemIdsCsv: String = "sidebar_dashboard,sidebar_finance,sidebar_calendar,sidebar_shopping",
  val collapsedSidebarGroupsCsv: String = "",
  val sidebarCompactRailMode: Boolean = false,
  val selectedSystemCategoriesCsv: String = "",
  // Desktop & Laptop ergonomics (device-local)
  val desktopCompactDensity: Boolean = false,
  val showKeyboardShortcutHints: Boolean = true
) {
  val pinnedSidebarItemIds: Set<String>
    get() = pinnedSidebarItemIdsCsv
      .split(",")
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .toSet()

  val collapsedSidebarGroups: Set<String>
    get() = collapsedSidebarGroupsCsv
      .split(",")
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .toSet()

  val selectedSystemCategories: Set<SystemCategoryId>
    get() = selectedSystemCategoriesCsv
      .split(",")
      .mapNotNull { raw ->
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) null
        else SystemCategoryId.entries.firstOrNull { it.name == trimmed }
      }
      .toSet()

  val isSidebarCategoryFilterActive: Boolean
    get() {
      val parsed = selectedSystemCategories
      return parsed.isNotEmpty() && parsed.size < SystemCategoryId.entries.size
    }

  fun isCategoryVisibleInSidebar(category: SystemCategoryId): Boolean {
    val parsed = selectedSystemCategories
    return parsed.isEmpty() || category in parsed
  }
}

sealed interface AuthSessionState {
  data class SignedIn(
    val uid: String,
    val email: String,
    val displayName: String,
    val photoUrl: String? = null
  ) : AuthSessionState

  data class LocalAccountSignedIn(
    val accountId: String,
    val username: String,
    val displayName: String,
    val role: String,
    val isAdmin: Boolean,
    val linkedMemberId: String,
    val avatarPhotoUri: String = ""
  ) : AuthSessionState

  data class GuestLocal(
    val rememberGuestOnLaunch: Boolean = false
  ) : AuthSessionState
}

data class SignOutTransitionResult(
  val nextSessionState: AuthSessionState.GuestLocal,
  val shouldClearLocalData: Boolean,
  val showSignInGateAfter: Boolean,
  val persistRememberGuestOnLaunch: Boolean,
  val statusLabel: String
)

object AuthSessionPolicy {
  fun shouldShowSignInGateOnLaunch(
    isSignedIn: Boolean,
    rememberGuestOnLaunch: Boolean,
    guestBypassedThisSession: Boolean
  ): Boolean {
    if (isSignedIn) return false
    if (rememberGuestOnLaunch || guestBypassedThisSession) return false
    return true
  }

  fun resolveSignOutTransition(clearLocalData: Boolean): SignOutTransitionResult {
    return if (clearLocalData) {
      SignOutTransitionResult(
        nextSessionState = AuthSessionState.GuestLocal(rememberGuestOnLaunch = false),
        shouldClearLocalData = true,
        showSignInGateAfter = true,
        persistRememberGuestOnLaunch = false,
        statusLabel = "Signed Out • Local Data Cleared"
      )
    } else {
      SignOutTransitionResult(
        nextSessionState = AuthSessionState.GuestLocal(rememberGuestOnLaunch = true),
        shouldClearLocalData = false,
        showSignInGateAfter = false,
        persistRememberGuestOnLaunch = true,
        statusLabel = "Guest Local Mode (Data Kept)"
      )
    }
  }
}

/**
 * Tracks who created the family/household account and enforces creator-only authorization
 * for sensitive household-wide actions such as "Reset All Data".
 */
data class HouseholdCreatorAuthority(
  val creatorMemberId: String = "mem_1",
  val creatorMemberName: String = "Sarah",
  val creatorGoogleUid: String? = null,
  val creatorGoogleEmail: String? = null,
  val foundingInviteCode: String = "FAM24K",
  val isJoinedExternalHousehold: Boolean = false
) {
  /**
   * Returns true ONLY if the current operator is the person who created the family account:
   * 1. Must not have joined another person's external household invite code (`!isJoinedExternalHousehold`).
   * 2. If a Google creator UID is bound to this household and a Google user is signed in,
   *    the signed-in UID must match `creatorGoogleUid`.
   * 3. The active phone person must be the founding family account creator (`activePersonId == creatorMemberId`
   *    or `"member_sarah"` legacy alias, or matching `creatorMemberName`).
   */
  fun isCurrentUserCreator(
    activePersonId: String,
    activePersonName: String,
    signedInUid: String? = null
  ): Boolean {
    if (isJoinedExternalHousehold) return false
    if (creatorGoogleUid != null && signedInUid != null && signedInUid != creatorGoogleUid) {
      return false
    }
    val matchesId = activePersonId == creatorMemberId ||
      (creatorMemberId == "mem_1" && activePersonId == "member_sarah")
    val matchesName = activePersonName.equals(creatorMemberName, ignoreCase = true)
    return matchesId || matchesName
  }

  fun buildRestrictionReason(
    activePersonId: String,
    activePersonName: String,
    signedInUid: String? = null
  ): String {
    return when {
      isCurrentUserCreator(activePersonId, activePersonName, signedInUid) ->
        "Creator Verified ($creatorMemberName): Authorized to reset all family data."
      isJoinedExternalHousehold ->
        "Creator Only: You joined household via invite code. Only the original family account creator ($creatorMemberName) can reset all data."
      creatorGoogleUid != null && signedInUid != null && signedInUid != creatorGoogleUid ->
        "Creator Only: Signed-in Google account does not match family creator (${creatorGoogleEmail ?: creatorMemberName})."
      else ->
        "Creator Only: Active user is $activePersonName. Only the family account creator ($creatorMemberName) can reset all data."
    }
  }
}

