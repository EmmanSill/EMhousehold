package com.example.familyos.domain

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.MealBoardCardStyle
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.RecipeImportSource
import com.example.familyos.model.RecipeIngredient
import com.example.familyos.model.RecipePhotoSource
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val APP_CHECK_TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

/**
 * Authoritative Firebase App Check initialization helper required for Firebase AI Logic.
 * Must be called in MainActivity.onCreate() before setContent, ViewModels, or Firebase operations.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
  try {
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }

    if (BuildConfig.DEBUG) {
      val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
      if (!debugToken.isNullOrEmpty()) {
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
          "$DEBUG_STORE_PREFIX$persistenceKey",
          Context.MODE_PRIVATE
        )
        // Synchronous commit() is required before DebugAppCheckProviderFactory reads it
        prefs.edit()
          .putString(DEBUG_SECRET_KEY, debugToken)
          .commit()
        Log.d(APP_CHECK_TAG, "App Check debug secret configured successfully.")
      } else {
        Log.w(APP_CHECK_TAG, "No debug token found in Intent extra.")
      }

      FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
        DebugAppCheckProviderFactory.getInstance()
      )
      Log.d(APP_CHECK_TAG, "DebugAppCheckProviderFactory installed.")
    } else {
      val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
      if (resId != 0) {
        val siteKey = context.getString(resId)
        if (siteKey.isNotBlank()) {
          FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
          )
          Log.d(APP_CHECK_TAG, "RecaptchaAppCheckProviderFactory installed.")
        } else {
          Log.e(APP_CHECK_TAG, "recaptcha_site_key resource string is blank.")
        }
      } else {
        Log.e(APP_CHECK_TAG, "recaptcha_site_key string resource not found in package.")
      }
    }
  } catch (e: Exception) {
    Log.e(APP_CHECK_TAG, "Failed to initialize Firebase App Check", e)
  }
}

data class ImportedRecipeResult(
  val recipe: Recipe,
  val source: RecipeImportSource,
  val sourceReference: String,
  val statusNote: String,
  val photoWarning: String? = null
)

data class PdfRecipeExtractionResult(
  val recipes: List<Recipe>,
  val documentSummary: String,
  val fileName: String,
  val statusNote: String,
  val photoWarning: String? = null
)

/**
 * Universal Multi-Source Recipe Importer & AI Culinary Extractor:
 * 1. Recipe PDF Detection & Extraction (via Firebase AI Logic `gemini-3.8-flash` multimodal PDF input)
 * 2. Samsung Food Recipe Import (app.samsungfood.com / samsungfood.com / whi.sk links, Share Sheet, or text)
 * 3. Physical / Digital Recipe Card QR Codes (familyos:// and web URL QR payloads)
 * 4. YouTube Cooking Videos & Food Recipe Websites (JSON-LD Schema.org/Recipe + Gemini AI extraction)
 * 5. Pasted Recipe Text, Social Media Captions & Kitchen Notes
 */
object RecipeImportEngine {
  private const val TAG = "RecipeImportEngine"
  const val MAX_INLINE_PDF_BYTES = 20 * 1024 * 1024

  private fun safeLogE(message: String, error: Throwable? = null) {
    runCatching {
      if (error != null) Log.e(TAG, message, error) else Log.e(TAG, message)
    }
  }

  private fun safeLogW(message: String) {
    runCatching { Log.w(TAG, message) }
  }

  private val ingredientItemSchema = Schema.obj(
    properties = mapOf(
      "name" to Schema.string(description = "Ingredient name, e.g. 'Fresh Salmon Fillets'"),
      "amount" to Schema.double(description = "Numeric quantity, e.g. 1.5"),
      "unit" to Schema.string(description = "Measurement unit, e.g. 'lbs', 'cups', 'tbsp', 'cloves', 'whole'")
    )
  )

  private val recipeJsonSchema = Schema.obj(
    properties = mapOf(
      "title" to Schema.string(description = "Complete title of the dish"),
      "description" to Schema.string(description = "Concise 1-2 sentence appetizing summary"),
      "category" to Schema.enumeration(
        values = listOf("BREAKFAST", "LUNCH", "DINNER", "SNACK", "DESSERT", "QUICK_EASY"),
        description = "Meal category"
      ),
      "prepTimeMinutes" to Schema.integer(description = "Prep time in minutes"),
      "cookTimeMinutes" to Schema.integer(description = "Cook time in minutes"),
      "servings" to Schema.integer(description = "Number of servings"),
      "difficulty" to Schema.enumeration(
        values = listOf("Easy", "Medium", "Hard"),
        description = "Cooking difficulty level"
      ),
      "estimatedCostCents" to Schema.integer(
        description = "Estimated total ingredient cost in cents (e.g. 1450 for $14.50)"
      ),
      "caloriesPerServing" to Schema.integer(description = "Calories per serving"),
      "proteinGrams" to Schema.double(description = "Protein in grams per serving"),
      "carbsGrams" to Schema.double(description = "Carbohydrates in grams per serving"),
      "fatGrams" to Schema.double(description = "Fat in grams per serving"),
      "fiberGrams" to Schema.double(description = "Fiber in grams per serving"),
      "ingredients" to Schema.array(
        items = ingredientItemSchema,
        description = "Structured list of recipe ingredients"
      ),
      "instructions" to Schema.array(
        items = Schema.string(),
        description = "Sequential step-by-step cooking instructions"
      ),
      "tags" to Schema.array(
        items = Schema.string(),
        description = "Dietary or style tags such as High-Protein, Gluten-Free, 30-Min"
      ),
      "chefNote" to Schema.string(description = "Helpful kitchen tip or card note"),
      "photoPageNumber" to Schema.integer(
        description = "1-based PDF page number where the finished dish photograph for this recipe appears (omit if no dish photo exists)"
      ),
      "photoBox" to Schema.obj(
        description = "Tight normalized 0..1000 bounding box around the dish photograph on photoPageNumber (omit if no dish photo exists)",
        properties = mapOf(
          "ymin" to Schema.integer(description = "Top edge 0..1000"),
          "xmin" to Schema.integer(description = "Left edge 0..1000"),
          "ymax" to Schema.integer(description = "Bottom edge 0..1000"),
          "xmax" to Schema.integer(description = "Right edge 0..1000")
        )
      )
    ),
    optionalProperties = listOf(
      "difficulty",
      "estimatedCostCents",
      "fiberGrams",
      "tags",
      "chefNote",
      "photoPageNumber",
      "photoBox"
    )
  )

  private val pdfRecipesJsonSchema = Schema.obj(
    properties = mapOf(
      "documentSummary" to Schema.string(
        description = "Short 1-sentence summary of the PDF file or cookbook pages"
      ),
      "recipes" to Schema.array(
        items = recipeJsonSchema,
        description = "All distinct recipes detected in the PDF document"
      )
    ),
    optionalProperties = listOf("documentSummary")
  )

  private val structuredRecipeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = recipeJsonSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
      }
    )
  }

  private val structuredRecipeFallbackModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = recipeJsonSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
      }
    )
  }

  private val pdfExtractionModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = pdfRecipesJsonSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
      }
    )
  }

  private val pdfExtractionFallbackModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = pdfRecipesJsonSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
      }
    )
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
      if ("app check" in message || nonTransientHttpStatusRegex.containsMatchIn(message)) {
        return false
      }
      return transientHttpStatusRegex.containsMatchIn(message) ||
        transientServerPhrases.any { it in message }
    }
    return false
  }

  private suspend fun streamWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    streamCall: suspend (GenerativeModel) -> String
  ): String {
    try {
      return withTimeout(25_000L) { streamCall(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      safeLogW("Primary recipe model timed out after 25s; falling back to gemini-3.5-flash-lite")
    } catch (e: CancellationException) {
      throw e
    } catch (primaryErr: Exception) {
      if (!isTransientAiFailure(primaryErr)) {
        throw primaryErr
      }
      safeLogW("Primary recipe model hit transient error (${primaryErr.message}); falling back to gemini-3.5-flash-lite")
    }
    return withTimeout(35_000L) { streamCall(fallback) }
  }

  private suspend fun generateStructuredRecipeJson(prompt: String): String {
    return streamWithFallback(structuredRecipeModel, structuredRecipeFallbackModel) { model ->
      val buffer = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        chunk.text?.let { buffer.append(it) }
      }
      buffer.toString().trim()
    }
  }

  private suspend fun generatePdfRecipesJson(requestContent: com.google.firebase.ai.type.Content): String {
    return streamWithFallback(pdfExtractionModel, pdfExtractionFallbackModel) { model ->
      val buffer = StringBuilder()
      model.generateContentStream(requestContent).collect { chunk ->
        chunk.text?.let { buffer.append(it) }
      }
      buffer.toString().trim()
    }
  }

  /**
   * 1. Imports a recipe from a scanned QR code payload:
   * - Supports `familyos://recipe/...` and `familyos://instructions/...`
   * - Supports QR codes containing YouTube or Recipe Website URLs (`http://` or `https://`)
   * - Supports QR codes containing raw recipe text or JSON
   */
  suspend fun importFromQrPayload(
    qrPayload: String,
    existingRecipes: List<Recipe>,
    defaultCardStyle: MealBoardCardStyle = MealBoardCardStyle(),
    context: Context? = null,
    onProgress: ((String) -> Unit)? = null
  ): ImportedRecipeResult {
    val trimmed = qrPayload.trim()
    if (trimmed.startsWith("familyos://", ignoreCase = true)) {
      val parsed = RecipeCardPrinter.parseQrPayload(trimmed, existingRecipes)
      if (parsed != null) {
        val baseRecipe = parsed.first
        var importedCopy = baseRecipe.copy(
          id = if (existingRecipes.any { it.id == baseRecipe.id }) "qr_${UUID.randomUUID().toString().take(8)}" else baseRecipe.id,
          tags = (baseRecipe.tags + "QR Card").distinct(),
          notes = baseRecipe.notes.ifBlank { "Imported via 47.6 mm Recipe Card QR scan." }
        )
        var photoWarning: String? = null
        if (context != null && importedCopy.photoUri.isBlank() && importedCopy.syncedPhotoData.isBlank()) {
          onProgress?.invoke("Generating exact dish photo for '${importedCopy.title}'...")
          val (enriched, warning) = RecipeMediaPipeline.attachExactPhotoToRecipe(
            context = context,
            recipe = importedCopy,
            allowAiGeneration = true
          )
          importedCopy = enriched
          photoWarning = warning
        }
        return ImportedRecipeResult(
          recipe = importedCopy,
          source = RecipeImportSource.QR_CARD,
          sourceReference = trimmed,
          statusNote = "Decoded FamilyOS 47.6 mm QR Recipe Card (${importedCopy.title})",
          photoWarning = photoWarning
        )
      }
    }

    if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
      val urlResult = importFromUrl(
        urlInput = trimmed,
        defaultCardStyle = defaultCardStyle,
        context = context,
        onProgress = onProgress
      )
      return urlResult.copy(
        source = RecipeImportSource.QR_CARD,
        statusNote = "Scanned Web QR Code → ${urlResult.statusNote}"
      )
    }

    val textResult = importFromRawText(
      rawText = trimmed,
      sourceType = RecipeImportSource.QR_CARD,
      defaultCardStyle = defaultCardStyle,
      context = context,
      onProgress = onProgress
    )
    return textResult.copy(
      sourceReference = trimmed.take(80),
      statusNote = "Decoded Text Recipe QR Card (${textResult.recipe.title})"
    )
  }

  /**
   * 2. Imports a recipe from a YouTube Video URL, Samsung Food URL, or Food Recipe Website URL.
   * Extracts embedded Schema.org/Recipe JSON-LD, OpenGraph tags, or YouTube oEmbed metadata,
   * and normalizes with Firebase AI Logic (`gemini-3.8-flash`) with Schema.org fallback.
   */
  suspend fun importFromUrl(
    urlInput: String,
    defaultCardStyle: MealBoardCardStyle = MealBoardCardStyle(),
    sourceOverride: RecipeImportSource? = null,
    context: Context? = null,
    onProgress: ((String) -> Unit)? = null
  ): ImportedRecipeResult {
    val cleanUrl = urlInput.trim()
    val isYouTube = isYouTubeUrl(cleanUrl)
    val isSamsung = isSamsungFoodUrl(cleanUrl)
    val sourceType = sourceOverride ?: when {
      isSamsung -> RecipeImportSource.SAMSUNG_FOOD
      isYouTube -> RecipeImportSource.YOUTUBE
      else -> RecipeImportSource.WEBSITE
    }
    val remotePhotoSource = if (sourceType == RecipeImportSource.SAMSUNG_FOOD) {
      RecipePhotoSource.SAMSUNG_FOOD
    } else {
      RecipePhotoSource.WEB_LINK
    }

    onProgress?.invoke("Fetching recipe details & dish photo from ${sourceType.badgeLabel}...")
    val fetchedMeta = withContext(Dispatchers.IO) {
      fetchUrlMetadataAndRecipeContent(cleanUrl, isYouTube)
    }

    // If the website or Samsung Food page has Schema.org/Recipe JSON-LD, parse it first
    val jsonLdRecipe = fetchedMeta.jsonLdRecipeObject?.let {
      parseSchemaOrgRecipeJsonLd(it, cleanUrl, sourceType, defaultCardStyle, fetchedMeta.imageUrl)
    }
    val resolvedRemoteImageUrl = fetchedMeta.imageUrl.ifBlank { jsonLdRecipe?.photoUri.orEmpty() }

    val aiPrompt = buildString {
      appendLine("Extract a complete, accurate culinary recipe from this ${sourceType.displayName} source.")
      appendLine("Source URL: $cleanUrl")
      if (fetchedMeta.title.isNotBlank()) appendLine("Page/Video Title: ${fetchedMeta.title}")
      if (fetchedMeta.author.isNotBlank()) appendLine("Channel/Creator: ${fetchedMeta.author}")
      if (fetchedMeta.description.isNotBlank()) appendLine("Description/Transcript: ${fetchedMeta.description.take(4000)}")
      if (fetchedMeta.bodyExcerpt.isNotBlank()) appendLine("Page Content Excerpt: ${fetchedMeta.bodyExcerpt.take(5000)}")
      if (jsonLdRecipe != null) {
        appendLine("Detected Structured Title: ${jsonLdRecipe.title}")
        appendLine(
          "Detected Ingredients: ${
            jsonLdRecipe.ingredients.joinToString("; ") { "${it.amount} ${it.unit} ${it.name}" }
          }"
        )
        appendLine("Detected Steps: ${jsonLdRecipe.instructions.joinToString(" | ")}")
      }
      appendLine("Provide realistic ingredient quantities, clear cooking steps, difficulty, estimated cost in cents, and macros per serving.")
    }

    suspend fun finalizeWithExactPhoto(baseRecipe: Recipe, baseNote: String): ImportedRecipeResult {
      if (context == null) {
        val withUrl = if (resolvedRemoteImageUrl.isNotBlank() && baseRecipe.photoUri.isBlank()) {
          baseRecipe.copy(
            photoUri = resolvedRemoteImageUrl,
            photoFileName = RecipeMediaPipeline.buildRecipePhotoFileName(baseRecipe.title, baseRecipe.id),
            photoSource = remotePhotoSource
          )
        } else {
          baseRecipe
        }
        return ImportedRecipeResult(
          recipe = withUrl,
          source = sourceType,
          sourceReference = cleanUrl,
          statusNote = baseNote
        )
      }
      onProgress?.invoke(
        if (resolvedRemoteImageUrl.isNotBlank()) {
          "Saving exact dish photo as '${RecipeMediaPipeline.buildRecipePhotoFileName(baseRecipe.title, baseRecipe.id)}'..."
        } else {
          "Generating exact AI dish photo for '${baseRecipe.title}'..."
        }
      )
      val (enriched, warning) = RecipeMediaPipeline.attachExactPhotoToRecipe(
        context = context,
        recipe = baseRecipe,
        preferredRemoteImageUrl = resolvedRemoteImageUrl,
        remotePhotoSource = remotePhotoSource,
        allowAiGeneration = true
      )
      val photoLabel = RecipePhotoSource.displayLabel(enriched.photoSource)
      val finalNote = if (photoLabel.isNotBlank()) "$baseNote • $photoLabel" else baseNote
      return ImportedRecipeResult(
        recipe = enriched,
        source = sourceType,
        sourceReference = cleanUrl,
        statusNote = finalNote,
        photoWarning = warning
      )
    }

    var lastAiError: Exception? = null
    if (fetchedMeta.title.isNotBlank() || fetchedMeta.description.isNotBlank() || fetchedMeta.bodyExcerpt.isNotBlank() || jsonLdRecipe != null) {
      try {
        val jsonText = generateStructuredRecipeJson(aiPrompt)
        if (jsonText.isNotBlank()) {
          val aiRecipe = parseGeminiStructuredRecipeJson(
            jsonString = jsonText,
            sourceType = sourceType,
            sourceReference = cleanUrl,
            imageUrlOverride = resolvedRemoteImageUrl,
            defaultCardStyle = defaultCardStyle,
            requireValidContent = true
          )
          return finalizeWithExactPhoto(aiRecipe, "Extracted with Gemini AI from ${sourceType.badgeLabel}")
        }
      } catch (e: TimeoutCancellationException) {
        safeLogE("Gemini URL recipe extraction timed out for $cleanUrl", e)
        lastAiError = e
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        safeLogE("Gemini URL recipe extraction failed, checking Schema.org JSON-LD parser", e)
        lastAiError = e
      }
    }

    if (jsonLdRecipe != null) {
      return finalizeWithExactPhoto(
        jsonLdRecipe,
        "Extracted Schema.org/Recipe structured data from ${sourceType.badgeLabel}"
      )
    }

    // Check if the fetched description/body contains real parsable recipe lines
    val combinedFetchedText = buildString {
      if (fetchedMeta.title.isNotBlank()) appendLine(fetchedMeta.title)
      if (fetchedMeta.description.isNotBlank()) appendLine(fetchedMeta.description)
      if (fetchedMeta.bodyExcerpt.isNotBlank()) appendLine(fetchedMeta.bodyExcerpt)
    }.trim()
    if (combinedFetchedText.isNotBlank()) {
      val parsedCandidate = parseRawRecipeTextDeterministic(
        rawText = combinedFetchedText,
        sourceType = sourceType,
        defaultCardStyle = defaultCardStyle,
        allowPlaceholderFallback = false
      )
      if (parsedCandidate != null) {
        return finalizeWithExactPhoto(
          parsedCandidate,
          "Extracted recipe details from ${sourceType.badgeLabel}"
        )
      }
    }

    if (lastAiError != null) {
      throw IllegalStateException(formatAiErrorMessage("extract recipe from ${sourceType.badgeLabel}", lastAiError), lastAiError)
    }
    throw IllegalStateException(
      "Could not fetch recipe ingredients or instructions from $cleanUrl. Check your connection or copy and paste the recipe text."
    )
  }

  /**
   * 3. Detects and extracts one or multiple recipes + cooking instructions + dish photo regions
   * from an imported PDF using Firebase AI Logic multimodal PDF processing, then auto-crops
   * each exact dish photo (or generates an exact AI dish photo when the PDF has none).
   */
  suspend fun extractRecipesFromPdf(
    pdfBytes: ByteArray,
    fileName: String = "recipe.pdf",
    defaultCardStyle: MealBoardCardStyle = MealBoardCardStyle(),
    familyMembers: List<FamilyMember> = emptyList(),
    context: Context? = null,
    onProgress: ((String) -> Unit)? = null
  ): PdfRecipeExtractionResult {
    if (pdfBytes.isEmpty()) {
      throw IllegalArgumentException("The selected PDF file '$fileName' is empty.")
    }
    if (pdfBytes.size > MAX_INLINE_PDF_BYTES) {
      val mb = pdfBytes.size / (1024 * 1024)
      throw IllegalArgumentException("PDF '$fileName' is too large ($mb MB). Keep PDFs under 20 MB for AI extraction.")
    }

    onProgress?.invoke("Scanning '$fileName' for recipes, ingredients, steps & dish photos...")
    val requestContent = content {
      inlineData(pdfBytes, "application/pdf")
      text(
        buildString {
          appendLine("Inspect this imported PDF document ('$fileName') and detect every culinary recipe inside it.")
          appendLine("The PDF may contain a single recipe card/sheet or multiple recipes across pages, including scanned images or columns.")
          appendLine("For EACH distinct recipe found, extract into the 'recipes' array:")
          appendLine("- complete title and concise description")
          appendLine("- structured ingredients with numeric 'amount', measurement 'unit', and 'name'")
          appendLine("- complete sequential step-by-step cooking 'instructions' in reading order")
          appendLine("- prepTimeMinutes, cookTimeMinutes, servings, difficulty (Easy/Medium/Hard), estimatedCostCents, and nutrition per serving")
          appendLine("- if the PDF contains a photograph of that finished dish, set 'photoPageNumber' (1-based page number) and 'photoBox' with tight integer coordinates {ymin, xmin, ymax, xmax} on a 0..1000 scale around ONLY the food photograph (exclude headings, margins, and recipe text). If there is no dish photograph for a recipe, omit 'photoPageNumber' and 'photoBox'.")
          appendLine("Do not invent recipes that are not present in the PDF; if no recipes exist in the document, return an empty 'recipes' array.")
        }
      )
    }

    val jsonText = try {
      generatePdfRecipesJson(requestContent)
    } catch (e: TimeoutCancellationException) {
      safeLogE("Gemini PDF recipe extraction timed out for $fileName", e)
      throw IllegalStateException("PDF extraction timed out after 60 seconds. Try a smaller PDF or tap Retry.", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      safeLogE("Gemini PDF recipe extraction failed for $fileName", e)
      throw IllegalStateException(formatAiErrorMessage("extract recipes from PDF", e), e)
    }

    if (jsonText.isBlank()) {
      throw IllegalStateException("Gemini AI returned an empty response while reading '$fileName'. Please tap Retry.")
    }

    val (summary, extractedWithRegions) = try {
      parseGeminiPdfRecipesWithRegions(
        jsonString = jsonText,
        fileName = fileName,
        defaultCardStyle = defaultCardStyle
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      safeLogE("Failed to parse Gemini PDF extraction JSON: $jsonText", e)
      throw IllegalStateException("Could not read structured recipes from the AI output. Please tap Retry.", e)
    }

    if (extractedWithRegions.isEmpty()) {
      throw IllegalStateException(
        "No recipes or cooking instructions were detected inside '$fileName'. Make sure the PDF contains recipe ingredients or steps."
      )
    }

    var croppedCount = 0
    var aiGeneratedCount = 0
    val photoWarnings = mutableListOf<String>()

    val finalRecipes = if (context != null) {
      extractedWithRegions.mapIndexed { idx, (recipe, region) ->
        val progressLabel = if (region != null && region.isValid()) {
          "Cropping exact dish photo for '${recipe.title}' (${idx + 1}/${extractedWithRegions.size})..."
        } else {
          "Generating exact AI dish photo for '${recipe.title}' (${idx + 1}/${extractedWithRegions.size})..."
        }
        onProgress?.invoke(progressLabel)
        val (enriched, warning) = RecipeMediaPipeline.attachExactPhotoToRecipe(
          context = context,
          recipe = recipe,
          pdfBytes = pdfBytes,
          pdfPhotoRegion = region,
          allowAiGeneration = true
        )
        when (enriched.photoSource) {
          RecipePhotoSource.PDF_CROP -> croppedCount++
          RecipePhotoSource.AI_GENERATED -> aiGeneratedCount++
        }
        if (!warning.isNullOrBlank()) photoWarnings.add(warning)
        enriched
      }
    } else {
      extractedWithRegions.map { it.first }
    }

    val allergyHits = if (familyMembers.isNotEmpty()) {
      finalRecipes.count { AllergySentinel.checkRecipe(it, familyMembers).hasConflict }
    } else 0

    val statusNote = buildString {
      append(
        if (finalRecipes.size == 1) "Detected & extracted 1 recipe from $fileName via Gemini AI"
        else "Detected & extracted ${finalRecipes.size} recipes from $fileName via Gemini AI"
      )
      if (croppedCount > 0) append(" • $croppedCount cropped from PDF")
      if (aiGeneratedCount > 0) append(" • $aiGeneratedCount AI dish photo${if (aiGeneratedCount > 1) "s" else ""}")
      if (allergyHits > 0) {
        append(" • ⚠️ Allergy alert on $allergyHits recipe(s)")
      }
    }

    return PdfRecipeExtractionResult(
      recipes = finalRecipes,
      documentSummary = summary,
      fileName = fileName,
      statusNote = statusNote,
      photoWarning = photoWarnings.firstOrNull()
    )
  }

  /**
   * 4. Imports a recipe from Samsung Food:
   * - Accepts Samsung Food links (`app.samsungfood.com`, `samsungfood.com`, `whi.sk`)
   * - Accepts Android Share Sheet payloads containing title + Samsung Food link
   * - Accepts copied Samsung Food recipe text / ingredients & steps
   */
  suspend fun importFromSamsungFood(
    rawInput: String,
    defaultCardStyle: MealBoardCardStyle = MealBoardCardStyle(),
    context: Context? = null,
    onProgress: ((String) -> Unit)? = null
  ): ImportedRecipeResult {
    val trimmed = rawInput.trim()
    if (trimmed.isBlank()) {
      throw IllegalArgumentException("Paste a Samsung Food link, shared note, or recipe text to import.")
    }

    val extractedUrl = extractSamsungFoodUrl(trimmed)
    if (extractedUrl != null) {
      return try {
        importFromUrl(
          urlInput = extractedUrl,
          defaultCardStyle = defaultCardStyle,
          sourceOverride = RecipeImportSource.SAMSUNG_FOOD,
          context = context,
          onProgress = onProgress
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        // If Samsung Food Share Sheet included full recipe lines alongside the URL, parse that text
        val nonUrlLines = trimmed.lines().filterNot { it.contains(extractedUrl, ignoreCase = true) }.joinToString("\n").trim()
        if (nonUrlLines.lines().count { it.isNotBlank() } >= 3) {
          importFromRawText(
            rawText = nonUrlLines,
            sourceType = RecipeImportSource.SAMSUNG_FOOD,
            defaultCardStyle = defaultCardStyle,
            context = context,
            onProgress = onProgress
          )
        } else {
          throw e
        }
      }
    }

    return importFromRawText(
      rawText = trimmed,
      sourceType = RecipeImportSource.SAMSUNG_FOOD,
      defaultCardStyle = defaultCardStyle,
      context = context,
      onProgress = onProgress
    )
  }

  private fun formatAiErrorMessage(actionLabel: String, error: Throwable): String {
    val raw = error.localizedMessage ?: error.message ?: "Unknown AI error"
    val lower = raw.lowercase(Locale.ROOT)
    return when {
      lower.contains("403") || lower.contains("app check") || lower.contains("appcheck") || lower.contains("attestation") ->
        "Firebase AI App Check verification failed (403). Please reopen the app or tap Retry ($raw)."
      lower.contains("unknownhost") || lower.contains("unable to resolve host") ||
        lower.contains("failed to connect") || lower.contains("network") || lower.contains("offline") ->
        "No internet connection to reach Gemini AI. Connect to the network and tap Retry."
      lower.contains("quota") || lower.contains("429") || lower.contains("resource_exhausted") ->
        "Gemini AI rate limit reached. Wait a few seconds and tap Retry."
      else -> "Could not $actionLabel: $raw"
    }
  }

  /**
   * 5. Imports a recipe from pasted raw text, social media captions, or kitchen notes.
   */
  suspend fun importFromRawText(
    rawText: String,
    sourceType: RecipeImportSource = RecipeImportSource.PASTED_TEXT,
    defaultCardStyle: MealBoardCardStyle = MealBoardCardStyle(),
    context: Context? = null,
    onProgress: ((String) -> Unit)? = null
  ): ImportedRecipeResult {
    val cleanText = rawText.trim()
    val prompt = buildString {
      appendLine("Parse and structure the following raw recipe text/notes into a complete recipe:")
      appendLine(cleanText.take(4000))
    }

    var parsedRecipe: Recipe? = null
    var baseNote = ""

    try {
      onProgress?.invoke("Structuring recipe ingredients & steps with Gemini AI...")
      val jsonText = generateStructuredRecipeJson(prompt)
      if (jsonText.isNotBlank()) {
        parsedRecipe = parseGeminiStructuredRecipeJson(
          jsonString = jsonText,
          sourceType = sourceType,
          sourceReference = "Pasted Text Note",
          imageUrlOverride = "",
          defaultCardStyle = defaultCardStyle
        )
        baseNote = "Structured from pasted recipe text with Gemini AI"
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      safeLogE("Gemini text parsing fallback to deterministic line parser", e)
    }

    if (parsedRecipe == null) {
      val fallback = parseRawRecipeTextDeterministic(
        rawText = cleanText,
        sourceType = sourceType,
        defaultCardStyle = defaultCardStyle
      )
      parsedRecipe = fallback
      baseNote = "Parsed ${fallback.ingredients.size} ingredients & ${fallback.instructions.size} steps from ${sourceType.badgeLabel}"
    }

    var photoWarning: String? = null
    if (context != null) {
      onProgress?.invoke("Generating exact AI dish photo for '${parsedRecipe.title}'...")
      val (enriched, warning) = RecipeMediaPipeline.attachExactPhotoToRecipe(
        context = context,
        recipe = parsedRecipe,
        allowAiGeneration = true
      )
      parsedRecipe = enriched
      photoWarning = warning
      val photoLabel = RecipePhotoSource.displayLabel(enriched.photoSource)
      if (photoLabel.isNotBlank()) baseNote = "$baseNote • $photoLabel"
    }

    return ImportedRecipeResult(
      recipe = parsedRecipe,
      source = sourceType,
      sourceReference = if (sourceType == RecipeImportSource.SAMSUNG_FOOD) "Samsung Food Text" else "Pasted Text",
      statusNote = baseNote,
      photoWarning = photoWarning
    )
  }

  fun isYouTubeUrl(url: String): Boolean {
    val lower = url.lowercase(Locale.ROOT)
    return lower.contains("youtube.com/") || lower.contains("youtu.be/")
  }

  fun isSamsungFoodUrl(url: String): Boolean {
    val lower = url.lowercase(Locale.ROOT)
    return lower.contains("samsungfood.com") || lower.contains("whi.sk/") || lower.endsWith("whi.sk")
  }

  fun extractSamsungFoodUrl(input: String): String? {
    val matches = Regex("""https?://[^\s<>"'\)]+""", RegexOption.IGNORE_CASE)
      .findAll(input)
      .map { it.value.trimEnd('.', ',', ';', '!', '?') }
      .toList()
    if (matches.isEmpty()) return null
    matches.firstOrNull { isSamsungFoodUrl(it) }?.let { return it }
    val trimmedLines = input.lines().map { it.trim() }.filter { it.isNotBlank() }
    if (trimmedLines.size <= 2) {
      return matches.first()
    }
    return null
  }

  /**
   * Parses raw JSON returned by Gemini when configured with [pdfRecipesJsonSchema].
   * Works identically on Android runtime and local JVM unit tests via Moshi Map adapter.
   */
  fun parseGeminiPdfRecipesJson(
    jsonString: String,
    fileName: String = "recipe.pdf",
    defaultCardStyle: MealBoardCardStyle = MealBoardCardStyle()
  ): Pair<String, List<Recipe>> {
    val (summary, pairs) = parseGeminiPdfRecipesWithRegions(jsonString, fileName, defaultCardStyle)
    return summary to pairs.map { it.first }
  }

  /**
   * Parses Gemini PDF extraction JSON while preserving optional dish photo bounding boxes
   * (`photoPageNumber` + `photoBox`) for native [android.graphics.pdf.PdfRenderer] auto-cropping.
   */
  fun parseGeminiPdfRecipesWithRegions(
    jsonString: String,
    fileName: String = "recipe.pdf",
    defaultCardStyle: MealBoardCardStyle = MealBoardCardStyle()
  ): Pair<String, List<Pair<Recipe, PdfPhotoRegion?>>> {
    val moshi = com.squareup.moshi.Moshi.Builder().build()
    val mapAdapter = moshi.adapter(Map::class.java)
    val root = mapAdapter.fromJson(jsonString) ?: emptyMap<String, Any?>()
    val summary = (root["documentSummary"] as? String)?.trim().orEmpty()
    val rawRecipes = root["recipes"] as? List<*> ?: emptyList<Any?>()
    val parsed = rawRecipes.mapIndexedNotNull { idx, item ->
      val recipeMap = item as? Map<*, *> ?: return@mapIndexedNotNull null
      runCatching {
        val recipe = parseGeminiStructuredRecipeMap(
          root = recipeMap,
          sourceType = RecipeImportSource.PDF_DOCUMENT,
          sourceReference = "$fileName#${idx + 1}",
          imageUrlOverride = "",
          defaultCardStyle = defaultCardStyle,
          requireValidContent = true
        )
        val region = parsePdfPhotoRegion(recipeMap)
        recipe to region
      }.getOrNull()
    }
    return summary to parsed
  }

  private fun parsePdfPhotoRegion(recipeMap: Map<*, *>): PdfPhotoRegion? {
    fun toInt(value: Any?): Int? = when (value) {
      is Number -> value.toInt()
      is String -> value.toDoubleOrNull()?.toInt()
      else -> null
    }
    val pageNum = toInt(recipeMap["photoPageNumber"]) ?: return null
    val box = recipeMap["photoBox"] as? Map<*, *> ?: return null
    val ymin = toInt(box["ymin"]) ?: return null
    val xmin = toInt(box["xmin"]) ?: return null
    val ymax = toInt(box["ymax"]) ?: return null
    val xmax = toInt(box["xmax"]) ?: return null
    val region = PdfPhotoRegion(pageNumber = pageNum, ymin = ymin, xmin = xmin, ymax = ymax, xmax = xmax)
    return if (region.isValid()) region else null
  }

  /**
   * Parses raw JSON returned by Gemini when configured with [recipeJsonSchema].
   * Uses Moshi Map adapter so it works identically on Android runtime and local JVM unit tests.
   */
  fun parseGeminiStructuredRecipeJson(
    jsonString: String,
    sourceType: RecipeImportSource,
    sourceReference: String,
    imageUrlOverride: String = "",
    defaultCardStyle: MealBoardCardStyle = MealBoardCardStyle(),
    requireValidContent: Boolean = false
  ): Recipe {
    val moshi = com.squareup.moshi.Moshi.Builder().build()
    val mapAdapter = moshi.adapter(Map::class.java)
    val root = mapAdapter.fromJson(jsonString) ?: emptyMap<String, Any?>()
    return parseGeminiStructuredRecipeMap(
      root = root,
      sourceType = sourceType,
      sourceReference = sourceReference,
      imageUrlOverride = imageUrlOverride,
      defaultCardStyle = defaultCardStyle,
      requireValidContent = requireValidContent
    )
  }

  private fun parseGeminiStructuredRecipeMap(
    root: Map<*, *>,
    sourceType: RecipeImportSource,
    sourceReference: String,
    imageUrlOverride: String = "",
    defaultCardStyle: MealBoardCardStyle = MealBoardCardStyle(),
    requireValidContent: Boolean = false
  ): Recipe {
    fun optString(map: Map<*, *>, key: String, fallback: String = ""): String =
      (map[key] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: fallback

    fun optDouble(map: Map<*, *>, key: String, fallback: Double): Double =
      when (val v = map[key]) {
        is Number -> v.toDouble()
        is String -> v.toDoubleOrNull() ?: fallback
        else -> fallback
      }

    fun optInt(map: Map<*, *>, key: String, fallback: Int): Int =
      optDouble(map, key, fallback.toDouble()).toInt()

    val rawTitle = optString(root, "title", "")
    if (requireValidContent && rawTitle.isBlank()) {
      throw IllegalStateException("Recipe title was missing in Gemini AI response.")
    }
    val title = rawTitle.ifBlank { "Imported Culinary Recipe" }
    val description = optString(root, "description", "Delicious homemade recipe.")
    val categoryStr = optString(root, "category", "DINNER").uppercase(Locale.ROOT)
    val category = runCatching { RecipeCategory.valueOf(categoryStr) }.getOrDefault(RecipeCategory.DINNER)
    val prepTime = optInt(root, "prepTimeMinutes", 15).coerceIn(1, 240)
    val cookTime = optInt(root, "cookTimeMinutes", 20).coerceIn(0, 360)
    val servings = optInt(root, "servings", 4).coerceIn(1, 24)
    val difficulty = optString(root, "difficulty", "Medium").let { rawDiff ->
      when (rawDiff.lowercase(Locale.ROOT)) {
        "easy" -> "Easy"
        "hard" -> "Hard"
        else -> "Medium"
      }
    }
    val estimatedCostCents = optInt(root, "estimatedCostCents", 0).coerceAtLeast(0)

    val calories = optInt(root, "caloriesPerServing", 480).coerceAtLeast(50)
    val protein = optDouble(root, "proteinGrams", 28.0).coerceAtLeast(0.0)
    val carbs = optDouble(root, "carbsGrams", 42.0).coerceAtLeast(0.0)
    val fat = optDouble(root, "fatGrams", 18.0).coerceAtLeast(0.0)
    val fiber = optDouble(root, "fiberGrams", 6.0).coerceAtLeast(0.0)

    val ingredientsList = mutableListOf<RecipeIngredient>()
    val ingRawList = root["ingredients"] as? List<*> ?: emptyList<Any?>()
    for (item in ingRawList) {
      val obj = item as? Map<*, *> ?: continue
      val name = optString(obj, "name", "")
      if (name.isNotBlank()) {
        val amount = optDouble(obj, "amount", 1.0).let { if (it.isNaN() || it <= 0.0) 1.0 else it }
        val unit = optString(obj, "unit", "unit")
        ingredientsList.add(RecipeIngredient(name = name, amount = amount, unit = unit))
      }
    }
    if (ingredientsList.isEmpty()) {
      if (requireValidContent) {
        throw IllegalStateException("Recipe ingredients were missing in Gemini AI response.")
      }
      ingredientsList.add(RecipeIngredient("Olive Oil", 2.0, "tbsp"))
      ingredientsList.add(RecipeIngredient("Garlic Cloves", 3.0, "cloves"))
    }

    val stepsList = mutableListOf<String>()
    val stepsRawList = root["instructions"] as? List<*> ?: emptyList<Any?>()
    for (item in stepsRawList) {
      val step = (item as? String)?.trim().orEmpty()
      if (step.isNotBlank()) {
        stepsList.add(step.replace(Regex("^\\d+[.)\\s]+"), "").trim())
      }
    }
    if (stepsList.isEmpty()) {
      if (requireValidContent) {
        throw IllegalStateException("Cooking steps were missing in Gemini AI response.")
      }
      stepsList.add("Prepare and measure all fresh ingredients.")
      stepsList.add("Cook according to recipe timings and serve warm.")
    }

    val tagsList = mutableListOf<String>(sourceType.badgeLabel)
    val tagsRawList = root["tags"] as? List<*>
    if (tagsRawList != null) {
      for (item in tagsRawList) {
        val t = (item as? String)?.trim().orEmpty()
        if (t.isNotBlank()) tagsList.add(t)
      }
    }

    val chefNote = optString(root, "chefNote", "")
    val resolvedNote = buildString {
      if (chefNote.isNotBlank()) append(chefNote)
      else append(description)
      if (sourceReference.isNotBlank()) {
        append(" • Source: ${sourceType.badgeLabel}")
      }
    }

    val recipeId = "imp_${UUID.randomUUID().toString().take(8)}"
    val cleanImageUrl = imageUrlOverride.trim()
    val photoSource = when {
      cleanImageUrl.isBlank() -> ""
      sourceType == RecipeImportSource.SAMSUNG_FOOD -> RecipePhotoSource.SAMSUNG_FOOD
      else -> RecipePhotoSource.WEB_LINK
    }

    return Recipe(
      id = recipeId,
      title = title,
      description = description,
      category = category,
      prepTimeMinutes = prepTime,
      cookTimeMinutes = cookTime,
      servings = servings,
      difficulty = difficulty,
      estimatedCostCents = estimatedCostCents,
      ingredients = ingredientsList,
      instructions = stepsList,
      calories = calories,
      proteinGrams = protein.toInt(),
      carbsGrams = carbs.toInt(),
      fatGrams = fat.toInt(),
      fiberGrams = fiber.toInt(),
      tags = tagsList.distinct(),
      notes = resolvedNote.take(220),
      cardStyle = defaultCardStyle,
      photoUri = cleanImageUrl,
      photoFileName = if (cleanImageUrl.isNotBlank()) RecipeMediaPipeline.buildRecipePhotoFileName(title, recipeId) else "",
      photoSource = photoSource
    )
  }

  /**
   * Parses human-entered ingredient text such as:
   * - "Chicken Breasts (1.5 lbs)" -> RecipeIngredient("Chicken Breasts", 1.5, "lbs")
   * - "1.5 lbs Chicken Breasts" -> RecipeIngredient("Chicken Breasts", 1.5, "lbs")
   * - "1/2 cup Heavy Cream" -> RecipeIngredient("Heavy Cream", 0.5, "cup")
   * - "3 Eggs" -> RecipeIngredient("Eggs", 3.0, "whole")
   */
  fun parseIngredientLine(rawLine: String): RecipeIngredient? {
    val clean = rawLine.trim().removePrefix("-").removePrefix("•").removePrefix("*").trim()
    if (clean.isBlank()) return null

    fun parseQtyToken(token: String): Double {
      val trimmed = token.trim()
      if (trimmed.contains(" ") && trimmed.contains("/")) {
        val parts = trimmed.split(Regex("\\s+"), limit = 2)
        val whole = parts.getOrNull(0)?.toDoubleOrNull() ?: 0.0
        val frac = parseQtyToken(parts.getOrNull(1).orEmpty())
        return (whole + frac).takeIf { it > 0.0 } ?: 1.0
      }
      if (trimmed.contains("/")) {
        val fracParts = trimmed.split("/")
        val num = fracParts.getOrNull(0)?.toDoubleOrNull() ?: 1.0
        val den = fracParts.getOrNull(1)?.toDoubleOrNull() ?: 1.0
        return if (den != 0.0) ((num / den) * 100.0).toInt() / 100.0 else 1.0
      }
      return trimmed.toDoubleOrNull() ?: 1.0
    }

    // Pattern 1: "Name (qty unit)" e.g., "Chicken Breasts (1.5 lbs)" or "Broccoli (1 head)"
    val parenRegex = Regex("""^(.+?)\s*\((\d+\s+\d+/\d+|\d+/\d+|\d+(?:\.\d+)?)\s*([^)]*)\)\s*$""")
    parenRegex.find(clean)?.let { m ->
      val name = m.groupValues[1].trim()
      val amount = parseQtyToken(m.groupValues[2]).coerceAtLeast(0.01)
      val unit = m.groupValues[3].trim().ifBlank { "unit" }
      if (name.isNotBlank()) {
        return RecipeIngredient(name = name, amount = amount, unit = unit)
      }
    }

    // Pattern 2: "qty unit Name" e.g., "1.5 lbs Chicken Breasts" or "2 tbsp Olive Oil" or "3 Eggs"
    val leadingQtyRegex = Regex("""^(\d+\s+\d+/\d+|\d+/\d+|\d+(?:\.\d+)?)\s+(.+)$""")
    leadingQtyRegex.find(clean)?.let { m ->
      val amount = parseQtyToken(m.groupValues[1]).coerceAtLeast(0.01)
      val fullRest = m.groupValues[2].trim()
      val tokens = fullRest.split(Regex("\\s+"), limit = 2)
      val maybeUnit = tokens.getOrNull(0).orEmpty().trim()
      val rest = tokens.getOrNull(1).orEmpty().trim()
      val knownUnits = setOf(
        "g", "kg", "mg", "oz", "lb", "lbs", "pound", "pounds",
        "ml", "l", "liter", "liters", "tsp", "teaspoon", "teaspoons",
        "tbsp", "tablespoon", "tablespoons", "cup", "cups", "pt", "pint", "pints",
        "qt", "quart", "quarts", "gal", "gallon", "gallons", "fl",
        "clove", "cloves", "can", "cans", "head", "heads", "bunch", "bunches",
        "slice", "slices", "piece", "pieces", "pc", "pcs", "whole", "unit", "units",
        "pinch", "dash", "stalk", "stalks", "fillet", "fillets", "bag", "bags", "package", "pkg"
      )
      return if (maybeUnit.isNotBlank() && rest.isNotBlank() && knownUnits.contains(maybeUnit.lowercase(Locale.ROOT))) {
        RecipeIngredient(name = rest.removePrefix("of ").trim(), amount = amount, unit = maybeUnit)
      } else {
        RecipeIngredient(name = fullRest.ifBlank { clean }, amount = amount, unit = "whole")
      }
    }

    return RecipeIngredient(name = clean, amount = 1.0, unit = "unit")
  }

  /**
   * Deterministic parser for raw pasted recipe text (ingredients + steps).
   */
  fun parseRawRecipeTextDeterministic(
    rawText: String,
    sourceType: RecipeImportSource = RecipeImportSource.PASTED_TEXT,
    defaultCardStyle: MealBoardCardStyle = MealBoardCardStyle()
  ): Recipe {
    return buildDeterministicRecipeFromText(
      rawText = rawText,
      sourceType = sourceType,
      defaultCardStyle = defaultCardStyle,
      returnNullIfEmpty = false
    ) ?: Recipe(
      id = "imp_${UUID.randomUUID().toString().take(8)}",
      title = "Imported Kitchen Recipe",
      description = "Imported via ${sourceType.badgeLabel}",
      category = RecipeCategory.DINNER,
      prepTimeMinutes = 15,
      cookTimeMinutes = 25,
      servings = 4,
      difficulty = "Medium",
      estimatedCostCents = 1400,
      ingredients = listOf(RecipeIngredient("Fresh Main Ingredient", 1.0, "unit")),
      instructions = listOf("Prepare ingredients and cook to taste."),
      cardStyle = defaultCardStyle
    )
  }

  private fun parseRawRecipeTextDeterministic(
    rawText: String,
    sourceType: RecipeImportSource,
    defaultCardStyle: MealBoardCardStyle,
    allowPlaceholderFallback: Boolean
  ): Recipe? = buildDeterministicRecipeFromText(
    rawText = rawText,
    sourceType = sourceType,
    defaultCardStyle = defaultCardStyle,
    returnNullIfEmpty = !allowPlaceholderFallback
  )

  private fun buildDeterministicRecipeFromText(
    rawText: String,
    sourceType: RecipeImportSource,
    defaultCardStyle: MealBoardCardStyle,
    returnNullIfEmpty: Boolean
  ): Recipe? {
    val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
    val title = lines.firstOrNull()
      ?.removePrefix("#")
      ?.removePrefix("Recipe:")
      ?.trim()
      ?.take(60)
      ?: "Imported Kitchen Recipe"

    val ingredients = mutableListOf<RecipeIngredient>()
    val instructions = mutableListOf<String>()
    var inStepsSection = false

    val qtyRegex = Regex("""^(\d+(?:\.\d+)?|\d+/\d+)\s*([a-zA-Z]+)?\s+(.+)$""")
    val numberedStepRegex = Regex("""^(?:step\s*)?(\d+)[.):\s]+(.+)$""", RegexOption.IGNORE_CASE)

    for (line in lines.drop(1)) {
      val lower = line.lowercase(Locale.ROOT)
      if (lower.startsWith("ingredient")) {
        inStepsSection = false
        continue
      }
      if (lower.startsWith("instruction") || lower.startsWith("direction") || lower.startsWith("method") || lower.startsWith("steps")) {
        inStepsSection = true
        continue
      }

      val cleanBullet = line.removePrefix("-").removePrefix("•").removePrefix("*").trim()
      val stepMatch = numberedStepRegex.find(cleanBullet)
      if (stepMatch != null) {
        inStepsSection = true
        instructions.add(stepMatch.groupValues[2].trim())
        continue
      }

      val qtyMatch = qtyRegex.find(cleanBullet)
      if (!inStepsSection && qtyMatch != null && cleanBullet.length < 75) {
        val rawAmt = qtyMatch.groupValues[1]
        val parsedAmt = if (rawAmt.contains("/")) {
          val parts = rawAmt.split("/")
          val num = parts.getOrNull(0)?.toDoubleOrNull() ?: 1.0
          val den = parts.getOrNull(1)?.toDoubleOrNull() ?: 1.0
          if (den != 0.0) num / den else 1.0
        } else {
          rawAmt.toDoubleOrNull() ?: 1.0
        }
        val unitCandidate = qtyMatch.groupValues[2].trim().ifBlank { "unit" }
        val ingName = qtyMatch.groupValues[3].removePrefix("of ").trim()
        ingredients.add(
          RecipeIngredient(
            name = ingName.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() },
            amount = ((parsedAmt * 100).toInt()) / 100.0,
            unit = unitCandidate
          )
        )
      } else if (cleanBullet.length > 25 || inStepsSection) {
        instructions.add(cleanBullet)
      } else if (cleanBullet.isNotBlank()) {
        ingredients.add(RecipeIngredient(name = cleanBullet, amount = 1.0, unit = "item"))
      }
    }

    if (returnNullIfEmpty && ingredients.isEmpty() && instructions.isEmpty()) {
      return null
    }

    if (ingredients.isEmpty()) {
      ingredients.addAll(
        listOf(
          RecipeIngredient("Fresh Main Ingredient", 1.5, "lbs"),
          RecipeIngredient("Extra Virgin Olive Oil", 2.0, "tbsp"),
          RecipeIngredient("Minced Garlic", 3.0, "cloves"),
          RecipeIngredient("Sea Salt & Cracked Pepper", 1.0, "tsp")
        )
      )
    }
    if (instructions.isEmpty()) {
      instructions.addAll(
        listOf(
          "Prep and measure all ingredients on a clean cutting board.",
          "Heat skillet over medium-high heat and sear main ingredients until golden.",
          "Simmer with aromatics and seasonings until tender and flavorful, then plate and serve."
        )
      )
    }

    val category = inferCategoryFromTitle(title)
    return Recipe(
      id = "imp_${UUID.randomUUID().toString().take(8)}",
      title = title,
      description = "Imported from ${sourceType.displayName} with ${ingredients.size} ingredients.",
      category = category,
      prepTimeMinutes = 15,
      cookTimeMinutes = 20,
      servings = 4,
      ingredients = ingredients,
      instructions = instructions,
      calories = 460,
      proteinGrams = 26,
      carbsGrams = 38,
      fatGrams = 18,
      fiberGrams = 6,
      tags = listOf(sourceType.badgeLabel, "Imported"),
      notes = "Imported via ${sourceType.displayName}",
      cardStyle = defaultCardStyle
    )
  }

  private data class FetchedUrlMetadata(
    val title: String = "",
    val author: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val bodyExcerpt: String = "",
    val jsonLdRecipeObject: JSONObject? = null
  )

  private fun fetchUrlMetadataAndRecipeContent(url: String, isYouTube: Boolean): FetchedUrlMetadata {
    var title = ""
    var author = ""
    var description = ""
    var imageUrl = ""
    var bodyExcerpt = ""
    var jsonLdRecipe: JSONObject? = null

    try {
      if (isYouTube) {
        val oembedUrl = "https://www.youtube.com/oembed?url=${URLEncoder.encode(url, "UTF-8")}&format=json"
        val oembedJson = httpGetText(oembedUrl, timeoutMs = 6000)
        if (oembedJson.isNotBlank()) {
          val obj = JSONObject(oembedJson)
          title = obj.optString("title", "")
          author = obj.optString("author_name", "")
          imageUrl = obj.optString("thumbnail_url", "")
        }
      }

      val html = httpGetText(url, timeoutMs = 8000)
      if (html.isNotBlank()) {
        if (title.isBlank()) {
          title = extractMetaTag(html, "og:title")
            .ifBlank { extractMetaTag(html, "twitter:title") }
            .ifBlank { extractHtmlTitle(html) }
        }
        if (description.isBlank()) {
          description = extractMetaTag(html, "og:description")
            .ifBlank { extractMetaTag(html, "twitter:description") }
            .ifBlank { extractMetaTag(html, "description") }
        }
        jsonLdRecipe = extractSchemaOrgRecipeJsonLd(html)
        val jsonLdImg = jsonLdRecipe?.let { extractSchemaOrgImageUrl(it) }.orEmpty()
        if (jsonLdImg.isNotBlank()) {
          // Schema.org/Recipe image is almost always the exact dish photograph
          imageUrl = resolveAbsoluteImageUrl(url, jsonLdImg)
        }
        if (imageUrl.isBlank()) {
          val candidate = extractMetaTag(html, "og:image:secure_url")
            .ifBlank { extractMetaTag(html, "og:image") }
            .ifBlank { extractMetaTag(html, "twitter:image") }
            .ifBlank { extractMetaTag(html, "twitter:image:src") }
            .ifBlank { extractLinkImageSrc(html) }
          imageUrl = resolveAbsoluteImageUrl(url, candidate)
        }
        bodyExcerpt = html
          .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
          .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
          .replace(Regex("<[^>]+>"), " ")
          .replace(Regex("\\s+"), " ")
          .trim()
          .take(3500)
      }
    } catch (e: Exception) {
      safeLogW("Non-fatal metadata fetch exception for $url: ${e.message}")
    }

    return FetchedUrlMetadata(
      title = decodeHtmlEntities(title),
      author = decodeHtmlEntities(author),
      description = decodeHtmlEntities(description),
      imageUrl = decodeHtmlEntities(imageUrl),
      bodyExcerpt = decodeHtmlEntities(bodyExcerpt),
      jsonLdRecipeObject = jsonLdRecipe
    )
  }

  private fun httpGetText(urlString: String, timeoutMs: Int, maxRedirects: Int = 5): String {
    var currentUrl = urlString
    repeat(maxRedirects + 1) {
      val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = timeoutMs
        readTimeout = timeoutMs
        instanceFollowRedirects = false
        setRequestProperty(
          "User-Agent",
          "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
        )
      }
      val status = conn.responseCode
      if (status in listOf(301, 302, 303, 307, 308)) {
        val location = conn.getHeaderField("Location").orEmpty()
        conn.disconnect()
        if (location.isBlank()) return ""
        currentUrl = URL(URL(currentUrl), location).toString()
      } else {
        return try {
          if (status in 200..299) {
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
              val sb = StringBuilder()
              var line: String?
              while (reader.readLine().also { line = it } != null && sb.length < 180_000) {
                sb.append(line).append('\n')
              }
              sb.toString()
            }
          } else {
            ""
          }
        } finally {
          conn.disconnect()
        }
      }
    }
    return ""
  }

  private fun extractHtmlTitle(html: String): String {
    val match = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(html)
    return match?.groupValues?.getOrNull(1)?.trim().orEmpty()
  }

  private fun extractMetaTag(html: String, propOrName: String): String {
    val escaped = Regex.escape(propOrName)
    val forward = Regex(
      """<meta[^>]+(?:property|name)=["']$escaped["'][^>]+content=["']([^"']+)["']""",
      RegexOption.IGNORE_CASE
    )
    forward.find(html)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }?.let { return it }
    val reversed = Regex(
      """<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']$escaped["']""",
      RegexOption.IGNORE_CASE
    )
    return reversed.find(html)?.groupValues?.getOrNull(1)?.trim().orEmpty()
  }

  private fun extractLinkImageSrc(html: String): String {
    val pattern = Regex(
      """<link[^>]+rel=["']image_src["'][^>]+href=["']([^"']+)["']""",
      RegexOption.IGNORE_CASE
    )
    return pattern.find(html)?.groupValues?.getOrNull(1)?.trim().orEmpty()
  }

  private fun resolveAbsoluteImageUrl(baseUrl: String, candidate: String): String {
    val clean = candidate.trim()
    if (clean.isBlank()) return ""
    return try {
      when {
        clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true) -> clean
        clean.startsWith("//") -> "https:$clean"
        else -> URL(URL(baseUrl), clean).toString()
      }
    } catch (_: Exception) {
      ""
    }
  }

  /**
   * Extracts the primary dish photograph URL from a Schema.org/Recipe JSON-LD object.
   * Handles string, array of strings, `ImageObject`, and array of `ImageObject`s.
   */
  fun extractSchemaOrgImageUrl(recipeObj: JSONObject): String {
    fun extractFromValue(value: Any?): String {
      return when (value) {
        is String -> value.trim()
        is JSONObject -> {
          value.optString("url", "")
            .ifBlank { value.optString("contentUrl", "") }
            .ifBlank { value.optString("@id", "") }
            .trim()
        }
        is JSONArray -> {
          for (i in 0 until value.length()) {
            val found = extractFromValue(value.opt(i))
            if (found.startsWith("http://", ignoreCase = true) || found.startsWith("https://", ignoreCase = true) || found.startsWith("//")) {
              return found
            }
          }
          ""
        }
        else -> ""
      }
    }
    return extractFromValue(recipeObj.opt("image"))
      .ifBlank { extractFromValue(recipeObj.opt("thumbnailUrl")) }
  }

  private fun extractSchemaOrgRecipeJsonLd(html: String): JSONObject? {
    val scriptRegex = Regex(
      """<script[^>]+type=["']application/ld\+json["'][^>]*>([\s\S]*?)</script>""",
      RegexOption.IGNORE_CASE
    )
    for (match in scriptRegex.findAll(html)) {
      val rawJson = match.groupValues.getOrNull(1)?.trim().orEmpty()
      if (rawJson.isBlank()) continue
      try {
        if (rawJson.startsWith("[")) {
          val arr = JSONArray(rawJson)
          for (i in 0 until arr.length()) {
            val found = findRecipeObjectInJson(arr.optJSONObject(i))
            if (found != null) return found
          }
        } else {
          val obj = JSONObject(rawJson)
          val found = findRecipeObjectInJson(obj)
          if (found != null) return found
        }
      } catch (_: Exception) {
        // Ignore malformed script block and check next
      }
    }
    return null
  }

  private fun findRecipeObjectInJson(obj: JSONObject?): JSONObject? {
    if (obj == null) return null
    val typeVal = obj.opt("@type")
    val isRecipe = when (typeVal) {
      is String -> typeVal.contains("Recipe", ignoreCase = true)
      is JSONArray -> (0 until typeVal.length()).any { typeVal.optString(it).contains("Recipe", ignoreCase = true) }
      else -> false
    }
    if (isRecipe) return obj

    val graph = obj.optJSONArray("@graph")
    if (graph != null) {
      for (i in 0 until graph.length()) {
        val candidate = findRecipeObjectInJson(graph.optJSONObject(i))
        if (candidate != null) return candidate
      }
    }
    return null
  }

  private fun parseSchemaOrgRecipeJsonLd(
    recipeObj: JSONObject,
    sourceUrl: String,
    sourceType: RecipeImportSource,
    defaultCardStyle: MealBoardCardStyle,
    fallbackImageUrl: String = ""
  ): Recipe? {
    val title = decodeHtmlEntities(recipeObj.optString("name", "")).trim()
    if (title.isBlank()) return null
    val description = decodeHtmlEntities(recipeObj.optString("description", "Imported from $sourceUrl")).trim()

    val ingArray = recipeObj.optJSONArray("recipeIngredient") ?: return null
    val ingredients = mutableListOf<RecipeIngredient>()
    val qtyRegex = Regex("""^(\d+(?:\.\d+)?|\d+/\d+)\s*([a-zA-Z]+)?\s+(.+)$""")
    for (i in 0 until ingArray.length()) {
      val line = decodeHtmlEntities(ingArray.optString(i, "")).trim()
      if (line.isBlank()) continue
      val m = qtyRegex.find(line)
      if (m != null) {
        val amtStr = m.groupValues[1]
        val amt = if (amtStr.contains("/")) {
          val p = amtStr.split("/")
          (p.getOrNull(0)?.toDoubleOrNull() ?: 1.0) / (p.getOrNull(1)?.toDoubleOrNull() ?: 1.0)
        } else {
          amtStr.toDoubleOrNull() ?: 1.0
        }
        val unit = m.groupValues[2].ifBlank { "unit" }
        val name = m.groupValues[3].removePrefix("of ").trim()
        ingredients.add(RecipeIngredient(name = name, amount = ((amt * 10).toInt()) / 10.0, unit = unit))
      } else {
        ingredients.add(RecipeIngredient(name = line, amount = 1.0, unit = "item"))
      }
    }
    if (ingredients.isEmpty()) return null

    val steps = mutableListOf<String>()
    val instVal = recipeObj.opt("recipeInstructions")
    when (instVal) {
      is JSONArray -> {
        for (i in 0 until instVal.length()) {
          val item = instVal.opt(i)
          when (item) {
            is String -> if (item.isNotBlank()) steps.add(decodeHtmlEntities(item).trim())
            is JSONObject -> {
              val text = item.optString("text", item.optString("name", ""))
              if (text.isNotBlank()) steps.add(decodeHtmlEntities(text).trim())
            }
          }
        }
      }
      is String -> {
        instVal.lines().map { it.trim() }.filter { it.isNotBlank() }.forEach { steps.add(decodeHtmlEntities(it)) }
      }
    }
    if (steps.isEmpty()) {
      steps.add("Prepare all ingredients and cook according to recipe instructions.")
    }

    val recipeId = "web_${UUID.randomUUID().toString().take(8)}"
    val rawImage = resolveAbsoluteImageUrl(sourceUrl, extractSchemaOrgImageUrl(recipeObj))
      .ifBlank { resolveAbsoluteImageUrl(sourceUrl, fallbackImageUrl) }
    val photoSource = when {
      rawImage.isBlank() -> ""
      sourceType == RecipeImportSource.SAMSUNG_FOOD -> RecipePhotoSource.SAMSUNG_FOOD
      else -> RecipePhotoSource.WEB_LINK
    }

    return Recipe(
      id = recipeId,
      title = title,
      description = description.take(180),
      category = inferCategoryFromTitle(title),
      prepTimeMinutes = 15,
      cookTimeMinutes = 25,
      servings = 4,
      ingredients = ingredients,
      instructions = steps,
      calories = 490,
      proteinGrams = 28,
      carbsGrams = 42,
      fatGrams = 19,
      fiberGrams = 6,
      tags = listOf(sourceType.badgeLabel, "Schema.org"),
      notes = "Imported from $sourceUrl",
      cardStyle = defaultCardStyle,
      photoUri = rawImage,
      photoFileName = if (rawImage.isNotBlank()) RecipeMediaPipeline.buildRecipePhotoFileName(title, recipeId) else "",
      photoSource = photoSource
    )
  }



  private fun inferCategoryFromTitle(text: String): RecipeCategory {
    val lower = text.lowercase(Locale.ROOT)
    return when {
      lower.contains("pancake") || lower.contains("oat") || lower.contains("egg") ||
        lower.contains("breakfast") || lower.contains("smoothie") || lower.contains("waffle") ->
        RecipeCategory.BREAKFAST
      lower.contains("salad") || lower.contains("wrap") || lower.contains("sandwich") ||
        lower.contains("lunch") || lower.contains("quinoa bowl") ->
        RecipeCategory.LUNCH
      lower.contains("cake") || lower.contains("cookie") || lower.contains("brownie") ||
        lower.contains("dessert") || lower.contains("tart") ->
        RecipeCategory.DESSERT
      lower.contains("snack") || lower.contains("dip") || lower.contains("bites") ->
        RecipeCategory.SNACK
      else -> RecipeCategory.DINNER
    }
  }

  private fun decodeHtmlEntities(input: String): String {
    return input
      .replace("&amp;", "&")
      .replace("&quot;", "\"")
      .replace("&#39;", "'")
      .replace("&apos;", "'")
      .replace("&lt;", "<")
      .replace("&gt;", ">")
  }
}
