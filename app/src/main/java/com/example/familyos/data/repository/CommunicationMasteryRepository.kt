package com.example.familyos.data.repository

import android.content.Context
import android.util.Log
import com.example.familyos.data.remote.SupabaseDomainWorkspaceHelper
import com.example.familyos.domain.CommunicationMasteryEngine
import com.example.familyos.model.CommunicationMasterySnapshot
import com.example.familyos.model.FamilyMember
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Offline-first repository for Family Communication, Ethical Leadership & Social Psychology Mastery.
 *
 * - Writes immediately to private app storage (`filesDir/communication_mastery_v1.json`)
 *   so daily drills, psychology deck challenges, tough-talk plans, and streaks work 100% offline.
 * - Syncs directly to Supabase (`household_workspaces` domain `communicationMastery`) and stays live via Realtime.
 */
class CommunicationMasteryRepository(context: Context) {

  private val appContext = context.applicationContext
  private val storageFile = File(appContext.filesDir, "communication_mastery_v1.json")

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val adapter = moshi.adapter(CommunicationMasterySnapshot::class.java)

  fun loadLocalSnapshot(members: List<FamilyMember> = emptyList()): CommunicationMasterySnapshot {
    if (!storageFile.exists()) {
      val starter = CommunicationMasteryEngine.createStarterSnapshot(members)
      saveLocalSnapshotSync(starter)
      return starter
    }
    return runCatching {
      val raw = storageFile.readText()
      adapter.fromJson(raw)
    }.getOrNull() ?: CommunicationMasteryEngine.createStarterSnapshot(members).also {
      saveLocalSnapshotSync(it)
    }
  }

  private fun saveLocalSnapshotSync(snapshot: CommunicationMasterySnapshot) {
    runCatching {
      val payload = adapter.toJson(snapshot)
      val tmp = File(appContext.filesDir, "communication_mastery_v1.tmp")
      tmp.writeText(payload)
      if (!tmp.renameTo(storageFile)) {
        storageFile.writeText(payload)
        tmp.delete()
      }
    }.onFailure { err ->
      Log.w(TAG, "Failed saving local communication mastery snapshot", err)
    }
  }

  suspend fun saveLocalSnapshot(snapshot: CommunicationMasterySnapshot) = withContext(Dispatchers.IO) {
    saveLocalSnapshotSync(snapshot)
  }

  suspend fun pushCloudSnapshot(
    householdId: String,
    @Suppress("UNUSED_PARAMETER") coMemberUids: List<String>,
    snapshot: CommunicationMasterySnapshot
  ): Result<Unit> = SupabaseDomainWorkspaceHelper.pushSnapshot(
    context = appContext,
    explicitHouseholdId = householdId,
    domainKey = CLOUD_DOC_ID,
    snapshotJson = adapter.toJson(snapshot),
    updatedAtMillis = snapshot.updatedAtMillis
  )

  fun observeCloudSnapshot(householdId: String): Flow<CommunicationMasterySnapshot?> =
    SupabaseDomainWorkspaceHelper.observeSnapshot(
      context = appContext,
      explicitHouseholdId = householdId,
      domainKey = CLOUD_DOC_ID,
      decode = { json -> adapter.fromJson(json) }
    )

  companion object {
    private const val TAG = "CommMasteryRepo"
    const val CLOUD_DOC_ID = "communicationMastery"
  }
}
