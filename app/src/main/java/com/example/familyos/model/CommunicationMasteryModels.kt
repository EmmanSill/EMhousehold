package com.example.familyos.model

import java.util.UUID

enum class CommunicationPillar(
  val title: String,
  val shortLabel: String,
  val subtitle: String
) {
  ARTICULATION_STORYTELLING(
    "Articulation & Storytelling",
    "Articulation",
    "Speak clearly, drop filler words & hold attention"
  ),
  LISTENING_EMPATHY(
    "Active Listening & Social Cues",
    "Listening",
    "Deep presence, reading emotion & making people feel heard"
  ),
  RESPECT_BOUNDARIES(
    "Respect, Boundaries & Calm Authority",
    "Respect",
    "Firm kindness, poised posture & quiet self-respect"
  ),
  ETHICAL_LEADERSHIP(
    "Ethical Leadership & Influence",
    "Leadership",
    "Lead by example, unite teams & inspire dignity"
  ),
  SOCIAL_PSYCHOLOGY(
    "Practical Social Psychology",
    "Psychology",
    "Ethical rapport, trust-building & persuasive framing"
  ),
  CONFLICT_NEGOTIATION(
    "Conflict, Negotiation & Tough Talks",
    "Tough Talks",
    "De-escalate heat, negotiate win-win & stay composed"
  )
}

enum class CommunicationAgeTier(
  val label: String,
  val shortLabel: String,
  val focusSummary: String
) {
  EXPLORERS(
    "Explorers (6–11)",
    "Kids",
    "Clear voice, eye contact, kind boundaries & listening"
  ),
  AMBASSADORS(
    "Ambassadors (12–17)",
    "Teens",
    "Social poise, peer respect, confidence & persuasion"
  ),
  LEADERS_ADULTS(
    "Leaders & Adults",
    "Adults",
    "Executive clarity, ethical influence & calm authority"
  )
}

enum class PsychologyCategory(val label: String) {
  RAPPORT_WARMTH("Rapport & Warmth"),
  CALM_AUTHORITY("Calm Authority"),
  ETHICAL_INFLUENCE("Ethical Persuasion"),
  DE_ESCALATION("De-Escalation")
}

enum class CommunicationWorkspaceSection(val label: String) {
  STUDIO("Studio"),
  ACADEMY("Academy"),
  PSYCHOLOGY("Psychology"),
  AI_COACH("AI Coach"),
  TALK_PLANNER("Talk Planner"),
  FAMILY_PRINT("Family & Print")
}

enum class RewriteTone(val label: String, val badge: String) {
  WARM_CLEAR("Warm & Clear", "Friendly Clarity"),
  CALM_AUTHORITY("Calm Authority", "Command Respect"),
  EXECUTIVE_CONCISE("Executive Concise", "Sharp & Brief"),
  DE_ESCALATING_EMPATHY("De-Escalating Empathy", "Lower Tension")
}

enum class TableTalkMode(val label: String, val durationSeconds: Int) {
  DINNER_SPARK("Dinner Spark", 90),
  MINI_DEBATE("60s Mini-Debate", 60),
  LISTENING_RELAY("Listening Relay", 90)
}

enum class CommunicationPrintSheetType(
  val title: String,
  val subtitle: String
) {
  FAMILY_ETIQUETTE_CHARTER(
    "Family Respect & Etiquette Charter",
    "Greeting poise, table warmth, listening habits & dignity rules"
  ),
  ARTICULATION_POWER_SHEET(
    "Articulation & Power-Phrasing Sheet",
    "Strong-vs-weak phrase swaps, pause rhythm & 3-beat storytelling"
  ),
  PSYCHOLOGY_QUICK_DECK(
    "Ethical Social Psychology Quick-Guide",
    "12 trust-building rapport, respect & influence principles"
  ),
  CONFLICT_DEESCALATION_POSTER(
    "Calm Conflict & Tough-Talk Fridge Guide",
    "5-step reset script when emotions rise at home or outside"
  )
}

data class PhrasingSwap(
  val weakPhrase: String = "",
  val strongPhrase: String = "",
  val whyItLandsBetter: String = ""
)

data class CommunicationScenarioChoice(
  val label: String = "",
  val feedback: String = "",
  val isRecommended: Boolean = false
)

data class CommunicationQuizQuestion(
  val question: String = "",
  val options: List<String> = emptyList(),
  val correctIndex: Int = 0,
  val explanation: String = ""
)

data class CommunicationLessonModule(
  val id: String = "comm_lesson_${UUID.randomUUID().toString().take(8)}",
  val pillar: CommunicationPillar = CommunicationPillar.ARTICULATION_STORYTELLING,
  val ageTier: CommunicationAgeTier = CommunicationAgeTier.LEADERS_ADULTS,
  val title: String = "",
  val subtitle: String = "",
  val estimatedMinutes: Int = 5,
  val coreConcept: String = "",
  val keyPrinciples: List<String> = emptyList(),
  val phrasingSwaps: List<PhrasingSwap> = emptyList(),
  val scenarioPrompt: String = "",
  val scenarioChoices: List<CommunicationScenarioChoice> = emptyList(),
  val tryTodayAction: String = "",
  val quizQuestions: List<CommunicationQuizQuestion> = emptyList(),
  val isAiGenerated: Boolean = false
)

data class PsychologyTechniqueCard(
  val id: String = "",
  val title: String = "",
  val principleName: String = "",
  val category: PsychologyCategory = PsychologyCategory.RAPPORT_WARMTH,
  val summary: String = "",
  val whyBrainResponds: String = "",
  val exactPhrasing: String = "",
  val microChallenge: String = "",
  val ethicalGuardrail: String = "",
  val recommendedTiers: List<CommunicationAgeTier> = CommunicationAgeTier.entries
)

data class ArticulationDrill(
  val id: String = "",
  val title: String = "",
  val focusTag: String = "",
  val durationSeconds: Int = 45,
  val ageTier: CommunicationAgeTier = CommunicationAgeTier.LEADERS_ADULTS,
  val prompt: String = "",
  val coachingCues: List<String> = emptyList(),
  val spokenCueText: String = "",
  val wordUpgradePairs: List<PhrasingSwap> = emptyList()
)

data class RhetoricFlashcard(
  val id: String = "",
  val pillar: CommunicationPillar = CommunicationPillar.ARTICULATION_STORYTELLING,
  val ageTier: CommunicationAgeTier = CommunicationAgeTier.LEADERS_ADULTS,
  val frontPrompt: String = "",
  val backAnswer: String = "",
  val realWorldExample: String = ""
)

data class TableTalkPromptCard(
  val id: String = "",
  val mode: TableTalkMode = TableTalkMode.DINNER_SPARK,
  val title: String = "",
  val prompt: String = "",
  val followUpQuestion: String = "",
  val skillFocus: String = "",
  val durationSeconds: Int = 60
)

data class RoleplayScenarioPreset(
  val id: String = "",
  val title: String = "",
  val counterpartRole: String = "",
  val ageTier: CommunicationAgeTier = CommunicationAgeTier.LEADERS_ADULTS,
  val pillar: CommunicationPillar = CommunicationPillar.RESPECT_BOUNDARIES,
  val openingCounterpartLine: String = "",
  val coachingGoal: String = ""
)

data class RoleplayTurn(
  val id: String = UUID.randomUUID().toString().take(8),
  val isUser: Boolean = true,
  val text: String = "",
  val timestampMillis: Long = System.currentTimeMillis()
)

data class RoleplayRubricScore(
  val clarityScore: Int = 0,
  val empathyScore: Int = 0,
  val respectAuthorityScore: Int = 0,
  val listeningScore: Int = 0,
  val ethicalInfluenceScore: Int = 0,
  val overallScore: Int = 0,
  val strengths: List<String> = emptyList(),
  val sayThisInstead: List<PhrasingSwap> = emptyList(),
  val summaryFeedback: String = ""
)

data class RoleplaySessionRecord(
  val id: String = "rp_${UUID.randomUUID().toString().take(8)}",
  val scenarioTitle: String = "",
  val counterpartRole: String = "",
  val memberId: String = "",
  val memberName: String = "",
  val overallScore: Int = 0,
  val summaryFeedback: String = "",
  val timestampMillis: Long = System.currentTimeMillis()
)

data class RewriteVariation(
  val tone: RewriteTone = RewriteTone.WARM_CLEAR,
  val rewrittenText: String = "",
  val psychologyNote: String = ""
)

data class SavedPhraseRewrite(
  val id: String = "rw_${UUID.randomUUID().toString().take(8)}",
  val originalDraft: String = "",
  val goalLabel: String = "",
  val chosenTone: RewriteTone = RewriteTone.WARM_CLEAR,
  val rewrittenText: String = "",
  val psychologyNote: String = "",
  val createdAtMillis: Long = System.currentTimeMillis()
)

data class ToughConversationPlan(
  val id: String = "talk_${UUID.randomUUID().toString().take(8)}",
  val contactId: String = "",
  val contactName: String = "",
  val contactSource: String = "CUSTOM", // "PERSON", "EXTERNAL", "CUSTOM"
  val contactContextSummary: String = "",
  val goalTitle: String = "",
  val groundedIntent: String = "",
  val respectfulOpening: String = "",
  val clearTruth: String = "",
  val boundaryOrProposal: String = "",
  val deEscalationLine: String = "",
  val notes: String = "",
  val isCompleted: Boolean = false,
  val completedAtMillis: Long = 0L,
  val outcomeReflection: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class TableTalkHistoryEntry(
  val id: String = "tt_${UUID.randomUUID().toString().take(8)}",
  val promptTitle: String = "",
  val mode: TableTalkMode = TableTalkMode.DINNER_SPARK,
  val participantsSummary: String = "",
  val highlightNote: String = "",
  val dateString: String = "",
  val timestampMillis: Long = System.currentTimeMillis()
)

data class MemberCommunicationProgress(
  val memberId: String = "",
  val memberName: String = "",
  val preferredAgeTier: CommunicationAgeTier = CommunicationAgeTier.LEADERS_ADULTS,
  val completedLessonIds: List<String> = emptyList(),
  val completedDrillIds: List<String> = emptyList(),
  val quizBestScores: Map<String, Int> = emptyMap(),
  val acceptedPsychCardIds: List<String> = emptyList(),
  val masteredPsychCardIds: List<String> = emptyList(),
  val psychReflections: Map<String, String> = emptyMap(),
  val xpPoints: Int = 0,
  val streakDays: Int = 0,
  val lastPracticeEpochDay: Long = 0L,
  val roleplaySessionsCompleted: Int = 0,
  val tableTalkRoundsCompleted: Int = 0
)

data class CommunicationMasterySnapshot(
  val memberProgress: List<MemberCommunicationProgress> = emptyList(),
  val toughPlans: List<ToughConversationPlan> = emptyList(),
  val customAiLessons: List<CommunicationLessonModule> = emptyList(),
  val roleplayHistory: List<RoleplaySessionRecord> = emptyList(),
  val savedRewrites: List<SavedPhraseRewrite> = emptyList(),
  val tableTalkHistory: List<TableTalkHistoryEntry> = emptyList(),
  val familyCommunicationMotto: String = "Speak with clarity, listen with respect, lead with integrity.",
  val printArtPaths: Map<String, String> = emptyMap(),
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class CommunicationMasteryOverview(
  val householdMasteryPercent: Int = 0,
  val tierLabel: String = "Observant Listener",
  val totalLessonsCompleted: Int = 0,
  val totalDrillsCompleted: Int = 0,
  val totalPsychMastered: Int = 0,
  val totalRoleplays: Int = 0,
  val completedToughTalks: Int = 0,
  val activeStreakDays: Int = 0,
  val topMemberName: String = "",
  val topMemberXp: Int = 0
)
