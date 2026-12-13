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
import com.example.familyos.model.CommunicationPrintSheetType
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
 * Generates optional warm diplomatic editorial artwork (`gemini-nano-banana-2.1`) and renders
 * crisp 1-page printable PDF wall/fridge guides via Android Canvas, PrintManager, and FileProvider share:
 * 1. Family Respect & Etiquette Charter
 * 2. Articulation & Power-Phrasing Sheet
 * 3. Ethical Social Psychology Quick-Guide
 * 4. Calm Conflict & Tough-Talk Fridge Poster
 */
object CommunicationPrintableRenderer {

  private const val TAG = "CommPrintableRenderer"
  private const val AI_IMAGE_MODEL = "gemini-nano-banana-2.1"
  private const val AI_TIMEOUT_MS = 60_000L
  private const val ART_DIR = "comm_print_art"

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
    sheetType: CommunicationPrintSheetType
  ): Result<String> = withContext(Dispatchers.IO) {
    try {
      val prompt = when (sheetType) {
        CommunicationPrintSheetType.FAMILY_ETIQUETTE_CHARTER -> """
          Warm modern editorial illustration of a sunlit family dining table with olive branches,
          ceramic teapot, open journal, and warm candle glow symbolizing respect, hospitality, and dignified conversation.
          Palette: deep slate indigo, warm terracotta, antique gold, soft parchment cream.
          Wide horizontal 16:9 composition. STRICTLY NO text, NO words, NO letters, NO numbers.
        """.trimIndent()

        CommunicationPrintSheetType.ARTICULATION_POWER_SHEET -> """
          Refined editorial illustration symbolizing eloquence, storytelling, and vocal clarity:
          a classic brass compass, fountain pen, golden soundwave ribbons, and laurel leaves on warm parchment.
          Palette: deep indigo navy, warm terracotta burgundy, antique gold, soft cream.
          Wide horizontal 16:9 composition. STRICTLY NO text, NO letters, NO words.
        """.trimIndent()

        CommunicationPrintSheetType.PSYCHOLOGY_QUICK_DECK -> """
          Elegant editorial illustration representing ethical social psychology, empathy, and human connection:
          two overlapping warm lanterns illuminating a serene garden bridge surrounded by sage botanicals.
          Palette: slate indigo, sage olive, antique gold, warm cream background.
          Wide horizontal 16:9 composition. STRICTLY NO text, NO letters, NO words.
        """.trimIndent()

        CommunicationPrintSheetType.CONFLICT_DEESCALATION_POSTER -> """
          Serene editorial illustration representing calm composure and peaceful resolution:
          still reflective mountain water, smooth stacked river stones, olive branch, and soft golden sunrise light.
          Palette: calm slate blue, sage green, warm sand, antique gold.
          Wide horizontal 16:9 composition. STRICTLY NO text, NO words, NO letters.
        """.trimIndent()
      }

      val response = withTimeout(AI_TIMEOUT_MS) { imageModel.generateContent(prompt) }
      val imgPart = response.candidates.firstOrNull()?.content?.parts
        ?.filterIsInstance<ImagePart>()?.firstOrNull()
        ?: return@withContext Result.failure(IllegalStateException("AI did not return artwork."))

      val outFile = File(artDir(context), "${sheetType.name.lowercase(Locale.US)}_banner.jpg")
      FileOutputStream(outFile).use { fos ->
        imgPart.image.compress(Bitmap.CompressFormat.JPEG, 88, fos)
      }
      Result.success(outFile.absolutePath)
    } catch (ce: CancellationException) {
      throw ce
    } catch (te: TimeoutCancellationException) {
      Result.failure(Exception("Artwork generation timed out. Tap again to retry."))
    } catch (qe: QuotaExceededException) {
      Result.failure(Exception("AI image quota reached temporarily. Please retry shortly."))
    } catch (e: Exception) {
      Log.e(TAG, "Editorial illustration generation failed", e)
      Result.failure(Exception("Could not generate artwork right now."))
    }
  }

  fun printGuide(
    context: Context,
    sheetType: CommunicationPrintSheetType,
    householdName: String,
    familyMotto: String,
    artPath: String?
  ): Boolean {
    return runCatching {
      val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
      val jobName = "FamilyOS_${sheetType.name.lowercase(Locale.US)}"
      val adapter = object : PrintDocumentAdapter() {
        private var pdfDoc: PrintedPdfDocument? = null
        override fun onLayout(
          oldAttributes: PrintAttributes?,
          newAttributes: PrintAttributes,
          cancellationSignal: CancellationSignal?,
          callback: LayoutResultCallback,
          extras: Bundle?
        ) {
          if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
          }
          pdfDoc = PrintedPdfDocument(context, newAttributes)
          val info = PrintDocumentInfo.Builder("$jobName.pdf")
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
          val doc = pdfDoc ?: return
          val page = doc.startPage(0)
          drawSheetOnCanvas(
            canvas = page.canvas,
            pageWidth = page.info.pageWidth.toFloat(),
            pageHeight = page.info.pageHeight.toFloat(),
            sheetType = sheetType,
            householdName = householdName,
            familyMotto = familyMotto,
            artPath = artPath
          )
          doc.finishPage(page)
          try {
            FileOutputStream(destination.fileDescriptor).use { out -> doc.writeTo(out) }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
          } catch (e: Exception) {
            callback.onWriteFailed(e.message)
          } finally {
            doc.close()
            pdfDoc = null
          }
        }
      }
      printManager.print(jobName, adapter, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.NA_LETTER).build())
      true
    }.getOrDefault(false)
  }

  fun shareGuidePdf(
    context: Context,
    sheetType: CommunicationPrintSheetType,
    householdName: String,
    familyMotto: String,
    artPath: String?
  ): Boolean {
    return runCatching {
      val doc = PdfDocument()
      val shareDir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
      val file = File(shareDir, "FamilyOS_${sheetType.name.lowercase(Locale.US)}.pdf")
      try {
        val pageInfo = PdfDocument.PageInfo.Builder(612, 792, 1).create()
        val page = doc.startPage(pageInfo)
        drawSheetOnCanvas(
          canvas = page.canvas,
          pageWidth = 612f,
          pageHeight = 792f,
          sheetType = sheetType,
          householdName = householdName,
          familyMotto = familyMotto,
          artPath = artPath
        )
        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
      } finally {
        doc.close()
      }

      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "${sheetType.title} — $householdName")
        clipData = android.content.ClipData.newUri(context.contentResolver, sheetType.title, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      val chooser = Intent.createChooser(intent, "Share ${sheetType.title}").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(chooser)
      true
    }.getOrDefault(false)
  }

  private fun drawSheetOnCanvas(
    canvas: Canvas,
    pageWidth: Float,
    pageHeight: Float,
    sheetType: CommunicationPrintSheetType,
    householdName: String,
    familyMotto: String,
    artPath: String?
  ) {
    val margin = 34f
    val contentW = pageWidth - margin * 2

    val bgPaint = Paint().apply { color = Color.parseColor("#FAF6EE") }
    canvas.drawRect(0f, 0f, pageWidth, pageHeight, bgPaint)

    val indigo = Color.parseColor("#24324D")
    val burgundy = Color.parseColor("#8C3B32")
    val gold = Color.parseColor("#B58428")
    val sage = Color.parseColor("#3E6254")
    val bodyInk = Color.parseColor("#2A2A2A")
    val mutedInk = Color.parseColor("#5C5A55")

    var y = margin

    // Optional AI Editorial Header Banner
    val artBitmap = artPath?.takeIf { it.isNotBlank() && File(it).exists() }?.let {
      runCatching { BitmapFactory.decodeFile(it) }.getOrNull()
    }
    if (artBitmap != null) {
      val bannerH = 98f
      val dst = RectF(margin, y, pageWidth - margin, y + bannerH)
      val src = Rect(0, 0, artBitmap.width, artBitmap.height)
      canvas.drawBitmap(artBitmap, src, dst, Paint(Paint.FILTER_BITMAP_FLAG))
      artBitmap.recycle()
      y += bannerH + 12f
    }

    // Header Banner Bar
    val headerBg = Paint().apply { color = indigo }
    canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 66f), 10f, 10f, headerBg)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 18f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E5D8B8")
      textSize = 10.5f
    }
    canvas.drawText(sheetType.title, margin + 14f, y + 28f, titlePaint)
    canvas.drawText("$householdName  •  ${sheetType.subtitle}", margin + 14f, y + 48f, subPaint)
    y += 78f

    // Motto Ribbon
    val mottoBg = Paint().apply { color = Color.parseColor("#EFE7D6") }
    canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 26f), 6f, 6f, mottoBg)
    val mottoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = burgundy
      textSize = 10f
      typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
    }
    canvas.drawText("“$familyMotto”", margin + 12f, y + 17f, mottoPaint)
    y += 38f

    val secTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = indigo
      textSize = 12.5f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val itemTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = burgundy
      textSize = 10.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = bodyInk
      textSize = 9.5f
    }
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#DDD3BE")
      style = Paint.Style.STROKE
      strokeWidth = 1f
    }

    fun drawWrappedLines(text: String, x: Float, startY: Float, maxW: Float, paint: Paint, lineH: Float): Float {
      var cy = startY
      val words = text.split(" ")
      var line = StringBuilder()
      for (w in words) {
        val candidate = if (line.isEmpty()) w else "$line $w"
        if (paint.measureText(candidate) <= maxW) {
          line = StringBuilder(candidate)
        } else {
          canvas.drawText(line.toString(), x, cy, paint)
          cy += lineH
          line = StringBuilder(w)
        }
      }
      if (line.isNotEmpty()) {
        canvas.drawText(line.toString(), x, cy, paint)
        cy += lineH
      }
      return cy
    }

    val sections: List<Pair<String, List<Pair<String, String>>>> = when (sheetType) {
      CommunicationPrintSheetType.FAMILY_ETIQUETTE_CHARTER -> listOf(
        "1. Everyday Warmth & Greeting Poise" to listOf(
          "Eye Contact & Warm Name" to "Look up, smile, and greet people by name when entering or leaving a room.",
          "Phone-Down Presence" to "Devices stay face-down during meals and conversations so every voice feels valued.",
          "Zero-Gossip Standard" to "We speak well of people behind their backs and address concerns directly with dignity."
        ),
        "2. How We Speak & Listen at Home" to listOf(
          "Whole-Body Listening" to "Let the speaker finish their complete thought before offering advice or replies.",
          "Celebrate Wins Loudly" to "Practice Active Constructive Responding: ask two curious questions about good news.",
          "Kind & Firm Boundaries" to "State limits calmly with Yes–No–Yes—never whining, yelling, or guilt-tripping."
        ),
        "3. Leadership & Character Reminders" to listOf(
          "Own Mistakes Cleanly" to "Skip excuses: 'Good catch—I missed that. Here is how I'll fix it right now.'",
          "Praise Effort Publicly" to "Notice hard work, courage, and quiet kindness across every age at the table."
        )
      )

      CommunicationPrintSheetType.ARTICULATION_POWER_SHEET -> listOf(
        "1. Speaking Frameworks to Master" to listOf(
          "BLUF (Adults & Leaders)" to "Bottom Line Up Front -> 2–3 supporting facts -> Clear next decision.",
          "PREP (Teens & Persuasion)" to "Point -> Reason -> Example -> Point. Crisp, structured, under 45 seconds.",
          "3-Beat Story (Kids & Family)" to "First (Moment) -> Then (Turning Point) -> Finally (Lesson or Win)."
        ),
        "2. High-Respect Phrasing Swaps" to listOf(
          "Drop Filler Words" to "Replace 'um, like, basically, sort of' with a calm 2-second silent breath.",
          "Drop Weak Apologies" to "Swap 'Sorry to bother you...' -> 'Thank you for making a minute—here is the key update.'",
          "Swap Vague -> Vivid" to "Swap 'really good / stuff' -> 'dependable, well-paced, specific deliverable.'",
          "Downward Ending Tone" to "Finish key statements on a grounded downward note—avoid nervous uptalk."
        ),
        "3. Daily 60-Second Vocal Warmup" to listOf(
          "Posture & Tempo" to "Relax shoulders, exhale slowly, speak 15% slower than your rushed instinct."
        )
      )

      CommunicationPrintSheetType.PSYCHOLOGY_QUICK_DECK -> {
        val top10 = CommunicationMasteryEngine.builtInPsychologyDeck().take(10)
        listOf(
          "High-Trust Rapport, Calm Authority & Ethical Influence" to top10.map { card ->
            card.title to "${card.exactPhrasing} (${card.category.label})"
          }
        )
      }

      CommunicationPrintSheetType.CONFLICT_DEESCALATION_POSTER -> listOf(
        "The 5-Step Diplomatic Reset When Emotions Run Hot" to listOf(
          "Step 1 — Regulate Your Body First" to "Exhale slowly, drop shoulders, lower voice volume 10% and slow tempo 15%.",
          "Step 2 — Tactical Empathy Label" to "'It sounds like you feel frustrated / unheard about this—help me see what I missed.'",
          "Step 3 — Steelman Before Replying" to "Summarize their strongest point fairly until they say 'Yes, that's right.'",
          "Step 4 — Objective Observation + Proposal" to "'When X happened, I felt Y. What if we try Option A or Option B?'",
          "Step 5 — Dignified Reset Timeout" to "'I care too much about us to argue hot. Let's take 15 minutes and meet back at __:00.'"
        ),
        "Calibrated Questions That Cool Tension" to listOf(
          "Replace 'Why did you...?'" to "Use 'What got in the way?' or 'How can we prevent this together next time?'",
          "Us vs. The Problem" to "Never attack character; stay united on solving the shared obstacle."
        )
      )
    }

    for ((secHeader, rows) in sections) {
      if (y > pageHeight - 90f) break
      canvas.drawText(secHeader, margin, y + 12f, secTitlePaint)
      val accentLine = Paint().apply { color = gold; strokeWidth = 1.5f }
      canvas.drawLine(margin, y + 17f, pageWidth - margin, y + 17f, accentLine)
      y += 24f

      for ((k, v) in rows) {
        if (y > pageHeight - 54f) break
        val cardTop = y
        val estTextH = (((bodyPaint.measureText(v) / (contentW - 24f)).toInt() + 1) * 12f).coerceAtLeast(14f)
        val cardH = 22f + estTextH + 6f
        canvas.drawRoundRect(RectF(margin, cardTop, pageWidth - margin, cardTop + cardH), 8f, 8f, cardPaint)
        canvas.drawRoundRect(RectF(margin, cardTop, pageWidth - margin, cardTop + cardH), 8f, 8f, borderPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sage }
        canvas.drawCircle(margin + 10f, cardTop + 12f, 3f, dotPaint)
        canvas.drawText(k, margin + 18f, cardTop + 15f, itemTitlePaint)
        drawWrappedLines(v, margin + 18f, cardTop + 28f, contentW - 28f, bodyPaint, 12f)
        y += cardH + 6f
      }
      y += 6f
    }

    // Footer
    val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = mutedInk
      textSize = 8.5f
    }
    canvas.drawText(
      "FamilyOS Communication, Leadership & Social Mastery  •  Printed $dateStr  •  Ethical Influence & Respect Charter",
      margin,
      pageHeight - 18f,
      footerPaint
    )
  }
}
