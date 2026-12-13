package com.example.familyos.domain

import android.util.Log
import com.example.familyos.model.CivicRightsScenarioGuide
import com.example.familyos.model.CivicRightsScenarioType
import com.example.familyos.model.EmergencyHotlineCategory
import com.example.familyos.model.NationalEmergencyContact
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

data class NationalCountryLookupResult(
  val countryCode: String,
  val countryName: String,
  val primaryEmergencyNumber: String,
  val contacts: List<NationalEmergencyContact>
)

/**
 * Gemini-powered (`Firebase.ai`) optional lookup for:
 * 1. National emergency contacts for any country worldwide beyond the 11 built-in offline presets.
 * 2. Country-tailored Know-Your-Rights calm scripts, protective actions, and legal-aid pointers.
 */
object NationalSafetyAiService {

  private const val TAG = "NationalSafetyAi"
  private const val PRIMARY_TIMEOUT_MS = 25_000L
  private const val FALLBACK_TIMEOUT_MS = 22_000L

  private val countryContactsSchema = Schema.obj(
    description = "Verified national emergency telephone numbers for a requested country",
    properties = mapOf(
      "countryCode" to Schema.string(description = "2-letter ISO country code in uppercase, e.g. FR, JP, BR, JM"),
      "countryName" to Schema.string(description = "Official country name"),
      "primaryEmergencyNumber" to Schema.string(description = "Main unified or police emergency dial code"),
      "contacts" to Schema.array(
        description = "4 to 6 key national emergency and civic safety numbers",
        items = Schema.obj(
          properties = mapOf(
            "label" to Schema.string(description = "Short clear service name, e.g. Police Emergency"),
            "number" to Schema.string(description = "Dialable emergency phone number digits"),
            "category" to Schema.enumeration(
              values = EmergencyHotlineCategory.entries.map { it.name },
              description = "Best matching hotline category"
            ),
            "description" to Schema.string(description = "1 concise sentence explaining when to call"),
            "availabilityNote" to Schema.string(description = "Short badge like '24/7 Toll-Free' or '24/7 Emergency'"),
            "pinByDefault" to Schema.boolean(description = "True for the top 3-4 most urgent numbers")
          )
        )
      )
    )
  )

  private val rightsGuideSchema = Schema.obj(
    description = "Country-tailored educational Know-Your-Rights calm-script & protective-action guide",
    properties = mapOf(
      "summary" to Schema.string(description = "2 concise sentences naming the country's relevant constitutional/statutory rights baseline"),
      "calmSpokenScripts" to Schema.array(
        items = Schema.string(description = "Short, calm, respectful verbatim sentence to read aloud"),
        description = "4 practical verbatim calm scripts"
      ),
      "protectiveActions" to Schema.array(
        items = Schema.string(description = "Concrete lawful protective step"),
        description = "4 clear protective actions"
      ),
      "avoidActions" to Schema.array(
        items = Schema.string(description = "Common mistake or escalation risk to avoid"),
        description = "3 safety boundaries to avoid"
      ),
      "documentationChecklist" to Schema.array(
        items = Schema.string(description = "Specific detail to document"),
        description = "4 items to record or document"
      ),
      "legalAidResource" to Schema.string(description = "Real national legal aid agency, ombudsman, or bar referral resource for this country")
    )
  )

  private fun primaryModel(schema: Schema): GenerativeModel = Firebase.ai.generativeModel(
    modelName = "gemini-4-hydrogen",
    generationConfig = generationConfig {
      responseMimeType = "application/json"
      responseSchema = schema
      temperature = 0.2f
      maxOutputTokens = 4096
      thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
    }
  )

  private fun fallbackModel(schema: Schema): GenerativeModel = Firebase.ai.generativeModel(
    modelName = "gemini-3.5-flash-lite",
    generationConfig = generationConfig {
      responseMimeType = "application/json"
      responseSchema = schema
      temperature = 0.2f
      maxOutputTokens = 4096
      thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
    }
  )

  private suspend fun runWithFailover(schema: Schema, prompt: String): String {
    try {
      val text = withTimeout(PRIMARY_TIMEOUT_MS) {
        primaryModel(schema).generateContent(prompt).text
      }
      if (!text.isNullOrBlank()) return text
    } catch (ce: CancellationException) {
      if (ce !is TimeoutCancellationException) throw ce
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out, trying fallback")
    } catch (e: Exception) {
      if (e is QuotaExceededException || e is ServerException || e is RequestTimeoutException || e.message?.contains("503") == true) {
        Log.w(TAG, "Primary model transient failure (${e.message}), trying fallback")
      } else {
        Log.w(TAG, "Primary model failed (${e.message}), trying fallback")
      }
    }

    val fallbackText = withTimeout(FALLBACK_TIMEOUT_MS) {
      fallbackModel(schema).generateContent(prompt).text
    }
    return fallbackText?.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("AI returned an empty response. Please try again.")
  }

  suspend fun lookupCountryHotlines(countryQuery: String): Result<NationalCountryLookupResult> {
    val cleanQuery = countryQuery.trim()
    if (cleanQuery.isBlank()) {
      return Result.failure(IllegalArgumentException("Enter a country name to look up."))
    }
    return try {
      val prompt = """
        Provide the verified national emergency telephone numbers for "$cleanQuery".
        Include Police, Ambulance/Medical, Fire, Mental Health/Crisis (if available), Family/Child Protection (if available), and Legal Aid or Civic Ombudsman (if available).
        Use accurate, official dialable numbers only. Do not invent fake phone numbers—if a specialized helpline is uncertain, omit it and include only reliable official emergency numbers.
      """.trimIndent()

      val raw = runWithFailover(countryContactsSchema, prompt)
      val json = JSONObject(raw)
      val code = json.optString("countryCode", cleanQuery.take(2)).uppercase().ifBlank { "XX" }
      val name = json.optString("countryName", cleanQuery).ifBlank { cleanQuery }
      val primaryNum = json.optString("primaryEmergencyNumber", "112").ifBlank { "112" }
      val arr = json.optJSONArray("contacts")
      val list = mutableListOf<NationalEmergencyContact>()
      if (arr != null) {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val label = obj.optString("label").trim()
          val number = obj.optString("number").trim()
          if (label.isBlank() || number.isBlank()) continue
          val cat = runCatching {
            EmergencyHotlineCategory.valueOf(obj.optString("category", "POLICE_EMERGENCY"))
          }.getOrDefault(EmergencyHotlineCategory.POLICE_EMERGENCY)
          list.add(
            NationalEmergencyContact(
              id = "ai_${code.lowercase()}_${UUID.randomUUID().toString().take(8)}",
              countryCode = code,
              label = label,
              number = number,
              category = cat,
              description = obj.optString("description", "National emergency hotline"),
              availabilityNote = obj.optString("availabilityNote", "24/7 Service"),
              isPinnedToSpeedDial = obj.optBoolean("pinByDefault", i < 3),
              isCustom = false
            )
          )
        }
      }
      if (list.isEmpty()) {
        return Result.failure(IllegalStateException("Could not find verified numbers for $cleanQuery. You can add custom numbers manually."))
      }
      Result.success(
        NationalCountryLookupResult(
          countryCode = code,
          countryName = name,
          primaryEmergencyNumber = primaryNum,
          contacts = list
        )
      )
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Log.e(TAG, "Country lookup failed", e)
      Result.failure(Exception(e.message ?: "Unable to look up emergency contacts for $cleanQuery."))
    }
  }

  suspend fun tailorRightsGuide(
    countryCode: String,
    countryName: String,
    scenarioType: CivicRightsScenarioType,
    existingGuide: CivicRightsScenarioGuide?
  ): Result<CivicRightsScenarioGuide> {
    return try {
      val prompt = """
        Create an educational, calm, non-confrontational Know-Your-Rights civic preparedness guide for citizens and families in "$countryName" ($countryCode).
        Scenario: "${scenarioType.displayName}" (${scenarioType.subtitle}).
        Focus strictly on lawful de-escalation, constitutional/statutory protections, respectful calm spoken scripts (wrapped in quotation marks), safe protective actions, mistakes to avoid, and documentation steps.
        Never encourage physical resistance, evasion, or illegal conduct. Name real national legal-aid or civic oversight institutions for $countryName.
      """.trimIndent()

      val raw = runWithFailover(rightsGuideSchema, prompt)
      val json = JSONObject(raw)

      fun readStringList(key: String, fallback: List<String>): List<String> {
        val arr = json.optJSONArray(key) ?: return fallback
        val out = (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).trim().takeIf { it.isNotBlank() } }
        return out.ifEmpty { fallback }
      }

      val base = existingGuide ?: NationalSafetyAndRightsCatalog.rightsGuidesForCountry(countryCode, countryName)
        .first { it.scenarioType == scenarioType }

      val guide = base.copy(
        id = existingGuide?.id ?: "rights_${countryCode.uppercase()}_${scenarioType.name.lowercase()}",
        countryCode = countryCode.uppercase(),
        countryName = countryName,
        title = scenarioType.displayName,
        summary = json.optString("summary", base.summary).ifBlank { base.summary },
        calmSpokenScripts = readStringList("calmSpokenScripts", base.calmSpokenScripts),
        protectiveActions = readStringList("protectiveActions", base.protectiveActions),
        avoidActions = readStringList("avoidActions", base.avoidActions),
        documentationChecklist = readStringList("documentationChecklist", base.documentationChecklist),
        legalAidResource = json.optString("legalAidResource", base.legalAidResource).ifBlank { base.legalAidResource },
        isAiTailored = true
      )
      Result.success(guide)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Log.e(TAG, "Tailoring rights guide failed", e)
      Result.failure(Exception(e.message ?: "Could not tailor rights guide for $countryName right now."))
    }
  }
}
