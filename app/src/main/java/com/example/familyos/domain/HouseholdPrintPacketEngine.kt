package com.example.familyos.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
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
import com.example.familyos.model.HouseholdPrintDataSnapshot
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.PrintInkMode
import com.example.familyos.model.PrintRenderOptions
import com.example.familyos.model.PrintableSheetType
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Unified Multi-Page Household Print Packet Engine.
 * Combines all 7 new FamilyOS print sheets with existing Kitchen, Chore, Body Care, and Recipe Card
 * renderers into a single composable pipeline supporting:
 * - Portrait A4 and US Letter page dimensions
 * - Full Color and Ink-Saver Monochrome rendering
 * - Live scaled preview bitmaps for the Print Center & Quick Print sheets
 * - Direct Android PrintManager multi-page printing
 * - Zero-permission FileProvider multi-page PDF sharing (WhatsApp, Email, Drive, Messages)
 */
object HouseholdPrintPacketEngine {

  /**
   * Computes a concise, live status badge describing what data will appear on a given sheet.
   */
  fun summarizeSheetContent(
    sheet: PrintableSheetType,
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions
  ): String = when (sheet) {
    PrintableSheetType.RELATIONSHIPS_DATES_CALENDAR -> {
      val inWindow = snapshot.upcomingRelationshipDates.count { it.daysUntil <= options.dateWindowDays }
      if (inWindow > 0) "$inWindow upcoming dates" else "Blank write-in ready"
    }
    PrintableSheetType.GIFT_BUDGET_ALLOCATION -> {
      val eligible = snapshot.giftBudgetPlan.allocations.count { it.giftEligible }
      val total = CareOutreachHelper.formatGiftAmount(snapshot.giftBudgetPlan.annualBudgetCents, snapshot.currencySymbol)
      if (eligible > 0) "$eligible recipients • $total/yr" else "$total budget • write-in ready"
    }
    PrintableSheetType.EMERGENCY_EXTERNAL_CONTACTS -> {
      val visible = snapshot.externalContacts.filter { !it.isDeleted && (options.includePrivateNotes || !it.isPrivate) }
      val emergency = visible.count { it.isEmergencyContact }
      if (visible.isNotEmpty()) "${visible.size} contacts • $emergency emergency" else "Fridge write-in ready"
    }
    PrintableSheetType.FAMILY_CALENDAR_NOTES -> {
      val evCount = snapshot.calendarEvents.size
      val noteCount = snapshot.householdNotes.count { !it.completed }
      if (evCount > 0 || noteCount > 0) "$evCount events • $noteCount open notes" else "Blank calendar ready"
    }
    PrintableSheetType.HOME_MAINTENANCE_CHECKLIST -> {
      val open = snapshot.maintenanceTasks.count { it.status != MaintenanceTaskStatus.COMPLETED }
      val logs = snapshot.maintenanceServiceLogs.size
      if (open > 0 || logs > 0) "$open open tasks • $logs logs" else "Blank checklist ready"
    }
    PrintableSheetType.WARDROBE_OUTFITS_CAPSULE -> {
      val outfits = snapshot.outfitPlans.count { options.includePrivateNotes || !it.isPrivate }
      val caps = snapshot.wardrobeCapsules.count { options.includePrivateNotes || !it.isPrivate }
      if (outfits > 0 || caps > 0) "$outfits outfits • $caps capsules" else "Blank outfit grid ready"
    }
    PrintableSheetType.HOUSEHOLD_BUDGET_SUMMARY -> {
      val monthly = CareOutreachHelper.formatGiftAmount(snapshot.foodBudget.monthlyBudgetCents, snapshot.currencySymbol)
      "$monthly/mo food + gifts"
    }
    PrintableSheetType.WEEKLY_MEAL_SCHEDULE -> {
      if (snapshot.plannedMeals.isNotEmpty()) "${snapshot.plannedMeals.size} meals planned" else "Blank 7-day grid"
    }
    PrintableSheetType.MONTHLY_MEAL_SCHEDULE -> {
      if (snapshot.plannedMeals.isNotEmpty()) "${snapshot.plannedMeals.size} planned slots" else "Blank 28-day grid"
    }
    PrintableSheetType.SHOPPING_LIST -> {
      val needed = snapshot.groceryItems.count { !it.isPurchased }
      if (needed > 0) "$needed items needed" else "All stocked + write-in"
    }
    PrintableSheetType.KITCHEN_INVENTORY -> {
      if (snapshot.inventoryItems.isNotEmpty()) "${snapshot.inventoryItems.size} pantry items" else "Empty pantry table"
    }
    PrintableSheetType.WEEKLY_CHORE_CHART -> {
      val active = snapshot.chores.count { !it.isDeleted }
      if (active > 0) "$active active chores" else "Blank chore grid"
    }
    PrintableSheetType.BODY_CARE_RITUALS -> {
      val routines = snapshot.bodyCareRoutines.count { options.includePrivateNotes || !it.isPrivate }
      if (routines > 0) "$routines routines" else "Blank ritual chart"
    }
    PrintableSheetType.RECIPE_BOOK_CARDS -> {
      val count = RecipeCardPrinter.filterAvailableUniqueRecipes(snapshot.recipes).size
      if (count > 0) "$count recipe cards" else "No recipes yet"
    }
    PrintableSheetType.HOME_LIBRARY_CATALOG -> {
      val books = snapshot.libraryBooks.count { options.includePrivateNotes || !it.isPrivate }
      val lent = snapshot.libraryBooks.count { it.isLentOut }
      if (books > 0) "$books books • $lent lent out" else "Blank catalog ready"
    }
    PrintableSheetType.STUDY_GROWTH_PLANNER -> {
      val goals = snapshot.growthGoals.count { options.includePrivateNotes || !it.isPrivate }
      val areas = snapshot.studyAreas.size
      if (goals > 0 || areas > 0) "$goals goals • $areas study areas" else "Blank study planner ready"
    }
    PrintableSheetType.HOUSEHOLD_CHECKLISTS -> {
      val visible = snapshot.checklists.filter {
        !it.isTemplate && !it.archived && (options.includePrivateNotes || !it.privateItem)
      }
      val totalItems = visible.sumOf { it.totalItemCount }
      if (visible.isNotEmpty()) "${visible.size} checklists • $totalItems items" else "Blank checklist sheet ready"
    }
    PrintableSheetType.GOALS_PROJECTS_ROADMAP -> {
      val visGoals = snapshot.householdGoals.count { !it.archived && (options.includePrivateNotes || !it.privateItem) }
      val visProjs = snapshot.goalProjects.count {
        it.status != com.example.familyos.model.ProjectStatus.ARCHIVED && (options.includePrivateNotes || !it.privateItem)
      }
      if (visGoals > 0 || visProjs > 0) "$visGoals goals • $visProjs projects" else "Blank roadmap ready"
    }
    PrintableSheetType.HOUSEHOLD_ROUTINES -> {
      val visible = snapshot.routines.filter {
        !it.isTemplate && !it.archived && (options.includePrivateNotes || !it.privateItem)
      }
      val totalSteps = visible.sumOf { it.totalStepCount }
      if (visible.isNotEmpty()) "${visible.size} routines • $totalSteps steps" else "Blank routine schedule ready"
    }
    PrintableSheetType.FINANCE_CASHFLOW_CONTINUITY -> {
      val visLocs = snapshot.moneyLocations.filter {
        it.scope == com.example.familyos.model.FinanceScope.FAMILY_SHARED || options.includePrivateNotes
      }
      if (visLocs.isNotEmpty() || snapshot.coupleMilestones.isNotEmpty()) {
        "${visLocs.size} accounts • ${snapshot.coupleMilestones.size} milestones"
      } else "Blank continuity kit ready"
    }
    PrintableSheetType.BILLS_CARDS_SCHEDULE -> {
      val bills = snapshot.recurringExpenses.count {
        it.scope == com.example.familyos.model.FinanceScope.FAMILY_SHARED || options.includePrivateNotes
      }
      val cards = snapshot.creditCards.count {
        it.scope == com.example.familyos.model.FinanceScope.FAMILY_SHARED || options.includePrivateNotes
      }
      if (bills > 0 || cards > 0) "$bills bills • $cards cards" else "Blank bills schedule ready"
    }
    PrintableSheetType.HOME_BANK_JARS_LEDGER -> {
      val jars = snapshot.homeBankAccounts.size
      val pending = snapshot.homeBankTransferRequests.count {
        it.status == com.example.familyos.model.TransferRequestStatus.PENDING_REAL_ACTION ||
          it.status == com.example.familyos.model.TransferRequestStatus.MARKED_PAID
      }
      if (jars > 0) "$jars jars • $pending open requests" else "Blank Home Bank ledger ready"
    }
  }

  /**
   * Indicates whether a sheet currently has little or no live data and will emphasize blank write-in rows.
   */
  fun isSheetSparse(
    sheet: PrintableSheetType,
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions
  ): Boolean = when (sheet) {
    PrintableSheetType.RELATIONSHIPS_DATES_CALENDAR ->
      snapshot.upcomingRelationshipDates.none { it.daysUntil <= options.dateWindowDays }
    PrintableSheetType.GIFT_BUDGET_ALLOCATION ->
      snapshot.giftBudgetPlan.allocations.none { it.giftEligible }
    PrintableSheetType.EMERGENCY_EXTERNAL_CONTACTS ->
      snapshot.externalContacts.none { !it.isDeleted && (options.includePrivateNotes || !it.isPrivate) }
    PrintableSheetType.FAMILY_CALENDAR_NOTES ->
      snapshot.calendarEvents.isEmpty() && snapshot.householdNotes.isEmpty()
    PrintableSheetType.HOME_MAINTENANCE_CHECKLIST ->
      snapshot.maintenanceTasks.isEmpty() && snapshot.maintenanceServiceLogs.isEmpty()
    PrintableSheetType.WARDROBE_OUTFITS_CAPSULE ->
      snapshot.outfitPlans.isEmpty() && snapshot.wardrobeCapsules.isEmpty()
    PrintableSheetType.SHOPPING_LIST ->
      snapshot.groceryItems.none { !it.isPurchased }
    PrintableSheetType.KITCHEN_INVENTORY ->
      snapshot.inventoryItems.isEmpty()
    PrintableSheetType.WEEKLY_CHORE_CHART ->
      snapshot.chores.none { !it.isDeleted }
    PrintableSheetType.BODY_CARE_RITUALS ->
      snapshot.bodyCareRoutines.isEmpty()
    PrintableSheetType.RECIPE_BOOK_CARDS ->
      RecipeCardPrinter.filterAvailableUniqueRecipes(snapshot.recipes).isEmpty()
    PrintableSheetType.HOME_LIBRARY_CATALOG ->
      snapshot.libraryBooks.none { options.includePrivateNotes || !it.isPrivate }
    PrintableSheetType.STUDY_GROWTH_PLANNER ->
      snapshot.growthGoals.none { options.includePrivateNotes || !it.isPrivate } && snapshot.studyAreas.isEmpty()
    PrintableSheetType.HOUSEHOLD_CHECKLISTS ->
      snapshot.checklists.none { !it.isTemplate && !it.archived && (options.includePrivateNotes || !it.privateItem) }
    PrintableSheetType.GOALS_PROJECTS_ROADMAP ->
      snapshot.householdGoals.none { !it.archived && (options.includePrivateNotes || !it.privateItem) } &&
        snapshot.goalProjects.none {
          it.status != com.example.familyos.model.ProjectStatus.ARCHIVED && (options.includePrivateNotes || !it.privateItem)
        }
    PrintableSheetType.HOUSEHOLD_ROUTINES ->
      snapshot.routines.none { !it.isTemplate && !it.archived && (options.includePrivateNotes || !it.privateItem) }
    PrintableSheetType.FINANCE_CASHFLOW_CONTINUITY ->
      snapshot.moneyLocations.none { it.scope == com.example.familyos.model.FinanceScope.FAMILY_SHARED || options.includePrivateNotes } &&
        snapshot.coupleMilestones.isEmpty()
    PrintableSheetType.BILLS_CARDS_SCHEDULE ->
      snapshot.recurringExpenses.none { it.scope == com.example.familyos.model.FinanceScope.FAMILY_SHARED || options.includePrivateNotes } &&
        snapshot.creditCards.none { it.scope == com.example.familyos.model.FinanceScope.FAMILY_SHARED || options.includePrivateNotes }
    PrintableSheetType.HOME_BANK_JARS_LEDGER ->
      snapshot.homeBankAccounts.isEmpty()
    else -> false
  }

  /**
   * Renders a single printable sheet into a Bitmap sized for [options.paperSize] (optionally scaled down
   * via [scale] for lightweight UI thumbnails).
   */
  fun renderSheetBitmap(
    sheet: PrintableSheetType,
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions,
    pageNumber: Int = 1,
    totalPages: Int = 1,
    scale: Float = 1.0f,
    context: Context? = null
  ): Bitmap {
    val fullW = options.paperSize.renderWidthPx
    val fullH = options.paperSize.renderHeightPx
    val anchor = snapshot.anchorDate.ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    val fullBitmap: Bitmap = when (sheet) {
      PrintableSheetType.RELATIONSHIPS_DATES_CALENDAR ->
        HouseholdPrintSheetRenderers.renderRelationshipsDatesBitmap(snapshot, options, fullW, fullH, pageNumber, totalPages, context)
      PrintableSheetType.GIFT_BUDGET_ALLOCATION ->
        HouseholdPrintSheetRenderers.renderGiftBudgetAllocationBitmap(snapshot, options, fullW, fullH, pageNumber, totalPages, context)
      PrintableSheetType.EMERGENCY_EXTERNAL_CONTACTS ->
        HouseholdPrintSheetRenderers.renderEmergencyContactsBitmap(snapshot, options, fullW, fullH, pageNumber, totalPages, context)
      PrintableSheetType.FAMILY_CALENDAR_NOTES ->
        HouseholdPrintSheetRenderers.renderFamilyCalendarNotesBitmap(snapshot, options, fullW, fullH, pageNumber, totalPages, context)
      PrintableSheetType.HOME_MAINTENANCE_CHECKLIST ->
        HouseholdPrintSheetRenderers.renderHomeMaintenanceBitmap(snapshot, options, fullW, fullH, pageNumber, totalPages, context)
      PrintableSheetType.WARDROBE_OUTFITS_CAPSULE ->
        HouseholdPrintSheetRenderers.renderWardrobeOutfitsCapsuleBitmap(snapshot, options, fullW, fullH, pageNumber, totalPages, context)
      PrintableSheetType.HOUSEHOLD_BUDGET_SUMMARY ->
        HouseholdPrintSheetRenderers.renderHouseholdBudgetSummaryBitmap(snapshot, options, fullW, fullH, pageNumber, totalPages, context)
      PrintableSheetType.HOME_LIBRARY_CATALOG ->
        HouseholdPrintSheetRenderers.renderHomeLibraryCatalogBitmap(snapshot, options, fullW, fullH, pageNumber, totalPages, context)
      PrintableSheetType.STUDY_GROWTH_PLANNER ->
        HouseholdPrintSheetRenderers.renderStudyGrowthPlannerBitmap(snapshot, options, fullW, fullH, pageNumber, totalPages, context)
      PrintableSheetType.HOUSEHOLD_CHECKLISTS ->
        HouseholdPrintSheetRenderers.renderHouseholdChecklistsBitmap(snapshot, options, fullW, fullH, pageNumber, totalPages, context)
      PrintableSheetType.GOALS_PROJECTS_ROADMAP ->
        HouseholdPrintSheetRenderers.renderGoalsProjectsRoadmapBitmap(snapshot, options, fullW, fullH, pageNumber, totalPages, context)
      PrintableSheetType.HOUSEHOLD_ROUTINES ->
        HouseholdPrintSheetRenderers.renderHouseholdRoutinesBitmap(snapshot, options, fullW, fullH, pageNumber, totalPages, context)
      PrintableSheetType.FINANCE_CASHFLOW_CONTINUITY ->
        HouseholdPrintSheetRenderers.renderFinanceContinuityBitmap(snapshot, options, fullW, fullH, pageNumber, totalPages, context)
      PrintableSheetType.BILLS_CARDS_SCHEDULE ->
        HouseholdPrintSheetRenderers.renderBillsAndCardsBitmap(snapshot, options, fullW, fullH, pageNumber, totalPages, context)
      PrintableSheetType.HOME_BANK_JARS_LEDGER ->
        HouseholdPrintSheetRenderers.renderHomeBankLedgerBitmap(snapshot, options, fullW, fullH, pageNumber, totalPages, context)

      // Unified adapters for existing FamilyOS renderers
      PrintableSheetType.WEEKLY_MEAL_SCHEDULE -> wrapLegacySheet(
        raw = FamilyDocumentPrinter.renderWeeklyScheduleBitmap(
          anchorDate = anchor,
          plannedMeals = snapshot.plannedMeals,
          recipes = snapshot.recipes,
          familyMembers = snapshot.familyMembers,
          width = fullW,
          height = fullH,
          context = context
        ),
        snapshot = snapshot,
        options = options,
        pageNumber = pageNumber,
        totalPages = totalPages
      )
      PrintableSheetType.MONTHLY_MEAL_SCHEDULE -> wrapLegacySheet(
        raw = FamilyDocumentPrinter.renderMonthlyScheduleBitmap(
          anchorDate = anchor,
          plannedMeals = snapshot.plannedMeals,
          recipes = snapshot.recipes,
          familyMembers = snapshot.familyMembers,
          width = fullW,
          height = fullH,
          context = context
        ),
        snapshot = snapshot,
        options = options,
        pageNumber = pageNumber,
        totalPages = totalPages
      )
      PrintableSheetType.SHOPPING_LIST -> wrapLegacySheet(
        raw = FamilyDocumentPrinter.renderShoppingListBitmap(
          groceryItems = snapshot.groceryItems.filter { !it.isPurchased }.ifEmpty { snapshot.groceryItems },
          filterTitle = "Needed Household Items",
          householdName = snapshot.householdName,
          width = fullW,
          height = fullH,
          context = context
        ),
        snapshot = snapshot,
        options = options,
        pageNumber = pageNumber,
        totalPages = totalPages
      )
      PrintableSheetType.KITCHEN_INVENTORY -> wrapLegacySheet(
        raw = FamilyDocumentPrinter.renderInventoryTableBitmap(
          inventory = snapshot.inventoryItems,
          locationFilterName = "All Kitchen Storage Locations",
          width = fullW,
          height = fullH,
          context = context
        ),
        snapshot = snapshot,
        options = options,
        pageNumber = pageNumber,
        totalPages = totalPages
      )
      PrintableSheetType.WEEKLY_CHORE_CHART -> wrapLegacySheet(
        raw = FamilyDocumentPrinter.renderWeeklyChoreChartBitmap(
          householdName = snapshot.householdName,
          anchorDate = anchor,
          chores = snapshot.chores.filter { !it.isDeleted },
          familyMembers = snapshot.familyMembers,
          memberStats = snapshot.memberChoreStats,
          supplies = snapshot.choreSupplies,
          width = fullW,
          height = fullH,
          context = context
        ),
        snapshot = snapshot,
        options = options,
        pageNumber = pageNumber,
        totalPages = totalPages
      )
      PrintableSheetType.BODY_CARE_RITUALS -> wrapLegacySheet(
        raw = FamilyDocumentPrinter.renderBodyCareRitualChartBitmap(
          householdName = snapshot.householdName,
          anchorDate = anchor,
          routines = snapshot.bodyCareRoutines.filter { options.includePrivateNotes || !it.isPrivate },
          products = snapshot.bodyCareProducts.filter { options.includePrivateNotes || !it.isPrivate },
          logs = snapshot.bodyCareLogs,
          familyMembers = snapshot.familyMembers,
          width = fullW,
          height = fullH,
          context = context
        ),
        snapshot = snapshot,
        options = options,
        pageNumber = pageNumber,
        totalPages = totalPages
      )
      PrintableSheetType.RECIPE_BOOK_CARDS -> {
        val raw = if (context != null) {
          RecipeCardPrinter.renderPortraitA4CardSheetBitmap(
            context = context,
            recipes = snapshot.recipes,
            monogram = snapshot.appBranding.monogramInitials,
            fillInDetails = true,
            width = fullW,
            height = fullH
          )
        } else {
          Bitmap.createBitmap(fullW, fullH, Bitmap.Config.ARGB_8888).apply {
            Canvas(this).drawColor(Color.WHITE)
          }
        }
        wrapLegacySheet(raw, snapshot, options, pageNumber, totalPages)
      }
    }

    if (scale >= 0.99f) return fullBitmap
    val targetW = (fullW * scale).toInt().coerceAtLeast(240)
    val targetH = (fullH * scale).toInt().coerceAtLeast(320)
    val scaled = Bitmap.createScaledBitmap(fullBitmap, targetW, targetH, true)
    if (scaled !== fullBitmap && !fullBitmap.isRecycled) {
      fullBitmap.recycle()
    }
    return scaled
  }

  /**
   * Applies Ink-Saver high-contrast lightening + grayscale to legacy full-color sheets when Ink-Saver is active,
   * and overlays a subtle page indicator pill when part of a multi-page packet.
   */
  private fun wrapLegacySheet(
    raw: Bitmap,
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions,
    pageNumber: Int,
    totalPages: Int
  ): Bitmap {
    val needsInkFilter = options.inkMode == PrintInkMode.INK_SAVER
    val needsPageBadge = totalPages > 1
    if (!needsInkFilter && !needsPageBadge) return raw

    val out = Bitmap.createBitmap(raw.width, raw.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    canvas.drawColor(Color.WHITE)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    if (needsInkFilter) {
      // Desaturate and lift dark fills slightly so printed pages save ink while preserving sharp text
      val saturationMatrix = ColorMatrix().apply { setSaturation(0f) }
      val liftMatrix = ColorMatrix(
        floatArrayOf(
          1.15f, 0f, 0f, 0f, 22f,
          0f, 1.15f, 0f, 0f, 22f,
          0f, 0f, 1.15f, 0f, 22f,
          0f, 0f, 0f, 1f, 0f
        )
      )
      saturationMatrix.postConcat(liftMatrix)
      paint.colorFilter = ColorMatrixColorFilter(saturationMatrix)
    }
    canvas.drawBitmap(raw, 0f, 0f, paint)
    if (!raw.isRecycled) raw.recycle()

    if (needsPageBadge) {
      val badgeW = 152f
      val badgeH = 30f
      val rect = RectF(out.width - badgeW - 44f, out.height - badgeH - 18f, out.width - 44f, out.height - 18f)
      val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
      val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CBD5E1")
        style = Paint.Style.STROKE
        strokeWidth = 1.4f
      }
      val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#334155")
        textSize = 14f
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
      }
      canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
      canvas.drawRoundRect(rect, 8f, 8f, strokePaint)
      canvas.drawText("Page $pageNumber of $totalPages", rect.centerX(), rect.centerY() + 5f, txtPaint)
    }
    return out
  }

  /**
   * Renders every requested sheet in a multi-page household packet in order with sequential
   * `Page X of Y` footers. Caller is responsible for recycling the returned [Bitmap] instances.
   */
  fun renderPacketPages(
    sheets: List<PrintableSheetType>,
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions,
    scale: Float = 1.0f,
    context: Context? = null
  ): List<Bitmap> {
    if (sheets.isEmpty()) return emptyList()
    val total = sheets.size
    return sheets.mapIndexed { index, sheet ->
      renderSheetBitmap(
        sheet = sheet,
        snapshot = snapshot,
        options = options,
        pageNumber = index + 1,
        totalPages = total,
        scale = scale,
        context = context
      )
    }
  }

  /**
   * Builds a multi-page [PdfDocument] containing every requested [PrintableSheetType] in order.
   * Caller is responsible for closing the returned [PdfDocument].
   */
  fun buildMultiPagePdfDocument(
    sheets: List<PrintableSheetType>,
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions,
    context: Context? = null
  ): PdfDocument {
    val pdfDoc = PdfDocument()
    val pageW = options.paperSize.pdfWidthPts
    val pageH = options.paperSize.pdfHeightPts
    val total = sheets.size.coerceAtLeast(1)

    sheets.forEachIndexed { index, sheet ->
      val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create()
      val page = pdfDoc.startPage(pageInfo)
      val bmp = renderSheetBitmap(
        sheet = sheet,
        snapshot = snapshot,
        options = options,
        pageNumber = index + 1,
        totalPages = total,
        scale = 1.0f,
        context = context
      )
      val destRect = RectF(0f, 0f, pageW.toFloat(), pageH.toFloat())
      page.canvas.drawBitmap(bmp, null, destRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
      pdfDoc.finishPage(page)
      if (!bmp.isRecycled) bmp.recycle()
    }
    return pdfDoc
  }

  /**
   * Sends a multi-page household packet directly to Android's PrintManager.
   */
  fun printPacket(
    context: Context,
    packetTitle: String,
    sheets: List<PrintableSheetType>,
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions
  ): Boolean {
    if (sheets.isEmpty()) return false
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
    val cleanTitle = packetTitle.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifBlank { "Household_Packet" }
    val brandPrefix = snapshot.appBranding.effectiveAppName
      .replace(Regex("[^A-Za-z0-9]+"), "_")
      .trim('_')
      .ifBlank { "FamilyOS" }
    val today = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
    val jobName = "${brandPrefix}_${cleanTitle}_$today"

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
          .setPageCount(sheets.size)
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
          val total = sheets.size
          sheets.forEachIndexed { idx, sheet ->
            if (cancellationSignal?.isCanceled == true) {
              callback.onWriteCancelled()
              return
            }
            val page = doc.startPage(idx)
            val bmp = renderSheetBitmap(
              sheet = sheet,
              snapshot = snapshot,
              options = options,
              pageNumber = idx + 1,
              totalPages = total,
              scale = 1.0f,
              context = context
            )
            try {
              val canvas = page.canvas
              val destRect = RectF(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat())
              canvas.drawBitmap(bmp, null, destRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            } finally {
              if (!bmp.isRecycled) bmp.recycle()
              doc.finishPage(page)
            }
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
   * Renders a multi-page PDF packet to cache and returns its zero-permission FileProvider URI.
   */
  fun writePacketPdfToCacheUri(
    context: Context,
    packetTitle: String,
    sheets: List<PrintableSheetType>,
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions
  ): Result<android.net.Uri> = runCatching {
    require(sheets.isNotEmpty()) { "At least one printable sheet is required." }
    val pdfDoc = buildMultiPagePdfDocument(sheets, snapshot, options, context)
    val sharedDir = File(context.cacheDir, "shared_pdfs")
    if (!sharedDir.exists()) sharedDir.mkdirs()

    val brandPrefix = snapshot.appBranding.effectiveAppName
      .replace(Regex("[^A-Za-z0-9]+"), "_")
      .trim('_')
      .ifBlank { "FamilyOS" }
    val cleanTitle = packetTitle.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').take(32).ifBlank { "Print_Packet" }
    val today = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
    val pdfFile = File(sharedDir, "${brandPrefix}_${cleanTitle}_$today.pdf")

    try {
      FileOutputStream(pdfFile).use { out ->
        pdfDoc.writeTo(out)
      }
    } finally {
      pdfDoc.close()
    }

    FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      pdfFile
    )
  }

  /**
   * Writes a multi-page PDF packet to app cache and launches the zero-permission FileProvider Share Sheet.
   */
  fun sharePacketPdf(
    context: Context,
    packetTitle: String,
    sheets: List<PrintableSheetType>,
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions
  ): Boolean {
    if (sheets.isEmpty()) return false
    return runCatching {
      val contentUri = writePacketPdfToCacheUri(context, packetTitle, sheets, snapshot, options).getOrThrow()
      val modeLabel = options.inkMode.shortLabel
      val sizeLabel = options.paperSize.shortLabel
      val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, contentUri)
        putExtra(
          Intent.EXTRA_SUBJECT,
          "${snapshot.appBranding.effectiveAppName} — $packetTitle (${sheets.size} pages)"
        )
        putExtra(
          Intent.EXTRA_TEXT,
          "Attached is our ${sheets.size}-page $packetTitle ($sizeLabel, $modeLabel) from ${snapshot.appBranding.effectiveAppName} (${snapshot.householdName})."
        )
        clipData = android.content.ClipData.newUri(context.contentResolver, packetTitle, contentUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      val chooser = Intent.createChooser(shareIntent, "Share Household Printout PDF").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(chooser)
      true
    }.getOrDefault(false)
  }
}
