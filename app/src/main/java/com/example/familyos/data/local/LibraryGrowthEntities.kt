package com.example.familyos.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.familyos.model.BookCategory
import com.example.familyos.model.BookFormat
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
import com.example.familyos.model.StudySessionLog
import org.json.JSONArray
import org.json.JSONObject

object LibraryGrowthJsonCodec {
    fun encodeStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    fun decodeStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeEquipmentList(list: List<StudyEquipmentItem>): String {
        val arr = JSONArray()
        list.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("label", item.label)
            obj.put("isReady", item.isReady)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeEquipmentList(raw: String): List<StudyEquipmentItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val label = obj.optString("label").trim()
                    if (label.isNotBlank()) {
                        add(
                            StudyEquipmentItem(
                                id = obj.optString("id").ifBlank { "eq_$i" },
                                label = label,
                                isReady = obj.optBoolean("isReady", true)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeMilestonesList(list: List<GrowthMilestoneStep>): String {
        val arr = JSONArray()
        list.forEach { step ->
            val obj = JSONObject()
            obj.put("id", step.id)
            obj.put("title", step.title)
            obj.put("isCompleted", step.isCompleted)
            if (step.completedAtEpochDay != null) {
                obj.put("completedAtEpochDay", step.completedAtEpochDay)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeMilestonesList(raw: String): List<GrowthMilestoneStep> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    if (title.isNotBlank()) {
                        val completedDay = if (obj.has("completedAtEpochDay") && !obj.isNull("completedAtEpochDay")) {
                            obj.optLong("completedAtEpochDay").takeIf { it > 0L }
                        } else null
                        add(
                            GrowthMilestoneStep(
                                id = obj.optString("id").ifBlank { "ms_$i" },
                                title = title,
                                isCompleted = obj.optBoolean("isCompleted", false),
                                completedAtEpochDay = completedDay
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}

@Entity(
    tableName = "library_books",
    indices = [
        Index(value = ["readingStatus"]),
        Index(value = ["ownerMemberId"]),
        Index(value = ["currentReaderMemberId"]),
        Index(value = ["studyAreaId"])
    ]
)
data class LibraryBookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String,
    val isbn: String,
    val categoryName: String,
    val formatName: String,
    val shelfLocation: String,
    val studyAreaId: String,
    val totalPages: Int,
    val currentPage: Int,
    val readingStatus: String,
    val ownerMemberId: String,
    val currentReaderMemberId: String,
    val borrowerName: String,
    val borrowedDateEpochDay: Long?,
    val dueDateEpochDay: Long?,
    val rating: Int,
    val keyTakeaway: String,
    val tagsJson: String,
    val isFavorite: Boolean,
    val isPrivate: Boolean,
    val createdByUid: String,
    val visibleToUidsJson: String,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "study_areas",
    indices = [
        Index(value = ["status"]),
        Index(value = ["assignedMemberId"])
    ]
)
data class StudyAreaEntity(
    @PrimaryKey val id: String,
    val name: String,
    val roomLocation: String,
    val environmentTypeName: String,
    val status: String,
    val capacity: Int,
    val noiseLevelLabel: String,
    val lightingProfile: String,
    val equipmentChecklistJson: String,
    val assignedMemberId: String,
    val currentSessionTopic: String,
    val quietHoursSchedule: String,
    val nextScheduledBlockEpochMillis: Long?,
    val readinessScore: Int,
    val notes: String,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "growth_goals",
    indices = [
        Index(value = ["memberId"]),
        Index(value = ["status"]),
        Index(value = ["linkedBookId"])
    ]
)
data class PersonalGrowthGoalEntity(
    @PrimaryKey val id: String,
    val memberId: String,
    val title: String,
    val pillarName: String,
    val status: String,
    val targetSkillOrOutcome: String,
    val linkedBookId: String,
    val preferredStudyAreaId: String,
    val habitPrompt: String,
    val habitCadenceName: String,
    val targetMinutesPerWeek: Int,
    val loggedMinutesThisWeek: Int,
    val totalLoggedMinutes: Int,
    val streakDays: Int,
    val lastCompletedEpochDay: Long?,
    val targetDateEpochDay: Long?,
    val rewardPointsOnCompletion: Int,
    val milestonesJson: String,
    val reflectionSummary: String,
    val isPrivate: Boolean,
    val createdByUid: String,
    val visibleToUidsJson: String,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "study_sessions",
    indices = [
        Index(value = ["memberId"]),
        Index(value = ["studyAreaId"]),
        Index(value = ["bookId"]),
        Index(value = ["growthGoalId"]),
        Index(value = ["sessionEpochDay"])
    ]
)
data class StudySessionLogEntity(
    @PrimaryKey val id: String,
    val memberId: String,
    val studyAreaId: String,
    val bookId: String,
    val growthGoalId: String,
    val title: String,
    val durationMinutes: Int,
    val pagesRead: Int,
    val focusRating: Int,
    val pointsAwarded: Int,
    val sessionEpochDay: Long,
    val startTimeLabel: String,
    val takeawayNote: String,
    val isPrivate: Boolean,
    val createdByUid: String,
    val visibleToUidsJson: String,
    val updatedAtEpochMillis: Long
)

@Entity(
    tableName = "study_notes",
    indices = [
        Index(value = ["memberId"]),
        Index(value = ["bookId"]),
        Index(value = ["growthGoalId"]),
        Index(value = ["createdAtEpochDay"])
    ]
)
data class StudyReflectionNoteEntity(
    @PrimaryKey val id: String,
    val memberId: String,
    val bookId: String,
    val growthGoalId: String,
    val noteTypeName: String,
    val title: String,
    val quoteOrHighlight: String,
    val pageReference: String,
    val reflectionBody: String,
    val actionItem: String,
    val tagsJson: String,
    val isPinned: Boolean,
    val isPrivate: Boolean,
    val createdByUid: String,
    val visibleToUidsJson: String,
    val createdAtEpochDay: Long,
    val updatedAtEpochMillis: Long
)

fun LibraryBookEntity.toModel(): LibraryBook {
    return LibraryBook(
        id = id,
        title = title,
        author = author,
        isbn = isbn,
        category = runCatching { BookCategory.valueOf(categoryName) }.getOrDefault(BookCategory.PERSONAL_GROWTH),
        format = runCatching { BookFormat.valueOf(formatName) }.getOrDefault(BookFormat.PAPERBACK),
        shelfLocation = shelfLocation,
        studyAreaId = studyAreaId,
        totalPages = totalPages,
        currentPage = currentPage,
        readingStatus = runCatching { ReadingStatus.valueOf(readingStatus) }.getOrDefault(ReadingStatus.TO_READ),
        ownerMemberId = ownerMemberId,
        currentReaderMemberId = currentReaderMemberId,
        borrowerName = borrowerName,
        borrowedDateEpochDay = borrowedDateEpochDay,
        dueDateEpochDay = dueDateEpochDay,
        rating = rating,
        keyTakeaway = keyTakeaway,
        tags = LibraryGrowthJsonCodec.decodeStringList(tagsJson),
        isFavorite = isFavorite,
        isPrivate = isPrivate,
        createdByUid = createdByUid,
        visibleToUids = LibraryGrowthJsonCodec.decodeStringList(visibleToUidsJson),
        updatedAtEpochMillis = updatedAtEpochMillis
    )
}

fun LibraryBook.toEntity(): LibraryBookEntity {
    return LibraryBookEntity(
        id = id,
        title = title,
        author = author,
        isbn = isbn,
        categoryName = category.name,
        formatName = format.name,
        shelfLocation = shelfLocation,
        studyAreaId = studyAreaId,
        totalPages = totalPages,
        currentPage = currentPage,
        readingStatus = readingStatus.name,
        ownerMemberId = ownerMemberId,
        currentReaderMemberId = currentReaderMemberId,
        borrowerName = borrowerName,
        borrowedDateEpochDay = borrowedDateEpochDay,
        dueDateEpochDay = dueDateEpochDay,
        rating = rating,
        keyTakeaway = keyTakeaway,
        tagsJson = LibraryGrowthJsonCodec.encodeStringList(tags),
        isFavorite = isFavorite,
        isPrivate = isPrivate,
        createdByUid = createdByUid,
        visibleToUidsJson = LibraryGrowthJsonCodec.encodeStringList(visibleToUids),
        updatedAtEpochMillis = updatedAtEpochMillis
    )
}

fun StudyAreaEntity.toModel(): StudyArea {
    return StudyArea(
        id = id,
        name = name,
        roomLocation = roomLocation,
        environmentType = runCatching { StudyEnvironmentType.valueOf(environmentTypeName) }
            .getOrDefault(StudyEnvironmentType.DEEP_FOCUS_DESK),
        status = runCatching { StudyAreaStatus.valueOf(status) }.getOrDefault(StudyAreaStatus.AVAILABLE),
        capacity = capacity,
        noiseLevelLabel = noiseLevelLabel,
        lightingProfile = lightingProfile,
        equipmentChecklist = LibraryGrowthJsonCodec.decodeEquipmentList(equipmentChecklistJson),
        assignedMemberId = assignedMemberId,
        currentSessionTopic = currentSessionTopic,
        quietHoursSchedule = quietHoursSchedule,
        nextScheduledBlockEpochMillis = nextScheduledBlockEpochMillis,
        readinessScore = readinessScore,
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis
    )
}

fun StudyArea.toEntity(): StudyAreaEntity {
    return StudyAreaEntity(
        id = id,
        name = name,
        roomLocation = roomLocation,
        environmentTypeName = environmentType.name,
        status = status.name,
        capacity = capacity,
        noiseLevelLabel = noiseLevelLabel,
        lightingProfile = lightingProfile,
        equipmentChecklistJson = LibraryGrowthJsonCodec.encodeEquipmentList(equipmentChecklist),
        assignedMemberId = assignedMemberId,
        currentSessionTopic = currentSessionTopic,
        quietHoursSchedule = quietHoursSchedule,
        nextScheduledBlockEpochMillis = nextScheduledBlockEpochMillis,
        readinessScore = readinessScore,
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis
    )
}

fun PersonalGrowthGoalEntity.toModel(): PersonalGrowthGoal {
    return PersonalGrowthGoal(
        id = id,
        memberId = memberId,
        title = title,
        pillar = runCatching { GrowthPillar.valueOf(pillarName) }.getOrDefault(GrowthPillar.INTELLECTUAL),
        status = runCatching { GrowthGoalStatus.valueOf(status) }.getOrDefault(GrowthGoalStatus.ACTIVE),
        targetSkillOrOutcome = targetSkillOrOutcome,
        linkedBookId = linkedBookId,
        preferredStudyAreaId = preferredStudyAreaId,
        habitPrompt = habitPrompt,
        habitCadence = runCatching { HabitCadence.valueOf(habitCadenceName) }.getOrDefault(HabitCadence.DAILY),
        targetMinutesPerWeek = targetMinutesPerWeek,
        loggedMinutesThisWeek = loggedMinutesThisWeek,
        totalLoggedMinutes = totalLoggedMinutes,
        streakDays = streakDays,
        lastCompletedEpochDay = lastCompletedEpochDay,
        targetDateEpochDay = targetDateEpochDay,
        rewardPointsOnCompletion = rewardPointsOnCompletion,
        milestones = LibraryGrowthJsonCodec.decodeMilestonesList(milestonesJson),
        reflectionSummary = reflectionSummary,
        isPrivate = isPrivate,
        createdByUid = createdByUid,
        visibleToUids = LibraryGrowthJsonCodec.decodeStringList(visibleToUidsJson),
        updatedAtEpochMillis = updatedAtEpochMillis
    )
}

fun PersonalGrowthGoal.toEntity(): PersonalGrowthGoalEntity {
    return PersonalGrowthGoalEntity(
        id = id,
        memberId = memberId,
        title = title,
        pillarName = pillar.name,
        status = status.name,
        targetSkillOrOutcome = targetSkillOrOutcome,
        linkedBookId = linkedBookId,
        preferredStudyAreaId = preferredStudyAreaId,
        habitPrompt = habitPrompt,
        habitCadenceName = habitCadence.name,
        targetMinutesPerWeek = targetMinutesPerWeek,
        loggedMinutesThisWeek = loggedMinutesThisWeek,
        totalLoggedMinutes = totalLoggedMinutes,
        streakDays = streakDays,
        lastCompletedEpochDay = lastCompletedEpochDay,
        targetDateEpochDay = targetDateEpochDay,
        rewardPointsOnCompletion = rewardPointsOnCompletion,
        milestonesJson = LibraryGrowthJsonCodec.encodeMilestonesList(milestones),
        reflectionSummary = reflectionSummary,
        isPrivate = isPrivate,
        createdByUid = createdByUid,
        visibleToUidsJson = LibraryGrowthJsonCodec.encodeStringList(visibleToUids),
        updatedAtEpochMillis = updatedAtEpochMillis
    )
}

fun StudySessionLogEntity.toModel(): StudySessionLog {
    return StudySessionLog(
        id = id,
        memberId = memberId,
        studyAreaId = studyAreaId,
        bookId = bookId,
        growthGoalId = growthGoalId,
        title = title,
        durationMinutes = durationMinutes,
        pagesRead = pagesRead,
        focusRating = focusRating,
        pointsAwarded = pointsAwarded,
        sessionEpochDay = sessionEpochDay,
        startTimeLabel = startTimeLabel,
        takeawayNote = takeawayNote,
        isPrivate = isPrivate,
        createdByUid = createdByUid,
        visibleToUids = LibraryGrowthJsonCodec.decodeStringList(visibleToUidsJson),
        updatedAtEpochMillis = updatedAtEpochMillis
    )
}

fun StudySessionLog.toEntity(): StudySessionLogEntity {
    return StudySessionLogEntity(
        id = id,
        memberId = memberId,
        studyAreaId = studyAreaId,
        bookId = bookId,
        growthGoalId = growthGoalId,
        title = title,
        durationMinutes = durationMinutes,
        pagesRead = pagesRead,
        focusRating = focusRating,
        pointsAwarded = pointsAwarded,
        sessionEpochDay = sessionEpochDay,
        startTimeLabel = startTimeLabel,
        takeawayNote = takeawayNote,
        isPrivate = isPrivate,
        createdByUid = createdByUid,
        visibleToUidsJson = LibraryGrowthJsonCodec.encodeStringList(visibleToUids),
        updatedAtEpochMillis = updatedAtEpochMillis
    )
}

fun StudyReflectionNoteEntity.toModel(): StudyReflectionNote {
    return StudyReflectionNote(
        id = id,
        memberId = memberId,
        bookId = bookId,
        growthGoalId = growthGoalId,
        noteType = runCatching { StudyNoteType.valueOf(noteTypeName) }.getOrDefault(StudyNoteType.BOOK_HIGHLIGHT),
        title = title,
        quoteOrHighlight = quoteOrHighlight,
        pageReference = pageReference,
        reflectionBody = reflectionBody,
        actionItem = actionItem,
        tags = LibraryGrowthJsonCodec.decodeStringList(tagsJson),
        isPinned = isPinned,
        isPrivate = isPrivate,
        createdByUid = createdByUid,
        visibleToUids = LibraryGrowthJsonCodec.decodeStringList(visibleToUidsJson),
        createdAtEpochDay = createdAtEpochDay,
        updatedAtEpochMillis = updatedAtEpochMillis
    )
}

fun StudyReflectionNote.toEntity(): StudyReflectionNoteEntity {
    return StudyReflectionNoteEntity(
        id = id,
        memberId = memberId,
        bookId = bookId,
        growthGoalId = growthGoalId,
        noteTypeName = noteType.name,
        title = title,
        quoteOrHighlight = quoteOrHighlight,
        pageReference = pageReference,
        reflectionBody = reflectionBody,
        actionItem = actionItem,
        tagsJson = LibraryGrowthJsonCodec.encodeStringList(tags),
        isPinned = isPinned,
        isPrivate = isPrivate,
        createdByUid = createdByUid,
        visibleToUidsJson = LibraryGrowthJsonCodec.encodeStringList(visibleToUids),
        createdAtEpochDay = createdAtEpochDay,
        updatedAtEpochMillis = updatedAtEpochMillis
    )
}
