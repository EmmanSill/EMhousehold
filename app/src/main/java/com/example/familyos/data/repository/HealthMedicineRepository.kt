package com.example.familyos.data.repository

import android.content.Context
import android.util.Log
import com.example.familyos.data.remote.SupabaseDomainSyncMapper
import com.example.familyos.data.remote.SupabaseDomainWorkspaceHelper
import com.example.familyos.domain.HealthMedicineCatalogAndEngine
import com.example.familyos.model.HealthMedicineSnapshot
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Offline-first repository for the Family Health, Medications & Remedies Hub.
 *
 * - Persists immediately to private local storage (`filesDir/health_medicine_v1.json`)
 * - Automatically syncs directly with Supabase (`household_workspaces` + normalized health tables)
 *   and receives live updates via Supabase Realtime.
 */
class HealthMedicineRepository(context: Context) {

  private val appContext = context.applicationContext
  private val storageFile = File(appContext.filesDir, "health_medicine_v1.json")

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val adapter = moshi.adapter(HealthMedicineSnapshot::class.java)

  fun loadLocalSnapshot(): HealthMedicineSnapshot {
    if (!storageFile.exists()) {
      val starter = HealthMedicineCatalogAndEngine.createStarterSnapshot()
      saveLocalSnapshotSync(starter)
      return starter
    }
    return runCatching {
      adapter.fromJson(storageFile.readText())
    }.getOrNull() ?: HealthMedicineCatalogAndEngine.createStarterSnapshot().also {
      saveLocalSnapshotSync(it)
    }
  }

  private fun saveLocalSnapshotSync(snapshot: HealthMedicineSnapshot) {
    runCatching {
      val payload = adapter.toJson(snapshot)
      val tmp = File(appContext.filesDir, "health_medicine_v1.tmp")
      tmp.writeText(payload)
      if (!tmp.renameTo(storageFile)) {
        storageFile.writeText(payload)
        tmp.delete()
      }
    }.onFailure { err ->
      Log.w(TAG, "Failed saving local health & medicine snapshot", err)
    }
  }

  suspend fun saveLocalSnapshot(snapshot: HealthMedicineSnapshot) = withContext(Dispatchers.IO) {
    saveLocalSnapshotSync(snapshot)
  }

  suspend fun pushCloudSnapshot(
    householdId: String,
    @Suppress("UNUSED_PARAMETER") coMemberUids: List<String>,
    snapshot: HealthMedicineSnapshot
  ): Result<Unit> = SupabaseDomainWorkspaceHelper.pushSnapshot(
    context = appContext,
    explicitHouseholdId = householdId,
    domainKey = CLOUD_DOC_ID,
    snapshotJson = adapter.toJson(snapshot),
    updatedAtMillis = snapshot.updatedAtMillis
  ) { client, token, hid ->
    client.upsertRows(token, "health_schedules", "household_id,id", SupabaseDomainSyncMapper.buildHealthScheduleRows(hid, snapshot))
    client.upsertRows(token, "health_dose_logs", "household_id,id", SupabaseDomainSyncMapper.buildHealthDoseLogRows(hid, snapshot))
    client.upsertRows(token, "health_complaints", "household_id,id", SupabaseDomainSyncMapper.buildHealthComplaintRows(hid, snapshot))
    client.upsertRows(token, "medicine_cabinet", "household_id,id", SupabaseDomainSyncMapper.buildMedicineCabinetRows(hid, snapshot))
  }

  fun observeCloudSnapshot(householdId: String): Flow<HealthMedicineSnapshot?> =
    SupabaseDomainWorkspaceHelper.observeSnapshot(
      context = appContext,
      explicitHouseholdId = householdId,
      domainKey = CLOUD_DOC_ID,
      watchedTables = setOf("health_schedules", "health_dose_logs", "health_complaints", "medicine_cabinet"),
      decode = { json -> adapter.fromJson(json) }
    )

  companion object {
    private const val TAG = "HealthMedicineRepo"
    const val CLOUD_DOC_ID = "healthMedicine"
  }
}
