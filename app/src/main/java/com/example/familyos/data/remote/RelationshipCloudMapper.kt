package com.example.familyos.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue

object RelationshipCloudPayloadMapper {

  private fun computeVisibleToUids(
    isPrivate: Boolean,
    ownerUid: String,
    memberUids: List<String>
  ): List<String> = if (isPrivate) listOf(ownerUid) else memberUids

  fun personMutableFields(
    person: com.example.familyos.model.RelationshipPerson,
    ownerUid: String,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "visibleToUids" to computeVisibleToUids(person.isPrivate, ownerUid, memberUids),
    "linkedFamilyMemberId" to person.linkedFamilyMemberId.trim().take(128),
    "fullName" to person.fullName.trim().take(120).ifBlank { "Family Member" },
    "nickname" to person.nickname.trim().take(80),
    "roleOrTitle" to person.roleOrTitle.trim().take(80),
    "category" to person.category.name,
    "generationOffset" to person.generationOffset.coerceIn(-5, 5).toLong(),
    "birthDateString" to person.birthDateString.trim().take(20),
    "anniversaryDateString" to person.anniversaryDateString.trim().take(20),
    "loveLanguage" to person.loveLanguage.name,
    "preferencesNotes" to person.preferencesNotes.trim().take(1000),
    "sharedNotes" to person.sharedNotes.trim().take(1500),
    "privateNotes" to person.privateNotes.trim().take(1500),
    "isPrivate" to person.isPrivate,
    "avatarColorHex" to person.avatarColorHex.trim().take(20).ifBlank { "#4F46E5" },
    "phone" to person.phone.trim().take(40),
    "email" to person.email.trim().take(120),
    "address" to person.address.trim().take(240),
    "tags" to person.tags.take(20).map { it.trim().take(50) }.filter { it.isNotBlank() },
    "checkInFrequency" to person.checkInFrequency.name,
    "lastContactedAt" to person.lastContactedAt.coerceAtLeast(0L),
    "healthScore" to person.healthScore.coerceIn(1, 5).toLong(),
    "whatsappNumber" to person.whatsappNumber.trim().take(40),
    "instagramHandle" to person.instagramHandle.trim().take(80),
    "preferredCareChannel" to person.preferredCareChannel.name,
    "giftEligible" to person.giftEligible,
    "giftAllocationPercent" to person.giftAllocationPercent.coerceIn(0.0, 100.0),
    "giftsPerYearOverride" to person.giftsPerYearOverride.coerceIn(0, 50).toLong(),
    "giftIdeas" to person.giftIdeas.trim().take(600),
    "giftStatus" to person.giftStatus.name,
    "clientUpdatedAt" to person.updatedAt.coerceAtLeast(0L),
    "isDeleted" to person.isDeleted,
    "createdByMemberId" to person.createdByMemberId.trim().take(128),
    "createdByName" to person.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun personCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    person: com.example.familyos.model.RelationshipPerson
  ): Map<String, Any> = personMutableFields(person, uid, memberUids) + mapOf(
    "userId" to uid,
    "householdId" to householdId,
    "createdAt" to FieldValue.serverTimestamp()
  )

  fun personFromCloudMap(
    docId: String,
    householdId: String,
    data: Map<String, Any>
  ): com.example.familyos.model.RelationshipPerson? {
    val fullName = (data["fullName"] as? String).orEmpty().ifBlank { return null }
    val createdTs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: System.currentTimeMillis()
    val updatedTs = (data["clientUpdatedAt"] as? Number)?.toLong()?.takeIf { it > 0L }
      ?: (data["updatedAt"] as? Timestamp)?.toDate()?.time
      ?: createdTs
    return com.example.familyos.model.RelationshipPerson(
      id = docId,
      householdId = (data["householdId"] as? String).orEmpty().ifBlank { householdId },
      linkedFamilyMemberId = (data["linkedFamilyMemberId"] as? String).orEmpty(),
      fullName = fullName,
      nickname = (data["nickname"] as? String).orEmpty(),
      roleOrTitle = (data["roleOrTitle"] as? String).orEmpty(),
      category = com.example.familyos.model.RelationshipCategory.entries.firstOrNull {
        it.name == (data["category"] as? String)
      } ?: com.example.familyos.model.RelationshipCategory.IMMEDIATE_FAMILY,
      generationOffset = (data["generationOffset"] as? Number)?.toInt()?.coerceIn(-5, 5) ?: 0,
      birthDateString = (data["birthDateString"] as? String).orEmpty(),
      anniversaryDateString = (data["anniversaryDateString"] as? String).orEmpty(),
      loveLanguage = com.example.familyos.model.LoveLanguage.entries.firstOrNull {
        it.name == (data["loveLanguage"] as? String)
      } ?: com.example.familyos.model.LoveLanguage.UNSPECIFIED,
      preferencesNotes = (data["preferencesNotes"] as? String).orEmpty(),
      sharedNotes = (data["sharedNotes"] as? String).orEmpty(),
      privateNotes = (data["privateNotes"] as? String).orEmpty(),
      isPrivate = data["isPrivate"] as? Boolean ?: false,
      avatarColorHex = (data["avatarColorHex"] as? String).orEmpty().ifBlank { "#4F46E5" },
      phone = (data["phone"] as? String).orEmpty(),
      email = (data["email"] as? String).orEmpty(),
      address = (data["address"] as? String).orEmpty(),
      tags = (data["tags"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
      checkInFrequency = com.example.familyos.model.CheckInFrequency.entries.firstOrNull {
        it.name == (data["checkInFrequency"] as? String)
      } ?: com.example.familyos.model.CheckInFrequency.WEEKLY,
      lastContactedAt = (data["lastContactedAt"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
      healthScore = (data["healthScore"] as? Number)?.toInt()?.coerceIn(1, 5) ?: 4,
      whatsappNumber = (data["whatsappNumber"] as? String).orEmpty(),
      instagramHandle = (data["instagramHandle"] as? String).orEmpty(),
      preferredCareChannel = com.example.familyos.model.CareChannel.entries.firstOrNull {
        it.name == (data["preferredCareChannel"] as? String)
      } ?: com.example.familyos.model.CareChannel.WHATSAPP,
      giftEligible = data["giftEligible"] as? Boolean ?: true,
      giftAllocationPercent = (data["giftAllocationPercent"] as? Number)?.toDouble()?.coerceIn(0.0, 100.0) ?: 0.0,
      giftsPerYearOverride = (data["giftsPerYearOverride"] as? Number)?.toInt()?.coerceIn(0, 50) ?: 0,
      giftIdeas = (data["giftIdeas"] as? String).orEmpty(),
      giftStatus = com.example.familyos.model.GiftStatus.entries.firstOrNull {
        it.name == (data["giftStatus"] as? String)
      } ?: com.example.familyos.model.GiftStatus.NONE,
      createdAt = createdTs,
      updatedAt = updatedTs,
      isDeleted = data["isDeleted"] as? Boolean ?: false,
      syncStatus = com.example.familyos.model.RelationshipSyncStatus.SYNCED,
      createdByUid = (data["userId"] as? String).orEmpty(),
      createdByMemberId = (data["createdByMemberId"] as? String).orEmpty(),
      createdByName = (data["createdByName"] as? String).orEmpty()
    )
  }

  fun linkMutableFields(
    link: com.example.familyos.model.RelationshipLink,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "sourceId" to link.sourceId.trim().take(128).ifBlank { "unknown" },
    "targetId" to link.targetId.trim().take(128).ifBlank { "unknown" },
    "relationType" to link.relationType.name,
    "customLabel" to link.customLabel.trim().take(80),
    "notes" to link.notes.trim().take(500),
    "clientUpdatedAt" to link.updatedAt.coerceAtLeast(0L),
    "isDeleted" to link.isDeleted,
    "createdByMemberId" to link.createdByMemberId.trim().take(128),
    "createdByName" to link.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun linkCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    link: com.example.familyos.model.RelationshipLink
  ): Map<String, Any> = linkMutableFields(link, memberUids) + mapOf(
    "userId" to uid,
    "householdId" to householdId,
    "createdAt" to FieldValue.serverTimestamp()
  )

  fun linkFromCloudMap(
    docId: String,
    householdId: String,
    data: Map<String, Any>
  ): com.example.familyos.model.RelationshipLink? {
    val sourceId = (data["sourceId"] as? String).orEmpty().ifBlank { return null }
    val targetId = (data["targetId"] as? String).orEmpty().ifBlank { return null }
    val createdTs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: System.currentTimeMillis()
    val updatedTs = (data["clientUpdatedAt"] as? Number)?.toLong()?.takeIf { it > 0L }
      ?: (data["updatedAt"] as? Timestamp)?.toDate()?.time
      ?: createdTs
    return com.example.familyos.model.RelationshipLink(
      id = docId,
      householdId = (data["householdId"] as? String).orEmpty().ifBlank { householdId },
      sourceId = sourceId,
      targetId = targetId,
      relationType = com.example.familyos.model.RelationshipLinkType.entries.firstOrNull {
        it.name == (data["relationType"] as? String)
      } ?: com.example.familyos.model.RelationshipLinkType.PARENT,
      customLabel = (data["customLabel"] as? String).orEmpty(),
      notes = (data["notes"] as? String).orEmpty(),
      createdAt = createdTs,
      updatedAt = updatedTs,
      isDeleted = data["isDeleted"] as? Boolean ?: false,
      syncStatus = com.example.familyos.model.RelationshipSyncStatus.SYNCED,
      createdByUid = (data["userId"] as? String).orEmpty(),
      createdByMemberId = (data["createdByMemberId"] as? String).orEmpty(),
      createdByName = (data["createdByName"] as? String).orEmpty()
    )
  }

  fun interactionMutableFields(
    log: com.example.familyos.model.RelationshipInteractionLog,
    ownerUid: String,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "visibleToUids" to computeVisibleToUids(log.isPrivate, ownerUid, memberUids),
    "personId" to log.personId.trim().take(128),
    "externalContactId" to log.externalContactId.trim().take(128),
    "personName" to log.personName.trim().take(120).ifBlank { "Contact" },
    "channel" to log.channel.name,
    "summary" to log.summary.trim().take(240).ifBlank { "Check-in" },
    "notes" to log.notes.trim().take(1500),
    "moodRating" to log.moodRating.coerceIn(1, 5).toLong(),
    "interactionTimestamp" to log.interactionTimestamp.coerceAtLeast(0L),
    "followUpDateString" to log.followUpDateString.trim().take(20),
    "isPrivate" to log.isPrivate,
    "clientUpdatedAt" to log.updatedAt.coerceAtLeast(0L),
    "isDeleted" to log.isDeleted,
    "createdByMemberId" to log.createdByMemberId.trim().take(128),
    "createdByName" to log.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun interactionCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    log: com.example.familyos.model.RelationshipInteractionLog
  ): Map<String, Any> = interactionMutableFields(log, uid, memberUids) + mapOf(
    "userId" to uid,
    "householdId" to householdId,
    "createdAt" to FieldValue.serverTimestamp()
  )

  fun interactionFromCloudMap(
    docId: String,
    householdId: String,
    data: Map<String, Any>
  ): com.example.familyos.model.RelationshipInteractionLog? {
    val summary = (data["summary"] as? String).orEmpty().ifBlank { return null }
    val createdTs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: System.currentTimeMillis()
    val updatedTs = (data["clientUpdatedAt"] as? Number)?.toLong()?.takeIf { it > 0L }
      ?: (data["updatedAt"] as? Timestamp)?.toDate()?.time
      ?: createdTs
    return com.example.familyos.model.RelationshipInteractionLog(
      id = docId,
      householdId = (data["householdId"] as? String).orEmpty().ifBlank { householdId },
      personId = (data["personId"] as? String).orEmpty(),
      externalContactId = (data["externalContactId"] as? String).orEmpty(),
      personName = (data["personName"] as? String).orEmpty().ifBlank { "Contact" },
      channel = com.example.familyos.model.InteractionChannel.entries.firstOrNull {
        it.name == (data["channel"] as? String)
      } ?: com.example.familyos.model.InteractionChannel.IN_PERSON,
      summary = summary,
      notes = (data["notes"] as? String).orEmpty(),
      moodRating = (data["moodRating"] as? Number)?.toInt()?.coerceIn(1, 5) ?: 4,
      interactionTimestamp = (data["interactionTimestamp"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: createdTs,
      followUpDateString = (data["followUpDateString"] as? String).orEmpty(),
      isPrivate = data["isPrivate"] as? Boolean ?: false,
      createdAt = createdTs,
      updatedAt = updatedTs,
      isDeleted = data["isDeleted"] as? Boolean ?: false,
      syncStatus = com.example.familyos.model.RelationshipSyncStatus.SYNCED,
      createdByUid = (data["userId"] as? String).orEmpty(),
      createdByMemberId = (data["createdByMemberId"] as? String).orEmpty(),
      createdByName = (data["createdByName"] as? String).orEmpty()
    )
  }

  fun milestoneMutableFields(
    milestone: com.example.familyos.model.RelationshipMilestone,
    ownerUid: String,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "visibleToUids" to computeVisibleToUids(milestone.isPrivate, ownerUid, memberUids),
    "personId" to milestone.personId.trim().take(128),
    "personName" to milestone.personName.trim().take(120),
    "title" to milestone.title.trim().take(160).ifBlank { "Family Milestone" },
    "milestoneType" to milestone.milestoneType.name,
    "dateString" to milestone.dateString.trim().take(20),
    "isRecurringYearly" to milestone.isRecurringYearly,
    "reminderDaysBefore" to milestone.reminderDaysBefore.coerceIn(0, 90).toLong(),
    "notes" to milestone.notes.trim().take(1000),
    "isPrivate" to milestone.isPrivate,
    "careActionType" to milestone.careActionType.name,
    "includeGift" to milestone.includeGift,
    "giftStatus" to milestone.giftStatus.name,
    "clientUpdatedAt" to milestone.updatedAt.coerceAtLeast(0L),
    "isDeleted" to milestone.isDeleted,
    "createdByMemberId" to milestone.createdByMemberId.trim().take(128),
    "createdByName" to milestone.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun milestoneCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    milestone: com.example.familyos.model.RelationshipMilestone
  ): Map<String, Any> = milestoneMutableFields(milestone, uid, memberUids) + mapOf(
    "userId" to uid,
    "householdId" to householdId,
    "createdAt" to FieldValue.serverTimestamp()
  )

  fun milestoneFromCloudMap(
    docId: String,
    householdId: String,
    data: Map<String, Any>
  ): com.example.familyos.model.RelationshipMilestone? {
    val title = (data["title"] as? String).orEmpty().ifBlank { return null }
    val createdTs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: System.currentTimeMillis()
    val updatedTs = (data["clientUpdatedAt"] as? Number)?.toLong()?.takeIf { it > 0L }
      ?: (data["updatedAt"] as? Timestamp)?.toDate()?.time
      ?: createdTs
    return com.example.familyos.model.RelationshipMilestone(
      id = docId,
      householdId = (data["householdId"] as? String).orEmpty().ifBlank { householdId },
      personId = (data["personId"] as? String).orEmpty(),
      personName = (data["personName"] as? String).orEmpty(),
      title = title,
      milestoneType = com.example.familyos.model.MilestoneType.entries.firstOrNull {
        it.name == (data["milestoneType"] as? String)
      } ?: com.example.familyos.model.MilestoneType.OTHER,
      dateString = (data["dateString"] as? String).orEmpty(),
      isRecurringYearly = data["isRecurringYearly"] as? Boolean ?: true,
      reminderDaysBefore = (data["reminderDaysBefore"] as? Number)?.toInt()?.coerceIn(0, 90) ?: 7,
      notes = (data["notes"] as? String).orEmpty(),
      isPrivate = data["isPrivate"] as? Boolean ?: false,
      careActionType = com.example.familyos.model.CareChannel.entries.firstOrNull {
        it.name == (data["careActionType"] as? String)
      } ?: com.example.familyos.model.CareChannel.GIFT_AND_MESSAGE,
      includeGift = data["includeGift"] as? Boolean ?: true,
      giftStatus = com.example.familyos.model.GiftStatus.entries.firstOrNull {
        it.name == (data["giftStatus"] as? String)
      } ?: com.example.familyos.model.GiftStatus.NONE,
      createdAt = createdTs,
      updatedAt = updatedTs,
      isDeleted = data["isDeleted"] as? Boolean ?: false,
      syncStatus = com.example.familyos.model.RelationshipSyncStatus.SYNCED,
      createdByUid = (data["userId"] as? String).orEmpty(),
      createdByMemberId = (data["createdByMemberId"] as? String).orEmpty(),
      createdByName = (data["createdByName"] as? String).orEmpty()
    )
  }

  fun externalContactMutableFields(
    contact: com.example.familyos.model.ExternalContact,
    ownerUid: String,
    memberUids: List<String>
  ): Map<String, Any> = mapOf(
    "memberUids" to memberUids,
    "visibleToUids" to computeVisibleToUids(contact.isPrivate, ownerUid, memberUids),
    "fullName" to contact.fullName.trim().take(120).ifBlank { "Contact" },
    "organization" to contact.organization.trim().take(120),
    "roleOrSpecialty" to contact.roleOrSpecialty.trim().take(100),
    "category" to contact.category.name,
    "phone" to contact.phone.trim().take(40),
    "email" to contact.email.trim().take(120),
    "address" to contact.address.trim().take(240),
    "isEmergencyContact" to contact.isEmergencyContact,
    "tags" to contact.tags.take(20).map { it.trim().take(50) }.filter { it.isNotBlank() },
    "checkInFrequency" to contact.checkInFrequency.name,
    "lastContactedAt" to contact.lastContactedAt.coerceAtLeast(0L),
    "nextFollowUpDateString" to contact.nextFollowUpDateString.trim().take(20),
    "notes" to contact.notes.trim().take(1500),
    "isPrivate" to contact.isPrivate,
    "whatsappNumber" to contact.whatsappNumber.trim().take(40),
    "instagramHandle" to contact.instagramHandle.trim().take(80),
    "preferredCareChannel" to contact.preferredCareChannel.name,
    "giftEligible" to contact.giftEligible,
    "giftAllocationPercent" to contact.giftAllocationPercent.coerceIn(0.0, 100.0),
    "giftsPerYearOverride" to contact.giftsPerYearOverride.coerceIn(0, 50).toLong(),
    "giftIdeas" to contact.giftIdeas.trim().take(600),
    "giftStatus" to contact.giftStatus.name,
    "clientUpdatedAt" to contact.updatedAt.coerceAtLeast(0L),
    "isDeleted" to contact.isDeleted,
    "createdByMemberId" to contact.createdByMemberId.trim().take(128),
    "createdByName" to contact.createdByName.trim().take(80),
    "updatedAt" to FieldValue.serverTimestamp()
  )

  fun externalContactCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    contact: com.example.familyos.model.ExternalContact
  ): Map<String, Any> = externalContactMutableFields(contact, uid, memberUids) + mapOf(
    "userId" to uid,
    "householdId" to householdId,
    "createdAt" to FieldValue.serverTimestamp()
  )

  fun externalContactFromCloudMap(
    docId: String,
    householdId: String,
    data: Map<String, Any>
  ): com.example.familyos.model.ExternalContact? {
    val fullName = (data["fullName"] as? String).orEmpty().ifBlank { return null }
    val createdTs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: System.currentTimeMillis()
    val updatedTs = (data["clientUpdatedAt"] as? Number)?.toLong()?.takeIf { it > 0L }
      ?: (data["updatedAt"] as? Timestamp)?.toDate()?.time
      ?: createdTs
    return com.example.familyos.model.ExternalContact(
      id = docId,
      householdId = (data["householdId"] as? String).orEmpty().ifBlank { householdId },
      fullName = fullName,
      organization = (data["organization"] as? String).orEmpty(),
      roleOrSpecialty = (data["roleOrSpecialty"] as? String).orEmpty(),
      category = com.example.familyos.model.RelationshipCategory.entries.firstOrNull {
        it.name == (data["category"] as? String)
      } ?: com.example.familyos.model.RelationshipCategory.COMMUNITY,
      phone = (data["phone"] as? String).orEmpty(),
      email = (data["email"] as? String).orEmpty(),
      address = (data["address"] as? String).orEmpty(),
      isEmergencyContact = data["isEmergencyContact"] as? Boolean ?: false,
      tags = (data["tags"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
      checkInFrequency = com.example.familyos.model.CheckInFrequency.entries.firstOrNull {
        it.name == (data["checkInFrequency"] as? String)
      } ?: com.example.familyos.model.CheckInFrequency.MONTHLY,
      lastContactedAt = (data["lastContactedAt"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
      nextFollowUpDateString = (data["nextFollowUpDateString"] as? String).orEmpty(),
      notes = (data["notes"] as? String).orEmpty(),
      isPrivate = data["isPrivate"] as? Boolean ?: false,
      whatsappNumber = (data["whatsappNumber"] as? String).orEmpty(),
      instagramHandle = (data["instagramHandle"] as? String).orEmpty(),
      preferredCareChannel = com.example.familyos.model.CareChannel.entries.firstOrNull {
        it.name == (data["preferredCareChannel"] as? String)
      } ?: com.example.familyos.model.CareChannel.WHATSAPP,
      giftEligible = data["giftEligible"] as? Boolean ?: false,
      giftAllocationPercent = (data["giftAllocationPercent"] as? Number)?.toDouble()?.coerceIn(0.0, 100.0) ?: 0.0,
      giftsPerYearOverride = (data["giftsPerYearOverride"] as? Number)?.toInt()?.coerceIn(0, 50) ?: 0,
      giftIdeas = (data["giftIdeas"] as? String).orEmpty(),
      giftStatus = com.example.familyos.model.GiftStatus.entries.firstOrNull {
        it.name == (data["giftStatus"] as? String)
      } ?: com.example.familyos.model.GiftStatus.NONE,
      createdAt = createdTs,
      updatedAt = updatedTs,
      isDeleted = data["isDeleted"] as? Boolean ?: false,
      syncStatus = com.example.familyos.model.RelationshipSyncStatus.SYNCED,
      createdByUid = (data["userId"] as? String).orEmpty(),
      createdByMemberId = (data["createdByMemberId"] as? String).orEmpty(),
      createdByName = (data["createdByName"] as? String).orEmpty()
    )
  }
}
