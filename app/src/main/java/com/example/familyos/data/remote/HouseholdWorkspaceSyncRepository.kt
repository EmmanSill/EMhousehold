package com.example.familyos.data.remote

import android.content.Context
import com.example.R
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.AppSettings
import com.example.familyos.model.BodyCareLog
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.CalendarEventCategory
import com.example.familyos.model.ChoreActivityLog
import com.example.familyos.model.ChoreReward
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.ChoreSupplyItem
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.FoodWasteRecord
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.HouseholdActivityEvent
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdNote
import com.example.familyos.model.HouseholdPermissionsPolicy
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.InventoryMovement
import com.example.familyos.model.MaintenanceHealthStatus
import com.example.familyos.model.MaintenanceScheduleType
import com.example.familyos.model.MaintenanceServiceLog
import com.example.familyos.model.MaintenanceSystemCategory
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.MaintenanceTaskStatus
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.PrepStatus
import com.example.familyos.model.Recipe
import com.example.familyos.model.ReminderSettings
import com.example.familyos.model.ResettableSpace
import com.example.familyos.model.StockLevel
import com.example.familyos.model.WardrobeCapsule
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WishlistItem
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

/**
 * Full real-time Firestore sync repository for all shared household data under
 * `/households/{householdId}/{subcollection}`.
 *
 * Every query uses `.whereArrayContains("memberUids", uid)` for zero-trust rules alignment
 * with no composite index requirements, and every write safely chooses `.update()` vs `.set()`
 * so co-members can edit each other's items without touching immutable `userId`/`createdAt` fields.
 */
class HouseholdWorkspaceSyncRepository(private val db: FirebaseFirestore) {

  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private val auth = Firebase.auth
  internal val knownDocPaths = ConcurrentHashMap.newKeySet<String>()
  private val checklistCloudRepo by lazy { ChecklistCloudRepository(db) }
  private val goalProjectCloudRepo by lazy { GoalProjectCloudRepository(db) }
  private val routineCloudRepo by lazy { RoutineCloudRepository(db) }
  val financeCloudRepo by lazy { FinanceCloudRepository(db) }

  fun observeChecklists(householdId: String): Flow<List<com.example.familyos.model.HouseholdChecklist>> =
    checklistCloudRepo.observeChecklists(householdId)

  fun observeChecklistRuns(householdId: String): Flow<List<com.example.familyos.model.ChecklistRunLog>> =
    checklistCloudRepo.observeChecklistRuns(householdId)

  suspend fun upsertChecklist(
    householdId: String,
    checklist: com.example.familyos.model.HouseholdChecklist,
    coMemberUids: List<String>
  ): Result<Unit> = checklistCloudRepo.upsertChecklist(householdId, checklist, coMemberUids)

  suspend fun deleteChecklist(householdId: String, checklistId: String): Result<Unit> =
    checklistCloudRepo.deleteChecklist(householdId, checklistId)

  suspend fun upsertChecklistRun(
    householdId: String,
    run: com.example.familyos.model.ChecklistRunLog,
    coMemberUids: List<String>
  ): Result<Unit> = checklistCloudRepo.upsertChecklistRun(householdId, run, coMemberUids)

  suspend fun deleteChecklistRun(householdId: String, runId: String): Result<Unit> =
    checklistCloudRepo.deleteChecklistRun(householdId, runId)

  fun observeRoutines(householdId: String): Flow<List<com.example.familyos.model.HouseholdRoutine>> =
    routineCloudRepo.observeRoutines(householdId)

  fun observeRoutineRuns(householdId: String): Flow<List<com.example.familyos.model.RoutineRunLog>> =
    routineCloudRepo.observeRoutineRuns(householdId)

  suspend fun upsertRoutine(
    householdId: String,
    routine: com.example.familyos.model.HouseholdRoutine,
    coMemberUids: List<String>
  ): Result<Unit> = routineCloudRepo.upsertRoutine(householdId, routine, coMemberUids)

  suspend fun deleteRoutine(householdId: String, routineId: String): Result<Unit> =
    routineCloudRepo.deleteRoutine(householdId, routineId)

  suspend fun upsertRoutineRun(
    householdId: String,
    run: com.example.familyos.model.RoutineRunLog,
    coMemberUids: List<String>
  ): Result<Unit> = routineCloudRepo.upsertRoutineRun(householdId, run, coMemberUids)

  suspend fun deleteRoutineRun(householdId: String, runId: String): Result<Unit> =
    routineCloudRepo.deleteRoutineRun(householdId, runId)

  fun observeGoals(householdId: String): Flow<List<com.example.familyos.model.HouseholdGoal>> =
    goalProjectCloudRepo.observeGoals(householdId)

  fun observeGoalProjects(householdId: String): Flow<List<com.example.familyos.model.GoalProject>> =
    goalProjectCloudRepo.observeGoalProjects(householdId)

  fun observeProjectTasks(householdId: String): Flow<List<com.example.familyos.model.ProjectTask>> =
    goalProjectCloudRepo.observeProjectTasks(householdId)

  suspend fun upsertGoal(
    householdId: String,
    goal: com.example.familyos.model.HouseholdGoal,
    coMemberUids: List<String>
  ): Result<Unit> = goalProjectCloudRepo.upsertGoal(householdId, goal, coMemberUids)

  suspend fun deleteGoal(householdId: String, goalId: String): Result<Unit> =
    goalProjectCloudRepo.deleteGoal(householdId, goalId)

  suspend fun upsertGoalProject(
    householdId: String,
    project: com.example.familyos.model.GoalProject,
    coMemberUids: List<String>
  ): Result<Unit> = goalProjectCloudRepo.upsertGoalProject(householdId, project, coMemberUids)

  suspend fun deleteGoalProject(householdId: String, projectId: String): Result<Unit> =
    goalProjectCloudRepo.deleteGoalProject(householdId, projectId)

  suspend fun upsertProjectTask(
    householdId: String,
    task: com.example.familyos.model.ProjectTask,
    coMemberUids: List<String>
  ): Result<Unit> = goalProjectCloudRepo.upsertProjectTask(householdId, task, coMemberUids)

  suspend fun deleteProjectTask(householdId: String, taskId: String): Result<Unit> =
    goalProjectCloudRepo.deleteProjectTask(householdId, taskId)

  internal fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  internal fun normalizedMemberUids(uid: String, coMemberUids: List<String>): List<String> {
    return (listOf(uid) + coMemberUids).filter { it.isNotBlank() }.distinct().take(10)
  }

  internal fun sanitizeDocId(raw: String, fallback: String): String {
    return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { fallback }
  }

  internal fun householdSubcollection(householdId: String, name: String) =
    db.collection("households").document(householdId).collection(name)

  fun clearKnownDocumentCache() {
    knownDocPaths.clear()
    checklistCloudRepo.clearKnownDocumentCache()
    goalProjectCloudRepo.clearKnownDocumentCache()
    routineCloudRepo.clearKnownDocumentCache()
    financeCloudRepo.clearKnownDocumentCache()
  }

  private suspend fun upsertDoc(
    docRef: DocumentReference,
    createPayload: Map<String, Any>,
    updatePayload: Map<String, Any>
  ) {
    val path = docRef.path
    val likelyExists = knownDocPaths.contains(path) ||
      suspendRunCatching { docRef.get(Source.CACHE).await().exists() }.getOrDefault(false)

    if (likelyExists) {
      try {
        docRef.update(updatePayload).await()
        knownDocPaths.add(path)
        return
      } catch (e: CancellationException) {
        throw e
      } catch (e: FirebaseFirestoreException) {
        if (e.code != FirebaseFirestoreException.Code.NOT_FOUND) {
          handleFirestoreError(e, OperationType.UPDATE, path)
          throw e
        }
        knownDocPaths.remove(path)
      }
    }

    try {
      docRef.set(createPayload).await()
      knownDocPaths.add(path)
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseFirestoreException) {
      if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
        try {
          docRef.update(updatePayload).await()
          knownDocPaths.add(path)
          return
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

  internal suspend fun commitBatchOperations(operations: List<(WriteBatch) -> Unit>) {
    if (operations.isEmpty()) return
    operations.chunked(MAX_BATCH_OPS).forEach { chunk ->
      val batch = db.batch()
      chunk.forEach { op -> op(batch) }
      batch.commit().await()
    }
  }

  internal suspend fun fetchExistingDocIds(
    householdId: String,
    subcollection: String,
    uid: String,
    filterField: String = "memberUids"
  ): Set<String> {
    val snap = householdSubcollection(householdId, subcollection)
      .whereArrayContains(filterField, uid)
      .get()
      .await()
    val ids = HashSet<String>(snap.documents.size)
    for (doc in snap.documents) {
      ids.add(doc.id)
      knownDocPaths.add(doc.reference.path)
    }
    return ids
  }

  internal suspend fun fetchExistingDocOwnerMap(
    householdId: String,
    subcollection: String,
    uid: String,
    filterField: String = "memberUids"
  ): Map<String, String> {
    val snap = householdSubcollection(householdId, subcollection)
      .whereArrayContains(filterField, uid)
      .get()
      .await()
    val owners = HashMap<String, String>(snap.documents.size)
    for (doc in snap.documents) {
      knownDocPaths.add(doc.reference.path)
      val existingOwner = doc.getString("ownerUid")?.ifBlank { null }
        ?: doc.getString("userId").orEmpty()
      owners[doc.id] = existingOwner
    }
    return owners
  }

  private suspend fun resolvePreservedOwnerUid(
    docRef: DocumentReference,
    preferredOwnerUid: String,
    fallbackUid: String
  ): String {
    val cached = suspendRunCatching { docRef.get(Source.CACHE).await() }.getOrNull()
    if (cached != null && cached.exists()) {
      val cachedOwner = cached.getString("ownerUid")?.ifBlank { null }
        ?: cached.getString("userId")?.ifBlank { null }
      if (!cachedOwner.isNullOrBlank()) return cachedOwner
    }
    return preferredOwnerUid.ifBlank { fallbackUid }
  }

  // =========================================================================
  // 1. WORKSPACE BOOTSTRAP CHECK
  // =========================================================================

  /**
   * Returns true if `/households/{householdId}/workspace/settings` already exists for this household.
   * Uses `whereArrayContains` (`allow list`) so a missing settings doc returns false cleanly without
   * triggering a `PERMISSION_DENIED` on an uncreated document.
   */
  suspend fun hasWorkspaceSettings(householdId: String): Boolean {
    val uid = auth.currentUser?.uid ?: return false
    if (householdId.isBlank()) return false
    val path = "households/$householdId/workspace"
    return try {
      val snap = householdSubcollection(householdId, SUB_WORKSPACE)
        .whereArrayContains("memberUids", uid)
        .get()
        .await()
      val exists = snap.documents.any { it.id == DOC_SETTINGS }
      if (exists) {
        knownDocPaths.add("households/$householdId/$SUB_WORKSPACE/$DOC_SETTINGS")
      }
      exists
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      false
    }
  }

  // =========================================================================
  // 2. REAL-TIME SNAPSHOT LISTENERS (INSTANT MULTI-DEVICE SYNC)
  // =========================================================================

  fun observeRecipes(householdId: String): Flow<List<Recipe>> = observeSubcollection(
    householdId = householdId,
    subcollection = SUB_RECIPES,
    clazz = CloudHouseholdRecipe::class.java,
    mapper = { it.toDomainModel() }
  )

  fun observeMeals(householdId: String): Flow<List<PlannedMeal>> = observeSubcollection(
    householdId = householdId,
    subcollection = SUB_MEALS,
    clazz = CloudHouseholdMeal::class.java,
    mapper = { it.toDomainModel() }
  )

  fun observeInventory(householdId: String): Flow<List<InventoryItem>> = observeSubcollection(
    householdId = householdId,
    subcollection = SUB_INVENTORY,
    clazz = CloudHouseholdInventory::class.java,
    mapper = { it.toDomainModel() }
  )

  fun observeMovements(householdId: String): Flow<List<InventoryMovement>> = observeSubcollection(
    householdId = householdId,
    subcollection = SUB_MOVEMENTS,
    clazz = CloudHouseholdMovement::class.java,
    mapper = { it.toDomainModel() }
  )

  fun observeWaste(householdId: String): Flow<List<FoodWasteRecord>> = observeSubcollection(
    householdId = householdId,
    subcollection = SUB_WASTE,
    clazz = CloudHouseholdWaste::class.java,
    mapper = { it.toDomainModel() }
  )

  fun observeProfiles(householdId: String): Flow<List<FamilyMember>> = observeSubcollection(
    householdId = householdId,
    subcollection = SUB_PROFILES,
    clazz = CloudHouseholdMemberProfile::class.java,
    mapper = { it.toDomainModel() }
  )

  fun observeActivityFeed(householdId: String): Flow<List<HouseholdActivityEvent>> = observeSubcollection(
    householdId = householdId,
    subcollection = SUB_ACTIVITY,
    clazz = CloudHouseholdActivity::class.java,
    mapper = { it.toDomainModel() }
  ).map { list ->
    list.sortedByDescending { it.timestampMillis }.take(60)
  }

  suspend fun publishActivityEvent(
    householdId: String,
    actorName: String,
    category: ActivityCategory,
    action: ActivityAction,
    summary: String,
    deepLinkUri: String = category.defaultDeepLink,
    coMemberUids: List<String> = emptyList(),
    eventId: String = "act_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(8)}"
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docRef = householdSubcollection(householdId, SUB_ACTIVITY).document(eventId)
    val payload = CloudPayloadMapper.activityCreatePayload(
      uid = uid,
      householdId = householdId,
      memberUids = memberUids,
      actorName = actorName,
      category = category,
      action = action,
      summary = summary,
      deepLinkUri = deepLinkUri,
      timestampMillis = System.currentTimeMillis()
    )
    try {
      docRef.set(payload).await()
      knownDocPaths.add(docRef.path)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      throw e
    }
  }

  /**
   * Deletes all household activity documents from `/households/{householdId}/activity`.
   * Security rules enforce `isItemOwnerOrAdmin(householdId, existing())`, allowing Admins
   * to clear the shared household log cleanly.
   */
  suspend fun clearAllActivityEvents(
    householdId: String
  ): Result<Int> = suspendRunCatching {
    val uid = requireUserId()
    val snap = try {
      householdSubcollection(householdId, SUB_ACTIVITY)
        .whereArrayContains("memberUids", uid)
        .get()
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, "households/$householdId/$SUB_ACTIVITY")
      throw e
    }
    val ops = mutableListOf<(WriteBatch) -> Unit>()
    for (doc in snap.documents) {
      knownDocPaths.remove(doc.reference.path)
      ops.add { batch -> batch.delete(doc.reference) }
    }
    try {
      commitBatchOperations(ops)
      ops.size
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "households/$householdId/$SUB_ACTIVITY")
      throw e
    }
  }

  fun observeAdminAuditLogs(householdId: String): Flow<List<com.example.familyos.model.AdminAuditLogEntry>> =
    observeSubcollection(
      householdId = householdId,
      subcollection = SUB_AUDIT_LOGS,
      clazz = CloudAdminAuditLog::class.java,
      mapper = { it.toDomainModel() }
    ).map { list ->
      list.sortedByDescending { it.timestampMillis }.take(200)
    }

  suspend fun publishAdminAuditLog(
    householdId: String,
    entry: com.example.familyos.model.AdminAuditLogEntry,
    coMemberUids: List<String> = emptyList()
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(
      entry.id.ifBlank { "audit_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(8)}" },
      "audit_${System.currentTimeMillis()}"
    )
    val docRef = householdSubcollection(householdId, SUB_AUDIT_LOGS).document(docId)
    val payload = AdminAuditCloudPayloadMapper.createPayload(
      uid = uid,
      householdId = householdId,
      memberUids = memberUids,
      entry = entry
    )
    try {
      docRef.set(payload).await()
      knownDocPaths.add(docRef.path)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      throw e
    }
  }

  suspend fun clearAllAdminAuditLogs(householdId: String): Result<Int> = suspendRunCatching {
    val uid = requireUserId()
    val snap = try {
      householdSubcollection(householdId, SUB_AUDIT_LOGS)
        .whereArrayContains("memberUids", uid)
        .get()
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, "households/$householdId/$SUB_AUDIT_LOGS")
      throw e
    }
    val ops = mutableListOf<(WriteBatch) -> Unit>()
    for (doc in snap.documents) {
      knownDocPaths.remove(doc.reference.path)
      ops.add { batch -> batch.delete(doc.reference) }
    }
    try {
      commitBatchOperations(ops)
      ops.size
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "households/$householdId/$SUB_AUDIT_LOGS")
      throw e
    }
  }

  fun observeWorkspaceSettings(householdId: String): Flow<CloudHouseholdWorkspaceSettings?> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    if (householdId.isBlank()) return@flow
    val path = "households/$householdId/$SUB_WORKSPACE"
    emitAll(
      householdSubcollection(householdId, SUB_WORKSPACE)
        .whereArrayContains("memberUids", uid)
        .snapshots()
        .map { snapshot ->
          val doc = snapshot.documents.firstOrNull { it.id == DOC_SETTINGS }
          if (doc != null) {
            knownDocPaths.add(doc.reference.path)
            doc.toObject(
              CloudHouseholdWorkspaceSettings::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observePermissionsPolicy(householdId: String): Flow<HouseholdPermissionsPolicy?> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    if (householdId.isBlank()) return@flow
    val path = "households/$householdId/$SUB_WORKSPACE"
    emitAll(
      householdSubcollection(householdId, SUB_WORKSPACE)
        .whereArrayContains("memberUids", uid)
        .snapshots()
        .map { snapshot ->
          val doc = snapshot.documents.firstOrNull { it.id == DOC_PERMISSIONS }
          if (doc != null) {
            knownDocPaths.add(doc.reference.path)
            doc.toObject(
              CloudHouseholdPermissions::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.toDomainModel()
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun upsertPermissionsPolicy(
    householdId: String,
    policy: HouseholdPermissionsPolicy,
    adminUids: List<String>,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val cleanAdmins = adminUids.filter { it.isNotBlank() }.distinct().take(10)
    val docRef = householdSubcollection(householdId, SUB_WORKSPACE).document(DOC_PERMISSIONS)
    upsertDoc(
      docRef = docRef,
      createPayload = CloudPayloadMapper.permissionsCreatePayload(
        uid = uid,
        householdId = householdId,
        policy = policy,
        adminUids = cleanAdmins,
        memberUids = memberUids
      ),
      updatePayload = CloudPayloadMapper.permissionsMutableFields(
        policy = policy,
        adminUids = cleanAdmins,
        memberUids = memberUids
      )
    )
  }

  private fun <C : Any, D> observeSubcollection(
    householdId: String,
    subcollection: String,
    clazz: Class<C>,
    filterField: String = "memberUids",
    mapper: (C) -> D
  ): Flow<List<D>> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    if (householdId.isBlank()) return@flow
    val path = "households/$householdId/$subcollection"
    emitAll(
      householdSubcollection(householdId, subcollection)
        .whereArrayContains(filterField, uid)
        .snapshots()
        .map { snapshot ->
          snapshot.documents.mapNotNull { doc ->
            knownDocPaths.add(doc.reference.path)
            doc.toObject(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.let(mapper)
          }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeChores(householdId: String): Flow<List<HouseholdChore>> =
    observeSubcollection(householdId, SUB_CHORES, CloudHouseholdChore::class.java) { it.toDomainModel() }

  fun observeChoreRewards(householdId: String): Flow<List<ChoreReward>> =
    observeSubcollection(householdId, SUB_CHORE_REWARDS, CloudChoreReward::class.java) { it.toDomainModel() }

  fun observeChoreLogs(householdId: String): Flow<List<ChoreActivityLog>> =
    observeSubcollection(householdId, SUB_CHORE_LOGS, CloudChoreLog::class.java) { it.toDomainModel() }

  fun observeChoreSupplies(householdId: String): Flow<List<ChoreSupplyItem>> =
    observeSubcollection(householdId, SUB_CHORE_SUPPLIES, CloudChoreSupplyItem::class.java) { it.toDomainModel() }

  fun observeWardrobeItems(householdId: String): Flow<List<WardrobeItem>> =
    observeSubcollection(householdId, SUB_WARDROBE_ITEMS, CloudWardrobeItem::class.java, "visibleToUids") { it.toDomainModel() }

  fun observeOutfitPlans(householdId: String): Flow<List<OutfitPlan>> =
    observeSubcollection(householdId, SUB_WARDROBE_OUTFITS, CloudOutfitPlan::class.java, "visibleToUids") { it.toDomainModel() }

  fun observeWardrobeCapsules(householdId: String): Flow<List<WardrobeCapsule>> =
    observeSubcollection(householdId, SUB_WARDROBE_CAPSULES, CloudWardrobeCapsule::class.java, "visibleToUids") { it.toDomainModel() }

  fun observeBodyCareRoutines(householdId: String): Flow<List<BodyCareRoutine>> =
    observeSubcollection(householdId, SUB_BODY_ROUTINES, CloudBodyCareRoutine::class.java, "visibleToUids") { it.toDomainModel() }

  fun observeBodyCareProducts(householdId: String): Flow<List<BodyCareProduct>> =
    observeSubcollection(householdId, SUB_BODY_PRODUCTS, CloudBodyCareProduct::class.java, "visibleToUids") { it.toDomainModel() }

  fun observeBodyCareLogs(householdId: String): Flow<List<BodyCareLog>> =
    observeSubcollection(householdId, SUB_BODY_LOGS, CloudBodyCareLog::class.java, "visibleToUids") { it.toDomainModel() }

  fun observeWishlistItems(householdId: String): Flow<List<WishlistItem>> =
    observeSubcollection(householdId, SUB_WISHLISTS, CloudWishlistItem::class.java, "visibleToUids") { it.toDomainModel() }

  private fun <D> observeRawSubcollection(
    householdId: String,
    subcollection: String,
    filterField: String = "memberUids",
    mapper: (DocumentSnapshot) -> D?
  ): Flow<List<D>> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    if (householdId.isBlank()) return@flow
    val path = "households/$householdId/$subcollection"
    emitAll(
      householdSubcollection(householdId, subcollection)
        .whereArrayContains(filterField, uid)
        .snapshots()
        .map { snapshot ->
          snapshot.documents.mapNotNull { doc ->
            knownDocPaths.add(doc.reference.path)
            runCatching { mapper(doc) }.getOrNull()
          }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeMaintenanceTasks(householdId: String): Flow<List<MaintenanceTask>> =
    observeRawSubcollection(householdId, SUB_MAINTENANCE_TASKS) { doc ->
      val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@observeRawSubcollection null
      MaintenanceTask(
        id = doc.id,
        title = (data["title"] as? String).orEmpty().ifBlank { return@observeRawSubcollection null },
        systemCategory = MaintenanceSystemCategory.entries.firstOrNull {
          it.name == (data["systemCategory"] as? String)
        } ?: MaintenanceSystemCategory.GENERAL,
        scheduleType = MaintenanceScheduleType.entries.firstOrNull {
          it.name == (data["scheduleType"] as? String)
        } ?: MaintenanceScheduleType.SEASONAL,
        dueDateString = (data["dueDateString"] as? String).orEmpty(),
        status = MaintenanceTaskStatus.entries.firstOrNull {
          it.name == (data["status"] as? String)
        } ?: MaintenanceTaskStatus.SCHEDULED,
        assignedMemberId = (data["assignedMemberId"] as? String).orEmpty(),
        assignedMemberName = (data["assignedMemberName"] as? String).orEmpty(),
        estimatedCostCents = (data["estimatedCostCents"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
        notes = (data["notes"] as? String).orEmpty(),
        checklistPinned = data["checklistPinned"] as? Boolean ?: false,
        completedAtMillis = (data["completedAtMillis"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
        createdByUid = (data["userId"] as? String).orEmpty(),
        createdByMemberId = (data["createdByMemberId"] as? String).orEmpty(),
        createdByName = (data["createdByName"] as? String).orEmpty()
      )
    }

  fun observeRelationshipPeople(householdId: String): Flow<List<com.example.familyos.model.RelationshipPerson>> =
    observeRawSubcollection(householdId, SUB_RELATIONSHIP_PEOPLE, "visibleToUids") { doc ->
      val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@observeRawSubcollection null
      RelationshipCloudPayloadMapper.personFromCloudMap(doc.id, householdId, data)
    }

  fun observeRelationshipLinks(householdId: String): Flow<List<com.example.familyos.model.RelationshipLink>> =
    observeRawSubcollection(householdId, SUB_RELATIONSHIP_LINKS) { doc ->
      val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@observeRawSubcollection null
      RelationshipCloudPayloadMapper.linkFromCloudMap(doc.id, householdId, data)
    }

  fun observeRelationshipInteractions(householdId: String): Flow<List<com.example.familyos.model.RelationshipInteractionLog>> =
    observeRawSubcollection(householdId, SUB_RELATIONSHIP_INTERACTIONS, "visibleToUids") { doc ->
      val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@observeRawSubcollection null
      RelationshipCloudPayloadMapper.interactionFromCloudMap(doc.id, householdId, data)
    }

  fun observeRelationshipMilestones(householdId: String): Flow<List<com.example.familyos.model.RelationshipMilestone>> =
    observeRawSubcollection(householdId, SUB_RELATIONSHIP_MILESTONES, "visibleToUids") { doc ->
      val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@observeRawSubcollection null
      RelationshipCloudPayloadMapper.milestoneFromCloudMap(doc.id, householdId, data)
    }

  fun observeExternalContacts(householdId: String): Flow<List<com.example.familyos.model.ExternalContact>> =
    observeRawSubcollection(householdId, SUB_EXTERNAL_CONTACTS, "visibleToUids") { doc ->
      val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@observeRawSubcollection null
      RelationshipCloudPayloadMapper.externalContactFromCloudMap(doc.id, householdId, data)
    }

  fun observeLibraryBooks(householdId: String): Flow<List<com.example.familyos.model.LibraryBook>> =
    observeRawSubcollection(householdId, SUB_LIBRARY_BOOKS, "visibleToUids") { doc ->
      val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@observeRawSubcollection null
      LibraryGrowthCloudPayloadMapper.bookFromCloudMap(doc.id, data)
    }

  fun observeStudyAreas(householdId: String): Flow<List<com.example.familyos.model.StudyArea>> =
    observeRawSubcollection(householdId, SUB_STUDY_AREAS) { doc ->
      val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@observeRawSubcollection null
      LibraryGrowthCloudPayloadMapper.studyAreaFromCloudMap(doc.id, data)
    }

  fun observeGrowthGoals(householdId: String): Flow<List<com.example.familyos.model.PersonalGrowthGoal>> =
    observeRawSubcollection(householdId, SUB_GROWTH_GOALS, "visibleToUids") { doc ->
      val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@observeRawSubcollection null
      LibraryGrowthCloudPayloadMapper.growthGoalFromCloudMap(doc.id, data)
    }

  fun observeStudySessions(householdId: String): Flow<List<com.example.familyos.model.StudySessionLog>> =
    observeRawSubcollection(householdId, SUB_STUDY_SESSIONS, "visibleToUids") { doc ->
      val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@observeRawSubcollection null
      LibraryGrowthCloudPayloadMapper.studySessionFromCloudMap(doc.id, data)
    }

  fun observeStudyNotes(householdId: String): Flow<List<com.example.familyos.model.StudyReflectionNote>> =
    observeRawSubcollection(householdId, SUB_STUDY_NOTES, "visibleToUids") { doc ->
      val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@observeRawSubcollection null
      LibraryGrowthCloudPayloadMapper.studyNoteFromCloudMap(doc.id, data)
    }

  fun observeMaintenanceServiceLogs(householdId: String): Flow<List<MaintenanceServiceLog>> =
    observeRawSubcollection(householdId, SUB_MAINTENANCE_LOGS) { doc ->
      val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@observeRawSubcollection null
      MaintenanceServiceLog(
        id = doc.id,
        taskId = (data["taskId"] as? String).orEmpty(),
        systemCategory = MaintenanceSystemCategory.entries.firstOrNull {
          it.name == (data["systemCategory"] as? String)
        } ?: MaintenanceSystemCategory.HVAC,
        title = (data["title"] as? String).orEmpty().ifBlank { return@observeRawSubcollection null },
        serviceDateString = (data["serviceDateString"] as? String).orEmpty(),
        itemCount = (data["itemCount"] as? Number)?.toInt()?.coerceIn(1, 500) ?: 1,
        costCents = (data["costCents"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
        providerOrNotes = (data["providerOrNotes"] as? String).orEmpty(),
        healthStatus = MaintenanceHealthStatus.entries.firstOrNull {
          it.name == (data["healthStatus"] as? String)
        } ?: MaintenanceHealthStatus.GOOD,
        performedByMemberName = (data["performedByMemberName"] as? String).orEmpty(),
        isExternalWorkerVisit = data["isExternalWorkerVisit"] as? Boolean ?: false,
        workerName = (data["workerName"] as? String).orEmpty(),
        companyName = (data["companyName"] as? String).orEmpty(),
        visitType = normalizeMaintenanceVisitType((data["visitType"] as? String).orEmpty()),
        problemReported = (data["problemReported"] as? String).orEmpty(),
        isProblemSolved = data["isProblemSolved"] as? Boolean ?: true,
        promisedCallbackDateString = (data["promisedCallbackDateString"] as? String).orEmpty(),
        createdByUid = (data["userId"] as? String).orEmpty(),
        createdByMemberId = (data["createdByMemberId"] as? String).orEmpty(),
        createdByName = (data["createdByName"] as? String).orEmpty()
      )
    }

  fun observeHouseholdNotes(householdId: String): Flow<List<HouseholdNote>> =
    observeRawSubcollection(householdId, SUB_HOUSEHOLD_NOTES) { doc ->
      val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@observeRawSubcollection null
      HouseholdNote(
        id = doc.id,
        title = (data["title"] as? String).orEmpty().ifBlank { return@observeRawSubcollection null },
        body = (data["body"] as? String).orEmpty(),
        dueLabel = (data["dueLabel"] as? String).orEmpty(),
        pinned = data["pinned"] as? Boolean ?: false,
        completed = data["completed"] as? Boolean ?: false,
        authorMemberName = (data["authorMemberName"] as? String).orEmpty(),
        timestampMillis = (data["timestampMillis"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
        createdByUid = (data["userId"] as? String).orEmpty(),
        createdByMemberId = (data["createdByMemberId"] as? String).orEmpty(),
        createdByName = (data["createdByName"] as? String).orEmpty()
      )
    }

  fun observeCalendarEvents(householdId: String): Flow<List<FamilyCalendarEvent>> =
    observeRawSubcollection(householdId, SUB_CALENDAR_EVENTS) { doc ->
      val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return@observeRawSubcollection null
      FamilyCalendarEvent(
        id = doc.id,
        title = (data["title"] as? String).orEmpty().ifBlank { return@observeRawSubcollection null },
        dateString = (data["dateString"] as? String).orEmpty(),
        startTime = (data["startTime"] as? String).orEmpty().ifBlank { "09:00" },
        endTime = (data["endTime"] as? String).orEmpty().ifBlank { "10:00" },
        allDay = data["allDay"] as? Boolean ?: false,
        eventCategory = CalendarEventCategory.entries.firstOrNull {
          it.name == (data["eventCategory"] as? String)
        } ?: CalendarEventCategory.FAMILY,
        memberIds = (data["memberIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
        memberNames = (data["memberNames"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
        locationOrNote = (data["locationOrNote"] as? String).orEmpty(),
        weatherTag = (data["weatherTag"] as? String).orEmpty(),
        colorKey = (data["colorKey"] as? String).orEmpty().ifBlank { "indigo" },
        createdByUid = (data["userId"] as? String).orEmpty(),
        createdByMemberId = (data["createdByMemberId"] as? String).orEmpty(),
        createdByName = (data["createdByName"] as? String).orEmpty()
      )
    }

  // =========================================================================
  // 3. SINGLE-ITEM REAL-TIME CRUD WRITES
  // =========================================================================

  suspend fun upsertRecipe(
    householdId: String,
    recipe: Recipe,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(recipe.id, "rec_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_RECIPES).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = CloudPayloadMapper.recipeCreatePayload(uid, householdId, memberUids, recipe),
      updatePayload = CloudPayloadMapper.recipeMutableFields(recipe, memberUids)
    )
  }

  suspend fun deleteRecipe(householdId: String, recipeId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(recipeId, recipeId)
    val docRef = householdSubcollection(householdId, SUB_RECIPES).document(docId)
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

  suspend fun upsertMeal(
    householdId: String,
    meal: PlannedMeal,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(meal.id, "meal_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_MEALS).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = CloudPayloadMapper.mealCreatePayload(uid, householdId, memberUids, meal),
      updatePayload = CloudPayloadMapper.mealMutableFields(meal, memberUids)
    )
  }

  suspend fun deleteMeal(householdId: String, mealId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(mealId, mealId)
    val docRef = householdSubcollection(householdId, SUB_MEALS).document(docId)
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

  suspend fun upsertInventory(
    householdId: String,
    item: InventoryItem,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(item.id, "inv_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_INVENTORY).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = CloudPayloadMapper.inventoryCreatePayload(uid, householdId, memberUids, item),
      updatePayload = CloudPayloadMapper.inventoryMutableFields(item, memberUids)
    )
  }

  suspend fun deleteInventory(householdId: String, itemId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(itemId, itemId)
    val docRef = householdSubcollection(householdId, SUB_INVENTORY).document(docId)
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

  suspend fun upsertMovement(
    householdId: String,
    movement: InventoryMovement,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(movement.id, "mov_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_MOVEMENTS).document(docId)
    if (knownDocPaths.contains(docRef.path)) return@suspendRunCatching
    try {
      docRef.set(CloudPayloadMapper.movementCreatePayload(uid, householdId, memberUids, movement)).await()
      knownDocPaths.add(docRef.path)
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseFirestoreException) {
      if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
        // Movement already exists on server; movements are immutable history logs.
        knownDocPaths.add(docRef.path)
        return@suspendRunCatching
      }
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      throw e
    }
  }

  suspend fun clearAllMovements(householdId: String): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val path = "households/$householdId/$SUB_MOVEMENTS"
    try {
      val snap = householdSubcollection(householdId, SUB_MOVEMENTS)
        .whereArrayContains("memberUids", uid)
        .get()
        .await()
      val ops = snap.documents.map { doc ->
        knownDocPaths.remove(doc.reference.path)
        val op: (WriteBatch) -> Unit = { batch -> batch.delete(doc.reference) }
        op
      }
      commitBatchOperations(ops)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      throw e
    }
  }

  suspend fun upsertWaste(
    householdId: String,
    record: FoodWasteRecord,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(record.id, "waste_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_WASTE).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = CloudPayloadMapper.wasteCreatePayload(uid, householdId, memberUids, record),
      updatePayload = CloudPayloadMapper.wasteMutableFields(record, memberUids)
    )
  }

  suspend fun upsertProfile(
    householdId: String,
    member: FamilyMember,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(member.id, "profile_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_PROFILES).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = CloudPayloadMapper.profileCreatePayload(uid, householdId, memberUids, member),
      updatePayload = CloudPayloadMapper.profileMutableFields(member, memberUids)
    )
  }

  suspend fun deleteProfile(householdId: String, profileId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(profileId, profileId)
    val docRef = householdSubcollection(householdId, SUB_PROFILES).document(docId)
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

  suspend fun upsertWorkspaceSettings(
    householdId: String,
    appSettings: AppSettings,
    foodBudget: FoodBudget,
    reminderSettings: ReminderSettings,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docRef = householdSubcollection(householdId, SUB_WORKSPACE).document(DOC_SETTINGS)
    upsertDoc(
      docRef = docRef,
      createPayload = CloudPayloadMapper.workspaceSettingsCreatePayload(
        uid = uid,
        householdId = householdId,
        memberUids = memberUids,
        appSettings = appSettings,
        foodBudget = foodBudget,
        reminderSettings = reminderSettings
      ),
      updatePayload = CloudPayloadMapper.workspaceSettingsMutableFields(
        appSettings = appSettings,
        foodBudget = foodBudget,
        reminderSettings = reminderSettings,
        memberUids = memberUids
      )
    )
  }

  suspend fun upsertChore(
    householdId: String,
    chore: HouseholdChore,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(chore.id, "chore_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_CHORES).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = CloudPayloadMapper.choreCreatePayload(uid, householdId, memberUids, chore),
      updatePayload = CloudPayloadMapper.choreMutableFields(chore, memberUids)
    )
  }

  suspend fun deleteChore(householdId: String, choreId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(choreId, choreId)
    val docRef = householdSubcollection(householdId, SUB_CHORES).document(docId)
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

  suspend fun upsertChoreReward(
    householdId: String,
    reward: ChoreReward,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(reward.id, "reward_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_CHORE_REWARDS).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = CloudPayloadMapper.choreRewardCreatePayload(uid, householdId, memberUids, reward),
      updatePayload = CloudPayloadMapper.choreRewardMutableFields(reward, memberUids)
    )
  }

  suspend fun deleteChoreReward(householdId: String, rewardId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(rewardId, rewardId)
    val docRef = householdSubcollection(householdId, SUB_CHORE_REWARDS).document(docId)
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

  suspend fun upsertChoreLog(
    householdId: String,
    log: ChoreActivityLog,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(log.id, "clog_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_CHORE_LOGS).document(docId)
    val createPayload = CloudPayloadMapper.choreLogCreatePayload(uid, householdId, memberUids, log)
    val updatePayload = mapOf(
      "memberUids" to memberUids,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    upsertDoc(
      docRef = docRef,
      createPayload = createPayload,
      updatePayload = updatePayload
    )
  }

  suspend fun deleteChoreLog(householdId: String, logId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(logId, logId)
    val docRef = householdSubcollection(householdId, SUB_CHORE_LOGS).document(docId)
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

  suspend fun upsertChoreSupply(
    householdId: String,
    supply: ChoreSupplyItem,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(supply.id, "csup_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_CHORE_SUPPLIES).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = CloudPayloadMapper.choreSupplyCreatePayload(uid, householdId, memberUids, supply),
      updatePayload = CloudPayloadMapper.choreSupplyMutableFields(supply, memberUids)
    )
  }

  suspend fun deleteChoreSupply(householdId: String, supplyId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(supplyId, supplyId)
    val docRef = householdSubcollection(householdId, SUB_CHORE_SUPPLIES).document(docId)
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

  suspend fun upsertWardrobeItem(
    householdId: String,
    item: WardrobeItem,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(item.id, "witem_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_WARDROBE_ITEMS).document(docId)
    val ownerUid = resolvePreservedOwnerUid(docRef, item.ownerUid, uid)
    upsertDoc(
      docRef = docRef,
      createPayload = CloudPayloadMapper.wardrobeItemCreatePayload(uid, householdId, memberUids, item),
      updatePayload = CloudPayloadMapper.wardrobeItemMutableFields(item, ownerUid, memberUids)
    )
  }

  suspend fun deleteWardrobeItem(householdId: String, itemId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(itemId, itemId)
    val docRef = householdSubcollection(householdId, SUB_WARDROBE_ITEMS).document(docId)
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

  suspend fun upsertOutfitPlan(
    householdId: String,
    outfit: OutfitPlan,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(outfit.id, "outfit_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_WARDROBE_OUTFITS).document(docId)
    val ownerUid = resolvePreservedOwnerUid(docRef, outfit.ownerUid, uid)
    upsertDoc(
      docRef = docRef,
      createPayload = CloudPayloadMapper.outfitPlanCreatePayload(uid, householdId, memberUids, outfit),
      updatePayload = CloudPayloadMapper.outfitPlanMutableFields(outfit, ownerUid, memberUids)
    )
  }

  suspend fun deleteOutfitPlan(householdId: String, outfitId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(outfitId, outfitId)
    val docRef = householdSubcollection(householdId, SUB_WARDROBE_OUTFITS).document(docId)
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

  suspend fun upsertWardrobeCapsule(
    householdId: String,
    capsule: WardrobeCapsule,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(capsule.id, "cap_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_WARDROBE_CAPSULES).document(docId)
    val ownerUid = resolvePreservedOwnerUid(docRef, capsule.ownerUid, uid)
    upsertDoc(
      docRef = docRef,
      createPayload = CloudPayloadMapper.wardrobeCapsuleCreatePayload(uid, householdId, memberUids, capsule),
      updatePayload = CloudPayloadMapper.wardrobeCapsuleMutableFields(capsule, ownerUid, memberUids)
    )
  }

  suspend fun deleteWardrobeCapsule(householdId: String, capsuleId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(capsuleId, capsuleId)
    val docRef = householdSubcollection(householdId, SUB_WARDROBE_CAPSULES).document(docId)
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

  suspend fun upsertBodyCareRoutine(
    householdId: String,
    routine: BodyCareRoutine,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(routine.id, "brout_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_BODY_ROUTINES).document(docId)
    val ownerUid = resolvePreservedOwnerUid(docRef, routine.ownerUid, uid)
    upsertDoc(
      docRef = docRef,
      createPayload = CloudPayloadMapper.bodyCareRoutineCreatePayload(uid, householdId, memberUids, routine),
      updatePayload = CloudPayloadMapper.bodyCareRoutineMutableFields(routine, ownerUid, memberUids)
    )
  }

  suspend fun deleteBodyCareRoutine(householdId: String, routineId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(routineId, routineId)
    val docRef = householdSubcollection(householdId, SUB_BODY_ROUTINES).document(docId)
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

  suspend fun upsertBodyCareProduct(
    householdId: String,
    product: BodyCareProduct,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(product.id, "bprod_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_BODY_PRODUCTS).document(docId)
    val ownerUid = resolvePreservedOwnerUid(docRef, product.ownerUid, uid)
    upsertDoc(
      docRef = docRef,
      createPayload = CloudPayloadMapper.bodyCareProductCreatePayload(uid, householdId, memberUids, product),
      updatePayload = CloudPayloadMapper.bodyCareProductMutableFields(product, ownerUid, memberUids)
    )
  }

  suspend fun deleteBodyCareProduct(householdId: String, productId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(productId, productId)
    val docRef = householdSubcollection(householdId, SUB_BODY_PRODUCTS).document(docId)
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

  suspend fun upsertBodyCareLog(
    householdId: String,
    log: BodyCareLog,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(log.id, "blog_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_BODY_LOGS).document(docId)
    val createPayload = CloudPayloadMapper.bodyCareLogCreatePayload(uid, householdId, memberUids, log)
    val visibleUids = if (log.isPrivate) listOf(log.ownerUid.ifBlank { uid }) else memberUids
    val updatePayload = mapOf(
      "memberUids" to memberUids,
      "visibleToUids" to visibleUids,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    upsertDoc(
      docRef = docRef,
      createPayload = createPayload,
      updatePayload = updatePayload
    )
  }

  suspend fun deleteBodyCareLog(householdId: String, logId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(logId, logId)
    val docRef = householdSubcollection(householdId, SUB_BODY_LOGS).document(docId)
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

  suspend fun upsertWishlistItem(
    householdId: String,
    item: WishlistItem,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(item.id, "wish_${System.currentTimeMillis()}")
    val docRef = householdSubcollection(householdId, SUB_WISHLISTS).document(docId)
    val ownerUid = resolvePreservedOwnerUid(docRef, item.ownerUid, uid)
    upsertDoc(
      docRef = docRef,
      createPayload = CloudPayloadMapper.wishlistItemCreatePayload(uid, householdId, memberUids, item),
      updatePayload = CloudPayloadMapper.wishlistItemMutableFields(item, ownerUid, memberUids)
    )
  }

  suspend fun deleteWishlistItem(householdId: String, itemId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(itemId, itemId)
    val docRef = householdSubcollection(householdId, SUB_WISHLISTS).document(docId)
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

  private fun maintenanceTaskMutableFields(
    task: MaintenanceTask,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "title" to task.title.trim().take(140).ifBlank { "Maintenance Task" },
    "systemCategory" to task.systemCategory.name,
    "scheduleType" to task.scheduleType.name,
    "dueDateString" to task.dueDateString.trim().take(20),
    "status" to task.status.name,
    "assignedMemberId" to task.assignedMemberId.trim().take(128),
    "assignedMemberName" to task.assignedMemberName.trim().take(80),
    "estimatedCostCents" to task.estimatedCostCents.coerceIn(0, 10_000_000).toLong(),
    "notes" to task.notes.trim().take(800),
    "checklistPinned" to task.checklistPinned,
    "completedAtMillis" to task.completedAtMillis.coerceAtLeast(0L),
    "createdByMemberId" to task.createdByMemberId.trim().take(128),
    "createdByName" to task.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  private fun normalizeMaintenanceVisitType(raw: String): String {
    val trimmed = raw.trim()
    return when {
      trimmed.equals("ROUTINE_CHECK", ignoreCase = true) ||
        trimmed.equals("Routine Check", ignoreCase = true) ||
        trimmed.contains("routine", ignoreCase = true) -> "Routine Check"
      else -> "Repair"
    }
  }

  private fun maintenanceServiceLogMutableFields(
    log: MaintenanceServiceLog,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "taskId" to log.taskId.trim().take(128),
    "systemCategory" to log.systemCategory.name,
    "title" to log.title.trim().take(140).ifBlank { "Service Record" },
    "serviceDateString" to log.serviceDateString.trim().take(20),
    "itemCount" to log.itemCount.coerceIn(1, 500).toLong(),
    "costCents" to log.costCents.coerceIn(0, 100_000_000).toLong(),
    "providerOrNotes" to log.providerOrNotes.trim().take(800),
    "healthStatus" to log.healthStatus.name,
    "performedByMemberName" to log.performedByMemberName.trim().take(80),
    "isExternalWorkerVisit" to log.isExternalWorkerVisit,
    "workerName" to log.workerName.trim().take(80),
    "companyName" to log.companyName.trim().take(100),
    "visitType" to normalizeMaintenanceVisitType(log.visitType),
    "problemReported" to log.problemReported.trim().take(400),
    "isProblemSolved" to log.isProblemSolved,
    "promisedCallbackDateString" to log.promisedCallbackDateString.trim().take(20),
    "createdByMemberId" to log.createdByMemberId.trim().take(128),
    "createdByName" to log.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  private fun householdNoteMutableFields(
    note: HouseholdNote,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "title" to note.title.trim().take(140).ifBlank { "Household Note" },
    "body" to note.body.trim().take(600),
    "dueLabel" to note.dueLabel.trim().take(60),
    "pinned" to note.pinned,
    "completed" to note.completed,
    "authorMemberName" to note.authorMemberName.trim().take(80),
    "timestampMillis" to note.timestampMillis.coerceAtLeast(0L),
    "createdByMemberId" to note.createdByMemberId.trim().take(128),
    "createdByName" to note.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  private fun calendarEventMutableFields(
    event: FamilyCalendarEvent,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "title" to event.title.trim().take(140).ifBlank { "Family Event" },
    "dateString" to event.dateString.trim().take(20),
    "startTime" to event.startTime.trim().take(12).ifBlank { "09:00" },
    "endTime" to event.endTime.trim().take(12).ifBlank { "10:00" },
    "allDay" to event.allDay,
    "eventCategory" to event.eventCategory.name,
    "memberIds" to event.memberIds.take(15).map { it.take(128) },
    "memberNames" to event.memberNames.take(15).map { it.take(80) },
    "locationOrNote" to event.locationOrNote.trim().take(400),
    "weatherTag" to event.weatherTag.trim().take(40),
    "colorKey" to event.colorKey.trim().take(30).ifBlank { "indigo" },
    "createdByMemberId" to event.createdByMemberId.trim().take(128),
    "createdByName" to event.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  private suspend fun deleteSubcollectionDoc(
    householdId: String,
    subcollection: String,
    rawId: String
  ): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docId = sanitizeDocId(rawId, rawId)
    val docRef = householdSubcollection(householdId, subcollection).document(docId)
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

  suspend fun upsertMaintenanceTask(
    householdId: String,
    task: MaintenanceTask,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(task.id, "maint_${task.hashCode()}")
    val docRef = householdSubcollection(householdId, SUB_MAINTENANCE_TASKS).document(docId)
    val mutable = maintenanceTaskMutableFields(task, memberUids)
    upsertDoc(
      docRef = docRef,
      createPayload = mutable + mapOf("userId" to uid, "householdId" to householdId, "createdAt" to FieldValue.serverTimestamp()),
      updatePayload = mutable
    )
  }

  suspend fun deleteMaintenanceTask(householdId: String, taskId: String): Result<Unit> =
    deleteSubcollectionDoc(householdId, SUB_MAINTENANCE_TASKS, taskId)

  suspend fun upsertMaintenanceServiceLog(
    householdId: String,
    log: MaintenanceServiceLog,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(log.id, "mlog_${log.hashCode()}")
    val docRef = householdSubcollection(householdId, SUB_MAINTENANCE_LOGS).document(docId)
    val mutable = maintenanceServiceLogMutableFields(log, memberUids)
    upsertDoc(
      docRef = docRef,
      createPayload = mutable + mapOf("userId" to uid, "householdId" to householdId, "createdAt" to FieldValue.serverTimestamp()),
      updatePayload = mutable
    )
  }

  suspend fun deleteMaintenanceServiceLog(householdId: String, logId: String): Result<Unit> =
    deleteSubcollectionDoc(householdId, SUB_MAINTENANCE_LOGS, logId)

  suspend fun upsertHouseholdNote(
    householdId: String,
    note: HouseholdNote,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(note.id, "hnote_${note.hashCode()}")
    val docRef = householdSubcollection(householdId, SUB_HOUSEHOLD_NOTES).document(docId)
    val mutable = householdNoteMutableFields(note, memberUids)
    upsertDoc(
      docRef = docRef,
      createPayload = mutable + mapOf("userId" to uid, "householdId" to householdId, "createdAt" to FieldValue.serverTimestamp()),
      updatePayload = mutable
    )
  }

  suspend fun deleteHouseholdNote(householdId: String, noteId: String): Result<Unit> =
    deleteSubcollectionDoc(householdId, SUB_HOUSEHOLD_NOTES, noteId)

  suspend fun upsertCalendarEvent(
    householdId: String,
    event: FamilyCalendarEvent,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(event.id, "cal_${event.hashCode()}")
    val docRef = householdSubcollection(householdId, SUB_CALENDAR_EVENTS).document(docId)
    val mutable = calendarEventMutableFields(event, memberUids)
    upsertDoc(
      docRef = docRef,
      createPayload = mutable + mapOf("userId" to uid, "householdId" to householdId, "createdAt" to FieldValue.serverTimestamp()),
      updatePayload = mutable
    )
  }

  suspend fun deleteCalendarEvent(householdId: String, eventId: String): Result<Unit> =
    deleteSubcollectionDoc(householdId, SUB_CALENDAR_EVENTS, eventId)

  suspend fun upsertRelationshipPerson(
    householdId: String,
    person: com.example.familyos.model.RelationshipPerson,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val ownerUid = person.createdByUid.ifBlank { uid }
    val docId = sanitizeDocId(person.id, "rper_${person.hashCode()}")
    val docRef = householdSubcollection(householdId, SUB_RELATIONSHIP_PEOPLE).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = RelationshipCloudPayloadMapper.personCreatePayload(uid, householdId, memberUids, person),
      updatePayload = RelationshipCloudPayloadMapper.personMutableFields(person, ownerUid, memberUids)
    )
  }

  suspend fun deleteRelationshipPerson(householdId: String, personId: String): Result<Unit> =
    deleteSubcollectionDoc(householdId, SUB_RELATIONSHIP_PEOPLE, personId)

  suspend fun upsertRelationshipLink(
    householdId: String,
    link: com.example.familyos.model.RelationshipLink,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(link.id, "rlink_${link.hashCode()}")
    val docRef = householdSubcollection(householdId, SUB_RELATIONSHIP_LINKS).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = RelationshipCloudPayloadMapper.linkCreatePayload(uid, householdId, memberUids, link),
      updatePayload = RelationshipCloudPayloadMapper.linkMutableFields(link, memberUids)
    )
  }

  suspend fun deleteRelationshipLink(householdId: String, linkId: String): Result<Unit> =
    deleteSubcollectionDoc(householdId, SUB_RELATIONSHIP_LINKS, linkId)

  suspend fun upsertRelationshipInteraction(
    householdId: String,
    log: com.example.familyos.model.RelationshipInteractionLog,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val ownerUid = log.createdByUid.ifBlank { uid }
    val docId = sanitizeDocId(log.id, "rint_${log.hashCode()}")
    val docRef = householdSubcollection(householdId, SUB_RELATIONSHIP_INTERACTIONS).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = RelationshipCloudPayloadMapper.interactionCreatePayload(uid, householdId, memberUids, log),
      updatePayload = RelationshipCloudPayloadMapper.interactionMutableFields(log, ownerUid, memberUids)
    )
  }

  suspend fun deleteRelationshipInteraction(householdId: String, logId: String): Result<Unit> =
    deleteSubcollectionDoc(householdId, SUB_RELATIONSHIP_INTERACTIONS, logId)

  suspend fun upsertRelationshipMilestone(
    householdId: String,
    milestone: com.example.familyos.model.RelationshipMilestone,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val ownerUid = milestone.createdByUid.ifBlank { uid }
    val docId = sanitizeDocId(milestone.id, "rmile_${milestone.hashCode()}")
    val docRef = householdSubcollection(householdId, SUB_RELATIONSHIP_MILESTONES).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = RelationshipCloudPayloadMapper.milestoneCreatePayload(uid, householdId, memberUids, milestone),
      updatePayload = RelationshipCloudPayloadMapper.milestoneMutableFields(milestone, ownerUid, memberUids)
    )
  }

  suspend fun deleteRelationshipMilestone(householdId: String, milestoneId: String): Result<Unit> =
    deleteSubcollectionDoc(householdId, SUB_RELATIONSHIP_MILESTONES, milestoneId)

  suspend fun upsertExternalContact(
    householdId: String,
    contact: com.example.familyos.model.ExternalContact,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val ownerUid = contact.createdByUid.ifBlank { uid }
    val docId = sanitizeDocId(contact.id, "rext_${contact.hashCode()}")
    val docRef = householdSubcollection(householdId, SUB_EXTERNAL_CONTACTS).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = RelationshipCloudPayloadMapper.externalContactCreatePayload(uid, householdId, memberUids, contact),
      updatePayload = RelationshipCloudPayloadMapper.externalContactMutableFields(contact, ownerUid, memberUids)
    )
  }

  suspend fun deleteExternalContact(householdId: String, contactId: String): Result<Unit> =
    deleteSubcollectionDoc(householdId, SUB_EXTERNAL_CONTACTS, contactId)

  suspend fun upsertRelationshipPeopleAndContacts(
    householdId: String,
    people: List<com.example.familyos.model.RelationshipPerson>,
    contacts: List<com.example.familyos.model.ExternalContact>,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    people.forEach { person ->
      upsertRelationshipPerson(householdId, person, coMemberUids).getOrThrow()
    }
    contacts.forEach { contact ->
      upsertExternalContact(householdId, contact, coMemberUids).getOrThrow()
    }
  }

  suspend fun upsertLibraryBook(
    householdId: String,
    book: com.example.familyos.model.LibraryBook,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val ownerUid = book.createdByUid.ifBlank { uid }
    val docId = sanitizeDocId(book.id, "book_${book.hashCode()}")
    val docRef = householdSubcollection(householdId, SUB_LIBRARY_BOOKS).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = LibraryGrowthCloudPayloadMapper.bookCreatePayload(uid, householdId, memberUids, book),
      updatePayload = LibraryGrowthCloudPayloadMapper.bookMutableFields(book, ownerUid, memberUids)
    )
  }

  suspend fun deleteLibraryBook(householdId: String, bookId: String): Result<Unit> =
    deleteSubcollectionDoc(householdId, SUB_LIBRARY_BOOKS, bookId)

  suspend fun upsertStudyArea(
    householdId: String,
    area: com.example.familyos.model.StudyArea,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val docId = sanitizeDocId(area.id, "sarea_${area.hashCode()}")
    val docRef = householdSubcollection(householdId, SUB_STUDY_AREAS).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = LibraryGrowthCloudPayloadMapper.studyAreaCreatePayload(uid, householdId, memberUids, area),
      updatePayload = LibraryGrowthCloudPayloadMapper.studyAreaMutableFields(area, memberUids)
    )
  }

  suspend fun deleteStudyArea(householdId: String, areaId: String): Result<Unit> =
    deleteSubcollectionDoc(householdId, SUB_STUDY_AREAS, areaId)

  suspend fun upsertGrowthGoal(
    householdId: String,
    goal: com.example.familyos.model.PersonalGrowthGoal,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val ownerUid = goal.createdByUid.ifBlank { uid }
    val docId = sanitizeDocId(goal.id, "ggoal_${goal.hashCode()}")
    val docRef = householdSubcollection(householdId, SUB_GROWTH_GOALS).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = LibraryGrowthCloudPayloadMapper.growthGoalCreatePayload(uid, householdId, memberUids, goal),
      updatePayload = LibraryGrowthCloudPayloadMapper.growthGoalMutableFields(goal, ownerUid, memberUids)
    )
  }

  suspend fun deleteGrowthGoal(householdId: String, goalId: String): Result<Unit> =
    deleteSubcollectionDoc(householdId, SUB_GROWTH_GOALS, goalId)

  suspend fun upsertStudySession(
    householdId: String,
    session: com.example.familyos.model.StudySessionLog,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val ownerUid = session.createdByUid.ifBlank { uid }
    val docId = sanitizeDocId(session.id, "ssess_${session.hashCode()}")
    val docRef = householdSubcollection(householdId, SUB_STUDY_SESSIONS).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = LibraryGrowthCloudPayloadMapper.studySessionCreatePayload(uid, householdId, memberUids, session),
      updatePayload = LibraryGrowthCloudPayloadMapper.studySessionMutableFields(session, ownerUid, memberUids)
    )
  }

  suspend fun deleteStudySession(householdId: String, sessionId: String): Result<Unit> =
    deleteSubcollectionDoc(householdId, SUB_STUDY_SESSIONS, sessionId)

  suspend fun upsertStudyNote(
    householdId: String,
    note: com.example.familyos.model.StudyReflectionNote,
    coMemberUids: List<String>
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val ownerUid = note.createdByUid.ifBlank { uid }
    val docId = sanitizeDocId(note.id, "snote_${note.hashCode()}")
    val docRef = householdSubcollection(householdId, SUB_STUDY_NOTES).document(docId)
    upsertDoc(
      docRef = docRef,
      createPayload = LibraryGrowthCloudPayloadMapper.studyNoteCreatePayload(uid, householdId, memberUids, note),
      updatePayload = LibraryGrowthCloudPayloadMapper.studyNoteMutableFields(note, ownerUid, memberUids)
    )
  }

  suspend fun deleteStudyNote(householdId: String, noteId: String): Result<Unit> =
    deleteSubcollectionDoc(householdId, SUB_STUDY_NOTES, noteId)

  // =========================================================================
  // 3B. SCOPED SHARED-TASK CHECK-OFF PARTIAL UPDATES
  // =========================================================================

  private suspend fun updatePartialDoc(
    householdId: String,
    subcollection: String,
    rawId: String,
    fields: Map<String, Any>
  ) {
    requireUserId()
    val docId = sanitizeDocId(rawId, rawId)
    val docRef = householdSubcollection(householdId, subcollection).document(docId)
    try {
      docRef.update(fields).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      throw e
    }
  }

  suspend fun updateMealPrepStatusPartial(
    householdId: String,
    mealId: String,
    prepStatus: PrepStatus,
    cookedByMemberName: String
  ): Result<Unit> = suspendRunCatching {
    updatePartialDoc(
      householdId,
      SUB_MEALS,
      mealId,
      CloudPayloadMapper.mealCheckOffFields(prepStatus, cookedByMemberName)
    )
  }

  suspend fun updateInventoryQuantityPartial(
    householdId: String,
    itemId: String,
    quantity: Double,
    updatedByMemberName: String
  ): Result<Unit> = suspendRunCatching {
    updatePartialDoc(
      householdId,
      SUB_INVENTORY,
      itemId,
      CloudPayloadMapper.inventoryCheckOffFields(quantity, updatedByMemberName)
    )
  }

  suspend fun updateChoreCheckOffPartial(
    householdId: String,
    chore: HouseholdChore
  ): Result<Unit> = suspendRunCatching {
    updatePartialDoc(
      householdId,
      SUB_CHORES,
      chore.id,
      CloudPayloadMapper.choreCheckOffFields(chore)
    )
  }

  suspend fun updateChoreApprovalPartial(
    householdId: String,
    choreId: String,
    status: ChoreStatus,
    approvalNote: String
  ): Result<Unit> = suspendRunCatching {
    updatePartialDoc(
      householdId,
      SUB_CHORES,
      choreId,
      CloudPayloadMapper.choreApprovalFields(status, approvalNote)
    )
  }

  suspend fun updateChoreSupplyStockPartial(
    householdId: String,
    supplyId: String,
    stockLevel: StockLevel,
    quantity: Double,
    updatedByMemberName: String
  ): Result<Unit> = suspendRunCatching {
    updatePartialDoc(
      householdId,
      SUB_CHORE_SUPPLIES,
      supplyId,
      CloudPayloadMapper.choreSupplyCheckOffFields(stockLevel, quantity, updatedByMemberName)
    )
  }

  suspend fun updateWardrobeWearPartial(
    householdId: String,
    itemId: String,
    wearCountSinceWash: Int,
    totalWearCount: Int,
    status: GarmentStatus
  ): Result<Unit> = suspendRunCatching {
    updatePartialDoc(
      householdId,
      SUB_WARDROBE_ITEMS,
      itemId,
      CloudPayloadMapper.wardrobeItemCheckOffFields(wearCountSinceWash, totalWearCount, status)
    )
  }

  suspend fun updateOutfitWornPartial(
    householdId: String,
    outfitId: String,
    wornCompleted: Boolean
  ): Result<Unit> = suspendRunCatching {
    updatePartialDoc(
      householdId,
      SUB_WARDROBE_OUTFITS,
      outfitId,
      CloudPayloadMapper.outfitPlanCheckOffFields(wornCompleted)
    )
  }

  suspend fun updateCapsuleChecklistPartial(
    householdId: String,
    capsuleId: String,
    packedItemIds: List<String>,
    completedChecklist: List<String>
  ): Result<Unit> = suspendRunCatching {
    updatePartialDoc(
      householdId,
      SUB_WARDROBE_CAPSULES,
      capsuleId,
      CloudPayloadMapper.wardrobeCapsuleCheckOffFields(packedItemIds, completedChecklist)
    )
  }

  suspend fun updateBodyCareRoutineProgressPartial(
    householdId: String,
    routine: BodyCareRoutine
  ): Result<Unit> = suspendRunCatching {
    updatePartialDoc(
      householdId,
      SUB_BODY_ROUTINES,
      routine.id,
      CloudPayloadMapper.bodyCareRoutineCheckOffFields(routine)
    )
  }

  suspend fun updateBodyCareProductStockPartial(
    householdId: String,
    productId: String,
    stockLevel: StockLevel
  ): Result<Unit> = suspendRunCatching {
    updatePartialDoc(
      householdId,
      SUB_BODY_PRODUCTS,
      productId,
      CloudPayloadMapper.bodyCareProductCheckOffFields(stockLevel)
    )
  }

  suspend fun updateWishlistPurchasedPartial(
    householdId: String,
    itemId: String,
    purchased: Boolean,
    purchasedAtMillis: Long
  ): Result<Unit> = suspendRunCatching {
    updatePartialDoc(
      householdId,
      SUB_WISHLISTS,
      itemId,
      CloudPayloadMapper.wishlistPurchasedCheckOffFields(purchased, purchasedAtMillis)
    )
  }

  // =========================================================================
  // 4. FULL WORKSPACE SYNC / REPLACE / MEMBER PROPAGATION / PURGE
  // =========================================================================

  /**
   * Pushes all local workspace entities into Firestore subcollections in chunked batches (<= 400 ops).
   * When [deleteMissingRemote] is true (used for backup restore or creator reset), remote documents
   * not present in the pushed snapshot are deleted across all connected devices as well.
   */
  suspend fun syncFullWorkspaceToCloud(
    householdId: String,
    coMemberUids: List<String>,
    recipes: List<Recipe>,
    meals: List<PlannedMeal>,
    inventory: List<InventoryItem>,
    movements: List<InventoryMovement>,
    wasteRecords: List<FoodWasteRecord>,
    profiles: List<FamilyMember>,
    appSettings: AppSettings,
    foodBudget: FoodBudget,
    reminderSettings: ReminderSettings,
    deleteMissingRemote: Boolean = false,
    chores: List<HouseholdChore> = emptyList(),
    choreRewards: List<ChoreReward> = emptyList(),
    choreLogs: List<ChoreActivityLog> = emptyList(),
    choreSupplies: List<ChoreSupplyItem> = emptyList(),
    wardrobeItems: List<WardrobeItem> = emptyList(),
    outfitPlans: List<OutfitPlan> = emptyList(),
    wardrobeCapsules: List<WardrobeCapsule> = emptyList(),
    bodyCareRoutines: List<BodyCareRoutine> = emptyList(),
    bodyCareProducts: List<BodyCareProduct> = emptyList(),
    bodyCareLogs: List<BodyCareLog> = emptyList(),
    wishlistItems: List<WishlistItem> = emptyList(),
    maintenanceTasks: List<MaintenanceTask> = emptyList(),
    maintenanceServiceLogs: List<MaintenanceServiceLog> = emptyList(),
    householdNotes: List<HouseholdNote> = emptyList(),
    calendarEvents: List<FamilyCalendarEvent> = emptyList(),
    relationshipPeople: List<com.example.familyos.model.RelationshipPerson> = emptyList(),
    relationshipLinks: List<com.example.familyos.model.RelationshipLink> = emptyList(),
    relationshipInteractions: List<com.example.familyos.model.RelationshipInteractionLog> = emptyList(),
    relationshipMilestones: List<com.example.familyos.model.RelationshipMilestone> = emptyList(),
    externalContacts: List<com.example.familyos.model.ExternalContact> = emptyList(),
    libraryBooks: List<com.example.familyos.model.LibraryBook> = emptyList(),
    studyAreas: List<com.example.familyos.model.StudyArea> = emptyList(),
    growthGoals: List<com.example.familyos.model.PersonalGrowthGoal> = emptyList(),
    studySessions: List<com.example.familyos.model.StudySessionLog> = emptyList(),
    studyNotes: List<com.example.familyos.model.StudyReflectionNote> = emptyList(),
    checklists: List<com.example.familyos.model.HouseholdChecklist> = emptyList(),
    checklistRuns: List<com.example.familyos.model.ChecklistRunLog> = emptyList(),
    householdGoals: List<com.example.familyos.model.HouseholdGoal> = emptyList(),
    goalProjects: List<com.example.familyos.model.GoalProject> = emptyList(),
    projectTasks: List<com.example.familyos.model.ProjectTask> = emptyList(),
    routines: List<com.example.familyos.model.HouseholdRoutine> = emptyList(),
    routineRuns: List<com.example.familyos.model.RoutineRunLog> = emptyList()
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, coMemberUids)
    val ops = mutableListOf<(WriteBatch) -> Unit>()

    try {
      // Recipes
      val existingRecipeIds = fetchExistingDocIds(householdId, SUB_RECIPES, uid)
      val targetRecipeIds = HashSet<String>()
      for (recipe in recipes) {
        val docId = sanitizeDocId(recipe.id, "rec_${recipe.hashCode()}")
        targetRecipeIds.add(docId)
        val ref = householdSubcollection(householdId, SUB_RECIPES).document(docId)
        knownDocPaths.add(ref.path)
        if (docId in existingRecipeIds) {
          val payload = CloudPayloadMapper.recipeMutableFields(recipe, memberUids)
          ops.add { batch -> batch.update(ref, payload) }
        } else {
          val payload = CloudPayloadMapper.recipeCreatePayload(uid, householdId, memberUids, recipe)
          ops.add { batch -> batch.set(ref, payload) }
        }
      }
      if (deleteMissingRemote) {
        for (staleId in existingRecipeIds - targetRecipeIds) {
          val ref = householdSubcollection(householdId, SUB_RECIPES).document(staleId)
          knownDocPaths.remove(ref.path)
          ops.add { batch -> batch.delete(ref) }
        }
      }

      // Planned Meals
      val existingMealIds = fetchExistingDocIds(householdId, SUB_MEALS, uid)
      val targetMealIds = HashSet<String>()
      for (meal in meals) {
        val docId = sanitizeDocId(meal.id, "meal_${meal.hashCode()}")
        targetMealIds.add(docId)
        val ref = householdSubcollection(householdId, SUB_MEALS).document(docId)
        knownDocPaths.add(ref.path)
        if (docId in existingMealIds) {
          val payload = CloudPayloadMapper.mealMutableFields(meal, memberUids)
          ops.add { batch -> batch.update(ref, payload) }
        } else {
          val payload = CloudPayloadMapper.mealCreatePayload(uid, householdId, memberUids, meal)
          ops.add { batch -> batch.set(ref, payload) }
        }
      }
      if (deleteMissingRemote) {
        for (staleId in existingMealIds - targetMealIds) {
          val ref = householdSubcollection(householdId, SUB_MEALS).document(staleId)
          knownDocPaths.remove(ref.path)
          ops.add { batch -> batch.delete(ref) }
        }
      }

      // Inventory
      val existingInvIds = fetchExistingDocIds(householdId, SUB_INVENTORY, uid)
      val targetInvIds = HashSet<String>()
      for (item in inventory) {
        val docId = sanitizeDocId(item.id, "inv_${item.hashCode()}")
        targetInvIds.add(docId)
        val ref = householdSubcollection(householdId, SUB_INVENTORY).document(docId)
        knownDocPaths.add(ref.path)
        if (docId in existingInvIds) {
          val payload = CloudPayloadMapper.inventoryMutableFields(item, memberUids)
          ops.add { batch -> batch.update(ref, payload) }
        } else {
          val payload = CloudPayloadMapper.inventoryCreatePayload(uid, householdId, memberUids, item)
          ops.add { batch -> batch.set(ref, payload) }
        }
      }
      if (deleteMissingRemote) {
        for (staleId in existingInvIds - targetInvIds) {
          val ref = householdSubcollection(householdId, SUB_INVENTORY).document(staleId)
          knownDocPaths.remove(ref.path)
          ops.add { batch -> batch.delete(ref) }
        }
      }

      // Movements (append-only, cap to most recent 150)
      val existingMovIds = fetchExistingDocIds(householdId, SUB_MOVEMENTS, uid)
      val recentMovements = movements.sortedByDescending { it.timestampMillis }.take(150)
      val targetMovIds = HashSet<String>()
      for (mov in recentMovements) {
        val docId = sanitizeDocId(mov.id, "mov_${mov.hashCode()}")
        targetMovIds.add(docId)
        if (docId !in existingMovIds) {
          val ref = householdSubcollection(householdId, SUB_MOVEMENTS).document(docId)
          knownDocPaths.add(ref.path)
          val payload = CloudPayloadMapper.movementCreatePayload(uid, householdId, memberUids, mov)
          ops.add { batch -> batch.set(ref, payload) }
        }
      }
      if (deleteMissingRemote) {
        for (staleId in existingMovIds - targetMovIds) {
          val ref = householdSubcollection(householdId, SUB_MOVEMENTS).document(staleId)
          knownDocPaths.remove(ref.path)
          ops.add { batch -> batch.delete(ref) }
        }
      }

      // Food Waste
      val existingWasteIds = fetchExistingDocIds(householdId, SUB_WASTE, uid)
      val targetWasteIds = HashSet<String>()
      for (waste in wasteRecords) {
        val docId = sanitizeDocId(waste.id, "waste_${waste.hashCode()}")
        targetWasteIds.add(docId)
        val ref = householdSubcollection(householdId, SUB_WASTE).document(docId)
        knownDocPaths.add(ref.path)
        if (docId in existingWasteIds) {
          val payload = CloudPayloadMapper.wasteMutableFields(waste, memberUids)
          ops.add { batch -> batch.update(ref, payload) }
        } else {
          val payload = CloudPayloadMapper.wasteCreatePayload(uid, householdId, memberUids, waste)
          ops.add { batch -> batch.set(ref, payload) }
        }
      }
      if (deleteMissingRemote) {
        for (staleId in existingWasteIds - targetWasteIds) {
          val ref = householdSubcollection(householdId, SUB_WASTE).document(staleId)
          knownDocPaths.remove(ref.path)
          ops.add { batch -> batch.delete(ref) }
        }
      }

      // Member Profiles
      val existingProfileIds = fetchExistingDocIds(householdId, SUB_PROFILES, uid)
      val targetProfileIds = HashSet<String>()
      for (member in profiles) {
        val docId = sanitizeDocId(member.id, "profile_${member.hashCode()}")
        targetProfileIds.add(docId)
        val ref = householdSubcollection(householdId, SUB_PROFILES).document(docId)
        knownDocPaths.add(ref.path)
        if (docId in existingProfileIds) {
          val payload = CloudPayloadMapper.profileMutableFields(member, memberUids)
          ops.add { batch -> batch.update(ref, payload) }
        } else {
          val payload = CloudPayloadMapper.profileCreatePayload(uid, householdId, memberUids, member)
          ops.add { batch -> batch.set(ref, payload) }
        }
      }
      if (deleteMissingRemote) {
        for (staleId in existingProfileIds - targetProfileIds) {
          val ref = householdSubcollection(householdId, SUB_PROFILES).document(staleId)
          knownDocPaths.remove(ref.path)
          ops.add { batch -> batch.delete(ref) }
        }
      }

      // Household Chores
      if (chores.isNotEmpty() || deleteMissingRemote) {
        val existingChoreIds = fetchExistingDocIds(householdId, SUB_CHORES, uid)
        val targetChoreIds = HashSet<String>()
        for (chore in chores) {
          val docId = sanitizeDocId(chore.id, "chore_${chore.hashCode()}")
          targetChoreIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_CHORES).document(docId)
          knownDocPaths.add(ref.path)
          if (docId in existingChoreIds) {
            val payload = CloudPayloadMapper.choreMutableFields(chore, memberUids)
            ops.add { batch -> batch.update(ref, payload) }
          } else {
            val payload = CloudPayloadMapper.choreCreatePayload(uid, householdId, memberUids, chore)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingChoreIds - targetChoreIds) {
            val ref = householdSubcollection(householdId, SUB_CHORES).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Chore Rewards
      if (choreRewards.isNotEmpty() || deleteMissingRemote) {
        val existingRewardIds = fetchExistingDocIds(householdId, SUB_CHORE_REWARDS, uid)
        val targetRewardIds = HashSet<String>()
        for (reward in choreRewards) {
          val docId = sanitizeDocId(reward.id, "reward_${reward.hashCode()}")
          targetRewardIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_CHORE_REWARDS).document(docId)
          knownDocPaths.add(ref.path)
          if (docId in existingRewardIds) {
            val payload = CloudPayloadMapper.choreRewardMutableFields(reward, memberUids)
            ops.add { batch -> batch.update(ref, payload) }
          } else {
            val payload = CloudPayloadMapper.choreRewardCreatePayload(uid, householdId, memberUids, reward)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingRewardIds - targetRewardIds) {
            val ref = householdSubcollection(householdId, SUB_CHORE_REWARDS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Chore Activity Logs (append-only, cap 150 most recent)
      if (choreLogs.isNotEmpty() || deleteMissingRemote) {
        val existingLogIds = fetchExistingDocIds(householdId, SUB_CHORE_LOGS, uid)
        val recentLogs = choreLogs.sortedByDescending { it.timestampMillis }.take(150)
        val targetLogIds = HashSet<String>()
        for (log in recentLogs) {
          val docId = sanitizeDocId(log.id, "clog_${log.hashCode()}")
          targetLogIds.add(docId)
          if (docId !in existingLogIds) {
            val ref = householdSubcollection(householdId, SUB_CHORE_LOGS).document(docId)
            knownDocPaths.add(ref.path)
            val payload = CloudPayloadMapper.choreLogCreatePayload(uid, householdId, memberUids, log)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingLogIds - targetLogIds) {
            val ref = householdSubcollection(householdId, SUB_CHORE_LOGS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Chore Supplies
      if (choreSupplies.isNotEmpty() || deleteMissingRemote) {
        val existingSupplyIds = fetchExistingDocIds(householdId, SUB_CHORE_SUPPLIES, uid)
        val targetSupplyIds = HashSet<String>()
        for (supply in choreSupplies) {
          val docId = sanitizeDocId(supply.id, "csup_${supply.hashCode()}")
          targetSupplyIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_CHORE_SUPPLIES).document(docId)
          knownDocPaths.add(ref.path)
          if (docId in existingSupplyIds) {
            val payload = CloudPayloadMapper.choreSupplyMutableFields(supply, memberUids)
            ops.add { batch -> batch.update(ref, payload) }
          } else {
            val payload = CloudPayloadMapper.choreSupplyCreatePayload(uid, householdId, memberUids, supply)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingSupplyIds - targetSupplyIds) {
            val ref = householdSubcollection(householdId, SUB_CHORE_SUPPLIES).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Wardrobe Items
      if (wardrobeItems.isNotEmpty() || deleteMissingRemote) {
        val existingOwners = fetchExistingDocOwnerMap(householdId, SUB_WARDROBE_ITEMS, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (item in wardrobeItems) {
          val docId = sanitizeDocId(item.id, "witem_${item.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_WARDROBE_ITEMS).document(docId)
          knownDocPaths.add(ref.path)
          val existingOwner = existingOwners[docId]
          if (existingOwner != null) {
            val owner = existingOwner.ifBlank { item.ownerUid }.ifBlank { uid }
            val payload = CloudPayloadMapper.wardrobeItemMutableFields(item, owner, memberUids)
            ops.add { batch -> batch.update(ref, payload) }
          } else {
            val payload = CloudPayloadMapper.wardrobeItemCreatePayload(uid, householdId, memberUids, item)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingOwners.keys - targetIds) {
            val ref = householdSubcollection(householdId, SUB_WARDROBE_ITEMS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Outfit Plans
      if (outfitPlans.isNotEmpty() || deleteMissingRemote) {
        val existingOwners = fetchExistingDocOwnerMap(householdId, SUB_WARDROBE_OUTFITS, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (outfit in outfitPlans) {
          val docId = sanitizeDocId(outfit.id, "outfit_${outfit.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_WARDROBE_OUTFITS).document(docId)
          knownDocPaths.add(ref.path)
          val existingOwner = existingOwners[docId]
          if (existingOwner != null) {
            val owner = existingOwner.ifBlank { outfit.ownerUid }.ifBlank { uid }
            val payload = CloudPayloadMapper.outfitPlanMutableFields(outfit, owner, memberUids)
            ops.add { batch -> batch.update(ref, payload) }
          } else {
            val payload = CloudPayloadMapper.outfitPlanCreatePayload(uid, householdId, memberUids, outfit)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingOwners.keys - targetIds) {
            val ref = householdSubcollection(householdId, SUB_WARDROBE_OUTFITS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Wardrobe Capsules
      if (wardrobeCapsules.isNotEmpty() || deleteMissingRemote) {
        val existingOwners = fetchExistingDocOwnerMap(householdId, SUB_WARDROBE_CAPSULES, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (capsule in wardrobeCapsules) {
          val docId = sanitizeDocId(capsule.id, "cap_${capsule.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_WARDROBE_CAPSULES).document(docId)
          knownDocPaths.add(ref.path)
          val existingOwner = existingOwners[docId]
          if (existingOwner != null) {
            val owner = existingOwner.ifBlank { capsule.ownerUid }.ifBlank { uid }
            val payload = CloudPayloadMapper.wardrobeCapsuleMutableFields(capsule, owner, memberUids)
            ops.add { batch -> batch.update(ref, payload) }
          } else {
            val payload = CloudPayloadMapper.wardrobeCapsuleCreatePayload(uid, householdId, memberUids, capsule)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingOwners.keys - targetIds) {
            val ref = householdSubcollection(householdId, SUB_WARDROBE_CAPSULES).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Body Care Routines
      if (bodyCareRoutines.isNotEmpty() || deleteMissingRemote) {
        val existingOwners = fetchExistingDocOwnerMap(householdId, SUB_BODY_ROUTINES, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (routine in bodyCareRoutines) {
          val docId = sanitizeDocId(routine.id, "brout_${routine.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_BODY_ROUTINES).document(docId)
          knownDocPaths.add(ref.path)
          val existingOwner = existingOwners[docId]
          if (existingOwner != null) {
            val owner = existingOwner.ifBlank { routine.ownerUid }.ifBlank { uid }
            val payload = CloudPayloadMapper.bodyCareRoutineMutableFields(routine, owner, memberUids)
            ops.add { batch -> batch.update(ref, payload) }
          } else {
            val payload = CloudPayloadMapper.bodyCareRoutineCreatePayload(uid, householdId, memberUids, routine)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingOwners.keys - targetIds) {
            val ref = householdSubcollection(householdId, SUB_BODY_ROUTINES).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Body Care Products
      if (bodyCareProducts.isNotEmpty() || deleteMissingRemote) {
        val existingOwners = fetchExistingDocOwnerMap(householdId, SUB_BODY_PRODUCTS, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (product in bodyCareProducts) {
          val docId = sanitizeDocId(product.id, "bprod_${product.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_BODY_PRODUCTS).document(docId)
          knownDocPaths.add(ref.path)
          val existingOwner = existingOwners[docId]
          if (existingOwner != null) {
            val owner = existingOwner.ifBlank { product.ownerUid }.ifBlank { uid }
            val payload = CloudPayloadMapper.bodyCareProductMutableFields(product, owner, memberUids)
            ops.add { batch -> batch.update(ref, payload) }
          } else {
            val payload = CloudPayloadMapper.bodyCareProductCreatePayload(uid, householdId, memberUids, product)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingOwners.keys - targetIds) {
            val ref = householdSubcollection(householdId, SUB_BODY_PRODUCTS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Body Care Logs (append-only, cap 150 most recent)
      if (bodyCareLogs.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_BODY_LOGS, uid, "visibleToUids")
        val recentLogs = bodyCareLogs.sortedByDescending { it.timestampMillis }.take(150)
        val targetIds = HashSet<String>()
        for (log in recentLogs) {
          val docId = sanitizeDocId(log.id, "blog_${log.hashCode()}")
          targetIds.add(docId)
          if (docId !in existingIds) {
            val ref = householdSubcollection(householdId, SUB_BODY_LOGS).document(docId)
            knownDocPaths.add(ref.path)
            val payload = CloudPayloadMapper.bodyCareLogCreatePayload(uid, householdId, memberUids, log)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_BODY_LOGS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Space Wishlist Items (privacy-scoped via visibleToUids)
      if (wishlistItems.isNotEmpty() || deleteMissingRemote) {
        val existingOwners = fetchExistingDocOwnerMap(householdId, SUB_WISHLISTS, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (item in wishlistItems) {
          val docId = sanitizeDocId(item.id, "wish_${item.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_WISHLISTS).document(docId)
          knownDocPaths.add(ref.path)
          val existingOwner = existingOwners[docId]
          if (existingOwner != null) {
            val owner = existingOwner.ifBlank { item.ownerUid }.ifBlank { uid }
            val payload = CloudPayloadMapper.wishlistItemMutableFields(item, owner, memberUids)
            ops.add { batch -> batch.update(ref, payload) }
          } else {
            val payload = CloudPayloadMapper.wishlistItemCreatePayload(uid, householdId, memberUids, item)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingOwners.keys - targetIds) {
            val ref = householdSubcollection(householdId, SUB_WISHLISTS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Maintenance Tasks
      if (maintenanceTasks.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_MAINTENANCE_TASKS, uid)
        val targetIds = HashSet<String>()
        for (task in maintenanceTasks) {
          val docId = sanitizeDocId(task.id, "maint_${task.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_MAINTENANCE_TASKS).document(docId)
          knownDocPaths.add(ref.path)
          val mutable = maintenanceTaskMutableFields(task, memberUids)
          if (docId in existingIds) {
            ops.add { batch -> batch.update(ref, mutable) }
          } else {
            val create = mutable + mapOf("userId" to uid, "householdId" to householdId, "createdAt" to FieldValue.serverTimestamp())
            ops.add { batch -> batch.set(ref, create) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_MAINTENANCE_TASKS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Maintenance Service Logs & External Worker Visits
      if (maintenanceServiceLogs.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_MAINTENANCE_LOGS, uid)
        val targetIds = HashSet<String>()
        for (log in maintenanceServiceLogs) {
          val docId = sanitizeDocId(log.id, "mlog_${log.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_MAINTENANCE_LOGS).document(docId)
          knownDocPaths.add(ref.path)
          val mutable = maintenanceServiceLogMutableFields(log, memberUids)
          if (docId in existingIds) {
            ops.add { batch -> batch.update(ref, mutable) }
          } else {
            val create = mutable + mapOf("userId" to uid, "householdId" to householdId, "createdAt" to FieldValue.serverTimestamp())
            ops.add { batch -> batch.set(ref, create) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_MAINTENANCE_LOGS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Household Notes
      if (householdNotes.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_HOUSEHOLD_NOTES, uid)
        val targetIds = HashSet<String>()
        for (note in householdNotes) {
          val docId = sanitizeDocId(note.id, "hnote_${note.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_HOUSEHOLD_NOTES).document(docId)
          knownDocPaths.add(ref.path)
          val mutable = householdNoteMutableFields(note, memberUids)
          if (docId in existingIds) {
            ops.add { batch -> batch.update(ref, mutable) }
          } else {
            val create = mutable + mapOf("userId" to uid, "householdId" to householdId, "createdAt" to FieldValue.serverTimestamp())
            ops.add { batch -> batch.set(ref, create) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_HOUSEHOLD_NOTES).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Family Calendar Events
      if (calendarEvents.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_CALENDAR_EVENTS, uid)
        val targetIds = HashSet<String>()
        for (event in calendarEvents) {
          val docId = sanitizeDocId(event.id, "cal_${event.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_CALENDAR_EVENTS).document(docId)
          knownDocPaths.add(ref.path)
          val mutable = calendarEventMutableFields(event, memberUids)
          if (docId in existingIds) {
            ops.add { batch -> batch.update(ref, mutable) }
          } else {
            val create = mutable + mapOf("userId" to uid, "householdId" to householdId, "createdAt" to FieldValue.serverTimestamp())
            ops.add { batch -> batch.set(ref, create) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_CALENDAR_EVENTS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Relationship People
      if (relationshipPeople.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_RELATIONSHIP_PEOPLE, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (person in relationshipPeople.filter { !it.isDeleted }) {
          val docId = sanitizeDocId(person.id, "rper_${person.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_RELATIONSHIP_PEOPLE).document(docId)
          knownDocPaths.add(ref.path)
          val ownerUid = person.createdByUid.ifBlank { uid }
          if (docId in existingIds) {
            val mutable = RelationshipCloudPayloadMapper.personMutableFields(person, ownerUid, memberUids)
            ops.add { batch -> batch.update(ref, mutable) }
          } else {
            val create = RelationshipCloudPayloadMapper.personCreatePayload(uid, householdId, memberUids, person)
            ops.add { batch -> batch.set(ref, create) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_RELATIONSHIP_PEOPLE).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Relationship Links
      if (relationshipLinks.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_RELATIONSHIP_LINKS, uid)
        val targetIds = HashSet<String>()
        for (link in relationshipLinks.filter { !it.isDeleted }) {
          val docId = sanitizeDocId(link.id, "rlink_${link.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_RELATIONSHIP_LINKS).document(docId)
          knownDocPaths.add(ref.path)
          if (docId in existingIds) {
            val mutable = RelationshipCloudPayloadMapper.linkMutableFields(link, memberUids)
            ops.add { batch -> batch.update(ref, mutable) }
          } else {
            val create = RelationshipCloudPayloadMapper.linkCreatePayload(uid, householdId, memberUids, link)
            ops.add { batch -> batch.set(ref, create) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_RELATIONSHIP_LINKS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Relationship Interaction Logs
      if (relationshipInteractions.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_RELATIONSHIP_INTERACTIONS, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (log in relationshipInteractions.filter { !it.isDeleted }) {
          val docId = sanitizeDocId(log.id, "rint_${log.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_RELATIONSHIP_INTERACTIONS).document(docId)
          knownDocPaths.add(ref.path)
          val ownerUid = log.createdByUid.ifBlank { uid }
          if (docId in existingIds) {
            val mutable = RelationshipCloudPayloadMapper.interactionMutableFields(log, ownerUid, memberUids)
            ops.add { batch -> batch.update(ref, mutable) }
          } else {
            val create = RelationshipCloudPayloadMapper.interactionCreatePayload(uid, householdId, memberUids, log)
            ops.add { batch -> batch.set(ref, create) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_RELATIONSHIP_INTERACTIONS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Relationship Milestones
      if (relationshipMilestones.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_RELATIONSHIP_MILESTONES, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (milestone in relationshipMilestones.filter { !it.isDeleted }) {
          val docId = sanitizeDocId(milestone.id, "rmile_${milestone.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_RELATIONSHIP_MILESTONES).document(docId)
          knownDocPaths.add(ref.path)
          val ownerUid = milestone.createdByUid.ifBlank { uid }
          if (docId in existingIds) {
            val mutable = RelationshipCloudPayloadMapper.milestoneMutableFields(milestone, ownerUid, memberUids)
            ops.add { batch -> batch.update(ref, mutable) }
          } else {
            val create = RelationshipCloudPayloadMapper.milestoneCreatePayload(uid, householdId, memberUids, milestone)
            ops.add { batch -> batch.set(ref, create) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_RELATIONSHIP_MILESTONES).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // External Network Contacts
      if (externalContacts.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_EXTERNAL_CONTACTS, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (contact in externalContacts.filter { !it.isDeleted }) {
          val docId = sanitizeDocId(contact.id, "rext_${contact.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_EXTERNAL_CONTACTS).document(docId)
          knownDocPaths.add(ref.path)
          val ownerUid = contact.createdByUid.ifBlank { uid }
          if (docId in existingIds) {
            val mutable = RelationshipCloudPayloadMapper.externalContactMutableFields(contact, ownerUid, memberUids)
            ops.add { batch -> batch.update(ref, mutable) }
          } else {
            val create = RelationshipCloudPayloadMapper.externalContactCreatePayload(uid, householdId, memberUids, contact)
            ops.add { batch -> batch.set(ref, create) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_EXTERNAL_CONTACTS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Home Library Books
      if (libraryBooks.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_LIBRARY_BOOKS, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (book in libraryBooks) {
          val docId = sanitizeDocId(book.id, "book_${book.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_LIBRARY_BOOKS).document(docId)
          knownDocPaths.add(ref.path)
          val ownerUid = book.createdByUid.ifBlank { uid }
          if (docId in existingIds) {
            val mutable = LibraryGrowthCloudPayloadMapper.bookMutableFields(book, ownerUid, memberUids)
            ops.add { batch -> batch.update(ref, mutable) }
          } else {
            val create = LibraryGrowthCloudPayloadMapper.bookCreatePayload(uid, householdId, memberUids, book)
            ops.add { batch -> batch.set(ref, create) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_LIBRARY_BOOKS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Study Areas
      if (studyAreas.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_STUDY_AREAS, uid)
        val targetIds = HashSet<String>()
        for (area in studyAreas) {
          val docId = sanitizeDocId(area.id, "sarea_${area.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_STUDY_AREAS).document(docId)
          knownDocPaths.add(ref.path)
          if (docId in existingIds) {
            val mutable = LibraryGrowthCloudPayloadMapper.studyAreaMutableFields(area, memberUids)
            ops.add { batch -> batch.update(ref, mutable) }
          } else {
            val create = LibraryGrowthCloudPayloadMapper.studyAreaCreatePayload(uid, householdId, memberUids, area)
            ops.add { batch -> batch.set(ref, create) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_STUDY_AREAS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Personal Growth Goals
      if (growthGoals.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_GROWTH_GOALS, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (goal in growthGoals) {
          val docId = sanitizeDocId(goal.id, "ggoal_${goal.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_GROWTH_GOALS).document(docId)
          knownDocPaths.add(ref.path)
          val ownerUid = goal.createdByUid.ifBlank { uid }
          if (docId in existingIds) {
            val mutable = LibraryGrowthCloudPayloadMapper.growthGoalMutableFields(goal, ownerUid, memberUids)
            ops.add { batch -> batch.update(ref, mutable) }
          } else {
            val create = LibraryGrowthCloudPayloadMapper.growthGoalCreatePayload(uid, householdId, memberUids, goal)
            ops.add { batch -> batch.set(ref, create) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_GROWTH_GOALS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Study Sessions
      if (studySessions.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_STUDY_SESSIONS, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (session in studySessions) {
          val docId = sanitizeDocId(session.id, "ssess_${session.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_STUDY_SESSIONS).document(docId)
          knownDocPaths.add(ref.path)
          val ownerUid = session.createdByUid.ifBlank { uid }
          if (docId in existingIds) {
            val mutable = LibraryGrowthCloudPayloadMapper.studySessionMutableFields(session, ownerUid, memberUids)
            ops.add { batch -> batch.update(ref, mutable) }
          } else {
            val create = LibraryGrowthCloudPayloadMapper.studySessionCreatePayload(uid, householdId, memberUids, session)
            ops.add { batch -> batch.set(ref, create) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_STUDY_SESSIONS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Study Reflection Notes
      if (studyNotes.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_STUDY_NOTES, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (note in studyNotes) {
          val docId = sanitizeDocId(note.id, "snote_${note.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_STUDY_NOTES).document(docId)
          knownDocPaths.add(ref.path)
          val ownerUid = note.createdByUid.ifBlank { uid }
          if (docId in existingIds) {
            val mutable = LibraryGrowthCloudPayloadMapper.studyNoteMutableFields(note, ownerUid, memberUids)
            ops.add { batch -> batch.update(ref, mutable) }
          } else {
            val create = LibraryGrowthCloudPayloadMapper.studyNoteCreatePayload(uid, householdId, memberUids, note)
            ops.add { batch -> batch.set(ref, create) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_STUDY_NOTES).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Household Checklists (privacy-scoped via visibleToUids)
      if (checklists.isNotEmpty() || deleteMissingRemote) {
        val existingOwners = fetchExistingDocOwnerMap(householdId, SUB_CHECKLISTS, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (checklist in checklists) {
          val docId = sanitizeDocId(checklist.id, "chk_${checklist.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_CHECKLISTS).document(docId)
          knownDocPaths.add(ref.path)
          val existingOwner = existingOwners[docId]
          if (existingOwner != null) {
            val owner = existingOwner.ifBlank { checklist.ownerUid }.ifBlank { uid }
            val payload = ChecklistCloudPayloadMapper.checklistMutableFields(checklist, owner, memberUids)
            ops.add { batch -> batch.update(ref, payload) }
          } else {
            val payload = ChecklistCloudPayloadMapper.checklistCreatePayload(uid, householdId, memberUids, checklist)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingOwners.keys - targetIds) {
            val ref = householdSubcollection(householdId, SUB_CHECKLISTS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Checklist Run Logs (append-only, cap 150 most recent)
      if (checklistRuns.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_CHECKLIST_RUNS, uid, "visibleToUids")
        val recentRuns = checklistRuns.sortedByDescending { it.timestampMillis }.take(150)
        val targetIds = HashSet<String>()
        for (run in recentRuns) {
          val docId = sanitizeDocId(run.id, "crun_${run.hashCode()}")
          targetIds.add(docId)
          if (docId !in existingIds) {
            val ref = householdSubcollection(householdId, SUB_CHECKLIST_RUNS).document(docId)
            knownDocPaths.add(ref.path)
            val payload = ChecklistCloudPayloadMapper.checklistRunCreatePayload(uid, householdId, memberUids, run)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_CHECKLIST_RUNS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Household Goals (privacy-scoped via visibleToUids)
      if (householdGoals.isNotEmpty() || deleteMissingRemote) {
        val existingOwners = fetchExistingDocOwnerMap(householdId, GoalProjectCloudRepository.SUB_GOALS, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (goal in householdGoals) {
          val docId = sanitizeDocId(goal.id, "goal_${goal.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, GoalProjectCloudRepository.SUB_GOALS).document(docId)
          knownDocPaths.add(ref.path)
          val existingOwner = existingOwners[docId]
          if (existingOwner != null) {
            val owner = existingOwner.ifBlank { goal.ownerUid }.ifBlank { uid }
            val payload = GoalProjectCloudPayloadMapper.goalMutableFields(goal, owner, memberUids)
            ops.add { batch -> batch.update(ref, payload) }
          } else {
            val payload = GoalProjectCloudPayloadMapper.goalCreatePayload(uid, householdId, memberUids, goal)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingOwners.keys - targetIds) {
            val ref = householdSubcollection(householdId, GoalProjectCloudRepository.SUB_GOALS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Goal Projects (privacy-scoped via visibleToUids)
      if (goalProjects.isNotEmpty() || deleteMissingRemote) {
        val existingOwners = fetchExistingDocOwnerMap(householdId, GoalProjectCloudRepository.SUB_GOAL_PROJECTS, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (project in goalProjects) {
          val docId = sanitizeDocId(project.id, "proj_${project.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, GoalProjectCloudRepository.SUB_GOAL_PROJECTS).document(docId)
          knownDocPaths.add(ref.path)
          val existingOwner = existingOwners[docId]
          if (existingOwner != null) {
            val owner = existingOwner.ifBlank { project.ownerUid }.ifBlank { uid }
            val payload = GoalProjectCloudPayloadMapper.projectMutableFields(project, owner, memberUids)
            ops.add { batch -> batch.update(ref, payload) }
          } else {
            val payload = GoalProjectCloudPayloadMapper.projectCreatePayload(uid, householdId, memberUids, project)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingOwners.keys - targetIds) {
            val ref = householdSubcollection(householdId, GoalProjectCloudRepository.SUB_GOAL_PROJECTS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Project Tasks (privacy-scoped via visibleToUids)
      if (projectTasks.isNotEmpty() || deleteMissingRemote) {
        val existingOwners = fetchExistingDocOwnerMap(householdId, GoalProjectCloudRepository.SUB_PROJECT_TASKS, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (task in projectTasks) {
          val docId = sanitizeDocId(task.id, "ptask_${task.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, GoalProjectCloudRepository.SUB_PROJECT_TASKS).document(docId)
          knownDocPaths.add(ref.path)
          val existingOwner = existingOwners[docId]
          if (existingOwner != null) {
            val owner = existingOwner.ifBlank { task.ownerUid }.ifBlank { uid }
            val payload = GoalProjectCloudPayloadMapper.taskMutableFields(task, owner, memberUids)
            ops.add { batch -> batch.update(ref, payload) }
          } else {
            val payload = GoalProjectCloudPayloadMapper.taskCreatePayload(uid, householdId, memberUids, task)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingOwners.keys - targetIds) {
            val ref = householdSubcollection(householdId, GoalProjectCloudRepository.SUB_PROJECT_TASKS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Household Routines (privacy-scoped via visibleToUids)
      if (routines.isNotEmpty() || deleteMissingRemote) {
        val existingOwners = fetchExistingDocOwnerMap(householdId, SUB_ROUTINES, uid, "visibleToUids")
        val targetIds = HashSet<String>()
        for (routine in routines) {
          val docId = sanitizeDocId(routine.id, "rtn_${routine.hashCode()}")
          targetIds.add(docId)
          val ref = householdSubcollection(householdId, SUB_ROUTINES).document(docId)
          knownDocPaths.add(ref.path)
          val existingOwner = existingOwners[docId]
          if (existingOwner != null) {
            val owner = existingOwner.ifBlank { routine.ownerUid }.ifBlank { uid }
            val payload = RoutineCloudPayloadMapper.routineMutableFields(routine, owner, memberUids)
            ops.add { batch -> batch.update(ref, payload) }
          } else {
            val payload = RoutineCloudPayloadMapper.routineCreatePayload(uid, householdId, memberUids, routine)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingOwners.keys - targetIds) {
            val ref = householdSubcollection(householdId, SUB_ROUTINES).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Routine Run Logs (append-only, cap 150 most recent)
      if (routineRuns.isNotEmpty() || deleteMissingRemote) {
        val existingIds = fetchExistingDocIds(householdId, SUB_ROUTINE_RUNS, uid, "visibleToUids")
        val recentRuns = routineRuns.sortedByDescending { it.timestampMillis }.take(150)
        val targetIds = HashSet<String>()
        for (run in recentRuns) {
          val docId = sanitizeDocId(run.id, "rrun_${run.hashCode()}")
          targetIds.add(docId)
          if (docId !in existingIds) {
            val ref = householdSubcollection(householdId, SUB_ROUTINE_RUNS).document(docId)
            knownDocPaths.add(ref.path)
            val payload = RoutineCloudPayloadMapper.routineRunCreatePayload(uid, householdId, memberUids, run)
            ops.add { batch -> batch.set(ref, payload) }
          }
        }
        if (deleteMissingRemote) {
          for (staleId in existingIds - targetIds) {
            val ref = householdSubcollection(householdId, SUB_ROUTINE_RUNS).document(staleId)
            knownDocPaths.remove(ref.path)
            ops.add { batch -> batch.delete(ref) }
          }
        }
      }

      // Workspace Settings (settings doc always created/updated last as the bootstrap marker)
      val existingWorkspaceIds = fetchExistingDocIds(householdId, SUB_WORKSPACE, uid)
      val settingsRef = householdSubcollection(householdId, SUB_WORKSPACE).document(DOC_SETTINGS)
      knownDocPaths.add(settingsRef.path)
      if (DOC_SETTINGS in existingWorkspaceIds) {
        val payload = CloudPayloadMapper.workspaceSettingsMutableFields(
          appSettings = appSettings,
          foodBudget = foodBudget,
          reminderSettings = reminderSettings,
          memberUids = memberUids
        )
        ops.add { batch -> batch.update(settingsRef, payload) }
      } else {
        val payload = CloudPayloadMapper.workspaceSettingsCreatePayload(
          uid = uid,
          householdId = householdId,
          memberUids = memberUids,
          appSettings = appSettings,
          foodBudget = foodBudget,
          reminderSettings = reminderSettings
        )
        ops.add { batch -> batch.set(settingsRef, payload) }
      }

      commitBatchOperations(ops)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "households/$householdId")
      throw e
    }
  }

  /**
   * Propagates updated `memberUids` (and `visibleToUids` for non-private docs) across all workspace subcollections.
   */
  suspend fun propagateMemberUidsToSubcollections(
    householdId: String,
    updatedMemberUids: List<String>
  ): Result<Int> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = normalizedMemberUids(uid, updatedMemberUids)
    val ops = mutableListOf<(WriteBatch) -> Unit>()
    try {
      for (sub in ALL_SUBCOLLECTIONS) {
        val filterField = if (sub in PRIVACY_SCOPED_SUBCOLLECTIONS) "visibleToUids" else "memberUids"
        val snap = householdSubcollection(householdId, sub)
          .whereArrayContains(filterField, uid)
          .get()
          .await()
        for (doc in snap.documents) {
          val payload = if (sub in PRIVACY_SCOPED_SUBCOLLECTIONS) {
            val isPriv = (doc.getBoolean("privateItem") == true) || (doc.getBoolean("isPrivate") == true)
            if (isPriv) {
              mapOf(
                "memberUids" to memberUids,
                "updatedAt" to FieldValue.serverTimestamp()
              )
            } else {
              mapOf(
                "memberUids" to memberUids,
                "visibleToUids" to memberUids,
                "updatedAt" to FieldValue.serverTimestamp()
              )
            }
          } else {
            mapOf(
              "memberUids" to memberUids,
              "updatedAt" to FieldValue.serverTimestamp()
            )
          }
          ops.add { batch -> batch.update(doc.reference, payload) }
        }
      }
      commitBatchOperations(ops)
      ops.size
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "households/$householdId")
      throw e
    }
  }

  /**
   * Purges every document visible to `uid` across all subcollections during full account deletion.
   */
  suspend fun purgeHouseholdSubcollections(householdId: String): Result<Int> = suspendRunCatching {
    val uid = requireUserId()
    val ops = mutableListOf<(WriteBatch) -> Unit>()
    try {
      for (sub in ALL_SUBCOLLECTIONS) {
        val filterField = if (sub in PRIVACY_SCOPED_SUBCOLLECTIONS) "visibleToUids" else "memberUids"
        val snap = householdSubcollection(householdId, sub)
          .whereArrayContains(filterField, uid)
          .get()
          .await()
        for (doc in snap.documents) {
          knownDocPaths.remove(doc.reference.path)
          ops.add { batch -> batch.delete(doc.reference) }
        }
      }
      commitBatchOperations(ops)
      ops.size
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "households/$householdId")
      throw e
    }
  }

  /**
   * Purges subcollection documents for the selected [spaces] without deleting `workspace/permissions`,
   * `profiles`, or `workspace/settings`. When [isAdmin] is true, deletes all non-private shared docs
   * (plus the Admin's own private docs) across the selected spaces; when false, deletes only docs
   * authored by the current signed-in user (`userId == uid`) during propagated member-device cleanup.
   */
  suspend fun purgeSpacesFromCloud(
    householdId: String,
    spaces: Set<ResettableSpace>,
    isAdmin: Boolean
  ): Result<Int> = suspendRunCatching {
    val uid = requireUserId()
    val targetSubs = LinkedHashSet<String>()
    for (space in spaces) {
      when (space) {
        ResettableSpace.KITCHEN -> {
          targetSubs.add(SUB_RECIPES)
          targetSubs.add(SUB_MEALS)
          targetSubs.add(SUB_INVENTORY)
          targetSubs.add(SUB_MOVEMENTS)
          targetSubs.add(SUB_WASTE)
        }
        ResettableSpace.CHORES -> {
          targetSubs.add(SUB_CHORES)
          targetSubs.add(SUB_CHORE_REWARDS)
          targetSubs.add(SUB_CHORE_LOGS)
          targetSubs.add(SUB_CHORE_SUPPLIES)
        }
        ResettableSpace.WARDROBE -> {
          targetSubs.add(SUB_WARDROBE_ITEMS)
          targetSubs.add(SUB_WARDROBE_OUTFITS)
          targetSubs.add(SUB_WARDROBE_CAPSULES)
        }
        ResettableSpace.BODY_CARE -> {
          targetSubs.add(SUB_BODY_ROUTINES)
          targetSubs.add(SUB_BODY_PRODUCTS)
          targetSubs.add(SUB_BODY_LOGS)
        }
        ResettableSpace.LIBRARY_GROWTH -> {
          targetSubs.add(SUB_LIBRARY_BOOKS)
          targetSubs.add(SUB_STUDY_AREAS)
          targetSubs.add(SUB_GROWTH_GOALS)
          targetSubs.add(SUB_STUDY_SESSIONS)
          targetSubs.add(SUB_STUDY_NOTES)
          targetSubs.add(SUB_GOALS)
          targetSubs.add(SUB_GOAL_PROJECTS)
          targetSubs.add(SUB_PROJECT_TASKS)
        }
        ResettableSpace.WISHLISTS -> {
          targetSubs.add(SUB_WISHLISTS)
        }
        ResettableSpace.RELATIONSHIPS -> {
          targetSubs.add(SUB_RELATIONSHIP_PEOPLE)
          targetSubs.add(SUB_RELATIONSHIP_LINKS)
          targetSubs.add(SUB_RELATIONSHIP_INTERACTIONS)
          targetSubs.add(SUB_RELATIONSHIP_MILESTONES)
          targetSubs.add(SUB_EXTERNAL_CONTACTS)
        }
        ResettableSpace.HOME_MAINTENANCE -> {
          targetSubs.add(SUB_MAINTENANCE_TASKS)
          targetSubs.add(SUB_MAINTENANCE_LOGS)
        }
        ResettableSpace.FAMILY_CALENDAR_NOTES -> {
          targetSubs.add(SUB_CALENDAR_EVENTS)
          targetSubs.add(SUB_HOUSEHOLD_NOTES)
          targetSubs.add(SUB_CHECKLISTS)
          targetSubs.add(SUB_CHECKLIST_RUNS)
          targetSubs.add(SUB_ROUTINES)
          targetSubs.add(SUB_ROUTINE_RUNS)
        }
        ResettableSpace.FINANCE -> {
          targetSubs.add(FinanceCloudRepository.SUB_PROFILES)
          targetSubs.add(FinanceCloudRepository.SUB_LOCATIONS)
          targetSubs.add(FinanceCloudRepository.SUB_DEPOSITS)
          targetSubs.add(FinanceCloudRepository.SUB_TRANSACTIONS)
          targetSubs.add(FinanceCloudRepository.SUB_EXPENSES)
          targetSubs.add(FinanceCloudRepository.SUB_CREDIT_CARDS)
          targetSubs.add(FinanceCloudRepository.SUB_MILESTONES)
          targetSubs.add(FinanceCloudRepository.SUB_WISHLIST)
          targetSubs.add(FinanceCloudRepository.SUB_INSTALLMENTS)
          targetSubs.add(FinanceCloudRepository.SUB_REMINDERS)
          targetSubs.add(FinanceCloudRepository.SUB_CHECKINS)
          targetSubs.add(FinanceCloudRepository.SUB_HB_ACCOUNTS)
          targetSubs.add(FinanceCloudRepository.SUB_HB_REQUESTS)
          targetSubs.add(FinanceCloudRepository.SUB_HB_TXS)
          targetSubs.add(FinanceCloudRepository.SUB_HB_RULES)
        }
      }
    }
    if (targetSubs.isEmpty()) return@suspendRunCatching 0

    val ops = mutableListOf<(WriteBatch) -> Unit>()
    try {
      for (sub in targetSubs) {
        val isPrivacyScoped = sub in PRIVACY_SCOPED_SUBCOLLECTIONS
        val filterField = if (isPrivacyScoped) "visibleToUids" else "memberUids"
        val snap = householdSubcollection(householdId, sub)
          .whereArrayContains(filterField, uid)
          .get()
          .await()
        for (doc in snap.documents) {
          val ownerMatches = doc.getString("userId") == uid
          val isPriv = (doc.getBoolean("privateItem") == true) || (doc.getBoolean("isPrivate") == true)
          val allowed = if (isAdmin) {
            !isPriv || ownerMatches
          } else {
            ownerMatches
          }
          if (allowed) {
            knownDocPaths.remove(doc.reference.path)
            ops.add { batch -> batch.delete(doc.reference) }
          }
        }
      }
      commitBatchOperations(ops)
      ops.size
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "households/$householdId")
      throw e
    }
  }

  companion object {
    const val SUB_RECIPES = "recipes"
    const val SUB_MEALS = "meals"
    const val SUB_INVENTORY = "inventory"
    const val SUB_MOVEMENTS = "movements"
    const val SUB_WASTE = "waste"
    const val SUB_PROFILES = "profiles"
    const val SUB_WORKSPACE = "workspace"
    const val SUB_ACTIVITY = "activity"
    const val SUB_CHORES = "chores"
    const val SUB_CHORE_REWARDS = "chore_rewards"
    const val SUB_CHORE_LOGS = "chore_logs"
    const val SUB_CHORE_SUPPLIES = "chore_supplies"
    const val SUB_WARDROBE_ITEMS = "wardrobe_items"
    const val SUB_WARDROBE_OUTFITS = "wardrobe_outfits"
    const val SUB_WARDROBE_CAPSULES = "wardrobe_capsules"
    const val SUB_BODY_ROUTINES = "body_routines"
    const val SUB_BODY_PRODUCTS = "body_products"
    const val SUB_BODY_LOGS = "body_logs"
    const val SUB_WISHLISTS = "wishlists"
    const val SUB_MAINTENANCE_TASKS = "maintenance_tasks"
    const val SUB_MAINTENANCE_LOGS = "maintenance_service_logs"
    const val SUB_HOUSEHOLD_NOTES = "household_notes"
    const val SUB_CALENDAR_EVENTS = "calendar_events"
    const val SUB_RELATIONSHIP_PEOPLE = "relationship_people"
    const val SUB_RELATIONSHIP_LINKS = "relationship_links"
    const val SUB_RELATIONSHIP_INTERACTIONS = "relationship_interactions"
    const val SUB_RELATIONSHIP_MILESTONES = "relationship_milestones"
    const val SUB_EXTERNAL_CONTACTS = "external_contacts"
    const val SUB_LIBRARY_BOOKS = "library_books"
    const val SUB_STUDY_AREAS = "study_areas"
    const val SUB_GROWTH_GOALS = "growth_goals"
    const val SUB_STUDY_SESSIONS = "study_sessions"
    const val SUB_STUDY_NOTES = "study_notes"
    const val SUB_AUDIT_LOGS = "audit_logs"
    const val SUB_CHECKLISTS = "checklists"
    const val SUB_CHECKLIST_RUNS = "checklist_runs"
    const val SUB_ROUTINES = "routines"
    const val SUB_ROUTINE_RUNS = "routine_runs"
    const val SUB_GOALS = "goals"
    const val SUB_GOAL_PROJECTS = "goal_projects"
    const val SUB_PROJECT_TASKS = "project_tasks"
    const val DOC_SETTINGS = "settings"
    const val DOC_PERMISSIONS = "permissions"

    private const val MAX_BATCH_OPS = 400

    internal val PRIVACY_SCOPED_SUBCOLLECTIONS = setOf(
      SUB_WARDROBE_ITEMS,
      SUB_WARDROBE_OUTFITS,
      SUB_WARDROBE_CAPSULES,
      SUB_BODY_ROUTINES,
      SUB_BODY_PRODUCTS,
      SUB_BODY_LOGS,
      SUB_WISHLISTS,
      SUB_RELATIONSHIP_PEOPLE,
      SUB_RELATIONSHIP_INTERACTIONS,
      SUB_RELATIONSHIP_MILESTONES,
      SUB_EXTERNAL_CONTACTS,
      SUB_LIBRARY_BOOKS,
      SUB_GROWTH_GOALS,
      SUB_STUDY_SESSIONS,
      SUB_STUDY_NOTES,
      SUB_CHECKLISTS,
      SUB_CHECKLIST_RUNS,
      SUB_ROUTINES,
      SUB_ROUTINE_RUNS,
      SUB_GOALS,
      SUB_GOAL_PROJECTS,
      SUB_PROJECT_TASKS
    )

    internal val ALL_SUBCOLLECTIONS = listOf(
      SUB_RECIPES,
      SUB_MEALS,
      SUB_INVENTORY,
      SUB_MOVEMENTS,
      SUB_WASTE,
      SUB_PROFILES,
      SUB_WORKSPACE,
      SUB_ACTIVITY,
      SUB_AUDIT_LOGS,
      SUB_CHORES,
      SUB_CHORE_REWARDS,
      SUB_CHORE_LOGS,
      SUB_CHORE_SUPPLIES,
      SUB_WARDROBE_ITEMS,
      SUB_WARDROBE_OUTFITS,
      SUB_WARDROBE_CAPSULES,
      SUB_BODY_ROUTINES,
      SUB_BODY_PRODUCTS,
      SUB_BODY_LOGS,
      SUB_WISHLISTS,
      SUB_MAINTENANCE_TASKS,
      SUB_MAINTENANCE_LOGS,
      SUB_HOUSEHOLD_NOTES,
      SUB_CALENDAR_EVENTS,
      SUB_RELATIONSHIP_PEOPLE,
      SUB_RELATIONSHIP_LINKS,
      SUB_RELATIONSHIP_INTERACTIONS,
      SUB_RELATIONSHIP_MILESTONES,
      SUB_EXTERNAL_CONTACTS,
      SUB_LIBRARY_BOOKS,
      SUB_STUDY_AREAS,
      SUB_GROWTH_GOALS,
      SUB_STUDY_SESSIONS,
      SUB_STUDY_NOTES,
      SUB_CHECKLISTS,
      SUB_CHECKLIST_RUNS,
      SUB_ROUTINES,
      SUB_ROUTINE_RUNS,
      SUB_GOALS,
      SUB_GOAL_PROJECTS,
      SUB_PROJECT_TASKS
    )
  }
}
