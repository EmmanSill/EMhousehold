package com.example.familyos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RelationshipDao {

  // --- Relationship People ---
  @Query("SELECT * FROM relationship_people WHERE isDeleted = 0 ORDER BY category ASC, generationOffset ASC, fullName ASC")
  fun observeActivePeople(): Flow<List<RelationshipPersonEntity>>

  @Query("SELECT * FROM relationship_people ORDER BY id ASC")
  suspend fun getAllPeopleRawOnce(): List<RelationshipPersonEntity>

  @Query("SELECT * FROM relationship_people WHERE isDeleted = 0 ORDER BY fullName ASC")
  suspend fun getActivePeopleOnce(): List<RelationshipPersonEntity>

  @Query("SELECT * FROM relationship_people WHERE id = :id LIMIT 1")
  suspend fun getPersonById(id: String): RelationshipPersonEntity?

  @Query("SELECT COUNT(*) FROM relationship_people")
  suspend fun getTotalPeopleCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPerson(entity: RelationshipPersonEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPeople(entities: List<RelationshipPersonEntity>)

  @Query("UPDATE relationship_people SET lastContactedAt = :timestampMillis, updatedAt = :updatedAt, syncStatus = :syncStatus WHERE id = :id")
  suspend fun updatePersonLastContacted(
    id: String,
    timestampMillis: Long,
    updatedAt: Long,
    syncStatus: String
  )

  @Query("UPDATE relationship_people SET isDeleted = 1, updatedAt = :updatedAt, syncStatus = :syncStatus WHERE id = :id")
  suspend fun softDeletePerson(id: String, updatedAt: Long, syncStatus: String)

  @Query("DELETE FROM relationship_people WHERE id = :id")
  suspend fun hardDeletePerson(id: String)

  @Query("DELETE FROM relationship_people")
  suspend fun clearPeople()

  // --- Relationship Links (Family Tree Graph Edges) ---
  @Query("SELECT * FROM relationship_links WHERE isDeleted = 0 ORDER BY createdAt ASC")
  fun observeActiveLinks(): Flow<List<RelationshipLinkEntity>>

  @Query("SELECT * FROM relationship_links ORDER BY id ASC")
  suspend fun getAllLinksRawOnce(): List<RelationshipLinkEntity>

  @Query("SELECT * FROM relationship_links WHERE isDeleted = 0 ORDER BY createdAt ASC")
  suspend fun getActiveLinksOnce(): List<RelationshipLinkEntity>

  @Query("SELECT * FROM relationship_links WHERE id = :id LIMIT 1")
  suspend fun getLinkById(id: String): RelationshipLinkEntity?

  @Query("SELECT COUNT(*) FROM relationship_links")
  suspend fun getTotalLinksCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLink(entity: RelationshipLinkEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLinks(entities: List<RelationshipLinkEntity>)

  @Query("UPDATE relationship_links SET isDeleted = 1, updatedAt = :updatedAt, syncStatus = :syncStatus WHERE id = :id")
  suspend fun softDeleteLink(id: String, updatedAt: Long, syncStatus: String)

  @Query("SELECT id FROM relationship_links WHERE isDeleted = 0 AND (sourceId = :personId OR targetId = :personId)")
  suspend fun getActiveLinkIdsForPerson(personId: String): List<String>

  @Query("UPDATE relationship_links SET isDeleted = 1, updatedAt = :updatedAt, syncStatus = :syncStatus WHERE sourceId = :personId OR targetId = :personId")
  suspend fun softDeleteLinksForPerson(personId: String, updatedAt: Long, syncStatus: String)

  @Query("DELETE FROM relationship_links WHERE id = :id")
  suspend fun hardDeleteLink(id: String)

  @Query("DELETE FROM relationship_links")
  suspend fun clearLinks()

  // --- Relationship Interaction Logs ---
  @Query("SELECT * FROM relationship_interaction_logs WHERE isDeleted = 0 ORDER BY interactionTimestamp DESC")
  fun observeActiveInteractions(): Flow<List<RelationshipInteractionLogEntity>>

  @Query("SELECT * FROM relationship_interaction_logs ORDER BY id ASC")
  suspend fun getAllInteractionsRawOnce(): List<RelationshipInteractionLogEntity>

  @Query("SELECT * FROM relationship_interaction_logs WHERE isDeleted = 0 ORDER BY interactionTimestamp DESC")
  suspend fun getActiveInteractionsOnce(): List<RelationshipInteractionLogEntity>

  @Query("SELECT * FROM relationship_interaction_logs WHERE id = :id LIMIT 1")
  suspend fun getInteractionById(id: String): RelationshipInteractionLogEntity?

  @Query("SELECT COUNT(*) FROM relationship_interaction_logs")
  suspend fun getTotalInteractionsCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertInteraction(entity: RelationshipInteractionLogEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertInteractions(entities: List<RelationshipInteractionLogEntity>)

  @Query("UPDATE relationship_interaction_logs SET isDeleted = 1, updatedAt = :updatedAt, syncStatus = :syncStatus WHERE id = :id")
  suspend fun softDeleteInteraction(id: String, updatedAt: Long, syncStatus: String)

  @Query("DELETE FROM relationship_interaction_logs WHERE id = :id")
  suspend fun hardDeleteInteraction(id: String)

  @Query("DELETE FROM relationship_interaction_logs")
  suspend fun clearInteractions()

  // --- Relationship Milestones ---
  @Query("SELECT * FROM relationship_milestones WHERE isDeleted = 0 ORDER BY dateString ASC, title ASC")
  fun observeActiveMilestones(): Flow<List<RelationshipMilestoneEntity>>

  @Query("SELECT * FROM relationship_milestones ORDER BY id ASC")
  suspend fun getAllMilestonesRawOnce(): List<RelationshipMilestoneEntity>

  @Query("SELECT * FROM relationship_milestones WHERE isDeleted = 0 ORDER BY dateString ASC")
  suspend fun getActiveMilestonesOnce(): List<RelationshipMilestoneEntity>

  @Query("SELECT * FROM relationship_milestones WHERE id = :id LIMIT 1")
  suspend fun getMilestoneById(id: String): RelationshipMilestoneEntity?

  @Query("SELECT COUNT(*) FROM relationship_milestones")
  suspend fun getTotalMilestonesCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMilestone(entity: RelationshipMilestoneEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMilestones(entities: List<RelationshipMilestoneEntity>)

  @Query("UPDATE relationship_milestones SET isDeleted = 1, updatedAt = :updatedAt, syncStatus = :syncStatus WHERE id = :id")
  suspend fun softDeleteMilestone(id: String, updatedAt: Long, syncStatus: String)

  @Query("DELETE FROM relationship_milestones WHERE id = :id")
  suspend fun hardDeleteMilestone(id: String)

  @Query("DELETE FROM relationship_milestones")
  suspend fun clearMilestones()

  // --- External Network CRM Contacts ---
  @Query("SELECT * FROM external_contacts WHERE isDeleted = 0 ORDER BY isEmergencyContact DESC, fullName ASC")
  fun observeActiveExternalContacts(): Flow<List<ExternalContactEntity>>

  @Query("SELECT * FROM external_contacts ORDER BY id ASC")
  suspend fun getAllExternalContactsRawOnce(): List<ExternalContactEntity>

  @Query("SELECT * FROM external_contacts WHERE isDeleted = 0 ORDER BY fullName ASC")
  suspend fun getActiveExternalContactsOnce(): List<ExternalContactEntity>

  @Query("SELECT * FROM external_contacts WHERE id = :id LIMIT 1")
  suspend fun getExternalContactById(id: String): ExternalContactEntity?

  @Query("SELECT COUNT(*) FROM external_contacts")
  suspend fun getTotalExternalContactsCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertExternalContact(entity: ExternalContactEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertExternalContacts(entities: List<ExternalContactEntity>)

  @Query("UPDATE external_contacts SET lastContactedAt = :timestampMillis, updatedAt = :updatedAt, syncStatus = :syncStatus WHERE id = :id")
  suspend fun updateExternalContactLastContacted(
    id: String,
    timestampMillis: Long,
    updatedAt: Long,
    syncStatus: String
  )

  @Query(
    """
    UPDATE external_contacts
    SET lastContactedAt = :timestampMillis,
        nextFollowUpDateString = CASE WHEN :followUpDateString != '' THEN :followUpDateString ELSE nextFollowUpDateString END,
        updatedAt = :updatedAt,
        syncStatus = :syncStatus
    WHERE id = :id
    """
  )
  suspend fun updateExternalContactAfterInteraction(
    id: String,
    timestampMillis: Long,
    followUpDateString: String,
    updatedAt: Long,
    syncStatus: String
  )

  @Query("UPDATE external_contacts SET isDeleted = 1, updatedAt = :updatedAt, syncStatus = :syncStatus WHERE id = :id")
  suspend fun softDeleteExternalContact(id: String, updatedAt: Long, syncStatus: String)

  @Query("DELETE FROM external_contacts WHERE id = :id")
  suspend fun hardDeleteExternalContact(id: String)

  @Query("DELETE FROM external_contacts")
  suspend fun clearExternalContacts()
}
