package com.example.familyos.model

import android.print.PrintAttributes
import com.example.familyos.domain.GiftBudgetPlan
import com.example.familyos.domain.OverdueCheckInAlert
import com.example.familyos.domain.UpcomingRelationshipDate

enum class PrintInkMode(
  val displayName: String,
  val shortLabel: String,
  val description: String
) {
  COLOR(
    displayName = "Full Color",
    shortLabel = "Color",
    description = "Rich domain-tinted headers and accent highlights"
  ),
  INK_SAVER(
    displayName = "Ink-Saver B&W",
    shortLabel = "Ink-Saver",
    description = "Crisp white backgrounds and outlined headers (~80% less ink)"
  )
}

enum class PrintPaperSize(
  val displayName: String,
  val shortLabel: String,
  val pdfWidthPts: Int,
  val pdfHeightPts: Int,
  val renderWidthPx: Int,
  val renderHeightPx: Int
) {
  A4(
    displayName = "Portrait A4 (210 × 297 mm)",
    shortLabel = "A4",
    pdfWidthPts = 595,
    pdfHeightPts = 842,
    renderWidthPx = 1240,
    renderHeightPx = 1754
  ),
  US_LETTER(
    displayName = "US Letter (8.5 × 11 in)",
    shortLabel = "US Letter",
    pdfWidthPts = 612,
    pdfHeightPts = 792,
    renderWidthPx = 1275,
    renderHeightPx = 1650
  );

  fun toAndroidMediaSize(): PrintAttributes.MediaSize = when (this) {
    A4 -> PrintAttributes.MediaSize.ISO_A4.asPortrait()
    US_LETTER -> PrintAttributes.MediaSize.NA_LETTER.asPortrait()
  }
}

enum class PrintSheetCategory(val displayName: String) {
  RELATIONSHIPS_CARE("Relationships & Care"),
  CALENDAR_HOME_OPS("Calendar & Home Ops"),
  KITCHEN_MEALS("Kitchen & Meals"),
  CHORES_WELLNESS("Chores & Wellness"),
  WARDROBE_BUDGETS("Wardrobe & Budgets"),
  FINANCE_HOME_BANK("Finance & Home Bank")
}

enum class PrintableSheetType(
  val title: String,
  val shortTitle: String,
  val subtitle: String,
  val category: PrintSheetCategory,
  val isNewUpgradeSheet: Boolean = false
) {
  RELATIONSHIPS_DATES_CALENDAR(
    title = "Birthdays, Anniversaries & Care Dates",
    shortTitle = "Care Dates",
    subtitle = "Upcoming milestones, preferred channels & per-gift budgets",
    category = PrintSheetCategory.RELATIONSHIPS_CARE,
    isNewUpgradeSheet = true
  ),
  GIFT_BUDGET_ALLOCATION(
    title = "Yearly Gift Budget & Shares",
    shortTitle = "Gift Budget",
    subtitle = "Annual gift budget, % share per person, yearly count & gift ideas",
    category = PrintSheetCategory.RELATIONSHIPS_CARE,
    isNewUpgradeSheet = true
  ),
  EMERGENCY_EXTERNAL_CONTACTS(
    title = "Emergency & External Contacts",
    shortTitle = "Contacts",
    subtitle = "Fridge-ready emergency numbers, doctors, babysitters & network",
    category = PrintSheetCategory.RELATIONSHIPS_CARE,
    isNewUpgradeSheet = true
  ),
  FAMILY_CALENDAR_NOTES(
    title = "Family Calendar & Pinned Notes",
    shortTitle = "Family Calendar",
    subtitle = "Scheduled family events, milestones & fridge pinboard notes",
    category = PrintSheetCategory.CALENDAR_HOME_OPS,
    isNewUpgradeSheet = true
  ),
  HOME_MAINTENANCE_CHECKLIST(
    title = "Home Maintenance & Service Log",
    shortTitle = "Maintenance",
    subtitle = "Due tasks with checkboxes, worker visits & callback dates",
    category = PrintSheetCategory.CALENDAR_HOME_OPS,
    isNewUpgradeSheet = true
  ),
  WARDROBE_OUTFITS_CAPSULE(
    title = "Weekly Outfits & Capsule List",
    shortTitle = "Outfits & Capsule",
    subtitle = "7-day planned outfits, capsule packing & laundry status",
    category = PrintSheetCategory.WARDROBE_BUDGETS,
    isNewUpgradeSheet = true
  ),
  HOUSEHOLD_BUDGET_SUMMARY(
    title = "Household Budget & Spending Summary",
    shortTitle = "Budget Summary",
    subtitle = "Food budget, grocery spend, gift allocations & waste savings",
    category = PrintSheetCategory.WARDROBE_BUDGETS,
    isNewUpgradeSheet = true
  ),
  WEEKLY_MEAL_SCHEDULE(
    title = "Weekly Meal Schedule",
    shortTitle = "Weekly Meals",
    subtitle = "7-day breakfast, lunch, dinner & snack board",
    category = PrintSheetCategory.KITCHEN_MEALS
  ),
  MONTHLY_MEAL_SCHEDULE(
    title = "Monthly Meal Schedule",
    shortTitle = "Monthly Meals",
    subtitle = "28-day household meal calendar overview",
    category = PrintSheetCategory.KITCHEN_MEALS
  ),
  SHOPPING_LIST(
    title = "Shopping List Checklist",
    shortTitle = "Shopping List",
    subtitle = "Needed groceries with checkboxes and write-in lines",
    category = PrintSheetCategory.KITCHEN_MEALS
  ),
  KITCHEN_INVENTORY(
    title = "Kitchen Pantry Inventory",
    shortTitle = "Pantry Stock",
    subtitle = "Current stock, storage locations & expiry dates",
    category = PrintSheetCategory.KITCHEN_MEALS
  ),
  WEEKLY_CHORE_CHART(
    title = "Weekly Family Chore Chart",
    shortTitle = "Chore Chart",
    subtitle = "Assigned household chores, streaks & checkoff grid",
    category = PrintSheetCategory.CHORES_WELLNESS
  ),
  BODY_CARE_RITUALS(
    title = "Body Care Weekly Ritual Chart",
    shortTitle = "Body Care",
    subtitle = "AM/PM routines, steps & product refill watchlist",
    category = PrintSheetCategory.CHORES_WELLNESS
  ),
  RECIPE_BOOK_CARDS(
    title = "Family Recipe Cards Sheet",
    shortTitle = "Recipe Cards",
    subtitle = "Cut-out 47.6 mm kitchen recipe cards with QR links",
    category = PrintSheetCategory.KITCHEN_MEALS
  ),
  HOME_LIBRARY_CATALOG(
    title = "Home Library Catalog & Lending Log",
    shortTitle = "Library Catalog",
    subtitle = "Family books, shelf locations, reading progress & borrowed due dates",
    category = PrintSheetCategory.CALENDAR_HOME_OPS,
    isNewUpgradeSheet = true
  ),
  STUDY_GROWTH_PLANNER(
    title = "Study Areas & Personal Growth Planner",
    shortTitle = "Study & Growth",
    subtitle = "Study zones, quiet hours, growth goals, habits & weekly focus log",
    category = PrintSheetCategory.CHORES_WELLNESS,
    isNewUpgradeSheet = true
  ),
  HOUSEHOLD_CHECKLISTS(
    title = "Household Checklists & Packing Sheets",
    shortTitle = "Checklists",
    subtitle = "Active family checklists, grouped sections, sub-items, assignees & checkboxes",
    category = PrintSheetCategory.CALENDAR_HOME_OPS,
    isNewUpgradeSheet = true
  ),
  GOALS_PROJECTS_ROADMAP(
    title = "Household Goals, Projects & Tasks Roadmap",
    shortTitle = "Goals & Projects",
    subtitle = "Active goals, milestones, project budgets, task checkboxes & linked checklists",
    category = PrintSheetCategory.CALENDAR_HOME_OPS,
    isNewUpgradeSheet = true
  ),
  HOUSEHOLD_ROUTINES(
    title = "Daily & Weekly Household Routines",
    shortTitle = "Routines",
    subtitle = "Morning, afternoon & evening flow blocks, cross-system steps, durations & streaks",
    category = PrintSheetCategory.CALENDAR_HOME_OPS,
    isNewUpgradeSheet = true
  ),
  FINANCE_CASHFLOW_CONTINUITY(
    title = "Household Financial Continuity Ledger",
    shortTitle = "Finance Ledger",
    subtitle = "Money locations, income deposits, emergency runway & long-term milestones",
    category = PrintSheetCategory.FINANCE_HOME_BANK,
    isNewUpgradeSheet = true
  ),
  BILLS_CARDS_SCHEDULE(
    title = "Bills, Subscriptions & Credit Cards",
    shortTitle = "Bills & Cards",
    subtitle = "Recurring bills calendar, autopay status, card APRs & payoff targets",
    category = PrintSheetCategory.FINANCE_HOME_BANK,
    isNewUpgradeSheet = true
  ),
  HOME_BANK_JARS_LEDGER(
    title = "Family Home Bank Jars & Ledger",
    shortTitle = "Home Bank",
    subtitle = "Treasury backing reconciliation, member Spend/Save/Give jars & allowance rules",
    category = PrintSheetCategory.FINANCE_HOME_BANK,
    isNewUpgradeSheet = true
  )
}

enum class PrintPacketPreset(
  val title: String,
  val subtitle: String,
  val badgeLabel: String,
  val sheets: List<PrintableSheetType>
) {
  WEEKLY_FRIDGE_PACK(
    title = "Weekly Fridge Pack",
    subtitle = "Meals, shopping, chores, care dates & 7-day calendar",
    badgeLabel = "Most Popular",
    sheets = listOf(
      PrintableSheetType.WEEKLY_MEAL_SCHEDULE,
      PrintableSheetType.SHOPPING_LIST,
      PrintableSheetType.WEEKLY_CHORE_CHART,
      PrintableSheetType.RELATIONSHIPS_DATES_CALENDAR,
      PrintableSheetType.FAMILY_CALENDAR_NOTES
    )
  ),
  RELATIONSHIPS_GIFT_BINDER(
    title = "Relationships & Gift Binder",
    subtitle = "Care dates, yearly gift budget shares & emergency contacts",
    badgeLabel = "Care & Gifts",
    sheets = listOf(
      PrintableSheetType.RELATIONSHIPS_DATES_CALENDAR,
      PrintableSheetType.GIFT_BUDGET_ALLOCATION,
      PrintableSheetType.EMERGENCY_EXTERNAL_CONTACTS
    )
  ),
  MONTHLY_HOME_OPS(
    title = "Monthly Home Ops Pack",
    subtitle = "Family calendar, home maintenance, budget & monthly meals",
    badgeLabel = "Home Ops",
    sheets = listOf(
      PrintableSheetType.FAMILY_CALENDAR_NOTES,
      PrintableSheetType.HOME_MAINTENANCE_CHECKLIST,
      PrintableSheetType.HOUSEHOLD_BUDGET_SUMMARY,
      PrintableSheetType.MONTHLY_MEAL_SCHEDULE
    )
  ),
  STYLE_WELLNESS_PACK(
    title = "Style, Study & Wellness Pack",
    subtitle = "Weekly outfits, body care rituals, home library & study planner",
    badgeLabel = "Growth & Care",
    sheets = listOf(
      PrintableSheetType.WARDROBE_OUTFITS_CAPSULE,
      PrintableSheetType.BODY_CARE_RITUALS,
      PrintableSheetType.HOME_LIBRARY_CATALOG,
      PrintableSheetType.STUDY_GROWTH_PLANNER
    )
  ),
  FINANCIAL_CONTINUITY_KIT(
    title = "Financial Continuity & Home Bank Kit",
    subtitle = "Accounts & reserves binder, bills/cards calendar, Home Bank jars & budgets",
    badgeLabel = "Continuity Kit",
    sheets = listOf(
      PrintableSheetType.FINANCE_CASHFLOW_CONTINUITY,
      PrintableSheetType.BILLS_CARDS_SCHEDULE,
      PrintableSheetType.HOME_BANK_JARS_LEDGER,
      PrintableSheetType.HOUSEHOLD_BUDGET_SUMMARY
    )
  )
}

data class PrintRenderOptions(
  val inkMode: PrintInkMode = PrintInkMode.COLOR,
  val paperSize: PrintPaperSize = PrintPaperSize.A4,
  val dateWindowDays: Int = 30,
  val includeBrandingHeader: Boolean = true,
  val includePrivateNotes: Boolean = false
)

data class HouseholdPrintDataSnapshot(
  val householdName: String = "FamilyOS Home",
  val anchorDate: String = "",
  val currencySymbol: String = "$",
  val appBranding: AppBrandingConfig = AppBrandingConfig(),
  val familyMembers: List<FamilyMember> = emptyList(),
  val recipes: List<Recipe> = emptyList(),
  val plannedMeals: List<PlannedMeal> = emptyList(),
  val groceryItems: List<GroceryItem> = emptyList(),
  val inventoryItems: List<InventoryItem> = emptyList(),
  val foodBudget: FoodBudget = FoodBudget(),
  val wasteRecords: List<FoodWasteRecord> = emptyList(),
  val chores: List<HouseholdChore> = emptyList(),
  val memberChoreStats: List<MemberChoreStats> = emptyList(),
  val choreSupplies: List<ChoreSupplyItem> = emptyList(),
  val wardrobeItems: List<WardrobeItem> = emptyList(),
  val outfitPlans: List<OutfitPlan> = emptyList(),
  val wardrobeCapsules: List<WardrobeCapsule> = emptyList(),
  val bodyCareRoutines: List<BodyCareRoutine> = emptyList(),
  val bodyCareProducts: List<BodyCareProduct> = emptyList(),
  val bodyCareLogs: List<BodyCareLog> = emptyList(),
  val maintenanceTasks: List<MaintenanceTask> = emptyList(),
  val maintenanceServiceLogs: List<MaintenanceServiceLog> = emptyList(),
  val householdNotes: List<HouseholdNote> = emptyList(),
  val calendarEvents: List<FamilyCalendarEvent> = emptyList(),
  val relationshipPeople: List<RelationshipPerson> = emptyList(),
  val externalContacts: List<ExternalContact> = emptyList(),
  val upcomingRelationshipDates: List<UpcomingRelationshipDate> = emptyList(),
  val overdueCheckIns: List<OverdueCheckInAlert> = emptyList(),
  val giftBudgetPlan: GiftBudgetPlan = GiftBudgetPlan(
    annualBudgetCents = 120_000,
    totalAllocatedPercent = 0.0,
    unallocatedPercent = 100.0,
    totalGiftsThisYear = 0,
    totalAllocatedCents = 0,
    unallocatedCents = 120_000,
    isBalancedExact = false,
    isOverAllocated = false,
    allocations = emptyList()
  ),
  val libraryBooks: List<LibraryBook> = emptyList(),
  val studyAreas: List<StudyArea> = emptyList(),
  val growthGoals: List<PersonalGrowthGoal> = emptyList(),
  val studySessions: List<StudySessionLog> = emptyList(),
  val studyNotes: List<StudyReflectionNote> = emptyList(),
  val checklists: List<HouseholdChecklist> = emptyList(),
  val focusedChecklistId: String? = null,
  val routines: List<HouseholdRoutine> = emptyList(),
  val routineRuns: List<RoutineRunLog> = emptyList(),
  val focusedRoutineId: String? = null,
  val householdGoals: List<HouseholdGoal> = emptyList(),
  val goalProjects: List<GoalProject> = emptyList(),
  val projectTasks: List<ProjectTask> = emptyList(),
  val financialProfile: FinancialProfile? = null,
  val moneyLocations: List<MoneyLocation> = emptyList(),
  val recurringDeposits: List<RecurringDeposit> = emptyList(),
  val recurringExpenses: List<RecurringExpense> = emptyList(),
  val creditCards: List<CreditCardAccount> = emptyList(),
  val coupleMilestones: List<CoupleMilestone> = emptyList(),
  val financeWishlistItems: List<FinanceWishlistItem> = emptyList(),
  val homeBankAccounts: List<HomeBankAccount> = emptyList(),
  val homeBankRules: List<HomeBankRule> = emptyList(),
  val homeBankTransferRequests: List<HomeBankTransferRequest> = emptyList()
)
