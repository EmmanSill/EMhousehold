package com.example.familyos.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.example.familyos.model.FinanceGovernanceRules
import com.example.familyos.model.FinanceScope
import com.example.familyos.model.HouseholdPrintDataSnapshot
import com.example.familyos.model.PrintRenderOptions
import com.example.familyos.model.TransferRequestStatus

/**
 * Dedicated Canvas renderers for FamilyOS Finance & Home Bank print sheets:
 * 13. Household Financial Continuity Kit
 * 14. Bills, Subscriptions & Credit Cards Schedule
 * 15. Family Home Bank Jars & Allowance Ledger
 */
object HouseholdFinancePrintRenderers {

  fun renderFinanceContinuityBitmap(
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions,
    width: Int,
    height: Int,
    pageNumber: Int,
    totalPages: Int,
    context: Context? = null
  ): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val theme = HouseholdPrintSheetRenderers.themeFor("#0F766E", "#F0FDFA", options)
    val locs = snapshot.moneyLocations.filter {
      it.scope == FinanceScope.FAMILY_SHARED || options.includePrivateNotes
    }
    val deposits = snapshot.recurringDeposits.filter {
      (it.scope == FinanceScope.FAMILY_SHARED || options.includePrivateNotes) && it.isEnabled
    }
    val milestones = snapshot.coupleMilestones.filter {
      it.scope == FinanceScope.FAMILY_SHARED || options.includePrivateNotes
    }
    val expenses = snapshot.recurringExpenses.filter {
      it.scope == FinanceScope.FAMILY_SHARED || options.includePrivateNotes
    }
    val cards = snapshot.creditCards.filter {
      it.scope == FinanceScope.FAMILY_SHARED || options.includePrivateNotes
    }
    val currency = snapshot.financialProfile?.currencyCode ?: "USD"
    val summary = FinanceCalculationEngine.computeCashFlowSummary(
      profile = snapshot.financialProfile,
      locations = locs,
      deposits = deposits,
      expenses = expenses,
      creditCards = cards,
      milestones = milestones,
      foodBudget = snapshot.foodBudget,
      purchasedGroceriesThisMonthCents = snapshot.groceryItems.filter { it.isPurchased }.sumOf { it.estimatedCostCents.toLong() },
      annualGiftBudgetCents = snapshot.giftBudgetPlan.annualBudgetCents.toLong()
    )

    var y = HouseholdPrintSheetRenderers.drawMasthead(
      canvas = canvas,
      width = width,
      title = "Household Financial Continuity Kit",
      subtitle = "${snapshot.householdName} • Accounts Directory, Monthly Income, Reserves & Key Milestones",
      kicker = "FINANCE & CONTINUITY",
      theme = theme,
      branding = snapshot.appBranding,
      options = options,
      context = context
    )

    y = HouseholdPrintSheetRenderers.drawSummaryBand(
      canvas = canvas,
      width = width,
      yTop = y,
      metrics = listOf(
        "Liquid Cash" to FinanceCalculationEngine.formatCurrencyCents(summary.totalLiquidCashCents, currency),
        "Monthly Income" to FinanceCalculationEngine.formatCurrencyCents(summary.monthlyExpectedIncomeCents, currency),
        "Est. Surplus" to FinanceCalculationEngine.formatCurrencyCents(summary.estimatedMonthlySurplusCents, currency),
        "Runway" to "${"%.1f".format(summary.emergencyRunwayMonths)} mo"
      ),
      theme = theme
    )

    val margin = 52f
    val footerLimit = height - 80f
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 16f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.primaryInk; textSize = 15.5f }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.mutedInk; textSize = 13.5f }
    val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 15.5f
      textAlign = Paint.Align.RIGHT
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1f }
    val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.zebraColor }

    y = HouseholdPrintSheetRenderers.drawSectionHeader(
      canvas, width, y, "REAL-WORLD MONEY LOCATIONS & VAULTS", "${locs.size} accounts", theme
    )
    if (locs.isEmpty()) {
      y = HouseholdPrintSheetRenderers.drawWriteInRows(
        canvas, width, y, footerLimit, 4, "List bank checking, savings, and home safe locations:", theme
      )
    } else {
      locs.take(8).forEachIndexed { idx, loc ->
        val rowH = 40f
        if (y + rowH > footerLimit) return@forEachIndexed
        if (idx % 2 == 1) canvas.drawRect(margin, y, width - margin, y + rowH, zebraPaint)
        val tail = buildString {
          append(loc.type.label)
          if (loc.institutionName.isNotBlank()) append(" • ${loc.institutionName}")
          if (loc.last4Digits.isNotBlank()) append(" ••${loc.last4Digits}")
          if (loc.countsTowardHomeBankBacking) append(" • Home Bank Backing")
        }
        canvas.drawText(
          HouseholdPrintSheetRenderers.ellipsize("${loc.name} (${loc.ownerLabel})", boldPaint, width - margin * 2 - 190f),
          margin + 8f, y + 18f, boldPaint
        )
        canvas.drawText(
          HouseholdPrintSheetRenderers.ellipsize(tail, mutedPaint, width - margin * 2 - 190f),
          margin + 8f, y + 34f, mutedPaint
        )
        canvas.drawText(
          FinanceCalculationEngine.formatCurrencyCents(loc.balanceCents, currency),
          width - margin - 8f, y + 25f, rightPaint
        )
        canvas.drawLine(margin, y + rowH, width - margin, y + rowH, dividerPaint)
        y += rowH
      }
      y += 14f
    }

    if (y + 110f < footerLimit) {
      y = HouseholdPrintSheetRenderers.drawSectionHeader(
        canvas, width, y, "RECURRING DEPOSITS & MILESTONE TARGETS", "${deposits.size} income • ${milestones.size} milestones", theme
      )
      deposits.take(4).forEach { dep ->
        if (y + 32f > footerLimit) return@forEach
        canvas.drawText(
          HouseholdPrintSheetRenderers.ellipsize(
            "Paycheck: ${dep.title} (${dep.frequency.label}, day ${dep.nextPayDayOfMonth})",
            bodyPaint, width - margin * 2 - 170f
          ),
          margin + 8f, y + 22f, bodyPaint
        )
        canvas.drawText(
          FinanceCalculationEngine.formatCurrencyCents(dep.amountCents, currency),
          width - margin - 8f, y + 22f, rightPaint
        )
        canvas.drawLine(margin, y + 30f, width - margin, y + 30f, dividerPaint)
        y += 30f
      }
      milestones.sortedBy { it.priorityRank }.take(5).forEach { m ->
        if (y + 34f > footerLimit) return@forEach
        val pct = if (m.targetAmountCents > 0L) ((m.savedSoFarCents * 100L) / m.targetAmountCents).toInt() else 0
        canvas.drawText(
          HouseholdPrintSheetRenderers.ellipsize(
            "Milestone #${m.priorityRank}: ${m.title} ($pct%)", boldPaint, width - margin * 2 - 220f
          ),
          margin + 8f, y + 23f, boldPaint
        )
        canvas.drawText(
          "${FinanceCalculationEngine.formatCurrencyCents(m.savedSoFarCents, currency)} / ${FinanceCalculationEngine.formatCurrencyCents(m.targetAmountCents, currency)}",
          width - margin - 8f, y + 23f, rightPaint
        )
        canvas.drawLine(margin, y + 32f, width - margin, y + 32f, dividerPaint)
        y += 32f
      }
    }

    if (y + 84f < footerLimit) {
      y += 10f
      HouseholdPrintSheetRenderers.drawWriteInRows(
        canvas, width, y, footerLimit, 3, "Emergency instructions, advisor contacts, or vault access notes:", theme
      )
    }
    HouseholdPrintSheetRenderers.drawStandardFooter(
      canvas, width, height, snapshot.householdName, snapshot.appBranding, options, pageNumber, totalPages
    )
    return bmp
  }

  fun renderBillsAndCardsBitmap(
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions,
    width: Int,
    height: Int,
    pageNumber: Int,
    totalPages: Int,
    context: Context? = null
  ): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val theme = HouseholdPrintSheetRenderers.themeFor("#B45309", "#FFFBEB", options)
    val bills = snapshot.recurringExpenses.filter {
      it.scope == FinanceScope.FAMILY_SHARED || options.includePrivateNotes
    }.sortedBy { it.dueDayOfMonth }
    val cards = snapshot.creditCards.filter {
      it.scope == FinanceScope.FAMILY_SHARED || options.includePrivateNotes
    }.sortedByDescending { it.aprPercent }
    val currency = snapshot.financialProfile?.currencyCode ?: "USD"

    val totalBills = bills.sumOf { it.amountCents }
    val paidBills = bills.filter { it.paidThisMonth }.sumOf { it.amountCents }
    val totalCardDebt = cards.sumOf { it.statementBalanceCents }
    val subCount = bills.count { it.isSubscription }

    var y = HouseholdPrintSheetRenderers.drawMasthead(
      canvas = canvas,
      width = width,
      title = "Bills, Subscriptions & Credit Cards",
      subtitle = "${snapshot.householdName} • Monthly Due-Day Checkoff, Autopay Audit & Card Payoff Plan",
      kicker = "OBLIGATIONS & DEBT",
      theme = theme,
      branding = snapshot.appBranding,
      options = options,
      context = context
    )

    y = HouseholdPrintSheetRenderers.drawSummaryBand(
      canvas = canvas,
      width = width,
      yTop = y,
      metrics = listOf(
        "Monthly Bills" to FinanceCalculationEngine.formatCurrencyCents(totalBills, currency),
        "Paid So Far" to FinanceCalculationEngine.formatCurrencyCents(paidBills, currency),
        "Subscriptions" to "$subCount active",
        "Card Balances" to FinanceCalculationEngine.formatCurrencyCents(totalCardDebt, currency)
      ),
      theme = theme
    )

    val margin = 52f
    val footerLimit = height - 80f
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk; textSize = 15.5f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.mutedInk; textSize = 13.5f }
    val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk; textSize = 15.5f; textAlign = Paint.Align.RIGHT; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1f }
    val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.zebraColor }

    y = HouseholdPrintSheetRenderers.drawSectionHeader(
      canvas, width, y, "RECURRING BILLS & SUBSCRIPTIONS", "${bills.size} items • Check when paid", theme
    )
    if (bills.isEmpty()) {
      y = HouseholdPrintSheetRenderers.drawWriteInRows(
        canvas, width, y, footerLimit, 6, "Write recurring monthly bills, due day, and amounts:", theme
      )
    } else {
      bills.take(12).forEachIndexed { idx, bill ->
        val rowH = 38f
        if (y + rowH > footerLimit) return@forEachIndexed
        if (idx % 2 == 1) canvas.drawRect(margin, y, width - margin, y + rowH, zebraPaint)
        HouseholdPrintSheetRenderers.drawCheckbox(canvas, margin + 6f, y + 9f, 18f, checked = bill.paidThisMonth, theme = theme)
        val kindTag = if (bill.isSubscription) "Sub" else bill.category.label
        val meta = "Day ${bill.dueDayOfMonth} • $kindTag • ${if (bill.isAutoPay) "Autopay" else "Manual"}"
        canvas.drawText(
          HouseholdPrintSheetRenderers.ellipsize(bill.name, boldPaint, width - margin * 2 - 200f),
          margin + 36f, y + 17f, boldPaint
        )
        canvas.drawText(
          HouseholdPrintSheetRenderers.ellipsize(meta, mutedPaint, width - margin * 2 - 200f),
          margin + 36f, y + 33f, mutedPaint
        )
        canvas.drawText(
          FinanceCalculationEngine.formatCurrencyCents(bill.amountCents, currency),
          width - margin - 8f, y + 24f, rightPaint
        )
        canvas.drawLine(margin, y + rowH, width - margin, y + rowH, dividerPaint)
        y += rowH
      }
      y += 14f
    }

    if (y + 100f < footerLimit) {
      y = HouseholdPrintSheetRenderers.drawSectionHeader(
        canvas, width, y, "CREDIT CARDS & AVALANCHE PAYOFF", "${cards.size} cards tracked", theme
      )
      if (cards.isEmpty()) {
        HouseholdPrintSheetRenderers.drawWriteInRows(
          canvas, width, y, footerLimit, 4, "No credit cards tracked — record card payoff goals:", theme
        )
      } else {
        cards.take(5).forEachIndexed { idx, card ->
          val rowH = 42f
          if (y + rowH > footerLimit) return@forEachIndexed
          if (idx % 2 == 1) canvas.drawRect(margin, y, width - margin, y + rowH, zebraPaint)
          val proj = FinanceCalculationEngine.projectCreditCardPayoff(card)
          val sub = "${"%.0f".format(proj.utilizationPercent)}% util • ${card.aprPercent}% APR • Due day ${card.dueDayOfMonth}" +
            if (proj.monthsToPayoff in 1..599) " • ~${proj.monthsToPayoff} mo payoff" else ""
          canvas.drawText(
            HouseholdPrintSheetRenderers.ellipsize("${card.nickname} (${card.issuer})", boldPaint, width - margin * 2 - 200f),
            margin + 8f, y + 18f, boldPaint
          )
          canvas.drawText(
            HouseholdPrintSheetRenderers.ellipsize(sub, mutedPaint, width - margin * 2 - 200f),
            margin + 8f, y + 35f, mutedPaint
          )
          canvas.drawText(
            FinanceCalculationEngine.formatCurrencyCents(card.statementBalanceCents, currency),
            width - margin - 8f, y + 26f, rightPaint
          )
          canvas.drawLine(margin, y + rowH, width - margin, y + rowH, dividerPaint)
          y += rowH
        }
      }
    }

    HouseholdPrintSheetRenderers.drawStandardFooter(
      canvas, width, height, snapshot.householdName, snapshot.appBranding, options, pageNumber, totalPages
    )
    return bmp
  }

  fun renderHomeBankLedgerBitmap(
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions,
    width: Int,
    height: Int,
    pageNumber: Int,
    totalPages: Int,
    context: Context? = null
  ): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val theme = HouseholdPrintSheetRenderers.themeFor("#4338CA", "#EEF2FF", options)
    val jars = snapshot.homeBankAccounts
    val pending = snapshot.homeBankTransferRequests.filter {
      it.status == TransferRequestStatus.PENDING_REAL_ACTION ||
        it.status == TransferRequestStatus.MARKED_PAID
    }
    val currency = snapshot.financialProfile?.currencyCode ?: "USD"
    val audit = FinanceCalculationEngine.auditHomeBankBacking(
      locations = snapshot.moneyLocations,
      accounts = jars,
      governanceRules = FinanceGovernanceRules()
    )

    var y = HouseholdPrintSheetRenderers.drawMasthead(
      canvas = canvas,
      width = width,
      title = "Family Home Bank Jars & Ledger",
      subtitle = "${snapshot.householdName} • Spend / Save / Give Jars, Real Backing Reconciliation & Allowances",
      kicker = "FAMILY HOME BANK",
      theme = theme,
      branding = snapshot.appBranding,
      options = options,
      context = context
    )

    y = HouseholdPrintSheetRenderers.drawSummaryBand(
      canvas = canvas,
      width = width,
      yTop = y,
      metrics = listOf(
        "Real Backing" to FinanceCalculationEngine.formatCurrencyCents(audit.backedRealMoneyCents, currency),
        "Virtual Jars" to FinanceCalculationEngine.formatCurrencyCents(audit.virtualJarLiabilityCents, currency),
        "Active Holds" to FinanceCalculationEngine.formatCurrencyCents(audit.pendingHoldsTotalCents, currency),
        "Approvals" to "${pending.size} open"
      ),
      theme = theme
    )

    val margin = 52f
    val footerLimit = height - 80f
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk; textSize = 15.5f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.mutedInk; textSize = 13.5f }
    val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk; textSize = 15.5f; textAlign = Paint.Align.RIGHT; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1f }
    val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.zebraColor }

    y = HouseholdPrintSheetRenderers.drawSectionHeader(
      canvas, width, y, "MEMBER JARS & TREASURY ACCOUNTS",
      "${jars.size} jars • ${if (audit.isFullyBacked) "100% Backed" else "Top-up Needed"}", theme
    )
    if (jars.isEmpty()) {
      y = HouseholdPrintSheetRenderers.drawWriteInRows(
        canvas, width, y, footerLimit, 6, "Write family member Spend, Save, and Give jar balances:", theme
      )
    } else {
      jars.take(12).forEachIndexed { idx, jar ->
        val rowH = 38f
        if (y + rowH > footerLimit) return@forEachIndexed
        if (idx % 2 == 1) canvas.drawRect(margin, y, width - margin, y + rowH, zebraPaint)
        val meta = "${jar.ownerName} • ${jar.accountType.label}" +
          (if (jar.pendingHoldCents > 0L) " • Hold ${FinanceCalculationEngine.formatCurrencyCents(jar.pendingHoldCents, currency)}" else "") +
          (if (jar.isLocked) " • Locked" else "")
        canvas.drawText(
          HouseholdPrintSheetRenderers.ellipsize(jar.title, boldPaint, width - margin * 2 - 190f),
          margin + 8f, y + 17f, boldPaint
        )
        canvas.drawText(
          HouseholdPrintSheetRenderers.ellipsize(meta, mutedPaint, width - margin * 2 - 190f),
          margin + 8f, y + 33f, mutedPaint
        )
        canvas.drawText(
          FinanceCalculationEngine.formatCurrencyCents(jar.balanceCents, currency),
          width - margin - 8f, y + 24f, rightPaint
        )
        canvas.drawLine(margin, y + rowH, width - margin, y + rowH, dividerPaint)
        y += rowH
      }
      y += 14f
    }

    if (y + 96f < footerLimit && pending.isNotEmpty()) {
      y = HouseholdPrintSheetRenderers.drawSectionHeader(
        canvas, width, y, "TWO-PHASE PAYOUT & PURCHASE QUEUE", "${pending.size} awaiting action", theme
      )
      pending.take(5).forEach { req ->
        if (y + 34f > footerLimit) return@forEach
        HouseholdPrintSheetRenderers.drawCheckbox(
          canvas, margin + 6f, y + 7f, 16f,
          checked = req.status == TransferRequestStatus.MARKED_PAID, theme = theme
        )
        canvas.drawText(
          HouseholdPrintSheetRenderers.ellipsize("${req.requesterName}: ${req.title} (${req.status.label})", boldPaint, width - margin * 2 - 180f),
          margin + 32f, y + 22f, boldPaint
        )
        canvas.drawText(
          FinanceCalculationEngine.formatCurrencyCents(req.amountCents, currency),
          width - margin - 8f, y + 22f, rightPaint
        )
        canvas.drawLine(margin, y + 32f, width - margin, y + 32f, dividerPaint)
        y += 32f
      }
      y += 10f
    }

    if (y + 84f < footerLimit) {
      HouseholdPrintSheetRenderers.drawWriteInRows(
        canvas, width, y, footerLimit, 3, "Allowance payouts, chore bonuses, or parent sign-off notes:", theme
      )
    }
    HouseholdPrintSheetRenderers.drawStandardFooter(
      canvas, width, height, snapshot.householdName, snapshot.appBranding, options, pageNumber, totalPages
    )
    return bmp
  }
}
