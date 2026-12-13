package com.example.familyos.domain

import android.content.ClipData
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
import androidx.core.content.FileProvider
import com.example.familyos.model.StudyReflectionNote
import com.example.familyos.model.VisualStudyCard
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Renders printable Visual Study Cards & Illustrated Study Note Sheets to high-contrast Bitmaps
 * and exports them via Android PrintManager or FileProvider + ClipData PDF share intents.
 */
object LibraryVisualStudyPdfRenderer {

  fun renderVisualCardBitmap(
    card: VisualStudyCard,
    linkedBookTitle: String = "",
    widthPx: Int = 1240,
    heightPx: Int = 1754
  ): Bitmap {
    return renderSheetBitmap(
      title = card.title,
      badge = card.diagramStyle.displayName,
      subtitle = linkedBookTitle.ifBlank { "Family Learning & Visual Study Studio" },
      imagePath = card.imagePath,
      highlightQuote = card.keyTakeaway,
      bodyText = "Topic Focus: ${card.topic}",
      actionPrompt = "Review this visual diagram, explain it aloud in your own words, and sketch key connections from memory.",
      widthPx = widthPx,
      heightPx = heightPx
    )
  }

  fun renderVisualNoteBitmap(
    note: StudyReflectionNote,
    linkedBookTitle: String = "",
    widthPx: Int = 1240,
    heightPx: Int = 1754
  ): Bitmap {
    return renderSheetBitmap(
      title = note.title.ifBlank { "Visual Study Note" },
      badge = note.noteType.displayName,
      subtitle = listOf(linkedBookTitle, note.pageReference.takeIf { it.isNotBlank() }?.let { "Page $it" }.orEmpty())
        .filter { it.isNotBlank() }
        .joinToString(" • ")
        .ifBlank { "Family Study Reflection Sheet" },
      imagePath = note.attachmentImagePath,
      highlightQuote = note.quoteOrHighlight,
      bodyText = note.reflectionBody,
      actionPrompt = note.actionItem,
      widthPx = widthPx,
      heightPx = heightPx
    )
  }

  private fun renderSheetBitmap(
    title: String,
    badge: String,
    subtitle: String,
    imagePath: String,
    highlightQuote: String,
    bodyText: String,
    actionPrompt: String,
    widthPx: Int,
    heightPx: Int
  ): Bitmap {
    val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val accent = Color.parseColor("#3730A3")
    val softBg = Color.parseColor("#F5F3FF")
    val ink = Color.parseColor("#0F172A")
    val muted = Color.parseColor("#475569")

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 5f
      color = accent
    }
    canvas.drawRoundRect(RectF(28f, 28f, widthPx - 28f, heightPx - 28f), 26f, 26f, borderPaint)

    val margin = 56f
    val fullW = widthPx - margin * 2
    var y = 58f

    // Header bar
    val headerRect = RectF(margin, y, widthPx - margin, y + 150f)
    canvas.drawRoundRect(headerRect, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E0E7FF")
      textSize = 22f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 38f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E0E7FF")
      textSize = 22f
    }
    canvas.drawText(badge.uppercase(), margin + 26f, y + 42f, badgePaint)
    canvas.drawText(title.take(40), margin + 26f, y + 92f, titlePaint)
    canvas.drawText(subtitle.take(64), margin + 26f, y + 130f, subPaint)
    y += 180f

    // Visual Diagram / Photo Box
    if (imagePath.isNotBlank()) {
      val file = File(imagePath)
      if (file.exists()) {
        val art = BitmapFactory.decodeFile(file.absolutePath)
        if (art != null) {
          val maxBoxH = 740f
          val aspect = art.width.toFloat() / art.height.toFloat().coerceAtLeast(1f)
          val targetW = fullW
          val targetH = (targetW / aspect).coerceAtMost(maxBoxH)
          val drawW = targetH * aspect
          val left = margin + (fullW - drawW) / 2f
          val imgRect = RectF(left, y, left + drawW, y + targetH)
          canvas.drawRoundRect(
            RectF(margin, y, widthPx - margin, y + targetH + 16f),
            18f,
            18f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBg }
          )
          canvas.drawBitmap(art, Rect(0, 0, art.width, art.height), imgRect, Paint(Paint.FILTER_BITMAP_FLAG))
          art.recycle()
          y += targetH + 40f
        }
      }
    }

    val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accent
      textSize = 26f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ink
      textSize = 24f
    }
    val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ink
      textSize = 25f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBg }

    if (highlightQuote.isNotBlank()) {
      val box = RectF(margin, y, widthPx - margin, y + 160f)
      canvas.drawRoundRect(box, 16f, 16f, cardPaint)
      canvas.drawText("KEY CONCEPT & TAKEAWAY", margin + 24f, y + 40f, secPaint)
      drawWrapped(canvas, highlightQuote, margin + 24f, y + 82f, fullW - 48f, quotePaint, 3)
      y += 184f
    }

    if (bodyText.isNotBlank() && y < heightPx - 260f) {
      val box = RectF(margin, y, widthPx - margin, (y + 190f).coerceAtMost(heightPx - 140f))
      canvas.drawRoundRect(box, 16f, 16f, cardPaint)
      canvas.drawText("STUDY NOTES & DETAILS", margin + 24f, y + 40f, secPaint)
      drawWrapped(canvas, bodyText, margin + 24f, y + 80f, fullW - 48f, bodyPaint, 4)
      y = box.bottom + 24f
    }

    if (actionPrompt.isNotBlank() && y < heightPx - 160f) {
      val box = RectF(margin, y, widthPx - margin, (heightPx - 96f).coerceAtLeast(y + 120f))
      canvas.drawRoundRect(box, 16f, 16f, cardPaint)
      canvas.drawText("ACTIVE RECALL & NEXT ACTION", margin + 24f, y + 40f, secPaint)
      drawWrapped(canvas, actionPrompt, margin + 24f, y + 80f, fullW - 48f, bodyPaint, 3)
    }

    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = muted
      textSize = 20f
    }
    val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
    canvas.drawText("FamilyOS Learning & Library Visual Study Sheet • Printed $dateStr", margin, heightPx - 46f, footerPaint)
    return bmp
  }

  private fun drawWrapped(
    canvas: Canvas,
    text: String,
    x: Float,
    startY: Float,
    maxWidth: Float,
    paint: Paint,
    maxLines: Int
  ) {
    val words = text.trim().split(Regex("\\s+"))
    var line = ""
    var count = 0
    var y = startY
    for (w in words) {
      val test = if (line.isEmpty()) w else "$line $w"
      if (paint.measureText(test) <= maxWidth) {
        line = test
      } else {
        canvas.drawText(line, x, y, paint)
        count++
        if (count >= maxLines) return
        y += paint.textSize + 8f
        line = w
      }
    }
    if (line.isNotBlank() && count < maxLines) {
      canvas.drawText(line, x, y, paint)
    }
  }

  fun shareVisualStudyPdf(context: Context, bitmap: Bitmap, fileStem: String): Result<File> = runCatching {
    val outDir = File(context.cacheDir, "library_prints")
    if (!outDir.exists()) outDir.mkdirs()
    val safeStem = fileStem.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36)
    val pdfFile = File(outDir, "${safeStem}.pdf")
    val pdf = PdfDocument()
    try {
      val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
      val page = pdf.startPage(pageInfo)
      page.canvas.drawBitmap(
        bitmap,
        Rect(0, 0, bitmap.width, bitmap.height),
        RectF(0f, 0f, 595f, 842f),
        Paint(Paint.FILTER_BITMAP_FLAG)
      )
      pdf.finishPage(page)
      FileOutputStream(pdfFile).use { pdf.writeTo(it) }
    } finally {
      pdf.close()
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "application/pdf"
      putExtra(Intent.EXTRA_STREAM, uri)
      clipData = ClipData.newUri(context.contentResolver, "Visual Study Sheet", uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, "Share Visual Study Sheet PDF").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(chooser)
    pdfFile
  }

  fun printVisualStudySheet(context: Context, bitmap: Bitmap, jobName: String): Result<Unit> = runCatching {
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
        val page = doc.startPage(0)
        page.canvas.drawBitmap(
          bitmap,
          Rect(0, 0, bitmap.width, bitmap.height),
          RectF(0f, 0f, page.info.pageWidth.toFloat(), page.info.pageHeight.toFloat()),
          Paint(Paint.FILTER_BITMAP_FLAG)
        )
        doc.finishPage(page)
        try {
          FileOutputStream(destination.fileDescriptor).use { doc.writeTo(it) }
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
