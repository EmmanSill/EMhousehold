package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.local.toEntity
import com.example.familyos.data.remote.RelationshipCloudPayloadMapper
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.domain.CareOutreachHelper
import com.example.familyos.domain.NotificationEngine
import com.example.familyos.domain.RelationshipEngine
import com.example.familyos.domain.WardrobeBodyCareEngine
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.CareChannel
import com.example.familyos.model.CheckInFrequency
import com.example.familyos.model.DeviceNotificationPreferences
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.GiftStatus
import com.example.familyos.model.InteractionChannel
import com.example.familyos.model.LoveLanguage
import com.example.familyos.model.MilestoneType
import com.example.familyos.model.ProductExpiryState
import com.example.familyos.model.RelationshipCategory
import com.example.familyos.model.RelationshipInteractionLog
import com.example.familyos.model.RelationshipLink
import com.example.familyos.model.RelationshipLinkType
import com.example.familyos.model.RelationshipMilestone
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.RelationshipSyncStatus
import com.example.familyos.model.ReminderCategory
import com.example.familyos.model.ReminderSettings
import com.example.familyos.model.SyncQueueDeduplicator
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.example.familyos.data.local.HouseholdBackupSnapshot
import com.example.familyos.data.local.StorageBackupManager
import com.example.familyos.domain.UpcomingRelationshipDate
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.AppSettings
import com.example.familyos.model.HouseholdNote
import com.example.familyos.model.MaintenanceSystemCategory
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.ui.screens.PeacefulCoverScreen
import com.example.familyos.ui.screens.SystemCategoryHubScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Calendar
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RelationshipEngineAndSyncTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var database: AppDatabase
  private lateinit var repository: MealPlanningRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repository = MealPlanningRepository(database)
  }

  @After
  fun tearDown() {
    database.close()
  }

  private fun epochForDate(year: Int, month: Int, day: Int): Long {
    return Calendar.getInstance().apply {
      clear()
      set(year, month - 1, day, 12, 0, 0)
    }.timeInMillis
  }

  @Test
  fun testUpcomingDates_computesBirthdaysAnniversariesMilestonesAndYearRollover() {
    // Anchor on Dec 20, 2026 so Jan 5 tests year rollover into 2027
    val nowMillis = epochForDate(2026, 12, 20)

    val mom = RelationshipPerson(
      id = "p_mom",
      fullName = "Elena Rivera",
      nickname = "Mom",
      category = RelationshipCategory.EXTENDED_FAMILY,
      birthDateString = "1965-01-05", // 16 days ahead (rolls into 2027, turning 62)
      anniversaryDateString = "1990-12-28" // 8 days ahead (36 years)
    )
    val partner = RelationshipPerson(
      id = "p_partner",
      fullName = "Jordan Rivera",
      category = RelationshipCategory.IMMEDIATE_FAMILY,
      birthDateString = "1991-12-25" // 5 days ahead (turning 35)
    )
    val deletedPerson = RelationshipPerson(
      id = "p_deleted",
      fullName = "Archived Person",
      birthDateString = "1990-12-22",
      isDeleted = true
    )

    // Explicit birthday milestone for Jordan should take precedence over auto-derived birthday
    val customJordanMilestone = RelationshipMilestone(
      id = "m_jordan_bday",
      personId = "p_partner",
      personName = "Jordan Rivera",
      title = "Jordan's 35th Birthday Dinner",
      milestoneType = MilestoneType.BIRTHDAY,
      dateString = "1991-12-25",
      isRecurringYearly = true,
      notes = "Reserve rooftop table"
    )
    val oneTimeMilestone = RelationshipMilestone(
      id = "m_grad",
      personId = "p_partner",
      personName = "Jordan Rivera",
      title = "Certificate Celebration",
      milestoneType = MilestoneType.GRADUATION,
      dateString = "2026-12-22",
      isRecurringYearly = false
    )

    val upcoming = RelationshipEngine.computeUpcomingDates(
      people = listOf(mom, partner, deletedPerson),
      milestones = listOf(customJordanMilestone, oneTimeMilestone),
      windowDays = 30,
      nowMillis = nowMillis
    )

    // Expected order by daysUntil:
    // 1. Certificate Celebration (Dec 22 -> 2 days)
    // 2. Jordan's 35th Birthday Dinner (Dec 25 -> 5 days, deduplicated against partner.birthDateString)
    // 3. Mom's Anniversary (Dec 28 -> 8 days, 36 years)
    // 4. Mom's Birthday (Jan 5, 2027 -> 16 days, 62 years)
    assertEquals(4, upcoming.size)
    assertEquals("Certificate Celebration", upcoming[0].title)
    assertEquals(2, upcoming[0].daysUntil)

    assertEquals("Jordan's 35th Birthday Dinner", upcoming[1].title)
    assertEquals(5, upcoming[1].daysUntil)
    assertEquals(35, upcoming[1].yearsCount)

    assertEquals(MilestoneType.ANNIVERSARY, upcoming[2].milestoneType)
    assertEquals(8, upcoming[2].daysUntil)
    assertEquals(36, upcoming[2].yearsCount)

    assertEquals("Mom's Birthday", upcoming[3].title)
    assertEquals("2027-01-05", upcoming[3].nextOccurrenceDateString)
    assertEquals(16, upcoming[3].daysUntil)
    assertEquals(62, upcoming[3].yearsCount)
  }

  @Test
  fun testOverdueCheckIns_calculatesOverdueDays_excludesAsNeeded_andSortsMostOverdueFirst() {
    val nowMillis = epochForDate(2026, 12, 1)
    val dayMs = TimeUnit.DAYS.toMillis(1)

    val overdueMom = RelationshipPerson(
      id = "p_mom",
      fullName = "Elena Rivera",
      nickname = "Mom",
      roleOrTitle = "Mother",
      checkInFrequency = CheckInFrequency.WEEKLY, // 7 days
      lastContactedAt = nowMillis - (18 * dayMs) // 11 days overdue
    )
    val onTrackPartner = RelationshipPerson(
      id = "p_partner",
      fullName = "Jordan Rivera",
      checkInFrequency = CheckInFrequency.WEEKLY,
      lastContactedAt = nowMillis - (3 * dayMs) // not overdue
    )
    val asNeededUncle = RelationshipPerson(
      id = "p_uncle",
      fullName = "Uncle Leo",
      checkInFrequency = CheckInFrequency.AS_NEEDED,
      lastContactedAt = nowMillis - (200 * dayMs) // excluded
    )
    val overdueDentist = ExternalContact(
      id = "c_dentist",
      fullName = "Dr. Samira Lin",
      organization = "Bright Smile Dental",
      roleOrSpecialty = "Pediatric Dentist",
      category = RelationshipCategory.PROFESSIONAL,
      checkInFrequency = CheckInFrequency.MONTHLY, // 30 days
      lastContactedAt = nowMillis - (55 * dayMs) // 25 days overdue
    )
    val deletedContact = ExternalContact(
      id = "c_del",
      fullName = "Old Plumber",
      checkInFrequency = CheckInFrequency.WEEKLY,
      lastContactedAt = nowMillis - (90 * dayMs),
      isDeleted = true
    )

    val alerts = RelationshipEngine.computeOverdueCheckIns(
      people = listOf(overdueMom, onTrackPartner, asNeededUncle),
      externalContacts = listOf(overdueDentist, deletedContact),
      nowMillis = nowMillis
    )

    assertEquals(2, alerts.size)
    // Most overdue first: Dr. Samira Lin (25 days overdue), then Mom (11 days overdue)
    assertEquals("c_dentist", alerts[0].targetId)
    assertTrue(alerts[0].isExternalContact)
    assertEquals(55, alerts[0].daysSinceLastContact)
    assertEquals(25, alerts[0].daysOverdue)

    assertEquals("p_mom", alerts[1].targetId)
    assertFalse(alerts[1].isExternalContact)
    assertEquals(18, alerts[1].daysSinceLastContact)
    assertEquals(11, alerts[1].daysOverdue)
  }

  @Test
  fun testFamilyTreeGraph_infersGenerationsAcrossParentChildSpouseSiblingLinks() {
    val grandma = RelationshipPerson(
      id = "p_grandma",
      fullName = "Rosa Rivera",
      category = RelationshipCategory.EXTENDED_FAMILY,
      generationOffset = 0 // intentionally unset so BFS must infer -2
    )
    val mom = RelationshipPerson(
      id = "p_mom",
      fullName = "Elena Rivera",
      category = RelationshipCategory.EXTENDED_FAMILY,
      generationOffset = 0 // BFS infers -1
    )
    val alice = RelationshipPerson(
      id = "p_alice",
      fullName = "Alice Rivera",
      category = RelationshipCategory.IMMEDIATE_FAMILY,
      generationOffset = 0 // core root
    )
    val bob = RelationshipPerson(
      id = "p_bob",
      fullName = "Bob Rivera",
      category = RelationshipCategory.IMMEDIATE_FAMILY,
      generationOffset = 0
    )
    val kid = RelationshipPerson(
      id = "p_kid",
      fullName = "Mia Rivera",
      category = RelationshipCategory.IMMEDIATE_FAMILY,
      generationOffset = 1
    )

    val links = listOf(
      RelationshipLink(id = "l1", sourceId = "p_grandma", targetId = "p_mom", relationType = RelationshipLinkType.PARENT),
      RelationshipLink(id = "l2", sourceId = "p_mom", targetId = "p_alice", relationType = RelationshipLinkType.PARENT),
      RelationshipLink(id = "l3", sourceId = "p_alice", targetId = "p_bob", relationType = RelationshipLinkType.SPOUSE),
      RelationshipLink(id = "l4", sourceId = "p_alice", targetId = "p_kid", relationType = RelationshipLinkType.PARENT)
    )

    val groups = RelationshipEngine.buildFamilyTreeByGeneration(
      people = listOf(grandma, mom, alice, bob, kid),
      links = links
    )

    val genByPersonId = groups.flatMap { g -> g.nodes.map { it.person.id to g.generationIndex } }.toMap()
    assertEquals(0, genByPersonId["p_alice"])
    assertEquals(0, genByPersonId["p_bob"])
    assertEquals(-1, genByPersonId["p_mom"])
    assertEquals(-2, genByPersonId["p_grandma"])
    assertEquals(1, genByPersonId["p_kid"])

    // Verify bidirectional resolved connections on Alice
    val aliceNode = groups.flatMap { it.nodes }.first { it.person.id == "p_alice" }
    assertEquals(3, aliceNode.connections.size)
    assertTrue(aliceNode.connections.any { it.otherPersonId == "p_mom" && it.displayRelation.contains("Child") })
    assertTrue(aliceNode.connections.any { it.otherPersonId == "p_bob" && it.displayRelation.contains("Spouse") })
    assertTrue(aliceNode.connections.any { it.otherPersonId == "p_kid" && it.displayRelation.contains("Parent") })
  }

  @Test
  fun testSearchAndFiltering_acrossPeopleAndExternalContacts_withTagsAndEmergency() {
    val doc = ExternalContact(
      id = "c1",
      fullName = "Dr. Maya Patel",
      organization = "BrightSteps Pediatrics",
      roleOrSpecialty = "Pediatrician",
      category = RelationshipCategory.PROFESSIONAL,
      isEmergencyContact = true,
      tags = listOf("Doctor", "Kids", "Emergency")
    )
    val neighbor = ExternalContact(
      id = "c2",
      fullName = "Marcus Vance",
      organization = "Oak Street",
      roleOrSpecialty = "Next-Door Neighbor",
      category = RelationshipCategory.COMMUNITY,
      isEmergencyContact = false,
      tags = listOf("Neighbor", "Spare Key")
    )

    val emergencyOnly = RelationshipEngine.filterExternalContacts(
      contacts = listOf(neighbor, doc),
      query = "",
      emergencyOnly = true
    )
    assertEquals(1, emergencyOnly.size)
    assertEquals("c1", emergencyOnly.first().id)

    val tagFiltered = RelationshipEngine.filterExternalContacts(
      contacts = listOf(neighbor, doc),
      query = "",
      tagFilter = "spare key"
    )
    assertEquals(1, tagFiltered.size)
    assertEquals("c2", tagFiltered.first().id)

    val queryFiltered = RelationshipEngine.filterExternalContacts(
      contacts = listOf(neighbor, doc),
      query = "pediatrics"
    )
    assertEquals(1, queryFiltered.size)
    assertEquals("c1", queryFiltered.first().id)
  }

  @Test
  fun testRoomDaoAndRepository_crudSoftDeleteOutboxQueueAndCloudMergeProtection() = runTest {
    val personA = RelationshipPerson(
      id = "rper_a",
      householdId = "house_test",
      fullName = "Elena Rivera",
      nickname = "Mom",
      category = RelationshipCategory.EXTENDED_FAMILY,
      loveLanguage = LoveLanguage.QUALITY_TIME,
      tags = listOf("Elder", "Maternal"),
      healthScore = 5
    )
    val personB = RelationshipPerson(
      id = "rper_b",
      householdId = "house_test",
      fullName = "Alice Rivera",
      category = RelationshipCategory.IMMEDIATE_FAMILY
    )
    val link = RelationshipLink(
      id = "rlink_ab",
      householdId = "house_test",
      sourceId = personA.id,
      targetId = personB.id,
      relationType = RelationshipLinkType.PARENT
    )
    val interaction = RelationshipInteractionLog(
      id = "rint_1",
      householdId = "house_test",
      personId = personA.id,
      personName = personA.fullName,
      channel = InteractionChannel.PHONE_CALL,
      summary = "Sunday evening call",
      moodRating = 5,
      interactionTimestamp = 1_700_000_000_000L
    )
    val milestone = RelationshipMilestone(
      id = "rmil_1",
      householdId = "house_test",
      personId = personA.id,
      personName = personA.fullName,
      title = "Mom's Birthday",
      milestoneType = MilestoneType.BIRTHDAY,
      dateString = "1964-06-18"
    )
    val contact = ExternalContact(
      id = "ext_1",
      householdId = "house_test",
      fullName = "Dr. Maya Patel",
      organization = "BrightSteps Pediatrics",
      category = RelationshipCategory.PROFESSIONAL,
      isEmergencyContact = true,
      tags = listOf("Doctor", "Emergency")
    )

    // 1. Repository save writes to Room + enqueues sync_queue operations
    repository.saveRelationshipPerson(personA)
    repository.saveRelationshipPerson(personB)
    repository.saveRelationshipLink(link)
    repository.saveRelationshipInteraction(interaction)
    repository.saveRelationshipMilestone(milestone)
    repository.saveExternalContact(contact)

    assertEquals(2, repository.getCurrentRelationshipPeopleSnapshot().size)
    assertEquals(1, repository.getCurrentRelationshipLinksSnapshot().size)
    assertEquals(1, repository.getCurrentRelationshipInteractionsSnapshot().size)
    assertEquals(1, repository.getCurrentRelationshipMilestonesSnapshot().size)
    assertEquals(1, repository.getCurrentExternalContactsSnapshot().size)

    // Verify lastContactedAt updates cleanly via DAO
    database.relationshipDao().updatePersonLastContacted(
      id = personA.id,
      timestampMillis = 1_700_000_500_000L,
      updatedAt = 1_700_000_500_000L,
      syncStatus = RelationshipSyncStatus.PENDING_SYNC.name
    )
    assertEquals(1_700_000_500_000L, database.relationshipDao().getPersonById(personA.id)?.lastContactedAt)

    // 2. Stale cloud snapshot must NOT overwrite pending local offline edits in sync_queue
    val staleCloudPersonA = personA.copy(fullName = "Stale Cloud Name", healthScore = 1)
    val changed = repository.applyCloudRelationshipPeopleSnapshot(listOf(staleCloudPersonA))
    assertFalse(changed)
    assertEquals("Elena Rivera", database.relationshipDao().getPersonById(personA.id)?.fullName)

    // 3. Soft-delete hides person and associated links from active queries while preserving raw rows for sync
    repository.softDeleteRelationshipPerson(personA.id)
    val activePeople = database.relationshipDao().getActivePeopleOnce()
    assertEquals(1, activePeople.size)
    assertEquals(personB.id, activePeople.first().id)

    val rawDeleted = database.relationshipDao().getPersonById(personA.id)
    assertNotNull(rawDeleted)
    assertTrue(rawDeleted!!.isDeleted)

    val activeLinks = database.relationshipDao().getActiveLinksOnce()
    assertTrue("Links referencing soft-deleted person must be soft-deleted", activeLinks.isEmpty())

    // Outbox deduplication supersedes prior UPSERT with DELETE for rper_a
    val deduped = SyncQueueDeduplicator.deduplicateChronologically(
      database.syncQueueDao().getPendingSyncOperations()
    )
    val personAOp = deduped.first { it.effectiveOperation.entityType == "RELATIONSHIP_PERSON" && it.effectiveOperation.entityId == personA.id }
    assertEquals("DELETE", personAOp.effectiveOperation.operationType)
  }

  @Test
  fun testCloudPayloadMapper_roundTripAndFieldParityAcrossAllFiveEntities() {
    val memberUids = listOf("uid_alice", "uid_bob")
    val person = RelationshipPerson(
      id = "rper_1",
      householdId = "house_1",
      linkedFamilyMemberId = "mem_1",
      fullName = "Elena Rivera",
      nickname = "Mom",
      roleOrTitle = "Mother",
      category = RelationshipCategory.EXTENDED_FAMILY,
      generationOffset = -1,
      birthDateString = "1964-06-18",
      anniversaryDateString = "1989-09-12",
      loveLanguage = LoveLanguage.ACTS_OF_SERVICE,
      preferencesNotes = "Jasmine tea",
      sharedNotes = "Sunday brunch",
      privateNotes = "Gift idea: silk scarf",
      isPrivate = false,
      avatarColorHex = "#7C3AED",
      phone = "555-0192",
      email = "elena@example.com",
      address = "42 Oak Lane",
      tags = listOf("Family", "Elder"),
      checkInFrequency = CheckInFrequency.WEEKLY,
      lastContactedAt = 1_700_000_000_000L,
      healthScore = 5,
      updatedAt = 1_700_000_100_000L,
      createdByUid = "uid_alice",
      createdByMemberId = "mem_1",
      createdByName = "Alice"
    )
    val personPayload = RelationshipCloudPayloadMapper.personCreatePayload("uid_alice", "house_1", memberUids, person)
    val hydratedPerson = RelationshipCloudPayloadMapper.personFromCloudMap("rper_1", "house_1", personPayload)
    assertNotNull(hydratedPerson)
    assertEquals(person.fullName, hydratedPerson!!.fullName)
    assertEquals(person.loveLanguage, hydratedPerson.loveLanguage)
    assertEquals(person.tags, hydratedPerson.tags)
    assertEquals(person.healthScore, hydratedPerson.healthScore)
    assertEquals(RelationshipSyncStatus.SYNCED, hydratedPerson.syncStatus)

    val link = RelationshipLink(
      id = "rlink_1",
      householdId = "house_1",
      sourceId = "rper_1",
      targetId = "rper_2",
      relationType = RelationshipLinkType.PARENT,
      customLabel = "Mother",
      notes = "Maternal"
    )
    val linkPayload = RelationshipCloudPayloadMapper.linkCreatePayload("uid_alice", "house_1", memberUids, link)
    val hydratedLink = RelationshipCloudPayloadMapper.linkFromCloudMap("rlink_1", "house_1", linkPayload)
    assertNotNull(hydratedLink)
    assertEquals(RelationshipLinkType.PARENT, hydratedLink!!.relationType)
    assertEquals("Mother", hydratedLink.customLabel)

    val interaction = RelationshipInteractionLog(
      id = "rint_1",
      householdId = "house_1",
      personId = "rper_1",
      personName = "Elena Rivera",
      channel = InteractionChannel.VIDEO_CALL,
      summary = "Weekend catch-up",
      moodRating = 5,
      interactionTimestamp = 1_700_000_000_000L,
      followUpDateString = "2026-12-10"
    )
    val intPayload = RelationshipCloudPayloadMapper.interactionCreatePayload("uid_alice", "house_1", memberUids, interaction)
    val hydratedInt = RelationshipCloudPayloadMapper.interactionFromCloudMap("rint_1", "house_1", intPayload)
    assertNotNull(hydratedInt)
    assertEquals(InteractionChannel.VIDEO_CALL, hydratedInt!!.channel)
    assertEquals("Weekend catch-up", hydratedInt.summary)

    val milestone = RelationshipMilestone(
      id = "rmil_1",
      householdId = "house_1",
      personId = "rper_1",
      personName = "Elena Rivera",
      title = "Mom's 65th Birthday",
      milestoneType = MilestoneType.BIRTHDAY,
      dateString = "2026-06-18",
      isRecurringYearly = true,
      reminderDaysBefore = 14
    )
    val milPayload = RelationshipCloudPayloadMapper.milestoneCreatePayload("uid_alice", "house_1", memberUids, milestone)
    val hydratedMil = RelationshipCloudPayloadMapper.milestoneFromCloudMap("rmil_1", "house_1", milPayload)
    assertNotNull(hydratedMil)
    assertEquals(14, hydratedMil!!.reminderDaysBefore)
    assertEquals(MilestoneType.BIRTHDAY, hydratedMil.milestoneType)

    val contact = ExternalContact(
      id = "ext_1",
      householdId = "house_1",
      fullName = "Dr. Maya Patel",
      organization = "BrightSteps Pediatrics",
      roleOrSpecialty = "Pediatrician",
      category = RelationshipCategory.PROFESSIONAL,
      phone = "555-0144",
      isEmergencyContact = true,
      tags = listOf("Doctor", "Emergency"),
      checkInFrequency = CheckInFrequency.QUARTERLY,
      nextFollowUpDateString = "2027-02-01"
    )
    val extPayload = RelationshipCloudPayloadMapper.externalContactCreatePayload("uid_alice", "house_1", memberUids, contact)
    val hydratedExt = RelationshipCloudPayloadMapper.externalContactFromCloudMap("ext_1", "house_1", extPayload)
    assertNotNull(hydratedExt)
    assertTrue(hydratedExt!!.isEmergencyContact)
    assertEquals("BrightSteps Pediatrics", hydratedExt.organization)
    assertEquals(listOf("Doctor", "Emergency"), hydratedExt.tags)
    assertEquals(memberUids, extPayload["visibleToUids"])

    // Private person must restrict visibleToUids to the owner UID only
    val privatePersonPayload = RelationshipCloudPayloadMapper.personCreatePayload(
      uid = "uid_alice",
      householdId = "house_1",
      memberUids = memberUids,
      person = person.copy(isPrivate = true)
    )
    assertEquals(listOf("uid_alice"), privatePersonPayload["visibleToUids"])
  }

  @Test
  fun testDateValidationAndOrdinalFormatting_auditRegressions() {
    assertEquals("2026-06-05", RelationshipEngine.normalizeAndValidateIsoDate("2026-6-5"))
    assertEquals("2024-02-29", RelationshipEngine.normalizeAndValidateIsoDate("2024-02-29"))
    assertNull(RelationshipEngine.normalizeAndValidateIsoDate("2025-02-29")) // non-leap year
    assertNull(RelationshipEngine.normalizeAndValidateIsoDate("2026-02-31")) // invalid day
    assertNull(RelationshipEngine.normalizeAndValidateIsoDate("2026-13-01")) // invalid month
    assertNull(RelationshipEngine.normalizeAndValidateIsoDate("12/25/1990")) // wrong format

    assertEquals("Turns 62", RelationshipEngine.formatMilestoneYearsLabel(MilestoneType.BIRTHDAY, 62))
    assertEquals("1st yr", RelationshipEngine.formatMilestoneYearsLabel(MilestoneType.ANNIVERSARY, 1))
    assertEquals("2nd yr", RelationshipEngine.formatMilestoneYearsLabel(MilestoneType.ANNIVERSARY, 2))
    assertEquals("3rd yr", RelationshipEngine.formatMilestoneYearsLabel(MilestoneType.ANNIVERSARY, 3))
    assertEquals("11th yr", RelationshipEngine.formatMilestoneYearsLabel(MilestoneType.ANNIVERSARY, 11))
    assertEquals("12th yr", RelationshipEngine.formatMilestoneYearsLabel(MilestoneType.ANNIVERSARY, 12))
    assertEquals("13th yr", RelationshipEngine.formatMilestoneYearsLabel(MilestoneType.ANNIVERSARY, 13))
    assertEquals("21st yr", RelationshipEngine.formatMilestoneYearsLabel(MilestoneType.ANNIVERSARY, 21))
    assertEquals("", RelationshipEngine.formatMilestoneYearsLabel(MilestoneType.ANNIVERSARY, null))
    assertEquals("", RelationshipEngine.formatMilestoneYearsLabel(MilestoneType.ANNIVERSARY, 0))
  }

  @Test
  fun testUpcomingDates_dstSpringForwardLeapDayAndDistinctRelativesSharingAnniversary() {
    // Anchor on Mar 5, 2026 (crosses US Spring-Forward DST on Mar 8, 2026 -> Mar 15 must be exact 10 days, not 9)
    val march5 = epochForDate(2026, 3, 5)
    val sister = RelationshipPerson(
      id = "p_sister",
      fullName = "Clara Diaz",
      category = RelationshipCategory.EXTENDED_FAMILY,
      anniversaryDateString = "2020-03-15"
    )
    val friend = RelationshipPerson(
      id = "p_friend",
      fullName = "Samira Patel",
      category = RelationshipCategory.FRIEND,
      anniversaryDateString = "2018-03-15"
    )
    // Immediate family couple sharing the same anniversary date should deduplicate to a single entry
    val spouseA = RelationshipPerson(
      id = "p_spouse_a",
      fullName = "Alice Rivera",
      category = RelationshipCategory.IMMEDIATE_FAMILY,
      anniversaryDateString = "2015-03-20"
    )
    val spouseB = RelationshipPerson(
      id = "p_spouse_b",
      fullName = "Bob Rivera",
      category = RelationshipCategory.IMMEDIATE_FAMILY,
      anniversaryDateString = "2015-03-20"
    )
    val upcoming = RelationshipEngine.computeUpcomingDates(
      people = listOf(sister, friend, spouseA, spouseB),
      milestones = emptyList(),
      windowDays = 30,
      nowMillis = march5
    )

    val mar15Items = upcoming.filter { it.nextOccurrenceDateString == "2026-03-15" }
    assertEquals(2, mar15Items.size)
    assertTrue(mar15Items.all { it.daysUntil == 10 })

    val mar20Items = upcoming.filter { it.nextOccurrenceDateString == "2026-03-20" }
    assertEquals(1, mar20Items.size)
    assertEquals(15, mar20Items.first().daysUntil)

    // Leap-day birthday in non-leap year 2026 clamps cleanly to Feb 28
    val feb20 = epochForDate(2026, 2, 20)
    val leapBaby = RelationshipPerson(
      id = "p_leap",
      fullName = "Leo Leap",
      birthDateString = "2000-02-29"
    )
    val leapUpcoming = RelationshipEngine.computeUpcomingDates(
      people = listOf(leapBaby),
      milestones = emptyList(),
      windowDays = 15,
      nowMillis = feb20
    )
    assertEquals(1, leapUpcoming.size)
    assertEquals("2026-02-28", leapUpcoming.first().nextOccurrenceDateString)
    assertEquals(8, leapUpcoming.first().daysUntil)
  }

  @Test
  fun testOverdueCheckIns_skipsUnsetZeroTimestampBaseline_andProductExpiryIsDstSafe() {
    val nowMillis = epochForDate(2026, 3, 5)
    val uninitialized = RelationshipPerson(
      id = "p_zero",
      fullName = "Imported Legacy Record",
      checkInFrequency = CheckInFrequency.WEEKLY,
      lastContactedAt = 0L,
      createdAt = 0L
    )
    val alerts = RelationshipEngine.computeOverdueCheckIns(
      people = listOf(uninitialized),
      externalContacts = emptyList(),
      nowMillis = nowMillis
    )
    assertTrue("Zero-timestamp records must not produce ~20,000-day overdue alerts", alerts.isEmpty())

    // BodyCare expiry across Spring DST (Mar 5 -> Mar 15 = exact 10 days remaining)
    val product = BodyCareProduct(
      id = "bp_1",
      name = "SPF 50 Sunscreen",
      expiryDate = "2026-03-15"
    )
    val status = WardrobeBodyCareEngine.assessProductExpiry(
      product = product,
      todayDate = "2026-03-05",
      warningDays = 30
    )
    assertEquals(10, status.daysRemaining)
    assertEquals(ProductExpiryState.EXPIRING_SOON, status.state)
  }

  @Test
  fun testSoftDeletePersonEnqueuesLinkDeletes_andInteractionUpdatesExternalContactFollowUp() = runTest {
    val personA = RelationshipPerson(id = "rper_1", householdId = "house_1", fullName = "Elena")
    val personB = RelationshipPerson(id = "rper_2", householdId = "house_1", fullName = "Alice")
    val link = RelationshipLink(
      id = "rlink_cascade",
      householdId = "house_1",
      sourceId = personA.id,
      targetId = personB.id,
      relationType = RelationshipLinkType.PARENT
    )
    val contact = ExternalContact(
      id = "ext_doc",
      householdId = "house_1",
      fullName = "Dr. Patel",
      nextFollowUpDateString = ""
    )

    repository.saveRelationshipPerson(personA)
    repository.saveRelationshipPerson(personB)
    repository.saveRelationshipLink(link)
    repository.saveExternalContact(contact)

    val affectedLinks = repository.softDeleteRelationshipPerson(personA.id)
    assertEquals(listOf("rlink_cascade"), affectedLinks)

    val deduped = SyncQueueDeduplicator.deduplicateChronologically(
      database.syncQueueDao().getPendingSyncOperations()
    )
    val linkDeleteOp = deduped.firstOrNull {
      it.effectiveOperation.entityType == "RELATIONSHIP_LINK" && it.effectiveOperation.entityId == "rlink_cascade"
    }
    assertNotNull("Cascade soft-deleted link must enqueue a RELATIONSHIP_LINK DELETE mutation", linkDeleteOp)
    assertEquals("DELETE", linkDeleteOp!!.effectiveOperation.operationType)

    val interaction = RelationshipInteractionLog(
      id = "rint_ext",
      householdId = "house_1",
      externalContactId = contact.id,
      personName = contact.fullName,
      channel = InteractionChannel.PHONE_CALL,
      summary = "Booked annual checkup",
      interactionTimestamp = 1_750_000_000_000L,
      followUpDateString = "2026-09-01"
    )
    repository.saveRelationshipInteraction(interaction)
    val updatedContact = repository.getExternalContactById(contact.id)
    assertNotNull(updatedContact)
    assertEquals(1_750_000_000_000L, updatedContact!!.lastContactedAt)
    assertEquals("2026-09-01", updatedContact.nextFollowUpDateString)
  }

  @Test
  fun testGiftBudgetPlan_shareTimesBudgetDividedByYearlyGifts_andOverrideExclusion() {
    val annualBudgetCents = 100_000 // $1,000.00
    val partner = RelationshipPerson(
      id = "p_partner",
      fullName = "Jordan Lee",
      birthDateString = "1990-05-12",
      anniversaryDateString = "2018-09-20",
      giftEligible = true,
      giftAllocationPercent = 40.0 // $400/yr across 2 gifts (bday + anniv) = $200/gift
    )
    val child = RelationshipPerson(
      id = "p_child",
      fullName = "Maya Lee",
      birthDateString = "2019-04-02",
      giftEligible = true,
      giftAllocationPercent = 30.0,
      giftsPerYearOverride = 3 // $300/yr across 3 gifts = $100/gift
    )
    val ineligiblePerson = RelationshipPerson(
      id = "p_skip",
      fullName = "Acquaintance",
      birthDateString = "1985-08-10",
      giftEligible = false,
      giftAllocationPercent = 50.0 // excluded because giftEligible = false
    )
    val mentor = ExternalContact(
      id = "ext_mentor",
      fullName = "Coach Sam",
      giftEligible = true,
      giftAllocationPercent = 10.0, // $100/yr, default 1 gift = $100/gift
      preferredCareChannel = CareChannel.WHATSAPP
    )

    val plan = RelationshipEngine.computeGiftBudgetPlan(
      annualGiftBudgetCents = annualBudgetCents,
      people = listOf(partner, child, ineligiblePerson),
      milestones = emptyList(),
      externalContacts = listOf(mentor)
    )

    assertEquals(80.0, plan.totalAllocatedPercent, 0.01)
    assertEquals(20.0, plan.unallocatedPercent, 0.01)
    assertFalse(plan.isBalancedExact)
    assertFalse(plan.isOverAllocated)
    assertEquals(80_000, plan.totalAllocatedCents)
    assertEquals(20_000, plan.unallocatedCents)
    assertEquals(6, plan.totalGiftsThisYear) // 2 + 3 + 1

    val partnerAlloc = plan.allocations.first { it.targetId == partner.id }
    assertEquals(2, partnerAlloc.yearlyGiftsCount)
    assertEquals(40_000, partnerAlloc.annualGiftAllowanceCents)
    assertEquals(20_000, partnerAlloc.perGiftAmountCents)

    val childAlloc = plan.allocations.first { it.targetId == child.id }
    assertEquals(3, childAlloc.yearlyGiftsCount)
    assertEquals(30_000, childAlloc.annualGiftAllowanceCents)
    assertEquals(10_000, childAlloc.perGiftAmountCents)

    val skipAlloc = plan.allocations.first { it.targetId == ineligiblePerson.id }
    assertFalse(skipAlloc.giftEligible)
    assertEquals(0, skipAlloc.perGiftAmountCents)

    val mentorAlloc = plan.allocations.first { it.targetId == mentor.id }
    assertEquals(1, mentorAlloc.yearlyGiftsCount)
    assertEquals(10_000, mentorAlloc.perGiftAmountCents)
  }

  @Test
  fun testAutoBalanceAndEqualSplitGiftPercentages_sumToExactHundredPercent() {
    val p1 = RelationshipPerson(id = "p1", fullName = "Alice", giftEligible = true, giftAllocationPercent = 30.0)
    val p2 = RelationshipPerson(id = "p2", fullName = "Bob", giftEligible = true, giftAllocationPercent = 30.0)
    val p3 = RelationshipPerson(id = "p3", fullName = "Cara", giftEligible = true, giftAllocationPercent = 20.0)
    val pSkip = RelationshipPerson(id = "p4", fullName = "Skip", giftEligible = false, giftAllocationPercent = 25.0)
    val c1 = ExternalContact(id = "c1", fullName = "Mentor", giftEligible = true, giftAllocationPercent = 0.0)

    val (balancedPeople, balancedContacts) = RelationshipEngine.autoBalanceGiftPercentages(
      people = listOf(p1, p2, p3, pSkip),
      externalContacts = listOf(c1)
    )
    val balancedSum = balancedPeople.filter { it.giftEligible }.sumOf { it.giftAllocationPercent } +
      balancedContacts.filter { it.giftEligible }.sumOf { it.giftAllocationPercent }
    assertEquals(100.0, balancedSum, 0.001)
    assertEquals(0.0, balancedPeople.first { it.id == "p4" }.giftAllocationPercent, 0.001)

    // Zero-sum fallback distributes evenly across eligible entries
    val zeroPeople = listOf(
      p1.copy(giftAllocationPercent = 0.0),
      p2.copy(giftAllocationPercent = 0.0),
      p3.copy(giftAllocationPercent = 0.0)
    )
    val (zeroBalanced, _) = RelationshipEngine.autoBalanceGiftPercentages(zeroPeople, emptyList())
    assertEquals(100.0, zeroBalanced.sumOf { it.giftAllocationPercent }, 0.001)
    assertTrue(zeroBalanced.all { it.giftAllocationPercent in 33.3..33.4 })

    // Equal split across 3 people + 1 contact = 25% each
    val (equalPeople, equalContacts) = RelationshipEngine.splitGiftPercentagesEqually(
      people = listOf(p1, p2, p3, pSkip),
      externalContacts = listOf(c1)
    )
    val equalSum = equalPeople.filter { it.giftEligible }.sumOf { it.giftAllocationPercent } +
      equalContacts.filter { it.giftEligible }.sumOf { it.giftAllocationPercent }
    assertEquals(100.0, equalSum, 0.001)
    assertEquals(25.0, equalPeople.first { it.id == "p1" }.giftAllocationPercent, 0.01)
    assertEquals(25.0, equalContacts.first().giftAllocationPercent, 0.01)
  }

  @Test
  fun testCareOutreachHelper_formattingNormalizationAndMessageDrafts() {
    assertEquals("$1,200", CareOutreachHelper.formatGiftAmount(120_000, "$"))
    assertEquals("€45.50", CareOutreachHelper.formatGiftAmount(4_550, "€"))
    assertEquals("25%", CareOutreachHelper.formatPercentLabel(25.0))
    assertEquals("33.3%", CareOutreachHelper.formatPercentLabel(33.34))

    assertEquals("15551234567", CareOutreachHelper.normalizePhoneDigits("(555) 123-4567"))
    assertEquals("447911123456", CareOutreachHelper.normalizePhoneDigits("+44 7911 123456"))
    assertEquals("maya_art", CareOutreachHelper.normalizeInstagramHandle(" @maya_art "))

    val draft = CareOutreachHelper.buildCareMessage(
      personName = "Elena Vance",
      occasionTitle = "Elena's Birthday",
      milestoneType = MilestoneType.BIRTHDAY,
      yearsCount = 62,
      channel = CareChannel.EMAIL,
      preferencesNotes = "jasmine tea and mystery novels",
      daysUntil = 0
    )
    assertTrue(draft.subject.contains("Happy Birthday, Elena"))
    assertTrue(draft.body.contains("62nd"))
    assertTrue(draft.body.contains("jasmine tea"))
    assertTrue(draft.body.contains("Warmly"))

    val callDraft = CareOutreachHelper.buildCareMessage(
      personName = "Marcus Lee",
      occasionTitle = "Weekly Catchup",
      channel = CareChannel.CALL
    )
    assertTrue(callDraft.body.startsWith("Call Talking Points"))
  }

  @Test
  fun testNotificationEngine_respectsRelationshipSettingsAndIncludesGiftAmount() {
    val nowMillis = epochForDate(2026, 6, 1)
    val person = RelationshipPerson(
      id = "p_bday",
      fullName = "Grandma Rose",
      birthDateString = "1955-06-10", // 9 days after June 1
      preferredCareChannel = CareChannel.WHATSAPP,
      giftEligible = true,
      giftAllocationPercent = 25.0
    )

    val queueWith14DayLead = NotificationEngine.buildUnifiedUpcomingQueue(
      plannedMeals = emptyList(),
      recipesMap = emptyMap(),
      inventory = emptyList(),
      groceryItems = emptyList(),
      chores = emptyList(),
      wardrobeItems = emptyList(),
      bodyCareRoutines = emptyList(),
      bodyCareProducts = emptyList(),
      reminderSettings = ReminderSettings(relationshipRemindersEnabled = true, relationshipLeadDays = 14),
      devicePrefs = DeviceNotificationPreferences(householdUpdatesEnabled = true),
      relationshipPeople = listOf(person),
      annualGiftBudgetCents = 100_000, // 25% of $1,000 = $250
      currencySymbol = "$",
      nowMillis = nowMillis
    )
    val relAlert = queueWith14DayLead.firstOrNull { it.category == ReminderCategory.RELATIONSHIP_DATE }
    assertNotNull(relAlert)
    assertTrue(relAlert!!.subtitle.contains("Gift $250"))
    assertTrue(relAlert.subtitle.contains("WhatsApp"))

    // Shorter 5-day lead excludes a date 9 days away
    val queueWith5DayLead = NotificationEngine.buildUnifiedUpcomingQueue(
      plannedMeals = emptyList(),
      recipesMap = emptyMap(),
      inventory = emptyList(),
      groceryItems = emptyList(),
      chores = emptyList(),
      wardrobeItems = emptyList(),
      bodyCareRoutines = emptyList(),
      bodyCareProducts = emptyList(),
      reminderSettings = ReminderSettings(relationshipRemindersEnabled = true, relationshipLeadDays = 5),
      devicePrefs = DeviceNotificationPreferences(householdUpdatesEnabled = true),
      relationshipPeople = listOf(person),
      annualGiftBudgetCents = 100_000,
      nowMillis = nowMillis
    )
    assertTrue(queueWith5DayLead.none { it.id == "rem_rel_date_bday_p_bday" })

    // Disabling relationshipRemindersEnabled suppresses all relationship alerts
    val queueDisabled = NotificationEngine.buildUnifiedUpcomingQueue(
      plannedMeals = emptyList(),
      recipesMap = emptyMap(),
      inventory = emptyList(),
      groceryItems = emptyList(),
      chores = emptyList(),
      wardrobeItems = emptyList(),
      bodyCareRoutines = emptyList(),
      bodyCareProducts = emptyList(),
      reminderSettings = ReminderSettings(relationshipRemindersEnabled = false, relationshipLeadDays = 14),
      devicePrefs = DeviceNotificationPreferences(householdUpdatesEnabled = true),
      relationshipPeople = listOf(person),
      annualGiftBudgetCents = 100_000,
      nowMillis = nowMillis
    )
    assertTrue(queueDisabled.none { it.category == ReminderCategory.RELATIONSHIP_DATE })
  }

  @Test
  fun testMigration19To20_addsCareChannelAndGiftBudgetColumnsNonDestructively() {
    val dbFile = File(context.cacheDir, "test_mig_19_20.db")
    if (dbFile.exists()) dbFile.delete()

    val config = SupportSQLiteOpenHelper.Configuration.builder(context)
      .name(dbFile.name)
      .callback(object : SupportSQLiteOpenHelper.Callback(19) {
        override fun onCreate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `relationship_people` (
              `id` TEXT NOT NULL,
              `householdId` TEXT NOT NULL,
              `fullName` TEXT NOT NULL,
              `nickname` TEXT NOT NULL,
              `roleOrTitle` TEXT NOT NULL,
              `category` TEXT NOT NULL,
              `birthDateString` TEXT NOT NULL,
              `anniversaryDateString` TEXT NOT NULL,
              `phone` TEXT NOT NULL,
              `email` TEXT NOT NULL,
              `loveLanguage` TEXT NOT NULL,
              `checkInFrequency` TEXT NOT NULL,
              `lastContactedAt` INTEGER NOT NULL,
              `preferencesNotes` TEXT NOT NULL,
              `privateNotes` TEXT NOT NULL,
              `avatarColorHex` TEXT NOT NULL,
              `linkedFamilyMemberId` TEXT,
              `generationHint` INTEGER NOT NULL,
              `createdAt` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL,
              `isDeleted` INTEGER NOT NULL,
              `syncStatus` TEXT NOT NULL,
              PRIMARY KEY(`id`)
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `relationship_milestones` (
              `id` TEXT NOT NULL,
              `householdId` TEXT NOT NULL,
              `personId` TEXT NOT NULL,
              `personName` TEXT NOT NULL,
              `title` TEXT NOT NULL,
              `milestoneType` TEXT NOT NULL,
              `dateString` TEXT NOT NULL,
              `isRecurringYearly` INTEGER NOT NULL,
              `reminderLeadDays` INTEGER NOT NULL,
              `notes` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL,
              `isDeleted` INTEGER NOT NULL,
              `syncStatus` TEXT NOT NULL,
              PRIMARY KEY(`id`)
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `external_contacts` (
              `id` TEXT NOT NULL,
              `householdId` TEXT NOT NULL,
              `fullName` TEXT NOT NULL,
              `category` TEXT NOT NULL,
              `organizationOrRole` TEXT NOT NULL,
              `phone` TEXT NOT NULL,
              `email` TEXT NOT NULL,
              `addressOrNotes` TEXT NOT NULL,
              `tags` TEXT NOT NULL,
              `checkInFrequency` TEXT NOT NULL,
              `lastContactedAt` INTEGER NOT NULL,
              `nextFollowUpDateString` TEXT NOT NULL,
              `isEmergencyContact` INTEGER NOT NULL,
              `createdAt` INTEGER NOT NULL,
              `updatedAt` INTEGER NOT NULL,
              `isDeleted` INTEGER NOT NULL,
              `syncStatus` TEXT NOT NULL,
              PRIMARY KEY(`id`)
            )
            """.trimIndent()
          )
          db.execSQL(
            "INSERT INTO `relationship_people` VALUES ('rper_1','house_1','Elena','','Mom','IMMEDIATE_FAMILY','1964-06-15','','','','QUALITY_TIME','WEEKLY',0,'','','#10B981',NULL,-1,1,1,0,'SYNCED')"
          )
        }

        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
      })
      .build()

    val helper = FrameworkSQLiteOpenHelperFactory().create(config)
    val db = helper.writableDatabase
    AppDatabase.MIGRATION_19_20.migrate(db)

    fun readCols(table: String): Set<String> {
      val cols = mutableSetOf<String>()
      db.query("PRAGMA table_info(`$table`)").use { cursor ->
        val idx = cursor.getColumnIndex("name")
        while (cursor.moveToNext()) cols.add(cursor.getString(idx))
      }
      return cols
    }

    val peopleCols = readCols("relationship_people")
    assertTrue(peopleCols.containsAll(listOf("whatsappNumber", "instagramHandle", "preferredCareChannel", "giftEligible", "giftAllocationPercent", "giftsPerYearOverride", "giftIdeas", "giftStatus")))

    val milestoneCols = readCols("relationship_milestones")
    assertTrue(milestoneCols.containsAll(listOf("careActionType", "includeGift", "giftStatus")))

    val contactCols = readCols("external_contacts")
    assertTrue(contactCols.containsAll(listOf("whatsappNumber", "instagramHandle", "preferredCareChannel", "giftEligible", "giftAllocationPercent", "giftsPerYearOverride", "giftIdeas", "giftStatus")))

    // Existing row survives with expected default values
    db.query("SELECT fullName, preferredCareChannel, giftEligible, giftAllocationPercent FROM `relationship_people` WHERE id = 'rper_1'").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals("Elena", c.getString(0))
      assertEquals("WHATSAPP", c.getString(1))
      assertEquals(1, c.getInt(2))
      assertEquals(0.0, c.getDouble(3), 0.001)
    }

    db.close()
    helper.close()
    dbFile.delete()
  }

  @Test
  fun testCareOutreachHelper_ordinalFormattingEdgeCases() {
    assertEquals("1st", CareOutreachHelper.formatOrdinal(1))
    assertEquals("2nd", CareOutreachHelper.formatOrdinal(2))
    assertEquals("3rd", CareOutreachHelper.formatOrdinal(3))
    assertEquals("4th", CareOutreachHelper.formatOrdinal(4))
    assertEquals("11th", CareOutreachHelper.formatOrdinal(11))
    assertEquals("12th", CareOutreachHelper.formatOrdinal(12))
    assertEquals("13th", CareOutreachHelper.formatOrdinal(13))
    assertEquals("21st", CareOutreachHelper.formatOrdinal(21))
    assertEquals("22nd", CareOutreachHelper.formatOrdinal(22))
    assertEquals("23rd", CareOutreachHelper.formatOrdinal(23))
    assertEquals("62nd", CareOutreachHelper.formatOrdinal(62))
    assertEquals("111th", CareOutreachHelper.formatOrdinal(111))
  }

  @Test
  fun testAppBrandingConfig_usesFamilyOSDefaultAndMigratesLegacyDefaultOnly() {
    assertEquals("FamilyOS", AppBrandingConfig.DEFAULT_APP_NAME)
    assertEquals("FamilyOS", AppBrandingConfig().effectiveAppName)

    val migrated = AppBrandingConfig(appName = AppBrandingConfig.LEGACY_DEFAULT_APP_NAME).sanitized()
    assertEquals("FamilyOS", migrated.appName)
    assertEquals("FamilyOS", migrated.effectiveAppName)

    val customKept = AppBrandingConfig(appName = "Rivera Home").sanitized()
    assertEquals("Rivera Home", customKept.appName)
    assertEquals("Rivera Home", customKept.effectiveAppName)
  }

  @Test
  fun testFullBackupSnapshot_roundTripsAndRestoresRelationshipsAndSuiteData() = runTest {
    val person = RelationshipPerson(
      id = "rper_backup_1",
      householdId = "house_1",
      fullName = "Grandma Rose",
      birthDateString = "1955-06-10",
      preferredCareChannel = CareChannel.WHATSAPP,
      giftEligible = true,
      giftAllocationPercent = 33.3
    )
    val contact = ExternalContact(
      id = "ext_backup_1",
      householdId = "house_1",
      fullName = "Dr. Maya Lin",
      roleOrSpecialty = "Pediatrician",
      giftEligible = true,
      giftAllocationPercent = 16.7
    )
    val maintenance = MaintenanceTask(
      id = "maint_1",
      title = "HVAC Filter Check",
      systemCategory = MaintenanceSystemCategory.HVAC,
      dueDateString = "2026-06-15"
    )
    val note = HouseholdNote(
      id = "note_1",
      title = "Emergency Contact Sheet",
      body = "Call Dr. Lin first"
    )

    val snapshot = HouseholdBackupSnapshot(
      householdName = "FamilyOS Home",
      relationshipPeople = listOf(person),
      externalContacts = listOf(contact),
      maintenanceTasks = listOf(maintenance),
      householdNotes = listOf(note)
    )
    val json = StorageBackupManager.serializeSnapshot(snapshot)
    val decoded = StorageBackupManager.deserializeSnapshot(json)
    assertNotNull(decoded)
    assertEquals("FamilyOS Home", decoded!!.householdName)
    assertEquals(1, decoded.relationshipPeople.size)
    assertEquals(33.3, decoded.relationshipPeople.first().giftAllocationPercent, 0.001)
    assertEquals(1, decoded.externalContacts.size)
    assertEquals(1, decoded.maintenanceTasks.size)
    assertEquals(1, decoded.householdNotes.size)

    repository.restoreFromBackupSnapshot(decoded)
    val restoredPeople = database.relationshipDao().getActivePeopleOnce()
    val restoredContacts = database.relationshipDao().getActiveExternalContactsOnce()
    val restoredTasks = database.householdSuiteDao().getAllMaintenanceTasksOnce()
    val restoredNotes = database.householdSuiteDao().getAllHouseholdNotesOnce()

    assertEquals(1, restoredPeople.size)
    assertEquals("Grandma Rose", restoredPeople.first().fullName)
    assertEquals(1, restoredContacts.size)
    assertEquals("Dr. Maya Lin", restoredContacts.first().fullName)
    assertEquals(1, restoredTasks.size)
    assertEquals(1, restoredNotes.size)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w480dp-h1000dp")
  fun testPeacefulCoverScreen_showsRelationshipsPortalAndCarePreviewAndHandlesClicks() {
    var enteredRelationships = false
    val upcoming = listOf(
      UpcomingRelationshipDate(
        id = "up_1",
        title = "Elena's Birthday",
        personId = "p1",
        personName = "Elena Rivera",
        milestoneType = MilestoneType.BIRTHDAY,
        originalDateString = "1964-06-15",
        nextOccurrenceDateString = "2026-06-15",
        daysUntil = 3,
        yearsCount = 62,
        perGiftAmountCents = 15_000,
        preferredCareChannel = CareChannel.WHATSAPP
      )
    )

    composeTestRule.setContent {
      MyApplicationTheme {
        var showCategoryHub by remember { mutableStateOf(false) }
        if (!showCategoryHub) {
          PeacefulCoverScreen(
            householdName = "Rivera Home",
            activePersonName = "Jordan",
            todayMealCount = 2,
            recipeCount = 12,
            relationshipCount = 6,
            upcomingRelationshipDates = upcoming,
            overdueCheckInsCount = 1,
            currencySymbol = "$",
            isDeviceOnline = true,
            onOpenSystemCategories = { showCategoryHub = true },
            onEnterSpace = {},
            onEnterRelationships = { enteredRelationships = true }
          )
        } else {
          SystemCategoryHubScreen(
            householdName = "Rivera Home",
            activePersonName = "Jordan",
            appBranding = AppBrandingConfig(),
            appSettings = AppSettings(),
            todayMealCount = 2,
            recipeCount = 12,
            choresDueCount = 3,
            wardrobeItemCount = 8,
            wardrobeWashCount = 1,
            bodyCareRoutineCount = 2,
            bodyCareRefillCount = 0,
            libraryBooksCount = 5,
            growthGoalsCount = 2,
            activeChecklistsCount = 2,
            openChecklistItemsCount = 4,
            openRoutinesCount = 1,
            totalRoutinesCount = 2,
            relationshipCount = 6,
            upcomingRelationshipDates = upcoming,
            overdueCheckInsCount = 1,
            currencySymbol = "$",
            onBackToCover = { showCategoryHub = false },
            onFocusCategoryAndNavigate = { _, action -> action() },
            onToggleCategoryInSidebar = {},
            onApplyPresetCategories = {},
            onEnterWithCurrentSidebarSelection = {},
            onEnterDashboard = {},
            onEnterSpace = {},
            onEnterFinance = {},
            onEnterCalendar = {},
            onEnterChecklists = {},
            onEnterRoutines = {},
            onEnterGoals = {},
            onEnterRelationships = { enteredRelationships = true },
            onEnterMaintenance = {},
            onEnterAiAndTools = {}
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("btn_cover_open_system_categories").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("cover_upcoming_care_preview").assertIsDisplayed()
    composeTestRule.onNodeWithText("Elena's Birthday", substring = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_cover_enter_relationships").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertTrue(enteredRelationships)
  }
}

