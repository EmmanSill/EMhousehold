package com.example.familyos.domain

import com.example.familyos.model.*
import java.util.Calendar

/**
 * Deterministic engine for FamilyOS Compass:
 * - 14-day progressive household onboarding roadmap (auto-detects live usage + manual check-off)
 * - Role-based starter paths for Parents/Admins, Teens, and Kids
 * - 16-capability Visual Feature Explorer with live Untapped / Active / Mastered telemetry
 * - Contextual quick-start tips for spaces
 * - Single Smart Next-Best-Action selector + Weekly Unused-Feature Spotlight
 * - 16 Household Mastery Badges, Mastery Ranks & Quiet Hours awareness
 */
object FamilyCompassEngine {

  fun createStarterSnapshot(members: List<FamilyMember> = emptyList()): FamilyCompassSnapshot {
    val starterMembers = members.map { m ->
      CompassMemberProgress(
        memberId = m.id,
        memberName = m.name,
        preferredRoleTrack = CompassRoleTrack.inferFromRole(m.role)
      )
    }
    return FamilyCompassSnapshot(
      focusMode = FocusModeConfig(preset = FocusModePreset.FULL_FAMILYOS),
      nudgeConfig = GentleNudgeConfig(),
      memberProgress = starterMembers
    )
  }

  // ---- 1. PROGRESSIVE 14-DAY GUIDED ROADMAP ----
  fun roadmapSteps(): List<CompassRoadmapStep> = listOf(
    CompassRoadmapStep(
      dayNumber = 1,
      id = "day_1_meal",
      title = "Plan Tonight's Meal",
      subtitle = "Remove the 5 PM 'what's for dinner?' stress in 60 seconds.",
      actionPrompt = "Open Meal Planner and assign one meal for today or tomorrow.",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.KITCHEN_MEALS,
      pointsReward = 25
    ),
    CompassRoadmapStep(
      dayNumber = 2,
      id = "day_2_chores",
      title = "Create One Shared Chore",
      subtitle = "Turn invisible housework into fair, visible wins with points.",
      actionPrompt = "Add one recurring household chore or check off an existing one.",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.CHORES,
      pointsReward = 25
    ),
    CompassRoadmapStep(
      dayNumber = 3,
      id = "day_3_calendar",
      title = "Anchor One Family Event",
      subtitle = "Put everyone's schedule in one shared sanctuary calendar.",
      actionPrompt = "Add an upcoming appointment, family night, or reminder.",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.CALENDAR_NOTES,
      pointsReward = 25
    ),
    CompassRoadmapStep(
      dayNumber = 4,
      id = "day_4_routines",
      title = "Launch a Morning or Evening Routine",
      subtitle = "Calm transitions beat nagging every single day.",
      actionPrompt = "Open Daily Routines and review or start a 3-step family flow.",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.ROUTINES,
      pointsReward = 25
    ),
    CompassRoadmapStep(
      dayNumber = 5,
      id = "day_5_groceries",
      title = "Start Your Shared Grocery List",
      subtitle = "Never forget milk or double-buy pantry staples again.",
      actionPrompt = "Add 2 needed items to your household shopping list.",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.KITCHEN_SHOPPING,
      pointsReward = 25
    ),
    CompassRoadmapStep(
      dayNumber = 6,
      id = "day_6_checklists",
      title = "Build a Reusable Checklist",
      subtitle = "School bag, weekend trip, or bedtime—reusable templates save brainpower.",
      actionPrompt = "Open Checklists and customize one reusable household template.",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.CHECKLISTS,
      pointsReward = 25
    ),
    CompassRoadmapStep(
      dayNumber = 7,
      id = "day_7_finance",
      title = "Snapshot Your Household Cash Flow",
      subtitle = "Clarity lowers financial stress for the entire family.",
      actionPrompt = "Open Finance & Home Bank and review your accounts or budget overview.",
      estimatedMinutes = 3,
      targetDestination = GuideTargetDestination.FINANCE_HUB,
      pointsReward = 30
    ),
    CompassRoadmapStep(
      dayNumber = 8,
      id = "day_8_relationships",
      title = "Add a Loved One to Care Circle",
      subtitle = "Remember birthdays, love languages, and warm check-ins effortlessly.",
      actionPrompt = "Add one extended family member or close friend in Relationships.",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.RELATIONSHIPS,
      pointsReward = 25
    ),
    CompassRoadmapStep(
      dayNumber = 9,
      id = "day_9_wealth",
      title = "Try One Wealth & Eco Lesson",
      subtitle = "Teach compounding, wise spending, and low-waste habits together.",
      actionPrompt = "Open Wealth & Sustainability Academy and complete one quick lesson or simulator.",
      estimatedMinutes = 3,
      targetDestination = GuideTargetDestination.WEALTH_ACADEMY,
      pointsReward = 35
    ),
    CompassRoadmapStep(
      dayNumber = 10,
      id = "day_10_communication",
      title = "Practice a 2-Minute Speaking Drill",
      subtitle = "Sharpen calm authority, empathy, and ethical influence at home.",
      actionPrompt = "Open Communication & Leadership Studio and complete today's warm-up.",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.COMMUNICATION_MASTERY,
      pointsReward = 35
    ),
    CompassRoadmapStep(
      dayNumber = 11,
      id = "day_11_library",
      title = "Log a Book or Learning Goal",
      subtitle = "Grow curiosity and shared reading streaks across ages.",
      actionPrompt = "Add a current book or growth goal in Library & Growth.",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.LIBRARY_GROWTH,
      pointsReward = 25
    ),
    CompassRoadmapStep(
      dayNumber = 12,
      id = "day_12_safety",
      title = "Review Emergency Readiness",
      subtitle = "Peace of mind comes from knowing contacts and go-bag essentials are ready.",
      actionPrompt = "Open Safety & Readiness and check off 2 preparedness items.",
      estimatedMinutes = 3,
      targetDestination = GuideTargetDestination.EMERGENCY_READINESS,
      pointsReward = 35
    ),
    CompassRoadmapStep(
      dayNumber = 13,
      id = "day_13_home_care",
      title = "Schedule One Home Upkeep Task",
      subtitle = "Small seasonal checkups prevent expensive home surprises.",
      actionPrompt = "Add or review one seasonal task in Home Maintenance.",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.HOME_MAINTENANCE,
      pointsReward = 25
    ),
    CompassRoadmapStep(
      dayNumber = 14,
      id = "day_14_goals_print",
      title = "Set a Family Goal & Print a Sheet",
      subtitle = "Celebrate two weeks of calm rhythm with a shared household vision.",
      actionPrompt = "Add one shared family goal or preview a wall sheet in Print Center.",
      estimatedMinutes = 3,
      targetDestination = GuideTargetDestination.GOALS_PROJECTS,
      pointsReward = 50
    )
  )

  fun isRoadmapDayAutoCompleted(dayNumber: Int, t: LiveHouseholdAdoptionTelemetry): Boolean = when (dayNumber) {
    1 -> t.plannedMealsCount > 0 || t.recipesCount > 0
    2 -> t.choresCount > 0
    3 -> t.calendarEventsCount > 0
    4 -> t.routinesCount > 0
    5 -> t.groceryItemsCount > 0 || t.pantryItemsCount > 0
    6 -> t.checklistsCount > 0
    7 -> t.financeAccountsCount > 0 || t.financeTransactionsCount > 0
    8 -> t.relationshipsCount > 0
    9 -> t.wealthLessonsDone > 0
    10 -> t.commPracticeCount > 0
    11 -> t.libraryBooksCount > 0 || t.growthGoalsCount > 0
    12 -> t.emergencyReadinessPercent >= 25
    13 -> t.maintenanceTasksCount > 0
    14 -> t.householdGoalsCount > 0
    else -> false
  }

  // ---- 2. ROLE-BASED STARTER PATHS ----
  fun roleStarterSteps(track: CompassRoleTrack): List<RoleStarterStep> = when (track) {
    CompassRoleTrack.PARENTS_ADMINS -> listOf(
      RoleStarterStep("parent_1", track, 1, "Plan 3 Easy Dinners", "Anchor the week so evenings stay calm.", 3, GuideTargetDestination.KITCHEN_MEALS, 25),
      RoleStarterStep("parent_2", track, 2, "Set Fair Chore Rotation", "Balance responsibilities with clear points.", 2, GuideTargetDestination.CHORES, 25),
      RoleStarterStep("parent_3", track, 3, "Connect Cash Flow & Bills", "See monthly runway and sinking funds clearly.", 3, GuideTargetDestination.FINANCE_HUB, 30),
      RoleStarterStep("parent_4", track, 4, "Prepare One Tough Talk or Boundary", "Use calm authority and ethical empathy scripts.", 3, GuideTargetDestination.COMMUNICATION_MASTERY, 30),
      RoleStarterStep("parent_5", track, 5, "Audit Family Safety Go-Bag", "Confirm ICE contacts, rally point & essentials.", 3, GuideTargetDestination.EMERGENCY_READINESS, 35),
      RoleStarterStep("parent_6", track, 6, "Print a Fridge Weekly Sheet", "Give everyone an offline visual anchor on the wall.", 2, GuideTargetDestination.PRINT_CENTER, 25)
    )
    CompassRoleTrack.TEENS -> listOf(
      RoleStarterStep("teen_1", track, 1, "Design Your Morning Routine", "Start school days calm without rush.", 2, GuideTargetDestination.ROUTINES, 20),
      RoleStarterStep("teen_2", track, 2, "Explore Compounding & Smart Money", "Run the wealth simulator to see your future savings grow.", 3, GuideTargetDestination.WEALTH_ACADEMY, 30),
      RoleStarterStep("teen_3", track, 3, "Practice Confident Speaking & Boundaries", "Try a 2-minute articulation drill or roleplay.", 3, GuideTargetDestination.COMMUNICATION_MASTERY, 30),
      RoleStarterStep("teen_4", track, 4, "Log a Book or Study Goal", "Build focus sessions and personal growth momentum.", 2, GuideTargetDestination.LIBRARY_GROWTH, 25),
      RoleStarterStep("teen_5", track, 5, "Plan Your Outfits & Capsule", "Save morning energy by organizing favorite looks.", 2, GuideTargetDestination.WARDROBE, 20),
      RoleStarterStep("teen_6", track, 6, "Track Your Skincare & Self-Care Ritual", "Keep AM/PM body care consistent and simple.", 2, GuideTargetDestination.BODY_CARE, 20)
    )
    CompassRoleTrack.KIDS -> listOf(
      RoleStarterStep("kid_1", track, 1, "Check Off Your First Chore Star", "Help the family and earn points toward rewards!", 2, GuideTargetDestination.CHORES, 20),
      RoleStarterStep("kid_2", track, 2, "Complete Your Bedtime Checklist", "Check every box for a calm, proud evening.", 2, GuideTargetDestination.CHECKLISTS, 20),
      RoleStarterStep("kid_3", track, 3, "Try a Kid Money Jar Challenge", "Learn Earn, Save, Invest, and Give jars!", 2, GuideTargetDestination.WEALTH_ACADEMY, 25),
      RoleStarterStep("kid_4", track, 4, "Play a Family Table-Talk Game", "Practice listening and telling awesome stories at dinner.", 2, GuideTargetDestination.COMMUNICATION_MASTERY, 25),
      RoleStarterStep("kid_5", track, 5, "Add Your Favorite Book", "Grow your personal reading shelf in the Library.", 2, GuideTargetDestination.LIBRARY_GROWTH, 20),
      RoleStarterStep("kid_6", track, 6, "Pick a Fun Recipe to Cook Together", "Help choose one family meal for the week!", 2, GuideTargetDestination.KITCHEN_COOKBOOK, 20)
    )
  }

  // ---- 3. VISUAL FEATURE EXPLORER CATALOG (16 CAPABILITIES) ----
  fun featureCatalog(): List<FeatureCapabilityCard> = listOf(
    FeatureCapabilityCard(
      id = "cap_meals",
      title = "Meal Planner & Cookbook",
      category = "Core Home",
      summary = "Plan weekly meals, save family recipes, and auto-link groceries.",
      whyItHelps = "Cuts decision fatigue and food waste every week.",
      quickTryAction = "Plan 1 meal",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.KITCHEN_MEALS,
      governanceSpace = GovernanceSpace.KITCHEN
    ),
    FeatureCapabilityCard(
      id = "cap_pantry",
      title = "Pantry & Shopping List",
      category = "Core Home",
      summary = "Track pantry staples, expiration alerts, and shared grocery runs.",
      whyItHelps = "Stops double-buying and saves money on every trip.",
      quickTryAction = "Add 2 grocery items",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.KITCHEN_SHOPPING,
      governanceSpace = GovernanceSpace.KITCHEN
    ),
    FeatureCapabilityCard(
      id = "cap_chores",
      title = "Chores, Points & Rewards",
      category = "Core Home",
      summary = "Smart chore rotations, approvals, points ledger, and reward catalog.",
      whyItHelps = "Turns teamwork into positive momentum instead of nagging.",
      quickTryAction = "Log or add a chore",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.CHORES,
      governanceSpace = GovernanceSpace.CHORES
    ),
    FeatureCapabilityCard(
      id = "cap_routines",
      title = "Daily Routines Orchestrator",
      category = "Core Home",
      summary = "Guided morning, after-school, and bedtime step-by-step flows.",
      whyItHelps = "Keeps household transitions smooth and predictable.",
      quickTryAction = "Run a routine",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.ROUTINES,
      governanceSpace = GovernanceSpace.CHECKLISTS_ROUTINES
    ),
    FeatureCapabilityCard(
      id = "cap_checklists",
      title = "Reusable Checklists",
      category = "Core Home",
      summary = "Packing lists, school bags, travel prep, and printable wall posters.",
      whyItHelps = "Never mentally rebuild the same list twice.",
      quickTryAction = "Open a checklist",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.CHECKLISTS,
      governanceSpace = GovernanceSpace.CHECKLISTS_ROUTINES
    ),
    FeatureCapabilityCard(
      id = "cap_calendar",
      title = "Family Calendar & Notes",
      category = "Planning & Care",
      summary = "Shared events, reminders, and pinned household bulletin notes.",
      whyItHelps = "Everyone sees the week ahead in one place.",
      quickTryAction = "Add an event",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.CALENDAR_NOTES,
      governanceSpace = GovernanceSpace.CALENDAR_NOTES
    ),
    FeatureCapabilityCard(
      id = "cap_finance",
      title = "Finance & Home Bank",
      category = "Wealth & Safety",
      summary = "Cash flow, bills, net worth, budgets, and kids' Home Bank jars.",
      whyItHelps = "Brings calm visibility to every dollar and allowance.",
      quickTryAction = "View Finance Hub",
      estimatedMinutes = 3,
      targetDestination = GuideTargetDestination.FINANCE_HUB,
      governanceSpace = GovernanceSpace.FINANCE
    ),
    FeatureCapabilityCard(
      id = "cap_wealth",
      title = "Wealth & Sustainability Academy",
      category = "Wealth & Safety",
      summary = "Money lessons, compounding simulators, eco-savings & kid jar challenges.",
      whyItHelps = "Builds multi-generational financial wisdom and green habits.",
      quickTryAction = "Run simulator or lesson",
      estimatedMinutes = 3,
      targetDestination = GuideTargetDestination.WEALTH_ACADEMY,
      governanceSpace = GovernanceSpace.FINANCE
    ),
    FeatureCapabilityCard(
      id = "cap_safety",
      title = "Emergency & Safety Readiness",
      category = "Wealth & Safety",
      summary = "ICE contacts, go-bag checklist, evacuation rally points & drills.",
      whyItHelps = "Gives your household calm confidence in any unexpected moment.",
      quickTryAction = "Check readiness score",
      estimatedMinutes = 3,
      targetDestination = GuideTargetDestination.EMERGENCY_READINESS,
      governanceSpace = null
    ),
    FeatureCapabilityCard(
      id = "cap_relationships",
      title = "Relationships & Care Circle",
      category = "Planning & Care",
      summary = "Family tree, birthdays, love languages, check-ins & gift budgets.",
      whyItHelps = "Helps you stay deeply thoughtful with the people who matter most.",
      quickTryAction = "Add a loved one",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.RELATIONSHIPS,
      governanceSpace = GovernanceSpace.RELATIONSHIPS
    ),
    FeatureCapabilityCard(
      id = "cap_communication",
      title = "Communication & Leadership Studio",
      category = "Growth & Mastery",
      summary = "Articulation drills, AI roleplay coach, ethical psychology cards & tough talks.",
      whyItHelps = "Strengthens eloquence, empathy, boundaries, and quiet authority.",
      quickTryAction = "Try 2-min drill",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.COMMUNICATION_MASTERY,
      governanceSpace = GovernanceSpace.RELATIONSHIPS
    ),
    FeatureCapabilityCard(
      id = "cap_library",
      title = "Library, Study & Growth",
      category = "Growth & Mastery",
      summary = "Home book catalog, reading tracker, focus timer & personal growth goals.",
      whyItHelps = "Cultivates lifelong learning for kids, teens, and adults.",
      quickTryAction = "Log a book or goal",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.LIBRARY_GROWTH,
      governanceSpace = GovernanceSpace.LIBRARY_GROWTH
    ),
    FeatureCapabilityCard(
      id = "cap_goals",
      title = "Goals & Household Projects",
      category = "Growth & Mastery",
      summary = "Shared vision goals, milestone boards, and home project budgets.",
      whyItHelps = "Turns big family dreams into bite-sized milestones.",
      quickTryAction = "Create a family goal",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.GOALS_PROJECTS,
      governanceSpace = GovernanceSpace.GOALS_PROJECTS
    ),
    FeatureCapabilityCard(
      id = "cap_wardrobe",
      title = "Wardrobe & Outfits",
      category = "Lifestyle & Care",
      summary = "Closet organizer, wear tracker, wash queue & trip packing capsules.",
      whyItHelps = "Makes getting dressed and packing effortless.",
      quickTryAction = "Add a wardrobe item",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.WARDROBE,
      governanceSpace = GovernanceSpace.WARDROBE
    ),
    FeatureCapabilityCard(
      id = "cap_bodycare",
      title = "Body Care & Shelf",
      category = "Lifestyle & Care",
      summary = "AM/PM skincare & wellness rituals, shelf expiry dates & refill alerts.",
      whyItHelps = "Protects daily self-care without wasting expired products.",
      quickTryAction = "Open Body Care",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.BODY_CARE,
      governanceSpace = GovernanceSpace.BODY_CARE
    ),
    FeatureCapabilityCard(
      id = "cap_maintenance",
      title = "Home Maintenance",
      category = "Lifestyle & Care",
      summary = "Seasonal home system care, filter reminders & contractor service logs.",
      whyItHelps = "Protects your home's value and prevents costly repairs.",
      quickTryAction = "Schedule upkeep",
      estimatedMinutes = 2,
      targetDestination = GuideTargetDestination.HOME_MAINTENANCE,
      governanceSpace = GovernanceSpace.HOME_MAINTENANCE
    )
  )

  fun evaluateFeatureStatus(capId: String, t: LiveHouseholdAdoptionTelemetry): FeatureAdoptionStatus = when (capId) {
    "cap_meals" -> when {
      t.plannedMealsCount >= 3 || t.recipesCount >= 4 -> FeatureAdoptionStatus.MASTERED
      t.plannedMealsCount > 0 || t.recipesCount > 0 -> FeatureAdoptionStatus.ACTIVE
      else -> FeatureAdoptionStatus.UNTAPPED
    }
    "cap_pantry" -> when {
      t.pantryItemsCount >= 5 || t.groceryItemsCount >= 5 -> FeatureAdoptionStatus.MASTERED
      t.pantryItemsCount > 0 || t.groceryItemsCount > 0 -> FeatureAdoptionStatus.ACTIVE
      else -> FeatureAdoptionStatus.UNTAPPED
    }
    "cap_chores" -> when {
      t.completedChoresCount >= 3 || t.choresCount >= 4 -> FeatureAdoptionStatus.MASTERED
      t.choresCount > 0 -> FeatureAdoptionStatus.ACTIVE
      else -> FeatureAdoptionStatus.UNTAPPED
    }
    "cap_routines" -> when {
      t.routinesCount >= 3 -> FeatureAdoptionStatus.MASTERED
      t.routinesCount > 0 -> FeatureAdoptionStatus.ACTIVE
      else -> FeatureAdoptionStatus.UNTAPPED
    }
    "cap_checklists" -> when {
      t.checklistsCount >= 3 -> FeatureAdoptionStatus.MASTERED
      t.checklistsCount > 0 -> FeatureAdoptionStatus.ACTIVE
      else -> FeatureAdoptionStatus.UNTAPPED
    }
    "cap_calendar" -> when {
      t.calendarEventsCount >= 3 -> FeatureAdoptionStatus.MASTERED
      t.calendarEventsCount > 0 -> FeatureAdoptionStatus.ACTIVE
      else -> FeatureAdoptionStatus.UNTAPPED
    }
    "cap_finance" -> when {
      t.financeAccountsCount >= 2 && t.financeTransactionsCount >= 3 -> FeatureAdoptionStatus.MASTERED
      t.financeAccountsCount > 0 || t.financeTransactionsCount > 0 -> FeatureAdoptionStatus.ACTIVE
      else -> FeatureAdoptionStatus.UNTAPPED
    }
    "cap_wealth" -> when {
      t.wealthLessonsDone >= 3 -> FeatureAdoptionStatus.MASTERED
      t.wealthLessonsDone > 0 -> FeatureAdoptionStatus.ACTIVE
      else -> FeatureAdoptionStatus.UNTAPPED
    }
    "cap_safety" -> when {
      t.emergencyReadinessPercent >= 70 -> FeatureAdoptionStatus.MASTERED
      t.emergencyReadinessPercent >= 15 -> FeatureAdoptionStatus.ACTIVE
      else -> FeatureAdoptionStatus.UNTAPPED
    }
    "cap_relationships" -> when {
      t.relationshipsCount >= 4 -> FeatureAdoptionStatus.MASTERED
      t.relationshipsCount > 0 -> FeatureAdoptionStatus.ACTIVE
      else -> FeatureAdoptionStatus.UNTAPPED
    }
    "cap_communication" -> when {
      t.commPracticeCount >= 3 -> FeatureAdoptionStatus.MASTERED
      t.commPracticeCount > 0 -> FeatureAdoptionStatus.ACTIVE
      else -> FeatureAdoptionStatus.UNTAPPED
    }
    "cap_library" -> when {
      t.libraryBooksCount >= 3 || t.growthGoalsCount >= 2 -> FeatureAdoptionStatus.MASTERED
      t.libraryBooksCount > 0 || t.growthGoalsCount > 0 -> FeatureAdoptionStatus.ACTIVE
      else -> FeatureAdoptionStatus.UNTAPPED
    }
    "cap_goals" -> when {
      t.householdGoalsCount >= 2 -> FeatureAdoptionStatus.MASTERED
      t.householdGoalsCount > 0 -> FeatureAdoptionStatus.ACTIVE
      else -> FeatureAdoptionStatus.UNTAPPED
    }
    "cap_wardrobe" -> when {
      t.wardrobeItemsCount >= 5 -> FeatureAdoptionStatus.MASTERED
      t.wardrobeItemsCount > 0 -> FeatureAdoptionStatus.ACTIVE
      else -> FeatureAdoptionStatus.UNTAPPED
    }
    "cap_bodycare" -> when {
      t.bodyCareRoutinesCount >= 2 -> FeatureAdoptionStatus.MASTERED
      t.bodyCareRoutinesCount > 0 -> FeatureAdoptionStatus.ACTIVE
      else -> FeatureAdoptionStatus.UNTAPPED
    }
    "cap_maintenance" -> when {
      t.maintenanceTasksCount >= 3 -> FeatureAdoptionStatus.MASTERED
      t.maintenanceTasksCount > 0 -> FeatureAdoptionStatus.ACTIVE
      else -> FeatureAdoptionStatus.UNTAPPED
    }
    else -> FeatureAdoptionStatus.UNTAPPED
  }

  // ---- 4. CONTEXTUAL IN-SPACE QUICK-START TIPS ----
  fun quickStartTipForKey(tipKey: String): SpaceQuickStartTip? = when (tipKey) {
    "tip_kitchen" -> SpaceQuickStartTip(
      tipKey = "tip_kitchen",
      spaceTitle = "Kitchen & Meals",
      headline = "Start with just 1 dinner",
      valueSummary = "Assign one meal on the planner and FamilyOS can auto-generate your grocery list and prep chores.",
      tryActionLabel = "Got It"
    )
    "tip_chores" -> SpaceQuickStartTip(
      tipKey = "tip_chores",
      spaceTitle = "Chores & Rewards",
      headline = "Fair teamwork without nagging",
      valueSummary = "Add 1–2 recurring chores with points so kids and adults see wins instead of reminders.",
      tryActionLabel = "Got It"
    )
    "tip_finance" -> SpaceQuickStartTip(
      tipKey = "tip_finance",
      spaceTitle = "Finance & Wealth",
      headline = "Build calm money clarity",
      valueSummary = "Track cash flow, set Home Bank jars for kids, and open the Wealth & Sustainability Academy for family money talks.",
      tryActionLabel = "Got It"
    )
    "tip_relationships" -> SpaceQuickStartTip(
      tipKey = "tip_relationships",
      spaceTitle = "Relationships & Mastery",
      headline = "Nurture people & communication",
      valueSummary = "Save loved ones' milestones and use the Communication & Leadership Studio for tough-talk scripts and daily speaking drills.",
      tryActionLabel = "Got It"
    )
    "tip_library" -> SpaceQuickStartTip(
      tipKey = "tip_library",
      spaceTitle = "Library & Growth",
      headline = "Spark daily curiosity",
      valueSummary = "Catalog a favorite book, start a focus timer, or jump into Wealth & Communication Academies right from here.",
      tryActionLabel = "Got It"
    )
    "tip_checklists" -> SpaceQuickStartTip(
      tipKey = "tip_checklists",
      spaceTitle = "Checklists & Routines",
      headline = "Automate busy transitions",
      valueSummary = "Build one reusable checklist (school bag, travel, or bedtime) so nobody starts from scratch.",
      tryActionLabel = "Got It"
    )
    else -> null
  }

  // ---- 5. SINGLE SMART NEXT-BEST-ACTION FOR HOME ----
  fun computeSmartNextBestAction(
    telemetry: LiveHouseholdAdoptionTelemetry,
    progress: CompassMemberProgress?,
    visibleSpaces: Set<GovernanceSpace>
  ): SmartNextBestAction {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val completedDays = progress?.completedRoadmapDays.orEmpty().toSet()

    // First look for the earliest uncompleted roadmap step whose space is visible (or core)
    val nextRoadmapStep = roadmapSteps().firstOrNull { step ->
      val isDone = step.dayNumber in completedDays || isRoadmapDayAutoCompleted(step.dayNumber, telemetry)
      val spaceOk = step.targetDestination.governanceSpace == null || step.targetDestination.governanceSpace in visibleSpaces
      !isDone && spaceOk
    }

    if (nextRoadmapStep != null) {
      val timePrefix = when {
        hour < 12 -> "Morning 2-Min Win"
        hour < 17 -> "Afternoon Quick Step"
        else -> "Evening Calm Step"
      }
      return SmartNextBestAction(
        id = nextRoadmapStep.id,
        badgeLabel = "Day ${nextRoadmapStep.dayNumber} · $timePrefix",
        title = nextRoadmapStep.title,
        reason = nextRoadmapStep.subtitle,
        estimatedMinutes = nextRoadmapStep.estimatedMinutes,
        targetDestination = nextRoadmapStep.targetDestination,
        actionButtonLabel = nextRoadmapStep.targetDestination.shortActionLabel
      )
    }

    // If roadmap steps in visible spaces are done, recommend the best untapped capability or daily mastery practice
    val untapped = featureCatalog().firstOrNull { cap ->
      evaluateFeatureStatus(cap.id, telemetry) == FeatureAdoptionStatus.UNTAPPED
    }
    if (untapped != null) {
      return SmartNextBestAction(
        id = "nba_${untapped.id}",
        badgeLabel = "Fresh Discovery · ${untapped.estimatedMinutes} min",
        title = "Try ${untapped.title}",
        reason = untapped.whyItHelps,
        estimatedMinutes = untapped.estimatedMinutes,
        targetDestination = untapped.targetDestination,
        actionButtonLabel = untapped.quickTryAction
      )
    }

    // All spaces active — rotate inspiring daily mastery micro-habits by time of day
    return when {
      hour < 12 -> SmartNextBestAction(
        id = "nba_morning_routine",
        badgeLabel = "Daily Rhythm · 2 min",
        title = "Run Today's Morning Flow",
        reason = "Keep your household streak thriving with a calm morning check-in.",
        estimatedMinutes = 2,
        targetDestination = GuideTargetDestination.ROUTINES,
        actionButtonLabel = "Open Routines"
      )
      hour < 17 -> SmartNextBestAction(
        id = "nba_comm_drill",
        badgeLabel = "Family Mastery · 2 min",
        title = "2-Minute Articulation & Empathy Drill",
        reason = "Sharpen calm authority and warm family communication together.",
        estimatedMinutes = 2,
        targetDestination = GuideTargetDestination.COMMUNICATION_MASTERY,
        actionButtonLabel = "Start Drill"
      )
      else -> SmartNextBestAction(
        id = "nba_wealth_evening",
        badgeLabel = "Evening Wisdom · 2 min",
        title = "Quick Wealth & Eco Check-In",
        reason = "Review one sustainability saving or money milestone before quiet hours.",
        estimatedMinutes = 2,
        targetDestination = GuideTargetDestination.WEALTH_ACADEMY,
        actionButtonLabel = "Open Wealth"
      )
    }
  }

  // ---- 6. WEEKLY UNUSED-FEATURE SPOTLIGHT ----
  fun computeWeeklySpotlight(telemetry: LiveHouseholdAdoptionTelemetry): WeeklyFeatureSpotlight {
    val weekOfYear = Calendar.getInstance().get(Calendar.WEEK_OF_YEAR)
    val catalog = featureCatalog()
    val untapped = catalog.filter { evaluateFeatureStatus(it.id, telemetry) == FeatureAdoptionStatus.UNTAPPED }
    val pool = untapped.ifEmpty { catalog }
    val chosen = pool[weekOfYear % pool.size]
    val status = evaluateFeatureStatus(chosen.id, telemetry)
    val hook = if (status == FeatureAdoptionStatus.UNTAPPED) {
      "Hidden gem waiting for your family — unlock it in ${chosen.estimatedMinutes} minutes!"
    } else {
      "Level up your rhythm with ${chosen.title} this week."
    }
    return WeeklyFeatureSpotlight(
      weekNumber = weekOfYear,
      capability = chosen,
      status = status,
      hookLine = hook
    )
  }

  // ---- 7. DAILY 2-MINUTE HABIT QUEST ----
  fun dailyHabitQuestForToday(): Triple<String, String, GuideTargetDestination> {
    val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    val quests = listOf(
      Triple("Confirm Tonight's Dinner", "Check Meal Planner or pantry so 5 PM feels effortless.", GuideTargetDestination.KITCHEN_MEALS),
      Triple("Complete 1 Shared Chore", "Log a win and keep the household points flowing.", GuideTargetDestination.CHORES),
      Triple("2-Min Speaking & Empathy Warm-Up", "Practice one calm phrasing swap or table-talk prompt.", GuideTargetDestination.COMMUNICATION_MASTERY),
      Triple("Quick Cash Flow or Eco Check", "Review one bill, jar, or low-waste habit together.", GuideTargetDestination.WEALTH_ACADEMY),
      Triple("Send a Warm Care Check-In", "Reach out to one loved one in your Care Circle.", GuideTargetDestination.RELATIONSHIPS),
      Triple("Run a Morning or Bedtime Flow", "Check off a 3-step routine with zero friction.", GuideTargetDestination.ROUTINES),
      Triple("Read or Reflect for 2 Minutes", "Log a book page or family goal milestone.", GuideTargetDestination.LIBRARY_GROWTH)
    )
    return quests[dayOfYear % quests.size]
  }

  // ---- 8. 16 HOUSEHOLD MASTERY BADGES ----
  fun allBadges(): List<CompassBadge> = listOf(
    CompassBadge("b_first_footsteps", "First Footsteps", "Complete your first FamilyOS roadmap mission.", "Onboarding", "explore", 25),
    CompassBadge("b_calm_kitchen", "Calm Kitchen", "Start planning meals or recipes in Kitchen.", "Core Home", "restaurant", 25),
    CompassBadge("b_fair_teamwork", "Fair Teamwork", "Use Chores & Rewards for household harmony.", "Core Home", "task", 25),
    CompassBadge("b_rhythm_keeper", "Rhythm Keeper", "Activate daily routines or reusable checklists.", "Core Home", "schedule", 25),
    CompassBadge("b_streak_3", "3-Day Spark", "Maintain a 3-day FamilyOS 2-minute habit streak.", "Habits", "bolt", 30),
    CompassBadge("b_streak_7", "7-Day Sanctuary Streak", "Maintain a full 7-day daily habit streak.", "Habits", "star", 50),
    CompassBadge("b_week_one", "Week-One Wayfinder", "Complete 7 of 14 guided FamilyOS roadmap days.", "Onboarding", "map", 40),
    CompassBadge("b_full_journey", "14-Day Navigator", "Complete all 14 guided FamilyOS roadmap missions.", "Onboarding", "flag", 75),
    CompassBadge("b_money_wise", "Money-Wise Home", "Use Finance Hub or Wealth & Sustainability Academy.", "Mastery", "savings", 35),
    CompassBadge("b_warm_eloquence", "Warm Eloquence", "Practice in Communication & Leadership Studio.", "Mastery", "forum", 35),
    CompassBadge("b_safety_guardian", "Safety Guardian", "Reach 25%+ Emergency & Safety Readiness.", "Mastery", "shield", 40),
    CompassBadge("b_care_circle", "Heart of the Home", "Nurture loved ones in Relationships & Care.", "Connection", "favorite", 30),
    CompassBadge("b_lifelong_learner", "Lifelong Learners", "Log books or growth goals in Library & Growth.", "Growth", "book", 30),
    CompassBadge("b_home_steward", "Home Steward", "Track Home Maintenance, Wardrobe, or Body Care.", "Lifestyle", "home", 30),
    CompassBadge("b_space_explorer", "Space Explorer", "Activate at least 6 different FamilyOS spaces.", "Discovery", "compass", 45),
    CompassBadge("b_familyos_master", "FamilyOS Master", "Activate 10+ spaces and reach 75%+ Household Mastery.", "Discovery", "trophy", 100)
  )

  fun evaluateUnlockedBadgeIds(
    snapshot: FamilyCompassSnapshot,
    telemetry: LiveHouseholdAdoptionTelemetry,
    activeProgress: CompassMemberProgress?
  ): Set<String> {
    val unlocked = mutableSetOf<String>()
    val completedDays = computeCompletedRoadmapDays(snapshot, telemetry)
    val activeSpaces = featureCatalog().count { evaluateFeatureStatus(it.id, telemetry) != FeatureAdoptionStatus.UNTAPPED }
    val maxStreak = snapshot.memberProgress.maxOfOrNull { it.dailyQuestStreakDays } ?: activeProgress?.dailyQuestStreakDays ?: 0

    if (completedDays.isNotEmpty()) unlocked += "b_first_footsteps"
    if (telemetry.plannedMealsCount > 0 || telemetry.recipesCount > 0) unlocked += "b_calm_kitchen"
    if (telemetry.choresCount > 0) unlocked += "b_fair_teamwork"
    if (telemetry.routinesCount > 0 || telemetry.checklistsCount > 0) unlocked += "b_rhythm_keeper"
    if (maxStreak >= 3) unlocked += "b_streak_3"
    if (maxStreak >= 7) unlocked += "b_streak_7"
    if (completedDays.size >= 7) unlocked += "b_week_one"
    if (completedDays.size >= 14) unlocked += "b_full_journey"
    if (telemetry.financeAccountsCount > 0 || telemetry.financeTransactionsCount > 0 || telemetry.wealthLessonsDone > 0) unlocked += "b_money_wise"
    if (telemetry.commPracticeCount > 0) unlocked += "b_warm_eloquence"
    if (telemetry.emergencyReadinessPercent >= 25) unlocked += "b_safety_guardian"
    if (telemetry.relationshipsCount > 0) unlocked += "b_care_circle"
    if (telemetry.libraryBooksCount > 0 || telemetry.growthGoalsCount > 0) unlocked += "b_lifelong_learner"
    if (telemetry.maintenanceTasksCount > 0 || telemetry.wardrobeItemsCount > 0 || telemetry.bodyCareRoutinesCount > 0) unlocked += "b_home_steward"
    if (activeSpaces >= 6) unlocked += "b_space_explorer"

    val rawMastery = computeMasteryPercent(completedDays.size, activeSpaces, unlocked.size)
    if (activeSpaces >= 10 && rawMastery >= 75) unlocked += "b_familyos_master"
    return unlocked
  }

  fun computeCompletedRoadmapDays(
    snapshot: FamilyCompassSnapshot,
    telemetry: LiveHouseholdAdoptionTelemetry
  ): Set<Int> {
    val manual = snapshot.memberProgress.flatMap { it.completedRoadmapDays }.toSet()
    val auto = roadmapSteps().filter { isRoadmapDayAutoCompleted(it.dayNumber, telemetry) }.map { it.dayNumber }.toSet()
    return manual + auto
  }

  private fun computeMasteryPercent(roadmapDone: Int, activeSpaces: Int, unlockedBadges: Int): Int {
    val roadmapPart = (roadmapDone.toFloat() / 14f).coerceIn(0f, 1f) * 45f
    val spacesPart = (activeSpaces.toFloat() / 12f).coerceIn(0f, 1f) * 35f
    val badgesPart = (unlockedBadges.toFloat() / 12f).coerceIn(0f, 1f) * 20f
    return (roadmapPart + spacesPart + badgesPart).toInt().coerceIn(0, 100)
  }

  // ---- 9. QUIET HOURS AWARENESS ----
  fun isWithinQuietHours(quietHours: HouseholdQuietHoursConfig): Boolean {
    if (!quietHours.enabled) return false
    val startMin = parseHmMinutes(quietHours.startTime) ?: (22 * 60)
    val endMin = parseHmMinutes(quietHours.endTime) ?: (7 * 60)
    val nowCal = Calendar.getInstance()
    val nowMin = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
    return if (startMin <= endMin) {
      nowMin in startMin until endMin
    } else {
      nowMin >= startMin || nowMin < endMin
    }
  }

  private fun parseHmMinutes(hm: String): Int? {
    val parts = hm.trim().split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
  }

  // ---- 10. OVERVIEW SUMMARY ----
  fun computeOverviewSummary(
    snapshot: FamilyCompassSnapshot,
    telemetry: LiveHouseholdAdoptionTelemetry,
    activeMemberId: String,
    quietHours: HouseholdQuietHoursConfig
  ): CompassOverviewSummary {
    val catalog = featureCatalog()
    val statuses = catalog.map { evaluateFeatureStatus(it.id, telemetry) }
    val activeSpaces = statuses.count { it != FeatureAdoptionStatus.UNTAPPED }
    val masteredSpaces = statuses.count { it == FeatureAdoptionStatus.MASTERED }
    val completedDays = computeCompletedRoadmapDays(snapshot, telemetry)
    val memberProg = snapshot.memberProgress.firstOrNull { it.memberId == activeMemberId }
      ?: snapshot.memberProgress.firstOrNull()
    val unlockedBadges = evaluateUnlockedBadgeIds(snapshot, telemetry, memberProg)
    val masteryPct = computeMasteryPercent(completedDays.size, activeSpaces, unlockedBadges.size)

    val (rankTitle, nextRankTitle) = when {
      masteryPct >= 85 -> "FamilyOS Master" to "Sanctuary Legend"
      masteryPct >= 55 -> "Harmonious Home" to "FamilyOS Master"
      masteryPct >= 25 -> "Steady Rhythm" to "Harmonious Home"
      else -> "First Footsteps" to "Steady Rhythm"
    }

    val todayEpochDay = System.currentTimeMillis() / 86_400_000L
    val dailyDone = memberProg?.lastDailyQuestEpochDay == todayEpochDay
    val (qTitle, qSub, qDest) = dailyHabitQuestForToday()
    val quietNow = snapshot.nudgeConfig.respectQuietHours && isWithinQuietHours(quietHours)
    val quietSummary = when {
      !quietHours.enabled -> "Family Quiet Hours off — gentle nudges follow your chosen rhythm"
      quietNow -> "Quiet Hours Active (${quietHours.startTime}–${quietHours.endTime}) — nudges paused"
      else -> "Respects Family Quiet Hours (${quietHours.startTime}–${quietHours.endTime})"
    }

    val visibleSpaces = snapshot.focusMode.resolveVisibleSpaces()
    val hiddenCount = (GovernanceSpace.entries.size - visibleSpaces.size).coerceAtLeast(0)

    return CompassOverviewSummary(
      householdMasteryPercent = masteryPct,
      masteryRankTitle = rankTitle,
      nextRankTitle = nextRankTitle,
      activeStreakDays = memberProg?.dailyQuestStreakDays ?: 0,
      dailyQuestCompletedToday = dailyDone,
      dailyQuestTitle = qTitle,
      dailyQuestSubtitle = qSub,
      dailyQuestDestination = qDest,
      roadmapCompletedCount = completedDays.size,
      roadmapTotalCount = roadmapSteps().size,
      activeSpacesCount = activeSpaces,
      masteredSpacesCount = masteredSpaces,
      totalSpacesCount = catalog.size,
      unlockedBadgesCount = unlockedBadges.size,
      totalBadgesCount = allBadges().size,
      quietHoursActiveNow = quietNow,
      quietHoursSummary = quietSummary,
      focusPreset = snapshot.focusMode.preset,
      visibleSpaceCount = visibleSpaces.size,
      hiddenSpaceCount = hiddenCount
    )
  }
}
