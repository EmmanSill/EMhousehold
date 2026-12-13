package com.example.familyos.data.repository

import android.content.Context
import android.util.Log
import com.example.familyos.data.remote.SupabaseDomainWorkspaceHelper
import com.example.familyos.domain.FamilyCompassEngine
import com.example.familyos.model.FamilyCompassSnapshot
import com.example.familyos.model.FamilyMember
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Offline-first repository for FamilyOS Compass (Guided Discovery, Focus Mode & Positive Habits).
 *
 * - Persists immediately to private storage (`filesDir/family_compass_v1.json`)
 * - Syncs directly to Supabase (`household_workspaces` domain `adoptionGuide`) and stays live via Realtime.
 */
class FamilyCompassRepository(context: Context) {

  private val appContext = context.applicationContext
  private val storageFile = File(appContext.filesDir, "family_compass_v1.json")

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val adapter = moshi.adapter(FamilyCompassSnapshot::class.java)

  fun loadLocalSnapshot(members: List<FamilyMember> = emptyList()): FamilyCompassSnapshot {
    if (!storageFile.exists()) {
      val starter = FamilyCompassEngine.createStarterSnapshot(members)
      saveLocalSnapshotSync(starter)
      return starter
    }
    return runCatching {
      val raw = storageFile.readText()
      adapter.fromJson(raw)
    }.getOrNull() ?: FamilyCompassEngine.createStarterSnapshot(members).also {
      saveLocalSnapshotSync(it)
    }
  }

  private fun saveLocalSnapshotSync(snapshot: FamilyCompassSnapshot) {
    runCatching {
      val payload = adapter.toJson(snapshot)
      val tmp = File(appContext.filesDir, "family_compass_v1.tmp")
      tmp.writeText(payload)
      if (!tmp.renameTo(storageFile)) {
        storageFile.writeText(payload)
        tmp.delete()
      }
    }.onFailure { err ->
      Log.w(TAG, "Failed saving local FamilyOS Compass snapshot", err)
    }
  }

  suspend fun saveLocalSnapshot(snapshot: FamilyCompassSnapshot) = withContext(Dispatchers.IO) {
    saveLocalSnapshotSync(snapshot)
  }

  suspend fun pushCloudSnapshot(
    householdId: String,
    @Suppress("UNUSED_PARAMETER") coMemberUids: List<String>,
    snapshot: FamilyCompassSnapshot
  ): Result<Unit> = SupabaseDomainWorkspaceHelper.pushSnapshot(
    context = appContext,
    explicitHouseholdId = householdId,
    domainKey = CLOUD_DOC_ID,
    snapshotJson = adapter.toJson(snapshot),
    updatedAtMillis = snapshot.updatedAtMillis
  )

  fun observeCloudSnapshot(householdId: String): Flow<FamilyCompassSnapshot?> =
    SupabaseDomainWorkspaceHelper.observeSnapshot(
      context = appContext,
      explicitHouseholdId = householdId,
      domainKey = CLOUD_DOC_ID,
      decode = { json -> adapter.fromJson(json) }
    )

  companion object {
    private const val TAG = "FamilyCompassRepo"
    const val CLOUD_DOC_ID = "adoptionGuide"
  }
}
