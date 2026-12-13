package com.example.familyos.domain

import android.util.Log
import com.example.familyos.model.HouseholdRoutine
import com.example.familyos.model.RoutineRecurrence
import com.example.familyos.model.RoutineStep
import com.example.familyos.model.RoutineTargetSpace
import com.example.familyos.model.RoutineTimeBlock
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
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
 * Gemini-powered AI Routine Architect (`Firebase.ai`) that generates end-to-end
 * cross-system FamilyOS routines spanning Kitchen, Chores, Body Care, Wardrobe,
 * Library & Study, Goals, Checklists, Relationships, and Calendar.
 */
object AiRoutineArchitectEngine {
  private const val TAG = "AiRoutineArchitect"
  private const val PRIMARY_TIMEOUT_MS = 25_000L
  private const val FALLBACK_TIMEOUT_MS = 35_000L

  private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
  private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
  private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
  )

  private val routineSchema = Schema.obj(
    properties = mapOf(
      "title" to Schema.string(description = "Concise household routine title (max 80 chars)"),
      "description" to Schema.string(description = "Brief outcome-focused description"),
      "timeBlock" to Schema.enumeration(
        values = RoutineTimeBlock.entries.map { it.name },
        description = "Best matching time-of-day block"
      ),
      "scheduledTime" to Schema.string(description = "Recommended 24h HH:mm start time"),
      "recurrence" to Schema.enumeration(
        values = RoutineRecurrence.entries.map { it.name },
        description = "Recommended recurrence cadence"
      ),
      "daysOfWeek" to Schema.array(
        items = Schema.integer(description = "ISO day of week 1=Mon .. 7=Sun"),
        description = "Optional ISO day integers for weekly/custom routines"
      ),
      "gamificationSuggested" to Schema.boolean(description = "True when points & streaks motivate the household"),
      "pointsReward" to Schema.integer(description = "Reward points between 10 and 100"),
      "requiresApproval" to Schema.boolean(description = "True if parent sign-off makes sense"),
      "steps" to Schema.array(
        description = "3 to 8 ordered, realistic, timed routine steps",
        items = Schema.obj(
          properties = mapOf(
            "title" to Schema.string(description = "Actionable step title"),
            "notes" to Schema.string(description = "Practical guidance or transition cue"),
            "estimatedMinutes" to Schema.integer(description = "Estimated minutes between 1 and 90"),
            "targetSpace" to Schema.enumeration(
              values = RoutineTargetSpace.entries.map { it.name },
              description = "Which FamilyOS module this step orchestrates"
            )
          ),
          optionalProperties = listOf("notes")
        )
      )
    ),
    optionalProperties = listOf("description", "daysOfWeek", "gamificationSuggested", "pointsReward", "requiresApproval")
  )

  private fun buildConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = routineSchema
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

  suspend fun generateRoutineDraft(
    userPrompt: String,
    preferredBlock: RoutineTimeBlock? = null,
    householdMemberNames: List<String> = emptyList(),
    ownerMemberId: String = "",
    ownerMemberName: String = "",
    ownerUid: String = "",
    privateItem: Boolean = false
  ): Result<HouseholdRoutine> = withContext(Dispatchers.IO) {
    val cleanPrompt = userPrompt.trim()
    if (cleanPrompt.isBlank()) {
      return@withContext Result.failure(IllegalArgumentException("Describe the routine you want Gemini to design."))
    }

    val promptText = buildString {
      appendLine("You are the FamilyOS Cross-System Routine Architect.")
      appendLine("Design an ordered, realistic household routine whose steps connect directly to relevant FamilyOS spaces (Kitchen Meal Prep, Pantry Check, Shopping, Chores, Home Maintenance, Body Care, Wardrobe, Library & Study, Goals & Projects, Checklists, Relationships, Calendar, or General Timed Habit).")
      if (householdMemberNames.isNotEmpty()) {
        appendLine("Household members: ${householdMemberNames.joinToString(", ")}.")
      }
      if (preferredBlock != null) {
        appendLine("Preferred time block: ${preferredBlock.name} (${preferredBlock.defaultStartTime}).")
      }
      appendLine("User request: $cleanPrompt")
      appendLine("Return 3 to 8 focused steps with realistic durations in minutes and accurate targetSpace tags.")
    }

    val requestContent = content {
      text(promptText)
    }

    try {
      val rawJson = runWithFallback { model ->
        val sb = StringBuilder()
        model.generateContentStream(requestContent).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) sb.append(delta)
        }
        sb.toString()
      }
      if (rawJson.isBlank()) {
        return@withContext Result.failure(IllegalStateException("AI returned an empty routine draft. Try again."))
      }
      val parsed = parseGeneratedRoutineJson(
        rawJson = rawJson,
        ownerMemberId = ownerMemberId,
        ownerMemberName = ownerMemberName,
        ownerUid = ownerUid,
        privateItem = privateItem
      )
      Result.success(parsed)
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "AI routine generation timed out", e)
      Result.failure(IllegalStateException("Routine Architect timed out. Check your connection and try again."))
    } catch (e: ResponseStoppedException) {
      Log.w(TAG, "AI routine generation stopped early", e)
      Result.failure(IllegalStateException("AI paused generation due to content limits. Try rephrasing."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "AI routine generation failed", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to generate routine with AI."))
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

  fun parseGeneratedRoutineJson(
    rawJson: String,
    ownerMemberId: String = "",
    ownerMemberName: String = "",
    ownerUid: String = "",
    privateItem: Boolean = false
  ): HouseholdRoutine {
    val root = JSONObject(extractJsonObject(rawJson))
    val title = root.optString("title").trim().ifBlank { "AI Custom Routine" }.take(100)
    val description = root.optString("description").trim().take(360)
    val timeBlock = RoutineTimeBlock.fromNameOrDefault(root.optString("timeBlock"))
    val scheduledTime = root.optString("scheduledTime").trim()
      .takeIf { it.matches(Regex("^\\d{2}:\\d{2}$")) }
      ?: timeBlock.defaultStartTime
    val recurrence = RoutineRecurrence.fromNameOrDefault(root.optString("recurrence"))
    val days = mutableListOf<Int>()
    root.optJSONArray("daysOfWeek")?.let { arr ->
      for (i in 0 until arr.length()) {
        val d = arr.optInt(i, -1)
        if (d in 1..7) days += d
      }
    }
    val gamified = root.optBoolean("gamificationSuggested", true)
    val points = root.optInt("pointsReward", 25).coerceIn(5, 500)
    val approval = root.optBoolean("requiresApproval", false)

    val steps = mutableListOf<RoutineStep>()
    val stepsArr = root.optJSONArray("steps")
    if (stepsArr != null) {
      for (i in 0 until stepsArr.length()) {
        val sObj = stepsArr.optJSONObject(i) ?: continue
        val stepTitle = sObj.optString("title").trim().take(120)
        if (stepTitle.isBlank()) continue
        val mins = sObj.optInt("estimatedMinutes", 5).coerceIn(1, 90)
        val space = RoutineTargetSpace.fromNameOrDefault(sObj.optString("targetSpace"))
        steps += RoutineStep(
          id = "rstep_ai_${UUID.randomUUID().toString().take(8)}",
          title = stepTitle,
          notes = sObj.optString("notes").trim().take(260),
          estimatedSeconds = mins * 60,
          targetSpace = space,
          targetLabelSnapshot = space.displayName,
          sortOrder = steps.size
        )
      }
    }
    require(steps.isNotEmpty()) { "AI response did not contain any routine steps." }

    return HouseholdRoutine(
      title = title,
      description = description,
      timeBlock = timeBlock,
      scheduledTime = scheduledTime,
      recurrence = recurrence,
      daysOfWeek = days.distinct().sorted(),
      lastResetCycleKey = RoutineEngine.currentCycleKey(recurrence),
      steps = steps,
      gamificationEnabled = gamified,
      pointsReward = points,
      requiresApproval = approval,
      privateItem = privateItem,
      ownerMemberId = ownerMemberId,
      ownerMemberName = ownerMemberName,
      ownerUid = ownerUid,
      createdByMemberId = ownerMemberId,
      createdByName = ownerMemberName
    )
  }
}
