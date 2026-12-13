package com.example.familyos.ui.delegates

import android.app.Application
import android.net.Uri
import com.example.familyos.data.remote.HouseholdWorkspaceSyncRepository
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.domain.AiLibraryGrowthMentorEngine
import com.example.familyos.domain.LibraryGrowthEngine
import com.example.familyos.domain.LibraryVisualAiService
import com.example.familyos.domain.LibraryVisualMediaStore
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.AiLibraryBookRecommendation
import com.example.familyos.model.AiPersonalStudyPlan
import com.example.familyos.model.AuthSessionState
import com.example.familyos.model.CalendarEventCategory
import com.example.familyos.model.FamilyCalendarEvent
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FocusPreset
import com.example.familyos.model.GrowthPillar
import com.example.familyos.model.LibraryBook
import com.example.familyos.model.LibraryGrowthSummaryMetrics
import com.example.familyos.model.LibraryVisualVault
import com.example.familyos.model.PersonalGrowthGoal
import com.example.familyos.model.StudyArea
import com.example.familyos.model.StudyNoteType
import com.example.familyos.model.StudyReflectionNote
import com.example.familyos.model.StudySessionLog
import com.example.familyos.model.VisualDiagramStyle
import com.example.familyos.model.VisualStudyAiUiState
import com.example.familyos.model.VisualStudyCard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Modular state-holder delegate for the Home Library, Study Areas, and Family & Personal Development Space.
 * Handles privacy-scoped visibility flows, focus timer completion with household points awards,
 * calendar scheduling for study blocks, and Firebase AI Logic book/study-plan mentorship.
 */
class LibraryGrowthStateDelegate(
    private val application: Application,
    private val scope: CoroutineScope,
    private val repository: MealPlanningRepository,
    private val workspaceSyncRepo: HouseholdWorkspaceSyncRepository,
    private val authSessionState: StateFlow<AuthSessionState>,
    private val activePersonId: StateFlow<String>,
    private val familyMembers: StateFlow<List<FamilyMember>>,
    private val householdName: StateFlow<String>,
    private val currentActorAttribution: () -> Triple<String, String, String>,
    private val onScheduleCalendarEvent: (FamilyCalendarEvent) -> Unit,
    private val showBanner: (String) -> Unit,
    private val launchCloudSync: (
        clearQueueEntities: List<Pair<String, String>>,
        activityCategory: ActivityCategory?,
        activityAction: ActivityAction,
        activitySummary: String?,
        activityDeepLink: String?,
        block: suspend (householdId: String, memberUids: List<String>) -> Unit
    ) -> Unit
) {
    private val todayEpochDay: Long
        get() = System.currentTimeMillis() / 86_400_000L

    private val visualMediaStore = LibraryVisualMediaStore(application)
    private val _visualVault = MutableStateFlow(visualMediaStore.loadVaultSync())

    val visualStudyCards: StateFlow<List<VisualStudyCard>> =
        _visualVault
            .map { it.visualStudyCards.sortedByDescending { c -> c.createdAtEpochMillis } }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000), _visualVault.value.visualStudyCards)

    private val _visualStudyAiState = MutableStateFlow<VisualStudyAiUiState>(VisualStudyAiUiState.Idle)
    val visualStudyAiState: StateFlow<VisualStudyAiUiState> = _visualStudyAiState.asStateFlow()

    val libraryBooks: StateFlow<List<LibraryBook>> =
        combine(repository.allLibraryBooks, activePersonId, authSessionState, _visualVault) { books, memberId, auth, vault ->
            val uid = (auth as? AuthSessionState.SignedIn)?.uid.orEmpty()
            LibraryGrowthEngine.filterVisibleBooks(books, memberId, uid, isAdmin = false).map { book ->
                val savedCover = vault.bookCovers[book.id].orEmpty()
                if (savedCover.isNotBlank()) book.copy(coverImagePath = savedCover) else book
            }
        }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studyAreas: StateFlow<List<StudyArea>> =
        combine(repository.allStudyAreas, _visualVault) { areas, vault ->
            areas.map { area ->
                val hero = vault.studyAreaHeroPhotos[area.id].orEmpty()
                val gallery = vault.studyAreaGalleryPhotos[area.id].orEmpty()
                if (hero.isNotBlank() || gallery.isNotEmpty()) {
                    area.copy(heroPhotoPath = hero, setupPhotoPaths = gallery)
                } else area
            }
        }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val growthGoals: StateFlow<List<PersonalGrowthGoal>> =
        combine(repository.allGrowthGoals, activePersonId, authSessionState) { goals, memberId, auth ->
            val uid = (auth as? AuthSessionState.SignedIn)?.uid.orEmpty()
            LibraryGrowthEngine.filterVisibleGoals(goals, memberId, uid, isAdmin = false)
        }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studySessions: StateFlow<List<StudySessionLog>> =
        combine(repository.allStudySessions, activePersonId, authSessionState) { sessions, memberId, auth ->
            val uid = (auth as? AuthSessionState.SignedIn)?.uid.orEmpty()
            LibraryGrowthEngine.filterVisibleSessions(sessions, memberId, uid, isAdmin = false)
        }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studyNotes: StateFlow<List<StudyReflectionNote>> =
        combine(repository.allStudyNotes, activePersonId, authSessionState, _visualVault) { notes, memberId, auth, vault ->
            val uid = (auth as? AuthSessionState.SignedIn)?.uid.orEmpty()
            LibraryGrowthEngine.filterVisibleNotes(notes, memberId, uid, isAdmin = false).map { note ->
                val path = vault.noteAttachmentPhotos[note.id].orEmpty()
                val caption = vault.noteAttachmentCaptions[note.id].orEmpty()
                val isAi = vault.noteIsAiVisual[note.id] == true
                if (path.isNotBlank()) {
                    note.copy(attachmentImagePath = path, attachmentCaption = caption, isAiGeneratedVisual = isAi)
                } else note
            }
        }.stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val summaryMetrics: StateFlow<LibraryGrowthSummaryMetrics> =
        combine(
            libraryBooks,
            studyAreas,
            growthGoals,
            studySessions,
            studyNotes
        ) { books, areas, goals, sessions, notes ->
            LibraryGrowthEngine.computeSummaryMetrics(
                books = books,
                studyAreas = areas,
                goals = goals,
                sessions = sessions,
                notes = notes,
                todayEpochDay = todayEpochDay
            )
        }.stateIn(scope, SharingStarted.WhileSubscribed(5000), LibraryGrowthSummaryMetrics())

    private val _aiBookRecommendations = MutableStateFlow<List<AiLibraryBookRecommendation>>(emptyList())
    val aiBookRecommendations: StateFlow<List<AiLibraryBookRecommendation>> = _aiBookRecommendations.asStateFlow()

    private val _aiStudyPlan = MutableStateFlow<AiPersonalStudyPlan?>(null)
    val aiStudyPlan: StateFlow<AiPersonalStudyPlan?> = _aiStudyPlan.asStateFlow()

    private val _isGeneratingAi = MutableStateFlow(false)
    val isGeneratingAi: StateFlow<Boolean> = _isGeneratingAi.asStateFlow()

    private val _aiErrorMessage = MutableStateFlow<String?>(null)
    val aiErrorMessage: StateFlow<String?> = _aiErrorMessage.asStateFlow()

    private fun updateVisualVault(transform: (LibraryVisualVault) -> LibraryVisualVault) {
        val next = transform(_visualVault.value)
        _visualVault.value = next
        scope.launch {
            visualMediaStore.saveVault(next)
        }
    }

    fun saveLibraryBook(book: LibraryBook) {
        val (uid, memberId, _) = currentActorAttribution()
        val visibleUids = if (book.isPrivate && uid.isNotBlank()) listOf(uid) else emptyList()
        val enriched = book.copy(
            ownerMemberId = if (book.isPrivate && book.ownerMemberId == "all") memberId.ifBlank { "all" } else book.ownerMemberId,
            createdByUid = book.createdByUid.ifBlank { uid },
            visibleToUids = visibleUids,
            updatedAtEpochMillis = System.currentTimeMillis()
        )
        scope.launch {
            repository.saveLibraryBook(enriched)
            launchCloudSync(
                listOf("LIBRARY_BOOK" to enriched.id),
                ActivityCategory.LIBRARY_GROWTH,
                ActivityAction.UPDATED,
                "Saved '${enriched.title}' in Home Library",
                "familyos://library"
            ) { hid, uids ->
                workspaceSyncRepo.upsertLibraryBook(hid, enriched, uids).getOrThrow()
            }
            showBanner("Saved '${enriched.title}' to Home Library.")
        }
    }

    fun deleteLibraryBook(bookId: String) {
        scope.launch {
            repository.deleteLibraryBook(bookId)
            launchCloudSync(
                listOf("LIBRARY_BOOK" to bookId),
                ActivityCategory.LIBRARY_GROWTH,
                ActivityAction.DELETED,
                "Removed a book from Home Library",
                "familyos://library"
            ) { hid, _ ->
                workspaceSyncRepo.deleteLibraryBook(hid, bookId).getOrThrow()
            }
            showBanner("Removed book from Home Library.")
        }
    }

    fun incrementBookPages(book: LibraryBook, pagesDelta: Int) {
        val (_, memberId, _) = currentActorAttribution()
        val updated = LibraryGrowthEngine.incrementReadingPages(
            book = book,
            pagesDelta = pagesDelta,
            readerMemberId = memberId
        )
        saveLibraryBook(updated)
    }

    fun returnLentBook(book: LibraryBook) {
        val updated = LibraryGrowthEngine.returnLentBook(book)
        saveLibraryBook(updated)
    }

    fun saveStudyArea(area: StudyArea) {
        val enriched = area.copy(updatedAtEpochMillis = System.currentTimeMillis())
        scope.launch {
            repository.saveStudyArea(enriched)
            launchCloudSync(
                listOf("STUDY_AREA" to enriched.id),
                ActivityCategory.LIBRARY_GROWTH,
                ActivityAction.UPDATED,
                "Updated study area '${enriched.name}'",
                "familyos://library"
            ) { hid, uids ->
                workspaceSyncRepo.upsertStudyArea(hid, enriched, uids).getOrThrow()
            }
            showBanner("Saved study area '${enriched.name}'.")
        }
    }

    fun deleteStudyArea(areaId: String) {
        scope.launch {
            repository.deleteStudyArea(areaId)
            launchCloudSync(
                listOf("STUDY_AREA" to areaId),
                ActivityCategory.LIBRARY_GROWTH,
                ActivityAction.DELETED,
                "Removed a home study area",
                "familyos://library"
            ) { hid, _ ->
                workspaceSyncRepo.deleteStudyArea(hid, areaId).getOrThrow()
            }
            showBanner("Removed study area.")
        }
    }

    fun scheduleStudyAreaBlockOnCalendar(area: StudyArea) {
        val (uid, memberId, actorName) = currentActorAttribution()
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val event = FamilyCalendarEvent(
            id = "cal_study_${UUID.randomUUID().toString().take(8)}",
            title = "Study Block: ${area.name}",
            dateString = todayStr,
            startTime = "19:00",
            endTime = "20:00",
            allDay = false,
            eventCategory = CalendarEventCategory.TASK,
            memberIds = listOfNotNull(area.assignedMemberId.ifBlank { memberId }.takeIf { it.isNotBlank() }),
            memberNames = listOfNotNull(actorName.takeIf { it.isNotBlank() }),
            locationOrNote = "${area.roomLocation} • ${area.currentSessionTopic.ifBlank { area.environmentType.displayName }}",
            createdByUid = uid,
            createdByMemberId = memberId,
            createdByName = actorName
        )
        onScheduleCalendarEvent(event)
    }

    fun saveGrowthGoal(goal: PersonalGrowthGoal) {
        val (uid, memberId, _) = currentActorAttribution()
        val visibleUids = if (goal.isPrivate && uid.isNotBlank()) listOf(uid) else emptyList()
        val enriched = goal.copy(
            memberId = goal.memberId.ifBlank { memberId },
            createdByUid = goal.createdByUid.ifBlank { uid },
            visibleToUids = visibleUids,
            updatedAtEpochMillis = System.currentTimeMillis()
        )
        scope.launch {
            repository.saveGrowthGoal(enriched)
            launchCloudSync(
                listOf("GROWTH_GOAL" to enriched.id),
                ActivityCategory.LIBRARY_GROWTH,
                ActivityAction.UPDATED,
                "Saved growth goal '${enriched.title}'",
                "familyos://library"
            ) { hid, uids ->
                workspaceSyncRepo.upsertGrowthGoal(hid, enriched, uids).getOrThrow()
            }
            showBanner("Saved growth goal '${enriched.title}'.")
        }
    }

    fun deleteGrowthGoal(goalId: String) {
        scope.launch {
            repository.deleteGrowthGoal(goalId)
            launchCloudSync(
                listOf("GROWTH_GOAL" to goalId),
                ActivityCategory.LIBRARY_GROWTH,
                ActivityAction.DELETED,
                "Deleted a personal growth goal",
                "familyos://library"
            ) { hid, _ ->
                workspaceSyncRepo.deleteGrowthGoal(hid, goalId).getOrThrow()
            }
            showBanner("Growth goal removed.")
        }
    }

    fun toggleGoalMilestone(goal: PersonalGrowthGoal, milestoneId: String) {
        val updated = LibraryGrowthEngine.toggleGoalMilestone(
            goal = goal,
            milestoneId = milestoneId,
            todayEpochDay = todayEpochDay
        )
        saveGrowthGoal(updated)
    }

    fun logGoalHabit(goal: PersonalGrowthGoal, durationMinutes: Int = 20) {
        val updated = LibraryGrowthEngine.logDailyGoalHabit(
            goal = goal,
            durationMinutes = durationMinutes,
            todayEpochDay = todayEpochDay
        )
        saveGrowthGoal(updated)
    }

    fun completeFocusSession(
        memberId: String,
        preset: FocusPreset,
        durationMinutes: Int,
        title: String,
        pagesRead: Int,
        takeaway: String,
        studyArea: StudyArea?,
        book: LibraryBook?,
        goal: PersonalGrowthGoal?
    ) {
        val (uid, activeMemId, actorName) = currentActorAttribution()
        val resolvedMemberId = memberId.ifBlank { activeMemId }
        val memberName = familyMembers.value.firstOrNull { it.id == resolvedMemberId }?.name ?: actorName

        val completion = LibraryGrowthEngine.completeFocusSession(
            memberId = resolvedMemberId,
            memberName = memberName,
            preset = preset,
            customDurationMinutes = durationMinutes,
            sessionTitle = title,
            pagesRead = pagesRead,
            takeawayNote = takeaway,
            isPrivate = goal?.isPrivate == true || book?.isPrivate == true,
            studyArea = studyArea,
            linkedBook = book,
            linkedGoal = goal,
            todayEpochDay = todayEpochDay,
            actorUid = uid
        )

        scope.launch {
            repository.saveStudySession(completion.sessionLog)
            repository.addChoreLog(completion.pointsLedgerEntry)
            completion.updatedBook?.let { repository.saveLibraryBook(it) }
            completion.updatedGoal?.let { repository.saveGrowthGoal(it) }
            completion.updatedStudyArea?.let { repository.saveStudyArea(it) }

            val clearPairs = buildList {
                add("STUDY_SESSION" to completion.sessionLog.id)
                add("CHORE_LOG" to completion.pointsLedgerEntry.id)
                completion.updatedBook?.let { add("LIBRARY_BOOK" to it.id) }
                completion.updatedGoal?.let { add("GROWTH_GOAL" to it.id) }
                completion.updatedStudyArea?.let { add("STUDY_AREA" to it.id) }
            }

            launchCloudSync(
                clearPairs,
                ActivityCategory.LIBRARY_GROWTH,
                ActivityAction.COMPLETED,
                "$memberName completed ${completion.sessionLog.durationMinutes}m study session (+${completion.sessionLog.pointsAwarded} pts)",
                "familyos://library"
            ) { hid, uids ->
                workspaceSyncRepo.upsertStudySession(hid, completion.sessionLog, uids).getOrThrow()
                workspaceSyncRepo.upsertChoreLog(hid, completion.pointsLedgerEntry, uids).getOrThrow()
                completion.updatedBook?.let { workspaceSyncRepo.upsertLibraryBook(hid, it, uids).getOrThrow() }
                completion.updatedGoal?.let { workspaceSyncRepo.upsertGrowthGoal(hid, it, uids).getOrThrow() }
                completion.updatedStudyArea?.let { workspaceSyncRepo.upsertStudyArea(hid, it, uids).getOrThrow() }
            }
            showBanner("Focus session logged! Earned +${completion.sessionLog.pointsAwarded} household points.")
        }
    }

    fun saveStudyNote(note: StudyReflectionNote) {
        val (uid, memberId, _) = currentActorAttribution()
        val visibleUids = if (note.isPrivate && uid.isNotBlank()) listOf(uid) else emptyList()
        val enriched = note.copy(
            memberId = note.memberId.ifBlank { memberId },
            createdByUid = note.createdByUid.ifBlank { uid },
            visibleToUids = visibleUids,
            updatedAtEpochMillis = System.currentTimeMillis()
        )
        scope.launch {
            repository.saveStudyNote(enriched)
            launchCloudSync(
                listOf("STUDY_NOTE" to enriched.id),
                ActivityCategory.LIBRARY_GROWTH,
                ActivityAction.UPDATED,
                "Saved study note '${enriched.title}'",
                "familyos://library"
            ) { hid, uids ->
                workspaceSyncRepo.upsertStudyNote(hid, enriched, uids).getOrThrow()
            }
            showBanner("Saved study reflection '${enriched.title}'.")
        }
    }

    fun deleteStudyNote(noteId: String) {
        scope.launch {
            repository.deleteStudyNote(noteId)
            launchCloudSync(
                listOf("STUDY_NOTE" to noteId),
                ActivityCategory.LIBRARY_GROWTH,
                ActivityAction.DELETED,
                "Removed a study note",
                "familyos://library"
            ) { hid, _ ->
                workspaceSyncRepo.deleteStudyNote(hid, noteId).getOrThrow()
            }
            showBanner("Study note removed.")
        }
    }

    fun requestAiBookRecommendations(focusInterest: String = "") {
        val (_, memberId, actorName) = currentActorAttribution()
        val activeName = familyMembers.value.firstOrNull { it.id == memberId }?.name ?: actorName
        _isGeneratingAi.value = true
        _aiErrorMessage.value = null
        scope.launch {
            val result = AiLibraryGrowthMentorEngine.generateBookRecommendations(
                householdName = householdName.value,
                activeMemberName = activeName,
                focusInterest = focusInterest,
                members = familyMembers.value,
                existingBooks = libraryBooks.value,
                studyAreas = studyAreas.value,
                growthGoals = growthGoals.value
            )
            _isGeneratingAi.value = false
            result.onSuccess { list ->
                _aiBookRecommendations.value = list
            }.onFailure { err ->
                _aiErrorMessage.value = err.message ?: "Could not generate AI book recommendations."
            }
        }
    }

    fun requestAiPersonalStudyPlan(pillar: GrowthPillar, customTopic: String = "") {
        val (_, memberId, actorName) = currentActorAttribution()
        val activeName = familyMembers.value.firstOrNull { it.id == memberId }?.name ?: actorName
        _isGeneratingAi.value = true
        _aiErrorMessage.value = null
        scope.launch {
            val result = AiLibraryGrowthMentorEngine.generatePersonalStudyPlan(
                memberName = activeName,
                selectedPillar = pillar,
                customGoalTopic = customTopic,
                existingBooks = libraryBooks.value,
                studyAreas = studyAreas.value,
                existingGoals = growthGoals.value
            )
            _isGeneratingAi.value = false
            result.onSuccess { plan ->
                _aiStudyPlan.value = plan
            }.onFailure { err ->
                _aiErrorMessage.value = err.message ?: "Could not generate AI personal study plan."
            }
        }
    }

    fun attachBookCoverPhoto(bookId: String, uri: Uri) {
        scope.launch {
            visualMediaStore.copyPickedImageToPrivateStorage(uri, "book_$bookId").fold(
                onSuccess = { path ->
                    val old = _visualVault.value.bookCovers[bookId].orEmpty()
                    updateVisualVault { it.copy(bookCovers = it.bookCovers + (bookId to path)) }
                    if (old.isNotBlank() && old != path) visualMediaStore.deleteImageFileQuietly(old)
                    showBanner("Book cover photo saved.")
                },
                onFailure = { err -> showBanner(err.message ?: "Could not attach book cover.") }
            )
        }
    }

    fun clearBookCoverPhoto(bookId: String) {
        val old = _visualVault.value.bookCovers[bookId].orEmpty()
        updateVisualVault { it.copy(bookCovers = it.bookCovers - bookId) }
        visualMediaStore.deleteImageFileQuietly(old)
        showBanner("Removed book cover photo.")
    }

    fun attachStudyAreaHeroPhoto(areaId: String, uri: Uri) {
        scope.launch {
            visualMediaStore.copyPickedImageToPrivateStorage(uri, "area_$areaId").fold(
                onSuccess = { path ->
                    val old = _visualVault.value.studyAreaHeroPhotos[areaId].orEmpty()
                    updateVisualVault { it.copy(studyAreaHeroPhotos = it.studyAreaHeroPhotos + (areaId to path)) }
                    if (old.isNotBlank() && old != path) visualMediaStore.deleteImageFileQuietly(old)
                    showBanner("Study area setup photo saved.")
                },
                onFailure = { err -> showBanner(err.message ?: "Could not save study area photo.") }
            )
        }
    }

    fun addStudyAreaGalleryPhoto(areaId: String, uri: Uri) {
        scope.launch {
            visualMediaStore.copyPickedImageToPrivateStorage(uri, "board_$areaId").fold(
                onSuccess = { path ->
                    updateVisualVault { vault ->
                        val existing = vault.studyAreaGalleryPhotos[areaId].orEmpty()
                        vault.copy(studyAreaGalleryPhotos = vault.studyAreaGalleryPhotos + (areaId to (existing + path).takeLast(6)))
                    }
                    showBanner("Added photo to Study Setup Board.")
                },
                onFailure = { err -> showBanner(err.message ?: "Could not add board photo.") }
            )
        }
    }

    fun removeStudyAreaGalleryPhoto(areaId: String, path: String) {
        updateVisualVault { vault ->
            val updated = vault.studyAreaGalleryPhotos[areaId].orEmpty().filterNot { it == path }
            vault.copy(studyAreaGalleryPhotos = vault.studyAreaGalleryPhotos + (areaId to updated))
        }
        visualMediaStore.deleteImageFileQuietly(path)
    }

    fun attachStudyNotePhoto(noteId: String, uri: Uri, caption: String = "") {
        scope.launch {
            visualMediaStore.copyPickedImageToPrivateStorage(uri, "note_$noteId").fold(
                onSuccess = { path ->
                    val old = _visualVault.value.noteAttachmentPhotos[noteId].orEmpty()
                    updateVisualVault { vault ->
                        vault.copy(
                            noteAttachmentPhotos = vault.noteAttachmentPhotos + (noteId to path),
                            noteAttachmentCaptions = if (caption.isNotBlank()) vault.noteAttachmentCaptions + (noteId to caption) else vault.noteAttachmentCaptions,
                            noteIsAiVisual = vault.noteIsAiVisual + (noteId to false)
                        )
                    }
                    if (old.isNotBlank() && old != path) visualMediaStore.deleteImageFileQuietly(old)
                    showBanner("Attached visual photo to study note.")
                },
                onFailure = { err -> showBanner(err.message ?: "Could not attach photo to note.") }
            )
        }
    }

    fun clearStudyNotePhoto(noteId: String) {
        val old = _visualVault.value.noteAttachmentPhotos[noteId].orEmpty()
        updateVisualVault { vault ->
            vault.copy(
                noteAttachmentPhotos = vault.noteAttachmentPhotos - noteId,
                noteAttachmentCaptions = vault.noteAttachmentCaptions - noteId,
                noteIsAiVisual = vault.noteIsAiVisual - noteId
            )
        }
        visualMediaStore.deleteImageFileQuietly(old)
    }

    fun generateAiVisualStudyCard(
        topic: String,
        keyTakeaway: String,
        style: VisualDiagramStyle,
        linkedBookId: String = "",
        linkedNoteId: String = "",
        alsoCreateFlashcardNote: Boolean = true
    ) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isBlank()) {
            showBanner("Enter a concept or topic to visualize.")
            return
        }
        val bookTitle = libraryBooks.value.firstOrNull { it.id == linkedBookId }?.title.orEmpty()
        _visualStudyAiState.value = VisualStudyAiUiState.Loading(cleanTopic, style)
        scope.launch {
            val result = LibraryVisualAiService.generateVisualStudyCard(
                context = application,
                topic = cleanTopic,
                keyTakeaway = keyTakeaway,
                style = style,
                linkedBookId = linkedBookId,
                linkedBookTitle = bookTitle,
                linkedNoteId = linkedNoteId
            )
            result.fold(
                onSuccess = { card ->
                    var finalCard = card
                    if (linkedNoteId.isNotBlank()) {
                        updateVisualVault { vault ->
                            vault.copy(
                                visualStudyCards = listOf(card) + vault.visualStudyCards,
                                noteAttachmentPhotos = vault.noteAttachmentPhotos + (linkedNoteId to card.imagePath),
                                noteAttachmentCaptions = vault.noteAttachmentCaptions + (linkedNoteId to "${style.displayName}: ${card.title}"),
                                noteIsAiVisual = vault.noteIsAiVisual + (linkedNoteId to true)
                            )
                        }
                    } else if (alsoCreateFlashcardNote) {
                        val noteId = "note_${UUID.randomUUID().toString().take(8)}"
                        finalCard = card.copy(linkedNoteId = noteId)
                        val (_, memberId, _) = currentActorAttribution()
                        val newNote = StudyReflectionNote(
                            id = noteId,
                            memberId = memberId,
                            bookId = linkedBookId,
                            noteType = StudyNoteType.STUDY_SUMMARY,
                            title = card.title,
                            quoteOrHighlight = card.keyTakeaway,
                            reflectionBody = "AI ${style.displayName} generated for visual study & active recall.",
                            actionItem = "Explain this diagram aloud from memory in 60 seconds.",
                            tags = listOf("Visual", style.shortLabel),
                            isPinned = true,
                            attachmentImagePath = card.imagePath,
                            attachmentCaption = style.displayName,
                            isAiGeneratedVisual = true,
                            createdAtEpochDay = todayEpochDay,
                            updatedAtEpochMillis = System.currentTimeMillis()
                        )
                        updateVisualVault { vault ->
                            vault.copy(
                                visualStudyCards = listOf(finalCard) + vault.visualStudyCards,
                                noteAttachmentPhotos = vault.noteAttachmentPhotos + (noteId to card.imagePath),
                                noteAttachmentCaptions = vault.noteAttachmentCaptions + (noteId to style.displayName),
                                noteIsAiVisual = vault.noteIsAiVisual + (noteId to true)
                            )
                        }
                        saveStudyNote(newNote)
                    } else {
                        updateVisualVault { vault ->
                            vault.copy(visualStudyCards = listOf(card) + vault.visualStudyCards)
                        }
                    }
                    _visualStudyAiState.value = VisualStudyAiUiState.Success(finalCard)
                    showBanner("Created AI ${style.shortLabel} for '${finalCard.title}'!")
                },
                onFailure = { err ->
                    _visualStudyAiState.value = VisualStudyAiUiState.Error(
                        err.message ?: "Unable to generate visual study diagram right now."
                    )
                }
            )
        }
    }

    fun deleteVisualStudyCard(cardId: String) {
        val target = _visualVault.value.visualStudyCards.firstOrNull { it.id == cardId }
        updateVisualVault { vault ->
            vault.copy(visualStudyCards = vault.visualStudyCards.filterNot { it.id == cardId })
        }
        if (target != null) {
            visualMediaStore.deleteImageFileQuietly(target.imagePath)
        }
        showBanner("Removed visual study card.")
    }

    fun clearVisualStudyAiState() {
        _visualStudyAiState.value = VisualStudyAiUiState.Idle
    }
}
