package com.example.familyos.model

/**
 * Core data models for the Family Wealth, Financial Mastery & Sustainability Academy.
 * Lives inside Finance Hub ("Wealth & Eco") and connects live with existing FamilyOS
 * Finance accounts, credit cards, Home Bank kid jars, Chore rewards, and Food Waste logs.
 */

enum class WealthPillar(
  val displayName: String,
  val shortLabel: String,
  val subtitle: String,
  val accentHex: String
) {
  BUDGETING_CASH_FLOW(
    displayName = "Budgeting & Cash Flow",
    shortLabel = "Budgeting",
    subtitle = "Living below means, intentional spending & zero-stress cash flow",
    accentHex = "#1B6B50"
  ),
  EMERGENCY_DEBT_CREDIT(
    displayName = "Emergency Fund, Debt & Credit",
    shortLabel = "Debt & Safety",
    subtitle = "3–6 month runway, avalanche/snowball payoff & healthy credit habits",
    accentHex = "#C2410C"
  ),
  COMPOUNDING_INVESTING(
    displayName = "Compounding & Wealth Building",
    shortLabel = "Investing",
    subtitle = "Time in the market, index basics, asset allocation & compounding",
    accentHex = "#3949AB"
  ),
  KIDS_TEENS_MONEY(
    displayName = "Kids & Teens Money Mastery",
    shortLabel = "Kids & Teens",
    subtitle = "Age-based lessons, 4-jar habits, first earnings & smart saving",
    accentHex = "#B7791F"
  ),
  ECO_SUSTAINABILITY(
    displayName = "Eco-Living & Home Sustainability",
    shortLabel = "Eco-Living",
    subtitle = "Low-waste habits, utility efficiency, repair mindset & green savings",
    accentHex = "#0F766E"
  ),
  LEGACY_GIVING_FI(
    displayName = "Legacy, Giving & Independence",
    shortLabel = "Legacy & FI",
    subtitle = "Generational values, joyful generosity & long-term financial freedom",
    accentHex = "#6D28D9"
  )
}

enum class WealthAgeTier(
  val label: String,
  val ageHint: String
) {
  ALL_FAMILY("All Family", "Everyone"),
  EXPLORERS_6_11("Explorers", "Ages 6–11"),
  BUILDERS_12_17("Builders", "Ages 12–17"),
  STEWARDS_ADULTS("Stewards", "Adults")
}

enum class WealthWorkspaceSection(val label: String) {
  DASHBOARD("Dashboard"),
  ACADEMY("Academy"),
  SIMULATORS("Simulators"),
  KIDS_COUNCIL("Kids & Council"),
  COACH_PRINT("Coach & Print")
}

enum class WealthAssetCategory(val label: String) {
  HOME_REAL_ESTATE("Home / Real Estate"),
  RETIREMENT("Retirement (401k / IRA)"),
  BROKERAGE_INDEX("Investments / Index Funds"),
  EDUCATION_529("Education / 529 Fund"),
  VEHICLE_PROPERTY("Vehicle / Property"),
  BUSINESS_OTHER("Business / Other Asset")
}

enum class WealthLiabilityCategory(val label: String) {
  MORTGAGE("Home Mortgage"),
  AUTO_LOAN("Auto Loan"),
  STUDENT_LOAN("Student Loan"),
  PERSONAL_MEDICAL("Personal / Medical"),
  OTHER_DEBT("Other Liability")
}

enum class EcoHabitCategory(val label: String, val unitHint: String) {
  ELECTRICITY_SOLAR("Electricity & HVAC", "kWh / monthly bill"),
  WATER_SAVINGS("Water Conservation", "Monthly utility"),
  FOOD_ZERO_WASTE("Zero-Waste Kitchen", "Meal prep & leftovers"),
  TRANSPORT_FUEL("Eco Transport & Fuel", "Carpool / transit / EV"),
  REPAIR_REUSE("Repair & Secondhand", "Buy-for-life / reuse")
}

enum class KidJarType(val label: String, val tagline: String, val accentHex: String) {
  EARN("Earn", "Build value & skills", "#1B6B50"),
  SAVE("Save", "Short-term goals & cushion", "#0369A1"),
  INVEST("Invest", "Grow seeds over time", "#6D28D9"),
  GIVE("Give", "Generosity & community", "#B7791F")
}

enum class WealthPrintSheetType(val title: String, val subtitle: String) {
  FAMILY_WEALTH_ROADMAP(
    title = "Family Wealth & Legacy Roadmap",
    subtitle = "Net worth milestones, runway meter, sinking funds & eco-savings sheet"
  ),
  KID_FOUR_JAR_CHART(
    title = "Kid 4-Jar Money Wall Chart",
    subtitle = "Visual Earn • Save • Invest • Give tracker with weekly challenges"
  )
}

data class WealthAssetItem(
  val id: String = "",
  val name: String = "",
  val category: WealthAssetCategory = WealthAssetCategory.RETIREMENT,
  val currentValueCents: Long = 0L,
  val annualReturnEstimatePercent: Double = 6.5,
  val notes: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class WealthLiabilityItem(
  val id: String = "",
  val name: String = "",
  val category: WealthLiabilityCategory = WealthLiabilityCategory.MORTGAGE,
  val balanceCents: Long = 0L,
  val aprPercent: Double = 6.0,
  val minimumMonthlyPaymentCents: Long = 0L,
  val notes: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class WealthSinkingFund(
  val id: String = "",
  val title: String = "",
  val pillar: WealthPillar = WealthPillar.EMERGENCY_DEBT_CREDIT,
  val targetAmountCents: Long = 100_000L,
  val savedAmountCents: Long = 0L,
  val monthlyContributionCents: Long = 10_000L,
  val targetDateLabel: String = "12 months",
  val notes: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class EcoSavingsEntry(
  val id: String = "",
  val title: String = "",
  val category: EcoHabitCategory = EcoHabitCategory.ELECTRICITY_SOLAR,
  val estimatedMonthlySavingsCents: Long = 2_500L,
  val estimatedMonthlyCo2Kg: Double = 12.0,
  val isActiveHabit: Boolean = true,
  val notes: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class WealthQuizQuestion(
  val id: String = "",
  val question: String = "",
  val options: List<String> = emptyList(),
  val correctIndex: Int = 0,
  val explanation: String = ""
)

data class WealthScenarioChoice(
  val label: String = "",
  val outcomeFeedback: String = "",
  val isRecommended: Boolean = false
)

data class WealthLessonModule(
  val id: String = "",
  val pillar: WealthPillar = WealthPillar.BUDGETING_CASH_FLOW,
  val ageTier: WealthAgeTier = WealthAgeTier.STEWARDS_ADULTS,
  val title: String = "",
  val subtitle: String = "",
  val estimatedMinutes: Int = 4,
  val storySummary: String = "",
  val keyTakeaways: List<String> = emptyList(),
  val scenarioPrompt: String = "",
  val scenarioChoices: List<WealthScenarioChoice> = emptyList(),
  val tryThisWeekAction: String = "",
  val quizQuestions: List<WealthQuizQuestion> = emptyList(),
  val isCustomAi: Boolean = false,
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class MemberWealthProgress(
  val memberId: String = "",
  val memberName: String = "",
  val completedLessonIds: List<String> = emptyList(),
  val quizBestScores: Map<String, Int> = emptyMap(), // lessonId -> 0..100
  val completedChallengeIds: List<String> = emptyList(),
  val xpPoints: Int = 0,
  val streakCount: Int = 0,
  val lastActivityMillis: Long = 0L
)

data class KidFourJarProfile(
  val memberId: String = "",
  val memberName: String = "",
  val earnSpendPercent: Int = 40,
  val savePercent: Int = 30,
  val investPercent: Int = 20,
  val givePercent: Int = 10,
  val parentInvestMatchPercent: Int = 50,
  val savingsGoalTitle: String = "First Big Goal",
  val savingsGoalCents: Long = 10_000L
)

data class KidMoneyChallenge(
  val id: String = "",
  val title: String = "",
  val description: String = "",
  val jarType: KidJarType = KidJarType.SAVE,
  val ageTier: WealthAgeTier = WealthAgeTier.EXPLORERS_6_11,
  val rewardPoints: Int = 25,
  val suggestedValueCents: Long = 500L,
  val completedMemberIds: List<String> = emptyList()
)

data class MoneyCouncilLog(
  val id: String = "",
  val monthKey: String = "",
  val completedAtMillis: Long = System.currentTimeMillis(),
  val netWorthSnapshotCents: Long = 0L,
  val runwayMonthsSnapshot: Double = 0.0,
  val ecoAnnualSavingsCents: Long = 0L,
  val gratitudeWins: String = "",
  val nextMonthFocus: String = "",
  val ecoCommitment: String = "",
  val kidsHighlight: String = "",
  val participants: List<String> = emptyList()
)

data class WealthSustainabilitySnapshot(
  val assets: List<WealthAssetItem> = emptyList(),
  val liabilities: List<WealthLiabilityItem> = emptyList(),
  val sinkingFunds: List<WealthSinkingFund> = emptyList(),
  val ecoEntries: List<EcoSavingsEntry> = emptyList(),
  val customAiLessons: List<WealthLessonModule> = emptyList(),
  val memberProgress: List<MemberWealthProgress> = emptyList(),
  val kidJarProfiles: List<KidFourJarProfile> = emptyList(),
  val kidChallenges: List<KidMoneyChallenge> = emptyList(),
  val moneyCouncilLogs: List<MoneyCouncilLog> = emptyList(),
  val familyLegacyStatement: String = "We steward our money wisely, live sustainably, invest patiently, and give generously.",
  val givingPercentGoal: Int = 10,
  val roadmapIllustrationPath: String = "",
  val kidChartIllustrationPath: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

// =========================================================================
// DERIVED LIVE ANALYTICS & SIMULATOR OUTPUT MODELS
// =========================================================================

data class HouseholdNetWorthReport(
  val liquidCashCents: Long,
  val financeTrackedInvestmentsCents: Long,
  val longTermAssetsCents: Long,
  val totalAssetsCents: Long,
  val creditCardDebtCents: Long,
  val longTermLiabilitiesCents: Long,
  val totalLiabilitiesCents: Long,
  val netWorthCents: Long,
  val emergencyRunwayMonths: Double,
  val monthlySavingsRatePercent: Int,
  val debtToAssetPercent: Int,
  val totalSinkingFundsSavedCents: Long,
  val totalSinkingFundsTargetCents: Long
)

data class EcoSavingsSummary(
  val activeHabitsCount: Int,
  val monthlyEcoHabitSavingsCents: Long,
  val annualizedEcoHabitSavingsCents: Long,
  val recentFoodWasteLossCents: Long,
  val foodWasteEventsCount: Int,
  val estimatedAnnualCo2ReducedKg: Double,
  val tenYearInvestedEcoValueCents: Long
)

data class CompoundYearPoint(
  val year: Int,
  val totalContributedCents: Long,
  val compoundGrowthCents: Long,
  val totalBalanceCents: Long
)

data class CompoundGrowthResult(
  val points: List<CompoundYearPoint>,
  val finalBalanceCents: Long,
  val totalContributedCents: Long,
  val totalGrowthEarnedCents: Long,
  val growthMultiplier: Double
)

data class DebtItemInput(
  val id: String,
  val name: String,
  val balanceCents: Long,
  val aprPercent: Double,
  val minimumMonthlyCents: Long
)

data class DebtStrategyOutcome(
  val strategyName: String,
  val monthsToDebtFree: Int,
  val totalInterestPaidCents: Long,
  val firstDebtPaidMonths: Int,
  val payoffOrderNames: List<String>
)

data class DebtPayoffComparison(
  val totalDebtCents: Long,
  val baseMinimumMonthlyCents: Long,
  val extraMonthlyCents: Long,
  val avalanche: DebtStrategyOutcome,
  val snowball: DebtStrategyOutcome,
  val baselineMinimumOnlyMonths: Int,
  val baselineMinimumInterestCents: Long
)

data class FiFreedomProjection(
  val monthlyExpensesCents: Long,
  val leanFiTargetCents: Long,
  val coreFiTargetCents: Long,
  val abundantFiTargetCents: Long,
  val currentInvestableCents: Long,
  val percentToCoreFi: Int,
  val estimatedYearsToCoreFi: Double,
  val yearsSavedWithEcoRedirect: Double
)

data class WealthMasteryOverview(
  val totalLessons: Int,
  val completedLessonsHousehold: Int,
  val householdMasteryPercent: Int,
  val tierLabel: String,
  val totalXp: Int,
  val councilsCompletedCount: Int,
  val perPillarCompletionPercent: Map<WealthPillar, Int>
)

sealed interface WealthAiCoachUiState {
  data object Idle : WealthAiCoachUiState
  data class Loading(val statusMessage: String) : WealthAiCoachUiState
  data class Preview(
    val lesson: WealthLessonModule,
    val suggestedSinkingFund: WealthSinkingFund? = null,
    val suggestedEcoHabit: EcoSavingsEntry? = null,
    val coachAdviceSummary: String = ""
  ) : WealthAiCoachUiState
  data class Error(val message: String) : WealthAiCoachUiState
}

sealed interface WealthPrintUiState {
  data object Idle : WealthPrintUiState
  data class GeneratingArt(val sheetType: WealthPrintSheetType) : WealthPrintUiState
  data class Error(val message: String) : WealthPrintUiState
}
