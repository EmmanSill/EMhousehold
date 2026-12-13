package com.example.familyos.model

import java.util.UUID

/**
 * The four optimization pillars that every AI wishlist audit evaluates across
 * Kitchen, Chores, Wardrobe, and Body Care.
 */
enum class WishlistGoalPillar(
  val displayName: String,
  val shortLabel: String,
  val auditFocus: String
) {
  BEAUTY(
    displayName = "Beauty & Aesthetics",
    shortLabel = "Beauty",
    auditFocus = "visual harmony, elevated textures, cohesive styling, and calming display"
  ),
  ORGANIZATION(
    displayName = "Organization & Order",
    shortLabel = "Organization",
    auditFocus = "smart storage, zoning, clear visibility, labeling, and clutter reduction"
  ),
  EFFICIENCY(
    displayName = "Efficiency & Speed",
    shortLabel = "Efficiency",
    auditFocus = "time-saving tools, smoother workflows, fewer steps, and lower daily friction"
  ),
  EFFECTIVENESS(
    displayName = "Effectiveness & Results",
    shortLabel = "Effectiveness",
    auditFocus = "higher performance, durability, better outcomes, and closing true functional gaps"
  );

  companion object {
    fun fromWireValue(raw: String?): WishlistGoalPillar? {
      val clean = raw?.trim()?.uppercase()?.replace('-', '_')?.replace(' ', '_') ?: return null
      return entries.firstOrNull { it.name == clean || it.shortLabel.equals(raw.trim(), ignoreCase = true) }
    }
  }
}

enum class WishlistPriority(val displayName: String, val sortWeight: Int) {
  ESSENTIAL("Essential", 0),
  HIGH_IMPACT("High Impact", 1),
  NICE_TO_HAVE("Nice to Have", 2);

  companion object {
    fun fromWireValue(raw: String?): WishlistPriority {
      val clean = raw?.trim()?.uppercase()?.replace('-', '_')?.replace(' ', '_') ?: return HIGH_IMPACT
      return entries.firstOrNull { it.name == clean } ?: HIGH_IMPACT
    }
  }
}

/**
 * Persisted wishlist entry scoped to one of the four FamilyOS spaces.
 * Shared with the household by default (`isPrivate = false`), with a per-item
 * Private Personal option (`isPrivate = true`) enforced locally and in Firestore rules.
 */
data class WishlistItem(
  val id: String = "wish_${UUID.randomUUID().toString().take(12)}",
  val space: SpaceWorkspace,
  val title: String,
  val categoryTag: String = "General",
  val goalPillars: List<WishlistGoalPillar> = listOf(WishlistGoalPillar.ORGANIZATION),
  val priority: WishlistPriority = WishlistPriority.HIGH_IMPACT,
  val estimatedCostCents: Int = 0,
  val rationale: String = "",
  val notes: String = "",
  val aiSuggested: Boolean = false,
  val purchased: Boolean = false,
  val purchasedAtMillis: Long = 0L,
  val isPrivate: Boolean = false,
  val ownerMemberId: String = "",
  val ownerMemberName: String = "",
  val ownerUid: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis()
) {
  val effectiveCreatedByUid: String
    get() = createdByUid.ifBlank { ownerUid }

  val effectiveCreatedByMemberId: String
    get() = createdByMemberId.ifBlank { ownerMemberId }

  val effectiveCreatedByName: String
    get() = createdByName.ifBlank { ownerMemberName }
}

/**
 * Ephemeral AI-generated recommendation produced by auditing live space data.
 * Can be saved into the persisted [WishlistItem] list (Shared or Private) or dismissed.
 */
data class AiWishlistSuggestion(
  val id: String = "aisug_${UUID.randomUUID().toString().take(10)}",
  val space: SpaceWorkspace,
  val title: String,
  val categoryTag: String,
  val goalPillars: List<WishlistGoalPillar>,
  val priority: WishlistPriority,
  val estimatedCostCents: Int,
  val rationale: String,
  val evidenceTag: String = ""
) {
  fun toWishlistItem(
    isPrivate: Boolean,
    ownerMemberId: String,
    ownerMemberName: String,
    ownerUid: String,
    nowMillis: Long = System.currentTimeMillis()
  ): WishlistItem = WishlistItem(
    space = space,
    title = title.trim().take(140),
    categoryTag = categoryTag.trim().take(60).ifBlank { "AI Pick" },
    goalPillars = goalPillars.ifEmpty { listOf(WishlistGoalPillar.EFFECTIVENESS) }.distinct(),
    priority = priority,
    estimatedCostCents = estimatedCostCents.coerceAtLeast(0),
    rationale = rationale.trim().take(600),
    notes = evidenceTag.trim().take(400),
    aiSuggested = true,
    purchased = false,
    purchasedAtMillis = 0L,
    isPrivate = isPrivate,
    ownerMemberId = ownerMemberId,
    ownerMemberName = ownerMemberName,
    ownerUid = ownerUid,
    createdByUid = ownerUid,
    createdByMemberId = ownerMemberId,
    createdByName = ownerMemberName,
    createdAtMillis = nowMillis,
    updatedAtMillis = nowMillis
  )
}

/**
 * Per-space AI audit lifecycle state cached in MainViewModel so users can switch
 * spaces or tabs without losing freshly audited recommendations.
 */
sealed interface SpaceWishlistAiState {
  data object Idle : SpaceWishlistAiState
  data class Loading(val auditProgressMessage: String) : SpaceWishlistAiState
  data class Success(
    val auditHeadline: String,
    val suggestions: List<AiWishlistSuggestion>,
    val auditedAtMillis: Long
  ) : SpaceWishlistAiState
  data class Error(val message: String) : SpaceWishlistAiState
}
