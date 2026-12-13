package com.example.familyos.data.repository

import androidx.room.withTransaction
import com.example.familyos.data.local.LocalAccountEntity
import com.example.familyos.data.local.toEntity
import com.example.familyos.domain.LocalAccountSummary
import com.example.familyos.domain.LocalPasswordHasher
import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.RelationshipInteractionLog
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.RelationshipSyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Salted PBKDF2 local account authentication and multi-table relationship persistence
 * helpers for [MealPlanningRepository].
 */
internal suspend fun MealPlanningRepository.performCreateLocalAccount(
  displayName: String,
  username: String,
  password: String,
  confirmPassword: String,
  role: String = "Member",
  requestedAdmin: Boolean = false,
  allowAdminGrant: Boolean = false,
  avatarPhotoUri: String = ""
): Result<LocalAccountSummary> = withContext(Dispatchers.IO) {
  val normalizedResult = LocalPasswordHasher.validateRegistration(
    displayName = displayName,
    username = username,
    password = password,
    confirmPassword = confirmPassword
  )
  if (normalizedResult.isFailure) {
    return@withContext Result.failure(
      normalizedResult.exceptionOrNull() ?: IllegalArgumentException("Invalid account details.")
    )
  }
  val normalizedUsername = normalizedResult.getOrThrow()
  val cleanDisplayName = displayName.trim().take(60)
  val cleanRole = role.trim().take(40).ifBlank { "Member" }
  val cleanAvatarUri = avatarPhotoUri.trim()
  val hash = LocalPasswordHasher.createSaltedHash(password)

  suspendRunCatching {
    database.withTransaction {
      val existing = householdSuiteDao.getLocalAccountByUsername(normalizedUsername)
      if (existing != null) {
        throw IllegalStateException("Username '@${username.trim()}' is already taken.")
      }
      val existingCount = householdSuiteDao.getLocalAccountCount()
      val grantAdmin = requestedAdmin && (existingCount == 0 || allowAdminGrant)
      val now = System.currentTimeMillis()
      val accountId = "loc_${now}_${UUID.randomUUID().toString().take(8)}"

      val existingMembers = familyMemberDao.getAllMembers().first()
      val matchingMember = existingMembers.firstOrNull {
        it.name.equals(cleanDisplayName, ignoreCase = true)
      }
      val linkedMemberId = matchingMember?.id ?: "mem_${UUID.randomUUID().toString().take(8)}"
      if (matchingMember == null) {
        val palette = listOf("#4A66F5", "#10B981", "#F59E0B", "#EC4899", "#8B5CF6", "#06B6D4")
        val color = palette[existingMembers.size % palette.size]
        familyMemberDao.insertMember(
          FamilyMember(
            id = linkedMemberId,
            name = cleanDisplayName,
            role = if (grantAdmin) "Parent / Admin" else cleanRole,
            avatarColorHex = color,
            portionMultiplier = 1.0,
            avatarPhotoUri = cleanAvatarUri
          ).toEntity()
        )
      } else if (cleanAvatarUri.isNotBlank()) {
        familyMemberDao.updateMemberAvatar(linkedMemberId, cleanAvatarUri)
      }

      val resolvedAvatarUri = cleanAvatarUri.ifBlank { matchingMember?.avatarPhotoUri.orEmpty() }
      val entity = LocalAccountEntity(
        id = accountId,
        usernameNormalized = normalizedUsername,
        usernameDisplay = username.trim().take(32),
        displayName = cleanDisplayName,
        role = if (grantAdmin) "Parent / Admin" else cleanRole,
        isAdmin = grantAdmin,
        linkedMemberId = linkedMemberId,
        passwordSaltHex = hash.saltHex,
        passwordHashHex = hash.hashHex,
        createdAtMillis = now,
        lastSignedInMillis = now,
        avatarPhotoUri = resolvedAvatarUri
      )
      householdSuiteDao.upsertLocalAccount(entity)
      entity.toSummary()
    }
  }
}

internal suspend fun MealPlanningRepository.performAuthenticateLocalAccount(
  username: String,
  password: String
): Result<LocalAccountSummary> = withContext(Dispatchers.IO) {
  val normalizedResult = LocalPasswordHasher.validateSignIn(
    username = username,
    password = password
  )
  if (normalizedResult.isFailure) {
    return@withContext Result.failure(
      normalizedResult.exceptionOrNull() ?: IllegalArgumentException("Invalid credentials.")
    )
  }
  val normalized = normalizedResult.getOrThrow()
  val entity = householdSuiteDao.getLocalAccountByUsername(normalized)
    ?: return@withContext Result.failure(IllegalArgumentException("Incorrect username or password."))
  val valid = LocalPasswordHasher.verifyPassword(
    password = password,
    saltHex = entity.passwordSaltHex,
    expectedHashHex = entity.passwordHashHex
  )
  if (!valid) {
    return@withContext Result.failure(IllegalArgumentException("Incorrect username or password."))
  }
  val now = System.currentTimeMillis()
  householdSuiteDao.updateLocalAccountLastSignedIn(entity.id, now)
  Result.success(entity.copy(lastSignedInMillis = now).toSummary())
}

internal suspend fun MealPlanningRepository.performUpdateLocalAccountAvatar(
  accountId: String,
  avatarPhotoUri: String
): Result<LocalAccountSummary> = withContext(Dispatchers.IO) {
  val cleanUri = avatarPhotoUri.trim()
  suspendRunCatching {
    database.withTransaction {
      val existing = householdSuiteDao.getLocalAccountById(accountId)
        ?: throw IllegalArgumentException("Local account not found.")
      householdSuiteDao.updateLocalAccountAvatar(accountId, cleanUri)
      if (existing.linkedMemberId.isNotBlank()) {
        familyMemberDao.updateMemberAvatar(existing.linkedMemberId, cleanUri)
      }
      existing.copy(avatarPhotoUri = cleanUri).toSummary()
    }
  }
}

internal fun LocalAccountEntity.toSummary(): LocalAccountSummary =
  LocalAccountSummary(
    id = id,
    username = usernameDisplay,
    displayName = displayName,
    role = role,
    isAdmin = isAdmin,
    linkedMemberId = linkedMemberId,
    createdAtMillis = createdAtMillis,
    lastSignedInMillis = lastSignedInMillis,
    avatarPhotoUri = avatarPhotoUri
  )

internal suspend fun MealPlanningRepository.performSaveRelationshipPeopleAndContacts(
  people: List<RelationshipPerson>,
  contacts: List<ExternalContact>
) = withContext(Dispatchers.IO) {
  val now = System.currentTimeMillis()
  val updatedPeople = people.map {
    it.copy(updatedAt = now, syncStatus = RelationshipSyncStatus.PENDING_SYNC)
  }
  val updatedContacts = contacts.map {
    it.copy(updatedAt = now, syncStatus = RelationshipSyncStatus.PENDING_SYNC)
  }
  database.withTransaction {
    if (updatedPeople.isNotEmpty()) {
      relationshipDao.upsertPeople(updatedPeople.map { it.toEntity() })
      updatedPeople.forEach {
        enqueueLocalSyncMutation("RELATIONSHIP_PERSON", it.id, "UPSERT", buildSyncPayloadJson("id" to it.id))
      }
    }
    if (updatedContacts.isNotEmpty()) {
      relationshipDao.upsertExternalContacts(updatedContacts.map { it.toEntity() })
      updatedContacts.forEach {
        enqueueLocalSyncMutation("EXTERNAL_CONTACT", it.id, "UPSERT", buildSyncPayloadJson("id" to it.id))
      }
    }
  }
}

internal suspend fun MealPlanningRepository.performSoftDeleteRelationshipPerson(id: String): List<String> =
  withContext(Dispatchers.IO) {
    val now = System.currentTimeMillis()
    var affectedLinkIds = emptyList<String>()
    database.withTransaction {
      affectedLinkIds = relationshipDao.getActiveLinkIdsForPerson(id)
      relationshipDao.softDeletePerson(
        id = id,
        updatedAt = now,
        syncStatus = RelationshipSyncStatus.PENDING_SYNC.name
      )
      relationshipDao.softDeleteLinksForPerson(
        personId = id,
        updatedAt = now,
        syncStatus = RelationshipSyncStatus.PENDING_SYNC.name
      )
      enqueueLocalSyncMutation("RELATIONSHIP_PERSON", id, "DELETE", buildSyncPayloadJson("id" to id))
      affectedLinkIds.forEach { linkId ->
        enqueueLocalSyncMutation("RELATIONSHIP_LINK", linkId, "DELETE", buildSyncPayloadJson("id" to linkId))
      }
    }
    affectedLinkIds
  }

internal suspend fun MealPlanningRepository.performSaveRelationshipInteraction(
  log: RelationshipInteractionLog
) = withContext(Dispatchers.IO) {
  val now = System.currentTimeMillis()
  val updated = log.copy(updatedAt = now, syncStatus = RelationshipSyncStatus.PENDING_SYNC)
  database.withTransaction {
    relationshipDao.upsertInteraction(updated.toEntity())
    enqueueLocalSyncMutation("RELATIONSHIP_INTERACTION", updated.id, "UPSERT", buildSyncPayloadJson("id" to updated.id))
    if (updated.personId.isNotBlank()) {
      relationshipDao.updatePersonLastContacted(
        id = updated.personId,
        timestampMillis = updated.interactionTimestamp,
        updatedAt = now,
        syncStatus = RelationshipSyncStatus.PENDING_SYNC.name
      )
      enqueueLocalSyncMutation("RELATIONSHIP_PERSON", updated.personId, "UPSERT", buildSyncPayloadJson("id" to updated.personId))
    }
    if (updated.externalContactId.isNotBlank()) {
      relationshipDao.updateExternalContactAfterInteraction(
        id = updated.externalContactId,
        timestampMillis = updated.interactionTimestamp,
        followUpDateString = updated.followUpDateString.trim(),
        updatedAt = now,
        syncStatus = RelationshipSyncStatus.PENDING_SYNC.name
      )
      enqueueLocalSyncMutation("EXTERNAL_CONTACT", updated.externalContactId, "UPSERT", buildSyncPayloadJson("id" to updated.externalContactId))
    }
  }
}
