package com.example.familyos.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.familyos.domain.WealthSustainabilityEngine
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.WealthSustainabilitySnapshot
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

/**
 * Offline-first repository for the Family Wealth, Financial Mastery & Sustainability Academy.
 *
 * - Persists immediately to private app storage (`filesDir/wealth_sustainability_v1.json`)
 *   so lessons, simulators, assets, sinking funds, eco habits, and kid 4-jar profiles work 100% offline.
 * - Syncs automatically to the household's Firestore workspace document
 *   (`/households/{householdId}/workspace/wealthSustainability`) when signed in and online.
 */
class WealthSustainabilityRepository(context: Context) {

  private val appContext = context.applicationContext
  private val storageFile = File(appContext.filesDir, "wealth_sustainability_v1.json")

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val adapter = moshi.adapter(WealthSustainabilitySnapshot::class.java)

  private val firestore: FirebaseFirestore by lazy {
    FirebaseFirestore.getInstance(
      appContext.getString(R.string.firestore_database_id)
    )
  }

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
    coMemberUids: List<String>,
    snapshot: WealthSustainabilitySnapshot
  ): Result<Unit> = withContext(Dispatchers.IO) {
    val uid = Firebase.auth.currentUser?.uid
    if (uid.isNullOrBlank() || householdId.isBlank()) {
      return@withContext Result.success(Unit)
    }
    try {
      val json = adapter.toJson(snapshot)
      if (json.length > 750_000) {
        Log.w(TAG, "Wealth snapshot JSON exceeds safe cloud threshold (${json.length} chars)")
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
      Log.w(TAG, "Cloud sync skipped/deferred for wealth & sustainability: ${e.message}")
      Result.failure(e)
    }
  }

  fun observeCloudSnapshot(householdId: String): Flow<WealthSustainabilitySnapshot?> {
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
        Log.w(TAG, "Cloud observe paused for wealth & sustainability: ${err.message}")
      }
  }

  companion object {
    private const val TAG = "WealthSustainabilityRepo"
    const val CLOUD_DOC_ID = "wealthSustainability"
  }
}
