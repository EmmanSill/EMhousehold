package com.example.familyos.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.familyos.model.ChecklistCategory
import com.example.familyos.model.ChecklistItem
import com.example.familyos.model.ChecklistLinkedSpace
import com.example.familyos.model.ChecklistRecurrence
import com.example.familyos.model.ChecklistSection
import com.example.familyos.model.ChecklistSubItem
import com.example.familyos.model.HouseholdChecklist
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

/**
 * Gemini-powered AI Checklist Builder using Firebase AI Logic (`Firebase.ai`).
 * Generates structured checklists with grouped sections, nested sub-items, due times,
 * recurrence recommendations, and optional photo-proof hints from either a text prompt
 * or an uploaded photo (handwritten list, whiteboard, flyer, or room photo).
 */
object AiChecklistEngine {
  private const val TAG = "AiChecklistEngine"
  private const val PRIMARY_TIMEOUT_MS = 25_000L
  private const val FALLBACK_TIMEOUT_MS = 35_000L
  private const val MAX_PHOTO_DIM_PX = 1280

  private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
  private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
  private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
  )

  private val checklistResponseSchema = Schema.obj(
    properties = mapOf(
      "title" to Schema.string(description = "Concise, clear checklist title (max 80 chars)"),
      "description" to Schema.string(description = "Short helpful summary of the checklist goal"),
      "category" to Schema.enumeration(
        values = ChecklistCategory.entries.map { it.name },
        description = "Best matching household checklist category"
      ),
      "linkedSpace" to Schema.enumeration(
        values = ChecklistLinkedSpace.entries.map { it.name },
        description = "Best matching FamilyOS space or NONE"
      ),
      "recurrence" to Schema.enumeration(
        values = ChecklistRecurrence.entries.map { it.name },
        description = "Recommended reset cycle"
      ),
      "gamificationSuggested" to Schema.boolean(description = "True if routine/kid task benefits from streaks and points"),
      "pointsReward" to Schema.integer(description = "Suggested reward points between 10 and 100"),
      "sections" to Schema.array(
        description = "2 to 5 logical sections grouping checklist items",
        items = Schema.obj(
          properties = mapOf(
            "title" to Schema.string(description = "Section heading"),
            "items" to Schema.array(
              items = Schema.obj(
                properties = mapOf(
                  "title" to Schema.string(description = "Actionable checklist item"),
                  "notes" to Schema.string(description = "Optional short tip or quantity note"),
                  "dueTime" to Schema.string(description = "Optional HH:mm 24-hour time if time-sensitive, else empty"),
                  "requirePhotoProof" to Schema.boolean(description = "True only when visual verification is helpful"),
                  "subItems" to Schema.array(
                    items = Schema.string(description = "Short nested sub-item"),
                    description = "Optional 0 to 4 nested sub-items"
                  )
                ),
                optionalProperties = listOf("notes", "dueTime", "requirePhotoProof", "subItems")
              )
            )
          )
        )
      )
    ),
    optionalProperties = listOf("description", "linkedSpace", "gamificationSuggested", "pointsReward")
  )

  private fun buildConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = checklistResponseSchema
    maxOutputTokens = 4096
    thinkingConfig = thinkingConfig {
      thinkingLevel = level
    }
  }

  private val primaryModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = buildConfig(ThinkingLevel.LOW)
    )
  }

  private val fallbackModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = buildConfig(ThinkingLevel.MINIMAL)
    )
  }

  private fun isTransientFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
      val msg = e.message.orEmpty().lowercase()
      if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
      return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
    }
    return false
  }

  private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientFailure(e)) throw e
      Log.w(TAG, "Primary model hit transient error; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  suspend fun generateChecklist(
    context: Context,
    userPrompt: String,
    photoUri: Uri? = null,
    householdMemberNames: List<String> = emptyList(),
    ownerMemberId: String = "",
    ownerMemberName: String = "",
    ownerUid: String = "",
    privateItem: Boolean = false
  ): Result<HouseholdChecklist> = withContext(Dispatchers.IO) {
    val cleanPrompt = userPrompt.trim()
    if (cleanPrompt.isBlank() && photoUri == null) {
      return@withContext Result.failure(IllegalArgumentException("Enter a checklist description or select a photo first."))
    }

    val bitmap: Bitmap? = if (photoUri != null) {
      decodeScaledBitmap(context, photoUri)
        ?: return@withContext Result.failure(IllegalArgumentException("Could not read the selected image. Try another photo."))
    } else {
      null
    }

    val membersContext = if (householdMemberNames.isNotEmpty()) {
      "Household members: ${householdMemberNames.joinToString(", ")}."
    } else {
      ""
    }

    val systemPrompt = buildString {
      appendLine("You are the FamilyOS Checklist Architect. Create a practical, well-organized, real-world household checklist.")
      if (membersContext.isNotBlank()) appendLine(membersContext)
      if (bitmap != null) {
        appendLine("Analyze the provided image (such as a handwritten note, whiteboard, school flyer, packing pile, or room) and extract or build an actionable, grouped checklist from it.")
      }
      if (cleanPrompt.isNotBlank()) {
        appendLine("User request: $cleanPrompt")
      }
      appendLine("Return 2 to 5 clear sections with concise, concrete items and helpful nested sub-items where appropriate.")
    }

    val requestContent: Content = content {
      if (bitmap != null) {
        image(bitmap)
      }
      text(systemPrompt)
    }

    try {
      val jsonText = runWithFallback { model ->
        val sb = StringBuilder()
        model.generateContentStream(requestContent).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            sb.append(delta)
          }
        }
        sb.toString()
      }
      if (jsonText.isBlank()) {
        return@withContext Result.failure(IllegalStateException("AI returned an empty checklist draft. Please try again."))
      }
      val parsed = parseGeneratedChecklistJson(
        rawJson = jsonText,
        ownerMemberId = ownerMemberId,
        ownerMemberName = ownerMemberName,
        ownerUid = ownerUid,
        privateItem = privateItem
      )
      Result.success(parsed)
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Checklist AI generation timed out after fallback", e)
      Result.failure(IllegalStateException("AI checklist generation timed out. Check your connection and try again."))
    } catch (e: com.google.firebase.ai.type.ResponseStoppedException) {
      Log.w(TAG, "Checklist AI generation stopped early", e)
      Result.failure(IllegalStateException("AI paused generation for safety or content limits. Try rephrasing your request."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Checklist AI generation failed", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to generate checklist with AI."))
    } finally {
      bitmap?.recycle()
    }
  }

  private fun extractJsonObject(raw: String): String {
    val cleaned = raw.trim()
      .removePrefix("```json")
      .removePrefix("```JSON")
      .removePrefix("```")
      .removeSuffix("```")
      .trim()
    val start = cleaned.indexOf('{')
    val end = cleaned.lastIndexOf('}')
    return if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned
  }

  fun parseGeneratedChecklistJson(
    rawJson: String,
    ownerMemberId: String = "",
    ownerMemberName: String = "",
    ownerUid: String = "",
    privateItem: Boolean = false
  ): HouseholdChecklist {
    val root = JSONObject(extractJsonObject(rawJson))
    val title = root.optString("title").trim().ifBlank { "AI Household Checklist" }.take(120)
    val description = root.optString("description").trim().take(400)
    val category = ChecklistCategory.fromNameOrDefault(root.optString("category"))
    val linkedSpace = ChecklistLinkedSpace.fromNameOrDefault(root.optString("linkedSpace"))
    val recurrence = ChecklistRecurrence.fromNameOrDefault(root.optString("recurrence"))
    val gamification = root.optBoolean("gamificationSuggested", false)
    val points = root.optInt("pointsReward", 20).coerceIn(5, 500)

    val sections = mutableListOf<ChecklistSection>()
    val items = mutableListOf<ChecklistItem>()
    val sectionsArr = root.optJSONArray("sections")
    var orderCounter = 0

    if (sectionsArr != null) {
      for (i in 0 until sectionsArr.length()) {
        val secObj = sectionsArr.optJSONObject(i) ?: continue
        val secTitle = secObj.optString("title").trim().ifBlank { "Section ${i + 1}" }.take(80)
        val secId = "sec_ai_${UUID.randomUUID().toString().take(8)}"
        sections += ChecklistSection(id = secId, title = secTitle)

        val itemsArr = secObj.optJSONArray("items") ?: continue
        for (j in 0 until itemsArr.length()) {
          val itemObj = itemsArr.optJSONObject(j) ?: continue
          val itemTitle = itemObj.optString("title").trim().take(160)
          if (itemTitle.isBlank()) continue

          val subs = mutableListOf<ChecklistSubItem>()
          val subsArr = itemObj.optJSONArray("subItems")
          if (subsArr != null) {
            for (k in 0 until subsArr.length()) {
              val subText = subsArr.optString(k).trim().take(120)
              if (subText.isNotBlank()) {
                subs += ChecklistSubItem(title = subText)
              }
            }
          }

          items += ChecklistItem(
            sectionId = secId,
            title = itemTitle,
            notes = itemObj.optString("notes").trim().take(300),
            dueTime = itemObj.optString("dueTime").trim().take(10),
            requirePhotoProof = itemObj.optBoolean("requirePhotoProof", false),
            subItems = subs,
            sortOrder = orderCounter++
          )
        }
      }
    }

    if (sections.isEmpty()) {
      sections += ChecklistSection(id = "sec_default", title = "Checklist Items")
    }
    require(items.isNotEmpty()) { "AI response did not include any checklist items." }

    return HouseholdChecklist(
      title = title,
      description = description,
      category = category,
      linkedSpace = linkedSpace,
      privateItem = privateItem,
      ownerMemberId = ownerMemberId,
      ownerMemberName = ownerMemberName,
      ownerUid = ownerUid,
      createdByMemberId = ownerMemberId,
      createdByName = ownerMemberName,
      recurrence = recurrence,
      lastResetCycleKey = ChecklistEngine.currentCycleKey(recurrence),
      gamificationEnabled = gamification,
      pointsReward = points,
      sections = sections,
      items = items
    )
  }

  private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
    return runCatching {
      val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOptions) }
      val maxSide = maxOf(boundsOptions.outWidth, boundsOptions.outHeight).coerceAtLeast(1)
      var sampleSize = 1
      while (maxSide / sampleSize > MAX_PHOTO_DIM_PX) {
        sampleSize *= 2
      }
      val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val decoded = context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, decodeOptions)
      } ?: return@runCatching null
      val decodedMax = maxOf(decoded.width, decoded.height)
      if (decodedMax > MAX_PHOTO_DIM_PX) {
        val ratio = MAX_PHOTO_DIM_PX.toFloat() / decodedMax.toFloat()
        val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        if (scaled != decoded) decoded.recycle()
        scaled
      } else {
        decoded
      }
    }.getOrNull()
  }
}
