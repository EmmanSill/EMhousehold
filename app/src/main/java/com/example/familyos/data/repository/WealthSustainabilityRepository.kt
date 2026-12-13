package com.example.familyos.data.repository

import android.content.Context
import android.util.Log
import com.example.familyos.data.remote.SupabaseDomainWorkspaceHelper
import com.example.familyos.domain.WealthSustainabilityEngine
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.WealthSustainabilitySnapshot
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Offline-first repository for the Family Wealth, Financial Mastery & Sustainability Academy.
 *
 * - Persists immediately to private app storage (`filesDir/wealth_sustainability_v1.json`)
 *   so lessons, simulators, assets, sinking funds, eco habits, and kid 4-jar profiles work 100% offline.
 * - Syncs directly to Supabase (`household_workspaces` domain `wealthSustainability`) and stays live via Realtime.
 */
class WealthSustainabilityRepository(context: Context) {

  private val appContext = context.applicationContext
  private val storageFile = File(appContext.filesDir, "wealth_sustainability_v1.json")

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val adapter = moshi.adapter(WealthSustainabilitySnapshot::class.java)

  fun loadLocalSnapshot(members: List<FamilyMember> = emptyList()): WealthSustainabilitySnapshot {
    if (!storageFile.exists()) {
      val starter = WealthSustainabilityEngine.createStarterSnapshot(members)
      saveLocalSnapshotSync(starter)
      return starter
    }
    return runCatching {
      val raw = storageFile.readText()
      adapter.fromJson(raw)?.let { loaded ->
        if (loaded.kidChallenges.isEmpty()) {
          loaded.copy(kidChallenges = WealthSustainabilityEngine.builtInKidChallenges())
        } else {
          loaded
        }
      }
    }.getOrNull() ?: WealthSustainabilityEngine.createStarterSnapshot(members).also {
      saveLocalSnapshotSync(it)
    }
  }

  private fun saveLocalSnapshotSync(snapshot: WealthSustainabilitySnapshot) {
    runCatching {
      val payload = adapter.toJson(snapshot)
      val tmp = File(appContext.filesDir, "wealth_sustainability_v1.tmp")
      tmp.writeText(payload)
      if (!tmp.renameTo(storageFile)) {
        storageFile.writeText(payload)
        tmp.delete()
      }
    }.onFailure { err ->
      Log.w(TAG, "Failed saving local wealth & sustainability snapshot", err)
    }
  }

  suspend fun saveLocalSnapshot(snapshot: WealthSustainabilitySnapshot) = withContext(Dispatchers.IO) {
    saveLocalSnapshotSync(snapshot)
  }

  suspend fun pushCloudSnapshot(
    householdId: String,
    @Suppress("UNUSED_PARAMETER") coMemberUids: List<String>,
    snapshot: WealthSustainabilitySnapshot
  ): Result<Unit> = SupabaseDomainWorkspaceHelper.pushSnapshot(
    context = appContext,
    explicitHouseholdId = householdId,
    domainKey = CLOUD_DOC_ID,
    snapshotJson = adapter.toJson(snapshot),
    updatedAtMillis = snapshot.updatedAtMillis
  )

  fun observeCloudSnapshot(householdId: String): Flow<WealthSustainabilitySnapshot?> =
    SupabaseDomainWorkspaceHelper.observeSnapshot(
      context = appContext,
      explicitHouseholdId = householdId,
      domainKey = CLOUD_DOC_ID,
      decode = { json -> adapter.fromJson(json) }
    )

  companion object {
    private const val TAG = "WealthSustainabilityRepo"
    const val CLOUD_DOC_ID = "wealthSustainability"
  }
}
