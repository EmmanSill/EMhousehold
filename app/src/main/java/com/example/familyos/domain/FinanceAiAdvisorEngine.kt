package com.example.familyos.domain

import android.graphics.Bitmap
import android.util.Log
import com.example.familyos.model.*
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

/**
 * Gemini-powered AI Financial Advisor & Multimodal Receipt Scanner via Firebase AI Logic.
 * Primary: gemini-4-hydrogen (ThinkingLevel.LOW) -> Fallback: gemini-3.5-flash-lite (ThinkingLevel.MINIMAL).
 */
object FinanceAiAdvisorEngine {
  private const val TAG = "FinanceAiAdvisor"
  private const val PRIMARY_TIMEOUT_MS = 25_000L
  private const val FALLBACK_TIMEOUT_MS = 35_000L

  private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
  private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
  private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
  )

  private val auditSchema = Schema.obj(
    properties = mapOf(
      "headline" to Schema.string(description = "1-sentence executive assessment of household finances"),
      "healthScore" to Schema.integer(description = "Overall financial score between 0 and 100"),
      "runwaySummary" to Schema.string(description = "Emergency runway & cash liquidity takeaway"),
      "keyRisks" to Schema.array(
        items = Schema.string(description = "Concrete risk or blind spot"),
        description = "Up to 4 key risks"
      ),
      "topRecommendations" to Schema.array(
        items = Schema.string(description = "Specific dollar-anchored action step"),
        description = "3 to 5 prioritized recommendations"
      ),
      "debtOrBillQuickWins" to Schema.array(
        items = Schema.string(description = "APR, subscription, or bill optimization quick win"),
        description = "Up to 3 quick wins"
      ),
      "homeBankSummary" to Schema.string(description = "Backing safety & family allowance kids-bank takeaway")
    ),
    optionalProperties = listOf("keyRisks", "debtOrBillQuickWins", "homeBankSummary")
  )

  private val receiptSchema = Schema.obj(
    properties = mapOf(
      "merchantName" to Schema.string(description = "Store or merchant name at top of receipt"),
      "dateIso" to Schema.string(description = "Receipt date in yyyy-MM-dd format if visible"),
      "totalCents" to Schema.integer(description = "Total amount paid in integer cents (e.g. $42.19 -> 4219)"),
      "taxCents" to Schema.integer(description = "Tax amount in integer cents if shown"),
      "category" to Schema.enumeration(
        values = AccountTxCategory.entries.map { it.name },
        description = "Best matching transaction category"
      ),
      "lineItemsSummary" to Schema.string(description = "Brief comma-separated summary of major purchased items"),
      "suggestedNote" to Schema.string(description = "Concise ledger note like 'Trader Joe's weekly groceries'"),
      "confidenceNote" to Schema.string(description = "Readability note or ambiguity warning")
    ),
    optionalProperties = listOf("dateIso", "taxCents", "lineItemsSummary", "confidenceNote")
  )

  private val foresightSchema = Schema.obj(
    properties = mapOf(
      "readinessScore" to Schema.integer(description = "Financial foresight readiness score from 0 to 100"),
      "headline" to Schema.string(description = "1-sentence executive foresight headline grounded in the projected numbers"),
      "scenarioVerdict" to Schema.string(description = "Concrete assessment of the active What-If scenario vs baseline"),
      "crunchDefense" to Schema.array(
        items = Schema.string(description = "Actionable step to neutralize 90-day cash crunches or bill spikes"),
        description = "Up to 4 cash-crunch or bill-spike mitigation moves"
      ),
      "prioritizedMoves" to Schema.array(
        items = Schema.obj(
          properties = mapOf(
            "title" to Schema.string(description = "Short action title"),
            "detail" to Schema.string(description = "Specific dollar-anchored step"),
            "estimatedImpactLabel" to Schema.string(description = "Concrete monthly or multi-year dollar/runway gain"),
            "priority" to Schema.enumeration(
              values = listOf("HIGH", "MEDIUM", "LOW"),
              description = "Priority tier"
            )
          )
        ),
        description = "3 to 5 ranked foresight moves"
      ),
      "longTermInsight" to Schema.string(description = "1-2 sentence takeaway for the 12-month to 5-year wealth trajectory")
    ),
    optionalProperties = listOf("crunchDefense", "longTermInsight")
  )

  private fun textConfig(level: ThinkingLevel) = generationConfig {
    maxOutputTokens = 2048
    thinkingConfig = thinkingConfig { thinkingLevel = level }
  }

  private fun jsonConfig(level: ThinkingLevel, schema: Schema, maxTokens: Int = 3072) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = schema
    maxOutputTokens = maxTokens
    thinkingConfig = thinkingConfig { thinkingLevel = level }
  }

  private val primaryTextModel by lazy {
    Firebase.ai.generativeModel(modelName = "gemini-4-hydrogen", generationConfig = textConfig(ThinkingLevel.LOW))
  }
  private val fallbackTextModel by lazy {
    Firebase.ai.generativeModel(modelName = "gemini-3.5-flash-lite", generationConfig = textConfig(ThinkingLevel.MINIMAL))
  }

  private val primaryAuditModel by lazy {
    Firebase.ai.generativeModel(modelName = "gemini-4-hydrogen", generationConfig = jsonConfig(ThinkingLevel.LOW, auditSchema))
  }
  private val fallbackAuditModel by lazy {
    Firebase.ai.generativeModel(modelName = "gemini-3.5-flash-lite", generationConfig = jsonConfig(ThinkingLevel.MINIMAL, auditSchema))
  }

  private val primaryReceiptModel by lazy {
    Firebase.ai.generativeModel(modelName = "gemini-4-hydrogen", generationConfig = jsonConfig(ThinkingLevel.LOW, receiptSchema))
  }
  private val fallbackReceiptModel by lazy {
    Firebase.ai.generativeModel(modelName = "gemini-3.5-flash-lite", generationConfig = jsonConfig(ThinkingLevel.MINIMAL, receiptSchema))
  }

  private val primaryForesightModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = jsonConfig(ThinkingLevel.LOW, foresightSchema, maxTokens = 4096)
    )
  }
  private val fallbackForesightModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = jsonConfig(ThinkingLevel.MINIMAL, foresightSchema, maxTokens = 4096)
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

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    block: suspend (GenerativeModel) -> T
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary Finance AI timed out; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientFailure(e)) throw e
      Log.w(TAG, "Primary Finance AI hit transient failure; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  fun buildHouseholdFinancialContextPrompt(
    scope: FinanceScope,
    summary: CashFlowSummary,
    locations: List<MoneyLocation>,
    expenses: List<RecurringExpense>,
    creditCards: List<CreditCardAccount>,
    milestones: List<CoupleMilestone>,
    buyGoals: List<FinanceWishlistItem>,
    backingAudit: HomeBankBackingAudit,
    pendingTransfersCount: Int,
    currencyCode: String = "USD"
  ): String = buildString {
    val fmt = { c: Long -> FinanceCalculationEngine.formatCurrencyCents(c, currencyCode) }
    appendLine("Active Vault Scope: ${scope.label}")
    appendLine("Liquid Cash: ${fmt(summary.totalLiquidCashCents)} | Investments: ${fmt(summary.totalInvestmentsCents)} | Credit Card Debt: ${fmt(summary.totalCreditCardDebtCents)}")
    appendLine("Monthly Income Baseline: ${fmt(summary.monthlyExpectedIncomeCents)} | Recurring Bills: ${fmt(summary.monthlyRecurringBillsCents)} (Unpaid left: ${fmt(summary.unpaidBillsRemainingThisMonthCents)})")
    appendLine("Subscriptions: ${fmt(summary.monthlySubscriptionsCents)}/mo | Grocery Budget: ${fmt(summary.foodBudgetMonthlyCents)} (Spent: ${fmt(summary.monthlyGrocerySpentCents)}) | Monthly Gift Reserve: ${fmt(summary.monthlyGiftBudgetReserveCents)}")
    appendLine("Estimated Monthly Surplus: ${fmt(summary.estimatedMonthlySurplusCents)} | Emergency Runway: ${"%.1f".format(summary.emergencyRunwayMonths)} months (${summary.emergencyFundedPercent}% funded of ${fmt(summary.emergencyTargetCents)})")
    if (locations.isNotEmpty()) {
      appendLine("Accounts (${locations.size}): " + locations.take(8).joinToString("; ") { "${it.name} (${it.type.label}): ${fmt(it.balanceCents)}" })
    }
    if (creditCards.isNotEmpty()) {
      appendLine("Credit Cards (${creditCards.size}): " + creditCards.take(6).joinToString("; ") { "${it.nickname}: ${fmt(it.statementBalanceCents)}/${fmt(it.creditLimitCents)} @ ${it.aprPercent}% APR" })
    }
    if (expenses.isNotEmpty()) {
      appendLine("Top Bills (${expenses.size}): " + expenses.sortedByDescending { it.amountCents }.take(8).joinToString("; ") { "${it.name}: ${fmt(it.amountCents)} (Day ${it.dueDayOfMonth}, paid=${it.paidThisMonth})" })
    }
    if (milestones.isNotEmpty()) {
      appendLine("Milestones: " + milestones.take(6).joinToString("; ") { "${it.title}: ${fmt(it.savedSoFarCents)}/${fmt(it.targetAmountCents)} (+${fmt(it.monthlyContributionCents)}/mo)" })
    }
    if (buyGoals.isNotEmpty()) {
      appendLine("Buy-vs-Save Queue: " + buyGoals.filter { !it.purchased }.take(6).joinToString("; ") { "${it.title} [${it.priority.label}]: ${fmt(it.savedForGoalCents)}/${fmt(it.priceCents)}" })
    }
    appendLine("Family Home Bank: Real Backing ${fmt(backingAudit.backedRealMoneyCents)} vs Virtual Jars ${fmt(backingAudit.virtualJarLiabilityCents)}, Pending Holds ${fmt(backingAudit.pendingHoldsTotalCents)}, Pending Approvals $pendingTransfersCount")
  }

  fun streamAdvisorAnswer(
    userQuestion: String,
    financialContext: String
  ): Flow<String> = flow {
    val cleanQ = userQuestion.trim()
    require(cleanQ.isNotBlank()) { "Ask a question for the AI Financial Advisor." }

    val prompt = content {
      text(
        """
        You are the FamilyOS & EM Finance Advisor — a calm, numbers-grounded personal and household CFO.
        Use ONLY the exact numbers provided in the snapshot below when referencing the user's finances. Never invent account numbers or fake balances.
        Give practical, concrete, family-friendly guidance (max ~250 words, clear bullet points).

        === HOUSEHOLD FINANCIAL SNAPSHOT ===
        $financialContext
        ====================================

        Question: $cleanQ
        """.trimIndent()
      )
    }

    val sb = StringBuilder()
    try {
      withTimeout(PRIMARY_TIMEOUT_MS) {
        primaryTextModel.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            sb.append(delta)
            emit(sb.toString())
          }
        }
      }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      sb.clear()
      withTimeout(FALLBACK_TIMEOUT_MS) {
        fallbackTextModel.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            sb.append(delta)
            emit(sb.toString())
          }
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientFailure(e)) throw e
      sb.clear()
      withTimeout(FALLBACK_TIMEOUT_MS) {
        fallbackTextModel.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            sb.append(delta)
            emit(sb.toString())
          }
        }
      }
    }
    if (sb.isBlank()) {
      throw IllegalStateException("AI Financial Advisor returned an empty response. Please try again.")
    }
  }.flowOn(Dispatchers.IO)

  suspend fun runStructuredAudit(financialContext: String): Result<FinanceAiAuditReport> = withContext(Dispatchers.IO) {
    val prompt = content {
      text(
        """
        Perform a comprehensive, realistic financial health audit based strictly on this household snapshot.
        Identify cash-flow pressure, credit card APR/utilization wins, emergency runway adequacy, grocery/gift budget alignment, and Home Bank backing safety.

        $financialContext
        """.trimIndent()
      )
    }
    try {
      val raw = runWithFallback(primaryAuditModel, fallbackAuditModel) { model ->
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) sb.append(delta)
        }
        sb.toString()
      }
      if (raw.isBlank()) {
        return@withContext Result.failure(IllegalStateException("AI audit returned empty JSON."))
      }
      Result.success(parseAuditJson(raw))
    } catch (e: ResponseStoppedException) {
      Result.failure(IllegalStateException("Audit generation paused by safety filters."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Audit failed", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Financial audit failed."))
    }
  }

  suspend fun scanReceiptBitmap(
    bitmap: Bitmap,
    merchantRules: List<MerchantCategoryRule> = emptyList()
  ): Result<ReceiptScanResult> = withContext(Dispatchers.IO) {
    val scaled = scaleDownBitmap(bitmap, maxDim = 1280)
    val prompt = content {
      image(scaled)
      text(
        "Extract merchantName, dateIso (yyyy-MM-dd), totalCents (integer cents), taxCents, category (${AccountTxCategory.entries.joinToString { it.name }}), lineItemsSummary, and suggestedNote from this receipt image."
      )
    }
    try {
      val raw = runWithFallback(primaryReceiptModel, fallbackReceiptModel) { model ->
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) sb.append(delta)
        }
        sb.toString()
      }
      if (raw.isBlank()) {
        return@withContext Result.failure(IllegalStateException("Receipt scanner returned empty data."))
      }
      val parsed = parseReceiptJson(raw)
      val ruleMatch = FinanceCalculationEngine.suggestCategoryForMerchant(parsed.merchantName, merchantRules)
      val finalResult = if (ruleMatch != null) {
        parsed.copy(
          category = ruleMatch.category,
          suggestedNote = parsed.suggestedNote.ifBlank { "${parsed.merchantName} • ${ruleMatch.defaultNote}" }
        )
      } else {
        parsed
      }
      Result.success(finalResult)
    } catch (e: ResponseStoppedException) {
      Result.failure(IllegalStateException("Receipt scan paused due to image content constraints."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Receipt scan failed", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Receipt scan failed."))
    } finally {
      if (scaled !== bitmap && !scaled.isRecycled) {
        scaled.recycle()
      }
    }
  }

  private fun scaleDownBitmap(src: Bitmap, maxDim: Int): Bitmap {
    val w = src.width
    val h = src.height
    if (w <= maxDim && h <= maxDim) return src
    val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
    val dstW = (w * ratio).toInt().coerceAtLeast(1)
    val dstH = (h * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(src, dstW, dstH, true)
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

  fun parseAuditJson(raw: String): FinanceAiAuditReport {
    val o = JSONObject(extractJsonObject(raw))
    fun stringList(key: String): List<String> {
      val arr = o.optJSONArray(key) ?: return emptyList()
      return buildList {
        for (i in 0 until arr.length()) {
          val v = arr.optString(i).trim()
          if (v.isNotBlank()) add(v)
        }
      }
    }
    return FinanceAiAuditReport(
      headline = o.optString("headline").trim().ifBlank { "Financial Audit Summary" },
      healthScore = o.optInt("healthScore", 70).coerceIn(0, 100),
      runwaySummary = o.optString("runwaySummary").trim(),
      keyRisks = stringList("keyRisks"),
      topRecommendations = stringList("topRecommendations"),
      debtOrBillQuickWins = stringList("debtOrBillQuickWins"),
      homeBankSummary = o.optString("homeBankSummary").trim()
    )
  }

  fun parseReceiptJson(raw: String): ReceiptScanResult {
    val o = JSONObject(extractJsonObject(raw))
    return ReceiptScanResult(
      merchantName = o.optString("merchantName").trim().ifBlank { "Receipt Merchant" },
      dateIso = o.optString("dateIso").trim(),
      totalCents = o.optLong("totalCents", 0L).coerceAtLeast(0L),
      taxCents = o.optLong("taxCents", 0L).coerceAtLeast(0L),
      category = AccountTxCategory.fromNameOrDefault(o.optString("category"), AccountTxCategory.RECEIPT_EXPENSE),
      lineItemsSummary = o.optString("lineItemsSummary").trim(),
      suggestedNote = o.optString("suggestedNote").trim(),
      confidenceNote = o.optString("confidenceNote").trim()
    )
  }

  fun buildForesightContextPrompt(
    financialContext: String,
    report: com.example.familyos.finance.domain.ForesightProjectionReport,
    currencyCode: String = "USD"
  ): String = buildString {
    val fmt = { c: Long -> FinanceCalculationEngine.formatCurrencyCents(c, currencyCode) }
    appendLine(financialContext)
    appendLine("--- FORESIGHT HORIZON & WHAT-IF SCENARIO ---")
    appendLine("Horizon: ${report.horizon.label} (${report.horizon.months} months) | Readiness Score: ${report.readinessScore}/100")
    appendLine("Starting Net Worth: ${fmt(report.startingNetWorthCents)}")
    appendLine("Baseline Ending Net Worth: ${fmt(report.baselineEndingNetWorthCents)} | Scenario Ending Net Worth: ${fmt(report.scenarioEndingNetWorthCents)} (Delta: ${fmt(report.scenarioNetWorthDeltaCents)})")
    appendLine("Lowest Liquid Cash (Baseline vs Scenario): ${fmt(report.baselineLowestLiquidCents)} vs ${fmt(report.scenarioLowestLiquidCents)}")
    appendLine("Active Sliders: Income ${report.scenario.incomeChangePercent}%, Expense Cut ${fmt(report.scenario.monthlyExpenseCutCents)}/mo, Extra Debt Pay ${fmt(report.scenario.extraMonthlyDebtPaymentCents)}/mo, One-Time Shock ${fmt(report.scenario.oneTimeShockCents)} in Month ${report.scenario.shockMonthOffset}")
    appendLine("Debt-Free Month: Baseline=${report.baselineDebtFreeMonth ?: "Beyond horizon"} vs Scenario=${report.scenarioDebtFreeMonth ?: "Beyond horizon"} | Interest Saved: ${fmt(report.totalInterestSavedCents)}")
    appendLine("Emergency Target Month: Baseline=${report.baselineEmergencyTargetMonth ?: "Beyond horizon"} vs Scenario=${report.scenarioEmergencyTargetMonth ?: "Beyond horizon"}")
    if (report.warnings.isNotEmpty()) {
      appendLine("90-Day Early Warnings (${report.warnings.size}):")
      report.warnings.take(5).forEach { w ->
        appendLine("- [${w.severity.name}] ${w.title} (${w.dateLabel}): ${w.detail}")
      }
    } else {
      appendLine("90-Day Early Warnings: None detected above thresholds.")
    }
  }

  suspend fun generateForesightActionPlan(
    financialContext: String,
    report: com.example.familyos.finance.domain.ForesightProjectionReport,
    currencyCode: String = "USD"
  ): Result<com.example.familyos.finance.domain.FinanceForesightAiPlan> = withContext(Dispatchers.IO) {
    val promptText = buildForesightContextPrompt(financialContext, report, currencyCode)
    val prompt = content {
      text(
        """
        You are the FamilyOS Finance Foresight Strategist. Analyze this household's deterministic 90-day cash radar,
        active What-If scenario, and multi-year wealth projection.
        Ground every recommendation strictly in the exact dollar figures provided below. Do not invent balances or rates.

        $promptText
        """.trimIndent()
      )
    }
    try {
      val raw = runWithFallback(primaryForesightModel, fallbackForesightModel) { model ->
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) sb.append(delta)
        }
        sb.toString()
      }
      if (raw.isBlank()) {
        return@withContext Result.failure(IllegalStateException("Gemini Foresight returned an empty response."))
      }
      Result.success(parseForesightPlanJson(raw, fallbackScore = report.readinessScore))
    } catch (e: ResponseStoppedException) {
      Result.failure(IllegalStateException("Foresight generation paused by safety filters."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Foresight AI generation failed", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Unable to generate Finance Foresight plan."))
    }
  }

  fun parseForesightPlanJson(
    raw: String,
    fallbackScore: Int = 72
  ): com.example.familyos.finance.domain.FinanceForesightAiPlan {
    val o = JSONObject(extractJsonObject(raw))
    val defense = buildList {
      val arr = o.optJSONArray("crunchDefense")
      if (arr != null) {
        for (i in 0 until arr.length()) {
          val v = arr.optString(i).trim()
          if (v.isNotBlank()) add(v)
        }
      }
    }
    val moves = buildList {
      val arr = o.optJSONArray("prioritizedMoves")
      if (arr != null) {
        for (i in 0 until arr.length()) {
          val item = arr.optJSONObject(i) ?: continue
          val title = item.optString("title").trim()
          val detail = item.optString("detail").trim()
          if (title.isNotBlank() || detail.isNotBlank()) {
            add(
              com.example.familyos.finance.domain.ForesightAiMove(
                title = title.ifBlank { "Priority Move ${i + 1}" },
                detail = detail,
                estimatedImpactLabel = item.optString("estimatedImpactLabel").trim(),
                priority = item.optString("priority", "MEDIUM").trim().uppercase()
              )
            )
          }
        }
      }
    }
    return com.example.familyos.finance.domain.FinanceForesightAiPlan(
      readinessScore = o.optInt("readinessScore", fallbackScore).coerceIn(0, 100),
      headline = o.optString("headline").trim().ifBlank { "Household Foresight Action Plan" },
      scenarioVerdict = o.optString("scenarioVerdict").trim(),
      crunchDefense = defense,
      prioritizedMoves = moves,
      longTermInsight = o.optString("longTermInsight").trim()
    )
  }
}
