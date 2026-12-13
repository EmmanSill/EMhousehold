package com.example.familyos.model

import java.util.UUID

/**
 * Structured roles a household member can hold.
 * Members can hold multiple roles simultaneously (e.g., Husband + Finance Steward + Weekend Chef).
 * Holding [HUSBAND], [WIFE], or [GUARDIAN] automatically designates the member as taking
 * the parenting role and unlocks the Child Training & Development Preparedness System.
 */
enum class HouseholdRoleTitle(
  val displayName: String,
  val shortLabel: String,
  val isParentingTitle: Boolean = false,
  val defaultSummary: String = ""
) {
  HUSBAND(
    displayName = "Husband",
    shortLabel = "Husband",
    isParentingTitle = true,
    defaultSummary = "Co-leads the home with steady care, protection, partnership, and intentional fatherhood."
  ),
  WIFE(
    displayName = "Wife",
    shortLabel = "Wife",
    isParentingTitle = true,
    defaultSummary = "Co-leads the home with warmth, wisdom, partnership, and intentional motherhood."
  ),
  GUARDIAN(
    displayName = "Guardian",
    shortLabel = "Guardian",
    isParentingTitle = true,
    defaultSummary = "Provides stable care, guidance, protection, and nurturing mentorship for children in the home."
  ),
  PARENT(
    displayName = "Parent",
    shortLabel = "Parent",
    isParentingTitle = true,
    defaultSummary = "Guides daily family rhythms, education, character formation, and emotional safety."
  ),
  HOUSEHOLD_STEWARD(
    displayName = "Household Steward",
    shortLabel = "Steward",
    isParentingTitle = false,
    defaultSummary = "Keeps household systems, schedules, supplies, and family meetings organized."
  ),
  FINANCE_LEAD(
    displayName = "Finance Steward",
    shortLabel = "Finance",
    isParentingTitle = false,
    defaultSummary = "Oversees budgets, bills, savings goals, and wise family financial planning."
  ),
  KITCHEN_CHEF(
    displayName = "Kitchen & Meal Lead",
    shortLabel = "Kitchen",
    isParentingTitle = false,
    defaultSummary = "Plans nourishing meals, grocery lists, and pantry care for the household."
  ),
  HOME_CARE_LEAD(
    displayName = "Home Care & Maintenance",
    shortLabel = "Home Care",
    isParentingTitle = false,
    defaultSummary = "Maintains cleanliness, seasonal upkeep, safety checks, and home repairs."
  ),
  ELDER_ADVISOR(
    displayName = "Elder / Family Advisor",
    shortLabel = "Elder",
    isParentingTitle = false,
    defaultSummary = "Shares wisdom, family heritage, prayerful encouragement, and generational support."
  ),
  TEEN_HELPER(
    displayName = "Teen Contributor",
    shortLabel = "Teen",
    isParentingTitle = false,
    defaultSummary = "Builds independence through reliable chores, study discipline, and sibling leadership."
  ),
  CHILD_LEARNER(
    displayName = "Child Learner",
    shortLabel = "Child",
    isParentingTitle = false,
    defaultSummary = "Practices kindness, listening, tidy habits, curiosity, and joyful learning."
  ),
  GUEST(
    displayName = "Guest / Extended Support",
    shortLabel = "Guest",
    isParentingTitle = false,
    defaultSummary = "Honors house rhythms and shares warmly in family hospitality."
  ),
  CUSTOM(
    displayName = "Custom Role",
    shortLabel = "Custom",
    isParentingTitle = false,
    defaultSummary = "A custom household role tailored to your family's unique season."
  );

  companion object {
    val parentingTitles: List<HouseholdRoleTitle> = listOf(HUSBAND, WIFE, GUARDIAN)
  }
}

enum class ResponsibilityCadence(val displayName: String, val shortLabel: String) {
  DAILY("Daily Rhythm", "Daily"),
  WEEKLY("Weekly Rhythm", "Weekly"),
  MONTHLY("Monthly Review", "Monthly"),
  ONGOING("Ongoing Commitment", "Ongoing"),
  AS_NEEDED("As Needed", "As Needed")
}

data class HouseholdResponsibilityItem(
  val id: String = "resp_${UUID.randomUUID().toString().take(8)}",
  val title: String = "",
  val description: String = "",
  val cadence: ResponsibilityCadence = ResponsibilityCadence.ONGOING,
  val accountabilityNote: String = "",
  val isCoreDuty: Boolean = true
)

data class AssignedHouseholdRole(
  val id: String = "role_${UUID.randomUUID().toString().take(8)}",
  val roleTitle: HouseholdRoleTitle = HouseholdRoleTitle.HOUSEHOLD_STEWARD,
  val customTitle: String = "",
  val summary: String = "",
  val responsibilities: List<HouseholdResponsibilityItem> = emptyList()
) {
  val effectiveTitle: String
    get() = if (roleTitle == HouseholdRoleTitle.CUSTOM && customTitle.isNotBlank()) {
      customTitle.trim()
    } else if (customTitle.isNotBlank() && roleTitle != HouseholdRoleTitle.CUSTOM) {
      customTitle.trim()
    } else {
      roleTitle.displayName
    }

  val isParentingRole: Boolean
    get() = roleTitle.isParentingTitle
}

data class MemberHouseholdRoleCharter(
  val memberId: String = "",
  val memberName: String = "",
  val avatarColorHex: String = "#1E1B4B",
  val householdMission: String = "",
  val roles: List<AssignedHouseholdRole> = emptyList(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
  val updatedByName: String = ""
) {
  val hasParentingTitle: Boolean
    get() = roles.any { it.isParentingRole }

  val parentingTitlesLabel: String
    get() = roles.filter { it.isParentingRole }.joinToString(" • ") { it.effectiveTitle }

  val totalResponsibilitiesCount: Int
    get() = roles.sumOf { it.responsibilities.size }
}

// -----------------------------------------------------------------------------
// Child Training & Development Preparedness System (Husband / Wife / Guardian)
// -----------------------------------------------------------------------------

enum class PreBirthPhase(val displayName: String, val shortLabel: String) {
  EARLY_PLANNING("Early Planning & Health", "Early Plan"),
  MID_PREP_SETUP("Mid-Prep & Nursery Setup", "Nursery"),
  FINAL_PREP_HOSPITAL("Final Prep & Hospital Bag", "Hospital"),
  LEGAL_MEDICAL("Legal, Insurance & Care Team", "Legal & Care"),
  FIRST_30_DAYS("First 30 Days Home", "First 30 Days")
}

data class PreBirthChecklistItem(
  val id: String = "pb_chk_${UUID.randomUUID().toString().take(8)}",
  val phase: PreBirthPhase = PreBirthPhase.EARLY_PLANNING,
  val title: String = "",
  val notes: String = "",
  val assignedToName: String = "",
  val dueTarget: String = "",
  val completed: Boolean = false,
  val completedByName: String = "",
  val completedAtMillis: Long = 0L
)

enum class BabyBudgetCategory(val displayName: String, val shortLabel: String) {
  MEDICAL_BIRTH("Medical & Birth Care", "Medical"),
  NURSERY_SLEEP("Nursery & Safe Sleep", "Nursery"),
  GEAR_TRAVEL("Car Seat, Stroller & Gear", "Gear"),
  CLOTHING_CARE("Clothing, Diapers & Feeding", "Daily Care"),
  LEGAL_INSURANCE("Legal, Will & Insurance", "Legal"),
  POSTPARTUM_BUFFER("Postpartum & Emergency Fund", "Buffer")
}

data class PreBirthBudgetItem(
  val id: String = "pb_bud_${UUID.randomUUID().toString().take(8)}",
  val category: BabyBudgetCategory = BabyBudgetCategory.NURSERY_SLEEP,
  val title: String = "",
  val estimatedCents: Long = 0L,
  val savedCents: Long = 0L,
  val spentCents: Long = 0L,
  val purchased: Boolean = false,
  val priorityLabel: String = "Essential",
  val notes: String = ""
) {
  val remainingToSaveCents: Long
    get() = (estimatedCents - savedCents).coerceAtLeast(0L)

  val fundedFraction: Float
    get() = if (estimatedCents <= 0L) 1f else (savedCents.toFloat() / estimatedCents.toFloat()).coerceIn(0f, 1f)
}

data class FamilyCoreValue(
  val id: String = "val_${UUID.randomUUID().toString().take(8)}",
  val title: String = "",
  val tagline: String = "",
  val whyItMatters: String = "",
  val howParentsModel: String = "",
  val teachingPrompts: String = "",
  val characterFruit: String = "",
  val iconKey: String = "heart"
)

enum class DisciplineStage(val displayName: String, val shortLabel: String) {
  ALL_AGES("All Ages Foundation", "All Ages"),
  TODDLER("Toddler (1–3 yrs)", "Toddler"),
  EARLY_CHILDHOOD("Early Childhood (3–6 yrs)", "3–6 yrs"),
  SCHOOL_AGE("School Age (6–12 yrs)", "6–12 yrs"),
  TEEN("Pre-Teen & Teen (13–18 yrs)", "Teen")
}

data class DisciplinePlaybookEntry(
  val id: String = "disc_${UUID.randomUUID().toString().take(8)}",
  val stage: DisciplineStage = DisciplineStage.ALL_AGES,
  val boundaryTitle: String = "",
  val calmScript: String = "",
  val logicalConsequence: String = "",
  val repairAndRestoreStep: String = "",
  val parentAligned: Boolean = true,
  val alignedByNames: List<String> = emptyList(),
  val notes: String = ""
)

enum class ChildDevelopmentStage(val displayName: String, val shortLabel: String, val ageRange: String) {
  INFANT_0_1("Infant Foundations", "Infant", "0–1 yr"),
  TODDLER_1_3("Toddler Rhythms", "Toddler", "1–3 yrs"),
  EARLY_CHILDHOOD_3_6("Early Childhood", "3–6 yrs", "3–6 yrs"),
  MIDDLE_CHILDHOOD_6_12("Middle Childhood", "6–12 yrs", "6–12 yrs"),
  TEEN_LAUNCH_13_18("Teen & Launch", "Teen", "13–18 yrs")
}

enum class DevelopmentFocusArea(val displayName: String, val shortLabel: String) {
  CHARACTER("Character & Values", "Character"),
  LIFE_SKILLS("Practical Life Skills", "Life Skills"),
  EMOTIONAL_HEALTH("Emotional Regulation", "Emotional"),
  LEARNING("Learning & Curiosity", "Learning"),
  HOUSEHOLD_CONTRIBUTION("Household Contribution", "Home Help")
}

data class ChildTrainingMilestone(
  val id: String = "mile_${UUID.randomUUID().toString().take(8)}",
  val stage: ChildDevelopmentStage = ChildDevelopmentStage.INFANT_0_1,
  val focusArea: DevelopmentFocusArea = DevelopmentFocusArea.CHARACTER,
  val title: String = "",
  val coachingTip: String = "",
  val mastered: Boolean = false,
  val notes: String = ""
)

enum class RolesParentingPrintSheetType(
  val title: String,
  val subtitle: String,
  val badge: String
) {
  HOUSEHOLD_ROLE_CHARTER(
    title = "Household Roles & Responsibilities Charter",
    subtitle = "Clear roles, mission statements, and stated duties for the home",
    badge = "ROLES"
  ),
  PRE_BIRTH_CHECKLIST_BUDGET(
    title = "Pre-Birth Readiness Checklist & Baby Budget",
    subtitle = "Arrival preparation phases, medical/nursery checklist, and funding tracker",
    badge = "PRE-BIRTH"
  ),
  FAMILY_VALUES_POSTER(
    title = "Core Family Values Wall Poster",
    subtitle = "Virtues we impart, parent modeling commitments, and daily habits",
    badge = "VALUES"
  ),
  CALM_DISCIPLINE_GUIDE(
    title = "Calm Discipline & Parent Alignment Card",
    subtitle = "Agreed boundaries, calm coaching scripts, consequences, and repair steps",
    badge = "DISCIPLINE"
  ),
  TRAINING_MILESTONES_ROADMAP(
    title = "Infant-to-Teen Training Milestones Roadmap",
    subtitle = "Age-by-age character, emotional, and practical life skills guide",
    badge = "MILESTONES"
  )
}

data class RolesAndParentingSnapshot(
  val charters: List<MemberHouseholdRoleCharter> = emptyList(),
  val parentingJourneyTitle: String = "Child Arrival & Training Preparedness Plan",
  val expectedDueDateLabel: String = "",
  val preBirthChecklist: List<PreBirthChecklistItem> = emptyList(),
  val linkedChecklistId: String = "",
  val lastChecklistSyncMillis: Long = 0L,
  val preBirthBudget: List<PreBirthBudgetItem> = emptyList(),
  val linkedFinanceMilestoneId: String = "",
  val lastFinanceSyncMillis: Long = 0L,
  val coreValues: List<FamilyCoreValue> = emptyList(),
  val disciplinePlaybook: List<DisciplinePlaybookEntry> = emptyList(),
  val trainingMilestones: List<ChildTrainingMilestone> = emptyList(),
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class RolesAndParentingSummary(
  val membersWithRolesCount: Int = 0,
  val totalMembersCount: Int = 0,
  val totalResponsibilitiesCount: Int = 0,
  val parentingMembersCount: Int = 0,
  val preBirthCompletedCount: Int = 0,
  val preBirthTotalCount: Int = 0,
  val budgetEstimatedCents: Long = 0L,
  val budgetSavedCents: Long = 0L,
  val budgetSpentCents: Long = 0L,
  val valuesCount: Int = 0,
  val alignedDisciplineCount: Int = 0,
  val totalDisciplineCount: Int = 0,
  val masteredMilestonesCount: Int = 0,
  val totalMilestonesCount: Int = 0
) {
  val preBirthReadinessPercent: Int
    get() = if (preBirthTotalCount <= 0) 0 else ((preBirthCompletedCount * 100f) / preBirthTotalCount).toInt().coerceIn(0, 100)

  val budgetFundedPercent: Int
    get() = if (budgetEstimatedCents <= 0L) 0 else ((budgetSavedCents * 100f) / budgetEstimatedCents).toInt().coerceIn(0, 100)
}
