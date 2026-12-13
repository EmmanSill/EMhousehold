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
import java.util.UUID

data class GeneratedWealthCoachBundle(
  val lesson: WealthLessonModule,
  val suggestedSinkingFund: WealthSinkingFund?,
  val suggestedEcoHabit: EcoSavingsEntry?,
  val coachAdviceSummary: String
)

/**
 * Gemini-powered AI Family Wealth & Sustainability Coach (`Firebase.ai`).
 * Generates personalized, age-appropriate financial literacy lessons, household action plans,
 * interactive scenarios, quizzes, and optional sinking fund / eco-habit trackers.
 *
 * Privacy-first: sends only anonymized high-level household metrics (never account numbers or PII).
 */
object AiWealthCoachEngine {

  private const val TAG = "AiWealthCoach"
  private const val PRIMARY_TIMEOUT_MS = 28_000L
  private const val FALLBACK_TIMEOUT_MS = 22_000L
  private val TRANSIENT_HTTP_REGEX = Regex("\\b(429|500|502|503|504)\\b")
  private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(400|401|403|404)\\b")
  private val TRANSIENT_PHRASES = listOf("unavailable", "deadline", "overloaded", "resource exhausted", "timeout")

  private val coachSchema = Schema.obj(
    description = "Structured family wealth & sustainability lesson, decision scenario, quiz, and optional tracker suggestion",
    properties = mapOf(
      "coachAdviceSummary" to Schema.string(description = "Warm 2-sentence personalized coaching summary"),
      "title" to Schema.string(description = "Inspiring 3-7 word lesson or action plan title"),
      "subtitle" to Schema.string(description = "Short 5-10 word practical subtitle"),
      "pillar" to Schema.enumeration(
        values = WealthPillar.entries.map { it.name },
        description = "Best matching family wealth & sustainability pillar"
      ),
      "ageTier" to Schema.enumeration(
        values = WealthAgeTier.entries.map { it.name },
        description = "Target age group for this lesson/plan"
      ),
      "estimatedMinutes" to Schema.integer(description = "Estimated reading/practice time in minutes (3..10)"),
      "storySummary" to Schema.string(description = "Clear, warm 2-3 sentence educational story or explanation"),
      "keyTakeaways" to Schema.array(
        items = Schema.string(description = "Concrete 1-sentence family takeaway"),
        description = "3 to 4 actionable takeaways"
      ),
      "scenarioPrompt" to Schema.string(description = "Relatable 1-2 sentence real-life family decision scenario"),
      "scenarioChoices" to Schema.array(
        description = "2 to 3 possible family choices with clear feedback",
        items = Schema.obj(
          properties = mapOf(
            "label" to Schema.string(description = "Short choice description"),
            "outcomeFeedback" to Schema.string(description = "Encouraging 1-sentence explanation of the consequence"),
            "isRecommended" to Schema.boolean(description = "True for the single wisest choice")
          )
        )
      ),
      "tryThisWeekAction" to Schema.string(description = "One concrete 10-minute step the family can take this week"),
      "quizQuestions" to Schema.array(
        description = "2 to 3 multiple-choice mastery quiz questions",
        items = Schema.obj(
          properties = mapOf(
            "question" to Schema.string(description = "Clear educational question"),
            "options" to Schema.array(
              items = Schema.string(description = "Answer choice"),
              description = "Exactly 4 short answer choices"
            ),
            "correctIndex" to Schema.integer(description = "0-based index of the single best answer (0..3)"),
            "explanation" to Schema.string(description = "1-sentence explanation of why it is correct")
          )
        )
      ),
      "suggestedSinkingFundTitle" to Schema.string(description = "Optional short name for a matching sinking fund or wealth goal"),
      "suggestedSinkingFundTargetDollars" to Schema.integer(description = "Optional target amount in whole dollars (50..50000)"),
      "suggestedSinkingFundMonthlyDollars" to Schema.integer(description = "Optional monthly savings contribution in whole dollars (10..2000)"),
      "suggestedEcoHabitTitle" to Schema.string(description = "Optional short sustainable living habit title"),
      "suggestedEcoHabitMonthlyDollars" to Schema.integer(description = "Optional estimated monthly dollar savings (5..300)"),
      "suggestedEcoHabitCategory" to Schema.enumeration(
        values = EcoHabitCategory.entries.map { it.name },
        description = "Optional category for the eco habit"
      )
    ),
    optionalProperties = listOf(
      "suggestedSinkingFundTitle",
      "suggestedSinkingFundTargetDollars",
      "suggestedSinkingFundMonthlyDollars",
      "suggestedEcoHabitTitle",
      "suggestedEcoHabitMonthlyDollars",
      "suggestedEcoHabitCategory"
    )
  )

  private fun buildConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = coachSchema
    maxOutputTokens = 8192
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
      Log.w(TAG, "Primary model timed out; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientFailure(e)) throw e
      Log.w(TAG, "Primary model transient error; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  suspend fun generateCustomPlan(
    userPrompt: String,
    preferredAgeTier: WealthAgeTier,
    netWorthReport: HouseholdNetWorthReport,
    ecoSummary: EcoSavingsSummary,
    householdSize: Int
  ): Result<GeneratedWealthCoachBundle> {
    val cleanPrompt = userPrompt.trim()
    if (cleanPrompt.isBlank()) {
      return Result.failure(IllegalArgumentException("Please enter a financial, wealth, or sustainability topic for the coach."))
    }

    return try {
      val runwayBand = when {
        netWorthReport.emergencyRunwayMonths < 1.0 -> "under 1 month"
        netWorthReport.emergencyRunwayMonths < 3.0 -> "1–3 months"
        netWorthReport.emergencyRunwayMonths < 6.0 -> "3–6 months"
        else -> "6+ months"
      }
      val fullPrompt = """
        You are a warm, practical Family Financial Literacy & Sustainable Living Coach.
        Create a custom interactive lesson and family action plan for this request:
        "$cleanPrompt"

        Anonymized Household Context:
        - Target age tier: ${preferredAgeTier.label} (${preferredAgeTier.ageHint})
        - Household size: ${householdSize.coerceAtLeast(1)} members
        - Emergency runway band: $runwayBand
        - Current monthly savings rate: ${netWorthReport.monthlySavingsRatePercent}%
        - Active eco-savings habits: ${ecoSummary.activeHabitsCount}

        Guidelines:
        - Keep tone encouraging, practical, values-centered, and crystal clear for the requested age tier.
        - Provide educational financial literacy concepts only—never recommend specific individual stocks, tickers, or licensed tax/legal filings.
        - Connect everyday household decisions (groceries, utilities, debt payoff, compounding, kid 4-jars, generosity) into memorable habits.
        - Output strictly valid JSON matching the schema.
      """.trimIndent()

      val response = runWithFallback { model -> model.generateContent(fullPrompt) }
      val rawText = response.text?.trim().orEmpty()
      if (rawText.isBlank()) {
        return Result.failure(IllegalStateException("AI Coach returned an empty response. Please try again."))
      }
      Result.success(parseGeneratedBundle(rawText, preferredAgeTier))
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Log.e(TAG, "Wealth coach generation failed", e)
      Result.failure(Exception(e.message ?: "Unable to reach AI Family Wealth Coach right now. Check connection and try again."))
    }
  }

  private fun parseGeneratedBundle(
    rawJson: String,
    fallbackTier: WealthAgeTier
  ): GeneratedWealthCoachBundle {
    val stripped = rawJson
      .trim()
      .removePrefix("```json")
      .removePrefix("```")
      .removeSuffix("```")
      .trim()
    val startIdx = stripped.indexOf('{')
    val endIdx = stripped.lastIndexOf('}')
    val cleaned = if (startIdx >= 0 && endIdx > startIdx) stripped.substring(startIdx, endIdx + 1) else stripped
    val obj = JSONObject(cleaned)
    val now = System.currentTimeMillis()
    val lessonId = "les_ai_${UUID.randomUUID().toString().take(8)}"

    val pillar = runCatching {
      WealthPillar.valueOf(obj.optString("pillar", WealthPillar.BUDGETING_CASH_FLOW.name))
    }.getOrDefault(WealthPillar.BUDGETING_CASH_FLOW)

    val ageTier = runCatching {
      WealthAgeTier.valueOf(obj.optString("ageTier", fallbackTier.name))
    }.getOrDefault(fallbackTier)

    val takeaways = mutableListOf<String>()
    obj.optJSONArray("keyTakeaways")?.let { arr ->
      for (i in 0 until arr.length()) {
        arr.optString(i).trim().takeIf { it.isNotBlank() }?.let { takeaways.add(it) }
      }
    }

    val choices = mutableListOf<WealthScenarioChoice>()
    obj.optJSONArray("scenarioChoices")?.let { arr ->
      for (i in 0 until arr.length()) {
        val c = arr.optJSONObject(i) ?: continue
        val label = c.optString("label").trim()
        val feedback = c.optString("outcomeFeedback").trim()
        if (label.isNotBlank()) {
          choices.add(
            WealthScenarioChoice(
              label = label,
              outcomeFeedback = feedback.ifBlank { "Great reflection to discuss together as a family." },
              isRecommended = c.optBoolean("isRecommended", false)
            )
          )
        }
      }
    }

    val quizzes = mutableListOf<WealthQuizQuestion>()
    obj.optJSONArray("quizQuestions")?.let { arr ->
      for (i in 0 until arr.length()) {
        val q = arr.optJSONObject(i) ?: continue
        val question = q.optString("question").trim()
        val opts = mutableListOf<String>()
        q.optJSONArray("options")?.let { oArr ->
          for (j in 0 until oArr.length()) {
            oArr.optString(j).trim().takeIf { it.isNotBlank() }?.let { opts.add(it) }
          }
        }
        if (question.isNotBlank() && opts.size >= 2) {
          quizzes.add(
            WealthQuizQuestion(
              id = "${lessonId}_q_$i",
              question = question,
              options = opts,
              correctIndex = q.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex),
              explanation = q.optString("explanation", "").trim()
            )
          )
        }
      }
    }

    val lesson = WealthLessonModule(
      id = lessonId,
      pillar = pillar,
      ageTier = ageTier,
      title = obj.optString("title", "Custom Family Wealth Plan").trim(),
      subtitle = obj.optString("subtitle", "Personalized coaching lesson").trim(),
      estimatedMinutes = obj.optInt("estimatedMinutes", 4).coerceIn(2, 12),
      storySummary = obj.optString("storySummary", "").trim(),
      keyTakeaways = takeaways.ifEmpty { listOf("Discuss this topic together at your next Monthly Family Money Council.") },
      scenarioPrompt = obj.optString("scenarioPrompt", "").trim(),
      scenarioChoices = choices,
      tryThisWeekAction = obj.optString("tryThisWeekAction", "Review your household wealth dashboard together.").trim(),
      quizQuestions = quizzes,
      isCustomAi = true,
      updatedAtMillis = now
    )

    val sfTitle = obj.optString("suggestedSinkingFundTitle", "").trim()
    val sfTargetDollars = obj.optInt("suggestedSinkingFundTargetDollars", 0)
    val suggestedSinkingFund = if (sfTitle.isNotBlank() && sfTargetDollars >= 25) {
      val monthlyDollars = obj.optInt("suggestedSinkingFundMonthlyDollars", (sfTargetDollars / 12).coerceAtLeast(10))
      WealthSinkingFund(
        id = "sf_ai_${UUID.randomUUID().toString().take(8)}",
        title = sfTitle,
        pillar = pillar,
        targetAmountCents = sfTargetDollars.toLong() * 100L,
        savedAmountCents = 0L,
        monthlyContributionCents = monthlyDollars.coerceAtLeast(10).toLong() * 100L,
        targetDateLabel = "AI Coach Goal",
        notes = "Created with AI Family Wealth Coach for '${lesson.title}'."
      )
    } else null

    val ecoTitle = obj.optString("suggestedEcoHabitTitle", "").trim()
    val ecoDollars = obj.optInt("suggestedEcoHabitMonthlyDollars", 0)
    val suggestedEcoHabit = if (ecoTitle.isNotBlank() && ecoDollars >= 5) {
      val ecoCat = runCatching {
        EcoHabitCategory.valueOf(obj.optString("suggestedEcoHabitCategory", EcoHabitCategory.FOOD_ZERO_WASTE.name))
      }.getOrDefault(EcoHabitCategory.FOOD_ZERO_WASTE)
      EcoSavingsEntry(
        id = "eco_ai_${UUID.randomUUID().toString().take(8)}",
        title = ecoTitle,
        category = ecoCat,
        estimatedMonthlySavingsCents = ecoDollars.toLong() * 100L,
        estimatedMonthlyCo2Kg = (ecoDollars * 0.45).coerceIn(4.0, 60.0),
        isActiveHabit = true,
        notes = "Recommended by AI Family Wealth Coach."
      )
    } else null

    return GeneratedWealthCoachBundle(
      lesson = lesson,
      suggestedSinkingFund = suggestedSinkingFund,
      suggestedEcoHabit = suggestedEcoHabit,
      coachAdviceSummary = obj.optString("coachAdviceSummary", "Here is a practical plan tailored for your household.").trim()
    )
  }
}
