package com.example.familyos.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue

object LibraryGrowthCloudPayloadMapper {
  private fun computeVisibleToUids(
    isPrivate: Boolean,
    ownerUid: String,
    memberUids: List<String>
  ): List<String> {
    val cleanOwner = ownerUid.trim()
    return if (isPrivate) {
      listOf(cleanOwner)
    } else {
      memberUids
    }
  }

  fun bookMutableFields(
    book: com.example.familyos.model.LibraryBook,
    ownerUid: String,
    memberUids: List<String>
  ): Map<String, Any> {
    val visible = computeVisibleToUids(book.isPrivate, ownerUid, memberUids)
    return mutableMapOf(
      "memberUids" to memberUids,
      "visibleToUids" to visible,
      "title" to book.title.trim().take(160).ifBlank { "Untitled Book" },
      "author" to book.author.trim().take(120),
      "isbn" to book.isbn.trim().take(40),
      "categoryName" to book.category.name,
      "formatName" to book.format.name,
      "shelfLocation" to book.shelfLocation.trim().take(120),
      "studyAreaId" to book.studyAreaId.trim().take(120),
      "totalPages" to book.totalPages.coerceIn(1, 50_000).toLong(),
      "currentPage" to book.currentPage.coerceIn(0, 50_000).toLong(),
      "readingStatus" to book.readingStatus.name,
      "ownerMemberId" to book.ownerMemberId.trim().take(120),
      "currentReaderMemberId" to book.currentReaderMemberId.trim().take(120),
      "borrowerName" to book.borrowerName.trim().take(120),
      "borrowedDateEpochDay" to (book.borrowedDateEpochDay ?: 0L),
      "dueDateEpochDay" to (book.dueDateEpochDay ?: 0L),
      "rating" to book.rating.coerceIn(0, 5).toLong(),
      "keyTakeaway" to book.keyTakeaway.trim().take(1000),
      "tags" to book.tags.take(15).map { it.trim().take(40) }.filter { it.isNotBlank() },
      "isFavorite" to book.isFavorite,
      "isPrivate" to book.isPrivate,
      "clientUpdatedAt" to book.updatedAtEpochMillis.coerceAtLeast(0L),
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun bookCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    book: com.example.familyos.model.LibraryBook
  ): Map<String, Any> = bookMutableFields(book, uid, memberUids) + mapOf(
    "userId" to uid,
    "householdId" to householdId,
    "createdAt" to FieldValue.serverTimestamp()
  )

  fun bookFromCloudMap(
    docId: String,
    data: Map<String, Any>
  ): com.example.familyos.model.LibraryBook? {
    val title = (data["title"] as? String).orEmpty().ifBlank { return null }
    val updatedTs = (data["clientUpdatedAt"] as? Number)?.toLong()?.takeIf { it > 0L }
      ?: (data["updatedAt"] as? Timestamp)?.toDate()?.time
      ?: System.currentTimeMillis()
    val borrowedDay = (data["borrowedDateEpochDay"] as? Number)?.toLong()?.takeIf { it > 0L }
    val dueDay = (data["dueDateEpochDay"] as? Number)?.toLong()?.takeIf { it > 0L }
    return com.example.familyos.model.LibraryBook(
      id = docId,
      title = title,
      author = (data["author"] as? String).orEmpty(),
      isbn = (data["isbn"] as? String).orEmpty(),
      category = com.example.familyos.model.BookCategory.entries.firstOrNull {
        it.name == (data["categoryName"] as? String)
      } ?: com.example.familyos.model.BookCategory.PERSONAL_GROWTH,
      format = com.example.familyos.model.BookFormat.entries.firstOrNull {
        it.name == (data["formatName"] as? String)
      } ?: com.example.familyos.model.BookFormat.PAPERBACK,
      shelfLocation = (data["shelfLocation"] as? String).orEmpty().ifBlank { "Main Bookcase" },
      studyAreaId = (data["studyAreaId"] as? String).orEmpty(),
      totalPages = (data["totalPages"] as? Number)?.toInt()?.coerceIn(1, 50_000) ?: 250,
      currentPage = (data["currentPage"] as? Number)?.toInt()?.coerceIn(0, 50_000) ?: 0,
      readingStatus = com.example.familyos.model.ReadingStatus.entries.firstOrNull {
        it.name == (data["readingStatus"] as? String)
      } ?: com.example.familyos.model.ReadingStatus.TO_READ,
      ownerMemberId = (data["ownerMemberId"] as? String).orEmpty().ifBlank { "all" },
      currentReaderMemberId = (data["currentReaderMemberId"] as? String).orEmpty(),
      borrowerName = (data["borrowerName"] as? String).orEmpty(),
      borrowedDateEpochDay = borrowedDay,
      dueDateEpochDay = dueDay,
      rating = (data["rating"] as? Number)?.toInt()?.coerceIn(0, 5) ?: 0,
      keyTakeaway = (data["keyTakeaway"] as? String).orEmpty(),
      tags = (data["tags"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
      isFavorite = data["isFavorite"] as? Boolean ?: false,
      isPrivate = data["isPrivate"] as? Boolean ?: false,
      createdByUid = (data["userId"] as? String).orEmpty(),
      visibleToUids = (data["visibleToUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
      updatedAtEpochMillis = updatedTs
    )
  }

  fun studyAreaMutableFields(
    area: com.example.familyos.model.StudyArea,
    memberUids: List<String>
  ): Map<String, Any> {
    val equipmentJson = com.example.familyos.data.local.LibraryGrowthJsonCodec
      .encodeEquipmentList(area.equipmentChecklist)
      .take(4000)
    return mapOf(
      "memberUids" to memberUids,
      "name" to area.name.trim().take(140).ifBlank { "Study Area" },
      "roomLocation" to area.roomLocation.trim().take(120),
      "environmentTypeName" to area.environmentType.name,
      "status" to area.status.name,
      "capacity" to area.capacity.coerceIn(1, 20).toLong(),
      "noiseLevelLabel" to area.noiseLevelLabel.trim().take(80),
      "lightingProfile" to area.lightingProfile.trim().take(120),
      "equipmentChecklistJson" to equipmentJson,
      "assignedMemberId" to area.assignedMemberId.trim().take(120),
      "currentSessionTopic" to area.currentSessionTopic.trim().take(160),
      "quietHoursSchedule" to area.quietHoursSchedule.trim().take(120),
      "nextScheduledBlockEpochMillis" to (area.nextScheduledBlockEpochMillis ?: 0L),
      "readinessScore" to area.readinessScore.coerceIn(0, 100).toLong(),
      "notes" to area.notes.trim().take(1000),
      "clientUpdatedAt" to area.updatedAtEpochMillis.coerceAtLeast(0L),
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun studyAreaCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    area: com.example.familyos.model.StudyArea
  ): Map<String, Any> = studyAreaMutableFields(area, memberUids) + mapOf(
    "userId" to uid,
    "householdId" to householdId,
    "createdAt" to FieldValue.serverTimestamp()
  )

  fun studyAreaFromCloudMap(
    docId: String,
    data: Map<String, Any>
  ): com.example.familyos.model.StudyArea? {
    val name = (data["name"] as? String).orEmpty().ifBlank { return null }
    val updatedTs = (data["clientUpdatedAt"] as? Number)?.toLong()?.takeIf { it > 0L }
      ?: (data["updatedAt"] as? Timestamp)?.toDate()?.time
      ?: System.currentTimeMillis()
    val eqJson = (data["equipmentChecklistJson"] as? String).orEmpty().ifBlank { "[]" }
    val parsedEquipment = com.example.familyos.data.local.LibraryGrowthJsonCodec.decodeEquipmentList(eqJson)
    return com.example.familyos.model.StudyArea(
      id = docId,
      name = name,
      roomLocation = (data["roomLocation"] as? String).orEmpty(),
      environmentType = com.example.familyos.model.StudyEnvironmentType.entries.firstOrNull {
        it.name == (data["environmentTypeName"] as? String)
      } ?: com.example.familyos.model.StudyEnvironmentType.DEEP_FOCUS_DESK,
      status = com.example.familyos.model.StudyAreaStatus.entries.firstOrNull {
        it.name == (data["status"] as? String)
      } ?: com.example.familyos.model.StudyAreaStatus.AVAILABLE,
      capacity = (data["capacity"] as? Number)?.toInt()?.coerceIn(1, 20) ?: 1,
      noiseLevelLabel = (data["noiseLevelLabel"] as? String).orEmpty().ifBlank { "Quiet Zone" },
      lightingProfile = (data["lightingProfile"] as? String).orEmpty(),
      equipmentChecklist = parsedEquipment,
      assignedMemberId = (data["assignedMemberId"] as? String).orEmpty(),
      currentSessionTopic = (data["currentSessionTopic"] as? String).orEmpty(),
      quietHoursSchedule = (data["quietHoursSchedule"] as? String).orEmpty(),
      nextScheduledBlockEpochMillis = (data["nextScheduledBlockEpochMillis"] as? Number)?.toLong()?.takeIf { it > 0L },
      readinessScore = (data["readinessScore"] as? Number)?.toInt()?.coerceIn(0, 100) ?: 95,
      notes = (data["notes"] as? String).orEmpty(),
      updatedAtEpochMillis = updatedTs
    )
  }

  fun growthGoalMutableFields(
    goal: com.example.familyos.model.PersonalGrowthGoal,
    ownerUid: String,
    memberUids: List<String>
  ): Map<String, Any> {
    val visible = computeVisibleToUids(goal.isPrivate, ownerUid, memberUids)
    val milestonesJson = com.example.familyos.data.local.LibraryGrowthJsonCodec
      .encodeMilestonesList(goal.milestones)
      .take(5000)
    return mapOf(
      "memberUids" to memberUids,
      "visibleToUids" to visible,
      "memberId" to goal.memberId.trim().take(120),
      "title" to goal.title.trim().take(160).ifBlank { "Growth Goal" },
      "pillarName" to goal.pillar.name,
      "status" to goal.status.name,
      "targetSkillOrOutcome" to goal.targetSkillOrOutcome.trim().take(400),
      "linkedBookId" to goal.linkedBookId.trim().take(120),
      "preferredStudyAreaId" to goal.preferredStudyAreaId.trim().take(120),
      "habitPrompt" to goal.habitPrompt.trim().take(240),
      "habitCadenceName" to goal.habitCadence.name,
      "targetMinutesPerWeek" to goal.targetMinutesPerWeek.coerceIn(10, 5000).toLong(),
      "loggedMinutesThisWeek" to goal.loggedMinutesThisWeek.coerceIn(0, 10_000).toLong(),
      "totalLoggedMinutes" to goal.totalLoggedMinutes.coerceIn(0, 500_000).toLong(),
      "streakDays" to goal.streakDays.coerceIn(0, 10_000).toLong(),
      "lastCompletedEpochDay" to (goal.lastCompletedEpochDay ?: 0L),
      "targetDateEpochDay" to (goal.targetDateEpochDay ?: 0L),
      "rewardPointsOnCompletion" to goal.rewardPointsOnCompletion.coerceIn(0, 500).toLong(),
      "milestonesJson" to milestonesJson,
      "reflectionSummary" to goal.reflectionSummary.trim().take(1000),
      "isPrivate" to goal.isPrivate,
      "clientUpdatedAt" to goal.updatedAtEpochMillis.coerceAtLeast(0L),
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun growthGoalCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    goal: com.example.familyos.model.PersonalGrowthGoal
  ): Map<String, Any> = growthGoalMutableFields(goal, uid, memberUids) + mapOf(
    "userId" to uid,
    "householdId" to householdId,
    "createdAt" to FieldValue.serverTimestamp()
  )

  fun growthGoalFromCloudMap(
    docId: String,
    data: Map<String, Any>
  ): com.example.familyos.model.PersonalGrowthGoal? {
    val title = (data["title"] as? String).orEmpty().ifBlank { return null }
    val updatedTs = (data["clientUpdatedAt"] as? Number)?.toLong()?.takeIf { it > 0L }
      ?: (data["updatedAt"] as? Timestamp)?.toDate()?.time
      ?: System.currentTimeMillis()
    val msJson = (data["milestonesJson"] as? String).orEmpty().ifBlank { "[]" }
    val parsedMilestones = com.example.familyos.data.local.LibraryGrowthJsonCodec.decodeMilestonesList(msJson)
    return com.example.familyos.model.PersonalGrowthGoal(
      id = docId,
      memberId = (data["memberId"] as? String).orEmpty(),
      title = title,
      pillar = com.example.familyos.model.GrowthPillar.entries.firstOrNull {
        it.name == (data["pillarName"] as? String)
      } ?: com.example.familyos.model.GrowthPillar.INTELLECTUAL,
      status = com.example.familyos.model.GrowthGoalStatus.entries.firstOrNull {
        it.name == (data["status"] as? String)
      } ?: com.example.familyos.model.GrowthGoalStatus.ACTIVE,
      targetSkillOrOutcome = (data["targetSkillOrOutcome"] as? String).orEmpty(),
      linkedBookId = (data["linkedBookId"] as? String).orEmpty(),
      preferredStudyAreaId = (data["preferredStudyAreaId"] as? String).orEmpty(),
      habitPrompt = (data["habitPrompt"] as? String).orEmpty(),
      habitCadence = com.example.familyos.model.HabitCadence.entries.firstOrNull {
        it.name == (data["habitCadenceName"] as? String)
      } ?: com.example.familyos.model.HabitCadence.DAILY,
      targetMinutesPerWeek = (data["targetMinutesPerWeek"] as? Number)?.toInt()?.coerceIn(10, 5000) ?: 150,
      loggedMinutesThisWeek = (data["loggedMinutesThisWeek"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
      totalLoggedMinutes = (data["totalLoggedMinutes"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
      streakDays = (data["streakDays"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
      lastCompletedEpochDay = (data["lastCompletedEpochDay"] as? Number)?.toLong()?.takeIf { it > 0L },
      targetDateEpochDay = (data["targetDateEpochDay"] as? Number)?.toLong()?.takeIf { it > 0L },
      rewardPointsOnCompletion = (data["rewardPointsOnCompletion"] as? Number)?.toInt()?.coerceIn(0, 500) ?: 25,
      milestones = parsedMilestones,
      reflectionSummary = (data["reflectionSummary"] as? String).orEmpty(),
      isPrivate = data["isPrivate"] as? Boolean ?: false,
      createdByUid = (data["userId"] as? String).orEmpty(),
      visibleToUids = (data["visibleToUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
      updatedAtEpochMillis = updatedTs
    )
  }

  fun studySessionMutableFields(
    session: com.example.familyos.model.StudySessionLog,
    ownerUid: String,
    memberUids: List<String>
  ): Map<String, Any> {
    val visible = computeVisibleToUids(session.isPrivate, ownerUid, memberUids)
    return mapOf(
      "memberUids" to memberUids,
      "visibleToUids" to visible,
      "memberId" to session.memberId.trim().take(120),
      "studyAreaId" to session.studyAreaId.trim().take(120),
      "bookId" to session.bookId.trim().take(120),
      "growthGoalId" to session.growthGoalId.trim().take(120),
      "title" to session.title.trim().take(160).ifBlank { "Focus Session" },
      "durationMinutes" to session.durationMinutes.coerceIn(1, 600).toLong(),
      "pagesRead" to session.pagesRead.coerceIn(0, 2000).toLong(),
      "focusRating" to session.focusRating.coerceIn(1, 5).toLong(),
      "pointsAwarded" to session.pointsAwarded.coerceIn(0, 200).toLong(),
      "sessionEpochDay" to session.sessionEpochDay.coerceAtLeast(0L),
      "startTimeLabel" to session.startTimeLabel.trim().take(20),
      "takeawayNote" to session.takeawayNote.trim().take(1000),
      "isPrivate" to session.isPrivate,
      "clientUpdatedAt" to session.updatedAtEpochMillis.coerceAtLeast(0L),
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun studySessionCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    session: com.example.familyos.model.StudySessionLog
  ): Map<String, Any> = studySessionMutableFields(session, uid, memberUids) + mapOf(
    "userId" to uid,
    "householdId" to householdId,
    "createdAt" to FieldValue.serverTimestamp()
  )

  fun studySessionFromCloudMap(
    docId: String,
    data: Map<String, Any>
  ): com.example.familyos.model.StudySessionLog? {
    val title = (data["title"] as? String).orEmpty().ifBlank { return null }
    val updatedTs = (data["clientUpdatedAt"] as? Number)?.toLong()?.takeIf { it > 0L }
      ?: (data["updatedAt"] as? Timestamp)?.toDate()?.time
      ?: System.currentTimeMillis()
    return com.example.familyos.model.StudySessionLog(
      id = docId,
      memberId = (data["memberId"] as? String).orEmpty(),
      studyAreaId = (data["studyAreaId"] as? String).orEmpty(),
      bookId = (data["bookId"] as? String).orEmpty(),
      growthGoalId = (data["growthGoalId"] as? String).orEmpty(),
      title = title,
      durationMinutes = (data["durationMinutes"] as? Number)?.toInt()?.coerceIn(1, 600) ?: 25,
      pagesRead = (data["pagesRead"] as? Number)?.toInt()?.coerceIn(0, 2000) ?: 0,
      focusRating = (data["focusRating"] as? Number)?.toInt()?.coerceIn(1, 5) ?: 5,
      pointsAwarded = (data["pointsAwarded"] as? Number)?.toInt()?.coerceIn(0, 200) ?: 10,
      sessionEpochDay = (data["sessionEpochDay"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
      startTimeLabel = (data["startTimeLabel"] as? String).orEmpty().ifBlank { "19:30" },
      takeawayNote = (data["takeawayNote"] as? String).orEmpty(),
      isPrivate = data["isPrivate"] as? Boolean ?: false,
      createdByUid = (data["userId"] as? String).orEmpty(),
      visibleToUids = (data["visibleToUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
      updatedAtEpochMillis = updatedTs
    )
  }

  fun studyNoteMutableFields(
    note: com.example.familyos.model.StudyReflectionNote,
    ownerUid: String,
    memberUids: List<String>
  ): Map<String, Any> {
    val visible = computeVisibleToUids(note.isPrivate, ownerUid, memberUids)
    return mapOf(
      "memberUids" to memberUids,
      "visibleToUids" to visible,
      "memberId" to note.memberId.trim().take(120),
      "bookId" to note.bookId.trim().take(120),
      "growthGoalId" to note.growthGoalId.trim().take(120),
      "noteTypeName" to note.noteType.name,
      "title" to note.title.trim().take(160).ifBlank { "Study Note" },
      "quoteOrHighlight" to note.quoteOrHighlight.trim().take(1000),
      "pageReference" to note.pageReference.trim().take(60),
      "reflectionBody" to note.reflectionBody.trim().take(2000),
      "actionItem" to note.actionItem.trim().take(500),
      "tags" to note.tags.take(15).map { it.trim().take(40) }.filter { it.isNotBlank() },
      "isPinned" to note.isPinned,
      "isPrivate" to note.isPrivate,
      "createdAtEpochDay" to note.createdAtEpochDay.coerceAtLeast(0L),
      "clientUpdatedAt" to note.updatedAtEpochMillis.coerceAtLeast(0L),
      "updatedAt" to FieldValue.serverTimestamp()
    )
  }

  fun studyNoteCreatePayload(
    uid: String,
    householdId: String,
    memberUids: List<String>,
    note: com.example.familyos.model.StudyReflectionNote
  ): Map<String, Any> = studyNoteMutableFields(note, uid, memberUids) + mapOf(
    "userId" to uid,
    "householdId" to householdId,
    "createdAt" to FieldValue.serverTimestamp()
  )

  fun studyNoteFromCloudMap(
    docId: String,
    data: Map<String, Any>
  ): com.example.familyos.model.StudyReflectionNote? {
    val title = (data["title"] as? String).orEmpty().ifBlank { return null }
    val updatedTs = (data["clientUpdatedAt"] as? Number)?.toLong()?.takeIf { it > 0L }
      ?: (data["updatedAt"] as? Timestamp)?.toDate()?.time
      ?: System.currentTimeMillis()
    return com.example.familyos.model.StudyReflectionNote(
      id = docId,
      memberId = (data["memberId"] as? String).orEmpty(),
      bookId = (data["bookId"] as? String).orEmpty(),
      growthGoalId = (data["growthGoalId"] as? String).orEmpty(),
      noteType = com.example.familyos.model.StudyNoteType.entries.firstOrNull {
        it.name == (data["noteTypeName"] as? String)
      } ?: com.example.familyos.model.StudyNoteType.BOOK_HIGHLIGHT,
      title = title,
      quoteOrHighlight = (data["quoteOrHighlight"] as? String).orEmpty(),
      pageReference = (data["pageReference"] as? String).orEmpty(),
      reflectionBody = (data["reflectionBody"] as? String).orEmpty(),
      actionItem = (data["actionItem"] as? String).orEmpty(),
      tags = (data["tags"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
      isPinned = data["isPinned"] as? Boolean ?: false,
      isPrivate = data["isPrivate"] as? Boolean ?: false,
      createdByUid = (data["userId"] as? String).orEmpty(),
      visibleToUids = (data["visibleToUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
      createdAtEpochDay = (data["createdAtEpochDay"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
      updatedAtEpochMillis = updatedTs
    )
  }
}
