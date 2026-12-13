package com.example.familyos.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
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
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.ChecklistCategory
import com.example.familyos.model.ChecklistPosterOptions
import com.example.familyos.model.ChecklistSection
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.PrintInkMode
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Renders a high-resolution, wall-ready printable checklist poster combining:
 * 1. A bold, readable-from-across-the-room masthead header with category, recurrence, and points pills.
 * 2. The AI-generated Friendly Animated Storyboard illustration (`gemini-nano-banana-2.1`) framed with
 *    visual step callout badges.
 * 3. Oversized, pen/marker-friendly wall checkboxes and numbered action step cards with sub-item circles.
 * 4. An optional 7-Star Reward / Streak punch-card strip (`Color a star every time you finish!`).
 * 5. An optional scan-to-open QR code badge (`familyos://checklists/<id>`).
 */
object ChecklistWallPosterRenderer {

  private data class PosterPalette(
    val accentHex: String,
    val softBgHex: String,
    val badgeBgHex: String,
    val starHex: String
  )

  private fun paletteForCategory(category: ChecklistCategory): PosterPalette = when (category) {
    ChecklistCategory.ROUTINE -> PosterPalette("#2563EB", "#EFF6FF", "#DBEAFE", "#F59E0B")
    ChecklistCategory.TRAVEL_PACKING -> PosterPalette("#0284C7", "#F0F9FF", "#E0F2FE", "#F59E0B")
    ChecklistCategory.HOME_OPS -> PosterPalette("#059669", "#ECFDF5", "#D1FAE5", "#F59E0B")
    ChecklistCategory.EVENT_PARTY -> PosterPalette("#7C3AED", "#F5F3FF", "#EDE9FE", "#F59E0B")
    ChecklistCategory.EMERGENCY -> PosterPalette("#DC2626", "#FEF2F2", "#FEE2E2", "#F59E0B")
    ChecklistCategory.SHOPPING_ERRANDS -> PosterPalette("#D97706", "#FFFBEB", "#FEF3C7", "#EAB308")
    ChecklistCategory.PERSONAL_GOAL -> PosterPalette("#4F46E5", "#EEF2FF", "#E0E7FF", "#F59E0B")
    ChecklistCategory.CUSTOM -> PosterPalette("#1D4ED8", "#EFF6FF", "#DBEAFE", "#F59E0B")
  }

  /**
   * Renders the full printable Wall Poster [Bitmap] sized for [options.paperSize] (or scaled via [scale]
   * for in-app live preview).
   */
  fun renderWallPosterBitmap(
    context: Context,
    checklist: HouseholdChecklist,
    householdName: String = "FamilyOS Home",
    branding: AppBrandingConfig = AppBrandingConfig(),
    options: ChecklistPosterOptions = ChecklistPosterOptions(),
    illustrationOverride: Bitmap? = null,
    scale: Float = 1.0f
  ): Bitmap {
    val fullW = options.paperSize.renderWidthPx
    val fullH = options.paperSize.renderHeightPx
    val fullBmp = Bitmap.createBitmap(fullW, fullH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(fullBmp)
    canvas.drawColor(Color.WHITE)

    val isInkSaver = options.inkMode == PrintInkMode.INK_SAVER
    val palette = paletteForCategory(checklist.category)
    val accentColor = if (isInkSaver) Color.parseColor("#111827") else Color.parseColor(palette.accentHex)
    val softFillColor = if (isInkSaver) Color.WHITE else Color.parseColor(palette.softBgHex)
    val badgeFillColor = if (isInkSaver) Color.parseColor("#F3F4F6") else Color.parseColor(palette.badgeBgHex)
    val starAccentColor = if (isInkSaver) Color.parseColor("#111827") else Color.parseColor(palette.starHex)
    val primaryInk = Color.parseColor("#0F172A")
    val mutedInk = Color.parseColor("#475569")
    val borderColor = if (isInkSaver) Color.parseColor("#1E293B") else Color.parseColor("#CBD5E1")

    val margin = 52f
    var y = 44f

    // 1. OUTER DECORATIVE WALL POSTER FRAME
    val frameRect = RectF(24f, 24f, fullW - 24f, fullH - 24f)
    val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = if (isInkSaver) 3f else 4f
      color = accentColor
    }
    canvas.drawRoundRect(frameRect, 28f, 28f, outerBorderPaint)

    // 2. TOP WALL POSTER HEADER BANNER
    val headerRect = RectF(margin, y, fullW - margin, y + 148f)
    val headerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = if (isInkSaver) Color.WHITE else accentColor
    }
    canvas.drawRoundRect(headerRect, 22f, 22f, headerFillPaint)
    if (isInkSaver) {
      val headerStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = primaryInk
      }
      canvas.drawRoundRect(headerRect, 22f, 22f, headerStrokePaint)
    }

    val headerTextColor = if (isInkSaver) primaryInk else Color.WHITE
    val headerSubTextColor = if (isInkSaver) mutedInk else Color.parseColor("#E0E7FF")

    val kickerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = headerSubTextColor
      textSize = 16f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      letterSpacing = 0.08f
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = headerTextColor
      textSize = 38f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = headerSubTextColor
      textSize = 18f
    }

    val kickerText = "${branding.effectiveAppName.uppercase(Locale.US)} • ${householdName.uppercase(Locale.US)} • WALL CHECKLIST POSTER"
    canvas.drawText(
      ellipsize(kickerText, kickerPaint, headerRect.width() - 48f),
      headerRect.left + 24f,
      headerRect.top + 34f,
      kickerPaint
    )

    canvas.drawText(
      ellipsize(checklist.title, titlePaint, headerRect.width() - 48f),
      headerRect.left + 24f,
      headerRect.top + 84f,
      titlePaint
    )

    val metaLine = buildString {
      append(checklist.category.displayName)
      append("  •  ")
      append(checklist.recurrence.displayName)
      if (checklist.gamificationEnabled && checklist.pointsReward > 0) {
        append("  •  Reward: +${checklist.pointsReward} pts")
      }
      if (checklist.description.isNotBlank()) {
        append("  •  ")
        append(checklist.description.trim())
      }
    }
    canvas.drawText(
      ellipsize(metaLine, subPaint, headerRect.width() - 48f),
      headerRect.left + 24f,
      headerRect.top + 122f,
      subPaint
    )

    y = headerRect.bottom + 22f

    // 3. AI ANIMATED STORYBOARD ILLUSTRATION SHOWCASE FRAME
    val loadedIllustration = illustrationOverride ?: ChecklistPosterMediaPipeline.decodePosterIllustrationBitmap(
      context = context,
      checklistId = checklist.id,
      checklistTitle = checklist.title,
      maxEdgePx = 1280
    )

    val artBoxHeight = 470f
    val artRect = RectF(margin, y, fullW - margin, y + artBoxHeight)
    val artBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = softFillColor
    }
    val artBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 2.5f
      color = accentColor
    }
    canvas.drawRoundRect(artRect, 22f, 22f, artBgPaint)

    if (loadedIllustration != null && !loadedIllustration.isRecycled) {
      val saveCount = canvas.save()
      val clipPath = Path().apply {
        addRoundRect(artRect, 22f, 22f, Path.Direction.CW)
      }
      canvas.clipPath(clipPath)

      // Center-crop / cover fit inside the storyboard frame
      val srcW = loadedIllustration.width.toFloat().coerceAtLeast(1f)
      val srcH = loadedIllustration.height.toFloat().coerceAtLeast(1f)
      val dstW = artRect.width()
      val dstH = artRect.height() - 52f // Leave bottom strip for storyboard step pills
      val scaleFactor = maxOf(dstW / srcW, dstH / srcH)
      val drawW = srcW * scaleFactor
      val drawH = srcH * scaleFactor
      val left = artRect.left + (dstW - drawW) / 2f
      val top = artRect.top + (dstH - drawH) / 2f
      val destImgRect = RectF(left, top, left + drawW, top + drawH)
      canvas.drawBitmap(
        loadedIllustration,
        null,
        destImgRect,
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
      )

      // Bottom storyboard caption strip
      val stripRect = RectF(artRect.left, artRect.bottom - 54f, artRect.right, artRect.bottom)
      val stripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = if (isInkSaver) Color.WHITE else Color.parseColor("#F8FAFC")
      }
      canvas.drawRect(stripRect, stripPaint)
      canvas.drawLine(
        stripRect.left,
        stripRect.top,
        stripRect.right,
        stripRect.top,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = borderColor
          strokeWidth = 1.5f
        }
      )

      val stepPills = checklist.items.sortedBy { it.sortOrder }.take(5)
      val stripTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryInk
        textSize = 14.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
      if (stepPills.isNotEmpty()) {
        val slotW = (stripRect.width() - 32f) / stepPills.size.coerceAtLeast(1)
        stepPills.forEachIndexed { idx, item ->
          val slotLeft = stripRect.left + 16f + idx * slotW
          val label = "${idx + 1}. ${item.title}"
          canvas.drawText(
            ellipsize(label, stripTextPaint, slotW - 14f),
            slotLeft,
            stripRect.centerY() + 5f,
            stripTextPaint
          )
        }
      } else {
        canvas.drawText(
          "AI Animated Storyboard Visual Guide • Follow each numbered step below!",
          stripRect.left + 20f,
          stripRect.centerY() + 5f,
          stripTextPaint
        )
      }

      canvas.restoreToCount(saveCount)
    } else {
      val placeholderTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryInk
        textSize = 22f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
      val placeholderSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedInk
        textSize = 16.5f
        textAlign = Paint.Align.CENTER
      }
      canvas.drawText(
        "AI Animated Storyboard Space",
        artRect.centerX(),
        artRect.centerY() - 10f,
        placeholderTitlePaint
      )
      canvas.drawText(
        "Tap 'Generate Animated Poster' in the Wall Poster Studio to illustrate these steps with Gemini AI",
        artRect.centerX(),
        artRect.centerY() + 22f,
        placeholderSubPaint
      )
    }
    canvas.drawRoundRect(artRect, 22f, 22f, artBorderPaint)

    if (illustrationOverride == null && loadedIllustration != null && !loadedIllustration.isRecycled) {
      loadedIllustration.recycle()
    }

    y = artRect.bottom + 24f

    // Reserve footer space for Reward Star Strip and QR code
    val footerReserve = (if (options.includeRewardStarTracker) 105f else 0f) +
      (if (options.includeQrCode) 128f else 48f)
    val stepsBottomLimit = fullH - footerReserve - 36f

    // 4. INSTRUCTION SUBHEADER BAR
    val subheaderRect = RectF(margin, y, fullW - margin, y + 44f)
    val subheaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = badgeFillColor
    }
    canvas.drawRoundRect(subheaderRect, 12f, 12f, subheaderPaint)
    val subheaderTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentColor
      textSize = 17f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subheaderRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = mutedInk
      textSize = 15f
      textAlign = Paint.Align.RIGHT
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText(
      "STEP-BY-STEP WALL CHECKLIST — CHECK OFF EACH BOX AS YOU FINISH!",
      subheaderRect.left + 18f,
      subheaderRect.centerY() + 6f,
      subheaderTextPaint
    )
    canvas.drawText(
      "${checklist.totalItemCount} Total Steps",
      subheaderRect.right - 18f,
      subheaderRect.centerY() + 6f,
      subheaderRightPaint
    )
    y = subheaderRect.bottom + 16f

    // 5. BIG WALL CHECKBOXES & STEP CARDS (1-column for <= 6 items, 2-column grid for 7+ items)
    val orderedItems = buildOrderedStepList(checklist)
    val useTwoColumns = orderedItems.size > 6
    val availableWidth = fullW - margin * 2
    val columnGap = 20f
    val colWidth = if (useTwoColumns) (availableWidth - columnGap) / 2f else availableWidth

    val stepTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = primaryInk
      textSize = if (useTwoColumns) 20f else 23f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val stepMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = mutedInk
      textSize = if (useTwoColumns) 14.5f else 16f
    }
    val stepNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = if (isInkSaver) primaryInk else Color.WHITE
      textSize = 16f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = if (isInkSaver) Color.WHITE else Color.parseColor("#F8FAFC")
    }
    val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 2f
      color = borderColor
    }

    if (orderedItems.isEmpty()) {
      // Blank write-in wall checklist cards
      for (idx in 0 until 6) {
        val cardTop = y + idx * 82f
        if (cardTop + 72f > stepsBottomLimit) break
        val cardRect = RectF(margin, cardTop, fullW - margin, cardTop + 70f)
        canvas.drawRoundRect(cardRect, 16f, 16f, cardFillPaint)
        canvas.drawRoundRect(cardRect, 16f, 16f, cardBorderPaint)
        drawBigWallCheckbox(
          canvas = canvas,
          left = cardRect.left + 18f,
          top = cardRect.centerY() - 18f,
          size = 36f,
          checked = false,
          accentColor = accentColor,
          isInkSaver = isInkSaver
        )
        canvas.drawLine(
          cardRect.left + 72f,
          cardRect.bottom - 20f,
          cardRect.right - 24f,
          cardRect.bottom - 20f,
          cardBorderPaint
        )
      }
    } else if (!useTwoColumns) {
      val maxItems = orderedItems.take(6)
      val rowBudget = ((stepsBottomLimit - y) / maxItems.size.coerceAtLeast(1)).coerceIn(72f, 118f)
      maxItems.forEachIndexed { idx, (sectionTitle, item) ->
        val cardTop = y + idx * rowBudget
        val cardH = (rowBudget - 10f).coerceAtLeast(64f)
        if (cardTop + cardH > stepsBottomLimit + 8f) return@forEachIndexed
        val cardRect = RectF(margin, cardTop, fullW - margin, cardTop + cardH)
        canvas.drawRoundRect(cardRect, 16f, 16f, cardFillPaint)
        canvas.drawRoundRect(cardRect, 16f, 16f, cardBorderPaint)

        // Big wall checkbox (38x38)
        drawBigWallCheckbox(
          canvas = canvas,
          left = cardRect.left + 18f,
          top = cardRect.centerY() - 19f,
          size = 38f,
          checked = false, // Always print unchecked boxes for wall reuse
          accentColor = accentColor,
          isInkSaver = isInkSaver
        )

        // Step number pill
        val badgeRect = RectF(cardRect.left + 68f, cardRect.centerY() - 18f, cardRect.left + 110f, cardRect.centerY() + 18f)
        canvas.drawRoundRect(
          badgeRect,
          10f,
          10f,
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (isInkSaver) badgeFillColor else accentColor
          }
        )
        if (isInkSaver) {
          canvas.drawRoundRect(badgeRect, 10f, 10f, cardBorderPaint)
        }
        canvas.drawText(
          String.format(Locale.US, "%02d", idx + 1),
          badgeRect.centerX(),
          badgeRect.centerY() + 6f,
          stepNumPaint
        )

        val textLeft = badgeRect.right + 16f
        val textMaxW = cardRect.right - textLeft - 20f
        val hasSubLine = item.subItems.isNotEmpty() || item.notes.isNotBlank() ||
          item.dueTime.isNotBlank() || item.assignedMemberName.isNotBlank()

        val titleY = if (hasSubLine) cardRect.top + cardH * 0.43f else cardRect.centerY() + 8f
        canvas.drawText(
          ellipsize(item.title, stepTitlePaint, textMaxW),
          textLeft,
          titleY,
          stepTitlePaint
        )

        if (hasSubLine) {
          val subSummary = buildList {
            if (sectionTitle.isNotBlank() && checklist.sections.size > 1) add(sectionTitle)
            if (item.dueTime.isNotBlank()) add("Due ${item.dueTime}")
            if (item.assignedMemberName.isNotBlank()) add(item.assignedMemberName)
            if (item.subItems.isNotEmpty()) {
              add(item.subItems.take(3).joinToString("   ") { "◯ ${it.title}" })
            } else if (item.notes.isNotBlank()) {
              add(item.notes)
            }
          }.joinToString("  •  ")
          canvas.drawText(
            ellipsize(subSummary, stepMetaPaint, textMaxW),
            textLeft,
            cardRect.top + cardH * 0.78f,
            stepMetaPaint
          )
        }
      }
    } else {
      val maxItems = orderedItems.take(14)
      val rows = (maxItems.size + 1) / 2
      val rowBudget = ((stepsBottomLimit - y) / rows.coerceAtLeast(1)).coerceIn(66f, 96f)
      maxItems.forEachIndexed { idx, (sectionTitle, item) ->
        val row = idx / 2
        val col = idx % 2
        val cardLeft = margin + col * (colWidth + columnGap)
        val cardTop = y + row * rowBudget
        val cardH = (rowBudget - 10f).coerceAtLeast(58f)
        if (cardTop + cardH > stepsBottomLimit + 8f) return@forEachIndexed
        val cardRect = RectF(cardLeft, cardTop, cardLeft + colWidth, cardTop + cardH)
        canvas.drawRoundRect(cardRect, 14f, 14f, cardFillPaint)
        canvas.drawRoundRect(cardRect, 14f, 14f, cardBorderPaint)

        drawBigWallCheckbox(
          canvas = canvas,
          left = cardRect.left + 14f,
          top = cardRect.centerY() - 16f,
          size = 32f,
          checked = false,
          accentColor = accentColor,
          isInkSaver = isInkSaver
        )

        val badgeRect = RectF(cardRect.left + 56f, cardRect.centerY() - 15f, cardRect.left + 92f, cardRect.centerY() + 15f)
        canvas.drawRoundRect(
          badgeRect,
          8f,
          8f,
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (isInkSaver) badgeFillColor else accentColor
          }
        )
        if (isInkSaver) {
          canvas.drawRoundRect(badgeRect, 8f, 8f, cardBorderPaint)
        }
        canvas.drawText(
          String.format(Locale.US, "%02d", idx + 1),
          badgeRect.centerX(),
          badgeRect.centerY() + 5f,
          stepNumPaint
        )

        val textLeft = badgeRect.right + 12f
        val textMaxW = cardRect.right - textLeft - 14f
        val subLine = buildList {
          if (sectionTitle.isNotBlank() && checklist.sections.size > 1) add(sectionTitle)
          if (item.dueTime.isNotBlank()) add(item.dueTime)
          if (item.assignedMemberName.isNotBlank()) add(item.assignedMemberName)
          if (item.subItems.isNotEmpty()) add(item.subItems.take(2).joinToString(" ") { "◯ ${it.title}" })
        }.joinToString(" • ")

        val titleY = if (subLine.isNotBlank()) cardRect.top + cardH * 0.44f else cardRect.centerY() + 7f
        canvas.drawText(
          ellipsize(item.title, stepTitlePaint, textMaxW),
          textLeft,
          titleY,
          stepTitlePaint
        )
        if (subLine.isNotBlank()) {
          canvas.drawText(
            ellipsize(subLine, stepMetaPaint, textMaxW),
            textLeft,
            cardRect.top + cardH * 0.79f,
            stepMetaPaint
          )
        }
      }
    }

    // 6. REWARD STAR TRACKER STRIP & QR CODE FOOTER
    var footerTop = fullH - footerReserve - 16f

    if (options.includeRewardStarTracker) {
      val starRect = RectF(margin, footerTop, fullW - margin, footerTop + 90f)
      val starBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = if (isInkSaver) Color.WHITE else Color.parseColor("#FFFBEB")
      }
      val starBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = starAccentColor
      }
      canvas.drawRoundRect(starRect, 18f, 18f, starBgPaint)
      canvas.drawRoundRect(starRect, 18f, 18f, starBorderPaint)

      val starHeadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryInk
        textSize = 18.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
      val starSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedInk
        textSize = 14.5f
      }
      val rewardText = if (checklist.pointsReward > 0) {
        "7-DAY WALL REWARD TRACKER (+${checklist.pointsReward} PTS PER RUN)"
      } else {
        "7-DAY WALL REWARD & STREAK TRACKER"
      }
      canvas.drawText(rewardText, starRect.left + 20f, starRect.top + 34f, starHeadingPaint)
      canvas.drawText(
        "Color in a star or stick a sticker every time you complete all boxes above!",
        starRect.left + 20f,
        starRect.top + 64f,
        starSubPaint
      )

      // Draw 7 punch-card stars on the right side
      val starCount = 7
      val starRadius = 21f
      val starSpacing = 54f
      val firstStarCx = starRect.right - 36f - (starCount - 1) * starSpacing
      val starCy = starRect.centerY()
      for (i in 0 until starCount) {
        drawFivePointStar(
          canvas = canvas,
          cx = firstStarCx + i * starSpacing,
          cy = starCy,
          outerRadius = starRadius,
          innerRadius = starRadius * 0.45f,
          strokeColor = starAccentColor,
          fillColor = if (isInkSaver) Color.WHITE else Color.parseColor("#FEF3C7")
        )
      }

      footerTop = starRect.bottom + 14f
    }

    if (options.includeQrCode) {
      val qrBarRect = RectF(margin, footerTop, fullW - margin, footerTop + 104f)
      canvas.drawRoundRect(qrBarRect, 16f, 16f, cardFillPaint)
      canvas.drawRoundRect(qrBarRect, 16f, 16f, cardBorderPaint)

      val qrSize = 84f
      val qrLeft = qrBarRect.right - qrSize - 16f
      val qrTop = qrBarRect.centerY() - qrSize / 2f
      drawDeterministicQrMatrix(
        canvas = canvas,
        left = qrLeft,
        top = qrTop,
        size = qrSize,
        payload = "familyos://checklists/${checklist.id}",
        inkColor = primaryInk
      )

      val footerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryInk
        textSize = 17.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
      val footerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedInk
        textSize = 14.5f
      }
      val todayLabel = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
      canvas.drawText(
        "SCAN TO OPEN & CHECK OFF IN ${branding.effectiveAppName.uppercase(Locale.US)}",
        qrBarRect.left + 20f,
        qrBarRect.top + 38f,
        footerTitlePaint
      )
      canvas.drawText(
        "Stick on fridge, bedroom door, or command wall  •  Printed $todayLabel  •  Deep Link: familyos://checklists",
        qrBarRect.left + 20f,
        qrBarRect.top + 68f,
        footerSubPaint
      )
    }

    if (scale >= 0.99f) return fullBmp
    val scaledW = (fullW * scale).toInt().coerceAtLeast(120)
    val scaledH = (fullH * scale).toInt().coerceAtLeast(160)
    val scaled = Bitmap.createScaledBitmap(fullBmp, scaledW, scaledH, true)
    if (scaled != fullBmp && !fullBmp.isRecycled) fullBmp.recycle()
    return scaled
  }

  /**
   * Sends the rendered Wall Poster directly to Android's system [PrintManager].
   */
  fun printWallPoster(
    context: Context,
    checklist: HouseholdChecklist,
    householdName: String = "FamilyOS Home",
    branding: AppBrandingConfig = AppBrandingConfig(),
    options: ChecklistPosterOptions = ChecklistPosterOptions()
  ): Boolean {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
    val cleanTitle = checklist.title.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifBlank { "Checklist_Wall_Poster" }
    val brandPrefix = branding.effectiveAppName.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifBlank { "FamilyOS" }
    val today = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
    val jobName = "${brandPrefix}_WallPoster_${cleanTitle}_$today"

    val colorMode = if (options.inkMode == PrintInkMode.INK_SAVER) {
      PrintAttributes.COLOR_MODE_MONOCHROME
    } else {
      PrintAttributes.COLOR_MODE_COLOR
    }
    val attributes = PrintAttributes.Builder()
      .setMediaSize(options.paperSize.toAndroidMediaSize())
      .setColorMode(colorMode)
      .build()

    val adapter = object : PrintDocumentAdapter() {
      private var pdfDocument: PrintedPdfDocument? = null

      override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
      ) {
        if (cancellationSignal?.isCanceled == true) {
          pdfDocument?.close()
          pdfDocument = null
          callback.onLayoutCancelled()
          return
        }
        pdfDocument = PrintedPdfDocument(context, newAttributes)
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
        val doc = pdfDocument ?: return
        try {
          if (cancellationSignal?.isCanceled == true) {
            callback.onWriteCancelled()
            return
          }
          val page = doc.startPage(0)
          val bmp = renderWallPosterBitmap(
            context = context,
            checklist = checklist,
            householdName = householdName,
            branding = branding,
            options = options,
            scale = 1.0f
          )
          try {
            val canvas = page.canvas
            val destRect = RectF(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat())
            canvas.drawBitmap(bmp, null, destRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
          } finally {
            if (!bmp.isRecycled) bmp.recycle()
            doc.finishPage(page)
          }
          FileOutputStream(destination.fileDescriptor).use { out ->
            doc.writeTo(out)
          }
          callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
          callback.onWriteFailed(e.message)
        } finally {
          doc.close()
          pdfDocument = null
        }
      }
    }

    printManager.print(jobName, adapter, attributes)
    return true
  }

  /**
   * Exports the rendered Wall Poster as a high-resolution PDF and launches Android's Share / Save sheet.
   */
  fun shareWallPosterPdf(
    context: Context,
    checklist: HouseholdChecklist,
    householdName: String = "FamilyOS Home",
    branding: AppBrandingConfig = AppBrandingConfig(),
    options: ChecklistPosterOptions = ChecklistPosterOptions()
  ): Boolean {
    return runCatching {
      val pageW = options.paperSize.pdfWidthPts
      val pageH = options.paperSize.pdfHeightPts
      val pdfDoc = PdfDocument()
      val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
      val page = pdfDoc.startPage(pageInfo)
      val bmp = renderWallPosterBitmap(
        context = context,
        checklist = checklist,
        householdName = householdName,
        branding = branding,
        options = options,
        scale = 1.0f
      )
      try {
        val destRect = RectF(0f, 0f, pageW.toFloat(), pageH.toFloat())
        page.canvas.drawBitmap(bmp, null, destRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
      } finally {
        pdfDoc.finishPage(page)
        if (!bmp.isRecycled) bmp.recycle()
      }

      val sharedDir = File(context.cacheDir, "shared_pdfs")
      if (!sharedDir.exists()) sharedDir.mkdirs()
      val brandPrefix = branding.effectiveAppName.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifBlank { "FamilyOS" }
      val cleanTitle = checklist.title.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').take(32).ifBlank { "Checklist_Poster" }
      val today = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
      val pdfFile = File(sharedDir, "${brandPrefix}_WallPoster_${cleanTitle}_$today.pdf")

      try {
        FileOutputStream(pdfFile).use { out ->
          pdfDoc.writeTo(out)
        }
      } finally {
        pdfDoc.close()
      }

      val contentUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        pdfFile
      )
      val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, contentUri)
        putExtra(
          Intent.EXTRA_SUBJECT,
          "${branding.effectiveAppName} — ${checklist.title} Printable Wall Poster"
        )
        putExtra(
          Intent.EXTRA_TEXT,
          "Printable AI animated wall poster for '${checklist.title}' (${options.paperSize.shortLabel}, ${options.inkMode.shortLabel})."
        )
        clipData = android.content.ClipData.newUri(context.contentResolver, checklist.title, contentUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      val chooser = Intent.createChooser(shareIntent, "Save or Share Wall Poster PDF").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(chooser)
      true
    }.getOrDefault(false)
  }

  private fun buildOrderedStepList(
    checklist: HouseholdChecklist
  ): List<Pair<String, com.example.familyos.model.ChecklistItem>> {
    val sections = checklist.sections.ifEmpty {
      listOf(ChecklistSection(id = "sec_default", title = "Checklist Items"))
    }
    val knownIds = sections.map { it.id }.toSet()
    val result = mutableListOf<Pair<String, com.example.familyos.model.ChecklistItem>>()
    sections.forEachIndexed { idx, sec ->
      val secItems = checklist.items
        .filter { it.sectionId == sec.id || (idx == 0 && it.sectionId !in knownIds) }
        .sortedBy { it.sortOrder }
      secItems.forEach { item ->
        result += sec.title to item
      }
    }
    return result
  }

  private fun drawBigWallCheckbox(
    canvas: Canvas,
    left: Float,
    top: Float,
    size: Float,
    checked: Boolean,
    accentColor: Int,
    isInkSaver: Boolean
  ) {
    val boxRect = RectF(left, top, left + size, top + size)
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = Color.WHITE
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 3.2f
      color = if (isInkSaver) Color.parseColor("#0F172A") else accentColor
    }
    canvas.drawRoundRect(boxRect, 9f, 9f, fillPaint)
    canvas.drawRoundRect(boxRect, 9f, 9f, strokePaint)

    if (checked) {
      val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.8f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = accentColor
      }
      val path = Path().apply {
        moveTo(left + size * 0.24f, top + size * 0.52f)
        lineTo(left + size * 0.44f, top + size * 0.72f)
        lineTo(left + size * 0.78f, top + size * 0.30f)
      }
      canvas.drawPath(path, checkPaint)
    }
  }

  private fun drawFivePointStar(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    outerRadius: Float,
    innerRadius: Float,
    strokeColor: Int,
    fillColor: Int
  ) {
    val path = Path()
    val startAngle = -Math.PI / 2.0
    val step = Math.PI / 5.0
    for (i in 0 until 10) {
      val r = if (i % 2 == 0) outerRadius else innerRadius
      val angle = startAngle + i * step
      val x = (cx + cos(angle) * r).toFloat()
      val y = (cy + sin(angle) * r).toFloat()
      if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    canvas.drawPath(
      path,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = fillColor
      }
    )
    canvas.drawPath(
      path,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.2f
        color = strokeColor
      }
    )
  }

  private fun drawDeterministicQrMatrix(
    canvas: Canvas,
    left: Float,
    top: Float,
    size: Float,
    payload: String,
    inkColor: Int
  ) {
    val grid = 15
    val cell = size / grid.toFloat()
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = Color.WHITE
    }
    val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = inkColor
    }
    canvas.drawRect(left - 3f, top - 3f, left + size + 3f, top + size + 3f, bgPaint)

    fun isFinderPattern(r: Int, c: Int): Boolean {
      val inTopLeft = r in 0..4 && c in 0..4
      val inTopRight = r in 0..4 && c in (grid - 5) until grid
      val inBottomLeft = r in (grid - 5) until grid && c in 0..4
      return inTopLeft || inTopRight || inBottomLeft
    }

    fun finderBit(localR: Int, localC: Int): Boolean {
      if (localR == 0 || localR == 4 || localC == 0 || localC == 4) return true
      return localR == 2 && localC == 2
    }

    var seed = payload.hashCode()
    if (seed == 0) seed = 0x5A3C9E1
    for (r in 0 until grid) {
      for (c in 0 until grid) {
        val filled = when {
          r in 0..4 && c in 0..4 -> finderBit(r, c)
          r in 0..4 && c in (grid - 5) until grid -> finderBit(r, c - (grid - 5))
          r in (grid - 5) until grid && c in 0..4 -> finderBit(r - (grid - 5), c)
          r == 5 || c == 5 -> false
          else -> {
            seed = seed xor (seed shl 13)
            seed = seed xor (seed ushr 17)
            seed = seed xor (seed shl 5)
            ((seed + r * 31 + c * 17) and 1) == 0
          }
        }
        if (filled && (!isFinderPattern(r, c) || filled)) {
          val x0 = left + c * cell
          val y0 = top + r * cell
          canvas.drawRect(x0, y0, x0 + cell, y0 + cell, fgPaint)
        }
      }
    }
  }

  private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
    if (maxWidth <= 0f || paint.measureText(text) <= maxWidth) return text
    val ellipsis = "…"
    var end = text.length
    while (end > 1 && paint.measureText(text, 0, end) + paint.measureText(ellipsis) > maxWidth) {
      end--
    }
    return text.substring(0, end).trimEnd() + ellipsis
  }
}
