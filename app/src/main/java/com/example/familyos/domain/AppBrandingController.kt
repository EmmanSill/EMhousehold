package com.example.familyos.domain

import android.app.Activity
import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.IconCompat
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.LauncherIconPreset
import com.example.familyos.model.LauncherPhotoFrameStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

enum class HomeIconPinResult {
  PIN_REQUESTED,
  UPDATED_IN_PLACE,
  UNSUPPORTED_LAUNCHER,
  NO_CUSTOM_PHOTO,
  FAILED
}

data class ProcessedBrandIcon(
  val fullIconFile: File,
  val thumbnailFile: File,
  val syncBase64: String,
  val fullWidth: Int,
  val fullHeight: Int,
  val thumbWidth: Int,
  val thumbHeight: Int
)

/**
 * Handles Play-compliant photo-picker logo & launcher icon processing (512x512 square PNG +
 * 192x192 print/widget thumbnail PNG in internal storage plus compact Base64 for real-time
 * Firestore sync across household devices), safe adaptive `<activity-alias>` launcher icon preset
 * switching, native Android pinned Home screen launcher shortcuts with adaptive safe-zone framing,
 * and dynamic `ActivityManager.TaskDescription` branding for Android's Recent Apps switcher.
 */
object AppBrandingController {

  const val CUSTOM_HOME_SHORTCUT_ID = "familyos_custom_home_launcher_icon"
  const val FULL_ICON_SIZE_PX = 512
  const val THUMBNAIL_ICON_SIZE_PX = 192
  private const val TAG = "AppBrandingController"
  private const val BRANDING_DIR_NAME = "branding"
  private const val CUSTOM_ICON_512_FILENAME = "custom_brand_icon_512.png"
  private const val CUSTOM_THUMB_192_FILENAME = "custom_brand_thumb_192.png"
  private const val TARGET_LOGO_PX = THUMBNAIL_ICON_SIZE_PX
  private const val FALLBACK_LOGO_PX = 144
  private const val TARGET_LAUNCHER_PX = THUMBNAIL_ICON_SIZE_PX
  private const val FALLBACK_LAUNCHER_PX = 144
  private const val ADAPTIVE_CANVAS_PX = 216
  private const val MAX_RAW_BYTES = 11500

  /**
   * Decodes a user-selected image URI via Android's zero-permission Photo Picker, center-crops it
   * into a square emblem, and compresses it to a compact Base64 string bounded within
   * [AppBrandingConfig.MAX_LOGO_BASE64_CHARS] so it syncs reliably to all household members.
   */
  suspend fun compressLogoFromUri(context: Context, uri: Uri): Result<String> =
    compressSquareImageFromUri(
      context = context,
      uri = uri,
      primaryPx = TARGET_LOGO_PX,
      fallbackPx = FALLBACK_LOGO_PX,
      maxBase64Chars = AppBrandingConfig.MAX_LOGO_BASE64_CHARS
    )

  /**
   * Decodes and compresses a user-selected Home screen launcher photo into a crisp square bitmap
   * bounded within [AppBrandingConfig.MAX_LAUNCHER_ICON_BASE64_CHARS] for household cloud sync.
   */
  suspend fun compressLauncherIconFromUri(context: Context, uri: Uri): Result<String> =
    compressSquareImageFromUri(
      context = context,
      uri = uri,
      primaryPx = TARGET_LAUNCHER_PX,
      fallbackPx = FALLBACK_LAUNCHER_PX,
      maxBase64Chars = AppBrandingConfig.MAX_LAUNCHER_ICON_BASE64_CHARS
    )

  fun getBrandingDirectory(context: Context): File =
    File(context.applicationContext.filesDir, BRANDING_DIR_NAME).apply {
      if (!exists()) mkdirs()
    }

  fun getCustomIcon512File(context: Context): File =
    File(getBrandingDirectory(context), CUSTOM_ICON_512_FILENAME)

  fun getCustomThumbnail192File(context: Context): File =
    File(getBrandingDirectory(context), CUSTOM_THUMB_192_FILENAME)

  /**
   * Center-crops any uploaded bitmap to a clean square, writes a 512x512 square PNG (for launcher
   * shortcuts & Recent Apps) and a 192x192 thumbnail PNG (for widgets & printouts) into internal
   * app storage, and produces a compact Base64 payload bounded within [maxBase64Chars] for
   * Firestore household sync.
   */
  fun processAndPersistCustomIcon(
    context: Context,
    sourceBitmap: Bitmap,
    maxBase64Chars: Int = AppBrandingConfig.MAX_LOGO_BASE64_CHARS
  ): Result<ProcessedBrandIcon> = runCatching {
    require(sourceBitmap.width > 0 && sourceBitmap.height > 0) {
      "Selected image has invalid dimensions."
    }

    val side = min(sourceBitmap.width, sourceBitmap.height).coerceAtLeast(1)
    val xOff = ((sourceBitmap.width - side) / 2).coerceAtLeast(0)
    val yOff = ((sourceBitmap.height - side) / 2).coerceAtLeast(0)
    val cropped = Bitmap.createBitmap(sourceBitmap, xOff, yOff, side, side)

    val full512 = Bitmap.createScaledBitmap(cropped, FULL_ICON_SIZE_PX, FULL_ICON_SIZE_PX, true)
    if (cropped !== sourceBitmap && cropped !== full512 && !cropped.isRecycled) {
      cropped.recycle()
    }

    val thumb192 = Bitmap.createScaledBitmap(full512, THUMBNAIL_ICON_SIZE_PX, THUMBNAIL_ICON_SIZE_PX, true)

    val fullFile = getCustomIcon512File(context)
    val thumbFile = getCustomThumbnail192File(context)
    writePngFile(full512, fullFile)
    writePngFile(thumb192, thumbFile)

    val encoded = compressWithinBudget(thumb192, maxBase64Chars) ?: run {
      val smaller = Bitmap.createScaledBitmap(thumb192, FALLBACK_LOGO_PX, FALLBACK_LOGO_PX, true)
      try {
        compressWithinBudget(smaller, maxBase64Chars, forceLowest = true)
      } finally {
        if (smaller !== thumb192 && !smaller.isRecycled) smaller.recycle()
      }
    }

    if (full512 !== sourceBitmap && !full512.isRecycled) full512.recycle()
    if (thumb192 !== sourceBitmap && !thumb192.isRecycled) thumb192.recycle()

    val syncBase64 = encoded
      ?: throw IllegalArgumentException("Image is too complex to encode as a compact icon.")

    savePersistedIconHash(context, syncBase64.hashCode())

    ProcessedBrandIcon(
      fullIconFile = fullFile,
      thumbnailFile = thumbFile,
      syncBase64 = syncBase64,
      fullWidth = FULL_ICON_SIZE_PX,
      fullHeight = FULL_ICON_SIZE_PX,
      thumbWidth = THUMBNAIL_ICON_SIZE_PX,
      thumbHeight = THUMBNAIL_ICON_SIZE_PX
    )
  }

  private fun writePngFile(bitmap: Bitmap, destination: File) {
    destination.parentFile?.let { parent ->
      if (!parent.exists()) parent.mkdirs()
    }
    FileOutputStream(destination).use { out ->
      check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
        "Failed to encode PNG to ${destination.name}"
      }
      out.flush()
    }
  }

  fun loadCustomIcon512(context: Context): Bitmap? {
    val file = getCustomIcon512File(context)
    if (!file.exists() || file.length() <= 0L) return null
    return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
  }

  fun loadCustomThumbnail192(context: Context): Bitmap? {
    val file = getCustomThumbnail192File(context)
    if (!file.exists() || file.length() <= 0L) return null
    return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
  }

  fun clearPersistedCustomIcons(context: Context) {
    runCatching {
      getCustomIcon512File(context).delete()
      getCustomThumbnail192File(context).delete()
      context.applicationContext
        .getSharedPreferences(PREFS_BRANDING_CACHE, Context.MODE_PRIVATE)
        .edit()
        .remove(KEY_LOCAL_ICON_HASH)
        .apply()
    }
  }

  private fun savePersistedIconHash(context: Context, hash: Int) {
    runCatching {
      context.applicationContext
        .getSharedPreferences(PREFS_BRANDING_CACHE, Context.MODE_PRIVATE)
        .edit()
        .putInt(KEY_LOCAL_ICON_HASH, hash)
        .apply()
    }
  }

  private fun getPersistedIconHash(context: Context): Int? {
    val prefs = context.applicationContext
      .getSharedPreferences(PREFS_BRANDING_CACHE, Context.MODE_PRIVATE)
    return if (prefs.contains(KEY_LOCAL_ICON_HASH)) prefs.getInt(KEY_LOCAL_ICON_HASH, 0) else null
  }

  /**
   * Ensures internal storage PNGs (512x512 + 192x192) match the active [AppBrandingConfig].
   * When a household member receives synced branding from Firestore, this materializes the local
   * square PNGs cleanly; when custom branding is cleared/reset, it deletes stale files.
   */
  fun syncLocalIconCacheWithBranding(context: Context, branding: AppBrandingConfig) {
    val clean = branding.sanitized()
    if (!clean.hasCustomPhoto) {
      clearPersistedCustomIcons(context)
      return
    }
    val expectedHash = clean.logoPhotoBase64.hashCode()
    val fullFile = getCustomIcon512File(context)
    val thumbFile = getCustomThumbnail192File(context)
    val alreadyFresh = getPersistedIconHash(context) == expectedHash &&
      fullFile.exists() && fullFile.length() > 0L &&
      thumbFile.exists() && thumbFile.length() > 0L
    if (alreadyFresh) return

    val decoded = decodeLogoBitmap(clean.logoPhotoBase64) ?: return
    try {
      val side = min(decoded.width, decoded.height).coerceAtLeast(1)
      val xOff = ((decoded.width - side) / 2).coerceAtLeast(0)
      val yOff = ((decoded.height - side) / 2).coerceAtLeast(0)
      val cropped = Bitmap.createBitmap(decoded, xOff, yOff, side, side)
      val full512 = Bitmap.createScaledBitmap(cropped, FULL_ICON_SIZE_PX, FULL_ICON_SIZE_PX, true)
      val thumb192 = Bitmap.createScaledBitmap(cropped, THUMBNAIL_ICON_SIZE_PX, THUMBNAIL_ICON_SIZE_PX, true)
      runCatching {
        writePngFile(full512, fullFile)
        writePngFile(thumb192, thumbFile)
        savePersistedIconHash(context, expectedHash)
      }
      if (cropped !== decoded && !cropped.isRecycled) cropped.recycle()
      if (full512 !== decoded && !full512.isRecycled) full512.recycle()
      if (thumb192 !== decoded && !thumb192.isRecycled) thumb192.recycle()
    } finally {
      if (!decoded.isRecycled) decoded.recycle()
    }
  }

  /**
   * Returns the highest-quality local bitmap matching [branding]: prefers the crisp local
   * internal-storage PNG (512x512 when [preferHighRes] is true, 192x192 thumbnail otherwise)
   * whenever its hash matches the active branding, and seamlessly falls back to decoding the
   * cloud-synced Base64 string.
   */
  fun loadBestLogoBitmap(
    context: Context?,
    branding: AppBrandingConfig,
    preferHighRes: Boolean = false
  ): Bitmap? {
    val clean = branding.sanitized()
    if (!clean.hasCustomPhoto) return null
    if (context != null && getPersistedIconHash(context) == clean.logoPhotoBase64.hashCode()) {
      val localBmp = if (preferHighRes) {
        loadCustomIcon512(context) ?: loadCustomThumbnail192(context)
      } else {
        loadCustomThumbnail192(context) ?: loadCustomIcon512(context)
      }
      if (localBmp != null) return localBmp
    }
    return decodeLogoBitmap(clean.logoPhotoBase64)
  }

  private suspend fun compressSquareImageFromUri(
    context: Context,
    uri: Uri,
    primaryPx: Int,
    fallbackPx: Int,
    maxBase64Chars: Int
  ): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
      } ?: throw IllegalArgumentException("Could not open selected image.")

      val srcW = bounds.outWidth
      val srcH = bounds.outHeight
      if (srcW <= 0 || srcH <= 0) {
        throw IllegalArgumentException("Selected file is not a valid image.")
      }

      var sampleSize = 1
      val maxDim = maxOf(srcW, srcH)
      while (maxDim / sampleSize > 1024) {
        sampleSize *= 2
      }

      val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
      val sampled = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      } ?: throw IllegalArgumentException("Could not decode selected image.")

      try {
        processAndPersistCustomIcon(
          context = context,
          sourceBitmap = sampled,
          maxBase64Chars = maxBase64Chars
        ).getOrThrow().syncBase64
      } finally {
        if (!sampled.isRecycled) sampled.recycle()
      }
    }
  }

  private fun compressWithinBudget(
    bitmap: Bitmap,
    maxBase64Chars: Int,
    forceLowest: Boolean = false
  ): String? {
    val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      Bitmap.CompressFormat.WEBP_LOSSY
    } else {
      @Suppress("DEPRECATION")
      Bitmap.CompressFormat.WEBP
    }
    val qualities = listOf(84, 70, 56, 42)
    for (q in qualities) {
      val out = ByteArrayOutputStream()
      bitmap.compress(format, q, out)
      val bytes = out.toByteArray()
      if (bytes.size <= MAX_RAW_BYTES) {
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        if (b64.length <= maxBase64Chars) {
          return b64
        }
      }
    }
    if (forceLowest) {
      val out = ByteArrayOutputStream()
      bitmap.compress(Bitmap.CompressFormat.JPEG, 35, out)
      val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
      if (b64.length <= maxBase64Chars) {
        return b64
      }
    }
    return null
  }

  fun decodeLogoBitmap(base64: String): Bitmap? {
    val clean = base64.trim()
    if (clean.isBlank()) return null
    return runCatching {
      val bytes = Base64.decode(clean, Base64.DEFAULT)
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
  }

  /**
   * Composites an Android adaptive icon bitmap (216x216 px = 108dp @ xhdpi) respecting the 72%
   * inner safe zone when using framed styles, or full edge-to-edge bleed when Full-Bleed is chosen.
   */
  fun buildAdaptiveLauncherBitmap(
    source: Bitmap,
    frameStyle: LauncherPhotoFrameStyle,
    moodBgArgb: Int = 0xFF122925.toInt(),
    moodAccentArgb: Int = 0xFF81C784.toInt()
  ): Bitmap {
    val size = ADAPTIVE_CANVAS_PX
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    val srcSide = min(source.width, source.height).coerceAtLeast(1)
    val srcLeft = (source.width - srcSide) / 2
    val srcTop = (source.height - srcSide) / 2
    val srcRect = Rect(srcLeft, srcTop, srcLeft + srcSide, srcTop + srcSide)

    if (frameStyle == LauncherPhotoFrameStyle.ADAPTIVE_FULL_BLEED) {
      canvas.drawBitmap(source, srcRect, Rect(0, 0, size, size), bitmapPaint)
      return out
    }

    val (topColor, bottomColor, ringColor) = when (frameStyle) {
      LauncherPhotoFrameStyle.ADAPTIVE_FRAMED_DARK -> Triple(
        0xFF102420.toInt(),
        0xFF1E3E37.toInt(),
        ColorUtils.blendARGB(moodAccentArgb, Color.WHITE, 0.2f)
      )
      LauncherPhotoFrameStyle.ADAPTIVE_FRAMED_LIGHT -> Triple(
        0xFFFCF9F4.toInt(),
        0xFFEDE6DA.toInt(),
        ColorUtils.blendARGB(moodAccentArgb, moodBgArgb, 0.35f)
      )
      LauncherPhotoFrameStyle.ADAPTIVE_FRAMED_MOOD -> Triple(
        ColorUtils.blendARGB(moodBgArgb, Color.BLACK, 0.14f),
        ColorUtils.blendARGB(moodBgArgb, moodAccentArgb, 0.24f),
        moodAccentArgb
      )
      LauncherPhotoFrameStyle.ADAPTIVE_FULL_BLEED -> Triple(moodBgArgb, moodBgArgb, moodAccentArgb)
    }

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        0f,
        0f,
        size.toFloat(),
        size.toFloat(),
        topColor,
        bottomColor,
        Shader.TileMode.CLAMP
      )
    }
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

    // Keep framed emblem inside Android's 66.7% (144px) adaptive safe zone so circular/squircle
    // launcher masks never crop faces or crests.
    val center = size / 2f
    val emblemRadius = size * 0.285f
    val clipPath = Path().apply {
      addCircle(center, center, emblemRadius, Path.Direction.CW)
    }
    val dstRect = RectF(
      center - emblemRadius,
      center - emblemRadius,
      center + emblemRadius,
      center + emblemRadius
    )

    canvas.save()
    canvas.clipPath(clipPath)
    canvas.drawBitmap(source, srcRect, dstRect, bitmapPaint)
    canvas.restore()

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 4f
      color = ColorUtils.setAlphaComponent(ringColor, 210)
    }
    canvas.drawCircle(center, center, emblemRadius + 1.5f, ringPaint)
    return out
  }

  fun isCustomHomeIconPinSupported(context: Context): Boolean {
    return runCatching {
      ShortcutManagerCompat.isRequestPinShortcutSupported(context)
    }.getOrDefault(false)
  }

  fun isCustomHomeIconPinned(context: Context): Boolean {
    return runCatching {
      ShortcutManagerCompat.getShortcuts(context, ShortcutManagerCompat.FLAG_MATCH_PINNED)
        .any { it.id == CUSTOM_HOME_SHORTCUT_ID }
    }.getOrDefault(false)
  }

  fun buildCustomLauncherShortcutInfo(
    context: Context,
    branding: AppBrandingConfig,
    moodBgArgb: Int,
    moodAccentArgb: Int
  ): ShortcutInfoCompat? {
    val clean = branding.sanitized()
    if (!clean.hasCustomLauncherPhoto) return null
    val decoded = loadBestLogoBitmap(context, clean, preferHighRes = true)
      ?: decodeLogoBitmap(clean.effectiveLauncherPhotoBase64)
      ?: return null
    val adaptiveBitmap = buildAdaptiveLauncherBitmap(
      source = decoded,
      frameStyle = clean.launcherPhotoFrameStyle,
      moodBgArgb = moodBgArgb,
      moodAccentArgb = moodAccentArgb
    )
    if (!decoded.isRecycled) {
      decoded.recycle()
    }

    val icon = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      IconCompat.createWithAdaptiveBitmap(adaptiveBitmap)
    } else {
      IconCompat.createWithBitmap(adaptiveBitmap)
    }

    val launchIntent = Intent(Intent.ACTION_MAIN).apply {
      setClassName(context.packageName, "com.example.MainActivity")
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    val label = clean.effectiveAppName
    return ShortcutInfoCompat.Builder(context, CUSTOM_HOME_SHORTCUT_ID)
      .setShortLabel(label)
      .setLongLabel(label)
      .setIcon(icon)
      .setIntent(launchIntent)
      .build()
  }

  /**
   * Pins the Admin's uploaded photo as a Home screen launcher icon via Android's native
   * `ShortcutManagerCompat.requestPinShortcut`, or silently updates the existing pinned icon in
   * place via `updateShortcuts` when already pinned (unless [forceRequestPin] is true).
   * Pass a foreground Activity [context] when requesting a pin so Android 12-16 launchers present
   * the system "Add to Home screen" sheet reliably.
   */
  fun pinOrUpdateCustomLauncherIcon(
    context: Context,
    branding: AppBrandingConfig,
    moodBgArgb: Int = 0xFF122925.toInt(),
    moodAccentArgb: Int = 0xFF81C784.toInt(),
    forceRequestPin: Boolean = false
  ): HomeIconPinResult {
    return runCatching {
      val clean = branding.sanitized()
      if (!clean.hasCustomLauncherPhoto) return HomeIconPinResult.NO_CUSTOM_PHOTO

      val shortcutInfo = buildCustomLauncherShortcutInfo(
        context = context,
        branding = clean,
        moodBgArgb = moodBgArgb,
        moodAccentArgb = moodAccentArgb
      ) ?: return HomeIconPinResult.FAILED

      val alreadyPinned = isCustomHomeIconPinned(context)
      if (alreadyPinned) {
        val updated = ShortcutManagerCompat.updateShortcuts(context, listOf(shortcutInfo))
        if (!forceRequestPin) {
          return if (updated) HomeIconPinResult.UPDATED_IN_PLACE else HomeIconPinResult.FAILED
        }
      }

      if (!isCustomHomeIconPinSupported(context)) {
        return HomeIconPinResult.UNSUPPORTED_LAUNCHER
      }

      val requested = ShortcutManagerCompat.requestPinShortcut(
        context,
        shortcutInfo,
        null
      )
      if (requested) HomeIconPinResult.PIN_REQUESTED else HomeIconPinResult.FAILED
    }.onFailure { err ->
      Log.w(TAG, "Failed to pin or update custom Home screen launcher icon", err)
    }.getOrDefault(HomeIconPinResult.FAILED)
  }

  fun refreshPinnedCustomLauncherIconIfPinned(
    context: Context,
    branding: AppBrandingConfig,
    moodBgArgb: Int = 0xFF122925.toInt(),
    moodAccentArgb: Int = 0xFF81C784.toInt()
  ): Boolean {
    return runCatching {
      if (!branding.sanitized().hasCustomLauncherPhoto) return false
      if (!isCustomHomeIconPinned(context)) return false
      val shortcutInfo = buildCustomLauncherShortcutInfo(
        context = context,
        branding = branding,
        moodBgArgb = moodBgArgb,
        moodAccentArgb = moodAccentArgb
      ) ?: return false
      ShortcutManagerCompat.updateShortcuts(context, listOf(shortcutInfo))
    }.getOrDefault(false)
  }

  /**
   * Switches the active Android `<activity-alias>` launcher icon preset safely without killing
   * the foreground task (`PackageManager.DONT_KILL_APP`). Skips redundant component toggles when
   * [preset] is already the uniquely enabled launcher icon.
   */
  fun applyLauncherIconPreset(context: Context, preset: LauncherIconPreset): Boolean {
    return runCatching {
      val pm = context.packageManager
      val pkg = context.packageName
      val targetComponent = ComponentName(pkg, preset.aliasSimpleName)

      // Verify target alias exists before disabling siblings so cold launches are never orphaned
      pm.getActivityInfo(targetComponent, PackageManager.MATCH_DISABLED_COMPONENTS)

      // Skip redundant PackageManager mutations when target is already uniquely active
      val targetState = pm.getComponentEnabledSetting(targetComponent)
      val targetAlreadyActive = targetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
        (preset == LauncherIconPreset.DEFAULT_BOTANICAL && targetState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
      val siblingsAlreadyDisabled = LauncherIconPreset.entries.all { other ->
        if (other == preset) true
        else {
          val st = runCatching {
            pm.getComponentEnabledSetting(ComponentName(pkg, other.aliasSimpleName))
          }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
          st == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
            (other != LauncherIconPreset.DEFAULT_BOTANICAL && st == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        }
      }
      if (targetAlreadyActive && siblingsAlreadyDisabled) {
        return true
      }

      pm.setComponentEnabledSetting(
        targetComponent,
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        PackageManager.DONT_KILL_APP
      )

      for (other in LauncherIconPreset.entries) {
        if (other == preset) continue
        val otherComponent = ComponentName(pkg, other.aliasSimpleName)
        runCatching {
          pm.setComponentEnabledSetting(
            otherComponent,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
          )
        }
      }
      true
    }.onFailure { err ->
      Log.w(TAG, "Failed to switch launcher icon preset to ${preset.name}", err)
    }.getOrDefault(false)
  }

  fun readActiveLauncherIconPreset(context: Context): LauncherIconPreset {
    val pm = context.packageManager
    val pkg = context.packageName
    for (preset in LauncherIconPreset.entries) {
      val state = runCatching {
        pm.getComponentEnabledSetting(ComponentName(pkg, preset.aliasSimpleName))
      }.getOrNull() ?: continue
      if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
        return preset
      }
    }
    return LauncherIconPreset.DEFAULT_BOTANICAL
  }

  /**
   * Decodes any user-picked photo URI (via Android Photo Picker) and pins it as a Home Screen
   * adaptive launcher icon on this device for any user (no admin permission required).
   */
  suspend fun pinPersonalPhotoAsHomeIcon(
    context: Context,
    photoUri: Uri,
    label: String,
    frameStyle: LauncherPhotoFrameStyle,
    moodBgArgb: Int = 0xFF122925.toInt(),
    moodAccentArgb: Int = 0xFF81C784.toInt()
  ): HomeIconPinResult = withContext(Dispatchers.IO) {
    runCatching {
      if (!isCustomHomeIconPinSupported(context)) {
        return@withContext HomeIconPinResult.UNSUPPORTED_LAUNCHER
      }
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(photoUri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
      } ?: return@withContext HomeIconPinResult.FAILED

      val srcW = bounds.outWidth
      val srcH = bounds.outHeight
      if (srcW <= 0 || srcH <= 0) return@withContext HomeIconPinResult.FAILED

      var sampleSize = 1
      val maxDim = maxOf(srcW, srcH)
      while (maxDim / sampleSize > 1024) sampleSize *= 2

      val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
      val sampled = context.contentResolver.openInputStream(photoUri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      } ?: return@withContext HomeIconPinResult.FAILED

      val adaptiveBitmap = try {
        buildAdaptiveLauncherBitmap(
          source = sampled,
          frameStyle = frameStyle,
          moodBgArgb = moodBgArgb,
          moodAccentArgb = moodAccentArgb
        )
      } finally {
        if (!sampled.isRecycled) sampled.recycle()
      }

      val icon = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        IconCompat.createWithAdaptiveBitmap(adaptiveBitmap)
      } else {
        IconCompat.createWithBitmap(adaptiveBitmap)
      }

      val launchIntent = Intent(Intent.ACTION_MAIN).apply {
        setClassName(context.packageName, "com.example.MainActivity")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }

      val cleanLabel = label.trim().ifBlank { AppBrandingConfig.DEFAULT_APP_NAME }
      val shortcutId = "familyos_personal_home_icon_${System.currentTimeMillis()}"
      val shortcutInfo = ShortcutInfoCompat.Builder(context, shortcutId)
        .setShortLabel(cleanLabel)
        .setLongLabel(cleanLabel)
        .setIcon(icon)
        .setIntent(launchIntent)
        .build()

      val requested = withContext(Dispatchers.Main) {
        ShortcutManagerCompat.requestPinShortcut(context, shortcutInfo, null)
      }
      if (requested) HomeIconPinResult.PIN_REQUESTED else HomeIconPinResult.FAILED
    }.onFailure { err ->
      Log.w(TAG, "Failed to pin personal photo Home screen icon", err)
    }.getOrDefault(HomeIconPinResult.FAILED)
  }

  fun saveDevicePreferredLauncherIconPreset(context: Context, preset: LauncherIconPreset) {
    runCatching {
      context.applicationContext
        .getSharedPreferences(PREFS_BRANDING_CACHE, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_DEVICE_LAUNCHER_OVERRIDE, preset.name)
        .apply()
    }
  }

  fun getDevicePreferredLauncherIconPreset(context: Context): LauncherIconPreset? {
    return runCatching {
      val name = context.applicationContext
        .getSharedPreferences(PREFS_BRANDING_CACHE, Context.MODE_PRIVATE)
        .getString(KEY_DEVICE_LAUNCHER_OVERRIDE, null)
      LauncherIconPreset.entries.firstOrNull { it.name == name }
    }.getOrNull()
  }

  fun clearDevicePreferredLauncherIconPreset(context: Context) {
    runCatching {
      context.applicationContext
        .getSharedPreferences(PREFS_BRANDING_CACHE, Context.MODE_PRIVATE)
        .edit()
        .remove(KEY_DEVICE_LAUNCHER_OVERRIDE)
        .apply()
    }
  }

  private const val PREFS_BRANDING_CACHE = "familyos_branding_cache"
  private const val KEY_APP_NAME = "custom_app_name"
  private const val KEY_LOGO_MODE = "logo_mode"
  private const val KEY_LOGO_BASE64 = "logo_base64"
  private const val KEY_LAUNCHER_PRESET = "launcher_preset"
  private const val KEY_DEVICE_LAUNCHER_OVERRIDE = "device_launcher_override"
  private const val KEY_LOCAL_ICON_HASH = "custom_icon_b64_hash"

  /**
   * Builds an [ActivityManager.TaskDescription] with the household's custom App Name and
   * uploaded logo bitmap (when configured) so Android's Recent Apps switcher shows the active
   * custom branding dynamically.
   */
  fun buildTaskDescription(
    context: Context,
    branding: AppBrandingConfig,
    primaryColorArgb: Int = 0xFF1E3A8A.toInt()
  ): ActivityManager.TaskDescription {
    val clean = branding.sanitized()
    val label = clean.effectiveAppName
    val iconBitmap = if (clean.hasCustomPhoto) {
      loadBestLogoBitmap(context, clean, preferHighRes = false)
    } else {
      null
    }
    return if (iconBitmap != null) {
      @Suppress("DEPRECATION")
      ActivityManager.TaskDescription(label, iconBitmap, primaryColorArgb)
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ActivityManager.TaskDescription.Builder()
        .setLabel(label)
        .setPrimaryColor(primaryColorArgb)
        .build()
    } else {
      @Suppress("DEPRECATION")
      ActivityManager.TaskDescription(label, null, primaryColorArgb)
    }
  }

  /**
   * Dynamically updates Android's Recent Apps switcher title and icon for [activity].
   */
  fun applyTaskDescription(
    activity: Activity,
    branding: AppBrandingConfig,
    primaryColorArgb: Int = 0xFF1E3A8A.toInt()
  ) {
    runCatching {
      val description = buildTaskDescription(activity, branding, primaryColorArgb)
      activity.setTaskDescription(description)
    }.onFailure { err ->
      Log.w(TAG, "Unable to update Recent Apps TaskDescription", err)
    }
  }

  /**
   * Mirrors the sanitized [AppBrandingConfig] to a fast synchronous SharedPreferences cache
   * and synchronizes the internal-storage PNG icon files so Home Screen Widgets, Recent Apps,
   * and PrintDocumentAdapters immediately read the active brand name and crisp custom logo.
   */
  fun cacheBranding(context: Context, branding: AppBrandingConfig) {
    val clean = branding.sanitized()
    runCatching {
      context.applicationContext
        .getSharedPreferences(PREFS_BRANDING_CACHE, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_APP_NAME, clean.appName)
        .putString(KEY_LOGO_MODE, clean.logoMode.name)
        .putString(KEY_LOGO_BASE64, clean.logoPhotoBase64)
        .putString(KEY_LAUNCHER_PRESET, clean.launcherIconPreset.name)
        .apply()
      syncLocalIconCacheWithBranding(context, clean)
    }
  }

  fun getCachedBranding(context: Context): AppBrandingConfig {
    return runCatching {
      val prefs = context.applicationContext
        .getSharedPreferences(PREFS_BRANDING_CACHE, Context.MODE_PRIVATE)
      val name = prefs.getString(KEY_APP_NAME, AppBrandingConfig.DEFAULT_APP_NAME).orEmpty()
      val modeName = prefs.getString(KEY_LOGO_MODE, null)
      val mode = com.example.familyos.model.AppLogoMode.entries.firstOrNull { it.name == modeName }
        ?: com.example.familyos.model.AppLogoMode.PRESET_ICON
      val b64 = prefs.getString(KEY_LOGO_BASE64, "").orEmpty()
      val presetName = prefs.getString(KEY_LAUNCHER_PRESET, null)
      val preset = LauncherIconPreset.entries.firstOrNull { it.name == presetName }
        ?: LauncherIconPreset.DEFAULT_BOTANICAL
      AppBrandingConfig(
        appName = name,
        logoMode = mode,
        logoPhotoBase64 = b64,
        launcherIconPreset = preset
      ).sanitized()
    }.getOrDefault(AppBrandingConfig())
  }

  fun decodeCachedLogoBitmap(context: Context): Bitmap? {
    val branding = getCachedBranding(context)
    if (!branding.hasCustomPhoto) return null
    return loadBestLogoBitmap(context, branding, preferHighRes = false)
  }

  /**
   * Renders a square source logo into a circularly clipped bitmap sized to [sizePx] for
   * crisp display inside Home Screen Widgets and print headers.
   */
  fun createCircularLogoBitmap(source: Bitmap, sizePx: Int = 96): Bitmap {
    val safeSize = sizePx.coerceIn(32, 256)
    val out = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val radius = safeSize / 2f
    val clipPath = Path().apply {
      addCircle(radius, radius, radius - 2f, Path.Direction.CW)
    }
    val srcSide = min(source.width, source.height).coerceAtLeast(1)
    val srcLeft = (source.width - srcSide) / 2
    val srcTop = (source.height - srcSide) / 2
    val srcRect = Rect(srcLeft, srcTop, srcLeft + srcSide, srcTop + srcSide)
    val dstRect = RectF(2f, 2f, safeSize - 2f, safeSize - 2f)
    canvas.save()
    canvas.clipPath(clipPath)
    canvas.drawBitmap(source, srcRect, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    canvas.restore()

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 2.5f
      color = Color.argb(190, 255, 255, 255)
    }
    canvas.drawCircle(radius, radius, radius - 2f, ringPaint)
    return out
  }

  /**
   * Draws a circular custom logo emblem onto a PDF/Bitmap Canvas inside a header banner.
   */
  fun drawBrandHeaderEmblem(
    canvas: Canvas,
    logoBitmap: Bitmap,
    cx: Float,
    cy: Float,
    radius: Float,
    borderColor: Int = Color.argb(220, 255, 255, 255)
  ) {
    val srcSide = min(logoBitmap.width, logoBitmap.height).coerceAtLeast(1)
    val srcLeft = (logoBitmap.width - srcSide) / 2
    val srcTop = (logoBitmap.height - srcSide) / 2
    val srcRect = Rect(srcLeft, srcTop, srcLeft + srcSide, srcTop + srcSide)
    val dstRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
    val clipPath = Path().apply {
      addCircle(cx, cy, radius, Path.Direction.CW)
    }
    canvas.save()
    canvas.clipPath(clipPath)
    canvas.drawBitmap(logoBitmap, srcRect, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    canvas.restore()

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 3f
      color = borderColor
    }
    canvas.drawCircle(cx, cy, radius, ringPaint)
  }
}
