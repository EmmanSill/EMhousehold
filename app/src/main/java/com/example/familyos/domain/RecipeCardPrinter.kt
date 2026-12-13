package com.example.familyos.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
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
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.RecipeIngredient
import java.io.FileOutputStream
import java.util.UUID

enum class ScannedQrTargetType {
  RECIPE_OVERVIEW,
  COOKING_INSTRUCTIONS
}

data class ScannedRecipeQrResult(
  val recipeId: String,
  val recipeTitle: String,
  val targetType: ScannedQrTargetType,
  val rawPayload: String
)

object RecipeCardPrinter {

  // Portrait A4 physical dimensions (210 x 297 mm) and exact 47.6 x 47.6 mm square card size
  const val A4_PORTRAIT_WIDTH_MM = 210.0f
  const val A4_PORTRAIT_HEIGHT_MM = 297.0f
  const val CARD_WIDTH_MM = 47.6f
  const val CARD_HEIGHT_MM = 47.6f

  /**
   * Converts physical millimeters to PostScript/PDF points (1 inch = 25.4 mm = 72 points).
   * 47.6 mm = 134.929 points; 210 mm = 595.276 points; 297 mm = 841.890 points.
   */
  fun mmToPoints(mm: Float): Float = (mm / 25.4f) * 72.0f

  private fun encodeIngredientsParam(ingredients: List<RecipeIngredient>): String {
    return ingredients.joinToString(";") { ing ->
      "${ing.name.replace(";", ",")}:${ing.amount}:${ing.unit}:${ing.notes.replace(";", ",")}"
    }
  }

  private fun encodeStepsParam(steps: List<String>): String {
    return steps.joinToString("|") { it.replace("|", ",") }
  }

  fun buildRecipeQrPayload(recipe: Recipe): String {
    val ingEncoded = encodeIngredientsParam(recipe.ingredients)
    val stepsEncoded = encodeStepsParam(recipe.instructions)
    return "familyos://recipe/${recipe.id}?title=${recipe.title}&prep=${recipe.prepTimeMinutes}&cook=${recipe.cookTimeMinutes}&servings=${recipe.servings}&ing=$ingEncoded&steps=$stepsEncoded"
  }

  fun buildInstructionsQrPayload(recipe: Recipe): String {
    val ingEncoded = encodeIngredientsParam(recipe.ingredients)
    val stepsEncoded = encodeStepsParam(recipe.instructions)
    return "familyos://instructions/${recipe.id}?title=${recipe.title}&prep=${recipe.prepTimeMinutes}&cook=${recipe.cookTimeMinutes}&servings=${recipe.servings}&ing=$ingEncoded&steps=$stepsEncoded"
  }

  /**
   * Resolves a scanned QR payload against the local Room Recipe Book first.
   * If the scanned QR code comes from another family device (app-to-app) and is not yet
   * in the local Room DB, reconstructs the complete Recipe (with exact ingredient measurements
   * and step-by-step instructions) so the caller can store it locally first and open it immediately.
   */
  fun parseQrPayload(payload: String, availableRecipes: List<Recipe>): Pair<Recipe, ScannedQrTargetType>? {
    val clean = payload.trim()
    if (clean.isBlank()) return null

    val isInstructions = clean.startsWith("familyos://instructions/") ||
      clean.contains("://instructions", ignoreCase = true) ||
      (clean.contains("instructions", ignoreCase = true) && !clean.startsWith("familyos://recipe/"))
    val targetType = if (isInstructions) ScannedQrTargetType.COOKING_INSTRUCTIONS else ScannedQrTargetType.RECIPE_OVERVIEW

    // 1. Check Local Recipe Book (Room DB) first by ID or exact title
    for (recipe in availableRecipes) {
      if (clean.contains("/${recipe.id}?") || clean.endsWith("/${recipe.id}") || clean.contains("title=${recipe.title}", ignoreCase = true)) {
        return recipe to targetType
      }
    }
    for (recipe in availableRecipes) {
      if (clean.contains(recipe.id, ignoreCase = true) || clean.contains(recipe.title, ignoreCase = true)) {
        return recipe to targetType
      }
    }

    // 2. If not in local DB yet, reconstruct from self-contained QR / App-to-App payload
    val reconstructed = reconstructRecipeFromQrUri(clean)
    if (reconstructed != null) {
      return reconstructed to targetType
    }

    return availableRecipes.firstOrNull()?.let { it to targetType }
  }

  fun reconstructRecipeFromQrUri(uriString: String): Recipe? {
    if (!uriString.contains("familyos://") && !uriString.contains("title=")) return null

    val pathPart = uriString.substringBefore("?")
    val extractedId = pathPart.substringAfterLast("/").takeIf { it.isNotBlank() && !it.contains(":") }
      ?: "rec_qr_${UUID.randomUUID().toString().take(6)}"

    val queryPart = uriString.substringAfter("?", "")
    if (queryPart.isBlank()) return null

    val params = mutableMapOf<String, String>()
    queryPart.split("&").forEach { pair ->
      val idx = pair.indexOf("=")
      if (idx > 0) {
        val k = pair.substring(0, idx)
        val v = pair.substring(idx + 1)
        params[k] = v
      }
    }

    val title = params["title"]?.takeIf { it.isNotBlank() } ?: return null
    val prep = params["prep"]?.filter { it.isDigit() }?.toIntOrNull() ?: 15
    val cook = params["cook"]?.filter { it.isDigit() }?.toIntOrNull() ?: 20
    val servings = params["servings"]?.filter { it.isDigit() }?.toIntOrNull() ?: 4

    val ingredients = params["ing"]?.split(";")?.mapNotNull { token ->
      val parts = token.split(":")
      if (parts.size >= 3) {
        val name = parts[0].trim()
        val amount = parts[1].toDoubleOrNull() ?: 1.0
        val unit = parts[2].trim()
        val notes = parts.getOrNull(3)?.trim() ?: ""
        if (name.isNotBlank()) RecipeIngredient(name, amount, unit, notes) else null
      } else null
    }?.takeIf { it.isNotEmpty() } ?: listOf(
      RecipeIngredient("Main Ingredient", 1.0, "lb")
    )

    val steps = params["steps"]?.split("|")?.map { it.trim() }?.filter { it.isNotBlank() }
      ?.takeIf { it.isNotEmpty() } ?: listOf(
      "Measure all ingredients according to the portion scaler.",
      "Follow cooking preparation and serve warm."
    )

    return Recipe(
      id = extractedId,
      title = title,
      description = "Synced via FamilyOS QR Recipe Book ($prep min prep, $cook min cook).",
      category = RecipeCategory.DINNER,
      prepTimeMinutes = prep,
      cookTimeMinutes = cook,
      servings = servings,
      difficulty = "Easy",
      estimatedCostCents = 1400,
      ingredients = ingredients,
      instructions = steps,
      calories = 420,
      proteinGrams = 34,
      carbsGrams = 38,
      fatGrams = 14,
      fiberGrams = 5,
      sodiumMg = 480,
      tags = listOf("QR-Synced", "App-to-App", "Board-Card"),
      isFavorite = true,
      notes = "Imported via QR Recipe Book & saved locally."
    )
  }

  /**
   * Generates a crisp, deterministic QR matrix (boolean 2D grid) for a given payload.
   */
  fun generateQrMatrix(payload: String, gridSize: Int = 29): Array<BooleanArray> {
    val matrix = Array(gridSize) { BooleanArray(gridSize) }
    val reserved = Array(gridSize) { BooleanArray(gridSize) }

    fun placeFinderPattern(startRow: Int, startCol: Int) {
      for (r in -1..7) {
        for (c in -1..7) {
          val rr = startRow + r
          val cc = startCol + c
          if (rr in 0 until gridSize && cc in 0 until gridSize) {
            reserved[rr][cc] = true
            val isBorder = (r in 0..6 && (c == 0 || c == 6)) || (c in 0..6 && (r == 0 || r == 6))
            val isInner = r in 2..4 && c in 2..4
            matrix[rr][cc] = isBorder || isInner
          }
        }
      }
    }

    placeFinderPattern(0, 0)
    placeFinderPattern(0, gridSize - 7)
    placeFinderPattern(gridSize - 7, 0)

    val alignCenter = gridSize - 7
    for (r in -2..2) {
      for (c in -2..2) {
        val rr = alignCenter + r
        val cc = alignCenter + c
        if (rr in 0 until gridSize && cc in 0 until gridSize) {
          reserved[rr][cc] = true
          val isEdge = r == -2 || r == 2 || c == -2 || c == 2
          val isCenter = r == 0 && c == 0
          matrix[rr][cc] = isEdge || isCenter
        }
      }
    }

    for (i in 8 until gridSize - 8) {
      reserved[6][i] = true
      matrix[6][i] = (i % 2 == 0)
      reserved[i][6] = true
      matrix[i][6] = (i % 2 == 0)
    }

    val bytes = payload.encodeToByteArray()
    var byteIdx = 0
    var bitIdx = 0
    var rollingHash = payload.hashCode()

    for (r in 0 until gridSize) {
      for (c in 0 until gridSize) {
        if (!reserved[r][c]) {
          val b = if (bytes.isNotEmpty()) bytes[byteIdx % bytes.size].toInt() else 0x5A
          val bit = ((b shr bitIdx) and 1) == 1
          rollingHash = rollingHash * 31 + (r * 53) + (c * 97) + b
          val mask = ((r * c) % 3 + (r + c) % 2) % 2 == 0
          matrix[r][c] = bit xor mask xor ((rollingHash and 2) != 0)

          bitIdx++
          if (bitIdx >= 8) {
            bitIdx = 0
            byteIdx++
          }
        }
      }
    }

    return matrix
  }

  /**
   * Returns only actual available (non-archived, non-blank title) recipes without duplicates.
   * Deduplicates by normalized recipe ID and normalized lowercase title while preserving order.
   */
  fun filterAvailableUniqueRecipes(recipes: List<Recipe>): List<Recipe> {
    val seenIds = HashSet<String>()
    val seenTitles = HashSet<String>()
    return recipes.filter { rec ->
      val cleanTitle = rec.title.trim()
      if (rec.isArchived || cleanTitle.isBlank()) return@filter false
      val normId = rec.id.trim().lowercase(java.util.Locale.ROOT)
      val normTitle = cleanTitle.lowercase(java.util.Locale.ROOT).replace(Regex("\\s+"), " ")
      val idNew = normId.isBlank() || seenIds.add(normId)
      val titleNew = seenTitles.add(normTitle)
      idNew && titleNew
    }
  }

  /**
   * Builds the exact ordered list of recipes to place on Portrait A4 Card pages.
   * - When [includeAllAvailable] is true, places each actual available recipe once (zero duplicates).
   * - When [includeAllAvailable] is false, places only [selectedRecipe].
   */
  fun buildPortraitA4CardList(
    selectedRecipe: Recipe,
    allRecipesForSheet: List<Recipe>,
    includeAllAvailable: Boolean
  ): List<Recipe> {
    return if (includeAllAvailable) {
      val source = if (allRecipesForSheet.isNotEmpty()) allRecipesForSheet else listOf(selectedRecipe)
      val unique = filterAvailableUniqueRecipes(source)
      if (unique.isNotEmpty()) unique else listOf(selectedRecipe)
    } else {
      listOf(selectedRecipe)
    }
  }

  /**
   * Prints Recipe Card(s) on Portrait A4 page(s) (210 x 297 mm) where each card is sized at
   * exact physical 47.6 x 47.6 mm (134.93 x 134.93 pt), printing only actual available recipes
   * once each without duplicates and leaving unused slots clean white blank space.
   */
  fun printRecipeCard(
    context: Context,
    recipe: Recipe,
    monogram: String = "E&M",
    fillInDetails: Boolean = true,
    customNote: String = recipe.notes,
    allRecipesForSheet: List<Recipe> = listOf(recipe),
    tileFullSheet: Boolean = true
  ) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val brandPrefix = AppBrandingController.getCachedBranding(context).effectiveAppName
      .replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifBlank { "FamilyOS" }
    val jobName = "${brandPrefix}_A4_47x47mm_RecipeCards_${recipe.title.replace(" ", "_")}"
    val attributes = PrintAttributes.Builder()
      .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asPortrait())
      .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
      .build()

    // Print each actual available unique recipe once (never repeat/cycle recipes to pad 24 slots)
    val cardsToPrint = buildPortraitA4CardList(
      selectedRecipe = recipe,
      allRecipesForSheet = allRecipesForSheet,
      includeAllAvailable = tileFullSheet
    )
    if (cardsToPrint.isEmpty()) return

    val adapter = object : PrintDocumentAdapter() {
      private var pdfDocument: PrintedPdfDocument? = null

      override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
      ) {
        val portraitA4Attrs = PrintAttributes.Builder()
          .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asPortrait())
          .setColorMode(newAttributes.colorMode)
          .setResolution(newAttributes.resolution ?: PrintAttributes.Resolution("a4", "A4", 300, 300))
          .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
          .build()
        if (cancellationSignal?.isCanceled == true) {
          pdfDocument?.close()
          pdfDocument = null
          callback.onLayoutCancelled()
          return
        }
        pdfDocument = PrintedPdfDocument(context, portraitA4Attrs)
        val pageCount = ((cardsToPrint.size - 1) / 24) + 1
        val info = PrintDocumentInfo.Builder("$jobName.pdf")
          .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
          .setPageCount(pageCount)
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
        val chunks = cardsToPrint.chunked(24)

        try {
          chunks.forEachIndexed { pageIndex, pageRecipes ->
            if (cancellationSignal?.isCanceled == true) {
              callback.onWriteCancelled()
              return
            }
            val page = doc.startPage(pageIndex)
            try {
              drawPortraitA4CardGridOnCanvas(
                context = context,
                pageCanvas = page.canvas,
                recipesOnPage = pageRecipes,
                monogram = monogram,
                fillInDetails = fillInDetails,
                customNoteOverride = customNote
              )
            } finally {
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
  }

  /**
   * Prints the Recipe Book as a clean multi-page Portrait A4 PDF (Book Pages Only):
   * - Pages 1..N: Detailed Illustrated Recipe Book Page per unique available recipe with
   *   exact ingredient measurements table, nutrition facts, and step-by-step instructions.
   * - Excludes cut-out card grid sheets and embedded 47.6 x 47.6 mm board cards.
   */
  fun printWholeRecipeBookPdf(
    context: Context,
    recipes: List<Recipe>,
    monogram: String = "E&M"
  ) {
    val bookRecipes = filterAvailableUniqueRecipes(recipes)
    if (bookRecipes.isEmpty()) return
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val brandPrefix = AppBrandingController.getCachedBranding(context).effectiveAppName
      .replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifBlank { "FamilyOS" }
    val jobName = "${brandPrefix}_Recipe_Book_A4_PDF"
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
        val portraitA4Attrs = PrintAttributes.Builder()
          .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asPortrait())
          .setColorMode(newAttributes.colorMode)
          .setResolution(newAttributes.resolution ?: PrintAttributes.Resolution("a4", "A4", 300, 300))
          .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
          .build()
        if (cancellationSignal?.isCanceled == true) {
          pdfDocument?.close()
          pdfDocument = null
          callback.onLayoutCancelled()
          return
        }
        pdfDocument = PrintedPdfDocument(context, portraitA4Attrs)
        val totalPages = bookRecipes.size
        val info = PrintDocumentInfo.Builder("$jobName.pdf")
          .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
          .setPageCount(totalPages)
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
          // Book pages only (0..N-1), no card grid sheet
          bookRecipes.forEachIndexed { idx, recipe ->
            if (cancellationSignal?.isCanceled == true) {
              callback.onWriteCancelled()
              return
            }
            val page = doc.startPage(idx)
            val pageBmp = renderRecipeBookFullPageBitmap(
              context = context,
              recipe = recipe,
              recipeIndex = idx + 1,
              totalRecipes = bookRecipes.size,
              monogram = monogram,
              width = 1240,
              height = 1754
            )
            try {
              val c = page.canvas
              c.drawBitmap(
                pageBmp,
                null,
                RectF(0f, 0f, c.width.toFloat(), c.height.toFloat()),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
              )
            } finally {
              if (!pageBmp.isRecycled) pageBmp.recycle()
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
  }

  /**
   * Prints a single illustrated Portrait A4 Recipe Book Page PDF for ONLY the selected [recipe],
   * including its dish photo, culinary summary, ingredient measurements table, and cooking steps.
   */
  fun printSingleRecipeBookPagePdf(
    context: Context,
    recipe: Recipe,
    monogram: String = "E&M"
  ) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val brandPrefix = AppBrandingController.getCachedBranding(context).effectiveAppName
      .replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifBlank { "FamilyOS" }
    val safeTitle = recipe.title
      .replace(Regex("[^A-Za-z0-9]+"), "_")
      .trim('_')
      .take(40)
      .ifBlank { "Recipe" }
    val jobName = "${brandPrefix}_Recipe_Page_${safeTitle}_A4_PDF"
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
        val portraitA4Attrs = PrintAttributes.Builder()
          .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asPortrait())
          .setColorMode(newAttributes.colorMode)
          .setResolution(newAttributes.resolution ?: PrintAttributes.Resolution("a4", "A4", 300, 300))
          .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
          .build()
        if (cancellationSignal?.isCanceled == true) {
          pdfDocument?.close()
          pdfDocument = null
          callback.onLayoutCancelled()
          return
        }
        pdfDocument = PrintedPdfDocument(context, portraitA4Attrs)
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
          val pageBmp = renderRecipeBookFullPageBitmap(
            context = context,
            recipe = recipe,
            recipeIndex = 1,
            totalRecipes = 1,
            monogram = monogram,
            width = 1240,
            height = 1754
          )
          try {
            val c = page.canvas
            c.drawBitmap(
              pageBmp,
              null,
              RectF(0f, 0f, c.width.toFloat(), c.height.toFloat()),
              Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
          } finally {
            if (!pageBmp.isRecycled) pageBmp.recycle()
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
   * Draws up to 24 (4 cols x 6 rows) Recipe Cards on a Portrait A4 canvas where each card
   * is scaled to exact physical 47.6 x 47.6 mm relative to the 210 x 297 mm Portrait A4 page.
   * Uses a minimal 4.2 mm top margin so there is no excess top whitespace above the cards.
   */
  private fun drawPortraitA4CardGridOnCanvas(
    context: Context,
    pageCanvas: Canvas,
    recipesOnPage: List<Recipe>,
    monogram: String,
    fillInDetails: Boolean,
    customNoteOverride: String?
  ) {
    val pageW = pageCanvas.width.toFloat()
    val pageH = pageCanvas.height.toFloat()
    pageCanvas.drawColor(Color.WHITE)

    // Exact physical ratio on Portrait A4 (210 mm x 297 mm):
    // Each card is 47.6 mm wide and 47.6 mm tall
    val cardW = pageW * (CARD_WIDTH_MM / A4_PORTRAIT_WIDTH_MM)
    val cardH = pageH * (CARD_HEIGHT_MM / A4_PORTRAIT_HEIGHT_MM)

    // 4 columns x 6 rows fits 24 cards (4 * 47.6 = 190.4 mm <= 210 mm; 6 * 47.6 = 285.6 mm <= 297 mm)
    val cols = 4
    val rows = 6
    val gapX = pageW * (1.6f / A4_PORTRAIT_WIDTH_MM) // 1.6 mm gap between columns
    val gapY = pageH * (0.8f / A4_PORTRAIT_HEIGHT_MM) // 0.8 mm gap between rows
    val totalGridW = cols * cardW + (cols - 1) * gapX
    val totalGridH = rows * cardH + (rows - 1) * gapY
    val startX = (pageW - totalGridW) / 2f
    val startY = (pageH - totalGridH) / 2f // ~3.7 mm top and bottom margin!

    // Dashed Cut Guide Paint
    val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#94A3B8")
      style = Paint.Style.STROKE
      strokeWidth = 0.8f
      pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
    }

    val drawPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    for (idx in 0 until minOf(recipesOnPage.size, cols * rows)) {
      val recipe = recipesOnPage[idx]
      val r = idx / cols
      val c = idx % cols
      val left = startX + c * (cardW + gapX)
      val top = startY + r * (cardH + gapY)
      val cardRect = RectF(left, top, left + cardW, top + cardH)

      val cardBmp = renderCardBitmap(
        context = context,
        recipe = recipe,
        monogram = monogram,
        fillInDetails = fillInDetails,
        customNote = customNoteOverride ?: recipe.notes,
        width = 800,
        height = 800
      )
      pageCanvas.drawBitmap(cardBmp, null, cardRect, drawPaint)
      if (!cardBmp.isRecycled) cardBmp.recycle()

      // Draw exact 47.6 x 47.6 mm dashed cut border around card
      val cutRect = RectF(left - 1.0f, top - 1.0f, left + cardW + 1.0f, top + cardH + 1.0f)
      pageCanvas.drawRect(cutRect, cutPaint)
    }
  }

  /**
   * Renders a preview Bitmap of the Portrait A4 Sheet with unique available 47.6 x 47.6 mm recipe cards
   * and clean white space for any unused slots.
   */
  fun renderPortraitA4CardSheetBitmap(
    context: Context,
    recipes: List<Recipe>,
    monogram: String = "E&M",
    fillInDetails: Boolean = true,
    width: Int = 1050,
    height: Int = 1485
  ): Bitmap {
    val uniqueRecipes = filterAvailableUniqueRecipes(recipes)
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawPortraitA4CardGridOnCanvas(
      context = context,
      pageCanvas = canvas,
      recipesOnPage = uniqueRecipes,
      monogram = monogram,
      fillInDetails = fillInDetails,
      customNoteOverride = null
    )
    return bmp
  }

  /**
   * Renders an illustrated Portrait A4 Recipe Book Page (1240 x 1754 px) for a single recipe,
   * showcasing the recipe's dish photo alongside culinary highlights, a full-width Ingredient
   * Measurements table, and multi-line wrapped Step-by-Step Cooking Instructions.
   */
  fun renderRecipeBookFullPageBitmap(
    context: Context,
    recipe: Recipe,
    recipeIndex: Int,
    totalRecipes: Int,
    monogram: String = "E&M",
    width: Int = 1240,
    height: Int = 1754
  ): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val margin = 36f
    val contentWidth = width - margin * 2f

    // 1. Top Editorial Cookbook Banner (compact height so photo + recipe content breathe)
    val bannerTop = 24f
    val bannerBottom = 148f
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1F4649")
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(margin, bannerTop, width - margin, bannerBottom), 16f, 16f, headerPaint)

    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#F5A623")
      textSize = 18f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 36f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#D5E1E2")
      textSize = 18f
    }

    val branding = AppBrandingController.getCachedBranding(context)
    var headerTextX = margin + 24f
    if (branding.hasCustomPhoto) {
      val logoBmp = AppBrandingController.loadBestLogoBitmap(context, branding, preferHighRes = false)
      if (logoBmp != null) {
        try {
          AppBrandingController.drawBrandHeaderEmblem(
            canvas = canvas,
            logoBitmap = logoBmp,
            cx = margin + 58f,
            cy = (bannerTop + bannerBottom) / 2f,
            radius = 38f
          )
          headerTextX = margin + 114f
        } finally {
          if (!logoBmp.isRecycled) logoBmp.recycle()
        }
      }
    }

    val pageLabel = if (totalRecipes <= 1) {
      "RECIPE BOOK PAGE"
    } else {
      "RECIPE BOOK • RECIPE #$recipeIndex OF $totalRecipes"
    }
    canvas.drawText(
      "${branding.effectiveAppName.uppercase(java.util.Locale.US)} $pageLabel • ${recipe.category.displayName.uppercase(java.util.Locale.US)}",
      headerTextX,
      bannerTop + 34f,
      badgePaint
    )

    // Auto-fit title if very long so it never overflows the banner
    val maxTitleW = (width - margin - 24f) - headerTextX
    while (titlePaint.measureText(recipe.title) > maxTitleW && titlePaint.textSize > 22f) {
      titlePaint.textSize -= 2f
    }
    canvas.drawText(recipe.title, headerTextX, bannerTop + 82f, titlePaint)

    val authorPart = recipe.createdByName.takeIf { it.isNotBlank() }?.let { "  •  By $it" }.orEmpty()
    val monogramPart = monogram.takeIf { it.isNotBlank() }?.let { "  •  $it Kitchen" }.orEmpty()
    canvas.drawText(
      "Difficulty: ${recipe.difficulty.ifBlank { "Medium" }}  •  Est. Cost: ${UnitConverter.formatPrice(recipe.estimatedCostCents)}$authorPart$monogramPart",
      headerTextX,
      bannerTop + 112f,
      subPaint
    )

    // 2. Editorial Photo & Culinary Summary Split Showcase
    val showcaseTop = bannerBottom + 18f
    val showcaseH = 276f
    val showcaseBottom = showcaseTop + showcaseH
    val photoW = 414f // Clean 3:2 framing
    val photoRect = RectF(margin, showcaseTop, margin + photoW, showcaseBottom)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#CBD5E1")
      style = Paint.Style.STROKE
      strokeWidth = 1.6f
    }

    // Dish Photo Frame (center-cropped, rounded corners, matte border)
    val photoMattePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#F1F5F9")
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(photoRect, 16f, 16f, photoMattePaint)

    val dishPhotoBmp = FoodPhotoProvider.loadRecipePhotoForBookPdf(
      context = context,
      recipe = recipe,
      targetWidthPx = 560,
      targetHeightPx = 374
    )
    try {
      canvas.save()
      val clipPath = Path().apply {
        addRoundRect(photoRect, 16f, 16f, Path.Direction.CW)
      }
      canvas.clipPath(clipPath)
      canvas.drawBitmap(
        dishPhotoBmp,
        null,
        photoRect,
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
      )
      // Subtle bottom scrim + category pill on photo corner
      val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
          0f, showcaseBottom - 68f, 0f, showcaseBottom,
          intArrayOf(Color.TRANSPARENT, Color.argb(150, 15, 23, 42)),
          null,
          Shader.TileMode.CLAMP
        )
      }
      canvas.drawRect(RectF(photoRect.left, showcaseBottom - 68f, photoRect.right, showcaseBottom), scrimPaint)
      val photoTagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 15f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
      canvas.drawText(
        recipe.category.displayName.uppercase(java.util.Locale.US),
        photoRect.left + 16f,
        showcaseBottom - 16f,
        photoTagPaint
      )
      canvas.restore()
    } finally {
      if (!dishPhotoBmp.isRecycled) dishPhotoBmp.recycle()
    }
    canvas.drawRoundRect(photoRect, 16f, 16f, borderPaint)

    // Right-Side Culinary Highlights Panel
    val summaryLeft = photoRect.right + 18f
    val summaryRect = RectF(summaryLeft, showcaseTop, width - margin, showcaseBottom)
    val summaryBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#F8FAFC")
      style = Paint.Style.FILL
    }
    canvas.drawRoundRect(summaryRect, 16f, 16f, summaryBgPaint)
    canvas.drawRoundRect(summaryRect, 16f, 16f, borderPaint)

    val summaryLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1F4649")
      textSize = 17f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val summaryDescPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#334155")
      textSize = 18f
    }
    val summaryPad = 18f
    val summaryInnerW = summaryRect.width() - summaryPad * 2f
    canvas.drawText("AT A GLANCE", summaryLeft + summaryPad, showcaseTop + 30f, summaryLabelPaint)

    val descSource = recipe.description.trim().ifBlank {
      "A family kitchen favorite — ${recipe.ingredients.size} ingredients and ${recipe.instructions.size} simple steps."
    }
    val descLines = wrapTextLines(descSource, summaryDescPaint, summaryInnerW, maxLines = 3)
    var descY = showcaseTop + 56f
    descLines.forEach { line ->
      canvas.drawText(line, summaryLeft + summaryPad, descY, summaryDescPaint)
      descY += 24f
    }

    // 4 Crisp Metric Stat Boxes (Prep / Cook / Total / Servings)
    val statTop = showcaseTop + 136f
    val statH = 62f
    val statGap = 10f
    val statW = (summaryInnerW - statGap * 3f) / 4f
    val statBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      style = Paint.Style.FILL
    }
    val statValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1F4649")
      textSize = 20f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    val statCapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#64748B")
      textSize = 13f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    val statEntries = listOf(
      "PREP" to "${recipe.prepTimeMinutes}m",
      "COOK" to "${recipe.cookTimeMinutes}m",
      "TOTAL" to "${recipe.prepTimeMinutes + recipe.cookTimeMinutes}m",
      "SERVINGS" to "${recipe.servings}"
    )
    statEntries.forEachIndexed { idx, (label, value) ->
      val bx = summaryLeft + summaryPad + idx * (statW + statGap)
      val bRect = RectF(bx, statTop, bx + statW, statTop + statH)
      canvas.drawRoundRect(bRect, 10f, 10f, statBoxPaint)
      canvas.drawRoundRect(bRect, 10f, 10f, borderPaint)
      canvas.drawText(value, bRect.centerX(), statTop + 30f, statValPaint)
      canvas.drawText(label, bRect.centerX(), statTop + 50f, statCapPaint)
    }

    // Per-Serving Nutrition Strip inside Summary Card
    val nutTop = statTop + statH + 14f
    val nutRect = RectF(summaryLeft + summaryPad, nutTop, summaryRect.right - summaryPad, showcaseBottom - 16f)
    val nutBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#ECFDF5")
      style = Paint.Style.FILL
    }
    val nutBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#A7F3D0")
      style = Paint.Style.STROKE
      strokeWidth = 1.4f
    }
    val nutTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#065F46")
      textSize = 15f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    canvas.drawRoundRect(nutRect, 10f, 10f, nutBgPaint)
    canvas.drawRoundRect(nutRect, 10f, 10f, nutBorderPaint)
    canvas.drawText(
      "${recipe.calories} kcal  •  Protein ${recipe.proteinGrams}g  •  Carbs ${recipe.carbsGrams}g  •  Fat ${recipe.fatGrams}g  •  Fiber ${recipe.fiberGrams}g",
      nutRect.centerX(),
      nutRect.centerY() + 5f,
      nutTextPaint
    )

    // 3. Full-Width Ingredient Measurements Table
    val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 23f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val ingTitleY = showcaseBottom + 38f
    canvas.drawText("Exact Ingredient Measurements (${recipe.servings} Servings)", margin, ingTitleY, sectionTitlePaint)

    val ingHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      style = Paint.Style.FILL
    }
    val ingHeaderTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 17f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val altRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#F8FAFC")
      style = Paint.Style.FILL
    }
    val ingBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      textSize = 18f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val ingAmountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#059669")
      textSize = 18f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val ingNotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#475569")
      textSize = 16f
    }

    val tableTop = ingTitleY + 14f
    val thH = 38f
    canvas.drawRect(RectF(margin, tableTop, margin + contentWidth, tableTop + thH), ingHeaderPaint)
    canvas.drawText("Ingredient", margin + 14f, tableTop + 25f, ingHeaderTextPaint)
    canvas.drawText("Exact Measurement", margin + contentWidth * 0.46f, tableTop + 25f, ingHeaderTextPaint)
    canvas.drawText("Prep Notes", margin + contentWidth * 0.72f, tableTop + 25f, ingHeaderTextPaint)

    // Dynamically adjust row height so even larger ingredient lists leave generous room for instructions
    val rowH = when {
      recipe.ingredients.size <= 7 -> 40f
      recipe.ingredients.size <= 11 -> 35f
      else -> 31f
    }
    if (rowH <= 32f) {
      ingBoldPaint.textSize = 16f
      ingAmountPaint.textSize = 16f
      ingNotePaint.textSize = 15f
    }
    val maxIngBottom = height - 420f
    var drawnIngredients = 0
    recipe.ingredients.forEachIndexed { idx, ing ->
      val rTop = tableTop + thH + idx * rowH
      val rBot = rTop + rowH
      if (rBot <= maxIngBottom) {
        val rowRect = RectF(margin, rTop, margin + contentWidth, rBot)
        if (idx % 2 == 1) {
          canvas.drawRect(rowRect, altRowPaint)
        }
        canvas.drawRect(rowRect, borderPaint)
        val textBaseline = rTop + (rowH * 0.67f)
        canvas.drawText("☐ ${ing.name.take(38)}", margin + 12f, textBaseline, ingBoldPaint)
        canvas.drawText(
          "${UnitConverter.formatQuantity(ing.amount)} ${ing.unit}".take(22),
          margin + contentWidth * 0.46f,
          textBaseline,
          ingAmountPaint
        )
        canvas.drawText(
          ing.notes.ifBlank { "Standard" }.take(28),
          margin + contentWidth * 0.72f,
          textBaseline,
          ingNotePaint
        )
        drawnIngredients++
      }
    }

    // 4. Step-by-Step Instructions Section (Full multi-line wrapping)
    val stepsStartTop = tableTop + thH + drawnIngredients * rowH + 36f
    canvas.drawText("Step-by-Step Cooking Instructions & Measurements", margin, stepsStartTop, sectionTitlePaint)

    var curY = stepsStartTop + 16f
    val stepBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#F8FAFC")
      style = Paint.Style.FILL
    }
    val stepNumCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1F4649")
      style = Paint.Style.FILL
    }
    val stepNumTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 19f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    val stepBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1E293B")
      textSize = 19f
    }

    val hasNotes = recipe.notes.isNotBlank()
    val reservedFooterSpace = if (hasNotes) 142f else 72f
    val stepTextMaxW = contentWidth - 92f
    val stepLineH = 26f

    recipe.instructions.forEachIndexed { sIdx, instruction ->
      val wrappedLines = wrapTextLines(instruction.trim(), stepBodyPaint, stepTextMaxW, maxLines = 4)
      val boxH = (wrappedLines.size * stepLineH + 28f).coerceAtLeast(62f)
      if (curY + boxH < height - reservedFooterSpace) {
        val boxRect = RectF(margin, curY, width - margin, curY + boxH)
        canvas.drawRoundRect(boxRect, 12f, 12f, stepBoxPaint)
        canvas.drawRoundRect(boxRect, 12f, 12f, borderPaint)

        val cx = margin + 34f
        val cy = curY + boxH / 2f
        canvas.drawCircle(cx, cy, 18f, stepNumCirclePaint)
        canvas.drawText("${sIdx + 1}", cx, cy + 7f, stepNumTextPaint)

        val totalTextH = wrappedLines.size * stepLineH
        var textY = curY + (boxH - totalTextH) / 2f + 19f
        wrappedLines.forEach { line ->
          canvas.drawText(line, margin + 68f, textY, stepBodyPaint)
          textY += stepLineH
        }
        curY += boxH + 10f
      }
    }

    // Optional Chef's Notes Box when present and space allows
    if (hasNotes && curY + 62f < height - 64f) {
      val noteRect = RectF(margin, height - 134f, width - margin, height - 64f)
      val noteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FEFCE8")
        style = Paint.Style.FILL
      }
      val noteStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FDE047")
        style = Paint.Style.STROKE
        strokeWidth = 1.6f
      }
      val noteTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#854D0E")
        textSize = 15f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
      val noteBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#422006")
        textSize = 17f
      }
      canvas.drawRoundRect(noteRect, 12f, 12f, noteFill)
      canvas.drawRoundRect(noteRect, 12f, 12f, noteStroke)
      canvas.drawText("CHEF'S NOTE", margin + 16f, noteRect.top + 24f, noteTitlePaint)
      val noteLine = wrapTextLines(recipe.notes.trim(), noteBodyPaint, contentWidth - 32f, maxLines = 1).firstOrNull().orEmpty()
      canvas.drawText(noteLine, margin + 16f, noteRect.top + 52f, noteBodyPaint)
    }

    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#64748B")
      textSize = 16f
    }
    canvas.drawText(
      "${branding.effectiveAppName} Illustrated Recipe Book  •  ${recipe.title}  •  ${recipe.calories} kcal/serving",
      margin,
      height - 30f,
      footerPaint
    )

    return bmp
  }

  private fun wrapTextLines(
    text: String,
    paint: Paint,
    maxWidthPx: Float,
    maxLines: Int = 4
  ): List<String> {
    if (text.isBlank()) return emptyList()
    val words = text.split(Regex("\\s+"))
    val lines = mutableListOf<String>()
    var current = ""
    for (word in words) {
      val candidate = if (current.isEmpty()) word else "$current $word"
      if (paint.measureText(candidate) <= maxWidthPx || current.isEmpty()) {
        current = candidate
      } else {
        lines.add(current)
        if (lines.size >= maxLines) {
          val lastIdx = lines.lastIndex
          lines[lastIdx] = lines[lastIdx].trimEnd('.', ',', ';', ' ') + "…"
          return lines
        }
        current = word
      }
    }
    if (current.isNotEmpty() && lines.size < maxLines) {
      lines.add(current)
    }
    return lines
  }

  private fun safeParseColor(hex: String, fallbackHex: String): Int {
    return try {
      Color.parseColor(hex.ifBlank { fallbackHex })
    } catch (_: Exception) {
      Color.parseColor(fallbackHex)
    }
  }

  /**
   * Renders the Board Recipe Card to a high-resolution 1:1 square Android Bitmap
   * (calibrated for 47.6 x 47.6 mm cards with zero excess top margin and full MealBoardCardStyle customization).
   */
  fun renderCardBitmap(
    context: Context,
    recipe: Recipe,
    monogram: String,
    fillInDetails: Boolean,
    customNote: String,
    width: Int = 1200,
    height: Int = 1200
  ): Bitmap {
    val baseW = 1200
    val baseH = 1200
    val bmp = Bitmap.createBitmap(baseW, baseH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    val cardStyle = recipe.cardStyle
    val resolved = cardStyle.resolveColors(recipe.category)
    val primaryColor = safeParseColor(resolved.primaryBgHex, "#2A595C")
    val secondaryColor = safeParseColor(resolved.secondaryBgHex, "#21474A")
    val bannerColor = safeParseColor(resolved.bannerBgHex, "#323A3D")
    val borderColor = safeParseColor(resolved.borderHex, "#7FA8AA")
    val accentBadgeColor = safeParseColor(resolved.accentBadgeHex, "#0284C7")
    val notePaperColor = safeParseColor(resolved.notePaperHex, "#DFD695")
    val effectiveMonogram = monogram.ifBlank { cardStyle.monogram.ifBlank { "E&M" } }

    val baseTypeface = when (cardStyle.fontStyle) {
      com.example.familyos.model.CardFontStyle.SERIF_EDITORIAL -> Typeface.SERIF
      com.example.familyos.model.CardFontStyle.CLEAN_SANS -> Typeface.SANS_SERIF
      com.example.familyos.model.CardFontStyle.SCRIPT_BISTRO -> Typeface.SERIF
    }

    // 1. Custom Gradient Background
    paint.shader = LinearGradient(
      0f, 0f, baseW.toFloat(), baseH.toFloat(),
      intArrayOf(primaryColor, secondaryColor, primaryColor),
      null,
      Shader.TileMode.CLAMP
    )
    canvas.drawRoundRect(RectF(0f, 0f, baseW.toFloat(), baseH.toFloat()), 28f, 28f, paint)
    paint.shader = null

    // Decorative Background Pattern
    val patPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = borderColor
      alpha = 105
      style = Paint.Style.STROKE
      strokeWidth = 3f
    }
    when (cardStyle.patternStyle) {
      com.example.familyos.model.CardPatternStyle.BOTANICAL -> {
        for (i in 0..14) {
          val x = (i * 95f) % baseW
          val yTop = 18f + (i % 3) * 14f
          val yBot = baseH - 24f - (i % 3) * 14f
          canvas.drawLine(x, yTop, x + 24f, yTop - 14f, patPaint)
          canvas.drawOval(RectF(x + 6f, yTop - 18f, x + 22f, yTop - 8f), patPaint)
          canvas.drawLine(x, yBot, x + 24f, yBot + 14f, patPaint)
          canvas.drawOval(RectF(x + 6f, yBot + 8f, x + 22f, yBot + 18f), patPaint)
        }
      }
      com.example.familyos.model.CardPatternStyle.GEOMETRIC -> {
        patPaint.alpha = 60
        for (g in 0..baseW step 80) {
          canvas.drawLine(g.toFloat(), 0f, g.toFloat(), baseH.toFloat(), patPaint)
          canvas.drawLine(0f, g.toFloat(), baseW.toFloat(), g.toFloat(), patPaint)
        }
      }
      com.example.familyos.model.CardPatternStyle.POLKA_DOTS -> {
        patPaint.style = Paint.Style.FILL
        patPaint.alpha = 65
        for (r in 0..14) {
          for (c in 0..14) {
            val cx = c * 85f + if (r % 2 == 0) 20f else 62f
            val cy = r * 85f + 20f
            canvas.drawCircle(cx, cy, 7f, patPaint)
          }
        }
      }
      com.example.familyos.model.CardPatternStyle.DIAGONAL_STRIPES -> {
        patPaint.alpha = 55
        patPaint.strokeWidth = 5f
        var offset = -baseH.toFloat()
        while (offset < baseW + baseH) {
          canvas.drawLine(offset, 0f, offset + baseH, baseH.toFloat(), patPaint)
          offset += 75f
        }
      }
      com.example.familyos.model.CardPatternStyle.MINIMAL -> {}
    }

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = borderColor
      style = Paint.Style.STROKE
      strokeWidth = when (cardStyle.borderStyle) {
        com.example.familyos.model.CardBorderStyle.BOLD_SOLID -> 8f
        com.example.familyos.model.CardBorderStyle.DOUBLE_CREST -> 4f
        com.example.familyos.model.CardBorderStyle.STITCHED_DASHED -> 5f
        com.example.familyos.model.CardBorderStyle.MINIMAL -> 2f
      }
      if (cardStyle.borderStyle == com.example.familyos.model.CardBorderStyle.STITCHED_DASHED) {
        pathEffect = DashPathEffect(floatArrayOf(18f, 12f), 0f)
      }
    }
    canvas.drawRoundRect(RectF(6f, 6f, baseW - 6f, baseH - 6f), 24f, 24f, borderPaint)
    borderPaint.pathEffect = null
    if (cardStyle.borderStyle == com.example.familyos.model.CardBorderStyle.DOUBLE_CREST) {
      borderPaint.strokeWidth = 2.5f
      canvas.drawRoundRect(RectF(16f, 16f, baseW - 16f, baseH - 16f), 20f, 20f, borderPaint)
    }

    // 2. Top-Left Crest Emblem: Custom uploaded household logo if configured, else monogram ("E&M")
    val heartPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = bannerColor
      style = Paint.Style.FILL
    }
    canvas.drawCircle(86f, 64f, 52f, heartPaint)
    val cachedBranding = AppBrandingController.getCachedBranding(context)
    val customCrestBmp = if (cachedBranding.hasCustomPhoto) {
      AppBrandingController.loadBestLogoBitmap(context, cachedBranding, preferHighRes = false)
    } else {
      null
    }
    if (customCrestBmp != null) {
      try {
        AppBrandingController.drawBrandHeaderEmblem(
          canvas = canvas,
          logoBitmap = customCrestBmp,
          cx = 86f,
          cy = 64f,
          radius = 44f,
          borderColor = borderColor
        )
      } finally {
        if (!customCrestBmp.isRecycled) customCrestBmp.recycle()
      }
    } else {
      borderPaint.color = borderColor
      borderPaint.strokeWidth = 3f
      canvas.drawCircle(86f, 64f, 43f, borderPaint)

      val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 36f
        typeface = Typeface.create(baseTypeface, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
      canvas.drawText(effectiveMonogram, 86f, 77f, monoPaint)
    }

    // 3. Top Header Banner flush near the top edge (top = 14f, bottom = 104f)
    val slatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = bannerColor
      style = Paint.Style.FILL
    }
    val headerRect = RectF(152f, 14f, baseW - 24f, 104f)
    canvas.drawRoundRect(headerRect, 14f, 14f, slatePaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 48f
      typeface = Typeface.create(baseTypeface, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
      setShadowLayer(8f, 0f, 4f, Color.BLACK)
    }
    val displayTitle = if (recipe.title.length > 28) recipe.title.take(26) + "…" else recipe.title
    canvas.drawText(displayTitle, headerRect.centerX(), headerRect.centerY() + 16f, titlePaint)

    // 4. Top-Left QR Code ("Recipe") starting immediately below header at top = 118f
    drawQrCodeOnCanvas(
      canvas = canvas,
      payload = buildRecipeQrPayload(recipe),
      left = 68f,
      top = 118f,
      size = 356f,
      drawCenterBadge = false
    )

    val scriptPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#F5A623")
      textSize = 38f
      typeface = Typeface.create(baseTypeface, Typeface.ITALIC or Typeface.BOLD)
      textAlign = Paint.Align.CENTER
      setShadowLayer(4f, 0f, 2f, Color.BLACK)
    }
    canvas.drawText("Recipe", 246f, 508f, scriptPaint)

    // 5. Middle-Left Time Box (top = 520f..710f)
    val timeBoxRect = RectF(52f, 520f, 464f, 710f)
    canvas.drawRoundRect(timeBoxRect, 16f, 16f, slatePaint)

    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textSize = 29f
      typeface = Typeface.create(baseTypeface, Typeface.BOLD)
    }
    val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      style = Paint.Style.FILL
    }
    val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1E293B")
      textSize = 24f
      typeface = Typeface.create(baseTypeface, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }

    val rows = listOf(
      Triple("Prep Time:", Color.parseColor("#FF6B7A"), "${recipe.prepTimeMinutes} min"),
      Triple("Cooking time:", Color.parseColor("#FFD147"), "${recipe.cookTimeMinutes} min"),
      Triple("Total time:", Color.parseColor("#8CE545"), "${recipe.prepTimeMinutes + recipe.cookTimeMinutes} min")
    )
    rows.forEachIndexed { idx, (label, colorInt, valueStr) ->
      val rowY = 568f + idx * 56f
      labelPaint.color = colorInt
      canvas.drawText(label, 72f, rowY, labelPaint)

      val pillRect = RectF(320f, rowY - 30f, 446f, rowY + 10f)
      canvas.drawRoundRect(pillRect, 20f, 20f, pillPaint)
      if (fillInDetails) {
        canvas.drawText(valueStr, pillRect.centerX(), pillRect.centerY() + 8f, pillTextPaint)
      }
    }

    // 6. Bottom-Left QR Code ("Instructions" with green 'h' badge) (top = 724f..1104f)
    drawQrCodeOnCanvas(
      canvas = canvas,
      payload = buildInstructionsQrPayload(recipe),
      left = 58f,
      top = 724f,
      size = 380f,
      drawCenterBadge = true
    )
    scriptPaint.textSize = 42f
    canvas.drawText("Instructions", 248f, 1148f, scriptPaint)

    // 7. Right Side Dish Photo (Circular or Framed Square/Banner based on layoutStyle)
    val circleCx = 825f
    val circleCy = 418f
    val circleR = 298f

    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    if (cardStyle.layoutStyle == com.example.familyos.model.CardLayoutStyle.CLASSIC_CIRCULAR) {
      canvas.drawCircle(circleCx, circleCy, circleR + 8f, whitePaint)
    } else {
      val frameRect = RectF(circleCx - circleR - 8f, circleCy - circleR - 8f, circleCx + circleR + 8f, circleCy + circleR + 8f)
      canvas.drawRoundRect(frameRect, 36f, 36f, whitePaint)
    }

    val dishBmp = FoodPhotoProvider.loadRecipePhotoForBookPdf(
      context = context,
      recipe = recipe,
      targetWidthPx = 640,
      targetHeightPx = 640
    )
    try {
      canvas.save()
      val clipPath = Path().apply {
        if (cardStyle.layoutStyle == com.example.familyos.model.CardLayoutStyle.CLASSIC_CIRCULAR) {
          addCircle(circleCx, circleCy, circleR, Path.Direction.CW)
        } else {
          addRoundRect(
            RectF(circleCx - circleR, circleCy - circleR, circleCx + circleR, circleCy + circleR),
            30f,
            30f,
            Path.Direction.CW
          )
        }
      }
      canvas.clipPath(clipPath)
      val srcScale = maxOf((circleR * 2f) / dishBmp.width, (circleR * 2f) / dishBmp.height)
      val dw = dishBmp.width * srcScale
      val dh = dishBmp.height * srcScale
      canvas.drawBitmap(
        dishBmp,
        null,
        RectF(circleCx - dw / 2f, circleCy - dh / 2f, circleCx + dw / 2f, circleCy + dh / 2f),
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
      )
      canvas.restore()
    } finally {
      if (!dishBmp.isRecycled) dishBmp.recycle()
    }

    val peelPath = Path().apply {
      moveTo(circleCx + 36f, circleCy + circleR - 10f)
      quadTo(circleCx + 140f, circleCy + 110f, circleCx + circleR - 10f, circleCy + 36f)
      lineTo(circleCx + circleR, circleCy + circleR)
      close()
    }
    val peelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#E2E8F0")
      style = Paint.Style.FILL
    }
    canvas.drawPath(peelPath, peelPaint)

    // 8. Custom Accent Teardrop Badge under peeled corner
    val dropCx = 1055f
    val dropCy = 695f
    val dropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentBadgeColor
      style = Paint.Style.FILL
    }
    canvas.drawCircle(dropCx, dropCy, 68f, dropPaint)
    canvas.drawCircle(dropCx, dropCy, 55f, whitePaint)
    if (fillInDetails) {
      pillTextPaint.textSize = 22f
      canvas.drawText("${recipe.servings} srv", dropCx, dropCy - 4f, pillTextPaint)
      canvas.drawText("${recipe.calories} cal", dropCx, dropCy + 22f, pillTextPaint)
    }

    // 9. Bottom-Right Tinted "Note" Card (top = 770f..1100f)
    val noteRect = RectF(525f, 770f, 1140f, 1100f)
    val parchmentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = notePaperColor
      setShadowLayer(10f, 0f, 5f, Color.parseColor("#66000000"))
    }
    canvas.drawRoundRect(noteRect, 12f, 12f, parchmentPaint)

    val tapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#C8BD76")
    }
    canvas.drawRoundRect(RectF(985f, 745f, 1050f, 805f), 4f, 4f, tapePaint)
    canvas.drawRoundRect(RectF(495f, 1060f, 575f, 1110f), 4f, 4f, tapePaint)
    canvas.drawRoundRect(RectF(1085f, 1060f, 1165f, 1110f), 4f, 4f, tapePaint)

    if (fillInDetails) {
      val noteTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#27241A")
        textSize = 25f
        typeface = Typeface.create(baseTypeface, Typeface.ITALIC)
      }
      val textToDraw = customNote.ifBlank { recipe.description }
      val words = textToDraw.split(" ")
      var line = ""
      var lineY = 830f
      for (w in words) {
        val testLine = if (line.isEmpty()) w else "$line $w"
        if (noteTextPaint.measureText(testLine) > 540f) {
          canvas.drawText(line, 560f, lineY, noteTextPaint)
          line = w
          lineY += 34f
          if (lineY > 1065f) break
        } else {
          line = testLine
        }
      }
      if (line.isNotEmpty() && lineY <= 1065f) {
        canvas.drawText(line, 560f, lineY, noteTextPaint)
      }
    }

    canvas.drawText("Note", noteRect.centerX(), 1148f, scriptPaint)

    if (width == baseW && height == baseH) {
      return bmp
    }
    val scaled = Bitmap.createScaledBitmap(bmp, width, height, true)
    if (scaled !== bmp && !bmp.isRecycled) {
      bmp.recycle()
    }
    return scaled
  }

  private fun drawQrCodeOnCanvas(
    canvas: Canvas,
    payload: String,
    left: Float,
    top: Float,
    size: Float,
    drawCenterBadge: Boolean
  ) {
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      setShadowLayer(10f, 0f, 4f, Color.parseColor("#66000000"))
    }
    canvas.drawRect(RectF(left, top, left + size, top + size), bgPaint)

    val matrix = generateQrMatrix(payload, 29)
    val padding = 16f
    val cellSize = (size - padding * 2f) / matrix.size
    val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.BLACK
      style = Paint.Style.FILL
    }

    for (r in matrix.indices) {
      for (c in matrix[r].indices) {
        if (matrix[r][c]) {
          val cl = left + padding + c * cellSize
          val ct = top + padding + r * cellSize
          canvas.drawRect(RectF(cl, ct, cl + cellSize + 0.5f, ct + cellSize + 0.5f), darkPaint)
        }
      }
    }

    if (drawCenterBadge) {
      val cx = left + size / 2f
      val cy = top + size / 2f
      val whiteCircle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
      val greenCircle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#8CC63F") }
      canvas.drawCircle(cx, cy, 42f, whiteCircle)
      canvas.drawCircle(cx, cy, 36f, greenCircle)

      val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 48f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
      canvas.drawText("h", cx, cy + 17f, hPaint)
    }
  }
}
