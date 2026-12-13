package com.example.familyos.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.net.Uri
import com.example.familyos.model.WardrobeCategory
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Garment Visuals & Silhouette Helper for Wardrobe & Outfits:
 * 1. Persists uploaded original garment photos cleanly into local app storage (`filesDir/wardrobe_photos/`)
 *    without modifying or attempting to remove the photo's background.
 * 2. Maps human-readable garment color names to ARGB color integers for silhouette tinting & color harmony.
 * 3. Renders clean color-tinted garment silhouettes as fallback artwork when no photo is uploaded.
 */
object GarmentCutoutProcessor {

  /**
   * Computes perceptual Euclidean RGB distance between two ARGB colors (0..441).
   */
  fun colorDistance(c1: Int, c2: Int): Double {
    val r1 = (c1 shr 16) and 0xFF
    val g1 = (c1 shr 8) and 0xFF
    val b1 = c1 and 0xFF
    val r2 = (c2 shr 16) and 0xFF
    val g2 = (c2 shr 8) and 0xFF
    val b2 = c2 and 0xFF
    val dr = (r1 - r2).toDouble()
    val dg = (g1 - g2).toDouble()
    val db = (b1 - b2).toDouble()
    return sqrt(dr * dr * 0.30 + dg * dg * 0.59 + db * db * 0.11) * 1.732
  }

  /**
   * Copies an uploaded garment photo from [sourceUriString] into persistent app storage
   * (`filesDir/wardrobe_photos/`) as a clean, right-sized JPEG while keeping the original
   * image intact without any background removal.
   */
  fun saveOriginalGarmentPhotoUri(
    context: Context,
    sourceUriString: String,
    garmentId: String
  ): String? {
    if (sourceUriString.isBlank()) return null
    return runCatching {
      val uri = Uri.parse(sourceUriString)
      val maxDim = 1080

      fun openStream() = when (uri.scheme?.lowercase(Locale.US)) {
        "file" -> uri.path?.let { File(it).inputStream() }
        else -> context.contentResolver.openInputStream(uri)
      }

      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      openStream()?.use { stream -> BitmapFactory.decodeStream(stream, null, bounds) } ?: return null

      var sampleSize = 1
      if (bounds.outWidth > maxDim || bounds.outHeight > maxDim) {
        val halfW = (bounds.outWidth / 2).coerceAtLeast(1)
        val halfH = (bounds.outHeight / 2).coerceAtLeast(1)
        while ((halfW / sampleSize) >= maxDim && (halfH / sampleSize) >= maxDim) {
          sampleSize *= 2
        }
      }

      val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize.coerceAtLeast(1)
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
      val rawBitmap = openStream()?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      } ?: return null

      var scaled: Bitmap? = null
      try {
        scaled = if (rawBitmap.width > maxDim || rawBitmap.height > maxDim) {
          val ratio = min(maxDim.toFloat() / rawBitmap.width, maxDim.toFloat() / rawBitmap.height)
          val targetW = (rawBitmap.width * ratio).toInt().coerceAtLeast(32)
          val targetH = (rawBitmap.height * ratio).toInt().coerceAtLeast(32)
          Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true)
        } else {
          rawBitmap
        }

        val dir = File(context.filesDir, "wardrobe_photos").apply { mkdirs() }
        val cleanId = garmentId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "garment" }
        val outFile = File(dir, "garment_${cleanId}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { out ->
          scaled.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        Uri.fromFile(outFile).toString()
      } finally {
        if (scaled != null && scaled !== rawBitmap && !scaled.isRecycled) scaled.recycle()
        if (!rawBitmap.isRecycled) rawBitmap.recycle()
      }
    }.getOrNull()
  }

  /**
   * Maps a human-readable garment color name (e.g., "Ivory", "Indigo", "Forest Sage", "Ochre")
   * to an ARGB color integer for fallback garment silhouettes and color harmony scoring.
   */
  fun resolveGarmentPrimaryColorInt(colorName: String): Int {
    val lower = colorName.trim().lowercase(Locale.US)
    return when {
      lower.contains("ivory") || lower.contains("cream") || lower.contains("ecru") -> 0xFFF5F0E6.toInt()
      lower.contains("oatmeal") || lower.contains("beige") || lower.contains("sand") || lower.contains("linen") -> 0xFFDFD3C3.toInt()
      lower.contains("camel") || lower.contains("tan") || lower.contains("khaki") -> 0xFFC19A6B.toInt()
      lower.contains("ochre") || lower.contains("mustard") || lower.contains("gold") || lower.contains("amber") -> 0xFFD99B26.toInt()
      lower.contains("terracotta") || lower.contains("rust") || lower.contains("coral") -> 0xFFC85A32.toInt()
      lower.contains("red") || lower.contains("crimson") || lower.contains("burgundy") || lower.contains("wine") -> 0xFF8B2635.toInt()
      lower.contains("rose") || lower.contains("blush") || lower.contains("pink") -> 0xFFD98A9C.toInt()
      lower.contains("plum") || lower.contains("violet") || lower.contains("lavender") -> 0xFF6D4C7D.toInt()
      lower.contains("indigo") || lower.contains("denim") -> 0xFF2E4A7D.toInt()
      lower.contains("navy") || lower.contains("midnight") -> 0xFF1D2D50.toInt()
      lower.contains("sky") || lower.contains("blue") || lower.contains("chambray") -> 0xFF5B8FB9.toInt()
      lower.contains("forest") || lower.contains("sage") || lower.contains("olive") || lower.contains("emerald") || lower.contains("green") -> 0xFF4A6B5D.toInt()
      lower.contains("charcoal") || lower.contains("slate") || lower.contains("grey") || lower.contains("gray") -> 0xFF495464.toInt()
      lower.contains("black") || lower.contains("onyx") -> 0xFF222831.toInt()
      lower.contains("brown") || lower.contains("espresso") || lower.contains("walnut") || lower.contains("leather") -> 0xFF5C3D2E.toInt()
      lower.contains("white") -> 0xFFFAFAFA.toInt()
      else -> 0xFF52796F.toInt()
    }
  }

  /**
   * Renders a crisp color-tinted garment silhouette Bitmap tailored to [category] and tinted
   * with [colorName] for garments that do not have an uploaded photo.
   */
  fun renderVectorSilhouetteCutoutBitmap(
    category: WardrobeCategory,
    colorName: String,
    width: Int = 220,
    height: Int = 220
  ): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.TRANSPARENT)

    val baseColor = resolveGarmentPrimaryColorInt(colorName)
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = baseColor
      style = Paint.Style.FILL
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(
        220,
        (Color.red(baseColor) * 0.62f).toInt(),
        (Color.green(baseColor) * 0.62f).toInt(),
        (Color.blue(baseColor) * 0.62f).toInt()
      )
      style = Paint.Style.STROKE
      strokeWidth = 5f
    }
    val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(
        110,
        min(255, Color.red(baseColor) + 45),
        min(255, Color.green(baseColor) + 45),
        min(255, Color.blue(baseColor) + 45)
      )
      style = Paint.Style.STROKE
      strokeWidth = 3f
    }

    val w = width.toFloat()
    val h = height.toFloat()

    when (category) {
      WardrobeCategory.CAPS -> {
        val crownRect = RectF(w * 0.20f, h * 0.24f, w * 0.78f, h * 0.72f)
        canvas.drawArc(crownRect, 180f, 180f, true, fillPaint)
        canvas.drawArc(crownRect, 180f, 180f, true, strokePaint)
        val visorPath = Path().apply {
          moveTo(w * 0.20f, h * 0.48f)
          quadTo(w * 0.55f, h * 0.46f, w * 0.90f, h * 0.58f)
          quadTo(w * 0.60f, h * 0.64f, w * 0.20f, h * 0.52f)
          close()
        }
        canvas.drawPath(visorPath, fillPaint)
        canvas.drawPath(visorPath, strokePaint)
      }

      WardrobeCategory.SCARFS -> {
        val loopRect = RectF(w * 0.24f, h * 0.18f, w * 0.76f, h * 0.50f)
        canvas.drawRoundRect(loopRect, 34f, 34f, fillPaint)
        canvas.drawRoundRect(loopRect, 34f, 34f, strokePaint)
        val leftTail = RectF(w * 0.30f, h * 0.42f, w * 0.47f, h * 0.84f)
        val rightTail = RectF(w * 0.52f, h * 0.40f, w * 0.70f, h * 0.78f)
        canvas.drawRoundRect(leftTail, 14f, 14f, fillPaint)
        canvas.drawRoundRect(leftTail, 14f, 14f, strokePaint)
        canvas.drawRoundRect(rightTail, 14f, 14f, fillPaint)
        canvas.drawRoundRect(rightTail, 14f, 14f, strokePaint)
      }

      WardrobeCategory.BOTTOMS -> {
        val pantsPath = Path().apply {
          moveTo(w * 0.28f, h * 0.12f)
          lineTo(w * 0.72f, h * 0.12f)
          lineTo(w * 0.78f, h * 0.88f)
          lineTo(w * 0.55f, h * 0.88f)
          lineTo(w * 0.50f, h * 0.38f)
          lineTo(w * 0.45f, h * 0.88f)
          lineTo(w * 0.22f, h * 0.88f)
          close()
        }
        canvas.drawPath(pantsPath, fillPaint)
        canvas.drawPath(pantsPath, strokePaint)
        canvas.drawLine(w * 0.28f, h * 0.20f, w * 0.72f, h * 0.20f, detailPaint)
      }

      WardrobeCategory.DRESSES_SUITS -> {
        val dressPath = Path().apply {
          moveTo(w * 0.34f, h * 0.12f)
          lineTo(w * 0.43f, h * 0.18f)
          lineTo(w * 0.57f, h * 0.18f)
          lineTo(w * 0.66f, h * 0.12f)
          lineTo(w * 0.74f, h * 0.28f)
          lineTo(w * 0.64f, h * 0.42f)
          lineTo(w * 0.84f, h * 0.88f)
          lineTo(w * 0.16f, h * 0.88f)
          lineTo(w * 0.36f, h * 0.42f)
          lineTo(w * 0.26f, h * 0.28f)
          close()
        }
        canvas.drawPath(dressPath, fillPaint)
        canvas.drawPath(dressPath, strokePaint)
        canvas.drawLine(w * 0.36f, h * 0.42f, w * 0.64f, h * 0.42f, detailPaint)
      }

      WardrobeCategory.SHOES -> {
        val shoePath = Path().apply {
          moveTo(w * 0.16f, h * 0.42f)
          lineTo(w * 0.48f, h * 0.42f)
          lineTo(w * 0.64f, h * 0.56f)
          quadTo(w * 0.88f, h * 0.58f, w * 0.88f, h * 0.74f)
          lineTo(w * 0.14f, h * 0.74f)
          close()
        }
        canvas.drawPath(shoePath, fillPaint)
        canvas.drawPath(shoePath, strokePaint)
        canvas.drawLine(w * 0.14f, h * 0.69f, w * 0.88f, h * 0.69f, detailPaint)
      }

      WardrobeCategory.OUTERWEAR -> {
        val coatPath = Path().apply {
          moveTo(w * 0.32f, h * 0.14f)
          lineTo(w * 0.68f, h * 0.14f)
          lineTo(w * 0.90f, h * 0.42f)
          lineTo(w * 0.78f, h * 0.52f)
          lineTo(w * 0.70f, h * 0.36f)
          lineTo(w * 0.72f, h * 0.86f)
          lineTo(w * 0.28f, h * 0.86f)
          lineTo(w * 0.30f, h * 0.36f)
          lineTo(w * 0.22f, h * 0.52f)
          lineTo(w * 0.10f, h * 0.42f)
          close()
        }
        canvas.drawPath(coatPath, fillPaint)
        canvas.drawPath(coatPath, strokePaint)
        canvas.drawLine(w * 0.50f, h * 0.18f, w * 0.50f, h * 0.86f, strokePaint)
      }

      else -> {
        val topPath = Path().apply {
          moveTo(w * 0.32f, h * 0.16f)
          quadTo(w * 0.50f, h * 0.24f, w * 0.68f, h * 0.16f)
          lineTo(w * 0.88f, h * 0.36f)
          lineTo(w * 0.76f, h * 0.48f)
          lineTo(w * 0.68f, h * 0.38f)
          lineTo(w * 0.68f, h * 0.84f)
          lineTo(w * 0.32f, h * 0.84f)
          lineTo(w * 0.32f, h * 0.38f)
          lineTo(w * 0.24f, h * 0.48f)
          lineTo(w * 0.12f, h * 0.36f)
          close()
        }
        canvas.drawPath(topPath, fillPaint)
        canvas.drawPath(topPath, strokePaint)
      }
    }

    return bmp
  }
}
