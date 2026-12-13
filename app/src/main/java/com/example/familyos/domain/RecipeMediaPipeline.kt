package com.example.familyos.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Base64
import android.util.Log
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.RecipeIngredient
import com.example.familyos.model.RecipePhotoSource
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * Normalized 0..1000 bounding box for a dish photograph detected on a PDF page.
 */
data class PdfPhotoRegion(
  val pageNumber: Int,
  val ymin: Int,
  val xmin: Int,
  val ymax: Int,
  val xmax: Int
) {
  fun isValid(): Boolean {
    if (pageNumber < 1) return false
    val clampedYMin = ymin.coerceIn(0, 1000)
    val clampedXMin = xmin.coerceIn(0, 1000)
    val clampedYMax = ymax.coerceIn(0, 1000)
    val clampedXMax = xmax.coerceIn(0, 1000)
    val width = clampedXMax - clampedXMin
    val height = clampedYMax - clampedYMin
    // Must span at least 8% of page width & height and not be degenerate
    return width >= 80 && height >= 80
  }
}

/**
 * Output of capturing, cropping, downloading, or generating an exact recipe dish photo.
 */
data class ResolvedRecipePhoto(
  val photoUri: String,
  val photoFileName: String,
  val photoSource: String,
  val syncedPhotoData: String
)

/**
 * End-to-end media pipeline for capturing, naming, storing, syncing, and generating exact
 * recipe dish photographs from PDFs, Samsung Food, web links, user uploads, and Firebase AI Logic.
 *
 * File naming rule: every recipe image is persisted under `filesDir/recipe_photos/<recipe_slug>.jpg`
 * (e.g. "Creamy Tuscan Salmon" -> `creamy_tuscan_salmon.jpg`) and paired with a compact JPEG data URI
 * so synced family devices materialize the exact same photo locally under the same recipe filename.
 */
object RecipeMediaPipeline {

  private const val TAG = "RecipeMediaPipeline"
  private const val RECIPE_PHOTOS_DIR = "recipe_photos"
  private const val AI_IMAGE_MODEL = "gemini-nano-banana-2.1"
  private const val MAX_LOCAL_IMAGE_EDGE_PX = 1280
  private const val MAX_SYNC_IMAGE_EDGE_PX = 512
  private const val MAX_SYNC_DATA_URI_CHARS = 135_000
  private const val MAX_REMOTE_DOWNLOAD_BYTES = 8 * 1024 * 1024
  private const val AI_IMAGE_TIMEOUT_MS = 60_000L

  private val imageGenerationModel by lazy {
    Firebase.ai.generativeModel(
      modelName = AI_IMAGE_MODEL,
      generationConfig = generationConfig {
        responseModalities = listOf(ResponseModality.IMAGE)
      }
    )
  }

  /**
   * Produces a clean, deterministic, filesystem-safe `.jpg` filename derived directly from
   * the recipe or dish title (e.g. `"Grandma's Creamy Tuscan Salmon!"` -> `"grandmas_creamy_tuscan_salmon.jpg"`).
   */
  fun buildRecipePhotoFileName(title: String, fallbackId: String = ""): String {
    val normalized = Normalizer.normalize(title.trim(), Normalizer.Form.NFD)
      .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
      .replace("'", "")
      .replace("’", "")
      .lowercase(Locale.US)
      .replace(Regex("[^a-z0-9]+"), "_")
      .trim('_')
      .take(64)
      .trim('_')

    val stem = normalized.ifBlank {
      val cleanId = fallbackId.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').take(24)
      if (cleanId.isNotBlank()) "recipe_$cleanId" else "recipe_dish"
    }
    return "$stem.jpg"
  }

  fun getRecipePhotosDir(context: Context): File {
    val dir = File(context.applicationContext.filesDir, RECIPE_PHOTOS_DIR)
    if (!dir.exists()) {
      dir.mkdirs()
    }
    return dir
  }

  /**
   * Resolves the target file path for a recipe photo, ensuring the filename reflects the recipe's
   * exact name while avoiding collisions if a different recipe owns the same file.
   */
  private fun resolveRecipePhotoFile(context: Context, recipeTitle: String, recipeId: String): File {
    val dir = getRecipePhotosDir(context)
    val baseName = buildRecipePhotoFileName(recipeTitle, recipeId)
    val stem = baseName.removeSuffix(".jpg")
    val ownerPrefs = context.applicationContext.getSharedPreferences("recipe_photo_owners", Context.MODE_PRIVATE)
    val candidate = File(dir, baseName)
    val existingOwner = ownerPrefs.getString(baseName, null)
    if (recipeId.isBlank() || existingOwner == null || existingOwner == recipeId || !candidate.exists()) {
      if (recipeId.isNotBlank()) {
        ownerPrefs.edit().putString(baseName, recipeId).apply()
      }
      return candidate
    }
    // Collision with a distinct recipe that happens to have the exact same title
    for (suffix in 2..99) {
      val suffixedName = "${stem}_$suffix.jpg"
      val suffixedFile = File(dir, suffixedName)
      val suffixedOwner = ownerPrefs.getString(suffixedName, null)
      if (suffixedOwner == null || suffixedOwner == recipeId || !suffixedFile.exists()) {
        ownerPrefs.edit().putString(suffixedName, recipeId).apply()
        return suffixedFile
      }
    }
    val fallbackName = "${stem}_${recipeId.take(6).lowercase(Locale.US)}.jpg"
    ownerPrefs.edit().putString(fallbackName, recipeId).apply()
    return File(dir, fallbackName)
  }

  /**
   * Saves a [Bitmap] locally under `<recipe_name>.jpg` and produces a compact synced JPEG data URI
   * for real-time household Firestore synchronization.
   */
  fun saveRecipeBitmap(
    context: Context,
    bitmap: Bitmap,
    recipeTitle: String,
    photoSource: String,
    recipeId: String = ""
  ): ResolvedRecipePhoto {
    val targetFile = resolveRecipePhotoFile(context, recipeTitle, recipeId)
    val scaledLocal = scaleBitmapToMaxEdge(bitmap, MAX_LOCAL_IMAGE_EDGE_PX)
    try {
      FileOutputStream(targetFile).use { out ->
        scaledLocal.compress(Bitmap.CompressFormat.JPEG, 88, out)
      }
      val syncedData = encodeCompactSyncDataUri(scaledLocal)
      return ResolvedRecipePhoto(
        photoUri = Uri.fromFile(targetFile).toString(),
        photoFileName = targetFile.name,
        photoSource = photoSource,
        syncedPhotoData = syncedData
      )
    } finally {
      if (scaledLocal !== bitmap && !scaledLocal.isRecycled) {
        scaledLocal.recycle()
      }
    }
  }

  /**
   * Saves a user-selected image URI (from Android Photo Picker) under `<recipe_name>.jpg`
   * with compact household sync data.
   */
  suspend fun saveFromContentUri(
    context: Context,
    sourceUri: Uri,
    recipeTitle: String,
    recipeId: String = ""
  ): Result<ResolvedRecipePhoto> = withContext(Dispatchers.IO) {
    runCatching {
      val bytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
        ?: throw IllegalStateException("Could not read selected image.")
      val decoded = decodeSampledBitmap(bytes, MAX_LOCAL_IMAGE_EDGE_PX)
        ?: throw IllegalStateException("Selected file is not a supported image.")
      try {
        saveRecipeBitmap(
          context = context,
          bitmap = decoded,
          recipeTitle = recipeTitle,
          photoSource = RecipePhotoSource.USER_UPLOAD,
          recipeId = recipeId
        )
      } finally {
        if (!decoded.isRecycled) decoded.recycle()
      }
    }
  }

  /**
   * Materializes a recipe's `syncedPhotoData` onto local storage under its recipe-named filename
   * (`filesDir/recipe_photos/<photoFileName>`) so offline views, widgets, and printable cards on
   * every family member's device load the exact file cleanly.
   */
  fun materializeSyncedPhotoIfNeeded(context: Context, recipe: Recipe): Recipe {
    // Check if local file already exists
    if (recipe.photoUri.startsWith("file://")) {
      val existingPath = Uri.parse(recipe.photoUri).path
      if (!existingPath.isNullOrBlank() && File(existingPath).exists() && File(existingPath).length() > 0L) {
        val ensuredName = recipe.photoFileName.ifBlank { File(existingPath).name }
        return if (ensuredName != recipe.photoFileName) recipe.copy(photoFileName = ensuredName) else recipe
      }
    }

    val rawSyncData = recipe.syncedPhotoData.trim()
    if (rawSyncData.isBlank()) return recipe

    return try {
      val base64Payload = rawSyncData.substringAfter("base64,", rawSyncData)
      val bytes = Base64.decode(base64Payload, Base64.DEFAULT)
      if (bytes.size < 64) return recipe

      val dir = getRecipePhotosDir(context)
      val fileName = recipe.photoFileName.trim().ifBlank {
        buildRecipePhotoFileName(recipe.title, recipe.id)
      }
      val safeFileName = if (fileName.endsWith(".jpg", ignoreCase = true) || fileName.endsWith(".png", ignoreCase = true)) {
        fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
      } else {
        "${fileName.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.jpg"
      }
      val outFile = File(dir, safeFileName)
      if (!outFile.exists() || outFile.length() != bytes.size.toLong()) {
        FileOutputStream(outFile).use { it.write(bytes) }
      }
      recipe.copy(
        photoUri = Uri.fromFile(outFile).toString(),
        photoFileName = outFile.name
      )
    } catch (e: Exception) {
      Log.w(TAG, "Failed to materialize synced photo for ${recipe.title}: ${e.message}")
      recipe
    }
  }

  /**
   * Decodes the exact recipe dish [Bitmap] for printable recipe cards and PDF export.
   * Supports local `file://` recipe-named JPEGs, `content://` URIs, `syncedPhotoData` data URIs,
   * and remote `https://` URLs (when called on an IO dispatcher).
   */
  fun decodeRecipePhotoBitmap(
    context: Context,
    photoUri: String,
    syncedPhotoData: String = "",
    maxEdgePx: Int = 960
  ): Bitmap? {
    // 1. Local file:// URI
    if (photoUri.startsWith("file://")) {
      val path = Uri.parse(photoUri).path
      if (!path.isNullOrBlank()) {
        val file = File(path)
        if (file.exists() && file.length() > 0L) {
          decodeSampledBitmap(file.readBytes(), maxEdgePx)?.let { return it }
        }
      }
    }

    // 2. Content URI
    if (photoUri.startsWith("content://")) {
      runCatching {
        context.contentResolver.openInputStream(Uri.parse(photoUri))?.use { it.readBytes() }
          ?.let { decodeSampledBitmap(it, maxEdgePx) }
      }.getOrNull()?.let { return it }
    }

    // 3. Compact synced base64 data URI
    if (syncedPhotoData.isNotBlank()) {
      runCatching {
        val b64 = syncedPhotoData.substringAfter("base64,", syncedPhotoData)
        val bytes = Base64.decode(b64, Base64.DEFAULT)
        decodeSampledBitmap(bytes, maxEdgePx)
      }.getOrNull()?.let { return it }
    }

    // 4. Remote HTTPS URL (best-effort when caller is on background thread)
    if (photoUri.startsWith("https://", ignoreCase = true) || photoUri.startsWith("http://", ignoreCase = true)) {
      runCatching {
        val bytes = fetchImageBytes(photoUri)
        if (bytes != null) decodeSampledBitmap(bytes, maxEdgePx) else null
      }.getOrNull()?.let { return it }
    }

    return null
  }

  /**
   * Downloads a dish photo from a Samsung Food share, recipe blog, or video thumbnail URL,
   * validates that it is a real food photo (not a tracking pixel or tiny icon), and saves it
   * locally under `<recipe_name>.jpg` with compact household sync data.
   */
  suspend fun downloadAndSaveRemoteImage(
    context: Context,
    imageUrl: String,
    recipeTitle: String,
    photoSource: String,
    recipeId: String = ""
  ): ResolvedRecipePhoto? = withContext(Dispatchers.IO) {
    val cleanUrl = imageUrl.trim()
    if (!cleanUrl.startsWith("https://", ignoreCase = true) &&
      !cleanUrl.startsWith("http://", ignoreCase = true)
    ) {
      return@withContext null
    }
    try {
      val bytes = fetchImageBytes(cleanUrl) ?: return@withContext null
      val decoded = decodeSampledBitmap(bytes, MAX_LOCAL_IMAGE_EDGE_PX) ?: return@withContext null
      try {
        // Reject tiny logos, avatars, or 1x1 tracking pixels
        if (decoded.width < 110 || decoded.height < 110) {
          Log.d(TAG, "Skipping undersized remote image (${decoded.width}x${decoded.height}) for $recipeTitle")
          return@withContext null
        }
        saveRecipeBitmap(
          context = context,
          bitmap = decoded,
          recipeTitle = recipeTitle,
          photoSource = photoSource,
          recipeId = recipeId
        )
      } finally {
        if (!decoded.isRecycled) decoded.recycle()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Could not download remote recipe image for $recipeTitle: ${e.message}")
      null
    }
  }

  /**
   * Auto-crops the exact dish photograph directly from a PDF document page using Android's native
   * [PdfRenderer] and Gemini-detected normalized 0..1000 bounding box coordinates.
   */
  suspend fun cropDishPhotoFromPdf(
    context: Context,
    pdfBytes: ByteArray,
    region: PdfPhotoRegion,
    recipeTitle: String,
    recipeId: String = ""
  ): ResolvedRecipePhoto? = withContext(Dispatchers.IO) {
    if (pdfBytes.isEmpty() || !region.isValid()) return@withContext null
    val tempPdf = File(context.cacheDir, "pdf_crop_${UUID.randomUUID()}.pdf")
    var pfd: ParcelFileDescriptor? = null
    var renderer: PdfRenderer? = null
    var pageBitmap: Bitmap? = null
    var croppedBitmap: Bitmap? = null
    try {
      FileOutputStream(tempPdf).use { it.write(pdfBytes) }
      pfd = ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY)
      renderer = PdfRenderer(pfd)
      if (renderer.pageCount <= 0) return@withContext null

      val pageIndex = (region.pageNumber - 1).coerceIn(0, renderer.pageCount - 1)
      renderer.openPage(pageIndex).use { page ->
        val rawW = page.width.coerceAtLeast(1)
        val rawH = page.height.coerceAtLeast(1)
        val maxPageEdge = 1800f
        val scale = min(2.5f, maxPageEdge / max(rawW, rawH).toFloat()).coerceAtLeast(1.0f)
        val renderW = (rawW * scale).roundToInt().coerceAtLeast(100)
        val renderH = (rawH * scale).roundToInt().coerceAtLeast(100)

        val pageBmp = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
        pageBitmap = pageBmp
        val canvas = Canvas(pageBmp)
        canvas.drawColor(Color.WHITE)
        page.render(pageBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

        val left = ((region.xmin.coerceIn(0, 999) / 1000f) * renderW).roundToInt().coerceIn(0, renderW - 1)
        val top = ((region.ymin.coerceIn(0, 999) / 1000f) * renderH).roundToInt().coerceIn(0, renderH - 1)
        val right = ((region.xmax.coerceIn(1, 1000) / 1000f) * renderW).roundToInt().coerceIn(left + 1, renderW)
        val bottom = ((region.ymax.coerceIn(1, 1000) / 1000f) * renderH).roundToInt().coerceIn(top + 1, renderH)

        val cropW = right - left
        val cropH = bottom - top
        if (cropW < 80 || cropH < 80) return@withContext null

        val cropBmp = Bitmap.createBitmap(pageBmp, left, top, cropW, cropH)
        croppedBitmap = cropBmp
        if (!hasPhotographicContent(cropBmp)) {
          Log.d(TAG, "Rejected blank/text-only PDF crop for $recipeTitle")
          return@withContext null
        }

        saveRecipeBitmap(
          context = context,
          bitmap = cropBmp,
          recipeTitle = recipeTitle,
          photoSource = RecipePhotoSource.PDF_CROP,
          recipeId = recipeId
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "PDF dish crop failed for $recipeTitle: ${e.message}")
      null
    } finally {
      runCatching { croppedBitmap?.takeIf { !it.isRecycled }?.recycle() }
      runCatching { pageBitmap?.takeIf { !it.isRecycled }?.recycle() }
      runCatching { renderer?.close() }
      runCatching { pfd?.close() }
      runCatching { tempPdf.delete() }
    }
  }

  /**
   * Generates a photorealistic dish photograph matching the exact recipe title and ingredients
   * using Firebase AI Logic (`gemini-nano-banana-2.1`).
   *
   * Never returns mock or synthetic fallback artwork on error — failures are returned cleanly so
   * the UI can surface the authentic status and offer a one-tap retry or photo picker.
   */
  suspend fun generateExactDishPhoto(
    context: Context,
    recipeTitle: String,
    description: String = "",
    ingredients: List<RecipeIngredient> = emptyList(),
    category: RecipeCategory = RecipeCategory.DINNER,
    recipeId: String = ""
  ): Result<ResolvedRecipePhoto> = withContext(Dispatchers.IO) {
    val cleanTitle = recipeTitle.trim().ifBlank { "Homemade Dish" }
    val keyIngredients = ingredients
      .map { it.name.trim() }
      .filter { it.isNotBlank() }
      .distinct()
      .take(8)
      .joinToString(", ")

    val prompt = buildString {
      append("Create a single high-resolution, appetizing editorial food photograph of the exact finished dish: ")
      append("\"$cleanTitle\". ")
      if (description.isNotBlank()) {
        append("Dish details: ${description.trim().take(240)}. ")
      }
      if (keyIngredients.isNotBlank()) {
        append("Visible key ingredients and garnishes should authentically match: $keyIngredients. ")
      }
      append("Category style: ${category.displayName}. ")
      append("Shot from a flattering 45-degree angle on warm ceramic tableware over a natural wood or linen kitchen table, ")
      append("soft natural window daylight, shallow depth of field, rich realistic textures, restaurant cookbook quality. ")
      append("Strictly no text, no recipe titles, no labels, no watermarks, no logos, and no split collages.")
    }

    try {
      val response = withTimeout(AI_IMAGE_TIMEOUT_MS) {
        imageGenerationModel.generateContent(prompt)
      }
      val generatedBitmap = response.candidates.firstOrNull()?.content?.parts
        ?.filterIsInstance<ImagePart>()
        ?.firstOrNull()
        ?.image

      if (generatedBitmap == null) {
        val reason = response.candidates.firstOrNull()?.finishReason?.name ?: "NO_IMAGE_PART"
        return@withContext Result.failure(
          IllegalStateException("AI dish photo model returned no image ($reason). Tap Retry to try again.")
        )
      }

      try {
        val saved = saveRecipeBitmap(
          context = context,
          bitmap = generatedBitmap,
          recipeTitle = cleanTitle,
          photoSource = RecipePhotoSource.AI_GENERATED,
          recipeId = recipeId
        )
        Result.success(saved)
      } finally {
        if (!generatedBitmap.isRecycled) generatedBitmap.recycle()
      }
    } catch (e: TimeoutCancellationException) {
      Log.w(TAG, "AI dish photo generation timed out for $cleanTitle", e)
      Result.failure(
        IllegalStateException("AI dish photo generation timed out for \"$cleanTitle\". Tap Retry to try again.")
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "AI dish photo generation failed for $cleanTitle", e)
      Result.failure(
        IllegalStateException(
          "Could not generate AI dish photo for \"$cleanTitle\": ${e.localizedMessage ?: "service unavailable"}."
        )
      )
    }
  }

  /**
   * Unified source-first exact recipe photo orchestrator:
   * 1. Auto-crops the dish photo from PDF bytes if a valid [PdfPhotoRegion] was detected.
   * 2. Downloads & locally saves the exact dish photo from [preferredRemoteImageUrl] (Samsung Food / link).
   * 3. Falls back to generating an exact photorealistic dish photo via Firebase AI Logic from the recipe name & ingredients.
   *
   * Returns the enriched [Recipe] plus an optional non-fatal warning message if photo capture/generation failed.
   */
  suspend fun attachExactPhotoToRecipe(
    context: Context,
    recipe: Recipe,
    preferredRemoteImageUrl: String? = null,
    remotePhotoSource: String = RecipePhotoSource.WEB_LINK,
    pdfBytes: ByteArray? = null,
    pdfPhotoRegion: PdfPhotoRegion? = null,
    allowAiGeneration: Boolean = true
  ): Pair<Recipe, String?> {
    // 1. PDF auto-crop priority
    if (pdfBytes != null && pdfPhotoRegion != null && pdfPhotoRegion.isValid()) {
      val cropped = cropDishPhotoFromPdf(
        context = context,
        pdfBytes = pdfBytes,
        region = pdfPhotoRegion,
        recipeTitle = recipe.title,
        recipeId = recipe.id
      )
      if (cropped != null) {
        return applyResolvedPhoto(recipe, cropped) to null
      }
    }

    // 2. Embedded / web / Samsung Food exact image priority
    val cleanRemoteUrl = preferredRemoteImageUrl?.trim().orEmpty()
    if (cleanRemoteUrl.startsWith("http://", ignoreCase = true) ||
      cleanRemoteUrl.startsWith("https://", ignoreCase = true)
    ) {
      val downloaded = downloadAndSaveRemoteImage(
        context = context,
        imageUrl = cleanRemoteUrl,
        recipeTitle = recipe.title,
        photoSource = remotePhotoSource,
        recipeId = recipe.id
      )
      if (downloaded != null) {
        return applyResolvedPhoto(recipe, downloaded) to null
      }
    }

    // 3. AI exact dish photo generation when source has no usable embedded dish photo
    if (allowAiGeneration) {
      val aiResult = generateExactDishPhoto(
        context = context,
        recipeTitle = recipe.title,
        description = recipe.description,
        ingredients = recipe.ingredients,
        category = recipe.category,
        recipeId = recipe.id
      )
      val generated = aiResult.getOrNull()
      if (generated != null) {
        return applyResolvedPhoto(recipe, generated) to null
      }
      val errMsg = aiResult.exceptionOrNull()?.message
      // If we still had a direct remote URL (even if download blocked), keep it on photoUri for Coil
      val fallbackRecipe = if (cleanRemoteUrl.isNotBlank()) {
        recipe.copy(
          photoUri = cleanRemoteUrl,
          photoFileName = buildRecipePhotoFileName(recipe.title, recipe.id),
          photoSource = remotePhotoSource
        )
      } else {
        recipe
      }
      return fallbackRecipe to errMsg
    }

    val finalRecipe = if (cleanRemoteUrl.isNotBlank()) {
      recipe.copy(
        photoUri = cleanRemoteUrl,
        photoFileName = buildRecipePhotoFileName(recipe.title, recipe.id),
        photoSource = remotePhotoSource
      )
    } else {
      recipe
    }
    return finalRecipe to null
  }

  fun applyResolvedPhoto(recipe: Recipe, resolved: ResolvedRecipePhoto): Recipe {
    return recipe.copy(
      photoUri = resolved.photoUri,
      photoFileName = resolved.photoFileName,
      photoSource = resolved.photoSource,
      syncedPhotoData = resolved.syncedPhotoData
    )
  }

  private fun fetchImageBytes(urlString: String): ByteArray? {
    var currentUrl = urlString
    var redirects = 0
    while (redirects < 4) {
      val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 15_000
        instanceFollowRedirects = false
        setRequestProperty(
          "User-Agent",
          "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36"
        )
        setRequestProperty("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
      }
      try {
        val code = conn.responseCode
        if (code in 300..399) {
          val location = conn.getHeaderField("Location") ?: return null
          currentUrl = URL(URL(currentUrl), location).toString()
          redirects++
          continue
        }
        if (code !in 200..299) return null
        val contentType = conn.contentType.orEmpty().lowercase(Locale.US)
        if (contentType.isNotBlank() && contentType.contains("text/html")) return null
        val out = ByteArrayOutputStream()
        conn.inputStream.use { input ->
          val buffer = ByteArray(16 * 1024)
          var total = 0
          while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > MAX_REMOTE_DOWNLOAD_BYTES) return null
            out.write(buffer, 0, read)
          }
        }
        return out.toByteArray()
      } finally {
        conn.disconnect()
      }
    }
    return null
  }

  private fun decodeSampledBitmap(bytes: ByteArray, maxEdgePx: Int): Bitmap? {
    if (bytes.isEmpty()) return null
    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
    val rawW = boundsOpts.outWidth
    val rawH = boundsOpts.outHeight
    if (rawW <= 0 || rawH <= 0) return null

    var inSampleSize = 1
    while (max(rawW / inSampleSize, rawH / inSampleSize) > maxEdgePx * 2) {
      inSampleSize *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply {
      this.inSampleSize = inSampleSize
      inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
  }

  private fun scaleBitmapToMaxEdge(bitmap: Bitmap, maxEdgePx: Int): Bitmap {
    val maxDim = max(bitmap.width, bitmap.height)
    if (maxDim <= maxEdgePx) return bitmap
    val scale = maxEdgePx.toFloat() / maxDim.toFloat()
    val newW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
    val newH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
  }

  private fun encodeCompactSyncDataUri(bitmap: Bitmap): String {
    val steps = listOf(
      MAX_SYNC_IMAGE_EDGE_PX to 74,
      MAX_SYNC_IMAGE_EDGE_PX to 60,
      400 to 58,
      320 to 52
    )
    for ((edge, quality) in steps) {
      val scaled = scaleBitmapToMaxEdge(bitmap, edge)
      try {
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        val dataUri = "data:image/jpeg;base64,$b64"
        if (dataUri.length <= MAX_SYNC_DATA_URI_CHARS) {
          return dataUri
        }
      } finally {
        if (scaled !== bitmap && !scaled.isRecycled) {
          scaled.recycle()
        }
      }
    }
    return ""
  }

  /**
   * Quick heuristic confirming a cropped PDF region contains rich photographic color/contrast
   * rather than pure white margins or plain monochrome text.
   */
  private fun hasPhotographicContent(bitmap: Bitmap): Boolean {
    val grid = 12
    val stepX = max(1, bitmap.width / grid)
    val stepY = max(1, bitmap.height / grid)
    var totalSamples = 0
    var nonWhiteSamples = 0
    var colorfulSamples = 0
    var y = stepY / 2
    while (y < bitmap.height) {
      var x = stepX / 2
      while (x < bitmap.width) {
        val px = bitmap.getPixel(x, y)
        val r = Color.red(px)
        val g = Color.green(px)
        val b = Color.blue(px)
        totalSamples++
        if (r < 242 || g < 242 || b < 242) {
          nonWhiteSamples++
        }
        val chroma = max(r, max(g, b)) - min(r, min(g, b))
        if (chroma >= 18) {
          colorfulSamples++
        }
        x += stepX
      }
      y += stepY
    }
    if (totalSamples == 0) return false
    val nonWhiteRatio = nonWhiteSamples.toFloat() / totalSamples.toFloat()
    val colorfulRatio = colorfulSamples.toFloat() / totalSamples.toFloat()
    // Reject mostly blank crops (< 20% non-white) or pure monochrome black-on-white text blocks
    return nonWhiteRatio >= 0.20f && (colorfulRatio >= 0.12f || abs(nonWhiteRatio - 0.5f) < 0.35f)
  }
}
