package com.example.familyos.domain

import android.util.Log
import com.example.familyos.model.*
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

/**
 * Optional AI FamilyOS Companion (`Firebase.ai`):
 * Translates any everyday household friction ("Chaotic mornings", "Kids forget chores",
 * "Too much food waste") into a warm, bite-sized 3-step FamilyOS action plan with direct
 * typed launch destinations inside the app.
 */
object AiFamilyCompassEngine {

  private const val TAG = "AiFamilyCompass"
  private const val PRIMARY_MODEL = "gemini-4-hydrogen"
  private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
  private const val PRIMARY_TIMEOUT_MS = 25_000L
  private const val FALLBACK_TIMEOUT_MS = 22_000L
  private val TRANSIENT_HTTP_REGEX = Regex("\\b(429|500|502|503|504)\\b")
  private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(400|401|403|404)\\b")
  private val TRANSIENT_PHRASES = listOf("unavailable", "deadline", "overloaded", "resource exhausted", "timeout")

  private val planSchema = Schema.obj(
    description = "Warm, concise 3-step FamilyOS guided action plan for a household pain point",
    properties = mapOf(
      "headline" to Schema.string(description = "Warm, encouraging 4-8 word plan title"),
      "encouragement" to Schema.string(description = "1-2 short, calm, uplifting sentences validating the family"),
      "steps" to Schema.array(
        description = "Exactly 3 bite-sized 2-minute steps using real FamilyOS spaces",
        items = Schema.obj(
          properties = mapOf(
            "title" to Schema.string(description = "Crisp 3-6 word step title"),
            "instruction" to Schema.string(description = "Concrete 1-sentence action taking 1-3 minutes"),
            "estimatedMinutes" to Schema.integer(description = "1 to 5 minutes"),
            "targetDestination" to Schema.enumeration(
              values = GuideTargetDestination.entries.map { it.name },
              description = "Exact FamilyOS space destination to launch for this step"
            )
          )
        )
      )
    )
  )

  private fun buildModel(modelName: String, level: ThinkingLevel) =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = planSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
      }
    )

  private val primaryModel by lazy { buildModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
  private val fallbackModel by lazy { buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

  private fun isTransientFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
      val msg = e.message.orEmpty().lowercase()
      if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
      return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    block: suspend (GenerativeModel) -> T
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientFailure(e)) throw e
      Log.w(TAG, "Primary model transient failure; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  suspend fun buildActionPlan(
    painPoint: String,
    roleTrack: CompassRoleTrack,
    activeSpacesCount: Int
  ): Result<AiCompassPlan> {
    val cleanRequest = painPoint.trim()
    val prompt = """
      You are the FamilyOS Compass Companion — a warm, calm, practical household guide who helps families adopt FamilyOS naturally without overwhelm.
      The user is asking as: ${roleTrack.displayName} (${roleTrack.tagline}).
      Household currently uses $activeSpacesCount FamilyOS spaces.

      Family challenge / goal:
      "$cleanRequest"

      Turn this into a gentle, encouraging 3-step action plan where each step takes 1-3 minutes and maps directly to one exact FamilyOS destination from the enum:
      - KITCHEN_MEALS (Meal Planner)
      - KITCHEN_COOKBOOK (Family Cookbook)
      - KITCHEN_PANTRY (Pantry Inventory)
      - KITCHEN_SHOPPING (Shopping List)
      - CHORES (Chores & Rewards)
      - ROUTINES (Daily Routines)
      - CHECKLISTS (Reusable Checklists)
      - FINANCE_HUB (Finance & Home Bank)
      - WEALTH_ACADEMY (Wealth & Sustainability Academy)
      - EMERGENCY_READINESS (Emergency & Safety Readiness)
      - RELATIONSHIPS (Relationships & Care Circle)
      - COMMUNICATION_MASTERY (Communication & Leadership Studio)
      - LIBRARY_GROWTH (Library & Growth)
      - GOALS_PROJECTS (Goals & Projects)
      - WARDROBE (Wardrobe & Outfits)
      - BODY_CARE (Body Care & Shelf)
      - HOME_MAINTENANCE (Home Maintenance)
      - CALENDAR_NOTES (Calendar & Notes)
      - PRINT_CENTER (Printable Center)

      Keep instructions simple, positive, non-judgmental, and immediately doable today.
    """.trimIndent()

    return try {
      val rawJson = runWithFallback(primaryModel, fallbackModel) { model ->
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
        sb.toString().trim()
      }
      val obj = JSONObject(extractJsonObject(rawJson))
      val steps = mutableListOf<AiCompassActionStep>()
      obj.optJSONArray("steps")?.let { arr ->
        for (i in 0 until arr.length()) {
          val item = arr.optJSONObject(i) ?: continue
          val destName = item.optString("targetDestination")
          val dest = GuideTargetDestination.entries.firstOrNull { it.name == destName }
            ?: GuideTargetDestination.ROUTINES
          val title = item.optString("title").trim()
          val instruction = item.optString("instruction").trim()
          if (title.isNotBlank() && instruction.isNotBlank()) {
            steps.add(
              AiCompassActionStep(
                stepNumber = steps.size + 1,
                title = title,
                instruction = instruction,
                estimatedMinutes = item.optInt("estimatedMinutes", 2).coerceIn(1, 5),
                targetDestination = dest
              )
            )
          }
        }
      }
      if (steps.isEmpty()) {
        Result.failure(IllegalStateException("Could not generate steps right now. Please try again."))
      } else {
        Result.success(
          AiCompassPlan(
            painPointPrompt = cleanRequest,
            headline = obj.optString("headline").trim().ifBlank { "Your 3-Step FamilyOS Plan" },
            encouragement = obj.optString("encouragement").trim().ifBlank {
              "Small 2-minute steps create lasting calm—start with Step 1 right now."
            },
            steps = steps.take(3)
          )
        )
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(Exception(friendlyError(e)))
    }
  }

  private fun extractJsonObject(raw: String): String {
    val trimmed = raw.trim()
      .removePrefix("```json")
      .removePrefix("```")
      .removeSuffix("```")
      .trim()
    val start = trimmed.indexOf('{')
    val end = trimmed.lastIndexOf('}')
    return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
  }

  private fun friendlyError(e: Exception): String {
    val msg = e.message.orEmpty().lowercase()
    return when {
      e is TimeoutCancellationException || "timeout" in msg -> "AI Companion timed out. Your built-in 14-day roadmap is ready anytime."
      e is QuotaExceededException || "429" in msg -> "AI Companion is momentarily busy. Please retry in a few seconds."
      "network" in msg || "unable to resolve" in msg -> "No internet connection—built-in roadmaps, role paths & Feature Explorer work 100% offline."
      else -> "AI Companion couldn't build a plan right now. Please try again."
    }
  }
}
