package com.example.familyos.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.familyos.data.remote.SupabaseDomainSyncMapper
import com.example.familyos.data.remote.SupabaseDomainWorkspaceHelper
import com.example.familyos.domain.EmergencyReadinessEngine
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.EmergencyReadinessSnapshot
import com.example.familyos.model.FamilyMember
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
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
 * - Automatically syncs directly with Supabase (`household_workspaces` + `emergency_readiness`)
 *   and receives live updates via Supabase Realtime.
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
    @Suppress("UNUSED_PARAMETER") coMemberUids: List<String>,
    snapshot: EmergencyReadinessSnapshot
  ): Result<Unit> = SupabaseDomainWorkspaceHelper.pushSnapshot(
    context = appContext,
    explicitHouseholdId = householdId,
    domainKey = CLOUD_DOC_ID,
    snapshotJson = adapter.toJson(snapshot),
    updatedAtMillis = snapshot.updatedAtMillis
  ) { client, token, hid ->
    client.upsertRows(token, "emergency_readiness", "household_id", SupabaseDomainSyncMapper.buildEmergencyReadinessRow(hid, snapshot))
  }

  fun observeCloudSnapshot(householdId: String): Flow<EmergencyReadinessSnapshot?> =
    SupabaseDomainWorkspaceHelper.observeSnapshot(
      context = appContext,
      explicitHouseholdId = householdId,
      domainKey = CLOUD_DOC_ID,
      watchedTables = setOf("emergency_readiness"),
      decode = { json -> adapter.fromJson(json) }
    )

  companion object {
    private const val TAG = "EmergencyReadinessRepo"
    const val CLOUD_DOC_ID = "emergencyReadiness"
  }
}
