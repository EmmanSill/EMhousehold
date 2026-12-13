package com.example.familyos.data.remote

import com.example.familyos.model.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SupabaseKitchenDomainPayload(
  val recipes: List<Recipe> = emptyList(),
  val plannedMeals: List<PlannedMeal> = emptyList(),
  val inventory: List<InventoryItem> = emptyList(),
  val movements: List<InventoryMovement> = emptyList(),
  val groceries: List<GroceryItem> = emptyList(),
  val wasteRecords: List<FoodWasteRecord> = emptyList()
)

data class SupabaseChoresSuiteDomainPayload(
  val chores: List<HouseholdChore> = emptyList(),
  val choreRewards: List<ChoreReward> = emptyList(),
  val choreLogs: List<ChoreActivityLog> = emptyList(),
  val choreSupplies: List<ChoreSupplyItem> = emptyList(),
  val maintenanceTasks: List<MaintenanceTask> = emptyList(),
  val maintenanceLogs: List<MaintenanceServiceLog> = emptyList(),
  val householdNotes: List<HouseholdNote> = emptyList(),
  val calendarEvents: List<FamilyCalendarEvent> = emptyList()
)

data class SupabaseFinanceDomainPayload(
  val profiles: List<FinancialProfile> = emptyList(),
  val moneyLocations: List<MoneyLocation> = emptyList(),
  val recurringDeposits: List<RecurringDeposit> = emptyList(),
  val accountTransactions: List<AccountTransaction> = emptyList(),
  val recurringExpenses: List<RecurringExpense> = emptyList(),
  val creditCards: List<CreditCardAccount> = emptyList(),
  val milestones: List<CoupleMilestone> = emptyList(),
  val financeWishlist: List<FinanceWishlistItem> = emptyList(),
  val goalInstallments: List<GoalInstallment> = emptyList(),
  val reminders: List<ScheduledFinanceReminder> = emptyList(),
  val monthlyCheckIns: List<MonthlyCheckIn> = emptyList(),
  val homeBankAccounts: List<HomeBankAccount> = emptyList(),
  val homeBankRequests: List<HomeBankTransferRequest> = emptyList(),
  val homeBankTransactions: List<HomeBankTransaction> = emptyList(),
  val homeBankRules: List<HomeBankRule> = emptyList(),
  val financeAccessMembers: List<FinanceAccessMember> = emptyList(),
  val governanceRules: FinanceGovernanceRules = FinanceGovernanceRules()
)

data class SupabaseProductivityDomainPayload(
  val checklists: List<HouseholdChecklist> = emptyList(),
  val checklistRuns: List<ChecklistRunLog> = emptyList(),
  val routines: List<HouseholdRoutine> = emptyList(),
  val routineRuns: List<RoutineRunLog> = emptyList(),
  val goals: List<HouseholdGoal> = emptyList(),
  val goalProjects: List<GoalProject> = emptyList(),
  val projectTasks: List<ProjectTask> = emptyList()
)

data class SupabaseLifestyleDomainPayload(
  val members: List<FamilyMember> = emptyList(),
  val wardrobeItems: List<WardrobeItem> = emptyList(),
  val outfitPlans: List<OutfitPlan> = emptyList(),
  val wardrobeCapsules: List<WardrobeCapsule> = emptyList(),
  val bodyCareRoutines: List<BodyCareRoutine> = emptyList(),
  val bodyCareProducts: List<BodyCareProduct> = emptyList(),
  val bodyCareLogs: List<BodyCareLog> = emptyList(),
  val wishlistItems: List<WishlistItem> = emptyList(),
  val libraryBooks: List<LibraryBook> = emptyList(),
  val studyAreas: List<StudyArea> = emptyList(),
  val growthGoals: List<PersonalGrowthGoal> = emptyList(),
  val studySessions: List<StudySessionLog> = emptyList(),
  val studyNotes: List<StudyReflectionNote> = emptyList(),
  val relationshipPeople: List<RelationshipPerson> = emptyList(),
  val relationshipLinks: List<RelationshipLink> = emptyList(),
  val relationshipInteractions: List<RelationshipInteractionLog> = emptyList(),
  val relationshipMilestones: List<RelationshipMilestone> = emptyList(),
  val externalContacts: List<ExternalContact> = emptyList()
)

/**
 * Lossless JSON codec for `household_workspaces` domain mirrors plus single-entity
 * PostgREST row builders targeting the 34 normalized PostgreSQL tables.
 */
object SupabaseWorkspaceCodec {

  const val DOMAIN_KITCHEN = "room_kitchen"
  const val DOMAIN_CHORES_SUITE = "room_chores_suite"
  const val DOMAIN_FINANCE = "room_finance"
  const val DOMAIN_PRODUCTIVITY = "room_productivity"
  const val DOMAIN_LIFESTYLE = "room_lifestyle"
  const val DOMAIN_SETTINGS = "room_settings"

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val kitchenAdapter = moshi.adapter(SupabaseKitchenDomainPayload::class.java)
  private val choresSuiteAdapter = moshi.adapter(SupabaseChoresSuiteDomainPayload::class.java)
  private val financeAdapter = moshi.adapter(SupabaseFinanceDomainPayload::class.java)
  private val productivityAdapter = moshi.adapter(SupabaseProductivityDomainPayload::class.java)
  private val lifestyleAdapter = moshi.adapter(SupabaseLifestyleDomainPayload::class.java)

  fun encodeKitchen(payload: SupabaseKitchenDomainPayload): JSONObject =
    JSONObject().put("snapshotJson", kitchenAdapter.toJson(payload))
      .put("updatedAtMillis", System.currentTimeMillis())

  fun decodeKitchen(obj: JSONObject?): SupabaseKitchenDomainPayload? {
    val raw = obj?.optString("snapshotJson").orEmpty()
    if (raw.isBlank()) return null
    return runCatching { kitchenAdapter.fromJson(raw) }.getOrNull()
  }

  fun encodeChoresSuite(payload: SupabaseChoresSuiteDomainPayload): JSONObject =
    JSONObject().put("snapshotJson", choresSuiteAdapter.toJson(payload))
      .put("updatedAtMillis", System.currentTimeMillis())

  fun decodeChoresSuite(obj: JSONObject?): SupabaseChoresSuiteDomainPayload? {
    val raw = obj?.optString("snapshotJson").orEmpty()
    if (raw.isBlank()) return null
    return runCatching { choresSuiteAdapter.fromJson(raw) }.getOrNull()
  }

  fun encodeFinance(payload: SupabaseFinanceDomainPayload): JSONObject =
    JSONObject().put("snapshotJson", financeAdapter.toJson(payload))
      .put("updatedAtMillis", System.currentTimeMillis())

  fun decodeFinance(obj: JSONObject?): SupabaseFinanceDomainPayload? {
    val raw = obj?.optString("snapshotJson").orEmpty()
    if (raw.isBlank()) return null
    return runCatching { financeAdapter.fromJson(raw) }.getOrNull()
  }

  fun encodeProductivity(payload: SupabaseProductivityDomainPayload): JSONObject =
    JSONObject().put("snapshotJson", productivityAdapter.toJson(payload))
      .put("updatedAtMillis", System.currentTimeMillis())

  fun decodeProductivity(obj: JSONObject?): SupabaseProductivityDomainPayload? {
    val raw = obj?.optString("snapshotJson").orEmpty()
    if (raw.isBlank()) return null
    return runCatching { productivityAdapter.fromJson(raw) }.getOrNull()
  }

  fun encodeLifestyle(payload: SupabaseLifestyleDomainPayload): JSONObject =
    JSONObject().put("snapshotJson", lifestyleAdapter.toJson(payload))
      .put("updatedAtMillis", System.currentTimeMillis())

  fun decodeLifestyle(obj: JSONObject?): SupabaseLifestyleDomainPayload? {
    val raw = obj?.optString("snapshotJson").orEmpty()
    if (raw.isBlank()) return null
    return runCatching { lifestyleAdapter.fromJson(raw) }.getOrNull()
  }

  // ---------------------------------------------------------------------------
  // Single-Entity Normalized PostgREST Row Builders
  // ---------------------------------------------------------------------------

  private fun formatMillisIsoDate(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
  }

  fun recipeRow(householdId: String, r: Recipe): JSONObject = JSONObject()
    .put("id", r.id)
    .put("household_id", householdId)
    .put("title", r.title)
    .put("category", r.category.name)
    .put("prep_minutes", r.prepTimeMinutes)
    .put("servings", r.servings)
    .put("ingredients_json", JSONArray().apply {
      r.ingredients.forEach { ing ->
        put(JSONObject().put("name", ing.name).put("quantity", ing.amount).put("unit", ing.unit))
      }
    })
    .put("instructions_json", JSONArray(r.instructions))
    .put("tags_json", JSONArray().put(r.difficulty))
    .put("is_favorite", false)

  fun plannedMealRow(
    householdId: String,
    m: PlannedMeal,
    recipeTitle: String,
    memberName: String
  ): JSONObject = JSONObject()
    .put("id", m.id)
    .put("household_id", householdId)
    .put("date_iso", m.dateString)
    .put("meal_slot", m.mealType.name)
    .put("recipe_id", m.recipeId.orEmpty())
    .put("recipe_title", m.customTitle.ifBlank { recipeTitle })
    .put("prep_status", m.prepStatus.name)
    .put("assigned_member_name", memberName)

  fun inventoryRow(householdId: String, inv: InventoryItem): JSONObject = JSONObject()
    .put("id", inv.id)
    .put("household_id", householdId)
    .put("name", inv.name)
    .put("category", inv.category.name)
    .put("quantity", inv.quantity)
    .put("unit", inv.unit)
    .put("storage_location", inv.location.displayName)
    .put("expiration_date", inv.expirationDate)
    .put("needs_restock", inv.quantity <= inv.minStockLevel)

  fun groceryRow(householdId: String, g: GroceryItem): JSONObject = JSONObject()
    .put("id", g.id)
    .put("household_id", householdId)
    .put("name", g.name)
    .put("category", g.category.displayName)
    .put("quantity", g.quantity)
    .put("unit", g.unit)
    .put("is_purchased", g.isPurchased)
    .put("storage_location", g.storageLocationName)
    .put("restock_reason", g.restockReason.badgeLabel)

  fun foodWasteRow(householdId: String, w: FoodWasteRecord): JSONObject = JSONObject()
    .put("id", w.id)
    .put("household_id", householdId)
    .put("item_name", w.itemName)
    .put("reason", w.reason)
    .put("estimated_cost_cents", w.estimatedLossCents)
    .put("recorded_date", formatMillisIsoDate(w.timestampMillis))

  fun choreRow(householdId: String, ch: HouseholdChore): JSONObject = JSONObject()
    .put("id", ch.id)
    .put("household_id", householdId)
    .put("title", ch.title)
    .put("zone", ch.zone.name)
    .put("assigned_member_name", ch.assignedMemberName.ifBlank { ch.assignedMemberNames.joinToString(", ") })
    .put("due_date", ch.dueDateString)
    .put("due_time", ch.dueTime)
    .put("points", ch.points)
    .put("status", ch.status.name)
    .put("is_deleted", ch.isDeleted)

  fun choreRewardRow(householdId: String, r: ChoreReward): JSONObject = JSONObject()
    .put("id", r.id)
    .put("household_id", householdId)
    .put("title", r.title)
    .put("points_cost", r.pointCost)
    .put("description", r.description)

  fun choreSupplyRow(householdId: String, s: ChoreSupplyItem): JSONObject = JSONObject()
    .put("id", s.id)
    .put("household_id", householdId)
    .put("name", s.name)
    .put("quantity", s.quantity)
    .put("unit", s.unit)
    .put("stock_level", s.stockLevel.name)

  fun maintenanceRow(householdId: String, t: MaintenanceTask): JSONObject = JSONObject()
    .put("id", t.id)
    .put("household_id", householdId)
    .put("title", t.title)
    .put("system_category", t.systemCategory.name)
    .put("assigned_member_name", t.assignedMemberName)
    .put("due_date", t.dueDateString)
    .put("schedule_type", t.scheduleType.name)
    .put("status", t.status.name)

  fun householdNoteRow(householdId: String, n: HouseholdNote): JSONObject = JSONObject()
    .put("id", n.id)
    .put("household_id", householdId)
    .put("title", n.title)
    .put("body", n.body)
    .put("is_completed", n.completed)
    .put("is_pinned", n.pinned)

  fun calendarEventRow(householdId: String, e: FamilyCalendarEvent): JSONObject = JSONObject()
    .put("id", e.id)
    .put("household_id", householdId)
    .put("title", e.title)
    .put("date_iso", e.dateString)
    .put("time_label", if (e.allDay) "All day" else "${e.startTime}-${e.endTime}")
    .put("category", e.eventCategory.name)
    .put("notes", e.locationOrNote)

  fun financeAccountRow(householdId: String, loc: MoneyLocation): JSONObject = JSONObject()
    .put("id", loc.id)
    .put("household_id", householdId)
    .put("name", loc.name)
    .put("account_type", loc.type.name)
    .put("scope", loc.scope.name)
    .put("institution_name", loc.institutionName)
    .put("balance_cents", loc.balanceCents)
    .put("annual_yield_percent", loc.annualYieldPercent)

  fun recurringBillRow(householdId: String, b: RecurringExpense): JSONObject = JSONObject()
    .put("id", b.id)
    .put("household_id", householdId)
    .put("name", b.name)
    .put("category", b.category.name)
    .put("scope", b.scope.name)
    .put("amount_cents", b.amountCents)
    .put("due_day_of_month", b.dueDayOfMonth)
    .put("paid_this_month", b.paidThisMonth)
    .put("is_auto_pay", b.isAutoPay)

  fun creditCardRow(householdId: String, cc: CreditCardAccount): JSONObject = JSONObject()
    .put("id", cc.id)
    .put("household_id", householdId)
    .put("nickname", cc.nickname)
    .put("issuer", cc.issuer)
    .put("scope", cc.scope.name)
    .put("statement_balance_cents", cc.statementBalanceCents)
    .put("credit_limit_cents", cc.creditLimitCents)
    .put("due_day_of_month", cc.dueDayOfMonth)
    .put("apr_percent", cc.aprPercent)

  fun financeTxRow(householdId: String, tx: AccountTransaction): JSONObject = JSONObject()
    .put("id", tx.id)
    .put("household_id", householdId)
    .put("account_id", tx.accountId)
    .put("title", tx.note.ifBlank { tx.category.name })
    .put("category", tx.category.name)
    .put("amount_cents", tx.amountCents)
    .put("is_income", tx.direction == AccountTxDirection.DEPOSIT)
    .put("receipt_photo_path", tx.receiptImageUri)
    .put("occurred_date", formatMillisIsoDate(tx.timestampMillis))

  fun homeBankRow(householdId: String, hb: HomeBankAccount): JSONObject = JSONObject()
    .put("id", hb.id)
    .put("household_id", householdId)
    .put("member_id", hb.ownerMemberId)
    .put("member_name", hb.ownerName)
    .put("jar_type", hb.accountType.name)
    .put("balance_cents", hb.balanceCents)

  fun memberRow(householdId: String, m: FamilyMember): JSONObject = JSONObject()
    .put("household_id", householdId)
    .put("member_id", m.id)
    .put("display_name", m.name)
    .put("role", m.role.ifBlank { "Member" })
    .put("is_admin", m.role.contains("Admin", ignoreCase = true) || m.role.contains("Parent", ignoreCase = true))
    .put("avatar_color_hex", m.avatarColorHex.ifBlank { "#1E1B4B" })
    .put("roles_visibility_mode", "ALL_MEMBERS")

  fun checklistRow(householdId: String, c: HouseholdChecklist): JSONObject = JSONObject()
    .put("id", c.id)
    .put("household_id", householdId)
    .put("title", c.title)
    .put("category", c.category.name)
    .put("items_json", JSONArray().apply {
      c.items.forEach { item ->
        put(JSONObject().put("id", item.id).put("title", item.title).put("checked", item.checked))
      }
    })
    .put("is_pinned", c.pinned)
    .put("archived", c.archived)

  fun routineRow(householdId: String, r: HouseholdRoutine): JSONObject = JSONObject()
    .put("id", r.id)
    .put("household_id", householdId)
    .put("title", r.title)
    .put("member_name", r.assignedMemberNames.joinToString(", ").ifBlank { "Family" })
    .put("schedule_label", "${r.timeBlock.name} • ${r.scheduledTime}")
    .put("steps_json", JSONArray().apply {
      r.steps.forEach { st ->
        put(JSONObject().put("id", st.id).put("title", st.title))
      }
    })
    .put("archived", false)

  fun goalRow(householdId: String, g: HouseholdGoal): JSONObject {
    val completed = g.milestones.count { it.completed }
    val pct = if (g.milestones.isEmpty()) 0 else (completed * 100) / g.milestones.size
    return JSONObject()
      .put("id", g.id)
      .put("household_id", householdId)
      .put("title", g.title)
      .put("owner_name", g.ownerMemberName)
      .put("progress_percent", pct)
      .put("milestones_json", JSONArray().apply {
        g.milestones.forEach { ms ->
          put(JSONObject().put("id", ms.id).put("title", ms.title).put("completed", ms.completed))
        }
      })
  }

  fun wardrobeRow(householdId: String, w: WardrobeItem): JSONObject = JSONObject()
    .put("id", w.id)
    .put("household_id", householdId)
    .put("owner_name", w.ownerMemberName)
    .put("name", w.name)
    .put("category", w.category.name)
    .put("season", w.season.name)
    .put("is_favorite", false)

  fun libraryBookRow(householdId: String, b: LibraryBook): JSONObject = JSONObject()
    .put("id", b.id)
    .put("household_id", householdId)
    .put("title", b.title)
    .put("author", b.author)
    .put("owner_name", b.ownerMemberId)
    .put("pages_read", b.currentPage)
    .put("total_pages", b.totalPages)

  fun relationshipPersonRow(householdId: String, p: RelationshipPerson): JSONObject = JSONObject()
    .put("id", p.id)
    .put("household_id", householdId)
    .put("name", p.fullName)
    .put("category", p.category.name)
    .put("phone", p.phone)
    .put("is_emergency_contact", false)
    .put("notes", p.sharedNotes)

  fun wishlistRow(householdId: String, w: WishlistItem): JSONObject = JSONObject()
    .put("id", w.id)
    .put("household_id", householdId)
    .put("space_key", w.space.name)
    .put("title", w.title)
    .put("estimated_cents", w.estimatedCostCents.toLong())
    .put("is_purchased", w.purchased)
}
