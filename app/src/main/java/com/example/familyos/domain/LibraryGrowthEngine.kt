package com.example.familyos.domain

import com.example.familyos.model.ChoreActivityLog
import com.example.familyos.model.ChoreLogEntryType
import com.example.familyos.model.FocusPreset
import com.example.familyos.model.GrowthGoalStatus
import com.example.familyos.model.GrowthMilestoneStep
import com.example.familyos.model.LibraryBook
import com.example.familyos.model.LibraryGrowthSummaryMetrics
import com.example.familyos.model.PersonalGrowthGoal
import com.example.familyos.model.ReadingStatus
import com.example.familyos.model.StudyArea
import com.example.familyos.model.StudyAreaStatus
import com.example.familyos.model.StudyReflectionNote
import com.example.familyos.model.StudySessionLog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class FocusSessionCompletionResult(
    val sessionLog: StudySessionLog,
    val updatedBook: LibraryBook?,
    val updatedGoal: PersonalGrowthGoal?,
    val updatedStudyArea: StudyArea?,
    val pointsLedgerEntry: ChoreActivityLog
)

/**
 * Pure domain engine for the Home Library, Study Areas, and Family & Personal Development system.
 * Handles privacy-scoped visibility filtering, summary metrics calculation, overdue book detection,
 * focus timer completion + household points rewards, and growth goal milestone / habit tracking.
 */
object LibraryGrowthEngine {

    private fun isRecordVisibleToActor(
        isPrivate: Boolean,
        ownerMemberId: String,
        createdByUid: String,
        visibleToUids: List<String>,
        activeMemberId: String,
        actorUid: String,
        isAdmin: Boolean
    ): Boolean {
        if (!isPrivate) return true
        if (activeMemberId.isNotBlank() && (ownerMemberId == activeMemberId || ownerMemberId == "all")) {
            return true
        }
        if (actorUid.isNotBlank()) {
            if (createdByUid == actorUid || actorUid in visibleToUids) {
                return true
            }
        }
        if (isAdmin && createdByUid.isBlank() && visibleToUids.isEmpty() && ownerMemberId.isBlank()) {
            return true
        }
        return false
    }

    fun filterVisibleBooks(
        books: List<LibraryBook>,
        activeMemberId: String,
        actorUid: String = "",
        isAdmin: Boolean = false
    ): List<LibraryBook> = books.filter { book ->
        isRecordVisibleToActor(
            isPrivate = book.isPrivate,
            ownerMemberId = book.ownerMemberId.ifBlank { book.currentReaderMemberId },
            createdByUid = book.createdByUid,
            visibleToUids = book.visibleToUids,
            activeMemberId = activeMemberId,
            actorUid = actorUid,
            isAdmin = isAdmin
        )
    }

    fun filterVisibleGoals(
        goals: List<PersonalGrowthGoal>,
        activeMemberId: String,
        actorUid: String = "",
        isAdmin: Boolean = false
    ): List<PersonalGrowthGoal> = goals.filter { goal ->
        isRecordVisibleToActor(
            isPrivate = goal.isPrivate,
            ownerMemberId = goal.memberId,
            createdByUid = goal.createdByUid,
            visibleToUids = goal.visibleToUids,
            activeMemberId = activeMemberId,
            actorUid = actorUid,
            isAdmin = isAdmin
        )
    }

    fun filterVisibleSessions(
        sessions: List<StudySessionLog>,
        activeMemberId: String,
        actorUid: String = "",
        isAdmin: Boolean = false
    ): List<StudySessionLog> = sessions.filter { session ->
        isRecordVisibleToActor(
            isPrivate = session.isPrivate,
            ownerMemberId = session.memberId,
            createdByUid = session.createdByUid,
            visibleToUids = session.visibleToUids,
            activeMemberId = activeMemberId,
            actorUid = actorUid,
            isAdmin = isAdmin
        )
    }

    fun filterVisibleNotes(
        notes: List<StudyReflectionNote>,
        activeMemberId: String,
        actorUid: String = "",
        isAdmin: Boolean = false
    ): List<StudyReflectionNote> = notes.filter { note ->
        isRecordVisibleToActor(
            isPrivate = note.isPrivate,
            ownerMemberId = note.memberId,
            createdByUid = note.createdByUid,
            visibleToUids = note.visibleToUids,
            activeMemberId = activeMemberId,
            actorUid = actorUid,
            isAdmin = isAdmin
        )
    }

    fun findOverdueLentBooks(
        books: List<LibraryBook>,
        todayEpochDay: Long
    ): List<LibraryBook> = books.filter { book ->
        book.isLentOut && book.dueDateEpochDay != null && book.dueDateEpochDay < todayEpochDay
    }

    fun computeSummaryMetrics(
        books: List<LibraryBook>,
        studyAreas: List<StudyArea>,
        goals: List<PersonalGrowthGoal>,
        sessions: List<StudySessionLog>,
        notes: List<StudyReflectionNote>,
        todayEpochDay: Long
    ): LibraryGrowthSummaryMetrics {
        val weekStartEpochDay = todayEpochDay - 6L
        val recentSessions = sessions.filter { it.sessionEpochDay >= weekStartEpochDay }
        val overdueBooks = findOverdueLentBooks(books, todayEpochDay)

        val sessionMinutesThisWeek = recentSessions.sumOf { it.durationMinutes.coerceAtLeast(0) }
        val goalLoggedMinutesThisWeek = goals.sumOf { it.loggedMinutesThisWeek.coerceAtLeast(0) }
        val effectiveWeeklyStudyMinutes = maxOf(sessionMinutesThisWeek, goalLoggedMinutesThisWeek)

        return LibraryGrowthSummaryMetrics(
            totalBooksCount = books.size,
            activeReadingCount = books.count { it.readingStatus == ReadingStatus.READING },
            completedBooksCount = books.count { it.readingStatus == ReadingStatus.COMPLETED },
            lentOutBooksCount = books.count { it.isLentOut },
            overdueLentBooksCount = overdueBooks.size,
            totalStudyAreasCount = studyAreas.size,
            readyStudyAreasCount = studyAreas.count {
                it.status == StudyAreaStatus.AVAILABLE || it.status == StudyAreaStatus.IN_FOCUS_SESSION
            },
            activeGrowthGoalsCount = goals.count { it.status == GrowthGoalStatus.ACTIVE },
            completedMilestonesCount = goals.sumOf { it.completedMilestonesCount },
            weeklyStudyMinutesTotal = effectiveWeeklyStudyMinutes,
            weeklyPagesReadTotal = recentSessions.sumOf { it.pagesRead.coerceAtLeast(0) },
            topStreakDays = goals.maxOfOrNull { it.streakDays } ?: 0,
            studyPointsEarnedTotal = sessions.sumOf { it.pointsAwarded.coerceAtLeast(0) },
            totalReflectionNotesCount = notes.size
        )
    }

    fun incrementReadingPages(
        book: LibraryBook,
        pagesDelta: Int,
        readerMemberId: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): LibraryBook {
        val safeTotal = book.totalPages.coerceAtLeast(1)
        val nextPage = (book.currentPage + pagesDelta).coerceIn(0, safeTotal)
        val nextStatus = when {
            nextPage >= safeTotal -> ReadingStatus.COMPLETED
            nextPage > 0 && book.readingStatus == ReadingStatus.TO_READ -> ReadingStatus.READING
            else -> book.readingStatus
        }
        return book.copy(
            currentPage = nextPage,
            readingStatus = nextStatus,
            currentReaderMemberId = readerMemberId.ifBlank { book.currentReaderMemberId },
            updatedAtEpochMillis = nowMillis
        )
    }

    fun lendBook(
        book: LibraryBook,
        borrowerName: String,
        borrowedDateEpochDay: Long,
        dueDateEpochDay: Long?,
        nowMillis: Long = System.currentTimeMillis()
    ): LibraryBook = book.copy(
        borrowerName = borrowerName.trim(),
        borrowedDateEpochDay = borrowedDateEpochDay,
        dueDateEpochDay = dueDateEpochDay,
        updatedAtEpochMillis = nowMillis
    )

    fun returnLentBook(
        book: LibraryBook,
        nowMillis: Long = System.currentTimeMillis()
    ): LibraryBook = book.copy(
        borrowerName = "",
        borrowedDateEpochDay = null,
        dueDateEpochDay = null,
        updatedAtEpochMillis = nowMillis
    )

    fun toggleGoalMilestone(
        goal: PersonalGrowthGoal,
        milestoneId: String,
        todayEpochDay: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): PersonalGrowthGoal {
        val updatedMilestones: List<GrowthMilestoneStep> = goal.milestones.map { step ->
            if (step.id == milestoneId) {
                val nextCompleted = !step.isCompleted
                step.copy(
                    isCompleted = nextCompleted,
                    completedAtEpochDay = if (nextCompleted) todayEpochDay else null
                )
            } else {
                step
            }
        }
        val allDone = updatedMilestones.isNotEmpty() && updatedMilestones.all { it.isCompleted }
        return goal.copy(
            milestones = updatedMilestones,
            status = if (allDone) GrowthGoalStatus.COMPLETED else GrowthGoalStatus.ACTIVE,
            lastCompletedEpochDay = todayEpochDay,
            updatedAtEpochMillis = nowMillis
        )
    }

    fun logDailyGoalHabit(
        goal: PersonalGrowthGoal,
        durationMinutes: Int = 20,
        todayEpochDay: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): PersonalGrowthGoal {
        val safeMinutes = durationMinutes.coerceIn(5, 240)
        val alreadyLoggedToday = goal.lastCompletedEpochDay == todayEpochDay
        val nextStreak = when {
            alreadyLoggedToday -> goal.streakDays.coerceAtLeast(1)
            goal.lastCompletedEpochDay == todayEpochDay - 1L -> goal.streakDays + 1
            else -> (goal.streakDays + 1).coerceAtLeast(1)
        }
        return goal.copy(
            loggedMinutesThisWeek = goal.loggedMinutesThisWeek + safeMinutes,
            totalLoggedMinutes = goal.totalLoggedMinutes + safeMinutes,
            streakDays = nextStreak,
            lastCompletedEpochDay = todayEpochDay,
            updatedAtEpochMillis = nowMillis
        )
    }

    fun completeFocusSession(
        memberId: String,
        memberName: String,
        preset: FocusPreset,
        customDurationMinutes: Int = preset.durationMinutes,
        sessionTitle: String,
        pagesRead: Int = 0,
        focusRating: Int = 5,
        takeawayNote: String = "",
        isPrivate: Boolean = false,
        studyArea: StudyArea? = null,
        linkedBook: LibraryBook? = null,
        linkedGoal: PersonalGrowthGoal? = null,
        todayEpochDay: Long,
        todayDateString: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
        startTimeLabel: String = SimpleDateFormat("HH:mm", Locale.US).format(Date()),
        actorUid: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): FocusSessionCompletionResult {
        val duration = customDurationMinutes.coerceIn(5, 240)
        val safePages = pagesRead.coerceIn(0, 500)
        val basePoints = preset.rewardPoints
        val pageBonus = if (safePages >= 20) 5 else if (safePages >= 10) 2 else 0
        val totalPoints = (basePoints + pageBonus).coerceIn(5, 60)

        val resolvedTitle = sessionTitle.trim().ifBlank {
            when {
                linkedBook != null -> "Reading: ${linkedBook.title}"
                linkedGoal != null -> "Focus: ${linkedGoal.title}"
                studyArea != null -> "${preset.displayName} at ${studyArea.name}"
                else -> preset.displayName
            }
        }

        val visibleUids = if (isPrivate && actorUid.isNotBlank()) listOf(actorUid) else emptyList()

        val sessionLog = StudySessionLog(
            id = "session_${UUID.randomUUID().toString().take(8)}",
            memberId = memberId,
            studyAreaId = studyArea?.id.orEmpty(),
            bookId = linkedBook?.id.orEmpty(),
            growthGoalId = linkedGoal?.id.orEmpty(),
            title = resolvedTitle,
            durationMinutes = duration,
            pagesRead = safePages,
            focusRating = focusRating.coerceIn(1, 5),
            pointsAwarded = totalPoints,
            sessionEpochDay = todayEpochDay,
            startTimeLabel = startTimeLabel,
            takeawayNote = takeawayNote.trim(),
            isPrivate = isPrivate,
            createdByUid = actorUid,
            visibleToUids = visibleUids,
            updatedAtEpochMillis = nowMillis
        )

        val updatedBook = if (linkedBook != null && safePages > 0) {
            incrementReadingPages(
                book = linkedBook,
                pagesDelta = safePages,
                readerMemberId = memberId,
                nowMillis = nowMillis
            )
        } else {
            null
        }

        val updatedGoal = linkedGoal?.let { goal ->
            logDailyGoalHabit(
                goal = goal,
                durationMinutes = duration,
                todayEpochDay = todayEpochDay,
                nowMillis = nowMillis
            )
        }

        val updatedArea = studyArea?.copy(
            status = StudyAreaStatus.AVAILABLE,
            assignedMemberId = memberId,
            currentSessionTopic = resolvedTitle,
            updatedAtEpochMillis = nowMillis
        )

        val pointsLedgerEntry = ChoreActivityLog(
            id = "log_study_${UUID.randomUUID().toString().take(8)}",
            choreId = sessionLog.id,
            rewardId = "",
            memberId = memberId,
            memberName = memberName.ifBlank { "Family Member" },
            entryType = ChoreLogEntryType.BONUS_POINTS,
            title = "Study Milestone: $resolvedTitle (${duration}m)",
            pointsDelta = totalPoints,
            dateString = todayDateString,
            timestampMillis = nowMillis,
            approvedByName = "Library & Growth Mentor"
        )

        return FocusSessionCompletionResult(
            sessionLog = sessionLog,
            updatedBook = updatedBook,
            updatedGoal = updatedGoal,
            updatedStudyArea = updatedArea,
            pointsLedgerEntry = pointsLedgerEntry
        )
    }
}
