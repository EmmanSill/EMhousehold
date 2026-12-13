package com.example.familyos.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.util.Log
import androidx.core.content.FileProvider
import com.example.familyos.model.*
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates optional warm editorial botanical/prosperity illustrations (`gemini-nano-banana-2.1`)
 * and renders crisp, high-resolution printable sheets via Android Canvas, PrintManager, and FileProvider PDF share:
 * 1. Family Wealth & Legacy Roadmap
 * 2. Kid 4-Jar Money Wall Chart (Earn • Save • Invest • Give)
 */
object WealthPrintableRenderer {

  private const val TAG = "WealthPrintableRenderer"
  private const val AI_IMAGE_MODEL = "gemini-nano-banana-2.1"
  private const val AI_TIMEOUT_MS = 60_000L
  private const val ART_DIR = "wealth_print_art"

  private val imageModel by lazy {
    Firebase.ai.generativeModel(
      modelName = AI_IMAGE_MODEL,
      generationConfig = generationConfig {
        responseModalities = listOf(ResponseModality.IMAGE)
      }
    )
  }

  private fun artDir(context: Context): File {
    val dir = File(context.applicationContext.filesDir, ART_DIR)
    if (!dir.exists()) dir.mkdirs()
    return dir
  }

  suspend fun generateEditorialHeaderArt(
    context: Context,
    sheetType: WealthPrintSheetType
  ): Result<String> = withContext(Dispatchers.IO) {
    try {
      val prompt = when (sheetType) {
        WealthPrintSheetType.FAMILY_WEALTH_ROADMAP -> """
          Create a warm, refined modern editorial botanical illustration representing family prosperity,
          generational roots, and sustainable living: a flourishing oak sapling growing beside a sunlit cozy home,
          golden sunrise rays, and lush sage leaves on a soft warm cream background.
          Palette: botanical emerald green, warm harvest gold, soft cream, muted indigo accents.
          Wide horizontal 16:9 banner composition.
          STRICTLY NO text, NO letters, NO words, NO numbers, NO currency symbols inside the image.
        """.trimIndent()

        WealthPrintSheetType.KID_FOUR_JAR_CHART -> """
          Create a joyful, warm storybook editorial illustration for children showing four cute clear glass mason jars
          sitting on a sunny wooden windowsill: one jar with golden stars, one with a tiny piggy bank emblem,
          one with a sprouting green seedling plant, and one with a warm heart ribbon.
          Palette: emerald green, sunny gold, soft sky blue, warm cream background.
          Wide horizontal 16:9 banner composition.
          STRICTLY NO text, NO words, NO letters, NO numbers inside the artwork.
        """.trimIndent()
      }

      val response = withTimeout(AI_TIMEOUT_MS) {
        imageModel.generateContent(prompt)
      }
      val imgPart = response.candidates
        .firstOrNull()
        ?.content
        ?.parts
        ?.filterIsInstance<ImagePart>()
        ?.firstOrNull()
        ?: return@withContext Result.failure(IllegalStateException("AI did not return an artwork image."))

      val bmp = imgPart.image
      val outFile = File(artDir(context), "${sheetType.name.lowercase(Locale.US)}_banner.jpg")
      FileOutputStream(outFile).use { fos ->
        bmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
      }
      Result.success(outFile.absolutePath)
    } catch (ce: CancellationException) {
      throw ce
    } catch (te: TimeoutCancellationException) {
      Result.failure(Exception("Artwork timed out. Tap Generate Artwork to try again."))
    } catch (qe: QuotaExceededException) {
      Result.failure(Exception("AI image quota reached temporarily. Please try again shortly."))
    } catch (e: Exception) {
      Log.e(TAG, "Wealth sheet illustration failed", e)
      Result.failure(Exception(e.message ?: "Unable to generate printable artwork right now."))
    }
  }

  fun renderWealthSheetBitmap(
    sheetType: WealthPrintSheetType,
    householdName: String,
    currencyCode: String,
    snapshot: WealthSustainabilitySnapshot,
    netWorthReport: HouseholdNetWorthReport,
    ecoSummary: EcoSavingsSummary,
    masteryOverview: WealthMasteryOverview,
    selectedKidProfile: KidFourJarProfile?,
    homeBankAccounts: List<HomeBankAccount>,
    inkSaver: Boolean = false,
    widthPx: Int = 1240,
    heightPx: Int = 1754
  ): Bitmap {
    val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(if (inkSaver) Color.WHITE else Color.parseColor("#FAF8F3"))

    val primary = if (inkSaver) Color.parseColor("#111827") else Color.parseColor("#1B6B50")
    val gold = if (inkSaver) Color.parseColor("#334155") else Color.parseColor("#B7791F")
    val indigo = if (inkSaver) Color.parseColor("#1E293B") else Color.parseColor("#3949AB")
    val softCard = if (inkSaver) Color.parseColor("#F8FAFC") else Color.WHITE
    val ink = Color.parseColor("#0F172A")
    val muted = Color.parseColor("#475569")

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 4f
      color = primary
    }
    canvas.drawRoundRect(RectF(24f, 24f, widthPx - 24f, heightPx - 24f), 26f, 26f, borderPaint)

    val margin = 52f
    var y = 52f

    // Header Banner
    val headerRect = RectF(margin, y, widthPx - margin, y + 144f)
    val headerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = if (inkSaver) Color.WHITE else primary
    }
    canvas.drawRoundRect(headerRect, 20f, 20f, headerFill)
    if (inkSaver) canvas.drawRoundRect(headerRect, 20f, 20f, borderPaint)

    val headerInk = if (inkSaver) ink else Color.WHITE
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = headerInk
      textSize = 40f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = headerInk
      textSize = 23f
    }

    val titleText = when (sheetType) {
      WealthPrintSheetType.FAMILY_WEALTH_ROADMAP -> "$householdName — Family Wealth & Eco Roadmap"
      WealthPrintSheetType.KID_FOUR_JAR_CHART -> {
        val kidName = selectedKidProfile?.memberName?.ifBlank { "Family Explorer" } ?: "Family Explorer"
        "$kidName's 4-Jar Money & Mastery Chart"
      }
    }
    canvas.drawText(titleText.take(44), margin + 28f, y + 66f, titlePaint)
    val subText = when (sheetType) {
      WealthPrintSheetType.FAMILY_WEALTH_ROADMAP -> "Mastery Tier: ${masteryOverview.tierLabel} (${masteryOverview.householdMasteryPercent}%) • Giving Goal: ${snapshot.givingPercentGoal}%"
      WealthPrintSheetType.KID_FOUR_JAR_CHART -> "$householdName • Earn • Save • Invest • Give Together"
    }
    canvas.drawText(subText, margin + 28f, y + 112f, subPaint)
    y += 170f

    // Optional AI Editorial Header Illustration
    val artPath = when (sheetType) {
      WealthPrintSheetType.FAMILY_WEALTH_ROADMAP -> snapshot.roadmapIllustrationPath
      WealthPrintSheetType.KID_FOUR_JAR_CHART -> snapshot.kidChartIllustrationPath
    }
    if (artPath.isNotBlank() && !inkSaver) {
      val artFile = File(artPath)
      if (artFile.exists()) {
        val artBmp = BitmapFactory.decodeFile(artFile.absolutePath)
        if (artBmp != null) {
          val boxH = 260f
          val dst = RectF(margin, y, widthPx - margin, y + boxH)
          canvas.drawBitmap(artBmp, Rect(0, 0, artBmp.width, artBmp.height), dst, null)
          artBmp.recycle()
          y += boxH + 22f
        }
      }
    }

    when (sheetType) {
      WealthPrintSheetType.FAMILY_WEALTH_ROADMAP -> {
        drawFamilyWealthRoadmapBody(
          canvas, currencyCode, snapshot, netWorthReport, ecoSummary, masteryOverview,
          widthPx, heightPx, margin, y, primary, gold, indigo, softCard, ink, muted
        )
      }
      WealthPrintSheetType.KID_FOUR_JAR_CHART -> {
        drawKidFourJarBody(
          canvas, currencyCode, snapshot, selectedKidProfile, homeBankAccounts,
          widthPx, heightPx, margin, y, primary, gold, indigo, softCard, ink, muted
        )
      }
    }

    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = muted
      textSize = 19f
    }
    val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
    canvas.drawText(
      "FamilyOS Wealth & Sustainability Academy • Printed $dateStr • Educational family planning sheet",
      margin,
      heightPx - 44f,
      footerPaint
    )
    return bmp
  }

  private fun drawFamilyWealthRoadmapBody(
    canvas: Canvas,
    currencyCode: String,
    snapshot: WealthSustainabilitySnapshot,
    netWorthReport: HouseholdNetWorthReport,
    ecoSummary: EcoSavingsSummary,
    masteryOverview: WealthMasteryOverview,
    widthPx: Int,
    heightPx: Int,
    margin: Float,
    startY: Float,
    primary: Int,
    gold: Int,
    indigo: Int,
    softCard: Int,
    ink: Int,
    muted: Int
  ) {
    var y = startY
    val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softCard }
    val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 2f
      color = Color.parseColor("#CBD5E1")
    }
    val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ink
      textSize = 27f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val metricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = primary
      textSize = 34f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = muted
      textSize = 21f
    }
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = gold
      textSize = 22f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    // 1. Legacy Statement Box
    val legacyBox = RectF(margin, y, widthPx - margin, y + 116f)
    canvas.drawRoundRect(legacyBox, 18f, 18f, cardFill)
    canvas.drawRoundRect(legacyBox, 18f, 18f, cardStroke)
    canvas.drawText("OUR FAMILY LEGACY & STEWARDSHIP PROMISE", margin + 24f, y + 36f, accentPaint)
    drawWrappedText(canvas, "\"${snapshot.familyLegacyStatement}\"", margin + 24f, y + 72f, widthPx - margin * 2 - 48f, headingPaint, 2)
    y += 136f

    // 2. 4 Key Metric Cards (2x2)
    val colW = (widthPx - margin * 2 - 20f) / 2f
    val cards = listOf(
      Triple("Household Net Worth", WealthSustainabilityEngine.formatCompactCurrency(netWorthReport.netWorthCents, currencyCode), "Assets ${WealthSustainabilityEngine.formatCompactCurrency(netWorthReport.totalAssetsCents, currencyCode)} • Debt ${WealthSustainabilityEngine.formatCompactCurrency(netWorthReport.totalLiabilitiesCents, currencyCode)}"),
      Triple("Emergency Runway", "${String.format(Locale.US, "%.1f", netWorthReport.emergencyRunwayMonths)} months", "Savings Rate: ${netWorthReport.monthlySavingsRatePercent}% of monthly income"),
      Triple("Annual Eco-Savings", "${WealthSustainabilityEngine.formatCompactCurrency(ecoSummary.annualizedEcoHabitSavingsCents, currencyCode)}/yr", "10-Yr Invested Value: ${WealthSustainabilityEngine.formatCompactCurrency(ecoSummary.tenYearInvestedEcoValueCents, currencyCode)}"),
      Triple("Family Mastery", "${masteryOverview.householdMasteryPercent}% (${masteryOverview.tierLabel})", "${masteryOverview.completedLessonsHousehold}/${masteryOverview.totalLessons} Lessons • ${masteryOverview.councilsCompletedCount} Money Councils")
    )
    cards.chunked(2).forEach { row ->
      row.forEachIndexed { idx, (lbl, valStr, sub) ->
        val left = margin + idx * (colW + 20f)
        val rect = RectF(left, y, left + colW, y + 128f)
        canvas.drawRoundRect(rect, 16f, 16f, cardFill)
        canvas.drawRoundRect(rect, 16f, 16f, cardStroke)
        canvas.drawText(lbl, left + 20f, y + 34f, labelPaint)
        canvas.drawText(valStr, left + 20f, y + 78f, metricPaint)
        canvas.drawText(sub.take(44), left + 20f, y + 108f, labelPaint)
      }
      y += 146f
    }

    // 3. Milestone Wealth Goals & Sinking Funds
    canvas.drawText("Sinking Funds & Wealth Milestones", margin, y + 26f, headingPaint)
    y += 42f
    val barBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0") }
    val barFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary }
    snapshot.sinkingFunds.take(4).forEach { sf ->
      if (y > heightPx - 360f) return@forEach
      val box = RectF(margin, y, widthPx - margin, y + 92f)
      canvas.drawRoundRect(box, 14f, 14f, cardFill)
      canvas.drawRoundRect(box, 14f, 14f, cardStroke)
      val pct = if (sf.targetAmountCents > 0L) (sf.savedAmountCents.toFloat() / sf.targetAmountCents.toFloat()).coerceIn(0f, 1f) else 0f
      canvas.drawText(sf.title.take(46), margin + 20f, y + 34f, headingPaint)
      val amtStr = "${WealthSustainabilityEngine.formatCompactCurrency(sf.savedAmountCents, currencyCode)} / ${WealthSustainabilityEngine.formatCompactCurrency(sf.targetAmountCents, currencyCode)} (${(pct * 100).toInt()}%)"
      canvas.drawText(amtStr, widthPx - margin - 20f - labelPaint.measureText(amtStr), y + 34f, labelPaint)
      val barLeft = margin + 20f
      val barRight = widthPx - margin - 20f
      canvas.drawRoundRect(RectF(barLeft, y + 54f, barRight, y + 72f), 9f, 9f, barBg)
      if (pct > 0f) {
        canvas.drawRoundRect(RectF(barLeft, y + 54f, barLeft + (barRight - barLeft) * pct, y + 72f), 9f, 9f, barFill)
      }
      y += 106f
    }

    // 4. Monthly Family Money Council 12-Month Stamp Tracker
    if (y < heightPx - 190f) {
      y += 12f
      val councilBox = RectF(margin, y, widthPx - margin, heightPx - 86f)
      canvas.drawRoundRect(councilBox, 18f, 18f, cardFill)
      canvas.drawRoundRect(councilBox, 18f, 18f, cardStroke)
      canvas.drawText("12-Month Family Money Council Stamp Tracker", margin + 24f, y + 40f, headingPaint)
      val months = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
      val circleStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = indigo
      }
      val centerText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = indigo
        textSize = 18f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
      val stepX = (widthPx - margin * 2 - 80f) / 6f
      months.forEachIndexed { idx, m ->
        val row = idx / 6
        val col = idx % 6
        val cx = margin + 70f + col * stepX
        val cy = y + 92f + row * 70f
        if (cy + 30f < heightPx - 96f) {
          canvas.drawCircle(cx, cy, 26f, circleStroke)
          canvas.drawText(m, cx, cy + 6f, centerText)
        }
      }
    }
  }

  private fun drawKidFourJarBody(
    canvas: Canvas,
    currencyCode: String,
    snapshot: WealthSustainabilitySnapshot,
    selectedKidProfile: KidFourJarProfile?,
    homeBankAccounts: List<HomeBankAccount>,
    widthPx: Int,
    heightPx: Int,
    margin: Float,
    startY: Float,
    primary: Int,
    gold: Int,
    indigo: Int,
    softCard: Int,
    ink: Int,
    muted: Int
  ) {
    var y = startY
    val profile = selectedKidProfile ?: KidFourJarProfile(memberName = "Young Explorer")
    val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softCard }
    val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 2.5f
      color = Color.parseColor("#CBD5E1")
    }
    val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ink
      textSize = 27f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = muted
      textSize = 21f
    }
    val bigPctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = primary
      textSize = 36f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    val kidJars = homeBankAccounts.filter {
      profile.memberId.isNotBlank() && it.ownerMemberId == profile.memberId
    }
    val totalKidBalance = kidJars.sumOf { it.balanceCents }

    // 4 Jar Grid (2x2)
    val jars = listOf(
      Triple("1. EARN / SPEND", "${profile.earnSpendPercent}%", "Smart everyday spending & treats"),
      Triple("2. SAVE JAR", "${profile.savePercent}%", "Goal: ${profile.savingsGoalTitle} (${WealthSustainabilityEngine.formatCompactCurrency(profile.savingsGoalCents, currencyCode)})"),
      Triple("3. INVEST JAR", "${profile.investPercent}%", "Compounding seed + ${profile.parentInvestMatchPercent}% parent match!"),
      Triple("4. GIVE JAR", "${profile.givePercent}%", "Generosity, kindness & helping others")
    )
    val colW = (widthPx - margin * 2 - 22f) / 2f
    jars.chunked(2).forEach { row ->
      row.forEachIndexed { idx, (title, pct, desc) ->
        val left = margin + idx * (colW + 22f)
        val rect = RectF(left, y, left + colW, y + 186f)
        canvas.drawRoundRect(rect, 18f, 18f, cardFill)
        canvas.drawRoundRect(rect, 18f, 18f, cardStroke)
        canvas.drawText(title, left + 22f, y + 38f, headingPaint)
        canvas.drawText(pct, left + 22f, y + 86f, bigPctPaint)
        drawWrappedText(canvas, desc, left + 22f, y + 116f, colW - 44f, bodyPaint, 2)
        // Coloring-friendly milestone boxes
        val boxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          style = Paint.Style.STROKE
          strokeWidth = 2f
          color = gold
        }
        for (b in 0..7) {
          val bx = left + 22f + b * 44f
          if (bx + 32f < left + colW - 16f) {
            canvas.drawRoundRect(RectF(bx, y + 146f, bx + 32f, y + 170f), 6f, 6f, boxStroke)
          }
        }
      }
      y += 204f
    }

    // Live Home Bank Summary Line
    val bankBox = RectF(margin, y, widthPx - margin, y + 72f)
    canvas.drawRoundRect(bankBox, 14f, 14f, cardFill)
    canvas.drawRoundRect(bankBox, 14f, 14f, cardStroke)
    canvas.drawText(
      "Home Bank Balance: ${FinanceCalculationEngine.formatCurrencyCents(totalKidBalance, currencyCode)}   •   Parent Invest Match: +${profile.parentInvestMatchPercent}%",
      margin + 24f,
      y + 44f,
      headingPaint
    )
    y += 96f

    // Weekly Money Challenges Checklist
    canvas.drawText("Weekly Earn • Save • Invest • Give Challenges (Check Off!)", margin, y + 26f, headingPaint)
    y += 44f
    val checkStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 3f
      color = indigo
    }
    snapshot.kidChallenges.take(6).forEach { ch ->
      if (y > heightPx - 120f) return@forEach
      val rowBox = RectF(margin, y, widthPx - margin, y + 78f)
      canvas.drawRoundRect(rowBox, 12f, 12f, cardFill)
      canvas.drawRoundRect(rowBox, 12f, 12f, cardStroke)
      canvas.drawRoundRect(RectF(margin + 20f, y + 22f, margin + 52f, y + 54f), 6f, 6f, checkStroke)
      canvas.drawText("[${ch.jarType.label.uppercase()}] ${ch.title} (+${ch.rewardPoints} pts)", margin + 70f, y + 36f, headingPaint)
      canvas.drawText(ch.description.take(86), margin + 70f, y + 64f, bodyPaint)
      y += 90f
    }
  }

  private fun drawWrappedText(
    canvas: Canvas,
    text: String,
    x: Float,
    startY: Float,
    maxWidth: Float,
    paint: Paint,
    maxLines: Int
  ) {
    val words = text.trim().split(Regex("\\s+"))
    if (words.isEmpty()) return
    var line = ""
    var lineCount = 0
    var y = startY
    for (word in words) {
      val test = if (line.isEmpty()) word else "$line $word"
      if (paint.measureText(test) <= maxWidth) {
        line = test
      } else {
        canvas.drawText(line, x, y, paint)
        lineCount++
        if (lineCount >= maxLines) return
        y += paint.textSize + 6f
        line = word
      }
    }
    if (line.isNotBlank() && lineCount < maxLines) {
      canvas.drawText(line, x, y, paint)
    }
  }

  fun exportSheetPdfAndShare(
    context: Context,
    bitmap: Bitmap,
    fileStem: String
  ): Result<File> = runCatching {
    val outDir = File(context.cacheDir, "wealth_prints")
    if (!outDir.exists()) outDir.mkdirs()
    val safeStem = fileStem.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36)
    val pdfFile = File(outDir, "${safeStem}.pdf")

    val pdf = PdfDocument()
    try {
      if (bitmap.isRecycled) error("Sheet preview is no longer available. Please regenerate.")
      val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
      val page = pdf.startPage(pageInfo)
      page.canvas.drawBitmap(
        bitmap,
        Rect(0, 0, bitmap.width, bitmap.height),
        RectF(0f, 0f, 595f, 842f),
        Paint(Paint.FILTER_BITMAP_FLAG)
      )
      pdf.finishPage(page)
      FileOutputStream(pdfFile).use { fos -> pdf.writeTo(fos) }
    } finally {
      pdf.close()
    }

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "application/pdf"
      putExtra(Intent.EXTRA_STREAM, uri)
      clipData = android.content.ClipData.newUri(context.contentResolver, "FamilyOS Wealth Sheet", uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(shareIntent, "Share or Save Family Wealth PDF").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(chooser)
    pdfFile
  }

  fun printSheetWithAndroidPrintManager(
    context: Context,
    bitmap: Bitmap,
    jobName: String
  ): Result<Unit> = runCatching {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
      ?: error("Print service unavailable on this device.")
    val adapter = object : PrintDocumentAdapter() {
      private var pdfDoc: PrintedPdfDocument? = null
      override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
      ) {
        pdfDoc = PrintedPdfDocument(context, newAttributes)
        if (cancellationSignal?.isCanceled == true) {
          callback.onLayoutCancelled()
          return
        }
        val info = PrintDocumentInfo.Builder("${jobName.take(36)}.pdf")
          .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
          .setPageCount(1)
          .build()
        callback.onLayoutFinished(info, true)
      }

      override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
      ) {
        val doc = pdfDoc ?: return callback.onWriteFailed("No print document")
        if (bitmap.isRecycled) {
          doc.close()
          pdfDoc = null
          return callback.onWriteFailed("Sheet preview bitmap was recycled")
        }
        val page = doc.startPage(0)
        val bounds = RectF(0f, 0f, page.info.pageWidth.toFloat(), page.info.pageHeight.toFloat())
        page.canvas.drawBitmap(
          bitmap,
          Rect(0, 0, bitmap.width, bitmap.height),
          bounds,
          Paint(Paint.FILTER_BITMAP_FLAG)
        )
        doc.finishPage(page)
        try {
          FileOutputStream(destination.fileDescriptor).use { fos -> doc.writeTo(fos) }
          callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
          callback.onWriteFailed(e.message)
        } finally {
          doc.close()
          pdfDoc = null
        }
      }
    }
    printManager.print(jobName, adapter, PrintAttributes.Builder().build())
  }
}
