package com.example.familyos.model

import com.example.familyos.data.local.SyncQueueEntity

enum class SpaceWorkspace(
  val title: String,
  val shortLabel: String,
  val subtitle: String,
  val deepLink: String
) {
  KITCHEN(
    title = "Kitchen",
    shortLabel = "Kitchen",
    subtitle = "Meals, Cookbook & Pantry",
    deepLink = "familyos://today"
  ),
  CHORES(
    title = "Chores",
    shortLabel = "Chores",
    subtitle = "Rotations, Points & Rewards",
    deepLink = "familyos://chores"
  ),
  WARDROBE(
    title = "Wardrobe",
    shortLabel = "Wardrobe",
    subtitle = "Closet, Outfits & Capsules",
    deepLink = "familyos://wardrobe"
  ),
  BODY_CARE(
    title = "Body Care",
    shortLabel = "Body Care",
    subtitle = "Routines, Shelf & Refills",
    deepLink = "familyos://bodycare"
  ),
  LIBRARY_GROWTH(
    title = "Library & Growth",
    shortLabel = "Library",
    subtitle = "Books, Study Areas & Goals",
    deepLink = "familyos://library"
  ),
  FINANCE(
    title = "Finance",
    shortLabel = "Finance",
    subtitle = "Cash Flow, Bills & Home Bank",
    deepLink = "familyos://finance"
  )
}

enum class ActivityCategory(val displayName: String, val defaultDeepLink: String) {
  RECIPE("Cookbook", "familyos://cookbook"),
  MEAL("Meal Calendar", "familyos://calendar"),
  GROCERY("Shopping List", "familyos://grocery"),
  INVENTORY("Kitchen Pantry", "familyos://inventory"),
  WASTE("Food Waste", "familyos://today"),
  PROFILE("Family Profiles", "familyos://sync"),
  SETTINGS("Household Settings", "familyos://sync"),
  HOUSEHOLD("Household", "familyos://sync"),
  CHORE("Household Chores", "familyos://chores"),
  WARDROBE("Family Wardrobe", "familyos://wardrobe"),
  BODY_CARE("Body Care", "familyos://bodycare"),
  RELATIONSHIPS("Relationships", "familyos://relationships"),
  LIBRARY_GROWTH("Library & Growth", "familyos://library"),
  CHECKLIST("Checklists", "familyos://checklists"),
  GOALS("Goals & Projects", "familyos://goals"),
  ROUTINES("Routines", "familyos://routines"),
  FINANCE("Finance & Home Bank", "familyos://finance")
}

enum class ActivityAction(val verb: String) {
  ADDED("added"),
  UPDATED("updated"),
  DELETED("removed"),
  COMPLETED("completed"),
  SYNCED("synced")
}

data class HouseholdActivityEvent(
  val id: String,
  val userId: String,
  val householdId: String,
  val actorName: String,
  val entityCategory: ActivityCategory,
  val actionType: ActivityAction,
  val summary: String,
  val deepLinkUri: String,
  val timestampMillis: Long
)

enum class SyncStateLevel(val label: String) {
  LIVE_SYNCED("Live Sync Active"),
  SYNCING("Syncing Changes..."),
  OFFLINE_QUEUED("Offline • Queued Locally"),
  ATTENTION_NEEDED("Sync Needs Attention"),
  GUEST_LOCAL("Local On-Device Mode")
}

data class SyncDomainHealth(
  val key: String,
  val label: String,
  val itemCount: Int,
  val pendingCount: Int,
  val isListening: Boolean
)

data class SyncDiagnosticsState(
  val isOnline: Boolean = true,
  val isSignedIn: Boolean = false,
  val isSyncingNow: Boolean = false,
  val stateLevel: SyncStateLevel = SyncStateLevel.GUEST_LOCAL,
  val householdName: String = "Family Kitchen",
  val inviteCode: String = "",
  val memberCount: Int = 1,
  val pendingQueueCount: Int = 0,
  val failedQueueCount: Int = 0,
  val lastSyncedAtMillis: Long = 0L,
  val lastErrorMessage: String? = null,
  val activeListenerCount: Int = 0,
  val householdAlertsEnabled: Boolean = true,
  val domains: List<SyncDomainHealth> = emptyList()
)

/**
 * Pure last-edit-wins deduplicator for queued offline Room mutations.
 * Preserves chronological replay order of each entity's latest effective operation
 * while collecting superseded idempotency keys so they can be pruned once replayed.
 */
data class DeduplicatedSyncOp(
  val effectiveOperation: SyncQueueEntity,
  val coveredIdempotencyKeys: List<String>
)

object SyncQueueDeduplicator {
  fun deduplicateChronologically(operations: List<SyncQueueEntity>): List<DeduplicatedSyncOp> {
    if (operations.isEmpty()) return emptyList()
    val sorted = operations.sortedWith(
      compareBy<SyncQueueEntity> { it.createdAtMillis }.thenBy { it.idempotencyKey }
    )
    val groupedByEntity = LinkedHashMap<Pair<String, String>, MutableList<SyncQueueEntity>>()
    for (op in sorted) {
      val key = op.entityType.uppercase() to op.entityId
      groupedByEntity.getOrPut(key) { mutableListOf() }.add(op)
    }
    return groupedByEntity.values
      .map { group ->
        val latest = group.last()
        DeduplicatedSyncOp(
          effectiveOperation = latest,
          coveredIdempotencyKeys = group.map { it.idempotencyKey }
        )
      }
      .sortedBy { it.effectiveOperation.createdAtMillis }
  }
}

/**
 * Pure filter deciding which incoming cloud activity events should trigger
 * an in-app banner and Android system notification on the local device.
 */
object HouseholdActivityAlertFilter {
  fun selectNewRemoteAlerts(
    incomingEvents: List<HouseholdActivityEvent>,
    currentUserUid: String?,
    sessionStartMillis: Long,
    alreadyNotifiedIds: Set<String>
  ): List<HouseholdActivityEvent> {
    if (currentUserUid.isNullOrBlank()) return emptyList()
    return incomingEvents
      .asSequence()
      .filter { it.id.isNotBlank() }
      .filter { it.userId != currentUserUid }
      .filter { it.id !in alreadyNotifiedIds }
      .filter { it.timestampMillis >= sessionStartMillis - 5_000L }
      .sortedBy { it.timestampMillis }
      .toList()
  }
}
