package com.example.familyos.domain

import android.util.Log
import com.example.familyos.model.AiWellnessAdviceResult
import com.example.familyos.model.DEFAULT_HEALTH_DISCLAIMER
import com.example.familyos.model.MedicineCabinetItem
import com.google.firebase.Firebase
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

/**
 * Firebase AI Logic wellness & remedy suggestion engine for everyday household health problems.
 *
 * Strictly adheres to Firebase AI Logic best practices:
 * - Primary model `gemini-4-hydrogen` (ThinkingLevel.LOW) with automatic failover to
 *   `gemini-3.5-flash-lite` (ThinkingLevel.MINIMAL) on timeout / 429 / 503.
 * - Streaming structured JSON (`Schema.obj`) with split timeouts (25s primary, 35s fallback).
 * - Non-diagnostic safety guardrails, allergy cross-checking, and medicine cabinet matching.
 */
object HealthWellnessAiAdvisor {

  private const val TAG = "HealthWellnessAi"
  private const val PRIMARY_TIMEOUT_MS = 25_000L
  private const val FALLBACK_TIMEOUT_MS = 35_000L

  private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
  private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
  private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
  )

  private val adviceSchema = Schema.obj(
    properties = mapOf(
      "symptomSummary" to Schema.string("Brief calm summary of the everyday health issue described"),
      "gentleHomeAndAlternativeRemedies" to Schema.array(
        items = Schema.string(),
        description = "3-5 safe, practical home comfort and gentle natural/alternative remedies"
      ),
      "generalOtcOptionsToDiscuss" to Schema.array(
        items = Schema.string(),
        description = "2-4 general over-the-counter medication classes to consider or verify with a pharmacist (never prescribe personal dosages)"
      ),
      "matchingCabinetItems" to Schema.array(
        items = Schema.string(),
        description = "Items from the user's provided Medicine Cabinet that may help (explicitly excluding expired items or allergy conflicts)"
      ),
      "allergyAndSafetyCautions" to Schema.array(
        items = Schema.string(),
        description = "Specific cautions regarding the member's recorded allergies, age/child safety, or herb/drug interactions"
      ),
      "seekImmediateCareSigns" to Schema.array(
        items = Schema.string(),
        description = "3-5 clear red-flag symptoms when the family should seek prompt doctor or emergency care"
      )
    )
  )

  private val systemPrompt = content {
    text(
      """
      You are a calm, safety-first family home wellness reference assistant inside FamilyOS.
      Your role is to share general, educational home-care ideas, gentle alternative remedies,
      and general over-the-counter (OTC) categories to discuss with a pharmacist for common everyday complaints.

      CRITICAL SAFETY RULES:
      1. NEVER diagnose a disease or prescribe exact personal medication dosages.
      2. Always respect the member's listed allergies and NEVER suggest an item that conflicts with an allergy.
      3. Never recommend honey for infants under 12 months, and never recommend aspirin for children/teens.
      4. Flag expired items in the medicine cabinet as DO NOT USE.
      5. Always include clear red-flag warning signs for when to contact a doctor or emergency services.
      6. Keep every bullet concise, practical, warm, and easy for a parent or family member to scan.
      """.trimIndent()
    )
  }

  private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = systemPrompt,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = adviceSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      }
    )

  private val primaryModel by lazy {
    createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
  }

  private val fallbackModel by lazy {
    createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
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

  private suspend fun runStreamingWithFailover(prompt: String): String {
    suspend fun streamFrom(model: GenerativeModel): String {
      val sb = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        sb.append(chunk.text.orEmpty())
      }
      return sb.toString()
    }

    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { streamFrom(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary wellness model timed out; failing over to flash-lite", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientFailure(e)) throw e
      Log.w(TAG, "Primary wellness model hit transient error; failing over", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { streamFrom(fallbackModel) }
  }

  suspend fun generateSuggestions(
    symptomQuery: String,
    memberName: String,
    memberRole: String,
    knownAllergies: List<String>,
    currentMedications: List<String>,
    cabinetItems: List<MedicineCabinetItem>
  ): Result<AiWellnessAdviceResult> {
    return try {
      val inStockSummary = cabinetItems
        .filter { !it.isOutOfStock }
        .take(20)
        .joinToString("; ") { item ->
          val exp = item.expiryStatus().label
          "${item.name} (${item.activeIngredientOrHerb.ifBlank { item.category.shortLabel }}, qty ${item.quantityOnHand} ${item.unitLabel}, $exp)"
        }
        .ifBlank { "No items currently listed in cabinet" }

      val allergiesLine = knownAllergies.filter { it.isNotBlank() }.joinToString(", ").ifBlank { "None recorded" }
      val currentMedsLine = currentMedications.filter { it.isNotBlank() }.joinToString(", ").ifBlank { "None recorded" }

      val prompt = """
        Household Member: $memberName (Role: ${memberRole.ifBlank { "Member" }})
        Recorded Allergies: $allergiesLine
        Current Medications / Supplements: $currentMedsLine
        Family Medicine Cabinet Inventory: $inStockSummary
        Health Complaint / Everyday Problem: ${symptomQuery.trim()}

        Provide helpful, safe, non-diagnostic wellness suggestions including gentle natural/alternative remedies,
        general OTC categories to confirm with a pharmacist, matching valid items already in their cabinet,
        allergy/interaction cautions, and red-flag signs requiring prompt medical care.
      """.trimIndent()

      val rawJson = runStreamingWithFailover(prompt)
      if (rawJson.isBlank()) {
        return Result.failure(IllegalStateException("AI wellness advisor returned an empty response."))
      }

      val obj = JSONObject(rawJson)
      fun readList(key: String): List<String> {
        val arr = obj.optJSONArray(key) ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
          arr.optString(i).trim().takeIf { it.isNotBlank() }
        }
      }

      Result.success(
        AiWellnessAdviceResult(
          symptomSummary = obj.optString("symptomSummary").ifBlank { symptomQuery.trim() },
          memberContextLabel = "$memberName (${memberRole.ifBlank { "Member" }})",
          gentleHomeAndAlternativeRemedies = readList("gentleHomeAndAlternativeRemedies"),
          generalOtcOptionsToDiscuss = readList("generalOtcOptionsToDiscuss"),
          matchingCabinetItems = readList("matchingCabinetItems"),
          allergyAndSafetyCautions = readList("allergyAndSafetyCautions"),
          seekImmediateCareSigns = readList("seekImmediateCareSigns"),
          medicalDisclaimer = DEFAULT_HEALTH_DISCLAIMER
        )
      )
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "AI wellness advice timed out", e)
      Result.failure(Exception("Wellness advisor timed out. Please try again."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "AI wellness advice failed", e)
      Result.failure(Exception(e.localizedMessage ?: "Unable to fetch AI wellness suggestions right now."))
    }
  }
}
