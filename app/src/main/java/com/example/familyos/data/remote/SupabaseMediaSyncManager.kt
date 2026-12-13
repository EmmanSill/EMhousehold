package com.example.familyos.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class SupabasePhotoSyncStats(
  val uploadedCount: Int = 0,
  val cachedCount: Int = 0,
  val isSyncing: Boolean = false,
  val lastUpdatedLabel: String = ""
)

/**
 * Automatic cross-device photo synchronization manager backed by Supabase's private
 * `household-media` Storage bucket and signed download URLs.
 *
 * - On push: compresses local `content://` or `file://` photos (max 1600px JPEG, < 5 MB),
 *   uploads them once per content SHA-256 hash to `household-media/<householdId>/<space>/<hash>.jpg`,
 *   and returns a portable `supabase://household-media/...` reference for database storage.
 * - On pull: resolves any `supabase://household-media/...` reference into an offline-cached
 *   file inside `filesDir/synced_media/` via short-lived signed URLs so every family phone renders
 *   recipe, wardrobe, chore, and family profile photos both online and offline.
 */
class SupabaseMediaSyncManager private constructor(context: Context) {

  private val appContext = context.applicationContext
  private val client = SupabaseCloudClient()
  private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  // Maps local URI or content SHA -> "supabase://household-media/<objectPath>"
  private val uploadedByLocalUri = ConcurrentHashMap<String, String>()
  private val uploadedByHashKey = ConcurrentHashMap<String, String>()

  private val _stats = MutableStateFlow(
    SupabasePhotoSyncStats(
      uploadedCount = prefs.getInt(KEY_UPLOADED_COUNT, 0),
      cachedCount = countCachedMediaFiles(appContext)
    )
  )
  val stats: StateFlow<SupabasePhotoSyncStats> = _stats.asStateFlow()

  suspend fun uploadLocalPhotoIfNeeded(
    rawUri: String?,
    accessToken: String,
    householdId: String,
    spaceTag: String
  ): String {
    val trimmed = rawUri?.trim().orEmpty()
    if (trimmed.isBlank()) return ""
    if (isSupabaseMediaUri(trimmed)) return trimmed
    if (isExternalOrBundledUri(trimmed)) return trimmed

    val cacheKey = "$householdId|$trimmed"
    uploadedByLocalUri[cacheKey]?.let { return it }

    // If this local file already came from synced_media, recover its original cloud reference
    val mappedBack = prefs.getString("local_to_cloud_${sha256Hex(trimmed).take(24)}", null)
    if (!mappedBack.isNullOrBlank() && mappedBack.startsWith("$SUPABASE_MEDIA_PREFIX$householdId/")) {
      uploadedByLocalUri[cacheKey] = mappedBack
      return mappedBack
    }

    return withContext(Dispatchers.IO) {
      val compressed = readAndCompressLocalPhoto(trimmed) ?: return@withContext trimmed
      val hash = sha256Hex(compressed).take(20)
      val hashKey = "$householdId|$spaceTag|$hash"
      uploadedByHashKey[hashKey]?.let { existing ->
        uploadedByLocalUri[cacheKey] = existing
        return@withContext existing
      }

      val fileName = "img_$hash.jpg"
      _stats.update { it.copy(isSyncing = true) }
      val uploadResult = client.uploadHouseholdMedia(
        accessToken = accessToken,
        householdId = householdId,
        spaceTag = spaceTag,
        fileName = fileName,
        mimeType = "image/jpeg",
        bytes = compressed
      )
      uploadResult.fold(
        onSuccess = { storagePath ->
          val portableUri = "$SUPABASE_MEDIA_PREFIX$storagePath"
          uploadedByHashKey[hashKey] = portableUri
          uploadedByLocalUri[cacheKey] = portableUri

          // Save a local cached copy under synced_media so offline rendering stays instantaneous
          val localCacheFile = cachedLocalFileForStoragePath(appContext, storagePath)
          if (localCacheFile != null && (!localCacheFile.exists() || localCacheFile.length() == 0L)) {
            runCatching {
              localCacheFile.parentFile?.mkdirs()
              localCacheFile.writeBytes(compressed)
            }
          }
          if (localCacheFile != null) {
            val fileUriStr = Uri.fromFile(localCacheFile).toString()
            prefs.edit()
              .putString("local_to_cloud_${sha256Hex(fileUriStr).take(24)}", portableUri)
              .putString("local_to_cloud_${sha256Hex(trimmed).take(24)}", portableUri)
              .apply()
          }
          val nextUploaded = prefs.getInt(KEY_UPLOADED_COUNT, 0) + 1
          prefs.edit().putInt(KEY_UPLOADED_COUNT, nextUploaded).apply()
          _stats.update {
            it.copy(
              uploadedCount = nextUploaded,
              cachedCount = countCachedMediaFiles(appContext),
              isSyncing = false,
              lastUpdatedLabel = nowStamp()
            )
          }
          portableUri
        },
        onFailure = {
          _stats.update { it.copy(isSyncing = false) }
          trimmed
        }
      )
    }
  }

  suspend fun downloadCloudPhotoToLocalIfNeeded(
    rawUri: String?,
    accessToken: String
  ): String {
    val trimmed = rawUri?.trim().orEmpty()
    val storagePath = parseSupabaseMediaPath(trimmed) ?: return trimmed

    val targetFile = cachedLocalFileForStoragePath(appContext, storagePath) ?: return trimmed
    val localFileUri = Uri.fromFile(targetFile).toString()
    if (targetFile.exists() && targetFile.length() > 0L) {
      rememberLocalToCloudMapping(localFileUri, trimmed)
      return localFileUri
    }

    return withContext(Dispatchers.IO) {
      _stats.update { it.copy(isSyncing = true) }
      try {
        val signedUrl = client.createSignedMediaUrl(accessToken, storagePath, expiresInSeconds = 3600)
          .getOrNull() ?: return@withContext trimmed

        val parsedSigned = signedUrl.toHttpUrlOrNull() ?: return@withContext trimmed
        val expectedHost = client.baseUrl.toHttpUrlOrNull()?.host
        if (!parsedSigned.scheme.equals("https", ignoreCase = true) ||
          (expectedHost != null && !parsedSigned.host.equals(expectedHost, ignoreCase = true))
        ) {
          return@withContext trimmed
        }

        val req = Request.Builder().url(parsedSigned).get().build()
        client.okHttpClient().newCall(req).execute().use { res ->
          if (!res.isSuccessful) return@withContext trimmed
          val body = res.body ?: return@withContext trimmed
          val contentLen = body.contentLength()
          if (contentLen > MAX_DOWNLOAD_BYTES) return@withContext trimmed

          targetFile.parentFile?.mkdirs()
          val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
          var totalRead = 0L
          body.byteStream().use { input ->
            tempFile.outputStream().use { out ->
              val buf = ByteArray(16 * 1024)
              while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                totalRead += n
                if (totalRead > MAX_DOWNLOAD_BYTES) {
                  tempFile.delete()
                  return@withContext trimmed
                }
                out.write(buf, 0, n)
              }
            }
          }
          if (totalRead > 0L) {
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
              tempFile.copyTo(targetFile, overwrite = true)
              tempFile.delete()
            }
            rememberLocalToCloudMapping(localFileUri, trimmed)
            _stats.update {
              it.copy(
                cachedCount = countCachedMediaFiles(appContext),
                isSyncing = false,
                lastUpdatedLabel = nowStamp()
              )
            }
            localFileUri
          } else {
            tempFile.delete()
            trimmed
          }
        }
      } catch (_: Exception) {
        trimmed
      } finally {
        _stats.update { it.copy(isSyncing = false) }
      }
    }
  }

  suspend fun prepareKitchenForCloudPush(
    payload: SupabaseKitchenDomainPayload,
    accessToken: String,
    householdId: String
  ): SupabaseKitchenDomainPayload {
    val updatedRecipes = payload.recipes.map { recipe ->
      val current = recipe.photoUri.trim()
      if (current.isBlank()) recipe
      else {
        val synced = uploadLocalPhotoIfNeeded(current, accessToken, householdId, "recipes")
        if (synced != current) recipe.copy(photoUri = synced) else recipe
      }
    }
    val updatedInventory = payload.inventory.map { item ->
      var next = item
      if (item.itemPhotoUri.isNotBlank()) {
        val synced = uploadLocalPhotoIfNeeded(item.itemPhotoUri, accessToken, householdId, "inventory")
        if (synced != item.itemPhotoUri) next = next.copy(itemPhotoUri = synced)
      }
      if (item.locationPhotoUri.isNotBlank()) {
        val synced = uploadLocalPhotoIfNeeded(item.locationPhotoUri, accessToken, householdId, "inventory")
        if (synced != item.locationPhotoUri) next = next.copy(locationPhotoUri = synced)
      }
      next
    }
    val updatedGroceries = payload.groceries.map { item ->
      if (item.itemPhotoUri.isBlank()) item
      else {
        val synced = uploadLocalPhotoIfNeeded(item.itemPhotoUri, accessToken, householdId, "groceries")
        if (synced != item.itemPhotoUri) item.copy(itemPhotoUri = synced) else item
      }
    }
    return payload.copy(
      recipes = updatedRecipes,
      inventory = updatedInventory,
      groceries = updatedGroceries
    )
  }

  suspend fun hydrateKitchenFromCloud(
    payload: SupabaseKitchenDomainPayload,
    accessToken: String
  ): SupabaseKitchenDomainPayload {
    val updatedRecipes = payload.recipes.map { recipe ->
      val current = recipe.photoUri.trim()
      if (!isSupabaseMediaUri(current)) recipe
      else {
        val local = downloadCloudPhotoToLocalIfNeeded(current, accessToken)
        if (local != current) recipe.copy(photoUri = local) else recipe
      }
    }
    val updatedInventory = payload.inventory.map { item ->
      var next = item
      if (isSupabaseMediaUri(item.itemPhotoUri)) {
        val local = downloadCloudPhotoToLocalIfNeeded(item.itemPhotoUri, accessToken)
        if (local != item.itemPhotoUri) next = next.copy(itemPhotoUri = local)
      }
      if (isSupabaseMediaUri(item.locationPhotoUri)) {
        val local = downloadCloudPhotoToLocalIfNeeded(item.locationPhotoUri, accessToken)
        if (local != item.locationPhotoUri) next = next.copy(locationPhotoUri = local)
      }
      next
    }
    val updatedGroceries = payload.groceries.map { item ->
      if (!isSupabaseMediaUri(item.itemPhotoUri)) item
      else {
        val local = downloadCloudPhotoToLocalIfNeeded(item.itemPhotoUri, accessToken)
        if (local != item.itemPhotoUri) item.copy(itemPhotoUri = local) else item
      }
    }
    return payload.copy(
      recipes = updatedRecipes,
      inventory = updatedInventory,
      groceries = updatedGroceries
    )
  }

  suspend fun prepareChoresForCloudPush(
    payload: SupabaseChoresSuiteDomainPayload,
    accessToken: String,
    householdId: String
  ): SupabaseChoresSuiteDomainPayload {
    val updatedChores = payload.chores.map { chore ->
      var next = chore
      if (chore.referencePhotoUri.isNotBlank()) {
        val synced = uploadLocalPhotoIfNeeded(chore.referencePhotoUri, accessToken, householdId, "chores")
        if (synced != chore.referencePhotoUri) next = next.copy(referencePhotoUri = synced)
      }
      if (chore.beforePhotoUri.isNotBlank()) {
        val synced = uploadLocalPhotoIfNeeded(chore.beforePhotoUri, accessToken, householdId, "chores")
        if (synced != chore.beforePhotoUri) next = next.copy(beforePhotoUri = synced)
      }
      if (chore.afterPhotoUri.isNotBlank()) {
        val synced = uploadLocalPhotoIfNeeded(chore.afterPhotoUri, accessToken, householdId, "chores")
        if (synced != chore.afterPhotoUri) next = next.copy(afterPhotoUri = synced)
      }
      next
    }
    return payload.copy(chores = updatedChores)
  }

  suspend fun hydrateChoresFromCloud(
    payload: SupabaseChoresSuiteDomainPayload,
    accessToken: String
  ): SupabaseChoresSuiteDomainPayload {
    val updatedChores = payload.chores.map { chore ->
      var next = chore
      if (isSupabaseMediaUri(chore.referencePhotoUri)) {
        val local = downloadCloudPhotoToLocalIfNeeded(chore.referencePhotoUri, accessToken)
        if (local != chore.referencePhotoUri) next = next.copy(referencePhotoUri = local)
      }
      if (isSupabaseMediaUri(chore.beforePhotoUri)) {
        val local = downloadCloudPhotoToLocalIfNeeded(chore.beforePhotoUri, accessToken)
        if (local != chore.beforePhotoUri) next = next.copy(beforePhotoUri = local)
      }
      if (isSupabaseMediaUri(chore.afterPhotoUri)) {
        val local = downloadCloudPhotoToLocalIfNeeded(chore.afterPhotoUri, accessToken)
        if (local != chore.afterPhotoUri) next = next.copy(afterPhotoUri = local)
      }
      next
    }
    return payload.copy(chores = updatedChores)
  }

  suspend fun prepareLifestyleForCloudPush(
    payload: SupabaseLifestyleDomainPayload,
    accessToken: String,
    householdId: String
  ): SupabaseLifestyleDomainPayload {
    val updatedMembers = payload.members.map { member ->
      if (member.avatarPhotoUri.isBlank()) member
      else {
        val synced = uploadLocalPhotoIfNeeded(member.avatarPhotoUri, accessToken, householdId, "profiles")
        if (synced != member.avatarPhotoUri) member.copy(avatarPhotoUri = synced) else member
      }
    }
    val updatedWardrobe = payload.wardrobeItems.map { item ->
      if (item.photoUri.isBlank()) item
      else {
        val synced = uploadLocalPhotoIfNeeded(item.photoUri, accessToken, householdId, "wardrobe")
        if (synced != item.photoUri) item.copy(photoUri = synced) else item
      }
    }
    val updatedBooks = payload.libraryBooks.map { book ->
      if (book.coverImagePath.isBlank()) book
      else {
        val synced = uploadLocalPhotoIfNeeded(book.coverImagePath, accessToken, householdId, "library")
        if (synced != book.coverImagePath) book.copy(coverImagePath = synced) else book
      }
    }
    val updatedStudyAreas = payload.studyAreas.map { area ->
      if (area.heroPhotoPath.isBlank()) area
      else {
        val synced = uploadLocalPhotoIfNeeded(area.heroPhotoPath, accessToken, householdId, "library")
        if (synced != area.heroPhotoPath) area.copy(heroPhotoPath = synced) else area
      }
    }
    val updatedStudyNotes = payload.studyNotes.map { note ->
      if (note.attachmentImagePath.isBlank()) note
      else {
        val synced = uploadLocalPhotoIfNeeded(note.attachmentImagePath, accessToken, householdId, "library")
        if (synced != note.attachmentImagePath) note.copy(attachmentImagePath = synced) else note
      }
    }
    return payload.copy(
      members = updatedMembers,
      wardrobeItems = updatedWardrobe,
      libraryBooks = updatedBooks,
      studyAreas = updatedStudyAreas,
      studyNotes = updatedStudyNotes
    )
  }

  suspend fun hydrateLifestyleFromCloud(
    payload: SupabaseLifestyleDomainPayload,
    accessToken: String
  ): SupabaseLifestyleDomainPayload {
    val updatedMembers = payload.members.map { member ->
      if (!isSupabaseMediaUri(member.avatarPhotoUri)) member
      else {
        val local = downloadCloudPhotoToLocalIfNeeded(member.avatarPhotoUri, accessToken)
        if (local != member.avatarPhotoUri) member.copy(avatarPhotoUri = local) else member
      }
    }
    val updatedWardrobe = payload.wardrobeItems.map { item ->
      if (!isSupabaseMediaUri(item.photoUri)) item
      else {
        val local = downloadCloudPhotoToLocalIfNeeded(item.photoUri, accessToken)
        if (local != item.photoUri) item.copy(photoUri = local) else item
      }
    }
    val updatedBooks = payload.libraryBooks.map { book ->
      if (!isSupabaseMediaUri(book.coverImagePath)) book
      else {
        val local = downloadCloudPhotoToLocalIfNeeded(book.coverImagePath, accessToken)
        if (local != book.coverImagePath) book.copy(coverImagePath = local) else book
      }
    }
    val updatedStudyAreas = payload.studyAreas.map { area ->
      if (!isSupabaseMediaUri(area.heroPhotoPath)) area
      else {
        val local = downloadCloudPhotoToLocalIfNeeded(area.heroPhotoPath, accessToken)
        if (local != area.heroPhotoPath) area.copy(heroPhotoPath = local) else area
      }
    }
    val updatedStudyNotes = payload.studyNotes.map { note ->
      if (!isSupabaseMediaUri(note.attachmentImagePath)) note
      else {
        val local = downloadCloudPhotoToLocalIfNeeded(note.attachmentImagePath, accessToken)
        if (local != note.attachmentImagePath) note.copy(attachmentImagePath = local) else note
      }
    }
    return payload.copy(
      members = updatedMembers,
      wardrobeItems = updatedWardrobe,
      libraryBooks = updatedBooks,
      studyAreas = updatedStudyAreas,
      studyNotes = updatedStudyNotes
    )
  }

  private fun rememberLocalToCloudMapping(localUri: String, cloudUri: String) {
    prefs.edit()
      .putString("local_to_cloud_${sha256Hex(localUri).take(24)}", cloudUri)
      .apply()
  }

  private fun readAndCompressLocalPhoto(rawUri: String): ByteArray? {
    val rawBytes = runCatching {
      when {
        rawUri.startsWith("content://", ignoreCase = true) -> {
          appContext.contentResolver.openInputStream(Uri.parse(rawUri))?.use { it.readBytes() }
        }
        rawUri.startsWith("file://", ignoreCase = true) -> {
          val path = Uri.parse(rawUri).path ?: return@runCatching null
          val f = File(path)
          if (f.exists() && f.isFile && f.canRead()) f.readBytes() else null
        }
        rawUri.startsWith("/") -> {
          val f = File(rawUri)
          if (f.exists() && f.isFile && f.canRead()) f.readBytes() else null
        }
        else -> null
      }
    }.getOrNull() ?: return null

    if (rawBytes.isEmpty()) return null

    // Decode & scale cleanly to <= 1600px JPEG so every family photo fits well within 5 MB Storage limit
    val decoded = runCatching {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
      val maxEdge = maxOf(bounds.outWidth, bounds.outHeight)
      var sample = 1
      while (maxEdge > 0 && (maxEdge / sample) > MAX_IMAGE_DIMENSION * 2) {
        sample *= 2
      }
      val opts = BitmapFactory.Options().apply { inSampleSize = sample }
      BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
    }.getOrNull()

    if (decoded == null) {
      return if (rawBytes.size <= MAX_UPLOAD_BYTES) rawBytes else null
    }

    val scaled = try {
      val w = decoded.width
      val h = decoded.height
      if (w > MAX_IMAGE_DIMENSION || h > MAX_IMAGE_DIMENSION) {
        val ratio = MAX_IMAGE_DIMENSION.toFloat() / maxOf(w, h).toFloat()
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
          if (it !== decoded) decoded.recycle()
        }
      } else {
        decoded
      }
    } catch (_: Exception) {
      decoded
    }

    return try {
      var quality = 84
      var bytes: ByteArray
      do {
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        bytes = out.toByteArray()
        quality -= 12
      } while (bytes.size > MAX_UPLOAD_BYTES && quality >= 40)
      if (bytes.size <= MAX_UPLOAD_BYTES) bytes else null
    } finally {
      scaled.recycle()
    }
  }

  companion object {
    const val SUPABASE_MEDIA_PREFIX = "supabase://household-media/"
    private const val PREFS_NAME = "familyos_supabase_media_sync_prefs"
    private const val KEY_UPLOADED_COUNT = "uploaded_count"
    private const val SYNCED_MEDIA_DIR = "synced_media"
    private const val MAX_IMAGE_DIMENSION = 1600
    private const val MAX_UPLOAD_BYTES = 4_800_000
    private const val MAX_DOWNLOAD_BYTES = 10 * 1024 * 1024

    @Volatile
    private var INSTANCE: SupabaseMediaSyncManager? = null

    fun getInstance(context: Context): SupabaseMediaSyncManager {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: SupabaseMediaSyncManager(context.applicationContext).also { INSTANCE = it }
      }
    }

    fun isSupabaseMediaUri(uri: String?): Boolean =
      !uri.isNullOrBlank() && uri.trim().startsWith(SUPABASE_MEDIA_PREFIX)

    fun isExternalOrBundledUri(uri: String): Boolean {
      val lower = uri.lowercase(Locale.US)
      return lower.startsWith("http://") ||
        lower.startsWith("https://") ||
        lower.startsWith("android.resource://") ||
        lower.startsWith("drawable://")
    }

    /**
     * Extracts and validates the object path from a `supabase://household-media/<path>` URI,
     * rejecting path traversal or control characters.
     */
    fun parseSupabaseMediaPath(uri: String?): String? {
      val trimmed = uri?.trim().orEmpty()
      if (!trimmed.startsWith(SUPABASE_MEDIA_PREFIX)) return null
      val path = trimmed.removePrefix(SUPABASE_MEDIA_PREFIX).trimStart('/')
      if (path.isBlank() || path.contains("..") || path.contains("\\") || path.any { it.code < 32 }) {
        return null
      }
      val segments = path.split('/')
      if (segments.size < 2 || segments.any { it.isBlank() || it == "." || it == ".." }) {
        return null
      }
      return path
    }

    fun cachedLocalFileForStoragePath(context: Context, storagePath: String): File? {
      val baseDir = File(context.applicationContext.filesDir, SYNCED_MEDIA_DIR)
      val hashName = "media_${sha256Hex(storagePath).take(32)}.jpg"
      val candidate = File(baseDir, hashName)
      val baseCanonical = runCatching { baseDir.canonicalPath }.getOrNull() ?: return null
      val candCanonical = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
      if (!candCanonical.startsWith(baseCanonical + File.separator)) return null
      return candidate
    }

    private fun countCachedMediaFiles(context: Context): Int {
      val dir = File(context.applicationContext.filesDir, SYNCED_MEDIA_DIR)
      return dir.listFiles()?.count { it.isFile && it.length() > 0L } ?: 0
    }

    internal fun sha256Hex(text: String): String = sha256Hex(text.toByteArray(Charsets.UTF_8))

    internal fun sha256Hex(bytes: ByteArray): String {
      val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
      return digest.joinToString("") { "%02x".format(it) }
    }

    private fun nowStamp(): String = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())
  }
}
