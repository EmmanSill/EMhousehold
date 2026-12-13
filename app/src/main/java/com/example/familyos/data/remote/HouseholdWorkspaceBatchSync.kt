package com.example.familyos.data.remote

import com.example.familyos.domain.suspendRunCatching
import com.example.familyos.model.AppSettings
import com.example.familyos.model.BodyCareLog
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.ChoreActivityLog
import com.example.familyos.model.ChoreReward
import com.example.familyos.model.ChoreSupplyItem
import com.example.familyos.model.ChecklistRunLog
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FoodBudget
import com.example.familyos.model.FoodWasteRecord
import com.example.familyos.model.GoalProject
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdGoal
import com.example.familyos.model.HouseholdNote
import com.example.familyos.model.HouseholdRoutine
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.InventoryMovement
import com.example.familyos.model.LibraryBook
import com.example.familyos.model.MaintenanceServiceLog
import com.example.familyos.model.MaintenanceTask
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.PersonalGrowthGoal
import com.example.familyos.model.PlannedMeal
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.Recipe
import com.example.familyos.model.RelationshipInteractionLog
import com.example.familyos.model.RelationshipLink
import com.example.familyos.model.RelationshipMilestone
import com.example.familyos.model.RelationshipPerson
import com.example.familyos.model.ReminderSettings
import com.example.familyos.model.ResettableSpace
import com.example.familyos.model.RoutineRunLog
import com.example.familyos.model.StudyArea
import com.example.familyos.model.StudyReflectionNote
import com.example.familyos.model.StudySessionLog
import com.example.familyos.model.WardrobeCapsule
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WishlistItem
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

private suspend fun <T> HouseholdWorkspaceSyncRepository.syncSharedSubcollection(
  ops: MutableList<(WriteBatch) -> Unit>,
  householdId: String,
  subcollection: String,
  uid: String,
  items: List<T>,
  deleteMissingRemote: Boolean,
  alwaysFetchWhenEmpty: Boolean = false,
  idSelector: (T) -> String,
  fallbackPrefix: String,
  mutableFields: (T) -> Map<String, Any>,
  createPayload: (T) -> Map<String, Any> = { item ->
    mutableFields(item) + mapOf(
      "userId" to uid,
      "householdId" to householdId,
      "createdAt" to FieldValue.serverTimestamp()
    )
  }
) {
  if (items.isEmpty() && !deleteMissingRemote && !alwaysFetchWhenEmpty) return
  val existingIds = fetchExistingDocIds(householdId, subcollection, uid)
  val targetIds = HashSet<String>()
  for (item in items) {
    val docId = sanitizeDocId(idSelector(item), "${fallbackPrefix}_${item.hashCode()}")
    targetIds.add(docId)
    val ref = householdSubcollection(householdId, subcollection).document(docId)
    knownDocPaths.add(ref.path)
    if (docId in existingIds) {
      val payload = mutableFields(item)
      ops.add { batch -> batch.update(ref, payload) }
    } else {
      val payload = createPayload(item)
      ops.add { batch -> batch.set(ref, payload) }
    }
  }
  if (deleteMissingRemote) {
    for (staleId in existingIds - targetIds) {
      val ref = householdSubcollection(householdId, subcollection).document(staleId)
      knownDocPaths.remove(ref.path)
      ops.add { batch -> batch.delete(ref) }
    }
  }
}

private suspend fun <T> HouseholdWorkspaceSyncRepository.syncOwnerPreservedSubcollection(
  ops: MutableList<(WriteBatch) -> Unit>,
  householdId: String,
  subcollection: String,
  uid: String,
  items: List<T>,
  deleteMissingRemote: Boolean,
  idSelector: (T) -> String,
  ownerSelector: (T) -> String,
  fallbackPrefix: String,
  mutableFields: (T, String) -> Map<String, Any>,
  createPayload: (T) -> Map<String, Any>
) {
  if (items.isEmpty() && !deleteMissingRemote) return
  val existingOwners = fetchExistingDocOwnerMap(householdId, subcollection, uid, "visibleToUids")
  val targetIds = HashSet<String>()
  for (item in items) {
    val docId = sanitizeDocId(idSelector(item), "${fallbackPrefix}_${item.hashCode()}")
    targetIds.add(docId)
    val ref = householdSubcollection(householdId, subcollection).document(docId)
    knownDocPaths.add(ref.path)
    val existingOwner = existingOwners[docId]
    if (existingOwner != null) {
      val owner = existingOwner.ifBlank { ownerSelector(item) }.ifBlank { uid }
      val payload = mutableFields(item, owner)
      ops.add { batch -> batch.update(ref, payload) }
    } else {
      val payload = createPayload(item)
      ops.add { batch -> batch.set(ref, payload) }
    }
  }
  if (deleteMissingRemote) {
    for (staleId in existingOwners.keys - targetIds) {
      val ref = householdSubcollection(householdId, subcollection).document(staleId)
      knownDocPaths.remove(ref.path)
      ops.add { batch -> batch.delete(ref) }
    }
  }
}

private suspend fun <T> HouseholdWorkspaceSyncRepository.syncVisibleByCreatorSubcollection(
  ops: MutableList<(WriteBatch) -> Unit>,
  householdId: String,
  subcollection: String,
  uid: String,
  items: List<T>,
  deleteMissingRemote: Boolean,
  idSelector: (T) -> String,
  creatorUidSelector: (T) -> String,
  fallbackPrefix: String,
  mutableFields: (T, String) -> Map<String, Any>,
  createPayload: (T) -> Map<String, Any>
) {
  if (items.isEmpty() && !deleteMissingRemote) return
  val existingIds = fetchExistingDocIds(householdId, subcollection, uid, "visibleToUids")
  val targetIds = HashSet<String>()
  for (item in items) {
    val docId = sanitizeDocId(idSelector(item), "${fallbackPrefix}_${item.hashCode()}")
    targetIds.add(docId)
    val ref = householdSubcollection(householdId, subcollection).document(docId)
    knownDocPaths.add(ref.path)
    val ownerUid = creatorUidSelector(item).ifBlank { uid }
    if (docId in existingIds) {
      val payload = mutableFields(item, ownerUid)
      ops.add { batch -> batch.update(ref, payload) }
    } else {
      val payload = createPayload(item)
      ops.add { batch -> batch.set(ref, payload) }
    }
  }
  if (deleteMissingRemote) {
    for (staleId in existingIds - targetIds) {
      val ref = householdSubcollection(householdId, subcollection).document(staleId)
      knownDocPaths.remove(ref.path)
      ops.add { batch -> batch.delete(ref) }
    }
  }
}

private suspend fun <T> HouseholdWorkspaceSyncRepository.syncAppendOnlySubcollection(
  ops: MutableList<(WriteBatch) -> Unit>,
  householdId: String,
  subcollection: String,
  uid: String,
  filterField: String = "memberUids",
  items: List<T>,
  deleteMissingRemote: Boolean,
  alwaysFetchWhenEmpty: Boolean = false,
  timestampSelector: (T) -> Long,
  idSelector: (T) -> String,
  fallbackPrefix: String,
  createPayload: (T) -> Map<String, Any>
) {
  if (items.isEmpty() && !deleteMissingRemote && !alwaysFetchWhenEmpty) return
  val existingIds = fetchExistingDocIds(householdId, subcollection, uid, filterField)
  val recent = items.sortedByDescending(timestampSelector).take(150)
  val targetIds = HashSet<String>()
  for (item in recent) {
    val docId = sanitizeDocId(idSelector(item), "${fallbackPrefix}_${item.hashCode()}")
    targetIds.add(docId)
    if (docId !in existingIds) {
      val ref = householdSubcollection(householdId, subcollection).document(docId)
      knownDocPaths.add(ref.path)
      val payload = createPayload(item)
      ops.add { batch -> batch.set(ref, payload) }
    }
  }
  if (deleteMissingRemote) {
    for (staleId in existingIds - targetIds) {
      val ref = householdSubcollection(householdId, subcollection).document(staleId)
      knownDocPaths.remove(ref.path)
      ops.add { batch -> batch.delete(ref) }
    }
  }
}

internal suspend fun HouseholdWorkspaceSyncRepository.performSyncFullWorkspaceToCloud(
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
  deleteMissingRemote: Boolean,
  chores: List<HouseholdChore>,
  choreRewards: List<ChoreReward>,
  choreLogs: List<ChoreActivityLog>,
  choreSupplies: List<ChoreSupplyItem>,
  wardrobeItems: List<WardrobeItem>,
  outfitPlans: List<OutfitPlan>,
  wardrobeCapsules: List<WardrobeCapsule>,
  bodyCareRoutines: List<BodyCareRoutine>,
  bodyCareProducts: List<BodyCareProduct>,
  bodyCareLogs: List<BodyCareLog>,
  wishlistItems: List<WishlistItem>,
  maintenanceTasks: List<MaintenanceTask>,
  maintenanceServiceLogs: List<MaintenanceServiceLog>,
  householdNotes: List<HouseholdNote>,
  calendarEvents: List<FamilyCalendarEvent>,
  relationshipPeople: List<RelationshipPerson>,
  relationshipLinks: List<RelationshipLink>,
  relationshipInteractions: List<RelationshipInteractionLog>,
  relationshipMilestones: List<RelationshipMilestone>,
  externalContacts: List<ExternalContact>,
  libraryBooks: List<LibraryBook>,
  studyAreas: List<StudyArea>,
  growthGoals: List<PersonalGrowthGoal>,
  studySessions: List<StudySessionLog>,
  studyNotes: List<StudyReflectionNote>,
  checklists: List<HouseholdChecklist>,
  checklistRuns: List<ChecklistRunLog>,
  householdGoals: List<HouseholdGoal>,
  goalProjects: List<GoalProject>,
  projectTasks: List<ProjectTask>,
  routines: List<HouseholdRoutine>,
  routineRuns: List<RoutineRunLog>
): Result<Unit> = suspendRunCatching {
  val uid = requireUserId()
  val memberUids = normalizedMemberUids(uid, coMemberUids)
  val ops = mutableListOf<(WriteBatch) -> Unit>()

  try {
    syncSharedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_RECIPES, uid,
      recipes, deleteMissingRemote, alwaysFetchWhenEmpty = true,
      idSelector = { it.id }, fallbackPrefix = "rec",
      mutableFields = { CloudPayloadMapper.recipeMutableFields(it, memberUids) },
      createPayload = { CloudPayloadMapper.recipeCreatePayload(uid, householdId, memberUids, it) }
    )
    syncSharedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_MEALS, uid,
      meals, deleteMissingRemote, alwaysFetchWhenEmpty = true,
      idSelector = { it.id }, fallbackPrefix = "meal",
      mutableFields = { CloudPayloadMapper.mealMutableFields(it, memberUids) },
      createPayload = { CloudPayloadMapper.mealCreatePayload(uid, householdId, memberUids, it) }
    )
    syncSharedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_INVENTORY, uid,
      inventory, deleteMissingRemote, alwaysFetchWhenEmpty = true,
      idSelector = { it.id }, fallbackPrefix = "inv",
      mutableFields = { CloudPayloadMapper.inventoryMutableFields(it, memberUids) },
      createPayload = { CloudPayloadMapper.inventoryCreatePayload(uid, householdId, memberUids, it) }
    )
    syncAppendOnlySubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_MOVEMENTS, uid,
      items = movements, deleteMissingRemote = deleteMissingRemote, alwaysFetchWhenEmpty = true,
      timestampSelector = { it.timestampMillis }, idSelector = { it.id }, fallbackPrefix = "mov",
      createPayload = { CloudPayloadMapper.movementCreatePayload(uid, householdId, memberUids, it) }
    )
    syncSharedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_WASTE, uid,
      wasteRecords, deleteMissingRemote, alwaysFetchWhenEmpty = true,
      idSelector = { it.id }, fallbackPrefix = "waste",
      mutableFields = { CloudPayloadMapper.wasteMutableFields(it, memberUids) },
      createPayload = { CloudPayloadMapper.wasteCreatePayload(uid, householdId, memberUids, it) }
    )
    syncSharedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_PROFILES, uid,
      profiles, deleteMissingRemote, alwaysFetchWhenEmpty = true,
      idSelector = { it.id }, fallbackPrefix = "profile",
      mutableFields = { CloudPayloadMapper.profileMutableFields(it, memberUids) },
      createPayload = { CloudPayloadMapper.profileCreatePayload(uid, householdId, memberUids, it) }
    )
    syncSharedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_CHORES, uid,
      chores, deleteMissingRemote,
      idSelector = { it.id }, fallbackPrefix = "chore",
      mutableFields = { CloudPayloadMapper.choreMutableFields(it, memberUids) },
      createPayload = { CloudPayloadMapper.choreCreatePayload(uid, householdId, memberUids, it) }
    )
    syncSharedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_CHORE_REWARDS, uid,
      choreRewards, deleteMissingRemote,
      idSelector = { it.id }, fallbackPrefix = "reward",
      mutableFields = { CloudPayloadMapper.choreRewardMutableFields(it, memberUids) },
      createPayload = { CloudPayloadMapper.choreRewardCreatePayload(uid, householdId, memberUids, it) }
    )
    syncAppendOnlySubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_CHORE_LOGS, uid,
      items = choreLogs, deleteMissingRemote = deleteMissingRemote,
      timestampSelector = { it.timestampMillis }, idSelector = { it.id }, fallbackPrefix = "clog",
      createPayload = { CloudPayloadMapper.choreLogCreatePayload(uid, householdId, memberUids, it) }
    )
    syncSharedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_CHORE_SUPPLIES, uid,
      choreSupplies, deleteMissingRemote,
      idSelector = { it.id }, fallbackPrefix = "csup",
      mutableFields = { CloudPayloadMapper.choreSupplyMutableFields(it, memberUids) },
      createPayload = { CloudPayloadMapper.choreSupplyCreatePayload(uid, householdId, memberUids, it) }
    )
    syncOwnerPreservedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_WARDROBE_ITEMS, uid,
      wardrobeItems, deleteMissingRemote,
      idSelector = { it.id }, ownerSelector = { it.ownerUid }, fallbackPrefix = "witem",
      mutableFields = { item, owner -> CloudPayloadMapper.wardrobeItemMutableFields(item, owner, memberUids) },
      createPayload = { CloudPayloadMapper.wardrobeItemCreatePayload(uid, householdId, memberUids, it) }
    )
    syncOwnerPreservedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_WARDROBE_OUTFITS, uid,
      outfitPlans, deleteMissingRemote,
      idSelector = { it.id }, ownerSelector = { it.ownerUid }, fallbackPrefix = "outfit",
      mutableFields = { item, owner -> CloudPayloadMapper.outfitPlanMutableFields(item, owner, memberUids) },
      createPayload = { CloudPayloadMapper.outfitPlanCreatePayload(uid, householdId, memberUids, it) }
    )
    syncOwnerPreservedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_WARDROBE_CAPSULES, uid,
      wardrobeCapsules, deleteMissingRemote,
      idSelector = { it.id }, ownerSelector = { it.ownerUid }, fallbackPrefix = "cap",
      mutableFields = { item, owner -> CloudPayloadMapper.wardrobeCapsuleMutableFields(item, owner, memberUids) },
      createPayload = { CloudPayloadMapper.wardrobeCapsuleCreatePayload(uid, householdId, memberUids, it) }
    )
    syncOwnerPreservedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_BODY_ROUTINES, uid,
      bodyCareRoutines, deleteMissingRemote,
      idSelector = { it.id }, ownerSelector = { it.ownerUid }, fallbackPrefix = "brout",
      mutableFields = { item, owner -> CloudPayloadMapper.bodyCareRoutineMutableFields(item, owner, memberUids) },
      createPayload = { CloudPayloadMapper.bodyCareRoutineCreatePayload(uid, householdId, memberUids, it) }
    )
    syncOwnerPreservedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_BODY_PRODUCTS, uid,
      bodyCareProducts, deleteMissingRemote,
      idSelector = { it.id }, ownerSelector = { it.ownerUid }, fallbackPrefix = "bprod",
      mutableFields = { item, owner -> CloudPayloadMapper.bodyCareProductMutableFields(item, owner, memberUids) },
      createPayload = { CloudPayloadMapper.bodyCareProductCreatePayload(uid, householdId, memberUids, it) }
    )
    syncAppendOnlySubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_BODY_LOGS, uid,
      filterField = "visibleToUids",
      items = bodyCareLogs, deleteMissingRemote = deleteMissingRemote,
      timestampSelector = { it.timestampMillis }, idSelector = { it.id }, fallbackPrefix = "blog",
      createPayload = { CloudPayloadMapper.bodyCareLogCreatePayload(uid, householdId, memberUids, it) }
    )
    syncOwnerPreservedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_WISHLISTS, uid,
      wishlistItems, deleteMissingRemote,
      idSelector = { it.id }, ownerSelector = { it.ownerUid }, fallbackPrefix = "wish",
      mutableFields = { item, owner -> CloudPayloadMapper.wishlistItemMutableFields(item, owner, memberUids) },
      createPayload = { CloudPayloadMapper.wishlistItemCreatePayload(uid, householdId, memberUids, it) }
    )
    syncSharedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_MAINTENANCE_TASKS, uid,
      maintenanceTasks, deleteMissingRemote,
      idSelector = { it.id }, fallbackPrefix = "maint",
      mutableFields = { CloudPayloadMapper.maintenanceTaskMutableFields(it, memberUids) }
    )
    syncSharedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_MAINTENANCE_LOGS, uid,
      maintenanceServiceLogs, deleteMissingRemote,
      idSelector = { it.id }, fallbackPrefix = "mlog",
      mutableFields = { CloudPayloadMapper.maintenanceServiceLogMutableFields(it, memberUids) }
    )
    syncSharedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_HOUSEHOLD_NOTES, uid,
      householdNotes, deleteMissingRemote,
      idSelector = { it.id }, fallbackPrefix = "hnote",
      mutableFields = { CloudPayloadMapper.householdNoteMutableFields(it, memberUids) }
    )
    syncSharedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_CALENDAR_EVENTS, uid,
      calendarEvents, deleteMissingRemote,
      idSelector = { it.id }, fallbackPrefix = "cal",
      mutableFields = { CloudPayloadMapper.calendarEventMutableFields(it, memberUids) }
    )
    syncVisibleByCreatorSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_RELATIONSHIP_PEOPLE, uid,
      relationshipPeople.filter { !it.isDeleted }, deleteMissingRemote,
      idSelector = { it.id }, creatorUidSelector = { it.createdByUid }, fallbackPrefix = "rper",
      mutableFields = { person, ownerUid -> RelationshipCloudPayloadMapper.personMutableFields(person, ownerUid, memberUids) },
      createPayload = { RelationshipCloudPayloadMapper.personCreatePayload(uid, householdId, memberUids, it) }
    )
    syncSharedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_RELATIONSHIP_LINKS, uid,
      relationshipLinks.filter { !it.isDeleted }, deleteMissingRemote,
      idSelector = { it.id }, fallbackPrefix = "rlink",
      mutableFields = { RelationshipCloudPayloadMapper.linkMutableFields(it, memberUids) },
      createPayload = { RelationshipCloudPayloadMapper.linkCreatePayload(uid, householdId, memberUids, it) }
    )
    syncVisibleByCreatorSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_RELATIONSHIP_INTERACTIONS, uid,
      relationshipInteractions.filter { !it.isDeleted }, deleteMissingRemote,
      idSelector = { it.id }, creatorUidSelector = { it.createdByUid }, fallbackPrefix = "rint",
      mutableFields = { log, ownerUid -> RelationshipCloudPayloadMapper.interactionMutableFields(log, ownerUid, memberUids) },
      createPayload = { RelationshipCloudPayloadMapper.interactionCreatePayload(uid, householdId, memberUids, it) }
    )
    syncVisibleByCreatorSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_RELATIONSHIP_MILESTONES, uid,
      relationshipMilestones.filter { !it.isDeleted }, deleteMissingRemote,
      idSelector = { it.id }, creatorUidSelector = { it.createdByUid }, fallbackPrefix = "rmile",
      mutableFields = { ms, ownerUid -> RelationshipCloudPayloadMapper.milestoneMutableFields(ms, ownerUid, memberUids) },
      createPayload = { RelationshipCloudPayloadMapper.milestoneCreatePayload(uid, householdId, memberUids, it) }
    )
    syncVisibleByCreatorSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_EXTERNAL_CONTACTS, uid,
      externalContacts.filter { !it.isDeleted }, deleteMissingRemote,
      idSelector = { it.id }, creatorUidSelector = { it.createdByUid }, fallbackPrefix = "rext",
      mutableFields = { c, ownerUid -> RelationshipCloudPayloadMapper.externalContactMutableFields(c, ownerUid, memberUids) },
      createPayload = { RelationshipCloudPayloadMapper.externalContactCreatePayload(uid, householdId, memberUids, it) }
    )
    syncVisibleByCreatorSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_LIBRARY_BOOKS, uid,
      libraryBooks, deleteMissingRemote,
      idSelector = { it.id }, creatorUidSelector = { it.createdByUid }, fallbackPrefix = "book",
      mutableFields = { b, ownerUid -> LibraryGrowthCloudPayloadMapper.bookMutableFields(b, ownerUid, memberUids) },
      createPayload = { LibraryGrowthCloudPayloadMapper.bookCreatePayload(uid, householdId, memberUids, it) }
    )
    syncSharedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_STUDY_AREAS, uid,
      studyAreas, deleteMissingRemote,
      idSelector = { it.id }, fallbackPrefix = "sarea",
      mutableFields = { LibraryGrowthCloudPayloadMapper.studyAreaMutableFields(it, memberUids) },
      createPayload = { LibraryGrowthCloudPayloadMapper.studyAreaCreatePayload(uid, householdId, memberUids, it) }
    )
    syncVisibleByCreatorSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_GROWTH_GOALS, uid,
      growthGoals, deleteMissingRemote,
      idSelector = { it.id }, creatorUidSelector = { it.createdByUid }, fallbackPrefix = "ggoal",
      mutableFields = { g, ownerUid -> LibraryGrowthCloudPayloadMapper.growthGoalMutableFields(g, ownerUid, memberUids) },
      createPayload = { LibraryGrowthCloudPayloadMapper.growthGoalCreatePayload(uid, householdId, memberUids, it) }
    )
    syncVisibleByCreatorSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_STUDY_SESSIONS, uid,
      studySessions, deleteMissingRemote,
      idSelector = { it.id }, creatorUidSelector = { it.createdByUid }, fallbackPrefix = "ssess",
      mutableFields = { s, ownerUid -> LibraryGrowthCloudPayloadMapper.studySessionMutableFields(s, ownerUid, memberUids) },
      createPayload = { LibraryGrowthCloudPayloadMapper.studySessionCreatePayload(uid, householdId, memberUids, it) }
    )
    syncVisibleByCreatorSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_STUDY_NOTES, uid,
      studyNotes, deleteMissingRemote,
      idSelector = { it.id }, creatorUidSelector = { it.createdByUid }, fallbackPrefix = "snote",
      mutableFields = { n, ownerUid -> LibraryGrowthCloudPayloadMapper.studyNoteMutableFields(n, ownerUid, memberUids) },
      createPayload = { LibraryGrowthCloudPayloadMapper.studyNoteCreatePayload(uid, householdId, memberUids, it) }
    )
    syncOwnerPreservedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_CHECKLISTS, uid,
      checklists, deleteMissingRemote,
      idSelector = { it.id }, ownerSelector = { it.ownerUid }, fallbackPrefix = "chk",
      mutableFields = { item, owner -> ChecklistCloudPayloadMapper.checklistMutableFields(item, owner, memberUids) },
      createPayload = { ChecklistCloudPayloadMapper.checklistCreatePayload(uid, householdId, memberUids, it) }
    )
    syncAppendOnlySubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_CHECKLIST_RUNS, uid,
      filterField = "visibleToUids",
      items = checklistRuns, deleteMissingRemote = deleteMissingRemote,
      timestampSelector = { it.timestampMillis }, idSelector = { it.id }, fallbackPrefix = "crun",
      createPayload = { ChecklistCloudPayloadMapper.checklistRunCreatePayload(uid, householdId, memberUids, it) }
    )
    syncOwnerPreservedSubcollection(
      ops, householdId, GoalProjectCloudRepository.SUB_GOALS, uid,
      householdGoals, deleteMissingRemote,
      idSelector = { it.id }, ownerSelector = { it.ownerUid }, fallbackPrefix = "goal",
      mutableFields = { item, owner -> GoalProjectCloudPayloadMapper.goalMutableFields(item, owner, memberUids) },
      createPayload = { GoalProjectCloudPayloadMapper.goalCreatePayload(uid, householdId, memberUids, it) }
    )
    syncOwnerPreservedSubcollection(
      ops, householdId, GoalProjectCloudRepository.SUB_GOAL_PROJECTS, uid,
      goalProjects, deleteMissingRemote,
      idSelector = { it.id }, ownerSelector = { it.ownerUid }, fallbackPrefix = "proj",
      mutableFields = { item, owner -> GoalProjectCloudPayloadMapper.projectMutableFields(item, owner, memberUids) },
      createPayload = { GoalProjectCloudPayloadMapper.projectCreatePayload(uid, householdId, memberUids, it) }
    )
    syncOwnerPreservedSubcollection(
      ops, householdId, GoalProjectCloudRepository.SUB_PROJECT_TASKS, uid,
      projectTasks, deleteMissingRemote,
      idSelector = { it.id }, ownerSelector = { it.ownerUid }, fallbackPrefix = "ptask",
      mutableFields = { item, owner -> GoalProjectCloudPayloadMapper.taskMutableFields(item, owner, memberUids) },
      createPayload = { GoalProjectCloudPayloadMapper.taskCreatePayload(uid, householdId, memberUids, it) }
    )
    syncOwnerPreservedSubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_ROUTINES, uid,
      routines, deleteMissingRemote,
      idSelector = { it.id }, ownerSelector = { it.ownerUid }, fallbackPrefix = "rtn",
      mutableFields = { item, owner -> RoutineCloudPayloadMapper.routineMutableFields(item, owner, memberUids) },
      createPayload = { RoutineCloudPayloadMapper.routineCreatePayload(uid, householdId, memberUids, it) }
    )
    syncAppendOnlySubcollection(
      ops, householdId, HouseholdWorkspaceSyncRepository.SUB_ROUTINE_RUNS, uid,
      filterField = "visibleToUids",
      items = routineRuns, deleteMissingRemote = deleteMissingRemote,
      timestampSelector = { it.timestampMillis }, idSelector = { it.id }, fallbackPrefix = "rrun",
      createPayload = { RoutineCloudPayloadMapper.routineRunCreatePayload(uid, householdId, memberUids, it) }
    )

    // Workspace Settings (settings doc always created/updated last as the bootstrap marker)
    val existingWorkspaceIds = fetchExistingDocIds(householdId, HouseholdWorkspaceSyncRepository.SUB_WORKSPACE, uid)
    val settingsRef = householdSubcollection(householdId, HouseholdWorkspaceSyncRepository.SUB_WORKSPACE)
      .document(HouseholdWorkspaceSyncRepository.DOC_SETTINGS)
    knownDocPaths.add(settingsRef.path)
    if (HouseholdWorkspaceSyncRepository.DOC_SETTINGS in existingWorkspaceIds) {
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

internal suspend fun HouseholdWorkspaceSyncRepository.performPropagateMemberUidsToSubcollections(
  householdId: String,
  updatedMemberUids: List<String>
): Result<Int> = suspendRunCatching {
  val uid = requireUserId()
  val memberUids = normalizedMemberUids(uid, updatedMemberUids)
  val ops = mutableListOf<(WriteBatch) -> Unit>()
  try {
    for (sub in HouseholdWorkspaceSyncRepository.ALL_SUBCOLLECTIONS) {
      val filterField = if (sub in HouseholdWorkspaceSyncRepository.PRIVACY_SCOPED_SUBCOLLECTIONS) {
        "visibleToUids"
      } else {
        "memberUids"
      }
      val snap = householdSubcollection(householdId, sub)
        .whereArrayContains(filterField, uid)
        .get()
        .await()
      for (doc in snap.documents) {
        val payload = if (sub in HouseholdWorkspaceSyncRepository.PRIVACY_SCOPED_SUBCOLLECTIONS) {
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

internal suspend fun HouseholdWorkspaceSyncRepository.performPurgeHouseholdSubcollections(
  householdId: String
): Result<Int> = suspendRunCatching {
  val uid = requireUserId()
  val ops = mutableListOf<(WriteBatch) -> Unit>()
  try {
    for (sub in HouseholdWorkspaceSyncRepository.ALL_SUBCOLLECTIONS) {
      val filterField = if (sub in HouseholdWorkspaceSyncRepository.PRIVACY_SCOPED_SUBCOLLECTIONS) {
        "visibleToUids"
      } else {
        "memberUids"
      }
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

internal suspend fun HouseholdWorkspaceSyncRepository.performPurgeSpacesFromCloud(
  householdId: String,
  spaces: Set<ResettableSpace>,
  isAdmin: Boolean
): Result<Int> = suspendRunCatching {
  val uid = requireUserId()
  val targetSubs = LinkedHashSet<String>()
  for (space in spaces) {
    when (space) {
      ResettableSpace.KITCHEN -> {
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_RECIPES)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_MEALS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_INVENTORY)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_MOVEMENTS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_WASTE)
      }
      ResettableSpace.CHORES -> {
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_CHORES)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_CHORE_REWARDS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_CHORE_LOGS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_CHORE_SUPPLIES)
      }
      ResettableSpace.WARDROBE -> {
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_WARDROBE_ITEMS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_WARDROBE_OUTFITS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_WARDROBE_CAPSULES)
      }
      ResettableSpace.BODY_CARE -> {
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_BODY_ROUTINES)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_BODY_PRODUCTS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_BODY_LOGS)
      }
      ResettableSpace.LIBRARY_GROWTH -> {
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_LIBRARY_BOOKS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_STUDY_AREAS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_GROWTH_GOALS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_STUDY_SESSIONS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_STUDY_NOTES)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_GOALS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_GOAL_PROJECTS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_PROJECT_TASKS)
      }
      ResettableSpace.WISHLISTS -> {
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_WISHLISTS)
      }
      ResettableSpace.RELATIONSHIPS -> {
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_RELATIONSHIP_PEOPLE)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_RELATIONSHIP_LINKS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_RELATIONSHIP_INTERACTIONS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_RELATIONSHIP_MILESTONES)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_EXTERNAL_CONTACTS)
      }
      ResettableSpace.HOME_MAINTENANCE -> {
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_MAINTENANCE_TASKS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_MAINTENANCE_LOGS)
      }
      ResettableSpace.FAMILY_CALENDAR_NOTES -> {
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_CALENDAR_EVENTS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_HOUSEHOLD_NOTES)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_CHECKLISTS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_CHECKLIST_RUNS)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_ROUTINES)
        targetSubs.add(HouseholdWorkspaceSyncRepository.SUB_ROUTINE_RUNS)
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
      val isPrivacyScoped = sub in HouseholdWorkspaceSyncRepository.PRIVACY_SCOPED_SUBCOLLECTIONS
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
