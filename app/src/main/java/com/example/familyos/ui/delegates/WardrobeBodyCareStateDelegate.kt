package com.example.familyos.ui.delegates

import android.app.Application
import com.example.familyos.data.remote.HouseholdFirestoreRepository
import com.example.familyos.data.remote.HouseholdWorkspaceSyncRepository
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.domain.FamilyNotificationHelper
import com.example.familyos.domain.WardrobeBodyCareEngine
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.AppSettings
import com.example.familyos.model.AuthSessionState
import com.example.familyos.model.BodyCareLog
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.BodyCareSkinFeel
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GarmentStatus
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.GroceryRestockReason
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.ReminderSettings
import com.example.familyos.domain.SeasonalEssentialRequirement
import com.example.familyos.model.StockLevel
import com.example.familyos.model.WardrobeCapsule
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WardrobeSeason
import com.example.familyos.widget.WidgetUpdateDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Modular state-holder delegate for Family Wardrobe (Closet, Outfits, Capsules, Laundry bridge)
 * and Body Care (Routines, Shelf & PAO Expiry, Refill Shopping sync).
 */
class WardrobeBodyCareStateDelegate(
  private val application: Application,
  private val scope: CoroutineScope,
  private val repository: MealPlanningRepository,
  private val workspaceSyncRepo: HouseholdWorkspaceSyncRepository,
  private val householdRepo: HouseholdFirestoreRepository,
  authSessionState: StateFlow<AuthSessionState>,
  private val familyMembers: StateFlow<List<FamilyMember>>,
  private val selectedDate: StateFlow<String>,
  private val appSettings: StateFlow<AppSettings>,
  private val reminderSettings: StateFlow<ReminderSettings>,
  private val actorGovernance: StateFlow<ActorGovernanceContext>,
  private val currentUidOrEmpty: () -> String,
  private val currentActorAttribution: () -> Triple<String, String, String>,
  private val requireSpaceCreate: (GovernanceSpace) -> Boolean,
  private val requireSpaceCheckOff: (GovernanceSpace) -> Boolean,
  private val requireSpaceEdit: (GovernanceSpace, String, String, String) -> Boolean,
  private val requireSpaceDelete: (GovernanceSpace, String, String, String) -> Boolean,
  private val isCurrentActorOwnerOrAdmin: (String, String, String) -> Boolean,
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

  val wardrobeItems: StateFlow<List<WardrobeItem>> =
    combine(repository.allWardrobeItems, authSessionState) { items, auth ->
      val uid = (auth as? AuthSessionState.SignedIn)?.uid
      items.filter { WardrobeBodyCareEngine.isVisibleToUser(it.isPrivate, it.ownerUid, uid) }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val outfitPlans: StateFlow<List<OutfitPlan>> =
    combine(repository.allOutfitPlans, authSessionState) { plans, auth ->
      val uid = (auth as? AuthSessionState.SignedIn)?.uid
      plans.filter { WardrobeBodyCareEngine.isVisibleToUser(it.isPrivate, it.ownerUid, uid) }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val wardrobeCapsules: StateFlow<List<WardrobeCapsule>> =
    combine(repository.allWardrobeCapsules, authSessionState) { capsules, auth ->
      val uid = (auth as? AuthSessionState.SignedIn)?.uid
      capsules.filter { WardrobeBodyCareEngine.isVisibleToUser(it.isPrivate, it.ownerUid, uid) }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val bodyCareRoutines: StateFlow<List<BodyCareRoutine>> =
    combine(repository.allBodyCareRoutines, authSessionState) { routines, auth ->
      val uid = (auth as? AuthSessionState.SignedIn)?.uid
      routines.filter { WardrobeBodyCareEngine.isVisibleToUser(it.isPrivate, it.ownerUid, uid) }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val bodyCareProducts: StateFlow<List<BodyCareProduct>> =
    combine(repository.allBodyCareProducts, authSessionState) { products, auth ->
      val uid = (auth as? AuthSessionState.SignedIn)?.uid
      products.filter { WardrobeBodyCareEngine.isVisibleToUser(it.isPrivate, it.ownerUid, uid) }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  val bodyCareLogs: StateFlow<List<BodyCareLog>> =
    combine(repository.allBodyCareLogs, authSessionState) { logs, auth ->
      val uid = (auth as? AuthSessionState.SignedIn)?.uid
      logs.filter { WardrobeBodyCareEngine.isVisibleToUser(it.isPrivate, it.ownerUid, uid) }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  // --- Wardrobe ---

  fun saveWardrobeItem(item: WardrobeItem) {
    scope.launch {
      val existing = repository.getCurrentWardrobeItemsSnapshot().firstOrNull { it.id == item.id }
      if (existing == null) {
        if (!requireSpaceCreate(GovernanceSpace.WARDROBE)) return@launch
      } else {
        if (!requireSpaceEdit(
            GovernanceSpace.WARDROBE,
            existing.effectiveCreatedByUid,
            existing.effectiveCreatedByMemberId,
            existing.effectiveCreatedByName
          )
        ) return@launch
      }
      val (uid, memId, name) = currentActorAttribution()
      val ownerUid = existing?.ownerUid?.ifBlank { uid } ?: item.ownerUid.ifBlank { uid }
      val normalized = item.copy(
        ownerUid = ownerUid,
        createdByUid = existing?.createdByUid?.ifBlank { ownerUid } ?: item.createdByUid.ifBlank { ownerUid },
        createdByMemberId = existing?.createdByMemberId?.ifBlank { memId } ?: item.createdByMemberId.ifBlank { memId },
        createdByName = existing?.createdByName?.ifBlank { name } ?: item.createdByName.ifBlank { name }
      )
      repository.saveWardrobeItem(normalized)
      launchCloudSync(
        listOf("WARDROBE_ITEM" to normalized.id),
        if (normalized.isPrivate) null else ActivityCategory.WARDROBE,
        ActivityAction.UPDATED,
        "Updated wardrobe item '${normalized.name}'",
        "familyos://wardrobe"
      ) { hid, uids ->
        workspaceSyncRepo.upsertWardrobeItem(hid, normalized, uids).getOrThrow()
      }
      showBanner(
        if (normalized.isPrivate) "Saved private garment '${normalized.name}'."
        else "Saved '${normalized.name}' to shared Wardrobe."
      )
    }
  }

  fun deleteWardrobeItem(itemId: String) {
    scope.launch {
      val existing = repository.getCurrentWardrobeItemsSnapshot().firstOrNull { it.id == itemId }
      if (existing != null) {
        if (!requireSpaceDelete(
            GovernanceSpace.WARDROBE,
            existing.effectiveCreatedByUid,
            existing.effectiveCreatedByMemberId,
            existing.effectiveCreatedByName
          )
        ) return@launch
      } else if (!actorGovernance.value.isAdmin) {
        showBanner("🔒 Only an Admin or garment creator can remove this item.")
        return@launch
      }
      repository.deleteWardrobeItem(itemId)
      launchCloudSync(
        listOf("WARDROBE_ITEM" to itemId),
        if (existing?.isPrivate == true) null else ActivityCategory.WARDROBE,
        ActivityAction.DELETED,
        "Removed '${existing?.name ?: "garment"}' from Wardrobe",
        "familyos://wardrobe"
      ) { hid, _ ->
        workspaceSyncRepo.deleteWardrobeItem(hid, itemId).getOrThrow()
      }
      showBanner("Removed '${existing?.name ?: "item"}' from Wardrobe.")
    }
  }

  fun toggleWardrobeItemFavorite(item: WardrobeItem) {
    if (!requireSpaceEdit(GovernanceSpace.WARDROBE, item.effectiveCreatedByUid, item.effectiveCreatedByMemberId, item.effectiveCreatedByName)) {
      return
    }
    saveWardrobeItem(item.copy(isFavorite = !item.isFavorite))
  }

  fun toggleWardrobeItemPrivacy(item: WardrobeItem) {
    if (!requireSpaceEdit(GovernanceSpace.WARDROBE, item.effectiveCreatedByUid, item.effectiveCreatedByMemberId, item.effectiveCreatedByName)) {
      return
    }
    val uid = currentUidOrEmpty()
    saveWardrobeItem(item.copy(isPrivate = !item.isPrivate, ownerUid = item.ownerUid.ifBlank { uid }))
  }

  fun pushWardrobeItemToShopping(item: WardrobeItem) {
    if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return
    scope.launch {
      val (uid, memId, actorName) = currentActorAttribution()
      val grocery = GroceryItem(
        id = "groc_wardrobe_${item.id}",
        name = "Wardrobe Care / Replacement: ${item.name}",
        category = InventoryCategory.OTHER,
        quantity = 1.0,
        unit = "item",
        estimatedCostCents = 1800,
        isPurchased = false,
        isManual = true,
        addedByMemberName = actorName,
        restockReason = GroceryRestockReason.LOW_STOCK,
        storageLocationName = "Wardrobe (${item.ownerMemberName})",
        createdByUid = uid,
        createdByMemberId = memId,
        createdByName = actorName
      )
      repository.saveGroceryItem(grocery)
      WidgetUpdateDispatcher.refreshAll(application)
      launchCloudSync(
        listOf("GROCERY_ITEM" to grocery.id),
        if (item.isPrivate) null else ActivityCategory.GROCERY,
        ActivityAction.ADDED,
        "Added Wardrobe care/replacement for '${item.name}' to Shopping List",
        "familyos://grocery"
      ) { hid, uids ->
        householdRepo.createGroceryItem(item = grocery, householdId = hid, coMemberUids = uids).getOrThrow()
      }
      showBanner("Added '${item.name}' care/replacement to Shared Shopping List.")
    }
  }

  fun resetWashItemsToClean(itemsToReset: List<WardrobeItem>) {
    if (itemsToReset.isEmpty()) return
    if (!requireSpaceCheckOff(GovernanceSpace.WARDROBE)) return
    scope.launch {
      val cleaned = WardrobeBodyCareEngine.resetItemsToClean(itemsToReset)
      repository.saveWardrobeItems(cleaned)
      val sharedUpdated = cleaned.any { !it.isPrivate }
      launchCloudSync(
        cleaned.map { "WARDROBE_ITEM" to it.id },
        if (sharedUpdated) ActivityCategory.WARDROBE else null,
        ActivityAction.UPDATED,
        "Marked ${cleaned.size} garment(s) fresh & clean",
        "familyos://wardrobe"
      ) { hid, uids ->
        cleaned.forEach { item ->
          if (isCurrentActorOwnerOrAdmin(
              item.effectiveCreatedByUid,
              item.effectiveCreatedByMemberId,
              item.effectiveCreatedByName
            )
          ) {
            workspaceSyncRepo.upsertWardrobeItem(hid, item, uids).getOrThrow()
          } else {
            workspaceSyncRepo.updateWardrobeWearPartial(
              householdId = hid,
              itemId = item.id,
              wearCountSinceWash = item.wearCountSinceWash,
              totalWearCount = item.totalWearCount,
              status = item.status
            ).getOrThrow()
          }
        }
      }
      showBanner("Marked ${cleaned.size} item(s) clean with reset wear count.")
    }
  }

  fun sendWashLoadToChores(washItems: List<WardrobeItem>) {
    if (!requireSpaceCreate(GovernanceSpace.CHORES)) return
    if (washItems.isEmpty()) {
      showBanner("No garments currently waiting in the wash basket.")
      return
    }
    scope.launch {
      val (uid, memId, name) = currentActorAttribution()
      val members = repository.getCurrentMembersSnapshot().ifEmpty { familyMembers.value }
      val laundryChore = WardrobeBodyCareEngine.buildLaundryChoreFromWashItems(
        washItems = washItems,
        members = members,
        todayDate = selectedDate.value
      ).copy(
        createdByUid = uid,
        createdByMemberId = memId,
        createdByName = name
      )
      repository.saveChore(laundryChore)
      if (reminderSettings.value.choreRemindersEnabled) {
        FamilyNotificationHelper.scheduleChoreAlarm(application, laundryChore)
      }
      launchCloudSync(
        listOf("HOUSEHOLD_CHORE" to laundryChore.id),
        ActivityCategory.CHORE,
        ActivityAction.ADDED,
        "Created laundry chore for ${washItems.size} wardrobe item(s)",
        "familyos://chores"
      ) { hid, uids ->
        workspaceSyncRepo.upsertChore(hid, laundryChore, uids).getOrThrow()
      }
      showBanner("Added '${laundryChore.title}' to Household Chores!")
    }
  }

  fun saveOutfitPlan(outfit: OutfitPlan) {
    scope.launch {
      val existing = repository.getCurrentOutfitPlansSnapshot().firstOrNull { it.id == outfit.id }
      if (existing == null) {
        if (!requireSpaceCreate(GovernanceSpace.WARDROBE)) return@launch
      } else {
        if (!requireSpaceEdit(
            GovernanceSpace.WARDROBE,
            existing.effectiveCreatedByUid,
            existing.effectiveCreatedByMemberId,
            existing.effectiveCreatedByName
          )
        ) return@launch
      }
      val (uid, memId, name) = currentActorAttribution()
      val ownerUid = existing?.ownerUid?.ifBlank { uid } ?: outfit.ownerUid.ifBlank { uid }
      val normalized = outfit.copy(
        ownerUid = ownerUid,
        createdByUid = existing?.createdByUid?.ifBlank { ownerUid } ?: outfit.createdByUid.ifBlank { ownerUid },
        createdByMemberId = existing?.createdByMemberId?.ifBlank { memId } ?: outfit.createdByMemberId.ifBlank { memId },
        createdByName = existing?.createdByName?.ifBlank { name } ?: outfit.createdByName.ifBlank { name }
      )
      repository.saveOutfitPlan(normalized)
      launchCloudSync(
        listOf("WARDROBE_OUTFIT" to normalized.id),
        if (normalized.isPrivate) null else ActivityCategory.WARDROBE,
        ActivityAction.UPDATED,
        "Saved outfit '${normalized.title}' for ${normalized.dateString}",
        "familyos://wardrobe"
      ) { hid, uids ->
        workspaceSyncRepo.upsertOutfitPlan(hid, normalized, uids).getOrThrow()
      }
      showBanner("Saved outfit '${normalized.title}'.")
    }
  }

  fun deleteOutfitPlan(outfitId: String) {
    scope.launch {
      val existing = repository.getCurrentOutfitPlansSnapshot().firstOrNull { it.id == outfitId }
      if (existing != null) {
        if (!requireSpaceDelete(
            GovernanceSpace.WARDROBE,
            existing.effectiveCreatedByUid,
            existing.effectiveCreatedByMemberId,
            existing.effectiveCreatedByName
          )
        ) return@launch
      } else if (!actorGovernance.value.isAdmin) {
        showBanner("🔒 Only an Admin or outfit creator can remove this outfit.")
        return@launch
      }
      repository.deleteOutfitPlan(outfitId)
      launchCloudSync(
        listOf("WARDROBE_OUTFIT" to outfitId),
        if (existing?.isPrivate == true) null else ActivityCategory.WARDROBE,
        ActivityAction.DELETED,
        "Removed outfit '${existing?.title ?: "Outfit"}'",
        "familyos://wardrobe"
      ) { hid, _ ->
        workspaceSyncRepo.deleteOutfitPlan(hid, outfitId).getOrThrow()
      }
      showBanner("Removed outfit plan.")
    }
  }

  fun markOutfitWorn(outfit: OutfitPlan) {
    if (!requireSpaceCheckOff(GovernanceSpace.WARDROBE)) return
    scope.launch {
      val (uid, memId, name) = currentActorAttribution()
      val currentItems = repository.getCurrentWardrobeItemsSnapshot()
      val result = WardrobeBodyCareEngine.markOutfitWorn(outfit, currentItems)
      val normalizedOutfit = result.updatedOutfit.copy(
        ownerUid = result.updatedOutfit.ownerUid.ifBlank { uid }
      )
      repository.saveOutfitPlan(normalizedOutfit)
      if (result.updatedItems.isNotEmpty()) {
        repository.saveWardrobeItems(result.updatedItems)
      }
      var autoLaundryChore: HouseholdChore? = null
      if (result.movedToWashCount > 0 &&
        appSettings.value.autoCreateLaundryChoreFromWashQueue &&
        actorGovernance.value.canCreate(GovernanceSpace.CHORES)
      ) {
        val washItems = result.updatedItems.filter { it.status == GarmentStatus.IN_WASH }
        if (washItems.isNotEmpty()) {
          val members = repository.getCurrentMembersSnapshot().ifEmpty { familyMembers.value }
          val built = WardrobeBodyCareEngine.buildLaundryChoreFromWashItems(
            washItems = washItems,
            members = members,
            todayDate = selectedDate.value
          ).copy(
            createdByUid = uid,
            createdByMemberId = memId,
            createdByName = name
          )
          repository.saveChore(built)
          if (reminderSettings.value.choreRemindersEnabled) {
            FamilyNotificationHelper.scheduleChoreAlarm(application, built)
          }
          autoLaundryChore = built
        }
      }
      val isOutfitOwnerOrAdmin = isCurrentActorOwnerOrAdmin(
        normalizedOutfit.effectiveCreatedByUid,
        normalizedOutfit.effectiveCreatedByMemberId,
        normalizedOutfit.effectiveCreatedByName
      )
      val clearEntities = buildList {
        add("WARDROBE_OUTFIT" to normalizedOutfit.id)
        result.updatedItems.forEach { add("WARDROBE_ITEM" to it.id) }
        autoLaundryChore?.let { add("HOUSEHOLD_CHORE" to it.id) }
      }
      val emitShared = !normalizedOutfit.isPrivate && result.updatedItems.none { it.isPrivate }
      launchCloudSync(
        clearEntities,
        if (emitShared) ActivityCategory.WARDROBE else null,
        ActivityAction.COMPLETED,
        "Wore outfit '${normalizedOutfit.title}'",
        "familyos://wardrobe"
      ) { hid, uids ->
        if (isOutfitOwnerOrAdmin) {
          workspaceSyncRepo.upsertOutfitPlan(hid, normalizedOutfit, uids).getOrThrow()
        } else {
          workspaceSyncRepo.updateOutfitWornPartial(
            householdId = hid,
            outfitId = normalizedOutfit.id,
            wornCompleted = normalizedOutfit.isWornCompleted
          ).getOrThrow()
        }
        result.updatedItems.forEach { item ->
          if (isCurrentActorOwnerOrAdmin(
              item.effectiveCreatedByUid,
              item.effectiveCreatedByMemberId,
              item.effectiveCreatedByName
            )
          ) {
            workspaceSyncRepo.upsertWardrobeItem(hid, item, uids).getOrThrow()
          } else {
            workspaceSyncRepo.updateWardrobeWearPartial(
              householdId = hid,
              itemId = item.id,
              wearCountSinceWash = item.wearCountSinceWash,
              totalWearCount = item.totalWearCount,
              status = item.status
            ).getOrThrow()
          }
        }
        autoLaundryChore?.let { laundry ->
          workspaceSyncRepo.upsertChore(hid, laundry, uids).getOrThrow()
        }
      }
      val washNote = when {
        autoLaundryChore != null -> " • ${result.movedToWashCount} item(s) to Wash + Laundry Chore created"
        result.movedToWashCount > 0 -> " • ${result.movedToWashCount} item(s) moved to Wash"
        else -> ""
      }
      showBanner("Logged '${normalizedOutfit.title}' as worn$washNote.")
    }
  }

  fun saveWardrobeCapsule(capsule: WardrobeCapsule) {
    scope.launch {
      val existing = repository.getCurrentWardrobeCapsulesSnapshot().firstOrNull { it.id == capsule.id }
      if (existing == null) {
        if (!requireSpaceCreate(GovernanceSpace.WARDROBE)) return@launch
      } else {
        if (!requireSpaceEdit(
            GovernanceSpace.WARDROBE,
            existing.effectiveCreatedByUid,
            existing.effectiveCreatedByMemberId,
            existing.effectiveCreatedByName
          )
        ) return@launch
      }
      val (uid, memId, name) = currentActorAttribution()
      val ownerUid = existing?.ownerUid?.ifBlank { uid } ?: capsule.ownerUid.ifBlank { uid }
      val normalized = capsule.copy(
        ownerUid = ownerUid,
        createdByUid = existing?.createdByUid?.ifBlank { ownerUid } ?: capsule.createdByUid.ifBlank { ownerUid },
        createdByMemberId = existing?.createdByMemberId?.ifBlank { memId } ?: capsule.createdByMemberId.ifBlank { memId },
        createdByName = existing?.createdByName?.ifBlank { name } ?: capsule.createdByName.ifBlank { name }
      )
      repository.saveWardrobeCapsule(normalized)
      launchCloudSync(
        listOf("WARDROBE_CAPSULE" to normalized.id),
        if (normalized.isPrivate) null else ActivityCategory.WARDROBE,
        ActivityAction.UPDATED,
        "Updated capsule '${normalized.title}'",
        "familyos://wardrobe"
      ) { hid, uids ->
        workspaceSyncRepo.upsertWardrobeCapsule(hid, normalized, uids).getOrThrow()
      }
      showBanner("Saved capsule '${normalized.title}'.")
    }
  }

  fun deleteWardrobeCapsule(capsuleId: String) {
    scope.launch {
      val existing = repository.getCurrentWardrobeCapsulesSnapshot().firstOrNull { it.id == capsuleId }
      if (existing != null) {
        if (!requireSpaceDelete(
            GovernanceSpace.WARDROBE,
            existing.effectiveCreatedByUid,
            existing.effectiveCreatedByMemberId,
            existing.effectiveCreatedByName
          )
        ) return@launch
      } else if (!actorGovernance.value.isAdmin) {
        showBanner("🔒 Only an Admin or capsule creator can remove this capsule.")
        return@launch
      }
      repository.deleteWardrobeCapsule(capsuleId)
      launchCloudSync(
        listOf("WARDROBE_CAPSULE" to capsuleId),
        if (existing?.isPrivate == true) null else ActivityCategory.WARDROBE,
        ActivityAction.DELETED,
        "Removed capsule '${existing?.title ?: "Capsule"}'",
        "familyos://wardrobe"
      ) { hid, _ ->
        workspaceSyncRepo.deleteWardrobeCapsule(hid, capsuleId).getOrThrow()
      }
      showBanner("Removed capsule.")
    }
  }

  fun toggleCapsuleItemPacked(capsule: WardrobeCapsule, itemId: String) {
    if (!requireSpaceCheckOff(GovernanceSpace.WARDROBE)) return
    val updatedPacked = if (itemId in capsule.packedItemIds) {
      capsule.packedItemIds - itemId
    } else {
      (capsule.packedItemIds + itemId).distinct()
    }
    val updated = capsule.copy(packedItemIds = updatedPacked)
    scope.launch {
      repository.saveWardrobeCapsule(updated)
      val isOwnerOrAdmin = isCurrentActorOwnerOrAdmin(
        updated.effectiveCreatedByUid,
        updated.effectiveCreatedByMemberId,
        updated.effectiveCreatedByName
      )
      launchCloudSync(
        listOf("WARDROBE_CAPSULE" to updated.id),
        if (updated.isPrivate) null else ActivityCategory.WARDROBE,
        ActivityAction.UPDATED,
        "Updated packing list for '${updated.title}'",
        "familyos://wardrobe"
      ) { hid, uids ->
        if (isOwnerOrAdmin) {
          workspaceSyncRepo.upsertWardrobeCapsule(hid, updated, uids).getOrThrow()
        } else {
          workspaceSyncRepo.updateCapsuleChecklistPartial(
            householdId = hid,
            capsuleId = updated.id,
            packedItemIds = updated.packedItemIds,
            completedChecklist = updated.completedChecklist
          ).getOrThrow()
        }
      }
    }
  }

  fun toggleCapsuleChecklistEntry(capsule: WardrobeCapsule, entry: String) {
    if (!requireSpaceCheckOff(GovernanceSpace.WARDROBE)) return
    val updatedCompleted = if (entry in capsule.completedChecklist) {
      capsule.completedChecklist - entry
    } else {
      (capsule.completedChecklist + entry).distinct()
    }
    val updated = capsule.copy(completedChecklist = updatedCompleted)
    scope.launch {
      repository.saveWardrobeCapsule(updated)
      val isOwnerOrAdmin = isCurrentActorOwnerOrAdmin(
        updated.effectiveCreatedByUid,
        updated.effectiveCreatedByMemberId,
        updated.effectiveCreatedByName
      )
      launchCloudSync(
        listOf("WARDROBE_CAPSULE" to updated.id),
        if (updated.isPrivate) null else ActivityCategory.WARDROBE,
        ActivityAction.UPDATED,
        "Checked off capsule item in '${updated.title}'",
        "familyos://wardrobe"
      ) { hid, uids ->
        if (isOwnerOrAdmin) {
          workspaceSyncRepo.upsertWardrobeCapsule(hid, updated, uids).getOrThrow()
        } else {
          workspaceSyncRepo.updateCapsuleChecklistPartial(
            householdId = hid,
            capsuleId = updated.id,
            packedItemIds = updated.packedItemIds,
            completedChecklist = updated.completedChecklist
          ).getOrThrow()
        }
      }
    }
  }

  fun pushMissingSeasonalEssentialToShopping(
    season: WardrobeSeason,
    requirement: SeasonalEssentialRequirement
  ) {
    if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return
    scope.launch {
      val (uid, memId, actorName) = currentActorAttribution()
      val grocery = WardrobeBodyCareEngine.buildMissingSeasonalEssentialGroceryItem(
        season = season,
        requirement = requirement,
        memberId = memId,
        memberName = actorName,
        addedByMemberName = actorName
      ).copy(
        createdByUid = uid,
        createdByMemberId = memId,
        createdByName = actorName
      )
      repository.saveGroceryItem(grocery)
      WidgetUpdateDispatcher.refreshAll(application)
      launchCloudSync(
        listOf("GROCERY_ITEM" to grocery.id),
        ActivityCategory.GROCERY,
        ActivityAction.ADDED,
        "Queued missing ${season.displayName} wardrobe essential: ${requirement.label}",
        "familyos://grocery"
      ) { hid, uids ->
        householdRepo.createGroceryItem(item = grocery, householdId = hid, coMemberUids = uids).getOrThrow()
      }
      showBanner("Added '${grocery.name}' to Shared Shopping List.")
    }
  }

  // --- Body Care ---

  fun saveBodyCareRoutine(routine: BodyCareRoutine) {
    scope.launch {
      val existing = repository.getCurrentBodyCareRoutinesSnapshot().firstOrNull { it.id == routine.id }
      if (existing == null) {
        if (!requireSpaceCreate(GovernanceSpace.BODY_CARE)) return@launch
      } else {
        if (!requireSpaceEdit(
            GovernanceSpace.BODY_CARE,
            existing.effectiveCreatedByUid,
            existing.effectiveCreatedByMemberId,
            existing.effectiveCreatedByName
          )
        ) return@launch
      }
      val (uid, memId, name) = currentActorAttribution()
      val ownerUid = existing?.ownerUid?.ifBlank { uid } ?: routine.ownerUid.ifBlank { uid }
      val normalized = routine.copy(
        ownerUid = ownerUid,
        createdByUid = existing?.createdByUid?.ifBlank { ownerUid } ?: routine.createdByUid.ifBlank { ownerUid },
        createdByMemberId = existing?.createdByMemberId?.ifBlank { memId } ?: routine.createdByMemberId.ifBlank { memId },
        createdByName = existing?.createdByName?.ifBlank { name } ?: routine.createdByName.ifBlank { name }
      )
      repository.saveBodyCareRoutine(normalized)
      if (reminderSettings.value.bodyCareRemindersEnabled) {
        FamilyNotificationHelper.scheduleBodyRoutineAlarm(application, normalized)
      } else {
        FamilyNotificationHelper.cancelBodyRoutineAlarm(application, normalized.id)
      }
      launchCloudSync(
        listOf("BODY_ROUTINE" to normalized.id),
        if (normalized.isPrivate) null else ActivityCategory.BODY_CARE,
        ActivityAction.UPDATED,
        "Updated ${normalized.period.displayName} routine '${normalized.title}'",
        "familyos://bodycare"
      ) { hid, uids ->
        workspaceSyncRepo.upsertBodyCareRoutine(hid, normalized, uids).getOrThrow()
      }
      showBanner("Saved routine '${normalized.title}'.")
    }
  }

  fun deleteBodyCareRoutine(routineId: String) {
    scope.launch {
      val existing = repository.getCurrentBodyCareRoutinesSnapshot().firstOrNull { it.id == routineId }
      if (existing != null) {
        if (!requireSpaceDelete(
            GovernanceSpace.BODY_CARE,
            existing.effectiveCreatedByUid,
            existing.effectiveCreatedByMemberId,
            existing.effectiveCreatedByName
          )
        ) return@launch
      } else if (!actorGovernance.value.isAdmin) {
        showBanner("🔒 Only an Admin or routine creator can remove this routine.")
        return@launch
      }
      repository.deleteBodyCareRoutine(routineId)
      FamilyNotificationHelper.cancelBodyRoutineAlarm(application, routineId)
      launchCloudSync(
        listOf("BODY_ROUTINE" to routineId),
        if (existing?.isPrivate == true) null else ActivityCategory.BODY_CARE,
        ActivityAction.DELETED,
        "Removed routine '${existing?.title ?: "Routine"}'",
        "familyos://bodycare"
      ) { hid, _ ->
        workspaceSyncRepo.deleteBodyCareRoutine(hid, routineId).getOrThrow()
      }
      showBanner("Removed body care routine.")
    }
  }

  fun toggleBodyCareRoutineStep(routine: BodyCareRoutine, stepId: String) {
    if (!requireSpaceCheckOff(GovernanceSpace.BODY_CARE)) return
    scope.launch {
      val ownerUid = routine.ownerUid.ifBlank { currentUidOrEmpty() }
      val updated = WardrobeBodyCareEngine.toggleRoutineStep(
        routine = routine.copy(ownerUid = ownerUid),
        stepId = stepId
      )
      repository.saveBodyCareRoutine(updated)
      val isOwnerOrAdmin = isCurrentActorOwnerOrAdmin(
        updated.effectiveCreatedByUid,
        updated.effectiveCreatedByMemberId,
        updated.effectiveCreatedByName
      )
      launchCloudSync(
        listOf("BODY_ROUTINE" to updated.id),
        null,
        ActivityAction.UPDATED,
        "Checked off step in '${updated.title}'",
        "familyos://bodycare"
      ) { hid, uids ->
        if (isOwnerOrAdmin) {
          workspaceSyncRepo.upsertBodyCareRoutine(hid, updated, uids).getOrThrow()
        } else {
          workspaceSyncRepo.updateBodyCareRoutineProgressPartial(hid, updated).getOrThrow()
        }
      }
    }
  }

  fun completeBodyCareRoutine(routine: BodyCareRoutine) {
    completeBodyCareRoutineWithDiary(
      routine = routine,
      beforePhotoUri = "",
      afterPhotoUri = "",
      skinFeel = BodyCareSkinFeel.CALM_HYDRATED,
      diaryNotes = "",
      lowProductIds = emptyList()
    )
  }

  fun completeBodyCareRoutineWithDiary(
    routine: BodyCareRoutine,
    beforePhotoUri: String,
    afterPhotoUri: String,
    skinFeel: BodyCareSkinFeel,
    diaryNotes: String,
    lowProductIds: List<String>
  ) {
    if (!requireSpaceCheckOff(GovernanceSpace.BODY_CARE)) return
    scope.launch {
      val (uid, memId, actorName) = currentActorAttribution()
      val ownerUid = routine.ownerUid.ifBlank { uid }
      val result = WardrobeBodyCareEngine.completeRoutineTransition(
        routine = routine.copy(ownerUid = ownerUid),
        actorMemberId = memId,
        actorMemberName = actorName,
        ownerUid = uid.ifBlank { ownerUid },
        beforePhotoUri = beforePhotoUri,
        afterPhotoUri = afterPhotoUri,
        skinFeel = skinFeel,
        diaryNotes = diaryNotes
      )
      val stampedLog = result.log.copy(
        createdByUid = result.log.createdByUid.ifBlank { uid },
        createdByMemberId = result.log.createdByMemberId.ifBlank { memId },
        createdByName = result.log.createdByName.ifBlank { actorName }
      )
      repository.saveBodyCareRoutine(result.updatedRoutine)
      repository.addBodyCareLog(stampedLog)

      val flaggedProducts = mutableListOf<BodyCareProduct>()
      val createdGroceries = mutableListOf<GroceryItem>()
      if (lowProductIds.isNotEmpty()) {
        val allProducts = repository.getCurrentBodyCareProductsSnapshot()
        val lowSet = lowProductIds.toSet()
        val canCreateGrocery = actorGovernance.value.canCreate(GovernanceSpace.KITCHEN)
        for (prod in allProducts) {
          if (prod.id in lowSet) {
            val updatedProd = prod.copy(stockLevel = StockLevel.LOW)
            repository.saveBodyCareProduct(updatedProd)
            flaggedProducts.add(updatedProd)
            if (canCreateGrocery) {
              val grocery = WardrobeBodyCareEngine.buildRefillGroceryItem(
                product = updatedProd,
                addedByMemberName = actorName
              ).copy(
                createdByUid = uid,
                createdByMemberId = memId,
                createdByName = actorName
              )
              repository.saveGroceryItem(grocery)
              createdGroceries.add(grocery)
            }
          }
        }
        if (createdGroceries.isNotEmpty()) {
          WidgetUpdateDispatcher.refreshAll(application)
        }
      }

      if (reminderSettings.value.bodyCareRemindersEnabled) {
        FamilyNotificationHelper.scheduleBodyRoutineAlarm(application, result.updatedRoutine)
      } else {
        FamilyNotificationHelper.cancelBodyRoutineAlarm(application, result.updatedRoutine.id)
      }
      val isRoutineOwnerOrAdmin = isCurrentActorOwnerOrAdmin(
        result.updatedRoutine.effectiveCreatedByUid,
        result.updatedRoutine.effectiveCreatedByMemberId,
        result.updatedRoutine.effectiveCreatedByName
      )
      val clearEntities = buildList {
        add("BODY_ROUTINE" to result.updatedRoutine.id)
        add("BODY_LOG" to stampedLog.id)
        flaggedProducts.forEach { add("BODY_PRODUCT" to it.id) }
        createdGroceries.forEach { add("GROCERY_ITEM" to it.id) }
      }
      launchCloudSync(
        clearEntities,
        if (result.updatedRoutine.isPrivate) null else ActivityCategory.BODY_CARE,
        ActivityAction.COMPLETED,
        result.message,
        "familyos://bodycare"
      ) { hid, uids ->
        if (isRoutineOwnerOrAdmin) {
          workspaceSyncRepo.upsertBodyCareRoutine(hid, result.updatedRoutine, uids).getOrThrow()
        } else {
          workspaceSyncRepo.updateBodyCareRoutineProgressPartial(hid, result.updatedRoutine).getOrThrow()
        }
        workspaceSyncRepo.upsertBodyCareLog(hid, stampedLog, uids).getOrThrow()
        flaggedProducts.forEach { prod ->
          if (isCurrentActorOwnerOrAdmin(
              prod.effectiveCreatedByUid,
              prod.effectiveCreatedByMemberId,
              prod.effectiveCreatedByName
            )
          ) {
            workspaceSyncRepo.upsertBodyCareProduct(hid, prod, uids).getOrThrow()
          } else {
            workspaceSyncRepo.updateBodyCareProductStockPartial(
              householdId = hid,
              productId = prod.id,
              stockLevel = prod.stockLevel
            ).getOrThrow()
          }
        }
        createdGroceries.forEach { g ->
          householdRepo.createGroceryItem(item = g, householdId = hid, coMemberUids = uids).getOrThrow()
        }
      }
      val lowSuffix = if (flaggedProducts.isNotEmpty()) " • Flagged ${flaggedProducts.size} product refill(s)." else ""
      showBanner(result.message + lowSuffix)
    }
  }

  fun saveBodyCareProduct(product: BodyCareProduct) {
    scope.launch {
      val existing = repository.getCurrentBodyCareProductsSnapshot().firstOrNull { it.id == product.id }
      if (existing == null) {
        if (!requireSpaceCreate(GovernanceSpace.BODY_CARE)) return@launch
      } else {
        if (!requireSpaceEdit(
            GovernanceSpace.BODY_CARE,
            existing.effectiveCreatedByUid,
            existing.effectiveCreatedByMemberId,
            existing.effectiveCreatedByName
          )
        ) return@launch
      }
      val (uid, memId, name) = currentActorAttribution()
      val ownerUid = existing?.ownerUid?.ifBlank { uid } ?: product.ownerUid.ifBlank { uid }
      val normalized = product.copy(
        ownerUid = ownerUid,
        createdByUid = existing?.createdByUid?.ifBlank { ownerUid } ?: product.createdByUid.ifBlank { ownerUid },
        createdByMemberId = existing?.createdByMemberId?.ifBlank { memId } ?: product.createdByMemberId.ifBlank { memId },
        createdByName = existing?.createdByName?.ifBlank { name } ?: product.createdByName.ifBlank { name }
      )
      repository.saveBodyCareProduct(normalized)
      launchCloudSync(
        listOf("BODY_PRODUCT" to normalized.id),
        if (normalized.isPrivate) null else ActivityCategory.BODY_CARE,
        ActivityAction.UPDATED,
        "Updated body care item '${normalized.name}'",
        "familyos://bodycare"
      ) { hid, uids ->
        workspaceSyncRepo.upsertBodyCareProduct(hid, normalized, uids).getOrThrow()
      }
      showBanner("Saved '${normalized.name}' to Body Care shelf.")
    }
  }

  fun deleteBodyCareProduct(productId: String) {
    scope.launch {
      val existing = repository.getCurrentBodyCareProductsSnapshot().firstOrNull { it.id == productId }
      if (existing != null) {
        if (!requireSpaceDelete(
            GovernanceSpace.BODY_CARE,
            existing.effectiveCreatedByUid,
            existing.effectiveCreatedByMemberId,
            existing.effectiveCreatedByName
          )
        ) return@launch
      } else if (!actorGovernance.value.isAdmin) {
        showBanner("🔒 Only an Admin or product creator can remove this item.")
        return@launch
      }
      repository.deleteBodyCareProduct(productId)
      launchCloudSync(
        listOf("BODY_PRODUCT" to productId),
        if (existing?.isPrivate == true) null else ActivityCategory.BODY_CARE,
        ActivityAction.DELETED,
        "Removed '${existing?.name ?: "product"}' from Body Care shelf",
        "familyos://bodycare"
      ) { hid, _ ->
        workspaceSyncRepo.deleteBodyCareProduct(hid, productId).getOrThrow()
      }
      showBanner("Removed '${existing?.name ?: "product"}' from shelf.")
    }
  }

  fun adjustProductStockLevel(product: BodyCareProduct, nextLevel: StockLevel) {
    if (!requireSpaceCheckOff(GovernanceSpace.BODY_CARE)) return
    val updated = product.copy(stockLevel = nextLevel)
    scope.launch {
      repository.saveBodyCareProduct(updated)
      val isOwnerOrAdmin = isCurrentActorOwnerOrAdmin(
        updated.effectiveCreatedByUid,
        updated.effectiveCreatedByMemberId,
        updated.effectiveCreatedByName
      )
      launchCloudSync(
        listOf("BODY_PRODUCT" to updated.id),
        if (updated.isPrivate) null else ActivityCategory.BODY_CARE,
        ActivityAction.UPDATED,
        "Updated '${updated.name}' shelf stock to ${nextLevel.displayName}",
        "familyos://bodycare"
      ) { hid, uids ->
        if (isOwnerOrAdmin) {
          workspaceSyncRepo.upsertBodyCareProduct(hid, updated, uids).getOrThrow()
        } else {
          workspaceSyncRepo.updateBodyCareProductStockPartial(
            householdId = hid,
            productId = updated.id,
            stockLevel = updated.stockLevel
          ).getOrThrow()
        }
      }
      showBanner("Updated '${updated.name}' stock to ${nextLevel.displayName}.")
    }
  }

  fun markProductRestocked(product: BodyCareProduct) {
    if (!requireSpaceCheckOff(GovernanceSpace.BODY_CARE)) return
    val isOwnerOrAdmin = isCurrentActorOwnerOrAdmin(
      product.effectiveCreatedByUid,
      product.effectiveCreatedByMemberId,
      product.effectiveCreatedByName
    )
    if (isOwnerOrAdmin) {
      saveBodyCareProduct(
        product.copy(
          stockLevel = StockLevel.FULL,
          openedDate = WardrobeBodyCareEngine.todayIsoDate()
        )
      )
    } else {
      adjustProductStockLevel(product, StockLevel.FULL)
    }
  }

  fun addBodyCareRefillToShopping(product: BodyCareProduct) {
    if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return
    scope.launch {
      val (uid, memId, actorName) = currentActorAttribution()
      val grocery = WardrobeBodyCareEngine.buildRefillGroceryItem(
        product = product,
        addedByMemberName = actorName
      ).copy(
        createdByUid = uid,
        createdByMemberId = memId,
        createdByName = actorName
      )
      repository.saveGroceryItem(grocery)
      WidgetUpdateDispatcher.refreshAll(application)
      launchCloudSync(
        listOf("GROCERY_ITEM" to grocery.id),
        if (product.isPrivate) null else ActivityCategory.GROCERY,
        ActivityAction.ADDED,
        "Queued Body Care refill: ${grocery.name}",
        "familyos://grocery"
      ) { hid, uids ->
        householdRepo.createGroceryItem(item = grocery, householdId = hid, coMemberUids = uids).getOrThrow()
      }
      showBanner("Added '${grocery.name}' refill to Shared Shopping List.")
    }
  }

  fun pushAllDueBodyCareRefillsToShopping() {
    if (!requireSpaceCreate(GovernanceSpace.KITCHEN)) return
    scope.launch {
      val warningDays = appSettings.value.bodyCareExpiryWarningDays
      val products = repository.getCurrentBodyCareProductsSnapshot()
      val due = products.filter {
        WardrobeBodyCareEngine.productNeedsRefill(
          product = it,
          todayDate = selectedDate.value,
          warningDays = warningDays
        )
      }
      if (due.isEmpty()) {
        showBanner("All bathroom & body care products are stocked and fresh.")
        return@launch
      }
      val (uid, memId, actorName) = currentActorAttribution()
      val createdGroceries = due.map { prod ->
        WardrobeBodyCareEngine.buildRefillGroceryItem(prod, addedByMemberName = actorName).copy(
          createdByUid = uid,
          createdByMemberId = memId,
          createdByName = actorName
        )
      }
      createdGroceries.forEach { repository.saveGroceryItem(it) }
      WidgetUpdateDispatcher.refreshAll(application)
      val hasShared = due.any { !it.isPrivate }
      launchCloudSync(
        createdGroceries.map { "GROCERY_ITEM" to it.id },
        if (hasShared) ActivityCategory.GROCERY else null,
        ActivityAction.ADDED,
        "Queued ${createdGroceries.size} Body Care refill(s) to Shopping List",
        "familyos://grocery"
      ) { hid, uids ->
        createdGroceries.forEach { item ->
          householdRepo.createGroceryItem(item = item, householdId = hid, coMemberUids = uids).getOrThrow()
        }
      }
      showBanner("Queued ${createdGroceries.size} low/expiring body care refill(s) to Shopping List.")
    }
  }
}
