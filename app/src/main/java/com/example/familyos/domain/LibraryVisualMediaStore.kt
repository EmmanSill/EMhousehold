package com.example.familyos.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.familyos.model.LibraryVisualVault
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

/**
 * Offline-first local media vault for the Learning & Library system:
 * - Safely copies zero-permission Android Photo Picker selections (book covers, study area boards,
 *   handwritten note photos) into private app storage so images never break across restarts.
 * - Persists mappings and AI-generated Visual Study Cards without modifying Room schemas.
 */
class LibraryVisualMediaStore(private val context: Context) {

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val vaultAdapter = moshi.adapter(LibraryVisualVault::class.java)

  private fun visualsDir(): File {
    val dir = File(context.applicationContext.filesDir, "library_visuals")
    if (!dir.exists()) dir.mkdirs()
    return dir
  }

  private fun vaultFile(): File = File(visualsDir(), "library_visual_vault.json")

  fun loadVaultSync(): LibraryVisualVault {
    return runCatching {
      val file = vaultFile()
      if (!file.exists()) return LibraryVisualVault()
      val json = file.readText()
      vaultAdapter.fromJson(json) ?: LibraryVisualVault()
    }.getOrElse { err ->
      Log.w(TAG, "Failed to read library visual vault, falling back to empty", err)
      LibraryVisualVault()
    }
  }

  suspend fun saveVault(vault: LibraryVisualVault) = withContext(Dispatchers.IO) {
    runCatching {
      val json = vaultAdapter.toJson(vault)
      vaultFile().writeText(json)
    }.onFailure { err ->
      Log.e(TAG, "Failed to save library visual vault", err)
    }
  }

  /**
   * Copies and safely downscales a user-picked image from Android Photo Picker into private storage.
   */
  suspend fun copyPickedImageToPrivateStorage(
    uri: Uri,
    prefix: String
  ): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      val resolver = context.applicationContext.contentResolver
      val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
        ?: error("Unable to read selected image.")
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
      val maxDim = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
      var sampleSize = 1
      while (maxDim / sampleSize > 1400) {
        sampleSize *= 2
      }
      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
        ?: error("Selected file could not be decoded as an image.")

      val cleanPrefix = prefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24)
      val outFile = File(visualsDir(), "${cleanPrefix}_${UUID.randomUUID().toString().take(8)}.jpg")
      FileOutputStream(outFile).use { fos ->
        decoded.compress(Bitmap.CompressFormat.JPEG, 86, fos)
      }
      decoded.recycle()
      outFile.absolutePath
    }
  }

  fun deleteImageFileQuietly(path: String) {
    if (path.isBlank()) return
    runCatching {
      val file = File(path)
      if (file.exists() && file.parentFile?.name == "library_visuals") {
        file.delete()
      }
    }
  }

  companion object {
    private const val TAG = "LibraryVisualMediaStore"
  }
}
