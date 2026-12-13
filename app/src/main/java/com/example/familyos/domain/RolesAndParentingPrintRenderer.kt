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
import com.example.familyos.model.ChildDevelopmentStage
import com.example.familyos.model.MemberHouseholdRoleCharter
import com.example.familyos.model.PreBirthPhase
import com.example.familyos.model.RolesAndParentingSnapshot
import com.example.familyos.model.RolesParentingPrintSheetType
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Renders crisp, print-ready A4/Letter sheets for Household Roles & Responsibilities
 * and the Child Training & Development Preparedness System via Android Canvas,
 * Android PrintManager, and FileProvider PDF share.
 */
object RolesAndParentingPrintRenderer {

  private const val TAG = "RolesParentingPrint"
  private const val PAGE_W = 595 // A4 width in PostScript points (72 dpi)
  private const val PAGE_H = 842 // A4 height in PostScript points (72 dpi)
  private const val MARGIN = 36f

  private val currencyFormat: NumberFormat
    get() = NumberFormat.getCurrencyInstance(Locale.US)

  fun formatMoney(cents: Long): String = currencyFormat.format(cents / 100.0)

  fun printSheet(
    context: Context,
    sheetType: RolesParentingPrintSheetType,
    householdName: String,
    snapshot: RolesAndParentingSnapshot,
    visibleCharters: List<MemberHouseholdRoleCharter>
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
            val scaleX = canvas.width.toFloat() / PAGE_W.toFloat()
            val scaleY = canvas.height.toFloat() / PAGE_H.toFloat()
            val scale = minOf(scaleX, scaleY)
            canvas.save()
            canvas.scale(scale, scale)
            drawSheet(canvas, sheetType, householdName, snapshot, visibleCharters)
            canvas.restore()
            doc.finishPage(page)

            FileOutputStream(destination.fileDescriptor).use { fos ->
              doc.writeTo(fos)
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
          } catch (e: Exception) {
            Log.e(TAG, "Error writing printable sheet", e)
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
    sheetType: RolesParentingPrintSheetType,
    householdName: String,
    snapshot: RolesAndParentingSnapshot,
    visibleCharters: List<MemberHouseholdRoleCharter>
  ): Boolean {
    return runCatching {
      val pdf = PdfDocument()
      val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create()
      val page = pdf.startPage(pageInfo)
      drawSheet(page.canvas, sheetType, householdName, snapshot, visibleCharters)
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
    sheetType: RolesParentingPrintSheetType,
    householdName: String,
    snapshot: RolesAndParentingSnapshot,
    visibleCharters: List<MemberHouseholdRoleCharter>
  ) {
    // Crisp warm parchment page background
    val bgPaint = Paint().apply { color = Color.parseColor("#FCFBF8") }
    canvas.drawRect(0f, 0f, PAGE_W.toFloat(), PAGE_H.toFloat(), bgPaint)

    val headerRect = RectF(MARGIN, MARGIN, PAGE_W - MARGIN, MARGIN + 82f)
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E1B4B") }
    canvas.drawRoundRect(headerRect, 12f, 12f, headerPaint)

    val goldAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D97706") }
    canvas.drawRoundRect(
      RectF(MARGIN + 16f, MARGIN + 14f, MARGIN + 104f, MARGIN + 30f),
      8f,
      8f,
      goldAccent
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
      color = Color.parseColor("#E0E7FF")
      textSize = 9.5f
    }
    val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
    canvas.drawText(
      "${householdName.ifBlank { "FamilyOS Home" }}  •  Printed $dateStr",
      MARGIN + 16f,
      MARGIN + 69f,
      subPaint
    )

    val contentTop = MARGIN + 98f
    when (sheetType) {
      RolesParentingPrintSheetType.HOUSEHOLD_ROLE_CHARTER ->
        drawRoleCharterBody(canvas, contentTop, visibleCharters)
      RolesParentingPrintSheetType.PRE_BIRTH_CHECKLIST_BUDGET ->
        drawPreBirthBody(canvas, contentTop, snapshot)
      RolesParentingPrintSheetType.FAMILY_VALUES_POSTER ->
        drawCoreValuesBody(canvas, contentTop, snapshot)
      RolesParentingPrintSheetType.CALM_DISCIPLINE_GUIDE ->
        drawDisciplineBody(canvas, contentTop, snapshot)
      RolesParentingPrintSheetType.TRAINING_MILESTONES_ROADMAP ->
        drawMilestonesBody(canvas, contentTop, snapshot)
    }

    // Footer
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#64748B")
      textSize = 8f
    }
    canvas.drawText(
      "FamilyOS Household Governance & Child Preparedness • Keep posted where everyone stays encouraged and aligned.",
      MARGIN,
      PAGE_H - 18f,
      footerPaint
    )
  }

  private fun drawRoleCharterBody(
    canvas: Canvas,
    startY: Float,
    charters: List<MemberHouseholdRoleCharter>
  ) {
    var y = startY
    val maxY = PAGE_H - 42f
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CBD5E1")
      style = Paint.Style.STROKE
      strokeWidth = 1f
    }
    val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1E1B4B")
      textSize = 12f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val rolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#B45309")
      textSize = 9.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#334155")
      textSize = 9f
    }

    if (charters.isEmpty()) {
      canvas.drawText("No visible household role charters available.", MARGIN, y + 18f, bodyPaint)
      return
    }

    for (charter in charters) {
      if (y > maxY - 70f) break
      val duties = charter.roles.flatMap { role ->
        role.responsibilities.map { resp -> "[${role.effectiveTitle} • ${resp.cadence.shortLabel}] ${resp.title}" }
      }
      val shownDuties = duties.take(5)
      val cardHeight = 46f + (shownDuties.size * 14f) + if (charter.householdMission.isNotBlank()) 14f else 0f
      val rect = RectF(MARGIN, y, PAGE_W - MARGIN, (y + cardHeight).coerceAtMost(maxY))
      canvas.drawRoundRect(rect, 10f, 10f, cardPaint)
      canvas.drawRoundRect(rect, 10f, 10f, borderPaint)

      var cy = y + 18f
      canvas.drawText(charter.memberName.ifBlank { "Member" }, MARGIN + 12f, cy, namePaint)
      val roleSummary = charter.roles.joinToString(" • ") { it.effectiveTitle }.ifBlank { "No roles assigned" }
      canvas.drawText(truncateText(roleSummary, 68), MARGIN + 12f, cy + 14f, rolePaint)
      cy += 28f

      if (charter.householdMission.isNotBlank()) {
        canvas.drawText("Mission: ${truncateText(charter.householdMission, 82)}", MARGIN + 12f, cy, bodyPaint)
        cy += 14f
      }
      for (duty in shownDuties) {
        if (cy > rect.bottom - 6f) break
        canvas.drawText("• ${truncateText(duty, 86)}", MARGIN + 14f, cy, bodyPaint)
        cy += 14f
      }
      y = rect.bottom + 10f
    }
  }

  private fun drawPreBirthBody(
    canvas: Canvas,
    startY: Float,
    snapshot: RolesAndParentingSnapshot
  ) {
    var y = startY
    val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1E1B4B")
      textSize = 11.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subHeadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F766E")
      textSize = 9.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#334155")
      textSize = 8.8f
    }

    val totalEst = snapshot.preBirthBudget.sumOf { it.estimatedCents }
    val totalSaved = snapshot.preBirthBudget.sumOf { it.savedCents }
    val totalSpent = snapshot.preBirthBudget.sumOf { it.spentCents }
    val doneCount = snapshot.preBirthChecklist.count { it.completed }
    val totalChecks = snapshot.preBirthChecklist.size

    // Summary box
    val box = RectF(MARGIN, y, PAGE_W - MARGIN, y + 42f)
    canvas.drawRoundRect(box, 8f, 8f, Paint().apply { color = Color.parseColor("#EEF2FF") })
    canvas.drawText(
      "Checklist Progress: $doneCount / $totalChecks ready   |   Budget Target: ${formatMoney(totalEst)}   |   Saved: ${formatMoney(totalSaved)}   |   Spent: ${formatMoney(totalSpent)}",
      MARGIN + 10f,
      y + 18f,
      Paint(bodyPaint).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
    )
    val dueLine = snapshot.expectedDueDateLabel.takeIf { it.isNotBlank() }?.let { "Expected Arrival Target: $it" }
      ?: "Plan: ${snapshot.parentingJourneyTitle}"
    canvas.drawText(dueLine, MARGIN + 10f, y + 33f, bodyPaint)
    y += 56f

    canvas.drawText("PRE-BIRTH READINESS CHECKLIST", MARGIN, y, headingPaint)
    y += 14f
    for (phase in PreBirthPhase.entries) {
      val phaseItems = snapshot.preBirthChecklist.filter { it.phase == phase }
      if (phaseItems.isEmpty() || y > 470f) continue
      canvas.drawText(phase.displayName, MARGIN, y, subHeadPaint)
      y += 12f
      for (item in phaseItems.take(4)) {
        if (y > 470f) break
        val mark = if (item.completed) "[✓]" else "[  ]"
        val due = if (item.dueTarget.isNotBlank()) " (${item.dueTarget})" else ""
        canvas.drawText("$mark ${truncateText(item.title + due, 86)}", MARGIN + 8f, y, bodyPaint)
        y += 12.5f
      }
      y += 4f
    }

    y = maxOf(y + 10f, 490f)
    canvas.drawText("PRE-BIRTH & EARLY CHILD BUDGET", MARGIN, y, headingPaint)
    y += 14f
    for (line in snapshot.preBirthBudget.take(12)) {
      if (y > PAGE_H - 42f) break
      val status = if (line.purchased) "Purchased" else "Need ${formatMoney(line.remainingToSaveCents)}"
      canvas.drawText(
        "• ${truncateText(line.title, 44)}  —  Est ${formatMoney(line.estimatedCents)} | Saved ${formatMoney(line.savedCents)} ($status)",
        MARGIN + 4f,
        y,
        bodyPaint
      )
      y += 14f
    }
  }

  private fun drawCoreValuesBody(
    canvas: Canvas,
    startY: Float,
    snapshot: RolesAndParentingSnapshot
  ) {
    var y = startY
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#D6D3D1")
      style = Paint.Style.STROKE
      strokeWidth = 1f
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1E1B4B")
      textSize = 11.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F766E")
      textSize = 9f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#334155")
      textSize = 8.8f
    }

    for (value in snapshot.coreValues.take(7)) {
      if (y > PAGE_H - 96f) break
      val rect = RectF(MARGIN, y, PAGE_W - MARGIN, y + 84f)
      canvas.drawRoundRect(rect, 10f, 10f, cardPaint)
      canvas.drawRoundRect(rect, 10f, 10f, borderPaint)

      canvas.drawText(value.title, MARGIN + 12f, y + 18f, titlePaint)
      canvas.drawText(truncateText(value.tagline, 86), MARGIN + 12f, y + 32f, tagPaint)
      canvas.drawText("Parents Model: ${truncateText(value.howParentsModel, 82)}", MARGIN + 12f, y + 48f, bodyPaint)
      canvas.drawText("Teach Daily: ${truncateText(value.teachingPrompts, 84)}", MARGIN + 12f, y + 62f, bodyPaint)
      canvas.drawText("Fruit: ${truncateText(value.characterFruit, 88)}", MARGIN + 12f, y + 75f, bodyPaint)
      y += 94f
    }
  }

  private fun drawDisciplineBody(
    canvas: Canvas,
    startY: Float,
    snapshot: RolesAndParentingSnapshot
  ) {
    var y = startY
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CBD5E1")
      style = Paint.Style.STROKE
      strokeWidth = 1f
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1E1B4B")
      textSize = 10.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#334155")
      textSize = 8.6f
    }
    val scriptPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F766E")
      textSize = 8.6f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    for (entry in snapshot.disciplinePlaybook.take(7)) {
      if (y > PAGE_H - 96f) break
      val rect = RectF(MARGIN, y, PAGE_W - MARGIN, y + 86f)
      canvas.drawRoundRect(rect, 10f, 10f, cardPaint)
      canvas.drawRoundRect(rect, 10f, 10f, borderPaint)

      val alignedTag = if (entry.parentAligned) "Aligned ✓" else "Review Together"
      canvas.drawText(
        "[${entry.stage.shortLabel}] ${truncateText(entry.boundaryTitle, 56)}  ($alignedTag)",
        MARGIN + 10f,
        y + 17f,
        titlePaint
      )
      canvas.drawText("Calm Script: \"${truncateText(entry.calmScript, 78)}\"", MARGIN + 10f, y + 33f, scriptPaint)
      canvas.drawText("Logical Consequence: ${truncateText(entry.logicalConsequence, 78)}", MARGIN + 10f, y + 49f, bodyPaint)
      canvas.drawText("Repair & Restore: ${truncateText(entry.repairAndRestoreStep, 80)}", MARGIN + 10f, y + 65f, bodyPaint)
      if (entry.notes.isNotBlank()) {
        canvas.drawText("Note: ${truncateText(entry.notes, 86)}", MARGIN + 10f, y + 79f, bodyPaint)
      }
      y += 96f
    }
  }

  private fun drawMilestonesBody(
    canvas: Canvas,
    startY: Float,
    snapshot: RolesAndParentingSnapshot
  ) {
    var y = startY
    val stagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1E1B4B")
      textSize = 11f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#334155")
      textSize = 8.7f
    }
    val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#64748B")
      textSize = 8f
    }

    for (stage in ChildDevelopmentStage.entries) {
      val items = snapshot.trainingMilestones.filter { it.stage == stage }
      if (items.isEmpty() || y > PAGE_H - 60f) continue
      canvas.drawText("${stage.displayName} (${stage.ageRange})", MARGIN, y, stagePaint)
      y += 14f
      for (m in items.take(4)) {
        if (y > PAGE_H - 42f) break
        val mark = if (m.mastered) "[✓]" else "[  ]"
        canvas.drawText("$mark [${m.focusArea.shortLabel}] ${truncateText(m.title, 74)}", MARGIN + 6f, y, bodyPaint)
        y += 11.5f
        if (m.coachingTip.isNotBlank() && y < PAGE_H - 42f) {
          canvas.drawText("     Tip: ${truncateText(m.coachingTip, 84)}", MARGIN + 6f, y, tipPaint)
          y += 12f
        }
      }
      y += 8f
    }
  }

  private fun truncateText(text: String, maxChars: Int): String {
    val clean = text.replace("\n", " ").trim()
    return if (clean.length <= maxChars) clean else clean.take(maxChars - 1) + "…"
  }
}
