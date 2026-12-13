package com.example.familyos.data.repository

import android.content.Context
import android.util.Log
import com.example.familyos.data.remote.SupabaseDomainSyncMapper
import com.example.familyos.data.remote.SupabaseDomainWorkspaceHelper
import com.example.familyos.domain.RolesAndParentingEngine
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.RolesAndParentingSnapshot
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Offline-first repository for Household Roles & Responsibilities and the
 * Husband/Wife/Guardian Child Training & Development Preparedness System.
 *
 * - Persists immediately to private app storage (`filesDir/roles_and_parenting_v1.json`)
 * - Automatically syncs directly with Supabase (`household_workspaces` + normalized parenting tables)
 *   and receives live updates via Supabase Realtime.
 */
class RolesAndParentingRepository(context: Context) {

  private val appContext = context.applicationContext
  private val storageFile = File(appContext.filesDir, "roles_and_parenting_v1.json")

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val adapter = moshi.adapter(RolesAndParentingSnapshot::class.java)

  fun loadLocalSnapshot(members: List<FamilyMember> = emptyList()): RolesAndParentingSnapshot {
    if (!storageFile.exists()) {
      val starter = RolesAndParentingEngine.createStarterSnapshot(members)
      saveLocalSnapshotSync(starter)
      return starter
    }
    return runCatching {
      val raw = storageFile.readText()
      adapter.fromJson(raw)
    }.getOrNull() ?: RolesAndParentingEngine.createStarterSnapshot(members).also {
      saveLocalSnapshotSync(it)
    }
  }

  private fun saveLocalSnapshotSync(snapshot: RolesAndParentingSnapshot) {
    runCatching {
      val payload = adapter.toJson(snapshot)
      val tmp = File(appContext.filesDir, "roles_and_parenting_v1.tmp")
      tmp.writeText(payload)
      if (!tmp.renameTo(storageFile)) {
        storageFile.writeText(payload)
        tmp.delete()
      }
    }.onFailure { err ->
      Log.w(TAG, "Failed saving local roles & parenting snapshot", err)
    }
  }

  suspend fun saveLocalSnapshot(snapshot: RolesAndParentingSnapshot) = withContext(Dispatchers.IO) {
    saveLocalSnapshotSync(snapshot)
  }

  suspend fun pushCloudSnapshot(
    householdId: String,
    @Suppress("UNUSED_PARAMETER") coMemberUids: List<String>,
    snapshot: RolesAndParentingSnapshot
  ): Result<Unit> = SupabaseDomainWorkspaceHelper.pushSnapshot(
    context = appContext,
    explicitHouseholdId = householdId,
    domainKey = CLOUD_DOC_ID,
    snapshotJson = adapter.toJson(snapshot),
    updatedAtMillis = snapshot.updatedAtMillis
  ) { client, token, hid ->
    client.upsertRows(token, "role_charters", "household_id,id", SupabaseDomainSyncMapper.buildRoleCharterRows(hid, snapshot))
    client.upsertRows(token, "pre_birth_checklist", "household_id,id", SupabaseDomainSyncMapper.buildPreBirthChecklistRows(hid, snapshot))
    client.upsertRows(token, "pre_birth_budget", "household_id,id", SupabaseDomainSyncMapper.buildPreBirthBudgetRows(hid, snapshot))
    client.upsertRows(token, "family_core_values", "household_id,id", SupabaseDomainSyncMapper.buildCoreValuesRows(hid, snapshot))
    client.upsertRows(token, "child_training_milestones", "household_id,id", SupabaseDomainSyncMapper.buildTrainingMilestoneRows(hid, snapshot))
  }

  fun observeCloudSnapshot(householdId: String): Flow<RolesAndParentingSnapshot?> =
    SupabaseDomainWorkspaceHelper.observeSnapshot(
      context = appContext,
      explicitHouseholdId = householdId,
      domainKey = CLOUD_DOC_ID,
      watchedTables = setOf("role_charters", "pre_birth_checklist", "pre_birth_budget", "family_core_values", "child_training_milestones"),
      decode = { json -> adapter.fromJson(json) }
    )

  companion object {
    private const val TAG = "RolesParentingRepo"
    const val CLOUD_DOC_ID = "rolesParenting"
  }
}
