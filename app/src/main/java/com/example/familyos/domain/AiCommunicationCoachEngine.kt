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

/**
 * Gemini-powered AI Communication, Ethical Leadership & Social Psychology Coach (`Firebase.ai`).
 *
 * Capabilities:
 * 1. Streaming Interactive Roleplay Partner (realistic in-character counterpart turns)
 * 2. Structured 5-Axis Roleplay Feedback & Coaching Rubric
 * 3. 4-Tone Message & Speech Clarity Rewriter with psychological rationale
 * 4. Tough-Conversation 5-Step Script Polisher (privacy-first: role/context only, no PII)
 * 5. Custom Age-Tiered Family Lesson & Quiz Generator
 */
object AiCommunicationCoachEngine {

  private const val TAG = "AiCommCoach"
  private const val PRIMARY_MODEL = "gemini-4-hydrogen"
  private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
  private const val PRIMARY_TIMEOUT_MS = 26_000L
  private const val FALLBACK_TIMEOUT_MS = 22_000L
  private val TRANSIENT_HTTP_REGEX = Regex("\\b(429|500|502|503|504)\\b")
  private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(400|401|403|404)\\b")
  private val TRANSIENT_PHRASES = listOf("unavailable", "deadline", "overloaded", "resource exhausted", "timeout")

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

  // ---- 1. STREAMING ROLEPLAY PARTNER ----
  private fun roleplayTextModel(modelName: String, level: ThinkingLevel) =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        maxOutputTokens = 1024
        thinkingConfig = thinkingConfig { thinkingLevel = level }
      }
    )

  private val primaryRoleplayModel by lazy { roleplayTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
  private val fallbackRoleplayModel by lazy { roleplayTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

  suspend fun streamRoleplayCounterpartReply(
    scenarioTitle: String,
    counterpartRole: String,
    ageTier: CommunicationAgeTier,
    coachingGoal: String,
    transcript: List<RoleplayTurn>,
    onPartialText: (String) -> Unit
  ): Result<String> {
    val historyText = transcript.joinToString("\n") { turn ->
      val speaker = if (turn.isUser) "Learner" else counterpartRole
      "$speaker: ${turn.text}"
    }
    val prompt = """
      You are roleplaying as "$counterpartRole" in a realistic communication practice exercise.
      Scenario: $scenarioTitle
      Learner age group: ${ageTier.label}
      Practice goal: $coachingGoal

      Rules:
      - Stay 100% in character as $counterpartRole. Do NOT break character or give coaching notes yet.
      - Respond naturally in 2–3 crisp, spoken sentences.
      - React authentically: if the learner uses empathy, calm authority, or clear options, soften realistically; if they rush, blame, or hedge, respond with realistic human pushback (always age-appropriate and respectful).
      - No stage directions or markdown asterisks—just natural spoken dialogue.

      Conversation so far:
      $historyText

      Respond as $counterpartRole:
    """.trimIndent()

    return try {
      val finalReply = runWithFallback(primaryRoleplayModel, fallbackRoleplayModel) { model ->
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val piece = chunk.text.orEmpty()
          if (piece.isNotEmpty()) {
            sb.append(piece)
            onPartialText(sb.toString())
          }
        }
        sb.toString().trim()
      }
      if (finalReply.isBlank()) {
        Result.failure(IllegalStateException("Counterpart did not reply. Please try again."))
      } else {
        Result.success(finalReply)
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(Exception(friendlyError(e)))
    }
  }

  // ---- 2. STRUCTURED 5-AXIS ROLEPLAY RUBRIC COACH ----
  private val rubricSchema = Schema.obj(
    description = "Structured 5-axis communication coaching evaluation for a roleplay transcript",
    properties = mapOf(
      "clarityScore" to Schema.integer(description = "Articulation & clarity score 1..100"),
      "empathyScore" to Schema.integer(description = "Empathy & warmth score 1..100"),
      "respectAuthorityScore" to Schema.integer(description = "Calm authority, boundaries & respect score 1..100"),
      "listeningScore" to Schema.integer(description = "Active listening & responsiveness score 1..100"),
      "ethicalInfluenceScore" to Schema.integer(description = "Ethical persuasion & psychological poise score 1..100"),
      "summaryFeedback" to Schema.string(description = "Warm, specific 2-3 sentence coaching summary"),
      "strengths" to Schema.array(
        items = Schema.string(description = "Specific strength observed in the learner's lines"),
        description = "2 to 3 strengths"
      ),
      "sayThisInstead" to Schema.array(
        description = "2 concrete phrasing upgrades from weak/average lines to master-level phrasing",
        items = Schema.obj(
          properties = mapOf(
            "weakPhrase" to Schema.string(description = "What the learner said or a common weaker phrasing"),
            "strongPhrase" to Schema.string(description = "Elevated, articulate, ethical upgrade"),
            "whyItLandsBetter" to Schema.string(description = "Short psychological reason why it commands more respect")
          )
        )
      )
    )
  )

  private fun structuredModel(modelName: String, level: ThinkingLevel, schema: Schema) =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
      }
    )

  private val primaryRubricModel by lazy { structuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, rubricSchema) }
  private val fallbackRubricModel by lazy { structuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, rubricSchema) }

  suspend fun evaluateRoleplaySession(
    scenarioTitle: String,
    counterpartRole: String,
    ageTier: CommunicationAgeTier,
    coachingGoal: String,
    transcript: List<RoleplayTurn>
  ): Result<RoleplayRubricScore> {
    val historyText = transcript.joinToString("\n") { turn ->
      val speaker = if (turn.isUser) "Learner" else counterpartRole
      "$speaker: ${turn.text}"
    }
    val prompt = """
      You are an elite, encouraging executive communication and ethical social psychology coach evaluating a family member's roleplay session.
      Scenario: $scenarioTitle
      Counterpart: $counterpartRole
      Age Tier: ${ageTier.label}
      Goal: $coachingGoal

      Transcript:
      $historyText

      Grade fairly for their age tier (${ageTier.label}), reward ethical influence, calm boundaries, clarity, and empathy, and provide concrete "Say This Instead" phrasing upgrades.
    """.trimIndent()

    return try {
      val rawJson = runWithFallback(primaryRubricModel, fallbackRubricModel) { model ->
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
        sb.toString().trim()
      }
      val obj = JSONObject(extractJsonObject(rawJson))
      val clarity = obj.optInt("clarityScore", 78).coerceIn(1, 100)
      val empathy = obj.optInt("empathyScore", 80).coerceIn(1, 100)
      val respect = obj.optInt("respectAuthorityScore", 78).coerceIn(1, 100)
      val listening = obj.optInt("listeningScore", 78).coerceIn(1, 100)
      val influence = obj.optInt("ethicalInfluenceScore", 76).coerceIn(1, 100)
      val overall = ((clarity + empathy + respect + listening + influence) / 5.0).toInt().coerceIn(1, 100)

      val strengths = mutableListOf<String>()
      obj.optJSONArray("strengths")?.let { arr ->
        for (i in 0 until arr.length()) {
          arr.optString(i).takeIf { it.isNotBlank() }?.let(strengths::add)
        }
      }
      val swaps = mutableListOf<PhrasingSwap>()
      obj.optJSONArray("sayThisInstead")?.let { arr ->
        for (i in 0 until arr.length()) {
          val item = arr.optJSONObject(i) ?: continue
          val strong = item.optString("strongPhrase").trim()
          if (strong.isNotBlank()) {
            swaps.add(
              PhrasingSwap(
                weakPhrase = item.optString("weakPhrase").trim(),
                strongPhrase = strong,
                whyItLandsBetter = item.optString("whyItLandsBetter").trim()
              )
            )
          }
        }
      }
      Result.success(
        RoleplayRubricScore(
          clarityScore = clarity,
          empathyScore = empathy,
          respectAuthorityScore = respect,
          listeningScore = listening,
          ethicalInfluenceScore = influence,
          overallScore = overall,
          strengths = strengths,
          sayThisInstead = swaps,
          summaryFeedback = obj.optString("summaryFeedback").trim()
        )
      )
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(Exception(friendlyError(e)))
    }
  }

  // ---- 3. 4-TONE MESSAGE & SPEECH CLARITY REWRITER ----
  private val rewriteSchema = Schema.obj(
    description = "Four ethical tone rewrites of a user's message or speech with psychological reasoning",
    properties = mapOf(
      "variations" to Schema.array(
        description = "Exactly 4 rewrites covering WARM_CLEAR, CALM_AUTHORITY, EXECUTIVE_CONCISE, DE_ESCALATING_EMPATHY",
        items = Schema.obj(
          properties = mapOf(
            "tone" to Schema.enumeration(
              values = RewriteTone.entries.map { it.name },
              description = "Target rewrite tone"
            ),
            "rewrittenText" to Schema.string(description = "Ready-to-send polished phrasing"),
            "psychologyNote" to Schema.string(description = "1-sentence explanation of the social psychology principle that makes this version land better")
          )
        )
      )
    )
  )

  private val primaryRewriteModel by lazy { structuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, rewriteSchema) }
  private val fallbackRewriteModel by lazy { structuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, rewriteSchema) }

  suspend fun rewriteMessageOrSpeech(
    draftText: String,
    goalLabel: String,
    audienceContext: String
  ): Result<List<RewriteVariation>> {
    val prompt = """
      You are a master rhetoric, diplomatic communication, and ethical social psychology editor.
      Rewrite the user's draft message or short speech into 4 distinct, ready-to-use variations:
      1. WARM_CLEAR — approachable, crystal clear, zero hedging.
      2. CALM_AUTHORITY — poised, firm boundaries, commands quiet respect without hostility.
      3. EXECUTIVE_CONCISE — crisp BLUF brevity, high-impact verbs, zero fluff.
      4. DE_ESCALATING_EMPATHY — tactical empathy, lowers defensiveness, invites collaboration.

      Goal: $goalLabel
      Audience / Context: ${audienceContext.ifBlank { "General family, friend, or workplace communication" }}
      Original Draft:
      "$draftText"

      Keep every rewrite 100% honest, ethical, natural-sounding, and dignified.
    """.trimIndent()

    return try {
      val rawJson = runWithFallback(primaryRewriteModel, fallbackRewriteModel) { model ->
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
        sb.toString().trim()
      }
      val obj = JSONObject(extractJsonObject(rawJson))
      val results = mutableListOf<RewriteVariation>()
      obj.optJSONArray("variations")?.let { arr ->
        for (i in 0 until arr.length()) {
          val item = arr.optJSONObject(i) ?: continue
          val toneName = item.optString("tone")
          val tone = RewriteTone.entries.firstOrNull { it.name == toneName } ?: continue
          val text = item.optString("rewrittenText").trim()
          if (text.isNotBlank()) {
            results.add(
              RewriteVariation(
                tone = tone,
                rewrittenText = text,
                psychologyNote = item.optString("psychologyNote").trim()
              )
            )
          }
        }
      }
      if (results.isEmpty()) {
        Result.failure(IllegalStateException("Could not generate rewrites. Please try again."))
      } else {
        Result.success(results.sortedBy { it.tone.ordinal })
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(Exception(friendlyError(e)))
    }
  }

  // ---- 4. TOUGH-CONVERSATION 5-STEP SCRIPT POLISHER ----
  private val toughPlanSchema = Schema.obj(
    description = "Structured 5-step diplomatic script for a tough conversation",
    properties = mapOf(
      "groundedIntent" to Schema.string(description = "1-sentence grounded emotional intention"),
      "respectfulOpening" to Schema.string(description = "Warm, non-defensive opening sentence"),
      "clearTruth" to Schema.string(description = "Objective, fact-based core observation without blame"),
      "boundaryOrProposal" to Schema.string(description = "Clear boundary or two-option win-win proposal"),
      "deEscalationLine" to Schema.string(description = "Calm empathy + reset sentence if emotions spike"),
      "notes" to Schema.string(description = "1 short body-language & vocal pacing tip")
    )
  )

  private val primaryPlanModel by lazy { structuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, toughPlanSchema) }
  private val fallbackPlanModel by lazy { structuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, toughPlanSchema) }

  suspend fun polishToughConversationPlan(
    contactLabel: String,
    relationshipContext: String,
    goalTitle: String,
    existingNotes: String
  ): Result<ToughConversationPlan> {
    val prompt = """
      Help a family member prepare a dignified, calm, high-respect tough conversation script.
      Person (first name / role only): $contactLabel
      Relationship context: ${relationshipContext.ifBlank { "Important relationship" }}
      Goal of the talk: $goalTitle
      Extra context from user: ${existingNotes.ifBlank { "Keep it honest, warm, and clear." }}

      Craft natural, spoken lines that combine tactical empathy, calm authority, and win-win respect.
    """.trimIndent()

    return try {
      val rawJson = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
        sb.toString().trim()
      }
      val obj = JSONObject(extractJsonObject(rawJson))
      Result.success(
        ToughConversationPlan(
          contactName = contactLabel,
          contactContextSummary = relationshipContext,
          goalTitle = goalTitle,
          groundedIntent = obj.optString("groundedIntent").trim(),
          respectfulOpening = obj.optString("respectfulOpening").trim(),
          clearTruth = obj.optString("clearTruth").trim(),
          boundaryOrProposal = obj.optString("boundaryOrProposal").trim(),
          deEscalationLine = obj.optString("deEscalationLine").trim(),
          notes = obj.optString("notes").trim()
        )
      )
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Result.failure(Exception(friendlyError(e)))
    }
  }

  // ---- 5. CUSTOM AGE-TIERED LESSON GENERATOR ----
  private val customLessonSchema = Schema.obj(
    description = "Custom family communication, ethical leadership, or social psychology lesson",
    properties = mapOf(
      "title" to Schema.string(description = "Crisp 3-7 word lesson title"),
      "subtitle" to Schema.string(description = "5-10 word practical subtitle"),
      "pillar" to Schema.enumeration(values = CommunicationPillar.entries.map { it.name }, description = "Best matching pillar"),
      "coreConcept" to Schema.string(description = "Clear 2-3 sentence educational core concept"),
      "keyPrinciples" to Schema.array(items = Schema.string(description = "Actionable principle"), description = "3 concrete principles"),
      "phrasingSwaps" to Schema.array(
        description = "2 weak-vs-strong phrasing upgrades",
        items = Schema.obj(
          properties = mapOf(
            "weakPhrase" to Schema.string(description = "Common weaker wording"),
            "strongPhrase" to Schema.string(description = "Articulate, high-respect wording"),
            "whyItLandsBetter" to Schema.string(description = "Short psychological explanation")
          )
        )
      ),
      "scenarioPrompt" to Schema.string(description = "Relatable real-life dilemma"),
      "scenarioChoices" to Schema.array(
        description = "2 to 3 choices",
        items = Schema.obj(
          properties = mapOf(
            "label" to Schema.string(description = "Choice action"),
            "feedback" to Schema.string(description = "Encouraging coaching feedback"),
            "isRecommended" to Schema.boolean(description = "True for the single best choice")
          )
        )
      ),
      "tryTodayAction" to Schema.string(description = "1 concrete action to practice today"),
      "quizQuestions" to Schema.array(
        description = "2 mastery quiz questions",
        items = Schema.obj(
          properties = mapOf(
            "question" to Schema.string(description = "Quiz question"),
            "options" to Schema.array(items = Schema.string(description = "Option"), description = "4 short options"),
            "correctIndex" to Schema.integer(description = "0..3 correct index"),
            "explanation" to Schema.string(description = "1-sentence explanation")
          )
        )
      )
    )
  )

  private val primaryLessonModel by lazy { structuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, customLessonSchema) }
  private val fallbackLessonModel by lazy { structuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, customLessonSchema) }

  suspend fun generateCustomLesson(
    topicRequest: String,
    ageTier: CommunicationAgeTier
  ): Result<CommunicationLessonModule> {
    val prompt = """
      Create a practical, inspiring, ethical family communication & leadership lesson.
      Requested topic: "$topicRequest"
      Target age tier: ${ageTier.label} (${ageTier.focusSummary})

      Ensure all psychology or persuasion techniques are strictly ethical, respect-building, and practical for real everyday conversations.
    """.trimIndent()

    return try {
      val rawJson = runWithFallback(primaryLessonModel, fallbackLessonModel) { model ->
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
        sb.toString().trim()
      }
      val obj = JSONObject(extractJsonObject(rawJson))
      val pillar = CommunicationPillar.entries.firstOrNull { it.name == obj.optString("pillar") }
        ?: CommunicationPillar.SOCIAL_PSYCHOLOGY

      val principles = mutableListOf<String>()
      obj.optJSONArray("keyPrinciples")?.let { arr ->
        for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let(principles::add)
      }
      val swaps = mutableListOf<PhrasingSwap>()
      obj.optJSONArray("phrasingSwaps")?.let { arr ->
        for (i in 0 until arr.length()) {
          val s = arr.optJSONObject(i) ?: continue
          swaps.add(
            PhrasingSwap(
              weakPhrase = s.optString("weakPhrase").trim(),
              strongPhrase = s.optString("strongPhrase").trim(),
              whyItLandsBetter = s.optString("whyItLandsBetter").trim()
            )
          )
        }
      }
      val choices = mutableListOf<CommunicationScenarioChoice>()
      obj.optJSONArray("scenarioChoices")?.let { arr ->
        for (i in 0 until arr.length()) {
          val c = arr.optJSONObject(i) ?: continue
          choices.add(
            CommunicationScenarioChoice(
              label = c.optString("label").trim(),
              feedback = c.optString("feedback").trim(),
              isRecommended = c.optBoolean("isRecommended", false)
            )
          )
        }
      }
      val quizzes = mutableListOf<CommunicationQuizQuestion>()
      obj.optJSONArray("quizQuestions")?.let { arr ->
        for (i in 0 until arr.length()) {
          val q = arr.optJSONObject(i) ?: continue
          val opts = mutableListOf<String>()
          q.optJSONArray("options")?.let { oArr ->
            for (j in 0 until oArr.length()) oArr.optString(j).takeIf { it.isNotBlank() }?.let(opts::add)
          }
          if (opts.size >= 2) {
            quizzes.add(
              CommunicationQuizQuestion(
                question = q.optString("question").trim(),
                options = opts,
                correctIndex = q.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex),
                explanation = q.optString("explanation").trim()
              )
            )
          }
        }
      }
      Result.success(
        CommunicationLessonModule(
          id = "ai_comm_${UUID.randomUUID().toString().take(8)}",
          pillar = pillar,
          ageTier = ageTier,
          title = obj.optString("title").ifBlank { topicRequest.take(48) },
          subtitle = obj.optString("subtitle").ifBlank { "Custom AI family communication lesson" },
          estimatedMinutes = 5,
          coreConcept = obj.optString("coreConcept").trim(),
          keyPrinciples = principles,
          phrasingSwaps = swaps,
          scenarioPrompt = obj.optString("scenarioPrompt").trim(),
          scenarioChoices = choices,
          tryTodayAction = obj.optString("tryTodayAction").trim(),
          quizQuestions = quizzes,
          isAiGenerated = true
        )
      )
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
      e is TimeoutCancellationException || "timeout" in msg -> "AI coach timed out. Please try again."
      e is QuotaExceededException || "429" in msg -> "AI coach is momentarily busy. Please retry in a few seconds."
      "network" in msg || "unable to resolve" in msg -> "No internet connection—offline drills, lessons & psychology cards are ready anytime."
      else -> "AI coach could not complete that request right now. Please try again."
    }
  }
}
