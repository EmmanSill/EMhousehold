package com.example.familyos.data.remote

import androidx.annotation.Keep
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.ChecklistApprovalStatus
import com.example.familyos.model.ChecklistCategory
import com.example.familyos.model.ChecklistJsonCodec
import com.example.familyos.model.ChecklistLinkedSpace
import com.example.familyos.model.ChecklistRecurrence
import com.example.familyos.model.ChecklistRunLog
import com.example.familyos.model.HouseholdChecklist
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

@Keep
@IgnoreExtraProperties
data class CloudHouseholdChecklist(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val visibleToUids: List<String> = emptyList(),
  val ownerUid: String = "",
  val privateItem: Boolean = false,
  val title: String = "",
  val description: String = "",
  val category: String = ChecklistCategory.CUSTOM.name,
  val linkedSpace: String = ChecklistLinkedSpace.NONE.name,
  val pinned: Boolean = false,
  val templateBlueprint: Boolean = false,
  val archived: Boolean = false,
  val ownerMemberId: String = "",
  val ownerMemberName: String = "",
  val recurrence: String = ChecklistRecurrence.ONE_TIME.name,
  val resetDaysCsv: String = "",
  val resetTime: String = "06:00",
  val lastResetCycleKey: String = "",
  val gamificationEnabled: Boolean = false,
  val pointsReward: Long = 15L,
  val streakCount: Long = 0L,
  val bestStreakCount: Long = 0L,
  val lastCompletedDateString: String = "",
  val requiresApproval: Boolean = false,
  val approvalStatus: String = ChecklistApprovalStatus.NONE.name,
  val approvedByName: String = "",
  val approvalNote: String = "",
  val sectionsJson: String = "[]",
  val itemsJson: String = "[]",
  val clientUpdatedAt: Long = 0L,
  val createdByMemberId: String = "",
  val createdByName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): HouseholdChecklist = HouseholdChecklist(
    id = id,
    title = title.ifBlank { "Household Checklist" },
    description = description,
    category = ChecklistCategory.fromNameOrDefault(category),
    linkedSpace = ChecklistLinkedSpace.fromNameOrDefault(linkedSpace),
    pinned = pinned,
    isTemplate = templateBlueprint,
    archived = archived,
    privateItem = privateItem,
    ownerMemberId = ownerMemberId,
    ownerMemberName = ownerMemberName,
    ownerUid = ownerUid.ifBlank { userId },
    createdByMemberId = createdByMemberId,
    createdByName = createdByName,
    recurrence = ChecklistRecurrence.fromNameOrDefault(recurrence),
    resetDaysOfWeek = ChecklistJsonCodec.decodeIntList(resetDaysCsv),
    resetTime = resetTime.ifBlank { "06:00" },
    lastResetCycleKey = lastResetCycleKey,
    gamificationEnabled = gamificationEnabled,
    pointsReward = pointsReward.toInt().coerceIn(1, 5000),
    streakCount = streakCount.toInt().coerceAtLeast(0),
    bestStreakCount = bestStreakCount.toInt().coerceAtLeast(0),
    lastCompletedDateString = lastCompletedDateString,
    requiresApproval = requiresApproval,
    approvalStatus = ChecklistApprovalStatus.fromNameOrDefault(approvalStatus),
    approvedByName = approvedByName,
    approvalNote = approvalNote,
    sections = ChecklistJsonCodec.decodeSections(sectionsJson),
    items = ChecklistJsonCodec.decodeItems(itemsJson),
    updatedAtMillis = clientUpdatedAt.takeIf { it > 0L } ?: updatedAt?.toDate()?.time ?: System.currentTimeMillis()
  )
}

@Keep
@IgnoreExtraProperties
data class CloudChecklistRunLog(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val visibleToUids: List<String> = emptyList(),
  val ownerUid: String = "",
  val privateItem: Boolean = false,
  val checklistId: String = "",
  val checklistTitle: String = "",
  val category: String = ChecklistCategory.CUSTOM.name,
  val cycleKey: String = "",
  val completedItemCount: Long = 0L,
  val totalItemCount: Long = 0L,
  val completionPercent: Long = 0L,
  val completedByMemberId: String = "",
  val completedByMemberName: String = "",
  val pointsAwarded: Long = 0L,
  val approvalStatus: String = ChecklistApprovalStatus.NONE.name,
  val approvedByName: String = "",
  val notes: String = "",
  val timestampMillis: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): ChecklistRunLog = ChecklistRunLog(
    id = id,
    checklistId = checklistId,
    checklistTitle = checklistTitle,
    category = ChecklistCategory.fromNameOrDefault(category),
    cycleKey = cycleKey,
    completedItemCount = completedItemCount.toInt().coerceAtLeast(0),
    totalItemCount = totalItemCount.toInt().coerceAtLeast(0),
    completionPercent = completionPercent.toInt().coerceIn(0, 100),
    completedByMemberId = completedByMemberId,
    completedByMemberName = completedByMemberName,
    pointsAwarded = pointsAwarded.toInt().coerceAtLeast(0),
    approvalStatus = ChecklistApprovalStatus.fromNameOrDefault(approvalStatus),
    approvedByName = approvedByName,
    notes = notes,
    privateItem = privateItem,
    ownerUid = ownerUid.ifBlank { userId },
    timestampMillis = timestampMillis.takeIf { it > 0L } ?: updatedAt?.toDate()?.time ?: System.currentTimeMillis()
  )
}

object ChecklistCloudPayloadMapper {
  fun resolveVisibleToUids(privateItem: Boolean, ownerUid: String, memberUids: List<String>): List<String> {
    val normalized = (memberUids + ownerUid).filter { it.isNotBlank() }.distinct().take(10)
    return if (privateItem) listOf(ownerUid) else normalized
  }

  fun checklistMutableFields(
    checklist: HouseholdChecklist,
    ownerUid: String,
    memberUids: List<String>
  ): Map<String, Any> {
    val normalizedMembers = (memberUids + ownerUid).filter { it.isNotBlank() }.distinct().take(10)
    val visible = resolveVisibleToUids(checklist.privateItem, ownerUid, normalizedMembers)
    return mapOf(
      "memberUids" to normalizedMembers,
      "visibleToUids" to visible,
      "privateItem" to checklist.privateItem,
      "title" to checklist.title.trim().ifBlank { "Checklist" }.take(140),
      "description" to checklist.description.trim().take(600),
      "category" to checklist.category.name,
      "linkedSpace" to checklist.linkedSpace.name,
      "pinned" to checklist.pinned,
      "templateBlueprint" to checklist.isTemplate,
      "archived" to checklist.archived,
      "ownerMemberId" to checklist.ownerMemberId.take(128),
      "ownerMemberName" to checklist.ownerMemberName.take(80),
      "recurrence" to checklist.recurrence.name,
      "resetDaysCsv" to ChecklistJsonCodec.encodeIntList(checklist.resetDaysOfWeek).take(30),
      "resetTime" to checklist.resetTime.ifBlank { "06:00" }.take(20),
      "lastResetCycleKey" to checklist.lastResetCycleKey.take(30),
      "gamificationEnabled" to checklist.gamificationEnabled,
      "pointsReward" to checklist.pointsReward.coerceIn(1, 5000),
      "streakCount" to checklist.streakCount.coerceIn(0, 100000),
      "bestStreakCount" to checklist.bestStreakCount.coerceIn(0, 100000),
      "lastCompletedDateString" to checklist.lastCompletedDateString.take(20),
      "requiresApproval" to checklist.requiresApproval,
      "approvalStatus" to checklist.approvalStatus.name,
      "approvedByName" to checklist.approvedByName.take(80),
      "approvalNote" to checklist.approvalNote.take(300),
      "sectionsJson" to ChecklistJsonCodec.encodeSections(checklist.sections).take(8000),
      "itemsJson" to ChecklistJsonCodec.encodeItems(checklist.items).take(48000),
      "clientUpdatedAt" to checklist.updatedAtMillis.coerceAtLeast(0L),
      "createdByMemberId" to checklist.createdByMemberId.take(128),
      "createdByName" to checklist.createdByName.take(80),
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun checklistCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    checklist: HouseholdChecklist
  ): Map<String, Any> = buildMap {
    put("userId", uid)
    put("householdId", householdId)
    put("ownerUid", uid)
    putAll(checklistMutableFields(checklist, uid, memberUids))
    put("createdAt", FieldValue.serverTimestamp())
  }

  fun checklistRunCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    run: ChecklistRunLog
  ): Map<String, Any> {
    val normalizedMembers = (memberUids + uid).filter { it.isNotBlank() }.distinct().take(10)
    val visible = resolveVisibleToUids(run.privateItem, uid, normalizedMembers)
    return mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "memberUids" to normalizedMembers,
      "visibleToUids" to visible,
      "ownerUid" to uid,
      "privateItem" to run.privateItem,
      "checklistId" to run.checklistId.take(128),
      "checklistTitle" to run.checklistTitle.trim().ifBlank { "Checklist" }.take(140),
      "category" to run.category.name,
      "cycleKey" to run.cycleKey.take(30),
      "completedItemCount" to run.completedItemCount.coerceAtLeast(0),
      "totalItemCount" to run.totalItemCount.coerceAtLeast(0),
      "completionPercent" to run.completionPercent.coerceIn(0, 100),
      "completedByMemberId" to run.completedByMemberId.take(128),
      "completedByMemberName" to run.completedByMemberName.take(80),
      "pointsAwarded" to run.pointsAwarded.coerceIn(0, 5000),
      "approvalStatus" to run.approvalStatus.name,
      "approvedByName" to run.approvedByName.take(80),
      "notes" to run.notes.take(400),
      "timestampMillis" to run.timestampMillis.coerceAtLeast(0L),
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }
}

class ChecklistCloudRepository(
  private val firestore: FirebaseFirestore,
  private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
  companion object {
    const val SUB_CHECKLISTS = "checklists"
    const val SUB_CHECKLIST_RUNS = "checklist_runs"
  }

  private val knownDocPaths = ConcurrentHashMap.newKeySet<String>()

  fun clearKnownDocumentCache() {
    knownDocPaths.clear()
  }

  private fun requireUserId(): String =
    auth.currentUser?.uid?.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("Google Sign-In required for household checklist sync.")

  private fun sanitizeDocId(rawId: String, fallback: String): String {
    val clean = rawId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    return (clean.ifBlank { fallback }).take(120)
  }

  fun observeChecklists(householdId: String): Flow<List<HouseholdChecklist>> {
    val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return flowOf(emptyList())
    if (householdId.isBlank()) return flowOf(emptyList())
    val col = firestore.collection("households").document(householdId).collection(SUB_CHECKLISTS)
    return col.whereArrayContains("visibleToUids", uid)
      .snapshots()
      .map { snap ->
        snap.documents.mapNotNull { doc ->
          runCatching {
            doc.toObject(CloudHouseholdChecklist::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
              ?.toDomainModel()
          }.getOrNull()
        }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, col.path)
        emit(emptyList())
      }
  }

  fun observeChecklistRuns(householdId: String): Flow<List<ChecklistRunLog>> {
    val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return flowOf(emptyList())
    if (householdId.isBlank()) return flowOf(emptyList())
    val col = firestore.collection("households").document(householdId).collection(SUB_CHECKLIST_RUNS)
    return col.whereArrayContains("visibleToUids", uid)
      .snapshots()
      .map { snap ->
        snap.documents.mapNotNull { doc ->
          runCatching {
            doc.toObject(CloudChecklistRunLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
              ?.toDomainModel()
          }.getOrNull()
        }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, col.path)
        emit(emptyList())
      }
  }

  suspend fun upsertChecklist(
    householdId: String,
    checklist: HouseholdChecklist,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val docId = sanitizeDocId(checklist.id, "chk_${System.currentTimeMillis()}")
    val docRef: DocumentReference = firestore.collection("households")
      .document(householdId)
      .collection(SUB_CHECKLISTS)
      .document(docId)
    val path = docRef.path
    val cached = suspendRunCatching { docRef.get(Source.CACHE).await() }.getOrNull()
    val likelyExists = knownDocPaths.contains(path) || (cached != null && cached.exists())
    val existingOwner = cached?.getString("ownerUid")?.takeIf { it.isNotBlank() }
      ?: cached?.getString("userId")?.takeIf { it.isNotBlank() }
      ?: checklist.ownerUid.ifBlank { uid }
    val updatePayload = ChecklistCloudPayloadMapper.checklistMutableFields(checklist, existingOwner, coMemberUids)

    if (likelyExists) {
      try {
        docRef.update(updatePayload).await()
        knownDocPaths.add(path)
        return@suspendRunCatching
      } catch (e: CancellationException) {
        throw e
      } catch (e: FirebaseFirestoreException) {
        if (e.code != FirebaseFirestoreException.Code.NOT_FOUND) {
          handleFirestoreError(e, OperationType.UPDATE, path)
          throw e
        }
        knownDocPaths.remove(path)
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, path)
        throw e
      }
    }

    try {
      val createPayload = ChecklistCloudPayloadMapper.checklistCreatePayload(uid, householdId, coMemberUids, checklist)
      docRef.set(createPayload).await()
      knownDocPaths.add(path)
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseFirestoreException) {
      if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
        try {
          docRef.update(updatePayload).await()
          knownDocPaths.add(path)
          return@suspendRunCatching
        } catch (updateErr: CancellationException) {
          throw updateErr
        } catch (updateErr: Exception) {
          handleFirestoreError(updateErr, OperationType.UPDATE, path)
          throw updateErr
        }
      }
      handleFirestoreError(e, OperationType.CREATE, path)
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      throw e
    }
  }

  suspend fun deleteChecklist(householdId: String, checklistId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(checklistId, checklistId)
    val docRef = firestore.collection("households").document(householdId).collection(SUB_CHECKLISTS).document(docId)
    try {
      docRef.delete().await()
      knownDocPaths.remove(docRef.path)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      throw e
    }
  }

  suspend fun upsertChecklistRun(
    householdId: String,
    run: ChecklistRunLog,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val docId = sanitizeDocId(run.id, "chk_run_${System.currentTimeMillis()}")
    val docRef = firestore.collection("households").document(householdId).collection(SUB_CHECKLIST_RUNS).document(docId)
    val path = docRef.path
    val cached = suspendRunCatching { docRef.get(Source.CACHE).await() }.getOrNull()
    val likelyExists = knownDocPaths.contains(path) || (cached != null && cached.exists())
    val existingOwner = cached?.getString("ownerUid")?.takeIf { it.isNotBlank() }
      ?: cached?.getString("userId")?.takeIf { it.isNotBlank() }
      ?: run.ownerUid.ifBlank { uid }
    val normalizedMembers = (coMemberUids + existingOwner).filter { it.isNotBlank() }.distinct().take(10)
    val visible = ChecklistCloudPayloadMapper.resolveVisibleToUids(run.privateItem, existingOwner, normalizedMembers)
    val membershipUpdatePayload = mapOf(
      "memberUids" to normalizedMembers,
      "visibleToUids" to visible,
      "updatedAt" to FieldValue.serverTimestamp()
    )

    if (likelyExists) {
      try {
        docRef.update(membershipUpdatePayload).await()
        knownDocPaths.add(path)
        return@suspendRunCatching
      } catch (e: CancellationException) {
        throw e
      } catch (e: FirebaseFirestoreException) {
        if (e.code != FirebaseFirestoreException.Code.NOT_FOUND) {
          handleFirestoreError(e, OperationType.UPDATE, path)
          throw e
        }
        knownDocPaths.remove(path)
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, path)
        throw e
      }
    }

    try {
      val payload = ChecklistCloudPayloadMapper.checklistRunCreatePayload(uid, householdId, coMemberUids, run)
      docRef.set(payload).await()
      knownDocPaths.add(path)
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseFirestoreException) {
      if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
        try {
          docRef.update(membershipUpdatePayload).await()
          knownDocPaths.add(path)
          return@suspendRunCatching
        } catch (updateErr: CancellationException) {
          throw updateErr
        } catch (updateErr: Exception) {
          handleFirestoreError(updateErr, OperationType.UPDATE, path)
          throw updateErr
        }
      }
      handleFirestoreError(e, OperationType.CREATE, path)
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      throw e
    }
  }

  suspend fun deleteChecklistRun(householdId: String, runId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(runId, runId)
    val docRef = firestore.collection("households").document(householdId).collection(SUB_CHECKLIST_RUNS).document(docId)
    try {
      docRef.delete().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      throw e
    }
  }
}
