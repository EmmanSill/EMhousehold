package com.example.familyos.domain

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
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
import com.example.familyos.model.CabinetExpiryStatus
import com.example.familyos.model.DEFAULT_HEALTH_DISCLAIMER
import com.example.familyos.model.HealthMedicinePrintSheetType
import com.example.familyos.model.HealthMedicineSnapshot
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Renders crisp, print-ready A4/Letter health sheets via Android PrintManager and PDF share:
 * 1. Daily Medication & Supplement Schedule
 * 2. Member Medical Complaints & Treatments Summary
 * 3. Family Medicine Cabinet & Expiry Audit
 */
object HealthMedicinePrintRenderer {

  private const val TAG = "HealthMedicinePrint"
  private const val PAGE_W = 595
  private const val PAGE_H = 842
  private const val MARGIN = 36f

  fun printSheet(
    context: Context,
    sheetType: HealthMedicinePrintSheetType,
    householdName: String,
    memberFilterId: String?,
    memberFilterName: String?,
    snapshot: HealthMedicineSnapshot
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
          pages: Array<out PageRange>,
          destination: ParcelFileDescriptor,
          cancellationSignal: CancellationSignal?,
          callback: WriteResultCallback
        ) {
          val doc = pdfDoc ?: run {
            callback.onWriteFailed("PDF document unavailable.")
            return
          }
          try {
            val page = doc.startPage(0)
            val canvas = page.canvas
            val scale = minOf(canvas.width.toFloat() / PAGE_W, canvas.height.toFloat() / PAGE_H)
            canvas.save()
            canvas.scale(scale, scale)
            drawSheet(canvas, sheetType, householdName, memberFilterId, memberFilterName, snapshot)
            canvas.restore()
            doc.finishPage(page)

            FileOutputStream(destination.fileDescriptor).use { doc.writeTo(it) }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
          } catch (e: Exception) {
            Log.e(TAG, "Error writing health printable sheet", e)
            callback.onWriteFailed(e.message)
          } finally {
            doc.close()
            pdfDoc = null
          }
        }
      }
      printManager.print(jobName, adapter, PrintAttributes.Builder().build())
      true
    }.getOrElse { err ->
      Log.e(TAG, "Failed launching PrintManager", err)
      false
    }
  }

  fun shareSheetPdf(
    context: Context,
    sheetType: HealthMedicinePrintSheetType,
    householdName: String,
    memberFilterId: String?,
    memberFilterName: String?,
    snapshot: HealthMedicineSnapshot
  ): Boolean {
    return runCatching {
      val pdf = PdfDocument()
      val page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
      drawSheet(page.canvas, sheetType, householdName, memberFilterId, memberFilterName, snapshot)
      pdf.finishPage(page)

      val dir = File(context.cacheDir, "shared_pdfs").apply { if (!exists()) mkdirs() }
      val file = File(dir, "familyos_${sheetType.name.lowercase(Locale.US)}.pdf")
      FileOutputStream(file).use { pdf.writeTo(it) }
      pdf.close()

      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "${householdName.ifBlank { "FamilyOS" }} — ${sheetType.title}")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(Intent.createChooser(intent, "Share ${sheetType.title}"))
      true
    }.getOrElse { err ->
      Log.e(TAG, "Failed sharing PDF sheet", err)
      false
    }
  }

  private fun drawSheet(
    canvas: Canvas,
    sheetType: HealthMedicinePrintSheetType,
    householdName: String,
    memberFilterId: String?,
    memberFilterName: String?,
    snapshot: HealthMedicineSnapshot
  ) {
    canvas.drawRect(0f, 0f, PAGE_W.toFloat(), PAGE_H.toFloat(), Paint().apply { color = Color.parseColor("#FCFBF8") })

    val headerRect = RectF(MARGIN, MARGIN, PAGE_W - MARGIN, MARGIN + 82f)
    canvas.drawRoundRect(headerRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F4C5C") })
    canvas.drawRoundRect(
      RectF(MARGIN + 16f, MARGIN + 14f, MARGIN + 106f, MARGIN + 30f),
      8f, 8f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D97706") }
    )

    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 8.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText(sheetType.badge, MARGIN + 24f, MARGIN + 25f, badgePaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 15.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText(sheetType.title, MARGIN + 16f, MARGIN + 52f, titlePaint)

    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E0F2FE")
      textSize = 9.5f
    }
    val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
    val scopeLabel = memberFilterName?.takeIf { it.isNotBlank() }?.let { "Member: $it" } ?: "All Household Members"
    canvas.drawText(
      "${householdName.ifBlank { "FamilyOS Home" }}  •  $scopeLabel  •  Printed $dateStr",
      MARGIN + 16f,
      MARGIN + 69f,
      subPaint
    )

    val bodyTop = MARGIN + 98f
    when (sheetType) {
      HealthMedicinePrintSheetType.MEDICATION_SCHEDULE ->
        drawMedicationScheduleBody(canvas, bodyTop, memberFilterId, snapshot)
      HealthMedicinePrintSheetType.MEDICAL_COMPLAINTS_LOG ->
        drawComplaintsBody(canvas, bodyTop, memberFilterId, snapshot)
      HealthMedicinePrintSheetType.MEDICINE_CABINET_AUDIT ->
        drawCabinetBody(canvas, bodyTop, snapshot)
    }

    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#64748B")
      textSize = 7.5f
    }
    canvas.drawText(truncate(DEFAULT_HEALTH_DISCLAIMER, 118), MARGIN, PAGE_H - 18f, footerPaint)
  }

  private fun drawMedicationScheduleBody(
    canvas: Canvas,
    startY: Float,
    memberFilterId: String?,
    snapshot: HealthMedicineSnapshot
  ) {
    var y = startY
    val schedules = snapshot.schedules.filter {
      it.active && (memberFilterId.isNullOrBlank() || it.memberId == memberFilterId)
    }
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CBD5E1")
      style = Paint.Style.STROKE
      strokeWidth = 1f
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 11f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F766E")
      textSize = 9f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#334155")
      textSize = 8.8f
    }

    if (schedules.isEmpty()) {
      canvas.drawText("No active medication or supplement schedules recorded.", MARGIN, y + 18f, bodyPaint)
      return
    }

    for (sched in schedules.take(10)) {
      if (y > PAGE_H - 92f) break
      val rect = RectF(MARGIN, y, PAGE_W - MARGIN, y + 66f)
      canvas.drawRoundRect(rect, 8f, 8f, cardPaint)
      canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

      val times = sched.reminderTimes.joinToString(", ").ifBlank { "As Needed" }
      canvas.drawText(
        "${truncate(sched.name, 42)}  —  ${sched.dosage.ifBlank { sched.kind.shortLabel }}",
        MARGIN + 10f,
        y + 18f,
        titlePaint
      )
      canvas.drawText(
        "${sched.memberName.ifBlank { "Member" }}  •  ${sched.frequency.shortLabel}  •  Times: $times",
        MARGIN + 10f,
        y + 32f,
        accentPaint
      )
      val inst = buildList {
        if (sched.instructions.isNotBlank()) add(sched.instructions)
        if (sched.purpose.isNotBlank()) add("For: ${sched.purpose}")
      }.joinToString(" | ")
      canvas.drawText(truncate(inst.ifBlank { "Follow label / practitioner directions." }, 86), MARGIN + 10f, y + 46f, bodyPaint)
      canvas.drawText("Weekly Check:  [ ] M   [ ] T   [ ] W   [ ] Th   [ ] F   [ ] S   [ ] Su", MARGIN + 10f, y + 59f, bodyPaint)
      y += 74f
    }
  }

  private fun drawComplaintsBody(
    canvas: Canvas,
    startY: Float,
    memberFilterId: String?,
    snapshot: HealthMedicineSnapshot
  ) {
    var y = startY
    val complaints = snapshot.complaints.filter {
      memberFilterId.isNullOrBlank() || it.memberId == memberFilterId
    }
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CBD5E1")
      style = Paint.Style.STROKE
      strokeWidth = 1f
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 11f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#334155")
      textSize = 8.6f
    }

    if (complaints.isEmpty()) {
      canvas.drawText("No medical complaints logged for this selection.", MARGIN, y + 18f, bodyPaint)
      return
    }

    for (c in complaints.take(8)) {
      if (y > PAGE_H - 96f) break
      val rect = RectF(MARGIN, y, PAGE_W - MARGIN, y + 78f)
      canvas.drawRoundRect(rect, 8f, 8f, cardPaint)
      canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

      canvas.drawText(
        "${c.memberName.ifBlank { "Member" }}: ${truncate(c.title, 44)}  [${c.severity.shortLabel} • ${c.status.shortLabel}]",
        MARGIN + 10f,
        y + 18f,
        titlePaint
      )
      canvas.drawText("Symptoms: ${truncate(c.symptoms.ifBlank { "—" }, 82)}", MARGIN + 10f, y + 34f, bodyPaint)
      val treatmentsLine = if (c.treatments.isEmpty()) {
        "None logged yet"
      } else {
        c.treatments.joinToString("; ") { t ->
          val kind = if (t.isAlternativeRemedy) "Alt" else "Med"
          "${t.name} ($kind - ${t.reliefRating.displayName})"
        }
      }
      canvas.drawText("Meds / Remedies Tried: ${truncate(treatmentsLine, 76)}", MARGIN + 10f, y + 50f, bodyPaint)
      val followUp = c.doctorFollowUpNote.ifBlank { c.triggersOrNotes }.ifBlank { "—" }
      canvas.drawText("Notes / Follow-Up: ${truncate(followUp, 80)}", MARGIN + 10f, y + 66f, bodyPaint)
      y += 86f
    }
  }

  private fun drawCabinetBody(
    canvas: Canvas,
    startY: Float,
    snapshot: HealthMedicineSnapshot
  ) {
    var y = startY
    val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F4C5C")
      textSize = 9.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#334155")
      textSize = 8.6f
    }
    val alertPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#B91C1C")
      textSize = 8.6f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    canvas.drawText("ITEM / ACTIVE INGREDIENT", MARGIN, y, headPaint)
    canvas.drawText("STOCK", MARGIN + 275f, y, headPaint)
    canvas.drawText("EXPIRY", MARGIN + 355f, y, headPaint)
    canvas.drawText("LOCATION", MARGIN + 435f, y, headPaint)
    y += 14f

    for (item in snapshot.cabinetItems.take(26)) {
      if (y > PAGE_H - 40f) break
      val expStatus = item.expiryStatus()
      val isAlert = item.isOutOfStock || item.isLowStock || expStatus == CabinetExpiryStatus.EXPIRED
      val label = "${item.name}${if (item.isAlternativeRemedy) " [Alt]" else ""}"
      canvas.drawText(truncate(label, 42), MARGIN, y, if (isAlert) alertPaint else bodyPaint)
      canvas.drawText("${item.quantityOnHand} ${item.unitLabel}", MARGIN + 275f, y, if (item.isOutOfStock || item.isLowStock) alertPaint else bodyPaint)
      canvas.drawText(item.expiryDateIso.ifBlank { "—" }, MARGIN + 355f, y, if (expStatus == CabinetExpiryStatus.EXPIRED) alertPaint else bodyPaint)
      canvas.drawText(truncate(item.storageLocation, 16), MARGIN + 435f, y, bodyPaint)
      y += 16f
    }
  }

  private fun truncate(text: String, maxChars: Int): String {
    val clean = text.replace("\n", " ").trim()
    return if (clean.length <= maxChars) clean else clean.take(maxChars - 1) + "…"
  }
}
