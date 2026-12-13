package com.example.familyos.data.remote

import androidx.annotation.Keep
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.GoalCategory
import com.example.familyos.model.GoalProject
import com.example.familyos.model.GoalProjectJsonCodec
import com.example.familyos.model.GoalStatus
import com.example.familyos.model.HouseholdGoal
import com.example.familyos.model.ProjectStatus
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.TaskPriority
import com.example.familyos.model.TaskStatus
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
data class CloudHouseholdGoal(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val visibleToUids: List<String> = emptyList(),
  val ownerUid: String = "",
  val privateItem: Boolean = false,
  val title: String = "",
  val description: String = "",
  val category: String = GoalCategory.FAMILY_HOME.name,
  val status: String = GoalStatus.ACTIVE.name,
  val targetDateEpochDay: Long = 0L,
  val ownerMemberId: String = "",
  val ownerMemberName: String = "",
  val pinned: Boolean = false,
  val archived: Boolean = false,
  val milestonesJson: String = "[]",
  val linkedChecklistIdsJson: String = "[]",
  val linkedGrowthGoalId: String = "",
  val clientUpdatedAt: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): HouseholdGoal = HouseholdGoal(
    id = id,
    title = title.ifBlank { "Family Goal" },
    description = description,
    category = GoalCategory.fromNameOrDefault(category),
    status = GoalStatus.fromNameOrDefault(status),
    targetDateEpochDay = targetDateEpochDay.takeIf { it > 0L },
    ownerMemberId = ownerMemberId,
    ownerMemberName = ownerMemberName,
    ownerUid = ownerUid.ifBlank { userId },
    privateItem = privateItem,
    pinned = pinned,
    archived = archived,
    milestones = GoalProjectJsonCodec.decodeMilestones(milestonesJson),
    linkedChecklistIds = GoalProjectJsonCodec.decodeStringList(linkedChecklistIdsJson),
    linkedGrowthGoalId = linkedGrowthGoalId,
    updatedAtMillis = clientUpdatedAt.takeIf { it > 0L } ?: updatedAt?.toDate()?.time ?: System.currentTimeMillis()
  )
}

@Keep
@IgnoreExtraProperties
data class CloudGoalProject(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val visibleToUids: List<String> = emptyList(),
  val ownerUid: String = "",
  val privateItem: Boolean = false,
  val goalId: String = "",
  val linkedGrowthGoalId: String = "",
  val title: String = "",
  val description: String = "",
  val status: String = ProjectStatus.ACTIVE.name,
  val priority: String = TaskPriority.MEDIUM.name,
  val startDateEpochDay: Long = 0L,
  val targetDateEpochDay: Long = 0L,
  val leadMemberId: String = "",
  val leadMemberName: String = "",
  val budgetAllocatedCents: Long = 0L,
  val expensesJson: String = "[]",
  val linkedChecklistIdsJson: String = "[]",
  val clientUpdatedAt: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): GoalProject = GoalProject(
    id = id,
    goalId = goalId,
    linkedGrowthGoalId = linkedGrowthGoalId,
    title = title.ifBlank { "Household Project" },
    description = description,
    status = ProjectStatus.fromNameOrDefault(status),
    priority = TaskPriority.fromNameOrDefault(priority),
    startDateEpochDay = startDateEpochDay.takeIf { it > 0L },
    targetDateEpochDay = targetDateEpochDay.takeIf { it > 0L },
    leadMemberId = leadMemberId,
    leadMemberName = leadMemberName,
    ownerUid = ownerUid.ifBlank { userId },
    privateItem = privateItem,
    budgetAllocated = (budgetAllocatedCents.coerceAtLeast(0L).toDouble() / 100.0),
    expenses = GoalProjectJsonCodec.decodeExpenses(expensesJson),
    linkedChecklistIds = GoalProjectJsonCodec.decodeStringList(linkedChecklistIdsJson),
    updatedAtMillis = clientUpdatedAt.takeIf { it > 0L } ?: updatedAt?.toDate()?.time ?: System.currentTimeMillis()
  )
}

@Keep
@IgnoreExtraProperties
data class CloudProjectTask(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val visibleToUids: List<String> = emptyList(),
  val ownerUid: String = "",
  val privateItem: Boolean = false,
  val projectId: String = "",
  val goalId: String = "",
  val milestoneId: String = "",
  val title: String = "",
  val notes: String = "",
  val status: String = TaskStatus.TODO.name,
  val priority: String = TaskPriority.MEDIUM.name,
  val assignedMemberId: String = "",
  val assignedMemberName: String = "",
  val dueDateEpochDay: Long = 0L,
  val estimatedMinutes: Long = 30L,
  val dependsOnTaskIdsJson: String = "[]",
  val subTasksJson: String = "[]",
  val linkedChecklistIdsJson: String = "[]",
  val sortOrder: Long = 0L,
  val completedAtMillis: Long = 0L,
  val clientUpdatedAt: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): ProjectTask = ProjectTask(
    id = id,
    projectId = projectId,
    goalId = goalId,
    milestoneId = milestoneId,
    title = title.ifBlank { "Project Task" },
    notes = notes,
    status = TaskStatus.fromNameOrDefault(status),
    priority = TaskPriority.fromNameOrDefault(priority),
    assignedMemberId = assignedMemberId,
    assignedMemberName = assignedMemberName,
    dueDateEpochDay = dueDateEpochDay.takeIf { it > 0L },
    estimatedMinutes = estimatedMinutes.toInt().coerceIn(0, 10000),
    dependsOnTaskIds = GoalProjectJsonCodec.decodeStringList(dependsOnTaskIdsJson),
    subTasks = GoalProjectJsonCodec.decodeSubTasks(subTasksJson),
    linkedChecklistIds = GoalProjectJsonCodec.decodeStringList(linkedChecklistIdsJson),
    sortOrder = sortOrder.toInt(),
    ownerUid = ownerUid.ifBlank { userId },
    privateItem = privateItem,
    completedAtMillis = completedAtMillis.coerceAtLeast(0L),
    updatedAtMillis = clientUpdatedAt.takeIf { it > 0L } ?: updatedAt?.toDate()?.time ?: System.currentTimeMillis()
  )
}

object GoalProjectCloudPayloadMapper {
  fun resolveVisibleToUids(privateItem: Boolean, ownerUid: String, memberUids: List<String>): List<String> {
    val normalized = (memberUids + ownerUid).filter { it.isNotBlank() }.distinct().take(10)
    return if (privateItem) listOf(ownerUid) else normalized
  }

  fun goalMutableFields(goal: HouseholdGoal, ownerUid: String, memberUids: List<String>): Map<String, Any> {
    val normalized = (memberUids + ownerUid).filter { it.isNotBlank() }.distinct().take(10)
    val visible = resolveVisibleToUids(goal.privateItem, ownerUid, normalized)
    return mapOf(
      "memberUids" to normalized,
      "visibleToUids" to visible,
      "privateItem" to goal.privateItem,
      "title" to goal.title.trim().ifBlank { "Family Goal" }.take(140),
      "description" to goal.description.trim().take(800),
      "category" to goal.category.name,
      "status" to goal.status.name,
      "targetDateEpochDay" to (goal.targetDateEpochDay ?: 0L).coerceAtLeast(0L),
      "ownerMemberId" to goal.ownerMemberId.take(128),
      "ownerMemberName" to goal.ownerMemberName.take(80),
      "pinned" to goal.pinned,
      "archived" to goal.archived,
      "milestonesJson" to GoalProjectJsonCodec.encodeMilestones(goal.milestones).take(12000),
      "linkedChecklistIdsJson" to GoalProjectJsonCodec.encodeStringList(goal.linkedChecklistIds).take(4000),
      "linkedGrowthGoalId" to goal.linkedGrowthGoalId.take(128),
      "clientUpdatedAt" to goal.updatedAtMillis.coerceAtLeast(0L),
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun goalCreatePayload(uid: String, householdId: String, memberUids: List<String>, goal: HouseholdGoal): Map<String, Any> = buildMap {
    put("userId", uid)
    put("householdId", householdId)
    put("ownerUid", uid)
    putAll(goalMutableFields(goal, uid, memberUids))
    put("createdAt", FieldValue.serverTimestamp())
  }

  fun projectMutableFields(project: GoalProject, ownerUid: String, memberUids: List<String>): Map<String, Any> {
    val normalized = (memberUids + ownerUid).filter { it.isNotBlank() }.distinct().take(10)
    val visible = resolveVisibleToUids(project.privateItem, ownerUid, normalized)
    val budgetCents = kotlin.math.round(project.budgetAllocated.coerceAtLeast(0.0) * 100.0).toLong().coerceIn(0L, 1_000_000_000L)
    return mapOf(
      "memberUids" to normalized,
      "visibleToUids" to visible,
      "privateItem" to project.privateItem,
      "goalId" to project.goalId.take(128),
      "linkedGrowthGoalId" to project.linkedGrowthGoalId.take(128),
      "title" to project.title.trim().ifBlank { "Project" }.take(140),
      "description" to project.description.trim().take(800),
      "status" to project.status.name,
      "priority" to project.priority.name,
      "startDateEpochDay" to (project.startDateEpochDay ?: 0L).coerceAtLeast(0L),
      "targetDateEpochDay" to (project.targetDateEpochDay ?: 0L).coerceAtLeast(0L),
      "leadMemberId" to project.leadMemberId.take(128),
      "leadMemberName" to project.leadMemberName.take(80),
      "budgetAllocatedCents" to budgetCents,
      "expensesJson" to GoalProjectJsonCodec.encodeExpenses(project.expenses).take(24000),
      "linkedChecklistIdsJson" to GoalProjectJsonCodec.encodeStringList(project.linkedChecklistIds).take(4000),
      "clientUpdatedAt" to project.updatedAtMillis.coerceAtLeast(0L),
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun projectCreatePayload(uid: String, householdId: String, memberUids: List<String>, project: GoalProject): Map<String, Any> = buildMap {
    put("userId", uid)
    put("householdId", householdId)
    put("ownerUid", uid)
    putAll(projectMutableFields(project, uid, memberUids))
    put("createdAt", FieldValue.serverTimestamp())
  }

  fun taskMutableFields(task: ProjectTask, ownerUid: String, memberUids: List<String>): Map<String, Any> {
    val normalized = (memberUids + ownerUid).filter { it.isNotBlank() }.distinct().take(10)
    val visible = resolveVisibleToUids(task.privateItem, ownerUid, normalized)
    return mapOf(
      "memberUids" to normalized,
      "visibleToUids" to visible,
      "privateItem" to task.privateItem,
      "projectId" to task.projectId.take(128),
      "goalId" to task.goalId.take(128),
      "milestoneId" to task.milestoneId.take(128),
      "title" to task.title.trim().ifBlank { "Task" }.take(160),
      "notes" to task.notes.trim().take(1000),
      "status" to task.status.name,
      "priority" to task.priority.name,
      "assignedMemberId" to task.assignedMemberId.take(128),
      "assignedMemberName" to task.assignedMemberName.take(80),
      "dueDateEpochDay" to (task.dueDateEpochDay ?: 0L).coerceAtLeast(0L),
      "estimatedMinutes" to task.estimatedMinutes.coerceIn(0, 10000),
      "dependsOnTaskIdsJson" to GoalProjectJsonCodec.encodeStringList(task.dependsOnTaskIds).take(4000),
      "subTasksJson" to GoalProjectJsonCodec.encodeSubTasks(task.subTasks).take(12000),
      "linkedChecklistIdsJson" to GoalProjectJsonCodec.encodeStringList(task.linkedChecklistIds).take(4000),
      "sortOrder" to task.sortOrder.coerceIn(-10000, 100000),
      "completedAtMillis" to task.completedAtMillis.coerceAtLeast(0L),
      "clientUpdatedAt" to task.updatedAtMillis.coerceAtLeast(0L),
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun taskCreatePayload(uid: String, householdId: String, memberUids: List<String>, task: ProjectTask): Map<String, Any> = buildMap {
    put("userId", uid)
    put("householdId", householdId)
    put("ownerUid", uid)
    putAll(taskMutableFields(task, uid, memberUids))
    put("createdAt", FieldValue.serverTimestamp())
  }
}

class GoalProjectCloudRepository(
  private val firestore: FirebaseFirestore,
  private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
  companion object {
    const val SUB_GOALS = "goals"
    const val SUB_GOAL_PROJECTS = "goal_projects"
    const val SUB_PROJECT_TASKS = "project_tasks"
  }

  private val knownDocPaths = ConcurrentHashMap.newKeySet<String>()

  fun clearKnownDocumentCache() {
    knownDocPaths.clear()
  }

  private fun requireUserId(): String =
    auth.currentUser?.uid?.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("Google Sign-In is required before syncing goals & projects.")

  private fun sanitizeDocId(raw: String, fallback: String): String =
    raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { fallback }

  private suspend fun upsertPrivateOrSharedDoc(
    docRef: DocumentReference,
    uid: String,
    preferredOwnerUid: String,
    buildMutableFields: (resolvedOwnerUid: String) -> Map<String, Any>,
    buildCreatePayload: () -> Map<String, Any>
  ): Result<Unit> {
    val path = docRef.path
    val cached = suspendRunCatching { docRef.get(Source.CACHE).await() }.getOrNull()
    val likelyExists = knownDocPaths.contains(path) || (cached != null && cached.exists())
    val preservedOwner = cached?.getString("ownerUid")?.takeIf { it.isNotBlank() }
      ?: cached?.getString("userId")?.takeIf { it.isNotBlank() }
      ?: preferredOwnerUid.ifBlank { uid }
    val updatePayload = buildMutableFields(preservedOwner)

    if (likelyExists) {
      try {
        docRef.update(updatePayload).await()
        knownDocPaths.add(path)
        return Result.success(Unit)
      } catch (e: CancellationException) {
        throw e
      } catch (e: FirebaseFirestoreException) {
        if (e.code != FirebaseFirestoreException.Code.NOT_FOUND) {
          handleFirestoreError(e, OperationType.UPDATE, path)
          return Result.failure(e)
        }
        knownDocPaths.remove(path)
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, path)
        return Result.failure(e)
      }
    }

    return try {
      docRef.set(buildCreatePayload()).await()
      knownDocPaths.add(path)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseFirestoreException) {
      if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
        try {
          docRef.update(updatePayload).await()
          knownDocPaths.add(path)
          return Result.success(Unit)
        } catch (updateErr: CancellationException) {
          throw updateErr
        } catch (updateErr: Exception) {
          handleFirestoreError(updateErr, OperationType.UPDATE, path)
          return Result.failure(updateErr)
        }
      }
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  fun observeGoals(householdId: String): Flow<List<HouseholdGoal>> {
    val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return flowOf(emptyList())
    if (householdId.isBlank()) return flowOf(emptyList())
    val col = firestore.collection("households").document(householdId).collection(SUB_GOALS)
    return col.whereArrayContains("visibleToUids", uid)
      .snapshots()
      .map { snap ->
        snap.documents.mapNotNull { doc ->
          runCatching { doc.toObject(CloudHouseholdGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomainModel() }.getOrNull()
        }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, "households/$householdId/$SUB_GOALS")
        emit(emptyList())
      }
  }

  fun observeGoalProjects(householdId: String): Flow<List<GoalProject>> {
    val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return flowOf(emptyList())
    if (householdId.isBlank()) return flowOf(emptyList())
    val col = firestore.collection("households").document(householdId).collection(SUB_GOAL_PROJECTS)
    return col.whereArrayContains("visibleToUids", uid)
      .snapshots()
      .map { snap ->
        snap.documents.mapNotNull { doc ->
          runCatching { doc.toObject(CloudGoalProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomainModel() }.getOrNull()
        }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, "households/$householdId/$SUB_GOAL_PROJECTS")
        emit(emptyList())
      }
  }

  fun observeProjectTasks(householdId: String): Flow<List<ProjectTask>> {
    val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return flowOf(emptyList())
    if (householdId.isBlank()) return flowOf(emptyList())
    val col = firestore.collection("households").document(householdId).collection(SUB_PROJECT_TASKS)
    return col.whereArrayContains("visibleToUids", uid)
      .snapshots()
      .map { snap ->
        snap.documents.mapNotNull { doc ->
          runCatching { doc.toObject(CloudProjectTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDomainModel() }.getOrNull()
        }
      }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.LIST, "households/$householdId/$SUB_PROJECT_TASKS")
        emit(emptyList())
      }
  }

  suspend fun upsertGoal(householdId: String, goal: HouseholdGoal, memberUids: List<String>): Result<Unit> {
    val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
    val docId = sanitizeDocId(goal.id, "goal_default")
    val docRef = firestore.collection("households").document(householdId).collection(SUB_GOALS).document(docId)
    return upsertPrivateOrSharedDoc(
      docRef = docRef,
      uid = uid,
      preferredOwnerUid = goal.ownerUid,
      buildMutableFields = { resolvedOwner ->
        GoalProjectCloudPayloadMapper.goalMutableFields(goal, resolvedOwner, memberUids)
      },
      buildCreatePayload = {
        GoalProjectCloudPayloadMapper.goalCreatePayload(uid, householdId, memberUids, goal)
      }
    )
  }

  suspend fun deleteGoal(householdId: String, goalId: String): Result<Unit> {
    try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
    val docId = sanitizeDocId(goalId, "goal_default")
    val docRef = firestore.collection("households").document(householdId).collection(SUB_GOALS).document(docId)
    return try {
      docRef.delete().await()
      knownDocPaths.remove(docRef.path)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun upsertGoalProject(householdId: String, project: GoalProject, memberUids: List<String>): Result<Unit> {
    val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
    val docId = sanitizeDocId(project.id, "proj_default")
    val docRef = firestore.collection("households").document(householdId).collection(SUB_GOAL_PROJECTS).document(docId)
    return upsertPrivateOrSharedDoc(
      docRef = docRef,
      uid = uid,
      preferredOwnerUid = project.ownerUid,
      buildMutableFields = { resolvedOwner ->
        GoalProjectCloudPayloadMapper.projectMutableFields(project, resolvedOwner, memberUids)
      },
      buildCreatePayload = {
        GoalProjectCloudPayloadMapper.projectCreatePayload(uid, householdId, memberUids, project)
      }
    )
  }

  suspend fun deleteGoalProject(householdId: String, projectId: String): Result<Unit> {
    try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
    val docId = sanitizeDocId(projectId, "proj_default")
    val docRef = firestore.collection("households").document(householdId).collection(SUB_GOAL_PROJECTS).document(docId)
    return try {
      docRef.delete().await()
      knownDocPaths.remove(docRef.path)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun upsertProjectTask(householdId: String, task: ProjectTask, memberUids: List<String>): Result<Unit> {
    val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
    val docId = sanitizeDocId(task.id, "ptask_default")
    val docRef = firestore.collection("households").document(householdId).collection(SUB_PROJECT_TASKS).document(docId)
    return upsertPrivateOrSharedDoc(
      docRef = docRef,
      uid = uid,
      preferredOwnerUid = task.ownerUid,
      buildMutableFields = { resolvedOwner ->
        GoalProjectCloudPayloadMapper.taskMutableFields(task, resolvedOwner, memberUids)
      },
      buildCreatePayload = {
        GoalProjectCloudPayloadMapper.taskCreatePayload(uid, householdId, memberUids, task)
      }
    )
  }

  suspend fun deleteProjectTask(householdId: String, taskId: String): Result<Unit> {
    try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
    val docId = sanitizeDocId(taskId, "ptask_default")
    val docRef = firestore.collection("households").document(householdId).collection(SUB_PROJECT_TASKS).document(docId)
    return try {
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      Result.failure(e)
    }
  }
}
