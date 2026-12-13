package com.example.familyos.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familyos.model.AiLibraryBookRecommendation
import com.example.familyos.model.AiPersonalStudyPlan
import com.example.familyos.model.BookCategory
import com.example.familyos.model.BookFormat
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.FocusPreset
import com.example.familyos.model.GrowthMilestoneStep
import com.example.familyos.model.GrowthPillar
import com.example.familyos.model.LibraryBook
import com.example.familyos.model.LibraryGrowthSummaryMetrics
import com.example.familyos.model.PersonalGrowthGoal
import com.example.familyos.model.PrintableSheetType
import com.example.familyos.model.ReadingStatus
import com.example.familyos.model.StudyArea
import com.example.familyos.model.StudyReflectionNote
import com.example.familyos.model.StudySessionLog
import com.example.familyos.model.VisualDiagramStyle
import com.example.familyos.model.VisualStudyAiUiState
import com.example.familyos.model.VisualStudyCard
import com.example.familyos.ui.components.SanctuarySectionHeader
import com.example.familyos.ui.components.rememberResponsiveListPadding
import com.example.familyos.ui.components.rememberResponsiveMetrics
import com.example.familyos.ui.components.responsiveScreenContainer
import com.example.ui.theme.adaptiveForestAccent
import com.example.ui.theme.adaptiveHoneyAccent
import com.example.ui.theme.adaptivePlumAccent
import com.example.ui.theme.adaptiveSageAccent
import com.example.ui.theme.moodHeroAccent
import com.example.ui.theme.moodHeroAccentSoft
import com.example.ui.theme.moodHeroDeepSurface
import com.example.ui.theme.moodHeroInk
import com.example.ui.theme.moodHeroSurface
import kotlinx.coroutines.delay
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryGrowthScreen(
    subTabIndex: Int = 0,
    onSelectSubTab: (Int) -> Unit = {},
    books: List<LibraryBook>,
    studyAreas: List<StudyArea>,
    growthGoals: List<PersonalGrowthGoal>,
    studySessions: List<StudySessionLog>,
    studyNotes: List<StudyReflectionNote>,
    metrics: LibraryGrowthSummaryMetrics,
    familyMembers: List<FamilyMember>,
    activeMemberId: String,
    todayEpochDay: Long,
    aiBookRecommendations: List<AiLibraryBookRecommendation>,
    aiStudyPlan: AiPersonalStudyPlan?,
    isGeneratingAi: Boolean,
    aiErrorMessage: String?,
    onSaveBook: (LibraryBook) -> Unit,
    onDeleteBook: (String) -> Unit,
    onIncrementBookPages: (LibraryBook, Int) -> Unit,
    onReturnLentBook: (LibraryBook) -> Unit,
    onSaveStudyArea: (StudyArea) -> Unit,
    onDeleteStudyArea: (String) -> Unit,
    onScheduleStudyAreaOnCalendar: (StudyArea) -> Unit,
    onSaveGrowthGoal: (PersonalGrowthGoal) -> Unit,
    onDeleteGrowthGoal: (String) -> Unit,
    onToggleGoalMilestone: (PersonalGrowthGoal, String) -> Unit,
    onLogGoalHabit: (PersonalGrowthGoal, Int) -> Unit,
    onCompleteFocusSession: (
        memberId: String,
        preset: FocusPreset,
        durationMinutes: Int,
        title: String,
        pagesRead: Int,
        takeaway: String,
        studyArea: StudyArea?,
        book: LibraryBook?,
        goal: PersonalGrowthGoal?
    ) -> Unit,
    onSaveStudyNote: (StudyReflectionNote) -> Unit,
    onDeleteStudyNote: (String) -> Unit,
    onRequestAiBookRecommendations: (String) -> Unit,
    onRequestAiStudyPlan: (GrowthPillar, String) -> Unit,
    visualStudyCards: List<VisualStudyCard> = emptyList(),
    visualStudyAiState: VisualStudyAiUiState = VisualStudyAiUiState.Idle,
    onAttachBookCoverPhoto: (String, Uri) -> Unit = { _, _ -> },
    onClearBookCoverPhoto: (String) -> Unit = {},
    onAttachStudyAreaHeroPhoto: (String, Uri) -> Unit = { _, _ -> },
    onAddStudyAreaGalleryPhoto: (String, Uri) -> Unit = { _, _ -> },
    onRemoveStudyAreaGalleryPhoto: (String, String) -> Unit = { _, _ -> },
    onAttachStudyNotePhoto: (String, Uri, String) -> Unit = { _, _, _ -> },
    onClearStudyNotePhoto: (String) -> Unit = {},
    onGenerateAiVisualStudyCard: (String, String, VisualDiagramStyle, String, String, Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteVisualStudyCard: (String) -> Unit = {},
    onClearVisualStudyAiState: () -> Unit = {},
    onStatusBanner: (String) -> Unit = {},
    onOpenPrintSheet: (PrintableSheetType) -> Unit = {},
    wealthMasteryPercent: Int = 0,
    wealthMasteryTier: String = "Rising Seedling",
    onOpenWealthAcademy: (() -> Unit)? = null,
    commMasteryPercent: Int = 0,
    commMasteryTier: String = "Observant Listener",
    onOpenCommunicationMastery: (() -> Unit)? = null,
    quickStartTipContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val layoutMetrics = rememberResponsiveMetrics()

    var selectedMemberFilterId by remember { mutableStateOf("all") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf<BookCategory?>(null) }
    var selectedStatusFilter by remember { mutableStateOf<ReadingStatus?>(null) }
    var showVisualBookshelfGrid by remember { mutableStateOf(true) }

    var showBookDialog by remember { mutableStateOf(false) }
    var editingBook by remember { mutableStateOf<LibraryBook?>(null) }

    var showStudyAreaDialog by remember { mutableStateOf(false) }
    var editingStudyArea by remember { mutableStateOf<StudyArea?>(null) }

    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<PersonalGrowthGoal?>(null) }

    var showNoteDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<StudyReflectionNote?>(null) }

    // Visual Studio, Flashcard Deck & Zoom states
    var showVisualStudio by remember { mutableStateOf(false) }
    var studioInitTopic by remember { mutableStateOf("") }
    var studioInitTakeaway by remember { mutableStateOf("") }
    var studioInitBookId by remember { mutableStateOf("") }
    var studioInitNoteId by remember { mutableStateOf("") }
    var showVisualFlashcards by remember { mutableStateOf(false) }
    var zoomedImage by remember { mutableStateOf<Pair<String, String>?>(null) }

    val membersById = remember(familyMembers) { familyMembers.associateBy { it.id } }

    val filteredBooks = remember(books, selectedMemberFilterId, searchQuery, selectedCategoryFilter, selectedStatusFilter) {
        books.filter { book ->
            val matchesMember = selectedMemberFilterId == "all" ||
                book.ownerMemberId == "all" ||
                book.ownerMemberId == selectedMemberFilterId ||
                book.currentReaderMemberId == selectedMemberFilterId
            val matchesSearch = searchQuery.isBlank() ||
                book.title.contains(searchQuery, ignoreCase = true) ||
                book.author.contains(searchQuery, ignoreCase = true) ||
                book.shelfLocation.contains(searchQuery, ignoreCase = true)
            val matchesCat = selectedCategoryFilter == null || book.category == selectedCategoryFilter
            val matchesStatus = selectedStatusFilter == null || book.readingStatus == selectedStatusFilter
            matchesMember && matchesSearch && matchesCat && matchesStatus
        }
    }

    val filteredGoals = remember(growthGoals, selectedMemberFilterId) {
        if (selectedMemberFilterId == "all") growthGoals
        else growthGoals.filter { it.memberId == selectedMemberFilterId || it.memberId.isBlank() }
    }

    val filteredNotes = remember(studyNotes, selectedMemberFilterId) {
        val base = if (selectedMemberFilterId == "all") studyNotes
        else studyNotes.filter { it.memberId == selectedMemberFilterId || it.memberId.isBlank() }
        base.sortedWith(compareByDescending<StudyReflectionNote> { it.isPinned }.thenByDescending { it.updatedAtEpochMillis })
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .responsiveScreenContainer()
                .testTag("library_growth_screen"),
            contentPadding = rememberResponsiveListPadding(hasFabOrStickyBottom = false),
            verticalArrangement = Arrangement.spacedBy(layoutMetrics.sectionSpacing)
        ) {
            item(key = "library_sanctuary_visual_banner") {
                LibrarySanctuaryVisualBanner(
                    booksCount = books.size,
                    coversCount = books.count { it.coverImagePath.isNotBlank() },
                    visualCardsCount = visualStudyCards.size,
                    onOpenAiVisualStudio = {
                        studioInitTopic = ""
                        studioInitTakeaway = ""
                        studioInitBookId = ""
                        studioInitNoteId = ""
                        showVisualStudio = true
                    },
                    onOpenVisualFlashcards = { showVisualFlashcards = true }
                )
            }

            item(key = "library_growth_hero") {
                LibraryGrowthHeroBanner(
                    metrics = metrics,
                    onAddBook = {
                        editingBook = null
                        showBookDialog = true
                    },
                    onStartFocusSession = { onSelectSubTab(1) },
                    onPrintCatalog = { onOpenPrintSheet(PrintableSheetType.HOME_LIBRARY_CATALOG) },
                    onPrintPlanner = { onOpenPrintSheet(PrintableSheetType.STUDY_GROWTH_PLANNER) }
                )
            }

            if (quickStartTipContent != null) {
                item(key = "library_compass_quick_tip") {
                    quickStartTipContent()
                }
            }

            if (onOpenWealthAcademy != null) {
                item(key = "library_wealth_academy_bridge") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onOpenWealthAcademy() }
                            .testTag("library_open_wealth_academy_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = adaptiveForestAccent().copy(alpha = 0.12f)),
                        border = BorderStroke(1.dp, adaptiveForestAccent().copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Family Wealth & Sustainability Academy",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = adaptiveForestAccent()
                                )
                                Text(
                                    text = "$wealthMasteryTier • $wealthMasteryPercent% Mastered — 6-pillar lessons, quizzes & simulators for kids, teens & adults.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = onOpenWealthAcademy,
                                colors = ButtonDefaults.buttonColors(containerColor = adaptiveForestAccent()),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("library_open_wealth_academy_btn")
                            ) {
                                Text("Learn")
                            }
                        }
                    }
                }
            }

            if (onOpenCommunicationMastery != null) {
                item(key = "library_comm_mastery_bridge") {
                    val salonIndigo = Color(0xFF24324D)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onOpenCommunicationMastery() }
                            .testTag("library_open_comm_mastery_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = salonIndigo.copy(alpha = 0.10f)),
                        border = BorderStroke(1.dp, salonIndigo.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Communication, Leadership & Social Mastery",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = salonIndigo
                                )
                                Text(
                                    text = "$commMasteryTier • $commMasteryPercent% Mastered — Articulation drills, 18 psychology cards, AI roleplay & clarity rewriter.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = onOpenCommunicationMastery,
                                colors = ButtonDefaults.buttonColors(containerColor = salonIndigo),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("library_open_comm_mastery_btn")
                            ) {
                                Text("Practice")
                            }
                        }
                    }
                }
            }

            item(key = "library_growth_subtabs") {
                val tabs = listOf(
                    0 to if (layoutMetrics.isCompactNarrow) "Library" else "Library (${books.size})",
                    1 to if (layoutMetrics.isCompactNarrow) "Study" else "Study & Focus",
                    2 to if (layoutMetrics.isCompactNarrow) "Goals" else "Goals (${growthGoals.size})",
                    3 to "Notes & AI"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEach { (idx, label) ->
                        val selected = subTabIndex == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                                )
                                .clickable { onSelectSubTab(idx) }
                                .padding(horizontal = 6.dp, vertical = 10.dp)
                                .testTag("library_subtab_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    fontSize = if (layoutMetrics.isCompactNarrow) 11.sp else 12.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            if (familyMembers.isNotEmpty()) {
                item(key = "library_growth_member_filters") {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "mem_all") {
                            FilterChip(
                                selected = selectedMemberFilterId == "all",
                                onClick = { selectedMemberFilterId = "all" },
                                label = { Text("All Family", style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                        items(familyMembers, key = { it.id }) { member ->
                            FilterChip(
                                selected = selectedMemberFilterId == member.id,
                                onClick = { selectedMemberFilterId = member.id },
                                label = { Text(member.name, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }
            }

            when (subTabIndex) {
                0 -> {
                    item(key = "library_catalog_filter_card") {
                        LibraryCatalogFilterCard(
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            selectedCategory = selectedCategoryFilter,
                            onSelectCategory = { selectedCategoryFilter = it },
                            selectedStatus = selectedStatusFilter,
                            onSelectStatus = { selectedStatusFilter = it },
                            onAddBook = {
                                editingBook = null
                                showBookDialog = true
                            }
                        )
                    }

                    item(key = "library_catalog_header") {
                        SanctuarySectionHeader(
                            title = "Home Library Shelf (${filteredBooks.size})",
                            subtitle = "Track pages read, lending due dates, shelf locations & personal takeaways",
                            actionLabel = "+ Book",
                            onAction = {
                                editingBook = null
                                showBookDialog = true
                            }
                        )
                    }

                    if (filteredBooks.isEmpty()) {
                        item(key = "library_catalog_empty") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = "Empty shelf",
                                        modifier = Modifier.size(38.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "No books match this shelf filter",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Add books to your shared home library or personal reading shelf.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = {
                                            editingBook = null
                                            showBookDialog = true
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Add First Book")
                                    }
                                }
                            }
                        }
                    } else {
                        item(key = "bookshelf_view_mode_switch") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = showVisualBookshelfGrid,
                                    onClick = { showVisualBookshelfGrid = true },
                                    label = { Text("Visual Cover Shelf") },
                                    modifier = Modifier.testTag("bookshelf_mode_visual_grid")
                                )
                                FilterChip(
                                    selected = !showVisualBookshelfGrid,
                                    onClick = { showVisualBookshelfGrid = false },
                                    label = { Text("Detailed List") },
                                    modifier = Modifier.testTag("bookshelf_mode_detailed_list")
                                )
                            }
                        }

                        if (showVisualBookshelfGrid) {
                            item(key = "visual_bookshelf_cover_grid") {
                                VisualBookshelfGridSection(
                                    books = filteredBooks,
                                    onPickCoverForBook = onAttachBookCoverPhoto,
                                    onClearCoverForBook = onClearBookCoverPhoto,
                                    onIncrementPages = onIncrementBookPages,
                                    onEditBook = { book ->
                                        editingBook = book
                                        showBookDialog = true
                                    },
                                    onVisualizeBook = { book ->
                                        studioInitTopic = book.title
                                        studioInitTakeaway = book.keyTakeaway
                                        studioInitBookId = book.id
                                        studioInitNoteId = ""
                                        showVisualStudio = true
                                    },
                                    onZoomImage = { title, path -> zoomedImage = title to path }
                                )
                            }
                        } else {
                            items(filteredBooks, key = { it.id }) { book ->
                                val readerName = membersById[book.currentReaderMemberId]?.name
                                    ?: membersById[book.ownerMemberId]?.name
                                    ?: "Shared Family Shelf"
                                val isOverdue = book.isLentOut && book.dueDateEpochDay != null && book.dueDateEpochDay < todayEpochDay
                                LibraryBookCard(
                                    book = book,
                                    readerName = readerName,
                                    isOverdue = isOverdue,
                                    onIncrementPages = { delta -> onIncrementBookPages(book, delta) },
                                    onReturnLent = { onReturnLentBook(book) },
                                    onEdit = {
                                        editingBook = book
                                        showBookDialog = true
                                    },
                                    onDelete = { onDeleteBook(book.id) }
                                )
                            }
                        }
                    }
                }

                1 -> {
                    item(key = "focus_timer_studio") {
                        FocusSessionTimerStudioCard(
                            familyMembers = familyMembers,
                            activeMemberId = activeMemberId,
                            studyAreas = studyAreas,
                            books = books,
                            growthGoals = growthGoals,
                            onCompleteSession = onCompleteFocusSession
                        )
                    }

                    item(key = "study_area_visual_boards") {
                        StudyAreaVisualBoardSection(
                            studyAreas = studyAreas,
                            onAttachHeroPhoto = onAttachStudyAreaHeroPhoto,
                            onAddGalleryPhoto = onAddStudyAreaGalleryPhoto,
                            onRemoveGalleryPhoto = onRemoveStudyAreaGalleryPhoto,
                            onZoomImage = { title, path -> zoomedImage = title to path }
                        )
                    }

                    item(key = "study_areas_header") {
                        SanctuarySectionHeader(
                            title = "Home Study Areas & Quiet Zones (${studyAreas.size})",
                            subtitle = "Ergonomics, quiet hours, and equipment readiness checklists",
                            actionLabel = "+ Study Area",
                            onAction = {
                                editingStudyArea = null
                                showStudyAreaDialog = true
                            }
                        )
                    }

                    items(studyAreas, key = { it.id }) { area ->
                        val assignedName = membersById[area.assignedMemberId]?.name ?: "Available to All"
                        StudyAreaCard(
                            area = area,
                            assignedMemberName = assignedName,
                            onToggleEquipment = { eqId ->
                                val updatedList = area.equipmentChecklist.map { item ->
                                    if (item.id == eqId) item.copy(isReady = !item.isReady) else item
                                }
                                val readyPct = if (updatedList.isEmpty()) 100 else {
                                    ((updatedList.count { it.isReady }.toFloat() / updatedList.size.toFloat()) * 100f).toInt()
                                }
                                onSaveStudyArea(
                                    area.copy(
                                        equipmentChecklist = updatedList,
                                        readinessScore = readyPct,
                                        updatedAtEpochMillis = System.currentTimeMillis()
                                    )
                                )
                            },
                            onScheduleOnCalendar = { onScheduleStudyAreaOnCalendar(area) },
                            onEdit = {
                                editingStudyArea = area
                                showStudyAreaDialog = true
                            },
                            onDelete = { onDeleteStudyArea(area.id) }
                        )
                    }

                    if (studySessions.isNotEmpty()) {
                        item(key = "recent_study_sessions_header") {
                            SanctuarySectionHeader(
                                title = "Recent Focus Sessions & Points Earned",
                                subtitle = "Completed study blocks credited to the household points ledger"
                            )
                        }
                        items(studySessions.take(8), key = { it.id }) { session ->
                            val memberName = membersById[session.memberId]?.name ?: "Family Member"
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(layoutMetrics.cardInnerPadding),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = session.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$memberName • ${session.durationMinutes} min • ${if (session.pagesRead > 0) "${session.pagesRead} pages • " else ""}${session.startTimeLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (session.takeawayNote.isNotBlank()) {
                                            Text(
                                                text = session.takeawayNote,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontStyle = FontStyle.Italic,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = "+${session.pointsAwarded} pts",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item(key = "growth_goals_header") {
                        SanctuarySectionHeader(
                            title = "Personal Development & Skill Paths (${filteredGoals.size})",
                            subtitle = "Track weekly focus targets, habits, milestones, and study streaks",
                            actionLabel = "+ Goal",
                            onAction = {
                                editingGoal = null
                                showGoalDialog = true
                            }
                        )
                    }

                    if (filteredGoals.isEmpty()) {
                        item(key = "growth_goals_empty") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "No growth goals for this filter yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Set a weekly study target, daily practice habit, and milestone steps.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = {
                                            editingGoal = null
                                            showGoalDialog = true
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("add_growth_goal_button")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Create Personal Growth Goal")
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredGoals, key = { it.id }) { goal ->
                            val memberName = membersById[goal.memberId]?.name ?: "Family Member"
                            val linkedBookTitle = books.firstOrNull { it.id == goal.linkedBookId }?.title.orEmpty()
                            GrowthGoalCard(
                                goal = goal,
                                memberName = memberName,
                                linkedBookTitle = linkedBookTitle,
                                onToggleMilestone = { msId -> onToggleGoalMilestone(goal, msId) },
                                onLogHabit = { mins -> onLogGoalHabit(goal, mins) },
                                onEdit = {
                                    editingGoal = goal
                                    showGoalDialog = true
                                },
                                onDelete = { onDeleteGrowthGoal(goal.id) }
                            )
                        }
                    }
                }

                3 -> {
                    item(key = "ai_library_mentor") {
                        AiLibraryStudyMentorCard(
                            aiBookRecommendations = aiBookRecommendations,
                            aiStudyPlan = aiStudyPlan,
                            isGenerating = isGeneratingAi,
                            errorMessage = aiErrorMessage,
                            onRequestBookRecommendations = onRequestAiBookRecommendations,
                            onRequestStudyPlan = onRequestAiStudyPlan,
                            onAddRecommendedBookToLibrary = { rec ->
                                val categoryEnum = BookCategory.entries.firstOrNull {
                                    it.name.equals(rec.category, ignoreCase = true)
                                } ?: BookCategory.PERSONAL_GROWTH
                                val newBook = LibraryBook(
                                    id = "book_${UUID.randomUUID().toString().take(8)}",
                                    title = rec.recommendedTitle,
                                    author = rec.author,
                                    category = categoryEnum,
                                    format = BookFormat.PAPERBACK,
                                    shelfLocation = rec.suggestedStudyAreaName.ifBlank { "Living Room Main Bookcase" },
                                    totalPages = 260,
                                    currentPage = 0,
                                    readingStatus = ReadingStatus.TO_READ,
                                    ownerMemberId = activeMemberId.ifBlank { "all" },
                                    currentReaderMemberId = activeMemberId,
                                    keyTakeaway = "${rec.whyItFits} • Unlocks: ${rec.keySkillUnlocked}",
                                    updatedAtEpochMillis = System.currentTimeMillis()
                                )
                                onSaveBook(newBook)
                            },
                            onSaveStudyPlanAsGoal = { plan ->
                                val pillarEnum = GrowthPillar.entries.firstOrNull {
                                    it.name.equals(plan.focusPillar, ignoreCase = true)
                                } ?: GrowthPillar.INTELLECTUAL
                                val steps = plan.milestones.mapIndexed { idx, ms ->
                                    GrowthMilestoneStep("ms_${idx + 1}", ms, false)
                                }
                                val newGoal = PersonalGrowthGoal(
                                    id = "goal_${UUID.randomUUID().toString().take(8)}",
                                    memberId = activeMemberId.ifBlank { familyMembers.firstOrNull()?.id.orEmpty() },
                                    title = plan.planTitle,
                                    pillar = pillarEnum,
                                    targetSkillOrOutcome = plan.suggestedBookTitle,
                                    habitPrompt = plan.dailyHabitPrompt,
                                    targetMinutesPerWeek = plan.weeklyTargetMinutes.coerceIn(60, 600),
                                    milestones = steps,
                                    reflectionSummary = plan.mentorEncouragement,
                                    updatedAtEpochMillis = System.currentTimeMillis()
                                )
                                onSaveGrowthGoal(newGoal)
                            }
                        )
                    }

                    item(key = "visual_study_cards_gallery") {
                        VisualStudyCardsGallerySection(
                            cards = visualStudyCards,
                            books = books,
                            onOpenStudio = {
                                studioInitTopic = ""
                                studioInitTakeaway = ""
                                studioInitBookId = ""
                                studioInitNoteId = ""
                                showVisualStudio = true
                            },
                            onOpenFlashcards = { showVisualFlashcards = true },
                            onDeleteCard = onDeleteVisualStudyCard,
                            onZoomImage = { title, path -> zoomedImage = title to path },
                            onStatusBanner = onStatusBanner
                        )
                    }

                    item(key = "study_notes_header") {
                        SanctuarySectionHeader(
                            title = "Study Notes, Highlights & Visual Journal (${filteredNotes.size})",
                            subtitle = "Attach whiteboard photos, textbook diagrams, or AI study visuals & print notes",
                            actionLabel = "+ Note",
                            onAction = {
                                editingNote = null
                                showNoteDialog = true
                            }
                        )
                    }

                    items(filteredNotes, key = { it.id }) { note ->
                        val memberName = membersById[note.memberId]?.name ?: "Family Member"
                        val bookTitle = books.firstOrNull { it.id == note.bookId }?.title.orEmpty()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudyReflectionNoteCard(
                                note = note,
                                memberName = memberName,
                                bookTitle = bookTitle,
                                onTogglePin = {
                                    onSaveStudyNote(
                                        note.copy(
                                            isPinned = !note.isPinned,
                                            updatedAtEpochMillis = System.currentTimeMillis()
                                        )
                                    )
                                },
                                onEdit = {
                                    editingNote = note
                                    showNoteDialog = true
                                },
                                onDelete = { onDeleteStudyNote(note.id) }
                            )
                            StudyNoteVisualAttachmentBar(
                                note = note,
                                linkedBookTitle = bookTitle,
                                onAttachNotePhoto = { noteId, uri -> onAttachStudyNotePhoto(noteId, uri, "") },
                                onClearNotePhoto = onClearStudyNotePhoto,
                                onGenerateAiVisualForNote = { targetNote ->
                                    studioInitTopic = targetNote.title.ifBlank { targetNote.quoteOrHighlight.take(48) }
                                    studioInitTakeaway = targetNote.quoteOrHighlight.ifBlank { targetNote.reflectionBody.take(120) }
                                    studioInitBookId = targetNote.bookId
                                    studioInitNoteId = targetNote.id
                                    showVisualStudio = true
                                },
                                onZoomImage = { title, path -> zoomedImage = title to path },
                                onStatusBanner = onStatusBanner
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBookDialog) {
        AddEditLibraryBookDialog(
            initialBook = editingBook,
            familyMembers = familyMembers,
            studyAreas = studyAreas,
            todayEpochDay = todayEpochDay,
            onDismiss = { showBookDialog = false },
            onSave = { book ->
                onSaveBook(book)
                showBookDialog = false
            }
        )
    }

    if (showStudyAreaDialog) {
        AddEditStudyAreaDialog(
            initialArea = editingStudyArea,
            familyMembers = familyMembers,
            onDismiss = { showStudyAreaDialog = false },
            onSave = { area ->
                onSaveStudyArea(area)
                showStudyAreaDialog = false
            }
        )
    }

    if (showGoalDialog) {
        AddEditGrowthGoalDialog(
            initialGoal = editingGoal,
            familyMembers = familyMembers,
            libraryBooks = books,
            studyAreas = studyAreas,
            activeMemberId = activeMemberId,
            onDismiss = { showGoalDialog = false },
            onSave = { goal ->
                onSaveGrowthGoal(goal)
                showGoalDialog = false
            }
        )
    }

    if (showNoteDialog) {
        AddEditStudyNoteDialog(
            initialNote = editingNote,
            familyMembers = familyMembers,
            libraryBooks = books,
            growthGoals = growthGoals,
            activeMemberId = activeMemberId,
            todayEpochDay = todayEpochDay,
            onDismiss = { showNoteDialog = false },
            onSave = { note ->
                onSaveStudyNote(note)
                showNoteDialog = false
            }
        )
    }

    if (showVisualStudio) {
        AiVisualStudyStudioDialog(
            initialTopic = studioInitTopic,
            initialTakeaway = studioInitTakeaway,
            initialBookId = studioInitBookId,
            initialNoteId = studioInitNoteId,
            books = books,
            aiState = visualStudyAiState,
            onGenerate = onGenerateAiVisualStudyCard,
            onClearState = onClearVisualStudyAiState,
            onStatusBanner = onStatusBanner,
            onDismiss = { showVisualStudio = false }
        )
    }

    if (showVisualFlashcards) {
        VisualFlashcardReviewDialog(
            cards = visualStudyCards,
            notes = studyNotes,
            onOpenVisualStudio = {
                studioInitTopic = ""
                studioInitTakeaway = ""
                studioInitBookId = ""
                studioInitNoteId = ""
                showVisualStudio = true
            },
            onDismiss = { showVisualFlashcards = false }
        )
    }

    zoomedImage?.let { (title, path) ->
        FullScreenVisualImageDialog(
            title = title,
            imagePath = path,
            onDismiss = { zoomedImage = null }
        )
    }
}

@Composable
private fun LibraryGrowthHeroBanner(
    metrics: LibraryGrowthSummaryMetrics,
    onAddBook: () -> Unit,
    onStartFocusSession: () -> Unit,
    onPrintCatalog: () -> Unit,
    onPrintPlanner: () -> Unit
) {
    val layoutMetrics = rememberResponsiveMetrics()
    val heroSurface = moodHeroSurface()
    val heroDeep = moodHeroDeepSurface()
    val heroInk = moodHeroInk()
    val heroAccent = moodHeroAccent()
    val heroAccentSoft = moodHeroAccentSoft()
    val sageAccent = adaptiveSageAccent()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("library_growth_hero_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = heroDeep)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            heroDeep,
                            heroSurface,
                            sageAccent.copy(alpha = 0.85f)
                        )
                    )
                )
                .padding(layoutMetrics.cardInnerPadding)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "HOME LIBRARY & GROWTH SANCTUARY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = heroAccent,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Family Reading, Study Areas & Personal Growth",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = heroInk,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(heroInk.copy(alpha = 0.14f))
                            .clickable(onClick = onPrintCatalog),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Print,
                            contentDescription = "Print Library Catalog",
                            tint = heroAccentSoft,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Equal-width responsive metric pills (2x2 on narrow phones, 4 equal columns on wider viewports)
                val pillSpecs = listOf(
                    Triple("Library Books", "${metrics.totalBooksCount}", "${metrics.activeReadingCount} reading"),
                    Triple("Study Areas", "${metrics.readyStudyAreasCount}/${metrics.totalStudyAreasCount}", "zones ready"),
                    Triple("Weekly Focus", "${metrics.weeklyStudyMinutesTotal}m", "${metrics.weeklyPagesReadTotal} pages"),
                    Triple("Streak & Pts", "${metrics.topStreakDays}d", "+${metrics.studyPointsEarnedTotal} pts")
                )

                if (layoutMetrics.isCompactNarrow) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pillSpecs.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { (label, value, sub) ->
                                    HeroMetricPill(
                                        label = label,
                                        value = value,
                                        sub = sub,
                                        heroInk = heroInk,
                                        heroAccentSoft = heroAccentSoft,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pillSpecs.forEach { (label, value, sub) ->
                            HeroMetricPill(
                                label = label,
                                value = value,
                                sub = sub,
                                heroInk = heroInk,
                                heroAccentSoft = heroAccentSoft,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Equal-width action row with 48.dp min touch height and single-line ellipsis
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onAddBook)
                            .testTag("hero_add_book_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = heroInk.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, heroInk.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Book,
                                contentDescription = null,
                                tint = heroInk,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "+ Book",
                                color = heroInk,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onStartFocusSession)
                            .testTag("hero_start_focus_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = heroInk.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, heroInk.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Timer,
                                contentDescription = null,
                                tint = heroInk,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Focus Timer",
                                color = heroInk,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onPrintPlanner)
                            .testTag("hero_print_planner_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = heroInk.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, heroInk.copy(alpha = 0.22f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Print,
                                contentDescription = null,
                                tint = heroAccentSoft,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Planner PDF",
                                color = heroInk,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    sub: String,
    heroInk: Color,
    heroAccentSoft: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.heightIn(min = 68.dp),
        color = heroInk.copy(alpha = 0.13f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, heroInk.copy(alpha = 0.20f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = value,
                color = heroInk,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                color = heroInk.copy(alpha = 0.92f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                color = heroAccentSoft,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibraryCatalogFilterCard(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedCategory: BookCategory?,
    onSelectCategory: (BookCategory?) -> Unit,
    selectedStatus: ReadingStatus?,
    onSelectStatus: (ReadingStatus?) -> Unit,
    onAddBook: () -> Unit
) {
    val layoutMetrics = rememberResponsiveMetrics()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(layoutMetrics.cardInnerPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = "Search title, author, or bookcase...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("library_search_input")
                )
                Button(
                    onClick = onAddBook,
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("catalog_add_book_button"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Book", modifier = Modifier.size(18.dp))
                    if (!layoutMetrics.isCompactNarrow) {
                        Spacer(Modifier.width(6.dp))
                        Text("Add", maxLines = 1)
                    }
                }
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item(key = "st_all") {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { onSelectStatus(null) },
                        label = { Text("All Statuses") }
                    )
                }
                items(ReadingStatus.entries, key = { it.name }) { st ->
                    FilterChip(
                        selected = selectedStatus == st,
                        onClick = { onSelectStatus(if (selectedStatus == st) null else st) },
                        label = { Text(st.displayName) }
                    )
                }
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item(key = "cat_all") {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("All Categories") }
                    )
                }
                items(BookCategory.entries, key = { it.name }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                        label = { Text(cat.displayName) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibraryBookCard(
    book: LibraryBook,
    readerName: String,
    isOverdue: Boolean,
    onIncrementPages: (Int) -> Unit,
    onReturnLent: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val layoutMetrics = rememberResponsiveMetrics()
    val plumAccent = adaptivePlumAccent()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("library_book_card_${book.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (book.isPrivate) plumAccent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(layoutMetrics.cardInnerPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (book.isPrivate) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = "Private Book",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Text(
                        text = "${book.author} • ${book.category.displayName} • ${book.format.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Shelf: ${book.shelfLocation} • Reader: $readerName",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = book.readingStatus.displayName,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Progress: ${book.currentPage} / ${book.totalPages} pages",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        text = "${book.progressPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                LinearProgressIndicator(
                    progress = { (book.progressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            if (book.isLentOut) {
                Surface(
                    color = if (isOverdue) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isOverdue) "OVERDUE • Lent to ${book.borrowerName}" else "Lent out to ${book.borrowerName}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isOverdue) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = onReturnLent,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Mark Returned", maxLines = 1)
                        }
                    }
                }
            }

            if (book.keyTakeaway.isNotBlank()) {
                Text(
                    text = "“${book.keyTakeaway}”",
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (book.currentPage < book.totalPages) {
                        AssistChip(
                            onClick = { onIncrementPages(10) },
                            label = { Text("+10 pages") }
                        )
                        AssistChip(
                            onClick = { onIncrementPages(25) },
                            label = { Text("+25 pages") }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Book")
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Book")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusSessionTimerStudioCard(
    familyMembers: List<FamilyMember>,
    activeMemberId: String,
    studyAreas: List<StudyArea>,
    books: List<LibraryBook>,
    growthGoals: List<PersonalGrowthGoal>,
    onCompleteSession: (
        memberId: String,
        preset: FocusPreset,
        durationMinutes: Int,
        title: String,
        pagesRead: Int,
        takeaway: String,
        studyArea: StudyArea?,
        book: LibraryBook?,
        goal: PersonalGrowthGoal?
    ) -> Unit
) {
    val layoutMetrics = rememberResponsiveMetrics()
    val forestAccent = adaptiveForestAccent()
    val honeyAccent = adaptiveHoneyAccent()

    var selectedPreset by remember { mutableStateOf(FocusPreset.POMODORO_25) }
    var selectedMemberId by remember {
        mutableStateOf(activeMemberId.ifBlank { familyMembers.firstOrNull()?.id.orEmpty() })
    }
    var selectedAreaId by remember { mutableStateOf(studyAreas.firstOrNull()?.id.orEmpty()) }
    var selectedBookId by remember { mutableStateOf(books.firstOrNull { it.readingStatus == ReadingStatus.READING }?.id.orEmpty()) }
    var selectedGoalId by remember { mutableStateOf(growthGoals.firstOrNull()?.id.orEmpty()) }
    var sessionTopic by remember { mutableStateOf("") }
    var pagesReadText by remember { mutableStateOf("12") }
    var takeawayText by remember { mutableStateOf("") }

    var remainingSeconds by remember(selectedPreset) { mutableIntStateOf(selectedPreset.durationMinutes * 60) }
    var isTimerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isTimerRunning, remainingSeconds) {
        if (isTimerRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
        } else if (remainingSeconds == 0) {
            isTimerRunning = false
        }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val clockLabel = "%02d:%02d".format(mins, secs)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("focus_session_timer_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, forestAccent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(layoutMetrics.cardInnerPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FOCUS SESSION TIMER STUDIO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Pomodoro & Deep Work Tracker",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = honeyAccent.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, honeyAccent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "+${selectedPreset.rewardPoints} Pts",
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(FocusPreset.entries, key = { it.name }) { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = {
                            selectedPreset = preset
                            isTimerRunning = false
                            remainingSeconds = preset.durationMinutes * 60
                        },
                        label = { Text(preset.displayName) }
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = clockLabel,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                        Text(
                            text = if (isTimerRunning) "Focus session in progress..." else "Ready to focus",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { isTimerRunning = !isTimerRunning },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("toggle_focus_timer_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                if (isTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isTimerRunning) "Pause" else "Start",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isTimerRunning) "Pause" else "Start", maxLines = 1)
                        }
                        IconButton(
                            onClick = {
                                isTimerRunning = false
                                remainingSeconds = selectedPreset.durationMinutes * 60
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset Timer")
                        }
                    }
                }
            }

            if (studyAreas.isNotEmpty()) {
                Text("Study Area", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(studyAreas, key = { it.id }) { area ->
                        FilterChip(
                            selected = selectedAreaId == area.id,
                            onClick = { selectedAreaId = area.id },
                            label = { Text(area.name) }
                        )
                    }
                }
            }

            if (books.isNotEmpty()) {
                Text("Book Read in Session (Optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item(key = "no_book") {
                        FilterChip(
                            selected = selectedBookId.isBlank(),
                            onClick = { selectedBookId = "" },
                            label = { Text("No Book") }
                        )
                    }
                    items(books.take(10), key = { it.id }) { b ->
                        FilterChip(
                            selected = selectedBookId == b.id,
                            onClick = { selectedBookId = b.id },
                            label = { Text(b.title) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = sessionTopic,
                    onValueChange = { sessionTopic = it },
                    label = { Text("Session Focus Topic", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.5f)
                )
                OutlinedTextField(
                    value = pagesReadText,
                    onValueChange = { pagesReadText = it.filter { c -> c.isDigit() } },
                    label = { Text("Pages", maxLines = 1) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.9f)
                )
            }

            OutlinedTextField(
                value = takeawayText,
                onValueChange = { takeawayText = it },
                label = { Text("Quick Session Takeaway / Reflection") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    isTimerRunning = false
                    val area = studyAreas.firstOrNull { it.id == selectedAreaId }
                    val book = books.firstOrNull { it.id == selectedBookId }
                    val goal = growthGoals.firstOrNull { it.id == selectedGoalId }
                    onCompleteSession(
                        selectedMemberId,
                        selectedPreset,
                        selectedPreset.durationMinutes,
                        sessionTopic,
                        pagesReadText.toIntOrNull() ?: 0,
                        takeawayText,
                        area,
                        book,
                        goal
                    )
                    sessionTopic = ""
                    takeawayText = ""
                    remainingSeconds = selectedPreset.durationMinutes * 60
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("complete_focus_session_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Complete Focus Session (+${selectedPreset.rewardPoints} Pts)",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudyAreaCard(
    area: StudyArea,
    assignedMemberName: String,
    onToggleEquipment: (String) -> Unit,
    onScheduleOnCalendar: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val layoutMetrics = rememberResponsiveMetrics()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("study_area_card_${area.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(layoutMetrics.cardInnerPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = area.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${area.roomLocation} • ${area.environmentType.displayName} • ${area.capacity} seat(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "${area.status.displayName} • ${area.readinessScore}%",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Quiet Hours: ${area.quietHoursSchedule} • ${area.noiseLevelLabel} • $assignedMemberName",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "Lighting: ${area.lightingProfile}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (area.currentSessionTopic.isNotBlank()) {
                Text(
                    text = "Active Focus Topic: ${area.currentSessionTopic}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }

            if (area.equipmentChecklist.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Text(
                    text = "Station Equipment Readiness",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    area.equipmentChecklist.forEach { eq ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleEquipment(eq.id) }
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = eq.isReady,
                                onCheckedChange = { onToggleEquipment(eq.id) }
                            )
                            Text(
                                text = eq.label,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onScheduleOnCalendar,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(min = 44.dp)
                        .testTag("schedule_study_area_${area.id}"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Schedule on Calendar",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Study Area")
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Study Area")
                    }
                }
            }
        }
    }
}

@Composable
private fun GrowthGoalCard(
    goal: PersonalGrowthGoal,
    memberName: String,
    linkedBookTitle: String,
    onToggleMilestone: (String) -> Unit,
    onLogHabit: (Int) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val layoutMetrics = rememberResponsiveMetrics()
    val plumAccent = adaptivePlumAccent()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("growth_goal_card_${goal.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (goal.isPrivate) plumAccent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(layoutMetrics.cardInnerPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = goal.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (goal.isPrivate) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = "Private Goal",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Text(
                        text = "$memberName • ${goal.pillar.displayName} • ${goal.habitCadence.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (linkedBookTitle.isNotBlank()) {
                        Text(
                            text = "Companion Book: $linkedBookTitle",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = "${goal.streakDays}d streak",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            maxLines = 1
                        )
                    }
                }
            }

            if (goal.habitPrompt.isNotBlank()) {
                Text(
                    text = "Habit: ${goal.habitPrompt}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Weekly Focus: ${goal.loggedMinutesThisWeek} / ${goal.targetMinutesPerWeek} min",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        text = "${goal.completedMilestonesCount}/${goal.milestones.size} milestones",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                LinearProgressIndicator(
                    progress = { goal.milestoneProgressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            if (goal.milestones.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    goal.milestones.forEach { step ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleMilestone(step.id) }
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = step.isCompleted,
                                onCheckedChange = { onToggleMilestone(step.id) }
                            )
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = { onLogHabit(20) },
                    label = {
                        Text(
                            text = "Log Habit (+20m)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Growth Goal")
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Growth Goal")
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyReflectionNoteCard(
    note: StudyReflectionNote,
    memberName: String,
    bookTitle: String,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val layoutMetrics = rememberResponsiveMetrics()
    val plumAccent = adaptivePlumAccent()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("study_note_card_${note.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (note.isPrivate) plumAccent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(layoutMetrics.cardInnerPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = note.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (note.isPrivate) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = "Private Note",
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    val meta = buildList {
                        add(memberName)
                        add(note.noteType.displayName)
                        if (bookTitle.isNotBlank()) add(bookTitle)
                        if (note.pageReference.isNotBlank()) add(note.pageReference)
                    }.joinToString(" • ")
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Default.PushPin,
                        contentDescription = if (note.isPinned) "Unpin" else "Pin",
                        tint = if (note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                }
            }

            if (note.quoteOrHighlight.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "“${note.quoteOrHighlight}”",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic
                    )
                }
            }

            if (note.reflectionBody.isNotBlank()) {
                Text(
                    text = note.reflectionBody,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (note.actionItem.isNotBlank()) {
                Text(
                    text = "Action Takeaway: ${note.actionItem}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Note")
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Note")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiLibraryStudyMentorCard(
    aiBookRecommendations: List<AiLibraryBookRecommendation>,
    aiStudyPlan: AiPersonalStudyPlan?,
    isGenerating: Boolean,
    errorMessage: String?,
    onRequestBookRecommendations: (String) -> Unit,
    onRequestStudyPlan: (GrowthPillar, String) -> Unit,
    onAddRecommendedBookToLibrary: (AiLibraryBookRecommendation) -> Unit,
    onSaveStudyPlanAsGoal: (AiPersonalStudyPlan) -> Unit
) {
    val layoutMetrics = rememberResponsiveMetrics()
    val sageAccent = adaptiveSageAccent()

    var customTopic by remember { mutableStateOf("") }
    var selectedPillar by remember { mutableStateOf(GrowthPillar.INTELLECTUAL) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_library_mentor_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, sageAccent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(layoutMetrics.cardInnerPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Library & Personal Growth Mentor",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tailored book recommendations and 4-milestone study plans grounded in your home shelves",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = customTopic,
                onValueChange = { customTopic = it },
                label = { Text("Focus Interest or Skill Goal (optional)") },
                placeholder = { Text("e.g., Leadership, Python, Kids astronomy, Mindful parenting...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(GrowthPillar.entries, key = { it.name }) { pillar ->
                    FilterChip(
                        selected = selectedPillar == pillar,
                        onClick = { selectedPillar = pillar },
                        label = { Text(pillar.displayName) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onRequestBookRecommendations(customTopic) },
                    enabled = !isGenerating,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_recommend_books_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("AI Book Picks", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onRequestStudyPlan(selectedPillar, customTopic) },
                    enabled = !isGenerating,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_study_plan_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("AI Study Plan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (isGenerating) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Consulting your home library & study areas...", style = MaterialTheme.typography.bodySmall)
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (aiBookRecommendations.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Text("Recommended for Your Home Library", fontWeight = FontWeight.Bold)
                aiBookRecommendations.forEach { rec ->
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("${rec.recommendedTitle} — ${rec.author}", fontWeight = FontWeight.Bold)
                            Text(
                                "For: ${rec.targetMemberName} • Area: ${rec.suggestedStudyAreaName} • ${rec.dailyReadingHabitMinutes}m/day",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(rec.whyItFits, style = MaterialTheme.typography.bodySmall)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { onAddRecommendedBookToLibrary(rec) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add to Library Shelf")
                                }
                            }
                        }
                    }
                }
            }

            if (aiStudyPlan != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(aiStudyPlan.planTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Weekly Target: ${aiStudyPlan.weeklyTargetMinutes}m • Area: ${aiStudyPlan.recommendedStudyArea}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("Daily Habit: ${aiStudyPlan.dailyHabitPrompt}", style = MaterialTheme.typography.bodySmall)
                        aiStudyPlan.milestones.forEachIndexed { i, ms ->
                            Text("${i + 1}. $ms", style = MaterialTheme.typography.bodySmall)
                        }
                        if (aiStudyPlan.mentorEncouragement.isNotBlank()) {
                            Text(
                                aiStudyPlan.mentorEncouragement,
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = { onSaveStudyPlanAsGoal(aiStudyPlan) },
                                modifier = Modifier.heightIn(min = 44.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Save as Active Growth Goal")
                            }
                        }
                    }
                }
            }
        }
    }
}
