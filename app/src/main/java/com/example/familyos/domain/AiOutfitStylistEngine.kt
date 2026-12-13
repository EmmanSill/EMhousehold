package com.example.familyos.domain

import android.util.Log
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.OutfitCanvasMode
import com.example.familyos.model.OutfitCanvasPlacement
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.OutfitSlotRole
import com.example.familyos.model.WardrobeCategory
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WardrobeSeason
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
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiOutfitSuggestion(
  val id: String,
  val title: String,
  val season: WardrobeSeason,
  val weatherTag: String,
  val occasion: String,
  val memberId: String,
  val memberName: String,
  val itemIds: List<String>,
  val placements: List<OutfitCanvasPlacement>,
  val colorHarmonyScore: Int,
  val colorHarmonyBadge: String,
  val rationale: String,
  val allItemsClean: Boolean
) {
  fun toOutfitPlan(
    dateString: String = WardrobeBodyCareEngine.todayIsoDate(),
    canvasMode: OutfitCanvasMode = OutfitCanvasMode.HEAD_TO_TOE_SLOTS
  ): OutfitPlan {
    return OutfitPlan(
      id = "w_outfit_${UUID.randomUUID().toString().take(8)}",
      dateString = dateString,
      memberId = memberId,
      memberName = memberName,
      title = title,
      occasion = occasion,
      weatherTag = weatherTag,
      itemIds = itemIds,
      notes = rationale,
      season = season,
      canvasMode = canvasMode,
      canvasPlacements = placements,
      colorHarmonyNote = "$colorHarmonyBadge ($colorHarmonyScore% Harmony)",
      aiStylistRationale = rationale
    )
  }
}

/**
 * AI Outfit Stylist & Drag-and-Drop Canvas Layout Engine:
 * - Evaluates Season, Weather, Occasion, Color Harmony, and Clean Laundry Status
 * - Uses Firebase AI Logic (`gemini-3.8-flash`) with structured JSON output + deterministic fallback
 * - Computes anatomical Head-to-Toe body slot coordinates and Freeform Collage coordinates
 */
object AiOutfitStylistEngine {
  private const val TAG = "AiOutfitStylistEngine"

  val WEATHER_PRESETS = listOf(
    "Warm & Sunny",
    "Mild & Breezy",
    "Cool & Crisp",
    "Cold & Rainy"
  )

  val OCCASION_PRESETS = listOf(
    "Daily Casual",
    "Smart / Work",
    "Weekend Outing",
    "Dinner / Event",
    "Active / Outdoors"
  )

  private enum class ColorFamily {
    NEUTRAL,
    EARTH_WARM,
    BOTANICAL_GREEN,
    COOL_BLUE,
    ACCENT_BERRY
  }

  private fun classifyColorFamily(colorName: String): ColorFamily {
    val normalized = colorName.trim().lowercase(Locale.US)
    return when {
      normalized.contains("ivory") ||
        normalized.contains("cream") ||
        normalized.contains("white") ||
        normalized.contains("oat") ||
        normalized.contains("beige") ||
        normalized.contains("sand") ||
        normalized.contains("grey") ||
        normalized.contains("gray") ||
        normalized.contains("black") ||
        normalized.contains("charcoal") -> ColorFamily.NEUTRAL
      normalized.contains("sage") ||
        normalized.contains("forest") ||
        normalized.contains("olive") ||
        normalized.contains("green") -> ColorFamily.BOTANICAL_GREEN
      normalized.contains("indigo") ||
        normalized.contains("navy") ||
        normalized.contains("denim") ||
        normalized.contains("blue") ||
        normalized.contains("slate") -> ColorFamily.COOL_BLUE
      normalized.contains("plum") ||
        normalized.contains("berry") ||
        normalized.contains("burgundy") ||
        normalized.contains("rose") ||
        normalized.contains("pink") -> ColorFamily.ACCENT_BERRY
      else -> ColorFamily.EARTH_WARM
    }
  }

  fun scoreColorHarmony(items: List<WardrobeItem>): Pair<Int, String> {
    if (items.isEmpty()) return 88 to "Balanced Palette"
    val families = items.map { classifyColorFamily(it.color) }
    val neutralCount = families.count { it == ColorFamily.NEUTRAL }
    val nonNeutralFamilies = families.filter { it != ColorFamily.NEUTRAL }.distinct()

    return when {
      nonNeutralFamilies.isEmpty() -> 95 to "Monochrome Minimalist Neutrals"
      nonNeutralFamilies.size == 1 && neutralCount >= 1 -> {
        val accentLabel = when (nonNeutralFamilies.first()) {
          ColorFamily.BOTANICAL_GREEN -> "Botanical Sage & Neutral Anchor"
          ColorFamily.COOL_BLUE -> "Classic Indigo & Crisp Neutral"
          ColorFamily.EARTH_WARM -> "Warm Terracotta & Camel Tones"
          ColorFamily.ACCENT_BERRY -> "Rich Berry & Soft Neutral"
          ColorFamily.NEUTRAL -> "Clean Neutrals"
        }
        97 to accentLabel
      }
      nonNeutralFamilies.containsAll(listOf(ColorFamily.BOTANICAL_GREEN, ColorFamily.EARTH_WARM)) ->
        94 to "Organic Earth & Forest Botanical"
      nonNeutralFamilies.containsAll(listOf(ColorFamily.COOL_BLUE, ColorFamily.EARTH_WARM)) ->
        93 to "Complementary Indigo & Warm Ochre"
      nonNeutralFamilies.size <= 2 ->
        91 to "Tonal Two-Accent Harmony"
      else ->
        86 to "Eclectic Multi-Tone Mix"
    }
  }

  data class AnatomicalSlotSpec(
    val normalizedX: Float,
    val normalizedY: Float,
    val widthFraction: Float,
    val heightFraction: Float,
    val defaultScale: Float,
    val zIndex: Int
  )

  /**
   * Returns vertical human-body proportions and semantic z-layer depth for each garment slot
   * so cutouts stack naturally like a person wearing the complete outfit from head to toe.
   */
  fun anatomicalSpecFor(role: OutfitSlotRole): AnatomicalSlotSpec = when (role) {
    OutfitSlotRole.HEAD_CAP -> AnatomicalSlotSpec(0.50f, 0.11f, 0.28f, 0.14f, 1.00f, 50)
    OutfitSlotRole.NECK_SCARF -> AnatomicalSlotSpec(0.50f, 0.23f, 0.30f, 0.14f, 1.00f, 40)
    OutfitSlotRole.UPPER_TOP -> AnatomicalSlotSpec(0.50f, 0.38f, 0.48f, 0.25f, 1.00f, 20)
    OutfitSlotRole.OUTER_LAYER -> AnatomicalSlotSpec(0.50f, 0.41f, 0.54f, 0.30f, 1.02f, 30)
    OutfitSlotRole.FULL_DRESS -> AnatomicalSlotSpec(0.50f, 0.51f, 0.52f, 0.48f, 1.00f, 25)
    OutfitSlotRole.LOWER_PANTS -> AnatomicalSlotSpec(0.50f, 0.65f, 0.44f, 0.34f, 1.00f, 10)
    OutfitSlotRole.FEET_SHOES -> AnatomicalSlotSpec(0.50f, 0.88f, 0.34f, 0.14f, 1.00f, 15)
    OutfitSlotRole.ACCENT_ACCESSORY -> AnatomicalSlotSpec(0.80f, 0.54f, 0.24f, 0.16f, 0.96f, 55)
  }

  /**
   * Applies smart auto-layering when placing a garment onto the outfit canvas:
   * - In Head-to-Toe Body mode, placing a FULL_DRESS replaces UPPER_TOP and LOWER_PANTS,
   *   and placing UPPER_TOP or LOWER_PANTS replaces FULL_DRESS.
   * - OUTER_LAYER layers over UPPER_TOP or FULL_DRESS with subtle shoulder separation so
   *   both inner and outer garments remain clearly visible.
   * - NECK_SCARF layers cleanly at the collar above tops, dresses, and coats.
   */
  fun applySmartBodyPlacement(
    currentPlacements: List<OutfitCanvasPlacement>,
    item: WardrobeItem,
    mode: OutfitCanvasMode,
    explicitRole: OutfitSlotRole? = null,
    explicitNormalizedX: Float? = null,
    explicitNormalizedY: Float? = null
  ): List<OutfitCanvasPlacement> {
    val targetRole = explicitRole ?: item.category.defaultSlotRole
    val spec = anatomicalSpecFor(targetRole)
    val existing = currentPlacements.firstOrNull { it.itemId == item.id }

    if (mode == OutfitCanvasMode.HEAD_TO_TOE_SLOTS) {
      val conflictingRoles = buildSet {
        add(targetRole)
        when (targetRole) {
          OutfitSlotRole.FULL_DRESS -> {
            add(OutfitSlotRole.UPPER_TOP)
            add(OutfitSlotRole.LOWER_PANTS)
          }
          OutfitSlotRole.UPPER_TOP, OutfitSlotRole.LOWER_PANTS -> {
            add(OutfitSlotRole.FULL_DRESS)
          }
          else -> Unit
        }
      }
      val retained = currentPlacements.filterNot {
        it.itemId == item.id || it.slotRole in conflictingRoles
      }
      val newPlacement = OutfitCanvasPlacement(
        itemId = item.id,
        slotRole = targetRole,
        normalizedX = spec.normalizedX,
        normalizedY = spec.normalizedY,
        scale = spec.defaultScale,
        rotationDegrees = 0f,
        zIndex = spec.zIndex
      )
      return normalizeTorsoLayerSeparation(retained + newPlacement).sortedBy { it.zIndex }
    } else {
      val newPlacement = OutfitCanvasPlacement(
        itemId = item.id,
        slotRole = targetRole,
        normalizedX = explicitNormalizedX?.coerceIn(0.12f, 0.88f) ?: spec.normalizedX,
        normalizedY = explicitNormalizedY?.coerceIn(0.08f, 0.92f) ?: spec.normalizedY,
        scale = existing?.scale ?: spec.defaultScale,
        rotationDegrees = existing?.rotationDegrees ?: 0f,
        zIndex = (currentPlacements.maxOfOrNull { it.zIndex } ?: spec.zIndex) + 1
      )
      return if (existing != null) {
        currentPlacements.map { if (it.itemId == item.id) newPlacement else it }
      } else {
        currentPlacements + newPlacement
      }
    }
  }

  private fun normalizeTorsoLayerSeparation(
    placements: List<OutfitCanvasPlacement>
  ): List<OutfitCanvasPlacement> {
    val hasInnerTopOrDress = placements.any {
      it.slotRole == OutfitSlotRole.UPPER_TOP || it.slotRole == OutfitSlotRole.FULL_DRESS
    }
    val hasOuterwear = placements.any { it.slotRole == OutfitSlotRole.OUTER_LAYER }
    return placements.map { p ->
      val spec = anatomicalSpecFor(p.slotRole)
      val adjustedX = when {
        hasInnerTopOrDress && hasOuterwear && p.slotRole == OutfitSlotRole.UPPER_TOP -> 0.47f
        hasInnerTopOrDress && hasOuterwear && p.slotRole == OutfitSlotRole.OUTER_LAYER -> 0.53f
        else -> spec.normalizedX
      }
      p.copy(
        normalizedX = adjustedX,
        normalizedY = spec.normalizedY,
        zIndex = spec.zIndex
      )
    }
  }

  fun buildPlacementsForItems(
    items: List<WardrobeItem>,
    mode: OutfitCanvasMode = OutfitCanvasMode.HEAD_TO_TOE_SLOTS
  ): List<OutfitCanvasPlacement> {
    if (items.isEmpty()) return emptyList()
    var assembled = emptyList<OutfitCanvasPlacement>()
    items.forEach { item ->
      assembled = applySmartBodyPlacement(
        currentPlacements = assembled,
        item = item,
        mode = OutfitCanvasMode.HEAD_TO_TOE_SLOTS
      )
    }
    return if (mode == OutfitCanvasMode.HEAD_TO_TOE_SLOTS) {
      assembled.sortedBy { it.zIndex }
    } else {
      // Freeform collage starts cleanly dressed on the vertical body so transitions stay intuitive
      assembled.sortedBy { it.zIndex }
    }
  }

  /**
   * Instant deterministic outfit generator that builds up to 3 complete head-to-toe setups
   * considering season, weather, occasion, color harmony, and clean laundry status.
   */
  fun generateDeterministicOutfitSetups(
    items: List<WardrobeItem>,
    season: WardrobeSeason,
    weatherTag: String,
    occasion: String,
    memberId: String = "",
    memberName: String = "Household",
    preferCleanOnly: Boolean = true
  ): List<AiOutfitSuggestion> {
    if (items.isEmpty()) return emptyList()

    val memberPool = items.filter { item ->
      memberId.isBlank() || item.ownerMemberId.isBlank() || item.ownerMemberId == memberId
    }.ifEmpty { items }

    val cleanPool = if (preferCleanOnly) {
      memberPool.filter { it.isWearableNow }.ifEmpty { memberPool }
    } else {
      memberPool
    }

    val seasonPool = cleanPool.filter {
      WardrobeBodyCareEngine.itemMatchesSeason(it, season)
    }.ifEmpty { cleanPool }

    fun itemsOf(cat: WardrobeCategory, fallbackAll: Boolean = true): List<WardrobeItem> {
      val seasonal = seasonPool.filter { it.category == cat }
      if (seasonal.isNotEmpty()) return seasonal
      return if (fallbackAll) cleanPool.filter { it.category == cat } else emptyList()
    }

    val tops = itemsOf(WardrobeCategory.TOPS) + itemsOf(WardrobeCategory.ACTIVEWEAR, false)
    val bottoms = itemsOf(WardrobeCategory.BOTTOMS)
    val dresses = itemsOf(WardrobeCategory.DRESSES_SUITS)
    val outerwear = itemsOf(WardrobeCategory.OUTERWEAR)
    val caps = itemsOf(WardrobeCategory.CAPS)
    val scarfs = itemsOf(WardrobeCategory.SCARFS)
    val shoes = itemsOf(WardrobeCategory.SHOES)
    val accessories = itemsOf(WardrobeCategory.ACCESSORIES)

    val isCoolOrCold = weatherTag.contains("Cool", ignoreCase = true) ||
      weatherTag.contains("Cold", ignoreCase = true) ||
      season == WardrobeSeason.AUTUMN ||
      season == WardrobeSeason.WINTER

    val isSunnyOrWarm = weatherTag.contains("Warm", ignoreCase = true) ||
      weatherTag.contains("Sunny", ignoreCase = true) ||
      season == WardrobeSeason.SUMMER ||
      season == WardrobeSeason.SPRING

    val results = mutableListOf<AiOutfitSuggestion>()

    // Setup 1: Classic Top + Pants + Shoes (+ Cap or Scarf depending on weather)
    val setup1Items = mutableListOf<WardrobeItem>()
    if (isSunnyOrWarm && caps.isNotEmpty()) setup1Items.add(caps.first())
    if (isCoolOrCold && scarfs.isNotEmpty()) setup1Items.add(scarfs.first())
    tops.firstOrNull()?.let { setup1Items.add(it) }
    if (isCoolOrCold && outerwear.isNotEmpty()) setup1Items.add(outerwear.first())
    bottoms.firstOrNull()?.let { setup1Items.add(it) }
    shoes.firstOrNull()?.let { setup1Items.add(it) }

    if (setup1Items.isNotEmpty()) {
      val distinct1 = setup1Items.distinctBy { it.id }
      val (score1, badge1) = scoreColorHarmony(distinct1)
      val allClean1 = distinct1.all { it.status == GarmentStatus.CLEAN || it.isWearableNow }
      results.add(
        AiOutfitSuggestion(
          id = "ai_sug_1_${UUID.randomUUID().toString().take(6)}",
          title = "${season.displayName} $occasion Essential",
          season = season,
          weatherTag = weatherTag,
          occasion = occasion,
          memberId = memberId,
          memberName = memberName,
          itemIds = distinct1.map { it.id },
          placements = buildPlacementsForItems(distinct1, OutfitCanvasMode.HEAD_TO_TOE_SLOTS),
          colorHarmonyScore = score1,
          colorHarmonyBadge = badge1,
          rationale = "Tailored for $weatherTag ($occasion): pairs ${distinct1.joinToString(", ") { "${it.color} ${it.name}" }} with ready-to-wear laundry status.",
          allItemsClean = allClean1
        )
      )
    }

    // Setup 2: Dress / Smart Silhouette or Layered Outerwear + Scarf + Shoes
    val setup2Items = mutableListOf<WardrobeItem>()
    if (dresses.isNotEmpty()) {
      caps.firstOrNull()?.let { setup2Items.add(it) }
      if (isCoolOrCold && scarfs.isNotEmpty()) setup2Items.add(scarfs.first())
      setup2Items.add(dresses.first())
      if (isCoolOrCold && outerwear.isNotEmpty()) setup2Items.add(outerwear.first())
      shoes.firstOrNull()?.let { setup2Items.add(it) }
    } else {
      scarfs.firstOrNull()?.let { setup2Items.add(it) }
      outerwear.firstOrNull()?.let { setup2Items.add(it) }
      (tops.getOrNull(1) ?: tops.firstOrNull())?.let { setup2Items.add(it) }
      (bottoms.getOrNull(1) ?: bottoms.firstOrNull())?.let { setup2Items.add(it) }
      (shoes.getOrNull(1) ?: shoes.firstOrNull())?.let { setup2Items.add(it) }
    }

    if (setup2Items.isNotEmpty()) {
      val distinct2 = setup2Items.distinctBy { it.id }
      if (results.none { it.itemIds == distinct2.map { item -> item.id } }) {
        val (score2, badge2) = scoreColorHarmony(distinct2)
        val allClean2 = distinct2.all { it.isWearableNow }
        results.add(
          AiOutfitSuggestion(
            id = "ai_sug_2_${UUID.randomUUID().toString().take(6)}",
            title = if (dresses.isNotEmpty()) "Elevated ${season.displayName} One-Piece" else "Layered ${season.displayName} Texture",
            season = season,
            weatherTag = weatherTag,
            occasion = occasion,
            memberId = memberId,
            memberName = memberName,
            itemIds = distinct2.map { it.id },
            placements = buildPlacementsForItems(distinct2, OutfitCanvasMode.HEAD_TO_TOE_SLOTS),
            colorHarmonyScore = score2,
            colorHarmonyBadge = badge2,
            rationale = "Combines ${distinct2.joinToString(", ") { it.name }} for effortless $occasion movement and $badge2 color balance.",
            allItemsClean = allClean2
          )
        )
      }
    }

    // Setup 3: Complete Head-to-Toe Capsule Mix (Cap + Scarf + Top/Outerwear + Bottom + Shoes)
    val setup3Items = mutableListOf<WardrobeItem>()
    caps.lastOrNull()?.let { setup3Items.add(it) }
    scarfs.lastOrNull()?.let { setup3Items.add(it) }
    (tops.lastOrNull() ?: outerwear.lastOrNull())?.let { setup3Items.add(it) }
    (bottoms.lastOrNull() ?: dresses.lastOrNull())?.let { setup3Items.add(it) }
    shoes.lastOrNull()?.let { setup3Items.add(it) }
    accessories.firstOrNull()?.let { setup3Items.add(it) }

    if (setup3Items.isNotEmpty()) {
      val distinct3 = setup3Items.distinctBy { it.id }
      if (results.none { it.itemIds == distinct3.map { item -> item.id } }) {
        val (score3, badge3) = scoreColorHarmony(distinct3)
        val allClean3 = distinct3.all { it.isWearableNow }
        results.add(
          AiOutfitSuggestion(
            id = "ai_sug_3_${UUID.randomUUID().toString().take(6)}",
            title = "Head-to-Toe ${season.displayName} Capsule",
            season = season,
            weatherTag = weatherTag,
            occasion = occasion,
            memberId = memberId,
            memberName = memberName,
            itemIds = distinct3.map { it.id },
            placements = buildPlacementsForItems(distinct3, OutfitCanvasMode.FREEFORM_COLLAGE),
            colorHarmonyScore = score3,
            colorHarmonyBadge = badge3,
            rationale = "Full head-to-toe coordination with ${distinct3.size} pieces styled for $weatherTag.",
            allItemsClean = allClean3
          )
        )
      }
    }

    return results.take(3)
  }

  private val suggestionItemSchema = Schema.obj(
    properties = mapOf(
      "title" to Schema.string(description = "Editorial outfit title, e.g. 'Botanical Linen & Camel Cap'"),
      "itemIds" to Schema.array(
        items = Schema.string(),
        description = "Exact IDs of the selected closet garments from the provided inventory list"
      ),
      "colorHarmonyBadge" to Schema.string(description = "Short color palette label, e.g. 'Warm Neutral & Indigo Harmony'"),
      "rationale" to Schema.string(description = "1-2 sentence explanation of why these garments match the season, weather, occasion, color palette, and clean status")
    )
  )

  private val outfitSuggestionsResponseSchema = Schema.obj(
    properties = mapOf(
      "outfits" to Schema.array(
        items = suggestionItemSchema,
        description = "Up to 3 matching head-to-toe outfit setups"
      )
    )
  )

  private fun createStylistModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = outfitSuggestionsResponseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
      }
    )

  private val aiStylistModel by lazy {
    createStylistModel("gemini-4-hydrogen", ThinkingLevel.LOW)
  }

  private val aiStylistFallbackModel by lazy {
    createStylistModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
  }

  private fun isTransientStylistError(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
      val msg = e.message.orEmpty().lowercase(Locale.US)
      if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) return false
      return Regex("\\b(?:429|503|504)\\b").containsMatchIn(msg) ||
        listOf("unavailable", "overloaded", "high demand", "quota", "rate limit", "deadline exceeded").any { it in msg }
    }
    return false
  }

  private suspend fun streamStylistJson(prompt: String): String {
    suspend fun collect(model: GenerativeModel): String {
      val buffer = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        chunk.text?.let { buffer.append(it) }
      }
      return buffer.toString().trim()
    }

    try {
      return withTimeout(25_000L) { collect(aiStylistModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary AI Outfit Stylist timed out; falling back to gemini-3.5-flash-lite", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientStylistError(e)) throw e
      Log.w(TAG, "Primary AI Outfit Stylist hit transient error; falling back to gemini-3.5-flash-lite", e)
    }
    return withTimeout(35_000L) { collect(aiStylistFallbackModel) }
  }

  /**
   * Calls Firebase AI Logic (`gemini-4-hydrogen` with automatic `gemini-3.5-flash-lite` failover)
   * to suggest matching outfit setups based on season, weather, occasion, color harmony, and clean
   * laundry status, with automatic deterministic fallback when offline.
   */
  suspend fun generateAiOutfitSetups(
    items: List<WardrobeItem>,
    season: WardrobeSeason,
    weatherTag: String,
    occasion: String,
    memberId: String = "",
    memberName: String = "Household"
  ): List<AiOutfitSuggestion> = withContext(Dispatchers.IO) {
    val deterministicFallback = generateDeterministicOutfitSetups(
      items = items,
      season = season,
      weatherTag = weatherTag,
      occasion = occasion,
      memberId = memberId,
      memberName = memberName,
      preferCleanOnly = true
    )
    if (items.isEmpty()) return@withContext deterministicFallback

    val itemsById = items.associateBy { it.id }
    val inventorySummary = items.joinToString("\n") { item ->
      "- id=${item.id} | name=${item.name} | category=${item.category.displayName} | season=${item.season.displayName} | color=${item.color} | status=${item.status.displayName} | wearableNow=${item.isWearableNow}"
    }

    val prompt = """
      You are a family wardrobe stylist. Build 3 cohesive, matching head-to-toe outfit setups from the closet inventory below.
      Target Season: ${season.displayName}
      Target Weather: $weatherTag
      Target Occasion: $occasion
      Family Member: $memberName

      Styling Rules:
      1. Prioritize garments where wearableNow=true (Clean or Ready).
      2. Coordinate caps, scarfs, clothes/tops or dresses, outerwear (if cool/cold), pants, and shoes into realistic wearable outfits.
      3. Optimize color harmony (e.g. neutrals anchored with botanical sage, indigo, terracotta, or camel).
      4. Use ONLY exact garment `id` values from the Closet Inventory list below.

      Closet Inventory:
      $inventorySummary
    """.trimIndent()

    try {
      val rawJson = streamStylistJson(prompt)
      if (rawJson.isBlank()) return@withContext deterministicFallback

      val stripped = rawJson.trim()
        .removePrefix("```json")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()
      val startIdx = stripped.indexOf('{')
      val endIdx = stripped.lastIndexOf('}')
      val cleanJson = if (startIdx >= 0 && endIdx > startIdx) stripped.substring(startIdx, endIdx + 1) else stripped
      val root = JSONObject(cleanJson)
      val outfitsArray = root.optJSONArray("outfits") ?: return@withContext deterministicFallback
      val aiResults = mutableListOf<AiOutfitSuggestion>()

      for (i in 0 until outfitsArray.length()) {
        val obj = outfitsArray.optJSONObject(i) ?: continue
        val title = obj.optString("title").trim().ifBlank { "${season.displayName} Styled Look ${i + 1}" }
        val rationale = obj.optString("rationale").trim()
        val idsArray = obj.optJSONArray("itemIds")
        val resolvedItems = mutableListOf<WardrobeItem>()
        if (idsArray != null) {
          for (j in 0 until idsArray.length()) {
            val id = idsArray.optString(j).trim()
            val matched = itemsById[id]
            if (matched != null && resolvedItems.none { it.id == matched.id }) {
              resolvedItems.add(matched)
            }
          }
        }
        if (resolvedItems.isNotEmpty()) {
          val (harmonyScore, computedBadge) = scoreColorHarmony(resolvedItems)
          val badge = obj.optString("colorHarmonyBadge").trim().ifBlank { computedBadge }
          aiResults.add(
            AiOutfitSuggestion(
              id = "ai_gemini_${i}_${UUID.randomUUID().toString().take(6)}",
              title = title,
              season = season,
              weatherTag = weatherTag,
              occasion = occasion,
              memberId = memberId,
              memberName = memberName,
              itemIds = resolvedItems.map { it.id },
              placements = buildPlacementsForItems(resolvedItems, OutfitCanvasMode.HEAD_TO_TOE_SLOTS),
              colorHarmonyScore = harmonyScore,
              colorHarmonyBadge = badge,
              rationale = rationale.ifBlank { "AI-curated ${season.displayName} setup for $weatherTag ($occasion)." },
              allItemsClean = resolvedItems.all { it.isWearableNow }
            )
          )
        }
      }

      if (aiResults.isNotEmpty()) {
        return@withContext aiResults.take(3)
      }
    } catch (e: TimeoutCancellationException) {
      Log.w(TAG, "AI Outfit Stylist timed out after fallback; using deterministic engine", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "AI Outfit Stylist falling back to deterministic engine: ${e.message}")
    }

    return@withContext deterministicFallback
  }
}
