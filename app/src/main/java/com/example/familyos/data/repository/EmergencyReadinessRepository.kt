package com.example.familyos.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.R
import com.example.familyos.domain.EmergencyReadinessEngine
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.EmergencyReadinessSnapshot
import com.example.familyos.model.FamilyMember
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Offline-first repository for the Family Emergency Readiness & Muscle-Memory Training Hub.
 *
 * - Always writes immediately to private app storage (`filesDir/emergency_readiness_v1.json`)
 *   so playbooks, shutoff maps, and family medical cards open instantaneously with zero internet.
 * - Automatically syncs snapshots with the household's Firestore workspace document
 *   (`/households/{householdId}/workspace/emergencyReadiness`) when signed in and online.
 * - Copies user-picked Home Safety Blueprint photos (`PickVisualMedia`) into private app storage
 *   without requiring any broad storage permissions.
 */
class EmergencyReadinessRepository(context: Context) {

  private val appContext = context.applicationContext
  private val storageFile = File(appContext.filesDir, "emergency_readiness_v1.json")
  private val spotPhotosDir = File(appContext.filesDir, "emergency_spot_photos")

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val adapter = moshi.adapter(EmergencyReadinessSnapshot::class.java)

  private val firestore: FirebaseFirestore by lazy {
    FirebaseFirestore.getInstance(
      appContext.getString(R.string.firestore_database_id)
    )
  }

  fun loadLocalSnapshot(members: List<FamilyMember> = emptyList()): EmergencyReadinessSnapshot {
    if (!storageFile.exists()) {
      val starter = EmergencyReadinessEngine.createStarterSnapshot(members)
      saveLocalSnapshotSync(starter)
      return starter
    }
    return runCatching {
      val raw = storageFile.readText()
      adapter.fromJson(raw)?.takeIf { it.scenarios.isNotEmpty() }
    }.getOrNull() ?: EmergencyReadinessEngine.createStarterSnapshot(members).also {
      saveLocalSnapshotSync(it)
    }
  }

  private fun saveLocalSnapshotSync(snapshot: EmergencyReadinessSnapshot) {
    runCatching {
      val payload = adapter.toJson(snapshot)
      val tmp = File(appContext.filesDir, "emergency_readiness_v1.tmp")
      tmp.writeText(payload)
      if (!tmp.renameTo(storageFile)) {
        storageFile.writeText(payload)
        tmp.delete()
      }
    }.onFailure { err ->
      Log.w(TAG, "Failed saving local emergency readiness snapshot", err)
    }
  }

  suspend fun saveLocalSnapshot(snapshot: EmergencyReadinessSnapshot) = withContext(Dispatchers.IO) {
    saveLocalSnapshotSync(snapshot)
  }

  /**
   * Copies a picked photo URI (from Android's zero-permission Photo Picker) into local app storage
   * resized to max 1024px so home shutoff/exit visual maps remain available offline.
   */
  suspend fun importSpotPhoto(spotId: String, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
    suspendRunCatching {
      if (!spotPhotosDir.exists()) spotPhotosDir.mkdirs()
      val bitmap = appContext.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream)
      } ?: error("Could not read selected photo.")

      var scaled: Bitmap? = null
      try {
        val maxEdge = max(bitmap.width, bitmap.height)
        scaled = if (maxEdge > 1024) {
          val ratio = 1024f / maxEdge.toFloat()
          Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).roundToInt().coerceAtLeast(1),
            (bitmap.height * ratio).roundToInt().coerceAtLeast(1),
            true
          )
        } else {
          bitmap
        }

        val cleanId = spotId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36)
        val outFile = File(spotPhotosDir, "spot_${cleanId}_${System.currentTimeMillis() % 100000}.jpg")
        FileOutputStream(outFile).use { fos ->
          scaled.compress(Bitmap.CompressFormat.JPEG, 84, fos)
        }
        outFile.absolutePath
      } finally {
        if (scaled != null && scaled !== bitmap && !scaled.isRecycled) scaled.recycle()
        if (!bitmap.isRecycled) bitmap.recycle()
      }
    }
  }

  suspend fun pushCloudSnapshot(
    householdId: String,
    coMemberUids: List<String>,
    snapshot: EmergencyReadinessSnapshot
  ): Result<Unit> = withContext(Dispatchers.IO) {
    val uid = Firebase.auth.currentUser?.uid
    if (uid.isNullOrBlank() || householdId.isBlank()) {
      return@withContext Result.success(Unit)
    }
    try {
      val json = adapter.toJson(snapshot)
      // Keep payload safely under Firestore's 1 MiB document cap
      if (json.length > 750_000) {
        Log.w(TAG, "Emergency snapshot JSON exceeds safe cloud threshold (${json.length} chars)")
        return@withContext Result.success(Unit)
      }
      val allUids = (listOf(uid) + coMemberUids).distinct().take(10)
      val docRef = firestore
        .collection("households")
        .document(householdId)
        .collection("workspace")
        .document(CLOUD_DOC_ID)

      val existing = suspendRunCatching { docRef.get().await() }.getOrNull()
      if (existing != null && existing.exists()) {
        docRef.update(
          mapOf(
            "memberUids" to allUids,
            "snapshotJson" to json,
            "updatedAtMillis" to snapshot.updatedAtMillis,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "householdId" to householdId,
            "memberUids" to allUids,
            "snapshotJson" to json,
            "updatedAtMillis" to snapshot.updatedAtMillis,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      }
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Log.w(TAG, "Cloud sync skipped/deferred for emergency readiness: ${e.message}")
      Result.failure(e)
    }
  }

  fun observeCloudSnapshot(householdId: String): Flow<EmergencyReadinessSnapshot?> {
    if (householdId.isBlank() || Firebase.auth.currentUser == null) {
      return flow { emit(null) }
    }
    val docRef = firestore
      .collection("households")
      .document(householdId)
      .collection("workspace")
      .document(CLOUD_DOC_ID)

    return docRef.snapshots()
      .map { snap ->
        if (!snap.exists()) return@map null
        val json = snap.getString("snapshotJson") ?: return@map null
        runCatching { adapter.fromJson(json) }.getOrNull()
      }
      .catch { err ->
        Log.w(TAG, "Cloud observe paused for emergency readiness: ${err.message}")
      }
  }

  companion object {
    private const val TAG = "EmergencyReadinessRepo"
    const val CLOUD_DOC_ID = "emergencyReadiness"
  }
}
