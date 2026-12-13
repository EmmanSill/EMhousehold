package com.example.familyos.data.remote

import androidx.annotation.Keep
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.HouseholdRoutine
import com.example.familyos.model.RoutineApprovalStatus
import com.example.familyos.model.RoutineJsonCodec
import com.example.familyos.model.RoutineRecurrence
import com.example.familyos.model.RoutineRunLog
import com.example.familyos.model.RoutineTimeBlock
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
data class CloudHouseholdRoutine(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val visibleToUids: List<String> = emptyList(),
  val ownerUid: String = "",
  val privateItem: Boolean = false,
  val title: String = "",
  val description: String = "",
  val timeBlock: String = RoutineTimeBlock.MORNING.name,
  val scheduledTime: String = "07:15",
  val recurrence: String = RoutineRecurrence.DAILY.name,
  val daysOfWeekCsv: String = "",
  val lastResetCycleKey: String = "",
  val assignedMemberIdsJson: String = "[]",
  val assignedMemberNamesJson: String = "[]",
  val stepsJson: String = "[]",
  val gamificationEnabled: Boolean = false,
  val pointsReward: Long = 20L,
  val requiresApproval: Boolean = false,
  val approvalStatus: String = RoutineApprovalStatus.NONE.name,
  val approvedByName: String = "",
  val approvalNote: String = "",
  val streakCount: Long = 0L,
  val bestStreakCount: Long = 0L,
  val lastCompletedDateString: String = "",
  val pinned: Boolean = false,
  val templateBlueprint: Boolean = false,
  val archived: Boolean = false,
  val ownerMemberId: String = "",
  val ownerMemberName: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = "",
  val clientUpdatedAt: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): HouseholdRoutine = HouseholdRoutine(
    id = id,
    title = title.ifBlank { "Household Routine" },
    description = description,
    timeBlock = RoutineTimeBlock.fromNameOrDefault(timeBlock),
    scheduledTime = scheduledTime.ifBlank { "07:15" },
    recurrence = RoutineRecurrence.fromNameOrDefault(recurrence),
    daysOfWeek = RoutineJsonCodec.decodeIntList(daysOfWeekCsv),
    lastResetCycleKey = lastResetCycleKey,
    assignedMemberIds = RoutineJsonCodec.decodeStringList(assignedMemberIdsJson),
    assignedMemberNames = RoutineJsonCodec.decodeStringList(assignedMemberNamesJson),
    steps = RoutineJsonCodec.decodeSteps(stepsJson),
    gamificationEnabled = gamificationEnabled,
    pointsReward = pointsReward.toInt().coerceIn(1, 5000),
    requiresApproval = requiresApproval,
    approvalStatus = RoutineApprovalStatus.fromNameOrDefault(approvalStatus),
    approvedByName = approvedByName,
    approvalNote = approvalNote,
    streakCount = streakCount.toInt().coerceAtLeast(0),
    bestStreakCount = bestStreakCount.toInt().coerceAtLeast(0),
    lastCompletedDateString = lastCompletedDateString,
    pinned = pinned,
    isTemplate = templateBlueprint,
    archived = archived,
    privateItem = privateItem,
    ownerMemberId = ownerMemberId,
    ownerMemberName = ownerMemberName,
    ownerUid = ownerUid.ifBlank { userId },
    createdByMemberId = createdByMemberId,
    createdByName = createdByName,
    updatedAtMillis = clientUpdatedAt.takeIf { it > 0L } ?: updatedAt?.toDate()?.time ?: System.currentTimeMillis()
  )
}

@Keep
@IgnoreExtraProperties
data class CloudRoutineRunLog(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val visibleToUids: List<String> = emptyList(),
  val ownerUid: String = "",
  val privateItem: Boolean = false,
  val routineId: String = "",
  val routineTitle: String = "",
  val timeBlock: String = RoutineTimeBlock.MORNING.name,
  val cycleKey: String = "",
  val completedStepCount: Long = 0L,
  val totalStepCount: Long = 0L,
  val completionPercent: Long = 0L,
  val durationSecondsSpent: Long = 0L,
  val completedByMemberId: String = "",
  val completedByMemberName: String = "",
  val pointsAwarded: Long = 0L,
  val approvalStatus: String = RoutineApprovalStatus.NONE.name,
  val approvedByName: String = "",
  val notes: String = "",
  val timestampMillis: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): RoutineRunLog = RoutineRunLog(
    id = id,
    routineId = routineId,
    routineTitle = routineTitle.ifBlank { "Household Routine" },
    timeBlock = RoutineTimeBlock.fromNameOrDefault(timeBlock),
    cycleKey = cycleKey,
    completedStepCount = completedStepCount.toInt().coerceAtLeast(0),
    totalStepCount = totalStepCount.toInt().coerceAtLeast(0),
    completionPercent = completionPercent.toInt().coerceIn(0, 100),
    durationSecondsSpent = durationSecondsSpent.toInt().coerceAtLeast(0),
    completedByMemberId = completedByMemberId,
    completedByMemberName = completedByMemberName,
    pointsAwarded = pointsAwarded.toInt().coerceAtLeast(0),
    approvalStatus = RoutineApprovalStatus.fromNameOrDefault(approvalStatus),
    approvedByName = approvedByName,
    notes = notes,
    privateItem = privateItem,
    ownerUid = ownerUid.ifBlank { userId },
    timestampMillis = timestampMillis.takeIf { it > 0L } ?: updatedAt?.toDate()?.time ?: System.currentTimeMillis()
  )
}

object RoutineCloudPayloadMapper {
  fun resolveVisibleToUids(privateItem: Boolean, ownerUid: String, memberUids: List<String>): List<String> {
    val normalized = (memberUids + ownerUid).filter { it.isNotBlank() }.distinct().take(10)
    return if (privateItem) listOf(ownerUid) else normalized
  }

  fun routineMutableFields(
    routine: HouseholdRoutine,
    ownerUid: String,
    memberUids: List<String>
  ): Map<String, Any> {
    val normalizedMembers = (memberUids + ownerUid).filter { it.isNotBlank() }.distinct().take(10)
    val visible = resolveVisibleToUids(routine.privateItem, ownerUid, normalizedMembers)
    return mapOf(
      "memberUids" to normalizedMembers,
      "visibleToUids" to visible,
      "privateItem" to routine.privateItem,
      "title" to routine.title.trim().ifBlank { "Routine" }.take(140),
      "description" to routine.description.trim().take(600),
      "timeBlock" to routine.timeBlock.name,
      "scheduledTime" to routine.scheduledTime.ifBlank { "07:15" }.take(20),
      "recurrence" to routine.recurrence.name,
      "daysOfWeekCsv" to RoutineJsonCodec.encodeIntList(routine.daysOfWeek).take(30),
      "lastResetCycleKey" to routine.lastResetCycleKey.take(30),
      "assignedMemberIdsJson" to RoutineJsonCodec.encodeStringList(routine.assignedMemberIds).take(2000),
      "assignedMemberNamesJson" to RoutineJsonCodec.encodeStringList(routine.assignedMemberNames).take(2000),
      "stepsJson" to RoutineJsonCodec.encodeSteps(routine.steps).take(48000),
      "gamificationEnabled" to routine.gamificationEnabled,
      "pointsReward" to routine.pointsReward.coerceIn(1, 5000),
      "requiresApproval" to routine.requiresApproval,
      "approvalStatus" to routine.approvalStatus.name,
      "approvedByName" to routine.approvedByName.take(80),
      "approvalNote" to routine.approvalNote.take(300),
      "streakCount" to routine.streakCount.coerceIn(0, 100000),
      "bestStreakCount" to routine.bestStreakCount.coerceIn(0, 100000),
      "lastCompletedDateString" to routine.lastCompletedDateString.take(20),
      "pinned" to routine.pinned,
      "templateBlueprint" to routine.isTemplate,
      "archived" to routine.archived,
      "ownerMemberId" to routine.ownerMemberId.take(128),
      "ownerMemberName" to routine.ownerMemberName.take(80),
      "createdByMemberId" to routine.createdByMemberId.take(128),
      "createdByName" to routine.createdByName.take(80),
      "clientUpdatedAt" to routine.updatedAtMillis.coerceAtLeast(0L),
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun routineCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    routine: HouseholdRoutine
  ): Map<String, Any> = buildMap {
    put("userId", uid)
    put("householdId", householdId)
    put("ownerUid", uid)
    putAll(routineMutableFields(routine, uid, memberUids))
    put("createdAt", FieldValue.serverTimestamp())
  }

  fun routineRunCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    run: RoutineRunLog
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
      "routineId" to run.routineId.take(128),
      "routineTitle" to run.routineTitle.trim().ifBlank { "Routine" }.take(140),
      "timeBlock" to run.timeBlock.name,
      "cycleKey" to run.cycleKey.take(30),
      "completedStepCount" to run.completedStepCount.coerceAtLeast(0),
      "totalStepCount" to run.totalStepCount.coerceAtLeast(0),
      "completionPercent" to run.completionPercent.coerceIn(0, 100),
      "durationSecondsSpent" to run.durationSecondsSpent.coerceAtLeast(0),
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

class RoutineCloudRepository(
  private val firestore: FirebaseFirestore,
  private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
  companion object {
    const val SUB_ROUTINES = "routines"
    const val SUB_ROUTINE_RUNS = "routine_runs"
  }

  private val knownDocPaths = ConcurrentHashMap.newKeySet<String>()

  fun clearKnownDocumentCache() {
    knownDocPaths.clear()
  }

  private fun requireUserId(): String =
    auth.currentUser?.uid?.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("Google Sign-In required for household routine sync.")

  private fun sanitizeDocId(rawId: String, fallback: String): String {
    val clean = rawId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    return (clean.ifBlank { fallback }).take(120)
  }

  fun observeRoutines(householdId: String): Flow<List<HouseholdRoutine>> {
    val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return flowOf(emptyList())
    if (householdId.isBlank()) return flowOf(emptyList())
    val col = firestore.collection("households").document(householdId).collection(SUB_ROUTINES)
    return col.whereArrayContains("visibleToUids", uid)
      .snapshots()
      .map { snap ->
        snap.documents.mapNotNull { doc ->
          runCatching {
            doc.toObject(CloudHouseholdRoutine::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

  fun observeRoutineRuns(householdId: String): Flow<List<RoutineRunLog>> {
    val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return flowOf(emptyList())
    if (householdId.isBlank()) return flowOf(emptyList())
    val col = firestore.collection("households").document(householdId).collection(SUB_ROUTINE_RUNS)
    return col.whereArrayContains("visibleToUids", uid)
      .snapshots()
      .map { snap ->
        snap.documents.mapNotNull { doc ->
          runCatching {
            doc.toObject(CloudRoutineRunLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

  suspend fun upsertRoutine(
    householdId: String,
    routine: HouseholdRoutine,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val docId = sanitizeDocId(routine.id, "rtn_${System.currentTimeMillis()}")
    val docRef: DocumentReference = firestore.collection("households")
      .document(householdId)
      .collection(SUB_ROUTINES)
      .document(docId)
    val path = docRef.path
    val cached = suspendRunCatching { docRef.get(Source.CACHE).await() }.getOrNull()
    val likelyExists = knownDocPaths.contains(path) || (cached != null && cached.exists())
    val existingOwner = cached?.getString("ownerUid")?.takeIf { it.isNotBlank() }
      ?: cached?.getString("userId")?.takeIf { it.isNotBlank() }
      ?: routine.ownerUid.ifBlank { uid }
    val updatePayload = RoutineCloudPayloadMapper.routineMutableFields(routine, existingOwner, coMemberUids)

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
      val createPayload = RoutineCloudPayloadMapper.routineCreatePayload(uid, householdId, coMemberUids, routine)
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

  suspend fun deleteRoutine(householdId: String, routineId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(routineId, routineId)
    val docRef = firestore.collection("households").document(householdId).collection(SUB_ROUTINES).document(docId)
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

  suspend fun upsertRoutineRun(
    householdId: String,
    run: RoutineRunLog,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val docId = sanitizeDocId(run.id, "rrun_${System.currentTimeMillis()}")
    val docRef = firestore.collection("households").document(householdId).collection(SUB_ROUTINE_RUNS).document(docId)
    val path = docRef.path
    val cached = suspendRunCatching { docRef.get(Source.CACHE).await() }.getOrNull()
    val likelyExists = knownDocPaths.contains(path) || (cached != null && cached.exists())
    val existingOwner = cached?.getString("ownerUid")?.takeIf { it.isNotBlank() }
      ?: cached?.getString("userId")?.takeIf { it.isNotBlank() }
      ?: run.ownerUid.ifBlank { uid }
    val normalizedMembers = (coMemberUids + existingOwner).filter { it.isNotBlank() }.distinct().take(10)
    val visible = RoutineCloudPayloadMapper.resolveVisibleToUids(run.privateItem, existingOwner, normalizedMembers)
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
      val payload = RoutineCloudPayloadMapper.routineRunCreatePayload(uid, householdId, coMemberUids, run)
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

  suspend fun deleteRoutineRun(householdId: String, runId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(runId, runId)
    val docRef = firestore.collection("households").document(householdId).collection(SUB_ROUTINE_RUNS).document(docId)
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
