package com.example.familyos.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.familyos.model.GoalCoverArtStyle
import com.example.familyos.model.GoalCoverTargetType
import com.example.familyos.model.GoalProject
import com.example.familyos.model.HouseholdGoal
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.ResolvedGoalProjectCover
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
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

/**
 * Gemini-powered AI Cover Artwork & Custom Photo pipeline for Household Goals and Projects
 * (`Firebase.ai` with `gemini-nano-banana-2.1`).
 *
 * - Default style: Inspiring warm editorial illustration.
 * - Supports 4 curated AI art styles plus zero-permission Android Photo Picker uploads.
 * - Persists compressed local JPEGs under `filesDir/goal_project_covers/` with lightweight
 *   JSON metadata in SharedPreferences so cards, detail headers, Vision Board gallery, and
 *   printable roadmaps load artwork instantaneously without destructive Room schema changes.
 * - Strict Mock Ban: Never synthesizes fake procedural Canvas fallback art on error; always
 *   returns authentic [Result.failure] messages so users can retry or inspect issues.
 */
object GoalProjectCoverMediaPipeline {

  private const val TAG = "GoalCoverMediaPipeline"
  private const val COVERS_DIR = "goal_project_covers"
  private const val COVER_META_PREFS = "goal_project_cover_meta_v1"
  private const val AI_IMAGE_MODEL = "gemini-nano-banana-2.1"
  private const val AI_IMAGE_TIMEOUT_MS = 60_000L
  private const val MAX_LOCAL_IMAGE_EDGE_PX = 1280

  private val imageGenerationModel by lazy {
    Firebase.ai.generativeModel(
      modelName = AI_IMAGE_MODEL,
      generationConfig = generationConfig {
        responseModalities = listOf(ResponseModality.IMAGE)
      }
    )
  }

  fun targetKeyForGoal(goalId: String): String = "goal_${goalId.trim()}"
  fun targetKeyForProject(projectId: String): String = "proj_${projectId.trim()}"

  fun getCoversDir(context: Context): File {
    val dir = File(context.applicationContext.filesDir, COVERS_DIR)
    if (!dir.exists()) {
      dir.mkdirs()
    }
    return dir
  }

  private fun buildCoverFileName(title: String, targetKey: String): String {
    val normalized = Normalizer.normalize(title.trim(), Normalizer.Form.NFD)
      .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
      .replace("'", "")
      .replace("’", "")
      .lowercase(Locale.US)
      .replace(Regex("[^a-z0-9]+"), "_")
      .trim('_')
      .take(40)
      .trim('_')
    val cleanKey = targetKey.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').take(24)
    val stem = when {
      normalized.isNotBlank() && cleanKey.isNotBlank() -> "${cleanKey}_${normalized}"
      cleanKey.isNotBlank() -> cleanKey
      normalized.isNotBlank() -> normalized
      else -> "goal_cover"
    }
    return "$stem.jpg"
  }

  fun loadAllCachedCovers(context: Context): Map<String, ResolvedGoalProjectCover> {
    val prefs = context.applicationContext.getSharedPreferences(COVER_META_PREFS, Context.MODE_PRIVATE)
    val result = linkedMapOf<String, ResolvedGoalProjectCover>()
    prefs.all.forEach { (key, value) ->
      val raw = value as? String ?: return@forEach
      val parsed = parseCoverMeta(key, raw)
      if (parsed != null) {
        result[key] = parsed
      }
    }
    return result
  }

  fun getCachedCover(context: Context, targetKey: String): ResolvedGoalProjectCover? {
    if (targetKey.isBlank()) return null
    val prefs = context.applicationContext.getSharedPreferences(COVER_META_PREFS, Context.MODE_PRIVATE)
    val raw = prefs.getString(targetKey, null) ?: return null
    return parseCoverMeta(targetKey, raw)
  }

  fun hasCover(context: Context, targetKey: String): Boolean = getCachedCover(context, targetKey) != null

  fun decodeCoverBitmap(
    context: Context,
    targetKey: String,
    maxEdgePx: Int = 640
  ): Bitmap? {
    val cover = getCachedCover(context, targetKey) ?: return null
    if (!cover.imageUri.startsWith("file://")) return null
    val path = Uri.parse(cover.imageUri).path ?: return null
    val file = File(path)
    if (!file.exists() || file.length() <= 0L) return null
    return runCatching { decodeSampledBitmap(file.readBytes(), maxEdgePx) }.getOrNull()
  }

  fun removeCover(context: Context, targetKey: String) {
    val existing = getCachedCover(context, targetKey)
    if (existing != null && existing.imageUri.startsWith("file://")) {
      runCatching {
        Uri.parse(existing.imageUri).path?.let { File(it).delete() }
      }
    }
    val prefs = context.applicationContext.getSharedPreferences(COVER_META_PREFS, Context.MODE_PRIVATE)
    prefs.edit().remove(targetKey).apply()
  }

  /**
   * Imports a user-selected photo from the Android Photo Picker (`PickVisualMedia`) into
   * app-private storage as the Goal or Project's custom cover artwork.
   */
  suspend fun importPickedPhotoAsCover(
    context: Context,
    sourceUri: Uri,
    targetType: GoalCoverTargetType,
    targetId: String,
    title: String
  ): Result<ResolvedGoalProjectCover> = withContext(Dispatchers.IO) {
    val targetKey = when (targetType) {
      GoalCoverTargetType.GOAL -> targetKeyForGoal(targetId)
      GoalCoverTargetType.PROJECT -> targetKeyForProject(targetId)
    }
    try {
      val bytes = context.applicationContext.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
      if (bytes == null || bytes.isEmpty()) {
        return@withContext Result.failure(IllegalStateException("Could not read the selected photo."))
      }
      val decoded = decodeSampledBitmap(bytes, MAX_LOCAL_IMAGE_EDGE_PX)
        ?: return@withContext Result.failure(IllegalStateException("Selected file is not a valid image."))
      try {
        val saved = saveCoverBitmap(
          context = context,
          bitmap = decoded,
          targetKey = targetKey,
          targetType = targetType,
          targetId = targetId,
          title = title,
          style = GoalCoverArtStyle.UPLOADED_PHOTO,
          customPromptHint = ""
        )
        Result.success(saved)
      } finally {
        if (!decoded.isRecycled) decoded.recycle()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Failed to import custom cover photo for $targetKey", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Could not save selected photo."))
    }
  }

  fun buildGoalArtworkPrompt(
    goal: HouseholdGoal,
    style: GoalCoverArtStyle = GoalCoverArtStyle.EDITORIAL_ILLUSTRATION,
    customHint: String = ""
  ): String {
    val cleanTitle = goal.title.trim().ifBlank { "Family Goal" }
    val milestoneSummary = goal.milestones.take(3).mapNotNull { it.title.trim().takeIf(String::isNotBlank) }
      .joinToString(", ")
    return buildString {
      append(stylePromptPrefix(style))
      append(" Create a breathtaking wide horizontal banner cover artwork inspiring a family goal titled \"$cleanTitle\" ")
      append("(Theme: ${goal.category.displayName}). ")
      if (goal.description.isNotBlank()) {
        append("Goal vision: ${goal.description.trim().take(180)}. ")
      }
      if (milestoneSummary.isNotBlank()) {
        append("Visual motifs reflecting milestones: $milestoneSummary. ")
      }
      if (customHint.isNotBlank()) {
        append("Additional creative direction from user: ${customHint.trim().take(160)}. ")
      }
      append("Compose with generous scenic framing suitable for a wide hero banner, uplifting warm atmosphere, crisp focal point, and harmonious colors. ")
      append("IMPORTANT: Do not render any text, words, letters, watermarks, or numbers anywhere in the image.")
    }
  }

  fun buildProjectArtworkPrompt(
    project: GoalProject,
    parentGoalTitle: String = "",
    tasks: List<ProjectTask> = emptyList(),
    style: GoalCoverArtStyle = GoalCoverArtStyle.EDITORIAL_ILLUSTRATION,
    customHint: String = ""
  ): String {
    val cleanTitle = project.title.trim().ifBlank { "Household Project" }
    val taskHighlights = tasks.take(4).mapNotNull { it.title.trim().takeIf(String::isNotBlank) }
      .joinToString(", ")
    return buildString {
      append(stylePromptPrefix(style))
      append(" Create an inspiring wide horizontal cover artwork representing an actionable household project titled \"$cleanTitle\". ")
      if (parentGoalTitle.isNotBlank()) {
        append("Part of the larger goal: \"$parentGoalTitle\". ")
      }
      if (project.description.isNotBlank()) {
        append("Project details: ${project.description.trim().take(180)}. ")
      }
      if (taskHighlights.isNotBlank()) {
        append("Subtle visual props or scenery inspired by key steps: $taskHighlights. ")
      }
      if (customHint.isNotBlank()) {
        append("Additional creative direction from user: ${customHint.trim().take(160)}. ")
      }
      append("Compose with balanced wide scenic framing suitable for a card banner and detail hero header, warm inviting lighting, and polished artistic craft. ")
      append("IMPORTANT: Do not render any text, words, letters, watermarks, or numbers anywhere in the image.")
    }
  }

  private fun stylePromptPrefix(style: GoalCoverArtStyle): String = when (style) {
    GoalCoverArtStyle.EDITORIAL_ILLUSTRATION ->
      "In the style of an inspiring warm editorial magazine illustration with rich painterly brushwork, golden sunlit lighting, refined organic textures, and joyful modern storytelling:"
    GoalCoverArtStyle.PHOTOREALISTIC_VISION ->
      "In the style of a crisp, sun-drenched, magazine-grade photorealistic vision board photograph with natural depth of field, warm golden-hour lighting, and aspirational lifestyle composition:"
    GoalCoverArtStyle.ANIMATED_STORYBOOK ->
      "In the style of a charming, cozy 3D animated family storybook illustration with expressive warmth, whimsical lighting, cinematic depth, and heart-warming Pixar-inspired atmosphere:"
    GoalCoverArtStyle.PASTEL_WATERCOLOR ->
      "In the style of a serene minimalist pastel watercolor painting on fine cotton paper with soft washes, delicate botanical or architectural lines, and tranquil airy negative space:"
    GoalCoverArtStyle.UPLOADED_PHOTO ->
      "In the style of an inspiring warm editorial illustration with sunlit atmosphere and clean composition:"
  }

  suspend fun generateGoalCover(
    context: Context,
    goal: HouseholdGoal,
    style: GoalCoverArtStyle = GoalCoverArtStyle.EDITORIAL_ILLUSTRATION,
    customHint: String = ""
  ): Result<ResolvedGoalProjectCover> {
    val effectiveStyle = if (style == GoalCoverArtStyle.UPLOADED_PHOTO) GoalCoverArtStyle.EDITORIAL_ILLUSTRATION else style
    val prompt = buildGoalArtworkPrompt(goal, effectiveStyle, customHint)
    return generateCoverInternal(
      context = context,
      prompt = prompt,
      targetKey = targetKeyForGoal(goal.id),
      targetType = GoalCoverTargetType.GOAL,
      targetId = goal.id,
      title = goal.title,
      style = effectiveStyle,
      customHint = customHint
    )
  }

  suspend fun generateProjectCover(
    context: Context,
    project: GoalProject,
    parentGoalTitle: String = "",
    tasks: List<ProjectTask> = emptyList(),
    style: GoalCoverArtStyle = GoalCoverArtStyle.EDITORIAL_ILLUSTRATION,
    customHint: String = ""
  ): Result<ResolvedGoalProjectCover> {
    val effectiveStyle = if (style == GoalCoverArtStyle.UPLOADED_PHOTO) GoalCoverArtStyle.EDITORIAL_ILLUSTRATION else style
    val prompt = buildProjectArtworkPrompt(project, parentGoalTitle, tasks, effectiveStyle, customHint)
    return generateCoverInternal(
      context = context,
      prompt = prompt,
      targetKey = targetKeyForProject(project.id),
      targetType = GoalCoverTargetType.PROJECT,
      targetId = project.id,
      title = project.title,
      style = effectiveStyle,
      customHint = customHint
    )
  }

  private suspend fun generateCoverInternal(
    context: Context,
    prompt: String,
    targetKey: String,
    targetType: GoalCoverTargetType,
    targetId: String,
    title: String,
    style: GoalCoverArtStyle,
    customHint: String
  ): Result<ResolvedGoalProjectCover> = withContext(Dispatchers.IO) {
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
          IllegalStateException("AI artwork model returned no image ($reason). Tap Retry to try again.")
        )
      }

      try {
        val saved = saveCoverBitmap(
          context = context,
          bitmap = generatedBitmap,
          targetKey = targetKey,
          targetType = targetType,
          targetId = targetId,
          title = title,
          style = style,
          customPromptHint = customHint
        )
        Result.success(saved)
      } finally {
        if (!generatedBitmap.isRecycled) {
          generatedBitmap.recycle()
        }
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "AI cover artwork generation timed out after 60s for $title", e)
      Result.failure(
        IllegalStateException("Artwork generation timed out after 60 seconds. Tap Retry to try again.")
      )
    } catch (e: QuotaExceededException) {
      Log.e(TAG, "AI cover artwork quota exceeded for $title", e)
      Result.failure(
        IllegalStateException("AI image generation rate limit reached. Please wait a moment and retry.")
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "AI cover artwork generation failed for $title", e)
      Result.failure(
        IllegalStateException(e.localizedMessage ?: "Failed to generate cover artwork.")
      )
    }
  }

  private fun saveCoverBitmap(
    context: Context,
    bitmap: Bitmap,
    targetKey: String,
    targetType: GoalCoverTargetType,
    targetId: String,
    title: String,
    style: GoalCoverArtStyle,
    customPromptHint: String
  ): ResolvedGoalProjectCover {
    val dir = getCoversDir(context)
    val fileName = buildCoverFileName(title, targetKey)
    val targetFile = File(dir, fileName)
    val scaled = scaleBitmapToMaxEdge(bitmap, MAX_LOCAL_IMAGE_EDGE_PX)
    val now = System.currentTimeMillis()
    try {
      FileOutputStream(targetFile).use { out ->
        scaled.compress(Bitmap.CompressFormat.JPEG, 90, out)
      }
      val resolved = ResolvedGoalProjectCover(
        targetKey = targetKey,
        targetType = targetType,
        targetId = targetId,
        imageUri = Uri.fromFile(targetFile).toString(),
        fileName = targetFile.name,
        style = style,
        customPromptHint = customPromptHint.trim(),
        generatedAtMillis = now
      )
      persistCoverMeta(context, resolved)
      return resolved
    } finally {
      if (scaled !== bitmap && !scaled.isRecycled) {
        scaled.recycle()
      }
    }
  }

  private fun persistCoverMeta(context: Context, cover: ResolvedGoalProjectCover) {
    val prefs = context.applicationContext.getSharedPreferences(COVER_META_PREFS, Context.MODE_PRIVATE)
    val json = JSONObject().apply {
      put("targetKey", cover.targetKey)
      put("targetType", cover.targetType.name)
      put("targetId", cover.targetId)
      put("imageUri", cover.imageUri)
      put("fileName", cover.fileName)
      put("style", cover.style.name)
      put("customPromptHint", cover.customPromptHint)
      put("generatedAtMillis", cover.generatedAtMillis)
    }.toString()
    prefs.edit().putString(cover.targetKey, json).apply()
  }

  private fun parseCoverMeta(targetKey: String, rawJson: String): ResolvedGoalProjectCover? {
    return runCatching {
      val obj = JSONObject(rawJson)
      val uriStr = obj.optString("imageUri")
      if (!uriStr.startsWith("file://")) return null
      val path = Uri.parse(uriStr).path ?: return null
      val file = File(path)
      if (!file.exists() || file.length() <= 0L) return null
      val type = runCatching { GoalCoverTargetType.valueOf(obj.optString("targetType")) }
        .getOrElse { if (targetKey.startsWith("proj_")) GoalCoverTargetType.PROJECT else GoalCoverTargetType.GOAL }
      val targetId = obj.optString("targetId").ifBlank {
        targetKey.removePrefix("goal_").removePrefix("proj_")
      }
      val style = GoalCoverArtStyle.fromNameOrDefault(obj.optString("style"))
      ResolvedGoalProjectCover(
        targetKey = targetKey,
        targetType = type,
        targetId = targetId,
        imageUri = uriStr,
        fileName = obj.optString("fileName").ifBlank { file.name },
        style = style,
        customPromptHint = obj.optString("customPromptHint"),
        generatedAtMillis = obj.optLong("generatedAtMillis", file.lastModified())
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
}
