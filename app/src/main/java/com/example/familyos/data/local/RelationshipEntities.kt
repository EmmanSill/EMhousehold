package com.example.familyos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.familyos.model.CareChannel
import com.example.familyos.model.CheckInFrequency
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.GiftStatus
import com.example.familyos.model.InteractionChannel
import com.example.familyos.model.LoveLanguage
import com.example.familyos.model.MilestoneType
import com.example.familyos.model.RelationshipCategory
import com.example.familyos.model.RelationshipInteractionLog
import com.example.familyos.model.RelationshipLink
import com.example.familyos.model.RelationshipLinkType
import com.example.familyos.model.RelationshipMilestone
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.RelationshipSyncStatus

@Entity(
  tableName = "relationship_people",
  indices = [
    Index(value = ["householdId"]),
    Index(value = ["category"]),
    Index(value = ["isDeleted"]),
    Index(value = ["lastContactedAt"])
  ]
)
data class RelationshipPersonEntity(
  @PrimaryKey val id: String,
  val householdId: String,
  val linkedFamilyMemberId: String,
  val fullName: String,
  val nickname: String,
  val roleOrTitle: String,
  val category: String,
  val generationOffset: Int,
  val birthDateString: String,
  val anniversaryDateString: String,
  val loveLanguage: String,
  val preferencesNotes: String,
  val sharedNotes: String,
  val privateNotes: String,
  val isPrivate: Boolean,
  val avatarColorHex: String,
  val phone: String,
  val email: String,
  val address: String,
  val whatsappNumber: String = "",
  val instagramHandle: String = "",
  val preferredCareChannel: String = "WHATSAPP",
  val giftEligible: Boolean = true,
  val giftAllocationPercent: Double = 0.0,
  val giftsPerYearOverride: Int = 0,
  val giftIdeas: String = "",
  val giftStatus: String = "NONE",
  val tagsJson: String,
  val checkInFrequency: String,
  val lastContactedAt: Long,
  val healthScore: Int,
  val createdAt: Long,
  val updatedAt: Long,
  val isDeleted: Boolean,
  val syncStatus: String,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(
  tableName = "relationship_links",
  indices = [
    Index(value = ["householdId"]),
    Index(value = ["sourceId"]),
    Index(value = ["targetId"]),
    Index(value = ["isDeleted"])
  ]
)
data class RelationshipLinkEntity(
  @PrimaryKey val id: String,
  val householdId: String,
  val sourceId: String,
  val targetId: String,
  val relationType: String,
  val customLabel: String,
  val notes: String,
  val createdAt: Long,
  val updatedAt: Long,
  val isDeleted: Boolean,
  val syncStatus: String,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(
  tableName = "relationship_interaction_logs",
  indices = [
    Index(value = ["householdId"]),
    Index(value = ["personId"]),
    Index(value = ["externalContactId"]),
    Index(value = ["interactionTimestamp"]),
    Index(value = ["isDeleted"])
  ]
)
data class RelationshipInteractionLogEntity(
  @PrimaryKey val id: String,
  val householdId: String,
  val personId: String,
  val externalContactId: String,
  val personName: String,
  val channel: String,
  val summary: String,
  val notes: String,
  val moodRating: Int,
  val interactionTimestamp: Long,
  val followUpDateString: String,
  val isPrivate: Boolean,
  val createdAt: Long,
  val updatedAt: Long,
  val isDeleted: Boolean,
  val syncStatus: String,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(
  tableName = "relationship_milestones",
  indices = [
    Index(value = ["householdId"]),
    Index(value = ["personId"]),
    Index(value = ["dateString"]),
    Index(value = ["isDeleted"])
  ]
)
data class RelationshipMilestoneEntity(
  @PrimaryKey val id: String,
  val householdId: String,
  val personId: String,
  val personName: String,
  val title: String,
  val milestoneType: String,
  val dateString: String,
  val isRecurringYearly: Boolean,
  val reminderDaysBefore: Int,
  val notes: String,
  val careActionType: String = "GIFT_AND_MESSAGE",
  val includeGift: Boolean = true,
  val giftStatus: String = "NONE",
  val isPrivate: Boolean,
  val createdAt: Long,
  val updatedAt: Long,
  val isDeleted: Boolean,
  val syncStatus: String,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

@Entity(
  tableName = "external_contacts",
  indices = [
    Index(value = ["householdId"]),
    Index(value = ["category"]),
    Index(value = ["isEmergencyContact"]),
    Index(value = ["isDeleted"])
  ]
)
data class ExternalContactEntity(
  @PrimaryKey val id: String,
  val householdId: String,
  val fullName: String,
  val organization: String,
  val roleOrSpecialty: String,
  val category: String,
  val phone: String,
  val email: String,
  val address: String,
  val whatsappNumber: String = "",
  val instagramHandle: String = "",
  val preferredCareChannel: String = "CALL",
  val giftEligible: Boolean = false,
  val giftAllocationPercent: Double = 0.0,
  val giftsPerYearOverride: Int = 0,
  val giftIdeas: String = "",
  val giftStatus: String = "NONE",
  val isEmergencyContact: Boolean,
  val tagsJson: String,
  val checkInFrequency: String,
  val lastContactedAt: Long,
  val nextFollowUpDateString: String,
  val notes: String,
  val isPrivate: Boolean,
  val createdAt: Long,
  val updatedAt: Long,
  val isDeleted: Boolean,
  val syncStatus: String,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

fun RelationshipPersonEntity.toModel(): RelationshipPerson = RelationshipPerson(
  id = id,
  householdId = householdId,
  linkedFamilyMemberId = linkedFamilyMemberId,
  fullName = fullName,
  nickname = nickname,
  roleOrTitle = roleOrTitle,
  category = RelationshipCategory.entries.firstOrNull { it.name == category }
    ?: RelationshipCategory.IMMEDIATE_FAMILY,
  generationOffset = generationOffset,
  birthDateString = birthDateString,
  anniversaryDateString = anniversaryDateString,
  loveLanguage = LoveLanguage.entries.firstOrNull { it.name == loveLanguage }
    ?: LoveLanguage.UNSPECIFIED,
  preferencesNotes = preferencesNotes,
  sharedNotes = sharedNotes,
  privateNotes = privateNotes,
  isPrivate = isPrivate,
  avatarColorHex = avatarColorHex,
  phone = phone,
  email = email,
  address = address,
  whatsappNumber = whatsappNumber,
  instagramHandle = instagramHandle,
  preferredCareChannel = CareChannel.entries.firstOrNull { it.name == preferredCareChannel }
    ?: CareChannel.WHATSAPP,
  giftEligible = giftEligible,
  giftAllocationPercent = giftAllocationPercent.coerceIn(0.0, 100.0),
  giftsPerYearOverride = giftsPerYearOverride.coerceIn(0, 50),
  giftIdeas = giftIdeas,
  giftStatus = GiftStatus.entries.firstOrNull { it.name == giftStatus } ?: GiftStatus.NONE,
  tags = JsonHelper.jsonToStringList(tagsJson),
  checkInFrequency = CheckInFrequency.entries.firstOrNull { it.name == checkInFrequency }
    ?: CheckInFrequency.WEEKLY,
  lastContactedAt = lastContactedAt,
  healthScore = healthScore.coerceIn(1, 5),
  createdAt = createdAt,
  updatedAt = updatedAt,
  isDeleted = isDeleted,
  syncStatus = RelationshipSyncStatus.entries.firstOrNull { it.name == syncStatus }
    ?: RelationshipSyncStatus.SYNCED,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun RelationshipPerson.toEntity(): RelationshipPersonEntity = RelationshipPersonEntity(
  id = id,
  householdId = householdId,
  linkedFamilyMemberId = linkedFamilyMemberId,
  fullName = fullName,
  nickname = nickname,
  roleOrTitle = roleOrTitle,
  category = category.name,
  generationOffset = generationOffset,
  birthDateString = birthDateString,
  anniversaryDateString = anniversaryDateString,
  loveLanguage = loveLanguage.name,
  preferencesNotes = preferencesNotes,
  sharedNotes = sharedNotes,
  privateNotes = privateNotes,
  isPrivate = isPrivate,
  avatarColorHex = avatarColorHex,
  phone = phone,
  email = email,
  address = address,
  whatsappNumber = whatsappNumber,
  instagramHandle = instagramHandle,
  preferredCareChannel = preferredCareChannel.name,
  giftEligible = giftEligible,
  giftAllocationPercent = giftAllocationPercent.coerceIn(0.0, 100.0),
  giftsPerYearOverride = giftsPerYearOverride.coerceIn(0, 50),
  giftIdeas = giftIdeas,
  giftStatus = giftStatus.name,
  tagsJson = JsonHelper.stringListToJson(tags),
  checkInFrequency = checkInFrequency.name,
  lastContactedAt = lastContactedAt,
  healthScore = healthScore.coerceIn(1, 5),
  createdAt = createdAt,
  updatedAt = updatedAt,
  isDeleted = isDeleted,
  syncStatus = syncStatus.name,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun RelationshipLinkEntity.toModel(): RelationshipLink = RelationshipLink(
  id = id,
  householdId = householdId,
  sourceId = sourceId,
  targetId = targetId,
  relationType = RelationshipLinkType.entries.firstOrNull { it.name == relationType }
    ?: RelationshipLinkType.PARENT,
  customLabel = customLabel,
  notes = notes,
  createdAt = createdAt,
  updatedAt = updatedAt,
  isDeleted = isDeleted,
  syncStatus = RelationshipSyncStatus.entries.firstOrNull { it.name == syncStatus }
    ?: RelationshipSyncStatus.SYNCED,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun RelationshipLink.toEntity(): RelationshipLinkEntity = RelationshipLinkEntity(
  id = id,
  householdId = householdId,
  sourceId = sourceId,
  targetId = targetId,
  relationType = relationType.name,
  customLabel = customLabel,
  notes = notes,
  createdAt = createdAt,
  updatedAt = updatedAt,
  isDeleted = isDeleted,
  syncStatus = syncStatus.name,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun RelationshipInteractionLogEntity.toModel(): RelationshipInteractionLog = RelationshipInteractionLog(
  id = id,
  householdId = householdId,
  personId = personId,
  externalContactId = externalContactId,
  personName = personName,
  channel = InteractionChannel.entries.firstOrNull { it.name == channel }
    ?: InteractionChannel.IN_PERSON,
  summary = summary,
  notes = notes,
  moodRating = moodRating.coerceIn(1, 5),
  interactionTimestamp = interactionTimestamp,
  followUpDateString = followUpDateString,
  isPrivate = isPrivate,
  createdAt = createdAt,
  updatedAt = updatedAt,
  isDeleted = isDeleted,
  syncStatus = RelationshipSyncStatus.entries.firstOrNull { it.name == syncStatus }
    ?: RelationshipSyncStatus.SYNCED,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun RelationshipInteractionLog.toEntity(): RelationshipInteractionLogEntity = RelationshipInteractionLogEntity(
  id = id,
  householdId = householdId,
  personId = personId,
  externalContactId = externalContactId,
  personName = personName,
  channel = channel.name,
  summary = summary,
  notes = notes,
  moodRating = moodRating.coerceIn(1, 5),
  interactionTimestamp = interactionTimestamp,
  followUpDateString = followUpDateString,
  isPrivate = isPrivate,
  createdAt = createdAt,
  updatedAt = updatedAt,
  isDeleted = isDeleted,
  syncStatus = syncStatus.name,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun RelationshipMilestoneEntity.toModel(): RelationshipMilestone = RelationshipMilestone(
  id = id,
  householdId = householdId,
  personId = personId,
  personName = personName,
  title = title,
  milestoneType = MilestoneType.entries.firstOrNull { it.name == milestoneType }
    ?: MilestoneType.OTHER,
  dateString = dateString,
  isRecurringYearly = isRecurringYearly,
  reminderDaysBefore = reminderDaysBefore,
  notes = notes,
  careActionType = CareChannel.entries.firstOrNull { it.name == careActionType }
    ?: CareChannel.GIFT_AND_MESSAGE,
  includeGift = includeGift,
  giftStatus = GiftStatus.entries.firstOrNull { it.name == giftStatus } ?: GiftStatus.NONE,
  isPrivate = isPrivate,
  createdAt = createdAt,
  updatedAt = updatedAt,
  isDeleted = isDeleted,
  syncStatus = RelationshipSyncStatus.entries.firstOrNull { it.name == syncStatus }
    ?: RelationshipSyncStatus.SYNCED,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun RelationshipMilestone.toEntity(): RelationshipMilestoneEntity = RelationshipMilestoneEntity(
  id = id,
  householdId = householdId,
  personId = personId,
  personName = personName,
  title = title,
  milestoneType = milestoneType.name,
  dateString = dateString,
  isRecurringYearly = isRecurringYearly,
  reminderDaysBefore = reminderDaysBefore,
  notes = notes,
  careActionType = careActionType.name,
  includeGift = includeGift,
  giftStatus = giftStatus.name,
  isPrivate = isPrivate,
  createdAt = createdAt,
  updatedAt = updatedAt,
  isDeleted = isDeleted,
  syncStatus = syncStatus.name,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun ExternalContactEntity.toModel(): ExternalContact = ExternalContact(
  id = id,
  householdId = householdId,
  fullName = fullName,
  organization = organization,
  roleOrSpecialty = roleOrSpecialty,
  category = RelationshipCategory.entries.firstOrNull { it.name == category }
    ?: RelationshipCategory.COMMUNITY,
  phone = phone,
  email = email,
  address = address,
  whatsappNumber = whatsappNumber,
  instagramHandle = instagramHandle,
  preferredCareChannel = CareChannel.entries.firstOrNull { it.name == preferredCareChannel }
    ?: CareChannel.CALL,
  giftEligible = giftEligible,
  giftAllocationPercent = giftAllocationPercent.coerceIn(0.0, 100.0),
  giftsPerYearOverride = giftsPerYearOverride.coerceIn(0, 50),
  giftIdeas = giftIdeas,
  giftStatus = GiftStatus.entries.firstOrNull { it.name == giftStatus } ?: GiftStatus.NONE,
  isEmergencyContact = isEmergencyContact,
  tags = JsonHelper.jsonToStringList(tagsJson),
  checkInFrequency = CheckInFrequency.entries.firstOrNull { it.name == checkInFrequency }
    ?: CheckInFrequency.MONTHLY,
  lastContactedAt = lastContactedAt,
  nextFollowUpDateString = nextFollowUpDateString,
  notes = notes,
  isPrivate = isPrivate,
  createdAt = createdAt,
  updatedAt = updatedAt,
  isDeleted = isDeleted,
  syncStatus = RelationshipSyncStatus.entries.firstOrNull { it.name == syncStatus }
    ?: RelationshipSyncStatus.SYNCED,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)

fun ExternalContact.toEntity(): ExternalContactEntity = ExternalContactEntity(
  id = id,
  householdId = householdId,
  fullName = fullName,
  organization = organization,
  roleOrSpecialty = roleOrSpecialty,
  category = category.name,
  phone = phone,
  email = email,
  address = address,
  whatsappNumber = whatsappNumber,
  instagramHandle = instagramHandle,
  preferredCareChannel = preferredCareChannel.name,
  giftEligible = giftEligible,
  giftAllocationPercent = giftAllocationPercent.coerceIn(0.0, 100.0),
  giftsPerYearOverride = giftsPerYearOverride.coerceIn(0, 50),
  giftIdeas = giftIdeas,
  giftStatus = giftStatus.name,
  isEmergencyContact = isEmergencyContact,
  tagsJson = JsonHelper.stringListToJson(tags),
  checkInFrequency = checkInFrequency.name,
  lastContactedAt = lastContactedAt,
  nextFollowUpDateString = nextFollowUpDateString,
  notes = notes,
  isPrivate = isPrivate,
  createdAt = createdAt,
  updatedAt = updatedAt,
  isDeleted = isDeleted,
  syncStatus = syncStatus.name,
  createdByUid = createdByUid,
  createdByMemberId = createdByMemberId,
  createdByName = createdByName
)
