package com.example.familyos.model

enum class BookCategory(val displayName: String) {
    FICTION("Fiction & Literature"),
    PERSONAL_GROWTH("Personal Growth & Mindset"),
    SCIENCE_TECH("Science & Technology"),
    HISTORY_BIOGRAPHY("History & Biography"),
    PARENTING_FAMILY("Parenting & Family"),
    KIDS_YOUTH("Kids & Youth Reading"),
    COOKING_HOME("Cooking & Home Arts"),
    ACADEMIC_REFERENCE("Academic & Reference")
}

enum class BookFormat(val displayName: String) {
    HARDCOVER("Hardcover"),
    PAPERBACK("Paperback"),
    EBOOK("eBook"),
    AUDIOBOOK("Audiobook"),
    WORKBOOK("Workbook")
}

enum class ReadingStatus(val displayName: String) {
    TO_READ("To Read"),
    READING("Reading Now"),
    COMPLETED("Completed"),
    PAUSED("On Hold"),
    REFERENCE("Reference Shelf")
}

enum class StudyEnvironmentType(val displayName: String) {
    DEEP_FOCUS_DESK("Deep Focus Desk"),
    READING_NOOK("Cozy Reading Nook"),
    SHARED_STUDY_TABLE("Shared Study Table"),
    KIDS_HOMEWORK_STATION("Kids Homework Station"),
    CREATIVE_STUDIO("Creative & Maker Studio")
}

enum class StudyAreaStatus(val displayName: String) {
    AVAILABLE("Available"),
    IN_FOCUS_SESSION("In Focus Session"),
    RESERVED("Reserved"),
    NEEDS_TIDYING("Needs Tidying")
}

enum class GrowthPillar(val displayName: String) {
    INTELLECTUAL("Intellectual & Reading"),
    CAREER_SKILLS("Career & Technical Skills"),
    CREATIVE_ARTS("Creative & Musical Arts"),
    WELLNESS_MINDSET("Mindfulness & Emotional Growth"),
    FAMILY_LEADERSHIP("Family & Communication"),
    ACADEMIC_MASTERY("Academic & Language Mastery")
}

enum class GrowthGoalStatus(val displayName: String) {
    ACTIVE("Active"),
    COMPLETED("Completed"),
    PAUSED("Paused")
}

enum class HabitCadence(val displayName: String) {
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    THREE_PER_WEEK("3x / Week"),
    WEEKEND("Weekends")
}

enum class StudyNoteType(val displayName: String) {
    BOOK_HIGHLIGHT("Book Highlight"),
    STUDY_SUMMARY("Study Summary"),
    PERSONAL_REFLECTION("Personal Reflection"),
    ACTION_TAKEAWAY("Action Takeaway")
}

enum class FocusPreset(val displayName: String, val durationMinutes: Int, val rewardPoints: Int) {
    QUICK_REVIEW_15("Quick Review (15m)", 15, 5),
    POMODORO_25("Pomodoro Focus (25m)", 25, 10),
    DEEP_WORK_45("Deep Work Block (45m)", 45, 20),
    DEEP_WORK_50("Deep Work Block (50m)", 50, 20),
    EXTENDED_STUDY_60("Mastery Session (60m)", 60, 25)
}

data class LibraryBook(
    val id: String = "",
    val title: String = "",
    val author: String = "",
    val isbn: String = "",
    val category: BookCategory = BookCategory.PERSONAL_GROWTH,
    val format: BookFormat = BookFormat.PAPERBACK,
    val shelfLocation: String = "Living Room Main Bookcase",
    val studyAreaId: String = "",
    val totalPages: Int = 250,
    val currentPage: Int = 0,
    val readingStatus: ReadingStatus = ReadingStatus.TO_READ,
    val ownerMemberId: String = "all",
    val currentReaderMemberId: String = "",
    val borrowerName: String = "",
    val borrowedDateEpochDay: Long? = null,
    val dueDateEpochDay: Long? = null,
    val rating: Int = 0,
    val keyTakeaway: String = "",
    val tags: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val isPrivate: Boolean = false,
    val coverImagePath: String = "",
    val createdByUid: String = "",
    val visibleToUids: List<String> = emptyList(),
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
) {
    val progressPercent: Int
        get() = if (totalPages <= 0) 0 else ((currentPage.toFloat() / totalPages.toFloat()) * 100f).toInt().coerceIn(0, 100)

    val isLentOut: Boolean
        get() = borrowerName.isNotBlank()
}

data class StudyEquipmentItem(
    val id: String = "",
    val label: String = "",
    val isReady: Boolean = true
)

data class StudyArea(
    val id: String = "",
    val name: String = "",
    val roomLocation: String = "",
    val environmentType: StudyEnvironmentType = StudyEnvironmentType.DEEP_FOCUS_DESK,
    val status: StudyAreaStatus = StudyAreaStatus.AVAILABLE,
    val capacity: Int = 1,
    val noiseLevelLabel: String = "Silent Zone",
    val lightingProfile: String = "Warm Task Lamp + Natural Window",
    val equipmentChecklist: List<StudyEquipmentItem> = emptyList(),
    val assignedMemberId: String = "",
    val currentSessionTopic: String = "",
    val quietHoursSchedule: String = "19:00 - 21:30 Daily",
    val nextScheduledBlockEpochMillis: Long? = null,
    val readinessScore: Int = 100,
    val notes: String = "",
    val heroPhotoPath: String = "",
    val setupPhotoPaths: List<String> = emptyList(),
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
)

data class GrowthMilestoneStep(
    val id: String = "",
    val title: String = "",
    val isCompleted: Boolean = false,
    val completedAtEpochDay: Long? = null
)

data class PersonalGrowthGoal(
    val id: String = "",
    val memberId: String = "",
    val title: String = "",
    val pillar: GrowthPillar = GrowthPillar.INTELLECTUAL,
    val status: GrowthGoalStatus = GrowthGoalStatus.ACTIVE,
    val targetSkillOrOutcome: String = "",
    val linkedBookId: String = "",
    val preferredStudyAreaId: String = "",
    val habitPrompt: String = "",
    val habitCadence: HabitCadence = HabitCadence.DAILY,
    val targetMinutesPerWeek: Int = 180,
    val loggedMinutesThisWeek: Int = 0,
    val totalLoggedMinutes: Int = 0,
    val streakDays: Int = 0,
    val lastCompletedEpochDay: Long? = null,
    val targetDateEpochDay: Long? = null,
    val rewardPointsOnCompletion: Int = 25,
    val milestones: List<GrowthMilestoneStep> = emptyList(),
    val reflectionSummary: String = "",
    val isPrivate: Boolean = false,
    val createdByUid: String = "",
    val visibleToUids: List<String> = emptyList(),
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
) {
    val completedMilestonesCount: Int
        get() = milestones.count { it.isCompleted }

    val milestoneProgressFraction: Float
        get() = if (milestones.isEmpty()) {
            if (targetMinutesPerWeek <= 0) 0f else (loggedMinutesThisWeek.toFloat() / targetMinutesPerWeek.toFloat()).coerceIn(0f, 1f)
        } else {
            (completedMilestonesCount.toFloat() / milestones.size.toFloat()).coerceIn(0f, 1f)
        }
}

data class StudySessionLog(
    val id: String = "",
    val memberId: String = "",
    val studyAreaId: String = "",
    val bookId: String = "",
    val growthGoalId: String = "",
    val title: String = "",
    val durationMinutes: Int = 25,
    val pagesRead: Int = 0,
    val focusRating: Int = 5,
    val pointsAwarded: Int = 10,
    val sessionEpochDay: Long = 0L,
    val startTimeLabel: String = "19:30",
    val takeawayNote: String = "",
    val isPrivate: Boolean = false,
    val createdByUid: String = "",
    val visibleToUids: List<String> = emptyList(),
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
)

data class StudyReflectionNote(
    val id: String = "",
    val memberId: String = "",
    val bookId: String = "",
    val growthGoalId: String = "",
    val noteType: StudyNoteType = StudyNoteType.BOOK_HIGHLIGHT,
    val title: String = "",
    val quoteOrHighlight: String = "",
    val pageReference: String = "",
    val reflectionBody: String = "",
    val actionItem: String = "",
    val tags: List<String> = emptyList(),
    val isPinned: Boolean = false,
    val isPrivate: Boolean = false,
    val attachmentImagePath: String = "",
    val attachmentCaption: String = "",
    val isAiGeneratedVisual: Boolean = false,
    val createdByUid: String = "",
    val visibleToUids: List<String> = emptyList(),
    val createdAtEpochDay: Long = 0L,
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
)

data class LibraryGrowthSummaryMetrics(
    val totalBooksCount: Int = 0,
    val activeReadingCount: Int = 0,
    val completedBooksCount: Int = 0,
    val lentOutBooksCount: Int = 0,
    val overdueLentBooksCount: Int = 0,
    val totalStudyAreasCount: Int = 0,
    val readyStudyAreasCount: Int = 0,
    val activeGrowthGoalsCount: Int = 0,
    val completedMilestonesCount: Int = 0,
    val weeklyStudyMinutesTotal: Int = 0,
    val weeklyPagesReadTotal: Int = 0,
    val topStreakDays: Int = 0,
    val studyPointsEarnedTotal: Int = 0,
    val totalReflectionNotesCount: Int = 0
)

data class AiLibraryBookRecommendation(
    val recommendedTitle: String = "",
    val author: String = "",
    val category: String = "",
    val targetMemberName: String = "",
    val whyItFits: String = "",
    val suggestedStudyAreaName: String = "",
    val dailyReadingHabitMinutes: Int = 20,
    val keySkillUnlocked: String = ""
)

data class AiPersonalStudyPlan(
    val planTitle: String = "",
    val focusPillar: String = "",
    val weeklyTargetMinutes: Int = 150,
    val recommendedStudyArea: String = "",
    val dailyHabitPrompt: String = "",
    val suggestedBookTitle: String = "",
    val milestones: List<String> = emptyList(),
    val reflectionQuestion: String = "",
    val mentorEncouragement: String = ""
)

enum class VisualDiagramStyle(val displayName: String, val shortLabel: String, val promptHint: String) {
    CONCEPT_MAP(
        "Concept Mind Map",
        "Mind Map",
        "clean visual concept mind map with central theme, branching color-coded clusters, and crisp visual icons"
    ),
    LABELED_DIAGRAM(
        "Illustrated Concept Diagram",
        "Diagram",
        "clear educational textbook-style illustrated diagram showing parts, relationships, and flow arrows"
    ),
    VISUAL_FLASHCARD(
        "Illustrated Memory Flashcard",
        "Flashcard",
        "memorable editorial flashcard illustration using visual metaphors to make the core concept unforgettable"
    ),
    STEP_INFOGRAPHIC(
        "Step-by-Step Visual Board",
        "Step Flow",
        "numbered 4-panel visual infographic showing progression from step 1 to step 4 with clean icons"
    )
}

data class VisualStudyCard(
    val id: String = "",
    val title: String = "",
    val topic: String = "",
    val diagramStyle: VisualDiagramStyle = VisualDiagramStyle.CONCEPT_MAP,
    val linkedBookId: String = "",
    val linkedNoteId: String = "",
    val imagePath: String = "",
    val keyTakeaway: String = "",
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)

data class LibraryVisualVault(
    val bookCovers: Map<String, String> = emptyMap(),
    val studyAreaHeroPhotos: Map<String, String> = emptyMap(),
    val studyAreaGalleryPhotos: Map<String, List<String>> = emptyMap(),
    val noteAttachmentPhotos: Map<String, String> = emptyMap(),
    val noteAttachmentCaptions: Map<String, String> = emptyMap(),
    val noteIsAiVisual: Map<String, Boolean> = emptyMap(),
    val visualStudyCards: List<VisualStudyCard> = emptyList()
)

sealed interface VisualStudyAiUiState {
    data object Idle : VisualStudyAiUiState
    data class Loading(val topic: String, val style: VisualDiagramStyle) : VisualStudyAiUiState
    data class Success(val card: VisualStudyCard) : VisualStudyAiUiState
    data class Error(val message: String) : VisualStudyAiUiState
}
