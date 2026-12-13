package com.example.familyos.model

enum class OutfitSlotRole(
  val displayName: String,
  val shortLabel: String,
  val defaultNormalizedX: Float,
  val defaultNormalizedY: Float,
  val defaultZIndex: Int
) {
  HEAD_CAP("Cap / Headwear", "Cap", 0.50f, 0.11f, 50),
  NECK_SCARF("Scarf / Neckwear", "Scarf", 0.50f, 0.23f, 40),
  UPPER_TOP("Cloth / Top & Shirt", "Top", 0.50f, 0.38f, 20),
  OUTER_LAYER("Outerwear / Jacket", "Coat", 0.50f, 0.41f, 30),
  FULL_DRESS("Dress / One-Piece", "Dress", 0.50f, 0.51f, 25),
  LOWER_PANTS("Pants / Bottoms", "Pants", 0.50f, 0.65f, 10),
  FEET_SHOES("Shoes / Footwear", "Shoes", 0.50f, 0.88f, 15),
  ACCENT_ACCESSORY("Accessory / Bag", "Bag", 0.79f, 0.54f, 55)
}

enum class WardrobeCategory(
  val displayName: String,
  val shortLabel: String,
  val defaultMaxWears: Int,
  val defaultSlotRole: OutfitSlotRole = OutfitSlotRole.UPPER_TOP
) {
  TOPS("Clothes / Tops & Shirts", "Clothes / Tops", 1, OutfitSlotRole.UPPER_TOP),
  CAPS("Caps & Headwear", "Caps", 8, OutfitSlotRole.HEAD_CAP),
  SCARFS("Scarfs & Neckwear", "Scarfs", 6, OutfitSlotRole.NECK_SCARF),
  BOTTOMS("Pants & Bottoms", "Pants", 3, OutfitSlotRole.LOWER_PANTS),
  DRESSES_SUITS("Dresses & Suits", "Dresses", 2, OutfitSlotRole.FULL_DRESS),
  SHOES("Shoes & Footwear", "Shoes", 8, OutfitSlotRole.FEET_SHOES),
  OUTERWEAR("Outerwear & Knits", "Outerwear", 5, OutfitSlotRole.OUTER_LAYER),
  ACCESSORIES("Accessories & Bags", "Accessories", 6, OutfitSlotRole.ACCENT_ACCESSORY),
  ACTIVEWEAR("Activewear", "Activewear", 1, OutfitSlotRole.UPPER_TOP),
  LOUNGEWEAR("Sleep & Lounge", "Lounge", 2, OutfitSlotRole.UPPER_TOP)
}

enum class WardrobeSeason(val displayName: String) {
  ALL_SEASON("All Season"),
  SPRING("Spring"),
  SUMMER("Summer"),
  AUTUMN("Autumn"),
  WINTER("Winter")
}

enum class GarmentStatus(val displayName: String, val badgeLabel: String) {
  CLEAN("Ready / Clean", "Clean"),
  WORN("Worn Once", "Worn"),
  IN_WASH("In Laundry", "In Wash"),
  NEEDS_REPAIR("Needs Care", "Repair")
}

enum class CapsuleType(val displayName: String) {
  SEASONAL_CAPSULE("Seasonal Capsule"),
  TRIP_PACKING("Trip Packing"),
  EVENT_EDIT("Occasion Edit")
}

enum class OutfitCanvasMode(val displayName: String, val shortLabel: String) {
  HEAD_TO_TOE_SLOTS("Head-to-Toe Body Slots", "Body Slots"),
  FREEFORM_COLLAGE("Freeform Collage Board", "Freeform Board")
}

data class OutfitCanvasPlacement(
  val itemId: String,
  val slotRole: OutfitSlotRole = OutfitSlotRole.UPPER_TOP,
  val normalizedX: Float = 0.50f,
  val normalizedY: Float = 0.45f,
  val scale: Float = 1.0f,
  val rotationDegrees: Float = 0f,
  val zIndex: Int = 1
)

data class WardrobeItem(
  val id: String,
  val name: String,
  val category: WardrobeCategory = WardrobeCategory.TOPS,
  val season: WardrobeSeason = WardrobeSeason.ALL_SEASON,
  val color: String = "",
  val size: String = "",
  val brand: String = "",
  val fabricCareNotes: String = "",
  val ownerMemberId: String = "",
  val ownerMemberName: String = "Household",
  val ownerUid: String = "",
  val wearCountSinceWash: Int = 0,
  val totalWearCount: Int = 0,
  val maxWearsBeforeWash: Int = 2,
  val status: GarmentStatus = GarmentStatus.CLEAN,
  val isPrivate: Boolean = false,
  val isFavorite: Boolean = false,
  val notes: String = "",
  val photoUri: String = "",
  val cutoutPhotoUri: String = "",
  val cutoutThreshold: Int = 36,
  val featherEdges: Boolean = true,
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
) {
  /** Primary display photo for the garment — always uses the original uploaded photo directly. */
  val effectiveDisplayPhotoUri: String
    get() = photoUri.trim()

  /** Backwards-compatible alias kept for existing callers; resolves directly to [photoUri]. */
  val effectiveTransparentUri: String
    get() = effectiveDisplayPhotoUri

  val isWearableNow: Boolean
    get() = status == GarmentStatus.CLEAN || status == GarmentStatus.WORN

  val effectiveCreatedByUid: String
    get() = createdByUid.ifBlank { ownerUid }

  val effectiveCreatedByMemberId: String
    get() = createdByMemberId.ifBlank { ownerMemberId }

  val effectiveCreatedByName: String
    get() = createdByName.ifBlank { ownerMemberName }
}

data class OutfitPlan(
  val id: String,
  val dateString: String, // YYYY-MM-DD
  val memberId: String = "",
  val memberName: String = "Household",
  val ownerUid: String = "",
  val title: String,
  val occasion: String = "Daily",
  val weatherTag: String = "Mild",
  val itemIds: List<String> = emptyList(),
  val isWornCompleted: Boolean = false,
  val isPrivate: Boolean = false,
  val notes: String = "",
  val season: WardrobeSeason = WardrobeSeason.ALL_SEASON,
  val canvasMode: OutfitCanvasMode = OutfitCanvasMode.HEAD_TO_TOE_SLOTS,
  val canvasPlacements: List<OutfitCanvasPlacement> = emptyList(),
  val colorHarmonyNote: String = "",
  val aiStylistRationale: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
) {
  val effectiveCreatedByUid: String
    get() = createdByUid.ifBlank { ownerUid }

  val effectiveCreatedByMemberId: String
    get() = createdByMemberId.ifBlank { memberId }

  val effectiveCreatedByName: String
    get() = createdByName.ifBlank { memberName }

  fun resolvedPlacements(itemsById: Map<String, WardrobeItem>): List<OutfitCanvasPlacement> {
    if (canvasPlacements.isNotEmpty()) {
      val existingIds = canvasPlacements.map { it.itemId }.toSet()
      val missingIds = itemIds.filter { it !in existingIds }
      if (missingIds.isEmpty()) return canvasPlacements.sortedBy { it.zIndex }
      val appended = missingIds.mapIndexed { idx, id ->
        val slot = itemsById[id]?.category?.defaultSlotRole ?: OutfitSlotRole.UPPER_TOP
        OutfitCanvasPlacement(
          itemId = id,
          slotRole = slot,
          normalizedX = slot.defaultNormalizedX,
          normalizedY = slot.defaultNormalizedY,
          scale = 1.0f,
          rotationDegrees = 0f,
          zIndex = slot.defaultZIndex + idx
        )
      }
      return (canvasPlacements + appended).sortedBy { it.zIndex }
    }
    return itemIds.mapIndexed { idx, id ->
      val slot = itemsById[id]?.category?.defaultSlotRole ?: OutfitSlotRole.UPPER_TOP
      OutfitCanvasPlacement(
        itemId = id,
        slotRole = slot,
        normalizedX = slot.defaultNormalizedX,
        normalizedY = slot.defaultNormalizedY,
        scale = 1.0f,
        rotationDegrees = 0f,
        zIndex = slot.defaultZIndex + idx
      )
    }.sortedBy { it.zIndex }
  }
}

data class WardrobeCapsule(
  val id: String,
  val title: String,
  val capsuleType: CapsuleType = CapsuleType.TRIP_PACKING,
  val memberId: String = "",
  val memberName: String = "Household",
  val ownerUid: String = "",
  val startDate: String = "",
  val endDate: String = "",
  val itemIds: List<String> = emptyList(),
  val packedItemIds: List<String> = emptyList(),
  val extraChecklist: List<String> = emptyList(),
  val completedChecklist: List<String> = emptyList(),
  val isPrivate: Boolean = false,
  val notes: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
) {
  val effectiveCreatedByUid: String
    get() = createdByUid.ifBlank { ownerUid }

  val effectiveCreatedByMemberId: String
    get() = createdByMemberId.ifBlank { memberId }

  val effectiveCreatedByName: String
    get() = createdByName.ifBlank { memberName }
}
