package com.example.familyos.domain

import android.util.Log
import com.example.familyos.model.AiLibraryBookRecommendation
import com.example.familyos.model.AiPersonalStudyPlan
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GrowthPillar
import com.example.familyos.model.LibraryBook
import com.example.familyos.model.PersonalGrowthGoal
import com.example.familyos.model.StudyArea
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
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * Firebase AI Logic mentor engine for the Home Library, Study Areas, and Family & Personal Development system.
 * Uses `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with automatic failover to `gemini-3.5-flash-lite`
 * (`ThinkingLevel.MINIMAL`) and streaming JSON schema generation (`generateContentStream`).
 */
object AiLibraryGrowthMentorEngine {
    private const val TAG = "AiLibraryGrowthMentor"
    private const val PRIMARY_MODEL = "gemini-4-hydrogen"
    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")

    private val bookRecommendationItemSchema = Schema.obj(
        properties = mapOf(
            "recommendedTitle" to Schema.string(description = "Real, high-impact book title"),
            "author" to Schema.string(description = "Book author"),
            "category" to Schema.enumeration(
                values = listOf(
                    "FICTION",
                    "PERSONAL_GROWTH",
                    "SCIENCE_TECH",
                    "HISTORY_BIOGRAPHY",
                    "PARENTING_FAMILY",
                    "KIDS_YOUTH",
                    "COOKING_HOME",
                    "ACADEMIC_REFERENCE"
                ),
                description = "Book category enum key"
            ),
            "targetMemberName" to Schema.string(description = "Which family member or 'Whole Family' this book fits best"),
            "whyItFits" to Schema.string(description = "1-2 sentences grounded in existing shelves, goals, and study zones"),
            "suggestedStudyAreaName" to Schema.string(description = "Recommended home study area for reading this book"),
            "dailyReadingHabitMinutes" to Schema.integer(description = "Recommended daily reading block in minutes (15-45)"),
            "keySkillUnlocked" to Schema.string(description = "Core skill or mindset unlocked by reading this book")
        )
    )

    private val bookRecommendationsResponseSchema = Schema.obj(
        properties = mapOf(
            "recommendations" to Schema.array(
                items = bookRecommendationItemSchema,
                description = "4 tailored book recommendations for the family library"
            )
        )
    )

    private val studyPlanResponseSchema = Schema.obj(
        properties = mapOf(
            "planTitle" to Schema.string(description = "Inspiring, concrete study & personal development plan title"),
            "focusPillar" to Schema.enumeration(
                values = listOf(
                    "INTELLECTUAL",
                    "CAREER_SKILLS",
                    "CREATIVE_ARTS",
                    "WELLNESS_MINDSET",
                    "FAMILY_LEADERSHIP",
                    "ACADEMIC_MASTERY"
                ),
                description = "Primary growth pillar"
            ),
            "weeklyTargetMinutes" to Schema.integer(description = "Realistic weekly focus minutes target (90-300)"),
            "recommendedStudyArea" to Schema.string(description = "Best matching study area in the home"),
            "dailyHabitPrompt" to Schema.string(description = "Concrete daily or weekday habit trigger & action"),
            "suggestedBookTitle" to Schema.string(description = "Companion book title (from their shelf or a new pairing)"),
            "milestones" to Schema.array(
                items = Schema.string(description = "Actionable milestone step"),
                description = "4 sequential milestones to complete this growth goal"
            ),
            "reflectionQuestion" to Schema.string(description = "Deep weekly journal reflection prompt"),
            "mentorEncouragement" to Schema.string(description = "Warm 1-2 sentence encouragement tailored to the member")
        )
    )

    private val primaryBookModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
                responseMimeType = "application/json"
                responseSchema = bookRecommendationsResponseSchema
                maxOutputTokens = 4096
                temperature = 0.45f
            }
        )
    }

    private val fallbackBookModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
                responseMimeType = "application/json"
                responseSchema = bookRecommendationsResponseSchema
                maxOutputTokens = 4096
                temperature = 0.45f
            }
        )
    }

    private val primaryStudyPlanModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
                responseMimeType = "application/json"
                responseSchema = studyPlanResponseSchema
                maxOutputTokens = 4096
                temperature = 0.45f
            }
        )
    }

    private val fallbackStudyPlanModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
                responseMimeType = "application/json"
                responseSchema = studyPlanResponseSchema
                maxOutputTokens = 4096
                temperature = 0.45f
            }
        )
    }

    private data class RawRecommendationsEnvelope(
        val recommendations: List<AiLibraryBookRecommendation>? = null
    )

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val recommendationsAdapter by lazy {
        moshi.adapter(RawRecommendationsEnvelope::class.java)
    }

    private val studyPlanAdapter by lazy {
        moshi.adapter(AiPersonalStudyPlan::class.java)
    }

    private fun isTransientFailoverError(t: Throwable): Boolean {
        if (t is TimeoutCancellationException || t is RequestTimeoutException || t is QuotaExceededException) {
            return true
        }
        if (t is ServerException) {
            val msg = t.message.orEmpty()
            if (NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            if (TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                msg.contains("overloaded", ignoreCase = true) ||
                msg.contains("rate limit", ignoreCase = true) ||
                msg.contains("quota", ignoreCase = true)
            ) {
                return true
            }
        }
        return false
    }

    private suspend fun streamModelJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String {
        suspend fun collectStream(model: GenerativeModel): String {
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val text = chunk.text
                if (!text.isNullOrEmpty()) {
                    sb.append(text)
                }
            }
            return sb.toString().trim()
        }

        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                collectStream(primary)
            }
        } catch (e: Throwable) {
            if (e is CancellationException && e !is TimeoutCancellationException) {
                throw e
            }
            currentCoroutineContext().ensureActive()
            if (!isTransientFailoverError(e)) {
                throw e
            }
            Log.w(TAG, "Primary model $PRIMARY_MODEL transient failure, failing over to $FALLBACK_MODEL", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                collectStream(fallback)
            }
        }
    }

    suspend fun generateBookRecommendations(
        householdName: String,
        activeMemberName: String,
        focusInterest: String = "",
        members: List<FamilyMember>,
        existingBooks: List<LibraryBook>,
        studyAreas: List<StudyArea>,
        growthGoals: List<PersonalGrowthGoal>
    ): Result<List<AiLibraryBookRecommendation>> = withContext(Dispatchers.IO) {
        try {
            val existingTitles = existingBooks.map { "${it.title} by ${it.author}" }.take(25)
            val studyAreaNames = studyAreas.map { "${it.name} (${it.environmentType.displayName})" }.take(8)
            val activeGoalSummaries = growthGoals.map { "${it.title} [${it.pillar.displayName}]" }.take(10)
            val memberNames = members.map { it.name }.ifEmpty { listOf(activeMemberName.ifBlank { "Family" }) }

            val prompt = """
                You are an expert Family Librarian and Personal Growth Mentor for ${householdName.ifBlank { "Family Sanctuary" }}.
                Recommend 4 high-impact books that enrich the home library and directly support the household's personal growth goals.

                Active Reader / Member: ${activeMemberName.ifBlank { "Whole Family" }}
                Family Members: ${memberNames.joinToString(", ")}
                Available Home Study Areas: ${studyAreaNames.joinToString("; ").ifBlank { "Living Room Reading Nook, Deep Focus Desk" }}
                Active Personal Growth Goals: ${activeGoalSummaries.joinToString("; ").ifBlank { "Daily reading & continuous learning" }}
                Existing Books on Shelf (DO NOT REPEAT): ${existingTitles.joinToString("; ").ifBlank { "None yet" }}
                ${if (focusInterest.isNotBlank()) "Special Reader Interest / Focus Topic: $focusInterest" else ""}

                Return 4 non-duplicative book recommendations matching the strict JSON schema.
            """.trimIndent()

            val rawJson = streamModelJson(primaryBookModel, fallbackBookModel, prompt)
            val parsed = recommendationsAdapter.fromJson(rawJson)?.recommendations.orEmpty()
                .filter { it.recommendedTitle.isNotBlank() }

            if (parsed.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("AI Mentor returned no book recommendations. Please try again.")
                )
            }
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Book recommendations timed out", e)
            Result.failure(IllegalStateException("AI book recommendation request timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Book recommendations failed", e)
            Result.failure(e)
        }
    }

    suspend fun generatePersonalStudyPlan(
        memberName: String,
        selectedPillar: GrowthPillar,
        customGoalTopic: String = "",
        existingBooks: List<LibraryBook>,
        studyAreas: List<StudyArea>,
        existingGoals: List<PersonalGrowthGoal>
    ): Result<AiPersonalStudyPlan> = withContext(Dispatchers.IO) {
        try {
            val shelfBooks = existingBooks.take(15).joinToString("; ") { "${it.title} (${it.category.displayName})" }
            val areas = studyAreas.take(6).joinToString("; ") { "${it.name} [${it.quietHoursSchedule}]" }
            val currentGoals = existingGoals.take(8).joinToString("; ") { it.title }

            val prompt = """
                You are an executive Personal Development & Study Architect.
                Design a personalized 4-milestone study and habit plan for ${memberName.ifBlank { "Family Member" }}.

                Focus Growth Pillar: ${selectedPillar.name} (${selectedPillar.displayName})
                ${if (customGoalTopic.isNotBlank()) "Specific Skill / Goal Requested: $customGoalTopic" else ""}
                Available Home Study Areas: ${areas.ifBlank { "Deep Focus Desk, Cozy Reading Nook" }}
                Books Available in Home Library: ${shelfBooks.ifBlank { "General Personal Growth Shelf" }}
                Existing Active Goals (avoid duplicating): ${currentGoals.ifBlank { "None" }}

                Return a structured study plan in strict JSON matching the schema.
            """.trimIndent()

            val rawJson = streamModelJson(primaryStudyPlanModel, fallbackStudyPlanModel, prompt)
            val parsed = studyPlanAdapter.fromJson(rawJson)
            if (parsed == null || parsed.planTitle.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("AI Mentor returned an incomplete study plan. Please try again.")
                )
            }
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Personal study plan generation timed out", e)
            Result.failure(IllegalStateException("AI study plan request timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Personal study plan generation failed", e)
            Result.failure(e)
        }
    }
}
