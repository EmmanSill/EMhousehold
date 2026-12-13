package com.example.familyos.domain

import android.util.Log
import com.example.familyos.model.EmergencyCategory
import com.example.familyos.model.EmergencyDrillStep
import com.example.familyos.model.EmergencyFlashcard
import com.example.familyos.model.EmergencyKitBucket
import com.example.familyos.model.EmergencyQuizQuestion
import com.example.familyos.model.EmergencyRoleAssignment
import com.example.familyos.model.EmergencyScenario
import com.example.familyos.model.EmergencySupplyItem
import com.example.familyos.model.FamilyMember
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

data class GeneratedEmergencyScenarioBundle(
  val scenario: EmergencyScenario,
  val flashcards: List<EmergencyFlashcard>,
  val quizQuestions: List<EmergencyQuizQuestion>,
  val suggestedSupplies: List<EmergencySupplyItem>
)

/**
 * Gemini-powered AI Custom Emergency Scenario Architect (`Firebase.ai`).
 * Generates structured family emergency playbooks with timed drill steps, kid-friendly spoken cues,
 * member role assignments, spaced-repetition flashcards, memory quizzes, and recommended kit items.
 */
object AiEmergencyScenarioEngine {

  private const val TAG = "AiEmergencyScenario"
  private const val PRIMARY_TIMEOUT_MS = 28_000L
  private const val FALLBACK_TIMEOUT_MS = 22_000L
  private val TRANSIENT_HTTP_REGEX = Regex("\\b(429|500|502|503|504)\\b")
  private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(400|401|403|404)\\b")
  private val TRANSIENT_PHRASES = listOf("unavailable", "deadline", "overloaded", "resource exhausted", "timeout")

  private val scenarioSchema = Schema.obj(
    description = "Complete structured family emergency readiness playbook, flashcards, quizzes & kit supplies",
    properties = mapOf(
      "title" to Schema.string(description = "Clear 3-6 word scenario title"),
      "subtitle" to Schema.string(description = "Short 4-8 word calm drill subtitle"),
      "summary" to Schema.string(description = "1-2 sentence overview of what the family will practice"),
      "category" to Schema.enumeration(
        values = EmergencyCategory.entries.map { it.name },
        description = "Best matching emergency category (use CUSTOM_AI for unique household situations)"
      ),
      "difficultyLabel" to Schema.string(description = "Short badge like 'Essential', 'High Priority', or 'Kid Practice'"),
      "requiredKitTags" to Schema.array(
        items = Schema.string(description = "Short item name"),
        description = "2 to 5 essential items to grab or verify"
      ),
      "keyRules" to Schema.array(
        items = Schema.string(description = "Memorable 1-sentence safety rule"),
        description = "3 to 4 golden rules to remember under stress"
      ),
      "steps" to Schema.array(
        description = "4 to 6 sequential, timed drill steps",
        items = Schema.obj(
          properties = mapOf(
            "title" to Schema.string(description = "Short imperative step title (3-6 words)"),
            "actionInstruction" to Schema.string(description = "Clear adult action guidance (1-2 sentences)"),
            "spokenPrompt" to Schema.string(description = "Calm natural voice script to read aloud during live drill"),
            "kidCue" to Schema.string(description = "Reassuring, empowering 1-sentence instruction for kids"),
            "targetSeconds" to Schema.integer(description = "Target seconds for this step (15 to 45)"),
            "assignedRoleTag" to Schema.enumeration(
              values = listOf("LEAD", "SUPPORT", "KID_HELPER", "ALL"),
              description = "Primary role for this step"
            ),
            "criticalWarning" to Schema.string(description = "Optional short safety warning or practice-only reminder")
          ),
          optionalProperties = listOf("criticalWarning")
        )
      ),
      "roles" to Schema.array(
        description = "3 household role assignments (LEAD, SUPPORT, KID_HELPER)",
        items = Schema.obj(
          properties = mapOf(
            "roleTag" to Schema.enumeration(values = listOf("LEAD", "SUPPORT", "KID_HELPER")),
            "roleTitle" to Schema.string(description = "Clear positive role name"),
            "kidFriendlyDescription" to Schema.string(description = "Simple 1-sentence responsibility"),
            "isKidRole" to Schema.boolean(description = "True if suitable for children/teens")
          )
        )
      ),
      "flashcards" to Schema.array(
        description = "3 to 4 quick reflex flashcards",
        items = Schema.obj(
          properties = mapOf(
            "prompt" to Schema.string(description = "Short what-if question"),
            "answer" to Schema.string(description = "Crisp correct action answer"),
            "kidHint" to Schema.string(description = "Short memorable kid cue")
          )
        )
      ),
      "quizzes" to Schema.array(
        description = "3 to 4 multiple choice memory quiz questions",
        items = Schema.obj(
          properties = mapOf(
            "question" to Schema.string(description = "Practical scenario question"),
            "options" to Schema.array(
              items = Schema.string(description = "Answer choice"),
              description = "Exactly 4 short answer choices"
            ),
            "correctIndex" to Schema.integer(description = "0-based index of the single best answer (0..3)"),
            "explanation" to Schema.string(description = "1-sentence explanation of why this is safest")
          )
        )
      ),
      "suggestedSupplies" to Schema.array(
        description = "2 to 4 emergency supply items to track in kits",
        items = Schema.obj(
          properties = mapOf(
            "name" to Schema.string(description = "Supply item name"),
            "bucket" to Schema.enumeration(values = EmergencyKitBucket.entries.map { it.name }),
            "quantityTarget" to Schema.integer(description = "Recommended quantity (1..10)"),
            "unit" to Schema.string(description = "Unit like pcs, bottles, packs")
          )
        )
      )
    ),
    optionalProperties = listOf("suggestedSupplies")
  )

  private fun buildConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = scenarioSchema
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

  suspend fun generateCustomScenario(
    userPrompt: String,
    members: List<FamilyMember>,
    emergencyNumber: String = "911"
  ): Result<GeneratedEmergencyScenarioBundle> {
    val cleanPrompt = userPrompt.trim()
    if (cleanPrompt.isBlank()) {
      return Result.failure(IllegalArgumentException("Please describe the emergency scenario you want to practice."))
    }
    return try {
      val memberRoster = if (members.isEmpty()) {
        "Parents and children"
      } else {
        members.joinToString(", ") { "${it.name} (${it.role})" }
      }
      val fullPrompt = """
        Create a calm, practical, age-appropriate Family Emergency Readiness Training playbook for this household scenario:
        "$cleanPrompt"

        Household members: $memberRoster
        Local emergency number: $emergencyNumber

        Guidelines:
        - Keep instructions calm, empowering, and memorable for building real muscle memory—never scary or graphic.
        - Make spoken prompts crisp and natural for an offline Text-to-Speech drill coach.
        - Include kid-safe cues so children feel confident helping.
        - If the scenario involves medical care or danger, remind the family to dial $emergencyNumber in a real crisis and practice safely (e.g., mime/pillow, never real force).
        - Output strictly valid JSON matching the schema.
      """.trimIndent()

      val response = runWithFallback { model -> model.generateContent(fullPrompt) }
      val rawText = response.text?.trim().orEmpty()
      if (rawText.isBlank()) {
        return Result.failure(IllegalStateException("AI returned an empty scenario response. Please try again."))
      }
      Result.success(parseGeneratedBundle(rawText, members))
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Log.e(TAG, "Custom scenario generation failed", e)
      Result.failure(Exception(e.message ?: "Unable to generate custom scenario right now. Check connection and try again."))
    }
  }

  private fun parseGeneratedBundle(
    rawJson: String,
    members: List<FamilyMember>
  ): GeneratedEmergencyScenarioBundle {
    val cleaned = rawJson
      .removePrefix("```json")
      .removePrefix("```")
      .removeSuffix("```")
      .trim()
    val obj = JSONObject(cleaned)
    val now = System.currentTimeMillis()
    val scenarioId = "sc_ai_${UUID.randomUUID().toString().take(8)}"

    val category = runCatching {
      EmergencyCategory.valueOf(obj.optString("category", EmergencyCategory.CUSTOM_AI.name))
    }.getOrDefault(EmergencyCategory.CUSTOM_AI)

    val requiredKitTags = mutableListOf<String>()
    val kitArr = obj.optJSONArray("requiredKitTags")
    if (kitArr != null) {
      for (i in 0 until kitArr.length()) {
        kitArr.optString(i).trim().takeIf { it.isNotBlank() }?.let { requiredKitTags.add(it) }
      }
    }

    val keyRules = mutableListOf<String>()
    val rulesArr = obj.optJSONArray("keyRules")
    if (rulesArr != null) {
      for (i in 0 until rulesArr.length()) {
        rulesArr.optString(i).trim().takeIf { it.isNotBlank() }?.let { keyRules.add(it) }
      }
    }

    val steps = mutableListOf<EmergencyDrillStep>()
    val stepsArr = obj.optJSONArray("steps")
    if (stepsArr != null) {
      for (i in 0 until stepsArr.length()) {
        val s = stepsArr.optJSONObject(i) ?: continue
        val title = s.optString("title").trim().ifBlank { "Action Step ${i + 1}" }
        val action = s.optString("actionInstruction").trim()
        val spoken = s.optString("spokenPrompt").trim().ifBlank { "$title. $action" }
        val kid = s.optString("kidCue").trim().ifBlank { "Follow the grown-up calmly and listen carefully!" }
        val secs = s.optInt("targetSeconds", 20).coerceIn(10, 90)
        val roleTag = s.optString("assignedRoleTag", "ALL").trim().ifBlank { "ALL" }
        val warning = s.optString("criticalWarning", "").trim()
        steps.add(
          EmergencyDrillStep(
            id = "${scenarioId}_step_$i",
            orderIndex = i,
            title = title,
            actionInstruction = action,
            spokenPrompt = spoken,
            kidCue = kid,
            targetSeconds = secs,
            assignedRoleTag = roleTag,
            criticalWarning = warning
          )
        )
      }
    }

    val adult1 = members.firstOrNull {
      it.role.contains("Parent", true) || it.role.contains("Adult", true) || it.role.contains("Admin", true)
    } ?: members.firstOrNull()
    val adult2 = members.drop(1).firstOrNull() ?: adult1
    val kid1 = members.firstOrNull {
      it.role.contains("Child", true) || it.role.contains("Kid", true) || it.role.contains("Teen", true)
    }

    val roles = mutableListOf<EmergencyRoleAssignment>()
    val rolesArr = obj.optJSONArray("roles")
    if (rolesArr != null) {
      for (i in 0 until rolesArr.length()) {
        val r = rolesArr.optJSONObject(i) ?: continue
        val tag = r.optString("roleTag", "ALL").trim().ifBlank { "ALL" }
        val isKid = r.optBoolean("isKidRole", tag == "KID_HELPER")
        val assignee = when {
          isKid -> kid1 ?: adult2
          tag == "SUPPORT" -> adult2
          else -> adult1
        }
        roles.add(
          EmergencyRoleAssignment(
            roleTag = tag,
            roleTitle = r.optString("roleTitle", "Safety Helper").trim(),
            kidFriendlyDescription = r.optString("kidFriendlyDescription", "").trim(),
            assignedMemberId = assignee?.id.orEmpty(),
            assignedMemberName = assignee?.name.orEmpty(),
            isKidRole = isKid
          )
        )
      }
    }

    val targetDuration = steps.sumOf { it.targetSeconds }.coerceIn(45, 300)
    val scenario = EmergencyScenario(
      id = scenarioId,
      category = category,
      title = obj.optString("title", "Custom Family Safety Drill").trim(),
      subtitle = obj.optString("subtitle", "Personalized household readiness drill").trim(),
      summary = obj.optString("summary", "").trim(),
      targetDurationSeconds = targetDuration,
      difficultyLabel = obj.optString("difficultyLabel", "Custom AI").trim(),
      requiredKitTags = requiredKitTags,
      keyRules = keyRules,
      steps = steps,
      roleAssignments = roles,
      isCustomAi = true,
      updatedAtMillis = now
    )

    val flashcards = mutableListOf<EmergencyFlashcard>()
    val fcArr = obj.optJSONArray("flashcards")
    if (fcArr != null) {
      for (i in 0 until fcArr.length()) {
        val f = fcArr.optJSONObject(i) ?: continue
        val prompt = f.optString("prompt").trim()
        val answer = f.optString("answer").trim()
        if (prompt.isNotBlank() && answer.isNotBlank()) {
          flashcards.add(
            EmergencyFlashcard(
              id = "${scenarioId}_fc_$i",
              scenarioId = scenarioId,
              category = category,
              prompt = prompt,
              answer = answer,
              kidHint = f.optString("kidHint", "").trim(),
              nextReviewAtMillis = now
            )
          )
        }
      }
    }

    val quizzes = mutableListOf<EmergencyQuizQuestion>()
    val qzArr = obj.optJSONArray("quizzes")
    if (qzArr != null) {
      for (i in 0 until qzArr.length()) {
        val q = qzArr.optJSONObject(i) ?: continue
        val question = q.optString("question").trim()
        val optsArr = q.optJSONArray("options")
        val opts = mutableListOf<String>()
        if (optsArr != null) {
          for (j in 0 until optsArr.length()) {
            optsArr.optString(j).trim().takeIf { it.isNotBlank() }?.let { opts.add(it) }
          }
        }
        if (question.isNotBlank() && opts.size >= 2) {
          quizzes.add(
            EmergencyQuizQuestion(
              id = "${scenarioId}_qz_$i",
              scenarioId = scenarioId,
              category = category,
              question = question,
              options = opts,
              correctIndex = q.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex),
              explanation = q.optString("explanation", "").trim()
            )
          )
        }
      }
    }

    val supplies = mutableListOf<EmergencySupplyItem>()
    val supArr = obj.optJSONArray("suggestedSupplies")
    if (supArr != null) {
      for (i in 0 until supArr.length()) {
        val s = supArr.optJSONObject(i) ?: continue
        val name = s.optString("name").trim()
        if (name.isNotBlank()) {
          val bucket = runCatching {
            EmergencyKitBucket.valueOf(s.optString("bucket", EmergencyKitBucket.GO_BAG.name))
          }.getOrDefault(EmergencyKitBucket.GO_BAG)
          supplies.add(
            EmergencySupplyItem(
              id = "${scenarioId}_sup_$i",
              bucket = bucket,
              name = name,
              quantityTarget = s.optInt("quantityTarget", 1).coerceIn(1, 20),
              quantityPacked = 0,
              unit = s.optString("unit", "pcs").trim().ifBlank { "pcs" },
              notes = "Recommended for ${scenario.title}"
            )
          )
        }
      }
    }

    return GeneratedEmergencyScenarioBundle(
      scenario = scenario,
      flashcards = flashcards,
      quizQuestions = quizzes,
      suggestedSupplies = supplies
    )
  }
}
