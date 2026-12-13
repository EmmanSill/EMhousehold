package com.example.familyos.model

enum class ChoreZone(val displayName: String, val shortLabel: String) {
  KITCHEN("Kitchen & Dishes", "Kitchen"),
  DINING("Dining & Table", "Dining"),
  LIVING_ROOM("Living Room", "Living"),
  LAUNDRY("Laundry & Linens", "Laundry"),
  BEDROOMS("Bedrooms & Study", "Bedrooms"),
  BATHROOM("Bathrooms", "Bath"),
  PETS("Pets & Feeding", "Pets"),
  OUTDOOR("Outdoor & Trash", "Outdoor")
}

enum class ChoreRecurrence(val displayName: String, val shortLabel: String) {
  DAILY("Every Day", "Daily"),
  WEEKDAYS("Weekdays (Mon–Fri)", "Weekdays"),
  WEEKLY("Every Week", "Weekly"),
  ONCE("One-Time", "Once"),
  MEAL_LINKED("Meal-Linked Duty", "Meal Duty")
}

enum class ChoreAssignmentMode(
  val displayName: String,
  val shortLabel: String,
  val subtitle: String
) {
  SMART_ROTATION(
    displayName = "Smart Turn Rotation",
    shortLabel = "Rotates",
    subtitle = "Automatically rotates to the next family member in the pool after completion"
  ),
  ASSIGNED_MEMBER(
    displayName = "Assigned Members",
    shortLabel = "Assigned",
    subtitle = "Assign to one or multiple family members — any assignee finishes it and all share credit"
  ),
  OPEN_CLAIM(
    displayName = "Open Claim (Anyone)",
    shortLabel = "Open",
    subtitle = "Any family member can claim and complete this task for bonus points"
  )
}

enum class ChoreStatus(val displayName: String) {
  PENDING("To Do"),
  AWAITING_APPROVAL("Awaiting Parent Review"),
  COMPLETED("Completed")
}

enum class ChoreTimeBlock(
  val displayName: String,
  val shortLabel: String,
  val timeRangeLabel: String,
  val defaultDueTime: String
) {
  MORNING("Morning Block", "Morning", "06:30 – 11:30", "08:30"),
  AFTERNOON("Afternoon Block", "Afternoon", "12:00 – 16:30", "15:30"),
  EVENING("Evening Block", "Evening", "17:00 – 21:30", "19:30"),
  ANYTIME("Flexible / Anytime", "Anytime", "All Day", "18:00")
}

data class ChoreChecklistItem(
  val id: String,
  val title: String,
  val isCompleted: Boolean = false,
  val requiresPhoto: Boolean = false,
  val estimatedMinutes: Int = 5
)

enum class ChoreFileCategory(val displayName: String, val shortLabel: String) {
  INSTRUCTION_MANUAL("Instruction Manual", "Manual"),
  WARRANTY_PDF("Appliance Warranty", "Warranty"),
  SOP_GUIDE("Step-by-Step SOP Guide", "SOP Guide"),
  MAINTENANCE_RECEIPT("Service & Maintenance Receipt", "Receipt")
}

data class ChoreAttachmentFile(
  val id: String,
  val title: String,
  val category: ChoreFileCategory = ChoreFileCategory.SOP_GUIDE,
  val fileUri: String = "",
  val mimeType: String = "application/pdf",
  val applianceModel: String = "",
  val warrantyExpiryDate: String = "",
  val sopNotes: String = ""
)

enum class ChoreSupplyCategory(val displayName: String, val shortLabel: String) {
  SURFACE_CLEANERS("Multi-Surface & Sprays", "Sprays"),
  DISH_KITCHEN("Dishwashing & Kitchen", "Dish & Sink"),
  LAUNDRY_CARE("Laundry & Fabric Care", "Laundry"),
  FLOOR_TOOLS("Floors, Mops & Tools", "Floors & Tools"),
  BATH_SANITIZING("Bath, Tile & Sanitizing", "Bath Care"),
  TRASH_BAGS_PAPER("Trash Bags, Towels & Liners", "Bags & Paper"),
  APPLIANCE_CARE("Appliance Filters & Polish", "Appliance Care")
}

data class ChoreSupplyItem(
  val id: String,
  val name: String,
  val category: ChoreSupplyCategory = ChoreSupplyCategory.SURFACE_CLEANERS,
  val storageLocation: String = "Under Kitchen Sink",
  val stockLevel: StockLevel = StockLevel.FULL,
  val quantity: Double = 1.0,
  val unit: String = "bottles",
  val minQuantity: Double = 1.0,
  val estimatedCostCents: Int = 499,
  val photoUri: String = "",
  val notes: String = "",
  val updatedByMemberName: String = "Family",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
)

data class HouseholdChore(
  val id: String,
  val title: String,
  val description: String = "",
  val zone: ChoreZone = ChoreZone.KITCHEN,
  val recurrence: ChoreRecurrence = ChoreRecurrence.DAILY,
  val assignmentMode: ChoreAssignmentMode = ChoreAssignmentMode.SMART_ROTATION,
  val assignedMemberId: String? = null,
  val assignedMemberName: String = "",
  val assignedMemberIds: List<String> = emptyList(),
  val assignedMemberNames: List<String> = emptyList(),
  val rotationMemberIds: List<String> = emptyList(),
  val rotationIndex: Int = 0,
  val points: Int = 15,
  val dueDateString: String,
  val dueTime: String = "19:30",
  val reminderEnabled: Boolean = true,
  val requiresApproval: Boolean = false,
  val status: ChoreStatus = ChoreStatus.PENDING,
  val linkedMealId: String? = null,
  val linkedMealTitle: String = "",
  val completedByMemberId: String = "",
  val completedByMemberName: String = "",
  val completedAtMillis: Long = 0L,
  val approvalNote: String = "",
  val streakBonusEligible: Boolean = true,
  val timeBlock: ChoreTimeBlock = ChoreTimeBlock.EVENING,
  val estimatedDurationMinutes: Int = 15,
  val checklist: List<ChoreChecklistItem> = emptyList(),
  val attachments: List<ChoreAttachmentFile> = emptyList(),
  val requiredSupplyIds: List<String> = emptyList(),
  val referencePhotoUri: String = "",
  val beforePhotoUri: String = "",
  val afterPhotoUri: String = "",
  val requirePhotoProof: Boolean = false,
  val scheduledDaysOfWeek: List<String> = emptyList(),
  val isDeleted: Boolean = false,
  val deletedAtMillis: Long = 0L,
  val deletedByMemberName: String = "",
  val lastAwardedLogIds: List<String> = emptyList(),
  val lastCompletionDueDate: String = "",
  val lastCompletionAssignedMemberId: String = "",
  val lastCompletionAssignedMemberName: String = "",
  val lastCompletionRotationIndex: Int = 0,
  val lastCompletionChecklistJson: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = "",
  val createdByName: String = ""
) {
  val effectiveAssignedMemberIds: List<String>
    get() = assignedMemberIds.filter { it.isNotBlank() }.ifEmpty {
      listOfNotNull(assignedMemberId?.takeIf { it.isNotBlank() })
    }.distinct()

  val effectiveAssignedMemberNames: List<String>
    get() = assignedMemberNames.filter { it.isNotBlank() }.ifEmpty {
      assignedMemberName.takeIf { it.isNotBlank() }?.let { listOf(it) } ?: emptyList()
    }.distinct()

  val assigneesDisplayLabel: String
    get() = effectiveAssignedMemberNames.joinToString(", ")
}

data class ChoreReward(
  val id: String,
  val title: String,
  val description: String = "",
  val pointCost: Int = 100,
  val iconKey: String = "star",
  val isAvailable: Boolean = true,
  val createdByName: String = "",
  val createdByUid: String = "",
  val createdByMemberId: String = ""
)

enum class ChoreLogEntryType(val displayName: String) {
  CHORE_COMPLETED("Chore Completed"),
  CHORE_APPROVED("Parent Approved"),
  REWARD_REDEEMED("Reward Redeemed"),
  BONUS_POINTS("Bonus Points")
}

data class ChoreActivityLog(
  val id: String,
  val choreId: String = "",
  val rewardId: String = "",
  val memberId: String,
  val memberName: String,
  val entryType: ChoreLogEntryType = ChoreLogEntryType.CHORE_COMPLETED,
  val title: String,
  val pointsDelta: Int,
  val dateString: String,
  val timestampMillis: Long = System.currentTimeMillis(),
  val approvedByName: String = ""
)

data class MemberChoreStats(
  val member: FamilyMember,
  val availablePoints: Int = 0,
  val weeklyPoints: Int = 0,
  val totalEarnedPoints: Int = 0,
  val currentStreakDays: Int = 0,
  val completedCount: Int = 0,
  val pendingAssignedCount: Int = 0,
  val awaitingApprovalCount: Int = 0
)

data class ChoreTemplate(
  val title: String,
  val description: String,
  val zone: ChoreZone,
  val recurrence: ChoreRecurrence,
  val assignmentMode: ChoreAssignmentMode,
  val points: Int,
  val dueTime: String,
  val requiresApproval: Boolean = false,
  val timeBlock: ChoreTimeBlock = ChoreTimeBlock.EVENING,
  val estimatedDurationMinutes: Int = 15,
  val checklist: List<ChoreChecklistItem> = emptyList(),
  val requiredSupplyIds: List<String> = emptyList(),
  val attachments: List<ChoreAttachmentFile> = emptyList(),
  val requirePhotoProof: Boolean = false,
  val scheduledDaysOfWeek: List<String> = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
)

enum class ChoreUndoActionKind {
  SOFT_DELETE,
  COMPLETION
}

data class ChoreUndoToastState(
  val choreId: String,
  val message: String,
  val actionLabel: String = "Undo",
  val kind: ChoreUndoActionKind,
  val timestampMillis: Long = System.currentTimeMillis()
)
