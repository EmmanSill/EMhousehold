package com.example.familyos.data.remote

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.familyos.domain.FamilyCodeGenerator
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.GroceryRestockReason
import com.example.familyos.model.InventoryCategory
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

@Keep
@IgnoreExtraProperties
data class CloudHousehold(
  @DocumentId val id: String = "",
  val ownerId: String = "",
  val householdName: String = "",
  val inviteCode: String = "",
  val memberUids: List<String> = emptyList(),
  val memberNames: List<String> = emptyList(),
  val adminUids: List<String> = emptyList(),
  val invitesLocked: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudHouseholdCode(
  @DocumentId val id: String = "",
  val code: String = "",
  val householdId: String = "",
  val householdName: String = "",
  val ownerId: String = "",
  val invitesLocked: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

object MembershipStatus {
  const val PENDING = "pending"
  const val APPROVED = "approved"
  const val DECLINED = "declined"
}

@Keep
@IgnoreExtraProperties
data class CloudHouseholdMembership(
  @DocumentId val id: String = "",
  val householdId: String = "",
  val householdName: String = "",
  val inviteCode: String = "",
  val ownerId: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String = "",
  val role: String = "Family Member",
  val status: String = MembershipStatus.PENDING,
  @ServerTimestamp val approvedAt: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudHouseholdGrocery(
  @DocumentId val id: String = "",
  val userId: String = "",
  val householdId: String = "",
  val memberUids: List<String> = emptyList(),
  val name: String = "",
  val category: String = "PRODUCE",
  val quantity: Double = 1.0,
  val unit: String = "items",
  val estimatedCostCents: Long = 0L,
  val restockReason: String = "MANUAL",
  val currentStockSnapshot: Double = 0.0,
  val minStockSnapshot: Double = 1.0,
  val storageLocationName: String = "",
  val itemPhotoUri: String = "",
  @get:PropertyName("isPurchased")
  @set:PropertyName("isPurchased")
  var isPurchased: Boolean = false,
  val addedByMemberName: String = "Family",
  val assignedMemberId: String = "",
  val assignedMemberName: String = "",
  val purchasedByMemberName: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toDomainModel(): GroceryItem {
    val cat = suspendRunCatching { InventoryCategory.valueOf(category) }.getOrDefault(InventoryCategory.OTHER)
    val reason = suspendRunCatching { GroceryRestockReason.valueOf(restockReason) }.getOrDefault(GroceryRestockReason.MANUAL)
    return GroceryItem(
      id = id,
      name = name,
      category = cat,
      quantity = quantity,
      unit = unit,
      estimatedCostCents = estimatedCostCents.toInt(),
      actualCostCents = 0,
      isPurchased = isPurchased,
      isManual = reason == GroceryRestockReason.MANUAL,
      sourceMealId = if (reason == GroceryRestockReason.MEAL_PLAN) "Planned Meal" else null,
      assignedMemberId = assignedMemberId.ifBlank { null },
      assignedMemberName = assignedMemberName,
      addedByMemberName = addedByMemberName,
      purchasedByMemberName = purchasedByMemberName,
      restockReason = reason,
      currentStockSnapshot = currentStockSnapshot,
      minStockSnapshot = minStockSnapshot,
      storageLocationName = storageLocationName,
      itemPhotoUri = itemPhotoUri,
      createdByUid = userId,
      createdByMemberId = createdByMemberId,
      createdByName = createdByName.ifBlank { addedByMemberName }
    )
  }
}

class HouseholdFirestoreRepository(private val db: FirebaseFirestore) {

  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private val auth = Firebase.auth
  private val workspaceSyncRepo = HouseholdWorkspaceSyncRepository(db)
  private val knownGroceryPaths = ConcurrentHashMap.newKeySet<String>()

  fun clearKnownGroceryCache() {
    knownGroceryPaths.clear()
  }

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  private fun sanitizeDocId(raw: String, fallback: String): String {
    return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { fallback }
  }

  private suspend fun allocateUnusedFamilyCode(): String {
    repeat(6) {
      val candidate = FamilyCodeGenerator.generateUniqueCode()
      val existing = db.collection("household_codes").document(candidate).get().await()
      if (!existing.exists()) {
        return candidate
      }
    }
    return FamilyCodeGenerator.generateUniqueCode()
  }

  // =========================================================================
  // 1. HOUSEHOLD CREATION, UNIQUE CODE DIRECTORY & ROTATION
  // =========================================================================

  /**
   * Atomically creates a brand-new Household, reserves a collision-checked Unique Family Code
   * in `/household_codes/{code}`, and creates the creator's founding `'approved'` membership
   * in `/household_memberships/{householdId}_{uid}`.
   */
  suspend fun createHouseholdWithUniqueCode(
    householdName: String,
    creatorDisplayName: String,
    creatorEmail: String
  ): Result<CloudHousehold> = suspendRunCatching {
    val uid = requireUserId()
    val householdId = sanitizeDocId("house_$uid", "house_$uid")
    val cleanName = householdName.trim().take(80).ifBlank { "Family Kitchen" }
    val cleanDisplayName = creatorDisplayName.trim().take(60).ifBlank { "Household Creator" }
    val cleanEmail = creatorEmail.trim().take(120)
    val uniqueCode = allocateUnusedFamilyCode()

    val householdRef = db.collection("households").document(householdId)
    val codeRef = db.collection("household_codes").document(uniqueCode)
    val membershipId = "${householdId}_$uid"
    val membershipRef = db.collection("household_memberships").document(membershipId)

    try {
      val batch = db.batch()
      batch.set(
        householdRef,
        mapOf(
          "ownerId" to uid,
          "householdName" to cleanName,
          "inviteCode" to uniqueCode,
          "memberUids" to listOf(uid),
          "memberNames" to listOf(cleanDisplayName),
          "adminUids" to listOf(uid),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      batch.set(
        codeRef,
        mapOf(
          "code" to uniqueCode,
          "householdId" to householdId,
          "householdName" to cleanName,
          "ownerId" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      batch.set(
        membershipRef,
        mapOf(
          "householdId" to householdId,
          "householdName" to cleanName,
          "inviteCode" to uniqueCode,
          "ownerId" to uid,
          "userId" to uid,
          "displayName" to cleanDisplayName,
          "email" to cleanEmail,
          "role" to "Creator",
          "status" to MembershipStatus.APPROVED,
          "approvedAt" to FieldValue.serverTimestamp(),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      batch.commit().await()

      CloudHousehold(
        id = householdId,
        ownerId = uid,
        householdName = cleanName,
        inviteCode = uniqueCode,
        memberUids = listOf(uid),
        memberNames = listOf(cleanDisplayName),
        adminUids = listOf(uid)
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, householdRef.path)
      throw e
    }
  }

  /**
   * Ensures a legacy creator household has a corresponding `/household_codes/{code}` directory
   * entry and founding `'approved'` membership so new family members can request entry by code.
   */
  suspend fun ensureCreatorCodeAndFoundingMembership(
    household: CloudHousehold,
    creatorDisplayName: String,
    creatorEmail: String
  ): Result<String> = suspendRunCatching {
    val uid = requireUserId()
    if (household.ownerId != uid) return@suspendRunCatching household.inviteCode

    val normalizedCode = FamilyCodeGenerator.normalizeCode(household.inviteCode)
    val effectiveCode = if (FamilyCodeGenerator.isValidCodeFormat(normalizedCode)) {
      normalizedCode
    } else {
      allocateUnusedFamilyCode()
    }
    val cleanName = household.householdName.trim().take(80).ifBlank { "Family Kitchen" }
    val cleanDisplayName = creatorDisplayName.trim().take(60).ifBlank { "Household Creator" }
    val cleanEmail = creatorEmail.trim().take(120)

    try {
      val codeRef = db.collection("household_codes").document(effectiveCode)
      val codeSnap = codeRef.get().await()
      if (!codeSnap.exists()) {
        codeRef.set(
          mapOf(
            "code" to effectiveCode,
            "householdId" to household.id,
            "householdName" to cleanName,
            "ownerId" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      }

      if (effectiveCode != household.inviteCode) {
        db.collection("households").document(household.id).update(
          mapOf(
            "inviteCode" to effectiveCode,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      }

      val membershipId = "${household.id}_$uid"
      val membershipRef = db.collection("household_memberships").document(membershipId)
      val memSnap = membershipRef.get().await()
      if (!memSnap.exists()) {
        membershipRef.set(
          mapOf(
            "householdId" to household.id,
            "householdName" to cleanName,
            "inviteCode" to effectiveCode,
            "ownerId" to uid,
            "userId" to uid,
            "displayName" to cleanDisplayName,
            "email" to cleanEmail,
            "role" to "Creator",
            "status" to MembershipStatus.APPROVED,
            "approvedAt" to FieldValue.serverTimestamp(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      }
      effectiveCode
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "household_codes/$effectiveCode")
      throw e
    }
  }

  /**
   * Creator-only: generates a brand-new unique family code, updates the household document,
   * reserves the new code directory entry, and retires the previous code without disturbing
   * any already-approved household members.
   */
  suspend fun regenerateFamilyCode(
    householdId: String,
    oldCode: String,
    householdName: String
  ): Result<String> = suspendRunCatching {
    val uid = requireUserId()
    val newCode = allocateUnusedFamilyCode()
    val cleanName = householdName.trim().take(80).ifBlank { "Family Kitchen" }
    val normalizedOld = FamilyCodeGenerator.normalizeCode(oldCode)

    val householdRef = db.collection("households").document(householdId)
    val newCodeRef = db.collection("household_codes").document(newCode)
    val creatorMemRef = db.collection("household_memberships").document("${householdId}_$uid")

    try {
      val batch = db.batch()
      batch.set(
        newCodeRef,
        mapOf(
          "code" to newCode,
          "householdId" to householdId,
          "householdName" to cleanName,
          "ownerId" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      batch.update(
        householdRef,
        mapOf(
          "inviteCode" to newCode,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      val creatorMemExists = suspendRunCatching { creatorMemRef.get().await().exists() }.getOrDefault(false)
      if (creatorMemExists) {
        batch.update(
          creatorMemRef,
          mapOf(
            "inviteCode" to newCode,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }
      if (normalizedOld.isNotBlank() && normalizedOld != newCode && FamilyCodeGenerator.isValidCodeFormat(normalizedOld)) {
        val oldCodeRef = db.collection("household_codes").document(normalizedOld)
        val oldSnap = suspendRunCatching { oldCodeRef.get().await() }.getOrNull()
        if (oldSnap != null && oldSnap.exists() && oldSnap.getString("ownerId") == uid) {
          batch.delete(oldCodeRef)
        }
      }
      batch.commit().await()
      newCode
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "household_codes/$newCode")
      throw e
    }
  }

  /**
   * Creator-only: renames the household across `/households/{id}` and `/household_codes/{code}`.
   */
  suspend fun renameHousehold(
    householdId: String,
    currentCode: String,
    newHouseholdName: String
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val cleanName = newHouseholdName.trim().take(80).ifBlank { "Family Kitchen" }
    val normalizedCode = FamilyCodeGenerator.normalizeCode(currentCode)

    try {
      val batch = db.batch()
      batch.update(
        db.collection("households").document(householdId),
        mapOf(
          "householdName" to cleanName,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      if (FamilyCodeGenerator.isValidCodeFormat(normalizedCode)) {
        val codeRef = db.collection("household_codes").document(normalizedCode)
        val codeSnap = suspendRunCatching { codeRef.get().await() }.getOrNull()
        if (codeSnap != null && codeSnap.exists() && codeSnap.getString("ownerId") == uid) {
          batch.update(
            codeRef,
            mapOf(
              "householdName" to cleanName,
              "updatedAt" to FieldValue.serverTimestamp()
            )
          )
        }
      }
      val creatorMemRef = db.collection("household_memberships").document("${householdId}_$uid")
      val creatorMemExists = suspendRunCatching { creatorMemRef.get().await().exists() }.getOrDefault(false)
      if (creatorMemExists) {
        batch.update(
          creatorMemRef,
          mapOf(
            "householdName" to cleanName,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }
      batch.commit().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "households/$householdId")
      throw e
    }
  }

  // =========================================================================
  // 2. JOIN REQUEST BY UNIQUE CODE & CREATOR APPROVAL LIFECYCLE
  // =========================================================================

  suspend fun lookupFamilyCode(rawCode: String): Result<CloudHouseholdCode?> = suspendRunCatching {
    requireUserId()
    val normalized = FamilyCodeGenerator.normalizeCode(rawCode)
    if (!FamilyCodeGenerator.isValidCodeFormat(normalized)) {
      return@suspendRunCatching null
    }
    val docRef = db.collection("household_codes").document(normalized)
    try {
      val snap = docRef.get().await()
      if (!snap.exists()) null
      else snap.toObject(CloudHouseholdCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, docRef.path)
      throw e
    }
  }

  /**
   * Submits a `'pending'` membership request for the signed-in Google user using a unique family code.
   * Rules strictly prevent self-approval; the requester waits until the household creator approves.
   */
  suspend fun requestJoinByFamilyCode(
    rawCode: String,
    displayName: String,
    email: String,
    role: String
  ): Result<CloudHouseholdMembership> = suspendRunCatching {
    val uid = requireUserId()
    val normalized = FamilyCodeGenerator.normalizeCode(rawCode)
    if (!FamilyCodeGenerator.isValidCodeFormat(normalized)) {
      throw IllegalArgumentException("Please enter a valid family code (for example, FAM-8K4P2W).")
    }

    val codeEntry = lookupFamilyCode(normalized).getOrThrow()
      ?: throw IllegalArgumentException("No family household was found for code \"$normalized\". Double-check the code with your household creator.")

    if (codeEntry.ownerId == uid) {
      throw IllegalStateException("You are already the creator of ${codeEntry.householdName}.")
    }

    if (codeEntry.invitesLocked) {
      throw IllegalStateException("New member joins are currently paused for ${codeEntry.householdName}. Ask the Household Admin to unlock invites.")
    }

    val membershipId = "${codeEntry.householdId}_$uid"
    val memRef = db.collection("household_memberships").document(membershipId)
    val cleanDisplayName = displayName.trim().take(60).ifBlank { "Family Member" }
    val cleanEmail = email.trim().take(120)
    val cleanRole = role.trim().take(40).ifBlank { "Family Member" }

    try {
      val existingSnap = suspendRunCatching { memRef.get().await() }.getOrNull()
      if (existingSnap != null && existingSnap.exists()) {
        val existing = existingSnap.toObject(
          CloudHouseholdMembership::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )
        if (existing != null) {
          when (existing.status) {
            MembershipStatus.APPROVED -> return@suspendRunCatching existing
            MembershipStatus.PENDING -> return@suspendRunCatching existing
            MembershipStatus.DECLINED -> {
              memRef.update(
                mapOf(
                  "status" to MembershipStatus.PENDING,
                  "displayName" to cleanDisplayName,
                  "email" to cleanEmail,
                  "role" to cleanRole,
                  "inviteCode" to codeEntry.code,
                  "householdName" to codeEntry.householdName,
                  "updatedAt" to FieldValue.serverTimestamp()
                )
              ).await()
              return@suspendRunCatching existing.copy(
                status = MembershipStatus.PENDING,
                displayName = cleanDisplayName,
                email = cleanEmail,
                role = cleanRole,
                inviteCode = codeEntry.code,
                householdName = codeEntry.householdName
              )
            }
          }
        }
      }

      val payload = mapOf(
        "householdId" to codeEntry.householdId,
        "householdName" to codeEntry.householdName.take(80).ifBlank { "Family Kitchen" },
        "inviteCode" to codeEntry.code,
        "ownerId" to codeEntry.ownerId,
        "userId" to uid,
        "displayName" to cleanDisplayName,
        "email" to cleanEmail,
        "role" to cleanRole,
        "status" to MembershipStatus.PENDING,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      memRef.set(payload).await()

      CloudHouseholdMembership(
        id = membershipId,
        householdId = codeEntry.householdId,
        householdName = codeEntry.householdName,
        inviteCode = codeEntry.code,
        ownerId = codeEntry.ownerId,
        userId = uid,
        displayName = cleanDisplayName,
        email = cleanEmail,
        role = cleanRole,
        status = MembershipStatus.PENDING
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, memRef.path)
      throw e
    }
  }

  suspend fun cancelPendingJoinRequest(membershipId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docRef = db.collection("household_memberships").document(membershipId)
    try {
      docRef.delete().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      throw e
    }
  }

  /**
   * Creator-only atomic approval:
   * 1. Promotes `/household_memberships/{membershipId}` to `status = "approved"` with `approvedAt`.
   * 2. Appends applicant's `userId` and `displayName` to `/households/{householdId}`.
   * 3. Propagates updated `memberUids` onto existing shared cloud groceries so the newly approved
   *    family member immediately sees the live shopping list.
   */
  suspend fun approveMembershipRequest(
    membership: CloudHouseholdMembership,
    assignedRole: String? = null
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val householdRef = db.collection("households").document(membership.householdId)
    val memRef = db.collection("household_memberships").document(membership.id)

    try {
      val householdSnap = householdRef.get().await()
      val existingHousehold = householdSnap.toObject(
        CloudHousehold::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
      ) ?: throw IllegalStateException("Household not found.")

      if (existingHousehold.ownerId != uid) {
        throw IllegalStateException("Only the household creator can approve join requests.")
      }

      val updatedUids = (existingHousehold.memberUids + membership.userId).distinct().take(10)
      val updatedNames = (existingHousehold.memberNames + membership.displayName.trim())
        .filter { it.isNotBlank() }
        .distinct()
        .take(10)

      val memUpdate = linkedMapOf<String, Any>(
        "status" to MembershipStatus.APPROVED,
        "householdName" to existingHousehold.householdName,
        "approvedAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      val cleanAssignedRole = assignedRole?.trim()?.take(40).orEmpty()
      if (cleanAssignedRole.isNotBlank()) {
        memUpdate["role"] = cleanAssignedRole
      }

      val batch = db.batch()
      batch.update(memRef, memUpdate)
      batch.update(
        householdRef,
        mapOf(
          "memberUids" to updatedUids,
          "memberNames" to updatedNames,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      batch.commit().await()

      // Best-effort propagation of new member UID to shared household groceries & workspace subcollections
      suspendRunCatching {
        val grocerySnap = db.collection("household_groceries")
          .whereArrayContains("memberUids", uid)
          .get()
          .await()
        val matchingDocs = grocerySnap.documents.filter { it.getString("householdId") == membership.householdId }
        matchingDocs.chunked(400).forEach { chunk ->
          val groceryBatch = db.batch()
          for (doc in chunk) {
            groceryBatch.update(
              doc.reference,
              mapOf(
                "memberUids" to updatedUids,
                "updatedAt" to FieldValue.serverTimestamp()
              )
            )
          }
          groceryBatch.commit().await()
        }
      }
      suspendRunCatching {
        workspaceSyncRepo.propagateMemberUidsToSubcollections(
          householdId = membership.householdId,
          updatedMemberUids = updatedUids
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, memRef.path)
      throw e
    }
  }

  suspend fun declineMembershipRequest(membershipId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val memRef = db.collection("household_memberships").document(membershipId)
    try {
      memRef.update(
        mapOf(
          "status" to MembershipStatus.DECLINED,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, memRef.path)
      throw e
    }
  }

  /**
   * Creator-only: removes an approved non-owner member from `/households/{householdId}`
   * and deletes their membership record so they lose access immediately.
   */
  suspend fun removeApprovedMember(
    householdId: String,
    memberUid: String,
    memberName: String
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    if (memberUid == uid) {
      throw IllegalStateException("The household creator cannot be removed.")
    }
    val householdRef = db.collection("households").document(householdId)
    val memRef = db.collection("household_memberships").document("${householdId}_$memberUid")

    try {
      val snap = householdRef.get().await()
      val existing = snap.toObject(CloudHousehold::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        ?: throw IllegalStateException("Household not found.")
      if (existing.ownerId != uid) {
        throw IllegalStateException("Only the household creator can remove members.")
      }

      val remainingUids = existing.memberUids.filterNot { it == memberUid }.ifEmpty { listOf(uid) }
      val remainingNames = existing.memberNames.filterNot { it.equals(memberName, ignoreCase = true) }
        .ifEmpty { listOf("Household Creator") }
      val remainingAdmins = (listOf(uid) + existing.adminUids).filterNot { it == memberUid }.distinct().take(10)

      val batch = db.batch()
      batch.update(
        householdRef,
        mapOf(
          "memberUids" to remainingUids,
          "memberNames" to remainingNames,
          "adminUids" to remainingAdmins,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      batch.delete(memRef)
      batch.commit().await()

      // Best-effort revoke access on shared groceries & workspace subcollections
      suspendRunCatching {
        val grocerySnap = db.collection("household_groceries")
          .whereArrayContains("memberUids", uid)
          .get()
          .await()
        val matchingDocs = grocerySnap.documents.filter { it.getString("householdId") == householdId }
        matchingDocs.chunked(400).forEach { chunk ->
          val groceryBatch = db.batch()
          for (doc in chunk) {
            groceryBatch.update(
              doc.reference,
              mapOf(
                "memberUids" to remainingUids,
                "updatedAt" to FieldValue.serverTimestamp()
              )
            )
          }
          groceryBatch.commit().await()
        }
      }
      suspendRunCatching {
        workspaceSyncRepo.propagateMemberUidsToSubcollections(
          householdId = householdId,
          updatedMemberUids = remainingUids
        )
      }
      suspendRunCatching {
        workspaceSyncRepo.deleteProfile(householdId, "user_${memberUid.take(20)}")
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, householdRef.path)
      throw e
    }
  }

  /**
   * Founding Creator-only: updates promoted Co-Admin UIDs on `/households/{householdId}`.
   */
  suspend fun updateHouseholdAdmins(
    householdId: String,
    adminUids: List<String>,
    ownerUid: String
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    if (uid != ownerUid) {
      throw IllegalStateException("Only the founding household creator can promote or demote Co-Admins.")
    }
    val cleanAdmins = (listOf(ownerUid) + adminUids).filter { it.isNotBlank() }.distinct().take(10)
    val householdRef = db.collection("households").document(householdId)
    try {
      householdRef.update(
        mapOf(
          "adminUids" to cleanAdmins,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, householdRef.path)
      throw e
    }
  }

  /**
   * Founding Creator-only: pauses or resumes incoming join requests by setting `invitesLocked`
   * on both `/households/{householdId}` and `/household_codes/{code}` so Firestore rules reject
   * join attempts server-side while paused.
   */
  suspend fun setHouseholdInvitesLocked(
    householdId: String,
    currentCode: String,
    locked: Boolean
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val normalizedCode = FamilyCodeGenerator.normalizeCode(currentCode)
    val householdRef = db.collection("households").document(householdId)
    try {
      val batch = db.batch()
      batch.update(
        householdRef,
        mapOf(
          "invitesLocked" to locked,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      if (FamilyCodeGenerator.isValidCodeFormat(normalizedCode)) {
        val codeRef = db.collection("household_codes").document(normalizedCode)
        val codeSnap = suspendRunCatching { codeRef.get().await() }.getOrNull()
        if (codeSnap != null && codeSnap.exists() && codeSnap.getString("ownerId") == uid) {
          batch.update(
            codeRef,
            mapOf(
              "invitesLocked" to locked,
              "updatedAt" to FieldValue.serverTimestamp()
            )
          )
        }
      }
      batch.commit().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, householdRef.path)
      throw e
    }
  }

  /**
   * Founding Creator-only safeguarded ownership handover:
   * Transfers `ownerId` to an existing approved household member while retaining the previous
   * owner inside `adminUids` as a Co-Admin, and updates `/household_codes/{code}` and
   * `/household_memberships` records atomically.
   */
  suspend fun transferHouseholdOwnership(
    householdId: String,
    currentCode: String,
    newOwnerUid: String
  ): Result<Unit> = suspendRunCatching {
    val currentOwnerUid = requireUserId()
    val cleanTargetUid = newOwnerUid.trim()
    if (cleanTargetUid.isBlank() || cleanTargetUid == currentOwnerUid) {
      throw IllegalArgumentException("Select another cloud-linked household member to transfer ownership.")
    }
    val householdRef = db.collection("households").document(householdId)
    val normalizedCode = FamilyCodeGenerator.normalizeCode(currentCode)
    try {
      val householdSnap = householdRef.get().await()
      val existing = householdSnap.toObject(
        CloudHousehold::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
      ) ?: throw IllegalStateException("Household not found.")
      if (existing.ownerId != currentOwnerUid) {
        throw IllegalStateException("Only the Founding Creator can transfer household ownership.")
      }
      if (cleanTargetUid !in existing.memberUids) {
        throw IllegalArgumentException("The selected member must be an approved cloud member of this household.")
      }

      val nextAdminUids = (listOf(cleanTargetUid, currentOwnerUid) + existing.adminUids)
        .filter { it.isNotBlank() && it in existing.memberUids }
        .distinct()
        .take(10)

      val membershipsSnap = suspendRunCatching {
        db.collection("household_memberships")
          .whereEqualTo("ownerId", currentOwnerUid)
          .get()
          .await()
      }.getOrNull()

      val batch = db.batch()
      batch.update(
        householdRef,
        mapOf(
          "ownerId" to cleanTargetUid,
          "adminUids" to nextAdminUids,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      if (FamilyCodeGenerator.isValidCodeFormat(normalizedCode)) {
        val codeRef = db.collection("household_codes").document(normalizedCode)
        val codeSnap = suspendRunCatching { codeRef.get().await() }.getOrNull()
        if (codeSnap != null && codeSnap.exists() && codeSnap.getString("ownerId") == currentOwnerUid) {
          batch.update(
            codeRef,
            mapOf(
              "ownerId" to cleanTargetUid,
              "updatedAt" to FieldValue.serverTimestamp()
            )
          )
        }
      }
      membershipsSnap?.documents
        ?.filter { it.getString("householdId") == householdId }
        ?.forEach { doc ->
          val docUserId = doc.getString("userId").orEmpty()
          val updatedRole = when (docUserId) {
            cleanTargetUid -> "Creator"
            currentOwnerUid -> "Co-Admin"
            else -> doc.getString("role").orEmpty().ifBlank { "Family Member" }
          }
          batch.update(
            doc.reference,
            mapOf(
              "ownerId" to cleanTargetUid,
              "role" to updatedRole,
              "updatedAt" to FieldValue.serverTimestamp()
            )
          )
        }
      batch.commit().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, householdRef.path)
      throw e
    }
  }

  // =========================================================================
  // 3. QUERIES & REAL-TIME LISTENERS (AUTH-GATED, 1:1 RULE ALIGNED)
  // =========================================================================

  suspend fun getUserHousehold(): Result<CloudHousehold?> = suspendRunCatching {
    val uid = requireUserId()
    val path = "households"
    try {
      val snap = db.collection(path)
        .whereArrayContains("memberUids", uid)
        .limit(1)
        .get()
        .await()
      snap.documents.firstOrNull()
        ?.toObject(CloudHousehold::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      throw e
    }
  }

  suspend fun getHouseholdById(householdId: String): Result<CloudHousehold?> = suspendRunCatching {
    requireUserId()
    val docRef = db.collection("households").document(householdId)
    try {
      val snap = docRef.get().await()
      if (!snap.exists()) null
      else snap.toObject(CloudHousehold::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, docRef.path)
      throw e
    }
  }

  suspend fun getUserMemberships(): Result<List<CloudHouseholdMembership>> = suspendRunCatching {
    val uid = requireUserId()
    val path = "household_memberships"
    try {
      val snap = db.collection(path)
        .whereEqualTo("userId", uid)
        .get()
        .await()
      snap.toObjects(CloudHouseholdMembership::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      throw e
    }
  }

  /**
   * Real-time stream of the signed-in user's own membership records (used to auto-unlock the
   * Waiting-for-Approval screen the instant the household creator taps Approve).
   */
  fun observeUserMemberships(): Flow<List<CloudHouseholdMembership>> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    val path = "household_memberships"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(CloudHouseholdMembership::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

  /**
   * Real-time stream of all membership records (pending, approved, declined) for households
   * owned by the signed-in creator — drives the Live Alert Banner and Profiles Requests Inbox.
   */
  fun observeCreatorHouseholdMemberships(householdId: String): Flow<List<CloudHouseholdMembership>> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    val path = "household_memberships"
    emitAll(
      db.collection(path)
        .whereEqualTo("ownerId", uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(CloudHouseholdMembership::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { it.householdId == householdId }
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

  /**
   * Real-time stream of the shared household document for any approved member, keeping household
   * name, unique code, and approved member roster live across every family member's device.
   */
  fun observeHouseholdById(householdId: String): Flow<CloudHousehold?> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    if (householdId.isBlank()) return@flow
    val docRef = db.collection("households").document(householdId)
    emitAll(
      docRef.snapshots()
        .map { snap ->
          if (!snap.exists()) null
          else snap.toObject(CloudHousehold::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
          }
          throw error
        }
    )
  }

  // =========================================================================
  // 4. SHARED HOUSEHOLD GROCERIES & ACCOUNT DELETION
  // =========================================================================

  private fun groceryMutableFields(
    item: GroceryItem,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "name" to item.name.trim().take(120).ifBlank { "Item" },
    "category" to item.category.name,
    "quantity" to item.quantity.coerceAtLeast(0.0),
    "unit" to item.unit.trim().take(30).ifBlank { "items" },
    "estimatedCostCents" to item.estimatedCostCents.coerceAtLeast(0).toLong(),
    "restockReason" to item.restockReason.name,
    "currentStockSnapshot" to item.currentStockSnapshot,
    "minStockSnapshot" to item.minStockSnapshot,
    "storageLocationName" to item.storageLocationName.take(100),
    "itemPhotoUri" to item.itemPhotoUri.take(500),
    "isPurchased" to item.isPurchased,
    "addedByMemberName" to item.addedByMemberName.trim().take(60).ifBlank { "Family" },
    "assignedMemberId" to (item.assignedMemberId ?: "").take(80),
    "assignedMemberName" to item.assignedMemberName.take(60),
    "purchasedByMemberName" to item.purchasedByMemberName.take(60),
    "createdByMemberId" to item.createdByMemberId.trim().take(128),
    "createdByName" to item.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  suspend fun createGroceryItem(
    item: GroceryItem,
    householdId: String = "default_household",
    coMemberUids: List<String> = emptyList()
  ): Result<String> = suspendRunCatching {
    val uid = requireUserId()
    val cleanDocId = item.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100).ifBlank {
      db.collection("household_groceries").document().id
    }
    val docRef = db.collection("household_groceries").document(cleanDocId)
    val path = docRef.path
    val memberUids = (listOf(uid) + coMemberUids).filter { it.isNotBlank() }.distinct().take(10)
    val mutableFields = groceryMutableFields(item, memberUids)
    val createPayload = mutableFields + mapOf(
      "userId" to uid,
      "householdId" to householdId.take(120).ifBlank { "default_household" },
      "createdAt" to FieldValue.serverTimestamp()
    )

    val likelyExists = knownGroceryPaths.contains(path) ||
      suspendRunCatching { docRef.get(Source.CACHE).await().exists() }.getOrDefault(false)

    if (likelyExists) {
      try {
        docRef.update(mutableFields).await()
        knownGroceryPaths.add(path)
        return@suspendRunCatching cleanDocId
      } catch (e: CancellationException) {
        throw e
      } catch (e: FirebaseFirestoreException) {
        if (e.code != FirebaseFirestoreException.Code.NOT_FOUND) {
          handleFirestoreError(e, OperationType.UPDATE, path)
          throw e
        }
        knownGroceryPaths.remove(path)
      }
    }

    try {
      docRef.set(createPayload).await()
      knownGroceryPaths.add(path)
      cleanDocId
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseFirestoreException) {
      if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
        try {
          docRef.update(mutableFields).await()
          knownGroceryPaths.add(path)
          return@suspendRunCatching cleanDocId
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

  suspend fun syncGroceriesSnapshotToCloud(
    items: List<GroceryItem>,
    householdId: String,
    coMemberUids: List<String>,
    deleteMissingRemote: Boolean = false
  ): Result<Unit> = suspendRunCatching {
    val uid = requireUserId()
    val memberUids = (listOf(uid) + coMemberUids).filter { it.isNotBlank() }.distinct().take(10)
    val cleanHouseholdId = householdId.take(120).ifBlank { "default_household" }
    try {
      val existingSnap = db.collection("household_groceries")
        .whereArrayContains("memberUids", uid)
        .get()
        .await()
      val existingIds = existingSnap.documents
        .filter { it.getString("householdId") == cleanHouseholdId }
        .map { doc ->
          knownGroceryPaths.add(doc.reference.path)
          doc.id
        }
        .toSet()

      val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
      val targetIds = HashSet<String>()
      for (item in items) {
        val docId = item.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
          .ifBlank { db.collection("household_groceries").document().id }
        targetIds.add(docId)
        val ref = db.collection("household_groceries").document(docId)
        knownGroceryPaths.add(ref.path)
        val mutableFields = groceryMutableFields(item, memberUids)
        if (docId in existingIds) {
          ops.add { batch -> batch.update(ref, mutableFields) }
        } else {
          val createPayload = mutableFields + mapOf(
            "userId" to uid,
            "householdId" to cleanHouseholdId,
            "createdAt" to FieldValue.serverTimestamp()
          )
          ops.add { batch -> batch.set(ref, createPayload) }
        }
      }
      if (deleteMissingRemote) {
        for (staleId in existingIds - targetIds) {
          val ref = db.collection("household_groceries").document(staleId)
          knownGroceryPaths.remove(ref.path)
          ops.add { batch -> batch.delete(ref) }
        }
      }
      ops.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { op -> op(batch) }
        batch.commit().await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "household_groceries")
      throw e
    }
  }

  suspend fun getGroceryItemById(itemId: String): Result<CloudHouseholdGrocery> = suspendRunCatching {
    val docRef = db.collection("household_groceries").document(itemId)
    try {
      val snap = docRef.get().await()
      snap.toObject(CloudHouseholdGrocery::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        ?: throw NoSuchElementException("Grocery item $itemId not found")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, docRef.path)
      throw e
    }
  }

  suspend fun getHouseholdGroceries(): Result<List<CloudHouseholdGrocery>> = suspendRunCatching {
    val uid = requireUserId()
    val path = "household_groceries"
    try {
      val snap = db.collection(path)
        .whereArrayContains("memberUids", uid)
        .get()
        .await()
      snap.documents.forEach { knownGroceryPaths.add(it.reference.path) }
      snap.toObjects(CloudHouseholdGrocery::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      throw e
    }
  }

  fun observeHouseholdGroceries(householdIdFilter: String? = null): Flow<List<CloudHouseholdGrocery>> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    val path = "household_groceries"
    emitAll(
      db.collection(path)
        .whereArrayContains("memberUids", uid)
        .snapshots()
        .map { snapshot ->
          snapshot.documents.forEach { knownGroceryPaths.add(it.reference.path) }
          val items = snapshot.toObjects(
            CloudHouseholdGrocery::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
          if (!householdIdFilter.isNullOrBlank()) {
            items.filter { it.householdId == householdIdFilter }
          } else {
            items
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

  suspend fun updateGroceryPurchasedStatus(
    itemId: String,
    isPurchased: Boolean,
    purchasedByMemberName: String
  ): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docRef = db.collection("household_groceries").document(itemId)
    try {
      docRef.update(
        mapOf(
          "isPurchased" to isPurchased,
          "purchasedByMemberName" to purchasedByMemberName.take(60),
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      throw e
    }
  }

  suspend fun updateGroceryAssignment(
    itemId: String,
    assignedMemberId: String,
    assignedMemberName: String
  ): Result<Unit> = suspendRunCatching {
    requireUserId()
    val docRef = db.collection("household_groceries").document(itemId)
    try {
      docRef.update(
        mapOf(
          "assignedMemberId" to assignedMemberId.take(80),
          "assignedMemberName" to assignedMemberName.take(60),
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      throw e
    }
  }

  suspend fun deleteGroceryItem(itemId: String): Result<Unit> = suspendRunCatching {
    requireUserId()
    val cleanDocId = itemId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
    val docRef = db.collection("household_groceries").document(cleanDocId)
    try {
      docRef.delete().await()
      knownGroceryPaths.remove(docRef.path)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      throw e
    }
  }

  /**
   * Purges shared grocery documents for this household during Admin Kitchen reset (all household
   * groceries if [isAdmin]) or personal reset ([userId == uid] only).
   */
  suspend fun purgeHouseholdGroceriesForReset(
    householdId: String,
    isAdmin: Boolean
  ): Result<Int> = suspendRunCatching {
    val uid = requireUserId()
    val path = "household_groceries"
    try {
      val snap = db.collection(path)
        .whereArrayContains("memberUids", uid)
        .get()
        .await()
      val targets = snap.documents.filter { doc ->
        doc.getString("householdId") == householdId &&
          (isAdmin || doc.getString("userId") == uid)
      }
      targets.chunked(400).forEach { chunk ->
        val batch = db.batch()
        for (doc in chunk) {
          knownGroceryPaths.remove(doc.reference.path)
          batch.delete(doc.reference)
        }
        batch.commit().await()
      }
      targets.size
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      throw e
    }
  }

  /**
   * Deletes all cloud household documents, unique family codes, memberships, and synced grocery items
   * owned by the signed-in user to comply with Google Play's User Data & Account Deletion requirements.
   */
  suspend fun deleteAllUserCloudData(): Result<Int> = suspendRunCatching {
    val uid = requireUserId()
    var deletedCount = 0
    try {
      val groceriesSnap = db.collection("household_groceries")
        .whereEqualTo("userId", uid)
        .get()
        .await()
      for (doc in groceriesSnap.documents) {
        doc.reference.delete().await()
        deletedCount++
      }

      val ownedMemberships = db.collection("household_memberships")
        .whereEqualTo("ownerId", uid)
        .get()
        .await()
      for (doc in ownedMemberships.documents) {
        doc.reference.delete().await()
        deletedCount++
      }

      val ownPendingMemberships = db.collection("household_memberships")
        .whereEqualTo("userId", uid)
        .get()
        .await()
      for (doc in ownPendingMemberships.documents) {
        if (doc.getString("status") == MembershipStatus.PENDING) {
          doc.reference.delete().await()
          deletedCount++
        }
      }

      val householdsSnap = db.collection("households")
        .whereEqualTo("ownerId", uid)
        .get()
        .await()
      for (doc in householdsSnap.documents) {
        val purged = workspaceSyncRepo.purgeHouseholdSubcollections(doc.id).getOrDefault(0)
        deletedCount += purged
        val code = doc.getString("inviteCode").orEmpty()
        if (FamilyCodeGenerator.isValidCodeFormat(code)) {
          suspendRunCatching { db.collection("household_codes").document(code).delete().await() }
        }
        doc.reference.delete().await()
        deletedCount++
      }
      deletedCount
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "households/$uid")
      throw e
    }
  }
}
