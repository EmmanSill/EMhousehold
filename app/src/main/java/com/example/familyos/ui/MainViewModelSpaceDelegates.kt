package com.example.familyos.ui

import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.example.familyos.domain.SeasonalEssentialRequirement
import com.example.familyos.model.ActivityAction
import com.example.familyos.model.ActivityCategory
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.BodyCareRoutine
import com.example.familyos.model.BodyCareSkinFeel
import com.example.familyos.model.ChoreActivityLog
import com.example.familyos.model.ChoreLogEntryType
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.OutfitPlan
import com.example.familyos.model.StockLevel
import com.example.familyos.model.WardrobeCapsule
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WardrobeSeason
import com.example.familyos.model.WishlistItem
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// =========================================================================
// WARDROBE & BODY CARE DELEGATE FORWARDING
// =========================================================================

fun MainViewModel.saveWardrobeItem(item: WardrobeItem) =
  wardrobeBodyCareDelegate.saveWardrobeItem(item)

fun MainViewModel.deleteWardrobeItem(itemId: String) =
  wardrobeBodyCareDelegate.deleteWardrobeItem(itemId)

fun MainViewModel.toggleWardrobeItemFavorite(item: WardrobeItem) =
  wardrobeBodyCareDelegate.toggleWardrobeItemFavorite(item)

fun MainViewModel.toggleWardrobeItemPrivacy(item: WardrobeItem) =
  wardrobeBodyCareDelegate.toggleWardrobeItemPrivacy(item)

fun MainViewModel.pushWardrobeItemToShopping(item: WardrobeItem) =
  wardrobeBodyCareDelegate.pushWardrobeItemToShopping(item)

fun MainViewModel.resetWashItemsToClean(itemsToReset: List<WardrobeItem>) =
  wardrobeBodyCareDelegate.resetWashItemsToClean(itemsToReset)

fun MainViewModel.sendWashLoadToChores(washItems: List<WardrobeItem>) =
  wardrobeBodyCareDelegate.sendWashLoadToChores(washItems)

fun MainViewModel.saveOutfitPlan(outfit: OutfitPlan) =
  wardrobeBodyCareDelegate.saveOutfitPlan(outfit)

fun MainViewModel.deleteOutfitPlan(outfitId: String) =
  wardrobeBodyCareDelegate.deleteOutfitPlan(outfitId)

fun MainViewModel.markOutfitWorn(outfit: OutfitPlan) =
  wardrobeBodyCareDelegate.markOutfitWorn(outfit)

fun MainViewModel.saveWardrobeCapsule(capsule: WardrobeCapsule) =
  wardrobeBodyCareDelegate.saveWardrobeCapsule(capsule)

fun MainViewModel.deleteWardrobeCapsule(capsuleId: String) =
  wardrobeBodyCareDelegate.deleteWardrobeCapsule(capsuleId)

fun MainViewModel.toggleCapsuleItemPacked(capsule: WardrobeCapsule, itemId: String) =
  wardrobeBodyCareDelegate.toggleCapsuleItemPacked(capsule, itemId)

fun MainViewModel.toggleCapsuleChecklistEntry(capsule: WardrobeCapsule, entry: String) =
  wardrobeBodyCareDelegate.toggleCapsuleChecklistEntry(capsule, entry)

fun MainViewModel.pushMissingSeasonalEssentialToShopping(
  season: WardrobeSeason,
  requirement: SeasonalEssentialRequirement
) = wardrobeBodyCareDelegate.pushMissingSeasonalEssentialToShopping(season, requirement)

fun MainViewModel.saveBodyCareRoutine(routine: BodyCareRoutine) =
  wardrobeBodyCareDelegate.saveBodyCareRoutine(routine)

fun MainViewModel.deleteBodyCareRoutine(routineId: String) =
  wardrobeBodyCareDelegate.deleteBodyCareRoutine(routineId)

fun MainViewModel.toggleBodyCareRoutineStep(routine: BodyCareRoutine, stepId: String) =
  wardrobeBodyCareDelegate.toggleBodyCareRoutineStep(routine, stepId)

fun MainViewModel.completeBodyCareRoutine(routine: BodyCareRoutine) =
  wardrobeBodyCareDelegate.completeBodyCareRoutine(routine)

fun MainViewModel.completeBodyCareRoutineWithDiary(
  routine: BodyCareRoutine,
  beforePhotoUri: String,
  afterPhotoUri: String,
  skinFeel: BodyCareSkinFeel,
  diaryNotes: String,
  lowProductIds: List<String>
) = wardrobeBodyCareDelegate.completeBodyCareRoutineWithDiary(
  routine,
  beforePhotoUri,
  afterPhotoUri,
  skinFeel,
  diaryNotes,
  lowProductIds
)

fun MainViewModel.saveBodyCareProduct(product: BodyCareProduct) =
  wardrobeBodyCareDelegate.saveBodyCareProduct(product)

fun MainViewModel.deleteBodyCareProduct(productId: String) =
  wardrobeBodyCareDelegate.deleteBodyCareProduct(productId)

fun MainViewModel.adjustProductStockLevel(product: BodyCareProduct, nextLevel: StockLevel) =
  wardrobeBodyCareDelegate.adjustProductStockLevel(product, nextLevel)

fun MainViewModel.markProductRestocked(product: BodyCareProduct) =
  wardrobeBodyCareDelegate.markProductRestocked(product)

fun MainViewModel.addBodyCareRefillToShopping(product: BodyCareProduct) =
  wardrobeBodyCareDelegate.addBodyCareRefillToShopping(product)

fun MainViewModel.pushAllDueBodyCareRefillsToShopping() =
  wardrobeBodyCareDelegate.pushAllDueBodyCareRefillsToShopping()

// =========================================================================
// HOME MAINTENANCE, NOTES & CALENDAR DELEGATE FORWARDING
// =========================================================================

fun MainViewModel.saveMaintenanceTask(task: com.example.familyos.model.MaintenanceTask) {
  val existing = maintenanceTasks.value.firstOrNull { it.id == task.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.HOME_MAINTENANCE)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.HOME_MAINTENANCE,
      existing.createdByUid,
      existing.createdByMemberId,
      existing.createdByName
    )
  ) {
    return
  }
  householdSuiteDelegate.saveMaintenanceTask(task)
}

fun MainViewModel.toggleMaintenanceTaskComplete(task: com.example.familyos.model.MaintenanceTask) {
  if (!requireSpaceCheckOff(GovernanceSpace.HOME_MAINTENANCE)) return
  householdSuiteDelegate.toggleMaintenanceTaskComplete(task)
}

fun MainViewModel.deleteMaintenanceTask(taskId: String) {
  val existing = maintenanceTasks.value.firstOrNull { it.id == taskId }
  if (existing != null && !requireSpaceDelete(
      GovernanceSpace.HOME_MAINTENANCE,
      existing.createdByUid,
      existing.createdByMemberId,
      existing.createdByName
    )
  ) return
  householdSuiteDelegate.deleteMaintenanceTask(taskId)
}

fun MainViewModel.saveMaintenanceServiceLog(log: com.example.familyos.model.MaintenanceServiceLog) {
  val existing = maintenanceServiceLogs.value.firstOrNull { it.id == log.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.HOME_MAINTENANCE)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.HOME_MAINTENANCE,
      existing.createdByUid,
      existing.createdByMemberId,
      existing.createdByName
    )
  ) {
    return
  }
  householdSuiteDelegate.saveMaintenanceServiceLog(log)
}

fun MainViewModel.deleteMaintenanceServiceLog(logId: String) {
  val existing = maintenanceServiceLogs.value.firstOrNull { it.id == logId }
  if (existing != null && !requireSpaceDelete(
      GovernanceSpace.HOME_MAINTENANCE,
      existing.createdByUid,
      existing.createdByMemberId,
      existing.createdByName
    )
  ) return
  householdSuiteDelegate.deleteMaintenanceServiceLog(logId)
}

fun MainViewModel.saveHouseholdNote(note: com.example.familyos.model.HouseholdNote) {
  val existing = householdNotes.value.firstOrNull { it.id == note.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.CALENDAR_NOTES)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.CALENDAR_NOTES,
      existing.createdByUid,
      existing.createdByMemberId,
      existing.createdByName
    )
  ) {
    return
  }
  householdSuiteDelegate.saveHouseholdNote(note)
}

fun MainViewModel.toggleHouseholdNoteComplete(note: com.example.familyos.model.HouseholdNote) {
  if (!requireSpaceCheckOff(GovernanceSpace.CALENDAR_NOTES)) return
  householdSuiteDelegate.toggleHouseholdNoteComplete(note)
}

fun MainViewModel.deleteHouseholdNote(noteId: String) {
  val existing = householdNotes.value.firstOrNull { it.id == noteId }
  if (existing != null && !requireSpaceDelete(
      GovernanceSpace.CALENDAR_NOTES,
      existing.createdByUid,
      existing.createdByMemberId,
      existing.createdByName
    )
  ) return
  householdSuiteDelegate.deleteHouseholdNote(noteId)
}

fun MainViewModel.saveCalendarEvent(event: com.example.familyos.model.FamilyCalendarEvent) {
  val existing = calendarEvents.value.firstOrNull { it.id == event.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.CALENDAR_NOTES)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.CALENDAR_NOTES,
      existing.createdByUid,
      existing.createdByMemberId,
      existing.createdByName
    )
  ) {
    return
  }
  householdSuiteDelegate.saveCalendarEvent(event)
}

fun MainViewModel.deleteCalendarEvent(eventId: String) {
  val existing = calendarEvents.value.firstOrNull { it.id == eventId }
  if (existing != null && !requireSpaceDelete(
      GovernanceSpace.CALENDAR_NOTES,
      existing.createdByUid,
      existing.createdByMemberId,
      existing.createdByName
    )
  ) return
  householdSuiteDelegate.deleteCalendarEvent(eventId)
}

// =========================================================================
// RELATIONSHIPS DELEGATE FORWARDING
// =========================================================================

fun MainViewModel.selectRelationshipsTab(tab: com.example.familyos.ui.delegates.RelationshipsTab) =
  relationshipDelegate.selectTab(tab)

fun MainViewModel.updateRelationshipsSearchQuery(query: String) =
  relationshipDelegate.updateSearchQuery(query)

fun MainViewModel.selectRelationshipsCategoryFilter(category: com.example.familyos.model.RelationshipCategory?) =
  relationshipDelegate.selectCategoryFilter(category)

fun MainViewModel.selectRelationshipsTagFilter(tag: String?) =
  relationshipDelegate.selectTagFilter(tag)

fun MainViewModel.toggleRelationshipsEmergencyOnly() =
  relationshipDelegate.toggleEmergencyOnlyFilter()

fun MainViewModel.clearRelationshipsFilters() = relationshipDelegate.clearFilters()

fun MainViewModel.saveRelationshipPerson(person: com.example.familyos.model.RelationshipPerson) {
  val existing = relationshipPeople.value.firstOrNull { it.id == person.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.RELATIONSHIPS)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.RELATIONSHIPS,
      existing.createdByUid,
      existing.linkedFamilyMemberId,
      ""
    )
  ) {
    return
  }
  relationshipDelegate.savePerson(person)
}

fun MainViewModel.deleteRelationshipPerson(personId: String, personName: String = "person") {
  val existing = relationshipPeople.value.firstOrNull { it.id == personId }
  if (existing != null && !requireSpaceDelete(
      GovernanceSpace.RELATIONSHIPS,
      existing.createdByUid,
      existing.linkedFamilyMemberId,
      ""
    )
  ) return
  relationshipDelegate.deletePerson(personId, personName)
}

fun MainViewModel.saveRelationshipLink(link: com.example.familyos.model.RelationshipLink) {
  val existing = relationshipLinks.value.firstOrNull { it.id == link.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.RELATIONSHIPS)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.RELATIONSHIPS,
      existing.createdByUid,
      existing.createdByMemberId,
      existing.createdByName
    )
  ) {
    return
  }
  relationshipDelegate.saveLink(link)
}

fun MainViewModel.deleteRelationshipLink(linkId: String) {
  val existing = relationshipLinks.value.firstOrNull { it.id == linkId }
  if (existing != null && !requireSpaceDelete(
      GovernanceSpace.RELATIONSHIPS,
      existing.createdByUid,
      existing.createdByMemberId,
      existing.createdByName
    )
  ) return
  relationshipDelegate.deleteLink(linkId)
}

fun MainViewModel.logRelationshipInteraction(log: com.example.familyos.model.RelationshipInteractionLog) {
  if (!requireSpaceCheckOff(GovernanceSpace.RELATIONSHIPS)) return
  relationshipDelegate.logInteraction(log)
}

fun MainViewModel.quickLogRelationshipCheckIn(
  targetId: String,
  displayName: String,
  isExternalContact: Boolean,
  channel: com.example.familyos.model.InteractionChannel = com.example.familyos.model.InteractionChannel.PHONE_CALL,
  summary: String = "Quick check-in"
) {
  if (!requireSpaceCheckOff(GovernanceSpace.RELATIONSHIPS)) return
  relationshipDelegate.quickLogCheckIn(targetId, displayName, isExternalContact, channel, summary)
}

fun MainViewModel.deleteRelationshipInteraction(logId: String) {
  val existing = relationshipInteractions.value.firstOrNull { it.id == logId }
  if (existing != null && !requireSpaceDelete(
      GovernanceSpace.RELATIONSHIPS,
      existing.createdByUid,
      existing.createdByMemberId,
      existing.createdByName
    )
  ) return
  relationshipDelegate.deleteInteraction(logId)
}

fun MainViewModel.saveRelationshipMilestone(milestone: com.example.familyos.model.RelationshipMilestone) {
  val existing = relationshipMilestones.value.firstOrNull { it.id == milestone.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.RELATIONSHIPS)) return
  } else if (!requireSpaceEdit(GovernanceSpace.RELATIONSHIPS, existing.createdByUid, "", "")) {
    return
  }
  relationshipDelegate.saveMilestone(milestone)
}

fun MainViewModel.deleteRelationshipMilestone(milestoneId: String) {
  val existing = relationshipMilestones.value.firstOrNull { it.id == milestoneId }
  if (existing != null && !requireSpaceDelete(
      GovernanceSpace.RELATIONSHIPS,
      existing.createdByUid,
      "",
      ""
    )
  ) return
  relationshipDelegate.deleteMilestone(milestoneId)
}

fun MainViewModel.saveExternalContact(contact: com.example.familyos.model.ExternalContact) {
  val existing = externalContacts.value.firstOrNull { it.id == contact.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.RELATIONSHIPS)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.RELATIONSHIPS,
      existing.createdByUid,
      existing.createdByMemberId,
      existing.createdByName
    )
  ) {
    return
  }
  relationshipDelegate.saveExternalContact(contact)
}

fun MainViewModel.deleteExternalContact(contactId: String, contactName: String = "contact") {
  val existing = externalContacts.value.firstOrNull { it.id == contactId }
  if (existing != null && !requireSpaceDelete(
      GovernanceSpace.RELATIONSHIPS,
      existing.createdByUid,
      existing.createdByMemberId,
      existing.createdByName
    )
  ) return
  relationshipDelegate.deleteExternalContact(contactId, contactName)
}

fun MainViewModel.updateAnnualGiftBudgetCents(cents: Int) {
  if (!requireManageSettingsOrBudgets()) return
  relationshipDelegate.updateAnnualGiftBudgetCents(cents)
}

fun MainViewModel.updatePersonGiftShare(
  personId: String,
  sharePercent: Double,
  giftsPerYearOverride: Int? = null,
  giftEligible: Boolean? = null
) {
  val existing = relationshipPeople.value.firstOrNull { it.id == personId }
  if (existing != null && !requireSpaceEdit(
      GovernanceSpace.RELATIONSHIPS,
      existing.createdByUid,
      existing.linkedFamilyMemberId,
      ""
    )
  ) return
  relationshipDelegate.updatePersonGiftShare(
    personId,
    sharePercent,
    giftsPerYearOverride,
    giftEligible
  )
}

fun MainViewModel.updateExternalContactGiftShare(
  contactId: String,
  sharePercent: Double,
  giftsPerYearOverride: Int? = null,
  giftEligible: Boolean? = null
) {
  val existing = externalContacts.value.firstOrNull { it.id == contactId }
  if (existing != null && !requireSpaceEdit(
      GovernanceSpace.RELATIONSHIPS,
      existing.createdByUid,
      existing.createdByMemberId,
      existing.createdByName
    )
  ) return
  relationshipDelegate.updateExternalContactGiftShare(
    contactId,
    sharePercent,
    giftsPerYearOverride,
    giftEligible
  )
}

fun MainViewModel.autoBalanceGiftPercentages() {
  if (!requireManageSettingsOrBudgets()) return
  relationshipDelegate.autoBalanceGiftPercentages()
}

fun MainViewModel.splitGiftPercentagesEqually() {
  if (!requireManageSettingsOrBudgets()) return
  relationshipDelegate.splitGiftPercentagesEqually()
}

fun MainViewModel.updatePersonGiftDetails(
  personId: String,
  giftIdeas: String,
  giftStatus: com.example.familyos.model.GiftStatus
) {
  if (!requireSpaceCheckOff(GovernanceSpace.RELATIONSHIPS)) return
  relationshipDelegate.updatePersonGiftDetails(personId, giftIdeas, giftStatus)
}

fun MainViewModel.updateContactGiftDetails(
  contactId: String,
  giftIdeas: String,
  giftStatus: com.example.familyos.model.GiftStatus
) {
  if (!requireSpaceCheckOff(GovernanceSpace.RELATIONSHIPS)) return
  relationshipDelegate.updateContactGiftDetails(contactId, giftIdeas, giftStatus)
}

fun MainViewModel.updateMilestoneGiftDetails(
  milestoneId: String,
  includeGift: Boolean,
  giftStatus: com.example.familyos.model.GiftStatus
) {
  if (!requireSpaceCheckOff(GovernanceSpace.RELATIONSHIPS)) return
  relationshipDelegate.updateMilestoneGiftDetails(milestoneId, includeGift, giftStatus)
}

// =========================================================================
// PRINT CENTER DELEGATE FORWARDING
// =========================================================================

fun MainViewModel.selectPrintPreset(preset: com.example.familyos.model.PrintPacketPreset) =
  printCenterDelegate.selectPreset(preset)

fun MainViewModel.togglePrintSheet(sheet: com.example.familyos.model.PrintableSheetType) =
  printCenterDelegate.toggleSheet(sheet)

fun MainViewModel.movePrintSheetUp(sheet: com.example.familyos.model.PrintableSheetType) =
  printCenterDelegate.moveSheetUp(sheet)

fun MainViewModel.movePrintSheetDown(sheet: com.example.familyos.model.PrintableSheetType) =
  printCenterDelegate.moveSheetDown(sheet)

fun MainViewModel.clearPrintSelection() = printCenterDelegate.clearSelection()

fun MainViewModel.setPrintInkMode(mode: com.example.familyos.model.PrintInkMode) =
  printCenterDelegate.setInkMode(mode)

fun MainViewModel.setPrintPaperSize(size: com.example.familyos.model.PrintPaperSize) =
  printCenterDelegate.setPaperSize(size)

fun MainViewModel.setPrintDateWindowDays(days: Int) = printCenterDelegate.setDateWindowDays(days)

fun MainViewModel.togglePrintIncludeBranding() = printCenterDelegate.toggleIncludeBranding()

fun MainViewModel.togglePrintIncludePrivateNotes() = printCenterDelegate.toggleIncludePrivateNotes()

fun MainViewModel.setPrintActivePreviewIndex(index: Int) =
  printCenterDelegate.setActivePreviewIndex(index)

fun MainViewModel.openQuickPrint(
  title: String,
  subtitle: String = "Preview, toggle Ink-Saver, print or share PDF",
  sheets: List<com.example.familyos.model.PrintableSheetType>,
  recommendedDateWindowDays: Int? = null
) {
  if (!actorGovernance.value.canExportAndPrint()) {
    showBanner("⚠️ Print & PDF export is disabled for your profile.")
    return
  }
  printCenterDelegate.openQuickPrint(title, subtitle, sheets, recommendedDateWindowDays)
}

fun MainViewModel.dismissQuickPrint() = printCenterDelegate.dismissQuickPrint()

fun MainViewModel.openPrintCenterWithSheets(
  sheets: List<com.example.familyos.model.PrintableSheetType>,
  recommendedDateWindowDays: Int? = null
) {
  if (!actorGovernance.value.canExportAndPrint()) {
    showBanner("⚠️ Print & PDF export is disabled for your profile.")
    return
  }
  printCenterDelegate.openPrintCenterWithSheets(sheets, recommendedDateWindowDays)
}

fun MainViewModel.notifyPrintDispatchResult(
  actionLabel: String,
  success: Boolean,
  pageCount: Int
) = printCenterDelegate.notifyPrintDispatchResult(actionLabel, success, pageCount)

fun MainViewModel.buildHouseholdPrintSnapshot(): com.example.familyos.model.HouseholdPrintDataSnapshot {
  val activeBudget = _foodBudget.value
  val activeCurrency = activeBudget.currencySymbol.ifBlank { _appSettings.value.currencySymbol }
  return com.example.familyos.model.HouseholdPrintDataSnapshot(
    householdName = _householdName.value.ifBlank { "FamilyOS Home" },
    anchorDate = _selectedDate.value,
    currencySymbol = activeCurrency,
    appBranding = _permissionsPolicy.value.appBranding.sanitized(),
    familyMembers = familyMembers.value,
    recipes = recipes.value,
    plannedMeals = plannedMeals.value,
    groceryItems = groceryItems.value,
    inventoryItems = inventory.value,
    foodBudget = activeBudget,
    wasteRecords = wasteRecords.value,
    chores = chores.value,
    memberChoreStats = com.example.familyos.domain.ChoreEngine.computeMemberStats(
      members = familyMembers.value,
      chores = chores.value,
      logs = choreLogs.value,
      todayDate = _selectedDate.value
    ),
    choreSupplies = choreSupplies.value,
    wardrobeItems = wardrobeItems.value,
    outfitPlans = outfitPlans.value,
    wardrobeCapsules = wardrobeCapsules.value,
    bodyCareRoutines = bodyCareRoutines.value,
    bodyCareProducts = bodyCareProducts.value,
    bodyCareLogs = bodyCareLogs.value,
    maintenanceTasks = maintenanceTasks.value,
    maintenanceServiceLogs = maintenanceServiceLogs.value,
    householdNotes = householdNotes.value,
    calendarEvents = calendarEvents.value,
    relationshipPeople = relationshipPeople.value,
    externalContacts = externalContacts.value,
    upcomingRelationshipDates = upcomingRelationshipDates.value,
    overdueCheckIns = overdueRelationshipCheckIns.value,
    giftBudgetPlan = giftBudgetPlan.value,
    libraryBooks = libraryBooks.value,
    studyAreas = studyAreas.value,
    growthGoals = growthGoals.value,
    studySessions = studySessions.value,
    studyNotes = studyNotes.value,
    checklists = checklists.value,
    focusedChecklistId = checklistDelegate.focusedPrintChecklistId.value,
    householdGoals = householdGoals.value,
    goalProjects = goalProjects.value,
    projectTasks = projectTasks.value,
    routines = routines.value,
    routineRuns = routineRuns.value,
    focusedRoutineId = routineDelegate.focusedPrintRoutineId.value,
    financialProfile = financeDelegate.activeProfile.value,
    moneyLocations = financeDelegate.moneyLocations.value,
    recurringDeposits = financeDelegate.recurringDeposits.value,
    recurringExpenses = financeDelegate.recurringExpenses.value,
    creditCards = financeDelegate.creditCards.value,
    coupleMilestones = financeDelegate.milestones.value,
    financeWishlistItems = financeDelegate.financeWishlist.value,
    homeBankAccounts = financeDelegate.homeBankAccounts.value,
    homeBankRules = financeDelegate.homeBankRules.value,
    homeBankTransferRequests = financeDelegate.homeBankTransferRequests.value
  )
}

// =========================================================================
// HOME LIBRARY, STUDY AREAS & PERSONAL DEVELOPMENT DELEGATE FORWARDING
// =========================================================================

fun MainViewModel.saveLibraryBook(book: com.example.familyos.model.LibraryBook) {
  val existing = libraryBooks.value.firstOrNull { it.id == book.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.LIBRARY_GROWTH)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.LIBRARY_GROWTH,
      existing.createdByUid,
      existing.ownerMemberId,
      ""
    )
  ) {
    return
  }
  libraryGrowthDelegate.saveLibraryBook(book)
}

fun MainViewModel.deleteLibraryBook(bookId: String) {
  val existing = libraryBooks.value.firstOrNull { it.id == bookId }
  if (!requireSpaceDelete(
      GovernanceSpace.LIBRARY_GROWTH,
      existing?.createdByUid.orEmpty(),
      existing?.ownerMemberId.orEmpty(),
      ""
    )
  ) return
  libraryGrowthDelegate.deleteLibraryBook(bookId)
}

fun MainViewModel.incrementBookPages(
  book: com.example.familyos.model.LibraryBook,
  pagesDelta: Int
) {
  if (!requireSpaceCheckOff(GovernanceSpace.LIBRARY_GROWTH)) return
  libraryGrowthDelegate.incrementBookPages(book, pagesDelta)
}

fun MainViewModel.returnLentBook(book: com.example.familyos.model.LibraryBook) {
  if (!requireSpaceCheckOff(GovernanceSpace.LIBRARY_GROWTH)) return
  libraryGrowthDelegate.returnLentBook(book)
}

fun MainViewModel.saveStudyArea(area: com.example.familyos.model.StudyArea) {
  val existing = studyAreas.value.firstOrNull { it.id == area.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.LIBRARY_GROWTH)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.LIBRARY_GROWTH,
      "",
      existing.assignedMemberId,
      ""
    )
  ) {
    return
  }
  libraryGrowthDelegate.saveStudyArea(area)
}

fun MainViewModel.deleteStudyArea(areaId: String) {
  val existing = studyAreas.value.firstOrNull { it.id == areaId }
  if (!requireSpaceDelete(
      GovernanceSpace.LIBRARY_GROWTH,
      "",
      existing?.assignedMemberId.orEmpty(),
      ""
    )
  ) return
  libraryGrowthDelegate.deleteStudyArea(areaId)
}

fun MainViewModel.scheduleStudyAreaBlockOnCalendar(area: com.example.familyos.model.StudyArea) {
  if (!requireSpaceCheckOff(GovernanceSpace.LIBRARY_GROWTH)) return
  libraryGrowthDelegate.scheduleStudyAreaBlockOnCalendar(area)
}

fun MainViewModel.saveGrowthGoal(goal: com.example.familyos.model.PersonalGrowthGoal) {
  val existing = growthGoals.value.firstOrNull { it.id == goal.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.LIBRARY_GROWTH)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.LIBRARY_GROWTH,
      existing.createdByUid,
      existing.memberId,
      ""
    )
  ) {
    return
  }
  libraryGrowthDelegate.saveGrowthGoal(goal)
}

fun MainViewModel.deleteGrowthGoal(goalId: String) {
  val existing = growthGoals.value.firstOrNull { it.id == goalId }
  if (!requireSpaceDelete(
      GovernanceSpace.LIBRARY_GROWTH,
      existing?.createdByUid.orEmpty(),
      existing?.memberId.orEmpty(),
      ""
    )
  ) return
  libraryGrowthDelegate.deleteGrowthGoal(goalId)
}

fun MainViewModel.toggleGoalMilestone(
  goal: com.example.familyos.model.PersonalGrowthGoal,
  milestoneId: String
) {
  if (!requireSpaceCheckOff(GovernanceSpace.LIBRARY_GROWTH)) return
  libraryGrowthDelegate.toggleGoalMilestone(goal, milestoneId)
}

fun MainViewModel.logGoalHabit(
  goal: com.example.familyos.model.PersonalGrowthGoal,
  minutesPracticed: Int = 20
) {
  if (!requireSpaceCheckOff(GovernanceSpace.LIBRARY_GROWTH)) return
  libraryGrowthDelegate.logGoalHabit(goal, minutesPracticed)
}

fun MainViewModel.completeFocusSession(
  memberId: String,
  preset: com.example.familyos.model.FocusPreset,
  durationMinutes: Int,
  title: String,
  pagesRead: Int,
  takeaway: String,
  studyArea: com.example.familyos.model.StudyArea?,
  book: com.example.familyos.model.LibraryBook?,
  goal: com.example.familyos.model.PersonalGrowthGoal?
) {
  if (!requireSpaceCheckOff(GovernanceSpace.LIBRARY_GROWTH)) return
  libraryGrowthDelegate.completeFocusSession(
    memberId = memberId,
    preset = preset,
    durationMinutes = durationMinutes,
    title = title,
    pagesRead = pagesRead,
    takeaway = takeaway,
    studyArea = studyArea,
    book = book,
    goal = goal
  )
}

fun MainViewModel.saveStudyNote(note: com.example.familyos.model.StudyReflectionNote) {
  val existing = studyNotes.value.firstOrNull { it.id == note.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.LIBRARY_GROWTH)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.LIBRARY_GROWTH,
      existing.createdByUid,
      existing.memberId,
      ""
    )
  ) {
    return
  }
  libraryGrowthDelegate.saveStudyNote(note)
}

fun MainViewModel.deleteStudyNote(noteId: String) {
  val existing = studyNotes.value.firstOrNull { it.id == noteId }
  if (!requireSpaceDelete(
      GovernanceSpace.LIBRARY_GROWTH,
      existing?.createdByUid.orEmpty(),
      existing?.memberId.orEmpty(),
      ""
    )
  ) return
  libraryGrowthDelegate.deleteStudyNote(noteId)
}

fun MainViewModel.requestAiBookRecommendations(focusInterest: String) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Book Recommendations are disabled for your profile.")
    return
  }
  libraryGrowthDelegate.requestAiBookRecommendations(focusInterest)
}

fun MainViewModel.requestAiPersonalStudyPlan(
  pillar: com.example.familyos.model.GrowthPillar,
  customTopic: String
) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Personal Study Plans are disabled for your profile.")
    return
  }
  libraryGrowthDelegate.requestAiPersonalStudyPlan(pillar, customTopic)
}

val MainViewModel.visualStudyCards: kotlinx.coroutines.flow.StateFlow<List<com.example.familyos.model.VisualStudyCard>>
  get() = libraryGrowthDelegate.visualStudyCards

val MainViewModel.visualStudyAiState: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.VisualStudyAiUiState>
  get() = libraryGrowthDelegate.visualStudyAiState

fun MainViewModel.attachLibraryBookCoverPhoto(bookId: String, uri: android.net.Uri) =
  libraryGrowthDelegate.attachBookCoverPhoto(bookId, uri)

fun MainViewModel.clearLibraryBookCoverPhoto(bookId: String) =
  libraryGrowthDelegate.clearBookCoverPhoto(bookId)

fun MainViewModel.attachStudyAreaHeroPhoto(areaId: String, uri: android.net.Uri) =
  libraryGrowthDelegate.attachStudyAreaHeroPhoto(areaId, uri)

fun MainViewModel.addStudyAreaGalleryPhoto(areaId: String, uri: android.net.Uri) =
  libraryGrowthDelegate.addStudyAreaGalleryPhoto(areaId, uri)

fun MainViewModel.removeStudyAreaGalleryPhoto(areaId: String, path: String) =
  libraryGrowthDelegate.removeStudyAreaGalleryPhoto(areaId, path)

fun MainViewModel.attachStudyNotePhoto(noteId: String, uri: android.net.Uri, caption: String = "") =
  libraryGrowthDelegate.attachStudyNotePhoto(noteId, uri, caption)

fun MainViewModel.clearStudyNotePhoto(noteId: String) =
  libraryGrowthDelegate.clearStudyNotePhoto(noteId)

fun MainViewModel.generateAiVisualStudyCard(
  topic: String,
  keyTakeaway: String,
  style: com.example.familyos.model.VisualDiagramStyle,
  linkedBookId: String = "",
  linkedNoteId: String = "",
  alsoCreateFlashcardNote: Boolean = true
) = libraryGrowthDelegate.generateAiVisualStudyCard(
  topic = topic,
  keyTakeaway = keyTakeaway,
  style = style,
  linkedBookId = linkedBookId,
  linkedNoteId = linkedNoteId,
  alsoCreateFlashcardNote = alsoCreateFlashcardNote
)

fun MainViewModel.deleteVisualStudyCard(cardId: String) =
  libraryGrowthDelegate.deleteVisualStudyCard(cardId)

fun MainViewModel.clearVisualStudyAiState() =
  libraryGrowthDelegate.clearVisualStudyAiState()

// =========================================================================
// UNIFIED HOUSEHOLD CHECKLIST DELEGATE FORWARDING
// =========================================================================

internal fun MainViewModel.awardChecklistPointsToLedger(
  memberId: String,
  memberName: String,
  checklistTitle: String,
  points: Int
) {
  if (points <= 0) return
  val resolvedMemberId = memberId.ifBlank { _activePersonId.value }
  val resolvedMemberName = memberName.ifBlank { getActivePersonName() }
  val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
  val log = ChoreActivityLog(
    id = "clog_chk_${UUID.randomUUID().toString().take(8)}",
    memberId = resolvedMemberId,
    memberName = resolvedMemberName,
    entryType = ChoreLogEntryType.BONUS_POINTS,
    title = "Checklist: $checklistTitle",
    pointsDelta = points,
    dateString = today,
    timestampMillis = System.currentTimeMillis(),
    approvedByName = getActivePersonName()
  )
  viewModelScope.launch {
    repository.addChoreLog(log)
    launchCloudSync(
      clearQueueEntities = listOf("CHORE_LOG" to log.id),
      activityCategory = ActivityCategory.CHECKLIST,
      activityAction = ActivityAction.COMPLETED,
      activitySummary = "+$points pts awarded to $resolvedMemberName for '$checklistTitle'",
      activityDeepLink = "familyos://checklists"
    ) { hid, uids ->
      cloudWorkspaceSyncRepo.upsertChoreLog(hid, log, uids).getOrThrow()
    }
  }
}

fun MainViewModel.saveChecklist(checklist: com.example.familyos.model.HouseholdChecklist) {
  val existing = checklists.value.firstOrNull { it.id == checklist.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.CHECKLISTS_ROUTINES,
      existing.ownerUid,
      existing.createdByMemberId.ifBlank { existing.ownerMemberId },
      existing.createdByName.ifBlank { existing.ownerMemberName }
    )
  ) {
    return
  }
  checklistDelegate.saveChecklist(checklist)
}

fun MainViewModel.deleteChecklist(checklistId: String) {
  val existing = checklists.value.firstOrNull { it.id == checklistId }
  if (existing != null && !requireSpaceDelete(
      GovernanceSpace.CHECKLISTS_ROUTINES,
      existing.ownerUid,
      existing.createdByMemberId.ifBlank { existing.ownerMemberId },
      existing.createdByName.ifBlank { existing.ownerMemberName }
    )
  ) return
  checklistDelegate.deleteChecklist(checklistId)
}

fun MainViewModel.toggleChecklistItem(checklistId: String, itemId: String) {
  if (!requireSpaceCheckOff(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  checklistDelegate.toggleChecklistItem(checklistId, itemId)
}

fun MainViewModel.toggleChecklistSubItem(checklistId: String, itemId: String, subItemId: String) {
  if (!requireSpaceCheckOff(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  checklistDelegate.toggleChecklistSubItem(checklistId, itemId, subItemId)
}

fun MainViewModel.quickAddChecklistItem(checklistId: String, sectionId: String, title: String) {
  val existing = checklists.value.firstOrNull { it.id == checklistId }
  if (existing != null && !requireSpaceEdit(
      GovernanceSpace.CHECKLISTS_ROUTINES,
      existing.ownerUid,
      existing.createdByMemberId.ifBlank { existing.ownerMemberId },
      existing.createdByName.ifBlank { existing.ownerMemberName }
    )
  ) return
  checklistDelegate.quickAddItem(checklistId, sectionId, title)
}

fun MainViewModel.attachChecklistPhotoProof(checklistId: String, itemId: String, savedUri: String) {
  if (!requireSpaceCheckOff(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  checklistDelegate.attachPhotoProof(checklistId, itemId, savedUri)
}

fun MainViewModel.saveEditedChecklistItem(
  checklistId: String,
  item: com.example.familyos.model.ChecklistItem
) {
  val existing = checklists.value.firstOrNull { it.id == checklistId }
  if (existing != null && !requireSpaceEdit(
      GovernanceSpace.CHECKLISTS_ROUTINES,
      existing.ownerUid,
      existing.createdByMemberId.ifBlank { existing.ownerMemberId },
      existing.createdByName.ifBlank { existing.ownerMemberName }
    )
  ) return
  checklistDelegate.saveEditedItem(checklistId, item)
}

fun MainViewModel.deleteChecklistItem(checklistId: String, itemId: String) {
  val existing = checklists.value.firstOrNull { it.id == checklistId }
  if (existing != null && !requireSpaceEdit(
      GovernanceSpace.CHECKLISTS_ROUTINES,
      existing.ownerUid,
      existing.createdByMemberId.ifBlank { existing.ownerMemberId },
      existing.createdByName.ifBlank { existing.ownerMemberName }
    )
  ) return
  checklistDelegate.deleteItem(checklistId, itemId)
}

fun MainViewModel.resetChecklist(checklistId: String) {
  if (!requireSpaceCheckOff(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  checklistDelegate.resetChecklist(checklistId)
}

fun MainViewModel.undoChecklistReset(checklistId: String) =
  checklistDelegate.undoReset(checklistId)

fun MainViewModel.saveChecklistAsTemplate(checklist: com.example.familyos.model.HouseholdChecklist) {
  if (!requireSpaceCreate(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  checklistDelegate.saveAsTemplate(checklist)
}

fun MainViewModel.launchChecklistTemplate(template: com.example.familyos.model.HouseholdChecklist) {
  if (!requireSpaceCreate(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  checklistDelegate.launchTemplate(template)
}

fun MainViewModel.toggleChecklistPin(checklist: com.example.familyos.model.HouseholdChecklist) {
  if (!requireSpaceEdit(
      GovernanceSpace.CHECKLISTS_ROUTINES,
      checklist.ownerUid,
      checklist.createdByMemberId.ifBlank { checklist.ownerMemberId },
      checklist.createdByName.ifBlank { checklist.ownerMemberName }
    )
  ) return
  checklistDelegate.togglePin(checklist)
}

fun MainViewModel.submitChecklistForApproval(checklistId: String) {
  if (!requireSpaceCheckOff(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  checklistDelegate.submitForApproval(checklistId)
}

fun MainViewModel.approveChecklist(checklistId: String, note: String) {
  if (!actorGovernance.value.canApproveChores()) {
    showBanner("⚠️ Only Admins or members with approval permission can approve checklists.")
    return
  }
  checklistDelegate.approveChecklist(checklistId, note)
}

fun MainViewModel.requestChecklistRevision(checklistId: String, note: String) {
  if (!actorGovernance.value.canApproveChores()) {
    showBanner("⚠️ Only Admins or members with approval permission can request revisions.")
    return
  }
  checklistDelegate.requestRevision(checklistId, note)
}

fun MainViewModel.toggleUnifiedSpaceChecklistStep(
  card: com.example.familyos.model.UnifiedSpaceChecklistCard,
  stepId: String
) = checklistDelegate.toggleUnifiedSpaceStep(card, stepId)

fun MainViewModel.generateChecklistWithAi(prompt: String, photoUri: Uri?, privateItem: Boolean) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Checklist Generation is disabled for your profile.")
    return
  }
  checklistDelegate.generateWithAi(prompt, photoUri, privateItem)
}

fun MainViewModel.acceptAiChecklistDraft(
  draft: com.example.familyos.model.HouseholdChecklist,
  saveAsTemplate: Boolean
) {
  if (!requireSpaceCreate(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  checklistDelegate.acceptAiDraft(draft, saveAsTemplate)
}

fun MainViewModel.resetChecklistAiState() = checklistDelegate.resetAiState()

fun MainViewModel.openChecklistPosterStudio(
  checklist: com.example.familyos.model.HouseholdChecklist,
  autoGenerateIfMissing: Boolean = false
) {
  checklistDelegate.openPosterStudio(checklist, autoGenerateIfMissing)
}

fun MainViewModel.generateChecklistWallPoster(checklist: com.example.familyos.model.HouseholdChecklist) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Wall Poster Generation is disabled for your profile.")
    return
  }
  checklistDelegate.generateWallPoster(checklist)
}

fun MainViewModel.dismissChecklistPosterAutoPrompt() = checklistDelegate.dismissPosterAutoPrompt()

fun MainViewModel.resetChecklistPosterState() = checklistDelegate.resetPosterState()

fun MainViewModel.printChecklistWallPoster(
  context: android.content.Context,
  checklist: com.example.familyos.model.HouseholdChecklist,
  options: com.example.familyos.model.ChecklistPosterOptions
) {
  val ok = com.example.familyos.domain.ChecklistWallPosterRenderer.printWallPoster(
    context = context,
    checklist = checklist,
    householdName = _householdName.value.ifBlank { "FamilyOS Home" },
    branding = appBranding.value,
    options = options
  )
  if (!ok) {
    showBanner("Could not open Android system print service on this device.")
  }
}

fun MainViewModel.shareChecklistWallPosterPdf(
  context: android.content.Context,
  checklist: com.example.familyos.model.HouseholdChecklist,
  options: com.example.familyos.model.ChecklistPosterOptions
) {
  val ok = com.example.familyos.domain.ChecklistWallPosterRenderer.shareWallPosterPdf(
    context = context,
    checklist = checklist,
    householdName = _householdName.value.ifBlank { "FamilyOS Home" },
    branding = appBranding.value,
    options = options
  )
  if (!ok) {
    showBanner("Could not export Wall Poster PDF.")
  }
}

fun MainViewModel.openQuickPrintForChecklists(focusedChecklistId: String? = null) {
  checklistDelegate.setFocusedPrintChecklistId(focusedChecklistId)
  val focused = focusedChecklistId?.let { id -> checklists.value.firstOrNull { it.id == id } }
  openQuickPrint(
    title = focused?.title ?: "Household Checklists",
    subtitle = "Preview checkboxes, toggle Ink-Saver B&W, print or share PDF",
    sheets = listOf(com.example.familyos.model.PrintableSheetType.HOUSEHOLD_CHECKLISTS)
  )
}

// =========================================================================
// GOALS, PROJECTS & TASKS DELEGATE FORWARDING
// =========================================================================

fun MainViewModel.saveHouseholdGoal(goal: com.example.familyos.model.HouseholdGoal) {
  val existing = householdGoals.value.firstOrNull { it.id == goal.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.GOALS_PROJECTS)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.GOALS_PROJECTS,
      existing.ownerUid,
      existing.ownerMemberId,
      existing.ownerMemberName
    )
  ) {
    return
  }
  goalProjectDelegate.saveGoal(goal)
}

fun MainViewModel.deleteHouseholdGoal(goalId: String) {
  val existing = householdGoals.value.firstOrNull { it.id == goalId }
  if (existing != null && !requireSpaceDelete(
      GovernanceSpace.GOALS_PROJECTS,
      existing.ownerUid,
      existing.ownerMemberId,
      existing.ownerMemberName
    )
  ) return
  goalProjectDelegate.deleteGoal(goalId)
}

fun MainViewModel.toggleHouseholdGoalPin(goalId: String) {
  val existing = householdGoals.value.firstOrNull { it.id == goalId }
  if (existing != null && !requireSpaceEdit(
      GovernanceSpace.GOALS_PROJECTS,
      existing.ownerUid,
      existing.ownerMemberId,
      existing.ownerMemberName
    )
  ) return
  goalProjectDelegate.toggleGoalPin(goalId)
}

fun MainViewModel.toggleHouseholdGoalMilestone(goalId: String, milestoneId: String): Unit {
  if (!requireSpaceCheckOff(GovernanceSpace.GOALS_PROJECTS)) return
  goalProjectDelegate.toggleGoalMilestone(goalId, milestoneId)
}

fun MainViewModel.addHouseholdGoalMilestone(goalId: String, title: String) {
  val existing = householdGoals.value.firstOrNull { it.id == goalId }
  if (existing != null && !requireSpaceEdit(
      GovernanceSpace.GOALS_PROJECTS,
      existing.ownerUid,
      existing.ownerMemberId,
      existing.ownerMemberName
    )
  ) return
  goalProjectDelegate.addGoalMilestone(goalId, title)
}

fun MainViewModel.toggleGrowthGoalMilestone(growthGoalId: String, milestoneId: String) {
  val goal = growthGoals.value.firstOrNull { it.id == growthGoalId } ?: return
  toggleGoalMilestone(goal, milestoneId)
}

fun MainViewModel.saveGoalProject(project: com.example.familyos.model.GoalProject) {
  val existing = goalProjects.value.firstOrNull { it.id == project.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.GOALS_PROJECTS)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.GOALS_PROJECTS,
      existing.ownerUid,
      existing.leadMemberId,
      existing.leadMemberName
    )
  ) {
    return
  }
  goalProjectDelegate.saveProject(project)
}

fun MainViewModel.deleteGoalProject(projectId: String) {
  val existing = goalProjects.value.firstOrNull { it.id == projectId }
  if (existing != null && !requireSpaceDelete(
      GovernanceSpace.GOALS_PROJECTS,
      existing.ownerUid,
      existing.leadMemberId,
      existing.leadMemberName
    )
  ) return
  goalProjectDelegate.deleteProject(projectId)
}

fun MainViewModel.addGoalProjectExpense(
  projectId: String,
  expense: com.example.familyos.model.ProjectExpenseEntry
) {
  val existing = goalProjects.value.firstOrNull { it.id == projectId }
  if (existing != null && !requireSpaceEdit(
      GovernanceSpace.GOALS_PROJECTS,
      existing.ownerUid,
      existing.leadMemberId,
      existing.leadMemberName
    )
  ) return
  goalProjectDelegate.addProjectExpense(projectId, expense)
}

fun MainViewModel.deleteGoalProjectExpense(projectId: String, expenseId: String) {
  val existing = goalProjects.value.firstOrNull { it.id == projectId }
  if (existing != null && !requireSpaceEdit(
      GovernanceSpace.GOALS_PROJECTS,
      existing.ownerUid,
      existing.leadMemberId,
      existing.leadMemberName
    )
  ) return
  goalProjectDelegate.deleteProjectExpense(projectId, expenseId)
}

fun MainViewModel.saveProjectTask(task: com.example.familyos.model.ProjectTask) {
  val existing = projectTasks.value.firstOrNull { it.id == task.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.GOALS_PROJECTS)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.GOALS_PROJECTS,
      existing.ownerUid,
      existing.assignedMemberId,
      existing.assignedMemberName
    )
  ) {
    return
  }
  goalProjectDelegate.saveTask(task)
}

fun MainViewModel.quickAddProjectTask(projectId: String, title: String) {
  if (!requireSpaceCreate(GovernanceSpace.GOALS_PROJECTS)) return
  goalProjectDelegate.quickAddTask(projectId, title)
}

fun MainViewModel.deleteProjectTask(taskId: String) {
  val existing = projectTasks.value.firstOrNull { it.id == taskId }
  if (existing != null && !requireSpaceDelete(
      GovernanceSpace.GOALS_PROJECTS,
      existing.ownerUid,
      existing.assignedMemberId,
      existing.assignedMemberName
    )
  ) return
  goalProjectDelegate.deleteTask(taskId)
}

fun MainViewModel.toggleProjectTaskDone(taskId: String): Unit {
  if (!requireSpaceCheckOff(GovernanceSpace.GOALS_PROJECTS)) return
  goalProjectDelegate.toggleTaskDone(taskId)
}

fun MainViewModel.moveProjectTaskStatus(taskId: String, status: com.example.familyos.model.TaskStatus) {
  if (!requireSpaceCheckOff(GovernanceSpace.GOALS_PROJECTS)) return
  goalProjectDelegate.moveTaskStatus(taskId, status)
}

fun MainViewModel.toggleProjectTaskSubItem(taskId: String, subItemId: String) {
  if (!requireSpaceCheckOff(GovernanceSpace.GOALS_PROJECTS)) return
  goalProjectDelegate.toggleTaskSubItem(taskId, subItemId)
}

fun MainViewModel.toggleGoalChecklistAttachment(
  targetType: com.example.familyos.model.ChecklistLinkTargetType,
  targetId: String,
  checklistId: String
) {
  if (!requireSpaceCreate(GovernanceSpace.GOALS_PROJECTS)) return
  goalProjectDelegate.toggleChecklistAttachment(targetType, targetId, checklistId)
}

fun MainViewModel.createAndAttachGoalChecklist(
  targetType: com.example.familyos.model.ChecklistLinkTargetType,
  targetId: String,
  title: String,
  recurrence: com.example.familyos.model.ChecklistRecurrence,
  itemTitles: List<String>,
  privateItem: Boolean
) {
  if (!requireSpaceCreate(GovernanceSpace.GOALS_PROJECTS)) return
  goalProjectDelegate.createAndAttachChecklist(
    targetType,
    targetId,
    title,
    recurrence,
    itemTitles,
    privateItem
  )
}

fun MainViewModel.promoteChecklistToProject(
  checklist: com.example.familyos.model.HouseholdChecklist,
  targetGoalId: String = ""
) {
  if (!requireSpaceCreate(GovernanceSpace.GOALS_PROJECTS)) return
  goalProjectDelegate.promoteChecklistToProject(checklist, targetGoalId)
}

fun MainViewModel.exportGoalProjectAsChecklist(projectId: String, asTemplate: Boolean = false) {
  if (!requireSpaceCreate(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  goalProjectDelegate.exportProjectAsChecklist(projectId, asTemplate)
}

fun MainViewModel.launchGoalBlueprint(blueprint: com.example.familyos.domain.GoalProjectEngine.GoalBlueprintTemplate) {
  if (!requireSpaceCreate(GovernanceSpace.GOALS_PROJECTS)) return
  goalProjectDelegate.launchGoalBlueprint(blueprint)
}

fun MainViewModel.generateGoalPlanWithAi(
  prompt: String,
  targetBudget: Double?,
  targetDateEpochDay: Long?,
  privateItem: Boolean
) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Goal Planning is disabled for your profile.")
    return
  }
  goalProjectDelegate.generateGoalPlanWithAi(prompt, targetBudget, targetDateEpochDay, privateItem)
}

fun MainViewModel.acceptAiGoalPlanDraft(
  draft: com.example.familyos.model.GoalAiPlanDraft,
  includeChecklists: Boolean = true
) {
  if (!requireSpaceCreate(GovernanceSpace.GOALS_PROJECTS)) return
  goalProjectDelegate.acceptAiGoalPlanDraft(draft, includeChecklists)
}

fun MainViewModel.resetGoalAiState() = goalProjectDelegate.resetAiState()

fun MainViewModel.generateGoalCoverArtwork(
  goal: com.example.familyos.model.HouseholdGoal,
  style: com.example.familyos.model.GoalCoverArtStyle = com.example.familyos.model.GoalCoverArtStyle.EDITORIAL_ILLUSTRATION,
  customHint: String = "",
  forceRegenerate: Boolean = true
) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Artwork generation is disabled for your profile.")
    return
  }
  goalProjectDelegate.generateGoalCoverArtwork(goal, style, customHint, forceRegenerate)
}

fun MainViewModel.generateProjectCoverArtwork(
  project: com.example.familyos.model.GoalProject,
  style: com.example.familyos.model.GoalCoverArtStyle = com.example.familyos.model.GoalCoverArtStyle.EDITORIAL_ILLUSTRATION,
  customHint: String = "",
  forceRegenerate: Boolean = true
) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Artwork generation is disabled for your profile.")
    return
  }
  goalProjectDelegate.generateProjectCoverArtwork(project, style, customHint, forceRegenerate)
}

fun MainViewModel.importCustomGoalProjectCoverPhoto(
  targetType: com.example.familyos.model.GoalCoverTargetType,
  targetId: String,
  title: String,
  photoUri: android.net.Uri
) {
  if (!requireSpaceCreate(GovernanceSpace.GOALS_PROJECTS)) return
  goalProjectDelegate.importCustomCoverPhoto(targetType, targetId, title, photoUri)
}

fun MainViewModel.removeGoalProjectCoverArtwork(
  targetType: com.example.familyos.model.GoalCoverTargetType,
  targetId: String
) {
  if (!requireSpaceCreate(GovernanceSpace.GOALS_PROJECTS)) return
  goalProjectDelegate.removeCoverArtwork(targetType, targetId)
}

fun MainViewModel.generateMissingGoalProjectCovers(
  goals: List<com.example.familyos.model.HouseholdGoal>,
  projects: List<com.example.familyos.model.GoalProject>,
  style: com.example.familyos.model.GoalCoverArtStyle = com.example.familyos.model.GoalCoverArtStyle.EDITORIAL_ILLUSTRATION
) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Artwork generation is disabled for your profile.")
    return
  }
  goalProjectDelegate.generateMissingCoversForVisibleItems(goals, projects, style)
}

fun MainViewModel.dismissGoalWorkflowCelebration() = goalProjectDelegate.dismissWorkflowCelebration()

fun MainViewModel.consumeGoalsHubDeepLinkTarget() = goalProjectDelegate.consumeDeepLinkTarget()

fun MainViewModel.consumeChecklistDeepLinkSelectedId() = checklistDelegate.consumeDeepLinkSelectedChecklistId()

fun MainViewModel.convertProjectTaskToChecklist(taskId: String): com.example.familyos.model.HouseholdChecklist? {
  if (!requireSpaceCreate(GovernanceSpace.CHECKLISTS_ROUTINES)) return null
  return goalProjectDelegate.convertTaskToChecklist(taskId)
}

fun MainViewModel.importChecklistIntoProjectTasks(
  checklist: com.example.familyos.model.HouseholdChecklist,
  projectId: String
) {
  if (!requireSpaceCreate(GovernanceSpace.GOALS_PROJECTS)) return
  goalProjectDelegate.importChecklistIntoProjectTasks(checklist, projectId)
}

fun MainViewModel.openChecklistInChecklistsHub(checklistId: String) {
  checklistDelegate.setDeepLinkSelectedChecklistId(checklistId)
  _activeSubScreen.value = SubScreen.CHECKLISTS
}

fun MainViewModel.openLinkedGoalOrProjectFromChecklist(
  reference: com.example.familyos.model.ChecklistLinkReference
) {
  val target = when (reference.targetType) {
    com.example.familyos.model.ChecklistLinkTargetType.GOAL ->
      com.example.familyos.model.GoalsHubDeepLinkTarget(goalId = reference.targetId)
    com.example.familyos.model.ChecklistLinkTargetType.PROJECT ->
      com.example.familyos.model.GoalsHubDeepLinkTarget(projectId = reference.targetId)
    com.example.familyos.model.ChecklistLinkTargetType.TASK -> {
      val task = projectTasks.value.firstOrNull { it.id == reference.targetId }
      com.example.familyos.model.GoalsHubDeepLinkTarget(
        goalId = task?.goalId?.takeIf { it.isNotBlank() },
        projectId = task?.projectId?.takeIf { it.isNotBlank() },
        taskId = reference.targetId
      )
    }
  }
  goalProjectDelegate.setDeepLinkTarget(target)
  _activeSubScreen.value = SubScreen.GOALS_PROJECTS
}

fun MainViewModel.openQuickPrintForGoalsProjects() {
  openQuickPrint(
    title = "Goals, Projects & Tasks Roadmap",
    subtitle = "Preview milestones, project budgets, task checkboxes & toggle Ink-Saver B&W",
    sheets = listOf(com.example.familyos.model.PrintableSheetType.GOALS_PROJECTS_ROADMAP)
  )
}

fun MainViewModel.openQuickPrintGoalAndChecklistPacket(focusedChecklistId: String? = null) {
  checklistDelegate.setFocusedPrintChecklistId(focusedChecklistId)
  openQuickPrint(
    title = "Goal Roadmap + Attached Checklists Packet",
    subtitle = "Combined Goal & Project Roadmap with attached Checklist wall sheets",
    sheets = listOf(
      com.example.familyos.model.PrintableSheetType.GOALS_PROJECTS_ROADMAP,
      com.example.familyos.model.PrintableSheetType.HOUSEHOLD_CHECKLISTS
    )
  )
}

// =========================================================================
// CROSS-SYSTEM ROUTINE ORCHESTRATOR DELEGATE FORWARDING
// =========================================================================

internal fun MainViewModel.awardRoutinePointsToLedger(
  memberId: String,
  memberName: String,
  routineTitle: String,
  points: Int
) {
  if (points <= 0) return
  val resolvedMemberId = memberId.ifBlank { _activePersonId.value }
  val resolvedMemberName = memberName.ifBlank { getActivePersonName() }
  val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
  val log = ChoreActivityLog(
    id = "clog_rtn_${UUID.randomUUID().toString().take(8)}",
    memberId = resolvedMemberId,
    memberName = resolvedMemberName,
    entryType = ChoreLogEntryType.BONUS_POINTS,
    title = "Routine: $routineTitle",
    pointsDelta = points,
    dateString = today,
    timestampMillis = System.currentTimeMillis(),
    approvedByName = getActivePersonName()
  )
  viewModelScope.launch {
    repository.addChoreLog(log)
    launchCloudSync(
      clearQueueEntities = listOf("CHORE_LOG" to log.id),
      activityCategory = ActivityCategory.ROUTINES,
      activityAction = ActivityAction.COMPLETED,
      activitySummary = "+$points pts awarded to $resolvedMemberName for '$routineTitle'",
      activityDeepLink = "familyos://routines"
    ) { hid, uids ->
      cloudWorkspaceSyncRepo.upsertChoreLog(hid, log, uids).getOrThrow()
    }
  }
}

fun MainViewModel.saveRoutine(routine: com.example.familyos.model.HouseholdRoutine) {
  val existing = routines.value.firstOrNull { it.id == routine.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.CHECKLISTS_ROUTINES,
      existing.ownerUid,
      existing.createdByMemberId.ifBlank { existing.ownerMemberId },
      existing.createdByName.ifBlank { existing.ownerMemberName }
    )
  ) {
    return
  }
  routineDelegate.saveRoutine(routine)
}

fun MainViewModel.deleteRoutine(routineId: String) {
  val existing = routines.value.firstOrNull { it.id == routineId }
  if (existing != null && !requireSpaceDelete(
      GovernanceSpace.CHECKLISTS_ROUTINES,
      existing.ownerUid,
      existing.createdByMemberId.ifBlank { existing.ownerMemberId },
      existing.createdByName.ifBlank { existing.ownerMemberName }
    )
  ) return
  routineDelegate.deleteRoutine(routineId)
}

fun MainViewModel.toggleRoutinePin(routine: com.example.familyos.model.HouseholdRoutine) {
  if (!requireSpaceEdit(
      GovernanceSpace.CHECKLISTS_ROUTINES,
      routine.ownerUid,
      routine.createdByMemberId.ifBlank { routine.ownerMemberId },
      routine.createdByName.ifBlank { routine.ownerMemberName }
    )
  ) return
  routineDelegate.togglePin(routine)
}

fun MainViewModel.toggleRoutineStep(
  routineId: String,
  stepId: String,
  durationSecondsSpent: Int = 0
) {
  if (!requireSpaceCheckOff(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  routineDelegate.toggleStep(routineId, stepId, durationSecondsSpent)
}

fun MainViewModel.resetRoutine(routineId: String) {
  if (!requireSpaceCheckOff(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  routineDelegate.resetRoutine(routineId)
}

fun MainViewModel.launchRoutineTemplate(template: com.example.familyos.model.HouseholdRoutine) {
  if (!requireSpaceCreate(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  routineDelegate.launchTemplate(template)
}

fun MainViewModel.saveRoutineAsTemplate(routine: com.example.familyos.model.HouseholdRoutine) {
  if (!requireSpaceCreate(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  routineDelegate.saveAsTemplate(routine)
}

fun MainViewModel.approveRoutine(routineId: String, note: String) {
  if (!actorGovernance.value.canApproveChores()) {
    showBanner("⚠️ Only Admins or members with approval permission can approve routines.")
    return
  }
  routineDelegate.approveRoutine(routineId, note)
}

fun MainViewModel.requestRoutineRevision(routineId: String, note: String) {
  if (!actorGovernance.value.canApproveChores()) {
    showBanner("⚠️ Only Admins or members with approval permission can request routine revisions.")
    return
  }
  routineDelegate.requestRevision(routineId, note)
}

fun MainViewModel.startRoutineFocusRunner(routineId: String, initialStepIndex: Int? = null) =
  routineDelegate.startFocusRunner(routineId, initialStepIndex)

fun MainViewModel.dismissRoutineFocusRunner() = routineDelegate.dismissFocusRunner()

fun MainViewModel.toggleRoutineRunnerPlayPause() = routineDelegate.toggleRunnerPlayPause()

fun MainViewModel.addRoutineRunnerMinute() = routineDelegate.addRunnerMinute()

fun MainViewModel.resetRoutineRunnerTimer() = routineDelegate.resetRunnerStepTimer()

fun MainViewModel.selectRoutineRunnerStep(stepIndex: Int) = routineDelegate.selectRunnerStep(stepIndex)

fun MainViewModel.completeRoutineRunnerStepAndAdvance() {
  if (!requireSpaceCheckOff(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  routineDelegate.completeRunnerCurrentStepAndAdvance()
}

fun MainViewModel.finishRoutineRunnerSession(notes: String = "") =
  routineDelegate.finishRunnerSession(notes)

fun MainViewModel.resolveRoutineStepLiveStatus(
  step: com.example.familyos.model.RoutineStep
): com.example.familyos.model.RoutineLiveStepStatus = routineDelegate.resolveStepStatus(step)

fun MainViewModel.triggerRoutineStepLinkedAction(step: com.example.familyos.model.RoutineStep) =
  routineDelegate.triggerLinkedSpaceAction(step)

fun MainViewModel.generateRoutineWithAi(
  prompt: String,
  preferredBlock: com.example.familyos.model.RoutineTimeBlock?,
  privateItem: Boolean
) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Routine Generation is disabled for your profile.")
    return
  }
  routineDelegate.generateWithAi(prompt, preferredBlock, privateItem)
}

fun MainViewModel.acceptAiRoutineDraft(draft: com.example.familyos.model.HouseholdRoutine) {
  if (!requireSpaceCreate(GovernanceSpace.CHECKLISTS_ROUTINES)) return
  routineDelegate.acceptAiDraft(draft)
}

fun MainViewModel.resetRoutineAiState() = routineDelegate.resetAiState()

fun MainViewModel.openQuickPrintForRoutines(focusedRoutineId: String? = null) {
  routineDelegate.setFocusedPrintRoutineId(focusedRoutineId)
  val focused = focusedRoutineId?.let { id -> routines.value.firstOrNull { it.id == id } }
  openQuickPrint(
    title = focused?.title ?: "Household Routines",
    subtitle = "Preview AM/PM routines, step durations & toggle Ink-Saver B&W",
    sheets = listOf(com.example.familyos.model.PrintableSheetType.HOUSEHOLD_ROUTINES)
  )
}

// =========================================================================
// EM FINANCE & FAMILY HOME BANK DELEGATE FORWARDING
// =========================================================================

internal fun MainViewModel.recordChorePointAdjustmentToLedger(
  memberId: String,
  memberName: String,
  title: String,
  pointsDelta: Int
) {
  val resolvedId = memberId.ifBlank { _activePersonId.value }
  val resolvedName = memberName.ifBlank { getActivePersonName() }
  val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
  val log = ChoreActivityLog(
    id = "clog_hb_${UUID.randomUUID().toString().take(8)}",
    memberId = resolvedId,
    memberName = resolvedName,
    entryType = ChoreLogEntryType.BONUS_POINTS,
    title = title,
    pointsDelta = pointsDelta,
    dateString = today,
    timestampMillis = System.currentTimeMillis(),
    approvedByName = getActivePersonName()
  )
  viewModelScope.launch {
    repository.addChoreLog(log)
    launchCloudSync(
      clearQueueEntities = listOf("CHORE_LOG" to log.id),
      activityCategory = ActivityCategory.FINANCE,
      activityAction = ActivityAction.UPDATED,
      activitySummary = "$resolvedName: $title",
      activityDeepLink = "familyos://homebank"
    ) { hid, uids -> cloudWorkspaceSyncRepo.upsertChoreLog(hid, log, uids).getOrThrow() }
  }
}

fun MainViewModel.openFinanceHub(tab: com.example.familyos.ui.delegates.FinanceHubTab? = null) {
  if (!actorGovernance.value.isSpaceVisibleInNav(GovernanceSpace.FINANCE, _permissionsPolicy.value)) {
    showBanner("🔒 Finance & Home Bank is hidden for your profile.")
    return
  }
  if (tab != null) {
    financeDelegate.selectTab(tab)
  }
  val resolvedTab = financeDelegate.selectedTab.value
  _activeSpace.value = com.example.familyos.model.SpaceWorkspace.FINANCE
  _currentTab.value = resolvedTab.spaceTabIndex
  _activeSubScreen.value = null
}

fun MainViewModel.setFinanceScope(scope: com.example.familyos.model.FinanceScope) {
  financeDelegate.setActiveScope(scope)
  if (_activeSpace.value == com.example.familyos.model.SpaceWorkspace.FINANCE) {
    _currentTab.value = financeDelegate.selectedTab.value.spaceTabIndex
  }
}

fun MainViewModel.selectFinanceTab(tab: com.example.familyos.ui.delegates.FinanceHubTab) {
  financeDelegate.selectTab(tab)
  if (_activeSpace.value == com.example.familyos.model.SpaceWorkspace.FINANCE) {
    _currentTab.value = financeDelegate.selectedTab.value.spaceTabIndex
  }
}

fun MainViewModel.clearFinanceDuplicateWarning() = financeDelegate.clearDuplicateWarning()

fun MainViewModel.saveFinancialProfile(profile: com.example.familyos.model.FinancialProfile) {
  if (!requireSpaceEdit(GovernanceSpace.FINANCE, profile.ownerUid, "", "")) return
  financeDelegate.saveProfile(profile)
}

fun MainViewModel.saveFinanceMoneyLocation(location: com.example.familyos.model.MoneyLocation) {
  val existing = financeDelegate.moneyLocations.value.firstOrNull { it.id == location.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.FINANCE)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.FINANCE,
      existing.createdByUid.ifBlank { existing.ownerUid },
      existing.ownerMemberId,
      existing.createdByName
    )
  ) {
    return
  }
  financeDelegate.saveMoneyLocation(location)
}

fun MainViewModel.deleteFinanceMoneyLocation(location: com.example.familyos.model.MoneyLocation) {
  if (!requireSpaceDelete(
      GovernanceSpace.FINANCE,
      location.createdByUid.ifBlank { location.ownerUid },
      location.ownerMemberId,
      location.createdByName
    )
  ) return
  financeDelegate.deleteMoneyLocation(location)
}

fun MainViewModel.saveFinanceRecurringDeposit(deposit: com.example.familyos.model.RecurringDeposit) {
  val existing = financeDelegate.recurringDeposits.value.firstOrNull { it.id == deposit.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.FINANCE)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.FINANCE,
      existing.createdByUid.ifBlank { existing.ownerUid },
      "",
      existing.createdByName
    )
  ) {
    return
  }
  financeDelegate.saveRecurringDeposit(deposit)
}

fun MainViewModel.deleteFinanceRecurringDeposit(deposit: com.example.familyos.model.RecurringDeposit) {
  if (!requireSpaceDelete(
      GovernanceSpace.FINANCE,
      deposit.createdByUid.ifBlank { deposit.ownerUid },
      "",
      deposit.createdByName
    )
  ) return
  financeDelegate.deleteRecurringDeposit(deposit)
}

fun MainViewModel.recordFinanceTransaction(
  tx: com.example.familyos.model.AccountTransaction,
  allowDuplicateOverride: Boolean = false
) {
  if (!requireSpaceCreate(GovernanceSpace.FINANCE)) return
  financeDelegate.recordAccountTransaction(tx, allowDuplicateOverride)
}

fun MainViewModel.saveFinanceRecurringExpense(expense: com.example.familyos.model.RecurringExpense) {
  val existing = financeDelegate.recurringExpenses.value.firstOrNull { it.id == expense.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.FINANCE)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.FINANCE,
      existing.createdByUid.ifBlank { existing.ownerUid },
      "",
      existing.createdByName
    )
  ) {
    return
  }
  financeDelegate.saveRecurringExpense(expense)
}

fun MainViewModel.deleteFinanceRecurringExpense(expense: com.example.familyos.model.RecurringExpense) {
  if (!requireSpaceDelete(
      GovernanceSpace.FINANCE,
      expense.createdByUid.ifBlank { expense.ownerUid },
      "",
      expense.createdByName
    )
  ) return
  financeDelegate.deleteRecurringExpense(expense)
}

fun MainViewModel.toggleFinanceExpensePaid(
  expense: com.example.familyos.model.RecurringExpense,
  accountId: String? = null
) {
  if (!requireSpaceCheckOff(GovernanceSpace.FINANCE)) return
  financeDelegate.toggleExpensePaidThisMonth(expense, accountId)
}

fun MainViewModel.saveFinanceCreditCard(card: com.example.familyos.model.CreditCardAccount) {
  val existing = financeDelegate.creditCards.value.firstOrNull { it.id == card.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.FINANCE)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.FINANCE,
      existing.createdByUid.ifBlank { existing.ownerUid },
      "",
      existing.createdByName
    )
  ) {
    return
  }
  financeDelegate.saveCreditCard(card)
}

fun MainViewModel.deleteFinanceCreditCard(card: com.example.familyos.model.CreditCardAccount) {
  if (!requireSpaceDelete(
      GovernanceSpace.FINANCE,
      card.createdByUid.ifBlank { card.ownerUid },
      "",
      card.createdByName
    )
  ) return
  financeDelegate.deleteCreditCard(card)
}

fun MainViewModel.recordFinanceCardPayment(
  card: com.example.familyos.model.CreditCardAccount,
  amountCents: Long,
  sourceAccountId: String?
) {
  if (!requireSpaceCheckOff(GovernanceSpace.FINANCE)) return
  financeDelegate.recordCreditCardPayment(card, amountCents, sourceAccountId)
}

fun MainViewModel.saveFinanceMilestone(milestone: com.example.familyos.model.CoupleMilestone) {
  val existing = financeDelegate.milestones.value.firstOrNull { it.id == milestone.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.FINANCE)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.FINANCE,
      existing.createdByUid.ifBlank { existing.ownerUid },
      "",
      existing.createdByName
    )
  ) {
    return
  }
  financeDelegate.saveMilestone(milestone)
}

fun MainViewModel.contributeToFinanceMilestone(
  milestone: com.example.familyos.model.CoupleMilestone,
  amountCents: Long
) {
  if (!requireSpaceCheckOff(GovernanceSpace.FINANCE)) return
  financeDelegate.contributeToMilestone(milestone, amountCents)
}

fun MainViewModel.deleteFinanceMilestone(milestone: com.example.familyos.model.CoupleMilestone) {
  if (!requireSpaceDelete(
      GovernanceSpace.FINANCE,
      milestone.createdByUid.ifBlank { milestone.ownerUid },
      "",
      milestone.createdByName
    )
  ) return
  financeDelegate.deleteMilestone(milestone)
}

fun MainViewModel.saveFinanceWishlistItem(item: com.example.familyos.model.FinanceWishlistItem) {
  val existing = financeDelegate.financeWishlist.value.firstOrNull { it.id == item.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.FINANCE)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.FINANCE,
      existing.createdByUid.ifBlank { existing.ownerUid },
      "",
      existing.createdByName
    )
  ) {
    return
  }
  financeDelegate.saveFinanceWishlistItem(item)
}

fun MainViewModel.fundFinanceWishlistItem(
  item: com.example.familyos.model.FinanceWishlistItem,
  amountCents: Long
) {
  if (!requireSpaceCheckOff(GovernanceSpace.FINANCE)) return
  financeDelegate.fundFinanceWishlistItem(item, amountCents)
}

fun MainViewModel.toggleFinanceWishlistPurchased(item: com.example.familyos.model.FinanceWishlistItem) {
  if (!requireSpaceCheckOff(GovernanceSpace.FINANCE)) return
  financeDelegate.toggleFinanceWishlistPurchased(item)
}

fun MainViewModel.deleteFinanceWishlistItem(item: com.example.familyos.model.FinanceWishlistItem) {
  if (!requireSpaceDelete(
      GovernanceSpace.FINANCE,
      item.createdByUid.ifBlank { item.ownerUid },
      "",
      item.createdByName
    )
  ) return
  financeDelegate.deleteFinanceWishlistItem(item)
}

fun MainViewModel.trackSpaceWishlistInFinance(item: WishlistItem) {
  if (!actorGovernance.value.isSpaceVisibleInNav(GovernanceSpace.FINANCE, _permissionsPolicy.value)) {
    showBanner("🔒 Finance & Home Bank is hidden for your profile.")
    return
  }
  if (!requireSpaceCreate(GovernanceSpace.FINANCE)) return
  financeDelegate.importFamilyWishlistItemToFinance(item)
  _activeSubScreen.value = SubScreen.FINANCE
}

fun MainViewModel.recordFinanceMonthlyCheckIn(
  highlights: String,
  nextMonthFocus: String,
  stressScore: Int,
  incomeConsistent: Boolean
) {
  if (!requireSpaceCheckOff(GovernanceSpace.FINANCE)) return
  financeDelegate.recordMonthlyCheckIn(highlights, nextMonthFocus, stressScore, incomeConsistent)
}

fun MainViewModel.saveHomeBankAccount(account: com.example.familyos.model.HomeBankAccount) {
  val existing = financeDelegate.homeBankAccounts.value.firstOrNull { it.id == account.id }
  if (existing == null) {
    if (!requireSpaceCreate(GovernanceSpace.FINANCE)) return
  } else if (!requireSpaceEdit(
      GovernanceSpace.FINANCE,
      existing.ownerUid,
      existing.ownerMemberId,
      existing.ownerName
    )
  ) {
    return
  }
  financeDelegate.saveHomeBankAccount(account)
}

fun MainViewModel.deleteHomeBankAccount(account: com.example.familyos.model.HomeBankAccount) {
  if (!requireSpaceDelete(
      GovernanceSpace.FINANCE,
      account.ownerUid,
      account.ownerMemberId,
      account.ownerName
    )
  ) return
  financeDelegate.deleteHomeBankAccount(account)
}

fun MainViewModel.submitHomeBankTransferRequest(
  sourceAccount: com.example.familyos.model.HomeBankAccount,
  destinationAccount: com.example.familyos.model.HomeBankAccount?,
  requestType: com.example.familyos.model.TransferRequestType,
  amountCents: Long,
  title: String,
  note: String,
  payoutMethod: com.example.familyos.model.PayoutMethod
) {
  if (!requireSpaceCheckOff(GovernanceSpace.FINANCE)) return
  financeDelegate.submitTransferRequest(
    sourceAccount,
    destinationAccount,
    requestType,
    amountCents,
    title,
    note,
    payoutMethod
  )
}

fun MainViewModel.markHomeBankTransferPaid(request: com.example.familyos.model.HomeBankTransferRequest) {
  if (!actorGovernance.value.canApproveHomeBankTransfers()) {
    showBanner("⚠️ Only Admins or members with transfer approval permission can mark Home Bank payouts paid.")
    return
  }
  financeDelegate.markTransferPaid(request)
}

fun MainViewModel.settleOrCancelHomeBankTransfer(
  request: com.example.familyos.model.HomeBankTransferRequest,
  newStatus: com.example.familyos.model.TransferRequestStatus
) {
  if (newStatus != com.example.familyos.model.TransferRequestStatus.CANCELLED &&
    !actorGovernance.value.canApproveHomeBankTransfers()
  ) {
    showBanner("⚠️ Only Admins or members with transfer approval permission can settle Home Bank requests.")
    return
  }
  financeDelegate.settleOrCancelTransferRequest(request, newStatus)
}

fun MainViewModel.creditHomeBankJar(
  account: com.example.familyos.model.HomeBankAccount,
  amountCents: Long,
  category: com.example.familyos.model.HomeBankTxCategory,
  note: String
) {
  if (!actorGovernance.value.canApproveHomeBankTransfers() &&
    !requireSpaceEdit(
      GovernanceSpace.FINANCE,
      account.ownerUid,
      account.ownerMemberId,
      account.ownerName
    )
  ) return
  financeDelegate.creditJarDirectly(account, amountCents, category, note)
}

fun MainViewModel.saveHomeBankRule(rule: com.example.familyos.model.HomeBankRule) {
  if (!actorGovernance.value.canApproveHomeBankTransfers() && !requireManageSettingsOrBudgets()) return
  financeDelegate.saveHomeBankRule(rule)
}

fun MainViewModel.deleteHomeBankRule(rule: com.example.familyos.model.HomeBankRule) {
  if (!actorGovernance.value.canApproveHomeBankTransfers() && !requireManageSettingsOrBudgets()) return
  financeDelegate.deleteHomeBankRule(rule)
}

fun MainViewModel.runHomeBankAllowanceCyclesNow() {
  if (!actorGovernance.value.canApproveHomeBankTransfers()) {
    showBanner("⚠️ Only Admins or members with transfer approval permission can run allowance cycles.")
    return
  }
  financeDelegate.runAllowanceCyclesNow()
}

fun MainViewModel.applyHomeBankSaveInterestNow() {
  if (!actorGovernance.value.canApproveHomeBankTransfers()) {
    showBanner("⚠️ Only Admins or members with transfer approval permission can apply Save jar interest.")
    return
  }
  financeDelegate.applyMonthlySaveJarInterestNow()
}

fun MainViewModel.convertChorePointsToHomeBank(
  memberId: String,
  memberName: String,
  points: Int
) {
  if (!requireSpaceCheckOff(GovernanceSpace.FINANCE)) return
  financeDelegate.convertChorePointsToHomeBank(memberId, memberName, points)
}

fun MainViewModel.saveFinanceAccessMember(member: com.example.familyos.model.FinanceAccessMember) =
  financeDelegate.saveFinanceAccessMember(member)

fun MainViewModel.updateFinanceGovernanceRules(rules: com.example.familyos.model.FinanceGovernanceRules) =
  financeDelegate.updateGovernanceRules(rules)

fun MainViewModel.addFinanceMerchantRule(
  keyword: String,
  category: com.example.familyos.model.AccountTxCategory,
  defaultNote: String
) = financeDelegate.addMerchantRule(keyword, category, defaultNote)

fun MainViewModel.removeFinanceMerchantRule(ruleId: String) =
  financeDelegate.removeMerchantRule(ruleId)

fun MainViewModel.askFinanceAiAdvisor(question: String) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ Finance AI Advisor is disabled for your profile.")
    return
  }
  financeDelegate.askAiAdvisor(question)
}

fun MainViewModel.runFinanceAiAudit() {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ Finance AI Audit is disabled for your profile.")
    return
  }
  financeDelegate.runFinancialHealthAudit()
}

fun MainViewModel.scanFinanceReceipt(bitmap: android.graphics.Bitmap, previewUri: String = "") {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Receipt Scanner is disabled for your profile.")
    return
  }
  financeDelegate.scanReceiptBitmap(bitmap, previewUri)
}

fun MainViewModel.postScannedFinanceReceipt(
  receipt: com.example.familyos.model.ReceiptScanResult,
  accountId: String,
  previewUri: String = ""
) {
  if (!requireSpaceCreate(GovernanceSpace.FINANCE)) return
  financeDelegate.postScannedReceiptAsTransaction(receipt, accountId, previewUri)
}

fun MainViewModel.resetFinanceAiState() = financeDelegate.resetAiState()

fun MainViewModel.openQuickPrintForFinance(
  primarySheet: com.example.familyos.model.PrintableSheetType =
    com.example.familyos.model.PrintableSheetType.FINANCE_CASHFLOW_CONTINUITY
) {
  openQuickPrint(
    title = "Financial Continuity & Home Bank Kit",
    subtitle = "Cash flow, bills & cards, Home Bank jars & Ink-Saver B&W",
    sheets = listOf(
      primarySheet,
      com.example.familyos.model.PrintableSheetType.FINANCE_CASHFLOW_CONTINUITY,
      com.example.familyos.model.PrintableSheetType.BILLS_CARDS_SCHEDULE,
      com.example.familyos.model.PrintableSheetType.HOME_BANK_JARS_LEDGER
    ).distinct()
  )
}

// =========================================================================
// FAMILY EMERGENCY READINESS & MUSCLE-MEMORY TRAINING DELEGATE FORWARDING
// =========================================================================

val MainViewModel.emergencySnapshot: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.EmergencyReadinessSnapshot>
  get() = emergencyReadinessDelegate.snapshot

val MainViewModel.emergencyReadinessSummary: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.HouseholdReadinessSummary>
  get() = emergencyReadinessDelegate.readinessSummary

val MainViewModel.emergencyMemberSummaries: kotlinx.coroutines.flow.StateFlow<List<com.example.familyos.model.MemberReadinessSummary>>
  get() = emergencyReadinessDelegate.memberSummaries

val MainViewModel.activeEmergencyDrill: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.ActiveLiveDrillState?>
  get() = emergencyReadinessDelegate.activeDrill

val MainViewModel.emergencyAiState: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.EmergencyAiUiState>
  get() = emergencyReadinessDelegate.aiState

val MainViewModel.emergencyPosterUiState: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.EmergencyPosterUiState>
  get() = emergencyReadinessDelegate.posterUiState

val MainViewModel.nationalSafetyAiState: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.NationalSafetyAiUiState>
  get() = emergencyReadinessDelegate.nationalSafetyAiState

fun MainViewModel.selectNationalEmergencyCountry(countryCode: String) =
  emergencyReadinessDelegate.selectNationalCountry(countryCode)

fun MainViewModel.lookupNationalCountryWithAi(countryQuery: String) =
  emergencyReadinessDelegate.lookupCountryHotlinesWithAi(countryQuery)

fun MainViewModel.toggleEmergencySpeedDialPin(contactId: String) =
  emergencyReadinessDelegate.toggleSpeedDialPin(contactId)

fun MainViewModel.saveNationalEmergencyContact(contact: com.example.familyos.model.NationalEmergencyContact) =
  emergencyReadinessDelegate.saveNationalContact(contact)

fun MainViewModel.restoreNationalEmergencyContactDefault(contactId: String) =
  emergencyReadinessDelegate.restoreNationalContactToDefault(contactId)

fun MainViewModel.resetActiveCountryEmergencyContactsToDefaults() =
  emergencyReadinessDelegate.resetActiveCountryContactsToDefaults()

fun MainViewModel.deleteNationalEmergencyContact(contactId: String) =
  emergencyReadinessDelegate.deleteNationalContact(contactId)

fun MainViewModel.tailorCivicRightsWithAi(scenarioType: com.example.familyos.model.CivicRightsScenarioType) =
  emergencyReadinessDelegate.tailorRightsGuideWithAi(scenarioType)

fun MainViewModel.savePersonalLegalContact(name: String, phone: String) =
  emergencyReadinessDelegate.savePersonalLegalContact(name, phone)

fun MainViewModel.saveCivicRightsPersonalNote(
  scenarioType: com.example.familyos.model.CivicRightsScenarioType,
  note: String
) = emergencyReadinessDelegate.saveRightsPersonalNote(scenarioType, note)

fun MainViewModel.clearNationalSafetyAiState() =
  emergencyReadinessDelegate.clearNationalSafetyAiState()

fun MainViewModel.speakCalmRightsScript(scriptText: String) =
  emergencyReadinessDelegate.speakCalmRightsScript(scriptText)

fun MainViewModel.syncEmergencyHouseholdRoster(members: List<com.example.familyos.model.FamilyMember>) {
  emergencyReadinessDelegate.syncHouseholdRoster(members)
  val hid = _householdDocId.value
  if (hid.isNotBlank()) {
    emergencyReadinessDelegate.attachCloudSync(hid)
  }
}

// -----------------------------------------------------------------------------
// Household Roles & Responsibilities + Child Training & Development Preparedness
// -----------------------------------------------------------------------------

val MainViewModel.rolesAndParentingSnapshot: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.RolesAndParentingSnapshot>
  get() = rolesAndParentingDelegate.snapshot

val MainViewModel.rolesAndParentingSummary: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.RolesAndParentingSummary>
  get() = rolesAndParentingDelegate.summary

fun MainViewModel.syncRolesAndParentingRoster(members: List<com.example.familyos.model.FamilyMember>) {
  rolesAndParentingDelegate.syncHouseholdRoster(members)
  val hid = _householdDocId.value
  if (hid.isNotBlank()) {
    rolesAndParentingDelegate.attachCloudSync(hid)
  }
}

fun MainViewModel.hasParentingRoleTitleForMember(memberId: String): Boolean =
  rolesAndParentingDelegate.hasParentingTitleForMember(memberId)

fun MainViewModel.updateHouseholdMemberMission(memberId: String, mission: String) =
  rolesAndParentingDelegate.updateMemberMission(memberId, mission)

fun MainViewModel.addRoleToHouseholdMember(
  member: com.example.familyos.model.FamilyMember,
  roleTitle: com.example.familyos.model.HouseholdRoleTitle,
  customTitle: String = "",
  summary: String = "",
  includeStarterDuties: Boolean = true
) = rolesAndParentingDelegate.addRoleToMember(member, roleTitle, customTitle, summary, includeStarterDuties)

fun MainViewModel.deleteRoleFromHouseholdMember(memberId: String, roleId: String) =
  rolesAndParentingDelegate.deleteRoleFromMember(memberId, roleId)

fun MainViewModel.saveHouseholdResponsibility(
  memberId: String,
  roleId: String,
  item: com.example.familyos.model.HouseholdResponsibilityItem
) = rolesAndParentingDelegate.saveResponsibilityForRole(memberId, roleId, item)

fun MainViewModel.deleteHouseholdResponsibility(memberId: String, roleId: String, responsibilityId: String) =
  rolesAndParentingDelegate.deleteResponsibilityFromRole(memberId, roleId, responsibilityId)

fun MainViewModel.updateParentingJourneyHeader(title: String, expectedDueDateLabel: String) =
  rolesAndParentingDelegate.updateParentingJourneyHeader(title, expectedDueDateLabel)

fun MainViewModel.togglePreBirthChecklistItem(itemId: String) =
  rolesAndParentingDelegate.togglePreBirthChecklistItem(itemId)

fun MainViewModel.savePreBirthChecklistItem(item: com.example.familyos.model.PreBirthChecklistItem) =
  rolesAndParentingDelegate.savePreBirthChecklistItem(item)

fun MainViewModel.deletePreBirthChecklistItem(itemId: String) =
  rolesAndParentingDelegate.deletePreBirthChecklistItem(itemId)

fun MainViewModel.syncPreBirthChecklistToHub() =
  rolesAndParentingDelegate.syncPreBirthChecklistToHub()

fun MainViewModel.savePreBirthBudgetItem(item: com.example.familyos.model.PreBirthBudgetItem) =
  rolesAndParentingDelegate.savePreBirthBudgetItem(item)

fun MainViewModel.addSavingsToPreBirthBudgetItem(itemId: String, deltaCents: Long) =
  rolesAndParentingDelegate.addSavingsToBudgetItem(itemId, deltaCents)

fun MainViewModel.togglePreBirthBudgetPurchased(itemId: String) =
  rolesAndParentingDelegate.toggleBudgetItemPurchased(itemId)

fun MainViewModel.deletePreBirthBudgetItem(itemId: String) =
  rolesAndParentingDelegate.deletePreBirthBudgetItem(itemId)

fun MainViewModel.syncPreBirthBudgetToFinance() =
  rolesAndParentingDelegate.syncPreBirthBudgetToFinance()

fun MainViewModel.saveParentingCoreValue(value: com.example.familyos.model.FamilyCoreValue) =
  rolesAndParentingDelegate.saveCoreValue(value)

fun MainViewModel.deleteParentingCoreValue(valueId: String) =
  rolesAndParentingDelegate.deleteCoreValue(valueId)

fun MainViewModel.saveParentingDisciplineEntry(entry: com.example.familyos.model.DisciplinePlaybookEntry) =
  rolesAndParentingDelegate.saveDisciplineEntry(entry)

fun MainViewModel.toggleParentingDisciplineAligned(entryId: String) =
  rolesAndParentingDelegate.toggleDisciplineParentAligned(entryId)

fun MainViewModel.deleteParentingDisciplineEntry(entryId: String) =
  rolesAndParentingDelegate.deleteDisciplineEntry(entryId)

fun MainViewModel.toggleParentingMilestoneMastered(milestoneId: String) =
  rolesAndParentingDelegate.toggleMilestoneMastered(milestoneId)

fun MainViewModel.saveParentingTrainingMilestone(milestone: com.example.familyos.model.ChildTrainingMilestone) =
  rolesAndParentingDelegate.saveTrainingMilestone(milestone)

fun MainViewModel.deleteParentingTrainingMilestone(milestoneId: String) =
  rolesAndParentingDelegate.deleteTrainingMilestone(milestoneId)

// -----------------------------------------------------------------------------
// Family Health, Medications, Complaints, Cabinet & Remedies Hub
// -----------------------------------------------------------------------------

val MainViewModel.healthMedicineSnapshot: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.HealthMedicineSnapshot>
  get() = healthMedicineDelegate.snapshot

val MainViewModel.healthMedicineSummary: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.HealthMedicineSummary>
  get() = healthMedicineDelegate.summary

val MainViewModel.healthAiUiState: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.HealthAiUiState>
  get() = healthMedicineDelegate.aiState

fun MainViewModel.openHealthMedicineHub() {
  val hid = _householdDocId.value
  if (hid.isNotBlank()) {
    healthMedicineDelegate.attachCloudSync(hid)
  }
  openSubScreen(SubScreen.HEALTH_MEDICINE)
}

fun MainViewModel.saveMedicationSchedule(schedule: com.example.familyos.model.MedicationReminderSchedule) =
  healthMedicineDelegate.saveSchedule(schedule)

fun MainViewModel.toggleMedicationReminder(scheduleId: String) =
  healthMedicineDelegate.toggleScheduleReminder(scheduleId)

fun MainViewModel.deleteMedicationSchedule(scheduleId: String) =
  healthMedicineDelegate.deleteSchedule(scheduleId)

fun MainViewModel.logMedicationDose(
  schedule: com.example.familyos.model.MedicationReminderSchedule,
  scheduledTime: String,
  status: com.example.familyos.model.DoseLogStatus
) = healthMedicineDelegate.logDose(schedule, scheduledTime, status)

fun MainViewModel.clearMedicationDoseLog(scheduleId: String, scheduledTime: String) =
  healthMedicineDelegate.clearDoseLog(scheduleId, scheduledTime)

fun MainViewModel.syncMemberMedicationsToRoutinesHub(member: com.example.familyos.model.FamilyMember) =
  healthMedicineDelegate.syncMemberSchedulesToRoutinesHub(member)

fun MainViewModel.saveMedicalComplaint(complaint: com.example.familyos.model.MemberMedicalComplaint) =
  healthMedicineDelegate.saveComplaint(complaint)

fun MainViewModel.updateMedicalComplaintStatus(complaintId: String, status: com.example.familyos.model.ComplaintStatus) =
  healthMedicineDelegate.updateComplaintStatus(complaintId, status)

fun MainViewModel.deleteMedicalComplaint(complaintId: String) =
  healthMedicineDelegate.deleteComplaint(complaintId)

fun MainViewModel.saveComplaintTreatment(
  complaintId: String,
  treatment: com.example.familyos.model.AppliedTreatmentRecord
) = healthMedicineDelegate.saveTreatmentForComplaint(complaintId, treatment)

fun MainViewModel.deleteComplaintTreatment(complaintId: String, treatmentId: String) =
  healthMedicineDelegate.deleteTreatmentFromComplaint(complaintId, treatmentId)

fun MainViewModel.saveMedicineCabinetItem(item: com.example.familyos.model.MedicineCabinetItem) =
  healthMedicineDelegate.saveCabinetItem(item)

fun MainViewModel.adjustMedicineCabinetQty(itemId: String, delta: Int) =
  healthMedicineDelegate.adjustCabinetQuantity(itemId, delta)

fun MainViewModel.deleteMedicineCabinetItem(itemId: String) =
  healthMedicineDelegate.deleteCabinetItem(itemId)

fun MainViewModel.pushCabinetRefillToShopping(item: com.example.familyos.model.MedicineCabinetItem) =
  healthMedicineDelegate.pushCabinetItemToShoppingList(item)

fun MainViewModel.pushSuggestedRemedyToShopping(itemTitle: String) =
  healthMedicineDelegate.pushSuggestedRemedyToShoppingList(itemTitle)

fun MainViewModel.askHealthWellnessAi(
  symptomQuery: String,
  member: com.example.familyos.model.FamilyMember?,
  recordedAllergies: List<String>
) = healthMedicineDelegate.askAiWellnessAdvisor(symptomQuery, member, recordedAllergies)

fun MainViewModel.resetHealthWellnessAi() =
  healthMedicineDelegate.resetAiAdvisor()

fun MainViewModel.startEmergencyLiveDrill(
  scenarioId: String,
  participants: Set<String> = emptySet(),
  isSurprise: Boolean = false,
  kidMode: Boolean = false,
  voice: Boolean = true
) = emergencyReadinessDelegate.startLiveDrill(scenarioId, participants, isSurprise, kidMode, voice)

fun MainViewModel.triggerRandomEmergencySurpriseDrill() =
  emergencyReadinessDelegate.triggerRandomSurpriseDrill()

fun MainViewModel.toggleEmergencyDrillPause() = emergencyReadinessDelegate.toggleDrillPause()
fun MainViewModel.toggleEmergencyDrillVoice() = emergencyReadinessDelegate.toggleDrillVoiceCoach()
fun MainViewModel.toggleEmergencyDrillKidMode() = emergencyReadinessDelegate.toggleDrillKidMode()
fun MainViewModel.repeatEmergencyDrillVoice() = emergencyReadinessDelegate.repeatCurrentStepVoice()
fun MainViewModel.previousEmergencyDrillStep() = emergencyReadinessDelegate.previousDrillStep()
fun MainViewModel.completeEmergencyDrillStep() = emergencyReadinessDelegate.completeCurrentDrillStep()
fun MainViewModel.dismissActiveEmergencyDrill() = emergencyReadinessDelegate.dismissActiveDrill()

fun MainViewModel.updateEmergencyScenarioRoles(
  scenarioId: String,
  roles: List<com.example.familyos.model.EmergencyRoleAssignment>
) = emergencyReadinessDelegate.updateScenarioRoles(scenarioId, roles)

fun MainViewModel.deleteCustomEmergencyScenario(scenarioId: String) =
  emergencyReadinessDelegate.deleteCustomScenario(scenarioId)

fun MainViewModel.generateAiEmergencyScenario(prompt: String) =
  emergencyReadinessDelegate.generateAiCustomScenario(prompt)

fun MainViewModel.savePreviewedAiEmergencyScenario(includeSupplies: Boolean) =
  emergencyReadinessDelegate.savePreviewedAiScenario(includeSupplies)

fun MainViewModel.clearAiEmergencyScenarioState() =
  emergencyReadinessDelegate.clearAiScenarioState()

fun MainViewModel.rateEmergencyFlashcard(
  cardId: String,
  rating: com.example.familyos.model.FlashcardRating
) = emergencyReadinessDelegate.rateFlashcard(cardId, rating)

fun MainViewModel.recordEmergencyQuizAttempt(scenarioId: String, correct: Int, total: Int) =
  emergencyReadinessDelegate.recordQuizAttempt(scenarioId, correct, total)

fun MainViewModel.saveEmergencySupplyItem(item: com.example.familyos.model.EmergencySupplyItem) =
  emergencyReadinessDelegate.saveSupplyItem(item)

fun MainViewModel.deleteEmergencySupplyItem(supplyId: String) =
  emergencyReadinessDelegate.deleteSupplyItem(supplyId)

fun MainViewModel.updateEmergencySupplyQuantity(supplyId: String, qty: Int) =
  emergencyReadinessDelegate.updateSupplyQuantity(supplyId, qty)

fun MainViewModel.pushEmergencySupplyToShopping(supplyId: String) =
  emergencyReadinessDelegate.pushSupplyToShoppingList(supplyId)

fun MainViewModel.pushAllNeededEmergencySuppliesToShopping() =
  emergencyReadinessDelegate.pushAllNeededSuppliesToShoppingList()

fun MainViewModel.toggleAutoPushEmergencySupplies(enabled: Boolean) =
  emergencyReadinessDelegate.toggleAutoPushSuppliesToShopping(enabled)

fun MainViewModel.saveEmergencyHomeProfile(profile: com.example.familyos.model.HomeSafetyProfile) =
  emergencyReadinessDelegate.saveHomeProfile(profile)

fun MainViewModel.saveEmergencyHomeSpot(spot: com.example.familyos.model.HomeSafetySpot) =
  emergencyReadinessDelegate.saveHomeSpot(spot)

fun MainViewModel.attachEmergencySpotPhoto(spotId: String, uri: android.net.Uri) =
  emergencyReadinessDelegate.attachPhotoToHomeSpot(spotId, uri)

fun MainViewModel.saveEmergencyMedicalCard(card: com.example.familyos.model.MemberMedicalCard) =
  emergencyReadinessDelegate.saveMedicalCard(card)

fun MainViewModel.saveEmergencyScheduleRule(rule: com.example.familyos.model.DrillScheduleRule) =
  emergencyReadinessDelegate.saveScheduleRule(rule)

fun MainViewModel.deleteEmergencyScheduleRule(ruleId: String) =
  emergencyReadinessDelegate.deleteScheduleRule(ruleId)

fun MainViewModel.createLinkedEmergencyChecklist(scenarioId: String) =
  emergencyReadinessDelegate.createLinkedEmergencyChecklist(scenarioId)

fun MainViewModel.generateEmergencyPosterIllustration(scenarioId: String) =
  emergencyReadinessDelegate.generatePosterIllustration(scenarioId)

// =========================================================================
// FAMILY WEALTH, FINANCIAL MASTERY & SUSTAINABILITY ACADEMY FORWARDING
// =========================================================================

val MainViewModel.wealthSnapshot: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.WealthSustainabilitySnapshot>
  get() = wealthSustainabilityDelegate.snapshot

val MainViewModel.wealthActiveSection: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.WealthWorkspaceSection>
  get() = wealthSustainabilityDelegate.activeSection

val MainViewModel.wealthSelectedAgeTier: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.WealthAgeTier>
  get() = wealthSustainabilityDelegate.selectedAgeTier

val MainViewModel.wealthNetWorthReport: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.HouseholdNetWorthReport>
  get() = wealthSustainabilityDelegate.netWorthReport

val MainViewModel.wealthEcoSavingsSummary: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.EcoSavingsSummary>
  get() = wealthSustainabilityDelegate.ecoSavingsSummary

val MainViewModel.wealthMasteryOverview: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.WealthMasteryOverview>
  get() = wealthSustainabilityDelegate.masteryOverview

val MainViewModel.wealthAllLessons: kotlinx.coroutines.flow.StateFlow<List<com.example.familyos.model.WealthLessonModule>>
  get() = wealthSustainabilityDelegate.allLessons

val MainViewModel.wealthAiCoachState: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.WealthAiCoachUiState>
  get() = wealthSustainabilityDelegate.aiCoachState

val MainViewModel.wealthPrintUiState: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.WealthPrintUiState>
  get() = wealthSustainabilityDelegate.printUiState

fun MainViewModel.openFinanceWealthAcademy(
  section: com.example.familyos.model.WealthWorkspaceSection = com.example.familyos.model.WealthWorkspaceSection.DASHBOARD
) {
  wealthSustainabilityDelegate.selectSection(section)
  openFinanceHub(com.example.familyos.ui.delegates.FinanceHubTab.WEALTH_ECO)
}

fun MainViewModel.syncWealthHouseholdRoster(members: List<com.example.familyos.model.FamilyMember>) {
  wealthSustainabilityDelegate.syncHouseholdRoster(members)
  val hid = _householdDocId.value
  if (hid.isNotBlank()) {
    wealthSustainabilityDelegate.attachCloudSync(hid)
  }
}

fun MainViewModel.selectWealthWorkspaceSection(section: com.example.familyos.model.WealthWorkspaceSection) =
  wealthSustainabilityDelegate.selectSection(section)

fun MainViewModel.selectWealthAgeTier(tier: com.example.familyos.model.WealthAgeTier) =
  wealthSustainabilityDelegate.selectAgeTier(tier)

fun MainViewModel.saveWealthAsset(item: com.example.familyos.model.WealthAssetItem) =
  wealthSustainabilityDelegate.saveAsset(item)

fun MainViewModel.deleteWealthAsset(assetId: String) =
  wealthSustainabilityDelegate.deleteAsset(assetId)

fun MainViewModel.saveWealthLiability(item: com.example.familyos.model.WealthLiabilityItem) =
  wealthSustainabilityDelegate.saveLiability(item)

fun MainViewModel.deleteWealthLiability(liabilityId: String) =
  wealthSustainabilityDelegate.deleteLiability(liabilityId)

fun MainViewModel.saveWealthSinkingFund(fund: com.example.familyos.model.WealthSinkingFund) =
  wealthSustainabilityDelegate.saveSinkingFund(fund)

fun MainViewModel.contributeToWealthSinkingFund(fundId: String, amountCents: Long) =
  wealthSustainabilityDelegate.contributeToSinkingFund(fundId, amountCents)

fun MainViewModel.deleteWealthSinkingFund(fundId: String) =
  wealthSustainabilityDelegate.deleteSinkingFund(fundId)

fun MainViewModel.saveEcoSavingsEntry(entry: com.example.familyos.model.EcoSavingsEntry) =
  wealthSustainabilityDelegate.saveEcoEntry(entry)

fun MainViewModel.toggleEcoSavingsEntryActive(entryId: String) =
  wealthSustainabilityDelegate.toggleEcoEntryActive(entryId)

fun MainViewModel.deleteEcoSavingsEntry(entryId: String) =
  wealthSustainabilityDelegate.deleteEcoEntry(entryId)

fun MainViewModel.completeWealthLessonQuiz(
  lesson: com.example.familyos.model.WealthLessonModule,
  correctCount: Int,
  totalCount: Int
) = wealthSustainabilityDelegate.completeLessonQuiz(lesson, correctCount, totalCount)

fun MainViewModel.deleteCustomWealthAiLesson(lessonId: String) =
  wealthSustainabilityDelegate.deleteCustomAiLesson(lessonId)

fun MainViewModel.saveKidFourJarProfile(profile: com.example.familyos.model.KidFourJarProfile) =
  wealthSustainabilityDelegate.saveKidFourJarProfile(profile)

fun MainViewModel.toggleKidMoneyChallenge(challengeId: String, memberId: String, memberName: String) =
  wealthSustainabilityDelegate.toggleKidChallengeComplete(challengeId, memberId, memberName)

fun MainViewModel.recordFamilyMoneyCouncil(
  gratitudeWins: String,
  nextMonthFocus: String,
  ecoCommitment: String,
  kidsHighlight: String,
  participants: List<String>
) = wealthSustainabilityDelegate.recordMoneyCouncil(
  gratitudeWins, nextMonthFocus, ecoCommitment, kidsHighlight, participants
)

fun MainViewModel.updateFamilyLegacy(statement: String, givingPercentGoal: Int) =
  wealthSustainabilityDelegate.updateFamilyLegacy(statement, givingPercentGoal)

fun MainViewModel.generateAiWealthCoachPlan(
  prompt: String,
  ageTier: com.example.familyos.model.WealthAgeTier
) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Family Wealth Coach is disabled for your profile.")
    return
  }
  wealthSustainabilityDelegate.generateAiWealthCoachPlan(prompt, ageTier)
}

fun MainViewModel.savePreviewedAiWealthCoachPlan(includeTrackers: Boolean = true) =
  wealthSustainabilityDelegate.savePreviewedAiCoachPlan(includeTrackers)

fun MainViewModel.clearAiWealthCoachState() =
  wealthSustainabilityDelegate.clearAiCoachState()

fun MainViewModel.generateWealthPrintableArtwork(sheetType: com.example.familyos.model.WealthPrintSheetType) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Artwork Generation is disabled for your profile.")
    return
  }
  wealthSustainabilityDelegate.generatePrintableArtwork(sheetType)
}

// =========================================================================
// FAMILY COMMUNICATION, ETHICAL LEADERSHIP & SOCIAL PSYCHOLOGY MASTERY
// =========================================================================

val MainViewModel.communicationMasterySnapshot: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.CommunicationMasterySnapshot>
  get() = communicationMasteryDelegate.snapshot

val MainViewModel.communicationActiveSection: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.CommunicationWorkspaceSection>
  get() = communicationMasteryDelegate.activeSection

val MainViewModel.communicationSelectedMemberId: kotlinx.coroutines.flow.StateFlow<String>
  get() = communicationMasteryDelegate.selectedMemberId

val MainViewModel.communicationSelectedAgeTier: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.CommunicationAgeTier>
  get() = communicationMasteryDelegate.selectedAgeTier

val MainViewModel.communicationMasteryOverview: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.CommunicationMasteryOverview>
  get() = communicationMasteryDelegate.masteryOverview

val MainViewModel.communicationAllLessons: kotlinx.coroutines.flow.StateFlow<List<com.example.familyos.model.CommunicationLessonModule>>
  get() = communicationMasteryDelegate.allLessons

val MainViewModel.communicationRoleplayState: kotlinx.coroutines.flow.StateFlow<com.example.familyos.ui.delegates.RoleplayUiState>
  get() = communicationMasteryDelegate.roleplayState

val MainViewModel.communicationRewriterState: kotlinx.coroutines.flow.StateFlow<com.example.familyos.ui.delegates.RewriterUiState>
  get() = communicationMasteryDelegate.rewriterState

val MainViewModel.communicationCustomLessonState: kotlinx.coroutines.flow.StateFlow<com.example.familyos.ui.delegates.CustomLessonUiState>
  get() = communicationMasteryDelegate.customLessonState

val MainViewModel.communicationIsPolishingPlan: kotlinx.coroutines.flow.StateFlow<Boolean>
  get() = communicationMasteryDelegate.isPolishingPlan

val MainViewModel.communicationPrintUiState: kotlinx.coroutines.flow.StateFlow<com.example.familyos.ui.delegates.CommPrintUiState>
  get() = communicationMasteryDelegate.printUiState

fun MainViewModel.openRelationshipsMastery(
  section: com.example.familyos.model.CommunicationWorkspaceSection = com.example.familyos.model.CommunicationWorkspaceSection.STUDIO
) {
  communicationMasteryDelegate.selectSection(section)
  selectRelationshipsTab(com.example.familyos.ui.delegates.RelationshipsTab.SOCIAL_MASTERY)
  openSubScreen(SubScreen.RELATIONSHIPS)
}

fun MainViewModel.syncCommunicationRoster(members: List<com.example.familyos.model.FamilyMember>) {
  communicationMasteryDelegate.syncHouseholdRoster(members)
  val hid = _householdDocId.value
  if (hid.isNotBlank()) {
    communicationMasteryDelegate.attachCloudSync(hid)
  }
}

fun MainViewModel.selectCommunicationSection(section: com.example.familyos.model.CommunicationWorkspaceSection) =
  communicationMasteryDelegate.selectSection(section)

fun MainViewModel.selectCommunicationMember(memberId: String) =
  communicationMasteryDelegate.selectMember(memberId)

fun MainViewModel.selectCommunicationAgeTier(tier: com.example.familyos.model.CommunicationAgeTier) =
  communicationMasteryDelegate.selectAgeTier(tier)

fun MainViewModel.completeArticulationDrill(drill: com.example.familyos.model.ArticulationDrill, selfRating: Int) =
  communicationMasteryDelegate.completeArticulationDrill(drill, selfRating)

fun MainViewModel.completeCommunicationLessonQuiz(
  lesson: com.example.familyos.model.CommunicationLessonModule,
  correctCount: Int,
  totalCount: Int
) = communicationMasteryDelegate.completeLessonQuiz(lesson, correctCount, totalCount)

fun MainViewModel.deleteCustomCommunicationLesson(lessonId: String) =
  communicationMasteryDelegate.deleteCustomAiLesson(lessonId)

fun MainViewModel.acceptPsychologyChallenge(card: com.example.familyos.model.PsychologyTechniqueCard) =
  communicationMasteryDelegate.acceptPsychologyChallenge(card)

fun MainViewModel.completePsychologyChallenge(card: com.example.familyos.model.PsychologyTechniqueCard, reflection: String) =
  communicationMasteryDelegate.completePsychologyChallenge(card, reflection)

fun MainViewModel.startCommunicationRoleplayPreset(preset: com.example.familyos.model.RoleplayScenarioPreset) =
  communicationMasteryDelegate.startRoleplayPreset(preset)

fun MainViewModel.startCustomCommunicationRoleplay(
  scenarioTitle: String,
  counterpartRole: String,
  openingLine: String,
  coachingGoal: String
) = communicationMasteryDelegate.startCustomRoleplay(scenarioTitle, counterpartRole, openingLine, coachingGoal)

fun MainViewModel.sendCommunicationRoleplayTurn(userMessage: String) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Roleplay Coach is disabled for your profile.")
    return
  }
  communicationMasteryDelegate.sendRoleplayTurn(userMessage)
}

fun MainViewModel.gradeCommunicationRoleplay() {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Roleplay Coach is disabled for your profile.")
    return
  }
  communicationMasteryDelegate.gradeActiveRoleplay()
}

fun MainViewModel.resetCommunicationRoleplay() =
  communicationMasteryDelegate.resetRoleplaySession()

fun MainViewModel.rewriteCommunicationDraft(draftText: String, goalLabel: String, audienceContext: String) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Message & Speech Rewriter is disabled for your profile.")
    return
  }
  communicationMasteryDelegate.rewriteDraft(draftText, goalLabel, audienceContext)
}

fun MainViewModel.saveFavoriteCommunicationRewrite(variation: com.example.familyos.model.RewriteVariation) =
  communicationMasteryDelegate.saveFavoriteRewrite(variation)

fun MainViewModel.deleteSavedCommunicationRewrite(id: String) =
  communicationMasteryDelegate.deleteSavedRewrite(id)

fun MainViewModel.generateCustomCommunicationLesson(topicRequest: String, ageTier: com.example.familyos.model.CommunicationAgeTier) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Custom Lessons are disabled for your profile.")
    return
  }
  communicationMasteryDelegate.generateCustomLesson(topicRequest, ageTier)
}

fun MainViewModel.savePreviewedCommunicationLesson() =
  communicationMasteryDelegate.savePreviewedCustomLesson()

fun MainViewModel.clearCustomCommunicationLessonPreview() =
  communicationMasteryDelegate.clearCustomLessonPreview()

fun MainViewModel.saveToughConversationPlan(plan: com.example.familyos.model.ToughConversationPlan) =
  communicationMasteryDelegate.saveToughConversationPlan(plan)

fun MainViewModel.deleteToughConversationPlan(planId: String) =
  communicationMasteryDelegate.deleteToughConversationPlan(planId)

fun MainViewModel.completeToughConversationPlan(
  plan: com.example.familyos.model.ToughConversationPlan,
  outcomeReflection: String,
  alsoLogCheckIn: Boolean
) = communicationMasteryDelegate.completeToughConversationPlan(plan, outcomeReflection, alsoLogCheckIn)

fun MainViewModel.polishToughPlanWithAi(
  contactLabel: String,
  relationshipContext: String,
  goalTitle: String,
  existingNotes: String,
  onResult: (com.example.familyos.model.ToughConversationPlan) -> Unit
) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Script Polish is disabled for your profile.")
    return
  }
  communicationMasteryDelegate.polishToughPlanWithAi(contactLabel, relationshipContext, goalTitle, existingNotes, onResult)
}

fun MainViewModel.recordFamilyTableTalkRound(
  prompt: com.example.familyos.model.TableTalkPromptCard,
  participantsSummary: String,
  highlightNote: String
) = communicationMasteryDelegate.recordTableTalkRound(prompt, participantsSummary, highlightNote)

fun MainViewModel.updateFamilyCommunicationMotto(motto: String) =
  communicationMasteryDelegate.updateFamilyCommunicationMotto(motto)

fun MainViewModel.generateCommunicationPrintArtwork(sheetType: com.example.familyos.model.CommunicationPrintSheetType) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI Artwork Generation is disabled for your profile.")
    return
  }
  communicationMasteryDelegate.generatePrintableArtwork(sheetType)
}

// =========================================================================
// FAMILYOS COMPASS: GUIDED DISCOVERY, FOCUS MODE & POSITIVE HABITS
// =========================================================================

val MainViewModel.compassSnapshot: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.FamilyCompassSnapshot>
  get() = familyCompassDelegate.snapshot

val MainViewModel.compassActiveLens: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.CompassLens>
  get() = familyCompassDelegate.activeLens

val MainViewModel.compassSelectedMemberId: kotlinx.coroutines.flow.StateFlow<String>
  get() = familyCompassDelegate.selectedMemberId

val MainViewModel.compassSelectedRoleTrack: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.CompassRoleTrack>
  get() = familyCompassDelegate.selectedRoleTrack

val MainViewModel.compassTelemetry: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.LiveHouseholdAdoptionTelemetry>
  get() = familyCompassDelegate.telemetry

val MainViewModel.compassOverviewSummary: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.CompassOverviewSummary>
  get() = familyCompassDelegate.overviewSummary

val MainViewModel.compassSmartNextAction: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.SmartNextBestAction>
  get() = familyCompassDelegate.smartNextBestAction

val MainViewModel.compassWeeklySpotlight: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.WeeklyFeatureSpotlight>
  get() = familyCompassDelegate.weeklySpotlight

val MainViewModel.compassCompletedRoadmapDays: kotlinx.coroutines.flow.StateFlow<Set<Int>>
  get() = familyCompassDelegate.completedRoadmapDays

val MainViewModel.compassUnlockedBadgeIds: kotlinx.coroutines.flow.StateFlow<Set<String>>
  get() = familyCompassDelegate.unlockedBadgeIds

val MainViewModel.compassDismissedTipKeys: kotlinx.coroutines.flow.StateFlow<Set<String>>
  get() = familyCompassDelegate.dismissedTipKeys

val MainViewModel.compassFocusVisibleSpaces: kotlinx.coroutines.flow.StateFlow<Set<GovernanceSpace>>
  get() = familyCompassDelegate.focusVisibleSpaces

val MainViewModel.compassAiState: kotlinx.coroutines.flow.StateFlow<com.example.familyos.ui.delegates.CompassAiUiState>
  get() = familyCompassDelegate.aiState

val MainViewModel.compassCelebrationBanner: kotlinx.coroutines.flow.StateFlow<com.example.familyos.model.CompassCelebrationBanner?>
  get() = familyCompassDelegate.celebrationBanner

fun MainViewModel.openFamilyGuideHub(
  lens: com.example.familyos.model.CompassLens = com.example.familyos.model.CompassLens.TODAY_ROADMAP
) {
  familyCompassDelegate.selectLens(lens)
  familyCompassDelegate.refreshTelemetry()
  openSubScreen(SubScreen.FAMILY_GUIDE)
}

fun MainViewModel.syncFamilyCompassRosterAndCloud() {
  familyCompassDelegate.syncHouseholdRoster(familyMembers.value)
  val hid = _householdDocId.value
  if (hid.isNotBlank()) {
    familyCompassDelegate.attachCloudSync(hid)
  }
}

fun MainViewModel.refreshFamilyCompassTelemetry() {
  familyCompassDelegate.refreshTelemetry()
}

fun MainViewModel.selectCompassLens(lens: com.example.familyos.model.CompassLens) =
  familyCompassDelegate.selectLens(lens)

fun MainViewModel.selectCompassMember(memberId: String) =
  familyCompassDelegate.selectMember(memberId)

fun MainViewModel.selectCompassRoleTrack(track: com.example.familyos.model.CompassRoleTrack) =
  familyCompassDelegate.selectRoleTrack(track)

fun MainViewModel.completeCompassRoadmapDay(step: com.example.familyos.model.CompassRoadmapStep) =
  familyCompassDelegate.completeRoadmapDay(step)

fun MainViewModel.completeCompassRoleStep(step: com.example.familyos.model.RoleStarterStep) =
  familyCompassDelegate.completeRoleStep(step)

fun MainViewModel.completeCompassDailyHabitQuest() =
  familyCompassDelegate.completeDailyHabitQuest()

fun MainViewModel.dismissCompassCelebration() =
  familyCompassDelegate.dismissCelebration()

fun MainViewModel.applyCompassFocusPreset(preset: com.example.familyos.model.FocusModePreset) =
  familyCompassDelegate.applyFocusPreset(preset)

fun MainViewModel.toggleCompassFocusSpace(space: GovernanceSpace, visible: Boolean) =
  familyCompassDelegate.toggleFocusSpace(space, visible)

fun MainViewModel.updateCompassNudgeConfig(
  transform: (com.example.familyos.model.GentleNudgeConfig) -> com.example.familyos.model.GentleNudgeConfig
) = familyCompassDelegate.updateNudgeConfig(transform)

fun MainViewModel.dismissCompassSpaceTip(tipKey: String) =
  familyCompassDelegate.dismissSpaceTip(tipKey)

fun MainViewModel.resetCompassSpaceTips() =
  familyCompassDelegate.resetAllSpaceTips()

fun MainViewModel.askCompassAiCompanion(painPoint: String) {
  if (!actorGovernance.value.canUseAiAssistant()) {
    showBanner("⚠️ AI FamilyOS Companion is disabled for your profile.")
    return
  }
  familyCompassDelegate.askAiCompanion(painPoint)
}

fun MainViewModel.navigateToGuideDestination(destination: com.example.familyos.model.GuideTargetDestination) {
  familyCompassDelegate.ensureSpaceVisibleForLaunch(destination.governanceSpace)
  when (destination) {
    com.example.familyos.model.GuideTargetDestination.KITCHEN_MEALS -> {
      closeSubScreen()
      enterSpace(com.example.familyos.model.SpaceWorkspace.KITCHEN, 1)
    }
    com.example.familyos.model.GuideTargetDestination.KITCHEN_COOKBOOK -> {
      closeSubScreen()
      enterSpace(com.example.familyos.model.SpaceWorkspace.KITCHEN, 2)
    }
    com.example.familyos.model.GuideTargetDestination.KITCHEN_PANTRY,
    com.example.familyos.model.GuideTargetDestination.KITCHEN_SHOPPING -> {
      closeSubScreen()
      enterSpace(com.example.familyos.model.SpaceWorkspace.KITCHEN, 3)
    }
    com.example.familyos.model.GuideTargetDestination.CHORES -> {
      closeSubScreen()
      enterSpace(com.example.familyos.model.SpaceWorkspace.CHORES, 0)
    }
    com.example.familyos.model.GuideTargetDestination.ROUTINES -> openSubScreen(SubScreen.ROUTINES)
    com.example.familyos.model.GuideTargetDestination.CHECKLISTS -> openSubScreen(SubScreen.CHECKLISTS)
    com.example.familyos.model.GuideTargetDestination.FINANCE_HUB -> {
      openFinanceHub(com.example.familyos.ui.delegates.FinanceHubTab.OVERVIEW)
    }
    com.example.familyos.model.GuideTargetDestination.WEALTH_ACADEMY -> {
      openFinanceHub(com.example.familyos.ui.delegates.FinanceHubTab.WEALTH_ECO)
    }
    com.example.familyos.model.GuideTargetDestination.EMERGENCY_READINESS -> openSubScreen(SubScreen.EMERGENCY_READINESS)
    com.example.familyos.model.GuideTargetDestination.RELATIONSHIPS -> openSubScreen(SubScreen.RELATIONSHIPS)
    com.example.familyos.model.GuideTargetDestination.COMMUNICATION_MASTERY -> {
      openRelationshipsMastery(com.example.familyos.model.CommunicationWorkspaceSection.STUDIO)
    }
    com.example.familyos.model.GuideTargetDestination.LIBRARY_GROWTH -> {
      closeSubScreen()
      enterSpace(com.example.familyos.model.SpaceWorkspace.LIBRARY_GROWTH, 0)
    }
    com.example.familyos.model.GuideTargetDestination.GOALS_PROJECTS -> openSubScreen(SubScreen.GOALS_PROJECTS)
    com.example.familyos.model.GuideTargetDestination.WARDROBE -> {
      closeSubScreen()
      enterSpace(com.example.familyos.model.SpaceWorkspace.WARDROBE, 0)
    }
    com.example.familyos.model.GuideTargetDestination.BODY_CARE -> {
      closeSubScreen()
      enterSpace(com.example.familyos.model.SpaceWorkspace.BODY_CARE, 0)
    }
    com.example.familyos.model.GuideTargetDestination.HOME_MAINTENANCE -> openSubScreen(SubScreen.HOME_MAINTENANCE)
    com.example.familyos.model.GuideTargetDestination.CALENDAR_NOTES -> openSubScreen(SubScreen.REMINDERS_CALENDAR)
    com.example.familyos.model.GuideTargetDestination.PRINT_CENTER -> openSubScreen(SubScreen.PRINT_CENTER)
  }
}



