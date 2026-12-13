package com.example.familyos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.familyos.model.BookCategory
import com.example.familyos.model.BookFormat
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GrowthGoalStatus
import com.example.familyos.model.GrowthMilestoneStep
import com.example.familyos.model.GrowthPillar
import com.example.familyos.model.HabitCadence
import com.example.familyos.model.LibraryBook
import com.example.familyos.model.PersonalGrowthGoal
import com.example.familyos.model.ReadingStatus
import com.example.familyos.model.StudyArea
import com.example.familyos.model.StudyAreaStatus
import com.example.familyos.model.StudyEnvironmentType
import com.example.familyos.model.StudyEquipmentItem
import com.example.familyos.model.StudyNoteType
import com.example.familyos.model.StudyReflectionNote
import com.example.familyos.ui.components.AdaptiveFormDialog
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditLibraryBookDialog(
    initialBook: LibraryBook? = null,
    familyMembers: List<FamilyMember>,
    studyAreas: List<StudyArea>,
    todayEpochDay: Long,
    onDismiss: () -> Unit,
    onSave: (LibraryBook) -> Unit
) {
    var title by remember { mutableStateOf(initialBook?.title.orEmpty()) }
    var author by remember { mutableStateOf(initialBook?.author.orEmpty()) }
    var category by remember { mutableStateOf(initialBook?.category ?: BookCategory.PERSONAL_GROWTH) }
    var format by remember { mutableStateOf(initialBook?.format ?: BookFormat.PAPERBACK) }
    var shelfLocation by remember { mutableStateOf(initialBook?.shelfLocation ?: "Living Room Main Bookcase") }
    var studyAreaId by remember { mutableStateOf(initialBook?.studyAreaId ?: studyAreas.firstOrNull()?.id.orEmpty()) }
    var totalPagesText by remember { mutableStateOf((initialBook?.totalPages ?: 280).toString()) }
    var currentPageText by remember { mutableStateOf((initialBook?.currentPage ?: 0).toString()) }
    var readingStatus by remember { mutableStateOf(initialBook?.readingStatus ?: ReadingStatus.TO_READ) }
    var ownerMemberId by remember { mutableStateOf(initialBook?.ownerMemberId ?: "all") }
    var currentReaderMemberId by remember { mutableStateOf(initialBook?.currentReaderMemberId.orEmpty()) }
    var borrowerName by remember { mutableStateOf(initialBook?.borrowerName.orEmpty()) }
    var lendingDaysText by remember {
        val daysLeft = initialBook?.dueDateEpochDay?.let { (it - todayEpochDay).toInt() } ?: 14
        mutableStateOf(daysLeft.toString())
    }
    var keyTakeaway by remember { mutableStateOf(initialBook?.keyTakeaway.orEmpty()) }
    var tagsText by remember { mutableStateOf(initialBook?.tags?.joinToString(", ").orEmpty()) }
    var isFavorite by remember { mutableStateOf(initialBook?.isFavorite ?: false) }
    var isPrivate by remember { mutableStateOf(initialBook?.isPrivate ?: false) }

    AdaptiveFormDialog(
        onDismissRequest = onDismiss,
        title = if (initialBook == null) "Add Book to Home Library" else "Edit Library Book",
        subtitle = "Catalog shelf location, reading progress, lending status & privacy",
        footer = {
            com.example.familyos.ui.components.AdaptiveDialogActionFooter(
                cancelLabel = "Cancel",
                confirmLabel = "Save Book",
                onCancel = onDismiss,
                onConfirm = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isNotEmpty()) {
                        val totalP = (totalPagesText.toIntOrNull() ?: 250).coerceAtLeast(1)
                        val currP = (currentPageText.toIntOrNull() ?: 0).coerceIn(0, totalP)
                        val trimmedBorrower = borrowerName.trim()
                        val dueDays = lendingDaysText.toLongOrNull() ?: 14L
                        val book = LibraryBook(
                            id = initialBook?.id ?: "book_${UUID.randomUUID().toString().take(8)}",
                            title = cleanTitle,
                            author = author.trim().ifBlank { "Unknown Author" },
                            isbn = initialBook?.isbn.orEmpty(),
                            category = category,
                            format = format,
                            shelfLocation = shelfLocation.trim().ifBlank { "Home Bookcase" },
                            studyAreaId = studyAreaId,
                            totalPages = totalP,
                            currentPage = currP,
                            readingStatus = readingStatus,
                            ownerMemberId = if (isPrivate && currentReaderMemberId.isNotBlank()) currentReaderMemberId else ownerMemberId,
                            currentReaderMemberId = currentReaderMemberId,
                            borrowerName = trimmedBorrower,
                            borrowedDateEpochDay = if (trimmedBorrower.isNotBlank()) (initialBook?.borrowedDateEpochDay ?: todayEpochDay) else null,
                            dueDateEpochDay = if (trimmedBorrower.isNotBlank()) todayEpochDay + dueDays else null,
                            rating = initialBook?.rating ?: 5,
                            keyTakeaway = keyTakeaway.trim(),
                            tags = tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() },
                            isFavorite = isFavorite,
                            isPrivate = isPrivate,
                            createdByUid = initialBook?.createdByUid.orEmpty(),
                            visibleToUids = initialBook?.visibleToUids.orEmpty(),
                            updatedAtEpochMillis = System.currentTimeMillis()
                        )
                        onSave(book)
                    }
                },
                confirmEnabled = title.trim().isNotEmpty(),
                confirmTestTag = "save_book_button"
            )
        }
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Book Title *") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("book_title_input")
        )
        OutlinedTextField(
            value = author,
            onValueChange = { author = it },
            label = { Text("Author") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("book_author_input")
        )

        Text("Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BookCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat.displayName) }
                )
            }
        }

        Text("Format & Reading Status", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BookFormat.entries.forEach { fmt ->
                FilterChip(
                    selected = format == fmt,
                    onClick = { format = fmt },
                    label = { Text(fmt.displayName) }
                )
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ReadingStatus.entries.forEach { status ->
                FilterChip(
                    selected = readingStatus == status,
                    onClick = { readingStatus = status },
                    label = { Text(status.displayName) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = currentPageText,
                onValueChange = { currentPageText = it.filter { c -> c.isDigit() } },
                label = { Text("Current Page") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = totalPagesText,
                onValueChange = { totalPagesText = it.filter { c -> c.isDigit() } },
                label = { Text("Total Pages") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = shelfLocation,
            onValueChange = { shelfLocation = it },
            label = { Text("Shelf / Bookcase Location") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (studyAreas.isNotEmpty()) {
            Text("Linked Home Study Area", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                studyAreas.forEach { area ->
                    FilterChip(
                        selected = studyAreaId == area.id,
                        onClick = { studyAreaId = area.id },
                        label = { Text(area.name) }
                    )
                }
            }
        }

        Text("Active Reader / Owner", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterChip(
                selected = ownerMemberId == "all",
                onClick = { ownerMemberId = "all" },
                label = { Text("Shared Family Shelf") }
            )
            familyMembers.forEach { member ->
                FilterChip(
                    selected = currentReaderMemberId == member.id || ownerMemberId == member.id,
                    onClick = {
                        currentReaderMemberId = member.id
                        if (isPrivate) ownerMemberId = member.id
                    },
                    label = { Text(member.name) }
                )
            }
        }

        HorizontalDivider()
        Text("Lending Tracker (Optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = borrowerName,
                onValueChange = { borrowerName = it },
                label = { Text("Lent To (Borrower)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1.4f)
            )
            OutlinedTextField(
                value = lendingDaysText,
                onValueChange = { lendingDaysText = it.filter { c -> c.isDigit() || c == '-' } },
                label = { Text("Due Days") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = keyTakeaway,
            onValueChange = { keyTakeaway = it },
            label = { Text("Key Takeaway / Study Note") },
            minLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = tagsText,
            onValueChange = { tagsText = it },
            label = { Text("Tags (comma-separated)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Favorite Book on Shelf")
            Switch(checked = isFavorite, onCheckedChange = { isFavorite = it })
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Private Personal Reading", fontWeight = FontWeight.Medium)
                Text(
                    "Hide from shared family catalog",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditStudyAreaDialog(
    initialArea: StudyArea? = null,
    familyMembers: List<FamilyMember>,
    onDismiss: () -> Unit,
    onSave: (StudyArea) -> Unit
) {
    var name by remember { mutableStateOf(initialArea?.name.orEmpty()) }
    var roomLocation by remember { mutableStateOf(initialArea?.roomLocation.orEmpty()) }
    var environmentType by remember { mutableStateOf(initialArea?.environmentType ?: StudyEnvironmentType.DEEP_FOCUS_DESK) }
    var status by remember { mutableStateOf(initialArea?.status ?: StudyAreaStatus.AVAILABLE) }
    var capacityText by remember { mutableStateOf((initialArea?.capacity ?: 1).toString()) }
    var noiseLevelLabel by remember { mutableStateOf(initialArea?.noiseLevelLabel ?: "Silent Focus Zone") }
    var lightingProfile by remember { mutableStateOf(initialArea?.lightingProfile ?: "Warm Task Lamp + Natural Light") }
    var quietHoursSchedule by remember { mutableStateOf(initialArea?.quietHoursSchedule ?: "19:00 - 21:30 Daily") }
    var assignedMemberId by remember { mutableStateOf(initialArea?.assignedMemberId.orEmpty()) }
    var currentSessionTopic by remember { mutableStateOf(initialArea?.currentSessionTopic.orEmpty()) }
    var notes by remember { mutableStateOf(initialArea?.notes.orEmpty()) }
    val checklist = remember {
        mutableStateListOf<StudyEquipmentItem>().apply {
            addAll(
                initialArea?.equipmentChecklist ?: listOf(
                    StudyEquipmentItem("eq_1", "Warm Task Lamp", true),
                    StudyEquipmentItem("eq_2", "Power Outlet & Charger", true),
                    StudyEquipmentItem("eq_3", "Notebook & Pens", true)
                )
            )
        }
    }
    var newEquipmentLabel by remember { mutableStateOf("") }

    AdaptiveFormDialog(
        onDismissRequest = onDismiss,
        title = if (initialArea == null) "Add Home Study Area" else "Edit Study Area",
        subtitle = "Configure quiet hours, lighting ergonomics & equipment readiness",
        footer = {
            com.example.familyos.ui.components.AdaptiveDialogActionFooter(
                cancelLabel = "Cancel",
                confirmLabel = "Save Study Area",
                onCancel = onDismiss,
                onConfirm = {
                    val cleanName = name.trim()
                    if (cleanName.isNotEmpty()) {
                        val readyPct = if (checklist.isEmpty()) 100 else {
                            ((checklist.count { it.isReady }.toFloat() / checklist.size.toFloat()) * 100f).toInt()
                        }
                        val area = StudyArea(
                            id = initialArea?.id ?: "study_area_${UUID.randomUUID().toString().take(8)}",
                            name = cleanName,
                            roomLocation = roomLocation.trim().ifBlank { "Home Study" },
                            environmentType = environmentType,
                            status = status,
                            capacity = (capacityText.toIntOrNull() ?: 1).coerceIn(1, 12),
                            noiseLevelLabel = noiseLevelLabel.trim().ifBlank { "Quiet Zone" },
                            lightingProfile = lightingProfile.trim().ifBlank { "Warm Task Lighting" },
                            equipmentChecklist = checklist.toList(),
                            assignedMemberId = assignedMemberId,
                            currentSessionTopic = currentSessionTopic.trim(),
                            quietHoursSchedule = quietHoursSchedule.trim().ifBlank { "19:00 - 21:00 Daily" },
                            nextScheduledBlockEpochMillis = initialArea?.nextScheduledBlockEpochMillis,
                            readinessScore = readyPct,
                            notes = notes.trim(),
                            updatedAtEpochMillis = System.currentTimeMillis()
                        )
                        onSave(area)
                    }
                },
                confirmEnabled = name.trim().isNotEmpty(),
                confirmTestTag = "save_study_area_button"
            )
        }
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Study Area Name *") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("study_area_name_input")
        )
        OutlinedTextField(
            value = roomLocation,
            onValueChange = { roomLocation = it },
            label = { Text("Room / Zone Location") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Text("Environment Type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StudyEnvironmentType.entries.forEach { env ->
                FilterChip(
                    selected = environmentType == env,
                    onClick = { environmentType = env },
                    label = { Text(env.displayName) }
                )
            }
        }

        Text("Current Status", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StudyAreaStatus.entries.forEach { st ->
                FilterChip(
                    selected = status == st,
                    onClick = { status = st },
                    label = { Text(st.displayName) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = capacityText,
                onValueChange = { capacityText = it.filter { c -> c.isDigit() } },
                label = { Text("Seats") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(0.7f)
            )
            OutlinedTextField(
                value = quietHoursSchedule,
                onValueChange = { quietHoursSchedule = it },
                label = { Text("Quiet Hours Window") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1.5f)
            )
        }

        OutlinedTextField(
            value = lightingProfile,
            onValueChange = { lightingProfile = it },
            label = { Text("Lighting & Ergonomics Profile") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = noiseLevelLabel,
            onValueChange = { noiseLevelLabel = it },
            label = { Text("Acoustic / Noise Level") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = currentSessionTopic,
            onValueChange = { currentSessionTopic = it },
            label = { Text("Current / Next Focus Topic") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Text("Assigned / Reserved Member", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterChip(
                selected = assignedMemberId.isBlank(),
                onClick = { assignedMemberId = "" },
                label = { Text("Open to Any Member") }
            )
            familyMembers.forEach { member ->
                FilterChip(
                    selected = assignedMemberId == member.id,
                    onClick = { assignedMemberId = member.id },
                    label = { Text(member.name) }
                )
            }
        }

        HorizontalDivider()
        Text("Study Station Equipment Checklist", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        checklist.forEachIndexed { index, item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = item.isReady,
                    onCheckedChange = { checked ->
                        checklist[index] = item.copy(isReady = checked)
                    }
                )
                Text(item.label, modifier = Modifier.weight(1f))
                IconButton(
                    onClick = { checklist.removeAt(index) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove equipment")
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = newEquipmentLabel,
                onValueChange = { newEquipmentLabel = it },
                label = { Text("Add Equipment Item") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    val clean = newEquipmentLabel.trim()
                    if (clean.isNotEmpty()) {
                        checklist.add(StudyEquipmentItem("eq_${UUID.randomUUID().toString().take(6)}", clean, true))
                        newEquipmentLabel = ""
                    }
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add equipment")
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Environment & Ritual Notes") },
            minLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditGrowthGoalDialog(
    initialGoal: PersonalGrowthGoal? = null,
    familyMembers: List<FamilyMember>,
    libraryBooks: List<LibraryBook>,
    studyAreas: List<StudyArea>,
    activeMemberId: String,
    onDismiss: () -> Unit,
    onSave: (PersonalGrowthGoal) -> Unit
) {
    var title by remember { mutableStateOf(initialGoal?.title.orEmpty()) }
    var memberId by remember {
        mutableStateOf(
            initialGoal?.memberId?.ifBlank { activeMemberId }
                ?: activeMemberId.ifBlank { familyMembers.firstOrNull()?.id.orEmpty() }
        )
    }
    var pillar by remember { mutableStateOf(initialGoal?.pillar ?: GrowthPillar.INTELLECTUAL) }
    var targetSkillOrOutcome by remember { mutableStateOf(initialGoal?.targetSkillOrOutcome.orEmpty()) }
    var linkedBookId by remember { mutableStateOf(initialGoal?.linkedBookId.orEmpty()) }
    var preferredStudyAreaId by remember { mutableStateOf(initialGoal?.preferredStudyAreaId ?: studyAreas.firstOrNull()?.id.orEmpty()) }
    var habitPrompt by remember { mutableStateOf(initialGoal?.habitPrompt ?: "20 minutes of distraction-free study") }
    var habitCadence by remember { mutableStateOf(initialGoal?.habitCadence ?: HabitCadence.DAILY) }
    var targetMinutesText by remember { mutableStateOf((initialGoal?.targetMinutesPerWeek ?: 150).toString()) }
    var rewardPointsText by remember { mutableStateOf((initialGoal?.rewardPointsOnCompletion ?: 30).toString()) }
    var isPrivate by remember { mutableStateOf(initialGoal?.isPrivate ?: false) }

    val milestones = remember {
        mutableStateListOf<GrowthMilestoneStep>().apply {
            addAll(
                initialGoal?.milestones ?: listOf(
                    GrowthMilestoneStep("ms_1", "Complete foundational chapters & take outline notes", false),
                    GrowthMilestoneStep("ms_2", "Practice core skill in 3 focused sessions", false),
                    GrowthMilestoneStep("ms_3", "Apply takeaway in a real family or personal project", false)
                )
            )
        }
    }
    var newMilestoneTitle by remember { mutableStateOf("") }

    AdaptiveFormDialog(
        onDismissRequest = onDismiss,
        title = if (initialGoal == null) "New Personal Growth Goal" else "Edit Growth Goal",
        subtitle = "Set weekly study targets, daily practice habits & actionable milestones",
        footer = {
            com.example.familyos.ui.components.AdaptiveDialogActionFooter(
                cancelLabel = "Cancel",
                confirmLabel = "Save Goal",
                onCancel = onDismiss,
                onConfirm = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isNotEmpty()) {
                        val goal = PersonalGrowthGoal(
                            id = initialGoal?.id ?: "goal_${UUID.randomUUID().toString().take(8)}",
                            memberId = memberId,
                            title = cleanTitle,
                            pillar = pillar,
                            status = initialGoal?.status ?: GrowthGoalStatus.ACTIVE,
                            targetSkillOrOutcome = targetSkillOrOutcome.trim(),
                            linkedBookId = linkedBookId,
                            preferredStudyAreaId = preferredStudyAreaId,
                            habitPrompt = habitPrompt.trim(),
                            habitCadence = habitCadence,
                            targetMinutesPerWeek = (targetMinutesText.toIntOrNull() ?: 150).coerceIn(15, 2000),
                            loggedMinutesThisWeek = initialGoal?.loggedMinutesThisWeek ?: 0,
                            totalLoggedMinutes = initialGoal?.totalLoggedMinutes ?: 0,
                            streakDays = initialGoal?.streakDays ?: 0,
                            lastCompletedEpochDay = initialGoal?.lastCompletedEpochDay,
                            targetDateEpochDay = initialGoal?.targetDateEpochDay,
                            rewardPointsOnCompletion = (rewardPointsText.toIntOrNull() ?: 30).coerceIn(5, 500),
                            milestones = milestones.toList(),
                            reflectionSummary = initialGoal?.reflectionSummary.orEmpty(),
                            isPrivate = isPrivate,
                            createdByUid = initialGoal?.createdByUid.orEmpty(),
                            visibleToUids = initialGoal?.visibleToUids.orEmpty(),
                            updatedAtEpochMillis = System.currentTimeMillis()
                        )
                        onSave(goal)
                    }
                },
                confirmEnabled = title.trim().isNotEmpty(),
                confirmTestTag = "save_growth_goal_button"
            )
        }
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Growth Goal / Skill Path Title *") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("growth_goal_title_input")
        )

        Text("Family Member", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            familyMembers.forEach { member ->
                FilterChip(
                    selected = memberId == member.id,
                    onClick = { memberId = member.id },
                    label = { Text(member.name) }
                )
            }
        }

        Text("Development Pillar", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            GrowthPillar.entries.forEach { p ->
                FilterChip(
                    selected = pillar == p,
                    onClick = { pillar = p },
                    label = { Text(p.displayName) }
                )
            }
        }

        OutlinedTextField(
            value = targetSkillOrOutcome,
            onValueChange = { targetSkillOrOutcome = it },
            label = { Text("Target Skill or Outcome") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = habitPrompt,
            onValueChange = { habitPrompt = it },
            label = { Text("Daily / Weekly Habit Prompt") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Text("Habit Cadence", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HabitCadence.entries.forEach { cad ->
                FilterChip(
                    selected = habitCadence == cad,
                    onClick = { habitCadence = cad },
                    label = { Text(cad.displayName) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = targetMinutesText,
                onValueChange = { targetMinutesText = it.filter { c -> c.isDigit() } },
                label = { Text("Weekly Target (min)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = rewardPointsText,
                onValueChange = { rewardPointsText = it.filter { c -> c.isDigit() } },
                label = { Text("Milestone Points") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
        }

        if (libraryBooks.isNotEmpty()) {
            Text("Companion Library Book (Optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = linkedBookId.isBlank(),
                    onClick = { linkedBookId = "" },
                    label = { Text("None") }
                )
                libraryBooks.take(8).forEach { book ->
                    FilterChip(
                        selected = linkedBookId == book.id,
                        onClick = { linkedBookId = book.id },
                        label = { Text(book.title) }
                    )
                }
            }
        }

        HorizontalDivider()
        Text("Actionable Milestones", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        milestones.forEachIndexed { index, step ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = step.isCompleted,
                    onCheckedChange = { checked ->
                        milestones[index] = step.copy(isCompleted = checked)
                    }
                )
                Text(step.title, modifier = Modifier.weight(1f))
                IconButton(
                    onClick = { milestones.removeAt(index) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete milestone")
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = newMilestoneTitle,
                onValueChange = { newMilestoneTitle = it },
                label = { Text("Add Milestone Step") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    val clean = newMilestoneTitle.trim()
                    if (clean.isNotEmpty()) {
                        milestones.add(GrowthMilestoneStep("ms_${UUID.randomUUID().toString().take(6)}", clean, false))
                        newMilestoneTitle = ""
                    }
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add milestone")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Private Personal Goal", fontWeight = FontWeight.Medium)
                Text(
                    "Visible only to you when private mode is enabled",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditStudyNoteDialog(
    initialNote: StudyReflectionNote? = null,
    familyMembers: List<FamilyMember>,
    libraryBooks: List<LibraryBook>,
    growthGoals: List<PersonalGrowthGoal>,
    activeMemberId: String,
    todayEpochDay: Long,
    onDismiss: () -> Unit,
    onSave: (StudyReflectionNote) -> Unit
) {
    var title by remember { mutableStateOf(initialNote?.title.orEmpty()) }
    var noteType by remember { mutableStateOf(initialNote?.noteType ?: StudyNoteType.BOOK_HIGHLIGHT) }
    var memberId by remember {
        mutableStateOf(
            initialNote?.memberId?.ifBlank { activeMemberId }
                ?: activeMemberId.ifBlank { familyMembers.firstOrNull()?.id.orEmpty() }
        )
    }
    var bookId by remember { mutableStateOf(initialNote?.bookId.orEmpty()) }
    val growthGoalId by remember { mutableStateOf(initialNote?.growthGoalId ?: growthGoals.firstOrNull()?.id.orEmpty()) }
    var quoteOrHighlight by remember { mutableStateOf(initialNote?.quoteOrHighlight.orEmpty()) }
    var pageReference by remember { mutableStateOf(initialNote?.pageReference.orEmpty()) }
    var reflectionBody by remember { mutableStateOf(initialNote?.reflectionBody.orEmpty()) }
    var actionItem by remember { mutableStateOf(initialNote?.actionItem.orEmpty()) }
    var tagsText by remember { mutableStateOf(initialNote?.tags?.joinToString(", ").orEmpty()) }
    var isPinned by remember { mutableStateOf(initialNote?.isPinned ?: false) }
    var isPrivate by remember { mutableStateOf(initialNote?.isPrivate ?: false) }

    AdaptiveFormDialog(
        onDismissRequest = onDismiss,
        title = if (initialNote == null) "New Study Note & Reflection" else "Edit Study Note",
        subtitle = "Save book quotes, page references & personal growth reflections",
        footer = {
            com.example.familyos.ui.components.AdaptiveDialogActionFooter(
                cancelLabel = "Cancel",
                confirmLabel = "Save Note",
                onCancel = onDismiss,
                onConfirm = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isNotEmpty()) {
                        val note = StudyReflectionNote(
                            id = initialNote?.id ?: "note_${UUID.randomUUID().toString().take(8)}",
                            memberId = memberId,
                            bookId = bookId,
                            growthGoalId = growthGoalId,
                            noteType = noteType,
                            title = cleanTitle,
                            quoteOrHighlight = quoteOrHighlight.trim(),
                            pageReference = pageReference.trim(),
                            reflectionBody = reflectionBody.trim(),
                            actionItem = actionItem.trim(),
                            tags = tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() },
                            isPinned = isPinned,
                            isPrivate = isPrivate,
                            createdByUid = initialNote?.createdByUid.orEmpty(),
                            visibleToUids = initialNote?.visibleToUids.orEmpty(),
                            createdAtEpochDay = initialNote?.createdAtEpochDay ?: todayEpochDay,
                            updatedAtEpochMillis = System.currentTimeMillis()
                        )
                        onSave(note)
                    }
                },
                confirmEnabled = title.trim().isNotEmpty(),
                confirmTestTag = "save_study_note_button"
            )
        }
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Note / Highlight Title *") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("study_note_title_input")
        )

        Text("Note Type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StudyNoteType.entries.forEach { nt ->
                FilterChip(
                    selected = noteType == nt,
                    onClick = { noteType = nt },
                    label = { Text(nt.displayName) }
                )
            }
        }

        Text("Author Member", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            familyMembers.forEach { member ->
                FilterChip(
                    selected = memberId == member.id,
                    onClick = { memberId = member.id },
                    label = { Text(member.name) }
                )
            }
        }

        if (libraryBooks.isNotEmpty()) {
            Text("Linked Book", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = bookId.isBlank(),
                    onClick = { bookId = "" },
                    label = { Text("General Reflection") }
                )
                libraryBooks.take(8).forEach { book ->
                    FilterChip(
                        selected = bookId == book.id,
                        onClick = { bookId = book.id },
                        label = { Text(book.title) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = quoteOrHighlight,
            onValueChange = { quoteOrHighlight = it },
            label = { Text("Book Quote / Highlighted Passage") },
            minLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = pageReference,
            onValueChange = { pageReference = it },
            label = { Text("Page / Chapter Reference (e.g., p. 42)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = reflectionBody,
            onValueChange = { reflectionBody = it },
            label = { Text("Personal Reflection & Insight") },
            minLines = 3,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = actionItem,
            onValueChange = { actionItem = it },
            label = { Text("Concrete Action Item / Practice Step") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = tagsText,
            onValueChange = { tagsText = it },
            label = { Text("Tags (comma-separated)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Pin to Top of Study Journal")
            Switch(checked = isPinned, onCheckedChange = { isPinned = it })
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Private Reflection Entry", fontWeight = FontWeight.Medium)
                Text(
                    "Keep this journal note private to you",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
        }
    }
}
