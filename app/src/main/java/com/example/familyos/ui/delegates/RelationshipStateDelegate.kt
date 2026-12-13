package com.example.familyos.ui.delegates

import com.example.familyos.data.remote.HouseholdWorkspaceSyncRepository
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.domain.GenerationGroup
import com.example.familyos.domain.GiftBudgetPlan
import com.example.familyos.domain.OverdueCheckInAlert
import com.example.familyos.domain.RelationshipEngine
import com.example.familyos.domain.RelationshipHealthSummary
import com.example.familyos.domain.UpcomingRelationshipDate
import com.example.familyos.domain.WardrobeBodyCareEngine
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.AuthSessionState
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.GiftStatus
import com.example.familyos.model.InteractionChannel
import com.example.familyos.model.RelationshipCategory
import com.example.familyos.model.RelationshipInteractionLog
import com.example.familyos.model.RelationshipLink
import com.example.familyos.model.RelationshipMilestone
import com.example.familyos.model.RelationshipPerson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class RelationshipsTab(val title: String, val shortLabel: String) {
  OVERVIEW_BONDS("Overview & Bonds", "Bonds"),
  FAMILY_TREE("Family Tree", "Tree"),
  EXTERNAL_NETWORK("External Network", "Network"),
  SOCIAL_MASTERY("Communication & Leadership", "Mastery")
}

/**
 * Modular state-holder delegate for the Relationships System:
 * Core & Household Bonds, Extended Family & Heritage Map, and External Network CRM.
 */
class RelationshipStateDelegate(
  private val scope: CoroutineScope,
  private val repository: MealPlanningRepository,
  private val workspaceSyncRepo: HouseholdWorkspaceSyncRepository,
  authSessionState: StateFlow<AuthSessionState>,
  private val foodBudgetFlow: StateFlow<FoodBudget>,
  private val onUpdateAnnualGiftBudget: (Int) -> Unit,
  private val currentHouseholdId: () -> String,
  private val currentActorAttribution: () -> Triple<String, String, String>,
  private val showBanner: (String) -> Unit,
  private val launchCloudSync: (
    clearQueueEntities: List<Pair<String, String>>,
    activityCategory: ActivityCategory?,
    activityAction: ActivityAction,
    activitySummary: String?,
    activityDeepLink: String?,
    block: suspend (householdId: String, memberUids: List<String>) -> Unit
  ) -> Unit
) {

  val people: StateFlow<List<RelationshipPerson>> =
    combine(repository.allRelationshipPeople, authSessionState) { items, auth ->
      val uid = (auth as? AuthSessionState.SignedIn)?.uid
      items.filter { WardrobeBodyCareEngine.isVisibleToUser(it.isPrivate, it.createdByUid, uid) }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val links: StateFlow<List<RelationshipLink>> =
    repository.allRelationshipLinks
      .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val interactions: StateFlow<List<RelationshipInteractionLog>> =
    combine(repository.allRelationshipInteractions, authSessionState) { items, auth ->
      val uid = (auth as? AuthSessionState.SignedIn)?.uid
      items.filter { WardrobeBodyCareEngine.isVisibleToUser(it.isPrivate, it.createdByUid, uid) }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val milestones: StateFlow<List<RelationshipMilestone>> =
    combine(repository.allRelationshipMilestones, authSessionState) { items, auth ->
      val uid = (auth as? AuthSessionState.SignedIn)?.uid
      items.filter { WardrobeBodyCareEngine.isVisibleToUser(it.isPrivate, it.createdByUid, uid) }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val externalContacts: StateFlow<List<ExternalContact>> =
    combine(repository.allExternalContacts, authSessionState) { items, auth ->
      val uid = (auth as? AuthSessionState.SignedIn)?.uid
      items.filter { WardrobeBodyCareEngine.isVisibleToUser(it.isPrivate, it.createdByUid, uid) }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _selectedTab = MutableStateFlow(RelationshipsTab.OVERVIEW_BONDS)
  val selectedTab: StateFlow<RelationshipsTab> = _selectedTab.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _selectedCategoryFilter = MutableStateFlow<RelationshipCategory?>(null)
  val selectedCategoryFilter: StateFlow<RelationshipCategory?> = _selectedCategoryFilter.asStateFlow()

  private val _selectedTagFilter = MutableStateFlow<String?>(null)
  val selectedTagFilter: StateFlow<String?> = _selectedTagFilter.asStateFlow()

  private val _emergencyOnlyFilter = MutableStateFlow(false)
  val emergencyOnlyFilter: StateFlow<Boolean> = _emergencyOnlyFilter.asStateFlow()

  val upcomingDates: StateFlow<List<UpcomingRelationshipDate>> =
    combine(people, milestones, foodBudgetFlow, externalContacts) { p, m, budget, contacts ->
      RelationshipEngine.computeUpcomingDates(
        people = p,
        milestones = m,
        windowDays = 60,
        annualGiftBudgetCents = budget.annualGiftBudgetCents,
        externalContacts = contacts
      )
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val giftBudgetPlan: StateFlow<GiftBudgetPlan> =
    combine(foodBudgetFlow, people, milestones, externalContacts) { budget, p, m, contacts ->
      RelationshipEngine.computeGiftBudgetPlan(
        annualGiftBudgetCents = budget.annualGiftBudgetCents,
        people = p,
        milestones = m,
        externalContacts = contacts
      )
    }.stateIn(
      scope,
      SharingStarted.WhileSubscribed(5000),
      GiftBudgetPlan(
        annualBudgetCents = 120000,
        totalAllocatedPercent = 0.0,
        unallocatedPercent = 100.0,
        totalGiftsThisYear = 0,
        totalAllocatedCents = 0,
        unallocatedCents = 120000,
        isBalancedExact = false,
        isOverAllocated = false,
        allocations = emptyList()
      )
    )

  val overdueCheckIns: StateFlow<List<OverdueCheckInAlert>> =
    combine(people, externalContacts) { p, c ->
      RelationshipEngine.computeOverdueCheckIns(people = p, externalContacts = c)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val familyTreeGenerations: StateFlow<List<GenerationGroup>> =
    combine(people, links) { p, l ->
      RelationshipEngine.buildFamilyTreeByGeneration(people = p, links = l)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val healthSummary: StateFlow<RelationshipHealthSummary> =
    combine(people, milestones, externalContacts) { p, m, c ->
      RelationshipEngine.computeHealthSummary(people = p, milestones = m, externalContacts = c)
    }.stateIn(
      scope,
      SharingStarted.WhileSubscribed(5000),
      RelationshipHealthSummary(0, 0, 0, 0, 0, 0, 0, 0.0)
    )

  val allTags: StateFlow<List<String>> =
    combine(people, externalContacts) { p, c ->
      RelationshipEngine.extractAllTags(people = p, externalContacts = c)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  fun selectTab(tab: RelationshipsTab) {
    _selectedTab.value = tab
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun selectCategoryFilter(category: RelationshipCategory?) {
    _selectedCategoryFilter.value = category
  }

  fun selectTagFilter(tag: String?) {
    _selectedTagFilter.value = if (_selectedTagFilter.value.equals(tag, ignoreCase = true)) null else tag
  }

  fun toggleEmergencyOnlyFilter() {
    _emergencyOnlyFilter.value = !_emergencyOnlyFilter.value
  }

  fun clearFilters() {
    _searchQuery.value = ""
    _selectedCategoryFilter.value = null
    _selectedTagFilter.value = null
    _emergencyOnlyFilter.value = false
  }

  fun savePerson(person: RelationshipPerson) {
    val (uid, memberId, actorName) = currentActorAttribution()
    val hid = currentHouseholdId().ifBlank { "local_household" }
    val enriched = person.copy(
      householdId = hid,
      createdByUid = person.createdByUid.ifBlank { uid },
      createdByMemberId = person.createdByMemberId.ifBlank { memberId },
      createdByName = person.createdByName.ifBlank { actorName }
    )
    scope.launch {
      repository.saveRelationshipPerson(enriched)
      launchCloudSync(
        listOf("RELATIONSHIP_PERSON" to enriched.id),
        ActivityCategory.RELATIONSHIPS,
        ActivityAction.UPDATED,
        "Saved '${enriched.displayName}' in Relationships",
        "familyos://relationships"
      ) { cloudHid, uids ->
        workspaceSyncRepo.upsertRelationshipPerson(cloudHid, enriched, uids).getOrThrow()
      }
      showBanner("Saved '${enriched.displayName}' to Relationships.")
    }
  }

  fun deletePerson(personId: String, personName: String = "person") {
    scope.launch {
      val affectedLinkIds = repository.softDeleteRelationshipPerson(personId)
      val clearEntities = buildList {
        add("RELATIONSHIP_PERSON" to personId)
        affectedLinkIds.forEach { linkId -> add("RELATIONSHIP_LINK" to linkId) }
      }
      launchCloudSync(
        clearEntities,
        ActivityCategory.RELATIONSHIPS,
        ActivityAction.DELETED,
        "Removed '$personName' from Relationships",
        "familyos://relationships"
      ) { cloudHid, _ ->
        workspaceSyncRepo.deleteRelationshipPerson(cloudHid, personId).getOrThrow()
        affectedLinkIds.forEach { linkId ->
          workspaceSyncRepo.deleteRelationshipLink(cloudHid, linkId).getOrThrow()
        }
      }
      showBanner("Removed '$personName'.")
    }
  }

  fun saveLink(link: RelationshipLink) {
    if (link.sourceId.isBlank() || link.targetId.isBlank() || link.sourceId == link.targetId) {
      showBanner("Select two different family members to link.")
      return
    }
    val (uid, memberId, actorName) = currentActorAttribution()
    val hid = currentHouseholdId().ifBlank { "local_household" }
    val enriched = link.copy(
      householdId = hid,
      createdByUid = link.createdByUid.ifBlank { uid },
      createdByMemberId = link.createdByMemberId.ifBlank { memberId },
      createdByName = link.createdByName.ifBlank { actorName }
    )
    scope.launch {
      val existingLinks = repository.getCurrentRelationshipLinksSnapshot().filter { !it.isDeleted }
      val inverseType = enriched.relationType.inverseType()
      val isDuplicate = existingLinks.any { existing ->
        existing.id != enriched.id && (
          (existing.sourceId == enriched.sourceId &&
            existing.targetId == enriched.targetId &&
            existing.relationType == enriched.relationType) ||
            (existing.sourceId == enriched.targetId &&
              existing.targetId == enriched.sourceId &&
              existing.relationType == inverseType)
          )
      }
      if (isDuplicate) {
        showBanner("This family connection already exists.")
        return@launch
      }
      repository.saveRelationshipLink(enriched)
      launchCloudSync(
        listOf("RELATIONSHIP_LINK" to enriched.id),
        ActivityCategory.RELATIONSHIPS,
        ActivityAction.ADDED,
        "Connected family tree link (${enriched.relationType.displayName})",
        "familyos://relationships"
      ) { cloudHid, uids ->
        workspaceSyncRepo.upsertRelationshipLink(cloudHid, enriched, uids).getOrThrow()
      }
      showBanner("Linked family members (${enriched.relationType.displayName}).")
    }
  }

  fun deleteLink(linkId: String) {
    scope.launch {
      repository.softDeleteRelationshipLink(linkId)
      launchCloudSync(
        listOf("RELATIONSHIP_LINK" to linkId),
        ActivityCategory.RELATIONSHIPS,
        ActivityAction.DELETED,
        "Removed a family tree connection",
        "familyos://relationships"
      ) { cloudHid, _ ->
        workspaceSyncRepo.deleteRelationshipLink(cloudHid, linkId).getOrThrow()
      }
      showBanner("Family link removed.")
    }
  }

  fun logInteraction(log: RelationshipInteractionLog) {
    val (uid, memberId, actorName) = currentActorAttribution()
    val hid = currentHouseholdId().ifBlank { "local_household" }
    val enriched = log.copy(
      householdId = hid,
      createdByUid = log.createdByUid.ifBlank { uid },
      createdByMemberId = log.createdByMemberId.ifBlank { memberId },
      createdByName = log.createdByName.ifBlank { actorName }
    )
    scope.launch {
      repository.saveRelationshipInteraction(enriched)
      val persistedPerson = if (enriched.personId.isNotBlank()) {
        repository.getRelationshipPersonById(enriched.personId)
      } else null
      val persistedContact = if (enriched.externalContactId.isNotBlank()) {
        repository.getExternalContactById(enriched.externalContactId)
      } else null

      val clearEntities = buildList {
        add("RELATIONSHIP_INTERACTION" to enriched.id)
        if (enriched.personId.isNotBlank()) add("RELATIONSHIP_PERSON" to enriched.personId)
        if (enriched.externalContactId.isNotBlank()) add("EXTERNAL_CONTACT" to enriched.externalContactId)
      }
      launchCloudSync(
        clearEntities,
        ActivityCategory.RELATIONSHIPS,
        ActivityAction.ADDED,
        "Logged check-in with ${enriched.personName}",
        "familyos://relationships"
      ) { cloudHid, uids ->
        workspaceSyncRepo.upsertRelationshipInteraction(cloudHid, enriched, uids).getOrThrow()
        persistedPerson?.let { updatedPerson ->
          workspaceSyncRepo.upsertRelationshipPerson(cloudHid, updatedPerson, uids).getOrThrow()
        }
        persistedContact?.let { updatedContact ->
          workspaceSyncRepo.upsertExternalContact(cloudHid, updatedContact, uids).getOrThrow()
        }
      }
      showBanner("Logged check-in with ${enriched.personName}.")
    }
  }

  fun quickLogCheckIn(
    targetId: String,
    displayName: String,
    isExternalContact: Boolean,
    channel: InteractionChannel = InteractionChannel.PHONE_CALL,
    summary: String = "Quick check-in"
  ) {
    val now = System.currentTimeMillis()
    logInteraction(
      RelationshipInteractionLog(
        personId = if (isExternalContact) "" else targetId,
        externalContactId = if (isExternalContact) targetId else "",
        personName = displayName,
        channel = channel,
        summary = summary,
        moodRating = 5,
        interactionTimestamp = now
      )
    )
  }

  fun deleteInteraction(logId: String) {
    scope.launch {
      repository.softDeleteRelationshipInteraction(logId)
      launchCloudSync(
        listOf("RELATIONSHIP_INTERACTION" to logId),
        null,
        ActivityAction.DELETED,
        null,
        null
      ) { cloudHid, _ ->
        workspaceSyncRepo.deleteRelationshipInteraction(cloudHid, logId).getOrThrow()
      }
      showBanner("Interaction log removed.")
    }
  }

  fun saveMilestone(milestone: RelationshipMilestone) {
    val (uid, memberId, actorName) = currentActorAttribution()
    val hid = currentHouseholdId().ifBlank { "local_household" }
    val enriched = milestone.copy(
      householdId = hid,
      createdByUid = milestone.createdByUid.ifBlank { uid },
      createdByMemberId = milestone.createdByMemberId.ifBlank { memberId },
      createdByName = milestone.createdByName.ifBlank { actorName }
    )
    scope.launch {
      repository.saveRelationshipMilestone(enriched)
      launchCloudSync(
        listOf("RELATIONSHIP_MILESTONE" to enriched.id),
        ActivityCategory.RELATIONSHIPS,
        ActivityAction.ADDED,
        "Added milestone '${enriched.title}'",
        "familyos://relationships"
      ) { cloudHid, uids ->
        workspaceSyncRepo.upsertRelationshipMilestone(cloudHid, enriched, uids).getOrThrow()
      }
      showBanner("Saved milestone '${enriched.title}'.")
    }
  }

  fun deleteMilestone(milestoneId: String) {
    scope.launch {
      repository.softDeleteRelationshipMilestone(milestoneId)
      launchCloudSync(
        listOf("RELATIONSHIP_MILESTONE" to milestoneId),
        null,
        ActivityAction.DELETED,
        null,
        null
      ) { cloudHid, _ ->
        workspaceSyncRepo.deleteRelationshipMilestone(cloudHid, milestoneId).getOrThrow()
      }
      showBanner("Milestone removed.")
    }
  }

  fun saveExternalContact(contact: ExternalContact) {
    val (uid, memberId, actorName) = currentActorAttribution()
    val hid = currentHouseholdId().ifBlank { "local_household" }
    val enriched = contact.copy(
      householdId = hid,
      createdByUid = contact.createdByUid.ifBlank { uid },
      createdByMemberId = contact.createdByMemberId.ifBlank { memberId },
      createdByName = contact.createdByName.ifBlank { actorName }
    )
    scope.launch {
      repository.saveExternalContact(enriched)
      launchCloudSync(
        listOf("EXTERNAL_CONTACT" to enriched.id),
        ActivityCategory.RELATIONSHIPS,
        ActivityAction.UPDATED,
        "Saved contact '${enriched.fullName}'",
        "familyos://relationships"
      ) { cloudHid, uids ->
        workspaceSyncRepo.upsertExternalContact(cloudHid, enriched, uids).getOrThrow()
      }
      showBanner("Saved '${enriched.fullName}' to External Network.")
    }
  }

  fun deleteExternalContact(contactId: String, contactName: String = "contact") {
    scope.launch {
      repository.softDeleteExternalContact(contactId)
      launchCloudSync(
        listOf("EXTERNAL_CONTACT" to contactId),
        ActivityCategory.RELATIONSHIPS,
        ActivityAction.DELETED,
        "Removed '$contactName' from External Network",
        "familyos://relationships"
      ) { cloudHid, _ ->
        workspaceSyncRepo.deleteExternalContact(cloudHid, contactId).getOrThrow()
      }
      showBanner("Removed '$contactName'.")
    }
  }

  fun updateAnnualGiftBudgetCents(cents: Int) {
    onUpdateAnnualGiftBudget(cents.coerceAtLeast(0))
  }

  fun updatePersonGiftShare(
    personId: String,
    sharePercent: Double,
    giftsPerYearOverride: Int? = null,
    giftEligible: Boolean? = null
  ) {
    val existing = people.value.firstOrNull { it.id == personId } ?: return
    val clampedPct = ((sharePercent.coerceIn(0.0, 100.0) * 10.0).roundToInt()) / 10.0
    val nextEligible = giftEligible ?: existing.giftEligible
    val updated = existing.copy(
      giftEligible = nextEligible,
      giftAllocationPercent = if (nextEligible) clampedPct else 0.0,
      giftsPerYearOverride = (giftsPerYearOverride ?: existing.giftsPerYearOverride).coerceIn(0, 50)
    )
    savePerson(updated)
  }

  fun updateExternalContactGiftShare(
    contactId: String,
    sharePercent: Double,
    giftsPerYearOverride: Int? = null,
    giftEligible: Boolean? = null
  ) {
    val existing = externalContacts.value.firstOrNull { it.id == contactId } ?: return
    val clampedPct = ((sharePercent.coerceIn(0.0, 100.0) * 10.0).roundToInt()) / 10.0
    val nextEligible = giftEligible ?: existing.giftEligible
    val updated = existing.copy(
      giftEligible = nextEligible,
      giftAllocationPercent = if (nextEligible) clampedPct else 0.0,
      giftsPerYearOverride = (giftsPerYearOverride ?: existing.giftsPerYearOverride).coerceIn(0, 50)
    )
    saveExternalContact(updated)
  }

  fun autoBalanceGiftPercentages() {
    val hid = currentHouseholdId().ifBlank { "local_household" }
    scope.launch {
      val currentPeople = repository.getCurrentRelationshipPeopleSnapshot()
      val currentContacts = repository.getCurrentExternalContactsSnapshot()
      val (balancedPeople, balancedContacts) = RelationshipEngine.autoBalanceGiftPercentages(
        people = currentPeople,
        externalContacts = currentContacts
      )
      val enrichedPeople = balancedPeople.map { if (it.householdId.isBlank()) it.copy(householdId = hid) else it }
      val enrichedContacts = balancedContacts.map { if (it.householdId.isBlank()) it.copy(householdId = hid) else it }
      repository.saveRelationshipPeopleAndContacts(enrichedPeople, enrichedContacts)
      val clearEntities = buildList {
        enrichedPeople.filter { !it.isDeleted }.forEach { add("RELATIONSHIP_PERSON" to it.id) }
        enrichedContacts.filter { !it.isDeleted }.forEach { add("EXTERNAL_CONTACT" to it.id) }
      }
      launchCloudSync(
        clearEntities,
        ActivityCategory.RELATIONSHIPS,
        ActivityAction.UPDATED,
        "Auto-balanced household gift shares to 100%",
        "familyos://relationships"
      ) { cloudHid, uids ->
        workspaceSyncRepo.upsertRelationshipPeopleAndContacts(
          cloudHid,
          enrichedPeople.filter { !it.isDeleted },
          enrichedContacts.filter { !it.isDeleted },
          uids
        ).getOrThrow()
      }
      showBanner("Gift shares auto-balanced to 100%.")
    }
  }

  fun splitGiftPercentagesEqually() {
    val hid = currentHouseholdId().ifBlank { "local_household" }
    scope.launch {
      val currentPeople = repository.getCurrentRelationshipPeopleSnapshot()
      val currentContacts = repository.getCurrentExternalContactsSnapshot()
      val (splitPeople, splitContacts) = RelationshipEngine.splitGiftPercentagesEqually(
        people = currentPeople,
        externalContacts = currentContacts
      )
      val enrichedPeople = splitPeople.map { if (it.householdId.isBlank()) it.copy(householdId = hid) else it }
      val enrichedContacts = splitContacts.map { if (it.householdId.isBlank()) it.copy(householdId = hid) else it }
      repository.saveRelationshipPeopleAndContacts(enrichedPeople, enrichedContacts)
      val clearEntities = buildList {
        enrichedPeople.filter { !it.isDeleted }.forEach { add("RELATIONSHIP_PERSON" to it.id) }
        enrichedContacts.filter { !it.isDeleted }.forEach { add("EXTERNAL_CONTACT" to it.id) }
      }
      launchCloudSync(
        clearEntities,
        ActivityCategory.RELATIONSHIPS,
        ActivityAction.UPDATED,
        "Split gift shares equally to 100%",
        "familyos://relationships"
      ) { cloudHid, uids ->
        workspaceSyncRepo.upsertRelationshipPeopleAndContacts(
          cloudHid,
          enrichedPeople.filter { !it.isDeleted },
          enrichedContacts.filter { !it.isDeleted },
          uids
        ).getOrThrow()
      }
      showBanner("Split gift shares equally across eligible people (100%).")
    }
  }

  fun updatePersonGiftDetails(personId: String, giftIdeas: String, giftStatus: GiftStatus) {
    val existing = people.value.firstOrNull { it.id == personId } ?: return
    savePerson(existing.copy(giftIdeas = giftIdeas.trim(), giftStatus = giftStatus))
  }

  fun updateContactGiftDetails(contactId: String, giftIdeas: String, giftStatus: GiftStatus) {
    val existing = externalContacts.value.firstOrNull { it.id == contactId } ?: return
    saveExternalContact(existing.copy(giftIdeas = giftIdeas.trim(), giftStatus = giftStatus))
  }

  fun updateMilestoneGiftDetails(milestoneId: String, includeGift: Boolean, giftStatus: GiftStatus) {
    val existing = milestones.value.firstOrNull { it.id == milestoneId } ?: return
    saveMilestone(existing.copy(includeGift = includeGift, giftStatus = giftStatus))
  }
}
