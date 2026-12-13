package com.example.familyos.model

import java.util.UUID

/**
 * Core emergency readiness categories covering the 5 essential household safety pillars
 * plus family-specific AI-generated custom scenarios.
 */
enum class EmergencyCategory(
  val displayName: String,
  val shortLabel: String,
  val description: String,
  val showMedicalDisclaimer: Boolean = false
) {
  MEDICAL_FIRST_AID(
    displayName = "Medical, Choking & CPR",
    shortLabel = "Medical",
    description = "Choking rescue, CPR response, severe bleeding & allergic reactions",
    showMedicalDisclaimer = true
  ),
  FIRE_EVACUATION(
    displayName = "Fire, Smoke & Evacuation",
    shortLabel = "Fire",
    description = "2-minute smoke escape, door checks, staying low & meeting spot",
    showMedicalDisclaimer = false
  ),
  WEATHER_OUTAGE(
    displayName = "Severe Weather & Outages",
    shortLabel = "Weather",
    description = "Earthquakes, severe storms, shelter-in-place & power outages",
    showMedicalDisclaimer = false
  ),
  INTRUSION_LOCKDOWN(
    displayName = "Intrusion & Missing Child",
    shortLabel = "Safety Lock",
    description = "Home lockdown, safe room protocol & immediate missing-child search",
    showMedicalDisclaimer = false
  ),
  TRAVEL_LOST(
    displayName = "Travel, Car & Getting Lost",
    shortLabel = "Travel",
    description = "Roadside breakdown safety & what kids do if separated away from home",
    showMedicalDisclaimer = false
  ),
  CUSTOM_AI(
    displayName = "Custom Family Scenarios",
    shortLabel = "Custom AI",
    description = "Household-specific emergency playbooks crafted with AI",
    showMedicalDisclaimer = true
  )
}

enum class MasteryTier(
  val label: String,
  val minScore: Int,
  val badgeHint: String
) {
  NOVICE("Novice", 0, "Needs first live drill"),
  PRACTICED("Practiced", 30, "Building familiarity"),
  CONFIDENT("Confident", 60, "Fast & reliable recall"),
  MUSCLE_MEMORY("Muscle Memory", 85, "Automatic calm response");

  companion object {
    fun forScore(score: Int): MasteryTier = when {
      score >= MUSCLE_MEMORY.minScore -> MUSCLE_MEMORY
      score >= CONFIDENT.minScore -> CONFIDENT
      score >= PRACTICED.minScore -> PRACTICED
      else -> NOVICE
    }
  }
}

enum class DrillCadence(val displayName: String, val intervalDays: Int) {
  WEEKLY("Weekly", 7),
  BIWEEKLY("Every 2 Weeks", 14),
  MONTHLY("Monthly", 30),
  QUARTERLY("Quarterly", 90),
  SEMI_ANNUAL("Every 6 Months", 180)
}

enum class EmergencyKitBucket(val displayName: String, val shortLabel: String) {
  GO_BAG("Home Go-Bag", "Go-Bag"),
  FIRST_AID("First-Aid & Trauma Kit", "First-Aid"),
  CAR_KIT("Car Emergency Kit", "Car Kit"),
  POWER_OUTAGE("Power Outage Bin", "Outage Bin"),
  PET_KID_KIT("Kids & Pets Pack", "Kids & Pets")
}

enum class SupplyStatus(val label: String, val needsRestock: Boolean) {
  READY("Ready", false),
  LOW("Low Stock", true),
  MISSING("Missing", true),
  EXPIRING_SOON("Expiring Soon", true),
  EXPIRED("Expired", true)
}

enum class HomeSafetySpotType(
  val displayName: String,
  val shortLabel: String,
  val isShutoffOrGear: Boolean
) {
  WATER_SHUTOFF("Main Water Shutoff", "Water Valve", true),
  GAS_SHUTOFF("Main Gas Shutoff", "Gas Valve", true),
  BREAKER_PANEL("Electrical Breaker Panel", "Breaker Box", true),
  FIRE_EXTINGUISHER("Fire Extinguisher", "Extinguisher", true),
  PRIMARY_EXIT("Primary Exit Route", "Main Exit", false),
  SECONDARY_EXIT("Secondary / Window Exit", "Backup Exit", false),
  MEETING_SPOT_NEAR("Near Meeting Spot (Outside)", "Near Spot", false),
  MEETING_SPOT_FAR("Backup Neighborhood Spot", "Far Spot", false),
  SAFE_ROOM("Interior Safe Room / Shelter", "Safe Room", false)
}

data class EmergencyDrillStep(
  val id: String = UUID.randomUUID().toString(),
  val orderIndex: Int = 0,
  val title: String = "",
  val actionInstruction: String = "",
  val spokenPrompt: String = "",
  val kidCue: String = "",
  val targetSeconds: Int = 20,
  val assignedRoleTag: String = "ALL",
  val criticalWarning: String = ""
)

data class EmergencyRoleAssignment(
  val roleTag: String = "ALL",
  val roleTitle: String = "",
  val kidFriendlyDescription: String = "",
  val assignedMemberId: String = "",
  val assignedMemberName: String = "",
  val isKidRole: Boolean = false
)

data class EmergencyScenario(
  val id: String = UUID.randomUUID().toString(),
  val category: EmergencyCategory = EmergencyCategory.FIRE_EVACUATION,
  val title: String = "",
  val subtitle: String = "",
  val summary: String = "",
  val targetDurationSeconds: Int = 120,
  val difficultyLabel: String = "Essential",
  val requiredKitTags: List<String> = emptyList(),
  val keyRules: List<String> = emptyList(),
  val steps: List<EmergencyDrillStep> = emptyList(),
  val roleAssignments: List<EmergencyRoleAssignment> = emptyList(),
  val isCustomAi: Boolean = false,
  val posterImagePath: String = "",
  val linkedChecklistId: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class DrillSessionLog(
  val id: String = UUID.randomUUID().toString(),
  val scenarioId: String = "",
  val scenarioTitle: String = "",
  val category: EmergencyCategory = EmergencyCategory.FIRE_EVACUATION,
  val completedAtMillis: Long = System.currentTimeMillis(),
  val elapsedSeconds: Int = 0,
  val targetSeconds: Int = 120,
  val stepsCompleted: Int = 0,
  val totalSteps: Int = 0,
  val participantIds: List<String> = emptyList(),
  val participantNames: List<String> = emptyList(),
  val wasSurpriseDrill: Boolean = false,
  val pointsAwarded: Int = 25,
  val notes: String = ""
)

data class MemberScenarioMastery(
  val memberId: String,
  val memberName: String,
  val scenarioId: String,
  val scenarioTitle: String,
  val drillCount: Int = 0,
  val quizCorrect: Int = 0,
  val quizTotal: Int = 0,
  val flashcardReflexCount: Int = 0,
  val lastPracticedAtMillis: Long = 0L,
  val bestElapsedSeconds: Int? = null,
  val streakCount: Int = 0,
  val computedScore: Int = 0,
  val tier: MasteryTier = MasteryTier.NOVICE,
  val needsRefresh: Boolean = false
)

data class MemberReadinessSummary(
  val memberId: String,
  val memberName: String,
  val role: String,
  val overallMasteryScore: Int,
  val tier: MasteryTier,
  val masteredScenarioCount: Int,
  val totalScenarioCount: Int,
  val totalDrillsCompleted: Int,
  val streakCount: Int
)

enum class FlashcardRating(val label: String, val scoreDelta: Int, val nextIntervalHours: Long) {
  STILL_LEARNING("Still Learning", 0, 1L),
  GOT_IT("Got It", 1, 72L),
  INSTANT_REFLEX("Instant Reflex", 2, 336L)
}

data class EmergencyFlashcard(
  val id: String = UUID.randomUUID().toString(),
  val scenarioId: String = "",
  val category: EmergencyCategory = EmergencyCategory.FIRE_EVACUATION,
  val prompt: String = "",
  val answer: String = "",
  val kidHint: String = "",
  val confidenceLevel: Int = 0,
  val reviewCount: Int = 0,
  val lastReviewedByMemberId: String = "",
  val nextReviewAtMillis: Long = 0L
)

data class EmergencyQuizQuestion(
  val id: String = UUID.randomUUID().toString(),
  val scenarioId: String = "",
  val category: EmergencyCategory = EmergencyCategory.FIRE_EVACUATION,
  val question: String = "",
  val options: List<String> = emptyList(),
  val correctIndex: Int = 0,
  val explanation: String = "",
  val kidFriendly: Boolean = true
)

data class QuizAttemptRecord(
  val id: String = UUID.randomUUID().toString(),
  val memberId: String = "",
  val memberName: String = "",
  val scenarioId: String = "",
  val correctCount: Int = 0,
  val totalCount: Int = 0,
  val completedAtMillis: Long = System.currentTimeMillis()
)

data class DrillScheduleRule(
  val id: String = UUID.randomUUID().toString(),
  val scenarioId: String = "",
  val scenarioTitle: String = "",
  val cadence: DrillCadence = DrillCadence.MONTHLY,
  val preferredDayOfWeek: Int = 6, // 1=Mon .. 7=Sun (6 = Saturday)
  val preferredHour: Int = 10,
  val preferredMinute: Int = 30,
  val surpriseEnabled: Boolean = false,
  val surpriseWindowStartHour: Int = 10,
  val surpriseWindowEndHour: Int = 17,
  val nextScheduledAtMillis: Long = 0L,
  val notificationsEnabled: Boolean = true
)

data class EmergencySupplyItem(
  val id: String = UUID.randomUUID().toString(),
  val bucket: EmergencyKitBucket = EmergencyKitBucket.GO_BAG,
  val name: String = "",
  val quantityTarget: Int = 1,
  val quantityPacked: Int = 1,
  val unit: String = "pcs",
  val expiryDateIso: String = "",
  val locationNote: String = "",
  val isEssential: Boolean = true,
  val pushedToShoppingList: Boolean = false,
  val notes: String = ""
)

data class HomeSafetySpot(
  val id: String = UUID.randomUUID().toString(),
  val type: HomeSafetySpotType = HomeSafetySpotType.WATER_SHUTOFF,
  val label: String = "",
  val locationDescription: String = "",
  val instructions: String = "",
  val photoPath: String = "",
  val verifiedAtMillis: Long = 0L
)

data class HomeSafetyProfile(
  val emergencyNumber: String = "911",
  val poisonControlNumber: String = "1-800-222-1222",
  val homeAddress: String = "",
  val crossStreets: String = "",
  val gateOrAccessCode: String = "",
  val outOfAreaContactName: String = "",
  val outOfAreaContactPhone: String = "",
  val spots: List<HomeSafetySpot> = emptyList()
)

data class MemberMedicalCard(
  val memberId: String = UUID.randomUUID().toString(),
  val memberName: String = "",
  val role: String = "",
  val dateOfBirth: String = "",
  val bloodType: String = "",
  val allergies: String = "",
  val allergyReactionPlan: String = "",
  val medications: String = "",
  val medicalConditions: String = "",
  val primaryDoctorName: String = "",
  val primaryDoctorPhone: String = "",
  val insuranceNote: String = "",
  val emergencyContactName: String = "",
  val emergencyContactPhone: String = ""
)

enum class EmergencyHotlineCategory(val displayName: String, val shortLabel: String) {
  POLICE_EMERGENCY("Police & Unified Emergency", "Police / 911"),
  MEDICAL_AMBULANCE("Medical & Ambulance", "Medical"),
  FIRE_RESCUE("Fire & Rescue", "Fire"),
  MENTAL_CRISIS("Mental Health & Crisis", "Crisis"),
  FAMILY_PROTECTION("Family, Abuse & Child Help", "Protection"),
  POISON_ROADSIDE("Poison & Road Safety", "Poison / Road"),
  LEGAL_CIVIC_AID("Legal Aid & Civic Rights", "Legal Aid"),
  CUSTOM("Custom Local Contact", "Custom")
}

data class NationalEmergencyContact(
  val id: String = UUID.randomUUID().toString(),
  val countryCode: String = "US",
  val label: String = "",
  val number: String = "",
  val category: EmergencyHotlineCategory = EmergencyHotlineCategory.POLICE_EMERGENCY,
  val description: String = "",
  val availabilityNote: String = "24/7 National Service",
  val isPinnedToSpeedDial: Boolean = false,
  val isCustom: Boolean = false,
  val isUserEdited: Boolean = false
)

enum class CivicRightsScenarioType(
  val displayName: String,
  val shortTitle: String,
  val subtitle: String
) {
  TRAFFIC_STOP(
    "Traffic Stops & Vehicle Encounters",
    "Traffic Stops",
    "Hands visible, license & registration, searches & calm dialogue"
  ),
  HOME_DOORSTEP(
    "Home Doorstep & Police Questioning",
    "Home Doorstep",
    "Warrant verification, doorstep boundaries & right to silence"
  ),
  PUBLIC_STOP_ID(
    "Public Stops, ID Requests & Recording",
    "Public & Recording",
    "Asking if free to leave, ID rules & lawful public recording"
  ),
  WORKPLACE_HOUSING(
    "Workplace, Housing & Tenant Rights",
    "Work & Housing",
    "Notice periods, written records, safe conditions & anti-retaliation"
  ),
  MEDICAL_CONSUMER(
    "Medical Consent, Hospital & Consumer Rights",
    "Medical & Consumer",
    "Informed consent, itemized bills, patient advocate & refunds"
  ),
  YOUTH_SCHOOL_DIGITAL(
    "Youth, School & Phone Privacy Rights",
    "Youth & Digital",
    "Parent presence, school discipline fairness & device passcode privacy"
  )
}

data class CivicRightsScenarioGuide(
  val id: String = UUID.randomUUID().toString(),
  val scenarioType: CivicRightsScenarioType = CivicRightsScenarioType.TRAFFIC_STOP,
  val countryCode: String = "US",
  val countryName: String = "United States",
  val title: String = "",
  val summary: String = "",
  val calmSpokenScripts: List<String> = emptyList(),
  val protectiveActions: List<String> = emptyList(),
  val avoidActions: List<String> = emptyList(),
  val documentationChecklist: List<String> = emptyList(),
  val legalAidResource: String = "",
  val personalAttorneyNote: String = "",
  val isAiTailored: Boolean = false
)

data class EmergencyReadinessSnapshot(
  val scenarios: List<EmergencyScenario> = emptyList(),
  val drillLogs: List<DrillSessionLog> = emptyList(),
  val flashcards: List<EmergencyFlashcard> = emptyList(),
  val quizQuestions: List<EmergencyQuizQuestion> = emptyList(),
  val quizAttempts: List<QuizAttemptRecord> = emptyList(),
  val scheduleRules: List<DrillScheduleRule> = emptyList(),
  val supplies: List<EmergencySupplyItem> = emptyList(),
  val homeProfile: HomeSafetyProfile = HomeSafetyProfile(),
  val medicalCards: List<MemberMedicalCard> = emptyList(),
  val autoPushSuppliesToShopping: Boolean = true,
  val selectedCountryCode: String = "US",
  val selectedCountryName: String = "United States",
  val nationalEmergencyContacts: List<NationalEmergencyContact> = emptyList(),
  val savedCountryContacts: Map<String, List<NationalEmergencyContact>> = emptyMap(),
  val civicRightsGuides: List<CivicRightsScenarioGuide> = emptyList(),
  val personalLegalContactName: String = "",
  val personalLegalContactPhone: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class HouseholdReadinessSummary(
  val overallScore: Int = 0,
  val drillMuscleScore: Int = 0,
  val supplyKitScore: Int = 0,
  val homePlanScore: Int = 0,
  val readinessTier: MasteryTier = MasteryTier.NOVICE,
  val familyStreak: Int = 0,
  val totalDrillsRun: Int = 0,
  val overdueDrillsCount: Int = 0,
  val missingOrExpiredSuppliesCount: Int = 0,
  val dueFlashcardsCount: Int = 0,
  val nextScheduledRule: DrillScheduleRule? = null,
  val urgentAlertText: String = ""
)

data class ActiveLiveDrillState(
  val scenario: EmergencyScenario,
  val currentStepIndex: Int = 0,
  val stepRemainingSeconds: Int = 20,
  val totalElapsedSeconds: Int = 0,
  val isRunning: Boolean = true,
  val voiceCoachEnabled: Boolean = true,
  val kidFocusMode: Boolean = false,
  val isSurpriseDrill: Boolean = false,
  val participatingMemberIds: Set<String> = emptySet(),
  val completedStepIds: Set<String> = emptySet(),
  val isFinished: Boolean = false,
  val completionPointsAwarded: Int = 0,
  val completionSummaryText: String = ""
)

enum class EmergencyPosterType(val title: String, val subtitle: String) {
  SCENARIO_ACTION_POSTER(
    "Scenario Action Wall Poster",
    "Step-by-step illustrated emergency poster with kid roles & mastery stars"
  ),
  HOME_SHUTOFFS_AND_EXITS(
    "Home Shutoffs, Exits & Meeting Spots",
    "Fridge-ready map of water/gas/breaker valves, exits & rally points"
  ),
  MEDICAL_AND_ICE_FRIDGE_SHEET(
    "Emergency Contacts & Family Medical Card",
    "Emergency numbers, allergies, medications & doctor contacts"
  ),
  NATIONAL_SPEED_DIAL_POSTER(
    "National Emergency Speed-Dial Poster",
    "Bold country emergency hotlines, crisis lines & household ICE block"
  ),
  RIGHTS_WALLET_POCKET_CARD(
    "Know-Your-Rights Wallet Pocket Card",
    "Cut-and-fold pocket card with calm spoken scripts & core protections"
  ),
  RIGHTS_SCENARIO_SHEET(
    "Know-Your-Rights Scenario Sheet",
    "Full printable guide with calm scripts, protective actions & checklist"
  )
}

sealed interface EmergencyAiUiState {
  data object Idle : EmergencyAiUiState
  data class Loading(val prompt: String) : EmergencyAiUiState
  data class Preview(
    val scenario: EmergencyScenario,
    val flashcards: List<EmergencyFlashcard>,
    val quizQuestions: List<EmergencyQuizQuestion>,
    val suggestedSupplies: List<EmergencySupplyItem>
  ) : EmergencyAiUiState
  data class Error(val message: String, val lastPrompt: String) : EmergencyAiUiState
}

sealed interface NationalSafetyAiUiState {
  data object Idle : NationalSafetyAiUiState
  data class LoadingCountry(val countryQuery: String) : NationalSafetyAiUiState
  data class LoadingRights(val scenarioType: CivicRightsScenarioType, val countryName: String) : NationalSafetyAiUiState
  data class Error(val message: String) : NationalSafetyAiUiState
}

sealed interface EmergencyPosterUiState {
  data object Idle : EmergencyPosterUiState
  data class GeneratingArt(val scenarioId: String) : EmergencyPosterUiState
  data class Ready(val scenarioId: String, val imagePath: String) : EmergencyPosterUiState
  data class Error(val scenarioId: String, val message: String) : EmergencyPosterUiState
}
