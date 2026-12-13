package com.example.familyos.data.remote

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Shared direct Supabase cloud persistence & live Realtime observer for JSON-backed
 * FamilyOS domain repositories (Health & Medicine, Roles & Parenting, Emergency Readiness,
 * Wealth & Sustainability, Family Compass, and Communication Mastery).
 *
 * Replaces legacy Firestore workspace documents with `public.household_workspaces`
 * (plus optional normalized table mirroring) and live [SupabaseRealtimeManager] change streams.
 */
object SupabaseDomainWorkspaceHelper {

  private const val TAG = "SupabaseDomainHelper"
  private const val MAX_JSON_CHARS = 900_000

  suspend fun pushSnapshot(
    context: Context,
    explicitHouseholdId: String,
    domainKey: String,
    snapshotJson: String,
    updatedAtMillis: Long,
    onMirrorNormalized: (suspend (client: SupabaseCloudClient, token: String, householdId: String) -> Unit)? = null
  ): Result<Unit> = withContext(Dispatchers.IO) {
    val client = SupabaseCloudClient()
    val sessionStore = SupabaseSessionStore.getInstance(context)
    val session = sessionStore.currentSnapshot()
    val targetHouseholdId = session.householdId.ifBlank { explicitHouseholdId }
    if (!client.isConfigured() || !session.isSignedIn || targetHouseholdId.isBlank()) {
      return@withContext Result.success(Unit)
    }
    if (snapshotJson.length > MAX_JSON_CHARS) {
      Log.w(TAG, "Domain '$domainKey' JSON exceeds safe threshold (${snapshotJson.length} chars)")
      return@withContext Result.success(Unit)
    }
    val token = sessionStore.ensureValidAccessToken(client)
      ?: return@withContext Result.failure(IllegalStateException("Supabase session expired"))
    try {
      val payload = JSONObject()
        .put("snapshotJson", snapshotJson)
        .put("updatedAtMillis", updatedAtMillis)
      client.upsertWorkspaceDomain(
        accessToken = token,
        householdId = targetHouseholdId,
        domainKey = domainKey,
        payload = payload,
        userId = session.userId
      ).getOrThrow()

      if (onMirrorNormalized != null) {
        runCatching { onMirrorNormalized(client, token, targetHouseholdId) }
          .onFailure { Log.w(TAG, "Normalized mirror note for '$domainKey': ${it.message}") }
      }
      sessionStore.recordLastSyncedNow()
      Result.success(Unit)
    } catch (ce: CancellationException) {
      throw ce
    } catch (e: Exception) {
      Log.w(TAG, "Supabase push deferred for '$domainKey': ${e.message}")
      Result.failure(e)
    }
  }

  fun <T> observeSnapshot(
    context: Context,
    explicitHouseholdId: String,
    domainKey: String,
    watchedTables: Set<String> = emptySet(),
    decode: (String) -> T?
  ): Flow<T?> = flow {
    val client = SupabaseCloudClient()
    val sessionStore = SupabaseSessionStore.getInstance(context)
    val realtime = SupabaseRealtimeManager.getInstance(context)
    val session = sessionStore.currentSnapshot()
    val targetHouseholdId = session.householdId.ifBlank { explicitHouseholdId }

    if (!client.isConfigured() || !session.isSignedIn || targetHouseholdId.isBlank()) {
      emit(null)
      return@flow
    }

    suspend fun fetchAndEmit() {
      val token = sessionStore.ensureValidAccessToken(client) ?: return
      val payload = client.fetchWorkspaceDomain(token, targetHouseholdId, domainKey).getOrNull() ?: return
      val json = payload.optString("snapshotJson")
      if (json.isNotBlank()) {
        val parsed = runCatching { decode(json) }.getOrNull()
        if (parsed != null) emit(parsed)
      }
    }

    // Initial hydration
    fetchAndEmit()

    // Live updates via Supabase Realtime WebSocket
    realtime.changes
      .filter { change ->
        change.householdId == targetHouseholdId && (
          (change.table == "household_workspaces" && (change.domainKey.isBlank() || change.domainKey == domainKey)) ||
            change.table in watchedTables
          )
      }
      .collect {
        fetchAndEmit()
      }
  }.flowOn(Dispatchers.IO).catch { err ->
    Log.w(TAG, "Supabase live observer paused for '$domainKey': ${err.message}")
  }
}
