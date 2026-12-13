package com.example.familyos.model

import java.util.UUID

enum class RelationshipCategory(
  val displayName: String,
  val shortLabel: String,
  val colorHex: Long
) {
  IMMEDIATE_FAMILY("Immediate Family", "Immediate", 0xFF4F46E5),
  EXTENDED_FAMILY("Extended Family", "Extended", 0xFF7C3AED),
  FRIEND("Close Friends", "Friends", 0xFF0EA5E9),
  COMMUNITY("Community & Neighbors", "Community", 0xFF10B981),
  PROFESSIONAL("Care & Professionals", "Care / Pro", 0xFFF59E0B)
}

enum class CheckInFrequency(
  val displayName: String,
  val intervalDays: Int
) {
  DAILY("Daily", 1),
  WEEKLY("Weekly", 7),
  BIWEEKLY("Every 2 Weeks", 14),
  MONTHLY("Monthly", 30),
  QUARTERLY("Quarterly", 90),
  YEARLY("Yearly", 365),
  AS_NEEDED("As Needed", 0)
}

enum class RelationshipLinkType(
  val displayName: String,
  val generationDelta: Int
) {
  PARENT("Parent", -1),
  CHILD("Child", 1),
  SIBLING("Sibling", 0),
  SPOUSE("Spouse", 0),
  PARTNER("Partner", 0),
  GRANDPARENT("Grandparent", -2),
  GRANDCHILD("Grandchild", 2),
  IN_LAW("In-Law", 0),
  AUNT_UNCLE("Aunt / Uncle", -1),
  NIECE_NEPHEW("Niece / Nephew", 1),
  COUSIN("Cousin", 0),
  GUARDIAN("Guardian", -1),
  CLOSE_FRIEND("Close Friend", 0);

  fun inverseType(): RelationshipLinkType = when (this) {
    PARENT -> CHILD
    CHILD -> PARENT
    GRANDPARENT -> GRANDCHILD
    GRANDCHILD -> GRANDPARENT
    AUNT_UNCLE -> NIECE_NEPHEW
    NIECE_NEPHEW -> AUNT_UNCLE
    SIBLING -> SIBLING
    SPOUSE -> SPOUSE
    PARTNER -> PARTNER
    IN_LAW -> IN_LAW
    COUSIN -> COUSIN
    GUARDIAN -> CHILD
    CLOSE_FRIEND -> CLOSE_FRIEND
  }
}

enum class RelationshipSyncStatus(val displayName: String) {
  SYNCED("Synced"),
  PENDING_SYNC("Pending Sync"),
  LOCAL_ONLY("Local Only"),
  SYNC_ERROR("Sync Error")
}

enum class LoveLanguage(val displayName: String) {
  WORDS_OF_AFFIRMATION("Words of Affirmation"),
  QUALITY_TIME("Quality Time"),
  RECEIVING_GIFTS("Thoughtful Gifts"),
  ACTS_OF_SERVICE("Acts of Service"),
  PHYSICAL_TOUCH("Physical Touch"),
  UNSPECIFIED("Not Specified")
}

enum class InteractionChannel(val displayName: String) {
  IN_PERSON("In Person"),
  PHONE_CALL("Phone Call"),
  VIDEO_CALL("Video Call"),
  MESSAGE("Text / Message"),
  FAMILY_DINNER("Shared Meal"),
  GIFT_OR_CARD("Gift / Card"),
  APPOINTMENT("Appointment"),
  OTHER("Other")
}

enum class MilestoneType(val displayName: String) {
  BIRTHDAY("Birthday"),
  ANNIVERSARY("Anniversary"),
  GRADUATION("Graduation"),
  FAMILY_TRADITION("Family Tradition"),
  MEMORIAL("Remembrance"),
  HEALTH_CHECKUP("Check-In / Care"),
  OTHER("Milestone")
}

enum class CareChannel(
  val displayName: String,
  val shortLabel: String
) {
  WHATSAPP("WhatsApp", "WhatsApp"),
  EMAIL("Email", "Email"),
  INSTAGRAM("Instagram", "Instagram"),
  CALL("Phone Call", "Call"),
  GIFT("Give Gift", "Gift"),
  GIFT_AND_MESSAGE("Message & Gift", "Msg & Gift"),
  NONE("No Preference", "Any")
}

enum class GiftStatus(val displayName: String) {
  NONE("Not Started"),
  PLANNED("Gift Planned"),
  PURCHASED("Purchased"),
  GIVEN("Given")
}

data class RelationshipPerson(
  val id: String = "rper_${UUID.randomUUID()}",
  val householdId: String = "local_household",
  val linkedFamilyMemberId: String = "",
  val fullName: String,
  val nickname: String = "",
  val roleOrTitle: String = "",
  val category: RelationshipCategory = RelationshipCategory.IMMEDIATE_FAMILY,
  val generationOffset: Int = 0, // -1 = Elders/Parents, 0 = Core/Peers, +1 = Children
  val birthDateString: String = "", // YYYY-MM-DD
  val anniversaryDateString: String = "", // YYYY-MM-DD
  val loveLanguage: LoveLanguage = LoveLanguage.UNSPECIFIED,
  val preferencesNotes: String = "",
  val sharedNotes: String = "",
  val privateNotes: String = "",
  val isPrivate: Boolean = false,
  val avatarColorHex: String = "#4F46E5",
  val phone: String = "",
  val email: String = "",
  val address: String = "",
  val whatsappNumber: String = "",
  val instagramHandle: String = "",
  val preferredCareChannel: CareChannel = CareChannel.WHATSAPP,
  val giftEligible: Boolean = true,
  val giftAllocationPercent: Double = 0.0,
  val giftsPerYearOverride: Int = 0,
  val giftIdeas: String = "",
  val giftStatus: GiftStatus = GiftStatus.NONE,
  val tags: List<String> = emptyList(),
  val checkInFrequency: CheckInFrequency = CheckInFrequency.WEEKLY,
  val lastContactedAt: Long = 0L,
  val healthScore: Int = 4, // 1..5
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
  val syncStatus: RelationshipSyncStatus = RelationshipSyncStatus.PENDING_SYNC,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
) {
  val displayName: String
    get() = nickname.ifBlank { fullName }
}

data class RelationshipLink(
  val id: String = "rlink_${UUID.randomUUID()}",
  val householdId: String = "local_household",
  val sourceId: String,
  val targetId: String,
  val relationType: RelationshipLinkType = RelationshipLinkType.PARENT,
  val customLabel: String = "",
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
  val syncStatus: RelationshipSyncStatus = RelationshipSyncStatus.PENDING_SYNC,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

data class RelationshipInteractionLog(
  val id: String = "rint_${UUID.randomUUID()}",
  val householdId: String = "local_household",
  val personId: String = "",
  val externalContactId: String = "",
  val personName: String,
  val channel: InteractionChannel = InteractionChannel.IN_PERSON,
  val summary: String,
  val notes: String = "",
  val moodRating: Int = 4, // 1..5
  val interactionTimestamp: Long = System.currentTimeMillis(),
  val followUpDateString: String = "", // YYYY-MM-DD
  val isPrivate: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
  val syncStatus: RelationshipSyncStatus = RelationshipSyncStatus.PENDING_SYNC,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

data class RelationshipMilestone(
  val id: String = "rmile_${UUID.randomUUID()}",
  val householdId: String = "local_household",
  val personId: String = "",
  val personName: String = "",
  val title: String,
  val milestoneType: MilestoneType = MilestoneType.ANNIVERSARY,
  val dateString: String, // YYYY-MM-DD
  val isRecurringYearly: Boolean = true,
  val reminderDaysBefore: Int = 7,
  val notes: String = "",
  val careActionType: CareChannel = CareChannel.GIFT_AND_MESSAGE,
  val includeGift: Boolean = true,
  val giftStatus: GiftStatus = GiftStatus.NONE,
  val isPrivate: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
  val syncStatus: RelationshipSyncStatus = RelationshipSyncStatus.PENDING_SYNC,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

data class ExternalContact(
  val id: String = "rext_${UUID.randomUUID()}",
  val householdId: String = "local_household",
  val fullName: String,
  val organization: String = "",
  val roleOrSpecialty: String = "",
  val category: RelationshipCategory = RelationshipCategory.COMMUNITY,
  val phone: String = "",
  val email: String = "",
  val address: String = "",
  val whatsappNumber: String = "",
  val instagramHandle: String = "",
  val preferredCareChannel: CareChannel = CareChannel.CALL,
  val giftEligible: Boolean = false,
  val giftAllocationPercent: Double = 0.0,
  val giftsPerYearOverride: Int = 0,
  val giftIdeas: String = "",
  val giftStatus: GiftStatus = GiftStatus.NONE,
  val isEmergencyContact: Boolean = false,
  val tags: List<String> = emptyList(),
  val checkInFrequency: CheckInFrequency = CheckInFrequency.MONTHLY,
  val lastContactedAt: Long = 0L,
  val nextFollowUpDateString: String = "", // YYYY-MM-DD
  val notes: String = "",
  val isPrivate: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
  val syncStatus: RelationshipSyncStatus = RelationshipSyncStatus.PENDING_SYNC,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)
