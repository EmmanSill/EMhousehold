package com.example.familyos.data.repository

import androidx.room.withTransaction
import com.example.familyos.data.local.HouseholdBackupSnapshot
import com.example.familyos.data.local.InitialDataSeeder
import com.example.familyos.data.local.toEntity
import com.example.familyos.domain.ChoreEngine
import com.example.familyos.domain.WardrobeBodyCareEngine
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.MealBoardCardStyle
import com.example.familyos.model.Recipe
import com.example.familyos.model.ResettableSpace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Seeding, space wipes, full reset, and full backup restore routines for [MealPlanningRepository].
 */
internal suspend fun MealPlanningRepository.performInitializeSeedDataIfNeeded() = withContext(Dispatchers.IO) {
  initMutex.withLock {
    val existingMembers = familyMemberDao.getAllMembers().firstOrNull() ?: emptyList()
    val recipeCount = recipeDao.getRecipeCount()
    if (existingMembers.isEmpty() && recipeCount == 0) {
      performRestoreStarterSeedData()
    } else {
      if (existingMembers.isEmpty()) {
        familyMemberDao.insertMembers(InitialDataSeeder.getSeedMembers())
      }
      if (recipeCount == 0) {
        recipeDao.insertRecipes(InitialDataSeeder.getSeedRecipes())
      } else if (recipeDao.getRecipeById("rec_0") == null) {
        InitialDataSeeder.getSeedRecipes().firstOrNull { it.id == "rec_0" }?.let {
          recipeDao.insertRecipe(it)
        }
      }
      seedHouseholdSuiteTablesIfEmpty()
    }
  }
}

private suspend fun MealPlanningRepository.seedHouseholdSuiteTablesIfEmpty() {
  if (householdSuiteDao.getMaintenanceTaskCount() == 0) {
    householdSuiteDao.upsertMaintenanceTasks(InitialDataSeeder.getSeedMaintenanceTasks())
  }
  if (householdSuiteDao.getMaintenanceServiceLogCount() == 0) {
    householdSuiteDao.upsertMaintenanceServiceLogs(InitialDataSeeder.getSeedMaintenanceServiceLogs())
  }
  if (householdSuiteDao.getHouseholdNoteCount() == 0) {
    householdSuiteDao.upsertHouseholdNotes(InitialDataSeeder.getSeedHouseholdNotes())
  }
  if (householdSuiteDao.getCalendarEventCount() == 0) {
    householdSuiteDao.upsertCalendarEvents(InitialDataSeeder.getSeedCalendarEvents())
  }
  seedRelationshipTablesIfEmpty()
  seedLibraryGrowthTablesIfEmpty()
}

private suspend fun MealPlanningRepository.seedRelationshipTablesIfEmpty() {
  if (relationshipDao.getTotalPeopleCount() == 0) {
    relationshipDao.upsertPeople(InitialDataSeeder.getSeedRelationshipPeople())
  }
  if (relationshipDao.getTotalLinksCount() == 0) {
    relationshipDao.upsertLinks(InitialDataSeeder.getSeedRelationshipLinks())
  }
  if (relationshipDao.getTotalInteractionsCount() == 0) {
    relationshipDao.upsertInteractions(InitialDataSeeder.getSeedRelationshipInteractions())
  }
  if (relationshipDao.getTotalMilestonesCount() == 0) {
    relationshipDao.upsertMilestones(InitialDataSeeder.getSeedRelationshipMilestones())
  }
  if (relationshipDao.getTotalExternalContactsCount() == 0) {
    relationshipDao.upsertExternalContacts(InitialDataSeeder.getSeedExternalContacts())
  }
}

private suspend fun MealPlanningRepository.seedLibraryGrowthTablesIfEmpty() {
  if (libraryGrowthDao.getAllLibraryBooksOnce().isEmpty()) {
    libraryGrowthDao.insertLibraryBooks(InitialDataSeeder.getSeedLibraryBooks())
  }
  if (libraryGrowthDao.getAllStudyAreasOnce().isEmpty()) {
    libraryGrowthDao.insertStudyAreas(InitialDataSeeder.getSeedStudyAreas())
  }
  if (libraryGrowthDao.getAllGrowthGoalsOnce().isEmpty()) {
    libraryGrowthDao.insertGrowthGoals(InitialDataSeeder.getSeedGrowthGoals())
  }
  if (libraryGrowthDao.getAllStudySessionsOnce().isEmpty()) {
    libraryGrowthDao.insertStudySessions(InitialDataSeeder.getSeedStudySessions())
  }
  if (libraryGrowthDao.getAllStudyNotesOnce().isEmpty()) {
    libraryGrowthDao.insertStudyNotes(InitialDataSeeder.getSeedStudyNotes())
  }
}

internal suspend fun MealPlanningRepository.performRestoreStarterSeedData() = withContext(Dispatchers.IO) {
  database.withTransaction {
    familyMemberDao.insertMembers(InitialDataSeeder.getSeedMembers())
    recipeDao.insertRecipes(InitialDataSeeder.getSeedRecipes())
    inventoryDao.insertItems(InitialDataSeeder.getSeedInventory())
    plannedMealDao.insertMeals(InitialDataSeeder.getSeedPlannedMeals())
    groceryDao.insertItems(InitialDataSeeder.getSeedGroceryItems())
    wasteDao.insertRecords(InitialDataSeeder.getSeedWasteRecords())
    householdSuiteDao.upsertMaintenanceTasks(InitialDataSeeder.getSeedMaintenanceTasks())
    householdSuiteDao.upsertMaintenanceServiceLogs(InitialDataSeeder.getSeedMaintenanceServiceLogs())
    householdSuiteDao.upsertHouseholdNotes(InitialDataSeeder.getSeedHouseholdNotes())
    householdSuiteDao.upsertCalendarEvents(InitialDataSeeder.getSeedCalendarEvents())
    relationshipDao.upsertPeople(InitialDataSeeder.getSeedRelationshipPeople())
    relationshipDao.upsertLinks(InitialDataSeeder.getSeedRelationshipLinks())
    relationshipDao.upsertInteractions(InitialDataSeeder.getSeedRelationshipInteractions())
    relationshipDao.upsertMilestones(InitialDataSeeder.getSeedRelationshipMilestones())
    relationshipDao.upsertExternalContacts(InitialDataSeeder.getSeedExternalContacts())
    libraryGrowthDao.insertLibraryBooks(InitialDataSeeder.getSeedLibraryBooks())
    libraryGrowthDao.insertStudyAreas(InitialDataSeeder.getSeedStudyAreas())
    libraryGrowthDao.insertGrowthGoals(InitialDataSeeder.getSeedGrowthGoals())
    libraryGrowthDao.insertStudySessions(InitialDataSeeder.getSeedStudySessions())
    libraryGrowthDao.insertStudyNotes(InitialDataSeeder.getSeedStudyNotes())
  }
}

internal suspend fun MealPlanningRepository.performApplyDefaultCardStyleToAllRecipes(
  style: MealBoardCardStyle
): List<Recipe> = withContext(Dispatchers.IO) {
  val serialized = style.serialize()
  val currentRecipes = recipeDao.getAllRecipes().first()
  val updated = currentRecipes.map { it.copy(cardStyleJson = serialized) }
  database.withTransaction {
    for (rec in updated) {
      recipeDao.updateRecipe(rec)
    }
  }
  updated.map { it.toModel() }
}

internal suspend fun MealPlanningRepository.clearCoreHouseholdTablesInTransaction(
  includeLocalAccountsAndActivity: Boolean = false
) {
  recipeDao.deleteAllRecipes()
  plannedMealDao.deleteAllMeals()
  inventoryDao.deleteAllInventory()
  inventoryDao.clearAllMovements()
  groceryDao.deleteAllGroceries()
  wasteDao.deleteAllWasteRecords()
  familyMemberDao.deleteAllMembers()
  choreDao.deleteAllChores()
  choreDao.deleteAllRewards()
  choreDao.deleteAllLogs()
  choreDao.deleteAllSupplies()
  wardrobeBodyCareDao.deleteAllWardrobeItems()
  wardrobeBodyCareDao.deleteAllOutfitPlans()
  wardrobeBodyCareDao.deleteAllWardrobeCapsules()
  wardrobeBodyCareDao.deleteAllBodyCareRoutines()
  wardrobeBodyCareDao.deleteAllBodyCareProducts()
  wardrobeBodyCareDao.deleteAllBodyCareLogs()
  wishlistDao.deleteAllWishlistItems()
  householdSuiteDao.clearMaintenanceTasks()
  householdSuiteDao.clearMaintenanceServiceLogs()
  householdSuiteDao.clearHouseholdNotes()
  householdSuiteDao.clearCalendarEvents()
  if (includeLocalAccountsAndActivity) {
    householdSuiteDao.clearAllActivityEvents()
    householdSuiteDao.clearLocalAccounts()
  }
  relationshipDao.clearPeople()
  relationshipDao.clearLinks()
  relationshipDao.clearInteractions()
  relationshipDao.clearMilestones()
  relationshipDao.clearExternalContacts()
  libraryGrowthDao.deleteAllLibraryBooks()
  libraryGrowthDao.deleteAllStudyAreas()
  libraryGrowthDao.deleteAllGrowthGoals()
  libraryGrowthDao.deleteAllStudySessions()
  libraryGrowthDao.deleteAllStudyNotes()
  checklistDao.clearAllChecklists()
  checklistDao.clearAllRuns()
  goalProjectDao.clearAllGoals()
  goalProjectDao.clearAllProjects()
  goalProjectDao.clearAllTasks()
  routineDao.clearAllRoutines()
  routineDao.clearAllRuns()
  clearAllFinanceTablesInTransaction()
  if (includeLocalAccountsAndActivity) {
    adminAuditDao.clearAllAuditLogs()
    notificationRecordDao.clearAll()
  }
  syncQueueDao.clearAllSyncOperations()
}

internal suspend fun MealPlanningRepository.clearAllFinanceTablesInTransaction() {
  financeDao.clearProfiles()
  financeDao.clearMoneyLocations()
  financeDao.clearRecurringDeposits()
  financeDao.clearAccountTransactions()
  financeDao.clearRecurringExpenses()
  financeDao.clearCreditCards()
  financeDao.clearMilestones()
  financeDao.clearFinanceWishlist()
  financeDao.clearGoalInstallments()
  financeDao.clearReminders()
  financeDao.clearMonthlyCheckIns()
  financeDao.clearHomeBankAccounts()
  financeDao.clearHomeBankTransferRequests()
  financeDao.clearHomeBankTransactions()
  financeDao.clearHomeBankRules()
  financeDao.clearFinanceAccessMembers()
  financeDao.clearGovernanceRules()
}

internal suspend fun MealPlanningRepository.performWipeAllUserData() = withContext(Dispatchers.IO) {
  database.withTransaction {
    clearCoreHouseholdTablesInTransaction(includeLocalAccountsAndActivity = true)
  }
}

internal suspend fun MealPlanningRepository.performWipeSpacesData(
  spaces: Set<ResettableSpace>,
  wipeMemberProfiles: Boolean = false
) = withContext(Dispatchers.IO) {
  if (spaces.isEmpty() && !wipeMemberProfiles) return@withContext
  val syncTypesToClear = mutableListOf<String>()
  database.withTransaction {
    if (ResettableSpace.KITCHEN in spaces) {
      recipeDao.deleteAllRecipes()
      plannedMealDao.deleteAllMeals()
      inventoryDao.deleteAllInventory()
      inventoryDao.clearAllMovements()
      groceryDao.deleteAllGroceries()
      wasteDao.deleteAllWasteRecords()
      syncTypesToClear.addAll(
        listOf("RECIPE", "PLANNED_MEAL", "INVENTORY_ITEM", "INVENTORY_MOVEMENT", "GROCERY_ITEM", "FOOD_WASTE")
      )
    }
    if (ResettableSpace.CHORES in spaces) {
      choreDao.deleteAllChores()
      choreDao.deleteAllRewards()
      choreDao.deleteAllLogs()
      choreDao.deleteAllSupplies()
      syncTypesToClear.addAll(listOf("HOUSEHOLD_CHORE", "CHORE_REWARD", "CHORE_LOG", "CHORE_SUPPLY"))
    }
    if (ResettableSpace.WARDROBE in spaces) {
      wardrobeBodyCareDao.deleteAllWardrobeItems()
      wardrobeBodyCareDao.deleteAllOutfitPlans()
      wardrobeBodyCareDao.deleteAllWardrobeCapsules()
      syncTypesToClear.addAll(listOf("WARDROBE_ITEM", "WARDROBE_OUTFIT", "WARDROBE_CAPSULE"))
    }
    if (ResettableSpace.BODY_CARE in spaces) {
      wardrobeBodyCareDao.deleteAllBodyCareRoutines()
      wardrobeBodyCareDao.deleteAllBodyCareProducts()
      wardrobeBodyCareDao.deleteAllBodyCareLogs()
      syncTypesToClear.addAll(listOf("BODY_ROUTINE", "BODY_PRODUCT", "BODY_LOG"))
    }
    if (ResettableSpace.LIBRARY_GROWTH in spaces) {
      libraryGrowthDao.deleteAllLibraryBooks()
      libraryGrowthDao.deleteAllStudyAreas()
      libraryGrowthDao.deleteAllGrowthGoals()
      libraryGrowthDao.deleteAllStudySessions()
      libraryGrowthDao.deleteAllStudyNotes()
      goalProjectDao.clearAllGoals()
      goalProjectDao.clearAllProjects()
      goalProjectDao.clearAllTasks()
      syncTypesToClear.addAll(
        listOf(
          "LIBRARY_BOOK",
          "STUDY_AREA",
          "GROWTH_GOAL",
          "STUDY_SESSION",
          "STUDY_NOTE",
          "HOUSEHOLD_GOAL",
          "GOAL_PROJECT",
          "PROJECT_TASK"
        )
      )
    }
    if (ResettableSpace.WISHLISTS in spaces) {
      wishlistDao.deleteAllWishlistItems()
      syncTypesToClear.add("WISHLIST_ITEM")
    }
    if (ResettableSpace.RELATIONSHIPS in spaces) {
      relationshipDao.clearPeople()
      relationshipDao.clearLinks()
      relationshipDao.clearInteractions()
      relationshipDao.clearMilestones()
      relationshipDao.clearExternalContacts()
      syncTypesToClear.addAll(
        listOf(
          "RELATIONSHIP_PERSON",
          "RELATIONSHIP_LINK",
          "RELATIONSHIP_INTERACTION",
          "RELATIONSHIP_MILESTONE",
          "EXTERNAL_CONTACT"
        )
      )
    }
    if (ResettableSpace.HOME_MAINTENANCE in spaces) {
      householdSuiteDao.clearMaintenanceTasks()
      householdSuiteDao.clearMaintenanceServiceLogs()
      syncTypesToClear.addAll(listOf("MAINTENANCE_TASK", "MAINTENANCE_SERVICE_LOG"))
    }
    if (ResettableSpace.FAMILY_CALENDAR_NOTES in spaces) {
      householdSuiteDao.clearCalendarEvents()
      householdSuiteDao.clearHouseholdNotes()
      checklistDao.clearAllChecklists()
      checklistDao.clearAllRuns()
      routineDao.clearAllRoutines()
      routineDao.clearAllRuns()
      syncTypesToClear.addAll(
        listOf(
          "CALENDAR_EVENT",
          "HOUSEHOLD_NOTE",
          "CHECKLIST",
          "HOUSEHOLD_CHECKLIST",
          "CHECKLIST_RUN",
          "HOUSEHOLD_ROUTINE",
          "ROUTINE_RUN"
        )
      )
    }
    if (ResettableSpace.FINANCE in spaces) {
      clearAllFinanceTablesInTransaction()
      syncTypesToClear.addAll(FinanceRepository.ALL_FINANCE_ENTITY_TYPES)
    }
    if (wipeMemberProfiles) {
      familyMemberDao.deleteAllMembers()
      syncTypesToClear.add("FAMILY_MEMBER")
    }
    if (syncTypesToClear.isNotEmpty()) {
      syncQueueDao.deleteByEntityTypes(syncTypesToClear)
    }
  }
}

internal suspend fun MealPlanningRepository.performRestoreFromBackupSnapshot(
  snapshot: HouseholdBackupSnapshot
) = withContext(Dispatchers.IO) {
  database.withTransaction {
    clearCoreHouseholdTablesInTransaction(includeLocalAccountsAndActivity = false)

    if (snapshot.familyMembers.isNotEmpty()) {
      familyMemberDao.insertMembers(snapshot.familyMembers.map { it.toEntity() })
    }
    if (snapshot.recipes.isNotEmpty()) {
      recipeDao.insertRecipes(snapshot.recipes.map { it.toEntity() })
    }
    if (snapshot.inventory.isNotEmpty()) {
      inventoryDao.insertItems(snapshot.inventory.map { it.toEntity() })
    }
    if (snapshot.inventoryMovements.isNotEmpty()) {
      inventoryDao.insertMovements(snapshot.inventoryMovements.map { it.toEntity() })
    }
    if (snapshot.plannedMeals.isNotEmpty()) {
      plannedMealDao.insertMeals(snapshot.plannedMeals.map { it.toEntity() })
    }
    if (snapshot.groceryItems.isNotEmpty()) {
      groceryDao.insertItems(snapshot.groceryItems.map { it.toEntity() })
    }
    if (snapshot.wasteRecords.isNotEmpty()) {
      wasteDao.insertRecords(snapshot.wasteRecords.map { it.toEntity() })
    }
    if (snapshot.wardrobeItems.isNotEmpty()) {
      wardrobeBodyCareDao.insertWardrobeItems(snapshot.wardrobeItems.map { it.toEntity() })
    }
    if (snapshot.outfitPlans.isNotEmpty()) {
      wardrobeBodyCareDao.insertOutfitPlans(snapshot.outfitPlans.map { it.toEntity() })
    }
    if (snapshot.wardrobeCapsules.isNotEmpty()) {
      wardrobeBodyCareDao.insertWardrobeCapsules(snapshot.wardrobeCapsules.map { it.toEntity() })
    }
    if (snapshot.bodyCareRoutines.isNotEmpty()) {
      wardrobeBodyCareDao.insertBodyCareRoutines(snapshot.bodyCareRoutines.map { it.toEntity() })
    }
    if (snapshot.bodyCareProducts.isNotEmpty()) {
      wardrobeBodyCareDao.insertBodyCareProducts(snapshot.bodyCareProducts.map { it.toEntity() })
    }
    if (snapshot.bodyCareLogs.isNotEmpty()) {
      wardrobeBodyCareDao.insertBodyCareLogs(snapshot.bodyCareLogs.map { it.toEntity() })
    }
    if (snapshot.chores.isNotEmpty()) {
      choreDao.insertChores(snapshot.chores.map { it.toEntity() })
    }
    if (snapshot.choreRewards.isNotEmpty()) {
      choreDao.insertRewards(snapshot.choreRewards.map { it.toEntity() })
    }
    if (snapshot.choreActivityLogs.isNotEmpty()) {
      choreDao.insertLogs(snapshot.choreActivityLogs.map { it.toEntity() })
    }
    if (snapshot.choreSupplies.isNotEmpty()) {
      choreDao.insertSupplies(snapshot.choreSupplies.map { it.toEntity() })
    }
    if (snapshot.wishlistItems.isNotEmpty()) {
      wishlistDao.insertWishlistItems(snapshot.wishlistItems.map { it.toEntity() })
    }
    if (snapshot.maintenanceTasks.isNotEmpty()) {
      householdSuiteDao.upsertMaintenanceTasks(snapshot.maintenanceTasks.map { it.toEntity() })
    }
    if (snapshot.maintenanceServiceLogs.isNotEmpty()) {
      householdSuiteDao.upsertMaintenanceServiceLogs(snapshot.maintenanceServiceLogs.map { it.toEntity() })
    }
    if (snapshot.householdNotes.isNotEmpty()) {
      householdSuiteDao.upsertHouseholdNotes(snapshot.householdNotes.map { it.toEntity() })
    }
    if (snapshot.calendarEvents.isNotEmpty()) {
      householdSuiteDao.upsertCalendarEvents(snapshot.calendarEvents.map { it.toEntity() })
    }
    if (snapshot.relationshipPeople.isNotEmpty()) {
      relationshipDao.upsertPeople(snapshot.relationshipPeople.map { it.toEntity() })
    }
    if (snapshot.relationshipLinks.isNotEmpty()) {
      relationshipDao.upsertLinks(snapshot.relationshipLinks.map { it.toEntity() })
    }
    if (snapshot.relationshipInteractions.isNotEmpty()) {
      relationshipDao.upsertInteractions(snapshot.relationshipInteractions.map { it.toEntity() })
    }
    if (snapshot.relationshipMilestones.isNotEmpty()) {
      relationshipDao.upsertMilestones(snapshot.relationshipMilestones.map { it.toEntity() })
    }
    if (snapshot.externalContacts.isNotEmpty()) {
      relationshipDao.upsertExternalContacts(snapshot.externalContacts.map { it.toEntity() })
    }
    if (snapshot.libraryBooks.isNotEmpty()) {
      libraryGrowthDao.insertLibraryBooks(snapshot.libraryBooks.map { it.toEntity() })
    }
    if (snapshot.studyAreas.isNotEmpty()) {
      libraryGrowthDao.insertStudyAreas(snapshot.studyAreas.map { it.toEntity() })
    }
    if (snapshot.growthGoals.isNotEmpty()) {
      libraryGrowthDao.insertGrowthGoals(snapshot.growthGoals.map { it.toEntity() })
    }
    if (snapshot.studySessions.isNotEmpty()) {
      libraryGrowthDao.insertStudySessions(snapshot.studySessions.map { it.toEntity() })
    }
    if (snapshot.studyNotes.isNotEmpty()) {
      libraryGrowthDao.insertStudyNotes(snapshot.studyNotes.map { it.toEntity() })
    }
    if (snapshot.checklists.isNotEmpty()) {
      checklistDao.upsertChecklists(snapshot.checklists.map { it.toEntity() })
    }
    if (snapshot.checklistRuns.isNotEmpty()) {
      checklistDao.upsertRuns(snapshot.checklistRuns.map { it.toEntity() })
    }
    if (snapshot.householdGoals.isNotEmpty()) {
      goalProjectDao.upsertGoals(snapshot.householdGoals.map { it.toEntity() })
    }
    if (snapshot.goalProjects.isNotEmpty()) {
      goalProjectDao.upsertProjects(snapshot.goalProjects.map { it.toEntity() })
    }
    if (snapshot.projectTasks.isNotEmpty()) {
      goalProjectDao.upsertTasks(snapshot.projectTasks.map { it.toEntity() })
    }
    if (snapshot.routines.isNotEmpty()) {
      routineDao.upsertRoutines(snapshot.routines.map { it.toEntity() })
    }
    if (snapshot.routineRuns.isNotEmpty()) {
      routineDao.upsertRuns(snapshot.routineRuns.map { it.toEntity() })
    }
    if (snapshot.financeProfiles.isNotEmpty()) {
      snapshot.financeProfiles.forEach { financeDao.upsertProfile(it.toEntity()) }
    }
    if (snapshot.financeMoneyLocations.isNotEmpty()) {
      financeDao.upsertMoneyLocations(snapshot.financeMoneyLocations.map { it.toEntity() })
    }
    if (snapshot.financeRecurringDeposits.isNotEmpty()) {
      financeDao.upsertRecurringDeposits(snapshot.financeRecurringDeposits.map { it.toEntity() })
    }
    if (snapshot.financeAccountTransactions.isNotEmpty()) {
      financeDao.upsertAccountTransactions(snapshot.financeAccountTransactions.map { it.toEntity() })
    }
    if (snapshot.financeRecurringExpenses.isNotEmpty()) {
      financeDao.upsertRecurringExpenses(snapshot.financeRecurringExpenses.map { it.toEntity() })
    }
    if (snapshot.financeCreditCards.isNotEmpty()) {
      financeDao.upsertCreditCards(snapshot.financeCreditCards.map { it.toEntity() })
    }
    if (snapshot.financeMilestones.isNotEmpty()) {
      financeDao.upsertMilestones(snapshot.financeMilestones.map { it.toEntity() })
    }
    if (snapshot.financeWishlistItems.isNotEmpty()) {
      financeDao.upsertFinanceWishlistItems(snapshot.financeWishlistItems.map { it.toEntity() })
    }
    if (snapshot.financeGoalInstallments.isNotEmpty()) {
      financeDao.upsertGoalInstallments(snapshot.financeGoalInstallments.map { it.toEntity() })
    }
    if (snapshot.financeReminders.isNotEmpty()) {
      financeDao.upsertReminders(snapshot.financeReminders.map { it.toEntity() })
    }
    if (snapshot.financeMonthlyCheckIns.isNotEmpty()) {
      financeDao.upsertMonthlyCheckIns(snapshot.financeMonthlyCheckIns.map { it.toEntity() })
    }
    if (snapshot.homeBankAccounts.isNotEmpty()) {
      financeDao.upsertHomeBankAccounts(snapshot.homeBankAccounts.map { it.toEntity() })
    }
    if (snapshot.homeBankTransferRequests.isNotEmpty()) {
      financeDao.upsertHomeBankTransferRequests(snapshot.homeBankTransferRequests.map { it.toEntity() })
    }
    if (snapshot.homeBankTransactions.isNotEmpty()) {
      financeDao.upsertHomeBankTransactions(snapshot.homeBankTransactions.map { it.toEntity() })
    }
    if (snapshot.homeBankRules.isNotEmpty()) {
      financeDao.upsertHomeBankRules(snapshot.homeBankRules.map { it.toEntity() })
    }
    if (snapshot.financeAccessMembers.isNotEmpty()) {
      financeDao.upsertFinanceAccessMembers(snapshot.financeAccessMembers.map { it.toEntity() })
    }
    snapshot.financeGovernanceRules?.let {
      financeDao.upsertGovernanceRules(it.toEntity())
    }
  }
}

internal suspend fun MealPlanningRepository.performResetAllFamilyDataToCleanDefault(
  signedInPrimaryMember: FamilyMember? = null
) = withContext(Dispatchers.IO) {
  database.withTransaction {
    clearCoreHouseholdTablesInTransaction(includeLocalAccountsAndActivity = false)

    val seedMembers = if (signedInPrimaryMember != null) {
      listOf(signedInPrimaryMember.toEntity())
    } else {
      InitialDataSeeder.getSeedMembers()
    }
    familyMemberDao.insertMembers(seedMembers)
    recipeDao.insertRecipes(InitialDataSeeder.getSeedRecipes())
    inventoryDao.insertItems(InitialDataSeeder.getSeedInventory())
    plannedMealDao.insertMeals(InitialDataSeeder.getSeedPlannedMeals())
    groceryDao.insertItems(InitialDataSeeder.getSeedGroceryItems())
    wasteDao.insertRecords(InitialDataSeeder.getSeedWasteRecords())
    val domainMembers = seedMembers.map { it.toModel() }
    choreDao.insertChores(ChoreEngine.starterChores(domainMembers).map { it.toEntity() })
    choreDao.insertRewards(
      ChoreEngine.starterRewards(signedInPrimaryMember?.name ?: "Household Member").map { it.toEntity() }
    )
    choreDao.insertSupplies(ChoreEngine.starterSupplies().map { it.toEntity() })
    wardrobeBodyCareDao.insertWardrobeItems(
      WardrobeBodyCareEngine.starterWardrobeItems(domainMembers).map { it.toEntity() }
    )
    wardrobeBodyCareDao.insertOutfitPlans(
      WardrobeBodyCareEngine.starterOutfits(domainMembers).map { it.toEntity() }
    )
    wardrobeBodyCareDao.insertWardrobeCapsules(
      WardrobeBodyCareEngine.starterCapsules(domainMembers).map { it.toEntity() }
    )
    wardrobeBodyCareDao.insertBodyCareRoutines(
      WardrobeBodyCareEngine.starterBodyCareRoutines(domainMembers).map { it.toEntity() }
    )
    wardrobeBodyCareDao.insertBodyCareProducts(
      WardrobeBodyCareEngine.starterBodyCareProducts(domainMembers).map { it.toEntity() }
    )
    relationshipDao.upsertPeople(InitialDataSeeder.getSeedRelationshipPeople())
    relationshipDao.upsertLinks(InitialDataSeeder.getSeedRelationshipLinks())
    relationshipDao.upsertInteractions(InitialDataSeeder.getSeedRelationshipInteractions())
    relationshipDao.upsertMilestones(InitialDataSeeder.getSeedRelationshipMilestones())
    relationshipDao.upsertExternalContacts(InitialDataSeeder.getSeedExternalContacts())
    libraryGrowthDao.insertLibraryBooks(InitialDataSeeder.getSeedLibraryBooks())
    libraryGrowthDao.insertStudyAreas(InitialDataSeeder.getSeedStudyAreas())
    libraryGrowthDao.insertGrowthGoals(InitialDataSeeder.getSeedGrowthGoals())
    libraryGrowthDao.insertStudySessions(InitialDataSeeder.getSeedStudySessions())
    libraryGrowthDao.insertStudyNotes(InitialDataSeeder.getSeedStudyNotes())

    if (signedInPrimaryMember != null) {
      rewriteSampleAttributionsInTransaction(
        ownerId = signedInPrimaryMember.id,
        ownerName = signedInPrimaryMember.name
      )
    }
  }
}

internal suspend fun MealPlanningRepository.rewriteSampleAttributionsInTransaction(
  ownerId: String,
  ownerName: String
) {
  val sampleNames = setOf("Sarah", "Mark", "Chloe", "Leo")
  val sampleIds = setOf("mem_1", "mem_2", "mem_3", "mem_4")

  val meals = plannedMealDao.getAllPlannedMeals().first()
  for (meal in meals) {
    val needsAssignedFix = meal.assignedMemberId in sampleIds
    val needsCookFix = meal.cookedByMemberName in sampleNames
    if (needsAssignedFix || needsCookFix) {
      plannedMealDao.updateMeal(
        meal.copy(
          assignedMemberId = if (needsAssignedFix) ownerId else meal.assignedMemberId,
          cookedByMemberName = if (needsCookFix) ownerName else meal.cookedByMemberName
        )
      )
    }
  }

  val invItems = inventoryDao.getAllInventory().first()
  for (item in invItems) {
    if (item.updatedByMemberName in sampleNames) {
      inventoryDao.updateItem(item.copy(updatedByMemberName = ownerName))
    }
  }

  val groceries = groceryDao.getAllGroceryItems().first()
  for (g in groceries) {
    val fixAssigned = g.assignedMemberId in sampleIds || g.assignedMemberName in sampleNames
    val fixAdded = g.addedByMemberName in sampleNames
    val fixPurchased = g.purchasedByMemberName in sampleNames
    if (fixAssigned || fixAdded || fixPurchased) {
      groceryDao.updateItem(
        g.copy(
          assignedMemberId = if (fixAssigned) ownerId else g.assignedMemberId,
          assignedMemberName = if (fixAssigned) ownerName else g.assignedMemberName,
          addedByMemberName = if (fixAdded) ownerName else g.addedByMemberName,
          purchasedByMemberName = if (fixPurchased) ownerName else g.purchasedByMemberName
        )
      )
    }
  }
}
