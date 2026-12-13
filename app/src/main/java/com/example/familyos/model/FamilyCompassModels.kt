package com.example.familyos.model

import java.util.UUID

enum class CompassLens(val shortLabel: String, val fullTitle: String) {
  TODAY_ROADMAP("Today", "Today & 14-Day Roadmap"),
  ROLE_PATHS("By Role", "Role Starter Paths"),
  EXPLORER("Explorer", "Visual Feature Explorer"),
  FOCUS_NUDGES("Focus", "Focus Mode & Nudges"),
  AI_BADGES("AI & Badges", "AI Companion & Badges")
}

enum class CompassRoleTrack(
  val displayName: String,
  val shortLabel: String,
  val tagline: String
) {
  PARENTS_ADMINS(
    displayName = "Parents & Admins",
    shortLabel = "Parents",
    tagline = "Set calm household rhythms, budgets, readiness & shared plans"
  ),
  TEENS(
    displayName = "Teens & Youth",
    shortLabel = "Teens",
    tagline = "Own personal goals, money jars, communication & study habits"
  ),
  KIDS(
    displayName = "Kids (Explorers)",
    shortLabel = "Kids",
    tagline = "Earn chore stars, save & give jars, reading streaks & daily routines"
  );

  companion object {
    fun inferFromRole(role: String): CompassRoleTrack {
      val r = role.trim().lowercase()
      return when {
        "kid" in r || "child" in r || "junior" in r -> KIDS
        "teen" in r || "youth" in r -> TEENS
        else -> PARENTS_ADMINS
      }
    }
  }
}

enum class FocusModePreset(
  val displayName: String,
  val shortLabel: String,
  val tagline: String,
  val defaultSpaces: Set<GovernanceSpace>
) {
  CALM_START(
    displayName = "Calm Start",
    shortLabel = "Calm (4)",
    tagline = "4 core daily spaces only — zero clutter while building rhythm",
    defaultSpaces = setOf(
      GovernanceSpace.KITCHEN,
      GovernanceSpace.CHORES,
      GovernanceSpace.CALENDAR_NOTES,
      GovernanceSpace.CHECKLISTS_ROUTINES
    )
  ),
  GROWING_RHYTHM(
    displayName = "Growing Rhythm",
    shortLabel = "Growing (8)",
    tagline = "Core home plus Finance, Relationships, Library & Goals",
    defaultSpaces = setOf(
      GovernanceSpace.KITCHEN,
      GovernanceSpace.CHORES,
      GovernanceSpace.CALENDAR_NOTES,
      GovernanceSpace.CHECKLISTS_ROUTINES,
      GovernanceSpace.FINANCE,
      GovernanceSpace.RELATIONSHIPS,
      GovernanceSpace.LIBRARY_GROWTH,
      GovernanceSpace.GOALS_PROJECTS
    )
  ),
  FULL_FAMILYOS(
    displayName = "Full FamilyOS",
    shortLabel = "All Spaces",
    tagline = "Every household space, academy & toolkit visible",
    defaultSpaces = GovernanceSpace.entries.toSet()
  ),
  CUSTOM(
    displayName = "Custom Mix",
    shortLabel = "Custom",
    tagline = "Hand-picked spaces tailored to your household season",
    defaultSpaces = GovernanceSpace.entries.toSet()
  )
}

enum class NudgeWindow(
  val label: String,
  val defaultTime: String,
  val description: String
) {
  MORNING("Morning Spark", "08:00", "One gentle 2-min launchpad cue for the day"),
  AFTERNOON("Afternoon Pulse", "15:30", "Quick check-in for dinner, chores, or kids' routines"),
  EVENING("Evening Unwind", "19:30", "Calm wrap-up & tomorrow's 1-minute prep")
}

enum class FeatureAdoptionStatus(val label: String) {
  UNTAPPED("Untapped"),
  ACTIVE("Active"),
  MASTERED("Mastered")
}

enum class GuideTargetDestination(
  val displayName: String,
  val shortActionLabel: String,
  val governanceSpace: GovernanceSpace?
) {
  KITCHEN_MEALS("Meal Planner", "Plan a Meal", GovernanceSpace.KITCHEN),
  KITCHEN_COOKBOOK("Family Cookbook", "Add Recipe", GovernanceSpace.KITCHEN),
  KITCHEN_PANTRY("Pantry Inventory", "Check Pantry", GovernanceSpace.KITCHEN),
  KITCHEN_SHOPPING("Shopping List", "Open Groceries", GovernanceSpace.KITCHEN),
  CHORES("Chores & Rewards", "Open Chores", GovernanceSpace.CHORES),
  ROUTINES("Daily Routines", "Open Routines", GovernanceSpace.CHECKLISTS_ROUTINES),
  CHECKLISTS("Household Checklists", "Open Checklists", GovernanceSpace.CHECKLISTS_ROUTINES),
  FINANCE_HUB("Finance & Home Bank", "Open Finance", GovernanceSpace.FINANCE),
  WEALTH_ACADEMY("Wealth & Sustainability", "Open Wealth Academy", GovernanceSpace.FINANCE),
  EMERGENCY_READINESS("Safety & Readiness", "Open Safety Hub", null),
  RELATIONSHIPS("Relationships & Care", "Open Relationships", GovernanceSpace.RELATIONSHIPS),
  COMMUNICATION_MASTERY("Communication & Leadership", "Open Speaking Lab", GovernanceSpace.RELATIONSHIPS),
  LIBRARY_GROWTH("Library & Growth", "Open Library", GovernanceSpace.LIBRARY_GROWTH),
  GOALS_PROJECTS("Goals & Projects", "Open Goals", GovernanceSpace.GOALS_PROJECTS),
  WARDROBE("Wardrobe & Outfits", "Open Wardrobe", GovernanceSpace.WARDROBE),
  BODY_CARE("Body Care & Shelf", "Open Body Care", GovernanceSpace.BODY_CARE),
  HOME_MAINTENANCE("Home Maintenance", "Open Maintenance", GovernanceSpace.HOME_MAINTENANCE),
  CALENDAR_NOTES("Calendar & Notes", "Open Calendar", GovernanceSpace.CALENDAR_NOTES),
  PRINT_CENTER("Printable Center", "Open Print Center", null)
}

data class CompassRoadmapStep(
  val dayNumber: Int,
  val id: String,
  val title: String,
  val subtitle: String,
  val actionPrompt: String,
  val estimatedMinutes: Int,
  val targetDestination: GuideTargetDestination,
  val pointsReward: Int = 25
)

data class RoleStarterStep(
  val id: String,
  val roleTrack: CompassRoleTrack,
  val orderIndex: Int,
  val title: String,
  val subtitle: String,
  val estimatedMinutes: Int,
  val targetDestination: GuideTargetDestination,
  val pointsReward: Int = 20
)

data class FeatureCapabilityCard(
  val id: String,
  val title: String,
  val category: String,
  val summary: String,
  val whyItHelps: String,
  val quickTryAction: String,
  val estimatedMinutes: Int,
  val targetDestination: GuideTargetDestination,
  val governanceSpace: GovernanceSpace?
)

data class SpaceQuickStartTip(
  val tipKey: String,
  val spaceTitle: String,
  val headline: String,
  val valueSummary: String,
  val tryActionLabel: String
)

data class CompassBadge(
  val id: String,
  val title: String,
  val description: String,
  val category: String,
  val iconKey: String,
  val pointsBonus: Int = 30
)

data class LiveHouseholdAdoptionTelemetry(
  val recipesCount: Int = 0,
  val plannedMealsCount: Int = 0,
  val pantryItemsCount: Int = 0,
  val groceryItemsCount: Int = 0,
  val choresCount: Int = 0,
  val completedChoresCount: Int = 0,
  val checklistsCount: Int = 0,
  val routinesCount: Int = 0,
  val financeAccountsCount: Int = 0,
  val financeTransactionsCount: Int = 0,
  val wealthLessonsDone: Int = 0,
  val relationshipsCount: Int = 0,
  val commPracticeCount: Int = 0,
  val libraryBooksCount: Int = 0,
  val growthGoalsCount: Int = 0,
  val householdGoalsCount: Int = 0,
  val wardrobeItemsCount: Int = 0,
  val bodyCareRoutinesCount: Int = 0,
  val maintenanceTasksCount: Int = 0,
  val calendarEventsCount: Int = 0,
  val emergencyReadinessPercent: Int = 0
)

data class SmartNextBestAction(
  val id: String,
  val badgeLabel: String,
  val title: String,
  val reason: String,
  val estimatedMinutes: Int,
  val targetDestination: GuideTargetDestination,
  val actionButtonLabel: String
)

data class WeeklyFeatureSpotlight(
  val weekNumber: Int,
  val capability: FeatureCapabilityCard,
  val status: FeatureAdoptionStatus,
  val hookLine: String
)

data class AiCompassActionStep(
  val stepNumber: Int = 1,
  val title: String = "",
  val instruction: String = "",
  val estimatedMinutes: Int = 2,
  val targetDestination: GuideTargetDestination = GuideTargetDestination.KITCHEN_MEALS
)

data class AiCompassPlan(
  val id: String = "compass_plan_${UUID.randomUUID().toString().take(8)}",
  val painPointPrompt: String = "",
  val headline: String = "",
  val encouragement: String = "",
  val steps: List<AiCompassActionStep> = emptyList(),
  val createdAtMillis: Long = System.currentTimeMillis()
)

data class CompassMemberProgress(
  val memberId: String = "",
  val memberName: String = "",
  val preferredRoleTrack: CompassRoleTrack = CompassRoleTrack.PARENTS_ADMINS,
  val completedRoadmapDays: List<Int> = emptyList(),
  val completedRoleStepIds: List<String> = emptyList(),
  val dailyQuestStreakDays: Int = 0,
  val lastDailyQuestEpochDay: Long = 0L,
  val totalDailyQuestsCompleted: Int = 0,
  val dismissedTipKeys: List<String> = emptyList(),
  val celebratedBadgeIds: List<String> = emptyList(),
  val compassXp: Int = 0
)

data class FocusModeConfig(
  val preset: FocusModePreset = FocusModePreset.FULL_FAMILYOS,
  val customVisibleSpaceNames: List<String> = GovernanceSpace.entries.map { it.name }
) {
  fun resolveVisibleSpaces(): Set<GovernanceSpace> = when (preset) {
    FocusModePreset.CALM_START -> FocusModePreset.CALM_START.defaultSpaces
    FocusModePreset.GROWING_RHYTHM -> FocusModePreset.GROWING_RHYTHM.defaultSpaces
    FocusModePreset.FULL_FAMILYOS -> GovernanceSpace.entries.toSet()
    FocusModePreset.CUSTOM -> {
      val parsed = customVisibleSpaceNames.mapNotNull { name ->
        GovernanceSpace.entries.firstOrNull { it.name == name }
      }.toSet()
      if (parsed.isEmpty()) FocusModePreset.CALM_START.defaultSpaces else parsed
    }
  }
}

data class GentleNudgeConfig(
  val enabled: Boolean = true,
  val morningEnabled: Boolean = true,
  val afternoonEnabled: Boolean = false,
  val eveningEnabled: Boolean = true,
  val respectQuietHours: Boolean = true,
  val encouragementStyle: String = "Warm & Calm"
)

data class FamilyCompassSnapshot(
  val schemaVersion: Int = 1,
  val focusMode: FocusModeConfig = FocusModeConfig(),
  val nudgeConfig: GentleNudgeConfig = GentleNudgeConfig(),
  val memberProgress: List<CompassMemberProgress> = emptyList(),
  val recentAiPlans: List<AiCompassPlan> = emptyList(),
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class CompassCelebrationBanner(
  val title: String,
  val subtitle: String,
  val pointsAwarded: Int = 0
)

data class CompassOverviewSummary(
  val householdMasteryPercent: Int,
  val masteryRankTitle: String,
  val nextRankTitle: String,
  val activeStreakDays: Int,
  val dailyQuestCompletedToday: Boolean,
  val dailyQuestTitle: String,
  val dailyQuestSubtitle: String,
  val dailyQuestDestination: GuideTargetDestination,
  val roadmapCompletedCount: Int,
  val roadmapTotalCount: Int,
  val activeSpacesCount: Int,
  val masteredSpacesCount: Int,
  val totalSpacesCount: Int,
  val unlockedBadgesCount: Int,
  val totalBadgesCount: Int,
  val quietHoursActiveNow: Boolean,
  val quietHoursSummary: String,
  val focusPreset: FocusModePreset,
  val visibleSpaceCount: Int,
  val hiddenSpaceCount: Int
)
