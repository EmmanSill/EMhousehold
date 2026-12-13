package com.example.familyos.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.familyos.model.HouseholdChecklist
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.Normalizer
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class ResolvedChecklistPoster(
  val checklistId: String,
  val illustrationUri: String,
  val fileName: String,
  val generatedAtMillis: Long,
  val syncedPosterData: String
)

/**
 * Gemini-powered AI Animated Checklist Wall Poster illustration pipeline (`Firebase.ai` with
 * `gemini-nano-banana-2.1`).
 *
 * Generates a friendly animated storyboard illustration with step cartoons tailored to the
 * checklist's title, category, and items, and caches it locally under
 * `filesDir/checklist_posters/<checklist_slug>.jpg` so printable wall posters load and print
 * instantaneously on subsequent views.
 */
object ChecklistPosterMediaPipeline {

  private const val TAG = "ChecklistPosterPipeline"
  private const val POSTERS_DIR = "checklist_posters"
  private const val POSTER_META_PREFS = "checklist_poster_meta_v1"
  private const val AI_IMAGE_MODEL = "gemini-nano-banana-2.1"
  private const val AI_IMAGE_TIMEOUT_MS = 60_000L
  private const val MAX_LOCAL_IMAGE_EDGE_PX = 1280
  private const val MAX_SYNC_IMAGE_EDGE_PX = 512
  private const val MAX_SYNC_DATA_URI_CHARS = 135_000

  private val imageGenerationModel by lazy {
    Firebase.ai.generativeModel(
      modelName = AI_IMAGE_MODEL,
      generationConfig = generationConfig {
        responseModalities = listOf(ResponseModality.IMAGE)
      }
    )
  }

  fun getPostersDir(context: Context): File {
    val dir = File(context.applicationContext.filesDir, POSTERS_DIR)
    if (!dir.exists()) {
      dir.mkdirs()
    }
    return dir
  }

  fun buildPosterFileName(title: String, checklistId: String): String {
    val normalized = Normalizer.normalize(title.trim(), Normalizer.Form.NFD)
      .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
      .replace("'", "")
      .replace("’", "")
      .lowercase(Locale.US)
      .replace(Regex("[^a-z0-9]+"), "_")
      .trim('_')
      .take(48)
      .trim('_')
    val cleanId = checklistId.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').take(16)
    val stem = when {
      normalized.isNotBlank() && cleanId.isNotBlank() -> "${normalized}_$cleanId"
      normalized.isNotBlank() -> normalized
      cleanId.isNotBlank() -> "checklist_$cleanId"
      else -> "checklist_poster"
    }
    return "$stem.jpg"
  }

  fun getCachedPosterInfo(
    context: Context,
    checklistId: String,
    checklistTitle: String = ""
  ): ResolvedChecklistPoster? {
    if (checklistId.isBlank()) return null
    val prefs = context.applicationContext.getSharedPreferences(POSTER_META_PREFS, Context.MODE_PRIVATE)
    val rawJson = prefs.getString(checklistId, null)
    if (!rawJson.isNullOrBlank()) {
      runCatching {
        val obj = JSONObject(rawJson)
        val uriStr = obj.optString("illustrationUri")
        val fileName = obj.optString("fileName")
        val generatedAt = obj.optLong("generatedAtMillis", 0L)
        val syncedData = obj.optString("syncedPosterData")
        if (uriStr.startsWith("file://")) {
          val path = Uri.parse(uriStr).path
          if (!path.isNullOrBlank() && File(path).exists() && File(path).length() > 0L) {
            return ResolvedChecklistPoster(
              checklistId = checklistId,
              illustrationUri = uriStr,
              fileName = fileName.ifBlank { File(path).name },
              generatedAtMillis = generatedAt,
              syncedPosterData = syncedData
            )
          }
        }
        if (syncedData.isNotBlank()) {
          val materialized = materializeSyncedPoster(context, checklistId, checklistTitle, fileName, syncedData, generatedAt)
          if (materialized != null) return materialized
        }
      }
    }

    // Fallback check for deterministic file on disk
    val expectedName = buildPosterFileName(checklistTitle, checklistId)
    val candidate = File(getPostersDir(context), expectedName)
    if (candidate.exists() && candidate.length() > 0L) {
      return ResolvedChecklistPoster(
        checklistId = checklistId,
        illustrationUri = Uri.fromFile(candidate).toString(),
        fileName = candidate.name,
        generatedAtMillis = candidate.lastModified(),
        syncedPosterData = ""
      )
    }
    return null
  }

  fun hasGeneratedPoster(
    context: Context,
    checklistId: String,
    checklistTitle: String = ""
  ): Boolean = getCachedPosterInfo(context, checklistId, checklistTitle) != null

  fun decodePosterIllustrationBitmap(
    context: Context,
    checklistId: String,
    checklistTitle: String = "",
    maxEdgePx: Int = 1024
  ): Bitmap? {
    val info = getCachedPosterInfo(context, checklistId, checklistTitle) ?: return null
    if (info.illustrationUri.startsWith("file://")) {
      val path = Uri.parse(info.illustrationUri).path
      if (!path.isNullOrBlank()) {
        val file = File(path)
        if (file.exists() && file.length() > 0L) {
          decodeSampledBitmap(file.readBytes(), maxEdgePx)?.let { return it }
        }
      }
    }
    if (info.syncedPosterData.isNotBlank()) {
      return runCatching {
        val b64 = info.syncedPosterData.substringAfter("base64,", info.syncedPosterData)
        val bytes = Base64.decode(b64, Base64.DEFAULT)
        decodeSampledBitmap(bytes, maxEdgePx)
      }.getOrNull()
    }
    return null
  }

  /**
   * Builds a rich animated storyboard prompt from the checklist's title, category, and action steps.
   */
  fun buildAnimatedStoryboardPrompt(checklist: HouseholdChecklist): String {
    val cleanTitle = checklist.title.trim().ifBlank { "Family Routine Checklist" }
    val stepSummaries = checklist.items
      .sortedBy { it.sortOrder }
      .map { it.title.trim() }
      .filter { it.isNotBlank() }
      .take(6)

    val stepsDescription = if (stepSummaries.isNotEmpty()) {
      stepSummaries.mapIndexed { idx, step -> "Scene ${idx + 1}: $step" }.joinToString("; ")
    } else {
      "Scene 1: Getting ready cheerfully; Scene 2: Working together step by step; Scene 3: Celebrating a finished routine"
    }

    return buildString {
      append("Create a vibrant, joyful 3D animated Pixar and cozy storybook-style visual storyboard illustration ")
      append("for a household wall poster titled \"$cleanTitle\" (Category: ${checklist.category.displayName}). ")
      if (checklist.description.isNotBlank()) {
        append("Routine context: ${checklist.description.trim().take(180)}. ")
      }
      append("Illustrate friendly, expressive animated cartoon characters happily demonstrating these action steps ")
      append("in a clean, easy-to-understand visual sequence: $stepsDescription. ")
      append("Use warm inviting colors, clear visual props and icons for each action so even young children or guests ")
      append("can understand what to do at a single glance from across the room. ")
      append("Bright studio lighting, charming details, cohesive multi-panel cartoon storyboard composition. ")
      append("IMPORTANT: Do not render any written text, words, letters, or numbers inside the illustration.")
    }
  }

  /**
   * Generates a custom animated storyboard illustration for [checklist] using Firebase AI Logic
   * (`gemini-nano-banana-2.1`) and saves it locally under `filesDir/checklist_posters/`.
   *
   * Strict Mock Ban: Never returns fake procedural Canvas drawings on error—always surfaces real
   * errors via [Result.failure] so the user can retry or diagnose connectivity/App Check status.
   */
  suspend fun generateAnimatedChecklistPosterIllustration(
    context: Context,
    checklist: HouseholdChecklist
  ): Result<ResolvedChecklistPoster> = withContext(Dispatchers.IO) {
    val prompt = buildAnimatedStoryboardPrompt(checklist)
    try {
      val response = withTimeout(AI_IMAGE_TIMEOUT_MS) {
        imageGenerationModel.generateContent(prompt)
      }
      val generatedBitmap = response.candidates.firstOrNull()
        ?.content?.parts
        ?.filterIsInstance<ImagePart>()
        ?.firstOrNull()
        ?.image

      if (generatedBitmap == null) {
        val reason = response.candidates.firstOrNull()?.finishReason?.name ?: "NO_IMAGE_PART"
        return@withContext Result.failure(
          IllegalStateException("AI poster model returned no image ($reason). Tap Retry to try again.")
        )
      }

      try {
        val saved = savePosterBitmap(
          context = context,
          bitmap = generatedBitmap,
          checklistId = checklist.id,
          checklistTitle = checklist.title
        )
        Result.success(saved)
      } finally {
        if (!generatedBitmap.isRecycled) {
          generatedBitmap.recycle()
        }
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "AI checklist poster generation timed out after 60s for ${checklist.title}", e)
      Result.failure(
        IllegalStateException("Animated poster generation timed out after 60 seconds. Please tap Retry.")
      )
    } catch (e: QuotaExceededException) {
      Log.e(TAG, "AI checklist poster quota exceeded for ${checklist.title}", e)
      Result.failure(
        IllegalStateException("AI image generation rate limit reached. Please wait a moment and try again.")
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "AI checklist poster generation failed for ${checklist.title}", e)
      Result.failure(
        IllegalStateException(
          e.localizedMessage ?: "Failed to generate animated checklist poster."
        )
      )
    }
  }

  fun savePosterBitmap(
    context: Context,
    bitmap: Bitmap,
    checklistId: String,
    checklistTitle: String
  ): ResolvedChecklistPoster {
    val dir = getPostersDir(context)
    val fileName = buildPosterFileName(checklistTitle, checklistId)
    val targetFile = File(dir, fileName)
    val scaledLocal = scaleBitmapToMaxEdge(bitmap, MAX_LOCAL_IMAGE_EDGE_PX)
    val now = System.currentTimeMillis()
    try {
      FileOutputStream(targetFile).use { out ->
        scaledLocal.compress(Bitmap.CompressFormat.JPEG, 90, out)
      }
      val syncedData = encodeCompactSyncDataUri(scaledLocal)
      val uriStr = Uri.fromFile(targetFile).toString()
      val resolved = ResolvedChecklistPoster(
        checklistId = checklistId,
        illustrationUri = uriStr,
        fileName = targetFile.name,
        generatedAtMillis = now,
        syncedPosterData = syncedData
      )
      persistPosterMeta(context, resolved)
      return resolved
    } finally {
      if (scaledLocal !== bitmap && !scaledLocal.isRecycled) {
        scaledLocal.recycle()
      }
    }
  }

  private fun persistPosterMeta(context: Context, resolved: ResolvedChecklistPoster) {
    val prefs = context.applicationContext.getSharedPreferences(POSTER_META_PREFS, Context.MODE_PRIVATE)
    val json = JSONObject().apply {
      put("checklistId", resolved.checklistId)
      put("illustrationUri", resolved.illustrationUri)
      put("fileName", resolved.fileName)
      put("generatedAtMillis", resolved.generatedAtMillis)
      put("syncedPosterData", resolved.syncedPosterData)
    }.toString()
    prefs.edit().putString(resolved.checklistId, json).apply()
  }

  private fun materializeSyncedPoster(
    context: Context,
    checklistId: String,
    checklistTitle: String,
    fileName: String,
    syncedData: String,
    generatedAtMillis: Long
  ): ResolvedChecklistPoster? {
    return runCatching {
      val b64 = syncedData.substringAfter("base64,", syncedData)
      val bytes = Base64.decode(b64, Base64.DEFAULT)
      if (bytes.size < 64) return null
      val dir = getPostersDir(context)
      val safeName = fileName.ifBlank { buildPosterFileName(checklistTitle, checklistId) }
      val outFile = File(dir, safeName)
      if (!outFile.exists() || outFile.length() != bytes.size.toLong()) {
        FileOutputStream(outFile).use { it.write(bytes) }
      }
      ResolvedChecklistPoster(
        checklistId = checklistId,
        illustrationUri = Uri.fromFile(outFile).toString(),
        fileName = outFile.name,
        generatedAtMillis = generatedAtMillis,
        syncedPosterData = syncedData
      )
    }.getOrNull()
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
      400 to 60,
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
}
