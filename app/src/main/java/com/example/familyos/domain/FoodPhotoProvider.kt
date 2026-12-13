package com.example.familyos.domain

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Looper
import android.util.LruCache
import androidx.compose.runtime.mutableStateMapOf
import com.example.R
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.StorageLocation
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

object FoodPhotoProvider {

  // Bounded 4 MB memory cache for downsampled drawable thumbnails used by PDF & card renderers
  private val decodedResourceCache = object : LruCache<String, Bitmap>(4 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
  }

  private fun calculateInSampleSize(rawWidth: Int, rawHeight: Int, reqWidth: Int, reqHeight: Int): Int {
    var inSampleSize = 1
    if (rawHeight > reqHeight || rawWidth > reqWidth) {
      val halfHeight = (rawHeight / 2).coerceAtLeast(1)
      val halfWidth = (rawWidth / 2).coerceAtLeast(1)
      while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
        inSampleSize *= 2
      }
    }
    return inSampleSize.coerceAtLeast(1)
  }

  /**
   * Decodes an Android drawable resource safely using two-pass inJustDecodeBounds + inSampleSize
   * so large HD assets (img_*.jpg) never allocate full multi-megapixel bitmaps in memory.
   */
  fun decodeSampledResourceBitmap(
    resources: Resources,
    resId: Int,
    reqWidth: Int,
    reqHeight: Int,
    useCache: Boolean = true
  ): Bitmap? {
    val safeW = reqWidth.coerceAtLeast(16)
    val safeH = reqHeight.coerceAtLeast(16)
    val cacheKey = "${resId}_${safeW}x${safeH}"
    if (useCache) {
      val cached = decodedResourceCache.get(cacheKey)
      if (cached != null && !cached.isRecycled) {
        return cached.copy(Bitmap.Config.ARGB_8888, false)
      }
    }
    return runCatching {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeResource(resources, resId, bounds)
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
      val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, safeW, safeH)
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
      val sampled = BitmapFactory.decodeResource(resources, resId, decodeOpts) ?: return@runCatching null
      if (useCache && sampled.allocationByteCount <= 2 * 1024 * 1024) {
        decodedResourceCache.put(cacheKey, sampled)
        sampled.copy(Bitmap.Config.ARGB_8888, false)
      } else {
        sampled
      }
    }.getOrNull()
  }

  // Reactive runtime custom photo overrides so any Recipe or Item photo replaced in the Full-Screen Viewer updates immediately across all screens
  private val customPhotoOverrides = mutableStateMapOf<String, String>()

  fun getCustomOverride(key: String): String? {
    val cleanKey = key.trim().lowercase(Locale.ROOT)
    return customPhotoOverrides[cleanKey]?.takeIf { it.isNotBlank() }
  }

  fun setCustomOverride(key: String, uri: String) {
    val cleanKey = key.trim().lowercase(Locale.ROOT)
    if (cleanKey.isNotEmpty() && uri.isNotBlank()) {
      customPhotoOverrides[cleanKey] = uri
    }
  }

  fun toHighResPhotoModel(model: Any): Any {
    return if (model is String && model.contains("images.unsplash.com") && model.contains("w=400")) {
      model.replace("w=400&q=80", "w=1200&q=90")
    } else {
      model
    }
  }

  // Local generated HD culinary drawables
  val DRAWABLE_LEMON_CHICKEN = R.drawable.img_lemon_chicken_1794371028085
  val DRAWABLE_BEEF_BOLOGNESE = R.drawable.img_beef_bolognese_1794371042686
  val DRAWABLE_FAJITAS = R.drawable.img_fajitas_1794371059006
  val DRAWABLE_PANCAKES = R.drawable.img_pancakes_1794371072283
  val DRAWABLE_GROCERY_PANTRY = R.drawable.img_groceries_pantry_1794371087900

  fun getRecipeDrawableRes(title: String): Int? {
    val clean = title.lowercase(Locale.ROOT)
    return when {
      clean.contains("teriyaki") || clean.contains("stir-fry") -> DRAWABLE_LEMON_CHICKEN
      clean.contains("lemon") || clean.contains("chicken with roasted") -> DRAWABLE_LEMON_CHICKEN
      clean.contains("bolognese") || clean.contains("beef") && clean.contains("pasta") -> DRAWABLE_BEEF_BOLOGNESE
      clean.contains("fajita") || clean.contains("mediterranean") -> DRAWABLE_FAJITAS
      clean.contains("pancake") || clean.contains("oatmeal blueberry") -> DRAWABLE_PANCAKES
      else -> null
    }
  }

  // Curated high-resolution culinary photography URLs from Unsplash for groceries and kitchen inventory
  private val foodPhotoMap = mapOf(
    "teriyaki" to "https://images.unsplash.com/photo-1512058564366-18510be2db19?auto=format&fit=crop&w=400&q=80",
    "stir-fry" to "https://images.unsplash.com/photo-1512058564366-18510be2db19?auto=format&fit=crop&w=400&q=80",
    "bok choy" to "https://images.unsplash.com/photo-1576045057995-568f588f82fb?auto=format&fit=crop&w=400&q=80",
    "chicken" to "https://images.unsplash.com/photo-1604503468506-a8da13d82791?auto=format&fit=crop&w=400&q=80",
    "salmon" to "https://images.unsplash.com/photo-1519708227418-c8fd9a32b7a2?auto=format&fit=crop&w=400&q=80",
    "beef" to "https://images.unsplash.com/photo-1588168333986-5078d3ae3976?auto=format&fit=crop&w=400&q=80",
    "turkey" to "https://images.unsplash.com/photo-1514944298352-78d12bbd632f?auto=format&fit=crop&w=400&q=80",
    "spinach" to "https://images.unsplash.com/photo-1576045057995-568f588f82fb?auto=format&fit=crop&w=400&q=80",
    "egg" to "https://images.unsplash.com/photo-1582722872445-44dc5f7e3c8f?auto=format&fit=crop&w=400&q=80",
    "milk" to "https://images.unsplash.com/photo-1563636619-e9143da7973b?auto=format&fit=crop&w=400&q=80",
    "cheese" to "https://images.unsplash.com/photo-1486297678162-eb2a19b0a32d?auto=format&fit=crop&w=400&q=80",
    "parmesan" to "https://images.unsplash.com/photo-1452195100486-9cc805987862?auto=format&fit=crop&w=400&q=80",
    "pasta" to "https://images.unsplash.com/photo-1551462147-37885acc36f1?auto=format&fit=crop&w=400&q=80",
    "rigatoni" to "https://images.unsplash.com/photo-1551462147-37885acc36f1?auto=format&fit=crop&w=400&q=80",
    "olive oil" to "https://images.unsplash.com/photo-1474979266404-7eaacbcd87c5?auto=format&fit=crop&w=400&q=80",
    "tomato" to "https://images.unsplash.com/photo-1592924357228-91a4daadcfea?auto=format&fit=crop&w=400&q=80",
    "blueberry" to "https://images.unsplash.com/photo-1498557850523-fd3d118b962e?auto=format&fit=crop&w=400&q=80",
    "blueberries" to "https://images.unsplash.com/photo-1498557850523-fd3d118b962e?auto=format&fit=crop&w=400&q=80",
    "oat" to "https://images.unsplash.com/photo-1584776296944-ab6fb57b0bdd?auto=format&fit=crop&w=400&q=80",
    "basil" to "https://images.unsplash.com/photo-1618375569909-3c8616cf7733?auto=format&fit=crop&w=400&q=80",
    "onion" to "https://images.unsplash.com/photo-1580201092675-a0a6a6cafbb1?auto=format&fit=crop&w=400&q=80",
    "garlic" to "https://images.unsplash.com/photo-1540148426945-6cf22a6b2383?auto=format&fit=crop&w=400&q=80",
    "bread" to "https://images.unsplash.com/photo-1509440159596-0249088772ff?auto=format&fit=crop&w=400&q=80",
    "avocado" to "https://images.unsplash.com/photo-1523049673857-eb18f1d7b578?auto=format&fit=crop&w=400&q=80",
    "lemon" to "https://images.unsplash.com/photo-1533083475586-382a9394625b?auto=format&fit=crop&w=400&q=80",
    "pepper" to "https://images.unsplash.com/photo-1563565375-f3fdfdbefa83?auto=format&fit=crop&w=400&q=80",
    "asparagus" to "https://images.unsplash.com/photo-1515471204630-d63398429e12?auto=format&fit=crop&w=400&q=80",
    "quesadilla" to "https://images.unsplash.com/photo-1618040996337-56904b7850b9?auto=format&fit=crop&w=400&q=80",
    "rice" to "https://images.unsplash.com/photo-1516684732162-798a0062be99?auto=format&fit=crop&w=400&q=80",
    "tortilla" to "https://images.unsplash.com/photo-1565299585323-38d6b0865b47?auto=format&fit=crop&w=400&q=80"
  )

  private val categoryFallbackPhotos = mapOf(
    InventoryCategory.PRODUCE to "https://images.unsplash.com/photo-1610832958506-aa56368176cf?auto=format&fit=crop&w=400&q=80",
    InventoryCategory.DAIRY to "https://images.unsplash.com/photo-1528750997573-59b89d56f4f7?auto=format&fit=crop&w=400&q=80",
    InventoryCategory.MEAT_SEAFOOD to "https://images.unsplash.com/photo-1607623814075-e51df1bdc82f?auto=format&fit=crop&w=400&q=80",
    InventoryCategory.PANTRY to "https://images.unsplash.com/photo-1584776296944-ab6fb57b0bdd?auto=format&fit=crop&w=400&q=80",
    InventoryCategory.BAKERY to "https://images.unsplash.com/photo-1509440159596-0249088772ff?auto=format&fit=crop&w=400&q=80",
    InventoryCategory.FROZEN to "https://images.unsplash.com/photo-1498557850523-fd3d118b962e?auto=format&fit=crop&w=400&q=80",
    InventoryCategory.SPICES_CONDIMENTS to "https://images.unsplash.com/photo-1596040033229-a9821ebd058d?auto=format&fit=crop&w=400&q=80",
    InventoryCategory.BEVERAGES to "https://images.unsplash.com/photo-1544145945-f90425340c7e?auto=format&fit=crop&w=400&q=80",
    InventoryCategory.OTHER to "https://images.unsplash.com/photo-1542838132-92c53300491e?auto=format&fit=crop&w=400&q=80"
  )

  private val storageLocationPhotos = mapOf(
    StorageLocation.PANTRY to "https://images.unsplash.com/photo-1584568694244-14fbdf83bd30?auto=format&fit=crop&w=400&q=80",
    StorageLocation.REFRIGERATOR to "https://images.unsplash.com/photo-1584568694244-14fbdf83bd30?auto=format&fit=crop&w=400&q=80",
    StorageLocation.FREEZER to "https://images.unsplash.com/photo-1571175443880-49e1d25b2bc5?auto=format&fit=crop&w=400&q=80",
    StorageLocation.SPICE_RACK to "https://images.unsplash.com/photo-1596040033229-a9821ebd058d?auto=format&fit=crop&w=400&q=80"
  )

  fun getFoodPhotoUrl(name: String, category: InventoryCategory = InventoryCategory.PANTRY): String {
    val clean = name.lowercase(Locale.ROOT)
    for ((key, url) in foodPhotoMap) {
      if (clean.contains(key)) return url
    }
    return categoryFallbackPhotos[category] ?: "https://images.unsplash.com/photo-1542838132-92c53300491e?auto=format&fit=crop&w=400&q=80"
  }

  fun getStorageLocationPhotoUrl(location: StorageLocation): String {
    return storageLocationPhotos[location]
      ?: "https://images.unsplash.com/photo-1584568694244-14fbdf83bd30?auto=format&fit=crop&w=400&q=80"
  }

  fun getSuggestedShelfSpots(location: StorageLocation): List<String> {
    return when (location) {
      StorageLocation.REFRIGERATOR -> listOf(
        "Top Glass Shelf",
        "Middle Shelf",
        "Left Crisper Drawer",
        "Right Crisper Drawer",
        "Bottom Chiller Drawer",
        "Right Door Gallon Bin"
      )
      StorageLocation.PANTRY -> listOf(
        "Top Shelf • Canister",
        "Shelf 1 • Oils Turntable",
        "Shelf 2 • Dry Goods Bin A",
        "Shelf 3 • Canned Goods Rack",
        "Bottom Wire Basket"
      )
      StorageLocation.FREEZER -> listOf(
        "Upper Freezer Basket",
        "Lower Freezer Fruit Bin",
        "Freezer Door Shelf",
        "Meal Prep Container Stack"
      )
      StorageLocation.SPICE_RACK -> listOf(
        "Tier 1 • Everyday Herbs",
        "Tier 2 • Baking Spices",
        "Tier 3 • Peppers & Blends",
        "Drawer Insert"
      )
    }
  }

  /**
   * Saves a camera-captured Bitmap to internal app storage and returns its file:// URI string.
   */
  fun saveCapturedBitmapToInternalStorage(
    context: Context,
    bitmap: Bitmap,
    prefix: String = "inv_photo"
  ): String {
    return try {
      val dir = File(context.filesDir, "inventory_photos").apply { mkdirs() }
      val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
      FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
      }
      Uri.fromFile(file).toString()
    } catch (_: Exception) {
      ""
    }
  }

  /**
   * Copies an image selected via the zero-permission Android Photo Picker into internal app storage
   * so it remains permanently available offline and for PDF database printing.
   */
  fun copyPickerUriToInternalStorage(
    context: Context,
    sourceUri: Uri,
    prefix: String = "inv_picker"
  ): String {
    return try {
      val dir = File(context.filesDir, "inventory_photos").apply { mkdirs() }
      val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
      context.contentResolver.openInputStream(sourceUri)?.use { input ->
        FileOutputStream(file).use { output ->
          input.copyTo(output)
        }
      }
      if (file.exists() && file.length() > 0L) {
        Uri.fromFile(file).toString()
      } else {
        sourceUri.toString()
      }
    } catch (_: Exception) {
      sourceUri.toString()
    }
  }

  /**
   * Copies a user profile picture selected via the zero-permission Android Photo Picker into
   * internal app storage (`filesDir/profile_avatars/`) so the avatar URI never expires across restarts.
   */
  fun copyProfileAvatarToInternalStorage(
    context: Context,
    sourceUri: Uri
  ): String {
    return try {
      val dir = File(context.filesDir, "profile_avatars").apply { mkdirs() }
      val file = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
      context.contentResolver.openInputStream(sourceUri)?.use { input ->
        FileOutputStream(file).use { output ->
          input.copyTo(output)
        }
      }
      if (file.exists() && file.length() > 0L) {
        Uri.fromFile(file).toString()
      } else {
        sourceUri.toString()
      }
    } catch (_: Exception) {
      sourceUri.toString()
    }
  }

  /**
   * Loads a square Bitmap thumbnail for an InventoryItem's photo for rendering onto the Portrait A4 PDF canvas.
   */
  fun loadItemThumbnailForPdf(
    context: Context,
    item: InventoryItem,
    sizePx: Int = 72
  ): Bitmap {
    decodeUriToBitmap(context, item.itemPhotoUri, sizePx)?.let { return it }
    getRecipeDrawableRes(item.name)?.let { resId ->
      try {
        val raw = decodeSampledResourceBitmap(context.resources, resId, sizePx, sizePx)
        if (raw != null) {
          val scaled = Bitmap.createScaledBitmap(raw, sizePx, sizePx, true)
          if (scaled !== raw) raw.recycle()
          return scaled
        }
      } catch (_: Exception) {}
    }
    return renderFallbackBadgeBitmap(
      label = item.name.take(2).uppercase(Locale.US),
      bgHex = when (item.category) {
        InventoryCategory.PRODUCE -> "#059669"
        InventoryCategory.MEAT_SEAFOOD -> "#E11D48"
        InventoryCategory.DAIRY -> "#2563EB"
        InventoryCategory.FROZEN -> "#0284C7"
        else -> "#1F4649"
      },
      sizePx = sizePx
    )
  }

  /**
   * Loads a square Bitmap thumbnail for a GroceryItem's photo for rendering onto the Portrait A4 Shopping List PDF canvas.
   */
  fun loadGroceryThumbnailForPdf(
    context: Context,
    item: com.example.familyos.model.GroceryItem,
    sizePx: Int = 56
  ): Bitmap {
    decodeUriToBitmap(context, item.itemPhotoUri, sizePx)?.let { return it }
    getRecipeDrawableRes(item.name)?.let { resId ->
      try {
        val raw = decodeSampledResourceBitmap(context.resources, resId, sizePx, sizePx)
        if (raw != null) {
          val scaled = Bitmap.createScaledBitmap(raw, sizePx, sizePx, true)
          if (scaled !== raw) raw.recycle()
          return scaled
        }
      } catch (_: Exception) {}
    }
    try {
      val raw = decodeSampledResourceBitmap(context.resources, DRAWABLE_GROCERY_PANTRY, sizePx, sizePx)
      if (raw != null) {
        val scaled = Bitmap.createScaledBitmap(raw, sizePx, sizePx, true)
        if (scaled !== raw) raw.recycle()
        val out = scaled.copy(Bitmap.Config.ARGB_8888, true)
        if (out !== scaled) scaled.recycle()
        val c = Canvas(out)
        val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = when (item.category) {
            InventoryCategory.PRODUCE -> Color.argb(135, 5, 150, 105)
            InventoryCategory.MEAT_SEAFOOD -> Color.argb(135, 225, 29, 72)
            InventoryCategory.DAIRY -> Color.argb(135, 37, 99, 235)
            InventoryCategory.FROZEN -> Color.argb(135, 2, 132, 199)
            else -> Color.argb(135, 31, 70, 73)
          }
          style = Paint.Style.FILL
        }
        c.drawRoundRect(RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), 10f, 10f, overlayPaint)
        val tPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = sizePx * 0.36f
          typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
          textAlign = Paint.Align.CENTER
        }
        c.drawText(item.name.take(2).uppercase(Locale.US), sizePx / 2f, sizePx * 0.62f, tPaint)
        return out
      }
    } catch (_: Exception) {}
    return renderFallbackBadgeBitmap(
      label = item.name.take(2).uppercase(Locale.US),
      bgHex = when (item.category) {
        InventoryCategory.PRODUCE -> "#059669"
        InventoryCategory.MEAT_SEAFOOD -> "#E11D48"
        InventoryCategory.DAIRY -> "#2563EB"
        InventoryCategory.FROZEN -> "#0284C7"
        else -> "#1F4649"
      },
      sizePx = sizePx
    )
  }

  /**
   * Loads a square Bitmap thumbnail for an InventoryItem's storage location photo for the Portrait A4 PDF canvas.
   */
  fun loadLocationThumbnailForPdf(
    context: Context,
    item: InventoryItem,
    sizePx: Int = 72
  ): Bitmap {
    decodeUriToBitmap(context, item.locationPhotoUri, sizePx)?.let { return it }
    try {
      val raw = decodeSampledResourceBitmap(context.resources, DRAWABLE_GROCERY_PANTRY, sizePx, sizePx)
      if (raw != null) {
        val scaled = Bitmap.createScaledBitmap(raw, sizePx, sizePx, true)
        if (scaled !== raw) raw.recycle()
        val out = scaled.copy(Bitmap.Config.ARGB_8888, true)
        if (out !== scaled) scaled.recycle()
        val c = Canvas(out)
        val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.argb(120, 15, 23, 42)
          style = Paint.Style.FILL
        }
        c.drawRect(0f, sizePx * 0.62f, sizePx.toFloat(), sizePx.toFloat(), overlayPaint)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = sizePx * 0.24f
          typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
          textAlign = Paint.Align.CENTER
        }
        c.drawText(
          item.location.displayName.take(6).uppercase(Locale.US),
          sizePx / 2f,
          sizePx * 0.88f,
          textPaint
        )
        return out
      }
    } catch (_: Exception) {}

    return renderFallbackBadgeBitmap(
      label = item.location.displayName.take(3).uppercase(Locale.US),
      bgHex = "#0F172A",
      sizePx = sizePx
    )
  }

  private fun decodeUriToBitmap(context: Context, uriStr: String, sizePx: Int): Bitmap? {
    if (uriStr.isBlank()) return null
    return try {
      val uri = Uri.parse(uriStr)
      val safeSize = sizePx.coerceAtLeast(16)
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      when (uri.scheme) {
        "file" -> uri.path?.let { BitmapFactory.decodeFile(it, bounds) }
        "content" -> context.contentResolver.openInputStream(uri)?.use {
          BitmapFactory.decodeStream(it, null, bounds)
        }
        else -> return null
      }
      val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = if (bounds.outWidth > 0 && bounds.outHeight > 0) {
          calculateInSampleSize(bounds.outWidth, bounds.outHeight, safeSize, safeSize)
        } else {
          1
        }
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
      val raw = when (uri.scheme) {
        "file" -> uri.path?.let { BitmapFactory.decodeFile(it, decodeOpts) }
        "content" -> context.contentResolver.openInputStream(uri)?.use {
          BitmapFactory.decodeStream(it, null, decodeOpts)
        }
        else -> null
      }
      if (raw != null) {
        val scaled = Bitmap.createScaledBitmap(raw, safeSize, safeSize, true)
        if (scaled !== raw) raw.recycle()
        scaled
      } else {
        null
      }
    } catch (_: Exception) {
      null
    }
  }

  private fun renderFallbackBadgeBitmap(label: String, bgHex: String, sizePx: Int): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor(bgHex)
      style = Paint.Style.FILL
    }
    c.drawRoundRect(RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), 12f, 12f, bgPaint)
    val tPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = sizePx * 0.38f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    c.drawText(label, sizePx / 2f, sizePx * 0.63f, tPaint)
    return bmp
  }

  /**
   * Loads a crisp, center-cropped dish photo Bitmap for a Recipe Book A4 PDF page.
   * Mirrors the on-screen RecipePhoto resolution priority so the printed book always matches
   * what the family sees in the app:
   * 1. Runtime custom photo override (`recipe_id:{id}` or `recipe:{title}`)
   * 2. Recipe's exact local `file://` / `content://` / bare path or `syncedPhotoData`
   * 3. Built-in HD culinary drawable matching the recipe title
   * 4. Recipe's remote `https://` photo URL (safely fetched off main thread with short timeout)
   * 5. Curated culinary photo URL or category-styled kitchen artwork fallback (never blank)
   */
  fun loadRecipePhotoForBookPdf(
    context: Context,
    recipe: Recipe,
    targetWidthPx: Int = 560,
    targetHeightPx: Int = 374
  ): Bitmap {
    val safeW = targetWidthPx.coerceAtLeast(120)
    val safeH = targetHeightPx.coerceAtLeast(90)
    val maxEdge = maxOf(safeW, safeH)

    fun decodeFromSourceString(source: String): Bitmap? {
      val clean = source.trim()
      if (clean.isBlank()) return null
      // Local file:// or content:// via RecipeMediaPipeline
      if (clean.startsWith("file://") || clean.startsWith("content://")) {
        RecipeMediaPipeline.decodeRecipePhotoBitmap(
          context = context,
          photoUri = clean,
          syncedPhotoData = "",
          maxEdgePx = maxEdge
        )?.let { return it }
      }
      // Bare local file path
      if (clean.startsWith("/")) {
        val file = File(clean)
        if (file.exists() && file.length() > 0L) {
          runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val opts = BitmapFactory.Options().apply {
              inSampleSize = if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                calculateInSampleSize(bounds.outWidth, bounds.outHeight, safeW, safeH)
              } else 1
              inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
          }.getOrNull()?.let { return it }
        }
      }
      // Remote HTTP(S) URL (never block or crash on main thread)
      if (clean.startsWith("https://", ignoreCase = true) || clean.startsWith("http://", ignoreCase = true)) {
        fetchRemoteBitmapSafely(clean, safeW, safeH)?.let { return it }
      }
      return null
    }

    // 1. Custom runtime override
    val overrideUri = getCustomOverride("recipe_id:${recipe.id}")
      ?: getCustomOverride("recipe:${recipe.title}")
    if (!overrideUri.isNullOrBlank()) {
      decodeFromSourceString(overrideUri)?.let { raw ->
        return centerCropBitmapAndRecycleSource(raw, safeW, safeH)
      }
    }

    // 2. Exact recipe local file / content URI / materialized syncedPhotoData
    val materialized = RecipeMediaPipeline.materializeSyncedPhotoIfNeeded(context, recipe)
    if (materialized.photoUri.isNotBlank() &&
      !materialized.photoUri.startsWith("http://", ignoreCase = true) &&
      !materialized.photoUri.startsWith("https://", ignoreCase = true)
    ) {
      decodeFromSourceString(materialized.photoUri)?.let { raw ->
        return centerCropBitmapAndRecycleSource(raw, safeW, safeH)
      }
    }
    if (materialized.syncedPhotoData.isNotBlank()) {
      RecipeMediaPipeline.decodeRecipePhotoBitmap(
        context = context,
        photoUri = "",
        syncedPhotoData = materialized.syncedPhotoData,
        maxEdgePx = maxEdge
      )?.let { raw ->
        return centerCropBitmapAndRecycleSource(raw, safeW, safeH)
      }
    }

    // 3. Remote photoUri explicitly stored on recipe
    if (materialized.photoUri.startsWith("https://", ignoreCase = true) ||
      materialized.photoUri.startsWith("http://", ignoreCase = true)
    ) {
      decodeFromSourceString(materialized.photoUri)?.let { raw ->
        return centerCropBitmapAndRecycleSource(raw, safeW, safeH)
      }
    }

    // 4. Built-in HD culinary drawable for known dishes
    getRecipeDrawableRes(recipe.title)?.let { resId ->
      decodeSampledResourceBitmap(context.resources, resId, safeW, safeH)?.let { raw ->
        return centerCropBitmapAndRecycleSource(raw, safeW, safeH)
      }
    }

    // 5. Curated culinary remote photo fallback (matching on-screen RecipePhoto)
    val curatedUrl = getFoodPhotoUrl(recipe.title)
    if (curatedUrl.isNotBlank()) {
      fetchRemoteBitmapSafely(curatedUrl, safeW, safeH)?.let { raw ->
        return centerCropBitmapAndRecycleSource(raw, safeW, safeH)
      }
    }

    // 6. Guaranteed offline visual fallback using category-appropriate bundled kitchen photo
    val fallbackRes = when (recipe.category) {
      RecipeCategory.BREAKFAST -> DRAWABLE_PANCAKES
      RecipeCategory.LUNCH -> DRAWABLE_FAJITAS
      RecipeCategory.DINNER -> DRAWABLE_LEMON_CHICKEN
      RecipeCategory.SNACK, RecipeCategory.DESSERT -> DRAWABLE_PANCAKES
      else -> DRAWABLE_GROCERY_PANTRY
    }
    decodeSampledResourceBitmap(context.resources, fallbackRes, safeW, safeH)?.let { raw ->
      return centerCropBitmapAndRecycleSource(raw, safeW, safeH)
    }

    // Last-resort editorial color card (never returns null)
    return renderFallbackBadgeBitmap(
      label = recipe.title.take(2).uppercase(Locale.US),
      bgHex = "#1F4649",
      sizePx = safeH
    )
  }

  private fun fetchRemoteBitmapSafely(urlStr: String, reqWidth: Int, reqHeight: Int): Bitmap? {
    val fetchBlock = {
      runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
          connectTimeout = 2500
          readTimeout = 3500
          instanceFollowRedirects = true
          setRequestProperty("User-Agent", "FamilyOS-Android")
        }
        try {
          if (conn.responseCode in 200..299) {
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.size >= 128) {
              val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
              BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
              val opts = BitmapFactory.Options().apply {
                inSampleSize = if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                  calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
                } else 1
                inPreferredConfig = Bitmap.Config.ARGB_8888
              }
              BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            } else {
              null
            }
          } else {
            null
          }
        } finally {
          conn.disconnect()
        }
      }.getOrNull()
    }

    return if (Looper.myLooper() == Looper.getMainLooper()) {
      val executor = Executors.newSingleThreadExecutor()
      try {
        executor.submit<Bitmap?>(fetchBlock).get(4, TimeUnit.SECONDS)
      } catch (_: Exception) {
        null
      } finally {
        executor.shutdownNow()
      }
    } else {
      fetchBlock()
    }
  }

  private fun centerCropBitmapAndRecycleSource(source: Bitmap, targetW: Int, targetH: Int): Bitmap {
    if (source.width == targetW && source.height == targetH) return source
    val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val scale = maxOf(targetW.toFloat() / source.width.toFloat(), targetH.toFloat() / source.height.toFloat())
    val drawW = source.width * scale
    val drawH = source.height * scale
    val left = (targetW - drawW) / 2f
    val top = (targetH - drawH) / 2f
    canvas.drawBitmap(
      source,
      null,
      RectF(left, top, left + drawW, top + drawH),
      Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    )
    if (!source.isRecycled) source.recycle()
    return out
  }
}
