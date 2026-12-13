package com.example.familyos.domain

import android.util.Log
import com.example.familyos.model.AiWishlistSuggestion
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.ChoreSupplyItem
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.ProductExpiryState
import com.example.familyos.model.Recipe
import com.example.familyos.model.SpaceWorkspace
import com.example.familyos.model.StockLevel
import com.example.familyos.model.WardrobeCapsule
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WishlistGoalPillar
import com.example.familyos.model.WishlistItem
import com.example.familyos.model.WishlistPriority
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SpaceAuditContext(
  val space: SpaceWorkspace,
  val householdName: String,
  val activeMemberName: String,
  val currencySymbol: String,
  val familyMembers: List<FamilyMember> = emptyList(),
  // Kitchen data
  val inventory: List<InventoryItem> = emptyList(),
  val recipes: List<Recipe> = emptyList(),
  val plannedMeals: List<PlannedMeal> = emptyList(),
  val groceryItems: List<GroceryItem> = emptyList(),
  // Chores data
  val chores: List<HouseholdChore> = emptyList(),
  val choreSupplies: List<ChoreSupplyItem> = emptyList(),
  // Wardrobe data
  val wardrobeItems: List<WardrobeItem> = emptyList(),
  val outfitPlans: List<OutfitPlan> = emptyList(),
  val wardrobeCapsules: List<WardrobeCapsule> = emptyList(),
  // Body care data
  val bodyCareRoutines: List<BodyCareRoutine> = emptyList(),
  val bodyCareProducts: List<BodyCareProduct> = emptyList(),
  // Library & Growth data
  val libraryBooks: List<com.example.familyos.model.LibraryBook> = emptyList(),
  val studyAreas: List<com.example.familyos.model.StudyArea> = emptyList(),
  val growthGoals: List<com.example.familyos.model.PersonalGrowthGoal> = emptyList(),
  // Existing wishlist items (to avoid duplicates)
  val existingWishlistItems: List<WishlistItem> = emptyList()
)

data class AiWishlistAuditResult(
  val auditHeadline: String,
  val suggestions: List<AiWishlistSuggestion>
)

/**
 * Accurate AI Suggestive Wishlist engine powered by Firebase AI Logic (`gemini-4-hydrogen`
 * with automatic `gemini-3.5-flash-lite` failover) and strict JSON schema output (`Schema.obj`).
 * Audits each space's live data across Beauty, Organization, Efficiency, and Effectiveness with grounded reasons.
 */
object AiWishlistEngine {
  private const val TAG = "AiWishlistEngine"
  private const val PRIMARY_MODEL = "gemini-4-hydrogen"
  private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
  private const val PRIMARY_TIMEOUT_MILLIS = 25_000L
  private const val FALLBACK_TIMEOUT_MILLIS = 35_000L

  private val suggestionItemSchema = Schema.obj(
    properties = mapOf(
      "title" to Schema.string(
        description = "Specific, real-world purchasable item name (3-8 words), e.g. 'Stackable Glass Spice Jars with Bamboo Lids'"
      ),
      "categoryTag" to Schema.string(
        description = "Short sub-category inside the space, e.g. 'Pantry Organization', 'Prep Tool', 'Closet Care', 'Skincare Step'"
      ),
      "goalPillars" to Schema.array(
        items = Schema.enumeration(
          values = listOf("BEAUTY", "ORGANIZATION", "EFFICIENCY", "EFFECTIVENESS"),
          description = "Optimization pillar"
        ),
        description = "1 to 3 pillars this item improves"
      ),
      "priority" to Schema.enumeration(
        values = listOf("ESSENTIAL", "HIGH_IMPACT", "NICE_TO_HAVE"),
        description = "How urgently this closes a real gap in the audited space"
      ),
      "estimatedCostUsd" to Schema.double(
        description = "Realistic estimated retail price in whole currency units (e.g. 24.0)"
      ),
      "rationale" to Schema.string(
        description = "Concrete 1-2 sentence explanation referencing actual items, zones, routines, or gaps from the live audit snapshot"
      ),
      "evidenceTag" to Schema.string(
        description = "Short 3-7 word audit trigger tag, e.g. 'Low pantry storage visibility' or 'Missing SPF step in AM routine'"
      )
    )
  )

  private val wishlistResponseSchema = Schema.obj(
    properties = mapOf(
      "auditHeadline" to Schema.string(
        description = "One crisp 8-14 word summary of the top opportunities found in this space's live data"
      ),
      "suggestions" to Schema.array(
        items = suggestionItemSchema,
        description = "5 to 6 accurate, non-duplicative wishlist recommendations tailored to the space"
      )
    )
  )

  private fun createWishlistModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = wishlistResponseSchema
        temperature = 0.45f
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
      }
    )

  private val wishlistModel by lazy {
    createWishlistModel(PRIMARY_MODEL, ThinkingLevel.LOW)
  }

  private val wishlistFallbackModel by lazy {
    createWishlistModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
  }

  private val transientHttpStatusRegex = Regex("\\b(?:429|503|504)\\b")
  private val nonTransientHttpStatusRegex = Regex("\\b(?:400|401|403)\\b")
  private val transientServerPhrases = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
  )

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase(Locale.US)
      if ("app check" in message || nonTransientHttpStatusRegex.containsMatchIn(message)) return false
      return transientHttpStatusRegex.containsMatchIn(message) ||
        transientServerPhrases.any { it in message }
    }
    return false
  }

  private suspend fun streamWishlistJson(prompt: String): String {
    suspend fun collectStream(model: GenerativeModel): String {
      val buffer = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        chunk.text?.let { buffer.append(it) }
      }
      return buffer.toString().trim()
    }

    try {
      return withTimeout(PRIMARY_TIMEOUT_MILLIS) { collectStream(wishlistModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary wishlist model timed out; falling back to $FALLBACK_MODEL", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) throw e
      Log.w(TAG, "Primary wishlist model hit transient error; falling back to $FALLBACK_MODEL", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MILLIS) { collectStream(wishlistFallbackModel) }
  }

  /**
   * Builds a user-friendly loading progress message describing the live records being audited.
   */
  fun buildAuditProgressMessage(context: SpaceAuditContext): String = when (context.space) {
    SpaceWorkspace.KITCHEN ->
      "Auditing ${context.inventory.size} pantry items, ${context.recipes.size} recipes, and ${context.plannedMeals.size} planned meals..."
    SpaceWorkspace.CHORES -> {
      val activeCount = context.chores.count { !it.isDeleted }
      "Auditing $activeCount active chores and ${context.choreSupplies.size} cleaning supplies across home zones..."
    }
    SpaceWorkspace.WARDROBE ->
      "Auditing ${context.wardrobeItems.size} garments, ${context.outfitPlans.size} outfits, and ${context.wardrobeCapsules.size} capsules..."
    SpaceWorkspace.BODY_CARE ->
      "Auditing ${context.bodyCareRoutines.size} routines and ${context.bodyCareProducts.size} shelf products..."
    SpaceWorkspace.LIBRARY_GROWTH ->
      "Auditing ${context.libraryBooks.size} library books, ${context.studyAreas.size} study areas, and ${context.growthGoals.size} growth goals..."
    SpaceWorkspace.FINANCE ->
      "Auditing household budget tools, savings goals, and financial organization needs..."
  }

  /**
   * Pure JVM snapshot builder summarizing live space records cleanly so Gemini reasons over
   * real household facts rather than generic assumptions.
   */
  fun buildSpaceAuditSnapshot(
    context: SpaceAuditContext,
    todayDateString: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
  ): String {
    val sb = StringBuilder()
    sb.appendLine("Household: ${context.householdName.ifBlank { "Family Sanctuary" }} (${context.familyMembers.size.coerceAtLeast(1)} members)")
    sb.appendLine("Active Member: ${context.activeMemberName.ifBlank { "Household Member" }}")
    sb.appendLine("Space Being Audited: ${context.space.title}")

    val existingTitles = context.existingWishlistItems
      .filter { it.space == context.space }
      .map { it.title.trim() }
      .filter { it.isNotBlank() }
      .distinct()
    if (existingTitles.isNotEmpty()) {
      sb.appendLine("Already On Wishlist (DO NOT REPEAT): ${existingTitles.take(30).joinToString("; ")}")
    }

    when (context.space) {
      SpaceWorkspace.KITCHEN -> {
        val byLocation = context.inventory.groupingBy { it.location.displayName }.eachCount()
        val lowStock = context.inventory.filter { it.needsRestock }.map { it.name }.take(12)
        val leftoversCount = context.inventory.count { it.isLeftover }
        val allergies = context.familyMembers.flatMap { it.allergies }.distinct().take(10)
        val dietary = context.familyMembers.flatMap { it.dietaryRestrictions }.distinct().take(10)
        val recipeCats = context.recipes.groupingBy { it.category.displayName }.eachCount()
        val avgCookTime = context.recipes.map { it.prepTimeMinutes + it.cookTimeMinutes }
          .takeIf { it.isNotEmpty() }?.average()?.toInt() ?: 0
        val unpurchasedGroceries = context.groceryItems.count { !it.isPurchased }

        sb.appendLine("Kitchen Inventory Total: ${context.inventory.size} items")
        sb.appendLine("Storage Zone Breakdown: ${if (byLocation.isEmpty()) "None logged yet" else byLocation.entries.joinToString { "${it.key}=${it.value}" }}")
        sb.appendLine("Sample Inventory: ${context.inventory.take(18).joinToString { "${it.name} (${it.location.displayName})" }.ifBlank { "Empty" }}")
        sb.appendLine("Low/Out Stock Items: ${lowStock.joinToString().ifBlank { "None" }}")
        sb.appendLine("Leftover Containers Active: $leftoversCount")
        sb.appendLine("Cookbook Recipes: ${context.recipes.size} (avg total time ${avgCookTime}m; categories: ${recipeCats.entries.joinToString { "${it.key}=${it.value}" }.ifBlank { "None" }})")
        sb.appendLine("Sample Recipes: ${context.recipes.take(12).joinToString { it.title }.ifBlank { "None" }}")
        sb.appendLine("Planned Meals Scheduled: ${context.plannedMeals.size} | Pending Grocery Items: $unpurchasedGroceries")
        if (allergies.isNotEmpty()) sb.appendLine("Family Allergies (respect strictly): ${allergies.joinToString()}")
        if (dietary.isNotEmpty()) sb.appendLine("Dietary Preferences: ${dietary.joinToString()}")
      }

      SpaceWorkspace.CHORES -> {
        val activeChores = context.chores.filter { !it.isDeleted }
        val byZone = activeChores.groupingBy { it.zone.displayName }.eachCount()
        val pendingCount = activeChores.count { it.status == ChoreStatus.PENDING }
        val multiAssigneeCount = activeChores.count { it.effectiveAssignedMemberIds.size > 1 }
        val avgDuration = activeChores.map { it.estimatedDurationMinutes }.takeIf { it.isNotEmpty() }?.average()?.toInt() ?: 0
        val lowSupplies = context.choreSupplies.filter {
          it.stockLevel == StockLevel.LOW || it.stockLevel == StockLevel.EMPTY
        }
        val supplyCats = context.choreSupplies.groupingBy { it.category.displayName }.eachCount()

        sb.appendLine("Active Chores: ${activeChores.size} (Pending: $pendingCount, Shared Multi-Member: $multiAssigneeCount, Avg Duration: ${avgDuration}m)")
        sb.appendLine("Chore Zones Covered: ${byZone.entries.joinToString { "${it.key}=${it.value}" }.ifBlank { "None yet" }}")
        sb.appendLine("Sample Active Chores: ${activeChores.take(16).joinToString { "${it.title} [${it.zone.displayName}, ${it.recurrence.displayName}]" }.ifBlank { "None" }}")
        sb.appendLine("Cleaning Supplies Logged: ${context.choreSupplies.size} (Categories: ${supplyCats.entries.joinToString { "${it.key}=${it.value}" }.ifBlank { "None" }})")
        sb.appendLine("Low/Empty Supplies: ${lowSupplies.joinToString { "${it.name} (${it.stockLevel.displayName})" }.ifBlank { "None" }}")
        sb.appendLine("Supply Storage Locations: ${context.choreSupplies.map { it.storageLocation }.filter { it.isNotBlank() }.distinct().joinToString().ifBlank { "Unspecified" }}")
      }

      SpaceWorkspace.WARDROBE -> {
        val byCategory = context.wardrobeItems.groupingBy { it.category.displayName }.eachCount()
        val bySeason = context.wardrobeItems.groupingBy { it.season.displayName }.eachCount()
        val colors = context.wardrobeItems.map { it.color.trim() }.filter { it.isNotBlank() }
          .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(10)
        val inWash = context.wardrobeItems.count { it.status == GarmentStatus.IN_WASH }
        val needsRepair = context.wardrobeItems.count { it.status == GarmentStatus.NEEDS_REPAIR }
        val fabrics = context.wardrobeItems.map { it.fabricCareNotes.trim() }.filter { it.isNotBlank() }.distinct().take(8)

        sb.appendLine("Wardrobe Garments Total: ${context.wardrobeItems.size} (In Wash: $inWash, Needs Repair: $needsRepair)")
        sb.appendLine("Categories: ${byCategory.entries.joinToString { "${it.key}=${it.value}" }.ifBlank { "Empty closet" }}")
        sb.appendLine("Seasons: ${bySeason.entries.joinToString { "${it.key}=${it.value}" }.ifBlank { "Unspecified" }}")
        sb.appendLine("Dominant Colors: ${colors.joinToString { "${it.key}(${it.value})" }.ifBlank { "Unspecified" }}")
        sb.appendLine("Sample Pieces: ${context.wardrobeItems.take(18).joinToString { "${it.name} (${it.category.displayName}, ${it.color.ifBlank { "neutral" }})" }.ifBlank { "None" }}")
        sb.appendLine("Planned Outfits: ${context.outfitPlans.size} | Capsules/Trips: ${context.wardrobeCapsules.size} (${context.wardrobeCapsules.take(5).joinToString { it.title }.ifBlank { "None" }})")
        if (fabrics.isNotEmpty()) sb.appendLine("Fabric Care Notes Present: ${fabrics.joinToString("; ")}")
      }

      SpaceWorkspace.BODY_CARE -> {
        val routinesByPeriod = context.bodyCareRoutines.groupingBy { it.period.displayName }.eachCount()
        val routinesByCategory = context.bodyCareRoutines.groupingBy { it.category.displayName }.eachCount()
        val productsByCategory = context.bodyCareProducts.groupingBy { it.category.displayName }.eachCount()
        val lowProducts = context.bodyCareProducts.filter {
          it.stockLevel == StockLevel.LOW || it.stockLevel == StockLevel.EMPTY
        }
        val expiringProducts = context.bodyCareProducts.filter {
          WardrobeBodyCareEngine.assessProductExpiry(it, todayDateString, 30).state != ProductExpiryState.FRESH
        }
        val activeIngredients = context.bodyCareProducts.map { it.activeIngredients.trim() }
          .filter { it.isNotBlank() }.distinct().take(10)

        sb.appendLine("Body Care Routines: ${context.bodyCareRoutines.size} (Periods: ${routinesByPeriod.entries.joinToString { "${it.key}=${it.value}" }.ifBlank { "None" }})")
        sb.appendLine("Routine Categories: ${routinesByCategory.entries.joinToString { "${it.key}=${it.value}" }.ifBlank { "None" }}")
        sb.appendLine("Sample Routines & Steps: ${context.bodyCareRoutines.take(10).joinToString { "${it.title} [${it.period.displayName}: ${it.steps.take(4).joinToString(" -> ")}]" }.ifBlank { "None" }}")
        sb.appendLine("Bathroom Shelf Products: ${context.bodyCareProducts.size} (Categories: ${productsByCategory.entries.joinToString { "${it.key}=${it.value}" }.ifBlank { "None" }})")
        sb.appendLine("Sample Products: ${context.bodyCareProducts.take(16).joinToString { "${it.name} (${it.category.displayName}, ${it.stockLevel.displayName})" }.ifBlank { "None" }}")
        sb.appendLine("Low/Empty Products: ${lowProducts.joinToString { it.name }.ifBlank { "None" }}")
        sb.appendLine("Expiring/Expired PAO Products: ${expiringProducts.joinToString { it.name }.ifBlank { "None" }}")
        if (activeIngredients.isNotEmpty()) sb.appendLine("Active Ingredients on Shelf: ${activeIngredients.joinToString("; ")}")
      }

      SpaceWorkspace.LIBRARY_GROWTH -> {
        val byCategory = context.libraryBooks.groupingBy { it.category.displayName }.eachCount()
        val studyZones = context.studyAreas.joinToString { "${it.name} (${it.environmentType.displayName}, ${it.lightingProfile})" }
        val activeGoals = context.growthGoals.joinToString { "${it.title} [${it.pillar.displayName}]" }
        sb.appendLine("Home Library Books: ${context.libraryBooks.size} (Categories: ${byCategory.entries.joinToString { "${it.key}=${it.value}" }.ifBlank { "Empty shelf" }})")
        sb.appendLine("Study Areas & Desks: ${studyZones.ifBlank { "None configured" }}")
        sb.appendLine("Personal Growth Goals: ${activeGoals.ifBlank { "None active" }}")
      }

      SpaceWorkspace.FINANCE -> {
        sb.appendLine("Space Focus: Family Finance, Cash Flow Organization, Kid Allowance Jars & Document Continuity")
      }
    }

    return sb.toString().trim()
  }

  private data class RawWishlistResponse(
    val auditHeadline: String? = null,
    val suggestions: List<RawWishlistSuggestion>? = null
  )

  private data class RawWishlistSuggestion(
    val title: String? = null,
    val categoryTag: String? = null,
    val goalPillars: List<String>? = null,
    val priority: String? = null,
    val estimatedCostUsd: Double? = null,
    val rationale: String? = null,
    val evidenceTag: String? = null
  )

  private val moshi: Moshi by lazy {
    Moshi.Builder()
      .addLast(KotlinJsonAdapterFactory())
      .build()
  }

  private val responseAdapter by lazy {
    moshi.adapter(RawWishlistResponse::class.java)
  }

  /**
   * Pure JVM parser converting Gemini's structured JSON response into [AiWishlistAuditResult]
   * and filtering out any items whose titles already exist on the space's wishlist.
   */
  fun parseSuggestionsJson(
    rawJson: String,
    space: SpaceWorkspace,
    existingWishlistTitles: List<String> = emptyList()
  ): AiWishlistAuditResult {
    val cleaned = rawJson.trim()
      .removePrefix("```json")
      .removePrefix("```")
      .removeSuffix("```")
      .trim()
    val decoded = responseAdapter.fromJson(cleaned)
    val headline = decoded?.auditHeadline?.trim().orEmpty()
      .ifBlank { "Tailored upgrades for your ${space.title}" }
    val parsed = mutableListOf<AiWishlistSuggestion>()
    for (rawItem in decoded?.suggestions.orEmpty()) {
      val title = rawItem.title?.trim().orEmpty()
      if (title.isBlank()) continue
      val categoryTag = rawItem.categoryTag?.trim().orEmpty()
        .ifBlank { "Smart Upgrade" }
      val pillars = rawItem.goalPillars.orEmpty()
        .mapNotNull { WishlistGoalPillar.fromWireValue(it) }
        .distinct()
        .ifEmpty { listOf(WishlistGoalPillar.EFFECTIVENESS) }
      val priority = WishlistPriority.fromWireValue(rawItem.priority ?: "HIGH_IMPACT")
      val priceDouble = rawItem.estimatedCostUsd?.takeIf { !it.isNaN() && it >= 0.0 } ?: 0.0
      val costCents = kotlin.math.round(priceDouble * 100.0).toInt().coerceIn(0, 1_000_000)
      val rationale = rawItem.rationale?.trim().orEmpty()
      val evidenceTag = rawItem.evidenceTag?.trim().orEmpty()

      parsed.add(
        AiWishlistSuggestion(
          space = space,
          title = title.take(140),
          categoryTag = categoryTag.take(60),
          goalPillars = pillars,
          priority = priority,
          estimatedCostCents = costCents,
          rationale = rationale.take(600),
          evidenceTag = evidenceTag.take(120)
        )
      )
    }

    val deduped = filterDuplicateSuggestions(parsed, existingWishlistTitles)
    return AiWishlistAuditResult(
      auditHeadline = headline.take(160),
      suggestions = deduped
    )
  }

  /**
   * Filters out suggestions that duplicate existing saved wishlist titles or repeat each other.
   */
  fun filterDuplicateSuggestions(
    suggestions: List<AiWishlistSuggestion>,
    existingWishlistTitles: List<String>
  ): List<AiWishlistSuggestion> {
    val normalizedExisting = existingWishlistTitles.map { normalizeTitleKey(it) }.toMutableSet()
    val result = mutableListOf<AiWishlistSuggestion>()
    for (suggestion in suggestions) {
      val key = normalizeTitleKey(suggestion.title)
      if (key.isBlank() || key in normalizedExisting) continue
      normalizedExisting.add(key)
      result.add(suggestion)
    }
    return result
  }

  private fun normalizeTitleKey(title: String): String =
    title.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")

  /**
   * Calls Firebase AI Logic (`gemini-3.8-flash`) with a 60-second timeout to audit live
   * household space data and generate accurate, grounded wishlist recommendations across
   * Beauty, Organization, Efficiency, and Effectiveness.
   */
  suspend fun generateSpaceWishlistAudit(
    context: SpaceAuditContext,
    focusPillars: Set<WishlistGoalPillar> = WishlistGoalPillar.entries.toSet(),
    customFocus: String = ""
  ): Result<AiWishlistAuditResult> = withContext(Dispatchers.IO) {
    try {
      val effectivePillars = focusPillars.ifEmpty { WishlistGoalPillar.entries.toSet() }
      val snapshot = buildSpaceAuditSnapshot(context)
      val pillarsGuidance = effectivePillars.joinToString("\n") {
        "- ${it.name} (${it.displayName}): ${it.auditFocus}"
      }
      val customPromptLine = customFocus.trim().take(200).takeIf { it.isNotBlank() }?.let {
        "\nUser's Specific Request/Focus: \"$it\" — make sure at least half of your suggestions directly address this request while staying grounded in the space audit."
      }.orEmpty()

      val spaceGuidance = when (context.space) {
        SpaceWorkspace.KITCHEN ->
          "Recommend practical kitchen upgrades: modular pantry/fridge organizers, aesthetic countertop/storage pieces, prep-efficiency tools, leftover preservation, or missing staple equipment tailored to their actual recipes, storage zones, and dietary needs. Never recommend foods containing listed family allergies."
        SpaceWorkspace.CHORES ->
          "Recommend high-leverage home care upgrades: ergonomic/time-saving cleaning tools, zone-specific supply caddies, refillable aesthetic dispensers, laundry/floor efficiency upgrades, and missing supplies addressing their actual chore zones and low-stock cleaning items."
        SpaceWorkspace.WARDROBE ->
          "Recommend strategic wardrobe & closet upgrades: missing versatile anchor pieces that harmonize with their dominant color palette and seasons, velvet/cedar closet organization, garment steamers/de-pillers/repair care for pieces needing repair or wash care, and travel capsule organizers."
        SpaceWorkspace.BODY_CARE ->
          "Recommend thoughtful self-care & vanity upgrades: missing routine steps (e.g., SPF, cleanser, treatment, scalp/body care) respecting active ingredients already on shelf, sleek acrylic/ceramic vanity organizers, refillable dispensers, and effective tools/replacements for low or expiring products."
        SpaceWorkspace.LIBRARY_GROWTH ->
          "Recommend high-impact home library & study environment upgrades: warm flicker-free task lighting, bookends and shelf organizers, ergonomic book stands, analog Pomodoro timers, notebook/highlighter study kits, and acoustic focus accessories tailored to their library shelves, study zones, and personal growth goals."
        SpaceWorkspace.FINANCE ->
          "Recommend practical household finance & continuity upgrades: fireproof emergency document binders, receipt scanners, physical kid 4-jar allowance sets, budget binders, and home office desk organizers."
      }

      val prompt = """
        You are an expert Home Sanctuary Consultant specializing in Beauty, Organization, Efficiency, and Effectiveness.
        Audit the household's LIVE ${context.space.title} data below and generate 5 to 6 highly accurate, specific, non-duplicative wishlist suggestions.

        Active Focus Pillars:
        $pillarsGuidance
        $customPromptLine

        Domain Guidance for ${context.space.title}:
        $spaceGuidance

        Strict Quality Rules:
        1. Ground EVERY suggestion's `rationale` in concrete observations from the LIVE AUDIT SNAPSHOT below (mention real item counts, zones, colors, routines, or gaps you observed).
        2. Never suggest items already listed under "Already On Wishlist".
        3. Cover all active focus pillars across the 5-6 items so the list feels balanced, curated, and genuinely useful.
        4. Keep titles crisp, realistic, and shoppable (no vague advice like "Be more organized").
        5. Estimate realistic retail prices in ${context.currencySymbol.ifBlank { "$" }} (as numeric `estimatedCostUsd`).
        6. Return strict JSON matching the schema.

        LIVE AUDIT SNAPSHOT:
        $snapshot
      """.trimIndent()

      val rawText = streamWishlistJson(prompt)
      if (rawText.isNullOrBlank()) {
        return@withContext Result.failure(
          IllegalStateException("AI returned an empty response. Please try running the audit again.")
        )
      }

      val existingTitles = context.existingWishlistItems
        .filter { it.space == context.space }
        .map { it.title }
      val parsed = parseSuggestionsJson(rawText, context.space, existingTitles)
      if (parsed.suggestions.isEmpty()) {
        return@withContext Result.failure(
          IllegalStateException("All generated ideas were already on your wishlist. Try refining your focus or selecting another goal pillar.")
        )
      }
      Result.success(parsed)
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "AI wishlist audit timed out for ${context.space}", e)
      Result.failure(
        IllegalStateException("AI audit timed out after 60 seconds. Check your connection and try again.")
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "AI wishlist audit failed for ${context.space}", e)
      Result.failure(e)
    }
  }
}
