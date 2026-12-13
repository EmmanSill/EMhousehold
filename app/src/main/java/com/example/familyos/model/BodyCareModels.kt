package com.example.familyos.model

enum class BodyCarePeriod(val displayName: String, val shortLabel: String, val defaultTime: String) {
  MORNING("Morning AM", "AM", "07:30"),
  EVENING("Evening PM", "PM", "21:15"),
  WEEKLY("Weekly Ritual", "Weekly", "19:00")
}

enum class BodyCareCategory(val displayName: String) {
  SKINCARE("Skincare"),
  HAIRCARE("Hair & Scalp"),
  BODY_BATH("Body & Bath"),
  ORAL_CARE("Oral Care"),
  SUN_CARE("Sun Protection"),
  FRAGRANCE_WELLNESS("Wellness & Balm")
}

enum class StockLevel(val displayName: String, val sortPriority: Int, val percentFilled: Int) {
  FULL("Full", 3, 100),
  HALF("Half", 2, 50),
  LOW("Running Low", 1, 20),
  EMPTY("Empty / Out", 0, 0)
}

enum class ProductExpiryState(val displayName: String) {
  FRESH("Fresh"),
  EXPIRING_SOON("Expiring Soon"),
  EXPIRED("Expired")
}

enum class BodyCareDocumentType(val displayName: String, val shortBadge: String) {
  DERM_NOTE("Dermatologist Note", "DERM NOTE"),
  INGREDIENT_GUIDE("Ingredient & Layering Guide", "INGREDIENT GUIDE"),
  ROUTINE_SOP_PDF("Routine Protocol / PDF", "PROTOCOL PDF"),
  PATCH_TEST_CARD("Patch Test & Safety Record", "SAFETY RECORD")
}

enum class BodyCareSkinFeel(val displayName: String, val badgeLabel: String) {
  CALM_HYDRATED("Calm & Hydrated", "Calm & Hydrated"),
  GLOWING_SMOOTH("Glowing & Smooth", "Glowing & Smooth"),
  BALANCED("Balanced & Fresh", "Balanced"),
  MILD_SENSITIVITY("Mild Sensitivity / Patch Test", "Watch / Patch Test")
}

data class BodyCareStepItem(
  val id: String,
  val title: String,
  val linkedProductId: String = "",
  val linkedProductName: String = "",
  val waitSeconds: Int = 0,
  val ingredientNote: String = "",
  val isCompleted: Boolean = false
)

data class BodyCareAttachment(
  val id: String,
  val title: String,
  val type: BodyCareDocumentType = BodyCareDocumentType.DERM_NOTE,
  val uriString: String = "",
  val sourceOrDoctor: String = "",
  val conflictWarning: String = "",
  val summaryNotes: String = ""
)

data class BodyCareRoutine(
  val id: String,
  val title: String,
  val period: BodyCarePeriod = BodyCarePeriod.MORNING,
  val category: BodyCareCategory = BodyCareCategory.SKINCARE,
  val memberId: String = "",
  val memberName: String = "Household",
  val ownerUid: String = "",
  val daysOfWeek: List<String> = emptyList(), // empty = daily; or MON, TUE, WED, THU, FRI, SAT, SUN
  val steps: List<String> = emptyList(),
  val stepItems: List<BodyCareStepItem> = emptyList(),
  val attachments: List<BodyCareAttachment> = emptyList(),
  val referencePhotoUri: String = "",
  val estimatedDurationMinutes: Int = 8,
  val skinCyclingTag: String = "",
  val reminderTime: String = "07:30",
  val reminderEnabled: Boolean = true,
  val streakDays: Int = 0,
  val lastCompletedDate: String = "",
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

  val resolvedStepItems: List<BodyCareStepItem>
    get() = if (stepItems.isNotEmpty()) {
      stepItems
    } else {
      steps.mapIndexed { index, text ->
        BodyCareStepItem(
          id = "${id}_step_${index + 1}",
          title = text
        )
      }
    }

  val completedStepCount: Int
    get() = resolvedStepItems.count { it.isCompleted }

  val totalWaitSeconds: Int
    get() = resolvedStepItems.sumOf { it.waitSeconds.coerceAtLeast(0) }
}

data class BodyCareProduct(
  val id: String,
  val name: String,
  val brand: String = "",
  val category: BodyCareCategory = BodyCareCategory.SKINCARE,
  val stockLevel: StockLevel = StockLevel.FULL,
  val ownerMemberId: String = "",
  val ownerMemberName: String = "Shared Bath",
  val ownerUid: String = "",
  val openedDate: String = "", // YYYY-MM-DD
  val paoMonths: Int = 12, // Period After Opening in months (0 = no PAO)
  val expiryDate: String = "", // Optional explicit YYYY-MM-DD
  val routinePeriodTag: String = "AM & PM",
  val estimatedCostCents: Int = 0,
  val isPrivate: Boolean = false,
  val notes: String = "",
  val referencePhotoUri: String = "",
  val activeIngredients: String = "",
  val conflictWarning: String = "",
  val attachments: List<BodyCareAttachment> = emptyList(),
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
) {
  val effectiveCreatedByUid: String
    get() = createdByUid.ifBlank { ownerUid }

  val effectiveCreatedByMemberId: String
    get() = createdByMemberId.ifBlank { ownerMemberId }

  val effectiveCreatedByName: String
    get() = createdByName.ifBlank { ownerMemberName }
}

data class BodyCareLog(
  val id: String,
  val routineId: String,
  val routineTitle: String,
  val period: BodyCarePeriod = BodyCarePeriod.MORNING,
  val memberId: String = "",
  val memberName: String = "Household",
  val ownerUid: String = "",
  val dateString: String, // YYYY-MM-DD
  val timestampMillis: Long = System.currentTimeMillis(),
  val isPrivate: Boolean = false,
  val beforePhotoUri: String = "",
  val afterPhotoUri: String = "",
  val skinFeel: BodyCareSkinFeel = BodyCareSkinFeel.CALM_HYDRATED,
  val diaryNotes: String = "",
  val completedStepsCount: Int = 0,
  val totalStepsCount: Int = 0,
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
