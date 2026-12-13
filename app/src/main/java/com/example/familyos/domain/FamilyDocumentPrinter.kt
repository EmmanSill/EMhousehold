package com.example.familyos.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.BodyCareLog
import com.example.familyos.model.BodyCarePeriod
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.MealType
import com.example.familyos.model.MemberChoreStats
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.Recipe
import com.example.familyos.model.StorageLocation
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Portrait A4 PDF & Print Engine for:
 * 1. Weekly Meal Schedule (Portrait A4 7-Day x 4-Meal Slot Table)
 * 2. Monthly Meal Schedule (Portrait A4 30-Day Calendar Grid & Meal Schedule Table)
 * 3. Food Inventory Table View (Portrait A4 Structured Inventory Data Table)
 */
object FamilyDocumentPrinter {

  const val A4_WIDTH_MM = 210.0f
  const val A4_HEIGHT_MM = 297.0f
  const val RECIPE_CARD_SIZE_MM = 47.6f

  fun mmToPoints(mm: Float): Float = (mm / 25.4f) * 72.0f

  private fun resolveBranding(context: Context?): AppBrandingConfig =
    context?.let { AppBrandingController.getCachedBranding(it) } ?: AppBrandingConfig()

  private fun brandFilePrefix(branding: AppBrandingConfig): String =
    branding.effectiveAppName
      .replace(Regex("[^A-Za-z0-9]+"), "_")
      .trim('_')
      .ifBlank { "FamilyOS" }

  /**
   * Draws the household's uploaded circular logo inside a PDF header banner when configured,
   * returning the horizontal x-offset to shift banner title/subtitle text cleanly to the right.
   */
  private fun drawBannerBrandLogoIfPresent(
    canvas: Canvas,
    branding: AppBrandingConfig,
    cx: Float,
    cy: Float,
    radius: Float = 38f,
    context: Context? = null
  ): Float {
    if (!branding.hasCustomPhoto) return 0f
    val logoBmp = AppBrandingController.loadBestLogoBitmap(context, branding, preferHighRes = false) ?: return 0f
    return try {
      AppBrandingController.drawBrandHeaderEmblem(canvas, logoBmp, cx, cy, radius)
      radius * 2f + 18f
    } finally {
      if (!logoBmp.isRecycled) logoBmp.recycle()
    }
  }

  /**
   * Builds 7 consecutive date strings ("yyyy-MM-dd" to "EEE, MMM d") starting from the week of [anchorDate].
   */
  fun buildWeekDates(anchorDate: String): List<Pair<String, String>> {
    val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val displayFormat = SimpleDateFormat("EEE, MMM d", Locale.US)
    val cal = Calendar.getInstance()
    try {
      isoFormat.parse(anchorDate)?.let { cal.time = it }
    } catch (_: Exception) {
      cal.time = Date()
    }
    val list = mutableListOf<Pair<String, String>>()
    for (i in 0 until 7) {
      val d = cal.time
      list.add(isoFormat.format(d) to displayFormat.format(d))
      cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return list
  }

  /**
   * Builds 30 consecutive date strings ("yyyy-MM-dd" to "MMM d (EEE)") for a Monthly Schedule starting from the 1st of the month (or anchor date).
   */
  fun buildMonthDates(anchorDate: String): List<Pair<String, String>> {
    val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val displayFormat = SimpleDateFormat("MMM d (EEE)", Locale.US)
    val cal = Calendar.getInstance()
    try {
      isoFormat.parse(anchorDate)?.let { cal.time = it }
    } catch (_: Exception) {
      cal.time = Date()
    }
    // Start 2 days before anchor so all seeded & upcoming monthly meals are visible
    cal.add(Calendar.DAY_OF_YEAR, -2)
    val list = mutableListOf<Pair<String, String>>()
    for (i in 0 until 28) {
      val d = cal.time
      list.add(isoFormat.format(d) to displayFormat.format(d))
      cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return list
  }

  /**
   * Prints the Weekly Meal Schedule on Portrait A4 via Android's PrintManager.
   */
  private fun launchSinglePageBitmapPrintJob(
    context: Context,
    jobName: String,
    renderBitmap: () -> Bitmap
  ) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val attributes = PrintAttributes.Builder()
      .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asPortrait())
      .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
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
          val bmp = renderBitmap()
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
  }

  /**
   * Prints the Weekly Meal Schedule on Portrait A4 via Android's PrintManager.
   */
  fun printWeeklyMealSchedulePdf(
    context: Context,
    anchorDate: String,
    plannedMeals: List<PlannedMeal>,
    recipes: List<Recipe>,
    familyMembers: List<FamilyMember>
  ) {
    val brandPrefix = brandFilePrefix(resolveBranding(context))
    val jobName = "${brandPrefix}_Weekly_Meal_Schedule_$anchorDate"
    launchSinglePageBitmapPrintJob(context, jobName) {
      renderWeeklyScheduleBitmap(
        anchorDate = anchorDate,
        plannedMeals = plannedMeals,
        recipes = recipes,
        familyMembers = familyMembers,
        width = 1240,
        height = 1754,
        context = context
      )
    }
  }

  /**
   * Prints the Monthly Meal Schedule on Portrait A4 via Android's PrintManager.
   */
  fun printMonthlyMealSchedulePdf(
    context: Context,
    anchorDate: String,
    plannedMeals: List<PlannedMeal>,
    recipes: List<Recipe>,
    familyMembers: List<FamilyMember>
  ) {
    val brandPrefix = brandFilePrefix(resolveBranding(context))
    val jobName = "${brandPrefix}_Monthly_Meal_Schedule_${anchorDate.take(7)}"
    launchSinglePageBitmapPrintJob(context, jobName) {
      renderMonthlyScheduleBitmap(
        anchorDate = anchorDate,
        plannedMeals = plannedMeals,
        recipes = recipes,
        familyMembers = familyMembers,
        width = 1240,
        height = 1754,
        context = context
      )
    }
  }

  /**
   * Prints the Kitchen Food Inventory Database in a structured Portrait A4 PDF:
   * - groupedByLocation = false: Visual Database Table with Item & Location Photo Thumbnails and Shelf/Bin Spots
   * - groupedByLocation = true: Grouped by Storage Location (Refrigerator, Pantry, Freezer, Spice Rack) with stock levels & expiry dates
   */
  fun printInventoryTablePdf(
    context: Context,
    inventory: List<InventoryItem>,
    selectedLocation: StorageLocation? = null,
    groupedByLocation: Boolean = false
  ) {
    val brandPrefix = brandFilePrefix(resolveBranding(context))
    val locSuffix = selectedLocation?.displayName?.replace(" ", "_") ?: "All_Locations"
    val modeLabel = if (groupedByLocation) "Grouped_By_Location" else "Visual_Database_Table"
    val jobName = "${brandPrefix}_Inventory_${modeLabel}_$locSuffix"
    val filtered = inventory.filter { selectedLocation == null || it.location == selectedLocation }
    launchSinglePageBitmapPrintJob(context, jobName) {
      if (groupedByLocation) {
        renderInventoryGroupedByLocationBitmap(
          inventory = filtered,
          width = 1240,
          height = 1754,
          context = context
        )
      } else {
        renderInventoryTableBitmap(
          inventory = filtered,
          locationFilterName = selectedLocation?.displayName ?: "All Kitchen Storage Locations",
          width = 1240,
          height = 1754,
          context = context
        )
      }
    }
  }

  /**
   * Renders a Portrait A4 (1240 x 1754 px @ 150 DPI) Weekly Meal Schedule Table Bitmap.
   */
  fun renderWeeklyScheduleBitmap(
    anchorDate: String,
    plannedMeals: List<PlannedMeal>,
    recipes: List<Recipe>,
    familyMembers: List<FamilyMember>,
    width: Int = 1240,
    height: Int = 1754,
    context: Context? = null
  ): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val branding = resolveBranding(context)
    val recipesMap = recipes.associateBy { it.id }
    val membersMap = familyMembers.associateBy { it.id }
    val weekDates = buildWeekDates(anchorDate)

    // Header Banner
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1F4649")
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(48f, 40f, width - 48f, 165f), 16f, 16f, headerPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 38f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#D5E1E2")
      textSize = 22f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val logoShift = drawBannerBrandLogoIfPresent(canvas, branding, cx = 114f, cy = 102f, radius = 40f, context = context)
    val headerTextX = 80f + logoShift
    val firstDay = weekDates.firstOrNull()?.second ?: anchorDate
    val lastDay = weekDates.lastOrNull()?.second ?: ""
    canvas.drawText("${branding.effectiveAppName.uppercase(Locale.US)} — WEEKLY MEAL SCHEDULE", headerTextX, 96f, titlePaint)
    canvas.drawText("Portrait A4 (210 × 297 mm) • Week of $firstDay – $lastDay", headerTextX, 136f, subPaint)

    // Table Grid Setup: Columns = [Day / Date (210px), Breakfast (230px), Lunch (230px), Dinner (250px), Snack & Cook (224px)]
    val tableLeft = 48f
    val tableRight = width - 48f
    val tableTop = 195f
    val colWidths = floatArrayOf(200f, 235f, 235f, 255f, 219f)
    val colHeaders = arrayOf("Day / Date", "Breakfast", "Lunch", "Dinner", "Snack & Cook")

    val thBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      style = Paint.Style.FILL
    }
    val thTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 22f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CBD5E1")
      style = Paint.Style.STROKE
      strokeWidth = 2f
    }

    // Draw Table Header Row
    val headerRowH = 64f
    canvas.drawRect(RectF(tableLeft, tableTop, tableRight, tableTop + headerRowH), thBgPaint)
    var curX = tableLeft
    for (i in colHeaders.indices) {
      canvas.drawText(colHeaders[i], curX + 14f, tableTop + 40f, thTextPaint)
      curX += colWidths[i]
      if (i < colHeaders.lastIndex) {
        canvas.drawLine(curX, tableTop, curX, tableTop + headerRowH, borderPaint)
      }
    }

    // Draw 7 Day Rows
    val rowH = 195f
    val cellTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 20f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val cellSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#475569")
      textSize = 17f
    }
    val altRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#F8FAFC")
      style = Paint.Style.FILL
    }

    var totalWeeklyMeals = 0
    var totalWeeklyCostCents = 0

    weekDates.forEachIndexed { rowIdx, (isoDate, displayDate) ->
      val rTop = tableTop + headerRowH + rowIdx * rowH
      val rBot = rTop + rowH

      if (rowIdx % 2 == 1) {
        canvas.drawRect(RectF(tableLeft, rTop, tableRight, rBot), altRowPaint)
      }
      canvas.drawRect(RectF(tableLeft, rTop, tableRight, rBot), borderPaint)

      val dayMeals = plannedMeals.filter { it.dateString == isoDate }
      totalWeeklyMeals += dayMeals.size
      dayMeals.forEach { m ->
        val rec = m.recipeId?.let { recipesMap[it] }
        totalWeeklyCostCents += rec?.estimatedCostCents ?: 800
      }

      var cx = tableLeft
      // Column 0: Day & Date
      canvas.drawText(displayDate, cx + 14f, rTop + 46f, cellTitlePaint)
      canvas.drawText(isoDate, cx + 14f, rTop + 76f, cellSubPaint)
      canvas.drawText("${dayMeals.size} meals planned", cx + 14f, rTop + 110f, cellSubPaint)
      cx += colWidths[0]
      canvas.drawLine(cx, rTop, cx, rBot, borderPaint)

      // Columns 1..3: Breakfast, Lunch, Dinner (Color-coded by custom MealBoardCardStyle)
      val mainTypes = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)
      mainTypes.forEachIndexed { mIdx, mType ->
        val slotMeals = dayMeals.filter { it.mealType == mType }
        if (slotMeals.isEmpty()) {
          canvas.drawText("— Open slot —", cx + 14f, rTop + 50f, cellSubPaint)
        } else {
          var lineY = rTop + 16f
          slotMeals.take(2).forEach { meal ->
            val rec = meal.recipeId?.let { recipesMap[it] }
            val mealCardStyle = if (meal.cardStyleOverride.isNotBlank()) {
              com.example.familyos.model.MealBoardCardStyle.deserialize(meal.cardStyleOverride)
            } else {
              rec?.cardStyle ?: com.example.familyos.model.MealBoardCardStyle()
            }
            val resolved = mealCardStyle.resolveColors(
              category = rec?.category ?: com.example.familyos.model.RecipeCategory.DINNER,
              mealType = mType
            )
            val cardBgInt = try {
              Color.parseColor(resolved.primaryBgHex)
            } catch (_: Exception) {
              Color.parseColor("#2B5B5E")
            }
            val cardBorderInt = try {
              Color.parseColor(resolved.borderHex)
            } catch (_: Exception) {
              Color.parseColor("#8BB2B5")
            }

            val badgeRect = RectF(cx + 8f, lineY, cx + colWidths[mIdx + 1] - 8f, lineY + 68f)
            val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
              color = cardBgInt
              style = Paint.Style.FILL
            }
            val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
              color = cardBorderInt
              style = Paint.Style.STROKE
              strokeWidth = 2.5f
            }
            canvas.drawRoundRect(badgeRect, 10f, 10f, cardFillPaint)
            canvas.drawRoundRect(badgeRect, 10f, 10f, cardStrokePaint)

            val whiteTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
              color = Color.WHITE
              textSize = 18f
              typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val whiteSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
              color = Color.parseColor("#E2E8F0")
              textSize = 15f
            }

            val title = meal.customTitle.ifBlank { rec?.title ?: "Planned Meal" }
            val cookName = meal.assignedMemberId?.let { membersMap[it]?.name } ?: "Family"
            val shortTitle = if (title.length > 20) title.take(18) + "…" else title
            canvas.drawText(shortTitle, cx + 16f, lineY + 28f, whiteTitlePaint)
            canvas.drawText(
              "${meal.servingTime} • ${meal.servings} srv • $cookName",
              cx + 16f,
              lineY + 52f,
              whiteSubPaint
            )
            lineY += 76f
          }
        }
        cx += colWidths[mIdx + 1]
        canvas.drawLine(cx, rTop, cx, rBot, borderPaint)
      }

      // Column 4: Snack & Cook Summary
      val firstSnack = dayMeals.firstOrNull { it.mealType == MealType.SNACK }
      if (firstSnack != null) {
        val snackTitle = firstSnack.customTitle.ifBlank { "Snack" }.take(18)
        canvas.drawText("Snack: $snackTitle", cx + 12f, rTop + 46f, cellTitlePaint)
      } else {
        canvas.drawText("Snack: Fresh Fruit", cx + 12f, rTop + 46f, cellSubPaint)
      }
      val cooks = dayMeals.mapNotNull { it.assignedMemberId?.let { id -> membersMap[id]?.name } }.distinct()
      canvas.drawText(
        "Cooks: ${if (cooks.isEmpty()) "Shared" else cooks.joinToString(", ")}",
        cx + 12f,
        rTop + 82f,
        cellSubPaint
      )
    }

    // Footer Summary Bar
    val footerTop = tableTop + headerRowH + 7 * rowH + 24f
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#ECFDF5")
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(tableLeft, footerTop, tableRight, footerTop + 74f), 12f, 12f, footerPaint)
    canvas.drawText(
      "Weekly Summary: $totalWeeklyMeals Scheduled Meals • Est. Weekly Grocery Cost: ${UnitConverter.formatPrice(totalWeeklyCostCents)} • Printed via ${branding.effectiveAppName}",
      tableLeft + 24f,
      footerTop + 45f,
      cellTitlePaint
    )

    return bmp
  }

  /**
   * Renders a Portrait A4 (1240 x 1754 px) Monthly Meal Schedule Calendar Grid & Table Bitmap.
   */
  fun renderMonthlyScheduleBitmap(
    anchorDate: String,
    plannedMeals: List<PlannedMeal>,
    recipes: List<Recipe>,
    familyMembers: List<FamilyMember>,
    width: Int = 1240,
    height: Int = 1754,
    context: Context? = null
  ): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val branding = resolveBranding(context)
    val recipesMap = recipes.associateBy { it.id }
    val membersMap = familyMembers.associateBy { it.id }
    val monthDates = buildMonthDates(anchorDate)

    // Header Banner
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1E293B")
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(48f, 40f, width - 48f, 160f), 16f, 16f, headerPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 34f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#94A3B8")
      textSize = 21f
    }
    val logoShift = drawBannerBrandLogoIfPresent(canvas, branding, cx = 112f, cy = 100f, radius = 38f, context = context)
    val headerTextX = 80f + logoShift
    canvas.drawText("${branding.effectiveAppName.uppercase(Locale.US)} — MONTHLY MEAL SCHEDULE (4-WEEK CALENDAR)", headerTextX, 94f, titlePaint)
    canvas.drawText("Portrait A4 (210 × 297 mm) • 28-Day Color-Coded Household Meal Calendar", headerTextX, 132f, subPaint)

    // 4-Week x 7-Column Calendar Grid (28 Days)
    val gridLeft = 48f
    val gridTop = 185f
    val gridWidth = width - 96f
    val colW = gridWidth / 7f
    val rowH = 175f

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CBD5E1")
      style = Paint.Style.STROKE
      strokeWidth = 2f
    }
    val dayHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1F4649")
      style = Paint.Style.FILL
    }
    val dayTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 16f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val mealTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 14f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val mealMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#475569")
      textSize = 14f
    }

    for (idx in monthDates.indices) {
      val r = idx / 7
      val c = idx % 7
      val (isoDate, displayDate) = monthDates[idx]
      val cellLeft = gridLeft + c * colW
      val cellTop = gridTop + r * rowH
      val cellRect = RectF(cellLeft, cellTop, cellLeft + colW, cellTop + rowH)

      canvas.drawRect(cellRect, borderPaint)
      canvas.drawRect(RectF(cellLeft, cellTop, cellLeft + colW, cellTop + 32f), dayHeaderPaint)
      canvas.drawText(displayDate, cellLeft + 8f, cellTop + 22f, dayTitlePaint)

      val mealsForDay = plannedMeals.filter { it.dateString == isoDate }
      if (mealsForDay.isEmpty()) {
        val fallback = recipes.getOrNull(idx % recipes.size.coerceAtLeast(1))
        if (fallback != null) {
          canvas.drawText("D: ${fallback.title.take(14)}…", cellLeft + 8f, cellTop + 62f, mealMetaPaint)
          canvas.drawText("${fallback.prepTimeMinutes + fallback.cookTimeMinutes}m • ${fallback.servings} srv", cellLeft + 8f, cellTop + 84f, mealMetaPaint)
        }
      } else {
        var ly = cellTop + 38f
        mealsForDay.take(3).forEach { m ->
          val rec = m.recipeId?.let { recipesMap[it] }
          val mealCardStyle = if (m.cardStyleOverride.isNotBlank()) {
            com.example.familyos.model.MealBoardCardStyle.deserialize(m.cardStyleOverride)
          } else {
            rec?.cardStyle ?: com.example.familyos.model.MealBoardCardStyle()
          }
          val resolved = mealCardStyle.resolveColors(
            category = rec?.category ?: com.example.familyos.model.RecipeCategory.DINNER,
            mealType = m.mealType
          )
          val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = try { Color.parseColor(resolved.primaryBgHex) } catch (_: Exception) { Color.parseColor("#2B5B5E") }
            style = Paint.Style.FILL
          }
          val pillRect = RectF(cellLeft + 4f, ly, cellLeft + colW - 4f, ly + 38f)
          canvas.drawRoundRect(pillRect, 6f, 6f, pillPaint)

          val prefix = m.mealType.displayName.firstOrNull() ?: 'M'
          val title = m.customTitle.ifBlank { rec?.title ?: "Meal" }
          val shortT = if (title.length > 14) title.take(13) + "…" else title
          canvas.drawText("$prefix: $shortT", cellLeft + 8f, ly + 17f, mealTextPaint)
          val cook = m.assignedMemberId?.let { membersMap[it]?.name } ?: "Family"
          val subPillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 11f
          }
          canvas.drawText("${m.servingTime} ($cook)", cellLeft + 8f, ly + 32f, subPillPaint)
          ly += 42f
        }
      }
    }

    // Bottom Detailed Scheduled Meals Log Table
    val logTop = gridTop + 4 * rowH + 35f
    val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 24f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText("Scheduled Household Meals Register (Detailed Table):", gridLeft, logTop, secPaint)

    val tTop = logTop + 18f
    val tHeaderH = 44f
    canvas.drawRect(RectF(gridLeft, tTop, gridLeft + gridWidth, tTop + tHeaderH), dayHeaderPaint)
    val cols = floatArrayOf(180f, 160f, 380f, 140f, 140f, 144f)
    val headers = arrayOf("Date", "Meal Slot", "Recipe / Meal Name", "Time", "Servings", "Cook")
    var hx = gridLeft
    headers.forEachIndexed { i, h ->
      canvas.drawText(h, hx + 10f, tTop + 28f, dayTitlePaint)
      hx += cols[i]
    }

    val sortedMeals = plannedMeals.sortedWith(compareBy({ it.dateString }, { it.mealType.ordinal })).take(14)
    val tRowH = 42f
    sortedMeals.forEachIndexed { idx, meal ->
      val ry = tTop + tHeaderH + idx * tRowH
      canvas.drawRect(RectF(gridLeft, ry, gridLeft + gridWidth, ry + tRowH), borderPaint)
      val rec = meal.recipeId?.let { recipesMap[it] }
      val title = meal.customTitle.ifBlank { rec?.title ?: "Planned Meal" }
      val cook = meal.assignedMemberId?.let { membersMap[it]?.name } ?: "Family"
      val values = arrayOf(
        meal.dateString,
        meal.mealType.displayName,
        title.take(34),
        meal.servingTime,
        "${meal.servings} srv",
        cook
      )
      var vx = gridLeft
      values.forEachIndexed { cIdx, v ->
        canvas.drawText(v, vx + 10f, ry + 27f, if (cIdx == 2) mealTextPaint else mealMetaPaint)
        vx += cols[cIdx]
      }
    }

    return bmp
  }

  /**
   * Renders a Portrait A4 (1240 x 1754 px) Visual Kitchen Food Inventory Database Table View Bitmap
   * with embedded Item Photos, Location Photos, Zone + Shelf/Bin Spots, Stock Levels, and Expiry Dates.
   */
  fun renderInventoryTableBitmap(
    inventory: List<InventoryItem>,
    locationFilterName: String = "All Kitchen Storage Locations",
    width: Int = 1240,
    height: Int = 1754,
    context: Context? = null
  ): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // Header Banner
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1F4649")
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(48f, 36f, width - 48f, 156f), 16f, 16f, headerPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 34f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#D5E1E2")
      textSize = 20f
    }
    val branding = resolveBranding(context)
    val logoShift = drawBannerBrandLogoIfPresent(canvas, branding, cx = 108f, cy = 96f, radius = 38f, context = context)
    val headerTextX = 76f + logoShift
    canvas.drawText("${branding.effectiveAppName.uppercase(Locale.US)} — VISUAL FOOD INVENTORY DATABASE (TABLE VIEW)", headerTextX, 88f, titlePaint)
    canvas.drawText(
      "Portrait A4 (210 × 297 mm) • Item & Location Photos • Filter: $locationFilterName • Items: ${inventory.size} • $todayStr",
      headerTextX,
      128f,
      subPaint
    )

    // Summary Cards Row
    val totalValueCents = inventory.sumOf { it.priceCents }
    val expiringCount = inventory.count { it.expirationDate.isNotBlank() && it.expirationDate <= todayStr }
    val lowStockCount = inventory.count { it.quantity <= it.minStockLevel }

    val statBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#F1F5F9")
      style = Paint.Style.FILL
    }
    val statTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 21f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawRoundRect(RectF(48f, 172f, width - 48f, 228f), 10f, 10f, statBoxPaint)
    canvas.drawText(
      "Database Records: ${inventory.size}   |   Est. Value: ${UnitConverter.formatPrice(totalValueCents)}   |   Expiring Soon: $expiringCount   |   Low Stock: $lowStockCount",
      72f,
      208f,
      statTextPaint
    )

    // Table Columns: [#, Item + Photo, Category, Location Photo + Zone & Shelf/Bin Spot, Qty / Min, Expiration, Value, Status]
    val tableLeft = 48f
    val tableRight = width - 48f
    val tableTop = 246f
    val colWidths = floatArrayOf(46f, 275f, 135f, 255f, 130f, 125f, 88f, 90f)
    val colHeaders = arrayOf("#", "Item Photo & Name", "Category", "Location Photo & Spot", "Qty / Min", "Expires", "Value", "Status")

    val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      style = Paint.Style.FILL
    }
    val thTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 17f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CBD5E1")
      style = Paint.Style.STROKE
      strokeWidth = 1.8f
    }

    val headerH = 50f
    canvas.drawRect(RectF(tableLeft, tableTop, tableRight, tableTop + headerH), thPaint)
    var cx = tableLeft
    colHeaders.forEachIndexed { idx, h ->
      canvas.drawText(h, cx + 8f, tableTop + 32f, thTextPaint)
      cx += colWidths[idx]
      if (idx < colHeaders.lastIndex) {
        canvas.drawLine(cx, tableTop, cx, tableTop + headerH, borderPaint)
      }
    }

    val rowH = 68f
    val cellBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 17f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#334155")
      textSize = 15f
    }
    val cellSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#64748B")
      textSize = 13f
    }
    val alertPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E11D48")
      textSize = 16f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val okPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#059669")
      textSize = 16f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val altRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#F8FAFC")
      style = Paint.Style.FILL
    }
    val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    inventory.take(20).forEachIndexed { idx, item ->
      val rTop = tableTop + headerH + idx * rowH
      val rBot = rTop + rowH
      if (idx % 2 == 1) {
        canvas.drawRect(RectF(tableLeft, rTop, tableRight, rBot), altRowPaint)
      }
      canvas.drawRect(RectF(tableLeft, rTop, tableRight, rBot), borderPaint)

      val isExpiring = item.expirationDate.isNotBlank() && item.expirationDate <= todayStr
      val isLow = item.quantity <= item.minStockLevel
      val statusStr = when {
        isExpiring -> "EXPIRING"
        item.isLeftover -> "LEFTOVER"
        isLow -> "LOW STOCK"
        else -> "FRESH"
      }

      var rx = tableLeft

      // Col 0: #
      canvas.drawText("${idx + 1}", rx + 10f, rTop + 40f, cellPaint)
      rx += colWidths[0]
      canvas.drawLine(rx, rTop, rx, rBot, borderPaint)

      // Col 1: Item Photo Thumbnail + Item Name + Notes
      val thumbSize = 48
      if (context != null) {
        val itemBmp = FoodPhotoProvider.loadItemThumbnailForPdf(context, item, thumbSize)
        canvas.drawBitmap(
          itemBmp,
          null,
          RectF(rx + 8f, rTop + 10f, rx + 8f + thumbSize, rTop + 10f + thumbSize),
          bmpPaint
        )
      }
      val textStartCol1 = if (context != null) rx + 64f else rx + 10f
      canvas.drawText(item.name.take(21), textStartCol1, rTop + 30f, cellBoldPaint)
      val noteLine = item.notes.ifBlank { if (item.isLeftover) "Leftover portion" else item.category.displayName }
      canvas.drawText(noteLine.take(26), textStartCol1, rTop + 52f, cellSubPaint)
      rx += colWidths[1]
      canvas.drawLine(rx, rTop, rx, rBot, borderPaint)

      // Col 2: Category
      canvas.drawText(item.category.displayName.take(15), rx + 8f, rTop + 40f, cellPaint)
      rx += colWidths[2]
      canvas.drawLine(rx, rTop, rx, rBot, borderPaint)

      // Col 3: Location Photo Thumbnail + Storage Zone + Shelf/Bin Spot
      if (context != null) {
        val locBmp = FoodPhotoProvider.loadLocationThumbnailForPdf(context, item, thumbSize)
        canvas.drawBitmap(
          locBmp,
          null,
          RectF(rx + 8f, rTop + 10f, rx + 8f + thumbSize, rTop + 10f + thumbSize),
          bmpPaint
        )
      }
      val textStartCol3 = if (context != null) rx + 64f else rx + 10f
      canvas.drawText(item.location.displayName, textStartCol3, rTop + 30f, cellBoldPaint)
      val spotText = item.subLocation.ifBlank { "Standard Zone Shelf" }
      canvas.drawText(spotText.take(24), textStartCol3, rTop + 52f, cellSubPaint)
      rx += colWidths[3]
      canvas.drawLine(rx, rTop, rx, rBot, borderPaint)

      // Col 4: Qty / Min Stock
      canvas.drawText("${UnitConverter.formatQuantity(item.quantity)} ${item.unit}", rx + 8f, rTop + 30f, cellBoldPaint)
      canvas.drawText("Min: ${UnitConverter.formatQuantity(item.minStockLevel)}", rx + 8f, rTop + 52f, cellSubPaint)
      rx += colWidths[4]
      canvas.drawLine(rx, rTop, rx, rBot, borderPaint)

      // Col 5: Expiration Date
      canvas.drawText(
        item.expirationDate.ifBlank { "—" },
        rx + 8f,
        rTop + 40f,
        if (isExpiring) alertPaint else cellPaint
      )
      rx += colWidths[5]
      canvas.drawLine(rx, rTop, rx, rBot, borderPaint)

      // Col 6: Price / Value
      canvas.drawText(UnitConverter.formatPrice(item.priceCents), rx + 8f, rTop + 40f, cellPaint)
      rx += colWidths[6]
      canvas.drawLine(rx, rTop, rx, rBot, borderPaint)

      // Col 7: Status
      canvas.drawText(
        statusStr,
        rx + 8f,
        rTop + 40f,
        if (isExpiring || isLow) alertPaint else okPaint
      )
    }

    return bmp
  }

  /**
   * Renders a Portrait A4 (1240 x 1754 px) Food Inventory Database Grouped by Storage Location
   * (Refrigerator, Pantry, Freezer, Spice Rack) with Item & Location Thumbnails, Shelf/Bin Spots, Stock Levels & Expiry Dates.
   */
  fun renderInventoryGroupedByLocationBitmap(
    inventory: List<InventoryItem>,
    width: Int = 1240,
    height: Int = 1754,
    context: Context? = null
  ): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(48f, 36f, width - 48f, 152f), 16f, 16f, headerPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 34f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#93C5FD")
      textSize = 20f
    }
    val branding = resolveBranding(context)
    val logoShift = drawBannerBrandLogoIfPresent(canvas, branding, cx = 108f, cy = 94f, radius = 36f, context = context)
    val headerTextX = 76f + logoShift
    canvas.drawText("${branding.effectiveAppName.uppercase(Locale.US)} — INVENTORY DATABASE BY STORAGE LOCATION", headerTextX, 86f, titlePaint)
    canvas.drawText(
      "Portrait A4 (210 × 297 mm) • Grouped by Zone & Shelf/Bin Spot • Total Items: ${inventory.size} • $todayStr",
      headerTextX,
      124f,
      subPaint
    )

    val zoneBannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1F4649")
      style = Paint.Style.FILL
    }
    val zoneTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 21f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val itemBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 18f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val itemSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#475569")
      textSize = 16f
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CBD5E1")
      style = Paint.Style.STROKE
      strokeWidth = 1.6f
    }
    val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    var curY = 176f
    val left = 48f
    val right = width - 48f

    for (loc in StorageLocation.values()) {
      val itemsForLoc = inventory.filter { it.location == loc }
      if (itemsForLoc.isEmpty()) continue
      if (curY > height - 140f) break

      val locValue = UnitConverter.formatPrice(itemsForLoc.sumOf { it.priceCents })
      canvas.drawRoundRect(RectF(left, curY, right, curY + 46f), 8f, 8f, zoneBannerPaint)
      canvas.drawText(
        "ZONE: ${loc.displayName.uppercase(Locale.US)}  (${itemsForLoc.size} items • Zone Value: $locValue)",
        left + 16f,
        curY + 30f,
        zoneTitlePaint
      )
      curY += 52f

      itemsForLoc.forEach { item ->
        if (curY <= height - 80f) {
          val rowH = 58f
          canvas.drawRect(RectF(left, curY, right, curY + rowH), borderPaint)
          if (context != null) {
            val itemBmp = FoodPhotoProvider.loadItemThumbnailForPdf(context, item, 44)
            canvas.drawBitmap(itemBmp, null, RectF(left + 8f, curY + 7f, left + 52f, curY + 51f), bmpPaint)
            val locBmp = FoodPhotoProvider.loadLocationThumbnailForPdf(context, item, 44)
            canvas.drawBitmap(locBmp, null, RectF(left + 58f, curY + 7f, left + 102f, curY + 51f), bmpPaint)
          }
          val textX = if (context != null) left + 114f else left + 14f
          val spot = item.subLocation.ifBlank { "Standard Shelf" }
          canvas.drawText("${item.name}  •  Spot: $spot", textX, curY + 25f, itemBoldPaint)
          canvas.drawText(
            "Qty: ${UnitConverter.formatQuantity(item.quantity)} ${item.unit} (Min ${UnitConverter.formatQuantity(item.minStockLevel)})   |   Category: ${item.category.displayName}   |   Expires: ${item.expirationDate.ifBlank { "—" }}   |   Value: ${UnitConverter.formatPrice(item.priceCents)}",
            textX,
            curY + 46f,
            itemSubPaint
          )
          curY += rowH
        }
      }
      curY += 18f
    }

    return bmp
  }

  /**
   * Prints the Smart Shopping List (Out-of-Stock, Low-Stock & Meal-Plan Items) on a Portrait A4 PDF
   * with support for Recipe Grouping, Compact 2-Column Paper-Saver mode, and Blank Write-In Rows.
   */
  fun printShoppingListPdf(
    context: Context,
    groceryItems: List<com.example.familyos.model.GroceryItem>,
    filterTitle: String = "All Needed Items (Out-of-Stock, Low-Stock & Meal Plan)",
    householdName: String = "Shared Family Household",
    groupingByRecipe: Boolean = false,
    compactTwoColumn: Boolean = false,
    blankWriteInRowCount: Int = 4
  ) {
    val brandPrefix = brandFilePrefix(resolveBranding(context))
    val cleanFilter = filterTitle.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').take(28)
    val jobName = "${brandPrefix}_Shopping_List_$cleanFilter"
    launchSinglePageBitmapPrintJob(context, jobName) {
      renderShoppingListBitmap(
        groceryItems = groceryItems,
        filterTitle = filterTitle,
        householdName = householdName,
        width = 1240,
        height = 1754,
        context = context,
        groupingByRecipe = groupingByRecipe,
        compactTwoColumn = compactTwoColumn,
        blankWriteInRowCount = blankWriteInRowCount
      )
    }
  }

  /**
   * Generates a standalone Portrait A4 PDF file for the Shopping List and launches the Android Share Sheet
   * (WhatsApp, Email, Messages, Google Drive) via FileProvider.
   */
  fun shareShoppingListPdf(
    context: Context,
    groceryItems: List<com.example.familyos.model.GroceryItem>,
    filterTitle: String = "All Needed Items",
    householdName: String = "Shared Family Household",
    groupingByRecipe: Boolean = false,
    compactTwoColumn: Boolean = false,
    blankWriteInRowCount: Int = 4
  ): Boolean {
    return try {
      val sharedDir = java.io.File(context.cacheDir, "shared_pdfs")
      if (!sharedDir.exists()) sharedDir.mkdirs()

      val branding = resolveBranding(context)
      val brandPrefix = brandFilePrefix(branding)
      val cleanTitle = filterTitle.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').take(24)
      val todayStr = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
      val pdfFile = java.io.File(sharedDir, "${brandPrefix}_Shopping_${cleanTitle}_$todayStr.pdf")

      val pdfDoc = android.graphics.pdf.PdfDocument()
      val bmp = renderShoppingListBitmap(
        groceryItems = groceryItems,
        filterTitle = filterTitle,
        householdName = householdName,
        width = 1240,
        height = 1754,
        context = context,
        groupingByRecipe = groupingByRecipe,
        compactTwoColumn = compactTwoColumn,
        blankWriteInRowCount = blankWriteInRowCount
      )
      try {
        // Portrait A4 in points: 595 x 842 pt
        val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDoc.startPage(pageInfo)
        try {
          val destRect = RectF(0f, 0f, 595f, 842f)
          page.canvas.drawBitmap(bmp, null, destRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } finally {
          pdfDoc.finishPage(page)
        }
        FileOutputStream(pdfFile).use { out ->
          pdfDoc.writeTo(out)
        }
      } finally {
        pdfDoc.close()
        if (!bmp.isRecycled) bmp.recycle()
      }

      val contentUri = androidx.core.content.FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        pdfFile
      )

      val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(android.content.Intent.EXTRA_STREAM, contentUri)
        putExtra(
          android.content.Intent.EXTRA_SUBJECT,
          "${branding.effectiveAppName} Shopping List — $filterTitle ($householdName)"
        )
        putExtra(
          android.content.Intent.EXTRA_TEXT,
          "Attached is our Portrait A4 Shopping List ($filterTitle) from ${branding.effectiveAppName} ($householdName)."
        )
        clipData = android.content.ClipData.newUri(context.contentResolver, "FamilyOS Shopping List", contentUri)
        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }

      val chooser = android.content.Intent.createChooser(
        shareIntent,
        "Share Shopping List PDF (WhatsApp, Email, Messages)"
      ).apply {
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(chooser)
      true
    } catch (_: Exception) {
      false
    }
  }

  /**
   * Resolves the recipe header group name for a [com.example.familyos.model.GroceryItem] when
   * [groupingByRecipe] is enabled.
   */
  fun resolveRecipeGroupLabel(item: com.example.familyos.model.GroceryItem): String {
    val src = item.sourceMealId?.trim().orEmpty()
    if (
      item.restockReason == com.example.familyos.model.GroceryRestockReason.MEAL_PLAN &&
        src.isNotBlank() &&
        !src.startsWith("Ran Out", ignoreCase = true) &&
        !src.startsWith("Running Low", ignoreCase = true)
    ) {
      return "RECIPE: $src"
    }
    if (
      src.isNotBlank() &&
        !src.startsWith("Ran Out", ignoreCase = true) &&
        !src.startsWith("Running Low", ignoreCase = true)
    ) {
      return "RECIPE: $src"
    }
    return when (item.restockReason) {
      com.example.familyos.model.GroceryRestockReason.OUT_OF_STOCK ->
        "URGENT RESTOCK: RAN OUT (0 REMAINING IN KITCHEN)"
      com.example.familyos.model.GroceryRestockReason.LOW_STOCK ->
        "RESTOCK ALERT: RUNNING LOW IN KITCHEN"
      else -> "HOUSEHOLD STAPLES & EXTRA ITEMS"
    }
  }

  /**
   * Renders a Portrait A4 (1240 x 1754 px @ 150 DPI) Shopping List Bitmap with:
   * - Out-of-Stock (0 left), Running-Low (<= Min Stock), and Meal-Plan items
   * - Grouping by Store Aisle OR Grouping by Recipe Title ([groupingByRecipe])
   * - 1-Column Visual Table with Photos OR Compact 2-Column Paper-Saver Checklist ([compactTwoColumn])
   * - Configurable Blank Write-In Rows ([blankWriteInRowCount]) at the bottom for extra handwritten items.
   */
  fun renderShoppingListBitmap(
    groceryItems: List<com.example.familyos.model.GroceryItem>,
    filterTitle: String = "All Needed Items (Out-of-Stock, Low-Stock & Meal Plan)",
    householdName: String = "Shared Family Household",
    width: Int = 1240,
    height: Int = 1754,
    context: Context? = null,
    groupingByRecipe: Boolean = false,
    compactTwoColumn: Boolean = false,
    blankWriteInRowCount: Int = 4
  ): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // 1. Header Banner
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1F4649")
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(48f, 36f, width - 48f, 158f), 16f, 16f, headerPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 31f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#D5E1E2")
      textSize = 18f
    }
    val modeBadge = buildString {
      append(if (groupingByRecipe) "Grouped by Recipe" else "Grouped by Store Aisle")
      append(if (compactTwoColumn) " • 2-Column Paper-Saver" else " • Detailed Visual Table")
      if (blankWriteInRowCount > 0) append(" • +$blankWriteInRowCount Write-In Rows")
    }
    val branding = resolveBranding(context)
    val logoShift = drawBannerBrandLogoIfPresent(canvas, branding, cx = 108f, cy = 97f, radius = 38f, context = context)
    val headerTextX = 76f + logoShift
    canvas.drawText("${branding.effectiveAppName.uppercase(Locale.US)} — HOUSEHOLD SHOPPING & RESTOCK SHEET", headerTextX, 84f, titlePaint)
    canvas.drawText(
      "$householdName • Scope: $filterTitle",
      headerTextX,
      116f,
      subPaint
    )
    canvas.drawText(
      "Portrait A4 (210 × 297 mm) • $modeBadge • $todayStr",
      headerTextX,
      142f,
      subPaint
    )

    // 2. Summary Stats Strip
    val outOfStockCount = groceryItems.count { it.restockReason == com.example.familyos.model.GroceryRestockReason.OUT_OF_STOCK }
    val lowStockCount = groceryItems.count { it.restockReason == com.example.familyos.model.GroceryRestockReason.LOW_STOCK }
    val mealPlanCount = groceryItems.count { it.restockReason == com.example.familyos.model.GroceryRestockReason.MEAL_PLAN }
    val totalCostCents = groceryItems.sumOf { it.estimatedCostCents }

    val statBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#F1F5F9")
      style = Paint.Style.FILL
    }
    val statTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 19f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawRoundRect(RectF(48f, 170f, width - 48f, 222f), 10f, 10f, statBoxPaint)
    canvas.drawText(
      "Items: ${groceryItems.size}   |   Ran Out (0): $outOfStockCount   |   Running Low: $lowStockCount   |   Meal Plan: $mealPlanCount   |   Est. Total: ${UnitConverter.formatPrice(totalCostCents)}",
      68f,
      203f,
      statTextPaint
    )

    val left = 48f
    val right = width - 48f
    var curY = 236f

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CBD5E1")
      style = Paint.Style.STROKE
      strokeWidth = 1.8f
    }
    val cellBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 17f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val cellSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#475569")
      textSize = 14f
    }
    val checkboxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      style = Paint.Style.STROKE
      strokeWidth = 2.5f
    }
    val checkFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#059669")
      style = Paint.Style.FILL
    }
    val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    // Reserve space at the bottom for Blank Write-In Rows + Footer Summary
    val writeInRowsPairs = (blankWriteInRowCount + 1) / 2
    val writeInSectionHeight = if (blankWriteInRowCount > 0) (44f + writeInRowsPairs * 44f + 16f) else 0f
    val maxTableBottomY = height - 96f - writeInSectionHeight

    // Build sections either by Recipe Title or by Store Aisle Category
    val groupedSections: List<Pair<String, List<com.example.familyos.model.GroceryItem>>> =
      if (groupingByRecipe) {
        groceryItems
          .groupBy { resolveRecipeGroupLabel(it) }
          .entries
          .map { it.key to it.value }
      } else {
        groceryItems
          .groupBy { it.category }
          .entries
          .map { (cat, list) ->
            "AISLE: ${cat.displayName.uppercase(Locale.US)}" to list
          }
      }

    if (compactTwoColumn) {
      // COMPACT 2-COLUMN PAPER-SAVER CHECKLIST MODE
      val gutter = 24f
      val colW = (right - left - gutter) / 2f
      val col1Left = left
      val col2Left = left + colW + gutter

      val groupHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (groupingByRecipe) Color.parseColor("#ECFDF5") else Color.parseColor("#E2E8F0")
        style = Paint.Style.FILL
      }
      val groupTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (groupingByRecipe) Color.parseColor("#065F46") else Color.parseColor("#0F172A")
        textSize = 17f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }

      for ((sectionTitle, sectionItems) in groupedSections) {
        if (curY + 34f > maxTableBottomY) break
        val secCost = UnitConverter.formatPrice(sectionItems.sumOf { it.estimatedCostCents })
        canvas.drawRect(RectF(left, curY, right, curY + 34f), groupHeaderPaint)
        canvas.drawRect(RectF(left, curY, right, curY + 34f), borderPaint)
        canvas.drawText(
          "$sectionTitle  (${sectionItems.size} items • Est: $secCost)",
          left + 12f,
          curY + 23f,
          groupTextPaint
        )
        curY += 36f

        val rowPairs = sectionItems.chunked(2)
        for (pair in rowPairs) {
          val rowH = 50f
          if (curY + rowH > maxTableBottomY) break

          pair.forEachIndexed { colIdx, item ->
            val cLeft = if (colIdx == 0) col1Left else col2Left
            val cRight = cLeft + colW
            canvas.drawRect(RectF(cLeft, curY, cRight, curY + rowH), borderPaint)

            // Checkbox
            val boxRect = RectF(cLeft + 12f, curY + 13f, cLeft + 36f, curY + 37f)
            if (item.isPurchased) {
              canvas.drawRoundRect(boxRect, 4f, 4f, checkFillPaint)
            } else {
              canvas.drawRoundRect(boxRect, 4f, 4f, checkboxPaint)
            }

            // Item Name + Qty & Price
            val nameQty = "${item.name.take(22)}  (${UnitConverter.formatQuantity(item.quantity)} ${item.unit})"
            canvas.drawText(nameQty, cLeft + 46f, curY + 22f, cellBoldPaint)

            val subMeta = buildString {
              append(item.restockReason.badgeLabel)
              if (item.assignedMemberName.isNotBlank()) append(" • ${item.assignedMemberName}")
              if (!groupingByRecipe && !item.sourceMealId.isNullOrBlank()) {
                append(" • ${item.sourceMealId.take(20)}")
              } else if (groupingByRecipe) {
                append(" • ${item.category.displayName}")
              }
            }
            canvas.drawText(subMeta.take(38), cLeft + 46f, curY + 41f, cellSubPaint)

            // Right-aligned Price badge inside column
            val priceStr = UnitConverter.formatPrice(item.estimatedCostCents)
            canvas.drawText(priceStr, cRight - 68f, curY + 28f, cellBoldPaint)
          }
          curY += rowH + 4f
        }
        curY += 4f
      }
    } else {
      // DETAILED 1-COLUMN VISUAL TABLE MODE (WITH ITEM PHOTOS)
      val colWidths = floatArrayOf(56f, 320f, 165f, 165f, 225f, 115f, 98f)
      val colHeaders = arrayOf(
        "Buy",
        if (groupingByRecipe) "Ingredient & Recipe" else "Item Photo & Name",
        "Stock Status",
        "Restock Location",
        "Shopper & Added By",
        "Qty Needed",
        "Est. Price"
      )

      val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        style = Paint.Style.FILL
      }
      val thTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 16f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }

      val headerH = 44f
      canvas.drawRect(RectF(left, curY, right, curY + headerH), thPaint)
      var hx = left
      colHeaders.forEachIndexed { idx, h ->
        canvas.drawText(h, hx + 8f, curY + 28f, thTextPaint)
        hx += colWidths[idx]
        if (idx < colHeaders.lastIndex) {
          canvas.drawLine(hx, curY, hx, curY + headerH, borderPaint)
        }
      }
      curY += headerH

      val aisleHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (groupingByRecipe) Color.parseColor("#ECFDF5") else Color.parseColor("#E2E8F0")
        style = Paint.Style.FILL
      }
      val aisleTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (groupingByRecipe) Color.parseColor("#065F46") else Color.parseColor("#0F172A")
        textSize = 17f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }

      for ((sectionTitle, itemsForSection) in groupedSections) {
        if (curY + 34f > maxTableBottomY) break
        val secCost = UnitConverter.formatPrice(itemsForSection.sumOf { it.estimatedCostCents })
        val secShoppers = itemsForSection.mapNotNull { it.assignedMemberName.takeIf { n -> n.isNotBlank() } }.distinct()
        val shopperLabel = if (secShoppers.isEmpty()) "Any Household Shopper" else "Assigned: ${secShoppers.joinToString(", ")}"

        canvas.drawRect(RectF(left, curY, right, curY + 34f), aisleHeaderPaint)
        canvas.drawRect(RectF(left, curY, right, curY + 34f), borderPaint)
        canvas.drawText(
          "$sectionTitle  (${itemsForSection.size} items • $secCost)   •   $shopperLabel",
          left + 12f,
          curY + 23f,
          aisleTextPaint
        )
        curY += 34f

        for (item in itemsForSection) {
          val rowH = 60f
          if (curY + rowH > maxTableBottomY) break
          canvas.drawRect(RectF(left, curY, right, curY + rowH), borderPaint)

          var rx = left
          // Col 0: Check-off Box
          val boxRect = RectF(rx + 15f, curY + 17f, rx + 41f, curY + 43f)
          if (item.isPurchased) {
            canvas.drawRoundRect(boxRect, 5f, 5f, checkFillPaint)
          } else {
            canvas.drawRoundRect(boxRect, 5f, 5f, checkboxPaint)
          }
          rx += colWidths[0]
          canvas.drawLine(rx, curY, rx, curY + rowH, borderPaint)

          // Col 1: Item Photo + Name + Source Note
          if (context != null) {
            val thumb = FoodPhotoProvider.loadGroceryThumbnailForPdf(context, item, 44)
            canvas.drawBitmap(thumb, null, RectF(rx + 8f, curY + 8f, rx + 52f, curY + 52f), bmpPaint)
          }
          val textX1 = if (context != null) rx + 60f else rx + 10f
          canvas.drawText(item.name.take(24), textX1, curY + 26f, cellBoldPaint)
          val detailNote = if (groupingByRecipe) {
            "Aisle: ${item.category.displayName}"
          } else {
            item.sourceMealId ?: item.restockReason.badgeLabel
          }
          canvas.drawText(detailNote.take(32), textX1, curY + 46f, cellSubPaint)
          rx += colWidths[1]
          canvas.drawLine(rx, curY, rx, curY + rowH, borderPaint)

          // Col 2: Stock Status Badge (RAN OUT / LOW STOCK / MEAL PLAN / MANUAL)
          val badgeColorHex = when (item.restockReason) {
            com.example.familyos.model.GroceryRestockReason.OUT_OF_STOCK -> "#E11D48"
            com.example.familyos.model.GroceryRestockReason.LOW_STOCK -> "#D97706"
            com.example.familyos.model.GroceryRestockReason.MEAL_PLAN -> "#1F4649"
            com.example.familyos.model.GroceryRestockReason.MANUAL -> "#475569"
          }
          val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = runCatching { Color.parseColor(badgeColorHex) }.getOrDefault(Color.DKGRAY)
            style = Paint.Style.FILL
          }
          val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
          }
          canvas.drawRoundRect(RectF(rx + 8f, curY + 9f, rx + colWidths[2] - 10f, curY + 33f), 6f, 6f, badgePaint)
          canvas.drawText(item.restockReason.badgeLabel, rx + 16f, curY + 26f, badgeTextPaint)
          if (item.minStockSnapshot > 0.0) {
            canvas.drawText(
              "Now ${UnitConverter.formatQuantity(item.currentStockSnapshot)} / Min ${UnitConverter.formatQuantity(item.minStockSnapshot)}",
              rx + 8f,
              curY + 50f,
              cellSubPaint
            )
          } else {
            canvas.drawText("For household meals", rx + 8f, curY + 50f, cellSubPaint)
          }
          rx += colWidths[2]
          canvas.drawLine(rx, curY, rx, curY + rowH, borderPaint)

          // Col 3: Restock Storage Location & Shelf/Bin Spot
          val locLabel = item.storageLocationName.ifBlank { "Kitchen Pantry / Fridge" }
          val locParts = locLabel.split("•").map { it.trim() }
          canvas.drawText(locParts.firstOrNull().orEmpty().ifBlank { "Pantry" }.take(20), rx + 8f, curY + 26f, cellBoldPaint)
          canvas.drawText(locParts.getOrNull(1).orEmpty().ifBlank { "Standard Shelf" }.take(20), rx + 8f, curY + 46f, cellSubPaint)
          rx += colWidths[3]
          canvas.drawLine(rx, curY, rx, curY + rowH, borderPaint)

          // Col 4: Assigned Shopper & Added By Attribution
          val shopperText = if (item.assignedMemberName.isNotBlank()) "Shopper: ${item.assignedMemberName}" else "Shopper: Unassigned"
          val addedByText = if (item.isPurchased && item.purchasedByMemberName.isNotBlank()) {
            "Bought by ${item.purchasedByMemberName}"
          } else {
            "Added by ${item.addedByMemberName.ifBlank { "Family" }}"
          }
          canvas.drawText(shopperText.take(24), rx + 8f, curY + 26f, cellBoldPaint)
          canvas.drawText(addedByText.take(26), rx + 8f, curY + 46f, cellSubPaint)
          rx += colWidths[4]
          canvas.drawLine(rx, curY, rx, curY + rowH, borderPaint)

          // Col 5: Quantity & Unit
          canvas.drawText("${UnitConverter.formatQuantity(item.quantity)} ${item.unit}", rx + 8f, curY + 35f, cellBoldPaint)
          rx += colWidths[5]
          canvas.drawLine(rx, curY, rx, curY + rowH, borderPaint)

          // Col 6: Estimated Price
          canvas.drawText(UnitConverter.formatPrice(item.estimatedCostCents), rx + 8f, curY + 35f, cellBoldPaint)
          curY += rowH
        }
      }
    }

    // 4. Optional Blank Write-In Rows Section for Extra Handwritten Items
    if (blankWriteInRowCount > 0) {
      var writeInY = (curY + 14f).coerceAtMost(height - 92f - writeInSectionHeight + 14f)
      val writeHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FEF3C7")
        style = Paint.Style.FILL
      }
      val writeHeaderTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#92400E")
        textSize = 16f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
      val ruledLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
      }

      canvas.drawRoundRect(RectF(left, writeInY, right, writeInY + 32f), 6f, 6f, writeHeaderPaint)
      canvas.drawRoundRect(RectF(left, writeInY, right, writeInY + 32f), 6f, 6f, borderPaint)
      canvas.drawText(
        "EXTRA HANDWRITTEN ITEMS (WRITE-IN CHECKLIST — $blankWriteInRowCount BLANK LINES)",
        left + 12f,
        writeInY + 22f,
        writeHeaderTextPaint
      )
      writeInY += 38f

      val gutter = 24f
      val colW = (right - left - gutter) / 2f
      val pairsCount = (blankWriteInRowCount + 1) / 2
      for (rowIdx in 0 until pairsCount) {
        if (writeInY + 38f > height - 88f) break
        for (colIdx in 0..1) {
          val itemNumber = rowIdx * 2 + colIdx + 1
          if (itemNumber > blankWriteInRowCount) break
          val cLeft = if (colIdx == 0) left else left + colW + gutter
          val cRight = cLeft + colW
          canvas.drawRect(RectF(cLeft, writeInY, cRight, writeInY + 38f), borderPaint)

          // Empty check-off box
          canvas.drawRoundRect(RectF(cLeft + 10f, writeInY + 8f, cLeft + 32f, writeInY + 30f), 4f, 4f, checkboxPaint)
          canvas.drawText("Item #$itemNumber:", cLeft + 42f, writeInY + 24f, cellSubPaint)
          // Ruled write-in line for item name
          canvas.drawLine(cLeft + 108f, writeInY + 28f, cRight - 135f, writeInY + 28f, ruledLinePaint)
          canvas.drawText("Qty:", cRight - 125f, writeInY + 24f, cellSubPaint)
          canvas.drawLine(cRight - 92f, writeInY + 28f, cRight - 12f, writeInY + 28f, ruledLinePaint)
        }
        writeInY += 42f
      }
      curY = writeInY
    }

    // 5. Footer Total Summary Bar
    val footerTop = (height - 84f).coerceAtLeast(curY + 8f)
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#ECFDF5")
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(left, footerTop, right, footerTop + 52f), 10f, 10f, footerPaint)
    canvas.drawText(
      "Shopping List Total: ${groceryItems.size} items (${outOfStockCount} Ran Out, ${lowStockCount} Low Stock) • Est. Checkout Total: ${UnitConverter.formatPrice(totalCostCents)}",
      left + 20f,
      footerTop + 33f,
      statTextPaint
    )

    return bmp
  }

  /**
   * Prints a Portrait A4 Weekly Family Chore Chart PDF via Android's PrintManager,
   * ready to tape on the refrigerator alongside the Weekly Meal Schedule.
   */
  fun printWeeklyChoreChartPdf(
    context: Context,
    householdName: String,
    anchorDate: String,
    chores: List<HouseholdChore>,
    familyMembers: List<FamilyMember>,
    memberStats: List<MemberChoreStats>,
    supplies: List<com.example.familyos.model.ChoreSupplyItem> = emptyList()
  ) {
    val brandPrefix = brandFilePrefix(resolveBranding(context))
    val jobName = "${brandPrefix}_Weekly_Chore_Chart_$anchorDate"
    launchSinglePageBitmapPrintJob(context, jobName) {
      renderWeeklyChoreChartBitmap(
        householdName = householdName,
        anchorDate = anchorDate,
        chores = chores,
        familyMembers = familyMembers,
        memberStats = memberStats,
        supplies = supplies,
        width = 1240,
        height = 1754,
        context = context
      )
    }
  }

  fun renderWeeklyChoreChartBitmap(
    householdName: String,
    anchorDate: String,
    chores: List<HouseholdChore>,
    familyMembers: List<FamilyMember>,
    memberStats: List<MemberChoreStats>,
    supplies: List<com.example.familyos.model.ChoreSupplyItem> = emptyList(),
    width: Int = 1240,
    height: Int = 1754,
    context: Context? = null
  ): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val branding = resolveBranding(context)
    val weekDays = buildWeekDates(anchorDate)
    val left = 52f
    val right = width - 52f

    // 1. Botanical Sanctuary Header Banner
    val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#2B5B5E")
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(left, 44f, right, 168f), 16f, 16f, headerBg)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 36f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#D1FAE5")
      textSize = 18f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val logoShift = drawBannerBrandLogoIfPresent(canvas, branding, cx = left + 62f, cy = 106f, radius = 38f, context = context)
    val headerTextX = left + 28f + logoShift
    canvas.drawText("${householdName.ifBlank { branding.effectiveAppName }} — Weekly Chore Chart", headerTextX, 102f, titlePaint)
    val startDayLabel = weekDays.firstOrNull()?.second.orEmpty()
    val endDayLabel = weekDays.lastOrNull()?.second.orEmpty()
    val rangeLabel = if (startDayLabel.isNotBlank() && endDayLabel.isNotBlank()) {
      "$startDayLabel – $endDayLabel  •  Checklists, Time Blocks, Supplies & Smart Rotation"
    } else {
      "Weekly Plan  •  Checklists, Time Blocks, Supplies & Smart Rotation"
    }
    canvas.drawText(rangeLabel, headerTextX, 138f, subPaint)

    // 2. Family Scoreboard Strip
    var curY = 190f
    val scoreCardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#F0FDF4")
      style = Paint.Style.FILL
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CBD5E1")
      style = Paint.Style.STROKE
      strokeWidth = 1.6f
    }
    val boldCellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 17f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subCellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#475569")
      textSize = 14f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#065F46")
      textSize = 13f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val displayedMembers = memberStats.take(4)
    if (displayedMembers.isNotEmpty()) {
      val gap = 14f
      val cardW = (right - left - gap * (displayedMembers.size - 1)) / displayedMembers.size
      displayedMembers.forEachIndexed { idx, stat ->
        val cx = left + idx * (cardW + gap)
        val rect = RectF(cx, curY, cx + cardW, curY + 76f)
        canvas.drawRoundRect(rect, 12f, 12f, scoreCardBg)
        canvas.drawRoundRect(rect, 12f, 12f, borderPaint)
        canvas.drawText(stat.member.name.take(18), cx + 14f, curY + 30f, boldCellPaint)
        canvas.drawText(
          "${stat.availablePoints} pts  •  ${stat.currentStreakDays}d streak",
          cx + 14f,
          curY + 56f,
          badgeTextPaint
        )
      }
      curY += 96f
    }

    // 3. Weekly Chore Matrix Table (Chore | Zone & Owner | Pts | 7 Day Checkboxes)
    val tableHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E2E8F0")
      style = Paint.Style.FILL
    }
    val altRowBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#F8FAFC")
      style = Paint.Style.FILL
    }
    val checkboxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#334155")
      style = Paint.Style.STROKE
      strokeWidth = 2f
    }
    val mealTagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#B45309")
      textSize = 12f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val totalW = right - left
    val colChoreW = totalW * 0.30f
    val colOwnerW = totalW * 0.18f
    val colPtsW = totalW * 0.07f
    val dayColW = (totalW - colChoreW - colOwnerW - colPtsW) / 7f

    val headerH = 44f
    canvas.drawRect(RectF(left, curY, right, curY + headerH), tableHeaderBg)
    canvas.drawRect(RectF(left, curY, right, curY + headerH), borderPaint)

    var hx = left
    canvas.drawText("CHORE, BLOCK & CHECKLIST", hx + 12f, curY + 28f, boldCellPaint)
    hx += colChoreW
    canvas.drawLine(hx, curY, hx, curY + headerH, borderPaint)
    canvas.drawText("ASSIGNEE / MODE", hx + 10f, curY + 28f, boldCellPaint)
    hx += colOwnerW
    canvas.drawLine(hx, curY, hx, curY + headerH, borderPaint)
    canvas.drawText("PTS", hx + 14f, curY + 28f, boldCellPaint)
    hx += colPtsW
    weekDays.forEach { (_, displayDay) ->
      canvas.drawLine(hx, curY, hx, curY + headerH, borderPaint)
      val shortDay = displayDay.substringBefore(",")
      canvas.drawText(shortDay, hx + (dayColW - 34f) / 2f, curY + 28f, boldCellPaint)
      hx += dayColW
    }
    curY += headerH

    val sortedChores = chores
      .sortedWith(
        compareBy<HouseholdChore> { it.timeBlock.ordinal }
          .thenBy { it.linkedMealId == null }
          .thenBy { it.dueDateString }
          .thenBy { it.dueTime }
      )
      .take(15)

    val rowH = 68f
    val maxTableBottom = height - 150f

    if (sortedChores.isEmpty()) {
      canvas.drawRect(RectF(left, curY, right, curY + 72f), borderPaint)
      canvas.drawText(
        "No chores scheduled yet — add chores or sync Meal-Linked duties in ${branding.effectiveAppName}.",
        left + 20f,
        curY + 42f,
        subCellPaint
      )
      curY += 72f
    } else {
      sortedChores.forEachIndexed { idx, chore ->
        if (curY + rowH > maxTableBottom) return@forEachIndexed
        if (idx % 2 == 1) {
          canvas.drawRect(RectF(left, curY, right, curY + rowH), altRowBg)
        }
        canvas.drawRect(RectF(left, curY, right, curY + rowH), borderPaint)

        var rx = left
        canvas.drawText(chore.title.take(28), rx + 10f, curY + 26f, boldCellPaint)
        val checklistTag = if (chore.checklist.isNotEmpty()) " • ${chore.checklist.size} steps" else ""
        val manualTag = if (chore.attachments.isNotEmpty()) " • SOP" else ""
        val subLine = if (!chore.linkedMealId.isNullOrBlank()) {
          "Meal Duty • ${chore.timeBlock.shortLabel} ${chore.dueTime}$checklistTag"
        } else {
          "${chore.zone.shortLabel} • ${chore.timeBlock.shortLabel} (${chore.estimatedDurationMinutes}m)$checklistTag$manualTag"
        }
        canvas.drawText(
          subLine.take(38),
          rx + 10f,
          curY + 49f,
          if (!chore.linkedMealId.isNullOrBlank()) mealTagPaint else subCellPaint
        )
        rx += colChoreW
        canvas.drawLine(rx, curY, rx, curY + rowH, borderPaint)

        val ownerLabel = chore.assignedMemberName.ifBlank {
          if (chore.assignmentMode == com.example.familyos.model.ChoreAssignmentMode.OPEN_CLAIM) "Anyone Claims" else "Rotating"
        }
        canvas.drawText(ownerLabel.take(18), rx + 10f, curY + 26f, boldCellPaint)
        val modeTag = buildString {
          append(
            when (chore.assignmentMode) {
              com.example.familyos.model.ChoreAssignmentMode.SMART_ROTATION -> "Auto-Rotate"
              com.example.familyos.model.ChoreAssignmentMode.ASSIGNED_MEMBER -> "Assigned"
              com.example.familyos.model.ChoreAssignmentMode.OPEN_CLAIM -> "Open Grab"
            }
          )
          if (chore.requirePhotoProof) append(" • Photo")
          else if (chore.requiresApproval) append(" • Approval")
        }
        canvas.drawText(modeTag.take(22), rx + 10f, curY + 49f, subCellPaint)
        rx += colOwnerW
        canvas.drawLine(rx, curY, rx, curY + rowH, borderPaint)

        canvas.drawText("+${chore.points}", rx + 14f, curY + 40f, badgeTextPaint)
        rx += colPtsW

        weekDays.forEach { (isoDate, _) ->
          canvas.drawLine(rx, curY, rx, curY + rowH, borderPaint)
          val boxSize = 24f
          val bx = rx + (dayColW - boxSize) / 2f
          val by = curY + (rowH - boxSize) / 2f
          canvas.drawRoundRect(RectF(bx, by, bx + boxSize, by + boxSize), 4f, 4f, checkboxPaint)
          if (chore.dueDateString == isoDate &&
            chore.status == com.example.familyos.model.ChoreStatus.COMPLETED
          ) {
            canvas.drawText("✓", bx + 5f, by + 19f, badgeTextPaint)
          }
          rx += dayColW
        }
        curY += rowH
      }
    }

    // 4. Footer Legend & Low Cleaning Supplies Restock Summary
    val lowSupplies = supplies.filter { ChoreEngine.supplyNeedsRestock(it) }
    val footerTop = (height - 108f).coerceAtLeast(curY + 12f)
    val footerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#ECFDF5")
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(left, footerTop, right, footerTop + 68f), 10f, 10f, footerBg)
    val manualsCount = chores.sumOf { it.attachments.size }
    canvas.drawText(
      "${branding.effectiveAppName} Chores • ${chores.size} Active Duties • $manualsCount Attached Manuals/SOPs • ${supplies.size} Cleaning Supplies Tracked",
      left + 20f,
      footerTop + 26f,
      boldCellPaint
    )
    val supplyLine = if (lowSupplies.isEmpty()) {
      "Cleaning Supplies Stock: All stocked & ready! Any low items automatically sync with Kitchen Shopping List."
    } else {
      "Restock Needed (${lowSupplies.size}): ${lowSupplies.take(5).joinToString(", ") { "${it.name} (${it.stockLevel.displayName})" }}"
    }
    canvas.drawText(
      supplyLine.take(110),
      left + 20f,
      footerTop + 52f,
      if (lowSupplies.isEmpty()) subCellPaint else mealTagPaint
    )

    return bmp
  }

  /**
   * Space-isolated printable row used by Kitchen, Chores, Wardrobe, and Body Care inventory printouts.
   * Ensures each space strictly prints only its own items, storage zones, shelf spots, stock levels, and alerts.
   */
  data class SpacePrintableInventoryRow(
    val id: String,
    val spaceKey: String,
    val spaceTitle: String,
    val name: String,
    val subtitleOrNotes: String,
    val categoryLabel: String,
    val locationZone: String,
    val subLocationSpot: String,
    val quantityText: String,
    val minStockText: String,
    val statusOrExpiryText: String,
    val priceCents: Int,
    val statusBadge: String,
    val isAlertOrLow: Boolean,
    val isOutOfStock: Boolean = false
  )

  private fun resolveSpaceBannerColors(spaceKey: String): Pair<Int, Int> =
    when (spaceKey.uppercase(Locale.US)) {
      "CHORES" -> Color.parseColor("#7C4D0E") to Color.parseColor("#FDE68A")
      "WARDROBE" -> Color.parseColor("#1E4E57") to Color.parseColor("#BAE6FD")
      "BODY_CARE" -> Color.parseColor("#4C385E") to Color.parseColor("#E9D5FF")
      else -> Color.parseColor("#1C3531") to Color.parseColor("#D5EDE6")
    }

  /**
   * Prints a space-scoped Portrait A4 Inventory PDF strictly for the active space
   * (Table View when [groupedByLocation] == false, or Grouped By Storage Location when true).
   */
  fun printSpaceInventoryTablePdf(
    context: Context,
    spaceKey: String,
    spaceTitle: String,
    householdName: String,
    rows: List<SpacePrintableInventoryRow>,
    selectedLocationLabel: String = "All Locations",
    groupedByLocation: Boolean = false
  ) {
    val brandPrefix = brandFilePrefix(resolveBranding(context))
    val spaceOnlyRows = rows.filter { it.spaceKey.equals(spaceKey, ignoreCase = true) }
    val cleanSpace = spaceKey.uppercase(Locale.US).replace(Regex("[^A-Z0-9]+"), "_")
    val cleanLoc = selectedLocationLabel.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifBlank { "All_Zones" }
    val modeTag = if (groupedByLocation) "By_Location" else "Table_View"
    val jobName = "${brandPrefix}_${cleanSpace}_Inventory_${modeTag}_$cleanLoc"
    launchSinglePageBitmapPrintJob(context, jobName) {
      if (groupedByLocation) {
        renderSpaceInventoryByLocationBitmap(
          spaceKey = spaceKey,
          spaceTitle = spaceTitle,
          householdName = householdName,
          rows = spaceOnlyRows,
          locationFilterLabel = selectedLocationLabel,
          width = 1240,
          height = 1754,
          context = context
        )
      } else {
        renderSpaceInventoryTableBitmap(
          spaceKey = spaceKey,
          spaceTitle = spaceTitle,
          householdName = householdName,
          rows = spaceOnlyRows,
          locationFilterLabel = selectedLocationLabel,
          width = 1240,
          height = 1754,
          context = context
        )
      }
    }
  }

  /**
   * Prints a space-scoped Portrait A4 Low-Stock & Restock Checklist PDF strictly for the active space.
   */
  fun printSpaceLowStockPdf(
    context: Context,
    spaceKey: String,
    spaceTitle: String,
    householdName: String,
    rows: List<SpacePrintableInventoryRow>
  ) {
    val brandPrefix = brandFilePrefix(resolveBranding(context))
    val spaceLowRows = rows.filter {
      it.spaceKey.equals(spaceKey, ignoreCase = true) && (it.isAlertOrLow || it.isOutOfStock)
    }
    val cleanSpace = spaceKey.uppercase(Locale.US).replace(Regex("[^A-Z0-9]+"), "_")
    val jobName = "${brandPrefix}_${cleanSpace}_Low_Stock_Restock_List"
    launchSinglePageBitmapPrintJob(context, jobName) {
      renderSpaceLowStockBitmap(
        spaceKey = spaceKey,
        spaceTitle = spaceTitle,
        householdName = householdName,
        rows = spaceLowRows,
        width = 1240,
        height = 1754,
        context = context
      )
    }
  }

  /**
   * Renders a Portrait A4 (1240 x 1754 px) Visual Database Table Bitmap strictly for one space.
   */
  fun renderSpaceInventoryTableBitmap(
    spaceKey: String,
    spaceTitle: String,
    householdName: String,
    rows: List<SpacePrintableInventoryRow>,
    locationFilterLabel: String = "All Locations",
    width: Int = 1240,
    height: Int = 1754,
    context: Context? = null
  ): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val branding = resolveBranding(context)
    val spaceRows = rows.filter { it.spaceKey.equals(spaceKey, ignoreCase = true) }
    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val (bannerColor, subColor) = resolveSpaceBannerColors(spaceKey)

    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = bannerColor
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(48f, 36f, width - 48f, 156f), 16f, 16f, headerPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 33f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = subColor
      textSize = 19f
    }
    val logoShift = drawBannerBrandLogoIfPresent(canvas, branding, cx = 108f, cy = 96f, radius = 38f, context = context)
    val headerTextX = 76f + logoShift
    canvas.drawText(
      "${branding.effectiveAppName.uppercase(Locale.US)} — ${spaceTitle.uppercase(Locale.US)} INVENTORY (TABLE VIEW)",
      headerTextX,
      88f,
      titlePaint
    )
    canvas.drawText(
      "Portrait A4 • Space-Only Report ($spaceTitle) • Household: $householdName • Zone: $locationFilterLabel • Items: ${spaceRows.size} • $todayStr",
      headerTextX,
      126f,
      subPaint
    )

    val totalValueCents = spaceRows.sumOf { it.priceCents }
    val alertCount = spaceRows.count { it.isAlertOrLow }
    val outCount = spaceRows.count { it.isOutOfStock }

    val statBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#F1F5F9")
      style = Paint.Style.FILL
    }
    val statTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 20f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawRoundRect(RectF(48f, 172f, width - 48f, 228f), 10f, 10f, statBoxPaint)
    canvas.drawText(
      "$spaceTitle Items: ${spaceRows.size}   |   Est. Value: ${UnitConverter.formatPrice(totalValueCents)}   |   Needs Restock / Care: $alertCount   |   Out of Stock: $outCount",
      72f,
      208f,
      statTextPaint
    )

    val tableLeft = 48f
    val tableRight = width - 48f
    val tableTop = 246f
    val colWidths = floatArrayOf(46f, 285f, 145f, 245f, 130f, 125f, 84f, 84f)
    val colHeaders = arrayOf("#", "Item & Details", "Category", "Location & Shelf Spot", "Qty / Min", "Care / Expiry", "Value", "Status")

    val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      style = Paint.Style.FILL
    }
    val thTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 17f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CBD5E1")
      style = Paint.Style.STROKE
      strokeWidth = 1.8f
    }

    val headerH = 50f
    canvas.drawRect(RectF(tableLeft, tableTop, tableRight, tableTop + headerH), thPaint)
    var cx = tableLeft
    colHeaders.forEachIndexed { idx, h ->
      canvas.drawText(h, cx + 8f, tableTop + 32f, thTextPaint)
      cx += colWidths[idx]
      if (idx < colHeaders.lastIndex) {
        canvas.drawLine(cx, tableTop, cx, tableTop + headerH, borderPaint)
      }
    }

    val rowH = 66f
    val cellBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 17f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#334155")
      textSize = 15f
    }
    val cellSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#64748B")
      textSize = 13f
    }
    val alertPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E11D48")
      textSize = 15f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val okPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#059669")
      textSize = 15f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val altRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#F8FAFC")
      style = Paint.Style.FILL
    }

    spaceRows.take(20).forEachIndexed { idx, row ->
      val rTop = tableTop + headerH + idx * rowH
      val rBot = rTop + rowH
      if (idx % 2 == 1) {
        canvas.drawRect(RectF(tableLeft, rTop, tableRight, rBot), altRowPaint)
      }
      canvas.drawRect(RectF(tableLeft, rTop, tableRight, rBot), borderPaint)

      var rx = tableLeft
      canvas.drawText("${idx + 1}", rx + 10f, rTop + 39f, cellPaint)
      rx += colWidths[0]
      canvas.drawLine(rx, rTop, rx, rBot, borderPaint)

      canvas.drawText(row.name.take(25), rx + 10f, rTop + 28f, cellBoldPaint)
      canvas.drawText(row.subtitleOrNotes.ifBlank { row.categoryLabel }.take(34), rx + 10f, rTop + 50f, cellSubPaint)
      rx += colWidths[1]
      canvas.drawLine(rx, rTop, rx, rBot, borderPaint)

      canvas.drawText(row.categoryLabel.take(16), rx + 8f, rTop + 39f, cellPaint)
      rx += colWidths[2]
      canvas.drawLine(rx, rTop, rx, rBot, borderPaint)

      canvas.drawText(row.locationZone.take(22), rx + 10f, rTop + 28f, cellBoldPaint)
      canvas.drawText(row.subLocationSpot.ifBlank { "Standard Shelf / Spot" }.take(28), rx + 10f, rTop + 50f, cellSubPaint)
      rx += colWidths[3]
      canvas.drawLine(rx, rTop, rx, rBot, borderPaint)

      canvas.drawText(row.quantityText.take(15), rx + 8f, rTop + 28f, cellBoldPaint)
      canvas.drawText(row.minStockText.take(16), rx + 8f, rTop + 50f, cellSubPaint)
      rx += colWidths[4]
      canvas.drawLine(rx, rTop, rx, rBot, borderPaint)

      canvas.drawText(
        row.statusOrExpiryText.ifBlank { "—" }.take(15),
        rx + 8f,
        rTop + 39f,
        if (row.isAlertOrLow) alertPaint else cellPaint
      )
      rx += colWidths[5]
      canvas.drawLine(rx, rTop, rx, rBot, borderPaint)

      canvas.drawText(UnitConverter.formatPrice(row.priceCents), rx + 8f, rTop + 39f, cellPaint)
      rx += colWidths[6]
      canvas.drawLine(rx, rTop, rx, rBot, borderPaint)

      canvas.drawText(
        row.statusBadge.take(10),
        rx + 8f,
        rTop + 39f,
        if (row.isAlertOrLow || row.isOutOfStock) alertPaint else okPaint
      )
    }

    return bmp
  }

  /**
   * Renders a Portrait A4 (1240 x 1754 px) Grouped By Storage Location Bitmap strictly for one space.
   */
  fun renderSpaceInventoryByLocationBitmap(
    spaceKey: String,
    spaceTitle: String,
    householdName: String,
    rows: List<SpacePrintableInventoryRow>,
    locationFilterLabel: String = "All Locations",
    width: Int = 1240,
    height: Int = 1754,
    context: Context? = null
  ): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val branding = resolveBranding(context)
    val spaceRows = rows.filter { it.spaceKey.equals(spaceKey, ignoreCase = true) }
    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val (bannerColor, subColor) = resolveSpaceBannerColors(spaceKey)

    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = bannerColor
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(48f, 36f, width - 48f, 152f), 16f, 16f, headerPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 33f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = subColor
      textSize = 19f
    }
    val logoShift = drawBannerBrandLogoIfPresent(canvas, branding, cx = 108f, cy = 94f, radius = 36f, context = context)
    val headerTextX = 76f + logoShift
    canvas.drawText(
      "${branding.effectiveAppName.uppercase(Locale.US)} — ${spaceTitle.uppercase(Locale.US)} BY STORAGE LOCATION",
      headerTextX,
      86f,
      titlePaint
    )
    canvas.drawText(
      "Portrait A4 • Space-Only Location Report ($spaceTitle) • Household: $householdName • Zone: $locationFilterLabel • Items: ${spaceRows.size} • $todayStr",
      headerTextX,
      124f,
      subPaint
    )

    val zoneBannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = bannerColor
      style = Paint.Style.FILL
    }
    val zoneTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 20f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val itemBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 18f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val itemSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#475569")
      textSize = 15.5f
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CBD5E1")
      style = Paint.Style.STROKE
      strokeWidth = 1.6f
    }

    var curY = 176f
    val left = 48f
    val right = width - 48f
    val grouped = spaceRows.groupBy { it.locationZone.ifBlank { "General Zone" } }

    for ((zoneName, itemsForLoc) in grouped) {
      if (itemsForLoc.isEmpty()) continue
      if (curY > height - 140f) break

      val locValue = UnitConverter.formatPrice(itemsForLoc.sumOf { it.priceCents })
      canvas.drawRoundRect(RectF(left, curY, right, curY + 46f), 8f, 8f, zoneBannerPaint)
      canvas.drawText(
        "ZONE: ${zoneName.uppercase(Locale.US)}  (${itemsForLoc.size} items • Zone Value: $locValue)",
        left + 16f,
        curY + 30f,
        zoneTitlePaint
      )
      curY += 52f

      itemsForLoc.forEach { item ->
        if (curY <= height - 80f) {
          val rowH = 56f
          canvas.drawRect(RectF(left, curY, right, curY + rowH), borderPaint)
          val spot = item.subLocationSpot.ifBlank { "Standard Shelf / Spot" }
          canvas.drawText("${item.name}  •  Spot: $spot  [${item.statusBadge}]", left + 16f, curY + 23f, itemBoldPaint)
          canvas.drawText(
            "Stock: ${item.quantityText} (${item.minStockText})   |   Category: ${item.categoryLabel}   |   Care/Expiry: ${item.statusOrExpiryText.ifBlank { "—" }}   |   Value: ${UnitConverter.formatPrice(item.priceCents)}",
            left + 16f,
            curY + 44f,
            itemSubPaint
          )
          curY += rowH
        }
      }
      curY += 16f
    }

    return bmp
  }

  /**
   * Renders a Portrait A4 (1240 x 1754 px) Low-Stock & Restock Checklist Bitmap strictly for one space.
   */
  fun renderSpaceLowStockBitmap(
    spaceKey: String,
    spaceTitle: String,
    householdName: String,
    rows: List<SpacePrintableInventoryRow>,
    width: Int = 1240,
    height: Int = 1754,
    context: Context? = null
  ): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val branding = resolveBranding(context)
    val lowRows = rows.filter {
      it.spaceKey.equals(spaceKey, ignoreCase = true) && (it.isAlertOrLow || it.isOutOfStock)
    }
    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val (bannerColor, subColor) = resolveSpaceBannerColors(spaceKey)

    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = bannerColor
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(48f, 36f, width - 48f, 156f), 16f, 16f, headerPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 33f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = subColor
      textSize = 19f
    }
    val logoShift = drawBannerBrandLogoIfPresent(canvas, branding, cx = 108f, cy = 96f, radius = 38f, context = context)
    val headerTextX = 76f + logoShift
    canvas.drawText(
      "${branding.effectiveAppName.uppercase(Locale.US)} — ${spaceTitle.uppercase(Locale.US)} LOW-STOCK & RESTOCK LIST",
      headerTextX,
      88f,
      titlePaint
    )
    canvas.drawText(
      "Portrait A4 • Space-Only Restock Checklist ($spaceTitle) • Household: $householdName • Restock Items: ${lowRows.size} • $todayStr",
      headerTextX,
      126f,
      subPaint
    )

    val tableLeft = 48f
    val tableRight = width - 48f
    var curY = 180f

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CBD5E1")
      style = Paint.Style.STROKE
      strokeWidth = 1.8f
    }
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 18f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subCellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#475569")
      textSize = 15.5f
    }
    val alertPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E11D48")
      textSize = 16f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    if (lowRows.isEmpty()) {
      canvas.drawRoundRect(RectF(tableLeft, curY, tableRight, curY + 84f), 10f, 10f, borderPaint)
      canvas.drawText(
        "All $spaceTitle items are currently well stocked! No low-stock or out-of-stock items in this space.",
        tableLeft + 24f,
        curY + 48f,
        boldPaint
      )
    } else {
      lowRows.take(22).forEach { row ->
        val rowH = 62f
        canvas.drawRect(RectF(tableLeft, curY, tableRight, curY + rowH), borderPaint)
        canvas.drawRoundRect(RectF(tableLeft + 16f, curY + 18f, tableLeft + 42f, curY + 44f), 4f, 4f, borderPaint)
        canvas.drawText(
          "${row.name}  •  ${row.locationZone} (${row.subLocationSpot.ifBlank { "Standard Spot" }})",
          tableLeft + 58f,
          curY + 25f,
          boldPaint
        )
        canvas.drawText(
          "Current: ${row.quantityText} (${row.minStockText})   |   Category: ${row.categoryLabel}   |   Est. Cost: ${UnitConverter.formatPrice(row.priceCents)}",
          tableLeft + 58f,
          curY + 47f,
          subCellPaint
        )
        canvas.drawText(
          row.statusBadge,
          tableRight - 150f,
          curY + 37f,
          alertPaint
        )
        curY += rowH
      }
    }

    return bmp
  }

  /**
   * Prints a Portrait A4 Weekly Body Care Ritual & Skin-Cycling Chart PDF strictly scoped to Body Care.
   */
  fun printBodyCareRitualChartPdf(
    context: Context,
    householdName: String,
    anchorDate: String,
    routines: List<BodyCareRoutine>,
    products: List<BodyCareProduct>,
    logs: List<BodyCareLog>,
    familyMembers: List<FamilyMember>
  ) {
    val brandPrefix = brandFilePrefix(resolveBranding(context))
    val jobName = "${brandPrefix}_Body_Care_Weekly_Ritual_Chart"
    launchSinglePageBitmapPrintJob(context, jobName) {
      renderBodyCareRitualChartBitmap(
        householdName = householdName,
        anchorDate = anchorDate,
        routines = routines,
        products = products,
        logs = logs,
        familyMembers = familyMembers,
        width = 1240,
        height = 1754,
        context = context
      )
    }
  }

  /**
   * Renders a Portrait A4 (1240 x 1754 px) Weekly Body Care Ritual, Step Checklist & Dermatology Guide Chart Bitmap.
   */
  fun renderBodyCareRitualChartBitmap(
    householdName: String,
    anchorDate: String,
    routines: List<BodyCareRoutine>,
    products: List<BodyCareProduct>,
    logs: List<BodyCareLog>,
    familyMembers: List<FamilyMember>,
    width: Int = 1240,
    height: Int = 1754,
    context: Context? = null
  ): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val branding = resolveBranding(context)
    val (bannerColor, subColor) = resolveSpaceBannerColors("BODY_CARE")
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = bannerColor
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(48f, 36f, width - 48f, 156f), 16f, 16f, headerPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 32f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = subColor
      textSize = 18.5f
    }
    val logoShift = drawBannerBrandLogoIfPresent(canvas, branding, cx = 108f, cy = 96f, radius = 38f, context = context)
    val headerTextX = 76f + logoShift
    val refillDueCount = products.count { WardrobeBodyCareEngine.productNeedsRefill(it, anchorDate) }
    val allGuides = (routines.flatMap { it.attachments } + products.flatMap { it.attachments }).distinctBy { it.title }
    canvas.drawText(
      "${branding.effectiveAppName.uppercase(Locale.US)} — BODY CARE WEEKLY RITUAL & SKIN-CYCLING CHART",
      headerTextX,
      88f,
      titlePaint
    )
    canvas.drawText(
      "Portrait A4 • Space-Only Report (Body Care) • Household: $householdName • Routines: ${routines.size} • Shelf Refills Due: $refillDueCount • $anchorDate",
      headerTextX,
      126f,
      subPaint
    )

    val left = 48f
    val right = width - 48f
    var curY = 176f

    val sectionBannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CCFBF1")
      style = Paint.Style.FILL
    }
    val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#115E59")
      textSize = 20f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 17.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#334155")
      textSize = 15f
    }
    val warnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#B45309")
      textSize = 14.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CBD5E1")
      style = Paint.Style.STROKE
      strokeWidth = 1.6f
    }

    val groupedByPeriod = WardrobeBodyCareEngine.groupRoutinesByPeriod(routines)
    for (period in BodyCarePeriod.entries) {
      val list = groupedByPeriod[period].orEmpty()
      if (list.isEmpty()) continue
      if (curY > height - 340f) break

      canvas.drawRoundRect(RectF(left, curY, right, curY + 42f), 8f, 8f, sectionBannerPaint)
      canvas.drawText(
        "${period.displayName.uppercase(Locale.US)} RITUALS  (${list.size} Routine${if (list.size == 1) "" else "s"} • Default Time ${period.defaultTime})",
        left + 16f,
        curY + 28f,
        sectionTitlePaint
      )
      curY += 48f

      list.forEach { routine ->
        if (curY <= height - 220f) {
          val steps = routine.resolvedStepItems
          val cardH = (62f + (steps.take(4).size * 24f)).coerceAtMost(165f)
          canvas.drawRoundRect(RectF(left, curY, right, curY + cardH), 8f, 8f, borderPaint)
          val scheduleLabel = if (routine.daysOfWeek.isEmpty()) "Daily (MON-SUN)" else routine.daysOfWeek.joinToString(", ")
          val cyclingSuffix = if (routine.skinCyclingTag.isNotBlank()) "  •  [${routine.skinCyclingTag}]" else ""
          canvas.drawText(
            "${routine.title}  —  ${routine.memberName}  •  $scheduleLabel @ ${routine.reminderTime}  (${routine.estimatedDurationMinutes}m • Streak ${routine.streakDays}d)$cyclingSuffix",
            left + 16f,
            curY + 24f,
            boldPaint
          )
          var stepY = curY + 48f
          steps.take(4).forEachIndexed { idx, step ->
            val check = if (step.isCompleted) "[x]" else "[ ]"
            val prodNote = if (step.linkedProductName.isNotBlank()) " -> Shelf: ${step.linkedProductName}" else ""
            val waitNote = if (step.waitSeconds > 0) " (${step.waitSeconds}s timer)" else ""
            val ingNote = if (step.ingredientNote.isNotBlank()) " • ${step.ingredientNote}" else ""
            canvas.drawText(
              "   $check Step ${idx + 1}: ${step.title}$prodNote$waitNote$ingNote",
              left + 16f,
              stepY,
              bodyPaint
            )
            stepY += 23f
          }
          curY += cardH + 10f
        }
      }
      curY += 8f
    }

    // Dermatology & Active Ingredient Safety Vault summary block
    if (allGuides.isNotEmpty() && curY <= height - 240f) {
      canvas.drawRoundRect(RectF(left, curY, right, curY + 42f), 8f, 8f, sectionBannerPaint)
      canvas.drawText(
        "DERMATOLOGY NOTES, INGREDIENT LAYERING GUIDES & SAFETY RECORDS (${allGuides.size})",
        left + 16f,
        curY + 28f,
        sectionTitlePaint
      )
      curY += 48f

      allGuides.take(4).forEach { guide ->
        if (curY <= height - 90f) {
          val h = 64f
          canvas.drawRoundRect(RectF(left, curY, right, curY + h), 6f, 6f, borderPaint)
          canvas.drawText(
            "[${guide.type.shortBadge}] ${guide.title}  •  Source: ${guide.sourceOrDoctor.ifBlank { "Household Guide" }}",
            left + 16f,
            curY + 23f,
            boldPaint
          )
          val conflictLine = if (guide.conflictWarning.isNotBlank()) {
            "Safety / Conflict Note: ${guide.conflictWarning}"
          } else {
            guide.summaryNotes.replace("\n", " • ")
          }
          canvas.drawText(
            conflictLine.take(115),
            left + 16f,
            curY + 46f,
            warnPaint
          )
          curY += h + 8f
        }
      }
    }

    // Recent Diary & Refill footer summary
    if (curY <= height - 80f) {
      val recentLogsText = if (logs.isEmpty()) {
        "Recent Ritual Completions: No completions logged yet."
      } else {
        "Recent Ritual Completions: " + logs.take(3).joinToString("  |  ") {
          "${it.dateString}: ${it.routineTitle} (${it.memberName} • ${it.skinFeel.badgeLabel})"
        }
      }
      canvas.drawText(recentLogsText.take(125), left + 8f, height - 42f, bodyPaint)
    }

    return bmp
  }
}


