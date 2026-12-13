package com.example.familyos.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.HouseholdPrintDataSnapshot
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.PrintInkMode
import com.example.familyos.model.PrintRenderOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

/**
 * Native Canvas renderers for the 7 new FamilyOS Print Center sheets.
 * Every renderer natively supports both [PrintInkMode.COLOR] and [PrintInkMode.INK_SAVER]
 * (pure white backgrounds, outlined headers, crisp black rules — zero heavy toner blocks),
 * both A4 and US Letter aspect ratios, optional custom household branding, and privacy filtering.
 */
object HouseholdPrintSheetRenderers {

  internal data class SheetTheme(
    val accentColor: Int,
    val softFillColor: Int,
    val zebraColor: Int,
    val borderColor: Int,
    val primaryInk: Int,
    val mutedInk: Int,
    val alertColor: Int,
    val successColor: Int,
    val isInkSaver: Boolean
  )

  internal fun themeFor(accentHex: String, softHex: String, options: PrintRenderOptions): SheetTheme {
    return if (options.inkMode == PrintInkMode.INK_SAVER) {
      SheetTheme(
        accentColor = Color.parseColor("#111827"),
        softFillColor = Color.WHITE,
        zebraColor = Color.parseColor("#F8FAFC"),
        borderColor = Color.parseColor("#334155"),
        primaryInk = Color.parseColor("#0F172A"),
        mutedInk = Color.parseColor("#475569"),
        alertColor = Color.parseColor("#111827"),
        successColor = Color.parseColor("#111827"),
        isInkSaver = true
      )
    } else {
      SheetTheme(
        accentColor = Color.parseColor(accentHex),
        softFillColor = Color.parseColor(softHex),
        zebraColor = Color.parseColor("#F8FAFC"),
        borderColor = Color.parseColor("#CBD5E1"),
        primaryInk = Color.parseColor("#0F172A"),
        mutedInk = Color.parseColor("#475569"),
        alertColor = Color.parseColor("#B91C1C"),
        successColor = Color.parseColor("#047857"),
        isInkSaver = false
      )
    }
  }

  internal fun drawMasthead(
    canvas: Canvas,
    width: Int,
    title: String,
    subtitle: String,
    kicker: String,
    theme: SheetTheme,
    branding: AppBrandingConfig,
    options: PrintRenderOptions,
    context: Context?
  ): Float {
    val margin = 52f
    val headerTop = 38f
    val headerBottom = 166f
    val headerRect = RectF(margin, headerTop, width - margin, headerBottom)

    if (theme.isInkSaver) {
      val outerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.accentColor
        style = Paint.Style.STROKE
        strokeWidth = 3f
      }
      val innerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.borderColor
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
      }
      canvas.drawRoundRect(headerRect, 14f, 14f, outerStroke)
      canvas.drawRoundRect(
        RectF(headerRect.left + 5f, headerRect.top + 5f, headerRect.right - 5f, headerRect.bottom - 5f),
        10f,
        10f,
        innerStroke
      )
    } else {
      val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.accentColor
        style = Paint.Style.FILL
      }
      canvas.drawRoundRect(headerRect, 16f, 16f, fillPaint)
    }

    var textStartX = margin + 26f
    if (options.includeBrandingHeader && branding.hasCustomPhoto && !theme.isInkSaver) {
      val logoBmp = AppBrandingController.loadBestLogoBitmap(context, branding, preferHighRes = false)
      if (logoBmp != null) {
        try {
          AppBrandingController.drawBrandHeaderEmblem(canvas, logoBmp, margin + 62f, (headerTop + headerBottom) / 2f, 36f)
          textStartX = margin + 114f
        } finally {
          if (!logoBmp.isRecycled) logoBmp.recycle()
        }
      }
    }

    val kickerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = if (theme.isInkSaver) theme.mutedInk else Color.parseColor("#E0E7FF")
      textSize = 15f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = if (theme.isInkSaver) theme.primaryInk else Color.WHITE
      textSize = 31f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = if (theme.isInkSaver) theme.mutedInk else Color.parseColor("#F1F5F9")
      textSize = 17f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    val brandLabel = if (options.includeBrandingHeader) branding.effectiveAppName.uppercase(Locale.US) else "HOUSEHOLD SHEET"
    canvas.drawText("$brandLabel  •  $kicker", textStartX, headerTop + 34f, kickerPaint)
    canvas.drawText(ellipsize(title, titlePaint, width - margin - textStartX - 24f), textStartX, headerTop + 76f, titlePaint)
    canvas.drawText(ellipsize(subtitle, subPaint, width - margin - textStartX - 24f), textStartX, headerTop + 108f, subPaint)

    return headerBottom + 22f
  }

  internal fun drawSummaryBand(
    canvas: Canvas,
    width: Int,
    yTop: Float,
    metrics: List<Pair<String, String>>,
    theme: SheetTheme
  ): Float {
    if (metrics.isEmpty()) return yTop
    val margin = 52f
    val gap = 14f
    val totalWidth = width - margin * 2
    val cardW = (totalWidth - gap * (metrics.size - 1)) / metrics.size
    val cardH = 74f

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.softFillColor
      style = Paint.Style.FILL
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.borderColor
      style = Paint.Style.STROKE
      strokeWidth = if (theme.isInkSaver) 1.8f else 1.4f
    }
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 14f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 23f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    metrics.forEachIndexed { idx, (label, value) ->
      val left = margin + idx * (cardW + gap)
      val rect = RectF(left, yTop, left + cardW, yTop + cardH)
      canvas.drawRoundRect(rect, 10f, 10f, bgPaint)
      canvas.drawRoundRect(rect, 10f, 10f, borderPaint)
      canvas.drawText(ellipsize(label.uppercase(Locale.US), labelPaint, cardW - 24f), left + 14f, yTop + 26f, labelPaint)
      canvas.drawText(ellipsize(value, valuePaint, cardW - 24f), left + 14f, yTop + 57f, valuePaint)
    }
    return yTop + cardH + 20f
  }

  internal fun drawSectionHeader(
    canvas: Canvas,
    width: Int,
    yTop: Float,
    heading: String,
    rightTag: String = "",
    theme: SheetTheme
  ): Float {
    val margin = 52f
    val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.accentColor
      textSize = 20f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 15f
      textAlign = Paint.Align.RIGHT
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.accentColor
      strokeWidth = if (theme.isInkSaver) 2f else 2.5f
    }
    canvas.drawText(heading, margin, yTop + 22f, headPaint)
    if (rightTag.isNotBlank()) {
      canvas.drawText(rightTag, width - margin, yTop + 21f, rightPaint)
    }
    canvas.drawLine(margin, yTop + 32f, width - margin, yTop + 32f, linePaint)
    return yTop + 44f
  }

  internal fun drawCheckbox(canvas: Canvas, x: Float, y: Float, size: Float, checked: Boolean, theme: SheetTheme) {
    val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.borderColor
      style = Paint.Style.STROKE
      strokeWidth = 2f
    }
    val rect = RectF(x, y, x + size, y + size)
    canvas.drawRoundRect(rect, 4f, 4f, boxPaint)
    if (checked) {
      val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = theme.successColor
        strokeWidth = 2.6f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
      }
      canvas.drawLine(x + size * 0.22f, y + size * 0.52f, x + size * 0.44f, y + size * 0.76f, checkPaint)
      canvas.drawLine(x + size * 0.44f, y + size * 0.76f, x + size * 0.80f, y + size * 0.26f, checkPaint)
    }
  }

  internal fun drawWriteInRows(
    canvas: Canvas,
    width: Int,
    yStart: Float,
    maxY: Float,
    rowCount: Int,
    promptLabel: String,
    theme: SheetTheme
  ): Float {
    var y = yStart
    val margin = 52f
    val rowH = 38f
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 14f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
    }
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.borderColor
      strokeWidth = 1.2f
    }
    if (y + 24f < maxY) {
      canvas.drawText(promptLabel, margin, y + 16f, labelPaint)
      y += 24f
    }
    var drawn = 0
    while (drawn < rowCount && y + rowH <= maxY) {
      drawCheckbox(canvas, margin + 4f, y + 8f, 18f, checked = false, theme = theme)
      canvas.drawLine(margin + 34f, y + 28f, width - margin, y + 28f, linePaint)
      y += rowH
      drawn++
    }
    return y
  }

  fun drawStandardFooter(
    canvas: Canvas,
    width: Int,
    height: Int,
    householdName: String,
    branding: AppBrandingConfig,
    options: PrintRenderOptions,
    pageNumber: Int,
    totalPages: Int
  ) {
    val margin = 52f
    val footerY = height - 42f
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CBD5E1")
      strokeWidth = 1.2f
    }
    canvas.drawLine(margin, footerY - 22f, width - margin, footerY - 22f, linePaint)

    val leftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#64748B")
      textSize = 14f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#64748B")
      textSize = 14f
      textAlign = Paint.Align.RIGHT
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val dateStamp = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
    val modeLabel = if (options.inkMode == PrintInkMode.INK_SAVER) "Ink-Saver" else "Color"
    val privacyLabel = if (options.includePrivateNotes) "Private notes included" else "Shared household safe"
    val appTitle = if (options.includeBrandingHeader) branding.effectiveAppName else "FamilyOS"
    canvas.drawText(
      "$appTitle • ${householdName.ifBlank { "FamilyOS Home" }} • $dateStamp • $modeLabel • $privacyLabel",
      margin,
      footerY,
      leftPaint
    )
    canvas.drawText(
      "Page $pageNumber of $totalPages",
      width - margin,
      footerY,
      rightPaint
    )
  }

  internal fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
    if (maxWidth <= 20f || paint.measureText(text) <= maxWidth) return text
    val ellipsis = "…"
    val ellW = paint.measureText(ellipsis)
    var end = text.length
    while (end > 1 && paint.measureText(text, 0, end) + ellW > maxWidth) {
      end--
    }
    return text.substring(0, end).trimEnd() + ellipsis
  }

  private fun formatCents(cents: Int, symbol: String): String {
    return CareOutreachHelper.formatGiftAmount(cents, symbol)
  }

  // ---------------------------------------------------------------------------
  // 1. Relationships Birthdays, Anniversaries & Care Dates Calendar
  // ---------------------------------------------------------------------------
  fun renderRelationshipsDatesBitmap(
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

    val theme = themeFor("#9D174D", "#FDF2F8", options)
    val filteredDates = snapshot.upcomingRelationshipDates
      .filter { it.daysUntil <= options.dateWindowDays.coerceAtLeast(7) }
      .ifEmpty { snapshot.upcomingRelationshipDates.take(18) }
    val windowLabel = when {
      options.dateWindowDays >= 365 -> "Full Year Care Calendar"
      else -> "Next ${options.dateWindowDays} Days"
    }

    var y = drawMasthead(
      canvas = canvas,
      width = width,
      title = "Relationships & Care Dates Calendar",
      subtitle = "${snapshot.householdName} • $windowLabel • Outreach Channels & Planned Gifts",
      kicker = "RELATIONSHIPS & CARE",
      theme = theme,
      branding = snapshot.appBranding,
      options = options,
      context = context
    )

    val totalUpcomingGiftsCents = filteredDates.filter { it.includeGift }.sumOf { it.perGiftAmountCents }
    y = drawSummaryBand(
      canvas = canvas,
      width = width,
      yTop = y,
      metrics = listOf(
        "Upcoming Dates" to "${filteredDates.size}",
        "Planned Gifts" to formatCents(totalUpcomingGiftsCents, snapshot.currencySymbol),
        "Overdue Check-Ins" to "${snapshot.overdueCheckIns.size}",
        "People Tracked" to "${snapshot.relationshipPeople.size}"
      ),
      theme = theme
    )

    val margin = 52f
    val footerLimit = height - 80f
    y = drawSectionHeader(
      canvas, width, y,
      heading = "UPCOMING BIRTHDAYS, ANNIVERSARIES & MILESTONES",
      rightTag = "Check off when message/gift sent",
      theme = theme
    )

    val colHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 14f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val cellBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 16.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val cellNormal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 15.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val cellMuted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 14f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    val colCheck = margin + 4f
    val colDate = margin + 38f
    val colPerson = margin + 178f
    val colChannel = width - margin - 340f
    val colGift = width - margin - 165f

    canvas.drawText("DATE", colDate, y + 14f, colHeaderPaint)
    canvas.drawText("PERSON & OCCASION", colPerson, y + 14f, colHeaderPaint)
    canvas.drawText("CARE CHANNEL", colChannel, y + 14f, colHeaderPaint)
    canvas.drawText("GIFT / STATUS", colGift, y + 14f, colHeaderPaint)
    y += 24f

    val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.zebraColor }
    val rowDivider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E2E8F0")
      strokeWidth = 1f
    }

    if (filteredDates.isEmpty()) {
      y = drawWriteInRows(
        canvas, width, y + 6f, footerLimit - 180f,
        rowCount = 7,
        promptLabel = "No upcoming dates in this window yet — jot down birthdays or special occasions below:",
        theme = theme
      )
    } else {
      val rowH = 56f
      filteredDates.forEachIndexed { idx, item ->
        if (y + rowH > footerLimit - 140f) return@forEachIndexed
        if (idx % 2 == 1) {
          canvas.drawRect(margin, y, width - margin, y + rowH, zebraPaint)
        }
        drawCheckbox(canvas, colCheck, y + 18f, 18f, checked = false, theme = theme)

        val whenStr = when (item.daysUntil) {
          0 -> "TODAY"
          1 -> "Tomorrow"
          else -> "In ${item.daysUntil}d"
        }
        canvas.drawText(item.nextOccurrenceDateString.takeLast(5), colDate, y + 24f, cellBold)
        canvas.drawText(whenStr, colDate, y + 44f, cellMuted)

        val yrSuffix = item.yearsCount?.let { " (${CareOutreachHelper.formatOrdinal(it)})" } ?: ""
        canvas.drawText(
          ellipsize("${item.personName} — ${item.title}$yrSuffix", cellBold, colChannel - colPerson - 16f),
          colPerson,
          y + 24f,
          cellBold
        )
        val ideaLine = item.giftIdeas.ifBlank { item.notes.take(60) }.ifBlank { item.milestoneType.displayName }
        canvas.drawText(
          ellipsize(ideaLine, cellMuted, colChannel - colPerson - 16f),
          colPerson,
          y + 44f,
          cellMuted
        )

        canvas.drawText(
          ellipsize(item.preferredCareChannel.displayName, cellNormal, colGift - colChannel - 12f),
          colChannel,
          y + 24f,
          cellNormal
        )
        val handle = item.whatsappNumber.ifBlank { item.phone }.ifBlank { item.email }.ifBlank { item.instagramHandle }
        canvas.drawText(
          ellipsize(handle.ifBlank { "In-app draft" }, cellMuted, colGift - colChannel - 12f),
          colChannel,
          y + 44f,
          cellMuted
        )

        val giftLabel = if (item.includeGift && item.perGiftAmountCents > 0) {
          formatCents(item.perGiftAmountCents, snapshot.currencySymbol)
        } else if (item.includeGift) {
          "Gift planned"
        } else {
          "Card / Msg"
        }
        canvas.drawText(ellipsize(giftLabel, cellBold, width - margin - colGift), colGift, y + 24f, cellBold)
        canvas.drawText(ellipsize(item.giftStatus.displayName, cellMuted, width - margin - colGift), colGift, y + 44f, cellMuted)

        canvas.drawLine(margin, y + rowH, width - margin, y + rowH, rowDivider)
        y += rowH
      }
    }

    // Overdue Check-Ins Section at bottom if room
    if (y + 110f < footerLimit) {
      y += 16f
      y = drawSectionHeader(
        canvas, width, y,
        heading = "OVERDUE CHECK-INS & QUICK REACH-OUTS",
        rightTag = "${snapshot.overdueCheckIns.size} due",
        theme = theme
      )
      if (snapshot.overdueCheckIns.isEmpty()) {
        y = drawWriteInRows(
          canvas, width, y, footerLimit,
          rowCount = 3,
          promptLabel = "Everyone is caught up! Add extra notes or follow-ups:",
          theme = theme
        )
      } else {
        snapshot.overdueCheckIns.take(4).forEach { alert ->
          if (y + 34f <= footerLimit) {
            drawCheckbox(canvas, colCheck, y + 6f, 16f, checked = false, theme = theme)
            val txt = "${alert.displayName} (${alert.roleOrCategoryLabel}) — ${alert.daysSinceLastContact}d since last contact (${alert.frequency.displayName})"
            canvas.drawText(ellipsize(txt, cellNormal, width - margin * 2 - 44f), colDate, y + 20f, cellNormal)
            y += 34f
          }
        }
      }
    }

    drawStandardFooter(canvas, width, height, snapshot.householdName, snapshot.appBranding, options, pageNumber, totalPages)
    return bmp
  }

  // ---------------------------------------------------------------------------
  // 2. Yearly Gift Budget & Person Share Allocation Sheet
  // ---------------------------------------------------------------------------
  fun renderGiftBudgetAllocationBitmap(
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

    val theme = themeFor("#6D28D9", "#F5F3FF", options)
    val plan = snapshot.giftBudgetPlan
    val sym = snapshot.currencySymbol

    var y = drawMasthead(
      canvas = canvas,
      width = width,
      title = "Yearly Gift Budget & Share Allocation",
      subtitle = "${snapshot.householdName} • Formula: (Annual Budget × Person Share %) ÷ Yearly Gifts",
      kicker = "GIFT BUDGET PLANNER",
      theme = theme,
      branding = snapshot.appBranding,
      options = options,
      context = context
    )

    val balanceNote = when {
      plan.isBalancedExact -> "100% Balanced"
      plan.isOverAllocated -> "${CareOutreachHelper.formatPercentLabel(plan.totalAllocatedPercent)} (Over)"
      else -> "${CareOutreachHelper.formatPercentLabel(plan.totalAllocatedPercent)} Allocated"
    }

    y = drawSummaryBand(
      canvas = canvas,
      width = width,
      yTop = y,
      metrics = listOf(
        "Annual Budget" to formatCents(plan.annualBudgetCents, sym),
        "Allocation Total" to balanceNote,
        "Total Gifts / Yr" to "${plan.totalGiftsThisYear}",
        "Unallocated" to formatCents(plan.unallocatedCents, sym)
      ),
      theme = theme
    )

    val margin = 52f
    val footerLimit = height - 80f
    y = drawSectionHeader(
      canvas, width, y,
      heading = "PER-PERSON GIFT ALLOWANCE & TRACKER",
      rightTag = "${plan.allocations.count { it.giftEligible }} gift-eligible recipients",
      theme = theme
    )

    val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 14f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 16f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 15.5f
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 13.5f
    }

    val colCheck = margin + 4f
    val colName = margin + 36f
    val colShare = margin + 320f
    val colCount = margin + 430f
    val colYearAmt = margin + 540f
    val colPerGift = margin + 685f
    val colIdeas = margin + 835f

    canvas.drawText("RECIPIENT", colName, y + 14f, headPaint)
    canvas.drawText("SHARE %", colShare, y + 14f, headPaint)
    canvas.drawText("GIFTS/YR", colCount, y + 14f, headPaint)
    canvas.drawText("ANNUAL AMT", colYearAmt, y + 14f, headPaint)
    canvas.drawText("PER GIFT", colPerGift, y + 14f, headPaint)
    canvas.drawText("GIFT IDEAS / STATUS", colIdeas, y + 14f, headPaint)
    y += 24f

    val eligible = plan.allocations.filter { it.giftEligible }
    val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.zebraColor }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1f }

    if (eligible.isEmpty()) {
      y = drawWriteInRows(
        canvas, width, y + 8f, footerLimit,
        rowCount = 10,
        promptLabel = "No gift-eligible people configured yet — list recipients, % share, and gift ideas below:",
        theme = theme
      )
    } else {
      val rowH = 52f
      eligible.forEachIndexed { idx, alloc ->
        if (y + rowH > footerLimit - 120f) return@forEachIndexed
        if (idx % 2 == 1) {
          canvas.drawRect(margin, y, width - margin, y + rowH, zebraPaint)
        }
        drawCheckbox(canvas, colCheck, y + 16f, 18f, checked = alloc.giftStatus.name == "GIVEN", theme = theme)
        canvas.drawText(ellipsize(alloc.displayName, boldPaint, colShare - colName - 12f), colName, y + 23f, boldPaint)
        canvas.drawText(ellipsize(alloc.category.displayName, mutedPaint, colShare - colName - 12f), colName, y + 42f, mutedPaint)

        canvas.drawText(CareOutreachHelper.formatPercentLabel(alloc.sharePercent), colShare, y + 30f, boldPaint)
        canvas.drawText("${alloc.yearlyGiftsCount}", colCount + 16f, y + 30f, bodyPaint)
        canvas.drawText(formatCents(alloc.annualGiftAllowanceCents, sym), colYearAmt, y + 30f, bodyPaint)
        canvas.drawText(formatCents(alloc.perGiftAmountCents, sym), colPerGift, y + 30f, boldPaint)

        val maxIdeaW = width - margin - colIdeas
        canvas.drawText(ellipsize(alloc.giftIdeas.ifBlank { "—" }, bodyPaint, maxIdeaW), colIdeas, y + 23f, bodyPaint)
        canvas.drawText(ellipsize("Status: ${alloc.giftStatus.displayName}", mutedPaint, maxIdeaW), colIdeas, y + 42f, mutedPaint)
        canvas.drawLine(margin, y + rowH, width - margin, y + rowH, dividerPaint)
        y += rowH
      }

      // Totals footer row
      if (y + 44f <= footerLimit) {
        val totalBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.softFillColor }
        canvas.drawRect(margin, y + 4f, width - margin, y + 44f, totalBar)
        canvas.drawText("TOTAL ALLOCATED", colName, y + 30f, boldPaint)
        canvas.drawText(CareOutreachHelper.formatPercentLabel(plan.totalAllocatedPercent), colShare, y + 30f, boldPaint)
        canvas.drawText("${plan.totalGiftsThisYear}", colCount + 16f, y + 30f, boldPaint)
        canvas.drawText(formatCents(plan.totalAllocatedCents, sym), colYearAmt, y + 30f, boldPaint)
        y += 54f
      }

      if (y + 90f < footerLimit) {
        drawWriteInRows(
          canvas, width, y + 8f, footerLimit,
          rowCount = 4,
          promptLabel = "Gift shopping & wrapping notes:",
          theme = theme
        )
      }
    }

    drawStandardFooter(canvas, width, height, snapshot.householdName, snapshot.appBranding, options, pageNumber, totalPages)
    return bmp
  }

  // ---------------------------------------------------------------------------
  // 3. Emergency & External Contacts Directory (Fridge-Ready)
  // ---------------------------------------------------------------------------
  fun renderEmergencyContactsBitmap(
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

    val theme = themeFor("#B91C1C", "#FEF2F2", options)
    val visibleContacts = snapshot.externalContacts.filter { !it.isDeleted && (options.includePrivateNotes || !it.isPrivate) }
    val emergencyContacts = visibleContacts.filter { it.isEmergencyContact }
    val regularContacts = visibleContacts.filter { !it.isEmergencyContact }
    val keyFamilyPhones = snapshot.relationshipPeople
      .filter { !it.isDeleted && (options.includePrivateNotes || !it.isPrivate) && (it.phone.isNotBlank() || it.whatsappNumber.isNotBlank()) }

    var y = drawMasthead(
      canvas = canvas,
      width = width,
      title = "Emergency & Household Contacts Directory",
      subtitle = "${snapshot.householdName} • Pin Near Phone / Fridge for Babysitters, Guests & Family",
      kicker = "EMERGENCY & EXTERNAL NETWORK",
      theme = theme,
      branding = snapshot.appBranding,
      options = options,
      context = context
    )

    val margin = 52f
    val footerLimit = height - 80f

    // Highlighted Emergency Box
    y = drawSectionHeader(
      canvas, width, y,
      heading = "PRIORITY EMERGENCY CONTACTS",
      rightTag = "${emergencyContacts.size} marked emergency",
      theme = theme
    )

    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 17f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 15.5f
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 14f
    }

    fun drawContactCards(list: List<ExternalContact>, accentEmergency: Boolean) {
      val cardGap = 14f
      val cardW = (width - margin * 2 - cardGap) / 2f
      val cardH = 104f
      val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (accentEmergency && !theme.isInkSaver) Color.parseColor("#FEF2F2") else Color.WHITE
      }
      val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (accentEmergency) theme.alertColor else theme.borderColor
        style = Paint.Style.STROKE
        strokeWidth = if (accentEmergency) 2.2f else 1.3f
      }

      list.chunked(2).forEach { pair ->
        if (y + cardH > footerLimit - 60f) return@forEach
        pair.forEachIndexed { colIdx, contact ->
          val left = margin + colIdx * (cardW + cardGap)
          val rect = RectF(left, y, left + cardW, y + cardH)
          canvas.drawRoundRect(rect, 12f, 12f, bgPaint)
          canvas.drawRoundRect(rect, 12f, 12f, borderPaint)

          val titleText = if (contact.isEmergencyContact) "★ ${contact.fullName}" else contact.fullName
          canvas.drawText(ellipsize(titleText, boldPaint, cardW - 28f), left + 14f, y + 28f, boldPaint)
          val roleLine = listOf(contact.roleOrSpecialty, contact.organization).filter { it.isNotBlank() }.joinToString(" • ")
            .ifBlank { contact.category.displayName }
          canvas.drawText(ellipsize(roleLine, mutedPaint, cardW - 28f), left + 14f, y + 50f, mutedPaint)

          val phoneStr = contact.phone.ifBlank { contact.whatsappNumber }.ifBlank { "No phone saved" }
          canvas.drawText(ellipsize("Tel: $phoneStr", bodyPaint, cardW - 28f), left + 14f, y + 73f, bodyPaint)
          val secondary = contact.email.ifBlank { contact.address }.ifBlank { contact.notes.take(45) }
          canvas.drawText(ellipsize(secondary.ifBlank { "Preferred: ${contact.preferredCareChannel.displayName}" }, mutedPaint, cardW - 28f), left + 14f, y + 93f, mutedPaint)
        }
        y += cardH + 12f
      }
    }

    if (emergencyContacts.isEmpty()) {
      y = drawWriteInRows(
        canvas, width, y, y + 120f,
        rowCount = 2,
        promptLabel = "Mark any doctor, neighbor, or guardian as Emergency Contact in Relationships, or write below:",
        theme = theme
      )
      y += 10f
    } else {
      drawContactCards(emergencyContacts.take(6), accentEmergency = true)
    }

    // Key Family Phone Numbers
    if (keyFamilyPhones.isNotEmpty() && y + 120f < footerLimit) {
      y += 8f
      y = drawSectionHeader(canvas, width, y, heading = "CLOSE FAMILY NUMBERS", rightTag = "${keyFamilyPhones.size} family", theme = theme)
      keyFamilyPhones.take(6).forEach { p ->
        if (y + 34f <= footerLimit - 80f) {
          val tel = p.phone.ifBlank { p.whatsappNumber }
          val rowText = "${p.fullName} (${p.roleOrTitle.ifBlank { p.category.displayName }}) — $tel" +
            if (p.email.isNotBlank()) "  •  ${p.email}" else ""
          canvas.drawText(ellipsize(rowText, bodyPaint, width - margin * 2), margin + 8f, y + 20f, bodyPaint)
          y += 32f
        }
      }
      y += 8f
    }

    // External Network Directory
    if (y + 110f < footerLimit) {
      y = drawSectionHeader(
        canvas, width, y,
        heading = "COMMUNITY, DOCTORS, TEACHERS & SERVICES",
        rightTag = "${regularContacts.size} contacts",
        theme = theme
      )
      if (regularContacts.isEmpty()) {
        drawWriteInRows(canvas, width, y, footerLimit, rowCount = 4, promptLabel = "Additional neighborhood & service contacts:", theme = theme)
      } else {
        drawContactCards(regularContacts.take(8), accentEmergency = false)
      }
    }

    drawStandardFooter(canvas, width, height, snapshot.householdName, snapshot.appBranding, options, pageNumber, totalPages)
    return bmp
  }

  // ---------------------------------------------------------------------------
  // 4. Family Calendar & Pinned Fridge Notes Sheet
  // ---------------------------------------------------------------------------
  fun renderFamilyCalendarNotesBitmap(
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

    val theme = themeFor("#3730A3", "#EEF2FF", options)
    val anchor = snapshot.anchorDate.ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val daySpan = if (options.dateWindowDays <= 7) 7 else min(options.dateWindowDays, 30)
    val rangeDates = if (daySpan <= 7) FamilyDocumentPrinter.buildWeekDates(anchor) else FamilyDocumentPrinter.buildMonthDates(anchor)
    val dateSet = rangeDates.map { it.first }.toSet()

    val eventsInWindow = snapshot.calendarEvents
      .filter { it.dateString in dateSet || it.dateString >= anchor }
      .sortedWith(compareBy({ it.dateString }, { it.startTime }))
    val activeNotes = snapshot.householdNotes.sortedWith(compareByDescending<com.example.familyos.model.HouseholdNote> { it.pinned }.thenBy { it.completed })

    var y = drawMasthead(
      canvas = canvas,
      width = width,
      title = "Family Calendar & Fridge Pinboard",
      subtitle = "${snapshot.householdName} • Starting $anchor • $daySpan-Day Schedule & Shared Household Notes",
      kicker = "CALENDAR & HOME NOTES",
      theme = theme,
      branding = snapshot.appBranding,
      options = options,
      context = context
    )

    y = drawSummaryBand(
      canvas = canvas,
      width = width,
      yTop = y,
      metrics = listOf(
        "Family Events" to "${eventsInWindow.size}",
        "Care Milestones" to "${snapshot.upcomingRelationshipDates.count { it.daysUntil <= daySpan }}",
        "Pinned Notes" to "${activeNotes.count { it.pinned && !it.completed }}",
        "Open Notes" to "${activeNotes.count { !it.completed }}"
      ),
      theme = theme
    )

    val margin = 52f
    val footerLimit = height - 80f
    y = drawSectionHeader(
      canvas, width, y,
      heading = "SCHEDULED FAMILY EVENTS & MILESTONES",
      rightTag = "$daySpan-day view",
      theme = theme
    )

    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 16f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 15f
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 13.5f
    }
    val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.zebraColor }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1f }

    data class UnifiedCalRow(val dateStr: String, val timeStr: String, val title: String, val meta: String)
    val mergedRows = buildList {
      eventsInWindow.forEach { ev ->
        val time = if (ev.allDay) "All Day" else "${ev.startTime}–${ev.endTime}"
        val who = ev.memberNames.joinToString(", ").ifBlank { ev.eventCategory.displayName }
        add(UnifiedCalRow(ev.dateString, time, ev.title, listOf(who, ev.locationOrNote).filter { it.isNotBlank() }.joinToString(" • ")))
      }
      snapshot.upcomingRelationshipDates.filter { it.daysUntil <= daySpan }.forEach { rel ->
        add(UnifiedCalRow(rel.nextOccurrenceDateString, "Milestone", "${rel.personName}: ${rel.title}", rel.preferredCareChannel.displayName))
      }
    }.sortedWith(compareBy({ it.dateStr }, { it.timeStr }))

    if (mergedRows.isEmpty()) {
      y = drawWriteInRows(
        canvas, width, y, y + 230f,
        rowCount = 5,
        promptLabel = "No calendar events scheduled yet — write appointments and family plans below:",
        theme = theme
      )
    } else {
      val rowH = 48f
      mergedRows.take(12).forEachIndexed { idx, row ->
        if (y + rowH > footerLimit - 260f) return@forEachIndexed
        if (idx % 2 == 1) canvas.drawRect(margin, y, width - margin, y + rowH, zebraPaint)
        canvas.drawText(row.dateStr, margin + 8f, y + 22f, boldPaint)
        canvas.drawText(row.timeStr, margin + 8f, y + 40f, mutedPaint)
        val titleX = margin + 150f
        canvas.drawText(ellipsize(row.title, boldPaint, width - margin - titleX - 12f), titleX, y + 22f, boldPaint)
        canvas.drawText(ellipsize(row.meta, mutedPaint, width - margin - titleX - 12f), titleX, y + 40f, mutedPaint)
        canvas.drawLine(margin, y + rowH, width - margin, y + rowH, dividerPaint)
        y += rowH
      }
    }

    // Household Notes / Fridge Pinboard Section
    if (y + 120f < footerLimit) {
      y += 16f
      y = drawSectionHeader(
        canvas, width, y,
        heading = "HOUSEHOLD PINBOARD & ACTION NOTES",
        rightTag = "Check off when done",
        theme = theme
      )
      if (activeNotes.isEmpty()) {
        drawWriteInRows(canvas, width, y, footerLimit, rowCount = 5, promptLabel = "Family reminders & fridge notes:", theme = theme)
      } else {
        activeNotes.take(7).forEach { note ->
          if (y + 44f <= footerLimit) {
            drawCheckbox(canvas, margin + 4f, y + 10f, 18f, checked = note.completed, theme = theme)
            val pinPrefix = if (note.pinned) "📌 " else ""
            canvas.drawText(ellipsize("$pinPrefix${note.title}", boldPaint, width - margin * 2 - 44f), margin + 36f, y + 22f, boldPaint)
            val detail = listOf(note.body, note.dueLabel, note.authorMemberName).filter { it.isNotBlank() }.joinToString(" • ")
            if (detail.isNotBlank()) {
              canvas.drawText(ellipsize(detail, mutedPaint, width - margin * 2 - 44f), margin + 36f, y + 40f, mutedPaint)
            }
            y += 46f
          }
        }
        if (y + 60f < footerLimit) {
          drawWriteInRows(canvas, width, y + 4f, footerLimit, rowCount = 3, promptLabel = "Extra handwritten fridge notes:", theme = theme)
        }
      }
    }

    drawStandardFooter(canvas, width, height, snapshot.householdName, snapshot.appBranding, options, pageNumber, totalPages)
    return bmp
  }

  // ---------------------------------------------------------------------------
  // 5. Home Maintenance Checklist & Service Log Sheet
  // ---------------------------------------------------------------------------
  fun renderHomeMaintenanceBitmap(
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

    val theme = themeFor("#B45309", "#FFFBEB", options)
    val tasks = snapshot.maintenanceTasks.sortedWith(
      compareBy<com.example.familyos.model.MaintenanceTask> { it.status == MaintenanceTaskStatus.COMPLETED }
        .thenBy { it.dueDateString }
    )
    val logs = snapshot.maintenanceServiceLogs.sortedByDescending { it.serviceDateString }
    val openTasks = tasks.filter { it.status != MaintenanceTaskStatus.COMPLETED }
    val estTotalCents = openTasks.sumOf { it.estimatedCostCents }

    var y = drawMasthead(
      canvas = canvas,
      width = width,
      title = "Home Maintenance Checklist & Service Log",
      subtitle = "${snapshot.householdName} • Preventive Upkeep, Repairs & External Technician Callbacks",
      kicker = "HOME MAINTENANCE & CARE",
      theme = theme,
      branding = snapshot.appBranding,
      options = options,
      context = context
    )

    y = drawSummaryBand(
      canvas = canvas,
      width = width,
      yTop = y,
      metrics = listOf(
        "Open Tasks" to "${openTasks.size}",
        "Overdue / Due Soon" to "${tasks.count { it.status == MaintenanceTaskStatus.OVERDUE || it.status == MaintenanceTaskStatus.DUE_SOON }}",
        "Est. Upkeep Cost" to formatCents(estTotalCents, snapshot.currencySymbol),
        "Service Logs" to "${logs.size}"
      ),
      theme = theme
    )

    val margin = 52f
    val footerLimit = height - 80f
    y = drawSectionHeader(canvas, width, y, heading = "MAINTENANCE CHECKLIST", rightTag = "Mark completed on clipboard", theme = theme)

    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 16f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 15f
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 13.5f
    }
    val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.zebraColor }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1f }

    if (tasks.isEmpty()) {
      y = drawWriteInRows(canvas, width, y, y + 240f, rowCount = 5, promptLabel = "No maintenance tasks logged yet — record upcoming home checks below:", theme = theme)
    } else {
      val rowH = 50f
      tasks.take(11).forEachIndexed { idx, task ->
        if (y + rowH > footerLimit - 260f) return@forEachIndexed
        if (idx % 2 == 1) canvas.drawRect(margin, y, width - margin, y + rowH, zebraPaint)
        drawCheckbox(canvas, margin + 4f, y + 15f, 18f, checked = task.status == MaintenanceTaskStatus.COMPLETED, theme = theme)

        val titleX = margin + 36f
        val statusX = width - margin - 260f
        val costX = width - margin - 105f

        canvas.drawText(ellipsize(task.title, boldPaint, statusX - titleX - 14f), titleX, y + 22f, boldPaint)
        val meta = listOf(task.systemCategory.displayName, task.assignedMemberName.ifBlank { "Unassigned" }, task.notes.take(40))
          .filter { it.isNotBlank() }.joinToString(" • ")
        canvas.drawText(ellipsize(meta, mutedPaint, statusX - titleX - 14f), titleX, y + 41f, mutedPaint)

        canvas.drawText(task.dueDateString.ifBlank { task.scheduleType.displayName }, statusX, y + 22f, bodyPaint)
        canvas.drawText(task.status.displayName, statusX, y + 41f, mutedPaint)

        val costStr = if (task.estimatedCostCents > 0) formatCents(task.estimatedCostCents, snapshot.currencySymbol) else "—"
        canvas.drawText(costStr, costX, y + 30f, boldPaint)
        canvas.drawLine(margin, y + rowH, width - margin, y + rowH, dividerPaint)
        y += rowH
      }
    }

    if (y + 130f < footerLimit) {
      y += 16f
      y = drawSectionHeader(
        canvas, width, y,
        heading = "RECENT SERVICE LOGS & TECHNICIAN VISITS",
        rightTag = "Includes external worker callbacks",
        theme = theme
      )
      if (logs.isEmpty()) {
        drawWriteInRows(canvas, width, y, footerLimit, rowCount = 4, promptLabel = "Log contractor visits, warranties, or repair receipts:", theme = theme)
      } else {
        logs.take(6).forEach { log ->
          if (y + 46f <= footerLimit) {
            val headline = "${log.serviceDateString} — ${log.title} (${log.systemCategory.shortLabel})"
            val costTxt = if (log.costCents > 0) " • ${formatCents(log.costCents, snapshot.currencySymbol)}" else ""
            canvas.drawText(ellipsize("$headline$costTxt", boldPaint, width - margin * 2), margin + 6f, y + 20f, boldPaint)
            val workerInfo = if (log.isExternalWorkerVisit) {
              val solved = if (log.isProblemSolved) "Solved" else "Callback: ${log.promisedCallbackDateString.ifBlank { "Pending" }}"
              listOf(log.workerName, log.companyName, log.visitType, solved).filter { it.isNotBlank() }.joinToString(" • ")
            } else {
              listOf(log.performedByMemberName, log.providerOrNotes).filter { it.isNotBlank() }.joinToString(" • ")
            }
            canvas.drawText(ellipsize(workerInfo.ifBlank { log.healthStatus.displayName }, mutedPaint, width - margin * 2), margin + 6f, y + 39f, mutedPaint)
            canvas.drawLine(margin, y + 45f, width - margin, y + 45f, dividerPaint)
            y += 46f
          }
        }
      }
    }

    drawStandardFooter(canvas, width, height, snapshot.householdName, snapshot.appBranding, options, pageNumber, totalPages)
    return bmp
  }

  // ---------------------------------------------------------------------------
  // 6. Wardrobe Weekly Outfits & Capsule Packing List
  // ---------------------------------------------------------------------------
  fun renderWardrobeOutfitsCapsuleBitmap(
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

    val theme = themeFor("#0F766E", "#F0FDFA", options)
    val visibleItems = snapshot.wardrobeItems.filter { options.includePrivateNotes || !it.isPrivate }
    val itemsById = visibleItems.associateBy { it.id }
    val visibleOutfits = snapshot.outfitPlans
      .filter { options.includePrivateNotes || !it.isPrivate }
      .sortedBy { it.dateString }
    val visibleCapsules = snapshot.wardrobeCapsules.filter { options.includePrivateNotes || !it.isPrivate }
    val washCount = visibleItems.count { it.status == GarmentStatus.IN_WASH }

    var y = drawMasthead(
      canvas = canvas,
      width = width,
      title = "Wardrobe Weekly Outfits & Capsule List",
      subtitle = "${snapshot.householdName} • Planned Outfits, Packing Checklists & Laundry Readiness",
      kicker = "WARDROBE & PACKING STUDIO",
      theme = theme,
      branding = snapshot.appBranding,
      options = options,
      context = context
    )

    y = drawSummaryBand(
      canvas = canvas,
      width = width,
      yTop = y,
      metrics = listOf(
        "Planned Outfits" to "${visibleOutfits.size}",
        "Active Capsules" to "${visibleCapsules.size}",
        "Ready Pieces" to "${visibleItems.count { it.isWearableNow }}",
        "In Laundry" to "$washCount"
      ),
      theme = theme
    )

    val margin = 52f
    val footerLimit = height - 80f
    y = drawSectionHeader(canvas, width, y, heading = "WEEKLY OUTFIT SCHEDULE", rightTag = "Check when prepped / worn", theme = theme)

    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 16f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 13.5f
    }
    val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.zebraColor }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1f }

    if (visibleOutfits.isEmpty()) {
      y = drawWriteInRows(canvas, width, y, y + 230f, rowCount = 5, promptLabel = "No outfits planned yet — sketch out this week's looks below:", theme = theme)
    } else {
      val rowH = 52f
      visibleOutfits.take(8).forEachIndexed { idx, outfit ->
        if (y + rowH > footerLimit - 290f) return@forEachIndexed
        if (idx % 2 == 1) canvas.drawRect(margin, y, width - margin, y + rowH, zebraPaint)
        drawCheckbox(canvas, margin + 4f, y + 16f, 18f, checked = outfit.isWornCompleted, theme = theme)

        val dateX = margin + 36f
        val detailX = margin + 175f
        canvas.drawText(outfit.dateString, dateX, y + 23f, boldPaint)
        canvas.drawText(ellipsize("${outfit.occasion} • ${outfit.weatherTag}", mutedPaint, 130f), dateX, y + 42f, mutedPaint)

        val pieceNames = outfit.itemIds.mapNotNull { itemsById[it]?.name }.joinToString(", ")
        canvas.drawText(ellipsize("${outfit.title} (${outfit.memberName})", boldPaint, width - margin - detailX), detailX, y + 23f, boldPaint)
        canvas.drawText(ellipsize(pieceNames.ifBlank { outfit.notes.ifBlank { "Custom outfit set" } }, mutedPaint, width - margin - detailX), detailX, y + 42f, mutedPaint)
        canvas.drawLine(margin, y + rowH, width - margin, y + rowH, dividerPaint)
        y += rowH
      }
    }

    if (y + 140f < footerLimit) {
      y += 16f
      val featuredCapsule = visibleCapsules.firstOrNull()
      val capHeading = featuredCapsule?.let { "CAPSULE & PACKING CHECKLIST — ${it.title.uppercase(Locale.US)}" }
        ?: "CAPSULE & LAUNDRY WATCHLIST"
      y = drawSectionHeader(canvas, width, y, heading = capHeading, rightTag = featuredCapsule?.capsuleType?.displayName ?: "", theme = theme)

      if (featuredCapsule != null) {
        val capsuleEntries = buildList {
          featuredCapsule.itemIds.forEach { id ->
            val garment = itemsById[id]
            val name = garment?.let { "${it.name} (${it.status.badgeLabel})" } ?: "Garment #$id"
            add(name to (id in featuredCapsule.packedItemIds))
          }
          featuredCapsule.extraChecklist.forEach { extra ->
            add(extra to (extra in featuredCapsule.completedChecklist))
          }
        }
        val colW = (width - margin * 2 - 20f) / 2f
        capsuleEntries.take(12).chunked(2).forEach { pair ->
          if (y + 34f <= footerLimit - 60f) {
            pair.forEachIndexed { colIdx, (label, checked) ->
              val x = margin + colIdx * (colW + 20f)
              drawCheckbox(canvas, x + 4f, y + 6f, 16f, checked = checked, theme = theme)
              canvas.drawText(ellipsize(label, boldPaint, colW - 34f), x + 30f, y + 20f, boldPaint)
            }
            y += 34f
          }
        }
      } else {
        val laundryList = visibleItems.filter { it.status == GarmentStatus.IN_WASH || it.status == GarmentStatus.NEEDS_REPAIR }
        if (laundryList.isEmpty()) {
          drawWriteInRows(canvas, width, y, footerLimit, rowCount = 5, promptLabel = "Packing checklist & garment care notes:", theme = theme)
        } else {
          laundryList.take(6).forEach { item ->
            if (y + 34f <= footerLimit) {
              drawCheckbox(canvas, margin + 4f, y + 6f, 16f, checked = false, theme = theme)
              canvas.drawText(ellipsize("${item.name} — ${item.status.displayName} (${item.ownerMemberName})", boldPaint, width - margin * 2 - 44f), margin + 32f, y + 20f, boldPaint)
              y += 34f
            }
          }
        }
      }
    }

    drawStandardFooter(canvas, width, height, snapshot.householdName, snapshot.appBranding, options, pageNumber, totalPages)
    return bmp
  }

  // ---------------------------------------------------------------------------
  // 7. Household Budget & Spending Summary Sheet
  // ---------------------------------------------------------------------------
  fun renderHouseholdBudgetSummaryBitmap(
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

    val theme = themeFor("#065F46", "#ECFDF5", options)
    val sym = snapshot.currencySymbol
    val budget = snapshot.foodBudget
    val groceryEstCents = snapshot.groceryItems.sumOf { if (it.actualCostCents > 0) it.actualCostCents else it.estimatedCostCents }
    val purchasedCents = snapshot.groceryItems.filter { it.isPurchased }.sumOf { if (it.actualCostCents > 0) it.actualCostCents else it.estimatedCostCents }
    val wasteLossCents = snapshot.wasteRecords.sumOf { it.estimatedLossCents }
    val maintenanceEstCents = snapshot.maintenanceTasks.filter { it.status != MaintenanceTaskStatus.COMPLETED }.sumOf { it.estimatedCostCents }
    val giftPlan = snapshot.giftBudgetPlan

    var y = drawMasthead(
      canvas = canvas,
      width = width,
      title = "Household Budget & Spending Summary",
      subtitle = "${snapshot.householdName} • Food Budget, Grocery Spend, Annual Gift Fund & Upkeep Overview",
      kicker = "HOUSEHOLD FINANCES",
      theme = theme,
      branding = snapshot.appBranding,
      options = options,
      context = context
    )

    y = drawSummaryBand(
      canvas = canvas,
      width = width,
      yTop = y,
      metrics = listOf(
        "Monthly Food" to formatCents(budget.monthlyBudgetCents, sym),
        "Active Groceries" to formatCents(groceryEstCents, sym),
        "Annual Gift Fund" to formatCents(giftPlan.annualBudgetCents, sym),
        "Logged Waste Loss" to formatCents(wasteLossCents, sym)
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
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 15.5f
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 14f
    }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1f }

    // Section A: Budget Envelope Breakdown
    y = drawSectionHeader(canvas, width, y, heading = "HOUSEHOLD BUDGET ENVELOPES", rightTag = "Live snapshot", theme = theme)
    val remainingFoodCents = (budget.monthlyBudgetCents - purchasedCents).coerceAtLeast(0)
    val envelopeRows = listOf(
      Triple("Weekly Food Target", formatCents(budget.weeklyBudgetCents, sym), "Target weekly grocery & meal allocation"),
      Triple("Monthly Food Budget", formatCents(budget.monthlyBudgetCents, sym), "Purchased so far: ${formatCents(purchasedCents, sym)} • Remaining: ${formatCents(remainingFoodCents, sym)}"),
      Triple("Annual Relationship Gifts", formatCents(giftPlan.annualBudgetCents, sym), "${CareOutreachHelper.formatPercentLabel(giftPlan.totalAllocatedPercent)} allocated across ${giftPlan.totalGiftsThisYear} yearly gifts"),
      Triple("Open Home Maintenance Est.", formatCents(maintenanceEstCents, sym), "${snapshot.maintenanceTasks.count { it.status != MaintenanceTaskStatus.COMPLETED }} open upkeep tasks"),
      Triple("Food Waste Impact", formatCents(wasteLossCents, sym), "${snapshot.wasteRecords.size} logged items — aim to cut waste each month")
    )
    envelopeRows.forEachIndexed { idx, (label, amount, desc) ->
      if (idx % 2 == 1) {
        canvas.drawRect(margin, y, width - margin, y + 52f, Paint().apply { color = theme.zebraColor })
      }
      canvas.drawText(label, margin + 10f, y + 23f, boldPaint)
      canvas.drawText(ellipsize(desc, mutedPaint, width - margin * 2 - 220f), margin + 10f, y + 42f, mutedPaint)
      val amtPaint = Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT }
      canvas.drawText(amount, width - margin - 10f, y + 32f, amtPaint)
      canvas.drawLine(margin, y + 52f, width - margin, y + 52f, dividerPaint)
      y += 52f
    }

    // Section B: Top Gift Allocations Snapshot
    if (y + 150f < footerLimit) {
      y += 18f
      y = drawSectionHeader(canvas, width, y, heading = "TOP GIFT BUDGET ALLOCATIONS", rightTag = "Per-gift allowance", theme = theme)
      val topAllocs = giftPlan.allocations.filter { it.giftEligible && it.sharePercent > 0.0 }.sortedByDescending { it.sharePercent }.take(6)
      if (topAllocs.isEmpty()) {
        canvas.drawText("No gift shares allocated yet. Configure percentages in Relationships → Gift Budget.", margin + 8f, y + 22f, mutedPaint)
        y += 38f
      } else {
        topAllocs.forEach { alloc ->
          if (y + 34f <= footerLimit - 140f) {
            canvas.drawText(ellipsize("${alloc.displayName} (${CareOutreachHelper.formatPercentLabel(alloc.sharePercent)})", boldPaint, 420f), margin + 8f, y + 20f, boldPaint)
            canvas.drawText("${alloc.yearlyGiftsCount} gifts/yr • ${formatCents(alloc.perGiftAmountCents, sym)}/gift", margin + 450f, y + 20f, bodyPaint)
            val amtPaint = Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText("${formatCents(alloc.annualGiftAllowanceCents, sym)}/yr", width - margin - 8f, y + 20f, amtPaint)
            y += 34f
          }
        }
      }
    }

    // Section C: Handwritten Expense / Savings Notes
    if (y + 90f < footerLimit) {
      y += 14f
      drawWriteInRows(
        canvas, width, y, footerLimit,
        rowCount = 5,
        promptLabel = "Monthly receipt check-ins & family savings goals:",
        theme = theme
      )
    }

    drawStandardFooter(canvas, width, height, snapshot.householdName, snapshot.appBranding, options, pageNumber, totalPages)
    return bmp
  }

  // ---------------------------------------------------------------------------
  // 8. Home Library Catalog & Lending Ledger Sheet
  // ---------------------------------------------------------------------------
  fun renderHomeLibraryCatalogBitmap(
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

    val theme = themeFor("#1E3A8A", "#EFF6FF", options)
    val visibleBooks = snapshot.libraryBooks.filter { options.includePrivateNotes || !it.isPrivate }
    val readingCount = visibleBooks.count { it.readingStatus.name == "READING" }
    val completedCount = visibleBooks.count { it.readingStatus.name == "COMPLETED" }
    val lentBooks = visibleBooks.filter { it.isLentOut }

    var y = drawMasthead(
      canvas = canvas,
      width = width,
      title = "Home Library Catalog & Lending Ledger",
      subtitle = "${snapshot.householdName} • Bookcase Inventory, Reading Progress & Borrowed Books Tracker",
      kicker = "HOME LIBRARY & READING",
      theme = theme,
      branding = snapshot.appBranding,
      options = options,
      context = context
    )

    y = drawSummaryBand(
      canvas = canvas,
      width = width,
      yTop = y,
      metrics = listOf(
        "Catalog Books" to "${visibleBooks.size}",
        "Reading Now" to "$readingCount",
        "Completed" to "$completedCount",
        "Lent Out" to "${lentBooks.size}"
      ),
      theme = theme
    )

    val margin = 52f
    val footerLimit = height - 80f
    y = drawSectionHeader(
      canvas, width, y,
      heading = "FAMILY BOOKSHELF CATALOG",
      rightTag = "Check off when read / returned",
      theme = theme
    )

    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 16f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 15f
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 13.5f
    }
    val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.zebraColor }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1f }

    if (visibleBooks.isEmpty()) {
      y = drawWriteInRows(
        canvas, width, y, footerLimit - 140f,
        rowCount = 9,
        promptLabel = "No books cataloged yet — write titles, shelf locations, and borrowers below:",
        theme = theme
      )
    } else {
      val rowH = 52f
      visibleBooks.take(14).forEachIndexed { idx, book ->
        if (y + rowH > footerLimit - 160f) return@forEachIndexed
        if (idx % 2 == 1) canvas.drawRect(margin, y, width - margin, y + rowH, zebraPaint)
        drawCheckbox(canvas, margin + 4f, y + 16f, 18f, checked = book.readingStatus.name == "COMPLETED", theme = theme)

        val titleX = margin + 36f
        val shelfX = width - margin - 340f
        val statusX = width - margin - 150f

        canvas.drawText(ellipsize("${book.title} — ${book.author}", boldPaint, shelfX - titleX - 12f), titleX, y + 22f, boldPaint)
        val meta = "${book.category.displayName} • ${book.format.displayName} • ${book.currentPage}/${book.totalPages}p (${book.progressPercent}%)"
        canvas.drawText(ellipsize(meta, mutedPaint, shelfX - titleX - 12f), titleX, y + 42f, mutedPaint)

        canvas.drawText(ellipsize(book.shelfLocation, bodyPaint, statusX - shelfX - 10f), shelfX, y + 22f, bodyPaint)
        val lendingLine = if (book.isLentOut) "Lent: ${book.borrowerName}" else "On Home Shelf"
        canvas.drawText(ellipsize(lendingLine, mutedPaint, statusX - shelfX - 10f), shelfX, y + 42f, mutedPaint)

        canvas.drawText(ellipsize(book.readingStatus.displayName, boldPaint, width - margin - statusX), statusX, y + 30f, boldPaint)
        canvas.drawLine(margin, y + rowH, width - margin, y + rowH, dividerPaint)
        y += rowH
      }
    }

    if (y + 110f < footerLimit) {
      y += 14f
      drawWriteInRows(
        canvas, width, y, footerLimit,
        rowCount = 3,
        promptLabel = "New book wishlist & lending sign-out log:",
        theme = theme
      )
    }

    drawStandardFooter(canvas, width, height, snapshot.householdName, snapshot.appBranding, options, pageNumber, totalPages)
    return bmp
  }

  // ---------------------------------------------------------------------------
  // 9. Study Areas, Focus Schedule & Personal Growth Planner Sheet
  // ---------------------------------------------------------------------------
  fun renderStudyGrowthPlannerBitmap(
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

    val theme = themeFor("#4338CA", "#EEF2FF", options)
    val areas = snapshot.studyAreas
    val visibleGoals = snapshot.growthGoals.filter { options.includePrivateNotes || !it.isPrivate }
    val visibleNotes = snapshot.studyNotes.filter { options.includePrivateNotes || !it.isPrivate }
    val topStreak = visibleGoals.maxOfOrNull { it.streakDays } ?: 0

    var y = drawMasthead(
      canvas = canvas,
      width = width,
      title = "Study Areas & Personal Growth Planner",
      subtitle = "${snapshot.householdName} • Quiet Zones, Weekly Skill Habits, Milestones & Study Reflections",
      kicker = "STUDY & PERSONAL DEVELOPMENT",
      theme = theme,
      branding = snapshot.appBranding,
      options = options,
      context = context
    )

    y = drawSummaryBand(
      canvas = canvas,
      width = width,
      yTop = y,
      metrics = listOf(
        "Study Areas" to "${areas.size}",
        "Growth Goals" to "${visibleGoals.size}",
        "Top Streak" to "${topStreak}d",
        "Study Notes" to "${visibleNotes.size}"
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
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 15f
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 13.5f
    }
    val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.zebraColor }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1f }

    // Section A: Home Study Areas & Quiet Hours
    y = drawSectionHeader(canvas, width, y, heading = "HOME STUDY AREAS & QUIET HOURS", rightTag = "${areas.size} zones", theme = theme)
    if (areas.isEmpty()) {
      y = drawWriteInRows(canvas, width, y, y + 120f, rowCount = 2, promptLabel = "Configure home study desks or reading nooks:", theme = theme)
    } else {
      areas.take(4).forEachIndexed { idx, area ->
        val rowH = 48f
        if (idx % 2 == 1) canvas.drawRect(margin, y, width - margin, y + rowH, zebraPaint)
        canvas.drawText(ellipsize("${area.name} (${area.roomLocation})", boldPaint, 420f), margin + 10f, y + 21f, boldPaint)
        canvas.drawText(ellipsize("${area.environmentType.displayName} • ${area.lightingProfile}", mutedPaint, 420f), margin + 10f, y + 40f, mutedPaint)
        canvas.drawText(ellipsize("Quiet Hours: ${area.quietHoursSchedule}", bodyPaint, width - margin - 460f), margin + 450f, y + 21f, bodyPaint)
        canvas.drawText(ellipsize("Topic: ${area.currentSessionTopic.ifBlank { "Open Focus" }}", mutedPaint, width - margin - 460f), margin + 450f, y + 40f, mutedPaint)
        canvas.drawLine(margin, y + rowH, width - margin, y + rowH, dividerPaint)
        y += rowH
      }
    }

    // Section B: Personal Growth Goals & Milestones
    if (y + 180f < footerLimit) {
      y += 14f
      y = drawSectionHeader(canvas, width, y, heading = "PERSONAL GROWTH GOALS & HABIT TRACKER", rightTag = "Weekly targets & milestones", theme = theme)
      if (visibleGoals.isEmpty()) {
        y = drawWriteInRows(canvas, width, y, footerLimit - 120f, rowCount = 5, promptLabel = "Write personal growth goals & daily practice habits:", theme = theme)
      } else {
        visibleGoals.take(6).forEachIndexed { idx, goal ->
          val rowH = 54f
          if (y + rowH > footerLimit - 120f) return@forEachIndexed
          if (idx % 2 == 1) canvas.drawRect(margin, y, width - margin, y + rowH, zebraPaint)
          drawCheckbox(canvas, margin + 4f, y + 17f, 18f, checked = goal.status.name == "COMPLETED", theme = theme)
          val titleX = margin + 36f
          val statsX = width - margin - 230f
          canvas.drawText(ellipsize("${goal.title} [${goal.pillar.displayName}]", boldPaint, statsX - titleX - 12f), titleX, y + 22f, boldPaint)
          val nextMilestone = goal.milestones.firstOrNull { !it.isCompleted }?.title ?: "All milestones completed!"
          canvas.drawText(ellipsize("Habit: ${goal.habitPrompt.ifBlank { goal.habitCadence.displayName }} • Next: $nextMilestone", mutedPaint, statsX - titleX - 12f), titleX, y + 42f, mutedPaint)

          canvas.drawText("${goal.loggedMinutesThisWeek}/${goal.targetMinutesPerWeek}m wk", statsX, y + 22f, boldPaint)
          canvas.drawText("Streak: ${goal.streakDays}d • +${goal.rewardPointsOnCompletion} pts", statsX, y + 42f, mutedPaint)
          canvas.drawLine(margin, y + rowH, width - margin, y + rowH, dividerPaint)
          y += rowH
        }
      }
    }

    if (y + 95f < footerLimit) {
      y += 12f
      drawWriteInRows(
        canvas, width, y, footerLimit,
        rowCount = 3,
        promptLabel = "Weekly study reflections & key book takeaways:",
        theme = theme
      )
    }

    drawStandardFooter(canvas, width, height, snapshot.householdName, snapshot.appBranding, options, pageNumber, totalPages)
    return bmp
  }

  // ---------------------------------------------------------------------------
  // 10. Household Checklists & Packing Sheets (Privacy-Safe, Ink-Saver Ready)
  // ---------------------------------------------------------------------------
  fun renderHouseholdChecklistsBitmap(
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

    val theme = themeFor("#1D4ED8", "#EFF6FF", options)
    val eligibleLists = snapshot.checklists
      .filter { !it.isTemplate && !it.archived && (options.includePrivateNotes || !it.privateItem) }
      .sortedWith(
        compareByDescending<com.example.familyos.model.HouseholdChecklist> { it.id == snapshot.focusedChecklistId }
          .thenByDescending { it.pinned }
          .thenByDescending { it.updatedAtMillis }
      )

    val focusedList = snapshot.focusedChecklistId?.let { id ->
      eligibleLists.firstOrNull { it.id == id }
    }
    val renderLists = if (focusedList != null) listOf(focusedList) else eligibleLists.take(3)

    val totalItems = renderLists.sumOf { it.totalItemCount }
    val doneItems = renderLists.sumOf { it.completedItemCount }
    val topStreak = renderLists.maxOfOrNull { it.streakCount } ?: 0

    val sheetTitle = focusedList?.title ?: "Household Checklists & Routines"
    val sheetSubtitle = if (focusedList != null) {
      "${snapshot.householdName} • ${focusedList.category.displayName} • ${focusedList.recurrence.displayName}"
    } else {
      "${snapshot.householdName} • Shared Checklists, Sections, Sub-Items & Assignees"
    }

    var y = drawMasthead(
      canvas = canvas,
      width = width,
      title = sheetTitle,
      subtitle = sheetSubtitle,
      kicker = "CHECKLISTS & HOME OPS",
      theme = theme,
      branding = snapshot.appBranding,
      options = options,
      context = context
    )

    y = drawSummaryBand(
      canvas = canvas,
      width = width,
      yTop = y,
      metrics = listOf(
        "Checklists" to "${renderLists.size}",
        "Progress" to "$doneItems / $totalItems",
        "Completion" to "${if (totalItems == 0) 0 else (doneItems * 100) / totalItems}%",
        "Best Streak" to if (topStreak > 0) "${topStreak}x" else "Ready"
      ),
      theme = theme
    )

    val margin = 52f
    val footerLimit = height - 80f
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 16.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 15.5f
    }
    val subItemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 14f
    }
    val sectionLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.accentColor
      textSize = 14.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 13.5f
      textAlign = Paint.Align.RIGHT
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E2E8F0")
      strokeWidth = 1f
    }
    val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.zebraColor }

    if (renderLists.isEmpty()) {
      y = drawSectionHeader(
        canvas, width, y,
        heading = "CUSTOM FAMILY CHECKLIST",
        rightTag = "Pen-friendly write-in lines",
        theme = theme
      )
      drawWriteInRows(
        canvas, width, y, footerLimit,
        rowCount = 16,
        promptLabel = "No shared checklists selected yet — jot down tasks, packing items, or routine steps below:",
        theme = theme
      )
    } else {
      renderLists.forEachIndexed { listIdx, list ->
        if (y + 90f > footerLimit) return@forEachIndexed
        val rightMeta = buildString {
          append(list.recurrence.shortLabel)
          if (list.gamificationEnabled && list.pointsReward > 0) append(" • +${list.pointsReward} pts")
          if (list.requiresApproval) append(" • Sign-off")
        }
        y = drawSectionHeader(
          canvas, width, y,
          heading = list.title.uppercase(Locale.US),
          rightTag = rightMeta,
          theme = theme
        )

        if (context != null && renderLists.size == 1) {
          val posterBmp = ChecklistPosterMediaPipeline.decodePosterIllustrationBitmap(
            context = context,
            checklistId = list.id,
            checklistTitle = list.title,
            maxEdgePx = 1024
          )
          if (posterBmp != null && !posterBmp.isRecycled && y + 320f < footerLimit) {
            val artRect = RectF(margin, y + 6f, width - margin, y + 310f)
            val saveCount = canvas.save()
            val clipPath = android.graphics.Path().apply {
              addRoundRect(artRect, 16f, 16f, android.graphics.Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            val srcW = posterBmp.width.toFloat().coerceAtLeast(1f)
            val srcH = posterBmp.height.toFloat().coerceAtLeast(1f)
            val scaleFactor = maxOf(artRect.width() / srcW, artRect.height() / srcH)
            val drawW = srcW * scaleFactor
            val drawH = srcH * scaleFactor
            val left = artRect.left + (artRect.width() - drawW) / 2f
            val top = artRect.top + (artRect.height() - drawH) / 2f
            canvas.drawBitmap(
              posterBmp,
              null,
              RectF(left, top, left + drawW, top + drawH),
              Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            canvas.restoreToCount(saveCount)
            canvas.drawRoundRect(
              artRect,
              16f,
              16f,
              Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = theme.accentColor
              }
            )
            posterBmp.recycle()
            y = artRect.bottom + 14f
          }
        }

        val sections = list.sections
          .ifEmpty { listOf(com.example.familyos.model.ChecklistSection(id = "default", title = "Items")) }
        val knownSectionIds = sections.map { it.id }.toSet()

        sections.forEachIndexed { secIdx, sec ->
          val secItems = list.items
            .filter { it.sectionId == sec.id || (secIdx == 0 && it.sectionId !in knownSectionIds) }
            .sortedBy { it.sortOrder }
          if (secItems.isEmpty()) return@forEachIndexed

          if (sections.size > 1 && y + 28f < footerLimit) {
            canvas.drawText(
              ellipsize(sec.title.uppercase(Locale.US), sectionLabelPaint, width - margin * 2),
              margin + 6f,
              y + 18f,
              sectionLabelPaint
            )
            y += 26f
          }

          secItems.forEachIndexed { idx, item ->
            val hasNote = item.notes.isNotBlank()
            val baseRowH = if (hasNote) 50f else 36f
            if (y + baseRowH > footerLimit) return@forEachIndexed

            if (idx % 2 == 1) {
              canvas.drawRect(margin, y, width - margin, y + baseRowH, zebraPaint)
            }
            drawCheckbox(canvas, margin + 6f, y + 8f, 18f, checked = item.checked, theme = theme)

            val rightTag = listOfNotNull(
              item.dueTime.takeIf { it.isNotBlank() },
              item.assignedMemberName.takeIf { it.isNotBlank() }?.take(14)
            ).joinToString(" • ")

            val titleMaxW = width - margin * 2 - 44f - if (rightTag.isNotBlank()) 175f else 0f
            val titleX = margin + 36f
            canvas.drawText(
              ellipsize(item.title, if (item.checked) bodyPaint else boldPaint, titleMaxW),
              titleX,
              y + 23f,
              if (item.checked) bodyPaint else boldPaint
            )
            if (rightTag.isNotBlank()) {
              canvas.drawText(rightTag, width - margin - 8f, y + 23f, badgePaint)
            }
            if (hasNote) {
              canvas.drawText(
                ellipsize(item.notes, subItemPaint, width - margin * 2 - 44f),
                titleX,
                y + 42f,
                subItemPaint
              )
            }
            canvas.drawLine(margin, y + baseRowH, width - margin, y + baseRowH, dividerPaint)
            y += baseRowH

            // Render indented nested sub-items
            item.subItems.forEach { sub ->
              if (y + 28f <= footerLimit) {
                drawCheckbox(canvas, margin + 40f, y + 5f, 14f, checked = sub.checked, theme = theme)
                canvas.drawText(
                  ellipsize(sub.title, subItemPaint, width - margin * 2 - 70f),
                  margin + 64f,
                  y + 18f,
                  subItemPaint
                )
                y += 26f
              }
            }
          }
        }
        if (listIdx < renderLists.lastIndex) {
          y += 14f
        }
      }

      if (y + 95f < footerLimit) {
        y += 12f
        drawWriteInRows(
          canvas, width, y, footerLimit,
          rowCount = 4,
          promptLabel = "Extra items, parent sign-off initials, or quick notes:",
          theme = theme
        )
      }
    }

    drawStandardFooter(canvas, width, height, snapshot.householdName, snapshot.appBranding, options, pageNumber, totalPages)
    return bmp
  }

  /**
   * 11. HOUSEHOLD GOALS, PROJECTS & TASKS ROADMAP
   * Excludes private Goals, Projects, and Tasks unless [options.includePrivateNotes] is explicitly enabled.
   */
  fun renderGoalsProjectsRoadmapBitmap(
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions,
    width: Int,
    height: Int,
    pageNumber: Int,
    totalPages: Int,
    context: Context?
  ): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val theme = themeFor("#312E81", "#EEF2FF", options)
    val currency = snapshot.currencySymbol.ifBlank { "$" }
    val visibleGoals = snapshot.householdGoals.filter {
      !it.archived && (options.includePrivateNotes || !it.privateItem)
    }.sortedWith(compareByDescending<com.example.familyos.model.HouseholdGoal> { it.pinned }.thenByDescending { it.updatedAtMillis })
    val visibleProjects = snapshot.goalProjects.filter {
      it.status != com.example.familyos.model.ProjectStatus.ARCHIVED && (options.includePrivateNotes || !it.privateItem)
    }
    val visibleTasks = snapshot.projectTasks.filter {
      options.includePrivateNotes || !it.privateItem
    }
    val visibleChecklists = snapshot.checklists.filter {
      !it.isTemplate && !it.archived && (options.includePrivateNotes || !it.privateItem)
    }

    val totalDoneTasks = visibleTasks.count { it.isDone }
    val totalBudget = visibleProjects.sumOf { it.budgetAllocated }
    val totalSpent = visibleProjects.sumOf { it.totalSpent }

    var y = drawMasthead(
      canvas = canvas,
      width = width,
      title = "Goals, Projects & Tasks Roadmap",
      subtitle = "Shared household milestones, active projects, task checklists & budget progress",
      kicker = "GOALS & PROJECTS HUB",
      theme = theme,
      branding = snapshot.appBranding,
      options = options,
      context = context
    )

    y = drawSummaryBand(
      canvas = canvas,
      width = width,
      yTop = y,
      metrics = listOf(
        "Active Goals" to "${visibleGoals.size}",
        "Projects" to "${visibleProjects.size}",
        "Tasks Done" to "$totalDoneTasks / ${visibleTasks.size}",
        "Budget Used" to if (totalBudget > 0.0) {
          "$currency${String.format(Locale.US, "%.0f", totalSpent)} / $currency${String.format(Locale.US, "%.0f", totalBudget)}"
        } else {
          "No budget"
        }
      ),
      theme = theme
    )

    val margin = 52f
    val footerLimit = height - 80f
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 16.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 15f
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 13.5f
    }
    val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 13.5f
      textAlign = Paint.Align.RIGHT
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val barTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = if (theme.isInkSaver) Color.parseColor("#E2E8F0") else Color.parseColor("#E0E7FF")
    }
    val barFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.accentColor
    }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E2E8F0")
      strokeWidth = 1f
    }

    if (visibleGoals.isEmpty() && visibleProjects.isEmpty()) {
      y = drawSectionHeader(
        canvas, width, y,
        heading = "FAMILY GOALS & PROJECT PLANNER",
        rightTag = "Pen-friendly planning sheet",
        theme = theme
      )
      drawWriteInRows(
        canvas, width, y, footerLimit,
        rowCount = 16,
        promptLabel = "No shared goals or projects yet — map out your next family goal, milestones, and action tasks below:",
        theme = theme
      )
    } else {
      val visibleChecklistsById = visibleChecklists.associateBy { it.id }
      visibleGoals.forEach { goal ->
        if (y + 100f > footerLimit) return@forEach
        val rollup = GoalProjectEngine.computeGoalRollup(goal, visibleProjects, visibleTasks, visibleChecklistsById)
        val pct = (rollup.progressFraction * 100).toInt()
        val rightMeta = buildString {
          append("$pct% • ${goal.status.displayName}")
          if (rollup.totalBudgetAllocated > 0.0) {
            append(" • $currency${String.format(Locale.US, "%.0f", rollup.totalBudgetSpent)}/$currency${String.format(Locale.US, "%.0f", rollup.totalBudgetAllocated)}")
          }
        }
        y = drawSectionHeader(
          canvas, width, y,
          heading = goal.title.uppercase(Locale.US),
          rightTag = rightMeta,
          theme = theme
        )

        // Progress bar
        val barRect = RectF(margin, y, width - margin, y + 10f)
        canvas.drawRoundRect(barRect, 5f, 5f, barTrackPaint)
        if (rollup.progressFraction > 0.01f) {
          val fillRight = margin + (width - margin * 2) * rollup.progressFraction.coerceIn(0f, 1f)
          canvas.drawRoundRect(RectF(margin, y, fillRight, y + 10f), 5f, 5f, barFillPaint)
        }
        y += 20f

        // Optional Goal cover artwork banner (cached AI or uploaded photo, grayscale in Ink-Saver mode)
        val goalCoverBmp = context?.let { ctx ->
          GoalProjectCoverMediaPipeline.decodeCoverBitmap(
            context = ctx,
            targetKey = GoalProjectCoverMediaPipeline.targetKeyForGoal(goal.id),
            maxEdgePx = 420
          )
        }
        if (goalCoverBmp != null && y + 92f < footerLimit) {
          val thumbW = 152f
          val thumbH = 84f
          val thumbRect = RectF(margin, y, margin + thumbW, y + thumbH)
          drawRoadmapCoverThumbnail(
            canvas = canvas,
            sourceBmp = goalCoverBmp,
            dstRect = thumbRect,
            isInkSaver = theme.isInkSaver,
            borderColor = theme.borderColor,
            cornerRadius = 10f
          )
          val textX = margin + thumbW + 14f
          val textW = (width - margin - textX).coerceAtLeast(120f)
          val visionLine = goal.description.trim().ifBlank {
            "${goal.category.displayName} • ${rollup.completedMilestonesCount}/${rollup.totalMilestonesCount} milestones • ${rollup.projectCount} projects"
          }
          canvas.drawText(
            ellipsize(visionLine, bodyPaint, textW),
            textX,
            y + 24f,
            bodyPaint
          )
          val subMeta = buildString {
            append("${rollup.completedMilestonesCount}/${rollup.totalMilestonesCount} milestones")
            append(" • ${rollup.projectCount} projects")
            if (rollup.linkedChecklistCount > 0) append(" • ${rollup.linkedChecklistCount} checklists")
            if (rollup.bestHabitStreak > 0) append(" • ${rollup.bestHabitStreak}d streak")
          }
          canvas.drawText(
            ellipsize(subMeta, mutedPaint, textW),
            textX,
            y + 48f,
            mutedPaint
          )
          if (rollup.totalBudgetAllocated > 0.0) {
            canvas.drawText(
              ellipsize(
                "Budget: $currency${String.format(Locale.US, "%.0f", rollup.totalBudgetSpent)} / $currency${String.format(Locale.US, "%.0f", rollup.totalBudgetAllocated)}",
                mutedPaint,
                textW
              ),
              textX,
              y + 70f,
              mutedPaint
            )
          }
          y += thumbH + 12f
        } else {
          if (goalCoverBmp != null && !goalCoverBmp.isRecycled) goalCoverBmp.recycle()
          y += 2f
        }

        // Goal Milestones
        goal.milestones.forEach { ms ->
          if (y + 30f > footerLimit) return@forEach
          drawCheckbox(canvas, margin + 6f, y + 4f, 16f, checked = ms.completed, theme = theme)
          canvas.drawText(
            ellipsize("Milestone: ${ms.title}", if (ms.completed) mutedPaint else bodyPaint, width - margin * 2 - 44f),
            margin + 32f,
            y + 18f,
            if (ms.completed) mutedPaint else bodyPaint
          )
          y += 28f
        }

        // Projects under this goal
        val childProjects = visibleProjects.filter { it.goalId == goal.id }
        childProjects.forEach { proj ->
          if (y + 62f > footerLimit) return@forEach
          val projRollup = GoalProjectEngine.computeProjectRollup(proj, visibleTasks, visibleChecklistsById)
          val projPct = (projRollup.progressFraction * 100).toInt()
          val projCoverBmp = context?.let { ctx ->
            GoalProjectCoverMediaPipeline.decodeCoverBitmap(
              context = ctx,
              targetKey = GoalProjectCoverMediaPipeline.targetKeyForProject(proj.id),
              maxEdgePx = 280
            )
          }
          val projTag = buildString {
            append("${projRollup.doneTasksCount}/${projRollup.totalTasksCount} tasks ($projPct%)")
            if (proj.budgetAllocated > 0.0) {
              append(" • $currency${String.format(Locale.US, "%.0f", proj.totalSpent)}/$currency${String.format(Locale.US, "%.0f", proj.budgetAllocated)}")
            }
          }
          if (projCoverBmp != null && y + 52f < footerLimit) {
            val thumbW = 76f
            val thumbH = 44f
            drawRoadmapCoverThumbnail(
              canvas = canvas,
              sourceBmp = projCoverBmp,
              dstRect = RectF(margin + 8f, y + 2f, margin + 8f + thumbW, y + 2f + thumbH),
              isInkSaver = theme.isInkSaver,
              borderColor = theme.borderColor,
              cornerRadius = 7f
            )
            val titleX = margin + 8f + thumbW + 10f
            canvas.drawText(
              ellipsize("Project: ${proj.title}", boldPaint, width - margin - titleX - 180f),
              titleX,
              y + 20f,
              boldPaint
            )
            canvas.drawText(projTag, width - margin - 6f, y + 20f, rightPaint)
            canvas.drawText(
              ellipsize(proj.description.trim().ifBlank { "${proj.status.displayName} • ${proj.priority.displayName} priority" }, mutedPaint, width - margin - titleX - 16f),
              titleX,
              y + 39f,
              mutedPaint
            )
            y += thumbH + 10f
          } else {
            if (projCoverBmp != null && !projCoverBmp.isRecycled) projCoverBmp.recycle()
            canvas.drawText(
              ellipsize("Project: ${proj.title}", boldPaint, width - margin * 2 - 220f),
              margin + 8f,
              y + 20f,
              boldPaint
            )
            canvas.drawText(projTag, width - margin - 6f, y + 20f, rightPaint)
            y += 30f
          }

          val projTasks = visibleTasks.filter { it.projectId == proj.id }.sortedBy { it.isDone }.take(8)
          projTasks.forEach { task ->
            if (y + 30f > footerLimit) return@forEach
            drawCheckbox(canvas, margin + 22f, y + 4f, 15f, checked = task.isDone, theme = theme)
            val taskRight = listOfNotNull(
              task.priority.displayName,
              task.assignedMemberName.takeIf { it.isNotBlank() }?.take(12)
            ).joinToString(" • ")
            canvas.drawText(
              ellipsize(task.title, if (task.isDone) mutedPaint else bodyPaint, width - margin * 2 - 210f),
              margin + 46f,
              y + 17f,
              if (task.isDone) mutedPaint else bodyPaint
            )
            canvas.drawText(taskRight, width - margin - 6f, y + 17f, rightPaint)
            canvas.drawLine(margin + 22f, y + 26f, width - margin, y + 26f, dividerPaint)
            y += 28f
          }
          y += 6f
        }
        y += 10f
      }

      // Standalone Projects (not linked to a Goal)
      val standalone = visibleProjects.filter { it.goalId.isBlank() }
      if (standalone.isNotEmpty() && y + 90f < footerLimit) {
        y = drawSectionHeader(
          canvas, width, y,
          heading = "STANDALONE PROJECTS",
          rightTag = "${standalone.size} active",
          theme = theme
        )
        standalone.forEach { proj ->
          if (y + 56f > footerLimit) return@forEach
          val projRollup = GoalProjectEngine.computeProjectRollup(proj, visibleTasks, visibleChecklistsById)
          val projCoverBmp = context?.let { ctx ->
            GoalProjectCoverMediaPipeline.decodeCoverBitmap(
              context = ctx,
              targetKey = GoalProjectCoverMediaPipeline.targetKeyForProject(proj.id),
              maxEdgePx = 280
            )
          }
          val standaloneTag = "${projRollup.doneTasksCount}/${projRollup.totalTasksCount} tasks • ${(projRollup.progressFraction * 100).toInt()}%"
          if (projCoverBmp != null && y + 52f < footerLimit) {
            val thumbW = 76f
            val thumbH = 44f
            drawRoadmapCoverThumbnail(
              canvas = canvas,
              sourceBmp = projCoverBmp,
              dstRect = RectF(margin + 6f, y + 2f, margin + 6f + thumbW, y + 2f + thumbH),
              isInkSaver = theme.isInkSaver,
              borderColor = theme.borderColor,
              cornerRadius = 7f
            )
            val titleX = margin + 6f + thumbW + 10f
            canvas.drawText(
              ellipsize(proj.title, boldPaint, width - margin - titleX - 180f),
              titleX,
              y + 20f,
              boldPaint
            )
            canvas.drawText(standaloneTag, width - margin - 6f, y + 20f, rightPaint)
            canvas.drawText(
              ellipsize(proj.description.trim().ifBlank { "${proj.status.displayName} • ${proj.priority.displayName} priority" }, mutedPaint, width - margin - titleX - 16f),
              titleX,
              y + 39f,
              mutedPaint
            )
            y += thumbH + 10f
          } else {
            if (projCoverBmp != null && !projCoverBmp.isRecycled) projCoverBmp.recycle()
            canvas.drawText(
              ellipsize(proj.title, boldPaint, width - margin * 2 - 200f),
              margin + 6f,
              y + 20f,
              boldPaint
            )
            canvas.drawText(
              standaloneTag,
              width - margin - 6f,
              y + 20f,
              rightPaint
            )
            y += 28f
          }
          visibleTasks.filter { it.projectId == proj.id }.take(6).forEach { task ->
            if (y + 28f > footerLimit) return@forEach
            drawCheckbox(canvas, margin + 18f, y + 4f, 15f, checked = task.isDone, theme = theme)
            canvas.drawText(
              ellipsize(task.title, bodyPaint, width - margin * 2 - 140f),
              margin + 42f,
              y + 17f,
              bodyPaint
            )
            y += 26f
          }
          y += 8f
        }
      }

      if (y + 95f < footerLimit) {
        y += 10f
        drawWriteInRows(
          canvas, width, y, footerLimit,
          rowCount = 4,
          promptLabel = "Next steps, family notes, or budget updates:",
          theme = theme
        )
      }
    }

    drawStandardFooter(canvas, width, height, snapshot.householdName, snapshot.appBranding, options, pageNumber, totalPages)
    return bmp
  }

  private fun drawRoadmapCoverThumbnail(
    canvas: Canvas,
    sourceBmp: Bitmap,
    dstRect: RectF,
    isInkSaver: Boolean,
    borderColor: Int,
    cornerRadius: Float
  ) {
    try {
      if (sourceBmp.isRecycled || sourceBmp.width <= 0 || sourceBmp.height <= 0) return
      val dstAspect = dstRect.width() / dstRect.height().coerceAtLeast(1f)
      val srcAspect = sourceBmp.width.toFloat() / sourceBmp.height.toFloat().coerceAtLeast(1f)
      val srcRect = if (srcAspect > dstAspect) {
        val targetW = (sourceBmp.height * dstAspect).toInt().coerceIn(1, sourceBmp.width)
        val left = ((sourceBmp.width - targetW) / 2).coerceAtLeast(0)
        Rect(left, 0, left + targetW, sourceBmp.height)
      } else {
        val targetH = (sourceBmp.width / dstAspect).toInt().coerceIn(1, sourceBmp.height)
        val top = ((sourceBmp.height - targetH) / 2).coerceAtLeast(0)
        Rect(0, top, sourceBmp.width, top + targetH)
      }
      val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        if (isInkSaver) {
          val cm = ColorMatrix().apply { setSaturation(0f) }
          colorFilter = ColorMatrixColorFilter(cm)
        }
      }
      val clipPath = Path().apply {
        addRoundRect(dstRect, cornerRadius, cornerRadius, Path.Direction.CW)
      }
      val saveCount = canvas.save()
      canvas.clipPath(clipPath)
      canvas.drawBitmap(sourceBmp, srcRect, dstRect, bmpPaint)
      canvas.restoreToCount(saveCount)

      val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        color = borderColor
      }
      canvas.drawRoundRect(dstRect, cornerRadius, cornerRadius, borderPaint)
    } finally {
      if (!sourceBmp.isRecycled) {
        sourceBmp.recycle()
      }
    }
  }

  /**
   * 12. DAILY & WEEKLY HOUSEHOLD ROUTINES SCHEDULE
   * Renders Morning/Afternoon/Evening/Weekend flow blocks, steps with linked-space tags,
   * timed durations, streaks, and optional parent sign-off boxes while enforcing privacy.
   */
  fun renderHouseholdRoutinesBitmap(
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

    val theme = themeFor("#3730A3", "#EEF2FF", options)
    val eligible = snapshot.routines
      .filter { !it.isTemplate && !it.archived && (options.includePrivateNotes || !it.privateItem) }
      .sortedWith(
        compareByDescending<com.example.familyos.model.HouseholdRoutine> { it.id == snapshot.focusedRoutineId }
          .thenBy { it.timeBlock.ordinal }
          .thenBy { it.scheduledTime }
      )

    val focusedRoutine = snapshot.focusedRoutineId?.let { fid -> eligible.firstOrNull { it.id == fid } }
    val renderRoutines = if (focusedRoutine != null) listOf(focusedRoutine) else eligible.take(4)

    val totalSteps = renderRoutines.sumOf { it.totalStepCount }
    val doneSteps = renderRoutines.sumOf { it.completedStepCount }
    val totalMinutes = renderRoutines.sumOf { it.totalEstimatedMinutes }
    val topStreak = renderRoutines.maxOfOrNull { it.streakCount } ?: 0

    val sheetTitle = focusedRoutine?.title ?: "Daily & Weekly Household Routines"
    val sheetSubtitle = if (focusedRoutine != null) {
      "${snapshot.householdName} • ${focusedRoutine.timeBlock.displayName} • ${focusedRoutine.scheduledTime} • ${focusedRoutine.recurrence.displayName}"
    } else {
      "${snapshot.householdName} • Cross-System Flow Blocks, Timed Steps, Assignees & Streaks"
    }

    var y = drawMasthead(
      canvas = canvas,
      width = width,
      title = sheetTitle,
      subtitle = sheetSubtitle,
      kicker = "ROUTINES COMMAND HUB",
      theme = theme,
      branding = snapshot.appBranding,
      options = options,
      context = context
    )

    y = drawSummaryBand(
      canvas = canvas,
      width = width,
      yTop = y,
      metrics = listOf(
        "Routines" to "${renderRoutines.size}",
        "Steps Done" to "$doneSteps / $totalSteps",
        "Total Flow" to "${totalMinutes}m",
        "Best Streak" to if (topStreak > 0) "${topStreak}d" else "Start"
      ),
      theme = theme
    )

    val margin = 52f
    val footerLimit = height - 80f
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 16.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.primaryInk
      textSize = 15.5f
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.mutedInk
      textSize = 13.5f
    }
    val rightTagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = theme.accentColor
      textSize = 13.5f
      textAlign = Paint.Align.RIGHT
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E2E8F0")
      strokeWidth = 1f
    }
    val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.zebraColor }

    if (renderRoutines.isEmpty()) {
      y = drawSectionHeader(
        canvas, width, y,
        heading = "HOUSEHOLD ROUTINE SCHEDULE",
        rightTag = "Pen-friendly write-in chart",
        theme = theme
      )
      drawWriteInRows(
        canvas, width, y, footerLimit,
        rowCount = 15,
        promptLabel = "No shared routines yet — sketch Morning, Afternoon, and Evening steps below:",
        theme = theme
      )
    } else {
      renderRoutines.forEachIndexed { rIdx, routine ->
        if (y + 88f > footerLimit) return@forEachIndexed
        val rightMeta = buildString {
          append("${routine.timeBlock.shortLabel} ${routine.scheduledTime}")
          append(" • ${routine.totalEstimatedMinutes}m")
          if (routine.streakCount > 0) append(" • ${routine.streakCount}d streak")
          if (routine.gamificationEnabled && routine.pointsReward > 0) append(" • +${routine.pointsReward} pts")
          if (routine.requiresApproval) append(" • Sign-off")
        }
        y = drawSectionHeader(
          canvas, width, y,
          heading = routine.title.uppercase(Locale.US),
          rightTag = rightMeta,
          theme = theme
        )

        val assigneesLabel = routine.assignedMemberNames
          .ifEmpty { listOfNotNull(routine.ownerMemberName.takeIf { it.isNotBlank() }) }
          .joinToString(", ")
        if (assigneesLabel.isNotBlank() && y + 26f < footerLimit) {
          canvas.drawText(
            ellipsize("Lead / Assignees: $assigneesLabel • Cadence: ${routine.recurrence.displayName}", mutedPaint, width - margin * 2),
            margin + 6f,
            y + 16f,
            mutedPaint
          )
          y += 24f
        }

        val orderedSteps = routine.steps.sortedBy { it.sortOrder }
        orderedSteps.forEachIndexed { idx, step ->
          val hasNotes = step.notes.isNotBlank() || step.targetLabelSnapshot.isNotBlank()
          val rowH = if (hasNotes) 48f else 36f
          if (y + rowH > footerLimit) return@forEachIndexed

          if (idx % 2 == 1) {
            canvas.drawRect(margin, y, width - margin, y + rowH, zebraPaint)
          }
          drawCheckbox(canvas, margin + 6f, y + 8f, 18f, checked = step.checked, theme = theme)

          val metaTag = buildString {
            if (step.targetSpace != com.example.familyos.model.RoutineTargetSpace.GENERAL) {
              append("[${step.targetSpace.shortBadge}] ")
            }
            append("${step.estimatedMinutesRounded}m")
          }
          val titleMaxW = width - margin * 2 - 44f - 170f
          val titleX = margin + 36f
          canvas.drawText(
            ellipsize("${idx + 1}. ${step.title}", if (step.checked) bodyPaint else boldPaint, titleMaxW),
            titleX,
            y + 23f,
            if (step.checked) bodyPaint else boldPaint
          )
          canvas.drawText(metaTag, width - margin - 8f, y + 23f, rightTagPaint)

          if (hasNotes) {
            val detailLine = listOfNotNull(
              step.targetLabelSnapshot.takeIf { it.isNotBlank() }?.let { "Linked: $it" },
              step.notes.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
            canvas.drawText(
              ellipsize(detailLine, mutedPaint, width - margin * 2 - 44f),
              titleX,
              y + 41f,
              mutedPaint
            )
          }
          canvas.drawLine(margin, y + rowH, width - margin, y + rowH, dividerPaint)
          y += rowH
        }

        if (rIdx < renderRoutines.lastIndex) {
          y += 12f
        }
      }

      if (y + 92f < footerLimit) {
        y += 12f
        drawWriteInRows(
          canvas, width, y, footerLimit,
          rowCount = 3,
          promptLabel = "Parent sign-off initials, celebration notes, or routine adjustments:",
          theme = theme
        )
      }
    }

    drawStandardFooter(canvas, width, height, snapshot.householdName, snapshot.appBranding, options, pageNumber, totalPages)
    return bmp
  }

  /**
   * 13. HOUSEHOLD FINANCIAL CONTINUITY LEDGER
   */
  fun renderFinanceContinuityBitmap(
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions,
    width: Int,
    height: Int,
    pageNumber: Int,
    totalPages: Int,
    context: Context? = null
  ): Bitmap = HouseholdFinancePrintRenderers.renderFinanceContinuityBitmap(
    snapshot, options, width, height, pageNumber, totalPages, context
  )

  /**
   * 14. BILLS, SUBSCRIPTIONS & CREDIT CARDS SCHEDULE
   */
  fun renderBillsAndCardsBitmap(
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions,
    width: Int,
    height: Int,
    pageNumber: Int,
    totalPages: Int,
    context: Context? = null
  ): Bitmap = HouseholdFinancePrintRenderers.renderBillsAndCardsBitmap(
    snapshot, options, width, height, pageNumber, totalPages, context
  )

  /**
   * 15. FAMILY HOME BANK JARS & ALLOWANCE LEDGER
   */
  fun renderHomeBankLedgerBitmap(
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions,
    width: Int,
    height: Int,
    pageNumber: Int,
    totalPages: Int,
    context: Context? = null
  ): Bitmap = HouseholdFinancePrintRenderers.renderHomeBankLedgerBitmap(
    snapshot, options, width, height, pageNumber, totalPages, context
  )
}
